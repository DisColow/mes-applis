class_name Facture
extends RefCounted
## La note que NORMA envoie après une mission : tout ce que le héros a cassé, au bloc près. Plus elle est
## salée, plus c'est un record. Ce qui était au village est compté à part, et retiré du total.

## Libellé, puis prix à l'unité. L'ordre est celui de la facture.
const PRIX := {
	"tamanorme": ["Tamanorme, hors garantie", 38000],
	"piece": ["Pièce de Tamanorme, arrachée", 4800],
	"char": ["Char à ressort, remontage compris", 9500],
	"mitrailleur": ["Automate costaud, en miettes", 850],
	"roquettiste": ["Automate à roquettes, en miettes", 620],
	"employe": ["Automate de série, en miettes", 340],
	"oreille": ["Oreille géante, modèle unique", 42000],
	"cornet": ["Cornet acoustique, écoute comprise", 3200],
	"etage": ["Étage de ville, livré à plat", 250000],
	"fada": ["Bloc de fadamantium, impossible", 1500],
	"acier": ["Bloc d'acier incassable, cassé", 900],
	"beton": ["Bloc de béton triste", 320],
	"brique": ["Brique grise, posée droit", 180],
	"bois": ["Planche peinte en gris", 95],
	"vitre": ["Vitre, vue sur parking", 75],
	"caisse": ["Caisse, contenu confidentiel", 110],
	"pompe": ["Pompe à essence, plein compris", 380],
	"quille_geante": ["Quille géante, partie en orbite", 240],
	"explosif": ["Caisse rouge « Ne pas taper »", 260],
	"abri": ["Abri réglementaire", 400],
	"panneau": ["Panneau « Merci de ne rien casser »", 150],
	"vehicule": ["Véhicule de service, plié", 2400],
	"mobilier": ["Mobilier urbain", 130],
	"sieste": ["Panne de ressort en pleine rue", 15],
	"dossier": ["Frais d'impression de cette facture", 12],
}
const FAMILLES := {"barriere": "abri", "sacs": "abri", "benne": "abri", "interdit": "panneau", "danger": "panneau", "agglo": "panneau",
	"direction": "panneau", "citadine": "vehicule", "tacot": "vehicule", "fourgon": "vehicule", "pompiers": "vehicule", "grillage": "mobilier", "cloture": "mobilier", "botte": "mobilier", "lampadaire": "mobilier",
	"bureau": "mobilier", "photocopieuse": "mobilier", "etagere": "mobilier", "toile": "mobilier", "bancgris": "mobilier", "bocaux": "mobilier", "arbregris": "mobilier"}
const VILLAGE := ["acier", "beton", "brique", "bois", "vitre", "vehicule", "mobilier"]  ## Au même prix, mais en moins.
const RANGS := [[0, "Client décevant"], [25000, "Client maladroit"], [60000, "Client prometteur"], [75000, "Client ruineux"], [90000, "Fléau agréé NORMA"], [120000, "Catastrophe avec carte de fidélité"]]

var mission := ""
var lignes: Array[Dictionary] = []  ## {nom, combien, prix, total}
var degats := 0
var ardoise := 0  ## Ce qu'il a cassé au village.
var total := 0
var record := 0  ## Le record d'avant.
var nouveau := false


func _init(m: Monde, nom: String) -> void:
	mission = nom
	var n := _regroupe(m.casse.totaux[Casse.Camp.NORMA])
	if not (m is VilleGrise or m is VillageChutt):  # Là-bas, la machine n'est pas de la partie.
		n.piece = m.machine.parties.size() - m.machine.restantes()
		n.tamanorme = int(m.machine.vaincue)
	n.sieste = m.siestes
	n.dossier = 1
	for k: String in PRIX:
		if int(n.get(k, 0)) > 0:
			lignes.append({"nom": PRIX[k][0], "combien": n[k], "prix": PRIX[k][1], "total": n[k] * int(PRIX[k][1])})
			degats += lignes[-1].total
	var v := _regroupe(m.casse.totaux[Casse.Camp.VILLAGE])
	for k: String in VILLAGE:
		ardoise += int(v.get(k, 0)) * int(PRIX[k][1])
	total = maxi(0, degats - ardoise)
	record = int(Jeu.factures.get(mission, 0))
	nouveau = total > record
	if nouveau:
		Jeu.factures[mission] = total
		Jeu.enregistre()


## Ce que vaut une casse, sans frais de dossier.
static func valeur(totaux: Dictionary) -> int:
	var n := _regroupe(totaux)
	var v := 0
	for k: String in n:
		if PRIX.has(k):
			v += int(n[k]) * int(PRIX[k][1])
	return v


static func _regroupe(l: Dictionary) -> Dictionary:
	var r := {}
	for k: String in l:
		var f: String = FAMILLES.get(k, k)
		r[f] = int(r.get(f, 0)) + int(l[k])
	return r


func rang() -> String:
	var r := ""
	for x: Array in RANGS:
		if total >= int(x[0]) or r == "":
			r = x[1]
	return r


## 48320 -> « 48 320 € ».
static func euros(n: int) -> String:
	var t := str(absi(n))
	var r := ""
	while t.length() > 3:
		r = " " + t.right(3) + r
		t = t.left(-3)
	return ("- " if n < 0 else "") + t + r + " €"
