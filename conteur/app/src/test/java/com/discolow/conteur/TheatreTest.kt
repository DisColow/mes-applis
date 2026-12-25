package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.pdf.PdfText
import com.discolow.conteur.pdf.Sheets
import com.discolow.conteur.text.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TheatreTest {
    /** PIECE=piece.pdf affiche le découpage d'une vraie pièce. */
    @Test fun voir() {
        val f = File(System.getenv("PIECE") ?: return)
        val pages = PdfText(RuntimeEnvironment.getApplication(), f).use { p -> Reading.pages(Sheets.leaves((0 until p.pages).map { p.page(it) }, FR) { true }.map { it.page }, FR, emptyList(), { null }) { "$it" } }
        val cast = Cast(emptyList()); val all = pages.flatMap { it.paras }
        val out = Speakers(cast).run { load(all); written(); alternate(); result(all) }
        for (p in out) println("P${if (p.title) "T" else ""}${if (p.cont) "c" else ""} " + p.segs.joinToString(" ¦ ") { (if (it.dialogue) "[${it.who}/${it.by}]" else (if (it.cue) "[C]" else "[N]")) + it.text })
        val b = Casting.assign(Book("b", "b", sessions = listOf(Session("s", 0, pages = listOf(Page("p", 1, paras = out)))), characters = cast.list))
        Script.chunks(b).forEach { println("PH ${it.who ?: "-"} ${it.tone ?: ""} ${it.text}") }
        cast.list.forEach { println("PERSO ${it.name} ${it.aliases} ${it.gender} ${it.age} ${it.trait}") }
    }

    private class Cut(val paras: List<Para>, val cast: Cast) {
        /** « Lina: Bonjour. », « -: la pluie tombe », « =: LINA. — ». */
        val lines = paras.flatMap { it.segs }.filter { it.text.isNotBlank() }.map { (if (it.cue) "=" else if (it.dialogue) cast.byId(it.who)?.name ?: "?" else "-") + ": " + it.text.trim() }
    }
    private fun cut(vararg t: String, titles: Set<Int> = emptySet()): Cut {
        val p = t.mapIndexed { i, x -> Para(listOf(Seg(x)), i in titles) }
        val cast = Cast(emptyList())
        return Cut(Speakers(cast).run { load(p); written(); alternate(); result(p) }, cast)
    }
    private fun chunks(c: Cut, names: Boolean = false) = Script.chunks(Book("b", "b", sessions = listOf(Session("s", 0, pages = listOf(Page("p", 1, paras = c.paras)))), characters = c.cast.list), names)

    private val phare = arrayOf(
        "Lina, gardienne du phare", "Mme Corvol, soixante-dix-huit ans, une valise à la main", "Tibor, le facteur, douze ans de tournée",
        "La salle des machines. Lina graisse un rouage.",
        "TIBOR, essoufflé. — Du courrier ! Et pas des factures.",
        "LINA. — Pose ça là. Mme Corvol entre, trempée. MME CORVOL, très digne. — Je cherche le bal.",
        "LINA, bas. — Elle dit « le bal » ? Ici ?",
        "Tibor regarda la valise, puis la mer. Il ne répondit pas.",
        "TIBOR (à Lina). — Laisse-la danser. (Riant.) Moi, je tiens la lampe !")

    @Test fun nomsEnCapitales() {
        val c = cut(*phare)
        assertEquals(listOf("Lina", "Mme Corvol", "Tibor"), c.cast.list.map { it.name }.sorted())
        assertTrue(c.lines.toString(), c.lines.containsAll(listOf("=: TIBOR, essoufflé. —", "Tibor: Du courrier ! Et pas des factures.", "=: MME CORVOL, très digne. —", "Mme Corvol: Je cherche le bal.",
            "Lina: Elle dit « le bal » ? Ici ?", "-: Tibor regarda la valise, puis la mer. Il ne répondit pas.", "Tibor: Laisse-la danser.", "-: (Riant.)", "Tibor: Moi, je tiens la lampe !")))
        assertEquals("rien ne se perd", phare.toList(), c.paras.map { it.text })
        assertTrue(c.paras.flatMap { it.segs }.filter { it.dialogue }.all { it.by == Seg.WRITTEN })
    }

    @Test fun genreEtAge() {
        val by = cut(*phare).cast.list.associateBy { it.name }
        assertEquals(Gender.F to Age.ADULT, by["Lina"]!!.let { it.gender to it.age })
        assertEquals(Gender.F to Age.OLD, by["Mme Corvol"]!!.let { it.gender to it.age })
        assertEquals(Gender.M, by["Tibor"]!!.gender)
        val b = Casting.assign(Book("b", "b", characters = by.values.toList()))
        assertEquals("trois voix différentes", 3, b.characters.map { it.voice }.toSet().size)
    }

    @Test fun ceQuiEstLu() {
        val c = cut(*phare); val t = chunks(c)
        assertTrue(t.toString(), t.any { it.text == "Tibor, essoufflé." && !it.dialogue })
        assertEquals("un nom seul n'est dit que la première fois", 1, chunks(cut("ANA. — Oui.", "TOM. — Non.", "ANA. — Si.", "TOM. — Ah.")).count { it.text == "Ana." })
        assertEquals("une seule voix : le nom à chaque fois", 2, chunks(cut("ANA. — Oui.", "TOM. — Non.", "ANA. — Si.", "TOM. — Ah."), true).count { it.text == "Ana." })
        assertEquals(Tone.SOFT, t.first { it.text.startsWith("Elle dit") }.tone)
        assertEquals(Tone.HAPPY, t.first { it.text.startsWith("Moi, je tiens") }.tone)
        assertNull(t.first { it.text.startsWith("Laisse-la") }.tone)
        for (x in t) assertTrue(x.to <= c.paras[x.para].text.length)
    }

    @Test fun autresFormes() {
        val a = cut("LE DOCTEUR : Asseyez-vous.", "PAUL : Non merci.", "LE DOCTEUR, sévère : J'insiste.", "PAUL : Bon.")
        assertEquals(listOf("Le docteur", "Paul", "Le docteur", "Paul"), a.lines.filter { !it.startsWith("=") }.map { it.substringBefore(":") })
        val b = cut("NOÉ", "Il pleut encore.", "SARA, à part.", "Il pleut toujours, avec lui.", "NOÉ", "Tu disais ?", "SARA", "Rien.", titles = setOf(0, 4, 6))
        assertEquals(listOf("Noé: Il pleut encore.", "Sara: Il pleut toujours, avec lui.", "Noé: Tu disais ?", "Sara: Rien."), b.lines.filter { !it.startsWith("=") })
        assertTrue("un nom n'est pas un titre", b.paras.none { it.title })
        assertEquals(Tone.SOFT, chunks(b).first { it.text.startsWith("Il pleut toujours") }.tone)
        val c = cut("Zoé : T'es où ?", "Malik : Dans le bus.", "Zoé : Encore ?", "Malik : Toujours.", "Zoé : Pff.", "Malik : J'arrive.")
        assertEquals(listOf("Malik", "Zoé"), c.cast.list.map { it.name }.sorted())
        val d = cut("JEAN. — Salut.", "JEAN-PAUL. — Salut.", "M. ROUX. — Bonjour.", "MME ROUX. — Bonjour.", "PREMIER SOLDAT. — Halte !", "SECOND SOLDAT. — Halte !", "JEAN. — Ouf.")
        assertEquals(6, d.cast.list.size)
    }

    @Test fun lesRomansNeChangentPas() {
        assertNull(Theatre.of(listOf("CHAPITRE PREMIER — Le départ", "La SNCF — encore elle — était en grève.", "— Bonjour, dit Anna.", "CHAPITRE DEUX — L'arrivée", "NOTE : à lire.", "Il vit écrit : DANGER.")))
        assertNull(Theatre.of(listOf("PARIS — Le président est arrivé.", "LONDRES — La reine aussi.", "Le menu : du poisson.")))
        assertNull(Theatre.of(listOf("Une chose : partir.", "Marie : la seule.", "Il était tard.", "J. K. Rowling écrivait.")))
    }

    @Test fun mettreEnPage() {
        // Deux points d'interligne dans un paragraphe, plus entre deux ; la suite d'une réplique est en retrait.
        fun line(x: Float, y: Float, t: String): OcrLine { var l = x; return OcrLine(t.split(' ').map { w -> OcrWord(w, 1f, l, y, l + w.length * 6f, y + 12f).also { l += w.length * 6f + 4f } }) }
        val rows = listOf(80f to 0f to "Lina, gardienne du phare de la pointe", 80f to 17f to "Tibor, facteur",
            80f to 45f to "La salle des machines est grande et froide, et personne n'y vient plus depuis que", 80f to 64f to "la lampe est électrique.",
            80f to 90f to "TIBOR, essoufflé. — Du courrier ! Et pas des factures, pour une fois, regarde donc !", 102f to 109f to "Regarde-moi ça !",
            80f to 135f to "LINA. — Pose.", 80f to 161f to "TIBOR. — Où ?", 80f to 187f to "Il chercha une place parmi les rouages, les chiffons et les bidons vides, en vain, là.", 80f to 206f to "Rien.")
        val p = Layout.pages(rows.map { (at, t) -> line(at.first, at.second + 80f, t) }, 640, 900, whole = true, exact = true).single()
        val starts = p.lines.mapIndexedNotNull { i, l -> if (l.start || i == 0) l.words[0].text else null }
        assertEquals(listOf("Lina,", "Tibor,", "La", "TIBOR,", "LINA.", "TIBOR.", "Il"), starts)
    }

    @Test fun piecesDejaImportees() {
        val old = phare.map { Para(listOf(Seg(it))) }
        val b = Book("b", "b", sessions = listOf(Session("s", 0, stage = Stage.DONE, pages = listOf(Page("p", 1, paras = old, exact = true)))), characters = listOf(Character("x", "Fantôme"), Character("y", "Lina", manual = true, voice = Voice(3))))
        val n = Theatre.recast(b, "s")
        assertTrue(n.sessions[0].played)
        assertEquals(setOf("Lina", "Mme Corvol", "Tibor"), n.characters.map { it.name }.toSet())
        assertEquals("réglée à la main", Voice(3), n.characters.first { it.name == "Lina" }.voice)
        assertTrue(n.characters.all { it.voice != null })
        val novel = b.copy(sessions = listOf(b.sessions[0].copy(pages = listOf(Page("p", 1, paras = listOf(Para(listOf(Seg("Il pleuvait."))))))))) 
        assertEquals(novel.sessions[0].pages, Theatre.recast(novel, "s").sessions[0].pages)
    }
}
