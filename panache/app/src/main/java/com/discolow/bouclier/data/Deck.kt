package com.discolow.bouclier.data

import kotlin.random.Random

/**
 * Tirage des cartes « en rotation » : on mélange le paquet d'une situation et on le distribue carte par carte.
 * Une carte ne revient qu'une fois toutes les autres sorties, et jamais deux fois de suite (même au remélange).
 * L'état du paquet est une simple chaîne (identifiants séparés par des virgules), rangée dans les préférences.
 */
object Deck {

    /** Tire la carte suivante. Renvoie la carte et le nouvel état du paquet. */
    fun draw(ids: List<String>, state: String, last: String?, random: Random = Random.Default): Pair<String, String> {
        require(ids.isNotEmpty())
        var pile = state.split(',').filter { it.isNotEmpty() && it in ids }
        if (pile.isEmpty()) pile = shuffled(ids, last, random)
        return pile.first() to pile.drop(1).joinToString(",")
    }

    /** Mélange en évitant de recommencer par [last]. */
    fun shuffled(ids: List<String>, last: String?, random: Random = Random.Default): List<String> {
        val s = ids.shuffled(random).toMutableList()
        if (s.size > 1 && s.first() == last) { s.removeAt(0); s.add(1 + random.nextInt(s.size), last) }
        return s
    }
}
