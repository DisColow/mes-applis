package com.discolow.pilote

import android.content.Context
import android.content.SharedPreferences

/** Réglages de Pilote, enregistrés sur le téléphone. */
class Settings(context: Context) {
    private val p: SharedPreferences = context.applicationContext.getSharedPreferences("pilote", Context.MODE_PRIVATE)

    enum class BrainMode(val fr: String) { LOCAL("Sur le téléphone"), CLOUD("En ligne (Claude)"), HYBRID("Hybride") }

    var brainMode: BrainMode
        get() = runCatching { BrainMode.valueOf(p.getString("brain", BrainMode.HYBRID.name)!!) }.getOrDefault(BrainMode.HYBRID)
        set(v) = p.edit().putString("brain", v.name).apply()

    /** true : l'appli attend un « OK » avant chaque action. false : elle enchaîne seule. */
    var stepByStep: Boolean
        get() = p.getBoolean("stepByStep", true)
        set(v) = p.edit().putBoolean("stepByStep", v).apply()

    var maxSteps: Int
        get() = p.getInt("maxSteps", 20)
        set(v) = p.edit().putInt("maxSteps", v).apply()

    var confirmSensitive: Boolean
        get() = p.getBoolean("confirmSensitive", true)
        set(v) = p.edit().putBoolean("confirmSensitive", v).apply()

    /** Faire un plan (dit et écrit) avant de commencer. */
    var makePlan: Boolean
        get() = p.getBoolean("makePlan", true)
        set(v) = p.edit().putBoolean("makePlan", v).apply()

    /** En autonome : annoncer chaque action ce temps-là avant de la faire (0 = pas d'attente). */
    var announceMs: Long
        get() = p.getLong("announceMs", 2000)
        set(v) = p.edit().putLong("announceMs", v).apply()

    /** Dire à voix haute ce que l'IA va faire, à chaque action. */
    var speakActions: Boolean
        get() = p.getBoolean("speakActions", false)
        set(v) = p.edit().putBoolean("speakActions", v).apply()

    var speak: Boolean
        get() = p.getBoolean("speak", true)
        set(v) = p.edit().putBoolean("speak", v).apply()

    var bubble: Boolean
        get() = p.getBoolean("bubble", true)
        set(v) = p.edit().putBoolean("bubble", v).apply()

    var autoSendVoice: Boolean
        get() = p.getBoolean("autoSendVoice", true)
        set(v) = p.edit().putBoolean("autoSendVoice", v).apply()

    /** Envoyer aussi une capture d'écran à l'IA locale (plus lent, parfois plus juste). */
    var localVision: Boolean
        get() = p.getBoolean("localVision", false)
        set(v) = p.edit().putBoolean("localVision", v).apply()

    var cloudVision: Boolean
        get() = p.getBoolean("cloudVision", true)
        set(v) = p.edit().putBoolean("cloudVision", v).apply()

    var apiKey: String
        get() = p.getString("apiKey", "") ?: ""
        set(v) = p.edit().putString("apiKey", v.trim()).apply()

    var cloudModel: String
        get() = p.getString("cloudModel", CLOUD_MODELS[0].id) ?: CLOUD_MODELS[0].id
        set(v) = p.edit().putString("cloudModel", v).apply()

    var localModel: String
        get() = p.getString("localModel", LOCAL_MODELS[0].id) ?: LOCAL_MODELS[0].id
        set(v) = p.edit().putString("localModel", v).apply()

    /** Chemin d'un modèle importé à la main (fichier .litertlm), prioritaire s'il existe. */
    var importedModelPath: String
        get() = p.getString("importedModel", "") ?: ""
        set(v) = p.edit().putString("importedModel", v).apply()

    var bubbleX: Int
        get() = p.getInt("bubbleX", -1)
        set(v) = p.edit().putInt("bubbleX", v).apply()
    var bubbleY: Int
        get() = p.getInt("bubbleY", -1)
        set(v) = p.edit().putInt("bubbleY", v).apply()

    var lastTasks: List<String>
        get() = (p.getString("lastTasks", "") ?: "").split('\u0001').filter { it.isNotBlank() }
        set(v) = p.edit().putString("lastTasks", v.take(8).joinToString("\u0001")).apply()

    fun rememberTask(goal: String) { lastTasks = listOf(goal) + lastTasks.filter { it != goal } }

    val hasApiKey get() = apiKey.isNotBlank()

    data class CloudModel(val id: String, val name: String, val note: String)
    data class LocalModel(val id: String, val name: String, val note: String, val url: String, val file: String, val sizeBytes: Long)

    companion object {
        val CLOUD_MODELS = listOf(
            CloudModel("claude-opus-5-5", "Claude Opus 5.5", "le plus fiable"),
            CloudModel("claude-sonnet-5-5", "Claude Sonnet 5.5", "rapide, deux fois moins cher"),
            CloudModel("claude-haiku-5-5", "Claude Haiku 5.5", "très rapide, très peu cher"),
        )
        val LOCAL_MODELS = listOf(
            LocalModel("gemma-4-e2b", "Gemma 4 E2B", "2,6 Go — rapide",
                "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
                "gemma-4-E2B-it.litertlm", 2_590_000_000L),
            LocalModel("gemma-4-e4b", "Gemma 4 E4B", "3,7 Go — recommandé : plus fiable, un peu plus lent",
                "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
                "gemma-4-E4B-it.litertlm", 3_660_000_000L),
        )
    }
}
