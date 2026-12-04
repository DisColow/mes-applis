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
)

class Decision(val action: Action, val note: String = "", val brain: String = "")

/** Une IA qui choisit l'action suivante. */
interface Brain {
    val name: String
    /** Vrai si ce cerveau sait regarder une capture d'écran. */
    val wantsImage: Boolean
    suspend fun decide(input: StepInput): Decision
    fun cancel() {}
    fun close() {}
}

class BrainException(message: String, cause: Throwable? = null) : Exception(message, cause)
