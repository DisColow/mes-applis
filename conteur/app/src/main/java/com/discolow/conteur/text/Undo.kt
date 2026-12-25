package com.discolow.conteur.text

import com.discolow.conteur.data.Before
import com.discolow.conteur.data.Para
import com.discolow.conteur.data.Seg

/** Revient au texte d'avant l'IA, pour relire un livre avec une autre méthode. Les voix déjà attribuées restent à leur place. */
object Undo {
    fun of(p: Para): Para {
        if (p.manual) return p
        val b = p.before ?: return guess(p)
        return p.copy(segs = recut(p.segs, b.text), doubts = b.doubts, before = null)
    }

    /** Garde dans [after] le texte de [before], si l'IA l'a changé. */
    fun remember(before: Para, after: Para): Para = after.copy(before = if (after.text == before.text) null else Before(before.text, before.doubts))

    private val TOKEN = Regex("[\\p{L}\\d]+|\\s+|[^\\p{L}\\d\\s]")

    /** Répartit [text] entre les mêmes morceaux que [segs], qui en sont une version corrigée. */
    internal fun recut(segs: List<Seg>, text: String): List<Seg> {
        val now = segs.joinToString("") { it.text }
        if (now == text) return segs
        if (segs.size < 2) return listOf((segs.firstOrNull() ?: Seg("")).copy(text = text))
        val a = TOKEN.findAll(now).map { it.value }.toList(); val b = TOKEN.findAll(text).map { it.value }.toList()
        val d = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices.reversed()) for (j in b.indices.reversed()) d[i][j] = if (a[i] == b[j]) d[i + 1][j + 1] + 1 else maxOf(d[i + 1][j], d[i][j + 1])
        // Pour chaque bout de [now], le bout pareil de [text], ou -1.
        val same = IntArray(a.size) { -1 }
        var i = 0; var j = 0
        while (i < a.size && j < b.size) if (a[i] == b[j]) same[i++] = j++ else if (d[i + 1][j] >= d[i][j + 1]) i++ else j++
        val at = IntArray(b.size + 1); for (k in b.indices) at[k + 1] = at[k] + b[k].length
        var pos = 0; var k = 0; var from = 0
        return segs.mapIndexed { n, s ->
            pos += s.text.length
            var seen = a.take(k).sumOf { it.length }
            while (k < a.size && seen < pos) seen += a[k++].length
            val to = if (n == segs.lastIndex) text.length else {
                val left = (k - 1 downTo 0).firstOrNull { same[it] >= 0 }?.let { same[it] + 1 } ?: 0
                val right = (k until a.size).firstOrNull { same[it] >= 0 }?.let { same[it] } ?: b.size
                // Un mot changé juste avant la coupure reste du côté où il était.
                at[if (k > 0 && same[k - 1] < 0) right else left]
            }
            s.copy(text = text.substring(from, maxOf(from, to))).also { from = maxOf(from, to) }
        }.filter { it.text.isNotEmpty() }
    }

    /** Page lue avant la version 2.3, qui ne gardait pas ce texte : on défait les corrections qu'on peut situer sans se tromper. */
    private fun guess(p: Para): Para {
        var out = p; val left = p.doubts.toMutableList()
        for (d in p.doubts) {
            if (!d.ai || !d.solved || d.word == d.raw) continue
            if (Regex("(?<![\\p{L}\\d])" + Regex.escape(d.word) + "(?![\\p{L}\\d])").findAll(out.text).count() != 1) continue
            // Un mot que la lecture croyait bon, ou un mot dont elle doutait déjà.
            val sure = d.choices.size == 2 && d.choices[1] == d.raw && d.choices[0] == d.word
            val old = if (sure) d.raw else d.choices.firstOrNull() ?: d.raw
            out = Corrector.replace(out, d.word, old)
            left[left.indexOf(d)] = d.copy(word = old, solved = false, ai = false)
            if (sure) left.removeAll { it.word == old && it.raw == d.raw && !it.solved }
        }
        return if (out === p) p else out.copy(doubts = left)
    }
}
