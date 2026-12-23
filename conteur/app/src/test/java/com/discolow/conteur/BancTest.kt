package com.discolow.conteur

import com.discolow.conteur.data.Page
import com.discolow.conteur.data.Seg
import com.discolow.conteur.text.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class BancTest {
    private fun frames(name: String): List<List<PageRead>> {
        val text = java.io.File(name).readText()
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

    /** La première image d'un fichier : lignes repérées, largeur, hauteur. */
    fun shot(name: String): Triple<List<OcrLine>, Int, Int> {
        var w = 0; var h = 0; val lines = mutableListOf<OcrLine>()
        for (l in java.io.File(name).readLines()) if (l.startsWith("I ")) { if (w > 0) break; l.split(' ').let { w = it[2].toInt(); h = it[3].toInt() } }
            else if (l.startsWith("L ")) lines += OcrLine(l.drop(2).split('\t').map { x -> x.split(' ').let { p -> val n = p.size; OcrWord(p.dropLast(5).joinToString(" "), p[n - 5].toFloat(), p[n - 4].toFloat(), p[n - 3].toFloat(), p[n - 2].toFloat(), p[n - 1].toFloat()) } })
        return Triple(lines, w, h)
    }

    /** Mots et signes de ponctuation, tirets de dialogue compris. */
    private fun tokens(s: String) = Regex("[\\p{L}\\d'-]+|[—«»!?.,;:…]").findAll(s.replace('’', '\'')).map { it.value.lowercase() }.toList()

    fun score(pages: List<Page>, name: String): String {
        val want = (if (name.startsWith("/")) java.io.File(name) else java.io.File("src/androidTest/assets/$name.txt")).readText().trim().split("\n\n")
        val got = pages.flatMap { it.paras }.fold(mutableListOf<String>()) { a, p -> if (p.cont && a.isNotEmpty()) a[a.lastIndex] = a.last() + " " + p.text else a += p.text; a }
        if (System.getenv("REJEU_VOIR") != null) got.forEach { println("| $it") }
        val isWord = { s: String -> s.any { it.isLetterOrDigit() } }
        fun diff(a: List<String>, b: List<String>): Int { val d = Array(a.size + 1) { i -> IntArray(b.size + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
            for (i in 1..a.size) for (j in 1..b.size) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            return d[a.size][b.size] }
        val a = tokens(want.joinToString("\n")); val b = tokens(got.joinToString("\n"))
        val w = diff(a.filter(isWord), b.filter(isWord)); val s = diff(a.filterNot(isWord), b.filterNot(isWord))
        val dash = { l: List<String> -> l.count { it.startsWith("—") } }
        return "pages ${pages.map { it.number }} $w faux/${a.count(isWord)}, $s signes/${a.count { !isWord(it) }}, ${got.size}/${want.size} par., tirets ${dash(got)}/${dash(want)}"
    }

    @Test fun banc() { assumeTrue(System.getenv("BANC") != null)
        val dir = System.getenv("BANC")!!; val ref = System.getenv("BANC_REF") ?: "verne"
        for (v in System.getenv("BANC_V")!!.split(' ')) for (m in System.getenv("BANC_M")!!.split(' ')) {
            val fs = m.split('+').map { java.io.File("$dir/$v-$it.ocr") }; if (fs.any { !it.exists() }) continue
            // Plusieurs lectures par image : on les intercale.
            val all = fs.map { frames(it.path) }
            val lex = Lexicon.load(java.io.File("src/main/assets/fr.dicz").inputStream(), "fr"); val t = PageTracker(lex)
            for (i in all[0].indices) for (a in all) t.add(i, a[i])
            val pages = Reading.pages(t.finish(), lex, emptyList(), { null }) { "$it" }
            println("BANC $v $m : " + score(pages, ref))
            if (System.getenv("BANC_VOIR") != null) pages.forEach { p -> println("== ${p.number}"); p.paras.forEach { println("| ${it.text}") } }
        }
    }
}
