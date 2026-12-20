package fr.mesapplis.depart

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** Petits outils pour construire les écrans en code (couleurs, cartes, boutons). */
class Ui(val ctx: Context) {
    val dp = ctx.resources.displayMetrics.density
    val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val bg = if (night) 0xFF101317.toInt() else 0xFFF3F5F8.toInt()
    val card = if (night) 0xFF1C2028.toInt() else Color.WHITE
    val fg = if (night) 0xFFE8EAF0.toInt() else 0xFF1E2330.toInt()
    val muted = if (night) 0xFF9AA3B2.toInt() else 0xFF667085.toInt()
    val line = if (night) 0xFF2C323D.toInt() else 0xFFE4E7EC.toInt()
    val accent = 0xFF0E7C66.toInt()
    val accentText = if (night) 0xFF7FDCC2.toInt() else 0xFF0E7C66.toInt()
    val accentSoft = if (night) 0xFF123B33.toInt() else 0xFFDDF3EE.toInt()
    val orange = 0xFFE8770E.toInt()
    val red = 0xFFD92D20.toInt()
    val blue = 0xFF2E6BE6.toInt()
    val purple = 0xFF7A4CD9.toInt()
    val warnSoft = if (night) 0xFF3D2A12.toInt() else 0xFFFFF1E0.toInt()

    fun px(v: Int) = (v * dp).toInt()
    fun px(v: Float) = v * dp

    fun rounded(color: Int, radius: Int = 16, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = px(radius).toFloat()
        if (stroke != 0) setStroke(px(1), stroke)
    }

    fun vbox(pad: Int = 0) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(pad), px(pad), px(pad), px(pad))
    }

    fun hbox() = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun tv(s: CharSequence, size: Float = 15f, color: Int = fg, bold: Boolean = false) = TextView(ctx).apply {
        this.text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setLineSpacing(0f, 1.1f)
    }

    fun card(pad: Int = 16) = vbox(pad).apply { background = rounded(card) }

    fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Int = 0, bottom: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = px(top); bottomMargin = px(bottom) }

    fun button(label: String, primary: Boolean = true, onClick: () -> Unit) = TextView(ctx).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setTextColor(if (primary) Color.WHITE else accentText)
        background = if (primary) rounded(accent, 24) else rounded(accentSoft, 24)
        setPadding(px(18), px(12), px(18), px(12))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    fun chip(label: String, selected: Boolean, onClick: () -> Unit) = TextView(ctx).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTextColor(if (selected) Color.WHITE else fg)
        background = if (selected) rounded(accent, 18) else rounded(card, 18, line)
        setPadding(px(14), px(8), px(14), px(8))
        setOnClickListener { onClick() }
    }

    fun input(hint: String, value: String = "", number: Boolean = false) = EditText(ctx).apply {
        this.hint = hint
        setText(value)
        setTextColor(fg)
        setHintTextColor(muted)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        background = rounded(card, 12, line)
        setPadding(px(14), px(12), px(14), px(12))
        inputType = if (number) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
        isSingleLine = true
    }

    fun divider() = View(ctx).apply {
        setBackgroundColor(line)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, px(1)).apply { topMargin = px(10); bottomMargin = px(10) }
    }

    /** Ligne « libellé ……… valeur ». */
    fun row(label: String, value: CharSequence, valueColor: Int = fg, bold: Boolean = false): View = hbox().apply {
        addView(tv(label, 14f, muted), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(tv(value, 15f, valueColor, bold).apply { gravity = Gravity.END })
        setPadding(0, px(4), 0, px(4))
    }

    fun section(title: String) = tv(title.uppercase(), 12f, muted, true).apply {
        letterSpacing = 0.08f
        setPadding(px(4), px(18), 0, px(8))
    }

    fun add(parent: ViewGroup, v: View, top: Int = 0, bottom: Int = 0) {
        parent.addView(v, lp(top = top, bottom = bottom))
    }
}
