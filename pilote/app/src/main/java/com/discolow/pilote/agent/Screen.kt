package com.discolow.pilote.agent

/** Un élément visible de l'écran (bouton, champ, texte…), numéroté pour que l'IA puisse le désigner. */
data class UiElement(
    val id: Int,
    val label: String,
    val kind: Kind,
    val left: Int, val top: Int, val right: Int, val bottom: Int,
    val clickable: Boolean = false,
    val editable: Boolean = false,
    val scrollable: Boolean = false,
    val checked: Boolean? = null,
    val selected: Boolean = false,
    val focused: Boolean = false,
    val enabled: Boolean = true,
    val hint: String? = null,
) {
    enum class Kind(val fr: String) {
        BUTTON("bouton"), FIELD("champ"), TEXT("texte"), IMAGE("image"), SWITCH("interrupteur"),
        CHECKBOX("case"), LIST("liste"), TAB("onglet"), LINK("lien"), OTHER("élément")
    }

    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2

    /** Une ligne pour l'IA : `[12] bouton « Envoyer » (980,2210)`. */
    fun line(): String = buildString {
        append('[').append(id).append("] ").append(kind.fr)
        if (label.isNotBlank()) append(" « ").append(label.replace('\n', ' ').take(MAX_LABEL)).append(" »")
        else if (!hint.isNullOrBlank()) append(" (vide, indication « ").append(hint.take(MAX_LABEL)).append(" »)")
        if (editable && label.isNotBlank() && !hint.isNullOrBlank() && hint != label) append(" (indication « ").append(hint.take(40)).append(" »)")
        when (checked) { true -> append(" ✓coché"); false -> append(" ☐non coché"); null -> {} }
        if (selected) append(" (sélectionné)")
        if (focused && editable) append(" (curseur ici)")
        if (!enabled) append(" (désactivé)")
        if (scrollable) append(" (défilable)")
        append(" (").append(centerX).append(',').append(centerY).append(')')
    }

    companion object { const val MAX_LABEL = 80 }
}

/** Ce que l'IA voit de l'écran à un instant donné. */
data class ScreenState(
    val app: String,
    val packageName: String,
    val width: Int,
    val height: Int,
    val elements: List<UiElement>,
    val keyboardOpen: Boolean = false,
    val truncated: Boolean = false,
) {
    fun element(id: Int): UiElement? = elements.firstOrNull { it.id == id }

    fun describe(): String = buildString {
        append("Appli au premier plan : ").append(app.ifBlank { packageName })
        append(" — écran ").append(width).append('×').append(height).append(" px")
        if (keyboardOpen) append(" — clavier ouvert")
        append('\n')
        if (elements.isEmpty()) append("(aucun élément lisible : écran vide, jeu, vidéo ou appli protégée)\n")
        for (e in elements) append(e.line()).append('\n')
        if (truncated) append("(… liste coupée : faire défiler pour voir la suite)\n")
    }

    /** Empreinte de l'écran, pour savoir si une action a changé quelque chose. */
    fun signature(): String = packageName + "|" + elements.joinToString("|") { it.kind.name + it.label.take(30) + it.top / 40 }
}
