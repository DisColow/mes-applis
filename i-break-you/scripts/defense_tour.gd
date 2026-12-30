class_name DefenseTour
extends Node3D
## La tour sur pilotis d'un camp se défend. Au premier pied cassé, ses trappes s'ouvrent : des colis tombent sur le héros,
## annoncés en rouge, de plus en plus vite, et des soldats sautent en parachute. Sortir de dessous suffit pour souffler.

const MARGE := 5.0  ## Elle vise jusqu'à cette distance de son bord.
const CHUTE := 1.25  ## Temps pour s'écarter d'un colis.
const RAYON := 2.3
const CADENCE := Vector2(3.4, 1.7)  ## Secondes entre deux colis : au premier pied, puis au dernier.
const TRAPPE := 5.6  ## Hauteur des trappes, juste sous le tablier.
const MONDE_MAX := 6  ## Pas plus de gardes à la fois : le danger vient d'en haut.

var camp: Camp
var monde: Monde
var tour: Batiment
var blessure := 14.0
var sauts: Array = []  ## Soldats lâchés au tiers puis aux deux tiers des pieds.
var lachers := 0
var _colis: Array[Dictionary] = []
var _compte := 0.6
var _n := 0
var _dit := false


## Ses pieds encore debout, sur combien.
func pieds() -> Vector2i:
	return Vector2i(tour.pieds_debout(), tour.nb_pieds())


func part_cassee() -> float:
	var p := pieds()
	return 1.0 - float(p.x) / maxi(p.y, 1)


## Vrai quand elle a perdu un pied et qu'elle tient encore.
func fachee() -> bool:
	return is_instance_valid(tour) and not tour.detruit and pieds().x > 0 and pieds().x < pieds().y


func dessous(p: Vector3) -> bool:
	return tour.boite_englobante().grow(MARGE).has_point(Vector3(p.x, tour.boite_englobante().get_center().y, p.z))


func _physics_process(dt: float) -> void:
	_fait_tomber(dt)
	if not monde.en_jeu or not fachee():
		return
	var h := monde.heros
	if h.sieste > 0.0 or h.carton.actif or not dessous(h.position):
		_compte = maxf(_compte, 1.0)
		return
	if not _dit:
		_dit = true
		monde.message.emit("La tour se défend ! Casse tous ses pieds, et surveille les ronds rouges.")
	camp.bruit()
	var part := part_cassee()
	if lachers < sauts.size() and part >= (lachers + 1.0) / (sauts.size() + 1.0):
		_lache_soldats(sauts[lachers])
		lachers += 1
	_compte -= dt
	if _compte <= 0.0:
		_compte = lerpf(CADENCE.x, CADENCE.y, part)
		_lance_colis(h.position + Vector3(h.velocity.x, 0, h.velocity.z) * 0.45)


func _lache_soldats(types: Array) -> void:
	var boite := tour.boite_englobante()
	Jeu.son("alarme", -10.0, 1.2)
	for k in types.size():
		if camp.gardes_debout() >= MONDE_MAX:
			return
		var a := TAU * (k + 0.5 * lachers) / types.size()
		var bord := Vector3(sin(a), 0, cos(a)) * (maxf(boite.size.x, boite.size.z) * 0.5 + 3.0)
		camp.renfort(types[k], boite.get_center() * Vector3(1, 0, 1) + bord, 22.0 + 2.0 * k)


func _lance_colis(ou: Vector3) -> void:
	var sol := Vector3(ou.x, monde.sol_sous(Vector3(ou.x, monde.heros.position.y + 1.0, ou.z)), ou.z)
	var n := Formes.new().boite(Vector3(1.5, 1.2, 1.5), Vector3.ZERO, Color(0.86, 0.66, 0.42)) \
		.boite(Vector3(1.54, 1.22, 0.3), Vector3.ZERO, Color(0.88, 0.2, 0.2)).noeud()
	n.top_level = true
	add_child(n)
	_n += 1
	_colis.append({"noeud": n, "ici": sol, "t": 0.0, "cle": "colis%d_%d" % [camp.num, _n]})
	n.global_position = sol + Vector3.UP * TRAPPE


func _fait_tomber(dt: float) -> void:
	for k in range(_colis.size() - 1, -1, -1):
		var c := _colis[k]
		c.t += dt
		var u: float = c.t / CHUTE
		monde.zones.disque(c.cle, c.ici, RAYON, Zones.DANGER, u, 1.2)
		var chute := clampf((u - 0.45) / 0.55, 0.0, 1.0)  # Il se montre à la trappe, tremble, puis lâche.
		c.noeud.global_position = c.ici + Vector3.UP * (0.6 + (TRAPPE - 0.6) * (1.0 - chute * chute))
		c.noeud.rotation = Vector3(chute * 0.5, 0.1 * sin(c.t * 40.0) * (1.0 - chute), chute * 0.3)
		if u >= 1.0:
			_ecrase(c)
			c.noeud.queue_free()
			_colis.remove_at(k)


## Le colis ne regarde pas sur qui il tombe : les soldats aussi y passent.
func _ecrase(c: Dictionary) -> void:
	var ici: Vector3 = c.ici
	var h := monde.heros
	if Vector2(h.position.x - ici.x, h.position.z - ici.z).length() < RAYON and absf(h.position.y - ici.y) < 2.6:
		if h.carton.actif:  # Un colis sur un carton : l'imposture est finie.
			h.carton.sort()
		h.blesse(blessure)
	for e: Ennemi in monde.ennemis.duplicate():
		if not e.vole and e.position.distance_to(ici) < RAYON:
			e.encaisse(60.0, (e.position - ici).normalized() * 4.0 + Vector3.UP * 5.0)
	monde.destruction.poussiere(ici + Vector3.UP * 0.4, 1.8, Color(0.9, 0.75, 0.55))
	for k in 7:
		var a := k * TAU / 7
		monde.destruction.debris(ici + Vector3.UP * 0.6, Color(0.86, 0.66, 0.42), Vector3(cos(a) * 5.0, 5.0 + k % 3, sin(a) * 5.0))
	monde.destruction.texte(ici + Vector3.UP * 2.0, "PAF !", Color(1, 0.75, 0.3), 0.8)
	monde.secousse(ici, 0.25)
	Jeu.son("boum", -8.0, 1.5)


func sauve() -> Dictionary:
	return {"lachers": lachers, "dit": _dit}


func charge(d: Dictionary) -> void:
	lachers = d.lachers
	_dit = d.dit
