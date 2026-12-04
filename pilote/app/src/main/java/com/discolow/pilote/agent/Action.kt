package com.discolow.pilote.agent

/** Une action que l'IA demande de faire sur le téléphone. [why] : sa raison, montrée à l'utilisateur. */
sealed class Action {
    abstract val why: String

    /** Toucher l'élément numéro [target] de l'écran, ou le point ([x], [y]) en pixels de l'écran. */
    data class Tap(val target: Int?, val x: Int?, val y: Int?, override val why: String = "") : Action()
    data class LongPress(val target: Int?, val x: Int?, val y: Int?, override val why: String = "") : Action()

    /** Écrire [text] dans le champ [target] (ou le champ actif), puis valider (touche Entrée) si [enter]. */
    data class Type(val target: Int?, val text: String, val enter: Boolean, override val why: String = "") : Action()

    /** Faire défiler l'écran (ou l'élément [target]) pour voir ce qu'il y a plus bas / plus haut / à droite / à gauche. */
    data class Scroll(val direction: Direction, val target: Int?, override val why: String = "") : Action()
    data class Swipe(val x1: Int, val y1: Int, val x2: Int, val y2: Int, override val why: String = "") : Action()

    data class Back(override val why: String = "") : Action()
    data class Home(override val why: String = "") : Action()
    data class Recents(override val why: String = "") : Action()
    data class Notifications(override val why: String = "") : Action()

    /** Ouvrir une appli par son nom (« WhatsApp », « Paramètres »…). */
    data class OpenApp(val name: String, override val why: String = "") : Action()
    data class Wait(val seconds: Int, override val why: String = "") : Action()

    /** Poser une question à l'utilisateur (information manquante, choix à faire). */
    data class Ask(val question: String, override val why: String = "") : Action()

    /** Fin de la tâche : [message] résume ce qui a été fait (ou pourquoi c'est impossible). */
    data class Done(val message: String, val success: Boolean, override val why: String = "") : Action()

    enum class Direction { UP, DOWN, LEFT, RIGHT }

    /** Phrase courte pour l'utilisateur : « Toucher « Envoyer » ». [label] : nom de l'élément visé. */
    fun describe(label: (Int) -> String? = { null }): String {
        fun target(id: Int?, x: Int?, y: Int?) = when {
            id != null -> label(id)?.let { "« ${it.take(40)} »" } ?: "l'élément $id"
            x != null && y != null -> "le point ($x, $y)"
            else -> "l'écran"
        }
        return when (this) {
            is Tap -> "Toucher ${target(target, x, y)}"
            is LongPress -> "Appui long sur ${target(target, x, y)}"
            is Type -> "Écrire « ${text.take(60)} »" + (if (target != null) " dans ${target(target, null, null)}" else "") + (if (enter) " et valider" else "")
            is Scroll -> "Faire défiler " + when (direction) {
                Direction.DOWN -> "vers le bas"; Direction.UP -> "vers le haut"
                Direction.LEFT -> "vers la gauche"; Direction.RIGHT -> "vers la droite"
            }
            is Swipe -> "Glisser de ($x1, $y1) à ($x2, $y2)"
            is Back -> "Revenir en arrière"
            is Home -> "Aller à l'écran d'accueil"
            is Recents -> "Afficher les applis récentes"
            is Notifications -> "Ouvrir les notifications"
            is OpenApp -> "Ouvrir l'appli $name"
            is Wait -> "Attendre $seconds s"
            is Ask -> "Question : $question"
            is Done -> if (success) "Terminé : $message" else "Abandon : $message"
        }
    }

    /** L'élément de l'écran visé, s'il y en a un. */
    val targetId: Int?
        get() = when (this) {
            is Tap -> target; is LongPress -> target; is Type -> target; is Scroll -> target
            else -> null
        }
}
