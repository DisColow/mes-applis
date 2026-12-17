package fr.mesapplis.relance

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Couleurs de l'appli : celles de l'aube, comme le point du matin. */
object Pal {
    const val BG = 0xFFF5F2F9.toInt()
    const val CARD = 0xFFFFFFFF.toInt()
    const val LINE = 0xFFEDE8F4.toInt()
    const val INK = 0xFF221C3A.toInt()
    const val MUTED = 0xFF7D7594.toInt()
    const val NIGHT = 0xFF241B4F.toInt()
    const val DAWN = 0xFF8E3A7E.toInt()
    const val SUNRISE = 0xFFF39A6B.toInt()
    const val ACCENT = 0xFF5B4BC4.toInt()
    const val ACCENT_SOFT = 0xFFECE9FB.toInt()
    const val RED = 0xFFD64545.toInt()
    const val RED_SOFT = 0xFFFCEBEB.toInt()
    const val BLUE = 0xFF4F5BD5.toInt()
    const val BLUE_SOFT = 0xFFEBEDFC.toInt()
    const val GREEN = 0xFF2E8B57.toInt()
    const val GREEN_SOFT = 0xFFE6F4EC.toInt()
    const val AMBER = 0xFFC77700.toInt()
    const val AMBER_SOFT = 0xFFFDF1DE.toInt()

    fun alpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)
}

/** Petits composants dessinés à la main (pas de bibliothèque d'interface). */
class Ui(val c: Context) {
    fun dp(v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun dpf(v: Float) = v * c.resources.displayMetrics.density

    val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val bold: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    val light: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

    fun text(s: CharSequence, size: Float, color: Int = Pal.INK, face: Typeface = Typeface.DEFAULT, lines: Int = 0) =
        TextView(c).apply {
            text = s
            textSize = size
            setTextColor(color)
            typeface = face
            includeFontPadding = false
            setLineSpacing(dpf(2f), 1f)
            if (lines > 0) { maxLines = lines; ellipsize = TextUtils.TruncateAt.END }
        }

    fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dpf(radius)
        if (stroke > 0) setStroke(dp(stroke), strokeColor)
    }

    fun gradient(vararg colors: Int, radius: Float = 0f, orientation: GradientDrawable.Orientation =
        GradientDrawable.Orientation.TL_BR) = GradientDrawable(orientation, colors).apply { cornerRadius = dpf(radius) }

    fun ripple(content: Drawable?, radius: Float, color: Int = 0x22000000) =
        RippleDrawable(ColorStateList.valueOf(color), content, rounded(Color.WHITE, radius))

    fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight)

    fun vbox(pad: Int = 0) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
    }

    fun hbox() = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun space(h: Int) = View(c).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }

    /** Carte blanche arrondie, avec un fin liseré pour la détacher du fond. */
    fun card(): LinearLayout = vbox().apply {
        background = rounded(Pal.CARD, 24f, 1, Pal.LINE)
        setPadding(dp(18), dp(16), dp(18), dp(16))
        elevation = dpf(1.5f)
        layoutParams = lp().apply { setMargins(dp(16), dp(14), dp(16), 0) }
    }

    /** En-tête de carte : pastille colorée, titre, sous-titre, et un élément optionnel à droite. */
    fun cardHeader(title: String, subtitle: String? = null, tint: Int = Pal.ACCENT, icon: IconView.Kind? = null,
                   trailing: View? = null): View {
        val row = hbox()
        if (icon != null) {
            val badge = IconView(c, icon, tint).apply { background = rounded(Pal.alpha(tint, 0x1F), 12f) }
            row.addView(badge, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(12) })
        }
        val col = vbox()
        col.addView(text(title, 17f, Pal.INK, bold))
        if (subtitle != null) col.addView(text(subtitle, 13f, Pal.MUTED).apply { setPadding(0, dp(3), 0, 0) })
        row.addView(col, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (trailing != null) row.addView(trailing)
        return row
    }

    enum class Style { FILLED, TONAL, OUTLINE, TEXT }

    /** Bouton en forme de pilule. */
    fun pill(label: String, color: Int = Pal.ACCENT, style: Style = Style.FILLED, big: Boolean = false,
             onClick: () -> Unit): TextView = text(label, if (big) 15f else 13.5f, face = medium).apply {
        gravity = Gravity.CENTER
        val (bg, fg) = when (style) {
            Style.FILLED -> rounded(color, 100f) to Color.WHITE
            Style.TONAL -> rounded(Pal.alpha(color, 0x1F), 100f) to color
            Style.OUTLINE -> rounded(Color.TRANSPARENT, 100f, 1, Pal.alpha(color, 0x66)) to color
            Style.TEXT -> null to color
        }
        setTextColor(fg)
        background = ripple(bg, 100f, if (style == Style.FILLED) 0x33FFFFFF else Pal.alpha(color, 0x33))
        val v = if (big) 13 else 9
        setPadding(dp(if (big) 22 else 16), dp(v), dp(if (big) 22 else 16), dp(v))
        isClickable = true
        setOnClickListener { onClick() }
    }

    /** Filtre sélectionnable. */
    fun chip(label: String, selected: Boolean, onClick: () -> Unit) = text(label, 13f, face = medium).apply {
        gravity = Gravity.CENTER
        setTextColor(if (selected) Color.WHITE else Pal.INK)
        background = ripple(if (selected) rounded(Pal.INK, 100f) else rounded(Pal.CARD, 100f, 1, Pal.LINE), 100f)
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setOnClickListener { onClick() }
    }

    fun chipRow(vararg chips: View) = HorizontalScrollView(c).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        val row = hbox()
        chips.forEach { row.addView(it, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) }) }
        addView(row)
    }

    fun divider() = View(c).apply {
        setBackgroundColor(Pal.LINE)
        layoutParams = lp(h = dp(1)).apply { setMargins(0, dp(4), 0, dp(4)) }
    }

    private fun clickableRow(row: View, onClick: (() -> Unit)?) {
        if (onClick == null) return
        row.background = ripple(null, 14f, Pal.alpha(Pal.ACCENT, 0x18))
        row.isClickable = true
        row.setOnClickListener { onClick() }
    }

    private fun labels(title: String, subtitle: String?): LinearLayout = vbox().apply {
        addView(text(title, 15f, Pal.INK, medium))
        if (subtitle != null) addView(text(subtitle, 12.5f, Pal.MUTED).apply { setPadding(0, dp(3), 0, 0) })
    }

    /** Ligne de réglage avec un interrupteur ; toute la ligne est cliquable. */
    fun switchRow(title: String, subtitle: String?, value: Boolean, onChange: (Boolean) -> Unit): View {
        val row = hbox().apply { setPadding(dp(4), dp(10), dp(2), dp(10)) }
        row.addView(labels(title, subtitle), lp(0, -2, 1f))
        val sw = Switch(c).apply {
            isChecked = value
            thumbTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Pal.ACCENT, 0xFFFAF9FC.toInt()))
            trackTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Pal.alpha(Pal.ACCENT, 0x80), 0xFFCFC8DA.toInt()))
            setOnCheckedChangeListener { _, on -> onChange(on) }
        }
        row.addView(sw, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12) })
        clickableRow(row) { sw.toggle() }
        return row
    }

    /** Ligne de réglage qui affiche une valeur et ouvre un choix. */
    fun valueRow(title: String, value: String, subtitle: String? = null, onClick: () -> Unit): View {
        val row = hbox().apply { setPadding(dp(4), dp(12), dp(4), dp(12)) }
        row.addView(labels(title, subtitle), lp(0, -2, 1f))
        row.addView(text(value, 14.5f, Pal.ACCENT, medium).apply { setPadding(dp(12), 0, dp(4), 0) })
        row.addView(IconView(c, IconView.Kind.CHEVRON, Pal.MUTED), LinearLayout.LayoutParams(dp(18), dp(18)))
        clickableRow(row, onClick)
        return row
    }

    /** Ligne d'information avec un état (✓ vert ou bouton d'action). */
    fun statusRow(title: String, subtitle: String?, ok: Boolean, action: String? = null, onClick: (() -> Unit)? = null): View {
        val row = hbox().apply { setPadding(dp(4), dp(10), dp(2), dp(10)) }
        row.addView(labels(title, subtitle), lp(0, -2, 1f))
        if (ok) row.addView(IconView(c, IconView.Kind.CHECK, Pal.GREEN).apply {
            background = rounded(Pal.GREEN_SOFT, 100f)
        }, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(12) })
        else if (action != null && onClick != null)
            row.addView(pill(action, Pal.ACCENT, Style.TONAL, onClick = onClick),
                LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12) })
        return row
    }

    /** Réglage numérique : « − valeur + ». */
    fun stepper(title: String, subtitle: String?, value: Int, min: Int, max: Int, format: (Int) -> String,
                onChange: (Int) -> Unit): View {
        val row = hbox().apply { setPadding(dp(4), dp(10), dp(2), dp(10)) }
        row.addView(labels(title, subtitle), lp(0, -2, 1f))
        var v = value
        val label = text(format(v), 14.5f, Pal.INK, medium).apply {
            gravity = Gravity.CENTER
            minWidth = dp(64)
        }
        fun btn(kind: IconView.Kind, delta: Int) = IconView(c, kind, Pal.ACCENT).apply {
            background = ripple(rounded(Pal.ACCENT_SOFT, 100f), 100f)
            isClickable = true
            setOnClickListener {
                val nv = (v + delta).coerceIn(min, max)
                if (nv != v) { v = nv; label.text = format(v); onChange(v) }
            }
        }
        row.addView(btn(IconView.Kind.MINUS, -1), LinearLayout.LayoutParams(dp(32), dp(32)))
        row.addView(label)
        row.addView(btn(IconView.Kind.PLUS, +1), LinearLayout.LayoutParams(dp(32), dp(32)))
        return row
    }

    /** Petit point de couleur. */
    fun dot(color: Int, size: Int = 8) = View(c).apply {
        background = rounded(color, 100f)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    fun fadeIn(v: View, fromY: Int = 10) {
        v.alpha = 0f
        v.translationY = dpf(fromY.toFloat())
        v.animate().alpha(1f).translationY(0f).setDuration(260).start()
    }

    /** Fait disparaître une ligne en douceur (fondu puis repli). */
    fun collapse(v: View, then: () -> Unit) {
        val h = v.height
        v.animate().alpha(0f).setDuration(180).withEndAction {
            if (h <= 0) { then(); return@withEndAction }
            ValueAnimator.ofInt(h, 0).apply {
                duration = 200
                addUpdateListener {
                    v.layoutParams = v.layoutParams.apply { height = it.animatedValue as Int }
                    v.requestLayout()
                }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) = then()
                })
                start()
            }
        }.start()
    }
}

/** Icônes simples dessinées au trait (rendu identique sur tous les téléphones). */
class IconView(ctx: Context, var kind: Kind, var color: Int) : View(ctx) {
    enum class Kind { SUN, GEAR, CHECK, CHEVRON, PLUS, MINUS, REFRESH, MORE, CALENDAR, BELL, CLOCK, MOON, LIST, SHIELD }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(cv: Canvas) {
        val s = min(width, height).toFloat()
        val u = s * 0.4f / 10f          // l'icône occupe ~40 % de la vue… centrée
        val cx = width / 2f
        val cy = height / 2f
        p.color = color
        p.strokeWidth = 1.9f * u
        p.style = Paint.Style.STROKE
        fun x(v: Float) = cx + v * u
        fun y(v: Float) = cy + v * u
        when (kind) {
            Kind.SUN -> {
                cv.drawCircle(cx, cy, 4.2f * u, p)
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4
                    cv.drawLine(x(7f * cos(a).toFloat()), y(7f * sin(a).toFloat()),
                        x(9.6f * cos(a).toFloat()), y(9.6f * sin(a).toFloat()), p)
                }
            }
            Kind.GEAR -> {
                cv.drawCircle(cx, cy, 3f * u, p)
                cv.drawCircle(cx, cy, 6.6f * u, p)
                p.strokeWidth = 2.6f * u
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4
                    cv.drawLine(x(6.8f * cos(a).toFloat()), y(6.8f * sin(a).toFloat()),
                        x(9.4f * cos(a).toFloat()), y(9.4f * sin(a).toFloat()), p)
                }
            }
            Kind.CHECK -> {
                p.strokeWidth = 2.4f * u
                cv.drawPath(Path().apply { moveTo(x(-6f), y(0.5f)); lineTo(x(-2f), y(4.5f)); lineTo(x(6.5f), y(-4.5f)) }, p)
            }
            Kind.CHEVRON -> cv.drawPath(Path().apply { moveTo(x(-2.5f), y(-6f)); lineTo(x(3.5f), y(0f)); lineTo(x(-2.5f), y(6f)) }, p)
            Kind.PLUS -> { cv.drawLine(x(-6f), cy, x(6f), cy, p); cv.drawLine(cx, y(-6f), cx, y(6f), p) }
            Kind.MINUS -> cv.drawLine(x(-6f), cy, x(6f), cy, p)
            Kind.REFRESH -> {
                cv.drawArc(RectF(x(-7f), y(-7f), x(7f), y(7f)), -60f, 300f, false, p)
                cv.drawPath(Path().apply { moveTo(x(1.5f), y(-9.5f)); lineTo(x(4.2f), y(-6.2f)); lineTo(x(0.3f), y(-4.2f)) }, p)
            }
            Kind.MORE -> {
                p.style = Paint.Style.FILL
                for (i in -1..1) cv.drawCircle(cx, y(i * 5.5f), 1.7f * u, p)
            }
            Kind.CALENDAR -> {
                cv.drawRoundRect(RectF(x(-8f), y(-6.5f), x(8f), y(8f)), 2.5f * u, 2.5f * u, p)
                cv.drawLine(x(-8f), y(-1.5f), x(8f), y(-1.5f), p)
                cv.drawLine(x(-4f), y(-9.5f), x(-4f), y(-5f), p)
                cv.drawLine(x(4f), y(-9.5f), x(4f), y(-5f), p)
            }
            Kind.BELL -> {
                cv.drawPath(Path().apply {
                    moveTo(x(-7f), y(5f)); lineTo(x(-5.5f), y(3f)); lineTo(x(-5.5f), y(-2f))
                    cubicTo(x(-5.5f), y(-9f), x(5.5f), y(-9f), x(5.5f), y(-2f))
                    lineTo(x(5.5f), y(3f)); lineTo(x(7f), y(5f)); close()
                }, p)
                cv.drawLine(x(-2f), y(8.5f), x(2f), y(8.5f), p)
            }
            Kind.CLOCK -> {
                cv.drawCircle(cx, cy, 8.5f * u, p)
                cv.drawPath(Path().apply { moveTo(cx, y(-5f)); lineTo(cx, cy); lineTo(x(3.5f), y(2.5f)) }, p)
            }
            Kind.MOON -> cv.drawPath(Path().apply {
                moveTo(x(2f), y(-8.5f))
                cubicTo(x(-9f), y(-8f), x(-9f), y(8.5f), x(2f), y(8.5f))
                cubicTo(x(8f), y(8.5f), x(8.5f), y(4f), x(8.5f), y(3f))
                cubicTo(x(1f), y(6f), x(-3f), y(-3f), x(2f), y(-8.5f))
            }, p)
            Kind.LIST -> for (i in -1..1) {
                cv.drawLine(x(-3f), y(i * 5f), x(8f), y(i * 5f), p)
                cv.drawPoint(x(-7f), y(i * 5f), p)
            }
            Kind.SHIELD -> {
                cv.drawPath(Path().apply {
                    moveTo(cx, y(-9f)); lineTo(x(7.5f), y(-6f)); lineTo(x(7f), y(1f))
                    cubicTo(x(6f), y(6f), x(2f), y(8f), cx, y(9.5f))
                    cubicTo(x(-2f), y(8f), x(-6f), y(6f), x(-7f), y(1f))
                    lineTo(x(-7.5f), y(-6f)); close()
                }, p)
                cv.drawPath(Path().apply { moveTo(x(-3.5f), y(0f)); lineTo(x(-0.8f), y(2.8f)); lineTo(x(4f), y(-2.5f)) }, p)
            }
        }
    }
}

/** Case ronde à cocher : se remplit avec une coche animée. */
class CheckCircle(ctx: Context, var color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private var progress = 0f
    var checked = false
        private set

    fun check(onDone: () -> Unit) {
        if (checked) return
        checked = true
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) = onDone()
            })
            start()
        }
    }

    /** Coché d'emblée, sans animation. */
    fun setChecked() { checked = true; progress = 1f; invalidate() }

    /** Décoche (annulation). */
    fun uncheck() { checked = false; progress = 0f; invalidate() }

    override fun onDraw(cv: Canvas) {
        val d = resources.displayMetrics.density
        val r = min(width, height) / 2f - 2 * d
        val cx = width / 2f
        val cy = height / 2f
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f * d
        p.color = Pal.alpha(color, 0x99)
        cv.drawCircle(cx, cy, r, p)
        if (progress > 0f) {
            p.style = Paint.Style.FILL
            p.color = color
            cv.drawCircle(cx, cy, r * progress, p)
            p.style = Paint.Style.STROKE
            p.color = Color.WHITE
            p.strokeWidth = 2.2f * d
            val k = r / 9f
            val path = Path().apply {
                moveTo(cx - 4.5f * k, cy + 0.3f * k)
                lineTo(cx - 1.4f * k, cy + 3.4f * k)
                lineTo(cx + 4.8f * k, cy - 3.6f * k)
            }
            if (progress > 0.4f) cv.drawPath(path, p)
        }
    }
}

/** Soleil levant avec son halo, pour les en-têtes. */
class SunView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        // Le halo s'éteint avant les bords de la vue (sinon il serait coupé en carré).
        val glow = height * 0.5f
        val r = height * 0.28f
        val cx = width - glow
        val cy = height * 0.5f
        paint.shader = RadialGradient(cx, cy, glow, intArrayOf(0x55FFD59E, 0x00FFD59E), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, glow, paint)
        paint.shader = RadialGradient(cx, cy, r, intArrayOf(0xFFFFE7B0.toInt(), 0xFFFFB86B.toInt()), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, paint)
    }
}

/** Croissant de lune avec son halo, pour le bilan du soir. */
class MoonView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
    }

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    override fun onDraw(c: Canvas) {
        val glow = height * 0.5f
        val r = height * 0.24f
        val cx = width - glow
        val cy = height * 0.5f
        paint.shader = RadialGradient(cx, cy, glow, intArrayOf(0x40C9D4FF, 0x00C9D4FF), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, glow, paint)
        val layer = c.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        paint.shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f,
            intArrayOf(0xFFFFFBEA.toInt(), 0xFFE8E2C8.toInt()), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, paint)
        c.drawCircle(cx + r * 0.55f, cy - r * 0.35f, r * 0.9f, cut)
        c.restoreToCount(layer)
        // Quelques étoiles.
        paint.shader = null
        paint.color = 0xCCFFFFFF.toInt()
        val d = resources.displayMetrics.density
        listOf(0.62f to 0.18f, 0.58f to 0.78f, 0.9f to 0.85f, 0.95f to 0.15f).forEach { (fx, fy) ->
            c.drawCircle(width * fx, height * fy, 1.6f * d, paint)
        }
    }
}
