class_name Repliques
extends RefCounted
## Les textes des dialogues. Une réplique :
##   qui, mine, t (texte, BBCode permis), face (mine de celui qui écoute), gros (décor de Mines.DECORS : gros plan),
##   effet (onomatopée géante), son. Un choix : {"choix": [[texte du bouton, [répliques]], …]}.

const I := "ibrek"
const O := "odile"
const P := "plinthe"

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
}
