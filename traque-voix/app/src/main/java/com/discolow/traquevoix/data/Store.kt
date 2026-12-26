package com.discolow.traquevoix.data

import android.content.Context
import android.util.AtomicFile
import com.discolow.traquevoix.ia.Models
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.ByteBuffer
import java.util.Base64
import java.util.UUID

/** Une empreinte de voix, écrite de façon compacte : une longue vidéo en contient des centaines. */
object PrintFormat : KSerializer<FloatArray> {
    override val descriptor = PrimitiveSerialDescriptor("empreinte", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: FloatArray) { val b = ByteBuffer.allocate(value.size * 2); for (v in value) b.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort()); encoder.encodeString(Base64.getEncoder().encodeToString(b.array())) }
    override fun deserialize(decoder: Decoder): FloatArray { val b = ByteBuffer.wrap(Base64.getDecoder().decode(decoder.decodeString())); return FloatArray(b.remaining() / 2) { b.getShort() / 32767f } }
}

/** Un extrait où l'on a désigné la personne, ou une voix confirmée pendant une traque ([learned]). */
@Serializable class Sample(val id: String, val name: String, val seconds: Float, @Serializable(PrintFormat::class) val print: FloatArray, val learned: Boolean = false)
@Serializable data class Person(val id: String, val name: String, val created: Long, val samples: List<Sample>)

@Serializable class Group(@Serializable(PrintFormat::class) val print: FloatArray, val seconds: Float)
@Serializable class Turn(val start: Float, val end: Float, val voice: Int, @Serializable(PrintFormat::class) val print: FloatArray, val shared: Float) { val seconds get() = end - start }

@Serializable data class Media(val id: String, val uri: String, val name: String, val done: Boolean = false, val error: String? = null, val seconds: Float = 0f, val shape: List<Float> = emptyList(),
    val voices: List<Group> = emptyList(), val turns: List<Turn> = emptyList(), /** Ce que l'on a décidé à la main, passage par passage. */ val choices: Map<Int, Boolean> = emptyMap())
@Serializable data class Result(val seconds: Float, val count: Int, val shape: List<Float>, val file: String, val key: Int)
@Serializable data class Hunt(val id: String, val name: String, val person: String, val created: Long, val medias: List<Media>,
    /** Ressemblance à partir de laquelle un passage est retenu tout seul. */ val strict: Float = 0.5f, val gap: Float = 0.5f, val even: Boolean = true, val wav: Boolean = false, val result: Result? = null)

enum class Level { YES, MAYBE, NO }
class Judged(val index: Int, val turn: Turn, val score: Float, val level: Level, val chosen: Boolean)

object Judge {
    /** Entre [Hunt.strict] et cette marge en dessous, l'appli demande. */
    const val DOUBT = 0.2f

    /** La ressemblance d'un passage tient compte de sa voix entière (plus fiable) et du passage lui-même. */
    fun judge(h: Hunt, m: Media, p: Person?): List<Judged> {
        fun near(e: FloatArray) = p?.samples?.maxOfOrNull { Models.likeness(it.print, e) } ?: 0f
        val whole = m.voices.map { near(it.print) }
        return m.turns.mapIndexed { i, t ->
            val s = 0.6f * (whole.getOrNull(t.voice) ?: 0f) + 0.4f * near(t.print); val c = m.choices[i]
            Judged(i, t, s, when { c == true -> Level.YES; c == false -> Level.NO; s >= h.strict -> Level.YES; s >= h.strict - DOUBT -> Level.MAYBE; else -> Level.NO }, c != null)
        }
    }

    /** Change dès que le contenu du fichier final doit changer. */
    fun key(h: Hunt, p: Person?): Int = listOf(h.gap, h.even, h.wav, h.medias.map { m -> m.id to judge(h, m, p).filter { it.level == Level.YES }.map { it.index } }).hashCode()
}

/** Les personnes suivies et les traques, dans la mémoire privée de l'appli. */
object Store {
    val people = MutableStateFlow<List<Person>>(emptyList())
    val hunts = MutableStateFlow<List<Hunt>>(emptyList())
    private lateinit var root: File; private lateinit var cache: File
    private val json = Json { ignoreUnknownKeys = true }

    fun init(c: Context) {
        root = c.filesDir; cache = c.cacheDir
        people.value = read<List<Person>>(File(root, "personnes.json")) ?: emptyList()
        hunts.value = File(root, "traques").listFiles().orEmpty().mapNotNull { read<Hunt>(File(it, "traque.json")) }.sortedByDescending { it.created }
        File(cache, "extraits").deleteRecursively()
    }

    private inline fun <reified T> read(f: File): T? = runCatching { json.decodeFromString<T>(AtomicFile(f).readFully().decodeToString()) }.getOrNull()
    private inline fun <reified T> write(f: File, x: T) { f.parentFile?.mkdirs(); val a = AtomicFile(f); val o = a.startWrite(); try { o.write(json.encodeToString(x).encodeToByteArray()); a.finishWrite(o) } catch (e: Exception) { a.failWrite(o); throw e } }

    fun newId() = UUID.randomUUID().toString().take(8)
    fun temp(name: String) = File(cache, name).apply { parentFile?.mkdirs() }
    fun clip(s: Sample) = File(root, "extraits/${s.id}.wav").apply { parentFile?.mkdirs() }
    /** La voix isolée d'un fichier, à 44 100 Hz. */
    fun vocals(h: String, m: String) = File(root, "traques/$h/$m.pcm").apply { parentFile?.mkdirs() }
    fun result(h: Hunt, r: Result) = File(root, "traques/${h.id}/${r.file}")
    fun folder(h: String) = File(root, "traques/$h").apply { mkdirs() }
    fun weight(h: Hunt) = folder(h.id).walk().filter { it.isFile }.sumOf { it.length() }

    fun person(id: String?) = people.value.firstOrNull { it.id == id }
    fun hunt(id: String?) = hunts.value.firstOrNull { it.id == id }

    @Synchronized fun save(p: Person) { people.value = if (people.value.any { it.id == p.id }) people.value.map { if (it.id == p.id) p else it } else listOf(p) + people.value; write(File(root, "personnes.json"), people.value) }
    @Synchronized fun delete(p: Person) { people.value = people.value.filter { it.id != p.id }; write(File(root, "personnes.json"), people.value); p.samples.forEach { clip(it).delete() } }
    @Synchronized fun add(h: Hunt) { hunts.value = listOf(h) + hunts.value; write(File(folder(h.id), "traque.json"), h) }
    /** Modifie une traque telle qu'elle est maintenant : l'analyse et l'écran peuvent y toucher en même temps. */
    @Synchronized fun edit(id: String, change: (Hunt) -> Hunt) { val h = hunt(id)?.let(change) ?: return; hunts.value = hunts.value.map { if (it.id == id) h else it }; write(File(folder(id), "traque.json"), h) }
    fun edit(id: String, media: String, change: (Media) -> Media) = edit(id) { h -> h.copy(medias = h.medias.map { if (it.id == media) change(it) else it }) }
    @Synchronized fun delete(h: Hunt) { hunts.value = hunts.value.filter { it.id != h.id }; File(root, "traques/${h.id}").deleteRecursively() }
}
