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
    const val SITUATIONS = "situations"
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
                "Commence petit, avec une ou deux impulsions à surveiller, pas plus.",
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
                "arrêter va avec ce que tu fais à la place (« je fais rire les gens sans me moquer de personne »). " +
                "C'est la croix au stylo sur la main, mais avec le mode d'emploi.",
            why = "Quand l'envie arrive, le cerveau n'a pas le temps de réfléchir. S'il a seulement « ne fais pas ça », " +
                "il n'a rien d'autre à faire… et l'envie gagne. S'il a déjà une autre action toute prête, il peut la faire " +
                "à la place. Les psychologues appellent ça un plan « si… alors… » (si j'ai envie de me moquer, alors je " +
                "pose une question). C'est une des méthodes les plus efficaces pour changer une habitude.",
            steps = listOf(
                "Va dans l'onglet « Impulsions », en bas de l'écran.",
                "Touche une impulsion pour la modifier, ou « + Nouvelle impulsion » pour en créer une.",
                "Écris l'impulsion à arrêter, avec tes mots.",
                "Écris ce que tu feras à la place. Choisis quelque chose de court et de concret, que tu peux faire en trois secondes : te taire et sourire, poser une question, proposer d'en reparler plus tard.",
                "Garde deux ou trois impulsions actives, pas plus : avec trop de règles à la fois, on n'en retient aucune. L'interrupteur à droite met une impulsion de côté sans l'effacer.",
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
                "Tu n'as rien à faire pour les recevoir : ils arrivent tout seuls entre l'heure de début et l'heure de fin, que tu choisis dans les réglages, rubrique « Quand ? ».",
                "Quand un rappel s'affiche, lis-le et respire une fois, lentement, pendant le décompte. Il n'y a pas de bouton pendant ce temps : il n'y a rien d'autre à faire que lire.",
                "Si ton téléphone est en veille, le rappel allume l'écran en grand. Si tu ne le touches pas, il s'efface au bout de 12 secondes, comme une notification de message, et le téléphone se remet en veille. Une notification reste alors dans le volet pour répondre plus tard.",
                "Ensuite, garde le doigt appuyé une seconde sur « J'ai tenu bon » si tu as réussi à te retenir récemment, ou sur « J'ai dérapé » si ça vient d'arriver : le bouton se remplit, puis vibre pour confirmer. Pour simplement fermer le rappel sans répondre, maintiens le bouton « Maintiens pour fermer » (le rond avec le symbole pause) jusqu'à ce que l'anneau vert ait fait le tour.",
                "Si tu trouves les rappels trop nombreux, réduis-les dans les réglages, rubrique « Combien ? ». S'ils sont trop envahissants, choisis « Un sur deux » dans la rubrique « Comment ? ».",
                "Pendant un appel, en mode « Ne pas déranger » ou en silencieux, les rappels se font discrets tout seuls.",
            ),
            tip = "Pour que le plein écran marche aussi quand tu es en train d'utiliser ton téléphone, il faut une autorisation : voir « Les autorisations ».",
            related = listOf(AUTORISATIONS, BRACELET, SITUATIONS),
        ),
        Topic(
            PAUSE, "La Pause",
            "C'est l'écran à ouvrir quand tu sens l'envie monter.",
            what = "C'est un écran à ouvrir au moment où tu sens que tu vas dire quelque chose que tu pourrais regretter. " +
                "Il te propose deux respirations guidées, puis quatre questions : est-ce que c'est vrai ? gentil ? utile ? " +
                "Est-ce que ça peut attendre ?",
            why = "Une impulsion, c'est comme une vague : elle monte très vite, puis redescend toute seule en quelques " +
                "secondes, à condition de ne pas agir pendant qu'elle est en haut. La Pause sert juste à t'occuper " +
                "pendant ces secondes. Après, tu décides la tête froide.",
            steps = listOf(
                "Pour l'ouvrir, touche le bouton bleu « L'envie monte ? Pause » sur l'accueil. La tuile et le widget permettent de l'ouvrir encore plus vite (voir leurs guides).",
                "Suis la respiration : inspire quand la vague monte, souffle lentement quand elle redescend.",
                "Lis les quatre questions. Si tu réponds « non » à une seule d'entre elles, ce que tu voulais dire peut attendre.",
                "Enfin, indique ce qui s'est passé en touchant « J'ai tenu bon » ou « Je l'ai dit quand même ».",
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
            why = "C'est le chemin le plus rapide vers la Pause : il suffit de faire glisser le doigt et de toucher la tuile, " +
                "même quand le téléphone est verrouillé, sans avoir à chercher l'appli.",
            steps = listOf(
                "Le plus simple : touche « Ajouter la tuile pour moi » ci-dessus, puis « Ajouter » dans la fenêtre qui s'ouvre.",
                "Si ce bouton n'apparaît pas (c'est le cas sur certains téléphones plus anciens), fais glisser ton doigt deux fois du haut de l'écran vers le bas pour voir tous les boutons.",
                "Touche le crayon ✎ (ou « Modifier »).",
                "Cherche la tuile « Pause », marquée de la silhouette du logo d'Impulsions. Elle se trouve souvent tout en bas.",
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
                "Sinon, garde le doigt appuyé sur un espace vide de l'écran d'accueil.",
                "Touche « Widgets ».",
                "Cherche « Impulsions » dans la liste.",
                "Garde le doigt sur « Impulsion du jour » et pose-le où tu veux.",
            ),
            tip = "Toucher le logo ou « Pause » sur le widget ouvre directement la Pause.",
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
                "À chaque rappel, touche-le pendant que tu lis le message.",
                "Pour fermer un rappel plein écran sans répondre, tu maintiens le bouton pause : c'est voulu, fais le même geste qu'avec ton bracelet.",
                "Quand tu sens l'envie monter, touche ton bracelet : c'est ton bouton pause.",
            ),
            related = listOf(RAPPELS, PAUSE),
        ),
        Topic(
            CARNET, "Le carnet",
            "Voir tes progrès, et comprendre quand et pourquoi ça dérape.",
            what = "C'est la liste des moments que tu as notés : les fois où tu as tenu bon (en vert), celles où tu as dérapé " +
                "(en orange) et celles où tu as réparé (en violet). Des graphiques simples les résument.",
            why = "Noter les fois où tu as tenu bon montre que tu progresses, et ça motive. Noter les dérapages, sans " +
                "te juger, montre quand et pourquoi ils arrivent : le soir ? avec la fatigue ? en groupe ? Une fois que tu le " +
                "sais, tu peux t'y préparer.",
            steps = listOf(
                "Pour noter un moment, touche « J'ai tenu bon » ou « J'ai dérapé ». Ces boutons se trouvent sur l'accueil, dans les rappels et à la fin de la Pause.",
                "Une fois par semaine, regarde l'onglet « Carnet ».",
                "La rubrique « Les heures où ça dérape » montre à quelle heure tu dérapes. Si une heure revient souvent, un bouton te propose d'en faire une situation.",
                "La rubrique « Ce qui fait déraper » montre ce qui te fait déraper le plus souvent : la fatigue, le groupe, l'alcool…",
                "Personne n'est parfait : si tu oublies de noter, ce n'est pas grave.",
            ),
            tip = "Il n'y a volontairement pas de « série de jours sans dérapage » : un seul faux pas la remettrait à zéro, et le découragement fait déraper davantage.",
            related = listOf(SITUATIONS, REPARER),
        ),
        Topic(
            REPARER, "Réparer après un dérapage",
            "S'excuser vite et bien, avec un message tout prêt.",
            what = "C'est un écran qui t'aide à t'excuser après un dérapage. Il te donne quelques conseils et un message " +
                "d'excuse tout prêt, que tu modifies avec tes mots.",
            why = "Tout le monde dérape parfois. Ce qui reste dans la tête des gens, c'est souvent moins la phrase " +
                "de travers que ce qui se passe après. S'excuser vite et sincèrement répare la relation, et soulage la " +
                "honte (qui, elle, fait plutôt déraper davantage).",
            steps = listOf(
                "Touche « J'ai dérapé », sur l'accueil, dans un rappel ou dans la Pause.",
                "En dix secondes, indique de quelle impulsion il s'agit et ce qui a joué : la fatigue, le groupe…",
                "Écris le prénom de la personne et ce que tu as dit : Impulsions prépare un message d'excuse.",
                "Modifie-le avec tes mots, puis envoie-le, ou sers-t'en d'antisèche pour le dire en face (c'est encore mieux).",
                "Si ce n'est pas le bon moment, choisis quand Impulsions doit te le rappeler.",
                "Une fois fait, touche « C'est réparé ».",
            ),
            tip = "Une bonne excuse est courte, sans « mais », et parle de ce que l'autre a ressenti. Le TDAH peut expliquer ton comportement, mais il ne s'excuse pas à ta place. Tu pourras en parler plus tard si c'est utile.",
            related = listOf(CARNET),
        ),
        Topic(
            SITUATIONS, "Les situations",
            "Cibler les bonnes impulsions au bon moment : soirée, réunion, repas de famille…",
            what = "Tes impulsions dépendent souvent du contexte : te moquer en soirée entre amis, couper la parole en réunion, " +
                "être cassant à la maison quand tu es fatigué. Une situation regroupe les impulsions qui reviennent dans un contexte précis. " +
                "Pendant une situation, la plupart des rappels portent sur ses impulsions, et ils sont plus nombreux.",
            why = "Un rappel qui tombe juste aide plus que dix rappels généraux : ce que tu feras à la place est tout frais dans ta tête " +
                "au moment où tu en as besoin. Les rappels restent imprévisibles, même pendant une situation, sinon le cerveau s'y habituerait. " +
                "Et tes autres impulsions gardent une petite place (deux rappels sur dix), parce qu'elles ne respectent pas ton agenda.",
            steps = listOf(
                "Dans l'onglet « Impulsions », rubrique « Mes situations », touche « + Nouvelle situation » ou une des idées proposées.",
                "Donne-lui un nom, puis coche les impulsions qui reviennent dans cette situation. Une impulsion désactivée peut quand même être cochée : elle sera rappelée seulement pendant cette situation.",
                "Choisis le rythme : « Renforcé » (deux fois plus de rappels) ou « Intensif » (deux à trois rappels par heure, même en dehors de ta plage horaire).",
                "Si elle revient à heures fixes (le midi au travail, le vendredi soir…), ajoute une plage horaire. Au début de la plage, une notification te demande si tu veux l'activer : « Activer » ou « Pas cette fois ». Sans réponse, elle s'active toute seule au bout de 10 minutes (délai réglable dans l'onglet « Réglages », rubrique « Situations »).",
                "Sinon, active-la à la main depuis l'accueil, au moment où tu entres dans la situation, pour 1, 2 ou 4 heures, ou jusqu'à ce que tu l'arrêtes.",
                "Une seule situation est active à la fois : celle lancée à la main passe avant celle qui est programmée.",
                "Le carnet retient la situation en cours quand tu notes un moment, et la rubrique « Selon la situation » montre où tu tiens bon et où ça dérape.",
            ),
            tip = "Commence par une ou deux situations, pas plus. Pour un moment difficile imprévu qui concerne toutes tes impulsions, le bouton « Mode intensif » de l'accueil suffit.",
            related = listOf(RAPPELS, CARNET),
        ),
        Topic(
            AUTORISATIONS, "Les autorisations",
            "Ce qu'Impulsions demande à Android, pourquoi, et comment l'accorder.",
            what = "Android protège ton téléphone : une appli doit te demander la permission pour certaines choses, " +
                "comme afficher des notifications. Impulsions en a besoin de quelques-unes. Tu les trouveras ci-dessous, chacune avec " +
                "son état (✓ veut dire « accordée ») et un bouton pour l'accorder.",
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
