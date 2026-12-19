package com.discolow.elan.ui

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.discolow.elan.data.Experiment
import com.discolow.elan.data.Level
import com.discolow.elan.data.Pools
import com.discolow.elan.data.Reframe
import com.discolow.elan.data.Rule
import com.discolow.elan.data.Verdict
import com.discolow.elan.data.Wish
import kotlin.random.Random

/** Le traducteur : un « il faut » passe au tribunal, et ressort en phrase choisie. */
class TranslatorScreen(private val ruleId: Long? = null) : Screen() {
    private var rule: Rule? = null

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val r = rule ?: (ruleId?.let { id -> a.store.rules.firstOrNull { it.id == id } } ?: Rule()).also { rule = it }
        val editing = ruleId != null
        return ui.page(if (editing) "Une règle" else "Le traducteur", step = "Il faut → je veux", onBack = { a.back() }) {
            if (!editing) ui.para(this, "Un « il faut » passe au tribunal. Six questions, et il ressort en phrase que tu choisis… ou il ne ressort pas.")

            val c1 = ui.card(this, "1. Ton « il faut »", "Écris l'action, comme elle sonne dans ta tête.")
            val row = ui.horizontal()
            row.addView(ui.text("Il faut", 16f, c.primary, bold = true), ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT).apply { rightMargin = ui.dp(10) })
            row.addView(ui.field("ranger avant de me coucher", r.text) { r.text = it.trim() }, ui.lp(0, weight = 1f))
            c1.addView(row, ui.lp(top = 4))

            val c2 = ui.card(this, "2. Qui l'a écrite ?", "Qui t'a appris cette règle, ou de qui tu l'as entendue en premier.")
            c2.addView(ui.chipsSingle(Pools.authors, r.author.takeIf { it in Pools.authors }) { r.author = it }, ui.lp(top = 4))

            val c3 = ui.card(this, "3. Sinon quoi ?", "Termine la phrase jusqu'au bout. Le brouillard fait plus peur que la chose.")
            c3.addView(ui.field("Si je ne le fais pas, alors…", r.threat, lines = 2) { r.threat = it }, ui.lp(top = 4))

            val c4 = ui.card(this, "4. C'est quoi, au juste ?")
            c4.addView(ui.chipsSingle(listOf("Une loi", "Une norme partagée par presque tous", "Une règle que j'ai inventée"), r.origin.ifBlank { null }) { r.origin = it })

            val c5 = ui.card(this, "5. Est-ce que tu le veux, toi ?", "Pas « est-ce que c'est bien ». Est-ce que tu le veux.")
            val suggestion = ui.text("", 16f, c.violet, bold = true)
            val useIt = ui.secondaryButton("Utiliser cette phrase", c.violet) {}
            val reframeField = ui.field("Ma phrase, à moi", r.reframe, lines = 2) { r.reframe = it }
            fun refresh() {
                val w = when (r.want) { "Oui, vraiment" -> Reframe.Want.YES; "Un peu" -> Reframe.Want.A_BIT; "Pas du tout" -> Reframe.Want.NO; else -> null }
                val s = w?.let { Reframe.suggest(r.text, it) }.orEmpty()
                suggestion.text = s
                suggestion.visibility = if (s.isBlank()) View.GONE else View.VISIBLE
                useIt.visibility = suggestion.visibility
                useIt.setOnClickListener { reframeField.setText(s); r.reframe = s }
            }
            c5.addView(ui.chipsSingle(listOf("Oui, vraiment", "Un peu", "Pas du tout"), r.want.ifBlank { null }) { r.want = it; refresh() })

            val c6 = ui.card(this, "6. La traduction", "Une phrase qui commence par « je » : « je choisis de… parce que… », « je peux… quand… », « je n'ai pas besoin de… ».")
            c6.addView(suggestion, ui.lp(top = 4))
            c6.addView(useIt, ui.lp(top = 8))
            c6.addView(reframeField, ui.lp(top = 12))
            refresh()

            val c7 = ui.card(this, "Le verdict", "Tu peux le changer plus tard. Une règle « à juger » reste dans ton règlement en attendant.")
            c7.addView(ui.chipsSingle(Verdict.entries.map { it.label }, r.verdict.label) { l -> r.verdict = Verdict.entries.first { it.label == l } })

            ui.addButton(this, ui.primaryButton(if (editing) "Enregistrer" else "Ajouter à mon règlement") {
                if (r.text.isBlank()) { ui.notice(this, "Écris d'abord ton « il faut » (question 1).", c.danger); return@primaryButton }
                a.store.saveRule(r)
                if (editing) a.back() else a.replace(RulesScreen())
            }, top = 22)
            if (editing) ui.addButton(this, ui.secondaryButton("Supprimer cette règle", c.danger) {
                AlertDialog.Builder(a).setMessage("Supprimer cette règle de ton règlement ?")
                    .setPositiveButton("Supprimer") { _, _ -> a.store.deleteRule(r.id); a.back() }
                    .setNegativeButton("Annuler", null).show()
            })
        }
    }
}

/** Le règlement intérieur : toutes les règles, leur verdict, et la charte des droits. */
class RulesScreen : Screen() {
    override val refreshOnResume = true

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val rules = a.store.rules
        return ui.page("Mon règlement intérieur", step = "Écrit par : moi, sans le savoir", onBack = { a.back() }) {
            if (rules.isEmpty()) {
                ui.para(this, "Ton règlement est vide… pour l'instant. Il existe pourtant : il est juste écrit à l'encre invisible. Passe ton premier « il faut » dans le traducteur pour l'y faire apparaître.")
            } else {
                val card = ui.card(this)
                val row = ui.horizontal()
                row.addView(ui.stat("${rules.size}", "règles"), ui.lp(0, weight = 1f))
                row.addView(ui.stat("${rules.count { it.verdict == Verdict.ABOLISHED }}", "abolies", c.primary), ui.lp(0, weight = 1f))
                row.addView(ui.stat("${rules.count { it.verdict == Verdict.SOFTENED }}", "assouplies", c.violet), ui.lp(0, weight = 1f))
                row.addView(ui.stat("${rules.count { it.verdict == Verdict.KEPT }}", "choisies", c.green), ui.lp(0, weight = 1f))
                card.addView(row)
                val invented = rules.count { it.origin.startsWith("Une règle que") }
                if (invented > 0) card.addView(ui.muted("$invented règle${if (invented > 1) "s" else ""} sur ${rules.size} de ta propre invention.", 13f).apply { gravity = Gravity.CENTER }, ui.lp(top = 10))
            }
            rules.forEachIndexed { i, r ->
                val box = ui.vertical {
                    background = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf((c.primary and 0x00FFFFFF) or 0x22000000), ui.rounded(c.surface, 20, c.outline), null)
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                    setOnClickListener { a.go(TranslatorScreen(r.id)) }
                }
                val head = ui.horizontal()
                head.addView(ui.text("ARTICLE ${i + 1}", 11.5f, c.muted, bold = true).apply { letterSpacing = 0.08f }, ui.lp(0, weight = 1f))
                val color = when (r.verdict) { Verdict.ABOLISHED -> c.primary; Verdict.SOFTENED -> c.violet; Verdict.KEPT -> c.green; Verdict.TODO -> c.muted }
                head.addView(ui.pill(r.verdict.label, color, filled = r.verdict == Verdict.ABOLISHED))
                box.addView(head)
                box.addView(ui.text("Il faut ${r.text}", 16.5f, if (r.verdict == Verdict.ABOLISHED) c.muted else c.text, bold = true).apply {
                    if (r.verdict == Verdict.ABOLISHED) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                }, ui.lp(top = 6))
                val meta = listOfNotNull(r.author.ifBlank { null }?.let { "Écrite par : ${it.lowercase()}" }, r.origin.ifBlank { null }).joinToString(" · ")
                if (meta.isNotBlank()) box.addView(ui.muted(meta, 12.5f), ui.lp(top = 2))
                if (r.reframe.isNotBlank()) box.addView(ui.text("→ ${r.reframe}", 15f, c.violet, bold = true), ui.lp(top = 8))
                addView(box, ui.lp(top = 12))
            }
            ui.addButton(this, ui.primaryButton("+ Ajouter un « il faut »") { a.go(TranslatorScreen()) }, top = 18)
            RightsScreen.rightsCard(a, this)
        }
    }
}

/** Le dé : un défi au hasard, pour ne pas laisser le comité intérieur décider. */
class DiceScreen : Screen() {
    private var level: String = "Moyen"
    private var current: String? = null
    private var face = 5
    private var rolls = 0
    private var rolling = false
    private val handler = Handler(Looper.getMainLooper())

    private fun pool(a: MainActivity): List<String> = when (level) {
        "Mes envies" -> a.store.wishes.map { "Envie : ${it.text}" }.ifEmpty { listOf("Ta liste d'envies est vide. Écris-en une maintenant, et fais-la.") }
        else -> Pools.dares.filter { it.level.label == level }.map { it.text }
    }

    override fun onLeave(a: MainActivity) { handler.removeCallbacksAndMessages(null) }

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        return ui.page("Le dé", onBack = { a.back() }) {
            ui.para(this, "Quand tu hésites, ton comité intérieur vote toujours « non ». Le dé, lui, n'a pas peur. Choisis l'intensité, lance, et fais ce qu'il dit… ou pas : refuser reste ton droit.")
            addView(ui.choices("Intensité", null, listOf(Level.DOUX.label, Level.MOYEN.label, Level.OSE.label, "Mes envies").map { it to it }, level) { level = it }, ui.lp(top = 6))

            val die = DieView(a, face)
            addView(die, LinearLayout.LayoutParams(ui.dp(110), ui.dp(110)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = ui.dp(22) })
            val card = ui.card(this)
            val text = ui.text(current ?: "Touche « Lancer le dé ».", 19f, if (current == null) c.muted else c.text, bold = true).apply { gravity = Gravity.CENTER }
            card.addView(text)
            val note = ui.muted("", 13.5f).apply { gravity = Gravity.CENTER; visibility = View.GONE }
            card.addView(note, ui.lp(top = 8))
            fun showNote() {
                if (rolls >= 3) { note.text = "Le dé a parlé. (Tu peux relancer encore, bien sûr. Mais remarque l'envie de chercher le défi « parfait ».)"; note.visibility = View.VISIBLE }
            }
            showNote()

            val actions = ui.vertical { visibility = if (current == null) View.GONE else View.VISIBLE }
            actions.addView(ui.primaryButton("Je relève le défi") {
                val x = Experiment(source = "Le dé · $level", what = current!!.removePrefix("Envie : "))
                a.replace(ExperimentScreen(x, fromDice = true))
            })
            actions.addView(ui.secondaryButton("C'est fait, sans rien noter") {
                if (level == "Mes envies") {
                    val name = current!!.removePrefix("Envie : ")
                    a.store.wishes = a.store.wishes.map { if (it.text == name) it.apply { done++; last = System.currentTimeMillis() } else it }
                }
                a.store.saveExperiment(Experiment(source = "Le dé · $level", what = current!!.removePrefix("Envie : "), outcome = "Fait."))
                text.text = "Bravo. Noté dans le carnet."
                actions.visibility = View.GONE
            }, ui.lp(top = 10))

            val roll = if (current == null) ui.primaryButton("Lancer le dé") {} else ui.secondaryButton("Relancer") {}
            roll.setOnClickListener {
                if (rolling) return@setOnClickListener
                rolling = true
                val list = pool(a)
                var k = 0
                val r = object : Runnable {
                    override fun run() {
                        face = Random.nextInt(1, 7); die.face = face; die.invalidate()
                        text.text = list.random(); text.setTextColor(c.muted)
                        if (++k < 9) handler.postDelayed(this, 60L + k * 12) else {
                            current = list.random(); text.text = current; text.setTextColor(c.text)
                            rolls++; rolling = false
                            a.render()
                        }
                    }
                }
                handler.post(r)
            }
            addView(actions, ui.lp(top = 18))
            ui.addButton(this, roll, top = if (current == null) 18 else 10)
        }
    }
}

/** Une expérience : prédiction avant, réalité après. */
class ExperimentScreen(private val exp: Experiment, private val fromDice: Boolean = false) : Screen() {
    private fun save(a: MainActivity) { if (exp.what.isNotBlank()) a.store.saveExperiment(exp) }
    override fun onPause(a: MainActivity) = save(a)
    override fun onLeave(a: MainActivity) = save(a)

    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Une expérience", step = exp.source.ifBlank { "Expérience libre" }, onBack = { a.back() }) {
            val c1 = ui.card(this, "Ce que je vais faire")
            c1.addView(ui.field("Enfreindre quelle règle, essayer quoi ?", exp.what, lines = 2) { exp.what = it })
            DayScreen.experimentCards(a, this, exp)
            ui.addButton(this, ui.primaryButton("Enregistrer dans le carnet") { save(a); if (fromDice) a.replace(JournalScreen()) else a.back() }, top = 22)
            if (a.store.experiment(exp.id) != null) ui.addButton(this, ui.secondaryButton("Supprimer", ui.c.danger) {
                AlertDialog.Builder(a).setMessage("Supprimer cette expérience du carnet ?")
                    .setPositiveButton("Supprimer") { _, _ -> a.store.deleteExperiment(exp.id); exp.what = ""; a.back() }
                    .setNegativeButton("Annuler", null).show()
            })
        }
    }
}

/** Mes envies : les petites choses qu'on veut, sans avoir à les mériter. */
class WishesScreen : Screen() {
    private var draft = ""
    private var picked: String? = null

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val wishes = a.store.wishes
        return ui.page("Mes envies", onBack = { a.back() }) {
            ui.para(this, "Des petites choses que tu aimes ou aimerais faire, sans filtre et sans les mériter. Touche une envie quand tu l'as faite ; garde le doigt appuyé pour la supprimer.")
            picked?.let { p ->
                ui.hero(this, top = 14) {
                    addView(ui.text("AUJOURD'HUI, TU POURRAIS…", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f })
                    addView(ui.text(p, 21f, Color.WHITE, bold = true), ui.lp(top = 4))
                    addView(ui.text("Pas parce que c'est utile. Parce que tu veux.", 14.5f, 0xF0FFFFFF.toInt()), ui.lp(top = 6))
                }
            }
            val add = ui.card(this, "Nouvelle envie")
            val field = ui.field("manger une glace en hiver, chanter fort, appeler Léa…", draft) { draft = it }
            add.addView(field)
            add.addView(ui.secondaryButton("Ajouter") {
                val t = draft.trim()
                if (t.isNotEmpty()) { a.store.wishes = a.store.wishes + Wish(text = t); draft = ""; a.render() }
            }, ui.lp(top = 8))

            if (wishes.isNotEmpty()) {
                ui.addButton(this, ui.primaryButton("Pioche une envie au hasard") { picked = wishes.random().text; a.render() }, top = 16)
                ui.label(this, "${wishes.size} envie${if (wishes.size > 1) "s" else ""}", if (wishes.size < 20) "Le jour 15 propose d'en écrire 20. Ou 10. Ou 30 : tu choisis." else null)
            }
            for (w in wishes.sortedBy { it.done }) {
                val tag = if (w.done > 0) ui.pill(if (w.done == 1) "Fait" else "Fait ${w.done} fois", c.green) else null
                val r = ui.row(this, w.text, null, tag, top = 8) {
                    a.store.wishes = a.store.wishes.map { if (it.id == w.id) it.apply { done++; last = System.currentTimeMillis() } else it }
                    a.render()
                }
                r.setOnLongClickListener {
                    AlertDialog.Builder(a).setMessage("Supprimer « ${w.text} » ?")
                        .setPositiveButton("Supprimer") { _, _ -> a.store.wishes = a.store.wishes.filter { it.id != w.id }; a.render() }
                        .setNegativeButton("Annuler", null).show()
                    true
                }
            }
        }
    }
}
