package fr.mesapplis.depart

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.StateListAnimator
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.PathInterpolator

/**
 * Animations de l'appli : transitions entre écrans, arrivée des cartes en cascade,
 * effet d'appui, petits « pop » quand une valeur change.
 * Elles suivent le réglage Android « Échelle d'animation » (désactivées s'il vaut 0).
 */
object Anim {
    /** Coupé pendant les captures d'écran (tests). */
    var enabled = true

    fun on() = enabled && ValueAnimator.areAnimatorsEnabled()

    /** Décélération marquée (style Material) : départ rapide, arrivée douce. */
    val ease = PathInterpolator(0.2f, 0f, 0f, 1f)
    /** Petit dépassement, pour les « pop ». */
    val overshoot = android.view.animation.OvershootInterpolator(2.2f)

    const val SCREEN = 320L

    /** Les vues arrivent l'une après l'autre en montant légèrement. */
    fun stagger(views: List<View>, dp: Float, start: Long = 40, step: Long = 45) {
        if (!on()) return
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = 22 * dp
            v.animate().alpha(1f).translationY(0f)
                .setStartDelay(start + step * i.coerceAtMost(10))
                .setDuration(380).setInterpolator(ease).start()
        }
    }

    /** Apparition par fondu + léger zoom. */
    fun fadeIn(v: View, delay: Long = 0, from: Float = 0.92f) {
        if (!on()) return
        v.alpha = 0f
        v.scaleX = from; v.scaleY = from
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(360).setInterpolator(ease).start()
    }

    /** « Pop » : la vue grossit un instant puis revient (valeur qui vient de changer). */
    fun pop(v: View, scale: Float = 1.22f) {
        if (!on()) return
        v.scaleX = scale; v.scaleY = scale
        v.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(overshoot).start()
    }

    /** Arrivée par le côté (bandeau de guidage quand l'instruction change). */
    fun slideIn(v: View, dx: Float) {
        if (!on()) return
        v.alpha = 0f
        v.translationX = dx
        v.animate().alpha(1f).translationX(0f).setDuration(300).setInterpolator(ease).start()
    }

    /** Pulsation répétée deux fois (alerte). */
    fun pulse(v: View) {
        if (!on()) return
        val sx = ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 1.05f, 1f, 1.05f, 1f)
        val sy = ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 1.05f, 1f, 1.05f, 1f)
        AnimatorSet().apply { playTogether(sx, sy); duration = 700; start() }
    }

    /** Effet d'appui : la vue s'enfonce légèrement tant qu'on la touche. */
    fun press(): StateListAnimator = StateListAnimator().apply {
        fun to(scale: Float, d: Long) = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(null, View.SCALE_X, scale),
                ObjectAnimator.ofFloat(null, View.SCALE_Y, scale),
            )
            duration = d
            interpolator = ease
        }
        addState(intArrayOf(android.R.attr.state_pressed), to(0.965f, 90))
        addState(intArrayOf(), to(1f, 160))
    }
}
