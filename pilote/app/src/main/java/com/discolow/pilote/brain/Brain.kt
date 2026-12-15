package com.discolow.pilote.brain

import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.ScreenState

/** Ce que le cerveau reçoit à chaque étape. [image] : capture JPEG annotée, ou null. */
class StepInput(
    val goal: String,
    val history: List<String>,
    val screen: ScreenState,
    val image: ByteArray?,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val plan: String? = null,
    /** Leçons tirées des erreurs passées, rappelées à l'IA. */
    val lessons: List<String> = emptyList(),
)

/** [seen] : ce que l'IA dit voir à l'écran ; l'intention est dans [Action.why]. */
class Decision(val action: Action, val note: String = "", val brain: String = "", val seen: String = "")

/** Une IA qui choisit l'action suivante. */
interface Brain {
    val name: String
    /** Vrai si ce cerveau sait regarder une capture d'écran. */
    val wantsImage: Boolean
    suspend fun decide(input: StepInput): Decision

    /** Plan court (quelques étapes numérotées) avant de commencer, ou null si ce cerveau n'en fait pas. */
    suspend fun plan(goal: String, screen: ScreenState, lessons: List<String> = emptyList()): String? = null

    /** Une demande libre (texte en entrée, texte en sortie), ou null si ce cerveau ne sait pas faire. */
    suspend fun complete(purpose: String, prompt: String, maxTokens: Int = 400): String? = null
    fun cancel() {}
    fun close() {}
}

class BrainException(message: String, cause: Throwable? = null) : Exception(message, cause)
