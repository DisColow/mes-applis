package fr.mesapplis.cap

import kotlin.math.abs

/** Un pas sur le réseau : du nœud [a] au nœud [b] par [way], entre les abscisses [s0] et [s1]. */
class Step(val a: Long, val b: Long, val way: Way, val forward: Boolean, val s0: Double, val s1: Double)

/** Le chemin devant nous, exprimé en nœuds OSM : on peut y lire toute la signalisation. */
class RoadPath(val steps: List<Step>) {
    fun at(s: Double): Step? = steps.lastOrNull { it.s0 <= s + 0.5 }?.takeIf { it.s1 >= s - 40 }
}

object Paths {
    /** Retrouve les voies OSM suivies par l'itinéraire entre deux abscisses. */
    fun matchRoute(g: RoadGraph, line: Line, from: Double, to: Double): RoadPath {
        // Nœuds posés sur le tracé, avec leur(s) abscisse(s).
        val hits = HashMap<Long, MutableList<Pair<Double, Double>>>()   // abscisse, distance au tracé
        val first = line.segmentAt(from); val last = line.segmentAt(to)
        for (i in first..last) {
            if (i + 1 >= line.points.size) break
            val a = line.points[i]; val b = line.points[i + 1]
            val len = line.cum[i + 1] - line.cum[i]
            val near = HashSet<Long>()
            var d = 0.0
            while (true) {
                val p = if (len == 0.0) a else LatLon(a.lat + (b.lat - a.lat) * d / len, a.lon + (b.lon - a.lon) * d / len)
                for (seg in g.around(p)) { near += seg.way.nodes[seg.index]; near += seg.way.nodes[seg.index + 1] }
                if (d >= len) break
                d = minOf(len, d + 80)
            }
            for (id in near) {
                val pr = project(g.pos(id), a, b)
                if (pr.distance > 3.5) continue
                val s = line.cum[i] + pr.t * len
                val l = hits.getOrPut(id) { ArrayList(1) }
                // Près d'un virage, un nœud touche plusieurs segments : on garde le plus proche.
                val same = l.indexOfFirst { abs(it.first - s) < 8 }
                if (same < 0) l += s to pr.distance else if (pr.distance < l[same].second) l[same] = s to pr.distance
            }
        }
        val steps = ArrayList<Step>()
        for (w in g.ways.values) for (i in 0 until w.nodes.size - 1) {
            val sa = hits[w.nodes[i]] ?: continue
            val sb = hits[w.nodes[i + 1]] ?: continue
            val len = dist(g.pos(w.nodes[i]), g.pos(w.nodes[i + 1]))
            for ((x, _) in sa) for ((y, _) in sb) {
                if (abs(abs(y - x) - len) > maxOf(1.0, len * 0.05) || x == y) continue
                if (y > x) steps += Step(w.nodes[i], w.nodes[i + 1], w, true, x, y)
                else if (w.oneway != 1) steps += Step(w.nodes[i + 1], w.nodes[i], w, false, y, x)
            }
        }
        steps.sortBy { it.s0 }
        return RoadPath(steps)
    }

    class Located(val segment: RoadGraph.Segment, val forward: Boolean, val point: LatLon, val distance: Double)

    /** Sur quelle voie roule-t-on ? Tient compte de la distance, du cap, du sens unique et de la voie précédente. */
    fun locate(g: RoadGraph, p: LatLon, heading: Double?, previous: Way? = null): Located? {
        var best: Located? = null; var bestScore = 1e9
        for (s in g.around(p)) {
            val pr = project(p, s.a, s.b)
            if (pr.distance > 35) continue
            var forward = s.way.oneway != -1
            var score = pr.distance
            if (heading != null) {
                val off = abs(turn(bearing(s.a, s.b), heading))
                forward = off <= 90
                score += minOf(off, 180 - off) * 0.5
                if (!s.way.allows(forward)) score += 25
            }
            if (s.way.rank == 0) score += 8
            if (s.way.closedToCars) score += 10
            if (previous != null && (s.way.id == previous.id || s.way.name != null && s.way.name == previous.name)) score -= 6
            if (score < bestScore) { bestScore = score; best = Located(s, forward, pr.point, pr.distance) }
        }
        return best?.takeIf { bestScore < 45 }
    }

    /** Sans itinéraire : on suppose qu'on continue tout droit sur [reach] mètres. L'abscisse 0 est notre position. */
    fun ahead(g: RoadGraph, l: Located, reach: Double): RoadPath {
        val steps = ArrayList<Step>()
        val w = l.segment.way; val i = l.segment.index
        var a = w.nodes[if (l.forward) i else i + 1]
        var arm = g.armsAt(a).first { it.way.id == w.id && it.neighbor == w.nodes[if (l.forward) i + 1 else i] }
        var s = -dist(g.pos(a), l.point)
        val seen = HashSet<Long>()
        while (s < reach && seen.add(arm.neighbor)) {
            val b = arm.neighbor
            val e = s + dist(g.pos(a), g.pos(b))
            steps += Step(a, b, arm.way, arm.forward, s, e)
            val h = bearing(g.pos(a), g.pos(b)); val cur = arm.way
            val next = g.armsAt(b).filter { it.neighbor != a && it.way.allows(it.forward) && !it.way.closedToCars }
                .minByOrNull {
                    abs(turn(h, bearing(g.pos(b), g.pos(it.neighbor)))) +
                        (if (it.way.id == cur.id || it.way.name != null && it.way.name == cur.name) -30 else 0) +
                        (if (it.way.rank == 0 && cur.rank > 0) 40 else 0)
                } ?: break
            if (abs(turn(h, bearing(g.pos(b), g.pos(next.neighbor)))) > 100) break
            a = b; arm = next; s = e
        }
        return RoadPath(steps)
    }

    /** Toute la signalisation rencontrée le long du chemin. */
    fun alerts(g: RoadGraph, path: RoadPath, possibleRight: Boolean): List<Alert> {
        val out = ArrayList<Alert>()
        var prev: Step? = null
        var limit: Int? = null              // dernière limitation connue
        path.steps.forEachIndexed { i, st ->
            val next = path.steps.getOrNull(i + 1)?.takeIf { it.a == st.b }
            val linked = prev?.takeIf { it.b == st.a }
            // Entrée sur une voie : limitation, restrictions, dangers valables sur toute sa longueur.
            if (linked != null && linked.way.id != st.way.id) {
                val v = st.way.maxspeed(st.forward)
                if (v != null && limit != null && v != limit)
                    out += Alert(Kind.SPEED, st.s0, "v${st.a}", g.pos(st.a), v.toString())
                val before = Signs.ofWay(linked.way, linked.forward).toSet()
                for (x in Signs.ofWay(st.way, st.forward)) if (x !in before)
                    out += Alert(x.kind, st.s0, "w${st.way.id}${x.kind}", g.pos(st.a), x.value)
                if (st.way.roundabout && !linked.way.roundabout)
                    out += Alert(Kind.ROUNDABOUT, st.s0, "r${st.a}", g.pos(st.a))
            }
            st.way.maxspeed(st.forward)?.let { limit = it }
            val n = g.nodes.getValue(st.b)
            for (x in Signs.of(n.tags)) {
                if (!Signs.appliesTo(g, n, x.kind, st.way, st.forward)) continue
                // Un portail ouvert au passage n'a rien d'une barrière.
                out += Alert(x.kind, st.s1, "n${n.id}${x.kind}", n.pos, x.value)
            }
            val r = Signs.priorityRight(g, st.a, st.b, next?.b)
            if (r == Signs.Right.PROBABLE || r == Signs.Right.POSSIBLE && possibleRight)
                out += Alert(Kind.PRIORITY_RIGHT, st.s1, "p${n.id}", n.pos, certain = false)
            if (Signs.isCamera(n.tags)) out += cameraZone(n, st.s1, st)
            prev = st
        }
        roadside(g, path, out)
        return tidy(out)
    }

    /** Panneaux plantés au bord de la route (nœuds hors chaussée). */
    private fun roadside(g: RoadGraph, path: RoadPath, out: MutableList<Alert>) {
        for (n in g.roadside) {
            val cam = Signs.isCamera(n.tags)
            val signs = Signs.of(n.tags)
            if (!cam && signs.isEmpty()) continue
            var hit: Pair<Step, Projection>? = null
            for (st in path.steps) {
                if (abs(g.pos(st.a).lat - n.pos.lat) > 0.02) continue
                val pr = project(n.pos, g.pos(st.a), g.pos(st.b))
                if (pr.distance < (hit?.second?.distance ?: if (cam) 25.0 else 14.0)) hit = st to pr
            }
            val (st, pr) = hit ?: continue
            val h = bearing(g.pos(st.a), g.pos(st.b))
            val s = st.s0 + pr.t * (st.s1 - st.s0)
            if (cam) { out += cameraZone(n, s, st); continue }
            // « direction » : l'azimut vers lequel le panneau est tourné, donc face à ceux qui arrivent.
            val dir = n.tags["direction"]?.toDoubleOrNull()
            val forUs = if (dir != null) abs(turn(h, dir)) > 120
                else turn(h, bearing(pr.point, n.pos)) > 0 || st.way.oneway != 0
            if (forUs) for (x in signs) out += Alert(x.kind, s, "n${n.id}${x.kind}", n.pos, x.value)
        }
    }

    /**
     * Le Code de la route (art. R. 413-15) interdit d'indiquer la position d'un radar. Comme les autres
     * applis, on n'affiche qu'une « zone de danger » dont la longueur dépend de la route (4 km sur
     * autoroute, 2 km hors agglomération, 300 m en ville), sans dire où l'on se trouve dedans.
     */
    fun cameraZone(n: Node, s: Double, st: Step): Alert {
        val v = st.way.maxspeed(st.forward)
        val len = when {
            st.way.highway == "motorway" -> 4000.0
            (v ?: if (st.way.rank >= 5) 80 else 50) >= 70 -> 2000.0
            else -> 300.0
        }
        val f = 0.2 + 0.6 * ((n.id * 2654435761L ushr 7) and 1023) / 1023.0
        return Alert(Kind.DANGER_ZONE, s - len * f, "z${n.id}", LatLon(0.0, 0.0), end = s + len * (1 - f))
    }

    /** Regroupe ce qui se répète au même endroit et retire ce qui est redondant. */
    private fun tidy(all: List<Alert>): List<Alert> {
        val sorted = all.distinctBy { it.id to it.s.toInt() }.sortedBy { it.s }
        val out = ArrayList<Alert>()
        for (a in sorted) {
            val span = when (a.kind) {
                Kind.SIGNALS, Kind.TRAM, Kind.LEVEL_CROSSING -> 45.0
                Kind.CROSSING, Kind.CUSHION -> 15.0
                Kind.DANGER_ZONE -> 0.0
                else -> 12.0
            }
            val i = out.indexOfLast { it.kind == a.kind && it.value == a.value }
            if (i >= 0 && a.s - out[i].end < span) {
                if (a.kind == Kind.DANGER_ZONE) out[i] = out[i].copy(end = maxOf(out[i].end, a.end))
                continue
            }
            out += a
        }
        // Un feu, un stop ou un panneau certain l'emporte sur une priorité à droite déduite au même endroit.
        val rules = out.filter { it.kind == Kind.SIGNALS || it.kind == Kind.STOP || it.kind == Kind.GIVE_WAY ||
            it.kind == Kind.PRIORITY_RIGHT && it.certain }
        return out.filter { a -> a.kind != Kind.PRIORITY_RIGHT || a.certain || rules.none { abs(it.s - a.s) < 20 } }
    }
}
