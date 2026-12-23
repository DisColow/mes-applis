package com.discolow.conteur.video

import android.content.Context
import android.graphics.ImageFormat
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import kotlin.math.abs

/** Une image nette tirée de la vidéo, en niveaux de gris (format NV21, celui qu'attend l'OCR). */
class Frame(val nv21: ByteArray, val width: Int, val height: Int, val rotation: Int, val index: Int)

/**
 * Parcourt la vidéo et en sort, toutes les 0,7 s, l'image la plus nette et la plus stable.
 * On ne cherche pas à repérer le geste qui tourne la page : c'est le texte lu qui dira si la page a changé.
 */
class VideoReader(private val context: Context, private val uri: Uri) {

    class Unreadable(message: String, cause: Throwable? = null) : Exception(message, cause)

    /** [onFrame] renvoie true quand l'image n'a rien apporté de neuf : tant que rien ne bouge, on saute les suivantes. */
    fun read(progress: (Float) -> Unit, active: () -> Unit, onFrame: (Frame) -> Boolean) {
        var produced = 0
        try {
            decode(progress, active) { produced++; onFrame(it) }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e
        } catch (e: OutOfMemoryError) { throw Unreadable("vidéo trop lourde pour la mémoire du téléphone : filme plutôt en 1080p", e)
        } catch (e: Exception) {
            Log.w(TAG, "décodage direct impossible après $produced images", e)
            if (produced > 0) throw Unreadable("la vidéo s'arrête en cours de route (${e.message})", e)
            slow(progress, active, onFrame)
        }
    }

    private fun decode(progress: (Float) -> Unit, active: () -> Unit, onFrame: (Frame) -> Boolean) {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(context, uri, null)
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true } ?: throw Unreadable("aucune image dans ce fichier")
            ex.selectTrack(track)
            val format = ex.getTrackFormat(track)
            val rotation = if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else 0
            val duration = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            if (android.os.Build.VERSION.SDK_INT >= 31) format.setInteger(MediaFormat.KEY_COLOR_TRANSFER_REQUEST, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            val picker = Picker(rotation)
            var fed = false
            var idle = 0
            while (true) {
                active()
                if (!fed) {
                    val i = codec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val n = ex.readSampleData(codec.getInputBuffer(i)!!, 0)
                        if (n < 0) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true }
                        else { codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, 10_000)
                if (o >= 0) {
                    idle = 0
                    if (info.size > 0 && picker.wants(info.presentationTimeUs)) {
                        val image = codec.getOutputImage(o) ?: throw IllegalStateException("format d'image inconnu")
                        image.use { picker.offer(it, info.presentationTimeUs, onFrame) }
                        if (duration > 0) progress((info.presentationTimeUs / duration.toFloat()).coerceIn(0f, 1f))
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (fed && ++idle > 500) break
            }
            picker.flush(onFrame)
            progress(1f)
        } finally {
            runCatching { codec?.stop() }; runCatching { codec?.release() }
            ex.release()
        }
    }

    /** Choisit la meilleure image de chaque fenêtre de temps. */
    private class Picker(private val rotation: Int) {
        private var lastSample = Long.MIN_VALUE / 2
        private var windowEnd = 0L
        private var thumb = ByteArray(0)
        private var best: ByteArray? = null
        private var spare: ByteArray? = null
        private var bestScore = 0f
        private var w = 0; private var h = 0
        private var index = 0
        /** La scène a-t-elle bougé depuis la dernière image lue ? */
        private var moved = true
        private var calm = 0

        fun wants(t: Long) = t - lastSample >= SAMPLE_US

        fun offer(img: Image, t: Long, onFrame: (Frame) -> Boolean) {
            if (t >= windowEnd) { flush(onFrame); windowEnd = t + WINDOW_US }
            lastSample = t
            val crop = img.cropRect
            val iw = crop.width() and 1.inv(); val ih = crop.height() and 1.inv()
            val plane = img.planes[0]
            // Vidéo HDR en 10 bits : l'octet de poids fort suffit pour lire du texte.
            val step = plane.pixelStride; val high = if (img.format == ImageFormat.YCBCR_P010 || step == 2) 1 else 0
            val buf = plane.buffer; val stride = plane.rowStride
            val row = ByteArray(iw * step)
            fun line(y: Int) { buf.position((y + crop.top) * stride + crop.left * step); buf.get(row, 0, minOf(row.size, buf.remaining())) }
            fun px(x: Int) = row[x * step + high].toInt() and 255

            // Vignette (mouvement) et contours (netteté), sur une ligne sur huit.
            val next = ByteArray(TW * TH)
            for (ty in 0 until TH) {
                line((ty * ih + ih / 2) / TH)
                for (tx in 0 until TW) { val x = (tx * iw + iw / 2) / TW; var s = 0; for (k in -4..4) s += px((x + k * 2).coerceIn(0, iw - 1)); next[ty * TW + tx] = (s / 9).toByte() }
            }
            var edges = 0L; var n = 0
            var y = ih / 10
            while (y < ih * 9 / 10) {
                line(y)
                var x = iw / 10
                while (x < iw * 9 / 10) { val d = abs(px(x + 1) - px(x - 1)); edges += d * d; n++; x += 2 }
                y += 8
            }
            var motion = 0f
            if (thumb.size == next.size) { for (i in next.indices) motion += abs((next[i].toInt() and 255) - (thumb[i].toInt() and 255)); motion /= next.size }
            if (motion > 5f) moved = true
            thumb = next
            val score = edges / maxOf(1f, n.toFloat()) / (1f + motion / 6f)
            if (best != null && score <= bestScore) return
            // Copie en NV21 : la luminance, et une couleur neutre.
            val size = iw * ih * 3 / 2
            val out = (best ?: spare)?.takeIf { it.size == size } ?: ByteArray(size).also { it.fill(-128, iw * ih, size) }
            if (step == 1) for (r in 0 until ih) { buf.position((r + crop.top) * stride + crop.left); buf.get(out, r * iw, iw) }
            else for (r in 0 until ih) { line(r); for (x in 0 until iw) out[r * iw + x] = row[x * step + high] }
            best = out; bestScore = score; w = iw; h = ih
        }

        fun flush(onFrame: (Frame) -> Boolean) {
            val f = best ?: return
            // Rien n'a bougé et la page a déjà été lue plusieurs fois : inutile de recommencer.
            if (moved || calm < 3) {
                val same = onFrame(Frame(f, w, h, rotation, index++))
                calm = if (moved || !same) 0 else calm + 1
                moved = false
            } else index++
            spare = f; best = null; bestScore = 0f
        }
    }

    /** Méthode lente, pour les téléphones dont le décodeur ne donne pas ses images directement. */
    private fun slow(progress: (Float) -> Unit, active: () -> Unit, onFrame: (Frame) -> Boolean) {
        val r = MediaMetadataRetriever()
        try {
            try { r.setDataSource(context, uri) } catch (e: Exception) { throw Unreadable("impossible d'ouvrir la vidéo", e) }
            val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: throw Unreadable("ce fichier n'est pas une vidéo lisible")
            var t = 300L; var i = 0
            while (t < maxOf(ms, 301)) {
                active()
                // L'image arrive déjà dans le bon sens.
                val b = r.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
                if (b != null) {
                    val w = b.width and 1.inv(); val h = b.height and 1.inv()
                    val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h); b.recycle()
                    val out = ByteArray(w * h * 3 / 2); out.fill(-128, w * h, out.size)
                    for (k in px.indices) { val c = px[k]; out[k] = (((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8).toByte() }
                    onFrame(Frame(out, w, h, 0, i))
                }
                i++; t += 700
                progress((t / ms.toFloat()).coerceIn(0f, 1f))
            }
            if (i == 0) throw Unreadable("aucune image lisible dans la vidéo")
        } finally { r.release() }
    }

    companion object {
        private const val TAG = "ConteurVideo"
        private const val SAMPLE_US = 110_000L
        private const val WINDOW_US = 700_000L
        private const val TW = 64
        private const val TH = 48
    }
}
