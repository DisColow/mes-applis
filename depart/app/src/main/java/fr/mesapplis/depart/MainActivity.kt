package fr.mesapplis.depart

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
import android.view.ViewTreeObserver
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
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

    /** Position de défilement de chaque écran de la pile, gardée quand l'écran est redessiné. */
    private val scrollMemory = HashMap<Int, Int>()
    private var currentScroll: ScrollView? = null
    private var shownDepth = 0

    /** Ce qu'il faut faire une fois l'accès à l'agenda accordé. */
    private var afterCalendar: (() -> Unit)? = null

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
        store.trip(id)?.let { t -> stack.clear(); scrollMemory.clear(); go { home() }; go { detail(t.id) } }
    }

    private var resumedOnce = false

    override fun onResume() {
        super.onResume()
        // Au premier affichage, l'écran vient d'être construit (et s'anime) : pas besoin de le refaire.
        if (resumedOnce) refreshScreen()
        resumedOnce = true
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
            scrollMemory.remove(stack.size)
            stack.removeAt(stack.size - 1)
            refreshScreen(tr = Tr.BACK)
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    /** Ouvre un écran (empilé : le bouton retour revient au précédent). */
    fun go(builder: () -> View) {
        currentScroll?.let { scrollMemory[shownDepth] = it.scrollY }
        stack += builder
        scrollMemory.remove(stack.size)
        refreshScreen(keep = false, tr = Tr.FORWARD)
    }

    private fun replace(builder: () -> View) {
        if (stack.isNotEmpty()) stack.removeAt(stack.size - 1)
        scrollMemory.remove(stack.size + 1)
        stack += builder
        refreshScreen(keep = false, tr = Tr.FORWARD)
    }

    private fun back() {
        @Suppress("DEPRECATION")
        onBackPressed()
    }

    /**
     * Redessine l'écran du haut de la pile. Avec [keep], le défilement est conservé :
     * toucher un bouton du formulaire ne ramène plus en haut de la page.
     */
    fun refreshScreen(keep: Boolean = true, tr: Tr = Tr.NONE) {
        val b = stack.lastOrNull() ?: return
        if (keep) currentScroll?.let { if (shownDepth > 0) scrollMemory[shownDepth] = it.scrollY }
        currentScroll = null
        // Un écran encore en train de partir (transition précédente) est retiré tout de suite.
        while (root.childCount > 1) root.getChildAt(0).let { it.animate().cancel(); root.removeView(it) }
        val old = root.getChildAt(0)
        old?.animate()?.cancel()
        entering = tr != Tr.NONE
        val screen = b()
        entering = false
        root.addView(screen, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        transition(old, screen, tr)
        shownDepth = stack.size
        val y = scrollMemory[shownDepth] ?: 0
        val sv = currentScroll
        if (sv != null && y > 0) {
            sv.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    sv.viewTreeObserver.removeOnPreDrawListener(this)
                    sv.scrollTo(0, y)
                    return true
                }
            })
        }
    }

    enum class Tr { NONE, FORWARD, BACK }

    /** Vrai pendant la construction d'un écran qui arrive : ses cartes s'animent en cascade. */
    private var entering = false
    private var transitionEnd = 0L

    /**
     * Transition entre deux écrans : en avançant, le nouvel écran glisse depuis la droite pendant
     * que l'ancien recule et s'efface ; en revenant, l'inverse.
     */
    private fun transition(old: View?, screen: View, tr: Tr) {
        if (old == null) return
        if (tr == Tr.NONE || !Anim.on() || root.width == 0) { root.removeView(old); return }
        val w = root.width.toFloat()
        transitionEnd = System.currentTimeMillis() + Anim.SCREEN
        if (tr == Tr.FORWARD) {
            screen.translationX = w * 0.35f
            screen.alpha = 0f
            screen.animate().translationX(0f).alpha(1f).setDuration(Anim.SCREEN).setInterpolator(Anim.ease).start()
            old.animate().translationX(-w * 0.12f).alpha(0f).scaleX(0.97f).scaleY(0.97f)
                .setDuration(Anim.SCREEN).setInterpolator(Anim.ease)
                .withEndAction { root.removeView(old) }.start()
        } else {
            old.bringToFront()
            screen.translationX = -w * 0.12f
            screen.alpha = 0f
            screen.scaleX = 0.97f; screen.scaleY = 0.97f
            screen.animate().translationX(0f).alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(Anim.SCREEN).setInterpolator(Anim.ease).start()
            old.animate().translationX(w * 0.35f).alpha(0f).setDuration(Anim.SCREEN - 40).setInterpolator(Anim.ease)
                .withEndAction { root.removeView(old) }.start()
        }
    }

    /** Pas de toucher pendant une transition (l'écran qui part ne doit plus réagir). */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean =
        if (System.currentTimeMillis() < transitionEnd) true else super.dispatchTouchEvent(ev)

    /** Valeur qui vient de changer (bouton +/−, choix) : elle fera un petit « pop » au prochain affichage. */
    private var popKey: String? = null

    private fun popIfChanged(key: String, v: View) {
        if (popKey == key) { popKey = null; v.post { Anim.pop(v) } }
    }

    private fun scroller(content: View): ScrollView = ScrollView(this).apply {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        addView(content)
        currentScroll = this
    }

    private fun askStartPermissions() {
        val want = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) want += Manifest.permission.POST_NOTIFICATIONS
        val missing = want.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), REQ_START)
    }

    /** Demande l'accès à l'agenda (si besoin), choisit un agenda, puis lance [then]. */
    private fun withCalendar(then: () -> Unit) {
        if (CalendarSync.canWrite(this)) { ensureCalendar(); then(); return }
        afterCalendar = then
        requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR), REQ_CALENDAR)
    }

    private fun ensureCalendar() {
        val s = store.settings
        if (s.calendarId >= 0) return
        val cals = CalendarSync.calendars(this)
        (cals.firstOrNull { it.name == it.account } ?: cals.firstOrNull())?.let { store.settings = s.copy(calendarId = it.id) }
    }

    private fun calendarName(): String? =
        CalendarSync.calendars(this).firstOrNull { it.id == store.settings.calendarId }?.name

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CALENDAR) {
            val then = afterCalendar
            afterCalendar = null
            if (CalendarSync.canWrite(this)) { ensureCalendar(); then?.invoke() }
            else if (then != null) toast("Sans accès à l'agenda, les créneaux ne peuvent pas être ajoutés.")
        }
        refreshScreen()
    }

    private fun bg(work: () -> Unit) = Thread { work() }.start()

    // ---------- Gabarit commun ----------

    private fun page(title: String, bottom: View? = null, fill: (LinearLayout) -> Unit): View {
        val outer = ui.vbox()
        val bar = ui.hbox().apply { setPadding(ui.px(8), ui.px(8), ui.px(16), ui.px(6)) }
        bar.addView(ui.tv("‹", 30f, ui.accentText).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ui.card) }
            setPadding(0, 0, 0, ui.px(4))
            ui.clickable(this, 22) { back() }
        }, LinearLayout.LayoutParams(ui.px(44), ui.px(44)))
        bar.addView(ui.title(title, 21f).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
        outer.addView(bar)
        val content = ui.vbox().apply { setPadding(ui.px(16), ui.px(4), ui.px(16), ui.px(32)) }
        fill(content)
        if (entering) Anim.stagger((0 until content.childCount).map { content.getChildAt(it) }, ui.dp, start = 90)
        outer.addView(scroller(content), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        if (bottom != null) {
            outer.addView(FrameLayout(this).apply {
                setBackgroundColor(ui.bg)
                setPadding(ui.px(16), ui.px(10), ui.px(16), ui.px(14))
                addView(bottom)
            })
            if (entering && Anim.on()) {
                bottom.translationY = ui.px(90f)
                bottom.animate().translationY(0f).setStartDelay(160).setDuration(420).setInterpolator(Anim.ease).start()
            }
        }
        return outer
    }

    /** Carte avec un titre et une pastille d'icône. */
    private fun sectionCard(icon: String, color: Int, title: String, sub: String = "", fill: (LinearLayout) -> Unit): View =
        ui.card(16).apply {
            addView(ui.hbox().apply {
                addView(ui.badge(icon, color, 34))
                addView(ui.vbox().apply {
                    addView(ui.tv(title, 16f, ui.fg, true))
                    if (sub.isNotBlank()) addView(ui.tv(sub, 12.5f, ui.muted))
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
            })
            val body = ui.vbox()
            fill(body)
            addView(body, ui.lp(top = 12))
        }

    // ---------- Accueil ----------

    private fun upcoming() = store.trips.filter { it.plan != null && it.plan.arrival > now() - 30 * 60_000 }
        .sortedBy { it.plan!!.prepStart }

    /** Compte à rebours du bandeau : grand chiffre et légende. */
    private fun countdown(p: Plan): Pair<String, String> {
        val n = now()
        fun inMin(t: Long): String {
            val m = ((t - n) / 60_000.0).roundToInt().coerceAtLeast(0)
            return if (m < 60) "$m min" else Planner.duration((t - n) / 1000.0)
        }
        return when {
            p.prepStart - n > 12 * 3_600_000L -> Planner.time(p.prepStart) to
                "début de la préparation, ${Planner.day(p.prepStart, n).lowercase()}"
            n < p.prepStart -> inMin(p.prepStart) to "avant de commencer à te préparer"
            n < p.walkStart -> inMin(p.walkStart) to "avant de partir : prépare-toi"
            n < p.driveStart -> "Maintenant" to "va à la voiture"
            n < p.arrival -> Planner.time(p.arrival) to "arrivée prévue, bonne route"
            else -> "Arrivé" to "trajet terminé"
        }
    }

    private fun status(p: Plan): Pair<String, Int> {
        val n = now()
        val (big, cap) = countdown(p)
        return when {
            p.prepStart - n > 12 * 3_600_000L ->
                "Préparation ${Planner.day(p.prepStart, n).lowercase()} à ${Planner.time(p.prepStart)}" to ui.accentText
            n < p.prepStart -> "Prépare-toi dans $big" to ui.accentText
            n < p.walkStart -> "Pars dans $big" to ui.orange
            n < p.driveStart -> "Va à la voiture maintenant" to ui.red
            n < p.arrival -> "En route · arrivée $big" to ui.blue
            else -> cap.replaceFirstChar { it.uppercase() } to ui.muted
        }
    }

    private fun home(): View {
        val trips = upcoming()
        val next = trips.firstOrNull()
        val content = ui.vbox()

        // Bandeau en dégradé, avec le compte à rebours du prochain départ.
        val hero = ui.vbox().apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0B6B58.toInt(), 0xFF12977C.toInt(), 0xFF1F7FA6.toInt())).apply {
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, ui.px(30f), ui.px(30f), ui.px(30f), ui.px(30f))
            }
            setPadding(ui.px(22), ui.px(14), ui.px(16), ui.px(if (next != null) 56 else 34))
        }
        hero.addView(ui.hbox().apply {
            addView(ui.title("Départ", 28f, Color.WHITE), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            fun round(icon: String, action: () -> Unit) = ui.tv(icon, 18f, Color.WHITE).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x33FFFFFF) }
                ui.clickable(this, 22) { action() }
            }
            addView(round("🚘") { go { vehicles() } }, LinearLayout.LayoutParams(ui.px(42), ui.px(42)))
            addView(round("⚙️") { go { settings() } }, LinearLayout.LayoutParams(ui.px(42), ui.px(42)).apply { leftMargin = ui.px(10) })
        })
        if (next != null) {
            val p = next.plan!!
            val (big, caption) = countdown(p)
            hero.addView(ui.tv("PROCHAIN DÉPART · ${Planner.day(p.arrival, now()).uppercase()}", 12f, 0xCCFFFFFF.toInt(), true)
                .apply { letterSpacing = 0.08f }, ui.lp(top = 18))
            hero.addView(ui.tv(big, 50f, Color.WHITE).apply { typeface = ui.black; includeFontPadding = false }, ui.lp(top = 6))
            hero.addView(ui.tv(caption, 15f, 0xE6FFFFFF.toInt()), ui.lp(top = 2))
            hero.addView(ui.tv("📍 ${next.dest.name.substringBefore(",")}", 17f, Color.WHITE, true), ui.lp(top = 14))
            hero.addView(ui.tv("Arrivée ${Planner.time(p.arrival)}" + if (next.note.isNotBlank()) " · ${next.note}" else "",
                14f, 0xD9FFFFFF.toInt()), ui.lp(top = 2))
            ui.clickable(hero, 0) { go { detail(next.id) } }
        } else {
            hero.addView(ui.title("Où dois-tu être ?", 26f, Color.WHITE), ui.lp(top = 22))
            hero.addView(ui.tv("Donne l'heure d'arrivée : Départ calcule quand te préparer, quand marcher " +
                "jusqu'à la voiture et quand démarrer, avec le trafic. Puis il te le rappelle, bloque le temps dans " +
                "ton agenda et te guide.", 14f, 0xE6FFFFFF.toInt()), ui.lp(top = 6))
        }
        content.addView(hero)

        val body = ui.vbox().apply { setPadding(ui.px(16), 0, ui.px(16), ui.px(32)) }
        if (next != null) {
            // Carte du prochain trajet, qui chevauche le bandeau.
            body.addView(ui.card(18).apply {
                addView(timeline(next))
                addView(ui.divider())
                addView(stats(next.plan!!, store.vehicle(next.vehicleId)))
                ui.clickable(this) { go { detail(next.id) } }
            })
        }
        body.addView(ui.button("Nouveau trajet", icon = "＋") { openEditor(EditorState.new(store, now())) },
            ui.lp(top = if (next != null) 18 else 20))
        body.addView(ui.pair(
            actionTile("📅", ui.blue, "Depuis l'agenda", "un rendez-vous") { pickFromAgenda() },
            actionTile("⚡", ui.orange, "Partir maintenant", "trafic actuel") {
                openEditor(EditorState.new(store, now()).copy(arriveBy = false, leaveNow = true))
            },
        ), ui.lp(top = 12))
        if (trips.size > 1) {
            body.addView(ui.section("Ensuite"))
            trips.drop(1).forEach { body.addView(smallTripCard(it), ui.lp(bottom = 10)) }
        }
        body.addView(ui.section("Ma voiture"))
        body.addView(carCard())
        // La carte du prochain trajet remonte sur le bandeau.
        content.addView(body, ui.lp(top = if (next != null) -40 else 0))
        if (entering) {
            Anim.stagger((1 until hero.childCount).map { hero.getChildAt(it) }, ui.dp, start = 60, step = 55)
            Anim.stagger((0 until body.childCount).map { body.getChildAt(it) }, ui.dp, start = 200, step = 50)
        }
        return scroller(content)
    }

    private fun actionTile(icon: String, color: Int, title: String, sub: String, onClick: () -> Unit): View =
        ui.card(14).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ui.badge(icon, color, 38))
            addView(ui.vbox().apply {
                addView(ui.tv(title, 14.5f, ui.fg, true))
                addView(ui.tv(sub, 12f, ui.muted))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
            ui.clickable(this) { onClick() }
        }

    /** Trois chiffres : route, péages, énergie. */
    private fun stats(p: Plan, v: Vehicle): View = ui.hbox().apply {
        fun stat(icon: String, value: String, label: String, color: Int = ui.fg) = ui.vbox().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            addView(ui.tv(icon, 16f).apply { gravity = Gravity.CENTER })
            addView(ui.tv(value, 15f, color, true).apply { gravity = Gravity.CENTER }, ui.lp(top = 2))
            addView(ui.tv(label, 11.5f, ui.muted).apply { gravity = Gravity.CENTER })
        }
        addView(stat("⏱", Planner.duration(p.driveS),
            if (p.trafficDelayS >= 60) "bouchons +${Planner.duration(p.trafficDelayS)}" else Planner.distance(p.distanceM),
            if (p.trafficDelayS >= 300) ui.red else ui.fg), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(stat("🎫", if (p.tollCost > 0) (if (p.tollExact) "" else "≈ ") + Planner.money(p.tollCost) else "0 €",
            "péages"), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(stat(if (v.energy.electric) "🔋" else "⛽", Planner.money(p.energyCost),
            Planner.qty(p.energyQty, v.energy.unit)), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
    }

    private fun smallTripCard(t: Trip): View {
        val p = t.plan!!
        val d = Instant.ofEpochMilli(p.arrival).atZone(zone)
        val mois = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")
        return ui.card(14).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ui.vbox().apply {
                gravity = Gravity.CENTER
                background = ui.rounded(ui.accentSoft, 16)
                addView(ui.tv("${d.dayOfMonth}", 20f, ui.accentText).apply { typeface = ui.black; gravity = Gravity.CENTER })
                addView(ui.tv(mois[d.monthValue - 1], 11f, ui.accentText, true).apply { gravity = Gravity.CENTER })
            }, LinearLayout.LayoutParams(ui.px(56), ui.px(60)))
            addView(ui.vbox().apply {
                val (st, col) = status(p)
                addView(ui.tv(t.dest.name.substringBefore(","), 16f, ui.fg, true))
                addView(ui.tv("Arrivée ${Planner.time(p.arrival)}" + if (t.note.isNotBlank()) " · ${t.note}" else "", 13f, ui.muted))
                addView(ui.tv(st, 12.5f, col, true), ui.lp(top = 3))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
            addView(ui.tv("›", 24f, ui.muted))
            ui.clickable(this) { go { detail(t.id) } }
        }
    }

    /** Frise : préparation → marche → route → arrivée, avec des pastilles reliées. */
    private fun timeline(t: Trip): View {
        val p = t.plan!!
        val box = ui.vbox()
        data class Step(val icon: String, val color: Int, val time: Long, val label: String, val extra: String)
        val steps = listOfNotNull(
            Step("🧥", ui.accent, p.prepStart, "Se préparer", "${t.prepMin} min").takeIf { t.prepMin > 0 },
            Step("🚶", ui.orange, p.walkStart, "Marcher jusqu'à la voiture", "${t.walkMin} min").takeIf { t.walkMin > 0 },
            Step("🚗", ui.blue, p.driveStart, "Prendre la route", Planner.duration(p.driveS) +
                (if (p.hasTraffic) " avec le trafic" else " (sans trafic)") +
                (if (t.arriveBy && store.settings.marginMin > 0) " + ${store.settings.marginMin} min de marge" else "")),
            Step("🏁", ui.red, p.arrival, "Arrivée", t.dest.name.substringBefore(",")),
        )
        steps.forEachIndexed { i, s ->
            box.addView(ui.hbox().apply {
                gravity = Gravity.TOP
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    addView(ui.badge(s.icon, s.color, 36))
                    if (i < steps.size - 1) addView(View(context).apply { background = ui.rounded(ui.line, 2) },
                        LinearLayout.LayoutParams(ui.px(3), ui.px(16)).apply { topMargin = ui.px(2); bottomMargin = ui.px(2) })
                }, LinearLayout.LayoutParams(ui.px(36), WRAP_CONTENT))
                addView(ui.vbox().apply {
                    addView(ui.tv(s.label, 15f, ui.fg, true))
                    addView(ui.tv(s.extra, 12.5f, ui.muted))
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12); topMargin = ui.px(1) })
                addView(ui.tv(Planner.time(s.time), 16f, s.color.takeIf { !ui.night || it != ui.accent } ?: ui.accentText).apply {
                    typeface = ui.black
                }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = ui.px(6) })
            })
        }
        return box
    }

    private fun carCard(): View {
        val s = store.settings
        val car = s.car
        return ui.card(16).apply {
            addView(ui.hbox().apply {
                addView(ui.badge("🅿️", ui.blue, 40))
                addView(ui.vbox().apply {
                    if (car != null) {
                        val min = ((now() - s.carAt) / 60_000).toInt()
                        val ago = when {
                            min < 60 -> "$min min"
                            min < 48 * 60 -> "${min / 60} h"
                            else -> "${min / 1440} jours"
                        }
                        addView(ui.tv(car.name, 15f, ui.fg, true))
                        addView(ui.tv("Garée il y a $ago · la route part d'ici", 12.5f, ui.muted))
                    } else {
                        addView(ui.tv("Où est garée la voiture ?", 15f, ui.fg, true))
                        addView(ui.tv("Pour calculer le temps de marche jusqu'à elle", 12.5f, ui.muted))
                    }
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
            })
            addView(ui.hbox().apply {
                addView(ui.button(if (car == null) "Garée ici" else "Mettre à jour", primary = false, icon = "📍") { parkHere() },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                if (car != null) {
                    addView(View(context), LinearLayout.LayoutParams(ui.px(10), 1))
                    addView(ui.button("Oublier", primary = false) {
                        store.settings = store.settings.copy(car = null, carAt = 0); refreshScreen()
                    })
                }
            }, ui.lp(top = 12))
        }
    }

    private fun parkHere() {
        if (!Places.hasLocation(this)) { askStartPermissions(); return }
        toast("Recherche de la position…")
        bg {
            val p = Places.current(this)
            val name = p?.let { Places.nameOf(this, it) } ?: "Position enregistrée"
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
        if (!Places.hasCalendar(this)) { withCalendar { pickFromAgenda() }; return }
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
                        val d = Instant.ofEpochMilli(e.begin).atZone(zone)
                        openEditor(EditorState.new(store, now()).copy(dest = found.firstOrNull()?.copy(name = e.location),
                            query = e.location, arriveBy = true, date = d.toLocalDate(), time = d.toLocalTime(),
                            note = e.title, sourceEventId = e.id, results = found))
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
        val inCalendar: Boolean = true,
        val busy: String? = null,
        val error: String? = null,
    ) {
        companion object {
            fun new(store: Store, now: Long): EditorState {
                val s = store.settings
                val t = Instant.ofEpochMilli(now + 3_600_000L).atZone(ZoneId.systemDefault())
                val rounded = t.toLocalTime().withSecond(0).withNano(0).let { it.withMinute(it.minute / 15 * 15) }
                return EditorState(date = t.toLocalDate(), time = rounded, prep = s.prepMin, walk = s.walkMin,
                    vehicleId = store.vehicles.firstOrNull { it.id == s.vehicleId }?.id ?: store.vehicles.first().id,
                    inCalendar = s.calendarId >= 0 || store.trips.isEmpty())
            }

            fun of(t: Trip): EditorState {
                val d = Instant.ofEpochMilli(t.target).atZone(ZoneId.systemDefault())
                return EditorState(t.id, t.dest, t.dest.name, emptyList(), t.origin, t.arriveBy, false,
                    d.toLocalDate(), d.toLocalTime(), t.prepMin, t.walkMin, t.vehicleId, t.avoidTolls, t.note,
                    t.sourceEventId, t.inCalendar)
            }
        }
    }

    private var editing: EditorState? = null
    private var searchInput: EditText? = null

    fun openEditor(st: EditorState) {
        editing = st
        go { editor() }
    }

    /** Modifie l'état du formulaire (en gardant ce qui a été tapé) et redessine sans perdre le défilement. */
    private fun update(f: (EditorState) -> EditorState) {
        val cur = editing ?: return
        val typed = searchInput?.text?.toString()
        editing = f(if (typed != null && typed != cur.query) cur.copy(query = typed) else cur)
        refreshScreen()
    }

    private fun editor(): View {
        val st = editing ?: return home()
        val s = store.settings
        val calc = ui.button(if (st.id == 0L) "Calculer et planifier" else "Recalculer", icon = "🧭") { compute(editing!!) }
        return page(if (st.id == 0L) "Nouveau trajet" else "Modifier le trajet", bottom = calc) { c ->
            // Destination.
            c.addView(sectionCard("📍", ui.red, "Où vas-tu ?") { b ->
                val search = ui.input("Adresse, lieu, ville…", st.query)
                searchInput = search
                search.setOnEditorActionListener { _, _, _ -> runSearch(); true }
                b.addView(ui.hbox().apply {
                    addView(search, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                    addView(ui.tv("🔍", 18f).apply {
                        gravity = Gravity.CENTER
                        background = ui.rounded(ui.accentSoft, 14)
                        ui.clickable(this, 14) { runSearch() }
                    }, LinearLayout.LayoutParams(ui.px(50), ui.px(50)).apply { leftMargin = ui.px(8) })
                })
                st.dest?.let { d ->
                    b.addView(ui.hbox().apply {
                        background = ui.rounded(ui.accentSoft, 14)
                        setPadding(ui.px(12), ui.px(10), ui.px(12), ui.px(10))
                        addView(ui.tv("✓", 16f, ui.accentText, true))
                        addView(ui.tv(d.name, 14.5f, ui.fg, true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
                    }, ui.lp(top = 10))
                }
                val choices = (if (st.results.isNotEmpty()) st.results
                else listOfNotNull(s.home?.copy(name = "Maison · ${s.home.name}")) + store.recent).filter { it.pos != st.dest?.pos }.take(6)
                if (choices.isNotEmpty()) {
                    b.addView(ui.tv(if (st.results.isEmpty()) "Récents" else "Résultats", 12.5f, ui.muted, true), ui.lp(top = 12, bottom = 2))
                    for (p in choices) b.addView(ui.hbox().apply {
                        setPadding(ui.px(4), ui.px(9), ui.px(4), ui.px(9))
                        addView(ui.tv(if (p.name.startsWith("Maison")) "🏠" else if (st.results.isEmpty()) "🕘" else "📍", 15f))
                        addView(ui.tv(p.name, 14.5f), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
                        ui.clickable(this, 12) {
                            val chosen = if (p.name.startsWith("Maison · ")) p.copy(name = p.name.removePrefix("Maison · ")) else p
                            update { it.copy(dest = chosen, query = chosen.name, results = emptyList()) }
                        }
                    })
                }
            })

            // Point de départ.
            c.addView(sectionCard("🏠", ui.accent, "D'où pars-tu ?", st.origin?.takeIf { it != s.home }?.name ?: "") { b ->
                b.addView(chips(listOfNotNull(
                    "Ma position" to (st.origin == null),
                    s.home?.let { "Maison" to (st.origin == it) },
                    "Autre adresse…" to (st.origin != null && st.origin != s.home),
                )) { label ->
                    when (label) {
                        "Ma position" -> update { it.copy(origin = null) }
                        "Maison" -> update { it.copy(origin = store.settings.home) }
                        else -> askAddress("Point de départ") { p -> update { it.copy(origin = p) } }
                    }
                })
            }, ui.lp(top = 12))

            // Heure.
            c.addView(sectionCard("🕘", ui.blue, "Quand ?") { b ->
                if (st.leaveNow) {
                    b.addView(ui.tv("Départ dès que possible, avec le trafic actuel.", 14f, ui.muted))
                    b.addView(ui.button("Choisir une heure", primary = false) { update { it.copy(leaveNow = false, arriveBy = true) } }, ui.lp(top = 10))
                } else {
                    b.addView(chips(listOf("Arriver à" to st.arriveBy, "Monter en voiture à" to !st.arriveBy)) { l ->
                        update { it.copy(arriveBy = l == "Arriver à") }
                    })
                    val today = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()
                    fun big(label: String, value: String, onClick: () -> Unit) = ui.vbox(12).apply {
                        background = ui.rounded(ui.cardAlt, 16, ui.line)
                        addView(ui.tv(label, 12f, ui.muted, true))
                        addView(ui.title(value, 19f), ui.lp(top = 2))
                        ui.clickable(this, 16) { onClick() }
                    }
                    b.addView(ui.pair(
                        big("Jour", when (st.date) {
                            today -> "Aujourd'hui"
                            today.plusDays(1) -> "Demain"
                            else -> Planner.dayName(st.date)
                        }) {
                            DatePickerDialog(this@MainActivity, { _, y, m, d -> update { it.copy(date = LocalDate.of(y, m + 1, d)) } },
                                st.date.year, st.date.monthValue - 1, st.date.dayOfMonth).show()
                        },
                        big(if (st.arriveBy) "Heure d'arrivée" else "Heure de départ", "${st.time.hour} h ${"%02d".format(st.time.minute)}") {
                            TimePickerDialog(this@MainActivity, { _, h, m -> update { it.copy(time = LocalTime.of(h, m)) } },
                                st.time.hour, st.time.minute, true).show()
                        },
                    ), ui.lp(top = 12))
                }
            }, ui.lp(top = 12))

            // Avant la route.
            c.addView(sectionCard("🧥", ui.orange, "Avant de prendre la route") { b ->
                b.addView(stepper("🧥", "Se préparer", st.prep, 5) { v -> update { it.copy(prep = v) } })
                b.addView(stepper("🚶", "Marcher jusqu'à la voiture", st.walk, 1) { v -> update { it.copy(walk = v) } }, ui.lp(top = 8))
                s.car?.let { car ->
                    b.addView(ui.tv("📍 Calculer la marche jusqu'à la voiture (${car.name})", 13.5f, ui.accentText, true).apply {
                        setPadding(ui.px(4), ui.px(10), ui.px(4), ui.px(6))
                        ui.clickable(this, 10) {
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
                    }, ui.lp(top = 4))
                }
            }, ui.lp(top = 12))

            // Véhicule et péages.
            c.addView(sectionCard("🚗", ui.purple, "Véhicule") { b ->
                b.addView(chips(store.vehicles.map { it.name to (it.id == st.vehicleId) }) { l ->
                    store.vehicles.firstOrNull { it.name == l }?.let { v -> update { it.copy(vehicleId = v.id) } }
                })
                b.addView(ui.toggle("🎫", ui.purple, "Éviter les péages", "Plus long, mais sans frais d'autoroute",
                    st.avoidTolls) { on -> update { it.copy(avoidTolls = on) } }, ui.lp(top = 10))
            }, ui.lp(top = 12))

            // Agenda.
            c.addView(sectionCard("📅", ui.blue, "Agenda") { b ->
                val cal = if (CalendarSync.canWrite(this)) calendarName() else null
                b.addView(ui.toggle(null, ui.blue, "Mettre le trajet dans l'agenda",
                    if (st.inCalendar) "Créneaux « Se préparer », « Marcher jusqu'à la voiture » et « Route »" +
                        (cal?.let { " dans « $it »" } ?: "")
                    else "Rien n'est ajouté à l'agenda", st.inCalendar) { on ->
                    if (on) withCalendar { update { it.copy(inCalendar = true) } } else update { it.copy(inCalendar = false) }
                })
            }, ui.lp(top = 12))

            st.error?.let { c.addView(ui.tv("⚠ $it", 14f, ui.red, true).apply {
                background = ui.rounded(ui.soft(ui.red), 14); setPadding(ui.px(14), ui.px(10), ui.px(14), ui.px(10))
            }, ui.lp(top = 14)) }
            st.busy?.let {
                c.addView(ui.hbox().apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(android.widget.ProgressBar(this@MainActivity).apply {
                        isIndeterminate = true
                        indeterminateTintList = android.content.res.ColorStateList.valueOf(ui.accent)
                    }, LinearLayout.LayoutParams(ui.px(22), ui.px(22)))
                    addView(ui.tv(it, 14f, ui.muted), LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { leftMargin = ui.px(10) })
                    Anim.fadeIn(this)
                }, ui.lp(top = 14))
            }
            c.addView(ui.tv("Itinéraire : ${providerName(s.effectiveProvider)}.", 12f, ui.muted).apply {
                gravity = Gravity.CENTER
            }, ui.lp(top = 14))
        }
    }

    private fun runSearch() {
        val q = searchInput?.text?.toString()?.trim().orEmpty()
        if (q.isBlank()) return
        update { it.copy(query = q, busy = "Recherche…", error = null) }
        bg {
            val r = runCatching { Places.search(this@MainActivity, q) }
            runOnUiThread {
                update { s ->
                    val list = r.getOrDefault(emptyList())
                    s.copy(results = list, busy = null, error = if (list.isEmpty()) "Aucune adresse trouvée pour « $q »." else null)
                }
            }
        }
    }

    private fun providerName(p: String) = when (p) {
        Routing.TOMTOM -> "TomTom, avec le trafic"
        Routing.GOOGLE -> "Google, avec le trafic et le prix exact des péages"
        else -> "OSRM, sans trafic (ajoute une clé TomTom dans les réglages pour le trafic)"
    }

    private fun compute(st0: EditorState) {
        val typed = searchInput?.text?.toString()
        val st = if (typed != null) st0.copy(query = typed) else st0
        val dest = st.dest ?: run { editing = st.copy(error = "Choisis d'abord une destination."); refreshScreen(); return }
        if (st.inCalendar && !CalendarSync.canWrite(this) && testNow == null) {
            withCalendar { compute(st) }
            return
        }
        val target = if (st.leaveNow) now() + (st.prep + st.walk) * 60_000L
        else LocalDateTime.of(st.date, st.time).atZone(zone).toInstant().toEpochMilli()
        val old = store.trip(st.id)
        val trip = Trip(
            id = if (st.id != 0L) st.id else store.newId(), dest = dest, origin = st.origin,
            arriveBy = st.arriveBy && !st.leaveNow, target = target, prepMin = st.prep, walkMin = st.walk,
            vehicleId = st.vehicleId, avoidTolls = st.avoidTolls, calendarIds = old?.calendarIds.orEmpty(),
            sourceEventId = st.sourceEventId, note = st.note, inCalendar = st.inCalendar,
        )
        editing = st.copy(busy = "Calcul de l'itinéraire et du trafic…", error = null)
        refreshScreen()
        bg {
            val r = runCatching { Trips.refresh(this, trip, now()) }
            runOnUiThread {
                r.onSuccess { t ->
                    store.remember(dest)
                    store.settings = store.settings.copy(vehicleId = t.vehicleId)
                    editing = null
                    searchInput = null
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
            val c = ui.chip(label, sel) { popKey = "chip:$label"; onPick(label) }
            if (sel) popIfChanged("chip:$label", c)
            row.addView(c, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                if (i > 0) leftMargin = ui.px(8)
            })
        }
        return HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) }
    }

    private fun stepper(icon: String, label: String, value: Int, step: Int, onChange: (Int) -> Unit): View = ui.hbox().apply {
        background = ui.rounded(ui.cardAlt, 16, ui.line)
        setPadding(ui.px(12), ui.px(10), ui.px(10), ui.px(10))
        addView(ui.tv(icon, 18f))
        addView(ui.tv(label, 14.5f), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
        fun btn(t: String, d: Int) = ui.tv(t, 22f, ui.accentText, true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ui.accentSoft) }
            ui.clickable(this, 20) { popKey = "step:$label"; onChange((value + d).coerceIn(0, 240)) }
        }
        addView(btn("−", -step), LinearLayout.LayoutParams(ui.px(40), ui.px(40)))
        addView(ui.tv("$value min", 16f, ui.fg, true).apply { gravity = Gravity.CENTER; popIfChanged("step:$label", this) },
            LinearLayout.LayoutParams(ui.px(72), WRAP_CONTENT))
        addView(btn("+", step), LinearLayout.LayoutParams(ui.px(40), ui.px(40)))
    }

    private fun askAddress(title: String, onPick: (Place) -> Unit) {
        val input = ui.input("Adresse")
        AlertDialog.Builder(this).setTitle(title).setView(FrameLayout(this).apply {
            setPadding(ui.px(20), ui.px(8), ui.px(20), 0); addView(input)
        }).setPositiveButton("Chercher") { _, _ ->
            val q = input.text.toString().trim()
            if (q.isBlank()) return@setPositiveButton
            bg {
                val r = runCatching { Places.search(this, q) }.getOrDefault(emptyList())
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

    // ---------- Fiche d'un trajet ----------

    private fun detail(id: Long): View {
        val t = store.trip(id) ?: return home()
        val p = t.plan ?: return home()
        val v = store.vehicle(t.vehicleId)
        val guide = ui.button("Guider jusqu'à destination", icon = "🧭") { startGuidance(t) }
        return page(t.dest.name.substringBefore(","), bottom = guide) { c ->
            val (st, col) = status(p)
            c.addView(ui.hbox().apply {
                addView(ui.pill(st, col))
            })
            c.addView(ui.tv("${Planner.day(p.arrival, now())} · ${t.dest.name}" +
                (if (t.note.isNotBlank()) "\n${t.note}" else ""), 13.5f, ui.muted), ui.lp(top = 8))

            // Carte, avec la distance et la durée par-dessus.
            val frame = FrameLayout(this).apply {
                background = if (ui.night) ui.rounded(ui.card, 22, ui.line) else ui.rounded(ui.card, 22)
                elevation = if (ui.night) 0f else ui.px(1.5f)
                clipToOutline = true
            }
            frame.addView(MapView(this).apply {
                points = Geo.decodePolyline(p.polyline)
                tollFlags = p.tollFlags
                if (entering) animateReveal()
            }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            frame.addView(ui.pill("🚗 ${Planner.distance(p.distanceM)} · ${Planner.duration(p.driveS)}", ui.fg, ui.card).apply {
                elevation = ui.px(2f)
                setPadding(ui.px(12), ui.px(6), ui.px(12), ui.px(6))
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply {
                setMargins(ui.px(12), 0, 0, ui.px(12))
            })
            if (p.tollFlags.contains('T')) frame.addView(ui.pill("▬ péage", ui.purple, ui.card).apply { elevation = ui.px(2f) },
                FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
                    setMargins(0, 0, ui.px(12), ui.px(12))
                })
            c.addView(frame, LinearLayout.LayoutParams(MATCH_PARENT, ui.px(230)).apply { topMargin = ui.px(12) })

            c.addView(ui.section("Horaires"))
            c.addView(ui.card(16).apply { addView(timeline(t)) })

            c.addView(ui.section("Route et coûts"))
            c.addView(ui.pair(
                ui.tile("⏱", ui.blue, "Route", Planner.duration(p.driveS),
                    if (!p.hasTraffic) "trafic non pris en compte"
                    else if (p.trafficDelayS >= 60) "dont ${Planner.duration(p.trafficDelayS)} de bouchons" else "sans bouchon"),
                ui.tile("🎫", ui.purple, "Péages", when {
                    p.tollCost <= 0 -> "Aucun"
                    p.tollExact -> Planner.money(p.tollCost)
                    else -> "≈ " + Planner.money(p.tollCost)
                }, if (p.tollCost > 0 && !p.tollExact) "${Planner.distance(p.tollDistanceM)} à péage, estimé" else if (p.tollCost > 0) "prix exact" else ""),
            ))
            c.addView(ui.pair(
                ui.tile(if (v.energy.electric) "🔌" else "⛽", ui.orange, if (v.energy.electric) "Électricité" else v.energy.label,
                    Planner.money(p.energyCost), Planner.qty(p.energyQty, v.energy.unit) + " · " + v.name),
                p.arrivalChargePct?.let { pct ->
                    ui.tile("🔋", if (pct < 10) ui.red else if (pct < 20) ui.orange else ui.accent, "Batterie à l'arrivée",
                        "${pct.roundToInt()} %", "au départ : ${v.chargePct} %")
                } ?: ui.tile("💶", ui.accent, "Total aller", Planner.money(p.tollCost + p.energyCost), "péages + " +
                    v.energy.label.lowercase()),
            ), ui.lp(top = 12))
            if (p.arrivalChargePct != null) {
                c.addView(ui.row("Total aller", Planner.money(p.tollCost + p.energyCost), ui.accentText, bold = true).apply {
                    setPadding(ui.px(6), ui.px(10), ui.px(6), 0)
                })
                if (p.arrivalChargePct < 10) c.addView(ui.tv("⚠ Batterie trop juste : prévois une recharge en route.", 13.5f, ui.red, true), ui.lp(top = 6))
            }
            if (p.noTollExtraS != null && p.noTollSaving != null) {
                c.addView(ui.card(14).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(ui.badge("🛣", ui.purple, 34))
                    addView(ui.tv("Sans péage : ${if (p.noTollExtraS >= 60) "+${Planner.duration(p.noTollExtraS)}" else "même durée"}" +
                        (if (p.noTollSaving > 0) ", ${Planner.money(p.noTollSaving)} d'économie" else ""), 13.5f),
                        LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
                }, ui.lp(top = 12))
            }

            // Agenda : ajouter ou retirer les créneaux.
            c.addView(ui.section("Agenda"))
            val cal = if (CalendarSync.canWrite(this)) calendarName() else null
            c.addView(ui.card(14).apply {
                addView(ui.toggle("📅", ui.blue, "Dans l'agenda",
                    when {
                        !t.inCalendar -> "Le trajet n'est pas dans l'agenda"
                        t.calendarIds.isEmpty() -> "Aucun agenda choisi : touche pour en choisir un"
                        else -> "${t.calendarIds.size} créneaux" + (cal?.let { " dans « $it »" } ?: "")
                    }, t.inCalendar && t.calendarIds.isNotEmpty()) { on ->
                    val apply = {
                        bg {
                            val saved = runCatching { Trips.setInCalendar(this@MainActivity, t, on) }.getOrNull()
                            runOnUiThread {
                                if (on && saved?.calendarIds.isNullOrEmpty()) toast("Choisis un agenda dans les réglages.")
                                else toast(if (on) "Ajouté à l'agenda." else "Retiré de l'agenda.")
                                refreshScreen()
                            }
                        }
                    }
                    if (on) withCalendar(apply) else apply()
                })
            })
            c.addView(ui.tv("Calculé à ${Planner.time(p.computedAt)} avec ${providerName(p.provider).substringBefore(",")}." +
                (if (store.settings.recheck) " Le trafic est revérifié avant le départ : rappels et agenda suivent." else ""),
                12f, ui.muted), ui.lp(top = 10))

            c.addView(ui.section("Autres actions"))
            c.addView(ui.pair(
                ui.button("Waze", primary = false) { openExternal(t, "waze") },
                ui.button("Google Maps", primary = false) { openExternal(t, "maps") },
            ))
            c.addView(ui.pair(
                ui.button("Modifier", primary = false, icon = "✏️") { openEditor(EditorState.of(t)) },
                ui.button("Supprimer", primary = false, icon = "🗑") {
                    AlertDialog.Builder(this@MainActivity).setMessage("Supprimer ce trajet, ses rappels et ses créneaux d'agenda ?")
                        .setPositiveButton("Supprimer") { _, _ -> Trips.delete(this@MainActivity, t); back() }
                        .setNegativeButton("Annuler", null).show()
                },
            ), ui.lp(top = 10))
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
        c.addView(ui.tv("La consommation est donnée à 50, 90 et 130 km/h : Départ l'applique à chaque morceau de " +
            "l'itinéraire selon sa vitesse (ville, route, autoroute).", 13.5f, ui.muted))
        for (v in store.vehicles) {
            c.addView(ui.card(14).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(ui.badge(if (v.energy.electric) "⚡" else "⛽", if (v.energy.electric) ui.accent else ui.orange, 44))
                addView(ui.vbox().apply {
                    addView(ui.tv(v.name, 16f, ui.fg, true))
                    addView(ui.tv("${fmt(v.c50)} · ${fmt(v.c90)} · ${fmt(v.c130)} ${v.energy.unit}/100 km · " +
                        "${fmt(v.price)} ${v.energy.priceUnit}", 12.5f, ui.muted))
                    addView(ui.hbox().apply {
                        addView(ui.pill(v.energy.label, ui.accentText))
                        if (v.energy.electric) addView(ui.pill("${fmt(v.batteryKwh)} kWh · ${v.chargePct} %", ui.blue),
                            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { leftMargin = ui.px(6) })
                        addView(ui.pill("Classe ${v.tollClass}", ui.purple),
                            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { leftMargin = ui.px(6) })
                    }, ui.lp(top = 6))
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
                addView(ui.tv("›", 24f, ui.muted))
                ui.clickable(this) { go { vehicleForm(v) } }
            }, ui.lp(top = 12))
        }
        c.addView(ui.section("Ajouter à partir d'un modèle"))
        for (pr in Vehicle.presets) c.addView(ui.card(12).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ui.badge(if (pr.energy.electric) "⚡" else "⛽", if (pr.energy.electric) ui.accent else ui.orange, 34))
            addView(ui.tv(pr.name, 15f), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(12) })
            addView(ui.tv("＋", 20f, ui.accentText, true))
            ui.clickable(this) { go { vehicleForm(pr.copy(id = store.newId())) } }
        }, ui.lp(bottom = 8))
    }

    private fun fmt(d: Double) = if (d == d.toLong().toDouble()) d.toLong().toString() else "%.2f".format(d).trimEnd('0').replace('.', ',')

    private fun num(e: EditText, def: Double) = e.text.toString().replace(',', '.').toDoubleOrNull() ?: def

    private fun vehicleForm(v0: Vehicle): View {
        var energy = v0.energy
        var tollClass = v0.tollClass
        val name = ui.input("Nom", v0.name)
        val c50 = ui.input("à 50 km/h", fmt(v0.c50), true)
        val c90 = ui.input("à 90 km/h", fmt(v0.c90), true)
        val c130 = ui.input("à 130 km/h", fmt(v0.c130), true)
        val price = ui.input("Prix", fmt(v0.price), true)
        val battery = ui.input("Batterie (kWh)", fmt(v0.batteryKwh), true)
        val charge = ui.input("Charge au départ (%)", v0.chargePct.toString(), true)
        val save = ui.button("Enregistrer", icon = "✓") {
            store.saveVehicle(Vehicle(v0.id, name.text.toString().ifBlank { "Véhicule" }, energy,
                num(c50, v0.c50), num(c90, v0.c90), num(c130, v0.c130), num(price, v0.price),
                num(battery, v0.batteryKwh), num(charge, v0.chargePct.toDouble()).toInt().coerceIn(1, 100), tollClass))
            back()
        }
        return page(v0.name, bottom = save) { c ->
            c.addView(ui.card(16).apply { addView(ui.field("Nom", name)) })
            val dynamic = ui.vbox()
            c.addView(dynamic)
            fun render() {
                dynamic.removeAllViews()
                dynamic.addView(sectionCard(if (energy.electric) "⚡" else "⛽", ui.orange, "Énergie") { b ->
                    b.addView(chips(Energy.values().map { it.label to (it == energy) }) { l ->
                        energy = Energy.values().first { it.label == l }; render()
                    })
                }, ui.lp(top = 12))
                dynamic.addView(sectionCard("📈", ui.blue, "Consommation", "en ${energy.unit} pour 100 km") { b ->
                    b.addView(ui.field("À 50 km/h (ville)", c50))
                    b.addView(ui.field("À 90 km/h (route)", c90), ui.lp(top = 8))
                    b.addView(ui.field("À 130 km/h (autoroute)", c130), ui.lp(top = 8))
                }, ui.lp(top = 12))
                dynamic.addView(sectionCard("💶", ui.accent, "Prix", energy.priceUnit) { b ->
                    b.addView(price)
                    if (energy.electric) b.addView(ui.tv("Recharge à la maison ≈ 0,20–0,28 €/kWh, borne rapide ≈ 0,45–0,60 €/kWh.",
                        12f, ui.muted), ui.lp(top = 6))
                }, ui.lp(top = 12))
                if (energy.electric) dynamic.addView(sectionCard("🔋", ui.accent, "Batterie") { b ->
                    b.addView(ui.field("Capacité utile (kWh)", battery))
                    b.addView(ui.field("Charge habituelle au départ (%)", charge), ui.lp(top = 8))
                }, ui.lp(top = 12))
                dynamic.addView(sectionCard("🎫", ui.purple, "Classe de péage") { b ->
                    b.addView(chips(listOf("1 : voiture" to (tollClass == 1), "2 : grand véhicule / remorque" to (tollClass == 2))) { l ->
                        tollClass = if (l.startsWith("2")) 2 else 1; render()
                    })
                }, ui.lp(top = 12))
            }
            render()
            if (store.vehicles.size > 1 && store.vehicles.any { it.id == v0.id }) {
                c.addView(ui.button("Supprimer ce véhicule", primary = false, icon = "🗑") {
                    store.vehicles = store.vehicles.filter { it.id != v0.id }; back()
                }, ui.lp(top = 16))
            }
        }
    }

    // ---------- Réglages ----------

    fun showSettings() = go { settings() }
    fun showDetail(id: Long) = go { detail(id) }
    fun showVehicles() = go { vehicles() }

    private fun settings(): View {
        val s = store.settings
        val tomtom = ui.input("Colle ta clé ici", s.tomtomKey)
        val google = ui.input("Colle ta clé ici", s.googleKey)
        val prep = ui.input("15", s.prepMin.toString(), true)
        val walk = ui.input("3", s.walkMin.toString(), true)
        val margin = ui.input("5", s.marginMin.toString(), true)
        val rate = ui.input("0,10", fmt(s.tollRate), true)
        val early = ui.input("10", s.earlyMin.toString(), true)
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
        val save = ui.button("Enregistrer", icon = "✓") {
            persist()
            Reminders.rescheduleAll(this)
            toast("Réglages enregistrés.")
            back()
        }
        return page("Réglages", bottom = save) { c ->
            c.addView(sectionCard("🚦", ui.red, "Itinéraire et trafic", "Utilisé : ${providerName(s.effectiveProvider)}") { b ->
                b.addView(ui.tv("Pour le trafic, il faut une clé : gratuite chez TomTom (developer.tomtom.com, 2 500 calculs " +
                    "par jour). Google donne en plus le prix exact des péages (clé «\u00A0Routes API\u00A0»). Sans clé, l'itinéraire " +
                    "est calculé sans trafic.", 13f, ui.muted))
                val names = listOf("Automatique" to "auto", "TomTom" to Routing.TOMTOM, "Google" to Routing.GOOGLE, "Sans clé" to Routing.OSRM)
                b.addView(chips(names.map { it.first to (s.provider == it.second) }) { l ->
                    store.settings = persist().copy(provider = names.first { it.first == l }.second); refreshScreen()
                }, ui.lp(top = 12))
                b.addView(ui.field("Clé TomTom", tomtom), ui.lp(top = 12))
                b.addView(ui.field("Clé Google Routes", google), ui.lp(top = 8))
            })

            c.addView(sectionCard("⏱", ui.orange, "Par défaut") { b ->
                b.addView(ui.pair(ui.field("Préparation (min)", prep), ui.field("Marche (min)", walk)))
                b.addView(ui.pair(ui.field("Marge à l'arrivée (min)", margin), ui.field("Péage estimé (€/km)", rate)), ui.lp(top = 8))
                b.addView(ui.divider())
                b.addView(ui.hbox().apply {
                    addView(ui.tv("🏠", 18f))
                    addView(ui.vbox().apply {
                        addView(ui.tv("Maison", 15f, ui.fg, true))
                        addView(ui.tv(s.home?.name ?: "Non indiquée (sert si la position est introuvable)", 12.5f, ui.muted))
                    }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = ui.px(10) })
                    addView(ui.tv(if (s.home == null) "Indiquer" else "Changer", 14f, ui.accentText, true).apply {
                        setPadding(ui.px(10), ui.px(8), ui.px(10), ui.px(8))
                        ui.clickable(this, 12) {
                            askAddress("Adresse de la maison") { p -> store.settings = persist().copy(home = p); refreshScreen() }
                        }
                    })
                })
            }, ui.lp(top = 12))

            c.addView(sectionCard("🔔", ui.accent, "Rappels") { b ->
                b.addView(ui.field("Prévenir avant la préparation (min, 0 = non)", early))
                b.addView(ui.toggle("🚦", ui.red, "Revérifier le trafic", "Avant le départ, et décaler rappels et agenda si besoin",
                    s.recheck) { on -> store.settings = persist().copy(recheck = on); refreshScreen() }, ui.lp(top = 8))
                if (Build.VERSION.SDK_INT in 31..32 && getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == false) {
                    b.addView(ui.button("Autoriser les rappels à l'heure exacte", primary = false) {
                        runCatching { startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
                    }, ui.lp(top = 8))
                }
            }, ui.lp(top = 12))

            c.addView(sectionCard("📅", ui.blue, "Agenda", "Où mettre les créneaux des trajets") { b ->
                if (!CalendarSync.canWrite(this)) {
                    b.addView(ui.button("Autoriser l'accès à l'agenda", primary = false) { persist(); withCalendar { refreshScreen() } })
                } else {
                    val cals = CalendarSync.calendars(this)
                    b.addView(chips(listOf("Aucun agenda" to (s.calendarId < 0)) + cals.map { it.name to (it.id == s.calendarId) }) { l ->
                        store.settings = persist().copy(calendarId = cals.firstOrNull { it.name == l }?.id ?: -1); refreshScreen()
                    })
                    b.addView(ui.tv("Chaque trajet peut aussi être ajouté ou retiré de l'agenda depuis sa fiche.", 12f, ui.muted), ui.lp(top = 8))
                }
            }, ui.lp(top = 12))

            c.addView(sectionCard("🧭", ui.purple, "Guidage") { b ->
                val apps = listOf("Départ" to "interne", "Waze" to "waze", "Google Maps" to "maps")
                b.addView(chips(apps.map { it.first to (s.navApp == it.second) }) { l ->
                    store.settings = persist().copy(navApp = apps.first { it.first == l }.second); refreshScreen()
                })
                b.addView(ui.toggle("🔊", ui.accent, "Voix", "Annonces des manœuvres", s.voice) { on ->
                    store.settings = persist().copy(voice = on); refreshScreen()
                }, ui.lp(top = 8))
                b.addView(ui.toggle("⚠️", ui.orange, "Priorités à droite", "Alertes stop, cédez-le-passage et priorité à droite " +
                    "(OpenStreetMap : les panneaux sur place font foi)", s.hazards) { on ->
                    store.settings = persist().copy(hazards = on); refreshScreen()
                })
            }, ui.lp(top = 12))
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
