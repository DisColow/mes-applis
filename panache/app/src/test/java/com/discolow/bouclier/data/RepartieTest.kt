package com.discolow.bouclier.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepartieTest {

    @Test
    fun chaquePiqueAUneReponseDeChaqueSorte() {
        assertEquals(Repartie.piques.size, Repartie.piques.map { it.id }.toSet().size)
        for (p in Repartie.piques) {
            assertEquals(p.id, Riposte.Kind.entries.toSet(), p.answers.map { it.kind }.toSet())
            assertEquals(p.id, 3, p.answers.size)
        }
    }

    @Test
    fun recettesValides() {
        val ids = Repartie.recipes.map { it.id }.toSet()
        for (p in Repartie.piques) p.answers.mapNotNull { it.recipe }.forEach { assertTrue(p.id, it in ids) }
        // Une bonne réponse sans recette (chef, inconnu) doit expliquer pourquoi.
        for (p in Repartie.piques) if (p.good.recipe == null) assertTrue(p.id, p.good.note != null)
    }

    @Test
    fun chaqueRecetteAAssezDePiquesPourSEntrainer() {
        for (r in Repartie.recipes) assertTrue(r.id, Repartie.piques.count { it.good.recipe == r.id } >= 3)
    }

    @Test
    fun assezDePiquesPourUneSerie() {
        assertTrue(Repartie.piques.size >= 24)
        assertEquals(Repartie.jokers.size, Repartie.jokers.toSet().size)
    }

    @Test
    fun retoursToujoursRemplis() {
        for (p in Repartie.piques) for (r in p.answers) {
            val f = Repartie.feedback(r)
            assertTrue(p.id, f.isNotBlank())
            assertFalse(p.id, agree(f, 1).contains('{'))
        }
    }
}
