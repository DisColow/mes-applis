package com.discolow.bouclier.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Cards
import com.discolow.bouclier.data.Entry
import java.util.Calendar

/** Envoie un texte (mail, message, impression…) avec le menu de partage d'Android. */
fun share(a: MainActivity, subject: String, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    a.startActivity(Intent.createChooser(i, "Envoyer"))
}

/** Le carnet des faits. */
class JournalScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val entries = a.store.entries
        return ui.page("Carnet", onBack = { a.back() }) {
            addView(ui.muted("Note chaque fait le plus tôt possible : la date, les mots exacts, les témoins. Une suite de faits notés montre la répétition, et c'est ce qui permet d'agir.", 14.5f), ui.lp(top = 4))
            ui.addButton(this, ui.primaryButton("Noter un fait", Palette.JOURNAL) { a.go(EntryScreen(Entry())) }, top = 16)
            if (entries.isEmpty()) {
                ui.notice(this, "Le carnet est vide. Il reste dans ton téléphone : personne ne le voit tant que tu ne l'envoies pas toi-même.", top = 18)
                return@page
            }
            ui.addButton(this, ui.secondaryButton("Envoyer tout le carnet (${entries.size})") {
                share(a, "Carnet des faits", Entry.report(entries))
            }, top = 10)
            ui.section(this, "Faits notés")
            for (e in entries) {
                val s = Cards.situations.firstOrNull { it.id == e.situation }
                val r = ui.horizontal {
                    gravity = Gravity.TOP
                    background = ui.ripple(ui.rounded(ui.c.surface, 22, ui.c.outline))
                    setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
                    setOnClickListener { a.go(EntryScreen(Entry.fromJson(e.toJson()))) }
                }
                r.addView(View(a).apply { background = ui.gradient(s?.colors ?: Palette.JOURNAL, 4) }, LinearLayout.LayoutParams(ui.dp(6), ui.dp(54)).apply { rightMargin = ui.dp(12) })
                val t = ui.vertical()
                t.addView(ui.overline(Entry.formatDate(e.date), ui.c.muted))
                t.addView(ui.text(s?.name ?: "Fait noté", 16f, bold = true), ui.lp(top = 2))
                val preview = listOf(e.words, e.who, e.place).firstOrNull { it.isNotBlank() }
                preview?.let { t.addView(ui.muted(if (it.length > 110) it.take(108) + "…" else it, 13.5f), ui.lp(top = 2)) }
                if (e.witnesses.isNotBlank()) t.addView(ui.text("Témoins : ${e.witnesses}", 13f, ui.c.green), ui.lp(top = 4))
                r.addView(t, ui.lp(0, weight = 1f))
                addView(r, ui.lp(top = 10))
            }
        }
    }
}

/** Noter ou modifier un fait. */
class EntryScreen(private val e: Entry) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val existing = a.store.entries.any { it.id == e.id }
        return ui.page(if (existing) "Le fait" else "Noter un fait", kicker = "Carnet", onBack = { a.back() }) {
            val when_ = ui.card(this, "Quand ?")
            val dateRow = ui.horizontal()
            dateRow.addView(ui.text(Entry.formatDate(e.date), 15.5f), ui.lp(0, weight = 1f))
            dateRow.addView(ui.text("Changer", 14.5f, ui.c.primary, bold = true).apply {
                setPadding(ui.dp(10), ui.dp(6), 0, ui.dp(6))
                setOnClickListener { pickDate(a) }
            })
            when_.addView(dateRow)

            val sit = ui.card(this, "Quel genre de situation ?")
            sit.addView(ui.chips(Cards.defense.map { it.id to it.name }, e.situation.ifBlank { null }) { e.situation = it })

            val facts = ui.card(this, "Les faits")
            label(a, facts, "Où ?", 0)
            facts.addView(ui.field("Bureau, couloir, groupe WhatsApp…", e.place) { e.place = it }, ui.lp(top = 6))
            label(a, facts, "Qui ?")
            facts.addView(ui.field("Nom ou description", e.who) { e.who = it }, ui.lp(top = 6))
            label(a, facts, "Ce qui s'est passé")
            facts.addView(ui.muted("Écris les mots exacts entre guillemets, même s'ils sont grossiers.", 13f), ui.lp(top = 2))
            facts.addView(ui.field("Il a dit : « … » devant…", e.words, lines = 4) { e.words = it }, ui.lp(top = 6))
            label(a, facts, "Témoins")
            facts.addView(ui.field("Qui a vu ou entendu ?", e.witnesses) { e.witnesses = it }, ui.lp(top = 6))
            label(a, facts, "Preuves")
            facts.addView(ui.field("Captures, mails, certificat médical…", e.proof) { e.proof = it }, ui.lp(top = 6))

            val me = ui.card(this, "Et toi ?")
            label(a, me, "Comment as-tu réagi ?", 0)
            me.addView(ui.field("Ce que j'ai dit ou fait", e.reaction, lines = 2) { e.reaction = it }, ui.lp(top = 6))
            label(a, me, "Combien ça t'a touché{e} ?")
            me.addView(ui.scale(0, 10, e.feeling, "Pas du tout", "Énormément") { e.feeling = it }, ui.lp(top = 8))
            label(a, me, "Ce que tu ressens, ce que tu en retiens (facultatif)")
            me.addView(ui.muted("Mettre des mots sur ce qu'on a vécu aide un peu à le digérer. Écris librement, pour toi.", 13f), ui.lp(top = 2))
            me.addView(ui.field("Par exemple : j'étais en colère, la prochaine fois je dirai…", e.learned, lines = 3) { e.learned = it }, ui.lp(top = 6))

            ui.addButton(this, ui.primaryButton("Enregistrer", Palette.JOURNAL) {
                if (e.isEmpty && e.situation.isBlank()) { Toast.makeText(a, "Écris au moins ce qui s'est passé.", Toast.LENGTH_SHORT).show(); return@primaryButton }
                a.store.save(e)
                Toast.makeText(a, "Fait enregistré dans le carnet", Toast.LENGTH_SHORT).show()
                a.back()
            }, top = 20)
            if (existing) {
                ui.addButton(this, ui.secondaryButton("Envoyer ce fait") { share(a, "Fait du ${Entry.formatDate(e.date)}", e.toText()) })
                ui.addButton(this, ui.secondaryButton("Supprimer", ui.c.coral) {
                    android.app.AlertDialog.Builder(a)
                        .setMessage("Supprimer ce fait du carnet ?")
                        .setPositiveButton("Supprimer") { _, _ -> a.store.delete(e.id); a.back() }
                        .setNegativeButton("Annuler", null)
                        .show()
                })
            }
        }
    }

    private fun label(a: MainActivity, parent: LinearLayout, t: String, top: Int = 16) {
        parent.addView(a.ui.text(t, 14.5f, bold = true), a.ui.lp(top = top))
    }

    private fun pickDate(a: MainActivity) {
        val c = Calendar.getInstance().apply { timeInMillis = e.date }
        DatePickerDialog(a, { _, y, m, d ->
            c.set(y, m, d)
            TimePickerDialog(a, { _, h, min ->
                c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, min)
                e.date = c.timeInMillis
                a.render()
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }
}

/** Mes phrases : les cartes gardées (étoile) et les phrases écrites à la main. */
class PhrasesScreen : Screen() {
    private var draft = ""

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val favs = Cards.all.filter { it.id in a.store.favorites }
        val own = a.store.phrases
        return ui.page("Mes phrases", onBack = { a.back() }) {
            addView(ui.muted("Tes répliques prêtes à l'emploi. Relis-les de temps en temps, et à voix haute : sous le stress, on retrouve plus facilement ce qu'on a répété.", 14.5f), ui.lp(top = 4))

            ui.section(this, "Écrire ma phrase", top = 20)
            val add = ui.card(this, top = 10)
            add.addView(ui.field("Par exemple : « Hier tu as dit… »", draft, lines = 2) { draft = it })
            ui.addButton(add, ui.primaryButton("Ajouter", Palette.STAR) {
                val t = draft.trim()
                if (t.isNotEmpty()) { a.store.phrases = a.store.phrases + t; draft = ""; a.render() }
            })

            if (own.isNotEmpty()) {
                ui.section(this, "Mes phrases à moi")
                for (p in own) {
                    val r = ui.horizontal { background = ui.rounded(ui.c.surface, 20, ui.c.outline); setPadding(ui.dp(16), ui.dp(12), ui.dp(8), ui.dp(12)) }
                    r.addView(ui.text(p, 15.5f, bold = true), ui.lp(0, weight = 1f))
                    r.addView(ui.text("×", 22f, ui.c.muted).apply {
                        setPadding(ui.dp(12), 0, ui.dp(8), 0)
                        contentDescription = "Supprimer"
                        setOnClickListener { a.store.phrases = a.store.phrases - p; a.render() }
                    })
                    addView(r, ui.lp(top = 10))
                }
            }

            ui.section(this, "Cartes gardées")
            if (favs.isEmpty()) ui.notice(this, "Touche l'étoile sur une carte d'urgence pour la garder ici.", top = 10)
            for (c in favs) {
                val s = Cards.situation(c.situation)
                val box = ui.vertical {
                    background = CardBackground(s.colors, ui.dpf(24f))
                    setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(16))
                    setOnClickListener { a.go(CardScreen(c.situation, c)) }
                }
                box.addView(ui.overline("${s.name} · ${c.title}", 0xCCFFFFFF.toInt()))
                val action = c.say.startsWith("(")
                box.addView(ui.text(if (action) c.say.removePrefix("(").removeSuffix(")") else "«\u00A0${c.say}\u00A0»", 18f, Color.WHITE, heavy = true), ui.lp(top = 6))
                addView(box, ui.lp(top = 10))
            }
        }
    }
}
