package com.discolow.bouclier.data

/** « Répliquer » : les techniques de réponse, avec des phrases toutes prêtes. */
object Techniques {
    val all = listOf(
        article("echelle", "L'échelle de réponse", "Répondre juste assez fort : ni trop peu (précédent), ni trop (escalade).") {
            p("Face à une attaque, il y a plusieurs marches. On commence en bas, et on monte d'une marche seulement si l'attaque continue. Chaque marche est plus ferme, jamais plus violente.")
            h("Marche 1 — Le signal")
            p("Une réponse courte qui montre que tu as vu et que tu n'apprécies pas.")
            say("Je ne trouve pas ça drôle.", "Pardon ?")
            h("Marche 2 — La limite")
            p("Tu dis clairement ce que tu n'acceptes pas.")
            say("Stop. Ne me parle pas comme ça.")
            h("Marche 3 — La conséquence")
            p("Tu annonces ce que tu feras si ça continue, et tu le fais.")
            say("Si ça recommence, j'en parlerai à [responsable].")
            h("Marche 4 — La trace écrite")
            p("Un message ou un mail qui résume les faits et demande que ça s'arrête. Garde-en une copie.")
            h("Marche 5 — Le signalement")
            p("Responsable, RH, école, médecin du travail, puis main courante ou plainte si nécessaire.")
            warn("Si tu es en danger (menace, coups), saute toutes les marches : mets-toi en sécurité et appelle le 17 ou le 112.")
        },

        article("disque", "Le disque rayé", "Répéter la même phrase calmement, sans se laisser entraîner.") {
            p("Tu choisis une phrase courte et tu la répètes, mot pour mot, quoi que l'autre dise. Tu ne réponds pas à ses arguments, tu ne te justifies pas.")
            h("Quand l'utiliser")
            bullets("Quelqu'un insiste pour que tu acceptes quelque chose.", "On essaie de t'embrouiller avec des arguments.", "On te demande de te justifier encore et encore.")
            h("Exemple")
            say("— Allez, tu peux bien me rendre ce service.", "Non, je ne peux pas.", "— Mais pourquoi ? Ça te prend cinq minutes !", "Je comprends. Je ne peux pas.", "— T'es vraiment pas sympa.", "Je comprends. Je ne peux pas.")
            avoid("Changer de phrase à chaque fois (ça ouvre une discussion).", "Donner une raison : l'autre va la démonter.", "Monter le ton : garde le même calme à chaque répétition.")
            tip("Cette technique est particulièrement adaptée quand on a du mal à trouver ses mots sous le stress : une seule phrase suffit.")
        },

        article("brouillard", "Le brouillard", "Ne rien donner à quoi s'accrocher.") {
            p("Tu acceptes une petite part de vrai (ou de possible) dans ce que dit l'autre, sans te défendre et sans changer ce que tu fais. La critique traverse comme dans du brouillard.")
            h("Exemples")
            say("— T'es vraiment bizarre.", "C'est possible.", "— Tu t'habilles comme un vieux.", "Peut-être. Ça me plaît comme ça.", "— T'es toujours tout seul.", "Souvent, oui. Et alors ?")
            h("Pourquoi ça marche")
            p("La moquerie attend que tu te défendes, que tu te vexes ou que tu nies. Le brouillard ne donne aucune de ces réactions : l'autre n'a plus rien à exploiter.")
            avoid("Dire « oui » d'un air triste : ça sonne comme une défaite. Le ton doit être léger, détaché.")
        },

        article("nommer", "Nommer les faits", "Décrire tout haut ce qui se passe.") {
            p("Tu décris ce que l'autre fait, comme un commentateur neutre. Ça rend visible un comportement qui comptait sur le flou.")
            say("Tu viens de me couper la parole pour la troisième fois.", "Tu te moques de moi devant tout le monde.", "Tu m'as insulté{e}.")
            h("Pourquoi ça marche")
            bullets("La personne ne peut plus prétendre que ce n'était rien.", "Les témoins entendent clairement les faits.", "Tu ne l'insultes pas : tu restes irréprochable.")
            tip("Pour les personnes autistes, c'est souvent une technique naturelle : on dit les choses comme elles sont. Ici, c'est une force.")
        },

        article("miroir", "La question-miroir", "Renvoyer la responsabilité à l'autre avec une question.") {
            p("Plutôt que de te défendre, tu poses une question calme qui oblige l'autre à assumer ou à reculer.")
            say("Pourquoi tu dis ça ?", "Tu peux répéter ?", "Qu'est-ce que tu cherches à faire ?", "Explique-moi ce qui est drôle.", "Tu attends quoi de moi, là ?")
            h("Comment la poser")
            bullets("Avec une vraie curiosité, pas d'ironie.", "Puis tais-toi et attends : le silence fait partie de la technique.", "Quelle que soit la réponse, tu peux conclure par « D'accord. » et passer à autre chose.")
        },

        article("non", "Dire non sans se justifier", "« Non » est une phrase complète.") {
            p("Tu n'as pas à prouver que tu as une bonne raison de refuser. Chaque justification donne à l'autre un argument à contester.")
            say("Non, merci.", "Non, je ne peux pas.", "Ça ne va pas être possible.", "Je préfère ne pas le faire.")
            h("Si tu veux adoucir")
            say("Merci d'avoir pensé à moi, mais non.", "Je ne peux pas, mais je te souhaite de trouver quelqu'un.")
            avoid("« Je ne sais pas trop… » : ça sonne comme un oui à convaincre.", "Mentir pour refuser : si le mensonge est découvert, tu perds en crédibilité.", "T'excuser plusieurs fois.")
        },

        article("desc", "La limite avec conséquence (DESC)", "Une méthode en quatre temps pour une demande claire.") {
            p("DESC est une méthode utilisée en thérapie et en formation pour formuler une limite sans attaquer. Elle marche très bien à l'oral comme à l'écrit.")
            h("D — Décrire les faits")
            say("Ce matin, devant l'équipe, tu as dit que mon travail était « nul ».")
            h("E — Exprimer ce que ça te fait")
            say("Je l'ai trouvé humiliant.")
            h("S — Spécifier ce que tu demandes")
            say("Si tu as une critique sur mon travail, dis-la-moi en privé et précisément.")
            h("C — Conséquence")
            say("Comme ça, je pourrai corriger. Si ça se reproduit, j'en parlerai à notre responsable.")
            tip("Tu peux préparer ta phrase DESC à l'avance et l'écrire dans « Mes phrases ». La lire sur ton téléphone pendant que tu parles est tout à fait possible.")
        },

        article("partir", "Partir dignement", "Quitter une situation n'est pas fuir.") {
            p("Partir est une réponse à part entière, surtout si tu sens que tu vas exploser ou te figer (« shutdown »). Ce qui compte, c'est la manière.")
            h("Comment faire")
            bullets(
                "Dis une phrase de sortie, calmement : elle montre que c'est TA décision.",
                "Marche normalement, sans courir ni te retourner.",
                "Plus tard, si tu veux, reviens sur la situation (fiche suivante).",
            )
            say("Je ne continue pas cette conversation.", "On en reparlera quand tu seras calme.", "J'ai dit ce que j'avais à dire.")
            tip("Si tu sens la surcharge monter, partir avant de craquer est une excellente stratégie. Tu protèges ton image et ta santé.")
        },

        article("apres", "Revenir sur une situation", "Tu as trouvé la réponse trop tard ? Tu peux encore la donner.") {
            p("Beaucoup de personnes autistes comprennent ce qui s'est passé seulement après coup, ou se figent sur le moment. Ce n'est pas trop tard : on peut revenir sur une situation des heures ou des jours après.")
            h("Une phrase pour revenir")
            say("Hier, tu as dit [mots]. Sur le moment je n'ai pas réagi, mais je ne l'accepte pas. Je te demande de ne pas recommencer.")
            h("Pourquoi c'est efficace")
            bullets(
                "Tu es calme et préparé{e} : ta parole a plus de poids.",
                "Ça montre que tu n'oublies pas : le précédent ne s'installe pas.",
                "La personne comprend que ce n'était pas « passé ».",
            )
            tip("Prépare ta phrase par écrit (dans « Mes phrases »), puis va voir la personne en privé.")
        },

        article("preparer", "Préparer ses phrases", "Avoir ses réponses prêtes, pour ne pas chercher ses mots.") {
            p("Sous le stress, il est difficile d'improviser. Les situations difficiles se répètent souvent (la même personne, le même genre de remarque) : on peut donc préparer ses réponses.")
            h("Comment faire")
            bullets(
                "Repense à une situation récente. Note ce qui a été dit.",
                "Choisis une réponse courte dans les cartes ou les fiches, et adapte-la avec tes mots.",
                "Mets-la en favori (l'étoile sur les cartes) ou écris-la dans « Mes phrases ».",
                "Répète-la à voix haute plusieurs fois, idéalement devant un miroir.",
            )
            tip("Trois ou quatre phrases bien connues valent mieux que vingt phrases à moitié retenues.")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
