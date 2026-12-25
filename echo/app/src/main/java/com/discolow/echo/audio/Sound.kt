package com.discolow.echo.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** Calculs sur le son : une voie, des nombres entre -1 et 1. */
object Sound {
    /** Change la fréquence d'échantillonnage, en retirant ce que la nouvelle ne peut pas contenir. */
    fun resample(x: FloatArray, from: Int, to: Int): FloatArray {
        if (from == to || x.isEmpty()) return x
        var a = from; var b = to; while (b != 0) { val t = a % b; a = b; b = t }
        val up = to / a; val down = from / a
        val cut = minOf(1.0, to.toDouble() / from) * 0.96
        val half = ceil(20 / cut).toInt()
        // Un filtre par décalage possible entre les deux grilles.
        val filters = Array(up) { p ->
            val shift = p.toDouble() / up
            val f = DoubleArray(2 * half) { i ->
                val t = i - half + 1 - shift
                val w = if (abs(t) >= half) 0.0 else cos(PI * t / (2 * half)).let { it * it }
                val s = if (abs(t) < 1e-9) cut else sin(PI * cut * t) / (PI * t)
                s * w
            }
            val sum = f.sum(); FloatArray(f.size) { (f[it] / sum).toFloat() }
        }
        return FloatArray((x.size.toLong() * up / down).toInt()) { n ->
            val at = n.toLong() * down; val k = (at / up).toInt(); val f = filters[(at % up).toInt()]
            var s = 0f; val first = k - half + 1
            for (i in maxOf(0, -first) until minOf(f.size, x.size - first)) s += f[i] * x[first + i]
            s
        }
    }

    fun rms(x: FloatArray, a: Int = 0, b: Int = x.size): Float { var s = 0.0; for (i in a until b) s += x[i] * x[i]; return if (b > a) sqrt(s / (b - a)).toFloat() else 0f }

    /** Les passages où quelqu'un parle, mis bout à bout, et l'écart en décibels entre la voix et le fond. */
    class Speech(val sound: FloatArray, val clean: Float, val clipped: Boolean)

    fun speech(x: FloatArray, rate: Int): Speech {
        val n = rate / 50
        val e = FloatArray(x.size / n) { rms(x, it * n, it * n + n) }
        if (e.isEmpty()) return Speech(FloatArray(0), 0f, false)
        val sorted = e.sortedArray()
        val loud = sorted[(sorted.size * 92) / 100]; val floor = sorted[sorted.size / 12]
        if (loud < 1e-4f) return Speech(FloatArray(0), 0f, false)
        val limit = maxOf(loud * 0.06f, minOf(floor * 2f, loud * 0.3f))
        val keep = BooleanArray(e.size)
        // Un quart de seconde autour de chaque passage : les attaques et les fins de mots sont faibles.
        for (i in e.indices) if (e[i] > limit) for (j in maxOf(0, i - 6)..minOf(e.size - 1, i + 12)) keep[j] = true
        val out = FloatArray(keep.count { it } * n); var p = 0
        for (i in e.indices) if (keep[i]) { x.copyInto(out, p, i * n, i * n + n); p += n }
        return Speech(out, 20 * log10(loud / maxOf(floor, 1e-5f)), x.count { abs(it) > 0.985f } > x.size / 500)
    }

    /** Découpe en morceaux d'environ [seconds] secondes, sans reste trop court. */
    fun pieces(x: FloatArray, rate: Int, seconds: Float = 6f): List<FloatArray> {
        val k = maxOf(1, (x.size / (rate * seconds) + 0.35f).toInt())
        return List(k) { x.copyOfRange((x.size.toLong() * it / k).toInt(), (x.size.toLong() * (it + 1) / k).toInt()) }
    }

    /** La forme du son en [n] barres, de 0 à 1. */
    fun shape(x: FloatArray, n: Int = 56): List<Float> {
        val e = FloatArray(n) { rms(x, (x.size.toLong() * it / n).toInt(), (x.size.toLong() * (it + 1) / n).toInt()) }
        val m = maxOf(e.max(), 1e-4f)
        return e.map { Math.round(sqrt(it / m) * 100) / 100f }
    }

    fun saveWav(f: File, x: FloatArray, rate: Int) {
        val b = ByteBuffer.allocate(44 + x.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + x.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        b.putInt(rate).putInt(rate * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(x.size * 2)
        for (v in x) b.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        val part = File(f.path + ".part"); part.writeBytes(b.array()); if (!part.renameTo(f)) { f.delete(); part.renameTo(f) }
    }

    /** Lit un fichier écrit par [saveWav]. */
    fun loadWav(f: File): ShortArray { val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN); b.position(44); return ShortArray(b.remaining() / 2).also { b.asShortBuffer().get(it) } }
}
