package com.discolow.bouclier.data

/**
 * « La loi » : ce que dit la loi française, en clair.
 * Informations générales, pas un avis juridique ; les montants sont des maximums prévus par les textes.
 */
object Rights {
    val all = listOf(
        article("toujours", "Ce que tu as toujours le droit de faire", "Les gestes de défense que personne ne peut te reprocher.") {
            p("Face à une insulte, une moquerie ou du harcèlement, tu as le droit de :")
            bullets(
                "Dire non, dire stop, et le répéter.",
                "Ne pas rire, ne pas répondre, ne pas te justifier.",
                "Partir, raccrocher, bloquer quelqu'un.",
                "Dire tout haut ce qui se passe (« Tu viens de m'insulter »).",
                "Demander à des témoins ce qu'ils ont vu, et noter leurs noms.",
                "Garder des preuves : captures d'écran des messages reçus, mails, notes datées.",
                "En parler à qui tu veux : proches, médecin, responsable, RH, école.",
                "Signaler les faits, faire une main courante ou porter plainte.",
                "Te protéger physiquement si on t'attaque (voir « Violences et légitime défense »).",
            )
            h("Ce qui se retournerait contre toi")
            avoid(
                "Répondre par des coups à des paroles, même très blessantes.",
                "Menacer en retour (« je vais te tuer », « tu vas voir ») : c'est un délit, même sous le coup de la colère.",
                "Insulter en retour par écrit, surtout en public (réseaux sociaux).",
                "Publier des informations privées sur la personne pour te venger.",
            )
            tip("Enregistrer quelqu'un en cachette peut être une atteinte à la vie privée. Devant le juge pénal, une victime peut parfois l'utiliser comme preuve, mais demande conseil avant (France Victimes : 116 006). Les captures des messages que tu as reçus, elles, ne posent pas de problème.")
        },

        article("injure", "L'injure", "Un mot ou une expression qui t'insulte, sans t'accuser d'un fait précis.") {
            p("Une injure, c'est une « expression outrageante, terme de mépris ou invective » qui ne repose sur aucun fait précis. Exemples : un gros mot, « débile », « attardé », « sale [quelque chose] ».")
            h("Injure en privé (non publique)")
            p("Dite seulement à toi, ou dans un cercle fermé (message privé, groupe restreint) : c'est une contravention, jusqu'à 38 € d'amende. Si l'injure vise ton handicap (par exemple ton autisme), ton origine, ton sexe ou ton orientation, l'amende peut aller jusqu'à 1 500 €.")
            h("Injure en public")
            p("Dite devant des personnes qui ne forment pas un cercle fermé, dans la rue, ou publiée sur internet de façon visible : c'est un délit, jusqu'à 12 000 € d'amende. Si elle vise le handicap, l'origine, le sexe ou l'orientation : jusqu'à 1 an de prison et 45 000 € d'amende.")
            warn("Le délai pour agir est court : 3 mois après les faits en général, 1 an si l'injure vise ton handicap, ton origine, ton sexe ou ton orientation. Note la date dans le carnet.")
            h("Et si on répond à une insulte par une insulte ?")
            p("La loi prévoit une « excuse de provocation » : une injure qui répond à une provocation peut ne pas être punie. Mais répondre sur le même ton fait monter les choses et te met au même niveau devant les témoins. Les cartes proposent des réponses plus efficaces.")
            p("Textes : loi du 29 juillet 1881 (articles 29 et 33), Code pénal (articles R621-2 et R625-8-1).")
        },

        article("diffamation", "La diffamation", "Quand on t'accuse d'un fait précis qui atteint ta réputation.") {
            p("La diffamation, c'est affirmer un fait précis qui porte atteinte à ton honneur ou à ta réputation. Exemples : « Il a volé dans la caisse », « Elle a été virée pour faute », « Il frappe ses enfants ». Le fait doit être assez précis pour pouvoir être vérifié.")
            bullets(
                "En privé (non publique) : contravention, jusqu'à 38 € d'amende (1 500 € si elle vise le handicap, l'origine, le sexe ou l'orientation).",
                "En public ou sur internet : délit, jusqu'à 12 000 € d'amende (1 an de prison et 45 000 € si elle vise le handicap, l'origine, le sexe ou l'orientation).",
            )
            p("La personne poursuivie peut se défendre en prouvant que c'est vrai, ou qu'elle était de bonne foi.")
            warn("Délai : 3 mois après la publication ou les paroles (1 an si elle est discriminatoire). Garde des captures avec la date.")
            p("Textes : loi du 29 juillet 1881 (articles 29 et 32), Code pénal (article R621-1).")
        },

        article("menaces", "Les menaces", "Quand on te menace de te faire du mal.") {
            p("Menacer quelqu'un de lui faire du mal (coups, mort, s'en prendre à ses proches ou à ses biens) est puni, surtout si la menace est répétée ou écrite.")
            bullets(
                "Menace de violence répétée, ou écrite (message, dessin, image) : jusqu'à 6 mois de prison et 7 500 € d'amende.",
                "Menace de mort répétée ou écrite : jusqu'à 3 ans de prison et 45 000 € d'amende.",
                "Menace avec un ordre (« Si tu ne fais pas ça, je te frappe ») : jusqu'à 3 ans de prison et 45 000 € d'amende, même dite une seule fois.",
            )
            tip("Garde les messages, ne réponds pas par une menace, et note les témoins. Tu peux porter plainte au commissariat ou à la gendarmerie.")
            p("Textes : Code pénal, articles 222-17 et 222-18.")
        },

        article("harcelement", "Le harcèlement", "Quand ça se répète et que ça abîme ta vie.") {
            p("Le harcèlement, ce sont des propos ou des comportements répétés qui dégradent tes conditions de vie : ta santé, ton moral, ton travail. Chaque fait pris seul peut paraître petit ; c'est la répétition qui fait le harcèlement.")
            h("Au travail")
            p("Le harcèlement moral au travail est puni jusqu'à 2 ans de prison et 30 000 € d'amende. L'employeur a l'obligation de protéger la santé de ses salariés et de faire cesser le harcèlement dès qu'il en est informé. Il est interdit de sanctionner un salarié parce qu'il a signalé un harcèlement de bonne foi.")
            h("Ailleurs (voisinage, famille, école, en ligne…)")
            p("Puni jusqu'à 1 an de prison et 15 000 € d'amende, et jusqu'à 2 ans et 30 000 € quand c'est en ligne, quand la victime est vulnérable (par exemple à cause d'un handicap), ou quand il y a de graves conséquences pour la santé.")
            h("Le harcèlement en groupe")
            p("Quand plusieurs personnes s'en prennent à toi, même si chacune n'a agi qu'une fois, c'est aussi du harcèlement (par exemple un « raid » sur les réseaux sociaux).")
            h("Ce qui t'aide à agir")
            bullets(
                "Un carnet daté : chaque fait, les mots exacts, les témoins.",
                "Les messages et mails, en captures.",
                "Un certificat médical si ta santé en souffre (sommeil, anxiété…).",
                "Au travail : écrire à l'employeur, voir le médecin du travail, les représentants du personnel, l'inspection du travail.",
                "À l'école : CPE, direction, 3020 (Non au harcèlement), 3018 si c'est en ligne.",
            )
            p("Textes : Code pénal, articles 222-33-2 et 222-33-2-2 ; Code du travail, articles L1152-1 à L1152-4 et L4121-1.")
        },

        article("violences", "Violences et légitime défense", "Ce que la loi te permet si on t'attaque physiquement.") {
            p("Toute violence est punie, même sans blessure visible : une gifle, une bousculade volontaire, un crachat. Les peines dépendent des blessures et des circonstances (arme, plusieurs auteurs, victime vulnérable…).")
            h("La légitime défense")
            p("Si quelqu'un t'attaque (toi ou une autre personne), tu as le droit de te défendre. Pour que ce soit reconnu comme de la légitime défense, ta défense doit être :")
            bullets(
                "Immédiate : pendant l'attaque, pas après.",
                "Nécessaire : il n'y avait pas d'autre moyen raisonnable de t'en sortir (par exemple partir).",
                "Proportionnée : juste ce qu'il faut pour arrêter l'attaque, pas plus.",
            )
            warn("Des paroles, même une insulte très grave ou une humiliation, ne justifient jamais des coups. Frapper quelqu'un qui t'a insulté{e}, ou qui s'en va, ou qui a arrêté, c'est de la violence, pas de la défense.")
            h("Après une agression")
            bullets(
                "Mets-toi en sécurité, appelle le 17 ou le 112 si besoin.",
                "Fais constater tes blessures par un médecin (certificat avec « ITT »).",
                "Note les témoins, l'heure, le lieu.",
                "Porte plainte.",
            )
            p("Texte : Code pénal, article 122-5.")
        },

        article("plainte", "Main courante et plainte", "Comment faire, étape par étape.") {
            h("La main courante")
            p("C'est une déclaration enregistrée au commissariat (ou une « déclaration » en gendarmerie). Elle ne lance pas de poursuites, mais elle date les faits et peut servir de preuve plus tard. Utile pour un début de harcèlement.")
            h("La plainte")
            p("Elle demande à la justice de poursuivre l'auteur. Tu peux la déposer :")
            bullets(
                "Dans n'importe quel commissariat ou gendarmerie. Les policiers et gendarmes sont obligés de l'enregistrer.",
                "En préparant une pré-plainte en ligne (sur service-public.fr), puis en allant la signer sur rendez-vous.",
                "Par courrier au procureur de la République du tribunal de ton lieu de résidence.",
            )
            h("Ce qu'il faut apporter")
            bullets("Ta pièce d'identité.", "Le carnet des faits (dates, mots exacts, lieux).", "Les captures d'écran, mails, messages.", "Les noms des témoins.", "Un certificat médical s'il y en a un.")
            tip("Tu peux être accompagné{e}. France Victimes (116 006, appel gratuit, tous les jours) aide gratuitement à préparer une plainte.")
            tip("Si parler est difficile pour toi au moment de la plainte, tu peux apporter un texte écrit qui résume tout, et le donner à lire.")
        },

        article("handicap", "Autisme, handicap et discrimination", "Quand on s'en prend à toi à cause de ton autisme.") {
            p("L'autisme est reconnu comme un handicap par la loi, même sans déficience intellectuelle et même si tu n'as pas de reconnaissance officielle (RQTH, MDPH).")
            bullets(
                "Une insulte ou une diffamation qui vise ton handicap est plus lourdement punie (voir « L'injure »).",
                "Être traité{e} moins bien à cause de ton autisme (embauche, travail, logement, service) est une discrimination, punie par la loi.",
                "Le harcèlement d'une personne vulnérable du fait d'un handicap est plus lourdement puni.",
                "Au travail, tu peux demander des aménagements raisonnables de ton poste.",
            )
            tip("Le Défenseur des droits peut t'aider gratuitement en cas de discrimination : 09 69 39 00 00, ou un délégué près de chez toi.")
        },

        article("numeros", "Numéros utiles", "Qui appeler, et pour quoi.") {
            bullets(
                "17 — Police ou gendarmerie, en cas de danger immédiat.",
                "112 — Numéro d'urgence européen, depuis n'importe quel téléphone.",
                "114 — Urgence par SMS, si tu ne peux pas parler (surcharge, mutisme, danger si on t'entend).",
                "3117 (ou SMS au 31177) — Sûreté dans les trains, le métro et le RER : si on t'agresse ou te suit dans les transports.",
                "3919 — Violences dans le couple ou la famille (gratuit, anonyme, 24 h/24).",
                "116 006 — France Victimes : aide gratuite aux victimes, tous les jours.",
                "3018 — Cyberharcèlement et violences en ligne (gratuit, anonyme), surtout pour les jeunes.",
                "3020 — Harcèlement à l'école.",
                "09 69 39 00 00 — Défenseur des droits (discriminations).",
                "3114 — Prévention du suicide, si tu as des idées noires (24 h/24).",
            )
            warn("Si tu penses à te faire du mal ou que ça devient trop lourd, appelle le 3114. Tu n'as pas à traverser ça seul{e}.")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
