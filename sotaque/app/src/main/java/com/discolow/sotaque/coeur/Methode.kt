package com.discolow.sotaque.coeur

data class Source(val auteurs: String, val annee: Int, val titre: String, val revue: String, val doi: String) {
    val lien get() = "https://doi.org/$doi"
}

/** Solidité des preuves, dite franchement. */
enum class Preuve(val libelle: String) {
    FORTE("Preuves solides"),
    MOYENNE("Bonnes preuves, avec des nuances"),
    AVIS("Avis d'expert, appuyé sur la recherche"),
}

data class Fiche(
    val id: String, val titre: String, val enBref: String, val pourquoi: String, val comment: List<String>,
    val limites: String, val preuve: Preuve, val sources: List<Source>,
)

data class IdeeRecue(val affirmation: String, val vraie: Boolean, val explication: String, val fiche: String?)
data class Souci(val plainte: String, val reponse: String, val gestes: List<String>, val fiche: String?)
data class Ressource(val nom: String, val quoi: String, val lien: String)

object Methode {
    private val karpicke = Source("Karpicke & Roediger", 2008, "The Critical Importance of Retrieval for Learning", "Science", "10.1126/science.1152408")
    private val donoghue = Source("Donoghue & Hattie", 2021, "A Meta-Analysis of Ten Learning Techniques", "Frontiers in Education", "10.3389/feduc.2021.581216")
    private val adesope = Source("Adesope, Trevisan & Sundararajan", 2017, "Rethinking the Use of Tests: A Meta-Analysis of Practice Testing", "Review of Educational Research", "10.3102/0034654316689306")
    private val kim = Source("Kim & Webb", 2022, "The Effects of Spaced Practice on Second Language Learning: A Meta-Analysis", "Language Learning", "10.1111/lang.12479")
    private val cepeda = Source("Cepeda, Vul, Rohrer et al.", 2008, "Spacing Effects in Learning: A Temporal Ridgeline of Optimal Retention", "Psychological Science", "10.1111/j.1467-9280.2008.02209.x")
    private val nation = Source("Nation", 2007, "The Four Strands", "Innovation in Language Learning and Teaching", "10.2167/illt039.0")
    private val uchihara = Source("Uchihara, Karas & Thomson", 2025, "High Variability Phonetic Training (HVPT): A Meta-Analysis of L2 Perceptual Training Studies", "Studies in Second Language Acquisition", "10.1017/s0272263125100879")
    private val zhang = Source("Zhang, Cheng & Zhang", 2021, "The Role of Talker Variability in Nonnative Phonetic Learning", "Journal of Speech, Language, and Hearing Research", "10.1044/2021_jslhr-21-00181")
    private val webbInc = Source("Webb, Uchihara & Yanagisawa", 2023, "How Effective Is Second Language Incidental Vocabulary Learning? A Meta-Analysis", "Language Teaching", "10.1017/s0261444822000507")
    private val zeeland = Source("van Zeeland & Schmitt", 2012, "Lexical Coverage in L1 and L2 Listening Comprehension", "Applied Linguistics", "10.1093/applin/ams074")
    private val montero = Source("Montero Perez, Van Den Noortgate & Desmet", 2013, "Captioned Video for L2 Listening and Vocabulary Learning: A Meta-Analysis", "System", "10.1016/j.system.2013.07.013")
    private val webbInt = Source("Webb, Yanagisawa & Uchihara", 2020, "How Effective Are Intentional Vocabulary-Learning Activities? A Meta-Analysis", "The Modern Language Journal", "10.1111/modl.12671")
    private val shintani = Source("Shintani, Li & Ellis", 2013, "Comprehension-Based Versus Production-Based Grammar Instruction: A Meta-Analysis", "Language Learning", "10.1111/lang.12001")
    private val lee = Source("Lee, Jang & Plonsky", 2014, "The Effectiveness of Second Language Pronunciation Instruction: A Meta-Analysis", "Applied Linguistics", "10.1093/applin/amu040")
    private val hamada = Source("Hamada", 2021, "Shadowing Procedures in Teaching and Their Future", "The Language Teacher", "10.37546/jalttlt45.6-3")
    private val li = Source("Li", 2010, "The Effectiveness of Corrective Feedback in SLA: A Meta-Analysis", "Language Learning", "10.1111/j.1467-9922.2010.00561.x")
    private val mazza = Source("Mazza, Gerbier, Gustin et al.", 2016, "Relearn Faster and Retain Longer: Along With Practice, Sleep Makes Perfect", "Psychological Science", "10.1177/0956797616659930")
    private val cousins = Source("Cousins, Teo, Tan et al.", 2020, "Sleep After Learning Aids the Consolidation of Factual Knowledge, but Not Relearning", "Sleep", "10.1093/sleep/zsaa210")
    private val lally = Source("Lally, van Jaarsveld, Potts & Wardle", 2009, "How Are Habits Formed: Modelling Habit Formation in the Real World", "European Journal of Social Psychology", "10.1002/ejsp.674")
    private val gollwitzer = Source("Gollwitzer & Sheeran", 2006, "Implementation Intentions and Goal Achievement: A Meta-Analysis", "Advances in Experimental Social Psychology", "10.1016/s0065-2601(06)38002-1")
    private val hoorie = Source("Al-Hoorie", 2018, "The L2 Motivational Self System: A Meta-Analysis", "Studies in Second Language Learning and Teaching", "10.14746/ssllt.2018.8.4.2")
    private val botesPlaisir = Source("Botes, Dewaele & Greiff", 2022, "Taking Stock: A Meta-Analysis of the Effects of Foreign Language Enjoyment", "Studies in Second Language Learning and Teaching", "10.14746/ssllt.2022.12.2.3")
    private val botesPeur = Source("Botes, Dewaele & Greiff", 2020, "The Foreign Language Classroom Anxiety Scale and Academic Achievement: A Meta-Analysis", "Journal for the Psychology of Language Learning", "10.52598/jpll/2/1/3")
    private val pashler = Source("Pashler, McDaniel, Rohrer & Bjork", 2008, "Learning Styles: Concepts and Evidence", "Psychological Science in the Public Interest", "10.1111/j.1539-6053.2009.01038.x")
    private val brunmair = Source("Brunmair & Richter", 2019, "Similarity Matters: A Meta-Analysis of Interleaved Learning and Its Moderators", "Psychological Bulletin", "10.1037/bul0000209")
    private val loewen = Source("Loewen, Crowther, Isbell et al.", 2019, "Mobile-Assisted Language Learning: A Duolingo Case Study", "ReCALL", "10.1017/s0958344019000065")

    val fiches = listOf(
        Fiche("rappel", "Cherche avant de regarder", "Se tester apprend bien plus que relire.",
            "Chaque fois que tu vas chercher un mot dans ta mémoire, tu renforces le chemin qui y mène. Relire donne l'impression de savoir, sans tracer ce chemin. Dans une étude sur du vocabulaire étranger, continuer à relire des mots déjà sus n'a rien changé une semaine plus tard. Continuer à se tester a eu un grand effet. Et les étudiants ne s'en rendaient pas compte.",
            listOf("Laisse-toi cinq secondes avant de montrer la réponse, même si rien ne vient.", "Dis ou écris la réponse, ne te contente pas de la reconnaître.", "Dans la vie : ferme ton cahier et raconte ce que tu viens d'apprendre."),
            "Se tromper est utile si tu vois la bonne réponse juste après. L'appli la montre toujours.",
            Preuve.FORTE, listOf(karpicke, adesope, donoghue)),
        Fiche("espacer", "Un peu, souvent", "Dix minutes par jour valent mieux qu'une heure le dimanche.",
            "À temps égal, répartir l'étude sur plusieurs jours laisse un souvenir plus durable que tout faire d'un coup. Une synthèse de 48 expériences sur les langues trouve un effet moyen à grand. Plus on veut retenir longtemps, plus il faut écarter les révisions.",
            listOf("Fais la séance du jour, même en version courte.", "Laisse l'appli choisir quoi réviser : elle ramène chaque phrase quand elle commence à s'effacer.", "N'avance pas les révisions « pour être tranquille » : un peu d'oubli rend l'effort utile."),
            "Le calendrier exact compte peu : des écarts égaux ou croissants donnent des résultats comparables. L'essentiel est de revenir.",
            Preuve.FORTE, listOf(kim, cepeda)),
        Fiche("equilibre", "Quatre jambes, pas une", "Comprendre, parler, étudier, prendre de la vitesse.",
            "Paul Nation, chercheur en Nouvelle-Zélande, propose de partager son temps en quatre parts à peu près égales : écouter et lire pour comprendre, parler et écrire pour se faire comprendre, étudier la langue, et refaire du facile pour aller plus vite. Beaucoup d'applis ne proposent que la troisième.",
            listOf("Regarde tes étapes de la semaine : s'il en manque toujours une, commence par elle.", "Hors de l'appli, cherche surtout à écouter et à parler : c'est ce qu'un téléphone fait le moins bien.", "Refais des dialogues que tu connais déjà. C'est comme ça qu'on gagne en vitesse."),
            "Le partage en quatre est une règle pratique, pas un dosage mesuré. Nation met gratuitement en ligne un guide pour apprendre seul.",
            Preuve.AVIS, listOf(nation)),
        Fiche("oreille", "Entraîne ton oreille", "On ne prononce pas bien ce qu'on n'entend pas.",
            "Ton oreille est réglée sur le français. Pour elle, « avó » et « avô » sont pareils. Pour la régler autrement, on écoute deux mots proches, on choisit, et on sait tout de suite si c'était le bon. Une synthèse de 79 études trouve des progrès moyens à grands, qui durent dans le temps.",
            listOf("Fais l'étape « L'oreille » au casque, dans un endroit calme.", "Quand tu te trompes, réécoute les deux mots l'un après l'autre.", "Active plusieurs voix dans les réglages : c'est l'esprit de la méthode."),
            "L'intérêt d'avoir plusieurs voix plutôt qu'une est discuté : une autre synthèse le trouve net pour comprendre de nouvelles personnes, incertain pour les progrès immédiats. Et ces études utilisent de vraies voix, pas des voix de synthèse.",
            Preuve.FORTE, listOf(uchihara, zhang)),
        Fiche("ecoute", "Écoute ce que tu comprends presque", "Beaucoup de portugais, juste un peu au-dessus de ton niveau.",
            "Écouter et lire pour le sens fait entrer du vocabulaire tout seul, mais lentement : 9 à 18 % des mots nouveaux en moyenne dans les études. Il en faut donc beaucoup, et il faut comprendre presque tout. En anglais, connaître 2 000 à 3 000 familles de mots suffit pour suivre des récits simples.",
            listOf("Première écoute sans le texte, pour le sens. Deuxième avec le texte.", "Vidéos : mets les sous-titres en portugais, pas en français.", "Si tu ne comprends rien du tout, prends plus facile. Ce n'est pas tricher."),
            "Avec des sous-titres dans la langue de la vidéo, on comprend et on retient nettement mieux, mais cela ne prouve pas qu'on s'en passera plus vite. Alterne avec et sans.",
            Preuve.FORTE, listOf(webbInc, zeeland, montero)),
        Fiche("cartes", "Des phrases, pas des listes", "Les cartes lancent le mot, la vie le fixe.",
            "Étudier du vocabulaire exprès va vite : environ 60 % de mots sus juste après. Mais sans suite, il n'en reste que 25 à 39 % plus tard. Les cartes servent donc à démarrer. Ce sont les révisions et les rencontres dans de vraies phrases qui installent le mot. C'est pour ça que je te donne des phrases entières, prêtes à servir.",
            listOf("Peu de nouveau chaque jour, mais tenu.", "Remplace un mot dans la phrase pour parler de toi : « Moro em Lyon ».", "Emploie une phrase neuve le jour même, même seul dans ta cuisine."),
            "Apprendre des phrases entières plutôt que des mots seuls est un choix pratique, moins étudié que le reste.",
            Preuve.MOYENNE, listOf(webbInt, webbInc)),
        Fiche("parler", "Parle dès maintenant", "Même mal, même seul.",
            "Produire des phrases aide plus, à terme, à savoir en produire. Et travailler sa prononciation marche : l'effet moyen est grand sur 86 études, surtout avec un retour et dans la durée. Le but n'est pas d'avoir l'accent parfait. Le but est qu'on te comprenne.",
            listOf("Écoute, répète en même temps que la voix, puis enregistre-toi et compare.", "Ne corrige qu'une chose à la fois : un son, ou le rythme.", "Dès que possible, parle avec quelqu'un. Une appli ne remplace pas une conversation."),
            "Répéter en même temps que la voix (« shadowing ») semble utile pour l'écoute et le rythme. Pour chaque son pris seul, les résultats sont incertains.",
            Preuve.MOYENNE, listOf(shintani, lee, hamada)),
        Fiche("erreurs", "Tes erreurs travaillent pour toi", "Se tromper, voir pourquoi, recommencer.",
            "Être corrigé fait progresser, et l'effet dure : c'est ce que montre une synthèse de 33 études. Une séance sans erreur est une séance trop facile. L'appli vise neuf bonnes réponses sur dix, pas dix.",
            listOf("Quand tu rates, dis la bonne réponse à voix haute avant de passer à la suite.", "Demande à un ami portugais de te reprendre sur une seule chose par conversation.", "Note « Raté » sans tricher : la phrase reviendra plus tôt, c'est tout."),
            "Trop de corrections d'un coup peut décourager. L'ambiance compte.",
            Preuve.FORTE, listOf(li)),
        Fiche("dormir", "Dors entre deux séances", "Ta mémoire range pendant la nuit.",
            "Dans une étude, des gens ont appris du vocabulaire étranger le soir et l'ont revu le matin. Ils ont eu besoin de deux fois moins de pratique pour le réapprendre, et s'en souvenaient mieux six mois plus tard que ceux qui avaient tout fait dans la même journée.",
            listOf("Apprends le nouveau le soir et révise le matin, si ton rythme le permet.", "Ne rogne pas sur ton sommeil pour étudier plus."),
            "L'étude portait sur 40 personnes. Une autre, sur des connaissances générales, confirme l'aide du sommeil mais pas le gain au réapprentissage.",
            Preuve.MOYENNE, listOf(mazza, cousins)),
        Fiche("habitude", "Accroche-la à ta journée", "« Après le café, je fais ma séance. »",
            "Décider d'avance quand et où aide vraiment à tenir : c'est un effet moyen à grand sur 94 tests. Ensuite, le geste devient peu à peu automatique. Dans une étude, il a fallu de 18 à 254 jours selon les gens. Et manquer une fois ne changeait presque rien.",
            listOf("Choisis un moment qui existe déjà : le café, le train, le brossage de dents.", "Garde une version minuscule pour les mauvais jours : une seule étape compte.", "Un jour raté ? Reprends le lendemain, sans rattraper."),
            "« 21 jours pour prendre une habitude » est un mythe. Donne-toi des mois.",
            Preuve.FORTE, listOf(gollwitzer, lally)),
        Fiche("plaisir", "Garde du plaisir, baisse la peur", "On progresse mieux quand on a envie d'y retourner.",
            "Les gens qui prennent plaisir à la langue parlent plus volontiers et réussissent mieux. Ceux que la langue angoisse réussissent moins bien. Et s'imaginer parlant portugais dans la vraie vie va avec plus d'efforts.",
            listOf("Remplace un loisir par le même en portugais : musique, foot, cuisine, série.", "Imagine une scène précise où tu parles portugais. Reviens-y quand l'envie baisse.", "Prépare trois phrases avant une vraie conversation : la peur descend."),
            "Ces études montrent un lien, pas une cause : réussir donne aussi du plaisir.",
            Preuve.MOYENNE, listOf(botesPlaisir, botesPeur, hoorie)),
    )
    fun fiche(id: String) = fiches.first { it.id == id }

    val idees = listOf(
        IdeeRecue("Je suis « visuel », je dois apprendre avec des images.", false, "Aucune preuve sérieuse ne montre qu'on apprend mieux dans « son » style. Tout le monde gagne à écouter, lire, parler et écrire.", null),
        IdeeRecue("Relire plusieurs fois est la meilleure façon de retenir.", false, "Relire rassure, mais se tester retient. C'est l'un des résultats les plus solides sur l'apprentissage.", "rappel"),
        IdeeRecue("Rater un jour casse l'habitude.", false, "Dans l'étude de référence, manquer une occasion ne changeait presque rien. C'est d'arrêter de revenir qui casse l'habitude.", "habitude"),
        IdeeRecue("Un adulte peut encore apprendre à entendre de nouveaux sons.", true, "Oui, et assez vite, avec un entraînement ciblé et un retour immédiat. 79 études vont dans ce sens.", "oreille"),
        IdeeRecue("Une appli suffit pour parler couramment.", false, "Aucune n'y suffit, moi compris. Une petite étude indépendante sur Duolingo a vu des progrès, liés au temps passé, mais aussi de la frustration. Il te faudra écouter de vrais Portugais, et leur parler.", "equilibre"),
        IdeeRecue("Il faut toujours mélanger les exercices.", false, "Mélanger aide à distinguer des choses qui se ressemblent. Mais pour les mots, une synthèse trouve plutôt l'inverse. L'important est d'espacer.", "espacer"),
        IdeeRecue("Portugais du Portugal et du Brésil, c'est pareil à l'oreille.", false, "On se comprend à l'écrit, mais au Portugal les voyelles sans accent s'effacent. Si tu n'écoutes que du brésilien, tu seras perdu à Lisbonne.", "oreille"),
        IdeeRecue("Mieux vaut attendre de bien savoir avant de parler.", false, "Parler s'apprend en parlant. Produire des phrases tôt aide à savoir en produire plus tard.", "parler"),
        IdeeRecue("Dormir aide à retenir du vocabulaire.", true, "Oui. Apprendre, dormir, puis revoir est mieux que tout faire dans la même journée. En revanche, écouter des mots en dormant ne remplace pas une séance.", "dormir"),
    )
    /** Études citées dans les idées reçues, en plus de celles des fiches. */
    val autresSources = listOf(pashler, brunmair, loewen)
    val sources: List<Source> = (fiches.flatMap { it.sources } + autresSources).distinct().sortedBy { it.auteurs }

    val soucis = listOf(
        Souci("Je ne comprends rien quand ils parlent",
            "C'est normal, et ce n'est pas toi : les Portugais avalent beaucoup de voyelles. Tu connais sans doute les mots, tu ne les reconnais pas encore. Ça se travaille.",
            listOf("Fais l'atelier « Les voyelles avalées ».", "Prends un dialogue connu et écoute-le trois fois à vitesse normale.", "Dans la rue : « Mais devagar, se faz favor. »"), "oreille"),
        Souci("J'ai honte de parler",
            "Presque tout le monde passe par là. Les Portugais sont en général touchés qu'on essaie. Commence là où personne n'écoute.",
            listOf("Parle seul : décris ce que tu fais en cuisinant.", "Prépare trois phrases avant d'y aller, dont « Ainda não falo bem ».", "Vise une phrase par jour avec quelqu'un, pas une conversation."), "plaisir"),
        Souci("J'ai arrêté plusieurs jours",
            "Et tu es revenu : c'est tout ce qui compte. Une pause efface moins que tu ne crois, et réapprendre va plus vite qu'apprendre.",
            listOf("Fais seulement « Se rappeler » aujourd'hui.", "Ne rattrape pas : l'appli étale le retard et freine le nouveau.", "Change de moment dans la journée si l'ancien ne marchait pas."), "habitude"),
        Souci("J'oublie tout",
            "Oublier fait partie du mécanisme : c'est en retrouvant un mot à moitié perdu que tu l'ancres. Si tu rates plus de deux cartes sur dix, c'est surtout qu'il y a trop de nouveau.",
            listOf("Baisse le temps par jour dans les réglages : moins de phrases nouvelles.", "Dis chaque réponse à voix haute.", "Invente une petite scène où tu emploies la phrase."), "espacer"),
        Souci("Je mélange avec l'espagnol",
            "Les deux langues sont proches, ton cerveau prend le chemin le plus court. Le mélange diminue à mesure que tu parles portugais.",
            listOf("Garde l'espagnol pour une autre heure de la journée.", "Travaille ce qui les sépare : les sons par le nez, « lh », « nh ».", "Ne t'arrête pas pour ça : on te comprendra."), "oreille"),
        Souci("J'ai l'impression de ne plus avancer",
            "Au début, chaque mot se remarque. Ensuite, le progrès devient invisible, mais il continue. Regarde tes chiffres plutôt que ton impression.",
            listOf("Réécoute le tout premier dialogue : il te paraîtra lent.", "Ajoute du vrai portugais : dix minutes de radio ou de série.", "Enregistre-toi une fois par mois et compare."), "equilibre"),
        Souci("Je n'ai pas le temps",
            "Cinq minutes suffisent pour garder ce que tu sais et ajouter trois phrases. C'est petit, mais trois phrases par jour font plus de mille phrases en un an.",
            listOf("Passe à cinq minutes par jour dans les réglages.", "Accroche la séance à un geste que tu fais déjà.", "Écoute la radio portugaise en faisant autre chose, en plus."), "habitude"),
        Souci("Je n'ai plus envie",
            "L'envie va et vient. Ne compte pas sur elle : compte sur ton moment de la journée. Et remets du plaisir dedans.",
            listOf("Aujourd'hui, une seule étape, celle que tu préfères.", "Écoute une chanson portugaise que tu aimes et attrape trois mots.", "Repense à ce qui t'a fait commencer."), "plaisir"),
    )

    /** Ressources publiques ou universitaires. Rien n'est sponsorisé. */
    val ressources = listOf(
        Ressource("RTP Play", "La télé et la radio publiques portugaises, en ligne. Commence par le journal ou une émission de cuisine.", "https://www.rtp.pt/play/"),
        Ressource("Antena 1", "La radio publique généraliste : on y parle beaucoup, à vitesse réelle.", "https://antena1.rtp.pt/"),
        Ressource("Ciberdúvidas", "Les questions de langue, expliquées par des spécialistes au sein d'une université de Lisbonne.", "https://ciberduvidas.iscte-iul.pt/"),
        Ressource("Instituto Camões", "L'institut public de la langue portugaise : cours, centres et ressources.", "https://www.instituto-camoes.pt/"),
        Ressource("CAPLE", "Les examens officiels de portugais, à l'université de Lisbonne, pour te fixer un but.", "https://caple.letras.ulisboa.pt/"),
        Ressource("Le guide de Paul Nation", "« What do you need to know to learn a foreign language? » : gratuit, en anglais, par un chercheur reconnu.", "https://www.wgtn.ac.nz/lals/resources/paul-nations-resources/paul-nations-publications"),
    )

    val missions = listOf(
        "Mets ton téléphone en portugais (Portugal) pendant une heure.",
        "Écoute cinq minutes de radio portugaise. Compte les mots que tu reconnais.",
        "Commande ton café en portugais, même à ta cafetière.",
        "Décris à voix haute ce que tu vois par la fenêtre, avec les mots que tu as.",
        "Écris ta liste de courses en portugais.",
        "Regarde dix minutes d'une série portugaise, avec les sous-titres en portugais.",
        "Apprends le refrain d'une chanson portugaise.",
        "Envoie un message en portugais à quelqu'un, même très court.",
        "Raconte ta journée d'hier en trois phrases, à voix haute.",
        "Enregistre-toi trente secondes, et garde l'enregistrement pour dans un mois.",
        "Cherche une recette portugaise et lis-la sans traduire tout de suite.",
        "Compte tes pas, les marches ou les voitures en portugais.",
        "Trouve la vidéo d'une recette portugaise et regarde-la deux fois.",
        "Parle une minute de ta famille, sans t'arrêter pour chercher tes mots.",
    )
}
