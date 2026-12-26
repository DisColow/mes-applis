package com.discolow.echo.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.concurrent.thread
import kotlin.math.sqrt

/** Enregistre le micro en mémoire. [levels] : le volume, vingt fois par seconde, de 0 à 1. */
class Recorder {
    val levels = MutableStateFlow<List<Float>>(emptyList())
    val seconds = MutableStateFlow(0f)
    @Volatile private var on = false
    private var worker: Thread? = null
    private var sound = ShortArray(RATE * 60); private var n = 0

    @SuppressLint("MissingPermission") fun start(): Boolean {
        val size = maxOf(AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), RATE / 5 * 2)
        // La reconnaissance vocale reçoit un son peu retouché : le timbre reste entier.
        val mic = listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC).firstNotNullOfOrNull { s ->
            runCatching { AudioRecord(s, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size) }.getOrNull()?.let { if (it.state == AudioRecord.STATE_INITIALIZED) it else { it.release(); null } }
        } ?: return false
        if (runCatching { mic.startRecording() }.isFailure || mic.recordingState != AudioRecord.RECORDSTATE_RECORDING) { mic.release(); return false }
        n = 0; on = true; levels.value = emptyList(); seconds.value = 0f
        worker = thread(name = "micro") {
            val b = ShortArray(RATE / 20)
            while (on && n < RATE * MOST) {
                val k = mic.read(b, 0, b.size); if (k <= 0) break
                if (n + k > sound.size) sound = sound.copyOf(sound.size * 2)
                var s = 0.0; for (i in 0 until k) { sound[n++] = b[i]; val v = b[i] / 32768f; s += v * v }
                levels.value = (levels.value + sqrt(sqrt(s / k)).toFloat().coerceAtMost(1f)).takeLast(BARS); seconds.value = n / RATE.toFloat()
            }
            on = false; runCatching { mic.stop() }; mic.release()
        }
        return true
    }

    fun stop(): Audio { on = false; worker?.join(1500); worker = null; return Audio(FloatArray(n) { sound[it] / 32768f }, RATE).also { sound = ShortArray(RATE * 60); n = 0 } }

    companion object { const val RATE = 44_100; const val MOST = 360; const val BARS = 48 }
}
