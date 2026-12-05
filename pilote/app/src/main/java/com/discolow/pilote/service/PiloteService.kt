package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.discolow.pilote.Settings
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.Agent
import com.discolow.pilote.brain.Brain
import com.discolow.pilote.brain.CloudBrain
import com.discolow.pilote.brain.LocalBrain
import com.discolow.pilote.brain.ModelStore
import com.discolow.pilote.overlay.Overlay
import com.discolow.pilote.voice.Voice
import com.discolow.pilote.voice.VoiceActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Le service d'accessibilité : yeux et mains de Pilote, et hôte de la surimpression. */
class PiloteService : AccessibilityService(), Overlay.Callbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var settings: Settings
    private lateinit var overlay: Overlay
    private lateinit var voice: Voice
    private lateinit var reader: ScreenReader
    private lateinit var shots: Screenshots
    private lateinit var executor: Executor
    private var task: Job? = null
    private var brains: List<Brain> = emptyList()
    private var buttonCallback: AccessibilityButtonController.AccessibilityButtonCallback? = null

    val running get() = task?.isActive == true

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        settings = Settings(this)
        reader = ScreenReader(this)
        shots = Screenshots(this)
        executor = Executor(this).apply { onGesture = { x, y -> overlay.tapAnimation(x, y) } }
        voice = Voice(this)
        overlay = Overlay(this, this).apply {
            setMode(settings.stepByStep)
            suggestionsProvider = { settings.lastTasks.take(4) }
        }
        if (settings.bubble) overlay.showBubble(settings.bubbleX, settings.bubbleY)
        // Bouton d'accessibilité (barre de navigation ou geste) : ouvre Pilote et écoute tout de suite.
        buttonCallback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
            override fun onClicked(controller: AccessibilityButtonController) { summon(listen = true) }
        }.also { accessibilityButtonController.registerAccessibilityButtonCallback(it) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!running && level >= TRIM_MEMORY_RUNNING_LOW) LocalBrain.release()
    }

    override fun onDestroy() {
        instance = null
        stopTask()
        buttonCallback?.let { runCatching { accessibilityButtonController.unregisterAccessibilityButtonCallback(it) } }
        if (::overlay.isInitialized) overlay.destroy()
        if (::voice.isInitialized) voice.destroy()
        LocalBrain.release()
        scope.cancel()
        super.onDestroy()
    }

    /** Ouvre le panneau (depuis la bulle, le bouton d'accessibilité, la tuile ou l'appli). */
    fun summon(listen: Boolean) {
        overlay.showPanel()
        if (listen && !running && !voice.listening) onMic()
    }

    fun refreshSettings() {
        overlay.setMode(settings.stepByStep)
        if (settings.bubble) overlay.showBubble(settings.bubbleX, settings.bubbleY) else overlay.hideBubble()
    }

    // ---------- Commandes du panneau ----------

    override fun onSubmit(goal: String) = startTask(goal)

    override fun onMic() {
        if (voice.listening) { voice.stopListening(); overlay.setListening(false); return }
        if (!voice.available) { overlay.status("La reconnaissance vocale n'est pas disponible sur ce téléphone.", false); return }
        overlay.showPanel()
        overlay.setListening(true)
        voice.listen(object : Voice.Listener {
            override fun onPartial(text: String) = onVoicePartial(text)
            override fun onFinal(text: String) = onVoiceFinal(text)
            override fun onError(message: String, needsForeground: Boolean) {
                if (needsForeground) {
                    // Plan B : un écran de dictée au premier plan a toujours accès au micro.
                    startActivity(Intent(this@PiloteService, VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } else onVoiceError(message)
            }
            override fun onEnd() {}
        })
    }

    fun onVoicePartial(text: String) = overlay.setListening(true, text)

    fun onVoiceFinal(text: String) {
        overlay.setListening(false, text)
        if (overlay.answer(text)) { overlay.setInputText(""); return }
        if (settings.autoSendVoice && !running) startTask(text)
    }

    fun onVoiceError(message: String) {
        overlay.setListening(false)
        overlay.status(message, false)
    }

    override fun onStop() {
        if (running) stopTask() else overlay.hidePanel()
    }

    override fun onModeChanged(stepByStep: Boolean) {
        settings.stepByStep = stepByStep
        currentOptions?.stepByStep = stepByStep
    }

    override fun onBubbleMoved(x: Int, y: Int) { settings.bubbleX = x; settings.bubbleY = y }
    override fun onClosed() { if (voice.listening) { voice.stopListening(); overlay.setListening(false) } }

    // ---------- Tâches ----------

    private var currentOptions: Agent.Options? = null

    fun startTask(goal: String) {
        if (running) return
        voice.stopListening()
        val chain = try { buildBrains() } catch (e: IllegalStateException) {
            overlay.showPanel(); overlay.finished(e.message ?: "Configuration incomplète.", false); return
        }
        settings.rememberTask(goal)
        val options = Agent.Options(settings.stepByStep, settings.maxSteps, settings.confirmSensitive, announceMs = settings.announceMs, plan = settings.makePlan)
        currentOptions = options
        overlay.taskStarted(goal)
        overlay.log("🧠 ${chain.primary.name}" + (chain.backup?.let { " (secours : ${it.name})" } ?: ""))
        val ui = SpeakingUi(overlay)
        val agent = Agent(eyes, hands, ui, chain, options)
        task = scope.launch {
            try {
                agent.run(goal)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "tâche interrompue", e)
                overlay.finished("Erreur : ${e.message ?: e}", false)
            } finally {
                overlay.setPassThrough(false)
                brains.forEach { if (it is CloudBrain) it.close() }
            }
        }
    }

    fun stopTask() {
        val t = task ?: return
        brains.forEach { it.cancel() }
        t.cancel()
        task = null
        if (::overlay.isInitialized) {
            overlay.stopWaiting()
            overlay.setPassThrough(false)
            overlay.finished("Arrêté.", false)
        }
    }

    private fun buildBrains(): Agent.BrainChain {
        val model = ModelStore.activeModel(this, settings)
        val local = model?.let { LocalBrain(this, it, settings.localVision) }
        val cloud = if (settings.hasApiKey) CloudBrain(settings.apiKey, settings.cloudModel, settings.cloudVision) else null
        val chain = when (settings.brainMode) {
            Settings.BrainMode.LOCAL -> Agent.BrainChain(local ?: error("Aucun modèle local : télécharge-en un dans l'appli Pilote."), null)
            Settings.BrainMode.CLOUD -> Agent.BrainChain(cloud ?: error("Aucune clé API Claude : ajoute-la dans l'appli Pilote."), null)
            Settings.BrainMode.HYBRID -> when {
                local != null -> Agent.BrainChain(local, cloud)
                cloud != null -> Agent.BrainChain(cloud, null)
                else -> error("Ni modèle local ni clé API : configure au moins l'un des deux dans l'appli Pilote.")
            }
        }
        brains = listOfNotNull(chain.primary, chain.backup)
        return chain
    }

    private val eyes = object : Agent.Eyes {
        override suspend fun look(withImage: Boolean): Agent.View {
            val snap = withContext(Dispatchers.Default) { reader.read() }
            if (!withImage) return Agent.View(snap.state, null, 0, 0, snap)
            // Pilote se cache le temps de la capture, pour ne pas se voir lui-même.
            overlay.setPassThrough(true, hideGlow = true)
            delay(150)
            val shot = try { shots.capture(snap.state) } finally { overlay.setPassThrough(false) }
            return Agent.View(snap.state, shot?.jpeg, shot?.width ?: 0, shot?.height ?: 0, snap)
        }
    }

    private val hands = object : Agent.Hands {
        override suspend fun act(action: Action, view: Agent.View): Pair<Boolean, String> {
            val snap = view.handle as Snapshot
            val gesture = action is Action.Tap || action is Action.LongPress || action is Action.Scroll || action is Action.Swipe || action is Action.Type
            if (gesture) { overlay.setPassThrough(true); delay(60) }
            return try {
                val r = executor.run(action, snap)
                r.ok to r.note
            } finally { if (gesture) overlay.setPassThrough(false) }
        }
    }

    /** Ajoute la voix : lit les questions (puis écoute la réponse) et le résultat final. */
    private inner class SpeakingUi(private val o: Overlay) : Agent.AgentUi by o {
        override suspend fun ask(question: String): String? {
            if (settings.speak) voice.speak(question) { if (o.state == Overlay.State.ASK) onMic() }
            return o.ask(question)
        }
        override fun thought(seen: String, intention: String) {
            o.thought(seen, intention)
            if (settings.speak && settings.speakActions && intention.isNotBlank()) voice.speak(intention)
        }
        override suspend fun showPlan(plan: String, needApproval: Boolean): Agent.Choice {
            if (settings.speak) voice.speak("Mon plan : " + plan.lines().joinToString(". ") { it.trimStart('-', '•', ' ', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', ')') })
            return o.showPlan(plan, needApproval)
        }
        override fun finished(message: String, success: Boolean) {
            o.finished(message, success)
            if (settings.speak) voice.speak(message)
        }
    }

    companion object {
        private const val TAG = "Pilote"
        @Volatile var instance: PiloteService? = null
            private set
    }
}
