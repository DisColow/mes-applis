package fr.mesapplis.croix

/**
 * Le guide intégré : chaque outil d'Impulsions expliqué simplement, sans jargon.
 * Trois questions à chaque fois : c'est quoi ? pourquoi ça aide ? comment faire ?
 */
data class Topic(
    val id: String,
    val title: String,
    val summary: String,
    val what: String,
    val why: String,
    val steps: List<String>,
    val tip: String? = null,
    val related: List<String> = emptyList(),
)

object Guide {
    const val TDAH = "tdah"
    const val CROIX = "croix"
    const val RAPPELS = "rappels"
    const val PAUSE = "pause"
    const val TUILE = "tuile"
    const val WIDGET = "widget"
    const val BRACELET = "bracelet"
    const val CARNET = "carnet"
    const val REPARER = "reparer"
    const val RISQUE = "risque"
    const val AUTORISATIONS = "autorisations"

    val TOPICS: List<Topic> = listOf(
        Topic(
            TDAH, "Pourquoi c'est si dur de se retenir ?",
            "L'impulsivité expliquée simplement, et ce qui aide vraiment.",
            what = "Avec un TDAH, le « frein » entre l'envie et l'action est plus faible : l'idée arrive, et la phrase " +
                "est déjà sortie. Ce n'est ni un manque de gentillesse, ni un manque de volonté. C'est la façon dont " +
                "le cerveau gère l'attention et les impulsions.",
            why = "Vouloir très fort ne suffit pas à renforcer ce frein. Par contre, on peut l'aider : en préparant " +
                "à l'avance quoi faire à la place (les impulsions), en se rappelant souvent la règle (les rappels), en " +
                "ralentissant au bon moment (la Pause, le bracelet), en repérant les situations à risque (le carnet), " +
                "et en réparant quand ça rate. C'est exactement ce que fait Impulsions.",
            steps = listOf(
                "Commence petit : une ou deux impulsions à surveiller, pas plus.",
                "Laisse les rappels faire leur travail pendant deux ou trois semaines : un réflexe se construit en le répétant.",
                "Note surtout les fois où tu as tenu bon : c'est ce qui montre (et entretient) le progrès.",
                "Les jours de fatigue, de faim ou d'alcool, le frein est encore plus faible : ces jours-là, augmente les rappels.",
            ),
            tip = "Impulsions est un outil, pas un soin. Pour aller plus loin, un médecin peut parler de traitement, et un " +
                "psychologue formé aux TCC (thérapies comportementales et cognitives) pour le TDAH aide à travailler " +
                "exactement ce genre de réflexes.",
            related = listOf(CROIX, RAPPELS, PAUSE),
        ),
        Topic(
            CROIX, "Mes impulsions, c'est quoi ?",
            "Ce que tu veux arrêter, et surtout ce que tu fais à la place.",
            what = "Une impulsion, c'est une envie soudaine qui te pousse à faire ou dire quelque chose sans réfléchir : " +
                "« me moquer de quelqu'un », « répondre sèchement »… Dans l'appli, chaque impulsion que tu veux " +
                "arrêter va avec ce que tu fais à la place (« je fais rire avec les gens, pas contre eux »). " +
                "C'est la croix au stylo sur la main, mais avec le mode d'emploi.",
            why = "Quand l'envie arrive, le cerveau n'a pas le temps de réfléchir. S'il a seulement « ne fais pas ça », " +
                "il n'a rien d'autre à faire… et l'envie gagne. S'il a déjà une autre action toute prête, il peut la faire " +
                "à la place. Les psychologues appellent ça un plan « si… alors… » (si j'ai envie de me moquer, alors je " +
                "pose une question). C'est une des méthodes les plus efficaces pour changer une habitude.",
            steps = listOf(
                "Va dans l'onglet « Mes impulsions ».",
                "Touche une impulsion pour la modifier, ou « + Nouvelle impulsion » pour en créer une.",
                "Écris l'impulsion à arrêter, avec tes mots.",
                "Écris ce que tu fais à la place : court, concret, faisable en trois secondes (te taire et sourire, poser une question, dire « on en reparle »).",
                "Garde deux ou trois impulsions actives, pas plus : trop de règles à la fois, c'est n'en retenir aucune. L'interrupteur à droite met une impulsion de côté sans l'effacer.",
            ),
            tip = "Chaque jour, une de tes impulsions devient « l'impulsion du jour » : c'est elle qui s'affiche sur l'accueil, le widget et la Pause.",
            related = listOf(RAPPELS, PAUSE),
        ),
        Topic(
            RAPPELS, "Les rappels surprises en plein écran",
            "Pourquoi ils arrivent n'importe quand, et pourquoi on ne peut pas les fermer tout de suite.",
            what = "Plusieurs fois par jour, à des moments que tu ne peux pas deviner, Impulsions te rappelle une de tes impulsions, " +
                "ou te lance un petit défi. Par défaut, le rappel prend tout l'écran avec un petit carillon, et reste " +
                "affiché quelques secondes avant de pouvoir être fermé.",
            why = "Une alarme qui sonne toujours à la même heure, on finit par ne plus la voir : le cerveau s'habitue " +
                "à tout ce qui est prévisible, encore plus avec un TDAH. Un rappel surprise, lui, reste remarqué. Les " +
                "secondes bloquées t'obligent à vraiment le lire au lieu de le chasser d'un geste. Chaque rappel lu est " +
                "un petit entraînement : le « à la place » devient un réflexe, qui reviendra tout seul le jour où l'envie arrivera.",
            steps = listOf(
                "Rien à faire pour les recevoir : ils arrivent tout seuls entre l'heure de début et l'heure de fin (Réglages → « Quand ? »).",
                "Quand un rappel s'affiche : lis-le, et respire une fois, lentement, pendant le décompte.",
                "Puis réponds : « J'ai tenu bon » si tu as réussi à te retenir récemment, « J'ai dérapé » si ça vient d'arriver, ou garde le doigt sur la croix pour simplement fermer.",
                "Trop de rappels ? Réglages → « Combien ? ». Trop envahissant ? Réglages → « Comment ? » → « Un sur deux ».",
                "Pendant un appel, en mode « Ne pas déranger » ou en silencieux, les rappels se font discrets tout seuls.",
            ),
            tip = "Pour que le plein écran marche aussi quand tu es en train d'utiliser ton téléphone, il faut une autorisation : voir « Les autorisations ».",
            related = listOf(AUTORISATIONS, BRACELET, RISQUE),
        ),
        Topic(
            PAUSE, "La Pause",
            "L'écran à ouvrir quand tu sens l'envie monter.",
            what = "Un écran à ouvrir au moment où tu sens que tu vas dire quelque chose que tu pourrais regretter : " +
                "deux respirations guidées, puis quatre questions (est-ce vrai ? gentil ? utile ? est-ce que ça peut attendre ?).",
            why = "Une impulsion, c'est comme une vague : elle monte très vite, puis redescend toute seule en quelques " +
                "secondes, à condition de ne pas agir pendant qu'elle est en haut. La Pause sert juste à t'occuper " +
                "pendant ces secondes. Après, tu décides la tête froide.",
            steps = listOf(
                "Ouvre-la : bouton bleu « L'envie monte ? Pause » sur l'accueil, ou plus vite avec la tuile ou le widget (voir ces guides).",
                "Suis la respiration : inspire quand la croix grandit, souffle lentement quand elle rapetisse.",
                "Lis les quatre questions. Un seul « non », et ça peut attendre.",
                "Dis à Impulsions ce qui s'est passé : « J'ai tenu bon » ou « Je l'ai dit quand même ».",
            ),
            tip = "En pleine conversation, on ne peut pas toujours sortir son téléphone. C'est pour ça que les rappels " +
                "entraînent le réflexe à l'avance, et que le bracelet existe.",
            related = listOf(TUILE, WIDGET, BRACELET),
        ),
        Topic(
            TUILE, "La tuile « Pause »",
            "Un bouton Pause dans le menu du haut de l'écran.",
            what = "Quand tu fais glisser ton doigt du haut de l'écran vers le bas, des boutons apparaissent : Wi-Fi, " +
                "Bluetooth, lampe torche… C'est le menu des « réglages rapides », et chacun de ces boutons s'appelle " +
                "une « tuile ». Impulsions peut en ajouter une : « Pause ».",
            why = "C'est le chemin le plus rapide vers la Pause : un glissement du doigt et un appui, même téléphone " +
                "verrouillé, sans chercher l'appli.",
            steps = listOf(
                "Le plus simple : touche « Ajouter la tuile pour moi » ci-dessus, puis « Ajouter » dans la fenêtre qui s'ouvre.",
                "Si le bouton n'est pas là (téléphones plus anciens) : fais glisser ton doigt du haut de l'écran vers le bas, deux fois, pour voir tous les boutons.",
                "Touche le crayon ✎ (ou « Modifier »).",
                "Cherche la tuile « Pause » avec une impulsion, souvent tout en bas.",
                "Garde le doigt dessus et fais-la glisser parmi les premiers boutons, puis touche « Terminé » ou la flèche retour.",
            ),
            related = listOf(PAUSE, WIDGET),
        ),
        Topic(
            WIDGET, "Le widget « Impulsion du jour »",
            "L'impulsion du jour sur l'écran d'accueil : la vraie croix sur la main.",
            what = "Un widget, c'est une petite fenêtre d'une appli posée directement sur l'écran d'accueil, là où sont " +
                "tes icônes (comme la météo ou l'horloge). Celui d'Impulsions montre l'impulsion à surveiller aujourd'hui, et un bouton Pause.",
            why = "Tu la vois chaque fois que tu déverrouilles ton téléphone, sans rien faire, des dizaines de fois " +
                "par jour. C'est exactement le rôle de la croix au stylo sur la main.",
            steps = listOf(
                "Le plus simple : touche « Poser le widget pour moi » ci-dessus, puis « Ajouter » dans la fenêtre qui s'ouvre.",
                "Sinon : sur l'écran d'accueil, garde le doigt appuyé sur un espace vide.",
                "Touche « Widgets ».",
                "Cherche « Impulsions » dans la liste.",
                "Garde le doigt sur « Impulsion du jour » et pose-le où tu veux.",
            ),
            tip = "Toucher la croix ou « Pause » sur le widget ouvre directement la Pause.",
            related = listOf(TUILE, PAUSE),
        ),
        Topic(
            BRACELET, "Le bracelet",
            "Un objet au poignet qui devient ton bouton pause, même sans téléphone.",
            what = "N'importe quel objet que tu portes au poignet et que tu peux toucher discrètement : un bracelet, " +
                "un élastique à cheveux, une montre…",
            why = "À chaque rappel d'Impulsions, tu touches ton bracelet en lisant ce que tu fais à la place. Ton cerveau associe peu à peu " +
                "les deux. Au bout de quelques semaines, toucher le bracelet suffit à te rappeler quoi faire, en pleine " +
                "conversation, sans sortir le téléphone. C'est la croix au stylo, mais qui ne s'efface pas.",
            steps = listOf(
                "Choisis un objet que tu portes tous les jours, toujours au même poignet.",
                "À chaque rappel, touche-le pendant que tu lis le rappel.",
                "Pour fermer un rappel plein écran, tu gardes le doigt sur la croix : c'est voulu, fais le même geste qu'avec ton bracelet.",
                "Quand tu sens l'envie monter, touche ton bracelet : c'est ton bouton pause.",
            ),
            related = listOf(RAPPELS, PAUSE),
        ),
        Topic(
            CARNET, "Le carnet",
            "Voir tes progrès, et comprendre quand et pourquoi ça dérape.",
            what = "La liste des moments que tu as notés : les fois où tu as tenu bon (en vert), où tu as dérapé " +
                "(en orange), et où tu as réparé (en violet). Avec des graphiques simples.",
            why = "Noter les fois où tu as tenu bon montre que tu progresses, et ça motive. Noter les dérapages, sans " +
                "te juger, montre quand et pourquoi ils arrivent : le soir ? avec la fatigue ? en groupe ? Une fois que tu le " +
                "sais, tu peux t'y préparer.",
            steps = listOf(
                "Pour noter : « J'ai tenu bon » ou « J'ai dérapé », sur l'accueil, dans un rappel ou à la fin d'une Pause.",
                "Une fois par semaine, regarde l'onglet « Carnet ».",
                "« Les heures où ça dérape » : si une heure revient souvent, un bouton propose d'en faire un moment à risque.",
                "« Ce qui fait déraper » : tes déclencheurs les plus fréquents (fatigue, groupe, alcool…).",
                "Pas besoin d'être parfait : oublier de noter, ce n'est pas grave.",
            ),
            tip = "Il n'y a volontairement pas de « série de jours sans dérapage » : un seul faux pas la remettrait à zéro, et le découragement fait déraper davantage.",
            related = listOf(RISQUE, REPARER),
        ),
        Topic(
            REPARER, "Réparer après un dérapage",
            "S'excuser vite et bien, avec un message tout prêt.",
            what = "Un écran pour t'aider à t'excuser après un dérapage : quelques conseils, et un message d'excuse " +
                "préparé, à modifier avec tes mots.",
            why = "Tout le monde dérape parfois. Ce qui reste dans la tête des gens, c'est souvent moins la phrase " +
                "de travers que ce qui se passe après. S'excuser vite et sincèrement répare la relation, et soulage la " +
                "honte (qui, elle, fait plutôt déraper davantage).",
            steps = listOf(
                "Touche « J'ai dérapé » (accueil, rappel ou Pause).",
                "En dix secondes : quelle impulsion, et ce qui a joué (fatigue, groupe…).",
                "Écris le prénom de la personne et ce que tu as dit : Impulsions prépare un message d'excuse.",
                "Modifie-le avec tes mots, puis envoie-le, ou sers-t'en d'antisèche pour le dire en face (c'est encore mieux).",
                "Pas le moment ? Choisis quand Impulsions doit te le rappeler.",
                "Une fois fait, touche « C'est réparé ».",
            ),
            tip = "Une bonne excuse est courte, sans « mais », et parle de ce que l'autre a ressenti. Le TDAH peut expliquer, mais pas excuser à ta place : tu pourras en parler plus tard si c'est utile.",
            related = listOf(CARNET),
        ),
        Topic(
            RISQUE, "Les moments à risque",
            "Plus de rappels quand tu en as le plus besoin.",
            what = "Les moments de la semaine où tu sais que tu dérapes plus souvent : le repas avec les collègues, " +
                "les soirées entre amis, la fin de journée quand la fatigue est là…",
            why = "Pendant ces moments, Impulsions envoie deux fois plus de rappels : ce que tu dois faire à la place est tout frais dans ta tête au moment " +
                "où tu en as le plus besoin. Tu peux aussi choisir que seuls ces rappels-là prennent tout l'écran.",
            steps = listOf(
                "Va dans Réglages → « Moments à risque » → « + Ajouter un moment ».",
                "Choisis les jours (tous les jours, en semaine ou le week-end).",
                "Choisis l'heure de début, puis l'heure de fin.",
                "Pas d'idée ? Après une ou deux semaines, le Carnet montre les heures où tu dérapes le plus et propose de les ajouter.",
            ),
            related = listOf(RAPPELS, CARNET),
        ),
        Topic(
            AUTORISATIONS, "Les autorisations",
            "Ce qu'Impulsions demande à Android, pourquoi, et comment l'accorder.",
            what = "Android protège ton téléphone : une appli doit te demander la permission pour certaines choses, " +
                "comme afficher des notifications. Impulsions en a besoin de quelques-unes. Ci-dessous, chacune avec son " +
                "état (✓ accordée) et un bouton pour l'accorder.",
            why = "Sans elles, les rappels n'arrivent pas, arrivent en retard, ou ne prennent pas tout l'écran. " +
                "Impulsions n'a pas accès à Internet : rien de ce que tu écris ne sort de ton téléphone.",
            steps = listOf(
                "Touche le bouton de l'autorisation qui n'a pas de ✓.",
                "Android ouvre une page de réglages. Si tu vois une liste d'applis, cherche « Impulsions » (parfois il faut d'abord toucher « Applis installées »).",
                "Active l'interrupteur (il devient coloré).",
                "Reviens dans Impulsions avec la flèche ou le geste « retour » : le ✓ apparaît.",
            ),
            related = listOf(RAPPELS),
        ),
    )

    fun topic(id: String?) = TOPICS.firstOrNull { it.id == id }
}
