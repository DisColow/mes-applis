package com.discolow.bouclier.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class DeckTest {
    private val ids = listOf("a", "b", "c", "d", "e")

    @Test
    fun chaqueCarteSortUneFoisParTour() {
        var state = ""
        var last: String? = null
        val r = Random(1)
        repeat(20) { round ->
            val seen = ArrayList<String>()
            repeat(ids.size) {
                val (id, rest) = Deck.draw(ids, state, last, r)
                seen.add(id); state = rest; last = id
            }
            assertEquals("tour $round", ids.toSet(), seen.toSet())
        }
    }

    @Test
    fun jamaisDeuxFoisDeSuite() {
        var state = ""
        var last: String? = null
        val r = Random(42)
        repeat(500) {
            val (id, rest) = Deck.draw(ids, state, last, r)
            assertNotEquals(last, id)
            state = rest; last = id
        }
    }

    @Test
    fun ignoreLesCartesDisparues() {
        val (id, rest) = Deck.draw(listOf("a", "b"), "zz,b,a", null, Random(0))
        assertEquals("b", id)
        assertEquals("a", rest)
    }

    @Test
    fun uneSeuleCarte() {
        assertEquals("a", Deck.draw(listOf("a"), "", "a").first)
    }
}
