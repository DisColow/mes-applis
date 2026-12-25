package com.discolow.conteur.tts

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.discolow.conteur.App
import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/** Lit un livre à voix haute : prépare les phrases d'avance pendant que les précédentes sont dites. */
object Player {
    data class State(
        val book: String? = null, val index: Int = 0, val count: Int = 0, val chunk: Chunk? = null,
        val playing: Boolean = false,
        /** La phrase suivante n'est pas encore prête. */
        val waiting: Boolean = false,
        val error: String? = null,
        /** Heure d'arrêt automatique (0 = aucune, -1 = à la fin de la page). */
        val sleepAt: Long = 0,
    )

    private val state_ = MutableStateFlow(State())
    val state: StateFlow<State> get() = state_
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var context: Context
    private lateinit var speech: Speech
    private var job: Job? = null
    @Volatile private var chunks: List<Chunk> = emptyList()
    private var focus: AudioFocusRequest? = null
    /** Pause imposée par un appel ou une autre appli : on reprendra tout seul. */
    private var resumeLater = false

    fun init(c: Context) { if (!::context.isInitialized) { context = c.applicationContext; speech = Speech(context) } }

    /** Ouvre un livre à la dernière position, sans lancer la lecture. */
    fun open(book: Book) {
        if (state_.value.book == book.id && state_.value.playing) return
        chunks = Script.chunks(book, App.settings.oneVoice)
        val pos = App.settings.position(book.id)
        val i = if (pos == null) 0 else find(pos.first, pos.second, pos.third)
        state_.value = State(book.id, i, chunks.size, chunks.getOrNull(i), sleepAt = state_.value.sleepAt)
    }

    private fun find(page: String, para: Int, at: Int): Int =
        chunks.indexOfFirst { it.page == page && it.para == para && it.to > at }.takeIf { it >= 0 } ?: chunks.indexOfFirst { it.page == page }.coerceAtLeast(0)

    /** Le texte ou les voix ont changé : on garde sa place dans la nouvelle version. */
    fun refresh(book: Book) {
        val s = state_.value
        if (s.book != book.id) return
        val c = s.chunk
        val fresh = Script.chunks(book, App.settings.oneVoice)
        if (fresh == chunks) return
        val old = chunks
        chunks = fresh
        val i = if (c == null) 0 else find(c.page, c.para, c.from)
        // L'IA a changé des voix plus loin dans le livre : on ne coupe pas la phrase en cours.
        if (Script.sameAround(old, fresh, s.index, i)) return
        state_.update { it.copy(index = i, count = fresh.size, chunk = fresh.getOrNull(i)) }
        if (s.playing) launch(i)
    }

    fun toggle() { if (state_.value.playing) pause() else play() }

    fun play() {
        val s = state_.value
        if (s.book == null || chunks.isEmpty()) return
        if (!requestFocus()) { state_.update { it.copy(error = "Une autre appli utilise le son.") }; return }
        launch(if (s.index >= chunks.size - 1 && s.chunk == null) 0 else s.index)
    }

    fun playAt(page: String, para: Int, at: Int) {
        val i = find(page, para, at)
        if (requestFocus()) launch(i)
    }

    fun pause(later: Boolean = false) {
        resumeLater = later && state_.value.playing
        job?.cancel(); job = null
        state_.update { it.copy(playing = false, waiting = false) }
        if (!later) { focus?.let { audio().abandonAudioFocusRequest(it) }; focus = null }
        PlayerService.refresh(context)
    }

    fun close() { pause(); state_.value = State(); PlayerService.stop(context); scope.launch { speech.release() } }

    fun step(n: Int) = go((state_.value.index + n).coerceIn(0, maxOf(0, chunks.size - 1)))

    /** Page suivante ou précédente. */
    fun page(n: Int) {
        val pages = chunks.map { it.page }.distinct()
        val now = pages.indexOf(state_.value.chunk?.page)
        val target = pages.getOrNull(now + n) ?: return
        go(chunks.indexOfFirst { it.page == target })
    }

    private fun go(i: Int) {
        if (chunks.isEmpty()) return
        if (state_.value.playing) launch(i) else { state_.update { it.copy(index = i, chunk = chunks[i]) }; remember(chunks[i]) }
    }

    fun sleep(minutes: Int) = state_.update { it.copy(sleepAt = when { minutes == 0 -> 0; minutes < 0 -> -1; else -> System.currentTimeMillis() + minutes * 60_000L }) }

    private fun remember(c: Chunk) { state_.value.book?.let { App.settings.position(it, c.page, c.para, c.from) } }

    private class Ready(val index: Int, val chunk: Chunk, val pcm: Pcm?, val error: String? = null)

    private fun launch(from: Int) {
        val before = job
        before?.cancel()
        state_.update { it.copy(playing = true, waiting = true, error = null, index = from, chunk = chunks.getOrNull(from)) }
        PlayerService.start(context)
        job = scope.launch {
            before?.join()
            val list = chunks
            val book = Library.get(state_.value.book) ?: return@launch
            val queue = Channel<Ready>(Script.AHEAD)
            // Son prêt et pas encore dit, en millisecondes.
            val lead = AtomicLong()
            val maker = launch {
                for (i in from until list.size) {
                    // Les voix ont pu être affinées depuis le début de l'écoute.
                    val c = chunks.takeIf { it.size == list.size }?.get(i) ?: list[i]
                    val b = Library.get(book.id) ?: book
                    val text = Spoken.of(c.text, b.lang)
                    val r = if (text.isEmpty()) Ready(i, c, null) else try {
                        val v = if (App.settings.oneVoice) b.narrator ?: Casting.NARRATOR else Script.voice(b, c)
                        Ready(i, c, speech.say(text, v, b.lang, App.settings.speed, c.tone.takeIf { App.settings.act }))
                    } catch (e: CancellationException) { throw e } catch (e: Throwable) { Ready(i, c, null, e.message ?: "$e") }
                    lead.addAndGet(((r.pcm?.seconds ?: 0f) * 1000).toLong())
                    queue.send(r)
                    if (r.error != null) break
                }
                queue.close()
            }
            // Voix plus lentes que la lecture : mieux vaut une longue pause de temps en temps qu'une à chaque phrase.
            suspend fun gather() { while (maker.isActive && speech.load > 0.9f && lead.get() < 20_000) delay(100) }
            val track = track()
            try {
                track.play()
                gather()
                for (r in queue) {
                    val c = r.chunk
                    lead.addAndGet(-((r.pcm?.seconds ?: 0f) * 1000).toLong())
                    if (r.error != null) { withContext(NonCancellable) { fail(r.error) }; break }
                    state_.update { it.copy(index = r.index, chunk = c, waiting = false) }
                    remember(c)
                    PlayerService.refresh(context)
                    r.pcm?.let { write(track, it.samples) }
                    write(track, ShortArray((c.pause / App.settings.speed * Speech.RATE / 1000).toInt()))
                    val s = state_.value.sleepAt
                    val pageEnds = list.getOrNull(r.index + 1)?.page != c.page
                    if (s > 0 && System.currentTimeMillis() > s || s < 0 && pageEnds) { state_.update { it.copy(sleepAt = 0) }; stopHere(r.index + 1, list); break }
                    if (r.index == list.lastIndex) { stopHere(0, list); break }
                    if (queue.isEmpty) { state_.update { it.copy(waiting = true) }; gather() }
                }
            } finally {
                maker.cancel()
                runCatching { track.pause(); track.flush() }
                track.release()
            }
        }
    }

    private fun stopHere(next: Int, list: List<Chunk>) {
        val c = list.getOrNull(next)
        if (c != null) remember(c)
        state_.update { it.copy(playing = false, waiting = false, index = next.coerceAtMost(maxOf(0, list.size - 1)), chunk = c) }
        focus?.let { audio().abandonAudioFocusRequest(it) }; focus = null
        PlayerService.refresh(context)
    }

    private fun fail(m: String) { state_.update { it.copy(playing = false, waiting = false, error = "Lecture impossible : $m.") }; PlayerService.refresh(context) }

    private suspend fun write(t: AudioTrack, s: ShortArray) {
        var i = 0
        while (i < s.size) {
            currentCoroutineContext().ensureActive()
            val n = runInterruptible { t.write(s, i, minOf(RATE_SLICE, s.size - i)) }
            if (n <= 0) throw IllegalStateException("sortie audio coupée")
            i += n
        }
    }

    private const val RATE_SLICE = Speech.RATE / 20
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()

    private fun track() = AudioTrack.Builder().setAudioAttributes(attributes)
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Speech.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(maxOf(AudioTrack.getMinBufferSize(Speech.RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2, Speech.RATE / 2))
        .setTransferMode(AudioTrack.MODE_STREAM).build()

    private fun audio() = context.getSystemService(AudioManager::class.java)

    private fun requestFocus(): Boolean {
        if (focus != null) return true
        val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_GAIN -> if (resumeLater) { resumeLater = false; play() }
                    AudioManager.AUDIOFOCUS_LOSS -> pause()
                    else -> pause(later = true)
                }
            }.build()
        if (audio().requestAudioFocus(r) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        focus = r
        return true
    }

    private var sample: Job? = null
    /** Fait entendre une voix. */
    fun preview(voice: Voice, lang: String, text: String, onError: (String) -> Unit) {
        if (state_.value.playing) pause()
        sample?.cancel()
        sample = scope.launch {
            try {
                val pcm = speech.say(Spoken.of(text, lang), voice, lang, App.settings.speed)
                val t = track()
                try { t.play(); write(t, pcm.samples); write(t, ShortArray(Speech.RATE / 3)) } finally { runCatching { t.pause(); t.flush() }; t.release() }
            } catch (e: CancellationException) { throw e } catch (e: Throwable) { withContext(Dispatchers.Main) { onError(e.message ?: "$e") } }
        }
    }
}
