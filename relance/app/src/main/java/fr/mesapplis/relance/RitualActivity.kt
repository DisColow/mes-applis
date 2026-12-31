package fr.mesapplis.relance

import android.app.Activity
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

/** Données figées pour les captures d'écran des rituels (pas de réseau, pas d'agenda). */
object RitualTest {
    var tasks: List<GTask>? = null
    var doneToday: List<String>? = null
    var pending: List<Question>? = null
    var now: LocalDateTime? = null
    var forced = false
    var events: ((LocalDate) -> List<CalendarRepo.DayEvent>)? = null

    fun reset() { tasks = null; doneToday = null; pending = null; now = null; forced = false; events = null }
}

/**
 * Base des écrans de rituel (bilan du soir, revue du dimanche, escalade) :
 * fond dégradé, en-tête, cartes blanches, bouton fixe en bas, actions sur les tâches.
 */
abstract class RitualActivity : Activity() {
    protected lateinit var ui: Ui
    protected lateinit var prefs: Prefs
    protected lateinit var content: LinearLayout
    protected lateinit var scroll: ScrollView
    protected lateinit var footer: TextView
    protected val io = Executors.newSingleThreadExecutor()
    protected val main = Handler(Looper.getMainLooper())
    protected val testing get() = RitualTest.tasks != null

    protected fun now(): LocalDateTime = RitualTest.now ?: LocalDateTime.now()
    protected fun today(): LocalDate = now().toLocalDate()

    /** Couleurs du fond, de haut en bas. */
    protected abstract val colors: IntArray
    protected abstract val footerLabel: String
    protected abstract fun build()
    protected abstract fun onFooter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        prefs = Prefs(this)
        window.statusBarColor = colors.first()
        window.navigationBarColor = Color.WHITE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val frame = FrameLayout(this)
        frame.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
        val column = ui.vbox()
        scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER }
        content = ui.vbox().apply { setPadding(ui.dp(16), ui.dp(30), ui.dp(16), ui.dp(24)) }
        scroll.addView(content)
        column.addView(scroll, ui.lp(h = 0, weight = 1f))
        val bar = ui.vbox().apply {
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = FloatArray(8) { if (it < 4) ui.dpf(28f) else 0f }
            }
            setPadding(ui.dp(20), ui.dp(14), ui.dp(20), ui.dp(16))
            elevation = ui.dpf(8f)
        }
        footer = ui.text(footerLabel, 17f, Color.WHITE, ui.medium).apply {
            gravity = Gravity.CENTER
            background = ui.ripple(ui.gradient(colors.first(), colors.last(), radius = 27f,
                orientation = GradientDrawable.Orientation.LEFT_RIGHT), 27f, 0x33FFFFFF)
            setOnClickListener { onFooter() }
        }
        bar.addView(footer, ui.lp(h = ui.dp(54)))
        column.addView(bar)
        frame.addView(column)
        frame.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(frame)
        build()
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    // ------------------------------------------------------------ Mise en page

    protected fun header(hello: String, sub: String, art: View) {
        val box = FrameLayout(this)
        box.addView(art, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, ui.dp(120)))
        val col = ui.vbox().apply { setPadding(ui.dp(6), ui.dp(4), 0, ui.dp(10)) }
        col.addView(ui.text(hello, 34f, Color.WHITE, ui.light))
        col.addView(ui.text(sub, 17f, 0xE6FFFFFF.toInt(), ui.medium).apply { setPadding(0, ui.dp(6), 0, 0) })
        box.addView(col)
        content.addView(box)
    }

    protected fun note(s: String) = content.addView(ui.text(s, 14f, 0xD9FFFFFF.toInt()).apply {
        setPadding(ui.dp(6), ui.dp(4), ui.dp(6), ui.dp(4))
    })

    protected fun card(title: String, subtitle: String?, tint: Int, icon: IconView.Kind): LinearLayout {
        val c = ui.vbox().apply {
            background = ui.rounded(0xF7FFFFFF.toInt(), 24f)
            setPadding(ui.dp(18), ui.dp(16), ui.dp(18), ui.dp(14))
            elevation = ui.dpf(3f)
        }
        c.addView(ui.cardHeader(title, subtitle, tint, icon))
        content.addView(c, ui.lp().apply { topMargin = ui.dp(14) })
        return c
    }

    protected fun small(label: String, color: Int, style: Ui.Style = Ui.Style.TONAL, onClick: () -> Unit) =
        ui.pill(label, color, style, onClick = onClick).apply {
            textSize = 12.5f
            setPadding(ui.dp(12), ui.dp(7), ui.dp(12), ui.dp(7))
        }

    protected fun pills(vararg views: View) = ui.chipRow(*views)

    /** Ligne de tâche : titre, échéance, et une rangée de boutons. */
    protected fun taskRow(t: GTask, buttons: (TextView) -> List<View>): LinearLayout {
        val row = ui.vbox().apply { setPadding(0, ui.dp(12), 0, ui.dp(6)) }
        row.addView(ui.divider().apply { (layoutParams as LinearLayout.LayoutParams).setMargins(0, 0, 0, ui.dp(10)) })
        val title = ui.text(t.title, 15.5f, Pal.INK, ui.medium, lines = 2)
        row.addView(title)
        row.addView(ui.text(dueLabel(t) + "  ·  " + t.listTitle, 12.5f, dueColor(t), lines = 1).apply {
            setPadding(0, ui.dp(4), 0, ui.dp(10))
        })
        val status = ui.text("", 13f, Pal.GREEN, ui.medium).apply { visibility = View.GONE }
        row.addView(pills(*buttons(status).toTypedArray()))
        row.addView(status)
        return row
    }

    /** Montre le résultat d'une action à la place des boutons, et barre le titre. */
    protected fun resolved(row: LinearLayout, status: TextView, text: String, color: Int = Pal.GREEN, strike: Boolean = true) {
        (row.getChildAt(1) as? TextView)?.let { if (strike) it.paintFlags = it.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG }
        row.getChildAt(3).visibility = View.GONE
        status.text = text
        status.setTextColor(color)
        status.visibility = View.VISIBLE
        ui.fadeIn(status, 4)
    }

    protected fun dueLabel(t: GTask): String {
        val today = today()
        val d = t.due ?: return "Sans date"
        return when {
            d.isBefore(today) -> "En retard · ${Logic.relative(d, today)}"
            d == today -> "Aujourd'hui"
            else -> "${Logic.day(d)} · ${Logic.relative(d, today)}"
        }
    }

    protected fun dueColor(t: GTask): Int = when {
        t.due == null -> Pal.MUTED
        t.due.isBefore(today()) -> Pal.RED
        t.due == today() -> Pal.BLUE
        else -> Pal.MUTED
    }

    // ------------------------------------------------------------ Actions

    protected fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    /** Fait, Demain, Dans 1 semaine, Abandonner… comme depuis une notification. */
    protected fun taskAction(t: GTask, action: String) {
        if (testing) return
        if (action == ActionReceiver.TASK_DONE) FollowUp.ask(this, t.title, t.listId)
        val app = applicationContext
        io.execute {
            ActionReceiver().handle(app, ActionReceiver.taskIntent(action, t))
            Notifier.cancel(app, Notifier.taskNotifId(t.id))
            Notifier.tidyGroups(app, removedId = Notifier.taskNotifId(t.id))
        }
    }

    /** Cale la tâche dans le prochain moment libre ; [done] reçoit le texte à afficher. */
    protected fun plan(t: GTask, done: (String?, String?) -> Unit) {
        if (testing) { done("Calée : demain à 9h · 30 min", null); return }
        val app = applicationContext
        io.execute {
            val r = runCatching { Planner.plan(app, t.listId, t.id, t.title) }
            main.post {
                r.onSuccess {
                    Notifier.cancel(app, Notifier.taskNotifId(t.id))
                    done("Calée : ${Planner.describe(it)}", null)
                }.onFailure { done(null, it.message) }
            }
        }
    }

    /** Les tâches : d'abord les dernières connues, puis la version en ligne ([onFresh] si elle diffère). */
    protected fun loadTasks(onFresh: (List<GTask>) -> Unit): List<GTask> {
        RitualTest.tasks?.let { return Checks.inChosenLists(prefs, it) }
        val cached = Checks.inChosenLists(prefs, prefs.cachedTasks())
        if (prefs.tasksConnected) io.execute {
            val fresh = runCatching { GoogleAuth.api(this).allOpenTasks() }.getOrNull() ?: return@execute
            prefs.saveTasks(fresh)
            val chosen = Checks.inChosenLists(prefs, fresh)
            main.post { if (!isFinishing && chosen.map { it.id to it.due } != cached.map { it.id to it.due }) onFresh(chosen) }
        }
        return cached
    }

    // ------------------------------------------------------------ Rituel obligatoire

    /**
     * Rituel obligatoire (bilan du soir, revue du dimanche) : on ne le quitte qu'avec le bouton du bas,
     * après l'avoir parcouru jusqu'en bas. Retour ne fait rien ; quitté avec Accueil, il revient
     * (3 fois au plus, jamais pendant un appel), mais pas quand une autre appli, comme Impulsions,
     * s'ouvre par-dessus.
     */
    protected var forced = false
    protected var reachedEnd = false
    protected var finished = false
    private var leaves = 0
    private var leaveMessage = ""

    /** L'intention qui rouvre l'écran s'il est quitté alors qu'il est obligatoire. */
    protected open fun reopenIntent(): android.content.Intent? = null

    protected fun startForced(message: String) {
        leaveMessage = message
        blockBack(message)
        scroll.setOnScrollChangeListener { _, _, _, _, _ -> checkEnd() }
        scroll.post { checkEnd() }
        refreshFooter()
    }

    protected fun checkEnd() {
        if (!reachedEnd && !scroll.canScrollVertically(1)) { reachedEnd = true; refreshFooter() }
    }

    private fun refreshFooter() {
        val ok = !forced || reachedEnd
        footer.text = if (ok) footerLabel else "Va jusqu'en bas ↓"
        footer.alpha = if (ok) 1f else 0.75f
    }

    /** Pas encore parcouru jusqu'en bas : on y descend et le bouton ne ferme pas encore. */
    protected fun footerBlocked(): Boolean {
        if (!forced || reachedEnd) return false
        scroll.smoothScrollTo(0, content.height)
        main.postDelayed({ checkEnd() }, 400)
        return true
    }

    /** Rituel terminé : plus de blocage, et le service d'attente s'arrête s'il n'a plus rien à attendre. */
    protected fun releaseForced() {
        finished = true
        if (testing) return
        prefs.briefShownUntil = 0
        if (!Morning.waiting(this)) stopService(android.content.Intent(this, MorningService::class.java))
    }

    override fun onResume() {
        super.onResume()
        // Pas d'autre notification de Relance tant qu'un rituel obligatoire est à l'écran.
        if (forced && !finished) prefs.briefShownUntil = System.currentTimeMillis() + 15 * 60_000L
    }

    override fun onPause() {
        if (forced && !finished) prefs.briefShownUntil = 0
        super.onPause()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!forced || finished || testing) return
        val again = reopenIntent() ?: return
        leaves++
        if (leaves <= 3 && Morning.canOverlay(this)) main.postDelayed({
            if (!finished && !Morning.inCall(this)) runCatching { startActivity(again) }
        }, 700)
    }

    @Deprecated("Android 12 et moins")
    override fun onBackPressed() {
        if (forced && !finished) toast(leaveMessage) else @Suppress("DEPRECATION") super.onBackPressed()
    }

    /** « Retour » ne ferme pas l'écran (il faut choisir). */
    protected fun blockBack(message: String = "Choisis une réponse pour chaque tâche") {
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT) { toast(message) }
    }
}

// ================================================================== Bilan du soir

/**
 * Le bilan du soir : ce qui a été fait aujourd'hui, un geste pour chaque tâche encore ouverte
 * (Fait, Demain, Plus tard, Abandonner), puis le choix de 3 priorités pour demain.
 */
class EveningActivity : RitualActivity() {
    override val colors = intArrayOf(0xFF0F0B2E.toInt(), Pal.NIGHT, 0xFF4A2A6E.toInt())
    override val footerLabel = "Bonne nuit 🌙"
    private val chosen = linkedSetOf<String>()
    private val handled = mutableSetOf<String>()
    private var tasks: List<GTask> = emptyList()

    override fun build() {
        getSystemService(NotificationManager::class.java).cancel(Rituals.ID_EVENING)
        forced = if (testing) RitualTest.forced else Rituals.eveningPending(this)
        tasks = loadTasks { tasks = it; render() }
        chosen += prefs.prioritiesFor(today().plusDays(1))
        render()
        loadDone()
        if (forced) startForced("Termine ton bilan avec « Bonne nuit » en bas")
    }

    override fun reopenIntent() = Rituals.eveningIntent(this)

    private var doneCard: LinearLayout? = null

    private fun render() {
        val y = scroll.scrollY
        content.removeAllViews()
        val date = today().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)).replaceFirstChar { it.uppercase() }
        header("Bonsoir", date, MoonView(this))
        note("On boucle la journée : ce que tu as fait, ce qui reste, et tes priorités de demain.")

        doneCard = card("Ta journée", "Chargement…", Pal.GREEN, IconView.Kind.CHECK)
        showDone(RitualTest.doneToday)

        val pending = RitualTest.pending ?: runCatching { CalendarRepo.unanswered(this, prefs, 24) }.getOrDefault(emptyList())
        if (pending.isNotEmpty()) {
            val c = card("Bilans en attente", "As-tu fait ce que tu avais à faire ?", Pal.AMBER, IconView.Kind.BELL)
            pending.take(8).forEach { q -> c.addView(eventRow(q)) }
        }

        val today = today()
        val open = tasks.filter { it.due != null && !it.due.isAfter(today) && prefs.plannedSlot(it.id) == null }
            .sortedBy { it.due }
        val c = card("Encore ouvert",
            if (open.isEmpty()) "Rien en retard, rien pour aujourd'hui. Bravo !" else "Un geste pour chacune, et c'est réglé.",
            Pal.RED, IconView.Kind.LIST)
        open.forEach { t ->
            lateinit var row: LinearLayout
            row = taskRow(t) { status ->
                listOf(
                    small("C'est fait", Pal.GREEN, Ui.Style.FILLED) {
                        taskAction(t, ActionReceiver.TASK_DONE); handled += t.id; chosen -= t.id
                        resolved(row, status, "✓ Fait"); refreshPriorities()
                    },
                    small("Demain", Pal.BLUE) {
                        taskAction(t, ActionReceiver.TASK_TOMORROW); resolved(row, status, "→ Demain", Pal.BLUE, strike = false)
                    },
                    small("Plus tard", Pal.ACCENT) {
                        taskAction(t, ActionReceiver.TASK_NEXT_WEEK); handled += t.id; chosen -= t.id
                        resolved(row, status, "→ Dans une semaine", Pal.ACCENT, strike = false); refreshPriorities()
                    },
                    small("Abandonner", Pal.RED, Ui.Style.OUTLINE) {
                        taskAction(t, ActionReceiver.TASK_ABANDON); handled += t.id; chosen -= t.id
                        resolved(row, status, "Abandonnée", Pal.MUTED); refreshPriorities()
                    },
                )
            }
            c.addView(row)
        }

        prioritiesCard = card("Tes 3 priorités pour demain", null, Pal.SUNRISE, IconView.Kind.SUN)
        refreshPriorities()
        scroll.post { scroll.scrollTo(0, y) }
    }

    private var prioritiesCard: LinearLayout? = null

    /** Ce que je pourrais vouloir faire demain, dans l'ordre : retard, aujourd'hui, demain, bientôt, sans date. */
    private fun candidates(): List<GTask> {
        val tomorrow = today().plusDays(1)
        return tasks.filter { it.id !in handled }.sortedWith(compareBy<GTask>({
            val d = it.due
            when {
                it.id in chosen -> 0
                d == null -> 5
                d.isBefore(today()) -> 1
                d == today() -> 2
                d == tomorrow -> 3
                else -> 4
            }
        }, { it.due ?: LocalDate.MAX })).take(12)
    }

    private fun refreshPriorities() {
        val c = prioritiesCard ?: return
        while (c.childCount > 1) c.removeViewAt(1)
        val list = candidates()
        c.addView(ui.text(
            if (chosen.isEmpty()) "Touche l'étoile de 3 tâches au plus : je les mettrai en tête de ton point du matin, et j'insisterai surtout sur elles."
            else "${chosen.size} / 3 choisie${if (chosen.size > 1) "s" else ""}",
            13f, Pal.MUTED).apply { setPadding(0, ui.dp(8), 0, ui.dp(4)) })
        if (list.isEmpty()) c.addView(ui.text("Aucune tâche ouverte : demain est une page blanche.", 14f, Pal.MUTED)
            .apply { setPadding(0, ui.dp(8), 0, ui.dp(4)) })
        list.forEach { t ->
            val on = t.id in chosen
            val row = ui.hbox().apply {
                setPadding(0, ui.dp(10), 0, ui.dp(10))
                background = ui.ripple(null, 14f, Pal.alpha(Pal.SUNRISE, 0x22))
                alpha = if (!on && chosen.size >= 3) 0.45f else 1f
            }
            row.addView(ui.text(if (on) "★" else "☆", 24f, if (on) 0xFFE8A33D.toInt() else Pal.MUTED).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(ui.dp(36), -2).apply { marginEnd = ui.dp(10) })
            val col = ui.vbox()
            col.addView(ui.text(t.title, 15f, Pal.INK, if (on) ui.bold else ui.medium, lines = 2))
            col.addView(ui.text(dueLabel(t) + "  ·  " + t.listTitle, 12.5f, dueColor(t), lines = 1).apply {
                setPadding(0, ui.dp(3), 0, 0)
            })
            row.addView(col, ui.lp(0, -2, 1f))
            row.setOnClickListener {
                if (on) chosen -= t.id
                else if (chosen.size < 3) chosen += t.id
                else { toast("3 priorités au plus : retire-en une d'abord"); return@setOnClickListener }
                refreshPriorities()
            }
            c.addView(row)
        }
    }

    private fun eventRow(q: Question): View {
        val row = ui.vbox().apply { setPadding(0, ui.dp(12), 0, ui.dp(6)) }
        row.addView(ui.divider().apply { (layoutParams as LinearLayout.LayoutParams).setMargins(0, 0, 0, ui.dp(10)) })
        row.addView(ui.text(q.title, 15.5f, Pal.INK, ui.medium, lines = 2))
        row.addView(ui.text("Terminé ${Logic.dayTime(Instant.ofEpochMilli(q.end).atZone(ZoneId.systemDefault()).toLocalDateTime())}",
            12.5f, Pal.MUTED).apply { setPadding(0, ui.dp(4), 0, ui.dp(10)) })
        val status = ui.text("", 13f, Pal.GREEN, ui.medium).apply { visibility = View.GONE }
        fun answer(action: String, text: String, color: Int) {
            if (!testing) {
                val app = applicationContext
                io.execute {
                    ActionReceiver().handle(app, ActionReceiver.eventIntent(action, q))
                    Notifier.cancel(app, Notifier.eventNotifId(q.key))
                    Notifier.tidyGroups(app, removedId = Notifier.eventNotifId(q.key))
                }
                if (action == ActionReceiver.EVENT_DONE) FollowUp.ask(this, q.title, "@default")
            }
            row.getChildAt(3).visibility = View.GONE
            status.text = text; status.setTextColor(color); status.visibility = View.VISIBLE
        }
        row.addView(pills(
            small("C'est fait", Pal.GREEN, Ui.Style.FILLED) { answer(ActionReceiver.EVENT_DONE, "✓ Fait", Pal.GREEN) },
            small(Notifier.notDoneLabel(this, q), Pal.INK, Ui.Style.OUTLINE) {
                answer(ActionReceiver.EVENT_NOT_DONE, "Pas fait", Pal.RED)
            },
            small("N'a pas eu lieu", Pal.AMBER) { answer(ActionReceiver.EVENT_SKIPPED, "N'a pas eu lieu", Pal.MUTED) },
        ))
        row.addView(status)
        return row
    }

    /** Ce qui a été coché aujourd'hui (dans Google Tasks, où que ce soit) et les événements faits. */
    private fun loadDone() {
        if (RitualTest.doneToday != null || !prefs.tasksConnected) {
            showDone(RitualTest.doneToday ?: emptyList()); return
        }
        val start = today().atStartOfDay(ZoneId.systemDefault()).toInstant()
        io.execute {
            val r = runCatching { GoogleAuth.api(this).completedSince(start).map { it.first } }
            main.post { if (!isFinishing) showDone(r.getOrNull()) }
        }
    }

    private var doneTitles: List<String>? = null

    private fun showDone(titles: List<String>?) {
        if (titles != null) doneTitles = titles
        val c = doneCard ?: return
        while (c.childCount > 1) c.removeViewAt(1)
        val start = today().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val events = prefs.history().filter { it.done && it.end >= start }.map { it.title }
        val tasksDone = doneTitles
        val sub = (c.getChildAt(0) as LinearLayout).getChildAt(1) as LinearLayout
        (sub.getChildAt(1) as? TextView)?.text = when {
            tasksDone == null && prefs.tasksConnected -> "Chargement…"
            (tasksDone.orEmpty().size + events.size) == 0 -> "Rien de coché aujourd'hui. Demain est un autre jour."
            else -> listOfNotNull(
                tasksDone?.size?.takeIf { it > 0 }?.let { "$it tâche${if (it > 1) "s" else ""} faite${if (it > 1) "s" else ""}" },
                events.size.takeIf { it > 0 }?.let { "$it événement${if (it > 1) "s" else ""} fait${if (it > 1) "s" else ""}" },
            ).joinToString(" · ")
        }
        (tasksDone.orEmpty() + events).distinct().take(10).forEach { title ->
            val row = ui.hbox().apply { setPadding(0, ui.dp(8), 0, ui.dp(2)) }
            row.addView(IconView(this, IconView.Kind.CHECK, Pal.GREEN).apply { background = ui.rounded(Pal.GREEN_SOFT, 100f) },
                LinearLayout.LayoutParams(ui.dp(24), ui.dp(24)).apply { marginEnd = ui.dp(12) })
            row.addView(ui.text(title, 14.5f, Pal.INK, lines = 1), ui.lp(0, -2, 1f))
            c.addView(row)
        }
    }

    override fun onFooter() {
        if (footerBlocked()) return
        if (!testing) {
            prefs.setPriorities(today().plusDays(1), chosen.toSet())
            prefs.eveningDoneDay = today().toEpochDay()
            getSystemService(NotificationManager::class.java).cancel(Rituals.ID_EVENING)
        }
        releaseForced()
        if (!testing) {
            runCatching { Scheduler.schedule(this) }
        }
        toast(if (chosen.isEmpty()) "Bonne nuit !" else "Bonne nuit ! Tes ${chosen.size} priorités sont prêtes pour demain.")
        finish()
    }
}

// ================================================================== Revue du dimanche

/**
 * La revue du dimanche : d'abord le récap de la semaine à venir (jour par jour : rendez-vous et tâches,
 * avec ce qui est à rattraper), puis les tâches sans date, une par une : lui donner une date,
 * la garder sans date, la cocher ou l'abandonner. (Elles continuent de tourner dans les relances.)
 */
class WeekActivity : RitualActivity() {
    override val colors = intArrayOf(Pal.NIGHT, Pal.DAWN, Pal.SUNRISE)
    override val footerLabel = "Revue terminée ✓"
    private var items: List<GTask> = emptyList()
    private var all: List<GTask> = emptyList()
    private var index = 0
    private val outcomes = mutableMapOf<String, String>()
    private val eventsByDay = mutableMapOf<LocalDate, List<CalendarRepo.DayEvent>>()
    private var sortCard: View? = null

    override fun build() {
        getSystemService(NotificationManager::class.java).cancel(Rituals.ID_WEEKLY)
        forced = if (testing) RitualTest.forced else Rituals.weeklyPending(this)
        all = loadTasks { fresh -> all = fresh; items = merge(fresh); render(keepScroll = true) }
        items = all.filter { it.due == null }
        render()
        if (forced) startForced("Termine ta revue avec « Revue terminée » en bas")
    }

    override fun reopenIntent() = Rituals.weeklyIntent(this)

    private fun events(d: LocalDate): List<CalendarRepo.DayEvent> = eventsByDay.getOrPut(d) {
        RitualTest.events?.invoke(d) ?: runCatching { CalendarRepo.todayEvents(this, prefs, d) }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------ Semaine à venir

    private fun weekCard() {
        val today = today()
        val days = (1..7L).map { today.plusDays(it) }
        val late = all.filter { it.due != null && !it.due.isAfter(today) }.sortedBy { it.due }
        val week = all.filter { it.due != null && it.due.isAfter(today) && !it.due.isAfter(days.last()) }
        val nEvents = days.sumOf { events(it).size }
        val c = card("Ta semaine à venir",
            "${plural(week.size, "tâche")} · ${plural(nEvents, "rendez-vous", "rendez-vous")}", Pal.BLUE, IconView.Kind.CALENDAR)
        c.addView(ui.text("Touche une tâche pour la faire, la changer de jour ou l'abandonner.", 13f, Pal.MUTED)
            .apply { setPadding(0, ui.dp(8), 0, ui.dp(2)) })
        if (late.isNotEmpty()) {
            dayHeader(c, "À rattraper", "${plural(late.size, "tâche")} en retard ou pour aujourd'hui", Pal.RED)
            late.forEach { c.addView(weekTask(it, Pal.RED, dueLabel(it))) }
        }
        val prio = prefs.prioritiesFor(today.plusDays(1))
        days.forEach { d ->
            val ts = week.filter { it.due == d }
            val ev = events(d)
            val load = ts.size + ev.size
            val name = d.format(DateTimeFormatter.ofPattern("EEEE d", Locale.FRENCH)).replaceFirstChar { it.uppercase() }
            val sub = when {
                load == 0 -> "Libre 🌿"
                else -> listOfNotNull(
                    if (ev.isNotEmpty()) plural(ev.size, "rdv", "rdv") else null,
                    if (ts.isNotEmpty()) plural(ts.size, "tâche") else null,
                    if (load >= 6) "journée chargée" else null,
                ).joinToString(" · ")
            }
            dayHeader(c, name, sub, if (load >= 6) Pal.AMBER else Pal.MUTED)
            ev.take(4).forEach { e ->
                val row = ui.hbox().apply { setPadding(ui.dp(4), ui.dp(3), 0, ui.dp(3)) }
                row.addView(ui.text(if (e.allDay) "Journée" else hm(e.begin), 12.5f, Pal.BLUE, ui.medium),
                    LinearLayout.LayoutParams(ui.dp(58), -2))
                row.addView(ui.text(e.title, 13.5f, Pal.MUTED, lines = 1), ui.lp(0, -2, 1f))
                c.addView(row)
            }
            if (ev.size > 4) c.addView(ui.text("+ ${ev.size - 4} autres", 12.5f, Pal.MUTED).apply {
                setPadding(ui.dp(62), ui.dp(2), 0, ui.dp(2))
            })
            ts.forEach { c.addView(weekTask(it, if (it.id in prio) 0xFFE8A33D.toInt() else Pal.ACCENT,
                if (it.id in prio) "★ ${it.listTitle}" else it.listTitle)) }
        }
    }

    private fun plural(n: Int, one: String, many: String = one + "s") = "$n ${if (n > 1) many else one}"

    private fun hm(t: Long) = Logic.formatTime(Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime())

    private fun dayHeader(c: LinearLayout, title: String, sub: String, subColor: Int) {
        c.addView(ui.divider().apply { (layoutParams as LinearLayout.LayoutParams).setMargins(0, ui.dp(12), 0, ui.dp(10)) })
        val row = ui.hbox().apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(ui.text(title, 15.5f, Pal.INK, ui.bold), ui.lp(0, -2, 1f))
        row.addView(ui.text(sub, 12.5f, subColor, ui.medium))
        c.addView(row, ui.lp().apply { bottomMargin = ui.dp(4) })
    }

    private fun weekTask(t: GTask, color: Int, sub: String): View {
        val row = ui.hbox().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ui.dp(4), ui.dp(7), ui.dp(4), ui.dp(7))
            background = ui.ripple(null, 12f, Pal.alpha(color, 0x22))
        }
        row.addView(ui.dot(color, 9), LinearLayout.LayoutParams(ui.dp(9), ui.dp(9)).apply { marginEnd = ui.dp(12) })
        val col = ui.vbox()
        col.addView(ui.text(t.title, 15f, Pal.INK, ui.medium, lines = 2))
        col.addView(ui.text(sub, 12f, Pal.MUTED, lines = 1).apply { setPadding(0, ui.dp(2), 0, 0) })
        row.addView(col, ui.lp(0, -2, 1f))
        row.addView(IconView(this, IconView.Kind.MORE, Pal.MUTED), LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)))
        row.setOnClickListener {
            android.widget.PopupMenu(this, row).apply {
                menu.add(0, 1, 0, "C'est fait")
                menu.add(0, 2, 1, "Changer de jour")
                menu.add(0, 3, 2, "Abandonner")
                setOnMenuItemClickListener {
                    when (it.itemId) {
                        1 -> { taskAction(t, ActionReceiver.TASK_DONE); drop(t, "✓ Faite") }
                        2 -> moveTask(t)
                        3 -> { taskAction(t, ActionReceiver.TASK_ABANDON); drop(t, "Abandonnée") }
                    }
                    true
                }
            }.show()
        }
        return row
    }

    private fun drop(t: GTask, msg: String) {
        all = all.filter { it.id != t.id }
        toast("$msg : ${t.title}")
        render(keepScroll = true)
    }

    private fun moveTask(t: GTask) {
        val d = t.due?.takeIf { it.isAfter(today()) } ?: today().plusDays(1)
        DatePickerDialog(this, { _, y, m, day ->
            val due = LocalDate.of(y, m + 1, day)
            if (!testing) ActionReceiver.work(applicationContext, ActionReceiver.TASK_SET_DUE, mapOf(
                "listId" to t.listId, "taskId" to t.id, "title" to t.title, "due" to due.toString()))
            all = all.map { if (it.id == t.id) it.copy(due = due) else it }
            toast("${t.title} → ${Logic.day(due)}")
            render(keepScroll = true)
        }, d.year, d.monthValue - 1, d.dayOfMonth).apply { datePicker.minDate = System.currentTimeMillis() }.show()
    }

    /** Nouvelle liste en ligne : on garde l'ordre et ce qui a déjà été trié. */
    private fun merge(fresh: List<GTask>): List<GTask> {
        val undated = fresh.filter { it.due == null || it.id in outcomes }
        val known = items.map { it.id }
        return items.filter { i -> undated.any { it.id == i.id } || i.id in outcomes } +
            undated.filter { it.id !in known }
    }

    private fun render(keepScroll: Boolean = false) {
        val y = scroll.scrollY
        content.removeAllViews()
        val date = today().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)).replaceFirstChar { it.uppercase() }
        header("Ta revue", date, SunView(this))
        note("Ta semaine à venir d'un coup d'œil, puis tes tâches sans date, une par une.")
        weekCard()
        if (keepScroll) scroll.post { scroll.scrollTo(0, y) }

        content.addView(ui.text("Tes tâches sans date", 20f, Color.WHITE, ui.medium).apply {
            setPadding(ui.dp(6), ui.dp(28), 0, 0)
        })
        content.addView(ui.text("Elles continuent aussi de revenir dans les relances.", 14f, 0xD9FFFFFF.toInt()).apply {
            setPadding(ui.dp(6), ui.dp(4), 0, 0)
        })
        val total = items.size
        if (total == 0) {
            val c = card("Aucune tâche sans date", "Tout a une date. Rien à trier cette semaine.", Pal.GREEN, IconView.Kind.CHECK)
            c.setPadding(c.paddingLeft, c.paddingTop, c.paddingRight, ui.dp(18))
            sortCard = c
            return
        }
        if (index >= total) {
            val dated = outcomes.values.count { it.startsWith("📅") }
            val c = card("Tout est trié 👏", "$total tâche${if (total > 1) "s" else ""} passée${if (total > 1) "s" else ""} en revue" +
                (if (dated > 0) " · $dated datée${if (dated > 1) "s" else ""}" else ""), Pal.GREEN, IconView.Kind.CHECK)
            items.forEach { t ->
                val row = ui.hbox().apply { setPadding(0, ui.dp(8), 0, ui.dp(2)) }
                row.addView(ui.text(t.title, 14f, Pal.INK, lines = 1), ui.lp(0, -2, 1f))
                row.addView(ui.text(outcomes[t.id] ?: "", 12.5f, Pal.MUTED).apply { setPadding(ui.dp(10), 0, 0, 0) })
                c.addView(row)
            }
            c.addView(small("Revoir depuis le début", Pal.ACCENT, Ui.Style.TEXT) { index = 0; render(); toSort() },
                ui.lp(-2, -2).apply { topMargin = ui.dp(8) })
            sortCard = c
            return
        }

        val t = items[index]
        val c = card("Tâche ${index + 1} sur $total", t.listTitle, Pal.ACCENT, IconView.Kind.LIST)
        c.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = total; progress = index
            progressTintList = android.content.res.ColorStateList.valueOf(Pal.ACCENT)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Pal.ACCENT_SOFT)
        }, ui.lp(h = ui.dp(6)).apply { setMargins(0, ui.dp(14), 0, ui.dp(14)) })
        c.addView(ui.text(t.title, 22f, Pal.INK, ui.bold))
        if (t.notes.isNotEmpty()) c.addView(ui.text(t.notes.take(400), 14f, Pal.MUTED).apply { setPadding(0, ui.dp(8), 0, 0) })
        val postponed = prefs.postponeCount(t.id)
        if (postponed > 0) c.addView(ui.text("Repoussée $postponed fois", 13f, Pal.AMBER, ui.medium).apply {
            setPadding(0, ui.dp(8), 0, 0)
        })
        outcomes[t.id]?.let { c.addView(ui.text("Déjà trié : $it", 13f, Pal.GREEN, ui.medium).apply { setPadding(0, ui.dp(8), 0, 0) }) }

        val actions = ui.vbox().apply { setPadding(0, ui.dp(18), 0, 0) }
        fun big(label: String, color: Int, style: Ui.Style, onClick: () -> Unit) =
            actions.addView(ui.pill(label, color, style, big = true, onClick = onClick), ui.lp().apply { bottomMargin = ui.dp(8) })
        big("Lui donner une date", Pal.ACCENT, Ui.Style.FILLED) { pickDate(t) }
        big("Garder sans date", Pal.INK, Ui.Style.OUTLINE) { next(t, "gardée") }
        actions.addView(ui.hbox().apply {
            addView(ui.pill("C'est fait", Pal.GREEN, Ui.Style.TONAL, big = true) {
                taskAction(t, ActionReceiver.TASK_DONE); next(t, "✓ faite")
            }, ui.lp(0, -2, 1f).apply { marginEnd = ui.dp(8) })
            addView(ui.pill("Abandonner", Pal.RED, Ui.Style.TONAL, big = true) {
                taskAction(t, ActionReceiver.TASK_ABANDON); next(t, "abandonnée")
            }, ui.lp(0, -2, 1f))
        })
        c.addView(actions)
        if (index > 0) c.addView(small("← Précédente", Pal.MUTED, Ui.Style.TEXT) { index--; render(); toSort() }, ui.lp(-2, -2))
        sortCard = c
        ui.fadeIn(c, 12)
    }

    /** Après un tri, on reste sur la carte de tri (sous le récap de la semaine). */
    private fun toSort() = scroll.post { sortCard?.let { scroll.smoothScrollTo(0, (it.top - ui.dp(70)).coerceAtLeast(0)) } }

    private fun next(t: GTask, outcome: String) {
        outcomes[t.id] = outcome
        // Une tâche datée ici apparaît aussi dans la semaine à venir.
        all = all.map { a -> if (a.id == t.id && outcome.startsWith("📅")) a.copy(due = pickedDue ?: a.due) else a }
            .filter { a -> !(a.id == t.id && (outcome.startsWith("✓") || outcome == "abandonnée")) }
        index++
        render()
        toSort()
    }

    private var pickedDue: LocalDate? = null

    private fun pickDate(t: GTask) {
        val d = today().plusDays(1)
        DatePickerDialog(this, { _, y, m, day ->
            val due = LocalDate.of(y, m + 1, day)
            if (!testing) ActionReceiver.work(applicationContext, ActionReceiver.TASK_SET_DUE, mapOf(
                "listId" to t.listId, "taskId" to t.id, "title" to t.title, "due" to due.toString()))
            pickedDue = due
            next(t, "📅 ${Logic.day(due)}")
        }, d.year, d.monthValue - 1, d.dayOfMonth).apply { datePicker.minDate = System.currentTimeMillis() }.show()
    }

    override fun onFooter() {
        if (footerBlocked()) return
        if (!testing) {
            prefs.weeklyDoneWeek = Logic.weekKey(today())
            getSystemService(NotificationManager::class.java).cancel(Rituals.ID_WEEKLY)
        }
        releaseForced()
        if (!testing) {
            runCatching { Scheduler.schedule(this) }
            // Le dimanche soir, le bilan du soir peut attendre derrière la revue : il prend la suite.
            if (Rituals.eveningPending(this)) main.postDelayed({ Rituals.showEvening(applicationContext) }, 600)
        }
        finish()
    }
}

// ================================================================== Escalade

/**
 * Les tâches en retard depuis longtemps, en plein écran, une par une. On ne peut pas fermer
 * sans choisir pour chacune : fait, calée dans l'agenda, abandonnée, ou « pas aujourd'hui ».
 */
class EscalationActivity : RitualActivity() {
    override val colors = intArrayOf(0xFF1E1240.toInt(), 0xFF6B1E4A.toInt(), 0xFFC2453F.toInt())
    override val footerLabel = "Choisis pour chaque tâche"
    private var items: List<GTask> = emptyList()
    private var index = 0
    private var busy = false

    override fun build() {
        getSystemService(NotificationManager::class.java).cancel(Rituals.ID_ESCALATE)
        items = Rituals.escalationCandidates(prefs, loadTasks { }, today())
        if (items.isEmpty() && !testing) { finish(); return }
        blockBack()
        render()
    }

    private fun render() {
        content.removeAllViews()
        val total = items.size
        header("Ça traîne…", "${total} tâche${if (total > 1) "s" else ""} en retard depuis plus de ${prefs.escalateDays} jours",
            View(this))
        if (index >= total) {
            card("C'est réglé 💪", "Merci d'avoir tranché. Les relances continuent pour le reste.", Pal.GREEN, IconView.Kind.CHECK)
            footer.text = "Fermer"
            return
        }
        val t = items[index]
        val c = card("${index + 1} sur $total", t.listTitle, Pal.RED, IconView.Kind.CLOCK)
        val late = Logic.daysLate(t.due!!, today())
        c.addView(ui.text("En retard depuis $late jours", 15f, Pal.RED, ui.bold).apply { setPadding(0, ui.dp(16), 0, ui.dp(6)) })
        c.addView(ui.text(t.title, 24f, Pal.INK, ui.bold))
        if (t.notes.isNotEmpty()) c.addView(ui.text(t.notes.take(400), 14f, Pal.MUTED).apply { setPadding(0, ui.dp(8), 0, 0) })
        val postponed = prefs.postponeCount(t.id)
        if (postponed > 0) c.addView(ui.text("Repoussée $postponed fois", 13f, Pal.AMBER, ui.medium).apply { setPadding(0, ui.dp(8), 0, 0) })
        val result = ui.text("", 14f, Pal.GREEN, ui.medium).apply { visibility = View.GONE; setPadding(0, ui.dp(12), 0, 0) }

        val actions = ui.vbox().apply { setPadding(0, ui.dp(20), 0, 0) }
        fun big(label: String, color: Int, style: Ui.Style, onClick: () -> Unit) =
            actions.addView(ui.pill(label, color, style, big = true) { if (!busy) onClick() }, ui.lp().apply { bottomMargin = ui.dp(8) })
        big("C'est fait ✓", Pal.GREEN, Ui.Style.FILLED) { taskAction(t, ActionReceiver.TASK_DONE); next() }
        big("Je la cale dans mon agenda", Pal.ACCENT, Ui.Style.FILLED) {
            busy = true
            plan(t) { ok, err ->
                busy = false
                result.visibility = View.VISIBLE
                if (ok != null) { result.text = ok; result.setTextColor(Pal.GREEN); main.postDelayed({ next() }, 1400) }
                else { result.text = err ?: "Impossible de caler la tâche"; result.setTextColor(Pal.RED) }
            }
        }
        big("Je l'abandonne", Pal.RED, Ui.Style.OUTLINE) { taskAction(t, ActionReceiver.TASK_ABANDON); next() }
        actions.addView(small("Pas aujourd'hui", Pal.MUTED, Ui.Style.TEXT) { next() }, ui.lp(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
        c.addView(actions)
        c.addView(result)
        ui.fadeIn(c, 12)
        footer.alpha = 0.5f
    }

    private fun next() {
        index++
        if (index >= items.size) footer.alpha = 1f
        render()
    }

    override fun onFooter() {
        if (index >= items.size || testing) finish()
        else toast("Choisis d'abord pour chaque tâche (ou « Pas aujourd'hui »)")
    }

    @Deprecated("Android 12 et moins")
    override fun onBackPressed() {
        if (index >= items.size) super.onBackPressed() else toast("Choisis une réponse pour chaque tâche")
    }
}
