package fr.mesapplis.cap

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs

class App : Application() {
    override fun onCreate() { super.onCreate(); engine = Engine(this) }
    companion object { lateinit var engine: Engine }
}

data class Fix(val pos: LatLon, val speed: Double, val heading: Double?, val accuracy: Double, val time: Long)

/** Signalisation à venir, avec la distance qui nous en sépare (négative ou nulle : on est dedans). */
data class Upcoming(val alert: Alert, val distance: Double)

data class NavInfo(
    val maneuver: Maneuver, val then: Maneuver?, val toNext: Double, val remaining: Double, val seconds: Double, val arrived: Boolean
)

data class State(
    val fix: Fix? = null,
    val shown: LatLon? = null,          // position recalée sur la route
    val heading: Double = 0.0,
    val street: String? = null,
    val limit: Int? = null,
    val speeding: Boolean = false,
    val upcoming: List<Upcoming> = emptyList(),
    val dangerZone: Double? = null,     // mètres restants dans la zone
    val nav: NavInfo? = null,
    val route: Route? = null,
    val destination: Place? = null,
    val via: Place? = null,             // étape à faire en chemin
    val rerouting: Boolean = false,
    val simulating: Boolean = false,
    val signsLoading: Boolean = false,
    val signsError: Boolean = false,
    val mapVersion: Int = 0,            // change quand de nouvelles données de signalisation arrivent
)

/** Le cœur de l'appli : position, données routières, guidage, voix. Survit à l'écran (service au premier plan). */
class Engine(private val app: Application) {
    val store = Store(app)
    val state = MutableStateFlow(State())
    val overpass = Overpass()
    val tiles = TileStore(File(app.cacheDir, "osm"), overpass)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    /** Tout l'état ci-dessous n'est touché que depuis ce fil. */
    private val single = Executors.newSingleThreadExecutor { Thread(it, "cap-moteur") }.asCoroutineDispatcher()
    private val io = Dispatchers.IO.limitedParallelism(2)

    private val loaded = LinkedHashMap<Tile, OsmData>()
    private val pending = HashSet<Tile>()
    private val failed = HashMap<Tile, Long>()
    @Volatile var graph = RoadGraph(emptyList()); private set
    private var guidance: Guidance? = null
    private var path: RoadPath? = null
    private var pathAlerts: List<Alert> = emptyList()
    private var pathKey: Any? = null
    private var lastWay: Way? = null
    private var odometer = 0.0
    private var lastFix: Fix? = null
    private val zones = HashMap<String, Double>()         // zone -> kilométrage de sortie
    private val spoken = HashMap<String, Double>()        // alerte -> kilométrage de l'annonce
    private var lastReroute = 0L
    private var lastBeep = 0L
    private var simulation: Job? = null

    init {
        scope.launch(Dispatchers.IO) { tiles.trim() }
    }

    // --- Position ---

    private val locations = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var listening = false
    private val listener = object : LocationListener {
        override fun onLocationChanged(l: Location) { if (simulation == null) onLocation(l) }
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Ancien Android") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    }
    private var lastGps = 0L

    @SuppressLint("MissingPermission")
    fun startLocation() {
        if (listening || !Perms.location(app)) return
        listening = true
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            if (p !in locations.allProviders) continue
            try {
                locations.getLastKnownLocation(p)?.let { if (state.value.fix == null) onLocation(it) }
                locations.requestLocationUpdates(p, 1000L, 0f, listener, app.mainLooper)
            } catch (_: SecurityException) { } catch (_: IllegalArgumentException) { }
        }
    }

    /** Écran fermé et pas de guidage : on coupe le GPS. */
    fun stopLocation() {
        if (!listening || state.value.route != null) return
        listening = false
        locations.removeUpdates(listener)
    }

    private fun onLocation(l: Location) {
        val now = System.currentTimeMillis()
        // Le réseau ne sert que tant que le GPS n'a rien donné.
        if (l.provider == LocationManager.GPS_PROVIDER) lastGps = now else if (now - lastGps < 15_000) return
        push(Fix(LatLon(l.latitude, l.longitude), if (l.hasSpeed()) l.speed.toDouble() else 0.0,
            if (l.hasBearing() && (!l.hasSpeed() || l.speed > 1)) l.bearing.toDouble() else null,
            if (l.hasAccuracy()) l.accuracy.toDouble() else 20.0, now))
    }

    fun push(f: Fix) { scope.launch(single) { step(f) } }

    // --- Une seconde de conduite ---

    private fun step(f: Fix) {
        val prefs = store.prefs.value
        lastFix?.let { odometer += dist(it.pos, f.pos).coerceAtMost(500.0) }
        lastFix = f
        val g = guidance
        var say = g?.update(f.pos, f.speed, f.accuracy, f.heading)
        needTiles(f, g)

        var shown = f.pos; var heading = f.heading ?: state.value.heading
        var here: Step? = null
        val alerts: List<Upcoming>
        val motor = g == null || prefs.travel.motor
        if (g != null && !g.offRoute) {
            shown = g.snapped
            if (f.speed > 1 || f.heading == null) heading = g.route.line.bearingAt(g.s)
            refreshRoutePath(g, prefs)
            here = path?.at(g.s)
            alerts = pathAlerts.map { Upcoming(it, it.s - g.s) }
        } else {
            val at = Paths.locate(graph, f.pos, f.heading, lastWay)
            lastWay = at?.segment?.way
            if (at != null && at.distance < 25 && f.heading != null && f.speed > 1.5) {
                shown = at.point
                val p = Paths.ahead(graph, at, 2500.0)
                here = p.steps.firstOrNull()
                alerts = Paths.alerts(graph, p, prefs.possibleRight).map { Upcoming(it, it.s) }
            } else {
                alerts = emptyList()
                if (at != null) here = Step(0, 0, at.segment.way, at.forward, 0.0, 0.0)
            }
        }
        val limit = if (motor) here?.way?.maxspeed(here.forward) else null
        val kmh = f.speed * 3.6
        val speeding = limit != null && kmh > limit + prefs.margin

        state.value.via?.let { v ->
            if (g != null && g.s > g.route.line.nearest(v.pos).s - 30) {
                state.update { it.copy(via = null) }; say = join(say, "Étape atteinte : ${v.name}")
            }
        }

        // Zones de danger : gardées jusqu'au bout, même une fois le radar dépassé.
        for (u in alerts) if (u.alert.kind == Kind.DANGER_ZONE && u.distance <= 0)
            zones.putIfAbsent(u.alert.id, odometer + u.distance + (u.alert.end - u.alert.s))
        zones.values.removeAll { it < odometer }
        val zoneLeft = if (prefs.mode(Kind.DANGER_ZONE) == Mode.OFF || !motor) null else zones.values.maxOrNull()?.minus(odometer)

        val horizon = maxOf(400.0, f.speed * 30)
        val upcoming = if (!motor) emptyList() else alerts.filter {
            prefs.mode(it.alert.kind) != Mode.OFF && it.distance > 0 && it.distance < horizon && it.alert.id !in zones
        }
        if (motor) say = join(say, announce(upcoming, f.speed, prefs))
        if (speeding && prefs.beepSpeeding && f.time - lastBeep > 12_000) { lastBeep = f.time; beep() }
        say?.let(::speak)

        val nav = g?.let { NavInfo(it.next, it.then, it.toNext, it.remaining, it.seconds, it.arrived) }
        state.update {
            it.copy(fix = f, shown = shown, heading = heading, street = here?.way?.name, limit = limit, speeding = speeding,
                upcoming = upcoming.take(4), dangerZone = zoneLeft, nav = nav)
        }
        if (g != null && g.offRoute) reroute(f)
    }

    private fun join(a: String?, b: String?) = listOfNotNull(a, b).joinToString(". ").ifEmpty { null }

    /** Choisit ce qui mérite d'être dit maintenant : environ 8 secondes avant, au moins 60 m. */
    private fun announce(up: List<Upcoming>, speed: Double, prefs: Prefs): String? {
        spoken.values.removeAll { odometer - it > 3000 }
        val reach = maxOf(60.0, speed * 8)
        val due = up.filter { prefs.mode(it.alert.kind) == Mode.SPEAK && it.distance <= reach && it.alert.id !in spoken && speed > 1.5 }
        if (due.isEmpty()) return null
        due.forEach { spoken[it.alert.id] = odometer }
        // Une série de dos d'âne n'est annoncée qu'une fois ; pas plus de deux annonces d'un coup.
        val fresh = due.distinctBy { it.alert.spoken }.filter { u ->
            val k = "type:" + u.alert.spoken
            (spoken[k]?.let { odometer - it < maxOf(80.0, speed * 6) } != true).also { spoken[k] = odometer }
        }.take(2)
        if (fresh.isEmpty()) return null
        return fresh.joinToString(". ") { u ->
            u.alert.spoken + if (u.distance > 70) " dans ${spokenDistance(u.distance)}" else ""
        }
    }

    // --- Données routières ---

    private fun refreshRoutePath(g: Guidance, prefs: Prefs) {
        // Recalcul quand de nouvelles données arrivent, ou tous les 1500 m.
        val key = listOf(graph, g, (g.s / 1500).toInt(), prefs.possibleRight)
        if (key == pathKey) return
        pathKey = key
        val p = Paths.matchRoute(graph, g.route.line, maxOf(0.0, g.s - 200), minOf(g.route.line.length, g.s + 7000))
        path = p; pathAlerts = Paths.alerts(graph, p, prefs.possibleRight)
    }

    private fun needTiles(f: Fix, g: Guidance?) {
        val want = LinkedHashSet<Tile>()
        want += Tile.of(f.pos, Z)
        if (g != null) {
            var s = g.s
            while (s < minOf(g.route.line.length, g.s + 6000)) { want += Tile.of(g.route.line.at(s), Z); s += 300 }
        } else if (f.heading != null) {
            for (d in 1..4) want += Tile.of(offset(f.pos, f.heading, d * 500.0), Z)
        }
        want.forEach(::fetch)
        // On ne garde en mémoire que ce qui est proche (le reste est sur le disque).
        if (loaded.size > 40) {
            val far = loaded.keys.filter { it !in want }.sortedByDescending { dist(it.center, f.pos) }.take(loaded.size - 30)
            loaded.keys.removeAll(far.toSet()); graph = RoadGraph(loaded.values)
        }
    }

    private fun offset(p: LatLon, h: Double, d: Double): LatLon {
        val r = Math.toRadians(h)
        return LatLon(p.lat + d * Math.cos(r) / METERS_PER_DEG, p.lon + d * Math.sin(r) / (METERS_PER_DEG * Math.cos(Math.toRadians(p.lat))))
    }

    /** Demande les tuiles visibles à l'écran (pour afficher la signalisation sur la carte). */
    fun view(list: List<Tile>) { scope.launch(single) { list.sortedBy { t -> dist(t.center, list[list.size / 2].center) }.forEach(::fetch) } }

    private fun fetch(t: Tile) {
        if (t in loaded || t in pending) return
        if ((failed[t] ?: 0) > System.currentTimeMillis() - 30_000) return
        pending += t
        state.update { it.copy(signsLoading = true) }
        scope.launch(io) {
            val data = try { parseOsm(tiles.load("routes", t)) } catch (e: Exception) { null }
            withContext(single) {
                pending -= t
                if (data != null) { loaded[t] = data; failed -= t; graph = RoadGraph(loaded.values) }
                else failed[t] = System.currentTimeMillis()
                state.update { it.copy(signsLoading = pending.isNotEmpty(), signsError = data == null,
                    mapVersion = it.mapVersion + if (data != null) 1 else 0) }
            }
        }
    }

    // --- Itinéraire ---

    suspend fun routes(from: LatLon, to: LatLon, heading: Double?, alternates: Int = 2, via: LatLon? = null): List<Route> = withContext(Dispatchers.IO) {
        val body = Valhalla.request(listOfNotNull(from, via, to), store.prefs.value.options, heading, alternates)
        Valhalla.parse(Net.post(Valhalla.URL, body, "application/json"))
    }

    fun start(route: Route, to: Place, simulate: Boolean, via: Place? = null) {
        scope.launch(single) {
            guidance = Guidance(route, store.prefs.value.travel); pathKey = null; path = null; pathAlerts = emptyList()
            spoken.clear(); zones.clear()
            state.update { it.copy(route = route, destination = to, via = via, simulating = simulate, rerouting = false, nav = null) }
            simulation?.cancel(); simulation = null
            if (simulate) simulation = simulate(route) else state.value.fix?.let(::step)
        }
        app.startForegroundService(Intent(app, NavService::class.java))
    }

    fun stop() {
        scope.launch(single) {
            guidance = null; path = null; pathAlerts = emptyList(); pathKey = null; zones.clear()
            simulation?.cancel(); simulation = null
            state.update { it.copy(route = null, destination = null, via = null, nav = null, simulating = false, rerouting = false,
                upcoming = emptyList(), dangerZone = null) }
            tts?.stop()
        }
        app.stopService(Intent(app, NavService::class.java))
    }

    private fun reroute(f: Fix) {
        val to = state.value.destination ?: return
        val now = System.currentTimeMillis()
        if (state.value.rerouting || now - lastReroute < 8000) return
        lastReroute = now
        state.update { it.copy(rerouting = true) }
        val old = guidance
        scope.launch {
            val r = try { routes(f.pos, to.pos, f.heading, 0, state.value.via?.pos).first() } catch (e: Exception) { null }
            withContext(single) {
                if (guidance === old && r != null) {
                    guidance = Guidance(r, store.prefs.value.travel); pathKey = null
                    state.update { it.copy(route = r) }
                }
                state.update { it.copy(rerouting = false) }
            }
        }
    }

    /** Ajoute un détour pendant le guidage. */
    suspend fun addStop(p: Place) {
        val f = lastFix ?: return; val to = state.value.destination ?: return
        val r = routes(f.pos, to.pos, f.heading, 0, p.pos).first()
        start(r, to, state.value.simulating, p)
    }

    /** Parcourt l'itinéraire tout seul, en respectant à peu près les limitations : pour voir ce que donnera le trajet. */
    private fun simulate(r: Route): Job = scope.launch {
        var s = 0.0; var v = 0.0
        while (isActive && s < r.line.length) {
            val limit = (state.value.limit ?: 50) / 3.6
            // Ralentit dans les virages.
            val curve = abs(turn(r.line.bearingAt(s), r.line.bearingAt(minOf(r.line.length, s + 25))))
            val target = if (curve > 50) 5.0 else if (curve > 25) 9.0 else limit * 0.95
            v += (target - v).coerceIn(-3.5, 2.0)
            s = minOf(r.line.length, s + v)
            push(Fix(r.line.at(s), v, r.line.bearingAt(s), 4.0, System.currentTimeMillis()))
            delay(1000)
        }
    }

    // --- Voix ---

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attrs).build()

    fun initVoice() {
        if (tts != null) return
        tts = TextToSpeech(app) { ok ->
            if (ok == TextToSpeech.SUCCESS) {
                tts?.language = Locale.FRANCE
                tts?.setAudioAttributes(attrs)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { audio.abandonAudioFocusRequest(focus) }
                    @Deprecated("Ancien Android") override fun onError(id: String?) { audio.abandonAudioFocusRequest(focus) }
                })
                ttsReady = true
            }
        }
    }

    fun speak(t: String) {
        if (!store.prefs.value.voice || !ttsReady) return
        audio.requestAudioFocus(focus)
        tts?.speak(t, TextToSpeech.QUEUE_ADD, null, "cap")
    }

    private fun beep() = try {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 200)
        scope.launch { delay(500); tone.release() }
        Unit
    } catch (_: RuntimeException) { }

    companion object { const val Z = 14 }
}

object Perms {
    fun location(c: Context) = c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    val asked: Array<String> = if (Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
}
