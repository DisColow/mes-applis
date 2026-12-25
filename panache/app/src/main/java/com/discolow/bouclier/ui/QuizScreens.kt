package com.discolow.bouclier.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.discolow.bouclier.data.Question
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.QuizLevel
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
internal fun openRef(a: MainActivity, ref: String) {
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
                val r = ui.row(IconView(a, Glyph.TARGET, Palette.URGENT), "Revoir mes erreurs", "$missed question${if (missed > 1) "s" else ""} à retravailler") { a.go(QuizScreen(null, review = true, level = QuizLevel.entries.getOrNull(a.store.quizLevel))) }
                addView(r, ui.lp(top = 16))
            }

            val level = QuizLevel.entries.getOrNull(a.store.quizLevel)
            ui.section(this, "Chronomètre", top = 20)
            addView(ui.chips(listOf(-1 to "Sans chrono") + QuizLevel.entries.map { it.ordinal to it.title }, a.store.quizLevel) {
                a.store.quizLevel = it; a.render()
            }, ui.lp(top = 6))
            addView(ui.muted(if (level == null) "Prends tout ton temps : chaque bonne réponse vaut 1 point."
                else "${level.desc} De ${level.base} à environ ${level.base + 400 / level.charsPerSecond} secondes par question selon sa longueur. Bonne réponse : 10 points, plus jusqu'à 10 points de bonus si tu réponds vite.", 13.5f), ui.lp(top = 8))

            ui.section(this, "Choisis un thème", top = 20)
            for (t in QuizTheme.entries) {
                val best = a.store.quizBest(bestKey(t, level))
                val badge = ui.text(if (best >= 0) "$best" else "?", if (best >= 100) 13f else 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(t.colors(), 14)
                }
                val sub = "${QuizBank.of(t).size} questions · " + when {
                    best < 0 -> t.subtitle
                    level == null -> "meilleur score : $best / $QUIZ_LENGTH"
                    else -> "record en ${level.title.lowercase()} : $best points"
                }
                addView(ui.row(badge, t.title, sub) { a.go(QuizScreen(t, level = level)) }, ui.lp(top = 10))
            }
            ui.notice(this, "Une question ratée (ou sans réponse à temps) revient dans les séries suivantes, jusqu'à ce que tu la réussisses. Le chiffre dans le carré est ton meilleur score" + (if (level != null) " à ce niveau." else "."), top = 20)
        }
    }
}

/** La clé du meilleur score d'un thème : un record par niveau de chrono. */
private fun bestKey(t: QuizTheme, level: QuizLevel?) = if (level == null) t.name else "${t.name}_${level.name}"

/** Valeur de [QuizScreen.chosen] quand le temps est écoulé sans réponse. */
private const val TIMEOUT = -2

/**
 * Une série de questions. [theme] null avec [review] : les questions ratées.
 * [level] : le niveau du chronomètre, ou null pour prendre son temps.
 */
class QuizScreen(private val theme: QuizTheme?, private val review: Boolean = false, val level: QuizLevel? = null) : Screen() {
    private var ids: List<String> = emptyList()
    private var index = 0
    /** La réponse choisie : -1 pas encore, [TIMEOUT] temps écoulé. */
    private var chosen = -1
    private var score = 0
    /** Points du mode chronométré (bonne réponse + bonus de vitesse). */
    var points = 0
        private set
    private var timeouts = 0
    private val missedNow = ArrayList<String>()

    /** Fin du temps pour la question en cours (0 = pas encore lancé). */
    var deadline = 0L
    private var allowed = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var ticker: Runnable? = null

    private fun start(a: MainActivity) {
        ids = if (review) a.store.quizMissed.mapNotNull { QuizBank.byId(it) }.shuffled().take(QUIZ_LENGTH).map { it.id }
        else QuizBank.draw(theme!!, QUIZ_LENGTH, a.store.quizMissed, recent = a.store.quizRecent).map { it.id }
        // On retient les questions tirées, pour ne pas les reposer trop vite.
        a.store.sawQuestions(ids)
        index = 0; chosen = -1; score = 0; points = 0; timeouts = 0; deadline = 0L; missedNow.clear()
    }

    private val colors get() = theme?.colors() ?: Palette.URGENT
    private val title get() = if (review) "Mes erreurs" else theme!!.title

    override fun onLeave(a: MainActivity) = stopTimer()

    override fun build(a: MainActivity): View {
        stopTimer()
        if (ids.isEmpty()) start(a)
        val ui = a.ui
        if (ids.isEmpty()) return ui.page(title, kicker = "Quiz", onBack = { a.back() }) {
            ui.notice(this, "Aucune question à revoir : bravo !", top = 12)
        }
        if (index >= ids.size) return result(a)
        val q = QuizBank.byId(ids[index])!!
        // Réponses mélangées, mais toujours dans le même ordre pour une même question.
        val order = if (q.ordered) q.options.indices.toList() else q.options.indices.shuffled(Random(q.id.hashCode()))

        val kicker = if (level == null) "Quiz · $title" else "Quiz chrono · ${level.title} · $title"
        return ui.page("Question ${index + 1} sur ${ids.size}", kicker = kicker, onBack = { a.back() }) {
            addView(progressBar(a, index.toFloat() / ids.size, colors), ui.lp(top = 6))

            val box = ui.vertical {
                background = ui.gradient(colors, 26)
                setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
            }
            box.addView(ui.overline(q.context, 0xCCFFFFFF.toInt()))
            box.addView(ui.text(q.text, 18f, Color.WHITE, bold = true), ui.lp(top = 6))
            addView(box, ui.lp(top = 14))

            val revealed = chosen != -1
            if (level != null && !revealed) addView(timerBar(a, q, level), ui.lp(top = 12))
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
                val head = when {
                    chosen == TIMEOUT -> "Temps écoulé ! Pas grave : la bonne réponse est en vert. "
                    ok -> "Bien vu ! "
                    else -> "Pas tout à fait : la bonne réponse est en vert. "
                }
                ui.notice(this, head + q.explanation, important = !ok, top = 18)
                q.ref?.let { ref -> ui.addButton(this, ui.secondaryButton("Revoir la fiche") { openRef(a, ref) }, top = 12) }
                val last = index + 1 >= ids.size
                ui.addButton(this, ui.primaryButton(if (last) "Voir mon score" else "Question suivante", colors) {
                    index++; chosen = -1; deadline = 0L; a.render(toTop = true)
                }, top = 12)
            } else {
                addView(ui.muted(if (level == null) "Score : $score / $index" else "Points : $points · bonnes réponses : $score / $index", 13f).apply { gravity = Gravity.CENTER }, ui.lp(top = 16))
            }
        }
    }

    /** Le compte à rebours : une barre qui se vide, et les secondes restantes. */
    private fun timerBar(a: MainActivity, q: Question, level: QuizLevel): View {
        val ui = a.ui
        allowed = level.seconds(q) * 1000L
        if (deadline == 0L) deadline = android.os.SystemClock.elapsedRealtime() + allowed
        val box = ui.vertical()
        val label = ui.text("", 14f, ui.c.coral, heavy = true).apply { gravity = Gravity.CENTER }
        val track = LinearLayout(a).apply { background = ui.rounded(ui.c.soft, 6) }
        val fill = View(a).apply { background = ui.gradient(Palette.URGENT, 6, GradientDrawable.Orientation.LEFT_RIGHT); pivotX = 0f }
        track.addView(fill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(10)))
        box.addView(label)
        box.addView(track, ui.lp(top = 6))
        fun update(): Boolean {
            val left = (deadline - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0)
            fill.scaleX = left / allowed.toFloat()
            label.text = "${(left + 999) / 1000} s"
            return left > 0
        }
        update()
        ticker = object : Runnable {
            override fun run() {
                if (update()) handler.postDelayed(this, 50)
                else { ticker = null; timeUp(a, q) }
            }
        }.also { handler.postDelayed(it, 50) }
        return box
    }

    private fun stopTimer() { ticker?.let { handler.removeCallbacks(it) }; ticker = null }

    /** Temps écoulé : la question compte comme ratée, et on montre la réponse. */
    fun timeUp(a: MainActivity, q: Question) {
        stopTimer()
        if (chosen != -1) return
        chosen = TIMEOUT
        timeouts++
        missedNow += q.id
        a.store.quizMissed = a.store.quizMissed + q.id
        a.render()
    }

    private fun answer(a: MainActivity, q: Question, i: Int) {
        val left = if (level != null && allowed > 0) (deadline - android.os.SystemClock.elapsedRealtime()) / allowed.toFloat() else 0f
        stopTimer()
        chosen = i
        if (i == q.correct) {
            score++
            if (level != null) points += QuizLevel.points(left)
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
        val mine = if (level == null) score else points
        if (!review && theme != null) {
            val key = bestKey(theme, level)
            val best = a.store.quizBest(key)
            if (mine > best) { a.store.setQuizBest(key, mine); record = best >= 0 }
        }
        return ui.page("Résultat", kicker = if (level == null) "Quiz · $title" else "Quiz chrono · ${level.title} · $title", onBack = { a.back() }) {
            val box = ui.vertical {
                background = ui.gradient(colors, 28)
                setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(24))
                gravity = Gravity.CENTER_HORIZONTAL
            }
            if (level != null) {
                box.addView(ui.text("$points points", 40f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER })
                box.addView(ui.text("$score / $total bonnes réponses · niveau ${level.title}", 15f, 0xEEFFFFFF.toInt(), bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 2))
            } else box.addView(ui.text("$score / $total", 44f, Color.WHITE, heavy = true).apply { gravity = Gravity.CENTER })
            val msg = when {
                score == total -> "Parfait ! Tu maîtrises ce thème."
                score >= total * 0.7 -> "Très bien ! Encore quelques points à revoir."
                score >= total * 0.4 -> "C'est un bon début. Relis les fiches liées aux erreurs, puis rejoue."
                else -> "Ce thème est nouveau pour toi : c'est normal. Les explications sont là pour apprendre."
            }
            box.addView(ui.text(msg, 16f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            if (record) box.addView(ui.text("Nouveau record !", 14f, 0xEEFFFFFF.toInt(), heavy = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            addView(box, ui.lp(top = 12))

            if (level != null) {
                val harder = QuizLevel.entries.getOrNull(level.ordinal + 1)
                val easier = QuizLevel.entries.getOrNull(level.ordinal - 1)
                when {
                    timeouts >= 3 && easier != null -> {
                        ui.notice(this, "$timeouts questions sans réponse à temps. Le chrono est là pour s'entraîner, pas pour stresser : essaie le niveau « ${easier.title} », puis remonte.", top = 16)
                        ui.addButton(this, ui.secondaryButton("Passer en « ${easier.title} »") { a.store.quizLevel = easier.ordinal; a.replace(QuizScreen(theme, review, easier)) }, top = 10)
                    }
                    score >= total * 0.8 && timeouts == 0 && harder != null -> {
                        ui.notice(this, "Tu as répondu juste et à temps : prêt{e} pour le niveau « ${harder.title} » ?", top = 16)
                        ui.addButton(this, ui.secondaryButton("Passer en « ${harder.title} »") { a.store.quizLevel = harder.ordinal; a.replace(QuizScreen(theme, review, harder)) }, top = 10)
                    }
                    timeouts > 0 -> ui.notice(this, "$timeouts question${if (timeouts > 1) "s" else ""} sans réponse à temps : elle${if (timeouts > 1) "s reviendront" else " reviendra"} dans tes prochaines séries.", top = 16)
                }
            }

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
                a.replace(QuizScreen(theme, review, level))
            }, top = 22)
            if (!review && a.store.quizMissed.isNotEmpty()) ui.addButton(this, ui.secondaryButton("Revoir mes erreurs") { a.replace(QuizScreen(null, review = true, level = level)) }, top = 10)
            ui.addButton(this, ui.secondaryButton("Autres thèmes") { a.back() }, top = 10)
        }
    }
}
