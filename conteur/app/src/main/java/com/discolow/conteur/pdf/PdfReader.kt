package com.discolow.conteur.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.discolow.conteur.data.Decode
import com.discolow.conteur.data.Page
import com.discolow.conteur.ocr.PageEye
import com.discolow.conteur.ocr.Pictures
import com.discolow.conteur.pdf.PdfText.Sheet
import com.discolow.conteur.text.*
import com.discolow.conteur.video.BookReader
import com.discolow.conteur.video.VideoReader.Unreadable
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.math.max

/** D'un PDF aux pages : le texte qu'il contient s'il est bon, sinon l'OCR sur l'image de chaque page. */
class PdfReader(private val context: Context, private val lex: Lexicon) {
    /** Nombre de pages passées par l'OCR. */
    var scanned = 0; private set

    /** Mêmes règles que [BookReader.read]. */
    fun read(uri: Uri, previous: List<Page>, images: File, prefix: String, progress: (Float, Int) -> Unit, active: () -> Unit): List<Page> {
        // Copie locale : une appli de stockage en ligne ne permet pas toujours de se déplacer dans le fichier.
        val file = File.createTempFile("livre", ".pdf", context.cacheDir)
        val ocr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        // Chargé seulement si une page est scannée.
        val paddle = lazy { Pictures.reader(context) }
        var text: PdfText? = null; var fd: ParcelFileDescriptor? = null; var view: PdfRenderer? = null
        try {
            (context.contentResolver.openInputStream(uri) ?: throw java.io.FileNotFoundException()).use { i ->
                file.outputStream().use { o -> val buf = ByteArray(1 shl 16); while (true) { val n = i.read(buf); if (n < 0) break; active(); o.write(buf, 0, n) } }
            }
            fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            try { view = PdfRenderer(fd) } catch (e: SecurityException) { throw Unreadable("ce PDF est protégé par un mot de passe : enregistre-le sans protection, puis importe-le de nouveau") } catch (e: Exception) { Log.w("ConteurPdf", "affichage impossible", e) }
            try { text = PdfText(context, file) } catch (e: Exception) { Log.w("ConteurPdf", "texte illisible", e) }
            val n = view?.pageCount ?: text?.pages ?: 0
            if (n == 0) throw Unreadable("ce fichier n'est pas un PDF, ou il est abîmé")

            val exact = BooleanArray(n); var found = 0
            val sheets = (0 until n).map { i ->
                active()
                val typed = try { text?.takeIf { i < it.pages }?.page(i) } catch (e: Exception) { Log.w("ConteurPdf", "page ${i + 1}", e); null }
                val sheet = if (typed != null && good(typed)) typed.also { exact[i] = true } else {
                    val seen = view?.let { recognize(it, i, ocr, paddle.value?.let(::PageEye)) }
                    // Le peu de texte du PDF vaut mieux que l'OCR, sauf si l'OCR en lit nettement plus (scan avec une mention ajoutée).
                    if (typed != null && (seen == null || typed.lines.isNotEmpty() && known(typed) >= 0.7f * known(seen))) typed.also { exact[i] = true }
                    else { scanned++; seen ?: Sheet(emptyList(), 1, 1) }
                }
                if (sheet.lines.isNotEmpty()) found++
                progress((i + 1f) / n * if (scanned > i / 2) 0.9f else 0.3f, found)
                sheet
            }
            val leaves = Sheets.leaves(sheets, lex) { exact[it] }
            val pages = Reading.pages(leaves.map { it.page }, lex, previous, { "$prefix-${it.id}.jpg" }) { "$prefix-$it" }
            // L'image de chaque page, pour vérifier un passage à l'œil.
            val kept = pages.mapNotNull { it.image }.toSet()
            val shot = leaves.filter { "$prefix-${it.page.id}.jpg" in kept }
            val from = if (scanned > n / 2) 0.9f else 0.3f
            shot.forEachIndexed { k, l ->
                active()
                val name = "$prefix-${l.page.id}.jpg"
                view?.let { save(it, l, sheets[l.sheet], File(images, name), !exact[l.sheet]) }
                Decode.save(images, name, Decode(if (exact[l.sheet]) Decode.TYPED else if (paddle.value != null) Decode.PADDLE else Decode.MLKIT,
                    l.page.best.read.lines.map { x -> x.words.map { com.discolow.conteur.data.RawWord(it.text, if (exact[l.sheet]) 1f else it.conf) } }))
                progress(from + (1 - from) * (k + 1) / shot.size, pages.size)
            }
            return pages.map { p -> if (p.image != null && File(images, p.image).exists()) p else p.copy(image = null) }
        } finally {
            ocr.close(); if (paddle.isInitialized()) paddle.value?.close(); runCatching { text?.close() }; runCatching { view?.close() }; runCatching { fd?.close() }; file.delete()
        }
    }

    private fun words(s: Sheet) = s.lines.flatMap { it.words }.filter { w -> w.text.any { it.isLetter() } }
    private fun known(s: Sheet) = words(s).count { lex.known(it.text) }
    /** Assez de mots, et de vrais mots : certains PDF contiennent un texte inutilisable (vieil OCR, police sans correspondance). */
    private fun good(s: Sheet) = words(s).size >= 20 && known(s) >= 0.8f * words(s).size

    private fun render(view: PdfRenderer, index: Int, long: Float): Bitmap = view.openPage(index).use { p ->
        val k = long / max(p.width, p.height)
        val b = Bitmap.createBitmap(max(1, (p.width * k).toInt()), max(1, (p.height * k).toInt()), Bitmap.Config.ARGB_8888)
        b.eraseColor(Color.WHITE)
        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); b
    }

    private fun recognize(view: PdfRenderer, index: Int, ocr: com.google.mlkit.vision.text.TextRecognizer, eye: PageEye?): Sheet {
        val flat = view.openPage(index).use { it.width > it.height }
        var b = render(view, index, if (flat) 2900f else 2300f)
        var lines = BookReader.lines(Tasks.await(ocr.process(InputImage.fromBitmap(b, 0))))
        val lean = Layout.heading(lines) ?: 0
        if (lean != 0) { b = turned(b, lean); lines = BookReader.lines(Tasks.await(ocr.process(InputImage.fromBitmap(b, 0)))) }
        turns[index] = lean
        if (eye != null) {
            val seen = eye.look(Pictures.gray(b), lines, Layout.pages(lines, b.width, b.height, whole = true))
            if (seen.isNotEmpty()) lines = seen.flatMap { it.back() }
        }
        return Sheet(lines, b.width, b.height).also { b.recycle() }
    }

    /** Pages scannées de travers : de combien leur texte est tourné. */
    private val turns = HashMap<Int, Int>()
    private fun turned(b: Bitmap, lean: Int) = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(-lean.toFloat()) }, true).also { if (it !== b) b.recycle() }

    private fun save(view: PdfRenderer, l: Sheets.Leaf, sheet: Sheet, out: File, scan: Boolean) = runCatching {
        var b = render(view, l.sheet, if (scan) { if (l.half) 2600f else 2000f } else if (l.half) 1900f else 1400f)
        turns[l.sheet]?.takeIf { it != 0 }?.let { b = turned(b, it) }
        if (l.half) {
            val k = b.width / sheet.width.toFloat(); val box = l.page.best.read.box; val m = b.width * 0.015f
            val x = (box[0] * k - m).toInt().coerceIn(0, b.width - 2); val r = (box[2] * k + m).toInt().coerceIn(x + 1, b.width)
            b = Bitmap.createBitmap(b, x, 0, r - x, b.height)
        }
        out.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 65, it) }
        b.recycle()
    }.onFailure { Log.w("ConteurPdf", "image de la page ${l.sheet + 1}", it) }
}
