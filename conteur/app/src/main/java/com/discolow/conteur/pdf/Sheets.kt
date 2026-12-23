package com.discolow.conteur.pdf

import com.discolow.conteur.pdf.PdfText.Sheet
import com.discolow.conteur.text.*
import kotlin.math.abs

/** Des pages d'un PDF aux pages du livre : en-têtes répétés, doubles pages, numéros. */
object Sheets {
    /** Une page du livre. [sheet] : sa place dans le PDF. [half] : c'est la moitié d'une double page. */
    class Leaf(val page: TrackedPage, val sheet: Int, val half: Boolean)

    /** [exact] : cette page vient du texte du PDF, pas de l'OCR. */
    fun leaves(sheets: List<Sheet>, lex: Lexicon, exact: (Int) -> Boolean): List<Leaf> {
        val out = mutableListOf<Leaf>()
        val at = mutableListOf<Int>()
        for ((i, x) in withoutHeaders(sheets).withIndex()) {
            val (sheet, nums) = x
            var reads = Layout.pages(sheet.lines, sheet.width, sheet.height, whole = true, exact = exact(i))
            // Page en hauteur coupée en deux : ce sont des colonnes, pas deux pages.
            if (reads.size > 1 && sheet.width <= sheet.height) reads = listOf(PageRead(Side.SINGLE, reads.flatMap { it.lines }, reads.firstNotNullOfOrNull { it.number }, reads[0].box, exact(i)))
            for ((k, r) in reads.withIndex()) {
                val p = TrackedPage(out.size)
                p.seen += TrackedPage.Seen(out.size, r, Merger.score(r, lex))
                p.number = r.number ?: if (nums.size == reads.size) nums[k] else null
                out += Leaf(p, i, reads.size > 1)
                at += if (sheet.width > sheet.height && sheets.count { it.width > it.height } * 2 > sheets.size) 2 * i + (if (r.side == Side.RIGHT) 1 else 0) else i
            }
        }
        val fixed = numbers(at, out.map { it.page.number })
        out.forEachIndexed { i, l -> l.page.number = fixed[i] }
        return out
    }

    /**
     * Numéros de toutes les pages, d'après leur place [at] et les numéros imprimés qu'on a pu lire : l'écart entre les deux
     * est le même d'une page à ses voisines. Sans numéros imprimés, c'est la place dans le PDF.
     */
    fun numbers(at: List<Int>, printed: List<Int?>): List<Int?> {
        val gaps = at.indices.mapNotNull { i -> printed[i]?.let { i to it - at[i] } }
        fun mode(l: List<Pair<Int, Int>>) = l.groupingBy { it.second }.eachCount().maxByOrNull { it.value }?.takeIf { it.value > 1 }?.key
        val general = mode(gaps) ?: return if (at.size == 1 && printed[0] != null) printed else at.map { it + 1 }
        return at.indices.map { i -> (at[i] + (mode(gaps.filter { abs(it.first - i) <= 5 }) ?: general)).takeIf { it > 0 } }
    }

    /** Retire les titres courants et pieds de page répétés, et renvoie les numéros de page qu'ils contenaient. */
    private fun withoutHeaders(sheets: List<Sheet>): List<Pair<Sheet, List<Int>>> {
        class Row(val lines: List<OcrLine>, val y: Float) {
            val text = lines.sortedBy { it.words.first().l }.joinToString(" ") { it.text }
            val key = letters(text)
            /** Les titres des deux moitiés d'une double page peuvent être sur la même rangée : chacun compte aussi seul. */
            val keys = (listOf(key) + lines.map { letters(it.text) }.filter { it.length > 6 }).distinct()
            private fun letters(s: String) = s.filter { it.isLetter() }.lowercase()
        }
        val edges = sheets.map { s ->
            val h = Layout.median(s.lines.flatMap { it.words }.map { it.b - it.t })
            val rows = mutableListOf<MutableList<OcrLine>>()
            fun mid(l: OcrLine) = l.words.map { (it.t + it.b) / 2 }.average().toFloat()
            for (l in s.lines.sortedBy { mid(it) }) if (rows.isNotEmpty() && mid(l) - mid(rows.last()[0]) < 0.5f * h) rows.last() += l else rows += mutableListOf(l)
            (rows.take(2) + rows.drop(2).takeLast(2)).map { Row(it, mid(it[0]) / s.height) }
        }
        // Répété à la même hauteur sur au moins trois pages proches : ce n'est pas le texte du livre.
        // L'OCR ne lit pas toujours ce titre de la même façon, et un scan de travers le déplace un peu.
        fun same(a: String, b: String) = a == b || a.length > 6 && Lexicon.distance(a, b, a.length / 6) <= a.length / 6
        fun same(a: Row, b: Row) = abs(a.y - b.y) < 0.02f && a.keys.any { x -> b.keys.any { same(x, it) } }
        fun header(i: Int, r: Row): Boolean {
            if (r.key.length < 3) return false
            // Le même titre en haut des deux moitiés d'une double page.
            if (edges[i].any { it !== r && it.key.length > 6 && same(r, it) }) return true
            return (maxOf(0, i - 12)..minOf(edges.lastIndex, i + 12)).count { j -> j == i || edges[j].any { same(r, it) } } >= 3
        }
        return sheets.mapIndexed { i, s ->
            val gone = edges[i].filter { header(i, it) }
            val nums = gone.flatMap { r -> r.text.split(' ').mapNotNull { w -> w.trim { !it.isLetterOrDigit() }.takeIf { it.length in 1..4 && it.all(Char::isDigit) }?.toInt() } }
            val lines = gone.flatMap { it.lines }.toSet()
            Sheet(s.lines.filter { it !in lines }, s.width, s.height) to nums
        }
    }
}
