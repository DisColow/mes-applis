package com.discolow.echo.voice

import com.discolow.echo.data.Lang
import java.text.BreakIterator
import java.util.Locale

/** Un morceau de texte à dire d'un trait, et le silence qui le suit. */
class Line(val text: String, val pause: Float)

object Script {
    private const val LONG = 11f

    /** Durée approximative de [text], en secondes. */
    fun seconds(text: String, lang: Lang) = text.toByteArray().size / lang.rate

    /** Découpe un texte en morceaux d'une dizaine de secondes au plus, aux fins de phrases, sinon aux virgules, sinon aux mots. */
    fun lines(text: String, lang: Lang): List<Line> {
        val out = ArrayList<Line>()
        val place = Locale.forLanguageTag(lang.code)
        for (para in text.split(Regex("\\n+")).map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.any(Char::isLetterOrDigit) }) {
            val said = Numbers.spell(para, lang.code)
            val bits = cut(said, BreakIterator.getSentenceInstance(place)).flatMap { s ->
                if (seconds(s, lang) <= LONG) listOf(s)
                else s.split(Regex("(?<=[,;:，、；：،])\\s*")).filter { it.isNotBlank() }.flatMap { c -> if (seconds(c, lang) <= LONG) listOf(c) else pack(cut(c, BreakIterator.getLineInstance(place)), lang, LONG * 0.8f) }
            }
            // Les phrases courtes sont réunies : elles sonnent mieux ensemble que seules.
            val lines = pack(bits, lang, LONG)
            lines.forEachIndexed { i, l -> out += Line(l, if (i == lines.lastIndex) 0.55f else 0.22f) }
        }
        return out
    }

    private fun pack(bits: List<String>, lang: Lang, most: Float): List<String> {
        val out = ArrayList<String>()
        for (b in bits) {
            val both = if (out.isEmpty()) "" else out.last() + b
            if (out.isNotEmpty() && seconds(both, lang) <= most) out[out.lastIndex] = both else out += b
        }
        return out.map { it.trim() }.filter { it.any(Char::isLetterOrDigit) }
    }

    private fun cut(s: String, by: BreakIterator): List<String> {
        by.setText(s)
        val out = ArrayList<String>(); var a = by.first(); var b = by.next()
        while (b != BreakIterator.DONE) { out += s.substring(a, b); a = b; b = by.next() }
        return out
    }
}
