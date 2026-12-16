package com.discolow.bouclier.ui

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.discolow.bouclier.data.agree
import kotlin.math.roundToInt

/** Couleurs de l'appli (clair / sombre) : nuit indigo, violet, et corail pour l'urgence. */
class Palette(val dark: Boolean) {
    val bg = if (dark) 0xFF0C0E1F.toInt() else 0xFFF6F5FC.toInt()
    val surface = if (dark) 0xFF161935.toInt() else 0xFFFFFFFF.toInt()
    val soft = if (dark) 0xFF1E2244.toInt() else 0xFFEFEDFA.toInt()
    val outline = if (dark) 0xFF2A2F59.toInt() else 0xFFE3E0F3.toInt()
    val text = if (dark) 0xFFEEEFFF.toInt() else 0xFF17152E.toInt()
    val muted = if (dark) 0xFFA4A8CF.toInt() else 0xFF625F7E.toInt()
    val primary = if (dark) 0xFFA99BFF.toInt() else 0xFF5A48D8.toInt()
    val coral = if (dark) 0xFFFF8A73.toInt() else 0xFFE24B4B.toInt()
    val warn = if (dark) 0xFFFFC069.toInt() else 0xFFB45309.toInt()
    val green = if (dark) 0xFF6EE7B7.toInt() else 0xFF047857.toInt()

    companion object {
        val BRAND = intArrayOf(0xFF4338CA.toInt(), 0xFF8B5CF6.toInt())
        val URGENT = intArrayOf(0xFFFF4D6D.toInt(), 0xFFFF8E53.toInt())
        val LEARN = intArrayOf(0xFF06B6D4.toInt(), 0xFF3B82F6.toInt())
        val REPLY = intArrayOf(0xFF8B5CF6.toInt(), 0xFFEC4899.toInt())
        val RIGHTS = intArrayOf(0xFF475569.toInt(), 0xFF1D4ED8.toInt())
        val SOCIAL = intArrayOf(0xFFEC4899.toInt(), 0xFFF59E0B.toInt())
        val LOVE = intArrayOf(0xFFF43F5E.toInt(), 0xFFC026D3.toInt())
        val FLIRT = intArrayOf(0xFFFB7185.toInt(), 0xFFF59E0B.toInt())
        val APPROACH = intArrayOf(0xFFA855F7.toInt(), 0xFFEC4899.toInt())
        val ATTITUDE = intArrayOf(0xFF14B8A6.toInt(), 0xFF8B5CF6.toInt())
        val DATING = intArrayOf(0xFF6366F1.toInt(), 0xFFEC4899.toInt())
        val TRAIN = intArrayOf(0xFF10B981.toInt(), 0xFF0EA5E9.toInt())
        val JOURNAL = intArrayOf(0xFF64748B.toInt(), 0xFF6366F1.toInt())
        val STAR = intArrayOf(0xFFFBBF24.toInt(), 0xFFF97316.toInt())

        /** [theme] : 0 = comme le téléphone, 1 = clair, 2 = sombre. */
        fun of(ctx: Context, theme: Int) = Palette(
            when (theme) {
                1 -> false
                2 -> true
                else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            },
        )
    }
}

/** Petits constructeurs de vues stylées (sans bibliothèque). [gender] règle les accords « prêt{e} ». */
class Ui(val ctx: Context, val c: Palette, val gender: Int) {

    fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), ctx.resources.displayMetrics).roundToInt()
    fun dpf(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    fun g(t: String) = agree(t, gender)

    fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        strokeColor?.let { setStroke(dp(1), it) }
    }

    fun gradient(colors: IntArray, radiusDp: Int, orientation: GradientDrawable.Orientation = GradientDrawable.Orientation.TL_BR) =
        GradientDrawable(orientation, colors).apply { cornerRadius = dp(radiusDp).toFloat() }

    fun ripple(bg: android.graphics.drawable.Drawable, light: Boolean = false) =
        RippleDrawable(ColorStateList.valueOf(if (light) 0x40FFFFFF else (c.primary and 0x00FFFFFF) or 0x26000000), bg, null)

    fun vertical(block: LinearLayout.() -> Unit = {}) = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; block() }
    fun horizontal(block: LinearLayout.() -> Unit = {}) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false; block()
    }

    fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, top: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }

    fun text(t: CharSequence, size: Float = 15f, color: Int = c.text, bold: Boolean = false, heavy: Boolean = false) = TextView(ctx).apply {
        text = if (t is String) g(t) else t
        textSize = size
        setTextColor(color)
        if (heavy) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        else if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setLineSpacing(0f, 1.2f)
    }

    fun muted(t: CharSequence, size: Float = 13.5f) = text(t, size, c.muted)

    /** Petit libellé en capitales espacées. */
    fun overline(t: String, color: Int = c.primary) = text(g(t).uppercase(), 11.5f, color, bold = true).apply { letterSpacing = 0.1f }

    /**
     * Une page qui défile : barre du haut (← retour, titre), puis le contenu.
     * [onBack] null = pas de flèche (écran d'accueil).
     */
    fun page(title: String?, kicker: String? = null, onBack: (() -> Unit)?, block: LinearLayout.() -> Unit): View {
        val content = vertical { setPadding(dp(20), dp(8), dp(20), dp(40)) }
        if (title != null || onBack != null) {
            val bar = horizontal { setPadding(0, dp(8), 0, dp(4)) }
            if (onBack != null) {
                bar.addView(text("←", 24f, c.text).apply {
                    setPadding(dp(4), dp(2), dp(16), dp(6))
                    contentDescription = "Retour"
                    setOnClickListener { onBack() }
                })
            }
            val titles = vertical()
            kicker?.let { titles.addView(overline(it)) }
            title?.let { titles.addView(text(it, 23f, heavy = true)) }
            bar.addView(titles, lp(0, weight = 1f))
            content.addView(bar)
        }
        content.block()
        return ScrollView(ctx).apply {
            isFillViewport = true
            setBackgroundColor(c.bg)
            addView(content)
        }
    }

    /** Carte arrondie ; renvoie le conteneur du contenu. */
    fun card(parent: LinearLayout, title: String? = null, subtitle: String? = null, top: Int = 14): LinearLayout {
        val card = vertical {
            background = rounded(c.surface, 24, c.outline)
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        title?.let { card.addView(text(it, 17f, bold = true)) }
        subtitle?.let { card.addView(muted(it), lp(top = 2)) }
        val body = vertical()
        card.addView(body, lp(top = if (title == null && subtitle == null) 0 else 8))
        parent.addView(card, lp(top = top))
        return body
    }

    fun para(parent: LinearLayout, t: CharSequence, top: Int = 10, size: Float = 15.5f) {
        parent.addView(text(t, size), lp(top = top))
    }

    /** Bouton plein, en dégradé. */
    fun primaryButton(t: String, colors: IntArray = Palette.BRAND, onClick: () -> Unit) = text(t, 15.5f, Color.WHITE, heavy = true).apply {
        gravity = Gravity.CENTER
        background = ripple(gradient(colors, 28, GradientDrawable.Orientation.LEFT_RIGHT), light = true)
        setPadding(dp(18), dp(15), dp(18), dp(15))
        elevation = dpf(3f)
        setOnClickListener { onClick() }
    }

    /** Bouton discret (contour). */
    fun secondaryButton(t: String, color: Int = c.primary, onClick: () -> Unit) = text(t, 15f, color, bold = true).apply {
        gravity = Gravity.CENTER
        background = ripple(rounded(c.surface, 28, (color and 0x00FFFFFF) or 0x66000000))
        setPadding(dp(16), dp(13), dp(16), dp(13))
        setOnClickListener { onClick() }
    }

    fun addButton(parent: LinearLayout, v: View, top: Int = 12) = parent.addView(v, lp(top = top))

    /** Champ de texte libre. */
    fun field(hint: String, value: String, lines: Int = 1, onChange: (String) -> Unit) = EditText(ctx).apply {
        setText(value)
        this.hint = g(hint)
        textSize = 15.5f
        setTextColor(c.text)
        setHintTextColor((c.muted and 0x00FFFFFF) or 0xAA000000.toInt())
        background = rounded(c.surface, 16, c.outline)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            (if (lines > 1) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
        if (lines > 1) { minLines = lines; gravity = Gravity.TOP or Gravity.START }
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun afterTextChanged(s: Editable?) = onChange(s?.toString() ?: "")
        })
    }

    private fun chipView(t: String) = text(t, 14f, c.text, bold = true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(14), dp(9), dp(14), dp(9))
    }

    private fun paintChip(tv: TextView, on: Boolean, colors: IntArray) {
        tv.setTextColor(if (on) Color.WHITE else c.text)
        tv.background = if (on) gradient(colors, 20, GradientDrawable.Orientation.LEFT_RIGHT) else rounded(c.soft, 20, c.outline)
    }

    /** Pastilles à choix unique, qui passent à la ligne. */
    fun <T> chips(options: List<Pair<T, String>>, value: T?, colors: IntArray = Palette.BRAND, onChange: (T) -> Unit): View {
        val flow = FlowLayout(ctx, dp(8))
        val views = ArrayList<Pair<T, TextView>>()
        for ((v, t) in options) {
            val tv = chipView(t)
            tv.setOnClickListener { views.forEach { (k, x) -> paintChip(x, k == v, colors) }; onChange(v) }
            views.add(v to tv)
            flow.addView(tv)
        }
        views.forEach { (k, x) -> paintChip(x, k == value, colors) }
        return flow
    }

    /** Échelle de [min] à [max] (une pastille par valeur). */
    fun scale(min: Int, max: Int, value: Int, lowLabel: String, highLabel: String, onChange: (Int) -> Unit): View {
        val box = vertical()
        val row = horizontal()
        val views = ArrayList<TextView>()
        fun paint(sel: Int) = views.forEachIndexed { i, tv ->
            val on = min + i == sel
            tv.setTextColor(if (on) Color.WHITE else c.text)
            tv.background = if (on) gradient(Palette.BRAND, 10) else rounded(c.soft, 10, c.outline)
        }
        for (v in min..max) {
            val tv = text("$v", 13.5f, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { paint(v); onChange(v) }
            }
            views.add(tv)
            row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = if (v < max) dp(3) else 0 })
        }
        paint(value)
        box.addView(row)
        val ends = horizontal()
        ends.addView(muted(lowLabel, 12f), lp(0, weight = 1f))
        ends.addView(muted(highLabel, 12f).apply { gravity = Gravity.END }, lp(0, weight = 1f))
        box.addView(ends, lp(top = 4))
        return box
    }

    /** Encadré : conseil (violet) ou important (corail). */
    fun notice(parent: LinearLayout, t: CharSequence, important: Boolean = false, top: Int = 14) {
        val color = if (important) c.coral else c.primary
        val box = horizontal {
            gravity = Gravity.TOP
            background = rounded((color and 0x00FFFFFF) or (if (c.dark) 0x22000000 else 0x14000000), 18, (color and 0x00FFFFFF) or 0x44000000)
            setPadding(dp(14), dp(13), dp(16), dp(13))
        }
        box.addView(View(ctx).apply { background = rounded(color, 3) }, LinearLayout.LayoutParams(dp(4), ViewGroup.LayoutParams.MATCH_PARENT).apply { rightMargin = dp(12) })
        box.addView(text(t, 14.5f), lp(0, weight = 1f))
        parent.addView(box, lp(top = top))
    }

    /** Petit titre de section. */
    fun section(parent: LinearLayout, t: String, top: Int = 26) {
        parent.addView(overline(t, c.muted), lp(top = top))
    }

    /** Une ligne de liste (icône, titre, sous-titre, chevron), dans une carte. */
    fun row(icon: View?, title: String, subtitle: String?, trailing: String = "›", onClick: () -> Unit): View {
        val r = horizontal {
            background = ripple(rounded(c.surface, 22, c.outline))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setOnClickListener { onClick() }
        }
        icon?.let { r.addView(it, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(14) }) }
        val t = vertical()
        t.addView(text(title, 16f, bold = true))
        subtitle?.let { t.addView(muted(it, 13.5f), lp(top = 2)) }
        r.addView(t, lp(0, weight = 1f))
        r.addView(text(trailing, 22f, c.muted).apply { setPadding(dp(10), 0, dp(2), 0) })
        return r
    }
}

/** Range ses enfants sur des lignes, en passant à la ligne quand il n'y a plus de place. */
class FlowLayout(ctx: Context, private val gap: Int) : ViewGroup(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec).let { if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) Int.MAX_VALUE else it }
        var x = 0; var y = 0; var lineH = 0; var widest = 0
        for (i in 0 until childCount) {
            val ch = getChildAt(i)
            ch.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            if (x > 0 && x + ch.measuredWidth > maxW) { x = 0; y += lineH + gap; lineH = 0 }
            x += ch.measuredWidth + gap
            widest = maxOf(widest, x - gap)
            lineH = maxOf(lineH, ch.measuredHeight)
        }
        val w = if (maxW == Int.MAX_VALUE) widest else maxW
        setMeasuredDimension(w, y + lineH)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l
        var x = 0; var y = 0; var lineH = 0
        for (i in 0 until childCount) {
            val ch = getChildAt(i)
            if (x > 0 && x + ch.measuredWidth > maxW) { x = 0; y += lineH + gap; lineH = 0 }
            ch.layout(x, y, x + ch.measuredWidth, y + ch.measuredHeight)
            x += ch.measuredWidth + gap
            lineH = maxOf(lineH, ch.measuredHeight)
        }
    }
}
