class_name Competences
extends RefCounted
## L'arbre de compétences. Chaque niveau donne un point, à part de ceux des muscles (voir Carrure).
## Trois branches : Destruction, Mouvement, et Cataclysme pour la fin du jeu.
## Pour en ajouter une : une ligne dans ARBRE, et sait(S.…) là où elle agit.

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
	S.TRIPLE: {"nom": "Triple saut", "b": 1, "x": 0.96, "y": 1, "pere": S.DOUBLE, "niv": 16, "prix": 4, "effet": "Encore un saut de plus en l'air."},
	S.GRANDE: {"nom": "Grande roulade", "b": 1, "x": 2.0, "y": 1, "pere": S.ECLAIR, "niv": 14, "prix": 2, "effet": "Il roule 40 % plus loin, intouchable jusqu'au bout."},
	S.FUSEE: {"nom": "Vol plané fusée", "b": 1, "x": 0.1, "y": 2, "pere": S.PLANE, "niv": 26, "prix": 4, "effet": "Il plane moitié plus vite et deux fois plus loin."},
	S.FULGURANT: {"nom": "Sprint fulgurant", "b": 1, "x": 1.96, "y": 2, "pere": S.GRANDE, "niv": 24, "prix": 4, "effet": "Le sprint va encore un quart plus vite."},
	S.VOL: {"nom": "Vol, le vrai", "b": 2, "x": 1.0, "y": 0, "pere": -1, "niv": 52, "prix": 1, "effet": "Garde SAUT en l'air : il vole, et monte tant que tu appuies."},
	S.COLOSSE: {"nom": "Déménagement", "b": 2, "x": 0.1, "y": 1, "pere": S.VOL, "niv": 55, "prix": 1, "effet": "SOULEVER près d'un bâtiment, puis JETER."},
	S.SUPERSONIQUE: {"nom": "Turbo max", "b": 2, "x": 1.0, "y": 1, "pere": S.VOL, "niv": 53, "prix": 4, "effet": "Le turbo passe de 400 à 550 km/h."},
	S.METEORE: {"nom": "Météorite", "b": 2, "x": 1.9, "y": 1, "pere": S.VOL, "niv": 58, "prix": 1, "effet": "PIQUER de très haut : plus il tombe de haut, plus le cratère est grand."},
	S.DEMENAGEUR: {"nom": "Livraison express", "b": 2, "x": 0.1, "y": 2, "pere": S.COLOSSE, "niv": 56, "prix": 4, "effet": "Les bâtiments jetés vont plus loin et font plus de dégâts."},
	S.COMETE: {"nom": "Comète", "b": 2, "x": 1.9, "y": 2, "pere": S.METEORE, "niv": 59, "prix": 5, "effet": "Des cratères un quart plus grands."},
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
var apprises := {}


func sait(s: int) -> bool:
	if automatique:
		return h.monde.niveau >= int(ARBRE[s].niv)
	return apprises.has(s)


## Pourquoi pas encore ? Vide si on peut l'apprendre tout de suite.
func manque(s: int) -> String:
	var c: Dictionary = ARBRE[s]
	if h.monde.niveau < int(c.niv):
		return "Niveau %d" % c.niv
	if c.pere >= 0 and not sait(c.pere):
		return "D'abord : %s" % ARBRE[c.pere].nom
	if points < int(c.prix):
		return "Il manque %d point%s" % [c.prix - points, "s" if c.prix - points > 1 else ""]
	return ""


func apprend(s: int) -> bool:
	if sait(s) or manque(s) != "":
		return false
	points -= int(ARBRE[s].prix)
	apprises[s] = true
	var p := Pouvoirs.CLES.find(s)
	if p >= 0:  # Un pouvoir tout neuf est offert chargé.
		h.pouvoirs.remplis(p)
	return true


func disponibles() -> int:
	return ARBRE.keys().filter(func(s: int) -> bool: return not sait(s) and manque(s) == "").size()


## Pour commencer à un niveau élevé : il a déjà choisi, dans l'ordre des niveaux.
func rattrape() -> void:
	var ordre := ARBRE.keys()
	ordre.sort_custom(func(a: int, b: int) -> bool: return ARBRE[a].niv < ARBRE[b].niv)
	for s: int in ordre:
		apprend(s)
