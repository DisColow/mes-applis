package com.discolow.emdr.ui

import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import com.discolow.emdr.bls.BlsConfig
import com.discolow.emdr.bls.Tones
import com.discolow.emdr.data.Phases
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Écran simple qui défile, construit par une fonction. */
open class PageScreen(
    private val title: String,
    private val step: String? = null,
    private val content: LinearLayout.(MainActivity) -> Unit,
) : Screen() {
    override fun build(a: MainActivity): View = a.ui.page(title, step, { a.back() }) { content(a) }
}

fun MainActivity.dial3114() = runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:3114"))) }
fun MainActivity.openUrl(url: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }

fun formatDate(ms: Long): String = SimpleDateFormat("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRANCE).format(Date(ms))

/** Accueil : séance guidée, stimulation libre, outils de stabilisation, carnet, réglages, aide. */
class HomeScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("EMDR", null, null) {
            addView(ui.muted("Stimulation bilatérale et séances guidées, inspirées du protocole EMDR.", 14.5f))

            val s = ui.card(this, "Séance guidée", "Le protocole pas à pas : choisir un souvenir, le mesurer, des séries de mouvements, installer une pensée positive, puis refermer en douceur. Environ 30 à 60 minutes.")
            ui.addButton(s, ui.primaryButton("Commencer une séance") { a.session = null; a.go(SessionIntroScreen()) })

            val f = ui.card(this, "Stimulation libre", "Juste la boule et le son, autant de séries que vous voulez (par exemple pour vous apaiser, ou pendant une séance avec votre thérapeute à distance).")
            ui.addButton(f, ui.secondaryButton("Lancer une série") { a.go(freeSet(a)) })

            val t = ui.card(this, "Se stabiliser", "Des exercices pour se sentir en sécurité, avant, pendant ou après une séance.")
            val row1 = ui.horizontal()
            row1.addView(ui.secondaryButton("Lieu sûr") { a.go(SafePlaceScreen()) }, ui.lp(0, weight = 1f))
            row1.addView(View(a), ui.lp(ui.dp(10)))
            row1.addView(ui.secondaryButton("Respirer") { a.go(BreathScreen()) }, ui.lp(0, weight = 1f))
            t.addView(row1, ui.lp(top = 12))
            val row2 = ui.horizontal()
            row2.addView(ui.secondaryButton("5-4-3-2-1") { a.go(groundingScreen()) }, ui.lp(0, weight = 1f))
            row2.addView(View(a), ui.lp(ui.dp(10)))
            row2.addView(ui.secondaryButton("La boîte") { a.go(containerScreen()) }, ui.lp(0, weight = 1f))
            t.addView(row2, ui.lp(top = 10))

            val all = a.journal.all()
            val j = ui.card(this, "Carnet", when (all.size) {
                0 -> "Aucune séance pour l'instant. Chaque séance guidée y est enregistrée (seulement sur ce téléphone)."
                else -> "${all.size} séance${if (all.size > 1) "s" else ""}. Dernière : « ${all[0].title.ifBlank { "sans titre" }} », " +
                    "perturbation ${all[0].sudStart} → ${all[0].lastSud}" +
                    (if (all[0].status == Phases.STATUS_PARTIAL) " (à reprendre)" else "") + "."
            })
            ui.addButton(j, ui.secondaryButton("Ouvrir le carnet") { a.go(JournalScreen()) })

            val r = ui.card(this, "Réglages de la stimulation", settingsSummary(a))
            ui.addButton(r, ui.secondaryButton("Régler la boule, le son, la vitesse") { a.go(SettingsScreen()) })

            val h = ui.card(this, "Comprendre et précautions", "Ce qu'est l'EMDR, comment se passe une séance, et quand ne pas l'utiliser seul(e).")
            ui.addButton(h, ui.secondaryButton("Lire") { a.go(aboutScreen()) })
            ui.addButton(h, ui.secondaryButton("Besoin d'aide maintenant : appeler le 3114", ui.c.danger) { a.dial3114() }, top = 10)
        }
    }

    private fun settingsSummary(a: MainActivity): String {
        val st = a.settings
        val speed = BlsConfig.SPEEDS.firstOrNull { it.first == st.period }?.second ?: "${st.period} s"
        val visual = listOf("boule", "côtés lumineux", "yeux fermés")[st.visual.coerceIn(0, 2)]
        val sound = listOf("sans son", "bips gauche-droite", "son qui suit la boule")[st.sound.coerceIn(0, 2)]
        return "$speed · ${st.passes} allers-retours · $visual · $sound" + (if (st.vibrate) " · vibrations" else "")
    }
}

/** Une série libre, puis « encore une » ou « terminer ». */
fun freeSet(a: MainActivity): Screen = BlsScreen(
    "Laissez venir ce qui vient, sans chercher à rien contrôler.",
    a.settings.config(),
    onDone = { it.replace(freeAfter()) },
    onStop = { it.replace(StabilizeScreen(fromSession = false)) },
)

private fun freeAfter() = PageScreen("Série terminée") { a ->
    val ui = a.ui
    ui.para(this, "Respirez profondément… et relâchez.")
    ui.para(this, "Remarquez simplement ce qui est là maintenant : une image, une pensée, une émotion, une sensation. Il n'y a pas de bonne réponse.", size = 14.5f)
    ui.addButton(this, ui.primaryButton("Encore une série") { a.replace(freeSet(a)) }, top = 22)
    ui.addButton(this, ui.secondaryButton("C'est trop fort : me stabiliser") { a.replace(StabilizeScreen(fromSession = false)) })
    ui.addButton(this, ui.secondaryButton("Terminer") { a.home() })
}

/** Premier lancement : à quoi sert l'appli, ses limites, et accord. */
class WelcomeScreen : Screen() {
    override fun onBack(a: MainActivity): Boolean { a.finish(); return true }

    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Bienvenue", "Avant de commencer", null) {
            ui.para(this, "L'EMDR (« désensibilisation et retraitement par les mouvements oculaires ») est une psychothérapie qui aide le cerveau à « digérer » des souvenirs pénibles. Pendant qu'on pense au souvenir, on suit des yeux un mouvement de gauche à droite (ou on entend des sons, on sent des tapotements d'un côté puis de l'autre).")
            ui.para(this, "Cette appli reproduit ce déroulé : la stimulation gauche-droite (boule, son stéréo, vibrations), les mesures, et les étapes d'une séance, avec des exercices pour se stabiliser.")
            ui.notice(this, "Elle ne remplace pas un ou une thérapeute formé(e) à l'EMDR. Seul(e), réservez-la à des gênes légères (une contrariété, un petit souvenir désagréable), pour vous apaiser, ou entre des séances si votre thérapeute est d'accord.")
            ui.notice(
                this,
                "N'utilisez pas les séances guidées seul(e) en cas de traumatisme grave ou répété, de dissociation (impression d'être « hors de soi », trous de mémoire), d'idées suicidaires, de trouble psychiatrique non suivi, de consommation d'alcool ou de drogue, ou pendant une grossesse sans avis médical. " +
                    "Si vous êtes sujet(te) à l'épilepsie, n'utilisez pas la boule : choisissez le son seul.",
                ui.c.danger,
            )
            ui.para(this, "Vous pouvez arrêter à tout moment. Si quelque chose de trop fort remonte, le bouton « Arrêter, c'est trop » vous amène vers des exercices pour vous calmer. En cas de détresse, appelez le 3114 (prévention du suicide, gratuit, 24 h/24) ou le 15.", size = 14.5f)
            ui.para(this, "Vos notes restent sur ce téléphone : rien n'est envoyé sur Internet.", size = 14.5f)
            ui.addButton(this, ui.primaryButton("J'ai compris") {
                a.settings.accepted = true
                a.home()
            }, top = 22)
        }
    }
}

/** Ce qu'est l'EMDR, les 8 phases, les précautions, où trouver de l'aide. */
fun aboutScreen() = PageScreen("Comprendre l'EMDR") { a ->
    val ui = a.ui
    ui.para(this, "L'EMDR a été mise au point par la psychologue américaine Francine Shapiro à la fin des années 1980. Elle est recommandée par la Haute Autorité de santé (2007) et l'Organisation mondiale de la santé (2013) pour le traitement du stress post-traumatique, avec un ou une thérapeute formé(e).")
    ui.para(this, "L'idée : un souvenir pénible reste parfois « coincé » avec ses images, ses émotions et ses sensations d'origine. En y pensant pendant une stimulation qui alterne gauche et droite, le cerveau peut le retraiter : le souvenir reste, mais il ne fait plus aussi mal, et une pensée plus juste sur soi s'installe.")

    val c = ui.card(this, "Les 8 phases d'une séance")
    val phases = listOf(
        "1. Histoire" to "Choisir le souvenir à travailler (la « cible »).",
        "2. Préparation" to "Comprendre la méthode, créer un lieu sûr pour pouvoir se calmer.",
        "3. Évaluation" to "L'image la pire, la pensée négative sur soi, la pensée positive souhaitée (et à quel point on y croit, de 1 à 7), les émotions, la perturbation (de 0 à 10), et où on la sent dans le corps.",
        "4. Désensibilisation" to "Des séries de mouvements en pensant au souvenir, en laissant venir ce qui vient, jusqu'à ce que la perturbation tombe à 0 (ou 1).",
        "5. Installation" to "Penser au souvenir avec la pensée positive, pendant des séries courtes, jusqu'à ce qu'elle semble vraie.",
        "6. Scan corporel" to "Parcourir son corps : s'il reste une tension, quelques séries de plus.",
        "7. Clôture" to "Refermer la séance, même inachevée, et revenir au calme (boîte, lieu sûr).",
        "8. Réévaluation" to "À la séance suivante : où en est le souvenir ? On continue si besoin.",
    )
    for ((t, d) in phases) {
        c.addView(ui.text(t, 15f, bold = true), ui.lp(top = 8))
        c.addView(ui.muted(d, 14f))
    }

    val p = ui.card(this, "Précautions")
    ui.para(p, "• Commencez par un souvenir peu chargé (perturbation de 5 ou moins). Les souvenirs lourds sont à travailler avec un ou une thérapeute.", 4, 14.5f)
    ui.para(p, "• Gardez du temps après la séance. Dans les jours suivants, des souvenirs, des rêves ou des émotions peuvent remonter : c'est fréquent. Notez-les et utilisez le lieu sûr.", 6, 14.5f)
    ui.para(p, "• Si vous vous sentez « déconnecté(e) », engourdi(e), ou submergé(e), arrêtez et faites un exercice de stabilisation (5-4-3-2-1, respiration).", 6, 14.5f)
    ui.para(p, "• Épilepsie photosensible : pas de boule, son seul. Les yeux fatiguent ? Passez aux côtés lumineux ou aux yeux fermés.", 6, 14.5f)

    val h = ui.card(this, "Trouver de l'aide")
    ui.para(h, "Pour trouver un ou une praticien(ne) EMDR certifié(e) en France : l'association EMDR France publie un annuaire.", 4, 14.5f)
    ui.addButton(h, ui.secondaryButton("Annuaire EMDR France") { a.openUrl("https://www.emdr-france.org") })
    ui.para(h, "En cas de détresse ou d'idées suicidaires : 3114 (gratuit, 24 h/24, 7 j/7). Urgence : 15 ou 112.", 12, 14.5f)
    ui.addButton(h, ui.secondaryButton("Appeler le 3114", ui.c.danger) { a.dial3114() })
}

/** Réglages de la stimulation, avec un aperçu. */
class SettingsScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val st = a.settings
        return ui.page("Réglages", "Stimulation", { a.back() }) {
            val m = ui.card(this, "Mouvement")
            m.addView(ui.choices("Vitesse", "Durée d'un aller-retour. En séance, plutôt rapide ; pour se calmer (lieu sûr), plutôt lent.", BlsConfig.SPEEDS.map { it.first to it.second }, st.period) { st.period = it })
            m.addView(ui.choices("Allers-retours par série", "En général 24 à 30 ; les séries d'installation et du lieu sûr sont automatiquement plus courtes.", BlsConfig.PASSES.map { it to "$it" }, st.passes) { st.passes = it })
            m.addView(ui.switchRow("Ralentir aux bouts", "Comme un pendule : plus doux pour les yeux.", st.smooth) { st.smooth = it })
            m.addView(ui.switchRow("En diagonale", "La boule monte et descend aussi, au lieu d'aller tout droit.", st.diagonal) { st.diagonal = it })

            val v = ui.card(this, "Ce qu'on voit")
            v.addView(ui.choices("Affichage", "Côtés lumineux : pour se tapoter les épaules en rythme. Yeux fermés : le son ou les vibrations seulement.",
                listOf(BlsConfig.VISUAL_BALL to "Boule", BlsConfig.VISUAL_SIDES to "Côtés lumineux", BlsConfig.VISUAL_NONE to "Yeux fermés"), st.visual) { st.visual = it })
            v.addView(ui.choices("Couleur", null, BlsConfig.COLORS.mapIndexed { i, c -> i to c.second }, st.color) { st.color = it })
            v.addView(ui.choices("Taille de la boule", null, BlsConfig.SIZES.mapIndexed { i, s -> i to s.second }, st.size) { st.size = it })
            v.addView(ui.switchRow("Compteur", "Affiche le nombre d'allers-retours pendant la série.", st.counter) { st.counter = it })

            val s = ui.card(this, "Son et toucher")
            s.addView(ui.choices("Son (avec un casque)", "Les bips sonnent dans une oreille puis dans l'autre, au rythme de la boule.",
                listOf(Tones.NONE to "Aucun", Tones.BEEPS to "Bips", Tones.FOLLOW to "Son qui suit"), st.sound) { st.sound = it })
            s.addView(ui.switchRow("Vibrations", "Une petite vibration à chaque bout (le téléphone en main ou posé sur les genoux).", st.vibrate) { st.vibrate = it })

            ui.addButton(this, ui.primaryButton("Essayer (série de 6)") {
                a.go(BlsScreen("Aperçu des réglages.", st.config(passes = 6), onDone = { it.back() }, onStop = { it.back() }))
            }, top = 20)
        }
    }
}
