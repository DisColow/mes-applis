package com.discolow.elan.ui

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
import android.widget.Switch
import android.widget.TextView
import kotlin.math.roundToInt

/** Couleurs de l'appli (clair / sombre), autour du dégradé lever de soleil du logo : orange → corail → violet. */
class Palette(val dark: Boolean) {
    val bg = if (dark) 0xFF15111C.toInt() else 0xFFFFF8F3.toInt()
    val surface = if (dark) 0xFF201A2A.toInt() else 0xFFFFFFFF.toInt()
    val text = if (dark) 0xFFF4EEF8.toInt() else 0xFF2A1F2D.toInt()
    val muted = if (dark) 0xFFB1A5BD.toInt() else 0xFF7A6B78.toInt()
    val outline = if (dark) 0xFF342B40.toInt() else 0xFFF1E3DA.toInt()
    val primary = if (dark) 0xFFFF8F80.toInt() else 0xFFD9483E.toInt()
    val violet = if (dark) 0xFFB79BFF.toInt() else 0xFF7046E0.toInt()
    val warn = if (dark) 0xFFFFC46B.toInt() else 0xFFB45309.toInt()
    val danger = if (dark) 0xFFFF8A80.toInt() else 0xFFC62828.toInt()
    val green = if (dark) 0xFF7FD8A0.toInt() else 0xFF22863A.toInt()
    val soft = if (dark) 0xFF2A2236.toInt() else 0xFFFDEEE6.toInt()

    companion object {
        val BRAND = intArrayOf(0xFFFF9A3C.toInt(), 0xFFF0645A.toInt(), 0xFF8B5CF6.toInt())
        fun of(ctx: Context) = Palette(
            (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
        )
    }
}

/** Petits constructeurs de vues stylées (sans bibliothèque). */
class Ui(val ctx: Context, val c: Palette) {

    fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), ctx.resources.displayMetrics).roundToInt()

    fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        strokeColor?.let { setStroke(dp(1), it) }
    }

    fun brand(radiusDp: Int) = GradientDrawable(GradientDrawable.Orientation.BL_TR, Palette.BRAND).apply { cornerRadius = dp(radiusDp).toFloat() }

    fun vertical(block: LinearLayout.() -> Unit = {}) = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; block() }
    fun horizontal(block: LinearLayout.() -> Unit = {}) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; block()
    }

    fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, top: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }

    fun text(t: CharSequence, size: Float = 15f, color: Int = c.text, bold: Boolean = false) = TextView(ctx).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setLineSpacing(0f, 1.18f)
    }

    fun muted(t: CharSequence, size: Float = 13.5f) = text(t, size, c.muted)

    /**
     * Une page qui défile : barre du haut (← retour, titre, étape éventuelle), puis le contenu.
     * [onBack] null = pas de flèche (écran d'accueil).
     */
    fun page(title: String, step: String? = null, onBack: (() -> Unit)?, block: LinearLayout.() -> Unit): View {
        val content = vertical { setPadding(dp(18), dp(10), dp(18), dp(36)) }
        val bar = horizontal { setPadding(0, dp(8), 0, dp(6)) }
        if (onBack != null) {
            bar.addView(text("←", 24f, c.text).apply {
                setPadding(dp(4), dp(2), dp(14), dp(6))
                contentDescription = "Retour"
                setOnClickListener { onBack() }
            })
        }
        val titles = vertical()
        step?.let { titles.addView(text(it.uppercase(), 11.5f, c.primary, bold = true).apply { letterSpacing = 0.08f }) }
        titles.addView(text(title, if (onBack == null) 28f else 21f, bold = true))
        bar.addView(titles, lp(0, weight = 1f))
        content.addView(bar)
        content.block()
        return ScrollView(ctx).apply {
            isFillViewport = true
            setBackgroundColor(c.bg)
            addView(content)
        }
    }

    /** Carte arrondie avec un titre ; renvoie le conteneur du contenu. */
    fun card(parent: LinearLayout, title: String? = null, subtitle: String? = null, tint: Int? = null): LinearLayout {
        val card = vertical {
            background = rounded(tint ?: c.surface, 22, c.outline)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        title?.let { card.addView(text(it, 17f, bold = true)) }
        subtitle?.let { card.addView(muted(it), lp(top = 2)) }
        val body = vertical()
        card.addView(body, lp(top = if (title == null && subtitle == null) 0 else 8))
        parent.addView(card, lp(top = 14))
        return body
    }

    /** Paragraphe d'explication. */
    fun para(parent: LinearLayout, t: CharSequence, top: Int = 10, size: Float = 15f) {
        parent.addView(text(t, size), lp(top = top))
    }

    /** Bouton plein, au dégradé du logo. */
    fun primaryButton(t: String, onClick: () -> Unit) = text(t, 15.5f, Color.WHITE, bold = true).apply {
        gravity = Gravity.CENTER
        background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), brand(26), null)
        setPadding(dp(18), dp(14), dp(18), dp(14))
        setOnClickListener { onClick() }
    }

    /** Bouton discret (contour). */
    fun secondaryButton(t: String, color: Int = c.primary, onClick: () -> Unit) = text(t, 15f, color, bold = true).apply {
        gravity = Gravity.CENTER
        background = RippleDrawable(ColorStateList.valueOf((color and 0x00FFFFFF) or 0x33000000), rounded(c.surface, 26, (color and 0x00FFFFFF) or 0x66000000), null)
        setPadding(dp(18), dp(13), dp(18), dp(13))
        setOnClickListener { onClick() }
    }

    fun addButton(parent: LinearLayout, v: View, top: Int = 12) = parent.addView(v, lp(top = top))

    /** Champ de texte libre. */
    fun field(hint: String, value: String, lines: Int = 1, onChange: (String) -> Unit) = EditText(ctx).apply {
        setText(value)
        this.hint = hint
        textSize = 15.5f
        setTextColor(c.text)
        setHintTextColor(c.muted)
        background = rounded(c.surface, 14, c.outline)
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
        setPadding(dp(14), dp(8), dp(14), dp(8))
    }

    private fun paintChip(tv: TextView, on: Boolean) {
        tv.setTextColor(if (on) Color.WHITE else c.text)
        tv.background = if (on) brand(18) else rounded(c.soft, 18, c.outline)
    }

    /** Pastilles à choix multiple, qui passent à la ligne. */
    fun chipsMulti(options: List<String>, selected: MutableCollection<String>, onChange: () -> Unit = {}): View {
        val flow = FlowLayout(ctx, dp(8))
        for (o in options) {
            val tv = chipView(o)
            paintChip(tv, o in selected)
            tv.setOnClickListener {
                if (o in selected) selected.remove(o) else selected.add(o)
                paintChip(tv, o in selected)
                onChange()
            }
            flow.addView(tv)
        }
        return flow
    }

    /** Pastilles à choix unique, qui passent à la ligne. */
    fun chipsSingle(options: List<String>, value: String?, onChange: (String) -> Unit): View {
        val flow = FlowLayout(ctx, dp(8))
        val views = ArrayList<Pair<String, TextView>>()
        for (o in options) {
            val tv = chipView(o)
            tv.setOnClickListener { views.forEach { (k, v) -> paintChip(v, k == o) }; onChange(o) }
            views.add(o to tv)
            flow.addView(tv)
        }
        views.forEach { (k, v) -> paintChip(v, k == value) }
        return flow
    }

    /** Échelle de [min] à [max] (une pastille par valeur), avec un libellé qui décrit la valeur choisie. */
    fun scale(min: Int, max: Int, value: Int, lowLabel: String, highLabel: String, describe: (Int) -> String, onChange: (Int) -> Unit): View {
        val box = vertical()
        val row = horizontal()
        val label = muted(if (value in min..max) "$value — ${describe(value)}" else "Touchez un nombre", 14f).apply { gravity = Gravity.CENTER }
        val views = ArrayList<TextView>()
        fun paint(sel: Int) = views.forEachIndexed { i, tv ->
            val on = min + i == sel
            tv.setTextColor(if (on) Color.WHITE else c.text)
            tv.background = if (on) brand(10) else rounded(c.soft, 10, c.outline)
        }
        for (v in min..max) {
            val tv = text("$v", if (max - min > 8) 14f else 16f, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(11), 0, dp(11))
                setOnClickListener { paint(v); label.text = "$v — ${describe(v)}"; onChange(v) }
            }
            views.add(tv)
            row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = if (v < max) dp(if (max - min > 8) 3 else 6) else 0
            })
        }
        paint(value)
        box.addView(row)
        val ends = horizontal()
        ends.addView(muted(lowLabel, 12f), lp(0, weight = 1f))
        ends.addView(muted(highLabel, 12f).apply { gravity = Gravity.END }, lp(0, weight = 1f))
        box.addView(ends, lp(top = 4))
        box.addView(label, lp(top = 6))
        return box
    }

    /** Choix parmi quelques valeurs (pastilles sur une ligne), avec libellé au-dessus. */
    fun <T> choices(label: String, help: String?, options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit): View {
        val box = vertical { setPadding(0, dp(8), 0, dp(6)) }
        box.addView(text(label, 15f, bold = true))
        help?.let { box.addView(muted(it, 13f)) }
        val flow = FlowLayout(ctx, dp(8))
        val views = ArrayList<Pair<T, TextView>>()
        for ((v, t) in options) {
            val tv = chipView(t)
            tv.setOnClickListener { views.forEach { (k, x) -> paintChip(x, k == v) }; onChange(v) }
            views.add(v to tv)
            flow.addView(tv)
        }
        views.forEach { (k, x) -> paintChip(x, k == value) }
        box.addView(flow, lp(top = 8))
        return box
    }

    /** Ligne : libellé (+ aide) à gauche, interrupteur à droite. */
    @Suppress("DEPRECATION")
    fun switchRow(label: String, help: String?, value: Boolean, onChange: (Boolean) -> Unit): View {
        val row = horizontal { setPadding(0, dp(8), 0, dp(8)) }
        val texts = vertical()
        texts.addView(text(label, 15f, bold = true))
        help?.let { texts.addView(muted(it, 13f)) }
        row.addView(texts, lp(0, weight = 1f))
        val sw = Switch(ctx).apply {
            isChecked = value
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(c.primary, if (c.dark) 0xFF8E9AA0.toInt() else Color.WHITE))
            trackTintList = ColorStateList(states, intArrayOf((c.primary and 0x00FFFFFF) or 0x66000000, c.outline))
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        row.addView(sw)
        row.setOnClickListener { sw.toggle() }
        return row
    }

    /** Encadré d'avertissement / de conseil. */
    fun notice(parent: LinearLayout, t: CharSequence, color: Int = c.warn, top: Int = 12) {
        val tv = text(t, 14f, c.text).apply {
            background = rounded((color and 0x00FFFFFF) or 0x1F000000, 14, (color and 0x00FFFFFF) or 0x55000000)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        parent.addView(tv, lp(top = top))
    }

    /** Petit titre de section. */
    fun label(parent: LinearLayout, t: String, help: String? = null, top: Int = 18) {
        parent.addView(text(t, 15.5f, bold = true), lp(top = top))
        help?.let { parent.addView(muted(it), lp(top = 2)) }
    }
    /** Grand bandeau au dégradé du logo. */
    fun hero(parent: LinearLayout, top: Int = 6, block: LinearLayout.() -> Unit): LinearLayout {
        val box = vertical {
            background = brand(26)
            setPadding(dp(20), dp(18), dp(20), dp(20))
            block()
        }
        parent.addView(box, lp(top = top))
        return box
    }

    /** Petite étiquette arrondie. */
    fun pill(t: String, color: Int, filled: Boolean = false) = text(t, 12f, if (filled) Color.WHITE else color, bold = true).apply {
        background = if (filled) rounded(color, 12) else rounded((color and 0x00FFFFFF) or 0x22000000, 12)
        setPadding(dp(10), dp(4), dp(10), dp(4))
    }

    /** Tuile d'outil (icône, titre, sous-titre), pour la grille de l'accueil. */
    fun tile(icon: Icon, title: String, sub: String, onClick: () -> Unit): View = vertical {
        background = RippleDrawable(ColorStateList.valueOf((c.primary and 0x00FFFFFF) or 0x22000000), rounded(c.surface, 22, c.outline), null)
        setPadding(dp(14), dp(14), dp(14), dp(14))
        addView(IconView(ctx, icon, c), LinearLayout.LayoutParams(dp(40), dp(40)))
        addView(text(title, 15f, bold = true), lp(top = 10))
        addView(muted(sub, 12.5f), lp(top = 1))
        setOnClickListener { onClick() }
    }

    /** Grille de deux colonnes. */
    fun grid(parent: LinearLayout, items: List<View>, top: Int = 12) {
        items.chunked(2).forEachIndexed { i, pair ->
            val row = horizontal { gravity = Gravity.TOP }
            pair.forEachIndexed { j, v ->
                row.addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (j == 0) rightMargin = dp(6) else leftMargin = dp(6) })
            }
            if (pair.size == 1) row.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f).apply { leftMargin = dp(6) })
            parent.addView(row, lp(top = if (i == 0) top else 12))
        }
    }

    /** Ligne cliquable d'une liste (titre, détail, étiquette à droite). */
    fun row(parent: LinearLayout, title: CharSequence, detail: CharSequence?, tag: View? = null, top: Int = 10, onClick: (() -> Unit)?): LinearLayout {
        val r = horizontal {
            background = if (onClick != null) RippleDrawable(ColorStateList.valueOf((c.primary and 0x00FFFFFF) or 0x22000000), rounded(c.surface, 18, c.outline), null)
            else rounded(c.surface, 18, c.outline)
            setPadding(dp(16), dp(13), dp(14), dp(13))
            onClick?.let { f -> setOnClickListener { f() } }
        }
        val texts = vertical()
        texts.addView(text(title, 15f, bold = true))
        detail?.let { texts.addView(muted(it, 13f), lp(top = 2)) }
        r.addView(texts, lp(0, weight = 1f))
        tag?.let { r.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(10) }) }
        parent.addView(r, lp(top = top))
        return r
    }

    /** Gros chiffre + légende. */
    fun stat(value: String, caption: String, color: Int = c.text) = vertical {
        gravity = Gravity.CENTER_HORIZONTAL
        addView(text(value, 26f, color, bold = true).apply { gravity = Gravity.CENTER })
        addView(muted(caption, 12f).apply { gravity = Gravity.CENTER })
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
