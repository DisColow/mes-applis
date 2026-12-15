package com.discolow.bouclier.data

/** Points vérifiés à chaque répétition, côté séduction (ici, sourire est un atout). */
private val WARM = listOf(
    "J'ai souri, un vrai sourire.",
    "J'ai parlé lentement, assez fort pour être entendu{e}.",
    "J'ai regardé « la personne », puis un peu ailleurs, sans fixer.",
    "Je me suis arrêté{e} pour lui laisser la place de répondre.",
)

/** Le parcours de coaching séduction, à suivre dans l'ordre. */
object SeductionCoaching {
    val all = listOf(
        Lesson("s-signes", "Repérer l'intérêt", "Savoir si tu lui plais, sans deviner : compter les signes, puis vérifier.", listOf(
            Step.Explain("Ne pas deviner", "Une femme montre rarement son intérêt par une phrase claire. Elle le montre par son attention : regards, sourires, questions, proximité. Un signe seul ne dit presque rien. Plusieurs signes ensemble disent beaucoup.", listOf(
                "Compte les signes : il en faut au moins trois, différents.",
                "Compare avec son comportement envers les autres.",
                "Dans le doute, vérifie par une petite proposition, sans pression.",
            )),
            Step.Example("Exemple", listOf("— Ah, tu es là aussi ! Tu fais quoi ce week-end ?", "Je vais voir l'expo photo au musée. Tu connais ?", "— Non, mais j'adore la photo ! Tu me raconteras ?", "Ou tu viens avec moi, si tu veux ?", "— Avec plaisir !"), "Elle vient vers lui, pose une question personnelle, montre de l'enthousiasme : trois signes. Il vérifie par une proposition légère, et elle accepte."),
            Step.Quiz("Une serveuse te sourit à chaque fois qu'elle passe à ta table et te demande si tout va bien. Qu'en penses-tu ?", listOf(
                "Elle te drague, c'est évident.",
                "C'est sûrement de la politesse : c'est son travail d'être aimable.",
                "Tu lui demandes son numéro tout de suite.",
            ), 1, "Être souriante et attentive fait partie de son travail : elle l'est avec tout le monde. Ce n'est pas un signe d'intérêt personnel. Et elle ne peut pas facilement refuser un client."),
            Step.Prepare("Ta phrase pour vérifier l'intérêt avec une proposition légère :", listOf("Ça te dirait qu'on prenne un café un de ces jours ?", "Tu veux venir avec moi ?", "On continue cette discussion autour d'un verre ?")),
            Step.Rehearse("Tu discutes avec quelqu'un qui montre plusieurs signes d'intérêt. Tu fais une proposition légère.", WARM),
            Step.Challenge("Cette semaine, observe une conversation (au travail, entre amis, dans une série) et compte les signes d'intérêt entre deux personnes.", "L'observation sans enjeu entraîne ton regard. Tu peux noter les signes que tu remarques."),
        )),

        Lesson("s-engager", "Engager la conversation", "Oser dire bonjour, et préparer ta sortie avant même d'y aller.", listOf(
            Step.Explain("Une phrase simple suffit", "Pas besoin d'une phrase d'accroche géniale. Une question sur ce qui vous entoure, ou une phrase honnête, fait très bien l'affaire. Le plus important, c'est de lui laisser une sortie facile.", listOf(
                "Une remarque ou une question sur le contexte (le lieu, l'événement, un objet).",
                "Prépare ta phrase de sortie avant d'y aller : « Je vous laisse, bonne journée ! »",
                "Les deux premières minutes : sois court, léger, et observe sa réaction.",
            )),
            Step.Example("Exemple", listOf("Il a l'air bien, ce livre. Vous le conseillez ?", "— Oui, il est génial ! C'est une enquête au Japon.", "J'adore le Japon. Vous y êtes déjà allée ?", "— Oui, l'an dernier !"), "Une question sur le contexte, puis un rebond sur sa réponse. Elle répond longuement et sourit : la conversation est lancée."),
            Step.Quiz("Tu lui demandes ce qu'elle lit. Elle répond « Un roman » sans lever les yeux. Que fais-tu ?", listOf(
                "Tu poses d'autres questions pour la faire parler.",
                "Tu souris : « Bonne lecture ! », et tu la laisses tranquille.",
                "Tu lui demandes pourquoi elle ne te regarde pas.",
            ), 1, "Une réponse courte sans regard est un signe clair : elle veut être tranquille. Partir avec le sourire laisse une bonne impression, et c'est respectueux."),
            Step.Prepare("Choisis ta phrase pour engager la conversation :", listOf("Il a l'air bien, ce livre. Vous le conseillez ?", "Vous savez si c'est bien, ici ?", "Bonjour ! Je peux me joindre à vous ?")),
            Step.Rehearse("Tu t'approches de quelqu'un dans un café ou une soirée pour lui dire bonjour.", WARM),
            Step.Challenge("Cette semaine, engage une petite conversation avec un inconnu (un vendeur, un voisin, quelqu'un dans une file), sans aucun enjeu de séduction.", "Le but est d'habituer ta voix et ton corps à engager une conversation. Ça marche avec tout le monde."),
        )),

        Lesson("s-compliment", "Faire un compliment", "Un compliment sincère et précis, qui fait plaisir sans mettre mal à l'aise.", listOf(
            Step.Explain("Ce qui touche", "Un bon compliment parle d'un choix qu'elle a fait ou de sa personnalité, pas de son corps. Il est précis, sincère, et tu le dis une seule fois, sans attendre de retour.", listOf(
                "Choisis : son style, sa façon de raconter, son rire, ses idées.",
                "Sois précis : « Ton rire est communicatif » plutôt que « T'es trop belle ».",
                "Dis-le, souris, et continue la conversation.",
            )),
            Step.Example("Exemple", listOf("J'aime beaucoup ta façon de raconter les choses, on s'y croirait.", "— Oh, merci ! C'est gentil.", "Et du coup, il s'est passé quoi, après ?"), "Un compliment sur sa façon d'être, puis il relance tout de suite la conversation : pas de pression, juste un moment agréable."),
            Step.Quiz("Lequel de ces compliments a le plus de chances de faire plaisir à une femme que tu viens de rencontrer ?", listOf(
                "« Tu as un corps de rêve. »",
                "« Tu as vraiment beaucoup de style. »",
                "« Tu es jolie, pour une fille qui porte des lunettes. »",
            ), 1, "Le corps, c'est trop intime pour une première rencontre. Le compliment mélangé à une critique fait mal. Le style, c'est un choix qu'elle a fait : ça la touche sans la gêner."),
            Step.Prepare("Prépare ton compliment :", listOf("J'aime beaucoup ta façon de raconter les choses.", "Tu as vraiment beaucoup de style.", "Ton rire est communicatif.", "Je passe un très bon moment avec toi.")),
            Step.Rehearse("Vous discutez agréablement depuis un moment. Tu lui fais un compliment.", WARM),
            Step.Challenge("Cette semaine, fais un compliment sincère et précis à trois personnes de ton entourage (collègue, ami, famille) sur un choix ou une qualité.", "Exemple : « J'aime bien comment tu as présenté ton projet. » Observe comme ça fait plaisir."),
        )),

        Lesson("s-flirter", "Flirter (un peu)", "Reconnaître une taquinerie gentille et y répondre sur le même ton.", listOf(
            Step.Explain("Le jeu du flirt", "Flirter, c'est taquiner gentiment pour montrer qu'on s'apprécie. Si elle te taquine avec un sourire, ce n'est pas une critique : c'est une invitation à jouer. La bonne réponse est légère, souriante, un peu exagérée.", listOf(
                "Taquinerie de flirt : sourire, ton doux, vous êtes à deux, elle reste près de toi.",
                "Réponds en exagérant avec humour, ou en avouant avec le sourire.",
                "Si tu n'es pas à l'aise avec le jeu, la sincérité marche aussi.",
            )),
            Step.Example("Exemple", listOf("— Tu es toujours aussi ponctuel ? C'est presque inquiétant.", "J'ai mis trois réveils. Je ne voulais pas rater ça.", "— Ah oui ? Tu tenais tant que ça à me voir ?", "Je suis démasqué{e}."), "Elle taquine sa ponctualité. Il répond par l'exagération (trois réveils), puis avoue avec humour. Le jeu est réciproque et léger."),
            Step.Quiz("Pendant un rendez-vous, elle dit en souriant : « T'es un vrai intello, toi ! » Que réponds-tu ?", listOf(
                "« Non, pas du tout, pourquoi tu dis ça ? » (vexé{e})",
                "« Démasqué{e}. Attends de voir ma collection de dictionnaires. »",
                "« Toi par contre, t'as pas l'air d'avoir lu beaucoup de livres. »",
            ), 1, "Avec un sourire, c'est une taquinerie, pas une attaque. Se vexer casse le jeu, renvoyer une pique vexante le rend blessant. Exagérer avec humour, c'est jouer avec elle."),
            Step.Prepare("Prépare une réponse légère à une taquinerie :", listOf("Je suis démasqué{e}.", "Tu dis ça parce que tu ne m'as pas encore vu{e} danser.", "Attention, je vais finir par croire que tu me taquines.")),
            Step.Rehearse("Elle te taquine gentiment en souriant. Tu réponds sur le même ton.", WARM),
            Step.Challenge("Cette semaine, repère une taquinerie gentille autour de toi (entre amis, en famille, dans une série) et imagine une réponse légère.", "Tu peux aussi essayer de répondre sur le ton du jeu à une taquinerie d'un ami."),
        )),

        Lesson("s-proposer", "Proposer de se revoir", "Demander un numéro ou un rendez-vous, clairement, en lui laissant le choix.", listOf(
            Step.Explain("Une proposition précise", "« On se voit un de ces jours ? » est flou et facile à esquiver. Une proposition précise (quoi, quand) montre de l'assurance et l'aide à répondre. Et une porte de sortie la met à l'aise.", listOf(
                "Propose une activité et un moment : « un café samedi après-midi ».",
                "Ajoute, si tu veux : « Et si tu n'as pas envie, aucun souci. »",
                "Puis tais-toi et attends sa réponse.",
            )),
            Step.Example("Exemple", listOf("J'ai bien aimé discuter avec toi. Ça te dirait d'aller boire un café samedi ?", "— Samedi je ne peux pas, mais dimanche oui !", "Parfait, dimanche alors. Je peux avoir ton numéro ?", "— Bien sûr."), "Une proposition précise. Elle propose une autre date : c'est un vrai oui. Il demande alors son numéro, simplement."),
            Step.Quiz("Tu lui proposes un verre. Elle répond : « Ah… je ne sais pas trop, on verra. » Que fais-tu ?", listOf(
                "Tu insistes : « Allez, juste un verre, ça ne t'engage à rien ! »",
                "« D'accord, pas de souci. Si tu as envie, fais-moi signe ! »",
                "Tu lui demandes pourquoi elle hésite.",
            ), 1, "« On verra », sans autre proposition, est souvent un non poli. Lui laisser l'initiative respecte sa réponse et te laisse une bonne image. Insister ou demander pourquoi la met mal à l'aise."),
            Step.Prepare("Ta proposition de rendez-vous :", listOf("Ça te dirait d'aller boire un café samedi ?", "J'ai bien aimé discuter avec toi. Je peux te demander ton numéro ?", "Ça me ferait plaisir de te revoir. Et si ce n'est pas ton cas, aucun problème.")),
            Step.Rehearse("La conversation s'est bien passée. Tu lui proposes de vous revoir.", WARM),
            Step.Challenge("Cette semaine, propose une sortie précise à un ami (jour, heure, activité) au lieu d'un « on se voit bientôt ».", "C'est le même geste, sans enjeu : s'habituer à faire des propositions claires."),
        )),

        Lesson("s-non", "Recevoir un non", "Accepter un refus avec élégance, et le reconnaître même quand il n'est pas dit.", listOf(
            Step.Explain("Le non, avec panache", "Un refus fait partie du jeu : tout le monde en reçoit. Ce qui compte, c'est la façon de le recevoir. Un non accepté avec le sourire laisse une excellente image, et protège ta confiance.", listOf(
                "« D'accord, merci de me l'avoir dit. » Puis tu passes à autre chose.",
                "Pas de « pourquoi ? », pas de négociation, pas de relance plus tard.",
                "Un refus porte sur une proposition, pas sur ta valeur.",
            )),
            Step.Example("Exemple", listOf("Ça te dirait qu'on se revoie ?", "— C'est gentil, mais j'ai quelqu'un.", "D'accord, merci de me le dire. J'ai passé un bon moment en tout cas !", "— Moi aussi. Bonne soirée !"), "Il accepte tout de suite, sans insister, et termine sur une note positive. Tout le monde garde la face."),
            Step.Quiz("Tu lui as écrit pour proposer un verre. Elle n'a pas répondu depuis quatre jours. Que fais-tu ?", listOf(
                "Tu lui écris tous les jours jusqu'à ce qu'elle réponde.",
                "Tu envoies une seule relance légère, puis plus rien si elle ne répond pas.",
                "Tu lui écris qu'elle est impolie de ne pas répondre.",
            ), 1, "Une seule relance montre de l'intérêt. Plusieurs, c'est de l'insistance. Le reproche fait fuir. Si elle ne répond toujours pas, c'est une réponse."),
            Step.Prepare("Ta phrase pour accepter un refus :", listOf("D'accord, merci de me l'avoir dit. Bonne soirée !", "Pas de souci ! J'ai passé un bon moment.", "D'accord. Merci d'être honnête.")),
            Step.Rehearse("Tu viens de proposer un rendez-vous, et elle refuse poliment.", WARM),
            Step.Challenge("Cette semaine, quand quelqu'un te dit non à une petite demande, réponds « D'accord, pas de souci » avec le sourire, et passe à autre chose.", "S'entraîner à accepter les petits non rend les grands beaucoup moins durs."),
        )),

        Lesson("s-inconnue", "Aborder une inconnue", "Choisir le bon moment, la rassurer, lire ses premières secondes, et partir avec élégance.", listOf(
            Step.Explain("La rassurer avant tout", "Une inconnue ne sait rien de toi : elle doit se méfier. Ton approche doit donc la rassurer. Choisis un moment où elle peut facilement dire non et partir, sois bref et honnête, et pars au moindre signe de gêne.", listOf(
                "Oui : en journée, dans un lieu fréquenté, elle n'est pas pressée.",
                "Non : écouteurs, pas rapide, téléphone, soir dans une rue vide.",
                "De face, à un grand pas, mains visibles, et une phrase honnête.",
            )),
            Step.Example("Exemple", listOf("Bonjour ! Excusez-moi, je vous ai trouvée très élégante et je m'en serais voulu de ne pas venir vous le dire.", "— Oh… merci !", "Je m'appelle [prénom]. Vous avez un moment pour un café, ou vous êtes pressée ?", "— Là je suis pressée, désolée.", "Pas de souci, je vous laisse. Bonne journée !"), "Une approche honnête, une proposition claire, et un départ immédiat et souriant quand elle refuse. Elle repart avec un bon souvenir."),
            Step.Quiz("Une femme marche vite, avec des écouteurs. Elle te plaît beaucoup. Que fais-tu ?", listOf(
                "Tu la rattrapes et tu lui tapes sur l'épaule.",
                "Tu la laisses passer : elle n'a pas l'air disponible.",
                "Tu la suis jusqu'à ce qu'elle s'arrête.",
            ), 1, "Les écouteurs et le pas rapide disent « je ne veux pas être dérangée ». La toucher ou la suivre ferait peur. La laisser passer, c'est respecter ce qu'elle montre."),
            Step.Prepare("Ta phrase d'approche, et ta phrase de sortie :", listOf("Bonjour ! Je vous ai trouvée très élégante, je voulais vous le dire.", "Je m'appelle [prénom]. Vous avez un moment pour un café ?", "Je vous laisse, bonne journée !")),
            Step.Rehearse("Tu abordes une femme qui se promène tranquillement, puis tu prends congé.", WARM),
            Step.Challenge("Cette semaine, dans un lieu fréquenté, demande ton chemin ou un conseil à un inconnu, puis prends congé avec ta phrase de sortie.", "C'est la même mécanique sans enjeu : aborder, observer, partir avec élégance."),
        )),

        Lesson("s-rdv", "Le premier rendez-vous", "Écouter, partager, et savoir à la fin si c'est réciproque, sans deviner.", listOf(
            Step.Explain("Un échange, pas un examen", "Le premier rendez-vous sert à voir si vous vous plaisez, pas à être parfait. L'essentiel : écouter vraiment, partager un peu de toi, et dire clairement à la fin ce que tu ressens.", listOf(
                "Question ouverte, écoute, rebond sur sa réponse.",
                "Moitié elle, moitié toi : partage aussi tes passions.",
                "À la fin : « J'aimerais bien te revoir, et toi ? »",
            )),
            Step.Example("Exemple", listOf("Je t'avoue que je suis un peu stressé{e}.", "— Moi aussi, un peu !", "Ah, tant mieux, on est deux. Alors, qu'est-ce qui te plaît le plus dans ton travail ?", "— Les enfants. Je suis prof de musique.", "De musique ! Tu joues de quoi ?"), "Il avoue son stress (ce qui détend), pose une question ouverte, puis rebondit sur un mot de la réponse."),
            Step.Quiz("Tu parles de ta passion depuis vingt minutes. Elle répond « ah oui » et regarde ailleurs. Que fais-tu ?", listOf(
                "Tu continues : c'est passionnant, elle va finir par aimer.",
                "« Je te saoule avec ça, non ? Et toi, c'est quoi ton truc ? »",
                "Tu te tais et tu attends qu'elle parle.",
            ), 1, "« Ah oui » et le regard ailleurs montrent qu'elle décroche. Le reconnaître avec humour et lui passer la parole relance l'échange."),
            Step.Prepare("Ta phrase de fin de rendez-vous :", listOf("J'ai passé un très bon moment. J'aimerais bien te revoir, et toi ?", "Merci pour ce moment. Ça te dirait qu'on remette ça ?")),
            Step.Rehearse("Le rendez-vous se termine. Tu dis ce que tu as ressenti et tu lui demandes si elle veut te revoir.", WARM),
            Step.Challenge("Prépare trois questions ouvertes et deux petites histoires sur toi, et écris-les dans « Mes phrases » pour ton prochain rendez-vous.", "Avoir quelques sujets prêts enlève beaucoup de stress. Tu ne les utiliseras peut-être pas tous."),
        )),

        Lesson("s-geste", "Demander avant un geste", "Vérifier qu'elle en a envie aussi : demander, c'est permis et apprécié.", listOf(
            Step.Explain("Le consentement, simplement", "Avant de lui prendre la main ou de l'embrasser, il faut être sûr qu'elle en a envie. Comme les signaux sont difficiles à lire, le plus simple est de demander, doucement. Et au moindre doute ou recul, tu t'arrêtes.", listOf(
                "Plusieurs signes : elle se rapproche, te touche, te regarde longtemps.",
                "Puis demande : « J'ai envie de t'embrasser. Tu en as envie aussi ? »",
                "Hésitation, recul, rire gêné : c'est non. « Pas de souci. »",
            )),
            Step.Example("Exemple", listOf("J'ai très envie de t'embrasser. Tu en as envie aussi ?", "— Hmm… pas encore, je crois. Je préfère qu'on prenne notre temps.", "D'accord, pas de souci. On prend notre temps.", "— Merci. C'est rare, quelqu'un qui demande."), "Il demande, elle n'est pas prête : il accepte tout de suite, sans pression. Elle se sent en confiance, ce qui compte bien plus pour la suite."),
            Step.Quiz("Tu t'approches pour l'embrasser. Elle tourne légèrement la tête et rit un peu. Que fais-tu ?", listOf(
                "Tu essaies encore : elle est sûrement timide.",
                "Tu t'arrêtes, tu souris : « Pas de souci. » Et la soirée continue normalement.",
                "Tu lui demandes pourquoi elle ne veut pas.",
            ), 1, "Tourner la tête et rire de gêne, c'est un non. On s'arrête tout de suite, sans demander de justification et sans bouder."),
            Step.Prepare("Ta phrase pour demander :", listOf("J'ai envie de t'embrasser. Tu en as envie aussi ?", "Ça te va, si je te prends la main ?", "D'accord, pas de souci.")),
            Step.Rehearse("Le moment est agréable, elle est proche de toi. Tu lui demandes si elle en a envie aussi.", listOf(
                "J'ai parlé doucement, sans brusquer.",
                "Je n'ai pas avancé pendant que j'attendais sa réponse.",
                "J'étais prêt{e} à entendre non, et à dire « pas de souci ».",
                "Je me suis arrêté{e} après la question.",
            )),
            Step.Challenge("Relis la fiche « Le consentement, concrètement » et choisis la phrase avec laquelle tu es le plus à l'aise pour demander.", "Avoir une phrase prête rend le moment plus simple et plus naturel."),
        )),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

/** Mises en situation séduction : ni trop en retrait, ni trop insistant, juste. */
object FlirtTraining {
    val all = listOf(
        Scenario("s-sourire", "Dans un café", "Une femme à la table voisine croise ton regard et te sourit, deux fois.", listOf(
            Answer("Tu baisses les yeux et tu fais semblant de lire.", Style.PASSIVE, "Elle t'a envoyé un petit signal : l'ignorer peut lui faire croire que tu n'es pas intéressé{e}."),
            Answer("Tu lui souris en retour, puis, si elle te regarde encore, tu vas lui dire bonjour.", Style.ASSERTIVE, "Tu réponds à son signal et tu vérifies par un nouvel échange de regards avant d'y aller. C'est réciproque et respectueux."),
            Answer("Tu t'assois à sa table sans demander.", Style.AGGRESSIVE, "S'installer sans y être invité{e} est intrusif : deux sourires ne sont pas une invitation à s'asseoir."),
        )),
        Scenario("s-livre", "Dans un parc", "Une femme lit sur un banc, tranquillement, en journée. Elle te plaît et vous avez échangé un regard.", listOf(
            Answer("Tu t'approches : « Bonjour ! Il a l'air bien, ce livre. Vous le conseillez ? »", Style.ASSERTIVE, "Une question légère sur le contexte, dans un lieu calme et fréquenté. Elle peut répondre ou non, librement."),
            Answer("Tu t'assois à côté d'elle et tu lis par-dessus son épaule.", Style.AGGRESSIVE, "C'est envahissant : elle se sentira observée, pas abordée."),
            Answer("Tu passes devant elle dix fois en espérant qu'elle te parle.", Style.PASSIVE, "Elle ne comprendra pas, ou ça peut même l'inquiéter. Mieux vaut oser une phrase simple."),
        )),
        Scenario("s-presse", "Dans la rue", "Tu abordes une femme qui marche. Elle répond « Merci » sans s'arrêter et accélère.", listOf(
            Answer("Tu marches à côté d'elle pour continuer la conversation.", Style.AGGRESSIVE, "La suivre fait peur, même sans mauvaise intention. Elle t'a répondu : c'est non."),
            Answer("Tu t'arrêtes : « Bonne journée ! », et tu la laisses partir.", Style.ASSERTIVE, "Tu respectes son signal immédiatement. C'est exactement ce qu'il fallait faire."),
            Answer("Tu t'excuses longuement d'avoir osé lui parler.", Style.PASSIVE, "Inutile de t'excuser autant : tu as été poli{e}. Une phrase de sortie suffit."),
        )),
        Scenario("s-numero", "En soirée", "Tu as discuté une demi-heure avec une femme. Elle rit, pose des questions, reste près de toi. La soirée se termine.", listOf(
            Answer("Tu dis au revoir sans rien proposer, en espérant la recroiser.", Style.PASSIVE, "Les signes étaient nombreux : sans proposition, l'occasion risque de passer."),
            Answer("« J'ai adoré discuter avec toi. Je peux te demander ton numéro ? »", Style.ASSERTIVE, "Clair, sincère, avec une vraie question : elle peut dire oui ou non librement."),
            Answer("Tu lui prends son téléphone pour y entrer ton numéro.", Style.AGGRESSIVE, "Prendre son téléphone est intrusif, même en souriant. Demande, et laisse-la choisir."),
        )),
        Scenario("s-onverra", "Par message", "Tu lui proposes un café samedi. Elle répond : « Ah je sais pas trop, on verra ! »", listOf(
            Answer("« Pas de souci ! Si tu as envie, fais-moi signe. »", Style.ASSERTIVE, "« On verra » sans contre-proposition est souvent un non poli. Tu lui laisses l'initiative, avec légèreté."),
            Answer("« Allez, dis oui ! Samedi ou dimanche ? Je ne lâcherai pas ! »", Style.AGGRESSIVE, "Insister sur un « on verra », même avec humour, met la pression."),
            Answer("Tu ne réponds rien et tu supprimes son numéro, vexé{e}.", Style.PASSIVE, "Tu n'as pas à te vexer : elle a répondu poliment. Une réponse légère garde la porte ouverte."),
        )),
        Scenario("s-copine", "Entre amis", "Une amie de longue date est souvent avec toi, te pose beaucoup de questions et te touche le bras en riant. Tu as des sentiments pour elle.", listOf(
            Answer("Tu ne dis jamais rien, de peur de gâcher l'amitié.", Style.PASSIVE, "Les signes sont là. Te taire pour toujours peut te peser, et tu ne sauras jamais."),
            Answer("Tu lui proposes un moment à deux, puis tu lui dis simplement qu'elle te plaît, en lui laissant une porte de sortie.", Style.ASSERTIVE, "Tu vérifies d'abord, puis tu es honnête, sans pression. Si c'est non, l'amitié peut rester."),
            Answer("Tu l'embrasses par surprise pour voir sa réaction.", Style.AGGRESSIVE, "Un baiser sans accord n'est pas une façon de vérifier : c'est imposer un geste."),
        )),
        Scenario("s-taquine", "Au rendez-vous", "Elle dit en souriant : « T'es vraiment à fond dans ta passion, toi ! »", listOf(
            Answer("« Coupable. Et encore, tu n'as pas vu ma bibliothèque. Et toi, tu es à fond dans quoi ? »", Style.ASSERTIVE, "Tu réponds à la taquinerie avec humour, puis tu t'intéresses à elle. C'est le jeu du flirt."),
            Answer("« Pourquoi ? Ça te dérange ? » (sur la défensive)", Style.PASSIVE, "Avec un sourire, c'était une taquinerie gentille, pas un reproche. Te défendre casse le jeu."),
            Answer("« Au moins moi j'ai une passion, pas comme toi. »", Style.AGGRESSIVE, "Renvoyer une pique vexante transforme un jeu en attaque."),
        )),
        Scenario("s-baiser", "Fin de soirée", "La soirée est agréable, elle est proche de toi. Tu as envie de l'embrasser.", listOf(
            Answer("Tu l'embrasses directement, elle n'a qu'à reculer si elle ne veut pas.", Style.AGGRESSIVE, "Ce n'est pas à elle de te repousser : c'est à toi de t'assurer qu'elle en a envie."),
            Answer("« J'ai très envie de t'embrasser. Tu en as envie aussi ? »", Style.ASSERTIVE, "Tu demandes doucement : elle peut dire oui ou non librement. C'est respectueux, et souvent très apprécié."),
            Answer("Tu ne fais rien et tu rentres chez toi en le regrettant.", Style.PASSIVE, "Tu avais le droit de demander. Une question douce ne coûte rien, et sa réponse t'aurait renseigné{e}."),
        )),
        Scenario("s-recul", "Au rendez-vous", "Tu poses ta main sur la sienne. Elle la retire doucement et change de sujet.", listOf(
            Answer("Tu reprends sa main un peu plus tard, pour réessayer.", Style.AGGRESSIVE, "Elle a déjà répondu en retirant sa main. Réessayer, c'est ignorer son non."),
            Answer("Tu suis son nouveau sujet avec naturel, sans retenter de geste ce soir.", Style.ASSERTIVE, "Tu as compris son signal et tu la mets à l'aise. Elle se sent respectée."),
            Answer("Tu t'excuses dix fois et tu deviens froid{e} jusqu'à la fin.", Style.PASSIVE, "Un geste retiré n'est pas une faute grave. Un simple « pardon » suffit, puis reste agréable."),
        )),
        Scenario("s-collegue", "Au travail", "Une collègue de même niveau te plaît. Vous déjeunez parfois en groupe, elle rit souvent avec toi.", listOf(
            Answer("Tu lui envoies un long message sur la messagerie du travail pour lui déclarer tes sentiments.", Style.AGGRESSIVE, "Trop intense, et pas au bon endroit : la messagerie professionnelle n'est pas faite pour ça."),
            Answer("Tu lui proposes un verre après le travail, une fois, en ajoutant que si elle n'a pas envie, aucun souci.", Style.ASSERTIVE, "Une proposition légère, hors du travail, avec une vraie porte de sortie. Si c'est non, tu restes le même collègue."),
            Answer("Tu l'évites pour ne pas que ça se voie.", Style.PASSIVE, "L'éviter brouille le lien que vous avez. Tu peux rester simple et, si tu veux, proposer une fois."),
        )),
    )
}
