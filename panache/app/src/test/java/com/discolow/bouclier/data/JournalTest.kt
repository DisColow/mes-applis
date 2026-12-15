package com.discolow.bouclier.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalTest {

    @Test
    fun allerRetourJson() {
        val e = Entry(id = 5, date = 1_700_000_000_000, situation = "insulte", place = "Bureau", who = "Marc",
            words = "Il a dit : « t'es débile »", witnesses = "Julie", reaction = "Rien", feeling = 7, proof = "", learned = "La prochaine fois, je dis stop.")
        val back = Entry.parse(Entry.serialize(listOf(e))).single()
        assertEquals(e.toText(), back.toText())
        assertEquals(7, back.feeling)
        assertEquals("La prochaine fois, je dis stop.", back.learned)
    }

    @Test
    fun rapportChronologique() {
        val old = Entry(id = 1, date = 1_000_000_000_000, words = "premier")
        val recent = Entry(id = 2, date = 1_700_000_000_000, words = "second")
        val report = Entry.report(listOf(recent, old))
        assertTrue(report.indexOf("premier") < report.indexOf("second"))
        assertTrue(report.startsWith("Carnet des faits — 2 fait(s)"))
    }

    @Test
    fun texteLisible() {
        val t = Entry(date = 0, situation = "moquerie", words = "Imitation de ma voix").toText()
        assertTrue(t.contains("Situation : On se moque de moi"))
        assertTrue(t.contains("mots exacts) : Imitation de ma voix"))
    }

    @Test
    fun jsonAbimeDonneUnCarnetVide() {
        assertEquals(0, Entry.parse("pas du json").size)
    }
}
