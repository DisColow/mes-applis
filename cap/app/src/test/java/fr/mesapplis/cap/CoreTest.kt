package fr.mesapplis.cap

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.LocalDateTime

class CoreTest {
    private fun res(n: String) = javaClass.getResource("/$n")!!.readText()
    private val lyon by lazy { RoadGraph(listOf(parseOsm(res("lyon_routes.json")))) }
    private val trip by lazy { Valhalla.parse(res("lyon_trajet.json")).first() }

    // --- Petit carrefour fabriqué : nœud 5 au centre, bras de 60 m. 1 = sud, 2 = est, 3 = nord, 4 = ouest.
    private val c = LatLon(45.0, 5.0)
    private fun off(dx: Double, dy: Double) = LatLon(c.lat + dy / METERS_PER_DEG, c.lon + dx / (METERS_PER_DEG * 0.70711))
    private fun cross(ns: Tags = mapOf("highway" to "residential"), ew: Tags = mapOf("highway" to "residential"),
                      extra: Map<Long, Tags> = emptyMap(), west: Boolean = true): RoadGraph {
        val pos = mapOf(1L to off(0.0, -60.0), 11L to off(0.0, -15.0), 5L to c, 3L to off(0.0, 60.0),
            2L to off(60.0, 0.0), 12L to off(15.0, 0.0), 4L to off(-60.0, 0.0))
        return RoadGraph(listOf(OsmData(pos.map { Node(it.key, it.value, extra[it.key] ?: emptyMap()) }, listOf(
            Way(1, longArrayOf(1, 11, 5, 3), ns),
            Way(2, if (west) longArrayOf(2, 12, 5, 4) else longArrayOf(2, 12, 5), ew)))))
    }

    private fun right(g: RoadGraph, from: Long = 11, to: Long? = 3) = Signs.priorityRight(g, from, 5, to)

    @Test fun prioriteADroiteDeduite() {
        assertEquals(Signs.Right.PROBABLE, right(cross()))
        // Une rue seulement à gauche : du nord vers le sud, l'est est à gauche.
        assertEquals(Signs.Right.NONE, right(cross(west = false), from = 3, to = 11))
        // On tourne justement dans la rue de droite : pas de conflit.
        assertEquals(Signs.Right.NONE, right(cross(west = false), to = 12))
    }

    @Test fun pasDePrioriteADroiteSiReglee() {
        val r = mapOf("highway" to "residential")
        assertEquals(Signs.Right.NONE, right(cross(extra = mapOf(12L to mapOf("highway" to "give_way")))))
        assertEquals(Signs.Right.NONE, right(cross(extra = mapOf(12L to mapOf("highway" to "stop", "direction" to "forward")))))
        assertEquals(Signs.Right.NONE, right(cross(extra = mapOf(11L to mapOf("highway" to "stop")))))
        assertEquals(Signs.Right.NONE, right(cross(extra = mapOf(5L to mapOf("highway" to "traffic_signals")))))
        // Le stop de la rue de droite vise l'autre sens : il ne nous protège pas.
        assertEquals(Signs.Right.PROBABLE, right(cross(extra = mapOf(12L to mapOf("highway" to "stop", "direction" to "backward")))))
        // Sens unique qui s'éloigne : personne n'en vient.
        assertEquals(Signs.Right.NONE, right(cross(ew = r + ("oneway" to "-1"))))
        assertEquals(Signs.Right.PROBABLE, right(cross(ew = r + ("oneway" to "yes"))))
        // Parking, chemin, voie privée : pas de priorité.
        assertEquals(Signs.Right.NONE, right(cross(ew = mapOf("highway" to "service"))))
        assertEquals(Signs.Right.NONE, right(cross(ew = r + ("access" to "private"))))
        // Grand axe, axe prioritaire, axe moyen.
        assertEquals(Signs.Right.NONE, right(cross(ns = mapOf("highway" to "primary"))))
        assertEquals(Signs.Right.NONE, right(cross(ns = r + ("priority_road" to "designated"))))
        assertEquals(Signs.Right.POSSIBLE, right(cross(ns = mapOf("highway" to "tertiary"))))
    }

    @Test fun signalisationDansLeBonSens() {
        val g = cross(ns = mapOf("highway" to "tertiary", "maxspeed" to "50"), extra = mapOf(
            11L to mapOf("highway" to "stop", "direction" to "forward"), 3L to mapOf("traffic_calming" to "bump")))
        val north = Line(listOf(off(0.0, -60.0), c, off(0.0, 60.0)))
        val south = Line(north.points.reversed())
        val up = Paths.alerts(g, Paths.matchRoute(g, north, 0.0, north.length), false)
        assertEquals(listOf(Kind.STOP, Kind.BUMP), up.map { it.kind })
        assertEquals(45.0, up[0].s, 1.0)
        val down = Paths.alerts(g, Paths.matchRoute(g, south, 0.0, south.length), false)
        assertFalse(down.any { it.kind == Kind.STOP })
    }

    @Test fun panneauxFrancais() {
        assertEquals(listOf(Sign(Kind.BUMP), Sign(Kind.SPEED, "30")), Signs.parseTrafficSign("FR:A2b,B14[30]"))
        assertEquals(listOf(Sign(Kind.PRIORITY_RIGHT)), Signs.parseTrafficSign("FR:AB1"))
        assertEquals(listOf(Sign(Kind.CURVE)), Signs.parseTrafficSign("FR:A1a"))
        assertEquals(listOf(Sign(Kind.ANIMALS)), Signs.parseTrafficSign("FR:A15b"))
        assertEquals(listOf(Sign(Kind.HEIGHT, "3.5 m")), Signs.parseTrafficSign("FR:B12[3.5]"))
        assertEquals(Kind.OTHER, Signs.parseTrafficSign("FR:B6a1").single().kind)
        assertTrue(Signs.parseTrafficSign("maxspeed").isEmpty())
    }

    @Test fun limitations() {
        fun v(vararg t: Pair<String, String>) = Way(1, longArrayOf(1, 2), mapOf("highway" to "residential", *t))
        assertEquals(30, v("maxspeed" to "FR:zone30").maxspeed(true))
        assertEquals(80, v("maxspeed" to "FR:rural").maxspeed(true))
        assertEquals(70, v("maxspeed" to "50", "maxspeed:backward" to "70").maxspeed(false))
        assertNull(v().maxspeed(true))
        assertEquals(20, Way(1, longArrayOf(1, 2), mapOf("highway" to "living_street")).maxspeed(true))
    }

    @Test fun radarJamaisLocalise() {
        val g = cross(extra = mapOf(3L to mapOf("highway" to "speed_camera")))
        val l = Line(listOf(off(0.0, -60.0), c, off(0.0, 60.0)))
        val z = Paths.alerts(g, Paths.matchRoute(g, l, 0.0, l.length), false).single { it.kind == Kind.DANGER_ZONE }
        assertEquals(300.0, z.end - z.s, 0.1)
        assertTrue(z.s < 120 && z.end > 120)
        assertEquals(LatLon(0.0, 0.0), z.pos)
        assertTrue(Signs.of(mapOf("highway" to "speed_camera")).isEmpty())
    }

    // --- Vraies données de Lyon 8e

    @Test fun trajetReelReconnu() {
        val path = Paths.matchRoute(lyon, trip.line, 0.0, trip.line.length)
        var covered = 0.0; var end = 0.0
        for (s in path.steps) { covered += maxOf(0.0, s.s1 - maxOf(s.s0, end)); end = maxOf(end, s.s1) }
        val alerts = Paths.alerts(lyon, path, false)
        println("Trajet ${trip.line.length.toInt()} m, reconnu ${covered.toInt()} m")
        for (a in alerts) println("  ${a.s.toInt()} m ${a.label} ${path.at(a.s)?.way?.name} ${a.pos}")
        assertTrue("reconnu $covered / ${trip.line.length}", covered > trip.line.length * 0.95)
        // Aucune rue latérale prise pour le trajet : chaque pas part de là où le précédent s'arrête.
        path.steps.zipWithNext().filter { (p, q) -> p.b != q.a }.forEach { (p, q) -> println("  rupture ${p.s1} ${q.s0} ${p.way.id}>${q.way.id} ${p.b}>${q.a}") }
        assertTrue(path.steps.zipWithNext().count { (p, q) -> p.b != q.a } <= 2)
        assertTrue(alerts.any { it.kind == Kind.SIGNALS })
        val speeds = alerts.filter { it.kind == Kind.SPEED }.map { it.value }
        assertTrue(speeds.zipWithNext().all { it.first != it.second })
    }

    @Test fun prioritesADroiteLyon() {
        val t0 = System.nanoTime()
        val j = Signs.priorityRightJunctions(lyon, false)
        println("Priorités à droite probables : ${j.size}, possibles : ${Signs.priorityRightJunctions(lyon, true).size}, carrefours : ${lyon.nodes.keys.count { lyon.isJunction(it) }}, ${(System.nanoTime() - t0) / 1_000_000} ms")
        j.take(12).forEach { n -> println("  https://osm.org/node/${n.id} ${lyon.streetsAt(n.id).map { it.way.name }.distinct()}") }
        assertTrue(j.size in 10..200)
    }

    @Test fun conduiteLibre() {
        val p = trip.line.at(300.0); val h = trip.line.bearingAt(300.0)
        val l = Paths.locate(lyon, p, h)!!
        assertTrue(l.distance < 3)
        val ahead = Paths.ahead(lyon, l, 600.0)
        assertTrue(ahead.steps.size > 3)
        assertTrue(ahead.steps.first().s0 <= 0)
        assertTrue(ahead.steps.all { it.way.allows(it.forward) })
    }

    @Test fun guidageComplet() {
        val g = Guidance(trip)
        val said = ArrayList<String>()
        var s = 0.0
        while (s <= trip.line.length) {
            g.update(trip.line.at(s), 10.0, 5.0, trip.line.bearingAt(s))?.let { said += "${s.toInt()} : $it" }
            assertFalse("sorti de l'itinéraire à $s", g.offRoute)
            s += 10
        }
        said.forEach(::println)
        assertTrue(g.arrived)
        assertEquals(1, said.count { "arrivé" in it })
        assertTrue(said.none { Regex("\\d\\.\\d").containsMatchIn(it) || "Ensuite, T" in it })
        assertTrue(said.size >= trip.maneuvers.size - 1)
        assertEquals(0.0, g.seconds, 15.0)
    }

    @Test fun ecartDetecte() {
        val g = Guidance(trip)
        g.update(trip.line.at(0.0), 10.0, 5.0, null)
        repeat(3) { g.update(LatLon(45.75, 4.90), 10.0, 5.0, null) }
        assertTrue(g.offRoute)
    }

    @Test fun serveursDeSecours() {
        val calls = ArrayList<String>()
        val o = Overpass(listOf("a", "b", "c")) { u, _ ->
            calls += u
            when (u) { "a" -> "<html>Error: runtime error"; "b" -> throw IOException("panne"); else -> "{\"elements\":[]}" }
        }
        o.query("x"); o.query("x")
        assertEquals(listOf("a", "b", "c", "c"), calls)
        assertThrows(IOException::class.java) { Overpass.check("{\"elements\":[],\"remark\": \"runtime error: Query timed out\"}") }
    }

    @Test fun cacheDesTuiles() {
        val dir = Files.createTempDirectory("cap").toFile()
        var up = true; var n = 0
        val st = TileStore(dir, Overpass(listOf("a")) { _, _ -> n++; if (up) "{\"elements\":[]}" else throw IOException() })
        val t = Tile.of(LatLon(45.73, 4.89), 14)
        st.load("routes", t); st.load("routes", t)
        assertEquals(1, n)
        up = false
        dir.listFiles()!!.forEach { it.setLastModified(1_000_000) }
        assertEquals("{\"elements\":[]}", st.load("routes", t))   // périmée mais hors ligne
        assertThrows(IOException::class.java) { st.load("poi", t) }
        dir.deleteRecursively()
    }

    @Test fun tuiles() {
        val p = LatLon(45.7325, 4.8860); val t = Tile.of(p, 14)
        assertTrue(p.lat in t.south..t.north && p.lon in t.west..t.east)
        assertEquals(4, Tile.covering(t.center.lat, t.center.lon, t.north + 0.001, t.east + 0.001, 14).size)
    }

    @Test fun lieux() {
        val l = Poi.parse(res("lyon_poi.json"))
        assertTrue(l.size > 300)
        println(l.groupingBy { it.cat }.eachCount())
        println(l.filter { it.hours != null }.map { it.hours to Hours.status(it.hours!!, LocalDateTime.of(2026, 12, 22, 12, 30)) })
        assertEquals("Boulangerie", Poi("x", c, mapOf("shop" to "bakery")).type)
    }

    @Test fun horaires() {
        val tue = LocalDateTime.of(2026, 12, 22, 12, 30)
        val s = "Mo-Fr 09:00-12:00,14:00-19:00; Sa 10:00-13:00; Su off"
        assertEquals(false to "Fermé, ouvre à 14:00", Hours.status(s, tue))
        assertEquals(true to "Ouvert, ferme à 19:00", Hours.status(s, tue.withHour(15)))
        assertEquals(false to "Fermé, ouvre lundi à 9:00", Hours.status(s, LocalDateTime.of(2026, 12, 26, 20, 0)))
        assertEquals(true to "Ouvert, ferme à 2:00", Hours.status("Mo-Su 18:00-02:00", tue.withHour(1)))
        assertEquals(true, Hours.status("24/7", tue)!!.first)
        assertNull(Hours.status("sunrise-sunset", tue))
    }

    @Test fun nuit() {
        val paris = LatLon(48.85, 2.35)
        assertFalse(isNight(paris, java.time.Instant.parse("2026-06-21T12:00:00Z").toEpochMilli()))
        assertTrue(isNight(paris, java.time.Instant.parse("2026-06-21T23:00:00Z").toEpochMilli()))
        assertTrue(isNight(paris, java.time.Instant.parse("2026-12-21T17:00:00Z").toEpochMilli()))
        assertFalse(isNight(paris, java.time.Instant.parse("2026-12-21T15:00:00Z").toEpochMilli()))
    }
}
