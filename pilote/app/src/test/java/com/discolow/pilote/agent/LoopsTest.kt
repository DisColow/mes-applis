package com.discolow.pilote.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopsTest {
    @Test fun troisFoisLaMemeChose() {
        assertFalse(Loops.detect(listOf("a", "a")))
        assertTrue(Loops.detect(listOf("x", "a", "a", "a")))
    }

    @Test fun cycles() {
        assertTrue(Loops.detect(listOf("a", "b", "a", "b")))
        assertTrue(Loops.detect(listOf("a", "b", "c", "a", "b", "c")))
        assertFalse(Loops.detect(listOf("a", "b", "c", "d", "e")))
        assertFalse(Loops.detect(listOf("a", "b", "a", "c")))
    }

    @Test fun planNettoye() {
        assertEquals("1. Ouvrir Réglages\n2. Toucher Wi-Fi", Prompts.cleanPlan("```\n**1. Ouvrir Réglages**\n\n2. Toucher Wi-Fi\n```"))
        assertNull(Prompts.cleanPlan("  \n "))
    }

    @Test fun vuEtIntentionLus() {
        val o = org.json.JSONObject("""{"vu":"Écran d'accueil","intention":"ouvrir Réglages","action":"ouvrir_appli","appli":"Réglages"}""")
        assertEquals("Écran d'accueil", ActionParser.seen(o))
        assertEquals("ouvrir Réglages", ActionParser.parse(o.toString()).why)
    }
}
