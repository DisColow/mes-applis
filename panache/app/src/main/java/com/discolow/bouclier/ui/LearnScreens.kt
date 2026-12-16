package com.discolow.bouclier.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Article
import com.discolow.bouclier.data.Approaches
import com.discolow.bouclier.data.Attitudes
import com.discolow.bouclier.data.Block
import com.discolow.bouclier.data.Dating
import com.discolow.bouclier.data.DatingTraining
import com.discolow.bouclier.data.Flirt
import com.discolow.bouclier.data.FlirtTraining
import com.discolow.bouclier.data.Lessons
import com.discolow.bouclier.data.Rights
import com.discolow.bouclier.data.Scenario
import com.discolow.bouclier.data.Social
import com.discolow.bouclier.data.Style
import com.discolow.bouclier.data.Techniques
import com.discolow.bouclier.data.Training
import kotlin.random.Random

/** Les rubriques de fiches (défense, puis séduction). */
enum class Kind(val title: String, val intro: String, val glyph: Glyph, val colors: IntArray) {
    LEARN("Comprendre", "Ce qui se passe entre les gens, expliqué clairement, sans sous-entendus.", Glyph.EYE, Palette.LEARN),
    REPLY("Répliquer", "Les techniques pour répondre, avec des phrases prêtes à l'emploi.", Glyph.BUBBLE, Palette.REPLY),
    SOCIAL("Mes droits", "Ce que tu as le droit de faire aux yeux des autres : ce qui est accepté, ce qui dépend du contexte, et ce qui est mal vu.", Glyph.HANDS, Palette.SOCIAL),
    RIGHTS("La loi", "Ce que la loi française te permet pour te défendre, et ce qui se retournerait contre toi.", Glyph.SCALES, Palette.RIGHTS),
    FLIRT("Comprendre la séduction", "Les signes, le flirt, les compliments, le consentement : ce qui se joue quand on se plaît, dit clairement.", Glyph.EYE, Palette.FLIRT),
    APPROACH("Les approches", "Comment s'y prendre selon la situation : une femme à qui tu plais, une inconnue dans la rue, une soirée, une appli… Étape par étape, avec ce qui est bien vu ou non.", Glyph.HANDS, Palette.APPROACH),
    ATTITUDE("Mes attitudes", "Au quotidien : les attitudes que tu peux adopter sans que ça te pose de problème, et surtout la bonne manière de le faire. Pas la loi : ce que les gens acceptent.", Glyph.HANDS, Palette.ATTITUDE),
    DATING("Applis de rencontre", "Le profil, les photos, les messages, le rendez-vous, les silences et les arnaques : tout ce qu'il faut savoir pour les applis, dit clairement.", Glyph.PHONE, Palette.DATING);

    val articles: List<Article> get() = when (this) {
        LEARN -> Lessons.all; REPLY -> Techniques.all; SOCIAL -> Social.all; RIGHTS -> Rights.all
        FLIRT -> Flirt.all; APPROACH -> Approaches.all; DATING -> Dating.all; ATTITUDE -> Attitudes.all
    }
}

class ArticleListScreen(private val kind: Kind) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page(kind.title, onBack = { a.back() }) {
            addView(ui.muted(kind.intro, 14.5f), ui.lp(top = 4))
            if (kind == Kind.SOCIAL || kind == Kind.APPROACH || kind == Kind.DATING || kind == Kind.ATTITUDE) {
                val legend = ui.horizontal()
                for (lvl in 0..2) legend.addView(verdictPill(a, lvl), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = ui.dp(8) })
                addView(legend, ui.lp(top = 14))
                addView(ui.muted(if (kind == Kind.ATTITUDE) "Chaque attitude est accompagnée de la bonne manière de l'adopter. Ce sont les usages les plus courants en France ; ils varient un peu selon les milieux." else if (kind == Kind.SOCIAL) "Ce sont les règles les plus courantes en France. Elles varient un peu selon les milieux et les personnes." else if (kind == Kind.DATING) "Sur une appli aussi, la règle d'or tient : elle peut ne pas répondre, dire non, ou arrêter quand elle veut. Et toi aussi." else "La règle d'or, partout : elle doit pouvoir dire non et partir facilement. Au moindre doute, tu la laisses tranquille.", 13f), ui.lp(top = 8))
            }
            if (kind == Kind.RIGHTS) ui.notice(this, "Droit français, informations générales : ce n'est pas un avis juridique. Pour ta situation précise : France Victimes (116 006) ou un point-justice (consultations gratuites).")
            kind.articles.forEachIndexed { i, art ->
                val num = ui.text("${i + 1}", 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(kind.colors, 14)
                }
                addView(ui.row(num, art.title, art.summary) { a.go(ArticleScreen(kind, art.id)) }, ui.lp(top = if (i == 0) 16 else 10))
            }
        }
    }
}

class ArticleScreen(private val kind: Kind, private val id: String) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val list = kind.articles
        val index = list.indexOfFirst { it.id == id }
        val art = list[index]
        return ui.page(art.title, kicker = kind.title, onBack = { a.back() }) {
            addView(ui.text(art.summary, 16f, ui.c.muted), ui.lp(top = 4))
            var hasSay = false
            for (b in art.blocks) when (b) {
                is Block.Para -> ui.para(this, b.text, top = 12)
                is Block.Head -> {
                    val r = ui.horizontal()
                    r.addView(View(a).apply { background = ui.gradient(kind.colors, 3) }, LinearLayout.LayoutParams(ui.dp(5), ui.dp(20)).apply { rightMargin = ui.dp(10) })
                    r.addView(ui.text(b.text, 18f, heavy = true), ui.lp(0, weight = 1f))
                    addView(r, ui.lp(top = 24))
                }
                is Block.Bullets -> for (item in b.items) addView(bullet(a, item, kind.colors[0]), ui.lp(top = 8))
                is Block.Avoid -> {
                    addView(ui.overline("À éviter", ui.c.coral), ui.lp(top = 16))
                    for (item in b.items) addView(bullet(a, item, ui.c.coral, "×"), ui.lp(top = 6))
                }
                is Block.Say -> { hasSay = true; for (line in b.lines) addView(bubble(a, line), ui.lp(top = 8)) }
                is Block.Note -> ui.notice(this, b.text, important = b.important, top = 16)
                is Block.Verdict -> addView(verdict(a, b), ui.lp(top = 10))
                is Block.Sources -> addView(sourcesBox(a, b.ids), ui.lp(top = 20))
            }
            if (hasSay) addView(ui.muted("Appui long sur une phrase pour la garder dans « Mes phrases ».", 12.5f).apply { gravity = Gravity.CENTER }, ui.lp(top = 16))

            if (index + 1 < list.size) {
                val next = list[index + 1]
                ui.addButton(this, ui.primaryButton("Fiche suivante : ${next.title}", kind.colors) { a.replace(ArticleScreen(kind, next.id)) }, top = 26)
            } else {
                ui.addButton(this, ui.secondaryButton("Retour à la liste") { a.back() }, top = 26)
            }
        }
    }

    private fun verdict(a: MainActivity, b: Block.Verdict): View {
        val ui = a.ui
        val box = ui.vertical {
            background = ui.rounded(ui.c.surface, 20, ui.c.outline)
            setPadding(ui.dp(16), ui.dp(13), ui.dp(16), ui.dp(14))
        }
        box.addView(verdictPill(a, b.level), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        box.addView(ui.text(b.action, 16f, bold = true), ui.lp(top = 8))
        box.addView(ui.text(b.why, 14.5f, ui.c.muted), ui.lp(top = 3))
        if (b.how.isNotBlank()) {
            val how = ui.horizontal {
                gravity = Gravity.TOP
                background = ui.rounded(ui.c.soft, 14)
                setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
            }
            how.addView(View(a).apply { background = ui.gradient(kind.colors, 3) }, LinearLayout.LayoutParams(ui.dp(4), ViewGroup.LayoutParams.MATCH_PARENT).apply { rightMargin = ui.dp(10) })
            val col = ui.vertical()
            col.addView(ui.overline(if (b.level == 2) "À la place" else "La bonne manière", kind.colors[0]))
            col.addView(ui.text(b.how, 14.5f, bold = true), ui.lp(top = 3))
            how.addView(col, ui.lp(0, weight = 1f))
            box.addView(how, ui.lp(top = 10))
        }
        return box
    }

    private fun bullet(a: MainActivity, t: String, color: Int, mark: String = "•"): View {
        val ui = a.ui
        val r = ui.horizontal { gravity = Gravity.TOP }
        r.addView(ui.text(mark, if (mark == "•") 20f else 18f, color, heavy = true).apply { setPadding(ui.dp(2), ui.dp(if (mark == "•") 0 else 1), ui.dp(10), 0); setLineSpacing(0f, 1f) })
        r.addView(ui.text(t, 15.5f), ui.lp(0, weight = 1f))
        return r
    }

    /** Une phrase à dire, en bulle de dialogue ; les répliques de l'autre (« — … ») à gauche, en gris. */
    private fun bubble(a: MainActivity, line: String): View {
        val ui = a.ui
        val other = line.startsWith("— ")
        val tv = ui.text(if (other) line.removePrefix("— ") else line, 15.5f, if (other) ui.c.text else Color.WHITE, bold = !other)
        val r = ui.dpf(18f); val small = ui.dpf(5f)
        tv.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, if (other) intArrayOf(ui.c.soft, ui.c.soft) else kind.colors).apply {
            cornerRadii = if (other) floatArrayOf(small, small, r, r, r, r, r, r) else floatArrayOf(r, r, small, small, r, r, r, r)
        }
        tv.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10))
        if (!other) tv.setOnLongClickListener {
            val phrase = ui.g(line)
            if (phrase !in a.store.phrases) a.store.phrases = a.store.phrases + phrase
            Toast.makeText(a, "Gardée dans Mes phrases", Toast.LENGTH_SHORT).show()
            true
        }
        val wrap = ui.horizontal { gravity = if (other) Gravity.START else Gravity.END }
        wrap.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            if (other) rightMargin = ui.dp(40) else leftMargin = ui.dp(40)
        })
        return wrap
    }
}

/** Les mises en situation d'un domaine : défense (par défaut), séduction, ou applis de rencontre. */
fun scenarios(flirt: Boolean, dating: Boolean = false): List<Scenario> = when {
    dating -> DatingTraining.all
    flirt -> FlirtTraining.all
    else -> Training.all
}

private fun drillColors(flirt: Boolean, dating: Boolean) = when { dating -> Palette.DATING; flirt -> Palette.LOVE; else -> Palette.TRAIN }

/** Le nom d'un style de réponse, selon le domaine. */
fun Style.labelFor(flirt: Boolean) = if (!flirt) label else when (this) {
    Style.PASSIVE -> "Trop en retrait"; Style.AGGRESSIVE -> "Trop insistant{e}"; Style.ASSERTIVE -> "Juste"
}

/** S'entraîner : liste des mises en situation. */
class TrainingScreen(flirt: Boolean = false, private val dating: Boolean = false) : Screen() {
    private val flirt = flirt || dating

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val list = scenarios(flirt, dating)
        val colors = drillColors(flirt, dating)
        val done = a.store.trained.filter { id -> list.any { it.id == id } }
        return ui.page("Mises en situation", kicker = if (dating) "Applis de rencontre" else if (flirt) "Séduction" else "S'entraîner", onBack = { a.back() }) {
            addView(ui.muted(if (dating) "Des moments courants sur une appli : un match, un silence, une proposition, une demande louche… Choisis ce que tu ferais, on t'explique pourquoi." else if (flirt) "Des moments de séduction courants. Pour chacun, choisis ce que tu ferais : ni trop en retrait, ni trop insistant{e}, juste. On t'explique pourquoi." else "Des situations courantes. Pour chacune, choisis la réponse qui te semble la meilleure : on t'explique pourquoi chaque réponse marche ou non.", 14.5f), ui.lp(top = 4))

            val prog = ui.card(this)
            val head = ui.horizontal()
            head.addView(ui.text("Progression", 15.5f, bold = true), ui.lp(0, weight = 1f))
            head.addView(ui.text("${done.size} / ${list.size}", 15.5f, ui.c.green, heavy = true))
            prog.addView(head)
            prog.addView(progressBar(a, done.size.toFloat() / list.size, colors), ui.lp(top = 10))

            list.forEachIndexed { i, sc ->
                val ok = sc.id in done
                val badge = ui.text(if (ok) "✓" else "${i + 1}", 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = if (ok) ui.gradient(intArrayOf(0xFF10B981.toInt(), 0xFF059669.toInt()), 14) else ui.gradient(colors, 14).apply { alpha = 150 }
                }
                addView(ui.row(badge, sc.place, ui.g(sc.situation).let { if (it.length > 90) it.take(88).trimEnd() + "…" else it }) { a.go(ScenarioScreen(i, flirt, dating)) }, ui.lp(top = if (i == 0) 16 else 10))
            }
        }
    }
}

fun progressBar(a: MainActivity, ratio: Float, colors: IntArray = Palette.TRAIN): View {
    val ui = a.ui
    val track = LinearLayout(a).apply { background = ui.rounded(ui.c.soft, 6) }
    val fill = View(a).apply { background = ui.gradient(colors, 6, GradientDrawable.Orientation.LEFT_RIGHT) }
    track.addView(fill, LinearLayout.LayoutParams(0, ui.dp(10), ratio.coerceIn(0.001f, 1f)))
    track.addView(View(a), LinearLayout.LayoutParams(0, ui.dp(10), (1f - ratio).coerceAtLeast(0.001f)))
    return track
}

/** Une mise en situation : on choisit une réponse, on voit l'explication. */
class ScenarioScreen(private val index: Int, flirt: Boolean = false, private val dating: Boolean = false) : Screen() {
    private val flirt = flirt || dating
    private var chosen = -1

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val list = scenarios(flirt, dating)
        val colors = drillColors(flirt, dating)
        val sc: Scenario = list[index]
        // Ordre des réponses mélangé, mais stable pour une même situation.
        val answers = sc.answers.shuffled(Random(sc.id.hashCode()))
        return ui.page("Situation ${index + 1}", kicker = sc.place, onBack = { a.back() }) {
            val box = ui.vertical {
                background = ui.gradient(colors, 26)
                setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
            }
            box.addView(ui.overline("La situation", 0xCCFFFFFF.toInt()))
            box.addView(ui.text(sc.situation, 17f, Color.WHITE, bold = true), ui.lp(top = 6))
            addView(box, ui.lp(top = 10))

            ui.section(this, "Que fais-tu ?", top = 22)
            answers.forEachIndexed { i, ans ->
                val picked = chosen == i
                val revealed = chosen >= 0
                val good = ans.style == Style.ASSERTIVE
                val color = when (ans.style) { Style.ASSERTIVE -> ui.c.green; Style.PASSIVE -> ui.c.warn; Style.AGGRESSIVE -> ui.c.coral }
                val item = ui.vertical {
                    background = ui.ripple(ui.rounded(
                        if (revealed && (picked || good)) (color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000) else ui.c.surface, 22,
                        if (revealed && (picked || good)) color else ui.c.outline,
                    ))
                    setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                    if (!revealed) setOnClickListener {
                        chosen = i
                        if (good) a.store.trained = a.store.trained + sc.id
                        a.render()
                    }
                }
                item.addView(ui.text(ans.text, 15.5f, bold = !revealed || picked || good))
                if (revealed) {
                    item.addView(ui.overline((if (picked) "Ton choix · " else "") + ans.style.labelFor(flirt), color), ui.lp(top = 10))
                    item.addView(ui.text(ans.feedback, 14.5f, ui.c.muted), ui.lp(top = 3))
                }
                addView(item, ui.lp(top = 10))
            }

            if (chosen >= 0) {
                val good = answers[chosen].style == Style.ASSERTIVE
                val okText = if (flirt) "Bien vu ! C'est la réponse juste : sincère, claire, et respectueuse de sa liberté." else "Bien vu ! C'est la réponse affirmée : calme, claire, sans te mettre en tort."
                val koText = if (flirt) "Pas tout à fait. Lis l'explication de la réponse juste (en vert), puis réessaie." else "Pas tout à fait. Lis l'explication de la réponse affirmée (en vert), puis réessaie."
                ui.notice(this, if (good) okText else koText, important = !good, top = 18)
                if (!good) ui.addButton(this, ui.secondaryButton("Réessayer") { chosen = -1; a.render() }, top = 14)
                if (index + 1 < list.size) ui.addButton(this, ui.primaryButton("Situation suivante", colors) { a.replace(ScenarioScreen(index + 1, flirt, dating)) }, top = 12)
                else ui.addButton(this, ui.primaryButton("Terminer", colors) { a.back() }, top = 12)
            }
        }
    }
}

/** Pastille « Accepté » (vert), « Ça dépend » (orange) ou « Mal vu » (rouge). */
fun verdictPill(a: MainActivity, level: Int): View {
    val ui = a.ui
    val (label, color) = when (level) { 0 -> "Accepté" to ui.c.green; 1 -> "Ça dépend" to ui.c.warn; else -> "Mal vu" to ui.c.coral }
    return ui.text(label.uppercase(), 11.5f, color, heavy = true).apply {
        letterSpacing = 0.08f
        background = ui.rounded((color and 0x00FFFFFF) or (if (ui.c.dark) 0x2E000000 else 0x1F000000), 12)
        setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4))
    }
}
