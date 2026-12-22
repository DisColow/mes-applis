package fr.mesapplis.cap

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons.Filled as M
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Panel {
    data object None : Panel
    data object Search : Panel
    data object Settings : Panel
    data class AtPlace(val place: Place, val poi: Poi?) : Panel
    data class AtSign(val sign: MapSign) : Panel
    data class Plan(val to: Place, val from: LatLon) : Panel
}

class MainActivity : ComponentActivity() {
    private val engine get() = App.engine
    private var host: MapHost? = null

    private var panel by mutableStateOf<Panel>(Panel.None)
    private var granted by mutableStateOf(false)
    private var following by mutableStateOf(false)
    private var center by mutableStateOf<LatLon?>(null)
    private var zoom by mutableDoubleStateOf(0.0)
    private var tiles by mutableStateOf<List<Tile>>(emptyList())

    private var found by mutableStateOf<List<Place>>(emptyList())
    private var searching by mutableStateOf(false)
    private var searchError by mutableStateOf<String?>(null)
    private var searchJob: Job? = null

    private var cat by mutableStateOf<Cat?>(null)
    private var catBusy by mutableStateOf(false)
    private var catPois by mutableStateOf<List<Poi>>(emptyList())
    private var mapPois by mutableStateOf<List<Poi>>(emptyList())
    private var signs by mutableStateOf<List<MapSign>>(emptyList())
    private val poiTiles = HashMap<Tile, List<Poi>>()

    private var routes by mutableStateOf<List<Route>>(emptyList())
    private var selected by mutableIntStateOf(0)
    private var routing by mutableStateOf(false)
    private var routeError by mutableStateOf<String?>(null)
    private var routeJob: Job? = null
    private var adding by mutableStateOf(false)
    private var wantsFollow = true

    private val ask = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = Perms.location(this); engine.startLocation()
        if (!granted) toast("Sans la position, Cap montre la carte mais ne peut pas vous guider.")
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge()
        granted = Perms.location(this)
        setContent { Root() }
        host?.view?.onCreate(b)
        if (granted) engine.startLocation() else ask.launch(Perms.asked)
        engine.initVoice()
        if (b == null) handle(intent)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); handle(i) }
    override fun onStart() { super.onStart(); host?.view?.onStart(); engine.startLocation() }
    override fun onResume() { super.onResume(); host?.view?.onResume(); granted = Perms.location(this) }
    override fun onPause() { host?.view?.onPause(); super.onPause() }
    override fun onStop() { host?.view?.onStop(); engine.stopLocation(); super.onStop() }
    override fun onDestroy() { host?.view?.onDestroy(); super.onDestroy() }
    @Deprecated("Android") override fun onLowMemory() { super.onLowMemory(); host?.view?.onLowMemory() }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    private fun open(u: String) = try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } catch (_: ActivityNotFoundException) { toast("Aucune appli pour ouvrir ce lien.") }

    /** geo:48.85,2.35?q=…, google.navigation:q=… */
    private fun handle(i: Intent?) {
        val u = i?.takeIf { it.action == Intent.ACTION_VIEW }?.data?.schemeSpecificPart ?: return
        val raw = i.data.toString()
        val q = Regex("[?&:]q=([^&]*)").find(raw)?.groupValues?.get(1)?.let { Uri.decode(it.replace('+', ' ')) }
        fun ll(s: String?) = s?.let { Regex("^(-?\\d+(?:\\.\\d+)?),(-?\\d+(?:\\.\\d+)?)").find(it) }
            ?.let { LatLon(it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }?.takeIf { it.lat != 0.0 || it.lon != 0.0 }
        val p = ll(q) ?: if (q == null) ll(u) else null
        when {
            p != null -> { val label = q?.let { Regex("\\((.*)\\)").find(it)?.groupValues?.get(1) }
                if (label != null) show(Place(label, "", p)) else pointAt(p) }
            !q.isNullOrBlank() -> lifecycleScope.launch {
                val r = try { withContext(Dispatchers.IO) { Photon.parse(Net.get(Photon.searchUrl(q, engine.state.value.fix?.pos))) } } catch (e: Exception) { emptyList() }
                r.firstOrNull()?.let { show(it) } ?: toast("Adresse introuvable : $q")
            }
        }
    }

    // --- Actions ---

    private fun show(p: Place, poi: Poi? = null, move: Boolean = true) {
        wantsFollow = false
        panel = Panel.AtPlace(p, poi); host?.setPin(p.pos); if (move) host?.goTo(p.pos)
    }

    private fun pointAt(p: LatLon) {
        val temp = Place("Point sur la carte", "%.5f, %.5f".format(java.util.Locale.US, p.lat, p.lon), p)
        show(temp, move = false)
        lifecycleScope.launch {
            val r = try { withContext(Dispatchers.IO) { Photon.parse(Net.get(Photon.reverseUrl(p))).firstOrNull() } } catch (e: Exception) { null }
            if (r != null && dist(r.pos, p) < 150 && (panel as? Panel.AtPlace)?.place == temp) panel = Panel.AtPlace(Place(r.name, r.detail, p), null)
        }
    }

    private fun close() {
        routeJob?.cancel(); routes = emptyList(); routing = false; routeError = null
        panel = Panel.None
        host?.setPin(engine.state.value.destination?.pos)
    }

    private fun search(q: String) {
        searchJob?.cancel(); searchError = null
        if (q.trim().length < 3) { found = emptyList(); searching = false; return }
        searchJob = lifecycleScope.launch {
            delay(350); searching = true
            try { found = withContext(Dispatchers.IO) { Photon.parse(Net.get(Photon.searchUrl(q.trim(), engine.state.value.fix?.pos ?: center))) } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { searchError = "La recherche ne répond pas. Vérifiez la connexion." }
            searching = false
        }
    }

    /** Pendant le guidage : le long des 40 prochains km. Sinon : autour du centre de la carte, de plus en plus loin. */
    private fun pickCat(c: Cat) {
        if (cat == c) { cat = null; catPois = emptyList(); return }
        cat = c; catPois = emptyList(); catBusy = true; panel = Panel.None
        val st = engine.state.value
        lifecycleScope.launch {
            try {
                val r = st.route; val n = st.nav
                val list = withContext(Dispatchers.IO) {
                    if (r != null && n != null) {
                        val s = r.line.length - n.remaining; val e = minOf(r.line.length, s + 40_000)
                        val pts = generateSequence(s) { it + 400 }.takeWhile { it < e }.map { r.line.at(it) }.toList() + r.line.at(e)
                        Poi.parse(engine.overpass.query(Poi.alongQuery(c, pts, 600)))
                    } else {
                        val p = center ?: st.fix?.pos ?: return@withContext emptyList()
                        var out = emptyList<Poi>()
                        for (radius in listOf(1500, 6000, 20_000)) { out = Poi.parse(engine.overpass.query(Poi.aroundQuery(c, p, radius))); if (out.size >= 4) break }
                        out.sortedBy { dist(it.pos, p) }.take(60)
                    }
                }
                if (cat != c) return@launch
                catPois = list
                if (list.isEmpty()) toast("Rien trouvé pour « ${c.label} » dans les environs.")
                else if (r == null) host?.frame(list.take(12).map { it.pos } + listOfNotNull(center), 500, 300)
                else host?.frame(list.map { it.pos } + listOfNotNull(st.fix?.pos), 700, 500)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (cat == c) { cat = null; toast("Les serveurs OpenStreetMap ne répondent pas pour l'instant. Réessayez dans un moment.") } }
            finally { catBusy = false }
        }
    }

    private fun plan(to: Place) {
        val from = engine.state.value.fix?.pos
        if (from == null) { toast(if (granted) "Position pas encore trouvée. Patientez un instant." else "Autorisez la position pour calculer un itinéraire.")
            if (!granted) ask.launch(Perms.asked); return }
        plan(to, from)
    }

    private fun plan(to: Place, from: LatLon) {
        panel = Panel.Plan(to, from); routes = emptyList(); selected = 0; routing = true; routeError = null
        routeJob?.cancel()
        routeJob = lifecycleScope.launch {
            try {
                val f = engine.state.value.fix
                routes = engine.routes(from, to.pos, f?.heading?.takeIf { f.speed > 3 })
                host?.setPin(to.pos)
                val d = resources.displayMetrics
                host?.frame(routes.flatMap { it.line.points }, (100 * d.density).toInt(), (d.heightPixels * 0.55).toInt())
            } catch (e: CancellationException) { throw e }
            catch (e: Net.HttpError) { routeError = if (e.code == 400) "Aucun itinéraire trouvé vers ce lieu avec ces options." else "Le serveur d'itinéraires est indisponible pour l'instant." }
            catch (e: Exception) { routeError = "Le serveur d'itinéraires ne répond pas. Vérifiez la connexion." }
            routing = false
        }
    }

    private fun start(simulate: Boolean) {
        val p = panel as? Panel.Plan ?: return; val r = routes.getOrNull(selected) ?: return
        engine.store.addRecent(p.to)
        engine.start(r, p.to, simulate)
        panel = Panel.None; routes = emptyList(); cat = null; catPois = emptyList()
        host?.setPin(p.to.pos); host?.follow(true)
    }

    private fun go(p: Panel.AtPlace) {
        if (engine.state.value.route == null) { plan(p.place); return }
        adding = true
        lifecycleScope.launch {
            try { engine.addStop(p.place); panel = Panel.None; cat = null; catPois = emptyList(); host?.setPin(engine.state.value.destination?.pos); host?.follow(true) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { toast("Impossible de calculer le détour pour l'instant.") }
            adding = false
        }
    }

    private fun save(p: Place, what: String) = engine.store.update {
        when (what) {
            "home" -> it.copy(home = if (it.home?.pos == p.pos) null else p)
            "work" -> it.copy(work = if (it.work?.pos == p.pos) null else p)
            else -> it.copy(favorites = if (it.favorites.any { f -> f.pos == p.pos }) it.favorites.filter { f -> f.pos != p.pos } else it.favorites + p)
        }
    }

    private fun loadStyle(n: Boolean, done: (String) -> Unit) {
        lifecycleScope.launch {
            while (true) {
                try { done(withContext(Dispatchers.IO) { MapHost.styleJson(this@MainActivity, n) }); return@launch }
                catch (e: CancellationException) { throw e }
                catch (e: Exception) { toast("Carte indisponible : vérifiez la connexion."); delay(8000) }
            }
        }
    }

    // --- Écran ---

    @Composable
    private fun Root() {
        val st by engine.state.collectAsStateWithLifecycle()
        val prefs by engine.store.prefs.collectAsStateWithLifecycle()
        val nav = st.route != null
        var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) { while (true) { delay(60_000); clock = System.currentTimeMillis() } }
        val place = st.fix?.pos?.let { LatLon(Math.round(it.lat * 2) / 2.0, Math.round(it.lon * 2) / 2.0) } ?: LatLon(46.6, 2.4)
        val dark = when (prefs.theme) { Theme.LIGHT -> false; Theme.DARK -> true; Theme.AUTO -> remember(place, clock) { isNight(place, clock) } }

        CapTheme(dark) {
            val bitmaps = Icons.mapBitmaps()
            val h = remember { MapHost(this, bitmaps).also(::connect) }
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
                h.setNight(dark, ::loadStyle)
            }
            LaunchedEffect(nav) { if (nav) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (nav) h.follow(true) else { h.setPin(null); if (following) h.follow(false) } }
            LaunchedEffect(st.fix, granted) {
                val f = st.fix ?: return@LaunchedEffect
                h.fix(st.shown ?: f.pos, st.heading, f.accuracy); h.zoomFor(f.speed)
                if (wantsFollow) { wantsFollow = false; h.follow(nav) }
            }
            val planning = panel is Panel.Plan
            LaunchedEffect(routes, selected, st.route, st.nav, planning) {
                val r = st.route
                if (planning) h.setRoutes(routes, selected, 0.0)
                else h.setRoutes(listOfNotNull(r), 0, if (r != null && st.nav != null) r.line.length - st.nav!!.remaining else 0.0)
            }
            // Panneaux visibles, recalculés quand la carte bouge ou que des données arrivent.
            LaunchedEffect(tiles, st.mapVersion, prefs.showSigns, prefs.modes, prefs.possibleRight) {
                signs = if (tiles.isEmpty() || !prefs.showSigns) emptyList() else withContext(Dispatchers.Default) { mapSigns(prefs) }
                h.setSigns(signs)
            }
            LaunchedEffect(tiles, prefs.showPois) {
                if (prefs.showPois) loadPois() else mapPois = emptyList()
            }
            LaunchedEffect(mapPois, catPois, cat, zoom > 17.2, nav && following) {
                h.setPois(if (cat != null) catPois else mapPois.filter { zoom > 17.2 || !it.minor }.let { l ->
                    // En roulant, on garde seulement ce qui sert à un conducteur.
                    if (nav && following) l.filter { it.cat in setOf(Cat.FUEL, Cat.CHARGE, Cat.PARKING, Cat.REST) && !it.minor } else l }, cat != null)
            }

            Box(Modifier.fillMaxSize()) {
                AndroidView({ h.view }, Modifier.fillMaxSize())
                Overlays(st, prefs, nav)
                when (val p = panel) {
                    Panel.Search -> { SearchScreen(prefs, found, searching, searchError, st.fix?.pos ?: center, ::search, { pickCat(it) },
                        { show(it) }) { close() } }
                    Panel.Settings -> SettingsScreen(prefs, remember { engine.tiles.size() }, engine.store::update,
                        { engine.tiles.clear(); poiTiles.clear(); toast("Données effacées. Elles seront retéléchargées au besoin.") },
                        { engine.speak("Dans 200 mètres, tournez à droite. Dos d'âne dans 100 mètres. Priorité à droite.") }, ::open) { close() }
                    else -> {}
                }
                BackHandler(panel != Panel.None || cat != null) { if (panel != Panel.None) close() else { cat = null; catPois = emptyList() } }
            }
        }
    }

    private fun connect(h: MapHost) {
        host = h
        h.onView = { c, z, t -> center = c; zoom = z; tiles = t; if (t.isNotEmpty()) engine.view(t) }
        h.onFollow = { following = it }
        h.onLongPress = { if (panel !is Panel.Plan) pointAt(it) }
        h.onRoute = { selected = it }
        h.onPoi = { id -> (catPois + mapPois).firstOrNull { it.id == id }?.let { show(Place(it.name, it.address.orEmpty(), it.pos), it, move = false) } }
        h.onSign = { id, k -> signs.firstOrNull { it.node.id == id && it.kind == k }?.let { panel = Panel.AtSign(it) } }
        h.onEmpty = { if (panel is Panel.AtPlace || panel is Panel.AtSign) close() }
    }

    private fun mapSigns(prefs: Prefs): List<MapSign> {
        val g = engine.graph
        val vis = tiles.toSet()
        fun seen(n: Node) = Tile.of(n.pos, Engine.Z) in vis
        val out = ArrayList<MapSign>()
        for (n in g.nodes.values) if (n.tags.isNotEmpty() && seen(n)) for (s in Signs.of(n.tags)) {
            // Tout est montré sur la carte, même ce qui n'est pas annoncé ; sauf les barrières d'accès privés.
            if (s.kind == Kind.BARRIER && g.armsAt(n.id).none { it.way.rank > 0 }) continue
            out += MapSign(n, s.kind, s.value, true)
        }
        for (n in Signs.priorityRightJunctions(g, prefs.possibleRight)) if (seen(n) && out.none { it.node === n && it.kind == Kind.SIGNALS })
            out += MapSign(n, Kind.PRIORITY_RIGHT, null, false)
        return out
    }

    private suspend fun loadPois() = coroutineScope {
        val want = tiles
        mapPois = want.flatMap { poiTiles[it].orEmpty() }.distinctBy { it.id }
        want.filter { it !in poiTiles }.chunked(2).forEach { two ->
            two.map { t -> async(Dispatchers.IO) { t to try { Poi.parse(engine.tiles.load("lieux", t)) } catch (e: Exception) { null } } }.awaitAll()
                .forEach { (t, l) -> if (l != null) poiTiles[t] = l }
            mapPois = want.flatMap { poiTiles[it].orEmpty() }.distinctBy { it.id }
        }
        if (poiTiles.size > 30) poiTiles.keys.filter { it !in want }.take(15).forEach { poiTiles.remove(it) }
    }

    @Composable
    private fun BoxScope.Overlays(st: State, prefs: Prefs, nav: Boolean) {
        var sheet by remember { mutableIntStateOf(0) }
        val hasSheet = panel is Panel.AtPlace || panel is Panel.AtSign || panel is Panel.Plan
        val driving = nav || (st.fix?.speed ?: 0.0) > 2.5
        // Haut : recherche ou consigne de guidage.
        Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().widthIn(max = 560.dp)) {
            if (nav) Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) { NavBanner(st) }
            else if (panel !is Panel.Plan) Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                SearchBar(cat?.label ?: "Où va-t-on ?", { found = emptyList(); panel = Panel.Search }, if (cat != null) ({ cat = null; catPois = emptyList() }) else null) { panel = Panel.Settings } }
            if (panel !is Panel.Plan && (!nav || !following)) CategoryChips(cat, ::pickCat)
            if (catBusy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp))
            if (driving && !hasSheet) Box(Modifier.padding(start = 10.dp, top = 8.dp)) { UpcomingSigns(st) }
            if (!nav && !driving && !hasSheet && cat == null && zoom in 9.0..14.5)
                Surface(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp), shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
                    Text("Zoomez pour voir les panneaux et les lieux", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 13.sp) }
        }
        // Bas : vitesse, boutons, puis panneau.
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).onSizeChanged { sheet = it.height }) {
            if (panel !is Panel.Plan) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
                .then(if (hasSheet || nav) Modifier else Modifier.navigationBarsPadding().padding(bottom = 12.dp)), verticalAlignment = Alignment.Bottom) {
                if (driving) SpeedBox(st)
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.End) {
                    if (st.signsLoading || st.signsError && tiles.isNotEmpty()) Surface(shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
                        Text(if (st.signsLoading) "Chargement des panneaux…" else "Panneaux indisponibles ici", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 12.sp) }
                    if (!following) Round(M.MyLocation, "Revenir à ma position", MaterialTheme.colorScheme.primary) {
                        if (!granted) ask.launch(Perms.asked) else if (st.fix == null) toast("Recherche de la position…") else { if (nav) { cat = null; catPois = emptyList() }; host?.follow(nav) } }
                }
            }
            when (val p = panel) {
                is Panel.AtPlace -> PlaceSheet(p.place, p.poi, st.fix?.pos, nav, adding, prefs, { go(p) }, { save(p.place, it) }, ::open) { close() }
                is Panel.AtSign -> SignSheet(p.sign.node, p.sign.kind, p.sign.value, p.sign.certain, ::open) { close() }
                is Panel.Plan -> RouteSheet(p.to, routes, selected, routing, routeError, prefs, { t -> engine.store.update { it.copy(travel = t) }; plan(p.to, p.from) },
                    { f -> engine.store.update(f); plan(p.to, p.from) }, { selected = it }, { start(false) }, { start(true) }, { plan(p.to, p.from) }) { close() }
                else -> if (nav) NavBar(st, prefs.voice, { engine.store.update { it.copy(voice = !it.voice) } },
                    { st.route?.let { r -> host?.frame(r.line.points, 700, 500) } }) { cat = null; catPois = emptyList(); engine.stop() }
            }
        }
    }
}
