package com.discolow.bouclier.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.BioBuilder
import com.discolow.bouclier.data.Dating
import com.discolow.bouclier.data.DatingTraining
import com.discolow.bouclier.data.MessageCheck

private fun copy(a: MainActivity, text: String) {
    (a.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Panache", text))
    Toast.makeText(a, "Copié : tu peux le coller dans l'appli", Toast.LENGTH_SHORT).show()
}

/** La carte « Applis de rencontre » de l'espace séduction. */
fun datingCard(a: MainActivity): View {
    val ui = a.ui
    val box = ui.horizontal {
        background = ui.ripple(ui.gradient(Palette.DATING, 24), light = true)
        setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18))
        elevation = ui.dpf(3f)
        contentDescription = "Applis de rencontre"
        setOnClickListener { a.go(DatingScreen()) }
    }
    box.addView(GlyphView(a, Glyph.PHONE, 0x33FFFFFF, 0.26f), LinearLayout.LayoutParams(ui.dp(50), ui.dp(50)).apply { rightMargin = ui.dp(14) })
    val t = ui.vertical()
    t.addView(ui.text("Applis de rencontre", 19f, Color.WHITE, heavy = true))
    t.addView(ui.text("Ton profil, tes messages relus avant l'envoi, le rendez-vous, les arnaques.", 13.5f, 0xEEFFFFFF.toInt()), ui.lp(top = 2))
    box.addView(t, ui.lp(0, weight = 1f))
    box.addView(ui.text("›", 28f, Color.WHITE))
    return box
}

/** L'espace « Applis de rencontre » : outils, entraînement, fiches. */
class DatingScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Applis de rencontre", kicker = "Séduction", onBack = { a.back() }) {
            val hero = ui.vertical {
                background = ui.gradient(Palette.DATING, 28)
                setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(20))
                elevation = ui.dpf(4f)
            }
            val top = ui.horizontal()
            top.addView(GlyphView(a, Glyph.PHONE, 0x33FFFFFF, 0.26f), LinearLayout.LayoutParams(ui.dp(50), ui.dp(50)).apply { rightMargin = ui.dp(14) })
            top.addView(ui.text("L'écrit, ton terrain", 19f, Color.WHITE, heavy = true), ui.lp(0, weight = 1f))
            hero.addView(top)
            hero.addView(ui.text("Sur une appli, tout le monde est là pour rencontrer quelqu'un, et tu as le temps de réfléchir avant de répondre. Panache t'aide à écrire ton profil, à relire tes messages, et à repérer les pièges.", 15f, Color.WHITE), ui.lp(top = 12))
            addView(hero, ui.lp(top = 10))

            ui.section(this, "Mes outils")
            addView(ui.row(IconView(a, Glyph.CHECK, Palette.DATING), "Relire mon message", "Colle ton brouillon : l'appli te dit ce qui risque de coincer avant l'envoi") { a.go(MessageCheckScreen()) }, ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.BOOK, Palette.DATING), "Écrire mon profil", "Quatre questions simples, et ton texte de profil est prêt") { a.go(BioScreen()) }, ui.lp(top = 10))

            ui.section(this, "S'entraîner")
            val trained = DatingTraining.all.count { it.id in a.store.trained }
            addView(ui.row(IconView(a, Glyph.TARGET, Palette.DATING), "Mises en situation", "$trained / ${DatingTraining.all.size} réussies · un match, un silence, une demande louche…") { a.go(TrainingScreen(dating = true)) }, ui.lp(top = 10))
            addView(quizRow(a, com.discolow.bouclier.data.QuizTheme.APPLIS), ui.lp(top = 10))

            ui.section(this, "Apprendre")
            addView(ui.row(IconView(a, Glyph.PHONE, Palette.DATING), "Les fiches", "${Dating.all.size} fiches : photos, profil, premier message, rendez-vous, ghosting…") { a.go(ArticleListScreen(Kind.DATING)) }, ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.SHIELD, Palette.URGENT), "Arnaques et faux profils", "Les signes d'alerte, et que faire en cas de chantage") { a.go(ArticleScreen(Kind.DATING, "arnaques")) }, ui.lp(top = 10))

            ui.notice(this, "La règle qui protège de presque tout : jamais d'argent, de carte cadeau ni de photo intime à quelqu'un que tu n'as jamais rencontré en vrai.", important = true, top = 20)
        }
    }
}

/** Relire un message avant de l'envoyer. */
class MessageCheckScreen : Screen() {
    private var mode = MessageCheck.Mode.FIRST
    private var shown = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Relire mon message", kicker = "Applis de rencontre", onBack = { a.back() }) {
            addView(ui.muted("Écris ou colle ton message. Panache vérifie les pièges les plus courants : trop général, pas de question, trop long, trop insistant… Rien ne sort du téléphone.", 14.5f), ui.lp(top = 4))

            ui.section(this, "C'est quel moment ?", top = 20)
            addView(ui.chips(MessageCheck.Mode.entries.map { it to it.label }, mode, Palette.DATING) { mode = it; a.render() }, ui.lp(top = 10))

            ui.section(this, "Ton message", top = 20)
            addView(ui.field("Ex. : ${mode.hint}", a.store.note("check"), lines = 4) { a.store.setNote("check", it); if (shown) { shown = false } }, ui.lp(top = 10))
            ui.addButton(this, ui.primaryButton("Relire", Palette.DATING) { shown = true; a.render() }, top = 14)

            val msg = a.store.note("check")
            if (shown && msg.isNotBlank()) {
                val remarks = MessageCheck.check(msg, mode)
                val worst = remarks.maxOfOrNull { it.level } ?: 0
                val (label, color) = when (worst) {
                    0 -> "Prêt à envoyer" to ui.c.green
                    1 -> "À retoucher un peu" to ui.c.warn
                    else -> "À ne pas envoyer tel quel" to ui.c.coral
                }
                val head = ui.vertical {
                    background = ui.rounded((color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000), 22, color)
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                }
                head.addView(ui.overline("Verdict", color))
                head.addView(ui.text(label, 19f, color, heavy = true), ui.lp(top = 4))
                addView(head, ui.lp(top = 20))
                for (r in remarks) addView(remark(a, r), ui.lp(top = 10))
                ui.addButton(this, ui.secondaryButton("Copier le message") { copy(a, msg) }, top = 16)
                ui.notice(this, "Ce sont des repères simples, pas un jugement : un outil ne comprend pas tout. Si un conseil ne colle pas à ta conversation, fie-toi aussi à ce qu'elle t'écrit.", top = 16)
            } else if (shown) {
                ui.notice(this, "Écris d'abord ton message dans le cadre ci-dessus.", top = 16)
            }
        }
    }

    private fun remark(a: MainActivity, r: MessageCheck.Remark): View {
        val ui = a.ui
        val color = when (r.level) { 0 -> ui.c.green; 1 -> ui.c.warn; else -> ui.c.coral }
        val box = ui.horizontal {
            gravity = Gravity.TOP
            background = ui.rounded(ui.c.surface, 18, ui.c.outline)
            setPadding(ui.dp(14), ui.dp(12), ui.dp(16), ui.dp(12))
        }
        box.addView(ui.text(when (r.level) { 0 -> "✓"; 1 -> "!"; else -> "×" }, 16f, Color.WHITE, heavy = true).apply {
            gravity = Gravity.CENTER
            background = ui.rounded(color, 14)
        }, LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)).apply { rightMargin = ui.dp(12) })
        box.addView(ui.text(r.text, 15f), ui.lp(0, weight = 1f))
        return box
    }
}

/** Écrire son texte de profil, en quatre questions. */
class BioScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Écrire mon profil", kicker = "Applis de rencontre", onBack = { a.back() }) {
            addView(ui.muted("Réponds aux quatre questions, ou touche un exemple pour t'en inspirer. Ton texte se construit en bas, prêt à copier dans l'appli.", 14.5f), ui.lp(top = 4))

            val preview = ui.text("", 16f, Color.WHITE, bold = true)
            fun refresh() {
                val txt = BioBuilder.compose(BioBuilder.steps.map { a.store.note(it.key) })
                preview.text = txt.ifBlank { "Ton texte apparaîtra ici." }
            }

            BioBuilder.steps.forEachIndexed { i, step ->
                ui.section(this, "${i + 1}. ${step.question}", top = if (i == 0) 20 else 26)
                addView(ui.field(step.hint, a.store.note(step.key), lines = 2) { a.store.setNote(step.key, it); refresh() }, ui.lp(top = 10))
                val ex = FlowLayout(a, ui.dp(8))
                for (e in step.examples) ex.addView(ui.text(e, 13f, ui.c.text).apply {
                    background = ui.ripple(ui.rounded(ui.c.soft, 16, ui.c.outline))
                    setPadding(ui.dp(12), ui.dp(8), ui.dp(12), ui.dp(8))
                    setOnClickListener { a.store.setNote(step.key, e); a.render() }
                }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(ex, ui.lp(top = 8))
            }

            ui.section(this, "Ton texte", top = 28)
            val box = ui.vertical {
                background = ui.gradient(Palette.DATING, 24)
                setPadding(ui.dp(18), ui.dp(16), ui.dp(18), ui.dp(18))
            }
            box.addView(preview)
            addView(box, ui.lp(top = 10))
            refresh()
            ui.addButton(this, ui.primaryButton("Copier mon texte", Palette.DATING) {
                val txt = BioBuilder.compose(BioBuilder.steps.map { a.store.note(it.key) })
                if (txt.isBlank()) Toast.makeText(a, "Réponds d'abord à au moins une question", Toast.LENGTH_SHORT).show() else copy(a, txt)
            }, top = 16)
            ui.addButton(this, ui.secondaryButton("Conseils pour le profil et les photos") { a.go(ArticleScreen(Kind.DATING, "profil")) }, top = 10)
            ui.notice(this, "Reste honnête : elle doit retrouver au rendez-vous la personne de ton profil. Le mot « autisme » n'est pas obligatoire : tu peux décrire tes traits (« je suis direct, je préfère les messages clairs ») et en parler plus tard.", top = 16)
        }
    }
}
