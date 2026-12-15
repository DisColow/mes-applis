package fr.mesapplis.croix

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max

/** Couleurs et petits morceaux d'interface communs à tous les écrans. */
class Ui(val ctx: Context) {
    companion object {
        /** Bleu stylo bille : le symbole d'Impulsions. */
        const val INK = 0xFF2F5BEA.toInt()
        const val HELD = 0xFF2E9E6B.toInt()
        /** Orange plutôt que rouge : un dérapage n'est pas une faute grave, c'est une info. */
        const val SLIP = 0xFFE8833A.toInt()
        const val REPAIR = 0xFF8A5CF6.toInt()

        // Couleurs des étiquettes « Mon impulsion » / « Comment lutter », sur fond clair puis sur fond sombre.
        const val IMPULSE_LIGHT = 0xFFC2581F.toInt()
        const val FIGHT_LIGHT = 0xFF1E8A58.toInt()
        const val IMPULSE_DARK = 0xFFFFB38A.toInt()
        const val FIGHT_DARK = 0xFF7EE8B4.toInt()
        const val SKY_DARK = 0xFF9DB8FF.toInt()
        const val BOOST_LIGHT = 0xFF6D42E0.toInt()
        const val BOOST_DARK = 0xFFC4B2FF.toInt()
        /** Sarcelle du logo : les situations. */
        const val SITU_LIGHT = 0xFF0F7C80.toInt()
        const val SITU_DARK = 0xFF72DAD3.toInt()

        /** Typographie française : espace insécable avant « ? ! : ; » et dans les guillemets,
         *  pour qu'un « ? » ou un « » » ne se retrouve jamais seul en début de ligne. */
        fun fr(s: CharSequence): CharSequence {
            if (s !is String) return s
            return s.replace(Regex(" ([?!:;»])"), "\u00A0$1").replace("« ", "«\u00A0")
        }
    }

    val dp = ctx.resources.displayMetrics.density
    val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val bg = if (night) 0xFF14161B.toInt() else 0xFFF6F4EF.toInt()
    val card = if (night) 0xFF1F232B.toInt() else Color.WHITE
    val textC = if (night) 0xFFE8EAF0.toInt() else 0xFF1F2430.toInt()
    val muted = if (night) 0xFF9AA0AE.toInt() else 0xFF6B7280.toInt()
    val line = if (night) 0xFF2C313B.toInt() else 0xFFE7E4DC.toInt()
    val inkSoft = if (night) 0xFF243056.toInt() else 0xFFE6ECFD.toInt()

    fun px(v: Float) = (v * dp).toInt()

    /** Garde une marge pour les barres système (Android 15 dessine l'appli dessous ;
     *  avant Android 11, l'appli n'est jamais dessous et il n'y a rien à faire). */
    fun keepClearOfBars(v: View, withKeyboard: Boolean = false) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        v.setOnApplyWindowInsetsListener { view, insets ->
            var types = android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()
            if (withKeyboard) types = types or android.view.WindowInsets.Type.ime()
            val bars = insets.getInsets(types)
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    fun text(s: CharSequence, sp: Float = 15f, color: Int = textC, bold: Boolean = false) = TextView(ctx).apply {
        text = fr(s)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.12f)
    }

    fun rounded(color: Int, radiusDp: Float = 16f, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusDp * dp
        if (stroke != null) setStroke(px(1.5f), stroke)
    }

    fun ripple(color: Int, radiusDp: Float, stroke: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x33000000), rounded(color, radiusDp, stroke), null)

    fun card(padDp: Float = 16f) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        isBaselineAligned = false
        background = rounded(card, 20f)
        setPadding(px(padDp), px(padDp), px(padDp), px(padDp))
        elevation = if (night) 0f else 1.5f * dp
    }

    fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Float = 0f, bottom: Float = 0f, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = px(top); bottomMargin = px(bottom) }

    /** Bouton plein (couleur) ou en contour. */
    fun button(label: String, color: Int, filled: Boolean = true, sp: Float = 16f, onClick: () -> Unit) =
        text(label, sp, if (filled) Color.WHITE else color, bold = true).apply {
            gravity = Gravity.CENTER
            minHeight = px(52f)
            setPadding(px(16f), px(12f), px(16f), px(12f))
            background = if (filled) ripple(color, 16f) else ripple(Color.TRANSPARENT, 16f, color)
            isClickable = true
            setOnClickListener { onClick() }
        }

    /** Pastille à cocher (déclencheurs, jours…). */
    fun chip(label: String, on: Boolean, color: Int = INK, onToggle: (Boolean) -> Unit) = text(label, 14f).apply {
        var state = on
        fun paint() {
            background = if (state) rounded(color, 100f) else rounded(Color.TRANSPARENT, 100f, line)
            setTextColor(if (state) Color.WHITE else textC)
        }
        setPadding(px(14f), px(8f), px(14f), px(8f))
        paint()
        setOnClickListener { state = !state; paint(); onToggle(state) }
    }

    val impulseC get() = if (night) IMPULSE_DARK else IMPULSE_LIGHT
    val fightC get() = if (night) FIGHT_DARK else FIGHT_LIGHT
    val boostC get() = if (night) BOOST_DARK else BOOST_LIGHT
    val infoC get() = if (night) SKY_DARK else INK
    val situC get() = if (night) SITU_DARK else SITU_LIGHT

    /** Petite étiquette : une pastille de couleur et un mot en majuscules (« ● MON IMPULSION »). */
    fun label(s: String, accent: Int) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(View(ctx).apply { background = rounded(accent, 100f) }, LinearLayout.LayoutParams(px(8f), px(8f)))
        addView(text(s.uppercase(java.util.Locale.FRENCH), 12f, accent, bold = true).apply {
            letterSpacing = 0.1f
            setPadding(px(7f), 0, 0, 0)
        })
    }

    /** Une impulsion avec ses deux étiquettes : « Mon impulsion » puis « Comment lutter ». */
    fun impulseBlock(
        c: Croix, avoidSp: Float = 17f, insteadSp: Float = 15f, first: String = "Mon impulsion",
        textColor: Int = textC, insteadColor: Int = muted, impulseAccent: Int = impulseC, fightAccent: Int = fightC,
    ) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(first, impulseAccent))
        addView(text(c.avoid, avoidSp, textColor, bold = true), lp(top = 3f))
        addView(label("Comment lutter", fightAccent), lp(top = 10f))
        addView(text(c.instead, insteadSp, insteadColor), lp(top = 3f))
    }

    /** Le logo de l'appli (le cercle sarcelle : la main, la pousse et le bouton pause). */
    fun logo() = android.widget.ImageView(ctx).apply {
        setImageResource(R.drawable.logo)
        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        contentDescription = "Impulsions"
    }

    fun sectionTitle(s: String) = text(s.uppercase(), 12f, muted, bold = true).apply {
        letterSpacing = 0.08f
        setPadding(px(4f), px(20f), 0, px(8f))
    }

    /** Ligne de pastilles qui passe à la ligne toute seule. */
    fun flow(views: List<View>, gapDp: Float = 8f): View = FlowLayout(ctx, px(gapDp)).apply { views.forEach { addView(it) } }
}

/** Une mise en page simple « comme du texte » : les enfants passent à la ligne quand il n'y a plus de place. */
class FlowLayout(ctx: Context, private val gap: Int) : android.view.ViewGroup(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var x = 0; var y = 0; var rowH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            c.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED)
            if (x > 0 && x + c.measuredWidth > maxW) { x = 0; y += rowH + gap; rowH = 0 }
            x += c.measuredWidth + gap
            rowH = max(rowH, c.measuredHeight)
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), y + rowH + paddingTop + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l - paddingLeft - paddingRight
        var x = 0; var y = 0; var rowH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (x > 0 && x + c.measuredWidth > maxW) { x = 0; y += rowH + gap; rowH = 0 }
            c.layout(paddingLeft + x, paddingTop + y, paddingLeft + x + c.measuredWidth, paddingTop + y + c.measuredHeight)
            x += c.measuredWidth + gap
            rowH = max(rowH, c.measuredHeight)
        }
    }
}

/**
 * Le symbole d'Impulsions, tracé comme au stylo : une grande vague (l'envie qui monte, puis redescend)
 * au-dessus d'une petite vague calme. [rise] (0 → 1) règle la hauteur de la grande vague.
 */
object InkWave {
    private const val K = 0.3642f  // demi-sinusoïde approchée par une courbe de Bézier

    private fun wave(cx: Float, cy: Float, half: Float, y0: Float, amp: Float) = Path().apply {
        val x0 = -0.9f; val w = 1.8f / 3f
        moveTo(cx + x0 * half, cy + y0 * half)
        for (i in 0 until 3) {
            val xa = x0 + i * w; val xb = xa + w
            val peak = y0 + (if (i % 2 == 0) -1 else 1) * amp * 1.27f
            cubicTo(cx + (xa + w * K) * half, cy + peak * half, cx + (xb - w * K) * half, cy + peak * half, cx + xb * half, cy + y0 * half)
        }
    }

    fun draw(c: Canvas, cx: Float, cy: Float, size: Float, color: Int, rise: Float = 1f, strokeRatio: Float = 0.105f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = size * strokeRatio
        }
        val half = size / 2f
        c.drawPath(wave(cx, cy, half, -0.12f, 0.32f * (0.35f + 0.65f * rise)), p)
        c.drawPath(wave(cx, cy, half, 0.30f, 0.16f), p)
    }

    fun bitmap(sizePx: Int, color: Int, bg: Int? = null): android.graphics.Bitmap {
        val bmp = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (bg != null) c.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = bg })
        val inner = if (bg != null) sizePx * 0.62f else sizePx * 0.92f
        draw(c, sizePx / 2f, sizePx / 2f, inner, color)
        return bmp
    }
}

class InkWaveView(ctx: Context, var color: Int = Ui.INK, var circle: Int? = null) : View(ctx) {
    /** 0 → 1 : pour la respiration, la grande vague monte (inspire) puis redescend (souffle). */
    var scale = 1f
        set(v) { field = v; invalidate() }

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height).toFloat()
        val cx = width / 2f; val cy = height / 2f
        circle?.let { canvas.drawCircle(cx, cy, s / 2f * (0.85f + 0.15f * scale), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = it }) }
        InkWave.draw(canvas, cx, cy, s * (if (circle != null) 0.62f else 0.92f), color, rise = scale)
    }
}

/**
 * Petits graphiques du carnet.
 *  - jours : deux barres par jour (tenu bon / dérapé) ;
 *  - heures : dérapages selon l'heure de la journée.
 */
class ChartView(ctx: Context, private val ui: Ui) : View(ctx) {
    var days: List<Stats.Day> = emptyList()
        set(v) { field = v; hours = null; invalidate() }
    var hours: IntArray? = null
        set(v) { field = v; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * ui.dp
        color = ui.muted
    }

    override fun onMeasure(w: Int, h: Int) =
        setMeasuredDimension(MeasureSpec.getSize(w), ui.px(if (hours != null) 110f else 150f))

    override fun onDraw(c: Canvas) {
        val hrs = hours
        if (hrs != null) drawHours(c, hrs) else drawDays(c)
    }

    private fun drawDays(c: Canvas) {
        if (days.isEmpty()) return
        val labelH = 20f * ui.dp
        val top = 16f * ui.dp
        val base = height - labelH
        val maxV = max(1, days.maxOf { max(it.held, it.slips) })
        val slot = width.toFloat() / days.size
        val bw = minOf(slot * 0.28f, 14f * ui.dp)
        val names = listOf("L", "M", "M", "J", "V", "S", "D")
        p.color = ui.line
        c.drawRect(0f, base, width.toFloat(), base + ui.dp, p)
        days.forEachIndexed { i, d ->
            val cx = slot * i + slot / 2
            fun bar(x: Float, v: Int, col: Int) {
                if (v == 0) return
                val h = (base - top) * v / maxV
                p.color = col
                c.drawRoundRect(RectF(x - bw / 2, base - h, x + bw / 2, base), bw / 2, bw / 2, p)
                tp.color = col
                c.drawText(v.toString(), x, base - h - 4 * ui.dp, tp)
            }
            bar(cx - bw * 0.62f, d.held, Ui.HELD)
            bar(cx + bw * 0.62f, d.slips, Ui.SLIP)
            tp.color = ui.muted
            c.drawText(names[d.date.dayOfWeek.value - 1], cx, height - 4 * ui.dp, tp)
        }
    }

    private fun drawHours(c: Canvas, h: IntArray) {
        val labelH = 18f * ui.dp
        val base = height - labelH
        val top = 6f * ui.dp
        val maxV = max(1, h.max())
        val slot = width / 24f
        p.color = ui.line
        c.drawRect(0f, base, width.toFloat(), base + ui.dp, p)
        for (i in 0 until 24) {
            val v = h[i]
            if (v > 0) {
                val bh = (base - top) * v / maxV
                p.color = Ui.SLIP
                p.alpha = (110 + 145 * v / maxV)
                c.drawRoundRect(RectF(i * slot + slot * 0.15f, base - bh, (i + 1) * slot - slot * 0.15f, base), 3 * ui.dp, 3 * ui.dp, p)
                p.alpha = 255
            }
            if (i % 6 == 0) {
                tp.color = ui.muted
                c.drawText("${i}h", i * slot + slot / 2, height - 3 * ui.dp, tp)
            }
        }
    }
}
