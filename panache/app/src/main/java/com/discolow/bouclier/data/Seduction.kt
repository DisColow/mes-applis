package com.discolow.bouclier.data

/**
 * Séduction : comprendre ce qui se joue (signes, flirt, consentement…), expliqué sans implicite.
 * L'esprit : plaire en restant soi-même, avec respect. Pas de manipulation, pas de « technique » pour forcer un oui.
 */
object Flirt {
    val all = listOf(
        article("interet", "Les signes qu'elle s'intéresse à toi", "Ce qui montre, souvent sans mots, que tu lui plais. Et pourquoi un seul signe ne suffit pas.") {
            p("L'intérêt se montre surtout par le corps et l'attention, rarement par une phrase claire. C'est difficile à lire quand on est autiste : la bonne nouvelle, c'est qu'il existe des signes assez fiables, à condition de les compter ensemble.")
            h("Les signes les plus courants")
            bullets(
                "Elle te regarde souvent, et sourit quand vos regards se croisent.",
                "Elle se tourne vers toi (épaules, pieds) quand vous parlez.",
                "Elle te pose des questions sur toi, et se souvient de tes réponses.",
                "Elle rit à tes blagues, même aux moyennes.",
                "Elle prolonge la conversation au lieu de chercher à partir.",
                "Elle te touche légèrement (le bras, l'épaule) en parlant.",
                "Elle te recontacte, répond vite et avec des questions.",
                "Elle propose elle-même de se revoir, ou accepte avec enthousiasme.",
            )
            h("La règle des trois signes")
            p("Un signe seul ne veut presque rien dire : beaucoup de gens sont souriants, polis ou tactiles avec tout le monde. C'est l'accumulation qui compte. Trois signes différents, qui reviennent, forment un message fiable.")
            tip("Compare avec la façon dont elle se comporte avec les autres. Si elle est aussi souriante avec tout le monde, c'est sa gentillesse, pas forcément de l'intérêt pour toi.")
            h("Ce qui n'est PAS un signe")
            avoid(
                "Elle est gentille, aimable ou serviable (surtout si c'est son travail : serveuse, vendeuse, collègue).",
                "Elle a répondu à ta question : c'est de la politesse.",
                "Elle porte une tenue jolie ou courte : c'est son choix, pas un message pour toi.",
                "Elle t'a regardé{e} une fois.",
            )
            h("Et si tu n'es pas sûr{e} ?")
            p("Tu as le droit de vérifier simplement, en proposant quelque chose de léger : « Ça te dirait qu'on prenne un café un de ces jours ? » Sa réponse t'apprend plus que des heures d'analyse.")
        },

        article("desinteret", "Les signes qu'elle n'est pas intéressée", "Le « non » est souvent poli et indirect. Savoir le lire évite de la mettre mal à l'aise.") {
            p("Beaucoup de femmes disent non sans le dire clairement, par politesse ou par prudence : face à un inconnu, un refus direct peut sembler risqué. Pour une personne autiste, ces refus indirects sont faciles à manquer. Voici les plus courants.")
            h("Les signes de désintérêt")
            bullets(
                "Elle répond par des phrases courtes, sans te poser de question en retour.",
                "Elle regarde ailleurs, son téléphone, ou autour d'elle.",
                "Son corps est tourné vers la sortie ou vers d'autres personnes.",
                "Elle recule quand tu t'approches, croise les bras, garde son sac contre elle.",
                "Elle parle de son copain, de son mari, ou dit qu'elle doit y aller.",
                "Elle remet ses écouteurs, reprend son livre.",
                "Par message : réponses lentes, courtes, sans question.",
            )
            h("Les « non » polis à reconnaître")
            say(
                "— Je suis un peu fatiguée.",
                "— On verra.",
                "— Je ne sais pas trop, là.",
                "— Peut-être une autre fois.",
                "— J'ai quelqu'un.",
            )
            p("Sans contre-proposition de sa part (« pas ce soir, mais samedi oui »), considère que ce sont des non. Si elle avait envie, elle t'aiderait à trouver une solution.")
            h("Quoi faire")
            say("Pas de souci ! Bonne soirée.")
            p("Puis tu pars, ou tu changes de sujet et tu ne reviens pas sur la proposition. Pas de « pourquoi ? », pas de « allez ! ».")
            warn("Insister après un non, même implicite, met mal à l'aise et peut faire peur. Et dans la rue ou par message, une insistance répétée peut relever du harcèlement.")
            p("La recherche le confirme : dans les conversations de tous les jours, presque tous les refus sont indirects (une hésitation, une excuse, un « peut-être »), et tout le monde les comprend comme des refus. Ce n'est pas à elle de dire « non » plus fort.")
            sources("refus")
        },

        article("flirt", "Le flirt, c'est quoi ?", "Un jeu léger où on se montre qu'on se plaît, sans le dire tout de suite.") {
            p("Flirter, c'est parler avec une petite touche de jeu : on taquine gentiment, on sourit, on se regarde un peu plus longtemps, on fait des sous-entendus légers. L'idée est de montrer de l'intérêt tout en laissant à chacun la possibilité de ne pas y répondre, sans que personne ne perde la face.")
            h("À quoi ça ressemble")
            say(
                "— Tu es toujours aussi calme ?",
                "Seulement quand je suis impressionné{e}.",
                "— Ah oui ? Et là, tu l'es ?",
                "Un peu. Mais je me soigne.",
            )
            p("Ici, elle taquine (« tu es toujours aussi calme ? ») : ce n'est pas une critique, c'est une invitation à jouer. La bonne réponse est légère, avec un sourire, et peut glisser un petit compliment.")
            h("Reconnaître une taquinerie de flirt")
            bullets(
                "Le ton est souriant, la voix est douce ou amusée.",
                "La remarque est gentille au fond (« tu es toujours aussi calme ? », pas une vraie critique).",
                "Elle te regarde en attendant ta réaction, avec un sourire.",
            )
            tip("Si tu ne sais pas si c'est de la moquerie ou du flirt, regarde le contexte : vous êtes seuls, elle sourit, elle reste près de toi = flirt. Devant un groupe qui rit de toi = plutôt moquerie (voir la partie défense de l'appli).")
            h("Répondre sur le même ton")
            say(
                "Tu dis ça parce que tu ne m'as pas encore vu{e} danser.",
                "Je suis démasqué{e}.",
                "Attention, je vais finir par croire que tu me taquines.",
            )
            h("Et si tu n'es pas à l'aise avec le jeu ?")
            p("Tu n'es pas obligé{e} de flirter. La sincérité est aussi très séduisante. Tu peux simplement dire, avec le sourire : « Je ne suis pas très doué{e} pour les sous-entendus, mais j'aime beaucoup parler avec toi. »")
        },

        article("compliments", "Faire un compliment", "Ce qui fait plaisir, et ce qui met mal à l'aise.") {
            p("Un bon compliment fait plaisir parce qu'il montre que tu as remarqué quelque chose de personnel. Un mauvais compliment met mal à l'aise parce qu'il réduit la personne à son corps, ou parce qu'il arrive trop tôt et trop fort.")
            h("Ce qui marche")
            ok("Un compliment sur un choix qu'elle a fait", "Son style, ses lunettes, son livre, sa façon de raconter : elle les a choisis, donc ça la touche.")
            ok("Un compliment sur sa personnalité", "« J'aime bien ta façon de voir les choses », « Tu racontes super bien. »")
            ok("Un compliment précis plutôt que général", "« Ton rire est communicatif » vaut mieux que « T'es trop belle ».")
            h("Ça dépend")
            depends("« Tu es très jolie »", "Bien reçu dans un rendez-vous où vous vous plaisez déjà. Avec une inconnue, ça peut sembler trop direct : préfère « Vous avez beaucoup de style. »")
            depends("Plusieurs compliments à la suite", "Un seul compliment sincère suffit. Trop, ça devient pesant ou flatteur.")
            h("Ce qui est mal vu")
            bad("Un commentaire sur son corps (poitrine, fesses, jambes…)", "C'est vécu comme gênant voire agressif, surtout venant d'un inconnu. Dans la rue, c'est même puni par la loi (outrage sexiste et sexuel).")
            bad("Le compliment piège (« T'es jolie pour une… »)", "Un compliment mélangé à une critique fait mal, et c'est souvent une technique de manipulation.")
            bad("Exiger un merci ou une réaction", "Un compliment est un cadeau : elle n'a rien à te rendre.")
            h("Des compliments prêts à l'emploi")
            say(
                "J'aime beaucoup ta façon de raconter les choses.",
                "Tu as vraiment beaucoup de style.",
                "Je passe un très bon moment avec toi.",
                "Ton rire est communicatif.",
            )
            tip("Après un compliment, ne fixe pas et ne guette pas sa réaction : dis-le, souris, et continue la conversation.")
        },

        article("consentement", "Le consentement, concrètement", "Comment savoir qu'elle en a envie aussi, sans deviner.") {
            p("Le consentement, c'est l'accord libre et clair de chaque personne, pour chaque geste. Ce n'est pas une formalité : c'est ce qui fait qu'un moment est agréable pour les deux. Et c'est une très bonne nouvelle quand on a du mal avec l'implicite : on a le droit de demander.")
            h("Les règles simples")
            bullets(
                "Un oui doit être clair : des mots, ou des gestes sans ambiguïté (elle se rapproche, t'embrasse elle-même).",
                "Le silence, l'hésitation, un rire gêné ne sont pas des oui.",
                "Un oui peut être retiré à tout moment, même au milieu.",
                "Un oui à un geste n'est pas un oui à la suite.",
                "Une personne ivre, endormie ou sous pression ne peut pas vraiment dire oui.",
            )
            h("Demander, c'est permis (et apprécié)")
            say(
                "J'ai envie de t'embrasser. Tu en as envie aussi ?",
                "Ça te va, si je te prends la main ?",
                "On continue, ou tu préfères qu'on s'arrête là ?",
            )
            p("Bien dit, doucement, avec un sourire, demander est souvent trouvé touchant et respectueux. Et ça t'évite de deviner.")
            h("Si c'est non, ou pas clair")
            say("D'accord, pas de souci.")
            p("Tu t'arrêtes tout de suite, sans soupir ni reproche, et tu restes aimable. Ce n'est pas un échec : c'est exactement ce qu'il fallait faire.")
            warn("Imposer un geste sexuel sans consentement est une agression, punie par la loi. Insister, faire culpabiliser ou mettre la pression pour obtenir un oui, ce n'est pas un vrai oui.")
            p("Le consentement te protège aussi : il vaut dans les deux sens. Tu as le droit de dire non, de ralentir ou d'arrêter, à tout moment (voir « Te protéger toi aussi »).")
            sources("violences-femmes", "refus")
        },

        article("autisme", "Parler de mon autisme", "Le dire ou non, quand, et comment.") {
            p("Tu n'as aucune obligation d'en parler. Mais beaucoup de personnes autistes trouvent que le dire, au bon moment et simplement, évite des malentendus et attire les bonnes personnes.")
            h("Quand en parler")
            ok("Après un ou deux rendez-vous qui se passent bien", "Vous vous connaissez un peu : elle peut te voir toi avant de voir une étiquette.")
            ok("Quand un malentendu arrive", "« Je suis autiste, je comprends mal les sous-entendus : tu peux me le dire plus directement ? »")
            depends("Dès le premier message ou sur ton profil", "Ça filtre les personnes fermées, mais certaines s'arrêtent à l'étiquette sans te connaître. C'est ton choix.")
            bad("En faire une excuse pour ne pas respecter un non", "L'autisme explique une difficulté à comprendre, il ne donne pas le droit d'insister.")
            h("Comment le dire")
            say(
                "Je préfère te le dire : je suis autiste. Pour moi, ça veut surtout dire que j'aime quand les choses sont dites clairement.",
                "Je suis autiste, alors si je te regarde peu dans les yeux, ce n'est pas du désintérêt.",
                "Je comprends mal l'implicite. Si quelque chose ne te va pas, dis-le-moi simplement, je ne le prendrai pas mal.",
            )
            tip("Parle de tes besoins concrets plutôt que du diagnostic : « J'ai besoin qu'on me dise les choses directement » parle plus que des explications médicales.")
            h("Tes forces")
            bullets(
                "Ta franchise : beaucoup de gens sont fatigués des jeux et des messages flous.",
                "Ta fidélité et ton sérieux.",
                "Tes passions : l'enthousiasme est séduisant.",
                "Ton attention aux détails : tu te souviens de ce qu'elle t'a dit.",
            )
        },

        article("premierrdv", "Le premier rendez-vous", "Le choisir, s'y préparer, et savoir comment ça s'est passé.") {
            h("Choisir le lieu")
            bullets(
                "Un lieu public, calme, que tu connais : un café, une balade, une expo.",
                "Court au début : une heure ou deux. On peut toujours prolonger.",
                "Évite les lieux trop bruyants si le bruit te fatigue : tu seras plus à l'aise pour écouter.",
            )
            h("Se préparer")
            bullets(
                "Prépare trois ou quatre questions ouvertes et deux petites histoires sur toi.",
                "Relis ce que tu sais d'elle (ses passions, ce qu'elle t'a raconté).",
                "Prévois ton trajet pour arriver à l'heure, sans stress.",
                "Une tenue propre et dans laquelle tu te sens bien.",
            )
            h("Pendant")
            bullets(
                "Équilibre la parole : environ moitié elle, moitié toi.",
                "Pose une question, écoute la réponse, rebondis dessus.",
                "Évite au début les sujets lourds : ex, argent, maladie, politique.",
                "Pas de téléphone sur la table.",
                "Pour l'addition : proposer de payer ou de partager sont tous deux bien vus. Si elle veut partager, accepte simplement.",
            )
            h("Savoir si ça s'est bien passé")
            p("Tu n'as pas à deviner. À la fin, dis simplement ce que tu ressens et demande :")
            say("J'ai passé un très bon moment. J'aimerais bien te revoir, et toi ?")
            p("Un « oui ! » ou une proposition de date = c'est réciproque. Un « on verra » ou « je te dis » sans suite = sans doute non, laisse-lui l'initiative.")
        },

        article("messages", "Les messages", "Rythme, longueur, smileys : les codes de l'écrit.") {
            p("Par message, beaucoup de choses passent par le rythme et le ton, pas par les mots. Quelques repères simples.")
            h("Les repères")
            bullets(
                "Réponds à peu près à la même longueur qu'elle : un pavé en réponse à une ligne paraît trop intense.",
                "Pose des questions, pour qu'elle ait de quoi répondre.",
                "N'envoie pas plusieurs messages d'affilée sans réponse.",
                "Un smiley ou un « haha » adoucit le ton et montre que tu plaisantes.",
                "Le but des messages, c'est de se voir : propose un rendez-vous assez vite.",
            )
            h("Ce que veulent dire certains signes")
            bullets(
                "« haha », « mdr », un smiley qui rit : elle trouve ça drôle, ou elle est polie.",
                "Des questions en retour : elle a envie que la conversation continue.",
                "« ok », « ah », sans question : elle n'a pas grand-chose à ajouter, ou elle est peu intéressée.",
                "Une réponse plusieurs jours après : elle est occupée, ou peu intéressée. Ne le prends pas mal, et ne le reproche pas.",
            )
            h("Ce qui est mal vu")
            bad("Relancer plusieurs fois sans réponse", "Une seule relance. Ensuite, le silence est une réponse.")
            bad("Envoyer des photos intimes sans qu'elle l'ait demandé", "C'est vécu comme une agression, et c'est puni par la loi.")
            bad("Reprocher un retard de réponse", "Elle ne te doit pas une réponse rapide. Le reproche fait fuir.")
            ok("Dire simplement que tu as aimé parler avec elle", "« J'aime bien nos discussions » est sincère et léger.")
        },

        article("rejet", "Recevoir un refus", "Un non n'est pas un verdict sur toi. Comment le recevoir, et rebondir.") {
            p("Tout le monde reçoit des refus, y compris les personnes très séduisantes. Un non veut dire « pas moi, pas maintenant, pas comme ça » : pas « tu ne vaux rien ».")
            h("Sur le moment")
            say("D'accord, merci de me l'avoir dit. Bonne journée !")
            bullets(
                "Souris, même un peu, et pars vraiment.",
                "Ne demande pas pourquoi : elle n'a pas à se justifier.",
                "Ne cherche pas à la convaincre : un non n'est pas le début d'une négociation.",
            )
            h("Après")
            bullets(
                "Note ce que tu as bien fait : tu as osé, tu as été poli{e}, tu as respecté sa réponse.",
                "Fais quelque chose qui te fait du bien.",
                "Parles-en à un ami si ça pèse.",
                "Ne la contacte pas à nouveau, même gentiment, sauf si c'est elle qui revient.",
            )
            tip("Accepter un non avec élégance, c'est aussi du panache. Les gens autour l'ont vu, et elle aussi.")
            warn("Si tu te sens très mal après les refus, ou si tu rumines des idées noires, parles-en à un professionnel. En cas de crise, le 3114 répond jour et nuit.")
        },

        article("malvu", "Ce qui met mal à l'aise", "Les comportements à éviter absolument, et pourquoi.") {
            p("Certains comportements font peur, même quand l'intention est gentille. Une femme seule ne sait pas qui tu es : elle doit se protéger. Voici ce qu'il faut éviter.")
            bad("Insister après un non, même poli", "C'est le comportement qui inquiète le plus. Un non se respecte du premier coup.")
            bad("La suivre, même pour « finir la conversation »", "Être suivie fait très peur. Si elle part, tu la laisses partir.")
            bad("Siffler, klaxonner, faire des commentaires sur son corps", "Dans l'espace public, c'est de l'outrage sexiste et sexuel, puni par une amende.")
            bad("La toucher sans y avoir été invité{e}", "Toucher les cheveux, la taille, retenir le bras : c'est intrusif, et ça peut être une agression.")
            bad("Le « negging » (la critiquer pour la déstabiliser)", "C'est une technique de manipulation. Elle abîme la confiance et n'a rien à voir avec la séduction sincère.")
            bad("Lui bloquer le passage, se placer trop près", "Laisse toujours de l'espace et une sortie libre.")
            depends("Aborder quelqu'un qui a des écouteurs ou qui est pressé", "Elle a envie d'être tranquille. Un regard et un sourire, oui ; l'interrompre, plutôt non.")
            depends("Aborder dans les transports", "Elle ne peut pas partir facilement. Si tu le fais, reste très léger et arrête au premier signe de gêne.")
            ok("Être direct, honnête et poli", "« Je vous trouve élégante, je voulais vous le dire. Bonne journée ! » ne met personne en danger.")
            tip("La question à se poser : « Est-ce qu'elle peut facilement me dire non et partir ? » Si la réponse est non, ce n'est pas le bon moment.")
        },

        article("proteger", "Te protéger toi aussi", "Le consentement et le respect valent dans les deux sens : repérer quand c'est toi qu'on pousse ou qu'on manipule.") {
            p("Les personnes autistes, hommes et femmes, sont plus souvent victimes de manipulation et de violences dans les relations. Souvent, parce qu'il est difficile de repérer les mauvaises intentions et de dire non à quelqu'un qu'on aime ou qui nous plaît.")
            h("Les signes d'alerte")
            bullets(
                "On te demande de l'argent, surtout en ligne, avant même de t'avoir rencontré{e}.",
                "On te met la pression pour aller plus vite que tu ne veux (se voir chez toi, envoyer des photos, avoir des relations).",
                "On te fait des déclarations très fortes très vite, puis on te demande quelque chose.",
                "On se fâche ou on menace de partir quand tu dis non.",
                "On te coupe de tes amis ou de ta famille.",
                "On se moque de toi, puis on dit que tu es « trop sensible ».",
            )
            h("Tes droits")
            ok("Dire non, même après avoir dit oui", "Tu peux changer d'avis à tout moment. C'est vrai pour elle, et c'est vrai pour toi.")
            ok("Aller à ton rythme", "« J'ai besoin de plus de temps » est une phrase normale et respectable.")
            ok("Demander l'avis d'un proche", "Raconter une rencontre à un ami de confiance aide à voir ce qu'on ne voit pas soi-même.")
            bad("Envoyer de l'argent ou des photos intimes à quelqu'un que tu n'as jamais vu", "C'est la base des arnaques sentimentales et du chantage en ligne.")
            say(
                "Non, je ne suis pas prêt{e} pour ça.",
                "Je préfère qu'on aille moins vite.",
                "Je ne prête pas d'argent, désolé{e}.",
            )
            warn("Si on te fait du chantage (photos, argent) ou si on t'a forcé{e} : tu n'as rien fait de mal. Parles-en, porte plainte, et pour les arnaques en ligne, signale-les sur la plateforme officielle PHAROS (internet-signalement.gouv.fr).")
            sources("victimisation", "faux-amis")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** La fiche à lire pour une situation du Coup de pouce. */
    fun forSituation(situation: String) = when (situation) {
        "regard" -> "interet"
        "aborder" -> "malvu"
        "blanc" -> "flirt"
        "inviter" -> "desinteret"
        "refus" -> "rejet"
        "rdv" -> "premierrdv"
        else -> "consentement"
    }
}

/** Les approches : comment s'y prendre selon la situation de départ. */
object Approaches {
    val all = listOf(
        article("plait", "Une femme à qui tu plais", "Quelqu'un que tu connais déjà et qui montre de l'intérêt : comment passer à l'étape suivante.") {
            p("C'est la situation la plus favorable : vous vous connaissez (amie, voisine, quelqu'un d'une activité commune) et tu as remarqué plusieurs signes d'intérêt. L'objectif est de vérifier en douceur que c'est réciproque, puis de proposer un moment à deux.")
            h("1. Vérifier les signes")
            p("Compte les signes (voir la fiche « Les signes qu'elle s'intéresse à toi »). Est-ce qu'elle te cherche du regard, te parle en premier, te pose des questions, rit avec toi, te touche le bras ? Est-ce qu'elle est pareille avec tout le monde ?")
            p("Les programmes testés avec des jeunes adultes autistes conseillent aussi, avant de proposer quoi que ce soit : savoir si elle est libre (sans couple), avoir échangé plusieurs fois, et avoir trouvé des centres d'intérêt communs.")
            h("2. Créer un moment à deux")
            say(
                "Tu restes un peu après ? On pourrait aller boire un verre.",
                "Il y a une expo [sujet] samedi, ça te dirait de venir avec moi ?",
            )
            p("Un moment à deux, c'est le test le plus simple : si elle accepte avec plaisir, l'intérêt est probable. Si elle propose d'inviter d'autres personnes, c'est peut-être de l'amitié.")
            h("3. Dire ce que tu ressens")
            p("Quand vous êtes à deux et que tout se passe bien, tu peux le dire simplement. C'est souvent plus clair et plus touchant que des sous-entendus.")
            say(
                "Je passe toujours un super moment avec toi. Je crois que tu me plais.",
                "Je préfère être honnête : j'aimerais qu'on se voie autrement qu'en amis. Et toi ?",
            )
            h("Ce qu'en pensent les gens")
            ok("Le dire avec simplicité, en laissant une porte de sortie", "« Et si ce n'est pas réciproque, aucun problème, je tiens à notre amitié. »")
            depends("Le dire par message", "Moins impressionnant pour toi, mais elle peut mal interpréter le ton. Mieux vaut en face, si tu peux.")
            bad("Changer de comportement si elle dit non (bouder, l'éviter)", "Elle aurait l'impression que ton amitié n'était qu'un calcul.")
            tip("Si c'est non, dis : « Merci d'être honnête. On reste comme avant ? » et garde ton comportement habituel.")
            sources("peers")
        },

        article("rue", "Une inconnue dans la rue", "L'approche la plus délicate : quand c'est acceptable, comment faire, et comment partir avec élégance.") {
            p("Aborder une inconnue dans la rue est possible, mais c'est la situation où elle a le plus de raisons de se méfier : elle ne sait rien de toi. Le but est donc de la rassurer : rester court, honnête, et lui laisser toute la liberté de dire non.")
            h("Quand c'est acceptable")
            ok("Elle se promène tranquillement, en journée, dans un lieu fréquenté", "Elle peut répondre ou partir librement, sans se sentir en danger.")
            ok("Vous avez échangé un regard ou un sourire", "Elle t'a déjà vu{e} : ton approche est moins surprenante.")
            depends("Elle attend (un bus, une file)", "Elle ne peut pas partir. Si tu parles, reste très léger et arrête au premier signe de gêne.")
            bad("Elle a des écouteurs, marche vite, téléphone", "Elle a montré qu'elle ne veut pas être dérangée.")
            bad("Le soir, dans une rue vide", "Même gentil, tu peux lui faire peur. Abstiens-toi.")
            h("Comment faire, étape par étape")
            bullets(
                "Approche-toi de face ou de côté, jamais par derrière.",
                "Arrête-toi à un grand pas de distance, mains visibles.",
                "Dis bonjour, souris, et dis pourquoi tu viens en une phrase.",
                "Laisse-la répondre. Observe ses premières secondes de réaction.",
            )
            say(
                "Bonjour ! Excusez-moi de vous déranger. Je vous ai trouvée très élégante, et je me suis dit que je m'en voudrais de ne pas venir vous le dire.",
                "Je m'appelle [prénom]. Vous avez un moment pour un café, ou vous êtes pressée ?",
            )
            h("Lire les premières secondes")
            bullets(
                "Elle sourit, s'arrête, te regarde, répond avec une question : tu peux continuer un peu.",
                "Elle continue de marcher, répond « merci » sans s'arrêter, regarde ailleurs : c'est non.",
                "Elle a l'air surprise ou crispée : rassure-la par ta sortie, tout de suite.",
            )
            h("Partir avec élégance")
            say("Je vous laisse, bonne journée !")
            p("Au moindre doute, tu pars. Sans soupir, sans revenir, sans la suivre. Ce départ est la partie la plus importante de l'approche : c'est lui qui prouve que tu es quelqu'un de bien.")
            tip("Pas besoin de « phrase d'accroche » : les études montrent que les phrases drôles ou toutes faites sont les moins bien reçues. Une question simple ou une phrase honnête marche mieux.")
            warn("Ne suis jamais une femme, même pour « finir la conversation ». Et les remarques sur le physique, sifflets ou insistances dans l'espace public sont punis par la loi (outrage sexiste et sexuel).")
            sources("accroche")
        },

        article("soiree", "En soirée ou dans un bar", "Un lieu fait pour se rencontrer, avec ses propres codes.") {
            p("En soirée, parler à des inconnus est normal et attendu. C'est donc plus facile que dans la rue. L'astuce : socialiser avec tout le monde, pas seulement avec la personne qui te plaît.")
            h("Les étapes")
            bullets(
                "Parle d'abord à plusieurs personnes, pour te chauffer et te montrer sociable.",
                "Rejoins un groupe en te présentant : « Salut, je peux me joindre à vous ? »",
                "Intéresse-toi au groupe, puis pose une question à elle.",
                "Si elle te répond avec plaisir et prolonge, tu peux lui parler un peu plus à part.",
            )
            say(
                "Salut ! Vous vous connaissez d'où, tous ?",
                "Tu connais [hôte] depuis longtemps ?",
                "J'aime bien ce que tu disais tout à l'heure sur [sujet].",
            )
            h("Ce qu'en pensent les gens")
            ok("Proposer un verre", "« Je vais me chercher à boire, je te ramène quelque chose ? » C'est une attention, pas une obligation pour elle.")
            depends("Danser avec elle", "Propose-le avec des mots (« On danse ? »), et garde une distance confortable. Elle doit pouvoir arrêter quand elle veut.")
            bad("Insister pour lui payer à boire ou la faire boire", "Ça met mal à l'aise, et l'alcool brouille le consentement.")
            bad("La coincer dans un coin, l'isoler du groupe", "Elle doit toujours pouvoir rejoindre ses amis.")
            tip("Si le bruit et la foule t'épuisent, fais des pauses dehors. Une conversation dans un coin plus calme est aussi plus facile pour toi.")
        },

        article("activite", "Dans une activité commune", "Club, cours, association : le cadre idéal pour faire connaissance sans pression.") {
            p("Une activité partagée (cours de danse, club de jeux, chorale, randonnée, bénévolat) est souvent le meilleur cadre pour les personnes autistes : il y a un sujet tout trouvé, on se revoit régulièrement, et on se découvre petit à petit.")
            h("Pourquoi ça marche")
            bullets(
                "Le sujet de conversation est évident : l'activité elle-même.",
                "On se revoit chaque semaine : pas besoin de tout réussir du premier coup.",
                "Elle te voit dans un contexte où tu es à l'aise, et passionné{e}.",
            )
            h("Comment faire")
            say(
                "Tu fais ça depuis longtemps ?",
                "Tu as compris l'exercice de tout à l'heure ? Moi j'ai galéré.",
                "On est quelques-uns à aller boire un verre après, tu viens ?",
            )
            p("Laisse l'amitié se construire quelques semaines, puis observe les signes. S'ils sont là, propose un moment à deux (voir la fiche « Une femme à qui tu plais »).")
            h("Prudence")
            depends("Tenter sa chance avec quelqu'un que tu vas revoir chaque semaine", "Si c'est non, il faudra continuer à se croiser. Fais-le seulement après plusieurs signes clairs, et reste parfaitement normal{e} ensuite.")
            bad("S'inscrire à une activité uniquement pour draguer", "Ça se voit vite, et ça peut mettre mal à l'aise tout le groupe.")
        },

        article("travail", "Au travail ou en études", "Possible, mais avec beaucoup de prudence.") {
            p("Beaucoup de couples se sont rencontrés au travail. Mais c'est aussi le lieu où un malentendu a les conséquences les plus lourdes : vous allez continuer à vous voir, et il peut y avoir des relations de pouvoir.")
            h("Les règles")
            bad("Draguer quelqu'un qui dépend de toi (stagiaire, subordonnée, élève)", "Elle ne peut pas dire non librement. C'est à proscrire totalement.")
            bad("Insister ou faire des remarques sur son physique", "Au travail, ça peut relever du harcèlement sexuel, avec des sanctions sérieuses.")
            depends("Proposer un verre à une collègue de même niveau", "Une seule fois, hors du travail, avec une porte de sortie. Si c'est non, ça reste non, et tu ne changes pas d'attitude.")
            ok("Laisser une relation amicale se construire d'abord", "Déjeuners en groupe, pauses café : vous apprenez à vous connaître sans enjeu.")
            say("Ça te dirait d'aller boire un verre après le travail un de ces soirs ? Et si tu n'as pas envie, aucun souci, vraiment.")
            tip("Pas de proposition par la messagerie professionnelle, ni pendant une réunion. Et attends plusieurs signes clairs avant de tenter quoi que ce soit.")
        },

        article("applis", "Sur les applis de rencontre", "Un profil qui te ressemble, des messages qui mènent à un rendez-vous.") {
            p("Les applis ont un avantage pour les personnes autistes : tout le monde est là pour la même raison. Plus besoin de deviner si elle cherche quelqu'un. L'inconvénient : beaucoup de messages restent sans réponse, et ce n'est pas personnel.")
            h("Le profil")
            bullets(
                "Des photos récentes, nettes, où on voit ton visage, avec un sourire. Une photo en pleine activité.",
                "Un texte court qui parle de tes passions, avec une pointe d'humour.",
                "Dis ce que tu cherches (une relation sérieuse, des rencontres…). C'est honnête et ça filtre.",
            )
            h("Le premier message")
            p("Évite « Salut ça va ? » : il ne donne rien à quoi répondre. Rebondis sur un détail de son profil, avec une question.")
            say(
                "Ta photo au sommet de la montagne m'intrigue, c'était où ?",
                "Tu cites [livre] dans ton profil : c'est ton préféré ? Moi j'ai adoré [autre livre].",
            )
            h("Passer au rendez-vous")
            p("Après quelques échanges agréables (souvent une à deux semaines), propose de se voir. Les conversations trop longues par écrit finissent souvent par s'éteindre.")
            say("J'aime bien parler avec toi. Ça te dirait qu'on continue autour d'un café, samedi ?")
            h("Ce qu'en pensent les gens")
            ok("Ne pas répondre à quelqu'un qui ne t'intéresse pas", "C'est la norme sur les applis. Inversement, ne prends pas les silences pour toi.")
            bad("Envoyer des messages sexuels ou des photos intimes non demandées", "C'est vécu comme une agression, et c'est puni par la loi.")
            bad("Insulter ou harceler après un refus ou un silence", "Tu peux être signalé et banni, et c'est punissable.")
            warn("Pour un premier rendez-vous, choisissez un lieu public. Elle peut vouloir prévenir une amie : c'est normal, ne le prends pas mal.")
            tip("Tout un espace est dédié aux applis dans Séduction › Applis de rencontre : 9 fiches, des mises en situation, et un outil pour relire tes messages avant de les envoyer.")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
