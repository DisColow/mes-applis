package fr.mesapplis.depart

import org.json.JSONArray
import org.json.JSONObject

data class Place(val name: String, val lat: Double, val lng: Double) {
    val pos get() = LatLng(lat, lng)

    fun toJson(): JSONObject = JSONObject().put("name", name).put("lat", lat).put("lng", lng)

    companion object {
        fun fromJson(o: JSONObject?): Place? =
            o?.let { Place(it.optString("name"), it.optDouble("lat"), it.optDouble("lng")) }
    }
}

enum class Energy(val label: String, val unit: String, val priceUnit: String) {
    ESSENCE("Essence", "L", "€/L"),
    DIESEL("Gazole", "L", "€/L"),
    GPL("GPL", "L", "€/L"),
    ELECTRIQUE("Électrique", "kWh", "€/kWh");

    val electric get() = this == ELECTRIQUE
}

/**
 * Un véhicule : consommation aux trois vitesses de référence (L ou kWh pour 100 km),
 * prix de l'énergie, batterie (électrique) et classe de péage.
 */
data class Vehicle(
    val id: Long,
    val name: String,
    val energy: Energy,
    val c50: Double,
    val c90: Double,
    val c130: Double,
    val price: Double,
    val batteryKwh: Double = 0.0,
    val chargePct: Int = 80,
    val tollClass: Int = 1,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("energy", energy.name)
        .put("c50", c50).put("c90", c90).put("c130", c130).put("price", price)
        .put("battery", batteryKwh).put("charge", chargePct).put("tollClass", tollClass)

    companion object {
        fun fromJson(o: JSONObject) = Vehicle(
            o.getLong("id"), o.optString("name"), Energy.valueOf(o.optString("energy", "ESSENCE")),
            o.optDouble("c50"), o.optDouble("c90"), o.optDouble("c130"), o.optDouble("price"),
            o.optDouble("battery", 0.0), o.optInt("charge", 80), o.optInt("tollClass", 1),
        )

        /** Modèles de départ, modifiables ensuite. */
        val presets = listOf(
            Vehicle(0, "Citadine essence", Energy.ESSENCE, 6.0, 5.2, 7.2, 1.85),
            Vehicle(0, "Berline gazole", Energy.DIESEL, 5.6, 4.6, 6.4, 1.72),
            Vehicle(0, "SUV essence", Energy.ESSENCE, 8.0, 6.8, 9.0, 1.85),
            Vehicle(0, "Citadine électrique", Energy.ELECTRIQUE, 12.0, 14.5, 21.0, 0.25, 50.0, 80),
            Vehicle(0, "SUV électrique", Energy.ELECTRIQUE, 15.0, 18.0, 25.0, 0.25, 77.0, 80),
        )
    }
}

/** Morceau d'itinéraire : longueur, durée, et s'il est sur une route à péage. */
data class Segment(val distanceM: Double, val durationS: Double, val toll: Boolean = false)

/** Une instruction de guidage, placée à [along] mètres du début de l'itinéraire. */
data class Instruction(
    val point: LatLng,
    val kind: String,
    val street: String = "",
    val exit: Int = 0,
    var along: Double = 0.0,
)

data class Route(
    val provider: String,
    val hasTraffic: Boolean,
    val distanceM: Double,
    val durationS: Double,
    val noTrafficDurationS: Double,
    val points: List<LatLng>,
    val segments: List<Segment>,
    val tollDistanceM: Double,
    /** Prix exact donné par le service (Google), sinon null : on l'estime au kilomètre. */
    val tollPrice: Double?,
    val instructions: List<Instruction>,
)

/** Résultat de la planification d'un trajet (horaires, coûts, itinéraire). */
data class Plan(
    val computedAt: Long,
    val provider: String,
    val hasTraffic: Boolean,
    val distanceM: Double,
    val driveS: Double,
    val trafficDelayS: Double,
    val tollDistanceM: Double,
    val tollCost: Double,
    val tollExact: Boolean,
    val energyQty: Double,
    val energyCost: Double,
    val arrivalChargePct: Double?,
    val prepStart: Long,
    val walkStart: Long,
    val driveStart: Long,
    val arrival: Long,
    val polyline: String,
    val tollFlags: String,
    /** Itinéraire sans péage, s'il a été calculé : durée en plus (s) et économie totale (€). */
    val noTollExtraS: Double? = null,
    val noTollSaving: Double? = null,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("at", computedAt).put("provider", provider).put("traffic", hasTraffic)
        .put("dist", distanceM).put("drive", driveS).put("delay", trafficDelayS)
        .put("tollDist", tollDistanceM).put("toll", tollCost).put("tollExact", tollExact)
        .put("qty", energyQty).put("cost", energyCost).put("charge", arrivalChargePct ?: JSONObject.NULL)
        .put("prep", prepStart).put("walk", walkStart).put("start", driveStart).put("arrival", arrival)
        .put("poly", polyline).put("tollFlags", tollFlags)
        .put("ntExtra", noTollExtraS ?: JSONObject.NULL).put("ntSaving", noTollSaving ?: JSONObject.NULL)

    companion object {
        fun fromJson(o: JSONObject?): Plan? = o?.let {
            Plan(
                it.optLong("at"), it.optString("provider"), it.optBoolean("traffic"),
                it.optDouble("dist"), it.optDouble("drive"), it.optDouble("delay"),
                it.optDouble("tollDist"), it.optDouble("toll"), it.optBoolean("tollExact"),
                it.optDouble("qty"), it.optDouble("cost"),
                if (it.isNull("charge")) null else it.optDouble("charge"),
                it.optLong("prep"), it.optLong("walk"), it.optLong("start"), it.optLong("arrival"),
                it.optString("poly"), it.optString("tollFlags"),
                if (it.isNull("ntExtra") || !it.has("ntExtra")) null else it.optDouble("ntExtra"),
                if (it.isNull("ntSaving") || !it.has("ntSaving")) null else it.optDouble("ntSaving"),
            )
        }
    }
}

/**
 * Un trajet prévu. [arriveBy] : l'heure [target] est l'heure d'arrivée voulue (sinon c'est
 * l'heure où l'on monte en voiture). [origin] null = position du téléphone.
 */
data class Trip(
    val id: Long,
    val dest: Place,
    val origin: Place?,
    val arriveBy: Boolean,
    val target: Long,
    val prepMin: Int,
    val walkMin: Int,
    val vehicleId: Long,
    val avoidTolls: Boolean,
    val plan: Plan? = null,
    val calendarIds: List<Long> = emptyList(),
    val sourceEventId: Long = 0,
    val note: String = "",
    /** Mettre les créneaux du trajet (préparation, marche, route) dans l'agenda. */
    val inCalendar: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("dest", dest.toJson()).put("origin", origin?.toJson() ?: JSONObject.NULL)
        .put("arriveBy", arriveBy).put("target", target).put("prep", prepMin).put("walk", walkMin)
        .put("vehicle", vehicleId).put("avoidTolls", avoidTolls)
        .put("plan", plan?.toJson() ?: JSONObject.NULL)
        .put("cal", JSONArray(calendarIds)).put("source", sourceEventId).put("note", note).put("inCal", inCalendar)

    companion object {
        fun fromJson(o: JSONObject): Trip {
            val cal = o.optJSONArray("cal")
            return Trip(
                o.getLong("id"), Place.fromJson(o.getJSONObject("dest"))!!,
                if (o.isNull("origin")) null else Place.fromJson(o.optJSONObject("origin")),
                o.optBoolean("arriveBy", true), o.optLong("target"), o.optInt("prep"), o.optInt("walk"),
                o.optLong("vehicle"), o.optBoolean("avoidTolls"),
                if (o.isNull("plan")) null else Plan.fromJson(o.optJSONObject("plan")),
                (0 until (cal?.length() ?: 0)).map { cal!!.getLong(it) },
                o.optLong("source"), o.optString("note"), o.optBoolean("inCal", true),
            )
        }
    }
}
