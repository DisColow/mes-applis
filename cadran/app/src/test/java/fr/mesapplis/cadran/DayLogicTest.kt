package fr.mesapplis.cadran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DayLogicTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val day = LocalDate.of(2026, 11, 30)

    private fun at(d: LocalDate, h: Int, m: Int = 0) =
        LocalDateTime.of(d, java.time.LocalTime.of(h, m)).atZone(paris).toInstant().toEpochMilli()

    private fun ev(id: Long, sh: Int, sm: Int, eh: Int, em: Int, d: LocalDate = day) =
        Event(id, "E$id", at(d, sh, sm), at(d, eh, em), 0)

    @Test fun placesSimpleEvent() {
        val p = DayLogic.place(listOf(ev(1, 9, 0, 10, 30)), day, paris).single()
        assertEquals(540, p.startMin)
        assertEquals(630, p.endMin)
        assertEquals(0, p.lane)
        assertEquals("09:00 – 10:30", DayLogic.rangeLabel(p))
    }

    @Test fun overlappingEventsGoOnDifferentLanes() {
        val p = DayLogic.place(listOf(ev(1, 9, 0, 11, 0), ev(2, 10, 0, 12, 0), ev(3, 11, 0, 13, 0)), day, paris)
            .associateBy { it.event.id }
        assertEquals(0, p[1]!!.lane)
        assertEquals(1, p[2]!!.lane)
        // Commence quand le premier finit : il reprend la piste libérée.
        assertEquals(0, p[3]!!.lane)
    }

    @Test fun clipsEventsCrossingMidnight() {
        val e = Event(1, "Nuit", at(day.minusDays(1), 22), at(day, 7), 0)
        val e2 = Event(2, "Soirée", at(day, 23), at(day.plusDays(1), 2), 0)
        val p = DayLogic.place(listOf(e, e2), day, paris).associateBy { it.event.id }
        assertEquals(0, p[1]!!.startMin)
        assertEquals(420, p[1]!!.endMin)
        assertTrue(p[1]!!.startsBefore)
        assertEquals(1380, p[2]!!.startMin)
        assertEquals(1440, p[2]!!.endMin)
        assertTrue(p[2]!!.endsAfter)
        assertEquals("← 00:00 – 07:00", DayLogic.rangeLabel(p[1]!!))
        assertEquals("23:00 – 24:00 →", DayLogic.rangeLabel(p[2]!!))
    }

    @Test fun ignoresOtherDaysAndAllDay() {
        val other = ev(1, 9, 0, 10, 0, day.plusDays(1))
        val allDay = Event(2, "Férié", 0, 0, 0, allDay = true)
        assertTrue(DayLogic.place(listOf(other, allDay), day, paris).isEmpty())
    }

    @Test fun zeroLengthEventIsVisible() {
        val p = DayLogic.place(listOf(ev(1, 14, 0, 14, 0)), day, paris).single()
        assertEquals(840, p.startMin)
        assertEquals(845, p.endMin)
    }

    @Test fun dstDayUsesWallClock() {
        // 29 mars 2026 : passage à l'heure d'été (la journée ne dure que 23 h).
        val dst = LocalDate.of(2026, 3, 29)
        val p = DayLogic.place(listOf(ev(1, 9, 0, 10, 0, dst)), dst, paris).single()
        assertEquals(540, p.startMin)
        assertEquals(600, p.endMin)
    }

    @Test fun allDayEventsAreInUtc() {
        val s = day.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val e = Event(1, "Vacances", s, s + 3 * 86_400_000L, 0, allDay = true)
        assertEquals(1, DayLogic.allDay(listOf(e), day).size)
        assertEquals(1, DayLogic.allDay(listOf(e), day.plusDays(2)).size)
        assertEquals(0, DayLogic.allDay(listOf(e), day.plusDays(3)).size)
    }

    @Test fun anglesRoundTrip() {
        assertEquals(0f, DayLogic.angleOf(0f, false), 0.001f)
        assertEquals(90f, DayLogic.angleOf(360f, false), 0.001f)
        assertEquals(180f, DayLogic.angleOf(720f, false), 0.001f)
        assertEquals(0f, DayLogic.angleOf(720f, true), 0.001f)
        assertEquals(180f, DayLogic.angleOf(0f, true), 0.001f)
        for (m in listOf(0f, 15f, 359f, 721f, 1439f)) {
            assertEquals(m, DayLogic.minutesAt(DayLogic.angleOf(m, false), false), 0.01f)
            assertEquals(m, DayLogic.minutesAt(DayLogic.angleOf(m, true), true), 0.01f)
        }
        assertEquals(1080f, DayLogic.minutesAt(-90f, false), 0.01f)
    }

    @Test fun hitFindsEventOnLane() {
        val placed = DayLogic.place(listOf(ev(1, 9, 0, 11, 0), ev(2, 10, 0, 12, 0)), day, paris)
        assertEquals(1L, DayLogic.hit(placed, 0, 600f)!!.event.id)
        assertEquals(2L, DayLogic.hit(placed, 1, 600f)!!.event.id)
        assertNull(DayLogic.hit(placed, 0, 700f))
    }

    @Test fun busyMinutesMergesOverlaps() {
        val placed = DayLogic.place(listOf(ev(1, 9, 0, 11, 0), ev(2, 10, 0, 12, 0), ev(3, 14, 0, 15, 0)), day, paris)
        assertEquals(240, DayLogic.busyMinutes(placed))
    }

    @Test fun labels() {
        assertEquals("45 min", DayLogic.durationLabel(45))
        assertEquals("2 h", DayLogic.durationLabel(120))
        assertEquals("1 h 05", DayLogic.durationLabel(65))
        assertEquals("Lundi 30 novembre", DayLogic.dayTitle(day, day))
        assertEquals("Vendredi 1 janvier 2027", DayLogic.dayTitle(LocalDate.of(2027, 1, 1), day))
        assertEquals("Demain", DayLogic.relativeLabel(day.plusDays(1), day))
        assertEquals(2440588, DayLogic.julianDay(LocalDate.of(1970, 1, 1)))
    }
}
