package fr.mesapplis.depart

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/**
 * Carte dessinée (sans fond de carte) : l'itinéraire, les tronçons à péage, les carrefours
 * à priorité à droite, et pendant le guidage la position et les rues autour.
 */
class MapView(ctx: Context) : View(ctx) {
    private val ui = Ui(ctx)
    var points: List<LatLng> = emptyList()
    var tollFlags: String = ""
    var hazards: List<Hazard> = emptyList()
    var roads: List<List<LatLng>> = emptyList()
    var position: LatLng? = null
    var heading = 0.0
    /** Guidage : la carte suit la position, orientée dans le sens de la marche. */
    var follow = false
    /** Mètres visibles au-dessus de la position en mode guidage. */
    var span = 450.0
    var passed = 0
    /** Part de l'itinéraire déjà dessinée (animation du tracé à l'ouverture). */
    var reveal = 1f
        set(v) { field = v; invalidate() }

    /** Dessine l'itinéraire progressivement, du départ vers l'arrivée. */
    fun animateReveal(delay: Long = 250) {
        if (!Anim.on()) return
        reveal = 0f
        android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1100
            startDelay = delay
            interpolator = android.view.animation.DecelerateInterpolator(1.6f)
            addUpdateListener { reveal = it.animatedValue as Float }
            start()
        }
    }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private var cLat = 0.0
    private var cLng = 0.0
    private var scale = 1.0 // pixels par mètre
    private var cosLat = 1.0
    private var ox = 0f
    private var oy = 0f

    private fun x(p: LatLng) = ox + ((p.lng - cLng) * 111_320.0 * cosLat * scale).toFloat()
    private fun y(p: LatLng) = oy - ((p.lat - cLat) * 110_540.0 * scale).toFloat()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawColor(if (ui.night) 0xFF161A21.toInt() else 0xFFE9EEF2.toInt())
        if (points.size < 2) return
        val pos = position
        c.save()
        if (follow && pos != null) {
            cLat = pos.lat; cLng = pos.lng
            cosLat = cos(Math.toRadians(cLat))
            scale = h * 0.68 / span
            ox = w / 2; oy = h * 0.72f
            c.rotate(-heading.toFloat(), ox, oy)
        } else {
            val minLat = points.minOf { it.lat }; val maxLat = points.maxOf { it.lat }
            val minLng = points.minOf { it.lng }; val maxLng = points.maxOf { it.lng }
            cLat = (minLat + maxLat) / 2; cLng = (minLng + maxLng) / 2
            cosLat = cos(Math.toRadians(cLat))
            val mw = max(1.0, (maxLng - minLng) * 111_320.0 * cosLat)
            val mh = max(1.0, (maxLat - minLat) * 110_540.0)
            val pad = ui.px(28)
            scale = min((w - 2 * pad) / mw, (h - 2 * pad) / mh)
            ox = w / 2; oy = h / 2
            drawGrid(c, w, h)
        }

        // Rues autour (guidage).
        stroke.color = if (ui.night) 0xFF2A313C.toInt() else Color.WHITE
        stroke.strokeWidth = ui.px(7f)
        for (r in roads) drawLine(c, r)

        // Itinéraire : contour, puis couleur (bleu, violet sur les péages), gris pour le déjà parcouru.
        val all = points
        val shown = if (reveal >= 1f) all.size else (2 + ((all.size - 2) * reveal).toInt()).coerceIn(2, all.size)
        val points = all.subList(0, shown)
        stroke.color = if (ui.night) 0xFF0B0E12.toInt() else 0xFF0B4F8A.toInt()
        stroke.strokeWidth = ui.px(if (follow) 11f else 7f)
        drawLine(c, points)
        stroke.strokeWidth = ui.px(if (follow) 8f else 5f)
        var i = 0
        while (i < points.size - 1) {
            val toll = tollFlags.getOrNull(i) == 'T'
            var j = i
            while (j < points.size - 1 && (tollFlags.getOrNull(j) == 'T') == toll && (j < passed) == (i < passed)) j++
            stroke.color = when {
                i < passed -> 0xFF98A2B3.toInt()
                toll -> ui.purple
                else -> 0xFF2E86F0.toInt()
            }
            drawLine(c, points.subList(i, min(points.size, j + 1)))
            i = max(j, i + 1)
        }

        // Carrefours signalés.
        for (hz in hazards) {
            val hx = x(hz.point); val hy = y(hz.point)
            c.save()
            if (follow) c.rotate(heading.toFloat(), hx, hy)
            drawHazard(c, hx, hy, hz.kind)
            c.restore()
        }

        // Départ et arrivée (l'arrivée apparaît en grossissant quand le tracé l'atteint).
        if (!follow) {
            dot(c, points.first(), ui.accent)
        }
        val end = all.last()
        val k = if (reveal >= 1f) 1f else ((reveal - 0.85f) / 0.15f).coerceIn(0f, 1f)
        if (k > 0f) {
            fill.color = ui.red
            c.drawCircle(x(end), y(end), ui.px(8f) * k, fill)
            fill.color = Color.WHITE
            c.drawCircle(x(end), y(end), ui.px(3.5f) * k, fill)
        }

        if (pos != null) drawArrow(c, x(pos), y(pos), if (follow) heading.toFloat() else heading.toFloat())
        c.restore()
    }

    private fun drawGrid(c: Canvas, w: Float, h: Float) {
        stroke.color = if (ui.night) 0xFF1D222B.toInt() else 0xFFDCE3EA.toInt()
        stroke.strokeWidth = ui.px(1f)
        val step = ui.px(32f)
        var gx = 0f
        while (gx < w) { c.drawLine(gx, 0f, gx, h, stroke); gx += step }
        var gy = 0f
        while (gy < h) { c.drawLine(0f, gy, w, gy, stroke); gy += step }
    }

    private fun drawLine(c: Canvas, pts: List<LatLng>) {
        if (pts.size < 2) return
        val path = Path()
        path.moveTo(x(pts[0]), y(pts[0]))
        for (k in 1 until pts.size) path.lineTo(x(pts[k]), y(pts[k]))
        c.drawPath(path, stroke)
    }

    private fun dot(c: Canvas, p: LatLng, color: Int) {
        fill.color = Color.WHITE
        c.drawCircle(x(p), y(p), ui.px(8f), fill)
        fill.color = color
        c.drawCircle(x(p), y(p), ui.px(5.5f), fill)
    }

    private fun drawHazard(c: Canvas, cx: Float, cy: Float, kind: HazardKind) {
        val r = ui.px(if (follow) 13f else 8f)
        if (kind == HazardKind.STOP) {
            fill.color = ui.red
            c.drawCircle(cx, cy, r, fill)
            label.color = Color.WHITE
            label.textSize = r * 0.75f
            c.drawText("STOP", cx, cy + r * 0.27f, label)
            return
        }
        // Triangle de danger.
        val p = Path().apply {
            moveTo(cx, cy - r * 1.1f)
            lineTo(cx + r, cy + r * 0.7f)
            lineTo(cx - r, cy + r * 0.7f)
            close()
        }
        fill.color = Color.WHITE
        c.drawPath(p, fill)
        stroke.color = ui.red
        stroke.strokeWidth = r * 0.22f
        c.drawPath(p, stroke)
        if (kind == HazardKind.PRIORITE_DROITE) {
            // Croix noire (panneau « intersection avec priorité à droite »).
            stroke.color = Color.BLACK
            stroke.strokeWidth = r * 0.14f
            c.drawLine(cx, cy - r * 0.5f, cx, cy + r * 0.45f, stroke)
            c.drawLine(cx - r * 0.38f, cy - r * 0.05f, cx + r * 0.38f, cy - r * 0.05f, stroke)
        }
    }

    private fun drawArrow(c: Canvas, cx: Float, cy: Float, angle: Float) {
        c.save()
        c.rotate(angle, cx, cy)
        val r = ui.px(14f)
        fill.color = 0x332E86F0
        c.drawCircle(cx, cy, r * 1.9f, fill)
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.75f, cy + r * 0.8f)
            lineTo(cx, cy + r * 0.35f)
            lineTo(cx - r * 0.75f, cy + r * 0.8f)
            close()
        }
        fill.color = Color.WHITE
        stroke.color = Color.WHITE
        stroke.strokeWidth = ui.px(5f)
        c.drawPath(p, stroke)
        fill.color = 0xFF2E86F0.toInt()
        c.drawPath(p, fill)
        c.restore()
    }
}

/** Flèche de la prochaine manœuvre (en blanc, sur le bandeau de guidage). */
class ManeuverView(ctx: Context) : View(ctx) {
    var kind = "straight"
        set(v) { field = v; invalidate() }
    var exit = 0
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    override fun onDraw(c: Canvas) {
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val by = height / 2f + s * 0.4f
        p.strokeWidth = s * 0.11f
        when (kind) {
            "arrive" -> {
                c.drawCircle(cx, height / 2f, s * 0.28f, p)
                c.drawCircle(cx, height / 2f, s * 0.1f, f)
                return
            }
            "roundabout" -> {
                val r = s * 0.17f
                val cy = height / 2f
                c.drawCircle(cx, cy, r, p)
                c.drawLine(cx, by, cx, cy + r, p)
                val ang = Math.toRadians(-45.0 - 45.0 * ((exit.coerceIn(1, 4)) - 1)).toFloat()
                // Sortie : vers le haut à droite pour la 1re, puis plus à gauche.
                val ex = cx + (r * kotlin.math.cos(ang))
                val ey = cy + (r * kotlin.math.sin(ang))
                val tx = cx + (s * 0.42f * kotlin.math.cos(ang))
                val ty = cy + (s * 0.42f * kotlin.math.sin(ang))
                c.drawLine(ex, ey, tx, ty, p)
                head(c, tx, ty, Math.toDegrees(ang.toDouble()).toFloat() + 90f, s)
                return
            }
            "uturn" -> {
                val path = Path().apply {
                    moveTo(cx + s * 0.15f, by)
                    lineTo(cx + s * 0.15f, height / 2f - s * 0.1f)
                    arcTo(cx - s * 0.2f, height / 2f - s * 0.28f, cx + s * 0.15f, height / 2f + s * 0.07f, 0f, -180f, false)
                    lineTo(cx - s * 0.2f, height / 2f + s * 0.05f)
                }
                c.drawPath(path, p)
                head(c, cx - s * 0.2f, height / 2f + s * 0.12f, 180f, s)
                return
            }
        }
        val angle = when (kind) {
            "left" -> -90f; "right" -> 90f
            "slight-left", "keep-left", "exit-left" -> -40f
            "slight-right", "keep-right", "exit-right", "merge" -> 40f
            "sharp-left" -> -135f; "sharp-right" -> 135f
            else -> 0f
        }
        val my = height / 2f + s * 0.05f
        c.drawLine(cx, by, cx, my, p)
        val rad = Math.toRadians((angle - 90).toDouble())
        val len = s * 0.32f
        val tx = cx + (len * kotlin.math.cos(rad)).toFloat()
        val ty = my + (len * kotlin.math.sin(rad)).toFloat()
        c.drawLine(cx, my, tx, ty, p)
        head(c, tx, ty, angle, s)
    }

    private fun head(c: Canvas, x: Float, y: Float, angle: Float, s: Float) {
        c.save()
        c.rotate(angle, x, y)
        val h = s * 0.16f
        c.drawPath(Path().apply {
            moveTo(x, y - h)
            lineTo(x + h, y + h * 0.2f)
            lineTo(x - h, y + h * 0.2f)
            close()
        }, f)
        c.restore()
    }
}
