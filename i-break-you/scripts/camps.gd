class_name Camps
extends Node3D
## Les camps de NORMA, un par contrée de la Grande Plaine. Chacun a volé la couleur autour de lui et fait partir les habitants.
## Quand tout y est cassé, la couleur revient, puis les gens. Un camp libéré est un point de reprise.

signal libere(camp: Camp)

const PLAT := 11.0  ## Au-delà de la clôture, le sol reste plat sur cette distance : les maisons y poussent.
const GRIS := 14.0  ## Et la couleur manque jusque-là.
const VUE := 210.0  ## Plus loin, on ne dessine que la pompe et le nuage, ou l'arc-en-ciel.

## Du plus proche au plus loin de l'entrée, et du plus facile au plus dur. cap : côté de l'entrée, en degrés (0 = sud, 90 = est).
## tour : une tour sur pilotis (voir Metiers), à cette distance derrière la pompe ; dégâts d'un colis ; soldats lâchés en cours de route.
const LIEUX := [
	{"nom": "LE GUICHET DES LOYERS", "niveau": 5, "sous": "Ici, même l'herbe paie un loyer", "centre": Vector2(189, -29), "rayon": 17.0, "cap": -70.0,
		"mat": Batiment.Mat.BOIS, "blocs": [4, 4, 2], "nombre": 3, "pompe": 18.0, "taille": 0.75, "miradors": 1,
		"gardes": [0, 0, 0, 0], "renforts": [[0, 0], [0, 1]], "pieces": 25, "muscle": 1, "habitants": 3,
		"panneaux": ["Village à louer\nHabitants : 0. Enfin tranquille.", "Loyer de l'herbe\n3 pièces le brin"]},
	{"nom": "LA SALLE D'ATTENTE", "niveau": 12, "sous": "Temps d'attente estimé : 11 ans", "centre": Vector2(398, -586), "rayon": 24.0, "cap": 0.0,
		"mat": Batiment.Mat.BRIQUE, "blocs": [5, 5, 3], "nombre": 3, "tour": {"quoi": "tour_guet", "recul": 14.0, "durete": 2.0, "blessure": 13.0, "sauts": [[0, 0], [0, 1]]},
		"pompe": 45.0, "taille": 0.95, "miradors": 1,
		"gardes": [0, 0, 0, 1, 1, 3], "renforts": [[0, 0, 1], [0, 0, 3]], "pieces": 60, "muscle": 2, "habitants": 4,
		"panneaux": ["Prenez un ticket\nLe distributeur est fermé", "Habitants partis\nRetour non prévu"]},
	{"nom": "LA SCIERIE", "niveau": 16, "sous": "Un arbre droit est un arbre coupé", "centre": Vector2(672, 26), "rayon": 27.0, "cap": 150.0,
		"mat": Batiment.Mat.BOIS, "blocs": [6, 5, 4], "nombre": 4, "tour": {"quoi": "tour_guet", "recul": 15.0, "durete": 2.0, "blessure": 14.0, "sauts": [[0, 0], [0, 1], [0, 3]]},
		"pompe": 110.0, "taille": 1.05, "miradors": 2,
		"gardes": [0, 0, 0, 1, 1, 3, 0], "renforts": [[0, 0, 1], [0, 1, 3, 0]], "pieces": 90, "muscle": 2, "habitants": 4,
		"panneaux": ["Forêt à ranger\nPar ordre de taille", "Copeaux : propriété de NORMA\nNe pas respirer trop fort"]},
	{"nom": "L'USINE À GRIS", "niveau": 20, "sous": "Dépôt des couleurs obligatoire", "centre": Vector2(656, -505), "rayon": 32.0, "cap": 180.0,
		"mat": Batiment.Mat.BETON, "blocs": [5, 5, 6], "nombre": 4, "tour": {"quoi": "tour_archives", "recul": 17.0, "durete": 2.0, "blessure": 16.0, "sauts": [[0, 0, 1], [0, 3], [1, 0, 0]]},
		"pompe": 220.0, "taille": 1.2, "miradors": 2,
		"gardes": [0, 0, 0, 1, 1, 3, 3, 2], "renforts": [[0, 0, 1, 3], [0, 1, 3, 3]], "pieces": 120, "muscle": 3, "habitants": 5,
		"panneaux": ["Couleurs : dépôt obligatoire\nLe rose est déjà interdit", "Zone vidée de ses habitants\nPour leur confort"]},
]

var monde: Monde
var liste: Array[Camp] = []
var _dit := false
var _zones := PackedVector4Array([Vector4.ZERO, Vector4.ZERO, Vector4.ZERO, Vector4.ZERO])


## Vrai si ce point est dans un camp, ou à moins de `marge` de sa clôture.
static func dedans(p: Vector2, marge := 0.0) -> bool:
	for c: Dictionary in LIEUX:
		if p.distance_to(c.centre) < c.rayon + marge:
			return true
	return false


func _ready() -> void:
	for k in LIEUX.size():
		var c := Camp.new()
		c.camps = self
		c.monde = monde
		c.num = k
		c.fiche = LIEUX[k]
		add_child(c)
		liste.append(c)
		peint(k, -10.0)
	monde.casse.casse.connect(_sur_casse)


## Jusqu'où la couleur est revenue, depuis le centre du camp k. Négatif : tout est encore gris.
func peint(k: int, rayon: float) -> void:
	var c: Dictionary = LIEUX[k]
	_zones[k] = Vector4(c.centre.x, c.centre.y, c.rayon + GRIS, rayon)
	_applique()


func _applique() -> void:
	Formes.materiau_sol().set_shader_parameter("camps", _zones)
	for h in monde.herbes:
		h.teinte_camps(_zones)


## L'armée géante a besoin de toute la plaine : pas de camps ce jour-là.
func range_tout() -> void:
	for c in liste:
		c.demonte()
		c.queue_free()
	liste.clear()
	_zones.fill(Vector4.ZERO)
	_applique()


## Le camp encore debout où il se trouve, ou null.
func proche() -> Camp:
	for c in liste:
		if c.etat != Camp.Etat.LIBRE and c.loin() < c.fiche.rayon + 18.0:
			return c
	return null


## Le camp encore gris le plus proche, ou null quand la plaine est libre.
func prochain() -> Camp:
	var mieux: Camp = null
	for c in liste:
		if c.etat != Camp.Etat.LIBRE and (mieux == null or c.loin() < mieux.loin()):
			mieux = c
	return mieux


func liberes() -> int:
	return liste.filter(func(c: Camp) -> bool: return c.etat == Camp.Etat.LIBRE).size()


## Le réglage « Figurines » a fait partir tout le monde : ceux des camps libérés reviennent aussi.
func rappelle_habitants() -> void:
	for c in liste:
		if c.revenus:
			c.installe_habitants(false)


func _sur_casse(_quoi: String, camp: int, _combien: int, pos: Vector3, par_heros: bool) -> void:
	if camp != Casse.Camp.NORMA or not par_heros:
		return
	for c in liste:
		if Vector2(pos.x, pos.z).distance_to(c.fiche.centre) < c.fiche.rayon + 4.0:
			c.bruit()


func _process(_dt: float) -> void:
	if not _dit and monde.en_jeu and monde.mission == null and not liste.is_empty() and monde.heros.position.x > Plaine.X0 + 30.0:
		_dit = true
		monde.message.emit("Quatre camps de NORMA ont volé la couleur de la plaine. Casse-les !")


func sauve() -> Dictionary:
	return {"dit": _dit, "liste": liste.map(func(c: Camp) -> Dictionary: return c.sauve())}


func charge(d: Dictionary) -> void:
	_dit = d.dit
	for k in mini(liste.size(), d.liste.size()):
		liste[k].charge(d.liste[k])
