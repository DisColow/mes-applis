package com.discolow.pilote.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * Plein écran, transparent aux touchers : le liseré lumineux qui tourne autour de l'écran pendant que
 * Pilote travaille (comme le partage d'écran de Gemini), le cadre de l'élément visé et l'onde des touchers.
 */
class GlowView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val colors = intArrayOf(BLUE, VIOLET, PINK, ORANGE, BLUE)
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val target = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d; color = Color.WHITE
        pathEffect = DashPathEffect(floatArrayOf(10 * d, 6 * d), 0f)
    }
    private val targetFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x337048E8 }
    private val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4 * d; color = Color.WHITE }
    private val rippleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    private var angle = 0f
    private var pulse = 0f
    /** 0 = rien, 1 = liseré complet. */
    private var intensity = 0f
    private var listening = false
    private var targetRect: RectF? = null
    private var tapX = 0f; private var tapY = 0f; private var tapT = 1f
    private val matrix = Matrix()

    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 3000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener {
            angle = (it.animatedValue as Float) * 360f
            pulse = (kotlin.math.sin(angle / 180f * Math.PI * 2) * 0.5 + 0.5).toFloat()
            if (tapT < 1f) tapT = (tapT + 0.04f).coerceAtMost(1f)
            invalidate()
        }
    }

    /** Allume ou éteint le liseré. [listening] : liseré plus épais qui « respire » pendant l'écoute. */
    fun setActive(active: Boolean, listening: Boolean = false) {
        this.listening = listening
        intensity = if (active) 1f else 0f
        if (active && !anim.isStarted) anim.start()
        if (!active && targetRect == null && tapT >= 1f) anim.cancel()
        invalidate()
    }

    fun setTarget(r: Rect?) {
        targetRect = r?.let { RectF(it).apply { inset(-6 * d, -6 * d) } }
        if (r != null && !anim.isStarted) anim.start()
        invalidate()
    }

    fun tap(x: Int, y: Int) {
        tapX = x.toFloat(); tapY = y.toFloat(); tapT = 0f
        if (!anim.isStarted) anim.start()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (intensity > 0f) {
            val shader = SweepGradient(w / 2, h / 2, colors, null)
            matrix.setRotate(angle, w / 2, h / 2); shader.setLocalMatrix(matrix)
            val base = if (listening) 7f + 5f * pulse else 5f
            halo.shader = shader; halo.strokeWidth = base * 3.2f * d; halo.alpha = if (listening) 90 else 60
            border.shader = shader; border.strokeWidth = base * d; border.alpha = 255
            val r = 28 * d
            val inset = halo.strokeWidth / 2 - 2 * d
            c.drawRoundRect(inset, inset, w - inset, h - inset, r, r, halo)
            val i2 = border.strokeWidth / 2
            c.drawRoundRect(i2, i2, w - i2, h - i2, r, r, border)
        }
        targetRect?.let {
            c.drawRoundRect(it, 10 * d, 10 * d, targetFill)
            target.pathEffect = DashPathEffect(floatArrayOf(10 * d, 6 * d), -angle / 4)
            c.drawRoundRect(it, 10 * d, 10 * d, target)
        }
        if (tapT < 1f) {
            ripple.alpha = ((1f - tapT) * 255).toInt()
            c.drawCircle(tapX, tapY, (12 + 40 * tapT) * d, ripple)
            rippleFill.alpha = ((1f - tapT) * 160).toInt()
            c.drawCircle(tapX, tapY, 10 * d, rippleFill)
        }
    }

    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    companion object {
        const val BLUE = 0xFF4C6EF5.toInt()
        const val VIOLET = 0xFF845EF7.toInt()
        const val PINK = 0xFFF06595.toInt()
        const val ORANGE = 0xFFFFA94D.toInt()
    }
}
