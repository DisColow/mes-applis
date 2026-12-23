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

/** Le texte tiré d'un PDF doit être exactement celui du livre : mots, paragraphes et numéros de page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PdfTest {
    private fun read(f: File): List<Page> = PdfText(RuntimeEnvironment.getApplication(), f).use { p ->
        val leaves = Sheets.leaves((0 until p.pages).map { p.page(it) }, FR) { true }
        Reading.pages(leaves.map { it.page }, FR, emptyList(), { null }) { "$it" }
    }
    private fun paras(pages: List<Page>) = pages.flatMap { it.paras }.fold(mutableListOf<String>()) { a, p -> if (p.cont && a.isNotEmpty()) a[a.lastIndex] = a.last() + " " + p.text else a += p.text; a }
    /** Sans tenir compte des espaces autour des signes. */
    private fun flat(s: String) = s.replace('’', '\'').replace("...", "…").replace(Regex("\\s+(?=[;:!?»…,.—])|(?<=[«—])\\s+"), "").replace(Regex("\\s+"), " ").trim()

    @Test fun roman() {
        val pages = read(File("src/androidTest/assets/verne.pdf"))
        assertEquals((16..15 + pages.size).toList(), pages.map { it.number })
        assertEquals(File("src/androidTest/assets/verne.txt").readText().trim().split("\n\n").joinToString("\n", transform = ::flat), paras(pages).joinToString("\n", transform = ::flat))
        assertTrue("aucun doute sur un texte exact", pages.all { p -> p.paras.all { it.doubts.isEmpty() } })
    }

    /** Un livre entier : PDF_LIVRE=livre.pdf, avec à côté livre.txt. */
    @Test fun livreEntier() {
        val f = File(System.getenv("PDF_LIVRE") ?: return)
        fun <T> timed(what: String, g: () -> T): T { val t = System.nanoTime(); return g().also { println("$what : %.1f s".format((System.nanoTime() - t) / 1e9)) } }
        FR
        val pages = timed("lecture") { read(f) }
        val want = File(f.path.replace(".pdf", ".txt")).readText().trim().split("\n\n").map(::flat); val got = paras(pages).map(::flat)
        println("${pages.size} pages, numéros ${pages.first().number} à ${pages.last().number}, ${got.size} paragraphes pour ${want.size}")
        val a = want.toSet(); val b = got.toSet()
        println("absents : ${want.count { it !in b }}, en trop : ${got.count { it !in a }}")
        val x = got.filter { it !in a }
        for (w in want.filter { it !in b }.take(40)) { val g = x.maxBy { it.commonPrefixWith(w).length }; val k = maxOf(0, g.commonPrefixWith(w).length - 25); println("- ${w.drop(k).take(80)}\n+ ${g.drop(k).take(80)}") }
        val cast = Cast(emptyList()); val all = pages.flatMap { it.paras }
        val out = timed("voix") { Speakers(cast).run { load(all); written(); alternate(); result(all) } }
        println("${out.sumOf { p -> p.segs.count { it.dialogue } }} morceaux de réplique, ${out.sumOf { p -> p.segs.count { it.dialogue && it.who == null } }} sans auteur, personnages : " + cast.list.joinToString { it.name })
        val book = Book("x", "x", sessions = listOf(Session("s", 1, pages = Reading.mapParas(pages) { out })), characters = cast.list)
        timed("distribution") { Casting.assign(book) }
        println("${timed("phrases") { Script.chunks(book) }.size} phrases")
        assertEquals(emptyList<IntRange>(), book.missing())
    }

    @Test fun `titre courant d'un scan, mal lu et de travers`() {
        fun line(s: String, x: Float, y: Float) = OcrLine(s.split(' ').mapIndexed { i, w -> OcrWord(w, 0.8f, x + i * 90, y, x + i * 90 + 80, y + 20) })
        val heads = listOf("LE TOUR DU MONDE", "LE TOUR OU MONDE", "LE TOUB DU MONDE")
        val sheets = heads.mapIndexed { i, t -> PdfText.Sheet(listOf(line(t, 200f, 50f + 6 * i)) + (1..8).map { line("Phrase numéro ${"abcdefgh"[it - 1]} de la page ${"xyz"[i]}.", 100f, 100f + 35 * it) } + line("${30 + i}", 300f, 500f), 700, 1000) }
        val leaves = Sheets.leaves(sheets, FR) { false }
        assertEquals(listOf(30, 31, 32), leaves.map { it.page.number })
        assertTrue(leaves.none { "MONDE" in it.page.best.read.text })
    }

    @Test fun `une voix changée plus loin ne coupe pas la phrase en cours`() {
        val a = List(40) { Chunk("p", it, 0, 5, "Mot $it.", null, true, 0) }
        val far = a.toMutableList().also { it[30] = it[30].copy(who = "fix") }
        assertTrue(Script.sameAround(a, far, 3, 3)); assertFalse(Script.sameAround(a, far, 28, 28)); assertFalse(Script.sameAround(a, far.drop(1), 3, 3))
    }

    @Test fun `numéros imprimés absents, décalés ou mal lus`() {
        assertEquals(listOf(1, 2, 3), Sheets.numbers(listOf(0, 1, 2), listOf(null, null, null)))
        assertEquals(listOf(null, null, 1, 2, 3, 4, 5), Sheets.numbers((0..6).toList(), listOf(null, null, null, 2, 3, 72, 5)))
        assertEquals(listOf(10, 11, 12, 13), Sheets.numbers(listOf(0, 1, 2, 3), listOf(10, 11, null, 13)))
    }

    @Test fun `les pages blanches d'un PDF ne manquent pas`() {
        val s = Session("a", 1, pdf = true, pages = listOf(3, 5, 8).map { Page("$it", it) })
        assertEquals(emptyList<IntRange>(), Book("b", "b", sessions = listOf(s)).missing())
        assertEquals(listOf(9..11), Book("b", "b", sessions = listOf(s, Session("c", 2, pages = listOf(Page("12", 12))))).missing())
    }

    /** Doubles pages scannées : les deux titres courants sont sur la même rangée, sauf sur la dernière feuille, à moitié vide. */
    @Test fun `titre courant d'une dernière feuille à moitié vide`() {
        fun line(t: String, x: Float, y: Float): OcrLine { var l = x; return OcrLine(t.split(' ').map { w -> OcrWord(w, 0.99f, l, y, l + 11f * w.length, y + 20f).also { l += 11f * w.length + 9f } }) }
        val text = listOf("Le navire quittait lentement le port", "et la foule agitait des mouchoirs", "pendant que le vent se levait enfin", "sur la mer grise et sans fin ce soir")
        fun half(x: Float, n: Int) = listOf(line("LE TOUR DU MONDE", x + 90f, 40f)) + (0 until 12).map { line(text[(it + n) % 4], x, 110f + 34f * it) }
        val sheets = (0 until 4).map { i -> com.discolow.conteur.pdf.PdfText.Sheet(half(60f, i) + if (i < 3) half(660f, i + 1) else emptyList(), 1200, 700) }
        val leaves = com.discolow.conteur.pdf.Sheets.leaves(sheets, FR) { false }
        assertEquals(7, leaves.size); org.junit.Assert.assertTrue(leaves.none { "MONDE" in it.page.best.read.text })
    }
}
