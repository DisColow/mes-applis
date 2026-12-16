package com.discolow.bouclier.ui

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import com.discolow.bouclier.data.Article
import com.discolow.bouclier.data.Attitudes
import com.discolow.bouclier.data.Block
import java.text.Normalizer

/** La carte « Mes attitudes » de l'accueil. */
fun attitudeCard(a: MainActivity): View {
    val ui = a.ui
    val box = ui.horizontal {
        background = ui.ripple(ui.gradient(Palette.ATTITUDE, 28), light = true)
        setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(20))
        elevation = ui.dpf(4f)
        contentDescription = "Mes attitudes : ce que j'ai le droit de faire au quotidien, et comment"
        setOnClickListener { a.go(ArticleListScreen(Kind.ATTITUDE)) }
    }
    box.addView(GlyphView(a, Glyph.HANDS, 0x33FFFFFF, 0.26f), LinearLayout.LayoutParams(ui.dp(56), ui.dp(56)).apply { rightMargin = ui.dp(14) })
    val t = ui.vertical()
    t.addView(ui.text("Mes attitudes", 21f, Color.WHITE, heavy = true))
    t.addView(ui.text("Ce que tu as le droit de faire au quotidien sans que ça pose de problème, et la bonne manière de le faire.", 14f, 0xEEFFFFFF.toInt()), ui.lp(top = 2))
    box.addView(t, ui.lp(0, weight = 1f))
    box.addView(ui.text("›", 30f, Color.WHITE))
    return box
}

/** Une attitude trouvée, avec la fiche d'où elle vient. */
class Found(val kind: Kind, val article: Article, val verdict: Block.Verdict)

/** Toutes les attitudes jugées dans l'appli (quotidien, défense, séduction, applis). */
fun allVerdicts(): List<Found> = listOf(Kind.ATTITUDE, Kind.SOCIAL, Kind.APPROACH, Kind.DATING).flatMap { k ->
    k.articles.flatMap { art -> art.blocks.filterIsInstance<Block.Verdict>().map { Found(k, art, it) } }
}.filterNot { it.verdict.action.startsWith("Elle ") } // les situations qui la décrivent, elle, ne sont pas tes attitudes

private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace('’', '\'')

/** Les attitudes qui contiennent tous les mots cherchés (sans tenir compte des accents ni des majuscules). */
fun searchVerdicts(query: String, all: List<Found> = allVerdicts()): List<Found> {
    val words = norm(query).split(Regex("[^a-z0-9']+")).filter { it.length >= 2 }
    if (words.isEmpty()) return emptyList()
    return all.filter { f ->
        val hay = norm(f.verdict.action + " " + f.verdict.why + " " + f.verdict.how + " " + f.article.title)
        words.all { hay.contains(it) }
    }.sortedBy { f -> if (words.all { norm(f.verdict.action).contains(it) }) 0 else 1 }
}

/** « Ai-je le droit de… ? » : chercher une attitude dans toutes les fiches. */
class AttitudeSearchScreen : Screen() {
    private var query = ""

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val all = allVerdicts()
        return ui.page("Ai-je le droit de… ?", kicker = "Mes attitudes", onBack = { a.back() }) {
            addView(ui.muted("Tape un mot (partir, bise, alcool, seul, téléphone…). Tu vois si c'est accepté, si ça dépend, ou si c'est mal vu, et la bonne manière de faire.", 14.5f), ui.lp(top = 4))
            val results = ui.vertical()
            lateinit var field: EditText
            fun show() {
                results.removeAllViews()
                val found = searchVerdicts(query, all)
                if (query.isBlank()) {
                    results.addView(ui.overline("Essaie", ui.c.muted), ui.lp(top = 18))
                    val flow = FlowLayout(a, ui.dp(8))
                    for (w in listOf("partir", "bise", "seul", "alcool", "regarder", "téléphone", "refuser", "pleurer", "chef", "casque", "cadeau", "repas")) flow.addView(ui.text(w, 14f, bold = true).apply {
                        background = ui.ripple(ui.rounded(ui.c.soft, 18, ui.c.outline))
                        setPadding(ui.dp(14), ui.dp(9), ui.dp(14), ui.dp(9))
                        setOnClickListener { field.setText(w); field.setSelection(w.length) }
                    }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                    results.addView(flow, ui.lp(top = 10))
                    results.addView(ui.muted("${all.size} attitudes dans l'appli : au quotidien, quand tu te défends, en séduction et sur les applis.", 13f), ui.lp(top = 18))
                } else if (found.isEmpty()) {
                    ui.notice(results, "Rien trouvé pour « $query ». Essaie un autre mot, plus simple, ou parcours les fiches « Mes attitudes ».", top = 18)
                } else {
                    results.addView(ui.overline("${found.size} résultat${if (found.size > 1) "s" else ""}", ui.c.muted), ui.lp(top = 18))
                    for (f in found.take(40)) results.addView(item(a, f), ui.lp(top = 10))
                }
            }
            field = ui.field("Ai-je le droit de…", query) { query = it; show() }
            addView(field, ui.lp(top = 14))
            addView(results)
            show()
            ui.addButton(this, ui.secondaryButton("Parcourir les fiches « Mes attitudes »") { a.go(ArticleListScreen(Kind.ATTITUDE)) }, top = 22)
        }
    }

    private fun item(a: MainActivity, f: Found): View {
        val ui = a.ui
        val box = ui.vertical {
            background = ui.ripple(ui.rounded(ui.c.surface, 20, ui.c.outline))
            setPadding(ui.dp(16), ui.dp(13), ui.dp(16), ui.dp(14))
            setOnClickListener { a.go(ArticleScreen(f.kind, f.article.id)) }
        }
        box.addView(verdictPill(a, f.verdict.level), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        box.addView(ui.text(f.verdict.action, 16f, bold = true), ui.lp(top = 8))
        box.addView(ui.text(f.verdict.why, 14f, ui.c.muted), ui.lp(top = 3))
        if (f.verdict.how.isNotBlank()) box.addView(ui.text("→ " + f.verdict.how, 14.5f, bold = true), ui.lp(top = 6))
        box.addView(ui.muted("${f.kind.title} · ${f.article.title}  ›", 12.5f), ui.lp(top = 8))
        return box
    }
}
