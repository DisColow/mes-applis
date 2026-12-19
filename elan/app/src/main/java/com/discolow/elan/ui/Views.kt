package com.discolow.elan.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.max
import kotlin.math.min

enum class Icon { COUNTER, TRANSLATE, RULES, DICE, WISHES, JOURNAL, PROGRAM, TEST, COMPASS, SETTINGS }

/** Icône dessinée à la main : un rond au dégradé du logo, un pictogramme blanc dedans. */
class IconView(ctx: Context, private val icon: Icon, private val c: Palette) : View(ctx) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = Color.WHITE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    override fun onDraw(cv: Canvas) {
        val s = min(width, height).toFloat()
        bg.shader = LinearGradient(0f, s, s, 0f, Palette.BRAND, null, Shader.TileMode.CLAMP)
        cv.drawRoundRect(RectF(0f, 0f, s, s), s * 0.32f, s * 0.32f, bg)
        val u = s / 24f
        st.strokeWidth = 2f * u
        fun p(vararg pts: Float) = Path().apply {
            moveTo(pts[0] * u, pts[1] * u)
            var i = 2
            while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 }
        }
        when (icon) {
            Icon.COUNTER -> { cv.drawCircle(12 * u, 12 * u, 6.5f * u, st); cv.drawPath(p(12f, 9f, 12f, 15f), st); cv.drawPath(p(9f, 12f, 15f, 12f), st) }
            Icon.TRANSLATE -> { cv.drawPath(p(6f, 9f, 17f, 9f), st); cv.drawPath(p(14f, 6f, 17f, 9f, 14f, 12f), st); cv.drawPath(p(18f, 15f, 7f, 15f), st); cv.drawPath(p(10f, 12f, 7f, 15f, 10f, 18f), st) }
            Icon.RULES -> {
                cv.drawRoundRect(RectF(6.5f * u, 5f * u, 17.5f * u, 19f * u), 2f * u, 2f * u, st)
                cv.drawPath(p(9.5f, 9f, 14.5f, 9f), st); cv.drawPath(p(9.5f, 12f, 14.5f, 12f), st); cv.drawPath(p(9.5f, 15f, 12.5f, 15f), st)
                st.strokeWidth = 2.4f * u; cv.drawPath(p(5f, 18.5f, 19f, 5.5f), st)
            }
            Icon.DICE -> {
                cv.drawRoundRect(RectF(6f * u, 6f * u, 18f * u, 18f * u), 3f * u, 3f * u, st)
                for ((x, y) in listOf(9.3f to 9.3f, 12f to 12f, 14.7f to 14.7f)) cv.drawCircle(x * u, y * u, 1.3f * u, fill)
            }
            Icon.WISHES -> {
                val path = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 7f else 3f
                    val a = Math.toRadians(-90.0 + i * 36)
                    val x = (12 + r * Math.cos(a)).toFloat() * u
                    val y = (12.6f + r * Math.sin(a)).toFloat() * u
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); cv.drawPath(path, st)
            }
            Icon.JOURNAL -> {
                cv.drawPath(p(12f, 7.5f, 12f, 18f), st)
                cv.drawPath(Path().apply { moveTo(12 * u, 7.5f * u); quadTo(8 * u, 5.5f * u, 5.5f * u, 7f * u); lineTo(5.5f * u, 17.5f * u); quadTo(8 * u, 16f * u, 12 * u, 18f * u) }, st)
                cv.drawPath(Path().apply { moveTo(12 * u, 7.5f * u); quadTo(16 * u, 5.5f * u, 18.5f * u, 7f * u); lineTo(18.5f * u, 17.5f * u); quadTo(16 * u, 16f * u, 12 * u, 18f * u) }, st)
            }
            Icon.PROGRAM -> {
                cv.drawPath(Path().apply { moveTo(6 * u, 18 * u); cubicTo(10 * u, 18 * u, 8 * u, 11 * u, 12 * u, 11 * u); cubicTo(16 * u, 11 * u, 14 * u, 6 * u, 18 * u, 6 * u) }, st)
                cv.drawCircle(6 * u, 18 * u, 1.6f * u, fill); cv.drawCircle(18 * u, 6 * u, 1.6f * u, fill)
            }
            Icon.TEST -> {
                cv.drawArc(RectF(5f * u, 7f * u, 19f * u, 21f * u), 180f, 180f, false, st)
                cv.drawPath(p(12f, 14f, 15.5f, 9.5f), st); cv.drawCircle(12 * u, 14 * u, 1.4f * u, fill)
            }
            Icon.COMPASS -> {
                cv.drawCircle(12 * u, 12 * u, 7f * u, st)
                cv.drawPath(Path().apply { moveTo(15 * u, 9 * u); lineTo(13 * u, 13 * u); lineTo(9 * u, 15 * u); lineTo(11 * u, 11 * u); close() }, fill)
            }
            Icon.SETTINGS -> {
                cv.drawPath(p(6f, 8f, 18f, 8f), st); cv.drawPath(p(6f, 16f, 18f, 16f), st)
                cv.drawCircle(10 * u, 8 * u, 2f * u, fill); cv.drawCircle(15 * u, 16 * u, 2f * u, fill)
            }
        }
    }
}

/** Petites barres des derniers jours (compteur d'« il faut »). */
class BarsView(ctx: Context, private val values: List<Int>, private val color: Int, private val muted: Int) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(cv: Canvas) {
        if (values.isEmpty()) return
        val top = max(1, values.max()).toFloat()
        val gap = width * 0.04f
        val bw = (width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val h = if (v == 0) height * 0.06f else max(height * 0.12f, height * v / top)
            val x = i * (bw + gap)
            paint.color = if (i == values.size - 1) color else (muted and 0x00FFFFFF) or 0x66000000
            cv.drawRoundRect(RectF(x, height - h, x + bw, height.toFloat()), bw * 0.3f, bw * 0.3f, paint)
        }
    }
}

/** Jauge en demi-cercle pour l'indice « il faut » (0 à 100). */
class GaugeView(ctx: Context, private val score: Int, private val track: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat()
        val sw = w * 0.09f
        p.strokeWidth = sw
        val r = RectF(sw, sw, w - sw, w - sw)
        p.shader = null; p.color = track
        cv.drawArc(r, 180f, 180f, false, p)
        p.shader = LinearGradient(0f, 0f, w, 0f, Palette.BRAND, null, Shader.TileMode.CLAMP)
        cv.drawArc(r, 180f, 180f * score.coerceIn(0, 100) / 100f, false, p)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (w * 0.56f).toInt())
    }
}

/** Face de dé (1 à 6 points), blanche sur le dégradé. */
class DieView(ctx: Context, var face: Int) : View(ctx) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    override fun onDraw(cv: Canvas) {
        val s = min(width, height).toFloat()
        bg.shader = LinearGradient(0f, s, s, 0f, Palette.BRAND, null, Shader.TileMode.CLAMP)
        cv.drawRoundRect(RectF(0f, 0f, s, s), s * 0.22f, s * 0.22f, bg)
        val a = s * 0.27f; val m = s / 2; val b = s - a
        val pts = when (face) {
            1 -> listOf(m to m)
            2 -> listOf(a to a, b to b)
            3 -> listOf(a to a, m to m, b to b)
            4 -> listOf(a to a, b to a, a to b, b to b)
            5 -> listOf(a to a, b to a, m to m, a to b, b to b)
            else -> listOf(a to a, b to a, a to m, b to m, a to b, b to b)
        }
        for ((x, y) in pts) cv.drawCircle(x, y, s * 0.085f, dot)
    }
}
