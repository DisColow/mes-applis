package fr.mesapplis.miaou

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
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView

/** Couleurs et petits morceaux d'interface communs à tous les écrans. */
class Ui(val ctx: Context) {
    companion object {
        const val ORANGE = 0xFFE0701F.toInt()

        /** Typographie française : espace insécable avant « ? ! : ; » et dans les guillemets. */
        fun fr(s: CharSequence): CharSequence {
            if (s !is String) return s
            return s.replace(Regex(" ([?!:;»])"), " $1").replace("« ", "« ")
        }

        /** Une couleur éclaircie (vers le blanc) ou assombrie (vers le noir). */
        fun melange(c: Int, vers: Int, part: Float): Int {
            fun m(a: Int, b: Int) = (a + (b - a) * part).toInt()
            return Color.rgb(m(Color.red(c), Color.red(vers)), m(Color.green(c), Color.green(vers)), m(Color.blue(c), Color.blue(vers)))
        }
    }

    val dp = ctx.resources.displayMetrics.density
    val nuit = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val fond = if (nuit) 0xFF17140F.toInt() else 0xFFF7F1E8.toInt()
    val carte = if (nuit) 0xFF241F19.toInt() else Color.WHITE
    val texte = if (nuit) 0xFFF1EADF.toInt() else 0xFF2A2119.toInt()
    val gris = if (nuit) 0xFFA89C8C.toInt() else 0xFF7A6D5F.toInt()
    val trait = if (nuit) 0xFF3A3229.toInt() else 0xFFEADFD0.toInt()
    val accent = if (nuit) 0xFFFFA458.toInt() else ORANGE

    /** La couleur d'un son, lisible sur le fond du thème. */
    fun teinte(c: Int) = if (nuit) melange(c, Color.WHITE, 0.3f) else c
    /** Un fond pâle de la couleur d'un son. */
    fun pale(c: Int) = if (nuit) melange(c, carte, 0.78f) else melange(c, Color.WHITE, 0.86f)

    fun px(v: Float) = (v * dp).toInt()

    /** Garde une marge pour les barres système (Android 15 dessine l'appli dessous). */
    fun loinDesBarres(v: View) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        v.setOnApplyWindowInsetsListener { view, insets ->
            val types = android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout() or
                android.view.WindowInsets.Type.ime()
            val b = insets.getInsets(types)
            view.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
    }

    fun text(s: CharSequence, sp: Float = 15f, color: Int = texte, bold: Boolean = false) = TextView(ctx).apply {
        text = fr(s)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.12f)
    }

    fun arrondi(color: Int, rayonDp: Float = 16f, bord: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = rayonDp * dp
        if (bord != null) setStroke(px(1.5f), bord)
    }

    fun ripple(color: Int, rayonDp: Float, bord: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x33000000), arrondi(color, rayonDp, bord), null)

    fun carte(padDp: Float = 16f) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = arrondi(carte, 22f)
        setPadding(px(padDp), px(padDp), px(padDp), px(padDp))
        elevation = if (nuit) 0f else 1.5f * dp
    }

    fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Float = 0f, bottom: Float = 0f, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = px(top); bottomMargin = px(bottom) }

    /** Bouton plein (couleur) ou en contour. */
    fun bouton(label: String, color: Int, plein: Boolean = true, sp: Float = 16f, onClick: () -> Unit) =
        text(label, sp, if (plein) Color.WHITE else color, bold = true).apply {
            gravity = Gravity.CENTER
            minHeight = px(50f)
            setPadding(px(16f), px(10f), px(16f), px(10f))
            background = if (plein) ripple(color, 100f) else ripple(Color.TRANSPARENT, 100f, color)
            isClickable = true
            setOnClickListener { onClick() }
        }

    /** Pastille à choisir (onglets, voix du chat). */
    fun pastille(label: String, choisie: Boolean, color: Int = accent, onClick: () -> Unit) = text(label, 14f, bold = choisie).apply {
        background = if (choisie) arrondi(color, 100f) else ripple(Color.TRANSPARENT, 100f, trait)
        setTextColor(if (choisie) (if (nuit) 0xFF1B140C.toInt() else Color.WHITE) else texte)
        gravity = Gravity.CENTER
        setPadding(px(14f), px(9f), px(14f), px(9f))
        isClickable = true
        setOnClickListener { onClick() }
    }

    /** Petite étiquette : une pastille de couleur et un mot en majuscules. */
    fun etiquette(s: String, color: Int) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(View(ctx).apply { background = arrondi(color, 100f) }, LinearLayout.LayoutParams(px(8f), px(8f)))
        addView(text(s.uppercase(java.util.Locale.FRENCH), 12f, color, bold = true).apply {
            letterSpacing = 0.08f
            setPadding(px(7f), 0, 0, 0)
        })
    }
}
