package com.discolow.bouclier.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Un fait noté dans le carnet : tout ce qui servira si on doit signaler ou porter plainte. */
class Entry(
    var id: Long = System.currentTimeMillis(),
    var date: Long = System.currentTimeMillis(),
    var situation: String = "",
    var place: String = "",
    var who: String = "",
    var words: String = "",
    var witnesses: String = "",
    var reaction: String = "",
    var feeling: Int = -1,
    var proof: String = "",
    /** Facultatif : ce que je ressens, ce que j'en retiens (écrire aide à digérer). */
    var learned: String = "",
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("date", date); put("situation", situation); put("place", place); put("who", who)
        put("words", words); put("witnesses", witnesses); put("reaction", reaction); put("feeling", feeling); put("proof", proof); put("learned", learned)
    }

    val isEmpty get() = place.isBlank() && who.isBlank() && words.isBlank() && witnesses.isBlank() && reaction.isBlank() && proof.isBlank() && learned.isBlank()

    /** Le fait en texte, pour l'envoyer ou l'imprimer. */
    fun toText(): String = buildString {
        appendLine(formatDate(date))
        if (situation.isNotBlank()) appendLine("Situation : ${Cards.situations.firstOrNull { it.id == situation }?.name ?: situation}")
        if (place.isNotBlank()) appendLine("Lieu : $place")
        if (who.isNotBlank()) appendLine("Personne(s) : $who")
        if (words.isNotBlank()) appendLine("Ce qui s'est passé (mots exacts) : $words")
        if (witnesses.isNotBlank()) appendLine("Témoins : $witnesses")
        if (reaction.isNotBlank()) appendLine("Ma réaction : $reaction")
        if (feeling >= 0) appendLine("Impact sur moi : $feeling / 10")
        if (proof.isNotBlank()) appendLine("Preuves : $proof")
        if (learned.isNotBlank()) appendLine("Ce que j'en retiens : $learned")
    }.trimEnd()

    companion object {
        fun fromJson(o: JSONObject) = Entry(
            o.optLong("id"), o.optLong("date"), o.optString("situation"), o.optString("place"), o.optString("who"),
            o.optString("words"), o.optString("witnesses"), o.optString("reaction"), o.optInt("feeling", -1), o.optString("proof"), o.optString("learned"),
        )

        fun formatDate(t: Long): String = SimpleDateFormat("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRANCE).format(Date(t))
            .replaceFirstChar { it.uppercase() }

        fun parse(json: String): List<Entry> = try {
            val a = JSONArray(json)
            (0 until a.length()).map { fromJson(a.getJSONObject(it)) }.sortedByDescending { it.date }
        } catch (_: Exception) { emptyList() }

        fun serialize(list: List<Entry>) = JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()

        /** Tout le carnet en texte (du plus ancien au plus récent), pour un signalement. */
        fun report(list: List<Entry>): String = buildString {
            appendLine("Carnet des faits — ${list.size} fait(s) noté(s)")
            appendLine()
            list.sortedBy { it.date }.forEachIndexed { i, e ->
                appendLine("${i + 1}. ${e.toText()}")
                appendLine()
            }
        }.trimEnd()
    }
}
