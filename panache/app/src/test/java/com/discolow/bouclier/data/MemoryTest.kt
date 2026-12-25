package com.discolow.bouclier.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MemoryTest {
    @Test
    fun chaqueEtapeADeQuoiReviser() {
        for (s in Memory.steps) {
            val n = Memory.questions.getValue(s.id).size
            println("${s.id} : $n questions")
            assertTrue("${s.id} : $n", n >= 12)
            assertTrue(s.plans.size >= 3)
        }
        // Chaque question est rangée dans une seule étape.
        val all = Memory.questions.values.flatten()
        assertEquals(all.size, all.toSet().size)
        assertEquals(Memory.plans.size, Memory.plans.map { it.id }.toSet().size)
    }

    @Test
    fun lesFichesDuParcoursExistent() {
        val kinds = mapOf("LEARN" to Lessons.all, "REPLY" to Techniques.all, "SOCIAL" to Social.all, "RIGHTS" to Rights.all,
            "FLIRT" to Flirt.all, "APPROACH" to Approaches.all, "ATTITUDE" to Attitudes.all, "DATING" to Dating.all)
        for (s in Memory.steps) for (r in s.refs) {
            val (k, id) = r.split("/")
            if (k == "ESC") assertTrue(r, Escalation.steps.any { it.id == id })
            else assertTrue(r, kinds.getValue(k).any { it.id == id })
        }
    }

    @Test
    fun boitesDeLeitner() {
        var st = Memory.next(null, Recall.GOOD, 100)
        assertEquals(1, st.box); assertEquals(101, st.due)
        // Une deuxième réussite le même jour ne fait pas monter la carte.
        assertEquals(1, Memory.next(st, Recall.GOOD, 100).box)
        st = Memory.next(st, Recall.GOOD, 101)
        assertEquals(2, st.box); assertEquals(104, st.due)
        assertFalse(st.acquired)
        st = Memory.next(st, Recall.GOOD, 104)
        assertTrue(st.acquired); assertEquals(111, st.due)
        // « À peu près » : demain. Raté : on recommence au début.
        assertEquals(1, Memory.next(st, Recall.ALMOST, 111).box)
        val miss = Memory.next(st, Recall.MISSED, 111)
        assertEquals(0, miss.box); assertEquals(112, miss.due)
        assertEquals(st, CardState.parse(st.toString()))
    }

    @Test
    fun revisionDuJour() {
        val today = 500L
        // Rien de commencé : rien à revoir.
        assertTrue(Memory.daily(emptyMap(), today, 15).isEmpty())
        val step = Memory.steps[0]
        val first = Memory.fresh(step, emptySet(), Memory.FIRST_TEST)
        assertEquals(Memory.FIRST_TEST, first.size)
        val states = first.associateWith { CardState(1, today, today - 1) } +
            Memory.fresh(Memory.steps[3], emptySet(), 4).associateWith { CardState(2, today - 2, today - 5) } +
            ("q-inconnue" to CardState(1, today))
        val d = Memory.daily(states, today, 15, Random(1))
        // Les 10 cartes dues (pas la carte disparue), puis 5 nouvelles au plus.
        assertEquals(15, d.size)
        assertFalse("q-inconnue" in d)
        assertEquals(d.size, d.toSet().size)
        assertEquals(10, d.count { it in states })
        // Limite à 5 : seulement les plus en retard.
        val small = Memory.daily(states, today, 5, Random(1))
        assertEquals(5, small.size)
        assertEquals(4, small.count { states[it]?.due == today - 2 })
        // Entrelacement : pas deux cartes de la même étape à la suite tant qu'il y a le choix.
        val mix = Memory.interleave(first.take(3) + Memory.fresh(Memory.steps[3], emptySet(), 3), Random(2))
        assertTrue(mix.zipWithNext().all { (x, y) -> Memory.stepOf(x) != Memory.stepOf(y) })
        assertNotEquals(0, Memory.forecast(states, today, 7)[0])
    }

    @Test
    fun leQuizNeTournePlusEnRond() {
        val recent = QuizBank.of(QuizTheme.ESCALADE).take(20).map { it.id }
        val d = QuizBank.draw(QuizTheme.ESCALADE, 10, emptySet(), Random(3), recent)
        val fresh = QuizBank.of(QuizTheme.ESCALADE).size - 20
        assertEquals(minOf(10, fresh), d.count { it.id !in recent })
    }
}
