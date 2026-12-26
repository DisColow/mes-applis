package com.discolow.traquevoix.audio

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

object Files {
    fun name(c: Context, uri: Uri): String = runCatching { c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Fichier"

    /** Lit la piste sonore d'un fichier audio ou vidéo, par petits blocs de deux voies à 44 100 Hz. [block] reçoit aussi l'avancement ; [most] : durée lue au plus, en secondes. */
    fun open(c: Context, uri: Uri, most: Int, alive: () -> Unit, block: (FloatArray, FloatArray, Float) -> Unit) {
        val x = MediaExtractor()
        try {
            try { x.setDataSource(c, uri, null) } catch (e: IOException) { throw IOException("format non reconnu, ou fichier déplacé") } catch (e: SecurityException) { throw IOException("l'accès à ce fichier a expiré : ajoute-le de nouveau") }
            val track = (0 until x.trackCount).firstOrNull { x.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: throw IOException("pas de son dans ce fichier")
            x.selectTrack(track)
            val format = x.getTrackFormat(track)
            val codec = try { MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!) } catch (e: Exception) { throw IOException("ce téléphone ne sait pas lire ce format") }
            try { decode(x, codec, format, most, alive, block) } finally { codec.release() }
        } finally { x.release() }
    }

    private fun decode(x: MediaExtractor, codec: MediaCodec, format: MediaFormat, most: Int, alive: () -> Unit, block: (FloatArray, FloatArray, Float) -> Unit) {
        codec.configure(format, null, null, 0); codec.start()
        val length = (if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1e6f else 0f).let { if (it > 0) minOf(it, most.toFloat()) else 0f }
        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE); var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var kind = AudioFormat.ENCODING_PCM_16BIT
        var left = Resampler(rate, Sound.RATE); var right = Resampler(rate, Sound.RATE)
        var fed = false; var idle = 0; var seconds = 0.0
        val info = MediaCodec.BufferInfo()
        while (seconds < most) {
            alive()
            if (!fed) { val i = codec.dequeueInputBuffer(5_000); if (i >= 0) {
                val size = x.readSampleData(codec.getInputBuffer(i)!!, 0)
                if (size < 0) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true } else { codec.queueInputBuffer(i, 0, size, x.sampleTime, 0); x.advance() }
            } }
            val o = codec.dequeueOutputBuffer(info, 5_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = codec.outputFormat; val r = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                kind = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                if (r != rate) { rate = r; left = Resampler(rate, Sound.RATE); right = Resampler(rate, Sound.RATE) }
            } else if (o >= 0) {
                idle = 0
                val b = codec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                val width = when (kind) { AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_32BIT -> 4; AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3; AudioFormat.ENCODING_PCM_8BIT -> 1; else -> 2 }
                val n = b.remaining() / width / channels; val l = FloatArray(n); val r = FloatArray(n); val s = FloatArray(channels)
                for (i in 0 until n) {
                    for (k in 0 until channels) s[k] = value(b, kind)
                    when {
                        channels == 1 -> { l[i] = s[0]; r[i] = s[0] }
                        channels < 6 -> { l[i] = s[0]; r[i] = s[1] }
                        // Son de cinéma : les dialogues sont dans l'enceinte du centre.
                        else -> { l[i] = (s[0] + 0.9f * s[2] + 0.5f * s[4]) / 1.7f; r[i] = (s[1] + 0.9f * s[2] + 0.5f * s[5]) / 1.7f }
                    }
                }
                codec.releaseOutputBuffer(o, false); seconds += n / rate.toDouble()
                if (n > 0) block(left.push(l), right.push(r), if (length > 0) (seconds / length).toFloat().coerceAtMost(1f) else 0f)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            } else if (fed && ++idle > 400) break
        }
        block(left.push(FloatArray(0), true), right.push(FloatArray(0), true), 1f)
        runCatching { codec.stop() }
        if (seconds == 0.0) throw IOException("aucun son lisible dans ce fichier")
    }

    private fun value(b: ByteBuffer, kind: Int): Float = when (kind) {
        AudioFormat.ENCODING_PCM_FLOAT -> b.getFloat()
        AudioFormat.ENCODING_PCM_32BIT -> b.getInt() / 2.1474836e9f
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> { val l = b.get().toInt() and 0xff; val m = b.get().toInt() and 0xff; ((b.get().toInt() shl 16) or (m shl 8) or l) / 8388608f }
        AudioFormat.ENCODING_PCM_8BIT -> ((b.get().toInt() and 0xff) - 128) / 128f
        else -> b.getShort() / 32768f
    }

    fun wav(x: FloatArray, to: File) { val raw = File(to.path + ".pcm"); Pcm(raw, true).use { it.add(x) }; wav(raw, to); raw.delete() }
    fun wav(raw: File, to: File) = to.outputStream().use { o -> o.write(Sound.header(raw.length() / 2, Sound.RATE)); raw.inputStream().use { it.copyTo(o) } }

    /** Écrit un son brut d'une voie en M4A. */
    fun m4a(raw: File, to: File, alive: () -> Unit, progress: (Float) -> Unit) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, Sound.RATE, 1).apply { setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_BIT_RATE, 160_000); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384) }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC); val mux = MediaMuxer(to.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); var started = false
        try { Pcm(raw).use { pcm ->
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); codec.start()
            var p = 0L; var fed = false; var track = 0; val info = MediaCodec.BufferInfo()
            while (true) {
                alive()
                if (!fed) { val i = codec.dequeueInputBuffer(5_000); if (i >= 0) {
                    val b = codec.getInputBuffer(i)!!.order(ByteOrder.nativeOrder()); val k = minOf((b.remaining() / 2).toLong(), pcm.size - p).toInt(); val time = p * 1_000_000L / Sound.RATE
                    for (v in pcm.read(p, k)) b.putShort((v * 32767).toInt().toShort()); p += k; fed = p >= pcm.size
                    codec.queueInputBuffer(i, 0, k * 2, time, if (fed) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0); progress(p / pcm.size.toFloat())
                } }
                val o = codec.dequeueOutputBuffer(info, 5_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = mux.addTrack(codec.outputFormat); mux.start(); started = true }
                else if (o >= 0) {
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) mux.writeSampleData(track, codec.getOutputBuffer(o)!!, info)
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } } finally { codec.release(); if (started) runCatching { mux.stop() }; mux.release() }
    }

    /** Range un résultat dans Musique/Traque-voix. */
    fun publish(c: Context, f: File, name: String) {
        val v = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name); put(MediaStore.Audio.Media.MIME_TYPE, if (f.extension == "wav") "audio/x-wav" else "audio/mp4")
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Traque-voix"); put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val r = c.contentResolver
        val uri = r.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v) ?: throw IOException("le téléphone refuse l'enregistrement")
        try { r.openOutputStream(uri)!!.use { o -> f.inputStream().use { it.copyTo(o) } }; r.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null) }
        catch (e: Exception) { r.delete(uri, null, null); throw e }
    }
}
