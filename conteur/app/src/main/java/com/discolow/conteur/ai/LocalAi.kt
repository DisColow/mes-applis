package com.discolow.conteur.ai

import android.content.Context
import android.util.Log
import com.discolow.conteur.text.Ask
import com.google.ai.edge.litertlm.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/** L'IA locale : un modèle Gemma 4 exécuté sur le téléphone, sur la puce graphique si possible. Aucun texte ne sort du téléphone. */
object LocalAi {
    private const val TAG = "ConteurIA"
    private val lock = Mutex()
    @Volatile private var engine: Engine? = null
    @Volatile var backend: String? = null
        private set

    /** Charge le modèle (quelques secondes). Lève une exception si le téléphone n'y arrive pas. */
    suspend fun open(context: Context, file: File): Ask = withContext(Dispatchers.Default) {
        lock.withLock {
            if (engine == null) {
                var last: Throwable? = null
                for ((b, label) in listOf(Backend.GPU() to "puce graphique", Backend.CPU() to "processeur")) {
                    try {
                        engine = Engine(EngineConfig(modelPath = file.absolutePath, backend = b, maxNumTokens = 4096, cacheDir = context.cacheDir.absolutePath)).also { it.initialize() }
                        backend = label
                        break
                    } catch (t: Throwable) { Log.w(TAG, "échec sur $label", t); last = t }
                }
                if (engine == null) throw IllegalStateException(last?.message ?: "chargement impossible", last)
            }
        }
        Ask { system, prompt, max -> ask(system, prompt, max) }
    }

    private suspend fun ask(system: String, prompt: String, max: Int): String? = lock.withLock {
        val e = engine ?: return@withLock null
        val c = e.createConversation(ConversationConfig(systemInstruction = Contents.of(system),
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1), maxOutputToken = max))
        try {
            // Un petit modèle peut se perdre en route : la réponse est bornée en longueur et en temps.
            val reply = withTimeoutOrNull(240_000) { runInterruptible(Dispatchers.Default) { c.sendMessage(Contents.of(prompt)) } }
            if (reply == null) runCatching { c.cancelProcess() }
            reply?.contents?.contents?.filterIsInstance<Content.Text>()?.joinToString("") { it.text }
        } catch (x: kotlinx.coroutines.CancellationException) { runCatching { c.cancelProcess() }; throw x
        } catch (x: Exception) { Log.w(TAG, "réponse impossible", x); null
        } finally { runCatching { c.close() } }
    }

    /** Libère les 2 à 4 Go de mémoire du modèle. */
    fun release() {
        val e = engine; engine = null
        runCatching { e?.close() }
    }
}
