package com.discolow.bouclier.data

/** Deuxième série de questions écrites (version 2.7) : encore plus de situations, pour ne pas tourner en rond. */
internal object QuizMore {
    private fun q(id: String, theme: QuizTheme, context: String, text: String, options: List<String>, correct: Int, explanation: String, ref: String? = null) =
        Question("q-$id", theme, context, text, options, correct, explanation, ref = ref)

    private val D = QuizTheme.DEFENSE
    private val E = QuizTheme.ESCALADE
    private val A = QuizTheme.ATTITUDES
    private val L = QuizTheme.LOI
    private val S = QuizTheme.SEDUCTION
    private val P = QuizTheme.APPLIS

    val all = listOf(
        // ——— Reconnaître une moquerie ———
        q("m-taquin-ami", D, "Entre amis", "Ton meilleur ami te dit en souriant : « T'as encore mis ton pull de grand-père ? » Il te taquine souvent, et tu le taquines aussi. Il arrête quand tu lui dis que ça suffit.", listOf(
            "C'est probablement de la taquinerie : vous jouez tous les deux, et il s'arrête quand tu le demandes.",
            "C'est forcément du harcèlement.",
            "Il te déteste en secret.",
        ), 0, "La taquinerie se fait entre proches, dans les deux sens, et s'arrête quand on le demande. La moquerie, elle, vise à rabaisser et continue malgré le « stop ».", "LEARN/taquinerie"),
        q("m-taquin-signe", D, "Comprendre", "Quel signe montre le mieux qu'une « blague » est en fait une moquerie ?", listOf(
            "La personne rit en la disant.",
            "Elle continue après que tu as dit que ça ne te plaisait pas, et toujours aux mêmes dépens.",
            "Elle la dit devant une seule autre personne.",
        ), 1, "Rire ne veut rien dire. Ce qui compte : est-ce que ça s'arrête quand tu le demandes, et est-ce que c'est toujours toi la cible ?", "LEARN/taquinerie"),
        q("m-taquin-collegue", D, "Au travail", "Un collègue te charrie gentiment sur ton équipe de foot préférée, et tu le charries sur la sienne. Tout le monde rit, toi aussi.", listOf(
            "C'est une moquerie : il faut poser une limite ferme.",
            "C'est un jeu à égalité, plutôt un signe que tu fais partie du groupe.",
            "Il faut prévenir les ressources humaines.",
        ), 1, "Quand la taquinerie va dans les deux sens et reste sur un sujet léger, c'est souvent une façon de créer du lien.", "LEARN/taquinerie"),
        q("m-ironie-pluie", D, "Comprendre", "Il pleut à verse. Ta voisine dit : « Super temps pour un pique-nique ! » Que veut-elle dire ?", listOf(
            "Elle te propose un pique-nique.",
            "Elle dit le contraire de ce qu'elle pense : le temps est mauvais. C'est de l'ironie, pas contre toi.",
            "Elle se moque de toi.",
        ), 1, "L'ironie dit l'inverse de ce qu'on pense, souvent avec un ton exagéré. Ici, elle commente la météo : un sourire ou « Oui, idéal ! » suffit.", "LEARN/sarcasme"),
        q("m-ironie-bravo", D, "Au travail", "Tu fais tomber une pile de dossiers. Un collègue applaudit : « Bravo, champion ! »", listOf(
            "Il te félicite sincèrement.",
            "C'est ironique : il relève ta maladresse, en général pour plaisanter. « Oui, c'est mon talent caché ! » désamorce.",
            "Il faut lui dire qu'il est méchant.",
        ), 1, "Les félicitations sur une maladresse sont presque toujours ironiques. Rire de toi-même avec lui retire tout le piquant.", "LEARN/sarcasme"),
        q("m-ironie-ton", D, "Comprendre", "Comment repérer le plus souvent qu'une phrase est ironique ?", listOf(
            "Les mots disent le contraire de la situation, avec souvent un ton exagéré ou traînant.",
            "La phrase est très longue.",
            "La personne parle vite.",
        ), 0, "Compare les mots avec ce qui se passe vraiment. S'ils ne collent pas (« super » quand c'est raté), c'est sans doute de l'ironie. Dans le doute, tu peux demander.", "LEARN/sarcasme"),
        q("m-sous-mince", D, "En famille", "Ta tante te dit : « Tu as bien mangé pendant les fêtes, toi ! » Qu'est-ce que c'est le plus probablement ?", listOf(
            "Un compliment sur ton appétit.",
            "Un sous-entendu sur ton poids.",
            "Une question sur le menu.",
        ), 1, "C'est une remarque sur ton corps déguisée en constat. Tu peux répondre : « Oui, c'était très bon ! » et changer de sujet, ou dire calmement que tu préfères qu'on ne parle pas de ton corps.", "LEARN/sousentendus"),
        q("m-sous-encore", D, "Au travail", "Ta responsable dit en passant : « Ah, tu es encore là, toi ? » à 18 h. Tu ne sais pas comment le prendre.", listOf(
            "C'est forcément un reproche : tu dois t'excuser.",
            "Ça peut être un simple constat, de la surprise ou une remarque. Dans le doute, tu peux répondre simplement : « Oui, je termine un dossier. »",
            "Tu réponds : « Et vous, pourquoi vous êtes là ? »",
        ), 1, "Une phrase ambiguë n'est pas forcément une attaque. Une réponse factuelle et neutre convient à tous les cas.", "LEARN/sousentendus"),
        q("m-sous-question", D, "Comprendre", "Quand tu ne sais pas si une remarque est un sous-entendu, quelle est la réponse la plus sûre ?", listOf(
            "Supposer le pire et répondre sèchement.",
            "Faire comme si de rien n'était, à chaque fois, même si ça te ronge.",
            "Demander calmement : « Tu veux dire quoi exactement ? »",
        ), 2, "La question-miroir oblige l'autre à dire clairement ce qu'il pense. Si c'était une pique, souvent il recule. Si c'était innocent, il l'explique.", "LEARN/sousentendus"),
        q("m-test-nouveau", D, "Nouveau travail", "Ton premier jour, un collègue te lance : « Alors, c'est toi le nouveau génie qu'on nous a envoyé ? » en regardant les autres.", listOf(
            "Tu baisses les yeux et tu ne dis rien.",
            "Tu souris tranquillement : « Génie, je ne sais pas. Nouveau, oui ! Moi c'est Sam. »",
            "« Et toi, t'es le clown de service ? »",
        ), 1, "C'est souvent un « test » : il veut voir comment tu réagis. Rester détendu{e} et amical{e}, sans t'écraser ni attaquer, est la réponse qui marque le plus de points.", "LEARN/tests"),
        q("m-test-pourquoi", D, "Comprendre", "Pourquoi certaines personnes lancent-elles des petites piques à un nouveau venu ?", listOf(
            "Pour voir comment il réagit, et savoir quelle place il va prendre dans le groupe.",
            "Parce qu'elles veulent forcément le faire partir.",
            "Parce que c'est obligatoire au travail.",
        ), 0, "C'est un « test » : une réaction calme et sûre de soi montre que tu ne seras pas une cible facile. Une réaction très vexée ou très agressive l'encourage souvent.", "LEARN/tests"),
        q("m-pasattaque-bouscule", D, "Dans le métro", "Le métro freine, une personne te marche sur le pied et dit « Oh pardon ! ».", listOf(
            "Tu lui dis qu'elle l'a fait exprès.",
            "« Pas de souci. » C'était un accident, et elle s'est excusée.",
            "Tu exiges qu'elle te laisse sa place.",
        ), 1, "Un accident suivi d'excuses n'est pas une attaque. Le reconnaître te fait gagner de l'énergie pour les vraies situations.", "LEARN/pasattaque"),
        q("m-pasattaque-question", D, "Au travail", "Un collègue te demande : « Tu as fini le rapport ? » d'un ton neutre.", listOf(
            "C'est une critique cachée : il pense que tu es lent{e}.",
            "C'est très probablement une simple question de travail. Tu réponds par oui, non, ou quand ce sera fini.",
            "Tu lui dis que ce ne sont pas ses affaires.",
        ), 1, "Toutes les questions ne cachent pas un reproche. Quand le ton est neutre et que la question est utile, prends-la au premier degré.", "LEARN/pasattaque"),
        q("m-pasattaque-oubli", D, "Entre amis", "Un ami a oublié de te répondre pendant deux jours. Il s'excuse : « Désolé, la semaine a été folle. »", listOf(
            "Il te méprise : tu arrêtes de lui parler.",
            "Ça arrive à tout le monde. « Pas de souci ! » et vous reprenez la conversation.",
            "Tu lui fais la liste de tous ses retards.",
        ), 1, "Un oubli occasionnel, reconnu, n'est pas un manque de respect. C'est quand ça devient systématique qu'on peut en parler.", "LEARN/pasattaque"),
        q("m-doute-reaction", D, "Après une blague", "Tu as dit qu'une blague t'avait blessé{e}. On te répond : « Mais on ne peut plus rien dire ! » Que fais-tu ?", listOf(
            "Tu t'excuses d'avoir parlé.",
            "« Tu peux dire ce que tu veux. Moi, je te dis que celle-là me blesse. »",
            "Tu te mets à crier.",
        ), 1, "Il transforme ta limite en débat général. Tu n'as pas à le suivre : tu redis ta limite, sur ce cas précis.", "LEARN/doute"),
        q("m-doute-gaslight", D, "En couple ou en famille", "Quelqu'un te dit souvent : « Tu te fais des idées, je n'ai jamais dit ça », alors que tu es sûr{e} de ce que tu as entendu.", listOf(
            "Tu finis par croire que ta mémoire est mauvaise.",
            "Tu notes ce qui est dit, avec la date, et tu en parles à une personne de confiance.",
            "Tu enregistres tout le monde en secret, tout le temps.",
        ), 1, "Faire douter quelqu'un de sa mémoire de façon répétée est une forme de manipulation. Noter les faits t'aide à garder confiance en ce que tu as vécu.", "LEARN/doute"),
        q("m-sourire-gene", D, "Comprendre", "Une collègue sourit pendant que tu lui expliques un problème grave. Que peut signifier ce sourire ?", listOf(
            "Qu'elle se moque forcément de toi.",
            "Souvent de la gêne ou du malaise : certaines personnes sourient quand elles ne savent pas comment réagir.",
            "Qu'elle trouve ton problème drôle.",
        ), 1, "Le sourire gêné est fréquent. Avant de conclure à la moquerie, regarde le reste : ses mots, ce qu'elle fait ensuite.", "LEARN/sourire"),
        q("m-fauxami", D, "Entre amis", "Un « ami » te demande toujours des services, mais n'est jamais disponible quand tu as besoin de lui.", listOf(
            "C'est normal en amitié de toujours donner.",
            "C'est déséquilibré. Tu peux dire non à la prochaine demande et voir comment il réagit.",
            "Tu dois lui envoyer une facture.",
        ), 1, "Une amitié va dans les deux sens. Dire non une fois est un bon test : un vrai ami l'accepte.", "LEARN/fauxamis"),

        // ——— Répondre du tac au tac ———
        q("r-brouillard", D, "Au café", "Un ami lance : « T'es vraiment pas à la mode, toi. » Ça ne te dérange pas tant que ça. Quelle réponse utilise le « brouillard » ?", listOf(
            "« Peut-être bien ! Je m'habille pour être à l'aise. »",
            "« Et toi t'es moche. »",
            "« C'est faux, je suis très à la mode ! » en t'énervant.",
        ), 0, "Le brouillard : tu acceptes calmement la part de vrai, sans te défendre. La pique n'a plus de prise.", "REPLY/brouillard"),
        q("r-brouillard-quand", D, "Comprendre", "Quand le « brouillard » (« Peut-être, oui ») n'est-il PAS une bonne idée ?", listOf(
            "Face à une petite pique sans importance.",
            "Face à une accusation grave et fausse, par exemple de vol.",
            "Face à une remarque sur tes goûts.",
        ), 1, "Une accusation grave doit être corrigée clairement : « Non, c'est faux. » Le brouillard sert pour les piques légères.", "REPLY/brouillard"),
        q("r-miroir-fond", D, "En réunion", "Un collègue dit avec un petit sourire : « Bon, on sait tous que certains ici ne lisent pas les mails… »", listOf(
            "« Tu penses à quelqu'un en particulier ? »",
            "Tu baisses la tête.",
            "« Toi tu sais même pas écrire un mail. »",
        ), 0, "La question-miroir l'oblige à assumer sa pique à voix haute. Souvent, il recule. Si c'est toi qu'il visait, tu peux répondre au fond, calmement.", "REPLY/miroir"),
        q("r-echelle", D, "Comprendre", "Selon « l'échelle de réponse », par quoi commencer face à une première petite pique ?", listOf(
            "Par la réponse la plus forte, pour montrer qui est le chef.",
            "Par une réponse légère et calme, et monter d'un cran seulement si ça continue.",
            "Par une plainte.",
        ), 1, "On commence en bas de l'échelle : une réponse proportionnée. Monter trop vite fait passer pour agressif. Ne jamais monter laisse s'installer la moquerie.", "REPLY/echelle"),
        q("r-preparer", D, "Avant un repas", "Tu sais que ton oncle fait toujours la même blague sur ton célibat au repas de famille. Que peux-tu faire avant ?", listOf(
            "Ne pas y aller, pour toujours.",
            "Préparer une phrase courte, la répéter à voix haute, et l'utiliser le jour J.",
            "Préparer une liste de ses défauts.",
        ), 1, "Les situations qui reviennent se préparent. Une phrase prête et répétée sort plus facilement sur le moment.", "REPLY/preparer"),
        q("r-pareille", D, "Au travail", "Un collègue se moque de ton accent. Tu as envie de te moquer de son poids en retour. Qu'est-ce qui se passe le plus souvent ?", listOf(
            "Il arrête et te respecte.",
            "Ça lance une surenchère, et c'est toi qui passes pour méchant{e} aux yeux des autres.",
            "Tout le monde t'applaudit.",
        ), 1, "Rendre la pareille sur un point sensible (corps, origine) est mal vu, même si l'autre a commencé. Une limite claire marche mieux.", "SOCIAL/pareille"),
        q("r-posture", D, "Comprendre", "Tu réponds à une pique. Qu'est-ce qui aide le plus ta réponse à être prise au sérieux ?", listOf(
            "Parler vite et fort.",
            "Parler lentement, d'une voix posée, et t'arrêter après ta phrase.",
            "Rire nerveusement avant de répondre.",
        ), 1, "La façon de dire compte autant que les mots. Une voix lente et un silence après la phrase montrent que tu es sûr{e} de toi.", "LEARN/posture"),
        q("r-joker", D, "Au lycée ou en formation", "Quelqu'un te lance une pique et rien ne te vient. Quelle réponse « joker » marche presque partout ?", listOf(
            "« Et alors ? » dit d'un ton tranquille.",
            "Un long silence en le fixant pendant une minute.",
            "Une insulte.",
        ), 0, "Un joker est une réponse courte qui va avec presque toutes les piques. Dite calmement, elle montre que la pique n'a pas d'effet.", "SOCIAL/repartie"),
        q("r-repartie-trop", D, "En soirée", "Tu as trouvé une réplique très drôle mais très humiliante pour l'autre. Il t'avait juste taquiné{e} gentiment.", listOf(
            "Tu la dis : il l'a bien cherché.",
            "Tu la gardes : la réponse doit rester proportionnée à la pique.",
            "Tu la dis deux fois pour être sûr{e} qu'il a compris.",
        ), 1, "Une repartie trop forte sur une taquinerie légère donne une image agressive… et crée un conflit qui n'existait pas.", "SOCIAL/repartie"),

        // ——— Poser une limite ———
        q("l-non-heures-sup", D, "Au travail", "Ton responsable te demande pour la troisième fois cette semaine de rester tard. Tu ne peux pas ce soir.", listOf(
            "« Ce soir je ne peux pas. Je peux venir plus tôt demain si c'est urgent. »",
            "Tu restes et tu annules ton rendez-vous médical.",
            "« Vous exagérez, je vais démissionner ! »",
        ), 0, "Un non clair, avec une alternative si tu le souhaites. Tu n'as pas à donner tous les détails de ta soirée.", "REPLY/non"),
        q("l-non-justifier", D, "Comprendre", "Quand tu dis non, faut-il donner une longue explication ?", listOf(
            "Oui, sinon c'est impoli.",
            "Non : une raison courte suffit, voire aucune. Plus tu te justifies, plus l'autre trouve de prises pour insister.",
            "Oui, et il faut s'excuser plusieurs fois.",
        ), 1, "« Non, merci » ou « Non, ce n'est pas possible pour moi » sont des phrases complètes et polies.", "REPLY/non"),
        q("l-disque-vendeur", D, "Au téléphone", "Un vendeur au téléphone insiste pour te vendre un abonnement. Tu as déjà dit non deux fois.", listOf(
            "« Non merci, ça ne m'intéresse pas. Au revoir. » Puis tu raccroches.",
            "Tu écoutes jusqu'au bout pour être poli{e}.",
            "Tu acceptes pour qu'il arrête.",
        ), 0, "Tu répètes ton non une dernière fois et tu mets fin à l'appel. Raccrocher après un non clair n'est pas impoli.", "REPLY/disque"),
        q("l-desc", D, "En colocation", "Ton colocataire laisse sa vaisselle sale depuis une semaine, malgré une première demande.", listOf(
            "« Quand la vaisselle reste une semaine (faits), ça me dérange pour cuisiner (ressenti). J'aimerais qu'elle soit faite le soir même (demande). Sinon, on fera un planning (conséquence). »",
            "Tu jettes sa vaisselle à la poubelle.",
            "Tu fais sa vaisselle sans rien dire, pour toujours.",
        ), 0, "La méthode DESC : décrire les faits, dire ce que tu ressens, demander, et annoncer une conséquence raisonnable.", "REPLY/desc"),
        q("l-nommer", D, "Au travail", "Un collègue t'appelle « la machine » depuis des semaines. Comment « nommer les faits » ?", listOf(
            "« Tu es méchant et tout le monde te déteste. »",
            "« Depuis trois semaines, tu m'appelles « la machine » devant l'équipe. Je te demande d'arrêter. »",
            "« Tu as un problème avec moi ou quoi ? »",
        ), 1, "Des faits précis, sans jugement sur la personne : c'est difficile à contester, et ça montre que tu as remarqué.", "REPLY/nommer"),
        q("l-precedent", D, "Comprendre", "Pourquoi est-il utile de réagir, même légèrement, la première fois qu'on se moque de toi ?", listOf(
            "Parce que si personne ne réagit, la moquerie a tendance à devenir une habitude.",
            "Parce qu'il faut toujours avoir le dernier mot.",
            "Parce que la loi l'oblige.",
        ), 0, "La première fois installe une règle : si ça passe sans réaction, ça recommence souvent. Une réaction calme suffit.", "LEARN/precedent"),
        q("l-poli", D, "Comprendre", "Peut-on être poli et ferme en même temps ?", listOf(
            "Non : être poli, c'est accepter.",
            "Oui : « Non merci, je ne suis pas d'accord » est poli et ferme à la fois.",
            "Non : pour être ferme il faut crier.",
        ), 1, "La politesse concerne la forme (ton, mots). La fermeté concerne le fond (ce que tu acceptes). Les deux vont très bien ensemble.", "LEARN/politesse"),
        q("l-excuses", D, "Au travail", "Tu as poliment refusé d'échanger ton jour de congé. Faut-il t'excuser ?", listOf(
            "Oui, longuement, plusieurs fois.",
            "Pas besoin : refuser n'est pas une faute. Un simple « Désolé{e}, ce n'est pas possible » suffit.",
            "Oui, et accepter finalement pour réparer.",
        ), 1, "On s'excuse quand on a fait du tort. Refuser poliment n'en fait pas : trop s'excuser invite l'autre à insister.", "SOCIAL/excuses"),

        // ——— Famille, amis, travail, rue ———
        q("f-signaler-chef", D, "Au travail", "Un collègue continue de t'humilier en réunion malgré deux demandes calmes. Que fais-tu ?", listOf(
            "Tu attends que ça passe.",
            "Tu notes les faits (dates, mots, témoins) et tu en parles à ton responsable ou aux ressources humaines.",
            "Tu l'attends à la sortie.",
        ), 1, "Quand tes limites ne suffisent pas, en parler n'est pas « cafter » : c'est le rôle de la hiérarchie de protéger les salariés.", "SOCIAL/signaler"),
        q("f-relations-chef", D, "Au travail", "Ta cheffe fait une remarque sèche sur ton travail devant un client. Quelle réaction est la plus adaptée ?", listOf(
            "Lui répondre sèchement devant le client.",
            "Rester calme sur le moment, puis lui demander un court entretien : « La remarque devant le client m'a mis{e} mal à l'aise. »",
            "Partir au milieu du rendez-vous.",
        ), 1, "Avec un supérieur, on choisit le moment et le lieu : en privé, calmement. Ta demande est légitime, la forme compte.", "SOCIAL/relations"),
        q("f-famille-repas", D, "En famille", "À chaque repas, ton père critique ton travail devant tout le monde. Tu veux que ça s'arrête.", listOf(
            "Le prendre à part un autre jour : « Quand tu critiques mon travail devant tout le monde, ça me blesse. J'aimerais qu'on en parle seuls si tu veux. »",
            "Lui crier dessus devant les invités.",
            "Ne plus jamais venir, sans rien dire.",
        ), 0, "En famille, les relations durent : on privilégie une discussion au calme, en privé, centrée sur ce que tu ressens.", "SOCIAL/famille"),
        q("f-public-rire", D, "Au travail", "Un collègue se moque de toi et deux autres rient. Que faire en priorité ?", listOf(
            "Te moquer de ceux qui rient.",
            "Répondre calmement au moqueur, puis plus tard parler en privé à quelqu'un qui a ri : « Ça ne m'a pas fait rire. Tu pourrais ne pas l'encourager ? »",
            "Pleurer devant eux.",
        ), 1, "Le public encourage le moqueur. Chercher des alliés parmi les témoins, en privé, peut changer la situation.", "SOCIAL/public"),
        q("f-rue-sifflet", D, "Dans la rue", "Un groupe d'hommes te siffle et te lance des remarques quand tu passes.", listOf(
            "Tu t'arrêtes pour les insulter.",
            "Tu continues ton chemin sans répondre, vers un endroit fréquenté. Ta sécurité passe avant ta réponse.",
            "Tu vas les voir pour discuter.",
        ), 1, "Avec des inconnus en groupe, dans la rue, la priorité est la sécurité. Ce n'est pas de la lâcheté : c'est de la prudence.", "SOCIAL/rue"),
        q("f-honneur", D, "Comprendre", "Qu'est-ce qui protège le mieux ton honneur quand on t'insulte devant d'autres ?", listOf(
            "Frapper pour montrer que tu ne te laisses pas faire.",
            "Rester digne : une phrase calme, ou partir la tête haute. Les témoins retiennent surtout qui a gardé son calme.",
            "Pleurer pour qu'on te plaigne.",
        ), 1, "L'honneur se joue dans le regard des autres : celui qui reste calme et ferme paraît plus fort que celui qui perd le contrôle.", "SOCIAL/honneur"),
        q("f-profiteur", D, "Entre voisins", "Ton voisin te demande pour la cinquième fois de garder son chat tout un week-end, sans jamais rendre de service.", listOf(
            "« Cette fois je ne peux pas. » Sans te justifier plus.",
            "Tu acceptes encore, pour faire plaisir.",
            "Tu lâches son chat dans la rue.",
        ), 0, "Rendre service est sympathique. Toujours dire oui à quelqu'un qui ne rend jamais apprend aux autres que tu ne dis jamais non.", "LEARN/profiteurs"),
        q("f-outils", D, "Comprendre", "Les phrases et techniques de Panache, c'est…", listOf(
            "Un masque pour cacher qui tu es.",
            "Des outils, que tu adaptes à ta façon de parler et à la situation.",
            "Des règles à appliquer mot pour mot, toujours.",
        ), 1, "Tu restes toi-même : les techniques sont là pour t'aider, pas pour te transformer. Adapte les phrases pour qu'elles te ressemblent.", "LEARN/outils"),

        // ——— Arrêter l'escalade ———
        q("e2-cantine", E, "À la cantine", "Tu as répondu « Et alors ? » à une pique. Le moqueur insiste : « Ah, monsieur se vexe ! »", listOf(
            "Tu montes d'un cran : tu l'insultes.",
            "Tu restes au même niveau : « Non, je ne me vexe pas. Je passe à autre chose. » Et tu changes de sujet ou d'endroit.",
            "Tu te justifies longuement.",
        ), 1, "Quand ça continue, on ne surenchérit pas. On garde le même calme, et on retire son attention.", "ESC/continue"),
        q("e2-groupe-rire", E, "En pause", "Trois collègues rient de la moquerie de l'un d'eux. Que peux-tu dire au groupe ?", listOf(
            "« Vous trouvez ça drôle ? Moi non. » Calmement, puis tu reprends ta pause.",
            "« Vous êtes tous des idiots ! »",
            "Rien, et tu ris avec eux.",
        ), 0, "S'adresser au groupe, calmement, retire son public au moqueur. Les rieurs suivent souvent sans réfléchir.", "ESC/groupe"),
        q("e2-empire", E, "Au club de sport", "Ta réponse a vexé le moqueur. Il hausse le ton, et toi aussi. Quelle est la meilleure façon de faire redescendre ?", listOf(
            "Avoir le dernier mot, à tout prix.",
            "Baisser le ton le premier : « Bon, on arrête là. » Et t'éloigner.",
            "Le pousser.",
        ), 1, "Une escalade s'arrête quand l'un des deux arrête de surenchérir. Renoncer au dernier mot, c'est reprendre le contrôle.", "ESC/empire"),
        q("e2-exploser-signe", E, "Comprendre", "Quels signes montrent que tu es sur le point d'exploser ?", listOf(
            "Cœur qui bat fort, chaleur au visage, poings serrés, envie de crier.",
            "Envie de dormir.",
            "Faim.",
        ), 0, "Repérer ces signes te laisse quelques secondes pour agir : souffler, dire « Je reviens », sortir.", "ESC/exploser"),
        q("e2-exploser", E, "Au travail", "Tu sens la colère monter très fort pendant une dispute avec un collègue.", listOf(
            "« J'ai besoin de quelques minutes, je reviens. » Et tu sors.",
            "Tu jettes ton téléphone par terre.",
            "Tu te forces à rester sans bouger jusqu'à exploser.",
        ), 0, "Faire une pause n'est pas fuir : c'est éviter de dire ou faire quelque chose que tu regretterais.", "ESC/exploser"),
        q("e2-danger", E, "Le soir", "Un homme te suit en t'insultant depuis la gare. Il se rapproche.", listOf(
            "Tu te retournes pour le confronter.",
            "Tu vas vers un lieu ouvert et fréquenté (magasin, café), et tu appelles le 17 si tu te sens menacé{e}.",
            "Tu rentres chez toi pour qu'il sache où tu habites.",
        ), 1, "En cas de danger, on ne répond plus : on se met en sécurité. Ne le mène pas jusqu'à chez toi.", "ESC/danger"),
        q("e2-pique", E, "Comprendre", "À la toute première pique, quel est le but ?", listOf(
            "Écraser l'autre pour qu'il n'ose plus jamais.",
            "Montrer calmement que ça ne marche pas sur toi, en une phrase, sans en faire un drame.",
            "Partir en courant.",
        ), 1, "À la première marche, une réponse courte et calme suffit souvent à décourager. Pas besoin de frapper fort.", "ESC/pique"),
        q("e2-apres", E, "Le lendemain", "Hier, une moquerie a dégénéré en dispute. Aujourd'hui, tu revois la personne.", listOf(
            "Tu fais comme si de rien n'était, en espérant qu'elle oublie.",
            "Tu lui dis calmement : « Hier, ça a dérapé. Je ne veux plus de ces blagues, et je ne veux pas non plus qu'on se crie dessus. »",
            "Tu reprends la dispute là où elle s'était arrêtée.",
        ), 1, "Revenir à froid permet de poser la limite sans l'émotion du moment. C'est souvent plus efficace que sur le coup.", "REPLY/apres"),
        q("e2-partir", E, "En soirée", "Un invité continue de te provoquer malgré tes réponses calmes. Que fais-tu ?", listOf(
            "Tu restes à côté de lui toute la soirée pour lui montrer que tu n'as pas peur.",
            "Tu changes de pièce ou de groupe. Partir dignement n'est pas perdre.",
            "Tu lui jettes ton verre.",
        ), 1, "Quand quelqu'un cherche le conflit, lui retirer ta présence est souvent la réponse la plus forte.", "REPLY/partir"),
        q("e2-colere", E, "Comprendre", "Hausser le ton une fois, fermement, pour dire « Ça suffit ! »…", listOf(
            "Est toujours très mal vu.",
            "Peut être accepté si c'est bref, après des demandes calmes, et sans insulte.",
            "Doit être fait à chaque désaccord.",
        ), 1, "Une colère courte et contrôlée, quand elle est justifiée, est comprise par la plupart des gens. Les insultes et les cris répétés, non.", "SOCIAL/colere"),
        q("e2-distance", E, "Avec un ami", "Un ami se moque régulièrement de toi malgré tes demandes. Tu as le droit…", listOf(
            "De prendre tes distances : le voir moins, ou plus du tout.",
            "Seulement de te taire.",
            "De le ridiculiser sur les réseaux.",
        ), 0, "Prendre ses distances avec quelqu'un qui ne respecte pas tes limites est accepté et sain.", "SOCIAL/distance"),
        q("e2-spirale", E, "Comprendre", "Pourquoi une moquerie peut-elle « s'emballer » ?", listOf(
            "Parce que chaque réponse plus dure justifie la suivante, et que personne ne veut « perdre » devant les autres.",
            "Parce que c'est la faute de la météo.",
            "Parce qu'il ne faut jamais répondre.",
        ), 0, "C'est une spirale : pour l'arrêter, il suffit que l'un des deux ne surenchérisse plus.", "LEARN/spirale"),

        // ——— Mes attitudes ———
        q("a2-casque", A, "Dans les transports", "Tu mets un casque antibruit dans le bus, parce que le bruit te fatigue. Aux yeux des gens, c'est…", listOf(
            "Mal vu.",
            "Accepté : beaucoup de gens portent un casque dans les transports.",
            "Interdit.",
        ), 1, "C'est très courant. Si quelqu'un te parle, tu peux l'enlever un instant pour lui répondre.", "ATTITUDE/dehors"),
        q("a2-caisse-auto", A, "Au supermarché", "Tu préfères les caisses automatiques pour ne pas parler. C'est…", listOf(
            "Accepté : elles sont là pour ça.",
            "Impoli envers les caissiers.",
            "Réservé aux personnes pressées.",
        ), 0, "Choisir la caisse qui te convient est ton droit. Un petit « bonjour » si un employé t'aide reste apprécié.", "ATTITUDE/dehors"),
        q("a2-sujet-passion", A, "Dans une conversation", "Tu parles depuis 15 minutes de ta passion (les trains). L'autre répond par « hm hm » et regarde son téléphone.", listOf(
            "Tu continues : c'est intéressant.",
            "Tu t'arrêtes et tu lui poses une question sur lui : « Et toi, tu as une passion ? »",
            "Tu lui reproches de ne pas écouter.",
        ), 1, "Les réponses courtes et le regard ailleurs sont des signes de lassitude. Passer la parole rééquilibre l'échange.", "ATTITUDE/conversation"),
        q("a2-silence", A, "Dans une conversation", "Il y a un silence de quelques secondes pendant un café avec un collègue.", listOf(
            "C'est une catastrophe : il faut parler de n'importe quoi tout de suite.",
            "C'est normal. Tu peux laisser passer, ou poser une question simple sur son week-end.",
            "Tu dois partir.",
        ), 1, "Les petits silences sont normaux dans une conversation. Avoir deux ou trois questions simples en réserve aide.", "ATTITUDE/conversation"),
        q("a2-stim", A, "Au travail", "Tu fais tourner un objet dans tes mains pendant une réunion pour te concentrer.", listOf(
            "C'est accepté s'il est discret et silencieux.",
            "C'est toujours mal vu.",
            "C'est interdit au travail.",
        ), 0, "Beaucoup de gens bougent pour se concentrer (stylo, balle). S'il fait du bruit ou attire l'attention, choisis un objet plus discret.", "ATTITUDE/corps"),
        q("a2-distance", A, "Dans la file d'attente", "À quelle distance te tenir de la personne devant toi dans une file d'attente en France ?", listOf(
            "Collé{e} à elle, pour ne pas perdre ta place.",
            "Environ un bras de distance (un mètre).",
            "Cinq mètres.",
        ), 1, "Un bras de distance est la norme avec des inconnus. Trop près met mal à l'aise.", "ATTITUDE/corps"),
        q("a2-anniv", A, "Avec ta famille", "Tu ne veux pas d'une grande fête pour ton anniversaire, juste un repas calme.", listOf(
            "Tu as le droit de le dire : « Cette année, j'aimerais juste un repas calme avec vous. »",
            "Tu dois accepter la fête pour faire plaisir.",
            "Tu ne viens pas à ta propre fête sans prévenir.",
        ), 0, "Dire ce qui te fait plaisir, à l'avance et gentiment, est accepté. Prévenir évite les déceptions.", "ATTITUDE/proches"),
        q("a2-avis", A, "Dire la vérité", "Un ami te montre ses photos de vacances et demande ce que tu en penses. Elles sont floues.", listOf(
            "« Elles sont nulles, toutes floues. »",
            "« Ça a l'air d'être un super endroit ! Celle-ci est ma préférée. »",
            "« Je n'ai pas d'avis. » Et tu rends le téléphone.",
        ), 1, "Être franc ne veut pas dire tout dire. Tu peux parler sincèrement de ce qui est réussi, sans mentir.", "ATTITUDE/franchise"),
        q("a2-critique", A, "Au travail", "Un collègue te demande ton avis sur son rapport, qui contient plusieurs erreurs.", listOf(
            "« Il y a beaucoup d'erreurs, c'est mauvais. »",
            "« La structure est claire. J'ai repéré trois erreurs de chiffres, je te les montre ? »",
            "« C'est parfait ! » alors que ce n'est pas vrai.",
        ), 1, "Un avis utile : un point positif vrai, puis les problèmes précis, avec une proposition d'aide.", "ATTITUDE/franchise"),
        q("a2-pleurer", A, "Montrer ce que tu ressens", "Tu as besoin de pleurer au travail après une mauvaise nouvelle.", listOf(
            "C'est interdit.",
            "C'est accepté : tu peux t'isoler un moment (toilettes, dehors) et dire si besoin « J'ai eu une mauvaise nouvelle, ça va aller ».",
            "Tu dois rentrer chez toi sans prévenir.",
        ), 1, "Tout le monde a des émotions. S'isoler un instant et dire une phrase simple suffit, sans tout expliquer.", "ATTITUDE/emotions"),
        q("a2-groupe-ecouter", A, "En groupe", "Dans un groupe, tu ne parles presque pas, tu écoutes. C'est…", listOf(
            "Accepté : tu peux participer à ta façon. Une question ou un sourire de temps en temps montre que tu suis.",
            "Très impoli.",
            "Obligatoire.",
        ), 0, "Parler peu est accepté. Montrer de temps en temps que tu écoutes aide les autres à le comprendre.", "ATTITUDE/groupe"),
        q("a2-groupe-partir", A, "En soirée", "Tu es fatigué{e} au bout d'une heure de soirée, trop de bruit.", listOf(
            "Tu pars sans dire au revoir, en cachette.",
            "Tu remercies l'hôte et tu pars : « Merci pour l'invitation, je vais rentrer. »",
            "Tu restes jusqu'au bout même si tu te sens très mal.",
        ), 1, "Partir tôt est accepté. Dire au revoir et merci à l'hôte, c'est tout ce qu'on attend.", "ATTITUDE/groupe"),
        q("a2-travail-pause", A, "Au travail", "Tu préfères passer ta pause seul{e}, au calme, plutôt qu'à la machine à café.", listOf(
            "Accepté, surtout si tu restes aimable le reste du temps. Une pause avec les autres de temps en temps aide à créer du lien.",
            "Mal vu dans toutes les entreprises.",
            "Tu dois prévenir ton chef.",
        ), 0, "Prendre du calme est un besoin normal. Un « Je vais me poser un peu au calme » suffit si on te pose la question.", "ATTITUDE/travail"),
        q("a2-etre-soi", A, "Être toi-même", "Tu n'aimes pas les blagues et tu ne ris pas toujours quand les autres rient.", listOf(
            "Tu dois faire semblant de rire à chaque fois.",
            "C'est accepté. Un sourire poli suffit souvent quand tu ne trouves pas ça drôle.",
            "Tu dois expliquer pourquoi la blague n'est pas drôle.",
        ), 1, "Tu n'as pas à forcer ton rire. Un sourire montre que tu es dans l'échange, sans mentir.", "ATTITUDE/etre-soi"),
        q("a2-maniere", A, "Comprendre", "Qu'est-ce qui compte le plus pour qu'une attitude soit acceptée ?", listOf(
            "La manière : prévenir, rester poli, expliquer en une phrase si besoin.",
            "Le fait de ne jamais rien expliquer.",
            "Faire exactement comme tout le monde.",
        ), 0, "La même attitude (partir tôt, refuser) passe bien ou mal selon la manière. C'est le cœur de la rubrique « Mes attitudes ».", "ATTITUDE/maniere"),

        // ——— La loi ———
        q("loi2-injure-net", L, "Sur les réseaux", "Quelqu'un t'insulte publiquement en commentaire sous ta photo. Est-ce une injure au sens de la loi ?", listOf(
            "Oui : une insulte publique, y compris sur internet, est une injure punie par la loi.",
            "Non : internet n'est pas concerné par la loi.",
            "Seulement si c'est écrit en majuscules.",
        ), 0, "L'injure publique est punie, sur internet comme ailleurs. Fais des captures (avec la date et l'adresse de la page) avant qu'elle ne soit effacée.", "RIGHTS/injure"),
        q("loi2-injure-handicap", L, "Comprendre la loi", "Une injure à cause de ton handicap (par exemple ton autisme)…", listOf(
            "Est punie plus sévèrement qu'une injure ordinaire.",
            "N'est pas punie.",
            "Est punie seulement si elle est dite deux fois.",
        ), 0, "Le handicap est une circonstance aggravante : la loi punit plus lourdement les injures liées au handicap.", "RIGHTS/handicap"),
        q("loi2-discrimination", L, "Au travail", "Un employeur te dit : « On ne prend pas d'autistes, ça pose trop de problèmes. »", listOf(
            "C'est son droit.",
            "C'est une discrimination liée au handicap, interdite par la loi. Tu peux saisir le Défenseur des droits.",
            "Il faut le remercier pour sa franchise.",
        ), 1, "Refuser un emploi à cause d'un handicap est une discrimination. Le Défenseur des droits peut t'aider, gratuitement.", "RIGHTS/handicap"),
        q("loi2-menace", L, "Par message", "Quelqu'un t'écrit : « Je vais te casser la gueule quand je te croise. »", listOf(
            "Ce n'est rien, juste des mots.",
            "C'est une menace, punie par la loi. Garde le message et tu peux porter plainte.",
            "Tu dois répondre par une menace plus forte.",
        ), 1, "Une menace de violence, surtout écrite, est punie. Ne réponds pas sur le même ton : garde la preuve.", "RIGHTS/menaces"),
        q("loi2-harcel-colleg", L, "Au travail", "Des remarques humiliantes répétées de la part d'un collègue, qui dégradent ta santé, peuvent être…", listOf(
            "Du harcèlement moral, puni par la loi.",
            "Toujours de simples blagues.",
            "Ta faute.",
        ), 0, "Le harcèlement moral, ce sont des agissements répétés qui dégradent tes conditions de travail ou ta santé. Note les faits et parle-en.", "RIGHTS/harcelement"),
        q("loi2-harcel-preuves", L, "Comprendre la loi", "Quelles preuves aident le plus dans un dossier de harcèlement ?", listOf(
            "Tes souvenirs, de mémoire, un an après.",
            "Des faits notés au fur et à mesure (date, lieu, mots exacts), des captures, des témoins, des certificats médicaux.",
            "Un enregistrement de ta propre colère.",
        ), 1, "Un carnet tenu régulièrement donne de la force à ton dossier. C'est le rôle du Carnet de Panache.", "RIGHTS/harcelement"),
        q("loi2-diffam", L, "Au travail", "Un collègue raconte à tout le service que tu as volé dans la caisse, ce qui est faux.", listOf(
            "C'est de la diffamation : l'accusation d'un fait précis et faux, qui porte atteinte à ta réputation.",
            "C'est une simple opinion.",
            "C'est une injure.",
        ), 0, "La diffamation, c'est accuser quelqu'un d'un fait précis qui nuit à son honneur. L'injure, c'est une insulte sans fait précis.", "RIGHTS/diffamation"),
        q("loi2-legitime", L, "Dans la rue", "Quelqu'un t'insulte puis s'en va. Tu le rattrapes et tu le frappes. Est-ce de la légitime défense ?", listOf(
            "Oui, il t'a insulté{e}.",
            "Non : la légitime défense répond à une attaque en cours, de façon proportionnée. Frapper quelqu'un qui s'en va n'en est pas.",
            "Oui, si tu étais très en colère.",
        ), 1, "Les mots ne justifient pas des coups, et la légitime défense doit être immédiate et proportionnée. Là, c'est toi qui serais poursuivi{e}.", "RIGHTS/violences"),
        q("loi2-plainte-ou", L, "Comprendre la loi", "Où peux-tu porter plainte ?", listOf(
            "Dans n'importe quel commissariat ou gendarmerie, ou par écrit au procureur de la République.",
            "Seulement dans le commissariat de ton quartier.",
            "Seulement auprès de ton employeur.",
        ), 0, "Tu peux porter plainte dans n'importe quel commissariat ou gendarmerie de France, et ils doivent l'enregistrer.", "RIGHTS/plainte"),
        q("loi2-main-courante", L, "Comprendre la loi", "Quelle est la différence entre une main courante et une plainte ?", listOf(
            "Aucune.",
            "La main courante signale des faits sans lancer de poursuites. La plainte demande que l'auteur soit poursuivi.",
            "La main courante coûte de l'argent.",
        ), 1, "La main courante garde une trace (utile si ça continue). La plainte lance une enquête.", "RIGHTS/plainte"),
        q("loi2-enregistrer", L, "Comprendre la loi", "Tu filmes quelqu'un qui t'insulte dans la rue et tu publies la vidéo avec son visage sur les réseaux. Est-ce sans risque ?", listOf(
            "Oui, il l'a mérité.",
            "Non : publier son image sans accord peut se retourner contre toi. Garde la vidéo comme preuve, sans la diffuser.",
            "Oui, si tu ajoutes de la musique.",
        ), 1, "La vidéo peut servir de preuve pour une plainte. La publier pour l'humilier, non : tu pourrais être poursuivi{e} à ton tour.", "RIGHTS/toujours"),
        q("loi2-numero", L, "Comprendre la loi", "Quel numéro appeler pour être aidé{e} gratuitement après avoir été victime (écoute, conseils, démarches) ?", listOf(
            "Le 116 006 (France Victimes).",
            "Le 3615.",
            "Le numéro de ton opérateur téléphonique.",
        ), 0, "Le 116 006 est gratuit, 7 jours sur 7. En cas de danger immédiat : 17, 112, ou SMS au 114.", "RIGHTS/numeros"),

        // ——— Lire les signes ———
        q("s2-interet-regards", S, "En soirée", "Une femme croise ton regard plusieurs fois, sourit, et vient se placer près de ton groupe. Qu'est-ce que ça peut indiquer ?", listOf(
            "Un intérêt possible : plusieurs signes vont dans le même sens. Tu peux engager une conversation légère.",
            "Une certitude qu'elle veut sortir avec toi.",
            "Rien du tout.",
        ), 0, "Plusieurs signes ensemble rendent l'intérêt probable, jamais certain. Une conversation légère permet de vérifier.", "FLIRT/interet"),
        q("s2-interet-questions", S, "Au café", "Elle te pose des questions sur toi, rebondit sur tes réponses et prolonge la conversation. C'est…", listOf(
            "Un bon signe d'intérêt, au moins pour la conversation.",
            "Un signe qu'elle s'ennuie.",
            "Une preuve d'amour.",
        ), 0, "Poser des questions et prolonger l'échange montre de l'intérêt. Pour savoir si c'est romantique, il faut d'autres signes, ou demander.", "FLIRT/interet"),
        q("s2-interet-poli", S, "Au travail", "Une collègue est souriante et gentille avec toi. Est-ce forcément un signe qu'elle te drague ?", listOf(
            "Oui, toujours.",
            "Non : beaucoup de gens sont souriants et gentils par politesse ou par sympathie.",
            "Oui, si elle te dit bonjour.",
        ), 1, "La gentillesse seule n'est pas un signe de séduction. Regarde si elle cherche à passer du temps seule avec toi, en dehors du nécessaire.", "FLIRT/interet"),
        q("s2-desinteret-court", S, "Au bar", "Tu parles à une femme. Elle répond en un mot, garde son corps tourné vers ses amies et regarde son téléphone.", listOf(
            "Elle est timide : insiste.",
            "Ce sont des signes de désintérêt. Tu termines poliment : « Bonne soirée ! »",
            "Elle joue à se faire désirer.",
        ), 1, "Réponses courtes, corps tourné ailleurs, téléphone : elle ne souhaite pas poursuivre. Partir poliment te fait garder une bonne image.", "FLIRT/desinteret"),
        q("s2-desinteret-occupee", S, "Dans la rue", "Elle a des écouteurs, marche vite et regarde droit devant elle.", listOf(
            "C'est le moment idéal pour l'aborder.",
            "Elle n'est pas disponible pour une conversation : mieux vaut ne pas l'aborder.",
            "Tu la suis jusqu'à ce qu'elle s'arrête.",
        ), 1, "Écouteurs et pas pressé signifient « je ne veux pas être dérangée ». Le respecter est la base.", "FLIRT/desinteret"),
        q("s2-desinteret-bras", S, "Au café", "Pendant que tu parles, elle croise les bras, recule sa chaise et regarde la sortie.", listOf(
            "Elle a froid, continue.",
            "Elle semble mal à l'aise : tu peux demander « Je te dérange ? » ou proposer de t'arrêter là.",
            "Elle te teste : il faut insister.",
        ), 1, "Plusieurs signes de recul ensemble indiquent un malaise. Le remarquer et lui laisser une porte de sortie est respectueux.", "FLIRT/desinteret"),
        q("s2-flirt-def", S, "Comprendre", "Le flirt, c'est…", listOf(
            "Un jeu léger, réciproque, où on se montre qu'on se plaît, sans pression.",
            "Insister jusqu'à obtenir un rendez-vous.",
            "Faire des remarques sexuelles.",
        ), 0, "Le flirt est un jeu à deux, léger, où chacun peut avancer ou s'arrêter à tout moment.", "FLIRT/flirt"),
        q("s2-flirt-taquin", S, "Au café", "Elle te taquine gentiment : « Toi, tu as l'air d'être du genre à arriver en avance partout ! » en souriant.", listOf(
            "Tu te vexes et tu te justifies.",
            "Tu joues le jeu en souriant : « Coupable ! Et toi, du genre à arriver pile à l'heure en courant ? »",
            "Tu lui fais une remarque méchante.",
        ), 1, "Une taquinerie légère avec un sourire est souvent du flirt. Y répondre sur le même ton, gentiment, entretient le jeu.", "FLIRT/flirt"),
        q("s2-compliment-bon", S, "Au rendez-vous", "Lequel de ces compliments est le mieux reçu en général à un premier rendez-vous ?", listOf(
            "« Tu as un corps magnifique. »",
            "« J'adore ta façon de raconter les histoires, tu me fais vraiment rire. »",
            "« Tu es beaucoup plus jolie que ton ex sûrement. »",
        ), 1, "Un compliment sur un choix, une qualité ou une passion est bien reçu. Les compliments sur le corps, surtout tôt, peuvent mettre mal à l'aise.", "FLIRT/compliments"),
        q("s2-compliment-rue", S, "Dans la rue", "Tu croises une inconnue que tu trouves très belle. Lui dire « Vous êtes magnifique ! » en passant, c'est…", listOf(
            "Toujours apprécié.",
            "Souvent vécu comme gênant, voire inquiétant, venant d'un inconnu.",
            "Obligatoire pour être poli.",
        ), 1, "Beaucoup de femmes vivent les remarques sur leur physique dans la rue comme du harcèlement. Si tu veux l'aborder, une question ou un commentaire sur le contexte est mieux reçu.", "FLIRT/compliments"),
        q("s2-compliment-repete", S, "Au rendez-vous", "Tu lui as déjà fait trois compliments en dix minutes. Faut-il continuer ?", listOf(
            "Oui, plus il y en a, mieux c'est.",
            "Non : un ou deux compliments sincères suffisent. Trop de compliments mettent la pression et perdent leur valeur.",
            "Oui, en augmentant à chaque fois.",
        ), 1, "Un compliment rare et précis vaut plus que dix compliments vagues.", "FLIRT/compliments"),
        q("s2-malvu-insister", S, "En soirée", "Elle a dit qu'elle avait un copain. Tu demandes quand même son numéro « au cas où ».", listOf(
            "C'est une bonne idée, on ne sait jamais.",
            "C'est mal vu : elle a donné une réponse, il faut la respecter.",
            "C'est obligatoire pour montrer ta motivation.",
        ), 1, "Insister après une réponse, même indirecte, met mal à l'aise. « D'accord, bonne soirée ! » te laisse une bonne image.", "FLIRT/malvu"),
        q("s2-malvu-toucher", S, "Au bar", "Tu poses la main sur sa taille sans lui avoir demandé, alors que vous venez de vous rencontrer.", listOf(
            "C'est mal vu : un contact sur le corps sans accord met mal à l'aise et peut être une agression.",
            "C'est romantique.",
            "C'est accepté si tu souris.",
        ), 0, "Pas de contact physique sans signe clair, ou sans demander. Au début, même un contact léger doit venir d'elle ou être accepté.", "FLIRT/malvu"),
        q("s2-malvu-messages", S, "Par message", "Elle ne répond pas depuis hier. Tu lui envoies cinq messages de suite pour savoir pourquoi.", listOf(
            "C'est normal, tu t'inquiètes.",
            "C'est mal vu : ça met la pression. Un seul message, puis tu attends.",
            "C'est une preuve d'intérêt appréciée.",
        ), 1, "Plusieurs messages sans réponse donnent une impression d'insistance. Laisse-lui le temps, et accepte le silence s'il dure.", "FLIRT/malvu"),

        // ——— Consentement et refus ———
        q("c-bisou", S, "À la fin d'un rendez-vous", "Le rendez-vous s'est bien passé. Tu as envie de l'embrasser. Que fais-tu ?", listOf(
            "Tu l'embrasses par surprise : c'est plus romantique.",
            "Tu demandes : « J'ai très envie de t'embrasser. Ça te dirait ? » et tu respectes sa réponse.",
            "Tu attends qu'elle t'embrasse, et tu boudes si elle ne le fait pas.",
        ), 1, "Demander n'est pas « tue-l'amour » : c'est respectueux, et beaucoup de femmes trouvent ça rassurant.", "FLIRT/consentement"),
        q("c-silence", S, "Comprendre", "Si elle ne dit rien et ne bouge pas quand tu t'approches pour l'embrasser…", listOf(
            "Ça veut dire oui.",
            "Ce n'est pas un oui. Le silence ou l'immobilité peuvent être de la gêne ou de la peur : arrête-toi et demande.",
            "Il faut continuer.",
        ), 1, "Le consentement est un oui clair, en mots ou en gestes enthousiastes. Dans le doute, on s'arrête.", "FLIRT/consentement"),
        q("c-alcool", S, "En soirée", "Elle a beaucoup bu et parle avec difficulté. Elle te dit qu'elle veut venir chez toi.", listOf(
            "Tu acceptes : elle l'a dit.",
            "Tu refuses gentiment, tu t'assures qu'elle rentre en sécurité (taxi, amie), et tu proposes de vous revoir un autre jour.",
            "Tu lui proposes encore à boire.",
        ), 1, "Une personne très ivre ne peut pas donner un consentement valable. La protéger, c'est respecter la personne qu'elle sera demain.", "FLIRT/consentement"),
        q("c-change-avis", S, "Comprendre", "Elle avait dit oui pour aller chez toi, puis elle dit qu'elle préfère rentrer.", listOf(
            "Elle n'a pas le droit de changer d'avis.",
            "Elle a le droit de changer d'avis à tout moment. « D'accord, pas de souci. Rentre bien ! »",
            "Tu lui rappelles qu'elle avait dit oui.",
        ), 1, "Le consentement se donne à chaque étape, et peut être retiré à tout moment. Respecter ce changement est indispensable.", "FLIRT/consentement"),
        q("c-peutetre", S, "Par message", "Tu proposes un verre. Elle répond : « Peut-être, je vais voir… » puis ne revient pas vers toi.", listOf(
            "C'est un oui caché : relance-la tous les jours.",
            "C'est souvent un non poli. Tu peux répondre « Pas de souci, dis-moi si tu as envie ! » et ne pas insister.",
            "Il faut lui demander pourquoi elle n'est pas sûre.",
        ), 1, "Beaucoup de gens disent non de façon indirecte. Laisser la porte ouverte sans insister est la réponse la plus élégante.", "FLIRT/rejet"),
        q("c-refus-reaction", S, "Dans un café", "Tu as proposé à une femme de prendre un verre. Elle dit : « Non merci, je ne suis pas intéressée. »", listOf(
            "« D'accord, bonne journée ! » avec un sourire, et tu t'en vas.",
            "« Pourquoi ? Je ne suis pas assez bien pour toi ? »",
            "Tu insistes : « Allez, juste un ! »",
        ), 0, "Accepter un refus avec le sourire montre de la maturité. C'est aussi ce qui laisse le meilleur souvenir de toi.", "FLIRT/rejet"),
        q("c-refus-pas-jugement", S, "Comprendre", "Un refus veut dire…", listOf(
            "Que tu ne vaux rien.",
            "Qu'il n'y a pas de rencontre entre vous à ce moment-là. Ce n'est pas un jugement sur ta valeur.",
            "Qu'il faut abandonner la séduction pour toujours.",
        ), 1, "Les refus font partie de la séduction pour tout le monde. Elle peut avoir quelqu'un, ne pas être disponible, ou simplement ne pas ressentir d'attirance.", "FLIRT/rejet"),
        q("c-refus-ami", S, "Avec une amie", "Tu as dit à une amie que tu étais amoureux d'elle. Elle répond qu'elle ne ressent pas la même chose, mais qu'elle tient à votre amitié.", listOf(
            "Tu coupes les ponts pour la punir.",
            "Tu la remercies pour sa franchise. Tu peux prendre un peu de distance le temps que ça passe, et le lui dire.",
            "Tu continues à lui faire la cour pour la faire changer d'avis.",
        ), 1, "Tu as le droit d'avoir besoin de distance. Le dire simplement (« J'ai besoin d'un peu de temps ») est respectueux pour vous deux.", "FLIRT/rejet"),
        q("c-proteger-pression", S, "Au rendez-vous", "Elle insiste pour que tu boives plus alors que tu as dit que tu ne voulais plus.", listOf(
            "Tu bois pour lui faire plaisir.",
            "« Non merci, je suis bien comme ça. » Ton consentement compte aussi.",
            "Tu pars sans rien dire.",
        ), 1, "Le respect va dans les deux sens. Tu as le droit de dire non, à n'importe quel moment, toi aussi.", "FLIRT/proteger"),
        q("c-proteger-lieu", S, "Premier rendez-vous", "Pour un premier rendez-vous avec quelqu'un rencontré sur une appli, quel lieu est le plus prudent ?", listOf(
            "Chez elle ou chez toi.",
            "Un lieu public (café, parc animé), en prévenant un proche.",
            "Un endroit isolé pour être tranquilles.",
        ), 1, "Un lieu public protège les deux personnes. Prévenir un proche est une bonne habitude, pour toi aussi.", "FLIRT/proteger"),
        q("c-proteger-argent", S, "Comprendre", "Une personne rencontrée depuis peu te demande de lui prêter de l'argent pour un problème urgent.", listOf(
            "Tu acceptes : c'est une preuve d'amour.",
            "Tu refuses : c'est un signal d'alerte classique. Une personne sincère ne demande pas d'argent si tôt.",
            "Tu donnes la moitié.",
        ), 1, "Les demandes d'argent rapides sont le signe le plus fréquent d'une arnaque sentimentale.", "FLIRT/proteger"),
        q("c-demander-geste", S, "Au cinéma", "Tu voudrais lui prendre la main pendant le film. Comment faire ?", listOf(
            "Tu la prends de force.",
            "Tu poses ta main près de la sienne, paume ouverte, ou tu demandes doucement « Je peux ? ». Si elle ne répond pas, tu n'insistes pas.",
            "Tu attends la fin du film et tu boudes.",
        ), 1, "Proposer un geste en laissant l'autre libre de répondre est une façon respectueuse d'avancer.", "FLIRT/consentement"),

        // ——— Aborder et proposer ———
        q("ab-activite", S, "À un cours de danse", "Tu apprécies une femme rencontrée au cours de danse. Quelle est une bonne façon d'aller plus loin ?", listOf(
            "Lui proposer un verre après le cours, avec le groupe d'abord, ou seule si vous avez déjà bien parlé.",
            "Lui écrire une lettre d'amour de trois pages.",
            "La suivre jusqu'à chez elle.",
        ), 0, "Dans une activité commune, on a le temps : on parle plusieurs fois, puis on propose quelque chose de simple.", "APPROACH/activite"),
        q("ab-travail", S, "Au travail", "Une collègue te plaît. Qu'est-ce qui est le plus prudent ?", listOf(
            "Lui faire des compliments sur son physique en réunion.",
            "Apprendre à la connaître normalement, et proposer une seule fois un café en dehors du travail. Si c'est non, ne pas reproposer.",
            "Lui envoyer des messages tous les soirs.",
        ), 1, "Au travail, un non doit être respecté encore plus strictement : elle doit pouvoir continuer à travailler à l'aise avec toi.", "APPROACH/travail"),
        q("ab-soiree", S, "En soirée", "Tu veux parler à une femme dans une soirée chez des amis. Comment commencer ?", listOf(
            "« Salut, comment tu connais Léa ? » (l'hôte)",
            "« T'es célibataire ? »",
            "Tu la regardes fixement jusqu'à ce qu'elle vienne.",
        ), 0, "Le contexte commun (l'hôte, la musique, le repas) est la façon la plus naturelle d'engager la conversation.", "APPROACH/soiree"),
        q("ab-rdv-proposer", S, "Par message", "Vous échangez depuis une semaine, la conversation est agréable. Quelle proposition est la meilleure ?", listOf(
            "« On pourrait se voir un jour peut-être, enfin si tu veux, je sais pas. »",
            "« J'aime bien discuter avec toi. Ça te dirait un café jeudi ou samedi ? »",
            "« Viens chez moi ce soir. »",
        ), 1, "Une proposition claire, précise et facile à accepter. Laisser un choix de jours aide l'autre à répondre.", "FLIRT/premierrdv"),
        q("ab-rdv-duree", S, "Premier rendez-vous", "Pour un premier rendez-vous, quelle durée est souvent idéale ?", listOf(
            "Toute une journée, avec trois activités.",
            "Une heure ou deux, autour d'un café ou d'une balade. On peut prolonger si ça se passe bien.",
            "Dix minutes.",
        ), 1, "Un rendez-vous court enlève de la pression et laisse l'envie de se revoir.", "FLIRT/premierrdv"),
        q("ab-autisme-quand", S, "Parler de ton autisme", "Quand parler de ton autisme à quelqu'un qui te plaît ?", listOf(
            "Jamais : il faut le cacher.",
            "Quand tu le souhaites. Beaucoup choisissent de le dire assez tôt, simplement, avec ce que ça change concrètement.",
            "Obligatoirement dans le premier message.",
        ), 1, "C'est ton choix. Le dire simplement (« Je suis autiste, alors parfois je suis direct, ce n'est jamais méchant ») aide souvent l'autre à te comprendre.", "FLIRT/autisme"),
        q("ab-messages-rythme", S, "Par message", "Elle répond à tes messages environ une fois par jour. Comment adapter ton rythme ?", listOf(
            "Tu lui écris toutes les heures.",
            "Tu suis à peu près son rythme : un message à la fois, et tu attends sa réponse.",
            "Tu arrêtes de répondre pour la rendre jalouse.",
        ), 1, "Suivre le rythme de l'autre montre ton intérêt sans mettre de pression.", "FLIRT/messages"),
        q("ab-plait", S, "Une femme à qui tu plais", "Une amie d'amie te dit en riant qu'elle aimerait bien qu'on la présente à quelqu'un comme toi. Que faire ?", listOf(
            "Rien : c'était sûrement une blague.",
            "Lui proposer simplement de vous revoir : « Ça te dirait qu'on prenne un verre ensemble un de ces jours ? »",
            "Lui demander de prouver qu'elle est sérieuse.",
        ), 1, "Quand les signes sont clairs, une proposition simple et légère est la suite naturelle. Le pire qui puisse arriver : un non poli.", "APPROACH/plait"),

        // ——— Applis de rencontre ———
        q("ap2-photo-groupe", P, "Ton profil", "Quelle photo principale choisir pour ton profil ?", listOf(
            "Une photo de groupe où on ne sait pas qui tu es.",
            "Une photo récente, seul{e}, souriant, où on voit bien ton visage.",
            "Une photo de ta voiture.",
        ), 1, "La première photo doit montrer clairement qui tu es. Les autres peuvent montrer tes activités.", "DATING/photos"),
        q("ap2-photo-lunettes", P, "Ton profil", "Des lunettes de soleil sur toutes tes photos, c'est…", listOf(
            "Une bonne idée, ça fait mystérieux.",
            "Une mauvaise idée : on ne voit pas tes yeux, et ça inspire moins confiance.",
            "Obligatoire en été.",
        ), 1, "Les yeux comptent beaucoup pour se faire une idée de quelqu'un. Garde au moins une ou deux photos sans lunettes de soleil.", "DATING/photos"),
        q("ap2-profil-vide", P, "Ton profil", "Ton texte de profil est vide. Qu'est-ce que ça change ?", listOf(
            "Rien.",
            "Les gens ont moins d'occasions d'engager la conversation. Deux ou trois phrases sur ce que tu aimes aident beaucoup.",
            "Ça attire plus de monde.",
        ), 1, "Un profil avec quelques détails concrets (passions, ce que tu cherches) donne des sujets pour le premier message.", "DATING/profil"),
        q("ap2-profil-negatif", P, "Ton profil", "Laquelle de ces phrases éviter dans ton profil ?", listOf(
            "« J'adore les randonnées et les jeux de société. »",
            "« Pas de prise de tête, pas de menteuses, pas de gens bizarres. »",
            "« Je cherche quelqu'un avec qui partager des balades. »",
        ), 1, "Une liste d'interdits donne une image négative. Parle plutôt de ce que tu aimes et de ce que tu cherches.", "DATING/profil"),
        q("ap2-premier-salut", P, "Premier message", "Quel premier message a le plus de chances d'avoir une réponse ?", listOf(
            "« Salut »",
            "« J'ai vu que tu as fait le tour de Bretagne à vélo ! Quelle étape t'a le plus plu ? »",
            "« Tu es la plus belle femme de l'appli. »",
        ), 1, "Un message qui parle de son profil, avec une question ouverte, montre que tu l'as lu et donne envie de répondre.", "DATING/premier"),
        q("ap2-conv-questions", P, "Conversation", "Elle répond à tes questions, mais ne t'en pose jamais en retour, avec des messages courts.", listOf(
            "C'est un signe qu'elle est très intéressée.",
            "C'est souvent un signe d'intérêt faible. Tu peux tenter une dernière question ouverte, puis passer à autre chose si rien ne change.",
            "Tu dois lui écrire des messages encore plus longs.",
        ), 1, "Une conversation vit quand les deux posent des questions. Si ce n'est pas réciproque, ce n'est pas un échec de ta part.", "DATING/conversation"),
        q("ap2-rdv-quand", P, "Passer au rendez-vous", "Vous avez échangé une trentaine de messages agréables en quelques jours. Que faire ?", listOf(
            "Continuer à écrire pendant des mois avant de proposer.",
            "Proposer un rendez-vous simple dans un lieu public.",
            "Lui demander son adresse.",
        ), 1, "Les études montrent qu'échanger trop longtemps sans se voir crée des attentes irréalistes. Proposer assez tôt une rencontre est une bonne idée.", "DATING/rdv"),
        q("ap2-ghosting", P, "Silences", "Après deux rendez-vous, elle ne répond plus à tes messages depuis une semaine.", listOf(
            "Tu lui envoies un message par jour jusqu'à ce qu'elle réponde.",
            "Tu peux envoyer un dernier message gentil, puis passer à autre chose. Son silence est une réponse, pas un jugement sur toi.",
            "Tu publies un message en colère sur les réseaux.",
        ), 1, "Le « ghosting » est fréquent sur les applis et douloureux. Il en dit plus sur la façon de faire de l'autre que sur ta valeur.", "DATING/silences"),
        q("ap2-arnaque-lien", P, "Arnaques", "Un match te demande très vite de continuer la conversation sur une autre messagerie et t'envoie un lien pour « vérifier ton identité ».", listOf(
            "Tu cliques : c'est pour ta sécurité.",
            "C'est un signal d'arnaque classique. Tu ne cliques pas, tu ne donnes aucune information, et tu signales le profil.",
            "Tu donnes ta carte bancaire pour prouver que tu es réel.",
        ), 1, "Les arnaqueurs cherchent à sortir de l'appli et à obtenir des données ou de l'argent. Aucune vraie personne n'a besoin de ta carte bancaire.", "DATING/arnaques"),
        q("ap2-arnaque-video", P, "Arnaques", "Après trois semaines d'échanges passionnés, elle refuse toujours les appels vidéo et ne veut jamais se voir.", listOf(
            "C'est normal, elle est timide.",
            "C'est un signe possible de faux profil. Propose un court appel vidéo ; si elle refuse toujours, méfie-toi.",
            "Tu lui envoies de l'argent pour un billet de train.",
        ), 1, "Un refus persistant de se montrer en vidéo est un signal d'alerte fréquent dans les arnaques sentimentales.", "DATING/arnaques"),
        q("ap2-moral", P, "Garder le moral", "Tu n'as eu aucun match depuis deux semaines et tu as l'impression de ne rien valoir.", listOf(
            "C'est la preuve que personne ne t'aimera jamais.",
            "C'est fréquent sur les applis. Tu peux faire une pause, revoir tes photos avec un proche, et garder d'autres façons de rencontrer des gens.",
            "Tu supprimes tous tes réseaux sociaux.",
        ), 1, "Les applis donnent peu de retours et beaucoup de silence. Une pause et un regard extérieur sur ton profil aident souvent.", "DATING/moral"),
        q("ap2-demarrer", P, "Bien démarrer", "Avant de t'inscrire, qu'est-ce qui t'aide le plus ?", listOf(
            "Savoir ce que tu cherches (relation sérieuse, rencontres, amitié) et le dire dans ton profil.",
            "T'inscrire sur dix applis le même jour.",
            "Copier le profil de quelqu'un d'autre.",
        ), 0, "Savoir ce que tu cherches t'aide à choisir l'appli et à attirer des personnes qui cherchent la même chose.", "DATING/demarrer"),
    )
}
