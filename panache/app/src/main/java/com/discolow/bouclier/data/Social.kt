package com.discolow.bouclier.data

/**
 * « Mes droits » : ce que j'ai le droit de faire aux yeux des autres (socialement acceptable),
 * avec un verdict pour chaque action : accepté, ça dépend, mal vu.
 */
object Social {
    val all = listOf(
        article("base", "Ce qui est toujours accepté", "Ce que personne ne peut raisonnablement te reprocher, quelle que soit la situation.") {
            p("Beaucoup de personnes autistes se demandent si elles « ont le droit » de réagir, de peur d'être vues comme impolies ou susceptibles. Voici ce que la grande majorité des gens trouve normal quand on est attaqué, moqué ou mis sous pression.")
            ok("Ne pas rire d'une blague qui te vise", "Personne n'est obligé de rire. Un visage neutre est une réponse acceptée partout.")
            ok("Dire « Stop » ou « Arrête »", "C'est le signal le plus clair et le plus accepté. Les autres le comprennent comme une limite, pas comme une agression.")
            ok("Dire calmement que tu n'es pas d'accord, ou pas content{e}", "Montrer une émotion n'est pas interdit. C'est la façon (calme, courte) qui compte.")
            ok("Demander « Tu veux dire quoi ? »", "Demander une explication est toujours poli. Ça oblige l'autre à assumer ce qu'il a dit.")
            ok("Refuser une demande, sans te justifier", "« Non, je ne peux pas » suffit. Tu peux ajouter « merci » si tu veux adoucir.")
            ok("Partir d'une conversation", "Avec une petite phrase (« Je vais y aller »), c'est vu comme de la maîtrise, pas comme une fuite.")
            ok("Revenir sur une remarque plus tard", "Le lendemain, en privé et calmement : c'est vu comme mature, pas comme rancunier.")
            ok("Prendre du temps avant de répondre", "« Je te réponds demain » est une phrase normale, même au travail.")
            ok("En parler à une personne de confiance", "Chercher du soutien n'est pas « faire des histoires ».")
            tip("Si tu hésites, pose-toi la question : « Est-ce que je blesse quelqu'un, ou est-ce que je protège juste ma place ? » Protéger ta place est presque toujours accepté.")
        },

        article("repartie", "Répondre du tac au tac (la repartie)", "Ai-je le droit de renvoyer la balle avec de l'humour ? Souvent oui, voici comment.") {
            p("La repartie, c'est répondre à une pique par une phrase vive, souvent drôle, qui retourne la situation. C'est très valorisé socialement : celui qui a de la repartie « gagne » l'échange aux yeux des autres et défend son honneur sans violence.")
            h("Quand c'est accepté")
            ok("Entre collègues ou amis de même niveau", "Une pique appelle une réponse sur le même ton. Ne rien dire peut même passer pour de la faiblesse.")
            ok("Viser la remarque, pas la personne", "« C'est tout ce que tu as trouvé ? » vise la blague. C'est accepté.")
            ok("Rester léger, puis passer à autre chose", "Une seule réplique. Le groupe retient que tu ne t'es pas laissé{e} faire.")
            h("Quand ça dépend")
            depends("Avec ton chef, un client, un professeur", "La repartie peut être prise pour de l'insolence. Préfère une réponse calme et sérieuse (« Je ne trouve pas ça drôle »).")
            depends("Si l'autre est déjà très énervé", "L'humour peut l'humilier devant les autres et faire monter la tension.")
            h("Quand c'est mal vu")
            bad("Se moquer de son physique, de sa famille, d'un handicap", "Tu deviens celui qui va trop loin. Le groupe se retourne contre toi.")
            bad("Enchaîner les piques pour l'écraser", "Une réplique, c'est de la défense ; cinq, c'est de l'acharnement.")
            h("Des répliques qui marchent")
            say(
                "C'est tout ce que tu as trouvé ?",
                "Tu as répété devant le miroir ?",
                "Je vois que je t'occupe beaucoup l'esprit.",
                "Merci, je ne savais pas que mon avis t'intéressait autant.",
                "Intéressant. Et sinon, ça va ?",
                "Tu te sens mieux, là ?",
            )
            tip("La repartie se prépare et s'entraîne : l'Atelier repartie (dans S'entraîner) t'apprend les recettes et te fait répondre à des piques chronométrées. Le ton compte plus que les mots : léger, presque amusé.")
            sources("peers-teasing")
        },

        article("colere", "Hausser le ton, montrer sa colère", "Ai-je le droit de me fâcher ? Oui, mais pas n'importe comment.") {
            p("Être en colère quand on est attaqué est normal, et les autres le comprennent. Ce qui est jugé, ce n'est pas la colère, c'est ce qu'on en fait.")
            ok("Dire « Ça m'énerve » ou « Je suis en colère »", "Nommer ta colère calmement montre que tu la maîtrises. C'est très bien perçu.")
            ok("Hausser la voix une fois, brièvement", "Face à quelqu'un qui insiste après plusieurs « stop », un « ÇA SUFFIT » ferme est compris et souvent respecté.")
            depends("Hausser le ton au travail", "Une fois, sur une phrase, c'est acceptable. Plusieurs fois ou longtemps, on dira que tu « t'emportes ».")
            bad("Crier longtemps, taper sur une table, claquer une porte", "Les témoins retiennent ta réaction, et oublient ce qui l'a causée.")
            bad("Insulter, même en colère", "Tu perds l'avantage : c'est toi qu'on va reprocher.")
            tip("Si tu sens que la colère (ou une surcharge) va déborder, partir avec une phrase (« Je reviens plus tard ») est la meilleure option : c'est vu comme de la maîtrise.")
            p("Et si tu as débordé ? Ce n'est pas fini : une courte excuse sur la forme rétablit les choses, sans retirer le fond. « Je m'excuse d'avoir crié. Mais ce que tu as dit n'était pas acceptable. »")
        },

        article("pareille", "Rendre la pareille", "Ai-je le droit de l'insulter ou de me moquer de lui à mon tour ?")  {
            p("C'est la tentation la plus naturelle : il m'a fait mal, je lui fais mal. Socialement, c'est risqué, parce que les témoins voient souvent seulement la deuxième attaque.")
            bad("Insulter en retour", "Tu passes au même niveau. Si ça remonte (chef, école), vous serez « deux à vous insulter ».")
            bad("Se venger plus tard (rumeur, sabotage, messages)", "La vengeance cachée finit presque toujours par se savoir, et c'est toi qui deviens le problème.")
            depends("Une moquerie en retour entre amis", "Dans un groupe où tout le monde se taquine, c'est le jeu, et ça peut être accepté. Avec quelqu'un qui cherche à te blesser, ça lance une escalade.")
            ok("Une réplique qui vise sa remarque", "Voir « Répondre du tac au tac » : c'est la façon acceptée de « rendre » le coup.")
            ok("Une réponse blasée : « Et alors ? »", "Deux mots détachés suffisent souvent. C'est ce qu'enseignent les programmes testés avec des jeunes adultes autistes : ni se vexer, ni se moquer en retour.")
            ok("Le laisser seul avec sa remarque", "Ne pas réagir, regarder ailleurs, reprendre la conversation : socialement, c'est souvent lui qui a l'air bête.")
        },

        article("distance", "Prendre ses distances", "Ai-je le droit de ne plus lui parler, de l'ignorer ?") {
            p("Après une attaque, on a envie de couper les ponts. Ce qui est accepté dépend beaucoup du lieu.")
            h("Avec des amis, en dehors du travail")
            ok("Voir moins quelqu'un, ne plus l'inviter", "Tu choisis tes fréquentations. Personne ne peut t'obliger à être ami avec quelqu'un.")
            ok("Dire « Je préfère qu'on prenne de la distance »", "Clair et respectueux.")
            depends("Bloquer sur les réseaux sans prévenir", "Accepté si la personne t'a attaqué{e}. Pour une simple dispute, certains le vivront comme une punition.")
            h("En famille")
            ok("Espacer les visites, raccourcir les repas", "Tu as le droit de voir ta famille moins souvent ou moins longtemps si elle te blesse. « Je passerai pour le dessert » est une phrase acceptée.")
            ok("Voir un proche seul plutôt qu'en grand groupe", "Beaucoup de remarques arrivent devant les autres. Un tête-à-tête est souvent plus calme.")
            depends("Couper complètement les ponts", "C'est un choix grave, que l'entourage comprend surtout après des violences ou un mépris qui dure. Pour une dispute, il vaut mieux d'abord poser des limites.")
            h("Au travail ou à l'école")
            ok("Garder une relation « strictement professionnelle »", "Bonjour, travail, au revoir. C'est une distance polie, que tout le monde comprend.")
            ok("Ne plus rendre de services en dehors de ton poste", "Tu fais ton travail, pas le sien.")
            bad("Ne plus dire bonjour, refuser de serrer la main", "En France, le « bonjour » est presque obligatoire. Le refuser te fait paraître impoli{e} aux yeux de tous, pas seulement de lui.")
            bad("Refuser de travailler avec lui", "Ça peut t'être reproché comme une faute. Parles-en plutôt à ton responsable.")
        },

        article("signaler", "En parler à quelqu'un", "À un proche, à un responsable, à la police : est-ce que c'est « balancer » ? Pas toujours.") {
            p("Beaucoup de gens ont peur de passer pour une « balance » ou un « rapporteur », ou de « faire des histoires » dans la famille. Voici comment c'est perçu en général.")
            ok("Signaler quelque chose qui se répète", "Après plusieurs fois, ou après avoir demandé d'arrêter, c'est vu comme légitime.")
            ok("Signaler tout de suite une menace, un geste physique, une insulte grave", "Pas besoin d'essayer de régler ça seul{e}. Personne ne te le reprochera.")
            depends("Signaler une petite remarque, la première fois", "Certains trouveront que c'est « trop ». En général, on essaie d'abord de régler directement (« Je ne trouve pas ça drôle »), puis on signale si ça continue.")
            ok("En parler à un ou deux proches de confiance", "Un ami, un frère, une collègue : chercher du soutien et un avis est normal.")
            ok("En famille, demander l'appui d'un autre proche", "« Tu as remarqué comment papa me parle ? Tu pourrais m'aider à lui dire ? » Ce n'est pas monter les gens les uns contre les autres.")
            ok("Après une agression dans la rue, prévenir la police ou porter plainte", "Même contre un inconnu, même pour une insulte grave : personne ne te le reprochera.")
            bad("En parler à tout le monde, faire campagne contre lui", "Ça ressemble à une rumeur, et peut se retourner contre toi.")
            tip("Une phrase qui évite l'effet « rapporteur » : « J'ai déjà essayé de régler ça directement avec lui, mais ça continue. » Elle montre que tu as d'abord été de bonne foi.")
        },

        article("public", "Répondre devant les autres", "Ai-je le droit de répondre en public, ou faut-il attendre d'être seul ?") {
            ok("Répondre en public à une attaque publique", "Si on t'a rabaissé{e} devant les autres, une réponse courte devant les mêmes témoins est juste et attendue.")
            ok("Dire « On en parle après » et le faire vraiment", "Souvent vu comme la réaction la plus classe.")
            depends("Faire une remarque en public à quelqu'un qui ne t'a rien fait en public", "Pour un problème privé, le régler devant tout le monde passe pour une humiliation.")
            bad("Faire une longue scène devant tout le monde", "Même si tu as raison, le groupe retiendra « la scène ».")
            tip("Règle simple : réponds là où l'attaque a eu lieu, avec la même taille. Attaque publique et courte → réponse publique et courte.")
        },

        article("relations", "Selon la personne en face", "Ce qui est accepté avec un ami ne l'est pas forcément avec un chef.") {
            h("Un ami ou quelqu'un de ton âge")
            ok("Taquiner en retour, avoir de la repartie", "C'est souvent le jeu normal entre égaux.")
            ok("Dire franchement « Là, tu m'as blessé{e} »", "Un vrai ami entend ça.")
            h("Un chef, un professeur, un client")
            ok("Rester poli et ferme : « Je préfère qu'on me parle autrement »", "Le respect est dû dans les deux sens, même à un supérieur.")
            ok("Demander à parler en privé", "« Est-ce qu'on peut en parler en tête-à-tête ? » est toujours accepté.")
            depends("La repartie ou l'ironie", "Peut être pris pour de l'insolence. Garde l'humour pour les égaux.")
            bad("Le contredire violemment devant les autres", "Même si tu as raison, ça te sera reproché.")
            h("Un parent, quelqu'un de la famille")
            ok("Dire « Je n'aime pas quand tu dis ça »", "Tu as le droit de poser des limites même aux gens que tu aimes.")
            depends("Quitter un repas de famille", "Accepté si tu le fais calmement (« Je vais prendre l'air »). Une sortie fracassante crée un conflit durable.")
            h("Un inconnu")
            ok("Ne pas répondre et continuer ton chemin", "Avec un inconnu, il n'y a pas de précédent à éviter. Personne ne pensera que tu as « perdu ». Voir la fiche « Face à un inconnu dans la rue ».")
            bad("Le suivre ou lui demander des comptes", "Avec un inconnu, tu ne sais pas comment il peut réagir. Ce n'est pas socialement attendu, et c'est risqué.")
        },

        article("rue", "Face à un inconnu dans la rue", "Un passant m'insulte ou me provoque : ai-je le droit de ne rien dire ? De répondre ?") {
            p("Dans la rue ou les transports, les règles changent. Avec un collègue ou un proche, ne rien dire peut créer un précédent. Avec un inconnu, il n'y a pas de « prochaine fois » : ta priorité est ta sécurité, pas de gagner l'échange.")
            ok("Ne rien répondre et continuer ton chemin", "C'est ce que font la plupart des gens, et personne ne pense que tu as « perdu ». Celui qui insulte un inconnu passe pour le problème.")
            ok("Une phrase courte en passant, sans t'arrêter", "« Bonne journée à vous aussi. » Tu montres que ça ne t'atteint pas, sans ouvrir de dispute.")
            ok("Changer de trottoir, de place, de wagon", "Ce n'est pas de la lâcheté, c'est du bon sens. Tout le monde le comprend.")
            ok("Demander de l'aide à une personne précise", "« Vous, avec le manteau bleu, je peux rester près de vous ? » Les gens trouvent ça normal. S'adresser à une seule personne marche mieux que parler à tout le monde, car chacun attend que les autres agissent.")
            ok("Appeler le 17, ou le 3117 dans les transports", "En cas de menace ou s'il te suit, c'est exactement ce qu'il faut faire.")
            depends("Répondre par une repartie", "Avec quelqu'un qui plaisante lourdement, ça peut passer. Avec quelqu'un d'agressif, ivre ou en groupe, ça risque de faire monter la tension.")
            bad("T'arrêter pour discuter, lui demander des comptes", "Tu ne sais pas qui il est ni comment il peut réagir. Personne n'attend ça de toi.")
            bad("L'insulter en retour, le suivre, le toucher", "C'est là que les bagarres commencent, et tu pourrais te retrouver en tort.")
            tip("Ton honneur n'est pas en jeu face à un inconnu : il ne te connaît pas, et tu ne le reverras pas. Rentrer chez toi tranquille, c'est gagner.")
            sources("temoins")
        },

        article("famille", "En famille", "Ai-je le droit de répondre à mes parents, de refuser un sujet, de partir d'un repas ?") {
            p("En famille, on se parle souvent plus durement qu'ailleurs, et les vieilles habitudes durent : le « petit dernier », celui qui est « bizarre », celui qui « ne fait rien de sa vie ». Tu as le droit de poser des limites, même aux gens que tu aimes et qui t'aiment.")
            ok("Dire « Je n'aime pas quand tu me parles comme ça »", "C'est une limite claire et respectueuse. Être de la famille ne donne pas tous les droits.")
            ok("Refuser un sujet : célibat, travail, poids, diagnostic", "« Je ne veux pas parler de ça » est accepté, surtout si tu enchaînes sur autre chose.")
            ok("Rappeler que tu es adulte", "« Je sais que tu t'inquiètes, mais c'est à moi de décider. » Ferme et gentil à la fois.")
            ok("Quitter la pièce calmement quelques minutes", "« Je vais prendre l'air » : tout le monde le comprend, et ça évite la dispute.")
            ok("En reparler plus tard, à deux", "C'est souvent là que les choses changent vraiment : sans public, à tête reposée.")
            depends("Répondre devant toute la famille", "Une phrase courte et calme, oui. Un règlement de comptes à table, c'est ce dont on se souviendra pendant des années.")
            depends("Répondre par l'humour à un oncle ou un grand-parent", "Ça marche avec ceux qui taquinent. Avec ceux qui sont très attachés au respect des aînés, préfère une phrase calme et sérieuse.")
            bad("Ressortir tous les vieux reproches d'un coup", "La discussion devient un procès et plus personne n'écoute. Un sujet à la fois.")
            bad("Crier, claquer les portes, insulter", "Même si tu as raison sur le fond, on retiendra ta réaction, et on dira que « c'est toi le problème ».")
            tip("Si un proche te frappe, te menace ou t'humilie sans cesse, ce n'est plus une dispute de famille : c'est de la violence. Tu peux en parler à ton médecin, appeler le 3919 (violences conjugales) ou le 17.")
        },

        article("honneur", "Défendre son honneur, garder la face", "Ce qui fait que les autres te respectent après une attaque.") {
            p("« Garder la face », c'est conserver le respect des autres après un moment difficile. Ce n'est pas celui qui frappe le plus fort qui garde la face, mais celui qui paraît le moins touché et le plus maître de lui.")
            h("Ce qui fait gagner le respect")
            ok("Une réponse courte et calme, puis passer à autre chose", "Ça montre que l'attaque ne t'a pas déstabilisé{e}.")
            ok("Une réplique bien placée (repartie)", "Très valorisé : tu montres de l'assurance et de l'esprit.")
            ok("Tenir ce que tu annonces", "Si tu dis « la prochaine fois, je pars » ou « j'en parle à quelqu'un », fais-le. Ta parole prend du poids.")
            ok("Revenir dessus plus tard, calmement", "Ça montre que tu n'oublies pas et que tu te respectes.")
            h("Ce qui fait perdre la face")
            bad("Rire avec ceux qui se moquent de toi", "Le groupe comprend que tu acceptes d'être la cible.")
            bad("S'excuser d'avoir été blessé{e}", "« Désolé{e}, je suis trop sensible » donne raison à l'autre.")
            bad("Une réaction démesurée (cris, coups, menaces)", "On oublie l'attaque et on ne retient que ta réaction.")
            tip("Si tu as craqué (pleurs, colère, shutdown), ta dignité n'est pas perdue pour toujours. Reviens plus tard, calmement, avec ta phrase. C'est ce dernier souvenir qui restera.")
        },

        article("excuses", "Faut-il s'excuser ?", "Quand une excuse te renforce, et quand elle t'affaiblit.") {
            bad("T'excuser d'avoir posé une limite", "« Pardon, mais… » avant « non » affaiblit ton non. Tu n'as rien fait de mal.")
            bad("T'excuser pour calmer quelqu'un qui t'a attaqué{e}", "Ça lui apprend que t'attaquer marche.")
            ok("T'excuser si tu as vraiment dépassé les bornes (insulte, cris)", "Une excuse courte sur la forme te grandit : « Je m'excuse d'avoir crié. »")
            ok("Reconnaître une erreur réelle (retard, oubli)", "« Pardon pour le retard » : simple, ça désamorce la critique.")
            tip("Une excuse solide est courte et ne retire pas le fond : « Je m'excuse pour le ton. Mais je maintiens que ta remarque n'était pas correcte. »")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** La fiche à ouvrir depuis une carte d'urgence (« Qu'ai-je le droit de faire ? »). */
    fun forSituation(situation: String) = when (situation) {
        "rue" -> "rue"
        "famille" -> "famille"
        "insulte", "pression", "retournement" -> "colere"
        "moquerie" -> "repartie"
        "public", "coupe" -> "public"
        "profite" -> "base"
        "rumeur", "repete" -> "signaler"
        "enligne" -> "distance"
        "menace", "physique" -> "honneur"
        else -> "base"
    }
}
