package com.discolow.bouclier.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.discolow.bouclier.data.Question
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.QuizTheme
import kotlin.random.Random

/** Nombre de questions par série. */
const val QUIZ_LENGTH = 10

val QUIZ_COLORS = intArrayOf(0xFF0EA5E9.toInt(), 0xFF6366F1.toInt())

fun QuizTheme.colors(): IntArray = when (this) {
    QuizTheme.DEFENSE -> Palette.REPLY
    QuizTheme.ESCALADE -> ESCALATION_COLORS
    QuizTheme.ATTITUDES -> Palette.ATTITUDE
    QuizTheme.LOI -> Palette.RIGHTS
    QuizTheme.SEDUCTION -> Palette.LOVE
    QuizTheme.APPLIS -> Palette.DATING
    QuizTheme.MIX -> QUIZ_COLORS
}

/** Ouvre la fiche liée à une question (« RUBRIQUE/id »). */
private fun openRef(a: MainActivity, ref: String) {
    val (kind, id) = ref.split("/", limit = 2)
    if (kind == "ESC") a.go(EscalationStepScreen(id)) else a.go(ArticleScreen(Kind.valueOf(kind), id))
}

/** La ligne d'accès aux quiz (accueil, séduction, applis). */
fun quizRow(a: MainActivity, theme: QuizTheme? = null): View {
    val sub = if (theme == null) "${QuizBank.all.size} questions sur tous les contenus de l'appli, avec des dizaines de situations"
    else "${QuizBank.of(theme).size} questions · ${theme.subtitle}"
    return a.ui.row(IconView(a, Glyph.CHECK, theme?.colors() ?: QUIZ_COLORS), if (theme == null) "Quiz : teste-toi" else "Quiz : ${theme.title}", sub) {
        a.go(if (theme == null) QuizHomeScreen() else QuizScreen(theme))
    }
}

/** Choisir un thème de quiz. */
class QuizHomeScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Quiz", kicker = "Se tester", onBack = { a.back() }) {
            addView(ui.muted("Des séries de $QUIZ_LENGTH questions pour vérifier ce que tu as retenu : beaucoup de situations de la vie (travail, famille, rue, magasins, soirées, applis…), et des « accepté ou mal vu ? ». Après chaque réponse, on t'explique pourquoi.", 14.5f), ui.lp(top = 4))

            val missed = a.store.quizMissed.count { QuizBank.byId(it) != null }
            if (missed > 0) {
                val r = ui.row(IconView(a, Glyph.TARGET, Palette.URGENT), "Revoir mes erreurs", "$missed question${if (missed > 1) "s" else ""} à retravailler") { a.go(QuizScreen(null, review = true)) }
                addView(r, ui.lp(top = 16))
            }

            ui.section(this, "Choisis un thème", top = 20)
            for (t in QuizTheme.entries) {
                val best = a.store.quizBest(t.name)
                val badge = ui.text(if (best >= 0) "$best" else "?", 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(t.colors(), 14)
                }
                val sub = "${QuizBank.of(t).size} questions · " + (if (best >= 0) "meilleur score : $best / $QUIZ_LENGTH" else t.subtitle)
                addView(ui.row(badge, t.title, sub) { a.go(QuizScreen(t)) }, ui.lp(top = 10))
            }
            ui.notice(this, "Une question ratée revient dans les séries suivantes, jusqu'à ce que tu la réussisses. Le chiffre dans le carré est ton meilleur score.", top = 20)
        }
    }
}

/** Une série de questions. [theme] null avec [review] : les questions ratées. */
class QuizScreen(private val theme: QuizTheme?, private val review: Boolean = false) : Screen() {
    private var ids: List<String> = emptyList()
    private var index = 0
    private var chosen = -1
    private var score = 0
    private val missedNow = ArrayList<String>()

    private fun start(a: MainActivity) {
        ids = if (review) a.store.quizMissed.mapNotNull { QuizBank.byId(it) }.shuffled().take(QUIZ_LENGTH).map { it.id }
        else QuizBank.draw(theme!!, QUIZ_LENGTH, a.store.quizMissed).map { it.id }
        index = 0; chosen = -1; score = 0; missedNow.clear()
    }

    private val colors get() = theme?.colors() ?: Palette.URGENT
    private val title get() = if (review) "Mes erreurs" else theme!!.title

    override fun build(a: MainActivity): View {
        if (ids.isEmpty()) start(a)
        val ui = a.ui
        if (ids.isEmpty()) return ui.page(title, kicker = "Quiz", onBack = { a.back() }) {
            ui.notice(this, "Aucune question à revoir : bravo !", top = 12)
        }
        if (index >= ids.size) return result(a)
        val q = QuizBank.byId(ids[index])!!
        // Réponses mélangées, mais toujours dans le même ordre pour une même question.
        val order = if (q.ordered) q.options.indices.toList() else q.options.indices.shuffled(Random(q.id.hashCode()))

        return ui.page("Question ${index + 1} sur ${ids.size}", kicker = "Quiz · $title", onBack = { a.back() }) {
            addView(progressBar(a, index.toFloat() / ids.size, colors), ui.lp(top = 6))

            val box = ui.vertical {
                background = ui.gradient(colors, 26)
                setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
            }
            box.addView(ui.overline(q.context, 0xCCFFFFFF.toInt()))
            box.addView(ui.text(q.text, 18f, Color.WHITE, bold = true), ui.lp(top = 6))
            addView(box, ui.lp(top = 14))

            val revealed = chosen >= 0
            for (i in order) {
                val good = i == q.correct
                val picked = i == chosen
                val color = if (good) ui.c.green else ui.c.coral
                val lit = revealed && (good || picked)
                val item = ui.vertical {
                    background = ui.ripple(ui.rounded(
                        if (lit) (color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000) else ui.c.surface, 22,
                        if (lit) color else ui.c.outline,
                    ))
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                    if (!revealed) setOnClickListener { answer(a, q, i) }
                }
                item.addView(ui.text(q.options[i], 15.5f, bold = !revealed || lit))
                if (lit) {
                    item.addView(ui.overline((if (picked) "Ton choix · " else "") + if (good) "Bonne réponse" else "Pas tout à fait", color), ui.lp(top = 8))
                    q.feedbacks?.getOrNull(i)?.let { if (!good) item.addView(ui.text(it, 14.5f, ui.c.muted), ui.lp(top = 3)) }
                }
                addView(item, ui.lp(top = 10))
            }

            if (revealed) {
                val ok = chosen == q.correct
                ui.notice(this, (if (ok) "Bien vu ! " else "Pas tout à fait : la bonne réponse est en vert. ") + q.explanation, important = !ok, top = 18)
                q.ref?.let { ref -> ui.addButton(this, ui.secondaryButton("Revoir la fiche") { openRef(a, ref) }, top = 12) }
                val last = index + 1 >= ids.size
                ui.addButton(this, ui.primaryButton(if (last) "Voir mon score" else "Question suivante", colors) {
                    index++; chosen = -1; a.render(toTop = true)
                }, top = 12)
            } else {
                addView(ui.muted("Score : $score / $index", 13f).apply { gravity = Gravity.CENTER }, ui.lp(top = 16))
            }
        }
    }

    private fun answer(a: MainActivity, q: Question, i: Int) {
        chosen = i
        if (i == q.correct) {
            score++
            a.store.quizMissed = a.store.quizMissed - q.id
        } else {
            missedNow += q.id
            a.store.quizMissed = a.store.quizMissed + q.id
        }
        a.render()
    }

    private fun result(a: MainActivity): View {
        val ui = a.ui
        val total = ids.size
        var record = false
        if (!review && theme != null) {
            val best = a.store.quizBest(theme.name)
            if (score > best) { a.store.setQuizBest(theme.name, score); record = best >= 0 }
        }
        return ui.page("Résultat", kicker = "Quiz · $title", onBack = { a.back() }) {
            val box = ui.vertical {
                background = ui.gradient(colors, 28)
                setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(24))
                gravity = Gravity.CENTER_HORIZONTAL
            }
            box.addView(ui.text("$score / $total", 44f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER })
            val msg = when {
                score == total -> "Parfait ! Tu maîtrises ce thème."
                score >= total * 0.7 -> "Très bien ! Encore quelques points à revoir."
                score >= total * 0.4 -> "C'est un bon début. Relis les fiches liées aux erreurs, puis rejoue."
                else -> "Ce thème est nouveau pour toi : c'est normal. Les explications sont là pour apprendre."
            }
            box.addView(ui.text(msg, 16f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            if (record) box.addView(ui.text("Nouveau record !", 14f, 0xEEFFFFFF.toInt(), heavy = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            addView(box, ui.lp(top = 12))

            if (missedNow.isNotEmpty()) {
                ui.section(this, "À retenir", top = 22)
                for (id in missedNow) {
                    val q = QuizBank.byId(id) ?: continue
                    val card = ui.vertical {
                        background = ui.rounded(ui.c.surface, 20, ui.c.outline)
                        setPadding(ui.dp(16), ui.dp(13), ui.dp(16), ui.dp(14))
                        q.ref?.let { ref -> background = ui.ripple(ui.rounded(ui.c.surface, 20, ui.c.outline)); setOnClickListener { openRef(a, ref) } }
                    }
                    card.addView(ui.overline(q.context, ui.c.muted))
                    card.addView(ui.text(q.text, 15f), ui.lp(top = 4))
                    card.addView(ui.text("→ " + q.options[q.correct], 15f, ui.c.green, bold = true), ui.lp(top = 6))
                    if (q.ref != null) card.addView(ui.muted("Revoir la fiche ›", 12.5f), ui.lp(top = 6))
                    addView(card, ui.lp(top = 10))
                }
            }

            ui.addButton(this, ui.primaryButton(if (review) "Revoir d'autres erreurs" else "Rejouer une série", colors) {
                a.replace(QuizScreen(theme, review))
            }, top = 22)
            if (!review && a.store.quizMissed.isNotEmpty()) ui.addButton(this, ui.secondaryButton("Revoir mes erreurs") { a.replace(QuizScreen(null, review = true)) }, top = 10)
            ui.addButton(this, ui.secondaryButton("Autres thèmes") { a.back() }, top = 10)
        }
    }
}
