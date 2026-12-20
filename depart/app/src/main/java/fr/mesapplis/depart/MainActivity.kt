package fr.mesapplis.depart

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

class MainActivity : Activity() {

    companion object {
        /** Pour les captures (tests) : heure fixe. */
        var testNow: (() -> Long)? = null
        private const val REQ_START = 1
        private const val REQ_CALENDAR = 2
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var root: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private val stack = ArrayList<() -> View>()

    private fun now() = testNow?.invoke() ?: System.currentTimeMillis()
    private val zone get() = ZoneId.systemDefault()

    // ---------- Cycle de vie ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        Reminders.channels(this)
        root = FrameLayout(this).apply { setBackgroundColor(ui.bg) }
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(root)
        if (testNow == null) {
            Trips.cleanup(this)
            askStartPermissions()
        }
        val tripId = intent?.getLongExtra("trip", -1) ?: -1
        go { home() }
        store.trip(tripId)?.let { t -> go { detail(t.id) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val id = intent.getLongExtra("trip", -1)
        store.trip(id)?.let { t -> stack.clear(); go { home() }; go { detail(t.id) } }
    }

    override fun onResume() {
        super.onResume()
        refreshScreen()
        handler.postDelayed(ticker, 30_000)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (stack.size == 1) refreshScreen()
            handler.postDelayed(this, 30_000)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1)
            refreshScreen()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    /** Ouvre un écran (empilé : le bouton retour revient au précédent). */
    fun go(builder: () -> View) {
        stack += builder
        refreshScreen()
    }

    private fun replace(builder: () -> View) {
        if (stack.isNotEmpty()) stack.removeAt(stack.size - 1)
        go(builder)
    }

    private fun back() {
        @Suppress("DEPRECATION")
        onBackPressed()
    }

    fun refreshScreen() {
        val b = stack.lastOrNull() ?: return
        root.removeAllViews()
        root.addView(b(), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    private fun askStartPermissions() {
        val want = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) want += Manifest.permission.POST_NOTIFICATIONS
        val missing = want.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), REQ_START)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CALENDAR && CalendarSync.canWrite(this)) {
            val s = store.settings
            if (s.calendarId < 0) {
                CalendarSync.calendars(this).firstOrNull { it.name == it.account }?.let { store.settings = s.copy(calendarId = it.id) }
                    ?: CalendarSync.calendars(this).firstOrNull()?.let { store.settings = s.copy(calendarId = it.id) }
            }
        }
        refreshScreen()
    }

    private fun bg(work: () -> Unit) = Thread { work() }.start()

    // ---------- Gabarit commun ----------

    private fun page(title: String, showBack: Boolean = true, actions: List<Pair<String, () -> Unit>> = emptyList(),
                     fill: (LinearLayout) -> Unit): View {
        val outer = ui.vbox()
        val bar = ui.hbox().apply { setPadding(ui.px(8), ui.px(10), ui.px(12), ui.px(6)) }
        if (showBack) bar.addView(ui.tv("‹", 30f, ui.accentText).apply {
            setPadding(ui.px(10), 0, ui.px(12), ui.px(4))
            setOnClickListener { back() }
        })
        bar.addView(ui.tv(title, if (showBack) 20f else 26f, ui.fg, true).apply {
            if (!showBack) setPadding(ui.px(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        for ((label, action) in actions) bar.addView(ui.tv(label, 14f, ui.accentText, true).apply {
            setPadding(ui.px(10), ui.px(8), ui.px(6), ui.px(8))
            setOnClickListener { action() }
        })
        outer.addView(bar)
        val content = ui.vbox().apply { setPadding(ui.px(16), ui.px(4), ui.px(16), ui.px(32)) }
        fill(content)
        outer.addView(ScrollView(this).apply { addView(content); isFillViewport = true }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        return outer
    }

    // ---------- Accueil ----------

    private fun home(): View = page("Départ", showBack = false,
        actions = listOf("Véhicules" to { go { vehicles() } }, "Réglages" to { go { settings() } })) { c ->
        val trips = store.trips.filter { it.plan != null && it.plan.arrival > now() - 30 * 60_000 }.sortedBy { it.plan!!.prepStart }
        if (trips.isEmpty()) {
            c.addView(ui.card(20).apply {
                addView(ui.tv("Aucun trajet prévu", 18f, ui.fg, true))
                addView(ui.tv("Indique où tu dois être et à quelle heure : Départ calcule quand commencer à te " +
                    "préparer, quand marcher jusqu'à la voiture et quand démarrer, selon le trafic. " +
                    "Il te le rappelle, bloque le temps dans ton agenda et te guide jusqu'au bout.", 14f, ui.muted),
                    ui.lp(top = 6))
            }, ui.lp(top = 8))
        } else {
            val first = trips.first()
            c.addView(tripCard(first, big = true), ui.lp(top = 6))
            if (trips.size > 1) {
                c.addView(ui.section("Ensuite"))
                trips.drop(1).forEach { c.addView(tripCard(it, big = false), ui.lp(bottom = 10)) }
            }
        }
        c.addView(ui.button("＋  Nouveau trajet") { openEditor(EditorState.new(store, now())) }, ui.lp(top = 18))
        c.addView(ui.hbox().apply {
            addView(ui.button("Depuis l'agenda", primary = false) { pickFromAgenda() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(View(this@MainActivity), LinearLayout.LayoutParams(ui.px(10), 1))
            addView(ui.button("Partir maintenant", primary = false) {
                openEditor(EditorState.new(store, now()).copy(arriveBy = false, leaveNow = true))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }, ui.lp(top = 10))
        c.addView(carCard(), ui.lp(top = 18))
    }

    private fun status(p: Plan): Pair<String, Int> {
        val n = now()
        fun inMin(t: Long): String {
            val m = ((t - n) / 60_000.0).roundToInt()
            return if (m < 60) "$m min" else Planner.duration((t - n) / 1000.0)
        }
        return when {
            p.prepStart - n > 12 * 3_600_000L ->
                "Préparation ${Planner.day(p.prepStart, n).lowercase()} à ${Planner.time(p.prepStart)}" to ui.accentText
            n < p.prepStart -> "Prépare-toi dans ${inMin(p.prepStart)}" to ui.accentText
            n < p.walkStart -> "Pars dans ${inMin(p.walkStart)}" to ui.orange
            n < p.driveStart -> "Va à la voiture maintenant" to ui.red
            n < p.arrival -> "En route · arrivée ${Planner.time(p.arrival)}" to ui.blue
            else -> "Arrivé" to ui.muted
        }
    }

    private fun tripCard(t: Trip, big: Boolean): View {
        val p = t.plan!!
        val v = store.vehicle(t.vehicleId)
        return ui.card(if (big) 18 else 14).apply {
            val (st, col) = status(p)
            addView(ui.tv(st, if (big) 14f else 13f, col, true))
            addView(ui.tv(t.dest.name.substringBefore(","), if (big) 22f else 17f, ui.fg, true), ui.lp(top = 2))
            addView(ui.tv("${Planner.day(p.arrival, now())} · arrivée ${Planner.time(p.arrival)}" +
                if (t.note.isNotBlank()) " · ${t.note}" else "", 14f, ui.muted), ui.lp(top = 2))
            if (big) {
                addView(timeline(t), ui.lp(top = 12))
                addView(ui.divider())
            }
            addView(ui.tv(summary(p, v), 13f, ui.muted), ui.lp(top = if (big) 0 else 6))
            setOnClickListener { go { detail(t.id) } }
        }
    }

    private fun summary(p: Plan, v: Vehicle) = buildString {
        append("${Planner.distance(p.distanceM)} · ${Planner.duration(p.driveS)}")
        if (p.trafficDelayS >= 60) append(" (bouchons +${Planner.duration(p.trafficDelayS)})")
        if (p.tollCost > 0) append(" · péages ${Planner.money(p.tollCost)}")
        append(" · ${Planner.qty(p.energyQty, v.energy.unit)} (${Planner.money(p.energyCost)})")
    }

    /** Frise : préparation → marche → route → arrivée. */
    private fun timeline(t: Trip): View {
        val p = t.plan!!
        val box = ui.vbox()
        fun step(color: Int, time: Long, label: String, extra: String, last: Boolean = false) {
            box.addView(ui.hbox().apply {
                gravity = Gravity.TOP
                addView(ui.tv(Planner.time(time), 15f, ui.fg, true).apply { minWidth = ui.px(64) })
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    addView(View(context).apply { background = ui.rounded(color, 7) }, LinearLayout.LayoutParams(ui.px(14), ui.px(14)).apply { topMargin = ui.px(3) })
                    if (!last) addView(View(context).apply { setBackgroundColor(ui.line) }, LinearLayout.LayoutParams(ui.px(2), ui.px(22)))
                }, LinearLayout.LayoutParams(ui.px(26), WRAP_CONTENT))
                addView(ui.vbox().apply {
                    addView(ui.tv(label, 15f, ui.fg))
                    if (extra.isNotBlank()) addView(ui.tv(extra, 12f, ui.muted))
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(6) })
            })
        }
        if (t.prepMin > 0) step(ui.accent, p.prepStart, "Se préparer", "${t.prepMin} min")
        if (t.walkMin > 0) step(ui.orange, p.walkStart, "Marcher jusqu'à la voiture", "${t.walkMin} min")
        step(ui.blue, p.driveStart, "Prendre la route", Planner.duration(p.driveS) +
            (if (p.hasTraffic) " avec le trafic" else " (sans trafic)") +
            (if (t.arriveBy && store.settings.marginMin > 0) " + ${store.settings.marginMin} min de marge" else ""))
        step(ui.red, p.arrival, "Arrivée", t.dest.name.substringBefore(","), last = true)
        return box
    }

    private fun carCard(): View {
        val s = store.settings
        return ui.card(14).apply {
            addView(ui.tv("Ma voiture", 15f, ui.fg, true))
            val car = s.car
            if (car != null) {
                val min = ((now() - s.carAt) / 60_000).toInt()
                val ago = when {
                    min < 60 -> "$min min"
                    min < 48 * 60 -> "${min / 60} h"
                    else -> "${min / 1440} jours"
                }
                addView(ui.tv("Garée : ${car.name} (il y a $ago). Le temps de marche jusqu'à elle " +
                    "est calculé tout seul, et la route part de là.", 13f, ui.muted), ui.lp(top = 4))
            } else {
                addView(ui.tv("Enregistre l'endroit où tu te gares : Départ calcule le temps de marche jusqu'à la voiture.", 13f, ui.muted), ui.lp(top = 4))
            }
            addView(ui.hbox().apply {
                addView(ui.button(if (car == null) "Garée ici" else "Garée ici (mettre à jour)", primary = false) { parkHere() },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                if (car != null) {
                    addView(View(context), LinearLayout.LayoutParams(ui.px(10), 1))
                    addView(ui.button("Oublier", primary = false) {
                        store.settings = store.settings.copy(car = null, carAt = 0); refreshScreen()
                    })
                }
            }, ui.lp(top = 10))
        }
    }

    private fun parkHere() {
        if (!Places.hasLocation(this)) { askStartPermissions(); return }
        toast("Recherche de la position…")
        bg {
            val p = Places.current(this)
            val name = p?.let { Places.nameOf(this, it) } ?: "position enregistrée"
            runOnUiThread {
                if (p == null) toast("Position introuvable : active la localisation.")
                else {
                    store.settings = store.settings.copy(car = Place(name.substringBefore(","), p.lat, p.lng), carAt = now())
                    toast("Voiture enregistrée.")
                    refreshScreen()
                }
            }
        }
    }

    private fun pickFromAgenda() {
        if (!Places.hasCalendar(this)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR), REQ_CALENDAR)
            return
        }
        val events = Places.upcomingEvents(this, now())
        if (events.isEmpty()) { toast("Aucun événement avec un lieu dans les 7 prochains jours."); return }
        val labels = events.map { "${Planner.day(it.begin, now())} ${Planner.time(it.begin)} — ${it.title}\n${it.location}" }
        AlertDialog.Builder(this).setTitle("Aller à…")
            .setItems(labels.toTypedArray()) { _, i ->
                val e = events[i]
                toast("Recherche de « ${e.location} »…")
                bg {
                    val found = runCatching { Places.search(this, e.location) }.getOrDefault(emptyList())
                    runOnUiThread {
                        val st = EditorState.new(store, now()).let { s0 ->
                            val d = Instant.ofEpochMilli(e.begin).atZone(zone)
                            s0.copy(dest = found.firstOrNull()?.copy(name = e.location), query = e.location,
                                arriveBy = true, date = d.toLocalDate(), time = d.toLocalTime(), note = e.title,
                                sourceEventId = e.id, results = found)
                        }
                        openEditor(st)
                    }
                }
            }.setNegativeButton("Annuler", null).show()
    }

    // ---------- Création / modification d'un trajet ----------

    data class EditorState(
        val id: Long = 0,
        val dest: Place? = null,
        val query: String = "",
        val results: List<Place> = emptyList(),
        val origin: Place? = null,
        val arriveBy: Boolean = true,
        val leaveNow: Boolean = false,
        val date: LocalDate,
        val time: LocalTime,
        val prep: Int,
        val walk: Int,
        val vehicleId: Long,
        val avoidTolls: Boolean = false,
        val note: String = "",
        val sourceEventId: Long = 0,
        val busy: String? = null,
        val error: String? = null,
    ) {
        companion object {
            fun new(store: Store, now: Long): EditorState {
                val s = store.settings
                val t = Instant.ofEpochMilli(now + 3_600_000L).atZone(ZoneId.systemDefault())
                val rounded = t.toLocalTime().withSecond(0).withNano(0).let { it.withMinute(it.minute / 15 * 15) }
                return EditorState(date = t.toLocalDate(), time = rounded, prep = s.prepMin, walk = s.walkMin,
                    vehicleId = store.vehicles.firstOrNull { it.id == s.vehicleId }?.id ?: store.vehicles.first().id)
            }

            fun of(t: Trip): EditorState {
                val d = Instant.ofEpochMilli(t.target).atZone(ZoneId.systemDefault())
                return EditorState(t.id, t.dest, t.dest.name, emptyList(), t.origin, t.arriveBy, false,
                    d.toLocalDate(), d.toLocalTime(), t.prepMin, t.walkMin, t.vehicleId, t.avoidTolls, t.note, t.sourceEventId)
            }
        }
    }

    private var editing: EditorState? = null

    fun openEditor(st: EditorState) {
        editing = st
        go { editor() }
    }

    private fun editor(): View {
        val st = editing ?: return home()
        fun update(f: (EditorState) -> EditorState) { editing = f(editing!!); refreshScreen() }

        return page(if (st.id == 0L) "Nouveau trajet" else "Modifier le trajet") { c ->
            c.addView(ui.section("Où vas-tu ?"))
            val search = ui.input("Adresse, lieu, ville…", st.query)
            c.addView(ui.hbox().apply {
                addView(search, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(ui.button("Chercher") {
                    val q = search.text.toString().trim()
                    if (q.isBlank()) return@button
                    update { it.copy(query = q, busy = "Recherche…", error = null) }
                    bg {
                        val r = runCatching { Places.search(this@MainActivity, q) }
                        runOnUiThread {
                            update { s ->
                                val list = r.getOrDefault(emptyList())
                                s.copy(results = list, busy = null,
                                    error = if (list.isEmpty()) "Aucune adresse trouvée pour « $q »." else null)
                            }
                        }
                    }
                }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { leftMargin = ui.px(8) })
            })
            val dest = st.dest
            if (dest != null) {
                c.addView(ui.card(12).apply {
                    background = ui.rounded(ui.accentSoft, 12)
                    addView(ui.tv("📍 ${dest.name}", 15f, ui.fg, true))
                }, ui.lp(top = 10))
            }
            val choices = (st.results + listOfNotNull(store.settings.home?.copy(name = "🏠 Maison")).takeIf { st.results.isEmpty() }.orEmpty() +
                (if (st.results.isEmpty()) store.recent else emptyList())).filter { it != dest }.take(6)
            if (choices.isNotEmpty()) {
                c.addView(ui.tv(if (st.results.isEmpty()) "Récents" else "Résultats", 12f, ui.muted), ui.lp(top = 10))
                for (p in choices) c.addView(ui.tv(p.name, 14f, ui.fg).apply {
                    setPadding(ui.px(12), ui.px(10), ui.px(12), ui.px(10))
                    background = ui.rounded(ui.card, 10)
                    setOnClickListener { update { it.copy(dest = p, query = p.name, results = emptyList()) } }
                }, ui.lp(top = 6))
            }

            c.addView(ui.section("D'où pars-tu ?"))
            c.addView(chips(listOfNotNull(
                "Ma position" to (st.origin == null),
                store.settings.home?.let { "Maison" to (st.origin == it) },
                "Autre adresse…" to (st.origin != null && st.origin != store.settings.home),
            )) { label ->
                when (label) {
                    "Ma position" -> update { it.copy(origin = null) }
                    "Maison" -> update { it.copy(origin = store.settings.home) }
                    else -> askAddress("Point de départ") { p -> update { it.copy(origin = p) } }
                }
            })
            st.origin?.takeIf { it != store.settings.home }?.let { c.addView(ui.tv(it.name, 13f, ui.muted), ui.lp(top = 6)) }

            c.addView(ui.section("Quand ?"))
            if (st.leaveNow) {
                c.addView(ui.tv("Départ dès que possible (le trafic actuel est pris en compte).", 14f, ui.muted))
                c.addView(ui.tv("Choisir une heure", 14f, ui.accentText, true).apply {
                    setPadding(0, ui.px(8), 0, 0)
                    setOnClickListener { update { it.copy(leaveNow = false, arriveBy = true) } }
                })
            } else {
                c.addView(chips(listOf("Arriver à" to st.arriveBy, "Monter en voiture à" to !st.arriveBy)) { l ->
                    update { it.copy(arriveBy = l == "Arriver à") }
                })
                val today = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()
                c.addView(ui.hbox().apply {
                    addView(ui.button(when (st.date) {
                        today -> "Aujourd'hui"
                        today.plusDays(1) -> "Demain"
                        else -> Planner.dayName(st.date)
                    }, primary = false) {
                        DatePickerDialog(this@MainActivity, { _, y, m, d -> update { it.copy(date = LocalDate.of(y, m + 1, d)) } },
                            st.date.year, st.date.monthValue - 1, st.date.dayOfMonth).show()
                    }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                    addView(View(context), LinearLayout.LayoutParams(ui.px(10), 1))
                    addView(ui.button("${st.time.hour} h ${"%02d".format(st.time.minute)}", primary = false) {
                        TimePickerDialog(this@MainActivity, { _, h, m -> update { it.copy(time = LocalTime.of(h, m)) } },
                            st.time.hour, st.time.minute, true).show()
                    }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                }, ui.lp(top = 10))
            }

            c.addView(ui.section("Avant de prendre la route"))
            c.addView(stepper("Temps pour se préparer", st.prep, 5) { v -> update { it.copy(prep = v) } })
            c.addView(stepper("Marche jusqu'à la voiture", st.walk, 1) { v -> update { it.copy(walk = v) } }, ui.lp(top = 8))
            store.settings.car?.let { car ->
                c.addView(ui.tv("Calculer depuis l'endroit où la voiture est garée (${car.name})", 13f, ui.accentText, true).apply {
                    setPadding(ui.px(4), ui.px(8), 0, 0)
                    setOnClickListener {
                        val o = st.origin?.pos
                        if (o != null) update { it.copy(walk = Planner.walkMinutes(Geo.distance(o, car.pos))) }
                        else bg {
                            val here = Places.current(this@MainActivity)
                            runOnUiThread {
                                if (here == null) toast("Position introuvable.")
                                else update { it.copy(walk = Planner.walkMinutes(Geo.distance(here, car.pos))) }
                            }
                        }
                    }
                })
            }

            c.addView(ui.section("Véhicule"))
            c.addView(chips(store.vehicles.map { it.name to (it.id == st.vehicleId) }) { l ->
                store.vehicles.firstOrNull { it.name == l }?.let { v -> update { it.copy(vehicleId = v.id) } }
            })
            c.addView(chips(listOf("Avec péages" to !st.avoidTolls, "Éviter les péages" to st.avoidTolls)) { l ->
                update { it.copy(avoidTolls = l == "Éviter les péages") }
            }, ui.lp(top = 10))

            st.error?.let { c.addView(ui.tv(it, 14f, ui.red), ui.lp(top = 14)) }
            st.busy?.let { c.addView(ui.tv(it, 14f, ui.muted), ui.lp(top = 14)) }
            c.addView(ui.button(if (st.id == 0L) "Calculer et planifier" else "Recalculer") { compute(st) }, ui.lp(top = 20))
            c.addView(ui.tv("Itinéraire : ${providerName(store.settings.effectiveProvider)}.", 12f, ui.muted).apply {
                gravity = Gravity.CENTER
            }, ui.lp(top = 8))
        }
    }

    private fun providerName(p: String) = when (p) {
        Routing.TOMTOM -> "TomTom, avec le trafic"
        Routing.GOOGLE -> "Google, avec le trafic et le prix exact des péages"
        else -> "OSRM, sans trafic (ajoute une clé TomTom dans les réglages pour le trafic)"
    }

    private fun compute(st: EditorState) {
        val dest = st.dest ?: run { editing = st.copy(error = "Choisis d'abord une destination."); refreshScreen(); return }
        val target = if (st.leaveNow) now() + (st.prep + st.walk) * 60_000L
        else LocalDateTime.of(st.date, st.time).atZone(zone).toInstant().toEpochMilli()
        val old = store.trip(st.id)
        val trip = Trip(
            id = if (st.id != 0L) st.id else store.newId(), dest = dest, origin = st.origin,
            arriveBy = st.arriveBy && !st.leaveNow, target = target, prepMin = st.prep, walkMin = st.walk,
            vehicleId = st.vehicleId, avoidTolls = st.avoidTolls, calendarIds = old?.calendarIds.orEmpty(),
            sourceEventId = st.sourceEventId, note = st.note,
        )
        editing = st.copy(busy = "Calcul de l'itinéraire et du trafic…", error = null)
        refreshScreen()
        val s = store.settings
        if (s.calendarId < 0 && !Places.hasCalendar(this) && testNow == null) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR), REQ_CALENDAR)
        }
        bg {
            val r = runCatching { Trips.refresh(this, trip, now()) }
            runOnUiThread {
                r.onSuccess { t ->
                    store.remember(dest)
                    store.settings = store.settings.copy(vehicleId = t.vehicleId)
                    editing = null
                    replace { detail(t.id) }
                }.onFailure { e ->
                    editing = editing?.copy(busy = null, error = e.message ?: "Erreur pendant le calcul.")
                    refreshScreen()
                }
            }
        }
    }

    private fun chips(items: List<Pair<String, Boolean>>, onPick: (String) -> Unit): View {
        val row = ui.hbox()
        items.forEachIndexed { i, (label, sel) ->
            row.addView(ui.chip(label, sel) { onPick(label) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                if (i > 0) leftMargin = ui.px(8)
            })
        }
        return HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) }
    }

    private fun stepper(label: String, value: Int, step: Int, onChange: (Int) -> Unit): View = ui.card(12).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(ui.tv(label, 15f), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        fun btn(t: String, d: Int) = ui.tv(t, 22f, ui.accentText, true).apply {
            gravity = Gravity.CENTER
            background = ui.rounded(ui.accentSoft, 18)
            setOnClickListener { onChange((value + d).coerceIn(0, 240)) }
        }
        addView(btn("−", -step), LinearLayout.LayoutParams(ui.px(38), ui.px(38)))
        addView(ui.tv("$value min", 16f, ui.fg, true).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(ui.px(74), WRAP_CONTENT))
        addView(btn("+", step), LinearLayout.LayoutParams(ui.px(38), ui.px(38)))
    }

    private fun askAddress(title: String, onPick: (Place) -> Unit) {
        val input = ui.input("Adresse")
        AlertDialog.Builder(this).setTitle(title).setView(FrameLayout(this).apply {
            setPadding(ui.px(20), ui.px(8), ui.px(20), 0); addView(input)
        }).setPositiveButton("Chercher") { _, _ ->
            val q = input.text.toString().trim()
            if (q.isBlank()) return@setPositiveButton
            bg {
                val r = runCatching { Places.search(this@MainActivity, q) }.getOrDefault(emptyList())
                runOnUiThread {
                    when (r.size) {
                        0 -> toast("Aucune adresse trouvée.")
                        1 -> onPick(r[0])
                        else -> AlertDialog.Builder(this).setTitle("Laquelle ?")
                            .setItems(r.map { it.name }.toTypedArray()) { _, i -> onPick(r[i]) }.show()
                    }
                }
            }
        }.setNegativeButton("Annuler", null).show()
    }

    // ---------- Détail d'un trajet ----------

    private fun detail(id: Long): View {
        val t = store.trip(id) ?: return home()
        val p = t.plan ?: return home()
        val v = store.vehicle(t.vehicleId)
        return page(t.dest.name.substringBefore(",")) { c ->
            val (st, col) = status(p)
            c.addView(ui.tv(st, 15f, col, true))
            c.addView(ui.tv("${Planner.day(p.arrival, now())} · ${t.dest.name}" +
                (if (t.note.isNotBlank()) "\n${t.note}" else ""), 13f, ui.muted), ui.lp(top = 2))

            val map = MapView(this).apply {
                points = Geo.decodePolyline(p.polyline)
                tollFlags = p.tollFlags
                background = ui.rounded(ui.card, 16)
                clipToOutline = true
            }
            c.addView(map, LinearLayout.LayoutParams(MATCH_PARENT, ui.px(210)).apply { topMargin = ui.px(12) })
            if (p.tollFlags.contains('T')) c.addView(ui.tv("En violet : tronçons à péage.", 12f, ui.muted), ui.lp(top = 4))

            c.addView(ui.section("Horaires"))
            c.addView(ui.card(16).apply { addView(timeline(t)) })

            c.addView(ui.section("Route et coûts"))
            c.addView(ui.card(16).apply {
                addView(ui.row("Distance", Planner.distance(p.distanceM)))
                addView(ui.row("Durée de route", Planner.duration(p.driveS), bold = true))
                if (p.hasTraffic) addView(ui.row("Dont bouchons",
                    if (p.trafficDelayS >= 60) "+${Planner.duration(p.trafficDelayS)}" else "aucun",
                    if (p.trafficDelayS >= 300) ui.red else ui.fg))
                else addView(ui.row("Trafic", "non pris en compte", ui.muted))
                addView(ui.divider())
                addView(ui.row("Péages", when {
                    p.tollCost <= 0 -> "aucun"
                    p.tollExact -> Planner.money(p.tollCost)
                    else -> "≈ ${Planner.money(p.tollCost)}"
                }, bold = p.tollCost > 0))
                if (p.tollCost > 0 && !p.tollExact) addView(ui.tv("Estimation : ${Planner.distance(p.tollDistanceM)} à péage × " +
                    "${Planner.money(store.settings.tollRate)}/km (classe ${v.tollClass}).", 12f, ui.muted))
                addView(ui.row(if (v.energy.electric) "Électricité" else "Carburant (${v.energy.label.lowercase()})",
                    "${Planner.qty(p.energyQty, v.energy.unit)} · ${Planner.money(p.energyCost)}", bold = true))
                p.arrivalChargePct?.let { pct ->
                    addView(ui.row("Batterie à l'arrivée", "${pct.roundToInt()} %  (départ ${v.chargePct} %)",
                        if (pct < 10) ui.red else if (pct < 20) ui.orange else ui.fg))
                    if (pct < 10) addView(ui.tv("⚠ Batterie trop juste : prévois une recharge en route.", 13f, ui.red))
                }
                addView(ui.divider())
                addView(ui.row("Total aller", Planner.money(p.tollCost + p.energyCost), ui.accentText, bold = true))
                if (p.noTollExtraS != null && p.noTollSaving != null) {
                    addView(ui.tv("Sans péage : ${if (p.noTollExtraS >= 60) "+${Planner.duration(p.noTollExtraS)}" else "même durée"}" +
                        (if (p.noTollSaving > 0) ", ${Planner.money(p.noTollSaving)} d'économie" else "") + ".", 13f, ui.muted), ui.lp(top = 6))
                }
            })
            c.addView(ui.tv("Calculé à ${Planner.time(p.computedAt)} avec ${providerName(p.provider).substringBefore(",")}." +
                (if (store.settings.recheck) " Le trafic est revérifié avant le départ : les rappels et l'agenda suivent." else ""),
                12f, ui.muted), ui.lp(top = 8))

            c.addView(ui.button("Guider jusqu'à destination") { startGuidance(t) }, ui.lp(top = 18))
            c.addView(ui.hbox().apply {
                addView(ui.button("Waze", primary = false) { openExternal(t, "waze") }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(View(context), LinearLayout.LayoutParams(ui.px(10), 1))
                addView(ui.button("Google Maps", primary = false) { openExternal(t, "maps") }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            }, ui.lp(top = 10))
            c.addView(ui.hbox().apply {
                addView(ui.button("Modifier", primary = false) { openEditor(EditorState.of(t)) },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(View(context), LinearLayout.LayoutParams(ui.px(10), 1))
                addView(ui.button("Supprimer", primary = false) {
                    AlertDialog.Builder(this@MainActivity).setMessage("Supprimer ce trajet, ses rappels et ses créneaux d'agenda ?")
                        .setPositiveButton("Supprimer") { _, _ -> Trips.delete(this@MainActivity, t); back() }
                        .setNegativeButton("Annuler", null).show()
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            }, ui.lp(top = 10))
        }
    }

    private fun startGuidance(t: Trip) {
        when (store.settings.navApp) {
            "waze", "maps" -> openExternal(t, store.settings.navApp)
            else -> startActivity(Intent(this, NavActivity::class.java).putExtra("trip", t.id))
        }
    }

    private fun openExternal(t: Trip, app: String) {
        val uri = if (app == "waze") Uri.parse("https://waze.com/ul?ll=${t.dest.lat},${t.dest.lng}&navigate=yes")
        else Uri.parse("google.navigation:q=${t.dest.lat},${t.dest.lng}" + if (t.avoidTolls) "&avoid=t" else "")
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            .onFailure { toast(if (app == "waze") "Waze n'est pas installé." else "Google Maps n'est pas installé.") }
    }

    // ---------- Véhicules ----------

    private fun vehicles(): View = page("Véhicules") { c ->
        c.addView(ui.tv("La consommation est donnée à trois vitesses : Départ l'applique à chaque morceau de " +
            "l'itinéraire selon sa vitesse (ville, route, autoroute).", 13f, ui.muted))
        for (v in store.vehicles) {
            c.addView(ui.card(14).apply {
                addView(ui.tv(v.name, 16f, ui.fg, true))
                addView(ui.tv("${v.energy.label} · ${fmt(v.c50)} / ${fmt(v.c90)} / ${fmt(v.c130)} ${v.energy.unit}/100 km " +
                    "(50 / 90 / 130 km/h) · ${fmt(v.price)} ${v.energy.priceUnit}" +
                    (if (v.energy.electric) " · batterie ${fmt(v.batteryKwh)} kWh, ${v.chargePct} %" else "") +
                    " · péage classe ${v.tollClass}", 13f, ui.muted), ui.lp(top = 4))
                setOnClickListener { go { vehicleForm(v) } }
            }, ui.lp(top = 10))
        }
        c.addView(ui.section("Ajouter à partir d'un modèle"))
        for (pr in Vehicle.presets) c.addView(ui.button(pr.name, primary = false) {
            go { vehicleForm(pr.copy(id = store.newId())) }
        }, ui.lp(bottom = 8))
    }

    private fun fmt(d: Double) = if (d == d.toLong().toDouble()) d.toLong().toString() else "%.2f".format(d).trimEnd('0').replace('.', ',')

    private fun num(e: EditText, def: Double) = e.text.toString().replace(',', '.').toDoubleOrNull() ?: def

    private fun vehicleForm(v0: Vehicle): View {
        var energy = v0.energy
        return page(v0.name) { c ->
            val name = ui.input("Nom", v0.name)
            c.addView(name)
            c.addView(ui.section("Énergie"))
            val energyRow = ui.hbox()
            c.addView(HorizontalScrollView(this).apply { addView(energyRow) })
            val fields = ui.vbox()
            c.addView(fields)
            val c50 = ui.input("à 50 km/h", fmt(v0.c50), true)
            val c90 = ui.input("à 90 km/h", fmt(v0.c90), true)
            val c130 = ui.input("à 130 km/h", fmt(v0.c130), true)
            val price = ui.input("Prix", fmt(v0.price), true)
            val battery = ui.input("Batterie (kWh)", fmt(v0.batteryKwh), true)
            val charge = ui.input("Charge au départ (%)", v0.chargePct.toString(), true)
            var tollClass = v0.tollClass
            fun render() {
                energyRow.removeAllViews()
                Energy.values().forEachIndexed { i, e ->
                    energyRow.addView(ui.chip(e.label, e == energy) { energy = e; render() },
                        LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { if (i > 0) leftMargin = ui.px(8) })
                }
                fields.removeAllViews()
                fields.addView(ui.section("Consommation (${energy.unit}/100 km)"))
                for (f in listOf(c50, c90, c130)) {
                    fields.addView(ui.tv(f.hint.toString(), 12f, ui.muted)); fields.addView(f, ui.lp(bottom = 6))
                }
                fields.addView(ui.section("Prix (${energy.priceUnit})"))
                fields.addView(price)
                if (energy.electric) {
                    fields.addView(ui.tv("Recharge à la maison ≈ 0,20–0,28 €/kWh, borne rapide ≈ 0,45–0,60 €/kWh.", 12f, ui.muted), ui.lp(top = 4))
                    fields.addView(ui.section("Batterie"))
                    fields.addView(ui.tv("Capacité utile (kWh)", 12f, ui.muted)); fields.addView(battery, ui.lp(bottom = 6))
                    fields.addView(ui.tv("Charge habituelle au départ (%)", 12f, ui.muted)); fields.addView(charge)
                }
                fields.addView(ui.section("Classe de péage"))
                fields.addView(chips(listOf("1 : voiture" to (tollClass == 1), "2 : grand véhicule / remorque" to (tollClass == 2))) { l ->
                    tollClass = if (l.startsWith("2")) 2 else 1; render()
                })
            }
            render()
            c.addView(ui.button("Enregistrer") {
                store.saveVehicle(Vehicle(v0.id, name.text.toString().ifBlank { "Véhicule" }, energy,
                    num(c50, v0.c50), num(c90, v0.c90), num(c130, v0.c130), num(price, v0.price),
                    num(battery, v0.batteryKwh), num(charge, v0.chargePct.toDouble()).toInt().coerceIn(1, 100), tollClass))
                back()
            }, ui.lp(top = 20))
            if (store.vehicles.size > 1 && store.vehicles.any { it.id == v0.id }) {
                c.addView(ui.button("Supprimer ce véhicule", primary = false) {
                    store.vehicles = store.vehicles.filter { it.id != v0.id }; back()
                }, ui.lp(top = 10))
            }
        }
    }

    // ---------- Réglages ----------

    fun showSettings() = go { settings() }
    fun showDetail(id: Long) = go { detail(id) }

    private fun settings(): View {
        val s = store.settings
        val tomtom = ui.input("Clé TomTom", s.tomtomKey)
        val google = ui.input("Clé Google Routes", s.googleKey)
        val prep = ui.input("Préparation (min)", s.prepMin.toString(), true)
        val walk = ui.input("Marche jusqu'à la voiture (min)", s.walkMin.toString(), true)
        val margin = ui.input("Marge à l'arrivée (min)", s.marginMin.toString(), true)
        val rate = ui.input("Péage estimé (€/km)", fmt(s.tollRate), true)
        val early = ui.input("Prévenir avant la préparation (min, 0 = non)", s.earlyMin.toString(), true)
        /** Enregistre ce qui a été tapé (avant chaque changement d'option, qui redessine l'écran). */
        fun persist(): Settings {
            val cur = store.settings
            store.settings = cur.copy(
                tomtomKey = tomtom.text.toString().trim(), googleKey = google.text.toString().trim(),
                prepMin = num(prep, cur.prepMin.toDouble()).toInt().coerceIn(0, 240),
                walkMin = num(walk, cur.walkMin.toDouble()).toInt().coerceIn(0, 120),
                marginMin = num(margin, cur.marginMin.toDouble()).toInt().coerceIn(0, 120),
                tollRate = num(rate, cur.tollRate).coerceIn(0.0, 1.0),
                earlyMin = num(early, cur.earlyMin.toDouble()).toInt().coerceIn(0, 120),
            )
            return store.settings
        }
        return page("Réglages") { c ->
            c.addView(ui.section("Itinéraire et trafic"))
            c.addView(ui.tv("Pour le trafic en temps réel et prévu, il faut une clé (gratuite chez TomTom : " +
                "developer.tomtom.com, 2 500 calculs par jour). Google donne en plus le prix exact des péages " +
                "(clé Google Cloud « Routes API », gratuite jusqu'à un certain volume). Sans clé, l'itinéraire " +
                "est calculé sans trafic.", 13f, ui.muted))
            c.addView(chips(listOf("Automatique" to "auto", "TomTom" to Routing.TOMTOM, "Google" to Routing.GOOGLE, "Sans clé" to Routing.OSRM)
                .map { it.first to (s.provider == it.second) }) { l ->
                val v = mapOf("Automatique" to "auto", "TomTom" to Routing.TOMTOM, "Google" to Routing.GOOGLE, "Sans clé" to Routing.OSRM)[l]!!
                store.settings = persist().copy(provider = v); refreshScreen()
            }, ui.lp(top = 10))
            c.addView(ui.tv("Clé TomTom", 12f, ui.muted), ui.lp(top = 10)); c.addView(tomtom)
            c.addView(ui.tv("Clé Google Routes", 12f, ui.muted), ui.lp(top = 6)); c.addView(google)
            c.addView(ui.tv("Utilisé : ${providerName(s.effectiveProvider)}.", 12f, ui.muted), ui.lp(top = 6))

            c.addView(ui.section("Par défaut"))
            for ((l, e) in listOf("Temps de préparation (min)" to prep, "Marche jusqu'à la voiture (min)" to walk,
                "Marge pour arriver un peu en avance (min)" to margin,
                "Tarif moyen des autoroutes, pour estimer les péages (€/km, classe 1)" to rate)) {
                c.addView(ui.tv(l, 12f, ui.muted), ui.lp(top = 6)); c.addView(e)
            }
            c.addView(ui.tv("Adresse de la maison : ${s.home?.name ?: "non indiquée"}", 14f), ui.lp(top = 12))
            c.addView(ui.button(if (s.home == null) "Indiquer la maison" else "Changer la maison", primary = false) {
                askAddress("Adresse de la maison") { p -> store.settings = persist().copy(home = p.copy(name = p.name)); refreshScreen() }
            }, ui.lp(top = 6))

            c.addView(ui.section("Rappels"))
            c.addView(ui.tv("Prévenir avant le début de la préparation (min, 0 = non)", 12f, ui.muted)); c.addView(early)
            c.addView(chips(listOf("Revérifier le trafic avant de partir" to s.recheck)) {
                store.settings = persist().copy(recheck = !s.recheck); refreshScreen()
            }, ui.lp(top = 10))
            if (Build.VERSION.SDK_INT in 31..32 && getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == false) {
                c.addView(ui.button("Autoriser les rappels à l'heure exacte", primary = false) {
                    runCatching { startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
                }, ui.lp(top = 8))
            }

            c.addView(ui.section("Agenda"))
            if (!CalendarSync.canWrite(this)) {
                c.addView(ui.button("Autoriser l'accès à l'agenda", primary = false) {
                    requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR), REQ_CALENDAR)
                })
            } else {
                val cals = CalendarSync.calendars(this)
                c.addView(ui.tv("Les créneaux « Se préparer », « Marcher jusqu'à la voiture » et « Route » sont ajoutés à :", 13f, ui.muted))
                c.addView(chips(listOf("Aucun agenda" to (s.calendarId < 0)) + cals.map { "${it.name}" to (it.id == s.calendarId) }) { l ->
                    store.settings = persist().copy(calendarId = cals.firstOrNull { it.name == l }?.id ?: -1); refreshScreen()
                }, ui.lp(top = 8))
            }

            c.addView(ui.section("Guidage"))
            c.addView(chips(listOf("Guidage de Départ" to "interne", "Waze" to "waze", "Google Maps" to "maps")
                .map { it.first to (s.navApp == it.second) }) { l ->
                store.settings = persist().copy(navApp = mapOf("Guidage de Départ" to "interne", "Waze" to "waze", "Google Maps" to "maps")[l]!!)
                refreshScreen()
            })
            c.addView(chips(listOf("Voix" to s.voice, "Alertes priorité à droite" to s.hazards)) { l ->
                val cur = persist()
                store.settings = if (l == "Voix") cur.copy(voice = !cur.voice) else cur.copy(hazards = !cur.hazards)
                refreshScreen()
            }, ui.lp(top = 8))
            c.addView(ui.tv("Les priorités à droite, stops et cédez-le-passage viennent d'OpenStreetMap : " +
                "c'est une aide, les panneaux sur place font foi.", 12f, ui.muted), ui.lp(top = 6))

            c.addView(ui.button("Enregistrer") {
                persist()
                Reminders.rescheduleAll(this)
                toast("Réglages enregistrés.")
                back()
            }, ui.lp(top = 20))
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
