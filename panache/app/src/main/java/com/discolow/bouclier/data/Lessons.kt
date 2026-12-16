package com.discolow.bouclier.data

/** « Comprendre » : ce qui se passe entre les gens, expliqué sans sous-entendus. */
object Lessons {
    val all = listOf(
        article("taquinerie", "Taquinerie ou moquerie ?", "Comment faire la différence entre une blague amicale et une attaque.") {
            p("Les deux ressemblent à de l'humour. La différence ne tient pas aux mots, mais à ce qui se passe autour. Regarde les signes ci-dessous : plus il y en a dans une colonne, plus c'est probable.")
            h("Signes d'une taquinerie amicale")
            bullets(
                "La personne est proche de toi et gentille avec toi le reste du temps.",
                "Elle se moque aussi d'elle-même, ou tout le monde y passe à tour de rôle.",
                "La blague porte sur quelque chose de léger, pas sur un point sensible.",
                "Si tu dis « Arrête, ça ne me plaît pas », elle arrête et s'excuse vraiment.",
                "Tu as le droit de la taquiner en retour sans qu'elle se fâche.",
            )
            h("Signes d'une moquerie")
            bullets(
                "Ça vise toujours toi, ou toujours la même chose chez toi (ta façon de parler, ton physique, ta différence).",
                "La personne regarde les autres pour voir s'ils rient : elle cherche un public.",
                "Ça recommence alors que tu as montré que ça ne te plaisait pas.",
                "Tu te sens plus petit{e} ou ridicule après, pas complice.",
                "Si tu réponds sur le même ton, elle se vexe ou devient agressive.",
            )
            tip("Si tu hésites, tu peux poser la question directement : « C'est une blague ou tu es sérieux ? » C'est une question normale, et la réponse t'aide à décider.")
            h("Ce que tu peux faire")
            p("Dans le doute, une réponse calme et neutre convient aux deux cas : « Je ne trouve pas ça drôle. » Un ami arrêtera et s'excusera. Une personne qui se moque montrera son vrai visage en insistant.")
        },

        article("sarcasme", "Le sarcasme et l'ironie", "Quand les mots veulent dire le contraire de ce qu'ils disent.") {
            p("Le sarcasme, c'est dire l'inverse de ce qu'on pense, souvent pour critiquer. Par exemple, après une erreur : « Bravo, génial, vraiment. » La personne ne te félicite pas : elle se moque de l'erreur.")
            h("Les indices")
            bullets(
                "Le compliment ne colle pas avec ce qui vient de se passer (une erreur, un retard, une chute).",
                "Le ton est exagéré, traînant, ou monte et descend beaucoup.",
                "Un petit sourire en coin, les yeux qui roulent, un regard vers les autres.",
                "Des mots comme « super », « génial », « bien sûr », « bravo », « quelle surprise » dits au mauvais moment.",
            )
            h("Ce que ça veut dire")
            p("Le sarcasme peut être amical (entre amis, sans viser un point sensible) ou piquant (pour rabaisser, devant les autres). Les signes de la fiche « Taquinerie ou moquerie ? » aident à faire la différence.")
            h("Si tu n'es pas sûr{e}")
            say("Tu es sérieux ou c'est de l'ironie ?", "Tu veux dire quoi, exactement ?")
            tip("Demander n'est pas un aveu de faiblesse. Prendre les mots au pied de la lettre peut même être une bonne défense : la personne doit dire clairement ce qu'elle pense, et une critique cachée perd de sa force quand il faut la dire en face.")
        },

        article("tests", "Les « tests »", "Pourquoi certaines personnes poussent un peu pour voir comment tu réagis.") {
            p("Certaines personnes essaient de petites choses pour savoir jusqu'où elles peuvent aller : une remarque piquante, une demande un peu exagérée, une bousculade « par accident », un surnom moqueur. C'est un test, même si la personne n'en a pas toujours conscience.")
            h("Comment l'autre interprète ta réaction")
            bullets(
                "Tu ne dis rien → il comprend souvent « c'est permis ».",
                "Tu souris ou tu ris par gêne → il comprend « ça lui va, ça l'amuse ».",
                "Tu t'énerves très fort → il comprend « je peux le faire réagir », et ça peut l'amuser.",
                "Tu réponds calmement et clairement → il comprend « ici, il y a une limite ».",
            )
            tip("La bonne réponse à un test est petite, calme et rapide. Pas besoin d'un grand discours : « Non. », « Arrête. » ou « Je ne trouve pas ça drôle. » suffisent.")
            p("Beaucoup de personnes autistes ne réagissent pas sur le moment parce qu'il leur faut du temps pour comprendre ce qui s'est passé. C'est normal. Tu peux revenir dessus plus tard (voir la fiche « Revenir sur une situation » dans Répliquer).")
        },

        article("spirale", "Comment une moquerie s'emballe", "Pourquoi une petite blague peut tourner à l'humiliation en quelques minutes, et où on peut l'arrêter.") {
            p("Une moquerie qui s'emballe suit presque toujours le même chemin. Le connaître permet de voir où tu en es, et de savoir quoi faire à chaque marche. L'outil « Arrêter l'escalade » (dans l'Urgence) te guide en direct.")
            h("Les trois carburants")
            bullets(
                "Ta réaction : gêne, rire forcé, colère. Le moqueur voit que ça marche.",
                "Le public : chaque rire autour de lui l'encourage à continuer.",
                "La surenchère : si tu réponds plus fort, il répond encore plus fort pour ne pas « perdre ».",
            )
            h("Les marches de l'escalier")
            bullets(
                "Une première pique : la réponse courte et blasée suffit souvent.",
                "Il en remet une couche : tu nommes et tu poses la limite, puis tu répètes.",
                "Les autres rient : tu changes de public, en t'adressant au groupe ou à une personne précise.",
                "Ça a empiré entre vous : le premier qui baisse le ton reprend la main.",
                "Tu vas exploser : tu pars, avec une phrase.",
                "Ça devient menaçant : ta sécurité d'abord.",
            )
            tip("Plus tu interviens tôt, plus c'est facile. Mais il n'est jamais trop tard : à chaque marche, il existe une façon de faire redescendre.")
            p("Avoir le dernier mot n'est pas ce qui protège ton honneur. Ce que les témoins retiennent, c'est qui est resté calme et qui a dépassé les bornes.")
            sources("roles-groupe", "escalade")
        },

        article("precedent", "Pourquoi la première fois compte", "Comment une petite attaque laissée sans réponse peut devenir une habitude.") {
            p("Entre les gens se créent des règles qui ne sont écrites nulle part. Si quelqu'un se moque de toi et qu'il ne se passe rien, une règle invisible naît : « avec cette personne, on peut ». Les autres la voient aussi. C'est ce qu'on appelle un précédent.")
            h("Comment ça grossit (l'escalade)")
            bullets(
                "1. Une petite remarque, pour voir.",
                "2. Pas de réaction : les remarques deviennent plus fréquentes.",
                "3. D'autres personnes s'y mettent, parce que c'est devenu « normal ».",
                "4. Les remarques deviennent des insultes, des mises à l'écart, parfois pire.",
            )
            p("Plus on répond tôt, moins il faut de force pour arrêter. Au début, une phrase calme suffit. Plus tard, il faudra peut-être un responsable, voire la loi.")
            h("Répondre, mais à la bonne taille")
            p("L'escalade peut aussi venir de l'autre côté : répondre à une petite remarque par une insulte ou des menaces te met en tort et donne une excuse à l'autre pour aller plus loin. La bonne réponse est proportionnée : juste assez ferme pour poser la limite.")
            tip("Une règle simple : réponds au niveau de l'attaque, ou d'un cran au-dessus en fermeté, jamais en violence. Voir « L'échelle de réponse » dans Répliquer.")
        },

        article("sourire", "Le sourire gêné", "Pourquoi sourire en posant une limite brouille le message.") {
            p("Quand on est mal à l'aise, il arrive souvent de sourire ou de rire nerveusement. C'est très fréquent chez les personnes autistes, et ce n'est pas un défaut. Mais les autres lisent souvent ce sourire comme « je suis d'accord » ou « ce n'est pas grave ».")
            p("Résultat : tu dis « arrête » avec un sourire, et l'autre entend « continue, c'est drôle ».")
            h("Ce que tu peux faire")
            bullets(
                "Avant de parler, ferme doucement la bouche et pose ta langue contre le palais : ça neutralise le sourire.",
                "Garde le visage « neutre », comme quand tu lis.",
                "Si tu as souri sans le vouloir, ajoute : « Je souris, mais c'est sérieux. »",
            )
            tip("Tu peux t'entraîner devant un miroir ou en te filmant : dis « Arrête, ça ne me plaît pas » avec un visage neutre.")
        },

        article("posture", "Voix, regard et posture", "Ce que ton corps dit pendant que tu parles.") {
            p("Les gens accordent souvent plus d'importance à la façon dont une phrase est dite qu'aux mots eux-mêmes. Voici des repères concrets pour avoir l'air sûr{e} de toi, même si tu ne l'es pas.")
            h("La voix")
            bullets(
                "Plus lente que d'habitude : prends le temps.",
                "Un peu plus grave : comme en fin de phrase affirmative, sans monter à la fin (sinon ça sonne comme une question).",
                "Volume normal ou un peu plus fort. Crier montre que tu perds le contrôle.",
                "Des phrases courtes. Puis tu t'arrêtes.",
            )
            h("Le regard")
            bullets(
                "Si regarder dans les yeux est difficile : regarde entre les sourcils ou le bout du nez. De face, ça donne la même impression.",
                "Deux ou trois secondes suffisent pendant la phrase importante. Tu peux ensuite regarder ailleurs, calmement.",
                "Éviter de baisser les yeux juste après avoir parlé : regarde plutôt à côté, à hauteur du visage.",
            )
            h("Le corps")
            bullets(
                "Les deux pieds au sol, écartés de la largeur des épaules.",
                "Les épaules relâchées, les mains visibles et immobiles (ou posées).",
                "Ne recule pas pendant que tu poses une limite ; recule après, si tu veux partir.",
                "Garde une distance d'environ un bras avec la personne.",
            )
            tip("Le silence après ta phrase est une force. Tu n'as pas à le remplir : laisse l'autre le porter.")
            p("Si le contact visuel te met mal à l'aise, c'est normal : beaucoup de personnes autistes le vivent comme intrusif ou épuisant. Tu n'as pas à te forcer à fixer les yeux. Le regard entre les sourcils, quelques secondes seulement, est une astuce, pas une obligation.")
            sources("regard")
        },

        article("sousentendus", "Sous-entendus et remarques piquantes", "Les critiques déguisées en compliments ou en questions.") {
            p("Certaines remarques ont l'air gentilles mais contiennent une critique cachée. On les appelle parfois des remarques « passives-agressives ».")
            h("Exemples et ce qu'ils veulent souvent dire")
            bullets(
                "« Tu es courageux de porter ça. » → « Je trouve ta tenue ridicule. »",
                "« C'est pas mal, pour toi. » → « D'habitude tu fais moins bien. »",
                "« Je dis ça, je dis rien. » → « Je te critique mais je ne veux pas l'assumer. »",
                "« Ah, tu es enfin là ! » (avec un regard vers la montre) → « Tu es en retard. »",
                "« Tu es sûr{e} de toi ? » (répété) → « Je pense que tu te trompes. »",
                "« Pas de souci, je vais le faire moi-même… » (avec un soupir) → « Je te reproche de ne pas l'avoir fait. »",
            )
            h("Comment les repérer")
            bullets(
                "Un compliment suivi de « mais », ou qui contient une surprise (« pour une fois », « étonnamment »).",
                "Un ton qui ne colle pas aux mots (soupir, voix traînante).",
                "Une question qui n'attend pas vraiment de réponse.",
            )
            h("Comment répondre")
            p("Le plus efficace est de faire comme si tu prenais la phrase au mot, ou de demander de rendre la critique claire :")
            say("Merci.", "Tu veux dire quoi par « pour toi » ?", "Si tu as une critique, dis-la-moi clairement.")
        },

        article("public", "Le public et les rieurs", "Pourquoi les attaques arrivent souvent devant les autres.") {
            p("Une personne qui en rabaisse une autre cherche souvent à monter dans l'estime du groupe. Le public est son carburant : sans spectateurs, l'attaque perd une grande partie de son intérêt.")
            h("Les rieurs ne sont pas forcément contre toi")
            p("Beaucoup de gens rient par réflexe, pour ne pas être la prochaine cible, ou parce qu'ils suivent le groupe. Ils ne sont pas tous des ennemis. Ils regardent surtout qui a l'air le plus fort.")
            h("Ce qui change la donne")
            bullets(
                "Ton calme : dans un conflit, le groupe respecte généralement celui qui garde son sang-froid.",
                "Une réponse courte, puis tu passes à autre chose : tu ne donnes pas de spectacle.",
                "Après coup, parler en privé à une ou deux personnes du groupe : beaucoup diront qu'ils n'étaient pas à l'aise.",
            )
            tip("Si personne ne prend ta défense, ce n'est pas forcément qu'ils sont d'accord avec l'attaque : souvent, ils ont peur ou ne savent pas quoi faire.")
        },

        article("doute", "« T'es trop susceptible »", "Quand on te fait douter de ce que tu as vécu.") {
            p("Après une remarque blessante, certaines personnes retournent la situation : « T'es trop susceptible », « Tu as mal compris », « Je n'ai jamais dit ça », « Tu inventes ». Le sujet n'est plus ce qu'elles ont fait, mais ta réaction.")
            p("Quand ça arrive souvent, on finit par douter de sa propre mémoire et de son jugement. Le nom qu'on donne à ce mécanisme quand il est répété est « gaslighting ».")
            h("Comment te protéger")
            bullets(
                "Note les mots exacts le plus vite possible (le carnet de l'appli sert à ça).",
                "Ramène au fait, pas à ton ressenti : « Tu as dit X. »",
                "Ta sensibilité n'est pas le sujet. Même si tu es sensible, la remarque peut être déplacée.",
                "Parle de ce que tu as vécu à une personne de confiance : un regard extérieur aide à y voir clair.",
            )
            say("On parle de ce que tu as dit, pas de ma réaction.", "Je sais ce que j'ai entendu.")
        },

        article("profiteurs", "Les gens qui profitent", "Repérer quand ta gentillesse est utilisée contre toi.") {
            p("Être serviable est une qualité. Mais certaines personnes repèrent vite ceux qui ont du mal à dire non, et en profitent.")
            h("Les signes")
            bullets(
                "Les demandes grossissent petit à petit (« juste ça… », puis « et aussi ça… »).",
                "Un compliment arrive juste avant une demande.",
                "La personne ne rend jamais la pareille.",
                "On te fait culpabiliser si tu refuses (« Je pensais pouvoir compter sur toi »).",
                "Une urgence artificielle : il faut répondre tout de suite.",
            )
            h("Ce qui marche")
            bullets(
                "Gagner du temps : « Je te réponds demain. »",
                "Dire non sans se justifier, et répéter si besoin.",
                "Se demander : « Si je dis oui, qu'est-ce que je perds ? Est-ce que cette personne ferait la même chose pour moi ? »",
            )
            tip("Refuser une demande n'est pas refuser la personne. Tu peux rester aimable et dire non.")
        },

        article("pasattaque", "Quand ce n'est PAS une attaque", "Pour ne pas répondre à une maladresse comme à une agression.") {
            p("Se défendre, c'est aussi savoir quand ce n'est pas nécessaire. Toutes les remarques désagréables ne sont pas des attaques, et répondre trop fort à une maladresse peut créer un conflit inutile.")
            h("Souvent pas une attaque")
            bullets(
                "Une critique de ton travail (« ce rapport a des erreurs ») : elle porte sur le travail, pas sur toi.",
                "Une phrase sèche d'une personne fatiguée ou stressée, qui ne se répète pas.",
                "Une blague entre amis qui arrête dès que tu dis que ça ne te plaît pas.",
                "Une question maladroite par curiosité (« Pourquoi tu fais ça comme ça ? »).",
            )
            h("Le bon réflexe en cas de doute")
            p("Demander avant de répondre. Ça marche dans tous les cas :")
            say("Tu veux dire quoi, exactement ?", "C'est une critique ou une question ?")
            tip("Une critique juste, même désagréable, peut se recevoir simplement : « D'accord, je regarde ça. » Ça montre de l'assurance, pas de la faiblesse.")
        },

        article("politesse", "Être poli n'est pas être soumis", "On peut être aimable et ferme en même temps.") {
            p("Beaucoup de gens pensent qu'il faut choisir entre être gentil et se faire respecter. C'est faux. Les personnes les plus respectées sont souvent à la fois polies et fermes.")
            h("La différence")
            bullets(
                "Poli : tu parles calmement, sans insulte, tu laisses l'autre parler.",
                "Soumis : tu acceptes tout pour éviter le conflit, tu t'excuses de tes limites.",
                "Agressif : tu attaques l'autre, tu cherches à le blesser.",
                "Affirmé : tu dis clairement ce que tu acceptes et ce que tu refuses, avec calme. C'est l'objectif.",
            )
            say("Merci, mais non.", "Je comprends ton point de vue. Ma réponse reste la même.", "Je préfère qu'on me parle autrement.")
        },

        article("honneur", "L'honneur et le respect", "Ce qui protège vraiment ta réputation.") {
            p("Quand on est insulté ou humilié, on sent que son honneur est attaqué : sa valeur, sa dignité, l'image que les autres ont de nous. C'est une blessure réelle.")
            p("Mais l'honneur ne se défend pas en écrasant l'autre. Aux yeux des témoins, ce qui montre ta valeur, c'est ta réaction :")
            bullets(
                "Rester calme quand l'autre perd le contrôle.",
                "Dire clairement que tu n'acceptes pas, une fois, sans te justifier.",
                "Ne pas t'abaisser au même niveau (insultes, coups, vengeance).",
                "Tenir ce que tu annonces (« si ça recommence, je le signale » → tu le signales).",
            )
            p("La loi protège aussi ton honneur : l'injure et la diffamation sont punies. C'est la justice qui sanctionne, pas toi. Voir La loi.")
            warn("Une réponse violente à une insulte n'est jamais de la légitime défense. Elle ferait de toi l'agresseur aux yeux de la loi, et des témoins.")
        },

        article("outils", "Des outils, pas un masque", "Les techniques de l'appli sont là pour toi, quand tu le choisis. Tu n'as pas à faire semblant d'être quelqu'un d'autre.") {
            p("Beaucoup d'adultes autistes passent leur journée à « camoufler » : forcer le regard, imiter les autres, cacher ce qui les rend différents. Les études montrent que ça peut aider sur le moment, mais que c'est épuisant, et lié à plus d'anxiété et de déprime quand ça devient permanent.")
            h("Ce que ça veut dire pour toi")
            bullets(
                "Les phrases et les postures de l'appli sont des outils pour les moments où tu en as besoin, pas une façon d'être à tenir toute la journée.",
                "Tu peux choisir de ne pas camoufler avec les gens de confiance.",
                "Après une journée où tu as beaucoup « tenu », prévois du temps pour récupérer, seul{e} ou dans le calme.",
            )
            h("Les malentendus viennent des deux côtés")
            p("Quand la communication rate entre une personne autiste et une personne non autiste, ce n'est pas forcément « ta faute ». Les chercheurs parlent de « double empathie » : chacun comprend mal l'autre. Entre personnes autistes, d'ailleurs, l'information passe aussi bien qu'entre non autistes.")
            say(
                "Je préfère qu'on me dise les choses directement.",
                "Je ne suis pas sûr{e} d'avoir compris : tu peux me le dire autrement ?",
            )
            p("Demander de l'explicite n'est pas un aveu de faiblesse : c'est aider la conversation à marcher dans les deux sens.")
            warn("Si tu te sens épuisé{e} au point d'avoir des idées noires, parles-en à un professionnel ou appelle le 3114 (24 h/24).")
            sources("camouflage", "camouflage-suicide", "double-empathie")
        },

        article("fauxamis", "Les faux amis", "Quand quelqu'un se dit ton ami mais profite de toi : les signes qui doivent alerter.") {
            p("Les adultes autistes sont plus souvent victimes de moqueries, de manipulation et d'abus que les autres, et souvent par des gens qu'ils considèrent comme des amis. Ce n'est pas parce que tu es naïf ou naïve : la manipulation est faite pour ne pas se voir.")
            h("Les signes d'alerte")
            bullets(
                "Il te demande souvent de l'argent, des services ou des objets, et rend rarement.",
                "Il se moque de toi devant les autres, puis dit que « c'est pour rire » ou que « c'est comme ça entre amis ».",
                "Il te menace de ne plus être ton ami si tu dis non.",
                "Il te demande de garder des secrets, ou de faire des choses que tu trouves bizarres ou risquées.",
                "Tu te sens souvent mal, coupable ou angoissé{e} après l'avoir vu.",
                "Il ne vient vers toi que quand il a besoin de quelque chose.",
            )
            h("Le test simple")
            p("Un vrai ami accepte tes « non » sans te punir. Essaie : refuse une petite demande, calmement. S'il se fâche, te fait culpabiliser ou te menace de partir, c'est un signal fort.")
            say("Non, cette fois je ne peux pas.")
            h("Ce que tu peux faire")
            bullets(
                "Parler de ce qui se passe à une autre personne de confiance, et lui demander son avis.",
                "Noter les faits dans le carnet : ça aide à voir si ça se répète.",
                "Prendre de la distance, même si tu as peur de te retrouver seul{e}.",
            )
            warn("Si on t'a pris de l'argent par la pression, menacé{e} ou forcé{e} à quelque chose, tu peux porter plainte. France Victimes (116 006) peut t'aider gratuitement.")
            sources("victimisation", "faux-amis")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
