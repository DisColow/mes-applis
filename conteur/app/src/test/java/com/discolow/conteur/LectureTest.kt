package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LectureTest {
    private val livre = resource("livre.txt")

    private fun film(noise: Float, angle: Float, seed: Int = 1): Pair<PageTracker, FauxLivre> {
        val r = Random(seed); val f = FauxLivre(livre); val t = PageTracker(FR)
        var frame = 0
        var l = 0
        while (l < f.pages.size) {
            repeat(4) { k -> t.add(frame++, Layout.pages(f.shot(l, l + 1, r, noise, angle, if (k == 2) 5..7 else IntRange.EMPTY), f.width, f.height)) }
            // La feuille se lève : à droite on voit déjà la page d'après, à gauche encore l'ancienne.
            t.add(frame++, Layout.pages(f.shot(l, l + 3, r, noise, angle), f.width, f.height))
            t.add(frame++, Layout.pages(f.shot(null, null, r, noise, angle), f.width, f.height))
            l += 2
        }
        return t to f
    }

    private fun read(noise: Float, angle: Float, seed: Int = 1): List<Page> {
        val (t, _) = film(noise, angle, seed)
        return Reading.pages(t.finish(), FR, emptyList(), { null }) { "p$it" }
    }

    private val expected = livre.trim().split("\n\n")
    private fun words(s: String) = s.replace("—", " ").split(Regex("\\s+")).map { Lexicon.norm(Lexicon.core(it)) }.filter { it.isNotEmpty() }

    @Test fun `pages dans l'ordre, sans doublon, avec leur numéro`() {
        val pages = read(0f, 0f)
        assertEquals((12 until 12 + pages.size).toList(), pages.map { it.number })
        assertEquals(words(livre), pages.flatMap { it.paras }.flatMap { words(it.text) })
    }

    @Test fun `paragraphes et césures`() {
        val pages = read(0f, 0f)
        val paras = mutableListOf<String>()
        for (p in pages.flatMap { it.paras }) if (p.cont) paras[paras.lastIndex] += " " + p.text else paras += p.text
        assertEquals(expected, paras)
        assertTrue(pages.first().paras[0].title && pages.first().paras[1].title)
    }

    @Test fun `film penché et bruité`() {
        for ((angle, seed) in listOf(4f to 1, -6f to 2, 0f to 3)) {
            val got = read(0.06f, angle, seed).flatMap { it.paras }.flatMap { words(it.text) }
            val want = words(livre)
            val wrong = want.zip(got).count { it.first != it.second } + kotlin.math.abs(want.size - got.size)
            println("angle $angle : $wrong mots faux sur ${want.size}")
            assertTrue("$wrong mots faux", wrong <= want.size / 50)
        }
    }

    @Test fun `refilmer la dernière page ne la lit pas deux fois`() {
        val first = read(0f, 0f)
        val (t, _) = film(0f, 0f, 9)
        val again = Reading.pages(t.finish(), FR, first.takeLast(2), { null }) { "q$it" }
        assertEquals(first.size - 2, again.size)
    }

    @Test fun `sens du texte dans l'image`() {
        fun line(x: Float, y: Float, dx: Float, dy: Float) = OcrLine(List(5) { k -> OcrWord("mot", 1f, x + k * dx, y + k * dy, x + k * dx + 40, y + k * dy + 40) }, 0f)
        fun page(dx: Float, dy: Float) = Layout.heading(List(6) { line(500f + it * dy, 500f + it * dx, dx, dy) })
        assertEquals(0, page(60f, 2f)); assertEquals(90, page(-3f, 60f)); assertEquals(180, page(-60f, 0f)); assertEquals(270, page(1f, -60f))
        assertEquals(null, Layout.heading(emptyList()))
    }

    @Test fun `numéros de page`() {
        assertEquals(12 to true, Layout.pageNumber("- 12 -"))
        assertEquals(110 to true, Layout.pageNumber("1l0"))
        assertEquals(12 to false, Layout.pageNumber("12 LES MISÉRABLES"))
        assertNull(Layout.pageNumber("Il partit."))
    }

    @Test fun `pages manquantes`() {
        fun p(n: Int?) = Page("$n", n)
        val b = Book("x", "x", sessions = listOf(Session("s", 0, pages = listOf(p(4), p(5), p(8), p(null), p(10), p(14)))))
        assertEquals(listOf(6..7, 11..13), b.missing())
    }

    @Test fun correction() {
        val c = Corrector(FR)
        fun fix(s: String): Pair<String, List<Doubt>> {
            val t = s.split(" ").mapIndexed { i, w -> Token(w, i == 0, false, !FR.known(w)) }
            return c.paragraphs(t).single().let { it.text to it.doubts }
        }
        assertEquals("La pluie tombait au bout du quai.", fix("La pluie tornbait au bout du qnai.").first)
        assertEquals("Il prit la maison et l'homme.", fix("Il prit la rnaison et l'hornme.").first)
        assertEquals("Le capitaine Morvan leva la tête.", fix("Le capitaine Morvan leva la tête.").first)
        assertTrue(fix("Le capitaine Morvan leva la tête.").second.isEmpty())
        val (t, d) = fix("Il xqzvk la porte.")
        assertEquals("Il xqzvk la porte.", t); assertEquals("xqzvk", d.single().raw)
    }

    @Test fun typographie() {
        assertEquals("— Fermez ! cria-t-il.", Corrector.typography("-Fermez! cria-t-il.", "fr"))
        assertEquals("« Qui donc ? » souffla-t-elle…", Corrector.typography("«Qui donc?» souffla-t-elle...", "fr"))
        assertEquals("“Who?” he said!", Corrector.typography("“Who?” he said !", "en"))
    }
}
