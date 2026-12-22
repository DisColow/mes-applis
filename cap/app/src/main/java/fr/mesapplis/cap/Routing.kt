package fr.mesapplis.cap

import org.json.JSONArray
import org.json.JSONObject

enum class Travel(val label: String, val costing: String) {
    CAR("Voiture", "auto"), MOTO("Moto", "motorcycle"), BIKE("Vélo", "bicycle"), WALK("À pied", "pedestrian");
    val motor get() = this == CAR || this == MOTO
}

class Maneuver(
    val type: Int, val text: String, val alert: String, val pre: String, val post: String,
    val street: String?, val s: Double, val roundaboutExit: Int, val exit: String?, val toward: String?
) {
    val isArrival get() = type in 4..6
}

class Route(
    val line: Line, val maneuvers: List<Maneuver>, val seconds: Double,
    val toll: Boolean, val highway: Boolean, val ferry: Boolean
) {
    /** Durée restante : celle des étapes à venir, au prorata de la distance. */
    var times: DoubleArray = DoubleArray(0); internal set
    fun remaining(s: Double): Double {
        for (i in 0 until maneuvers.size - 1) {
            val a = maneuvers[i].s; val b = maneuvers[i + 1].s
            if (s < b) return times.drop(i + 1).sum() + (if (b > a) times[i] * (b - maxOf(s, a)) / (b - a) else 0.0)
        }
        return 0.0
    }
    /** Nom de rue principal, pour distinguer les propositions. */
    val via: String? = maneuvers.zipWithNext().filter { it.first.street != null }
        .groupBy({ it.first.street!! }, { it.second.s - it.first.s }).maxByOrNull { it.value.sum() }?.key
}

data class RouteOptions(val travel: Travel, val noTolls: Boolean, val noHighways: Boolean, val noFerries: Boolean)

object Valhalla {
    const val URL = "https://valhalla1.openstreetmap.de/route"

    fun request(stops: List<LatLon>, o: RouteOptions, heading: Double?, alternates: Int): String {
        val locs = JSONArray()
        stops.forEachIndexed { i, p ->
            val l = JSONObject().put("lat", p.lat).put("lon", p.lon)
                .put("type", if (i == 0 || i == stops.lastIndex) "break" else "via")
            if (i == 0 && heading != null) l.put("heading", Math.round(heading) % 360).put("heading_tolerance", 60)
            locs.put(l)
        }
        val c = JSONObject()
        if (o.travel.motor) {
            c.put("use_tolls", if (o.noTolls) 0.0 else 0.5)
            c.put("use_highways", if (o.noHighways) 0.0 else 1.0)
        }
        c.put("use_ferry", if (o.noFerries) 0.0 else 0.5)
        return JSONObject().put("locations", locs).put("costing", o.travel.costing)
            .put("costing_options", JSONObject().put(o.travel.costing, c))
            .put("alternates", if (stops.size == 2) alternates else 0)
            .put("language", "fr-FR").put("units", "kilometers").toString()
    }

    fun parse(json: String): List<Route> {
        val o = JSONObject(json)
        val out = arrayListOf(trip(o.getJSONObject("trip")))
        o.optJSONArray("alternates")?.let { a ->
            for (i in 0 until a.length()) out += trip(a.getJSONObject(i).getJSONObject("trip"))
        }
        return out
    }

    /** Pour que la synthèse vocale lise bien : « 1,5 kilomètre », « Ensuite, tournez ». */
    private fun fluent(t: String) = t.replace(Regex("(\\d)\\.(\\d)"), "$1,$2")
        .replace(Regex("Ensuite, (\\p{Lu})(\\p{Ll})")) { "Ensuite, " + it.groupValues[1].lowercase() + it.groupValues[2] }

    private fun trip(t: JSONObject): Route {
        val points = ArrayList<LatLon>()
        val raw = ArrayList<Pair<Int, JSONObject>>()
        val legs = t.getJSONArray("legs")
        for (l in 0 until legs.length()) {
            val leg = legs.getJSONObject(l)
            val shape = decodePolyline(leg.getString("shape"))
            val base = if (points.isEmpty()) 0 else points.size - 1
            points += if (points.isEmpty()) shape else shape.drop(1)
            val ms = leg.getJSONArray("maneuvers")
            for (i in 0 until ms.length()) raw += base + ms.getJSONObject(i).getInt("begin_shape_index") to ms.getJSONObject(i)
        }
        val line = Line(points)
        val sum = t.getJSONObject("summary")
        val mans = raw.map { (i, m) ->
            val names = m.optJSONArray("street_names")
            val sign = m.optJSONObject("sign")
            fun el(k: String) = sign?.optJSONArray(k)?.let { a ->
                (0 until a.length()).joinToString(", ") { a.getJSONObject(it).getString("text") } }?.ifEmpty { null }
            val text = m.getString("instruction")
            Maneuver(
                m.getInt("type"), text,
                fluent(m.optString("verbal_transition_alert_instruction", text)),
                fluent(m.optString("verbal_pre_transition_instruction", text)),
                fluent(m.optString("verbal_post_transition_instruction")),
                names?.optString(0)?.ifEmpty { null }, line.cum[i.coerceIn(line.points.indices)],
                m.optInt("roundabout_exit_count"), el("exit_number_elements"),
                el("exit_toward_elements") ?: el("exit_branch_elements")
            )
        }
        return Route(line, mans, sum.getDouble("time"), sum.optBoolean("has_toll"),
            sum.optBoolean("has_highway"), sum.optBoolean("has_ferry"))
            .also { r -> r.times = DoubleArray(raw.size) { raw[it].second.optDouble("time", 0.0) } }
    }
}

/** Suivi d'un itinéraire : où en est-on, que faut-il dire, s'est-on écarté ? Sans dépendance Android. */
class Guidance(val route: Route, private val travel: Travel = Travel.CAR) {
    var s = 0.0; private set
    var offRoute = false; private set
    var arrived = false; private set
    var snapped: LatLon = route.line.points.first(); private set
    private var strayCount = 0
    private var started = false
    private val said = HashSet<String>()

    /** Prochaine manœuvre, et celle d'après. */
    val nextIndex: Int get() = route.maneuvers.indexOfFirst { it.s > s + 3 && it.type !in 1..3 }
        .let { if (it < 0) route.maneuvers.lastIndex else it }
    val next: Maneuver get() = route.maneuvers[nextIndex]
    val then: Maneuver? get() = route.maneuvers.getOrNull(nextIndex + 1)?.takeIf { it.s - next.s < 150 }
    val toNext: Double get() = maxOf(0.0, next.s - s)
    val remaining: Double get() = maxOf(0.0, route.line.length - s)
    val seconds: Double get() = route.remaining(s)

    /** Avance avec une nouvelle position ; renvoie ce qu'il faut dire. */
    fun update(p: LatLon, speed: Double, accuracy: Double, heading: Double?): String? {
        val line = route.line
        val near = line.nearest(p, maxOf(0.0, s - 60), minOf(line.length, s + maxOf(250.0, speed * 12)))
        val limit = 30 + accuracy.coerceIn(0.0, 40.0)
        val wrongWay = heading != null && speed > 4 && Math.abs(turn(line.bearingAt(near.s), heading)) > 110
        if (near.distance > limit || wrongWay) {
            // Peut-être a-t-on seulement sauté un bout (tunnel, GPS perdu).
            val all = line.nearest(p, s, line.length)
            if (all.distance < 15 && !wrongWay && strayCount >= 2) { s = all.s; snapped = all.point; strayCount = 0 }
            else { strayCount++; snapped = p }
        } else { strayCount = 0; s = maxOf(near.s, s - 15); snapped = near.point }
        offRoute = strayCount >= 3
        if (offRoute) return null
        if (remaining < (if (travel.motor) 25 else 12) && !arrived) {
            arrived = true
            return "Vous êtes arrivé"
        }
        return speech(speed)
    }

    private fun speech(speed: Double): String? {
        if (arrived) return null
        if (!started) {
            started = true
            val first = route.maneuvers.first()
            if (s < 80 && toNext > 60) return first.pre
        }
        val m = next; val d = toNext; val i = nextIndex
        // Dernier rappel : environ 6 s avant ; rappel : 25 s avant ; annonce lointaine sur voie rapide.
        val close = maxOf(if (travel.motor) 45.0 else 20.0, speed * 6)
        val mid = maxOf(if (travel.motor) 250.0 else 80.0, speed * 25)
        return when {
            d <= close -> once("$i-close") { said += "$i-mid"; said += "$i-far"; m.pre }
            d <= mid && d > close * 1.6 -> once("$i-mid") { said += "$i-far"; inDistance(d, m.alert) }
            speed > 22 && d <= 2200 && d > 1500 -> once("$i-far") { inDistance(d, m.alert) }
            i > 0 && s - route.maneuvers[i - 1].s in 5.0..80.0 && d > mid * 2 ->
                once("${i - 1}-post") { route.maneuvers[i - 1].post.ifEmpty { null } }
            else -> null
        }
    }

    private inline fun once(key: String, f: () -> String?): String? = if (said.add(key)) f() else null

    private fun inDistance(d: Double, t: String) = "Dans ${spokenDistance(d)}, " + t.replaceFirstChar { it.lowercase() }
}
