package com.discolow.traquevoix.ia

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Transformée de Fourier pour les tailles 2^k et 3 × 2^k (6144 pour la séparation, 512 pour les empreintes). */
class Fft(private val n: Int) {
    private val by3 = n % 3 == 0
    private val m = if (by3) n / 3 else n
    private val c = FloatArray(m / 2) { cos(2 * PI * it / m).toFloat() }
    private val s = FloatArray(m / 2) { -sin(2 * PI * it / m).toFloat() }
    private val order = IntArray(m).also { r -> val bits = Integer.numberOfTrailingZeros(m); for (i in 0 until m) r[i] = if (bits == 0) 0 else Integer.reverse(i) ushr (32 - bits) }
    private val cn = if (by3) FloatArray(n) { cos(2 * PI * it / n).toFloat() } else c
    private val sn = if (by3) FloatArray(n) { -sin(2 * PI * it / n).toFloat() } else s
    private val pr = Array(3) { FloatArray(if (by3) m else 0) }; private val pi = Array(3) { FloatArray(if (by3) m else 0) }

    init { require(Integer.bitCount(m) == 1) }

    /** Calcule sur place. */
    fun run(re: FloatArray, im: FloatArray) {
        if (!by3) { two(re, im); return }
        for (i in 0 until m) for (k in 0..2) { pr[k][i] = re[3 * i + k]; pi[k][i] = im[3 * i + k] }
        for (k in 0..2) two(pr[k], pi[k])
        for (k in 0 until n) {
            val i = k % m; val b = 2 * k % n
            val r1 = pr[1][i]; val i1 = pi[1][i]; val r2 = pr[2][i]; val i2 = pi[2][i]
            re[k] = pr[0][i] + r1 * cn[k] - i1 * sn[k] + r2 * cn[b] - i2 * sn[b]
            im[k] = pi[0][i] + r1 * sn[k] + i1 * cn[k] + r2 * sn[b] + i2 * cn[b]
        }
    }

    private fun two(re: FloatArray, im: FloatArray) {
        for (i in 0 until m) { val j = order[i]; if (j > i) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var size = 2
        while (size <= m) {
            val h = size / 2; val step = m / size; var a = 0
            while (a < m) {
                for (k in 0 until h) {
                    val wr = c[k * step]; val wi = s[k * step]; val p = a + k; val q = p + h
                    val tr = re[q] * wr - im[q] * wi; val ti = re[q] * wi + im[q] * wr
                    re[q] = re[p] - tr; im[q] = im[p] - ti; re[p] += tr; im[p] += ti
                }
                a += size
            }
            size *= 2
        }
    }
}
