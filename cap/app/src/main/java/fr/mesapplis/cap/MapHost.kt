package fr.mesapplis.cap

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.RectF
import android.location.Location
import android.view.Gravity
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.OnCameraTrackingChangedListener
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.interpolate
import org.maplibre.android.style.expressions.Expression.linear
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.zoom
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.io.File

private fun LatLon.ll() = LatLng(lat, lon)
private fun LatLon.pt() = Point.fromLngLat(lon, lat)

/** Signalisation posée sur la carte. */
class MapSign(val node: Node, val kind: Kind, val value: String?, val certain: Boolean)

/** La carte MapLibre et ses calques : itinéraire, panneaux, lieux, position. */
@SuppressLint("MissingPermission")
class MapHost(private val ctx: Context, private val poiIcons: Map<Cat, Bitmap>) {
    val view: MapView
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private var night: Boolean? = null
    private var following = false
    private var navigating = false
    private var located = false

    var onView: (center: LatLon, zoom: Double, tiles: List<Tile>) -> Unit = { _, _, _ -> }
    var onPoi: (String) -> Unit = {}
    var onSign: (Long, Kind) -> Unit = { _, _ -> }
    var onRoute: (Int) -> Unit = {}
    var onLongPress: (LatLon) -> Unit = {}
    var onEmpty: () -> Unit = {}
    var onFollow: (Boolean) -> Unit = {}

    // Dernier contenu demandé, à remettre après un changement de style.
    private var signs: List<MapSign> = emptyList()
    private var pois: List<Poi> = emptyList()
    private var results = false
    private var routes: List<Route> = emptyList()
    private var selected = 0
    private var progress = 0.0
    private var pin: LatLon? = null

    init {
        MapLibre.getInstance(ctx)
        view = MapView(ctx)
        view.getMapAsync { m ->
            map = m
            m.uiSettings.apply {
                isAttributionEnabled = true; attributionGravity = Gravity.BOTTOM or Gravity.START
                isLogoEnabled = false; isCompassEnabled = true; compassGravity = Gravity.TOP or Gravity.END
                val d = ctx.resources.displayMetrics.density
                setCompassMargins(0, (150 * d).toInt(), (16 * d).toInt(), 0); setAttributionMargins((8 * d).toInt(), 0, 0, (4 * d).toInt())
            }
            m.cameraPosition = lastCamera ?: CameraPosition.Builder().target(LatLng(46.6, 2.4)).zoom(5.0).build()
            m.addOnCameraIdleListener { report() }
            m.addOnMapLongClickListener { onLongPress(LatLon(it.latitude, it.longitude)); true }
            m.addOnMapClickListener { click(m.projection.toScreenLocation(it)); true }
            night?.let { loadStyle(it) }
        }
    }

    private fun report() {
        val m = map ?: return
        val z = m.cameraPosition.zoom; val t = m.cameraPosition.target ?: return
        lastCamera = m.cameraPosition
        val b = m.projection.visibleRegion.latLngBounds
        val tiles = if (z < 14.5) emptyList() else Tile.covering(b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast, Engine.Z)
            .sortedBy { dist(it.center, LatLon(t.latitude, t.longitude)) }.take(6)
        onView(LatLon(t.latitude, t.longitude), z, tiles)
    }

    private fun click(p: PointF) {
        val m = map ?: return
        val d = 14 * ctx.resources.displayMetrics.density
        val box = RectF(p.x - d, p.y - d, p.x + d, p.y + d)
        m.queryRenderedFeatures(box, "cap-signs").firstOrNull()?.let {
            onSign(it.getStringProperty("id").toLong(), Kind.valueOf(it.getStringProperty("kind"))); return }
        m.queryRenderedFeatures(box, "cap-pois").firstOrNull()?.let { onPoi(it.getStringProperty("id")); return }
        m.queryRenderedFeatures(box, "cap-alt").firstOrNull()?.let { onRoute(it.getNumberProperty("i").toInt()); return }
        onEmpty()
    }

    fun setNight(n: Boolean, load: (Boolean, (String) -> Unit) -> Unit) {
        loader = load
        if (night == n) return
        night = n
        if (map != null) loadStyle(n)
    }
    private var loader: (Boolean, (String) -> Unit) -> Unit = { _, _ -> }

    private fun loadStyle(n: Boolean) = loader(n) { json ->
        val m = map ?: return@loader
        if (night == n) m.setStyle(Style.Builder().fromJson(json)) { s -> style = s; located = false; setup(s, n) }
    }

    private fun setup(s: Style, n: Boolean) {
        val firstLabel = s.layers.firstOrNull { it is SymbolLayer }?.id
        fun line(id: String, source: String, color: String, w: Float, op: Float = 1f) {
            val l = LineLayer(id, source).withProperties(
                lineColor(color), lineOpacity(op), lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND),
                lineWidth(interpolate(linear(), zoom(), stop(8, w * 0.5f), stop(14, w), stop(18, w * 2.2f))))
            if (firstLabel != null) s.addLayerBelow(l, firstLabel) else s.addLayer(l)
        }
        for (id in listOf("cap-alt", "cap-route", "cap-done", "cap-signs", "cap-pois", "cap-pin")) s.addSource(GeoJsonSource(id))
        line("cap-alt-case", "cap-alt", if (n) "#3a4652" else "#6b7a89", 9f)
        line("cap-alt", "cap-alt", if (n) "#7d90a3" else "#b9c6d3", 6f)
        line("cap-route-case", "cap-route", if (n) "#083b8a" else "#0b3f91", 11f)
        line("cap-route", "cap-route", if (n) "#5aa2ff" else "#2f7df6", 7.5f)
        line("cap-done", "cap-done", if (n) "#66707a" else "#9aa5b1", 7.5f)

        for ((c, b) in poiIcons) s.addImage("poi-${c.name}", b)
        for (k in Kind.entries) s.addImage(SignArt.key(k), SignArt.bitmap(k))
        s.addImage("pin", Icons.pin(ctx))

        s.addLayer(SymbolLayer("cap-pois", "cap-pois").withProperties(
            iconImage(get("icon")), iconSize(interpolate(linear(), zoom(), stop(13, 0.62f), stop(17, 0.85f))),
            symbolSortKey(get("rank")), iconPadding(1f),
            textField(get("name")), textFont(arrayOf("Noto Sans Regular")), textSize(11.5f), textOffset(arrayOf(0f, 1.25f)),
            textAnchor(Property.TEXT_ANCHOR_TOP), textMaxWidth(8f), textOptional(true),
            textColor(if (n) "#dfe6ec" else "#28323c"), textHaloColor(if (n) "#12181e" else "#ffffff"), textHaloWidth(1.4f)))
        s.addLayer(SymbolLayer("cap-signs", "cap-signs").withProperties(
            iconImage(get("icon")), symbolSortKey(get("rank")), iconPadding(0f),
            iconSize(interpolate(linear(), zoom(), stop(15, 0.42f), stop(18, 0.78f))),
            iconAllowOverlap(Expression.step(zoom(), literal(false), stop(17, true)))))
        s.addLayer(SymbolLayer("cap-pin", "cap-pin").withProperties(
            iconImage("pin"), iconAnchor(Property.ICON_ANCHOR_BOTTOM), iconAllowOverlap(true), iconIgnorePlacement(true)))
        drawSigns(); drawPois(); drawRoutes(); drawPin()
        lastFix?.let { fix(it.first, it.second, it.third) }
        if (navigating || following) follow(navigating)
    }

    private fun src(id: String) = style?.getSourceAs<GeoJsonSource>(id)

    fun setSigns(l: List<MapSign>) { signs = l; drawSigns() }
    private fun drawSigns() {
        val s = style ?: return
        src("cap-signs")?.setGeoJson(FeatureCollection.fromFeatures(signs.map {
            val key = SignArt.key(it.kind, it.value)
            if (s.getImage(key) == null) s.addImage(key, SignArt.bitmap(it.kind, it.value))
            Feature.fromGeometry(it.node.pos.pt()).apply {
                addStringProperty("icon", key); addStringProperty("id", it.node.id.toString())
                addStringProperty("kind", it.kind.name); addNumberProperty("rank", it.kind.ordinal) }
        }))
    }

    /** [results] : résultats d'une recherche, montrés à tous les niveaux de zoom. */
    fun setPois(l: List<Poi>, results: Boolean) { pois = l; this.results = results; drawPois() }
    private fun drawPois() {
        val s = style ?: return
        src("cap-pois")?.setGeoJson(FeatureCollection.fromFeatures(pois.map {
            Feature.fromGeometry(it.pos.pt()).apply {
                addStringProperty("icon", "poi-${it.cat.name}"); addStringProperty("id", it.id)
                addStringProperty("name", if (it.named) it.name else ""); addNumberProperty("rank", it.cat.ordinal + if (it.named) 0 else 50) }
        }))
        (s.getLayer("cap-pois") as? SymbolLayer)?.setProperties(iconAllowOverlap(results))
        // Les quelques lieux du fond de carte feraient doublon avec les nôtres.
        for (l in s.layers) if (l.id.startsWith("poi")) l.setProperties(visibility(if (pois.isEmpty()) Property.VISIBLE else Property.NONE))
    }

    fun setRoutes(l: List<Route>, sel: Int, s: Double) {
        if (l === routes && sel == selected && Math.abs(s - progress) < 3) return
        routes = l; selected = sel; progress = s; drawRoutes()
    }
    private fun drawRoutes() {
        fun f(p: List<LatLon>) = Feature.fromGeometry(LineString.fromLngLats(p.map { it.pt() }))
        src("cap-alt")?.setGeoJson(FeatureCollection.fromFeatures(routes.mapIndexedNotNull { i, r ->
            if (i == selected) null else f(r.line.points).apply { addNumberProperty("i", i) } }))
        val r = routes.getOrNull(selected)
        val none = FeatureCollection.fromFeatures(emptyList())
        if (r == null) { src("cap-route")?.setGeoJson(none); src("cap-done")?.setGeoJson(none) }
        else {
            src("cap-route")?.setGeoJson(f(r.line.slice(progress, r.line.length)))
            if (progress > 5) src("cap-done")?.setGeoJson(f(r.line.slice(maxOf(0.0, progress - 2000), progress))) else src("cap-done")?.setGeoJson(none)
        }
    }

    fun setPin(p: LatLon?) { pin = p; drawPin() }
    private fun drawPin() { src("cap-pin")?.setGeoJson(FeatureCollection.fromFeatures(listOfNotNull(pin?.let { Feature.fromGeometry(it.pt()) }))) }

    // --- Position et caméra ---

    private var lastFix: Triple<LatLon, Double, Double>? = null

    fun fix(p: LatLon, heading: Double, accuracy: Double) {
        lastFix = Triple(p, heading, accuracy)
        val m = map ?: return; val s = style ?: return
        val lc = m.locationComponent
        if (!located) {
            if (!Perms.location(ctx)) return
            lc.activateLocationComponent(LocationComponentActivationOptions.builder(ctx, s).useDefaultLocationEngine(false)
                .locationComponentOptions(LocationComponentOptions.builder(ctx).foregroundDrawable(R.drawable.ic_me).gpsDrawable(R.drawable.ic_me)
                    .bearingDrawable(R.drawable.ic_empty).accuracyAlpha(0.12f).trackingGesturesManagement(true)
                    .trackingAnimationDurationMultiplier(1.1f).build()).build())
            lc.isLocationComponentEnabled = true
            lc.renderMode = RenderMode.GPS
            lc.addOnCameraTrackingChangedListener(object : OnCameraTrackingChangedListener {
                override fun onCameraTrackingDismissed() { following = false; onFollow(false) }
                override fun onCameraTrackingChanged(mode: Int) {}
            })
            located = true
            if (following) follow(navigating)
        }
        lc.forceLocationUpdate(Location("cap").apply {
            latitude = p.lat; longitude = p.lon; bearing = heading.toFloat(); this.accuracy = accuracy.toFloat(); time = System.currentTimeMillis() })
    }

    /** Suit la position. En guidage : carte inclinée, dans le sens de la marche, position en bas de l'écran. */
    fun follow(nav: Boolean) {
        following = true; navigating = nav; onFollow(true)
        val m = map ?: return; if (!located) return
        val lc = m.locationComponent
        val h = view.height.toDouble()
        lc.setCameraMode(if (nav) CameraMode.TRACKING_GPS else CameraMode.TRACKING, 600, if (nav) 17.2 else 16.5, if (nav) null else 0.0,
            if (nav) 52.0 else 0.0, null)
        lc.paddingWhileTracking(if (nav) doubleArrayOf(0.0, h * 0.42, 0.0, 0.0) else doubleArrayOf(0.0, 0.0, 0.0, 0.0), 300)
    }

    /** Plus on roule vite, plus on voit loin. */
    fun zoomFor(speed: Double) {
        val m = map ?: return; if (!following || !navigating || !located) return
        val z = when { speed < 9 -> 17.3; speed < 17 -> 16.7; speed < 26 -> 15.8; else -> 15.0 }
        if (Math.abs(m.cameraPosition.zoom - z) > 0.25) m.locationComponent.zoomWhileTracking(z, 1500)
    }

    fun unfollow() { following = false; navigating = false; onFollow(false); if (located) map?.locationComponent?.cameraMode = CameraMode.NONE }

    fun goTo(p: LatLon, zoom: Double = 16.5) {
        unfollow(); map?.animateCamera(CameraUpdateFactory.newCameraPosition(
            CameraPosition.Builder().target(p.ll()).zoom(zoom).tilt(0.0).bearing(0.0).padding(0.0, 0.0, 0.0, 0.0).build()), 700)
    }

    /** Cadre une liste de points, en laissant la place aux panneaux de l'interface. */
    fun frame(pts: List<LatLon>, top: Int, bottom: Int) {
        if (pts.size < 2) { pts.firstOrNull()?.let { goTo(it) }; return }
        unfollow()
        val b = LatLngBounds.Builder().includes(pts.map { it.ll() }).build()
        val side = (40 * ctx.resources.displayMetrics.density).toInt()
        map?.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(map!!.cameraPosition).padding(0.0, 0.0, 0.0, 0.0).tilt(0.0).bearing(0.0).build()))
        map?.animateCamera(CameraUpdateFactory.newLatLngBounds(b, side, top, side, bottom), 700)
    }

    companion object {
        private var lastCamera: CameraPosition? = null

        /** Fond de carte OpenFreeMap, avec les noms en français ; gardé en cache pour démarrer hors connexion. */
        fun styleJson(ctx: Context, night: Boolean): String {
            val name = if (night) "dark" else "liberty"
            val f = File(ctx.filesDir, "style-$name.json")
            if (f.exists() && System.currentTimeMillis() - f.lastModified() < 7L * 86_400_000) return f.readText()
            return try {
                Net.get("https://tiles.openfreemap.org/styles/$name").replace("\"name_en\"", "\"name:fr\"").also { f.writeText(it) }
            } catch (e: Exception) { if (f.exists()) f.readText() else throw e }
        }
    }
}
