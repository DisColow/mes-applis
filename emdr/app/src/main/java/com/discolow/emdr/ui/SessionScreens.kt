package com.discolow.emdr.ui

import android.view.View
import android.widget.EditText
import com.discolow.emdr.data.Phases
import com.discolow.emdr.data.Protocol
import com.discolow.emdr.data.Session
import com.discolow.emdr.data.SetNote

/*
 * La séance guidée, phase par phase (protocole standard en 8 phases, voir « Comprendre l'EMDR »).
 * La séance en cours vit dans MainActivity.session ; les écrans de la boucle se remplacent
 * (a.replace) pour que la flèche retour ramène à l'écran d'explication de la phase.
 */

private fun MainActivity.s(): Session = session ?: Session().also { session = it }

private fun quote(t: String) = "« ${t.trim()} »"

/** Avant de commencer : conditions, état du moment, lieu sûr. */
class SessionIntroScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        return ui.page("Avant de commencer", "Séance guidée · préparation", { a.back() }) {
            ui.para(this, "Prévoyez 30 à 60 minutes au calme, sans être dérangé(e), avec un casque si vous utilisez le son. Gardez aussi un peu de temps après, pour vous reposer.")
            val c = ui.card(this, "Vérifiez que…")
            for (t in listOf(
                "vous vous sentez assez stable aujourd'hui (pas épuisé(e), pas en pleine crise) ;",
                "vous n'avez pas bu d'alcool ni pris de drogue ;",
                "vous choisissez un souvenir peu chargé, surtout pour les premières fois ;",
                "vous savez que vous pouvez arrêter à tout moment.",
            )) c.addView(ui.text("•  $t", 14.5f), ui.lp(top = 4))
            if (!a.settings.hasSafePlace) {
                ui.notice(this, "Vous n'avez pas encore de lieu sûr. C'est la première chose qu'on prépare en EMDR : un endroit imaginaire où se réfugier si une émotion devient trop forte. Cela prend deux minutes.", ui.c.primary)
                ui.addButton(this, ui.secondaryButton("Créer mon lieu sûr") { a.go(SafePlaceScreen()) })
            } else {
                ui.para(this, "Pour vous mettre en condition, vous pouvez d'abord passer un moment dans votre lieu sûr (${a.settings.safeName.ifBlank { "lieu sûr" }}).", 14, 14.5f)
                ui.addButton(this, ui.secondaryButton("Aller dans mon lieu sûr") { a.go(SafePlaceScreen()) })
            }
            ui.addButton(this, ui.primaryButton("Choisir le souvenir") {
                val s = a.s()
                s.start = System.currentTimeMillis()
                a.go(TargetScreen())
            }, top = 20)
            ui.addButton(this, ui.secondaryButton("Pas aujourd'hui : me stabiliser") { a.replace(StabilizeScreen(fromSession = false)) })
        }
    }
}

/** Évaluation 1 : le souvenir et l'image la pire. */
class TargetScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("Le souvenir", "Évaluation · 1 sur 4", { a.back() }) {
            ui.para(this, "Choisissez un souvenir qui vous dérange encore quand vous y pensez. Pas besoin de tout raconter : quelques mots suffisent pour vous le rappeler.")
            ui.label(this, "Le souvenir, en quelques mots")
            addView(ui.field("Par exemple : la remarque de mon chef en réunion", s.title) { s.title = it }, ui.lp(top = 6))
            ui.label(this, "L'image qui représente le pire moment", "Ce que vous voyez quand vous y repensez : une scène, un visage, un détail.")
            addView(ui.field("Par exemple : tout le monde me regarde", s.image, 2) { s.image = it }, ui.lp(top = 6))
            val err = ui.muted("")
            addView(err, ui.lp(top = 8))
            ui.addButton(this, ui.primaryButton("Suivant") {
                if (s.title.isBlank()) { err.setTextColor(ui.c.danger); err.text = "Donnez au moins quelques mots pour le souvenir." }
                else a.go(NegativeScreen())
            }, top = 16)
        }
    }
}

/** Évaluation 2 : la pensée négative sur soi. */
class NegativeScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("La pensée négative", "Évaluation · 2 sur 4", { a.back() }) {
            ui.para(this, "En regardant cette image, quelle phrase négative sur vous-même vient avec ? Une phrase au présent, qui commence par « Je… », et qui vous semble vraie maintenant, même si vous savez qu'elle ne l'est pas.")
            lateinit var field: EditText
            field = ui.field("Je…", s.negative) { s.negative = it }
            addView(field, ui.lp(top = 12))
            for ((theme, list) in Protocol.BELIEFS) {
                ui.label(this, theme, top = 14)
                addView(ui.chipsSingle(list.map { it.first }, s.negative) { field.setText(it); field.setSelection(it.length) }, ui.lp(top = 6))
            }
            ui.addButton(this, ui.primaryButton("Suivant") {
                if (s.positive.isBlank()) Protocol.positiveFor(s.negative)?.let { s.positive = it }
                a.go(PositiveScreen())
            }, top = 20)
        }
    }
}

/** Évaluation 3 : la pensée positive souhaitée et à quel point on y croit (VOC). */
class PositiveScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("La pensée positive", "Évaluation · 3 sur 4", { a.back() }) {
            ui.para(this, "Quand vous pensez à ce souvenir, qu'aimeriez-vous plutôt penser de vous ? Une phrase positive, réaliste, qui commence par « Je… ».")
            if (s.negative.isNotBlank()) ui.para(this, "Pensée négative : ${quote(s.negative)}", 8, 14f)
            lateinit var field: EditText
            field = ui.field("Je…", s.positive) { s.positive = it }
            addView(field, ui.lp(top = 12))
            Protocol.positiveFor(s.negative)?.let { sug ->
                addView(ui.chipsSingle(listOf(sug), s.positive) { field.setText(it); field.setSelection(it.length) }, ui.lp(top = 8))
            }
            ui.label(this, "À quel point cette phrase vous semble vraie maintenant ?", "Pensez à l'image et ressentez la phrase, « au ventre » plus qu'avec la tête.")
            addView(ui.scale(1, 7, s.vocStart, "1 : complètement fausse", "7 : complètement vraie", Protocol::vocLabel) { s.vocStart = it }, ui.lp(top = 10))
            ui.addButton(this, ui.primaryButton("Suivant") { a.go(FeelingsScreen()) }, top = 20)
        }
    }
}

/** Évaluation 4 : émotions, perturbation (SUD) et localisation dans le corps. */
class FeelingsScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        val body = s.body.split(", ").filter { it.isNotBlank() }.toMutableList()
        return ui.page("Émotions et perturbation", "Évaluation · 4 sur 4", { a.back() }) {
            ui.para(this, "Pensez à l'image et à la phrase ${if (s.negative.isNotBlank()) quote(s.negative) else "négative"}.")
            ui.label(this, "Quelles émotions ressentez-vous maintenant ?")
            addView(ui.chipsMulti(Protocol.EMOTIONS, s.emotions), ui.lp(top = 8))
            ui.label(this, "À combien est la perturbation, maintenant ?", "0 : aucune perturbation, neutre. 10 : la plus forte que vous puissiez imaginer.")
            addView(ui.scale(0, 10, s.sudStart, "0 : neutre", "10 : maximum", Protocol::sudLabel) { s.sudStart = it }, ui.lp(top = 10))
            ui.label(this, "Où la sentez-vous dans le corps ?")
            addView(ui.chipsMulti(Protocol.BODY, body) { s.body = body.joinToString(", ") }, ui.lp(top = 8))
            val err = ui.muted("")
            addView(err, ui.lp(top = 8))
            ui.addButton(this, ui.primaryButton("Suivant") {
                when {
                    s.sudStart < 0 -> { err.setTextColor(ui.c.danger); err.text = "Choisissez un nombre pour la perturbation." }
                    Protocol.isHeavy(s.sudStart) -> a.go(heavyWarning())
                    else -> a.go(DesensitizationIntro())
                }
            }, top = 18)
        }
    }

    private fun heavyWarning() = PageScreen("Un souvenir très chargé", "Prudence") { a ->
        val ui = a.ui
        ui.para(this, "Une perturbation de ${a.s().sudStart} sur 10, c'est beaucoup. Seul(e), avec une appli, un souvenir aussi lourd risque de faire remonter plus que ce qu'on peut gérer.")
        ui.notice(this, "Conseil : choisissez plutôt un souvenir moins chargé (5 ou moins), et travaillez celui-ci avec un ou une thérapeute EMDR.")
        ui.addButton(this, ui.primaryButton("Choisir un autre souvenir") {
            val s = a.s(); s.title = ""; s.image = ""; s.sudStart = -1
            a.popTo { it is TargetScreen }
        }, top = 18)
        ui.addButton(this, ui.secondaryButton("Trouver un ou une thérapeute") { a.go(aboutScreen()) })
        ui.addButton(this, ui.secondaryButton("Continuer quand même", ui.c.warn) { a.replace(DesensitizationIntro()) })
    }
}

/** Phase 4 : explication, puis la première série. */
class DesensitizationIntro : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("Les séries de mouvements", "Désensibilisation", { a.back() }) {
            ui.para(this, "Vous allez faire des séries de mouvements. Pendant chaque série, pensez au souvenir au début, puis laissez venir ce qui vient : des images, des pensées, des émotions, des sensations. Il n'y a rien à chercher, rien à réussir. Comme dans un train : vous regardez le paysage défiler.")
            ui.para(this, "Après chaque série, respirez et notez en quelques mots ce qui est là. Puis on repart avec ça.", size = 14.5f)
            ui.notice(this, "Si c'est trop fort, touchez « Arrêter, c'est trop » : vous serez guidé(e) pour vous calmer. Vous pouvez aussi lever les yeux de l'écran à tout moment.", ui.c.primary)
            val c = ui.card(this, "Votre cible")
            c.addView(ui.text(s.title, 15.5f, bold = true))
            if (s.image.isNotBlank()) c.addView(ui.muted("Image : ${s.image}"), ui.lp(top = 4))
            if (s.negative.isNotBlank()) c.addView(ui.muted("Pensée : ${quote(s.negative)}"), ui.lp(top = 2))
            c.addView(ui.muted("Perturbation : ${s.sudStart}/10" + if (s.body.isNotBlank()) " · ${s.body}" else ""), ui.lp(top = 2))
            ui.addButton(this, ui.primaryButton("Commencer la première série") { a.go(desensitizationSet(a, first = true)) }, top = 20)
        }
    }
}

/** Une série de désensibilisation. */
fun desensitizationSet(a: MainActivity, first: Boolean = false, fromTarget: Boolean = false): Screen {
    val s = a.s()
    val last = s.sets.lastOrNull { it.phase == Phases.DESENSITIZATION }?.note?.takeIf { it.isNotBlank() }
    val cue = when {
        first -> buildString {
            append("Pensez à l'image")
            if (s.image.isNotBlank()) append(" (${s.image.trim()})")
            if (s.negative.isNotBlank()) append(", à la phrase ${quote(s.negative)}")
            if (s.body.isNotBlank()) append(", et à ce que vous sentez : ${s.body.lowercase()}")
            append(". Puis laissez venir ce qui vient.")
        }
        fromTarget -> "Pensez au souvenir de départ tel qu'il est maintenant, à ce qui dérange le plus. Laissez venir."
        last != null -> "Restez avec ça : ${quote(last)}"
        else -> "Restez avec ce qui est là maintenant. Laissez venir."
    }
    return BlsScreen(
        cue, a.settings.config(),
        onDone = { b -> b.s().sets.add(SetNote(Phases.DESENSITIZATION)); b.replace(AfterSetScreen()) },
        onStop = { b ->
            b.s().sets.add(SetNote(Phases.DESENSITIZATION, note = "(série arrêtée : trop fort)"))
            b.replace(AfterSetScreen())
            b.go(sessionStabilize())
        },
    )
}

/** Stabilisation au milieu d'une séance : reprendre (retour à l'écran d'avant) ou refermer. */
private fun sessionStabilize() = StabilizeScreen(
    fromSession = true,
    onResume = { it.back() },
    onClose = { it.popTo { s -> s !is StabilizeScreen }; it.replace(ClosureScreen()) },
)

/** Après une série : respirer, noter ce qui vient, et choisir la suite. */
class AfterSetScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        val set = s.sets.last()
        val n = s.setsIn(Phases.DESENSITIZATION)
        a.journal.save(s) // la séance est gardée même si on quitte l'appli
        val advice = Protocol.afterDesensitizationSet(s, System.currentTimeMillis())
        return ui.page("Série $n terminée", "Désensibilisation", { a.back() }) {
            ui.para(this, "Respirez profondément… et relâchez.")
            ui.label(this, "Qu'est-ce qui vient maintenant ?", "Une image, une pensée, une émotion, une sensation… Quelques mots suffisent (ou rien).")
            addView(ui.field("Ce que je remarque", set.note) { set.note = it }, ui.lp(top = 8))
            when (advice) {
                Protocol.Advice.CHECK_TARGET -> ui.notice(this, "Cela fait plusieurs séries : c'est le moment de revenir au souvenir de départ pour voir où il en est.", ui.c.primary, 16)
                Protocol.Advice.CLOSE -> ui.notice(this, "La séance dure depuis longtemps. Il vaut mieux la refermer maintenant et reprendre ce souvenir une autre fois : le travail continue entre les séances.", ui.c.warn, 16)
                else -> Unit
            }
            val goOn = ui.primaryButton("Continuer avec ça") { a.replace(desensitizationSet(a)) }
            val check = ui.secondaryButton("Revenir au souvenir de départ") { a.replace(SudCheckScreen()) }
            val close = ui.secondaryButton("Refermer la séance") { a.replace(ClosureScreen()) }
            val order = when (advice) {
                Protocol.Advice.CHECK_TARGET -> listOf(ui.primaryButton("Revenir au souvenir de départ") { a.replace(SudCheckScreen()) }, ui.secondaryButton("Continuer avec ça") { a.replace(desensitizationSet(a)) }, close)
                Protocol.Advice.CLOSE -> listOf(ui.primaryButton("Refermer la séance") { a.replace(ClosureScreen()) }, check)
                else -> listOf(goOn, check, close)
            }
            order.forEachIndexed { i, b -> ui.addButton(this, b, top = if (i == 0) 20 else 10) }
            ui.addButton(this, ui.secondaryButton("C'est trop fort", ui.c.danger) { a.go(sessionStabilize()) }, top = 10)
            ui.para(this, "Quand rien ne change d'une série à l'autre, ou que tout semble neutre, revenez au souvenir de départ.", 16, 13.5f)
        }
    }
}

/** Retour à la cible : mesurer la perturbation (SUD). */
class SudCheckScreen : Screen() {
    private var value = -1
    private var askedEcological = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("Retour au souvenir", "Désensibilisation", { a.back() }) {
            ui.para(this, "Repensez au souvenir de départ : ${quote(s.title)}. Qu'est-ce qui vient maintenant, quand vous y pensez ? À combien est la perturbation, de 0 à 10 ?")
            ui.para(this, "Au départ : ${s.sudStart}/10.", 6, 13.5f)
            addView(ui.scale(0, 10, value, "0 : neutre", "10 : maximum", Protocol::sudLabel) { value = it; askedEcological = false; a.render() }, ui.lp(top = 14))
            if (value < 0) return@page
            when (Protocol.afterSudCheck(value)) {
                Protocol.AfterSud.INSTALLATION -> {
                    ui.notice(this, "La perturbation est retombée à 0. On passe à l'installation de la pensée positive.", ui.c.green, 16)
                    ui.addButton(this, ui.primaryButton("Continuer") { record(s); a.replace(InstallationIntro()) }, top = 16)
                }
                Protocol.AfterSud.ASK_ECOLOGICAL -> {
                    ui.notice(this, "Qu'est-ce qui fait que c'est 1, et pas 0 ? Si c'est quelque chose qu'il est juste de ressentir (par exemple : « c'était vraiment injuste »), on peut passer à la suite. Sinon, quelques séries de plus.", ui.c.primary, 16)
                    ui.addButton(this, ui.primaryButton("C'est juste ainsi : passer à l'installation") { record(s); a.replace(InstallationIntro()) }, top = 16)
                    ui.addButton(this, ui.secondaryButton("Encore quelques séries") { record(s); a.replace(desensitizationSet(a, fromTarget = true)) })
                }
                Protocol.AfterSud.CONTINUE -> {
                    val diff = s.sudStart - value
                    ui.para(this, if (diff > 0) "La perturbation a baissé de $diff point${if (diff > 1) "s" else ""}. On continue avec ce qui dérange encore."
                        else "On continue avec ce qui dérange le plus maintenant.", 16, 14.5f)
                    ui.addButton(this, ui.primaryButton("Nouvelle série") { record(s); a.replace(desensitizationSet(a, fromTarget = true)) }, top = 14)
                    ui.addButton(this, ui.secondaryButton("Refermer la séance pour aujourd'hui") { record(s); a.replace(ClosureScreen()) })
                }
            }
        }
    }

    private fun record(s: Session) {
        val last = s.sets.lastOrNull { it.phase == Phases.DESENSITIZATION }
        if (last != null) last.sud = value else s.sets.add(SetNote(Phases.DESENSITIZATION, note = "(mesure)", sud = value))
    }
}

/** Phase 5 : installation de la pensée positive. */
class InstallationIntro : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("La pensée positive", "Installation", { a.back() }) {
            ui.para(this, "Au départ, vous aviez choisi : ${if (s.positive.isNotBlank()) quote(s.positive) else "(aucune phrase)"}. Est-ce qu'elle convient toujours, ou une autre phrase vous parle davantage maintenant ?")
            addView(ui.field("Je…", s.positive) { s.positive = it }, ui.lp(top = 12))
            ui.para(this, "Pendant les séries suivantes (plus courtes), pensez au souvenir et à cette phrase en même temps.", 14, 14.5f)
            ui.addButton(this, ui.primaryButton("Commencer") { a.go(installationSet(a)) }, top = 18)
        }
    }
}

fun installationSet(a: MainActivity): Screen {
    val s = a.s()
    return BlsScreen(
        "Pensez au souvenir et à la phrase ${quote(s.positive.ifBlank { "positive" })}, ensemble.",
        a.settings.config(passes = Protocol.SHORT_PASSES),
        onDone = { b -> b.s().sets.add(SetNote(Phases.INSTALLATION)); b.replace(VocCheckScreen()) },
        onStop = { b -> b.replace(VocCheckScreen()); b.go(sessionStabilize()) },
    )
}

/** Après une série d'installation : à quel point la phrase est vraie (VOC). */
class VocCheckScreen : Screen() {
    private var value = -1

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        return ui.page("À quel point est-ce vrai ?", "Installation", { a.back() }) {
            ui.para(this, "Pensez au souvenir et à la phrase ${quote(s.positive)}. À quel point la sentez-vous vraie maintenant, de 1 à 7 ?")
            if (s.vocStart > 0) ui.para(this, "Au départ : ${s.vocStart}/7.", 6, 13.5f)
            addView(ui.scale(1, 7, value, "1 : fausse", "7 : vraie", Protocol::vocLabel) { value = it; a.render() }, ui.lp(top = 14))
            if (value < 1) return@page
            val tmp = s.sets.lastOrNull { it.phase == Phases.INSTALLATION }
            val old = tmp?.voc
            tmp?.voc = value
            val done = Protocol.installationDone(s)
            if (tmp != null && old != null) tmp.voc = old // on n'enregistre qu'en validant
            if (done) {
                ui.notice(this, "La pensée positive est bien installée.", ui.c.green, 16)
                ui.addButton(this, ui.primaryButton("Passer au scan corporel") { record(s); a.replace(BodyScanScreen()) }, top = 16)
            } else {
                if (value <= 4 && s.setsIn(Phases.INSTALLATION) >= 3) {
                    ui.notice(this, "Si la phrase ne devient pas plus vraie, une autre pensée la bloque peut-être (« oui, mais… »). Notez-la dans le carnet : ce sera une piste pour une prochaine séance.", ui.c.primary, 16)
                }
                ui.addButton(this, ui.primaryButton("Encore une série") { record(s); a.replace(installationSet(a)) }, top = 16)
                ui.addButton(this, ui.secondaryButton("Passer au scan corporel") { record(s); a.replace(BodyScanScreen()) })
            }
        }
    }

    private fun record(s: Session) {
        s.sets.lastOrNull { it.phase == Phases.INSTALLATION }?.voc = value
    }
}

/** Phase 6 : parcourir le corps à la recherche d'une tension restante. */
class BodyScanScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        val scans = s.setsIn(Phases.BODY_SCAN)
        return ui.page("Le scan corporel", "Scan corporel", { a.back() }) {
            ui.para(this, "Fermez les yeux un instant. Pensez au souvenir et à la phrase ${quote(s.positive)}. Parcourez votre corps lentement, du sommet de la tête jusqu'aux pieds.")
            ui.para(this, "Remarquez-vous une tension, une gêne, une sensation inhabituelle ?", 12)
            if (scans >= 4) ui.notice(this, "S'il reste une tension après plusieurs séries, ce n'est pas grave : refermez la séance, elle se dissipera souvent d'elle-même, ou vous la reprendrez la prochaine fois.", ui.c.primary, 14)
            ui.addButton(this, ui.primaryButton("Non, tout est calme") { s.bodyClear = true; a.replace(ClosureScreen()) }, top = 18)
            ui.addButton(this, ui.secondaryButton("Une sensation agréable") { a.replace(bodySet(a, "Restez avec cette sensation agréable, laissez-la se renforcer.")) })
            ui.addButton(this, ui.secondaryButton("Oui, une tension ou une gêne") { a.replace(bodySet(a, "Concentrez-vous sur cette sensation, là où elle est. Laissez venir.")) })
            if (scans >= 2) ui.addButton(this, ui.secondaryButton("Refermer quand même") { s.bodyClear = false; a.replace(ClosureScreen()) })
        }
    }

    private fun bodySet(a: MainActivity, cue: String) = BlsScreen(
        cue, a.settings.config(passes = Protocol.SHORT_PASSES),
        onDone = { b -> b.s().sets.add(SetNote(Phases.BODY_SCAN)); b.replace(BodyScanScreen()) },
        onStop = { b -> b.s().sets.add(SetNote(Phases.BODY_SCAN, note = "(arrêtée)")); b.replace(BodyScanScreen()); b.go(sessionStabilize()) },
    )
}

/** Phase 7 : clôture, bilan, et enregistrement dans le carnet. */
class ClosureScreen : Screen() {
    override fun onBack(a: MainActivity): Boolean = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.s()
        s.sudEnd = s.lastSud
        s.vocEnd = s.lastVoc
        val complete = Protocol.closingStatus(s) == Phases.STATUS_COMPLETE
        return ui.page("Refermer la séance", "Clôture", { a.back() }) {
            val c = ui.card(this, "Bilan")
            c.addView(ui.text(s.title.ifBlank { "Souvenir" }, 15.5f, bold = true))
            c.addView(ui.text("Perturbation : ${fmt(s.sudStart)} → ${fmt(s.sudEnd)} sur 10", 15f), ui.lp(top = 6))
            if (s.positive.isNotBlank()) c.addView(ui.text("${quote(s.positive)} : ${fmt(s.vocStart)} → ${fmt(s.vocEnd)} sur 7", 15f), ui.lp(top = 4))
            val n = s.sets.count { it.phase != Phases.DESENSITIZATION || it.note != "(mesure)" }
            c.addView(ui.muted("$n série${if (n > 1) "s" else ""} · ${minutes(s)} min"), ui.lp(top = 4))

            if (complete) {
                ui.para(this, "Bravo pour ce travail. Le souvenir est toujours là, mais il ne devrait plus faire aussi mal.")
            } else {
                ui.para(this, "La séance n'est pas terminée, et c'est normal : beaucoup de séances EMDR restent ouvertes. Le travail continue souvent tout seul dans les jours qui suivent. Vous reprendrez ce souvenir depuis le carnet.")
                ui.notice(this, "Avant de partir, rangez ce qui reste dans la boîte, puis passez un moment dans votre lieu sûr.", ui.c.primary)
            }
            val row = ui.horizontal()
            row.addView(ui.secondaryButton("La boîte") { a.go(containerScreen()) }, ui.lp(0, weight = 1f))
            row.addView(View(a), ui.lp(ui.dp(10)))
            row.addView(ui.secondaryButton("Lieu sûr") { a.go(SafePlaceScreen()) }, ui.lp(0, weight = 1f))
            addView(row, ui.lp(top = 14))
            ui.addButton(this, ui.secondaryButton("Respirer lentement") { a.go(BreathScreen()) }, top = 10)

            val after = ui.card(this, "Dans les jours qui viennent")
            ui.para(after, "Des souvenirs, des rêves, des pensées ou des émotions peuvent remonter : c'est le signe que le travail continue. Notez-les dans le carnet, sans les analyser, et utilisez le lieu sûr ou la respiration si besoin. Si c'est trop difficile, parlez-en à un professionnel ; en cas de détresse, 3114.", 0, 14.5f)

            ui.label(this, "Ce que je retiens (facultatif)")
            addView(ui.field("Une phrase pour plus tard", s.note, 2) { s.note = it }, ui.lp(top = 6))
            ui.addButton(this, ui.primaryButton("Terminer et enregistrer") {
                s.end = System.currentTimeMillis()
                s.status = Protocol.closingStatus(s)
                a.journal.save(s)
                a.session = null
                a.home()
            }, top = 20)
        }
    }

    private fun fmt(v: Int) = if (v < 0) "?" else "$v"
    private fun minutes(s: Session) = ((System.currentTimeMillis() - s.start) / 60_000).coerceAtLeast(1)
}

/** Le carnet : toutes les séances enregistrées. */
class JournalScreen : Screen() {
    override fun build(a: MainActivity): View {
        val ui = a.ui
        val all = a.journal.all()
        return ui.page("Carnet", null, { a.back() }) {
            if (all.isEmpty()) {
                ui.para(this, "Aucune séance pour l'instant. Les séances guidées s'enregistrent ici, avec leurs mesures et vos notes. Rien ne quitte ce téléphone.")
            }
            for (s in all) {
                val c = ui.card(this, s.title.ifBlank { "Sans titre" }, formatDate(s.start))
                c.addView(ui.text("Perturbation ${v(s.sudStart)} → ${v(s.lastSud)}" + (if (s.positive.isNotBlank()) " · pensée positive ${v(s.vocStart)} → ${v(s.lastVoc)}" else ""), 14.5f))
                c.addView(statusLine(ui, s), ui.lp(top = 6))
                (c.parent as View).setOnClickListener { a.go(SessionDetailScreen(s.id)) }
            }
        }
    }
}

private fun v(x: Int) = if (x < 0) "?" else "$x"

private fun statusLine(ui: Ui, s: Session): View = when (s.status) {
    Phases.STATUS_COMPLETE -> ui.text("✓ Séance complète", 13.5f, ui.c.green, bold = true)
    Phases.STATUS_PARTIAL -> ui.text("◐ Refermée avant la fin : à reprendre", 13.5f, ui.c.primary, bold = true)
    else -> ui.text("○ Interrompue", 13.5f, ui.c.warn, bold = true)
}

/** Détail d'une séance : évaluation, séries et notes ; la retravailler ou la supprimer. */
class SessionDetailScreen(private val id: Long) : Screen() {
    private var confirmDelete = false

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val s = a.journal.all().firstOrNull { it.id == id } ?: return ui.page("Séance introuvable", null, { a.back() }) {}
        return ui.page(s.title.ifBlank { "Sans titre" }, formatDate(s.start), { a.back() }) {
            addView(statusLine(ui, s), ui.lp(top = 4))
            val e = ui.card(this, "Évaluation")
            fun line(k: String, value: String) { if (value.isNotBlank()) { e.addView(ui.muted(k, 12.5f), ui.lp(top = 8)); e.addView(ui.text(value, 15f)) } }
            line("Image", s.image)
            line("Pensée négative", s.negative)
            line("Pensée positive", s.positive)
            line("Émotions", s.emotions.joinToString(", "))
            line("Dans le corps", s.body)
            line("Perturbation (0-10)", "${v(s.sudStart)} → ${v(s.lastSud)}")
            if (s.positive.isNotBlank()) line("Pensée positive vraie (1-7)", "${v(s.vocStart)} → ${v(s.lastVoc)}")

            val sets = ui.card(this, "Les séries")
            if (s.sets.isEmpty()) sets.addView(ui.muted("Aucune série."))
            s.sets.forEachIndexed { i, set ->
                val phase = when (set.phase) { Phases.INSTALLATION -> "Installation"; Phases.BODY_SCAN -> "Scan corporel"; else -> "Série" }
                val extra = listOfNotNull(set.sud.takeIf { it >= 0 }?.let { "perturbation $it" }, set.voc.takeIf { it >= 0 }?.let { "vrai à $it/7" }).joinToString(" · ")
                sets.addView(ui.text("${i + 1}. $phase" + if (extra.isNotEmpty()) " — $extra" else "", 14f, bold = true), ui.lp(top = if (i == 0) 0 else 8))
                if (set.note.isNotBlank()) sets.addView(ui.muted(set.note, 14f))
            }
            if (s.note.isNotBlank()) {
                val n = ui.card(this, "Ce que je retiens")
                n.addView(ui.text(s.note, 15f))
            }
            ui.addButton(this, ui.primaryButton("Retravailler ce souvenir") {
                a.session = s.again()
                a.go(SessionIntroScreen())
            }, top = 20)
            ui.addButton(this, ui.secondaryButton(if (confirmDelete) "Toucher encore pour supprimer définitivement" else "Supprimer", ui.c.danger) {
                if (confirmDelete) { a.journal.delete(s.id); a.back() } else { confirmDelete = true; a.render() }
            })
        }
    }
}
