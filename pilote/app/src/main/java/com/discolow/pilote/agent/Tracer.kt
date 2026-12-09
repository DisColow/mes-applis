package com.discolow.pilote.agent

import com.discolow.pilote.brain.Usage

/** Reçoit tout ce que pense et fait Pilote : le mode debug l'écrit dans un journal, le compteur additionne les tokens. */
interface Tracer {
    /** Un évènement lisible ; [detail] : texte long facultatif (écran lu, consignes…). */
    fun event(title: String, detail: String = "") {}

    /** Un appel à une IA : ce qui lui a été envoyé, ce qu'elle a répondu, combien de temps et de tokens. */
    fun call(call: ModelCall) {}

    object NONE : Tracer
}

class ModelCall(
    val brain: String,
    /** « plan », « étape », « essai 2 »… */
    val purpose: String,
    val prompt: String,
    val withImage: Boolean,
    val response: String,
    val millis: Long,
    val usage: Usage,
    val error: String? = null,
)
