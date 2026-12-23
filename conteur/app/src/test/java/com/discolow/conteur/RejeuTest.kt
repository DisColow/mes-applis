package com.discolow.conteur

import com.discolow.conteur.data.Page
import com.discolow.conteur.data.Seg
import com.discolow.conteur.text.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Rejoue ce que le vrai OCR a lu, image par image, dans les vidéos d'essai (fichiers produits par l'essai dans
 * l'émulateur, voir EssaiCompletTest) : pages, paragraphes et dialogues doivent correspondre au texte imprimé.
 */
class RejeuTest {
    private fun frames(name: String): List<List<PageRead>> {
        val text = javaClass.getResource("/ocr/$name.ocr")?.readText()
        assumeTrue("pas de données pour $name", text != null)
        val out = mutableListOf<List<PageRead>>()
        var w = 0; var h = 0; var lines = mutableListOf<OcrLine>(); var open = false
        fun end() { if (open) out += Layout.pages(lines, w, h); lines = mutableListOf() }
        for (l in text!!.lines()) when {
            l.startsWith("I ") -> { end(); open = true; l.split(' ').let { w = it[2].toInt(); h = it[3].toInt() } }
            l.startsWith("L ") -> lines += OcrLine(l.drop(2).split('\t').map { x -> x.split(' ').let { p -> val n = p.size; OcrWord(p.dropLast(5).joinToString(" "), p[n - 5].toFloat(), p[n - 4].toFloat(), p[n - 3].toFloat(), p[n - 2].toFloat(), p[n - 1].toFloat()) } })
        }
        end(); return out
    }

    private fun read(name: String): List<Page> {
        val lex = Lexicon.load(java.io.File("src/main/assets/fr.dicz").inputStream(), "fr")
        val t = PageTracker(lex)
        frames(name).forEachIndexed { i, r -> t.add(i, r) }
        return Reading.pages(t.finish(), lex, emptyList(), { null }) { "$it" }
    }

    /** Mots et signes de ponctuation, tirets de dialogue compris. */
    private fun tokens(s: String) = Regex("[\\p{L}\\d'-]+|[—«»!?.,;:…]").findAll(s.replace('’', '\'')).map { it.value.lowercase() }.toList()

    private fun check(name: String, numbers: List<Int>, wordsMax: Int, signsMax: Int) {
        val pages = read(name)
        val want = java.io.File("src/androidTest/assets/$name.txt").readText().trim().split("\n\n")
        val got = pages.flatMap { it.paras }.fold(mutableListOf<String>()) { a, p -> if (p.cont && a.isNotEmpty()) a[a.lastIndex] = a.last() + " " + p.text else a += p.text; a }
        if (System.getenv("REJEU_VOIR") != null) got.forEach { println("| $it") }
        val isWord = { s: String -> s.any { it.isLetterOrDigit() } }
        fun diff(a: List<String>, b: List<String>): Int { val d = Array(a.size + 1) { i -> IntArray(b.size + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
            for (i in 1..a.size) for (j in 1..b.size) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            return d[a.size][b.size] }
        val a = tokens(want.joinToString("\n")); val b = tokens(got.joinToString("\n"))
        val w = diff(a.filter(isWord), b.filter(isWord)); val s = diff(a.filterNot(isWord), b.filterNot(isWord))
        val dash = { l: List<String> -> l.count { it.startsWith("—") } }
        println("$name : pages ${pages.map { it.number }}, $w mots faux sur ${a.count(isWord)}, $s signes faux sur ${a.count { !isWord(it) }}, ${got.size} paragraphes pour ${want.size}, ${dash(got)} tirets de dialogue pour ${dash(want)}")
        assertEquals(numbers, pages.map { it.number })
        assertTrue("$w mots faux", w <= wordsMax); assertTrue("$s signes faux", s <= signsMax)
        assertEquals("tirets de dialogue", dash(want), dash(got))
    }

    @Test fun livre() = check("livre", listOf(12, 13, 14), 1, 2)
    @Test fun verne() = check("verne", listOf(16, 17, 18, 19, 20), 5, 6)
}
