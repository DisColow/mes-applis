class_name Visee
extends RefCounted
## Verrouillage d'une pièce de la machine : la caméra, les coups et les lancers la suivent.
## On choisit la pièce en touchant son icône, à gauche de l'écran.

const PORTEE := 34.0  ## Distance à laquelle on peut verrouiller.
const RUPTURE := 42.0  ## Au-delà, le verrou lâche.

var monde: Monde
var active := false
var piece: Machine.Partie  ## Null quand c'est le noyau qui est visé.


func _init(m: Monde) -> void:
	monde = m


func _distance() -> float:
	return monde.heros.position.distance_to(monde.machine.position)


func possible() -> bool:
	var m := monde.machine
	return m != null and m.active and m.etat != Machine.Etat.AGONIE and _distance() < PORTEE


func point() -> Vector3:
	if piece and not piece.perdue:
		return piece.centre_global()
	return monde.machine.position + Vector3.UP * (0.8 if monde.machine.etat == Machine.Etat.NOYAU else 1.8)


## Toucher l'icône d'une pièce la verrouille ; la toucher encore la lâche.
func bascule(p: Machine.Partie) -> bool:
	if active and p == piece:
		lache()
		return true
	return verrouille(p)


func verrouille(p: Machine.Partie) -> bool:
	if not possible() or (p == null and monde.machine.etat != Machine.Etat.NOYAU) or (p and p.perdue):
		return false
	active = true
	piece = p
	Jeu.son("ting", -10.0, 1.6)
	Jeu.vibre(15)
	return true


func lache() -> void:
	active = false
	piece = null


## Au clavier : pièce suivante ou précédente.
func suivante(pas: int) -> bool:
	var liste := monde.machine.parties.filter(func(p: Machine.Partie) -> bool: return not p.perdue)
	if liste.is_empty():
		return false
	return verrouille(liste[posmod(liste.find(piece) + pas, liste.size())] if piece else liste[0])


func suit() -> void:
	if not active:
		return
	var m := monde.machine
	if m.vaincue or _distance() > RUPTURE:
		lache()
	elif m.etat == Machine.Etat.NOYAU:
		piece = null
	elif m.etat != Machine.Etat.AGONIE and (piece == null or piece.perdue):
		_plus_proche()


## La pièce visée est partie : on passe à la plus proche du héros, celles qui branlent d'abord.
func _plus_proche() -> void:
	var mieux := 1e9
	piece = null
	for p in monde.machine.parties:
		if p.perdue:
			continue
		var d := p.centre_global().distance_to(monde.heros.position) - (50.0 if p.descellee else 0.0)
		if d < mieux:
			mieux = d
			piece = p
