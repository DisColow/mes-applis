class_name Repliques
extends RefCounted
## Les textes des dialogues. Une réplique :
##   qui, mine, t (texte, BBCode permis), face (mine de celui qui écoute), gros (décor de Mines.DECORS : gros plan),
##   effet (onomatopée géante), son. Un choix : {"choix": [[texte du bouton, [répliques]], …]}.

const I := "ibrek"
const O := "odile"
const P := "plinthe"
const J := "josette"

const SCENES := {
	"intro": [
		{"qui": O, "mine": "nerveux", "t": "Allô ? Ici Odile. Si tu m'entends, tapote [b]doucement[/b] ton oreillette.", "face": "vide"},
		{"qui": I, "mine": "pense", "t": "[shake rate=16 level=7]Dou… ce… ment…[/shake]", "gros": "cerveau"},
		{"qui": I, "mine": "beat", "t": "C'est fait !", "effet": "CRAC !", "son": "casse", "face": "machoire"},
		{"qui": O, "mine": "mort", "t": "Tu l'as cassée. J'en avais prévu quarante. Il en reste trois.", "face": "fier"},
		{"qui": O, "mine": "poli", "t": "Bon. Comment tu t'appelles ?", "face": "pense"},
		{"qui": I, "mine": "fier", "t": "IBREK !", "face": "poli"},
		{"qui": O, "mine": "poli", "t": "Ibrek comment ?", "face": "fier"},
		{"qui": I, "mine": "malin", "t": "Ibrek [wave amp=24 freq=5]Iou[/wave].", "gros": "rayons", "son": "ting"},
		{"qui": O, "mine": "mort", "t": "… C'est une menace ?", "face": "content"},
		{"qui": I, "mine": "content", "t": "C'est breton.", "face": "vide"},
		{"qui": O, "mine": "panique", "t": "Écoute-moi bien ! NORMA veut remplacer TOUT le village par des bâtiments gris !", "face": "vide"},
		{"qui": I, "mine": "surpris", "t": "Même la boulangerie ?", "face": "nerveux"},
		{"qui": O, "mine": "hurle", "t": "[shake rate=22 level=9]SURTOUT la boulangerie ![/shake]", "gros": "vitesse", "son": "alarme"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]LES CHOUQUEEEETTES ![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": P, "mine": "poli", "t": "Bonjour. Plinthe, directeur régional de NORMA. Vos larmes dépassent le volume autorisé.", "face": "machoire", "son": "pret"},
		{"qui": P, "mine": "degout", "t": "Ce hameau contient onze couleurs. Le règlement en prévoit une.", "face": "degout"},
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
		{"qui": O, "mine": "nerveux", "t": "Commence par les caisses. Et ne touche PAS à ton oreillette.", "face": "beat"},
		{"qui": I, "mine": "surpris", "t": "Quelle oreillette ?", "face": "mort", "effet": "CRAC !", "son": "casse"},
	],
	# --- Première mission : « Rendez-nous Chouquette » (voir mission.gd) ---
	"mission_debut": [
		{"qui": J, "mine": "panique", "t": "Mon grand ! NORMA a embarqué [b]Chouquette[/b] !", "son": "alarme", "face": "surpris"},
		{"qui": I, "mine": "pleure", "t": "[shake rate=14 level=9]ILS ONT PRIS UNE CHOUQUETTE ?![/shake]", "gros": "larmes", "son": "foule"},
		{"qui": J, "mine": "mort", "t": "Mon chaton. Elle s'appelle Chouquette.", "face": "pense"},
		{"qui": I, "mine": "hurle", "t": "[shake rate=22 level=11]ILS ONT PRIS UN CHATON À LA CRÈME ?![/shake]", "gros": "vitesse", "son": "boum"},
		{"qui": P, "mine": "poli", "t": "Animal non conforme. Trop orange, trop doux. Le règlement prévoit gris et rêche.", "face": "colere", "son": "pret"},
		{"qui": J, "mine": "colere", "t": "Rêche ? Je vais t'en donner, du rêche !", "face": "content"},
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
		{"qui": P, "mine": "extase", "t": "Je vous présente le [b]Tamanorme[/b]. Quatorze tonnes. Il aspire même les regrets.", "face": "colere"},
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
}
