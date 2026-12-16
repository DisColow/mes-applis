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
        for (list in listOf(Lessons.all, Techniques.all, Rights.all, Social.all, Flirt.all, Approaches.all, Dating.all, Attitudes.all)) {
            assertEquals(list.size, list.map { it.id }.toSet().size)
            for (a in list) assertTrue(a.id, a.blocks.size >= 2)
        }
    }

    @Test
    fun chaqueScenarioAUneSeuleBonneReponse() {
        for (s in Training.all + FlirtTraining.all + DatingTraining.all) {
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
        assertEquals("«\u00A0non\u00A0»", agree("« non »", 0))
    }

    @Test
    fun pasDAccoladeOubliee() {
        val texts = Cards.all.flatMap { listOf(it.title, it.say, it.how, it.next, it.why) } +
            listOf(Lessons.all, Techniques.all, Rights.all, Social.all, Flirt.all, Approaches.all, Dating.all, Attitudes.all).flatten().flatMap { a ->
                listOf(a.title, a.summary) + a.blocks.flatMap { b ->
                    when (b) {
                        is Block.Para -> listOf(b.text); is Block.Head -> listOf(b.text)
                        is Block.Bullets -> b.items; is Block.Avoid -> b.items
                        is Block.Say -> b.lines; is Block.Note -> listOf(b.text)
                        is Block.Verdict -> listOf(b.action, b.why, b.how)
                        is Block.Sources -> emptyList()
                    }
                }
            } + (Training.all + FlirtTraining.all + DatingTraining.all).flatMap { s -> listOf(s.situation) + s.answers.flatMap { listOf(it.text, it.feedback) } } +
            (Coaching.all + SeductionCoaching.all).flatMap { l -> listOf(l.title, l.goal) + l.steps.flatMap { stepTexts(it) } }
        for (t in texts) assertFalse(t, agree(t, 1).contains('{') || agree(t, 1).contains('}'))
    }

    @Test
    fun phraseDuJourChangeChaqueJour() {
        val days = (0L until Mantras.all.size.toLong()).map { Mantras.ofDay(20000 + it) }
        assertEquals(Mantras.all.toSet(), days.toSet())
    }

    private fun stepTexts(s: Step): List<String> = when (s) {
        is Step.Explain -> listOf(s.title, s.text) + s.points
        is Step.Example -> s.lines + s.comment
        is Step.Quiz -> s.options + s.question + s.explanation
        is Step.Prepare -> s.suggestions + s.prompt
        is Step.Rehearse -> s.checks + s.situation
        is Step.Challenge -> listOf(s.text, s.tip)
    }

    @Test
    fun leconsCompletes() {
        val all = Coaching.all + SeductionCoaching.all
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (l in all) {
            // Chaque leçon suit le même déroulé, et finit par un défi.
            assertEquals(l.id, listOf(Step.Explain::class, Step.Example::class, Step.Quiz::class, Step.Prepare::class, Step.Rehearse::class, Step.Challenge::class),
                l.steps.map { it::class })
            for (q in l.steps.filterIsInstance<Step.Quiz>()) assertTrue(l.id, q.correct in q.options.indices)
            for (p in l.steps.filterIsInstance<Step.Prepare>()) assertTrue(l.id, p.suggestions.isNotEmpty())
        }
    }

    @Test
    fun fichesSocialesAvecVerdicts() {
        for (a in Social.all) assertTrue(a.id, a.blocks.count { it is Block.Verdict } >= 3)
        for (s in Cards.defense) assertTrue(s.id, Social.byId(Social.forSituation(s.id)) != null)
    }

    @Test
    fun quotidienPasQueLeTravail() {
        // La défense couvre aussi la rue et la famille : situations, fiches, entraînement, leçons.
        for (id in listOf("rue", "famille")) {
            assertTrue(id, Cards.of(id).size >= 4)
            assertTrue(id, Social.byId(Social.forSituation(id))?.id == id)
            assertTrue(id, Coaching.byId(id) != null)
        }
        assertTrue(Training.all.count { it.place.startsWith("En famille") } >= 2)
        assertTrue(Training.all.count { it.place.startsWith("Dans la rue") || it.place.startsWith("Dans le métro") } >= 2)
    }

    @Test
    fun sourcesCiteesExistent() {
        assertEquals(Sources.all.size, Sources.all.map { it.id }.toSet().size)
        for (src in Sources.all) for (t in listOf(src.authors, src.title, src.where, src.finding, src.used, src.limits)) assertTrue(src.id, t.isNotBlank())
        val articles = listOf(Lessons.all, Techniques.all, Rights.all, Social.all, Flirt.all, Approaches.all, Dating.all, Attitudes.all).flatten()
        val cited = articles.flatMap { a -> a.blocks.filterIsInstance<Block.Sources>().flatMap { it.ids } }
        for (id in cited) assertTrue(id, Sources.byId(id) != null)
        // Les fiches nouvelles ou modifiées d'après la recherche citent bien leurs sources.
        for (id in listOf("outils", "fauxamis")) assertTrue(id, Lessons.all.first { it.id == id }.blocks.any { it is Block.Sources })
        assertTrue(Flirt.byId("proteger")!!.blocks.any { it is Block.Sources })
        assertTrue(Repartie.recipes.any { it.id == "blase" })
    }

    @Test
    fun seduction() {
        // Les situations séduction sont à part, et chacune renvoie vers une fiche qui existe.
        assertTrue(Cards.defense.none { it.flirt })
        assertEquals(FlirtCards.situations.map { it.id }, Cards.situations.filter { it.flirt }.map { it.id })
        assertEquals("identifiants de situations uniques", Cards.situations.size, Cards.situations.map { it.id }.toSet().size)
        for (s in FlirtCards.situations) assertTrue(s.id, Flirt.byId(Flirt.forSituation(s.id)) != null)
        // Les approches demandées : une femme à qui on plaît, une inconnue dans la rue.
        assertTrue(Approaches.byId("plait") != null && Approaches.byId("rue") != null)
        for (a in Approaches.all) assertTrue(a.id, a.blocks.any { it is Block.Say })
        // Les mises en situation ne se mélangent pas avec celles de la défense.
        assertTrue((Training.all.map { it.id } intersect FlirtTraining.all.map { it.id }.toSet()).isEmpty())
        assertTrue(SeductionCoaching.all.size >= 8)
    }

    @Test
    fun attitudesAvecLaBonneManiere() {
        assertTrue(Attitudes.all.size >= 8)
        val verdicts = Attitudes.all.flatMap { a -> a.blocks.filterIsInstance<Block.Verdict>() }
        assertTrue(verdicts.size >= 60)
        // Presque chaque attitude dit comment s'y prendre.
        assertTrue(verdicts.count { it.how.isNotBlank() } >= verdicts.size * 0.9)
        for (a in Attitudes.all) assertTrue(a.id, a.blocks.any { it is Block.Verdict })
        for (id in listOf("maniere", "etre-soi", "corps", "groupe", "travail", "proches", "dehors", "franchise", "emotions")) assertTrue(id, Attitudes.byId(id) != null)
    }

    @Test
    fun escaladeComplete() {
        val steps = Escalation.steps
        assertTrue(steps.size >= 5)
        assertEquals(steps.size, steps.map { it.id }.toSet().size)
        // Chaque marche mène à la suivante, la dernière est la sécurité.
        for (i in 0 until steps.size - 1) assertEquals(steps[i].id, steps[i + 1].id, steps[i].next)
        assertTrue(steps.last().danger && steps.last().next == null)
        for (st in steps) {
            assertTrue(st.id, st.say.isNotEmpty() && st.how.isNotEmpty() && st.avoid.isNotEmpty() && st.why.isNotBlank())
            for (id in st.sources) assertTrue(id, Sources.byId(id) != null)
            for (t in listOf(st.where, st.hint, st.title, st.goal, st.why) + st.say + st.how + st.avoid) {
                assertFalse(t, agree(t, 1).contains('{') || agree(t, 1).contains('}'))
            }
        }
        assertTrue(Lessons.all.any { it.id == "spirale" })
        assertTrue(Training.all.count { it.id.startsWith("e-") } >= 3)
    }
}
