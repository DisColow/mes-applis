package com.discolow.conteur.text

import com.discolow.conteur.data.Doubt
import com.discolow.conteur.data.Para
import com.discolow.conteur.data.Seg

/**
 * Corrige les mots mal lus. Les confusions classiques de l'OCR (« rn » pour « m », « l » pour « i »…) sont réglées
 * avec le dictionnaire quand il n'y a qu'une solution évidente ; les autres mots restent « à deviner » par l'IA locale.
 */
class Corrector(private val lex: Lexicon) {

    private class Cand(val word: String, val cost: Float)

    /** Transforme les mots d'une page en paragraphes, avec la liste des mots douteux. */
    fun paragraphs(tokens: List<Token>): List<Para> {
        val groups = mutableListOf<MutableList<Token>>()
        for (t in tokens) if (t.start || groups.isEmpty()) groups += mutableListOf(t) else groups.last() += t
        return groups.mapIndexed { i, g ->
            val doubts = mutableListOf<Doubt>()
            val words = g.mapIndexed { k, t -> fix(t, k == 0 || g[k - 1].text.last() in ".!?…—«:", doubts, k > 0 && g[k - 1].text.first().isUpperCase()) }
            Para(listOf(Seg(typography(words.joinToString(" "), lex.lang))), g.any { it.title },
                cont = i == 0 && !g.first().start && !g.any { it.title }, doubts = doubts)
        }.filter { it.text.isNotBlank() }
    }

    private fun fix(t: Token, sentenceStart: Boolean, doubts: MutableList<Doubt>, named: Boolean): String {
        if (t.exact) return t.text
        val range = Lexicon.coreRange(t.text) ?: return t.text
        val core = t.text.substring(range)
        if (lex.lang == "fr") {
            // Une majuscule qui n'en est pas une : « diX-huit », « et Sourire », « regardant SA montre ».
            val low = core.lowercase()
            if (core != low && !sentenceStart && !t.title && lex.known(low) && (lex.freq(low.substringAfter('\'')) >= 3 || low.length > 6)) {
                val inner = core.drop(1).any { it.isUpperCase() } && core.any { it.isLowerCase() }
                val twin = core[0] in "SCVOXZWU" && core.length > 1 && core.drop(1).none { it.isUpperCase() } && lex.seen(core) < 2 && !named
                if (inner && (core[0].isLowerCase() || core[0] in "SCVOXZWU") || twin || core.length in 2..3 && core.all { it.isUpperCase() } && lex.freq(low) >= 6 && !named) return t.text.replaceRange(range, low)
            }
            // « Iui » : un l pris pour un I.
            if (core[0] == 'I' && core.length > 2 && !lex.known(core) && lex.known("l" + core.drop(1)) && core.drop(1).none { it.isUpperCase() }) return t.text.replaceRange(range, "l" + core.drop(1))
            // « l'centrée » : une lettre de trop après l'apostrophe.
            Regex("^([lLdDqQnNsSjJmM]u?')[^aeiouyhàâéèêîôœ](?=[aeiouyàâéèêîôœ])(.+)$", RegexOption.IGNORE_CASE).find(core)?.let { m -> if (!lex.has(core) && lex.freq(m.groupValues[2]) >= 4) return t.text.replaceRange(range, m.groupValues[1] + m.groupValues[2]) }
            GLUED.find(core)?.let { m -> if (lex.known(m.groupValues[1])) return t.text.replaceRange(range, "Il n'" + m.groupValues[1]) }
        }
        if (!t.doubtful && lex.known(core)) return t.text
        // Une majuscule isolée (« 500 F ») : rien à deviner.
        if (core.length == 1 && core[0].isUpperCase()) return t.text
        if (lex.known(core)) { doubts += Doubt(core, core, listOf(core) + candidates(core).map { it.word }.take(3)); return t.text }
        // « l'entrée » lu « Tentrée » ou « Ientrée ».
        if (lex.lang == "fr" && !sentenceStart && core.length > 4 && core[0] in "TIL" && core[1] in "aeiouyhàâéèêîôœ" && lex.seen(core) <= 1 && lex.freq(core.drop(1)) >= 4)
            return t.text.replaceRange(range, "l'" + core.drop(1))
        if (lex.lang == "fr" && core.length > 3 && core[0] in "CJ" && lex.seen(core) <= 1 && lex.freq(core.drop(1)) >= 6) return t.text.replaceRange(range, core.take(1) + "'" + core.drop(1))
        if (core.first().isUpperCase()) (lex.nameLike(core) ?: confuse(Lexicon.norm(core)).filter { lex.seen(it) >= 3 * maxOf(1, lex.seen(core)) }.maxByOrNull { lex.seen(it) })?.let { n ->
            doubts += Doubt(core, recase(core, n), listOf(recase(core, n), core))
            return t.text.replaceRange(range, recase(core, n))
        }
        // Un nom propre : majuscule au milieu d'une phrase, ou déjà croisé ailleurs dans le livre.
        val capital = core.first().isUpperCase() && core.drop(1).none { it.isUpperCase() || it.isDigit() }
        if (capital && core.length > 2 && (!sentenceStart || lex.seen(core) >= 2)) return t.text
        if (lex.seen(core) >= 4) return t.text

        val cs = candidates(core)
        val best = cs.firstOrNull()
        val clear = best != null && best.cost < 0.75f && (cs.size == 1 || cs[1].cost - best.cost > 0.22f)
        val word = if (best != null && (clear || best.cost < 1f)) recase(core, best.word) else core
        if (!clear) doubts += Doubt(core, word, cs.take(4).map { recase(core, it.word) })
        return t.text.replaceRange(range, word)
    }

    /** Les mots du dictionnaire les plus proches de ce qui a été lu, du plus au moins probable. */
    private fun candidates(core: String): List<Cand> {
        val w = Lexicon.norm(core)
        val apo = w.indexOf('\'')
        if (apo in 1..5) return candidates(core.substring(apo + 1)).map { Cand(core.substring(0, apo + 1).lowercase() + it.word, it.cost) }
        if (w.length > 30) return emptyList()
        val found = HashMap<String, Float>()
        val bare = Cast.plain(w)
        fun offer(s: String, given: Float) {
            if (s == w || s.length < 2 && s !in "aàyô") return
            // Un accent perdu est l'erreur la plus courante sur un texte trop petit.
            val cost = if (Cast.plain(s) == bare) minOf(given, if (given > 0.5f) 0.4f else 0.25f) else given
            if (lex.has(s)) {
                val c = cost - 0.05f * lex.freq(s) - if (lex.seen(s) > 0) 0.1f else 0f
                if (c < (found[s] ?: Float.MAX_VALUE)) found[s] = c
            }
        }
        val once = confuse(w)
        for (s in once) offer(s, 0.45f)
        if (w.length <= 16) for (s in once.take(60)) for (s2 in confuse(s)) offer(s2, 0.85f)
        for (i in 0..w.length) {
            if (i < w.length) offer(w.removeRange(i, i + 1), 1f)
            for (c in LETTERS) {
                offer(w.substring(0, i) + c + w.substring(i), 1f)
                if (i < w.length) offer(w.substring(0, i) + c + w.substring(i + 1), 1.05f)
            }
        }
        val out = found.map { Cand(it.key, it.value) }.toMutableList()
        // Apostrophe perdue : « cest », « lentrée », et « l' » lu comme un T ou un I : « Tentrée ».
        if (lex.lang == "fr") for (i in 1..minOf(3, w.length - 2)) {
            val a = w.substring(0, i); val b = w.substring(i)
            if (b[0] !in "aeiouyhàâéèêîôœ" || lex.freq(b) < 2) continue
            if (a in ELIDED) out += Cand("$a'$b", 0.55f - 0.05f * lex.freq(b))
            else if (a in "ti1|f") out += Cand("l'$b", 0.65f - 0.05f * lex.freq(b))
        }
        // Deux mots collés.
        for (i in 1 until w.length) {
            val a = w.substring(0, i); val b = w.substring(i)
            if (ok(a) && ok(b)) out += Cand("$a $b", 0.95f - 0.05f * minOf(lex.freq(a), lex.freq(b)))
        }
        return out.sortedBy { it.cost }.take(6)
    }

    private fun ok(s: String) = if (s.length == 1) s in "aày" else lex.freq(s) >= 4

    private fun confuse(w: String): Set<String> {
        val out = LinkedHashSet<String>()
        for ((a, b) in PAIRS) {
            var i = w.indexOf(a)
            while (i >= 0) { out += w.substring(0, i) + b + w.substring(i + a.length); i = w.indexOf(a, i + 1) }
        }
        return out
    }

    companion object {
        private val GLUED = Regex("^[IlL1]ln'(.+)$")
        private val ELIDED = setOf("l", "d", "j", "n", "s", "m", "t", "c", "qu")
        private const val LETTERS = "abcdefghijklmnopqrstuvwxyzàâçèéêëîïôùûü"
        private val PAIRS: List<Pair<String, String>> = buildList {
            for ((a, b) in listOf("rn" to "m", "ri" to "n", "nn" to "m", "ni" to "m", "in" to "m", "ii" to "u", "ii" to "n", "il" to "u", "ll" to "u", "li" to "h", "cl" to "d", "vv" to "w",
                "l" to "i", "l" to "t", "i" to "t", "f" to "t", "u" to "n", "c" to "e", "c" to "o", "e" to "o", "a" to "o", "h" to "b", "q" to "g", "y" to "v", "r" to "t",
                "é" to "e", "è" to "e", "ê" to "e", "é" to "è", "é" to "ê", "à" to "a", "â" to "a", "à" to "â", "î" to "i", "ï" to "i", "î" to "ï", "ë" to "ê", "ë" to "é", "ë" to "è", "ä" to "à", "ä" to "â", "á" to "à", "c" to "é", "ô" to "o", "û" to "u", "ù" to "u", "ç" to "c",
                "0" to "o", "1" to "l", "1" to "i", "5" to "s", "8" to "b", "6" to "é", "9" to "g", "!" to "l", "!" to "i", "|" to "l", "|" to "i", "ß" to "b", "$" to "s")) {
                add(a to b); add(b to a)
            }
        }

        fun recase(model: String, w: String) = when {
            model.length > 1 && model.all { !it.isLetter() || it.isUpperCase() } -> w.uppercase()
            model.firstOrNull { it.isLetter() }?.isUpperCase() == true -> w.replaceFirstChar { it.uppercase() }
            else -> w
        }

        /** Espaces et signes comme dans un livre imprimé. */
        fun typography(s: String, lang: String): String {
            var t = s.replace(Regex("\\s+"), " ").replace(Regex("^[-–_]\\s?(?=\\p{Lu})"), "— ").replace(Regex("^(?:—\\s*)+"), "— ")
                .replace("…", "...").replace(Regex("\\.{2,}"), "…").replace(Regex("\\s+([,.…)\\]])"), "$1").replace(Regex("([(\\[])\\s+"), "$1")
                .replace(Regex("(?<=\\p{L})\\s?'\\s?(?=\\p{L})"), "'")
            t = if (lang == "fr") t.replace(Regex("\\s*([!?;:»]+)(?=\\s|$|[,.…)])")) { m -> m.value.trim().map { " $it" }.joinToString("").replace("! ?", "!?").replace("? !", "?!").replace("! !", "!!").replace("? ?", "??") }
                .replace(Regex("«\\s*"), "« ")
            else t.replace(Regex("\\s+([!?;:»])"), "$1").replace(Regex("«\\s+"), "«")
            // Beaucoup de lectures oublient l'accent des majuscules : « A vous de jouer ».
            if (lang == "fr") t = t.replace(Regex("(?<=^|[«—.!?…]\\s)A(?=\\s\\p{Ll})"), "À")
            if (lang == "fr") t = t.replace(Regex("(?<![\\p{L}\\d])[1I|]\\s?'\\s?(?=[aeiouyhàâéèêîôœ])"), "l'")
                // « Il » lu « 11 », « Je » lu « le » après un tiret.
                .replace(Regex("(?<=^|—\\s|[.!?…]\\s)[-—]?\\s?(?:11|ll|1l|l1)(?=\\s(?:ne|n'|y|a|est|se|s'|le|la|lui|faut|fut|\\p{Ll}+(?:ait|it|ut|a))(?!\\p{L}))")) { m -> (if (m.value[0] in "-—") "— " else "") + "Il" }
                .replace(Regex("(?<=(?:^|[.!?…]\\s)—\\s)le(?=\\s\\p{Ll})"), "Je")
                .replace(Regex("'\\s?'(?=\\p{L})"), "'")
                // « à » a perdu son accent, ou a été lu « & ».
                .replace(Regex("(?<=\\p{Ll},? )&(?= \\p{L})"), "à")
                .replace(Regex("(?<!(?:^|[ '])(?:y|il|elle|on|qui|ça|n'|l') )(?<![\\p{L}'-])a(?= (?:droite|gauche|côté|nouveau|travers|peine|propos|destination|cet|cette|quel|quelle|moitié|partir|cause|\\p{Ll}{2,}(?:[^aeiou ]er|ir|ire|dre|ttre))(?!\\p{L}))"), "à")
                .replace(Regex("(?<=\\p{L})([,;:])(?=\\p{L})"), "$1 ").replace(Regex("(?<=\\d),(?=\\p{L})"), ", ")
                // « À » lu « 1 » ou « A » au début d'une réplique : « — 1 quel nom ».
                .replace(Regex("(?<=^—\\s)[1I](?=\\s(?:quel|quelle|quels|quelles|la|ce|cet|cette|propos|mon|ton|son|demain|vous|toi|moi|partir|bientôt|plus|tout)(?!\\p{L}))"), "À")
                // Un petit mot lu deux fois, à la jointure de deux morceaux de ligne.
                .replace(Regex("(?<!\\p{L})(le|la|les|de|du|des|un|une|et|au|dans|sur|que|qui|en|son|sa|ses)\\s\\1(?!\\p{L})"), "$1")
            return t.trim()
        }

        /** Remplace [old] par [new] (mot entier) dans un paragraphe, sans toucher au découpage des voix. */
        fun replace(p: Para, old: String, new: String): Para {
            if (old == new) return p
            val re = Regex("(?<![\\p{L}\\d])" + Regex.escape(old) + "(?![\\p{L}\\d])")
            var done = false
            return p.copy(segs = p.segs.map { s ->
                if (done || !re.containsMatchIn(s.text)) s else { done = true; s.copy(text = re.replaceFirst(s.text, Regex.escapeReplacement(new))) }
            })
        }

        /** Un mot proposé par l'IA est-il crédible, vu ce qui a été lu ? */
        fun plausible(raw: String, answer: String, choices: List<String>, lex: Lexicon): Boolean {
            if (answer.isBlank() || answer.count { it == ' ' } > 1) return false
            if (choices.any { it.equals(answer, true) }) return true
            if (!answer.split(' ').all { lex.known(it) }) return false
            val a = Lexicon.norm(raw); val b = Lexicon.norm(answer)
            return Lexicon.distance(a, b) <= maxOf(1, maxOf(a.length, b.length) * 2 / 5)
        }
    }
}
