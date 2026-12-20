package fr.mesapplis.depart

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class RouteQuery(
    val from: LatLng,
    val to: LatLng,
    /** Heure de départ en voiture (ms) : le trafic prévu à cette heure est pris en compte. */
    val departAt: Long,
    val avoidTolls: Boolean = false,
    val energy: Energy = Energy.ESSENCE,
)

class RoutingException(msg: String) : IOException(msg)

/**
 * Calcul d'itinéraire, par l'un des trois services :
 * - TomTom (clé gratuite) : trafic en temps réel et prévu, tronçons à péage ;
 * - Google Routes (clé) : trafic, prix exact des péages ;
 * - OSRM (sans clé) : itinéraire sans trafic, péages estimés grossièrement.
 */
object Routing {
    const val TOMTOM = "tomtom"
    const val GOOGLE = "google"
    const val OSRM = "osrm"

    /** Pour les tests : réponses simulées à la place d'internet. */
    var testRouter: ((RouteQuery) -> Route)? = null

    private const val UA = "Depart/1.0 (appli Android)"

    fun route(s: Settings, q: RouteQuery, now: Long = System.currentTimeMillis()): Route {
        testRouter?.let { return it(q) }
        return when (s.effectiveProvider) {
            TOMTOM -> tomtom(s.tomtomKey, q, now)
            GOOGLE -> google(s.googleKey, q, now)
            else -> osrm(q)
        }
    }

    /**
     * Itinéraire pour arriver à [arrival] : la durée dépend du trafic, donc de l'heure de départ ;
     * on recalcule jusqu'à ce que l'heure de départ ne bouge presque plus.
     */
    fun routeForArrival(s: Settings, from: LatLng, to: LatLng, arrival: Long, marginMin: Int, avoidTolls: Boolean,
                        energy: Energy, now: Long = System.currentTimeMillis()): Route {
        var depart = arrival - 30 * 60_000L - marginMin * 60_000L
        var route: Route? = null
        repeat(3) {
            val r = route(s, RouteQuery(from, to, depart.coerceAtLeast(now), avoidTolls, energy), now)
            val next = arrival - (r.durationS * 1000).toLong() - marginMin * 60_000L
            val converged = route != null && kotlin.math.abs(next - depart) < 2 * 60_000L
            route = r
            depart = next
            if (converged || !r.hasTraffic) return r
        }
        return route!!
    }

    // ---------- HTTP ----------

    private fun get(url: String, headers: Map<String, String> = emptyMap()): String = http("GET", url, null, headers)

    private fun http(method: String, url: String, body: String?, headers: Map<String, String>): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw RoutingException(errorMessage(code, text))
            return text
        } finally {
            c.disconnect()
        }
    }

    private fun errorMessage(code: Int, text: String): String {
        val detail = runCatching {
            val o = JSONObject(text)
            o.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: o.optJSONObject("detailedError")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: o.optString("message").takeIf { it.isNotBlank() }
                ?: o.optString("errorText").takeIf { it.isNotBlank() }
        }.getOrNull()
        return when (code) {
            401, 403 -> "Clé refusée par le service d'itinéraire (vérifie-la dans les réglages)." + (detail?.let { " $it" } ?: "")
            429 -> "Trop de demandes au service d'itinéraire : réessaie dans un moment."
            else -> "Le service d'itinéraire a répondu une erreur $code." + (detail?.let { " $it" } ?: "")
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    // ---------- TomTom ----------

    fun tomtomUrl(key: String, q: RouteQuery, now: Long): String {
        val depart = if (q.departAt <= now + 60_000) "now"
        else DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(q.departAt).atZone(ZoneId.systemDefault()).withNano(0))
        return "https://api.tomtom.com/routing/1/calculateRoute/" +
            "${q.from.lat},${q.from.lng}:${q.to.lat},${q.to.lng}/json" +
            "?key=${enc(key)}&traffic=true&travelMode=car&routeType=fastest" +
            "&departAt=${enc(depart)}&computeTravelTimeFor=all&sectionType=tollRoad" +
            "&instructionsType=coded&language=fr-FR&routeRepresentation=polyline" +
            (if (q.avoidTolls) "&avoid=tollRoads" else "")
    }

    fun tomtom(key: String, q: RouteQuery, now: Long): Route {
        if (key.isBlank()) throw RoutingException("Ajoute ta clé TomTom dans les réglages.")
        return parseTomtom(get(tomtomUrl(key, q, now)))
    }

    fun parseTomtom(json: String): Route {
        val r = JSONObject(json).optJSONArray("routes")?.optJSONObject(0)
            ?: throw RoutingException("Aucun itinéraire trouvé.")
        val sum = r.getJSONObject("summary")
        val pts = ArrayList<LatLng>()
        val legs = r.optJSONArray("legs") ?: JSONArray()
        for (i in 0 until legs.length()) {
            val p = legs.getJSONObject(i).optJSONArray("points") ?: continue
            for (j in 0 until p.length()) {
                val o = p.getJSONObject(j)
                pts += LatLng(o.getDouble("latitude"), o.getDouble("longitude"))
            }
        }
        val cum = Geo.cumulative(pts)
        val tollRanges = ArrayList<Pair<Double, Double>>()
        val sections = r.optJSONArray("sections") ?: JSONArray()
        for (i in 0 until sections.length()) {
            val s = sections.getJSONObject(i)
            if (s.optString("sectionType") != "TOLL_ROAD") continue
            val a = s.optInt("startPointIndex").coerceIn(0, (pts.size - 1).coerceAtLeast(0))
            val b = s.optInt("endPointIndex").coerceIn(0, (pts.size - 1).coerceAtLeast(0))
            if (pts.isNotEmpty()) tollRanges += cum[a] to cum[b]
        }
        val total = sum.optDouble("lengthInMeters", cum.lastOrNull() ?: 0.0)
        val duration = sum.optDouble("travelTimeInSeconds")
        val noTraffic = sum.optDouble("noTrafficTravelTimeInSeconds", duration - sum.optDouble("trafficDelayInSeconds", 0.0))
        val scale = if ((cum.lastOrNull() ?: 0.0) > 0) (cum.last() / total) else 1.0
        fun isToll(alongApi: Double) = tollRanges.any { alongApi * scale in it.first..it.second }

        val ins = ArrayList<Instruction>()
        val segs = ArrayList<Segment>()
        val list = r.optJSONObject("guidance")?.optJSONArray("instructions") ?: JSONArray()
        var lastOff = 0.0
        var lastT = 0.0
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val off = o.optDouble("routeOffsetInMeters")
            val t = o.optDouble("travelTimeInSeconds")
            if (off > lastOff) segs += Segment(off - lastOff, (t - lastT).coerceAtLeast(1.0), isToll((off + lastOff) / 2))
            lastOff = off; lastT = t
            val kind = tomtomKind(o.optString("maneuver")) ?: continue
            val p = o.optJSONObject("point") ?: continue
            ins += Instruction(
                LatLng(p.getDouble("latitude"), p.getDouble("longitude")), kind,
                o.optString("street").ifBlank {
                    o.optJSONArray("roadNumbers")?.let { a -> (0 until a.length()).joinToString(", ") { a.optString(it) } } ?: ""
                },
                o.optInt("roundaboutExitNumber", 0),
            )
        }
        if (segs.isEmpty()) segs += Segment(total, duration, false)
        return Route(
            TOMTOM, true, total, duration, noTraffic, pts, segs,
            tollRanges.sumOf { it.second - it.first } / scale, null, place(ins, pts, cum),
        )
    }

    private fun tomtomKind(m: String): String? = when (m) {
        "DEPART" -> "depart"
        "ARRIVE", "ARRIVE_LEFT", "ARRIVE_RIGHT", "WAYPOINT_REACHED" -> "arrive"
        "TURN_LEFT" -> "left"
        "TURN_RIGHT" -> "right"
        "BEAR_LEFT" -> "slight-left"
        "BEAR_RIGHT" -> "slight-right"
        "SHARP_LEFT" -> "sharp-left"
        "SHARP_RIGHT" -> "sharp-right"
        "KEEP_LEFT", "SWITCH_PARALLEL_ROAD", "WAYPOINT_LEFT" -> "keep-left"
        "KEEP_RIGHT", "SWITCH_MAIN_ROAD", "WAYPOINT_RIGHT" -> "keep-right"
        "MAKE_UTURN", "TRY_MAKE_UTURN" -> "uturn"
        "ROUNDABOUT_CROSS", "ROUNDABOUT_RIGHT", "ROUNDABOUT_LEFT", "ROUNDABOUT_BACK" -> "roundabout"
        "MOTORWAY_EXIT_LEFT" -> "exit-left"
        "MOTORWAY_EXIT_RIGHT", "TAKE_EXIT" -> "exit-right"
        "ENTER_MOTORWAY", "ENTER_FREEWAY", "ENTER_HIGHWAY", "ENTRANCE_RAMP" -> "merge"
        "TAKE_FERRY" -> "ferry"
        else -> null // STRAIGHT, FOLLOW… : rien à annoncer
    }

    // ---------- Google Routes ----------

    fun googleBody(q: RouteQuery, now: Long): String {
        fun loc(p: LatLng) = JSONObject().put("location", JSONObject().put("latLng",
            JSONObject().put("latitude", p.lat).put("longitude", p.lng)))
        val emission = when (q.energy) {
            Energy.ELECTRIQUE -> "ELECTRIC"
            Energy.DIESEL -> "DIESEL"
            else -> "GASOLINE"
        }
        val o = JSONObject()
            .put("origin", loc(q.from))
            .put("destination", loc(q.to))
            .put("travelMode", "DRIVE")
            .put("routingPreference", "TRAFFIC_AWARE_OPTIMAL")
            .put("languageCode", "fr-FR")
            .put("units", "METRIC")
            .put("extraComputations", JSONArray().put("TOLLS"))
            .put("routeModifiers", JSONObject()
                .put("avoidTolls", q.avoidTolls)
                .put("vehicleInfo", JSONObject().put("emissionType", emission)))
        if (q.departAt > now + 60_000) {
            o.put("departureTime", DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(q.departAt).let {
                Instant.ofEpochSecond(it.epochSecond) }))
        }
        return o.toString()
    }

    fun google(key: String, q: RouteQuery, now: Long): Route {
        if (key.isBlank()) throw RoutingException("Ajoute ta clé Google dans les réglages.")
        val mask = listOf(
            "routes.distanceMeters", "routes.duration", "routes.staticDuration",
            "routes.polyline.encodedPolyline", "routes.travelAdvisory.tollInfo",
            "routes.legs.steps.distanceMeters", "routes.legs.steps.staticDuration",
            "routes.legs.steps.startLocation", "routes.legs.steps.navigationInstruction",
        ).joinToString(",")
        val text = http("POST", "https://routes.googleapis.com/directions/v2:computeRoutes", googleBody(q, now),
            mapOf("X-Goog-Api-Key" to key, "X-Goog-FieldMask" to mask))
        return parseGoogle(text)
    }

    private fun seconds(s: String?): Double = s?.removeSuffix("s")?.toDoubleOrNull() ?: 0.0

    fun parseGoogle(json: String): Route {
        val r = JSONObject(json).optJSONArray("routes")?.optJSONObject(0)
            ?: throw RoutingException("Aucun itinéraire trouvé.")
        val pts = Geo.decodePolyline(r.optJSONObject("polyline")?.optString("encodedPolyline") ?: "", 5)
        val dist = r.optDouble("distanceMeters", 0.0)
        val dur = seconds(r.optString("duration"))
        val stat = seconds(r.optString("staticDuration")).takeIf { it > 0 } ?: dur
        var price: Double? = null
        val toll = r.optJSONObject("travelAdvisory")?.optJSONObject("tollInfo")
        if (toll != null) {
            val prices = toll.optJSONArray("estimatedPrice")
            price = if (prices == null || prices.length() == 0) null else (0 until prices.length()).sumOf {
                val p = prices.getJSONObject(it)
                (p.optString("units", "0").toDoubleOrNull() ?: 0.0) + p.optLong("nanos", 0) / 1e9
            }
        } else price = 0.0
        val segs = ArrayList<Segment>()
        val ins = ArrayList<Instruction>()
        val legs = r.optJSONArray("legs") ?: JSONArray()
        for (i in 0 until legs.length()) {
            val steps = legs.getJSONObject(i).optJSONArray("steps") ?: continue
            for (j in 0 until steps.length()) {
                val s = steps.getJSONObject(j)
                segs += Segment(s.optDouble("distanceMeters", 0.0), seconds(s.optString("staticDuration")).coerceAtLeast(1.0))
                val nav = s.optJSONObject("navigationInstruction") ?: continue
                val ll = s.optJSONObject("startLocation")?.optJSONObject("latLng") ?: continue
                val kind = googleKind(nav.optString("maneuver")) ?: continue
                val text = nav.optString("instructions")
                val street = Regex("(?: sur | vers | dans )(.+)").find(text.lineSequence().first())?.groupValues?.get(1) ?: ""
                ins += Instruction(LatLng(ll.getDouble("latitude"), ll.getDouble("longitude")), kind, street.trim(),
                    Regex("(\\d+)(?:e|re|ère) sortie").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0)
            }
        }
        if (pts.isNotEmpty()) ins += Instruction(pts.last(), "arrive")
        val cum = Geo.cumulative(pts)
        // Google ne dit pas où sont les péages, seulement leur prix : pas de distance à péage.
        return Route(GOOGLE, true, dist, dur, stat, pts, segs, 0.0, price, place(ins, pts, cum))
    }

    private fun googleKind(m: String): String? = when (m) {
        "DEPART" -> "depart"
        "TURN_LEFT" -> "left"
        "TURN_RIGHT" -> "right"
        "TURN_SLIGHT_LEFT" -> "slight-left"
        "TURN_SLIGHT_RIGHT" -> "slight-right"
        "TURN_SHARP_LEFT" -> "sharp-left"
        "TURN_SHARP_RIGHT" -> "sharp-right"
        "UTURN_LEFT", "UTURN_RIGHT" -> "uturn"
        "RAMP_LEFT" -> "exit-left"
        "RAMP_RIGHT" -> "exit-right"
        "FORK_LEFT" -> "keep-left"
        "FORK_RIGHT" -> "keep-right"
        "MERGE" -> "merge"
        "ROUNDABOUT_LEFT", "ROUNDABOUT_RIGHT" -> "roundabout"
        "FERRY", "FERRY_TRAIN" -> "ferry"
        else -> null
    }

    // ---------- OSRM (sans clé, sans trafic) ----------

    fun osrmUrl(q: RouteQuery) = "https://router.project-osrm.org/route/v1/driving/" +
        "${q.from.lng},${q.from.lat};${q.to.lng},${q.to.lat}" +
        "?overview=full&geometries=polyline6&steps=true" + (if (q.avoidTolls) "&exclude=toll" else "")

    fun osrm(q: RouteQuery): Route = parseOsrm(get(osrmUrl(q)))

    fun parseOsrm(json: String): Route {
        val root = JSONObject(json)
        if (root.optString("code") != "Ok") throw RoutingException("Aucun itinéraire trouvé (${root.optString("code")}).")
        val r = root.getJSONArray("routes").getJSONObject(0)
        val pts = Geo.decodePolyline(r.optString("geometry"), 6)
        val segs = ArrayList<Segment>()
        val ins = ArrayList<Instruction>()
        var anyClass = false
        data class Step(val d: Double, val t: Double, val toll: Boolean, val ref: String)
        val steps = ArrayList<Step>()
        val legs = r.getJSONArray("legs")
        for (i in 0 until legs.length()) {
            val arr = legs.getJSONObject(i).optJSONArray("steps") ?: continue
            for (j in 0 until arr.length()) {
                val s = arr.getJSONObject(j)
                var toll = false
                val inter = s.optJSONArray("intersections")
                if (inter != null) for (k in 0 until inter.length()) {
                    val cl = inter.getJSONObject(k).optJSONArray("classes") ?: continue
                    for (c in 0 until cl.length()) { anyClass = true; if (cl.getString(c) == "toll") toll = true }
                }
                steps += Step(s.optDouble("distance"), s.optDouble("duration"), toll, s.optString("ref"))
                val m = s.getJSONObject("maneuver")
                val loc = m.getJSONArray("location")
                val kind = osrmKind(m.optString("type"), m.optString("modifier")) ?: continue
                ins += Instruction(LatLng(loc.getDouble(1), loc.getDouble(0)), kind,
                    s.optString("name").ifBlank { s.optString("ref") }, m.optInt("exit", 0))
            }
        }
        // Le serveur public ne signale pas toujours les péages : à défaut, on compte les longs
        // tronçons d'autoroute (« A … »), payants pour la plupart en France. Estimation grossière.
        for (s in steps) {
            val toll = if (anyClass) s.toll else s.ref.matches(Regex("^A ?\\d+.*")) && s.d >= 10_000
            segs += Segment(s.d, s.t.coerceAtLeast(1.0), toll)
        }
        val cum = Geo.cumulative(pts)
        val dur = r.optDouble("duration")
        return Route(OSRM, false, r.optDouble("distance"), dur, dur, pts, segs,
            segs.filter { it.toll }.sumOf { it.distanceM }, null, place(ins, pts, cum))
    }

    private fun osrmKind(type: String, mod: String): String? {
        fun byMod() = when (mod) {
            "left" -> "left"; "right" -> "right"
            "slight left" -> "slight-left"; "slight right" -> "slight-right"
            "sharp left" -> "sharp-left"; "sharp right" -> "sharp-right"
            "uturn" -> "uturn"
            else -> null
        }
        return when (type) {
            "depart" -> "depart"
            "arrive" -> "arrive"
            "roundabout", "rotary", "roundabout turn" -> "roundabout"
            "exit roundabout", "exit rotary", "new name", "notification" -> null
            "off ramp" -> if (mod.contains("left")) "exit-left" else "exit-right"
            "fork" -> if (mod.contains("left")) "keep-left" else "keep-right"
            "merge" -> "merge"
            "on ramp" -> byMod()?.let { if (it.contains("left")) "keep-left" else "keep-right" }
            "continue" -> if (mod.startsWith("slight")) byMod() else if (mod == "uturn") "uturn" else null
            else -> byMod() // turn, end of road
        }
    }

    // ---------- Commun ----------

    /** Place chaque instruction sur la ligne (distance depuis le début), dans l'ordre. */
    fun place(ins: List<Instruction>, pts: List<LatLng>, cum: DoubleArray): List<Instruction> {
        if (pts.size < 2) return ins
        var from = 0
        for (i in ins) {
            val p = Geo.project(i.point, pts, cum, from)
            i.along = p.along
            from = p.index
        }
        return ins
    }
}
