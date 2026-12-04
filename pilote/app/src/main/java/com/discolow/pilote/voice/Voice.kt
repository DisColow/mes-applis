package com.discolow.pilote.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.Locale

/** Dictée (reconnaissance vocale du téléphone) et lecture à voix haute. À utiliser sur le fil principal. */
class Voice(private val context: Context) {

    interface Listener {
        fun onPartial(text: String)
        fun onFinal(text: String)
        /** [needsForeground] : le téléphone refuse le micro en arrière-plan, il faut passer par l'écran de dictée. */
        fun onError(message: String, needsForeground: Boolean)
        fun onEnd()
    }

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    var listening = false
        private set

    val available get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun listen(listener: Listener) {
        stopListening()
        tts?.stop()
        val r = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partial: Bundle?) {
                first(partial)?.let { listener.onPartial(it) }
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val t = first(results)
                if (t.isNullOrBlank()) listener.onError("Je n'ai rien entendu.", false) else listener.onFinal(t)
                listener.onEnd()
            }
            override fun onError(error: Int) {
                listening = false
                Log.w("PiloteVoice", "erreur de reconnaissance $error")
                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, SpeechRecognizer.ERROR_AUDIO ->
                        listener.onError("Micro indisponible en arrière-plan.", true)
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> listener.onError("Je n'ai rien entendu.", false)
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> listener.onError("Pas de réseau pour la dictée.", false)
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> listener.onError("Français indisponible pour la dictée.", false)
                    else -> listener.onError("La dictée a échoué (code $error).", false)
                }
                listener.onEnd()
            }
        })
        listening = true
        r.startListening(intent())
    }

    fun stopListening() {
        listening = false
        recognizer?.let { runCatching { it.cancel(); it.destroy() } }
        recognizer = null
    }

    private var afterSpeech: (() -> Unit)? = null

    /** Lit [text] à voix haute, puis appelle [then] (sur le fil principal) quand c'est fini. */
    fun speak(text: String, then: (() -> Unit)? = null) {
        afterSpeech = then
        val t = tts
        if (t == null) {
            tts = TextToSpeech(context) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    tts?.language = Locale.FRENCH
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) { main.post { afterSpeech?.also { afterSpeech = null }?.invoke() } }
                        @Deprecated("") override fun onError(id: String?) { main.post { afterSpeech?.also { afterSpeech = null }?.invoke() } }
                    })
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pilote")
                } else main.post { afterSpeech?.also { afterSpeech = null }?.invoke() }
            }
        } else if (ttsReady) t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pilote")
        else main.post { afterSpeech?.also { afterSpeech = null }?.invoke() }
    }

    private val main = Handler(Looper.getMainLooper())

    fun destroy() {
        stopListening()
        tts?.shutdown(); tts = null
    }

    companion object {
        fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Que dois-je faire ?")
        }

        private fun first(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
    }
}
