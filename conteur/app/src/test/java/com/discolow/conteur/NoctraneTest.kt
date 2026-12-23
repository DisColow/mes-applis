package com.discolow.conteur

import com.discolow.conteur.text.*
import org.junit.Assert.*
import org.junit.Test

/** Les passages qu'un vrai livre filmé à la main a fait dérailler. */
class NoctraneTest {
    private fun cut(s: String) = Dialogue().split(s).map { (if (it.dialogue) "D:" else "N:") + it.text.trim() }

    @Test fun `une incise abîmée revient quand même au narrateur`() {
        assertEquals(listOf("D:— Bien vu. j'allais passer tout droit,", "N:affirma a tournant le volant a droite pour se linger vers lent SOus-sol."),
            cut("— Bien vu. j'allais passer tout droit, affirma a tournant le volant a droite pour se linger vers lent SOus-sol."))
        assertEquals(listOf("D:— Bien vu, j'allais passer tout droit,", "N:affirma-t-il en tournant le volant à droite pour se diriger vers l'entrée."),
            cut("— Bien vu, j'allais passer tout droit, affirma-t-il en tournant le volant à droite pour se diriger vers l'entrée."))
        assertEquals(listOf("D:— Tu vas être jaloux,", "N:a Taylor en ricanant."), cut("— Tu vas être jaloux, a Taylor en ricanant."))
        assertEquals(listOf("D:— Le sous-sol quatre,", "N:s'exclama Marvin"), cut("— Le sous-sol quatre, s'exclama Marvin"))
        assertEquals(listOf("D:— Ça, c'est certain !", "N:confirma son pere."), cut("— Ça, c'est certain ! confirma son pere."))
    }

    @Test fun `un adverbe ne cache pas celui qui parle`() {
        val p = Dialogue().split("— Avoués, répondit froidement Mr. Fogg.")
        assertEquals("Mr. Fogg", p.first().hint?.name)
    }

    @Test fun `ce qui n'est pas une incise reste au personnage`() {
        for (s in listOf("— Il ferma la porte, puis il demanda pardon à tout le monde.", "— Quand il est arrivé, tout le monde dormait.", "— Marvin, appelle la police !"))
            assertEquals(listOf("D:$s"), cut(s))
    }

    @Test fun `un panneau est lu par le narrateur`() {
        val s = "Au-dessus de l'entrée se trouvait une plaque métallique blanche avec écrit en bleu : « Garage réservé aux passagers d'Arcosia"
        for (t in listOf(s, "$s »")) assertTrue("${cut(t)}", cut(t).all { it.startsWith("N:") })
        assertTrue(cut("Il se tourna vers le panneau. Marvin dit : « On y va. »").any { it.startsWith("D:") })
    }
}

class MotsAbimesTest {
    private val fr = Lexicon.load(java.io.File("src/main/assets/fr.dicz").inputStream(), "fr")
    private fun fix(s: String) = Corrector(fr).paragraphs(s.split(" ").mapIndexed { i, w -> Merger.clean(w).let { Token(it, i == 0, false, !fr.known(it)) } }).single().text

    @Test fun `accents et apostrophes perdus`() {
        assertEquals("Il doit être jaloux après son père.", fix("Il doit etre jaloux apres son pere."))
        assertEquals("Au-dessus de l'entrée, l'insistance du même.", fix("Au-dessus de Tentrée, I'insistance du mếme."))
        assertEquals("Bien vu, dit-il.", fix("Bien vu, dit-it."))
    }

    @Test fun `un nom vu souvent corrige ses mauvaises lectures`() {
        repeat(6) { fr.learn("Phileas") }; repeat(5) { fr.learn("Marvin") }; fr.learn("Philcas"); fr.learn("Erick")
        assertEquals("Il vit Phileas, puis Marvin et Erick.", fix("Il vit Philcas, puis Marvln et Erick."))
    }
}
