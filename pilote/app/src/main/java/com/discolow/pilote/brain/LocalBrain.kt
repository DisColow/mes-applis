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
