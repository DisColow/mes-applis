package com.discolow.conteur.tts

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Découpe un texte en jetons, comme le modèle de voix l'a appris : des octets, réunis deux à deux dans un ordre fixé. */
class VoiceWords(json: String) {
    private val ids: Map<String, Int>
    private val ranks: Map<Pair<String, String>, Int>

    init {
        val model = Json.parseToJsonElement(json).jsonObject.getValue("model").jsonObject
        ids = model.getValue("vocab").jsonObject.mapValues { it.value.jsonPrimitive.int }
        ranks = model.getValue("merges").jsonArray.withIndex().associate { (i, m) -> m.jsonArray.let { it[0].jsonPrimitive.content to it[1].jsonPrimitive.content } to i }
    }

    fun encode(text: String): IntArray {
        val t = text.replace(SPACES, " ")
        val out = ArrayList<Int>()
        var from = 0
        for (m in CUT.findAll(t)) { piece(t.substring(from, m.range.first), out); piece(m.value, out); from = m.range.last + 1 }
        piece(t.substring(from), out)
        return out.toIntArray()
    }

    private fun piece(s: String, out: MutableList<Int>) {
        if (s.isEmpty()) return
        val p = s.toByteArray().map { BYTES[it.toInt() and 0xff].toString() }.toMutableList()
        while (p.size > 1) {
            var best = Int.MAX_VALUE; var at = -1
            for (i in 0 until p.size - 1) { val r = ranks[p[i] to p[i + 1]] ?: continue; if (r < best) { best = r; at = i } }
            if (at < 0) break
            // Toutes les paires identiques d'un coup, de gauche à droite.
            val a = p[at]; val b = p[at + 1]; var i = at
            while (i < p.size - 1) { if (p[i] == a && p[i + 1] == b) { p[i] = a + b; p.removeAt(i + 1) }; i++ }
        }
        p.mapTo(out) { ids[it] ?: 1 }
    }

    private companion object {
        val SPACES = Regex("\\s*[^\\S ]\\s*")
        val CUT = Regex("\\p{N}{1,3}| ?[^\\s\\p{L}\\p{N}]{2,}[\\r\\n/]*| +(?!\\S)")
        /** Un caractère visible par octet, comme dans GPT-2. */
        val BYTES = CharArray(256).also { t ->
            var extra = 256
            for (b in 0..255) t[b] = if (b in 33..126 || b in 161..172 || b in 174..255) b.toChar() else (extra++).toChar()
        }
    }
}
