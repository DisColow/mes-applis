package com.discolow.conteur.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import com.discolow.conteur.data.Decode
import com.discolow.conteur.data.Page
import com.discolow.conteur.ocr.Gray
import com.discolow.conteur.ocr.PageEye
import com.discolow.conteur.ocr.Pictures
import com.discolow.conteur.ocr.Seen
import com.discolow.conteur.text.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/**
 * De la vidéo aux pages : images nettes, repérage des pages (ML Kit, rapide), lecture de chaque page remise à plat (PaddleOCR),
 * regroupement par page, texte assemblé.
 */
class BookReader(private val context: Context, private val lex: Lexicon) {

    companion object {
        /** Ce que l'OCR a lu, ligne par ligne. */
        fun lines(text: com.google.mlkit.vision.text.Text): List<OcrLine> = text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
            val words = l.elements.mapNotNull { e -> e.boundingBox?.let { b -> OcrWord(e.text, e.confidence, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()) } }
            if (words.isEmpty()) null else OcrLine(words)
        }
    }

    /** Les lettres de la vidéo sont si petites que des mots seront forcément mal lus. */
    var tiny = false; private set

    /** Pour les essais : reçoit ce que l'OCR a lu sur chaque image. */
    var raw: ((Frame, Int, List<OcrLine>) -> Unit)? = null
    /** Ce qui a vraiment lu les pages. */
    var engine = Decode.MLKIT; private set

    /** [previous] : les pages déjà lues dans le livre. [images] : où ranger la photo de chaque page. */
    fun read(uri: Uri, previous: List<Page>, images: File, prefix: String, progress: (Float, Int) -> Unit, active: () -> Unit): List<Page> {
        val ocr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val paddle = Pictures.reader(context); val eye = paddle?.let(::PageEye)
        if (eye != null) engine = Decode.PADDLE
        val tracker = PageTracker(lex)
        val heights = mutableListOf<Float>()
        // Sens du livre par rapport à la vidéo : cherché sur les premières images, puis gardé.
        var turn = 0; var sure = false; var probes = 0
        var done = 0f
        fun scan(f: Frame, extra: Int): List<OcrLine> {
            val rot = (f.rotation + extra) % 360
            val text = Tasks.await(ocr.process(InputImage.fromByteArray(f.nv21, f.width, f.height, rot, InputImage.IMAGE_FORMAT_NV21)))
            return lines(text)
        }
        fun look(f: Frame, extra: Int, lines: List<OcrLine> = scan(f, extra)): List<PageRead> {
            val flip = (f.rotation + extra) % 180 != 0
            return Layout.pages(lines, if (flip) f.height else f.width, if (flip) f.width else f.height)
        }
        /** Relit chaque page agrandie quand les lettres sont petites : c'est là que l'OCR perd des accents, des mots, voire des pages. */
        fun closer(f: Frame, lines: List<OcrLine>, pages: List<PageRead>): List<OcrLine>? {
            val h = Layout.median(lines.flatMap { it.words }.map { it.b - it.t })
            if (pages.isNotEmpty() && lines.size > 8) heights += h
            if (pages.isEmpty() || h < 6f || h > Zoom.ENOUGH) return null
            val rot = (f.rotation + turn) % 360; val flip = rot % 180 != 0
            return Zoom.boxes(pages.map { it.box }, if (flip) f.height else f.width, if (flip) f.width else f.height).flatMap { box ->
                active()
                val z = Zoom.of(f, rot, box, h) ?: return@flatMap emptyList()
                z.place(lines(Tasks.await(ocr.process(InputImage.fromByteArray(z.nv21, z.width, z.height, 0, InputImage.IMAGE_FORMAT_NV21)))))
            }
        }
        fun value(p: List<PageRead>) = p.sumOf { Merger.score(it, lex).toDouble() }
        try {
            VideoReader(context, uri).read({ done = it; progress(it, tracker.pages.size) }, active) { f ->
                var lines = scan(f, turn)
                val lean = if (sure) 0 else Layout.heading(lines)
                var reads: List<PageRead>
                if (lean != null && lean != 0) { turn = (turn + 360 - lean) % 360; lines = scan(f, turn); reads = look(f, turn, lines) } else reads = look(f, turn, lines)
                if (!sure) {
                    if (value(reads) > 25) sure = true
                    else if (probes++ < 12) {
                        // Presque rien de lisible : on essaie les autres sens.
                        val (best, r) = listOf(90, 270, 180).map { t -> ((turn + t) % 360).let { it to look(f, it) } }.maxBy { value(it.second) }
                        if (value(r) > value(reads) + 8) { turn = best; reads = r; lines = scan(f, turn) }
                    }
                }
                if (eye == null) closer(f, lines, reads)?.let { l -> val near = look(f, turn, l); if (value(near) > 0.8 * value(reads)) { reads = near; lines = l } }
                raw?.invoke(f, turn, lines)
                val before = tracker.pages.size
                val rot = (f.rotation + turn) % 360
                var seen = emptyList<Seen>()
                if (eye != null) {
                    if (reads.isNotEmpty() && lines.size > 8) heights += Layout.median(lines.flatMap { it.words }.map { it.b - it.t })
                    // Inutile de relire de près une page déjà bien vue.
                    val fresh = reads.filter { !tracker.enough(f.index, it) }
                    if (fresh.isNotEmpty()) seen = eye.look(Gray.upright(f.nv21, f.width, f.height, rot), lines, reads, { it in fresh }, active)
                    reads = seen.map { it.read }
                }
                for ((page, read) in tracker.add(f.index, reads)) {
                    val name = "$prefix-${page.id}.jpg"
                    crop(f, rot, read.box, File(images, name))
                    val s = seen.firstOrNull { it.read === read }
                    if (s != null) runCatching { Decode.flat(images, name).writeBytes(Pictures.jpeg(s.image, 80)) }
                    Decode.save(images, name, Decode(engine, s?.let { Decode.raw(it.lines) } ?: read.lines.map { l -> l.words.map { com.discolow.conteur.data.RawWord(it.text, it.conf) } }))
                }
                progress(done, tracker.pages.size)
                tracker.pages.size == before
            }
        } finally { ocr.close(); paddle?.close() }
        tiny = heights.size > 1 && Layout.median(heights) < if (eye != null) 15f else 20f
        val pages = Reading.pages(tracker.finish(), lex, previous.takeLast(6), { "$prefix-${it.id}.jpg".takeIf { n -> File(images, n).exists() } }) { "$prefix-$it" }
        // Photos des pages finalement écartées.
        Decode.sweep(images, prefix, pages.mapNotNull { it.image })
        return pages
    }

    /** Enregistre la photo d'une page, redressée, pour pouvoir vérifier un passage à l'œil. */
    private fun crop(f: Frame, rot: Int, box: FloatArray, out: File) = runCatching {
        val flip = rot % 180 != 0
        val uw = if (flip) f.height else f.width; val uh = if (flip) f.width else f.height
        val m = max(uw, uh) * 0.015f
        val l = (box[0] - m).coerceIn(0f, uw - 2f).toInt(); val t = (box[1] - m).coerceIn(0f, uh - 2f).toInt()
        val r = (box[2] + m).coerceIn(l + 2f, uw.toFloat()).toInt(); val b = (box[3] + m).coerceIn(t + 2f, uh.toFloat()).toInt()
        val raw = when (rot) {
            90 -> Rect(t, f.height - r, b, f.height - l)
            180 -> Rect(f.width - r, f.height - b, f.width - l, f.height - t)
            270 -> Rect(f.width - b, l, f.width - t, r)
            else -> Rect(l, t, r, b)
        }
        val jpg = ByteArrayOutputStream()
        YuvImage(f.nv21, ImageFormat.NV21, f.width, f.height, null).compressToJpeg(raw, 85, jpg)
        val bytes = jpg.toByteArray()
        val side = max(raw.width(), raw.height())
        val opt = BitmapFactory.Options().apply { inSampleSize = if (side > 2800) 2 else 1 }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)
        val up = if (rot == 0) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
        out.outputStream().use { up.compress(Bitmap.CompressFormat.JPEG, 72, it) }
    }
}
