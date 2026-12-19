package com.discolow.jeveux.domain

import com.discolow.jeveux.data.Category

/** Une fiche : 3 phrases qui expliquent le mécanisme, puis un geste à faire. */
data class Sheet(
    val week: Int,
    val title: String,
    val goal: String,
    val sentences: List<String>,
    val gesture: String,
    /** Niveaux de défi proposés cette semaine. */
    val levels: Set<Int>,
    /** Familles de défis mises en avant (vide = toutes). */
    val categories: Set<Category> = emptySet(),
)

/**
 * Le programme de 8 semaines : on observe d'abord, on agit petit, puis on vise les vraies envies.
 * Ensuite, mode libre : le niveau s'ajuste selon ce qui est fait.
 */
object Program {
    const val WEEKS = 8

    val sheets = listOf(
        Sheet(
            1, "Observer", "Capter un maximum de « il faut » et voir d'où ils viennent.",
            listOf(
                "Un « il faut » qu'on ne remarque pas, on lui obéit sans discuter.",
                "Le noter crée un petit écart : tu ne le subis plus, tu le regardes, comme une phrase parmi d'autres (c'est la mise à distance des pensées, en thérapie ACT).",
                "Cette semaine, on ne change rien : on attrape, on trie, et les défis restent minuscules.",
            ),
            "Note les 3 prochains « il faut » qui te passent par la tête avec le bouton « Il faut… ».",
            levels = setOf(1),
        ),
        Sheet(
            2, "Petites permissions", "S'autoriser des choses banales : être fatigué, prendre son temps, faire un truc juste par envie.",
            listOf(
                "Beaucoup de « il faut » interdisent des choses banales : ralentir, se reposer, faire un truc pour rien.",
                "Ton cerveau a appris que les enfreindre est risqué, et seule l'expérience peut lui prouver le contraire.",
                "On commence donc par des infractions minuscules, celles qui ne coûtent presque rien.",
            ),
            "Aujourd'hui, fais une chose lentement, exprès, et regarde ce qui se passe. Spoiler : rien.",
            levels = setOf(1, 2),
            categories = setOf(Category.DROIT_IMPARFAIT, Category.PLAISIR, Category.ENVIE_SPONTANEE),
        ),
        Sheet(
            3, "Premières fois", "Casser la routine : au moins 3 nouveautés cette semaine.",
            listOf(
                "Une journée identique à la veille passe en accéléré : la mémoire ne garde que ce qui est nouveau.",
                "Une première fois, même petite (une rue, un plat, un rayon de magasin), réveille l'attention et rallonge la journée dans tes souvenirs.",
                "Objectif de la semaine : au moins 3 nouveautés, peu importe leur taille.",
            ),
            "Ouvre la banque de premières fois et choisis ta première nouveauté de la semaine.",
            levels = setOf(1, 2, 3),
            categories = setOf(Category.PREMIERE_FOIS),
        ),
        Sheet(
            4, "Encore une première fois", "Toujours 3 nouveautés, un cran plus loin.",
            listOf(
                "La nouveauté, ça s'entraîne : ce qui coinçait la semaine dernière passe déjà mieux.",
                "Le malaise du début est normal ; il redescend en général au bout de quelques minutes si on reste (c'est le principe de l'exposition graduée).",
                "Cette semaine, vise au moins une première fois qui te fait un peu hésiter.",
            ),
            "Repère une première fois qui te fait hésiter, et donne-lui un jour précis.",
            levels = setOf(2, 3),
            categories = setOf(Category.PREMIERE_FOIS),
        ),
        Sheet(
            5, "Oser vers les autres", "Demander, donner son avis, engager une conversation.",
            listOf(
                "On croit être bien plus observé qu'on ne l'est : les psys appellent ça l'effet projecteur.",
                "Les autres pensent surtout à eux, et réagissent en général bien mieux que ce qu'on avait prévu.",
                "On le vérifie par l'expérience, avec des demandes et des avis simples, et en notant la peur avant et après.",
            ),
            "Aujourd'hui, pose une question ou donne ton avis, et note ta peur avant puis après.",
            levels = setOf(2, 3),
            categories = setOf(Category.OSER_AUTRES),
        ),
        Sheet(
            6, "Dire non, dire oui", "Dire non sans se justifier, demander ce qu'on veut.",
            listOf(
                "Dire non à une demande, c'est dire oui à autre chose : ton temps, ton énergie, tes envies.",
                "Un non clair et poli abîme rarement une relation ; un oui de mauvaise grâce, si.",
                "Pas besoin d'une longue explication : une phrase suffit, et elle s'améliore avec l'usage.",
            ),
            "Prépare ta phrase de refus (« Non, pas cette fois ») et garde-la pour la prochaine occasion.",
            levels = setOf(2, 3),
            categories = setOf(Category.OSER_AUTRES),
        ),
        Sheet(
            7, "La grande envie", "Choisir une envie qui fait peur et la découper en marches.",
            listOf(
                "Une envie qu'on s'interdit paraît énorme parce qu'on la regarde en entier.",
                "Découpée en marches, la plus grosse commence par un geste de cinq minutes.",
                "Avancer vers ce qui compte pour toi, même un peu, marche mieux qu'attendre que la peur parte : elle part souvent en route.",
            ),
            "Écris ton envie dans « Grandes envies » (personne d'autre ne la verra) et découpe-la en 5 marches.",
            levels = setOf(2, 3, 4),
        ),
        Sheet(
            8, "La première marche", "Franchir la première marche.",
            listOf(
                "La première marche est la plus dure, parce que c'est elle qui transforme une envie en projet.",
                "Si elle te paraît trop haute, coupe-la en deux : il n'existe pas de marche trop petite.",
                "Ensuite, tu avances à ton rythme : l'appli te propose la suivante quand la précédente est faite.",
            ),
            "Franchis ta première marche avant la fin de la semaine, même en version minuscule.",
            levels = setOf(2, 3, 4),
        ),
    )

    val free = Sheet(
        9, "Mode libre", "Tu gardes ce qui te sert, l'appli ajuste le niveau des défis.",
        listOf(
            "Tu connais maintenant le mécanisme : repérer la règle, tester, constater.",
            "Les défis s'ajustent à ce que tu fais : un peu plus corsés quand ça passe, plus légers quand ça coince.",
            "Rien n'est obligatoire : c'est justement le but.",
        ),
        "Choisis le module qui t'a le plus servi et garde-le en tête cette semaine.",
        levels = setOf(1, 2, 3, 4, 5),
    )

    /** Semaine en cours (1 à 8), ou 9 pour le mode libre. 0 si le programme n'a pas commencé. */
    fun week(start: Long, today: Long): Int {
        if (start <= 0) return 0
        val w = ((today - start).coerceAtLeast(0) / 7 + 1).toInt()
        return w.coerceAtMost(WEEKS + 1)
    }

    /** Jour dans la semaine du programme (1 à 7). */
    fun dayOfWeek(start: Long, today: Long): Int = (((today - start).coerceAtLeast(0)) % 7 + 1).toInt()

    fun sheet(week: Int): Sheet = sheets.getOrNull(week - 1) ?: free
}
