package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.discolow.pilote.Settings
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.Agent
import com.discolow.pilote.agent.Memory
import com.discolow.pilote.agent.Tracer
import com.discolow.pilote.debug.JournalProvider
import com.discolow.pilote.debug.TaskTrace
import com.discolow.pilote.ui.JournalActivity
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
        registerReceiver(lockReceiver, android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
        })
        if (locked) hiddenForLock = true
        else if (settings.bubble) overlay.showBubble(settings.bubbleX, settings.bubbleY)
        // Bouton d'accessibilité (barre de navigation ou geste) : ouvre Pilote et écoute tout de suite.
        buttonCallback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
            override fun onClicked(controller: AccessibilityButtonController) { summon(listen = true) }
        }.also { accessibilityButtonController.registerAccessibilityButtonCallback(it) }
    }

    // ---------- Verrouillage : Pilote ne fait rien tant que le téléphone est verrouillé ----------

    private val keyguard by lazy { getSystemService(android.app.KeyguardManager::class.java) }
    private val power by lazy { getSystemService(android.os.PowerManager::class.java) }

    /** Écran éteint, ou écran de verrouillage affiché. */
    val locked get() = !power.isInteractive || keyguard.isKeyguardLocked
    private var hiddenForLock = false

    private val lockReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> onLocked()
                Intent.ACTION_USER_PRESENT, Intent.ACTION_SCREEN_ON -> if (locked) onLocked() else onUnlocked()
            }
        }
    }

    /** Arrête la tâche en cours, coupe le micro et retire tout ce que Pilote affiche. */
    private fun onLocked() {
        if (!::overlay.isInitialized) return
        if (running) stopTask("Arrêté : le téléphone a été verrouillé.")
        if (voice.listening) voice.stopListening()
        overlay.hideAll()
        hiddenForLock = true
    }

    private fun onUnlocked() {
        if (!hiddenForLock) return
        hiddenForLock = false
        if (settings.bubble) overlay.showBubble(settings.bubbleX, settings.bubbleY)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // L'écran de verrouillage peut apparaître sans que l'écran s'éteigne (bouton, verrouillage auto…).
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (locked) { if (!hiddenForLock || running) onLocked() } else onUnlocked()
        }
    }
    override fun onInterrupt() {}

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!running && level >= TRIM_MEMORY_RUNNING_LOW) LocalBrain.release()
    }

    override fun onDestroy() {
        instance = null
        runCatching { unregisterReceiver(lockReceiver) }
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
        if (locked) return
        overlay.showPanel()
        if (listen && !running && !voice.listening) onMic()
    }

    fun refreshSettings() {
        overlay.setMode(settings.stepByStep)
        if (locked) return
        if (settings.bubble) overlay.showBubble(settings.bubbleX, settings.bubbleY) else overlay.hideBubble()
    }

    // ---------- Commandes du panneau ----------

    override fun onSubmit(goal: String) = startTask(goal)

    override fun onMic() {
        if (locked) return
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
        if (locked) return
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

    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onOpenJournal() {
        overlay.hidePanel()
        startActivity(Intent(this, JournalActivity::class.java).putExtra(JournalActivity.EXTRA_FILE, JournalActivity.LAST)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }

    override fun onBubbleMoved(x: Int, y: Int) { settings.bubbleX = x; settings.bubbleY = y }
    override fun onClosed() { if (voice.listening) { voice.stopListening(); overlay.setListening(false) } }

    // ---------- Tâches ----------

    private var currentOptions: Agent.Options? = null

    private var trace: TaskTrace? = null

    /** Leçons tirées des erreurs passées (fichier dans les données privées de l'appli). */
    val memory by lazy { Memory(java.io.File(filesDir, "lecons.json")) }
    private var agent: Agent? = null

    fun startTask(goal: String) {
        if (locked) return
        if (running) {
            // Pilote note encore ses leçons de la tâche précédente : on les abandonne pour ne pas faire attendre.
            val old = task
            if (agent?.learning == true && old != null) {
                brains.forEach { it.cancel() }
                old.cancel()
                scope.launch { old.join(); startTask(goal) }
            }
            return
        }
        voice.stopListening()
        // « Retiens que … » : une leçon dictée par l'utilisateur, pas une tâche.
        Memory.userLesson(goal)?.let { lesson ->
            memory.add("", lesson, fromUser = true)
            overlay.showPanel()
            overlay.log("🧠 C'est noté : $lesson")
            overlay.finished("C'est noté, je m'en souviendrai.", true)
            if (settings.speak) voice.speak("C'est noté, je m'en souviendrai.")
            return
        }
        val journal = if (settings.debug) TaskTrace.newJournal(java.io.File(filesDir, JournalProvider.DIR)) else null
        var firstCloudCall = true
        val t = TaskTrace(journal) { call, sum ->
            // Seul Claude est payant : sa consommation s'ajoute aux totaux du mois et depuis le début.
            if (call.usage.costUsd > 0 || call.brain.startsWith("Claude")) { settings.addUsage(call.usage, firstCloudCall); firstCloudCall = false }
            main.post {
                overlay.setUsage("Σ " + sum.short())
                if (settings.debug) {
                    overlay.log("🔧 ${call.brain} · ${call.purpose} · ${TaskTrace.seconds(call.millis)} · ${call.usage.short()}")
                    if (call.error != null) overlay.log("🔧 erreur : ${call.error}")
                    else overlay.log("🔧 ↳ " + call.response.replace('\n', ' ').take(240))
                }
            }
        }
        trace = t
        val chain = try { buildBrains(t) } catch (e: IllegalStateException) {
            overlay.showPanel(); overlay.finished(e.message ?: "Configuration incomplète.", false); return
        }
        settings.rememberTask(goal)
        val options = Agent.Options(settings.stepByStep, settings.maxSteps, settings.confirmSensitive, announceMs = settings.announceMs,
            plan = settings.makePlan, learn = settings.learn)
        currentOptions = options
        overlay.debug = settings.debug
        overlay.taskStarted(goal, journal = journal != null)
        overlay.log("🧠 ${chain.primary.name}" + (chain.backup?.let { " (secours : ${it.name})" } ?: ""))
        t.header(listOf(
            "Date : " + java.text.SimpleDateFormat("d MMMM yyyy, HH:mm:ss", java.util.Locale.FRANCE).format(java.util.Date()),
            "Demande : $goal",
            "Cerveau : ${chain.primary.name}" + (chain.backup?.let { " (secours : ${it.name})" } ?: ""),
            "Mode : " + (if (options.stepByStep) "pas à pas" else "autonome") + ", ${options.maxSteps} actions max, " +
                "annonce ${options.announceMs} ms, plan ${if (options.plan) "oui" else "non"}, " +
                "capture : locale ${if (settings.localVision) "oui" else "non"} / Claude ${if (settings.cloudVision) "oui" else "non"}",
            "Pilote ${packageManager.getPackageInfo(packageName, 0).versionName}, Android ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MODEL}",
        ))
        t.event("Consignes système (envoyées à chaque appel, identiques)", com.discolow.pilote.agent.Prompts.SYSTEM)
        val ui = SpeakingUi(overlay, t)
        val agent = Agent(eyes, hands, ui, chain, options, t, if (settings.learn) memory else null)
        this.agent = agent
        val taskBrains = brains
        task = scope.launch {
            try {
                agent.run(goal)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "tâche interrompue", e)
                overlay.finished("Erreur : ${e.message ?: e}", false)
                t.event("Erreur inattendue", Log.getStackTraceString(e))
                endTrace(t, "Erreur : ${e.message ?: e}", false)
            } finally {
                overlay.setPassThrough(false)
                taskBrains.forEach { if (it is CloudBrain) it.close() }
            }
        }
    }

    fun stopTask(reason: String = "Arrêté.") {
        val t = task ?: return
        brains.forEach { it.cancel() }
        t.cancel()
        task = null
        // La tâche était finie, Pilote notait seulement ses leçons : on garde le message de fin.
        if (agent?.learning == true) return
        if (::overlay.isInitialized) {
            overlay.stopWaiting()
            overlay.setPassThrough(false)
            overlay.finished(reason, false)
            trace?.let { endTrace(it, if (reason == "Arrêté.") "Arrêté par l'utilisateur." else reason, false) }
        }
    }

    /** Fin de tâche : résumé des tokens dans le panneau, le journal et les réglages. */
    private fun endTrace(t: TaskTrace, message: String, success: Boolean) {
        if (trace !== t) return
        trace = null
        t.event((if (success) "✓ " else "✗ ") + "Fin : $message", t.summary())
        overlay.setUsage("")
        if (t.calls > 0) {
            overlay.log("Σ " + t.summary())
            settings.lastTaskUsage = t.summary()
        }
    }

    private fun buildBrains(tracer: Tracer): Agent.BrainChain {
        val model = ModelStore.activeModel(this, settings)
        val local = model?.let { LocalBrain(this, it, settings.localVision, tracer) }
        val cloud = if (settings.hasApiKey) CloudBrain(settings.apiKey, settings.cloudModel, settings.cloudVision, tracer) else null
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

    /** Dernier filet : jamais lire l'écran ni agir pendant que le téléphone est verrouillé. */
    private fun stopIfLocked() {
        if (!locked) return
        onLocked()
        throw kotlinx.coroutines.CancellationException("téléphone verrouillé")
    }

    private val eyes = object : Agent.Eyes {
        override suspend fun look(withImage: Boolean): Agent.View {
            stopIfLocked()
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
            stopIfLocked()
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
    private inner class SpeakingUi(private val o: Overlay, private val t: TaskTrace) : Agent.AgentUi by o {
        // Tout ce qui s'affiche dans le panneau va aussi dans le journal.
        override fun log(line: String) { o.log(line); t.event("Panneau : $line") }
        override fun status(text: String, thinking: Boolean) { o.status(text, thinking) }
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
            endTrace(t, message, success)
            if (settings.speak) voice.speak(message)
        }
    }

    companion object {
        private const val TAG = "Pilote"
        @Volatile var instance: PiloteService? = null
            private set
    }
}
