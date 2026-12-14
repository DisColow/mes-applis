package com.discolow.emdr.bls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TonesTest {
    private val rate = 44100
    private val period = 1.0

    /** Énergie (somme des |échantillons|) de chaque oreille sur [frames] trames à partir de [start]. */
    private fun energy(mode: Int, startSec: Double, seconds: Double): Pair<Long, Long> {
        val frames = (seconds * rate).toInt()
        val buf = ShortArray(frames * 2)
        Tones.fill(buf, (startSec * rate).toLong(), frames, rate, period, mode, smooth = true)
        var l = 0L; var r = 0L
        for (i in 0 until frames) { l += abs(buf[2 * i].toInt()); r += abs(buf[2 * i + 1].toInt()) }
        return l to r
    }

    @Test
    fun leBipDuDepartSonneAGaucheSeulement() {
        val (l, r) = energy(Tones.BEEPS, 0.0, Tones.BEEP_SECONDS)
        assertTrue(l > 0); assertEquals(0L, r)
    }

    @Test
    fun leBipDeMiPeriodeSonneADroiteSeulement() {
        val (l, r) = energy(Tones.BEEPS, period / 2, Tones.BEEP_SECONDS)
        assertEquals(0L, l); assertTrue(r > 0)
    }

    @Test
    fun silenceEntreLesBips() {
        val (l, r) = energy(Tones.BEEPS, 0.2, 0.2)
        assertEquals(0L, l); assertEquals(0L, r)
    }

    @Test
    fun leSonQuiSuitPasseDUneOreilleALAutre() {
        val (l1, r1) = energy(Tones.FOLLOW, 0.4, 0.02)  // près de la gauche… non : la boule va à droite à 0.5
        val (l2, r2) = energy(Tones.FOLLOW, 0.98, 0.02) // presque revenue à gauche
        assertTrue("à droite vers 0,4 s", r1 > l1)
        assertTrue("à gauche vers 1 s", l2 > r2)
    }

    @Test
    fun aucunSonEnModeMuet() {
        val (l, r) = energy(Tones.NONE, 0.0, 0.5)
        assertEquals(0L, l); assertEquals(0L, r)
    }
}
