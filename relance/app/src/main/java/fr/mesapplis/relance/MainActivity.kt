package fr.mesapplis.relance

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Toast
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Écran principal, en deux onglets :
 *  - « Aujourd'hui » : ta journée, ce qui attend une réponse, tes tâches ;
 *  - « Réglages » : tout ce qui se règle, regroupé par thème.
 */
class MainActivity : Activity() {
    companion object {
        private const val RC_AUTH = 1
        private const val RC_PERMS = 2
        const val TAB_TODAY = 0
        const val TAB_SETTINGS = 1
        private const val FIRST_TASKS = 8

        /** Pour les captures d'écran : données fixes, sans réseau ni agenda. */
        var testTasks: List<GTask>? = null
        var testEvents: List<CalendarRepo.DayEvent>? = null
        var testPending: List<Question>? = null
        var testNow: LocalDateTime? = null
        var testTab: Int? = null
        var testCalendars: List<CalendarInfo>? = null
    }

    private enum class Filter(val label: String) {
        ALL("Tout"), OVERDUE("En retard"), TODAY("Aujourd'hui"), SOON("À venir"), UNDATED("Sans date")
    }

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var ui: Ui
    private lateinit var page: FrameLayout
    private lateinit var nav: LinearLayout
    private var scroll: ScrollView? = null
    private var topInset = 0
    private var tab = TAB_TODAY

    // État des tâches : on montre d'abord la dernière liste connue, puis la version en ligne.
    private var tasks: List<GTask> = emptyList()
    private var lists: List<Pair<String, String>> = emptyList()
    private var tasksLoading = false
    private var tasksOnline = false
    private var tasksError: Throwable? = null
    private var filter = Filter.ALL
    private var showAllTasks = false
    private var showAllHistory = false
    private var tasksCard: View? = null

    private val testing get() = testTasks != null

    private fun now(): LocalDateTime = testNow ?: LocalDateTime.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        ui = Ui(this)
        tab = testTab ?: savedInstanceState?.getInt("tab") ?: TAB_TODAY

        // L'en-tête passe sous la barre d'état, la barre d'onglets sous la barre de navigation.
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val rootBox = ui.vbox().apply { setBackgroundColor(Pal.BG) }
        page = FrameLayout(this)
        rootBox.addView(page, ui.lp(h = 0, weight = 1f))
        nav = ui.hbox().apply {
            setBackgroundColor(Pal.CARD)
            elevation = ui.dpf(10f)
            setPadding(0, ui.dp(8), 0, ui.dp(10))
        }
        rootBox.addView(nav, ui.lp())
        setContentView(rootBox)
        rootBox.setOnApplyWindowInsetsListener { _, insets ->
            @Suppress("DEPRECATION")
            val top = insets.systemWindowInsetTop
            @Suppress("DEPRECATION")
            val bottom = insets.systemWindowInsetBottom
            nav.setPadding(0, ui.dp(8), 0, ui.dp(10) + bottom)
            if (top != topInset) { topInset = top; render() }
            insets
        }

        if (testing) {
            tasks = testTasks!!
            tasksOnline = true
        } else {
            tasks = prefs.cachedTasks()
            if (missingPermissions().isNotEmpty()) requestPermissions(missingPermissions(), RC_PERMS)
        }
        lists = tasks.map { it.listId to it.listTitle }.distinct()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    override fun onResume() {
        super.onResume()
        render()
        if (!testing) loadTasks()
    }

    // ================= Structure =================

    private fun render(keepScroll: Boolean = true) {
        val y = if (keepScroll) scroll?.scrollY ?: 0 else 0
        page.removeAllViews()
        val content = ui.vbox().apply { setPadding(0, 0, 0, ui.dp(28)) }
        if (tab == TAB_TODAY) buildToday(content) else buildSettings(content)
        val sv = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(content)
        }
        scroll = sv
        page.addView(sv)
        if (y > 0) sv.post { sv.scrollTo(0, y) }
        buildNav()
    }

    private fun switchTab(t: Int) {
        if (t == tab) { scroll?.smoothScrollTo(0, 0); return }
        tab = t
        render(keepScroll = false)
        ui.fadeIn(page.getChildAt(0), 14)
    }

    private fun buildNav() {
        nav.removeAllViews()
        fun item(label: String, kind: IconView.Kind, t: Int) {
            val on = tab == t
            val col = ui.vbox().apply { gravity = Gravity.CENTER_HORIZONTAL }
            val icon = IconView(this, kind, if (on) Pal.ACCENT else Pal.MUTED).apply {
                background = if (on) ui.rounded(Pal.ACCENT_SOFT, 100f) else null
            }
            col.addView(icon, LinearLayout.LayoutParams(ui.dp(64), ui.dp(32)))
            col.addView(ui.text(label, 12.5f, if (on) Pal.INK else Pal.MUTED, if (on) ui.bold else ui.medium).apply {
                setPadding(0, ui.dp(5), 0, 0)
                gravity = Gravity.CENTER
            })
            col.background = ui.ripple(null, 20f, Pal.alpha(Pal.ACCENT, 0x18))
            col.setOnClickListener { switchTab(t) }
            nav.addView(col, ui.lp(0, -2, 1f))
        }
        item("Aujourd'hui", IconView.Kind.SUN, TAB_TODAY)
        item("Réglages", IconView.Kind.GEAR, TAB_SETTINGS)
    }

    /** Grand en-tête dégradé (couleurs de l'aube), sous la barre d'état. */
    private fun header(title: String, subtitle: String, extra: View? = null, tall: Boolean = true): View {
        val frame = FrameLayout(this)
        frame.background = ui.gradient(Pal.NIGHT, Pal.DAWN, Pal.SUNRISE).apply {
            cornerRadii = FloatArray(8) { if (it >= 4) ui.dpf(32f) else 0f }
        }
        val sunSize = ui.dp(if (tall) 150 else 110)
        frame.addView(SunView(this), FrameLayout.LayoutParams(sunSize * 2, sunSize, Gravity.END or Gravity.TOP).apply {
            topMargin = topInset + ui.dp(if (tall) 4 else 0)
            marginEnd = -ui.dp(10)
        })
        val col = ui.vbox().apply {
            setPadding(ui.dp(24), topInset + ui.dp(if (tall) 30 else 24), ui.dp(24), ui.dp(if (tall) 58 else 28))
        }
        col.addView(ui.text(subtitle, 14f, 0xDDFFFFFF.toInt(), ui.medium))
        col.addView(ui.text(title, if (tall) 34f else 30f, Color.WHITE, ui.bold).apply { setPadding(0, ui.dp(8), 0, 0) })
        if (extra != null) col.addView(extra, ui.lp(-2, -2).apply { topMargin = ui.dp(16) })
        frame.addView(col)
        return frame
    }

    // ================= Onglet « Aujourd'hui » =================

    private fun buildToday(box: LinearLayout) {
        val n = now()
        val greeting = when (n.hour) {
            in 5..11 -> "Bonjour"
            in 12..17 -> "Bon après-midi"
            else -> "Bonsoir"
        }
        val date = n.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)).replaceFirstChar { it.uppercase() }
        box.addView(header(greeting, date, statusPill()))

        val today = n.toLocalDate()
        val events = testEvents ?: runCatching { CalendarRepo.todayEvents(this, prefs) }.getOrDefault(emptyList())
        val pending = testPending ?: runCatching { CalendarRepo.unanswered(this, prefs) }.getOrDefault(emptyList())
        val chosen = Checks.inChosenLists(prefs, tasks)
        val byBucket = chosen.groupBy { Logic.bucket(it.due, today, prefs.horizonDays) }
        val overdue = byBucket[Logic.Bucket.OVERDUE].orEmpty().size
        val dueToday = byBucket[Logic.Bucket.TODAY].orEmpty().size
        val meetings = events.count { !it.allDay }

        // Tuiles de résumé, qui chevauchent le bas de l'en-tête.
        val tiles = ui.hbox().apply { setPadding(ui.dp(16), 0, ui.dp(16), 0) }
        fun tile(value: Int, label: String, color: Int, last: Boolean = false, onClick: () -> Unit) {
            val t = ui.vbox().apply {
                background = ui.ripple(ui.rounded(Pal.CARD, 22f, 1, Pal.LINE), 22f, Pal.alpha(color, 0x22))
                elevation = ui.dpf(4f)
                setPadding(ui.dp(14), ui.dp(14), ui.dp(12), ui.dp(14))
                setOnClickListener { onClick() }
            }
            val active = value > 0
            t.addView(ui.hbox().apply {
                addView(ui.text(value.toString(), 26f, if (active) color else Pal.MUTED, ui.bold))
                addView(View(this@MainActivity), ui.lp(0, 1, 1f))
                addView(View(this@MainActivity).apply {
                    background = ui.rounded(if (active) Pal.alpha(color, 0x30) else Pal.LINE, 100f, 3,
                        if (active) color else Pal.LINE)
                }, LinearLayout.LayoutParams(ui.dp(12), ui.dp(12)))
            })
            t.addView(ui.text(label, 12.5f, Pal.MUTED, ui.medium, lines = 1).apply { setPadding(0, ui.dp(6), 0, 0) })
            tiles.addView(t, ui.lp(0, -2, 1f).apply { if (!last) marginEnd = ui.dp(10) })
        }
        tile(overdue, "en retard", Pal.RED) { jumpToTasks(Filter.OVERDUE) }
        tile(dueToday, "aujourd'hui", Pal.BLUE) { jumpToTasks(Filter.TODAY) }
        tile(meetings, "rendez-vous", Pal.DAWN, last = true) {
            scroll?.let { s -> agendaCardView?.let { s.smoothScrollTo(0, it.top - ui.dp(12)) } }
        }
        box.addView(tiles, ui.lp().apply { topMargin = -ui.dp(38) })

        setupCard()?.let { box.addView(it) }
        if (testing || Rituals.eveningDue(prefs, n)) box.addView(banner(IconView.Kind.MOON, "Bilan du soir",
            "Ce que tu as fait, ce qui reste, et tes 3 priorités de demain.", 0xFF0F0B2E.toInt(), Pal.NIGHT) {
            startActivity(Intent(this, EveningActivity::class.java))
        })
        if (!testing && Rituals.weeklyDue(prefs, n)) box.addView(banner(IconView.Kind.LIST, "Revue du dimanche",
            "Tes tâches sans date, une par une.", Pal.NIGHT, Pal.DAWN) {
            startActivity(Intent(this, WeekActivity::class.java))
        })
        if (pending.isNotEmpty()) box.addView(pendingCard(pending))
        if (prefs.morningEnabled) box.addView(morningCard())
        agendaCardView = null
        if (testEvents != null || CalendarRepo.hasPermission(this)) box.addView(agendaCard(events).also { agendaCardView = it })
        box.addView(tasksCard().also { tasksCard = it })
        historyCard()?.let { box.addView(it) }
    }

    private var agendaCardView: View? = null

    private fun statusPill(): View {
        val reason = if (testing) null else Checks.busyReason(this)
        val waiting = if (testing) 0 else Checks.waitingCount(this)
        val row = ui.hbox().apply {
            background = ui.rounded(0x26FFFFFF, 100f, 1, 0x33FFFFFF)
            setPadding(ui.dp(12), ui.dp(7), ui.dp(14), ui.dp(7))
        }
        row.addView(ui.dot(if (reason == null) 0xFF7BE0A4.toInt() else 0xFFFFD27A.toInt()),
            LinearLayout.LayoutParams(ui.dp(8), ui.dp(8)).apply { marginEnd = ui.dp(8) })
        val txt = (if (reason == null) "Je peux te notifier" else "En pause : $reason") +
            (if (waiting > 0) " · $waiting en attente" else "")
        row.addView(ui.text(txt, 13f, Color.WHITE, ui.medium, lines = 1))
        return row
    }

    private fun jumpToTasks(f: Filter) {
        filter = f
        showAllTasks = false
        render()
        scroll?.post { tasksCard?.let { scroll?.smoothScrollTo(0, it.top - ui.dp(12)) } }
    }

    /** « Bien démarrer » : n'apparaît que s'il manque quelque chose. */
    private fun setupCard(): View? {
        if (testing) return null
        class Step(val title: String, val sub: String, val ok: Boolean, val action: String, val run: () -> Unit)
        val steps = mutableListOf(
            Step("Agenda et notifications", "Pour lire ton agenda, y cocher ce qui est fait et te prévenir.",
                missingPermissions().isEmpty(), "Autoriser") { requestPermissions(missingPermissions(), RC_PERMS) },
            Step("Google Tasks", "Pour te relancer sur tes tâches.", prefs.tasksConnected, "Connecter") { connect() },
            Step("Réveils à l'heure précise", "Sinon Android retarde les rappels.", Scheduler.canExact(this), "Autoriser") {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            },
            Step("Batterie sans restriction", "Sinon les rappels arrivent tous d'un coup.",
                Scheduler.ignoresBatteryLimits(this), "Régler") { openBatterySettings() },
        )
        if (prefs.morningEnabled) steps += Step("Point du matin automatique",
            "Pour qu'il s'ouvre seul au premier déverrouillage.", Morning.canOverlay(this), "Autoriser") { openOverlaySettings() }
        val done = steps.count { it.ok }
        if (done == steps.size) return null

        val card = ui.card()
        card.addView(ui.cardHeader("Bien démarrer", "$done sur ${steps.size} prêts", Pal.ACCENT, IconView.Kind.SHIELD))
        card.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = steps.size
            progress = done
            progressTintList = ColorStateList.valueOf(Pal.ACCENT)
            progressBackgroundTintList = ColorStateList.valueOf(Pal.ACCENT_SOFT)
        }, ui.lp(h = ui.dp(6)).apply { setMargins(0, ui.dp(14), 0, ui.dp(6)) })
        steps.forEach { s -> card.addView(ui.statusRow(s.title, s.sub, s.ok, s.action, s.run)) }
        if (!prefs.tasksConnected) card.addView(ui.pill("Première fois ? Infos pour Google Cloud", Pal.MUTED,
            Ui.Style.TEXT) { showCloudInfo() }, ui.lp(-2, -2))
        return card
    }

    /** Les événements terminés sans réponse. */
    private fun pendingCard(pending: List<Question>): View {
        val card = ui.card()
        card.addView(ui.cardHeader("À faire le point",
            if (pending.size == 1) "1 événement attend ta réponse" else "${pending.size} événements attendent ta réponse",
            Pal.AMBER, IconView.Kind.BELL))
        pending.take(10).forEach { q ->
            val row = ui.vbox().apply { setPadding(ui.dp(2), ui.dp(12), 0, ui.dp(6)) }
            row.addView(ui.divider().apply { (layoutParams as LinearLayout.LayoutParams).setMargins(0, 0, 0, ui.dp(12)) })
            row.addView(ui.text(q.title, 15.5f, Pal.INK, ui.medium, lines = 2))
            row.addView(ui.text("Terminé ${Logic.dayTime(toLocal(q.end))}", 12.5f, Pal.MUTED).apply {
                setPadding(0, ui.dp(4), 0, ui.dp(12))
            })
            fun answer(action: String) = ui.collapse(row) {
                if (!testing) {
                    ActionReceiver().handle(this, ActionReceiver.eventIntent(action, q))
                    Notifier.cancel(this, Notifier.eventNotifId(q.key))
                    Notifier.tidyGroups(this, removedId = Notifier.eventNotifId(q.key))
                    if (action == ActionReceiver.EVENT_DONE) FollowUp.ask(this, q.title, "@default") { refreshSoon() }
                }
                render()
            }
            val notDone = Notifier.notDoneLabel(this, q)
            lateinit var other: View
            other = ui.pill("Autre…", Pal.MUTED, Ui.Style.TEXT) {
                PopupMenu(this, other).apply {
                    menu.add(0, 1, 0, "N'a pas eu lieu")
                    menu.add(0, 2, 1, "Ne plus me demander pour « ${q.title.take(30)} »")
                    setOnMenuItemClickListener {
                        answer(if (it.itemId == 1) ActionReceiver.EVENT_SKIPPED else ActionReceiver.EVENT_IGNORE)
                        true
                    }
                }.show()
            }
            row.addView(ui.chipRow(
                ui.pill("C'est fait", Pal.GREEN) { answer(ActionReceiver.EVENT_DONE) },
                ui.pill(notDone, Pal.INK, Ui.Style.OUTLINE) { answer(ActionReceiver.EVENT_NOT_DONE) },
                other,
            ))
            card.addView(row)
        }
        return card
    }

    /** Bandeau d'un rituel (bilan du soir, revue du dimanche). */
    private fun banner(icon: IconView.Kind, title: String, sub: String, from: Int, to: Int, onClick: () -> Unit): View {
        val card = ui.hbox().apply {
            background = ui.ripple(ui.gradient(from, to, radius = 24f, orientation = GradientDrawable.Orientation.LEFT_RIGHT),
                24f, 0x33FFFFFF)
            setPadding(ui.dp(18), ui.dp(16), ui.dp(16), ui.dp(16))
            elevation = ui.dpf(1.5f)
            layoutParams = ui.lp().apply { setMargins(ui.dp(16), ui.dp(14), ui.dp(16), 0) }
            setOnClickListener { onClick() }
        }
        card.addView(IconView(this, icon, 0xFFE8E2FF.toInt()).apply { background = ui.rounded(0x22FFFFFF, 14f) },
            LinearLayout.LayoutParams(ui.dp(42), ui.dp(42)).apply { marginEnd = ui.dp(14) })
        val col = ui.vbox()
        col.addView(ui.text(title, 16f, Color.WHITE, ui.bold))
        col.addView(ui.text(sub, 12.5f, 0xCCFFFFFF.toInt()).apply { setPadding(0, ui.dp(4), 0, 0) })
        card.addView(col, ui.lp(0, -2, 1f))
        card.addView(ui.text("Ouvrir", 13.5f, Pal.NIGHT, ui.medium).apply {
            background = ui.rounded(0xFFE8E2FF.toInt(), 100f)
            setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8))
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = ui.dp(10) })
        return card
    }

    /** Bandeau du point du matin. */
    private fun morningCard(): View {
        val read = prefs.morningDoneDay == now().toLocalDate().toEpochDay()
        val card = ui.hbox().apply {
            background = ui.ripple(ui.gradient(Pal.NIGHT, Pal.DAWN, radius = 24f,
                orientation = GradientDrawable.Orientation.LEFT_RIGHT), 24f, 0x33FFFFFF)
            setPadding(ui.dp(18), ui.dp(16), ui.dp(16), ui.dp(16))
            elevation = ui.dpf(1.5f)
            layoutParams = ui.lp().apply { setMargins(ui.dp(16), ui.dp(14), ui.dp(16), 0) }
            setOnClickListener { startActivity(Intent(this@MainActivity, BriefActivity::class.java)) }
        }
        card.addView(IconView(this, if (read) IconView.Kind.CHECK else IconView.Kind.SUN, 0xFFFFD59E.toInt()).apply {
            background = ui.rounded(0x22FFFFFF, 14f)
        }, LinearLayout.LayoutParams(ui.dp(42), ui.dp(42)).apply { marginEnd = ui.dp(14) })
        val col = ui.vbox()
        col.addView(ui.text("Point du matin", 16f, Color.WHITE, ui.bold))
        col.addView(ui.text(if (read) "Lu aujourd'hui. Tu peux le relire quand tu veux."
            else "Au premier déverrouillage, entre ${Logic.formatTime(Morning.from(prefs))} et ${Logic.formatTime(Morning.until(prefs))}.",
            12.5f, 0xCCFFFFFF.toInt()).apply { setPadding(0, ui.dp(4), 0, 0) })
        card.addView(col, ui.lp(0, -2, 1f))
        card.addView(ui.text("Voir", 13.5f, Pal.NIGHT, ui.medium).apply {
            background = ui.rounded(0xFFFFE7B0.toInt(), 100f)
            setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(8))
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = ui.dp(10) })
        return card
    }

    /** La journée en frise : le passé s'estompe, ce qui est en cours ressort. */
    private fun agendaCard(events: List<CalendarRepo.DayEvent>): View {
        val card = ui.card()
        val timed = events.filter { !it.allDay }.sortedBy { it.begin }
        val nowMs = now().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val left = timed.count { it.end > nowMs }
        card.addView(ui.cardHeader("Ton agenda",
            when {
                timed.isEmpty() -> "Aucun rendez-vous aujourd'hui"
                left == 0 -> "Journée terminée"
                left == 1 -> "1 rendez-vous à venir ou en cours"
                else -> "$left rendez-vous à venir ou en cours"
            }, Pal.DAWN, IconView.Kind.CALENDAR))
        val allDay = events.filter { it.allDay }
        if (allDay.isNotEmpty()) {
            val chips = allDay.map { e ->
                ui.text(e.title, 13f, Pal.DAWN, ui.medium, lines = 1).apply {
                    background = ui.rounded(Pal.alpha(Pal.DAWN, 0x18), 100f)
                    setPadding(ui.dp(12), ui.dp(7), ui.dp(12), ui.dp(7))
                }
            }
            card.addView(ui.chipRow(*chips.toTypedArray()), ui.lp().apply { topMargin = ui.dp(14) })
        }
        if (timed.isEmpty()) {
            card.addView(ui.text("Journée libre : je te relancerai quand ça t'arrange.", 14f, Pal.MUTED).apply {
                setPadding(0, ui.dp(14), 0, ui.dp(2))
            })
            return card
        }
        val list = ui.vbox().apply { setPadding(0, ui.dp(10), 0, 0) }
        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        timed.forEach { e ->
            val past = e.end <= nowMs
            val current = e.begin <= nowMs && nowMs < e.end
            val row = ui.hbox().apply { setPadding(0, ui.dp(6), 0, ui.dp(6)); alpha = if (past) 0.45f else 1f }
            val times = ui.vbox().apply { gravity = Gravity.END }
            times.addView(ui.text(toLocal(e.begin).format(fmt), 14f, Pal.INK, ui.bold))
            times.addView(ui.text(toLocal(e.end).format(fmt), 12f, Pal.MUTED).apply { setPadding(0, ui.dp(3), 0, 0) })
            row.addView(times, LinearLayout.LayoutParams(ui.dp(48), -2))
            row.addView(View(this).apply {
                background = ui.rounded(if (current) Pal.ACCENT else if (past) Pal.MUTED else Pal.alpha(Pal.DAWN, 0x88), 100f)
            }, LinearLayout.LayoutParams(ui.dp(4), ui.dp(38)).apply { setMargins(ui.dp(12), 0, ui.dp(14), 0) })
            val col = ui.vbox()
            col.addView(ui.text(e.title, 15f, Pal.INK, ui.medium, lines = 2))
            if (current) col.addView(ui.text("En cours", 12f, Pal.ACCENT, ui.bold).apply { setPadding(0, ui.dp(4), 0, 0) })
            row.addView(col, ui.lp(0, -2, 1f))
            list.addView(row)
        }
        card.addView(list)
        return card
    }

    private fun matches(f: Filter, t: GTask, today: LocalDate): Boolean {
        val b = Logic.bucket(t.due, today, prefs.horizonDays)
        return when (f) {
            Filter.ALL -> true
            Filter.OVERDUE -> b == Logic.Bucket.OVERDUE
            Filter.TODAY -> b == Logic.Bucket.TODAY
            Filter.SOON -> b == Logic.Bucket.UPCOMING || b == Logic.Bucket.LATER
            Filter.UNDATED -> t.due == null
        }
    }

    private fun tasksCard(): View {
        val card = ui.card()
        val today = now().toLocalDate()
        if (!prefs.tasksConnected && !testing) {
            card.addView(ui.cardHeader("Mes tâches", "Google Tasks n'est pas encore connecté", Pal.BLUE, IconView.Kind.LIST))
            card.addView(ui.text("Connecte ton compte pour voir tes tâches ici et être relancé dessus, " +
                "une notification par tâche.", 14f, Pal.MUTED).apply { setPadding(0, ui.dp(14), 0, ui.dp(14)) })
            card.addView(ui.pill("Connecter Google Tasks", Pal.BLUE, big = true) { connect() }, ui.lp(-2, -2))
            return card
        }
        val chosen = Checks.inChosenLists(prefs, tasks)
        val priorities = prefs.prioritiesFor(today)
        val sub = when {
            tasksError is NeedsAuthException -> "Connexion à renouveler"
            tasksError != null && !tasksOnline -> "Hors ligne · dernière liste connue"
            tasksLoading && !tasksOnline && tasks.isEmpty() -> "Chargement…"
            chosen.isEmpty() -> "Rien en cours"
            chosen.size == 1 -> "1 tâche en cours"
            else -> "${chosen.size} tâches en cours"
        }
        val refresh = IconView(this, IconView.Kind.REFRESH, Pal.MUTED).apply {
            background = ui.ripple(null, 100f)
            layoutParams = LinearLayout.LayoutParams(ui.dp(40), ui.dp(40))
            setOnClickListener { animate().rotationBy(360f).setDuration(600).start(); loadTasks() }
        }
        card.addView(ui.cardHeader("Mes tâches", sub, Pal.BLUE, IconView.Kind.LIST, refresh))
        if (tasksError is NeedsAuthException) {
            card.addView(ui.pill("Reconnecter Google Tasks", Pal.BLUE) { connect() }, ui.lp(-2, -2).apply { topMargin = ui.dp(12) })
        }

        // Filtres
        val counts = Filter.values().associateWith { f -> chosen.count { matches(f, it, today) } }
        if (chosen.isNotEmpty()) {
            val chips = Filter.values().filter { it == Filter.ALL || it == filter || counts.getValue(it) > 0 }.map { f ->
                ui.chip("${f.label}  ${counts.getValue(f)}", f == filter) { filter = f; showAllTasks = false; render() }
            }
            card.addView(ui.chipRow(*chips.toTypedArray()), ui.lp().apply { setMargins(0, ui.dp(16), 0, ui.dp(4)) })
        }

        val shown = chosen.filter { matches(filter, it, today) }
            .sortedWith(compareBy<GTask> { it.id !in priorities }.thenBy { it.due == null }.thenBy { it.due })
        if (shown.isEmpty() && !(tasksLoading && tasks.isEmpty())) {
            card.addView(ui.vbox().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, ui.dp(18), 0, ui.dp(8))
                addView(IconView(this@MainActivity, IconView.Kind.CHECK, Pal.GREEN).apply {
                    background = ui.rounded(Pal.GREEN_SOFT, 100f)
                }, LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)))
                addView(ui.text("Tout est à jour. Bravo !", 14.5f, Pal.MUTED, ui.medium).apply { setPadding(0, ui.dp(10), 0, 0) })
            })
        }
        val limit = if (showAllTasks) 300 else FIRST_TASKS
        shown.take(limit).forEach { card.addView(taskRow(it, today)) }
        if (shown.size > limit) card.addView(ui.pill(if (shown.size - limit == 1) "Voir 1 autre" else "Voir les ${shown.size - limit} autres", Pal.ACCENT, Ui.Style.TEXT) {
            showAllTasks = true; render()
        }, ui.lp(-2, -2))

        card.addView(ui.divider().apply { (layoutParams as LinearLayout.LayoutParams).setMargins(0, ui.dp(10), 0, ui.dp(12)) })
        card.addView(ui.hbox().apply {
            addView(ui.pill("Me relancer maintenant", Pal.BLUE, Ui.Style.TONAL) { runRemind() })
        })
        return card
    }

    private fun taskRow(t: GTask, today: LocalDate): View {
        val bucket = Logic.bucket(t.due, today, prefs.horizonDays)
        val urgent = bucket == Logic.Bucket.OVERDUE || bucket == Logic.Bucket.TODAY
        val color = when (bucket) {
            Logic.Bucket.OVERDUE -> Pal.RED
            Logic.Bucket.TODAY -> Pal.BLUE
            else -> Pal.MUTED
        }
        val row = ui.hbox().apply { setPadding(0, ui.dp(10), 0, ui.dp(10)) }
        val check = CheckCircle(this, if (bucket == Logic.Bucket.OVERDUE) Pal.RED else Pal.ACCENT)
        row.addView(check, LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)).apply { marginEnd = ui.dp(14) })
        val col = ui.vbox()
        col.addView(ui.text(t.title, 15f, Pal.INK, ui.medium, lines = 2))
        val dueTxt = t.due?.let {
            when (bucket) {
                Logic.Bucket.OVERDUE -> "En retard · ${Logic.relative(it, today)}"
                Logic.Bucket.TODAY -> "Aujourd'hui"
                else -> "${Logic.day(it)} · ${Logic.relative(it, today)}"
            }
        } ?: "Sans date"
        col.addView(ui.hbox().apply {
            setPadding(0, ui.dp(4), 0, 0)
            addView(ui.text(dueTxt, 12.5f, color, if (urgent) ui.medium else Typeface.DEFAULT, lines = 1))
            addView(ui.text("  ·  ${t.listTitle}", 12.5f, Pal.MUTED, lines = 1))
        })
        // Pastilles : priorité du jour, créneau calé, reports.
        val planned = prefs.plannedSlot(t.id)
        val postponed = prefs.postponeCount(t.id)
        val priority = t.id in prefs.prioritiesFor(today)
        val badges = listOfNotNull(
            if (priority) Triple("★ Priorité", 0xFFB7791F.toInt(), 0xFFFDF1DE.toInt()) else null,
            planned?.let { Triple("Calée ${Planner.describe(it).substringBefore(" ·")}", Pal.ACCENT, Pal.ACCENT_SOFT) },
            if (postponed > 0) Triple("Repoussée ×$postponed", if (postponed >= Logic.ZOMBIE_AFTER) Pal.RED else Pal.AMBER,
                if (postponed >= Logic.ZOMBIE_AFTER) Pal.RED_SOFT else Pal.AMBER_SOFT) else null,
        )
        if (badges.isNotEmpty()) col.addView(ui.hbox().apply {
            setPadding(0, ui.dp(6), 0, 0)
            badges.forEach { (label, fg, bg) ->
                addView(ui.text(label, 11.5f, fg, ui.medium, lines = 1).apply {
                    background = ui.rounded(bg, 100f)
                    setPadding(ui.dp(8), ui.dp(3), ui.dp(8), ui.dp(3))
                }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = ui.dp(6) })
            }
        })
        row.addView(col, ui.lp(0, -2, 1f))
        val more = IconView(this, IconView.Kind.MORE, Pal.MUTED).apply { background = ui.ripple(null, 100f) }
        row.addView(more, LinearLayout.LayoutParams(ui.dp(36), ui.dp(36)))

        fun complete() = check.check {
            ui.collapse(row) {
                tasks = tasks.filter { it.id != t.id }
                taskAction(t) { api -> api.complete(t.listId, t.id); Sync.taskCompleted(this, t.id) }
                if (!testing) FollowUp.ask(this, t.title, t.listId) { refreshSoon() }
            }
        }
        fun postpone(days: Long) = ui.collapse(row) {
            tasks = tasks.map { if (it.id == t.id) it.copy(due = today.plusDays(days)) else it }
            taskAction(t) { api -> api.setDue(t.listId, t.id, today.plusDays(days)) }
        }
        fun abandon() = ui.collapse(row) {
            tasks = tasks.filter { it.id != t.id }
            render()
            if (!testing) io.execute {
                ActionReceiver().handle(this, ActionReceiver.taskIntent(ActionReceiver.TASK_ABANDON, t))
                Notifier.cancel(this, Notifier.taskNotifId(t.id))
                Notifier.tidyGroups(this, removedId = Notifier.taskNotifId(t.id))
            }
        }
        check.setOnClickListener { complete() }
        more.setOnClickListener {
            PopupMenu(this, more).apply {
                menu.add(0, 1, 0, "C'est fait")
                if (planned == null) menu.add(0, 4, 1, "Caler un créneau dans l'agenda")
                else menu.add(0, 5, 1, "Annuler le créneau (${Planner.describe(planned).substringBefore(" ·")})")
                menu.add(0, 6, 2, if (priority) "Retirer des priorités du jour" else "Priorité du jour")
                menu.add(0, 2, 3, "Demain")
                menu.add(0, 3, 4, "Dans 1 semaine")
                menu.add(0, 7, 5, "Abandonner")
                setOnMenuItemClickListener {
                    when (it.itemId) {
                        1 -> complete(); 2 -> postpone(1); 3 -> postpone(7); 7 -> abandon()
                        4 -> planTask(t)
                        5 -> { if (!testing) io.execute { Planner.unplan(this@MainActivity, t.id, planned!!.key) }; main.postDelayed({ render() }, 300) }
                        6 -> { prefs.togglePriority(today, t.id); render() }
                    }
                    true
                }
            }.show()
        }
        row.setOnClickListener { more.performClick() }
        row.background = ui.ripple(null, 14f, Pal.alpha(Pal.ACCENT, 0x14))
        return row
    }

    private fun planTask(t: GTask) {
        if (testing) return
        io.execute {
            val r = runCatching { Planner.plan(this, t.listId, t.id, t.title) }
            main.post {
                r.onSuccess {
                    Notifier.cancel(this, Notifier.taskNotifId(t.id))
                    tasks = tasks.map { x -> if (x.id == t.id) x.copy(due = java.time.Instant.ofEpochMilli(it.begin)
                        .atZone(ZoneId.systemDefault()).toLocalDate()) else x }
                    toast("Calée : ${Planner.describe(it)}")
                    render()
                }.onFailure { toast(it.message ?: "Impossible de caler la tâche") }
            }
        }
    }

    private fun historyCard(): View? {
        val history = prefs.history()
        if (history.isEmpty()) return null
        val card = ui.card()
        val week = history.filter { it.end > System.currentTimeMillis() - 7 * 86_400_000L }
        val done = week.count { it.done }
        val counted = week.count { !it.skipped }
        card.addView(ui.cardHeader("Derniers bilans",
            if (week.isEmpty()) null else "$done fait${if (done > 1) "s" else ""} sur $counted cette semaine",
            Pal.GREEN, IconView.Kind.CLOCK))
        val n = if (showAllHistory) 15 else 4
        history.take(n).forEach { a ->
            val row = ui.hbox().apply { setPadding(0, ui.dp(12), 0, ui.dp(2)) }
            val (color, status) = when {
                a.skipped -> Pal.MUTED to "N'a pas eu lieu"
                a.done && a.ticked -> Pal.GREEN to "Fait · coché dans l'agenda"
                a.done -> Pal.GREEN to "Fait"
                a.taskCreated -> Pal.AMBER to "Pas fait · tâche créée"
                else -> Pal.RED to "Pas fait"
            }
            row.addView(ui.dot(color, 10), LinearLayout.LayoutParams(ui.dp(10), ui.dp(10)).apply { marginEnd = ui.dp(14) })
            val col = ui.vbox()
            col.addView(ui.text(a.title, 14.5f, Pal.INK, ui.medium, lines = 1))
            col.addView(ui.text("$status · ${Logic.dayTime(toLocal(a.end))}", 12.5f, Pal.MUTED).apply { setPadding(0, ui.dp(3), 0, 0) })
            row.addView(col, ui.lp(0, -2, 1f))
            card.addView(row)
        }
        if (history.size > 4) card.addView(ui.pill(if (showAllHistory) "Voir moins" else "Tout voir", Pal.ACCENT, Ui.Style.TEXT) {
            showAllHistory = !showAllHistory; render()
        }, ui.lp(-2, -2).apply { topMargin = ui.dp(6) })
        return card
    }

    // ================= Onglet « Réglages » =================

    private fun buildSettings(box: LinearLayout) {
        box.addView(header("Réglages", "Relance s'adapte à ta journée", tall = false))

        box.addView(group("Google Tasks", IconView.Kind.LIST, Pal.BLUE) { c ->
            if (prefs.tasksConnected) {
                c.addView(ui.statusRow("Connecté", prefs.account ?: "Compte Google", true))
                c.addView(ui.divider())
                c.addView(subTitle("Listes à me rappeler"))
                if (lists.isEmpty()) c.addView(ui.text(if (tasksLoading) "Chargement…" else "Aucune liste trouvée.", 14f, Pal.MUTED)
                    .apply { setPadding(ui.dp(4), ui.dp(8), 0, ui.dp(8)) })
                lists.forEach { (id, title) ->
                    val chosen = prefs.chosenLists
                    c.addView(ui.switchRow(title, null, chosen == null || id in chosen) { on ->
                        val cur = (prefs.chosenLists ?: lists.map { it.first }.toSet()).toMutableSet()
                        if (on) cur += id else cur -= id
                        prefs.chosenLists = cur
                    })
                }
                c.addView(ui.divider())
                c.addView(ui.pill("Déconnecter", Pal.RED, Ui.Style.TEXT) {
                    prefs.tasksConnected = false; prefs.account = null; render()
                }, ui.lp(-2, -2).apply { topMargin = ui.dp(4) })
            } else {
                c.addView(ui.text("Sans connexion, seules les questions après les événements fonctionnent.", 14f, Pal.MUTED)
                    .apply { setPadding(ui.dp(4), 0, 0, ui.dp(12)) })
                c.addView(ui.hbox().apply {
                    addView(ui.pill("Connecter", Pal.BLUE) { connect() })
                    addView(ui.pill("Infos Google Cloud", Pal.BLUE, Ui.Style.TEXT) { showCloudInfo() },
                        LinearLayout.LayoutParams(-2, -2).apply { marginStart = ui.dp(6) })
                })
            }
        })

        box.addView(group("Relances des tâches", IconView.Kind.BELL, Pal.ACCENT) { c ->
            c.addView(ui.switchRow("Me relancer sur mes tâches", "Une notification par tâche, aux heures choisies.",
                prefs.remindTasks) { prefs.remindTasks = it; Scheduler.schedule(this) })
            c.addView(ui.valueRow("Heures des relances", Logic.formatTimes(Logic.parseTimes(prefs.reminderTimes)).ifEmpty { "aucune" }) {
                editTimes()
            })
            c.addView(ui.stepper("Insister toutes les", "Sur le retard, l'urgent et les questions sans réponse.",
                prefs.nagHours, 0, 12, { if (it == 0) "jamais" else "$it h" }) {
                prefs.nagHours = it; Scheduler.schedule(this)
            })
            c.addView(ui.switchRow("Inclure les tâches sans date", null, prefs.remindUndated) { prefs.remindUndated = it })
            c.addView(ui.stepper("« À venir » couvre", "Au-delà, la tâche passe dans « Plus tard ».",
                prefs.horizonDays, 1, 60, { "$it j" }) { prefs.horizonDays = it })
            c.addView(ui.stepper("Durée d'un créneau", "Quand tu cales une tâche dans l'agenda (« Planifier »).",
                prefs.slotMinutes / 15, 1, 8, { Logic.duration(it * 15L) }) { prefs.slotMinutes = it * 15 })
        })

        box.addView(group("Après les événements", IconView.Kind.CALENDAR, Pal.DAWN) { c ->
            c.addView(ui.switchRow("Me demander si c'est fait", "À la fin de chaque événement de l'agenda.",
                prefs.askEvents) { prefs.askEvents = it })
            c.addView(ui.switchRow("Pas fait → créer une tâche", "Dans Google Tasks, pour aujourd'hui.",
                prefs.createTaskWhenNotDone) { prefs.createTaskWhenNotDone = it })
            c.addView(ui.switchRow("C'est fait → « Et ensuite ? »",
                "Après une tâche ou un événement terminé, propose d'écrire la prochaine étape, qui devient une tâche.",
                prefs.askFollowUp) { prefs.askFollowUp = it })
            c.addView(ui.divider())
            c.addView(subTitle("Agendas surveillés"))
            val cals = testCalendars ?: CalendarRepo.calendars(this)
            val watched = if (testCalendars != null) cals.filter { it.writable }.map { it.id }.toSet()
            else CalendarRepo.watchedIds(this, prefs)
            if (cals.isEmpty()) c.addView(ui.text("Aucun agenda trouvé (autorisation manquante ?)", 14f, Pal.MUTED)
                .apply { setPadding(ui.dp(4), ui.dp(8), 0, ui.dp(8)) })
            cals.forEach { cal ->
                c.addView(ui.switchRow(cal.name, cal.account, cal.id in watched) { on ->
                    val cur = CalendarRepo.watchedIds(this, prefs).map { it.toString() }.toMutableSet()
                    if (on) cur += cal.id.toString() else cur -= cal.id.toString()
                    prefs.chosenCalendars = cur
                })
            }
            val ignored = prefs.ignoredTitles()
            if (ignored.isNotEmpty()) {
                c.addView(ui.divider())
                c.addView(subTitle("Je ne demande plus pour"))
                ignored.forEach { (key, title) ->
                    val row = ui.hbox().apply { setPadding(ui.dp(4), ui.dp(6), 0, ui.dp(6)) }
                    row.addView(ui.text(title, 15f, Pal.INK, ui.medium, lines = 1), ui.lp(0, -2, 1f))
                    row.addView(ui.pill("Redemander", Pal.ACCENT, Ui.Style.TEXT) { prefs.unignore(key); render() })
                    c.addView(row)
                }
            }
        })

        box.addView(group("Rituels", IconView.Kind.MOON, 0xFF4A2A6E.toInt()) { c ->
            c.addView(ui.switchRow("Bilan du soir", "Ce que tu as fait, un geste par tâche restante, et tes 3 priorités de demain.",
                prefs.eveningEnabled) { prefs.eveningEnabled = it; Scheduler.schedule(this); render() })
            if (prefs.eveningEnabled) {
                val at = Rituals.eveningAt(prefs)
                c.addView(ui.valueRow("Heure du bilan", Logic.formatTime(at)) {
                    pickTime(at) { prefs.eveningAt = Logic.formatTime(it); Scheduler.schedule(this); Morning.ensure(this); render() }
                })
                c.addView(ui.switchRow("Obligatoire",
                    "En plein écran à l'heure du bilan puis à chaque déverrouillage, jusqu'à ce que tu " +
                        "touches Bonne nuit (avant minuit). Comme le point du matin, il faut l'autorisation " +
                        "de s'afficher par-dessus les autres applis.",
                    prefs.eveningForced) { prefs.eveningForced = it; Scheduler.schedule(this); Morning.ensure(this); render() })
                c.addView(ui.pill("Faire mon bilan maintenant", 0xFF4A2A6E.toInt(), Ui.Style.TONAL) {
                    startActivity(Intent(this, EveningActivity::class.java))
                }, ui.lp(-2, -2).apply { setMargins(ui.dp(4), ui.dp(2), 0, ui.dp(6)) })
            }
            c.addView(ui.divider())
            c.addView(ui.switchRow("Revue du dimanche", "Le récap de ta semaine à venir, puis les tâches sans date, une par une.",
                prefs.weeklyEnabled) { prefs.weeklyEnabled = it; Scheduler.schedule(this); render() })
            if (prefs.weeklyEnabled) {
                val days = java.time.DayOfWeek.values()
                fun dayName(i: Int) = days[i - 1].getDisplayName(java.time.format.TextStyle.FULL, Locale.FRENCH)
                c.addView(ui.valueRow("Jour", dayName(prefs.weeklyDay)) {
                    AlertDialog.Builder(this).setTitle("Jour de la revue")
                        .setSingleChoiceItems(days.map { dayName(it.value) }.toTypedArray(), prefs.weeklyDay - 1) { d, i ->
                            prefs.weeklyDay = i + 1; Scheduler.schedule(this); d.dismiss(); render()
                        }.show()
                })
                val at = Rituals.weeklyAt(prefs)
                c.addView(ui.valueRow("Heure", Logic.formatTime(at)) {
                    pickTime(at) { prefs.weeklyAt = Logic.formatTime(it); Scheduler.schedule(this); render() }
                })
                c.addView(ui.switchRow("Obligatoire",
                    "En plein écran à l'heure de la revue puis à chaque déverrouillage, jusqu'à ce que tu " +
                        "touches Revue terminée (avant minuit). Le bilan du soir attend qu'elle soit faite.",
                    prefs.weeklyForced) { prefs.weeklyForced = it; Scheduler.schedule(this); Morning.ensure(this); render() })
                c.addView(ui.pill("Faire ma revue maintenant", 0xFF4A2A6E.toInt(), Ui.Style.TONAL) {
                    startActivity(Intent(this, WeekActivity::class.java))
                }, ui.lp(-2, -2).apply { setMargins(ui.dp(4), ui.dp(2), 0, ui.dp(6)) })
            }
            c.addView(ui.divider())
            c.addView(ui.switchRow("Escalade en plein écran",
                "Une fois par jour, les tâches en retard depuis longtemps s'affichent en grand, à régler une par une.",
                prefs.escalateEnabled) { prefs.escalateEnabled = it; render() })
            if (prefs.escalateEnabled) c.addView(ui.stepper("En retard depuis", null, prefs.escalateDays, 2, 30,
                { "$it jours" }) { prefs.escalateDays = it })
        })

        box.addView(group("Quand me déranger", IconView.Kind.MOON, Pal.NIGHT) { c ->
            val start = Logic.parseTime(prefs.dayStart, LocalTime.of(8, 0))
            val end = Logic.parseTime(prefs.dayEnd, LocalTime.of(21, 0))
            c.addView(ui.valueRow("Début de journée", Logic.formatTime(start)) {
                pickTime(start) { prefs.dayStart = Logic.formatTime(it); Scheduler.schedule(this); render() }
            })
            c.addView(ui.valueRow("Fin de journée", Logic.formatTime(end)) {
                pickTime(end) { prefs.dayEnd = Logic.formatTime(it); Scheduler.schedule(this); render() }
            })
            c.addView(ui.switchRow("Attendre que mon agenda soit libre",
                "Rien pendant un événement, ni dans les 5 minutes avant.", prefs.waitUntilFree) {
                prefs.waitUntilFree = it; Scheduler.schedule(this)
            })
        })

        box.addView(group("Point du matin", IconView.Kind.SUN, Pal.SUNRISE) { c ->
            c.addView(ui.switchRow("Afficher mon point du matin",
                "Toute ta journée en plein écran au premier déverrouillage, à lire jusqu'en bas.",
                prefs.morningEnabled) {
                prefs.morningEnabled = it
                if (it) Morning.ensure(this) else stopService(Intent(this, MorningService::class.java))
                Scheduler.schedule(this)
                render()
            })
            if (prefs.morningEnabled) {
                val from = Morning.from(prefs)
                val until = Morning.until(prefs)
                c.addView(ui.valueRow("À partir de", Logic.formatTime(from)) {
                    pickTime(from) { prefs.morningFrom = Logic.formatTime(it); Scheduler.schedule(this); Morning.ensure(this); render() }
                })
                c.addView(ui.valueRow("Jusqu'à", Logic.formatTime(until)) {
                    pickTime(until) { prefs.morningUntil = Logic.formatTime(it); Scheduler.schedule(this); Morning.ensure(this); render() }
                })
                val overlay = testing || Morning.canOverlay(this)
                c.addView(ui.switchRow("Le lire à voix haute", "Avec la voix du téléphone, dès qu'il s'ouvre.",
                    prefs.morningSpeak) { prefs.morningSpeak = it })
                c.addView(ui.statusRow("S'ouvre tout seul", if (overlay) null else "Sinon, une notification à toucher.",
                    overlay, "Autoriser") { openOverlaySettings() })
                c.addView(ui.pill("Voir mon point maintenant", Pal.SUNRISE, Ui.Style.TONAL) {
                    startActivity(Intent(this, BriefActivity::class.java))
                }, ui.lp(-2, -2).apply { topMargin = ui.dp(6) })
            }
        })

        box.addView(group("Recevoir les rappels à l'heure", IconView.Kind.SHIELD, Pal.GREEN) { c ->
            c.addView(ui.text("Android endort les applis peu ouvertes : les rappels arrivent alors en retard, " +
                "puis tous d'un coup. Ces deux réglages l'en empêchent.", 13f, Pal.MUTED).apply { setPadding(ui.dp(4), 0, 0, ui.dp(4)) })
            c.addView(ui.statusRow("Réveils à l'heure précise", null, testing || Scheduler.canExact(this), "Autoriser") {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            })
            c.addView(ui.statusRow("Batterie sans restriction", null, testing || Scheduler.ignoresBatteryLimits(this), "Régler") {
                openBatterySettings()
            })
            val fmt = { t: Long -> if (t == 0L) "—" else Logic.dayTime(toLocal(t)) }
            c.addView(ui.text("Dernière vérification : ${fmt(prefs.lastRun)}\nProchain réveil : ${fmt(prefs.nextWake)}",
                12.5f, Pal.MUTED).apply { setPadding(ui.dp(4), ui.dp(8), 0, 0) })
        })

        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
        box.addView(ui.text("Relance $version", 12.5f, Pal.MUTED).apply {
            gravity = Gravity.CENTER
            setPadding(0, ui.dp(22), 0, 0)
        }, ui.lp())
    }

    private fun subTitle(s: String) = ui.text(s, 13f, Pal.MUTED, ui.medium).apply {
        setPadding(ui.dp(4), ui.dp(12), 0, ui.dp(2))
    }

    private fun group(title: String, icon: IconView.Kind, tint: Int, fill: (LinearLayout) -> Unit): View {
        val card = ui.card()
        card.addView(ui.cardHeader(title, null, tint, icon))
        val body = ui.vbox().apply { setPadding(0, ui.dp(8), 0, 0) }
        fill(body)
        card.addView(body)
        return card
    }

    private fun pickTime(current: LocalTime, onPick: (LocalTime) -> Unit) {
        TimePickerDialog(this, { _, h, m -> onPick(LocalTime.of(h, m)) }, current.hour, current.minute, true).show()
    }

    /** Les heures de relance : on en retire d'un geste, on en ajoute avec l'horloge. */
    private fun editTimes() {
        val times = Logic.parseTimes(prefs.reminderTimes).toMutableList()
        val body = ui.vbox().apply { setPadding(ui.dp(22), ui.dp(8), ui.dp(16), 0) }
        fun save() {
            prefs.reminderTimes = Logic.formatTimes(times)
            // Le prochain horaire compte à partir de maintenant.
            prefs.lastSlotHandled = System.currentTimeMillis()
            Scheduler.schedule(this)
        }
        fun fill() {
            body.removeAllViews()
            if (times.isEmpty()) body.addView(ui.text("Aucune heure : je n'insisterai que sur l'urgent.", 14f, Pal.MUTED)
                .apply { setPadding(0, ui.dp(8), 0, ui.dp(8)) })
            times.sorted().forEach { t ->
                val row = ui.hbox().apply { setPadding(0, ui.dp(4), 0, ui.dp(4)) }
                row.addView(IconView(this, IconView.Kind.CLOCK, Pal.ACCENT).apply {
                    background = ui.rounded(Pal.ACCENT_SOFT, 100f)
                }, LinearLayout.LayoutParams(ui.dp(34), ui.dp(34)))
                row.addView(ui.text(Logic.formatTime(t), 17f, Pal.INK, ui.medium).apply { setPadding(ui.dp(14), 0, 0, 0) },
                    ui.lp(0, -2, 1f))
                row.addView(ui.pill("Retirer", Pal.RED, Ui.Style.TEXT) { times.remove(t); save(); fill() })
                body.addView(row)
            }
        }
        fill()
        val dialog = AlertDialog.Builder(this)
            .setTitle("Heures des relances")
            .setView(body)
            .setPositiveButton("OK", null)
            .setNeutralButton("Ajouter", null)
            .setOnDismissListener { render() }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                pickTime(LocalTime.of(14, 0)) { t -> if (t !in times) { times += t; times.sort(); save(); fill() } }
            }
        }
        dialog.show()
    }

    private fun showCloudInfo() {
        val info = "Nom du package : $packageName\nEmpreinte SHA-1 : ${sha1()}"
        AlertDialog.Builder(this)
            .setTitle("Déclarer l'appli dans Google Cloud")
            .setMessage("La première fois, il faut déclarer Relance dans Google Cloud (étapes dans le README) avec :\n\n$info")
            .setPositiveButton("Copier") { _, _ ->
                getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Relance", info))
                toast("Copié")
            }
            .setNegativeButton("Fermer", null)
            .show()
    }

    private fun openOverlaySettings() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun openBatterySettings() {
        @android.annotation.SuppressLint("BatteryLife")
        val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
        runCatching { startActivity(i) }.onFailure {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    // ================= Tâches =================

    private fun loadTasks() {
        if (!prefs.tasksConnected || tasksLoading || testing) return
        tasksLoading = true
        io.execute {
            val result = runCatching {
                val api = GoogleAuth.api(this)
                val l = api.lists()
                val all = l.flatMap { (id, title) -> api.openTasks(id, title) }
                prefs.saveTasks(all)
                l to all
            }
            main.post {
                tasksLoading = false
                result.onSuccess { (l, all) ->
                    lists = l; tasks = all; tasksOnline = true; tasksError = null
                }.onFailure { tasksError = it }
                if (!isDestroyed) render()
            }
        }
    }

    private fun taskAction(t: GTask, op: (TasksApi) -> Unit) {
        render()
        if (testing) return
        Notifier.cancel(this, Notifier.taskNotifId(t.id))
        Notifier.tidyGroups(this, removedId = Notifier.taskNotifId(t.id))
        io.execute {
            val r = runCatching { op(GoogleAuth.api(this)) }
            main.post {
                r.exceptionOrNull()?.let { toast("Échec : ${it.message}") }
                loadTasks()
            }
        }
    }

    /** La suite vient d'être envoyée à Google Tasks : on recharge la liste un peu après. */
    private fun refreshSoon() = main.postDelayed({ if (!isFinishing) loadTasks() }, 4000)

    private fun runRemind() {
        io.execute {
            val r = runCatching { Checks.remindTasks(this) }
            main.post {
                when (val e = r.exceptionOrNull()) {
                    null -> toast("Relance envoyée")
                    is NeedsAuthException -> connect()
                    else -> toast("Échec : ${e.message}")
                }
            }
        }
    }

    // ================= Connexion Google =================

    private fun connect() {
        Identity.getAuthorizationClient(this).authorize(GoogleAuth.request(null))
            .addOnSuccessListener { res ->
                if (res.hasResolution()) {
                    try {
                        startIntentSenderForResult(res.pendingIntent!!.intentSender, RC_AUTH, null, 0, 0, 0)
                    } catch (e: Exception) {
                        toast("Connexion impossible : ${e.message}")
                    }
                } else onAuthorized(res)
            }
            .addOnFailureListener { showAuthError(it) }
    }

    @Deprecated("API Activity classique")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != RC_AUTH) return
        try {
            onAuthorized(Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data))
        } catch (e: Exception) {
            showAuthError(e)
        }
    }

    private fun onAuthorized(res: AuthorizationResult) {
        @Suppress("DEPRECATION")
        prefs.account = runCatching { res.toGoogleSignInAccount()?.email }.getOrNull()
        prefs.tasksConnected = true
        tasksError = null
        Notifier.cancelAuth(this)
        toast("Google Tasks connecté")
        render()
        loadTasks()
    }

    private fun showAuthError(e: Exception) {
        val code = (e as? ApiException)?.statusCode
        val msg = if (code == 10) {
            "Google refuse la connexion : l'appli n'est pas (encore) déclarée dans Google Cloud.\n\n" +
                "Suis les étapes du README avec :\nNom du package : $packageName\nSHA-1 : ${sha1()}"
        } else if (code == 16 || code == 12501) {
            "Connexion annulée."
        } else "Connexion impossible : ${e.message}"
        AlertDialog.Builder(this).setTitle("Google Tasks").setMessage(msg).setPositiveButton("OK", null).show()
    }

    // ================= Divers =================

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    private fun missingPermissions(): Array<String> {
        val wanted = mutableListOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        if (android.os.Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        return wanted.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.toTypedArray()
    }

    private fun sha1(): String = runCatching {
        val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val cert = info.signingInfo!!.apkContentsSigners[0].toByteArray()
        MessageDigest.getInstance("SHA-1").digest(cert).joinToString(":") { "%02X".format(it) }
    }.getOrDefault("?")

    private fun toLocal(ms: Long): LocalDateTime = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime()

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
