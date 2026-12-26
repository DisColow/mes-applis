class_name Sol
extends Node3D
## Le sol de la zone de jeu. Il est plat et peu coûteux tant qu'on n'y touche pas ; une dalle
## creusée devient une grille fine de 2 m, avec son propre maillage et sa propre collision.

const X0 := -65.0
const Z0 := 22.0  ## Bord sud ; la grille avance vers le nord (z décroissant).
const PAS := 2.0
const DALLE := 13  ## Cases fines par côté de dalle, soit 26 m.
const COLONNES := 5
const RANGEES := 13
const NX := COLONNES * DALLE + 1
const NZ := RANGEES * DALLE + 1
const COTE := PAS * DALLE
const TERRE := Color(0.68, 0.42, 0.3)
const ROCHE := Color(0.5, 0.38, 0.56)

var monde: Monde
var creuse_total := 0  ## Nombre de points de grille abaissés.
var _hauteurs := PackedFloat32Array()
var _intact := MeshInstance3D.new()
var _dalles: Array[MeshInstance3D] = []
var _formes: Array[CollisionShape3D] = []
var _creusees := PackedByteArray()
var _a_refaire: Array[int] = []
var _teintes := PackedColorArray()
var _routes: Array[Dictionary] = []


func _init() -> void:
	_hauteurs.resize(NX * NZ)
	_creusees.resize(COLONNES * RANGEES)
	var rng := RandomNumberGenerator.new()
	rng.seed = 77
	for k in COLONNES * RANGEES * 8:  # Quatre grands carreaux par dalle, deux triangles chacun.
		_teintes.append(Color(rng.randf() * 0.09, rng.randf() * 0.05, 0))


func route(x0: float, x1: float, z0: float, z1: float, y: float, c: Color) -> void:
	_routes.append({"r": Rect2(x0, z1, x1 - x0, z0 - z1), "y": y, "c": c})


func _ready() -> void:
	_intact.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_intact)
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	for d in COLONNES * RANGEES:
		var r := _cadre(d)
		var c := _boite(corps, Vector3(COTE, 6, COTE), Vector3(r.get_center().x, -3, r.get_center().y))
		_formes.append(c)
		_dalles.append(null)
	# Autour de la zone de jeu, et tout au fond par sécurité.
	var zc := Z0 - RANGEES * COTE * 0.5
	for s: float in [-1.0, 1.0]:
		_boite(corps, Vector3(300, 6, 900), Vector3(s * (150 - X0), -3 if s < 0.0 else -24, zc))  # Bien plus bas sous la plaine, qui se creuse.
		_boite(corps, Vector3(-X0 * 2, 6, 300), Vector3(0, -3, zc + s * (150 + RANGEES * COTE * 0.5)))
	_boite(corps, Vector3(900, 4, 900), Vector3(0, -12, zc))
	_refait_intact()


func _boite(corps: StaticBody3D, taille: Vector3, pos: Vector3) -> CollisionShape3D:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	c.shape = b
	c.position = pos
	corps.add_child(c)
	return c


func _cadre(d: int) -> Rect2:
	return Rect2(X0 + (d % COLONNES) * COTE, Z0 - (d / COLONNES + 1) * COTE, COTE, COTE)


func hauteur(x: float, z: float) -> float:
	var i := clampf((x - X0) / PAS, 0, NX - 1.001)
	var j := clampf((Z0 - z) / PAS, 0, NZ - 1.001)
	var a := int(i)
	var b := int(j)
	var u := i - a
	var v := j - b
	var k := b * NX + a
	return lerpf(lerpf(_hauteurs[k], _hauteurs[k + 1], u), lerpf(_hauteurs[k + NX], _hauteurs[k + NX + 1], u), v)


## Couleur de l'herbe : de grands triangles, identiques sur le sol intact et sur le sol creusé.
func _herbe(x: float, z: float) -> Color:
	var g := COTE * 0.5
	var i := clampi(int((x - X0) / g), 0, COLONNES * 2 - 1)
	var j := clampi(int((Z0 - z) / g), 0, RANGEES * 2 - 1)
	var haut := fposmod(x - X0, g) > fposmod(Z0 - z, g)
	var t := _teintes[(j * COLONNES * 2 + i) * 2 + (1 if haut else 0)]
	var c := Color(0.48, 0.8, 0.35)
	if z < -155.0:
		c = Color(0.78, 0.77, 0.84)
	elif z < -65.0:
		c = Color(0.68, 0.84, 0.36)
	return c.lightened(t.r).darkened(t.g)


func _surface(x: float, z: float) -> Color:
	# La route se décide case par case, sinon son bord serait en dents de scie.
	var i := Vector2(X0 + (floorf((x - X0) / PAS) + 0.5) * PAS, Z0 - (floorf((Z0 - z) / PAS) + 0.5) * PAS)
	var c := _herbe(x, z)
	for r in _routes:
		if r.r.size.x > 1.0 and r.r.has_point(i):
			c = r.c
	return c


func _refait_intact() -> void:
	var f := Formes.new()
	var g := COTE * 0.5
	for d in COLONNES * RANGEES:
		if _creusees[d]:
			continue
		var r := _cadre(d)
		for i in 2:
			for j in 2:
				var a := Vector3(r.position.x + i * g, 0, r.end.y - j * g)
				var b := a + Vector3(g, 0, 0)
				var c := a + Vector3(g, 0, -g)
				var e := a + Vector3(0, 0, -g)
				var m := (a + c) * 0.5
				f.triangle(a, e, c, _herbe(m.x - 1, m.z - 1))
				f.triangle(a, c, b, _herbe(m.x + 1, m.z + 1))
		for v in _routes:
			var q: Rect2 = v.r.intersection(r)
			if q.size.x > 0.01 and q.size.y > 0.01:
				var y: float = v.y
				var h1 := Vector3(q.position.x, y, q.position.y)
				var h2 := Vector3(q.end.x, y, q.position.y)
				var b1 := Vector3(q.position.x, y, q.end.y)
				var b2 := Vector3(q.end.x, y, q.end.y)
				f.triangle(b1, h1, h2, v.c)
				f.triangle(b1, h2, b2, v.c)
	_intact.mesh = f.maillage(false)


## Creuse une cuvette ronde. Le bord est légèrement soulevé, comme de la terre repoussée.
func creuse(x: float, z: float, rayon: float, profondeur: float) -> void:
	var touchees := {}
	var large := rayon * 1.35
	for i in range(maxi(1, ceili((x - large - X0) / PAS)), mini(NX - 2, floori((x + large - X0) / PAS)) + 1):
		for j in range(maxi(1, ceili((Z0 - z - large) / PAS)), mini(NZ - 2, floori((Z0 - z + large) / PAS)) + 1):
			var p := Vector2(X0 + i * PAS, Z0 - j * PAS)
			var bosse := 0.35 * sin(p.x * 1.9 + p.y * 2.7) + 0.25 * sin(p.x * 4.1 - p.y * 3.3)
			var t := p.distance_to(Vector2(x, z)) / rayon + bosse * 0.16
			var k := j * NX + i
			var h := _hauteurs[k]
			var n := h
			if t < 1.0:
				n = minf(h, -profondeur * (1.0 - t * t) * (1.0 + bosse * 0.3))
			elif t < 1.35 and h > -0.05:
				n = maxf(h, (1.35 - t) * 2.6 * (0.7 + bosse))
			if is_equal_approx(n, h):
				continue
			if n < -0.3 and h >= -0.3:
				creuse_total += 1
			_hauteurs[k] = n
			for di: int in [i - 1, i]:
				for dj: int in [j - 1, j]:
					touchees[(dj / DALLE) * COLONNES + di / DALLE] = true
	for d: int in touchees:
		if not d in _a_refaire:
			_a_refaire.append(d)


## Deux dalles refaites par pas au maximum : la tranchée s'ouvre sans figer le jeu.
func _physics_process(_dt: float) -> void:
	var neuve := false
	for n in mini(2, _a_refaire.size()):
		var d: int = _a_refaire.pop_front()
		neuve = neuve or not _creusees[d]
		_refait_dalle(d)
	if neuve:
		_refait_intact()


func _refait_dalle(d: int) -> void:
	_creusees[d] = 1
	var f := Formes.new()
	var points := PackedVector3Array()
	var i0 := (d % COLONNES) * DALLE
	var j0 := (d / COLONNES) * DALLE
	for j in range(j0, j0 + DALLE):
		for i in range(i0, i0 + DALLE):
			var k := j * NX + i
			var x := X0 + i * PAS
			var z := Z0 - j * PAS
			var a := Vector3(x, _hauteurs[k], z)
			var b := Vector3(x + PAS, _hauteurs[k + 1], z)
			var c := Vector3(x + PAS, _hauteurs[k + NX + 1], z - PAS)
			var e := Vector3(x, _hauteurs[k + NX], z - PAS)
			for t: Array in [[a, e, c], [a, c, b]]:
				var m: Vector3 = (t[0] + t[1] + t[2]) / 3.0
				var coul := _surface(m.x, m.z)
				if m.y < -2.4:
					coul = ROCHE.lightened(0.06 * ((i * 7 + j * 3) % 3))
				elif absf(m.y) > 0.12:
					coul = TERRE.lightened(0.06 * ((i * 5 + j * 3) % 4))
				f.triangle(t[0], t[1], t[2], coul)
				points.append_array(PackedVector3Array(t))
	if _dalles[d] == null:
		_dalles[d] = MeshInstance3D.new()
		add_child(_dalles[d])
	_dalles[d].mesh = f.maillage(false)
	var s := ConcavePolygonShape3D.new()
	s.backface_collision = true
	s.set_faces(points)
	_formes[d].shape = s
	_formes[d].position = Vector3.ZERO
