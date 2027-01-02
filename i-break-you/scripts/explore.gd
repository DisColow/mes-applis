class_name Explore
extends Node
## Ce que le héros a déjà vu de la première région, et son repère : de quoi dessiner la carte (voir plan_region.gd).
## Rangé dans la sauvegarde avec les lieux découverts (voir Contrees.sauve).

const CASE := 20.0
const VUE := 62.0  ## Jusqu'où il découvre, à pied.
const CONNU := 110  ## Au-delà de cette valeur, sur 255, l'endroit est en couleurs sur la carte.
const ARRIVE := 9.0
const PAS := 5.0
const LOT := 120  ## Points du fond calculés par image, pendant qu'on joue.

signal arrive  ## Il a atteint son repère.

var monde: Monde
var nx := 0
var nz := 0
var cases := PackedByteArray()
var avant := PackedByteArray()  ## Ce que la carte montrait la dernière fois : le reste se colorie sous ses yeux.
var repere := Vector2.INF
var _tour := 0.0
var _fond := PackedFloat32Array()  ## Couleur et hauteur, point par point : rouge, vert, bleu, hauteur.
var _fait := 0
var _texture: ImageTexture


func _ready() -> void:
	nx = ceili(monde.boite.size.x / CASE) + 1
	nz = ceili(monde.boite.size.y / CASE) + 1
	cases.resize(nx * nz)
	avant = cases.duplicate()


func _process(dt: float) -> void:
	if not monde.en_jeu or monde.armee:
		return
	avance(LOT)
	_tour -= dt
	if _tour > 0.0:
		return
	_tour = 0.25
	var p := ou()
	decouvre(p, VUE * (1.5 if monde.heros.envol.vole else 1.0))
	if repere != Vector2.INF and p.distance_to(repere) < ARRIVE:
		repere = Vector2.INF
		Jeu.son("ting", -2.0, 1.3)
		arrive.emit()


func ou() -> Vector2:
	return Vector2(monde.heros.position.x, monde.heros.position.z)


## Colorie un rond de la carte, aux bords fondus.
func decouvre(p: Vector2, r: float) -> void:
	var o := (p - monde.boite.position) / CASE
	var n := ceili(r / CASE)
	for j in range(maxi(0, roundi(o.y) - n), mini(nz - 1, roundi(o.y) + n) + 1):
		for i in range(maxi(0, roundi(o.x) - n), mini(nx - 1, roundi(o.x) + n) + 1):
			var v := int(255.0 * smoothstep(r, r * 0.55, Vector2(i, j).distance_to(o) * CASE))
			if v > cases[j * nx + i]:
				cases[j * nx + i] = v


func connu(p: Vector2) -> bool:
	var o := ((p - monde.boite.position) / CASE).clamp(Vector2.ZERO, Vector2(nx - 1.01, nz - 1.01))
	var k := int(o.y) * nx + int(o.x)
	var u := fposmod(o.x, 1.0)
	return lerpf(lerpf(cases[k], cases[k + 1], u), lerpf(cases[k + nx], cases[k + nx + 1], u), fposmod(o.y, 1.0)) > CONNU


## Pour l'ombrage : rouge, ce qu'il connaît ; vert, ce que la carte montrait déjà.
func voile() -> ImageTexture:
	var o := PackedByteArray()
	o.resize(cases.size() * 2)
	for k in cases.size():
		o[k * 2] = cases[k]
		o[k * 2 + 1] = avant[k]
	avant = cases.duplicate()
	return ImageTexture.create_from_image(Image.create_from_data(nx, nz, false, Image.FORMAT_RG8, o))


# --- Le fond de la carte : le vrai relief et ses vraies couleurs ------------------------

func _large() -> int:
	return int(monde.boite.size.x / PAS) + 1


func _long() -> int:
	return int(monde.boite.size.y / PAS) + 1


## Un peu à chaque image : l'ouverture de la carte n'attend pas.
func avance(combien: int) -> void:
	var l := _large()
	var total := l * _long()
	if _fond.is_empty():
		_fond.resize(total * 4)
	for k in range(_fait, mini(total, _fait + combien)):
		var i := k % l
		var j := k / l
		var c := _point(monde.boite.position.x + i * PAS, monde.boite.position.y + j * PAS)
		_fond[k * 4] = c.r
		_fond[k * 4 + 1] = c.g
		_fond[k * 4 + 2] = c.b
		_fond[k * 4 + 3] = c.a
	_fait = mini(total, _fait + combien)


func pret() -> bool:
	return _fait >= _large() * _long()


func fond() -> ImageTexture:
	if _texture == null:
		avance(_large() * _long())
		var im := Image.create_from_data(_large(), _long(), false, Image.FORMAT_RGBAF, _fond.to_byte_array())
		im.convert(Image.FORMAT_RGBAH)
		_texture = ImageTexture.create_from_image(im)
	return _texture


func _relief(x: float, z: float) -> float:
	return Relief.lis(Relief.grille(), Vector2(x, z))


## La couleur du sol, et sa hauteur à la place de l'opacité.
func _point(x: float, z: float) -> Color:
	var y := 0.0
	var c := Color.WHITE
	if x >= Plaine.X0:
		y = monde.plaine.hauteur(x, z)
		c = monde.plaine.couleur(x, y, z)
	elif x > Sol.X0 and z < Sol.Z0 and z > Monde.FOND_Z:
		y = monde.sol.hauteur(x, z)
		c = monde.sol._herbe(x, z)
	else:
		y = _relief(x, z)
		var n := Vector3(_relief(x - 2, z) - _relief(x + 2, z), 4.0, _relief(x, z - 2) - _relief(x, z + 2)).normalized()
		c = monde.pourtour.couleur(x, y, z, n.y)
		for p: Array in Montagne.PLATEAUX.values():  # Le mont Bobo est posé par-dessus.
			if x >= p[0] and x <= p[1] and z >= p[2] and z <= p[3] and p[4] > y:
				y = p[4]
				c = Color.WHITE if y > Montagne.NEIGE else Montagne.PIERRE.darkened(0.1)
	return Color(c.r, c.g, c.b, y)


# --- Sauvegarde -------------------------------------------------------------------

func sauve() -> Dictionary:
	return {"nx": nx, "cases": cases, "repere": repere}


## vus : les lieux déjà découverts, pour les parties d'avant la carte.
func charge(d: Dictionary, vus: Dictionary) -> void:
	repere = d.get("repere", Vector2.INF)
	var c: PackedByteArray = d.get("cases", PackedByteArray())
	if c.size() == cases.size() and d.get("nx", 0) == nx:
		cases = c.duplicate()
	else:
		decouvre(Village.PLACE, 75.0)
		for l: Array in Contrees.LIEUX:
			if vus.has(l[0]):
				decouvre(l[3], maxf(VUE, l[4] * 1.3))
	avant = cases.duplicate()
