package com.discolow.defile.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin
import kotlin.random.Random

/** Fausses vidéos dessinées en mémoire, pour tester les détecteurs sans téléphone. */
class VisionTest {

    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    /** Une vidéo de [period] ms qui boucle : dégradé qui change + carré qui traverse l'écran. */
    private fun movingFrame(t: Long, period: Long, w: Int = 180, h: Int = 390): Pixels {
        val v = (t % period).toFloat() / period
        val px = IntArray(w * h)
        val sx = (v * (w - 40)).toInt()
        val sy = (h * 0.2f + sin(v * 6.28f) * h * 0.15f + h * 0.15f).toInt()
        for (y in 0 until h) for (x in 0 until w) {
            val base = ((x + y) * 0.4f + v * 200).toInt() % 256
            var c = rgb(base, (255 - base) / 2, (y * 255 / h))
            if (x in sx until sx + 40 && y in sy until sy + 40) c = rgb(255, 255, 255)
            px[y * w + x] = c
        }
        return Pixels(w, h, px)
    }

    /** Image presque fixe (visage qui parle) : seul un petit bout bouge un peu. */
    private fun stillFrame(t: Long, w: Int = 180, h: Int = 390): Pixels {
        val px = IntArray(w * h)
        val mouth = (sin(t / 150.0) * 4).toInt()
        for (y in 0 until h) for (x in 0 until w) {
            var c = rgb(120 + x / 3, 90 + y / 5, 80)
            if (x in 80..100 && y in (200 + mouth)..(205 + mouth)) c = rgb(40, 10, 10)
            px[y * w + x] = c
        }
        return Pixels(w, h, px)
    }

    private fun runLoop(frames: (Long) -> Pixels, until: Long, startJitter: Long = 0): Long? {
        val d = LoopDetector()
        var t = startJitter
        val rnd = Random(7)
        while (t < until) {
            if (d.feed(t, Fingerprint.of(frames(t)))) return t
            t += 400 + rnd.nextLong(-30, 30)
        }
        return null
    }

    @Test
    fun loopDetectedJustAfterRestart() {
        for (period in listOf(7_000L, 15_000L, 32_000L)) {
            val at = runLoop({ movingFrame(it, period) }, period * 3)
            assertNotNull("pas de boucle repérée pour $period ms", at)
            assertTrue("boucle trop tôt ($at) pour $period ms", at!! >= period)
            assertTrue("boucle trop tard ($at) pour $period ms", at <= period + 3_000)
        }
    }

    @Test
    fun loopDetectedWhateverTheSamplingPhase() {
        for (jitter in listOf(0L, 130L, 270L)) {
            val at = runLoop({ movingFrame(it, 11_000) }, 30_000, jitter)
            assertNotNull(at)
            assertTrue(at!! in 11_000..14_000)
        }
    }

    @Test
    fun stillVideoNeverLoops() {
        assertNull(runLoop({ stillFrame(it) }, 60_000))
    }

    @Test
    fun blackScreenIsFlat() {
        val p = Pixels(50, 100, IntArray(5000) { rgb(0, 0, 0) })
        assertTrue(Fingerprint.of(p).flat)
    }

    // --- Barre de progression ----------------------------------------------------------------

    /** Écran 540×1170 avec une vidéo texturée et une barre fine (rouge / gris) en bas. */
    private fun barFrame(fraction: Float?, seed: Int, w: Int = 540, h: Int = 1170, barY: Int = 1100): Pixels {
        val rnd = Random(seed)
        val px = IntArray(w * h) {
            val y = it / w
            val x = it % w
            rgb((x / 3 + rnd.nextInt(60)), (y / 6 + rnd.nextInt(60)), 90 + rnd.nextInt(60))
        }
        if (fraction != null) {
            val b = (fraction * w).toInt()
            for (y in barY until barY + 4) for (x in 0 until w) {
                px[y * w + x] = if (x < b) rgb(255, 0, 0) else {
                    val o = px[y * w + x] // gris translucide sur la vidéo
                    rgb(((o shr 16) and 0xFF) / 3 + 120, ((o shr 8) and 0xFF) / 3 + 120, (o and 0xFF) / 3 + 120)
                }
            }
        }
        return Pixels(w, h, px)
    }

    @Test
    fun scannerFindsTheBar() {
        val found = BarScanner.scan(barFrame(0.42f, 1), yFrom = 0)
        assertTrue(found.isNotEmpty())
        assertTrue(found.all { it.first in 1100..1103 })
        assertEquals(0.42f, found.first().second, 0.01f)
    }

    @Test
    fun scannerIgnoresPlainVideo() {
        assertTrue(BarScanner.scan(barFrame(null, 2)).isEmpty())
    }

    @Test
    fun trackerAnnouncesTheEnd() {
        val duration = 20_000L
        val tr = ProgressTracker()
        var t = 0L
        var etaSeen: Long? = null
        var ended: Long? = null
        var i = 0
        while (t < duration * 2 && ended == null) {
            val f = (t % duration).toFloat() / duration
            val c = BarScanner.scan(barFrame(f, i++))
            when (val ev = tr.feed(t, c)) {
                is ProgressTracker.Event.Ended -> ended = t
                is ProgressTracker.Event.Progress -> if (ev.etaMs != null && ev.etaMs!! <= 1200 && etaSeen == null) etaSeen = t + ev.etaMs!!
                null -> {}
            }
            t += 400
        }
        assertTrue(tr.following || ended != null)
        assertNotNull("pas d'estimation de fin", etaSeen)
        assertEquals(duration.toDouble(), etaSeen!!.toDouble(), 500.0)
        assertNotNull("fin non repérée", ended)
        assertTrue(ended!! in duration - 1_000..duration + 1_500)
    }

    @Test
    fun trackerIgnoresAStillLine() {
        val tr = ProgressTracker()
        for (i in 0 until 20) assertNull(tr.feed(i * 400L, BarScanner.scan(barFrame(0.3f, i))))
        assertFalse(tr.following)
    }

    @Test
    fun trackerUsesAccessibleRange() {
        val tr = ProgressTracker()
        var ev: ProgressTracker.Event? = null
        for (i in 0..18) ev = tr.feed(i * 500L, listOf(-1 to i * 0.05f))
        assertTrue(ev is ProgressTracker.Event.Progress)
        // La vidéo repart du début : c'est la fin.
        assertEquals(ProgressTracker.Event.Ended, tr.feed(9_500L, listOf(-1 to 0.01f)))
    }
}
