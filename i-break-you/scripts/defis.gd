class_name Defis
extends RefCounted
## Les défis de destruction : de petites cartes à part, qu'on lance du menu ou du stand CASSE-TOUT, et qu'on recommence
## pour faire mieux. La force du héros y est prêtée, la même pour tous : un record vaut donc toujours la même chose.
##
## Une carte de défi est un fichier `cartes/defis/<id>.json`, au même format que celle du monde (voir Carte) : tout ce qui
## se casse est dans `ajoute`. Pour un défi de plus : une ligne à la fin de LISTE et sa carte. L'ordre ne change plus :
## `partie` d'un défi vaut PARTIE moins son rang.

enum M { RIEN, BRONZE, ARGENT, OR }
## Ce qu'on mesure. CASSE : part des blocs tombés. EUROS : la facture. VOISINS : blocs perdus chez les gens, le moins possible,
## une fois NORMA rasé. PRECIS : part tombée chez NORMA, moins celle tombée chez les gens.
enum Note { CASSE, EUROS, VOISINS, PRECIS }

const PARTIE := -10
const ZONE := "defi/"  ## Le nom de sa carte dans l'éditeur : "defi/un-coup" (voir Mondes).
const NOMS := ["", "BRONZE", "ARGENT", "OR"]
const TEINTES := [Color(0.8, 0.77, 0.72), Color(0.86, 0.56, 0.34), Color(0.8, 0.84, 0.92), Color(1.0, 0.8, 0.2)]
const PIECES := [0, 40, 60, 100]  ## Ce que rapporte chaque médaille, une fois par partie. L'or ajoute un point de muscle.

## Outils comptés : coups, bombes, jets, chutes. `temps` en secondes. `vue` : d'où la caméra montre la carte, et vers où.
const LISTE: Array[Dictionary] = [
	{"id": "un-coup", "nom": "Un seul coup", "regle": "Un coup, un seul. Le reste doit tomber tout seul.", "conseil": "Cherche la première caisse, pas la plus proche.",
		"niveau": 23, "coups": 1, "note": Note.CASSE, "medailles": [20.0, 55.0, 90.0], "teinte": Color(1.0, 0.62, 0.3), "herbe": Color(0.93, 0.8, 0.5, 0.0), "vue": [Vector3(38, 42, 18), Vector3(0, 0, -46)]},
	{"id": "table-rase", "nom": "Table rase", "regle": "Une minute pour faire monter la facture.", "conseil": "Les caisses rouges travaillent pendant que tu tapes ailleurs.",
		"niveau": 40, "temps": 60.0, "note": Note.EUROS, "medailles": [400000.0, 700000.0, 1000000.0], "teinte": Color(0.96, 0.42, 0.36), "herbe": Color(0.5, 0.8, 0.38), "vue": [Vector3(-46, 46, 16), Vector3(0, 0, -52)]},
	{"id": "voisins", "nom": "Les voisins dorment", "regle": "Rase les tours grises sans abîmer les maisons.", "conseil": "Fauchée, une tour tombe du côté où tu te tiens.",
		"niveau": 23, "temps": 150.0, "note": Note.VOISINS, "medailles": [50.0, 20.0, 3.0], "teinte": Color(0.5, 0.84, 0.5), "herbe": Color(0.46, 0.76, 0.46), "vue": [Vector3(36, 40, 16), Vector3(0, 0, -44)]},
	{"id": "trois-bombes", "nom": "Trois bombes", "regle": "Pas les poings : trois bombes, bien lancées.", "conseil": "Une bombe creuse le pied des murs. Vise entre deux bâtiments.",
		"niveau": 12, "bombes": 3, "note": Note.CASSE, "medailles": [45.0, 70.0, 90.0], "teinte": Color(0.62, 0.55, 0.92), "herbe": Color(0.76, 0.66, 0.9, 0.0), "vue": [Vector3(-40, 40, 14), Vector3(0, 0, -44)]},
	{"id": "demenageur", "nom": "Le déménageur", "regle": "Trois maisons à jeter sur le reste.", "conseil": "SOULEVER, viser avec le cercle bleu, JETER.",
		"niveau": 55, "jets": 3, "note": Note.CASSE, "medailles": [40.0, 60.0, 80.0], "teinte": Color(0.4, 0.78, 0.95), "herbe": Color(0.8, 0.88, 0.98, 0.0), "vue": [Vector3(42, 46, 18), Vector3(0, 0, -50)]},
	{"id": "meteorite", "nom": "Météorite polie", "regle": "Une seule chute. NORMA dessous, les voisins à côté.", "conseil": "Plus tu tombes de haut, plus le cratère est large. Trop large, c'est chez les voisins.",
		"niveau": 60, "chutes": 1, "note": Note.PRECIS, "medailles": [40.0, 70.0, 90.0], "teinte": Color(1.0, 0.76, 0.3), "herbe": Color(0.82, 0.62, 0.46, 0.0), "vue": [Vector3(52, 62, 16), Vector3(0, 0, -56)]},
]


static var dossier := "res://cartes/defis"  ## Les essais de réglage regardent ailleurs.


static func est(partie: int) -> bool:
	return partie <= PARTIE and partie > PARTIE - LISTE.size()


static func rang(partie: int) -> int:
	return PARTIE - partie


static func zone(id: String) -> String:
	return ZONE + id


## Sa carte telle que le jeu la livre. Les retouches de l'éditeur sont dans Carte.zones, comme celles des autres zones.
static func chemin(id: String) -> String:
	return "%s/%s.json" % [dossier, id]


static func medaille_pour(k: int, note: float) -> int:
	var m: Array = LISTE[k].medailles
	var moins: bool = LISTE[k].note == Note.VOISINS
	var r := 0
	for i in 3:
		if (note <= m[i]) if moins else (note >= m[i]):
			r = i + 1
	return r


## Le meilleur résultat, ou -1.
static func record(k: int) -> float:
	return Jeu.records.get("CASSE-TOUT " + LISTE[k].id, -1.0)


static func medaille(k: int) -> int:
	return int(Jeu.records.get("CASSE-TOUT MEDAILLE " + LISTE[k].id, 0.0))


static func medailles() -> int:
	var n := 0
	for k in LISTE.size():
		n += int(medaille(k) > 0)
	return n


## Retient le résultat s'il est meilleur. Vrai si c'est un record.
static func retiens(k: int, note: float, m: int) -> bool:
	var avant := record(k)
	var moins: bool = LISTE[k].note == Note.VOISINS
	if m > medaille(k):
		Jeu.records["CASSE-TOUT MEDAILLE " + LISTE[k].id] = float(m)
	var mieux := avant < 0.0 or (note < avant if moins else note > avant)
	if mieux:
		Jeu.records["CASSE-TOUT " + LISTE[k].id] = note
	Jeu.enregistre()
	return mieux


static func dit(k: int, note: float) -> String:
	match int(LISTE[k].note):
		Note.EUROS:
			return Facture.euros(int(note))
		Note.VOISINS:
			return "aucun dégât" if note < 1.0 else "%d bloc%s de dégâts" % [int(note), "s" if note >= 2.0 else ""]
	return "%d %%" % int(note)


## Ce qu'il reste à faire pour la médaille d'après, ou un mot si c'était de l'or.
static func suite(k: int, m: int) -> String:
	if m >= M.OR:
		return "L'or. Le stand n'a pas mieux en rayon."
	var but: float = LISTE[k].medailles[m]
	var nom: String = ["le bronze", "l'argent", "l'or"][m]
	return "Pour %s : %s%s" % [nom, "au plus " if LISTE[k].note == Note.VOISINS else "", dit(k, but)]


## Les médailles que cette partie n'a pas encore touchées. `payees` : id -> médaille déjà payée.
static func du(payees: Dictionary) -> Dictionary:
	var d := {"pieces": 0, "muscle": 0}
	for k in LISTE.size():
		for m in range(int(payees.get(LISTE[k].id, 0)) + 1, medaille(k) + 1):
			d.pieces += PIECES[m]
			d.muscle += int(m == M.OR)
	return d
