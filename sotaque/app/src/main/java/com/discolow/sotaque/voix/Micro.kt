package com.discolow.sotaque.voix

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Enregistre la personne, la fait réécouter, ou demande au téléphone ce qu'il a compris. Rien n'est gardé. */
class Micro(private val contexte: Context) {
    val enregistre = MutableStateFlow(false)
    private val fichier = File(contexte.cacheDir, "ma-voix.m4a")
    private var magneto: MediaRecorder? = null
    private var lecteur: MediaPlayer? = null
    private var oreille: SpeechRecognizer? = null
    private var entendu: CompletableDeferred<String?>? = null

    fun commencer(): Boolean {
        arreterLecture()
        jeter()
        @Suppress("DEPRECATION") val m = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(contexte) else MediaRecorder()
        return try {
            m.setAudioSource(MediaRecorder.AudioSource.MIC)
            m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            m.setAudioSamplingRate(44100)
            m.setAudioEncodingBitRate(96000)
            m.setMaxDuration(20_000)
            m.setOutputFile(fichier.path)
            m.prepare(); m.start()
            magneto = m
            enregistre.value = true
            true
        } catch (_: Exception) { m.release(); false } // micro pris par une autre appli
    }

    /** Arrête et dit si l'enregistrement est utilisable (un appui trop bref ne donne rien). */
    fun finir(): Boolean {
        val m = magneto ?: return false
        magneto = null
        enregistre.value = false
        return try { m.stop(); true } catch (_: RuntimeException) { fichier.delete(); false } finally { m.release() }
    }

    suspend fun reecouter() {
        arreterLecture()
        if (!fichier.exists()) return
        val fin = CompletableDeferred<Unit>()
        val l = MediaPlayer()
        lecteur = l
        try {
            l.setDataSource(fichier.path)
            l.setOnCompletionListener { fin.complete(Unit) }
            l.setOnErrorListener { _, _, _ -> fin.complete(Unit); true }
            l.prepare(); l.start()
            fin.await()
        } catch (_: java.io.IOException) {
        } finally { if (lecteur === l) arreterLecture() }
    }

    private fun arreterLecture() { lecteur?.release(); lecteur = null }

    fun peutComprendre() = SpeechRecognizer.isRecognitionAvailable(contexte)

    /** Écoute une phrase et rend ce que le téléphone a compris, ou null. À appeler depuis le fil principal. */
    suspend fun comprendre(): String? {
        jeter(); arreterLecture()
        val fin = CompletableDeferred<String?>()
        val s = SpeechRecognizer.createSpeechRecognizer(contexte)
        oreille = s; entendu = fin
        s.setRecognitionListener(object : RecognitionListener {
            override fun onResults(r: Bundle) { fin.complete(r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()) }
            override fun onError(code: Int) { fin.complete(null) }
            override fun onReadyForSpeech(p: Bundle?) { enregistre.value = true }
            override fun onEndOfSpeech() { enregistre.value = false }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onPartialResults(r: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        return try {
            s.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-PT")
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-PT"))
            fin.await()
        } finally { if (oreille === s) jeter() }
    }

    private fun jeter() {
        oreille?.destroy(); oreille = null
        entendu?.complete(null); entendu = null
        enregistre.value = false
    }

    /** Quitte l'écran : tout s'arrête et l'enregistrement est effacé. */
    fun oublier() { finir(); jeter(); arreterLecture(); fichier.delete() }
}
