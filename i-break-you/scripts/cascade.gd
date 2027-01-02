class_name Cascade
extends Node3D
## Une falaise d'où tombe une cascade, avec une grotte derrière le rideau d'eau et un coffre au fond.
## L'origine est au niveau de l'eau, au pied du rideau ; la grotte s'enfonce vers -z. Son bassin est creusé par Eau.
## On y entre à travers le rideau, ou par la corniche, en longeant la falaise de chaque côté.

const PROF := 15.0  ## Épaisseur de la falaise.
const EPAULE := 5.2  ## Roche de chaque côté de la chute.
const GROTTE := 8.4  ## Profondeur de la grotte.
const VOUTE := 4.8
const RIDEAU := 2.6  ## Le rideau tombe à cette distance de la paroi : on passe derrière.
const CORNICHE := 0.5  ## Hauteur du sol de la grotte et de la corniche au-dessus de l'eau.
const PIED := 6.0  ## La roche descend jusque-là sous l'eau.
const PIERRE := Color(0.95, 0.86, 0.9)
const HERBE := Color(0.5, 0.82, 0.36)
const CRISTAUX := [Color(0.45, 0.95, 1.0), Color(1.0, 0.6, 0.9), Color(0.75, 0.65, 1.0), Color(1.0, 0.85, 0.4)]

var monde: Monde
var fiche := {}  ## Son étendue d'eau, voir Eau.corps.
var large := 8.0
var haut := 12.0
var coffre: Node3D
var couvercle: Node3D
var eclats: CPUParticles3D
var ouvert := 0.0  ## De 0 (rideau plein) à 1 : on voit au travers.
var _rng := RandomNumberGenerator.new()
var _mat: ShaderMaterial
var _corps: StaticBody3D
var _bruit: AudioStreamPlayer3D
var _rond := 0.0
var _dedans := false


## Demi-largeur de la grotte.
static func demi_grotte(l: float) -> float:
	return clampf(l * 0.5 - 0.5, 2.0, 3.6)


static func demi_falaise(l: float) -> float:
	return l * 0.5 + EPAULE


## Un point du monde dans le repère d'une cascade {x, z, rot}.
static func ici(c: Dictionary, p: Vector2) -> Vector2:
	return (p - Vector2(c.x, c.z)).rotated(float(c.get("rot", 0.0)))


## Sous la roche ou sur la corniche ?
static func dans_la_roche(c: Dictionary, p: Vector2, marge := 0.0) -> bool:
	var q := ici(c, p)
	return absf(q.x) < demi_falaise(c.l) + marge and q.y < RIDEAU + marge and q.y > -PROF - marge


## Le bassin où elle tombe : un lac comme les autres, sans coffre.
static func bassin(c: Dictionary) -> Dictionary:
	var rz := clampf(float(c.l) * 0.75, 6.5, 13.0)
	var p := Vector2(c.x, c.z) + Vector2(0, rz * 0.72).rotated(-float(c.get("rot", 0.0)))
	return {"quoi": "lac", "bassin": true, "x": p.x, "z": p.y, "rot": c.get("rot", 0.0), "rx": demi_falaise(c.l) * 1.02, "rz": rz, "prof": 3.4, "monte": c.get("monte", 0.0)}


func _init(l := 8.0, h := 12.0, graine := 1) -> void:
	large = l
	haut = h
	_rng.seed = graine
	_falaise()
	_grotte()
	_rideau()


# --- La roche ----------------------------------------------------------------------

func _solide(taille: Vector3, pos: Vector3) -> void:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	c.shape = b
	c.position = pos
	_corps.add_child(c)


## Le même décalage au même endroit : les pans voisins restent soudés, et les arêtes ne sont plus droites.
static func _bosse(p: Vector3, k: float) -> Vector3:
	var h := func(a: float, b: float, c: float) -> float: return fposmod(sin(p.x * a + p.y * b + p.z * c) * 4375.85, 1.0) - 0.5
	return Vector3(h.call(12.98, 78.23, 37.71), 0.8 * h.call(39.34, 11.13, 83.15), h.call(73.15, 52.23, 9.15)) * k


## Un pan de roche cabossé, de `a` le long de `u` puis de `v`. Vu depuis `dehors`.
func _pan(f: Formes, a: Vector3, u: Vector3, v: Vector3, dehors: Vector3, coul: Color, creux := 0.4, sommet := INF) -> void:
	var nu := maxi(1, roundi(u.length() / 2.4))
	var nv := maxi(1, roundi(v.length() / 2.2))
	var pts: Array[PackedVector3Array] = []
	for j in nv + 1:
		var rang := PackedVector3Array()
		for i in nu + 1:
			var p := a + u * i / nu + v * j / nv
			if sommet < INF:  # Dehors : la roche s'évase vers le pied.
				var bas := clampf((sommet - p.y) / sommet, 0.0, 1.0)
				if bas > 0.0:
					p += _bosse(p, 0.95) + Vector3(signf(p.x) * 1.0, 0, -1.3 if p.z < -1.5 else 0.0) * bas * bas
			elif i > 0 and i < nu and j > 0 and j < nv:
				p += -dehors * _rng.randf_range(0.0, creux) + u.normalized() * _rng.randf_range(-0.6, 0.6) + v.normalized() * _rng.randf_range(-0.5, 0.5)
			rang.append(p)
		pts.append(rang)
	var envers := u.cross(v).dot(dehors) > 0.0
	for j in nv:
		for i in nu:
			var teinte := coul.lerp(Color(1.0, 0.76, 0.74), 0.45 * _rng.randf()).darkened(0.1 * _rng.randf() + 0.1 * float(j % 2))
			for t: Array in [[pts[j][i], pts[j][i + 1], pts[j + 1][i + 1]], [pts[j][i], pts[j + 1][i + 1], pts[j + 1][i]]]:
				if envers:
					f.triangle(t[0], t[2], t[1], teinte)
				else:
					f.triangle(t[0], t[1], t[2], teinte.darkened(0.03))


## Un bloc de falaise posé au fond : quatre faces, son herbe et un bourrelet clair (clair = ça s'attrape).
func _bloc(f: Formes, g: Formes, x0: float, x1: float, z0: float, z1: float, y: float, devant := true) -> void:
	var h := y + PIED
	var d := Vector3(x1 - x0, 0, 0)
	var e := Vector3(0, 0, z1 - z0)
	var m := Vector3(0, h, 0)
	if devant:
		_pan(f, Vector3(x0, -PIED, z1), d, m, Vector3.BACK, PIERRE, 0.0, y)
	_pan(f, Vector3(x0, -PIED, z0), d, m, Vector3.FORWARD, PIERRE, 0.0, y)
	_pan(f, Vector3(x0, -PIED, z0), e, m, Vector3.LEFT, PIERRE, 0.0, y)
	_pan(f, Vector3(x1, -PIED, z0), e, m, Vector3.RIGHT, PIERRE, 0.0, y)
	_pan(f, Vector3(x0, y, z0), d, e, Vector3.UP, HERBE, 0.0)


## Un rocher à facettes, sans trait, de la même roche que la montagne.
func _rocher(f: Formes, p: Vector3, r: float) -> void:
	f.boule(Vector3(r * _rng.randf_range(0.85, 1.15), r * _rng.randf_range(0.8, 1.2), r * 0.85), p, Color(0.95, 0.8, 0.83).lerp(Color(0.96, 0.74, 0.75), _rng.randf()).darkened(0.08 * _rng.randf()), 6, 3)


## Un rebord qui dépasse de la façade, plus mince vers le bas.
func _vire(f: Formes, g: Formes, x0: float, x1: float, y: float) -> void:
	var n := maxi(2, roundi((x1 - x0) / 1.7))
	var haut_ := PackedVector3Array()
	var bas := PackedVector3Array()
	for k in n + 1:
		var x := lerpf(x0, x1, float(k) / n)
		var sort := 1.5 + 0.5 * sin(k * 2.3 + y) if k > 0 and k < n else 0.9
		haut_.append(Vector3(x, y, sort))
		bas.append(Vector3(x, y - 2.6 - 0.9 * sin(k * 1.9), -0.5))
	for k in n:
		var t := PIERRE.darkened(0.05 + 0.1 * _rng.randf())
		f.triangle(haut_[k], haut_[k + 1], bas[k + 1], t)
		f.triangle(haut_[k], bas[k + 1], bas[k], t.darkened(0.04))
		var a := Vector3(haut_[k].x, y, -0.6)
		var b := Vector3(haut_[k + 1].x, y, -0.6)
		f.triangle(a, b, haut_[k + 1], HERBE)
		f.triangle(a, haut_[k + 1], haut_[k], HERBE)
		var m := (haut_[k] + haut_[k + 1]) * 0.5
		var d := haut_[k + 1] - haut_[k]
		g.boite(Vector3(d.length() + 0.15, 0.34, 0.36), m - Vector3.UP * 0.1, HERBE.lightened(0.42), Vector3(0, -atan2(d.z, d.x), 0))
	_solide(Vector3(x1 - x0, 1.2, 1.9), Vector3((x0 + x1) * 0.5, y - 0.6, 0.45))


func _falaise() -> void:
	_corps = StaticBody3D.new()
	_corps.collision_layer = 1
	_corps.collision_mask = 0
	add_child(_corps)
	var f := Formes.new()
	var g := Formes.new()
	var a := demi_grotte(large)
	var l := demi_falaise(large)
	var ruisseau := large * 0.5 + 0.9
	_bloc(f, g, -l, l, -PROF, 0.0, haut, false)
	for s: float in [-1.0, 1.0]:
		_solide(Vector3(l - a, haut + PIED, PROF), Vector3(s * (l + a) * 0.5, (haut - PIED) * 0.5, -PROF * 0.5))
	_solide(Vector3(a * 2.0, haut - VOUTE, PROF), Vector3(0, (haut + VOUTE) * 0.5, -PROF * 0.5))
	_solide(Vector3(a * 2.0, VOUTE + PIED, PROF - GROTTE), Vector3(0, (VOUTE - PIED) * 0.5, -(PROF + GROTTE) * 0.5))
	# La couture avec la montagne : des rochers de toutes les tailles, derrière la corniche pour ne pas la barrer.
	for s: float in [-1.0, 1.0]:
		var y := 0.5
		while y < haut:  # De très gros et de petits, à moitié enfouis : jamais une pile régulière.
			var r := _rng.randf_range(0.9, 1.5) if _rng.randf() < 0.45 else _rng.randf_range(2.2, 3.4)
			_rocher(f, Vector3(s * (l + _rng.randf_range(-0.2, 1.6)), y, -r * 0.55 - _rng.randf_range(0.5, 1.5)), r)
			y += r * _rng.randf_range(1.1, 2.3)
		for k in 4:
			_rocher(f, Vector3(s * lerpf(ruisseau + 0.9, l, k / 3.0), haut + 0.1, -0.9 - 0.5 * (k % 2)), _rng.randf_range(0.7, 1.2))
	# La façade, percée par l'entrée.
	for s: float in [-1.0, 1.0]:
		_pan(f, Vector3(minf(s * a, s * l), -PIED, 0), Vector3(l - a, 0, 0), Vector3(0, haut + PIED, 0), Vector3.BACK, PIERRE)
	_pan(f, Vector3(-a, VOUTE, 0), Vector3(a * 2.0, 0, 0), Vector3(0, haut - VOUTE, 0), Vector3.BACK, PIERRE)
	# La lèvre d'où l'eau tombe, et le ruisseau qui y mène.
	f.boite(Vector3(large + 1.0, 0.9, RIDEAU - 0.1), Vector3(0, haut - 0.62, RIDEAU * 0.5 - 0.1), PIERRE.darkened(0.08))
	_solide(Vector3(large + 1.0, 1.0, RIDEAU), Vector3(0, haut - 0.6, RIDEAU * 0.5))
	for s: float in [-1.0, 1.0]:
		for k in 4:
			var r := _rng.randf_range(0.7, 1.15)
			g.boule(Vector3(r, r * 0.75, r), Vector3(s * (large * 0.5 + 0.35), haut + 0.15, RIDEAU - 0.9 - k * 3.4), PIERRE.lightened(0.15).darkened(0.12 * _rng.randf()), 7, 4)
	for k in 3:
		g.boule(Vector3(1.7, 1.5, 1.4) * _rng.randf_range(0.8, 1.2), Vector3((k - 1) * large * 0.3, haut + 0.3, -PROF + 1.6), PIERRE.darkened(0.1 * _rng.randf()), 7, 4)
	# La corniche : elle rejoint la rive des deux côtés.
	f.boite(Vector3(l * 2.0 + 2.4, 1.2, RIDEAU - 0.3), Vector3(0, CORNICHE - 0.6, (RIDEAU - 0.3) * 0.5 - 0.3), PIERRE.darkened(0.14))
	_solide(Vector3(l * 2.0 + 2.4, 1.2 + PIED, RIDEAU), Vector3(0, CORNICHE - 0.6 - PIED * 0.5, RIDEAU * 0.5 - 0.5))
	# Des éboulis au pied, et des buissons sur les épaules.
	for s: float in [-1.0, 1.0]:
		for k in 5:
			var r := _rng.randf_range(0.5, 1.2)
			g.boule(Vector3(r, r * 0.7, r), Vector3(s * (large * 0.5 + 0.8 + 1.1 * k), 0.0, RIDEAU + _rng.randf_range(-0.1, 0.8)), PIERRE.darkened(0.15 * _rng.randf()), 7, 4)
		# Une vire à mi-hauteur, avec son herbe et ses buissons : la paroi n'est pas toute plate.
		var y := haut * (0.62 if s > 0.0 else 0.45)
		var x0 := ruisseau + 0.5
		_vire(f, g, minf(s * x0, s * (l + 0.5)), maxf(s * x0, s * (l + 0.5)), y)
		for k in 3:
			var r := _rng.randf_range(0.5, 0.9)
			g.boule(Vector3(r, r * 0.85, r * 0.8), Vector3(s * (x0 + 0.7 + (l - x0 - 0.9) * k * 0.5), y + r * 0.45, 0.75), Color(0.34, 0.7, 0.34).lightened(0.12 * _rng.randf()), 7, 4)
		for k in 3:  # Des lianes, de part et d'autre de la chute.
			var t := _rng.randf_range(1.8, haut * 0.6)
			var x := s * (large * 0.5 + 0.75 + 0.2 * k)
			g.cylindre(0.07, 0.07, t, Vector3(x, haut - 0.3 - t * 0.5, 0.18 + 0.05 * k), Color(0.36, 0.66, 0.34), Vector3.ZERO, 5)
			for j in int(t / 0.7):
				g.boule(Vector3(0.24, 0.14, 0.14), Vector3(x + 0.14 * (1 - 2 * (j % 2)), haut - 0.7 - j * 0.7, 0.24), Color(0.45, 0.78, 0.38), 5, 3)
	add_child(f.noeud(false))
	add_child(g.noeud())


# --- La grotte ---------------------------------------------------------------------

func _grotte() -> void:
	var a := demi_grotte(large)
	var f := Formes.new()
	var roche := Color(0.68, 0.6, 0.9)
	var fond := Vector3(0, 0, -GROTTE)
	_pan(f, Vector3(-a, 0, 0), fond, Vector3(0, VOUTE, 0), Vector3.RIGHT, roche)
	_pan(f, Vector3(a, 0, 0), fond, Vector3(0, VOUTE, 0), Vector3.LEFT, roche)
	_pan(f, Vector3(-a, 0, 0) + fond, Vector3(a * 2.0, 0, 0), Vector3(0, VOUTE, 0), Vector3.BACK, roche.darkened(0.1))
	_pan(f, Vector3(-a, VOUTE, 0) + fond, Vector3(a * 2.0, 0, 0), -fond, Vector3.DOWN, roche.darkened(0.18))
	_pan(f, Vector3(-a, CORNICHE, 0) + fond, Vector3(a * 2.0, 0, 0), -fond, Vector3.UP, Color(0.98, 0.86, 0.6), 0.0)
	_solide(Vector3(a * 2.0, 2.0 + PIED, GROTTE), Vector3(0, CORNICHE - 1.0 - PIED * 0.5, -GROTTE * 0.5))
	add_child(f.noeud(false))
	# Ce qui brille : sans ombre, comme éclairé de l'intérieur.
	var c := Formes.new()
	for s: float in [-1.0, 1.0]:
		for k in 4:
			var coul: Color = CRISTAUX[(k + int(s > 0.0)) % CRISTAUX.size()]
			for j in 3:
				Abords.cristal(c, Vector3(s * (a - 0.25), CORNICHE - 0.1, -1.6 - k * 1.9 + (j - 1) * 0.42), _rng.randf_range(0.16, 0.3), _rng.randf_range(0.8, 2.0), coul, Vector3((j - 1) * -0.25, 0, s * _rng.randf_range(0.15, 0.5)))
			Abords.cristal(c, Vector3(s * (a - 0.7 - 0.5 * (k % 2)), VOUTE + 0.1, -1.4 - k * 1.8), 0.16, _rng.randf_range(0.7, 1.5), coul, Vector3(PI, 0, 0))
	var or_ := Color(1.0, 0.82, 0.25)
	for k in 26:  # Le tas d'or.
		var r := _rng.randf_range(0.7, 1.9)
		var u := _rng.randf() * TAU
		c.cylindre(0.17, 0.17, 0.06, Vector3(cos(u) * r, CORNICHE + 0.04 + 0.34 * maxf(0.0, 1.5 - r) * _rng.randf(), -GROTTE + 2.2 + sin(u) * r * 0.75), or_.darkened(0.12 * _rng.randf()), Vector3(_rng.randf_range(-0.5, 0.5), 0, _rng.randf_range(-0.5, 0.5)), 8)
	var n := MeshInstance3D.new()
	n.mesh = c.maillage(false)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.vertex_color_use_as_albedo = true
	n.material_override = m
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	coffre = Node3D.new()
	coffre.position = Vector3(0, CORNICHE, -GROTTE + 2.2)
	coffre.scale = Vector3.ONE * 1.7
	coffre.rotation.y = PI  # Le couvercle s'ouvre vers celui qui entre.
	couvercle = Eau._boite_coffre(true).noeud()
	couvercle.position = Vector3(0, 0.62, 0.42)
	coffre.add_child(Eau._boite_coffre(false).noeud())
	coffre.add_child(couvercle)
	eclats = Eau._colonne(3.2)
	eclats.spread = 40.0
	coffre.add_child(eclats)
	add_child(coffre)
	_solide(Vector3(2.0, 3.0, 1.4), coffre.position + Vector3.UP * 1.5)


# --- L'eau qui tombe ---------------------------------------------------------------

func _rideau() -> void:
	var p := PackedVector3Array()
	var uv := PackedVector2Array()
	var idx := PackedInt32Array()
	var nx := 8
	# Le profil : l'eau quitte la lèvre, se courbe, puis tombe droit.
	var profil := [Vector2(-PROF + 2.2, haut + 0.12), Vector2(RIDEAU - 1.2, haut + 0.12), Vector2(RIDEAU - 0.35, haut), Vector2(RIDEAU - 0.02, haut - 0.6), Vector2(RIDEAU + 0.12, haut - 1.8), Vector2(RIDEAU + 0.25, haut * 0.45), Vector2(RIDEAU + 0.3, -0.5)]
	var long := 0.0
	for j in profil.size():
		if j > 0:
			long += profil[j].distance_to(profil[j - 1])
		for i in nx + 1:
			var x := (float(i) / nx - 0.5) * (large + (0.5 * float(j) / profil.size()))
			p.append(Vector3(x, profil[j].y, profil[j].x + 0.14 * cos(x * 1.4) * float(j > 2)))
			uv.append(Vector2(x, long))
	for j in profil.size() - 1:
		for i in nx:
			var k := j * (nx + 1) + i
			idx.append_array([k, k + 1, k + nx + 2, k, k + nx + 2, k + nx + 1])
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = p
	a[Mesh.ARRAY_TEX_UV] = uv
	a[Mesh.ARRAY_INDEX] = idx
	var n := MeshInstance3D.new()
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	n.mesh = m
	_mat = ShaderMaterial.new()
	_mat.shader = load("res://ombrages/rideau.gdshader")
	_mat.set_shader_parameter("demi", large * 0.5)
	_mat.set_shader_parameter("haut", haut)
	_mat.set_shader_parameter("grotte", Vector2(demi_grotte(large), VOUTE))
	n.material_override = _mat
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	# L'écume au pied, et la brume.
	var e := CPUParticles3D.new()
	var b := SphereMesh.new()
	b.radius = 0.5
	b.height = 0.8
	b.radial_segments = 7
	b.rings = 3
	e.mesh = b
	var blanc := StandardMaterial3D.new()
	blanc.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	blanc.albedo_color = Color(0.94, 0.99, 1.0)
	e.material_override = blanc
	e.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	e.visibility_range_end = 110.0
	e.amount = int(large * 3.0)
	e.lifetime = 0.75
	e.emission_shape = CPUParticles3D.EMISSION_SHAPE_BOX
	e.emission_box_extents = Vector3(large * 0.5, 0.05, 0.25)
	e.position = Vector3(0, 0.0, RIDEAU + 0.4)
	e.direction = Vector3(0, 1, 0.55)
	e.spread = 30.0
	e.gravity = Vector3(0, -9, 0)
	e.initial_velocity_min = 1.6
	e.initial_velocity_max = 3.6
	e.scale_amount_min = 0.35
	e.scale_amount_max = 1.0
	var fin := Curve.new()
	fin.add_point(Vector2(0, 0.5))
	fin.add_point(Vector2(0.3, 1))
	fin.add_point(Vector2(1, 0))
	e.scale_amount_curve = fin
	e.preprocess = 1.0
	add_child(e)


func _ready() -> void:
	_bruit = AudioStreamPlayer3D.new()
	var s: AudioStreamWAV = load("res://sons/cascade.wav")
	s.loop_mode = AudioStreamWAV.LOOP_FORWARD
	s.loop_end = s.data.size() / 2
	_bruit.stream = s
	_bruit.position = Vector3(0, 1.5, RIDEAU)
	_bruit.unit_size = 9.0
	_bruit.max_distance = 70.0
	_bruit.volume_db = -4.0
	add_child(_bruit)


## Le trésor est pris : plus rien ne brille derrière le rideau.
func eteint() -> void:
	eclats.emitting = false
	_mat.set_shader_parameter("lueur", 0.0)


func _process(dt: float) -> void:
	if monde == null or monde.heros == null or monde.camera == null:
		return
	var p := to_local(monde.heros.global_position)
	var loin := p.length()
	var joue: bool = loin < 70.0 and monde.en_jeu and Jeu.reglages.son
	if joue != _bruit.playing:
		if joue:
			_bruit.play()
		else:
			_bruit.stop()
	if loin > 60.0:
		return
	var w := demi_falaise(large)
	var oeil := to_local(monde.camera.global_position)
	var cache := absf(p.x) < w and p.z < RIDEAU + 0.5 and p.z > -PROF and p.y < haut - 1.5 and oeil.z > RIDEAU
	ouvert = move_toward(ouvert, 1.0 if cache else 0.0, dt * 3.5)
	_mat.set_shader_parameter("ouvert", ouvert)
	_rond -= dt
	if _rond <= 0.0 and loin < 45.0:
		_rond = 0.16
		var q := to_global(Vector3(_rng.randf_range(-0.5, 0.5) * large, 0, RIDEAU + _rng.randf_range(0.4, 1.6)))
		monde.eau.rond(q, global_position.y, _rng.randf_range(1.4, 2.8))
	var dedans := p.z < RIDEAU + 0.2
	if dedans != _dedans:
		_dedans = dedans
		if absf(p.x) < large * 0.5 and p.y > -2.0 and p.y < haut - 1.0 and absf(p.z - RIDEAU) < 2.0:  # À travers le rideau : la douche.
			monde.eau.plouf(monde.heros.global_position + Vector3.UP * 1.2, 0.4)
