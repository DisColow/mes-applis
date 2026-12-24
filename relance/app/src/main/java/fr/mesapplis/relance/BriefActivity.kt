package fr.mesapplis.relance

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

/** Ce que montre le point du matin. */
data class BriefData(
    val day: LocalDate,
    val events: List<CalendarRepo.DayEvent>,
    val unanswered: List<Question>,
    val tasks: List<GTask>,
    val tasksNote: String? = null,
) {
    val itemCount get() = events.size + unanswered.size + tasks.size
}

/**
 * Le point du matin, en plein écran. On ne peut le fermer qu'après l'avoir fait défiler jusqu'en bas
 * ET après un temps de lecture minimum (qui ne s'écoule que quand il est à l'écran).
 * « Retour » ne fait rien avant ; si on le quitte avec le bouton Accueil, il revient.
 */
class BriefActivity : Activity() {
    companion object {
        /** Pour les captures d'écran : données fixes et secondes restantes figées. */
        var testData: BriefData? = null
        var testRemaining: Int? = null
        var testNow: LocalTime? = null
        /** Pour les captures : tâches déjà cochées. */
        var testDone: Set<String>? = null

        /** Délai pendant lequel on peut décocher une tâche avant que ce soit envoyé à Google Tasks. */
        private const val UNDO_MS = 4000L

        private const val NIGHT = 0xFF241B4F.toInt()
        private const val DAWN = 0xFF8E3A7E.toInt()
        private const val SUNRISE = 0xFFF39A6B.toInt()
        private const val INK = 0xFF2A2340.toInt()
        private const val MUTED = 0xFF7A7290.toInt()
        private const val RED = 0xFFD64545.toInt()
        private const val BLUE = 0xFF4F5BD5.toInt()
        private const val GREEN = 0xFF2E8B57.toInt()
        private const val AMBER = 0xFFC77700.toInt()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private lateinit var prefs: Prefs
    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private lateinit var doneButton: Button
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private var total = 15
    private var remaining = 15
    private var reachedEnd = false
    private var finished = false
    private var leaves = 0
    private var backCallback: Any? = null
    private var tts: android.speech.tts.TextToSpeech? = null
    private var spoken = false
    /** Tâches cochées pendant ce point (gardées cochées si la liste se recharge). */
    private val doneIds = mutableSetOf<String>()
    /** Coches pas encore envoyées (on peut encore décocher). */
    private val pendingDone = mutableMapOf<String, Runnable>()
    /** Ce qui est affiché, pour réafficher après un changement de priorités. */
    private var shown: BriefData? = null

    private val tick = object : Runnable {
        override fun run() {
            if (remaining > 0) remaining--
            refreshFooter()
            if (remaining > 0) handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = NIGHT
        window.navigationBarColor = SUNRISE
        getSystemService(android.app.NotificationManager::class.java).cancel(Morning.ID_BRIEF)

        testDone?.let { doneIds += it }
        val data = testData ?: loadLocal()
        total = Logic.readingSeconds(data.itemCount)
        remaining = testRemaining ?: savedInstanceState?.getInt("remaining") ?: total
        reachedEnd = savedInstanceState?.getBoolean("end") ?: false
        setContentView(buildFrame())
        render(data)
        blockBack(true)
        if (testData == null) refreshTasks(data)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt("remaining", remaining)
        out.putBoolean("end", reachedEnd)
    }

    override fun onResume() {
        super.onResume()
        prefs.briefShownUntil = System.currentTimeMillis() + 15 * 60_000L
        // Le temps de lecture ne compte que quand le point est à l'écran.
        handler.removeCallbacks(tick)
        if (remaining > 0 && testRemaining == null) handler.postDelayed(tick, 1000)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        flushDone()
        if (!finished) prefs.briefShownUntil = 0
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tts?.shutdown()
        super.onDestroy()
    }

    /** Lit le point avec la voix du téléphone. */
    private fun speak(d: BriefData, priorities: List<GTask>, force: Boolean) {
        spoken = true
        val text = Brief.speech(d, priorities)
        val current = tts
        if (current != null) {
            if (force && current.isSpeaking) { current.stop(); return }
            current.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "point")
            return
        }
        tts = android.speech.tts.TextToSpeech(this) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                tts?.language = Locale.FRENCH
                tts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "point")
            }
        }
    }

    /**
     * Appelé seulement quand c'est TOI qui quittes le point (bouton Accueil, applis récentes).
     * Pas quand une autre appli (un rappel d'Impulsions, un appel…) s'ouvre par-dessus.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (finished || testData != null) return
        leaves++
        // Il revient, sauf pendant un appel ; au bout de 3 fois, il attend le prochain déverrouillage.
        if (leaves <= 3 && Morning.canOverlay(this)) handler.postDelayed({
            if (!finished && !Morning.inCall(this)) runCatching { startActivity(Morning.briefIntent(this)) }
        }, 700)
    }

    // ------------------------------------------------------------ Données

    private fun loadLocal(): BriefData {
        val day = LocalDate.now()
        val events = runCatching { CalendarRepo.todayEvents(this, prefs, day) }.getOrDefault(emptyList())
        val unanswered = runCatching { CalendarRepo.unanswered(this, prefs) }.getOrDefault(emptyList())
        val tasks = if (prefs.tasksConnected) Checks.inChosenLists(prefs, prefs.cachedTasks()) else emptyList()
        val note = if (!prefs.tasksConnected) "Connecte Google Tasks dans Relance pour voir tes tâches ici." else null
        return BriefData(day, events, unanswered, tasks, note)
    }

    /** Les tâches viennent d'internet : on affiche d'abord les dernières connues, puis la version à jour. */
    private fun refreshTasks(local: BriefData) {
        if (!prefs.tasksConnected) return
        io.execute {
            val fresh = runCatching { GoogleAuth.api(this).allOpenTasks() }
            handler.post {
                if (isFinishing) return@post
                fresh.onSuccess { all ->
                    prefs.saveTasks(all)
                    val updated = local.copy(tasks = Checks.inChosenLists(prefs, all), tasksNote = null)
                    if (updated.tasks.map { it.id } != local.tasks.map { it.id }) {
                        total = maxOf(total, Logic.readingSeconds(updated.itemCount))
                        reachedEnd = false
                        render(updated)
                    }
                }.onFailure {
                    if (local.tasks.isNotEmpty()) render(local.copy(tasksNote = "Pas de réseau : tâches d'après la dernière mise à jour."))
                }
            }
        }
    }

    // ------------------------------------------------------------ Mise en page

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildFrame(): View {
        val frame = FrameLayout(this)
        frame.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(NIGHT, DAWN, SUNRISE))

        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(24))
        }
        scroll.addView(content)
        scroll.setOnScrollChangeListener { _, _, _, _, _ -> checkEnd() }
        column.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Pied de page fixe : progression et bouton de sortie.
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(16))
            background = GradientDrawable().apply {
                setColor(0xF2FFFFFF.toInt())
                cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f)
            }
            elevation = dp(8).toFloat()
        }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(DAWN)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0x22000000)
        }
        doneButton = Button(this).apply {
            text = "J'ai tout lu ✓"
            isAllCaps = false
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            stateListAnimator = null
            setOnClickListener { finishBrief() }
        }
        footer.addView(status)
        footer.addView(progress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply {
            topMargin = dp(8); bottomMargin = dp(10)
        })
        footer.addView(doneButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(54)))
        column.addView(footer)
        frame.addView(column)
        frame.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        return frame
    }

    private fun render(d: BriefData) {
        shown = d
        content.removeAllViews()
        val now = testNow ?: LocalTime.now()
        val hello = when (now.hour) { in 5..11 -> "Bonjour" ; in 12..17 -> "Bon après-midi"; else -> "Bonsoir" }
        val date = d.day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
            .replaceFirstChar { it.uppercase() }
        // En-tête : le soleil levant derrière le bonjour (il défile avec le reste).
        val header = FrameLayout(this)
        header.addView(SunView(this), FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(120)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(hello, 34f, Color.WHITE, "sans-serif-light"))
        titles.addView(label(date, 18f, 0xE6FFFFFF.toInt(), "sans-serif-medium").apply { setPadding(0, dp(2), 0, dp(14)) })
        header.addView(titles)
        content.addView(header)

        val today = d.day
        val priorityIds = prefs.prioritiesFor(today)
        val priorities = d.tasks.filter { it.id in priorityIds }
        val others = d.tasks.filter { it.id !in priorityIds }
        val late = others.filter { it.due != null && it.due.isBefore(today) }.sortedBy { it.due }
        val todayTasks = others.filter { it.due == today }
        val soon = others.filter { it.due != null && it.due.isAfter(today) && !it.due.isAfter(today.plusDays(7)) }.sortedBy { it.due }
        val later = others.filter { it.due != null && it.due.isAfter(today.plusDays(7)) }.sortedBy { it.due }
        val undated = others.filter { it.due == null }

        // Résumé en pastilles.
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun chip(text: String) = chips.addView(label(text, 13f, Color.WHITE, "sans-serif-medium").apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply { setColor(0x33FFFFFF); cornerRadius = dp(20).toFloat() }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        chip("📅 ${d.events.size} rdv")
        if (late.isNotEmpty()) chip("⚠️ ${late.size} en retard")
        chip("📌 ${todayTasks.size} aujourd'hui")
        content.addView(android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        })

        // Lecture à voix haute (bouton toujours là ; automatique si l'option est activée).
        content.addView(label("🔊  Écouter mon point", 14f, Color.WHITE, "sans-serif-medium").apply {
            setPadding(dp(14), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply { setColor(0x33FFFFFF); cornerRadius = dp(20).toFloat() }
            setOnClickListener { speak(d, priorities, force = true) }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })
        if (prefs.morningSpeak && !spoken && testData == null) speak(d, priorities, force = false)
        if (d.tasks.isNotEmpty()) content.addView(label("☆ Touche l'étoile d'une tâche pour en faire une priorité du jour " +
            "(3 au plus). Déjà faite ? Touche son rond pour la cocher.", 13f,
            0xD9FFFFFF.toInt(), null).apply { setPadding(dp(4), dp(12), dp(4), 0) })

        val zone = ZoneId.systemDefault()
        fun hm(t: Long) = Instant.ofEpochMilli(t).atZone(zone).toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }

        if (priorities.isNotEmpty()) card("⭐", "Tes priorités", "${priorities.size} / 3 · on commence par elles", 0xFFE8A33D.toInt()) { box ->
            priorities.forEach { box.addView(row("★", it.title, it.due?.let { d -> "${Logic.relative(d, today)} · ${it.listTitle}" } ?: it.listTitle,
                0xFFE8A33D.toInt(), it)) }
        }
        card("📅", "Ton agenda", if (d.events.isEmpty()) "Aucun rendez-vous aujourd'hui" else null, BLUE) { box ->
            d.events.forEach { e ->
                val time = if (e.allDay) "Journée" else "${hm(e.begin)}\n${hm(e.end)}"
                box.addView(row(time, e.title, null, BLUE))
            }
        }
        if (d.unanswered.isNotEmpty()) card("❓", "Bilans en attente", "As-tu fait ce que tu avais à faire ?", AMBER) { box ->
            d.unanswered.forEach { q ->
                val day = Instant.ofEpochMilli(q.end).atZone(zone).toLocalDate()
                box.addView(row(if (day == today) hm(q.end) else Logic.day(day), q.title, null, AMBER))
            }
        }
        if (late.isNotEmpty()) card("⚠️", "En retard", null, RED) { box ->
            late.forEach { box.addView(row(Logic.relative(it.due!!, today).replace("il y a ", "-"), it.title, it.listTitle, RED, it)) }
        }
        card("📌", "Aujourd'hui", if (todayTasks.isEmpty()) "Rien de prévu : profites-en pour avancer le reste" else null, DAWN) { box ->
            todayTasks.forEach { box.addView(row("Auj.", it.title, it.listTitle, DAWN, it)) }
        }
        if (soon.isNotEmpty()) card("🗓️", "Cette semaine", null, GREEN) { box ->
            soon.forEach { box.addView(row(Logic.day(it.due!!).substringBefore(" ", ""), it.title,
                "${Logic.day(it.due)} · ${it.listTitle}", GREEN, it)) }
        }
        if (later.isNotEmpty()) card("🔭", "Plus tard", null, MUTED) { box ->
            later.forEach { box.addView(row(it.due!!.format(DateTimeFormatter.ofPattern("d/MM")), it.title, it.listTitle, MUTED, it)) }
        }
        if (undated.isNotEmpty()) card("💭", "Sans date", "Pour que ça te revienne", MUTED) { box ->
            undated.forEach { box.addView(row("•", it.title, it.listTitle, MUTED, it)) }
        }
        d.tasksNote?.let { content.addView(label(it, 13f, 0xCCFFFFFF.toInt(), null).apply { setPadding(dp(4), dp(10), dp(4), 0) }) }
        content.addView(label("Bonne journée 🌿", 16f, Color.WHITE, "sans-serif-medium").apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(8))
        })
        scroll.post { checkEnd() }
        refreshFooter()
    }

    private fun card(icon: String, title: String, subtitle: String?, color: Int, fill: (LinearLayout) -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(10))
            background = GradientDrawable().apply { setColor(0xF5FFFFFF.toInt()); cornerRadius = dp(22).toFloat() }
            elevation = dp(3).toFloat()
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(label(icon, 20f, INK, null).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(color and 0x00FFFFFF or 0x22000000); cornerRadius = dp(12).toFloat() }
        }, LinearLayout.LayoutParams(dp(38), dp(38)))
        head.addView(label(title, 18f, INK, "sans-serif-medium").apply { setPadding(dp(12), 0, 0, 0) })
        box.addView(head)
        subtitle?.let { box.addView(label(it, 13f, MUTED, null).apply { setPadding(0, dp(8), 0, dp(4)) }) }
        fill(box)
        content.addView(box, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
    }

    private fun row(left: String, title: String, sub: String?, color: Int, task: GTask? = null): View {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(9), 0, dp(9))
            gravity = Gravity.CENTER_VERTICAL
        }
        r.addView(label(left, 12f, color, "sans-serif-medium").apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        val titleView = label(title, 16f, INK, null)
        col.addView(titleView)
        val subView = sub?.let { label(it, 12f, MUTED, null) }
        subView?.let { col.addView(it) }
        r.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (task == null) return r

        // Étoile : priorité du jour (elle monte dans « Tes priorités », 3 au plus).
        val on = task.id in prefs.prioritiesFor(shown?.day ?: LocalDate.now())
        r.addView(label(if (on) "★" else "☆", 24f, if (on) 0xFFE8A33D.toInt() else 0xFFB4ADC4.toInt(), null).apply {
            gravity = Gravity.CENTER
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33E8A33D), null,
                GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(20).toFloat() })
            contentDescription = if (on) "Retirer des priorités du jour" else "Priorité du jour"
            setOnClickListener { togglePriority(task) }
        }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginStart = dp(6) })

        // Une tâche déjà faite se coche ici (on peut décocher pendant quelques secondes).
        val check = CheckCircle(this, GREEN)
        r.addView(check, LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginStart = dp(6) })
        fun look(done: Boolean) {
            titleView.paintFlags = if (done) titleView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                else titleView.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            titleView.setTextColor(if (done) MUTED else INK)
            subView?.text = if (done) "Faite ✓" else sub
            subView?.setTextColor(if (done) GREEN else MUTED)
        }
        if (task.id in doneIds) { check.setChecked(); look(true) }
        val toggle = View.OnClickListener {
            if (!check.checked) {
                check.check {}
                look(true)
                markDone(task)
            } else if (task.id in pendingDone) {
                check.uncheck()
                look(false)
                undoDone(task)
            }
        }
        r.setOnClickListener(toggle)
        check.setOnClickListener(toggle)
        r.background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x14000000), null,
            GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(12).toFloat() })
        return r
    }

    // ------------------------------------------------------------ Priorités du jour

    private fun togglePriority(t: GTask) {
        val d = shown ?: return
        val cur = prefs.prioritiesFor(d.day)
        if (t.id !in cur && cur.count { id -> d.tasks.any { it.id == id } } >= 3) {
            android.widget.Toast.makeText(this, "3 priorités au plus : retire d'abord une étoile",
                android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        prefs.togglePriority(d.day, t.id)
        // La tâche change de carte : on réaffiche en gardant la position.
        val y = scroll.scrollY
        render(d)
        scroll.post { scroll.scrollTo(0, y) }
    }

    // ------------------------------------------------------------ Tâches cochées

    private fun markDone(t: GTask) {
        doneIds += t.id
        if (testData != null) return
        val send = Runnable { pendingDone.remove(t.id); sendDone(t) }
        pendingDone[t.id] = send
        // Le délai pour décocher démarre une fois la pop-up « Et ensuite ? » fermée.
        FollowUp.ask(this, t.title, t.listId, onClose = {
            if (pendingDone[t.id] === send) handler.postDelayed(send, UNDO_MS)
        })
    }

    private fun undoDone(t: GTask) {
        doneIds -= t.id
        pendingDone.remove(t.id)?.let { handler.removeCallbacks(it) }
    }

    /** Envoie à Google Tasks (via le travail en arrière-plan, réessayé sans réseau). */
    private fun sendDone(t: GTask) {
        val app = applicationContext
        io.execute {
            ActionReceiver().handle(app, ActionReceiver.taskIntent(ActionReceiver.TASK_DONE, t))
            Notifier.cancel(app, Notifier.taskNotifId(t.id))
            Notifier.tidyGroups(app, removedId = Notifier.taskNotifId(t.id))
        }
    }

    /** En quittant l'écran, les coches en attente partent tout de suite. */
    private fun flushDone() {
        pendingDone.values.toList().forEach { handler.removeCallbacks(it); it.run() }
    }

    private fun label(s: String, size: Float, color: Int, font: String?) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (font != null) typeface = Typeface.create(font, Typeface.NORMAL)
    }

    // ------------------------------------------------------------ Sortie

    private fun checkEnd() {
        if (!reachedEnd && !scroll.canScrollVertically(1)) {
            reachedEnd = true
            refreshFooter()
        }
    }

    private fun canLeave() = reachedEnd && remaining <= 0

    private fun refreshFooter() {
        val ok = canLeave()
        progress.progress = (1000 * (total - remaining).coerceAtLeast(0) / total.coerceAtLeast(1))
        status.text = when {
            ok -> "Tu peux y aller. Bonne journée !"
            !reachedEnd && remaining > 0 -> "Lis jusqu'en bas · encore $remaining s"
            !reachedEnd -> "Fais défiler jusqu'en bas ↓"
            else -> "Prends le temps de lire · encore $remaining s"
        }
        doneButton.isEnabled = ok
        doneButton.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            if (ok) intArrayOf(DAWN, SUNRISE) else intArrayOf(0xFFBDB6CC.toInt(), 0xFFCFC9DA.toInt()))
            .apply { cornerRadius = dp(27).toFloat() }
        if (ok) blockBack(false)
    }

    private fun finishBrief() {
        if (!canLeave()) return
        finished = true
        Morning.done(this)
        finishAndRemoveTask()
    }

    /** Avant la fin, « retour » ne ferme pas le point. */
    private fun blockBack(on: Boolean) {
        if (Build.VERSION.SDK_INT < 33) return
        val d = onBackInvokedDispatcher
        if (on && backCallback == null) {
            val cb = android.window.OnBackInvokedCallback { }
            d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, cb)
            backCallback = cb
        } else if (!on && backCallback != null) {
            d.unregisterOnBackInvokedCallback(backCallback as android.window.OnBackInvokedCallback)
            backCallback = null
        }
    }

    @Deprecated("Android 12 et moins")
    override fun onBackPressed() {
        if (!canLeave()) return
        finishBrief()
    }
}

/** Le texte lu à voix haute. */
object Brief {
    fun speech(d: BriefData, priorities: List<GTask>): String {
        val zone = ZoneId.systemDefault()
        fun hm(t: Long) = Instant.ofEpochMilli(t).atZone(zone).toLocalTime().let { Logic.formatTime(it).replace("h", " heures ") }
        val today = d.day
        val date = today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
        val parts = mutableListOf("Bonjour. Nous sommes $date.")
        if (priorities.isNotEmpty()) parts += "Tes priorités : " + priorities.joinToString(", ") { it.title } + "."
        val timed = d.events.filter { !it.allDay }
        d.events.filter { it.allDay }.forEach { parts += "Toute la journée : ${it.title}." }
        parts += when (timed.size) {
            0 -> "Aucun rendez-vous aujourd'hui."
            else -> "${timed.size} rendez-vous. " + timed.joinToString(". ") { "À ${hm(it.begin)}, ${it.title}" } + "."
        }
        if (d.unanswered.isNotEmpty()) parts += "${d.unanswered.size} bilan${if (d.unanswered.size > 1) "s" else ""} en attente : " +
            d.unanswered.joinToString(", ") { it.title } + "."
        val others = d.tasks.filter { t -> priorities.none { it.id == t.id } }
        val late = others.filter { it.due != null && it.due.isBefore(today) }
        val now = others.filter { it.due == today }
        if (late.isNotEmpty()) parts += "En retard : " + late.joinToString(", ") { it.title } + "."
        if (now.isNotEmpty()) parts += "Pour aujourd'hui : " + now.joinToString(", ") { it.title } + "."
        if (late.isEmpty() && now.isEmpty() && priorities.isEmpty()) parts += "Aucune tâche urgente."
        parts += "Bonne journée !"
        return parts.joinToString(" ")
    }
}
