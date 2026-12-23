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
