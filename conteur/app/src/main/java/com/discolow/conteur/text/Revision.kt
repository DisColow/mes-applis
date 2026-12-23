package com.discolow.conteur.text

import com.discolow.conteur.data.Doubt
import com.discolow.conteur.data.Para

/** Compare deux versions d'un texte mot à mot, et reporte des corrections dans un paragraphe. */
internal object Revision {
    class W(val text: String, val at: IntRange, val key: String, val first: Boolean)

    fun split(s: String): List<W> {
        val out = mutableListOf<W>()
        for (m in Regex("[\\p{L}\\d]+(?:['’-][\\p{L}\\d]+)*['’]?").findAll(s)) {
            val before = s.substring(0, m.range.first).trimEnd()
            out += W(m.value, m.range, Lexicon.norm(m.value), before.isEmpty() || before.last() in ".!?…—«:»")
        }
        return out
    }

    /** Ce qui diffère entre les deux textes. [gaps] : aussi les mots présents d'un seul côté (l'autre plage est alors vide). */
    fun hunks(a: List<W>, b: List<W>, gaps: Boolean = false): List<Pair<IntRange, IntRange>> {
        val d = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices.reversed()) for (j in b.indices.reversed()) d[i][j] = if (a[i].key == b[j].key) d[i + 1][j + 1] + 1 else maxOf(d[i + 1][j], d[i][j + 1])
        val out = mutableListOf<Pair<IntRange, IntRange>>()
        var i = 0; var j = 0
        while (i < a.size || j < b.size) {
            val x = i; val y = j
            while (i < a.size || j < b.size) {
                if (i < a.size && j < b.size && a[i].key == b[j].key) break
                if (j >= b.size || i < a.size && d[i + 1][j] >= d[i][j + 1]) i++ else j++
            }
            if (i > x && j > y) {
                // Autant de mots de chaque côté : chacun est jugé séparément.
                if (i - x == j - y) for (n in 0 until i - x) out += x + n..x + n to y + n..y + n else out += x until i to (y until j)
            } else if (gaps && (i > x || j > y)) out += (x until i) to (y until j)
            while (i < a.size && j < b.size && a[i].key == b[j].key) { i++; j++ }
        }
        return out
    }

    /** Remplace les lettres [from] à [to] de [p] et garde la trace de ce qui était lu. null si le passage change de voix au milieu. */
    fun put(p: Para, from: Int, to: Int, word: String): Para? {
        val raw = p.text.substring(from, to + 1)
        var fresh = word.replace('’', '\'')
        if (raw[0].isUpperCase()) fresh = fresh.replaceFirstChar { it.uppercase() }
        var start = 0
        val seg = p.segs.indexOfFirst { s -> (from in start until start + s.text.length).also { if (!it) start += s.text.length } }
        if (seg < 0 || to >= start + p.segs[seg].text.length) return null
        val doubts = p.doubts.toMutableList()
        val known = doubts.indexOfFirst { it.word == raw }
        val d = Doubt(if (known >= 0) doubts[known].raw else raw, fresh, listOf(fresh, raw), solved = true, ai = true)
        if (known >= 0) doubts[known] = d else doubts += d
        return p.copy(segs = p.segs.mapIndexed { i, s -> if (i == seg) s.copy(text = s.text.replaceRange(from - start, to - start + 1, fresh)) else s }, doubts = doubts)
    }
}
