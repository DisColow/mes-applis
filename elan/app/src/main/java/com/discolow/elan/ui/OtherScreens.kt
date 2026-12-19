package com.discolow.elan.ui

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.discolow.elan.data.Pools
import com.discolow.elan.data.Program
import com.discolow.elan.data.Stats
import com.discolow.elan.notif.Scheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Le carnet : expériences (peur prévue / vécue) et réponses du programme. */
class JournalScreen : Screen() {
    override val refreshOnResume = true

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val list = a.store.experiments.sortedByDescending { it.id }
        val st = Stats.of(list)
        return ui.page("Carnet", step = "Ce que je craignais, ce qui s'est passé", onBack = { a.back() }) {
            if (st.count == 0) {
                ui.para(this, "Ici s'affichent tes expériences : ce que tu craignais avant, ce qui s'est vraiment passé après. Au fil des semaines, les chiffres parleront d'eux-mêmes. Ton cerveau croit ce qu'il voit : on va lui montrer.")
            } else {
                ui.hero(this, top = 14) {
                    addView(ui.text("TON BILAN · ${st.count} EXPÉRIENCE${if (st.count > 1) "S" else ""}", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f })
                    if (st.fearBefore != null && st.fearAfter != null) {
                        val row = ui.horizontal { gravity = Gravity.CENTER }
                        row.addView(ui.stat(fmt(st.fearBefore), "peur prévue", 0xFFFFFFFF.toInt()).also { (it.getChildAt(1) as android.widget.TextView).setTextColor(0xDDFFFFFF.toInt()) }, ui.lp(0, weight = 1f))
                        row.addView(ui.text("→", 26f, 0xFFFFFFFF.toInt()))
                        row.addView(ui.stat(fmt(st.fearAfter), "peur vécue", 0xFFFFFFFF.toInt()).also { (it.getChildAt(1) as android.widget.TextView).setTextColor(0xDDFFFFFF.toInt()) }, ui.lp(0, weight = 1f))
                        addView(row, ui.lp(top = 10))
                    }
                    if (st.feared > 0) {
                        addView(ui.text(
                            "Catastrophes prévues : ${st.feared}. Arrivées : ${st.happened}" + (if (st.partly > 0) " (et ${st.partly} en partie)" else "") + ".",
                            16f, 0xFFFFFFFF.toInt(), bold = true,
                        ), ui.lp(top = 12))
                    }
                    val msg = when {
                        st.fearBefore != null && st.fearAfter != null && st.fearBefore > st.fearAfter + 0.4 ->
                            "Ton alarme intérieure surestime le danger d'environ ${fmt(st.fearBefore - st.fearAfter)} points. La prochaine fois qu'elle sonne, souviens-toi de ce chiffre."
                        st.feared > 0 && st.happened * 2 < st.feared -> "La plupart de tes catastrophes ne sont jamais arrivées. Ton cerveau te protège… un peu trop."
                        else -> "Continue à noter : plus il y a d'expériences, plus le bilan dit vrai."
                    }
                    addView(ui.text(msg, 14.5f, 0xF0FFFFFF.toInt()), ui.lp(top = 8))
                }
            }
            ui.addButton(this, ui.primaryButton("+ Nouvelle expérience") { a.go(ExperimentScreen(com.discolow.elan.data.Experiment(source = "Expérience libre"))) }, top = 16)

            val pending = list.filter { !it.finished }
            if (pending.isNotEmpty()) {
                ui.label(this, "À vivre", "Tu as écrit ta prédiction. Il reste à voir ce qui se passe vraiment.")
                pending.forEach { x -> ui.row(this, x.what.ifBlank { "Expérience" }, x.source, ui.pill("À vivre", c.violet), top = 8) { a.go(ExperimentScreen(x)) } }
            }
            val done = list.filter { it.finished }
            if (done.isNotEmpty()) {
                ui.label(this, "Vécues")
                done.forEach { x ->
                    val detail = buildString {
                        append(x.source)
                        if (x.fearBefore >= 0 && x.fearAfter >= 0) append(" · peur ${x.fearBefore} → ${x.fearAfter}")
                    }
                    val tag = when (x.happened) {
                        0 -> ui.pill("Rien de grave", c.green)
                        1 -> ui.pill("En partie", c.warn)
                        2 -> ui.pill("Arrivé", c.primary)
                        else -> null
                    }
                    ui.row(this, x.what.ifBlank { "Expérience" }, detail, tag, top = 8) { a.go(ExperimentScreen(x)) }
                }
            }

            val answers = (1..Program.size).mapNotNull { n -> a.store.entry(n).answer.takeIf { it.isNotBlank() }?.let { n to it } }
            if (answers.isNotEmpty()) {
                ui.label(this, "Mes réponses au programme", top = 24)
                answers.forEach { (n, t) ->
                    val card = ui.card(this, "Jour $n · ${Program.day(n).title}", Program.day(n).question)
                    card.addView(ui.text(t, 15f))
                    (card.parent as View).setOnClickListener { a.go(DayScreen(n)) }
                }
            }
        }
    }

    private fun fmt(v: Double) = String.format(Locale.FRANCE, "%.1f", v).removeSuffix(",0")
}

/** Questionnaire « indice il faut ». */
class TestScreen(private val onboarding: Boolean = false) : Screen() {
    private val answers = IntArray(Pools.testItems.size)
    private var result: Int? = null

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        result?.let { return resultPage(a, it) }
        return ui.page("Ton indice « il faut »", step = "12 questions · 2 minutes", onBack = if (onboarding) null else ({ a.back() })) {
            ui.para(this, "Pour chaque phrase : à quelle fréquence est-ce vrai pour toi, ces dernières semaines ? Il n'y a pas de bonne réponse. (Si tu cherches la « bonne » réponse : tu viens d'attraper un « il faut ».)")
            val go = ui.primaryButton("Voir mon résultat") {}
            Pools.testItems.forEachIndexed { i, q ->
                val card = ui.card(this)
                card.addView(ui.text("${i + 1}. $q", 15.5f, bold = true))
                card.addView(ui.chipsSingle(Pools.testScale, Pools.testScale.getOrNull(answers[i] - 1)) { v ->
                    answers[i] = Pools.testScale.indexOf(v) + 1
                    go.alpha = if (answers.all { it > 0 }) 1f else 0.5f
                }, ui.lp(top = 10))
            }
            go.alpha = if (answers.all { it > 0 }) 1f else 0.5f
            go.setOnClickListener {
                val missing = answers.indexOfFirst { it == 0 }
                if (missing >= 0) {
                    AlertDialog.Builder(a).setMessage("Il reste la question ${missing + 1}. (Tu peux aussi répondre « Parfois » si tu ne sais pas.)").setPositiveButton("OK", null).show()
                    return@setOnClickListener
                }
                val s = Pools.score(answers.toList())
                a.store.addTest(s)
                result = s
                a.render()
            }
            ui.addButton(this, go, top = 20)
            if (onboarding) ui.addButton(this, ui.secondaryButton("Passer (c'est ton droit)", c.muted) { a.replace(ReminderSetupScreen()) })
        }
    }

    private fun resultPage(a: MainActivity, s: Int): View {
        val ui = a.ui
        val c = ui.c
        val (title, text) = Pools.level(s)
        val tests = a.store.tests
        return ui.page("Ton indice « il faut »", onBack = if (onboarding) null else ({ a.back() })) {
            val card = ui.card(this)
            card.addView(GaugeView(a, s, c.soft), LinearLayout.LayoutParams(ui.dp(220), LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })
            card.addView(ui.text("$s", 46f, c.primary, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = -ui.dp(30) / 3))
            card.addView(ui.muted("sur 100", 13f).apply { gravity = Gravity.CENTER })
            card.addView(ui.text(title, 20f, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 12))
            card.addView(ui.text(text, 15f).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            if (tests.size >= 2) {
                val first = tests.first().score
                val diff = first - s
                ui.notice(this, when {
                    diff > 0 -> "Depuis ta première mesure ($first), ton indice a baissé de $diff points. Les « il faut » ont perdu du terrain."
                    diff == 0 -> "Même score qu'à ta première mesure ($first). Le changement prend parfois plus de temps que les chiffres : regarde aussi ton carnet."
                    else -> "Un peu plus haut qu'à ta première mesure ($first). Ça arrive : quand on commence à voir ses règles, on les remarque partout. Ça ne veut pas dire qu'elles ont grandi."
                }, if (diff > 0) c.green else c.violet)
                val hist = ui.card(this, "Historique")
                val f = SimpleDateFormat("d MMM yyyy", Locale.FRANCE)
                tests.forEach { t -> hist.addView(ui.text("${f.format(Date(t.date))} : ${t.score} / 100", 14.5f), ui.lp(top = 4)) }
            }
            addView(ui.muted("Un repère personnel, pas un diagnostic : ce questionnaire a été écrit pour cette appli, il n'a pas été validé scientifiquement.", 12.5f), ui.lp(top = 14))
            ui.addButton(this, ui.primaryButton(if (onboarding) "Continuer" else "Retour") { if (onboarding) a.replace(ReminderSetupScreen()) else a.back() }, top = 20)
        }
    }
}

/** Réglages, explications et sources. */
class SettingsScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val s = a.store
        return ui.page("Réglages", onBack = { a.back() }) {
            val r = ui.card(this, "Rappels")
            r.addView(ui.switchRow("Le défi du jour", "Un rappel avec le défi du jour du programme.", s.reminderOn) { s.reminderOn = it; Scheduler.schedule(a) })
            r.addView(timeRow(a))
            r.addView(ui.choices("Questions surprises", "À des heures imprévues entre 10 h et 20 h 30.", listOf(0 to "Aucune", 1 to "1 par jour", 2 to "2", 3 to "3"), s.nudges) { s.nudges = it; Scheduler.schedule(a) })
            if (!Scheduler.canNotify(a)) r.addView(ui.secondaryButton("Autoriser les notifications") { a.askNotifications() }, ui.lp(top = 8))

            val p = ui.card(this, "Programme")
            p.addView(ui.switchRow("Tous les jours ouverts", "Sans attendre le lendemain pour le jour suivant.", s.freeMode) { s.freeMode = it })
            p.addView(ui.secondaryButton("Recommencer le programme") {
                AlertDialog.Builder(a).setMessage("Recommencer au jour 1 ? Tes réponses aux jours seront effacées. Ton règlement, tes envies, ton carnet et tes questionnaires sont gardés.")
                    .setPositiveButton("Recommencer") { _, _ -> (1..Program.size).forEach { s.saveEntry(it, com.discolow.elan.data.DayEntry()) }; a.home() }
                    .setNegativeButton("Annuler", null).show()
            }, ui.lp(top = 8))

            val w = ui.card(this, "Pourquoi ça marche")
            ui.para(w, "Élan reprend des techniques utilisées en thérapie, transformées en petits défis :", top = 0)
            for (line in explanations) w.addView(ui.text("•  $line", 14.5f), ui.lp(top = 8))
            ui.notice(w, "Élan ne remplace pas un ou une psychologue. Si ces « il faut » te font vraiment souffrir, si tu te sens à bout ou si tu as des idées noires, parles-en à ton médecin ou appelle le 3114 (numéro national de prévention du suicide, gratuit, 24 h/24).", c.violet)

            val src = ui.card(this, "Sources citées dans l'appli")
            for (line in sources) src.addView(ui.muted(line, 12.5f), ui.lp(top = 6))

            val d = ui.card(this, "Mes données")
            d.addView(ui.muted("Tout reste sur ce téléphone. Rien n'est envoyé nulle part.", 13.5f))
            d.addView(ui.secondaryButton("Tout effacer", c.danger) {
                AlertDialog.Builder(a).setMessage("Effacer toutes tes données (programme, règlement, envies, carnet, questionnaires) ?")
                    .setPositiveButton("Tout effacer") { _, _ -> s.clear(); Scheduler.schedule(a); a.recreate() }
                    .setNegativeButton("Annuler", null).show()
            }, ui.lp(top = 10))
            addView(ui.muted("Élan ${versionName(a)}", 12f).apply { gravity = Gravity.CENTER }, ui.lp(top = 18))
        }
    }

    private fun versionName(a: MainActivity) = runCatching { a.packageManager.getPackageInfo(a.packageName, 0).versionName }.getOrNull() ?: ""

    companion object {
        /** Ligne « heure du rappel », qui ouvre un sélecteur d'heure. */
        fun timeRow(a: MainActivity): View {
            val ui = a.ui
            val s = a.store
            fun label() = "%d h %02d".format(s.reminderMinutes / 60, s.reminderMinutes % 60)
            val row = ui.horizontal { setPadding(0, ui.dp(8), 0, ui.dp(8)) }
            val texts = ui.vertical()
            texts.addView(ui.text("Heure du défi du jour", 15f, bold = true))
            texts.addView(ui.muted("Touche pour changer.", 13f))
            row.addView(texts, ui.lp(0, weight = 1f))
            val value = ui.pill(label(), ui.c.primary).apply { textSize = 15f; setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8)) }
            row.addView(value)
            row.setOnClickListener {
                TimePickerDialog(a, { _, h, m ->
                    s.reminderMinutes = h * 60 + m
                    value.text = label()
                    Scheduler.schedule(a)
                }, s.reminderMinutes / 60, s.reminderMinutes % 60, true).show()
            }
            return row
        }

        val explanations = listOf(
            "Repérer et compter ses pensées automatiques (thérapies cognitives et comportementales) : on ne peut pas changer une règle qu'on ne voit pas.",
            "Questionner les « il faut » : Karen Horney parlait de « tyrannie des il faut », Albert Ellis des exigences absolues qu'on s'impose. Les transformer en préférences les rend plus souples.",
            "Prendre de la distance avec ses pensées (« j'ai la pensée que… ») et s'orienter vers ses valeurs : thérapie d'acceptation et d'engagement (ACT).",
            "Expériences comportementales : prédire, essayer, comparer. C'est l'une des façons les plus efficaces de changer une croyance, parce que le cerveau croit ce qu'il vit.",
            "Petites infractions volontaires et travail « à 80 % » : exercices des programmes de traitement du perfectionnisme.",
            "Exercices « d'attaque de la honte » (Albert Ellis) : faire exprès un petit truc décalé pour découvrir que le ridicule ne tue pas.",
            "Motivation choisie plutôt qu'imposée : selon la théorie de l'autodétermination (Deci et Ryan), agir par culpabilité ou pression intérieure épuise, agir par choix nourrit.",
            "Bienveillance envers soi (Kristin Neff) : elle aide à rebondir après un échec bien mieux que la sévérité.",
        )

        val sources = listOf(
            "Gilovich, Medvec et Savitsky (2000). The spotlight effect in social judgment. Journal of Personality and Social Psychology. (Jour 10)",
            "Gilovich et Medvec (1995). The experience of regret: What, when, and why. Psychological Review. (Jour 18)",
            "Ware, B. (2012). The Top Five Regrets of the Dying. Témoignage d'une infirmière en soins palliatifs, pas une étude. (Jour 18)",
            "Flynn et Lake (2008). « If you need help, just ask »: Underestimating compliance with direct requests for help. JPSP. (Jour 25)",
            "Schwartz et al. (2002). Maximizing versus satisficing: Happiness is a matter of choice. JPSP. (Jour 30)",
            "Gollwitzer et Sheeran (2006). Implementation intentions and goal achievement: A meta-analysis. Advances in Experimental Social Psychology. (Jour 37)",
            "Breines et Chen (2012). Self-compassion increases self-improvement motivation. Personality and Social Psychology Bulletin. (Jour 38)",
            "Egan, Wade, Shafran et Antony (2014). Cognitive-Behavioral Treatment of Perfectionism. Guilford. (Semaine 4)",
            "Bennett-Levy et al. (2004). Oxford Guide to Behavioural Experiments in Cognitive Therapy. (Carnet)",
            "Hayes, Strosahl et Wilson (2012). Acceptance and Commitment Therapy. Guilford. (Jours 6, 17)",
            "Ryan et Deci (2000). Self-determination theory and the facilitation of intrinsic motivation. American Psychologist.",
        )
    }
}
