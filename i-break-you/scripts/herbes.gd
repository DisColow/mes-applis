class_name Herbes
extends Node3D
## L'herbe autour du héros. Une petite grille le suit partout : les touffes qu'il laisse derrière lui
## sont replacées devant. Leur place ne dépend que de l'endroit. Deux couches : un gazon court et
## serré tout près, des touffes hautes et des fleurs plus loin. Chacune est découpée en carrés fixes dans le monde :
## la caméra écarte ceux qui sont hors du champ, soit les trois quarts de l'herbe.

const TEMPS := 500  ## Microsecondes par image, pas plus : l'herbe qui arrive est encore toute petite, rien ne presse.
const PAR_COUP := 8  ## Cases regardées entre deux coups d'œil à la montre.
const FLEURS := [Color(1.0, 0.98, 0.9), Color(1.0, 0.86, 0.3), Color(1.0, 0.62, 0.72), Color(0.72, 0.68, 1.0)]

var monde: Monde
var case := 1.0  ## Une touffe au plus par case, en mètres.
var cote := 10  ## Cases d'un bord à l'autre de l'herbe.
var bord := 5  ## Cases par côté d'un carré.
var vides := 30  ## Cases sans rien, en pourcentage.
var haut := 0.5
var serree := false  ## Le gazon : le réglage « Herbe épaisse » l'enlève.
var _forme: ArrayMesh
var _encre := ShaderMaterial.new()
var _carres: Array[MultiMeshInstance3D] = []
var _ou: Array[Vector2i] = []  ## Le carré du monde que montre chacun.
var _vu := PackedInt32Array()  ## Les cases déjà regardées dans chacun.
var _a_finir: Array[int] = []
var _cote := 1  ## Carrés par côté : assez pour que chacun ne montre qu'un seul endroit à la fois.
var _portee := 1.0
var _interdites := {}  ## Cases où passe une route ou un mur.
var _zones := PackedVector4Array([Vector4.ZERO, Vector4.ZERO, Vector4.ZERO, Vector4.ZERO])
var _centre := Vector2i(99999, 0)


static func gazon() -> Herbes:
	var h := Herbes.new()
	h.case = 0.95
	h.cote = 46
	h.bord = 15
	h.vides = 12
	h.haut = 0.42
	h.serree = true
	var f := Formes.new()
	for k in 6:
		var a := k * 2.4
		_brin(f, Vector3(cos(a), 0, sin(a)) * (0.1 + 0.07 * k), a + 0.6, 0.085, h.haut * (1.0 - 0.07 * k), 0.12)
	h._forme = f.maillage(false)
	return h


static func touffes() -> Herbes:
	var h := Herbes.new()
	h.case = 3.0
	h.cote = 32
	h.bord = 8
	h.vides = 45
	h.haut = 0.72
	var f := Formes.new()
	for k in 7:
		var a := k * 2.4
		_brin(f, Vector3(cos(a), 0, sin(a)) * (0.05 + 0.045 * k), a, 0.075, h.haut * (1.0 - 0.06 * k), 0.1 + 0.05 * k)
	for k in 3:  # Trois fleurs ; celles qui sont vertes ne se voient pas.
		var a := 1.0 + k * 2.1
		var c := Vector3(cos(a) * 0.3, 0.42 + 0.08 * k, sin(a) * 0.3)
		for q in 4:
			var u := Vector3(cos(q * PI / 2), 0.35, sin(q * PI / 2)) * 0.1
			var v := Vector3(cos(q * PI / 2 + 0.9), 0.35, sin(q * PI / 2 + 0.9)) * 0.1
			f.lisse3([c, c + u, c + v], [Vector3.UP, Vector3.UP, Vector3.UP], [Color(1, 1, 1, 0), Color(1, 1, 1, 0), Color(1, 1, 1, 0)])
	h._forme = f.maillage(false)
	return h


static func _brin(f: Formes, pied: Vector3, a: float, large: float, h: float, penche: float) -> void:
	var l := Vector3(-sin(a), 0, cos(a)) * large
	var bout := pied + Vector3(cos(a), 0, sin(a)) * penche + Vector3.UP * h
	f.lisse3([pied - l, bout, pied + l], [Vector3.UP, Vector3.UP, Vector3.UP], [Color.WHITE, Color.WHITE, Color.WHITE])


func _ready() -> void:
	_encre.shader = load("res://ombrages/herbe.gdshader")
	_portee = case * (cote / 2 - 1)
	_cote = ceili(2.0 * _portee / (bord * case)) + 1
	_encre.set_shader_parameter("portee", _portee)
	_encre.set_shader_parameter("haut", haut)
	_encre.set_shader_parameter("taches", Formes.taches())
	_encre.set_shader_parameter("camps", _zones)
	for k in _cote * _cote:
		var n := MultiMeshInstance3D.new()
		n.multimesh = MultiMesh.new()
		n.multimesh.transform_format = MultiMesh.TRANSFORM_3D
		n.multimesh.use_colors = true
		n.multimesh.use_custom_data = true
		n.multimesh.mesh = _forme
		n.multimesh.instance_count = bord * bord
		n.multimesh.visible_instance_count = 0
		n.visible = false
		n.material_override = _encre
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		_carres.append(n)
	_vu.resize(_cote * _cote)
	_ou.resize(_cote * _cote)
	_ou.fill(Vector2i(99999, 0))
	for b in monde.batiments:
		if b.restants == 0:
			continue
		var d := Vector2(b.taille.x, b.taille.z) * Batiment.T
		_interdit(Rect2(Vector2(b.position.x, b.position.z) - d * 0.5, d).grow(0.2))


func _interdit(r: Rect2, rond := Vector2.INF, rayon := 0.0) -> void:
	for i in range(floori(r.position.x / case), ceili(r.end.x / case)):
		for j in range(floori(r.position.y / case), ceili(r.end.y / case)):
			var p := (Vector2(i, j) + Vector2(0.5, 0.5)) * case
			if rond == Vector2.INF or p.distance_squared_to(rond) < rayon * rayon:
				_interdites[Vector2i(i, j)] = true


func _process(_dt: float) -> void:
	var h := monde.heros.position
	_encre.set_shader_parameter("heros", h)
	visible = (Jeu.reglages.herbe or not serree) and h.y < monde.hauteur(h.x, h.z) + 60.0  # De très haut, on ne la voit plus.
	if not visible:
		return
	_encre.set_shader_parameter("centre", h)
	var c := Vector2i(floori(h.x / case), floori(h.z / case))
	if c != _centre:
		var saut := (c - _centre).length() * case > 12.0
		_centre = c
		_suit(Vector2(h.x, h.z))
		if saut:  # Il vient d'arriver là : tout de suite, tout entière.
			for n in _a_finir:
				_seme(n, bord * bord)
			_a_finir.clear()
	var fin := Time.get_ticks_usec() + TEMPS
	while Time.get_ticks_usec() < fin and not _a_finir.is_empty():
		_seme(_a_finir[0], PAR_COUP)
		if _vu[_a_finir[0]] == bord * bord:
			_a_finir.pop_front()


## Les carrés à portée du héros. Ceux qu'il a laissés derrière lui servent pour ceux qui arrivent.
func _suit(p: Vector2) -> void:
	var l := bord * case
	for i in range(floori((p.x - _portee) / l), floori((p.x + _portee) / l) + 1):
		for j in range(floori((p.y - _portee) / l), floori((p.y + _portee) / l) + 1):
			var q := Vector2i(i, j)
			var n := posmod(i, _cote) + posmod(j, _cote) * _cote
			if _ou[n] == q or p.distance_to(p.clamp(Vector2(q) * l, Vector2(q + Vector2i.ONE) * l)) > _portee:
				continue
			_ou[n] = q
			_cadre(n)
			_recommence(n)


func _recommence(n: int) -> void:
	_vu[n] = 0
	_carres[n].multimesh.visible_instance_count = 0
	_carres[n].visible = false
	if not n in _a_finir:
		_a_finir.append(n)


## Regarde jusqu'à `combien` cases de ce carré, et y pose ce qui pousse. Renvoie combien il en a regardé.
func _seme(n: int, combien: int) -> int:
	var fin := mini(_vu[n] + combien, bord * bord)
	var mm := _carres[n].multimesh
	var k := mm.visible_instance_count
	for c in range(_vu[n], fin):
		if _touffe(_ou[n] * bord + Vector2i(c % bord, c / bord), k, mm):
			k += 1
	mm.visible_instance_count = k
	_carres[n].visible = k > 0
	combien = fin - _vu[n]
	_vu[n] = fin
	return combien


## La boîte du carré qui vient de changer de place : le sol n'y monte pas de plus que la moitié de sa largeur.
func _cadre(n: int) -> void:
	var l := bord * case
	var bas := INF
	var sommet := -INF
	for u in 3:
		for v in 3:
			var y := monde.hauteur((_ou[n].x + u * 0.5) * l, (_ou[n].y + v * 0.5) * l)
			bas = minf(bas, y)
			sommet = maxf(sommet, y)
	_carres[n].custom_aabb = AABB(Vector3(_ou[n].x * l, bas - l * 0.5, _ou[n].y * l), Vector3(l, sommet - bas + l + 2.0, l)).grow(1.0)


func teinte_camps(zones: PackedVector4Array) -> void:
	_zones = zones
	if is_node_ready():
		_encre.set_shader_parameter("camps", zones)


## Le sol vient de s'ouvrir : ce qui poussait là disparaît.
func refait(pos: Vector3, rayon: float) -> void:
	for n in _ou.size():
		var l := bord * case
		var p := Vector2(pos.x, pos.z)
		if p.distance_to(p.clamp(Vector2(_ou[n]) * l, Vector2(_ou[n] + Vector2i.ONE) * l)) < rayon + case:
			_recommence(n)
			_seme(n, bord * bord)
			_a_finir.erase(n)


## Pose ce qui pousse dans cette case au rang k ; faux s'il n'y pousse rien.
func _touffe(v: Vector2i, k: int, mm: MultiMesh) -> bool:
	var r := hash(v)
	if r % 100 < vides or _interdites.has(v):
		return false
	var x := (v.x + 0.1 + 0.8 * ((r >> 8) % 100) / 100.0) * case
	var z := (v.y + 0.1 + 0.8 * ((r >> 16) % 100) / 100.0) * case
	var c := _couleur_sol(x, z)
	if c.a < 0.6:
		return false
	mm.set_instance_custom_data(k, c)
	mm.set_instance_color(k, FLEURS[(r >> 12) % 4] if (r >> 5) % 5 == 0 else Color(c.r * 0.8, c.g, c.b * 0.8))
	var t := Basis(Vector3.UP, r % 628 / 100.0).scaled(Vector3.ONE * (0.75 + 0.55 * ((r >> 4) % 100) / 100.0))
	mm.set_instance_transform(k, Transform3D(t, Vector3(x, monde.hauteur(x, z) - 0.03, z)))
	return true


## Couleur du sol à cet endroit, ou transparent là où l'herbe ne pousse pas.
func _couleur_sol(x: float, z: float) -> Color:
	var a_part: Variant = monde.herbe_ici(x, z)
	if a_part != null:
		return a_part
	if monde is ZoneLibre and x > Sol.X0 + 2.0:  # Là, ce qui est raide est de la roche (ombrages/sol.gdshader).
		if Vector2(monde.hauteur(x + 1.0, z) - monde.hauteur(x - 1.0, z), monde.hauteur(x, z + 1.0) - monde.hauteur(x, z - 1.0)).length() > 1.5:
			return Color.TRANSPARENT
	if monde.eau.plage(x, z):
		return Color.TRANSPARENT
	if monde.pourtour and Pourtour.la(x, z):
		if Montagne.dedans(Vector3(x, 0, z)) or not Ferme.herbe(x, z) or absf(monde.pourtour.trou(x, z)) > 0.2:
			return Color.TRANSPARENT
		return monde.pourtour.couleur(x, monde.pourtour.hauteur(x, z), z, monde.pourtour.pente(x, z))
	var peint := monde.plaine.peinture(x, z) if x > Plaine.X0 else (monde.sol.peinture(x, z) if x > Sol.X0 else -1)
	if monde.plaine.couvert(x, z) if x > Plaine.X0 else (x > Sol.X0 and monde.sol.couvert(x, z)):
		return Color.TRANSPARENT
	if peint >= 0 and Carte.PEINTURES[peint].c.a > 0.5 and absf(monde.plaine.trou(x, z) if x > Plaine.X0 else monde.sol.trou(x, z)) < 0.1:
		return Carte.PEINTURES[peint].c
	if x > Plaine.X0:
		if x > Plaine.X1 or z < Plaine.Z1 or z > Plaine.Z0 or absf(monde.plaine.trou(x, z)) > 0.2 or Plaine.loin_des_routes(x, z) < 1.0:
			return Color.TRANSPARENT
		return monde.plaine.couleur(x, monde.hauteur(x, z), z)
	if x < Sol.X0 or z > Sol.Z0 or monde.reserve_ici(x, z) or absf(monde.sol.trou(x, z)) > 0.05 or monde.sol.sur_route(x, z):
		return Color.TRANSPARENT
	return monde.sol._herbe(x, z)
