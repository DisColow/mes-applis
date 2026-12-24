package fr.mesapplis.croix

import android.app.Activity
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

/**
 * Le rappel en plein écran : il prend tout l'écran, joue un petit carillon,
 * et ne se ferme qu'au bout de quelques secondes, en gardant le doigt appuyé sur le bouton « Maintiens pour fermer ».
 */
object Interrupt {
    /** Façons d'afficher les rappels (réglage « Comment ? »). */
    const val MODE_NOTIF = 0
    const val MODE_ALWAYS = 1
    const val MODE_HALF = 2
    const val MODE_RISKY = 3
    val MODE_LABELS = arrayOf("Notification", "Plein écran", "Un sur deux", "Pendant une situation")
    val LOCK_CHOICES = intArrayOf(5, 10, 20, 30)

    /** Pourquoi un rappel n'a pas pris tout l'écran (null = plein écran). */
    enum class Why { MODE, CALL, DO_NOT_DISTURB }

    /** Ce rappel-ci doit-il prendre tout l'écran ? (logique pure, testée) */
    fun wantsFullScreen(mode: Int, risky: Boolean, rnd: Random = Random.Default): Boolean = when (mode) {
        MODE_ALWAYS -> true
        MODE_HALF -> rnd.nextBoolean()
        MODE_RISKY -> risky
        else -> false
    }

    /** Jamais pendant un appel, et « Ne pas déranger » est respecté. */
    fun blocker(ctx: Context): Why? {
        val am = ctx.getSystemService(AudioManager::class.java)
        if (am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION) return Why.CALL
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) return Why.DO_NOT_DISTURB
        return null
    }

    /** « Afficher par-dessus les autres applis » : nécessaire pour prendre l'écran pendant qu'on s'en sert. */
    fun canOverlay(ctx: Context) = Settings.canDrawOverlays(ctx)

    /** Android 14+ : autorisation des notifications plein écran (accordée d'office hors Play Store, en général). */
    fun canFullScreenIntent(ctx: Context) =
        Build.VERSION.SDK_INT < 34 || ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun intent(ctx: Context, msg: Msg, notifId: Int) = Intent(ctx, InterruptActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        .putExtra("title", msg.title).putExtra("body", msg.body)
        .putExtra("croix", msg.croixId ?: -1L).putExtra("notif", notifId)
        .putExtra("situation", msg.situation)

    /**
     * Affiche le rappel en plein écran. Deux chemins :
     *  - avec l'autorisation « par-dessus les autres applis » : l'écran s'ouvre directement,
     *    même pendant qu'on utilise le téléphone ;
     *  - sinon, notification « plein écran » : Android ouvre l'écran si le téléphone est verrouillé ou en veille,
     *    mais se contente d'une notification en haut de l'écran s'il est en cours d'utilisation.
     */
    fun show(ctx: Context, msg: Msg, notifId: Int, fallback: Notification) {
        val store = Store(ctx)
        if (store.sound) Chime.play(ctx)
        if (ctx.getSystemService(KeyguardManager::class.java).isKeyguardLocked) return showLocked(ctx, msg, notifId, fallback)
        if (canOverlay(ctx) && runCatching { ctx.startActivity(intent(ctx, msg, notifId)) }.isSuccess) return
        val full = PendingIntent.getActivity(ctx, notifId * 10 + 7, intent(ctx, msg, notifId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(ctx, Reminders.CH_INTERRUPT)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(Ui.INK)
            .setContentTitle(Ui.fr(msg.title))
            .setContentText(Ui.fr(msg.body))
            .setStyle(Notification.BigTextStyle().bigText(Ui.fr(msg.body)))
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .setAutoCancel(true)
            .setVisibility(if (store.discreet) Notification.VISIBILITY_PRIVATE else Notification.VISIBILITY_PUBLIC)
            .apply { fallback.actions?.forEach { addAction(it) } }
            .build()
        Reminders.postRaw(ctx, notifId, n)
    }

    /** Au-delà, un rappel pas vu ne réapparaît plus au déverrouillage : il serait hors de propos. */
    const val UNLOCK_WINDOW_MS = 30 * 60_000L

    /** Faut-il afficher, au déverrouillage, le rappel arrivé téléphone verrouillé ? */
    fun revealAfterUnlock(postedAt: Long, now: Long, notifStillThere: Boolean) =
        notifStillThere && now - postedAt in 0..UNLOCK_WINDOW_MS

    /**
     * Téléphone verrouillé : une notification ordinaire sur l'écran de verrouillage (on peut y répondre
     * directement), et l'écran plein se glisse derrière le verrou. Il apparaît au déverrouillage, sauf si
     * on a déjà répondu ou balayé la notification, ou si plus de 30 minutes ont passé.
     */
    private fun showLocked(ctx: Context, msg: Msg, notifId: Int, fallback: Notification) {
        val full = PendingIntent.getActivity(ctx, notifId * 10 + 7, intent(ctx, msg, notifId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(ctx, Reminders.CH_INTERRUPT)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(Ui.INK)
            .setContentTitle(Ui.fr(msg.title))
            .setContentText(Ui.fr(msg.body))
            .setStyle(Notification.BigTextStyle().bigText(Ui.fr(msg.body)))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(full)
            .setAutoCancel(true)
            .setVisibility(if (Store(ctx).discreet) Notification.VISIBILITY_PRIVATE else Notification.VISIBILITY_PUBLIC)
            .apply { fallback.actions?.forEach { addAction(it) } }
            .build()
        Reminders.postRaw(ctx, notifId, n)
        if (canOverlay(ctx)) runCatching {
            ctx.startActivity(intent(ctx, msg, notifId).putExtra("afterUnlock", Reminders.now()))
        }
    }
}

/** Le carillon (deux notes douces) et la vibration. Respecte le mode silencieux / vibreur du téléphone. */
object Chime {
    fun play(ctx: Context) {
        val am = ctx.getSystemService(AudioManager::class.java)
        if (am.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        vibrate(ctx)
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        runCatching {
            val afd = ctx.resources.openRawResourceFd(R.raw.croix_ding)
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { it.release() }
                prepare()
                start()
            }
        }
    }

    private fun vibrate(ctx: Context) = runCatching {
        ctx.getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 120, 60), -1))
    }
}

/**
 * L'écran du rappel. Pendant le décompte, impossible de le fermer avec « retour ».
 * Ensuite : « J'ai tenu bon », « J'ai dérapé », ou maintenir le bouton pause pour fermer sans répondre.
 */
// Couleurs des étiquettes du rappel plein écran (fond sombre).
private const val PEACH = Ui.IMPULSE_DARK
private const val MINT = Ui.FIGHT_DARK
private const val SKY = Ui.SKY_DARK

class InterruptActivity : Activity() {
    companion object {
        /** Pour les captures : secondes restantes figées (0 = décompte fini). */
        var testRemaining: Int? = null
        /** Pour les captures : bouton « Maintiens pour fermer » à moitié appuyé. */
        var testHold: Float? = null
        /** Pour les captures : bouton « J'ai tenu bon » en cours d'appui. */
        var testHoldHeld: Float? = null
        const val HOLD_MS = 1500L
        /** Les réponses se valident un peu plus vite que la fermeture. */
        const val ANSWER_MS = 1000L
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private val handler = Handler(Looper.getMainLooper())
    private var remaining = 0
    private lateinit var countView: TextView
    private lateinit var hintView: TextView
    private lateinit var actions: LinearLayout
    private var backCallback: Any? = null
    private lateinit var field: AmbientField
    private var leaving = false

    private val tick = object : Runnable {
        override fun run() {
            remaining--
            showRemaining()
            if (remaining > 0) handler.postDelayed(this, 1000) else unlock()
        }
    }

    /** Arrivé téléphone verrouillé : l'écran attend derrière le verrou (instant d'arrivée), sinon 0. */
    private var afterUnlock = 0L
    private var revealed = false
    /** On a touché la notification (elle a donc disparu) : on affiche quand même. */
    private var tapped = false

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        if (afterUnlock != 0L && !revealed) tapped = true
    }
    private lateinit var col: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        afterUnlock = if (savedInstanceState == null) intent.getLongExtra("afterUnlock", 0L) else 0L
        // Arrivé verrouillé : ni par-dessus l'écran de verrouillage, ni allumage ; on attend le déverrouillage.
        // Sinon, le rappel allume l'écran, mais la mise en veille habituelle du téléphone s'applique ensuite.
        setShowWhenLocked(afterUnlock == 0L)
        setTurnScreenOn(afterUnlock == 0L)
        ui = Ui(this)
        store = Store(this)
        if (intent.getBooleanExtra("sound", false) && store.sound) Chime.play(this)
        remaining = testRemaining ?: savedInstanceState?.getInt("remaining") ?: store.lockSeconds
        setContentView(build())
        showRemaining()
        if (afterUnlock == 0L) reveal() else col.alpha = 0f
    }

    /** Au déverrouillage (l'écran prend le focus) : on vérifie que le rappel est toujours d'actualité. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || revealed || afterUnlock == 0L) return
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
        val id = intent.getIntExtra("notif", 0)
        val there = tapped || getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == id }
        if (!Interrupt.revealAfterUnlock(afterUnlock, Reminders.now(), there)) {
            finish()
            overridePendingTransition(0, 0)
            return
        }
        col.alpha = 1f
        reveal()
    }

    /** L'écran est vraiment visible : on retire la notification, et le décompte commence. */
    private fun reveal() {
        revealed = true
        intent.getIntExtra("notif", 0).takeIf { it != 0 }?.let {
            getSystemService(NotificationManager::class.java).cancel(it)
        }
        if (afterUnlock != 0L) col.post { entrance(col) }
        if (remaining > 0) {
            blockBack(true)
            if (testRemaining == null) handler.postDelayed(tick, 1000)
        } else unlock()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("remaining", remaining)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /** Pendant le décompte, le bouton/geste « retour » ne ferme pas l'écran. */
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
        if (remaining > 0) return
        @Suppress("DEPRECATION") super.onBackPressed()
    }

    private fun white(s: String, sp: Float, bold: Boolean = false, alpha: Float = 1f) =
        ui.text(s, sp, Color.WHITE, bold).apply { gravity = Gravity.CENTER; this.alpha = alpha }

    /** Carte translucide avec une petite étiquette colorée (pastille + majuscules) au-dessus du texte. */
    private fun labelled(label: String, accent: Int, text: String, sp: Float, bold: Boolean = false): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ui.rounded(0x1AFFFFFF, 22f, 0x2EFFFFFF)
            setPadding(ui.px(20f), ui.px(16f), ui.px(20f), ui.px(18f))
        }
        card.addView(ui.label(label, accent))
        card.addView(ui.text(text, sp, Color.WHITE, bold).apply { setLineSpacing(0f, 1.1f) }, ui.lp(top = 8f))
        return card
    }

    private fun build(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF0B1226.toInt()) }
        // Le fond vivant : aurores, particules, constellations (voir Ambient.kt).
        field = AmbientField(this, ui.dp)
        root.addView(field)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.px(24f), ui.px(24f), ui.px(24f), ui.px(24f))
        }
        scroll.addView(col)
        root.addView(scroll)
        ui.keepClearOfBars(root)

        col.addView(View(this), ui.lp(h = 0, weight = 1f))
        val logo = ui.logo()
        col.addView(logo, LinearLayout.LayoutParams(ui.px(72f), ui.px(72f)))
        field.haloAnchor = logo
        // La situation en cours, dans une petite pastille sous le logo.
        intent.getStringExtra("situation")?.let { name ->
            col.addView(ui.text("Situation : $name", 14f, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                background = ui.rounded(0x26FFFFFF, 100f, 0x40FFFFFF)
                setPadding(ui.px(14f), ui.px(6f), ui.px(14f), ui.px(6f))
            }, LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(14f) })
        }
        val title = intent.getStringExtra("title") ?: "Petit rappel"
        val body = intent.getStringExtra("body") ?: ""
        val c = store.croixById(intent.getLongExtra("croix", -1L).takeIf { it >= 0 })
        if (c != null) {
            // Deux cartes étiquetées : l'impulsion, puis comment lutter contre elle.
            col.addView(labelled("Mon impulsion", PEACH, c.avoid, 25f, bold = true), ui.lp(top = 20f))
            col.addView(labelled("Comment lutter", MINT, c.instead, 19f), ui.lp(top = 12f))
            // Un défi, une question ou un progrès accompagne parfois le rappel.
            if (!body.contains(Content.lowerFirst(c.instead))) {
                col.addView(labelled("Le mot du moment", SKY, body, 17f), ui.lp(top = 12f))
            }
        } else {
            col.addView(white(title.removePrefix(Content.WATCH).replaceFirstChar { it.uppercase() }, 28f, bold = true), ui.lp(top = 20f))
            col.addView(white(body, 20f, alpha = 0.92f), ui.lp(top = 10f))
        }
        col.addView(View(this), ui.lp(h = 0, weight = 1f))

        countView = white("", 34f, bold = true, alpha = 0.75f)
        col.addView(countView, ui.lp(top = 24f))
        hintView = white("", 16f, alpha = 0.8f)
        col.addView(hintView, ui.lp(top = 2f))

        actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val croixId = intent.getLongExtra("croix", -1L).takeIf { it >= 0 }
        // Les deux réponses se valident aussi en gardant le doigt appuyé : pas de réponse par erreur.
        val attract = { v: View, p: Float ->
            val (x, y) = centerOf(v, v.width / 2f, v.height / 2f)
            field.attract(x, y, p)
        }
        actions.addView(HoldAction(this, ui, "J'ai tenu bon", Ui.HELD, filled = true, onProgress = attract,
            test = testHoldHeld) { v ->
            if (leaving) return@HoldAction
            field.attract(0f, 0f, 0f)
            store.addEntry(Entry(store.newId(), Reminders.now(), Kind.HELD, croixId))
            CroixWidget.updateAll(this)
            // Une gerbe d'étincelles jaillit du bouton, puis l'écran s'efface.
            celebrate(v)
        }, ui.lp(h = ui.px(60f)))
        actions.addView(HoldAction(this, ui, "J'ai dérapé", Ui.SLIP, filled = false, onProgress = attract) {
            if (leaving) return@HoldAction
            field.attract(0f, 0f, 0f)
            slip(croixId)
        }, ui.lp(top = 10f, h = ui.px(60f)))
        val hold = HoldToClose(this, ui, onProgress = { v, p ->
            val (x, y) = centerOf(v, v.height / 2f, v.height / 2f)
            field.attract(x, y, p)
        }) { v ->
            val (x, y) = centerOf(v, v.height / 2f, v.height / 2f)
            field.attract(x, y, 0f)
            field.burst(x, y, intArrayOf(AmbientField.MINT, AmbientField.TEAL, AmbientField.PEARL), 60)
            leave(420)
        }
        actions.addView(hold, ui.lp(top = 16f, h = ui.px(64f)))
        actions.addView(ui.text("Pourquoi cet écran ?", 14f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            alpha = 0.75f
            setPadding(0, ui.px(10f), 0, ui.px(4f))
            setOnClickListener {
                startActivity(Intent(this@InterruptActivity, GuideActivity::class.java).putExtra("topic", Guide.RAPPELS))
                finish()
            }
        }, ui.lp(top = 4f))
        col.addView(actions, ui.lp(top = 20f))
        this.col = col
        if (afterUnlock == 0L) col.post { entrance(col) }
        return root
    }

    /** Position d'un point d'une vue, dans le repère du fond animé. */
    private fun centerOf(v: View, dx: Float, dy: Float): Pair<Float, Float> {
        val a = IntArray(2)
        val b = IntArray(2)
        v.getLocationInWindow(a)
        field.getLocationInWindow(b)
        return (a[0] - b[0] + dx) to (a[1] - b[1] + dy)
    }

    private fun celebrate(button: View) {
        leaving = true
        setEnabledDeep(actions, false)
        val (x, y) = centerOf(button, button.width / 2f, button.height / 2f)
        field.burst(x, y)
        field.burst(x, y, intArrayOf(AmbientField.GOLD, AmbientField.PEACH, AmbientField.PEARL), 50)
        leave(750)
    }

    /** Fondu de sortie après un petit temps pour voir l'effet. */
    private fun leave(delay: Long) {
        leaving = true
        val content = (field.parent as FrameLayout).getChildAt(1)
        content.animate().alpha(0f).translationY(-12 * ui.dp).setStartDelay(delay / 3).setDuration(delay * 2 / 3).start()
        handler.postDelayed({ finish(); overridePendingTransition(0, android.R.anim.fade_out) }, delay)
    }

    /** Le doigt fait réagir les particules, partout sur l'écran (sans rien intercepter). */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::field.isInitialized) when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> field.touch(ev.x, ev.y, true)
            MotionEvent.ACTION_MOVE -> field.touch(ev.x, ev.y, false)
        }
        return super.dispatchTouchEvent(ev)
    }

    /** Les éléments apparaissent l'un après l'autre, en remontant légèrement. */
    private fun entrance(col: LinearLayout) {
        if (testRemaining != null || !android.animation.ValueAnimator.areAnimatorsEnabled()) return
        var k = 0
        for (i in 0 until col.childCount) {
            val v = col.getChildAt(i)
            if (v.layoutParams.height == 0) continue  // les espaces élastiques
            v.alpha = 0f
            v.translationY = 28 * ui.dp
            v.scaleX = 0.97f; v.scaleY = 0.97f
            v.animate().alpha(if (v === actions && remaining > 0) 0f else 1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setStartDelay(250L + 110L * k++).setDuration(650)
                .setInterpolator(android.view.animation.PathInterpolator(0.16f, 1f, 0.3f, 1f)).start()
        }
    }

    private fun showRemaining() {
        if (remaining > 0) {
            // Un chiffre discret, qui ne bouge pas : l'attention reste sur l'impulsion et la façon de lutter.
            countView.text = remaining.toString()
            countView.visibility = View.VISIBLE
            hintView.text = Ui.fr("Relis ton impulsion et comment lutter. Respire une fois, lentement.").toString()
            // Pas de boutons pendant le décompte : rien d'autre à faire que lire. Leur place est gardée,
            // pour que rien ne bouge quand ils apparaissent.
            actions.visibility = View.INVISIBLE
            setEnabledDeep(actions, false)
        }
    }

    private fun unlock() {
        val wasHidden = actions.visibility != View.VISIBLE
        countView.visibility = View.GONE
        hintView.visibility = View.GONE
        actions.animate().cancel()
        actions.alpha = 1f
        actions.visibility = View.VISIBLE
        setEnabledDeep(actions, true)
        blockBack(false)
        // Fin du décompte : les réponses montent doucement, l'une après l'autre.
        if (wasHidden && testRemaining == null && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            for (i in 0 until actions.childCount) {
                val v = actions.getChildAt(i)
                v.alpha = 0f
                v.translationY = ui.dp * 18
                v.animate().alpha(if (i == actions.childCount - 1) 0.75f else 1f).translationY(0f)
                    .setStartDelay(90L * i).setDuration(520)
                    .setInterpolator(android.view.animation.PathInterpolator(0.16f, 1f, 0.3f, 1f)).start()
            }
        }
    }

    private fun setEnabledDeep(v: View, on: Boolean) {
        v.isEnabled = on
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) setEnabledDeep(v.getChildAt(i), on)
    }

    private fun slip(croixId: Long?) {
        val go = {
            startActivity(Intent(this, RepairActivity::class.java).putExtra("croix", croixId ?: -1L))
            finish()
        }
        val km = getSystemService(KeyguardManager::class.java)
        if (km.isKeyguardLocked) km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() { go() }
        }) else go()
    }
}

/**
 * « Maintiens pour fermer » : une pilule avec, à gauche, le bouton pause du logo (deux barres saumon
 * sur un rond sarcelle). En gardant le doigt appuyé 1,5 seconde, un anneau vert fait le tour du rond
 * et la pilule se remplit doucement de gauche à droite. C'est le geste du bracelet.
 */
class HoldToClose(
    ctx: Context, private val ui: Ui,
    private val onProgress: (View, Float) -> Unit = { _, _ -> },
    private val onDone: (View) -> Unit,
) : View(ctx) {
    private var progress = 0f
    private var start = 0L
    private var done = false
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 16f * ui.dp
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB3FFFFFF.toInt()
        textSize = 13f * ui.dp
    }
    private val frame = object : Runnable {
        override fun run() {
            progress = ((System.currentTimeMillis() - start).toFloat() / InterruptActivity.HOLD_MS).coerceAtMost(1f)
            invalidate()
            onProgress(this@HoldToClose, progress)
            if (progress >= 1f && !done) {
                done = true
                performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                onDone(this@HoldToClose)
            } else if (progress < 1f) postOnAnimation(this)
        }
    }

    init {
        contentDescription = "Maintenir le doigt appuyé pour fermer sans répondre"
        InterruptActivity.testHold?.let { progress = it }
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                start = System.currentTimeMillis()
                performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                postOnAnimation(frame)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(frame)
                if (!done) { progress = 0f; invalidate(); onProgress(this, 0f) }
            }
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = h / 2f
        val pill = RectF(0f, 0f, w, h)

        // La pilule : fond translucide, puis remplissage vert d'eau qui avance avec le doigt.
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = 0x1AFFFFFF
        c.drawRoundRect(pill, r, r, p)
        if (progress > 0f) {
            c.save()
            c.clipRect(0f, 0f, h + (w - h) * progress, h)
            p.shader = android.graphics.LinearGradient(0f, 0f, w, 0f, 0x507EE8B4, 0xA07EE8B4.toInt(), android.graphics.Shader.TileMode.CLAMP)
            c.drawRoundRect(pill, r, r, p)
            p.shader = null
            c.restore()
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f * ui.dp
        p.color = 0x33FFFFFF
        val half = p.strokeWidth / 2
        c.drawRoundRect(RectF(half, half, w - half, h - half), r - half, r - half, p)

        // Le rond du logo, avec son anneau de progression.
        val cx = r
        val inset = 6 * ui.dp
        val knob = r - inset
        p.style = Paint.Style.FILL
        p.color = TEAL
        c.drawCircle(cx, r, knob, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3 * ui.dp
        p.strokeCap = Paint.Cap.ROUND
        val ring = RectF(cx - knob + 1.5f * ui.dp, r - knob + 1.5f * ui.dp, cx + knob - 1.5f * ui.dp, r + knob - 1.5f * ui.dp)
        p.color = 0x337EE8B4
        c.drawArc(ring, 0f, 360f, false, p)
        if (progress > 0f) {
            p.color = MINT_RING
            c.drawArc(ring, -90f, 360f * progress, false, p)
        }

        // Les deux barres du bouton pause, saumon dégradé comme sur le logo.
        val bw = knob * 0.26f
        val bh = knob * 0.92f
        val gap = knob * 0.18f
        p.style = Paint.Style.FILL
        p.color = Color.WHITE  // opaque : sinon le dégradé hérite de la transparence de l'anneau
        p.shader = android.graphics.LinearGradient(0f, r - bh / 2, 0f, r + bh / 2, SALMON_TOP, SALMON_BOTTOM, android.graphics.Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(cx - gap / 2 - bw, r - bh / 2, cx - gap / 2, r + bh / 2), bw / 2, bw / 2, p)
        c.drawRoundRect(RectF(cx + gap / 2, r - bh / 2, cx + gap / 2 + bw, r + bh / 2), bw / 2, bw / 2, p)
        p.shader = null

        // Le texte, sur deux lignes.
        val x = h + 10 * ui.dp
        val (t1, t2) = when {
            progress >= 1f -> "Fermé" to "À tout à l'heure."
            progress > 0f -> "Continue d'appuyer…" to "Encore un instant."
            else -> "Maintiens pour fermer" to "sans répondre"
        }
        val total = title.textSize + 4 * ui.dp + sub.textSize
        val top = r - total / 2
        c.drawText(t1, x, top + title.textSize * 0.82f, title)
        c.drawText(t2, x, top + title.textSize + 4 * ui.dp + sub.textSize * 0.82f, sub)
    }

    private companion object {
        val TEAL = 0xFF133843.toInt()
        val MINT_RING = 0xFF7EE8B4.toInt()
        val SALMON_TOP = 0xFFF2A584.toInt()
        val SALMON_BOTTOM = 0xFFD8755A.toInt()
    }
}

/**
 * Un bouton qui se valide en gardant le doigt appuyé : la couleur remplit le bouton de gauche à droite,
 * avec un reflet lumineux sur le bord qui avance, et de petites vibrations à chaque tiers.
 * Relâcher avant la fin annule (le remplissage repart en arrière). Avec TalkBack, un double appui suffit.
 */
class HoldAction(
    ctx: Context, private val ui: Ui,
    private val label: String,
    private val color: Int,
    private val filled: Boolean,
    private val durationMs: Long = InterruptActivity.ANSWER_MS,
    private val onProgress: (View, Float) -> Unit = { _, _ -> },
    test: Float? = null,
    private val onDone: (View) -> Unit,
) : View(ctx) {
    private var progress = test ?: 0f
    private var start = 0L
    private var done = false
    private var ticks = 0
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 17f * ui.dp
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB3FFFFFF.toInt()
        textSize = 12f * ui.dp
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.04f
    }
    private val fillShader by lazy {
        android.graphics.LinearGradient(0f, 0f, width.toFloat(), 0f,
            intArrayOf(withAlpha(color, if (filled) 0xFF else 0x99), lighter(color)), null, android.graphics.Shader.TileMode.CLAMP)
    }
    private val grow = object : Runnable {
        override fun run() {
            progress = ((System.currentTimeMillis() - start).toFloat() / durationMs).coerceAtMost(1f)
            val t = (progress * 3).toInt()
            if (t > ticks && t < 3) { ticks = t; performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
            onProgress(this@HoldAction, progress)
            invalidate()
            if (progress >= 1f && !done) {
                done = true
                performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                onDone(this@HoldAction)
            } else if (progress < 1f) postOnAnimation(this)
        }
    }
    // Relâché trop tôt : le remplissage repart en arrière, vite.
    private var shrinkFrom = 0f
    private var shrinkAt = 0L
    private val shrink = object : Runnable {
        override fun run() {
            progress = (shrinkFrom - (System.currentTimeMillis() - shrinkAt) / 220f).coerceAtLeast(0f)
            invalidate()
            if (progress > 0f) postOnAnimation(this)
        }
    }

    init {
        contentDescription = "$label. Garde le doigt appuyé pour valider."
        isClickable = true
    }

    private fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)
    private fun lighter(c: Int): Int {
        val r = (Color.red(c) + (255 - Color.red(c)) * 0.35f).toInt()
        val g = (Color.green(c) + (255 - Color.green(c)) * 0.35f).toInt()
        val b = (Color.blue(c) + (255 - Color.blue(c)) * 0.35f).toInt()
        return Color.rgb(r, g, b)
    }

    /** Accessibilité (TalkBack) : un double appui valide directement. */
    override fun performClick(): Boolean {
        super.performClick()
        if (!done && isEnabled) { done = true; progress = 1f; invalidate(); onDone(this) }
        return true
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!isEnabled || done) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                removeCallbacks(shrink)
                start = System.currentTimeMillis() - (progress * durationMs).toLong()
                ticks = (progress * 3).toInt()
                performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                parent?.requestDisallowInterceptTouchEvent(true)
                postOnAnimation(grow)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(grow)
                if (!done) {
                    onProgress(this, 0f)
                    shrinkFrom = progress; shrinkAt = System.currentTimeMillis()
                    postOnAnimation(shrink)
                }
            }
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = 18 * ui.dp
        rect.set(0f, 0f, w, h)

        // Fond : plein (couleur un peu sombre) ou translucide, avec un contour.
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = if (filled) withAlpha(color, 0x47) else 0x1AFFFFFF
        c.drawRoundRect(rect, r, r, p)

        // Le remplissage, qui avance avec le doigt.
        if (progress > 0f) {
            val edge = w * progress
            c.save()
            c.clipRect(0f, 0f, edge, h)
            p.color = Color.WHITE  // l'opacité du pinceau s'appliquerait au dégradé
            p.shader = fillShader
            c.drawRoundRect(rect, r, r, p)
            p.shader = null
            c.restore()
            // Le reflet lumineux sur le bord qui avance.
            if (progress < 1f) {
                val gw = 28 * ui.dp
                c.save()
                c.clipRect(0f, 0f, w, h)
                p.shader = android.graphics.LinearGradient(edge - gw, 0f, edge, 0f, 0, 0x66FFFFFF, android.graphics.Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(max(0f, edge - gw), 0f, edge, h), 4 * ui.dp, 4 * ui.dp, p)
                p.shader = null
                c.restore()
            }
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f * ui.dp
        p.color = if (filled) withAlpha(lighter(color), 0x99) else withAlpha(color, 0xB3)
        val half = p.strokeWidth / 2
        c.drawRoundRect(RectF(half, half, w - half, h - half), r - half, r - half, p)

        // Les textes.
        val t2 = when {
            progress >= 1f -> "✓"
            progress > 0f -> "continue d'appuyer…"
            else -> "maintiens appuyé"
        }
        val total = title.textSize + 3 * ui.dp + sub.textSize
        val top = h / 2 - total / 2
        c.drawText(label, w / 2, top + title.textSize * 0.82f, title)
        c.drawText(t2, w / 2, top + title.textSize + 3 * ui.dp + sub.textSize * 0.82f, sub)
    }

    private fun max(a: Float, b: Float) = if (a > b) a else b
}
