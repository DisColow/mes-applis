package com.discolow.bouclier.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.discolow.bouclier.Reminder
import com.discolow.bouclier.data.CardState
import com.discolow.bouclier.data.Escalation
import com.discolow.bouclier.data.Memory
import com.discolow.bouclier.data.PathStep
import com.discolow.bouclier.data.Plan
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.Recall
import kotlin.random.Random

val MEMORY_COLORS = intArrayOf(0xFF7C3AED.toInt(), 0xFF06B6D4.toInt())

/** Les études derrière le parcours mémoire (identifiants de Sources). */
val MEMORY_SOURCES = listOf("effet-test", "espacement", "techniques", "reapprendre", "generation", "entrelacement", "si-alors")

fun PathStep.colors(): IntArray = when (id) {
    "moquerie" -> Palette.LEARN
    "limite", "repartie" -> Palette.REPLY
    "escalade" -> ESCALATION_COLORS
    "proches" -> Palette.SOCIAL
    "attitudes" -> Palette.ATTITUDE
    "loi" -> Palette.RIGHTS
    "signes" -> Palette.FLIRT
    "aborder" -> Palette.APPROACH
    "refus" -> Palette.LOVE
    else -> Palette.DATING
}

/** Le titre d'une fiche (« RUBRIQUE/id » ou « ESC/id »). */
fun refTitle(ref: String): String? {
    val (kind, id) = ref.split("/", limit = 2)
    return if (kind == "ESC") Escalation.byId(id)?.title?.let { "Escalade : $it" }
    else runCatching { Kind.valueOf(kind).articles.firstOrNull { it.id == id }?.title }.getOrNull()
}

/** Termine une phrase par un point, sauf si elle finit déjà par une ponctuation. */
private fun dot(t: String) = if (t.endsWith("»") || t.endsWith(".") || t.endsWith("!") || t.endsWith("?")) t else "$t."

/** Un plan, des étapes ou les miens. */
private fun planOf(a: MainActivity, id: String): Plan? = Memory.plan(id) ?: a.store.userPlans.firstOrNull { it.second.id == id }?.second

/** Les cartes de la révision du jour. */
fun dailyCards(a: MainActivity): List<String> {
    val mine = a.store.userPlans.map { it.second.id }.toSet()
    return Memory.daily(a.store.cards, Reminder.today(), a.store.memLimit) { Memory.exists(it) || it in mine }
}

/** La ligne d'accès au parcours (accueil). */
fun memoryRow(a: MainActivity): View {
    val due = if (a.store.cards.isEmpty()) 0 else dailyCards(a).size
    val sub = if (due > 0) "$due carte${if (due > 1) "s" else ""} à revoir aujourd'hui · environ ${Memory.minutes(due)} min"
    else "Retenir pour de bon ce que tu apprends, avec des révisions espacées"
    return a.ui.row(IconView(a, Glyph.TARGET, MEMORY_COLORS), "Parcours mémoire", sub) { a.go(MemoryScreen()) }
}

/** Le parcours : la révision du jour, les étapes, les réglages. */
class MemoryScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val states = a.store.cards
        val mine = a.store.userPlans
        val today = Reminder.today()
        return ui.page("Parcours mémoire", kicker = "Retenir", onBack = { a.back() }) {
            addView(ui.muted("Pour retenir les enseignements de Panache, avec des méthodes étudiées par la recherche : se tester plutôt que relire, revoir au bon moment, mélanger les thèmes, et préparer ce que tu feras dans la vraie vie.", 14.5f), ui.lp(top = 4))

            // ——— Révision du jour ———
            val cards = dailyCards(a)
            val box = ui.vertical {
                background = ui.gradient(MEMORY_COLORS, 26)
                setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
            }
            box.addView(ui.overline("Révision du jour", 0xCCFFFFFF.toInt()))
            when {
                cards.isNotEmpty() -> {
                    box.addView(ui.text("${cards.size} carte${if (cards.size > 1) "s" else ""} · environ ${Memory.minutes(cards.size)} min", 24f, Color.WHITE, heavy = true), ui.lp(top = 6))
                    box.addView(ui.text("Les thèmes sont mélangés. Les cartes que tu connais bien reviendront de plus en plus tard.", 14.5f, 0xEEFFFFFF.toInt()), ui.lp(top = 6))
                    box.addView(ui.primaryButton("Commencer", intArrayOf(0x33FFFFFF, 0x33FFFFFF)) { a.go(ReviewScreen(cards, "Révision du jour")) }, ui.lp(top = 14))
                }
                states.isEmpty() -> {
                    box.addView(ui.text("Commence par la première étape", 22f, Color.WHITE, heavy = true), ui.lp(top = 6))
                    box.addView(ui.text("Une fois une étape commencée, ses cartes reviennent ici, chaque jour, au bon moment.", 14.5f, 0xEEFFFFFF.toInt()), ui.lp(top = 6))
                    box.addView(ui.primaryButton("Étape 1 : ${Memory.steps[0].title}", intArrayOf(0x33FFFFFF, 0x33FFFFFF)) { a.go(StepScreen(Memory.steps[0].id)) }, ui.lp(top = 14))
                }
                else -> {
                    val next = (1..60).firstOrNull { d -> states.values.any { it.due == today + d } }
                    box.addView(ui.text("Rien à revoir aujourd'hui", 22f, Color.WHITE, heavy = true), ui.lp(top = 6))
                    box.addView(ui.text(if (next == null) "Commence une nouvelle étape pour ajouter des cartes." else "Prochaine révision : ${dayName(next)}. Laisser passer du temps fait partie de la méthode.", 14.5f, 0xEEFFFFFF.toInt()), ui.lp(top = 6))
                }
            }
            addView(box, ui.lp(top = 14))

            // ——— Où j'en suis ———
            if (states.isNotEmpty()) {
                val acquired = states.values.count { it.acquired }
                val card = ui.card(this, "Où j'en suis", "$acquired notion${if (acquired > 1) "s" else ""} acquise${if (acquired > 1) "s" else ""} · ${states.size - acquired} en cours", top = 14)
                card.addView(forecast(a, Memory.forecast(states, today, 7)), ui.lp(top = 12))
            }

            // ——— Les étapes ———
            ui.section(this, "Les étapes", top = 22)
            // L'étape conseillée : la première pas encore commencée.
            val suggested = Memory.steps.firstOrNull { !Memory.progress(it, states, mine).started }
            Memory.steps.forEachIndexed { i, s ->
                val p = Memory.progress(s, states, mine)
                val badge = ui.text(if (p.done) "✓" else "${i + 1}", 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(s.colors(), 14)
                    if (!p.started) alpha = 0.55f
                }
                val sub = when {
                    p.done -> "Acquise · ${p.acquired} sur ${p.total}"
                    p.started -> "En cours · ${p.acquired} acquise${if (p.acquired > 1) "s" else ""} sur ${p.total}"
                    else -> "${p.total} cartes · ${s.goal}"
                }
                addView(ui.row(badge, s.title, if (s === suggested && !p.started) "Étape conseillée · $sub" else sub) { a.go(StepScreen(s.id)) }, ui.lp(top = 10))
            }

            // ——— Réglages ———
            ui.section(this, "Réglages", top = 22)
            val lim = ui.card(this, "Cartes par révision", "Au plus, chaque jour. Les cartes en trop attendent le lendemain.")
            lim.addView(ui.chips(listOf(5 to "5", 15 to "15", 30 to "30"), a.store.memLimit, MEMORY_COLORS) { a.store.memLimit = it; a.render() })
            val rem = ui.card(this, "Rappel quotidien", "Une notification à cette heure-là, seulement s'il y a des cartes à revoir.")
            rem.addView(ui.chips(listOf(-1 to "Aucun", 8 to "8 h", 12 to "12 h", 18 to "18 h", 20 to "20 h"), a.store.reminderHour, MEMORY_COLORS) { h ->
                a.store.reminderHour = h
                Reminder.schedule(a, h)
                if (h >= 0 && Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    a.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), MainActivity.REQUEST_NOTIF)
                }
                a.render()
            })

            // ——— Pourquoi ça marche ———
            ui.section(this, "Pourquoi ça marche", top = 22)
            val why = ui.card(this, null, null, top = 10)
            for ((t, d) in listOf(
                "Se tester plutôt que relire" to "Chercher la réponse dans sa mémoire la renforce bien plus que relire la fiche.",
                "Revoir au bon moment" to "Une carte réussie revient après 1, 3, 7, 16 puis 35 jours. Une carte ratée revient le lendemain.",
                "Réussir plusieurs fois" to "Une notion est « acquise » après 3 réussites, à des jours différents.",
                "Chercher avant de voir" to "Tu réfléchis à ta réponse avant de voir les choix : produire la réponse marque plus la mémoire.",
                "Mélanger les thèmes" to "La révision alterne les étapes : tu apprends à reconnaître quelle réponse va avec quelle situation.",
                "Se demander pourquoi" to "De temps en temps, on te demande d'expliquer pourquoi une réponse est la bonne.",
                "Prévoir « si… alors… »" to "Décider à l'avance quoi faire dans une situation aide à le faire vraiment, le jour venu.",
            )) {
                why.addView(ui.text(t, 15f, bold = true), ui.lp(top = 10))
                why.addView(ui.muted(d, 14f), ui.lp(top = 2))
            }
            ui.addButton(this, ui.secondaryButton("Les études") { a.go(SourcesScreen(MEMORY_SOURCES)) }, top = 14)
            ui.notice(this, "Retenir une phrase n'est pas encore réussir à la dire sur le moment : continue aussi le coaching à voix haute et les défis de la vraie vie.", top = 14)
        }
    }

    private fun dayName(d: Int) = when (d) { 1 -> "demain"; 2 -> "après-demain"; else -> "dans $d jours" }

    /** Les révisions des 7 prochains jours, en petites barres. */
    private fun forecast(a: MainActivity, days: IntArray): View {
        val ui = a.ui
        val max = (days.maxOrNull() ?: 0).coerceAtLeast(1)
        val row = ui.horizontal { gravity = Gravity.BOTTOM }
        val names = listOf("Auj.", "Dem.", "+2 j", "+3 j", "+4 j", "+5 j", "+6 j")
        days.forEachIndexed { i, n ->
            val col = ui.vertical { gravity = Gravity.CENTER_HORIZONTAL }
            col.addView(ui.text("$n", 13f, if (n > 0) ui.c.text else ui.c.muted, bold = true).apply { gravity = Gravity.CENTER })
            col.addView(View(a).apply {
                background = if (n > 0) ui.gradient(MEMORY_COLORS, 6, GradientDrawable.Orientation.BOTTOM_TOP) else ui.rounded(ui.c.soft, 6)
            }, LinearLayout.LayoutParams(ui.dp(22), ui.dp(4 + 56 * n / max)).apply { topMargin = ui.dp(4) })
            col.addView(ui.muted(names[i], 11.5f).apply { gravity = Gravity.CENTER }, ui.lp(top = 4))
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        return row
    }
}

/** Une étape : lire, se tester tout de suite, choisir ses plans « si… alors… ». */
class StepScreen(private val stepId: String) : Screen() {
    private var ifText = ""
    private var thenText = ""

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val step = Memory.step(stepId)!!
        val i = Memory.steps.indexOf(step)
        val states = a.store.cards
        val mine = a.store.userPlans
        val p = Memory.progress(step, states, mine)
        return ui.page(step.title, kicker = "Parcours · étape ${i + 1} sur ${Memory.steps.size}", onBack = { a.back() }) {
            addView(ui.text(step.goal, 16f), ui.lp(top = 4))
            addView(progressBar(a, if (p.total == 0) 0f else p.acquired.toFloat() / p.total, step.colors()), ui.lp(top = 14))
            addView(ui.muted("${p.acquired} carte${if (p.acquired > 1) "s" else ""} acquise${if (p.acquired > 1) "s" else ""} sur ${p.total} · ${p.seen} déjà vue${if (p.seen > 1) "s" else ""}", 13f), ui.lp(top = 6))

            // 1. Lire
            ui.section(this, "1. Lire", top = 22)
            addView(ui.muted("Lis une ou deux fiches, sans chercher à tout retenir : c'est en te testant ensuite que ça rentre.", 14f), ui.lp(top = 4))
            for (ref in step.refs) {
                val t = refTitle(ref) ?: continue
                addView(ui.row(null, t, null) { openRef(a, ref) }, ui.lp(top = 8))
            }

            // 2. Se tester
            ui.section(this, "2. Te tester tout de suite", top = 22)
            val fresh = Memory.fresh(step, states.keys, Memory.FIRST_TEST)
            if (fresh.isNotEmpty()) {
                addView(ui.muted("${fresh.size} nouvelles questions de cette étape. Avant de voir les choix, cherche ta réponse dans ta tête : c'est ça qui fait retenir. Elles reviendront ensuite dans la révision du jour.", 14f), ui.lp(top = 4))
                ui.addButton(this, ui.primaryButton(if (p.started) "Découvrir ${fresh.size} nouvelles cartes" else "Commencer l'étape", step.colors()) { a.go(ReviewScreen(fresh, step.title)) }, top = 12)
            } else {
                addView(ui.muted("Tu as vu toutes les cartes de cette étape. Elles reviennent dans la révision du jour au bon moment.", 14f), ui.lp(top = 4))
            }
            val seen = Memory.cards(step, mine).filter { it in states }
            if (seen.isNotEmpty()) {
                val weakest = seen.sortedWith(compareBy({ states.getValue(it).box }, { states.getValue(it).due })).take(10)
                ui.addButton(this, ui.secondaryButton("Revoir les ${weakest.size} cartes les moins sûres") { a.go(ReviewScreen(weakest, step.title, extra = true)) }, top = 10)
            }

            // 3. Plans
            ui.section(this, "3. Mes plans « si… alors… »", top = 22)
            addView(ui.muted("Décide à l'avance ce que tu feras. Garde ceux qui te parlent : ils reviendront en révision, comme les questions.", 14f), ui.lp(top = 4))
            val plans = step.plans + mine.filter { it.first == step.id }.map { it.second }
            for (pl in plans) {
                val kept = pl.id in states
                val card = ui.vertical {
                    background = ui.rounded(if (kept) (step.colors()[0] and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x12000000) else ui.c.surface, 20, if (kept) step.colors()[0] else ui.c.outline)
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                }
                card.addView(ui.text("Si ${pl.ifText},", 15f, bold = true))
                card.addView(ui.text("alors ${dot(pl.thenText)}", 15f), ui.lp(top = 4))
                card.addView(ui.chips(listOf(false to "Je ne le garde pas", true to "Je le garde"), kept, step.colors()) { keep ->
                    a.store.cards = if (keep) a.store.cards + (pl.id to CardState(0, Reminder.today())) else a.store.cards - pl.id
                    a.render()
                }, ui.lp(top = 10))
                addView(card, ui.lp(top = 10))
            }
            val own = ui.card(this, "Écrire mon propre plan", "Une situation qui t'arrive à toi, et ce que tu feras.", top = 12)
            own.addView(ui.field("Si… (ex. : mon frère m'appelle « le robot »)", ifText) { ifText = it }, ui.lp(top = 10))
            own.addView(ui.field("alors… (ex. : je lui dis « Appelle-moi par mon prénom »)", thenText) { thenText = it }, ui.lp(top = 8))
            own.addView(ui.primaryButton("Ajouter mon plan", step.colors()) {
                val si = ifText.trim().removePrefix("Si ").removePrefix("si ").trimEnd(',', '.', ' ')
                val alors = thenText.trim().removePrefix("Alors ").removePrefix("alors ").trimEnd('.', ' ')
                if (si.isNotEmpty() && alors.isNotEmpty()) {
                    val pl = Plan("p-u-${System.currentTimeMillis()}", si, alors)
                    a.store.userPlans = a.store.userPlans + (step.id to pl)
                    a.store.setCard(pl.id, CardState(0, Reminder.today()))
                    ifText = ""; thenText = ""
                    a.render()
                }
            }, ui.lp(top = 10))
        }
    }
}

/**
 * Une séance de révision : pour chaque carte, chercher d'abord la réponse, puis vérifier.
 * Une carte ratée revient une fois à la fin de la séance. [extra] : séance en plus, hors révision du jour.
 */
class ReviewScreen(cards: List<String>, private val title: String, private val extra: Boolean = false) : Screen() {
    private enum class Phase { THINK, CHOOSE, ANSWERED, PLAN_SHOWN }

    private val queue = ArrayList(cards)
    /** Les cartes au-delà de cette position sont des deuxièmes essais. */
    private val firstRound = cards.size
    private var index = 0
    private var phase = Phase.THINK
    private var chosen = -1
    private var whyShown = false
    private val again = HashSet<String>()
    private var good = 0
    private var almost = 0
    private var missed = 0

    override fun build(a: MainActivity): View {
        val ui = a.ui
        if (index >= queue.size) return summary(a)
        val id = queue[index]
        val step = Memory.stepOf(id)?.let { Memory.step(it) } ?: a.store.userPlans.firstOrNull { it.second.id == id }?.first?.let { Memory.step(it) }
        val colors = step?.colors() ?: MEMORY_COLORS
        return ui.page("Carte ${index + 1} sur ${queue.size}", kicker = title, onBack = { a.back() }) {
            addView(progressBar(a, index.toFloat() / queue.size, MEMORY_COLORS), ui.lp(top = 6))
            if (index >= firstRound) addView(ui.muted("Deuxième essai : cette carte avait été ratée tout à l'heure.", 13f), ui.lp(top = 8))
            if (id.startsWith("p-")) plan(a, this, id, colors) else question(a, this, id, colors, step)
        }
    }

    private fun question(a: MainActivity, parent: LinearLayout, id: String, colors: IntArray, step: PathStep?) {
        val ui = a.ui
        val q = QuizBank.byId(id) ?: run { next(a); return }
        val box = ui.vertical {
            background = ui.gradient(colors, 26)
            setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
        }
        box.addView(ui.overline((step?.title?.let { "$it · " } ?: "") + q.context, 0xCCFFFFFF.toInt()))
        box.addView(ui.text(q.text, 18f, Color.WHITE, bold = true), ui.lp(top = 6))
        parent.addView(box, ui.lp(top = 14))

        if (phase == Phase.THINK) {
            ui.notice(parent, if (q.ordered) "Avant de voir les choix : accepté, ça dépend ou mal vu ? Décide dans ta tête."
                else "Avant de voir les choix : qu'est-ce que tu dirais ou ferais ? Dis-le à voix haute ou dans ta tête.", top = 16)
            ui.addButton(parent, ui.primaryButton("J'ai ma réponse : voir les choix", colors) { phase = Phase.CHOOSE; a.render() }, top = 14)
            return
        }

        val order = if (q.ordered) q.options.indices.toList() else q.options.indices.shuffled(Random(q.id.hashCode()))
        val revealed = phase == Phase.ANSWERED
        for (i in order) {
            val ok = i == q.correct
            val picked = i == chosen
            val color = if (ok) ui.c.green else ui.c.coral
            val lit = revealed && (ok || picked)
            val item = ui.vertical {
                background = ui.ripple(ui.rounded(if (lit) (color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000) else ui.c.surface, 22, if (lit) color else ui.c.outline))
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                if (!revealed) setOnClickListener {
                    chosen = i; phase = Phase.ANSWERED
                    record(a, id, if (ok) Recall.GOOD else Recall.MISSED)
                    a.render()
                }
            }
            item.addView(ui.text(q.options[i], 15.5f, bold = !revealed || lit))
            if (lit) item.addView(ui.overline((if (picked) "Ton choix · " else "") + if (ok) "Bonne réponse" else "Pas tout à fait", color), ui.lp(top = 8))
            parent.addView(item, ui.lp(top = 10))
        }
        if (!revealed) return

        val right = chosen == q.correct
        // Se demander pourquoi (auto-explication), une fois sur trois environ quand la réponse est juste.
        val askWhy = right && Math.floorMod((q.id + Reminder.today()).hashCode(), 3) == 0
        if (askWhy && !whyShown) {
            ui.notice(parent, "Bonne réponse ! Avant de lire l'explication : pourquoi est-ce la bonne ? Essaie de le dire avec tes mots.", top = 18)
            ui.addButton(parent, ui.secondaryButton("Voir l'explication") { whyShown = true; a.render() }, top = 12)
            return
        }
        val head = when {
            !right && id !in again -> "Pas tout à fait : la bonne réponse est en vert. Cette carte reviendra à la fin de la séance. "
            !right -> "Pas tout à fait. Elle reviendra demain : c'est comme ça que la mémoire se construit. "
            askWhy -> "Compare avec ton explication : "
            else -> "Bien vu ! "
        }
        ui.notice(parent, head + q.explanation, important = !right, top = 18)
        q.ref?.let { ref -> ui.addButton(parent, ui.secondaryButton("Revoir la fiche") { openRef(a, ref) }, top = 12) }
        nextButton(a, parent, colors)
    }

    private fun plan(a: MainActivity, parent: LinearLayout, id: String, colors: IntArray) {
        val ui = a.ui
        val pl = planOf(a, id) ?: run { next(a); return }
        val box = ui.vertical {
            background = ui.gradient(colors, 26)
            setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
        }
        box.addView(ui.overline("Mon plan « si… alors… »", 0xCCFFFFFF.toInt()))
        box.addView(ui.text("Si ${pl.ifText}…", 19f, Color.WHITE, bold = true), ui.lp(top = 6))
        if (phase == Phase.PLAN_SHOWN || phase == Phase.ANSWERED) box.addView(ui.text("… alors ${dot(pl.thenText)}", 17f, Color.WHITE), ui.lp(top = 10))
        parent.addView(box, ui.lp(top = 14))

        when (phase) {
            Phase.THINK, Phase.CHOOSE -> {
                ui.notice(parent, "Qu'est-ce que tu fais, alors ? Dis-le avant de regarder.", top = 16)
                ui.addButton(parent, ui.primaryButton("Voir mon plan", colors) { phase = Phase.PLAN_SHOWN; a.render() }, top = 14)
            }
            Phase.PLAN_SHOWN -> {
                ui.section(parent, "Tu t'en souvenais ?", top = 18)
                for ((r, label) in listOf(Recall.GOOD to "Oui, je savais", Recall.ALMOST to "À peu près", Recall.MISSED to "Non, je ne savais pas")) {
                    val b = if (r == Recall.GOOD) ui.primaryButton(label, colors) { record(a, id, r); phase = Phase.ANSWERED; a.render() }
                    else ui.secondaryButton(label) { record(a, id, r); phase = Phase.ANSWERED; a.render() }
                    ui.addButton(parent, b, top = 10)
                }
            }
            Phase.ANSWERED -> {
                ui.notice(parent, "Pour t'en souvenir le jour venu, imagine la scène un instant : où tu es, qui est là, et toi qui le fais.", top = 16)
                nextButton(a, parent, colors)
            }
        }
    }

    private fun record(a: MainActivity, id: String, r: Recall) {
        val retry = index >= firstRound
        if (!retry) when (r) { Recall.GOOD -> good++; Recall.ALMOST -> almost++; Recall.MISSED -> missed++ }
        a.store.setCard(id, Memory.next(a.store.cards[id], r, Reminder.today()))
        // Réapprendre : une carte ratée revient une fois, à la fin de la séance.
        if (r == Recall.MISSED && id !in again) { again += id; queue += id }
    }

    private fun nextButton(a: MainActivity, parent: LinearLayout, colors: IntArray) {
        val last = index + 1 >= queue.size
        a.ui.addButton(parent, a.ui.primaryButton(if (last) "Terminer" else "Carte suivante", colors) { next(a) }, top = 14)
    }

    private fun next(a: MainActivity) {
        index++; phase = Phase.THINK; chosen = -1; whyShown = false
        a.render(toTop = true)
    }

    private fun summary(a: MainActivity): View {
        val ui = a.ui
        val total = good + almost + missed
        val states = a.store.cards
        val tomorrow = Memory.forecast(states, Reminder.today(), 2)[1]
        return ui.page("Séance terminée", kicker = title, onBack = { a.back() }) {
            val box = ui.vertical {
                background = ui.gradient(MEMORY_COLORS, 28)
                setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(24))
                gravity = Gravity.CENTER_HORIZONTAL
            }
            box.addView(ui.text("$good / $total", 44f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER })
            box.addView(ui.text("réussie${if (good > 1) "s" else ""} du premier coup", 15f, 0xEEFFFFFF.toInt(), bold = true).apply { gravity = Gravity.CENTER })
            val msg = when {
                total == 0 -> "Rien à revoir."
                good == total -> "Tout juste ! Ces cartes reviendront plus tard, pour bien les fixer."
                good * 2 >= total -> "Bien joué. Les cartes ratées reviennent demain : c'est normal, c'est comme ça que la mémoire se construit."
                else -> "Se tromper fait partie de la méthode : chercher la réponse, même sans la trouver, aide à la retenir la fois suivante."
            }
            box.addView(ui.text(msg, 15.5f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 10))
            addView(box, ui.lp(top = 12))

            val acquired = states.values.count { it.acquired }
            ui.notice(this, "Tu as maintenant $acquired notion${if (acquired > 1) "s" else ""} acquise${if (acquired > 1) "s" else ""}. " +
                (if (tomorrow > 0) "Demain : $tomorrow carte${if (tomorrow > 1) "s" else ""} à revoir." else "Rien de prévu demain."), top = 16)
            if (!extra) addView(ui.muted("Le mieux : une petite révision chaque jour plutôt qu'une grosse de temps en temps.", 13.5f), ui.lp(top = 10))
            ui.addButton(this, ui.primaryButton("Retour au parcours", MEMORY_COLORS) { a.back() }, top = 20)
        }
    }
}
