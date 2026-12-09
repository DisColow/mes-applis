package com.discolow.pilote.agent

import com.discolow.pilote.brain.Brain
import com.discolow.pilote.brain.BrainException
import com.discolow.pilote.brain.StepInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * La boucle de l'agent : regarder l'écran → demander l'action à l'IA → (faire valider) → agir → recommencer.
 * Indépendante d'Android : l'écran, les actions et l'interface sont fournis de l'extérieur.
 */
class Agent(
    private val eyes: Eyes,
    private val hands: Hands,
    private val ui: AgentUi,
    private val brains: BrainChain,
    private val options: Options,
    private val tracer: Tracer = Tracer.NONE,
) {
    data class Options(
        var stepByStep: Boolean,
        val maxSteps: Int,
        val confirmSensitive: Boolean,
        /** En autonome : temps pendant lequel l'action prévue est annoncée avant d'être faite (0 = aucun). */
        val announceMs: Long = 0,
        /** Faire un plan avant la première action. */
        val plan: Boolean = true,
    )

    /** Ce que voit l'agent. [withImage] : faut-il aussi une capture d'écran. */
    interface Eyes {
        suspend fun look(withImage: Boolean): View
    }

    class View(val screen: ScreenState, val image: ByteArray?, val imageWidth: Int, val imageHeight: Int, val handle: Any?)

    interface Hands {
        /** Fait l'action ; renvoie (réussi, remarque). */
        suspend fun act(action: Action, view: View): Pair<Boolean, String>
    }

    enum class Choice { DO, SKIP, STOP, AUTO }

    interface AgentUi {
        fun status(text: String, thinking: Boolean)
        fun log(line: String)
        fun highlight(element: UiElement?)
        suspend fun confirm(action: Action, description: String, reason: String?): Choice
        /** Ce que l'IA voit et ce qu'elle compte faire, avant d'agir. */
        fun thought(seen: String, intention: String) {}
        /** Annonce l'action prévue pendant [millis] ms ; l'utilisateur peut la passer ou tout arrêter. */
        suspend fun announce(description: String, intention: String, millis: Long): Choice = Choice.DO
        /** Montre le plan ; en pas à pas, attend l'accord de l'utilisateur. */
        suspend fun showPlan(plan: String, needApproval: Boolean): Choice = Choice.DO
        /** Pose une question ; renvoie la réponse, ou null si l'utilisateur arrête. */
        suspend fun ask(question: String): String?
        fun finished(message: String, success: Boolean)
    }

    /** Le cerveau principal, et un cerveau de secours plus fort (mode hybride) quand le premier bloque. */
    class BrainChain(val primary: Brain, val backup: Brain?) {
        var current: Brain = primary
            private set
        val canEscalate get() = backup != null && current !== backup
        fun escalate(): Brain? { if (!canEscalate) return null; current = backup!!; return current }
    }

    val history = ArrayList<String>()

    var plan: String? = null
        private set

    suspend fun run(goal: String) {
        var sameScreen = 0
        var failures = 0
        var loopWarnings = 0
        val loopKeys = ArrayList<String>()
        try {
            if (options.plan) {
                // Le plan : ce que l'IA a l'intention de faire, annoncé avant de commencer.
                ui.status("Je prépare un plan…", true)
                val first = eyes.look(false).screen
                plan = try { brains.current.plan(goal, first) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
                tracer.event("Plan", plan ?: "(aucun)")
                plan?.let { p ->
                    if (Safety.normalize(p).startsWith("deja fait")) { ui.finished("C'est déjà fait.", true); return }
                    when (ui.showPlan(p, options.stepByStep)) {
                        Choice.STOP -> { ui.finished("Arrêté.", false); return }
                        Choice.SKIP -> plan = null
                        Choice.AUTO -> options.stepByStep = false
                        Choice.DO -> {}
                    }
                }
            }
            for (step in 1..options.maxSteps) {
                ui.status("Je regarde l'écran…", true)
                val brain = brains.current
                val view = eyes.look(brain.wantsImage)
                tracer.event("Étape $step/${options.maxSteps} — écran lu : ${view.screen.app.ifBlank { view.screen.packageName }}, " +
                    "${view.screen.elements.size} éléments" + (if (view.image != null) ", capture ${view.imageWidth}×${view.imageHeight}" else "") +
                    " · cerveau : ${brain.name}", view.screen.describe())

                ui.status(if (step == 1) "Je réfléchis…" else "Je réfléchis à la suite…", true)
                val decision = try {
                    brain.decide(StepInput(goal, history, view.screen, view.image, view.imageWidth, view.imageHeight, plan))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures++
                    val msg = (e as? BrainException)?.message ?: e.message ?: e.toString()
                    ui.log("⚠ ${brain.name} : $msg")
                    val next = brains.escalate()
                    if (next != null) { ui.log("☁ Je passe à ${next.name}"); continue }
                    if (failures >= 3 || e is BrainException && brain === brains.backup) { ui.finished("Je n'y arrive pas : $msg", false); return }
                    delay(1000)
                    continue
                }
                val action = decision.action
                val label: (Int) -> String? = { id -> view.screen.element(id)?.label?.takeIf { it.isNotBlank() } }
                val text = action.describe(label)
                val intention = action.why.ifBlank { text }
                tracer.event("Décision (${decision.brain.ifBlank { brain.name }})", buildString {
                    if (decision.seen.isNotBlank()) appendLine("vu : ${decision.seen}")
                    if (action.why.isNotBlank()) appendLine("intention : ${action.why}")
                    appendLine("action : $text")
                    if (decision.note.isNotBlank()) appendLine("texte libre : ${decision.note}")
                })
                ui.thought(decision.seen, if (action is Action.Done || action is Action.Ask) "" else intention)

                when (action) {
                    is Action.Done -> {
                        // En mode hybride, un abandon de l'IA locale mérite un essai avec l'IA en ligne.
                        if (!action.success && brains.canEscalate) {
                            ui.log("✗ ${action.message}")
                            brains.escalate()?.let { ui.log("☁ Je passe à ${it.name}") }
                            history.add("L'IA précédente a abandonné : ${action.message}")
                            continue
                        }
                        ui.highlight(null)
                        ui.finished(action.message, action.success)
                        return
                    }
                    is Action.Ask -> {
                        ui.highlight(null)
                        val answer = ui.ask(action.question) ?: run { ui.finished("Arrêté.", false); return }
                        history.add("J'ai demandé : « ${action.question} » — réponse : « $answer »")
                        ui.log("💬 $answer")
                        continue
                    }
                    else -> {}
                }

                // Tourner en rond : on prévient l'IA, puis on passe au secours, puis on s'arrête.
                loopKeys.add(text + "@" + view.screen.signature())
                if (Loops.detect(loopKeys)) {
                    loopWarnings++
                    loopKeys.clear()
                    val next = brains.escalate()
                    when {
                        next != null -> ui.log("🔁 Je tourne en rond : je passe à ${next.name}")
                        loopWarnings >= 2 -> { ui.highlight(null); ui.finished("Je tourne en rond sans avancer, j'arrête.", false); return }
                        else -> ui.log("🔁 Je tourne en rond : je change d'approche")
                    }
                    history.add("⚠ Tu répètes les mêmes actions sans avancer (« $text »). Change complètement d'approche, ou abandonne si c'est impossible.")
                    continue
                }

                val target = action.targetId?.let { view.screen.element(it) }
                ui.highlight(target)
                val sensitive = if (options.confirmSensitive) Safety.reason(action, view.screen) else null
                if (options.stepByStep || sensitive != null) {
                    ui.status(text, false)
                    when (ui.confirm(action, text, sensitive ?: action.why.takeIf { it.isNotBlank() })) {
                        Choice.STOP -> { ui.highlight(null); ui.finished("Arrêté.", false); return }
                        Choice.SKIP -> {
                            history.add("$text — refusé par l'utilisateur, proposer autre chose")
                            ui.log("⤼ Refusé : $text")
                            continue
                        }
                        Choice.AUTO -> options.stepByStep = false
                        Choice.DO -> {}
                    }
                } else if (options.announceMs > 0) {
                    // Autonome : l'action est annoncée un court instant avant d'être faite.
                    when (ui.announce(text, intention, options.announceMs)) {
                        Choice.STOP -> { ui.highlight(null); ui.finished("Arrêté.", false); return }
                        Choice.SKIP -> {
                            history.add("$text — refusé par l'utilisateur, proposer autre chose")
                            ui.log("⤼ Refusé : $text")
                            continue
                        }
                        else -> {}
                    }
                }

                ui.status(text, false)
                ui.log("▶ $text")
                val (ok, note) = hands.act(action, view)
                ui.highlight(null)
                history.add(text + (if (!ok) " — ÉCHEC" else "") + (if (note.isNotBlank()) " ($note)" else ""))
                if (!ok) ui.log("⚠ Échec" + if (note.isNotBlank()) " : $note" else "")
                tracer.event("Résultat : " + (if (ok) "fait" else "ÉCHEC") + if (note.isNotBlank()) " ($note)" else "")

                // Laisser l'écran se mettre à jour, puis vérifier qu'il a changé.
                delay(if (action is Action.OpenApp) 1800 else 900)
                val after = eyes.look(false).screen
                val sig = after.signature()
                if (action is Action.OpenApp && ok) {
                    // Une appli peut se rouvrir sur son dernier écran (ou être déjà ouverte) : l'écran ne change
                    // pas forcément, et ce n'est pas un échec. On dit à l'IA où elle est vraiment.
                    history[history.size - 1] = history.last() + " — au premier plan : ${after.app.ifBlank { after.packageName }}"
                    sameScreen = 0
                } else if (sig == view.screen.signature() && action !is Action.Wait) {
                    tracer.event("L'écran n'a pas changé (${sameScreen + 1} fois de suite)")
                    sameScreen++
                    history[history.size - 1] = history.last() + " — l'écran n'a pas changé"
                    if (sameScreen >= 2) {
                        brains.escalate()?.let { ui.log("☁ Bloqué : je passe à ${it.name}"); sameScreen = 0 }
                    }
                } else sameScreen = 0
            }
            ui.highlight(null)
            ui.finished("J'ai atteint la limite de ${options.maxSteps} actions sans finir.", false)
        } catch (e: CancellationException) {
            ui.highlight(null)
            throw e
        }
    }
}
