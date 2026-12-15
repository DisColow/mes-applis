package com.discolow.bouclier.ui

import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.discolow.bouclier.data.Sources

/** Petit encadré « D'après la recherche » en bas d'une fiche : il ouvre les sources. */
fun sourcesBox(a: MainActivity, ids: List<String>): View {
    val ui = a.ui
    val list = ids.mapNotNull { Sources.byId(it) }
    val box = ui.vertical {
        background = ui.ripple(ui.rounded(ui.c.soft, 18, ui.c.outline))
        setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
        setOnClickListener { a.go(SourcesScreen(ids)) }
    }
    box.addView(ui.overline("D'après la recherche", ui.c.muted))
    box.addView(ui.text(list.joinToString(" · ") { it.short }, 14f, ui.c.text, bold = true), ui.lp(top = 4))
    box.addView(ui.text("Voir ce que disent ces études ›", 13.5f, ui.c.primary, bold = true), ui.lp(top = 4))
    return box
}

/** Les études sur lesquelles s'appuie Panache : ce qu'elles montrent, ce qu'elles ont changé, leurs limites. */
class SourcesScreen(private val only: List<String>? = null) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val list = if (only == null) Sources.all else only.mapNotNull { Sources.byId(it) }
        return ui.page(if (only == null) "Sur quoi s'appuie Panache" else "Les études", kicker = "Sources", onBack = { a.back() }) {
            if (only == null) {
                addView(ui.muted("Les conseils de l'appli s'appuient sur des études scientifiques quand il en existe. Pour chacune : ce qu'elle montre, ce que ça a changé dans Panache, et ses limites. Certains conseils viennent aussi de l'expérience et du bon sens : ils ne sont pas cités ici.", 14.5f), ui.lp(top = 4))
            }
            list.forEachIndexed { i, src ->
                val card = ui.vertical {
                    background = ui.rounded(ui.c.surface, 22, ui.c.outline)
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(16))
                }
                card.addView(ui.overline(src.short, ui.c.primary))
                card.addView(ui.text(src.title, 15.5f, bold = true), ui.lp(top = 4))
                card.addView(ui.muted(src.where, 13f), ui.lp(top = 2))
                part(a, card, "Ce que ça montre", src.finding)
                part(a, card, "Dans Panache", src.used)
                part(a, card, "Limites", src.limits, ui.c.muted)
                addView(card, ui.lp(top = if (i == 0) 16 else 12))
            }
            if (only != null) ui.addButton(this, ui.secondaryButton("Toutes les sources") { a.replace(SourcesScreen()) }, top = 18)
        }
    }

    private fun part(a: MainActivity, card: LinearLayout, label: String, text: String, color: Int = a.ui.c.text) {
        val ui = a.ui
        card.addView(ui.overline(label, ui.c.muted), ui.lp(top = 12))
        card.addView(ui.text(text, 14.5f, color), ui.lp(top = 3))
    }
}

/**
 * Respirer lentement : 4 secondes pour inspirer, 6 pour expirer (6 respirations par minute).
 * Le cercle grandit à l'inspiration et rétrécit à l'expiration.
 */
class BreathScreen : Screen() {
    private var anim: ValueAnimator? = null
    private val handler = Handler(Looper.getMainLooper())
    var cycles = 0

    override fun build(a: MainActivity): View {
        val ui = a.ui
        anim?.cancel(); handler.removeCallbacksAndMessages(null)
        return ui.page("Respirer", kicker = "Une minute pour toi", onBack = { a.back() }) {
            addView(ui.muted("Suis le cercle : inspire par le nez pendant qu'il grandit, souffle doucement par la bouche pendant qu'il rétrécit. Six respirations, et ça va déjà mieux.", 14.5f), ui.lp(top = 4))

            val stage = FrameLayout(a)
            val circle = View(a).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, Palette.TRAIN).apply { shape = GradientDrawable.OVAL }
            }
            val size = ui.dp(230)
            stage.addView(View(a).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor((Palette.TRAIN[1] and 0x00FFFFFF) or 0x22000000) }
            }, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
            stage.addView(circle, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
            val label = ui.text("Inspire", 24f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER }
            stage.addView(label, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(280)).apply { topMargin = ui.dp(20) })

            val count = ui.text(countText(), 15f, ui.c.muted).apply { gravity = Gravity.CENTER }
            addView(count, ui.lp(top = 10))
            circle.scaleX = 0.55f; circle.scaleY = 0.55f
            cycle(circle, label, count)

            ui.notice(this, "Expirer plus longtemps qu'on inspire calme le corps. Ça marche aussi en silence, au milieu des gens : personne ne le voit.", top = 22)
            addView(sourcesBox(a, listOf("respiration")), ui.lp(top = 14))
            ui.addButton(this, ui.secondaryButton("C'est bon, je reviens") { a.back() }, top = 18)
        }
    }

    private fun countText() = if (cycles >= 6) "Six respirations : bravo. Continue si tu veux." else "Respiration ${cycles + 1} sur 6"

    /** Une respiration : 4 s d'inspiration, puis 6 s d'expiration, puis on recommence. */
    private fun cycle(circle: View, label: TextView, count: TextView) {
        label.text = "Inspire"
        count.text = countText()
        anim = ValueAnimator.ofFloat(0.55f, 1f).apply {
            duration = 4000; interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { val v = it.animatedValue as Float; circle.scaleX = v; circle.scaleY = v }
            start()
        }
        handler.postDelayed({
            label.text = "Souffle"
            anim = ValueAnimator.ofFloat(1f, 0.55f).apply {
                duration = 6000; interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { val v = it.animatedValue as Float; circle.scaleX = v; circle.scaleY = v }
                start()
            }
            handler.postDelayed({ cycles++; cycle(circle, label, count) }, 6000)
        }, 4000)
    }

    override fun onLeave(a: MainActivity) {
        anim?.cancel(); anim = null
        handler.removeCallbacksAndMessages(null)
    }
}
