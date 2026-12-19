package com.discolow.elan.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.discolow.elan.data.DayState
import com.discolow.elan.data.Pools
import com.discolow.elan.data.Program
import com.discolow.elan.data.Store
import com.discolow.elan.notif.Scheduler

/** Accueil : le défi du jour, le compteur d'« il faut », les outils. */
class HomeScreen : Screen() {
    override val refreshOnResume = true

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val c = ui.c
        val store = a.store
        val today = Store.today()
        val states = store.states(today)
        val current = Program.current(states)
        return ui.page("Élan", onBack = null) {
            addView(ui.muted("Moins de « il faut ». Plus de « je veux ».", 14.5f), ui.lp(top = 0))

            // ——— Boussole + défi du jour ———
            ui.hero(this, top = 16) {
                val compass = store.compass
                if (compass.isNotBlank()) {
                    addView(ui.text("MA BOUSSOLE", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f })
                    addView(ui.text(compass, 16.5f, Color.WHITE, bold = true), ui.lp(top = 4))
                    addView(View(a).apply { setBackgroundColor(0x44FFFFFF) }, ui.lp(h = ui.dp(1), top = 14))
                }
                val done = states.count { it == DayState.DONE }
                when {
                    current != null -> {
                        val d = Program.day(current)
                        addView(ui.text("JOUR $current SUR ${Program.size} · ${Program.week(d.week).title.uppercase()}", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.08f }, ui.lp(top = if (compass.isBlank()) 0 else 14))
                        addView(ui.text(d.title, 22f, Color.WHITE, bold = true), ui.lp(top = 4))
                        addView(ui.text(d.defi, 14.5f, 0xF0FFFFFF.toInt()).apply { maxLines = 3; ellipsize = android.text.TextUtils.TruncateAt.END }, ui.lp(top = 6))
                        addView(whiteButton(a, if (store.entry(current).answer.isBlank()) "Voir le défi du jour" else "Reprendre le défi") { a.go(DayScreen(current)) }, ui.lp(top = 16))
                    }
                    Program.finished(states) -> {
                        addView(ui.text("PROGRAMME TERMINÉ", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f }, ui.lp(top = if (compass.isBlank()) 0 else 14))
                        addView(ui.text("Tu as fait les ${Program.size} jours. La suite, c'est toi qui l'écris.", 19f, Color.WHITE, bold = true), ui.lp(top = 4))
                        addView(whiteButton(a, "Lancer le dé") { a.go(DiceScreen()) }, ui.lp(top = 16))
                    }
                    else -> {
                        addView(ui.text("JOUR SUIVANT DEMAIN", 11.5f, 0xDDFFFFFF.toInt(), bold = true).apply { letterSpacing = 0.1f }, ui.lp(top = if (compass.isBlank()) 0 else 14))
                        addView(ui.text("Défi du jour bouclé. Laisse-le infuser.", 20f, Color.WHITE, bold = true), ui.lp(top = 4))
                        addView(ui.text("Le prochain jour s'ouvre demain. D'ici là, tu peux lancer le dé… ou ne rien faire du tout. Les deux sont permis.", 14.5f, 0xF0FFFFFF.toInt()), ui.lp(top = 6))
                        addView(whiteButton(a, "Lancer le dé") { a.go(DiceScreen()) }, ui.lp(top = 16))
                    }
                }
                if (done > 0) {
                    addView(ProgressBar(a, done, Program.size), ui.lp(h = ui.dp(6), top = 16))
                }
            }

            // ——— Compteur ———
            counter(a, this)

            ui.label(this, "Tes outils", top = 22)
            ui.grid(this, listOf(
                ui.tile(Icon.TRANSLATE, "Traducteur", "Il faut → je veux") { a.go(TranslatorScreen()) },
                ui.tile(Icon.DICE, "Le dé", "Un défi au hasard") { a.go(DiceScreen()) },
                ui.tile(Icon.RULES, "Mon règlement", rulesCount(store)) { a.go(RulesScreen()) },
                ui.tile(Icon.WISHES, "Mes envies", wishesCount(store)) { a.go(WishesScreen()) },
                ui.tile(Icon.JOURNAL, "Carnet", "Peur prévue / vécue") { a.go(JournalScreen()) },
                ui.tile(Icon.PROGRAM, "Le programme", "6 semaines, 42 jours") { a.go(ProgramScreen()) },
                ui.tile(Icon.COMPASS, "Ma boussole", "Valeurs, droits") { a.go(CompassScreen()) },
                ui.tile(Icon.TEST, "Indice « il faut »", testLine(store)) { a.go(TestScreen()) },
            ))
            addView(ui.secondaryButton("Réglages et explications", c.muted) { a.go(SettingsScreen()) }, ui.lp(top = 18))
            if (!Scheduler.canNotify(a) && (store.reminderOn || store.nudges > 0)) {
                ui.notice(this, "Les notifications sont bloquées : tu ne recevras ni le défi du jour, ni les questions surprises. Touche ici pour les autoriser.", top = 12)
                (getChildAt(childCount - 1)).setOnClickListener { a.askNotifications() }
            }
        }
    }

    private fun rulesCount(s: Store): String {
        val r = s.rules
        if (r.isEmpty()) return "À écrire"
        val ab = r.count { it.verdict == com.discolow.elan.data.Verdict.ABOLISHED }
        return "${r.size} règle${if (r.size > 1) "s" else ""}" + if (ab > 0) " · $ab abolie${if (ab > 1) "s" else ""}" else ""
    }

    private fun wishesCount(s: Store): String = s.wishes.size.let { if (it == 0) "À lister" else "$it envie${if (it > 1) "s" else ""}" }

    private fun testLine(s: Store): String {
        val t = s.tests
        return when {
            t.isEmpty() -> "Mesurer"
            t.size == 1 -> "${t[0].score} / 100"
            else -> "${t.first().score} → ${t.last().score}"
        }
    }

    /** Le compteur d'« il faut » attrapés aujourd'hui, mis à jour sur place. */
    private fun counter(a: MainActivity, parent: LinearLayout) {
        val ui = a.ui
        val c = ui.c
        val today = Store.today()
        val card = ui.card(parent, "« Il faut » attrapés aujourd'hui", "Chaque fois que tu en repères un (ou un « je dois », un « ça ne se fait pas »), touche +1. Les repérer, c'est déjà s'en détacher.")
        val row = ui.horizontal()
        val number = ui.text("${a.store.count(today)}", 44f, c.primary, bold = true)
        row.addView(number, ui.lp(ui.dp(90).coerceAtLeast(0), weight = 0f).apply { width = LinearLayout.LayoutParams.WRAP_CONTENT })
        val bars = LinearLayout(a)
        row.addView(bars, ui.lp(0, ui.dp(44), weight = 1f).apply { leftMargin = ui.dp(16); rightMargin = ui.dp(8) })
        fun redraw() {
            number.text = "${a.store.count(today)}"
            bars.removeAllViews()
            bars.addView(BarsView(a, a.store.counts(today, 14), c.primary, c.muted), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        }
        redraw()
        val minus = ui.text("−", 22f, c.muted, bold = true).apply {
            gravity = Gravity.CENTER
            background = ui.rounded(c.soft, 22, c.outline)
            contentDescription = "Enlever un"
            setOnClickListener { a.store.setCount(today, a.store.count(today) - 1); redraw() }
        }
        row.addView(minus, android.widget.LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)).apply { rightMargin = ui.dp(8) })
        val plus = ui.text("+1", 18f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = ui.brand(22)
            contentDescription = "J'ai attrapé un il faut"
            setOnClickListener { a.store.setCount(today, a.store.count(today) + 1); redraw() }
        }
        row.addView(plus, android.widget.LinearLayout.LayoutParams(ui.dp(64), ui.dp(44)))
        card.addView(row, ui.lp(top = 4))
        card.addView(ui.muted("Les 14 derniers jours", 11.5f), ui.lp(top = 4))
    }

    companion object {
        fun whiteButton(a: MainActivity, t: String, onClick: () -> Unit): TextView = a.ui.text(t, 15.5f, 0xFFD9483E.toInt(), bold = true).apply {
            gravity = Gravity.CENTER
            background = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33D9483E), a.ui.rounded(Color.WHITE, 24), null)
            setPadding(a.ui.dp(18), a.ui.dp(13), a.ui.dp(18), a.ui.dp(13))
            setOnClickListener { onClick() }
        }
    }
}

/** Fine barre de progression blanche (dans le bandeau). */
class ProgressBar(ctx: android.content.Context, private val done: Int, private val total: Int) : View(ctx) {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(cv: android.graphics.Canvas) {
        val r = height / 2f
        p.color = 0x44FFFFFF
        cv.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, p)
        p.color = Color.WHITE
        cv.drawRoundRect(0f, 0f, width * done.toFloat() / total, height.toFloat(), r, r, p)
    }
}

/** Première ouverture : trois pages d'accueil, puis le questionnaire et les rappels. */
class WelcomeScreen : Screen() {
    private var step = 0

    private val pages = listOf(
        Triple("Bienvenue dans Élan",
            "Tu vis peut-être sous un règlement que tu as écrit toi-même, sans t'en rendre compte. Des centaines d'articles : « il faut », « je dois », « ça ne se fait pas », « pas avant d'avoir fini »…",
            "Ce règlement a sûrement servi, un jour. Aujourd'hui, il décide à ta place. Élan t'aide à le lire, à le juger, et à le réécrire, en six semaines de petits défis concrets."),
        Triple("Règle n°1 : il n'y a pas de règle",
            "Oui, c'est un paradoxe. Le plus grand risque, pour toi, serait de transformer cette appli en un nouvel « il faut » : « il faut que je fasse mon défi », « il faut que je réussisse ce programme ».",
            "Donc ici, rien n'est obligatoire. Tu peux sauter un jour, choisir la version douce, tout ouvrir d'un coup, abandonner, revenir. Chaque fois que tu choisis, tu t'entraînes déjà."),
        Triple("Comment ça marche",
            "Un défi par jour pendant 42 jours, en six étapes : repérer tes « il faut », les questionner, retrouver tes « je veux », enfreindre en douceur, oser l'initiative, vivre en « je veux ». Chaque défi a une version douce, normale et osée : c'est toi qui choisis.",
            "Et des outils pour tous les jours : un compteur d'« il faut », un traducteur « il faut → je veux », ton règlement intérieur, le dé qui décide pour toi, un carnet qui compare la peur prévue à ce qui s'est vraiment passé. Pour commencer : mesurer ton indice « il faut »."),
    )

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val (title, p1, p2) = pages[step]
        return ui.page(title, step = "${step + 1} / ${pages.size}", onBack = if (step > 0) ({ step--; a.render() }) else null) {
            if (step == 0) {
                val logo = android.widget.ImageView(a).apply { setImageResource(com.discolow.elan.R.mipmap.ic_launcher) }
                addView(logo, LinearLayout.LayoutParams(ui.dp(96), ui.dp(96)).apply { topMargin = ui.dp(12); gravity = Gravity.CENTER_HORIZONTAL })
            }
            ui.para(this, p1, top = 16, size = 16.5f)
            ui.para(this, p2, top = 14, size = 16.5f)
            if (step == 1) ui.notice(this, "Élan s'appuie sur des méthodes reconnues (thérapies cognitives et comportementales, thérapie d'acceptation et d'engagement, travaux sur le perfectionnisme et l'auto-bienveillance). Il ne remplace pas un ou une psychologue : si c'est lourd au quotidien, parles-en aussi à un professionnel.", ui.c.violet, top = 18)
            addView(View(a), ui.lp(h = 0, weight = 1f))
            if (step < pages.size - 1) {
                ui.addButton(this, ui.primaryButton("Suivant") { step++; a.render() }, top = 24)
            } else {
                ui.addButton(this, ui.primaryButton("Mesurer mon indice « il faut »") { a.replace(TestScreen(onboarding = true)) }, top = 24)
                ui.addButton(this, ui.secondaryButton("Passer (c'est ton droit)", ui.c.muted) { a.replace(ReminderSetupScreen()) }, top = 10)
            }
        }
    }

    override fun onBack(a: MainActivity): Boolean {
        if (step > 0) { step--; a.render(); return true }
        a.finish(); return true
    }
}

/** Dernière étape de l'accueil : choisir les rappels. */
class ReminderSetupScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.store
        return ui.page("Tes rappels", step = "Dernière étape", onBack = null) {
            ui.para(this, "Deux sortes de rappels, à régler comme tu veux (et à changer quand tu veux, dans les réglages) :", size = 16f)
            val card = ui.card(this)
            card.addView(ui.switchRow("Le défi du jour", "Un rappel le matin avec le défi du jour.", s.reminderOn) { s.reminderOn = it })
            card.addView(SettingsScreen.timeRow(a))
            card.addView(ui.choices("Questions surprises", "À des heures imprévues entre 10 h et 20 h 30 : « Là, maintenant, qu'est-ce que tu veux ? ». Pour sortir du pilote automatique.",
                listOf(0 to "Aucune", 1 to "1 par jour", 2 to "2", 3 to "3"), s.nudges) { s.nudges = it })
            addView(View(a), ui.lp(h = 0, weight = 1f))
            ui.addButton(this, ui.primaryButton("C'est parti") {
                s.onboarded = true
                Scheduler.schedule(a)
                a.askNotifications()
                a.home()
                if (Program.current(s.states()) == 1) a.go(DayScreen(1))
            }, top = 24)
        }
    }

    override fun onBack(a: MainActivity): Boolean { a.finish(); return true }
}

/** La boussole : phrase, valeurs, droits. */
class CompassScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.store
        return ui.page("Ma boussole", onBack = { a.back() }) {
            ui.para(this, "Une règle est une cage : elle interdit. Une valeur est une boussole : elle indique une direction, sans jamais t'interdire de chemin.")

            val c1 = ui.card(this, "Ce que je veux vraiment, c'est…", "Ta phrase s'affiche en haut de l'accueil.")
            c1.addView(ui.field("… vivre plus léger, oser proposer, prendre du temps pour moi…", s.compass, lines = 2) { s.compass = it.trim() }, ui.lp(top = 4))

            val c2 = ui.card(this, "Mes valeurs", "Choisis-en trois (ou plus, c'est ton droit). Ce qui compte pour toi, pas ce qui devrait compter.")
            val chosen = s.values.toMutableSet()
            val counter = ui.muted("${chosen.size} choisie${if (chosen.size > 1) "s" else ""}", 13f)
            c2.addView(ui.chipsMulti(Pools.values, chosen) {
                s.values = Pools.values.filter { it in chosen }
                counter.text = "${chosen.size} choisie${if (chosen.size > 1) "s" else ""}"
            }, ui.lp(top = 4))
            c2.addView(counter, ui.lp(top = 8))

            RightsScreen.rightsCard(a, this)
        }
    }
}

/** Ma charte des droits, seule (ouverte depuis un jour du programme). */
class RightsScreen : Screen() {
    override fun build(a: MainActivity): View = a.ui.page("Ma charte des droits", onBack = { a.back() }) {
        a.ui.para(this, "Une règle commence par « il faut », « jamais », « toujours ». Un droit commence par « j'ai le droit de… ». La règle enferme, le droit ouvre.")
        rightsCard(a, this)
    }

    companion object {
        fun rightsCard(a: MainActivity, parent: LinearLayout) {
            val ui = a.ui
            val s = a.store
            val card = ui.card(parent, "Ma charte des droits", "Écrite par toi, pour toi, modifiable à tout moment. Touche un droit pour le retirer.")
            val list = ui.vertical()
            card.addView(list)
            fun redraw() {
                list.removeAllViews()
                s.rights.forEach { r ->
                    list.addView(ui.text("✓  $r", 15.5f, ui.c.text).apply {
                        setPadding(0, ui.dp(7), 0, ui.dp(7))
                        setOnClickListener { s.rights = s.rights - r; redraw() }
                    })
                }
                if (s.rights.isEmpty()) list.addView(ui.muted("Pas encore de droit écrit. Pioche dans les idées ci-dessous, ou écris le tien."))
            }
            redraw()
            var draft = ""
            val field = ui.field("J'ai le droit de…", "") { draft = it }
            card.addView(field, ui.lp(top = 10))
            card.addView(ui.secondaryButton("Ajouter ce droit") {
                val t = draft.trim()
                if (t.isNotEmpty() && t !in s.rights) { s.rights = s.rights + t; field.setText(""); redraw() }
            }, ui.lp(top = 8))
            card.addView(ui.muted("Idées :", 13f), ui.lp(top = 14))
            val flow = FlowLayout(a, ui.dp(8))
            Pools.rightsExamples.forEach { r ->
                flow.addView(ui.pill("+ ${r.removePrefix("J'ai le droit de ").removeSuffix(".")}", ui.c.violet).apply {
                    textSize = 13f
                    setPadding(ui.dp(12), ui.dp(7), ui.dp(12), ui.dp(7))
                    setOnClickListener { if (r !in s.rights) { s.rights = s.rights + r; redraw() } }
                })
            }
            card.addView(flow, ui.lp(top = 6))
        }
    }
}
