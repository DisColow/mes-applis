package com.discolow.bouclier.data

import com.discolow.bouclier.data.MessageCheck.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatingTest {
    private fun worst(msg: String, mode: Mode) = MessageCheck.check(msg, mode).maxOf { it.level }
    private fun says(msg: String, mode: Mode, part: String) = MessageCheck.check(msg, mode).any { it.text.contains(part) }

    @Test
    fun messageVideSansRemarque() = assertTrue(MessageCheck.check("   ", Mode.FIRST).isEmpty())

    @Test
    fun bonPremierMessage() {
        val msg = "Bonjour Léa ! Ta photo au sommet de la montagne m'intrigue : c'était où ?"
        assertEquals(0, worst(msg, Mode.FIRST))
        assertTrue(says(msg, Mode.FIRST, "rebondis sur son profil"))
    }

    @Test
    fun salutCaVaTropGeneral() {
        for (m in listOf("Salut ça va ?", "slt cv", "Coucou !", "Bonjour, comment vas-tu ?")) assertTrue(m, says(m, Mode.FIRST, "Trop général"))
        // En conversation, « ça va ? » n'est pas un problème.
        assertTrue(!says("Salut ça va ?", Mode.CHAT, "Trop général"))
    }

    @Test
    fun complimentPhysique() {
        assertEquals(1, worst("T'es vraiment canon, tu fais quoi ce week-end ?", Mode.FIRST))
        // « Belle journée » ou « bonne idée » ne sont pas des compliments physiques.
        assertTrue(!says("Belle journée ! Bonne idée, cette rando. C'était où ?", Mode.CHAT, "physique"))
    }

    @Test
    fun cequiNeSEnvoiePas() {
        assertEquals(2, worst("Pourquoi tu réponds plus ?", Mode.FOLLOWUP))
        assertEquals(2, worst("T'es là ??", Mode.FOLLOWUP))
        assertEquals(2, worst("Tu m'envoies une photo sexy ?", Mode.CHAT))
        assertEquals(2, worst("Tu peux me faire un virement ?", Mode.CHAT))
        assertEquals(2, worst("Viens chez moi samedi soir, ça te dit ?", Mode.DATE))
    }

    @Test
    fun ponctuationEtMajuscules() {
        assertTrue(says("Tu fais quoi ???", Mode.CHAT, "ponctuation"))
        assertTrue(says("TU FAIS QUOI CE WEEK-END ?", Mode.CHAT, "majuscules"))
        assertTrue(says("Ça va ? Tu fais quoi ? Tu habites où ? Tu as des frères ?", Mode.CHAT, "interrogatoire"))
    }

    @Test
    fun propositionDeRendezVous() {
        val good = "J'aime bien parler avec toi. Ça te dirait un café samedi après-midi ? Si tu préfères attendre, aucun souci."
        assertEquals(0, worst(good, Mode.DATE))
        val vague = "On pourrait se voir un jour ?"
        assertEquals(1, worst(vague, Mode.DATE))
        assertTrue(says(vague, Mode.DATE, "moment précis"))
        assertTrue(says(vague, Mode.DATE, "activité"))
    }

    @Test
    fun relanceSansReproche() {
        assertEquals(0, worst("Hello ! Tu as pu retourner à la montagne ?", Mode.FOLLOWUP))
        assertTrue(says("Hello ! Tu as pu retourner à la montagne ?", Mode.FOLLOWUP, "une seule relance"))
    }

    @Test
    fun textesDeProfil() {
        assertEquals("J'aime la rando. Je cherche du sérieux. Et toi ?", BioBuilder.compose(listOf("j'aime la rando", "", " Je cherche du sérieux ", "Et toi ?")))
        assertEquals("", BioBuilder.compose(listOf("", " ")))
        for (s in BioBuilder.steps) assertTrue(s.key, s.examples.isNotEmpty())
    }

    @Test
    fun espaceApplis() {
        assertTrue(Dating.all.size >= 8)
        for (id in listOf("premier", "rdv", "arnaques", "silences", "profil")) assertTrue(id, Dating.byId(id) != null)
        for (a in Dating.all) assertTrue(a.id, a.blocks.any { it is Block.Sources })
        assertTrue((DatingTraining.all.map { it.id } intersect (Training.all + FlirtTraining.all).map { it.id }.toSet()).isEmpty())
    }
}
