package fr.mesapplis.croix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

class LogicTest {
    private val zone = ZoneId.of("Europe/Paris")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int = 0) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    // ------------------------------------------------------------ Planner

    @Test fun rappelsToujoursDansLaPlageEtEspaces() {
        val s = Planner.Settings(8 * 60, 22 * 60, 14)
        val rnd = Random(42)
        var now = at(2026, 12, 7, 6, 30)
        var last = 0L
        repeat(2000) {
            val t = Planner.next(now, last, s, zone, rnd)
            assertTrue(t > now)
            assertTrue("dans la plage", Planner.inWindow(t, s, zone))
            assertTrue("au moins 15 min", t - last >= Planner.MIN_GAP)
            last = t; now = t
        }
    }

    @Test fun moyenneProcheDuNombreDemande() {
        for (perDay in Planner.PER_DAY) {
            val s = Planner.Settings(8 * 60, 22 * 60, perDay)
            val rnd = Random(7)
            val start = at(2026, 12, 7, 8)
            val end = start + 60 * 86_400_000L
            var now = start; var last = 0L; var n = 0
            while (true) {
                val t = Planner.next(now, last, s, zone, rnd)
                if (t >= end) break
                n++; last = t; now = t
            }
            val avg = n / 60.0
            // L'écart minimal de 15 min fait un peu baisser la moyenne quand il y en a beaucoup.
            assertTrue("$perDay/jour → $avg", avg > perDay * 0.7 && avg < perDay * 1.2)
        }
    }

    @Test fun pasDeRappelsReguliers() {
        val s = Planner.Settings(8 * 60, 22 * 60, 8)
        val rnd = Random(3)
        var now = at(2026, 12, 7, 8); var last = 0L
        val gaps = (0 until 50).map { val t = Planner.next(now, last, s, zone, rnd); val g = t - now; last = t; now = t; g }
        assertTrue("les écarts varient", gaps.toSet().size > 40)
    }

    @Test fun momentsARisquePlusFrequents() {
        // Lundi au vendredi, 12 h – 14 h.
        val risky = listOf(RiskSlot(RiskSlot.WEEKDAYS, 12 * 60, 14 * 60))
        val s = Planner.Settings(8 * 60, 22 * 60, 8, risky)
        val rnd = Random(11)
        var now = at(2026, 12, 7, 8); var last = 0L
        var inRisk = 0; var outRisk = 0
        val end = now + 200 * 86_400_000L
        while (true) {
            val t = Planner.next(now, last, s, zone, rnd)
            if (t >= end) break
            val dow = java.time.Instant.ofEpochMilli(t).atZone(zone).dayOfWeek.value
            if (dow <= 5) { if (Planner.isRisky(t, s, zone)) inRisk++ else outRisk++ }
            last = t; now = t
        }
        // 2 h à risque sur 14 h : sans bonus ~14 % des rappels, avec ×2 ~25 %.
        val share = inRisk.toDouble() / (inRisk + outRisk)
        assertTrue("part à risque $share", share > 0.20 && share < 0.32)
    }

    @Test fun plageQuiPasseMinuit() {
        val s = Planner.Settings(20 * 60, 2 * 60, 6)
        assertTrue(Planner.inWindow(at(2026, 12, 7, 23), s, zone))
        assertTrue(Planner.inWindow(at(2026, 12, 7, 1, 30), s, zone))
        assertTrue(!Planner.inWindow(at(2026, 12, 7, 12), s, zone))
        assertEquals(6 * 60, Planner.windowMinutes(s))
        val rnd = Random(1)
        var now = at(2026, 12, 7, 12); var last = 0L
        repeat(300) { val t = Planner.next(now, last, s, zone, rnd); assertTrue(Planner.inWindow(t, s, zone)); last = t; now = t }
    }

    @Test fun changementDHeure() {
        // Passage à l'heure d'été (29 mars 2026) : rien ne plante, tout reste dans la plage.
        val s = Planner.Settings(1 * 60, 4 * 60, 22)
        val rnd = Random(5)
        var now = at(2026, 3, 28, 12); var last = 0L
        repeat(100) { val t = Planner.next(now, last, s, zone, rnd); assertTrue(Planner.inWindow(t, s, zone)); last = t; now = t }
    }

    @Test fun prochainDebutDePlage() {
        val s = Planner.Settings(8 * 60, 22 * 60, 8)
        assertEquals(at(2026, 12, 7, 8), Planner.nextWindowStart(at(2026, 12, 7, 6), s, zone))
        assertEquals(at(2026, 12, 8, 8), Planner.nextWindowStart(at(2026, 12, 7, 23), s, zone))
        assertEquals(at(2026, 12, 8, 22), Planner.nextAt(at(2026, 12, 8, 21, 59), 22 * 60, zone))
        assertEquals(at(2026, 12, 9, 22), Planner.nextAt(at(2026, 12, 8, 22), 22 * 60, zone))
    }

    @Test fun libellesDesJours() {
        assertEquals("En semaine", Planner.daysLabel(RiskSlot.WEEKDAYS))
        assertEquals("Tous les jours", Planner.daysLabel(RiskSlot.EVERY_DAY))
        assertEquals("lun, mer", Planner.daysLabel(0b101))
        assertEquals(RiskSlot(5, 60, 120), RiskSlot.decode(RiskSlot(5, 60, 120).encode()))
        assertNull(RiskSlot.decode("n'importe quoi"))
    }

    @Test fun choixDuPleinEcran() {
        val rnd = Random(2)
        assertTrue(Interrupt.wantsFullScreen(Interrupt.MODE_ALWAYS, false, rnd))
        assertTrue(!Interrupt.wantsFullScreen(Interrupt.MODE_NOTIF, true, rnd))
        assertTrue(Interrupt.wantsFullScreen(Interrupt.MODE_RISKY, true, rnd))
        assertTrue(!Interrupt.wantsFullScreen(Interrupt.MODE_RISKY, false, rnd))
        val n = (0 until 1000).count { Interrupt.wantsFullScreen(Interrupt.MODE_HALF, false, rnd) }
        assertTrue("un sur deux : $n", n in 420..580)
    }

    // ------------------------------------------------------------ Content

    private val croix = listOf(
        Croix(1, "Me moquer de quelqu'un", "Je fais rire avec les gens."),
        Croix(2, "Couper la parole", "J'attends la fin de la phrase."),
        Croix(3, "Inactive", "x", active = false),
    )

    @Test fun choixDesRappels() {
        val rnd = Random(9)
        val keys = mutableListOf<String>()
        val recent = mutableListOf<String>()
        repeat(400) {
            val m = Content.pick(croix, recent.takeLast(12), heldWeek = 3, repairedMonth = 1, rnd = rnd)
            assertTrue(m.title.isNotBlank() && m.body.isNotBlank())
            assertTrue("pas d'impulsion inactive", m.croixId != 3L)
            val named = croix.firstOrNull { it.id == m.croixId }
            assertTrue("le rappel nomme l'impulsion : ${m.title}", named != null && m.title == Content.watchTitle(named))
            assertTrue("pas de répétition récente", m.key !in recent.takeLast(12))
            recent += m.key; keys += m.key
        }
        assertTrue(keys.any { it.startsWith("c") })
        assertTrue(keys.any { it.startsWith("g") })
        assertTrue(keys.any { it.startsWith("p") })
    }

    @Test fun sansCroixNiProgresOnAQuandMemeUnRappel() {
        val m = Content.pick(emptyList(), emptyList())
        assertTrue(m.key.startsWith("g"))
    }

    @Test fun croixDuJourTourne() {
        val a = Content.croixOfDay(croix, 100)
        val b = Content.croixOfDay(croix, 101)
        assertNotEquals(a, b)
        assertEquals(a, Content.croixOfDay(croix, 102))
        assertNull(Content.croixOfDay(listOf(croix[2]), 5))
    }

    @Test fun excuses() {
        val s = Content.apology("Léa", "ma blague sur ta coupe")
        assertTrue(s.startsWith("Léa, je repense à ma blague sur ta coupe."))
        assertTrue(!s.contains("mais"))
        assertTrue(Content.apology("", "").startsWith("je repense à ce que j'ai dit tout à l'heure"))
        assertEquals("me moquer", Content.lowerFirst("Me moquer"))
        assertEquals("TDAH", Content.lowerFirst("TDAH"))
    }

    // ------------------------------------------------------------ Stats

    @Test fun statistiques() {
        val mon = LocalDate.of(2026, 12, 7)
        val e = listOf(
            Entry(1, at(2026, 12, 6, 20), Kind.SLIP, triggers = listOf("Fatigue")),      // dimanche d'avant
            Entry(2, at(2026, 12, 7, 9), Kind.HELD),
            Entry(3, at(2026, 12, 8, 18, 30), Kind.SLIP, triggers = listOf("Fatigue", "En groupe"), repaired = true),
            Entry(4, at(2026, 12, 9, 18, 10), Kind.SLIP, triggers = listOf("Fatigue")),
            Entry(5, at(2026, 12, 9, 12), Kind.HELD),
            Entry(6, at(2026, 12, 9, 13), Kind.HELD),
        )
        val today = mon.plusDays(2)
        assertEquals(Stats.Counts(3, 2, 1), Stats.week(e, today, zone))
        assertEquals(Stats.Counts(2, 1, 0), Stats.today(e, today, zone))
        assertEquals(60, Stats.holdRate(Stats.week(e, today, zone)))
        assertNull(Stats.holdRate(Stats.Counts(0, 0, 0)))
        assertEquals(2, Stats.slipHours(e, zone)[18])
        assertEquals(listOf("Fatigue" to 3, "En groupe" to 1), Stats.topTriggers(e))
        val days = Stats.lastDays(e, today, zone)
        assertEquals(7, days.size)
        assertEquals(today, days.last().date)
        assertEquals(1, days[days.size - 4].slips)
    }

    @Test fun jsonAllerRetour() {
        val en = Entry(7, 123, Kind.SLIP, 4, listOf("Faim", "Stress"), "note", true)
        assertEquals(en, Entry.fromJson(en.toJson()))
        assertEquals(Entry(8, 1, Kind.HELD), Entry.fromJson(Entry(8, 1, Kind.HELD).toJson()))
        val c = Croix(3, "a", "b", false)
        assertEquals(c, Croix.fromJson(c.toJson()))
    }

    @Test fun resumesEnPhrasesCompletes() {
        assertEquals("tu as tenu bon 2 fois et tu as dérapé une fois", Content.daySummary(2, 1))
        assertEquals("tu as dérapé 3 fois", Content.daySummary(0, 3))
        assertEquals("Tu as tenu bon une fois, sans aucun dérapage.", Content.weekSummary(1, 0, 0))
        assertEquals("Tu as tenu bon 4 fois et tu as dérapé 2 fois. Tu as réparé une fois.", Content.weekSummary(4, 2, 1))
        assertEquals("Tu as dérapé une fois. Tu as tout réparé.", Content.weekSummary(0, 1, 1))
        assertEquals("Tu n'as rien noté.", Content.weekSummary(0, 0, 0))
    }

    @Test fun anciensPlansReformules() {
        // Chaque ancienne formulation mène à un texte proposé aujourd'hui.
        val now = Content.SUGGESTIONS.map { it.second }.toSet()
        assertEquals(now, Content.REWORDED.values.toSet())
        assertTrue(Content.REWORDED.keys.none { it in now })
    }

    @Test fun modeIntensifMemeHorsPlage() {
        val rnd = Random(3)
        // 23 h : hors de la plage 8 h – 22 h, mode intensif pendant 4 heures.
        val start = at(2026, 12, 7, 23, 0)
        val s = Planner.Settings(8 * 60, 22 * 60, 4, boostUntil = start + 4 * 3_600_000L)
        var now = start; var last = 0L; var n = 0
        while (true) {
            val t = Planner.next(now, last, s, zone, rnd)
            if (t >= s.boostUntil) break
            assertTrue("au moins 15 min", last == 0L || t - last >= Planner.MIN_GAP)
            n++; last = t; now = t
        }
        // Deux à trois par heure : une dizaine en 4 heures.
        assertTrue("rappels pendant 4 h : $n", n in 6..14)
        // Après le mode intensif, retour à la plage horaire normale.
        val after = Planner.next(s.boostUntil, last, s, zone, rnd)
        assertTrue(Planner.inWindow(after, s, zone))
    }
}
