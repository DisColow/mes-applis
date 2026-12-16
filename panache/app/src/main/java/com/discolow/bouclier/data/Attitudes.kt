package com.discolow.bouclier.data

/**
 * « Mes attitudes » : au quotidien, les attitudes qui ne te poseront pas de problème, et la bonne manière
 * de les adopter. Pas de droit légal ici : ce qui est accepté par les gens, selon les usages courants en France.
 */
object Attitudes {
    val all = listOf(
        article("maniere", "La manière compte plus que l'attitude", "Presque tout est accepté si c'est fait de la bonne façon. Quatre règles qui marchent partout.") {
            p("Partir tôt d'une soirée, refuser une invitation, ne pas faire la bise, rester silencieux : la plupart des attitudes ne posent aucun problème en elles-mêmes. Ce que les gens jugent, c'est la manière. La même attitude peut passer pour de la grossièreté ou pour quelque chose de tout à fait normal.")
            h("Les quatre règles")
            bullets(
                "Annoncer plutôt que disparaître : une petite phrase avant de partir, de refuser ou de t'isoler.",
                "Court et poli : « bonjour », « merci », « bonne soirée » font passer presque tout.",
                "Pas de longue justification : une raison courte suffit, et parfois aucune.",
                "Un ton neutre ou doux, pas sec : le même « non » sonne très différemment.",
            )
            h("Exemple : partir tôt d'une soirée")
            bad("Partir sans rien dire", "Les gens peuvent croire que tu es fâché{e} ou que tu t'ennuies avec eux.", "Va voir la personne qui invite, même dix secondes.")
            depends("« Je suis épuisé{e}, il y a trop de bruit, je n'en peux plus de ces gens… »", "C'est honnête, mais trop long, et « ces gens » peut vexer.", "Garde seulement une raison courte, sans critique.")
            ok("« Merci pour la soirée, je vais y aller. Bonne fin de soirée ! »", "Court, poli, annoncé : personne ne peut te le reprocher.")
            tip("Quand tu hésites sur la manière, imagine qu'on te le fait à toi : préférerais-tu qu'on te prévienne ? Qu'on te dise merci ? Souvent, la réponse donne la bonne manière.")
        },

        article("etre-soi", "Être toi-même", "Calme, direct, peu souriant, passionné : ce que tu as le droit d'être, sans faire semblant.") {
            p("Tu n'as pas à te transformer pour être accepté{e}. Beaucoup de traits fréquents chez les personnes autistes sont tout à fait acceptés, à condition de donner aux autres quelques repères pour les comprendre.")
            ok("Être calme, parler peu en groupe", "Beaucoup de gens sont discrets. Personne n'est obligé de remplir les silences.", "Montre que tu écoutes : un hochement de tête, une question de temps en temps.")
            ok("Ne pas sourire tout le temps", "Un visage neutre n'est pas un visage fâché, surtout quand les gens te connaissent.", "Si on te demande si ça va : « Oui, je suis juste concentré{e}. C'est ma tête normale ! »")
            ok("Ne pas regarder dans les yeux", "Ce n'est pas obligatoire. Regarder le visage, la bouche ou un point entre les yeux suffit.", "Si on te le fait remarquer : « Je t'écoute mieux quand je ne te regarde pas dans les yeux. »")
            ok("Être direct{e}, dire les choses clairement", "Beaucoup de gens apprécient qu'on dise les choses clairement.", "Ajoute un adoucisseur : « Pour être honnête… », « Si je peux me permettre… »")
            ok("Avoir une passion et en parler", "C'est souvent ce qui rend une personne intéressante.", "Deux ou trois phrases, puis une question à l'autre : « Et toi, tu as une passion ? »")
            depends("Faire un long exposé sur ta passion", "L'autre peut décrocher sans oser t'interrompre.", "Regarde ses signes : s'il répond par des « ah » courts, change de sujet ou demande-lui son avis.")
            ok("Avoir des routines, aimer savoir à l'avance", "C'est une façon d'être organisé{e}, pas un caprice.", "Demande simplement : « Tu peux me dire le programme ? J'aime bien savoir à l'avance. »")
            ok("Dire que tu ne comprends pas un sous-entendu", "C'est mieux que de deviner faux. Les gens réexpliquent volontiers.", "« Je ne suis pas sûr{e} de comprendre : tu veux dire quoi exactement ? »")
            ok("Dire, ou ne pas dire, que tu es autiste", "C'est ton choix, à toi seul{e}. Les études montrent que les gens jugent souvent mieux une personne autiste quand ils savent.", "Une phrase simple suffit : « Je suis autiste : je suis direct{e}, et j'ai parfois besoin de calme. »")
            sources("double-empathie", "camouflage", "divulgation")
        },

        article("conversation", "Dans une conversation", "Entrer, sortir, changer de sujet, interrompre, corriger : ce qui passe, et comment.") {
            p("Une conversation a des règles que personne n'explique. Voici les plus utiles, avec la manière de faire.")
            h("Ce que tu as le droit de faire")
            ok("Finir une conversation quand tu veux", "Tout le monde le fait. Il faut juste la fermer, pas l'abandonner.", "« Bon, je te laisse. C'était sympa de discuter ! »")
            ok("Changer de sujet", "C'est normal, surtout quand un sujet te met mal à l'aise.", "« Tiens, ça me fait penser… » ou « On parle d'autre chose ? »")
            ok("Dire « je ne sais pas » ou « je n'ai pas d'avis »", "C'est honnête, et ça évite d'inventer.")
            ok("Demander de répéter ou de parler plus lentement", "C'est une demande ordinaire, que tout le monde fait.", "« Pardon, tu peux répéter ? Il y a du bruit. »")
            ok("Ne pas faire de bavardage très long", "Le petit bavardage (météo, week-end) dure souvent deux ou trois échanges, pas plus.", "Une question simple (« Ton week-end s'est bien passé ? »), écoute la réponse, puis tu peux passer à autre chose.")
            h("Ce qui dépend")
            depends("Interrompre quelqu'un", "C'est accepté pour quelque chose d'urgent, ou si tu t'en excuses.", "« Pardon de te couper, juste une seconde… »")
            depends("Corriger une erreur", "Utile si l'erreur compte. Agaçant pour un détail, surtout devant les autres.", "Demande-toi si ça change quelque chose. Si oui : « Je crois que c'est plutôt… », en privé si possible.")
            depends("Poser une question personnelle (âge, salaire, poids, santé, religion)", "Ces sujets sont intimes avec quelqu'un que tu connais peu.", "Attends que la personne en parle d'elle-même.")
            h("Ce qui est mal vu")
            bad("Regarder ton téléphone pendant qu'on te parle", "La personne se sent ignorée.", "Si c'est important : « Pardon, je dois répondre à un message, deux secondes. »")
            bad("Parler longtemps sans laisser de place", "L'autre se sent comme un public, pas comme un interlocuteur.", "Après trois ou quatre phrases, arrête-toi ou pose une question.")
        },

        article("corps", "Ton corps et la distance", "La bise, les câlins, la distance, les mouvements : ce que tu peux refuser ou faire.") {
            p("Le contact physique et la distance ont beaucoup de règles implicites. Bonne nouvelle : tu as le droit de refuser presque tout contact, à condition de le faire gentiment.")
            ok("Ne pas faire la bise", "De plus en plus de gens préfèrent le « bonjour » sans contact. C'est accepté.", "Recule légèrement, souris et dis : « Je ne fais pas la bise, mais bonjour ! » Ou tends la main.")
            ok("Refuser un câlin ou une main sur l'épaule", "Ton corps t'appartient, même en famille.", "« Je préfère qu'on ne me touche pas, mais je suis content{e} de te voir ! »")
            ok("Garder ta distance", "Environ un bras de distance avec quelqu'un que tu connais peu : c'est la norme.", "Si quelqu'un est trop près, fais un petit pas en arrière, naturellement.")
            ok("Bouger les mains, te balancer, jouer avec un objet", "Ces mouvements t'aident à te calmer ou à te concentrer. Les personnes autistes disent qu'ils leur sont utiles.", "Un objet discret (balle, bague, stylo) passe inaperçu en réunion. Si on te pose la question : « Ça m'aide à me concentrer. »")
            depends("Des mouvements très visibles en réunion ou au restaurant", "Les gens peuvent se poser des questions, mais ce n'est pas interdit.", "Choisis un geste plus petit dans ces moments, ou fais une pause dehors.")
            ok("T'habiller pour être à l'aise", "Le confort est accepté, surtout si les tissus te gênent.", "Une tenue propre et adaptée au lieu (plus habillée pour un entretien ou un mariage) suffit.")
            bad("Toucher quelqu'un sans son accord", "Même amical, un contact non souhaité met mal à l'aise.", "Demande, ou attends que l'autre le fasse en premier.")
            bad("Fixer quelqu'un longtemps", "Un regard fixe est lu comme une provocation ou de l'insistance.", "Regarde, puis détourne les yeux quelques secondes, puis reviens.")
            sources("stimming", "regard")
        },

        article("groupe", "En groupe et en soirée", "Refuser, partir tôt, faire une pause, ne pas boire : ce que tu peux faire sans vexer.") {
            p("Les sorties et soirées demandent beaucoup d'énergie, surtout avec le bruit et la foule. Tu as le droit de les vivre à ta façon.")
            ok("Refuser une invitation", "Personne ne peut aller à tout. Un refus poli est normal.", "« Merci de m'avoir invité{e} ! Je ne pourrai pas cette fois, mais pense à moi pour la prochaine. »")
            ok("Partir tôt", "Partir avant la fin est très courant.", "Dis au revoir à la personne qui invite : « Merci pour la soirée, je vais y aller ! »")
            ok("Faire une pause seul{e}", "Tout le monde a besoin de souffler parfois.", "« Je prends l'air cinq minutes. » Puis reviens, ou dis au revoir.")
            ok("Ne pas boire d'alcool", "C'est de plus en plus courant, et ça ne regarde que toi.", "« Non merci, je prends un jus. » Tu n'as pas à donner de raison. Si on insiste : « Non, vraiment, merci. »")
            ok("Ne pas danser", "Beaucoup de gens ne dansent pas.", "« Allez-y, je vous regarde ! », avec le sourire.")
            ok("Porter des bouchons d'oreilles ou un casque anti-bruit", "C'est de plus en plus courant, et ça te permet de rester plus longtemps.", "Si on te pose la question : « Je suis sensible au bruit, ça m'aide à profiter. »")
            depends("Arriver à l'heure pile, ou en avance, chez quelqu'un", "Chez quelqu'un, l'hôte finit souvent de se préparer : arriver en avance le met dans l'embarras.", "Pour un dîner, arrive à l'heure ou jusqu'à 15 minutes après. Au restaurant, au cinéma, au travail : à l'heure.")
            depends("Venir les mains vides chez quelqu'un", "En France, on apporte souvent quelque chose pour un dîner.", "Une petite chose suffit : une boisson, des fleurs, un dessert. Ou demande : « J'apporte quelque chose ? »")
            bad("Rester sur ton téléphone toute la soirée", "Les autres pensent que tu t'ennuies avec eux.", "Une pause téléphone, c'est normal. Si tu es épuisé{e}, mieux vaut partir poliment.")
        },

        article("travail", "Au travail ou en études", "Déjeuner seul, demander des consignes écrites, dire non à une tâche : ce qui passe.") {
            p("Au travail, les règles sont plus strictes qu'entre amis, mais tu as plus de droits que tu ne le crois. La clé : présenter tes besoins comme une façon de mieux travailler.")
            ok("Déjeuner seul{e} de temps en temps", "Beaucoup de gens ont besoin de calme à midi.", "« Je fais une pause au calme aujourd'hui, à demain ! » Et rejoins le groupe de temps en temps.")
            ok("Demander des consignes écrites", "C'est vu comme une preuve de sérieux.", "« Tu peux me l'envoyer par mail ? Je veux être sûr{e} de ne rien oublier. »")
            ok("Demander des précisions sur une consigne floue", "Mieux vaut demander que se tromper.", "« Pour être sûr{e} : tu veux X pour vendredi, c'est bien ça ? »")
            ok("Demander un aménagement", "Un poste plus calme, un casque, des horaires adaptés : c'est possible, surtout avec la reconnaissance de handicap (RQTH), mais pas seulement.", "Présente-le comme un moyen de mieux travailler : « Je suis plus efficace au calme. Est-ce que je pourrais… ? »")
            depends("Refuser une tâche en plus", "Un refus sec passe mal, mais tu peux faire arbitrer.", "« Je peux le faire, mais alors le dossier X attendra. Qu'est-ce qui est prioritaire ? »")
            depends("Ne pas aller aux pots et aux sorties d'équipe", "Ne jamais y aller peut te faire paraître distant{e}.", "Passe dix minutes, salue, puis pars : « Je ne reste pas longtemps, mais je voulais trinquer avec vous. »")
            depends("Dire à ton chef qu'il se trompe", "Devant tout le monde, ça peut l'humilier.", "En privé, avec une question : « Je me demande si on n'a pas oublié X. Tu en penses quoi ? »")
            depends("Tutoyer", "Selon les lieux, on se tutoie ou non.", "Vouvoie au début, et fais comme l'autre. S'il te tutoie, tu peux lui demander : « On se tutoie ? »")
            bad("Répondre aux mails ou messages de façon très sèche", "À l'écrit, un message court sans formule paraît froid ou énervé.", "Ajoute « Bonjour » au début et « Merci » ou « Bonne journée » à la fin.")
        },

        article("proches", "Avec ta famille et tes amis", "Avoir ton rythme, refuser un service, aimer être seul : ce que tes proches peuvent comprendre.") {
            p("Avec tes proches, les attentes sont plus fortes : ils veulent te voir, te parler, compter sur toi. Tu as le droit d'avoir ton rythme, à condition de les rassurer sur ton affection.")
            ok("Aimer passer du temps seul{e}", "Ce n'est pas du rejet : c'est comme ça que tu te ressources.", "Dis-le clairement : « J'ai besoin de temps seul{e} pour recharger. Ça n'a rien à voir avec toi. »")
            ok("Ne pas répondre au téléphone tout de suite", "Tu n'as pas à être disponible à chaque instant.", "Rappelle ou écris dans la journée : « Je n'ai pas pu répondre, je te rappelle ce soir ! »")
            ok("Préférer les messages aux appels", "C'est le cas de beaucoup de gens.", "Explique-le une fois : « Je suis plus à l'aise par écrit, écris-moi, je réponds toujours. »")
            ok("Refuser de rendre un service", "Être proche ne t'oblige pas à dire oui à tout.", "« Cette fois je ne peux pas, désolé{e}. Mais pour X, je peux t'aider. »")
            ok("Écourter une visite ou un repas de famille", "Tu peux venir moins longtemps plutôt que pas du tout.", "Préviens en arrivant : « Je reste jusqu'à 16 heures. » C'est plus facile que de partir sans prévenir.")
            depends("Oublier un anniversaire ou une date importante", "Une fois, c'est pardonné. Souvent, ça peut blesser.", "Mets les dates dans l'agenda de ton téléphone, avec un rappel la veille. Si tu as oublié : « Pardon, j'ai oublié ! Joyeux anniversaire en retard. »")
            depends("Dire franchement qu'un cadeau ne te plaît pas", "L'autre a voulu te faire plaisir : la critique fait mal.", "Remercie pour l'intention : « Merci d'avoir pensé à moi ! » C'est vrai, et c'est gentil.")
            bad("Disparaître des semaines sans nouvelles", "Tes proches peuvent s'inquiéter ou se sentir rejetés.", "Un petit message suffit : « Je suis dans une période où j'ai besoin de calme, mais je pense à toi. »")
        },

        article("dehors", "Dans la rue, les magasins, les transports", "Dire non à un vendeur, demander de l'aide, se plaindre, porter un casque : ce qui passe.") {
            p("Avec des inconnus, les règles sont simples : la politesse de base, et ne pas gêner les autres. Le reste, tu as le droit.")
            ok("Ne pas répondre à un vendeur ou un sondeur dans la rue", "Ils en ont l'habitude.", "« Non merci », sans t'arrêter, avec un petit geste de la main.")
            ok("Refuser de donner de l'argent", "Personne n'est obligé de donner.", "« Désolé{e}, pas aujourd'hui. » Pas besoin de te justifier.")
            ok("Porter un casque ou des écouteurs", "C'est courant partout.", "Enlève-en un quand quelqu'un te parle, ou quand tu paies à une caisse.")
            ok("Demander de l'aide à un vendeur ou un agent", "C'est leur travail, et ils aiment les questions claires.", "« Bonjour, excusez-moi, je cherche X. Vous pouvez m'aider ? »")
            ok("Réclamer quand quelque chose ne va pas", "Une erreur sur l'addition, un produit cassé : tu as le droit de le dire.", "Calmement, sans accuser : « Je crois qu'il y a une erreur sur le ticket. Vous pouvez vérifier ? »")
            depends("Demander à quelqu'un de faire moins de bruit", "C'est possible, mais la personne peut mal le prendre.", "Poliment et avec une question : « Excusez-moi, vous pourriez baisser un peu le son, s'il vous plaît ? » Si elle refuse, change de place.")
            ok("Dire « bonjour » et « merci » au commerçant", "En France, c'est presque obligatoire : sans « bonjour », tu passes pour quelqu'un d'impoli.", "« Bonjour » en entrant ou à la caisse, « merci, bonne journée » en partant.")
            bad("Passer devant dans une file d'attente", "C'est l'une des choses les plus mal vues.", "Si tu es pressé{e} : « Excusez-moi, je n'ai qu'un article, je peux passer ? » La personne peut dire non.")
            bad("Téléphoner en haut-parleur dans les transports", "Ça gêne tout le monde autour.", "Écouteurs, ou parle doucement, ou rappelle plus tard.")
        },

        article("franchise", "Dire la vérité sans blesser", "Tu as le droit d'être honnête. La manière fait la différence entre franchise et méchanceté.") {
            p("Beaucoup de personnes autistes n'aiment pas mentir, même pour être poli. Bonne nouvelle : tu n'as pas à mentir. Il suffit souvent de choisir ce qui est vrai et gentil à la fois, ou de te taire.")
            ok("Donner ton avis quand on te le demande", "Si on te demande, on veut une réponse honnête.", "Commence par un point positif vrai, puis l'amélioration : « J'aime bien les couleurs. La fin est un peu longue, je trouve. »")
            ok("Dire que tu n'es pas d'accord", "Le désaccord est normal, entre adultes.", "« Je ne vois pas les choses comme ça. Pour moi… », sur un ton calme.")
            ok("Te taire plutôt que dire une vérité qui blesse", "Ne pas dire n'est pas mentir.", "S'il n'y a rien de vrai et gentil à dire, un sourire ou « merci » suffit.")
            depends("Les petits mensonges polis (« c'était délicieux »)", "Beaucoup de gens les utilisent. Tu n'y es pas obligé{e}.", "Cherche le vrai : « Merci d'avoir cuisiné, c'est gentil ! », au lieu de « c'était délicieux ».")
            bad("Faire une remarque sur le physique (poids, âge, boutons, cheveux)", "Même vraie, elle blesse presque toujours. Et la personne le sait déjà.", "Ne le dis pas, sauf si c'est un compliment ou une info utile maintenant (« Tu as de la sauce sur la joue »).")
            bad("Critiquer quelque chose qu'on ne t'a pas demandé de juger", "La critique non demandée est vécue comme une attaque.", "Attends qu'on te demande. Ou demande d'abord : « Tu veux mon avis ? »")
        },

        article("emotions", "Montrer ce que tu ressens", "Saturer, pleurer, ne pas montrer ta joie : ce que tu peux exprimer, et comment.") {
            p("Les autres lisent tes émotions sur ton visage. Quand ton visage ne les montre pas, ou trop fort, des malentendus arrivent. La solution : dire avec des mots ce que ton visage ne dit pas.")
            ok("Dire que tu es saturé{e} ou fatigué{e}", "C'est une information, pas une plainte.", "« Je sature un peu, j'ai besoin de calme. Je reviens dans dix minutes. »")
            ok("Pleurer, ou être ému{e}", "Tout le monde pleure parfois. Ce n'est pas une faiblesse.", "Tu peux t'isoler un moment : « Excuse-moi, j'ai besoin d'une minute. »")
            ok("Ne pas montrer ta joie sur ton visage", "Beaucoup de gens sont peu expressifs.", "Dis-la avec des mots : « Ça me fait vraiment plaisir », « J'adore ce cadeau ». Les mots comptent autant qu'un sourire.")
            ok("Partir pour éviter une crise (meltdown ou shutdown)", "C'est une façon de te protéger, et de protéger les autres.", "Prépare ta phrase et dis-la à tes proches à l'avance : « Quand je dis « pause », j'ai besoin de partir au calme. Ce n'est pas contre toi. »")
            depends("Rire ou sourire à un mauvais moment", "Ça arrive, souvent par stress, et ça peut choquer.", "Une courte excuse : « Pardon, je ris quand je suis stressé{e}. Ce n'est pas de la moquerie. »")
            bad("Garder tout pour toi jusqu'à exploser", "Les autres sont surpris, et tu es épuisé{e}.", "Dis les petites choses tôt, calmement : « Ça me dérange un peu quand… »")
            sources("camouflage")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
