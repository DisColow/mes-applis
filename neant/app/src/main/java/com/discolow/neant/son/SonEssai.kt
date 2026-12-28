package com.discolow.neant.son

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Petite mélodie jouée comme n'importe quelle vidéo, pour vérifier un enregistrement. */
object SonEssai {
    private const val FREQ = 48000
    private val NOTES = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 783.99, 1046.5)

    fun echantillons(): ShortArray {
        val pas = FREQ * 2 / 5
        val total = FloatArray(pas * NOTES.size + FREQ)
        NOTES.forEachIndexed { n, f ->
            for (i in 0 until FREQ) {
                val t = i.toDouble() / FREQ
                val attaque = minOf(1.0, t * 200)
                total[n * pas + i] += (0.35 * attaque * exp(-4 * t) * sin(2 * PI * f * t)).toFloat()
            }
        }
        return ShortArray(total.size) { (total[it].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort() }
    }

    suspend fun jouer() {
        val sons = echantillons()
        val piste = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(FREQ).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(sons.size * 2)
            .build()
        try {
            piste.write(sons, 0, sons.size)
            piste.play()
            delay(sons.size * 1000L / FREQ + 200)
        } finally {
            piste.release()
        }
    }
}
