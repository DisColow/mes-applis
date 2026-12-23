package fr.mesapplis.depart

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Guidage pas à pas : suit la position GPS sur l'itinéraire, annonce les manœuvres à voix haute,
 * prévient des priorités à droite, stops et cédez-le-passage, et recalcule si on sort de la route.
 * L'écran reste allumé pendant le guidage.
 */
class NavActivity : Activity(), LocationListener {

    companion object {
        /** Pour les captures : itinéraire, carrefours et positions simulés. */
        var testRoute: Route? = null
        var testHazards: List<Hazard> = emptyList()
        var testRoads: List<List<LatLng>> = emptyList()
        var testNow: (() -> Long)? = null
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var map: MapView
    private lateinit var arrow: ManeuverView
    private lateinit var distText: TextView
    private lateinit var streetText: TextView
    private lateinit var thenText: TextView
    private lateinit var hazardBox: LinearLayout
    private lateinit var hazardText: TextView
    private lateinit var etaText: TextView
    private lateinit var remainText: TextView
    private lateinit var speedText: TextView
    private lateinit var statusText: TextView
    private lateinit var muteBtn: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var muted = false
    private var tone: ToneGenerator? = null

    private var dest: Place? = null
    private var trip: Trip? = null
    private var nav: Navigator? = null
    private var routing = false
    private var lastReroute = 0L
    private var fetchedUntil = 0.0
    private var fetching = false
    private val roads = ArrayList<List<LatLng>>()

    private fun now() = testNow?.invoke() ?: System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        trip = store.trip(intent.getLongExtra("trip", -1))
        dest = trip?.dest ?: intent.getStringExtra("name")?.let {
            Place(it, intent.getDoubleExtra("lat", 0.0), intent.getDoubleExtra("lng", 0.0))
        }
        setContentView(build())
        muted = !store.settings.voice
        updateMute()
        if (testRoute != null) {
            startWith(testRoute!!, null)
            nav?.addHazards(testHazards)
            roads.addAll(testRoads)
            return
        }
        if (dest == null) { finish(); return }
        tts = TextToSpeech(this) { st ->
            if (st == TextToSpeech.SUCCESS) {
                tts?.language = Locale.FRANCE
                tts?.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                ttsReady = true
            }
        }
        tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull()
        statusText.text = "Recherche de la position GPS…"
        startGps()
    }

    override fun onDestroy() {
        super.onDestroy()
        mover?.cancel()
        runCatching { getSystemService(LocationManager::class.java)?.removeUpdates(this) }
        tts?.shutdown()
        tone?.release()
        handler.removeCallbacksAndMessages(null)
    }

    // ---------- Interface ----------

    private fun build(): View {
        val root = FrameLayout(this)
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        root.setBackgroundColor(if (ui.night) 0xFF161A21.toInt() else 0xFFE9EEF2.toInt())
        map = MapView(this).apply { follow = true }
        root.addView(map, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        val top = ui.vbox()
        // Bandeau de la prochaine manœuvre.
        val banner = ui.hbox().apply {
            background = ui.rounded(0xFF0E5C4C.toInt(), 18)
            setPadding(ui.px(12), ui.px(12), ui.px(16), ui.px(12))
        }
        arrow = ManeuverView(this)
        banner.addView(arrow, LinearLayout.LayoutParams(ui.px(64), ui.px(64)))
        val texts = ui.vbox()
        distText = ui.tv("", 30f, Color.WHITE, true)
        streetText = ui.tv("", 17f, 0xFFDDF3EE.toInt())
        texts.addView(distText)
        texts.addView(streetText)
        banner.addView(texts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
        top.addView(banner, ui.lp())
        thenText = ui.tv("", 14f, Color.WHITE, true).apply {
            background = ui.rounded(0xFF0A4438.toInt(), 12)
            setPadding(ui.px(14), ui.px(6), ui.px(14), ui.px(6))
            visibility = View.GONE
        }
        top.addView(thenText, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = ui.px(6) })
        // Alerte carrefour.
        hazardBox = ui.hbox().apply {
            background = ui.rounded(0xFFFFF4D6.toInt(), 14, ui.red)
            setPadding(ui.px(14), ui.px(10), ui.px(14), ui.px(10))
            visibility = View.GONE
        }
        hazardText = ui.tv("", 17f, 0xFF7A1A12.toInt(), true)
        hazardBox.addView(hazardText)
        top.addView(hazardBox, ui.lp(top = 8))
        statusText = ui.tv("", 14f, ui.fg).apply {
            background = ui.rounded(ui.card, 12)
            setPadding(ui.px(14), ui.px(8), ui.px(14), ui.px(8))
            visibility = View.GONE
        }
        top.addView(statusText, ui.lp(top = 8))
        root.addView(top, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP).apply {
            setMargins(ui.px(12), ui.px(10), ui.px(12), 0)
        })

        // Barre du bas : heure d'arrivée, reste, vitesse, son, quitter.
        val bottom = ui.hbox().apply {
            background = ui.rounded(ui.card, 20)
            setPadding(ui.px(16), ui.px(12), ui.px(12), ui.px(12))
            elevation = ui.px(6f)
        }
        val left = ui.vbox()
        etaText = ui.tv("—", 24f, ui.fg, true)
        remainText = ui.tv("", 14f, ui.muted)
        left.addView(etaText)
        left.addView(remainText)
        bottom.addView(left, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        speedText = ui.tv("", 18f, ui.fg, true).apply {
            gravity = Gravity.CENTER
            background = ui.rounded(ui.card, 26, ui.line)
        }
        bottom.addView(speedText, LinearLayout.LayoutParams(ui.px(52), ui.px(52)))
        muteBtn = ui.tv("", 20f, ui.accentText).apply {
            gravity = Gravity.CENTER
            setOnClickListener { muted = !muted; updateMute(); tts?.stop() }
        }
        bottom.addView(muteBtn, LinearLayout.LayoutParams(ui.px(52), ui.px(52)).apply { leftMargin = ui.px(6) })
        bottom.addView(ui.tv("✕", 20f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = ui.rounded(ui.red, 26)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(ui.px(52), ui.px(52)).apply { leftMargin = ui.px(6) })
        root.addView(bottom, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply {
            setMargins(ui.px(12), 0, ui.px(12), ui.px(12))
        })
        return root
    }

    private fun updateMute() {
        muteBtn.text = if (muted) "🔇" else "🔊"
    }

    private fun status(s: String?) {
        statusText.text = s ?: ""
        statusText.visibility = if (s.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    // ---------- GPS ----------

    @SuppressLint("MissingPermission")
    private fun startGps() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }
        val lm = getSystemService(LocationManager::class.java) ?: return
        runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this) }
        runCatching { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 0f, this) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startGps()
        else status("Le guidage a besoin de la localisation.")
    }

    private var lastGps = 0L
    private var arrivedDone = false

    override fun onLocationChanged(l: Location) {
        // Le GPS a la priorité ; la position réseau ne sert qu'en attendant le premier point GPS.
        if (l.provider == LocationManager.GPS_PROVIDER) lastGps = now()
        else if (now() - lastGps < 10_000) return
        onPosition(LatLng(l.latitude, l.longitude), if (l.hasSpeed()) l.speed.toDouble() else 0.0,
            if (l.hasAccuracy()) l.accuracy.toDouble() else 30.0,
            if (l.hasBearing() && l.speed > 2) l.bearing.toDouble() else null)
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    /** Nouvelle position (GPS, ou simulée dans les tests). */
    fun onPosition(pos: LatLng, speed: Double, accuracy: Double = 10.0, bearing: Double? = null) {
        val n = nav
        if (n == null) {
            if (!routing) computeRoute(pos)
            return
        }
        val st = n.update(pos, speed, accuracy)
        render(st, speed, bearing)
        for (s in st.speak) say(s, s.startsWith("Attention") || s.startsWith("Stop") || s.startsWith("Cédez"))
        if (st.offRoute && !routing && now() - lastReroute > 12_000) {
            lastReroute = now()
            status("Recalcul de l'itinéraire…")
            say("Recalcul de l'itinéraire.")
            computeRoute(pos)
        }
        if (st.arrived && !arrivedDone) {
            arrivedDone = true
            status("Tu es arrivé 🎉")
            // La voiture est maintenant garée à destination : le prochain départ partira d'ici.
            dest?.let { d -> if (testRoute == null) store.settings = store.settings.copy(
                car = Place(d.name.substringBefore(","), pos.lat, pos.lng), carAt = now()) }
        }
        maybeFetchHazards(st.along)
    }

    // ---------- Itinéraire ----------

    private fun computeRoute(from: LatLng) {
        val d = dest ?: return
        routing = true
        status(if (nav == null) "Calcul de l'itinéraire…" else "Recalcul de l'itinéraire…")
        val avoid = trip?.avoidTolls ?: false
        val energy = trip?.let { store.vehicle(it.vehicleId).energy } ?: Energy.ESSENCE
        Thread {
            val r = runCatching { Routing.route(store.settings, RouteQuery(from, d.pos, now(), avoid, energy), now()) }
            runOnUiThread {
                routing = false
                r.onSuccess { startWith(it, from) }
                    .onFailure { status("Itinéraire impossible : ${it.message ?: "pas de réseau"}. Nouvel essai bientôt…"); lastReroute = now() }
            }
        }.start()
    }

    private fun startWith(route: Route, from: LatLng?) {
        val first = nav == null
        nav = Navigator(route)
        fetchedUntil = 0.0
        map.points = route.points
        map.tollFlags = ""
        status(null)
        if (first) {
            val p = route
            say("C'est parti. ${Planner.duration(p.durationS).replace(" h ", " heure ")} de route, arrivée vers ${Planner.time(now() + (p.durationS * 1000).toLong())}.")
        }
        from?.let { onPosition(it, 0.0) }
    }

    /** Télécharge les carrefours des 3 prochains kilomètres, par morceaux, en avançant. */
    private fun maybeFetchHazards(along: Double) {
        val n = nav ?: return
        if (!store.settings.hazards || testRoute != null || fetching) return
        if (along + 1500 < fetchedUntil || fetchedUntil >= n.total) return
        val from = fetchedUntil.coerceAtLeast(along - 50)
        val to = (from + 3000).coerceAtMost(n.total)
        val line = ArrayList<LatLng>()
        var d = from
        while (d <= to) { line += Geo.pointAt(n.pts, n.cum, d); d += 40.0 }
        fetching = true
        Thread {
            val res = runCatching {
                val (nodes, ways) = Priority.parse(Priority.fetch(line))
                Priority.analyze(nodes, ways, n.pts, n.cum, from, to) to ways.mapNotNull { w ->
                    w.nodes.mapNotNull { nodes[it]?.pos }.takeIf { it.size > 1 }
                }
            }
            runOnUiThread {
                fetching = false
                if (nav !== n) return@runOnUiThread
                res.onSuccess { (hz, rs) ->
                    n.addHazards(hz)
                    roads.addAll(rs)
                    while (roads.size > 600) roads.removeAt(0)
                    fetchedUntil = to
                }.onFailure { fetchedUntil = from + 500 } // on réessaiera un peu plus loin
            }
        }.start()
    }

    // ---------- Affichage et voix ----------

    private var shownNext: Any? = "-"
    private var mover: ValueAnimator? = null

    /** Déplace la carte en douceur entre deux positions GPS (au lieu d'un saut chaque seconde). */
    private fun moveMap(to: LatLng, heading: Double, span: Double) {
        val from = map.position
        mover?.cancel()
        if (from == null || !Anim.on() || Geo.distance(from, to) > 400) {
            map.position = to; map.heading = heading; map.span = span; map.invalidate(); return
        }
        val h0 = map.heading
        val dh = Geo.turn(h0, heading)
        val s0 = map.span
        mover = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener {
                val f = it.animatedValue as Float
                map.position = LatLng(from.lat + (to.lat - from.lat) * f, from.lng + (to.lng - from.lng) * f)
                map.heading = (h0 + dh * f + 360) % 360
                map.span = s0 + (span - s0) * f
                map.invalidate()
            }
            start()
        }
    }

    private fun render(st: NavState, speed: Double, gpsBearing: Double?) {
        val next = st.next
        // Nouvelle manœuvre : le bandeau glisse depuis la droite.
        val key = if (st.arrived) "arrive" else next
        if (key !== shownNext) {
            if (shownNext != "-") { Anim.slideIn(arrow, ui.px(40f)); Anim.slideIn(distText, ui.px(60f)); Anim.slideIn(streetText, ui.px(80f)) }
            shownNext = key
        }
        if (st.arrived) {
            arrow.kind = "arrive"
            distText.text = "Arrivée"
            streetText.text = dest?.name?.substringBefore(",") ?: ""
        } else if (next != null) {
            arrow.exit = next.exit
            arrow.kind = next.kind
            arrow.invalidate()
            distText.text = Planner.distance(st.toNext)
            streetText.text = Navigator.label(next).replace("\n", " · ")
        }
        val after = nav?.route?.instructions?.let { list ->
            val i = list.indexOf(next)
            list.getOrNull(i + 1)?.takeIf { next != null && it.along - next.along < 150 && it.kind != "arrive" }
        }
        thenText.text = after?.let { "Puis ${Navigator.action(it)}" } ?: ""
        thenText.visibility = if (after != null) View.VISIBLE else View.GONE

        val hz = st.nextHazard
        if (hz != null && st.toHazard < 300) {
            if (hazardBox.visibility != View.VISIBLE && Anim.on()) {
                // L'alerte tombe du bandeau puis pulse pour attirer l'œil.
                hazardBox.alpha = 0f
                hazardBox.translationY = -ui.px(24f)
                hazardBox.animate().alpha(1f).translationY(0f).setDuration(280).setInterpolator(Anim.ease)
                    .withEndAction { Anim.pulse(hazardBox) }.start()
            }
            hazardBox.visibility = View.VISIBLE
            hazardText.text = "⚠ ${hz.kind.short} dans ${Planner.distance(st.toHazard)}"
        } else hazardBox.visibility = View.GONE

        etaText.text = Planner.time(now() + (st.remainingS * 1000).toLong())
        remainText.text = "${Planner.distance(st.remainingM)} · ${Planner.duration(st.remainingS)}"
        speedText.text = "${(speed * 3.6).roundToInt()}"

        map.hazards = nav?.hazards() ?: emptyList()
        map.roads = roads
        map.passed = nav?.let { n -> n.pts.indices.lastOrNull { n.cum[it] <= st.along } ?: 0 } ?: 0
        moveMap(
            st.snapped.takeIf { !st.offRoute } ?: st.pos,
            gpsBearing?.takeIf { st.offRoute } ?: st.heading,
            if (speed > 22) 1100.0 else if (speed > 14) 700.0 else 420.0,
        )
    }

    private fun say(text: String, alert: Boolean = false) {
        if (muted) return
        if (alert) tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
        if (ttsReady) tts?.speak(text, if (alert) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, text.hashCode().toString())
    }
}
