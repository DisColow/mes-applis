class_name Pouvoirs
extends RefCounted
## Les quatre pouvoirs. Ils se rechargent uniquement en touchant quelque chose avec
## l'attaque de base : un coup normal vaut 1, un coup chargé vaut 2.

enum P { ROT, BOULE, TOUPIE, PLAT }

const NOMS := ["Rot tonitruant", "Coup de boule", "Toupie", "Plat du ventre"]
const COURTS := ["ROT", "BOULE", "TOUPIE", "PLAT"]
const NIVEAUX := [5, 17, 28, 39]
const COUPS := [6, 8, 11, 15]  ## Points à gagner pour recharger.
const COULEURS := [Color(0.55, 0.8, 0.3), Color(1.0, 0.6, 0.2), Color(0.7, 0.5, 0.95), Color(0.95, 0.45, 0.6)]
const REPLIQUES := ["Pardon.", "Tête pleine de rien. Très solide.", "Moi tourner. Monde tourner.", "Moi nager ?"]

var charges := PackedFloat32Array([0, 0, 0, 0])


static func debloque(p: int, niveau: int) -> bool:
	return niveau >= int(NIVEAUX[p])


func pret(p: int, niveau: int) -> bool:
	return debloque(p, niveau) and charges[p] >= float(COUPS[p])


func fraction(p: int) -> float:
	return clampf(charges[p] / float(COUPS[p]), 0.0, 1.0)


## Renvoie vrai si un pouvoir vient d'être prêt.
func recharge(points: float, niveau: int) -> bool:
	var nouveau := false
	for p in 4:
		if debloque(p, niveau) and not pret(p, niveau):
			charges[p] += points
			nouveau = nouveau or pret(p, niveau)
	return nouveau


func remplis(p: int) -> void:
	charges[p] = COUPS[p]


func vide(p: int) -> void:
	charges[p] = 0.0
