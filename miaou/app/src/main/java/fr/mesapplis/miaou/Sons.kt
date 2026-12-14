package fr.mesapplis.miaou

/**
 * Le répertoire vocal du chat utilisé par Miaou.
 *
 * Classement et sens tirés des études sur la communication du chat (voir [Sources]) :
 * sons « bouche fermée » (ronronnement, trille), « bouche qui s'ouvre puis se ferme » (miaou)
 * et « bouche ouverte et tendue » (grognement, feulement), d'après Bradshaw & Cameron-Beaumont.
 */
enum class Son(
    val nom: String,
    val onomatopee: String,
    /** Dans quelles situations le chat l'utilise. */
    val quand: String,
    /** Ce qu'en disent les études (court, sans jargon). */
    val science: String,
    val couleur: Int,
) {
    MIAOU(
        "Miaou", "mi-aaa-ou",
        "Presque uniquement pour parler aux humains : pour demander (à manger, une porte, de l'attention) ou pour saluer.",
        "Entre chats adultes, le miaou est rare : c'est surtout un son « pour nous ». Sa mélodie compte : " +
            "il monte à la fin quand le chat est content ou demande quelque chose, il descend quand il est stressé ou mécontent " +
            "(Schötz et coll.). Plus il est long et grave, plus les humains le trouvent pressant (Nicastro).",
        0xFFF08A24.toInt(),
    ),
    TRILLE(
        "Trille", "brrrrp",
        "Pour dire bonjour, accueillir quelqu'un, ou inviter à le suivre (souvent vers la gamelle). La mère l'utilise avec ses chatons.",
        "Un son court, bouche fermée, roulé comme un « r », à la mélodie montante. C'est un signal amical de contact et de salutation " +
            "(Bradshaw & Cameron-Beaumont ; Schötz).",
        0xFF2EA98B.toInt(),
    ),
    RONRON(
        "Ronronnement", "rrrrr… rrrrr…",
        "Quand le chat est détendu, câlin, au repos près de quelqu'un. (Il ronronne aussi parfois quand il a mal, pour s'apaiser.)",
        "Un son grave et régulier, environ 25 vibrations par seconde, produit à l'inspiration comme à l'expiration (Peters).",
        0xFF8A6CE0.toInt(),
    ),
    RONRON_DEMANDE(
        "Ronron qui réclame", "rrrr-iii-rrrr",
        "Le ronronnement « de sollicitation » : le matin, près de la gamelle, pour obtenir à manger.",
        "On y entend un petit cri aigu caché dans le ronron, qui rappelle les pleurs d'un bébé. Les humains le trouvent plus urgent " +
            "et moins agréable qu'un ronron ordinaire, même sans savoir pourquoi (McComb et coll., 2009).",
        0xFFB05CD6.toInt(),
    ),
    PEPIEMENT(
        "Pépiement", "piip !",
        "Un petit cri bref et aigu, quand le chat est excité par un jeu ou une proie.",
        "Proche du chant d'un oiseau, souvent mêlé au claquètement quand le chat voit une proie qu'il ne peut pas attraper (Schötz).",
        0xFF3D9BE9.toInt(),
    ),
    CLAQUETTEMENT(
        "Claquètement", "ek-ek-ek-ek",
        "Devant un oiseau à la fenêtre, une mouche, un jouet : la mâchoire claque très vite.",
        "Un signe d'excitation de chasse, peut-être de frustration. Les chercheurs en débattent encore (Schötz).",
        0xFF1F7FD1.toInt(),
    ),
    MIAULEMENT_PLAINTIF(
        "Miaulement plaintif", "miaaaaaa-ouuu",
        "Long et descendant : le chat est inquiet, se sent perdu, a peur ou mal (chez le vétérinaire, enfermé, seul).",
        "Dans les situations stressantes (visite chez le vétérinaire), les miaous deviennent plus longs et leur mélodie descend " +
            "(Schötz et coll.). Les miaous d'un chat isolé dans un lieu inconnu se reconnaissent même par ordinateur (Ntalampiras et coll., 2019).",
        0xFF5B7BB5.toInt(),
    ),
    GROGNEMENT(
        "Grognement", "grrrrrr",
        "Pour avertir : « ne t'approche pas », « c'est à moi ». Souvent juste avant le feulement.",
        "Un son grave et rauque, bouche entrouverte et tendue : le chat se fait paraître plus gros et plus dangereux " +
            "(Bradshaw & Cameron-Beaumont ; Tavernier et coll., 2020).",
        0xFFB5482E.toInt(),
    ),
    FEULEMENT(
        "Feulement", "khhhhhh !",
        "Le chat a peur ou se sent menacé : il souffle, dents visibles, oreilles plaquées. C'est un dernier avertissement.",
        "Ce n'est pas une voix mais de l'air chassé avec force. Il imiterait le sifflement d'un serpent, ce qui ferait reculer " +
            "l'adversaire (Bradshaw & Cameron-Beaumont).",
        0xFFD6452B.toInt(),
    ),
    CLIGNEMENT(
        "Clignement lent", "(les yeux se ferment doucement)",
        "Sans un bruit : le chat ferme lentement les yeux en vous regardant. C'est le « sourire » du chat.",
        "Une expérience a montré que les chats répondent aux clignements lents des humains par des clignements lents, " +
            "et s'approchent plus volontiers d'un inconnu qui leur cligne lentement des yeux (Humphrey et coll., 2020).",
        0xFF4A9E5C.toInt(),
    ),
}

/** Les études sur lesquelles s'appuie Miaou. */
object Sources {
    val liste = listOf(
        "Schötz S. (2018). The Secret Language of Cats. HarperCollins. — Linguiste et phonéticienne à l'université de Lund (Suède), " +
            "elle a classé les sons du chat et étudié leur mélodie (projet « Meowsic »).",
        "Schötz S., van de Weijer J., Eklund R. (2019). Melody matters: an acoustic study of domestic cat meows in six contexts " +
            "and four mental states. PeerJ Preprints. — Les miaous montent dans les situations agréables (nourriture) et descendent " +
            "dans les situations stressantes (vétérinaire).",
        "Nicastro N. (2004). Perceptual and acoustic evidence for species-level differences in meow vocalizations by domestic cats " +
            "(Felis catus) and African wild cats (Felis silvestris lybica). Journal of Comparative Psychology. — Les miaous courts et aigus " +
            "plaisent plus aux humains ; les longs et graves paraissent pressants.",
        "McComb K., Taylor A. M., Wilson C., Charlton B. D. (2009). The cry embedded within the purr. Current Biology. — " +
            "Le ronronnement de sollicitation contient un cri aigu qui le rend urgent pour l'oreille humaine.",
        "Humphrey T., Proops L., Forman J., Spooner R., McComb K. (2020). The role of cat eye narrowing movements in cat–human " +
            "communication. Scientific Reports. — Le clignement lent, un signal positif entre chats et humains.",
        "Ntalampiras S., Ludovico L. A., Presti G. et coll. (2019). Automatic classification of cat vocalizations emitted in " +
            "different contexts. Animals. — Les miaous « attente de nourriture », « brossage » et « isolement » sont différents " +
            "et reconnaissables.",
        "Bradshaw J., Cameron-Beaumont C. (2000). The signalling repertoire of the domestic cat and its undomesticated relatives. " +
            "In: The Domestic Cat: The Biology of its Behaviour. Cambridge University Press. — Le classement des sons du chat selon " +
            "la bouche (fermée, qui s'ouvre, ouverte).",
        "Tavernier C., Ahmed S., Houpt K. A., Yeon S. C. (2020). Feline vocal communication. Journal of Veterinary Science. — " +
            "Une synthèse de ce que l'on sait des sons du chat.",
        "Peters G. (2002). Purring and similar vocalizations in mammals. Mammal Review. — Le ronronnement, à l'inspiration " +
            "et à l'expiration, autour de 25 vibrations par seconde.",
    )
}
