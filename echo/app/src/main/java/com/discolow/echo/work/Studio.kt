package com.discolow.echo.work

import android.content.Context
import android.content.Intent
import com.discolow.echo.App
import com.discolow.echo.audio.Audio
import com.discolow.echo.audio.Player
import com.discolow.echo.audio.Sound
import com.discolow.echo.data.*
import com.discolow.echo.voice.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** Une source avant le clonage : la voix extraite d'un fichier ou du micro. */
class Take(val id: String, val name: String, val seconds: Float, /** De la voix seule, à 16 000 Hz. */ val sound: FloatArray, val clean: Float, val clipped: Boolean, val error: String? = null, val loading: Boolean = false)

/** Le travail de l'appli : cloner une voix et la faire parler. */
object Studio {
    const val RATE = 44_100
    class Job(val title: String, val part: Float)
    /** La phrase en préparation, ou rien. */
    val job = MutableStateFlow<Job?>(null)
    val error = MutableStateFlow<String?>(null)
    /** La dernière création, à montrer sous le texte. */
    val last = MutableStateFlow<String?>(null)

    private val lock = Mutex()
    private var engine: Engine? = null
    internal var pending: Request? = null
    internal class Request(val voice: Voice, val lang: Lang, val text: String, val speed: Float, val strong: Boolean)

    /** Ne garde d'un son que les passages parlés. */
    fun listen(id: String, name: String, a: Audio): Take {
        val s = Sound.speech(Sound.resample(a.samples, a.rate, Prints.RATE), Prints.RATE)
        return Take(id, name, s.sound.size / Prints.RATE.toFloat(), s.sound, s.clean, s.clipped, if (s.sound.size < Prints.RATE * 2) "Pas assez de voix (2 secondes au moins)" else null)
    }

    /** Fabrique ou complète une voix. [step] reçoit l'avancement. */
    suspend fun clone(c: Context, old: Voice?, name: String, takes: List<Take>, step: (Float) -> Unit): Voice = lock.withLock { withContext(Dispatchers.Default) {
        // Cinq minutes de voix au plus : une lecture entière du texte proposé.
        val shares = Sound.share(takes.map { it.sound.size }, 300 * Prints.RATE)
        val pieces = takes.mapIndexed { i, t -> Sound.pieces(if (t.sound.size > shares[i]) t.sound.copyOf(shares[i]) else t.sound, Prints.RATE) }
        val total = pieces.sumOf { it.size }; var n = 0
        val fresh = Printer(File(Pack.dir(c), "empreinte.onnx")).use { p -> takes.mapIndexed { i, t -> Source(t.name, t.seconds, pieces[i].map { ensureActive(); p.print(it).toList().also { step(++n / total.toFloat()) } }) } }
        val sources = old?.sources.orEmpty() + fresh
        val v = Voice(old?.id ?: Store.newId(), name, old?.created ?: System.currentTimeMillis(), sources, Prints.blend(sources).print)
        if (old == null) {
            // Un extrait de dix secondes, pour comparer l'original et la copie.
            val best = takes.maxBy { minOf(it.seconds, 10f) * 10 + it.clean }
            val x = best.sound.copyOf(minOf(best.sound.size, Prints.RATE * 10)); val top = x.maxOf { kotlin.math.abs(it) }
            Sound.saveWav(Store.original(v.id), FloatArray(x.size) { x[it] * 0.8f / maxOf(0.05f, top) }, Prints.RATE)
        }
        Store.save(v); v
    } }

    /** Retire une source d'une voix. */
    fun without(v: Voice, s: Source) { val left = v.sources.filter { it !== s }; if (left.isNotEmpty()) Store.save(v.copy(sources = left, print = Prints.blend(left).print)) }

    /** Lance la parole, au premier plan pour qu'Android ne l'arrête pas en route. */
    fun speak(c: Context, v: Voice, lang: Lang, text: String, speed: Float, strong: Boolean) {
        error.value = null; Player.stop()
        pending = Request(v, lang, text, speed, strong); job.value = Job(lang.name, 0f)
        c.startForegroundService(Intent(c, SpeakService::class.java).setAction(SpeakService.START))
    }
    fun cancel(c: Context) { c.startService(Intent(c, SpeakService::class.java).setAction(SpeakService.STOP)) }

    internal suspend fun make(c: Context, r: Request, step: (Float) -> Unit): Clip = lock.withLock { withContext(Dispatchers.Default) {
        val e = engine ?: Engine(Pack.dir(c)).also { engine = it }
        val lines = Script.lines(r.text, r.lang)
        check(lines.isNotEmpty()) { "il n'y a rien à dire dans ce texte" }
        val print = r.voice.print.toFloatArray()
        val sizes = lines.map { it.text.length }; val total = sizes.sum().toFloat(); var done = 0
        val parts = ArrayList<FloatArray>()
        for ((i, l) in lines.withIndex()) {
            val y = e.say(l.text, print, r.lang, r.speed, r.strong) { p -> ensureActive(); step((done + sizes[i] * p) / total) }
            parts += Sound.resample(y, Engine.RATE, RATE)
            if (i < lines.lastIndex) parts += FloatArray((l.pause / r.speed * RATE).toInt())
            done += sizes[i]
        }
        val all = FloatArray(parts.sumOf { it.size }); var p = 0
        for (x in parts) { x.copyInto(all, p); p += x.size }
        val id = Store.newId()
        Sound.saveWav(Store.sound(id), all, RATE)
        Clip(id, r.voice.id, r.voice.name, r.lang.code, r.text, all.size / RATE.toFloat(), System.currentTimeMillis(), Sound.shape(all)).also { Store.save(it) }
    } }

    /** Rend la mémoire du modèle (environ un gigaoctet) quand l'appli ne s'en sert plus. */
    fun release() { App.scope.launch { lock.withLock { engine?.close(); engine = null } } }
}
