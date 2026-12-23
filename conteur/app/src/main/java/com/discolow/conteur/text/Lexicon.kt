package com.discolow.conteur.text

import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.abs

/** Le dictionnaire d'une langue : les mots connus, et leur fréquence de 0 (rare) à 9 (très courant). */
class Lexicon(private val freq: Map<String, Byte>, val lang: String) {

    /** Mots propres au livre (noms de personnages, de lieux…), appris au fil des pages. */
    private val learned = HashMap<String, Int>()

    fun learn(word: String) { val k = norm(word); if (k.length > 1) learned.merge(k, 1, Int::plus) }
    fun seen(word: String) = learned[norm(word)] ?: 0
    /** Le nom déjà croisé souvent dont [word] est une lecture abîmée : « Philcas » → « phileas ». */
    fun nameLike(word: String): String? {
        val k = norm(word)
        if (k.length < 4 || seen(k) > 2) return null
        val far = if (k.length >= 7) 2 else 1
        val near = learned.entries.filter { (n, c) -> n != k && c >= 3 * maxOf(1, seen(k)) && abs(n.length - k.length) <= far && n.length >= 4 }
            .map { it to distance(k, it.key, far) }.filter { it.second <= far }
        val d = near.minOfOrNull { it.second } ?: return null
        // Deux noms aussi proches l'un que l'autre : on ne choisit pas.
        return near.filter { it.second == d }.singleOrNull()?.first?.key
    }
    fun clearLearned() = learned.clear()

    fun has(word: String) = freq.containsKey(norm(word))
    fun freq(word: String): Int = freq[norm(word)]?.toInt() ?: -1

    /** Le mot existe-t-il, une fois retirés la ponctuation, l'élision (l', qu'…) et les traits d'union ? */
    fun known(raw: String): Boolean {
        val core = core(raw)
        if (core.isEmpty()) return true
        if (core.any { it.isDigit() }) return core.all { it.isDigit() } || NUMBER.matches(core)
        if (ROMAN.matches(core)) return true
        // « l », « i » ou « r » tout seuls sont presque toujours une erreur de lecture.
        if (core.length == 1) return core.lowercase() in if (lang == "fr") "àayôoj" else "aio"
        if (has(core)) return true
        val apo = core.indexOf('\'')
        if (apo > 0) {
            val head = core.substring(0, apo).lowercase()
            return if (lang == "fr") head in ELISIONS && known(core.substring(apo + 1))
            else core.substring(apo + 1).lowercase() in ENDINGS && has(core.substring(0, apo)) || core.lowercase() in CONTRACTIONS
        }
        val parts = core.split('-')
        return parts.size > 1 && parts.all { it.lowercase() == "t" || known(it) }
    }

    companion object {
        val EMPTY = Lexicon(emptyMap(), "fr")
        private val NUMBER = Regex("\\d+([.,:h]\\d*)?(er|e|re|ème|th|st|nd|rd|h|s|%|€)?", RegexOption.IGNORE_CASE)
        private val ROMAN = Regex("[IVXLC]+(e|er)?")
        private val ELISIONS = setOf("l", "d", "j", "n", "s", "m", "t", "c", "ç", "qu", "jusqu", "lorsqu", "puisqu", "quoiqu", "quelqu", "presqu", "aujourd", "entr", "p")
        private val ENDINGS = setOf("s", "t", "ll", "d", "re", "ve", "m")
        private val CONTRACTIONS = setOf("won't", "can't", "don't", "shan't", "ain't", "o'clock")

        fun load(input: InputStream, lang: String): Lexicon {
            val map = HashMap<String, Byte>(500_000)
            GZIPInputStream(input).bufferedReader().forEachLine { l ->
                val tab = l.indexOf('\t')
                if (tab < 0) map[l] = 0 else map[l.substring(0, tab)] = (l[tab + 1] - '0').toByte()
            }
            return Lexicon(map, lang)
        }

        fun norm(w: String) = w.lowercase().replace("œ", "oe").replace("æ", "ae").replace('’', '\'')

        /** Le mot sans la ponctuation qui l'entoure. */
        fun core(w: String) = w.replace('’', '\'').trim { !it.isLetterOrDigit() }
        /** Position du cœur du mot dans [w], ou null s'il n'y a que de la ponctuation. */
        fun coreRange(w: String): IntRange? {
            val a = w.indexOfFirst { it.isLetterOrDigit() }
            return if (a < 0) null else a..w.indexOfLast { it.isLetterOrDigit() }
        }

        fun distance(a: String, b: String, max: Int = Int.MAX_VALUE): Int {
            if (abs(a.length - b.length) > max) return max + 1
            var prev = IntArray(b.length + 1) { it }
            var cur = IntArray(b.length + 1)
            for (i in 1..a.length) {
                cur[0] = i
                for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                val x = prev; prev = cur; cur = x
            }
            return prev[b.length]
        }
    }
}
