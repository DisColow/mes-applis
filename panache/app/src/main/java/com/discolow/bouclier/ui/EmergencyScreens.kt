package com.discolow.bouclier.ui

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Card
import com.discolow.bouclier.data.Cards
import com.discolow.bouclier.data.Entry
import com.discolow.bouclier.data.Flirt
import com.discolow.bouclier.data.FlirtCards
import com.discolow.bouclier.data.Situation
import com.discolow.bouclier.data.Social

/** Bouton Urgence : choisir ce qui se passe, en un geste. */
class EmergencyScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Que se passe-t-il ?", kicker = "Urgence", onBack = { a.back() }) {
            addView(ui.muted("Respire. Touche ce qui ressemble le plus à la situation : une carte sort tout de suite.", 14.5f), ui.lp(top = 4))
            addView(ui.row(IconView(a, Glyph.HANDS, Palette.TRAIN), "Respirer d'abord", "Une minute guidée pour calmer le corps") { a.go(BreathScreen()) }, ui.lp(top = 14))
            addView(escalationRow(a), ui.lp(top = 10))

            ui.section(this, "Si tu te sens en danger", top = 20)
            for (s in Cards.defense.filter { it.danger }) addView(situationRow(a, s), ui.lp(top = 10))
            ui.section(this, "Autres situations")
            for (s in Cards.defense.filter { !it.danger }) addView(situationRow(a, s), ui.lp(top = 10))
        }
    }
}

/** Coup de pouce séduction : choisir le moment, une carte sort. */
class FlirtHelpScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Qu'est-ce qui se passe ?", kicker = "Coup de pouce", onBack = { a.back() }) {
            addView(ui.muted("Touche le moment que tu vis : une carte sort avec quoi dire ou faire, comment, et la suite.", 14.5f), ui.lp(top = 4))
            addView(ui.row(IconView(a, Glyph.HANDS, Palette.TRAIN), "Respirer d'abord", "Une minute guidée pour calmer le corps") { a.go(BreathScreen()) }, ui.lp(top = 14))
            for ((i, s) in FlirtCards.situations.withIndex()) addView(situationRow(a, s), ui.lp(top = if (i == 0) 18 else 10))
            ui.notice(this, "Toutes les cartes suivent la même règle : elle est libre. Un non, même dit à demi-mot, se respecte tout de suite, avec le sourire.", top = 20)
        }
    }
}

/** Une ligne de situation (Urgence ou Coup de pouce). */
private fun situationRow(a: MainActivity, s: Situation): View {
    val ui = a.ui
    val r = ui.horizontal {
        background = ui.ripple(ui.rounded(ui.c.surface, 22, if (s.danger) (ui.c.coral and 0x00FFFFFF) or 0x66000000 else ui.c.outline))
        setPadding(ui.dp(12), ui.dp(12), ui.dp(14), ui.dp(12))
        setOnClickListener { a.go(CardScreen(s.id)) }
    }
    r.addView(View(a).apply { background = ui.gradient(s.colors, 12) }, LinearLayout.LayoutParams(ui.dp(10), ui.dp(44)).apply { rightMargin = ui.dp(14) })
    val t = ui.vertical()
    t.addView(ui.text(s.name, 16.5f, heavy = true))
    t.addView(ui.muted(s.hint, 13f), ui.lp(top = 1))
    r.addView(t, ui.lp(0, weight = 1f))
    r.addView(ui.text("›", 22f, ui.c.muted).apply { setPadding(ui.dp(10), 0, 0, 0) })
    return r
}

/** La carte tirée pour une situation, avec « Autre carte » (rotation aléatoire, sans répétition). */
class CardScreen(private val situationId: String, private var card: Card? = null) : Screen() {

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = Cards.situation(situationId)
        val current = card ?: a.store.drawCard(situationId).also { card = it }
        return ui.page(s.name, kicker = if (s.flirt) "Coup de pouce" else "Urgence", onBack = { a.back() }) {
            if (s.danger) dangerBanner(a, this)

            val holder = ui.vertical {
                setPadding(ui.dp(22), ui.dp(20), ui.dp(22), ui.dp(24))
                background = CardBackground(s.colors, ui.dpf(30f))
                elevation = ui.dpf(8f)
                cameraDistance = 9000 * resources.displayMetrics.density
            }
            fill(a, holder, current)
            addView(holder, ui.lp(top = 14))

            addView(ui.muted("${Cards.of(situationId).size} cartes tournent pour cette situation.", 12.5f).apply { gravity = Gravity.CENTER }, ui.lp(top = 10))

            ui.addButton(this, ui.primaryButton("Autre carte", s.colors) {
                holder.animate().rotationY(90f).setDuration(150).withEndAction {
                    card = a.store.drawCard(situationId)
                    fill(a, holder, card!!)
                    holder.rotationY = -90f
                    holder.animate().rotationY(0f).setDuration(170).start()
                }.start()
            }, top = 14)
            if (s.flirt) {
                val art = Flirt.byId(Flirt.forSituation(situationId))!!
                ui.addButton(this, ui.secondaryButton("À lire : ${art.title}", Palette.LOVE[0]) {
                    a.go(ArticleScreen(Kind.FLIRT, art.id))
                })
            } else {
                if (situationId in listOf("moquerie", "public", "insulte", "rue")) {
                    ui.addButton(this, ui.primaryButton("Ça continue ? Arrêter l'escalade", ESCALATION_COLORS) { a.go(EscalationScreen()) })
                }
                ui.addButton(this, ui.secondaryButton("Qu'est-ce que j'ai le droit de faire ?", Palette.SOCIAL[0]) {
                    a.go(ArticleScreen(Kind.SOCIAL, Social.forSituation(situationId)))
                })
                ui.addButton(this, ui.secondaryButton("Noter ce qui s'est passé dans le carnet") {
                    a.go(EntryScreen(Entry(situation = situationId)))
                })
            }
        }
    }

    /** Remplit la carte (au premier affichage, puis à chaque nouvelle carte). */
    private fun fill(a: MainActivity, holder: LinearLayout, c: Card) {
        val ui = a.ui
        holder.removeAllViews()
        val top = ui.horizontal()
        top.addView(ui.text(c.title, 18f, Color.WHITE, heavy = true), ui.lp(0, weight = 1f))
        val fav = c.id in a.store.favorites
        val star = GlyphView(a, Glyph.STAR, if (fav) 0x55FFFFFF else 0x22FFFFFF, 0.26f).apply {
            alpha = if (fav) 1f else 0.6f
            contentDescription = if (fav) "Retirer de Mes phrases" else "Garder dans Mes phrases"
            setOnClickListener {
                val on = a.store.toggleFavorite(c.id)
                Toast.makeText(a, if (on) "Gardée dans Mes phrases" else "Retirée de Mes phrases", Toast.LENGTH_SHORT).show()
                fill(a, holder, c)
            }
        }
        top.addView(star, LinearLayout.LayoutParams(ui.dp(40), ui.dp(40)))
        holder.addView(top)

        val action = c.say.startsWith("(")
        holder.addView(ui.overline(if (action) "Fais" else "Dis", 0xCCFFFFFF.toInt()), ui.lp(top = 18))
        val phrase = if (action) c.say.removePrefix("(").removeSuffix(")") else "«\u00A0${c.say}\u00A0»"
        holder.addView(ui.text(phrase, 26f, Color.WHITE, heavy = true).apply { setLineSpacing(0f, 1.12f) }, ui.lp(top = 6))

        holder.addView(View(a).apply { setBackgroundColor(0x40FFFFFF) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1)).apply { topMargin = ui.dp(20) })
        part(a, holder, "Comment", c.how)
        part(a, holder, if (c.situation in FlirtCards.situations.map { it.id }) "Ensuite" else "Si ça continue", c.next)
        part(a, holder, "Pourquoi ça marche", c.why, 0xDDFFFFFF.toInt())
    }

    private fun part(a: MainActivity, holder: LinearLayout, label: String, body: String, color: Int = Color.WHITE) {
        val ui = a.ui
        holder.addView(ui.overline(label, 0xB3FFFFFF.toInt()), ui.lp(top = 16))
        holder.addView(ui.text(body, 15.5f, color), ui.lp(top = 4))
    }
}

/** Encadré « danger » avec les numéros, à un geste. */
fun dangerBanner(a: MainActivity, parent: LinearLayout) {
    val ui = a.ui
    val box = ui.vertical {
        background = ui.rounded((ui.c.coral and 0x00FFFFFF) or (if (ui.c.dark) 0x26000000 else 0x18000000), 22, (ui.c.coral and 0x00FFFFFF) or 0x66000000)
        setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
    }
    box.addView(ui.text("Ta sécurité passe avant tout", 16f, ui.c.coral, heavy = true))
    box.addView(ui.text("Éloigne-toi, va vers du monde. Si tu es en danger, appelle. Si tu ne peux pas parler, envoie un SMS au 114.", 14.5f), ui.lp(top = 4))
    val row = ui.horizontal()
    fun btn(label: String, intent: Intent, first: Boolean) = ui.primaryButton(label, Palette.URGENT) {
        try { a.startActivity(intent) } catch (_: Exception) { Toast.makeText(a, "Impossible d'ouvrir le téléphone", Toast.LENGTH_SHORT).show() }
    }.apply { textSize = 14.5f; setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(12)) }.also {
        row.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (!first) leftMargin = ui.dp(8) })
    }
    btn("Appeler le 17", Intent(Intent.ACTION_DIAL, Uri.parse("tel:17")), true)
    btn("SMS au 114", Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:114")), false)
    btn("112", Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")), false)
    box.addView(row, ui.lp(top = 12))
    parent.addView(box, ui.lp(top = 12))
}
