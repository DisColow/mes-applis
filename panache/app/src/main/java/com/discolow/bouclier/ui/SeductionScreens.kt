package com.discolow.bouclier.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.discolow.bouclier.data.Approaches
import com.discolow.bouclier.data.Flirt
import com.discolow.bouclier.data.FlirtTraining

/** La carte « Séduction » de l'accueil : elle ouvre l'espace séduction. */
fun seductionCard(a: MainActivity): View {
    val ui = a.ui
    val box = ui.horizontal {
        background = ui.ripple(ui.gradient(Palette.LOVE, 28), light = true)
        setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(20))
        elevation = ui.dpf(4f)
        contentDescription = "Séduction : coach pour plaire, avec respect"
        setOnClickListener { a.go(SeductionScreen()) }
    }
    box.addView(GlyphView(a, Glyph.HEART, 0x33FFFFFF, 0.26f), LinearLayout.LayoutParams(ui.dp(56), ui.dp(56)).apply { rightMargin = ui.dp(14) })
    val t = ui.vertical()
    t.addView(ui.text("Coach séduction", 21f, Color.WHITE, heavy = true))
    t.addView(ui.text("Lire les signes, aborder, proposer, recevoir un non. Une femme à qui tu plais, une inconnue, les applis…", 14f, 0xEEFFFFFF.toInt()), ui.lp(top = 2))
    box.addView(t, ui.lp(0, weight = 1f))
    box.addView(ui.text("›", 30f, Color.WHITE))
    return box
}

/** L'espace séduction : coup de pouce, coaching, fiches, approches, mises en situation. */
class SeductionScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Séduction", kicker = "Coach", onBack = { a.back() }) {
            // ——— En-tête : la règle d'or ———
            val hero = ui.vertical {
                background = ui.gradient(Palette.LOVE, 28)
                setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(20))
                elevation = ui.dpf(4f)
            }
            val top = ui.horizontal()
            top.addView(GlyphView(a, Glyph.HEART, 0x33FFFFFF, 0.26f), LinearLayout.LayoutParams(ui.dp(50), ui.dp(50)).apply { rightMargin = ui.dp(14) })
            top.addView(ui.text("Plaire en restant toi-même", 19f, Color.WHITE, heavy = true), ui.lp(0, weight = 1f))
            hero.addView(top)
            hero.addView(ui.text("Ici, pas de technique pour manipuler : on apprend à lire les signes, à oser avec simplicité, et à respecter sa réponse. C'est ce qui rassure, et ce qui plaît.", 15f, Color.WHITE), ui.lp(top = 12))
            hero.addView(View(a).apply { setBackgroundColor(0x33FFFFFF) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1)).apply { topMargin = ui.dp(14) })
            hero.addView(ui.overline("La règle d'or", 0xCCFFFFFF.toInt()), ui.lp(top = 12))
            hero.addView(ui.text("Elle doit toujours pouvoir dire non et partir facilement. Un non, même dit à demi-mot, se respecte tout de suite.", 15.5f, Color.WHITE, bold = true), ui.lp(top = 4))
            addView(hero, ui.lp(top = 10))

            // ——— Coup de pouce (comme l'Urgence, mais pour la séduction) ———
            val help = ui.horizontal {
                background = ui.ripple(ui.rounded(ui.c.surface, 24, (Palette.LOVE[0] and 0x00FFFFFF) or 0x66000000))
                setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(16))
                setOnClickListener { a.go(FlirtHelpScreen()) }
            }
            help.addView(IconView(a, Glyph.BOLT, Palette.LOVE), LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)).apply { rightMargin = ui.dp(14) })
            val ht = ui.vertical()
            ht.addView(ui.text("Coup de pouce", 18f, heavy = true))
            ht.addView(ui.muted("Sur le moment : elle me regarde, je veux lui parler, un blanc, l'inviter, un non… Une carte sort.", 13.5f), ui.lp(top = 2))
            help.addView(ht, ui.lp(0, weight = 1f))
            help.addView(ui.text("›", 26f, ui.c.muted).apply { gravity = Gravity.CENTER })
            addView(help, ui.lp(top = 16))

            // ——— Applis de rencontre ———
            ui.section(this, "Sur les applis")
            addView(datingCard(a), ui.lp(top = 10))

            // ——— Coaching séduction ———
            ui.section(this, "S'entraîner")
            addView(coachCard(a, Track.SEDUCTION), ui.lp(top = 10))
            val trained = FlirtTraining.all.count { it.id in a.store.trained }
            addView(ui.row(IconView(a, Glyph.TARGET, Palette.LOVE), "Mises en situation", "$trained / ${FlirtTraining.all.size} réussies · ni trop en retrait, ni trop insistant{e}") { a.go(TrainingScreen(flirt = true)) }, ui.lp(top = 12))
            addView(quizRow(a, com.discolow.bouclier.data.QuizTheme.SEDUCTION), ui.lp(top = 10))

            // ——— Fiches ———
            ui.section(this, "Apprendre")
            addView(ui.row(IconView(a, Glyph.HANDS, Palette.APPROACH), "Les approches", "${Approaches.all.size} fiches : une femme à qui tu plais, une inconnue dans la rue, une soirée, une appli…") { a.go(ArticleListScreen(Kind.APPROACH)) }, ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.EYE, Palette.FLIRT), "Comprendre la séduction", "${Flirt.all.size} fiches : les signes, le flirt, les compliments, le consentement…") { a.go(ArticleListScreen(Kind.FLIRT)) }, ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.STAR, Palette.STAR), "Mes phrases", "Garde tes phrases préférées (appui long sur une bulle)") { a.go(PhrasesScreen()) }, ui.lp(top = 10))

            ui.notice(this, "Tu es autiste ? La fiche « Parler de mon autisme » t'aide à choisir si, quand et comment le dire. Ta franchise est souvent une vraie force.", top = 20)
        }
    }
}
