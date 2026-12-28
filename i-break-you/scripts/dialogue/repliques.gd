class_name Repliques
extends RefCounted
## Les textes des dialogues. Une réplique :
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
		{"qui": O, "mine": "nerveux", "t": "Pas bouger ! Depuis que je t'ai ramassé au bord du chemin, sans un souvenir, on a UNE règle.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]On… casse… pas… les… gentils…[/shake]", "gros": "cerveau"},
		{"qui": I, "mine": "surpris", "t": "Eux, c'est des gentils ?", "face": "mort"},
		{"qui": O, "mine": "colere", "t": "Ils ont volé un chaton, écrasé une voiture et fait payer un loyer à une mamie. Pour SA maison.", "face": "machoire"},
		{"qui": O, "mine": "malin", "t": "Et leurs soldats, c'est des automates vides. Rien dedans, même pas mal. Alors ceux-là… tu peux.", "face": "surpris"},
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
		{"qui": P, "mine": "fier", "t": "Toute réclamation doit être déposée en six exemplaires. Alors ?", "face": "colere"},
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
		{"qui": O, "mine": "nerveux", "t": "Je reste ici, à l'abri. Commence par les caisses. Et ne touche PAS à ton oreillette.", "face": "beat"},
		{"qui": I, "mine": "surpris", "t": "Quelle oreillette ?", "face": "mort", "effet": "CRAC !", "son": "casse"},
	],
	# --- Première mission : « Rendez-nous Chouquette » (voir mission.gd) ---
	"mission_debut": [
		{"qui": J, "mine": "panique", "t": "Mon grand ! Ils ont pris [b]Chouquette[/b] ! Dans un carton ! En RIANT !", "son": "alarme", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]ILS ONT PRIS UNE CHOUQUETTE ?![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": J, "mine": "mort", "t": "Mon chaton. Elle s'appelle Chouquette.", "face": "pense"},
		{"qui": I, "mine": "hurle", "t": "[shake rate=22 level=11]ILS ONT PRIS UN CHATON À LA CRÈME ?![/shake]", "gros": "vitesse", "son": "boum"},
		{"qui": P, "mine": "poli", "t": "Les ronrons font baisser le rendement. Direction la fourrière. Sans visite, sans gamelle.", "face": "colere", "son": "pret"},
		{"qui": J, "mine": "colere", "t": "Sans GAMELLE ?! Je vais t'en donner, du rendement !", "face": "content"},
		{"qui": O, "mine": "nerveux", "t": "Ibrek, casse tout ce qui est à NORMA. Ce qui est en couleur, c'est au village. Tu vois la différence ?", "face": "vide"},
		{"qui": I, "mine": "fier", "t": "Gris : bing. Couleur : pas bing.", "face": "extase"},
		{"qui": O, "mine": "extase", "t": "C'est… exactement ça. Je note la date.", "face": "beat"},
	],
	"mission_baraques": [
		{"qui": P, "mine": "machoire", "t": "Mes baraques ! Elles étaient neuves ! Elles étaient [b]GRISES[/b] !", "face": "fier", "son": "alarme"},
		{"qui": I, "mine": "malin", "t": "Maintenant elles sont plates.", "face": "colere"},
		{"qui": P, "mine": "malin", "t": "Très bien. Tout sera facturé. Au bloc près.", "face": "vide", "gros": "norma"},
		{"qui": I, "mine": "vide", "t": "C'est quoi, facturé ?", "face": "surpris"},
		{"qui": P, "mine": "colere", "t": "[shake rate=18 level=7]VOUS ALLEZ VOIR ![/shake]", "gros": "vitesse", "son": "boum"},
	],
	"mission_agences": [
		{"qui": O, "mine": "malin", "t": "Ils notent tout, chez NORMA. L'adresse de Chouquette est dans une de leurs agences, au village.", "face": "vide"},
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
	],
	"mission_boss": [
		{"qui": J, "mine": "machoire", "t": "[shake rate=22 level=9]IL A ASPIRÉ CHOUQUETTE ![/shake]", "gros": "horreur", "son": "alarme"},
		{"qui": P, "mine": "extase", "t": "Il est beau, mon [b]Tamanorme[/b] ! Et les chatons ne bouchent même pas le filtre.", "face": "colere"},
		{"qui": O, "mine": "nerveux", "t": "Elle est dans la cuve, sur son dos. Démonte-le pièce par pièce !", "face": "pense"},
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
		{"qui": PH, "mine": "pleure", "t": "[i]Sur son ardoise :[/i] Il a déjà mangé tout le rouge. Nos toits. Nos fraises. Mes joues.", "gros": "larmes", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]PAS LES FRAI…[/shake]", "face": "panique", "son": "foule"},
		{"qui": O, "mine": "nerveux", "t": "Tout bas, Ibrek ! Écoute-moi. Ces cornets gris, sur les poteaux, ça sent NORMA à plein nez.", "face": "pense"},
		{"qui": O, "mine": "malin", "t": "J'ai emballé ta masse dans un [b]oreiller[/b]. Tape doucement. Ou tape fort, mais [b]pendant la cloche[/b] : elle couvre tout.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Casser… sans… bruit…[/shake]", "gros": "cerveau", "son": "aspire"},
		{"qui": I, "mine": "poli", "t": "(boum.)", "face": "mort"},
	],
	"chutt_horloge": [
		{"qui": PH, "mine": "content", "t": "[i]Sur son ardoise :[/i] Tu casses très joliment, pour un homme de ta taille.", "face": "beat"},
		{"qui": PH, "mine": "poli", "t": "[i]Sur son ardoise :[/i] Écoute. C'est la seule horloge qui a le droit de faire du bruit. Un vieil horloger l'a réparée en passant.", "face": "vide"},
		{"qui": O, "mine": "surpris", "t": "Un horloger ? Avec une moustache, et des miettes dans la moustache ? C'est [b]pépé[/b] !", "face": "vide", "son": "pret"},
		{"qui": I, "mine": "vide", "t": "Tic. Tac. Tic. Tac.", "face": "pense", "son": "clic"},
		{"qui": O, "mine": "pense", "t": "C'est drôle. L'horloge et toi, vous faites tic-tac en même temps. Pile en même temps.", "face": "vide"},
		{"qui": O, "mine": "poli", "t": "Ça doit être un écho.", "face": "beat"},
		{"qui": I, "mine": "beat", "t": "Moi aimer bien cette horloge. Moi savoir pas pourquoi.", "gros": "rayons"},
		{"qui": PH, "mine": "nerveux", "t": "[i]Sur son ardoise :[/i] Il est reparti vers la butte. Personne ne va à la butte.", "face": "fier"},
	],
	"chutt_colline": [
		{"qui": I, "mine": "machoire", "t": "C'est… une oreille.", "face": "machoire"},
		{"qui": O, "mine": "machoire", "t": "[shake rate=18 level=7]Il n'y a jamais eu de monstre ![/shake] C'est une machine de NORMA !", "gros": "norma", "son": "alarme"},
		{"qui": O, "mine": "colere", "t": "Elle punit ceux qui crient. Comme ça, personne ne peut appeler les voisins à l'aide.", "face": "colere"},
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
