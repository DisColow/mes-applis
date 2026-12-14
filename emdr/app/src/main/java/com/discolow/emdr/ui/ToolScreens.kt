package com.discolow.emdr.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.discolow.emdr.data.Protocol

/**
 * « Stop » : quand c'est trop fort. Rassure, propose les exercices de stabilisation,
 * puis (en séance) reprendre ou refermer pour aujourd'hui.
 */
class StabilizeScreen(
    private val fromSession: Boolean,
    private val onResume: ((MainActivity) -> Unit)? = null,
    private val onClose: ((MainActivity) -> Unit)? = null,
) : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("On fait une pause", "Se stabiliser", { a.back() }) {
            ui.para(this, "Vous avez bien fait d'arrêter. Ce qui remonte est un souvenir : il appartient au passé, et ici, maintenant, vous êtes en sécurité.")
            ui.para(this, "Posez les pieds bien à plat sur le sol. Sentez le poids de votre corps sur la chaise. Regardez autour de vous et nommez trois objets que vous voyez.", size = 14.5f)
            val t = ui.card(this, "Choisissez ce qui vous aide")
            ui.addButton(t, ui.secondaryButton("Mon lieu sûr") { a.go(SafePlaceScreen()) }, top = 4)
            ui.addButton(t, ui.secondaryButton("Respirer lentement") { a.go(BreathScreen()) }, top = 10)
            ui.addButton(t, ui.secondaryButton("5-4-3-2-1 (revenir ici et maintenant)") { a.go(groundingScreen()) }, top = 10)
            ui.addButton(t, ui.secondaryButton("Ranger dans la boîte") { a.go(containerScreen()) }, top = 10)
            if (fromSession) {
                ui.notice(this, "Quand vous vous sentez à nouveau stable, vous pouvez reprendre les séries, ou refermer la séance pour aujourd'hui : c'est tout à fait normal qu'une séance reste inachevée.", ui.c.primary, top = 16)
                onResume?.let { r -> ui.addButton(this, ui.primaryButton("Je me sens mieux : reprendre") { r(a) }, top = 16) }
                onClose?.let { c -> ui.addButton(this, ui.secondaryButton("Refermer la séance pour aujourd'hui") { c(a) }) }
            } else {
                ui.addButton(this, ui.primaryButton("Retour à l'accueil") { a.home() }, top = 18)
            }
            ui.addButton(this, ui.secondaryButton("Détresse : appeler le 3114", ui.c.danger) { a.dial3114() }, top = 18)
        }
    }
}

/** Le lieu sûr : le créer, le relire, et le renforcer avec quelques mouvements lents. */
class SafePlaceScreen : Screen() {
    private var editing = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val st = a.settings
        if (editing || !st.hasSafePlace) return buildEdit(a)
        return ui.page(st.safeName.ifBlank { "Mon lieu sûr" }, "Lieu sûr", { a.back() }) {
            val c = ui.card(this)
            if (st.safeDescription.isNotBlank()) ui.para(c, st.safeDescription, 0)
            if (st.safeSenses.isNotBlank()) ui.para(c, st.safeSenses, 10, 14.5f)
            if (st.safeWord.isNotBlank()) c.addView(ui.text("Mot-clé : ${st.safeWord}", 15f, ui.c.primary, bold = true), ui.lp(top = 10))
            ui.para(this, "Installez-vous. Imaginez ce lieu : ce que vous voyez, ce que vous entendez, les odeurs, la température, ce que vous sentez dans le corps. Notez où le corps est le plus détendu.", size = 14.5f)
            ui.addButton(this, ui.primaryButton("M'y rendre (mouvements lents)") { a.go(safePlaceSet(a)) }, top = 18)
            ui.addButton(this, ui.secondaryButton("Modifier") { editing = true; a.render() })
        }
    }

    private fun buildEdit(a: MainActivity): View {
        val ui = a.ui
        val st = a.settings
        var name = st.safeName; var desc = st.safeDescription; var senses = st.safeSenses; var word = st.safeWord
        return ui.page("Créer mon lieu sûr", "Lieu sûr", { if (editing) { editing = false; a.render() } else a.back() }) {
            ui.para(this, "Un lieu, réel ou imaginaire, où vous vous sentez en sécurité, calme et bien. Une plage, une forêt, une pièce de votre enfance, un endroit inventé… Évitez un lieu lié à quelqu'un, ou à un souvenir mêlé.")
            ui.label(this, "Son nom")
            addView(ui.field("Par exemple : la crique", name) { name = it }, ui.lp(top = 6))
            ui.label(this, "Ce que vous y voyez", "Les couleurs, la lumière, les détails.")
            addView(ui.field("Le sable clair, l'eau turquoise, les pins…", desc, 3) { desc = it }, ui.lp(top = 6))
            ui.label(this, "Ce que vous entendez, sentez, ressentez")
            addView(ui.field("Le bruit des vagues, l'odeur du sel, le soleil sur la peau…", senses, 3) { senses = it }, ui.lp(top = 6))
            ui.label(this, "Un mot-clé", "Un mot qui vous y ramène en un instant.")
            addView(ui.field("Par exemple : « crique »", word) { word = it }, ui.lp(top = 6))
            ui.addButton(this, ui.primaryButton("Enregistrer") {
                st.safeName = name.trim(); st.safeDescription = desc.trim(); st.safeSenses = senses.trim(); st.safeWord = word.trim()
                editing = false
                if (st.hasSafePlace) a.render() else a.back()
            }, top = 22)
        }
    }

    private fun safePlaceSet(a: MainActivity): Screen {
        val st = a.settings
        val word = if (st.safeWord.isNotBlank()) " Dites-vous le mot « ${st.safeWord} »." else ""
        return BlsScreen(
            "Imaginez ${st.safeName.ifBlank { "votre lieu sûr" }}. Remarquez ce qui est agréable, et où vous le sentez dans le corps.$word",
            st.config(passes = Protocol.SAFE_PLACE_PASSES, period = Protocol.SAFE_PLACE_PERIOD),
            onDone = { it.replace(safePlaceAfter()) },
            onStop = { it.replace(safePlaceAfter()) },
        )
    }

    private fun safePlaceAfter() = PageScreen("Comment vous sentez-vous ?", "Lieu sûr") { a ->
        val ui = a.ui
        ui.para(this, "Prenez une respiration. Le calme est-il plus présent ?")
        ui.addButton(this, ui.primaryButton("Mieux : encore une série") { a.replace(safePlaceSet(a)) }, top = 18)
        ui.addButton(this, ui.secondaryButton("Ça va, c'est bon") { a.back() })
        ui.addButton(this, ui.secondaryButton("Moins bien", ui.c.warn) {
            a.replace(PageScreen("Ce n'est pas grave", "Lieu sûr") { b ->
                ui.para(this, "Il arrive qu'un souvenir désagréable s'invite dans le lieu sûr. Dans ce cas, n'ajoutez pas de mouvements : imaginez seulement le lieu, ou choisissez-en un autre, plus neutre (un endroit inventé, par exemple).")
                ui.addButton(this, ui.secondaryButton("Choisir un autre lieu") { b.settings.safeName = ""; b.settings.safeDescription = ""; b.replace(SafePlaceScreen()) }, top = 18)
                ui.addButton(this, ui.secondaryButton("Respirer lentement") { b.replace(BreathScreen()) })
                ui.addButton(this, ui.secondaryButton("Retour") { b.back() })
            })
        })
    }
}

/** Respiration lente guidée par un cercle qui grandit (inspirer 4 s) et rétrécit (expirer 6 s). */
class BreathScreen : Screen() {
    override val immersive = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Respirer lentement", "Se stabiliser", { a.back() }) {
            ui.para(this, "Inspirez par le nez pendant que le cercle grandit, expirez doucement par la bouche pendant qu'il rétrécit. Six respirations par minute : deux ou trois minutes suffisent pour sentir le corps se calmer.", size = 14.5f)
            addView(BreathView(a, ui.c), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(340)).apply { topMargin = ui.dp(16) })
            ui.addButton(this, ui.secondaryButton("Terminé") { a.back() }, top = 12)
        }
    }
}

class BreathView(ctx: Context, private val c: Palette) : View(ctx) {
    private val start = SystemClock.uptimeMillis()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val d = resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        val t = ((SystemClock.uptimeMillis() - start) % 10_000) / 1000.0
        val inhale = t < 4
        val k = if (inhale) t / 4 else 1 - (t - 4) / 6
        val e = (0.5 - 0.5 * Math.cos(Math.PI * k)).toFloat() // doux au début et à la fin
        val cx = width / 2f; val cy = height / 2f
        val maxR = minOf(width, height) / 2f - 8 * d
        val minR = maxR * 0.35f
        ring.color = c.outline; ring.strokeWidth = 2 * d
        canvas.drawCircle(cx, cy, maxR, ring)
        fill.color = (Palette.BRAND[0] and 0x00FFFFFF) or (((0.35f + 0.4f * e) * 255).toInt() shl 24)
        canvas.drawCircle(cx, cy, minR + (maxR - minR) * e, fill)
        label.color = c.text; label.textSize = 22 * d
        canvas.drawText(if (inhale) "Inspirez" else "Expirez", cx, cy + 8 * d, label)
        postInvalidateOnAnimation()
    }
}

/** 5-4-3-2-1 : revenir dans l'instant présent par les cinq sens. */
fun groundingScreen() = PageScreen("5-4-3-2-1", "Se stabiliser") { a ->
    val ui = a.ui
    ui.para(this, "Pour revenir ici et maintenant quand une émotion déborde. Prenez votre temps à chaque étape, à voix haute si vous pouvez.")
    val steps = listOf(
        "5" to "choses que vous voyez autour de vous (une couleur, une forme, un détail).",
        "4" to "choses que vous pouvez toucher (le tissu de vos vêtements, la table, vos pieds dans les chaussures).",
        "3" to "sons que vous entendez (même lointains).",
        "2" to "odeurs que vous sentez (ou deux odeurs que vous aimez).",
        "1" to "goût dans la bouche, ou une chose agréable à vous dire.",
    )
    for ((n, t) in steps) {
        val row = ui.horizontal { gravity = Gravity.TOP }
        row.addView(ui.text(n, 30f, ui.c.primary, bold = true), ui.lp(ui.dp(44)))
        row.addView(ui.text(t, 15.5f), ui.lp(0, weight = 1f))
        val card = ui.card(this)
        card.addView(row)
    }
    ui.para(this, "Puis : quel jour sommes-nous ? Où êtes-vous ? Quel âge avez-vous ? Vous êtes ici, aujourd'hui, en sécurité.", 16, 14.5f)
    ui.addButton(this, ui.secondaryButton("Terminé") { a.back() }, top = 18)
}

/** La boîte (le « contenant ») : ranger ce qui reste, pour le reprendre plus tard. */
fun containerScreen() = PageScreen("La boîte", "Se stabiliser") { a ->
    val ui = a.ui
    ui.para(this, "Pour mettre de côté ce qui reste perturbant à la fin d'une séance, en sachant qu'on pourra le reprendre plus tard. Lisez chaque étape, puis fermez les yeux un moment.")
    val steps = listOf(
        "Imaginez un contenant solide : un coffre, un coffre-fort, une malle… Assez grand pour tout ce qui reste. Voyez sa matière, sa couleur, sa serrure.",
        "Mettez dedans tout ce qui vous dérange encore : les images, les pensées, les émotions, les sensations. Elles peuvent prendre la forme qu'elles veulent (une fumée, un objet, un film).",
        "Fermez-le bien. Verrouillez-le. Il ne s'ouvrira que lorsque vous le déciderez, à votre prochaine séance.",
        "Placez-le dans un endroit sûr, loin de vous. Remarquez comment vous vous sentez maintenant que tout est rangé.",
    )
    steps.forEachIndexed { i, t ->
        val card = ui.card(this, "Étape ${i + 1}")
        card.addView(ui.text(t, 15f))
    }
    ui.addButton(this, ui.secondaryButton("C'est rangé") { a.back() }, top = 18)
}
