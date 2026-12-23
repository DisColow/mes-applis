package fr.mesapplis.depart

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Captures d'écran de l'appli (pour le README), avec des trajets fictifs sur de vrais itinéraires.
 * Lancer avec : PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
 * Les images sont écrites dans app/build/preview.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 21)
    private val out = File("build/preview").apply { mkdirs() }
    private fun at(d: LocalDate, h: Int, m: Int = 0) = LocalDateTime.of(d, LocalTime.of(h, m)).atZone(zone).toInstant().toEpochMilli()
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()
    private val now get() = at(today, 6, 55)

    private val essence = Vehicle(1, "Ma Clio", Energy.ESSENCE, 6.2, 5.3, 7.1, 1.82)
    private val ev = Vehicle(2, "Mégane électrique", Energy.ELECTRIQUE, 13.0, 15.5, 21.5, 0.25, 60.0, 85)

    private fun setUpStore() {
        val ctx = RuntimeEnvironment.getApplication()
        val store = Store(ctx)
        store.vehicles = listOf(essence, ev)
        store.settings = Settings(provider = "tomtom", tomtomKey = "demo", calendarId = 3,
            home = Place("12 rue de la Convention, Paris", 48.8412, 2.2945),
            car = Place("Rue de Javel", 48.8431, 2.2851), carAt = now - 14 * 3_600_000L, vehicleId = 1)
        // Orléans : vrai itinéraire (OSRM), présenté comme calculé avec le trafic.
        val o = Routing.parseOsrm(res("osrm_orleans.json"))
        val orleans = o.copy(provider = "tomtom", hasTraffic = true, durationS = o.durationS + 11 * 60, noTrafficDurationS = o.durationS)
        val t1 = Trip(201, Place("CHR d'Orléans, 14 avenue de l'Hôpital, Orléans", 47.9030, 1.9093), null, true,
            at(today, 9, 30), 20, 4, 1, false, note = "Rendez-vous cardiologue")
        val p1 = Planner.plan(t1, orleans, essence, 0.10, 5, now - 20 * 60_000,
            noToll = orleans.copy(durationS = orleans.durationS + 23 * 60, segments = orleans.segments.map { it.copy(toll = false) }))
        val paris = Routing.parseOsrm(res("osrm_paris.json"))
        val t2 = Trip(202, Place("Musée Carnavalet, rue des Francs-Bourgeois, Paris", 48.8606, 2.3622), null, true,
            at(today.plusDays(1), 14, 0), 10, 2, 2, false, note = "Visite avec Léa")
        val p2 = Planner.plan(t2, paris.copy(provider = "tomtom", hasTraffic = true, durationS = paris.durationS + 240), ev, 0.10, 5, now)
        store.trips = listOf(t1.copy(plan = p1, calendarIds = listOf(11, 12, 13)), t2.copy(plan = p2, inCalendar = false))
    }

    @Before fun setUp() {
        Anim.enabled = false
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        MainActivity.testNow = { now }
        NavActivity.testNow = { now }
        setUpStore()
    }

    @After fun tearDown() {
        org.robolectric.shadows.ShadowChoreographer.reset()
        MainActivity.testNow = null
        NavActivity.testNow = null
        NavActivity.testRoute = null
    }

    private fun layout(root: View) {
        val dm = root.resources.displayMetrics
        root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, dm.widthPixels, dm.heightPixels)
    }

    private fun <T : View> find(v: View, cls: Class<T>, test: (T) -> Boolean = { true }): T? {
        if (cls.isInstance(v) && test(cls.cast(v)!!)) return cls.cast(v)
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), cls, test)?.let { return it }
        return null
    }

    private fun save(root: View, name: String, scrollToEnd: Boolean = false) {
        val dm = root.resources.displayMetrics
        layout(root)
        if (scrollToEnd) {
            find(root, android.widget.ScrollView::class.java)?.let { it.scrollTo(0, it.getChildAt(0).height) }
        }
        val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shoot(name: String, scrollToEnd: Boolean = false, prepare: (MainActivity) -> Unit = {}) {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val act = ctl.get()
        prepare(act)
        save(act.window.decorView, name, scrollToEnd)
        ctl.pause().stop().destroy()
    }

    @Test fun accueil() = shoot("accueil")

    @Test fun trajet() = shoot("trajet") { it.showDetail(201) }

    @Test fun trajetSuite() = shoot("trajet-suite", scrollToEnd = true) { it.showDetail(201) }

    @Test fun trajetElectrique() = shoot("trajet-electrique") { it.showDetail(202) }

    @Test fun nouveauTrajet() = shoot("nouveau-trajet") { a ->
        val st = MainActivity.EditorState.new(Store(a), now).copy(
            dest = Place("Gare de Versailles-Chantiers, Versailles", 48.795, 2.135), query = "gare de versailles chantiers",
            date = today, time = LocalTime.of(18, 45), prep = 10, walk = 4)
        a.openEditor(st)
    }

    @Test fun nouveauTrajetSuite() = shoot("nouveau-trajet-suite", scrollToEnd = true) { a ->
        a.openEditor(MainActivity.EditorState.new(Store(a), now).copy(
            dest = Place("Gare de Versailles-Chantiers, Versailles", 48.795, 2.135), query = "gare de versailles chantiers",
            date = today, time = LocalTime.of(18, 45), prep = 10, walk = 4))
    }

    /** Toucher un bouton du formulaire ne doit pas ramener en haut de la page. */
    @Test fun defilementGarde() {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = ctl.get()
        a.openEditor(MainActivity.EditorState.new(Store(a), now).copy(prep = 10))
        val root = a.window.decorView
        layout(root)
        val sv = find(root, android.widget.ScrollView::class.java)!!
        sv.scrollTo(0, 700)
        org.junit.Assert.assertEquals(700, sv.scrollY)
        // Bouton « + » du temps de préparation.
        find(root, android.widget.TextView::class.java) { it.text == "+" }!!.performClick()
        layout(root)
        root.viewTreeObserver.dispatchOnPreDraw()
        val sv2 = find(root, android.widget.ScrollView::class.java)!!
        org.junit.Assert.assertNotSame(sv, sv2)
        org.junit.Assert.assertEquals(700, sv2.scrollY)
        org.junit.Assert.assertNotNull(find(root, android.widget.TextView::class.java) { it.text == "15 min" })
        ctl.pause().stop().destroy()
    }

    /** Images à intervalle régulier (16 ms), pour suivre une animation pas à pas. */
    private fun stepFrames() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
    }

    /** Transition animée : l'ancien écran reste le temps de partir, puis il est retiré. */
    @Test fun transitionAnimee() {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = ctl.get()
        layout(a.window.decorView)
        val root = a.findViewById<android.widget.FrameLayout>(android.R.id.content).getChildAt(0) as android.view.ViewGroup
        org.junit.Assert.assertEquals(1, root.childCount)
        Anim.enabled = true
        stepFrames()
        val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        a.showSettings()
        org.junit.Assert.assertEquals(2, root.childCount)
        repeat(50) { looper.idleFor(java.time.Duration.ofMillis(16)) }
        org.junit.Assert.assertEquals(1, root.childCount)
        org.junit.Assert.assertEquals(0f, root.getChildAt(0).translationX, 0.01f)
        org.junit.Assert.assertEquals(1f, root.getChildAt(0).alpha, 0.01f)
        @Suppress("DEPRECATION") a.onBackPressed()
        org.junit.Assert.assertEquals(2, root.childCount)
        repeat(50) { looper.idleFor(java.time.Duration.ofMillis(16)) }
        org.junit.Assert.assertEquals(1, root.childCount)
        org.junit.Assert.assertNotNull(find(root, android.widget.TextView::class.java) { it.text.startsWith("PROCHAIN DÉPART") })
        Anim.enabled = false
        ctl.pause().stop().destroy()
    }

    /** Images successives d'une transition (accueil → trajet → retour), assemblées en GIF pour le README. */
    @Test fun animationImages() {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = ctl.get()
        val root = a.window.decorView
        layout(root)
        val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val dir = File(out, "anim").apply { deleteRecursively(); mkdirs() }
        var n = 0
        fun frames(ms: Int) {
            repeat(ms / 40) {
                save(root, "anim/f%03d".format(n++))
                looper.idleFor(java.time.Duration.ofMillis(40))
            }
        }
        Anim.enabled = true
        stepFrames()
        frames(1200)
        a.showDetail(201)
        frames(1800)
        @Suppress("DEPRECATION") a.onBackPressed()
        frames(1000)
        Anim.enabled = false
        org.junit.Assert.assertTrue(dir.list()!!.size > 50)
        ctl.pause().stop().destroy()
    }

    @Test fun vehicules() = shoot("vehicules") { it.showVehicles() }

    @Test fun reglages() = shoot("reglages") { it.showSettings() }

    @Config(qualifiers = "w400dp-h860dp-night-xxhdpi")
    @Test fun sombre() = shoot("sombre")

    /** Guidage en ville, à l'approche d'une priorité à droite. */
    @Test fun guidage() {
        val route = Routing.parseOsrm(res("osrm_paris.json")).copy(provider = "tomtom", hasTraffic = true)
        val n = Navigator(route)
        // Position : sur la rue Saint-Antoine, avant le virage suivant.
        val turn = route.instructions.first { it.street == "Rue Madame de Sévigné" }
        val posAlong = turn.along - 230
        val pos = Geo.pointAt(n.pts, n.cum, posAlong)
        NavActivity.testRoute = route
        NavActivity.testHazards = listOf(Hazard(1, Geo.pointAt(n.pts, n.cum, posAlong + 95), posAlong + 95, HazardKind.PRIORITE_DROITE))
        NavActivity.testRoads = crossStreets(n)
        val ctl = Robolectric.buildActivity(NavActivity::class.java).setup()
        val act = ctl.get()
        // Quelques positions pour que la carte suive la route.
        for (d in listOf(-60.0, -40.0, -20.0, 0.0)) act.onPosition(Geo.pointAt(n.pts, n.cum, posAlong + d), 8.5)
        act.onPosition(pos, 8.5)
        save(act.window.decorView, "guidage")
        ctl.pause().stop().destroy()
    }

    /** Rues transversales fictives, pour habiller la carte du guidage. */
    private fun crossStreets(n: Navigator): List<List<LatLng>> {
        val out = ArrayList<List<LatLng>>()
        var d = 40.0
        while (d < n.total) {
            val c = Geo.pointAt(n.pts, n.cum, d)
            val b = Math.toRadians(Geo.bearingAt(n.pts, n.cum, d) + 90)
            val dx = 140 * Math.sin(b) / (111_320.0 * Math.cos(Math.toRadians(c.lat)))
            val dy = 140 * Math.cos(b) / 110_540.0
            out += listOf(LatLng(c.lat - dy, c.lng - dx), LatLng(c.lat + dy, c.lng + dx))
            d += 110.0
        }
        out += n.pts.map { LatLng(it.lat, it.lng) }
        return out
    }

    /** Les notifications, présentées comme sur l'écran verrouillé. */
    @Test fun notifications() {
        val ctx = RuntimeEnvironment.getApplication()
        val ui = Ui(ctx)
        val store = Store(ctx)
        val t = store.trip(201)!!
        val s = store.settings
        val root = ui.vbox(16).apply { setBackgroundColor(0xFF20313A.toInt()) }
        val p = t.plan!!
        val later = p.copy(walkStart = p.walkStart - 7 * 60_000, driveStart = p.driveStart - 7 * 60_000, driveS = p.driveS + 7 * 60)
        root.addView(ui.tv(Planner.time(later.walkStart).replace(" h ", ":"), 64f, Color.WHITE).apply { gravity = Gravity.CENTER }, ui.lp(top = 30))
        root.addView(ui.tv("lundi 21 décembre", 16f, Color.WHITE).apply { gravity = Gravity.CENTER }, ui.lp(bottom = 26))
        fun notif(title: String, body: String, time: String, action: String? = null) {
            root.addView(ui.vbox(14).apply {
                background = ui.rounded(0xF2FFFFFF.toInt(), 22)
                addView(ui.tv("Départ · $time", 12f, 0xFF5B6575.toInt()))
                addView(ui.tv(title, 15f, 0xFF1E2330.toInt(), true), ui.lp(top = 4))
                addView(ui.tv(body, 14f, 0xFF3A4252.toInt()), ui.lp(top = 2))
                if (action != null) addView(ui.tv(action, 14f, ui.accent, true), ui.lp(top = 10))
            }, ui.lp(bottom = 10))
        }
        val (t1, b1) = Reminders.text(Reminders.EARLY, t.copy(plan = later), s)
        val (t2, b2) = Reminders.text(Reminders.PREP, t.copy(plan = later), s)
        val (_, b3) = Reminders.trafficChange(t.plan!!, later, "CHR d'Orléans")!!
        val (t4, b4) = Reminders.text(Reminders.WALK, t.copy(plan = later), s)
        notif(t4, b4, Planner.time(later.walkStart), "GUIDER")
        notif(t2, b2, Planner.time(later.walkStart - t.prepMin * 60_000L))
        notif(t1, b1, Planner.time(later.walkStart - (t.prepMin + 10) * 60_000L))
        notif("Trafic : départ avancé", b3, Planner.time(later.walkStart - (t.prepMin + 25) * 60_000L))
        save(root, "notifications")
    }
}
