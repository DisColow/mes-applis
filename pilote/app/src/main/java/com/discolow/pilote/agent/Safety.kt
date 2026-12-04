package com.discolow.pilote.agent

import java.text.Normalizer

/** Repère les actions qui méritent une confirmation, même en mode autonome. */
object Safety {

    private val WORDS = listOf(
        "payer", "paiement", "acheter", "achat", "commander", "valider la commande", "confirmer la commande", "passer commande",
        "regler", "virement", "transferer", "envoyer de l'argent", "souscrire", "s'abonner", "abonnement",
        "supprimer", "effacer", "vider la corbeille", "desinstaller", "reinitialiser", "formater",
        "envoyer", "publier", "partager", "poster", "appeler",
        "pay", "buy", "purchase", "order", "checkout", "delete", "remove", "uninstall", "send", "post", "publish", "call", "subscribe",
    )

    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('’', '\'')

    /** Raison de demander confirmation, ou null si l'action est anodine. */
    fun reason(action: Action, screen: ScreenState): String? {
        val label = action.targetId?.let { screen.element(it)?.label } ?: ""
        val text = when (action) {
            is Action.Tap, is Action.LongPress -> label
            is Action.Type -> if (action.enter) label + " " + action.text else ""
            else -> ""
        }
        if (text.isBlank()) return null
        val n = normalize(text)
        val hit = WORDS.firstOrNull { w -> Regex("(^|[^a-z])" + Regex.escape(w) + "($|[^a-z])").containsMatchIn(n) } ?: return null
        return "action sensible (« $hit »)"
    }
}
