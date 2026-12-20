package fr.mesapplis.depart

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Ce qu'il faut signaler à un carrefour. */
enum class HazardKind(val short: String, val spoken: String) {
    PRIORITE_DROITE("Priorité à droite", "priorité à droite"),
    STOP("Stop", "stop"),
    CEDEZ("Cédez le passage", "cédez le passage"),
}

data class Hazard(val nodeId: Long, val point: LatLng, val along: Double, val kind: HazardKind)

data class OsmNode(val id: Long, val pos: LatLng, val tags: Map<String, String>)
data class OsmWay(val id: Long, val nodes: List<Long>, val tags: Map<String, String>) {
    val highway get() = tags["highway"] ?: ""
}

/**
 * Repère, sur l'itinéraire, les carrefours où il faut céder le passage aux véhicules venant de
 * droite, d'après les données OpenStreetMap (feux, stops, cédez-le-passage, ronds-points).
 *
 * En France, sans panneau ni feu, la priorité à droite s'applique. Un carrefour est donc signalé
 * quand une rue arrive par la droite, que personne n'y a de stop ou de cédez-le-passage, qu'il
 * n'y a ni feu ni rond-point, et que l'on n'est pas sur une route principale (prioritaire).
 * C'est une aide : les données peuvent être incomplètes, les panneaux réels font foi.
 */
object Priority {

    /** Pour les tests : données simulées à la place d'internet. */
    var testFetcher: ((List<LatLng>) -> String)? = null

    private val servers = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
    )

    private const val ROADS = "motorway|motorway_link|trunk|trunk_link|primary|primary_link|secondary|" +
        "secondary_link|tertiary|tertiary_link|unclassified|residential|living_street|road|service"

    /** Requête Overpass : les routes qui touchent la ligne [line] (et leurs nœuds). */
    fun query(line: List<LatLng>): String {
        val coords = line.joinToString(",") { "%.6f,%.6f".format(java.util.Locale.US, it.lat, it.lng) }
        return "[out:json][timeout:25];way(around:20,$coords)[highway~\"^($ROADS)$\"];(._;>;);out body;"
    }

    /** Télécharge les routes autour de [line] (texte JSON d'Overpass). */
    fun fetch(line: List<LatLng>): String {
        testFetcher?.let { return it(line) }
        val body = "data=" + URLEncoder.encode(query(line), "UTF-8")
        var last: Exception? = null
        for (s in servers) {
            try {
                val c = URL(s).openConnection() as HttpURLConnection
                try {
                    c.requestMethod = "POST"
                    c.connectTimeout = 10_000
                    c.readTimeout = 30_000
                    c.doOutput = true
                    c.setRequestProperty("User-Agent", "Depart/1.0 (appli Android)")
                    c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    c.outputStream.use { it.write(body.toByteArray()) }
                    if (c.responseCode == 200) return c.inputStream.bufferedReader().use { it.readText() }
                    last = Exception("Overpass ${c.responseCode}")
                } finally {
                    c.disconnect()
                }
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: Exception("Overpass indisponible")
    }

    fun parse(json: String): Pair<Map<Long, OsmNode>, List<OsmWay>> {
        val nodes = HashMap<Long, OsmNode>()
        val ways = ArrayList<OsmWay>()
        val els = JSONObject(json).optJSONArray("elements") ?: return nodes to ways
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val tags = HashMap<String, String>()
            e.optJSONObject("tags")?.let { t -> t.keys().forEach { k -> tags[k] = t.optString(k) } }
            when (e.optString("type")) {
                "node" -> nodes[e.getLong("id")] = OsmNode(e.getLong("id"), LatLng(e.getDouble("lat"), e.getDouble("lon")), tags)
                "way" -> {
                    val n = e.optJSONArray("nodes") ?: continue
                    ways += OsmWay(e.getLong("id"), (0 until n.length()).map { n.getLong(it) }, tags)
                }
            }
        }
        return nodes to ways
    }

    private val rank = mapOf(
        "motorway" to 7, "motorway_link" to 6, "trunk" to 6, "trunk_link" to 5,
        "primary" to 5, "primary_link" to 4, "secondary" to 4, "secondary_link" to 3,
        "tertiary" to 3, "tertiary_link" to 2, "unclassified" to 2, "road" to 2,
        "residential" to 1, "living_street" to 0, "service" to 0,
    )

    private data class Arm(val way: OsmWay, val idx: Int, val step: Int, val bearing: Double, val tip: LatLng)

    /**
     * Carrefours à signaler sur la ligne [pts] ([cum] = distances cumulées), entre [fromAlong]
     * et [toAlong] mètres.
     */
    fun analyze(
        nodes: Map<Long, OsmNode>, ways: List<OsmWay>, pts: List<LatLng>, cum: DoubleArray,
        fromAlong: Double = 0.0, toAlong: Double = Double.MAX_VALUE,
    ): List<Hazard> {
        if (pts.size < 2) return emptyList()
        val total = cum.last()
        val byNode = HashMap<Long, MutableList<Pair<OsmWay, Int>>>()
        for (w in ways) w.nodes.forEachIndexed { i, n -> byNode.getOrPut(n) { mutableListOf() } += w to i }

        // Point de l'arm à ~15 m du carrefour (en suivant la rue), et nœuds rencontrés sur 35 m.
        fun walk(w: OsmWay, idx: Int, step: Int, maxM: Double): Pair<LatLng, List<OsmNode>> {
            val start = nodes[w.nodes[idx]]!!.pos
            var prev = start
            var acc = 0.0
            val seen = ArrayList<OsmNode>()
            var tip = start
            var i = idx + step
            while (i in w.nodes.indices) {
                val n = nodes[w.nodes[i]] ?: break
                acc += Geo.distance(prev, n.pos)
                seen += n
                if (acc <= 15.0 || tip == start) tip = n.pos
                if (acc >= maxM) break
                prev = n.pos
                i += step
            }
            return tip to seen
        }

        fun onRoute(p: LatLng, near: Int) =
            Geo.project(p, pts, cum, (near - 30).coerceAtLeast(0), 60).offset < 9.0

        val out = ArrayList<Hazard>()
        for ((id, occ) in byNode) {
            val node = nodes[id] ?: continue
            val armCount = occ.sumOf { (w, i) -> (if (i > 0) 1 else 0) + (if (i < w.nodes.size - 1) 1 else 0) }
            if (armCount < 3) continue
            val proj = Geo.project(node.pos, pts, cum)
            if (proj.offset > 8.0) continue
            if (proj.along < fromAlong || proj.along > toAlong) continue
            // Ni le point de départ ni l'arrivée.
            if (proj.along < 15 || proj.along > total - 15) continue
            if (node.tags["highway"] == "traffic_signals") continue
            if (occ.any { it.first.tags["junction"] in setOf("roundabout", "circular") }) continue
            if (node.tags["highway"] == "mini_roundabout") continue

            val heading = Geo.bearingAt(pts, cum, proj.along)
            val arms = ArrayList<Arm>()
            for ((w, i) in occ) for (step in intArrayOf(-1, 1)) {
                if (i + step !in w.nodes.indices) continue
                if (nodes[w.nodes[i + step]] == null) continue
                val (tip, _) = walk(w, i, step, 15.0)
                arms += Arm(w, i, step, Geo.bearing(node.pos, tip), tip)
            }
            // Arm d'où l'on vient : sur l'itinéraire, derrière nous.
            val incoming = arms.filter { onRoute(it.tip, proj.index) }
                .minByOrNull { kotlin.math.abs(Geo.turn((heading + 180) % 360, it.bearing)) }
                ?.takeIf { kotlin.math.abs(Geo.turn((heading + 180) % 360, it.bearing)) < 60 }
                ?: continue
            val outgoing = arms.filter { it !== incoming && onRoute(it.tip, proj.index) }
                .minByOrNull { kotlin.math.abs(Geo.turn(heading, it.bearing)) }

            // Feu juste avant le carrefour, sur notre rue.
            val (_, before) = walk(incoming.way, incoming.idx, incoming.step, 35.0)
            if (before.any { it.tags["highway"] == "traffic_signals" }) continue

            // Panneau de notre côté : c'est nous qui cédons le passage.
            val ours = before.firstOrNull { it.tags["highway"] == "stop" || it.tags["highway"] == "give_way" }
                ?: node.takeIf { (it.tags["highway"] == "stop" || it.tags["highway"] == "give_way") &&
                    arms.filter { a -> a !== incoming && a !== outgoing }.all { a -> (rank[a.way.highway] ?: 0) >= (rank[incoming.way.highway] ?: 0) } }
            if (ours != null) {
                out += Hazard(id, node.pos, proj.along,
                    if (ours.tags["highway"] == "stop") HazardKind.STOP else HazardKind.CEDEZ)
                continue
            }

            // Sur une route principale, ce sont les rues qui arrivent qui ont un stop ou un cédez.
            val ourWay = incoming.way
            val ourRank = rank[ourWay.highway] ?: 0
            if (ourWay.tags["priority_road"] == "designated" || ourWay.tags["priority_road"] == "yes_unposted") continue
            if (ourRank >= 5) continue
            val speed = ourWay.tags["maxspeed"]?.filter { it.isDigit() }?.toIntOrNull()
            if (ourRank == 4 && (speed == null || speed > 50)) continue

            val rightArms = arms.filter { it !== incoming && it !== outgoing }.filter { a ->
                val rel = Geo.turn(heading, a.bearing)
                rel in 20.0..160.0
            }
            val danger = rightArms.any { a ->
                val t = a.way.tags
                val hw = a.way.highway
                if (hw == "service" || hw == "track") return@any false
                if (t["access"] in setOf("private", "no") || t["motor_vehicle"] in setOf("private", "no")) return@any false
                // Sens unique qui part du carrefour : personne n'arrive de là.
                val oneway = t["oneway"]
                if ((oneway == "yes" || oneway == "1" || t["junction"] == "roundabout") && a.step == 1) return@any false
                if (oneway == "-1" && a.step == -1) return@any false
                // Route bien plus importante à droite : on a presque toujours un stop (non saisi).
                if ((rank[hw] ?: 0) >= 5 && ourRank <= 3) return@any false
                val (_, seen) = walk(a.way, a.idx, a.step, 35.0)
                seen.none { it.tags["highway"] in setOf("stop", "give_way", "traffic_signals") }
            }
            if (danger) out += Hazard(id, node.pos, proj.along, HazardKind.PRIORITE_DROITE)
        }
        // Un seul signalement par carrefour (les grands carrefours ont plusieurs nœuds).
        val merged = ArrayList<Hazard>()
        for (h in out.sortedBy { it.along }) {
            if (merged.isNotEmpty() && h.along - merged.last().along < 20) continue
            merged += h
        }
        return merged
    }
}
