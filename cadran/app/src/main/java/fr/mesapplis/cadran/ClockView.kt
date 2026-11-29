package fr.mesapplis.cadran

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Le cadran de 24 heures : les heures tout autour, les événements du jour en arcs de couleur
 * (ceux qui se chevauchent sur des anneaux différents), l'aiguille de l'heure actuelle si le jour
 * affiché est aujourd'hui, et au centre le résumé du jour ou l'événement touché.
 */
class ClockView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {

    interface Listener {
        fun onEventTapped(p: Placed?)
        fun onCenterTapped(p: Placed?)
        fun onSwipe(direction: Int)
    }

    var listener: Listener? = null

    /** Événements placés du jour affiché. */
    var placed: List<Placed> = emptyList()
        set(v) { field = v; if (selected != null && selected !in v) selected = null; invalidate() }

    /** Minutes depuis minuit de l'heure actuelle, ou null si le jour affiché n'est pas aujourd'hui. */
    var nowMinutes: Float? = null
        set(v) { field = v; invalidate() }

    /** Midi en haut (au lieu de minuit). */
    var noonTop = false
        set(v) { field = v; invalidate() }

    /** Version réduite pour le widget : moins de chiffres autour du cadran, plus gros. */
    var compact = false
        set(v) { field = v; invalidate() }

    var selected: Placed? = null
        set(v) { field = v; invalidate() }

    /** Texte du centre quand aucun événement n'est sélectionné : grande ligne, puis petites lignes. */
    var centerTitle = ""
        set(v) { field = v; invalidate() }
    var centerSubtitle = ""
        set(v) { field = v; invalidate() }

    private val dp = resources.displayMetrics.density
    private val night =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private val cFace = if (night) 0xFF1E2128.toInt() else 0xFFFFFFFF.toInt()
    private val cTrack = if (night) 0xFF2A2E37.toInt() else 0xFFF0F1F5.toInt()
    private val cGrid = if (night) 0xFF363B46.toInt() else 0xFFDDE0E8.toInt()
    private val cText = if (night) 0xFFE8EAF0.toInt() else 0xFF20232B.toInt()
    private val cMuted = if (night) 0xFF9AA0AE.toInt() else 0xFF6B7280.toInt()
    private val cNow = 0xFFE53935.toInt()
    private val cNight = if (night) 0x33000000 else 0x0F1A237E

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.BUTT }
    private val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val arcText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val center = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()
    private val path = Path()

    // Géométrie, recalculée à chaque dessin.
    private var cx = 0f
    private var cy = 0f
    private var radius = 0f
    private var rEvOuter = 0f
    private var rInner = 0f
    private var laneW = 0f

    private val lanes get() = (placed.maxOfOrNull { it.lane } ?: -1) + 1

    private val gestures = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val d = hypot(e.x - cx, e.y - cy)
            if (d < rInner) {
                listener?.onCenterTapped(selected)
                return true
            }
            val hitP = hitTest(e.x, e.y)
            selected = hitP
            listener?.onEventTapped(hitP)
            performClick()
            return true
        }

        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            val start = e1 ?: return false
            val dx = e2.x - start.x
            val dy = e2.y - start.y
            if (abs(dx) > 60 * dp && abs(dx) > abs(dy) * 1.5f && abs(vx) > 300 * dp) {
                listener?.onSwipe(if (dx < 0) 1 else -1)
                return true
            }
            return false
        }
    })

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return gestures.onTouchEvent(event) || super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val hMode = MeasureSpec.getMode(heightMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val side = if (hMode == MeasureSpec.UNSPECIFIED) w else min(w, h)
        setMeasuredDimension(w, if (hMode == MeasureSpec.EXACTLY) h else side)
    }

    /** L'événement sous le point (x, y), ou null. */
    fun hitTest(x: Float, y: Float): Placed? {
        val d = hypot(x - cx, y - cy)
        if (d > rEvOuter || d < rInner || laneW <= 0f) return null
        val lane = ((rEvOuter - d) / laneW).toInt()
        // Angle depuis le haut, dans le sens des aiguilles d'une montre.
        val deg = Math.toDegrees(atan2((x - cx).toDouble(), (cy - y).toDouble())).toFloat()
        val minute = DayLogic.minutesAt(deg, noonTop)
        return DayLogic.hit(placed, lane, minute)
    }

    /** Angle du canevas Android (0° = 3 h, sens horaire) pour [minutes] depuis minuit. */
    private fun canvasAngle(minutes: Float) = DayLogic.angleOf(minutes, noonTop) - 90f

    private fun point(minutes: Float, r: Float): Pair<Float, Float> {
        val a = Math.toRadians(canvasAngle(minutes).toDouble())
        return (cx + r * cos(a)).toFloat() to (cy + r * sin(a)).toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        val side = min(width, height).toFloat()
        cx = width / 2f
        cy = height / 2f
        radius = side / 2f - 4 * dp
        val labelSize = radius * if (compact) 0.085f else 0.068f
        rEvOuter = radius - labelSize * 2.3f
        rInner = radius * 0.40f
        val n = maxOf(lanes, 1)
        laneW = (rEvOuter - rInner) / maxOf(n, 2)

        // Fond du cadran.
        fill.color = cFace
        canvas.drawCircle(cx, cy, radius, fill)

        // Anneau des événements, avec la nuit (21 h – 7 h) légèrement teintée.
        val trackW = rEvOuter - rInner
        val rTrack = rInner + trackW / 2
        oval.set(cx - rTrack, cy - rTrack, cx + rTrack, cy + rTrack)
        stroke.strokeWidth = trackW
        stroke.color = cTrack
        canvas.drawCircle(cx, cy, rTrack, stroke)
        stroke.color = cNight
        canvas.drawArc(oval, canvasAngle(21 * 60f), 150f, false, stroke)

        // Repères des heures dans l'anneau.
        stroke.strokeWidth = 1 * dp
        stroke.color = cGrid
        for (h in 0 until 24) {
            val (x1, y1) = point(h * 60f, rInner)
            val (x2, y2) = point(h * 60f, rEvOuter)
            canvas.drawLine(x1, y1, x2, y2, stroke)
        }

        drawDial(canvas, labelSize)
        drawEvents(canvas)
        drawNow(canvas)
        drawCenter(canvas)
    }

    private fun drawDial(canvas: Canvas, labelSize: Float) {
        val rTickOut = rEvOuter + labelSize * 0.55f
        val rLabel = rEvOuter + labelSize * 1.45f
        for (q in 0 until 96) {
            val m = q * 15f
            val major = q % 4 == 0
            if (compact && !major) continue
            val len = if (major) labelSize * 0.45f else labelSize * 0.2f
            stroke.strokeWidth = if (major) 1.6f * dp else 1f * dp
            stroke.color = if (major) cMuted else cGrid
            val (x1, y1) = point(m, rEvOuter + labelSize * 0.12f)
            val (x2, y2) = point(m, rEvOuter + labelSize * 0.12f + len)
            if (major || laneW > 0) canvas.drawLine(x1, y1, x2, y2, stroke)
        }
        for (h in 0 until 24) {
            val key = h % 6 == 0
            if (compact && h % 3 != 0) continue
            label.textSize = if (key) labelSize * 1.15f else labelSize * 0.9f
            label.typeface = if (key) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            label.color = if (key) cText else cMuted
            val (x, y) = point(h * 60f, if (key) rLabel + labelSize * 0.05f else rLabel)
            canvas.drawText(h.toString(), x, y - (label.ascent() + label.descent()) / 2, label)
        }
        // Petit trait au-dessus de l'anneau pour le séparer des heures.
        stroke.strokeWidth = 1 * dp
        stroke.color = cGrid
        canvas.drawCircle(cx, cy, rTickOut - labelSize * 0.45f, stroke)
    }

    private fun drawEvents(canvas: Canvas) {
        val gap = 2.5f * dp
        val now = nowMinutes
        for (p in placed) {
            val rOut = rEvOuter - p.lane * laneW
            val r = rOut - laneW / 2
            val w = laneW - gap
            val startA = canvasAngle(p.startMin.toFloat())
            var sweep = (p.endMin - p.startMin) / DayLogic.DAY_MIN.toFloat() * 360f
            val trim = if (sweep > 2f) 0.6f else 0f
            sweep = maxOf(sweep - trim, 0.8f)
            oval.set(cx - r, cy - r, cx + r, cy + r)

            val past = now != null && p.endMin <= now
            val dimmed = (selected != null && selected != p) || past
            stroke.strokeWidth = w
            stroke.color = p.event.color.withAlpha(if (dimmed) 0x70 else 0xFF)
            canvas.drawArc(oval, startA + trim / 2, sweep, false, stroke)

            if (selected == p) {
                stroke.strokeWidth = 2.5f * dp
                stroke.color = cText
                val ro = r + w / 2 + 1.5f * dp
                val ri = r - w / 2 - 1.5f * dp
                oval.set(cx - ro, cy - ro, cx + ro, cy + ro)
                canvas.drawArc(oval, startA + trim / 2, sweep, false, stroke)
                oval.set(cx - ri, cy - ri, cx + ri, cy + ri)
                canvas.drawArc(oval, startA + trim / 2, sweep, false, stroke)
            }
            drawArcTitle(canvas, p, r, w, startA + trim / 2, sweep, dimmed)
        }
    }

    /** Titre de l'événement écrit le long de son arc, s'il y a la place (jamais à l'envers). */
    private fun drawArcTitle(canvas: Canvas, p: Placed, r: Float, w: Float, startA: Float, sweep: Float, dimmed: Boolean) {
        arcText.textSize = min(w * 0.46f, 14f * resources.displayMetrics.scaledDensity)
        if (arcText.textSize < 8 * dp) return
        val arcLen = (Math.toRadians(sweep.toDouble()) * r).toFloat() - 10 * dp
        if (arcLen < arcText.textSize * 2) return
        val text = fit(p.event.title, arcLen) ?: return

        val bg = p.event.color
        arcText.color = (if (luminance(bg) > 0.6f) 0xFF1A1A1A.toInt() else Color.WHITE)
            .withAlpha(if (dimmed) 0xA0 else 0xFF)

        val mid = ((startA + sweep / 2) % 360f + 360f) % 360f
        // Moitié basse du cadran (angle du canevas entre 0° et 180°) : on écrit à rebours pour rester lisible.
        val bottom = mid in 0f..180f
        val metrics = arcText.fontMetrics
        val baselineShift = -(metrics.ascent + metrics.descent) / 2
        // Le texte se dessine à l'extérieur du chemin : on vise le milieu de l'anneau.
        val rPath = if (bottom) r + baselineShift else r - baselineShift
        oval.set(cx - rPath, cy - rPath, cx + rPath, cy + rPath)
        path.reset()
        if (bottom) path.addArc(oval, startA + sweep, -sweep) else path.addArc(oval, startA, sweep)
        val tw = arcText.measureText(text)
        val totalLen = (Math.toRadians(sweep.toDouble()) * rPath).toFloat()
        canvas.drawTextOnPath(text, path, (totalLen - tw) / 2, 0f, arcText)
    }

    /** Le titre, raccourci avec « … » pour tenir dans [maxW] pixels, ou null s'il ne reste presque rien. */
    private fun fit(title: String, maxW: Float): String? {
        if (arcText.measureText(title) <= maxW) return title
        val room = maxW - arcText.measureText("…")
        if (room <= 0f) return null
        val n = arcText.breakText(title, true, room, null)
        val cut = title.take(n).trimEnd()
        return if (cut.length < 2) null else "$cut…"
    }

    private fun drawNow(canvas: Canvas) {
        val m = nowMinutes ?: return
        val (x1, y1) = point(m, rInner)
        val (x2, y2) = point(m, radius - 2 * dp)
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeWidth = 6 * dp
        stroke.color = cFace
        canvas.drawLine(x1, y1, x2, y2, stroke)
        stroke.strokeWidth = 3 * dp
        stroke.color = cNow
        canvas.drawLine(x1, y1, x2, y2, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
        fill.color = cNow
        canvas.drawCircle(x2, y2, 5 * dp, fill)
        canvas.drawCircle(x1, y1, 4 * dp, fill)
    }

    private fun drawCenter(canvas: Canvas) {
        fill.color = cFace
        canvas.drawCircle(cx, cy, rInner - 1 * dp, fill)
        val maxW = (rInner * 1.55f).toInt()
        val sel = selected
        val blocks = mutableListOf<StaticLayout>()
        if (sel != null) {
            blocks += layout(sel.event.title, rInner * 0.17f, cText, true, maxW, 3)
            blocks += layout(DayLogic.rangeLabel(sel), rInner * 0.13f, sel.event.color.readableOn(cFace), true, maxW, 1)
            val extra = listOf(DayLogic.durationLabel(sel.endMin - sel.startMin), sel.event.location)
                .filter { it.isNotBlank() }.joinToString(" · ")
            blocks += layout(extra, rInner * 0.11f, cMuted, false, maxW, 2)
        } else {
            blocks += layout(centerTitle, rInner * 0.30f, cText, true, maxW, 1)
            blocks += layout(centerSubtitle, rInner * 0.115f, cMuted, false, maxW, 3)
        }
        val spacing = rInner * 0.05f
        val total = blocks.sumOf { it.height } + spacing * (blocks.size - 1)
        var y = cy - total / 2
        for (b in blocks) {
            canvas.save()
            canvas.translate(cx - maxW / 2f, y)
            b.draw(canvas)
            canvas.restore()
            y += b.height + spacing
        }
    }

    private fun layout(text: String, size: Float, color: Int, bold: Boolean, width: Int, maxLines: Int): StaticLayout {
        center.textSize = size
        center.color = color
        center.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return StaticLayout.Builder.obtain(text, 0, text.length, TextPaint(center), width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()
    }

    private fun luminance(c: Int) = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    /** La couleur, assombrie ou éclaircie si besoin pour rester lisible sur [bg]. */
    private fun Int.readableOn(bg: Int): Int {
        val lBg = luminance(bg)
        val l = luminance(this)
        if (abs(l - lBg) > 0.35f) return this
        val f = if (lBg > 0.5f) 0.6f else 1.5f
        return Color.rgb(
            (Color.red(this) * f).toInt().coerceIn(0, 255),
            (Color.green(this) * f).toInt().coerceIn(0, 255),
            (Color.blue(this) * f).toInt().coerceIn(0, 255),
        )
    }

    private fun Int.withAlpha(a: Int) = (this and 0x00FFFFFF) or (a shl 24)
}
