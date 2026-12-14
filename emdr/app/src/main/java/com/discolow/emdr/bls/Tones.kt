package com.discolow.emdr.bls

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fabrique le son de la stimulation (PCM 16 bits stéréo entrelacé), échantillon par échantillon,
 * calé sur le même temps que le mouvement ([Motion]) :
 *  - [BEEPS] : un petit « ding » doux dans l'oreille gauche quand la boule touche la gauche, puis à droite ;
 *  - [FOLLOW] : un son tenu, doux, qui se déplace d'une oreille à l'autre avec la boule.
 */
object Tones {
    const val NONE = 0
    const val BEEPS = 1
    const val FOLLOW = 2

    const val BEEP_SECONDS = 0.09
    private const val BEEP_HZ = 587.33   // ré
    private const val FOLLOW_HZ = 220.0  // la grave

    /**
     * Remplit [out] (taille ≥ 2 × [frames]) avec [frames] trames stéréo à partir de la trame [startFrame].
     * [volume] entre 0 et 1.
     */
    fun fill(
        out: ShortArray, startFrame: Long, frames: Int, sampleRate: Int,
        period: Double, mode: Int, smooth: Boolean, volume: Double = 0.6,
    ) {
        val half = period / 2
        for (i in 0 until frames) {
            val t = (startFrame + i).toDouble() / sampleRate
            var l = 0.0
            var r = 0.0
            when (mode) {
                BEEPS -> {
                    val k = floor(t / half)
                    val dt = t - k * half
                    if (dt < BEEP_SECONDS) {
                        // Attaque très courte (pas de clic), puis décroissance comme une petite cloche.
                        val env = if (dt < 0.004) dt / 0.004 else exp(-(dt - 0.004) * 38)
                        val fade = if (dt > BEEP_SECONDS - 0.01) (BEEP_SECONDS - dt) / 0.01 else 1.0
                        val s = (sin(2 * PI * BEEP_HZ * dt) + 0.25 * sin(4 * PI * BEEP_HZ * dt)) * env * fade * volume * 0.8
                        if (k.toLong() % 2 == 0L) l = s else r = s
                    }
                }
                FOLLOW -> {
                    val pos = Motion.position(t, period, smooth)
                    val pan = (pos + 1) / 2 // 0 = gauche, 1 = droite
                    val fadeIn = (t / 0.3).coerceAtMost(1.0)
                    val s = (sin(2 * PI * FOLLOW_HZ * t) * 0.75 + sin(4 * PI * FOLLOW_HZ * t) * 0.15) * volume * 0.55 * fadeIn
                    // Panoramique à puissance constante : le volume perçu reste le même au milieu.
                    l = s * cos(pan * PI / 2)
                    r = s * sin(pan * PI / 2)
                }
            }
            out[2 * i] = toPcm(l)
            out[2 * i + 1] = toPcm(r)
        }
    }

    private fun toPcm(v: Double): Short = (v * 32767).roundToInt().coerceIn(-32768, 32767).toShort()
}
