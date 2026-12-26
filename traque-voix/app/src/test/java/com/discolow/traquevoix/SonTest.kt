package com.discolow.traquevoix

import com.discolow.traquevoix.audio.*
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ia.*
import com.discolow.traquevoix.work.Engine
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.*
import kotlin.random.Random

class SonTest {
    @Test fun fourier() { for (n in listOf(512, 6144)) {
        val r = Random(3); val x = FloatArray(n) { r.nextFloat() - 0.5f }; val y = FloatArray(n) { r.nextFloat() - 0.5f }; val re = x.copyOf(); val im = y.copyOf(); val f = Fft(n); f.run(re, im)
        for (k in listOf(0, 1, 7, n / 3, n - 1)) { var a = 0.0; var b = 0.0; for (i in 0 until n) { val w = -2 * PI * k * i / n; a += x[i] * cos(w) - y[i] * sin(w); b += x[i] * sin(w) + y[i] * cos(w) }; assertEquals(a, re[k].toDouble(), 2e-3); assertEquals(b, im[k].toDouble(), 2e-3) }
        for (i in 0 until n) im[i] = -im[i]; f.run(re, im); for (i in 0 until n) { assertEquals(x[i], re[i] / n, 1e-5f); assertEquals(y[i], -im[i] / n, 1e-5f) }
    } }

    @Test fun frequence() {
        // Par blocs de tailles irrégulières, le résultat est une sinusoïde intacte et de la bonne durée.
        for ((from, to) in listOf(48_000 to 44_100, 44_100 to 16_000, 8_000 to 44_100, 44_100 to 44_100)) {
            val x = FloatArray(from * 2) { sin(2 * PI * 440 * it / from).toFloat() }; val s = Resampler(from, to); val r = Random(1); var y = FloatArray(0); var p = 0
            while (p < x.size) { val k = min(x.size - p, r.nextInt(1, 5000)); y += s.push(x.copyOfRange(p, p + k)); p += k }; y += s.push(FloatArray(0), true)
            assertEquals(to * 2, y.size); for (i in 300 until y.size - 300) assertEquals("$from vers $to, $i", sin(2 * PI * 440 * i / to).toFloat(), y[i], 0.003f)
        }
    }

    @Test fun fichierBrut() { val f = File.createTempFile("son", ".pcm"); Pcm(f, true).use { it.add(FloatArray(1000) { i -> i / 2000f }); it.add(FloatArray(10)) }
        Pcm(f).use { assertEquals(1010L, it.size); val y = it.read(-5, 20); assertEquals(0f, y[4], 0f); assertEquals(5 / 2000f, y[10], 1e-4f); assertEquals(0f, it.read(5000, 3)[0], 0f) }; f.delete() }

    private fun one(i: Int, mix: Float = 0f) = Models.unit(FloatArray(256) { if (it == i) 1f else if (it == 200) mix else 0f })
    private fun hunt(vararg t: Turn) = Hunt("h", "Essai", "p", 0, listOf(Media("m", "", "a.mp4", true, null, 60f, emptyList(), listOf(Group(one(0), 20f), Group(one(1), 20f), Group(Models.unit(FloatArray(256) { i -> if (i == 0) 0.4f else if (i == 9) 0.917f else 0f }), 5f)), t.toList())))
    private val nath = Person("p", "Nath", 0, listOf(Sample("s", "x", 9f, one(0))))

    @Test fun jugement() {
        val h = hunt(Turn(1f, 3f, 0, one(0), 0f), Turn(3.1f, 5f, 0, one(0), 0f), Turn(6f, 8f, 1, one(1), 0f), Turn(9f, 11f, 2, Models.unit(FloatArray(256) { i -> if (i == 0) 0.4f else if (i == 9) 0.917f else 0f }), 0f))
        val m = h.medias[0]; assertEquals(listOf(Level.YES, Level.YES, Level.NO, Level.MAYBE), Judge.judge(h, m, nath).map { it.level })
        // Deux passages qui s'enchaînent restent d'un seul tenant.
        assertEquals(1, Engine.pieces(h, nath).size)
        val k = h.copy(medias = listOf(m.copy(choices = mapOf(0 to false, 2 to true)))); assertEquals(listOf(Level.NO, Level.YES, Level.YES, Level.MAYBE), Judge.judge(k, m.copy(choices = mapOf(0 to false, 2 to true)), nath).map { it.level })
        assertEquals(2, Engine.pieces(k, nath).size); assertNotEquals(Judge.key(h, nath), Judge.key(k, nath)); assertTrue(Judge.judge(h, m, null).all { it.level == Level.NO })
    }

    @Test fun empreinteRangee() { val s = Sample("a", "b", 3f, one(4, 0.3f)); val j = kotlinx.serialization.json.Json; val t = j.decodeFromString<Sample>(j.encodeToString(s)); assertEquals(1f, Models.likeness(s.print, t.print), 1e-3f) }
}
