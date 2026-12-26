package com.discolow.traquevoix.work

import android.content.Context
import android.net.Uri
import com.discolow.traquevoix.audio.*
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ia.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import kotlin.math.abs

/** Le travail de fond : écouter un fichier, comparer, assembler. Un seul à la fois. */
object Engine {
    private val one = Mutex(); private var models: Models? = null
    /** Un extrait n'a pas besoin d'être plus long. */
    const val EXTRACT = 300
    private const val WHOLE = 6 * 3600

    private suspend fun <T> alone(c: Context, block: suspend CoroutineScope.(Models) -> T): T = one.withLock { withContext(Dispatchers.Default) {
        block(models ?: Models { n -> c.assets.open(n).use { it.readBytes() } }.also { models = it })
    } }

    /** Rend la mémoire des modèles quand rien ne tourne. */
    fun release() { if (one.tryLock()) try { models?.close(); models = null } finally { one.unlock() } }

    /** Isole la voix d'un fichier dans [to], puis y repère qui parle ou chante. */
    suspend fun listen(c: Context, uri: Uri, to: File, most: Int = WHOLE, progress: (Float) -> Unit): Heard = alone(c) { m ->
        val low = File(to.path + ".16k")
        try {
            Pcm(to, true).use { full -> Pcm(low, true).use { slow ->
                val s = Separator(m); val down = Resampler(Sound.RATE, Voices.RATE); val out = { x: FloatArray -> full.add(x); slow.add(down.push(x)) }
                Files.open(c, uri, most, { ensureActive() }) { l, r, p -> s.push(l, r, out); progress(p * 0.9f) }
                s.finish(out); slow.add(down.push(FloatArray(0), true))
            } }
            Pcm(low).use { Voices.listen(m, it) { p -> ensureActive(); progress(0.9f + 0.1f * p) } }
        } catch (e: IOException) { throw if (e.message.orEmpty().contains("ENOSPC")) IOException("plus assez de place sur le téléphone") else e
        } finally { low.delete() }
    }

    /** L'empreinte d'un passage choisi à la main. */
    suspend fun print(c: Context, raw: File, from: Float, to: Float): FloatArray = alone(c) { m ->
        val x = Pcm(raw).use { it.read((from * Sound.RATE).toLong(), ((to - from) * Sound.RATE).toInt()) }.let { x -> Resampler(Sound.RATE, Voices.RATE).let { it.push(x) + it.push(FloatArray(0), true) } }
        // Sans les silences, puis par morceaux de 5 secondes.
        val v = FloatArray(x.size / Voices.STEP) { Sound.rms(x, it * Voices.STEP, (it + 1) * Voices.STEP) }
        val y = Voices.runs(Voices.active(v)).fold(FloatArray(0)) { a, (s, e) -> a + x.copyOfRange(s * Voices.STEP, e * Voices.STEP) }
        if (y.size < Voices.RATE) throw IOException("il faut au moins une seconde de voix dans ce passage")
        val k = maxOf(1, y.size / (5 * Voices.RATE)); val sum = FloatArray(256)
        repeat(k) { i -> m.print(y.copyOfRange(y.size / k * i, y.size / k * (i + 1))).forEachIndexed { j, z -> sum[j] += z } }
        Models.unit(sum)
    }

    /** Un extrait de 8 secondes au plus, pour réécouter la voix. */
    fun clip(raw: File, from: Float, to: Float, s: Sample) = Pcm(raw).use { p -> Files.wav(Sound.fade(p.read((from * Sound.RATE).toLong(), (minOf(8f, to - from) * Sound.RATE).toInt()), 600), Store.clip(s)) }

    class Piece(val media: String, val start: Float, val end: Float)

    /** Les passages retenus, dans l'ordre ; ceux qui se suivent de près restent d'un seul tenant. */
    fun pieces(h: Hunt, p: Person?): List<Piece> = h.medias.filter { it.done }.flatMap { m ->
        val out = ArrayList<Piece>()
        for (j in Judge.judge(h, m, p).filter { it.level == Level.YES }.sortedBy { it.turn.start }) {
            val a = maxOf(0f, j.turn.start - 0.06f); val b = minOf(m.seconds, j.turn.end + 0.12f); val last = out.lastOrNull()
            if (last != null && a - last.end < 0.35f) out[out.size - 1] = Piece(m.id, last.start, maxOf(last.end, b)) else out += Piece(m.id, a, b)
        }
        out
    }

    /** Met bout à bout tous les passages retenus. */
    suspend fun assemble(h: Hunt, person: Person?, progress: (Float) -> Unit): Result = withContext(Dispatchers.Default) {
        val list = pieces(h, person); if (list.isEmpty()) throw IOException("aucun passage retenu")
        val raw = Store.temp("montage.pcm"); val name = "resultat-${Store.newId()}." + if (h.wav) "wav" else "m4a"; val to = File(Store.folder(h.id), name); val levels = ArrayList<Float>()
        try {
            Pcm(raw, true).use { out ->
                list.forEachIndexed { i, q ->
                    if (i > 0) { val z = FloatArray((h.gap * Sound.RATE).toInt()); out.add(z); repeat(z.size / 2205) { levels += 0f } }
                    Pcm(Store.vocals(h.id, q.media)).use { src ->
                        val a = (q.start * Sound.RATE).toLong(); val n = ((q.end - q.start) * Sound.RATE).toLong(); val block = Sound.RATE * 20
                        // Un premier passage pour connaître le volume, un second pour écrire.
                        var peak = 1e-4f; var power = 0.0; var heard = 1L; var p = 0L
                        while (p < n) { ensureActive(); val x = src.read(a + p, minOf(block.toLong(), n - p).toInt()); for (v in x) { val w = abs(v); if (w > peak) peak = w; if (w > 0.005f) { power += v * v; heard++ } }; p += x.size }
                        val gain = minOf(if (h.even) (0.11f / Math.sqrt(power / heard + 1e-9).toFloat()).coerceIn(0.3f, 8f) else 1f, 0.97f / peak); p = 0
                        while (p < n) {
                            ensureActive(); val x = src.read(a + p, minOf(block.toLong(), n - p).toInt()); val edge = 700
                            for (k in x.indices) { val at = p + k; val w = minOf(1f, minOf(at, n - 1 - at) / edge.toFloat()); x[k] *= gain * w }
                            out.add(x); for (k in 0 until x.size / 2205) levels += Sound.rms(x, k * 2205, k * 2205 + 2205); p += x.size
                        }
                    }
                    progress(0.6f * (i + 1) / list.size)
                }
            }
            if (h.wav) Files.wav(raw, to) else Files.m4a(raw, to, { ensureActive() }) { progress(0.6f + 0.4f * it) }
            val r = Result(raw.length() / 2f / Sound.RATE, list.size, Sound.shape(levels.toFloatArray(), 64), name, Judge.key(h, person))
            Store.folder(h.id).listFiles().orEmpty().filter { it.name.startsWith("resultat-") && it.name != name }.forEach { it.delete() }
            r
        } catch (e: Throwable) { to.delete(); throw e } finally { raw.delete() }
    }
}
