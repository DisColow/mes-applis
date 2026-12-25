package com.discolow.echo.audio

import android.content.ContentValues
import android.content.Context
import android.media.*
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Un son ouvert : une seule voie, à sa fréquence d'origine. */
class Audio(val samples: FloatArray, val rate: Int) { val seconds get() = samples.size / rate.toFloat() }

object Files {
    /** Au-delà, l'extrait est bien assez long. */
    private const val MOST = 300

    fun name(c: Context, uri: Uri): String = runCatching { c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Fichier"

    /** Lit la piste sonore de n'importe quel fichier audio ou vidéo que le téléphone sait ouvrir. */
    fun open(c: Context, uri: Uri): Audio {
        val x = MediaExtractor()
        try {
            try { x.setDataSource(c, uri, null) } catch (e: IOException) { throw IOException("format non reconnu") }
            val track = (0 until x.trackCount).firstOrNull { x.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: throw IOException("pas de son dans ce fichier")
            x.selectTrack(track)
            val format = x.getTrackFormat(track)
            val codec = try { MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!) } catch (e: Exception) { throw IOException("ce téléphone ne sait pas lire ce format") }
            try { return decode(x, codec, format) } finally { codec.release() }
        } finally { x.release() }
    }

    private fun decode(x: MediaExtractor, codec: MediaCodec, format: MediaFormat): Audio {
        codec.configure(format, null, null, 0); codec.start()
        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE); var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var kind = AudioFormat.ENCODING_PCM_16BIT
        var out = FloatArray(rate * 20); var n = 0; var fed = false; var idle = 0
        val info = MediaCodec.BufferInfo()
        while (n < rate * MOST) {
            if (Thread.interrupted()) throw InterruptedException()
            if (!fed) { val i = codec.dequeueInputBuffer(5_000); if (i >= 0) {
                val size = x.readSampleData(codec.getInputBuffer(i)!!, 0)
                if (size < 0) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true } else { codec.queueInputBuffer(i, 0, size, x.sampleTime, 0); x.advance() }
            } }
            val o = codec.dequeueOutputBuffer(info, 5_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = codec.outputFormat; rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                kind = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
            } else if (o >= 0) {
                idle = 0
                val b = codec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                val width = when (kind) { AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_32BIT -> 4; AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3; AudioFormat.ENCODING_PCM_8BIT -> 1; else -> 2 }
                val count = b.remaining() / width / channels
                if (n + count > out.size) out = out.copyOf(maxOf(out.size * 2, n + count))
                repeat(count) { var s = 0f; repeat(channels) { s += value(b, kind) }; out[n++] = s / channels }
                codec.releaseOutputBuffer(o, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            } else if (fed && ++idle > 400) break
        }
        runCatching { codec.stop() }
        if (n == 0) throw IOException("aucun son lisible dans ce fichier")
        return Audio(out.copyOf(n), rate)
    }

    private fun value(b: ByteBuffer, kind: Int): Float = when (kind) {
        AudioFormat.ENCODING_PCM_FLOAT -> b.getFloat()
        AudioFormat.ENCODING_PCM_32BIT -> b.getInt() / 2.1474836e9f
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> { val l = b.get().toInt() and 0xff; val m = b.get().toInt() and 0xff; ((b.get().toInt() shl 16) or (m shl 8) or l) / 8388608f }
        AudioFormat.ENCODING_PCM_8BIT -> ((b.get().toInt() and 0xff) - 128) / 128f
        else -> b.getShort() / 32768f
    }

    /** Convertit une création en M4A, que toutes les messageries acceptent. */
    fun m4a(wav: File, to: File, rate: Int, title: String) {
        val pcm = Sound.loadWav(wav)
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 1).apply { setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_BIT_RATE, 128_000); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384) }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC); val part = File(to.path + ".part")
        val mux = MediaMuxer(part.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); codec.start()
            var p = 0; var fed = false; var track = 0; val info = MediaCodec.BufferInfo()
            while (true) {
                if (!fed) { val i = codec.dequeueInputBuffer(5_000); if (i >= 0) {
                    val b = codec.getInputBuffer(i)!!.order(ByteOrder.nativeOrder()); val k = minOf(b.remaining() / 2, pcm.size - p); val time = p * 1_000_000L / rate
                    b.asShortBuffer().put(pcm, p, k); p += k; fed = p >= pcm.size
                    codec.queueInputBuffer(i, 0, k * 2, time, if (fed) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                } }
                val o = codec.dequeueOutputBuffer(info, 5_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = mux.addTrack(codec.outputFormat); mux.start(); started = true }
                else if (o >= 0) {
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) mux.writeSampleData(track, codec.getOutputBuffer(o)!!, info)
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } finally { codec.release(); if (started) runCatching { mux.stop() }; mux.release() }
        to.delete(); if (!part.renameTo(to)) throw IOException("impossible d'écrire $title")
    }

    /** Range une création dans Musique/Écho. */
    fun publish(c: Context, m4a: File, name: String) {
        val v = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name); put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4"); put(MediaStore.Audio.Media.ARTIST, "Voix de synthèse (Écho)")
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Écho"); put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val r = c.contentResolver
        val uri = r.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v) ?: throw IOException("le téléphone refuse l'enregistrement")
        try { r.openOutputStream(uri)!!.use { o -> m4a.inputStream().use { it.copyTo(o) } }; r.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null) }
        catch (e: Exception) { r.delete(uri, null, null); throw e }
    }
}
