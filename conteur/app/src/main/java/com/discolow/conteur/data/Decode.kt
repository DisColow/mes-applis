package com.discolow.conteur.data

import com.discolow.conteur.text.OcrLine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Un mot tel que l'OCR l'a lu, avec sa confiance (de 0 à 1). */
@Serializable data class RawWord(val t: String, val c: Float)

/** Un échange avec l'IA. [top], [bottom] : la bande de l'image qui lui a été montrée (de 0 à 1), si elle en a vu une. */
@Serializable data class Exchange(val step: String, val prompt: String, val answer: String?, val top: Float? = null, val bottom: Float? = null)

/**
 * Tout ce qui a servi à déchiffrer une page. Rangé à côté de sa photo : « x.jpg » (la photo), « x.plat.jpg » (l'image donnée à
 * lire) et « x.json » (le texte brut et les échanges avec l'IA).
 */
@Serializable data class Decode(val engine: String, val lines: List<List<RawWord>> = emptyList(), val asks: List<Exchange> = emptyList()) {
    companion object {
        const val PADDLE = "PaddleOCR (PP-OCRv5)"
        const val MLKIT = "ML Kit"
        const val LOOK = "Lecture de la photo"
        const val TYPED = "Texte du PDF"
        private val json = Json { ignoreUnknownKeys = true }

        fun base(image: String) = image.substringBefore('.')
        fun flat(dir: File, image: String) = File(dir, base(image) + ".plat.jpg")
        private fun file(dir: File, image: String) = File(dir, base(image) + ".json")
        fun raw(lines: List<OcrLine>) = lines.map { l -> l.words.map { RawWord(it.text, it.conf) } }

        @Synchronized fun load(dir: File, image: String): Decode? = runCatching { json.decodeFromString<Decode>(file(dir, image).readText()) }.getOrNull()
        @Synchronized fun save(dir: File, image: String, d: Decode) { runCatching { file(dir, image).writeText(json.encodeToString(serializer(), d)) } }
        /** Ajoute des échanges ; ceux d'un passage précédent aux mêmes étapes sont remplacés. */
        @Synchronized fun add(dir: File, image: String, asks: List<Exchange>) {
            val d = load(dir, image) ?: Decode("")
            val steps = asks.map { it.step }.toSet()
            save(dir, image, d.copy(asks = d.asks.filter { it.step !in steps } + asks))
        }
        /** Oublie les échanges avec l'IA. */
        @Synchronized fun forget(dir: File, image: String) { load(dir, image)?.takeIf { it.asks.isNotEmpty() }?.let { save(dir, image, it.copy(asks = emptyList())) } }

        /** Retrouve comment des pages ont été lues : les versions avant la 2.3 ne le notaient pas. */
        fun identify(dir: File, s: Session): Session {
            val seen = s.pages.filter { !it.exact }
            if (seen.isEmpty()) return s
            val some = seen.take(6).map { p -> p.image?.let { load(dir, it) } }
            // Avant la 2.0, rien n'était gardé et ML Kit lisait tout.
            val engine = some.firstNotNullOfOrNull { d -> d?.engine?.takeIf { it.isNotEmpty() } } ?: MLKIT
            return s.copy(engine = engine, method = if (!s.aiDone) Method.OCR else if (some.any { d -> d?.asks.orEmpty().any { it.step == LOOK } }) Method.EYES else Method.TEXT)
        }

        fun delete(dir: File, image: String) { File(dir, image).delete(); flat(dir, image).delete(); file(dir, image).delete() }

        /** Efface les fichiers de [prefix] qui ne vont avec aucune des photos [keep]. */
        fun sweep(dir: File, prefix: String, keep: Collection<String>) {
            val bases = keep.map(::base).toSet()
            dir.listFiles { f -> f.name.startsWith("$prefix-") && base(f.name) !in bases }?.forEach { it.delete() }
        }
    }
}
