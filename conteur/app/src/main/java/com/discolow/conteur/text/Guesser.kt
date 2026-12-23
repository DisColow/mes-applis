package com.discolow.conteur.text

import com.discolow.conteur.data.Para

/** Garde la trace de ce qui est envoyé à l'IA : l'étape, les paragraphes concernés, la demande et la réponse. */
fun interface Log {
    fun log(step: String, paras: List<Int>, prompt: String, answer: String?)
    companion object { val NONE = Log { _, _, _, _ -> } }
}

/** Demande à l'IA locale les mots que le dictionnaire n'a pas suffi à retrouver. */
class Guesser(private val lex: Lexicon, private val log: Log = Log.NONE) {

    suspend fun solve(paras: List<Para>, ai: Ask, progress: (Float) -> Unit = {}): List<Para> {
        val out = paras.toMutableList()
        // Par petits paquets : quelques paragraphes, 12 mots au plus.
        val todo = paras.indices.filter { i -> paras[i].doubts.any { !it.solved } }
        var k = 0
        while (k < todo.size) {
            progress(k / todo.size.toFloat())
            val pack = mutableListOf<Int>(); var words = 0; var size = 0
            while (k < todo.size && (pack.isEmpty() || words < 12 && size < 1800)) {
                val i = todo[k++]; pack += i; words += out[i].doubts.count { !it.solved }; size += out[i].text.length
            }
            var n = 0
            val asked = mutableListOf<Pair<Int, Int>>()
            val text = pack.joinToString("\n\n") { i ->
                var t = out[i].text
                out[i].doubts.forEachIndexed { d, doubt ->
                    if (!doubt.solved) {
                        n++; asked += i to d
                        val options = (doubt.choices + doubt.word).distinct().filter { it.isNotBlank() }
                        t = t.replaceFirst(Regex("(?<![\\p{L}\\d:])" + Regex.escape(doubt.word) + "(?![\\p{L}\\d])"), Regex.escapeReplacement("[$n:${options.joinToString("/")}]"))
                    }
                }
                val near = if (size < 900 && i > 0) paras[i - 1].text.takeLast(200) + "\n" else ""
                near + t
            }
            val prompt = "$RULES\n\nTEXTE :\n$text\n\n$FORMAT"
            val answer = ai.ask(SYSTEM, prompt, 14 * n + 60)
            log.log("Mots douteux", pack, prompt, answer)
            answer ?: continue
            for (line in answer.lines()) {
                val m = Regex("^[\\s\\[*-]*(\\d+)[\\s\\].*]*[=:]\\s*(.+)$").find(line.trim()) ?: continue
                val (i, d) = asked.getOrNull(m.groupValues[1].toInt() - 1) ?: continue
                val doubt = out[i].doubts[d]
                if (doubt.solved) continue
                val word = m.groupValues[2].trim().trim('.', '"', '«', '»', '*', '[', ']', ' ')
                if (!Corrector.plausible(doubt.raw, word, doubt.choices + doubt.raw, lex)) continue
                val cased = Corrector.recase(doubt.raw, word)
                out[i] = Corrector.replace(out[i], doubt.word, cased).let { p ->
                    p.copy(doubts = p.doubts.toMutableList().also { it[d] = doubt.copy(word = cased, solved = true, ai = true) })
                }
            }
        }
        progress(1f)
        return out
    }

    companion object {
        const val SYSTEM = "Tu corriges un texte de roman lu par un scanner. Tu réponds uniquement dans le format demandé."
        private const val RULES = "Certains mots ont été mal lus. Ils sont marqués [1:choix/choix], [2:choix/choix]… avec les mots possibles. Choisis pour chacun le mot qui convient d'après le sens de la phrase. Si aucun ne convient, écris le bon mot, à condition qu'il ressemble à ce qui a été lu."
        private const val FORMAT = "Réponds avec une ligne par numéro et un seul mot par ligne, sans rien d'autre :\n1 = mot"
    }
}
