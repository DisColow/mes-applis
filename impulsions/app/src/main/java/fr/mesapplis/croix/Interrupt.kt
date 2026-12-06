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
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.random.Random

/**
 * Le rappel en plein écran : il prend tout l'écran, joue un petit carillon,
 * et ne se ferme qu'au bout de quelques secondes, en gardant le pouce sur la vague.
 */
object Interrupt {
    /** Façons d'afficher les rappels (réglage « Comment ? »). */
    const val MODE_NOTIF = 0
    const val MODE_ALWAYS = 1
    const val MODE_HALF = 2
    const val MODE_RISKY = 3
    val MODE_LABELS = arrayOf("Notification", "Plein écran", "Un sur deux", "Aux moments à risque")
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
 * Ensuite : « J'ai tenu bon », « J'ai dérapé », ou garder le pouce sur la vague pour fermer.
 */
// Couleurs des étiquettes du rappel plein écran.
private val PEACH = 0xFFFFB38A.toInt()
private val MINT = 0xFF7EE8B4.toInt()
private val SKY = 0xFF9DB8FF.toInt()

class InterruptActivity : Activity() {
    companion object {
        /** Pour les captures : secondes restantes figées (0 = décompte fini). */
        var testRemaining: Int? = null
        const val HOLD_MS = 1500L
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private val handler = Handler(Looper.getMainLooper())
    private var remaining = 0
    private lateinit var countView: TextView
    private lateinit var hintView: TextView
    private lateinit var actions: LinearLayout
    private var backCallback: Any? = null

    private val tick = object : Runnable {
        override fun run() {
            remaining--
            showRemaining()
            if (remaining > 0) handler.postDelayed(this, 1000) else unlock()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ui = Ui(this)
        store = Store(this)
        intent.getIntExtra("notif", 0).takeIf { it != 0 }?.let {
            getSystemService(NotificationManager::class.java).cancel(it)
        }
        if (intent.getBooleanExtra("sound", false) && store.sound) Chime.play(this)
        remaining = testRemaining ?: savedInstanceState?.getInt("remaining") ?: store.lockSeconds
        setContentView(build())
        showRemaining()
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
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(View(this).apply { background = ui.rounded(accent, 100f) }, LinearLayout.LayoutParams(ui.px(8f), ui.px(8f)))
        head.addView(ui.text(label.uppercase(Locale.FRENCH), 12f, accent, bold = true).apply {
            letterSpacing = 0.12f
            setPadding(ui.px(8f), 0, 0, 0)
        })
        card.addView(head)
        card.addView(ui.text(text, sp, Color.WHITE, bold).apply { setLineSpacing(0f, 1.1f) }, ui.lp(top = 8f))
        return card
    }

    private fun build(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(if (ui.night) 0xFF0F1424.toInt() else 0xFF1C2A5E.toInt()) }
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
        col.addView(InkWaveView(this, Color.WHITE), LinearLayout.LayoutParams(ui.px(64f), ui.px(64f)))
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

        countView = white("", 44f, bold = true)
        col.addView(countView, ui.lp(top = 24f))
        hintView = white("", 16f, alpha = 0.8f)
        col.addView(hintView, ui.lp(top = 2f))

        actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val croixId = intent.getLongExtra("croix", -1L).takeIf { it >= 0 }
        actions.addView(ui.button("J'ai tenu bon", Ui.HELD) {
            store.addEntry(Entry(store.newId(), Reminders.now(), Kind.HELD, croixId))
            CroixWidget.updateAll(this)
            finish()
        }, ui.lp())
        actions.addView(ui.text("J'ai dérapé", 16f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            minHeight = ui.px(52f)
            background = ui.ripple(0x22FFFFFF, 16f, 0x66FFFFFF)
            setOnClickListener { slip(croixId) }
        }, ui.lp(top = 8f))
        val hold = HoldToClose(this, ui) { finish() }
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
        return root
    }

    private fun showRemaining() {
        if (remaining > 0) {
            countView.text = remaining.toString()
            countView.visibility = View.VISIBLE
            hintView.text = Ui.fr("Prends ces secondes. Respire une fois, lentement.").toString()
            actions.alpha = 0.25f
            setEnabledDeep(actions, false)
        }
    }

    private fun unlock() {
        countView.visibility = View.GONE
        hintView.visibility = View.GONE
        actions.alpha = 1f
        setEnabledDeep(actions, true)
        blockBack(false)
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

/** « Garde le pouce sur la vague pour fermer » : le geste du bracelet, en 1,5 seconde. */
class HoldToClose(ctx: Context, private val ui: Ui, private val onDone: () -> Unit) : View(ctx) {
    private var progress = 0f
    private var start = 0L
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15f * ui.dp
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val frame = object : Runnable {
        override fun run() {
            progress = ((System.currentTimeMillis() - start).toFloat() / InterruptActivity.HOLD_MS).coerceAtMost(1f)
            invalidate()
            if (progress >= 1f) onDone() else postOnAnimation(this)
        }
    }

    init { contentDescription = "Garder le doigt appuyé pour fermer" }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { start = System.currentTimeMillis(); postOnAnimation(frame) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { removeCallbacks(frame); progress = 0f; invalidate() }
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        val h = height.toFloat()
        val r = h / 2f
        val cx = r
        p.style = Paint.Style.FILL
        p.color = 0x22FFFFFF
        c.drawCircle(cx, r, r, p)
        if (progress > 0f) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4 * ui.dp
            p.color = Color.WHITE
            val m = 2 * ui.dp
            c.drawArc(RectF(cx - r + m, m, cx + r - m, h - m), -90f, 360f * progress, false, p)
        }
        InkWave.draw(c, cx, r, h * 0.5f, Color.WHITE)
        val label = if (progress > 0f) "Garde le doigt…" else "Garde le doigt sur la vague pour fermer"
        c.drawText(label, h + 12 * ui.dp, r + tp.textSize / 3, tp)
    }
}
