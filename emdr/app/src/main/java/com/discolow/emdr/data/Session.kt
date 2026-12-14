package com.discolow.emdr.data

import org.json.JSONArray
import org.json.JSONObject

/** Une série de mouvements dans une séance, et ce que la personne a remarqué juste après. */
class SetNote(
    val phase: String,          // Phases.DESENSITIZATION, INSTALLATION, BODY_SCAN
    var note: String = "",
    var sud: Int = -1,          // perturbation 0–10 si elle a été mesurée après cette série
    var voc: Int = -1,          // validité de la croyance positive 1–7 si mesurée
) {
    fun toJson(): JSONObject = JSONObject().put("phase", phase).put("note", note).put("sud", sud).put("voc", voc)

    companion object {
        fun fromJson(o: JSONObject) = SetNote(o.optString("phase"), o.optString("note"), o.optInt("sud", -1), o.optInt("voc", -1))
    }
}

/** Une séance du protocole, de l'évaluation de la cible jusqu'à la clôture. */
class Session(
    var id: Long = System.currentTimeMillis(),
    var start: Long = id,
    var end: Long = 0,
    var title: String = "",          // le souvenir, en quelques mots
    var image: String = "",          // l'image qui représente le pire moment
    var negative: String = "",       // croyance négative (« Je suis impuissant(e) »)
    var positive: String = "",       // croyance positive souhaitée
    var vocStart: Int = -1,          // 1–7
    val emotions: MutableList<String> = mutableListOf(),
    var sudStart: Int = -1,          // 0–10
    var body: String = "",           // où dans le corps
    val sets: MutableList<SetNote> = mutableListOf(),
    var sudEnd: Int = -1,
    var vocEnd: Int = -1,
    var bodyClear: Boolean? = null,
    var note: String = "",
    var status: String = Phases.STATUS_UNFINISHED,
) {
    fun setsIn(phase: String) = sets.count { it.phase == phase }

    /** Dernière perturbation mesurée (ou celle du départ). */
    val lastSud: Int get() = sets.lastOrNull { it.sud >= 0 }?.sud ?: sudStart

    /** Dernière validité mesurée pour la croyance positive (ou celle du départ). */
    val lastVoc: Int get() = sets.lastOrNull { it.voc >= 0 }?.voc ?: vocStart

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("start", start).put("end", end)
        .put("title", title).put("image", image).put("negative", negative).put("positive", positive)
        .put("vocStart", vocStart).put("emotions", JSONArray(emotions)).put("sudStart", sudStart).put("body", body)
        .put("sets", JSONArray().apply { sets.forEach { put(it.toJson()) } })
        .put("sudEnd", sudEnd).put("vocEnd", vocEnd)
        .put("bodyClear", if (bodyClear == null) JSONObject.NULL else bodyClear)
        .put("note", note).put("status", status)

    /** Nouvelle séance sur le même souvenir (réévaluation / retravail). */
    fun again() = Session(
        title = title, image = image, negative = negative, positive = positive, body = body,
        emotions = emotions.toMutableList(),
    )

    companion object {
        fun fromJson(o: JSONObject): Session {
            val s = Session(
                id = o.optLong("id"), start = o.optLong("start"), end = o.optLong("end"),
                title = o.optString("title"), image = o.optString("image"),
                negative = o.optString("negative"), positive = o.optString("positive"),
                vocStart = o.optInt("vocStart", -1), sudStart = o.optInt("sudStart", -1), body = o.optString("body"),
                sudEnd = o.optInt("sudEnd", -1), vocEnd = o.optInt("vocEnd", -1),
                bodyClear = if (o.isNull("bodyClear") || !o.has("bodyClear")) null else o.optBoolean("bodyClear"),
                note = o.optString("note"), status = o.optString("status", Phases.STATUS_UNFINISHED),
            )
            o.optJSONArray("emotions")?.let { a -> for (i in 0 until a.length()) s.emotions.add(a.getString(i)) }
            o.optJSONArray("sets")?.let { a -> for (i in 0 until a.length()) s.sets.add(SetNote.fromJson(a.getJSONObject(i))) }
            return s
        }

        fun listFromJson(json: String): MutableList<Session> {
            val a = runCatching { JSONArray(json) }.getOrElse { JSONArray() }
            return (0 until a.length()).mapNotNull { runCatching { fromJson(a.getJSONObject(it)) }.getOrNull() }.toMutableList()
        }

        fun listToJson(list: List<Session>): String = JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()
    }
}

/** Le carnet : les séances enregistrées, la plus récente en premier. */
class Journal(private val settings: Settings) {
    fun all(): List<Session> = Session.listFromJson(settings.journalJson).sortedByDescending { it.start }

    fun save(s: Session) {
        val list = Session.listFromJson(settings.journalJson)
        list.removeAll { it.id == s.id }
        list.add(s)
        settings.journalJson = Session.listToJson(list)
    }

    fun delete(id: Long) {
        val list = Session.listFromJson(settings.journalJson)
        list.removeAll { it.id == id }
        settings.journalJson = Session.listToJson(list)
    }
}
