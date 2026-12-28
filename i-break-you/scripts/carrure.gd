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
	{"court": "Rouleau", "effet": "Repeint tout, même le fadamantium", "d": 1.2, "r": 1.15, "v": 0.95, "o": 0},
]
const FORCE_FINALE := 1.6  ## Quand les poings arrivent, une arme dans ces mains-là fait un carnage.

enum Objets { CASSEROLE, CONE, CUVE, CHAUSSONS, PALMES, BOTTES }
const MODELES := ["casserole", "cone", "cuve", "chaussons", "palmes", "bottes"]  ## Dans equipement.glb.
const OBJETS := [
	{"court": "Casserole", "effet": "Les coups reçus font 30 % de moins", "d_ou": "1 chaton sauvé", "prix": 30, "v": [0.7, 0.6, 0.5],
		"mieux": ["Les coups reçus font 40 % de moins", "Les coups reçus font moitié moins mal"]},
	{"court": "Cône", "effet": "Les coups chargés montent deux fois plus vite", "d_ou": "3 chatons sauvés", "prix": 70, "v": [2.0, 2.5, 3.0],
		"mieux": ["Les coups chargés montent deux fois et demie plus vite", "Les coups chargés montent trois fois plus vite"]},
	{"court": "Cuve", "effet": "Les pouvoirs se rechargent deux fois plus vite", "d_ou": "Tamanorme démonté", "prix": 150, "v": [2.0, 2.5, 3.0],
		"mieux": ["Les pouvoirs se rechargent deux fois et demie plus vite", "Les pouvoirs se rechargent trois fois plus vite"]},
	{"court": "Chaussons", "effet": "Saute 40 % plus haut", "d_ou": "2 chatons sauvés", "prix": 50, "v": [1.18, 1.26, 1.34],
		"mieux": ["Saute 60 % plus haut", "Saute 80 % plus haut"]},
	{"court": "Palmes", "effet": "Court 15 % plus vite, avec élégance", "d_ou": "un défi de planche terminé", "prix": 90, "v": [1.15, 1.22, 1.3],
		"mieux": ["Court 22 % plus vite, avec élégance", "Court 30 % plus vite, avec beaucoup d'élégance"]},
	{"court": "Bottes", "effet": "S'écraser au sol touche deux fois plus large", "d_ou": "4 chatons sauvés", "prix": 90, "v": [2.0, 2.5, 3.0],
		"mieux": ["S'écraser au sol touche deux fois et demie plus large", "S'écraser au sol touche trois fois plus large"]},
]

const RANGS := 3  ## Un objet trouvé ou acheté se renforce deux fois au magasin.

const MAX := 25  ## Points par caractéristique : sur 59 points, il faut donc choisir.

var points := 0
var stats := [0, 0, 0]
var tete := -1
var pieds := -1
var trouves: Array[int] = []
var neufs: Array[int] = []  ## Trouvés, mais pas encore regardés ni portés.
var rangs := {}  ## Rang des objets renforcés ; les autres sont au premier.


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
	neufs.append(o)
	return true


func rang(o: int) -> int:
	return int(rangs.get(o, 1)) if o in trouves else 0


## L'effet de l'objet s'il est porté, ou sinon.
func objet(o: int, sinon := 1.0) -> float:
	return OBJETS[o].v[maxi(rang(o), 1) - 1] if tete == o or pieds == o else sinon


static func effet_objet(o: int, r: int) -> String:
	return OBJETS[o].effet if r <= 1 else OBJETS[o].mieux[r - 2]


static func est_casque(o: int) -> bool:
	return o <= Objets.CUVE


## Met l'objet, ou l'enlève s'il est déjà porté.
func porte(o: int) -> void:
	if not o in trouves:
		return
	neufs.erase(o)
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
	return (1.0 + 0.14 * stats[C.RESISTANCE]) / objet(Objets.CASSEROLE)


## À quel point les chocs le déplacent, et combien de temps il lui faut pour se remettre.
func aplomb() -> float:
	return 1.0 + 0.08 * stats[C.RESISTANCE]


func allure() -> float:
	return (1.0 + 0.034 * stats[C.VITESSE]) * objet(Objets.PALMES)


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


## Un casque tient en une pièce, « corps ». Une chaussure en a deux, « pied » et « bout », qui plient avec les orteils.
static func maillage_objet(o: int, piece := "corps") -> ArrayMesh:
	return Modeles.piece(MODELES[o], piece, Color.WHITE)
