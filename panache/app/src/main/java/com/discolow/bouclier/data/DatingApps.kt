package com.discolow.bouclier.data

import java.text.Normalizer

/**
 * Les applis de rencontre : profil, messages, rendez-vous, silences, arnaques.
 * L'écrit est souvent un avantage pour les personnes autistes : on y prend le temps de répondre.
 */
object Dating {
    val all = listOf(
        article("demarrer", "Bien démarrer", "Choisir son appli, comprendre comment elle marche, et ne pas s'y user.") {
            p("Sur une appli, tout le monde est là pour rencontrer quelqu'un. Pour une personne autiste, c'est un vrai avantage : pas besoin de deviner si elle est disponible, et l'écrit te laisse le temps de réfléchir avant de répondre.")
            h("Choisir l'appli")
            bullets(
                "Les applis à « swipe » (on fait défiler des photos) : beaucoup de monde, mais tout se joue sur les photos.",
                "Les applis avec des profils détaillés et des questions : moins de monde, mais plus de choses à lire et sur quoi rebondir. C'est souvent plus facile quand on aime les choses claires.",
                "Lis ce que l'appli dit d'elle-même : rencontres sérieuses, amitié, aventures… Choisis celle qui correspond à ce que tu cherches.",
            )
            h("Ce qui est normal")
            p("Pour un homme, avoir peu de matchs est le fonctionnement normal de ces applis : une étude sur Tinder a trouvé qu'un « like » d'homme donnait un match environ une fois sur cent ou moins. Ce n'est pas un jugement sur toi.")
            tip("Plutôt que de tout « liker » pour avoir plus de matchs, choisis des profils qui t'intéressent vraiment : tu auras des choses à leur dire, et tes conversations seront meilleures.")
            h("Tes règles à toi")
            bullets(
                "Un moment fixe, et une durée limitée : par exemple 20 minutes le soir.",
                "Des notifications coupées, pour ne pas être dérangé{e} toute la journée.",
                "Une pause d'une semaine dès que ça te pèse.",
            )
            sources("tinder", "autisme-applis")
        },

        article("photos", "Les photos", "Ce qui donne envie de te parler, et ce qui fait passer au profil suivant.") {
            p("Sur la plupart des applis, elle voit tes photos avant tout le reste. Elles doivent répondre à deux questions : à quoi tu ressembles vraiment, et quel genre de vie tu as.")
            h("Le bon ensemble : 4 à 6 photos")
            bullets(
                "La première : ton visage seul, net, en lumière du jour, avec un vrai sourire.",
                "Une photo où on te voit en entier.",
                "Une ou deux photos en pleine activité : ta passion, un voyage, un sport, un instrument.",
                "Une photo avec des amis, mais pas en première position (elle doit savoir qui tu es).",
                "Des photos récentes : moins d'un an ou deux. Elle doit te reconnaître au rendez-vous.",
            )
            h("À éviter")
            avoid(
                "Les lunettes de soleil ou la casquette sur toutes les photos : on ne voit pas tes yeux.",
                "Les photos de groupe en premier : elle ne sait pas lequel est toi.",
                "Le selfie torse nu dans la salle de bain, ou la photo avec ta voiture.",
                "Les photos floues, trop sombres, ou recadrées sur une ex.",
                "Les filtres et les retouches : la différence se verra au premier rendez-vous.",
            )
            tip("Demande à une personne de confiance (une sœur, une amie, un collègue) de choisir parmi tes photos : on a du mal à juger les siennes.")
            sources("profils-vrais")
        },

        article("profil", "Ton texte de profil", "Quelques phrases précises valent mieux qu'une longue liste. Et la question de l'autisme.") {
            p("Ton texte sert à une chose : lui donner un sujet pour t'écrire. Les phrases générales (« j'aime voyager, les sorties et les bons restos ») ne l'aident pas : tout le monde les écrit. Un détail précis, si.")
            h("Une structure simple")
            bullets(
                "Ce que tu aimes faire, avec un détail précis.",
                "Un trait de caractère, si possible avec une pointe d'humour.",
                "Ce que tu cherches, honnêtement.",
                "Une question ou une invitation, pour lui donner une porte d'entrée.",
            )
            say("Je passe mes dimanches à randonner ou à tester des recettes de ramen (la dernière était presque mangeable). Je suis direct et fidèle en amitié. Je cherche une relation sérieuse. Dis-moi quel livre tu emporterais sur une île déserte.")
            h("Ce qu'en pensent les gens")
            ok("Dire ce que tu cherches", "Une relation sérieuse, des rencontres pour voir… C'est honnête, et ça évite les malentendus des deux côtés.")
            bad("Faire la liste de ce que tu ne veux pas", "« Pas de prise de tête, pas de menteuses » donne une image négative et amère.")
            bad("Mentir sur ta taille, ton âge ou ta situation", "Elle le découvrira au rendez-vous, et la confiance sera cassée dès le début.")
            h("Parler de ton autisme ?")
            p("C'est ton choix, et il n'y a pas de bonne réponse. Le dire dans le profil filtre les personnes fermées et t'évite d'avoir à l'annoncer plus tard. Mais certaines passeront au profil suivant à cause de préjugés, sans te connaître.")
            p("Une voie intermédiaire : décrire tes traits sans le mot, puis en parler une fois la conversation lancée ou au rendez-vous.")
            say("Je suis quelqu'un de direct : je préfère les messages clairs aux sous-entendus.")
            tip("L'onglet « Écrire mon profil » t'aide à rédiger ton texte, étape par étape.")
            sources("profils-vrais", "autisme-applis")
        },

        article("premier", "Le premier message", "Court, personnel, avec une question. C'est tout.") {
            p("Le premier message a un seul but : qu'elle ait envie et de quoi répondre. Pas besoin d'être brillant{e} : il faut surtout montrer que tu as lu son profil.")
            h("La recette")
            bullets(
                "Un bonjour, et son prénom.",
                "Un détail de son profil : une photo, une phrase, une passion.",
                "Une question ouverte sur ce détail (pas une question à laquelle on répond par oui ou non).",
                "Une à trois phrases. Les messages longs n'augmentent presque pas les chances de réponse.",
            )
            say(
                "Bonjour Léa ! Ta photo au sommet de la montagne m'intrigue : c'était où ?",
                "Salut Inès ! Tu cites Harry Potter : tu es de quelle maison ?",
                "Bonjour Sarah ! Tu dis que tu fais les meilleurs cookies de la ville. C'est quoi le secret ?",
            )
            h("Ce qui marche moins bien")
            bad("« Salut ça va ? »", "Elle en reçoit des dizaines : il n'y a rien à quoi répondre, à part « ça va et toi ».")
            bad("Un compliment sur son physique en premier message", "Elle l'a souvent déjà lu, et ça peut la mettre mal à l'aise. Un détail de son profil la touche plus.")
            depends("Le même message copié-collé à tout le monde", "Ça te fait gagner du temps, mais ça se voit. Garde au moins une phrase sur elle.")
            tip("Avant d'envoyer, passe ton message dans « Relire mon message » : l'appli te dit ce qui risque de coincer.")
            sources("desirabilite")
        },

        article("conversation", "Faire vivre la conversation", "Le ping-pong : répondre, partager, relancer. Et lire son intérêt à l'écrit.") {
            p("Une conversation écrite marche comme une partie de ping-pong : chacun renvoie la balle. Si tu réponds sans relancer, la balle tombe. Si tu envoies dix balles d'un coup, elle ne peut pas suivre.")
            h("La méthode « répondre, partager, relancer »")
            bullets(
                "Réponds à sa question.",
                "Partage un petit quelque chose sur toi (une phrase, pas un exposé).",
                "Relance avec une question sur elle.",
            )
            say("— Tu fais quoi ce week-end ?", "Je vais à un concert de jazz samedi, j'adore ça. Et toi, tu as prévu quelque chose ?")
            h("Le bon rythme")
            bullets(
                "Écris à peu près la même longueur qu'elle.",
                "Pas besoin de répondre dans la minute. Quelques heures, c'est normal.",
                "Un seul message à la fois : attends sa réponse avant d'écrire de nouveau.",
                "Ta passion est un super sujet, mais en petites doses : une ou deux phrases, puis demande-lui la sienne.",
            )
            h("Lire son intérêt à l'écrit")
            p("Elle est intéressée si elle te pose des questions, écrit des messages de la même longueur que les tiens, rebondit sur ce que tu dis, utilise des smileys ou des « haha ». Elle l'est peu si elle répond par un mot, ne pose jamais de question, et met plusieurs jours à répondre, à chaque fois.")
            h("Les sujets")
            ok("Ses passions, ses voyages, ce qu'elle aime faire", "Ce sont des sujets légers, faciles et positifs.")
            depends("L'humour et la taquinerie", "À l'écrit, le ton ne s'entend pas : ajoute un smiley pour montrer que tu plaisantes.")
            bad("Le sexe, tes ex, la politique dès le début", "Trop lourd ou trop intime pour des inconnus : garde-les pour plus tard, si elle en parle.")
            sources("autisme-applis")
        },

        article("rdv", "Passer au rendez-vous", "Le but des messages, c'est de se voir. Quand et comment le proposer.") {
            p("Échanger un peu avant de se voir aide. Mais au-delà de quelques semaines, chacun s'invente une image de l'autre, et la vraie rencontre déçoit plus souvent. Le bon moment : quand la conversation est agréable et réciproque, souvent après quelques jours à deux semaines.")
            h("Proposer clairement")
            bullets(
                "Dis que tu aimes parler avec elle.",
                "Propose une activité courte et simple : un café, un verre, une balade, une expo.",
                "Propose un jour, et laisse-la choisir ou proposer autre chose.",
                "Ajoute une porte de sortie : elle doit pouvoir dire non facilement.",
            )
            say(
                "J'aime bien parler avec toi. Ça te dirait qu'on continue autour d'un café, samedi après-midi ?",
                "Si tu préfères qu'on s'appelle d'abord en vidéo, ça me va aussi.",
            )
            h("Ce qu'en pensent les gens")
            ok("Proposer un appel vidéo avant de se voir", "Ça rassure les deux, et ça permet de vérifier que le profil est vrai.")
            ok("Qu'elle prévienne une amie, ou veuille un lieu public", "C'est de la prudence, pas de la méfiance contre toi. Ne le prends pas mal.")
            bad("Proposer de venir chez toi, ou chez elle, pour un premier rendez-vous", "C'est vécu comme une pression, et ce n'est pas prudent pour elle comme pour toi.")
            bad("Insister après un « je ne sais pas » ou un « on verra »", "Laisse-lui l'initiative : « Pas de souci, fais-moi signe si tu as envie. »")
            tip("La veille, un petit message pour confirmer : « Toujours partante pour demain 15 h ? » Ça rassure, et ça évite les malentendus sur l'heure ou le lieu.")
            warn("Si après plusieurs semaines elle refuse toujours de se voir ou de faire un appel vidéo, mais continue à écrire beaucoup : méfie-toi, c'est un signe classique de faux profil.")
            sources("rdv-tot")
        },

        article("silences", "Silences, ghosting et fins", "Sur les applis, beaucoup de conversations s'arrêtent sans explication. Ce n'est pas toi.") {
            p("La plupart des messages envoyés sur les applis restent sans réponse. Et beaucoup de conversations s'arrêtent d'un coup : c'est le « ghosting », disparaître sans rien dire. C'est très répandu, et ça en dit plus sur les habitudes de l'autre que sur ta valeur.")
            h("Ce qui se passe souvent")
            bullets(
                "Elle discute avec plusieurs personnes à la fois.",
                "Elle n'ouvre l'appli qu'une fois par semaine.",
                "Elle a rencontré quelqu'un, ou fait une pause.",
                "Elle ne savait pas comment dire non, alors elle n'a rien dit.",
            )
            h("Que faire")
            bullets(
                "Une seule relance, légère, après quelques jours. Pas de reproche.",
                "Ensuite, le silence est une réponse : passe à autre chose.",
                "Si elle annule le match (« unmatch »), c'est fini : ne la cherche pas sur d'autres réseaux.",
            )
            say("Hello ! Je repensais à ton histoire de randonnée. Tu as pu y retourner ?")
            h("Toi aussi, tu peux arrêter")
            p("Si tu n'as plus envie de parler à quelqu'un, une phrase simple et gentille suffit. Tu n'as pas à te justifier longuement.")
            say("J'ai bien aimé discuter avec toi, mais je ne pense pas qu'on soit faits pour aller plus loin. Je te souhaite de belles rencontres !")
            h("Recevoir un refus par écrit")
            ok("Remercier simplement, et s'arrêter là", "« Merci de me l'avoir dit, bonne continuation ! » Elle a été honnête : c'est respectueux d'y répondre ainsi.")
            bad("Demander pourquoi, ou essayer de la faire changer d'avis", "Elle n'a pas à se justifier. Tu risques de la mettre mal à l'aise, et d'être bloqué.")
            sources("ghosting", "desirabilite")
        },

        article("arnaques", "Arnaques et faux profils", "Les signes qui doivent t'alerter, et la règle qui protège de presque tout.") {
            p("Des escrocs créent de faux profils pour obtenir de l'argent ou des photos intimes. Ils sont patients et très doués pour créer un lien fort. Les personnes autistes, qui prennent souvent les gens au mot, sont des cibles fréquentes. Voici comment les repérer.")
            h("Les signes d'alerte")
            bullets(
                "Des photos dignes d'un magazine, et très peu d'informations.",
                "Elle veut vite quitter l'appli pour WhatsApp, Telegram ou un autre site.",
                "Des déclarations d'amour très rapides : « Je n'ai jamais ressenti ça ».",
                "Elle n'est jamais disponible pour un appel vidéo ou un rendez-vous (militaire à l'étranger, travail sur une plateforme, problème de caméra…).",
                "Une histoire dramatique : maladie, accident, douane, billet d'avion bloqué.",
                "Elle te parle d'un « placement » ou d'une cryptomonnaie qui rapporte beaucoup.",
                "Elle te propose très tôt d'échanger des photos intimes.",
            )
            warn("La règle d'or : jamais d'argent, de carte cadeau, de cryptomonnaie ni de coordonnées bancaires à quelqu'un que tu n'as jamais rencontré en vrai. Même si l'histoire est touchante. Même si elle pleure.")
            h("Le chantage aux photos (sextorsion)")
            p("Après un échange de photos ou une vidéo intime, l'escroc menace de les envoyer à ta famille ou à tes amis si tu ne paies pas. Ce n'est pas ta faute, et tu n'es pas seul{e}.")
            bullets(
                "Ne paie pas : le chantage continue presque toujours après.",
                "Arrête de répondre, mais ne supprime pas la conversation : fais des captures d'écran.",
                "Signale le profil à l'appli, et sur internet-signalement.gouv.fr (Pharos).",
                "Appelle le 3018 (gratuit, anonyme) : ils aident à faire retirer les images.",
                "Tu peux porter plainte au commissariat ou à la gendarmerie.",
            )
            tip("Un doute sur un profil ? Info Escroqueries : 0 805 805 817 (gratuit). Tu peux aussi chercher ses photos avec une recherche d'image inversée : si elles apparaissent sous un autre nom, c'est un faux.")
            sources("arnaque", "victimisation")
        },

        article("moral", "Garder le moral", "Les applis peuvent user. Comment t'en servir sans qu'elles te fassent du mal.") {
            p("Les applis donnent beaucoup de petits refus, souvent sans explication. Des études trouvent que les gens qui les utilisent beaucoup se sentent plus souvent mal. On ne sait pas si ce sont les applis qui en sont la cause, mais ça vaut la peine de se protéger.")
            h("Quelques règles")
            bullets(
                "Ta valeur ne se mesure pas au nombre de matchs : l'appli te montre surtout des photos, pas qui tu es.",
                "Limite le temps passé, à un moment fixe.",
                "Fais une pause dès que tu te sens triste, en colère, ou que tu vérifies l'appli sans arrêt.",
                "Garde d'autres façons de rencontrer : une activité, un club, des amis d'amis (voir « Les approches »).",
                "Après un rendez-vous raté, note ce qui s'est bien passé, pas seulement ce qui a coincé.",
            )
            tip("Un rendez-vous qui ne débouche sur rien n'est pas un échec : tu t'es entraîné{e}, tu as osé, et tu as rencontré quelqu'un.")
            sources("applis-moral")
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

/** Les mises en situation sur une appli de rencontre. */
object DatingTraining {
    val all = listOf(
        Scenario("d-match", "Nouveau match", "Tu as un match avec Clara. Sur ses photos, elle est avec un chien. Son profil dit : « Fan de randos et de séries policières ».", listOf(
            Answer("« Salut ça va ? »", Style.PASSIVE, "Trop général : elle en reçoit des dizaines, et il n'y a rien à quoi rebondir."),
            Answer("« Bonjour Clara ! Ton chien a l'air adorable, c'est quelle race ? Et c'est quoi, ta série policière préférée ? »", Style.ASSERTIVE, "Tu montres que tu as lu son profil, et tu lui donnes deux sujets faciles. C'est court et personnel."),
            Answer("« T'es vraiment canon. On se voit ce soir ? »", Style.AGGRESSIVE, "Un compliment physique et un rendez-vous immédiat : c'est trop direct, et ça met la pression."),
        )),
        Scenario("d-court", "La conversation", "Tu lui as demandé si elle aimait cuisiner. Elle répond : « Oui j'adore ! Surtout les plats italiens 😊 »", listOf(
            Answer("Tu envoies un long message de quinze lignes sur ta passion pour les trains.", Style.AGGRESSIVE, "C'est trop d'un coup, et ça ne rebondit pas sur ce qu'elle a dit. Elle ne peut pas suivre."),
            Answer("« Ok. »", Style.PASSIVE, "Elle t'a donné de quoi continuer : sans relance, la conversation s'éteint."),
            Answer("« Moi je fais des lasagnes pas mauvaises ! C'est quoi ta spécialité ? »", Style.ASSERTIVE, "Tu réponds, tu partages un petit quelque chose sur toi, et tu relances. C'est le ping-pong parfait."),
        )),
        Scenario("d-silence", "Plus de réponse", "Vous échangiez bien, puis plus rien depuis quatre jours.", listOf(
            Answer("« ??? Tu es là ? Pourquoi tu ne réponds plus ? »", Style.AGGRESSIVE, "Elle ne te doit pas de réponse rapide. Le reproche fait fuir, à coup sûr."),
            Answer("Une seule relance légère : « Hello ! Tu as pu tester ta recette italienne ? » Puis tu passes à autre chose si elle ne répond pas.", Style.ASSERTIVE, "Une relance sans reproche, puis tu respectes son silence. C'est exactement ce qu'il faut."),
            Answer("Tu supprimes l'appli en te disant que personne ne voudra jamais de toi.", Style.PASSIVE, "Les silences sont la norme sur les applis : ce n'est pas un verdict sur toi. Une pause, oui ; une conclusion, non."),
        )),
        Scenario("d-rdv", "Proposer de se voir", "Vous échangez avec plaisir depuis dix jours. Elle te pose des questions et répond vite.", listOf(
            Answer("Tu continues à écrire, en attendant qu'elle propose quelque chose.", Style.PASSIVE, "Les signes sont là. Plus tu attends, plus la conversation risque de s'éteindre ou de devenir décevante en vrai."),
            Answer("« J'aime bien parler avec toi. Un café samedi après-midi ? Si tu préfères attendre un peu, aucun souci. »", Style.ASSERTIVE, "Une proposition simple, concrète, dans un lieu public, avec une porte de sortie."),
            Answer("« Viens chez moi ce soir, ce sera plus simple. »", Style.AGGRESSIVE, "Un premier rendez-vous chez toi, c'est une pression, et ce n'est pas prudent pour elle."),
        )),
        Scenario("d-direct", "Ta franchise", "Elle t'écrit : « Tu es toujours aussi direct ? 😅 »", listOf(
            Answer("« Désolé… je suis nul pour ça, je vais faire attention. »", Style.PASSIVE, "Le smiley montre qu'elle taquine gentiment. Pas besoin de t'excuser ni de te dévaloriser."),
            Answer("« Oui, plutôt ! Je préfère dire les choses clairement. Ça te surprend ? »", Style.ASSERTIVE, "Tu assumes ta façon d'être avec légèreté, et tu lui laisses la parole. La franchise est souvent appréciée."),
            Answer("« Si ça ne te plaît pas, tant pis pour toi. »", Style.AGGRESSIVE, "Elle plaisantait : répondre sèchement transforme une taquinerie en dispute."),
        )),
        Scenario("d-argent", "Une demande d'argent", "Vous échangez depuis trois semaines sans vous être vus, elle dit être tombée amoureuse. Aujourd'hui, elle te demande 300 € pour payer un billet d'avion bloqué.", listOf(
            Answer("Tu envoies l'argent : elle a l'air sincère et tu ne veux pas la perdre.", Style.PASSIVE, "C'est le schéma classique de l'arnaque sentimentale : un lien fort et rapide, puis une urgence. La demande suivante sera plus grosse."),
            Answer("Tu refuses : « Je n'envoie jamais d'argent à quelqu'un que je n'ai pas rencontré. On peut faire un appel vidéo ? » Puis tu signales le profil si elle insiste.", Style.ASSERTIVE, "Tu appliques la règle d'or calmement, et tu proposes une vérification. Un vrai profil acceptera."),
            Answer("Tu l'insultes et tu publies ses photos partout pour dénoncer l'arnaque.", Style.AGGRESSIVE, "Ses photos sont sûrement volées à une vraie personne. Signale le profil à l'appli et sur Pharos, sans t'exposer."),
        )),
        Scenario("d-photos", "Des photos intimes", "Vous venez de matcher. Après quelques messages, elle te propose d'échanger des photos intimes.", listOf(
            Answer("Tu en envoies tout de suite pour ne pas la décevoir.", Style.PASSIVE, "Une proposition très rapide de photos intimes est un signe fréquent de chantage (sextorsion). Ne t'expose pas."),
            Answer("« Je préfère qu'on apprenne à se connaître et qu'on se voie d'abord. »", Style.ASSERTIVE, "Tu poses ta limite gentiment. Une personne sincère l'acceptera sans problème."),
            Answer("Tu lui en envoies plusieurs et tu insistes pour qu'elle t'en envoie aussi.", Style.AGGRESSIVE, "Insister pour obtenir des photos intimes est une pression. Et envoyer les tiennes te met en danger."),
        )),
        Scenario("d-refus", "Après le rendez-vous", "Le lendemain du rendez-vous, elle t'écrit : « J'ai passé un bon moment, mais je ne ressens pas d'attirance. Je te souhaite de belles rencontres. »", listOf(
            Answer("« Merci de me l'avoir dit clairement. Bonne continuation à toi ! »", Style.ASSERTIVE, "Elle a été honnête et gentille : tu réponds de la même façon. Tu laisses une très bonne image."),
            Answer("« Pourquoi ? Qu'est-ce qui ne va pas chez moi ? On peut se revoir pour que tu changes d'avis ? »", Style.AGGRESSIVE, "Elle n'a pas à se justifier. Insister sur un non clair la met mal à l'aise."),
            Answer("Tu t'excuses longuement pour tout ce que tu as pu mal faire pendant le rendez-vous.", Style.PASSIVE, "Elle ne te reproche rien : l'attirance ne se commande pas. Un simple merci suffit."),
        )),
    )
}

/** Relire un message avant de l'envoyer : quelques règles simples, vérifiées automatiquement. */
object MessageCheck {
    enum class Mode(val label: String, val hint: String) {
        FIRST("Premier message", "Bonjour Léa ! Ta photo à la montagne m'intrigue : c'était où ?"),
        CHAT("En conversation", "Moi aussi j'adore la cuisine italienne ! C'est quoi ta spécialité ?"),
        FOLLOWUP("Relance", "Hello ! Tu as pu retourner à la montagne ?"),
        DATE("Proposer de se voir", "J'aime bien parler avec toi. Un café samedi ? Si tu préfères attendre, aucun souci."),
    }

    /** Une remarque : [level] 0 = bien, 1 = à revoir, 2 = à ne pas envoyer. */
    class Remark(val level: Int, val text: String)

    private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('’', '\'')

    private fun has(t: String, vararg patterns: String) = patterns.any { Regex("(^|[^a-z])($it)([^a-z]|$)").containsMatchIn(t) }

    fun check(message: String, mode: Mode): List<Remark> {
        val raw = message.trim()
        if (raw.isEmpty()) return emptyList()
        val t = norm(raw)
        val out = ArrayList<Remark>()
        val questions = raw.count { it == '?' }

        // ——— Ce qui ne s'envoie pas ———
        if (has(t, "sexe", "sexy", "baiser", "nude?s?", "nue", "seins?", "fesses?", "bite", "sucer", "coucher avec", "plan cul", "photos? coquines?"))
            out += Remark(2, "Contenu sexuel : si elle n'en a pas parlé d'abord, c'est vécu comme une agression. Et l'envoi de photos intimes non demandées est puni par la loi.")
        if (has(t, "salope", "pute", "connasse", "conne", "garce", "frigide", "petasse", "chienne"))
            out += Remark(2, "Insulte : même pour plaisanter ou sous le coup de la colère, ça ne s'envoie jamais. Tu peux être signalé et banni.")
        if (has(t, "pourquoi tu (ne )?reponds (pas|plus)", "tu m'ignores", "(t'es|tu es) la ?\\?", "tu as pas repondu", "t'as pas repondu", "meme pas (de )?reponse", "tu pourrais repondre"))
            out += Remark(2, "Reproche sur son silence : elle ne te doit pas de réponse. Une relance légère, sans reproche, marche bien mieux.")
        if (has(t, "argent", "virement", "paypal", "western union", "crypto", "bitcoin", "carte cadeau", "iban", "preter", "placement"))
            out += Remark(2, "Argent : on n'en parle pas avec quelqu'un qu'on n'a pas rencontré. Si c'est elle qui t'en demande, c'est presque sûrement une arnaque (voir la fiche « Arnaques et faux profils »).")

        // ——— Ce qui est à revoir ———
        if (has(t, "chez moi", "chez toi", "dans mon lit") && mode != Mode.CHAT)
            out += Remark(if (mode == Mode.DATE) 2 else 1, "Chez toi ou chez elle : pour un premier rendez-vous, propose un lieu public. C'est plus rassurant pour elle, et plus prudent pour toi.")
        if (has(t, "(t'es|tu es|tu as l'air|vraiment|trop|tres|si|tellement|super) (belle|jolie|canon|mignonne|magnifique|sublime|charmante|ravissante|bonne|sexy|bien foutue)", "beaux yeux", "ton corps", "tes formes", "ta bouche", "tes levres", "une bombe", "jolie (fille|femme)", "belle (fille|femme)"))
            out += Remark(1, if (mode == Mode.FIRST) "Compliment sur le physique : en premier message, elle l'a souvent déjà lu des dizaines de fois. Un détail de son profil (une passion, une photo d'activité) la touchera plus." else "Compliment sur le physique : préfère un compliment sur ce qu'elle dit ou ce qu'elle fait. Le physique, plutôt quand vous vous connaissez mieux.")
        if (has(t, "je t'aime", "ame soeur", "femme de ma vie", "mariage", "nos enfants", "je pense a toi (tout le temps|sans arret)", "amoureux", "coup de foudre"))
            out += Remark(1, "Très intense pour un début : les grandes déclarations par écrit peuvent faire peur. Garde-les pour quand vous vous connaîtrez en vrai.")
        if (has(t, "mon adresse", "j'habite au", "j'habite a", "mon numero de carte", "mot de passe"))
            out += Remark(1, "Informations personnelles : ne donne pas ton adresse (ni rien de sensible) avant de bien connaître la personne.")
        if (mode == Mode.FIRST && Regex("^(salut|slt|coucou|cc|bonjour|bonsoir|hey|hello|yo|hi)[ ,!.]*((ca|sa) va|cv|comment (ca|sa) va|comment vas[- ]tu|comment tu vas|quoi de neuf|tu vas bien)?[ ,?!.]*$").matches(t))
            out += Remark(1, "Trop général : elle reçoit des dizaines de « salut ça va ? ». Ajoute une question sur un détail de son profil.")
        val letters = raw.filter { it.isLetter() }
        if (letters.length >= 10 && letters.count { it.isUpperCase() } > letters.length * 0.7)
            out += Remark(1, "Tout en majuscules : à l'écrit, ça donne l'impression que tu cries.")
        if (Regex("[!?]{3,}").containsMatchIn(raw))
            out += Remark(1, "« !!! » ou « ??? » : la ponctuation répétée paraît insistante, ou agacée. Un seul signe suffit.")
        if (questions >= 4)
            out += Remark(1, "$questions questions d'un coup : ça ressemble à un interrogatoire. Une ou deux, c'est mieux.")
        val maxLen = when (mode) { Mode.FIRST -> 280; Mode.CHAT -> 600; Mode.FOLLOWUP -> 180; Mode.DATE -> 350 }
        if (raw.length > maxLen)
            out += Remark(1, when (mode) {
                Mode.FIRST -> "Long pour un premier message (${raw.length} caractères) : une à trois phrases suffisent. Les longs messages n'ont presque pas plus de réponses."
                Mode.CHAT -> "Message long (${raw.length} caractères) : vérifie qu'il fait à peu près la longueur des siens. Un pavé en réponse à une ligne paraît trop intense."
                Mode.FOLLOWUP -> "Longue relance : une relance doit être légère, une ou deux phrases."
                Mode.DATE -> "Longue proposition : reste simple. Un moment, une activité, une porte de sortie."
            })

        // ——— Selon le moment ———
        when (mode) {
            Mode.FIRST, Mode.CHAT, Mode.FOLLOWUP ->
                if (questions == 0) out += Remark(1, "Pas de question : elle aura peu de choses à répondre. Termine par une question ouverte sur elle.")
                else out += Remark(0, "Tu poses une question : elle a de quoi répondre.")
            Mode.DATE -> {}
        }
        if (mode == Mode.FIRST && has(t, "ton profil", "ta photo", "tes photos", "tu dis", "tu ecris", "j'ai vu", "tu aimes", "tu cites", "toi aussi", "ton chien", "ton chat", "ta passion"))
            out += Remark(0, "Tu rebondis sur son profil : elle voit que tu l'as lu. C'est ce qui marche le mieux.")
        if (mode == Mode.FOLLOWUP)
            out += Remark(0, "Rappel : une seule relance. Si elle ne répond pas, le silence est une réponse, et ce n'est pas un verdict sur toi.")
        if (mode == Mode.DATE) {
            out += if (has(t, "lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche", "demain", "ce week-?end", "la semaine (prochaine|pro)", "ce soir", "midi", "apres-midi", "\\d+ ?h"))
                Remark(0, "Tu proposes un moment précis : c'est concret, elle peut dire oui ou proposer autre chose.")
            else Remark(1, "Pas de moment précis : propose un jour (« samedi après-midi ? »), c'est plus facile d'y répondre.")
            out += if (has(t, "cafe", "verre", "boire", "balade", "promenade", "expo", "musee", "cinema", "cine", "restau?", "resto", "the", "parc", "brunch", "glace", "concert", "marche", "bar"))
                Remark(0, "Tu proposes une activité simple : parfait pour un premier rendez-vous.")
            else Remark(1, "Pas d'activité : propose quelque chose de court et simple (un café, un verre, une balade).")
            out += if (has(t, "si tu (preferes|veux|n'as pas|as pas|es pas)", "pas de souci", "aucun souci", "sans pression", "sinon", "pas d'obligation", "ca te dirait", "ca te dit", "tu serais partante", "si tu es partante", "si ca te tente", "on peut aussi"))
                Remark(0, "Il y a une porte de sortie : elle peut dire non sans gêne. C'est rassurant.")
            else Remark(1, "Ajoute une porte de sortie, par exemple « Si tu préfères attendre un peu, aucun souci. »")
        }

        if (out.none { it.level >= 1 }) out += Remark(0, "Rien qui coince. Relis-le une fois à voix haute, puis envoie-le.")
        return out.sortedByDescending { it.level }
    }
}

/** Aide à écrire le texte de profil, à partir de quelques réponses simples. */
object BioBuilder {
    class Step(val key: String, val question: String, val hint: String, val examples: List<String>)

    val steps = listOf(
        Step("bio_aime", "Ce que tu aimes faire, avec un détail précis", "Ex. : Je passe mes dimanches à randonner ou à tester des recettes de ramen", listOf(
            "Je passe mes dimanches à randonner ou à tester des recettes de ramen",
            "Je joue de la guitare (mal) et des jeux de société (bien)",
            "Je connais tous les parcs de la ville, et je cherche toujours le meilleur croissant",
        )),
        Step("bio_trait", "Un trait de caractère, si possible avec humour", "Ex. : Je suis direct et fidèle en amitié", listOf(
            "Je suis direct : je préfère les messages clairs aux sous-entendus",
            "On me dit fidèle en amitié et incollable sur les dinosaures",
            "Je suis calme, curieux, et toujours à l'heure",
        )),
        Step("bio_cherche", "Ce que tu cherches", "Ex. : Je cherche une relation sérieuse", listOf(
            "Je cherche une relation sérieuse",
            "Je cherche quelqu'un avec qui partager de bons moments, et plus si affinités",
            "J'aimerais rencontrer quelqu'un de simple et bienveillant",
        )),
        Step("bio_question", "Une question ou une invitation, pour qu'elle t'écrive", "Ex. : Dis-moi quel livre tu emporterais sur une île déserte", listOf(
            "Dis-moi quel livre tu emporterais sur une île déserte",
            "Raconte-moi ta meilleure découverte de l'année",
            "Ton plat préféré ? Je prends note pour le premier rendez-vous",
        )),
    )

    /** Assemble les réponses en un texte : une phrase par réponse, ponctuation corrigée. */
    fun compose(parts: List<String>): String = parts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ") { s ->
        val cap = s.replaceFirstChar { it.uppercaseChar() }
        if (cap.last() in ".!?…)") cap else "$cap."
    }
}
