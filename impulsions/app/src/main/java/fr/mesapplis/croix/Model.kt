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
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("time", time).put("kind", kind.name)
        .put("croix", croixId ?: -1L)
        .put("triggers", JSONArray(triggers))
        .put("note", note).put("repaired", repaired)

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
            )
        }
    }
}

/** Plage horaire où les rappels sont plus fréquents (repas avec les collègues, soirées…). */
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
