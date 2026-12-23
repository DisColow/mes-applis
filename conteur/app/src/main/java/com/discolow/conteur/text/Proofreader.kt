package com.discolow.conteur.text

import com.discolow.conteur.data.Doubt
import com.discolow.conteur.data.Para

/**
 * Relecture par l'IA locale. Un mot mal lu peut être un vrai mot (« la barrière est femme » pour « fermée ») : le dictionnaire
 * ne voit rien, seul le sens de la phrase le trahit. L'IA recopie donc le passage en le corrigeant, et on ne garde de sa
 * copie que les mots changés qui ressemblent à ce qui a été lu : elle ne doit pas réécrire l'auteur.
 */
class Proofreader(private val lex: Lexicon) {

    /** Relit [paras]. [skip] : paragraphes sûrs (texte d'un PDF, passage corrigé à la main). */
    suspend fun read(paras: List<Para>, ai: Ask, skip: (Int) -> Boolean = { false }, progress: (Float) -> Unit = {}): List<Para> {
        val out = paras.toMutableList()
        val names = names(paras)
        val todo = paras.indices.filter { !skip(it) && !paras[it].title && paras[it].text.count { c -> c.isLetter() } > 12 }
        var k = 0
        while (k < todo.size) {
            progress(k / todo.size.toFloat())
            val pack = mutableListOf<Int>(); var size = 0
            while (k < todo.size && (pack.isEmpty() || size + paras[todo[k]].text.length < SIZE)) { pack += todo[k]; size += paras[todo[k++]].text.length }
            val text = pack.withIndex().joinToString("\n") { (n, i) -> "${n + 1}. ${out[i].text}" }
            // La fin du passage précédent, pour que le premier paragraphe ait lui aussi un contexte.
            val before = paras.getOrNull(pack[0] - 1)?.text?.takeLast(250)?.substringAfter(' ')
            val answer = ai.ask(SYSTEM, RULES + (if (before != null) "\n\nJUSTE AVANT (ne pas recopier) :\n…$before" else "") + "\n\nPASSAGE :\n$text", size / 2 + 80) ?: continue
            for (part in Regex("(?m)^\\s*(\\d+)[.)]\\s+(.+)$").findAll(answer)) {
                val i = pack.getOrNull(part.groupValues[1].toInt() - 1) ?: continue
                if (out[i] === paras[i]) out[i] = accept(paras[i], part.groupValues[2], names)
            }
        }
        progress(1f)
        return out
    }

    private class W(val text: String, val at: IntRange, val key: String, val first: Boolean)

    private fun split(s: String): List<W> {
        val out = mutableListOf<W>()
        for (m in Regex("[\\p{L}\\d]+(?:['’-][\\p{L}\\d]+)*['’]?").findAll(s)) {
            val before = s.substring(0, m.range.first).trimEnd()
            out += W(m.value, m.range, Lexicon.norm(m.value), before.isEmpty() || before.last() in ".!?…—«:»")
        }
        return out
    }

    /** Les noms propres du passage, vus au moins deux fois au milieu d'une phrase. */
    private fun names(paras: List<Para>): Set<String> = paras.flatMap { split(it.text) }.filter { !it.first && it.text[0].isUpperCase() }
        .groupingBy { it.key }.eachCount().filter { it.value > 1 || lex.seen(it.key) > 1 }.keys

    /** Reporte dans [p] les corrections crédibles de [answer]. */
    internal fun accept(p: Para, answer: String, names: Set<String>): Para {
        val text = p.text
        val a = split(text); val b = split(answer)
        if (a.isEmpty() || b.size !in a.size * 3 / 4 - 2..a.size * 5 / 4 + 2) return p
        val edits = hunks(a, b).filter { (x, y) -> credible(a.slice(x), b.slice(y), names) }
        // Trop de changements : l'IA réécrit au lieu de corriger.
        if (edits.sumOf { it.first.count() } > maxOf(2, a.size / 4)) return p
        var out = p; val doubts = p.doubts.toMutableList()
        for ((x, y) in edits.sortedByDescending { it.first.first }) {
            val from = a[x.first].at.first; val to = a[x.last].at.last
            val raw = text.substring(from, to + 1)
            var fresh = answer.substring(b[y.first].at.first, b[y.last].at.last + 1).replace('’', '\'')
            if (raw[0].isUpperCase()) fresh = fresh.replaceFirstChar { it.uppercase() }
            var start = 0
            val seg = out.segs.indexOfFirst { s -> (from in start until start + s.text.length).also { if (!it) start += s.text.length } }
            if (seg < 0 || to >= start + out.segs[seg].text.length) continue
            out = out.copy(segs = out.segs.mapIndexed { i, s -> if (i == seg) s.copy(text = s.text.replaceRange(from - start, to - start + 1, fresh)) else s })
            val known = doubts.indexOfFirst { it.word == raw }
            val d = Doubt(if (known >= 0) doubts[known].raw else raw, fresh, listOf(fresh, raw), solved = true, ai = true)
            if (known >= 0) doubts[known] = d else doubts += d
        }
        return out.copy(doubts = doubts)
    }

    /** Ce qui diffère entre les deux textes, mot à mot. */
    private fun hunks(a: List<W>, b: List<W>): List<Pair<IntRange, IntRange>> {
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
            }
            while (i < a.size && j < b.size && a[i].key == b[j].key) { i++; j++ }
        }
        return out
    }

    private fun credible(a: List<W>, b: List<W>, names: Set<String>): Boolean {
        if (a.size > 3 || b.size > 3) return false
        val old = a.joinToString("") { it.key }.replace("'", ""); val new = b.joinToString("") { it.key }.replace("'", "")
        if (old == new && a.size == b.size || old.any { it.isDigit() } && a.all { lex.known(it.text) } || new.any { it.isDigit() }) return false
        if (b.any { !lex.known(it.text) && it.key !in names }) return false
        // Les noms propres du livre ne bougent pas, et l'IA n'en invente pas.
        if (a.any { it.key in names || !it.first && it.text[0].isUpperCase() && !b.any { x -> x.key in names } }) return false
        if (b.any { !it.first && it.text[0].isUpperCase() && it.key !in names }) return false
        val real = a.all { lex.known(it.text) }
        if (Cast.plain(old) == Cast.plain(new)) return true
        val long = maxOf(old.length, new.length)
        if (old.length <= 2 && new.length <= 3) return a.size == 1 && b.size == 1
        // Même mot, autre terminaison (« compta » → « comptait ») : c'est souvent le choix de l'auteur, pas une erreur de lecture.
        // Seule une lettre oubliée passe : « suivi » → « suivit ».
        val stem = old.commonPrefixWith(new).length
        if (real && stem >= maxOf(3, minOf(old.length, new.length) - 2) && ENDING.matches(old.drop(stem)) && ENDING.matches(new.drop(stem))) return new.length == old.length + 1 && Lexicon.distance(old, new) == 1
        return Lexicon.distance(Cast.plain(old), Cast.plain(new)) <= long * (if (real) 0.45f else 0.55f)
    }

    companion object {
        private const val SIZE = 900
        private val ENDING = Regex("[aeiousntrzxéèêâîû]*")
        const val SYSTEM = "Tu es correcteur. Tu relis un roman numérisé par un scanner qui lit parfois un mot de travers. Tu réponds uniquement dans le format demandé."
        private const val RULES = "Recopie ce passage en corrigeant seulement les mots mal lus par le scanner : ceux qui n'ont pas de sens dans la phrase. Le vrai mot ressemble au mot lu par ses lettres. Ne change rien d'autre : ni le style, ni la ponctuation, ni les noms propres. Garde la langue du passage et les numéros de paragraphe.\n" +
            "Le scanner confond des lettres et peut donner un vrai mot qui n'a rien à faire là. Demande-toi pour chaque phrase si elle veut dire quelque chose.\nExemples :\n" +
            "« Il poussa la perte et sortit dans la nuit. » → « Il poussa la porte et sortit dans la nuit. »\n" +
            "« La boutique était formée depuis dût jours. » → « La boutique était fermée depuis dix jours. »\n" +
            "« Anne pût son sac et suivi les deux tommes. » → « Anne prit son sac et suivit les deux hommes. »"
    }
}
