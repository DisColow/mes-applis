class_name Carrure
extends RefCounted
## Ce que le joueur choisit pour son héros : un point par niveau (force, résistance ou vitesse),
## et son équipement. Tout se voit sur le corps : heros.gd le sculpte d'après ces chiffres.

enum C { FORCE, RESISTANCE, VITESSE }
const NOMS := ["Force", "Résistance", "Vitesse"]
const EFFETS := ["Gros bras : cogne plus fort", "Torse énorme : encaisse mieux", "Cuisses absurdes : court et tape vite"]
const REPLIQUES := [
	["Bras gonflés.", "Manches ? Plus jamais.", "Bras plus gros que tête. Normal."],
	["Torse bombé.", "Porte trop petite. Mur aussi.", "Moi être le mur."],
	["Cuisses musclées.", "Pantalon explosé. Encore.", "Moi courir. Sol avoir peur."],
]
const COULEURS := [Color(0.95, 0.36, 0.3), Color(0.98, 0.72, 0.25), Color(0.35, 0.78, 0.95)]

## Chaque arme garde son caractère du début à la fin ; sa force de base vient du niveau.
## degats, rayon, vitesse, pas d'onde de choc en plus
const ARMES := [
	{"court": "Maillet", "effet": "Léger : tape très vite", "d": 0.85, "r": 1.0, "v": 1.3, "o": 0},
	{"court": "Masse", "effet": "Équilibrée : bonne à tout", "d": 1.0, "r": 1.0, "v": 1.0, "o": 0},
	{"court": "Enclume", "effet": "Lourde : fait très mal, frappe lentement", "d": 1.7, "r": 0.95, "v": 0.8, "o": 0},
	{"court": "Camionnette", "effet": "Énorme : balaie très large", "d": 1.1, "r": 1.3, "v": 0.8, "o": 1},
	{"court": "Poings", "effet": "Pour le plaisir : rapides et vexants", "d": 1.0, "r": 1.0, "v": 1.25, "o": 0},
]
const FORCE_FINALE := 1.6  ## Quand les poings arrivent, une arme dans ces mains-là fait un carnage.

enum Objets { CASSEROLE, CONE, CUVE, CHAUSSONS, PALMES, BOTTES }
const OBJETS := [
	{"court": "Casserole", "effet": "Les coups reçus font 30 % de moins", "d_ou": "1 chaton sauvé"},
	{"court": "Cône", "effet": "Les coups chargés montent deux fois plus vite", "d_ou": "3 chatons sauvés"},
	{"court": "Cuve", "effet": "Les pouvoirs se rechargent deux fois plus vite", "d_ou": "Tamanorme démonté"},
	{"court": "Chaussons", "effet": "Saute 40 % plus haut", "d_ou": "2 chatons sauvés"},
	{"court": "Palmes", "effet": "Court 15 % plus vite, avec élégance", "d_ou": "un défi de planche terminé"},
	{"court": "Bottes", "effet": "S'écraser au sol touche deux fois plus large", "d_ou": "4 chatons sauvés"},
]

const MAX := 25  ## Points par caractéristique : sur 59 points, il faut donc choisir.

var points := 0
var stats := [0, 0, 0]
var tete := -1
var pieds := -1
var trouves: Array[int] = []


func ajoute(c: int) -> bool:
	if points <= 0 or stats[c] >= MAX:
		return false
	points -= 1
	stats[c] += 1
	return true


## Renvoie faux si l'objet était déjà trouvé.
func trouve(o: int) -> bool:
	if o in trouves:
		return false
	trouves.append(o)
	return true


static func est_casque(o: int) -> bool:
	return o <= Objets.CUVE


## Met l'objet, ou l'enlève s'il est déjà porté.
func porte(o: int) -> void:
	if not o in trouves:
		return
	if est_casque(o):
		tete = -1 if tete == o else o
	else:
		pieds = -1 if pieds == o else o


## Ce que valent les points placés, de 0 à 9.
func part(c: int) -> float:
	return 9.0 * stats[c] / MAX


func degats() -> float:
	return 1.0 + 0.08 * stats[C.FORCE]


## Portée des coups et élan donné à ce qui vole.
func portee() -> float:
	return 1.0 + 0.012 * stats[C.FORCE]


func elan() -> float:
	return 1.0 + 0.03 * stats[C.FORCE]


func protection() -> float:
	return (1.0 + 0.14 * stats[C.RESISTANCE]) / (0.7 if tete == Objets.CASSEROLE else 1.0)


## À quel point les chocs le déplacent, et combien de temps il lui faut pour se remettre.
func aplomb() -> float:
	return 1.0 + 0.08 * stats[C.RESISTANCE]


func allure() -> float:
	return (1.0 + 0.034 * stats[C.VITESSE]) * (1.15 if pieds == Objets.PALMES else 1.0)


func cadence() -> float:
	return 1.0 + 0.032 * stats[C.VITESSE]


func detente() -> float:
	return 1.0 + 0.012 * stats[C.VITESSE]


## Ce que les points placés donnent, en clair.
func effet(c: int) -> String:
	var k: float = [1.0 + 0.08 * stats[0], 1.0 + 0.14 * stats[1], 1.0 + 0.034 * stats[2]][c]
	return ["Dégâts", "Encaisse", "Allure"][c] + " x" + ("%.1f" % k).replace(".", ",") if c < 2 else "Allure +%d %%" % roundi((k - 1.0) * 100)


func replique(c: int) -> String:
	return REPLIQUES[c][clampi((stats[c] - 1) / 8, 0, 2)]


## Dimensions du corps, tirées des trois caractéristiques.
func gabarit() -> Dictionary:
	var f := part(C.FORCE)
	var r := part(C.RESISTANCE)
	var v := part(C.VITESSE)
	return {
		"bras": 1.0 + 0.2 * f, "long": 1.0 + 0.035 * f, "poing": 1.0 + 0.1 * f,
		"torse": Vector3(1.0 + 0.12 * r, 1.0 + 0.055 * r, 1.0 + 0.11 * r),
		"cuisse": 1.0 + 0.21 * v, "jambe": 1.0 + 0.04 * v,
	}


static func maillage_objet(o: int) -> ArrayMesh:
	var f := Formes.new()
	match o:
		Objets.CASSEROLE:
			f.cylindre(0.36, 0.33, 0.3, Vector3(0, 1.58, -0.03), Color(0.62, 0.65, 0.72), Vector3.ZERO, 10)
			f.cylindre(0.4, 0.4, 0.05, Vector3(0, 1.44, -0.03), Color(0.5, 0.53, 0.6), Vector3.ZERO, 10)
			f.boite(Vector3(0.62, 0.07, 0.1), Vector3(0.65, 1.56, -0.03), Color(0.25, 0.2, 0.22))
		Objets.CONE:
			f.boite(Vector3(0.72, 0.07, 0.72), Vector3(0, 1.54, -0.05), Color(0.95, 0.42, 0.15))
			f.cylindre(0.29, 0.05, 0.75, Vector3(0, 1.93, -0.05), Color(1.0, 0.48, 0.18), Vector3.ZERO, 9)
			f.cylindre(0.225, 0.165, 0.18, Vector3(0, 1.9, -0.05), Color(0.97, 0.95, 0.9), Vector3.ZERO, 9)
		Objets.CUVE:
			f.cylindre(0.42, 0.42, 0.5, Vector3(0, 1.62, 0.0), Color(0.94, 0.94, 0.95), Vector3.ZERO, 10)
			f.cylindre(0.45, 0.45, 0.09, Vector3(0, 1.45, 0.0), Color(0.98, 0.6, 0.2), Vector3.ZERO, 10)
			f.cylindre(0.45, 0.45, 0.09, Vector3(0, 1.8, 0.0), Color(0.98, 0.6, 0.2), Vector3.ZERO, 10)
			f.cylindre(0.12, 0.2, 0.3, Vector3(0, 2.0, 0.0), Color(0.42, 0.48, 0.64), Vector3(0.4, 0, 0), 8)
		Objets.CHAUSSONS:
			var rose := Color(1.0, 0.68, 0.78)
			f.boule(Vector3(0.22, 0.17, 0.36), Vector3(0, -0.45, -0.1), rose, 8, 4)
			for x: float in [-0.08, 0.08]:
				f.boule(Vector3(0.05, 0.2, 0.05), Vector3(x, -0.22, -0.2), rose.lightened(0.2), 6, 3)
				f.boite(Vector3(0.04, 0.05, 0.03), Vector3(x, -0.4, -0.44), Color(0.1, 0.1, 0.15))
		Objets.PALMES:
			f.boite(Vector3(0.3, 0.14, 0.36), Vector3(0, -0.48, -0.02), Color(0.15, 0.6, 0.5))
			f.boite(Vector3(0.55, 0.05, 0.62), Vector3(0, -0.52, -0.48), Color(0.2, 0.78, 0.62))
			for x: float in [-0.2, 0.0, 0.2]:
				f.boite(Vector3(0.05, 0.08, 0.62), Vector3(x, -0.51, -0.48), Color(0.12, 0.5, 0.42))
		Objets.BOTTES:
			f.boite(Vector3(0.38, 0.32, 0.4), Vector3(0, -0.36, 0.02), Color(0.98, 0.72, 0.15))
			f.boite(Vector3(0.44, 0.22, 0.62), Vector3(0, -0.46, -0.1), Color(0.35, 0.37, 0.45))
	return f.maillage()
