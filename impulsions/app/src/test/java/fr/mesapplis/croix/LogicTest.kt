package fr.mesapplis.croix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun situationProgrammeePlusFrequente() {
        // Lundi au vendredi, 12 h – 14 h.
        val sit = Situation(1, "Midi", slots = listOf(RiskSlot(RiskSlot.WEEKDAYS, 12 * 60, 14 * 60)))
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(sit))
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
        assertEquals("Le lundi et le mercredi", Planner.daysLabel(0b101))
        assertEquals("Le vendredi", Planner.daysLabel(0b10000))
        assertEquals("Le lundi, le mardi et le jeudi", Planner.daysLabel(0b1011))
        assertEquals(RiskSlot(5, 60, 120), RiskSlot.decode(RiskSlot(5, 60, 120).encode()))
        assertNull(RiskSlot.decode("n'importe quoi"))
    }

    // ------------------------------------------------------------ Situations

    private val soiree = Situation(10, "Soirée", listOf(1L), intense = true,
        slots = listOf(RiskSlot(0b1100000, 20 * 60, 2 * 60)))  // samedi et dimanche, 20 h – 2 h
    private val reunion = Situation(11, "Réunion", listOf(2L))

    @Test fun situationActiveSelonLaPlage() {
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree, reunion))
        assertNull(Planner.activeSituation(at(2026, 12, 12, 19), s, zone))            // samedi 19 h
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 12, 23), s, zone))  // samedi 23 h
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 13, 1), s, zone))   // dimanche 1 h : la nuit de samedi
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 14, 1), s, zone))   // la nuit de dimanche
        assertNull(Planner.activeSituation(at(2026, 12, 15, 1), s, zone))             // mardi 1 h
        assertEquals(at(2026, 12, 13, 2), Planner.activeUntil(at(2026, 12, 12, 23), s, zone))
        // Rappels désactivés : les situations programmées ne s'activent plus.
        assertNull(Planner.activeSituation(at(2026, 12, 12, 23), s.copy(enabled = false), zone))
    }

    @Test fun situationProgrammeeDemandeAvantDeSActiver() {
        val delay = 10 * 60_000L
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree), askDelayMs = delay)
        val start = at(2026, 12, 12, 20)
        // Pendant les 10 minutes de la question : pas encore active, en attente.
        assertNull(Planner.activeSituation(at(2026, 12, 12, 20, 5), s, zone))
        assertEquals(soiree to start, Planner.pendingSituation(at(2026, 12, 12, 20, 5), s, zone))
        // Sans réponse, elle s'active au bout du délai.
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 12, 20, 10), s, zone))
        assertNull(Planner.pendingSituation(at(2026, 12, 12, 20, 10), s, zone))
        // « Activer » : active tout de suite, pour cette plage seulement.
        val yes = s.copy(confirmed = Planner.key(soiree, start))
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 12, 20, 1), yes, zone))
        assertNull(Planner.activeSituation(at(2026, 12, 13, 20, 1), yes, zone))
        // « Pas cette fois » : mise de côté jusqu'à la fin de la plage, plus de question.
        val no = s.copy(scheduledOffUntil = at(2026, 12, 13, 2))
        assertNull(Planner.pendingSituation(at(2026, 12, 12, 20, 5), no, zone))
        assertNull(Planner.activeSituation(at(2026, 12, 12, 23), no, zone))
        // La nuit qui passe minuit : le début de la plage est la veille.
        assertEquals(start, Planner.slotStart(at(2026, 12, 13, 1), soiree.slots[0], zone))
        // Prochaine plage à annoncer.
        assertEquals(soiree to start, Planner.nextScheduled(at(2026, 12, 11, 12), s, zone))
    }

    @Test fun plageAnnuleeALAvance() {
        val start = at(2026, 12, 12, 20)
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree), askDelayMs = 10 * 60_000L,
            skipped = setOf(Planner.key(soiree, start)))
        // Ce samedi : ni question, ni situation.
        assertNull(Planner.pendingSituation(at(2026, 12, 12, 20, 2), s, zone))
        assertNull(Planner.activeSituation(at(2026, 12, 12, 23), s, zone))
        assertNull(Planner.activeSituation(at(2026, 12, 13, 1), s, zone))
        // Le lendemain soir, elle revient normalement.
        assertEquals(soiree to at(2026, 12, 13, 20), Planner.pendingSituation(at(2026, 12, 13, 20, 2), s, zone))
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 13, 23), s, zone))
        assertEquals(start, Planner.nextOccurrence(at(2026, 12, 12, 12), soiree, zone))
    }

    @Test fun sansReponseLesRappelsCommencentApresLeDelai() {
        // Plage 8 h – 12 h ; soirée intensive à 20 h, question de 10 min : aucun rappel avant 20 h 10.
        val s = Planner.Settings(8 * 60, 12 * 60, 8, listOf(soiree), askDelayMs = 10 * 60_000L)
        repeat(50) { seed ->
            val t = Planner.next(at(2026, 12, 12, 13), 0, s, zone, Random(seed))
            assertTrue("rappel à ${java.time.Instant.ofEpochMilli(t)}", t >= at(2026, 12, 12, 20, 10) && t < at(2026, 12, 13, 2))
        }
    }

    @Test fun situationALaMainPasseAvant() {
        val now = at(2026, 12, 12, 23)
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree, reunion), manualId = 11, manualUntil = now + 3_600_000L)
        assertEquals(reunion, Planner.activeSituation(now, s, zone))
        assertEquals(now + 3_600_000L, Planner.activeUntil(now, s, zone))
        // Après la durée choisie, la situation programmée reprend.
        assertEquals(soiree, Planner.activeSituation(now + 3_700_000L, s, zone))
        // Même rappels désactivés, une situation lancée à la main fonctionne.
        assertEquals(reunion, Planner.activeSituation(now, s.copy(enabled = false), zone))
        // Une situation supprimée ne reste pas active.
        assertNull(Planner.activeSituation(at(2026, 12, 9, 12), s.copy(situations = listOf(soiree)), zone))
    }

    @Test fun situationArreteeJusquALaFinDeSaPlage() {
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree), scheduledOffUntil = at(2026, 12, 13, 2))
        assertNull(Planner.activeSituation(at(2026, 12, 12, 23), s, zone))
        assertEquals(soiree, Planner.activeSituation(at(2026, 12, 13, 21), s, zone))  // elle revient le lendemain
    }

    @Test fun situationIntensiveMemeHorsPlage() {
        // Plage 8 h – 22 h ; soirée intensive le week-end de 20 h à 2 h : des rappels jusqu'à 2 h, environ 2 à 3 par heure.
        val s = Planner.Settings(8 * 60, 22 * 60, 8, listOf(soiree))
        val rnd = Random(9)
        var now = at(2026, 12, 12, 22); var last = 0L
        val end = at(2026, 12, 13, 2)
        var n = 0
        while (true) {
            val t = Planner.next(now, last, s, zone, rnd)
            if (t >= end) break
            assertTrue("au moins 15 min", t - last >= Planner.MIN_GAP)
            n++; last = t; now = t
        }
        assertTrue("$n rappels en 4 h", n in 6..14)
        // Lundi 2 h : plus de situation ni de plage, le prochain rappel attend 8 h.
        val t = Planner.next(at(2026, 12, 14, 2, 30), 0, s, zone, Random(1))
        assertTrue(Planner.inWindow(t, s, zone))
    }

    @Test fun situationRenforceeHorsPlage() {
        // Une situation renforcée programmée hors de la plage horaire donne quand même des rappels.
        val nuit = Situation(12, "Nuit", slots = listOf(RiskSlot(RiskSlot.EVERY_DAY, 23 * 60, 23 * 60 + 59)))
        val s = Planner.Settings(8 * 60, 22 * 60, 14, listOf(nuit))
        val rnd = Random(4)
        var inNight = 0
        var now = at(2026, 12, 7, 8); var last = 0L
        val end = now + 30 * 86_400_000L
        while (true) {
            val t = Planner.next(now, last, s, zone, rnd)
            if (t >= end) break
            assertTrue(Planner.inWindow(t, s, zone) || Planner.isRisky(t, s, zone))
            if (Planner.isRisky(t, s, zone)) inNight++
            last = t; now = t
        }
        assertTrue("rappels pendant la situation : $inNight", inNight > 15)
    }

    @Test fun situationsEnJson() {
        assertEquals(soiree, Situation.fromJson(soiree.toJson()))
        assertEquals(reunion, Situation.fromJson(reunion.toJson()))
        val en = Entry(7, 123, Kind.HELD, situationId = 10)
        assertEquals(en, Entry.fromJson(en.toJson()))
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

    @Test fun pendantUneSituationLesRappelsCiblentSesImpulsions() {
        val rnd = Random(13)
        val sit = Situation(5, "Réunion", listOf(2L, 3L))
        val counts = mutableMapOf<Long?, Int>()
        repeat(2000) {
            val m = Content.pick(croix, emptyList(), rnd = rnd, situation = sit)
            assertEquals("Réunion", m.situation)
            counts[m.croixId] = (counts[m.croixId] ?: 0) + 1
        }
        val inSit = (counts[2L] ?: 0) + (counts[3L] ?: 0)
        // Huit sur dix pour la situation (plus une part des rappels « toutes impulsions » qui tombent sur l'impulsion 2).
        assertTrue("part de la situation : $inSit", inSit in 1700..1960)
        assertTrue("les autres impulsions restent possibles : ${counts[1L]}", (counts[1L] ?: 0) in 100..300)
        // L'impulsion désactivée est rappelée pendant la situation qui la cible.
        assertTrue("impulsion désactivée ciblée", (counts[3L] ?: 0) > 400)
        // Sans situation, jamais.
        repeat(300) { assertTrue(Content.pick(croix, emptyList(), rnd = rnd).croixId != 3L) }
    }

    @Test fun resumeDUneSituation() {
        val sit = Situation(5, "Soirée", listOf(1L, 2L), intense = true, slots = listOf(RiskSlot(0b1100000, 20 * 60, 23 * 60 + 59)))
        assertEquals("Rappels surtout sur : me moquer de quelqu'un et couper la parole. Mode intensif : deux à trois rappels par heure. " +
            "Elle s'active toute seule : le week-end, de 20:00 à 23:59.", Content.situationSummary(sit, croix))
        assertEquals("toutes tes impulsions actives", Content.situationTargets(Situation(6, "x"), croix))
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

    @Test fun rappelVerrouilleReapparaitAuDeverrouillage() {
        val t = 1_000_000_000L
        assertTrue(Interrupt.revealAfterUnlock(t, t + 5 * 60_000L, true))
        // Déjà répondu ou balayé depuis l'écran de verrouillage : rien.
        assertFalse(Interrupt.revealAfterUnlock(t, t + 5 * 60_000L, false))
        // Trop tard : hors de propos.
        assertFalse(Interrupt.revealAfterUnlock(t, t + 31 * 60_000L, true))
    }
}
