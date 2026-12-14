package fr.mesapplis.miaou

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/** Joue un [Rendu] et dit où en est la lecture (pour animer le chat). */
class Lecteur {
    var rendu: Rendu? = null
        private set
    private var piste: AudioTrack? = null

    /** Pour les captures d'écran : position fictive dans le son. */
    var positionTest: Int? = null

    fun positionTestPour(r: Rendu, pos: Int) {
        rendu = r
        positionTest = pos
    }

    fun jouer(r: Rendu) {
        arreter()
        rendu = r
        val p = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(Montage.FREQ)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(r.pcm.size * 2)
            .build()
        p.write(r.pcm, 0, r.pcm.size)
        p.play()
        piste = p
    }

    /** L'échantillon en cours de lecture, ou -1 si rien ne joue. */
    fun position(): Int {
        positionTest?.let { return it }
        val p = piste ?: return -1
        val r = rendu ?: return -1
        val pos = try { p.playbackHeadPosition } catch (e: IllegalStateException) { return -1 }
        if (pos >= r.pcm.size || p.playState != AudioTrack.PLAYSTATE_PLAYING) return -1
        return pos
    }

    fun enCours() = position() >= 0

    fun arreter() {
        piste?.let {
            try { it.stop() } catch (_: IllegalStateException) {}
            it.release()
        }
        piste = null
    }
}
