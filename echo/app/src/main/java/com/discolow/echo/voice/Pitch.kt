package com.discolow.echo.voice

import com.discolow.echo.audio.Sound
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/** La hauteur d'une voix, tous les [HOP] secondes : en hertz, ou 0 quand rien ne vibre (silence, « s », « ch », « f »…). */
object Pitch {
    const val HOP = 0.005f
    private const val R = 8000
    private const val LOW = 65f
    private const val HIGH = 600f

    fun track(sound: FloatArray, rate: Int): FloatArray {
        val x = Sound.resample(sound, rate, R)
        val hop = (R * HOP).toInt(); val wide = R / 25; val a = (R / HIGH).toInt(); val b = (R / LOW).toInt()
        val n = x.size / hop; if (n == 0) return FloatArray(0)
        val top = x.maxOf { abs(it) }
        // Pour chaque instant, les meilleures périodes : le son s'y ressemble à lui-même, décalé d'autant.
        val hz = Array(n) { FloatArray(PICKS) }; val fit = Array(n) { FloatArray(PICKS) }
        val c = FloatArray(b + 2)
        for (k in 0 until n) {
            val s = k * hop - wide / 2 - b / 2; if (s < 0 || s + wide + b + 1 >= x.size) continue
            var e0 = 0f; for (i in 0 until wide) e0 += x[s + i] * x[s + i]
            if (sqrt(e0 / wide) < 0.012f * top) continue
            var e = 0f; for (i in 0 until wide) e += x[s + a - 1 + i] * x[s + a - 1 + i]
            for (t in a - 1..b + 1) {
                var d = 0f; for (i in 0 until wide) d += x[s + i] * x[s + t + i]
                c[t] = d / sqrt(e0 * e + 1e-9f)
                e += x[s + t + wide] * x[s + t + wide] - x[s + t] * x[s + t]; if (e < 0) e = 0f
            }
            for (t in a..b) if (c[t] > 0.45f && c[t] >= c[t - 1] && c[t] > c[t + 1]) {
                val bend = c[t - 1] - 2 * c[t] + c[t + 1]; val at = t + if (abs(bend) > 1e-6f) 0.5f * (c[t - 1] - c[t + 1]) / bend else 0f
                // À ressemblance égale, la période la plus courte : sinon on tombe une octave trop bas.
                val score = c[t] - 0.09f * ln(t / a.toFloat()) / ln(2f)
                val w = fit[k].indices.minBy { fit[k][it] }; if (score > fit[k][w]) { fit[k][w] = score; hz[k][w] = R / at }
            }
        }
        // Le chemin le plus régulier parmi ces hauteurs ; la dernière case veut dire « rien ne vibre ».
        val cost = Array(n) { FloatArray(PICKS + 1) }; val from = Array(n) { IntArray(PICKS + 1) }
        for (k in 0 until n) for (j in 0..PICKS) {
            val own = if (j == PICKS) 0.42f else if (hz[k][j] == 0f) 9f else 1f - fit[k][j]
            var best = Float.MAX_VALUE
            if (k == 0) best = 0f else for (i in 0..PICKS) {
                val step = if (i == PICKS && j == PICKS) 0f else if (i == PICKS || j == PICKS) 0.12f else if (hz[k][j] == 0f || hz[k - 1][i] == 0f) 9f else 1.6f * abs(ln(hz[k][j] / hz[k - 1][i]))
                if (cost[k - 1][i] + step < best) { best = cost[k - 1][i] + step; from[k][j] = i }
            }
            cost[k][j] = best + own
        }
        val out = FloatArray(n); var j = cost[n - 1].indices.minBy { cost[n - 1][it] }
        for (k in n - 1 downTo 0) { out[k] = if (j == PICKS) 0f else hz[k][j]; j = from[k][j] }
        return out
    }

    /** La hauteur habituelle, en hertz, ou 0 sans voix. */
    fun usual(track: FloatArray): Float = track.filter { it > 0 }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }

    private const val PICKS = 5
}
