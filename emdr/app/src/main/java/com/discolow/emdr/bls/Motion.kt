package com.discolow.emdr.bls

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor

/**
 * Le mouvement de va-et-vient, en fonction du temps.
 *
 * Un « aller-retour » (période) = gauche → droite → gauche. La position va de -1 (tout à gauche)
 * à +1 (tout à droite) ; elle part de la gauche à t = 0.
 * Les « bouts » sont atteints toutes les demi-périodes : bout n° 0 à gauche (t = 0), n° 1 à droite,
 * n° 2 à gauche… C'est là que sonnent les bips et que vibre le téléphone.
 */
object Motion {

    /** Position entre -1 et +1. [smooth] : ralentit aux bouts comme un pendule (plus doux pour les yeux). */
    fun position(t: Double, period: Double, smooth: Boolean): Double {
        if (t <= 0) return -1.0
        val phase = (t / period) % 1.0
        return if (smooth) -cos(2 * PI * phase)
        else if (phase < 0.5) -1 + 4 * phase else 3 - 4 * phase
    }

    /** Nombre d'allers-retours complètement terminés. */
    fun passesDone(t: Double, period: Double): Int = if (t <= 0) 0 else floor(t / period).toInt()

    /** Numéro du dernier bout atteint (0 = départ à gauche). */
    fun edgeIndex(t: Double, period: Double): Long = if (t <= 0) 0 else floor(t / (period / 2)).toLong()

    /** Le bout n° [index] est-il à gauche ? */
    fun isLeft(index: Long) = index % 2 == 0L

    /** Durée totale d'une série de [passes] allers-retours, en secondes. */
    fun duration(passes: Int, period: Double) = passes * period
}
