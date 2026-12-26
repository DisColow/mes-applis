class_name Decor
extends Node3D
## La petite vallée d'un style : terrain, arbres, herbes, lac, nuages. Mêmes emplacements partout.

const RAYON := 30.0  ## La clairière où l'on joue, bien plate.
const LAC := Vector2(-20, -54)
const CHEMINS := [[Vector2(1, 44), Vector2(0, 20), Vector2(-3, 8), Vector2(-7, 2)], [Vector2(-1, 14), Vector2(5, 2), Vector2(9, -5)]]
const LAC_Y := -0.9

var style := 0
var environnement: Environment
var _bruit := FastNoiseLite.new()
var _nuages: Array[MeshInstance3D] = []


func construit(s: int) -> void:
	style = s
	_bruit.seed = 7
	_bruit.frequency = 0.02
	environnement = Styles.environnement(s)
	_terrain()
	_plante()
	_lac()
	_ciel()


func hauteur(x: float, z: float) -> float:
	var d := Vector2(x, z).length()
	if d < RAYON:
		return 0.0
	var h := (d - RAYON) * 0.10 * (0.7 + 0.9 * _bruit.get_noise_2d(x, z)) + 1.4 * smoothstep(RAYON, RAYON + 14, d) * _bruit.get_noise_2d(x * 3.0, z * 3.0)
	var m := smoothstep(75.0, 190.0, d)
	h += m * (26.0 + 62.0 * absf(_bruit.get_noise_2d(x * 0.8 + 90, z * 0.8)) + 9.0 * _bruit.get_noise_2d(x * 4.0, z * 4.0))
	if z > 30.0:
		h = lerpf(h, h * 0.4, smoothstep(30, 90, z))
	var l := Vector2(x, z).distance_to(LAC)
	return lerpf(-3.2, h, smoothstep(17.0, 31.0, l))


static func _au_chemin(p: Vector2) -> float:
	var m := 1e9
	for c: Array in CHEMINS:
		for i in c.size() - 1:
			m = minf(m, p.distance_to(Geometry2D.get_closest_point_to_segment(p, c[i], c[i + 1])))
	return m


func _couleur(p: Vector3, pente: float) -> Color:
	var v := Vector2(p.x, p.z)
	var c := Styles.coul("herbe", style).lerp(Styles.coul("herbe2", style), clampf(0.5 + 1.6 * _bruit.get_noise_2d(p.x * 3.0, p.z * 3.0), 0, 1))
	if _au_chemin(v) < 1.7 + 0.8 * _bruit.get_noise_2d(p.x * 9.0, p.z * 9.0):
		return Styles.coul("chemin", style)
	if p.y < LAC_Y + 0.45 and v.distance_to(LAC) < 34.0:
		return Styles.coul("chemin", style).lightened(0.1)
	if p.y > 2.0:
		c = c.lerp(Styles.coul("pente", style), smoothstep(2.0, 9.0, p.y))
	if p.y > 17.0 + 8.0 * _bruit.get_noise_2d(p.x * 2.0, p.z * 2.0) or pente < 0.72:
		c = Styles.coul("roche", style)
	if p.y > 38.0 + 14.0 * _bruit.get_noise_2d(p.x * 2.0 + 50, p.z * 2.0):
		c = Styles.coul("neige", style)
	return c


func _terrain() -> void:
	var f := Formes.new()
	if style == Styles.VOXEL:
		_terrain_voxel(f)
	else:
		_terrain_mailles(f)
	var n := MeshInstance3D.new()
	n.mesh = f.maillage(style)
	n.material_override = Styles.matiere(style, 0.0, false)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)


func _terrain_mailles(f: Formes) -> void:
	var n := 46
	var rng := RandomNumberGenerator.new()
	rng.seed = 5
	var pts: Array[Vector3] = []
	for i in range(-n, n + 1):
		for j in range(-n, n + 1):
			var u := float(i) / n
			var w := float(j) / n
			var x := (u * 0.32 + u * absf(u) * 0.68) * 240.0
			var z := (w * 0.32 + w * absf(w) * 0.68) * 240.0
			var pas := 240.0 / n * (0.32 + 1.36 * maxf(absf(u), absf(w)))
			x += rng.randf_range(-0.27, 0.27) * pas
			z += rng.randf_range(-0.27, 0.27) * pas
			pts.append(Vector3(x, hauteur(x, z), z))
	var l := 2 * n + 1
	var doux := style == Styles.JOUET
	var normales := PackedVector3Array()
	var teintes := PackedColorArray()
	if doux:
		for p in pts:
			var e := 1.5
			var g := Vector3(hauteur(p.x - e, p.z) - hauteur(p.x + e, p.z), 2.0 * e, hauteur(p.x, p.z - e) - hauteur(p.x, p.z + e)).normalized()
			normales.append(g)
			teintes.append(_couleur(p, g.y))
	for i in l - 1:
		for j in l - 1:
			var a := i * l + j
			var tris := [[a, a + l, a + l + 1], [a, a + l + 1, a + 1]] if (i + j) % 2 else [[a, a + l, a + 1], [a + l, a + l + 1, a + 1]]
			for t: Array in tris:
				var p0: Vector3 = pts[t[0]]
				var p1: Vector3 = pts[t[1]]
				var p2: Vector3 = pts[t[2]]
				if doux:
					f.triangle(p0, p1, p2, Vector3.UP, teintes[t[0]], teintes[t[1]], teintes[t[2]], [normales[t[0]], normales[t[1]], normales[t[2]]])
				else:
					var g := (p1 - p0).cross(p2 - p0).normalized()
					var m := (p0 + p1 + p2) / 3.0
					var c := _couleur(m, absf(g.y))
					var k := Formes._alea(m)
					c = c.lightened(k * 0.07) if style != Styles.BD else c
					f.triangle(p0, p1, p2, Vector3.UP, c, c, c)


## Des colonnes de cubes, de plus en plus gros vers les montagnes.
func _terrain_voxel(f: Formes) -> void:
	for zone: Array in [[1.0, 0.0, 44.0], [2.0, 44.0, 84.0], [4.0, 84.0, 244.0]]:
		var pas: float = zone[0]
		var n := int(zone[2] / pas)
		var trou := int(zone[1] / pas)
		var haut := {}
		for i in range(-n - 1, n + 1):
			for j in range(-n - 1, n + 1):
				haut[Vector2i(i, j)] = roundf(hauteur((i + 0.5) * pas, (j + 0.5) * pas) / pas) * pas
		for i in range(-n, n):
			for j in range(-n, n):
				if i >= -trou and i < trou and j >= -trou and j < trou:
					continue
				var h: float = haut[Vector2i(i, j)]
				var x := i * pas
				var z := j * pas
				var c := _couleur(Vector3(x + pas * 0.5, h, z + pas * 0.5), 1.0)
				var k := Formes._alea(Vector3(i, j, pas))
				c = c.lightened(k * 0.08).darkened((1.0 - k) * 0.05)
				var coins := [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]
				var ps := []
				var cs := []
				for q: Vector2i in coins:
					var o := 0
					for w: Vector2i in [Vector2i(-1, -1), Vector2i(0, -1), Vector2i(-1, 0), Vector2i(0, 0)]:
						if haut[Vector2i(i, j) + q + w] > h:
							o += 1
					ps.append(Vector3(x + q.x * pas, h, z + q.y * pas))
					cs.append(c.darkened(0.12 * mini(o, 3)))
				f.triangle(ps[0], ps[1], ps[2], Vector3.UP, cs[0], cs[1], cs[2])
				f.triangle(ps[0], ps[2], ps[3], Vector3.UP, cs[0], cs[2], cs[3])
				for d: Vector2i in [Vector2i(1, 0), Vector2i(-1, 0), Vector2i(0, 1), Vector2i(0, -1)]:
					var b: float = haut[Vector2i(i, j) + d]
					var bord := (i + d.x == trou or i + d.x == -trou - 1 or j + d.y == trou or j + d.y == -trou - 1) or absi(i + d.x) >= n or absi(j + d.y) >= n
					if bord:  # Ferme la jonction entre deux tailles de cubes.
						b = minf(b, h) - pas * 2.0
					if b >= h:
						continue
					var dv := Vector3(d.x, 0, d.y)
					var cote := Vector3(-d.y, 0, d.x)
					var m := Vector3(x + pas * 0.5, 0, z + pas * 0.5) + dv * pas * 0.5
					var a0 := m - cote * pas * 0.5
					var a1 := m + cote * pas * 0.5
					var terre := (c.lerp(Styles.coul("tronc", style).lightened(0.2), 0.55) if h < 12.0 else c).darkened(0.05)
					var y := h
					while y > b:
						var y2 := maxf(b, y - pas)
						var t1 := c if y == h and h < 12.0 else terre
						var t2 := terre.darkened(0.2 if y2 <= b else 0.0)
						f.triangle(a0 + Vector3.UP * y, a1 + Vector3.UP * y, a1 + Vector3.UP * y2, dv, t1, t1, t2)
						f.triangle(a0 + Vector3.UP * y, a1 + Vector3.UP * y2, a0 + Vector3.UP * y2, dv, t1, t2, t2)
						y = y2


func _sol(x: float, z: float) -> float:
	if style != Styles.VOXEL:
		return hauteur(x, z) - 0.08
	var m := maxf(absf(x), absf(z))
	var pas := 1.0 if m < 44.0 else (2.0 if m < 84.0 else 4.0)
	return roundf(hauteur((floorf(x / pas) + 0.5) * pas, (floorf(z / pas) + 0.5) * pas) / pas) * pas


func _multi(maille: Mesh, places: Array[Transform3D], vent: float, ombre: bool, teintes := PackedColorArray(), trait_ := true, loin := 0.0) -> void:
	if places.is_empty():
		return
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = maille
	mm.instance_count = places.size()
	for i in places.size():
		mm.set_instance_transform(i, places[i])
		mm.set_instance_color(i, teintes[i] if i < teintes.size() else Color.WHITE)
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.material_override = Styles.matiere(style, vent, trait_)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if ombre else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	if loin > 0.0:
		n.visibility_range_end = loin
	add_child(n)


func _plante() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 26
	var lots := {}
	for k in 330:
		var a := rng.randf() * TAU
		var d := 31.0 + 62.0 * pow(rng.randf(), 1.3)
		var x := cos(a) * d
		var z := sin(a) * d
		var genre := rng.randi() % 10
		var e := rng.randf_range(0.8, 1.45)
		var tour := rng.randf() * TAU
		if Vector2(x, z).distance_to(LAC) < 27.0 or _au_chemin(Vector2(x, z)) < 5.0 or absf(x + 20.0 * z / 54.0 * -1.0) < 5.0 and z < 0:
			continue
		if _bruit.get_noise_2d(x * 1.6, z * 1.6) < -0.22:
			continue
		if z > 14.0 and d < 40.0:
			continue
		var cle := "pin" if genre < 6 else ("feuillu" if genre < 9 else "rocher")
		cle += str(k % 2)
		if not lots.has(cle):
			lots[cle] = [] as Array[Transform3D]
		if style == Styles.VOXEL:  # Les cubes restent bien droits.
			tour = roundf(tour / (PI / 2)) * PI / 2
			e = 1.0 if e < 1.12 else 1.25
			x = floorf(x) + 0.5
			z = floorf(z) + 0.5
		lots[cle].append(Transform3D(Basis(Vector3.UP, tour) * e, Vector3(x, _sol(x, z), z)))
	for cle: String in lots:
		var v := int(cle.right(1))
		var m := Modeles.pin(style, v) if cle.begins_with("pin") else (Modeles.feuillu(style, v) if cle.begins_with("feuillu") else Modeles.rocher(style, v))
		var vent := 0.012 if style != Styles.ACTUEL and style != Styles.VOXEL and not cle.begins_with("rocher") else 0.0
		_multi(m, lots[cle], vent, true)
	if style == Styles.ACTUEL:
		return
	# Herbes et fleurs, rangées par carrés pour ne dessiner que ce que l'on voit.
	var nombre: int = [0, 15000, 1500, 1100, 5200][style]
	var carres := {}
	for k in nombre:
		var a := rng.randf() * TAU
		var d := 46.0 * sqrt(rng.randf())
		var x := cos(a) * d
		var z := sin(a) * d
		var v := Vector2(x, z)
		var fleur := rng.randf() < (0.05 if style == Styles.AUBE else 0.22) * (1.0 + _bruit.get_noise_2d(x * 4.0, z * 4.0) * 2.0)
		var e := rng.randf_range(0.7, 1.25)
		var tour := rng.randf() * TAU
		if _au_chemin(v) < 2.1 or v.distance_to(LAC) < 25.0 or Zone.sous_batiment(v):
			continue
		if style != Styles.AUBE and _bruit.get_noise_2d(x * 5.0, z * 5.0) < -0.05:
			continue
		if style == Styles.AUBE:
			e *= 0.75 + 0.9 * clampf(0.5 + _bruit.get_noise_2d(x * 3.0, z * 3.0) * 1.6, 0.0, 1.0)
		if style == Styles.VOXEL:
			tour = roundf(tour / (PI / 2)) * PI / 2
			e = 1.0
			x = roundf(x / 0.1333) * 0.1333
			z = roundf(z / 0.1333) * 0.1333
		var cle := Vector3i(floori(x / 16.0), floori(z / 16.0), 1 if fleur else 0)
		if not carres.has(cle):
			carres[cle] = [[] as Array[Transform3D], PackedColorArray()]
		carres[cle][0].append(Transform3D(Basis(Vector3.UP, tour) * e, Vector3(x, _sol(x, z) + (0.06 if style != Styles.VOXEL else 0.0), z)))
		carres[cle][1].append(Color.WHITE.darkened(rng.randf() * 0.14))
	for cle: Vector3i in carres:
		_multi(Modeles.touffe(style, cle.z), carres[cle][0], 0.16 if style != Styles.VOXEL else 0.0, false, carres[cle][1], false, 62.0)


func _lac() -> void:
	var p := PlaneMesh.new()
	p.size = Vector2(70, 70)
	var n := MeshInstance3D.new()
	n.mesh = p
	n.position = Vector3(LAC.x, LAC_Y if style != Styles.VOXEL else LAC_Y - 0.25, LAC.y)
	n.material_override = Styles.eau(style)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)


func _ciel() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 3
	for k in 13:
		var n := MeshInstance3D.new()
		n.mesh = Modeles.nuage(style, k % 3)
		n.material_override = Styles.matiere(style)
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var a := k * TAU / 13.0 + rng.randf() * 0.3
		var d := rng.randf_range(120, 190)
		n.position = Vector3(cos(a) * d, rng.randf_range(62, 92), sin(a) * d)
		if style != Styles.VOXEL:
			n.rotation.y = -a + PI / 2
		n.scale = Vector3.ONE * rng.randf_range(0.7, 1.15)
		add_child(n)
		_nuages.append(n)


func _process(dt: float) -> void:
	for n in _nuages:
		n.position.x += dt * 0.8
		if n.position.x > 200.0:
			n.position.x -= 400.0
