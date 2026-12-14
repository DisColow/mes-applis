package com.discolow.emdr.bls

/** Tout ce qui décrit une série de stimulation bilatérale. */
data class BlsConfig(
    val period: Double = 1.2,     // secondes pour un aller-retour complet
    val passes: Int = 24,         // allers-retours dans la série
    val visual: Int = VISUAL_BALL,
    val sound: Int = Tones.BEEPS,
    val vibrate: Boolean = false,
    val color: Int = 0,
    val size: Int = 1,
    val smooth: Boolean = true,
    val diagonal: Boolean = false,
    val counter: Boolean = true,
) {
    val seconds get() = Motion.duration(passes, period)

    companion object {
        const val VISUAL_BALL = 0
        const val VISUAL_SIDES = 1   // les côtés s'allument tour à tour (pour se tapoter : « câlin papillon »)
        const val VISUAL_NONE = 2    // yeux fermés : son et/ou vibration seulement

        val SPEEDS = listOf(2.0f to "Très lent", 1.5f to "Lent", 1.2f to "Moyen", 1.0f to "Rapide", 0.8f to "Très rapide")
        val PASSES = listOf(12, 18, 24, 30, 40)
        val COLORS = listOf(
            0xFF5EE6C9.toInt() to "Vert d'eau",
            0xFF6FA8FF.toInt() to "Bleu",
            0xFFFFB35C.toInt() to "Orange",
            0xFFF2F2F2.toInt() to "Blanc",
        )
        val SIZES = listOf(14 to "Petite", 22 to "Moyenne", 32 to "Grande") // rayon en dp
    }
}
