package com.discolow.pilote.brain

import com.discolow.pilote.agent.ModelCall
import com.discolow.pilote.debug.TaskTrace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class UsageTest {
    @Test fun prix() {
        assertEquals(2.0 * 1000 / 1e6 + 10.0 * 100 / 1e6, Pricing.cost("claude-sonnet-5-5", 1000, 100, 0, 0), 1e-12)
        assertEquals(0.10 * 1e6 / 1e6, Pricing.cost("claude-haiku-5-5", 1_000_000, 0, 0, 0), 1e-12)
        assertNull(Pricing.price("gemma-4-E4B-it"))
        assertEquals("gratuit", Pricing.money(0.0))
        assertEquals("0,42 ¢", Pricing.money(0.0042))
        assertEquals("1,50 $", Pricing.money(1.5))
    }

    @Test fun addition() {
        val u = Usage(100, 10, 50, 0, 0.01) + Usage(200, 20, 0, 30, 0.02, estimated = true)
        assertEquals(380L, u.totalInput)
        assertEquals(30L, u.output)
        assertTrue(u.estimated)
        assertEquals("≈ 380 → 30 tokens (50 en cache) · 3,00 ¢", u.short())
    }

    @Test fun journalEtTotal() {
        val dir = Files.createTempDirectory("journal").toFile()
        val f = TaskTrace.newJournal(dir)
        val seen = ArrayList<Usage>()
        val t = TaskTrace(f) { _, sum -> seen.add(sum) }
        t.header(listOf("Demande : test"))
        t.event("Étape 1 — écran lu", "[1] bouton « OK »")
        t.call(ModelCall("Claude (sonnet-5-5)", "étape", "BUT : test", true, "outil toucher {\"element\":1}", 1500, Usage(1000, 50, costUsd = 0.0025)))
        t.call(ModelCall("Claude (sonnet-5-5)", "étape", "BUT : test", false, "", 300, Usage.ZERO, error = "pas de connexion"))
        val text = f.readText()
        for (s in listOf("Demande : test", "[1] bouton « OK »", ">>> ENVOYÉ (+ capture", "outil toucher", "1,5 s", "!!! ERREUR : pas de connexion"))
            assertTrue("manque : $s", text.contains(s))
        assertEquals(2, t.calls)
        assertEquals(1050L, t.total.total)
        assertEquals(2, seen.size)
        assertTrue(t.summary().startsWith("2 appels aux IA"))
        assertEquals(listOf(f), TaskTrace.journals(dir))
    }

    @Test fun sansDebugPasDeJournal() {
        val t = TaskTrace(null)
        t.event("rien")
        t.call(ModelCall("IA locale", "étape", "p", false, "r", 10, Usage(10, 2, estimated = true)))
        assertEquals(12L, t.total.total)
    }
}
