package com.discolow.conteur.video

import com.discolow.conteur.text.OcrLine
import com.discolow.conteur.text.OcrWord

/**
 * Une page découpée dans l'image, redressée, éclaircie, accentuée et agrandie. Sur un texte petit ou un peu flou, l'OCR
 * se trompe beaucoup moins ainsi que sur l'image entière.
 */
class Zoom(val nv21: ByteArray, val width: Int, val height: Int, private val scale: Float, private val left: Int, private val top: Int, private val box: FloatArray) {

    /** Les lignes lues dans le zoom, replacées dans l'image entière ; ce qui dépasse sur la page d'à côté est laissé. */
    fun place(lines: List<OcrLine>): List<OcrLine> = lines.mapNotNull { line ->
        val ws = line.words.map { OcrWord(it.text, it.conf, it.l / scale + left, it.t / scale + top, it.r / scale + left, it.b / scale + top) }
            .filter { (it.l + it.r) / 2 in box[0]..box[2] }
        if (ws.isEmpty()) null else OcrLine(ws)
    }

    companion object {
        /** Hauteur de mot, en pixels, à laquelle l'OCR lit le mieux. */
        const val TARGET = 34f
        /** Au-delà, l'image entière se lit aussi bien, sans risquer de couper une ligne. */
        const val ENOUGH = 34f

        /**
         * [box] : la page dans l'image remise dans le bon sens ([rot] degrés), marge comprise. [text] : hauteur des mots.
         * [force] : force de l'accentuation.
         */
        fun of(f: Frame, rot: Int, box: FloatArray, text: Float, target: Float = TARGET, force: Float = 1.2f): Zoom? {
            val uw = if (rot % 180 != 0) f.height else f.width; val uh = if (rot % 180 != 0) f.width else f.height
            val l = box[0].toInt().coerceIn(0, uw - 1); val t = box[1].toInt().coerceIn(0, uh - 1)
            val w = box[2].toInt().coerceIn(l + 1, uw) - l; val h = box[3].toInt().coerceIn(t + 1, uh) - t
            if (w < 40 || h < 40) return null
            val g = IntArray(w * h)
            for (y in 0 until h) for (x in 0 until w) {
                val ux = x + l; val uy = y + t
                val i = when (rot) {
                    90 -> (f.height - 1 - ux) * f.width + uy
                    180 -> (f.height - 1 - uy) * f.width + f.width - 1 - ux
                    270 -> ux * f.width + f.width - 1 - uy
                    else -> uy * f.width + ux
                }
                g[y * w + x] = f.nv21[i].toInt() and 255
            }
            // Somme cumulée : donne la moyenne d'un carré en quatre lectures, quelle que soit sa taille.
            val sum = IntArray((w + 1) * (h + 1))
            for (y in 0 until h) { var row = 0; for (x in 0 until w) { row += g[y * w + x]; sum[(y + 1) * (w + 1) + x + 1] = sum[y * (w + 1) + x + 1] + row } }
            fun mean(x: Int, y: Int, d: Int): Float {
                val a = maxOf(0, x - d); val b = minOf(w, x + d + 1); val c = maxOf(0, y - d) * (w + 1); val e = minOf(h, y + d + 1) * (w + 1)
                return (sum[e + b] - sum[c + b] - sum[e + a] + sum[c + a]).toFloat() / ((b - a) * ((e - c) / (w + 1)))
            }
            val near = maxOf(1, Math.round(text / 11)); val far = maxOf(12, (text * 1.1f).toInt())
            val s = FloatArray(w * h)
            for (y in 0 until h) for (x in 0 until w) {
                val v = g[y * w + x].toFloat()
                // Papier ramené au même blanc partout, même dans l'ombre de la reliure.
                s[y * w + x] = ((v + force * (v - mean(x, y, near))) * 200f / maxOf(40f, mean(x, y, far))).coerceIn(0f, 255f)
            }
            val k = (target / text).coerceIn(1f, 3f).coerceAtMost(3600f / maxOf(w, h)).coerceAtLeast(0.5f)
            val ow = (w * k).toInt() and 1.inv(); val oh = (h * k).toInt() and 1.inv()
            val out = ByteArray(ow * oh * 3 / 2); out.fill(-128, ow * oh, out.size)
            for (y in 0 until oh) {
                val sy = ((y + 0.5f) / k - 0.5f).coerceIn(0f, h - 1f); val y0 = sy.toInt(); val y1 = minOf(h - 1, y0 + 1); val fy = sy - y0
                for (x in 0 until ow) {
                    val sx = ((x + 0.5f) / k - 0.5f).coerceIn(0f, w - 1f); val x0 = sx.toInt(); val x1 = minOf(w - 1, x0 + 1); val fx = sx - x0
                    val a = s[y0 * w + x0] * (1 - fx) + s[y0 * w + x1] * fx; val b = s[y1 * w + x0] * (1 - fx) + s[y1 * w + x1] * fx
                    out[y * ow + x] = (a * (1 - fy) + b * fy).toInt().toByte()
                }
            }
            return Zoom(out, ow, oh, k, l, t, box)
        }

        /** Les zones à agrandir : une par page trouvée, avec de la marge, sans empiéter sur celle d'à côté. */
        fun boxes(pages: List<FloatArray>, w: Int, h: Int): List<FloatArray> {
            val ps = pages.sortedBy { it[0] }
            return ps.mapIndexed { i, b ->
                val mx = (b[2] - b[0]) * 0.09f; val my = (b[3] - b[1]) * 0.05f
                val lo = ps.getOrNull(i - 1)?.let { (it[2] + b[0]) / 2 } ?: 0f; val hi = ps.getOrNull(i + 1)?.let { (b[2] + it[0]) / 2 } ?: w.toFloat()
                floatArrayOf(maxOf(b[0] - mx, minOf(lo, b[0]), 0f), maxOf(0f, b[1] - my), minOf(b[2] + mx, maxOf(hi, b[2]), w.toFloat()), minOf(h.toFloat(), b[3] + my))
            }
        }
    }
}
