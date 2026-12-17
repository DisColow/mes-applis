package com.discolow.bouclier.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Entry
import com.discolow.bouclier.data.Escalation

/** Une couleur par marche : de l'orange (une pique) au rouge sombre (danger). */
private val STEP_COLORS = listOf(
    intArrayOf(0xFFF59E0B.toInt(), 0xFFF97316.toInt()),
    intArrayOf(0xFFF97316.toInt(), 0xFFEF4444.toInt()),
    intArrayOf(0xFFEC4899.toInt(), 0xFFE11D48.toInt()),
    intArrayOf(0xFFE11D48.toInt(), 0xFFB91C1C.toInt()),
    intArrayOf(0xFFB91C1C.toInt(), 0xFF7F1D1D.toInt()),
    intArrayOf(0xFF7F1D1D.toInt(), 0xFF450A0A.toInt()),
)

val ESCALATION_COLORS = intArrayOf(0xFFF97316.toInt(), 0xFFE11D48.toInt())

private fun colorsOf(index: Int) = STEP_COLORS[index.coerceIn(0, STEP_COLORS.size - 1)]

/** Le bouton d'accès, utilisé sur l'accueil, dans l'Urgence et sous les cartes de moquerie. */
fun escalationRow(a: MainActivity, subtitle: String = "La moquerie continue ou s'emballe ? Suis les étapes, en direct"): View =
    a.ui.row(IconView(a, Glyph.SHIELD, ESCALATION_COLORS), "Arrêter l'escalade", subtitle) { a.go(EscalationScreen()) }

/** L'escalier : choisir où on en est. */
class EscalationScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Arrêter l'escalade", kicker = "Moquerie", onBack = { a.back() }) {
            addView(ui.muted("Une moquerie a commencé et elle ne s'arrête pas ? Touche l'endroit où vous en êtes. Si ça continue malgré ta réponse, tu montes d'une marche.", 14.5f), ui.lp(top = 4))
            ui.section(this, "Où en êtes-vous ?", top = 20)
            Escalation.steps.forEachIndexed { i, st ->
                val colors = colorsOf(i)
                val r = ui.horizontal {
                    background = ui.ripple(ui.rounded(ui.c.surface, 22, if (st.danger) (ui.c.coral and 0x00FFFFFF) or 0x66000000 else ui.c.outline))
                    setPadding(ui.dp(12), ui.dp(12), ui.dp(14), ui.dp(12))
                    setOnClickListener { a.go(EscalationStepScreen(st.id)) }
                }
                r.addView(ui.text("${i + 1}", 17f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(colors, 14)
                }, LinearLayout.LayoutParams(ui.dp(42), ui.dp(42)).apply { rightMargin = ui.dp(14) })
                val t = ui.vertical()
                t.addView(ui.text(st.where, 16.5f, heavy = true))
                t.addView(ui.muted(st.hint, 13f), ui.lp(top = 1))
                t.addView(ui.text("→ " + st.title, 13.5f, colors[1], bold = true), ui.lp(top = 4))
                r.addView(t, ui.lp(0, weight = 1f))
                r.addView(ui.text("›", 22f, ui.c.muted).apply { setPadding(ui.dp(10), 0, 0, 0) })
                // Chaque marche est un peu plus décalée : on « monte » l'escalier.
                addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = ui.dp(if (i == 0) 12 else 8); leftMargin = ui.dp(i * 5)
                })
            }
            ui.notice(this, "Plus tu réagis tôt, plus c'est facile. Mais à chaque marche, il existe une façon de faire redescendre.", top = 20)
            addView(quizRow(a, com.discolow.bouclier.data.QuizTheme.ESCALADE), ui.lp(top = 16))
            ui.addButton(this, ui.secondaryButton("Comprendre : comment une moquerie s'emballe") { a.go(ArticleScreen(Kind.LEARN, "spirale")) }, top = 16)
            ui.addButton(this, ui.secondaryButton("Respirer d'abord") { a.go(BreathScreen()) }, top = 10)
        }
    }
}

/** Une marche : quoi dire, comment, ce qu'il ne faut pas faire, et la suite. */
class EscalationStepScreen(private val id: String) : Screen() {
    private var calmed = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val index = Escalation.steps.indexOfFirst { it.id == id }
        val st = Escalation.steps[index]
        val colors = colorsOf(index)
        return ui.page("Marche ${index + 1} sur ${Escalation.steps.size}", kicker = "Arrêter l'escalade", onBack = { a.back() }) {
            if (st.danger) dangerBanner(a, this)

            // ——— La carte : où on en est, la réponse, les phrases ———
            val card = ui.vertical {
                background = ui.gradient(colors, 30)
                setPadding(ui.dp(22), ui.dp(20), ui.dp(22), ui.dp(22))
                elevation = ui.dpf(6f)
            }
            card.addView(ui.overline(st.where, 0xCCFFFFFF.toInt()))
            card.addView(ui.text(st.title, 24f, Color.WHITE, heavy = true), ui.lp(top = 6))
            card.addView(ui.text(st.goal, 15.5f, 0xF2FFFFFF.toInt()), ui.lp(top = 8))
            card.addView(View(a).apply { setBackgroundColor(0x40FFFFFF) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1)).apply { topMargin = ui.dp(16) })
            card.addView(ui.overline("Dis", 0xB3FFFFFF.toInt()), ui.lp(top = 14))
            for (line in st.say) card.addView(phrase(a, line), ui.lp(top = 8))
            addView(card, ui.lp(top = 12))
            addView(ui.muted("Appui long sur une phrase pour la garder dans « Mes phrases ».", 12.5f).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))

            // ——— Comment ———
            ui.section(this, "Comment", top = 20)
            for (h in st.how) addView(line(a, h, "•", colors[0]), ui.lp(top = 8))

            // ——— Surtout pas ———
            ui.section(this, "Surtout pas", top = 20)
            for (x in st.avoid) addView(line(a, x, "×", ui.c.coral), ui.lp(top = 8))

            // ——— Pourquoi ———
            ui.notice(this, st.why, top = 20)
            if (st.sources.isNotEmpty()) addView(sourcesBox(a, st.sources), ui.lp(top = 14))

            // ——— Et maintenant ? ———
            ui.section(this, "Et maintenant ?", top = 26)
            if (calmed) {
                ui.notice(this, "Bien joué. Tu as tenu ta place sans faire monter la tension. Si tu veux, note ce qui s'est passé : ça aide à voir si ça se répète, et à en parler.", top = 10)
                ui.addButton(this, ui.secondaryButton("Noter dans le carnet") { a.go(EntryScreen(Entry(situation = "moquerie"))) }, top = 12)
                ui.notice(this, Escalation.AFTER, top = 12)
            } else {
                val next = st.next?.let { Escalation.byId(it) }
                if (next != null) ui.addButton(this, ui.primaryButton("Ça continue : ${next.where.replaceFirstChar { it.lowercase() }}", colorsOf(index + 1)) {
                    a.replace(EscalationStepScreen(next.id))
                }, top = 10)
                if (st.danger) ui.addButton(this, ui.primaryButton("Cartes « On me menace »", Palette.URGENT) { a.go(CardScreen("menace")) }, top = 10)
                ui.addButton(this, ui.secondaryButton("Ça s'est calmé", ui.c.green) { calmed = true; a.render() }, top = 10)
            }
            ui.addButton(this, ui.secondaryButton("Revoir toutes les marches") { a.back() }, top = 10)
        }
    }

    private fun phrase(a: MainActivity, text: String): View {
        val ui = a.ui
        val tv = ui.text("« $text »", 19f, Color.WHITE, heavy = true)
        tv.background = GradientDrawable().apply { cornerRadius = ui.dpf(16f); setColor(0x26FFFFFF) }
        tv.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10))
        tv.setOnLongClickListener {
            val p = ui.g(text)
            if (p !in a.store.phrases) a.store.phrases = a.store.phrases + p
            Toast.makeText(a, "Gardée dans Mes phrases", Toast.LENGTH_SHORT).show()
            true
        }
        return tv
    }

    private fun line(a: MainActivity, t: String, mark: String, color: Int): View {
        val ui = a.ui
        val r = ui.horizontal { gravity = Gravity.TOP }
        r.addView(ui.text(mark, if (mark == "•") 20f else 18f, color, heavy = true).apply { setPadding(ui.dp(2), ui.dp(if (mark == "•") 0 else 1), ui.dp(10), 0) })
        r.addView(ui.text(t, 15.5f), ui.lp(0, weight = 1f))
        return r
    }
}
