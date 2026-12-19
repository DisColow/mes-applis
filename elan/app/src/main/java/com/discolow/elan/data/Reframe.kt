package com.discolow.elan.data

/** Transforme un « il faut » en phrase choisie. */
object Reframe {

    private val prefixes = listOf(
        "il faut absolument que je ", "il faut que je ", "il faudrait que je ", "il faut ", "il faudrait ",
        "je dois absolument ", "je dois ", "je devrais ", "faut que je ", "faut ",
    )

    /** Retire « il faut que je », « je dois »… du début de la phrase, s'il y en a. */
    fun action(raw: String): String {
        var t = raw.trim().trimEnd('.', '!', ' ')
        val lower = t.lowercase()
        for (p in prefixes) if (lower.startsWith(p)) { t = t.substring(p.length).trim(); break }
        return t.replaceFirstChar { it.lowercase() }
    }

    /** « de » ou « d' » selon la première lettre. */
    fun de(x: String): String {
        val first = x.firstOrNull()?.lowercaseChar() ?: return "de "
        return if (first in "aeiouyhéèêàâîôûœ") "d'" else "de "
    }

    enum class Want { YES, A_BIT, NO }

    /** Reformulation proposée selon ce qu'on veut vraiment. */
    fun suggest(raw: String, want: Want): String {
        val a = action(raw)
        if (a.isBlank()) return ""
        return when (want) {
            Want.YES -> "Je choisis ${de(a)}$a, parce que…"
            Want.A_BIT -> "Je peux $a quand ça a du sens pour moi, pas toujours."
            Want.NO -> "Je n'ai pas besoin ${de(a)}$a."
        }
    }
}
