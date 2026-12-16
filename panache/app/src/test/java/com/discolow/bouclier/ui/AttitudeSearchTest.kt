package com.discolow.bouclier.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AttitudeSearchTest {
    @Test
    fun rechercheSansAccentNiMajuscule() {
        val r = searchVerdicts("BISE")
        assertTrue(r.isNotEmpty())
        assertTrue(r.first().verdict.action.lowercase().contains("bise"))
        assertTrue(searchVerdicts("telephone").isNotEmpty())
    }

    @Test
    fun tousLesMotsComptent() {
        assertTrue(searchVerdicts("partir soirée").all { f -> listOf("partir", "soir").all { (f.verdict.action + f.verdict.why + f.verdict.how + f.article.title).lowercase().contains(it) } })
        assertEquals(0, searchVerdicts("xyzzy").size)
        assertEquals(0, searchVerdicts("  ").size)
        assertTrue(searchVerdicts("partir").none { it.verdict.action.startsWith("Elle ") })
    }

    @Test
    fun chercheDansToutesLesRubriques() {
        val kinds = allVerdicts().map { it.kind }.toSet()
        assertEquals(setOf(Kind.ATTITUDE, Kind.SOCIAL, Kind.APPROACH, Kind.DATING), kinds)
    }
}
