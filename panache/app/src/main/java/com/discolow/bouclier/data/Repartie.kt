package com.discolow.bouclier.data

/** Une recette de repartie : un mouvement qu'on peut appliquer à presque toutes les piques. */
class Recipe(
    val id: String,
    val name: String,
    val principle: String,
    val steps: List<String>,
    /** Exemples : pique → réplique. */
    val examples: List<Pair<String, String>>,
    val careful: String,
)

/** Une réplique proposée à une pique. */
class Riposte(val text: String, val kind: Riposte.Kind, val recipe: String? = null, val note: String? = null) {
    enum class Kind { GOOD, TOO_MUCH, FLAT }
}

/** Une pique d'entraînement : qui la lance, ce qui est dit, et trois répliques possibles. */
class Pique(val id: String, val who: String, val text: String, val answers: List<Riposte>) {
    val good get() = answers.first { it.kind == Riposte.Kind.GOOD }
}

object Repartie {

    val recipes = listOf(
        Recipe("surenchere", "La surenchère",
            "Au lieu de te défendre, tu vas encore plus loin que la pique, avec un air sérieux. La critique devient une blague… dont tu es l'auteur.",
            listOf("Prends la critique comme si c'était vrai.", "Exagère-la encore plus, avec un ton calme et assuré.", "Commence souvent par « Et encore… » ou « Attends, tu n'as pas vu… »."),
            listOf(
                "T'es toujours aussi lent ?" to "Et encore, aujourd'hui je suis en forme.",
                "T'as encore parlé de trains pendant une heure !" to "Une heure ? J'en étais encore à l'introduction.",
                "Qui t'a demandé ton avis ?" to "Personne. C'est cadeau.",
            ),
            "La surenchère porte sur toi, jamais sur l'autre : c'est ce qui la rend imparable et jamais méchante."),
        Recipe("merci", "Le faux compliment",
            "Tu réponds comme si on t'avait fait un compliment. Remercier une pique la désamorce complètement.",
            listOf("Dis « Merci », avec un petit sourire.", "Ajoute éventuellement une phrase qui montre que tu le prends bien.", "Puis passe à autre chose."),
            listOf(
                "T'es vraiment bizarre, toi." to "Merci, je fais des efforts.",
                "T'as une tête de déterré ce matin." to "Merci, j'ai travaillé ce look toute la nuit.",
                "Toi et tes règles, t'es pire qu'un prof." to "Je prends ça comme un compliment.",
            ),
            "Le ton doit être léger, pas ironique et pincé : tu dois avoir l'air vraiment amusé{e}."),
        Recipe("renvoi", "Le retour à l'envoyeur",
            "Tu fais remarquer que l'autre s'intéresse beaucoup à toi. L'attention passe de toi à lui.",
            listOf("Ne réponds pas sur le fond de la pique.", "Parle de l'intérêt que l'autre te porte, ou de son humeur.", "Garde un ton tranquille, presque bienveillant."),
            listOf(
                "Ah, l'intello est arrivé !" to "Je vois que je t'occupe beaucoup l'esprit.",
                "Alors, toujours célibataire ?" to "Toujours. Et toi, toujours aussi curieux ?",
                "T'as encore rangé tes affaires par couleur…" to "Au moins je les retrouve, moi.",
            ),
            "Vise sa curiosité ou son attitude, jamais son physique ou sa vie privée."),
        Recipe("naif", "La question faussement naïve",
            "Tu poses une question simple, comme si tu ne comprenais vraiment pas. L'autre doit expliquer sa pique… et elle perd tout son effet.",
            listOf("Prends un air sincèrement curieux.", "Pose une question courte sur la blague elle-même.", "Attends la réponse en silence."),
            listOf(
                "Ha ha, t'as vu ta coupe ?" to "C'est censé être drôle ?",
                "Ça va, Einstein ?" to "Très bien, merci de demander.",
                "T'es pas drôle." to "Tu veux que je t'explique comment on fait ?",
            ),
            "Pour beaucoup de personnes autistes, c'est la recette la plus naturelle : prendre les mots au pied de la lettre devient une force."),
        Recipe("detache", "Le détachement",
            "Tu montres que la pique ne t'atteint pas du tout, avec une phrase calme et un peu amusée.",
            listOf("Dis « Possible » ou « Je sais », comme une évidence.", "Ajoute une petite phrase qui montre que ça te va très bien.", "Change de sujet ou reprends ce que tu faisais."),
            listOf(
                "T'es nul en sport." to "Je sais. Mon talent est ailleurs.",
                "T'as pas d'amis, hein ?" to "Je les choisis bien, c'est tout.",
                "T'as vraiment aucune vie sociale." to "Si, mais elle est sur invitation.",
            ),
            "C'est la version « repartie » du brouillard : il n'y a rien à quoi s'accrocher."),
        Recipe("note", "Noter la blague",
            "Tu juges la pique comme un critique jugerait un spectacle. Tu passes de cible à juge.",
            listOf("Donne une note, ou un avis de critique.", "Reste neutre, comme un professionnel.", "Ne rajoute rien."),
            listOf(
                "(On imite ta voix.)" to "Pas mal. Mais il manque le charme.",
                "Ha ha, il comprend même pas la blague." to "Je l'ai comprise. Elle n'est juste pas drôle.",
                "Fais pas cette tête, je rigole !" to "D'accord. Préviens-moi quand ce sera drôle.",
            ),
            "Ça marche très bien en groupe : les autres rient de la note, pas de toi."),
        Recipe("blase", "La réponse blasée",
            "La plus simple de toutes : deux ou trois mots qui montrent que la pique ne t'atteint pas. Pas besoin d'être drôle. C'est la stratégie enseignée par le programme PEERS, testé avec des jeunes adultes autistes.",
            listOf("Dis deux ou trois mots, d'un ton vraiment détaché : « Et alors ? », « Ok. », « Si tu le dis. »", "Tu peux hausser les épaules.", "Puis passe à autre chose, ou éloigne-toi tranquillement."),
            listOf(
                "T'as encore mangé seul à midi ?" to "Et alors ?",
                "Ton jeu, c'est un truc de gamin." to "Si tu le dis.",
                "T'as vu comment tu marches ?" to "Ok. Et ?",
            ),
            "Tout est dans le ton : si ta voix tremble ou monte, ça ne marche pas. Entraîne-toi à le dire avec un air ennuyé, presque bâilleur. Ne te moque pas en retour, et ne te justifie pas."),
    )

    fun recipe(id: String) = recipes.first { it.id == id }

    /** Phrases passe-partout : elles marchent contre presque n'importe quelle pique. */
    val jokers = listOf(
        "C'est tout ce que tu as trouvé ?",
        "Je vois que je t'occupe beaucoup l'esprit.",
        "Merci, ça me touche.",
        "Tu te sens mieux, là ?",
        "Possible. Et sinon, ça va ?",
        "C'est censé être drôle ?",
        "Pas mal. Six sur dix.",
        "Tu l'as trouvée tout seul ?",
        "Intéressant.",
        "Je note.",
        "Et alors ?",
        "Si tu le dis.",
    )

    private val G = Riposte.Kind.GOOD
    private val M = Riposte.Kind.TOO_MUCH
    private val F = Riposte.Kind.FLAT

    val piques = listOf(
        Pique("midi", "Un collègue", "T'as encore mangé tout seul à midi ?", listOf(
            Riposte("Et alors ?", G, "blase"),
            Riposte("Au moins je ne suis pas obligé{e} de supporter des gens comme toi.", M),
            Riposte("Euh… oui, mais c'est parce que j'avais du travail, en fait…", F))),
        Pique("gamin", "Ton frère", "Tes jeux vidéo, c'est vraiment un truc de gamin.", listOf(
            Riposte("Si tu le dis.", G, "blase"),
            Riposte("Et toi, ta vie, c'est un truc de raté.", M),
            Riposte("Non mais c'est pas que pour les enfants, il y a plein d'adultes qui… ", F))),
        Pique("demarche", "Un passant", "Eh, t'as vu comment tu marches ?", listOf(
            Riposte("Ok. (Et tu continues ton chemin.)", G, "blase"),
            Riposte("Viens me le dire en face, si t'es un homme !", M),
            Riposte("(Tu t'arrêtes pour lui expliquer que c'est ta façon de marcher.)", F))),
        Pique("cheveux", "Ta cousine", "Tu t'es coiffé{e} avec un pétard ou quoi ?", listOf(
            Riposte("Et alors ? Ça me va.", G, "blase"),
            Riposte("Et toi, t'as vu ta tête ?", M),
            Riposte("Ah bon ? C'est si moche que ça ? Je vais aller me recoiffer…", F))),
        Pique("pull", "Un collègue", "T'as encore mis ton pull de grand-père ?", listOf(
            Riposte("Oui, il te plaît ? Je peux te donner l'adresse.", G, "merci"),
            Riposte("Et toi, t'as vu ta tête ?", M),
            Riposte("Euh… non, il est récent, je l'ai acheté le mois dernier…", F))),
        Pique("bizarre", "Un ami", "T'es vraiment bizarre, toi.", listOf(
            Riposte("Merci, je fais des efforts.", G, "merci"),
            Riposte("Moins que toi, pauvre type.", M),
            Riposte("Pourquoi tu dis ça ? Qu'est-ce que j'ai fait ?", F))),
        Pique("intello", "Un collègue", "Ah, voilà l'intello qui débarque !", listOf(
            Riposte("Je vois que je t'occupe beaucoup l'esprit.", G, "renvoi"),
            Riposte("Mieux vaut ça qu'être un abruti comme toi.", M),
            Riposte("(Tu baisses les yeux sans rien dire.)", F))),
        Pique("robot", "Quelqu'un du groupe", "Tu parles comme un robot.", listOf(
            Riposte("Bip. Analyse terminée : blague pas drôle.", G, "surenchere"),
            Riposte("Et toi comme un débile.", M),
            Riposte("Non, c'est pas vrai, je parle normalement…", F))),
        Pique("amis", "Un camarade", "T'as pas d'amis, hein ?", listOf(
            Riposte("Je les choisis bien, c'est tout.", G, "detache"),
            Riposte("Toi, t'en as seulement parce qu'ils ont peur de toi.", M),
            Riposte("Si… enfin, j'en ai quelques-uns…", F))),
        Pique("lent", "Un collègue", "T'es toujours aussi lent ?", listOf(
            Riposte("Et encore, aujourd'hui je suis en forme.", G, "surenchere"),
            Riposte("Et toi, toujours aussi con ?", M),
            Riposte("Désolé, je vais essayer d'aller plus vite.", F))),
        Pique("celib", "Un cousin, au repas de famille", "Alors, toujours célibataire ?", listOf(
            Riposte("Toujours. Et toi, toujours aussi curieux ?", G, "renvoi"),
            Riposte("Occupe-toi de ta vie minable.", M),
            Riposte("Oui… je sais, c'est nul…", F))),
        Pique("enfant", "Une collègue", "C'est toi qui as fait ce dessin ? On dirait celui d'un enfant de cinq ans.", listOf(
            Riposte("Merci, il a beaucoup de talent, cet enfant.", G, "merci"),
            Riposte("Ferme-la.", M),
            Riposte("Pardon, je vais le refaire.", F))),
        Pique("comprend", "Un ami", "T'as encore raconté un truc que personne comprend.", listOf(
            Riposte("Je fais de la culture générale. C'est gratuit.", G, "surenchere"),
            Riposte("Parce que vous êtes tous trop bêtes.", M),
            Riposte("Désolé, je parle trop…", F))),
        Pique("einstein", "Un camarade", "Ça va, Einstein ?", listOf(
            Riposte("Très bien, merci de demander.", G, "naif"),
            Riposte("Ferme-la, toi.", M),
            Riposte("Je ne suis pas Einstein, j'ai juste répondu à la question…", F))),
        Pique("coupe", "Un camarade", "Ha ha, t'as vu ta coupe ?", listOf(
            Riposte("C'est censé être drôle ?", G, "naif"),
            Riposte("T'as vu la tienne ? On dirait un balai.", M),
            Riposte("Oui… je sais, le coiffeur l'a ratée…", F))),
        Pique("chelou", "Un collègue", "T'es chelou, toi.", listOf(
            Riposte("Chelou comment ? Explique-moi.", G, "naif"),
            Riposte("Et toi t'es moche.", M),
            Riposte("Pardon si je t'ai mis mal à l'aise…", F))),
        Pique("deterre", "Un collègue", "T'as une tête de déterré ce matin.", listOf(
            Riposte("Merci, j'ai travaillé ce look toute la nuit.", G, "merci"),
            Riposte("Toi, c'est tous les jours.", M),
            Riposte("Ah bon ? Ça se voit tant que ça ?", F))),
        Pique("blague", "Quelqu'un du groupe", "Ha ha, regardez-le, il comprend même pas la blague.", listOf(
            Riposte("Je l'ai comprise. Elle n'est juste pas drôle.", G, "note"),
            Riposte("Vous êtes des bouffons.", M),
            Riposte("(Tu ris pour faire comme les autres.)", F))),
        Pique("manger", "Un ami", "Tu manges toujours la même chose, t'es pénible.", listOf(
            Riposte("Quand on a trouvé le meilleur, pourquoi changer ?", G, "surenchere"),
            Riposte("Et toi t'es pénible tout court.", M),
            Riposte("Désolé, je sais que c'est bizarre…", F))),
        Pique("rigole", "Un collègue, après une moquerie", "Fais pas cette tête, je rigole !", listOf(
            Riposte("D'accord. Préviens-moi quand ce sera drôle.", G, "note"),
            Riposte("Tu rigoles, mais tu vas pas rigoler longtemps.", M, note = "Ça ressemble à une menace : c'est toi qui te mets en tort."),
            Riposte("Ah, d'accord, pardon…", F))),
        Pique("competent", "Ton chef, en réunion", "Bon, on va demander à quelqu'un de compétent.", listOf(
            Riposte("Si tu as une critique sur mon travail, je préfère qu'on en parle.", G, note = "Avec un chef, pas d'humour : une réponse calme et sérieuse est la vraie repartie. Elle montre que tu ne te laisses pas faire, sans insolence."),
            Riposte("Bonne idée, cherche-en un dans le miroir.", M, note = "Drôle peut-être, mais avec un supérieur c'est de l'insolence : ça te sera reproché."),
            Riposte("(Tu ne dis rien et tu rougis.)", F))),
        Pique("reveille", "Ta cheffe (tu arrives 5 minutes en retard)", "Ah, tu es enfin réveillé ?", listOf(
            Riposte("Pardon pour le retard.", G, note = "La pique porte sur un vrai retard, et vient d'une cheffe : reconnaître simplement le retard est la réponse la plus solide."),
            Riposte("À peine, je rêve encore de mon augmentation.", M, note = "Avec une supérieure et un vrai retard, la blague passe pour de l'insolence."),
            Riposte("Euh, c'est le bus, et le réveil, et puis il pleuvait, désolé, vraiment…", F, note = "Les longues justifications affaiblissent : une excuse courte suffit."))),
        Pique("inconnu", "Un inconnu dans la rue", "Hé, t'as vu comment t'es habillé ?", listOf(
            Riposte("(Tu continues ton chemin sans répondre.)", G, note = "Avec un inconnu, la meilleure repartie est l'indifférence : il n'y a pas de précédent à éviter, et tu ne sais pas comment il peut réagir."),
            Riposte("Et toi, t'as vu ta gueule ?", M, note = "Provoquer un inconnu peut mal tourner. Ce n'est pas une question d'honneur."),
            Riposte("(Tu t'arrêtes pour lui expliquer pourquoi tu t'habilles comme ça.)", F))),
        Pique("sport", "Un camarade", "T'es nul en sport, mdr.", listOf(
            Riposte("Je sais. Mon talent est ailleurs.", G, "detache"),
            Riposte("Et toi, nul tout court.", M),
            Riposte("J'ai mal au genou, c'est pour ça…", F))),
        Pique("malin", "Un collègue", "Tu fais encore ton malin ?", listOf(
            Riposte("Il faut bien que quelqu'un s'en charge.", G, "surenchere"),
            Riposte("Toi, tu risques pas.", M, note = "Bien trouvé, mais ça vise son intelligence : c'est une insulte déguisée."),
            Riposte("Non non, je voulais pas…", F))),
        Pique("pasdrole", "Un ami", "T'es pas drôle.", listOf(
            Riposte("Normal, je suis en pause.", G, "detache"),
            Riposte("Et toi t'es pas intéressant.", M),
            Riposte("Ah… désolé.", F))),
        Pique("pave", "Dans le groupe de discussion", "Lol t'as encore envoyé un pavé.", listOf(
            Riposte("Version courte pour toi : lis le pavé.", G, "surenchere"),
            Riposte("Apprends à lire.", M),
            Riposte("Pardon, j'écris trop, je supprime.", F))),
        Pique("humour", "Une collègue", "T'as pas d'humour, toi.", listOf(
            Riposte("J'en ai. Il est juste exigeant.", G, "detache"),
            Riposte("Ton humour est aussi nul que toi.", M),
            Riposte("Si, si, j'ai de l'humour, je te jure…", F))),
        Pique("yeux", "Un camarade", "Pourquoi tu regardes jamais les gens dans les yeux ? T'as un truc à cacher ?", listOf(
            Riposte("Non. Je fonctionne comme ça, et ça me va très bien.", G, "detache"),
            Riposte("Parce que ta tête me dégoûte.", M),
            Riposte("Désolé, j'essaie, je vais faire des efforts…", F))),
        Pique("couleur", "Ton frère ou ta sœur", "T'as encore rangé tes affaires par couleur, psychopathe.", listOf(
            Riposte("Au moins je les retrouve, moi.", G, "renvoi"),
            Riposte("Et toi t'es une ordure.", M),
            Riposte("C'est pas grave, je vais les mélanger.", F))),
        Pique("rien", "Un collègue", "Ça doit être reposant d'être toi, tu fais rien.", listOf(
            Riposte("C'est tout un art. Je donne des cours, si tu veux.", G, "surenchere"),
            Riposte("Toi, tu brasses de l'air toute la journée.", M),
            Riposte("Si, je travaille ! Regarde, j'ai fait ça, et ça, et ça…", F))),
        Pique("trains", "Un ami", "T'as encore parlé de trains pendant une heure !", listOf(
            Riposte("Une heure ? J'en étais encore à l'introduction.", G, "surenchere"),
            Riposte("Et toi de ta vie nulle.", M),
            Riposte("Pardon, je sais que c'est ennuyeux…", F))),
        Pique("avis", "Un collègue", "Qui t'a demandé ton avis ?", listOf(
            Riposte("Personne. C'est cadeau.", G, "surenchere"),
            Riposte("Pas toi, vu que t'en as jamais, d'avis.", M),
            Riposte("Pardon, je me tais.", F))),
        Pique("imitation", "Quelqu'un du groupe", "(Il imite ta voix devant tout le monde.)", listOf(
            Riposte("Pas mal. Mais il manque le charme.", G, "note"),
            Riposte("Pousse-toi, clown.", M),
            Riposte("Arrête… s'il te plaît… arrête…", F, note = "Supplier donne du pouvoir à l'autre. Un « Stop. » ferme et court serait aussi une bonne réponse."))),
        Pique("vie", "Un collègue", "T'as vraiment aucune vie sociale.", listOf(
            Riposte("Si, mais elle est sur invitation.", G, "detache"),
            Riposte("Mieux vaut pas en avoir que d'avoir la tienne.", M),
            Riposte("Si… enfin… j'essaie…", F))),
        Pique("prof", "Un ami", "Toi et tes règles, t'es pire qu'un prof.", listOf(
            Riposte("Je prends ça comme un compliment.", G, "merci"),
            Riposte("Et toi, pire qu'un gamin.", M),
            Riposte("Désolé, je vais être moins strict.", F))),
    )

    /** Ce qu'on dit de chaque type de réponse quand la pique n'a pas de remarque particulière. */
    fun feedback(r: Riposte): String = r.note ?: when (r.kind) {
        Riposte.Kind.GOOD -> r.recipe?.let { "Recette : ${recipe(it).name}. ${recipe(it).principle}" } ?: "Bonne réponse."
        Riposte.Kind.TOO_MUCH -> "Trop méchant : tu vises la personne. C'est toi qui passes pour l'agresseur, et ça fait monter les choses."
        Riposte.Kind.FLAT -> "Tu te justifies ou tu t'excuses : l'autre a gagné l'échange et pourra recommencer."
    }
}
