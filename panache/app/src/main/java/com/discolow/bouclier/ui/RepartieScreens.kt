package com.discolow.bouclier.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Pique
import com.discolow.bouclier.data.Repartie
import com.discolow.bouclier.data.Riposte
import kotlin.random.Random

/** Les trois niveaux d'entraînement. */
enum class DrillLevel(val title: String, val desc: String, val seconds: Int, val aloud: Boolean, val hint: Boolean) {
    DISCOVERY("Découverte", "Sans chrono. Tu choisis la bonne réplique, avec la recette en indice.", 0, false, true),
    REFLEX("Réflexe", "8 secondes pour choisir. Si le temps est écoulé : ton joker.", 8, false, false),
    REAL("En vrai", "6 secondes pour dire ta réplique à voix haute. Puis tu vois ce qui marchait.", 6, true, false),
}

/** L'atelier : recettes, jokers, entraînement. */
class RepartieScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Atelier repartie", kicker = "S'entraîner", onBack = { a.back() }) {
            val intro = ui.vertical {
                background = ui.gradient(Palette.REPLY, 26)
                setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
            }
            intro.addView(ui.text("La repartie, ça s'apprend.", 19f, Color.WHITE, heavy = true))
            intro.addView(ui.text("Ce n'est pas un don : ceux qui « ont de la repartie » réutilisent quelques recettes et quelques phrases toutes prêtes. Tu vas apprendre les mêmes, puis les entraîner jusqu'à ce qu'elles sortent toutes seules.", 15f, 0xF2FFFFFF.toInt()), ui.lp(top = 6))
            addView(intro, ui.lp(top = 10))

            ui.section(this, "Comment t'y prendre")
            step(a, this, "1", "Apprends les 6 recettes", "Une recette, c'est un mouvement qui marche contre presque toutes les piques.")
            step(a, this, "2", "Choisis 3 jokers", "Des phrases passe-partout, pour quand rien ne vient.")
            step(a, this, "3", "Entraîne-toi, niveau par niveau", "Du choix sans chrono jusqu'à la réplique à voix haute en 6 secondes.")

            ui.section(this, "1 · Les recettes")
            Repartie.recipes.forEachIndexed { i, r ->
                val num = ui.text("${i + 1}", 16f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER; background = ui.gradient(Palette.REPLY, 14) }
                addView(ui.row(num, r.name, r.examples.first().let { "« ${it.first} » → « ${it.second} »" }) { a.go(RecipeScreen(r.id)) }, ui.lp(top = 10))
            }

            ui.section(this, "2 · Mes jokers")
            val jk = ui.card(this, top = 10)
            val chosen = a.store.jokers
            jk.addView(ui.muted(if (chosen.isEmpty()) "Touche 3 phrases que tu aimes bien. Ce seront tes réponses de secours : apprends-les par cœur." else "Tes jokers (${chosen.size} / 3). Touche une phrase pour la choisir ou la retirer.", 14f))
            val flow = FlowLayout(a, ui.dp(8))
            for (j in Repartie.jokers) {
                val on = j in chosen
                flow.addView(ui.text(j, 14f, if (on) Color.WHITE else ui.c.text, bold = true).apply {
                    background = if (on) ui.gradient(Palette.REPLY, 18, GradientDrawable.Orientation.LEFT_RIGHT) else ui.rounded(ui.c.soft, 18, ui.c.outline)
                    setPadding(ui.dp(13), ui.dp(9), ui.dp(13), ui.dp(9))
                    setOnClickListener {
                        val cur = a.store.jokers
                        when {
                            j in cur -> a.store.jokers = cur - j
                            cur.size >= 3 -> Toast.makeText(a, "3 jokers maximum : retire-en un d'abord.", Toast.LENGTH_SHORT).show()
                            else -> a.store.jokers = cur + j
                        }
                        a.render()
                    }
                })
            }
            jk.addView(flow, ui.lp(top = 12))

            ui.section(this, "3 · S'entraîner")
            addView(ui.muted("Chaque série : 8 piques tirées au hasard parmi ${Repartie.piques.size}, de la vie de tous les jours (travail, amis, famille, groupe). Attention : avec un chef ou un inconnu, la bonne réponse n'est pas toujours une blague.", 13.5f), ui.lp(top = 6))
            DrillLevel.entries.forEachIndexed { i, lvl ->
                val best = a.store.repartieBest(lvl.ordinal)
                val badge = IconView(a, if (lvl.aloud) Glyph.MIC else if (lvl.seconds > 0) Glyph.BOLT else Glyph.TARGET, Palette.REPLY)
                addView(ui.row(badge, "Niveau ${i + 1} · ${lvl.title}", lvl.desc + if (best >= 0) "\nMeilleur score : $best / 8" else "") { a.go(DrillScreen(lvl)) }, ui.lp(top = 10))
            }
            ui.notice(this, "Conseil : fais le niveau 1 jusqu'à 7 ou 8 sur 8, puis passe au suivant. Une série prend environ 3 minutes : une par jour suffit pour progresser vite.", top = 16)
        }
    }

    private fun step(a: MainActivity, p: LinearLayout, n: String, title: String, text: String) {
        val ui = a.ui
        val r = ui.horizontal { gravity = Gravity.TOP; setPadding(0, ui.dp(8), 0, 0) }
        r.addView(ui.text(n, 15f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER; background = ui.gradient(Palette.REPLY, 14) },
            LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)).apply { rightMargin = ui.dp(12) })
        val t = ui.vertical()
        t.addView(ui.text(title, 15.5f, bold = true))
        t.addView(ui.muted(text, 13.5f))
        r.addView(t, ui.lp(0, weight = 1f))
        p.addView(r)
    }
}

/** Une recette : le principe, comment faire, des exemples, puis un entraînement ciblé. */
class RecipeScreen(private val id: String) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val r = Repartie.recipe(id)
        val i = Repartie.recipes.indexOf(r)
        return ui.page(r.name, kicker = "Recette ${i + 1} sur ${Repartie.recipes.size}", onBack = { a.back() }) {
            ui.para(this, r.principle, top = 6, size = 16.5f)
            val how = ui.card(this, "Comment faire")
            r.steps.forEachIndexed { k, s ->
                val row = ui.horizontal { gravity = Gravity.TOP; setPadding(0, ui.dp(5), 0, ui.dp(5)) }
                row.addView(ui.text("${k + 1}.", 15.5f, Palette.REPLY[0], heavy = true).apply { setPadding(0, 0, ui.dp(10), 0) })
                row.addView(ui.text(s, 15.5f), ui.lp(0, weight = 1f))
                how.addView(row)
            }
            ui.section(this, "Exemples")
            for ((pique, reply) in r.examples) {
                addView(bubble(a, pique, other = true), ui.lp(top = 12))
                addView(bubble(a, reply, other = false), ui.lp(top = 6))
            }
            ui.notice(this, r.careful, top = 18)
            ui.addButton(this, ui.primaryButton("M'entraîner avec cette recette", Palette.REPLY) { a.go(DrillScreen(DrillLevel.DISCOVERY, this@RecipeScreen.id)) }, top = 22)
            if (i + 1 < Repartie.recipes.size) ui.addButton(this, ui.secondaryButton("Recette suivante : ${Repartie.recipes[i + 1].name}") { a.replace(RecipeScreen(Repartie.recipes[i + 1].id)) })
        }
    }
}

/** Bulle de dialogue : la pique (à gauche, grise) ou la réplique (à droite, en couleur). */
fun bubble(a: MainActivity, line: String, other: Boolean, colors: IntArray = Palette.REPLY): View {
    val ui = a.ui
    val wrap = ui.vertical { gravity = if (other) Gravity.START else Gravity.END }
    wrap.addView(ui.overline(if (other) "L'autre" else "Toi", if (other) ui.c.muted else colors[0]).apply { setPadding(ui.dp(6), 0, ui.dp(6), ui.dp(3)) })
    val tv = ui.text(line, 15.5f, if (other) ui.c.text else Color.WHITE, bold = !other)
    val r = ui.dpf(18f); val small = ui.dpf(5f)
    tv.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, if (other) intArrayOf(ui.c.soft, ui.c.soft) else colors).apply {
        cornerRadii = if (other) floatArrayOf(small, small, r, r, r, r, r, r) else floatArrayOf(r, r, small, small, r, r, r, r)
    }
    tv.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10))
    wrap.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        if (other) rightMargin = ui.dp(40) else leftMargin = ui.dp(40)
    })
    return wrap
}

/** Une série de 8 piques, au niveau choisi. [recipe] : seulement les piques qui se règlent avec cette recette. */
class DrillScreen(private val level: DrillLevel, private val recipe: String? = null, random: Random = Random.Default) : Screen() {
    enum class Phase { ASK, ANSWERED, TIMEOUT, REVEAL }

    val series: List<Pique> = Repartie.piques.filter { recipe == null || it.good.recipe == recipe }.shuffled(random).take(8)
    private val orders = series.associate { it.id to it.answers.shuffled(random) }
    var index = 0
    var phase = Phase.ASK
    var chosen: Riposte? = null
    var score = 0
    private var streak = 0
    var deadline = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var ticker: Runnable? = null

    private val done get() = index >= series.size

    override fun build(a: MainActivity): View {
        val ui = a.ui
        stopTimer()
        return ui.page(level.title, kicker = "Atelier repartie · niveau ${level.ordinal + 1}", onBack = { a.back() }) {
            if (done) { summary(a, this); return@page }
            val p = series[index]

            // Score et avancement.
            val head = ui.horizontal()
            head.addView(ui.muted("Pique ${index + 1} sur ${series.size}", 13.5f), ui.lp(0, weight = 1f))
            head.addView(ui.text("Score : $score" + if (streak >= 2) "  ·  série de $streak" else "", 13.5f, ui.c.green, bold = true))
            addView(head, ui.lp(top = 4))
            addView(dots(a), ui.lp(top = 8))

            // La pique.
            val box = ui.vertical {
                background = ui.rounded(ui.c.surface, 24, ui.c.outline)
                setPadding(ui.dp(18), ui.dp(16), ui.dp(18), ui.dp(18))
            }
            box.addView(ui.overline(p.who, Palette.REPLY[0]))
            box.addView(ui.text(if (p.text.startsWith("(")) p.text.removePrefix("(").removeSuffix(")") else "« ${p.text} »", 22f, heavy = true), ui.lp(top = 6))
            addView(box, ui.lp(top = 14))

            if (phase == Phase.ASK && level.seconds > 0) addView(timerBar(a), ui.lp(top = 12))

            if (level.aloud) aloud(a, this, p) else choices(a, this, p)
        }
    }

    // ——— Niveaux 1 et 2 : choisir la réplique ———

    private fun choices(a: MainActivity, parent: LinearLayout, p: Pique) {
        val ui = a.ui
        if (phase == Phase.ASK) {
            ui.section(parent, "Ta réplique ?", top = 18)
            if (level.hint) p.good.recipe?.let { parent.addView(ui.text("Indice : essaie « ${Repartie.recipe(it).name} ».", 14f, Palette.REPLY[0], bold = true), ui.lp(top = 4)) }
            else if (p.good.recipe == null) parent.addView(ui.muted("Regarde bien qui parle.", 13.5f), ui.lp(top = 4))
        }
        if (phase == Phase.TIMEOUT) {
            ui.notice(parent, "Temps écoulé ! Pas grave : c'est exactement pour ce moment-là que servent les jokers. ${jokerLine(a)}", important = true, top = 16)
        }
        for (r in orders.getValue(p.id)) {
            val revealed = phase != Phase.ASK
            val picked = chosen === r
            val color = when (r.kind) { Riposte.Kind.GOOD -> ui.c.green; Riposte.Kind.TOO_MUCH -> ui.c.coral; Riposte.Kind.FLAT -> ui.c.warn }
            val show = revealed && (picked || r.kind == Riposte.Kind.GOOD)
            val item = ui.vertical {
                background = ui.ripple(ui.rounded(
                    if (show) (color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000) else ui.c.surface, 20,
                    if (show) color else ui.c.outline,
                ))
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                if (!revealed) setOnClickListener { answer(a, r) }
            }
            item.addView(ui.text(if (r.text.startsWith("(")) r.text.removePrefix("(").removeSuffix(")") else "« ${r.text} »", 16f, bold = true).apply { if (revealed && !show) alpha = 0.55f })
            if (show) {
                val label = when (r.kind) { Riposte.Kind.GOOD -> "Bonne repartie"; Riposte.Kind.TOO_MUCH -> "Trop méchant"; Riposte.Kind.FLAT -> "Tombe à plat" }
                item.addView(ui.overline((if (picked) "Ton choix · " else "") + label, color), ui.lp(top = 8))
                item.addView(ui.text(Repartie.feedback(r), 14f, ui.c.muted), ui.lp(top = 3))
            }
            parent.addView(item, ui.lp(top = 10))
        }
        if (phase != Phase.ASK) nextButton(a, parent)
    }

    private fun answer(a: MainActivity, r: Riposte) {
        stopTimer()
        chosen = r
        phase = Phase.ANSWERED
        if (r.kind == Riposte.Kind.GOOD) { score++; streak++ } else streak = 0
        a.render()
    }

    // ——— Niveau 3 : à voix haute ———

    private fun aloud(a: MainActivity, parent: LinearLayout, p: Pique) {
        val ui = a.ui
        if (phase == Phase.ASK) {
            ui.notice(parent, "Dis ta réplique à voix haute, maintenant ! N'importe laquelle : une recette, un joker… Le but est de répondre vite, pas parfaitement.", top = 16)
            ui.addButton(parent, ui.primaryButton("J'ai répondu", Palette.REPLY) { stopTimer(); phase = Phase.REVEAL; a.render() }, top = 16)
            return
        }
        // Révélation.
        ui.section(parent, if (phase == Phase.TIMEOUT) "Temps écoulé · ce qui aurait marché" else "Ce qui aurait marché", top = 18)
        parent.addView(bubble(a, p.good.text.removePrefix("(").removeSuffix(")"), other = false), ui.lp(top = 8))
        parent.addView(ui.text(Repartie.feedback(p.good), 14f, ui.c.muted), ui.lp(top = 8))
        if (p.good.recipe != null) {
            val js = a.store.jokers.ifEmpty { Repartie.jokers.take(1) }
            parent.addView(ui.text("Un joker marchait aussi : « ${js.first()} »", 14.5f, Palette.REPLY[0], bold = true), ui.lp(top = 10))
        }
        if (chosen == null && phase != Phase.ANSWERED) {
            ui.section(parent, "Et toi ?", top = 18)
            val row = ui.horizontal()
            row.addView(ui.primaryButton("J'ai répliqué", Palette.TRAIN) { score++; streak++; phase = Phase.ANSWERED; a.render() }.apply { textSize = 14.5f },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = ui.dp(8) })
            row.addView(ui.secondaryButton("Rien n'est venu") { streak = 0; phase = Phase.ANSWERED; a.render() }.apply { textSize = 14.5f },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            parent.addView(row, ui.lp(top = 10))
        } else {
            nextButton(a, parent)
        }
    }

    // ——— Chrono ———

    private fun timerBar(a: MainActivity): View {
        val ui = a.ui
        if (deadline == 0L) deadline = System.currentTimeMillis() + level.seconds * 1000L
        val box = ui.vertical()
        val label = ui.text("", 14f, ui.c.coral, heavy = true).apply { gravity = Gravity.CENTER }
        val track = LinearLayout(a).apply { background = ui.rounded(ui.c.soft, 6) }
        val fill = View(a).apply { background = ui.gradient(Palette.URGENT, 6, GradientDrawable.Orientation.LEFT_RIGHT); pivotX = 0f }
        track.addView(fill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(10)))
        box.addView(label)
        box.addView(track, ui.lp(top = 6))
        fun update(): Boolean {
            val left = (deadline - System.currentTimeMillis()).coerceAtLeast(0)
            fill.scaleX = left / (level.seconds * 1000f)
            label.text = "${(left + 999) / 1000} s"
            return left > 0
        }
        update()
        ticker = object : Runnable {
            override fun run() {
                if (update()) handler.postDelayed(this, 50)
                else { ticker = null; phase = Phase.TIMEOUT; streak = 0; a.render() }
            }
        }.also { handler.postDelayed(it, 50) }
        return box
    }

    private fun stopTimer() { ticker?.let { handler.removeCallbacks(it) }; ticker = null }

    // ——— Suite et bilan ———

    private fun jokerLine(a: MainActivity): String {
        val js = a.store.jokers
        return if (js.isEmpty()) "Choisis tes 3 jokers dans l'atelier : par exemple « ${Repartie.jokers[0]} »." else "Tes jokers : " + js.joinToString(" · ") { "« $it »" }
    }

    private fun nextButton(a: MainActivity, parent: LinearLayout) {
        val ui = a.ui
        val last = index + 1 >= series.size
        ui.addButton(parent, ui.primaryButton(if (last) "Voir mon score" else "Pique suivante", Palette.REPLY) {
            index++; phase = Phase.ASK; chosen = null; deadline = 0L
            if (done && recipe == null && score > a.store.repartieBest(level.ordinal)) a.store.setRepartieBest(level.ordinal, score)
            a.render()
        }, top = 20)
    }

    private fun dots(a: MainActivity): View {
        val ui = a.ui
        val row = ui.horizontal()
        series.indices.forEach { i ->
            row.addView(View(a).apply {
                background = if (i <= index) ui.gradient(Palette.REPLY, 4, GradientDrawable.Orientation.LEFT_RIGHT) else ui.rounded(ui.c.soft, 4, ui.c.outline)
            }, LinearLayout.LayoutParams(0, ui.dp(6), 1f).apply { if (i > 0) leftMargin = ui.dp(4) })
        }
        return row
    }

    private fun summary(a: MainActivity, p: LinearLayout) {
        val ui = a.ui
        val total = series.size
        val big = ui.vertical {
            background = ui.gradient(Palette.REPLY, 28)
            setPadding(ui.dp(20), ui.dp(24), ui.dp(20), ui.dp(24))
            gravity = Gravity.CENTER_HORIZONTAL
        }
        big.addView(ui.text("$score / $total", 44f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER })
        val verdict = when {
            score == total -> "Parfait ! Tu peux passer au niveau suivant."
            score >= total - 2 -> "Très bien ! Encore une série ou deux et ce sera automatique."
            score >= total / 2 -> "C'est en bonne voie. Les recettes vont devenir des réflexes."
            else -> "C'est un début : relis les recettes, puis refais une série. Ça vient vite."
        }
        big.addView(ui.text(verdict, 16f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 6))
        p.addView(big, ui.lp(top = 14))
        if (a.store.jokers.isNotEmpty()) {
            val c = ui.card(p, "Tes jokers, à répéter à voix haute")
            for (j in a.store.jokers) c.addView(ui.text("« $j »", 16f, bold = true).apply { setPadding(0, ui.dp(4), 0, ui.dp(4)) })
        }
        val next = DrillLevel.entries.getOrNull(level.ordinal + 1)
        if (next != null && score >= total - 1 && recipe == null) ui.addButton(p, ui.primaryButton("Niveau suivant : ${next.title}", Palette.REPLY) { a.replace(DrillScreen(next)) }, top = 20)
        ui.addButton(p, (if (next != null && score >= total - 1 && recipe == null) ui.secondaryButton("Refaire une série") { a.replace(DrillScreen(level, recipe)) }
            else ui.primaryButton("Refaire une série", Palette.REPLY) { a.replace(DrillScreen(level, recipe)) }), top = 12)
        ui.addButton(p, ui.secondaryButton("Retour à l'atelier") { a.back() })
    }

    override fun onLeave(a: MainActivity) = stopTimer()
}
