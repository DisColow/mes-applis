package com.discolow.elan.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.discolow.elan.data.Day
import com.discolow.elan.data.DayState
import com.discolow.elan.data.Experiment
import com.discolow.elan.data.Level
import com.discolow.elan.data.Program
import com.discolow.elan.data.Store
import com.discolow.elan.data.Tool

/** Les 6 semaines et leurs 42 jours. */
class ProgramScreen : Screen() {
    override val refreshOnResume = true

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val states = a.store.states()
        return ui.page("Le programme", onBack = { a.back() }) {
            val done = states.count { it == DayState.DONE }
            val skipped = states.count { it == DayState.SKIPPED }
            ui.para(this, "Six semaines, un défi par jour. Un nouveau jour s'ouvre le lendemain du précédent, pour laisser au défi le temps d'être vécu. $done fait${if (done > 1) "s" else ""}, $skipped passé${if (skipped > 1) "s" else ""}.")
            for (w in Program.weeks) {
                val card = ui.card(this, "Semaine ${w.n} · ${w.title}", w.subtitle)
                for (d in Program.days.filter { it.week == w.n }) {
                    val st = states[d.n - 1]
                    val tag = when (st) {
                        DayState.DONE -> ui.pill("Fait", c.green)
                        DayState.SKIPPED -> ui.pill("Passé", c.muted)
                        DayState.OPEN -> ui.pill("Ouvert", c.primary, filled = true)
                        DayState.LOCKED -> ui.pill("Bientôt", c.muted)
                    }
                    val r = ui.row(card, "${d.n}. ${d.title}", if (d.bilan) "Bilan de la semaine" else null, tag, top = 8,
                        onClick = if (st == DayState.LOCKED) null else ({ a.go(DayScreen(d.n)) }))
                    if (st == DayState.LOCKED) r.alpha = 0.55f
                }
            }
            if (!a.store.freeMode) {
                ui.notice(this, "Tu veux tout voir maintenant, sans attendre ? Tu as le droit. C'est même un bon exercice : décider toi-même de ton rythme.", c.violet, top = 18)
                ui.addButton(this, ui.secondaryButton("Ouvrir tous les jours") { a.store.freeMode = true; a.render() })
            }
        }
    }
}

/** Un jour du programme : le déclic, le défi (doux / normal / osé), l'expérience éventuelle, la réponse. */
class DayScreen(val n: Int) : Screen() {
    private val day: Day = Program.day(n)
    private var entry: com.discolow.elan.data.DayEntry? = null
    private var exp: Experiment? = null

    private fun load(a: MainActivity) {
        if (entry != null) return
        val e = a.store.entry(n)
        entry = e
        if (day.experiment) exp = a.store.experiment(e.experimentId) ?: Experiment(source = "Jour $n · ${day.title}")
    }

    private fun defiFor(level: Level) = when (level) {
        Level.DOUX -> day.doux ?: day.defi
        Level.OSE -> day.ose ?: day.defi
        Level.MOYEN -> day.defi
    }

    private fun save(a: MainActivity) {
        val e = entry ?: return
        exp?.let { x ->
            x.what = defiFor(e.level)
            if (x.fear.isNotBlank() || x.fearBefore >= 0 || x.finished) {
                a.store.saveExperiment(x)
                e.experimentId = x.id
            }
        }
        a.store.saveEntry(n, e)
    }

    override fun onPause(a: MainActivity) = save(a)
    override fun onLeave(a: MainActivity) = save(a)

    override fun build(a: MainActivity): View {
        load(a)
        val ui = a.ui
        val c = ui.c
        val e = entry!!
        val week = Program.week(day.week)
        return ui.page(day.title, step = "Jour $n · ${week.title}", onBack = { a.back() }) {
            if ((n - 1) % 7 == 0) {
                ui.hero(this, top = 10) {
                    addView(ui.text("SEMAINE ${week.n} · ${week.subtitle.uppercase()}", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f })
                    addView(ui.text(week.intro, 15.5f, Color.WHITE), ui.lp(top = 6))
                }
            }

            val declic = ui.card(this, "Le déclic", tint = c.soft)
            declic.addView(ui.text(day.declic, 16f))

            val defi = ui.card(this, "Ton défi")
            val defiText = ui.text(defiFor(e.level), 16.5f, bold = true)
            if (day.doux != null || day.ose != null) {
                val opts = buildList {
                    if (day.doux != null) add(Level.DOUX to "Doux")
                    add(Level.MOYEN to "Normal")
                    if (day.ose != null) add(Level.OSE to "Osé")
                }
                defi.addView(ui.choices("Choisis ta version", "Aucune n'est « la bonne ». Choisir, c'est déjà l'exercice.", opts, e.level) {
                    e.level = it
                    defiText.text = defiFor(it)
                })
            }
            defi.addView(defiText, ui.lp(top = 10))
            day.tool?.let { t -> defi.addView(ui.secondaryButton(t.label) { save(a); open(a, t) }, ui.lp(top = 14)) }

            exp?.let { x -> experimentCards(a, this, x) }

            val ans = ui.card(this, "Ta réponse", day.question)
            ans.addView(ui.field("Écris ce qui te vient, même en vrac. Ou rien : c'est permis.", e.answer, lines = 3) { e.answer = it }, ui.lp(top = 4))

            if (e.closedOn < 0) {
                ui.addButton(this, ui.primaryButton("C'est fait") { close(a, true) }, top = 22)
                ui.addButton(this, ui.secondaryButton("Je passe ce jour", c.muted) { close(a, false) }, top = 10)
                addView(ui.muted("Passer n'est pas rater : c'est choisir. Le jour suivant s'ouvrira demain dans les deux cas.", 12.5f).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            } else {
                val row = ui.horizontal { gravity = Gravity.CENTER }
                row.addView(ui.pill(if (e.done) "Fait" else "Passé", if (e.done) c.green else c.muted))
                addView(row, ui.lp(top = 18))
                if (!e.done) ui.addButton(this, ui.secondaryButton("Finalement, je l'ai fait") { e.done = true; save(a); a.render() })
                ui.addButton(this, ui.primaryButton("Enregistrer") { save(a); a.back() }, top = 12)
            }
        }
    }

    private fun close(a: MainActivity, done: Boolean) {
        val e = entry!!
        e.done = done
        e.closedOn = Store.today()
        save(a)
        a.replace(CelebrateScreen(n, done, exp?.takeIf { it.fearBefore >= 0 && it.fearAfter >= 0 }))
    }

    companion object {
        fun open(a: MainActivity, t: Tool) {
            if (t == Tool.COUNTER) { a.home(); return }
            a.go(when (t) {
                Tool.COUNTER -> HomeScreen()
                Tool.TRANSLATOR -> TranslatorScreen()
                Tool.RULES -> RulesScreen()
                Tool.WISHES -> WishesScreen()
                Tool.VALUES, Tool.COMPASS -> CompassScreen()
                Tool.JOURNAL -> JournalScreen()
                Tool.DICE -> DiceScreen()
                Tool.TEST -> TestScreen()
                Tool.RIGHTS -> RightsScreen()
            })
        }

        /** Les deux cartes d'une expérience : avant (ce que je crains), après (ce qui s'est passé). */
        fun experimentCards(a: MainActivity, parent: LinearLayout, x: Experiment) {
            val ui = a.ui
            val c = ui.c
            val before = ui.card(parent, "Avant : ce que je crains", "Écris ta prédiction avant d'y aller. C'est elle qu'on va comparer à la réalité.")
            before.addView(ui.field("Qu'est-ce qui va se passer, d'après la petite voix ?", x.fear, lines = 2) { x.fear = it }, ui.lp(top = 4))
            before.addView(ui.text("Ma peur, avant", 14.5f, bold = true), ui.lp(top = 14))
            before.addView(ui.scale(0, 10, x.fearBefore, "Aucune", "Panique", ::fearLabel) { x.fearBefore = it }, ui.lp(top = 6))

            val after = ui.card(parent, "Après : ce qui s'est vraiment passé")
            after.addView(ui.field("Les faits, juste les faits.", x.outcome, lines = 2) { x.outcome = it })
            after.addView(ui.text("Ma peur, pendant", 14.5f, bold = true), ui.lp(top = 14))
            after.addView(ui.scale(0, 10, x.fearAfter, "Aucune", "Panique", ::fearLabel) { x.fearAfter = it }, ui.lp(top = 6))
            after.addView(ui.choices("Ce que je craignais est-il arrivé ?", null, listOf(0 to "Non", 1 to "En partie", 2 to "Oui"), x.happened) { x.happened = it }, ui.lp(top = 8))
            after.addView(ui.field("Ce que j'en retiens…", x.learned, lines = 2) { x.learned = it }, ui.lp(top = 8))
        }

        fun fearLabel(v: Int) = when (v) {
            0 -> "Aucune peur"
            in 1..3 -> "Un peu tendu·e"
            in 4..6 -> "Nettement mal à l'aise"
            in 7..8 -> "Très peur"
            else -> "Panique"
        }
    }
}

/** Juste après avoir fait (ou passé) un jour : une phrase qui marque le coup. */
class CelebrateScreen(private val n: Int, private val done: Boolean, private val exp: Experiment?) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        return ui.page(if (done) "Fait." else "Passé.", step = "Jour $n", onBack = { a.back() }) {
            ui.hero(this, top = 14) {
                addView(ui.text(if (done) "Et c'est toi qui l'as choisi." else "Tu n'as pas raté. Tu as décidé.", 22f, Color.WHITE, bold = true))
                addView(ui.text(
                    if (done) quotes[n % quotes.size]
                    else "Dire « pas aujourd'hui » à un défi, c'est exactement ce que ton règlement intérieur t'interdit d'habitude. Le jour suivant s'ouvre demain.",
                    15.5f, Color.WHITE,
                ), ui.lp(top = 10))
            }
            exp?.let { x ->
                val card = ui.card(this, "Ton cerveau avait prévu…")
                val row = ui.horizontal()
                row.addView(ui.stat("${x.fearBefore}/10", "peur prévue", c.violet), ui.lp(0, weight = 1f))
                row.addView(ui.text("→", 24f, c.muted), ui.lp(ViewGroupWrap))
                row.addView(ui.stat("${x.fearAfter}/10", "peur vécue", c.primary), ui.lp(0, weight = 1f))
                card.addView(row)
                val diff = x.fearBefore - x.fearAfter
                card.addView(ui.muted(when {
                    diff > 0 -> "La réalité a fait $diff point${if (diff > 1) "s" else ""} de moins que la prédiction. Note-le : c'est la preuve que ton alarme sonne trop fort."
                    diff == 0 -> "Prédiction juste cette fois. Et tu l'as fait quand même : c'est ça, le courage."
                    else -> "Plus dur que prévu. Ça arrive, et tu l'as traversé. C'est noté dans le carnet."
                }, 14f), ui.lp(top = 10))
            }
            val next = Program.current(a.store.states())
            if (n == Program.size) ui.notice(this, "C'était le dernier jour du programme. Bravo. La suite n'a pas de règlement.", c.green, top = 16)
            else if (next == null) ui.para(this, "Le jour ${n + 1} s'ouvrira demain.", top = 16)
            ui.addButton(this, ui.primaryButton("Retour à l'accueil") { a.home() }, top = 20)
            if (next != null) ui.addButton(this, ui.secondaryButton("Jour $next") { a.replace(DayScreen(next)) })
        }
    }

    companion object {
        const val ViewGroupWrap = LinearLayout.LayoutParams.WRAP_CONTENT
        val quotes = listOf(
            "Chaque défi fait est un article de ton règlement qui perd un peu de son autorité.",
            "Ton cerveau vient de recevoir une donnée qu'il n'avait pas : « je l'ai fait, et ça va ».",
            "Le « je veux » est un muscle. Tu viens de faire une répétition.",
            "Pas besoin que ce soit parfait. C'est fait, et c'est mieux que parfait.",
            "Tu viens de voter pour la personne que tu veux être.",
            "Une petite infraction aujourd'hui, une grande liberté demain.",
            "Remarque ce que ça fait. C'est ça, une décision qui vient de toi.",
        )
    }
}
