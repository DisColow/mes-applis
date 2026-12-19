package com.discolow.jeveux.domain

/**
 * Réécrit un « il faut » en « je veux » / « je choisis ». Simple et prévisible : on repère la tournure
 * d'obligation, on garde la suite telle quelle, et l'utilisateur corrige s'il le souhaite.
 */
object Reframe {
    private val infinitive = listOf(
        "il faut absolument", "il faudrait vraiment", "il faudrait", "il faut",
        "je dois absolument", "je devrais", "je dois", "j'ai l'obligation de", "je suis obligé de", "je suis obligée de",
        "on doit", "on devrait", "il ne faut pas", "je ne dois pas", "je ne devrais pas",
    )
    private val subjunctive = listOf("il faut que je", "il faudrait que je", "il faut que j'", "il faudrait que j'")

    data class Parsed(val negative: Boolean, val rest: String, val subj: Boolean)

    private fun clean(s: String) = s.trim().trimEnd('.', '!', ' ').replace('’', '\'')

    fun parse(text: String): Parsed {
        val t = clean(text)
        val low = t.lowercase()
        for (p in subjunctive) if (low.startsWith(p)) {
            val rest = t.substring(p.length).trim()
            return Parsed(false, if (p.endsWith("'")) "j'$rest" else "je $rest", subj = true)
        }
        for (p in infinitive.sortedByDescending { it.length }) if (low.startsWith(p)) {
            var rest = t.substring(p.length).trim()
            if (rest.startsWith("de ") || rest.startsWith("d'")) rest = rest.removePrefix("de ").removePrefix("d'")
            return Parsed(negative = "ne " in p || "pas" in p, rest = firstPerson(rest), subj = false)
        }
        return Parsed(false, firstPerson(t.replaceFirstChar { it.lowercase() }), subj = false)
    }

    /** « se reposer » → « me reposer », « s'arrêter » → « m'arrêter » (c'est moi qui parle). */
    private fun firstPerson(rest: String) = when {
        rest.startsWith("se ") -> "me " + rest.removePrefix("se ")
        rest.startsWith("s'") -> "m'" + rest.removePrefix("s'")
        else -> rest
    }

    private fun de(rest: String) = if ((rest.firstOrNull()?.lowercaseChar() ?: 'x') in "aeiouyéèêàâîôûh") "d'$rest" else "de $rest"

    /** Propositions de réécriture, à partir de la phrase et de « ce que je veux, moi ». */
    fun suggestions(text: String, want: String = ""): List<String> {
        val p = parse(text)
        val out = mutableListOf<String>()
        val w = clean(want)
        if (w.isNotEmpty()) {
            val lw = w.lowercase()
            out += when {
                lw.startsWith("je veux") || lw.startsWith("je choisis") -> w.replaceFirstChar { it.uppercase() } + "."
                lw.startsWith("j'") || lw.startsWith("je ") -> w.replaceFirstChar { it.uppercase() } + "."
                else -> "Je veux ${w.replaceFirstChar { it.lowercase() }}."
            }
        }
        if (p.rest.isNotEmpty()) {
            when {
                p.subj -> {
                    out += "Si ${p.rest}, c'est parce que je le choisis."
                    out += "Je choisis si ${p.rest}, et quand."
                }
                p.negative -> {
                    out += "J'ai le droit ${de(p.rest)}, et je choisis si je le fais."
                    out += "Je choisis ${de(p.rest)} ou pas."
                }
                else -> {
                    out += "Je choisis ${de(p.rest)}."
                    out += "Je veux ${p.rest}, ou pas : c'est moi qui vois."
                    out += "Rien ne m'oblige à ${p.rest}. Si je le fais, c'est mon choix."
                }
            }
        }
        return out.distinct()
    }
}
