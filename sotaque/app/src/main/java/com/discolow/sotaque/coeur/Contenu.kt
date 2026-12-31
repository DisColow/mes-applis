package com.discolow.sotaque.coeur

/** Une phrase à apprendre. [autres] : réponses acceptées en plus de [pt]. */
data class Phrase(val id: String, val lecon: Int, val pt: String, val fr: String, val astuce: String, val autres: List<String>)
data class Replique(val qui: String, val pt: String, val fr: String)
data class Question(val texte: String, val bonne: String, val fausses: List<String>)
data class Dialogue(val titre: String, val repliques: List<Replique>, val questions: List<Question>)
data class Lecon(val numero: Int, val titre: String, val but: String, val phrases: List<Phrase>, val dialogue: Dialogue)

data class Mot(val pt: String, val fr: String)
data class Paire(val a: Mot, val b: Mot)
data class Son(val id: String, val titre: String, val explication: String, val paires: List<Paire>)
data class Repere(val titre: String, val explication: String, val exemples: List<Mot>)
data class Variante(val portugal: String, val bresil: String, val fr: String)

/** Tout ce que l'appli enseigne, lu dans les fichiers texte de assets/. */
class Contenu(val lecons: List<Lecon>, val sons: List<Son>, val reperes: List<Repere>, val variantes: List<Variante>) {
    val phrases: List<Phrase> = lecons.flatMap { it.phrases }
    private val parId = phrases.associateBy { it.id }
    fun phrase(id: String): Phrase? = parId[id]

    companion object {
        fun lire(ouvrir: (String) -> String) = Contenu(
            lecons(ouvrir("lecons.txt")), sons(ouvrir("sons.txt")), reperes(ouvrir("repere.txt")),
            lignes(ouvrir("bresil.txt")).map { l -> champs(l).let { Variante(it[0], it[1], it[2]) } },
        )

        private fun lignes(texte: String) = texte.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith(";") }
        private fun champs(l: String) = l.split("|").map { it.trim() }

        /** Découpe un fichier en blocs : la ligne « # … », puis ce qui la suit. */
        private fun blocs(texte: String): List<Pair<List<String>, List<String>>> {
            val r = mutableListOf<Pair<List<String>, MutableList<String>>>()
            for (l in lignes(texte)) if (l.startsWith("#")) r += champs(l.drop(1)) to mutableListOf() else r.last().second += l
            return r
        }

        private fun lecons(texte: String) = blocs(texte).mapIndexed { n, (tete, corps) ->
            val phrases = mutableListOf<Phrase>()
            val repliques = mutableListOf<Replique>()
            val questions = mutableListOf<Question>()
            var titre = ""
            for (l in corps) when (l.first()) {
                '>' -> titre = l.drop(1).trim()
                '-' -> champs(l.drop(1)).let { c -> repliques += Replique(c[0].substringBefore(":"), c[0].substringAfter(":").trim(), c[1]) }
                '?' -> champs(l.drop(1)).let { c -> questions += Question(c[0], c[1], c.drop(2)) }
                else -> champs(l).let { c ->
                    val autres = c.getOrElse(3) { "" }.split(";").map { it.trim() }.filter { it.isNotEmpty() }
                    // L'identifiant vient du texte : on peut réordonner les phrases sans perdre les progrès.
                    phrases += Phrase(Reponse.normaliser(c[0]).replace(' ', '-'), n, c[0], c[1], c.getOrElse(2) { "" }, autres)
                }
            }
            Lecon(n, tete[0], tete[1], phrases, Dialogue(titre, repliques, questions))
        }

        private fun mot(s: String) = Mot(s.substringBefore("=").trim(), s.substringAfter("=").trim())
        private fun sons(texte: String) = blocs(texte).map { (t, corps) ->
            Son(t[0], t[1], t[2], corps.map { l -> l.split("/").let { Paire(mot(it[0]), mot(it[1])) } })
        }
        private fun reperes(texte: String) = blocs(texte).map { (t, corps) ->
            Repere(t[0], t[1], corps.map { l -> champs(l).let { Mot(it[0], it[1]) } })
        }
    }
}
