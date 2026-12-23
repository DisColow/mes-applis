package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ce qu'on garde, et ce qu'on refuse, de la copie corrigée par l'IA. */
class RelectureTest {
    private fun read(text: List<String>, answer: String?, skip: (Int) -> Boolean = { false }) = runBlocking { Proofreader(FR).read(text.map { Para(listOf(Seg(it))) }, { _, _, _ -> answer }, skip) }
    private fun one(text: String, answer: String) = read(listOf(text), "1. $answer").single().text

    @Test fun `un vrai mot absurde est corrigé`() {
        assertEquals("La barrière est fermée, dit Paul.", one("La barrière est femme, dit Paul.", "La barrière est fermée, dit Paul."))
        assertEquals("Ce sont les filles que l'on a vues hier.", one("Ce sont les files que l'on a yues hier.", "Ce sont les filles que l'on a vues hier."))
        assertEquals("— Bien, affirma Paul.", one("— Bien, affin Paul.", "— Bien, affirma Paul."))
        assertEquals("Il glissa le ticket dans la machine.", one("Il glissa le ticket danek machine.", "Il glissa le ticket dans la machine."))
        assertEquals("Il descendit dans le garage.", one("Il descendit dans à garage.", "Il descendit dans le garage."))
    }

    @Test fun `le style de l'auteur ne bouge pas`() {
        for ((a, b) in listOf("Elle compta les bateaux du port." to "Elle comptait les navires du port.", "Il pleuvait fort sur la ville." to "Il pleuvait beaucoup sur la ville.",
            "Le vieux Kerbrat parla, puis Yann sortit." to "Le vieux Robert parla, puis Jean sortit.", "Il partit seul ce soir-là." to "Il partit ce soir-là.", "Il était 8 heures du matin." to "Il était 9 heures du matin."))
            assertEquals(a, one(a, b))
        val a = "Le vent soufflait sur le port et les marins dormaient encore."
        assertEquals(a, one(a, "Le vont souffrait sur la part et les marons dorment encre."))
    }

    @Test fun `un passage très abîmé est corrigé quand même`() {
        assertEquals("Le capitaine ouvrit la porte et regarda la mer.", one("Le capitame ouvnt la pote et regarca la men.", "Le capitaine ouvrit la porte et regarda la mer."))
    }

    private fun look(text: List<String>, vararg answers: String) = Eyes(FR).apply(text.map { Para(listOf(Seg(it))) }, answers.map { Eyes.Strip(0..0, it) }).map { it.text }

    @Test fun `ce que l'IA voit sur la photo remplace l'OCR`() {
        val t = listOf("Le capitaine ouvnt la prte et la mer.", "Bonjour, dit la vieille dame du port.")
        assertEquals(listOf("Le capitaine ouvrit la porte et regarda la mer.", "— Bonjour, dit la vieille dame du port."), look(t, "Le capitaine ouvrit la porte et", "regarda la mer.\n- Bonjour, dit la vieille dame du port.\n126"))
        // Un mot coupé en fin de ligne n'est pas une correction.
        assertEquals(listOf("La lanterne éclairait le port."), look(listOf("La lanterne éclairait le port."), "La lan-\nterne éclairait le port."))
    }

    @Test fun `ce que l'IA invente est refusé`() {
        val t = listOf("La lanterne éclairait le port et les bateaux dormaient.", "Personne ne répondit.")
        assertEquals(t, look(t, "Je ne vois pas de texte dans cette image, désolé."))
        assertEquals(t, look(t, "La lanterne éclairait le château et les bateaux dormaient."))
        assertEquals(t, look(t))
    }

    @Test fun `la ponctuation et les voix restent en place`() {
        val p = Para(listOf(Seg("— La barrière est femme, ", true, "erick", Seg.WRITTEN), Seg("dit à le vieil homme à la barbe.")))
        val r = runBlocking { Proofreader(FR).read(listOf(p), { _, _, _ -> "1. — La barrière est fermée ! dit à le vieil homme à la barbe" }) }.single()
        assertEquals(listOf("— La barrière est fermée, ", "dit à le vieil homme à la barbe."), r.segs.map { it.text })
        assertEquals("erick", r.segs[0].who); assertEquals("femme", r.doubts.single().raw)
    }

    @Test fun `texte sûr, réponse absente ou dérangée`() {
        val t = listOf("La barrière est femme ce soir.", "Le ciel était tout gris.")
        assertEquals(t, read(t, "1. La barrière est fermée ce soir.\n2. Le ciel était tout gros.") { true }.map { it.text })
        assertEquals(t, read(t, null).map { it.text }); assertEquals(t, read(t, "Voici le texte corrigé.").map { it.text })
        assertEquals(t, read(t, "3. La barrière est fermée ce soir.").map { it.text })
    }
}
