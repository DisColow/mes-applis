package com.discolow.jeveux.domain

import com.discolow.jeveux.data.Category
import com.discolow.jeveux.data.Content
import com.discolow.jeveux.data.DayRecord
import com.discolow.jeveux.data.DayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PickerTest {
    private val all = Content.parseChallenges(File("src/main/assets/defis.json").readText())
    private val byId = all.associateBy { it.id }
    private val start = 20_000L

    @Test fun week1IsLevel1Only() {
        for (d in 0L until 7) assertEquals(1, Picker.pick(all, emptyList(), 1, start + d).niveau)
    }

    @Test fun weeks3and4AreFirstTimes() {
        for (w in 3..4) for (d in 0L until 7) assertEquals(Category.PREMIERE_FOIS, Picker.pick(all, emptyList(), w, start + d).categorie)
    }

    @Test fun weeks5and6AreSocialLevel2or3() {
        for (w in 5..6) for (d in 0L until 7) {
            val c = Picker.pick(all, emptyList(), w, start + d)
            assertEquals(Category.OSER_AUTRES, c.categorie)
            assertTrue(c.niveau in 2..3)
        }
    }

    @Test fun sameDaySameChallenge() {
        assertEquals(Picker.pick(all, emptyList(), 2, start).id, Picker.pick(all, emptyList(), 2, start).id)
    }

    @Test fun anotherGivesSomethingElse() {
        val first = Picker.pick(all, emptyList(), 1, start)
        val next = Picker.pick(all, emptyList(), 1, start, swaps = 1, exclude = setOf(first.id))
        assertNotEquals(first.id, next.id)
    }

    @Test fun noRepeatOverAWholeProgram() {
        val history = mutableListOf<DayRecord>()
        for (d in 0L until 56) {
            val day = start + d
            val c = Picker.pick(all, history, Program.week(start, day), day)
            assertTrue("$day : ${c.id} déjà vu", history.none { it.challengeId == c.id && it.day >= day - 45 })
            history.add(0, DayRecord(day, c.id, DayStatus.FAIT))
        }
    }

    @Test fun freeModeAdjustsLevel() {
        val easy = all.filter { it.niveau == 2 }
        val doneStreak = (1L..8).map { DayRecord(start - it, easy[it.toInt()].id, DayStatus.FAIT) }
        assertEquals(3, Picker.freeLevel(doneStreak, byId, start))
        val skipped = (1L..8).map { DayRecord(start - it, easy[it.toInt()].id, DayStatus.PAS_AUJOURDHUI) }
        assertEquals(1, Picker.freeLevel(skipped, byId, start))
        assertEquals(2, Picker.freeLevel(emptyList(), byId, start))
    }
}
