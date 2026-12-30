package com.discolow.priorite.conduite

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path

/** Le panneau AB1 : triangle blanc bordé de rouge, croix noire. Dessiné au même endroit pour l'appli et la bulle. */
class Panneau {
    private val rouge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 35, 42) }
    private val blanc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 250, 240) }
    private val noir = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(22, 22, 26)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val trace = Path()

    fun dessiner(c: Canvas, cx: Float, cy: Float, taille: Float) {
        val h = taille * 0.88f
        triangle(c, cx, cy, taille, h, blanc, 0.09f)
        triangle(c, cx, cy, taille * 0.95f, h * 0.95f, rouge, 0.08f)
        triangle(c, cx, cy + h * 0.01f, taille * 0.68f, h * 0.68f, blanc, 0.03f)
        noir.strokeWidth = taille * 0.075f
        val b = taille * 0.115f
        val y = cy + h * 0.13f
        c.drawLine(cx - b, y - b, cx + b, y + b, noir)
        c.drawLine(cx - b, y + b, cx + b, y - b, noir)
    }

    private fun triangle(c: Canvas, cx: Float, cy: Float, l: Float, h: Float, p: Paint, rond: Float) {
        // Centré sur le centre de gravité pour que les triangles emboîtés gardent une bordure égale.
        val haut = cy + h * 0.17f - h * 2 / 3
        trace.rewind()
        trace.moveTo(cx, haut)
        trace.lineTo(cx + l / 2, haut + h)
        trace.lineTo(cx - l / 2, haut + h)
        trace.close()
        p.pathEffect = CornerPathEffect(l * rond)
        c.drawPath(trace, p)
    }
}
