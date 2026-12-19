package com.discolow.elan.data

/** Outil de l'appli qu'un jour du programme propose d'ouvrir. */
enum class Tool(val label: String) {
    COUNTER("Ouvrir le compteur"),
    TRANSLATOR("Ouvrir le traducteur"),
    RULES("Ouvrir mon règlement"),
    WISHES("Ouvrir mes envies"),
    VALUES("Choisir mes valeurs"),
    JOURNAL("Ouvrir le carnet"),
    DICE("Lancer le dé"),
    TEST("Refaire le questionnaire"),
    RIGHTS("Écrire ma charte des droits"),
    COMPASS("Écrire ma boussole"),
}

class Day(
    val n: Int,
    val title: String,
    /** Le « déclic » : l'idée qui retourne le cerveau. */
    val declic: String,
    /** Le défi du jour, version normale. */
    val defi: String,
    val question: String,
    /** Version plus douce, si le défi fait trop peur. */
    val doux: String? = null,
    /** Version plus osée. */
    val ose: String? = null,
    /** Une expérience : on note ce qu'on craint avant, ce qui s'est passé après. */
    val experiment: Boolean = false,
    val tool: Tool? = null,
) {
    val week get() = (n - 1) / 7 + 1
    val bilan get() = n % 7 == 0
}

class Week(val n: Int, val title: String, val subtitle: String, val intro: String)

/** État d'un jour du programme. */
enum class DayState { LOCKED, OPEN, DONE, SKIPPED }

object Program {

    val weeks = listOf(
        Week(1, "Le règlement invisible", "Repérer",
            "Tu obéis à un règlement que personne ne t'a jamais fait signer. Cette semaine, on ne change rien : on le lit. On ne peut pas désobéir à une règle qu'on ne voit pas."),
        Week(2, "Le tribunal des règles", "Questionner",
            "Tes règles ont eu tout le pouvoir sans jamais être jugées. Cette semaine, elles passent au tribunal, et c'est toi qui présides."),
        Week(3, "Retrouver tes « je veux »", "Désirer",
            "On ne sort pas d'une cage pour rester planté devant la porte. Il faut savoir où aller… oups, un « il faut ». Disons plutôt : c'est plus agréable de savoir où on a envie d'aller."),
        Week(4, "Enfreindre en douceur", "Expérimenter",
            "Ton cerveau ne croit que ce qu'il vit. Cette semaine : des expériences. Tu écris ce que tu crains, tu essaies, tu compares. Rien ne déloge une croyance comme un fait."),
        Week(5, "Prendre l'initiative", "Oser",
            "Tu sais désobéir à tes règles. Maintenant, on passe de « ne pas faire ce qu'on doit » à « faire ce qu'on veut, sans attendre qu'on te le demande »."),
        Week(6, "Vivre en « je veux »", "Choisir",
            "Dernière semaine du programme, première semaine de la suite. Un plus grand saut, de quoi tenir quand les vieilles règles reviennent, et un nouveau règlement… qui n'en est pas un."),
    )

    val days: List<Day> = buildList {
        fun d(title: String, declic: String, defi: String, question: String, doux: String? = null, ose: String? = null, exp: Boolean = false, tool: Tool? = null) =
            add(Day(size + 1, title, declic, defi, question, doux, ose, exp, tool))

        // ——— Semaine 1 : repérer ———
        d("Ce n'est pas une appli de plus à suivre",
            "Piège n°1 : transformer ce programme en un nouvel « il faut ». « Il faut que je fasse mon défi du jour. » Non.\n\nIci, rien n'est obligatoire. Tu peux sauter un jour, en faire deux, tout arrêter. Et si tu sens monter un « il faut » à propos de cette appli : bravo, tu viens d'en attraper un. C'est exactement ce qu'on chasse.",
            "Compte tes « il faut » aujourd'hui. Chaque fois que tu penses « il faut », « je dois », « je devrais », « ça ne se fait pas », appuie sur le compteur. Aucun jugement : on compte, c'est tout.",
            "Combien en as-tu attrapé ? Lequel revenait le plus souvent ?",
            doux = "Compte-les pendant une heure seulement.",
            ose = "Compte-les toute la journée, et dis « un il faut ! » à voix haute quand tu es seul·e.",
            tool = Tool.COUNTER)
        d("Qui a écrit ça ?",
            "Chaque règle a un auteur. Tes parents, l'école, un prof, un ex, une phrase entendue à 9 ans… ou toi-même, un jour où tu avais peur.\n\nLa plupart de tes règles ont été écrites par quelqu'un qui n'est plus là, ou par une version de toi qui avait 12 ans. Tu laisserais un enfant de 12 ans gérer ton agenda ?",
            "Prends trois de tes « il faut » et, pour chacun, retrouve son auteur : « Cette règle a été écrite par… ». Passe-les dans le traducteur : elles entreront dans ton règlement.",
            "Est-ce que l'auteur de ta règle la plus forte saurait mieux que toi vivre ta vie d'aujourd'hui ?",
            doux = "Une seule règle.",
            ose = "Cinq règles, et pour chacune, l'âge que tu avais quand elle est apparue.",
            tool = Tool.TRANSLATOR)
        d("Le « il faut » se déguise",
            "Les « il faut » portent des costumes : « c'est normal de… », « les gens bien… », « à mon âge… », « je n'ai pas le choix », « c'est comme ça », « je ne voudrais pas déranger ».\n\nUne règle déguisée reste une règle. Elle est même plus forte : on ne pense pas à la contester.",
            "Repère aujourd'hui au moins trois « il faut » déguisés et note leur costume. Ajoute-les au compteur.",
            "Quel costume ton règlement porte-t-il le plus souvent ?",
            doux = "Un seul.",
            ose = "Demande à un proche quelles phrases de ce genre il t'entend dire souvent.",
            tool = Tool.COUNTER)
        d("La facture",
            "Chaque règle te protège de quelque chose : du jugement, du rejet, du désordre, de la honte. C'est pour ça qu'elle tient.\n\nMais chaque règle a aussi un prix : du temps, de la spontanéité, des envies avortées, des choses jamais dites. On ne fait jamais la facture. Aujourd'hui, si.",
            "Pour ta règle la plus présente, écris deux colonnes : « De quoi elle me protège » et « Ce qu'elle me coûte » (cette semaine, cette année, depuis toujours).",
            "La protection vaut-elle vraiment ce prix-là ?",
            tool = Tool.RULES)
        d("Où est passé le « je veux » ?",
            "Essaie de dire, sans réfléchir, trois choses que tu veux là, maintenant. Pas ce que tu devrais vouloir : ce que tu veux.\n\nSi c'est difficile, ce n'est pas que tu n'as pas d'envies. C'est que ta radio intérieure des envies est réglée si bas qu'on ne l'entend plus. Ça se remonte, comme un muscle.",
            "Trois fois aujourd'hui, arrête-toi et demande-toi : « qu'est-ce que je veux, là, tout de suite ? ». Réponds la première chose qui vient, même minuscule (de l'eau, m'asseoir, sortir, rien).",
            "La réponse venait-elle vite ou lentement ? Qu'est-ce qui t'a surpris·e ?",
            doux = "Une fois dans la journée.",
            ose = "Et à chaque fois, fais-le dans la minute si c'est possible.")
        d("Penser n'est pas obéir",
            "« Il faut que je range » est une pensée, pas un ordre. Ton cerveau fabrique des phrases comme ton ventre fabrique des gargouillis. Tu n'obéis pas à ton ventre qui gargouille.\n\nEssaie : « Il faut que je range. » Puis : « J'ai la pensée qu'il faut que je range. » Puis : « Je remarque que j'ai la pensée qu'il faut que je range. » Sens la distance qui apparaît ? C'est de la place pour choisir.",
            "Applique la formule « Je remarque que j'ai la pensée que… » à chaque « il faut » de la journée. Sans rien faire d'autre : ni obéir, ni lutter.",
            "La phrase pèse-t-elle autant, une fois précédée de « je remarque que j'ai la pensée que » ?",
            ose = "Répète un de tes « il faut » à voix haute, très lentement, avec une voix de dessin animé, dix fois de suite.")
        d("Bilan : mon règlement intérieur",
            "Une semaine à lire le règlement. Il est temps de le voir en entier.\n\nÉcrire ses règles noir sur blanc, c'est déjà les faire passer du statut de « vérités » à celui de « choix possibles ». Une vérité, on la subit. Un choix, on peut le refaire.",
            "Ouvre « Mon règlement » : vérifie qu'il contient tes cinq règles les plus fortes (ajoute-les avec le traducteur sinon).",
            "Si ton meilleur ami vivait sous ce règlement, que lui dirais-tu ?",
            tool = Tool.RULES)

        // ——— Semaine 2 : questionner ———
        d("Sinon quoi ?",
            "Derrière chaque « il faut » se cache un « sinon… ». Sinon quoi, exactement ? On ne termine presque jamais la phrase : elle reste un brouillard menaçant. Et le brouillard fait plus peur que la chose.\n\nTermine la phrase. Puis demande : « et alors ? ». Puis encore « et alors ? ».",
            "Pour une de tes règles : « Si je ne le fais pas, alors… », puis « et alors ? » cinq fois de suite. Note où tu arrives.",
            "Le pire scénario est-il si probable ? Et s'il arrivait, serait-il vraiment insurmontable ?",
            tool = Tool.TRANSLATOR)
        d("Les preuves",
            "Un tribunal exige des preuves. Quelles preuves as-tu que ta règle est vraie ? Et quelles preuves du contraire : des gens qui ne la suivent pas et qui vont très bien ?\n\nTon cerveau a un biais de confirmation : il retient tout ce qui donne raison à la règle et oublie le reste. Aujourd'hui, tu cherches le reste.",
            "Trouve trois personnes (proches, collègues, célébrités, personnages) qui ne suivent pas une de tes règles et qui vivent très bien.",
            "Qu'est-ce que ces personnes ont de « pire » que toi ? Et de mieux ?")
        d("Personne ne te regarde (autant que tu crois)",
            "En 2000, des chercheurs (Gilovich et ses collègues) ont fait porter à des étudiants un t-shirt un peu gênant, avant de les faire entrer dans une salle pleine. Les porteurs pensaient qu'environ la moitié de la salle l'avait remarqué. En réalité : à peu près un quart.\n\nC'est l'effet projecteur : on surestime énormément l'attention que les autres nous portent. Ils pensent à eux, pas à toi. Exactement comme toi.",
            "Porte aujourd'hui un détail inhabituel (chaussettes dépareillées, une couleur que tu ne mets jamais, un accessoire bizarre) et compte combien de personnes le remarquent vraiment.",
            "Combien l'ont remarqué ? Combien pensais-tu ?",
            doux = "Un détail visible seulement de près.",
            ose = "Quelque chose de franchement voyant.",
            exp = true)
        d("Normal, selon qui ?",
            "« Ça ne se fait pas. » Où ? Quand ? Dîner à 18 h est normal en Norvège, à 22 h en Espagne. Ce qui était impensable pour tes grands-parents est banal aujourd'hui.\n\nLes normes ne sont pas des lois de la nature : ce sont des habitudes qui ont pris la grosse tête. Et une bonne partie des tiennes, tu les as inventées toi-même.",
            "Pour chaque règle de ton règlement, indique si c'est une loi, une norme vraiment partagée par presque tout le monde, ou une règle que tu as inventée.",
            "Quelle part de ton règlement est de ta propre invention ?",
            tool = Tool.RULES)
        d("Deux poids, deux mesures",
            "Tu accepterais qu'une amie arrive en retard, refuse une invitation, mange devant la télé, dise « je ne sais pas ». Toi, non. Pourquoi les autres auraient le droit, et pas toi ?\n\nSi ta règle n'est pas assez juste pour être imposée à quelqu'un que tu aimes, elle n'est pas assez juste pour toi.",
            "Prends une règle et demande-toi : est-ce que je l'imposerais à mon meilleur ami ? Si non, écris la permission que tu lui donnerais… puis adresse-la à toi-même.",
            "Quelle permission t'es-tu donnée ?",
            tool = Tool.RIGHTS)
        d("« Il faut » → « Je choisis »",
            "Remplace « il faut » par « je choisis de… parce que… ».\n\nSi la phrase tient debout, la règle devient ta décision : même action, mais tu n'es plus en train d'obéir, tu es en train de choisir. Si la phrase sonne faux, c'est que tu ne la choisis pas vraiment. Et ce que tu ne choisis pas, tu peux le lâcher.",
            "Toute la journée, reformule chaque « il faut » en « je choisis de… parce que… » ou « je choisis de ne pas… ». À voix haute ou dans ta tête.",
            "Lesquelles ont sonné faux ?",
            ose = "Et pour celles qui sonnent faux, ne le fais pas aujourd'hui.")
        d("Bilan : le verdict",
            "Une règle rigide dit « toujours » ou « jamais ». Un principe souple dit « en général, quand ça a du sens pour moi ».\n\nCe n'est pas l'anarchie : c'est passer du pilote automatique au pilotage. Tu gardes ce qui te sert, tu jettes ce qui te coûte.",
            "Rends un verdict pour chaque règle de ton règlement : abolie, assouplie (réécrite en principe souple) ou gardée (mais choisie). Une seule règle abolie suffit pour cette semaine.",
            "Quelle règle as-tu abolie ? Qu'est-ce que ça fait ?",
            tool = Tool.RULES)

        // ——— Semaine 3 : désirer ———
        d("Le catalogue des envies",
            "Tes envies sont là, enterrées sous « ce n'est pas raisonnable », « ce n'est pas le moment », « ça ne sert à rien ».\n\nOn commence petit : pas de grands rêves, des envies minuscules. Elles sont la porte d'entrée. Un « je veux une glace » n'a l'air de rien, mais c'est le même muscle que « je veux changer de vie ».",
            "Écris 20 petites choses que tu aimes ou aimerais faire, sans filtre : manger une glace en hiver, rester au lit, chanter fort, appeler quelqu'un, apprendre un truc inutile… 20, même idiotes.",
            "Laquelle t'a fait sourire en l'écrivant ?",
            doux = "Dix envies.",
            ose = "Trente, dont trois que tu n'oserais avouer à personne.",
            tool = Tool.WISHES)
        d("Sans mériter",
            "« Je me ferai plaisir quand j'aurai fini. » Mais on n'a jamais fini : il y a toujours une liste derrière la liste.\n\nTu n'as pas besoin de mériter un plaisir. Un plaisir n'est pas un salaire. C'est même souvent lui qui donne l'énergie de faire le reste.",
            "Pioche une envie dans ta liste et fais-la aujourd'hui, avant d'avoir « fini ». Sans justification. Pas parce que c'est utile : parce que tu veux.",
            "Qu'a dit la petite voix pendant que tu le faisais ? Et toi, qu'as-tu ressenti ?",
            exp = true, tool = Tool.WISHES)
        d("Boussole plutôt que cage",
            "Les règles disent comment te comporter. Les valeurs disent ce qui compte pour toi : liberté, curiosité, tendresse, création, humour, aventure…\n\nUne règle est une cage : elle interdit. Une valeur est une boussole : elle indique une direction, sans jamais t'interdire de chemin. Et une direction, on ne peut jamais l'« échouer » : on peut toujours y refaire un pas.",
            "Choisis tes trois valeurs principales. Puis trouve, pour chacune, une petite action à faire cette semaine.",
            "Qu'est-ce que tes valeurs disent de la vie que tu veux ?",
            tool = Tool.VALUES)
        d("La lettre de tes 85 ans",
            "Une infirmière en soins palliatifs, Bronnie Ware, a raconté les regrets qu'elle entendait le plus souvent chez les personnes en fin de vie. Le premier : « J'aurais aimé avoir le courage de vivre la vie que je voulais, et pas celle que les autres attendaient de moi. »\n\nEt les psychologues Gilovich et Medvec (1995) l'ont montré : sur le moment, on regrette surtout ce qu'on a fait ; avec les années, on regrette bien plus ce qu'on n'a pas fait.",
            "Écris la lettre que toi, à 85 ans, t'enverrais aujourd'hui : qu'est-ce que tu regretterais de ne pas avoir fait ? Puis choisis une chose minuscule de cette lettre à faire cette semaine.",
            "Quel « il faut » risque de te coûter le plus de regrets ?",
            doux = "Écris seulement trois phrases de cette lettre.")
        d("Goûter avant de savoir",
            "Beaucoup de gens coincés dans les « il faut » croient qu'il faut savoir exactement ce qu'on veut avant d'agir. C'est l'inverse : on découvre ses envies en essayant, pas en réfléchissant.\n\nOn ne sait pas si on aime un plat avant de l'avoir goûté.",
            "Essaie aujourd'hui une chose dont tu ne sais pas si tu vas l'aimer : un plat, une musique, un chemin, un rayon de bibliothèque, une activité.",
            "Aimé ou pas ? Dans les deux cas, maintenant tu sais.",
            exp = true)
        d("Interdit de dire « comme tu veux »",
            "« Comme tu veux », « ça m'est égal », « je m'adapte » : des phrases polies qui effacent ta préférence.\n\nEt les autres ne sont pas gênés par une préférence exprimée. Souvent, ils sont soulagés : ça leur évite de deviner.",
            "Aujourd'hui, chaque fois qu'on te demande ton avis (resto, film, horaire, plat), donne une vraie préférence. Interdit : « comme tu veux ».",
            "Comment les autres ont-ils réagi ?",
            doux = "Une seule fois dans la journée.",
            ose = "Propose toi-même un plan à quelqu'un, sans attendre qu'on te demande ton avis.",
            exp = true)
        d("Bilan : ma boussole",
            "Tu as maintenant une liste d'envies et trois valeurs. C'est plus qu'il n'en faut (oups) pour savoir dans quelle direction faire le prochain pas.",
            "Écris une phrase qui commence par « Ce que je veux vraiment, c'est… ». Elle s'affichera en haut de l'écran d'accueil.",
            "Est-ce que cette phrase te ressemble ?",
            tool = Tool.COMPASS)

        // ——— Semaine 4 : expérimenter ———
        d("La petite infraction",
            "Méthode des expériences : avant, tu écris ce que tu prédis (que va-t-il se passer ? quelle peur sur 10 ?). Après, tu écris ce qui s'est vraiment passé. Puis tu compares.\n\nTon cerveau ne te croit pas quand tu lui dis « ce n'est pas grave ». Il croira ce qu'il aura vu.",
            "Choisis une règle mineure de ton règlement (pas la plus lourde) et enfreins-la volontairement : laisser la vaisselle au lendemain, répondre à un message plus tard, sortir sans être parfaitement coiffé·e…",
            "Qu'est-ce qui s'est passé, comparé à ce que tu craignais ?",
            exp = true)
        d("Le travail à 80 %",
            "Les derniers 20 % de perfection prennent souvent autant de temps que les premiers 80 %, et presque personne ne voit la différence.\n\nLes thérapies du perfectionnisme utilisent exactement cet exercice : rendre volontairement quelque chose de « bien, mais pas parfait », et regarder ce qui se passe.",
            "Termine une tâche à 80 % : un mail envoyé sans le relire trois fois, un rangement « assez bien », un travail rendu sans la dernière retouche.",
            "Quelqu'un a-t-il remarqué la différence ?",
            doux = "Une toute petite tâche (un message, une liste).",
            ose = "Une tâche importante, où tu mets habituellement des heures de finitions.",
            exp = true)
        d("Non est une phrase complète",
            "Tu n'as pas à fournir trois justifications, une excuse et une contre-proposition. « Non, je ne vais pas pouvoir » suffit.\n\nCeux qui respectent ton non sont ceux qui comptent. Et la plupart des gens le respectent bien plus facilement que tu ne l'imagines.",
            "Dis non à une petite demande que tu aurais acceptée par devoir, avec une seule phrase de justification maximum.",
            "Qu'a fait l'autre personne ? Qu'as-tu ressenti juste après ?",
            doux = "Réponds « je te redis » au lieu du oui automatique, puis prends le temps de décider.",
            ose = "Un non sans aucune justification. Juste : « Non, merci. »",
            exp = true)
        d("Demander",
            "Demander, c'est enfreindre la grande règle « ne pas déranger ».\n\nPourtant, des chercheurs (Flynn et Lake, 2008) ont montré qu'on sous-estime fortement, parfois de moitié, le nombre de personnes qui acceptent de nous aider quand on leur demande. Les gens aiment rendre service plus qu'on ne le croit.",
            "Demande quelque chose qui te fait un peu peur à demander : un service, un conseil, une réduction, une place près de la fenêtre, de l'aide.",
            "La réponse ? Et comment l'as-tu vécu ?",
            ose = "Demande quelque chose dont tu es presque sûr·e qu'on va te dire non. Si c'est non : bravo, tu collectionnes.",
            exp = true)
        d("Le désordre volontaire",
            "Si tu dois tout contrôler, ton cerveau apprend que le désordre est dangereux. Il apprend le contraire en le vivant, sans catastrophe.\n\nL'envie de corriger va monter. C'est normal. Une envie, c'est comme une vague : elle monte, culmine, puis redescend toute seule si on ne la nourrit pas.",
            "Laisse une chose volontairement « pas comme il faut » pendant 24 heures (un objet pas à sa place, un lit défait, un cadre de travers) et observe l'envie de corriger, sans la suivre.",
            "Combien de temps l'envie a-t-elle tenu avant de redescendre ?",
            exp = true)
        d("Le ridicule ne tue pas",
            "Le ridicule est la peur reine de ceux qui vivent dans les normes. Le psychologue Albert Ellis proposait des exercices « d'attaque de la honte » : faire exprès un petit truc un peu bizarre en public et constater que le monde continue de tourner.\n\nLe but n'est pas de faire rire. C'est de découvrir que la honte, vécue, est bien plus petite qu'imaginée.",
            "Fais un petit truc légèrement décalé en public : chanter doucement dans la rue, demander l'heure en portant une montre, danser dix secondes en attendant le bus, marcher pieds nus dans l'herbe d'un parc.",
            "Ce qui s'est passé, comparé à ce que tu craignais ?",
            doux = "Fredonner en marchant.",
            ose = "Danser franchement, ou chanter vraiment.",
            exp = true)
        d("Bilan : les chiffres",
            "Regarde ton carnet : compare la peur prévue à la peur vécue, les catastrophes prévues aux catastrophes arrivées.\n\nTon cerveau surestime le danger : c'est son travail, il a été fabriqué pour survivre, pas pour être heureux. Ton travail à toi, c'est de lui montrer les chiffres.",
            "Ouvre le carnet et lis ton bilan. Écris la phrase que tu diras à ton cerveau la prochaine fois qu'il prédit une catastrophe.",
            "Quelle phrase vas-tu dire à ton cerveau ?",
            tool = Tool.JOURNAL)

        // ——— Semaine 5 : oser ———
        d("Avant que le comité se réunisse",
            "Quand une envie d'agir apparaît, ton comité intérieur se réunit en quelques secondes : le prudent, le perfectionniste, le « qu'est-ce qu'on va penser ». Et il vote non.\n\nL'astuce : agir avant la fin de la réunion. Compte 3, 2, 1 et fais le premier geste : te lever, envoyer, lever la main. Le comité n'aura plus qu'à prendre acte.",
            "Trois fois aujourd'hui, quand une petite envie d'agir arrive, fais le premier geste avant d'avoir fini d'y réfléchir.",
            "Qu'est-ce que tu as fait que tu n'aurais pas fait d'habitude ?",
            doux = "Une fois.",
            ose = "Toute la journée.")
        d("Dix secondes",
            "Pour les petites décisions (quel plat, quel film, quel pull), le temps passé à hésiter coûte plus que l'écart entre les options.\n\nLe psychologue Barry Schwartz et ses collègues (2002) ont montré que les personnes qui cherchent toujours la meilleure option sont en moyenne moins satisfaites et ont plus de regrets que celles qui s'arrêtent au premier choix « assez bien ».",
            "Aujourd'hui, toute petite décision se prend en moins de dix secondes. Si tu hésites encore, c'est le dé qui décide.",
            "Une de ces décisions rapides était-elle vraiment mauvaise ?",
            tool = Tool.DICE)
        d("Commencer avant d'être prêt·e",
            "« Il faut que je sois prêt·e » est le plus sournois des « il faut » : on ne l'est jamais. La préparation infinie est une façon élégante de ne pas commencer.\n\nLa clarté ne vient pas avant d'agir : elle vient en agissant.",
            "Commence aujourd'hui, pendant dix minutes, un projet que tu repousses « en attendant d'être prêt·e ». Dix minutes seulement, et tu as le droit d'arrêter ensuite.",
            "Qu'est-ce que ces dix minutes t'ont appris ?",
            ose = "Et montre ce début, même brouillon, à quelqu'un.",
            exp = true)
        d("Proposer",
            "Attendre qu'on te propose, c'est laisser les autres écrire ton agenda.\n\nProposer, c'est risquer un non. Mais c'est aussi la seule façon d'obtenir les oui que tu veux, et pas seulement ceux qui passent par là.",
            "Prends une initiative envers quelqu'un : proposer une sortie, écrire à quelqu'un que tu n'as pas contacté depuis longtemps, suggérer une idée au travail.",
            "Comment l'autre a-t-il réagi ?",
            exp = true)
        d("Le hasard décide",
            "Le plan est une armure : il protège de l'imprévu, mais aussi de la surprise.\n\nSans plan, il ne reste qu'une question, celle qu'on a perdu l'habitude de se poser : « qu'est-ce que je veux, maintenant ? ».",
            "Prends deux heures sans aucun programme. À chaque moment, demande-toi ce que tu veux maintenant, ou laisse le dé choisir pour toi.",
            "Qu'as-tu fait de ces heures ?",
            doux = "Trente minutes.",
            ose = "Une demi-journée entière.",
            tool = Tool.DICE)
        d("L'idée bête",
            "Ton juge intérieur tue tes idées avant leur naissance : « c'est bête », « ça ne marchera pas », « qui je suis pour proposer ça ».\n\nUne idée n'est pas un engagement. En produire beaucoup, y compris des idiotes, est la seule manière d'en trouver de bonnes.",
            "Dis à voix haute (ou écris à quelqu'un) une idée que tu aurais gardée pour toi parce que tu la trouvais bête.",
            "L'idée était-elle si bête, une fois dehors ?",
            exp = true)
        d("Bilan : ce que j'ai lancé",
            "Une initiative, même minuscule, est la preuve que tu peux être l'auteur de ta journée, et pas seulement son exécutant.",
            "Note dans tes réponses trois initiatives prises cette semaine, même minuscules, et une que tu veux prendre la semaine prochaine.",
            "Laquelle te rend le plus fier ou la plus fière ?")

        // ——— Semaine 6 : choisir ———
        d("La grande expérience",
            "Jusqu'ici, de petites infractions. Choisis maintenant une règle plus lourde de ton règlement, une qui te coûte vraiment, et prévois une expérience pour la tester.\n\nPas forcément énorme : un vrai pas. Le plus dur, c'est de choisir le jour.",
            "Choisis une règle lourde et prévois ton expérience : quoi, quand, où. Écris ta prédiction maintenant. Fais-la cette semaine.",
            "Qu'est-ce qui s'est passé, vraiment ?",
            exp = true, tool = Tool.RULES)
        d("Si… alors…",
            "Les vieilles règles vont revenir : elles ont des années d'ancienneté. Prépare la réponse à l'avance.\n\nLes plans « si… alors… » (les « intentions de mise en œuvre » de Peter Gollwitzer) augmentent nettement les chances de passer à l'action, d'après une grande synthèse de près d'une centaine d'études (Gollwitzer et Sheeran, 2006). Le cerveau n'a plus à décider : il n'a qu'à reconnaître la situation.",
            "Écris trois phrases : « Si (j'entends un il faut / j'ai peur / je recule), alors je… ».",
            "Laquelle de tes trois phrases te servira le plus ?")
        d("Bienveillance > sévérité",
            "On croit que se juger durement est ce qui fait avancer. C'est faux.\n\nDans une étude de Breines et Chen (2012), des personnes encouragées à être bienveillantes envers elles-mêmes après un échec ont ensuite travaillé plus longtemps pour progresser que celles qu'on avait seulement encouragées à se valoriser, ou laissées sans consigne. La sévérité fait peur ; la bienveillance fait avancer.",
            "La prochaine fois que tu « rates » (une vieille règle qui revient, un défi pas fait), parle-toi comme à un ami : « C'est normal, c'est difficile, et je continue. » Écris la phrase que tu te diras.",
            "Quelle phrase vas-tu te dire ?")
        d("Le jour du oui",
            "Sortir des « il faut », ce n'est pas dire non à tout. C'est dire oui à ce qui te tente, même un peu, même si une règle grogne « pas le temps », « pas sérieux », « pas pour moi ».",
            "Aujourd'hui, dis oui à toutes les propositions raisonnables qui te tentent, ne serait-ce qu'un peu : une invitation, une nouveauté, un détour.",
            "À quoi as-tu dit oui ?",
            exp = true)
        d("Ta charte des droits",
            "Remplace ton règlement rigide par une charte, écrite par toi, pour toi, modifiable à tout moment.\n\nUne règle commence par « il faut », « jamais », « toujours ». Un droit commence par « j'ai le droit de… », « je peux… ». La règle enferme, le droit ouvre.",
            "Écris au moins cinq droits : j'ai le droit de changer d'avis, de me tromper, de ne pas savoir, de dire non, de me reposer sans l'avoir mérité…",
            "Lequel de ces droits te fait le plus de bien ?",
            tool = Tool.RIGHTS)
        d("Le même questionnaire, six semaines plus tard",
            "Six semaines. Ton cerveau n'est plus tout à fait le même. Mesurons.\n\nQuel que soit le résultat, il ne te juge pas : il te dit où tu en es, pas qui tu es.",
            "Refais le questionnaire du début et compare avec ton premier résultat.",
            "Qu'est-ce qui a le plus bougé ?",
            tool = Tool.TEST)
        d("Et maintenant, qu'est-ce que tu veux ?",
            "Le programme est fini. Ton règlement intérieur, lui, essaiera de revenir : c'est normal. Mais tu as maintenant des outils : le compteur, le traducteur, le dé, le carnet, ta boussole, ta charte.\n\nUtilise-les quand tu veux. Pas quand il faut.",
            "Choisis ce que tu veux garder (les rappels, le dé, recommencer le programme en mode osé…). Et fais une chose qui te fait plaisir pour fêter ça.",
            "Qu'est-ce que tu veux pour la suite ?",
            exp = false)
    }

    val size get() = days.size

    fun day(n: Int) = days[n - 1]
    fun week(n: Int) = weeks[n - 1]

    /**
     * État de chaque jour. Un jour s'ouvre quand le précédent est terminé (fait ou passé) un jour d'avant :
     * un nouveau jour par jour au plus, pour laisser le temps de vivre le défi. [freeMode] ouvre tout.
     * [closed] : numéro du jour → (fait ?, jour où il a été terminé, en jours depuis 1970).
     */
    fun states(closed: Map<Int, Pair<Boolean, Long>>, today: Long, freeMode: Boolean): List<DayState> {
        val out = ArrayList<DayState>(size)
        for (n in 1..size) {
            val c = closed[n]
            out.add(
                when {
                    c != null -> if (c.first) DayState.DONE else DayState.SKIPPED
                    freeMode || n == 1 -> DayState.OPEN
                    else -> {
                        val prev = closed[n - 1]
                        if (prev != null && prev.second < today) DayState.OPEN else DayState.LOCKED
                    }
                },
            )
        }
        return out
    }

    /** Le jour à faire maintenant : le premier jour ouvert pas encore terminé, ou null (demain, ou programme fini). */
    fun current(states: List<DayState>): Int? = states.indexOfFirst { it == DayState.OPEN }.takeIf { it >= 0 }?.plus(1)

    fun finished(states: List<DayState>) = states.none { it == DayState.OPEN || it == DayState.LOCKED }
}
