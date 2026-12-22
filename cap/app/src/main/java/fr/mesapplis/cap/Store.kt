package fr.mesapplis.cap

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class Theme(val label: String) { AUTO("Selon l'heure"), LIGHT("Clair"), DARK("Sombre") }

data class Prefs(
    val travel: Travel = Travel.CAR,
    val noTolls: Boolean = false,
    val noHighways: Boolean = false,
    val noFerries: Boolean = false,
    val voice: Boolean = true,
    val beepSpeeding: Boolean = true,
    val margin: Int = 5,
    val possibleRight: Boolean = false,
    val theme: Theme = Theme.AUTO,
    val showPois: Boolean = true,
    val showSigns: Boolean = true,
    val modes: Map<Kind, Mode> = emptyMap(),
    val home: Place? = null,
    val work: Place? = null,
    val favorites: List<Place> = emptyList(),
    val recent: List<Place> = emptyList(),
    val welcomed: Boolean = false,
) {
    fun mode(k: Kind) = modes[k] ?: k.default
    val options get() = RouteOptions(travel, noTolls, noHighways, noFerries)
}

/** Réglages et adresses, gardés uniquement sur le téléphone. */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("cap", Context.MODE_PRIVATE)
    val prefs = MutableStateFlow(load())

    fun update(f: (Prefs) -> Prefs) { val p = f(prefs.value); prefs.value = p; save(p) }

    fun addRecent(p: Place) = update { it.copy(recent = (listOf(p) + it.recent.filter { r -> dist(r.pos, p.pos) > 20 }).take(12)) }

    private fun load(): Prefs = try {
        val o = JSONObject(sp.getString("prefs", null) ?: "{}")
        val d = Prefs()
        val modes = o.optJSONObject("modes")?.let { m ->
            Kind.entries.filter { m.has(it.name) }.associateWith { Mode.valueOf(m.getString(it.name)) } } ?: emptyMap()
        Prefs(
            Travel.valueOf(o.optString("travel", d.travel.name)), o.optBoolean("noTolls"), o.optBoolean("noHighways"),
            o.optBoolean("noFerries"), o.optBoolean("voice", d.voice), o.optBoolean("beep", d.beepSpeeding),
            o.optInt("margin", d.margin), o.optBoolean("possibleRight"), Theme.valueOf(o.optString("theme", d.theme.name)),
            o.optBoolean("showPois", true), o.optBoolean("showSigns", true), modes,
            o.optJSONObject("home")?.let(::place), o.optJSONObject("work")?.let(::place),
            places(o.optJSONArray("favorites")), places(o.optJSONArray("recent")), o.optBoolean("welcomed")
        )
    } catch (e: Exception) { Prefs() }

    private fun save(p: Prefs) {
        val m = JSONObject(); p.modes.forEach { (k, v) -> m.put(k.name, v.name) }
        val o = JSONObject().put("travel", p.travel.name).put("noTolls", p.noTolls).put("noHighways", p.noHighways)
            .put("noFerries", p.noFerries).put("voice", p.voice).put("beep", p.beepSpeeding).put("margin", p.margin)
            .put("possibleRight", p.possibleRight).put("theme", p.theme.name).put("showPois", p.showPois)
            .put("showSigns", p.showSigns).put("modes", m).put("welcomed", p.welcomed)
            .put("favorites", JSONArray(p.favorites.map(::json))).put("recent", JSONArray(p.recent.map(::json)))
        p.home?.let { o.put("home", json(it)) }; p.work?.let { o.put("work", json(it)) }
        sp.edit().putString("prefs", o.toString()).apply()
    }

    private fun json(p: Place) = JSONObject().put("n", p.name).put("d", p.detail).put("lat", p.pos.lat).put("lon", p.pos.lon)
    private fun place(o: JSONObject) = Place(o.getString("n"), o.optString("d"), LatLon(o.getDouble("lat"), o.getDouble("lon")))
    private fun places(a: JSONArray?) = if (a == null) emptyList() else (0 until a.length()).map { place(a.getJSONObject(it)) }
}
