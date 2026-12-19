package com.discolow.jeveux.domain

import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.notif.NudgeWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ProgramTest {
    @Test fun weeks() {
        assertEquals(0, Program.week(0, 100))
        assertEquals(1, Program.week(100, 100))
        assertEquals(1, Program.week(100, 106))
        assertEquals(2, Program.week(100, 107))
        assertEquals(8, Program.week(100, 155))
        assertEquals(9, Program.week(100, 156))
        assertEquals(9, Program.week(100, 500))
    }

    /** Chaque fiche : 3 phrases et un geste. */
    @Test fun sheets() {
        assertEquals(8, Program.sheets.size)
        for (s in Program.sheets + Program.free) {
            assertEquals(s.title, 3, s.sentences.size)
            assertTrue(s.gesture.isNotBlank())
        }
    }

    @Test fun delayUntil() {
        val now = LocalDateTime.of(2026, 12, 19, 7, 0)
        assertEquals(Duration.ofHours(1), Days.delayUntil(8 * 60, now))
        assertEquals(Duration.ofHours(23), Days.delayUntil(6 * 60, now))
    }

    @Test fun nudgeAfter3DaysOnce() {
        val s = Settings(onboarded = true, lastOpenDay = 100)
        assertFalse(NudgeWorker.shouldNudge(s, 102))
        assertTrue(NudgeWorker.shouldNudge(s, 103))
        assertFalse(NudgeWorker.shouldNudge(s.copy(lastNudgeDay = 103), 104))
        assertFalse(NudgeWorker.shouldNudge(s.copy(nudgeOn = false), 105))
    }

    @Test fun labels() {
        assertEquals("samedi 19 décembre", Days.label(java.time.LocalDate.of(2026, 12, 19).toEpochDay()))
        assertEquals("1er janv.", Days.shortLabel(java.time.LocalDate.of(2027, 1, 1).toEpochDay()))
    }
}
