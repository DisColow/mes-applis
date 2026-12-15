package com.discolow.bouclier.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Les pictogrammes de l'appli, dessinés à la main (aucune police d'icônes nécessaire). */
enum class Glyph { SHIELD, BOLT, EYE, BUBBLE, SCALES, TARGET, BOOK, STAR, GEAR, PHONE, CHECK, HANDS, MIC, HEART }

/** Tracé d'un bouclier dans un carré de 100 × 100. */
fun shieldPath(scale: Float, dx: Float = 0f, dy: Float = 0f) = Path().apply {
    fun x(v: Float) = dx + v * scale
    fun y(v: Float) = dy + v * scale
    moveTo(x(50f), y(6f))
    lineTo(x(88f), y(19f))
    lineTo(x(88f), y(46f))
    cubicTo(x(88f), y(71f), x(72f), y(87f), x(50f), y(96f))
    cubicTo(x(28f), y(87f), x(12f), y(71f), x(12f), y(46f))
    lineTo(x(12f), y(19f))
    close()
}

/** Pastille ronde (ou arrondie) en dégradé, avec un pictogramme blanc au milieu. */
class IconView(ctx: Context, var glyph: Glyph, var colors: IntArray, private val roundedSquare: Boolean = true) : View(ctx) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        fill.shader = LinearGradient(0f, 0f, s, s, colors[0], colors[1], Shader.TileMode.CLAMP)
        if (roundedSquare) canvas.drawRoundRect(RectF(0f, 0f, s, s), s * 0.3f, s * 0.3f, fill)
        else canvas.drawCircle(s / 2, s / 2, s / 2, fill)
        drawGlyph(canvas, glyph, s * 0.2f, s * 0.2f, s * 0.6f, ink)
    }
}

/** Dessine [g] en blanc dans le carré ([x], [y], [size]). */
fun drawGlyph(canvas: Canvas, g: Glyph, x: Float, y: Float, size: Float, ink: Paint) {
    val u = size / 100f
    fun px(v: Float) = x + v * u
    fun py(v: Float) = y + v * u
    val stroke = Paint(ink).apply { style = Paint.Style.STROKE; strokeWidth = 9f * u; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    val solid = Paint(ink).apply { style = Paint.Style.FILL }
    when (g) {
        Glyph.SHIELD -> {
            canvas.drawPath(shieldPath(u, x, y), solid)
        }
        Glyph.BOLT -> canvas.drawPath(Path().apply {
            moveTo(px(58f), py(2f)); lineTo(px(16f), py(58f)); lineTo(px(46f), py(58f))
            lineTo(px(38f), py(98f)); lineTo(px(84f), py(38f)); lineTo(px(54f), py(38f)); close()
        }, solid)
        Glyph.EYE -> {
            canvas.drawPath(Path().apply {
                moveTo(px(4f), py(50f)); quadTo(px(50f), py(4f), px(96f), py(50f)); quadTo(px(50f), py(96f), px(4f), py(50f)); close()
            }, stroke)
            canvas.drawCircle(px(50f), py(50f), 15f * u, solid)
        }
        Glyph.BUBBLE -> {
            canvas.drawPath(Path().apply {
                addRoundRect(RectF(px(4f), py(10f), px(96f), py(74f)), 20f * u, 20f * u, Path.Direction.CW)
                moveTo(px(24f), py(70f)); lineTo(px(20f), py(94f)); lineTo(px(46f), py(72f)); close()
            }, solid)
            val dot = Paint(solid).apply { color = 0x66000000 }
            for (i in 0..2) canvas.drawCircle(px(30f + i * 20f), py(42f), 6.5f * u, dot)
        }
        Glyph.SCALES -> {
            canvas.drawLine(px(50f), py(10f), px(50f), py(88f), stroke)
            canvas.drawLine(px(28f), py(90f), px(72f), py(90f), stroke)
            canvas.drawLine(px(12f), py(24f), px(88f), py(24f), stroke)
            canvas.drawCircle(px(50f), py(12f), 7f * u, solid)
            for (cx in floatArrayOf(18f, 82f)) {
                canvas.drawLine(px(cx), py(26f), px(cx - 12f), py(58f), Paint(stroke).apply { strokeWidth = 5f * u })
                canvas.drawLine(px(cx), py(26f), px(cx + 12f), py(58f), Paint(stroke).apply { strokeWidth = 5f * u })
                canvas.drawArc(RectF(px(cx - 17f), py(44f), px(cx + 17f), py(72f)), 0f, 180f, true, solid)
            }
        }
        Glyph.TARGET -> {
            canvas.drawCircle(px(50f), py(50f), 42f * u, stroke)
            canvas.drawCircle(px(50f), py(50f), 24f * u, stroke)
            canvas.drawCircle(px(50f), py(50f), 9f * u, solid)
        }
        Glyph.BOOK -> {
            canvas.drawRoundRect(RectF(px(14f), py(4f), px(86f), py(96f)), 10f * u, 10f * u, stroke)
            val thin = Paint(stroke).apply { strokeWidth = 7f * u }
            for (i in 0..2) canvas.drawLine(px(32f), py(30f + i * 20f), px(70f), py(30f + i * 20f), thin)
        }
        Glyph.STAR -> canvas.drawPath(Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) 48f else 20f
                val a = Math.toRadians(-90.0 + i * 36.0)
                val vx = px(50f + (r * cos(a)).toFloat()); val vy = py(53f + (r * sin(a)).toFloat())
                if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
            }
            close()
        }, solid)
        Glyph.GEAR -> {
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                canvas.drawLine(px(50f + (30 * cos(a)).toFloat()), py(50f + (30 * sin(a)).toFloat()),
                    px(50f + (44 * cos(a)).toFloat()), py(50f + (44 * sin(a)).toFloat()), Paint(stroke).apply { strokeWidth = 14f * u; strokeCap = Paint.Cap.SQUARE })
            }
            canvas.drawCircle(px(50f), py(50f), 28f * u, solid)
            canvas.drawCircle(px(50f), py(50f), 11f * u, Paint(solid).apply { color = 0x88000000.toInt() })
        }
        Glyph.CHECK -> canvas.drawPath(Path().apply {
            moveTo(px(10f), py(52f)); lineTo(px(38f), py(80f)); lineTo(px(90f), py(22f))
        }, Paint(stroke).apply { strokeWidth = 14f * u })
        Glyph.HANDS -> {
            // Deux bulles qui se répondent : ce qui se fait entre les gens.
            canvas.drawPath(Path().apply {
                addRoundRect(RectF(px(2f), py(6f), px(62f), py(52f)), 16f * u, 16f * u, Path.Direction.CW)
                moveTo(px(14f), py(48f)); lineTo(px(10f), py(66f)); lineTo(px(30f), py(50f)); close()
            }, solid)
            canvas.drawPath(Path().apply {
                addRoundRect(RectF(px(38f), py(40f), px(98f), py(86f)), 16f * u, 16f * u, Path.Direction.CW)
                moveTo(px(86f), py(82f)); lineTo(px(90f), py(98f)); lineTo(px(70f), py(84f)); close()
            }, Paint(solid).apply { alpha = 170 })
        }
        Glyph.HEART -> canvas.drawPath(Path().apply {
            moveTo(px(50f), py(92f))
            cubicTo(px(18f), py(70f), px(2f), py(52f), px(2f), py(32f))
            cubicTo(px(2f), py(16f), px(14f), py(6f), px(28f), py(6f))
            cubicTo(px(38f), py(6f), px(46f), py(12f), px(50f), py(20f))
            cubicTo(px(54f), py(12f), px(62f), py(6f), px(72f), py(6f))
            cubicTo(px(86f), py(6f), px(98f), py(16f), px(98f), py(32f))
            cubicTo(px(98f), py(52f), px(82f), py(70f), px(50f), py(92f))
            close()
        }, solid)
        Glyph.MIC -> {
            canvas.drawRoundRect(RectF(px(34f), py(2f), px(66f), py(62f)), 16f * u, 16f * u, solid)
            canvas.drawArc(RectF(px(18f), py(26f), px(82f), py(76f)), 0f, 180f, false, stroke)
            canvas.drawLine(px(50f), py(76f), px(50f), py(94f), stroke)
            canvas.drawLine(px(32f), py(95f), px(68f), py(95f), stroke)
        }
        Glyph.PHONE -> canvas.drawPath(Path().apply {
            moveTo(px(22f), py(6f)); lineTo(px(38f), py(6f)); lineTo(px(46f), py(28f)); lineTo(px(34f), py(38f))
            quadTo(px(44f), py(58f), px(62f), py(66f)); lineTo(px(72f), py(54f)); lineTo(px(94f), py(62f)); lineTo(px(94f), py(78f))
            quadTo(px(90f), py(94f), px(74f), py(94f)); quadTo(px(8f), py(86f), px(6f), py(22f)); quadTo(px(8f), py(6f), px(22f), py(6f)); close()
        }, solid)
    }
}

/**
 * Fond des cartes d'urgence : dégradé de la situation, grand bouclier en filigrane,
 * et un léger reflet en haut.
 */
class CardBackground(private val colors: IntArray, private val radius: Float) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1AFFFFFF; style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x14FFFFFF; style = Paint.Style.STROKE }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = RectF(b)
        fill.shader = LinearGradient(r.left, r.top, r.right, r.bottom, colors[0], colors[1], Shader.TileMode.CLAMP)
        canvas.drawRoundRect(r, radius, radius, fill)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) })
        val s = r.width() * 0.75f
        canvas.drawPath(shieldPath(s / 100f, r.right - s * 0.62f, r.bottom - s * 0.8f), mark)
        ring.strokeWidth = r.width() * 0.02f
        canvas.drawCircle(r.left + r.width() * 0.05f, r.top + r.width() * 0.02f, r.width() * 0.32f, ring)
        shine.shader = LinearGradient(0f, r.top, 0f, r.top + r.height() * 0.35f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        canvas.drawRect(r.left, r.top, r.right, r.top + r.height() * 0.35f, shine)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Obsolète dans Drawable") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
