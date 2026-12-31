package com.discolow.sotaque.coeur

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

enum class Note(val valeur: Int) { RATE(1), DUR(2), BIEN(3), FACILE(4) }

/**
 * Souvenir d'une carte. [solidite] : jours au bout desquels il reste 9 chances sur 10 de s'en rappeler.
 * [vu] et [du] sont des numéros de jour (LocalDate.toEpochDay).
 */
data class Souvenir(val solidite: Double, val difficulte: Double, val vu: Long, val du: Long, val fois: Int, val oublis: Int)

/**
 * Calendrier des révisions : FSRS-5, algorithme ouvert (open-spaced-repetition), avec ses réglages par défaut.
 * Il estime la solidité de chaque souvenir et repropose la carte quand la chance de s'en rappeler tombe à 90 %.
 */
object Memoire {
    private val w = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192,
        1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
    )
    private const val F = 19.0 / 81
    const val ECART_MAX = 365

    /** Un souvenir qui tient trois semaines sans révision est considéré comme installé. */
    const val INSTALLE = 21.0

    fun chance(s: Souvenir, jour: Long): Double = (1 + F * (jour - s.vu).coerceAtLeast(0) / s.solidite).pow(-0.5)

    private fun d0(n: Int) = w[4] - exp(w[5] * (n - 1)) + 1

    fun noter(avant: Souvenir?, note: Note, jour: Long): Souvenir {
        val n = note.valeur
        val s: Double
        val d: Double
        if (avant == null) {
            s = w[n - 1]
            d = d0(n)
        } else {
            val glisse = avant.difficulte - w[6] * (n - 3) * (10 - avant.difficulte) / 9
            d = w[7] * d0(4) + (1 - w[7]) * glisse
            val r = chance(avant, jour)
            val s0 = avant.solidite
            s = when {
                jour <= avant.vu -> s0 * exp(w[17] * (n - 3 + w[18])) // revue le jour même
                note == Note.RATE -> minOf(s0, w[11] * avant.difficulte.pow(-w[12]) * ((s0 + 1).pow(w[13]) - 1) * exp(w[14] * (1 - r)))
                else -> s0 * (1 + exp(w[8]) * (11 - avant.difficulte) * s0.pow(-w[9]) * (exp(w[10] * (1 - r)) - 1) *
                    (if (note == Note.DUR) w[15] else 1.0) * (if (note == Note.FACILE) w[16] else 1.0))
            }
        }
        val solide = s.coerceIn(0.1, 3650.0)
        val ecart = if (note == Note.RATE) 1 else solide.roundToInt().coerceIn(1, ECART_MAX)
        return Souvenir(solide, d.coerceIn(1.0, 10.0), jour, jour + ecart, (avant?.fois ?: 0) + 1, (avant?.oublis ?: 0) + if (note == Note.RATE && avant != null) 1 else 0)
    }
}
