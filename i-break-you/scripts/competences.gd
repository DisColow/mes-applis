class_name Competences
extends RefCounted
## L'arbre de compétences. Chaque niveau donne des points, à part de ceux des muscles (voir Carrure).
## Une compétence s'apprend, puis s'améliore deux fois : rang 1, 2 et 3.
## Trois branches : Destruction, Mouvement, et Cataclysme pour la fin du jeu.
## Pour en ajouter une : une ligne dans ARBRE, une dans MIEUX, et sait(S.…) ou vaut(S.…) là où elle agit.

enum S { ROT, ELAN, BOULE, PLONGEON, ONDE, TOUPIE, TETE, PLAT,
	DOUBLE, ECLAIR, PLANE, TRIPLE, GRANDE, FUSEE, FULGURANT,
	VOL, COLOSSE, SUPERSONIQUE, METEORE, DEMENAGEUR, COMETE }
const BRANCHES := ["DESTRUCTION", "MOUVEMENT", "CATACLYSME"]
const COULEURS := [Color(0.95, 0.36, 0.3), Color(0.25, 0.62, 0.95), Color(0.66, 0.42, 0.95)]
const GRANDES := [S.VOL, S.COLOSSE, S.METEORE]  ## Celles qu'on annonce en grand.

## b : branche. x (0 à 2) et y (0 à 3) : place dans la branche. pere : à apprendre avant. niv : niveau minimal.
const ARBRE := {
	S.ROT: {"nom": "Rot tonitruant", "b": 0, "x": 0.35, "y": 0, "pere": -1, "niv": 3, "prix": 1, "effet": "Pouvoir : un souffle qui renverse tout devant lui."},
	S.ELAN: {"nom": "Gros élan", "b": 0, "x": 1.7, "y": 0, "pere": -1, "niv": 4, "prix": 1, "effet": "Les coups chargés se préparent 40 % plus vite."},
	S.BOULE: {"nom": "Coup de boule", "b": 0, "x": 0.28, "y": 1, "pere": S.ROT, "niv": 12, "prix": 2, "effet": "Pouvoir : il fonce tête la première à travers ce qui se présente."},
	S.PLONGEON: {"nom": "Plongeon", "b": 0, "x": 1.17, "y": 1, "pere": S.ELAN, "niv": 10, "prix": 2, "effet": "CASSER en l'air : plus il tombe de haut, plus ça casse."},
	S.ONDE: {"nom": "Onde de choc", "b": 0, "x": 2.06, "y": 1, "pere": S.ELAN, "niv": 18, "prix": 4, "effet": "Ses coups continuent tout seuls droit devant, sur deux pas de plus."},
	S.TOUPIE: {"nom": "Toupie", "b": 0, "x": 0.0, "y": 2, "pere": S.BOULE, "niv": 22, "prix": 3, "effet": "Pouvoir : il tourne, et tout ce qui est autour s'en va."},
	S.TETE: {"nom": "Tête dure", "b": 0, "x": 0.9, "y": 2, "pere": S.BOULE, "niv": 20, "prix": 3, "effet": "En SPRINT, son aura devient dorée : il traverse aussi les murs."},
	S.PLAT: {"nom": "Plat du ventre", "b": 0, "x": 0.0, "y": 3, "pere": S.TOUPIE, "niv": 32, "prix": 5, "effet": "Pouvoir : il saute très haut et s'écrase sur le quartier."},
	S.DOUBLE: {"nom": "Double saut", "b": 1, "x": 0.5, "y": 0, "pere": -1, "niv": 2, "prix": 1, "effet": "SAUT une deuxième fois, en l'air."},
	S.ECLAIR: {"nom": "Roulade éclair", "b": 1, "x": 1.8, "y": 0, "pere": -1, "niv": 5, "prix": 2, "effet": "La roulade se recharge deux fois plus vite."},
	S.PLANE: {"nom": "Vol plané", "b": 1, "x": 0.1, "y": 1, "pere": S.DOUBLE, "niv": 7, "prix": 2, "effet": "Garde SAUT appuyé en l'air pour planer."},
	S.TRIPLE: {"nom": "Triple saut", "b": 1, "x": 1.02, "y": 1, "pere": S.DOUBLE, "niv": 16, "prix": 4, "effet": "Encore un saut de plus en l'air."},
	S.GRANDE: {"nom": "Grande roulade", "b": 1, "x": 2.0, "y": 1, "pere": S.ECLAIR, "niv": 14, "prix": 2, "effet": "Il roule 40 % plus loin, intouchable jusqu'au bout."},
	S.FUSEE: {"nom": "Vol plané fusée", "b": 1, "x": 0.1, "y": 2, "pere": S.PLANE, "niv": 26, "prix": 4, "effet": "Il plane moitié plus vite et deux fois plus loin."},
	S.FULGURANT: {"nom": "Sprint fulgurant", "b": 1, "x": 1.96, "y": 2, "pere": S.GRANDE, "niv": 16, "prix": 4, "effet": "Le sprint va encore un quart plus vite."},
	S.VOL: {"nom": "Vol, le vrai", "b": 2, "x": 1.0, "y": 0, "pere": -1, "niv": 52, "prix": 1, "effet": "Garde SAUT en l'air : il vole, et monte tant que tu appuies."},
	S.COLOSSE: {"nom": "Déménagement", "b": 2, "x": 0.1, "y": 1, "pere": S.VOL, "niv": 55, "prix": 1, "effet": "SOULEVER près d'un bâtiment, puis JETER."},
	S.SUPERSONIQUE: {"nom": "Turbo max", "b": 2, "x": 1.0, "y": 1, "pere": S.VOL, "niv": 53, "prix": 4, "effet": "Le turbo passe de 400 à 550 km/h."},
	S.METEORE: {"nom": "Météorite", "b": 2, "x": 1.9, "y": 1, "pere": S.VOL, "niv": 58, "prix": 1, "effet": "PIQUER de très haut : plus il tombe de haut, plus le cratère est grand."},
	S.DEMENAGEUR: {"nom": "Livraison express", "b": 2, "x": 0.1, "y": 2, "pere": S.COLOSSE, "niv": 56, "prix": 4, "effet": "Les bâtiments jetés vont plus loin et font plus de dégâts."},
	S.COMETE: {"nom": "Comète", "b": 2, "x": 1.9, "y": 2, "pere": S.METEORE, "niv": 59, "prix": 5, "effet": "Des cratères un quart plus grands."},
}

const RANGS := 3
const PRIX_MIEUX := [1, 2]  ## Pour passer au rang 2, puis au rang 3.
## Niveau minimal des rangs 2 et 3, quand il ne suit pas la règle de niveau().
const PALIERS := {S.FULGURANT: [30, 45]}

## Ce que vaut chaque rang, puis ce que disent les rangs 2 et 3.
const MIEUX := {
	S.ROT: [[1.0, 1.25, 1.5], "Le souffle est un quart plus large et plus long.", "Moitié plus large et plus long que le premier rot."],
	S.ELAN: [[1.4, 1.7, 2.1], "Charge 70 % plus vite.", "Charge plus de deux fois plus vite."],
	S.BOULE: [[1.0, 1.35, 1.7], "Il fonce un tiers plus loin.", "Il fonce 70 % plus loin."],
	S.PLONGEON: [[1.0, 1.35, 1.7], "La hauteur compte un tiers de plus.", "La hauteur compte 70 % de plus."],
	S.ONDE: [[2.0, 4.0, 6.0], "Quatre pas de plus.", "Six pas de plus."],
	S.TOUPIE: [[1.0, 1.25, 1.5], "Un quart plus large.", "Moitié plus large."],
	S.TETE: [[0.0, 1.0, 1.0], "Il traverse aussi la matière juste au-dessus de sa puissance.", "Il ouvre des trous deux fois plus larges."],
	S.PLAT: [[1.0, 1.2, 1.4], "Écrase 20 % plus large.", "Écrase 40 % plus large."],
	S.DOUBLE: [[1.0, 1.15, 1.3], "Le deuxième saut monte plus haut.", "Le deuxième saut monte beaucoup plus haut."],
	S.ECLAIR: [[0.5, 0.35, 0.2], "Recharge trois fois plus vite.", "Recharge cinq fois plus vite."],
	S.PLANE: [[1.0, 1.15, 1.3], "Il plane 15 % plus vite.", "Il plane 30 % plus vite."],
	S.TRIPLE: [[2.0, 3.0, 4.0], "Quatre sauts en tout.", "Cinq sauts en tout."],
	S.GRANDE: [[1.4, 1.65, 1.9], "Il roule 65 % plus loin.", "Il roule presque deux fois plus loin."],
	S.FUSEE: [[1.0, 0.75, 0.5], "Il descend moins vite.", "Il ne descend presque plus."],
	S.FULGURANT: [[1.25, 1.4, 1.6], "Encore plus vite, et deux tiers de l'endurance suffisent.", "Il traverse N'IMPORTE QUEL bâtiment, même en acier, et se fatigue deux fois moins."],
	S.VOL: [[1.0, 1.1, 1.2], "Il vole 10 % plus vite.", "Il vole 20 % plus vite."],
	S.COLOSSE: [[1.0, 0.6, 0.3], "Il soulève presque deux fois plus vite.", "Il soulève d'un seul coup de reins."],
	S.SUPERSONIQUE: [[1.38, 1.5, 1.65], "Le turbo va encore plus vite.", "Le turbo va beaucoup trop vite."],
	S.METEORE: [[22.0, 15.0, 9.0], "Il lui suffit de 15 m de haut.", "Il lui suffit de 9 m de haut."],
	S.DEMENAGEUR: [[1.4, 1.6, 1.85], "Il jette encore plus loin et plus fort.", "Il jette presque deux fois plus loin."],
	S.COMETE: [[1.25, 1.35, 1.45], "Des cratères un tiers plus grands.", "Des cratères presque moitié plus grands."],
}

## Ce qu'il en dit, une fois que c'est appris.
const REPLIQUES := {
	S.ROT: "Pardon.", S.ELAN: "Moi reculer pour mieux taper.", S.BOULE: "Tête pleine de rien. Très solide.",
	S.PLONGEON: "Moi tomber exprès.", S.ONDE: "Le coup, lui continuer sans moi.", S.TOUPIE: "Moi tourner. Monde tourner.",
	S.TETE: "Porte ? Quelle porte ?", S.PLAT: "Moi nager ?", S.DOUBLE: "Moi sauter sur l'air. Air solide.",
	S.ECLAIR: "Boule. Pas boule. Boule.", S.PLANE: "Moi oublier de tomber.", S.TRIPLE: "Trois ! Moi savoir compter.",
	S.GRANDE: "Sol faire des guili.", S.FUSEE: "Moi oublier plus fort.", S.FULGURANT: "Jambes parties. Moi suivre.",
	S.VOL: "Sol, moi te quitter.", S.COLOSSE: "Livraison !", S.SUPERSONIQUE: "Moi arriver avant le bruit.",
	S.METEORE: "Attention la tête.", S.DEMENAGEUR: "Pas besoin de signature.", S.COMETE: "Moi faire piscine.",
}

## Pour les essais : tout s'apprend tout seul dès le niveau voulu.
static var automatique := false

var h: Heros
var points := 0
var apprises := {}  ## Rang de chaque compétence apprise.


## Un point par niveau, deux à partir du 21, trois à partir du 41 : au 60, de quoi tout avoir au maximum.
static func points_du_niveau(n: int) -> int:
	return 0 if n < 2 else (1 if n <= 20 else (2 if n <= 40 else 3))


static func points_entre(avant: int, apres: int) -> int:
	var t := 0
	for n in range(avant + 1, apres + 1):
		t += points_du_niveau(n)
	return t


static func niveau(s: int, r: int) -> int:
	if r <= 1:
		return ARBRE[s].niv
	if PALIERS.has(s):
		return PALIERS[s][r - 2]
	return mini(Puissance.MAX, int(ARBRE[s].niv) + (r - 1) * (2 if ARBRE[s].b == 2 else 10))


static func prix(s: int, r: int) -> int:
	return int(ARBRE[s].prix) if r <= 1 else int(PRIX_MIEUX[r - 2])


static func effet(s: int, r: int) -> String:
	return ARBRE[s].effet if r <= 1 else MIEUX[s][r - 1]


func rang(s: int) -> int:
	if automatique:
		return 1 if h.monde.niveau >= int(ARBRE[s].niv) else 0
	return apprises.get(s, 0)


func sait(s: int) -> bool:
	return rang(s) > 0


func au_max(s: int) -> bool:
	return rang(s) >= RANGS


## Ce que la compétence vaut au rang actuel, ou sinon.
func vaut(s: int, sinon := 1.0) -> float:
	var r := rang(s)
	return MIEUX[s][0][r - 1] if r > 0 else sinon


## Pourquoi pas le rang suivant ? Vide si on peut le prendre tout de suite.
func manque(s: int) -> String:
	var c: Dictionary = ARBRE[s]
	var r := rang(s) + 1
	if r > RANGS:
		return "Au maximum"
	if h.monde.niveau < niveau(s, r):
		return "Niveau %d" % niveau(s, r)
	if c.pere >= 0 and not sait(c.pere):
		return "D'abord : %s" % ARBRE[c.pere].nom
	var reste := prix(s, r) - points
	if reste > 0:
		return "Il manque %d point%s" % [reste, "s" if reste > 1 else ""]
	return ""


## Apprend la compétence, ou l'améliore d'un rang.
func apprend(s: int) -> bool:
	if manque(s) != "":
		return false
	var r := rang(s) + 1
	points -= prix(s, r)
	apprises[s] = r
	var p := Pouvoirs.CLES.find(s)
	if p >= 0 and r == 1:  # Un pouvoir tout neuf est offert chargé.
		h.pouvoirs.remplis(p)
	return true


func disponibles() -> int:
	return ARBRE.keys().filter(func(s: int) -> bool: return manque(s) == "").size()


## Pour commencer à un niveau élevé : il a déjà choisi, dans l'ordre des niveaux.
func rattrape() -> void:
	var ordre: Array[Vector2i] = []
	for r in range(1, RANGS + 1):
		for s: int in ARBRE:
			ordre.append(Vector2i(niveau(s, r) * 10 + r, s))
	ordre.sort()
	for o in ordre:
		if rang(o.y) == o.x % 10 - 1:
			apprend(o.y)
