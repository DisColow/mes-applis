package com.discolow.bouclier.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.discolow.bouclier.data.Lessons
import com.discolow.bouclier.data.Mantras
import com.discolow.bouclier.data.Rights
import com.discolow.bouclier.data.Techniques
import kotlin.math.min

/** Un pictogramme blanc seul, sur un disque translucide facultatif. */
class GlyphView(ctx: Context, private val glyph: Glyph, private val disc: Int = 0, private val inset: Float = 0.22f) : View(ctx) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        if (disc != 0) { bg.color = disc; canvas.drawCircle(width / 2f, height / 2f, s / 2, bg) }
        val pad = s * inset
        drawGlyph(canvas, glyph, (width - s) / 2 + pad, (height - s) / 2 + pad, s - 2 * pad, ink)
    }
}

class HomeScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page(null, onBack = null) {
            // ——— En-tête : logo, nom, phrase du jour ———
            val hero = ui.vertical {
                background = ui.gradient(Palette.BRAND, 30)
                setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(22))
                elevation = ui.dpf(4f)
            }
            val brand = ui.horizontal()
            brand.addView(GlyphView(a, Glyph.SHIELD, 0x33FFFFFF, 0.2f), LinearLayout.LayoutParams(ui.dp(54), ui.dp(54)).apply { rightMargin = ui.dp(14) })
            val names = ui.vertical()
            names.addView(ui.text("Panache", 28f, Color.WHITE, heavy = true))
            names.addView(ui.text("Tenir ta place. Oser plaire.", 14.5f, 0xE6FFFFFF.toInt()))
            brand.addView(names)
            hero.addView(brand)
            hero.addView(View(a).apply { setBackgroundColor(0x33FFFFFF) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1)).apply { topMargin = ui.dp(18) })
            hero.addView(ui.overline("Phrase du jour", 0xCCFFFFFF.toInt()), ui.lp(top = 14))
            hero.addView(ui.text(Mantras.ofDay(System.currentTimeMillis() / 86_400_000L), 18f, Color.WHITE, bold = true), ui.lp(top = 4))
            addView(hero, ui.lp(top = 10))

            // ——— Bouton Urgence ———
            addView(urgentButton(a), ui.lp(top = 16))
            addView(escalationRow(a, "Une moquerie a commencé et s'emballe ? Les étapes pour la faire redescendre"), ui.lp(top = 12))

            // ——— S'entraîner : le coaching guidé en vedette ———
            ui.section(this, "S'entraîner")
            addView(coachCard(a, Track.DEFENSE), ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.BUBBLE, Palette.REPLY), "Atelier repartie", "Apprendre à répondre du tac au tac : recettes, jokers, réflexes") { a.go(RepartieScreen()) }, ui.lp(top = 12))
            addView(quizRow(a), ui.lp(top = 10))
            addView(memoryRow(a), ui.lp(top = 10))

            // ——— Au quotidien ———
            ui.section(this, "Au quotidien")
            addView(attitudeCard(a), ui.lp(top = 10))
            addView(ui.row(IconView(a, Glyph.EYE, Palette.ATTITUDE), "Ai-je le droit de… ?", "Cherche une attitude : partir, refuser, la bise, rester seul{e}…") { a.go(AttitudeSearchScreen()) }, ui.lp(top = 12))

            // ——— Séduction ———
            ui.section(this, "Séduction")
            addView(seductionCard(a), ui.lp(top = 10))

            // ——— Apprendre ———
            ui.section(this, "Apprendre")
            addView(grid(a, listOf(
                Tile(Glyph.EYE, Palette.LEARN, "Comprendre", "${Lessons.all.size} fiches sur ce qui se passe entre les gens") { a.go(ArticleListScreen(Kind.LEARN)) },
                Tile(Glyph.BUBBLE, Palette.REPLY, "Répliquer", "${Techniques.all.size} techniques, avec les phrases") { a.go(ArticleListScreen(Kind.REPLY)) },
                Tile(Glyph.HANDS, Palette.SOCIAL, "Mes droits", "Ce qui est accepté, ou mal vu, quand je me défends") { a.go(ArticleListScreen(Kind.SOCIAL)) },
                Tile(Glyph.SCALES, Palette.RIGHTS, "La loi", "Ce que dit la loi, en clair") { a.go(ArticleListScreen(Kind.RIGHTS)) },
            )), ui.lp(top = 10))

            // ——— À moi ———
            ui.section(this, "À moi")
            val n = a.store.entries.size
            val f = a.store.favorites.size + a.store.phrases.size
            addView(grid(a, listOf(
                Tile(Glyph.BOOK, Palette.JOURNAL, "Carnet", if (n == 0) "Noter les faits, garder des preuves" else "$n fait${if (n > 1) "s" else ""} noté${if (n > 1) "s" else ""}") { a.go(JournalScreen()) },
                Tile(Glyph.STAR, Palette.STAR, "Mes phrases", if (f == 0) "Tes répliques préférées" else "$f phrase${if (f > 1) "s" else ""} prête${if (f > 1) "s" else ""}") { a.go(PhrasesScreen()) },
            )), ui.lp(top = 10))

            addView(ui.row(IconView(a, Glyph.BOOK, intArrayOf(0xFF0EA5E9.toInt(), 0xFF6366F1.toInt())), "Sur quoi s'appuie Panache", "Les études scientifiques derrière les conseils") { a.go(SourcesScreen()) }, ui.lp(top = 22))
            addView(ui.row(IconView(a, Glyph.GEAR, intArrayOf(0xFF94A3B8.toInt(), 0xFF64748B.toInt())), "Réglages et à propos", "Accords, thème, numéros utiles") { a.go(SettingsScreen()) }, ui.lp(top = 10))
        }
    }

    private fun urgentButton(a: MainActivity): View {
        val ui = a.ui
        val b = ui.horizontal {
            background = ui.ripple(ui.gradient(Palette.URGENT, 30), light = true)
            setPadding(ui.dp(20), ui.dp(22), ui.dp(22), ui.dp(22))
            elevation = ui.dpf(6f)
            contentDescription = "Urgence : une carte pour répondre tout de suite"
            setOnClickListener { a.go(EmergencyScreen()) }
        }
        val badge = FrameLayout(a)
        val halo = View(a).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x26FFFFFF) } }
        badge.addView(halo, FrameLayout.LayoutParams(ui.dp(68), ui.dp(68), Gravity.CENTER))
        badge.addView(GlyphView(a, Glyph.BOLT, 0x33FFFFFF, 0.24f), FrameLayout.LayoutParams(ui.dp(56), ui.dp(56), Gravity.CENTER))
        // Le halo « respire » doucement autour de l'éclair.
        for (prop in listOf("scaleX", "scaleY")) ObjectAnimator.ofFloat(halo, prop, 0.82f, 1.08f).apply {
            duration = 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start()
        }
        b.addView(badge, LinearLayout.LayoutParams(ui.dp(70), ui.dp(70)).apply { rightMargin = ui.dp(14) })
        val t = ui.vertical()
        t.addView(ui.text("URGENCE", 25f, Color.WHITE, heavy = true).apply { letterSpacing = 0.08f })
        t.addView(ui.text("Une carte pour répondre, tout de suite", 14.5f, 0xF2FFFFFF.toInt()))
        b.addView(t, ui.lp(0, weight = 1f))
        b.addView(ui.text("›", 30f, Color.WHITE))
        return b
    }

    private class Tile(val glyph: Glyph, val colors: IntArray, val title: String, val subtitle: String, val onClick: () -> Unit)

    private fun grid(a: MainActivity, tiles: List<Tile>): View {
        val ui = a.ui
        val box = ui.vertical()
        tiles.chunked(2).forEachIndexed { i, pair ->
            val row = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { j, t ->
                val tile = ui.vertical {
                    background = ui.ripple(ui.rounded(ui.c.surface, 24, ui.c.outline))
                    setPadding(ui.dp(16), ui.dp(16), ui.dp(14), ui.dp(16))
                    setOnClickListener { t.onClick() }
                }
                tile.addView(IconView(a, t.glyph, t.colors), LinearLayout.LayoutParams(ui.dp(46), ui.dp(46)))
                tile.addView(ui.text(t.title, 16.5f, heavy = true), ui.lp(top = 12))
                tile.addView(ui.muted(t.subtitle, 13f), ui.lp(top = 2))
                row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (j == 0) rightMargin = ui.dp(12) })
            }
            box.addView(row, ui.lp(top = if (i == 0) 0 else 12))
        }
        return box
    }
}

/** La carte d'un parcours de coaching (progression, prochaine leçon). */
fun coachCard(a: MainActivity, track: Track): View {
    val ui = a.ui
    val done = a.store.lessonsDone.filter { id -> track.lessons.any { it.id == id } }
    val lessons = track.lessons
    val next = lessons.firstOrNull { it.id !in done }
    val open = lessons.count { a.store.challenge(it.id) == 1 }
    val box = ui.vertical {
        background = ui.ripple(ui.gradient(track.colors, 28), light = true)
        setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
        elevation = ui.dpf(4f)
        setOnClickListener { a.go(CoachListScreen(track)) }
    }
    val top = ui.horizontal()
    top.addView(GlyphView(a, if (track == Track.SEDUCTION) Glyph.HEART else Glyph.TARGET, 0x33FFFFFF, 0.24f), LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)).apply { rightMargin = ui.dp(14) })
    val t = ui.vertical()
    t.addView(ui.text(track.title, 21f, Color.WHITE, heavy = true))
    t.addView(ui.text("${done.size} / ${lessons.size} leçons" + (if (open > 0) " · $open défi${if (open > 1) "s" else ""} en cours" else ""), 14f, 0xE6FFFFFF.toInt()))
    top.addView(t, ui.lp(0, weight = 1f))
    top.addView(ui.text("›", 30f, Color.WHITE))
    box.addView(top)
    val bar = LinearLayout(a).apply { background = ui.rounded(0x33FFFFFF, 6) }
    val r = done.size.toFloat() / lessons.size
    bar.addView(View(a).apply { background = ui.rounded(Color.WHITE, 6) }, LinearLayout.LayoutParams(0, ui.dp(8), r.coerceAtLeast(0.001f)))
    bar.addView(View(a), LinearLayout.LayoutParams(0, ui.dp(8), (1 - r).coerceAtLeast(0.001f)))
    box.addView(bar, ui.lp(top = 14))
    box.addView(ui.text(if (next == null) "Parcours terminé. Tu peux refaire les leçons quand tu veux." else "Prochaine leçon : ${next.title}. ${next.goal}", 15f, Color.WHITE, bold = true), ui.lp(top = 12))
    return box
}

/** Premier lancement : ce que fait l'appli, ses limites, et les accords. */
class WelcomeScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page(null, onBack = null) {
            val logo = FrameLayout(a).apply { background = ui.gradient(Palette.BRAND, 36) }
            logo.addView(GlyphView(a, Glyph.SHIELD, 0, 0.24f), FrameLayout.LayoutParams(ui.dp(96), ui.dp(96), Gravity.CENTER))
            addView(logo, LinearLayout.LayoutParams(ui.dp(96), ui.dp(96)).apply { topMargin = ui.dp(28); gravity = Gravity.CENTER_HORIZONTAL })
            addView(ui.text("Bienvenue dans Panache", 26f, heavy = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 20))
            addView(ui.muted("Pour apprendre à ne plus te laisser marcher sur les pieds, et à oser plaire, avec calme et respect.", 15f).apply { gravity = Gravity.CENTER }, ui.lp(top = 6))

            val body = ui.card(this, top = 22)
            point(a, body, Glyph.BOLT, Palette.URGENT, "Urgence", "Tu dis ce qui se passe, une carte sort avec la phrase à dire, comment la dire, et quoi faire ensuite.")
            point(a, body, Glyph.EYE, Palette.LEARN, "Comprendre", "Les choses implicites expliquées clairement : moqueries, sarcasme, sous-entendus, « tests »…")
            point(a, body, Glyph.TARGET, Palette.TRAIN, "Coaching guidé", "Des leçons pas à pas : tu prépares ta phrase, tu la dis à voix haute, et tu repars avec un défi.")
            point(a, body, Glyph.HANDS, Palette.SOCIAL, "Mes droits", "Ce qui est accepté, ce qui dépend, et ce qui est mal vu quand tu te défends. Et ce que dit la loi.")
            point(a, body, Glyph.HANDS, Palette.ATTITUDE, "Mes attitudes", "Au quotidien : ce que tu as le droit de faire sans que ça pose de problème (partir tôt, refuser la bise, rester seul{e}…), et la bonne manière de le faire.")
            point(a, body, Glyph.HEART, Palette.LOVE, "Séduction", "Lire les signes, aborder, proposer un rendez-vous, recevoir un non : avec des cartes, des fiches et un coaching.")
            point(a, body, Glyph.BOOK, Palette.JOURNAL, "Carnet", "Pour noter les faits et garder des preuves. Tout reste dans ton téléphone.")

            ui.notice(this, "Panache n'est ni un avocat ni un thérapeute. Les informations sur la loi concernent la France et restent générales. Si tu es en danger, appelle le 17 ou le 112 (ou envoie un SMS au 114).", important = true)

            ui.section(this, "Comment veux-tu qu'on accorde les mots ?")
            addView(ui.muted("Par exemple « Tu n'as pas à rester seul… »", 13.5f), ui.lp(top = 4))
            addView(ui.chips(listOf(0 to "seul(e)", 1 to "seul", 2 to "seule"), a.store.gender) { a.store.gender = it; a.restyle() }, ui.lp(top = 10))

            ui.addButton(this, ui.primaryButton("C'est parti") { a.store.accepted = true; a.restyle(); a.home() }, top = 26)
        }
    }

    private fun point(a: MainActivity, parent: LinearLayout, glyph: Glyph, colors: IntArray, title: String, text: String) {
        val ui = a.ui
        val r = ui.horizontal { gravity = Gravity.TOP; setPadding(0, ui.dp(8), 0, ui.dp(8)) }
        r.addView(IconView(a, glyph, colors), LinearLayout.LayoutParams(ui.dp(36), ui.dp(36)).apply { rightMargin = ui.dp(14) })
        val t = ui.vertical()
        t.addView(ui.text(title, 15.5f, bold = true))
        t.addView(ui.muted(text, 14f))
        r.addView(t, ui.lp(0, weight = 1f))
        parent.addView(r)
    }
}

class SettingsScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Réglages", onBack = { a.back() }) {
            val acc = ui.card(this, "Accords", "Comment accorder les mots qui parlent de toi.")
            acc.addView(ui.chips(listOf(0 to "prêt(e)", 1 to "prêt", 2 to "prête"), a.store.gender) { a.store.gender = it; a.restyle(); a.render() })

            val th = ui.card(this, "Thème")
            th.addView(ui.chips(listOf(0 to "Comme le téléphone", 1 to "Clair", 2 to "Sombre"), a.store.theme) { a.store.theme = it; a.restyle(); a.render() })

            val mo = ui.card(this, "Animations", "Le mouvement quand on change d'écran. « Fondu » est plus doux si le mouvement te gêne.")
            mo.addView(ui.chips(listOf(0 to "Glissement", 1 to "Fondu", 2 to "Aucune"), a.store.motion) { a.store.motion = it; a.render() })

            val sc = ui.card(this, "Raccourci Urgence")
            sc.addView(ui.text("Appuie longtemps sur l'icône de Panache : « Urgence » apparaît. Tu peux le faire glisser sur l'écran d'accueil pour avoir le bouton à un geste de toi.", 14.5f))

            val ab = ui.card(this, "À propos")
            ab.addView(ui.text("Panache t'aide à comprendre les situations sociales difficiles et à y répondre avec calme et fermeté, et t'accompagne en séduction, dans le respect de l'autre. (Panache s'appelait Bouclier dans ses premières versions.) Les cartes d'urgence sont tirées au hasard, sans répéter la même avant d'avoir vu les autres.", 14.5f))
            ab.addView(ui.muted("Rien ne quitte ton téléphone : pas de compte, pas d'internet. Le carnet n'est envoyé que si tu appuies toi-même sur « Envoyer ».", 13.5f), ui.lp(top = 8))
            ui.notice(this, "Ni avocat, ni thérapeute : les informations juridiques concernent la France et restent générales. Pour un avis sur ta situation : France Victimes (116 006) ou un point-justice (consultations gratuites).", important = false)

            ui.addButton(this, ui.secondaryButton("Numéros utiles") { a.go(ArticleScreen(Kind.RIGHTS, "numeros")) }, top = 18)
            ui.addButton(this, ui.secondaryButton("Sources scientifiques") { a.go(SourcesScreen()) })
            ui.addButton(this, ui.secondaryButton("Revoir l'introduction") { a.go(WelcomeScreen()) })
        }
    }
}
