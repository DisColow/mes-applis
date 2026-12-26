package com.discolow.traquevoix.audio

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Change la fréquence d'une voie au fil de l'eau : une vidéo de deux heures n'est jamais entière en mémoire. */
class Resampler(from: Int, to: Int) {
    private val same = from == to
    private val up: Int; private val down: Int; private val half: Int
    private val filters: Array<FloatArray>
    private var held = FloatArray(0)
    /** Rang, dans tout le son reçu, du premier échantillon de [held]. */
    private var first = 0L; private var received = 0L; private var sent = 0L

    init {
        var a = from; var b = to; while (b != 0) { val t = a % b; a = b; b = t }
        up = to / a; down = from / a
        val cut = minOf(1.0, to.toDouble() / from) * 0.96
        half = ceil(20 / cut).toInt()
        // Un filtre par décalage possible entre les deux grilles.
        filters = if (same) emptyArray() else Array(up) { p ->
            val shift = p.toDouble() / up
            val f = DoubleArray(2 * half) { i ->
                val t = i - half + 1 - shift
                val w = if (abs(t) >= half) 0.0 else cos(PI * t / (2 * half)).let { it * it }
                (if (abs(t) < 1e-9) cut else sin(PI * cut * t) / (PI * t)) * w
            }
            val sum = f.sum(); FloatArray(f.size) { (f[it] / sum).toFloat() }
        }
    }

    fun push(x: FloatArray, end: Boolean = false): FloatArray {
        if (same) return x
        held += x; received += x.size
        val total = if (end) received * up / down else maxOf(sent, (received - half) * up / down)
        val out = FloatArray((total - sent).toInt()) { i ->
            val at = (sent + i) * down; val f = filters[(at % up).toInt()]; val from = (at / up - half + 1 - first).toInt()
            var s = 0f; for (j in maxOf(0, -from) until minOf(f.size, held.size - from)) s += f[j] * held[from + j]
            s
        }
        sent = total
        val drop = (sent * down / up - half - first).coerceIn(0, held.size.toLong()).toInt()
        if (drop > 0) { held = held.copyOfRange(drop, held.size); first += drop }
        return out
    }
}

/** Un son d'une voie rangé sur le téléphone, en 16 bits, sans en-tête : on y lit n'importe quel passage sans tout charger. */
class Pcm(private val file: File, write: Boolean = false) : Closeable {
    private val f = RandomAccessFile(file, if (write) "rw" else "r").apply { if (write) setLength(0) }
    var size = f.length() / 2; private set

    fun add(x: FloatArray) {
        if (x.isEmpty()) return
        val b = ByteBuffer.allocate(x.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in x) b.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        f.write(b.array()); size += x.size
    }

    /** [n] échantillons à partir de [from] ; du silence au-delà du son. */
    fun read(from: Long, n: Int): FloatArray {
        val out = FloatArray(n); val a = from.coerceIn(0, size); val b = (from + n).coerceIn(a, size)
        if (b == a) return out
        val bytes = ByteArray(((b - a) * 2).toInt()); f.seek(a * 2); f.readFully(bytes)
        val s = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer(); val shift = (a - from).toInt()
        for (i in 0 until (b - a).toInt()) out[shift + i] = s[i] / 32768f
        return out
    }
    override fun close() = f.close()
}

object Sound {
    const val RATE = 44_100

    fun rms(x: FloatArray, a: Int = 0, b: Int = x.size): Float { var s = 0.0; for (i in a until b) s += x[i] * x[i]; return if (b > a) sqrt(s / (b - a)).toFloat() else 0f }

    /** La forme du son en [n] barres, de 0 à 1, à partir de volumes réguliers. */
    fun shape(e: FloatArray, n: Int): List<Float> {
        if (e.isEmpty()) return List(n) { 0f }
        val v = FloatArray(n) { i -> val a = (e.size.toLong() * i / n).toInt(); val b = maxOf(a + 1, (e.size.toLong() * (i + 1) / n).toInt()); rms(e, a, minOf(b, e.size)) }
        val m = maxOf(v.max(), 1e-4f); return v.map { Math.round(sqrt(it / m) * 100) / 100f }
    }

    /** Adoucit le début et la fin, pour qu'un passage coupé ne claque pas. */
    fun fade(x: FloatArray, n: Int): FloatArray { val k = minOf(n, x.size / 2); for (i in 0 until k) { val w = 0.5f - 0.5f * cos(PI * (i + 0.5) / k).toFloat(); x[i] *= w; x[x.size - 1 - i] *= w }; return x }

    fun header(samples: Long, rate: Int): ByteArray = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()).putInt((36 + samples * 2).toInt()).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        putInt(rate).putInt(rate * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt((samples * 2).toInt())
    }.array()
}
