package com.discolow.priorite.conduite

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.discolow.priorite.donnees.Reglages
import com.discolow.priorite.donnees.Son
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Prévient sans qu'il faille regarder le téléphone : voix ou carillon, et vibration. */
class Alertes(private val contexte: Context) {
    private val audio = contexte.getSystemService(AudioManager::class.java)
    private val attributs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributs).build()
    private val principal = Handler(Looper.getMainLooper())
    private val rendre = Runnable { audio.abandonAudioFocusRequest(focus) }
    private var voixPrete = false
    private var piste: AudioTrack? = null
    private val voix: TextToSpeech = TextToSpeech(contexte) { statut -> if (statut == TextToSpeech.SUCCESS) preparer() }

    private fun preparer() {
        principal.post {
            voixPrete = voix.setLanguage(Locale.FRANCE) >= TextToSpeech.LANG_AVAILABLE
            voix.setAudioAttributes(attributs)
            voix.setSpeechRate(1.1f)
            voix.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) = finir()
                @Deprecated("Remplacé par onError(id, code)") override fun onError(id: String?) = finir()
                override fun onError(id: String?, code: Int) = finir()
            })
        }
    }

    private fun finir() {
        principal.removeCallbacks(rendre)
        principal.post(rendre)
    }

    fun prevenir(r: Reglages, velo: Boolean) {
        if (r.vibreur) vibrer()
        annoncer(r, if (velo) "Vélos à droite" else "Priorité à droite")
    }

    /** Dit une phrase ; sans voix française, joue le carillon à la place. */
    fun annoncer(r: Reglages, phrase: String) {
        if (r.son == Son.MUET) return
        audio.requestAudioFocus(focus)
        principal.removeCallbacks(rendre)
        principal.postDelayed(rendre, 4_000)
        val dit = r.son == Son.VOIX && voixPrete &&
            voix.speak(phrase, TextToSpeech.QUEUE_FLUSH, Bundle(), "alerte") == TextToSpeech.SUCCESS
        if (!dit) carillon()
    }

    private fun carillon() {
        piste?.release()
        val son = SON
        piste = AudioTrack.Builder().setAudioAttributes(attributs)
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(TAUX)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(son.size * 2).build()
            .apply {
                write(son, 0, son.size)
                play()
            }
    }

    private fun vibrer() {
        val v = if (Build.VERSION.SDK_INT >= 31) {
            contexte.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            contexte.getSystemService(Vibrator::class.java)
        }
        if (v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 180, 90, 320), -1))
    }

    fun fermer() {
        principal.removeCallbacksAndMessages(null)
        audio.abandonAudioFocusRequest(focus)
        voix.shutdown()
        piste?.release()
    }

    private companion object {
        const val TAUX = 44_100

        /** Trois notes montantes, courtes et nettes. */
        val SON: ShortArray by lazy {
            val notes = doubleArrayOf(659.3, 880.0, 1174.7)
            val ecart = TAUX * 13 / 100
            ShortArray(ecart * 2 + TAUX * 6 / 10) { i ->
                var s = 0.0
                notes.forEachIndexed { n, f ->
                    val t = (i - n * ecart) / TAUX.toDouble()
                    if (t >= 0) s += (sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t)) * exp(-7 * t) * min(1.0, t * 300)
                }
                (s * 15_000).toInt().coerceIn(-32_000, 32_000).toShort()
            }
        }
    }
}
