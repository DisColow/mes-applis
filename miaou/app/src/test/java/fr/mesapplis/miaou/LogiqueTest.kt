package fr.mesapplis.miaou

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class LogiqueTest {
    private val banque = Banque.depuisDossier(File("src/main/assets/sons"))

    @Test fun banqueComplete() {
        for (s in Son.values()) if (s != Son.CLIGNEMENT) assertTrue(s.name, banque.famille(Montage.famille(Note(s, 600))).isNotEmpty())
        for (f in listOf("miaou_montant", "miaou_neutre", "miaou_descendant")) assertTrue(f, banque.famille(f).size >= 3)
        for (l in banque.familles.values) for (x in l) assertTrue(x.size > Montage.FREQ / 5 && x.any { kotlin.math.abs(it) > 0.2f })
    }

    @Test fun famillesSelonLaMelodie() {
        assertEquals("miaou_montant", Montage.famille(Note(Son.MIAOU, 500, 1f, 1.3f)))
        assertEquals("miaou_descendant", Montage.famille(Note(Son.MIAOU, 500, 1f, 0.8f)))
        assertEquals("miaou_neutre", Montage.famille(Note(Son.MIAOU, 500, 1f, 1f)))
    }

    @Test fun longueurEtVitesse() {
        val x = FloatArray(1000) { 0.5f }
        assertEquals(5000, Montage.longueur(x, 5000).size)
        assertEquals(500, Montage.longueur(x, 500).size)
        assertEquals(769, Montage.vitesse(x, 1.3f).size)
        assertEquals(1250, Montage.vitesse(x, 0.8f).size)
    }

    @Test fun normalise() {
        assertEquals("j ai tres faim !", Traducteur.normaliser("J'ai TRÈS faim !"))
        assertEquals("s il te plait", Traducteur.normaliser("S’il te plaît"))
    }

    @Test fun humeurs() {
        assertEquals(Humeur.FAIM, Traducteur.humeur("J'ai faim, donne-moi des croquettes"))
        assertEquals(Humeur.SALUT, Traducteur.humeur("Bonjour mon minou"))
        assertEquals(Humeur.AFFECTION, Traducteur.humeur("Je t'aime, tu es trop mignon"))
        assertEquals(Humeur.COLERE, Traducteur.humeur("Arrête ! Laisse-moi tranquille"))
        assertEquals(Humeur.DETRESSE, Traducteur.humeur("On va chez le vétérinaire"))
        assertEquals(Humeur.JEU, Traducteur.humeur("Tu veux jouer avec la souris ?"))
        assertEquals(Humeur.SOMMEIL, Traducteur.humeur("Bonne nuit, fais dodo"))
        assertEquals(Humeur.DEMANDE, Traducteur.humeur("Ouvre la porte s'il te plaît"))
        assertEquals(Humeur.NEUTRE, Traducteur.humeur("Le train part à huit heures"))
        assertEquals(Humeur.NEUTRE, Traducteur.humeur(""))
    }

    @Test fun motsEntiersSeulement() {
        // « eau » ne doit pas être trouvé dans « beau », ni « non » dans « nonchalant ».
        assertEquals(Humeur.AFFECTION, Traducteur.humeur("Tu es beau"))
        assertEquals(Humeur.NEUTRE, Traducteur.humeur("Il est nonchalant"))
        assertEquals(Humeur.NEUTRE, Traducteur.humeur("Bonne journée"))
    }

    @Test fun faimMonte() {
        val t = Traducteur.traduire("J'ai faim !")
        assertTrue(t.notes.count { it.son == Son.MIAOU } >= 2)
        assertTrue(t.notes.filter { it.son == Son.MIAOU }.all { it.montant })
        assertEquals(Son.RONRON_DEMANDE, t.notes.last().son)
        assertTrue(Traducteur.pente(t) > 0f)
    }

    @Test fun detresseDescend() {
        val t = Traducteur.traduire("J'ai peur de l'orage")
        assertTrue(t.notes.all { it.son == Son.MIAULEMENT_PLAINTIF && it.descendant })
        assertTrue(Traducteur.pente(t) < 0f)
    }

    @Test fun colereFeule() {
        val t = Traducteur.traduire("Dégage !")
        assertEquals(listOf(Son.GROGNEMENT, Son.FEULEMENT), t.sons)
    }

    @Test fun questionMonte() {
        val t = Traducteur.traduire("Tu as passé une bonne journée ?")
        assertTrue(t.question)
        assertTrue(t.notes.last().montant)
        val s = Traducteur.traduire("Tu as passé une bonne journée.")
        assertFalse(s.question)
        assertTrue(s.notes.last().descendant)
    }

    @Test fun longueurSuitLaPhrase() {
        val courte = Traducteur.traduire("Coucou toi").notes.size
        val longue = Traducteur.traduire("Aujourd'hui il a fait un temps vraiment étrange, avec du vent et puis du soleil sur la ville")
        assertTrue(longue.notes.size >= 3)
        assertTrue(courte >= 1)
    }

    @Test fun memePhraseMemeTraduction() {
        assertEquals(Traducteur.traduire("Il fait beau").notes, Traducteur.traduire("Il fait beau").notes)
        assertEquals(Traducteur.traduire("Il fait beau").ecrit, Traducteur.traduire("Il fait beau").ecrit)
    }

    @Test fun ecrit() {
        val t = Traducteur.traduire("J'ai faim")
        assertTrue(t.ecrit, t.ecrit.contains("mi") && t.ecrit.contains("↗") && t.ecrit.contains("rrr-iii"))
        assertTrue(Traducteur.traduire("Bonjour").ecrit.startsWith("br"))
    }

    @Test fun toutesLesHumeursSonnent() {
        val phrases = listOf("Bonjour", "J'ai faim", "Ouvre la porte", "Je t'aime", "On joue ?", "Arrête !", "J'ai peur",
            "Bonne nuit", "Le ciel est bleu", "Est-ce que tu vas bien")
        for (p in phrases) for (v in Voix.values()) {
            val t = Traducteur.traduire(p)
            val r = Montage.rendre(t.notes, v, banque)
            assertTrue(p, r.pcm.size > Montage.FREQ / 4)
            val crete = r.pcm.maxOf { abs(it.toInt()) }
            assertTrue("$p : crête $crete", crete in 15000..32767)
            assertEquals(t.notes.size, r.debuts.size)
            assertTrue(r.debuts.toList().zipWithNext().all { (a, b) -> a < b })
            assertEquals(0, r.noteA(r.debuts[0]))
            assertTrue(r.volume.any { it > 0.5f })
        }
    }

    @Test fun chacunDesSons() {
        for (s in Son.values()) {
            val r = Montage.rendre(listOf(Note(s, 600)), Voix.CHAT, banque)
            assertTrue(s.name, r.pcm.size > 0)
            if (s != Son.CLIGNEMENT) assertTrue(s.name, r.pcm.any { abs(it.toInt()) > 10000 })
        }
    }

    @Test fun wav() {
        val r = Montage.rendre(Traducteur.traduire("Coucou").notes, Voix.CHAT, banque)
        val w = r.wav()
        assertEquals("RIFF", String(w, 0, 4))
        assertEquals("WAVE", String(w, 8, 4))
        assertEquals(44 + r.pcm.size * 2, w.size)
        // Pour écouter les sons sur PC : WAV=1 ./gradlew testDebugUnitTest
        if (System.getenv("WAV") == "1") {
            val dir = File("build/wav").apply { mkdirs() }
            for ((nom, p) in listOf("salut" to "Bonjour !", "faim" to "J'ai faim !", "demande" to "Ouvre la porte s'il te plaît !",
                "amour" to "Je t'aime", "jeu" to "On joue avec la souris ?", "colere" to "Arrête, dégage !",
                "peur" to "J'ai peur, on va chez le vétérinaire", "dodo" to "Bonne nuit", "bavardage" to "Tu as passé une bonne journée ?")) {
                File(dir, "$nom.wav").writeBytes(Montage.rendre(Traducteur.traduire(p).notes, Voix.CHAT, banque).wav())
            }
            for (s in Son.values()) File(dir, "son-${s.name.lowercase()}.wav").writeBytes(Montage.rendre(listOf(Note(s, 1500, 1f, 1.2f)), Voix.CHAT, banque).wav())
        }
    }
}
