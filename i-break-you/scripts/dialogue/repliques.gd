class_name Repliques
extends RefCounted
## Les textes des dialogues. Personne n'a toujours raison, et personne ne sait toujours quoi dire : ils hésitent, se trompent, se
## posent des questions, et certaines restent sans réponse. Mais ce que le joueur doit faire reste toujours clair. Une réplique :
##   qui, mine, t (texte, BBCode permis), face (mine de celui qui écoute), gros (décor de Mines.DECORS : gros plan),
##   effet (onomatopée géante), son. Un choix : {"choix": [[texte du bouton, [répliques]], …]}.

const I := "ibrek"
const O := "odile"
const P := "plinthe"
const J := "josette"
const PH := "philomene"  ## Elle écrit sur son ardoise.
const D := "diva"  ## La même, quand elle a retrouvé sa voix.

const SCENES := {
	"arrivee": [
		{"qui": O, "mine": "nerveux", "t": "Pas bouger ! Depuis que je t'ai ramassé à la décharge, sans un souvenir, on a UNE règle.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]On… casse… pas… les… gentils…[/shake]", "gros": "cerveau"},
		{"qui": I, "mine": "surpris", "t": "Eux, c'est des gentils ?", "face": "mort"},
		{"qui": O, "mine": "colere", "t": "Ils ont volé un chaton, écrasé une voiture et fait payer un loyer à une mamie. Pour SA maison.", "face": "machoire"},
		{"qui": O, "mine": "malin", "t": "Et leurs soldats, c'est des automates vides. J'en ai ouvert onze, pour être sûre. Rien dedans, même pas mal. Alors ceux-là… tu peux.", "face": "surpris"},
		{"qui": I, "mine": "extase", "t": "[wave amp=30 freq=4]Je peux ?[/wave]", "gros": "extase", "son": "ting"},
		{"qui": O, "mine": "poli", "t": "Tous. Prends cette oreillette, je te guiderai d'ici. C'est moi qui l'ai inventée, personne d'autre au monde n'en a.", "face": "content"},
		{"qui": O, "mine": "nerveux", "t": "Mets-la [b]doucement[/b].", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Dou… ce… ment…[/shake]", "gros": "cerveau"},
		{"qui": I, "mine": "beat", "t": "C'est fait !", "effet": "CRAC !", "son": "casse", "face": "machoire"},
		{"qui": O, "mine": "mort", "t": "Tu l'as cassée. J'en avais fabriqué quarante. Il en reste trois.", "face": "fier"},
		{"qui": O, "mine": "poli", "t": "Bon. Ton nom, tu t'en souviens, aujourd'hui ?", "face": "pense"},
		{"qui": I, "mine": "fier", "t": "IBREK !", "face": "poli"},
		{"qui": O, "mine": "poli", "t": "Ibrek comment ?", "face": "fier"},
		{"qui": I, "mine": "malin", "t": "Ibrek [wave amp=24 freq=5]Iou[/wave].", "gros": "rayons", "son": "ting"},
		{"qui": O, "mine": "mort", "t": "… C'est une menace ?", "face": "content"},
		{"qui": I, "mine": "content", "t": "C'est breton.", "face": "vide"},
		{"qui": O, "mine": "panique", "t": "Écoute-moi bien ! NORMA va remplacer TOUT le village par des bâtiments gris !", "face": "vide"},
		{"qui": I, "mine": "surpris", "t": "Même la boulangerie ?", "face": "nerveux"},
		{"qui": O, "mine": "hurle", "t": "[shake rate=22 level=9]SURTOUT la boulangerie ![/shake]", "gros": "vitesse", "son": "alarme"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]LES CHOUQUEEEETTES ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": P, "mine": "poli", "t": "Bonjour. Plinthe, directeur régional de NORMA. Vos larmes dépassent le volume autorisé.", "face": "machoire", "son": "pret"},
		{"qui": P, "mine": "degout", "t": "Ce hameau contenait onze couleurs. Nous les avons confisquées. Il vous en reste une.", "face": "degout"},
		{"qui": I, "mine": "vide", "t": "Laquelle ?", "face": "malin"},
		{"qui": P, "mine": "extase", "t": "[wave amp=30 freq=4]Griiiiis.[/wave]", "gros": "norma"},
		{"qui": I, "mine": "doute", "t": "Pourquoi gris ?", "face": "extase"},
		{"qui": P, "mine": "fier", "t": "Mais parce que ! C'est dans le règlement. Page… Attendez. Page…", "face": "vide"},
		{"qui": P, "mine": "doute", "t": "… On ne pose pas cette question. Je ne crois pas qu'on ait le droit.", "face": "doute"},
		{"qui": P, "mine": "fier", "t": "Bref ! Toute réclamation doit être déposée en six exemplaires. Alors ?", "face": "colere"},
		{"choix": [
			["Casser", [
				{"qui": I, "mine": "hurle", "t": "[shake rate=24 level=12]JE VAIS TOUT CASSER ![/shake]", "gros": "vitesse", "son": "boum"}]],
			["Casser, mais poliment", [
				{"qui": I, "mine": "poli", "t": "Bonjour, monsieur. Enchanté, monsieur.", "face": "content"},
				{"qui": I, "mine": "hurle", "t": "[shake rate=24 level=12]JE VAIS TOUT CASSER, MONSIEUR ![/shake]", "gros": "vitesse", "son": "boum"}]],
			["Réfléchir", [
				{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Hmmmmmmmmmmmmm…[/shake]", "gros": "cerveau", "son": "aspire"},
				{"qui": I, "mine": "content", "t": "J'ai réfléchi. Je vais tout casser.", "face": "surpris", "son": "ting"}]],
		]},
		{"qui": P, "mine": "colere", "t": "Impossible ! Il faut le formulaire B-12 !", "face": "malin"},
		{"qui": P, "mine": "fond", "t": "[shake rate=20 level=9]PERSONNE N'A LE FORMULAIRE B-12 ![/shake]", "gros": "horreur", "son": "alarme"},
		{"qui": O, "mine": "extase", "t": "Il a fondu ! Personne n'avait jamais fait fondre un directeur !", "face": "fier"},
		{"qui": O, "mine": "doute", "t": "Ils sont quand même beaucoup. On devrait peut-être revenir avec… Avec qui ? Non. Il n'y a que nous.", "face": "content"},
		{"qui": O, "mine": "nerveux", "t": "Je reste ici, à l'abri. Commence par les caisses. Et ne touche PAS à ton oreillette.", "face": "beat"},
		{"qui": I, "mine": "surpris", "t": "Quelle oreillette ?", "face": "mort", "effet": "CRAC !", "son": "casse"},
	],
	# --- Le début de l'histoire (voir debut.gd) ---
	# Le réveil. Elle a parlé toute seule pendant deux cent quinze jours : enfin, quelqu'un répond.
	"histoire_reveil": [
		{"qui": O, "mine": "extase", "t": "[wave amp=30 freq=4]IL A OUVERT LES YEUX ![/wave] Les deux ! En même temps !", "gros": "extase", "face": "vide", "son": "ting"},
		{"qui": I, "mine": "vide", "t": "…", "face": "extase"},
		{"qui": O, "mine": "doute", "t": "Bon. Alors. J'avais préparé une phrase, pour ce moment-là. Une très belle phrase.", "face": "vide"},
		{"qui": O, "mine": "nerveux", "t": "… Je l'ai oubliée. Dis quelque chose, toi. N'importe quoi. Même « pouet ».", "face": "vide"},
		{"choix": [
			["Pouet", [
				{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Pou… et…[/shake]", "gros": "cerveau", "son": "aspire", "face": "machoire"}]],
			["Bonjour", [
				{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Bon… jour… montre…[/shake]", "gros": "cerveau", "son": "aspire", "face": "machoire"}]],
			["Casser ?", [
				{"qui": I, "mine": "content", "t": "Casser ?", "face": "nerveux"},
				{"qui": O, "mine": "nerveux", "t": "Non. Pas casser. On y reviendra.", "face": "beat"}]],
		]},
		{"qui": O, "mine": "pleure", "t": "[shake rate=14 level=9]IL A RÉPONDUUUU ![/shake]", "gros": "larmes", "son": "foule", "face": "surpris"},
		{"qui": I, "mine": "nerveux", "t": "Toi couler ? Moi t'avoir cassée ?", "face": "doute"},
		{"qui": O, "mine": "doute", "t": "Non, non. C'est de la joie. Je crois. Ça fait longtemps, je ne suis plus très sûre.", "face": "vide"},
		{"qui": O, "mine": "content", "t": "Deux cent quinze jours que je parle à une montre, tu comprends.", "face": "pense"},
		{"qui": I, "mine": "poli", "t": "Et montre dire quoi ?", "face": "mort"},
		{"qui": O, "mine": "mort", "t": "Sept heures douze.", "face": "beat"},
		{"qui": O, "mine": "poli", "t": "Moi, c'est Odile. Je répare des choses. Et toi, tu as un nom ?", "face": "pense"},
		{"qui": I, "mine": "fier", "t": "IBREK !", "face": "poli"},
		{"qui": O, "mine": "poli", "t": "Ibrek comment ?", "face": "fier"},
		{"qui": I, "mine": "malin", "t": "Ibrek [wave amp=24 freq=5]Iou[/wave].", "gros": "rayons", "son": "ting"},
		{"qui": O, "mine": "mort", "t": "… C'est une menace ?", "face": "content"},
		{"qui": I, "mine": "content", "t": "C'est breton.", "face": "vide"},
		{"qui": O, "mine": "pense", "t": "Il te reste ton nom, c'est déjà ça. Et avant ? Qui t'a fabriqué ? Qui t'a jeté ici ?", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Avant…[/shake]", "gros": "cerveau", "son": "aspire", "face": "nerveux"},
		{"qui": I, "mine": "vide", "t": "Avant, y a un trou. Moi regarder dedans. Le trou regarder moi.", "face": "machoire"},
		{"qui": I, "mine": "doute", "t": "Odile ? Moi être méchant, avant ?", "face": "surpris"},
		{"qui": O, "mine": "doute", "t": "… Je ne sais pas, Ibrek.", "face": "doute"},
		{"qui": O, "mine": "doute", "t": "Je me suis posé la question pendant trois jours. Je t'ai réparé avec un marteau dans une main, et un autre au cas où.", "face": "nerveux"},
		{"qui": I, "mine": "nerveux", "t": "Et maintenant ?", "face": "doute"},
		{"qui": O, "mine": "poli", "t": "Maintenant, je les ai posés. Je me trompe peut-être. Mais je les ai posés.", "face": "content"},
		{"qui": O, "mine": "poli", "t": "Et puis, il y avait ça, dans ta main. Tu ne voulais pas le lâcher.", "face": "surpris", "son": "ting"},
		{"qui": I, "mine": "surpris", "t": "Grelot.", "face": "poli"},
		{"qui": O, "mine": "pense", "t": "Un grelot de chat. Ça te rappelle quelqu'un ?", "face": "pense"},
		{"qui": I, "mine": "pleure", "t": "Non. Mais moi avoir les yeux qui fuient.", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]ODILE ! MES YEUX, ILS SONT MAL VISSÉS ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": O, "mine": "doute", "t": "Fais voir… Non. Ils sont très bien vissés. Alors là, je ne sais pas pourquoi ils font ça.", "face": "pleure"},
		{"qui": O, "mine": "poli", "t": "Garde-le. On finira peut-être par trouver à qui il manque.", "face": "content"},
		{"qui": I, "mine": "surpris", "t": "Pourquoi moi dans la poubelle ?", "face": "colere"},
		{"qui": O, "mine": "colere", "t": "Parce que c'est la poubelle de [b]NORMA[/b]. Ils arrivent quelque part, ils prennent toutes les couleurs, et ils te louent ta propre maison.", "face": "machoire"},
		{"qui": O, "mine": "doute", "t": "Ils jettent tout ce qui brille et tout ce qui fait rire. Toi, tu as une cape bleue et un slip rouge. C'est peut-être juste ça. Ou pas.", "face": "fier"},
		{"qui": I, "mine": "fier", "t": "Beau slip.", "face": "mort"},
		{"qui": O, "mine": "content", "t": "Très beau slip. Ça, j'en suis sûre.", "face": "extase"},
		{"qui": I, "mine": "beat", "t": "Toi réparer moi. Toi gentille. Moi dire merci à la table aussi.", "effet": "CRAC !", "son": "casse", "face": "machoire"},
		{"qui": O, "mine": "mort", "t": "C'était la table de pépé. Elle avait survécu à deux déménagements et une inondation.", "face": "nerveux"},
		{"qui": O, "mine": "nerveux", "t": "D'accord. Tu es TRÈS fort. Alors on va avoir une règle. Une seule. On ne casse pas les gentils.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]On… casse… pas… les… gentils…[/shake]", "gros": "cerveau", "son": "aspire"},
		{"qui": I, "mine": "doute", "t": "Et comment on sait, qui est gentil ?", "face": "malin"},
		{"qui": O, "mine": "malin", "t": "Facile ! Un gentil, c'est quelqu'un qui… Enfin, ça se voit tout de suite à…", "face": "content"},
		{"qui": O, "mine": "vide", "t": "… Je n'ai jamais eu à l'expliquer.", "face": "doute"},
		{"choix": [
			["Demander avant", [
				{"qui": I, "mine": "poli", "t": "Moi demander avant de taper. « Bonjour, toi gentil ? »", "face": "surpris"},
				{"qui": O, "mine": "doute", "t": "Et s'ils mentent ? … Bon. C'est quand même mieux que ce que j'avais.", "face": "fier"}]],
			["Regarder s'ils ont un chat", [
				{"qui": I, "mine": "malin", "t": "Si lui avoir un chat, lui gentil.", "face": "pense"},
				{"qui": O, "mine": "doute", "t": "Je suis sûre qu'il y a des exceptions. Mais je n'en trouve pas.", "face": "fier"}]],
			["Demander à Odile", [
				{"qui": I, "mine": "poli", "t": "Moi pas savoir. Moi demander à toi.", "face": "surpris"},
				{"qui": O, "mine": "nerveux", "t": "À moi ? Tu es sûr ? … D'accord. Au pire, on se trompera à deux.", "face": "content"}]],
		]},
		{"qui": I, "mine": "nerveux", "t": "Et la table, elle était gentille ?", "face": "poli"},
		{"qui": O, "mine": "poli", "t": "Très. Viens dans la cour, on va voir si tu tiens debout. Je n'ai encore rien essayé.", "face": "surpris"},
		{"qui": O, "mine": "poli", "t": "Et prends cette oreillette, comme ça je serai toujours avec toi. J'en ai fabriqué quarante. Je pensais avoir plus d'amis.", "face": "beat"},
		{"qui": O, "mine": "nerveux", "t": "Mets-la [b]doucement[/b].", "face": "vide"},
		{"qui": I, "mine": "beat", "t": "C'est fait !", "effet": "CRAC !", "son": "casse", "face": "machoire"},
		{"qui": O, "mine": "mort", "t": "Trente-neuf.", "face": "fier"},
	],
	# Ce qu'elle cherche. La montre, le silence de l'atelier et la décharge s'expliquent ici.
	"histoire_quete": [
		{"qui": O, "mine": "content", "t": "Les jambes : bon. Les bras : bon. La tête…", "face": "beat"},
		{"qui": O, "mine": "extase", "t": "… Les jambes et les bras : bon ! Ça marche ! Je n'y croyais pas du tout !", "gros": "rayons", "face": "extase", "son": "ting"},
		{"qui": I, "mine": "surpris", "t": "Toi pas y croire ?", "face": "nerveux"},
		{"qui": O, "mine": "nerveux", "t": "Si ! À moitié. J'avais prévu un seau, au cas où.", "face": "vide"},
		{"qui": O, "mine": "doute", "t": "Écoute. Il faut que je te dise quelque chose, et je ne sais pas par où commencer. Je ne fouille pas cette décharge pour trouver des frigos.", "face": "surpris"},
		{"qui": O, "mine": "poli", "t": "Je cherche [b]pépé[/b]. Mon grand-père. C'est lui qui m'a élevée, ici, entre les ressorts et les chouquettes.", "face": "content", "son": "tic"},
		{"qui": O, "mine": "content", "t": "C'est le meilleur horloger du monde. Il répare tout. Un jour, il a réparé une soupe.", "face": "extase"},
		{"qui": I, "mine": "surpris", "t": "Lui être où ?", "face": "mort"},
		{"qui": O, "mine": "mort", "t": "Un matin, à sept heures douze, un camion gris s'est arrêté devant la porte. NORMA avait du travail pour lui.", "face": "nerveux", "son": "tic"},
		{"qui": O, "mine": "colere", "t": "Il a dit non. Ils ont dit que ce n'était pas une question. Et ils l'ont emporté, avec tous ses outils.", "face": "machoire"},
		{"qui": I, "mine": "colere", "t": "Et toi ?", "face": "vide"},
		{"qui": O, "mine": "nerveux", "t": "Moi, j'étais sous l'établi. Il m'a fait signe de ne pas bouger. Alors je n'ai pas bougé.", "face": "doute"},
		{"qui": O, "mine": "mort", "t": "J'avais une clé à molette dans la main. J'aurais pu sortir. J'aurais peut-être dû.", "face": "nerveux"},
		{"qui": O, "mine": "doute", "t": "Tu aurais fait quoi, toi ?", "face": "doute"},
		{"choix": [
			["Moi sortir", [
				{"qui": I, "mine": "colere", "t": "Moi sortir. Moi casser le camion.", "face": "mort"},
				{"qui": I, "mine": "doute", "t": "… Mais moi très gros. Toi, toute petite clé. Pas pareil.", "face": "surpris"},
				{"qui": O, "mine": "poli", "t": "Non. Pas pareil. Merci, Ibrek.", "face": "content"}]],
			["Moi rester avec toi", [
				{"qui": I, "mine": "poli", "t": "Moi venir sous l'établi. Avec toi.", "face": "surpris"},
				{"qui": O, "mine": "doute", "t": "Tu ne rentres pas, sous l'établi.", "face": "pense"},
				{"qui": I, "mine": "content", "t": "Moi rentrer un bras.", "face": "pleure"}]],
			["Moi pas savoir", [
				{"qui": I, "mine": "doute", "t": "Moi pas savoir.", "face": "doute"},
				{"qui": O, "mine": "poli", "t": "Moi non plus. Ça fait deux cent quinze jours, et je ne sais toujours pas.", "face": "doute"},
				{"qui": I, "mine": "poli", "t": "Pas savoir à deux, moins lourd.", "face": "surpris"}]],
		]},
		{"qui": I, "mine": "fier", "t": "Maintenant, toi avoir Ibrek. Ibrek très gros.", "face": "surpris", "son": "pret"},
		{"qui": O, "mine": "pleure", "t": "[shake rate=14 level=9]NE DIS PAS DES CHOSES COMME ÇA, J'AI DE LA BUÉE DANS LES LUNETTES ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": O, "mine": "poli", "t": "Je fouille ici tous les jours, au cas où ils jetteraient un indice. Et en deux cent douze jours, je n'ai trouvé que toi.", "face": "doute"},
		{"qui": I, "mine": "doute", "t": "Et si pépé… plus là du tout ?", "face": "mort"},
		{"qui": O, "mine": "mort", "t": "Je ne me pose jamais cette question.", "face": "doute"},
		{"qui": O, "mine": "doute", "t": "… Si. Tous les soirs. Et le matin, je remets mes bottes.", "face": "pleure"},
		{"qui": I, "mine": "pense", "t": "Moi, peut-être indice ?", "gros": "cerveau", "face": "malin"},
		{"qui": O, "mine": "doute", "t": "Peut-être. Ceux qui ont pris pépé t'ont vidé la tête. Il y a forcément un lien. Ou alors, j'ai très envie qu'il y en ait un.", "face": "surpris"},
		{"qui": I, "mine": "surpris", "t": "Pépé dans ma tête ?", "face": "mort"},
		{"qui": O, "mine": "fier", "t": "Non. Ça, pour une fois, j'en suis certaine.", "face": "doute"},
		{"qui": O, "mine": "nerveux", "t": "Il est petit, il a une grosse moustache, et des miettes dedans. Si tu le vois, tu ne le casses PAS.", "face": "vide"},
		{"choix": [
			["Retrouver pépé", [
				{"qui": I, "mine": "hurle", "t": "[shake rate=24 level=12]MOI RETROUVER PÉPÉ ![/shake]", "gros": "vitesse", "son": "boum"}]],
			["Demander pour les miettes", [
				{"qui": I, "mine": "surpris", "t": "Des miettes de quoi ?", "face": "poli"},
				{"qui": O, "mine": "poli", "t": "De chouquette. Toujours.", "face": "extase"},
				{"qui": I, "mine": "hurle", "t": "[shake rate=24 level=12]RENDEZ PÉPÉ CHOUQUETTE ![/shake]", "gros": "vitesse", "son": "boum"}]],
			["Promettre", [
				{"qui": I, "mine": "doute", "t": "Moi promettre. Moi pas savoir comment faire. Mais moi promettre.", "face": "surpris"},
				{"qui": O, "mine": "content", "t": "… Je ne sais pas comment faire non plus. Tope là.", "face": "fier"}]],
		]},
		{"qui": O, "mine": "extase", "t": "Alors en route ! Au bout du chemin, il y a le hameau de mamie Josette. Elle voit passer tout le monde. Si quelqu'un a remarqué une moustache, c'est elle.", "face": "content"},
		{"qui": O, "mine": "doute", "t": "Enfin, j'espère. La dernière fois, elle m'a appelée Bernard.", "face": "vide"},
		{"qui": I, "mine": "doute", "t": "Et si elle pas savoir ?", "face": "doute"},
		{"qui": O, "mine": "poli", "t": "Alors on demandera plus loin. C'est tout ce que j'ai, comme plan.", "face": "content"},
		{"qui": I, "mine": "extase", "t": "Moi adorer le plan.", "face": "surpris"},
		{"qui": O, "mine": "poli", "t": "J'emporte la montre. Quand on ramènera pépé, c'est lui qui la remontera.", "face": "content", "son": "tic"},
	],
	"josette_raconte": [
		{"qui": J, "mine": "content", "t": "Tiens, des visiteurs ! Et en couleur, avec ça. Approchez, approchez.", "face": "content"},
		{"qui": J, "mine": "fier", "t": "Josette, mairesse du village. Je vends aussi des palmes. Vous tombez mal, mes pauvres.", "face": "surpris"},
		{"qui": I, "mine": "surpris", "t": "C'est quoi, les maisons grises ?", "face": "mort"},
		{"qui": J, "mine": "mort", "t": "Les baraques de Norma. Le mois dernier, elles n'étaient pas là.", "face": "vide"},
		{"qui": O, "mine": "nerveux", "t": "Qu'est-ce qui s'est passé ici ?", "face": "pense"},
		{"qui": J, "mine": "poli", "t": "C'est une longue histoire. Assieds-toi, mon grand. Pas sur les œufs.", "face": "beat", "effet": "SPLOTCH !", "son": "croc"},
		{"qui": J, "mine": "pense", "t": "… Bon. Avant, on était bien, ici. Tellement tranquilles que je m'en plaignais.", "face": "poli"},
	],
	"histoire_arrivee": [
		{"qui": J, "mine": "mort", "t": "Voilà. Depuis, on paie, et on regarde ses chaussures.", "face": "colere"},
		{"qui": I, "mine": "colere", "t": "Eux, pas des gentils.", "face": "mort"},
		{"qui": O, "mine": "colere", "t": "Non. Ce sont les mêmes que pour pépé. Un matin, un camion gris, et personne n'a rien pu dire.", "face": "colere"},
		{"qui": O, "mine": "poli", "t": "Madame Josette, vous n'auriez pas vu passer un vieux monsieur, avec des outils d'horloger ?", "face": "vide"},
		{"qui": J, "mine": "pense", "t": "Un horloger… Non, ma petite. Mais tout ce qu'ils emportent part vers le nord.", "face": "surpris"},
		{"qui": O, "mine": "colere", "t": "Alors on ira au nord. Mais pas avant d'avoir rangé un peu, ici.", "face": "content"},
		{"qui": I, "mine": "surpris", "t": "Moi casser les soldats ? Eux automates. Moi aussi, automate.", "face": "pense"},
		{"qui": O, "mine": "malin", "t": "J'en ai ouvert onze. Vides. Tu tapes, ils font gling. Toi, tu fais toc.", "effet": "TOC !", "son": "sol", "face": "surpris"},
		{"qui": I, "mine": "extase", "t": "[wave amp=30 freq=4]Donc je peux ?[/wave]", "gros": "extase", "son": "ting"},
	],

	"histoire_planche": [
		{"qui": J, "mine": "poli", "t": "Un vieux monsieur, avec une moustache pleine de miettes ? Attends voir… Oui ! À l'arrière d'un camion gris.", "face": "surpris"},
		{"qui": O, "mine": "extase", "t": "[b]PÉPÉ ![/b] Il allait où ?", "gros": "extase", "face": "poli", "son": "pret"},
		{"qui": J, "mine": "doute", "t": "Par là. Ou par là-bas ? C'est que j'avais mes lunettes de tricot…", "face": "nerveux"},
		{"qui": J, "mine": "poli", "t": "Non, par là. Vers le village d'après. De la moustache, je suis sûre. Du reste, aux trois quarts.", "face": "doute"},
		{"qui": O, "mine": "doute", "t": "Trois quarts… C'est plus que tout ce que j'ai eu en deux cent quinze jours. On y va.", "face": "content"},
		{"qui": J, "mine": "nerveux", "t": "Mais c'est loin, ma petite. À pied, vous y serez pour Noël.", "face": "vide"},
		{"qui": I, "mine": "content", "t": "C'est bien, Noël.", "face": "mort"},
		{"qui": O, "mine": "malin", "t": "Ibrek, tu te souviens de la porte sur laquelle je t'ai traîné ?", "face": "vide"},
		{"qui": I, "mine": "vide", "t": "Non. Moi dormir.", "face": "fier"},
		{"qui": O, "mine": "fier", "t": "J'y ai vissé deux réacteurs.", "face": "machoire", "son": "vent"},
		{"qui": I, "mine": "extase", "t": "[wave amp=30 freq=4]UNE PORTE QUI VOLE ?![/wave]", "gros": "extase", "son": "ting"},
		{"qui": O, "mine": "doute", "t": "Une [b]planche volante[/b]. Normalement, elle glisse. Normalement, elle freine. Je ne l'ai pas essayée. Alors doucement près des murs, d'accord ?", "face": "beat"},
		{"qui": I, "mine": "surpris", "t": "Quels murs ?", "face": "mort", "effet": "CRAC !", "son": "casse"},
	],
	# --- Première mission : « Rendez-nous Chouquette » (voir mission.gd) ---
	"mission_debut": [
		{"qui": J, "mine": "panique", "t": "Et surtout, ils ont [b]Chouquette[/b], mon grand ! Dans un carton ! Ils l'ont emportée en RIANT !", "son": "alarme", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]ILS ONT PRIS UNE CHOUQUETTE ?![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": J, "mine": "mort", "t": "Mon chaton. Elle s'appelle Chouquette.", "face": "pense"},
		{"qui": I, "mine": "hurle", "t": "[shake rate=22 level=11]ILS ONT PRIS UN CHATON À LA CRÈME ?![/shake]", "gros": "vitesse", "son": "boum"},
		{"qui": P, "mine": "poli", "t": "Les ronrons font baisser le rendement. Direction la fourrière. Sans visite, sans gamelle.", "face": "colere", "son": "pret"},
		{"qui": J, "mine": "colere", "t": "Sans GAMELLE ?! Je vais t'en donner, du rendement !", "face": "content"},
		{"qui": O, "mine": "nerveux", "t": "Ibrek, casse tout ce qui est à NORMA. Ce qui est en couleur, c'est au village. Tu vois la différence ?", "face": "vide"},
		{"qui": I, "mine": "fier", "t": "Gris : bing. Couleur : pas bing.", "face": "extase"},
		{"qui": O, "mine": "extase", "t": "C'est… exactement ça. Je note la date.", "face": "beat"},
		{"qui": I, "mine": "doute", "t": "Et si gris clair ?", "face": "vide"},
		{"qui": O, "mine": "doute", "t": "… Bonne question. Dans le doute, tu ne casses pas.", "face": "pense"},
	],
	"mission_baraques": [
		{"qui": P, "mine": "machoire", "t": "Mes baraques ! Elles étaient neuves ! Elles étaient [b]GRISES[/b] !", "face": "fier", "son": "alarme"},
		{"qui": I, "mine": "malin", "t": "Maintenant elles sont plates.", "face": "colere"},
		{"qui": P, "mine": "malin", "t": "Très bien. Tout sera facturé. Au bloc près.", "face": "vide", "gros": "norma"},
		{"qui": I, "mine": "vide", "t": "C'est quoi, facturé ?", "face": "surpris"},
		{"qui": P, "mine": "colere", "t": "[shake rate=18 level=7]VOUS ALLEZ VOIR ![/shake]", "gros": "vitesse", "son": "boum"},
	],
	"mission_agences": [
		{"qui": O, "mine": "malin", "t": "Ils notent tout, chez NORMA. L'adresse de Chouquette doit être dans une de leurs agences, au village. Enfin, moi, je l'aurais mise là.", "face": "vide"},
		{"qui": I, "mine": "fier", "t": "Moi savoir ouvrir un tiroir !", "face": "nerveux"},
		{"qui": O, "mine": "mort", "t": "Tu vas ouvrir le bâtiment entier, c'est ça ?", "face": "beat"},
		{"qui": I, "mine": "content", "t": "Tiroir dedans.", "face": "mort"},
	],
	"mission_fourriere": [
		{"qui": O, "mine": "pense", "t": "Bon de livraison : « 1 chaton, orange, à ranger tout en haut ».", "face": "vide"},
		{"qui": O, "mine": "machoire", "t": "Ils viennent de poser une fourrière à la sortie du hameau ! En quatre secondes !", "face": "surpris", "son": "boum"},
		{"qui": O, "mine": "panique", "t": "Et Chouquette est sur le toit !", "face": "panique", "son": "miaou"},
		{"qui": J, "mine": "nerveux", "t": "Va la chercher par l'escalier, mon grand.", "face": "pense"},
		{"choix": [
			["Prendre l'escalier", [
				{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Es… ca… lier…[/shake]", "gros": "cerveau", "son": "aspire"},
				{"qui": I, "mine": "content", "t": "Trop de marches. Moi descendre le toit.", "face": "mort"}]],
			["Casser l'escalier", [
				{"qui": I, "mine": "fier", "t": "Plus d'escalier, plus de problème !", "face": "machoire"}]],
			["Demander au chaton", [
				{"qui": I, "mine": "poli", "t": "Madame Chouquette ? On peut casser ?", "face": "vide"},
				{"qui": I, "mine": "extase", "t": "Elle a dit miaou. Miaou, ça veut dire oui.", "gros": "extase", "son": "miaou"}]],
		]},
		{"qui": J, "mine": "extase", "t": "Elle retombe toujours sur ses pattes. Et elle a son ombrelle.", "face": "beat"},
		{"qui": J, "mine": "doute", "t": "Enfin… D'habitude, elle tombe d'une chaise.", "face": "nerveux"},
	],
	"mission_boss": [
		{"qui": J, "mine": "machoire", "t": "[shake rate=22 level=9]IL A ASPIRÉ CHOUQUETTE ![/shake]", "gros": "horreur", "son": "alarme"},
		{"qui": P, "mine": "extase", "t": "Il est beau, mon [b]Tamanorme[/b] ! Et les chatons ne bouchent même pas le filtre.", "face": "colere"},
		{"qui": O, "mine": "nerveux", "t": "Elle est dans la cuve, sur son dos. Démonte-le pièce par pièce ! Je ne sais pas laquelle d'abord. Celle qui t'énerve le plus !", "face": "pense"},
		{"qui": J, "mine": "malin", "t": "Tiens, la masse de mon Marcel. Il s'en servait pour les noix.", "face": "extase", "son": "pret"},
		{"qui": I, "mine": "hurle", "t": "[shake rate=24 level=12]RENDS LA CHOUQUETTE, ASPIRATEUR ![/shake]", "gros": "vitesse", "son": "boum"},
	],
	"mission_sauvee": [
		{"qui": P, "mine": "fond", "t": "Mon Tamanorme… Il était encore sous garantie…", "face": "content", "gros": "horreur"},
		{"qui": I, "mine": "beat", "t": "Chouquette monter sur moi. Chouquette ronronner. Moi ronronner aussi.", "face": "mort", "son": "miaou"},
		{"qui": O, "mine": "content", "t": "Ramène-la à Josette. En marchant. Sans rien casser.", "face": "beat"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Sans… rien…[/shake]", "gros": "cerveau", "son": "aspire"},
	],
	"mission_fin": [
		{"qui": J, "mine": "pleure", "t": "MA CHOUQUETTE ! Oh, elle sent le carton !", "gros": "larmes", "son": "miaou"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]MOI AUSSI J'AIME LE CARTON ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": J, "mine": "malin", "t": "Tiens, mon grand. Une vraie chouquette, pour la peine.", "face": "extase"},
		{"qui": P, "mine": "poli", "t": "Hum. Avant le goûter… votre [b]facture[/b].", "face": "surpris", "son": "pret"},
		{"qui": I, "mine": "extase", "t": "Une lettre ! Pour moi !", "face": "machoire", "gros": "extase", "son": "ting"},
	],
	# --- Chutt, le village qui chuchote (voir chutt.gd) ---
	"chutt_debut": [
		{"qui": I, "mine": "hurle", "t": "[shake rate=22 level=11]BONJOUR LE VILLAGE ![/shake]", "gros": "vitesse", "son": "boum"},
		{"qui": PH, "mine": "panique", "t": "[i]Sur son ardoise :[/i] CHUT !!!", "gros": "horreur", "son": "voix_philomene"},
		{"qui": I, "mine": "surpris", "t": "Pourquoi le panneau crie ?", "face": "panique"},
		{"qui": PH, "mine": "nerveux", "t": "[i]Sur son ardoise :[/i] Sous la butte dort le [b]Dormeur[/b]. Au moindre bruit, il se réveille et mange une couleur.", "face": "vide"},
		{"qui": PH, "mine": "pleure", "t": "[i]Sur son ardoise :[/i] Il a mangé tout le rouge. Nos toits. Nos fraises. Mes joues.", "gros": "larmes", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]PAS LES FRAI…[/shake]", "face": "panique", "son": "foule"},
		{"qui": O, "mine": "nerveux", "t": "Tout bas, Ibrek ! Écoute-moi. Ces cornets gris, sur les poteaux, ça sent NORMA à plein nez.", "face": "pense"},
		{"qui": O, "mine": "malin", "t": "J'ai emballé ta masse dans un [b]oreiller[/b]. Sur le papier, ça marche. Tape doucement. Ou tape fort, mais [b]pendant la cloche[/b] : elle couvre tout.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Casser… sans… bruit…[/shake]", "gros": "cerveau", "son": "aspire"},
		{"qui": I, "mine": "poli", "t": "(boum.)", "face": "mort"},
	],
	"chutt_horloge": [
		{"qui": PH, "mine": "content", "t": "[i]Sur son ardoise :[/i] Tu casses très joliment, pour un homme de ta taille.", "face": "beat"},
		{"qui": PH, "mine": "poli", "t": "[i]Sur son ardoise :[/i] Écoute. C'est la seule horloge qui a le droit de faire du bruit. Un vieil horloger l'a réparée en passant.", "face": "vide"},
		{"qui": O, "mine": "surpris", "t": "Un horloger ? Avec une moustache, et des miettes dans la moustache ? C'est [b]pépé[/b] !", "face": "vide", "son": "pret"},
		{"qui": I, "mine": "vide", "t": "Tic. Tac. Tic. Tac.", "face": "pense", "son": "clic"},
		{"qui": O, "mine": "pense", "t": "C'est drôle. L'horloge et toi, vous faites tic-tac en même temps. Pile en même temps.", "face": "vide"},
		{"qui": O, "mine": "doute", "t": "Ça doit être un écho. … Ça fait ça, un écho ?", "face": "beat"},
		{"qui": I, "mine": "beat", "t": "Moi aimer bien cette horloge. Moi savoir pas pourquoi.", "gros": "rayons"},
		{"qui": PH, "mine": "nerveux", "t": "[i]Sur son ardoise :[/i] Il est reparti vers la butte. Personne ne va à la butte.", "face": "fier"},
	],
	"chutt_colline": [
		{"qui": I, "mine": "machoire", "t": "C'est… une oreille.", "face": "machoire"},
		{"qui": O, "mine": "machoire", "t": "[shake rate=18 level=7]Il n'y a jamais eu de monstre ![/shake] C'est une machine de NORMA !", "gros": "norma", "son": "alarme"},
		{"qui": O, "mine": "colere", "t": "Elle punit ceux qui crient. Comme ça, personne ne peut appeler les voisins à l'aide.", "face": "colere"},
		{"qui": O, "mine": "doute", "t": "Et moi, j'y ai cru, à leur monstre. J'ai chuchoté comme tout le monde.", "face": "surpris"},
		{"qui": I, "mine": "colere", "t": "Mamie pas chanter vingt ans… à cause d'une oreille ?", "gros": "vitesse"},
		{"choix": [
			["Arracher l'oreiller", [
				{"qui": I, "mine": "fier", "t": "Dodo fini.", "face": "extase", "effet": "SCRATCH !", "son": "arrache"}]],
			["Lui dire un secret", [
				{"qui": I, "mine": "malin", "t": "Pssst. Oreille. Approche.", "face": "vide"},
				{"qui": I, "mine": "hurle", "t": "[shake rate=26 level=14]BONJOUUUUUR ![/shake]", "gros": "vitesse", "son": "tarzan"}]],
		]},
		{"qui": O, "mine": "extase", "t": "Cette fois, fais tout le bruit que tu veux. [b]Plus il y a de vacarme, plus elle devient sourde ![/b]", "face": "hurle"},
	],
	"chutt_portrait": [
		{"qui": O, "mine": "extase", "t": "Par terre, l'oreille ! Il ne reste que ce panneau, là. C'est qui, ce monsieur sans visage ?", "face": "fier"},
		{"qui": PH, "mine": "degout", "t": "[i]Sur son ardoise :[/i] Il était là avant l'oreille. En dessous, c'est écrit « N. Norma ».", "face": "vide"},
		{"qui": I, "mine": "fier", "t": "Moi casser. Facile. Lui pas bouger.", "face": "poli"},
	],
	"chutt_fin": [
		{"qui": PH, "mine": "nerveux", "t": "[i]Sur son ardoise :[/i] C'est fini ? On a le droit ?", "face": "content"},
		{"qui": I, "mine": "poli", "t": "Vas-y, mamie. Fort.", "face": "nerveux"},
		{"qui": D, "mine": "hurle", "t": "[shake rate=24 level=12]LAAAAAAAAAAAAAAAAA ![/shake]", "gros": "extase", "effet": "LAAAA !", "son": "chant"},
		{"qui": O, "mine": "mort", "t": "C'est… complètement faux.", "face": "pleure"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]C'EST LE PLUS BEAU BRUIT DU MONDE ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": D, "mine": "extase", "t": "MERCI MON GRAND ! TU RESTES MANGER ?! IL Y A DES [b]FRAISES[/b] !", "face": "extase"},
		{"qui": I, "mine": "surpris", "t": "Pourquoi elle crie ?", "face": "extase"},
		{"qui": O, "mine": "mort", "t": "Vingt ans de retard, Ibrek. Ils ont vingt ans de retard.", "face": "beat"},
	],
}


## Une scène, prête à être jouée. Dans l'histoire, ils se connaissent déjà en arrivant au hameau : on passe les présentations.
static func scene(nom: String) -> Array:
	var l: Array = SCENES[nom].duplicate()
	if nom == "histoire_arrivee":
		var la := 0
		while not String(SCENES.arrivee[la].get("t", "")).begins_with("Écoute-moi bien"):
			la += 1
		l.append_array(SCENES.arrivee.slice(la))
	return l
