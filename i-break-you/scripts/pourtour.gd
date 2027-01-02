class_name Pourtour
extends Node3D
## Tout ce que le carton contient autour du hameau et du vallon : la ferme au sud, les collines de l'ouest, les montagnes du nord.
## Du vrai sol, le même relief que la plaine (voir relief.gd), à la même maille : on y marche, on y creuse, et on va jusqu'à toucher
## le carton. Il s'arrête exactement où commencent Sol et Plaine.

const PAS := Relief.PAS
const LOT := 11  ## Cases par côté d'un morceau.
const NI := Relief.DEBUT  ## Cases d'ouest en est.
const LI := NI / LOT
const LJ := Plaine.N / LOT
const SUD := Sol.Z0
const NORD := Monde.FOND_Z - 4.0
const I_SOL := 18  ## Colonne où commence Sol, à x = -65.
const J_SUD := 18  ## La rangée qui touche le bord sud de Sol, et celle qui touche son bord nord.
const J_NORD := 85

static var _neufs: Array[Array] = []  ## Morceaux intacts, gardés d'une partie à l'autre.
static var _neufs_de := 0

var monde: Monde
var _h := PackedFloat32Array()  ## Avant les coups.
var _sol := PackedFloat32Array()
var _noeuds: Array[MeshInstance3D] = []
var _formes: Array[CollisionShape3D] = []
var _a_refaire: Array[int] = []
var _chemins: Array[MeshInstance3D] = []


func _init() -> void:
	var g := Relief.grille()
	for j in Plaine.N + 1:
		_h.append_array(g.slice(j * Relief.NX, j * Relief.NX + NI + 1))
	_sol = _h.duplicate()


## Ici, est-ce ce sol-ci ? Sinon, c'est Sol ou Plaine.
static func la(x: float, z: float) -> bool:
	return x <= Sol.X0 or (x <= Plaine.X0 and (z > SUD or z < NORD))


func _ready() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	if _neufs_de != Relief.signature():
		_neufs = []
		_neufs_de = Relief.signature()
	var neuf := _neufs.is_empty()
	for b in LI * LJ:
		var c := CollisionShape3D.new()
		corps.add_child(c)
		_formes.append(c)
		var n := MeshInstance3D.new()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		_noeuds.append(n)
		if neuf:
			_neufs.append(_maille(b))
		n.mesh = _neufs[b][0]
		c.shape = _neufs[b][1]
	for k in Ferme.CHEMINS.size():
		var n := MeshInstance3D.new()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.mesh = _ruban(k)
		add_child(n)
		_chemins.append(n)


## Où est ce point de la grille. Contre Sol, la dernière rangée s'arrête pile à son bord.
func _point(i: int, j: int, contre: bool) -> Vector3:
	var z := Plaine.Z0 - j * PAS
	if contre:
		z = SUD if j == J_SUD else (NORD if j == J_NORD else z)
	return Vector3(Relief.X0 + i * PAS, _sol[j * (NI + 1) + i], z)


func _normale(i: int, j: int) -> Vector3:
	return Vector3(Relief.a(i - 1, j) - Relief.a(i + 1, j), PAS * 2.0, Relief.a(i, j + 1) - Relief.a(i, j - 1)).normalized()


func _maille(b: int) -> Array:
	var f := Formes.new()
	var points := PackedVector3Array()
	for j in range(b / LI * LOT, (b / LI + 1) * LOT):
		for i in range(b % LI * LOT, (b % LI + 1) * LOT):
			var contre := i >= I_SOL
			if contre and j >= J_SUD and j < J_NORD:
				continue
			var p: Array[Vector3] = []
			var n4: Array[Vector3] = []
			var c4: Array[Color] = []
			var fond := 0.0
			for d: Vector2i in [Vector2i(0, 0), Vector2i(0, 1), Vector2i(1, 1), Vector2i(1, 0)]:
				var q := _point(i + d.x, j + d.y, contre)
				var n := _normale(i + d.x, j + d.y)
				fond = maxf(fond, _h[(j + d.y) * (NI + 1) + i + d.x] - q.y)
				p.append(q)
				n4.append(n)
				c4.append(couleur(q.x, q.y, q.z, n.y))
			for t: Array in [[0, 1, 2], [0, 2, 3]]:
				if fond > 0.25:
					f.triangle(p[t[0]], p[t[1]], p[t[2]], Color(Sol.ROCHE if fond > 3.0 else Sol.TERRE, 0.0).darkened(0.03 * t[1]))
				else:
					f.lisse3([p[t[0]], p[t[1]], p[t[2]]], [n4[t[0]], n4[t[1]], n4[t[2]]], [c4[t[0]], c4[t[1]], c4[t[2]]])
				points.append_array(PackedVector3Array([p[t[0]], p[t[1]], p[t[2]]]))
	if points.is_empty():
		return [null, null]
	var m := f.maillage(false)
	m.surface_set_material(0, Formes.materiau_sol())
	var s := ConcavePolygonShape3D.new()
	s.backface_collision = true
	s.set_faces(points)
	return [m, s]


## Près de Sol, sa couleur ; puis celle des collines et des montagnes.
func couleur(x: float, y: float, z: float, pente: float) -> Color:
	var c := Monde.teinte_decor(x, y, z, pente)
	var loin := Vector2(maxf(Sol.X0 - x, 0.0), maxf(z - SUD, NORD - z)).max(Vector2.ZERO)
	if loin.x < 24.0 and loin.y < 24.0:
		c = monde.sol._herbe(clampf(x, Sol.X0 + 1.0, -Sol.X0 - 1.0), clampf(z, NORD + 1.0, SUD - 1.0)).lerp(c, smoothstep(0.0, 24.0, loin.length()))
	return Ferme.teinte(x, z, c)


func hauteur(x: float, z: float) -> float:
	return _lit(_sol, x, z)


## La part verticale de la normale : 1 à plat.
func pente(x: float, z: float) -> float:
	return Vector3(hauteur(x - 1.5, z) - hauteur(x + 1.5, z), 3.0, hauteur(x, z - 1.5) - hauteur(x, z + 1.5)).normalized().y


func trou(x: float, z: float) -> float:
	return _lit(_h, x, z) - _lit(_sol, x, z)


## La hauteur exacte des triangles affichés.
func _lit(h: PackedFloat32Array, x: float, z: float) -> float:
	var i := clampf((x - Relief.X0) / PAS, 0.0, NI - 0.001)
	var j := clampf((Plaine.Z0 - z) / PAS, 0.0, Plaine.N - 0.001)
	if x > Sol.X0:  # Les deux rangées plus étroites, contre Sol.
		if z > SUD and z < 25.0:
			j = J_SUD - 1 + (25.0 - z) / (25.0 - SUD)
		elif z < NORD and j < J_NORD + 1:
			j = J_NORD + clampf((NORD - z) / 4.0, 0.0, 0.999)
	var u := i - floorf(i)
	var v := j - floorf(j)
	var k := int(j) * (NI + 1) + int(i)
	var a := h[k]
	var c := h[k + NI + 2]
	if u > v:
		var q := h[k + 1]
		return a + (q - a) * u + (c - q) * v
	var e := h[k + NI + 1]
	return a + (e - a) * v + (c - e) * u


## Comme Plaine.creuse. Les bords qui touchent Sol, Plaine et le mont Bobo ne bougent pas.
func creuse(x: float, z: float, rayon: float, profondeur: float) -> void:
	if x - rayon > Plaine.X0:
		return
	var large := maxf(rayon, 6.0) * 1.3
	for j in range(maxi(1, ceili((Plaine.Z0 - z - large) / PAS)), mini(Plaine.N - 1, floori((Plaine.Z0 - z + large) / PAS)) + 1):
		for i in range(maxi(1, ceili((x - large - Relief.X0) / PAS)), mini(NI - 2, floori((x + large - Relief.X0) / PAS)) + 1):
			var p := Vector2(Relief.X0 + i * PAS, Plaine.Z0 - j * PAS)
			if (i >= I_SOL and j >= J_SUD and j <= J_NORD) or Rect2(Montagne.X0 - 4.0, Montagne.Z1 - 4.0, Montagne.X1 - Montagne.X0 + 8.0, Montagne.Z0 - Montagne.Z1 + 8.0).has_point(p):
				continue
			var t := p.distance_to(Vector2(x, z)) / maxf(rayon, 6.0)
			var k := j * (NI + 1) + i
			var bosse := 0.5 + 0.5 * sin(i * 2.3 + j * 3.7)
			var h := _sol[k]
			if t < 1.0:
				h = minf(h, _h[k] - profondeur * (1.0 - t * t) * (0.85 + 0.3 * bosse))
			elif t < 1.3 and h >= _h[k]:
				h = maxf(h, _h[k] + 0.9 * bosse)
			if h == _sol[k]:
				continue
			_sol[k] = h
			for bi: int in [(i - 1) / LOT, i / LOT]:
				for bj: int in [(j - 1) / LOT, j / LOT]:
					if not bj * LI + bi in _a_refaire:
						_a_refaire.append(bj * LI + bi)


## Un seul morceau par pas : le sol s'ouvre sans figer le jeu.
func _physics_process(_dt: float) -> void:
	if _a_refaire.is_empty():
		return
	var b: int = _a_refaire.pop_front()
	var m := _maille(b)
	_noeuds[b].mesh = m[0]
	_formes[b].shape = m[1]
	if _a_refaire.is_empty():
		for k in _chemins.size():
			_chemins[k].mesh = _ruban(k)


## Un chemin de terre, posé sur les facettes. Il s'interrompt là où le sol est parti, et là où Sol a déjà le sien.
func _ruban(k: int) -> ArrayMesh:
	var f := Formes.new()
	var pts := Plaine.spline(Ferme.CHEMINS[k][0], false, 1.25)
	var demi: float = Ferme.CHEMINS[k][1]
	var n := pts.size()
	var cote := func(i: int) -> Vector2: return (pts[mini(i + 1, n - 1)] - pts[maxi(i - 1, 0)]).normalized().orthogonal()
	for i in n - 1:
		if not la((pts[i].x + pts[i + 1].x) * 0.5, (pts[i].y + pts[i + 1].y) * 0.5) or trou(pts[i].x, pts[i].y) > 0.4:
			continue
		for s in 4:
			var p: Array[Vector3] = []
			for e: Array in [[i, s], [i + 1, s], [i + 1, s + 1], [i, s + 1]]:
				var q: Vector2 = pts[e[0]] + cote.call(e[0]) * demi * (e[1] * 0.5 - 1.0)
				p.append(Vector3(q.x, hauteur(q.x, q.y) + 0.07, q.y))
			var c := Village.SABLE.darkened(0.03 * (i / 3 % 2))
			f.triangle(p[0], p[2], p[1], Color(c, 0.0))
			f.triangle(p[0], p[3], p[2], Color(c, 0.0))
	f.triangle(Vector3.ZERO, Vector3.ZERO, Vector3.ZERO, Color.BLACK)  # Jamais vide.
	var m := f.maillage(false)
	m.surface_set_material(0, Formes.materiau_sol())
	return m


## Assez loin des chemins pour que l'herbe pousse ?
static func hors_chemin(x: float, z: float, marge := 0.0) -> bool:
	for c: Array in Ferme.CHEMINS:
		for i in c[0].size() - 1:
			if Vector2(x, z).distance_to(Geometry2D.get_closest_point_to_segment(Vector2(x, z), c[0][i], c[0][i + 1])) < c[1] + 0.4 + marge:
				return false
	return true
