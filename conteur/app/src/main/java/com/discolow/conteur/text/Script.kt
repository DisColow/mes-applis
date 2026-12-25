package com.discolow.conteur.text

import com.discolow.conteur.data.Book
import com.discolow.conteur.data.Voice

/** Une phrase à lire : où elle est dans le livre, qui la dit, et le silence qui la suit. */
data class Chunk(val page: String, val para: Int, val from: Int, val to: Int, val text: String, val who: String?, val dialogue: Boolean, val pause: Int, val tone: Tone? = null)

/** Transforme un livre en suite de phrases à dire. */
object Script {
    /** Nombre de phrases préparées d'avance. */
    const val AHEAD = 20

    /** [names] : dire le nom à chaque réplique d'une pièce, quand une seule voix lit tout. Sinon, seulement la première fois et devant une indication (« Lina, bas. »). */
    fun chunks(book: Book, names: Boolean = false): List<Chunk> {
        val met = HashSet<String>()
        val out = mutableListOf<Chunk>()
        val pages = book.pages
        for ((pi, page) in pages.withIndex()) for ((i, p) in page.paras.withIndex()) {
            var pos = 0
            val first = out.size
            val tones = Tone.of(p.segs, page.paras.getOrNull(i - 1)?.takeIf { !it.title && it.segs.lastOrNull()?.dialogue == false }?.segs?.last()?.text,
                page.paras.getOrNull(i - 1)?.segs?.lastOrNull()?.takeIf { it.cue }?.text)
            for ((k, s) in p.segs.withIndex()) {
                if (s.cue && !s.dialogue) {
                    val next = p.segs.getOrNull(k + 1) ?: page.paras.getOrNull(i + 1)?.segs?.firstOrNull()
                    val (name, stage) = Theatre.parts(s.text)
                    val say = listOf(if (met.add(next?.who ?: name) || names || stage.isNotEmpty()) book.character(next?.who)?.name ?: Theatre.pretty(name) else "", stage).filter { it.isNotEmpty() }.joinToString(", ")
                    if (say.any { it.isLetterOrDigit() }) out += Chunk(page.id, i, pos, pos + s.text.trimEnd().length, say.replaceFirstChar { it.uppercase() } + ".", null, false, 200)
                    pos += s.text.length
                    continue
                }
                val parts = sentences(s.text)
                for ((a, b) in parts) {
                    val text = s.text.substring(a, b)
                    if (text.none { it.isLetterOrDigit() }) continue
                    val pause = when { text.trimEnd().lastOrNull() in listOf('.', '!', '?', '…', '»') -> 220; else -> 60 }
                    out += Chunk(page.id, i, pos + a, pos + b, text.trim(), s.who, s.dialogue, pause, tones[k])
                }
                pos += s.text.length
                // Entre une réplique et son incise : presque pas de silence.
                if (k < p.segs.lastIndex && out.size > first) out[out.lastIndex] = out.last().copy(pause = 90)
            }
            if (out.size > first) {
                val next = page.paras.getOrNull(i + 1) ?: pages.getOrNull(pi + 1)?.paras?.firstOrNull()
                out[out.lastIndex] = out.last().copy(pause = when { p.title -> 1100; next?.title == true -> 1400; next?.cont == true -> 40; else -> 480 })
            }
        }
        return out
    }

    private val END = Regex("[.!?…]+[»”\"]?\\s+(?=[\\p{Lu}«“—0-9])")
    private val SHORT = Regex("(?:^|\\s)(?:M|MM|Mr|Mrs|Dr|St|\\p{Lu})$")

    /** Coupe en phrases, sans en faire de trop courtes (mal dites) ni de trop longues (longues à préparer). */
    fun sentences(s: String, min: Int = 28, max: Int = 240): List<Pair<Int, Int>> {
        val cuts = mutableListOf<Int>()
        for (m in END.findAll(s)) {
            val before = s.substring(maxOf(0, m.range.first - 4), m.range.first)
            if (s[m.range.first] == '.' && SHORT.containsMatchIn(before)) continue
            cuts += m.range.last + 1
        }
        cuts += s.length
        val out = mutableListOf<Pair<Int, Int>>()
        var from = 0
        for (c in cuts) {
            if (c - from < min && c < s.length) continue
            out += from to c; from = c
        }
        if (from < s.length) out += from to s.length
        if (out.size > 1 && out.last().let { it.second - it.first } < min) { val l = out.removeAt(out.lastIndex); val p = out.removeAt(out.lastIndex); out += p.first to l.second }
        return out.flatMap { (a, b) -> long(s, a, b, max) }
    }

    private fun long(s: String, a: Int, b: Int, max: Int): List<Pair<Int, Int>> {
        if (b - a <= max) return listOf(a to b)
        val mid = (a + b) / 2
        val near = { set: String -> (a + 30 until b - 30).filter { s[it] in set && s[it + 1] == ' ' }.minByOrNull { kotlin.math.abs(it - mid) } }
        val cut = near(";:") ?: near(",") ?: (a + 30 until b - 30).filter { s[it] == ' ' }.minByOrNull { kotlin.math.abs(it - mid) } ?: return listOf(a to b)
        return long(s, a, cut + 1, max) + long(s, cut + 1, b, max)
    }

    /** Mêmes phrases aux mêmes places, et aucun changement dans celles qui sont déjà préparées ? */
    fun sameAround(old: List<Chunk>, new: List<Chunk>, was: Int, now: Int): Boolean =
        was == now && old.size == new.size && (was until minOf(was + AHEAD + 3, old.size)).all { old[it] == new[it] }

    fun voice(book: Book, c: Chunk): Voice {
        val narrator = book.narrator ?: Casting.NARRATOR
        if (!c.dialogue) return narrator
        return book.character(c.who)?.voice ?: Casting.stranger(narrator)
    }
}
