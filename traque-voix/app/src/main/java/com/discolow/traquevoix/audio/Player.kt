package com.discolow.traquevoix.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.discolow.traquevoix.data.Store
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
    fun toggle(id: String, file: File) { if (!flip(id)) play(id, file) }

    /** Joue un passage d'une voix isolée, de [from] à [to] secondes. */
    fun toggle(id: String, raw: File, from: Float, to: Float) {
        if (flip(id)) return
        stop()
        tick = scope.launch {
            val f = Store.temp("ecoute.wav")
            val ok = withContext(Dispatchers.IO) { runCatching { Pcm(raw).use { p -> Files.wav(Sound.fade(p.read((from * Sound.RATE).toLong(), ((to - from).coerceIn(0.1f, 120f) * Sound.RATE).toInt()), 600), f) } }.isSuccess }
            if (ok) play(id, f)
        }
    }

    private fun flip(id: String): Boolean {
        val p = player ?: return false; if (now.value?.id != id) return false
        if (p.isPlaying) { p.pause(); show(id, p) } else { p.start(); follow(id, p) }
        return true
    }

    private fun play(id: String, file: File) {
        stop()
        val p = MediaPlayer()
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            p.setDataSource(file.path); p.prepare(); p.setOnCompletionListener { stop() }; p.start()
        } catch (e: Exception) { p.release(); return }
        player = p; follow(id, p)
    }

    fun seek(id: String, at: Float) { val p = player ?: return; if (now.value?.id == id) { p.seekTo((p.duration * at).toInt()); show(id, p) } }

    private fun follow(id: String, p: MediaPlayer) { tick?.cancel(); tick = scope.launch { while (isActive && player === p && p.isPlaying) { show(id, p); delay(33) } } }
    private fun show(id: String, p: MediaPlayer) { now.value = Now(id, p.currentPosition / maxOf(1f, p.duration.toFloat()), p.isPlaying) }
    fun stop() { tick?.cancel(); player?.release(); player = null; now.value = null }
}
