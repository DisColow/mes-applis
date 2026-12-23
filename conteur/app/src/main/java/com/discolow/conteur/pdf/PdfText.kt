package com.discolow.conteur.pdf

import android.content.Context
import com.discolow.conteur.text.Layout
import com.discolow.conteur.text.OcrLine
import com.discolow.conteur.text.OcrWord
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.Closeable
import java.io.File
import java.io.StringWriter
import java.text.Normalizer

/** Le texte contenu dans un PDF, mot par mot avec sa position : la même forme que ce que donne l'OCR. */
class PdfText(context: Context, file: File) : Closeable {
    private val doc: PDDocument

    init {
        PDFBoxResourceLoader.init(context)
        doc = PDDocument.load(file, "", MemoryUsageSetting.setupMixed(32L shl 20))
    }

    val pages get() = doc.numberOfPages
    override fun close() = doc.close()

    /** Une page vue par l'OCR ou par le PDF. */
    class Sheet(val lines: List<OcrLine>, val width: Int, val height: Int)

    fun page(index: Int): Sheet {
        val p = doc.getPage(index)
        val flip = p.rotation % 180 != 0
        val w = p.cropBox.width; val h = p.cropBox.height
        val s = Stripper()
        s.startPage = index + 1; s.endPage = index + 1
        s.writeText(doc, StringWriter())
        return Sheet(s.result(), (if (flip) h else w).toInt(), (if (flip) w else h).toInt())
    }

    private class Glyph(val text: String, val size: Float, val l: Float, val r: Float, val y: Float)

    private class Stripper : PDFTextStripper() {
        private class Line(val dir: Float, val words: MutableList<Pair<OcrWord, Float>> = mutableListOf())
        private val lines = mutableListOf<Line>()
        private var fresh = true

        init { sortByPosition = false; suppressDuplicateOverlappingText = true }

        override fun writeLineSeparator() { fresh = true }

        /** Appelé pour chaque mot. Une espace insécable peut encore en contenir deux : « Quoi ! ». */
        override fun writeString(text: String, positions: MutableList<TextPosition>) {
            var word = mutableListOf<Glyph>()
            val dir = positions.firstOrNull()?.dir ?: return
            if (fresh || lines.lastOrNull()?.dir != dir) { lines += Line(dir); fresh = false }
            fun flush() { if (word.isNotEmpty()) add(word, lines.last()); word = mutableListOf() }
            for (p in positions) {
                val s = clean(p.unicode ?: continue)
                val g = Glyph(s, p.fontSizeInPt, p.xDirAdj, p.xDirAdj + p.widthDirAdj, p.yDirAdj)
                if (s.isBlank()) flush() else word += g
            }
            flush()
        }

        private fun add(glyphs: List<Glyph>, line: Line) {
            val big = glyphs.maxOf { it.size }
            // Appel de note : « mot³ » écrit avec un petit chiffre collé au mot.
            val keep = glyphs.filterNot { g -> g.size < 0.8f * big && g.text.all { it.isDigit() } }
            val before = line.words.lastOrNull()
            if (before != null && big < 0.75f * before.second && glyphs.all { g -> g.text.all { it.isDigit() } }) return
            val text = Normalizer.normalize(keep.joinToString("") { it.text }, Normalizer.Form.NFC)
                .let { t -> t.mapIndexedNotNull { i, c -> if (c != '\u00AD') c else if (i == t.lastIndex) '-' else null }.joinToString("") }
            if (text.isEmpty()) return
            val y = keep.last().y
            line.words += OcrWord(text, 1f, keep.minOf { it.l }, y - 0.7f * big, keep.maxOf { it.r }, y + 0.1f * big) to big
        }

        fun result(): List<OcrLine> {
            // Un filigrane ou une mention dans la marge est écrit dans un autre sens que la page.
            val dir = lines.groupBy { it.dir }.maxByOrNull { (_, l) -> l.sumOf { it.words.size } }?.key ?: return emptyList()
            val all = lines.filter { it.dir == dir && it.words.isNotEmpty() }.map { l -> l.words.map { it.first }.toMutableList() }.toMutableList()
            initials(all)
            return all.filter { it.isNotEmpty() }.map { OcrLine(it) }
        }

        /** Lettrine : la grande lettre du début de chapitre est rendue à son mot. */
        private fun initials(all: MutableList<MutableList<OcrWord>>) {
            val h = Layout.median(all.flatten().map { it.b - it.t })
            for (line in all.toList()) {
                val c = line.first()
                if (c.b - c.t < 1.8f * h || c.text.count { it.isLetter() } != 1 || !c.text.last().isUpperCase()) continue
                val next = line.getOrNull(1)?.let { line } ?: all.filter { o -> o !== line && o.isNotEmpty() && o[0].b - o[0].t < 1.6f * h && o[0].l >= c.r - 0.5f * h && o[0].l < c.r + 2 * h && o[0].b > c.t && o[0].t < c.b }.minByOrNull { it[0].t } ?: continue
                val at = if (next === line) 1 else 0
                val w = next[at]
                // « À » ou « L' » restent des mots à part.
                val gap = w.l - c.r > 0.35f * h && c.text.last() in "AÀYÔO"
                next[at] = if (gap) w else w.copy(text = c.text + w.text)
                if (gap) next.add(at, w.copy(text = c.text, r = w.l - 0.2f * h, l = w.l - h))
                line.removeAt(0)
            }
        }
    }

    companion object {
        private val LIGATURES = mapOf('ﬀ' to "ff", 'ﬁ' to "fi", 'ﬂ' to "fl", 'ﬃ' to "ffi", 'ﬄ' to "ffl", 'ﬅ' to "st", 'ﬆ' to "st")
        private fun clean(s: String) = buildString {
            for (c in s) when {
                c in LIGATURES -> append(LIGATURES[c])
                c.isWhitespace() || c == '\u00A0' || c == '\u202F' || c == '\u2007' -> append(' ')
                // Signes invisibles et symboles propres à une police (puces…).
                c != '\u00AD' && (Character.getType(c).toByte() in listOf(Character.FORMAT, Character.PRIVATE_USE, Character.CONTROL) || c == '\uFFFD') -> {}
                else -> append(c)
            }
        }
    }
}
