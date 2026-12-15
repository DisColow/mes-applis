package com.discolow.bouclier.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {

    @Test
    fun chaqueSituationADesCartes() {
        for (s in Cards.situations) assertTrue("${s.id} : au moins 4 cartes", Cards.of(s.id).size >= 4)
    }

    @Test
    fun cartesBienFormees() {
        assertEquals("identifiants uniques", Cards.all.size, Cards.all.map { it.id }.toSet().size)
        val situations = Cards.situations.map { it.id }.toSet()
        for (c in Cards.all) {
            assertTrue(c.id, c.situation in situations)
            for (t in listOf(c.title, c.say, c.how, c.next, c.why)) assertTrue(c.id, t.isNotBlank())
        }
    }

    @Test
    fun situationsDangerAfficheesAvecLesNumeros() {
        val danger = Cards.situations.filter { it.danger }.map { it.id }
        assertEquals(listOf("menace", "physique"), danger)
    }

    @Test
    fun fichesUniquesEtRemplies() {
        for (list in listOf(Lessons.all, Techniques.all, Rights.all)) {
            assertEquals(list.size, list.map { it.id }.toSet().size)
            for (a in list) assertTrue(a.id, a.blocks.size >= 2)
        }
    }

    @Test
    fun chaqueScenarioAUneSeuleBonneReponse() {
        for (s in Training.all) {
            assertEquals(s.id, 3, s.answers.size)
            assertEquals(s.id, 1, s.answers.count { it.style == Style.ASSERTIVE })
            assertEquals(s.id, 3, s.answers.map { it.style }.toSet().size)
        }
    }

    @Test
    fun accords() {
        assertEquals("seul(e)", agree("seul{e}", 0))
        assertEquals("seul", agree("seul{e}", 1))
        assertEquals("seule", agree("seul{e}", 2))
        assertEquals("rien à changer", agree("rien à changer", 2))
    }

    @Test
    fun pasDAccoladeOubliee() {
        val texts = Cards.all.flatMap { listOf(it.title, it.say, it.how, it.next, it.why) } +
            listOf(Lessons.all, Techniques.all, Rights.all).flatten().flatMap { a ->
                listOf(a.title, a.summary) + a.blocks.flatMap { b ->
                    when (b) {
                        is Block.Para -> listOf(b.text); is Block.Head -> listOf(b.text)
                        is Block.Bullets -> b.items; is Block.Avoid -> b.items
                        is Block.Say -> b.lines; is Block.Note -> listOf(b.text)
                    }
                }
            } + Training.all.flatMap { s -> listOf(s.situation) + s.answers.flatMap { listOf(it.text, it.feedback) } }
        for (t in texts) assertFalse(t, agree(t, 1).contains('{') || agree(t, 1).contains('}'))
    }

    @Test
    fun phraseDuJourChangeChaqueJour() {
        val days = (0L until Mantras.all.size.toLong()).map { Mantras.ofDay(20000 + it) }
        assertEquals(Mantras.all.toSet(), days.toSet())
    }
}
