package com.discolow.echo.ui

/**
 * Le texte proposé pour s'enregistrer : environ quatre minutes de lecture. Il mêle récit, dialogue, questions, exclamations,
 * chiffres et tous les sons du français, et n'accorde rien avec « je » : tout le monde peut le lire tel quel.
 */
val READING = listOf(
    "Le matin" to """
Ce matin, j'ai ouvert la fenêtre et l'air frais m'a fouetté le visage. Dans la rue, un chien courait après un vieux vélo rouge, pendant que la boulangère rangeait ses croissants. Tu imagines la scène ? J'ai éclaté de rire !

Puis j'ai bu mon café, sans me presser, en pensant au voyage que je ferai l'été prochain : la montagne, un grand lac, et beaucoup de silence.
""",
    "Au marché" to """
Vers dix heures, j'ai filé au marché. Il y avait un monde fou. Un marchand criait : « Goûtez mes pêches, mesdames et messieurs, elles sont juteuses comme en plein mois d'août ! » Une petite fille en a choisi une, l'a croquée, et le jus lui a coulé jusqu'au coude.

J'ai acheté huit œufs, une douzaine d'huîtres, un bouquet de thym, trois kilos de pommes de terre et un fromage qui sentait très fort. Combien ça coûtait ? Vingt-sept euros cinquante. Un peu cher, non ? Mais le vendeur m'a glissé une poignée de cerises en cadeau, alors je n'ai rien dit.
""",
    "Le coup de fil" to """
En rentrant, le téléphone a sonné. C'était mon ami Guillaume.

« Allô ? Tu es où ? Ça fait une demi-heure que je t'attends ! »

Aïe. J'avais complètement oublié. « Pardon, pardon, j'arrive tout de suite ! Commande-moi quelque chose de chaud, d'accord ? » Il a soupiré, puis il a ri. Avec lui, les fâcheries ne durent jamais plus d'une minute.

J'ai attrapé mon écharpe, mon parapluie et mes clés, et j'ai dévalé l'escalier. Évidemment, il s'est mis à pleuvoir.
""",
    "Une histoire de famille" to """
Au café, Guillaume m'a raconté l'histoire de son grand-père. Dans sa jeunesse, cet homme gardait un phare, tout au bout d'une île bretonne. L'hiver, les vagues cognaient si fort contre la pierre que les assiettes tremblaient dans le buffet. Il restait parfois quinze jours sans voir personne.

Pour s'occuper, il parlait aux oiseaux. Il leur récitait des poèmes, leur expliquait la météo, leur demandait leur avis. Et le plus drôle, c'est qu'une mouette avait pris l'habitude de venir l'écouter, chaque soir, à la même heure, sur le rebord de la fenêtre. Il l'avait appelée Joséphine.

Un jour, elle n'est pas venue. Il a attendu longtemps, la lampe allumée, le cœur un peu serré. Le lendemain, elle était là, avec trois petits derrière elle.
""",
    "La recette" to """
L'après-midi, j'ai voulu faire un gâteau. Voici la recette, elle est simple. Fais fondre deux cents grammes de chocolat noir avec un beau morceau de beurre. Dans un saladier, mélange quatre œufs, cent grammes de sucre et une cuillère de farine. Verse le chocolat, remue doucement, et mets le tout au four pendant vingt-deux minutes, pas une de plus.

Attention, surtout, n'ouvre pas la porte trop tôt ! Moi, bien sûr, j'ai ouvert. Le gâteau s'est effondré au milieu, comme un petit volcan fatigué. Tant pis : avec un peu de crème, personne n'a rien remarqué, et il n'en est pas resté une miette.
""",
    "Le soir" to """
Le soir, la pluie s'est arrêtée. Le ciel est devenu rose, puis violet, puis d'un bleu si profond qu'on aurait dit de l'encre. J'ai marché le long du fleuve sans but précis. Un musicien jouait de l'accordéon sous le pont, et deux personnes âgées dansaient, joue contre joue, comme si le reste du monde n'existait pas.

Je me suis demandé ce qui rend une journée vraiment belle. Est-ce qu'il faut un grand événement, une surprise, une bonne nouvelle ? Je ne crois pas. Aujourd'hui, il ne s'est presque rien passé : un chien, des cerises, une averse, un gâteau raté. Et pourtant, je n'en changerais pas une seconde.

Voilà, c'est la fin de mon histoire. Merci pour ton attention, et bonne nuit !
""").map { (title, text) -> title to text.trim() }
