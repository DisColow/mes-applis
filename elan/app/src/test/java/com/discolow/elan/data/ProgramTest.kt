package com.discolow.elan.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramTest {

    @Test
    fun sixSemainesDeSeptJours() {
        assertEquals(42, Program.size)
        assertEquals(6, Program.weeks.size)
        Program.days.forEachIndexed { i, d ->
            assertEquals(i + 1, d.n)
            assertTrue("jour ${d.n}", d.title.isNotBlank() && d.declic.isNotBlank() && d.defi.isNotBlank() && d.question.isNotBlank())
        }
        for (w in 1..6) assertEquals(7, Program.days.count { it.week == w })
        assertTrue(Program.days.filter { it.bilan }.map { it.n } == listOf(7, 14, 21, 28, 35, 42))
    }

    @Test
    fun semaineQuatreToutEnExperiences() {
        // La semaine « Enfreindre en douceur » repose sur les expériences (sauf le bilan).
        assertTrue(Program.days.filter { it.week == 4 && !it.bilan }.all { it.experiment })
    }

    @Test
    fun auDebutSeulLeJourUnEstOuvert() {
        val s = Program.states(emptyMap(), today = 100, freeMode = false)
        assertEquals(DayState.OPEN, s[0])
        assertTrue(s.drop(1).all { it == DayState.LOCKED })
        assertEquals(1, Program.current(s))
    }

    @Test
    fun leJourSuivantSOuvreLeLendemain() {
        val closedToday = mapOf(1 to (true to 100L))
        val today = Program.states(closedToday, today = 100, freeMode = false)
        assertEquals(DayState.DONE, today[0])
        assertEquals(DayState.LOCKED, today[1])
        assertNull(Program.current(today))

        val tomorrow = Program.states(closedToday, today = 101, freeMode = false)
        assertEquals(DayState.OPEN, tomorrow[1])
        assertEquals(DayState.LOCKED, tomorrow[2])
        assertEquals(2, Program.current(tomorrow))
    }

    @Test
    fun passerUnJourOuvreAussiLeSuivant() {
        val s = Program.states(mapOf(1 to (false to 100L)), today = 102, freeMode = false)
        assertEquals(DayState.SKIPPED, s[0])
        assertEquals(DayState.OPEN, s[1])
    }

    @Test
    fun modeLibreOuvreTout() {
        val s = Program.states(mapOf(3 to (true to 100L)), today = 100, freeMode = true)
        assertEquals(DayState.DONE, s[2])
        assertEquals(41, s.count { it == DayState.OPEN })
        assertEquals(1, Program.current(s))
    }

    @Test
    fun programmeFini() {
        val all = (1..42).associateWith { (it % 3 != 0) to 50L }
        val s = Program.states(all, today = 100, freeMode = false)
        assertTrue(Program.finished(s))
        assertNull(Program.current(s))
        assertFalse(Program.finished(Program.states(emptyMap(), 100, false)))
    }
}
