package fr.mesapplis.cap

import org.json.JSONObject
import kotlin.math.floor

typealias Tags = Map<String, String>

class Node(val id: Long, val pos: LatLon, val tags: Tags)

class Way(val id: Long, val nodes: LongArray, val tags: Tags) {
    val highway: String = tags["highway"] ?: ""
    val name: String? = tags["name"] ?: tags["ref"]
    val roundabout = tags["junction"] == "roundabout" || tags["junction"] == "circular"

    /** 1 : sens unique dans le sens du tracé ; -1 : à contresens du tracé ; 0 : double sens. */
    val oneway: Int = when (tags["oneway"]) {
        "yes", "true", "1" -> 1
        "-1", "reverse" -> -1
        "no" -> 0
        else -> if (roundabout || highway == "motorway" || highway == "motorway_link") 1 else 0
    }

    /** Importance de la voie : sert à deviner qui est prioritaire. 0 = hors circulation générale. */
    val rank: Int = when (highway.removeSuffix("_link")) {
        "motorway" -> 8
        "trunk" -> 7
        "primary" -> 6
        "secondary" -> 5
        "tertiary" -> 4
        "unclassified", "residential", "road" -> 3
        "living_street" -> 2
        else -> 0
    }

    val closedToCars = tags["motor_vehicle"] in CLOSED || tags["motorcar"] in CLOSED ||
        (tags["access"] in CLOSED && tags["motor_vehicle"] == null && tags["motorcar"] == null)

    fun allows(forward: Boolean) = oneway == 0 || (oneway == 1) == forward

    /** Limitation de vitesse (km/h) dans un sens donné, ou null si OSM ne la connaît pas. */
    fun maxspeed(forward: Boolean): Int? =
        parseSpeed(tags[if (forward) "maxspeed:forward" else "maxspeed:backward"])
            ?: parseSpeed(tags["maxspeed"])
            ?: parseSpeed(tags["zone:maxspeed"]) ?: parseSpeed(tags["maxspeed:type"])
            ?: parseSpeed(tags["source:maxspeed"])
            ?: if (highway == "living_street") 20 else null

    companion object {
        private val CLOSED = setOf("no", "private", "forestry", "agricultural")
        fun parseSpeed(v: String?): Int? {
            if (v == null) return null
            v.toIntOrNull()?.let { return it }
            if (v.endsWith("mph")) return v.removeSuffix("mph").trim().toDoubleOrNull()?.let { Math.round(it * 1.609).toInt() }
            return when (v) {
                "walk", "FR:walk" -> 6
                "FR:living_street", "FR:zone20" -> 20
                "FR:urban" -> 50
                "FR:rural" -> 80
                "FR:motorway" -> 130
                "FR:trunk" -> 110
                "FR:30", "FR:zone30" -> 30
                else -> Regex("^[A-Z]{2}:(?:zone:?)?(\\d+)$").find(v)?.groupValues?.get(1)?.toInt()
            }
        }
    }
}

/** Morceau de données tel que reçu d'Overpass pour une tuile. */
class OsmData(val nodes: List<Node>, val ways: List<Way>)

fun parseOsm(json: String): OsmData {
    val els = JSONObject(json).getJSONArray("elements")
    val nodes = ArrayList<Node>(); val ways = ArrayList<Way>()
    for (i in 0 until els.length()) {
        val e = els.getJSONObject(i)
        when (e.getString("type")) {
            "node" -> nodes += Node(e.getLong("id"), LatLon(e.getDouble("lat"), e.getDouble("lon")), e.tags())
            "way" -> {
                val t = e.tags()
                val ns = e.optJSONArray("nodes")
                if (t["highway"] in ROADS && ns != null)
                    ways += Way(e.getLong("id"), LongArray(ns.length()) { ns.getLong(it) }, t)
            }
        }
    }
    return OsmData(nodes, ways)
}

fun JSONObject.tags(): Tags {
    val t = optJSONObject("tags") ?: return emptyMap()
    val m = HashMap<String, String>()
    for (k in t.keys()) m[k] = t.getString(k)
    return m
}

private val MAIN = listOf("motorway", "trunk", "primary", "secondary", "tertiary")
val ROADS: Set<String> = (MAIN + MAIN.map { it + "_link" } +
    listOf("unclassified", "residential", "living_street", "service", "road", "track")).toSet()

/** Portion de voie qui touche un nœud. */
class Arm(val way: Way, val index: Int, val forward: Boolean, val neighbor: Long)

/** Le réseau routier chargé : toutes les tuiles réunies. */
class RoadGraph(parts: Collection<OsmData>) {
    val nodes = HashMap<Long, Node>()
    val ways = HashMap<Long, Way>()
    /** Bras partant de chaque nœud (voies ouvertes à la circulation, y compris « service »). */
    private val arms = HashMap<Long, ArrayList<Arm>>()
    private val grid = HashMap<Long, ArrayList<Segment>>()
    /** Panneaux et radars posés à côté de la chaussée. */
    val roadside = ArrayList<Node>()

    class Segment(val way: Way, val index: Int, val a: LatLon, val b: LatLon)

    init {
        for (p in parts) {
            // Un même nœud peut arriver plusieurs fois : on garde la version qui a des attributs.
            for (n in p.nodes) if (nodes[n.id]?.tags.isNullOrEmpty()) nodes[n.id] = n
            for (w in p.ways) ways[w.id] = w
        }
        for (w in ways.values) for (i in 0 until w.nodes.size - 1) {
            val a = nodes[w.nodes[i]] ?: continue
            val b = nodes[w.nodes[i + 1]] ?: continue
            arms.getOrPut(a.id) { ArrayList(2) } += Arm(w, i, true, b.id)
            arms.getOrPut(b.id) { ArrayList(2) } += Arm(w, i + 1, false, a.id)
            val s = Segment(w, i, a.pos, b.pos)
            val steps = (dist(a.pos, b.pos) / 60).toInt() + 1
            var last = Long.MIN_VALUE
            for (k in 0..steps) {
                val f = k.toDouble() / steps
                val c = cell(a.pos.lat + (b.pos.lat - a.pos.lat) * f, a.pos.lon + (b.pos.lon - a.pos.lon) * f)
                if (c != last) grid.getOrPut(c) { ArrayList(4) } += s
                last = c
            }
        }
        for (n in nodes.values) if (n.tags.isNotEmpty() && n.id !in arms) roadside += n
    }

    private fun cell(lat: Double, lon: Double, dx: Int = 0, dy: Int = 0) =
        (floor(lat * 1000).toLong() + dy) * 1_000_000L + floor(lon * 1000).toLong() + dx

    /** Segments de route à moins d'une centaine de mètres. */
    fun around(p: LatLon): Set<Segment> {
        val out = LinkedHashSet<Segment>()
        for (dy in -1..1) for (dx in -1..1) grid[cell(p.lat, p.lon, dx, dy)]?.let { out += it }
        return out
    }

    fun armsAt(id: Long): List<Arm> = arms[id] ?: emptyList()
    fun pos(id: Long): LatLon = nodes.getValue(id).pos

    /** Bras ouverts à la circulation générale (hors accès de parking, chemins, voies privées). */
    fun streetsAt(id: Long) = armsAt(id).filter { it.way.rank > 0 && !it.way.closedToCars }
    fun isJunction(id: Long) = streetsAt(id).size > 2

    /** Suite de nœuds en s'éloignant de [from] par le bras [first], sur [max] mètres ou jusqu'au prochain carrefour. */
    fun walk(from: Long, first: Arm, max: Double): List<Pair<Arm, Double>> {
        val out = ArrayList<Pair<Arm, Double>>()
        var at = from; var arm = first; var d = 0.0
        while (d < max && out.size < 200) {
            d += dist(pos(at), pos(arm.neighbor))
            out += arm to d
            if (isJunction(arm.neighbor)) break
            val prev = at; at = arm.neighbor
            arm = streetsAt(at).firstOrNull { it.neighbor != prev } ?: break
        }
        return out
    }
}
