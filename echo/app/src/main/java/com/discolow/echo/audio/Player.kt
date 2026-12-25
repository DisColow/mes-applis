package com.discolow.echo.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Écoute d'un seul son à la fois. */
object Player {
    class Now(val id: String, val at: Float, val playing: Boolean)
    val now = MutableStateFlow<Now?>(null)
    private var player: MediaPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tick: Job? = null

    /** Joue [file], ou le met en pause s'il joue déjà. */
    fun toggle(id: String, file: File) {
        val p = player
        if (p != null && now.value?.id == id) { if (p.isPlaying) { p.pause(); show(id, p) } else { p.start(); follow(id, p) }; return }
        play(id, file)
    }

    fun play(id: String, file: File) {
        stop()
        val p = MediaPlayer()
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            p.setDataSource(file.path); p.prepare(); p.setOnCompletionListener { stop() }; p.start()
        } catch (e: Exception) { p.release(); return }
        player = p; follow(id, p)
    }

    fun seek(id: String, at: Float) { val p = player ?: return; if (now.value?.id == id) { p.seekTo((p.duration * at).toInt()); show(id, p) } }

    private fun follow(id: String, p: MediaPlayer) { tick?.cancel(); tick = scope.launch { while (isActive && player === p && p.isPlaying) { show(id, p); delay(33) } } }
    private fun show(id: String, p: MediaPlayer) { now.value = Now(id, p.currentPosition / maxOf(1f, p.duration.toFloat()), p.isPlaying) }
    fun stop() { tick?.cancel(); player?.release(); player = null; now.value = null }
}
