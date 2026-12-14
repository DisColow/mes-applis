package com.discolow.emdr.bls

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.max
import kotlin.math.pow

/** Dessine la stimulation visuelle : la boule qui va et vient, ou les deux côtés qui s'allument tour à tour. */
class BlsView(context: Context, private val config: BlsConfig) : View(context) {

    /** Position entre -1 (gauche) et +1 (droite). */
    var position = -1.0
        set(v) { field = v; invalidate() }

    private val density = resources.displayMetrics.density
    private val ballColor = BlsConfig.COLORS.getOrElse(config.color) { BlsConfig.COLORS[0] }.first
    private val radius = BlsConfig.SIZES.getOrElse(config.size) { BlsConfig.SIZES[1] }.first * density
    private val ball = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ballColor }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
    private val side = Paint()

    init { setBackgroundColor(BG) }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        when (config.visual) {
            BlsConfig.VISUAL_BALL -> {
                val margin = 24 * density + radius
                val amp = (w / 2 - margin).coerceAtLeast(0f)
                val x = w / 2 + (position * amp).toFloat()
                val ampY = if (config.diagonal) (h / 2 - margin).coerceAtLeast(0f) * 0.6f else 0f
                val y = h / 2 - (position * ampY).toFloat()
                // Deux petits repères aux bouts du trajet.
                canvas.drawCircle(w / 2 - amp, h / 2 + ampY, 3 * density, guide)
                canvas.drawCircle(w / 2 + amp, h / 2 - ampY, 3 * density, guide)
                val g = radius * 2.6f
                glow.shader = RadialGradient(x, y, g, (ballColor and 0x00FFFFFF) or 0x55000000, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                canvas.drawCircle(x, y, g, glow)
                canvas.drawCircle(x, y, radius, ball)
            }
            BlsConfig.VISUAL_SIDES -> {
                // Chaque côté s'allume quand la « boule » est de son côté, au plus fort au bout.
                val left = max(0.0, -position).pow(1.5).toFloat()
                val right = max(0.0, position).pow(1.5).toFloat()
                drawSide(canvas, 0f, w / 2, h, left, true)
                drawSide(canvas, w / 2, w, h, right, false)
            }
            else -> Unit // yeux fermés : rien à voir
        }
    }

    private fun drawSide(canvas: Canvas, x0: Float, x1: Float, h: Float, level: Float, leftSide: Boolean) {
        if (level <= 0.01f) return
        val a = (level * 0xAA).toInt().coerceIn(0, 255)
        val c = (ballColor and 0x00FFFFFF) or (a shl 24)
        side.shader = LinearGradient(
            if (leftSide) x0 else x1, 0f, if (leftSide) x1 else x0, 0f,
            c, Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(x0, 0f, x1, h, side)
    }

    companion object {
        const val BG = 0xFF0E1116.toInt()
    }
}
