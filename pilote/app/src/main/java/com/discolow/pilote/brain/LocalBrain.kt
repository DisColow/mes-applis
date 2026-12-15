package com.discolow.pilote.brain

import android.content.Context
import android.util.Log
import com.discolow.pilote.agent.ActionParser
import com.discolow.pilote.agent.Prompts
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.runInterruptible
import com.discolow.pilote.agent.ScreenState
import com.discolow.pilote.agent.ModelCall
import com.discolow.pilote.agent.Tracer
import java.io.File

/**
 * Cerveau sur le téléphone : un modèle Gemma 4 (.litertlm) exécuté par LiteRT-LM, sur le GPU
 * (ou le processeur si le GPU refuse). Le modèle reste chargé entre deux tâches.
 */
class LocalBrain(private val context: Context, private val modelFile: File, private val vision: Boolean, private val tracer: Tracer = Tracer.NONE) : Brain {

    override val name = "IA locale (${modelFile.nameWithoutExtension})"
    override val wantsImage get() = vision && visionReady

    @Volatile private var currentConversation: com.google.ai.edge.litertlm.Conversation? = null
    private var visionReady = false

    override suspend fun decide(input: StepInput): Decision = withContext(Dispatchers.Default) {
        val engine = engine(context, modelFile, vision).also { visionReady = vision && engineHasVision }
        val prompt = Prompts.step(input.goal, input.history, input.screen, input.image != null && visionReady,
            if (input.imageWidth > 0) input.imageWidth.toFloat() / input.screen.width else 1f, input.plan, input.lessons) + "\n\n" + Prompts.JSON_FORMAT
        val parts = buildList {
            if (input.image != null && visionReady) add(Content.ImageBytes(input.image))
            add(Content.Text(prompt))
        }
        var lastError: Exception? = null
        // Deux essais : un petit modèle rend parfois un JSON incomplet.
        repeat(2) { attempt ->
            try {
                val text = ask(engine, Prompts.SYSTEM, Contents.of(parts), if (attempt == 0) 0.2 else 0.6, MAX_ANSWER_TOKENS,
                    if (attempt == 0) "étape" else "étape, 2e essai", prompt, parts.size > 1)
                Log.d(TAG, "réponse : $text")
                val json = ActionParser.extractJson(text) ?: throw ActionParser.ParseError("aucun JSON dans la réponse")
                return@withContext Decision(ActionParser.fromJson(json), brain = name, seen = ActionParser.seen(json))
            } catch (e: ActionParser.ParseError) {
                lastError = e
            }
        }
        throw BrainException("l'IA locale a donné une réponse illisible (${lastError?.message})", lastError)
    }

    override suspend fun complete(purpose: String, prompt: String, maxTokens: Int): String? = withContext(Dispatchers.Default) {
        ask(engine(context, modelFile, vision), Prompts.SYSTEM, Contents.of(prompt), 0.3, maxTokens, purpose, prompt, false)
    }

    override suspend fun plan(goal: String, screen: ScreenState, lessons: List<String>): String? = withContext(Dispatchers.Default) {
        val engine = engine(context, modelFile, vision)
        val prompt = Prompts.plan(goal, screen, lessons)
        Prompts.cleanPlan(ask(engine, Prompts.SYSTEM, Contents.of(prompt), 0.2, 200, "plan", prompt, false))
    }

    /**
     * Une question au modèle, dans une conversation neuve. La réponse est bornée en longueur et en temps :
     * un petit modèle peut sinon « bavarder » sans fin.
     */
    private suspend fun ask(engine: Engine, system: String, contents: Contents, temperature: Double, maxTokens: Int,
                            purpose: String, promptText: String, image: Boolean): String {
        val t0 = System.currentTimeMillis()
        val conversation = engine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(system),
                samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = temperature),
                maxOutputToken = maxTokens,
            )
        )
        currentConversation = conversation
        try {
            val reply = withTimeoutOrNull(STEP_TIMEOUT_MS) {
                runInterruptible { conversation.sendMessage(contents) }
            } ?: run {
                runCatching { conversation.cancelProcess() }
                val msg = "l'IA locale a mis plus de ${STEP_TIMEOUT_MS / 1000} s à répondre"
                tracer.call(ModelCall(name, purpose, promptText, image, "", System.currentTimeMillis() - t0, Usage.ZERO, msg))
                throw BrainException(msg)
            }
            val text = reply.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
            // Nombre exact de tokens si LiteRT-LM le donne, sinon une estimation (≈ 4 caractères par token).
            val usage = exactUsage(conversation)
                ?: Usage(input = ((system.length + promptText.length) / 4).toLong(), output = (text.length / 4).toLong(), estimated = true)
            tracer.call(ModelCall(name + " · " + (backendName ?: "?"), purpose, promptText, image, text, System.currentTimeMillis() - t0, usage))
            return text
        } finally {
            currentConversation = null
            runCatching { conversation.close() }
        }
    }

    /** Les compteurs de LiteRT-LM (API non publique en Kotlin : lue par réflexion), ou null s'ils manquent. */
    private fun exactUsage(c: Any): Usage? = runCatching {
        val info = c.javaClass.getMethod("getBenchmarkInfo").invoke(c) ?: return null
        val prefill = (info.javaClass.getMethod("getLastPrefillTokenCount").invoke(info) as Int).toLong()
        val decode = (info.javaClass.getMethod("getLastDecodeTokenCount").invoke(info) as Int).toLong()
        if (prefill > 0) Usage(input = prefill, output = decode) else null
    }.getOrNull()

    override fun cancel() { runCatching { currentConversation?.cancelProcess() } }

    companion object {
        private const val TAG = "PiloteLocal"
        private const val MAX_ANSWER_TOKENS = 320
        private const val STEP_TIMEOUT_MS = 90_000L
        private val lock = Mutex()
        private var engine: Engine? = null
        private var enginePath: String? = null
        private var engineHasVision = false

        /** Charge le modèle une fois (quelques secondes), puis le garde en mémoire. */
        suspend fun engine(context: Context, file: File, vision: Boolean): Engine = lock.withLock {
            val key = file.absolutePath + "|" + vision
            engine?.let { if (enginePath == key) return it }
            release()
            if (!file.exists()) throw BrainException("modèle local introuvable : télécharge-le dans l'appli Pilote")
            val cache = context.cacheDir.absolutePath
            val attempts = buildList {
                if (vision) add(Triple<Backend, Backend?, String>(Backend.GPU(), Backend.GPU(), "GPU + image"))
                add(Triple<Backend, Backend?, String>(Backend.GPU(), null, "GPU"))
                add(Triple<Backend, Backend?, String>(Backend.CPU(), null, "processeur"))
            }
            var last: Throwable? = null
            for ((backend, visionBackend, label) in attempts) {
                try {
                    val e = Engine(EngineConfig(modelPath = file.absolutePath, backend = backend, visionBackend = visionBackend,
                        maxNumTokens = 6144, cacheDir = cache))
                    e.initialize()
                    Log.i(TAG, "modèle chargé ($label)")
                    engine = e; enginePath = key; engineHasVision = visionBackend != null; backendName = label
                    return e
                } catch (t: Throwable) {
                    Log.w(TAG, "échec du chargement ($label)", t)
                    last = t
                }
            }
            throw BrainException("impossible de charger le modèle local (${file.name}) : ${last?.message ?: last}", last)
        }

        /** Charge le modèle et lui fait dire « OK » : renvoie un compte rendu lisible (durées, ou l'erreur). */
        suspend fun selfTest(context: Context, file: File, vision: Boolean): String = withContext(Dispatchers.Default) {
            val t0 = System.currentTimeMillis()
            try {
                val e = engine(context, file, vision)
                val t1 = System.currentTimeMillis()
                val conv = e.createConversation(ConversationConfig(systemInstruction = Contents.of("Tu réponds en un mot.")))
                val reply = try { conv.sendMessage(Contents.of("Réponds juste : OK")) } finally { runCatching { conv.close() } }
                val text = reply.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }.trim()
                val t2 = System.currentTimeMillis()
                "✓ Modèle chargé en %.1f s (%s), réponse « %s » en %.1f s.".format(
                    (t1 - t0) / 1000.0, backendName ?: "?", text.take(40), (t2 - t1) / 1000.0)
            } catch (t: Throwable) {
                Log.e(TAG, "test de l'IA locale", t)
                "✗ " + (t.message ?: t.toString())
            }
        }

        @Volatile var backendName: String? = null
            private set

        fun release() {
            runCatching { engine?.close() }
            engine = null; enginePath = null; engineHasVision = false
        }
    }
}
