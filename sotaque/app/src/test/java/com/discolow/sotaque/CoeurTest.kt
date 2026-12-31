package com.discolow.sotaque

import com.discolow.sotaque.coeur.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.random.Random

val contenu: Contenu by lazy { Contenu.lire { File("src/main/assets/$it").readText() } }

@RunWith(RobolectricTestRunner::class)
class CoeurTest {
    private val seance = Seance(contenu)

    private fun apprendre(n: Int, jour: Long, e: Etat = Etat()) = contenu.phrases.take(n).fold(e) { a, p ->
        a.noter(Carte(p.id, Sens.COMPRENDRE), Note.BIEN, jour).noter(Carte(p.id, Sens.DIRE), Note.BIEN, jour)
    }

    @Test fun `le contenu est complet`() {
        assertEquals(20, contenu.lecons.size)
        for (l in contenu.lecons) {
            assertEquals(l.titre, 14, l.phrases.size)
            assertTrue(l.titre, l.dialogue.repliques.size >= 6 && l.dialogue.questions.size >= 2)
            l.dialogue.questions.forEach { assertTrue(it.texte, it.fausses.isNotEmpty() && it.bonne !in it.fausses) }
            l.phrases.forEach { assertTrue(it.pt, it.fr.isNotBlank() && '|' !in it.fr) }
        }
        val ids = contenu.phrases.map { it.id }
        assertEquals("doublons : ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}", ids.size, ids.toSet().size)
        contenu.sons.forEach { s -> assertTrue(s.id, s.paires.size >= 6); s.paires.forEach { assertNotEquals(it.a.pt, it.b.pt) } }
        assertEquals(contenu.sons.size, contenu.sons.map { it.id }.toSet().size)
    }

    @Test fun `deux phrases differentes n'ont pas la meme traduction`() {
        // Sinon « comment dis-tu… ? » aurait deux bonnes réponses, dont une comptée fausse.
        val doubles = contenu.phrases.groupBy { it.fr }.filter { it.value.size > 1 }
        assertTrue("$doubles", doubles.isEmpty())
    }

    @Test fun `pas de tournure bresilienne dans les lecons`() {
        val interdits = Regex("\\b(você|vocês|ônibus|trem|celular|banheiro|geladeira|sorvete|suco|legal|(estou|está|estás) \\w+ndo|me chamo)\\b", RegexOption.IGNORE_CASE)
        val tout = contenu.phrases.map { it.pt } + contenu.lecons.flatMap { l -> l.dialogue.repliques.map { it.pt } }
        tout.forEach { assertFalse(it, interdits.containsMatchIn(it)) }
    }

    @Test fun `les liens entre fiches existent et chaque etude a un DOI`() {
        val ids = Methode.fiches.map { it.id }.toSet()
        (Etape.entries.map { it.fiche } + Methode.idees.mapNotNull { it.fiche } + Methode.soucis.mapNotNull { it.fiche }).forEach { assertTrue(it, it in ids) }
        Methode.sources.forEach { assertTrue(it.titre, it.doi.startsWith("10.")) }
        for (j in 0L..40) Ze.accueil(apprendre(3, 0), j, emptyList()).fiche?.let { assertTrue(it in ids) }
    }

    @Test fun `corrige sans punir la ponctuation ni les accents`() {
        assertEquals(Verdict.JUSTE, Reponse.juger("ate amanhã".replace("ate", "até"), "Até amanhã!"))
        assertEquals(Verdict.ACCENTS, Reponse.juger("ate amanha", "Até amanhã!"))
        assertEquals(Verdict.JUSTE, Reponse.juger("Por favor", "Se faz favor.", listOf("Por favor.")))
        assertEquals(Verdict.JUSTE, Reponse.juger("Chamo-me Paulo", "Chamo-me Paulo."))
        assertEquals(Verdict.PRESQUE, Reponse.juger("Onde fica a estaçao, desclpe", "Onde fica a estação, desculpe"))
        assertEquals(Verdict.FAUX, Reponse.juger("Sim", "Não."))
        assertEquals(Verdict.FAUX, Reponse.juger("", "Não."))
    }

    @Test fun `ressemblance de ce que le telephone entend`() {
        assertEquals(1f, Reponse.ressemblance("onde fica a estação", "Onde fica a estação?"), 0f)
        assertEquals(0.5f, Reponse.ressemblance("fica estação", "Onde fica a estação?"), 0f)
        assertEquals(0f, Reponse.ressemblance("", "Olá!"), 0f)
    }

    @Test fun `les revisions s'espacent, un oubli les rapproche`() {
        var s = Memoire.noter(null, Note.BIEN, 0)
        assertEquals(3, s.du)
        var ecart = 0L
        repeat(5) {
            s = Memoire.noter(s, Note.BIEN, s.du)
            assertTrue("${s.du - s.vu} > $ecart", s.du - s.vu > ecart)
            ecart = s.du - s.vu
        }
        assertEquals(0.9, Memoire.chance(s.copy(solidite = 10.0, vu = 0), 10), 1e-6)
        val oubli = Memoire.noter(s, Note.RATE, s.du)
        assertEquals(oubli.vu + 1, oubli.du)
        assertTrue(oubli.solidite < s.solidite)
        val dur = Memoire.noter(s, Note.DUR, s.du).solidite
        val bien = Memoire.noter(s, Note.BIEN, s.du).solidite
        val facile = Memoire.noter(s, Note.FACILE, s.du).solidite
        assertTrue(s.solidite < dur && dur < bien && bien < facile)
    }

    @Test fun `la premiere seance commence par du nouveau`() {
        val p = seance.plan(Etat(), 100)
        assertEquals(Etape.NOUVEAU, p.first().etape)
        assertFalse(p.any { it.etape == Etape.RAPPEL || it.etape == Etape.VITESSE })
        assertEquals(5, seance.nouvelles(Etat(), 100).size)
    }

    @Test fun `les deux sens d'une phrase ne tombent pas le meme jour`() {
        val e = apprendre(5, 0)
        assertEquals(10, seance.dues(e, 3).size)
        assertEquals(5, seance.revisions(e, 3).size)
    }

    @Test fun `trop de retard suspend le nouveau`() {
        assertTrue(seance.nouvelles(apprendre(60, 0), 30).isEmpty())
        assertTrue(seance.revisions(apprendre(60, 0), 30).size <= 25)
    }

    @Test fun `une etape faite reste au programme`() {
        val e = apprendre(5, 100).changerJour(100) { it.copy(nouvelles = 5, etapes = setOf(Etape.NOUVEAU)) }
        assertTrue(seance.plan(e, 100).any { it.etape == Etape.NOUVEAU })
        assertTrue(seance.nouvelles(e, 100).isEmpty())
    }

    @Test fun `on finit toutes les lecons en quelques mois sans blocage`() {
        var e = Etat(reglages = Reglages(minutes = 20))
        var jour = 0L
        while (e.phrasesVues() < contenu.phrases.size && jour < 400) {
            seance.revisions(e, jour).forEach { e = e.noter(it, Note.BIEN, jour) }
            seance.nouvelles(e, jour).forEach { p ->
                Sens.entries.forEach { e = e.noter(Carte(p.id, it), Note.BIEN, jour) }
                e = e.changerJour(jour) { it.copy(nouvelles = it.nouvelles + 1) }
            }
            seance.plan(e, jour); seance.dialogueDuJour(e); seance.aDire(e, Random(jour)); seance.aVite(e, Random(jour))
            jour++
        }
        assertTrue("$jour jours", jour in 30..60)
    }

    @Test fun `l'oreille revient sur les sons mal entendus`() {
        val tous = contenu.sons.associate { it.id to Oreille(20, 19) }
        assertEquals("r", seance.sonDuJour(Etat(oreille = tous + ("r" to Oreille(20, 11)))).id)
        assertEquals("nez", seance.sonDuJour(Etat()).id)
        assertEquals(12, seance.questionsSon(contenu.sons[0], 12, Random(1)).size)
    }

    @Test fun `l'etat survit a l'enregistrement`() {
        val e = apprendre(4, 5).changerJour(5) { Jour(120, 3, 2, 4, setOf(Etape.NOUVEAU, Etape.PAROLE)) }
            .copy(oreille = mapOf("nez" to Oreille(8, 6)), dialogues = mapOf(0 to 5), lus = setOf("rappel"),
                reglages = Reglages(true, "Léa", Raison.VIVRE, 20, "le train", true, 500, setOf("x"), true, false))
        assertEquals(e, Etat.lire(e.ecrire()))
        assertEquals(Etat(), Etat.lire("{}"))
    }

    @Test fun `la reussite ne compte que la premiere reponse du jour`() {
        val c = Carte(contenu.phrases[0].id, Sens.COMPRENDRE)
        val e = Etat().noter(c, Note.BIEN, 0).noter(c, Note.RATE, 3).noter(c, Note.BIEN, 3)
        assertEquals(1, e.jour(3).revues); assertEquals(0, e.jour(3).reussies)
    }

    @Test fun `Ze ne culpabilise pas apres une absence`() {
        val e = Etat().changerJour(1) { it.copy(etapes = setOf(Etape.RAPPEL)) }
        assertTrue(Ze.accueil(e, 10, seance.plan(e, 10)).texte.contains("8 jours de pause"))
    }
}
