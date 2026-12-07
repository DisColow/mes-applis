package fr.mesapplis.relance

import fr.mesapplis.relance.Logic.Bucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class LogicTest {

    @Test
    fun parseTimes() {
        assertEquals(listOf(LocalTime.of(9, 0), LocalTime.of(18, 0)), Logic.parseTimes("18h, 9h"))
        assertEquals(listOf(LocalTime.of(8, 30), LocalTime.of(13, 0)), Logic.parseTimes("8h30 ; 13:00"))
        assertEquals(listOf(LocalTime.of(9, 0)), Logic.parseTimes(""))
        assertEquals(listOf(LocalTime.of(9, 0)), Logic.parseTimes("99h"))
        assertEquals("8h30, 18h", Logic.formatTimes(Logic.parseTimes("18h 8h30")))
    }

    @Test
    fun lastSlot() {
        val times = listOf(LocalTime.of(9, 0), LocalTime.of(18, 0))
        val day = LocalDate.of(2026, 11, 23)
        assertEquals(day.atTime(9, 0), Logic.lastSlot(day.atTime(12, 0), times))
        assertEquals(day.atTime(18, 0), Logic.lastSlot(day.atTime(18, 0), times))
        assertEquals(day.minusDays(1).atTime(18, 0), Logic.lastSlot(day.atTime(7, 0), times))
    }

    @Test
    fun buckets() {
        val today = LocalDate.of(2026, 11, 23)
        assertEquals(Bucket.OVERDUE, Logic.bucket(today.minusDays(1), today, 7))
        assertEquals(Bucket.TODAY, Logic.bucket(today, today, 7))
        assertEquals(Bucket.UPCOMING, Logic.bucket(today.plusDays(7), today, 7))
        assertEquals(Bucket.LATER, Logic.bucket(today.plusDays(8), today, 7))
        assertEquals(Bucket.UNDATED, Logic.bucket(null, today, 7))
    }

    @Test
    fun dues() {
        assertEquals(LocalDate.of(2026, 11, 24), Logic.parseDue("2026-11-24T00:00:00.000Z"))
        assertNull(Logic.parseDue(null))
        assertNull(Logic.parseDue("n'importe"))
        assertEquals("2026-11-24T00:00:00.000Z", Logic.formatDue(LocalDate.of(2026, 11, 24)))
    }

    @Test
    fun relative() {
        val today = LocalDate.of(2026, 11, 23)
        assertEquals("demain", Logic.relative(today.plusDays(1), today))
        assertEquals("il y a 4 jours", Logic.relative(today.minusDays(4), today))
    }

    @Test
    fun day() {
        val s = LocalTime.of(8, 0)
        val e = LocalTime.of(21, 0)
        assertEquals(true, Logic.inDay(LocalTime.of(8, 0), s, e))
        assertEquals(true, Logic.inDay(LocalTime.of(20, 59), s, e))
        assertEquals(false, Logic.inDay(LocalTime.of(21, 0), s, e))
        assertEquals(false, Logic.inDay(LocalTime.of(3, 0), s, e))
        // Plage qui passe minuit (ex. 22h → 2h)
        assertEquals(true, Logic.inDay(LocalTime.of(1, 0), LocalTime.of(22, 0), LocalTime.of(2, 0)))
        assertEquals(false, Logic.inDay(LocalTime.of(12, 0), LocalTime.of(22, 0), LocalTime.of(2, 0)))
        assertEquals(LocalTime.of(21, 30), Logic.parseTime("21h30", s))
        assertEquals(s, Logic.parseTime("", s))
    }

    @Test
    fun doneMark() {
        assertEquals("✅ Appeler l'école", Logic.markDone("Appeler l'école"))
        assertEquals("✅ Appeler l'école", Logic.markDone("✅ Appeler l'école"))
        assertEquals(true, Logic.isMarkedDone(" ✅ X"))
        assertEquals(false, Logic.isMarkedDone("X ✅"))
        assertEquals("appeler l ecole", Logic.normalizeTitle("✅ Appeler  l'École !"))
        assertEquals(Logic.normalizeTitle("Réunion budget"), Logic.normalizeTitle("reunion BUDGET"))
    }

    @Test
    fun pickForReminder() {
        val today = LocalDate.of(2026, 12, 5)
        val tasks = listOf("sans1" to null, "demain" to today.plusDays(1), "retard" to today.minusDays(3),
            "sans2" to null, "auj" to today)
        val due = { t: Pair<String, LocalDate?> -> t.second }
        // Tout tient : datées par échéance (retard d'abord), puis sans date.
        assertEquals(listOf("retard", "auj", "demain", "sans1", "sans2"),
            Logic.pickForReminder(tasks, due, 0).map { it.first })
        // Plafond : les datées passent avant, les sans date tournent.
        assertEquals(listOf("retard", "auj", "demain", "sans1"), Logic.pickForReminder(tasks, due, 0, cap = 4).map { it.first })
        assertEquals(listOf("retard", "auj", "demain", "sans2"), Logic.pickForReminder(tasks, due, 1, cap = 4).map { it.first })
        assertEquals(listOf("retard", "auj"), Logic.pickForReminder(tasks, due, 0, cap = 2).map { it.first })
    }

    @Test
    fun morning() {
        val d = LocalDate.of(2026, 12, 7)
        val from = LocalTime.of(5, 0)
        val until = LocalTime.of(12, 0)
        assertEquals(false, Logic.morningPending(d.atTime(4, 59), from, until, -1))
        assertEquals(true, Logic.morningPending(d.atTime(7, 30), from, until, -1))
        assertEquals(true, Logic.morningPending(d.atTime(7, 30), from, until, d.minusDays(1).toEpochDay()))
        assertEquals(false, Logic.morningPending(d.atTime(7, 30), from, until, d.toEpochDay()))
        assertEquals(false, Logic.morningPending(d.atTime(12, 0), from, until, -1))
        assertEquals(15, Logic.readingSeconds(0))
        assertEquals(30, Logic.readingSeconds(10))
        assertEquals(90, Logic.readingSeconds(100))
    }

    @Test
    fun rotate() {
        val items = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("a", "b", "c"), Logic.rotate(items, 0, 3))
        assertEquals(listOf("d", "e", "a"), Logic.rotate(items, 1, 3))
        assertEquals(listOf("a"), Logic.rotate(listOf("a"), 7, 3))
        assertEquals(emptyList<String>(), Logic.rotate(emptyList<String>(), 2, 3))
    }
}
