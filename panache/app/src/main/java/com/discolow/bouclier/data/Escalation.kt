package com.discolow.bouclier.data

/**
 * Arrêter l'escalade d'une moquerie déjà commencée : une échelle d'étapes à suivre en direct.
 * Chaque marche dit où on en est, le but, quoi dire, comment, et ce qu'il ne faut surtout pas faire.
 * Si ça continue quand même, on passe à la marche suivante.
 */
object Escalation {
    class Step(
        val id: String,
        /** Ce que la personne vit, vu de l'extérieur (« Il en remet une couche »). */
        val where: String,
        val hint: String,
        /** Le nom de la réponse (« Nommer et poser la limite »). */
        val title: String,
        val goal: String,
        val say: List<String>,
        val how: List<String>,
        val avoid: List<String>,
        val why: String,
        /** Ce qui se passe si ça continue : identifiant de la marche suivante (null = dernière). */
        val next: String?,
        val danger: Boolean = false,
        val sources: List<String> = emptyList(),
    )

    val steps = listOf(
        Step("pique", "Une première pique", "Une blague sur moi, une remarque, une imitation",
            "Répondre tôt, et petit",
            "Montrer tout de suite que la pique ne t'atteint pas, sans offrir de spectacle. Une moquerie s'arrête souvent quand elle ne « rapporte » rien.",
            listOf("Et alors ?", "Si tu le dis.", "Ah. D'accord.", "C'est censé être drôle ?"),
            listOf(
                "Une seule phrase, courte, d'un ton presque ennuyé.",
                "Visage neutre : pas de sourire gêné, pas de colère visible.",
                "Puis tu reprends ce que tu faisais, comme si de rien n'était.",
            ),
            listOf(
                "Rire avec eux pour faire bonne figure : ça dit « tu peux continuer ».",
                "Te justifier ou t'expliquer longuement : ça donne de nouveaux sujets de moquerie.",
                "Montrer que ça te blesse beaucoup : la réaction est souvent ce que cherche le moqueur.",
            ),
            "Le moqueur cherche une réaction : rire, gêne ou colère. La réponse blasée ne lui en donne aucune. C'est la méthode recommandée par le programme PEERS (UCLA) pour les jeunes adultes autistes.",
            "continue", sources = listOf("peers-teasing")),

        Step("continue", "Il en remet une couche", "Il continue, recommence, ou insiste après ma réponse",
            "Nommer et poser la limite",
            "Passer du jeu au sérieux. Tu dis clairement ce qui se passe et ce que tu veux, sans attaquer.",
            listOf("Tu l'as déjà dit. Ça suffit.", "Stop. Je ne trouve pas ça drôle.", "Je te demande d'arrêter. Maintenant."),
            listOf(
                "Arrête ce que tu fais et regarde-le (le visage, pas forcément les yeux).",
                "Voix posée, un peu plus grave et plus lente que d'habitude.",
                "Après ta phrase : silence. Tu ne remplis pas, tu ne souris pas.",
                "S'il répond « c'était pour rire » : « Pour moi, ça ne l'est pas. Stop. »",
                "S'il recommence : la même phrase, mot pour mot, avec le même calme (le « disque rayé »).",
            ),
            listOf(
                "Changer de phrase à chaque fois : ça ouvre une discussion.",
                "Passer à l'insulte : c'est toi qu'on retiendrait.",
                "Négocier (« Mais pourquoi tu fais ça ? ») : il n'a pas à se justifier, toi non plus.",
            ),
            "Une limite claire, répétée calmement, coupe le « jeu » : il n'y a plus rien à renvoyer. Le calme montre que tu tiens debout, et c'est ce que retiennent les témoins.",
            "groupe", sources = listOf("assertivite")),

        Step("groupe", "Les autres s'y mettent, ou rient", "Le groupe rit, quelqu'un en rajoute, je suis seul{e} contre tous",
            "Changer de public",
            "Les rieurs sont le carburant de la moquerie. Tu t'adresses au groupe, ou à une personne précise, pour qu'ils arrêtent de l'encourager.",
            listOf(
                "Vous trouvez ça drôle, vous ?",
                "On peut revenir au sujet ? On parlait de [sujet].",
                "[Prénom], tu peux me dire ce que tu en penses, toi ?",
            ),
            listOf(
                "Tourne-toi vers le groupe, pas vers le moqueur : il perd son public.",
                "Ramène le sujet de départ, avec une question à quelqu'un d'autre que lui.",
                "Repère la personne qui ne rit pas : parle-lui, rapproche-toi d'elle.",
                "Plus tard, en privé, tu peux demander à un témoin : « Tu as vu ce qui s'est passé ? La prochaine fois, tu peux me soutenir ? »",
            ),
            listOf(
                "Attaquer tout le groupe (« Vous êtes tous des crétins ») : tu les unis contre toi.",
                "Rester figé{e} en attendant que ça passe : le groupe peut croire que tu acceptes.",
            ),
            "Les études sur le harcèlement montrent que c'est un phénomène de groupe : ceux qui rient l'entretiennent, et quand des témoins prennent la défense de la personne visée, les moqueries diminuent.",
            "empire", sources = listOf("roles-groupe", "defenseurs")),

        Step("empire", "J'ai répondu, et ça a empiré", "On s'est renvoyé des piques, le ton monte des deux côtés",
            "Sortir de la surenchère",
            "Quand chacun répond plus fort que l'autre, personne ne peut « gagner ». Le premier qui baisse le ton reprend la main, et c'est lui que les témoins respectent.",
            listOf(
                "Bon. On arrête là, tous les deux.",
                "OK, j'ai été trop loin aussi. On en reste là.",
                "Je ne vais pas continuer comme ça.",
            ),
            listOf(
                "Baisse la voix au lieu de la monter. Ralentis.",
                "Recule d'un pas, desserre les poings, relâche les épaules.",
                "Si tu as dit quelque chose de blessant, reconnais-le en une phrase : ça désarme et ça te met du bon côté.",
                "Change d'activité ou de place juste après.",
            ),
            listOf(
                "Chercher à avoir le dernier mot : c'est exactement ce qui fait monter l'escalade.",
                "Ressortir de vieux reproches.",
                "Les menaces, même pour « faire peur ».",
            ),
            "Une escalade est une spirale : chaque réponse plus forte justifie la suivante. Elle s'arrête quand quelqu'un ne renvoie pas la balle. Avoir le dernier mot ne protège pas ton honneur ; garder ton calme, si.",
            "exploser", sources = listOf("escalade")),

        Step("exploser", "Je sens que je vais exploser", "Colère, envie de pleurer, surcharge, envie de frapper",
            "Partir, avec une phrase",
            "Te protéger avant de faire quelque chose que tu regretterais. Partir avec une phrase, ce n'est pas fuir : c'est choisir.",
            listOf("Je m'en vais. On en reparlera plus tard.", "Je ne continue pas. Bonne journée.", "J'ai besoin d'une pause."),
            listOf(
                "Dis ta phrase, puis pars tout de suite, en marchant normalement.",
                "Va dans un endroit calme : dehors, les toilettes, ta voiture.",
                "Respire lentement : 4 secondes pour inspirer, 6 pour expirer (écran « Respirer »).",
                "Plus tard, une fois calme : note ce qui s'est passé dans le carnet.",
            ),
            listOf(
                "Rester « pour ne pas perdre la face » : c'est souvent là qu'on dit ou fait ce qu'on regrette.",
                "Claquer la porte, crier en partant : les témoins retiennent ta sortie, pas la moquerie.",
            ),
            "Quand l'émotion déborde, le corps passe en mode alerte et on réfléchit moins bien. Respirer lentement aide à redescendre. Revenir sur la situation plus tard, au calme, est vu comme de la maîtrise.",
            "danger", sources = listOf("respiration")),

        Step("danger", "Ça devient menaçant ou physique", "Menaces, on me bloque le passage, on me bouscule",
            "Ta sécurité d'abord",
            "Il ne s'agit plus de répondre, mais de te mettre en sécurité. Ton honneur n'est pas en jeu : partir est la seule victoire qui compte.",
            listOf("Je m'en vais.", "Laissez-moi passer.", "Vous, pouvez-vous m'aider, s'il vous plaît ?"),
            listOf(
                "Va vers un lieu avec du monde, ou vers une personne précise pour demander de l'aide.",
                "Garde tes mains visibles, ouvertes, à hauteur de poitrine.",
                "Ne réponds plus aux provocations, même si elles continuent pendant que tu pars.",
                "En cas de danger : appelle le 17, ou envoie un SMS au 114.",
            ),
            listOf(
                "Rester pour montrer que tu n'as pas peur.",
                "Frapper en premier : ça se retournerait contre toi, devant la loi comme devant les témoins.",
            ),
            "Face à une menace, la priorité est de mettre fin à l'échange et de rejoindre des gens. Les cartes « On me menace » de l'Urgence te guident pas à pas.",
            null, danger = true),
    )

    /** Ce qui vient après : quand la moquerie revient les jours suivants. */
    const val AFTER = "Si les moqueries reviennent les jours suivants, ce n'est plus une escalade : c'est du harcèlement. Note les faits dans le carnet, parle-en à quelqu'un, et regarde les cartes « Ça dure depuis longtemps »."

    fun byId(id: String) = steps.firstOrNull { it.id == id }
}
