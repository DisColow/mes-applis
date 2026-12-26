package com.discolow.echo.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** Ce qu'un enregistrement a donné : une empreinte (192 nombres) par morceau de quelques secondes. */
@Serializable data class Source(val name: String, val seconds: Float, val prints: List<List<Float>>, /** Le ton de l'enregistrement (Tone.id, ou [SUNG]), ou rien pour une voix ordinaire. */ val tone: String? = null, /** La hauteur habituelle, en hertz. */ val pitch: Float = 0f)

const val SUNG = "chant"

@Serializable data class Voice(val id: String, val name: String, val created: Long, val sources: List<Source>, /** Empreinte retenue. */ val print: List<Float>)

@Serializable data class Clip(val id: String, val voice: String, val voiceName: String, val lang: String, val text: String, val seconds: Float, val created: Long, /** Forme du son, de 0 à 1, pour le dessiner. */ val shape: List<Float>, val tone: String? = null, val song: String? = null)

/** Les voix et les créations, dans la mémoire privée de l'appli. */
object Store {
    val voices = MutableStateFlow<List<Voice>>(emptyList())
    val clips = MutableStateFlow<List<Clip>>(emptyList())
    private lateinit var root: File
    private val json = Json { ignoreUnknownKeys = true }

    fun init(c: Context) {
        root = c.filesDir
        voices.value = read("voix.json"); clips.value = read<Clip>("sons.json").filter { sound(it).exists() }
    }

    private inline fun <reified T> read(name: String): List<T> =
        runCatching { json.decodeFromString<List<T>>(AtomicFile(File(root, name)).readFully().decodeToString()) }.getOrDefault(emptyList())
    private inline fun <reified T> write(name: String, x: List<T>) {
        val f = AtomicFile(File(root, name)); val o = f.startWrite()
        try { o.write(json.encodeToString(x).encodeToByteArray()); f.finishWrite(o) } catch (e: Exception) { f.failWrite(o); throw e }
    }

    fun newId() = UUID.randomUUID().toString().take(8)
    fun voice(id: String?) = voices.value.firstOrNull { it.id == id }
    /** Un court extrait de l'original, pour comparer. */
    fun original(id: String) = File(root, "voix/$id.wav").apply { parentFile?.mkdirs() }
    fun sound(c: Clip) = sound(c.id)
    fun sound(id: String) = File(root, "sons/$id.wav").apply { parentFile?.mkdirs() }

    @Synchronized fun save(v: Voice) { voices.value = if (voices.value.any { it.id == v.id }) voices.value.map { if (it.id == v.id) v else it } else listOf(v) + voices.value; write("voix.json", voices.value) }
    @Synchronized fun delete(v: Voice) { voices.value = voices.value.filter { it.id != v.id }; write("voix.json", voices.value); original(v.id).delete() }
    @Synchronized fun save(c: Clip) { clips.value = listOf(c) + clips.value; write("sons.json", clips.value) }
    @Synchronized fun delete(c: Clip) { clips.value = clips.value.filter { it.id != c.id }; write("sons.json", clips.value); sound(c).delete() }
}

/** Les réglages, et ce qui était en cours sur l'écran « Parler ». */
class Settings(c: Context) {
    private val p = c.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    var voice: String? get() = p.getString("voix", null); set(v) = p.edit().putString("voix", v).apply()
    var from: String get() = p.getString("de", "fr")!!; set(v) = p.edit().putString("de", v).apply()
    var to: String get() = p.getString("vers", "en")!!; set(v) = p.edit().putString("vers", v).apply()
    var text: String get() = p.getString("texte", "")!!; set(v) = p.edit().putString("texte", v).apply()
    var speed: Float get() = p.getFloat("vitesse", 1f); set(v) = p.edit().putFloat("vitesse", v).apply()
    /** Deux fois plus lent, un peu plus ressemblant. */
    var strong: Boolean get() = p.getBoolean("renfort", false); set(v) = p.edit().putBoolean("renfort", v).apply()
    var tone: String get() = p.getString("ton", "neutre")!!; set(v) = p.edit().putString("ton", v).apply()
    /** De 0,6 (léger) à 1,4 (fort). */
    var force: Float get() = p.getFloat("force", 1f); set(v) = p.edit().putFloat("force", v).apply()
    /** L'écran « Parler » est en mode chant. */
    var sings: Boolean get() = p.getBoolean("chante", false); set(v) = p.edit().putBoolean("chante", v).apply()
    /** Les paroles modifiées, par chanson et par langue. */
    fun lyrics(song: String, lang: String) = p.getString("paroles_${song}_$lang", null)
    fun lyrics(song: String, lang: String, text: String?) = p.edit().putString("paroles_${song}_$lang", text).apply()
    var song: String get() = p.getString("chanson", "jacques")!!; set(v) = p.edit().putString("chanson", v).apply()
    /** Les langues choisies récemment, en tête de liste. */
    var recent: List<String> get() = p.getString("recentes", "")!!.split(',').filter { it.isNotEmpty() }; set(v) = p.edit().putString("recentes", v.take(5).joinToString(",")).apply()
}
