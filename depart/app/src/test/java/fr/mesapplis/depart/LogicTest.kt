package fr.mesapplis.depart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {
    @Test fun polylineRoundTrip() {
        val pts = listOf(LatLng(48.85341, 2.3488), LatLng(48.86061, 2.36222), LatLng(45.764, 4.8357))
        val back = Geo.decodePolyline(Geo.encodePolyline(pts))
        assertEquals(pts.size, back.size)
        pts.zip(back).forEach { (a, b) -> assertEquals(a.lat, b.lat, 1e-5); assertEquals(a.lng, b.lng, 1e-5) }
        // Exemple de la documentation Google.
        val g = Geo.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(38.5, g[0].lat, 1e-5); assertEquals(-120.2, g[0].lng, 1e-5)
        assertEquals(43.252, g[2].lat, 1e-5); assertEquals(-126.453, g[2].lng, 1e-5)
    }

    @Test fun distanceAndBearing() {
        val paris = LatLng(48.8566, 2.3522)
        val lyon = LatLng(45.764, 4.8357)
        assertEquals(392_000.0, Geo.distance(paris, lyon), 3000.0)
        assertEquals(0.0, Geo.bearing(LatLng(48.0, 2.0), LatLng(48.01, 2.0)), 0.5)
        assertEquals(90.0, Geo.bearing(LatLng(48.0, 2.0), LatLng(48.0, 2.01)), 0.5)
        assertEquals(90.0, Geo.turn(0.0, 90.0), 1e-9)
        assertEquals(-90.0, Geo.turn(0.0, 270.0), 1e-9)
        assertEquals(-20.0, Geo.turn(10.0, 350.0), 1e-9)
    }

    @Test fun projection() {
        val line = listOf(LatLng(48.0, 2.0), LatLng(48.01, 2.0), LatLng(48.01, 2.01))
        val cum = Geo.cumulative(line)
        val p = Geo.project(LatLng(48.005, 2.0001), line, cum)
        assertEquals(cum[1] / 2, p.along, 5.0)
        assertTrue(p.offset in 5.0..10.0)
        val q = Geo.pointAt(line, cum, cum[1] + 100)
        assertEquals(48.01, q.lat, 1e-6)
    }
}

class PlannerTest {
    private val car = Vehicle(1, "Test", Energy.ESSENCE, 6.0, 5.0, 7.0, 2.0)
    private val ev = Vehicle(2, "VE", Energy.ELECTRIQUE, 12.0, 15.0, 20.0, 0.25, 60.0, 80)

    @Test fun scheduleArriveBy() {
        val arrival = 1_000_000_000_000L
        val s = Planner.schedule(true, arrival, driveS = 45 * 60.0, walkMin = 4, prepMin = 15, marginMin = 5)
        assertEquals(arrival, s.arrival)
        assertEquals(arrival - 50 * 60_000L, s.driveStart)
        assertEquals(arrival - 54 * 60_000L, s.walkStart)
        assertEquals(arrival - 69 * 60_000L, s.prepStart)
    }

    @Test fun scheduleLeaveAt() {
        val t = 1_000_000_000_000L
        val s = Planner.schedule(false, t, driveS = 1800.0, walkMin = 2, prepMin = 10, marginMin = 5)
        assertEquals(t, s.driveStart)
        assertEquals(t + 30 * 60_000L, s.arrival)
        assertEquals(t - 12 * 60_000L, s.prepStart)
    }

    @Test fun consumptionCurve() {
        assertEquals(5.0, Planner.consumptionAt(car, 90.0), 1e-9)
        assertEquals(5.5, Planner.consumptionAt(car, 70.0), 1e-9) // entre 6 (50) et 5 (90)
        assertEquals(7.5, Planner.consumptionAt(car, 20.0), 1e-9) // ville : +25 %
        assertEquals(8.0, Planner.consumptionAt(car, 150.0), 1e-9) // au-delà de 130
        assertEquals(11.4, Planner.consumptionAt(ev, 10.0), 1e-9) // électrique en ville : -5 %
    }

    @Test fun energyBySegments() {
        // 100 km d'autoroute à 130 km/h + 10 km à 50 km/h.
        val segs = listOf(Segment(100_000.0, 100_000 / (130 / 3.6)), Segment(10_000.0, 10_000 / (50 / 3.6)))
        assertEquals(7.0 + 0.6, Planner.energy(car, segs, 110_000.0, 0.0), 1e-6)
        val kwh = Planner.energy(ev, segs, 110_000.0, 0.0)
        assertEquals(20.0 + 1.2, kwh, 1e-6)
        assertEquals(80 - 21.2 / 60 * 100, Planner.arrivalCharge(ev, kwh)!!, 1e-6)
        assertNull(Planner.arrivalCharge(car, 5.0))
    }

    @Test fun tolls() {
        assertEquals(30.0, Planner.tollEstimate(300_000.0, 0.10, 1), 1e-9)
        assertEquals(45.0, Planner.tollEstimate(300_000.0, 0.10, 2), 1e-9)
        assertEquals(0.0, Planner.tollEstimate(0.0, 0.10, 1), 1e-9)
    }

    @Test fun walking() {
        assertEquals(4, Planner.walkMinutes(250.0))
        assertEquals(1, Planner.walkMinutes(10.0))
    }

    @Test fun formatting() {
        assertEquals("45 min", Planner.duration(45 * 60.0))
        assertEquals("1 h 05", Planner.duration(65 * 60.0))
        assertEquals("300 mètres", Planner.spokenDistance(310.0))
        assertEquals("1,5 kilomètres", Planner.spokenDistance(1480.0))
        assertEquals("2 kilomètres", Planner.spokenDistance(2010.0))
        assertEquals("12,40 €", Planner.money(12.4).replace('\u00A0', ' ').replace('\u202F', ' '))
    }

    @Test fun planWithNoTollAlternative() {
        val pts = listOf(LatLng(48.0, 2.0), LatLng(48.5, 2.0), LatLng(49.0, 2.0))
        val route = Route("tomtom", true, 111_000.0, 3600.0, 3300.0, pts,
            listOf(Segment(10_000.0, 600.0), Segment(101_000.0, 3000.0, toll = true)), 101_000.0, null, emptyList())
        val slow = route.copy(durationS = 5400.0, segments = listOf(Segment(115_000.0, 5400.0)), tollDistanceM = 0.0)
        val trip = Trip(1, Place("Lyon", 49.0, 2.0), null, true, 10_000_000_000L, 10, 3, 1, false)
        val p = Planner.plan(trip, route, car, 0.10, 5, 0L, slow)
        assertEquals(10.1, p.tollCost, 1e-9)
        assertFalse(p.tollExact)
        assertEquals(300.0, p.trafficDelayS, 1e-9)
        assertEquals(1800.0, p.noTollExtraS!!, 1e-9)
        assertTrue(p.noTollSaving!! > 5)
        assertTrue(p.tollFlags.contains('T') && p.tollFlags.contains('-'))
        assertEquals(10_000_000_000L - 65 * 60_000L, p.driveStart)
        // Aller-retour JSON.
        val back = Plan.fromJson(org.json.JSONObject(p.toJson().toString()))
        assertEquals(p, back)
    }
}

class RoutingTest {
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()

    @Test fun osrmRealResponse() {
        val r = Routing.parseOsrm(res("osrm_paris.json"))
        assertEquals(2662.8, r.distanceM, 0.1)
        assertFalse(r.hasTraffic)
        assertTrue(r.points.size > 20)
        // depart, 7 virages, arrive (les « new name » ne sont pas annoncés).
        assertEquals(listOf("depart", "right", "left", "left", "right", "right", "left", "left", "arrive"), r.instructions.map { it.kind })
        assertEquals("Quai de l'Hôtel de Ville", r.instructions[1].street)
        // Instructions placées dans l'ordre sur la ligne.
        val al = r.instructions.map { it.along }
        assertEquals(al.sorted(), al)
        assertEquals(r.distanceM, al.last(), 60.0)
        assertEquals(0.0, r.tollDistanceM, 0.0)
    }

    @Test fun osrmTollHeuristic() {
        val json = """{"code":"Ok","routes":[{"distance":60000,"duration":2400,"geometry":"","legs":[{"steps":[
          {"distance":5000,"duration":400,"name":"Rue","ref":"","maneuver":{"type":"depart","location":[2.0,48.0]},"intersections":[]},
          {"distance":50000,"duration":1600,"name":"Autoroute du Soleil","ref":"A 6","maneuver":{"type":"on ramp","modifier":"slight right","location":[2.0,48.1]},"intersections":[]},
          {"distance":5000,"duration":400,"name":"","ref":"A 6a","maneuver":{"type":"continue","modifier":"straight","location":[2.0,48.5]},"intersections":[]},
          {"distance":0,"duration":0,"name":"","maneuver":{"type":"arrive","location":[2.0,48.6]},"intersections":[]}]}]}]}"""
        val r = Routing.parseOsrm(json)
        assertEquals(50_000.0, r.tollDistanceM, 0.0)
        assertEquals(listOf("depart", "keep-right", "arrive"), r.instructions.map { it.kind })
    }

    @Test fun tomtom() {
        val json = """{"routes":[{"summary":{"lengthInMeters":3204,"travelTimeInSeconds":420,
          "trafficDelayInSeconds":60,"noTrafficTravelTimeInSeconds":360},
          "legs":[{"points":[{"latitude":48.0,"longitude":2.0},{"latitude":48.01,"longitude":2.0},
             {"latitude":48.02,"longitude":2.0},{"latitude":48.02,"longitude":2.0134}]}],
          "sections":[{"startPointIndex":1,"endPointIndex":2,"sectionType":"TOLL_ROAD"},
             {"startPointIndex":0,"endPointIndex":3,"sectionType":"TRAVEL_MODE"}],
          "guidance":{"instructions":[
            {"routeOffsetInMeters":0,"travelTimeInSeconds":0,"point":{"latitude":48.0,"longitude":2.0},"maneuver":"DEPART","street":"Rue A"},
            {"routeOffsetInMeters":1112,"travelTimeInSeconds":100,"point":{"latitude":48.01,"longitude":2.0},"maneuver":"STRAIGHT"},
            {"routeOffsetInMeters":2224,"travelTimeInSeconds":200,"point":{"latitude":48.02,"longitude":2.0},"maneuver":"TURN_RIGHT","street":"Rue B"},
            {"routeOffsetInMeters":3204,"travelTimeInSeconds":420,"point":{"latitude":48.02,"longitude":2.0134},"maneuver":"ARRIVE_RIGHT"}]}}]}"""
        val r = Routing.parseTomtom(json)
        assertTrue(r.hasTraffic)
        assertEquals(420.0, r.durationS, 0.0)
        assertEquals(360.0, r.noTrafficDurationS, 0.0)
        assertEquals(1112.0, r.tollDistanceM, 15.0)
        assertEquals(listOf(false, true, false), r.segments.map { it.toll })
        assertEquals(listOf("depart", "right", "arrive"), r.instructions.map { it.kind })
        assertEquals("Rue B", r.instructions[1].street)
        assertNull(r.tollPrice)
    }

    @Test fun tomtomUrl() {
        val q = RouteQuery(LatLng(48.0, 2.0), LatLng(45.0, 4.0), 5_000_000_000_000L, avoidTolls = true)
        val u = Routing.tomtomUrl("abc", q, 0)
        assertTrue(u.startsWith("https://api.tomtom.com/routing/1/calculateRoute/48.0,2.0:45.0,4.0/json?key=abc"))
        assertTrue(u.contains("traffic=true"))
        assertTrue(u.contains("sectionType=tollRoad"))
        assertTrue(u.contains("avoid=tollRoads"))
        assertTrue(u.contains("departAt=2128-"))
        assertTrue(Routing.tomtomUrl("abc", q.copy(departAt = 1000), 0).contains("departAt=now"))
    }

    @Test fun google() {
        val json = """{"routes":[{"distanceMeters":465000,"duration":"17000s","staticDuration":"16000s",
          "polyline":{"encodedPolyline":"_p~iF~ps|U_ulLnnqC"},
          "travelAdvisory":{"tollInfo":{"estimatedPrice":[{"currencyCode":"EUR","units":"38","nanos":400000000}]}},
          "legs":[{"steps":[
            {"distanceMeters":1000,"staticDuration":"120s","startLocation":{"latLng":{"latitude":38.5,"longitude":-120.2}},
             "navigationInstruction":{"maneuver":"DEPART","instructions":"Prendre la direction nord sur Rue X"}},
            {"distanceMeters":464000,"staticDuration":"15880s","startLocation":{"latLng":{"latitude":39.0,"longitude":-120.5}},
             "navigationInstruction":{"maneuver":"TURN_RIGHT","instructions":"Tourner à droite sur A6"}}]}]}]}"""
        val r = Routing.parseGoogle(json)
        assertEquals(38.4, r.tollPrice!!, 1e-6)
        assertEquals(17000.0, r.durationS, 0.0)
        assertEquals(16000.0, r.noTrafficDurationS, 0.0)
        assertEquals(listOf("depart", "right", "arrive"), r.instructions.map { it.kind })
        assertEquals("A6", r.instructions[1].street)
        assertEquals(2, r.segments.size)
        val body = org.json.JSONObject(Routing.googleBody(RouteQuery(LatLng(1.0, 2.0), LatLng(3.0, 4.0), 5_000_000_000_000L,
            energy = Energy.ELECTRIQUE), 0))
        assertEquals("TRAFFIC_AWARE_OPTIMAL", body.getString("routingPreference"))
        assertEquals("ELECTRIC", body.getJSONObject("routeModifiers").getJSONObject("vehicleInfo").getString("emissionType"))
        assertTrue(body.getString("departureTime").endsWith("Z"))
    }

    @Test fun arrivalIterationConverges() {
        // Trafic : 40 min avant 8 h 30, 25 min après.
        val arrival = 1_800_000_000_000L
        Routing.testRouter = { q ->
            val dur = if (q.departAt < arrival - 40 * 60_000L) 25 * 60.0 else 40 * 60.0
            Route("tomtom", true, 30_000.0, dur, 1500.0, emptyList(), emptyList(), 0.0, null, emptyList())
        }
        try {
            val r = Routing.routeForArrival(Settings(), LatLng(0.0, 0.0), LatLng(1.0, 1.0), arrival, 5, false, Energy.ESSENCE, 0)
            assertTrue(r.durationS == 40 * 60.0 || r.durationS == 25 * 60.0)
        } finally {
            Routing.testRouter = null
        }
    }
}
