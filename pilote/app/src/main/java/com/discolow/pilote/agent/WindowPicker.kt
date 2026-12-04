package com.discolow.pilote.agent

/**
 * Choisit les fenêtres à montrer à l'IA, sans jamais celles de Pilote (panneau, bulle, liseré) ni le clavier.
 * Indépendant d'Android pour être testé : [Win] résume une AccessibilityWindowInfo.
 */
object WindowPicker {

    enum class Type { APP, SYSTEM, OVERLAY, KEYBOARD, OTHER }

    /** [pkg] : appli propriétaire de la fenêtre. La liste reçue va de la fenêtre du dessus à celle du dessous. */
    data class Win(val type: Type, val pkg: String, val active: Boolean = false, val focused: Boolean = false)

    class Choice(val indices: List<Int>, val keyboardOpen: Boolean)

    fun pick(windows: List<Win>, own: String): Choice {
        fun mine(w: Win) = w.pkg == own || w.type == Type.OVERLAY
        val apps = windows.withIndex().filter { it.value.type == Type.APP && !mine(it.value) }
        // L'appli au premier plan : celle qui est active… sauf si c'est Pilote qui l'est (après une saisie dans
        // le panneau) : on prend alors la fenêtre d'appli la plus haute, celle qui est juste sous le panneau.
        val main = apps.firstOrNull { it.value.active || it.value.focused } ?: apps.firstOrNull()
        val system = windows.withIndex().filter { it.value.type == Type.SYSTEM && !mine(it.value) }
        val indices = listOfNotNull(main?.index) + system.map { it.index }
        // Le clavier ouvert pour le champ de saisie de Pilote ne concerne pas l'appli.
        val ownFocused = windows.any { mine(it) && (it.focused || it.active) }
        val keyboard = windows.any { it.type == Type.KEYBOARD } && !ownFocused
        return Choice(indices, keyboard)
    }
}
