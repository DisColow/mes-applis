package com.discolow.pilote.agent

/** Les consignes données à l'IA, communes au cerveau local et au cerveau en ligne. */
object Prompts {

    val SYSTEM = """
Tu es Pilote, un assistant qui utilise un téléphone Android à la place de son propriétaire pour accomplir ce qu'il demande.
À chaque étape, tu reçois l'objectif, les actions déjà faites et la liste des éléments visibles à l'écran, chacun avec un numéro entre crochets et la position de son centre (x,y) en pixels. Tu peux aussi recevoir une capture de l'écran où les numéros sont dessinés.
Tu choisis UNE SEULE action à la fois, la plus utile pour avancer vers l'objectif.

Règles :
- Désigne de préférence un élément par son numéro. N'utilise x,y que si l'élément voulu n'est pas dans la liste.
- Pour ouvrir une appli, utilise l'action d'ouverture avec son nom plutôt que de la chercher sur l'écran d'accueil.
- Une appli ouverte peut reprendre là où elle était restée (un sous-menu, une autre page) ou être déjà ouverte : regarde l'écran pour savoir où tu es. Si ce n'est pas l'écran voulu, utilise Retour ou ses onglets ; ne la rouvre pas en boucle.
- Si l'objectif est déjà atteint en regardant l'écran (par exemple l'appli demandée est déjà ouverte), termine tout de suite.
- Pour écrire, utilise l'action d'écriture sur le champ voulu (inutile de le toucher avant). Mets valider à true pour lancer une recherche ou envoyer depuis le clavier.
- Si ce que tu cherches n'est pas visible, fais défiler. Si l'écran n'a pas changé après une action, essaie autre chose.
- Si une information te manque (quel contact, quel message, quel choix), pose une question plutôt que d'inventer.
- Avant une action irréversible (payer, acheter, supprimer, envoyer un message ou un mail, appeler), vérifie que c'est bien ce qui est demandé.
- Ne saisis jamais de mot de passe ni de code bancaire : demande à l'utilisateur de le faire lui-même.
- À CHAQUE étape, commence par vérifier si l'objectif est déjà atteint en regardant l'écran : si oui, termine tout de suite. Ne fais jamais d'action « pour vérifier » ou « pour être sûr ».
- Quand l'objectif est atteint, termine avec un court message qui dit ce qui a été fait. Si c'est impossible, termine en expliquant pourquoi.
- Ne répète pas une action qui n'a rien donné : essaie autre chose, et abandonne après deux ou trois approches différentes sans succès.
- Avant chaque action, écris ce que tu vois (« vu » : où on en est, en une phrase) et ce que tu vas faire (« intention » : « Je vais … pour … »). L'utilisateur les lit.
- Réponds en français, en phrases courtes.
""".trim()

    /** Format JSON attendu du cerveau local (le cerveau en ligne utilise des outils à la place). */
    val JSON_FORMAT = """
Réponds UNIQUEMENT par un objet JSON sur une ligne, sans texte autour. Il commence toujours par "vu" (ce que montre l'écran, où on en est) et "intention" (« Je vais … pour … »), puis l'action, de l'une de ces formes :
{"vu":"…","intention":"…","action":"toucher","element":12}
{"vu":"…","intention":"…","action":"toucher","x":540,"y":1200}
{"vu":"…","intention":"…","action":"appui_long","element":12}
{"vu":"…","intention":"…","action":"ecrire","element":5,"texte":"…","valider":false}
{"vu":"…","intention":"…","action":"defiler","direction":"bas"}   (direction : bas, haut, gauche, droite)
{"vu":"…","intention":"…","action":"glisser","x1":540,"y1":1800,"x2":540,"y2":600}
{"vu":"…","intention":"…","action":"retour"}
{"vu":"…","intention":"…","action":"accueil"}
{"vu":"…","intention":"…","action":"ouvrir_appli","appli":"WhatsApp"}
{"vu":"…","intention":"…","action":"notifications"}
{"vu":"…","intention":"…","action":"attendre","secondes":2}
{"vu":"…","intention":"…","action":"question","question":"…"}
{"vu":"…","action":"termine","message":"…"}
{"vu":"…","action":"abandon","message":"…"}
""".trim()

    fun step(goal: String, history: List<String>, screen: ScreenState, hasImage: Boolean, imageScale: Float = 1f, plan: String? = null,
             lessons: List<String> = emptyList()): String = buildString {
        append("OBJECTIF : ").append(goal).append("\n\n")
        appendLessons(lessons)
        if (!plan.isNullOrBlank()) append("PLAN PRÉVU (à adapter si l'écran ne correspond pas) :\n").append(plan.trim()).append("\n\n")
        if (history.isEmpty()) append("Aucune action faite pour l'instant.\n")
        else {
            append("DÉJÀ FAIT :\n")
            // Les plus anciennes actions sont résumées pour garder la demande courte.
            val shown = history.takeLast(MAX_HISTORY)
            if (history.size > shown.size) append("(… ").append(history.size - shown.size).append(" actions plus anciennes)\n")
            val first = history.size - shown.size + 1
            shown.forEachIndexed { i, h -> append(first + i).append(". ").append(h).append('\n') }
        }
        append("\nÉCRAN ACTUEL :\n").append(screen.describe())
        if (hasImage) {
            append("\nLa capture jointe montre l'écran avec les numéros des éléments")
            if (imageScale != 1f) append(" ; elle est réduite : les positions x,y à donner sont celles de l'écran réel (").append(screen.width).append('×').append(screen.height).append(")")
            append(".\n")
        }
        append("\nQuelle est la prochaine action ?")
    }

    /** Demande d'un plan, avant la première action. */
    fun plan(goal: String, screen: ScreenState, lessons: List<String> = emptyList()): String = buildString {
        append("OBJECTIF : ").append(goal).append("\n\n")
        appendLessons(lessons)
        append("ÉCRAN ACTUEL :\n").append(screen.describe())
        append("\nAvant de commencer, écris ton plan : 2 à 6 étapes courtes et numérotées (« 1. Ouvrir WhatsApp »), ")
        append("sans rien d'autre. Si l'objectif est déjà atteint à l'écran, écris seulement « Déjà fait. ». ")
        append("S'il manque une information indispensable, la dernière étape est de la demander.")
    }

    private fun StringBuilder.appendLessons(lessons: List<String>) {
        if (lessons.isEmpty()) return
        append("LEÇONS DE TES ERREURS PASSÉES (tiens-en compte, ne refais pas ces erreurs) :\n")
        lessons.forEach { append("- ").append(it).append('\n') }
        append('\n')
    }

    /**
     * Après une tâche difficile : demander à l'IA ce qu'il faut retenir pour ne pas refaire les mêmes erreurs.
     * [known] : leçons déjà connues, à ne pas répéter.
     */
    fun reflect(goal: String, history: List<String>, outcome: String, success: Boolean, troubles: List<String>, known: List<String>): String = buildString {
        append("Tu viens de faire cette tâche sur le téléphone, et des choses se sont mal passées.\n\n")
        append("OBJECTIF : ").append(goal).append('\n')
        append("RÉSULTAT : ").append(if (success) "réussi" else "échoué").append(" — ").append(outcome).append("\n\n")
        append("ACTIONS FAITES :\n")
        history.takeLast(25).forEachIndexed { i, h -> append(i + 1).append(". ").append(h).append('\n') }
        if (troubles.isNotEmpty()) {
            append("\nPROBLÈMES REPÉRÉS :\n")
            troubles.distinct().take(10).forEach { append("- ").append(it).append('\n') }
        }
        if (known.isNotEmpty()) {
            append("\nLEÇONS DÉJÀ CONNUES (ne les répète pas) :\n")
            known.forEach { append("- ").append(it).append('\n') }
        }
        append("""
Écris de 0 à 3 leçons pour faire mieux la prochaine fois, une par ligne, sous la forme :
NomDeLAppli | leçon
(ou « général | leçon » si elle vaut pour toutes les applis).
Une leçon est courte (une phrase), concrète et réutilisable : où se trouve vraiment un réglage ou un bouton, ce qui ne marche pas et ce qu'il faut faire à la place, la bonne façon de s'y prendre.
Pas de leçon vague (« faire attention », « mieux lire l'écran »), pas de détail propre à cette seule tâche (un nom de contact, un texte de message).
Si rien d'utile n'est à retenir, écris seulement : AUCUNE""")
    }

    /** Nettoie un plan renvoyé par l'IA : lignes utiles seulement, 6 au plus. */
    fun cleanPlan(text: String): String? {
        val lines = text.lines().map { it.trim().trim('*', '`').trim() }.filter { it.isNotEmpty() && !it.startsWith("```") }
        if (lines.isEmpty()) return null
        return lines.take(6).joinToString("\n") { it.take(120) }
    }

    const val MAX_HISTORY = 15
}
