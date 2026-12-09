package com.discolow.pilote.overlay

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.discolow.pilote.R
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.Agent
import com.discolow.pilote.agent.UiElement
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Tout ce que Pilote affiche par-dessus les autres applis : le liseré lumineux, la bulle flottante et le panneau
 * (dictée, saisie, journal, boutons de validation). Fenêtres « overlay d'accessibilité » : pas de permission en plus.
 */
@SuppressLint("ClickableViewAccessibility", "SetTextI18n")
class Overlay(private val context: Context, private val callbacks: Callbacks) : Agent.AgentUi {

    interface Callbacks {
        fun onSubmit(goal: String)
        fun onMic()
        fun onStop()
        fun onModeChanged(stepByStep: Boolean)
        fun onBubbleMoved(x: Int, y: Int)
        fun onClosed()
        /** Ouvrir le journal de la dernière tâche (mode debug). */
        fun onOpenJournal() {}
    }

    enum class State { IDLE, LISTENING, RUNNING, CONFIRM, ASK }

    private val wm = context.getSystemService(WindowManager::class.java)
    private val d = context.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()

    private val glow = GlowView(context)
    private val glowParams = params(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, touchable = false).apply {
        flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    // ---------- Bulle ----------
    private val bubble = FrameLayout(context).apply {
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(GlowView.BLUE, GlowView.VIOLET, GlowView.PINK)).apply { shape = GradientDrawable.OVAL }
        elevation = dp(6).toFloat()
        addView(ImageView(context).apply { setImageResource(R.drawable.ic_pilote) }, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        contentDescription = "Ouvrir Pilote"
    }
    private val bubbleParams = params(dp(56), dp(56)).apply { gravity = Gravity.TOP or Gravity.START }

    // ---------- Panneau ----------
    private val statusIcon = ImageView(context).apply { setImageResource(R.drawable.ic_pilote) }
    private val statusText = TextView(context).apply {
        setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD
        maxLines = 3; ellipsize = TextUtils.TruncateAt.END; text = "Que dois-je faire ?"
    }
    private val modeChip = chip("Pas à pas")
    private val closeBtn = iconText("✕")
    private val logText = TextView(context).apply { setTextColor(0xCCFFFFFF.toInt()); textSize = 13f; setLineSpacing(0f, 1.15f) }
    private val logScroll = ScrollView(context).apply { addView(logText); isVerticalScrollBarEnabled = false }
    private val suggestions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val suggestionsScroll = HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(suggestions) }

    private val journalChip = chip("📄 Journal complet")
    private val usageText = TextView(context).apply { setTextColor(0x99FFFFFF.toInt()); textSize = 12f; visibility = View.GONE }

    private val btnDo = pill("Faire", GlowView.VIOLET, Color.WHITE)
    private val btnSkip = pill("Passer", 0x33FFFFFF, Color.WHITE)
    private val btnAuto = pill("Tout seul", 0x33FFFFFF, Color.WHITE)
    private val confirmRow = row(btnDo, btnSkip, btnAuto)

    private val input = EditText(context).apply {
        hint = "Que dois-je faire ?"; setHintTextColor(0x88FFFFFF.toInt()); setTextColor(Color.WHITE); textSize = 16f
        background = rounded(0x22FFFFFF, dp(24)); setPadding(dp(16), dp(10), dp(16), dp(10))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        imeOptions = EditorInfo.IME_ACTION_SEND; maxLines = 4; setHorizontallyScrolling(false)
    }
    private val micBtn = FrameLayout(context).apply {
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(GlowView.BLUE, GlowView.VIOLET, GlowView.PINK)).apply { shape = GradientDrawable.OVAL }
        addView(TextView(context).apply { text = "🎙"; textSize = 20f; gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-1, -1))
        contentDescription = "Parler"
    }
    private val sendBtn = iconText("➤").apply { textSize = 20f }
    private val inputRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        addView(sendBtn, LinearLayout.LayoutParams(dp(44), dp(48)))
        addView(micBtn, LinearLayout.LayoutParams(dp(52), dp(52)).apply { leftMargin = dp(4) })
    }
    private val stopBtn = pill("■  Stop", 0xFFE03131.toInt(), Color.WHITE)

    private val panel = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(0xF01B1B2A.toInt(), dp(28)).apply { setStroke(dp(1), 0x44FFFFFF) }
        elevation = dp(12).toFloat()
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(statusIcon, LinearLayout.LayoutParams(dp(22), dp(22)).apply { rightMargin = dp(10) })
            addView(statusText, LinearLayout.LayoutParams(0, -2, 1f))
            addView(modeChip, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) })
            addView(closeBtn, LinearLayout.LayoutParams(dp(36), dp(36)))
        })
        addView(logScroll, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        addView(usageText, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        addView(journalChip, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(8) })
        addView(suggestionsScroll, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        addView(confirmRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        addView(inputRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        addView(stopBtn, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(10) })
    }
    private val panelParams = params(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT).apply {
        gravity = Gravity.BOTTOM; y = dp(16)
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }
    private val panelFrame = FrameLayout(context).apply {
        setPadding(dp(12), 0, dp(12), 0)
        addView(panel, FrameLayout.LayoutParams(-1, -2))
    }

    var state = State.IDLE
        private set
    /** Mode debug : détails techniques dans le panneau, journal plus long, bouton vers le journal complet. */
    var debug = false
        set(v) { field = v; render() }
    private var hasJournal = false
    private var stepByStep = true
    private var panelShown = false
    private var bubbleShown = false
    private var glowShown = false
    private var confirmWait: CompletableDeferred<Agent.Choice>? = null
    private var askWait: CompletableDeferred<String?>? = null
    private val logLines = ArrayDeque<String>()
    private var spin: ObjectAnimator? = null
    var suggestionsProvider: () -> List<String> = { emptyList() }

    init {
        bubble.setOnTouchListener(BubbleDrag())
        closeBtn.setOnClickListener { if (state == State.IDLE) hidePanel() else callbacks.onStop() }
        modeChip.setOnClickListener { setMode(!stepByStep); callbacks.onModeChanged(stepByStep) }
        sendBtn.setOnClickListener { submit() }
        micBtn.setOnClickListener { callbacks.onMic() }
        stopBtn.setOnClickListener { callbacks.onStop() }
        journalChip.setOnClickListener { callbacks.onOpenJournal() }
        btnDo.setOnClickListener { confirmWait?.complete(Agent.Choice.DO) }
        btnSkip.setOnClickListener { confirmWait?.complete(Agent.Choice.SKIP) }
        btnAuto.setOnClickListener { setMode(false); callbacks.onModeChanged(false); confirmWait?.complete(Agent.Choice.AUTO) }
        input.setOnEditorActionListener { _, id, ev ->
            if (id == EditorInfo.IME_ACTION_SEND || (ev?.keyCode == KeyEvent.KEYCODE_ENTER && ev.action == KeyEvent.ACTION_DOWN)) { submit(); true } else false
        }
        // Le panneau ne prend le clavier que quand on touche le champ de saisie.
        input.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_DOWN) setFocusable(true); false }
        render()
    }

    // ---------- Affichage ----------

    fun showBubble(x: Int, y: Int) {
        if (bubbleShown) return
        val m = context.resources.displayMetrics
        bubbleParams.x = if (x >= 0) x else m.widthPixels - dp(64)
        bubbleParams.y = if (y >= 0) y else m.heightPixels / 3
        runCatching { wm.addView(bubble, bubbleParams); bubbleShown = true }
    }

    fun hideBubble() { if (bubbleShown) { runCatching { wm.removeView(bubble) }; bubbleShown = false } }

    fun showPanel(listenNow: Boolean = false) {
        if (!panelShown) {
            runCatching { wm.addView(panelFrame, panelParams); panelShown = true }
            panel.alpha = 0f; panel.translationY = dp(40).toFloat()
            panel.animate().alpha(1f).translationY(0f).setDuration(220).start()
        }
        bubble.visibility = View.GONE
        render()
        if (listenNow) callbacks.onMic()
    }

    fun hidePanel() {
        setFocusable(false)
        if (panelShown) { runCatching { wm.removeView(panelFrame) }; panelShown = false }
        bubble.visibility = View.VISIBLE
        callbacks.onClosed()
    }

    val isPanelShown get() = panelShown

    fun togglePanel() { if (panelShown && state == State.IDLE) hidePanel() else showPanel() }

    private fun showGlow(active: Boolean) {
        val listening = state == State.LISTENING || state == State.ASK && listeningNow
        if (!glowShown) { runCatching { wm.addView(glow, glowParams); glowShown = true } }
        glow.setActive(active, listening)
    }

    /** Téléphone verrouillé : plus rien de Pilote à l'écran (panneau, bulle, liseré). */
    fun hideAll() {
        stopWaiting()
        hidePanel()
        hideBubble()
        if (glowShown) { runCatching { wm.removeView(glow) }; glowShown = false }
    }

    fun destroy() {
        confirmWait?.complete(Agent.Choice.STOP); askWait?.complete(null)
        for (v in listOf(glow, bubble, panelFrame)) runCatching { wm.removeView(v) }
        glowShown = false; bubbleShown = false; panelShown = false
    }

    /** Rend Pilote invisible et « traversable » le temps d'un geste ou d'une capture d'écran. */
    fun setPassThrough(on: Boolean, hideGlow: Boolean = false) {
        for ((v, p) in listOf(panelFrame to panelParams, bubble to bubbleParams)) {
            if (!v.isAttachedToWindow) continue
            p.flags = if (on) p.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            v.alpha = if (on) 0f else 1f
            runCatching { wm.updateViewLayout(v, p) }
        }
        glow.alpha = if (on && hideGlow) 0f else 1f
    }

    fun setMode(stepByStep: Boolean) { this.stepByStep = stepByStep; render() }

    fun setInputText(text: String) { input.setText(text); input.setSelection(text.length) }

    private var listeningNow = false
    fun setListening(on: Boolean, partial: String? = null) {
        listeningNow = on
        if (on) {
            if (state == State.IDLE) state = State.LISTENING
            statusText.text = if (state == State.ASK) "Je t'écoute…" else "Je t'écoute…"
        } else if (state == State.LISTENING) state = State.IDLE
        partial?.let { setInputText(it) }
        render()
    }

    // ---------- AgentUi ----------

    /** Compteur de tokens de la tâche en cours (vide = caché). */
    fun setUsage(text: String) { usageText.text = text; usageText.visibility = if (text.isBlank()) View.GONE else View.VISIBLE }

    fun taskStarted(goal: String, journal: Boolean = false) {
        hasJournal = journal; setUsage("")
        state = State.RUNNING
        logLines.clear(); log("🎯 $goal")
        setFocusable(false); input.setText("")
        showPanel()
        render()
    }

    override fun status(text: String, thinking: Boolean) {
        statusText.text = text
        if (thinking) startSpin() else stopSpin()
    }

    override fun log(line: String) {
        logLines.addLast(line); while (logLines.size > (if (debug) 300 else 40)) logLines.removeFirst()
        logText.text = logLines.joinToString("\n")
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
        render()
    }

    override fun highlight(element: UiElement?) {
        glow.setTarget(element?.let { Rect(it.left, it.top, it.right, it.bottom) })
        // Si l'élément visé est caché par le panneau, le panneau passe en haut de l'écran.
        if (element != null && panelShown) {
            val loc = IntArray(2); panelFrame.getLocationOnScreen(loc)
            val top = loc[1]; val bottom = top + panelFrame.height
            val covers = element.bottom > top && element.top < bottom
            if (covers) {
                panelParams.gravity = if (panelParams.gravity == Gravity.BOTTOM) Gravity.TOP else Gravity.BOTTOM
                panelParams.y = if (panelParams.gravity == Gravity.TOP) dp(40) else dp(16)
                runCatching { wm.updateViewLayout(panelFrame, panelParams) }
            }
        }
    }

    fun tapAnimation(x: Int, y: Int) = glow.tap(x, y)

    override suspend fun confirm(action: Action, description: String, reason: String?): Agent.Choice {
        if (reason != null) log("ℹ $reason")
        return waitChoice(description)
    }

    override fun thought(seen: String, intention: String) {
        if (seen.isNotBlank()) log("👀 $seen")
        if (intention.isNotBlank()) { log("💭 $intention"); statusText.text = intention }
    }

    override suspend fun announce(description: String, intention: String, millis: Long): Agent.Choice {
        val secs = ((millis + 999) / 1000).coerceAtLeast(1)
        return waitChoice("Dans $secs s : $description", doLabel = "Faire maintenant", timeoutMs = millis)
    }

    override suspend fun showPlan(plan: String, needApproval: Boolean): Agent.Choice {
        log("📋 Mon plan :\n$plan")
        if (!needApproval) return Agent.Choice.DO
        return waitChoice("Voilà ce que je compte faire. On y va ?", doLabel = "C'est parti", skipLabel = "Sans plan")
    }

    /** Affiche les boutons Faire / Passer / Tout seul et attend un choix (ou [timeoutMs] → Faire). */
    private suspend fun waitChoice(text: String, doLabel: String = "Faire", skipLabel: String = "Passer", timeoutMs: Long = 0): Agent.Choice {
        val wait = CompletableDeferred<Agent.Choice>()
        confirmWait = wait
        state = State.CONFIRM
        statusText.text = text
        btnDo.text = doLabel; btnSkip.text = skipLabel
        render()
        return try {
            if (timeoutMs > 0) withTimeoutOrNull(timeoutMs) { wait.await() } ?: Agent.Choice.DO else wait.await()
        } finally {
            confirmWait = null
            btnDo.text = "Faire"; btnSkip.text = "Passer"
            if (state == State.CONFIRM) state = State.RUNNING
            render()
        }
    }

    override suspend fun ask(question: String): String? {
        val wait = CompletableDeferred<String?>()
        askWait = wait
        state = State.ASK
        statusText.text = question
        log("❓ $question")
        render()
        return try { wait.await() } finally {
            askWait = null
            if (state == State.ASK) state = State.RUNNING
            setFocusable(false)
            render()
        }
    }

    override fun finished(message: String, success: Boolean) {
        state = State.IDLE
        stopSpin()
        statusText.text = message
        log((if (success) "✓ " else "✗ ") + message)
        glow.setTarget(null)
        if (panelParams.gravity != Gravity.BOTTOM) {
            panelParams.gravity = Gravity.BOTTOM; panelParams.y = dp(16)
            runCatching { wm.updateViewLayout(panelFrame, panelParams) }
        }
        render()
    }

    /** Une réponse dictée pendant une question de l'IA. */
    fun answer(text: String): Boolean {
        val w = askWait ?: return false
        w.complete(text); return true
    }

    fun stopWaiting() {
        confirmWait?.complete(Agent.Choice.STOP)
        askWait?.complete(null)
    }

    // ---------- Interne ----------

    private fun submit() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        if (state == State.ASK) { answer(text); input.setText(""); return }
        if (state != State.IDLE && state != State.LISTENING) return
        callbacks.onSubmit(text)
    }

    private fun render() {
        val idle = state == State.IDLE || state == State.LISTENING
        modeChip.text = if (stepByStep) "Pas à pas" else "Autonome"
        (modeChip.background as GradientDrawable).setColor(if (stepByStep) 0x33FFFFFF else GlowView.VIOLET)
        confirmRow.visibility = if (state == State.CONFIRM) View.VISIBLE else View.GONE
        btnAuto.visibility = if (stepByStep) View.VISIBLE else View.GONE
        inputRow.visibility = if (idle || state == State.ASK) View.VISIBLE else View.GONE
        input.hint = if (state == State.ASK) "Ta réponse…" else "Que dois-je faire ?"
        stopBtn.visibility = if (!idle) View.VISIBLE else View.GONE
        logScroll.visibility = if (logLines.isEmpty()) View.GONE else View.VISIBLE
        val maxLines = if (debug) 12 else 5
        logScroll.layoutParams = logScroll.layoutParams.apply { height = if (logLines.size > maxLines) dp(if (debug) 260 else 118) else ViewGroup.LayoutParams.WRAP_CONTENT }
        journalChip.visibility = if (debug && hasJournal && state == State.IDLE) View.VISIBLE else View.GONE
        val sugg = if (state == State.IDLE && logLines.isEmpty()) suggestionsProvider() else emptyList()
        suggestions.removeAllViews()
        for (s in sugg) suggestions.addView(chip(s.take(36)).apply { setOnClickListener { setInputText(s) } },
            LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
        suggestionsScroll.visibility = if (sugg.isEmpty()) View.GONE else View.VISIBLE
        micBtn.alpha = if (listeningNow) 0.6f else 1f
        closeBtn.text = if (idle) "✕" else "■"
        if (idle && !listeningNow) {
            if (state == State.IDLE && logLines.isEmpty()) statusText.text = "Que dois-je faire ?"
            stopSpin()
        }
        if (panelShown || listeningNow) showGlow(!idle || listeningNow) else if (glowShown) glow.setActive(false)
    }

    private fun startSpin() {
        if (spin?.isRunning == true) return
        spin = ObjectAnimator.ofFloat(statusIcon, View.ROTATION, 0f, 360f).apply { duration = 1400; repeatCount = ObjectAnimator.INFINITE; start() }
    }

    private fun stopSpin() { spin?.cancel(); spin = null; statusIcon.rotation = 0f }

    private fun setFocusable(focusable: Boolean) {
        if (!panelShown) return
        val f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val wanted = if (focusable) panelParams.flags and f.inv() else panelParams.flags or f
        if (wanted != panelParams.flags) { panelParams.flags = wanted; runCatching { wm.updateViewLayout(panelFrame, panelParams) } }
        val imm = context.getSystemService(InputMethodManager::class.java)
        if (focusable) input.post { input.requestFocus(); imm.showSoftInput(input, 0) }
        else imm.hideSoftInputFromWindow(input.windowToken, 0)
    }

    private fun params(w: Int, h: Int, touchable: Boolean = true) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            (if (touchable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
        PixelFormat.TRANSLUCENT,
    )

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }

    private fun chip(text: String) = TextView(context).apply {
        this.text = text; setTextColor(Color.WHITE); textSize = 13f
        background = rounded(0x33FFFFFF, dp(14)); setPadding(dp(12), dp(6), dp(12), dp(6))
    }

    private fun pill(text: String, bg: Int, fg: Int) = TextView(context).apply {
        this.text = text; setTextColor(fg); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        background = rounded(bg, dp(23)); setPadding(dp(16), dp(11), dp(16), dp(11))
    }

    private fun iconText(t: String) = TextView(context).apply { text = t; setTextColor(Color.WHITE); textSize = 18f; gravity = Gravity.CENTER }

    private fun row(vararg views: View) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        views.forEachIndexed { i, v -> addView(v, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(8) }) }
    }

    /** Bulle : glisser pour la déplacer, toucher pour ouvrir le panneau. */
    private inner class BubbleDrag : View.OnTouchListener {
        private var sx = 0f; private var sy = 0f; private var px = 0; private var py = 0; private var moved = false
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; px = bubbleParams.x; py = bubbleParams.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (abs(dx) + abs(dy) > dp(8)) moved = true
                    if (moved) { bubbleParams.x = px + dx.toInt(); bubbleParams.y = py + dy.toInt(); runCatching { wm.updateViewLayout(bubble, bubbleParams) } }
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showPanel()
                    else {
                        // Se colle au bord le plus proche.
                        val w = context.resources.displayMetrics.widthPixels
                        bubbleParams.x = if (bubbleParams.x + dp(28) < w / 2) dp(8) else w - dp(64)
                        runCatching { wm.updateViewLayout(bubble, bubbleParams) }
                        callbacks.onBubbleMoved(bubbleParams.x, bubbleParams.y)
                    }
                }
            }
            return true
        }
    }
}
