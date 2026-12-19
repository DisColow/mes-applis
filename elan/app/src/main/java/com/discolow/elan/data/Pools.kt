package com.discolow.elan.data

/** Intensité d'un défi du dé. */
enum class Level(val label: String) { DOUX("Doux"), MOYEN("Moyen"), OSE("Osé") }

class Dare(val level: Level, val text: String)

/** Contenus en dehors du programme : défis du dé, rappels surprises, valeurs, questionnaire. */
object Pools {

    val dares: List<Dare> = buildList {
        fun doux(t: String) = add(Dare(Level.DOUX, t))
        fun moyen(t: String) = add(Dare(Level.MOYEN, t))
        fun ose(t: String) = add(Dare(Level.OSE, t))

        doux("Prends un autre chemin que d'habitude, juste pour voir.")
        doux("Mange ton dessert en premier.")
        doux("Reste cinq minutes sans rien faire. Rien. Pas de téléphone.")
        doux("Mets un vêtement que tu gardes « pour une occasion ». L'occasion, c'est aujourd'hui.")
        doux("Écoute un genre de musique que tu n'écoutes jamais.")
        doux("Laisse un message sans réponse une heure de plus que d'habitude.")
        doux("Fais une pause avant d'avoir « fini ».")
        doux("Commande ou cuisine un plat que tu n'as jamais goûté.")
        doux("Demande-toi « qu'est-ce que je veux ? » et fais-le dans les 5 minutes.")
        doux("Laisse ton lit défait aujourd'hui.")
        doux("Assieds-toi à une autre place que d'habitude (table, bus, bureau).")
        doux("Dis « je ne sais pas » au lieu d'inventer une réponse.")
        doux("Achète-toi une petite chose inutile qui te fait plaisir.")
        doux("Va te coucher à l'heure où tu en as envie, pas à l'heure « raisonnable ».")
        doux("Écris trois choses que tu veux, maintenant, sans les justifier.")
        doux("Mets tes chaussettes dépareillées.")

        moyen("Dis non à une petite demande, avec une seule phrase d'explication.")
        moyen("Donne une vraie préférence la prochaine fois qu'on te demande ton avis.")
        moyen("Rends une tâche à 80 %, sans la dernière retouche.")
        moyen("Envoie un message à quelqu'un que tu n'as pas contacté depuis longtemps.")
        moyen("Fais un compliment sincère à un inconnu.")
        moyen("Demande un conseil à quelqu'un, même si tu pourrais trouver seul·e.")
        moyen("Propose un plan (sortie, film, repas) au lieu d'attendre qu'on te le propose.")
        moyen("Annule un engagement que tu as accepté par devoir et qui ne te dit rien.")
        moyen("Chante (doucement) en marchant dans la rue.")
        moyen("Dis à quelqu'un une chose que tu as aimée chez lui, à voix haute.")
        moyen("Laisse un objet « pas à sa place » jusqu'à demain.")
        moyen("Commence pendant dix minutes un projet que tu repousses.")
        moyen("Pose une question « bête » en réunion ou en cours.")
        moyen("Mange quelque part seul·e, sans téléphone, en regardant autour de toi.")
        moyen("Change d'avis sur quelque chose, et dis-le simplement.")
        moyen("Envoie un message sans le relire.")

        ose("Demande une réduction quelque part.")
        ose("Dis non sans aucune justification : « Non, merci. »")
        ose("Danse dix secondes en public.")
        ose("Demande quelque chose dont tu es presque sûr·e qu'on va te dire non.")
        ose("Partage une idée que tu trouvais trop bête pour être dite.")
        ose("Montre à quelqu'un un travail pas fini.")
        ose("Parle à un inconnu juste pour discuter.")
        ose("Dis à quelqu'un ce que tu ressens vraiment, sans l'enrober.")
        ose("Inscris-toi à une activité dont tu as envie depuis longtemps.")
        ose("Pose un après-midi entier sans aucun programme.")
        ose("Fais une chose que « les gens comme toi ne font pas ».")
        ose("Arrive en retard de cinq minutes, exprès, sans t'excuser trois fois.")
        ose("Porte un vêtement franchement voyant toute la journée.")
        ose("Enfreins une règle « lourde » de ton règlement.")
    }

    /** Questions des rappels surprises, dans la journée. */
    val nudges = listOf(
        "Là, maintenant : qu'est-ce que tu veux, toi ?",
        "Un « il faut » vient de passer ? Qui l'a écrit ?",
        "Fais une chose dans les cinq minutes, juste parce que tu en as envie.",
        "Ce que tu fais en ce moment : tu le choisis, ou tu le subis ?",
        "« J'ai la pensée qu'il faut… » Ce n'est qu'une pensée.",
        "Et si tu faisais ça à 80 %, aujourd'hui ?",
        "Tu as le droit de te reposer sans l'avoir mérité.",
        "Quelle petite règle pourrais-tu enfreindre aujourd'hui, sans danger ?",
        "Sinon quoi, exactement ?",
        "Remplace ton dernier « il faut » par « je choisis de… parce que… ». Ça tient ?",
        "Personne ne te regarde autant que tu le crois.",
        "Tu laisserais ton meilleur ami vivre sous ton règlement ?",
        "Une envie, maintenant : laquelle ?",
        "Le dé t'attend. Tu oses ?",
        "Respire. Rien n'est aussi urgent que ce que dit la petite voix.",
        "Qu'est-ce que tu ferais là, si personne ne pouvait te juger ?",
        "Dis non à une chose aujourd'hui. Une seule.",
        "Ton « je veux » est plus petit que ton « il faut » ? Donne-lui la parole une minute.",
        "Commence avant d'être prêt·e. Dix minutes.",
        "À 85 ans, tu regretteras plus ce que tu n'as pas fait.",
    )

    val values = listOf(
        "Liberté", "Curiosité", "Aventure", "Créativité", "Humour", "Tendresse", "Amitié", "Famille",
        "Authenticité", "Courage", "Calme", "Plaisir", "Apprendre", "Nature", "Justice", "Générosité",
        "Beauté", "Santé", "Indépendance", "Spontanéité", "Partage", "Jeu", "Sens", "Transmission",
    )

    /** Qui a écrit la règle ? */
    val authors = listOf("Mes parents", "L'école", "La société", "Le travail", "Mon couple", "Les amis", "Une religion", "Moi-même", "Je ne sais pas")

    val rightsExamples = listOf(
        "J'ai le droit de changer d'avis.",
        "J'ai le droit de me tromper.",
        "J'ai le droit de ne pas savoir.",
        "J'ai le droit de dire non.",
        "J'ai le droit de me reposer sans l'avoir mérité.",
        "J'ai le droit de déplaire à certaines personnes.",
        "J'ai le droit de faire les choses à ma façon.",
        "J'ai le droit de vouloir quelque chose juste parce que j'en ai envie.",
    )

    /** Questionnaire « indice il faut », de 1 (jamais) à 5 (tout le temps). */
    val testItems = listOf(
        "Je fais des choses parce qu'« il faut », sans me demander si je les veux.",
        "J'ai du mal à savoir ce dont j'ai envie.",
        "Je me sens coupable quand je me repose sans l'avoir « mérité ».",
        "Je m'inquiète de ce que les autres vont penser de moi.",
        "Je suis mal à l'aise quand une chose n'est pas faite « comme il faut ».",
        "J'attends qu'on me propose plutôt que de proposer moi-même.",
        "J'ai du mal à dire non.",
        "Je renonce à une envie parce que « ça ne se fait pas ».",
        "Je repousse des projets parce que je ne me sens pas encore prêt·e.",
        "Je suis très dur·e avec moi-même quand je me trompe.",
        "J'hésite longtemps, même pour de petites décisions.",
        "Mes journées me semblent faites d'obligations plutôt que de choix.",
    )

    val testScale = listOf("Jamais", "Rarement", "Parfois", "Souvent", "Tout le temps")

    /** Indice de 0 à 100 à partir des réponses (1 à 5 chacune). */
    fun score(answers: List<Int>): Int {
        require(answers.size == testItems.size && answers.all { it in 1..5 })
        val raw = answers.sum() - answers.size // 0 .. 4 × n
        return Math.round(raw * 100f / (4 * answers.size))
    }

    fun level(score: Int): Pair<String, String> = when {
        score <= 25 -> "Tu respires" to "Les « il faut » existent, mais ils ne dirigent pas ta vie. Le programme peut t'aider à aller encore plus loin dans le « je veux »."
        score <= 50 -> "Le règlement pèse" to "Une bonne partie de tes journées suit des règles que tu n'as pas vraiment choisies. Il y a de la marge pour respirer, et c'est une bonne nouvelle."
        score <= 75 -> "Sous contrainte" to "Les « il faut » mènent la danse la plupart du temps. Le programme a été pensé pour ça : des petits pas, dans l'ordre."
        else -> "La cage est fermée… mais pas à clé" to "Ton règlement intérieur décide de presque tout. Ça ne dit rien de qui tu es : juste de l'habitude, qui se défait. Commence doucement, et si c'est lourd au quotidien, parles-en aussi à un professionnel."
    }
}
