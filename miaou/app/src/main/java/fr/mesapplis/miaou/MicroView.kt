package fr.mesapplis.miaou

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.min

/** Le gros bouton micro. Pendant l'écoute, un anneau grandit avec le volume de la voix. */
class MicroView(ctx: Context) : View(ctx) {
    private val ui = Ui(ctx)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    var ecoute = false
        set(v) { field = v; invalidate() }

    /** Volume de la voix, de 0 à 1. */
    var niveau = 0f
        set(v) { field = v; invalidate() }

    init {
        isClickable = true
        contentDescription = "Parler"
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f * 0.72f
        if (ecoute) {
            p.color = ui.accent
            p.alpha = 60
            c.drawCircle(cx, cy, r * (1.08f + 0.3f * niveau), p)
            p.alpha = 255
        }
        p.color = if (ecoute) 0xFFD6452B.toInt() else ui.accent
        c.drawCircle(cx, cy, r, p)
        // Le micro : une capsule, un arc et un pied.
        val u = r / 36f
        p.color = if (ui.nuit && !ecoute) 0xFF1B140C.toInt() else Color.WHITE
        c.drawRoundRect(RectF(cx - 9 * u, cy - 22 * u, cx + 9 * u, cy + 6 * u), 9 * u, 9 * u, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4 * u
        p.strokeCap = Paint.Cap.ROUND
        c.drawArc(RectF(cx - 16 * u, cy - 12 * u, cx + 16 * u, cy + 14 * u), 10f, 160f, false, p)
        c.drawLine(cx, cy + 14 * u, cx, cy + 22 * u, p)
        c.drawLine(cx - 8 * u, cy + 22 * u, cx + 8 * u, cy + 22 * u, p)
        p.style = Paint.Style.FILL
    }
}
