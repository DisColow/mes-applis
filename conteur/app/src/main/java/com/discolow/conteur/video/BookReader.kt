package com.discolow.conteur.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import android.util.Log
import com.discolow.conteur.data.Page
import com.discolow.conteur.text.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/** De la vidéo aux pages : images nettes, OCR, regroupement par page, texte assemblé. */
class BookReader(private val context: Context, private val lex: Lexicon) {

    /** [previous] : les pages déjà lues dans le livre. [images] : où ranger la photo de chaque page. */
    fun read(uri: Uri, previous: List<Page>, images: File, prefix: String, progress: (Float, Int) -> Unit, active: () -> Unit): List<Page> {
        val ocr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val tracker = PageTracker(lex)
        // Sens du livre par rapport à la vidéo : cherché sur les premières images, puis gardé.
        var turn = 0; var sure = false; var probes = 0
        var done = 0f
        fun scan(f: Frame, extra: Int): List<OcrLine> {
            val rot = (f.rotation + extra) % 360
            val text = Tasks.await(ocr.process(InputImage.fromByteArray(f.nv21, f.width, f.height, rot, InputImage.IMAGE_FORMAT_NV21)))
            if (f.index == 0) Log.i("ConteurPage", "angles donnés par l'OCR : ${text.textBlocks.flatMap { it.lines }.take(12).map { it.angle }}")
            return text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                val words = l.elements.mapNotNull { e -> e.boundingBox?.let { b -> OcrWord(e.text, e.confidence, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()) } }
                if (words.isEmpty()) null else OcrLine(words)
            }
        }
        fun look(f: Frame, extra: Int, lines: List<OcrLine> = scan(f, extra)): List<PageRead> {
            val flip = (f.rotation + extra) % 180 != 0
            return Layout.pages(lines, if (flip) f.height else f.width, if (flip) f.width else f.height)
        }
        fun value(p: List<PageRead>) = p.sumOf { Merger.score(it, lex).toDouble() }
        try {
            VideoReader(context, uri).read({ done = it; progress(it, tracker.pages.size) }, active) { f ->
                val lines = scan(f, turn)
                if (f.index == 0) Log.i("ConteurPage", "image ${f.width}x${f.height} tournée de ${f.rotation}, ${lines.size} lignes, sens ${Layout.heading(lines)}, pente ${lines.filter { it.words.size > 2 }.map { it.angle }.sorted().let { it.getOrNull(it.size / 2) }}")
                val lean = if (sure) 0 else Layout.heading(lines)
                var reads: List<PageRead>
                if (lean != null && lean != 0) { turn = (turn + 360 - lean) % 360; reads = look(f, turn) } else reads = look(f, turn, lines)
                if (!sure) {
                    if (value(reads) > 25) sure = true
                    else if (probes++ < 12) {
                        // Presque rien de lisible : on essaie les autres sens.
                        val (best, r) = listOf(90, 270, 180).map { t -> ((turn + t) % 360).let { it to look(f, it) } }.maxBy { value(it.second) }
                        if (value(r) > value(reads) + 8) { turn = best; reads = r }
                    }
                }
                val before = tracker.pages.size
                val better = tracker.add(f.index, reads)
                for ((page, read) in better) crop(f, (f.rotation + turn) % 360, read.box, File(images, "$prefix-${page.id}.jpg"))
                progress(done, tracker.pages.size)
                tracker.pages.size == before
            }
        } finally { ocr.close() }
        val pages = Reading.pages(tracker.finish(), lex, previous.takeLast(6), { "$prefix-${it.id}.jpg".takeIf { n -> File(images, n).exists() } }) { "$prefix-$it" }
        // Photos des pages finalement écartées.
        val keep = pages.mapNotNull { it.image }.toSet()
        images.listFiles { f -> f.name.startsWith("$prefix-") && f.name.endsWith(".jpg") && f.name !in keep }?.forEach { it.delete() }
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
