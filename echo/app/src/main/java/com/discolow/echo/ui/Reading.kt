package com.discolow.echo.ui

import com.discolow.echo.data.SUNG
import com.discolow.echo.voice.Song
import com.discolow.echo.voice.Tone

/** Une partie du texte à lire. [tone] : sur quel ton (Tone.id, ou SUNG), ou rien pour la voix de tous les jours. */
class Passage(val tone: String?, val title: String, /** Comment le lire. */ val how: String, val text: String) {
    /** Le temps de lecture, à 160 mots par minute (une chanson va deux fois moins vite). */
    val length: String get() { val s = text.split(Regex("\\s+")).size * (if (tone == SUNG) 0.75f else 0.375f); return if (s < 55) "${(s / 10).toInt() * 10 + 10} secondes" else "environ ${Math.round(s / 60)} minute${if (s >= 90) "s" else ""}" }
}

/**
 * Le texte proposé pour s'enregistrer : environ huit minutes en tout, chaque partie à part. La première donne la voix, avec tous les sons
 * du français ; les suivantes, ses tons ; la dernière, son chant. Rien n'y est accordé avec « je » : tout le monde peut le lire tel quel.
 */
val READING: List<Passage> = listOf(
    Passage(null, "Ta voix de tous les jours", "Lis comme tu le raconterais à quelqu'un, sans jouer. C'est la partie la plus utile.", """
Ce matin, j'ai ouvert la fenêtre et l'air frais m'a fouetté le visage. Dans la rue, un chien courait après un vieux vélo rouge, pendant que la boulangère rangeait ses croissants. Tu imagines la scène ? J'ai éclaté de rire !

Puis j'ai bu mon café, sans me presser, en pensant au voyage que je ferai l'été prochain : la montagne, un grand lac, et beaucoup de silence.

Vers dix heures, j'ai filé au marché. Il y avait un monde fou. Un marchand criait : « Goûtez mes pêches, mesdames et messieurs, elles sont juteuses comme en plein mois d'août ! » Une petite fille en a choisi une, l'a croquée, et le jus lui a coulé jusqu'au coude.

J'ai acheté huit œufs, une douzaine d'huîtres, un bouquet de thym, trois kilos de pommes de terre et un fromage qui sentait très fort. Combien ça coûtait ? Vingt-sept euros cinquante. Un peu cher, non ? Mais le vendeur m'a glissé une poignée de cerises en cadeau, alors je n'ai rien dit.

En rentrant, le téléphone a sonné. C'était mon ami Guillaume.

« Allô ? Tu es où ? Ça fait une demi-heure que je t'attends ! »

Aïe. J'avais complètement oublié. « Pardon, pardon, j'arrive tout de suite ! Commande-moi quelque chose de chaud, d'accord ? » Il a soupiré, puis il a ri. Avec lui, les fâcheries ne durent jamais plus d'une minute.

J'ai attrapé mon écharpe, mon parapluie et mes clés, et j'ai dévalé l'escalier. Évidemment, il s'est mis à pleuvoir.

Au café, Guillaume m'a raconté l'histoire de son grand-père. Dans sa jeunesse, cet homme gardait un phare, tout au bout d'une île bretonne. L'hiver, les vagues cognaient si fort contre la pierre que les assiettes tremblaient dans le buffet. Il restait parfois quinze jours sans voir personne.

Pour s'occuper, il parlait aux oiseaux. Il leur récitait des poèmes, leur expliquait la météo, leur demandait leur avis. Et le plus drôle, c'est qu'une mouette avait pris l'habitude de venir l'écouter, chaque soir, à la même heure, sur le rebord de la fenêtre. Il l'avait appelée Joséphine.

Un jour, elle n'est pas venue. Il a attendu longtemps, la lampe allumée, le cœur un peu serré. Le lendemain, elle était là, avec trois petits derrière elle.

L'après-midi, j'ai voulu faire un gâteau. Voici la recette, elle est simple. Fais fondre deux cents grammes de chocolat noir avec un beau morceau de beurre. Dans un saladier, mélange quatre œufs, cent grammes de sucre et une cuillère de farine. Verse le chocolat, remue doucement, et mets le tout au four pendant vingt-deux minutes, pas une de plus.

Attention, surtout, n'ouvre pas la porte trop tôt ! Moi, bien sûr, j'ai ouvert. Le gâteau s'est effondré au milieu, comme un petit volcan fatigué. Tant pis : avec un peu de crème, personne n'a rien remarqué, et il n'en est pas resté une miette.
"""),
    Passage(Tone.CALM.id, "Calme", "Parle bas et lentement, comme pour endormir un enfant.", """
Le soir, la pluie s'est arrêtée. Le ciel est devenu rose, puis violet, puis d'un bleu si profond qu'on aurait dit de l'encre. J'ai marché le long du fleuve sans but précis. Un musicien jouait de l'accordéon sous le pont, et deux personnes âgées dansaient, joue contre joue, comme si le reste du monde n'existait pas.

Tout est calme, maintenant. Respire. Écoute la pluie qui s'éloigne, goutte après goutte.

Je me suis demandé ce qui rend une journée vraiment belle. Est-ce qu'il faut un grand événement, une surprise, une bonne nouvelle ? Je ne crois pas. Aujourd'hui, il ne s'est presque rien passé : un chien, des cerises, une averse, un gâteau raté. Et pourtant, je n'en changerais pas une seconde.
"""),
    Passage(Tone.JOY.id, "Joyeux", "Souris en lisant, ça s'entend. Exagère !", """
Oh, mais c'est toi ! Quelle surprise ! Viens là que je t'embrasse ! Ça fait tellement plaisir de te voir !

Et devine quoi : on a gagné ! Oui, gagné ! Trois à zéro, tu te rends compte ? Tout le stade chantait, les gens sautaient partout, un monsieur que je ne connaissais même pas m'a pris dans ses bras !

Et ce n'est pas fini ! Demain, on part à la mer. Le soleil, les glaces, les copains, la musique à fond dans la voiture ! J'ai déjà préparé mon sac, mon maillot et mes lunettes. Youpi ! Vivement demain ! Ça va être génial, absolument génial !

Allez, on fête ça ! Champagne pour tout le monde, et du gâteau, beaucoup de gâteau ! Hourra !
"""),
    Passage(Tone.ANGRY.id, "En colère", "Énerve-toi pour de vrai, de plus en plus fort. Recule un peu du micro, et préviens les voisins.", """
Non mais ça suffit, maintenant ! Tu te moques de qui ? Ça fait trois fois que je le répète, trois fois ! Tu m'écoutes quand je parle ?

Qui a encore garé sa poubelle devant ma porte ? C'est toi ? Évidemment que c'est toi ! Tu te crois tout seul au monde ? Dégage-moi ça tout de suite !

Espèce d'abruti ! Crétin ! Andouille ! Triple imbécile ! Gros nul ! Bouffon ! Sale menteur ! Tricheur ! Voleur ! Bon à rien !

Face de rat ! Cervelle de moule ! Vieille chaussette moisie ! Pauvre type ! Ordure ! Enfoiré ! Connard ! Va te faire voir !

Et tu oses me regarder avec cette tête-là ? J'en ai marre, tu m'entends ? Marre, marre, marre ! Bordel de merde, sors d'ici ! Dehors ! Et que je ne te revoie plus jamais !
"""),
    Passage(Tone.SAD.id, "Triste", "La gorge serrée, sans te presser. Laisse tomber la fin des phrases.", """
Il est parti ce matin. Je n'ai même pas eu le temps de lui dire au revoir.

Sa tasse est encore sur la table. Son manteau est resté accroché dans l'entrée. Je n'ai touché à rien. Je n'y arrive pas.

On me dit que ça passera, que le temps arrange les choses. Peut-être. Mais ce soir, la maison est trop grande, et le silence prend toute la place.

Tu sais, le plus dur, ce n'est pas l'absence. C'est de se dire qu'il restait tant de choses à se raconter. Il me manque. Il me manque tellement.
"""),
    Passage(Tone.SURPRISE.id, "Étonné", "Ouvre grand les yeux : tu n'en crois pas tes oreilles.", """
Quoi ? Non ! Tu plaisantes ? Attends, attends, répète un peu ! Elle a dit oui ? Pour de vrai ?

Mais comment c'est possible ? Et personne ne m'a rien dit ? Oh là là, je n'en reviens pas ! Un éléphant ? Dans le jardin ? À cette heure-ci ? Mais d'où est-ce qu'il sort ?

Ça alors ! Et il a mangé toutes les salades ? Toutes ? Incroyable ! Je n'ai jamais vu une chose pareille de toute ma vie !
"""),
    Passage(Tone.SOFT.id, "Voix basse", "Chuchote vraiment, tout près du micro, sans faire vibrer ta gorge.", """
Chut. Ne fais pas de bruit. Ils dorment tous. Approche, j'ai un secret à te confier.

Cette nuit, j'ai entendu des pas dans l'escalier. J'ai pris une bougie, j'ai poussé la porte, tout doucement. Et là, au fond du couloir, il y avait un coffre. Un vieux coffre en bois, avec une serrure en or.

Surtout, n'en parle à personne. Promis ? Viens, suis-moi. Attention à la marche. Et retiens ton souffle.
"""),
    Passage(SUNG, "Une chanson", "Chante, juste ou pas, à une hauteur confortable. Tiens bien les notes longues. Écho y prend ton timbre et ta hauteur, pas l'air.",
        Song["jacques"].lyrics("fr") + "\n\n" + Song["lune"].lyrics("fr") + "\n\n" + Song["marseillaise"].lyrics("fr"))).map { Passage(it.tone, it.title, it.how, it.text.trim()) }
