package com.discolow.traquevoix.ia

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.discolow.traquevoix.audio.Sound
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt

/** Les trois modèles, contenus dans l'appli. [open] donne le contenu d'un fichier. */
class Models(open: (String) -> ByteArray) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val opt = OrtSession.SessionOptions().apply { setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4)); setCPUArenaAllocator(false) }
    private val separation = env.createSession(open(SEPARATION), opt)
    private val speakers = env.createSession(open(SPEAKERS), opt)
    private val print = env.createSession(open(PRINT), opt)

    private fun run(s: OrtSession, x: FloatBuffer, vararg shape: Long): FloatArray = OnnxTensor.createTensor(env, x, shape).use { t ->
        s.run(mapOf(s.inputNames.first() to t)).use { r -> val b = (r[0] as OnnxTensor).floatBuffer; FloatArray(b.remaining()).also { b.get(it) } }
    }

    // ---- 1. Séparer la voix de la musique (UVR MDX-Net) ----
    private val fft = Fft(SIZE); private val window = FloatArray(SIZE) { (0.5 - 0.5 * cos(2 * PI * it / SIZE)).toFloat() }
    private val weight = FloatArray(CHUNK + SIZE).also { w -> for (k in 0 until FRAMES) for (i in 0 until SIZE) w[k * HOP + i] += window[i] * window[i] }
    private val image = ByteBuffer.allocateDirect(4 * BINS * FRAMES * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    /** [left], [right] : [CHUNK] échantillons à 44 100 Hz. Rend la voix seule, sur une voie. */
    fun vocals(left: FloatArray, right: FloatArray): FloatArray {
        val pad = SIZE / 2; val re = FloatArray(SIZE); val im = FloatArray(SIZE); val x = FloatArray(4 * BINS * FRAMES)
        fun at(i: Int): Int { val j = i - pad; return if (j < 0) -j else if (j >= CHUNK) 2 * CHUNK - 2 - j else j }
        for (k in 0 until FRAMES) {
            // Les deux voies d'un coup : l'une dans la partie réelle, l'autre dans l'imaginaire.
            for (i in 0 until SIZE) { val j = at(k * HOP + i); re[i] = left[j] * window[i]; im[i] = right[j] * window[i] }
            fft.run(re, im)
            for (f in 3 until BINS) {
                val g = SIZE - f
                x[f * FRAMES + k] = (re[f] + re[g]) / 2; x[(BINS + f) * FRAMES + k] = (im[f] - im[g]) / 2
                x[(2 * BINS + f) * FRAMES + k] = (im[f] + im[g]) / 2; x[(3 * BINS + f) * FRAMES + k] = (re[g] - re[f]) / 2
            }
        }
        image.clear(); image.put(x); image.flip()
        val y = run(separation, image, 1, 4, BINS.toLong(), FRAMES.toLong())
        val out = FloatArray(CHUNK + SIZE)
        for (k in 0 until FRAMES) {
            re.fill(0f); im.fill(0f)
            for (f in 0 until BINS) {
                val a = (y[f * FRAMES + k] + y[(2 * BINS + f) * FRAMES + k]) / 2; val b = (y[(BINS + f) * FRAMES + k] + y[(3 * BINS + f) * FRAMES + k]) / 2
                // Transformée inverse : on conjugue l'entrée.
                re[f] = a; im[f] = -b; if (f > 0) { re[SIZE - f] = a; im[SIZE - f] = b }
            }
            fft.run(re, im)
            for (i in 0 until SIZE) out[k * HOP + i] += re[i] / SIZE * window[i]
        }
        return FloatArray(CHUNK) { out[it + pad] / maxOf(weight[it + pad], 1e-8f) * GAIN }
    }

    // ---- 2. Qui parle quand, dans dix secondes (pyannote) ----
    /** Pour chaque instant, un masque : bit 0, 1 et 2 pour chacune des trois voix possibles. */
    fun speakers(x: FloatArray): IntArray {
        val y = run(speakers, FloatBuffer.wrap(x), 1, 1, x.size.toLong())
        return IntArray(y.size / 7) { f -> MASKS[(0..6).maxBy { y[f * 7 + it] }] }
    }

    // ---- 3. L'empreinte d'une voix (WeSpeaker) ----
    private val small = Fft(512); private val hamming = FloatArray(400) { (0.54 - 0.46 * cos(2 * PI * it / 399)).toFloat() }
    private val mel: Array<Pair<Int, FloatArray>> = run {
        fun m(f: Double): Double { return 1127 * ln(1 + f / 700) }
        val low = m(20.0); val step = (m(8000.0) - low) / 81
        Array(80) { b ->
            val l = low + b * step; val c = l + step; val r = c + step
            val w = FloatArray(256) { val v = m(it * 16000.0 / 512); (if (v <= l || v >= r) 0.0 else if (v <= c) (v - l) / step else (r - v) / step).toFloat() }
            val a = w.indexOfFirst { it > 0 }; val z = w.indexOfLast { it > 0 }; a to w.copyOfRange(a, z + 1)
        }
    }

    /** [x] : de la voix à 16 000 Hz, une demi-seconde au moins. Rend 256 nombres, de longueur 1. */
    fun print(x: FloatArray): FloatArray {
        val n = 1 + (x.size - 400) / 160; val out = FloatArray(n * 80); val re = FloatArray(512); val im = FloatArray(512); val sum = DoubleArray(80)
        for (t in 0 until n) {
            var mean = 0f; for (i in 0 until 400) { re[i] = x[t * 160 + i] * 32768f; mean += re[i] }; mean /= 400
            for (i in 0 until 400) re[i] -= mean
            for (i in 399 downTo 1) { re[i] -= 0.97f * re[i - 1] }; re[0] -= 0.97f * re[0]
            for (i in 0 until 400) { re[i] *= hamming[i] }; re.fill(0f, 400); im.fill(0f)
            small.run(re, im)
            for (b in 0 until 80) { val (a, w) = mel[b]; var e = 0f; for (i in w.indices) e += w[i] * (re[a + i] * re[a + i] + im[a + i] * im[a + i]); val v = ln(maxOf(e, 1.1920929e-7f)); out[t * 80 + b] = v; sum[b] += v.toDouble() }
        }
        for (t in 0 until n) for (b in 0 until 80) out[t * 80 + b] -= (sum[b] / n).toFloat()
        return unit(run(print, FloatBuffer.wrap(out), 1, n.toLong(), 80))
    }

    override fun close() { separation.close(); speakers.close(); print.close(); opt.close() }

    companion object {
        const val SEPARATION = "separation.onnx"; const val SPEAKERS = "locuteurs.onnx"; const val PRINT = "empreinte.onnx"
        const val SIZE = 6144; const val HOP = 1024; const val FRAMES = 256; const val BINS = 2048; const val CHUNK = HOP * (FRAMES - 1); private const val GAIN = 1.035f
        private val MASKS = intArrayOf(0, 1, 2, 4, 3, 5, 6)
        fun unit(x: FloatArray): FloatArray { var s = 0.0; for (v in x) s += v * v; val k = (1 / maxOf(1e-9, sqrt(s))).toFloat(); return FloatArray(x.size) { x[it] * k } }
        fun likeness(a: FloatArray, b: FloatArray): Float { var s = 0f; for (i in a.indices) s += a[i] * b[i]; return s }
    }
}

/** Sépare la voix au fil de l'eau, par tranches d'environ 6 secondes. */
class Separator(private val m: Models) {
    private val edge = Models.SIZE / 2; private val step = Models.CHUNK - 2 * edge
    private val l = FloatArray(Models.CHUNK); private val r = FloatArray(Models.CHUNK)
    private var n = edge; private var total = 0L; private var sent = 0L

    fun push(left: FloatArray, right: FloatArray, out: (FloatArray) -> Unit) {
        var p = 0; total += left.size
        while (p < left.size) {
            val k = minOf(left.size - p, l.size - n); left.copyInto(l, n, p, p + k); right.copyInto(r, n, p, p + k); n += k; p += k
            if (n == l.size) { flush(out); l.copyInto(l, 0, step, l.size); r.copyInto(r, 0, step, r.size); n = 2 * edge }
        }
    }
    fun finish(out: (FloatArray) -> Unit) { while (sent < total) { l.fill(0f, n); r.fill(0f, n); flush(out); l.copyInto(l, 0, step, l.size); r.copyInto(r, 0, step, r.size); n = maxOf(0, n - step) } }

    private fun flush(out: (FloatArray) -> Unit) {
        // Une tranche muette n'a pas besoin du modèle.
        val quiet = Sound.rms(l) < 2e-4f && Sound.rms(r) < 2e-4f
        val y = if (quiet) FloatArray(Models.CHUNK) else m.vocals(l, r)
        val k = minOf(step.toLong(), total - sent).toInt(); sent += k; out(y.copyOfRange(edge, edge + k))
    }
}
