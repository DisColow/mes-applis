package com.discolow.emdr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionTest {
    @Test
    fun allerRetourEnJson() {
        val s = Session(id = 42, start = 1000, title = "La réunion", image = "Tout le monde me regarde",
            negative = "Je suis nul(le)", positive = "Je suis quelqu'un de bien", vocStart = 2, sudStart = 6, body = "Ventre, Gorge")
        s.emotions.addAll(listOf("Honte", "Colère"))
        s.sets.add(SetNote(Phases.DESENSITIZATION, "chaleur dans la poitrine"))
        s.sets.add(SetNote(Phases.DESENSITIZATION, "plus calme", sud = 2))
        s.sets.add(SetNote(Phases.INSTALLATION, voc = 6))
        s.bodyClear = true
        s.status = Phases.STATUS_PARTIAL

        val back = Session.listFromJson(Session.listToJson(listOf(s))).single()
        assertEquals(s.toJson().toString(), back.toJson().toString())
        assertEquals(2, back.lastSud)
        assertEquals(6, back.lastVoc)
        assertEquals(listOf("Honte", "Colère"), back.emotions)
    }

    @Test
    fun valeursParDefautEtJsonAbime() {
        val s = Session(sudStart = 5, vocStart = 3)
        assertEquals(5, s.lastSud); assertEquals(3, s.lastVoc)
        assertNull(Session.fromJson(s.toJson()).bodyClear)
        assertEquals(0, Session.listFromJson("pas du json").size)
    }

    @Test
    fun retravaillerGardeLaCibleMaisPasLesMesures() {
        val s = Session(title = "X", negative = "N", positive = "P", sudStart = 7).apply { sets.add(SetNote(Phases.DESENSITIZATION, sud = 3)) }
        val again = s.again()
        assertEquals("X", again.title); assertEquals("P", again.positive)
        assertEquals(-1, again.sudStart); assertEquals(0, again.sets.size)
    }
}
