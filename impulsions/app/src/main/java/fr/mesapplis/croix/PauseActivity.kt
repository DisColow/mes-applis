package fr.mesapplis.croix

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * « L'envie monte » : l'écran à ouvrir au moment de l'impulsion (widget, tuile des réglages rapides,
 * appui long sur l'icône). Deux respirations lentes, quatre questions, puis on note ce qui s'est passé.
 * Le but n'est pas de lire : c'est de gagner les quelques secondes où l'impulsion retombe.
 */
class PauseActivity : Activity() {
    companion object {
        const val BREATH_MS = 10_000L   // 4 s d'inspiration, 6 s d'expiration
        const val BREATHS = 2
        /** Pour les captures : aller directement à une étape. */
        var testStep: Int? = null
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var content: LinearLayout
    private var anim: ValueAnimator? = null
    private var croix: Croix? = null
    private lateinit var field: AmbientField

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        croix = Content.croixOfDay(store.croix, Reminders.today().toEpochDay())
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF0B1226.toInt()) }
        // Le même fond vivant que le rappel plein écran : aurores, particules, constellations.
        field = AmbientField(this, ui.dp)
        root.addView(field)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.px(24f), ui.px(24f), ui.px(24f), ui.px(24f))
        }
        scroll.addView(content)
        root.addView(scroll)
        ui.keepClearOfBars(root)
        setContentView(root)
        when (testStep ?: 0) {
            0 -> breathe()
            1 -> questions()
            else -> done()
        }
    }

    /** Le doigt fait réagir les particules, sans rien intercepter. */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (::field.isInitialized) when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> field.touch(ev.x, ev.y, true)
            android.view.MotionEvent.ACTION_MOVE -> field.touch(ev.x, ev.y, false)
        }
        return super.dispatchTouchEvent(ev)
    }

    /** Centre d'une vue, dans le repère du fond animé. */
    private fun centerOf(v: View): Pair<Float, Float> {
        val a = IntArray(2)
        val b = IntArray(2)
        v.getLocationInWindow(a)
        field.getLocationInWindow(b)
        return (a[0] - b[0] + v.width / 2f) to (a[1] - b[1] + v.height / 2f)
    }

    /** Le fond suit la respiration guidée : il gonfle à l'inspiration, les lumières se rassemblent vers la vague. */
    private fun breatheField(s: Float, wave: View) {
        field.breathOverride = s
        val (x, y) = centerOf(wave)
        field.attract(x, y, 0.32f * s)
    }

    private fun releaseField() {
        field.breathOverride = null
        field.attract(0f, 0f, 0f)
    }

    override fun onDestroy() {
        anim?.cancel()
        super.onDestroy()
    }

    private fun white(s: String, sp: Float, bold: Boolean = false, alpha: Float = 1f) =
        ui.text(s, sp, Color.WHITE, bold).apply { gravity = Gravity.CENTER; this.alpha = alpha }

    private fun lightButton(label: String, onClick: () -> Unit) =
        ui.text(label, 16f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            minHeight = ui.px(52f)
            setPadding(ui.px(16f), ui.px(12f), ui.px(16f), ui.px(12f))
            background = ui.ripple(0x22FFFFFF, 16f, 0x66FFFFFF)
            setOnClickListener { onClick() }
        }

    /** Étape 1 : stop, et deux respirations guidées. */
    private fun breathe() {
        content.removeAllViews()
        content.addView(white("Stop.", 40f, bold = true), ui.lp(top = 24f))
        content.addView(white("Tu n'as rien à dire tout de suite.", 17f, alpha = 0.85f), ui.lp(top = 4f))
        val wave = InkWaveView(this, Color.WHITE, 0x33FFFFFF).apply { scale = 0.5f }
        content.addView(wave, LinearLayout.LayoutParams(ui.px(240f), ui.px(240f)).apply { topMargin = ui.px(36f) })
        val hint = white("Inspire…", 22f, bold = true)
        content.addView(hint, ui.lp(top = 24f))
        val count = white("", 15f, alpha = 0.7f)
        content.addView(count, ui.lp(top = 4f))
        content.addView(View(this), ui.lp(h = 0, weight = 1f))
        content.addView(lightButton("Passer") { anim?.cancel(); questions() }, ui.lp(top = 24f))
        field.haloAnchor = wave

        if (testStep != null) {
            // Capture d'écran : une image fixe au milieu de l'inspiration.
            wave.scale = 0.8f
            field.breathOverride = 0.65f
            count.text = "Respiration 1 sur $BREATHS"
            return
        }
        anim = ValueAnimator.ofFloat(0f, BREATHS.toFloat()).apply {
            duration = BREATH_MS * BREATHS
            interpolator = null
            addUpdateListener {
                val v = it.animatedValue as Float
                val phase = v - v.toInt()          // 0 → 1 dans une respiration
                val inhale = phase < 0.4f
                val s = if (inhale) phase / 0.4f else 1f - (phase - 0.4f) / 0.6f
                val e = AccelerateDecelerateInterpolator().getInterpolation(s)
                wave.scale = 0.45f + 0.55f * e
                breatheField(e, wave)
                hint.text = if (inhale) "Inspire…" else "Souffle, lentement…"
                count.text = "Respiration ${minOf(v.toInt() + 1, BREATHS)} sur $BREATHS"
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                var cancelled = false
                override fun onAnimationCancel(a: android.animation.Animator) { cancelled = true }
                override fun onAnimationEnd(a: android.animation.Animator) { if (!cancelled && !isFinishing) questions() }
            })
            start()
        }
    }

    /** Étape 2 : quatre questions, l'impulsion du jour, et ce qui s'est passé. */
    private fun questions() {
        releaseField()
        field.haloAnchor = null
        content.removeAllViews()
        content.addView(white("Avant de parler", 28f, bold = true), ui.lp(top = 16f))
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ui.rounded(0x1AFFFFFF, 20f)
            setPadding(ui.px(20f), ui.px(16f), ui.px(20f), ui.px(16f))
        }
        Content.PAUSE_QUESTIONS.forEach { q ->
            box.addView(ui.text(q, 19f, Color.WHITE, bold = true).apply { setPadding(0, ui.px(6f), 0, ui.px(6f)) })
        }
        box.addView(ui.text("Si la réponse à une seule de ces questions est « non », ça peut attendre.", 15f, 0xCCFFFFFF.toInt()).apply {
            setPadding(0, ui.px(8f), 0, 0)
        })
        content.addView(box, ui.lp(top = 24f))

        croix?.let { c ->
            val plan = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = ui.rounded(Color.WHITE, 20f)
                setPadding(ui.px(20f), ui.px(16f), ui.px(20f), ui.px(16f))
            }
            plan.addView(ui.impulseBlock(c, avoidSp = 16f, insteadSp = 16f, first = "Mon impulsion du jour",
                textColor = 0xFF1F2430.toInt(), insteadColor = 0xFF1F2430.toInt(),
                impulseAccent = Ui.IMPULSE_LIGHT, fightAccent = Ui.FIGHT_LIGHT))
            content.addView(plan, ui.lp(top = 16f))
        }

        content.addView(View(this), ui.lp(h = 0, weight = 1f))
        content.addView(white("Comment ça s'est passé ?", 15f, alpha = 0.8f), ui.lp(top = 24f))
        content.addView(ui.button("J'ai tenu bon", Ui.HELD) {
            store.addEntry(Entry(store.newId(), Reminders.now(), Kind.HELD, croix?.id))
            CroixWidget.updateAll(this)
            done()
        }, ui.lp(top = 8f))
        content.addView(lightButton("Je l'ai dit quand même") {
            startActivity(Intent(this, RepairActivity::class.java).putExtra("croix", croix?.id ?: -1L))
            finish()
        }, ui.lp(top = 8f))
        content.addView(lightButton("Fermer sans noter") { finish() }.apply { alpha = 0.7f; background = null }, ui.lp(top = 4f))
    }

    /** Étape 3 : bravo (court, et chiffré). */
    private fun done() {
        releaseField()
        content.removeAllViews()
        val held = Stats.week(store.entries, Reminders.today(), java.time.ZoneId.systemDefault()).held
        content.addView(View(this), ui.lp(h = 0, weight = 1f))
        content.addView(white("✓", 64f, bold = true).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(Ui.HELD)
            }
        }.also { check ->
            field.haloAnchor = check
            // Une gerbe d'étincelles jaillit du ✓ dès qu'il est en place.
            if (testStep == null) check.post {
                val (x, y) = centerOf(check)
                field.burst(x, y)
                field.burst(x, y, intArrayOf(AmbientField.GOLD, AmbientField.PEACH, AmbientField.PEARL), 50)
            }
        }, LinearLayout.LayoutParams(ui.px(140f), ui.px(140f)))
        content.addView(white("Bien joué.", 34f, bold = true), ui.lp(top = 24f))
        content.addView(white("Tu viens d'entraîner exactement le bon muscle : l'espace entre l'envie et la parole.", 17f,
            alpha = 0.9f), ui.lp(top = 8f))
        content.addView(white("Cette semaine, tu as tenu bon ${Content.times(held)}.", 16f, bold = true, alpha = 0.9f), ui.lp(top = 20f))
        content.addView(View(this), ui.lp(h = 0, weight = 1f))
        content.addView(lightButton("Fermer") { finish() }, ui.lp(top = 24f))
    }
}
