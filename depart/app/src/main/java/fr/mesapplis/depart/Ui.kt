package fr.mesapplis.depart

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/** Petits outils pour construire les écrans en code (couleurs, cartes, boutons, tuiles). */
class Ui(val ctx: Context) {
    val dp = ctx.resources.displayMetrics.density
    val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val bg = if (night) 0xFF0E1215.toInt() else 0xFFF2F5F4.toInt()
    val card = if (night) 0xFF181E22.toInt() else Color.WHITE
    val cardAlt = if (night) 0xFF1F272C.toInt() else 0xFFF6F8F8.toInt()
    val fg = if (night) 0xFFE9EEEC.toInt() else 0xFF15201D.toInt()
    val muted = if (night) 0xFF94A19D.toInt() else 0xFF66746F.toInt()
    val line = if (night) 0xFF27312F.toInt() else 0xFFE3E9E7.toInt()
    val accent = 0xFF0E7C66.toInt()
    val accentDark = 0xFF0A5C4C.toInt()
    val accentText = if (night) 0xFF7FDCC2.toInt() else 0xFF0E7C66.toInt()
    val accentSoft = if (night) 0xFF14342D.toInt() else 0xFFDDF3EC.toInt()
    val orange = 0xFFE8770E.toInt()
    val red = 0xFFD92D20.toInt()
    val blue = 0xFF2E6BE6.toInt()
    val purple = 0xFF7A4CD9.toInt()
    val warnSoft = if (night) 0xFF3D2A12.toInt() else 0xFFFFF1E0.toInt()

    /** Version très claire (ou très sombre en thème sombre) d'une couleur, pour les fonds de pastille. */
    fun soft(color: Int): Int {
        val a = if (night) 0.22f else 0.13f
        val base = card
        fun mix(c: Int, b: Int) = (Color.red(c) * a + Color.red(b) * (1 - a)).toInt().let { r ->
            Color.rgb(r, (Color.green(c) * a + Color.green(b) * (1 - a)).toInt(), (Color.blue(c) * a + Color.blue(b) * (1 - a)).toInt())
        }
        return mix(color, base)
    }

    fun px(v: Int) = (v * dp).toInt()
    fun px(v: Float) = v * dp

    val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val black: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)

    fun rounded(color: Int, radius: Int = 20, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = px(radius).toFloat()
        if (stroke != 0) setStroke(px(1), stroke)
    }

    fun gradient(vararg colors: Int, radius: Int = 0, angle: GradientDrawable.Orientation = GradientDrawable.Orientation.TL_BR) =
        GradientDrawable(angle, colors).apply { cornerRadius = px(radius).toFloat() }

    /** Fond avec effet d'onde au toucher. */
    fun ripple(content: Drawable, radius: Int = 20, pressed: Int = if (night) 0x33FFFFFF else 0x1F0E7C66): Drawable =
        RippleDrawable(ColorStateList.valueOf(pressed), content, rounded(Color.WHITE, radius))

    fun vbox(pad: Int = 0) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(pad), px(pad), px(pad), px(pad))
    }

    fun hbox() = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun tv(s: CharSequence, size: Float = 15f, color: Int = fg, bold: Boolean = false) = TextView(ctx).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        if (bold) typeface = medium
        setLineSpacing(0f, 1.1f)
    }

    fun title(s: CharSequence, size: Float = 22f, color: Int = fg) = tv(s, size, color).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        letterSpacing = -0.01f
    }

    /** Carte blanche à coins arrondis, avec une ombre douce. */
    fun card(pad: Int = 16) = vbox(pad).apply {
        background = if (night) rounded(card, 22, line) else rounded(card, 22)
        elevation = if (night) 0f else px(1.5f)
    }

    fun clickable(v: View, radius: Int = 22, onClick: () -> Unit) {
        val bgd = v.background ?: rounded(Color.TRANSPARENT, radius)
        v.background = ripple(bgd, radius)
        v.isClickable = true
        v.isFocusable = true
        v.stateListAnimator = Anim.press()
        v.setOnClickListener { onClick() }
    }

    fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Int = 0, bottom: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = px(top); bottomMargin = px(bottom) }

    fun button(label: String, primary: Boolean = true, icon: String? = null, onClick: () -> Unit) = TextView(ctx).apply {
        text = if (icon != null) "$icon  $label" else label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = medium
        setTextColor(if (primary) Color.WHITE else accentText)
        background = ripple(if (primary) gradient(accent, 0xFF12977C.toInt(), radius = 28,
            angle = GradientDrawable.Orientation.LEFT_RIGHT) else rounded(accentSoft, 28), 28,
            if (primary) 0x40FFFFFF else 0x220E7C66)
        if (primary && !night) elevation = px(3f)
        setPadding(px(18), px(14), px(18), px(14))
        isClickable = true
        isFocusable = true
        stateListAnimator = Anim.press()
        setOnClickListener { onClick() }
    }

    fun chip(label: String, selected: Boolean, onClick: () -> Unit) = TextView(ctx).apply {
        text = if (selected) "✓  $label" else label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = if (selected) medium else Typeface.DEFAULT
        setTextColor(if (selected) (if (night) 0xFF0E1215.toInt() else Color.WHITE) else fg)
        background = ripple(if (selected) rounded(if (night) accentText else accent, 20) else rounded(card, 20, line), 20)
        setPadding(px(15), px(9), px(15), px(9))
        isClickable = true
        stateListAnimator = Anim.press()
        setOnClickListener { onClick() }
    }

    /** Pastille ronde colorée avec une icône (emoji). */
    fun badge(icon: String, color: Int, size: Int = 40) = TextView(ctx).apply {
        text = icon
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size * 0.45f)
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(soft(color)) }
        layoutParams = LinearLayout.LayoutParams(px(size), px(size))
    }

    /** Petite étiquette arrondie. */
    fun pill(s: String, color: Int, background: Int = soft(color)) = tv(s, 12.5f, color, true).apply {
        this.background = rounded(background, 14)
        setPadding(px(10), px(4), px(10), px(4))
    }

    fun input(hint: String, value: String = "", number: Boolean = false) = EditText(ctx).apply {
        this.hint = hint
        setText(value)
        setTextColor(fg)
        setHintTextColor(muted)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        background = rounded(cardAlt, 14, line)
        setPadding(px(14), px(13), px(14), px(13))
        inputType = if (number) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
        isSingleLine = true
    }

    /** Champ avec son libellé au-dessus. */
    fun field(label: String, input: EditText): View = vbox().apply {
        addView(tv(label, 12.5f, muted, true), lp(bottom = 5))
        addView(input)
    }

    fun divider() = View(ctx).apply {
        setBackgroundColor(line)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, px(1)).apply { topMargin = px(12); bottomMargin = px(12) }
    }

    /** Ligne « libellé ……… valeur ». */
    fun row(label: String, value: CharSequence, valueColor: Int = fg, bold: Boolean = false): View = hbox().apply {
        addView(tv(label, 14f, muted), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(tv(value, 15f, valueColor, bold).apply { gravity = Gravity.END })
        setPadding(0, px(5), 0, px(5))
    }

    fun section(title: String) = tv(title, 13f, muted, true).apply {
        letterSpacing = 0.04f
        setPadding(px(6), px(22), 0, px(10))
    }

    /** Ligne « icône, titre, sous-titre » avec un interrupteur. */
    fun toggle(icon: String?, color: Int, title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit): View =
        hbox().apply {
            if (icon != null) addView(badge(icon, color, 38))
            addView(vbox().apply {
                addView(tv(title, 15f, fg, true))
                if (sub.isNotBlank()) addView(tv(sub, 12.5f, muted), lp(top = 1))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = if (icon != null) px(12) else 0; rightMargin = px(8) })
            val sw = Switch(ctx).apply {
                isChecked = checked
                thumbTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(accent, if (night) 0xFF8A9592.toInt() else Color.WHITE))
                trackTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(if (night) 0xFF2E7D6A.toInt() else 0xFF9ED9C9.toInt(), if (night) 0xFF39423F.toInt() else 0xFFC9D2CF.toInt()))
                // On laisse l'interrupteur glisser avant de redessiner l'écran.
                setOnCheckedChangeListener { v, b -> if (Anim.on()) v.postDelayed({ onChange(b) }, 220) else onChange(b) }
            }
            addView(sw)
            setPadding(0, px(6), 0, px(6))
            setOnClickListener { sw.toggle() }
        }

    /** Tuile chiffrée : icône, libellé, valeur, précision. */
    fun tile(icon: String, color: Int, label: String, value: String, sub: String = ""): View = vbox(14).apply {
        background = if (night) rounded(card, 20, line) else rounded(card, 20)
        elevation = if (night) 0f else px(1.5f)
        addView(hbox().apply {
            addView(badge(icon, color, 30))
            addView(tv(label, 12.5f, muted, true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = px(8) })
        })
        addView(title(value, 20f), lp(top = 10))
        if (sub.isNotBlank()) addView(tv(sub, 12f, muted), lp(top = 1))
    }

    /** Deux vues côte à côte, de même largeur. */
    fun pair(a: View, b: View, gap: Int = 12): View = hbox().apply {
        gravity = Gravity.TOP
        addView(a, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(View(ctx), LinearLayout.LayoutParams(px(gap), 1))
        addView(b, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
    }

    fun add(parent: ViewGroup, v: View, top: Int = 0, bottom: Int = 0) {
        parent.addView(v, lp(top = top, bottom = bottom))
    }
}
