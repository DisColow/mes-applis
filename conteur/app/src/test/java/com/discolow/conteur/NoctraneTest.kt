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

    @Test fun `le récit qui reprend après une réplique est au narrateur`() {
        assertEquals(listOf("D:— Euh oui, bien sûr,", "N:répondit Paul. Lucas ouvrit aussitôt le coffre."), cut("— Euh oui, bien sûr, répondit Paul. Lucas ouvrit aussitôt le coffre."))
        assertEquals(listOf("D:— Tu verras, j'en suis certain.", "N:Lucas eut un petit rire."), cut("— Tu verras, j'en suis certain. Lucas eut un petit rire."))
        assertEquals(listOf("D:— Bonjour,", "N:dirent à leur tour Paul et Lucas. La jeune femme les invita à monter."), cut("— Bonjour, dirent à leur tour Paul et Lucas. La jeune femme les invita à monter."))
        for (s in listOf("— Je suis en retard. Le train était en panne.", "— Paul viendra demain. Il apportera le vin.", "— Tu as vu ? Lucas mangea tout mon gâteau.", "— Bonjour. Il y a du monde. Elle est belle."))
            assertEquals(listOf("D:$s"), cut(s))
    }

    @Test fun `ce qui n'est pas une incise reste au personnage`() {
        for (s in listOf("— Il ferma la porte, puis il demanda pardon à tout le monde.", "— Quand il est arrivé, tout le monde dormait.", "— Marvin, appelle la police !"))
            assertEquals(listOf("D:$s"), cut(s))
    }

    @Test fun `une réplique dont le tiret est perdu`() {
        assertEquals(listOf("D:C'est vrai qu'elles sont mignonnes,", "N:remarqua Lucas."), cut("C'est vrai qu'elles sont mignonnes, remarqua Lucas."))
        assertEquals(listOf("N:Lucas se tourna vers son père, puis il regarda la mer."), cut("Lucas se tourna vers son père, puis il regarda la mer."))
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

    @Test fun `un à sans accent sur une image ne se dédouble pas`() {
        fun read(s: String) = PageRead(Side.LEFT, listOf(PageLine(s.split(" ").mapIndexed { i, w -> OcrWord(w, 0.8f, i * 50f, 0f, i * 50f + 40f, 20f) }, true, false)), null, floatArrayOf(0f, 0f, 1f, 1f))
        val t = Merger.merge(listOf(read("Il commence vraiment a croire au destin"), read("Il commence vraiment à croire au destin"), read("Il commence vraiment à croire au destin")), fr)
        assertEquals("Il commence vraiment à croire au destin", t.joinToString(" ") { it.text })
    }

    @Test fun `un tiret vu sur une seule image suffit`() {
        fun read(s: String) = PageRead(Side.LEFT, listOf(PageLine(s.split(" ").mapIndexed { i, w -> OcrWord(w, 0.8f, i * 50f, 0f, i * 50f + 40f, 20f) }, true, false)), null, floatArrayOf(0f, 0f, 1f, 1f))
        val t = Merger.merge(listOf(read("Regarde devant nous"), read("- Regarde devant nous"), read("Regarde devant nous"), read("Regarde devant nous")), fr)
        assertEquals("— Regarde devant nous", Corrector(fr).paragraphs(t).single().text)
    }

    @Test fun `fautes vues dans un vrai livre filmé`() {
        assertEquals("Il n'est que 8h33, précisa-t-il.", fix("Iln'est que 8h33,précisa-t-il."))
        assertEquals("— Je commence à croire au destin.", fix("- le commence à croire au destin."))
        assertEquals("On a encore pas mal à faire, à droite et à gauche.", fix("On a encore pas mal a faire, a droite et a gauche."))
        assertEquals("Entre dix-huit et vingt ans, il regardait sa montre et lui aussi.", fix("Entre diX-huit et vingt ans, il regardait SA montre et Iui aussi."))
        assertEquals("— Il faudrait y aller, l'autre était blonde.", fix("-11 faudrait y aller, 1' autre était blonde."))
        assertEquals("— À quel nom sont ces bagages ?", fix("— 1 quel nom sont ces bagages ?"))
        assertEquals("Les entrées de sous-sol succédaient aux autres.", fix("Les entrées de sous-sol Succédaient aux autres."))
        assertEquals("Il y a du monde, il a l'air content, elle a peur.", fix("Il y a du monde, il a l'air content, elle a peur."))
    }

    @Test fun `un nom vu souvent corrige ses mauvaises lectures`() {
        repeat(6) { fr.learn("Phileas") }; repeat(5) { fr.learn("Marvin") }; fr.learn("Philcas"); repeat(4) { fr.learn("Erick") }
        assertEquals("Il vit Phileas, puis Marvin et Erick. C'est vrai.", fix("Il vit Philcas, puis Marvln et Enck. Cest vrai."))
    }
}
