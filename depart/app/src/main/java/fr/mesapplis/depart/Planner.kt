package fr.mesapplis.depart

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Horaires d'un trajet, du début de la préparation à l'arrivée. */
data class Schedule(val prepStart: Long, val walkStart: Long, val driveStart: Long, val arrival: Long)

/** Calculs purs (sans Android) : horaires, consommation, péages, mise en forme. */
object Planner {

    /**
     * Horaires à partir de la durée de route [driveS]. En mode « arriver à », on remonte le temps
     * depuis l'heure d'arrivée : marge, route, marche jusqu'à la voiture, préparation.
     */
    fun schedule(arriveBy: Boolean, target: Long, driveS: Double, walkMin: Int, prepMin: Int, marginMin: Int): Schedule {
        val drive = (driveS * 1000).roundToLong()
        val driveStart: Long
        val arrival: Long
        if (arriveBy) {
            arrival = target
            driveStart = target - drive - marginMin * 60_000L
        } else {
            driveStart = target
            arrival = target + drive
        }
        val walkStart = driveStart - walkMin * 60_000L
        return Schedule(walkStart - prepMin * 60_000L, walkStart, driveStart, arrival)
    }

    /** Consommation (L ou kWh pour 100 km) à la vitesse moyenne [kmh]. */
    fun consumptionAt(v: Vehicle, kmh: Double): Double {
        // En ville (arrêts, redémarrages) : un thermique consomme plus, un électrique un peu moins
        // (freinage récupératif).
        val c30 = if (v.energy.electric) v.c50 * 0.95 else v.c50 * 1.25
        val pts = listOf(30.0 to c30, 50.0 to v.c50, 90.0 to v.c90, 130.0 to v.c130)
        if (kmh <= pts.first().first) return c30
        for (i in 1 until pts.size) {
            val (x0, y0) = pts[i - 1]
            val (x1, y1) = pts[i]
            if (kmh <= x1) return y0 + (y1 - y0) * (kmh - x0) / (x1 - x0)
        }
        // Au-delà de 130 km/h : on prolonge la pente entre 90 et 130.
        val slope = (v.c130 - v.c90) / 40.0
        return v.c130 + slope * (kmh - 130.0)
    }

    /** Quantité d'énergie (L ou kWh) pour parcourir les [segments]. */
    fun energy(v: Vehicle, segments: List<Segment>, distanceM: Double, durationS: Double): Double {
        val segs = segments.filter { it.distanceM > 0 }
        if (segs.isEmpty()) {
            if (distanceM <= 0) return 0.0
            val kmh = if (durationS > 0) distanceM / durationS * 3.6 else 50.0
            return consumptionAt(v, kmh) * distanceM / 100_000.0
        }
        return segs.sumOf { s ->
            val kmh = if (s.durationS > 0) s.distanceM / s.durationS * 3.6 else 50.0
            consumptionAt(v, kmh.coerceAtMost(150.0)) * s.distanceM / 100_000.0
        }
    }

    /** Charge restante à l'arrivée (%), pour un véhicule électrique. */
    fun arrivalCharge(v: Vehicle, kwh: Double): Double? =
        if (!v.energy.electric || v.batteryKwh <= 0) null else v.chargePct - kwh / v.batteryKwh * 100.0

    /**
     * Estimation des péages quand le service ne donne pas le prix : kilomètres sur autoroute
     * à péage × tarif moyen au kilomètre (classe 2 : environ 1,5 fois plus cher).
     */
    fun tollEstimate(tollDistanceM: Double, ratePerKm: Double, tollClass: Int): Double {
        val factor = when (tollClass) { 2 -> 1.5; 3 -> 2.0; else -> 1.0 }
        return (tollDistanceM / 1000.0 * ratePerKm * factor * 10).roundToInt() / 10.0
    }

    /** Temps de marche (min) pour une distance à vol d'oiseau, à 4,8 km/h avec 25 % de détours. */
    fun walkMinutes(distanceM: Double): Int = ceil(distanceM * 1.25 / 80.0).toInt().coerceAtLeast(1)

    /** Rassemble tout : horaires, énergie et péages, pour une [route] et un [trip]. */
    fun plan(
        trip: Trip, route: Route, v: Vehicle, ratePerKm: Double, marginMin: Int, now: Long,
        noToll: Route? = null,
    ): Plan {
        val s = schedule(trip.arriveBy, trip.target, route.durationS, trip.walkMin, trip.prepMin, marginMin)
        val qty = energy(v, route.segments, route.distanceM, route.durationS)
        val toll = route.tollPrice ?: tollEstimate(route.tollDistanceM, ratePerKm, v.tollClass)
        val cost = qty * v.price
        var extra: Double? = null
        var saving: Double? = null
        if (noToll != null && (toll > 0.0)) {
            val q2 = energy(v, noToll.segments, noToll.distanceM, noToll.durationS)
            extra = noToll.durationS - route.durationS
            saving = (toll + cost) - (q2 * v.price)
        }
        return Plan(
            computedAt = now,
            provider = route.provider,
            hasTraffic = route.hasTraffic,
            distanceM = route.distanceM,
            driveS = route.durationS,
            trafficDelayS = (route.durationS - route.noTrafficDurationS).coerceAtLeast(0.0),
            tollDistanceM = route.tollDistanceM,
            tollCost = toll,
            tollExact = route.tollPrice != null,
            energyQty = qty,
            energyCost = cost,
            arrivalChargePct = arrivalCharge(v, qty),
            prepStart = s.prepStart,
            walkStart = s.walkStart,
            driveStart = s.driveStart,
            arrival = s.arrival,
            polyline = Geo.encodePolyline(Geo.sample(route.points, 60.0)),
            tollFlags = tollFlags(route),
            noTollExtraS = extra,
            noTollSaving = saving,
        )
    }

    /**
     * Pour le dessin de l'aperçu : une lettre par point de la polyligne simplifiée,
     * « T » si le point est sur un tronçon à péage. Les segments sont répartis à la distance.
     */
    private fun tollFlags(route: Route): String {
        val pts = Geo.sample(route.points, 60.0)
        if (route.segments.none { it.toll }) return ""
        val cum = Geo.cumulative(pts)
        val total = route.segments.sumOf { it.distanceM }.takeIf { it > 0 } ?: return ""
        val scale = (cum.lastOrNull() ?: 0.0) / total
        val bounds = ArrayList<Pair<Double, Boolean>>()
        var acc = 0.0
        for (s in route.segments) { acc += s.distanceM * scale; bounds += acc to s.toll }
        val sb = StringBuilder()
        var j = 0
        for (d in cum) {
            while (j < bounds.size - 1 && bounds[j].first < d) j++
            sb.append(if (bounds.getOrNull(j)?.second == true) 'T' else '-')
        }
        return sb.toString()
    }

    // ---------- Mise en forme ----------

    private val fr = Locale.FRANCE

    fun duration(s: Double): String {
        val min = (s / 60.0).roundToInt()
        return if (min < 60) "$min min" else "${min / 60} h ${"%02d".format(min % 60)}"
    }

    fun time(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(ms).atZone(zone)
        return "${t.hour} h ${"%02d".format(t.minute)}"
    }

    fun day(ms: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val d = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when (d) {
            today -> "Aujourd'hui"
            today.plusDays(1) -> "Demain"
            today.minusDays(1) -> "Hier"
            else -> dayName(d)
        }
    }

    fun dayName(d: LocalDate): String {
        val jours = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
        val mois = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août",
            "septembre", "octobre", "novembre", "décembre")
        return "${jours[d.dayOfWeek.value - 1].replaceFirstChar { it.uppercase() }} ${d.dayOfMonth} ${mois[d.monthValue - 1]}"
    }

    fun money(e: Double) = String.format(fr, "%.2f €", e)

    fun qty(q: Double, unit: String) = String.format(fr, if (q < 10) "%.1f %s" else "%.0f %s", q, unit)

    fun distance(m: Double): String = when {
        m < 50 -> "${(m / 5).roundToInt() * 5} m"
        m < 1000 -> "${(m / 10).roundToInt() * 10} m"
        m < 10_000 -> String.format(fr, "%.1f km", m / 1000)
        else -> "${(m / 1000).roundToInt()} km"
    }

    /** Distance arrondie pour la voix (« 300 mètres », « 1,5 kilomètre »). */
    fun spokenDistance(m: Double): String = when {
        m < 1000 -> "${((m / 50).roundToInt() * 50).coerceAtLeast(50)} mètres"
        m < 10_000 -> {
            val km = (m / 100).roundToInt() / 10.0
            if (km == km.toInt().toDouble()) "${km.toInt()} kilomètre${if (km >= 2) "s" else ""}"
            else String.format(fr, "%.1f kilomètres", km)
        }
        else -> "${(m / 1000).roundToInt()} kilomètres"
    }
}
