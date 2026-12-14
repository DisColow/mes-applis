package com.discolow.emdr.bls

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Choreographer

/**
 * Joue une série : fait avancer le temps à chaque image de l'écran, envoie la position à la vue,
 * produit le son stéréo en continu (fil séparé) et fait vibrer à chaque bout.
 * Vit plus longtemps que la vue (qui est recréée quand on tourne le téléphone).
 */
class BlsPlayer(context: Context, val config: BlsConfig, private val listener: Listener) : Choreographer.FrameCallback {

    interface Listener {
        fun onFrame(position: Double, edge: Long, passesDone: Int)
        fun onFinished()
    }

    private val app = context.applicationContext
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) (app.getSystemService(VibratorManager::class.java)).defaultVibrator
        else @Suppress("DEPRECATION") app.getSystemService(Vibrator::class.java)
    }.getOrNull()

    var state = State.READY
        private set

    /** Dernière position / nombre d'allers-retours envoyés (pour redessiner après une rotation). */
    var lastPosition = -1.0
        private set
    var lastPasses = 0
        private set

    enum class State { READY, WAITING_AUDIO, RUNNING, PAUSED, FINISHED, STOPPED }

    private var accumulated = 0.0       // secondes jouées avant la dernière reprise
    private var resumedAt = 0L          // horloge (ns) de la dernière reprise
    private var requestedAt = 0L
    private var lastEdge = -1L

    @Volatile private var audio: AudioLoop? = null

    /** Temps écoulé dans la série (secondes), pauses exclues. */
    fun elapsed(): Double = when (state) {
        State.RUNNING -> accumulated + (SystemClock.elapsedRealtimeNanos() - resumedAt) / 1e9
        else -> accumulated
    }

    fun start() {
        if (state != State.READY) return
        requestedAt = SystemClock.elapsedRealtimeNanos()
        if (config.sound != Tones.NONE) {
            audio = AudioLoop().also { it.start() }
            state = State.WAITING_AUDIO
        } else {
            begin()
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun begin() {
        state = State.RUNNING
        resumedAt = SystemClock.elapsedRealtimeNanos()
    }

    fun pause() {
        if (state != State.RUNNING) return
        accumulated = elapsed()
        state = State.PAUSED
        audio?.setPaused(true)
    }

    fun resume() {
        if (state != State.PAUSED) return
        audio?.setPaused(false)
        begin()
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        if (state == State.FINISHED || state == State.STOPPED) return
        state = State.STOPPED
        Choreographer.getInstance().removeFrameCallback(this)
        audio?.finish()
        audio = null
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (state == State.WAITING_AUDIO) {
            // Le mouvement démarre quand le son sort vraiment du haut-parleur (sinon le son serait en retard).
            val head = audio?.head() ?: 1
            if (head > 0 || SystemClock.elapsedRealtimeNanos() - requestedAt > 600_000_000L) {
                begin()
                accumulated = head.toDouble().coerceAtLeast(0.0) / RATE
            }
        }
        if (state != State.RUNNING && state != State.WAITING_AUDIO) return
        val t = elapsed()
        val total = config.seconds
        val tt = t.coerceAtMost(total)
        val edge = Motion.edgeIndex(tt, config.period)
        if (state == State.RUNNING && edge != lastEdge) {
            lastEdge = edge
            if (config.vibrate) vibrate(40L)
        }
        lastPosition = Motion.position(tt, config.period, config.smooth)
        lastPasses = Motion.passesDone(tt, config.period)
        listener.onFrame(lastPosition, edge, lastPasses)
        if (t >= total) {
            state = State.FINISHED
            audio?.finish(drain = true)
            audio = null
            listener.onFinished()
        } else {
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun vibrate(ms: Long) {
        val v = vibrator ?: return
        runCatching {
            if (v.hasAmplitudeControl()) v.vibrate(VibrationEffect.createOneShot(ms, 160))
            else v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    /** Fil qui calcule et envoie le son, bloc par bloc, jusqu'à la fin de la série. */
    private inner class AudioLoop : Thread("emdr-audio") {
        private val lock = Object()
        @Volatile private var paused = false
        @Volatile private var running = true
        @Volatile private var drain = false
        @Volatile private var track: AudioTrack? = null

        fun head(): Long = runCatching { track?.playbackHeadPosition?.toLong() ?: 0L }.getOrDefault(0L)

        fun setPaused(p: Boolean) {
            synchronized(lock) { paused = p; lock.notifyAll() }
            runCatching { if (p) track?.pause() else track?.play() }
        }

        fun finish(drain: Boolean = false) {
            this.drain = drain
            running = false
            synchronized(lock) { paused = false; lock.notifyAll() }
        }

        override fun run() {
            val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val t = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
                    )
                    .setBufferSizeInBytes(maxOf(min, CHUNK * 4 * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return
            track = t
            val total = (config.seconds * RATE).toLong() + RATE / 4
            val buf = ShortArray(CHUNK * 2)
            var frame = 0L
            try {
                t.play()
                while (running && frame < total) {
                    synchronized(lock) { while (paused && running) lock.wait() }
                    if (!running) break
                    Tones.fill(buf, frame, CHUNK, RATE, config.period, config.sound, config.smooth)
                    t.write(buf, 0, buf.size)
                    frame += CHUNK
                }
                if (drain || frame >= total) {
                    // Laisse finir le dernier bip avant de couper.
                    t.stop()
                    val end = SystemClock.elapsedRealtime() + 600
                    while (t.playbackHeadPosition < frame && SystemClock.elapsedRealtime() < end) sleep(20)
                } else {
                    t.pause(); t.flush()
                }
            } catch (_: Exception) {
            } finally {
                runCatching { t.release() }
                track = null
            }
        }
    }

    companion object {
        private const val CHUNK = 1024
        private const val RATE = 44100
    }
}
