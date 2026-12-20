package fr.mesapplis.depart

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Coordonnées en mètres autour d'un point de Paris (x vers l'est, y vers le nord). */
private val O = LatLng(48.85, 2.35)
fun m(x: Double, y: Double) = LatLng(O.lat + y / 110_540.0, O.lng + x / (111_320.0 * Math.cos(Math.toRadians(O.lat))))

/** Petit constructeur de réponses Overpass. */
class Osm {
    private val els = JSONArray()
    fun node(id: Long, x: Double, y: Double, vararg tags: Pair<String, String>) = apply {
        val p = m(x, y)
        els.put(JSONObject().put("type", "node").put("id", id).put("lat", p.lat).put("lon", p.lng)
            .also { o -> if (tags.isNotEmpty()) o.put("tags", JSONObject(tags.toMap())) })
    }
    fun way(id: Long, nodes: List<Long>, vararg tags: Pair<String, String>) = apply {
        els.put(JSONObject().put("type", "way").put("id", id).put("nodes", JSONArray(nodes)).put("tags", JSONObject(tags.toMap())))
    }
    fun json() = JSONObject().put("elements", els).toString()
}

class PriorityTest {
    /** Itinéraire : tout droit vers le nord, de y = -200 à y = 200 ; carrefour en (0, 0). */
    private val route = (-200..200 step 20).map { m(0.0, it.toDouble()) }
    private val cum = Geo.cumulative(route)

    private fun base(ourTags: Array<Pair<String, String>> = arrayOf("highway" to "residential"),
                     junctionTags: Array<Pair<String, String>> = emptyArray()) = Osm()
        .node(10, 0.0, -200.0).node(11, 0.0, -100.0).node(16, 0.0, -8.0).node(1, 0.0, 0.0, *junctionTags)
        .node(13, 0.0, 20.0).node(14, 0.0, 100.0).node(15, 0.0, 200.0)
        .node(23, 8.0, 0.0).node(21, 50.0, 0.0).node(22, 150.0, 0.0)
        .node(31, -50.0, 0.0).node(32, -150.0, 0.0)
        .way(100, listOf(10, 11, 16, 1, 13, 14, 15), *ourTags)
        .way(300, listOf(1, 31, 32), "highway" to "residential")

    private fun analyze(osm: Osm): List<Hazard> {
        val (nodes, ways) = Priority.parse(osm.json())
        return Priority.analyze(nodes, ways, route, cum)
    }

    private fun right(vararg tags: Pair<String, String>) = arrayOf("highway" to "residential", *tags)

    @Test fun rueSansPanneauADroite() {
        val h = analyze(base().way(200, listOf(1, 23, 21, 22), *right()))
        assertEquals(1, h.size)
        assertEquals(HazardKind.PRIORITE_DROITE, h[0].kind)
        assertEquals(200.0, h[0].along, 3.0)
    }

    @Test fun rueSeulementAGauche() {
        assertTrue(analyze(base()).isEmpty())
    }

    @Test fun cedezLePassageSurLaRueDeDroite() {
        val osm = base().node(23, 8.0, 0.0, "highway" to "give_way").way(200, listOf(1, 23, 21, 22), *right())
        // Le nœud 23 est redéfini avec le panneau : la dernière définition l'emporte.
        assertTrue(analyze(osm).isEmpty())
    }

    @Test fun stopDeNotreCote() {
        val osm = base().node(16, 0.0, -8.0, "highway" to "stop").way(200, listOf(1, 23, 21, 22), *right())
        val h = analyze(osm)
        assertEquals(listOf(HazardKind.STOP), h.map { it.kind })
    }

    @Test fun routePrincipale() {
        val osm = base(ourTags = arrayOf("highway" to "primary")).way(200, listOf(1, 23, 21, 22), *right())
        assertTrue(analyze(osm).isEmpty())
    }

    @Test fun routeSecondaireEnVille() {
        val ville = base(ourTags = arrayOf("highway" to "secondary", "maxspeed" to "50")).way(200, listOf(1, 23, 21, 22), *right())
        assertEquals(1, analyze(ville).size)
        val campagne = base(ourTags = arrayOf("highway" to "secondary", "maxspeed" to "80")).way(200, listOf(1, 23, 21, 22), *right())
        assertTrue(analyze(campagne).isEmpty())
    }

    @Test fun feuxEtRondPoint() {
        val feux = base(junctionTags = arrayOf("highway" to "traffic_signals")).way(200, listOf(1, 23, 21, 22), *right())
        assertTrue(analyze(feux).isEmpty())
        val feuAvant = base().node(16, 0.0, -8.0, "highway" to "traffic_signals").way(200, listOf(1, 23, 21, 22), *right())
        assertTrue(analyze(feuAvant).isEmpty())
    }

    @Test fun sensUniqueQuiPart() {
        // Les nœuds vont du carrefour vers l'est : le sens unique s'éloigne, personne n'arrive.
        assertTrue(analyze(base().way(200, listOf(1, 23, 21, 22), *right("oneway" to "yes"))).isEmpty())
        // Sens inverse : les voitures arrivent vers le carrefour.
        assertEquals(1, analyze(base().way(200, listOf(1, 23, 21, 22), *right("oneway" to "-1"))).size)
    }

    @Test fun parkingEtVoiePrivee() {
        assertTrue(analyze(base().way(200, listOf(1, 23, 21, 22), "highway" to "service")).isEmpty())
        assertTrue(analyze(base().way(200, listOf(1, 23, 21, 22), *right("access" to "private"))).isEmpty())
    }

    @Test fun requete() {
        val q = Priority.query(listOf(LatLng(48.1, 2.2), LatLng(48.2, 2.3)))
        assertTrue(q.contains("way(around:20,48.100000,2.200000,48.200000,2.300000)"))
        assertTrue(q.contains("(._;>;);out body;"))
    }
}

class NavigatorTest {
    /** Vers le nord sur 600 m, puis à droite (vers l'est) sur 400 m. */
    private val pts = (0..600 step 20).map { m(0.0, it.toDouble()) } + (20..400 step 20).map { m(it.toDouble(), 600.0) }
    private val route = Route("test", true, 1000.0, 120.0, 120.0, pts, emptyList(), 0.0, null,
        Routing.place(listOf(
            Instruction(m(0.0, 0.0), "depart", "Rue A"),
            Instruction(m(0.0, 600.0), "right", "Rue B"),
            Instruction(m(400.0, 600.0), "arrive"),
        ), pts, Geo.cumulative(pts)))

    @Test fun annoncesEtProgression() {
        val n = Navigator(route, listOf(Hazard(7, m(0.0, 400.0), 400.0, HazardKind.PRIORITE_DROITE)))
        val said = ArrayList<String>()
        var last: NavState? = null
        for (y in 0..600 step 10) {
            last = n.update(m(2.0, y.toDouble()), 10.0)
            said += last.speak
            if (y == 100) {
                assertEquals("right", last.next!!.kind)
                assertEquals(500.0, last.toNext, 3.0)
                assertEquals(900.0, last.remainingM, 3.0)
            }
        }
        assertTrue(said.toString(), said.any { it.startsWith("Dans") && it.contains("tourne à droite sur Rue B") })
        assertTrue(said.toString(), said.any { it.startsWith("Tourne à droite") })
        assertTrue(said.toString(), said.any { it.startsWith("Attention, priorité à droite dans") })
        // Chaque annonce n'est faite qu'une fois.
        assertEquals(said.size, said.toSet().size)
        for (x in 0..400 step 20) last = n.update(m(x.toDouble(), 601.0), 10.0)
        assertTrue(last!!.arrived)
        assertTrue(last.speak.isEmpty() || last.speak == listOf("Tu es arrivé à destination."))
    }

    @Test fun sortieDeRoute() {
        val n = Navigator(route)
        n.update(m(0.0, 100.0), 10.0)
        assertFalse(n.update(m(150.0, 120.0), 10.0).offRoute)
        assertFalse(n.update(m(160.0, 130.0), 10.0).offRoute)
        assertTrue(n.update(m(170.0, 140.0), 10.0).offRoute)
    }

    @Test fun phrases() {
        assertEquals("Dans 300 mètres, tourne à gauche sur Rue X.", Navigator.phrase(Instruction(O, "left", "Rue X"), 300.0))
        assertEquals("Au rond-point, prends la 2e sortie.", Navigator.phrase(Instruction(O, "roundabout", "D 7", 2), null))
        assertEquals("Tourne à droite, puis tourne à gauche.",
            Navigator.phrase(Instruction(O, "right"), null, Instruction(O, "left")))
    }
}

class RemindersTest {
    private val plan = Plan(0, "tomtom", true, 30_000.0, 1800.0, 420.0, 0.0, 4.2, true, 2.0, 3.7, null,
        prepStart = 1_000_000L, walkStart = 1_900_000L, driveStart = 2_080_000L, arrival = 3_880_000L, polyline = "", tollFlags = "")
    private val trip = Trip(5, Place("Bureau, 1 rue X", 0.0, 0.0), null, true, 3_880_000L, 15, 3, 1, false, plan)

    @Test fun heures() {
        val t = Reminders.times(trip, Settings(earlyMin = 10), now = 0)
        assertEquals(1_000_000L - 600_000L, t[Reminders.EARLY])
        assertEquals(1_000_000L, t[Reminders.PREP])
        assertEquals(1_900_000L, t[Reminders.WALK])
        assertNotNull(t[Reminders.CHECK2])
        // Rappels passés : ignorés.
        assertEquals(setOf(Reminders.WALK), Reminders.times(trip, Settings(recheck = false), now = 1_500_000L).keys)
    }

    @Test fun textes() {
        val (title, body) = Reminders.text(Reminders.WALK, trip, Settings())
        assertEquals("C'est l'heure : va à la voiture", title)
        assertTrue(body, body.contains("3 min de marche") && body.contains("bouchons : +7 min") && body.contains("Bureau"))
    }

    @Test fun changementDeTrafic() {
        assertEquals(null, Reminders.trafficChange(plan, plan.copy(walkStart = plan.walkStart - 60_000), "Bureau"))
        val (diff, text) = Reminders.trafficChange(plan, plan.copy(walkStart = plan.walkStart - 8 * 60_000), "Bureau")!!
        assertEquals(8, diff)
        assertTrue(text, text.startsWith("Pars 8 min plus tôt"))
    }
}
