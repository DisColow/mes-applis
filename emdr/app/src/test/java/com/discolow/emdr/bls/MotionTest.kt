package com.discolow.emdr.bls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    private val p = 1.2

    @Test
    fun partDeLaGaucheEtAtteintLaDroiteAMiPeriode() {
        for (smooth in listOf(true, false)) {
            assertEquals(-1.0, Motion.position(0.0, p, smooth), 1e-9)
            assertEquals(1.0, Motion.position(p / 2, p, smooth), 1e-9)
            assertEquals(-1.0, Motion.position(p, p, smooth), 1e-9)
            assertEquals(0.0, Motion.position(p / 4, p, smooth), 1e-9)
        }
    }

    @Test
    fun resteEntreMoinsUnEtUn() {
        var t = 0.0
        while (t < 10) {
            val x = Motion.position(t, p, true)
            assertTrue(x in -1.0..1.0)
            t += 0.013
        }
    }

    @Test
    fun compteLesAllersRetoursEtLesBouts() {
        assertEquals(0, Motion.passesDone(1.19, p))
        assertEquals(1, Motion.passesDone(1.21, p))
        assertEquals(24, Motion.passesDone(Motion.duration(24, p), p))
        assertEquals(0L, Motion.edgeIndex(0.5, p))
        assertEquals(1L, Motion.edgeIndex(0.61, p))
        assertTrue(Motion.isLeft(0)); assertFalse(Motion.isLeft(1)); assertTrue(Motion.isLeft(2))
    }
}
