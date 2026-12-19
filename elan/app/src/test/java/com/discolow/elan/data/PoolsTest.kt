package com.discolow.elan.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoolsTest {
    @Test
    fun scoreDeZeroACent() {
        assertEquals(0, Pools.score(List(12) { 1 }))
        assertEquals(100, Pools.score(List(12) { 5 }))
        assertEquals(50, Pools.score(List(12) { 3 }))
    }

    @Test
    fun niveaux() {
        assertEquals("Tu respires", Pools.level(10).first)
        assertEquals("Sous contrainte", Pools.level(60).first)
        assertTrue(Pools.level(90).first.startsWith("La cage"))
    }

    @Test
    fun assezDeDefisPourChaqueIntensite() {
        for (l in Level.entries) assertTrue(Pools.dares.count { it.level == l } >= 12)
        assertTrue(Pools.nudges.size >= 15)
    }

    @Test
    fun bilanDuCarnet() {
        val list = listOf(
            Experiment(fearBefore = 8, fearAfter = 3, happened = 0, outcome = "rien"),
            Experiment(fearBefore = 6, fearAfter = 4, happened = 1, outcome = "bof"),
            Experiment(fearBefore = 7, fear = "pas encore fait"), // pas encore vécue : ignorée
        )
        val s = Stats.of(list)
        assertEquals(2, s.count)
        assertEquals(7.0, s.fearBefore!!, 0.001)
        assertEquals(3.5, s.fearAfter!!, 0.001)
        assertEquals(2, s.feared)
        assertEquals(0, s.happened)
        assertEquals(1, s.partly)
    }

    @Test
    fun identifiantsUniques() {
        val ids = List(50) { Ids.next() }
        assertEquals(50, ids.toSet().size)
    }
}
