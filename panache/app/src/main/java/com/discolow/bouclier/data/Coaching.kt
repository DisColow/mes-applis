package com.discolow.bouclier.data

/** Une étape d'une leçon de coaching guidé. */
sealed class Step {
    /** Explication. */
    class Explain(val title: String, val text: String, val points: List<String> = emptyList()) : Step()
    /** Exemple de dialogue (lignes commençant par « — » : l'autre personne). */
    class Example(val title: String, val lines: List<String>, val comment: String) : Step()
    /** Question à choix, avec la bonne réponse et l'explication. */
    class Quiz(val question: String, val options: List<String>, val correct: Int, val explanation: String) : Step()
    /** Choisir ou écrire sa propre phrase (gardée pour la répétition). */
    class Prepare(val prompt: String, val suggestions: List<String>) : Step()
    /** Dire sa phrase à voix haute, s'enregistrer, se réécouter, vérifier les points. */
    class Rehearse(val situation: String, val checks: List<String>) : Step()
    /** Défi à faire dans la vraie vie. */
    class Challenge(val text: String, val tip: String) : Step()
}

class Lesson(val id: String, val title: String, val goal: String, val steps: List<Step>)

/** Points de voix vérifiés à chaque répétition. */
private val VOICE = listOf(
    "J'ai parlé lentement.",
    "Ma voix descend à la fin (ce n'est pas une question).",
    "Je n'ai pas ri ni souri.",
    "Je me suis arrêté{e} après la phrase, sans rien ajouter.",
)

/** Le parcours de coaching guidé, à suivre dans l'ordre. */
object Coaching {
    val all = listOf(
        Lesson("non", "Dire non", "Refuser sans te justifier, et tenir ta réponse quand on insiste.", listOf(
            Step.Explain("Pourquoi c'est difficile", "Dire non fait peur : peur de décevoir, de paraître méchant{e}, de créer un conflit. Alors on explique, on se justifie… et l'autre trouve une faille dans chaque raison.", listOf(
                "« Non » est une phrase complète.",
                "Chaque justification est une porte que l'autre va essayer d'ouvrir.",
                "Si on insiste, on répète la même phrase : c'est le « disque rayé ».",
            )),
            Step.Example("Exemple", listOf("— Tu peux finir mon dossier ? Tu es tellement rapide !", "Non, je ne peux pas.", "— Allez, ça te prend dix minutes !", "Je comprends. Je ne peux pas.", "— Bon… tant pis."), "Aucune raison donnée, la même phrase répétée, le ton reste calme. L'autre n'a rien à quoi s'accrocher."),
            Step.Quiz("Ta voisine te demande pour la quatrième fois de garder son chien ce week-end. Tu n'en as pas envie. Que dis-tu ?", listOf(
                "« Euh… je crois que je vais peut-être être occupé{e}… »",
                "« Non, ce week-end je ne peux pas. »",
                "« Tu abuses, trouve quelqu'un d'autre ! »",
            ), 1, "La réponse 1 sonne comme un oui à convaincre. La réponse 3 est blessante. La réponse 2 est claire et polie : c'est un vrai non."),
            Step.Prepare("Choisis ta phrase pour dire non (ou écris la tienne) :", listOf("Non, je ne peux pas.", "Non merci.", "Ça ne va pas être possible.", "Je comprends. Ma réponse reste non.")),
            Step.Rehearse("Quelqu'un insiste pour que tu lui rendes un service.", VOICE),
            Step.Challenge("Cette semaine, dis « non » une fois à une petite demande (un service, une sortie, un supplément), sans donner de raison.", "Commence par quelque chose de petit et sans enjeu : le but est d'habituer ta voix et ton corps à dire non."),
        )),

        Lesson("neutre", "Ne pas rire", "Garder un visage neutre quand une blague te vise.", listOf(
            Step.Explain("Le piège du sourire", "Quand on est mal à l'aise, on sourit ou on rit souvent sans le vouloir. Mais l'autre comprend « ça lui plaît », et la moquerie continue.", listOf(
                "Ferme doucement la bouche et pose ta langue contre le palais.",
                "Regarde la personne entre les sourcils, deux secondes.",
                "Dis une phrase courte, puis détourne le regard calmement.",
            )),
            Step.Example("Exemple", listOf("— Ha ha, t'as vu comment il parle, on dirait un robot !", "Je ne trouve pas ça drôle.", "— Oh ça va, c'est pour rire…", "Pour moi, non."), "Pas de sourire, pas de colère. Le « jeu » s'arrête parce que tu ne joues pas."),
            Step.Quiz("On imite ta façon de marcher devant un groupe. Tout le monde rit. Que fais-tu ?", listOf(
                "Tu ris aussi, pour montrer que tu as de l'humour.",
                "Tu gardes un visage neutre et tu dis : « Je ne trouve pas ça drôle. »",
                "Tu fixes la personne en silence pendant une minute.",
            ), 1, "Rire valide la moquerie. Fixer longtemps peut paraître menaçant ou étrange. Visage neutre plus phrase courte : la limite est claire."),
            Step.Prepare("Ta phrase quand on se moque de toi :", listOf("Je ne trouve pas ça drôle.", "Pour moi, non. Arrête.", "Explique-moi ce qui est drôle.")),
            Step.Rehearse("Quelqu'un fait une blague sur toi devant d'autres.", listOf(
                "Mon visage est resté neutre, sans sourire.",
                "J'ai regardé « la personne » (le miroir, ou un point à hauteur des yeux).",
                "Ma voix était calme, pas tremblante.",
                "Je me suis arrêté{e} après la phrase.",
            )),
            Step.Challenge("Entraîne-toi devant un miroir : dis ta phrase trois fois avec un visage neutre. Puis, la prochaine fois qu'une blague te gêne, ne ris pas.", "Tu peux te filmer avec ton téléphone pour vérifier que tu ne souris pas."),
        )),

        Lesson("nommer", "Nommer les faits", "Dire tout haut ce que l'autre fait, sans l'attaquer.", listOf(
            Step.Explain("Le pouvoir du constat", "Les attaques comptent souvent sur le flou : « c'était pour rire », « j'ai rien dit ». En décrivant les faits à voix haute, tu enlèves ce flou, devant témoins.", listOf(
                "Commence par « Tu viens de… » ou « Tu as dit… ».",
                "Décris, ne juge pas : pas de « t'es méchant », juste ce qui s'est passé.",
                "Ajoute éventuellement : « Je ne l'accepte pas. »",
            )),
            Step.Example("Exemple", listOf("— Bon, on va laisser parler ceux qui comprennent quelque chose…", "Tu viens de dire que je ne comprends rien, devant tout le monde. Je ne l'accepte pas.", "— Euh… c'était pas pour toi."), "Tu t'en tiens aux faits, calmement. C'est lui qui doit se justifier, plus toi."),
            Step.Quiz("Laquelle de ces phrases nomme les faits sans attaquer ?", listOf(
                "« Tu es vraiment quelqu'un d'horrible. »",
                "« Tu m'as coupé la parole trois fois depuis le début de la réunion. »",
                "« Pourquoi tout le monde est contre moi ? »",
            ), 1, "La 1 juge la personne, la 3 parle de toi et de tout le monde. La 2 décrit précisément ce qui s'est passé : personne ne peut la contester."),
            Step.Prepare("Écris une phrase qui décrit une situation que tu as vécue (« Tu as dit… », « Tu viens de… ») :", listOf("Tu viens de m'insulter. Je ne l'accepte pas.", "Tu m'as coupé la parole. Je n'ai pas fini.", "Tu te moques de moi devant tout le monde.")),
            Step.Rehearse("Quelqu'un vient de te rabaisser devant d'autres personnes.", VOICE),
            Step.Challenge("Cette semaine, quand quelqu'un te coupe la parole, dis simplement : « Je n'ai pas fini. »", "C'est le constat le plus simple et le mieux accepté : bon pour commencer."),
        )),

        Lesson("brouillard", "Le brouillard", "Ne rien donner à quoi s'accrocher face aux critiques et moqueries.", listOf(
            Step.Explain("Ni d'accord, ni vexé{e}", "Quand on te dit « t'es bizarre », on attend que tu te défendes ou que tu sois blessé{e}. Le brouillard, c'est répondre « peut-être » avec un ton détaché : il n'y a plus rien à exploiter.", listOf(
                "« C'est possible. »",
                "« Peut-être. Et alors ? »",
                "« Ça me va très bien comme ça. »",
            )),
            Step.Example("Exemple", listOf("— T'es toujours tout seul, c'est triste.", "Souvent, oui. Ça me convient.", "— Mais t'as pas d'amis ?", "Peut-être. Et alors ?", "— … Bon."), "Ton léger, aucune justification. La moquerie tombe à plat."),
            Step.Quiz("Quel ton faut-il pour le brouillard ?", listOf(
                "Triste, les yeux baissés.",
                "Léger, détaché, presque amusé.",
                "Énervé, pour montrer que ça suffit.",
            ), 1, "Dit tristement, « peut-être » sonne comme une défaite. Dit légèrement, il montre que la remarque ne t'atteint pas."),
            Step.Prepare("Ta réponse « brouillard » préférée :", listOf("C'est possible.", "Peut-être. Et alors ?", "Oui, je fonctionne comme ça. Ça ne me pose aucun problème.")),
            Step.Rehearse("On te dit que tu es bizarre, que tu t'habilles mal, ou que tu parles bizarrement.", listOf(
                "Mon ton était léger, détaché.",
                "Je n'ai pas cherché à me justifier.",
                "Ma voix ne montait pas à la fin.",
                "J'ai eu l'air tranquille (épaules relâchées).",
            )),
            Step.Challenge("La prochaine fois qu'on fait une remarque sur une de tes particularités, réponds avec ta phrase « brouillard ».", "Si personne ne t'en fait cette semaine, entraîne-toi avec une personne de confiance qui joue le rôle."),
        )),

        Lesson("repartie", "La repartie", "Renvoyer la balle avec une réplique vive, sans méchanceté.", listOf(
            Step.Explain("Gagner l'échange", "Entre égaux (collègues, amis, camarades), une pique appelle souvent une réplique. Une bonne réplique vise la remarque, pas la personne, et fait sourire les témoins… à ton avantage.", listOf(
                "Une seule réplique, puis tu passes à autre chose.",
                "Pas de physique, pas de famille, pas de handicap.",
                "Avec un chef ou un client, préfère une réponse sérieuse.",
            )),
            Step.Example("Exemple", listOf("— Ah, voilà l'intello qui débarque !", "Je vois que je t'occupe beaucoup l'esprit.", "(Les autres rient — avec toi, cette fois.)"), "La réplique est légère et retourne l'attention sur celui qui a attaqué."),
            Step.Quiz("Un collègue te lance : « T'as encore mis ton pull de grand-père ? ». Quelle réplique est la plus acceptée ?", listOf(
                "« Et toi, t'as vu ta tête ? »",
                "« Tu as l'air de beaucoup t'intéresser à mes pulls. »",
                "« Ta mère s'habille encore plus mal. »",
            ), 1, "La 1 vise son physique et la 3 sa famille : tu passerais pour celui qui va trop loin. La 2 vise sa remarque, avec humour."),
            Step.Prepare("Choisis deux ou trois répliques à avoir toujours sous la main :", listOf("C'est tout ce que tu as trouvé ?", "Tu as répété devant le miroir ?", "Je vois que je t'occupe beaucoup l'esprit.", "Tu te sens mieux, là ?")),
            Step.Rehearse("Quelqu'un de ton âge te lance une pique devant d'autres.", listOf(
                "Mon ton était léger, presque amusé (un petit sourire est permis ici).",
                "J'ai répondu tout de suite, sans chercher mes mots.",
                "J'ai dit une seule réplique.",
                "Je suis passé{e} à autre chose juste après.",
            )),
            Step.Challenge("Apprends par cœur deux répliques et répète-les à voix haute chaque jour cette semaine.", "La repartie qui semble spontanée est presque toujours préparée. Plus tu répètes, plus elle sortira naturellement."),
        )),

        Lesson("public", "Devant les autres", "Garder ta place quand on t'humilie en groupe.", listOf(
            Step.Explain("Le public regarde ton calme", "En groupe, les témoins ne jugent pas qui a raison : ils regardent qui garde son calme. Une réponse courte et posée, puis tu reprends le cours normal.", listOf(
                "Réponds là où l'attaque a eu lieu, avec la même taille.",
                "Une phrase, pas un débat.",
                "Si tu ne trouves rien : « On en parle après. » et tu le fais vraiment.",
            )),
            Step.Example("Exemple", listOf("— (En réunion) De toute façon, ses tableaux, personne ne les comprend.", "Si tu as une question précise sur mon tableau, pose-la. Sinon, je continue.", "(Tu continues ta présentation.)"), "Tu ne te laisses pas faire, et tu ramènes le groupe au sujet : tu gardes la main."),
            Step.Quiz("Pendant un repas de famille, ton oncle se moque de ton travail devant tout le monde. Quelle est la meilleure réaction ?", listOf(
                "Te lever en criant et quitter la table.",
                "« Je ne trouve pas ça drôle. On peut parler d'autre chose ? »",
                "Ne rien dire et ruminer toute la soirée.",
            ), 1, "Crier crée une « scène » dont on se souviendra. Se taire installe un précédent. La 2 pose la limite et change de sujet."),
            Step.Prepare("Ta phrase pour une attaque devant les autres :", listOf("Ce n'est pas le sujet. On parlait de…", "Je ne vais pas répondre ici. On en parle après.", "Tu es en train de me rabaisser devant tout le monde. Je ne l'accepte pas.")),
            Step.Rehearse("On se moque de toi en réunion, en classe ou à un repas.", VOICE),
            Step.Challenge("Repère une situation de groupe où on te coupe ou te rabaisse, et utilise ta phrase une fois. Note-le dans le carnet.", "Ce n'est pas grave si tu n'y arrives pas du premier coup : tu peux toujours revenir dessus après (leçon suivante)."),
        )),

        Lesson("apres", "Revenir après coup", "Répondre le lendemain quand tu t'es figé{e} sur le moment.", listOf(
            Step.Explain("Il n'est pas trop tard", "Beaucoup de personnes autistes comprennent une attaque seulement après, ou se figent. Revenir dessus plus tard est très efficace : tu es calme, préparé{e}, et l'autre voit que tu n'oublies pas.", listOf(
                "En privé, sans public.",
                "Cite les faits et la date.",
                "Dis que tu ne l'acceptes pas, demande que ça ne recommence pas.",
            )),
            Step.Example("Exemple", listOf("Hier, à la pause, tu m'as traité{e} de « bizarre » devant Julie. Sur le moment je n'ai rien dit, mais je ne l'accepte pas. Je te demande de ne pas recommencer.", "— Ah… je ne pensais pas que ça te vexerait.", "D'accord. Maintenant tu le sais."), "Calme, précis, court. La conversation est finie en trente secondes, et la règle est posée."),
            Step.Quiz("Quand vaut-il mieux revenir sur une remarque ?", listOf(
                "Jamais : si tu n'as pas réagi tout de suite, c'est fichu.",
                "En privé, dans les jours qui suivent, une fois que tu as préparé ta phrase.",
                "Dans un message au groupe entier pour que tout le monde sache.",
            ), 1, "Ce n'est jamais fichu. Mais le faire devant tout le monde ressemble à une vengeance. En privé, c'est mûr et efficace."),
            Step.Prepare("Écris ta phrase pour une situation récente (« Hier/L'autre jour, tu as dit… ») :", listOf("Hier, tu as dit « … ». Sur le moment je n'ai pas réagi, mais je ne l'accepte pas.", "L'autre jour, devant tout le monde, tu t'es moqué de moi. Je te demande de ne pas recommencer.")),
            Step.Rehearse("Tu vas voir la personne le lendemain, en privé.", VOICE),
            Step.Challenge("Choisis une remarque récente qui t'a blessé{e} et à laquelle tu n'as pas répondu. Va voir la personne en privé avec ta phrase.", "Tu peux lire ta phrase sur ton téléphone si ça t'aide : c'est tout à fait acceptable."),
        )),

        Lesson("limite", "La limite avec conséquence", "Annoncer ce que tu feras si ça continue, et le faire.", listOf(
            Step.Explain("Quand ça recommence", "Si une personne continue après un premier « stop », il faut monter d'une marche : décrire, dire ce que tu demandes, et annoncer une conséquence réaliste. Puis tenir parole.", listOf(
                "Faits : « Depuis deux semaines, tu… »",
                "Demande : « Je te demande d'arrêter. »",
                "Conséquence : « Si ça continue, j'en parlerai à [quelqu'un]. » ou « je partirai ».",
                "Une conséquence que tu peux vraiment appliquer (pas de menace).",
            )),
            Step.Example("Exemple", listOf("Depuis deux semaines, tu imites ma voix quand je parle au téléphone. Je te demande d'arrêter. Si ça continue, j'en parlerai à Claire.", "— T'es pas drôle…", "J'ai dit ce que j'avais à dire."), "La conséquence est réaliste et légitime : ce n'est pas une menace, c'est une information."),
            Step.Quiz("Laquelle de ces conséquences est acceptable ?", listOf(
                "« Si tu recommences, tu vas le regretter. »",
                "« Si ça continue, j'en parlerai à notre responsable. »",
                "« Si tu recommences, je raconte à tout le monde ce que tu m'as dit sur Paul. »",
            ), 1, "La 1 est une menace floue, la 3 du chantage : les deux se retourneraient contre toi. La 2 est claire, légitime, et applicable."),
            Step.Prepare("Écris ta phrase complète (faits + demande + conséquence) :", listOf("Depuis [date], tu [faits]. Je te demande d'arrêter. Si ça continue, j'en parlerai à [quelqu'un].",
                "Chaque fois que tu [faits], je partirai. Je te le dis maintenant pour que ce soit clair.", "C'est la troisième fois que tu [faits]. Je ne l'accepte pas. La prochaine fois, je le signale.")),
            Step.Rehearse("La même personne recommence pour la troisième fois.", VOICE),
            Step.Challenge("Si une situation se répète en ce moment, dis ta phrase à la personne (ou envoie-la par écrit), et note-la dans le carnet.", "Si ça recommence, applique la conséquence : c'est ce qui rend ta parole crédible la prochaine fois."),
        )),
        Lesson("famille", "En famille", "Poser une limite à un proche, sans casser la relation.", listOf(
            Step.Explain("Les gens qu'on aime aussi", "En famille, les remarques blessantes passent souvent pour « normales » : on se connaît, on se dit tout, c'est « pour ton bien ». Mais tu as le droit de poser des limites, même à tes parents. Le secret : rester calme, ne traiter qu'un sujet à la fois, et reparler à deux quand c'est important.", listOf(
                "Sur le moment : une phrase courte, ou fermer le sujet.",
                "Si ça monte : « Je vais prendre l'air cinq minutes. »",
                "Plus tard, à deux : les faits, ce que ça t'a fait, ce que tu demandes.",
            )),
            Step.Example("Exemple", listOf("— Toujours célibataire ? Faudrait peut-être faire un effort, hein !", "Je ne veux pas parler de ça. Et toi, ta nouvelle voiture, ça roule ?", "— Oh là là, on peut plus rien te dire…", "Si, plein de choses. Mais pas ça."), "Il ferme le sujet, relance ailleurs, puis tient sa limite avec calme et un peu d'humour."),
            Step.Quiz("Ton père te dit devant ta famille : « De toute façon, toi, t'as jamais su te débrouiller. » Que fais-tu ?", listOf(
                "Tu ressors tout ce qu'il t'a fait depuis ton enfance.",
                "« Je n'aime pas quand tu me parles comme ça. » Puis, plus tard, tu lui en parles à deux.",
                "Tu ne dis rien et tu ne vas plus aux repas sans prévenir.",
            ), 1, "Tout ressortir transforme le repas en procès. Disparaître sans rien dire ne règle rien. Une phrase calme sur le moment, puis une vraie discussion à deux : c'est ce qui change les choses."),
            Step.Prepare("Ta phrase pour un proche qui te rabaisse :", listOf("Je n'aime pas quand tu me parles comme ça.", "Je ne veux pas parler de ça. Parlons d'autre chose.", "Je sais que tu t'inquiètes. Mais je suis adulte, c'est à moi de décider.")),
            Step.Rehearse("Un proche te fait une remarque blessante pendant un repas de famille.", VOICE),
            Step.Challenge("Choisis un sujet que tu ne veux plus entendre en famille, et prépare ta phrase pour le fermer. Utilise-la à la prochaine occasion.", "Tu peux prévenir à l'avance un proche qui te soutient : il pourra t'aider à changer de sujet."),
        )),

        Lesson("rue", "Face à un inconnu", "Dans la rue ou les transports : garder ta dignité et ta sécurité.", listOf(
            Step.Explain("Les règles changent", "Avec un collègue ou un proche, ne rien dire crée un précédent. Avec un inconnu, non : tu ne le reverras sans doute jamais. Ta priorité, c'est ta sécurité. Ne pas répondre n'est pas perdre : c'est lui qui reste seul avec son insulte.", listOf(
                "Continue ton chemin, au même rythme, tête droite.",
                "Si tu veux répondre : une phrase courte, sans t'arrêter.",
                "S'il insiste ou te suit : va vers du monde, demande de l'aide, 17 ou 3117.",
            )),
            Step.Example("Exemple", listOf("— Eh, t'as vu ta dégaine ?", "Bonne journée à vous aussi.", "(Il continue de marcher, sans se retourner.)"), "Une phrase polie, sans s'arrêter. L'insulte tombe à plat, et la scène est finie."),
            Step.Quiz("Dans le bus, quelqu'un t'insulte et se rapproche de toi. Que fais-tu ?", listOf(
                "Tu lui demandes ce qu'il a contre toi, pour comprendre.",
                "Tu te lèves et tu vas vers le conducteur ou d'autres voyageurs.",
                "Tu l'insultes à ton tour pour lui montrer que tu n'as pas peur.",
            ), 1, "Discuter ou insulter en retour fait monter la tension avec quelqu'un dont tu ne connais pas les réactions. S'éloigner vers d'autres personnes te protège : ce n'est pas une défaite."),
            Step.Prepare("Ta phrase à dire en passant (ou choisis de ne rien dire) :", listOf("Bonne journée à vous aussi.", "(Je continue mon chemin sans rien dire.)", "Vous avez entendu ? Cette personne vient de m'insulter.")),
            Step.Rehearse("Un inconnu t'insulte en passant. Tu dis ta phrase en marchant, sans t'arrêter.", listOf(
                "Je n'ai pas ralenti.",
                "Ma voix était neutre, sans colère.",
                "Je n'ai pas regardé la personne longtemps.",
                "J'ai gardé la tête droite et les épaules détendues.",
            )),
            Step.Challenge("Pendant une semaine, entraîne-toi à marcher « tête droite » dans la rue : regard devant, épaules relâchées, pas régulier.", "Une démarche assurée attire moins les provocations. Et si ça arrive, ton corps sera déjà dans la bonne posture."),
        )),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
