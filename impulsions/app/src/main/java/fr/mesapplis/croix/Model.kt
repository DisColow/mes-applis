package fr.mesapplis.croix

import org.json.JSONArray
import org.json.JSONObject

/**
 * Une impulsion (classe Croix, l'ancien nom) : ce qu'on veut éviter, et surtout ce qu'on fait à la place.
 * (Un plan « si… alors… » marche bien mieux qu'un simple « ne fais pas ».)
 */
data class Croix(
    val id: Long,
    val avoid: String,
    val instead: String,
    val active: Boolean = true,
) {
    fun toJson() = JSONObject().put("id", id).put("avoid", avoid).put("instead", instead).put("active", active)

    companion object {
        fun fromJson(o: JSONObject) = Croix(
            o.getLong("id"), o.optString("avoid"), o.optString("instead"), o.optBoolean("active", true),
        )
    }
}

enum class Kind { HELD, SLIP }

/** Une ligne du carnet : « j'ai tenu bon » ou « j'ai dérapé » (et peut-être réparé). */
data class Entry(
    val id: Long,
    val time: Long,
    val kind: Kind,
    val croixId: Long? = null,
    val triggers: List<String> = emptyList(),
    val note: String = "",
    val repaired: Boolean = false,
    /** La situation en cours au moment de la note (null : aucune). */
    val situationId: Long? = null,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("time", time).put("kind", kind.name)
        .put("croix", croixId ?: -1L)
        .put("triggers", JSONArray(triggers))
        .put("note", note).put("repaired", repaired)
        .put("situation", situationId ?: -1L)

    companion object {
        fun fromJson(o: JSONObject): Entry {
            val t = o.optJSONArray("triggers") ?: JSONArray()
            return Entry(
                id = o.getLong("id"),
                time = o.getLong("time"),
                kind = runCatching { Kind.valueOf(o.getString("kind")) }.getOrDefault(Kind.HELD),
                croixId = o.optLong("croix", -1L).takeIf { it >= 0 },
                triggers = (0 until t.length()).map { t.getString(it) },
                note = o.optString("note"),
                repaired = o.optBoolean("repaired"),
                situationId = o.optLong("situation", -1L).takeIf { it >= 0 },
            )
        }
    }
}

/**
 * Une situation : un contexte où certaines impulsions reviennent (soirée entre amis, réunion, repas de famille…).
 * Pendant une situation, la plupart des rappels portent sur ses impulsions, plus souvent que d'habitude.
 * Elle s'active à la main depuis l'accueil, ou toute seule pendant ses plages horaires.
 */
data class Situation(
    val id: Long,
    val name: String,
    /** Impulsions ciblées. Liste vide : toutes les impulsions actives. */
    val croixIds: List<Long> = emptyList(),
    /** Intensive : deux à trois rappels par heure, même en dehors de la plage horaire. Sinon : deux fois plus que d'habitude. */
    val intense: Boolean = false,
    /** Plages horaires où elle s'active toute seule (vide : seulement à la main). */
    val slots: List<RiskSlot> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name)
        .put("croix", JSONArray(croixIds))
        .put("intense", intense)
        .put("slots", JSONArray(slots.map { it.encode() }))

    companion object {
        fun fromJson(o: JSONObject): Situation {
            val c = o.optJSONArray("croix") ?: JSONArray()
            val s = o.optJSONArray("slots") ?: JSONArray()
            return Situation(
                id = o.getLong("id"),
                name = o.optString("name"),
                croixIds = (0 until c.length()).map { c.getLong(it) },
                intense = o.optBoolean("intense"),
                slots = (0 until s.length()).mapNotNull { RiskSlot.decode(s.getString(it)) },
            )
        }
    }
}

/** Plage horaire d'une situation (jours de la semaine, heure de début et de fin). */
data class RiskSlot(val days: Int, val startMin: Int, val endMin: Int) {
    /** days : bit 0 = lundi … bit 6 = dimanche. */
    fun hasDay(dayOfWeek: Int) = days and (1 shl (dayOfWeek - 1)) != 0

    fun encode() = "$days;$startMin;$endMin"

    companion object {
        fun decode(s: String): RiskSlot? = s.split(";").takeIf { it.size == 3 }?.let { p ->
            val n = p.mapNotNull { it.toIntOrNull() }
            if (n.size == 3) RiskSlot(n[0], n[1], n[2]) else null
        }
        const val WEEKDAYS = 0b0011111
        const val EVERY_DAY = 0b1111111
    }
}
