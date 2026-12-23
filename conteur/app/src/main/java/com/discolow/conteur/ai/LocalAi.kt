package com.discolow.conteur.ai

import android.content.Context
import android.util.Log
import com.discolow.conteur.ocr.Pictures
import com.discolow.conteur.text.Ask
import com.discolow.conteur.text.Look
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

    /** Le modèle chargé sait regarder des images. */
    @Volatile var sees = false
        private set

    /** Montre une image au modèle. */
    val look = Look { image, prompt, max -> val jpg = Pictures.jpeg(image, 92); ask(null, listOf(Content.ImageBytes(jpg), Content.Text(prompt)), max) }

    /** Charge le modèle (quelques secondes). [eyes] : avec de quoi regarder des images. Lève une exception si le téléphone n'y arrive pas. */
    suspend fun open(context: Context, file: File, eyes: Boolean = false): Ask = withContext(Dispatchers.Default) {
        lock.withLock {
            if (engine != null && eyes && !sees) release()
            if (engine == null) {
                var last: Throwable? = null
                // Les images peuvent être refusées par la puce graphique alors que le texte y passe.
                val gpu = "puce graphique"; val cpu = "processeur"
                val ways = (if (eyes) listOf(Triple(Backend.GPU(), Backend.GPU(), gpu), Triple(Backend.GPU(), Backend.CPU(), gpu), Triple(Backend.CPU(), Backend.CPU(), cpu)) else emptyList()) +
                    listOf(Triple(Backend.GPU(), null, gpu), Triple(Backend.CPU(), null, cpu))
                for ((b, eye, label) in ways) {
                    try {
                        val e = Engine(EngineConfig(modelPath = file.absolutePath, backend = b, visionBackend = eye, maxNumTokens = 4096, maxNumImages = if (eye != null) 1 else null, cacheDir = context.cacheDir.absolutePath))
                        try { e.initialize() } catch (t: Throwable) { runCatching { e.close() }; throw t }
                        engine = e; sees = eye != null
                        backend = label
                        break
                    } catch (t: Throwable) { Log.w(TAG, "échec sur $label", t); last = t }
                }
                if (engine == null) throw IllegalStateException(last?.message ?: "chargement impossible", last)
            }
        }
        Ask { system, prompt, max -> ask(system, listOf(Content.Text(prompt)), max) }
    }

    private suspend fun ask(system: String?, message: List<Content>, max: Int): String? = lock.withLock {
        val e = engine ?: return@withLock null
        val c = e.createConversation(ConversationConfig(systemInstruction = system?.let { Contents.of(it) },
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1), maxOutputToken = max))
        try {
            // Un petit modèle peut se perdre en route : la réponse est bornée en longueur et en temps.
            val reply = withTimeoutOrNull(240_000) { runInterruptible(Dispatchers.Default) { c.sendMessage(Contents.of(message)) } }
            if (reply == null) runCatching { c.cancelProcess() }
            reply?.contents?.contents?.filterIsInstance<Content.Text>()?.joinToString("") { it.text }
        } catch (x: kotlinx.coroutines.CancellationException) { runCatching { c.cancelProcess() }; throw x
        } catch (x: Exception) { Log.w(TAG, "réponse impossible", x); null
        } finally { runCatching { c.close() } }
    }

    /** Libère les 2 à 4 Go de mémoire du modèle. */
    fun release() {
        val e = engine; engine = null; sees = false
        runCatching { e?.close() }
    }
}
