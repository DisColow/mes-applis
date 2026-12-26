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
class Take(val id: String, val name: String, val seconds: Float, /** De la voix seule, à 16 000 Hz. */ val sound: FloatArray, val clean: Float, val clipped: Boolean, /** Le ton lu : Tone.id, SUNG, ou rien. */ val tone: String? = null, val pitch: Float = 0f, val error: String? = null, val loading: Boolean = false)

/** La même source, rangée sous un autre ton. */
fun Take.on(tone: String?) = Take(id, name, seconds, sound, clean, clipped, tone, pitch, error, loading)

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
    internal class Request(val voice: Voice, val lang: Lang, val text: String, val speed: Float, val strong: Boolean, val tone: Tone, val force: Float, val song: Song?)

    /** Ne garde d'un son que les passages parlés. */
    fun listen(id: String, name: String, a: Audio, tone: String? = null): Take {
        val s = Sound.speech(Sound.resample(a.samples, a.rate, Prints.RATE), Prints.RATE)
        return Take(id, name, s.sound.size / Prints.RATE.toFloat(), s.sound, s.clean, s.clipped, tone, Pitch.usual(Pitch.track(s.sound.copyOf(minOf(s.sound.size, 40 * Prints.RATE)), Prints.RATE)), if (s.sound.size < Prints.RATE * 2) "Pas assez de voix (2 secondes au moins)" else null)
    }

    /** Fabrique ou complète une voix. [step] reçoit l'avancement. */
    suspend fun clone(c: Context, old: Voice?, name: String, takes: List<Take>, step: (Float) -> Unit): Voice = lock.withLock { withContext(Dispatchers.Default) {
        // Cinq minutes de voix ordinaire au plus, et une minute de chaque ton : c'est assez pour une empreinte.
        val shares = IntArray(takes.size)
        for ((tone, group) in takes.indices.groupBy { takes[it].tone }) Sound.share(group.map { takes[it].sound.size }, (if (tone == null) 300 else 60) * Prints.RATE).forEachIndexed { k, n -> shares[group[k]] = n }
        val pieces = takes.mapIndexed { i, t -> Sound.pieces(if (t.sound.size > shares[i]) t.sound.copyOf(shares[i]) else t.sound, Prints.RATE) }
        val total = pieces.sumOf { it.size }; var n = 0
        val fresh = Printer(File(Pack.dir(c), "empreinte.onnx")).use { p -> takes.mapIndexed { i, t -> Source(t.name, t.seconds, pieces[i].map { ensureActive(); p.print(it).toList().also { step(++n / total.toFloat()) } }, t.tone, t.pitch) } }
        val sources = old?.sources.orEmpty() + fresh
        val v = Voice(old?.id ?: Store.newId(), name, old?.created ?: System.currentTimeMillis(), sources, voiceOf(sources))
        if (old == null) {
            // Un extrait de dix secondes, pour comparer l'original et la copie.
            val best = (takes.filter { it.tone == null }.ifEmpty { takes }).maxBy { minOf(it.seconds, 10f) * 10 + it.clean }
            val x = best.sound.copyOf(minOf(best.sound.size, Prints.RATE * 10)); val top = x.maxOf { kotlin.math.abs(it) }
            Sound.saveWav(Store.original(v.id), FloatArray(x.size) { x[it] * 0.8f / maxOf(0.05f, top) }, Prints.RATE)
        }
        Store.save(v); v
    } }

    /** L'empreinte ordinaire de la voix : les passages joués ou chantés n'y entrent que s'il n'y a rien d'autre. */
    private fun voiceOf(s: List<Source>) = Prints.blend(s.filter { it.tone == null && it.prints.isNotEmpty() }.ifEmpty { s }).print

    /** Retire une source d'une voix. */
    fun without(v: Voice, s: Source) { val left = v.sources.filter { it !== s }; if (left.isNotEmpty()) Store.save(v.copy(sources = left, print = voiceOf(left))) }

    /** Lance la parole, au premier plan pour qu'Android ne l'arrête pas en route. */
    fun speak(c: Context, v: Voice, lang: Lang, text: String, speed: Float, strong: Boolean, tone: Tone = Tone.PLAIN, force: Float = 1f, song: Song? = null) {
        error.value = null; Player.stop()
        pending = Request(v, lang, text, speed, strong, tone, force, song); job.value = Job(lang.name, 0f)
        c.startForegroundService(Intent(c, SpeakService::class.java).setAction(SpeakService.START))
    }
    fun cancel(c: Context) { c.startService(Intent(c, SpeakService::class.java).setAction(SpeakService.STOP)) }

    internal suspend fun make(c: Context, r: Request, step: (Float) -> Unit): Clip = lock.withLock { withContext(Dispatchers.Default) {
        if (engine == null) Pack.dress(c)
        val e = engine ?: Engine(Pack.dir(c)).also { engine = it }
        val tones = Tones(c.assets.open("tons.bin"))
        if (r.song != null) return@withContext sing(e, tones, r, r.song) { ensureActive(); step(it) }
        val lines = Script.lines(r.text, r.lang)
        check(lines.isNotEmpty()) { "il n'y a rien à dire dans ce texte" }
        val mood = tones.mood(r.tone, r.voice.print, Tones.own(r.voice.sources, r.tone.id, r.voice.print), r.force)
        val sizes = lines.map { it.text.length }; val total = sizes.sum().toFloat(); var done = 0
        val parts = ArrayList<FloatArray>()
        for ((i, l) in lines.withIndex()) {
            val y = e.say(l.text, mood, r.lang, r.speed, r.strong) { p -> ensureActive(); step((done + sizes[i] * p) / total) }
            parts += Sound.resample(y, Engine.RATE, RATE)
            if (i < lines.lastIndex) parts += FloatArray((l.pause / r.speed * RATE).toInt())
            done += sizes[i]
        }
        val all = FloatArray(parts.sumOf { it.size }); var p = 0
        for (x in parts) { x.copyInto(all, p); p += x.size }
        keep(r, all)
    } }

    private fun keep(r: Request, all: FloatArray): Clip {
        val id = Store.newId()
        Sound.saveWav(Store.sound(id), all, RATE)
        return Clip(id, r.voice.id, r.voice.name, r.lang.code, r.text, all.size / RATE.toFloat(), System.currentTimeMillis(), Sound.shape(all), r.tone.id.takeIf { r.tone != Tone.PLAIN && r.song == null }, r.song?.name).also { Store.save(it) }
    }

    /** Fait chanter : chaque ligne est dite, puis posée sur ses notes. */
    private fun sing(e: Engine, tones: Tones, r: Request, song: Song, step: (Float) -> Unit): Clip {
        val verses = song.verses(r.lang.code, r.text); check(verses.isNotEmpty()) { "il n'y a pas de paroles" }
        val mood = tones.mood(Tone.PLAIN, r.voice.print, Tones.own(r.voice.sources, SUNG, r.voice.print))
        val said = verses.mapIndexed { i, v -> e.say(Script.lines(v.text, r.lang).joinToString(" ") { it.text }, mood, r.lang, 0.95f, r.strong) { p -> step((i + p) / verses.size) } }
        val spoken = said.map { Pitch.usual(Pitch.track(it, Engine.RATE)) }.filter { it > 0 }.sorted().let { if (it.isEmpty()) 150f else it[it.size / 2] }
        val sung = r.voice.sources.filter { it.tone == SUNG && it.pitch > 0 }.map { it.pitch }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }
        val base = Singer.key(verses, spoken, sung); val beat = song.beat / r.speed
        val all = Singer.join(said.mapIndexed { i, y -> Singer.sing(y, Engine.RATE, verses[i].takes, verses[i].notes, base, beat) }, verses, beat, Engine.RATE)
        return keep(r, Sound.resample(all, Engine.RATE, RATE))
    }

    /** Rend la mémoire du modèle (environ un gigaoctet) quand l'appli ne s'en sert plus. */
    fun release() { App.scope.launch { lock.withLock { engine?.close(); engine = null } } }
}
