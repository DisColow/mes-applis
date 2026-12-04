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
import java.io.File

/**
 * Cerveau sur le téléphone : un modèle Gemma 4 (.litertlm) exécuté par LiteRT-LM, sur le GPU
 * (ou le processeur si le GPU refuse). Le modèle reste chargé entre deux tâches.
 */
class LocalBrain(private val context: Context, private val modelFile: File, private val vision: Boolean) : Brain {

    override val name = "IA locale (${modelFile.nameWithoutExtension})"
    override val wantsImage get() = vision && visionReady

    @Volatile private var currentConversation: com.google.ai.edge.litertlm.Conversation? = null
    private var visionReady = false

    override suspend fun decide(input: StepInput): Decision = withContext(Dispatchers.Default) {
        val engine = engine(context, modelFile, vision).also { visionReady = vision && engineHasVision }
        val prompt = Prompts.step(input.goal, input.history, input.screen, input.image != null && visionReady,
            if (input.imageWidth > 0) input.imageWidth.toFloat() / input.screen.width else 1f) + "\n\n" + Prompts.JSON_FORMAT
        val parts = buildList {
            if (input.image != null && visionReady) add(Content.ImageBytes(input.image))
            add(Content.Text(prompt))
        }
        var lastError: Exception? = null
        // Deux essais : un petit modèle rend parfois un JSON incomplet.
        repeat(2) { attempt ->
            val conversation = engine.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(Prompts.SYSTEM),
                    samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = if (attempt == 0) 0.2 else 0.6),
                )
            )
            currentConversation = conversation
            try {
                val reply = conversation.sendMessage(Contents.of(parts))
                val text = reply.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
                Log.d(TAG, "réponse : $text")
                return@withContext Decision(ActionParser.parse(text), brain = name)
            } catch (e: ActionParser.ParseError) {
                lastError = e
            } finally {
                currentConversation = null
                runCatching { conversation.close() }
            }
        }
        throw BrainException("l'IA locale a donné une réponse illisible (${lastError?.message})", lastError)
    }

    override fun cancel() { runCatching { currentConversation?.cancelProcess() } }

    companion object {
        private const val TAG = "PiloteLocal"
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
                    engine = e; enginePath = key; engineHasVision = visionBackend != null
                    return e
                } catch (t: Throwable) {
                    Log.w(TAG, "échec du chargement ($label)", t)
                    last = t
                }
            }
            throw BrainException("impossible de charger le modèle local : ${last?.message}", last)
        }

        fun release() {
            runCatching { engine?.close() }
            engine = null; enginePath = null; engineHasVision = false
        }
    }
}
