package com.discolow.conteur.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.discolow.conteur.App
import com.discolow.conteur.ai.Packs
import com.discolow.conteur.data.Gender
import com.discolow.conteur.data.Voice
import com.discolow.conteur.text.Casting
import com.discolow.conteur.text.Tone
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/** Du son prêt à jouer. */
class Pcm(val samples: ShortArray, val rate: Int) {
    val seconds get() = samples.size / rate.toFloat()

    /** Rééchantillonne : [pitch] > 1 rend la voix plus aiguë (et plus courte). */
    fun resample(pitch: Float, to: Int): Pcm {
        val step = rate / to.toDouble() * pitch
        if (kotlin.math.abs(step - 1) < 1e-4) return Pcm(samples, to)
        val n = (samples.size / step).toInt()
        val out = ShortArray(maxOf(0, n)) { i ->
            val x = i * step; val k = x.toInt(); val f = x - k
            val a = samples[k].toInt(); val b = samples[minOf(k + 1, samples.size - 1)].toInt()
            (a + (b - a) * f).toInt().toShort()
        }
        return Pcm(out, to)
    }
}

/** Fait parler les voix hors ligne de Conteur, naturelles ou légères, ou, à défaut, celles du téléphone. */
class Speech(private val context: Context) {
    private val lock = Mutex()
    private var own: OfflineTts? = null
    private var natural: NaturalVoice? = null
    private var system: TextToSpeech? = null
    /** Temps de calcul par seconde de son, mesuré : sert à alléger, ou à prendre de l'avance, si le téléphone ne suit pas. */
    @Volatile var load = 0f; private set
    private var engine = ""

    suspend fun say(text: String, voice: Voice, lang: String, speed: Float, tone: Tone? = null): Pcm = lock.withLock {
        // Les autres voix ne savent pas jouer : on change au moins leur débit, leur hauteur et leur volume.
        val plain = if (tone == null) voice else voice.copy(pitch = voice.pitch * tone.pitch, speed = voice.speed * tone.speed)
        val best = Packs.ready(context, Packs.NATURAL); val light = Packs.ready(context, Packs.VOICES)
        val now = if (best && (App.settings.natural || !light)) "naturelles" else if (light) "légères" else "téléphone"
        if (now != engine) { engine = now; load = 0f; if (now != "naturelles") { natural?.close(); natural = null } else { own?.release(); own = null } }
        when (now) {
            "naturelles" -> try { runInterruptible(Dispatchers.Default) { speak(text, voice, speed, tone) } }
                catch (e: CancellationException) { throw e }
                // Une phrase qui échoue est dite par une autre voix plutôt que de couper la lecture.
                catch (e: Exception) { Log.w("Conteur", "voix naturelle", e); if (light) runInterruptible(Dispatchers.Default) { synthesize(text, plain, lang, speed).at(tone) } else phone(text, plain, lang, speed).at(tone) }
            "légères" -> runInterruptible(Dispatchers.Default) { synthesize(text, plain, lang, speed).at(tone) }
            else -> phone(text, plain, lang, speed).at(tone)
        }
    }

    private fun speak(text: String, voice: Voice, speed: Float, tone: Tone?): Pcm {
        val v = natural ?: NaturalVoice(Packs.dir(context, Packs.NATURAL), context.assets.open("voix-naturelles.bin").use { it.readBytes() }, context.assets.open("tons-naturels.bin").use { it.readBytes() }).also { natural = it }
        val t0 = System.nanoTime()
        val s = v.say(text, voice.id.coerceIn(0, 29), (speed * voice.speed * (tone?.speed ?: 1f) / voice.pitch).coerceIn(0.5f, 1.8f), tone) { if (Thread.interrupted()) throw InterruptedException() }
        spent(t0, s.size / NaturalVoice.RATE.toFloat())
        return Pcm(trim(s, NaturalVoice.RATE), NaturalVoice.RATE).resample(voice.pitch, RATE)
    }

    private fun Pcm.at(tone: Tone?) = if (tone == null) this else Pcm(ShortArray(samples.size) { (samples[it] * tone.volume).toInt().coerceIn(-32767, 32767).toShort() }, rate)

    private fun spent(t0: Long, seconds: Float) {
        val cost = (System.nanoTime() - t0) / 1e9f / maxOf(0.3f, seconds)
        load = if (load == 0f) cost else load * 0.7f + cost * 0.3f
    }

    private fun synthesize(text: String, voice: Voice, lang: String, speed: Float): Pcm {
        val dir = Packs.dir(context, Packs.VOICES)
        fun f(n: String) = File(dir, n).path
        val tts = own ?: OfflineTts(null, OfflineTtsConfig(OfflineTtsModelConfig(
            supertonic = OfflineTtsSupertonicModelConfig(f("duration_predictor.onnx"), f("text_encoder.onnx"), f("vector_estimator.onnx"), f("vocoder.onnx"), f("tts.json"), f("unicode_indexer.bin"), f("voix30.bin")),
            numThreads = minOf(4, maxOf(2, Runtime.getRuntime().availableProcessors() / 2))))).also { own = it }
        val steps = if (App.settings.fine && load < 0.75f) 8 else 5
        val t0 = System.nanoTime()
        // La voix est rendue plus aiguë à la lecture, ce qui la raccourcit : on la demande d'autant plus lente.
        val audio = tts.generateWithConfig(text, GenerationConfig(sid = voice.id.coerceIn(0, 29), speed = (speed * voice.speed / voice.pitch).coerceIn(0.5f, 2.5f), numSteps = steps, silenceScale = 0.2f, extra = mapOf("lang" to lang)))
        if (audio.samples.isEmpty()) throw IllegalStateException("la voix n'a rien produit")
        val pcm = Pcm(trim(audio.samples, audio.sampleRate), audio.sampleRate)
        spent(t0, audio.samples.size / audio.sampleRate.toFloat())
        return pcm.resample(voice.pitch, RATE)
    }

    /** Retire les silences du début et de la fin (les pauses sont gérées par le lecteur) et convertit en 16 bits. */
    private fun trim(s: FloatArray, rate: Int): ShortArray {
        val limit = 0.012f; val pad = rate / 25
        val a = maxOf(0, s.indexOfFirst { kotlin.math.abs(it) > limit } - pad)
        val b = minOf(s.size - 1, s.indexOfLast { kotlin.math.abs(it) > limit } + pad)
        if (b <= a) return ShortArray(rate / 10)
        return ShortArray(b - a + 1) { (s[a + it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }
    }

    // ---------- Voix du téléphone (en attendant d'avoir téléchargé les autres) ----------

    private suspend fun phone(text: String, voice: Voice, lang: String, speed: Float): Pcm {
        val tts = system ?: open().also { system = it }
        val locale = Locale.forLanguageTag(lang)
        if (tts.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) throw IllegalStateException("le téléphone n'a pas de voix pour cette langue. Télécharge les voix de Conteur dans les réglages")
        val voices = tts.voices.orEmpty().filter { it.locale.language == locale.language && !it.isNetworkConnectionRequired && "notInstalled" !in it.features }.sortedBy { it.name }
        if (voices.isNotEmpty()) tts.voice = voices[voice.id % voices.size]
        // On ne sait pas si ces voix sont masculines ou féminines : on les distingue surtout par la hauteur.
        val info = Casting.info(voice)
        val base = if (info.gender == Gender.F) 1.12f else 0.86f
        tts.setPitch((base * voice.pitch).coerceIn(0.6f, 1.6f)); tts.setSpeechRate((speed * voice.speed).coerceIn(0.4f, 2.5f))
        val out = File(context.cacheDir, "voix-tel.wav")
        val done = CompletableDeferred<Boolean>()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { done.complete(true) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { done.complete(false) }
        })
        tts.synthesizeToFile(text, Bundle(), out, "conteur")
        if (withTimeoutOrNull(30_000) { done.await() } != true) throw IllegalStateException("la voix du téléphone ne répond pas")
        return wav(out.readBytes()).resample(1f, RATE)
    }

    private suspend fun open(): TextToSpeech {
        val ready = CompletableDeferred<Int>()
        val t = TextToSpeech(context) { ready.complete(it) }
        if (withTimeoutOrNull(10_000) { ready.await() } != TextToSpeech.SUCCESS) throw IllegalStateException("pas de synthèse vocale sur ce téléphone. Télécharge les voix de Conteur dans les réglages")
        return t
    }

    suspend fun release() = lock.withLock { own?.release(); own = null; natural?.close(); natural = null; system?.shutdown(); system = null }

    companion object {
        const val RATE = 44_100

        fun wav(b: ByteArray): Pcm {
            val buf = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
            var rate = 22_050; var channels = 1; var p = 12
            while (p + 8 <= b.size) {
                val id = String(b, p, 4, Charsets.US_ASCII); val size = buf.getInt(p + 4)
                if (id == "fmt ") { channels = buf.getShort(p + 10).toInt(); rate = buf.getInt(p + 12) }
                if (id == "data") {
                    val n = minOf(if (size <= 0) Int.MAX_VALUE else size, b.size - p - 8) / 2 / channels
                    return Pcm(ShortArray(n) { buf.getShort(p + 8 + it * 2 * channels) }, rate)
                }
                p += 8 + size + (size and 1)
            }
            return Pcm(ShortArray(0), rate)
        }
    }
}
