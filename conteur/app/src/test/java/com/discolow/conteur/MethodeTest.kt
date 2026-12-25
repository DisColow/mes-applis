package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

/** Changer la méthode de lecture d'un livre déjà lu. */
class MethodeTest {
    private fun segs(vararg s: Pair<String, String?>) = s.map { (t, w) -> Seg(t, w != null, w, if (w != null) Seg.AI else 0) }

    @Test fun `le texte d'avant l'IA revient, chacun garde ses répliques`() {
        val was = Para(segs("— La barrière est femme, " to "a", "dit Paul en suivi. " to null, "Viens, la nuit tome." to "a"), doubts = listOf(Doubt("femme", "femme", listOf("ferme"))))
        val now = was.copy(segs = segs("— La barrière est fermée, " to "a", "dit Paul en souriant. " to null, "Viens vite, la nuit tombe." to "a"), doubts = emptyList())
        val kept = Undo.remember(was, now)
        assertEquals(was, Undo.of(kept)); assertNull(Undo.remember(was, was.copy()).before)
        // Un passage corrigé à la main n'est jamais défait.
        assertEquals(kept.copy(manual = true), Undo.of(kept.copy(manual = true)))
    }

    @Test fun `un tiret ajouté par l'IA, un mot changé au bord d'une réplique`() {
        for ((a, b) in listOf(listOf("Non, ", "dit-il. ", "Oui.") to listOf("— Non, ", "dit-il. ", "Oui."), listOf("Il vint soin, ", "dit-il.") to listOf("Il vint seul, ", "dit-il."), listOf("Venez ", "cria Jean.") to listOf("Venez ", "ria Jean."), listOf("Un. ", "Deux.") to listOf("Tout autre. ", "Chose ici même."))) {
            val out = Undo.recut(b.map { Seg(it) }, a.joinToString(""))
            assertEquals(a.joinToString(""), out.joinToString("") { it.text })
            if (a[0] != "Un. ") assertEquals(a, out.map { it.text })
        }
    }

    @Test fun `livre d'avant la 2_3, seulement ce qui est sûr`() {
        val p = Para(listOf(Seg("Oui, la porte est fermée et la nuit tombe.")), doubts = listOf(Doubt("femme", "fermée", listOf("fermée", "femme"), true, true), Doubt("le", "la", listOf("la", "le"), true, true), Doubt("nuii", "nuit", listOf("nuits", "nuit", "nui"), true, true)))
        val o = Undo.of(p)
        assertEquals("Oui, la porte est femme et la nuits tombe.", o.text)
        assertEquals(listOf("le", "nuii"), o.doubts.map { it.raw }); assertFalse(o.doubts[1].solved)
    }

    /** Une vraie relecture (réponse toute faite), puis le retour en arrière. */
    @Test fun `relire puis revenir`() = runBlocking {
        val a = Para(listOf(Seg("Il poussa la perte et sortit dans la nuit noire.")))
        val b = Undo.remember(a, Proofreader(FR).read(listOf(a), { _, _, _ -> "1. Il poussa la porte et sortit dans la nuit noire." })[0])
        assertEquals("Il poussa la porte et sortit dans la nuit noire.", b.text); assertEquals(a, Undo.of(b))
    }

    @Test fun `méthode des livres déjà lus`() {
        val dir = Files.createTempDirectory("m").toFile()
        fun s(ai: Boolean, exact: Boolean = false) = Decode.identify(dir, Session("s", 0, aiDone = ai, pages = listOf(Page("p", image = "p.jpg", exact = exact)))).let { it.method to it.engine }
        assertEquals(Method.TEXT to Decode.MLKIT, s(true)); assertEquals(Method.OCR to Decode.MLKIT, s(false)); assertEquals(null to null, s(true, true))
        Decode.save(dir, "p.jpg", Decode(Decode.PADDLE)); assertEquals(Method.TEXT to Decode.PADDLE, s(true))
        Decode.add(dir, "p.jpg", listOf(Exchange(Decode.LOOK, "", ""))); assertEquals(Method.EYES to Decode.PADDLE, s(true)); assertEquals(Method.OCR to Decode.PADDLE, s(false))
        Decode.forget(dir, "p.jpg"); assertTrue(Decode.load(dir, "p.jpg")!!.asks.isEmpty())
    }
}
