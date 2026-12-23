package com.discolow.conteur

import android.graphics.*
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.discolow.conteur.text.*
import com.discolow.conteur.video.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Compare des façons de préparer l'image. Tout est rangé dans captures/ pour être analysé sur PC. */
@RunWith(AndroidJUnit4::class)
class ExperienceOcrTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val ocr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private fun sharpen(g: ByteArray, w: Int, h: Int, r: Int, k: Float): ByteArray {
        // Accentuation : l'image moins sa version floue (boîte), et contraste local.
        val sum = IntArray((w + 1) * (h + 1))
        for (y in 0 until h) { var row = 0; for (x in 0 until w) { row += g[y * w + x].toInt() and 255; sum[(y + 1) * (w + 1) + x + 1] = sum[y * (w + 1) + x + 1] + row } }
        fun box(x: Int, y: Int, d: Int): Float { val a = maxOf(0, x - d); val b = minOf(w, x + d + 1); val c = maxOf(0, y - d); val e = minOf(h, y + d + 1); return (sum[e * (w + 1) + b] - sum[c * (w + 1) + b] - sum[e * (w + 1) + a] + sum[c * (w + 1) + a]) / ((b - a) * (e - c)).toFloat() }
        val out = ByteArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val v = (g[y * w + x].toInt() and 255).toFloat(); val s = v + k * (v - box(x, y, r))
            val bg = box(x, y, r * 12)
            out[y * w + x] = (s * 200f / maxOf(40f, bg)).coerceIn(0f, 255f).toInt().toByte()
        }
        return out
    }
    private fun bitmap(g: ByteArray, w: Int, h: Int): Bitmap { val px = IntArray(w * h) { val v = g[it].toInt() and 255; Color.rgb(v, v, v) }; return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888) }

    private fun tiles(b: Bitmap, cols: Int, rows: Int, scale: Float): List<OcrLine> {
        val out = mutableListOf<OcrLine>(); val mx = b.width * 0.06f; val my = b.height * 0.05f
        for (i in 0 until cols) for (j in 0 until rows) {
            val cl = b.width * i / cols.toFloat(); val cr = b.width * (i + 1) / cols.toFloat(); val ct = b.height * j / rows.toFloat(); val cb = b.height * (j + 1) / rows.toFloat()
            val l = maxOf(0f, cl - mx).toInt(); val r = minOf(b.width.toFloat(), cr + mx).toInt(); val t = maxOf(0f, ct - my).toInt(); val e = minOf(b.height.toFloat(), cb + my).toInt()
            val part = Bitmap.createBitmap(b, l, t, r - l, e - t, Matrix().apply { postScale(scale, scale) }, true)
            for (line in BookReader.lines(Tasks.await(ocr.process(InputImage.fromBitmap(part, 0))))) {
                val ws = line.words.map { OcrWord(it.text, it.conf, it.l / scale + l, it.t / scale + t, it.r / scale + l, it.b / scale + t) }.filter { (it.l + it.r) / 2 in cl..cr && (it.t + it.b) / 2 in ct..cb }
                if (ws.isNotEmpty()) out += OcrLine(ws)
            }
            if (part !== b) part.recycle()
        }
        return out
    }

    @Test fun experience() {
        val c = ins.targetContext
        val dir = File(c.getExternalFilesDir(null), "captures").apply { mkdirs() }
        for (v in listOf("d1", "d2", "d3", "d4k")) {
            val f = File(c.cacheDir, "$v.mp4"); ins.context.assets.open("$v.mp4").use { i -> f.outputStream().use { i.copyTo(it) } }
            val big = v == "d4k"
            val outs = HashMap<String, java.io.PrintWriter>(); val time = HashMap<String, Long>()
            var n = 0
            VideoReader(c, Uri.fromFile(f)).read({}, {}) { fr ->
                if (n++ < 9) {
                    fun put(name: String, g: () -> List<OcrLine>) {
                        val t0 = System.nanoTime(); val lines = g(); time.merge(name, System.nanoTime() - t0, Long::plus)
                        val o = outs.getOrPut(name) { File(dir, "$v-$name.ocr").printWriter() }
                        o.println("I ${fr.index} ${fr.width} ${fr.height}")
                        for (l in lines) o.println("L " + l.words.joinToString("\t") { "${it.text} ${it.conf} ${it.l.toInt()} ${it.t.toInt()} ${it.r.toInt()} ${it.b.toInt()}" })
                    }
                    put("base") { BookReader.lines(Tasks.await(ocr.process(InputImage.fromByteArray(fr.nv21, fr.width, fr.height, 0, InputImage.IMAGE_FORMAT_NV21)))) }
                    val b = bitmap(fr.nv21, fr.width, fr.height)
                    var first = emptyList<OcrLine>()
                    first = BookReader.lines(Tasks.await(ocr.process(InputImage.fromByteArray(fr.nv21, fr.width, fr.height, 0, InputImage.IMAGE_FORMAT_NV21))))
                    val pages = Layout.pages(first, fr.width, fr.height).map { it.box }
                    val h = Layout.median(first.flatMap { it.words }.map { it.b - it.t })
                    for (t in listOf(34f, 46f, 60f)) for (k in listOf(0f, 1.2f, 2.5f)) {
                        if (t != 46f && k != 1.2f) continue
                        put("z${t.toInt()}k${(k * 10).toInt()}") {
                            Zoom.boxes(pages, fr.width, fr.height).mapNotNull { Zoom.of(fr, 0, it, h, t, k) }.flatMap { z -> z.place(BookReader.lines(Tasks.await(ocr.process(InputImage.fromByteArray(z.nv21, z.width, z.height, 0, InputImage.IMAGE_FORMAT_NV21))))) }
                        }
                    }
                    b.recycle()
                }
                false
            }
            outs.values.forEach { it.close() }
            Log.i("ESSAI", "$v : $n images, " + time.entries.joinToString { "${it.key} ${it.value / 1_000_000 / minOf(n, 9)} ms" })
        }
    }
}
