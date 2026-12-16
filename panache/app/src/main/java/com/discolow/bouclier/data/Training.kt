package com.discolow.bouclier.data

/** Le style d'une réponse : seule la réponse affirmée est la bonne. */
enum class Style(val label: String) { PASSIVE("Trop passive"), AGGRESSIVE("Trop agressive"), ASSERTIVE("Affirmée") }

class Answer(val text: String, val style: Style, val feedback: String)

/** Une situation d'entraînement : que répondrais-tu ? */
class Scenario(val id: String, val place: String, val situation: String, val answers: List<Answer>)

object Training {
    val all = listOf(
        Scenario("reunion", "Au travail", "En réunion, un collègue dit en riant : « Bon, on va demander à [ton prénom], il comprend jamais rien de toute façon. » Plusieurs personnes rient.", listOf(
            Answer("Tu rigoles avec eux pour ne pas faire d'histoire.", Style.PASSIVE, "Rire valide la moquerie : le groupe comprend que c'est permis. C'est exactement le précédent qu'on veut éviter."),
            Answer("« Toi, ferme-la, t'es qu'un abruti. »", Style.AGGRESSIVE, "Tu passes pour l'agresseur devant toute l'équipe, et tu lui donnes une excuse pour continuer."),
            Answer("Calmement : « Je ne trouve pas ça drôle. Si tu as une question sur mon travail, pose-la. »", Style.ASSERTIVE, "Court, calme, devant témoins : tu poses la limite et tu ramènes au professionnel."),
        )),
        Scenario("service", "Au travail", "Pour la troisième fois cette semaine, une collègue te demande de finir son dossier « parce que tu es tellement plus rapide ».", listOf(
            Answer("« Non, cette fois je ne peux pas. »", Style.ASSERTIVE, "Un non simple, sans justification. Si elle insiste, répète la même phrase."),
            Answer("« Bon… d'accord, mais c'est la dernière fois. »", Style.PASSIVE, "« La dernière fois » ne tient presque jamais : elle a appris que la flatterie marche."),
            Answer("« Tu me prends pour ton esclave ? Débrouille-toi ! »", Style.AGGRESSIVE, "Le fond est juste (tu refuses), mais la forme te met en tort et crée un conflit."),
        )),
        Scenario("bizarre", "Entre amis", "Dans un groupe, quelqu'un imite ta façon de parler et dit : « T'es vraiment trop bizarre, toi. »", listOf(
            Answer("Tu te tais et tu baisses les yeux.", Style.PASSIVE, "Le silence et le regard baissé sont lus comme « ça marche ». L'imitation risque de revenir."),
            Answer("« C'est possible. Ça me va très bien comme ça. »", Style.ASSERTIVE, "Le brouillard : tu ne te défends pas, tu assumes. Il n'y a plus rien à quoi s'accrocher."),
            Answer("Tu le pousses pour qu'il arrête.", Style.AGGRESSIVE, "Un geste physique transforme une moquerie en violence… de ta part. Tout le monde retiendra ton geste."),
        )),
        Scenario("susceptible", "En famille", "Tu dis à un proche que sa remarque sur ton travail t'a blessé{e}. Il répond : « Oh là là, t'es trop susceptible, on peut plus rien dire. »", listOf(
            Answer("« Tu as dit que mon travail était inutile. C'est de ça qu'on parle, pas de ma sensibilité. »", Style.ASSERTIVE, "Tu ramènes la discussion aux faits. Le sujet reste ce qui a été dit."),
            Answer("« Oui, tu as raison, je suis trop sensible, désolé{e}. »", Style.PASSIVE, "Tu t'excuses d'avoir été blessé{e} : la faute passe sur toi, et la remarque pourra recommencer."),
            Answer("« Et toi t'es qu'un égoïste qui ne pense qu'à lui ! »", Style.AGGRESSIVE, "L'attaque personnelle fait oublier sa remarque. La discussion devient une dispute."),
        )),
        Scenario("coupe", "Au travail", "Tu présentes ton idée. Un collègue te coupe et la reformule comme si c'était la sienne. Le chef le félicite.", listOf(
            Answer("Tu ne dis rien, tu te dis que ce n'est pas grave.", Style.PASSIVE, "Ton travail profite à quelqu'un d'autre, et il a appris qu'il peut recommencer."),
            Answer("« C'est ce que je venais de proposer. Je finis mon explication : … »", Style.ASSERTIVE, "Factuel et calme. Tu récupères ton idée sans accuser. Un petit mail récapitulatif après la réunion la datera."),
            Answer("« Voleur ! Tu piques toujours les idées des autres ! »", Style.AGGRESSIVE, "L'accusation publique te fait paraître instable, même si tu as raison."),
        )),
        Scenario("message", "En ligne", "Dans un groupe de discussion, quelqu'un publie une photo de toi avec une légende moqueuse. Plusieurs personnes ajoutent des émojis qui rient.", listOf(
            Answer("Tu réponds par un long message furieux avec des insultes.", Style.AGGRESSIVE, "Tes insultes écrites restent, et pourront être utilisées contre toi."),
            Answer("Tu quittes le groupe sans rien garder.", Style.PASSIVE, "Partir peut être sain, mais sans captures tu perds les preuves si ça continue."),
            Answer("Tu fais des captures, puis tu écris : « Retire cette photo. Je n'accepte pas d'être moqué{e} ici. » et tu signales la publication.", Style.ASSERTIVE, "Preuves d'abord, puis une limite claire et écrite. Si ça continue, c'est du cyberharcèlement (3018)."),
        )),
        Scenario("rue", "Dans la rue", "Un inconnu t'insulte en passant, sans raison, puis continue à marcher.", listOf(
            Answer("Tu le suis pour lui demander des comptes.", Style.AGGRESSIVE, "Suivre quelqu'un peut transformer un incident en bagarre. Ton honneur n'est pas en jeu face à un inconnu."),
            Answer("Tu continues ton chemin. Si ça t'a touché{e}, tu en parles plus tard à quelqu'un.", Style.ASSERTIVE, "Avec un inconnu qui s'éloigne, il n'y a pas de précédent à éviter. Ne pas répondre est ici le choix le plus fort et le plus sûr."),
            Answer("Tu te dis que tu dois avoir quelque chose qui ne va pas.", Style.PASSIVE, "L'insulte dit quelque chose de lui, pas de toi. Ne la garde pas comme une vérité."),
        )),
        Scenario("chantage", "Entre amis", "Un ami te dit : « Si tu ne me prêtes pas 200 €, je dis à tout le monde ce que tu m'as confié. »", listOf(
            Answer("Tu lui prêtes l'argent pour avoir la paix.", Style.PASSIVE, "Le chantage qui marche une fois revient toujours, souvent plus fort."),
            Answer("« Je ne prends pas de décision sous la menace. Ma réponse est non. »", Style.ASSERTIVE, "Calme et ferme. Garde une trace du message : une menace avec une condition est punie par la loi."),
            Answer("« Si tu fais ça, je te casse la figure. »", Style.AGGRESSIVE, "Tu réponds à une menace par une menace : tu te mets toi aussi en tort."),
        )),
        Scenario("bouscule", "À l'école ou au travail", "La même personne te bouscule « par accident » dans le couloir pour la troisième fois cette semaine, avec un petit sourire.", listOf(
            Answer("Tu t'écartes et tu fais attention à l'éviter.", Style.PASSIVE, "Éviter peut sembler plus simple, mais l'intimidation continue et peut grandir."),
            Answer("Tu la bouscules à ton tour, plus fort.", Style.AGGRESSIVE, "C'est toi qu'on risque de voir comme violent{e}, et la situation peut dégénérer."),
            Answer("« Tu m'as bousculé{e}, c'est la troisième fois. Arrête. » Puis tu le notes et tu le signales.", Style.ASSERTIVE, "Tu nommes les faits et la répétition, puis tu gardes une trace : c'est ce qui permet d'agir si ça continue."),
        )),
        Scenario("ironie", "Au travail", "Tu arrives avec cinq minutes de retard. Ta cheffe dit : « Oh, quel honneur, tu as trouvé le chemin ! »", listOf(
            Answer("« Pardon pour le retard. »", Style.ASSERTIVE, "C'est du sarcasme sur un fait réel (le retard). Reconnaître simplement le retard est la réponse la plus solide : il n'y a pas d'attaque à repousser."),
            Answer("Tu ne dis rien et tu passes la journée à te demander si elle te déteste.", Style.PASSIVE, "C'est du sarcasme : la phrase veut simplement dire « tu es en retard ». Ce n'est pas une attaque contre toi, juste une critique (piquante) du retard."),
            Answer("« Vous n'avez jamais été en retard, vous peut-être ? »", Style.AGGRESSIVE, "Contre-attaquer sur une critique justifiée crée un conflit inutile avec ta hiérarchie."),
        )),
        Scenario("apres", "Le lendemain", "Hier, un voisin t'a traité{e} de « gogol » devant d'autres voisins. Sur le moment, tu t'es figé{e}.", listOf(
            Answer("Tu laisses tomber : c'est trop tard maintenant.", Style.PASSIVE, "Il n'est pas trop tard. Sans réaction, il retiendra qu'il peut recommencer."),
            Answer("Tu vas le voir : « Hier, tu m'as traité{e} de “gogol”. Je n'ai pas réagi, mais je ne l'accepte pas. Ne recommence pas. »", Style.ASSERTIVE, "Revenir après coup, calme et préparé{e}, est très efficace. Note aussi la date : une injure liée au handicap peut être signalée."),
            Answer("Tu écris un mot insultant sur sa porte.", Style.AGGRESSIVE, "Une injure écrite et visible de tous est punie, et te met en tort."),
        )),
        Scenario("rue-insulte", "Dans la rue", "Tu marches dans la rue. Un homme assis sur un banc te lance en passant : « Eh, le débile ! » Ses amis rigolent.", listOf(
            Answer("Tu t'arrêtes devant eux : « Répète un peu, pour voir ? »", Style.AGGRESSIVE, "Avec des inconnus en groupe, s'arrêter pour les défier, c'est risquer la bagarre. Ton honneur n'est pas en jeu : ils ne te connaissent pas."),
            Answer("Tu continues ton chemin, au même rythme, la tête droite.", Style.ASSERTIVE, "C'est la bonne réponse face à des inconnus : pas de précédent à éviter, et ta sécurité passe avant tout. Ce sont eux qui ont l'air bêtes."),
            Answer("Tu baisses la tête, tu changes de trottoir en courant et tu rumines toute la journée.", Style.PASSIVE, "Partir était une bonne idée, mais pas en te sentant coupable. Tu n'as rien fait de mal. Respire, et note-le si ça t'aide à tourner la page."),
        )),
        Scenario("rue-metro", "Dans le métro", "Un passager te fixe et se moque à voix haute de ta façon de bouger. Il continue station après station.", listOf(
            Answer("Tu changes de wagon ou tu te rapproches d'autres voyageurs. S'il te suit, tu appelles le 3117.", Style.ASSERTIVE, "Tu lui retires ton attention et tu te protèges. Changer de place n'est pas céder : c'est du bon sens."),
            Answer("Tu restes figé{e} à ta place jusqu'à ton arrêt, en espérant qu'il se lasse.", Style.PASSIVE, "Tu as le droit de bouger. Rester exposé{e} longtemps à quelqu'un qui te vise est épuisant, et rien ne t'y oblige."),
            Answer("Tu te lèves et tu le pousses pour qu'il se taise.", Style.AGGRESSIVE, "Le geste physique te mettrait en tort devant tous les témoins, et peut tourner très mal."),
        )),
        Scenario("famille-repas", "En famille", "Au repas de famille, ton oncle lance devant tout le monde : « Alors, toujours pas de travail ? À ton âge, il serait temps de te bouger ! »", listOf(
            Answer("Tu ne dis rien, tu fixes ton assiette, et tu te sens mal le reste du repas.", Style.PASSIVE, "Ton silence peut être lu comme « il a raison ». Et il recommencera au prochain repas."),
            Answer("« Je ne veux pas parler de ça aujourd'hui. Et toi, ton jardin, ça pousse ? »", Style.ASSERTIVE, "Tu fermes le sujet calmement et tu relances ailleurs. Personne ne perd la face, et ta limite est posée."),
            Answer("« Et toi, à ton âge, toujours aussi lourd ? »", Style.AGGRESSIVE, "La pique fait rire un instant, mais tout le repas risque de tourner au conflit, et on retiendra ta réplique."),
        )),
        Scenario("famille-parent", "En famille", "Ta mère dit, devant ta sœur : « Laisse, je vais le faire, toi tu vas encore tout rater. » Elle te prend la tâche des mains.", listOf(
            Answer("« Je sais que tu veux m'aider. Mais je suis adulte, je préfère le faire moi-même. »", Style.ASSERTIVE, "Tu reconnais son intention et tu affirmes ta place. C'est ferme sans être blessant."),
            Answer("Tu la laisses faire : de toute façon, elle a sûrement raison.", Style.PASSIVE, "Laisser faire confirme l'idée que tu n'es pas capable. Et tu n'apprends pas à le faire."),
            Answer("« Tu m'as toujours pris{e} pour un{e} incapable, c'est toi le problème ! »", Style.AGGRESSIVE, "Ressortir tout le passé transforme une remarque en dispute générale. Un sujet à la fois, calmement, marche mieux."),
        )),
        Scenario("ami", "Entre amis", "Un ami proche te taquine sur ton amour des trains. Tu lui dis que ça te gêne. Il répond : « Ah pardon, je ne savais pas, j'arrête. »", listOf(
            Answer("« Merci. »", Style.ASSERTIVE, "C'était une taquinerie amicale : il a arrêté dès que tu l'as dit. Pas besoin d'aller plus loin."),
            Answer("« Tu le fais exprès pour m'humilier. »", Style.AGGRESSIVE, "Il a montré sa bonne foi en s'excusant. Répondre comme à une attaque risquerait d'abîmer l'amitié."),
            Answer("« Non non, ce n'est pas grave, continue. »", Style.PASSIVE, "Revenir sur ta limite brouille le message : il ne saura plus ce que tu acceptes."),
        )),
        Scenario("e-couche", "Au travail", "Un collègue t'imite en exagérant ta voix. Tu as répondu « C'est censé être drôle ? ». Il recommence, encore plus fort.", listOf(
            Answer("Tu ris avec les autres pour que ça s'arrête.", Style.PASSIVE, "Rire lui dit que tu acceptes : il a toutes les raisons de recommencer."),
            Answer("Tu le regardes, voix posée : « Tu l'as déjà fait. Ça suffit. » Puis silence.", Style.ASSERTIVE, "Tu passes du jeu au sérieux, calmement. S'il continue, tu répètes la même phrase."),
            Answer("Tu l'imites à ton tour en te moquant de son accent.", Style.AGGRESSIVE, "Tu entres dans la surenchère : la moquerie double, et les témoins ne savent plus qui a commencé."),
        )),
        Scenario("e-rieurs", "En groupe", "Un ami de ton frère se moque de ta passion pendant un repas. Toute la table rit.", listOf(
            Answer("« Vous êtes tous des abrutis. »", Style.AGGRESSIVE, "Attaquer tout le groupe les unit contre toi, et c'est toi qu'on accusera d'attaquer."),
            Answer("Tu te tournes vers la table : « Vous trouvez ça drôle ? Bon. Au fait, [prénom], ton voyage s'est bien passé ? »", Style.ASSERTIVE, "Tu montres que tu n'acceptes pas, puis tu changes de public et de sujet : le moqueur perd son audience."),
            Answer("Tu baisses les yeux et tu attends que ça passe.", Style.PASSIVE, "Le groupe peut croire que tu acceptes, et la moquerie peut revenir au prochain repas."),
        )),
        Scenario("e-empire", "Entre amis", "Tu as répondu à une pique d'un ami par une remarque vexante. Il réplique plus fort, le ton monte, tout le monde vous regarde.", listOf(
            Answer("Tu baisses la voix : « Bon, j'ai été trop loin aussi. On en reste là. » Et tu changes de place.", Style.ASSERTIVE, "Tu sors de la spirale le premier : c'est toi qui reprends la main, et ton honneur est sauf."),
            Answer("Tu cherches la phrase la plus blessante possible pour avoir le dernier mot.", Style.AGGRESSIVE, "Le dernier mot ne fait que relancer l'escalade, et peut abîmer l'amitié pour de bon."),
            Answer("Tu t'excuses de tout, même de sa pique de départ.", Style.PASSIVE, "Reconnaître ta part est bien, mais tu n'as pas à prendre tout sur toi : sa pique n'était pas acceptable non plus."),
        )),
        Scenario("a-soiree", "En soirée", "Il est 23 h, il y a beaucoup de bruit et tu es épuisé{e}. La soirée va durer encore longtemps.", listOf(
            Answer("Tu pars discrètement sans dire au revoir.", Style.PASSIVE, "Partir est ton droit, mais sans rien dire, l'hôte peut croire que tu es fâché{e} ou que tu t'es ennuyé{e}."),
            Answer("Tu vas voir l'hôte : « Merci pour la soirée, je vais y aller. Bonne fin de soirée ! »", Style.ASSERTIVE, "Court, poli, annoncé : c'est la bonne manière. Personne ne peut te le reprocher."),
            Answer("Tu annonces à voix haute qu'il y a trop de bruit et que cette soirée est insupportable.", Style.AGGRESSIVE, "Critiquer la soirée vexe l'hôte et les invités. Une raison courte et neutre suffit, ou aucune."),
        )),
        Scenario("a-bise", "En arrivant", "Une collègue que tu connais peu s'approche pour te faire la bise. Tu n'aimes pas ce contact.", listOf(
            Answer("Tu te laisses faire en serrant les dents.", Style.PASSIVE, "Tu as le droit de refuser un contact. Le subir à chaque fois devient pesant."),
            Answer("Tu recules vivement : « Ne me touche pas ! »", Style.AGGRESSIVE, "Le refus est légitime, mais le ton brusque peut la blesser et surprendre tout le monde."),
            Answer("Tu recules un peu en souriant : « Je ne fais pas la bise, mais bonjour ! »", Style.ASSERTIVE, "Tu poses ta limite avec chaleur : elle comprend que ce n'est pas contre elle."),
        )),
        Scenario("a-alcool", "Au restaurant", "Un ami insiste : « Allez, prends au moins un verre de vin, c'est la fête ! » Tu ne veux pas boire.", listOf(
            Answer("« Non merci, je prends un jus. Mais je trinque avec vous ! »", Style.ASSERTIVE, "Un refus clair, sans justification, avec un geste vers le groupe. C'est parfait."),
            Answer("Tu acceptes le verre pour ne pas faire d'histoire.", Style.PASSIVE, "Tu n'as pas à boire pour faire partie du groupe. Ne pas boire est de plus en plus courant."),
            Answer("« Tu crois que j'ai besoin d'alcool pour m'amuser, moi ? »", Style.AGGRESSIVE, "Il voulait t'inclure, maladroitement. Répondre comme à une attaque crée un froid."),
        )),
        Scenario("a-cadeau", "En famille", "Ta tante t'offre un pull qui ne te plaît pas du tout. Elle te demande : « Alors, il te plaît ? »", listOf(
            Answer("« Non, il est moche, et je ne porte jamais de laine. »", Style.AGGRESSIVE, "C'est vrai, mais ça la blesse : elle a voulu te faire plaisir."),
            Answer("« Merci d'avoir pensé à moi, c'est gentil ! »", Style.ASSERTIVE, "Tu ne mens pas : tu remercies pour l'intention, qui est vraie. Si elle insiste, tu peux dire que la laine te gratte."),
            Answer("« Il est magnifique, je vais le porter tout le temps ! »", Style.PASSIVE, "Ce mensonge t'engage : elle s'attendra à te le voir porter. Remercier pour l'intention suffit."),
        )),
        Scenario("a-midi", "Au travail", "Comme chaque midi, des collègues t'invitent à déjeuner avec eux. Aujourd'hui, tu as besoin de calme.", listOf(
            Answer("« Aujourd'hui je fais une pause au calme, mais je viens avec vous demain ! »", Style.ASSERTIVE, "Tu prends soin de toi, et tu montres que ce n'est pas un rejet. C'est la bonne manière."),
            Answer("Tu y vas quand même et tu ne dis pas un mot de tout le repas.", Style.PASSIVE, "Te forcer t'épuise, et ton silence peut être mal compris. Tu avais le droit de dire non."),
            Answer("« Non, j'en ai marre de vos discussions à midi. »", Style.AGGRESSIVE, "C'est blessant pour eux, et ça risque de les éloigner pour de bon. Parle de ton besoin, pas de leurs défauts."),
        )),
        Scenario("a-regard", "En réunion", "Ton chef te dit : « Tu pourrais me regarder quand je te parle ? »", listOf(
            Answer("« Je vous écoute mieux sans regarder dans les yeux, mais je vous écoute vraiment. »", Style.ASSERTIVE, "Tu expliques calmement : il comprend que ce n'est pas du désintérêt. Tu peux aussi regarder son front ou sa bouche."),
            Answer("« C'est mon problème, pas le vôtre. »", Style.AGGRESSIVE, "Répondre sèchement à un chef te met en tort. Une explication courte règle le malentendu."),
            Answer("Tu t'excuses et tu le fixes dans les yeux, très mal à l'aise, sans plus rien entendre.", Style.PASSIVE, "Te forcer t'empêche d'écouter. Mieux vaut expliquer en une phrase."),
        )),
    )
}

/** Petites phrases du jour, affichées sur l'accueil. */
object Mantras {
    val all = listOf(
        "« Non » est une phrase complète.",
        "Tu n'as pas à rire d'une blague qui te vise.",
        "Le calme impressionne plus que la colère.",
        "Répondre tôt et petit évite de devoir répondre tard et fort.",
        "Partir n'est pas fuir : c'est choisir.",
        "Tu peux revenir sur une situation le lendemain. Ce n'est jamais trop tard.",
        "Ta sensibilité n'excuse pas leur remarque.",
        "Un silence après ta phrase vaut mieux que dix justifications.",
        "Être poli et être ferme, ça va ensemble.",
        "Ce qu'on n'écrit pas s'oublie : note les faits.",
        "Ton honneur se voit à ta façon de réagir, pas à la force du coup.",
        "Tu as le droit de demander : « Tu veux dire quoi ? »",
        "Tu as le droit de prendre du temps avant de répondre.",
        "La gentillesse n'oblige à rien.",
        "Être de ta famille ne donne pas tous les droits.",
        "Face à un inconnu, rentrer tranquille, c'est gagner.",
        "Un non accepté avec le sourire, c'est aussi du panache.",
        "Tu as le droit de demander : « Tu en as envie aussi ? »",
        "Oser, c'est déjà réussir. La réponse lui appartient.",
    )

    /** La phrase du jour : la même toute la journée, une autre le lendemain. */
    fun ofDay(epochDay: Long) = all[Math.floorMod(epochDay + 3, all.size.toLong()).toInt()]
}
