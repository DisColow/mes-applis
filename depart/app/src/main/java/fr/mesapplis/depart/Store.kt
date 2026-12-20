package fr.mesapplis.depart

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Settings(
    val provider: String = "auto",
    val tomtomKey: String = "",
    val googleKey: String = "",
    val prepMin: Int = 15,
    val walkMin: Int = 3,
    val marginMin: Int = 5,
    /** Rappel « prépare-toi bientôt », en minutes avant le début de la préparation (0 = aucun). */
    val earlyMin: Int = 10,
    val recheck: Boolean = true,
    val calendarId: Long = -1,
    val tollRate: Double = 0.10,
    val navApp: String = "interne",
    val voice: Boolean = true,
    val hazards: Boolean = true,
    val home: Place? = null,
    val car: Place? = null,
    val carAt: Long = 0,
    val vehicleId: Long = 0,
) {
    val effectiveProvider: String
        get() = when {
            provider == Routing.TOMTOM && tomtomKey.isNotBlank() -> Routing.TOMTOM
            provider == Routing.GOOGLE && googleKey.isNotBlank() -> Routing.GOOGLE
            provider == Routing.OSRM -> Routing.OSRM
            tomtomKey.isNotBlank() -> Routing.TOMTOM
            googleKey.isNotBlank() -> Routing.GOOGLE
            else -> Routing.OSRM
        }

    fun toJson(): JSONObject = JSONObject()
        .put("provider", provider).put("tomtom", tomtomKey).put("google", googleKey)
        .put("prep", prepMin).put("walk", walkMin).put("margin", marginMin).put("early", earlyMin)
        .put("recheck", recheck).put("calendar", calendarId).put("tollRate", tollRate)
        .put("navApp", navApp).put("voice", voice).put("hazards", hazards)
        .put("home", home?.toJson() ?: JSONObject.NULL).put("car", car?.toJson() ?: JSONObject.NULL)
        .put("carAt", carAt).put("vehicle", vehicleId)

    companion object {
        fun fromJson(o: JSONObject) = Settings(
            o.optString("provider", "auto"), o.optString("tomtom"), o.optString("google"),
            o.optInt("prep", 15), o.optInt("walk", 3), o.optInt("margin", 5), o.optInt("early", 10),
            o.optBoolean("recheck", true), o.optLong("calendar", -1), o.optDouble("tollRate", 0.10),
            o.optString("navApp", "interne"), o.optBoolean("voice", true), o.optBoolean("hazards", true),
            if (o.isNull("home")) null else Place.fromJson(o.optJSONObject("home")),
            if (o.isNull("car")) null else Place.fromJson(o.optJSONObject("car")),
            o.optLong("carAt"), o.optLong("vehicle"),
        )
    }
}

/** Réglages, véhicules et trajets, enregistrés sur le téléphone. */
class Store(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("depart", Context.MODE_PRIVATE)

    var settings: Settings
        get() = sp.getString("settings", null)?.let { runCatching { Settings.fromJson(JSONObject(it)) }.getOrNull() } ?: Settings()
        set(v) { sp.edit().putString("settings", v.toJson().toString()).apply() }

    var vehicles: List<Vehicle>
        get() {
            val a = sp.getString("vehicles", null)?.let { runCatching { JSONArray(it) }.getOrNull() }
            if (a == null) {
                val first = Vehicle.presets[0].copy(id = 1, name = "Ma voiture")
                vehicles = listOf(first)
                return listOf(first)
            }
            return (0 until a.length()).map { Vehicle.fromJson(a.getJSONObject(it)) }
        }
        set(v) { sp.edit().putString("vehicles", JSONArray(v.map { it.toJson() }).toString()).apply() }

    var trips: List<Trip>
        get() {
            val a = sp.getString("trips", null)?.let { runCatching { JSONArray(it) }.getOrNull() } ?: return emptyList()
            return (0 until a.length()).mapNotNull { runCatching { Trip.fromJson(a.getJSONObject(it)) }.getOrNull() }
        }
        set(v) { sp.edit().putString("trips", JSONArray(v.sortedBy { it.target }.map { it.toJson() }).toString()).commit() }

    /** Destinations déjà utilisées (les plus récentes d'abord). */
    var recent: List<Place>
        get() {
            val a = sp.getString("recent", null)?.let { runCatching { JSONArray(it) }.getOrNull() } ?: return emptyList()
            return (0 until a.length()).mapNotNull { Place.fromJson(a.optJSONObject(it)) }
        }
        set(v) { sp.edit().putString("recent", JSONArray(v.take(8).map { it.toJson() }).toString()).apply() }

    fun remember(p: Place) {
        recent = listOf(p) + recent.filter { it.name != p.name }
    }

    fun newId(): Long {
        val id = sp.getLong("nextId", 100) + 1
        sp.edit().putLong("nextId", id).apply()
        return id
    }

    fun trip(id: Long) = trips.firstOrNull { it.id == id }

    fun save(t: Trip) { trips = trips.filter { it.id != t.id } + t }

    fun delete(id: Long) { trips = trips.filter { it.id != id } }

    fun vehicle(id: Long): Vehicle = vehicles.let { l -> l.firstOrNull { it.id == id } ?: l.first() }

    fun saveVehicle(v: Vehicle) { vehicles = vehicles.filter { it.id != v.id } + v }
}
