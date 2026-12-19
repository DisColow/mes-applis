package com.discolow.jeveux.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()
    private val challenges = Content.parseChallenges(asset("defis.json"))

    @Test fun atLeast150() = assertTrue("${challenges.size} défis", challenges.size >= 150)

    @Test fun uniqueIdsAndTexts() {
        assertEquals(challenges.size, challenges.map { it.id }.toSet().size)
        assertEquals(challenges.size, challenges.map { it.doux }.toSet().size)
        assertEquals(challenges.size, challenges.map { it.coach }.toSet().size)
    }

    @Test fun everyCategoryHasEveryLevel() {
        for (c in Category.entries) for (n in 1..5) {
            assertTrue("$c niveau $n", challenges.count { it.categorie == c && it.niveau == n } >= 3)
        }
    }

    @Test fun twoPhrasings() {
        for (c in challenges) {
            assertTrue(c.id, c.niveau in 1..5)
            assertTrue(c.id, c.doux.length in 15..160 && c.coach.length in 15..160)
            assertTrue(c.id, c.doux != c.coach)
        }
    }

    /** Ni jargon new age, ni culpabilisation. */
    @Test fun tone() {
        val banned = listOf(
            "univers", "vibration", "énergie", "chakra", "manifest", "abondance", "lâcher-prise", "lâcher prise",
            "aligné", "âme", "karma", "tu dois", "il faut", "échoué", "échec", "honte à", "paresseu",
        )
        val all = challenges.flatMap { listOf(it.id to it.doux, it.id to it.coach) } +
            rights().map { "droit" to it } + ideas().map { "idée" to it }
        for ((id, t) in all) for (b in banned) assertTrue("$id contient « $b » : $t", !t.lowercase().contains(b))
    }

    private fun rights() = Json.parseToJsonElement(asset("droits.json")).jsonObject["droits"]!!.jsonArray.map { it.jsonPrimitive.content }
    private fun ideas() = Json.parseToJsonElement(asset("premieres_fois.json")).jsonObject["idees"]!!.jsonArray.map { it.jsonObject["texte"]!!.jsonPrimitive.content }

    @Test fun rightsCards() {
        val r = rights()
        assertTrue(r.size >= 40)
        assertTrue(r.all { it.startsWith("J'ai le droit") })
        assertEquals(r.size, r.toSet().size)
    }

    @Test fun firstTimeIdeasCoverTheFourKinds() {
        val json = Json.parseToJsonElement(asset("premieres_fois.json")).jsonObject
        val types = json["idees"]!!.jsonArray.map { it.jsonObject["type"]!!.jsonPrimitive.content }
        for (k in listOf("lieu", "activite", "plat", "trajet")) assertTrue(k, types.count { it == k } >= 10)
    }
}
