package com.discolow.defile.ui

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlin.math.roundToInt

/** Couleurs de l'appli (clair / sombre), autour du dégradé orange → rose du logo. */
class Palette(val dark: Boolean) {
    val bg = if (dark) 0xFF14111A.toInt() else 0xFFFBF5F7.toInt()
    val surface = if (dark) 0xFF201C27.toInt() else 0xFFFFFFFF.toInt()
    val text = if (dark) 0xFFF0EAF2.toInt() else 0xFF1E1A22.toInt()
    val muted = if (dark) 0xFFA79EAE.toInt() else 0xFF6E6574.toInt()
    val outline = if (dark) 0xFF362F3E.toInt() else 0xFFF0E2E8.toInt()
    val primary = if (dark) 0xFFFF8FB8.toInt() else 0xFFD81B8C.toInt()
    val green = if (dark) 0xFF81C784.toInt() else 0xFF2E7D32.toInt()
    val orange = if (dark) 0xFFFFB74D.toInt() else 0xFFE65100.toInt()
    val codeBg = if (dark) 0xFF2B2533.toInt() else 0xFFF7EEF2.toInt()

    companion object {
        val BRAND = intArrayOf(0xFFFF6D3F.toInt(), 0xFFD81B8C.toInt())
        fun of(ctx: Context) = Palette(
            (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
        )
    }
}

/** Petits constructeurs de vues stylées (sans bibliothèque). */
class Ui(private val ctx: Context, val c: Palette) {

    fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), ctx.resources.displayMetrics).roundToInt()

    fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        strokeColor?.let { setStroke(dp(1), it) }
    }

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
        setLineSpacing(0f, 1.15f)
    }

    fun muted(t: CharSequence, size: Float = 13f) = text(t, size, c.muted)

    fun chip(t: String, fg: Int) = text(t, 13f, fg, bold = true).apply {
        background = rounded((fg and 0x00FFFFFF) or 0x22000000, 50)
        setPadding(dp(12), dp(5), dp(12), dp(5))
    }

    /** Carte arrondie avec un titre ; renvoie le conteneur du contenu. */
    fun card(parent: LinearLayout, title: String, subtitle: String? = null): LinearLayout {
        val card = vertical {
            background = rounded(c.surface, 22, c.outline)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        card.addView(text(title, 17f, bold = true))
        subtitle?.let { card.addView(muted(it), lp(top = 2)) }
        val body = vertical()
        card.addView(body, lp(top = 6))
        parent.addView(card, lp(top = 14))
        return body
    }

    /** Bouton plein, au dégradé du logo. */
    fun primaryButton(t: String, onClick: () -> Unit) = text(t, 15f, Color.WHITE, bold = true).apply {
        gravity = Gravity.CENTER
        val bg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, Palette.BRAND).apply { cornerRadius = dp(26).toFloat() }
        background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), bg, null)
        setPadding(dp(18), dp(13), dp(18), dp(13))
        setOnClickListener { onClick() }
    }

    /** Ligne : libellé (+ aide) à gauche, interrupteur à droite. */
    @Suppress("DEPRECATION")
    fun switchRow(label: String, help: String?, value: Boolean, big: Boolean = false, onChange: (Boolean) -> Unit): View {
        val row = horizontal { setPadding(0, dp(8), 0, dp(8)) }
        val texts = vertical()
        texts.addView(text(label, if (big) 17f else 15f, bold = big))
        help?.let { texts.addView(muted(it, 12.5f)) }
        row.addView(texts, lp(0, weight = 1f))
        val sw = Switch(ctx).apply {
            isChecked = value
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(c.primary, if (c.dark) 0xFF8E8A99.toInt() else Color.WHITE))
            trackTintList = ColorStateList(states, intArrayOf((c.primary and 0x00FFFFFF) or 0x66000000, c.outline))
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        row.addView(sw)
        row.setOnClickListener { sw.toggle() }
        return row
    }

    /** Choix parmi quelques valeurs (pastilles), avec libellé au-dessus. */
    fun choices(label: String, help: String?, options: List<Pair<Int, String>>, value: Int, onChange: (Int) -> Unit): View {
        val box = vertical { setPadding(0, dp(8), 0, dp(6)) }
        box.addView(text(label, 15f))
        help?.let { box.addView(muted(it, 12.5f)) }
        val row = horizontal()
        val chips = ArrayList<Pair<Int, TextView>>()
        fun paint(sel: Int) = chips.forEach { (v, tv) ->
            val on = v == sel
            tv.setTextColor(if (on) Color.WHITE else c.text)
            tv.background = if (on) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, Palette.BRAND).apply { cornerRadius = dp(18).toFloat() }
            else rounded(c.codeBg, 18, c.outline)
        }
        for ((v, t) in options) {
            val tv = text(t, 13.5f, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setOnClickListener { paint(v); onChange(v) }
            }
            chips.add(v to tv)
            row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        }
        paint(value)
        box.addView(row, lp(top = 8))
        return box
    }
}
