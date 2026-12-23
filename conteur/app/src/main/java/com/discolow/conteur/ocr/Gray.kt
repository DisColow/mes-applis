package com.discolow.conteur.ocr

import com.discolow.conteur.text.Layout
import com.discolow.conteur.text.OcrLine
import com.discolow.conteur.text.OcrWord
import kotlin.math.abs
import kotlin.math.floor

/** Une image en niveaux de gris, dans le sens de lecture. */
class Gray(val width: Int, val height: Int, val px: ByteArray) {
    fun at(x: Int, y: Int) = px[y.coerceIn(0, height - 1) * width + x.coerceIn(0, width - 1)].toInt() and 255

    fun linear(x: Float, y: Float): Float {
        val x0 = floor(x).toInt(); val y0 = floor(y).toInt(); val fx = x - x0; val fy = y - y0
        return (at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx) * (1 - fy) + (at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx) * fy
    }

    /** Interpolation cubique : garde les traits nets quand on agrandit de petites lettres. */
    fun cubic(x: Float, y: Float): Float {
        val x0 = floor(x).toInt(); val y0 = floor(y).toInt(); val fx = x - x0; val fy = y - y0
        var s = 0f
        for (j in -1..2) { var r = 0f; for (i in -1..2) r += at(x0 + i, y0 + j) * w(i - fx); s += r * w(j - fy) }
        return s.coerceIn(0f, 255f)
    }
    private fun w(d: Float): Float { val a = abs(d); return if (a < 1) (1.25f * a - 2.25f) * a * a + 1 else if (a < 2) ((-0.75f * a + 3.75f) * a - 6f) * a + 3f else 0f }

    companion object {
        /** La luminance d'une image de la vidéo, remise dans le bon sens ([rot] degrés). */
        fun upright(y: ByteArray, w: Int, h: Int, rot: Int): Gray {
            if (rot % 360 == 0) return Gray(w, h, if (y.size == w * h) y else y.copyOf(w * h))
            val uw = if (rot % 180 != 0) h else w; val uh = if (rot % 180 != 0) w else h
            val out = ByteArray(uw * uh)
            for (v in 0 until uh) for (u in 0 until uw) out[v * uw + u] = y[when (rot) { 90 -> (h - 1 - u) * w + v; 180 -> (h - 1 - v) * w + w - 1 - u; else -> u * w + w - 1 - v }]
            return Gray(uw, uh, out)
        }
    }
}

/**
 * Une page remise à plat : près de la reliure le papier se bombe et les lignes plongent. La pente du texte, mesurée partout
 * entre mots voisins, dit de combien décaler chaque colonne de l'image. C'est cette image que l'OCR ou l'IA lit.
 */
class Flat private constructor(val image: Gray, private val scale: Float, private val x0: Float, private val y0: Float, private val top: Float, private val span: Float,
                               private val up: FloatArray, private val down: FloatArray) {

    companion object {
        private const val BINS = 14
        /** Hauteur des mots, en pixels, dans l'image donnée à lire. */
        const val TARGET = 40f

        /** [words] : les lignes de la page, repérées dans [src]. [box] : la zone à découper (gauche, haut, droite, bas). */
        fun of(src: Gray, words: List<OcrLine>, box: FloatArray): Flat? {
            val all = words.flatMap { it.words }
            val h = Layout.median(all.map { it.b - it.t })
            val w = box[2] - box[0]
            if (h < 5f || w < 8 * h || box[3] - box[1] < 2 * h) return null
            val step = w / BINS
            val slopes = Array(BINS) { mutableListOf<FloatArray>() }
            for (l in words) { val ws = l.words.sortedBy { it.l }
                for (i in ws.indices) for (j in i + 1..minOf(i + 3, ws.lastIndex)) {
                    val a = ws[i]; val b = ws[j]; val dx = (b.l + b.r - a.l - a.r) / 2
                    if (dx < 1.2f * h || dx > 9 * h) continue
                    val s = (b.t + b.b - a.t - a.b) / 2 / dx
                    if (abs(s) < 0.6f) slopes[(((a.l + a.r + b.l + b.r) / 4 - box[0]) / step).toInt().coerceIn(0, BINS - 1)] += floatArrayOf((a.t + a.b + b.t + b.b) / 4, s)
                } }
            val top = all.minOf { it.t }; val span = maxOf(1f, all.maxOf { it.b } - top); val mid = top + span / 2
            // Pentes en haut et en bas de page : la perspective les rend différentes.
            val fit = slopes.map { v ->
                if (v.size < 5) return@map null
                val m = Layout.median(v.map { it[1] })
                fun part(high: Boolean) = v.filter { (it[0] < mid) == high }.let { p -> if (p.size < 5) m else Layout.median(p.map { it[1] }) }
                part(true) to part(false)
            }
            val known = fit.indices.filter { fit[it] != null }
            val full = fit.indices.map { i -> fit[i] ?: known.minByOrNull { abs(it - i) }?.let { fit[it] } ?: (0f to 0f) }
            val n = w.toInt() + 1
            // Décalage de chaque colonne : la somme des pentes depuis le milieu de la page.
            fun shift(pick: (Pair<Float, Float>) -> Float): FloatArray {
                val out = FloatArray(n); var s = 0f
                for (x in 0 until n) {
                    val p = (x / step - 0.5f).coerceIn(0f, BINS - 1f); val i = p.toInt(); val f = p - i
                    s += pick(full[i]) * (1 - f) + pick(full[minOf(BINS - 1, i + 1)]) * f; out[x] = s
                }
                val m = out[n / 2]; for (x in 0 until n) out[x] -= m
                return out
            }
            val up = shift { it.first }; val down = shift { it.second }
            val k = (TARGET / h).coerceIn(0.4f, 3f).coerceAtMost(3200f / maxOf(w, box[3] - box[1]))
            val ow = (w * k).toInt(); val oh = ((box[3] - box[1]) * k).toInt()
            val f = Flat(Gray(ow, oh, ByteArray(ow * oh)), k, box[0], box[1], top, span, up, down)
            // Forte réduction : moyenne de quatre points, sinon les traits fins disparaissent.
            for (y in 0 until oh) for (x in 0 until ow) {
                val sx = (x + 0.5f) / k + box[0] - 0.5f; val sy = (y + 0.5f) / k + box[1] - 0.5f + f.drop(x / k, y / k + box[1])
                f.image.px[y * ow + x] = (if (k > 0.8f) src.cubic(sx, sy) else { val d = 0.25f / k; (src.linear(sx - d, sy - d) + src.linear(sx + d, sy - d) + src.linear(sx - d, sy + d) + src.linear(sx + d, sy + d)) / 4 }).toInt().toByte()
            }
            return f
        }
    }

    /** De combien la page descend à cet endroit. [x] depuis le bord gauche de la zone, [y] dans l'image d'origine. */
    private fun drop(x: Float, y: Float): Float {
        val w = ((((y - top) / span).coerceIn(0f, 1f) - 0.25f) * 2).coerceIn(-0.5f, 1.5f); val i = x.toInt().coerceIn(0, up.lastIndex)
        return up[i] * (1 - w) + down[i] * w
    }

    /** Un mot de l'image à plat, replacé dans l'image d'origine. */
    fun back(w: OcrWord): OcrWord {
        val x = (w.l + w.r) / 2 / scale; val y = (w.t + w.b) / 2 / scale + y0; val d = drop(x, y)
        return w.copy(l = w.l / scale + x0, r = w.r / scale + x0, t = w.t / scale + y0 + d, b = w.b / scale + y0 + d)
    }
}
