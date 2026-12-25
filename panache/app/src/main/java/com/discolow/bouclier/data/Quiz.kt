package com.discolow.bouclier.data

import kotlin.random.Random

/**
 * Les niveaux du quiz chronométré. Le temps de chaque question dépend de sa longueur :
 * [base] secondes, plus une seconde tous les [charsPerSecond] caractères à lire (question + réponses).
 */
enum class QuizLevel(val title: String, val desc: String, val base: Int, val charsPerSecond: Int) {
    CALM("Tranquille", "Large : le temps de tout lire et de réfléchir.", 12, 14),
    NORMAL("Normal", "Lire une fois, puis choisir sans trop hésiter.", 8, 20),
    FAST("Rapide", "Il faut lire vite et faire confiance à son instinct.", 5, 30),
    EXPERT("Expert", "Presque un réflexe, comme dans la vraie vie.", 3, 45);

    /** Secondes accordées pour [q]. */
    fun seconds(q: Question): Int {
        val chars = q.text.length + q.options.sumOf { it.length }
        return base + chars / charsPerSecond
    }

    companion object {
        /** Points d'une bonne réponse : 10, plus jusqu'à 10 de bonus selon la vitesse ([left] = part du temps restant, de 0 à 1). */
        fun points(left: Float): Int = 10 + Math.round(10 * left.coerceIn(0f, 1f))
        /** Le meilleur total possible sur [n] questions. */
        fun maxPoints(n: Int) = 20 * n
    }
}

/** Les thèmes des quiz. */
enum class QuizTheme(val title: String, val subtitle: String) {
    DEFENSE("Se défendre", "Moqueries, insultes, pression, sous-entendus : quoi répondre ?"),
    ESCALADE("Arrêter l'escalade", "Quand une moquerie s'emballe : la bonne marche, la bonne phrase."),
    ATTITUDES("Mes attitudes", "Au quotidien : ce qui passe, ce qui dépend, ce qui est mal vu."),
    LOI("La loi", "Injure, harcèlement, légitime défense, plainte : ce que dit la loi."),
    SEDUCTION("Séduction", "Lire les signes, aborder, proposer, recevoir un non."),
    APPLIS("Applis de rencontre", "Profil, messages, rendez-vous, arnaques."),
    MIX("Grand mélange", "Des questions sur tous les thèmes de l'appli."),
}

/**
 * Une question : [context] = le lieu ou la fiche (« Au travail »), [options] et la bonne réponse [correct].
 * [feedbacks] : une explication par réponse (facultatif). [ordered] : ne pas mélanger les réponses.
 * [ref] : la fiche à revoir, sous la forme « RUBRIQUE/id » (ex. « SOCIAL/base »).
 */
class Question(
    val id: String,
    val theme: QuizTheme,
    val context: String,
    val text: String,
    val options: List<String>,
    val correct: Int,
    val explanation: String,
    val feedbacks: List<String>? = null,
    val ordered: Boolean = false,
    val ref: String? = null,
)

object QuizBank {
    private fun q(id: String, theme: QuizTheme, context: String, text: String, options: List<String>, correct: Int, explanation: String, ref: String? = null) =
        Question("q-$id", theme, context, text, options, correct, explanation, ref = ref)

    private val D = QuizTheme.DEFENSE
    private val E = QuizTheme.ESCALADE
    private val A = QuizTheme.ATTITUDES
    private val L = QuizTheme.LOI
    private val S = QuizTheme.SEDUCTION
    private val P = QuizTheme.APPLIS

    /** Questions écrites à la main : beaucoup de situations différentes. */
    private val firstSet = listOf(
        // ——— Se défendre ———
        q("caissier", D, "Au supermarché", "Le caissier soupire : « Encore un qui ne sait pas faire les courses… » parce que tu as oublié de peser tes fruits. Que fais-tu ?", listOf(
            "« Pardon, j'ai oublié. Je vais les peser. » Calmement, sans te justifier plus.",
            "« Et toi, tu ne sais pas être aimable ! »",
            "Tu t'excuses dix fois et tu laisses tes fruits.",
        ), 0, "C'est une petite remarque désagréable sur un vrai oubli. Reconnaître l'erreur simplement, sans t'écraser ni attaquer, règle la situation."),
        q("frere-surnom", D, "En famille", "Ton frère t'appelle « le robot » devant ses amis, comme souvent. Ça te blesse. Quelle est la meilleure réponse ?", listOf(
            "Rire avec eux pour ne pas paraître susceptible.",
            "« Je n'aime pas ce surnom. Appelle-moi par mon prénom. »",
            "Lui donner un surnom encore plus vexant devant tout le monde.",
        ), 1, "Une limite claire et courte. Rire dirait que ça te va ; répondre par un pire surnom lance une escalade.", "SOCIAL/famille"),
        q("sarcasme-retard", D, "Au travail", "Tu arrives avec 20 minutes de retard. Ton collègue dit : « Ah, bien dormi ? » Qu'est-ce que c'est le plus probablement ?", listOf(
            "Une vraie question sur ton sommeil.",
            "Une remarque ironique sur ton retard, souvent sans méchanceté.",
            "Une attaque grave à laquelle il faut répondre fermement.",
        ), 1, "C'est de l'ironie : il dit le contraire de ce qu'il pense. Comme le retard est réel, un simple « Oui, désolé{e} pour le retard ! » suffit.", "LEARN/sarcasme"),
        q("medecin", D, "Chez le médecin", "Le médecin te coupe à chaque phrase et dit « Bon, c'est sûrement du stress ». Tu as l'impression de ne pas être écouté{e}.", listOf(
            "Tu te tais et tu repars sans avoir rien dit.",
            "« Je n'ai pas fini. J'ai trois symptômes à vous décrire, ça prend une minute. »",
            "« Vous êtes nul, je vais vous signaler. »",
        ), 1, "Tu reprends la parole calmement, avec une demande précise et courte. Astuce : écrire tes symptômes sur une feuille avant la consultation, et la lui tendre."),
        q("voisin-bruit", D, "Avec un voisin", "Ton voisin te lance dans l'escalier : « C'est toi qui fais du bruit la nuit ? T'es bizarre toi. » Tu ne fais pas de bruit.", listOf(
            "« Non, ce n'est pas moi. Si vous entendez du bruit, ça vient d'ailleurs. Bonne journée. »",
            "Tu ne dis rien et tu rentres vite chez toi.",
            "« C'est vous qui êtes bizarre ! »",
        ), 0, "Tu corriges le fait calmement, tu ignores le « bizarre » et tu fermes la conversation. Pas d'escalade, pas d'accusation acceptée."),
        q("whatsapp", D, "Groupe de messages", "Dans le groupe WhatsApp de ton club, quelqu'un poste une photo de toi avec un commentaire moqueur. Plusieurs mettent des smileys qui rient.", listOf(
            "Tu quittes le groupe sans rien dire.",
            "Tu écris en privé à la personne : « Retire cette photo, s'il te plaît. Je n'ai pas donné mon accord. » Et tu fais une capture.",
            "Tu publies une photo ridicule de lui en retour.",
        ), 1, "Une demande claire, en privé, et une preuve gardée. Si elle refuse, tu peux en parler au responsable du club.", "LEARN/precedent"),
        q("compliment-pique", D, "Entre amis", "Une amie te dit : « T'es courageux de t'habiller comme ça ! » Qu'est-ce que c'est souvent ?", listOf(
            "Un vrai compliment sur ton courage.",
            "Une critique déguisée en compliment (un sous-entendu).",
            "Une question sur tes vêtements.",
        ), 1, "« Courageux de… » sous-entend souvent « c'est risqué, ça ne te va pas ». Tu peux demander : « Tu veux dire quoi exactement ? »", "LEARN/sousentendus"),
        q("prof", D, "En formation", "Le formateur dit devant le groupe : « Bon, pour ceux qui ont du mal, je vais réexpliquer lentement », en te regardant.", listOf(
            "« Merci. » Puis, après le cours, en privé : « J'ai eu l'impression que la remarque me visait. C'était le cas ? »",
            "Tu te lèves et tu quittes la salle en claquant la porte.",
            "Tu ne dis rien, et tu n'y retournes plus.",
        ), 0, "Devant le groupe, tu ne donnes pas de spectacle. Après, en privé, tu vérifies calmement : c'est vu comme mature.", "SOCIAL/public"),
        q("pression-pret", D, "Entre amis", "Un ami insiste pour que tu lui prêtes 200 € « pour la troisième fois, promis je rends ». Il ne t'a jamais rendu les précédents.", listOf(
            "Tu prêtes, pour ne pas perdre l'amitié.",
            "« Non, je ne prête plus d'argent. » Et s'il insiste, la même phrase.",
            "Tu lui fais la liste de tout ce qu'il te doit, devant ses amis.",
        ), 1, "« Non » est une phrase complète. Le « disque rayé » (répéter la même phrase) évite d'entrer dans une négociation.", "REPLY/disque"),
        q("cest-pour-rire", D, "Au travail", "Tu dis à un collègue que sa blague t'a blessé{e}. Il répond : « Oh ça va, c'était pour rire, t'es trop susceptible. »", listOf(
            "« Tu as raison, pardon, je suis trop sensible. »",
            "« Pour toi c'était drôle. Pour moi, non. Je te demande de ne plus le faire. »",
            "« Et toi t'es trop con. »",
        ), 1, "Il retourne la faute sur toi. Tu n'as pas à débattre de ta sensibilité : tu redis simplement ta limite.", "LEARN/doute"),
        q("coupe-reunion", D, "En réunion", "Chaque fois que tu prends la parole en réunion, la même collègue te coupe.", listOf(
            "« Je termine ma phrase, et je te laisse la parole juste après. »",
            "Tu arrêtes de parler en réunion.",
            "Tu lui coupes la parole à ton tour, plus fort.",
        ), 0, "Une phrase calme et polie pour garder ta place, en lui promettant la sienne. C'est ferme et respectueux."),
        q("rumeur", D, "Au travail", "Un collègue raconte que tu as été « viré de ton ancien boulot », ce qui est faux.", listOf(
            "Tu l'ignores : les gens finiront par oublier.",
            "Tu vas le voir en privé : « J'ai entendu que tu disais que j'avais été viré. C'est faux. Je te demande d'arrêter. » Et tu notes les faits.",
            "Tu racontes une rumeur sur lui en retour.",
        ), 1, "Tu nommes les faits, tu poses une limite, et tu gardes une trace. Une fausse accusation précise peut être de la diffamation.", "RIGHTS/diffamation"),
        q("ex-public", D, "À une soirée", "Quelqu'un raconte bruyamment une anecdote gênante sur toi devant un groupe que tu ne connais pas.", listOf(
            "« Bon, c'est mon tour de choisir l'anecdote : quelqu'un a déjà vu un concert ici ? »",
            "Tu pleures et tu pars en courant.",
            "Tu racontes son anecdote la plus humiliante.",
        ), 0, "Tu changes de sujet avec légèreté : tu reprends la main sans entrer dans le jeu. Tu peux lui en reparler en privé plus tard."),
        q("pasattaque", D, "Au café", "Un serveur te bouscule légèrement et dit tout de suite « Oh pardon ! ».", listOf(
            "« Pas de souci ! »",
            "« Faites attention, vous l'avez fait exprès. »",
            "Tu exiges de voir le responsable.",
        ), 0, "Ce n'est pas une attaque : c'est un accident, avec des excuses. Répondre comme à une agression créerait un conflit pour rien.", "LEARN/pasattaque"),
        q("imitation-bus", D, "Dans le bus", "Deux adolescents imitent ta façon de parler, derrière toi.", listOf(
            "Tu te retournes et tu leur cries dessus.",
            "Tu mets tes écouteurs ou tu changes de place, sans les regarder.",
            "Tu descends en pleurant à l'arrêt suivant, même si ce n'est pas le tien.",
        ), 1, "Face à des inconnus, rentrer tranquille, c'est gagner. Changer de place leur retire leur public, sans danger pour toi.", "SOCIAL/rue"),
        q("belle-mere", D, "En famille", "Ta belle-mère dit à table : « À ton âge, toujours pas de copine ? Tu devrais faire un effort. »", listOf(
            "« Ce sujet me regarde. On parle d'autre chose ? Ton jardin, ça avance ? »",
            "Tu expliques pendant dix minutes pourquoi c'est difficile pour toi.",
            "« Et toi, à ton âge, toujours aussi pénible ? »",
        ), 0, "Tu refuses le sujet poliment et tu en proposes un autre. Pas besoin de te justifier sur ta vie privée.", "SOCIAL/famille"),
        q("chef-crie", D, "Au travail", "Ton chef hausse le ton devant l'équipe pour une erreur que tu as faite.", listOf(
            "« J'entends. Je corrige ça aujourd'hui. Je préférerais qu'on en parle en privé la prochaine fois. »",
            "Tu cries plus fort que lui.",
            "Tu baisses la tête et tu t'excuses en boucle.",
        ), 0, "Tu reconnais l'erreur (le fond), tu proposes la solution, et tu poses calmement une limite sur la forme."),
        q("non-justif", D, "Avec un collègue", "On te demande de rester tard ce soir pour finir un dossier qui n'est pas le tien. Tu as un rendez-vous.", listOf(
            "« Ce soir je ne peux pas. Demain matin, je peux t'aider une heure. »",
            "Tu annules ton rendez-vous sans rien dire.",
            "« Ce n'est pas mon problème. »",
        ), 0, "Un refus clair, sans longue justification, avec une alternative si tu en as envie. C'est ferme et coopératif.", "REPLY/non"),
        q("test-chaise", D, "Au travail", "Le nouveau collègue prend ta place habituelle et dit en souriant : « Premier arrivé, premier servi ! »", listOf(
            "Tu cherches une autre place sans rien dire, tous les jours.",
            "« C'est ma place habituelle. Demain, je la reprends, d'accord ? » avec le sourire.",
            "Tu poses tes affaires sur lui.",
        ), 1, "C'est un petit « test ». Une réponse petite, calme et rapide montre où est la limite, sans en faire un drame.", "LEARN/tests"),
        q("enligne-commentaire", D, "En ligne", "Un inconnu commente ta photo : « Quel débile ». Que faire en premier ?", listOf(
            "Lui répondre une insulte encore plus forte.",
            "Ne pas répondre, faire une capture, puis le bloquer et le signaler.",
            "Supprimer tous tes réseaux sociaux.",
        ), 1, "En ligne, répondre nourrit l'attaque. Garder une preuve, bloquer et signaler suffit. Si ça se répète : 3018.", "RIGHTS/harcelement"),

        // ——— Arrêter l'escalade ———
        q("esc-premiere", E, "Au travail", "Un collègue fait une blague sur ta façon de manger, pour la première fois. Quelle marche ?", listOf(
            "Répondre tôt et petit : « Et alors ? », d'un ton ennuyé.",
            "Partir tout de suite en claquant la porte.",
            "Appeler le 17.",
        ), 0, "Première pique : une réponse courte et blasée suffit souvent. Inutile d'en faire plus.", "ESC/pique"),
        q("esc-insiste", E, "Au travail", "Tu as répondu « Et alors ? ». Il recommence deux minutes après, plus fort. Que fais-tu ?", listOf(
            "Tu ris avec lui pour que ça s'arrête.",
            "Tu poses la limite : « Tu l'as déjà dit. Ça suffit. » Puis silence.",
            "Tu changes de phrase à chaque fois pour le surprendre.",
        ), 1, "Il en remet une couche : tu passes du jeu au sérieux. Et s'il recommence, la même phrase, mot pour mot.", "ESC/continue"),
        q("esc-rieurs", E, "En groupe", "Tout le groupe rit à chaque pique contre toi. Qui alimente le plus la moquerie ?", listOf(
            "Toi, parce que tu ne ris pas.",
            "Ceux qui rient : ils sont le public du moqueur.",
            "Personne, c'est le hasard.",
        ), 1, "La moquerie est un phénomène de groupe. Les rieurs encouragent le moqueur ; quand un témoin prend ta défense, ça diminue.", "ESC/groupe"),
        q("esc-dernier-mot", E, "Entre amis", "Vous vous êtes renvoyé des piques, le ton monte. Qu'est-ce qui arrête le mieux la spirale ?", listOf(
            "Trouver la phrase la plus blessante pour avoir le dernier mot.",
            "Baisser la voix le premier : « Bon. On arrête là, tous les deux. »",
            "Ressortir ce qu'il t'a fait il y a deux ans.",
        ), 1, "Une escalade s'arrête quand l'un des deux ne renvoie pas la balle. Le premier qui baisse le ton reprend la main.", "ESC/empire"),
        q("esc-exploser", E, "En famille", "Ton cousin continue de te provoquer et tu sens que tu vas exploser. Quelle est la meilleure option ?", listOf(
            "Rester pour ne pas perdre la face.",
            "« Je vais prendre l'air. On en reparlera plus tard. » Et partir.",
            "Le menacer pour qu'il ait peur.",
        ), 1, "Partir avec une phrase, ce n'est pas fuir : c'est éviter de faire quelque chose que tu regretterais.", "ESC/exploser"),
        q("esc-bloque", E, "Dans la rue", "Un homme qui se moquait de toi te bloque maintenant le passage, menaçant.", listOf(
            "Tu restes pour montrer que tu n'as pas peur.",
            "Tu pars vers un endroit avec du monde, et tu demandes de l'aide à quelqu'un de précis. 17 si besoin.",
            "Tu le pousses le premier.",
        ), 1, "Quand ça devient menaçant, il ne s'agit plus de répondre : ta sécurité d'abord.", "ESC/danger"),
        q("esc-ironie", E, "En réunion", "On se moque de ton idée en réunion, et tu sens que les autres attendent ta réaction.", listOf(
            "« On peut revenir au sujet ? [Prénom], tu en penses quoi, de la proposition ? »",
            "« Vous êtes tous des idiots. »",
            "Tu retires ton idée en t'excusant.",
        ), 0, "Tu changes de public : tu t'adresses à quelqu'un d'autre et tu ramènes le sujet. Le moqueur perd son audience.", "ESC/groupe"),
        q("esc-justifier", E, "Entre amis", "On se moque de ta passion pour les trains. Qu'est-ce qui a le plus de risque d'alimenter la moquerie ?", listOf(
            "« Et alors ? » d'un ton ennuyé.",
            "Une longue explication sur l'intérêt des trains.",
            "Changer de sujet.",
        ), 1, "Te justifier longuement donne de nouveaux sujets de moquerie. Une réponse courte ne donne prise à rien.", "ESC/pique"),
        q("esc-allie", E, "Après coup", "La moquerie a eu lieu devant une collègue qui n'a pas ri. Que peux-tu faire le lendemain ?", listOf(
            "Rien : elle n'a rien dit, elle s'en moque.",
            "Lui demander en privé : « Tu as vu ce qui s'est passé ? La prochaine fois, tu peux me soutenir ? »",
            "Lui reprocher de ne pas t'avoir défendu{e}.",
        ), 1, "Les témoins qui défendent font baisser les moqueries. Demander un soutien simplement, c'est se créer un allié."),
        q("esc-excuse", E, "Après coup", "Dans la dispute, tu as dit quelque chose de vraiment blessant. Le lendemain, que faire ?", listOf(
            "Faire comme si rien ne s'était passé.",
            "« Je m'excuse pour ce que j'ai dit hier. Mais ta blague m'avait blessé{e} aussi. »",
            "Attendre qu'il s'excuse en premier, même si ça prend des mois.",
        ), 1, "S'excuser sur ta part, sans retirer le fond, te met du bon côté et répare la relation.", "SOCIAL/excuses"),

        q("esc-salle-sport", E, "À la salle de sport", "Deux habitués se moquent de ta technique. Tu as répondu « Si vous le dites. » Ils continuent en t'imitant.", listOf(
            "« Ça suffit. Laissez-moi m'entraîner. » Puis tu reprends ton exercice, sans les regarder.",
            "Tu imites leur ventre en retour.",
            "Tu arrêtes la salle de sport pour toujours.",
        ), 0, "Deuxième marche : tu nommes la limite, puis tu reprends ton activité. Si ça continue, tu peux en parler à un coach de la salle.", "ESC/continue"),
        q("esc-repas-famille", E, "Repas de famille", "Ton oncle se moque de ton travail, et tes cousins rient. Que fais-tu en premier ?", listOf(
            "« Vous trouvez ça drôle ? Bon. Mamie, ton gâteau, c'est quelle recette ? »",
            "Tu racontes ses dettes devant tout le monde.",
            "Tu quittes la table en criant.",
        ), 0, "Tu changes de public et de sujet : tu montres que tu n'acceptes pas, sans donner de spectacle.", "ESC/groupe"),
        q("esc-message", E, "Par message", "Un ami t'envoie des messages moqueurs en série dans une conversation de groupe. Tu as déjà dit « Stop ».", listOf(
            "Tu réponds à chaque message par une insulte.",
            "Tu écris une fois : « J'ai dit stop. Je quitte la conversation pour ce soir. » Et tu coupes les notifications.",
            "Tu lis tout en boucle toute la nuit.",
        ), 1, "Tu poses la limite une fois, puis tu sors de l'échange : sans réponse, la surenchère s'arrête.", "ESC/empire"),
        q("esc-surnom-ecole", E, "En formation", "Un groupe t'appelle par un surnom moqueur depuis trois semaines, tous les jours.", listOf(
            "C'est une escalade normale, ça passera tout seul.",
            "Ce n'est plus une escalade d'un moment : c'est du harcèlement. Tu notes les faits et tu en parles à un responsable.",
            "Tu leur donnes un surnom à chacun.",
        ), 1, "Quand ça revient jour après jour, il faut garder des traces et chercher de l'aide : ce n'est plus à toi seul{e} de régler ça.", "RIGHTS/harcelement"),
        q("esc-voix", E, "Au travail", "Ton collègue hausse le ton. Comment faire redescendre la tension ?", listOf(
            "Parler plus fort que lui.",
            "Parler plus lentement et plus bas, en reculant d'un pas.",
            "Pointer ton doigt vers lui.",
        ), 1, "Baisser la voix et ralentir invite l'autre à faire pareil. Parler plus fort fait monter la spirale.", "ESC/empire"),
        q("esc-rire-gene", E, "Entre amis", "Quand on se moque de toi, tu as tendance à rire, gêné{e}. Quel effet ça a ?", listOf(
            "Ça montre que tu as de l'humour : ça arrête la moquerie.",
            "Le moqueur peut comprendre que ça t'amuse, et continuer.",
            "Aucun effet.",
        ), 1, "Le sourire gêné brouille le message. Un visage neutre et une phrase courte sont plus clairs.", "LEARN/sourire"),
        q("esc-stade", E, "Au stade", "Un supporter te provoque après que tu as applaudi l'autre équipe. Il s'approche, l'air énervé.", listOf(
            "Tu t'éloignes vers les agents de sécurité, sans répondre.",
            "Tu lui expliques en détail pourquoi tu as applaudi.",
            "Tu le provoques à ton tour.",
        ), 0, "Avec un inconnu énervé, la priorité est la sécurité : t'éloigner vers des personnes qui peuvent aider.", "ESC/danger"),
        q("esc-colere-moi", E, "Après coup", "Tu as crié sur quelqu'un qui se moquait de toi. Que peux-tu dire ensuite ?", listOf(
            "« Je m'excuse d'avoir crié. Mais ce que tu as dit n'était pas acceptable. »",
            "Rien : il l'a mérité.",
            "« Pardon pour tout, c'est moi le problème. »",
        ), 0, "Tu t'excuses sur la forme sans retirer le fond. C'est ce qui rétablit le respect des deux côtés.", "SOCIAL/colere"),
        q("esc-pique-chef", E, "En réunion", "Ton chef fait une petite pique sur ton accent. Que faire ?", listOf(
            "Une réplique très drôle et piquante sur lui.",
            "Rester calme : « Je préfère qu'on reste sur le sujet. » Et, si ça se répète, en parler en privé.",
            "Rire très fort pour lui faire plaisir.",
        ), 1, "Avec un supérieur, la repartie peut passer pour de l'insolence. Une réponse calme et sérieuse protège ta place.", "SOCIAL/repartie"),

        // ——— Mes attitudes ———
        q("att-bise-famille", A, "En famille", "À un repas de famille, une tante veut te faire un câlin. Tu n'aimes pas ça.", listOf(
            "« Je préfère qu'on ne me touche pas, mais je suis content{e} de te voir ! »",
            "Tu la repousses brusquement.",
            "Tu te laisses faire à chaque fois.",
        ), 0, "Ton corps t'appartient, même en famille. Le dire gentiment, avec une phrase chaleureuse, évite de la vexer.", "ATTITUDE/corps"),
        q("att-mail-sec", A, "Au travail", "Tu réponds à un mail de ta cheffe : « Ok. » Comment est-ce le plus souvent perçu ?", listOf(
            "Parfaitement neutre.",
            "Froid, voire agacé.",
            "Très chaleureux.",
        ), 1, "À l'écrit, un message court sans formule paraît sec. « Bonjour, c'est noté, merci ! Bonne journée » passe beaucoup mieux.", "ATTITUDE/travail"),
        q("att-avance", A, "Chez des amis", "Tu es invité{e} à dîner à 20 h chez un ami. À quelle heure arriver ?", listOf(
            "19 h 30, pour être sûr{e} d'être à l'heure.",
            "Entre 20 h et 20 h 15.",
            "21 h 30, c'est plus détendu.",
        ), 1, "Chez quelqu'un, arriver en avance gêne l'hôte qui se prépare. À l'heure ou un peu après, c'est la norme.", "ATTITUDE/groupe"),
        q("att-mains-vides", A, "Chez des amis", "Tu vas dîner chez des amis pour la première fois. Que faire ?", listOf(
            "Venir les mains vides, ils ont tout prévu.",
            "Apporter une petite chose (boisson, dessert, fleurs), ou demander : « J'apporte quelque chose ? »",
            "Apporter ton propre repas.",
        ), 1, "En France, apporter un petit quelque chose est un usage courant. Demander est aussi très bien vu.", "ATTITUDE/groupe"),
        q("att-pause", A, "En soirée", "Il y a trop de bruit, tu as besoin de souffler. Quelle est la bonne manière ?", listOf(
            "Disparaître sans prévenir pendant une heure.",
            "« Je prends l'air cinq minutes. » Puis revenir, ou dire au revoir.",
            "Te boucher les oreilles et râler à voix haute.",
        ), 1, "Faire une pause est accepté. L'annoncer en une phrase évite qu'on s'inquiète ou qu'on croie que tu boudes.", "ATTITUDE/groupe"),
        q("att-regard", A, "Au travail", "Tu regardes rarement les gens dans les yeux. Quelle est la meilleure attitude ?", listOf(
            "Te forcer à fixer les yeux, même si tu n'entends plus rien.",
            "Regarder le visage ou la bouche, et si on te le fait remarquer : « J'écoute mieux sans regarder dans les yeux. »",
            "Regarder le sol tout le temps sans rien expliquer.",
        ), 1, "Le contact visuel n'est pas obligatoire. Regarder le visage suffit, et une phrase règle les malentendus.", "ATTITUDE/etre-soi"),
        q("att-cadeau", A, "En famille", "Ta grand-mère t'offre un livre que tu as déjà. Elle demande si ça te plaît.", listOf(
            "« Je l'ai déjà, tu aurais dû demander. »",
            "« Merci d'avoir pensé à moi ! » Et plus tard, si tu veux, lui proposer gentiment de l'échanger.",
            "« Il est génial, je ne l'ai jamais lu ! »",
        ), 1, "Remercier pour l'intention est vrai et gentil. Tu n'as pas à mentir, ni à blesser.", "ATTITUDE/franchise"),
        q("att-passion", A, "Entre amis", "Tu parles de ta passion depuis 10 minutes. L'autre répond « ah », « ok », et regarde son téléphone.", listOf(
            "Tu continues : c'est passionnant.",
            "Tu t'arrêtes : « Et toi, quoi de neuf ? »",
            "Tu lui reproches de ne pas écouter.",
        ), 1, "Des réponses courtes et le regard ailleurs signalent qu'il décroche. Lui rendre la parole relance la conversation.", "ATTITUDE/etre-soi"),
        q("att-file", A, "Au magasin", "Tu n'as qu'un article et la file est longue. Que peux-tu faire ?", listOf(
            "Passer devant tout le monde.",
            "Demander poliment : « Excusez-moi, je n'ai qu'un article, je peux passer ? », en acceptant un non.",
            "Soupirer très fort jusqu'à ce qu'on te laisse passer.",
        ), 1, "Passer devant sans demander est très mal vu. Demander avec une porte de sortie est accepté.", "ATTITUDE/dehors"),
        q("att-bonjour", A, "À la boulangerie", "Tu entres et tu dis directement : « Une baguette. » Comment est-ce perçu en France ?", listOf(
            "Efficace et normal.",
            "Impoli : il manque le « bonjour ».",
            "Très chaleureux.",
        ), 1, "En France, « bonjour » en entrant et « merci, bonne journée » en partant sont presque obligatoires.", "ATTITUDE/dehors"),
        q("att-telephone", A, "Avec tes parents", "Ta mère t'appelle trois fois pendant que tu es occupé{e}.", listOf(
            "Tu ne réponds pas et tu ne rappelles pas de la semaine.",
            "Tu envoies un message : « Je suis occupé{e}, je te rappelle ce soir ! » et tu le fais.",
            "Tu décroches pour lui dire d'arrêter de te harceler.",
        ), 1, "Tu n'as pas à répondre tout de suite. Un petit message rassure et garde le lien.", "ATTITUDE/proches"),
        q("att-alcool", A, "Au travail", "Au pot de départ, on te tend une coupe de champagne. Tu ne bois pas d'alcool.", listOf(
            "« Non merci, je prends un jus. » Sans justification.",
            "Tu la prends et tu la vides discrètement dans une plante.",
            "Tu fais un discours sur les dangers de l'alcool.",
        ), 0, "Ne pas boire est courant et ne regarde que toi. Un refus simple suffit.", "ATTITUDE/groupe"),
        q("att-pleurer", A, "Au travail", "Une remarque te touche et tu sens les larmes monter en réunion.", listOf(
            "« Excusez-moi, j'ai besoin d'une minute. » Et tu sors un instant.",
            "Tu te retiens jusqu'à ne plus rien entendre.",
            "Tu accuses tout le monde de te faire pleurer.",
        ), 0, "Pleurer n'est pas une faute. Sortir un moment avec une phrase est accepté partout.", "ATTITUDE/emotions"),
        q("att-joie", A, "En famille", "On t'offre un cadeau qui te plaît beaucoup, mais ton visage reste neutre. On te demande : « Ça ne te plaît pas ? »", listOf(
            "« Si, vraiment ! Ça me fait très plaisir, je n'ai juste pas un visage très expressif. »",
            "« Si. » Et rien d'autre.",
            "Tu te forces à crier de joie.",
        ), 0, "Quand ton visage ne montre pas ta joie, les mots la disent. Ils comptent autant qu'un sourire.", "ATTITUDE/emotions"),
        q("att-autisme", A, "Nouveau travail", "Tu commences un nouveau travail. Dois-tu dire que tu es autiste ?", listOf(
            "Oui, obligatoirement, dès le premier jour.",
            "Non, c'est interdit.",
            "C'est ton choix : tu peux le dire, le dire plus tard, ou seulement décrire tes besoins.",
        ), 2, "Personne ne peut t'y obliger. Le dire aide souvent les autres à comprendre, mais c'est à toi de choisir quand et à qui.", "ATTITUDE/etre-soi"),

        // ——— La loi ———
        q("loi-injure-privee", L, "Injure", "Un voisin t'insulte quand vous êtes seuls dans l'ascenseur. Aux yeux de la loi, c'est…", listOf(
            "Une injure non publique : une contravention.",
            "Un crime.",
            "Rien du tout, ce n'est pas puni.",
        ), 0, "L'injure dite seulement à toi est une contravention (jusqu'à 38 €, plus si elle vise ton handicap).", "RIGHTS/injure"),
        q("loi-injure-publique", L, "Injure", "Quelqu'un t'insulte dans un commentaire public sur internet. C'est…", listOf(
            "Une injure publique : un délit, plus grave qu'en privé.",
            "Moins grave qu'en privé, car c'est sur internet.",
            "Toujours autorisé au nom de la liberté d'expression.",
        ), 0, "Publiée de façon visible, l'injure devient publique : c'est un délit, jusqu'à 12 000 € d'amende.", "RIGHTS/injure"),
        q("loi-delai", L, "Injure", "Tu veux porter plainte pour une injure. Combien de temps as-tu, en général ?", listOf(
            "10 ans.",
            "3 mois (1 an si elle vise ton handicap).",
            "Aucun délai.",
        ), 1, "Le délai est très court. Note la date dans le carnet et n'attends pas trop.", "RIGHTS/injure"),
        q("loi-diffamation", L, "Diffamation", "« Il a volé dans la caisse » (c'est faux), dit devant tes collègues. C'est plutôt…", listOf(
            "Une injure.",
            "Une diffamation : l'accusation d'un fait précis.",
            "Une simple opinion.",
        ), 1, "La diffamation accuse d'un fait précis qui atteint la réputation. L'injure, elle, est un mot outrageant sans fait précis.", "RIGHTS/diffamation"),
        q("loi-legitime", L, "Légitime défense", "Quelqu'un t'insulte très gravement, puis tourne le dos et s'en va. Peux-tu le frapper au nom de la légitime défense ?", listOf(
            "Oui, l'insulte était très grave.",
            "Non : des paroles ne justifient jamais des coups, et l'attaque est finie.",
            "Oui, si des témoins sont d'accord.",
        ), 1, "La légitime défense doit être immédiate, nécessaire et proportionnée, face à une attaque. Frapper quelqu'un qui part, c'est de la violence.", "RIGHTS/violences"),
        q("loi-bousculade", L, "Violences", "Quelqu'un te bouscule volontairement, sans te blesser. Est-ce puni ?", listOf(
            "Non, il n'y a pas de blessure.",
            "Oui : toute violence volontaire est punie, même sans blessure visible.",
            "Seulement si c'est filmé.",
        ), 1, "Une gifle, une bousculade volontaire ou un crachat sont des violences, même sans blessure.", "RIGHTS/violences"),
        q("loi-plainte-refus", L, "Plainte", "Au commissariat, on te dit : « Allez plutôt dans celui de votre quartier. » Est-ce qu'on peut refuser ta plainte ?", listOf(
            "Oui, il faut aller dans son quartier.",
            "Non : tout commissariat ou gendarmerie doit enregistrer ta plainte.",
            "Oui, s'il n'y a pas de blessure.",
        ), 1, "Les policiers et gendarmes sont obligés d'enregistrer une plainte, quel que soit le lieu.", "RIGHTS/plainte"),
        q("loi-main-courante", L, "Plainte", "À quoi sert une main courante ?", listOf(
            "À faire condamner l'auteur directement.",
            "À dater des faits, sans lancer de poursuites. Utile au début d'un harcèlement.",
            "À rien.",
        ), 1, "Elle enregistre et date les faits ; elle peut servir de preuve plus tard. La plainte, elle, demande des poursuites.", "RIGHTS/plainte"),
        q("loi-harcelement", L, "Harcèlement", "Chaque fait pris seul est petit, mais ça dure depuis des mois et ça abîme ta santé. Peut-il s'agir de harcèlement ?", listOf(
            "Non, chaque fait est trop petit.",
            "Oui : c'est la répétition qui fait le harcèlement.",
            "Seulement s'il y a des coups.",
        ), 1, "Le harcèlement, ce sont des propos ou comportements répétés qui dégradent tes conditions de vie.", "RIGHTS/harcelement"),
        q("loi-menace", L, "Menaces", "Quelqu'un t'écrit : « Si tu ne me rends pas ce service, je te casse la figure. » C'est…", listOf(
            "Une simple blague à ignorer.",
            "Une menace avec un ordre, punie même dite une seule fois.",
            "Puni seulement s'il le fait vraiment.",
        ), 1, "La menace accompagnée d'un ordre est punie dès la première fois. Garde le message.", "RIGHTS/menaces"),
        q("loi-handicap", L, "Handicap", "On t'insulte en visant ton autisme. Qu'est-ce que ça change ?", listOf(
            "Rien de plus qu'une autre insulte.",
            "C'est puni plus lourdement, et le délai pour agir est plus long (1 an).",
            "Ce n'est pas puni, car l'autisme ne se voit pas.",
        ), 1, "L'autisme est un handicap reconnu par la loi. Les insultes qui le visent sont plus lourdement punies.", "RIGHTS/handicap"),
        q("loi-numero", L, "Numéros", "On te harcèle sur les réseaux sociaux. Quel numéro peut t'aider ?", listOf(
            "Le 3018.",
            "Le 15.",
            "Le 3615.",
        ), 0, "Le 3018 (gratuit, anonyme) aide pour le cyberharcèlement, y compris à faire retirer des contenus.", "RIGHTS/numeros"),

        q("loi-provocation", L, "Injure", "Un passant t'insulte, et tu l'insultes en retour. Que dit la loi ?", listOf(
            "Ton insulte est toujours punie plus sévèrement que la sienne.",
            "Une injure qui répond directement à une provocation peut être excusée, mais répondre sur le même ton reste déconseillé.",
            "Les deux insultes s'annulent : personne ne peut porter plainte.",
        ), 1, "C'est « l'excuse de provocation ». Mais devant les témoins, tu te mets au même niveau : mieux vaut une réponse calme.", "RIGHTS/injure"),
        q("loi-raid", L, "En ligne", "Vingt personnes différentes t'envoient chacune un seul message insultant, après qu'un influenceur a parlé de toi.", listOf(
            "Ce n'est pas du harcèlement : chacun n'a écrit qu'une fois.",
            "C'est du harcèlement en groupe, même si chacun n'a agi qu'une fois.",
            "C'est légal, car c'est sur internet.",
        ), 1, "Le « raid » en ligne est du harcèlement, même quand chaque personne n'agit qu'une fois. Garde des captures et appelle le 3018.", "RIGHTS/harcelement"),
        q("loi-employeur", L, "Au travail", "Tu préviens ta direction, par écrit, qu'un collègue te harcèle. Que doit faire l'employeur ?", listOf(
            "Rien, c'est une affaire entre collègues.",
            "Agir pour faire cesser le harcèlement : il a l'obligation de protéger ta santé.",
            "Te licencier pour éviter les problèmes.",
        ), 1, "L'employeur doit protéger la santé de ses salariés et faire cesser le harcèlement. Il est interdit de sanctionner quelqu'un qui le signale de bonne foi.", "RIGHTS/harcelement"),
        q("loi-certificat", L, "Après une agression", "On t'a frappé{e} dans la rue. Tu as un bleu. Que faire pour la suite ?", listOf(
            "Attendre que le bleu disparaisse avant de décider.",
            "Faire constater tes blessures par un médecin (certificat avec ITT), noter les témoins, puis porter plainte.",
            "Retrouver l'agresseur pour te venger.",
        ), 1, "Le certificat médical, les témoins et l'heure sont des preuves importantes, à rassembler vite.", "RIGHTS/violences"),
        q("loi-courrier", L, "Plainte", "Parler au commissariat te semble trop difficile. Existe-t-il une autre façon de porter plainte ?", listOf(
            "Non, il faut obligatoirement parler à un policier.",
            "Oui : par courrier au procureur de la République, ou avec une pré-plainte en ligne. Et tu peux venir avec un texte écrit.",
            "Oui, en publiant les faits sur les réseaux sociaux.",
        ), 1, "Plusieurs façons existent. Tu peux aussi être accompagné{e}, et France Victimes (116 006) aide gratuitement.", "RIGHTS/plainte"),
        q("loi-discrimination", L, "Embauche", "Un recruteur te dit : « On ne prend pas d'autistes, ça complique l'équipe. » C'est…", listOf(
            "Son droit : il choisit qui il veut.",
            "Une discrimination liée au handicap, interdite par la loi.",
            "Légal si l'entreprise est petite.",
        ), 1, "Refuser quelqu'un à cause de son handicap est une discrimination. Le Défenseur des droits peut t'aider gratuitement.", "RIGHTS/handicap"),
        q("loi-vrai", L, "Diffamation", "Un collègue raconte à tous que tu as eu un accident de voiture l'an dernier. C'est vrai, mais tu n'aimes pas qu'il le dise. Est-ce de la diffamation ?", listOf(
            "Oui, dès qu'on parle de toi sans ton accord.",
            "Probablement pas : c'est un fait vrai, et il n'atteint pas vraiment ton honneur. Tu peux quand même lui demander d'arrêter.",
            "Oui, c'est un crime.",
        ), 1, "La diffamation vise un fait qui atteint l'honneur, et la personne peut se défendre en prouvant que c'est vrai. Mais tu as toujours le droit de poser une limite.", "RIGHTS/diffamation"),
        q("loi-menace-mort", L, "Menaces", "Tu reçois un message : « Je vais te tuer. » Que faire ?", listOf(
            "L'effacer pour ne plus le voir.",
            "Garder le message (capture), ne pas répondre par une menace, et porter plainte.",
            "Répondre « Viens si t'es un homme ».",
        ), 1, "Une menace de mort écrite est sévèrement punie. La garder est essentiel pour la plainte.", "RIGHTS/menaces"),
        q("loi-ecole", L, "En formation", "Ton petit frère, au collège, est harcelé. Quel numéro peut aider ?", listOf(
            "Le 3020 (Non au harcèlement), et le 3018 si c'est en ligne.",
            "Le 18.",
            "Aucun : c'est aux élèves de se débrouiller.",
        ), 0, "Le 3020 est dédié au harcèlement à l'école ; le 3018 au cyberharcèlement. Les deux sont gratuits.", "RIGHTS/harcelement"),
        q("loi-defendre-autre", L, "Légitime défense", "Dans la rue, quelqu'un frappe une autre personne devant toi. As-tu le droit d'intervenir pour la défendre ?", listOf(
            "Non, la légitime défense ne vaut que pour soi.",
            "Oui : la légitime défense vaut aussi pour défendre quelqu'un d'autre, avec une réponse proportionnée. Appeler le 17 compte aussi.",
            "Oui, et tu peux frapper aussi fort que tu veux.",
        ), 1, "La loi permet de défendre une autre personne, à condition que ce soit immédiat, nécessaire et proportionné. Ta sécurité compte aussi : appeler à l'aide est une vraie intervention.", "RIGHTS/violences"),

        // ——— Séduction ———
        q("sed-serveuse", S, "Au café", "La serveuse te sourit et te demande si tout va bien. C'est…", listOf(
            "Un signe clair qu'elle te drague.",
            "Le plus souvent de la politesse : c'est son travail.",
            "Une invitation à lui demander son numéro.",
        ), 1, "Être aimable fait partie de son travail, et elle ne peut pas facilement refuser un client.", "FLIRT/interet"),
        q("sed-trois-signes", S, "En soirée", "Combien de signes d'intérêt différents faut-il, à peu près, pour que ce soit fiable ?", listOf(
            "Un seul, s'il est fort.",
            "Au moins trois, qui reviennent.",
            "Aucun, il faut demander directement à chaque fois.",
        ), 1, "Un signe seul ne veut presque rien dire. C'est l'accumulation qui compte.", "FLIRT/interet"),
        q("sed-on-verra", S, "Par message", "Tu proposes un verre. Elle répond : « Peut-être, on verra ! » sans proposer d'autre date.", listOf(
            "C'est un oui : relance tous les jours.",
            "C'est souvent un non poli : « Pas de souci, fais-moi signe si tu as envie. »",
            "Elle joue : insiste avec humour.",
        ), 1, "Un « on verra » sans contre-proposition est le plus souvent un refus indirect. Laisse-lui l'initiative.", "FLIRT/desinteret"),
        q("sed-compliment", S, "Premier café", "Lequel de ces compliments est le plus adapté pour quelqu'un que tu connais peu ?", listOf(
            "« Tu as un corps magnifique. »",
            "« J'aime beaucoup ta façon de raconter les choses. »",
            "« Tu es jolie pour une fille qui ne se maquille pas. »",
        ), 1, "Un compliment sur sa façon d'être touche sans gêner. Le corps est trop intime, et le compliment mélangé à une critique blesse.", "FLIRT/compliments"),
        q("sed-rue", S, "Dans la rue", "Tu abordes une inconnue. Elle répond « Merci » sans ralentir.", listOf(
            "Tu marches à côté d'elle pour continuer.",
            "« Bonne journée ! » et tu t'arrêtes.",
            "Tu lui demandes pourquoi elle est si pressée.",
        ), 1, "Elle a répondu : c'est non. La suivre fait peur. Partir avec élégance est la partie la plus importante de l'approche.", "APPROACH/rue"),
        q("sed-baiser", S, "Fin de soirée", "Tu as envie de l'embrasser. Quelle est la bonne manière ?", listOf(
            "L'embrasser par surprise : si elle ne veut pas, elle reculera.",
            "Demander doucement : « J'ai envie de t'embrasser. Tu en as envie aussi ? »",
            "Attendre qu'elle t'embrasse, toute ta vie s'il le faut.",
        ), 1, "Demander est respectueux, et souvent très apprécié. Ce n'est pas à elle de te repousser.", "FLIRT/consentement"),
        q("sed-main", S, "Au rendez-vous", "Tu poses ta main sur la sienne. Elle la retire doucement. Que fais-tu ?", listOf(
            "Tu réessaies plus tard dans la soirée.",
            "Tu continues la conversation normalement, sans retenter ce soir.",
            "Tu lui demandes pourquoi elle t'a rejeté.",
        ), 1, "Retirer sa main est une réponse. La respecter avec naturel la met à l'aise.", "FLIRT/consentement"),
        q("sed-alcool", S, "Au bar", "Elle a beaucoup bu et parle de rentrer avec toi. Qu'en penses-tu ?", listOf(
            "C'est l'occasion, elle a dit oui.",
            "L'alcool brouille le consentement : tu proposes de la raccompagner, ou de vous revoir un autre jour.",
            "Tu lui commandes encore un verre.",
        ), 1, "Quelqu'un qui a trop bu ne peut pas donner un vrai consentement. Prendre soin d'elle, c'est aussi ça, le respect.", "FLIRT/consentement"),
        q("sed-collegue", S, "Au travail", "Une stagiaire de ton équipe, que tu encadres, te plaît. Que faire ?", listOf(
            "Lui proposer un verre après le travail.",
            "Rien : elle dépend de toi, elle ne pourrait pas dire non librement.",
            "Lui faire des compliments sur son physique pour tester.",
        ), 1, "Avec une relation de pouvoir, elle n'est pas libre de refuser. C'est à proscrire.", "APPROACH/travail"),
        q("sed-refus", S, "Après un rendez-vous", "Elle t'écrit qu'elle ne ressent pas d'attirance. Comment répondre ?", listOf(
            "« Merci de me l'avoir dit. Bonne continuation ! »",
            "« Donne-moi une deuxième chance, tu verras. »",
            "Ne plus jamais répondre à personne sur les applis.",
        ), 0, "Remercier et s'arrêter là laisse une très bonne image. Un non se respecte tout de suite.", "FLIRT/rejet"),
        q("sed-amie", S, "Entre amis", "Une amie de longue date te plaît. Elle te touche souvent le bras en riant et t'écrit souvent.", listOf(
            "Lui proposer un moment à deux, puis, si les signes se confirment, lui dire simplement qu'elle te plaît, avec une porte de sortie.",
            "L'embrasser par surprise pour voir.",
            "Ne jamais rien dire, pour toujours.",
        ), 0, "Tu vérifies d'abord, puis tu es honnête sans pression. Si c'est non, l'amitié peut rester.", "APPROACH/plait"),

        // ——— Applis de rencontre ———
        q("app-premier", P, "Premier message", "Son profil dit : « Fan de jeux de société et de chats ». Quel premier message ?", listOf(
            "« Salut ça va ? »",
            "« Bonjour ! Fan de jeux de société aussi. C'est quoi ton jeu préféré ? Et ton chat, il s'appelle comment ? »",
            "« T'es trop belle, on se voit ce soir ? »",
        ), 1, "Un détail de son profil et une question : elle a de quoi répondre, et voit que tu l'as lu.", "DATING/premier"),
        q("app-matchs", P, "Peu de matchs", "Tu as très peu de matchs depuis un mois. Qu'en conclure ?", listOf(
            "Personne ne veut de toi.",
            "C'est fréquent pour les hommes sur les applis. Améliore tes photos et choisis mieux les profils.",
            "Il faut liker absolument tout le monde.",
        ), 1, "Pour un homme, avoir peu de matchs est le fonctionnement normal de ces applis. Ce n'est pas un verdict sur toi.", "DATING/demarrer"),
        q("app-photo", P, "Le profil", "Quelle première photo de profil choisir ?", listOf(
            "Une photo de groupe à la plage.",
            "Ton visage seul, net, en lumière du jour, avec un vrai sourire.",
            "Ta voiture.",
        ), 1, "Elle doit voir clairement qui tu es. Les photos de groupe et d'objets viennent après, ou pas du tout.", "DATING/photos"),
        q("app-rythme", P, "La conversation", "Elle t'écrit une ligne. Que répondre ?", listOf(
            "Un pavé de vingt lignes pour montrer ton intérêt.",
            "À peu près la même longueur, avec une question.",
            "Trois messages d'affilée pour être sûr qu'elle voie.",
        ), 1, "Écrire à peu près la même longueur qu'elle, et un message à la fois, garde un bon rythme.", "DATING/conversation"),
        q("app-rdv-quand", P, "Se voir", "Vous échangez avec plaisir depuis deux mois sans vous voir. Qu'en penser ?", listOf(
            "C'est parfait, il faut se connaître par écrit avant.",
            "C'est long : au-delà de quelques semaines, la rencontre déçoit plus souvent. Propose de vous voir.",
            "Il faut attendre qu'elle propose.",
        ), 1, "Les études montrent qu'au-delà de quelques semaines, l'image idéalisée rend la rencontre plus décevante.", "DATING/rdv"),
        q("app-crypto", P, "Une arnaque ?", "Elle te parle d'un placement en cryptomonnaie qui « rapporte énormément », et veut t'aider à investir.", listOf(
            "Tu essaies avec une petite somme.",
            "C'est un signe classique d'arnaque : tu refuses et tu signales le profil.",
            "Tu lui donnes tes codes bancaires pour qu'elle le fasse pour toi.",
        ), 1, "Les faux placements sont une arnaque sentimentale fréquente. Jamais d'argent à quelqu'un que tu n'as pas rencontré.", "DATING/arnaques"),
        q("app-chantage", P, "Sextorsion", "Après une vidéo intime, quelqu'un menace d'envoyer les images à ta famille si tu ne paies pas. Que faire ?", listOf(
            "Payer vite pour que ça s'arrête.",
            "Ne pas payer, garder les preuves, signaler, appeler le 3018, porter plainte.",
            "Supprimer toute la conversation.",
        ), 1, "Payer ne fait presque jamais cesser le chantage. Garde les preuves et fais-toi aider : ce n'est pas ta faute.", "DATING/arnaques"),
        q("app-video", P, "Une arnaque ?", "Depuis trois semaines, elle refuse tout appel vidéo (« ma caméra est cassée ») mais t'écrit des déclarations d'amour.", listOf(
            "C'est romantique, elle est timide.",
            "C'est un signe classique de faux profil : méfie-toi, et ne donne rien.",
            "Envoie-lui de l'argent pour une nouvelle caméra.",
        ), 1, "Un lien très fort et rapide, sans jamais de vidéo ni de rencontre, est le schéma typique des arnaques.", "DATING/arnaques"),
        q("app-lieu", P, "Le premier rendez-vous", "Où proposer un premier rendez-vous ?", listOf(
            "Chez toi, c'est plus calme.",
            "Dans un lieu public : un café, une balade, une expo.",
            "Dans sa voiture.",
        ), 1, "Un lieu public rassure les deux, et c'est plus prudent pour elle comme pour toi.", "DATING/rdv"),
        q("app-unmatch", P, "Fin de conversation", "Elle a annulé le match. Que fais-tu ?", listOf(
            "Tu la retrouves sur Instagram pour lui demander pourquoi.",
            "Rien : c'est fini, tu passes à autre chose.",
            "Tu crées un autre compte pour lui reparler.",
        ), 1, "Annuler un match est une réponse claire. La chercher ailleurs serait vécu comme du harcèlement.", "DATING/silences"),
    )

    /** Toutes les questions écrites à la main. */
    val written: List<Question> by lazy { firstSet + QuizMore.all }

    // ——— Questions fabriquées à partir des contenus de l'appli ———

    /** Les quiz des leçons du coaching. */
    private fun fromLessons(): List<Question> =
        (Coaching.all.map { it to QuizTheme.DEFENSE } + SeductionCoaching.all.map { it to QuizTheme.SEDUCTION }).flatMap { (l, theme) ->
            l.steps.filterIsInstance<Step.Quiz>().mapIndexed { i, s -> Question("l-${l.id}-$i", theme, "Leçon : ${l.title}", s.question, s.options, s.correct, s.explanation) }
        }

    /** Les mises en situation : la bonne réponse est l'affirmée (ou la « juste »). */
    private fun fromScenarios(): List<Question> {
        fun themeOf(id: String) = when {
            id.startsWith("a-") -> QuizTheme.ATTITUDES
            id.startsWith("e-") -> QuizTheme.ESCALADE
            else -> QuizTheme.DEFENSE
        }
        val list = Training.all.map { it to themeOf(it.id) } + FlirtTraining.all.map { it to QuizTheme.SEDUCTION } + DatingTraining.all.map { it to QuizTheme.APPLIS }
        return list.map { (sc, theme) ->
            val good = sc.answers.indexOfFirst { it.style == Style.ASSERTIVE }
            Question("s-${sc.id}", theme, sc.place, sc.situation, sc.answers.map { it.text }, good, sc.answers[good].feedback, feedbacks = sc.answers.map { it.feedback })
        }
    }

    /** « Accepté, ça dépend ou mal vu ? » à partir des verdicts des fiches. */
    private fun fromVerdicts(): List<Question> = listOf(
        Triple(Social.all, QuizTheme.DEFENSE, "SOCIAL"),
        Triple(Attitudes.all, QuizTheme.ATTITUDES, "ATTITUDE"),
        Triple(Approaches.all, QuizTheme.SEDUCTION, "APPROACH"),
        Triple(Dating.all, QuizTheme.APPLIS, "DATING"),
    ).flatMap { (articles, theme, kind) ->
        articles.flatMap { art ->
            art.blocks.filterIsInstance<Block.Verdict>().filterNot { it.action.startsWith("Elle ") }.mapIndexed { i, v ->
                Question("v-$kind-${art.id}-$i", theme, art.title, "« ${v.action.trimEnd('.')} » : aux yeux des gens, c'est…", VERDICTS, v.level,
                    v.why + (if (v.how.isNotBlank()) " " + (if (v.level == 2) "À la place : " else "La bonne manière : ") + v.how else ""), ordered = true, ref = "$kind/${art.id}")
            }
        }
    }

    val VERDICTS = listOf("Accepté", "Ça dépend", "Mal vu")

    /** « Où en es-tu ? » : retrouver la bonne marche de l'escalade. */
    private fun fromEscalation(): List<Question> = Escalation.steps.mapIndexed { i, st ->
        val others = Escalation.steps.filter { it.id != st.id }.shuffled(Random(i)).take(2).map { it.title }
        Question("x-${st.id}", QuizTheme.ESCALADE, "Arrêter l'escalade", "Situation : « ${st.where} » (${st.hint.replaceFirstChar { it.lowercase() }}). Quelle est la bonne réponse ?",
            listOf(st.title) + others, 0, st.goal, ref = "ESC/${st.id}")
    }

    val all: List<Question> by lazy { written + fromLessons() + fromScenarios() + fromVerdicts() + fromEscalation() }

    private val index: Map<String, Question> by lazy { all.associateBy { it.id } }

    fun byId(id: String) = index[id]

    fun of(theme: QuizTheme) = if (theme == QuizTheme.MIX) all else all.filter { it.theme == theme }

    /**
     * Tire une série de [n] questions : d'abord quelques questions ratées la dernière fois (pour les revoir),
     * puis des questions au hasard, en variant les types (situations, verdicts, leçons).
     * Les questions de [recent] (vues dernièrement) ne reviennent que s'il n'y en a plus d'autres.
     */
    fun draw(theme: QuizTheme, n: Int, missed: Set<String>, random: Random = Random.Default, recent: Collection<String> = emptyList()): List<Question> {
        val pool = of(theme)
        val again = pool.filter { it.id in missed }.shuffled(random).take(n / 3)
        val seen = recent.toHashSet()
        // Mélangées, puis celles pas vues récemment d'abord (le tri garde l'ordre du mélange).
        val rest = pool.filter { it !in again }.shuffled(random).sortedBy { it.id in seen }
        val left = n - again.size
        // Surtout des situations : environ 3 questions sur 10 « accepté / ça dépend / mal vu ».
        val verdicts = rest.filter { it.ordered }.take(left * 3 / 10)
        val situations = rest.filter { !it.ordered }.take(left - verdicts.size)
        val picked = again + situations + verdicts
        val fill = rest.filter { it !in picked }.take(n - picked.size)
        return (picked + fill).shuffled(random)
    }
}
