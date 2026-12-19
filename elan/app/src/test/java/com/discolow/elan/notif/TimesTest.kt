package com.discolow.elan.notif

import com.discolow.elan.data.Store
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TimesTest {
    private fun minutesOf(t: Long) = Calendar.getInstance().apply { timeInMillis = t }.let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

    @Test
    fun rappelQuotidien() {
        val day = Store.today()
        val eight = Times.at(day, 8 * 60)
        assertEquals(Times.at(day, 9 * 60), Times.nextDaily(eight, 9 * 60))
        // Déjà passé : demain.
        val ten = Times.at(day, 10 * 60)
        val next = Times.nextDaily(ten, 9 * 60)
        assertEquals(day + 1, Store.today(next))
        assertEquals(9 * 60, minutesOf(next))
    }

    @Test
    fun questionsSurprisesDansLaFenetre() {
        for (d in 20000L..20060L) for (n in 1..3) {
            val m = Times.nudgeMinutes(d, n)
            assertEquals(n, m.size)
            assertTrue(m.all { it in Times.NUDGE_START until Times.NUDGE_END })
            assertEquals(m.sorted(), m)
            assertEquals(m, Times.nudgeMinutes(d, n)) // toujours les mêmes pour un jour donné
        }
        assertTrue(Times.nudgeMinutes(20000, 0).isEmpty())
    }

    @Test
    fun prochaineQuestion() {
        val day = Store.today()
        assertNull(Times.nextNudge(Times.at(day, 8 * 60), 0))
        val morning = Times.at(day, 8 * 60)
        val first = Times.nextNudge(morning, 2)!!
        assertEquals(day, Store.today(first))
        assertEquals(Times.nudgeMinutes(day, 2)[0], minutesOf(first))
        val night = Times.at(day, 22 * 60)
        val tomorrow = Times.nextNudge(night, 2)!!
        assertEquals(day + 1, Store.today(tomorrow))
    }
}
