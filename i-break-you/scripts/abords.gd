class_name Abords
extends RefCounted
## L'habillage des limites : ce qui entoure les passages fermés et le massif du tunnel. Rien que du décor, la physique est
## posée par passages.gd et barrages.gd. Chaque endroit annonce de loin ce qu'il cache : une haie de roses pour le
## jardin, des cubes géants pour les jouets, une cascade pour la source, des cristaux pour l'arc-en-ciel, une enceinte
## de béton pour le hangar. Derrière, une vraie colline rejoint les montagnes.

const HERBES := [Color(0.5, 0.82, 0.36), Color(0.62, 0.83, 0.38), Color(0.5, 0.84, 0.5), Color(0.6, 0.82, 0.62), Color(0.66, 0.74, 0.68)]
const HAUT := 8.4
const SABLE := Color(1.0, 0.87, 0.72)
const FEUILLE := Color(0.4, 0.76, 0.34)
const VIFS := [Color(1.0, 0.42, 0.4), Color(1.0, 0.8, 0.28), Color(0.36, 0.76, 0.98), Color(0.5, 0.86, 0.42), Color(1.0, 0.6, 0.82), Color(0.72, 0.55, 1.0)]
const DEHORS := -0.9  ## La façade, dans le repère d'un passage : la carte s'arrête à z = 0.


# --- Outils ------------------------------------------------------------------------

## Des points réguliers le long d'une ligne : {"p", "dehors", "cap", "u"}. `cap` tourne +z vers celui qui regarde.
static func pas(ligne: PackedVector2Array, ecart: float, cote := 1.0) -> Array[Dictionary]:
	var r: Array[Dictionary] = []
	var u := 0.0
	for i in ligne.size() - 1:
		var d := ligne[i + 1] - ligne[i]
		var n := maxi(1, roundi(d.length() / ecart))
		var dehors := Vector2(d.y, -d.x).normalized() * cote
		for j in n:
			r.append({"p": ligne[i] + d * (j + 0.5) / n, "dehors": dehors, "cap": atan2(-dehors.x, -dehors.y), "u": u + d.length() * (j + 0.5) / n, "l": d.length() / n})
		u += d.length()
	return r


## Une paroi à facettes, en strates, avec un bourrelet d'herbe en haut. `haut` et `pied` : une hauteur pour chaque point.
static func paroi(f: Formes, ligne: PackedVector2Array, haut: Callable, pied: Callable, coul: Color, herbe: Color, rng: RandomNumberGenerator, cote := 1.0, creux := 0.75, rangs := 4) -> void:
	var pts := PackedVector2Array()
	for i in ligne.size() - 1:
		var n := maxi(1, roundi(ligne[i].distance_to(ligne[i + 1]) / 2.3))
		for j in n:
			pts.append(ligne[i].lerp(ligne[i + 1], float(j) / n))
	pts.append(ligne[-1])
	var dos := PackedVector2Array()
	for i in pts.size():
		var a := pts[i] - pts[maxi(i - 1, 0)]
		var b := pts[mini(i + 1, pts.size() - 1)] - pts[i]
		var na := Vector2(a.y, -a.x).normalized()
		var nb := Vector2(b.y, -b.x).normalized()
		dos.append((na + nb).normalized() * cote if na + nb != Vector2.ZERO else Vector2.ZERO)
	var grille: Array[PackedVector3Array] = []
	for i in pts.size():
		var y0: float = pied.call(pts[i].x, pts[i].y) - 1.0
		var y1: float = haut.call(pts[i].x, pts[i].y)
		var colonne := PackedVector3Array()
		var eperon := rng.randf() * creux
		for j in rangs + 1:
			var t := float(j) / rangs
			var recul := t * 0.35 + eperon * (0.4 + 0.6 * t) + rng.randf() * 0.3 * creux
			var y := lerpf(y0, y1, t)
			if j > 0 and j < rangs:
				y += rng.randf_range(-0.25, 0.25) * (y1 - y0) / rangs
			var q := pts[i] + dos[i] * recul
			colonne.append(Vector3(q.x, y, q.y))
		grille.append(colonne)
	for i in pts.size() - 1:
		for j in rangs:
			var a := grille[i][j]
			var b := grille[i + 1][j]
			var c := grille[i + 1][j + 1]
			var d := grille[i][j + 1]
			var t := coul.darkened(0.1 * float(j % 2) + 0.07 * rng.randf()).lerp(herbe, 0.3 if j == 0 else 0.0)
			_face(f, a, b, d, t, cote)
			_face(f, b, c, d, t.lightened(0.06 + 0.06 * rng.randf()), cote)
	# L'herbe déborde du haut en petites langues.
	for i in pts.size() - 1:
		var a := grille[i][rangs]
		var b := grille[i + 1][rangs]
		var da := Vector3(dos[i].x, 0, dos[i].y)
		var db := Vector3(dos[i + 1].x, 0, dos[i + 1].y)
		var vif := herbe.lightened(0.05 + 0.12 * rng.randf())
		var a1 := a - da * 0.3 + Vector3.UP * 0.12
		var b1 := b - db * 0.3 + Vector3.UP * 0.12
		var milieu := (a1 + b1) * 0.5 + Vector3.DOWN * rng.randf_range(0.8, 1.7)
		var bas := Vector3.DOWN * 0.5
		_face(f, a1 + bas, milieu, a1, vif.darkened(0.08), cote)
		_face(f, milieu, b1, a1, vif.darkened(0.04), cote)
		_face(f, milieu, b1 + bas, b1, vif.darkened(0.08), cote)
		var a2 := a + da * 2.4 + Vector3.UP * 0.1
		var b2 := b + db * 2.4 + Vector3.UP * 0.1
		_face(f, a1, b1, b2, vif, cote)
		_face(f, a1, b2, a2, vif, cote)


static func _face(f: Formes, a: Vector3, b: Vector3, c: Vector3, coul: Color, cote: float) -> void:
	if cote > 0.0:
		f.triangle(a, c, b, coul)
	else:
		f.triangle(a, b, c, coul)


static func buisson(f: Formes, p: Vector3, r: float, c: Color, rng: RandomNumberGenerator) -> void:
	f.boule(Vector3(r, r * 0.85, r), p + Vector3.UP * r * 0.35, c, 7, 4)
	f.boule(Vector3.ONE * r * 0.66, p + Vector3(r * 0.8, r * 0.15, r * rng.randf_range(-0.4, 0.4)), c.lightened(0.08), 6, 3)


## Des lianes fleuries qui pendent d'un rebord, contre la paroi.
static func liane(f: Formes, p: Vector3, cap: float, long: float, rng: RandomNumberGenerator, fleur := Color.TRANSPARENT) -> void:
	var b := Basis(Vector3.UP, cap)
	var n := maxi(2, roundi(long / 0.8))
	for j in n:
		var t := float(j) / n
		var q := p + b * Vector3(sin(j * 1.7 + p.x) * 0.22, -long * t, 0.12)
		var r := lerpf(0.5, 0.2, t)
		f.boule(Vector3(r, 0.5, r * 0.7), q, FEUILLE.darkened(0.1 * rng.randf()), 5, 3)
		if fleur.a > 0.0 and j % 2:
			f.boule(Vector3.ONE * 0.2, q + b * Vector3(0.25, 0, 0.34), fleur, 5, 3)


static func cristal(f: Formes, p: Vector3, r: float, h: float, c: Color, rot: Vector3) -> void:
	var b := Basis.from_euler(rot)
	f.cylindre(r * 0.8, r, h * 0.7, p + b * Vector3(0, h * 0.35, 0), c, rot, 6)
	f.cylindre(r, 0.02, h * 0.3, p + b * Vector3(0, h * 0.85, 0), c.lightened(0.25), rot, 6)


# --- Les passages --------------------------------------------------------------------

## La hauteur de la colline, dans le repère d'un passage : elle s'abaisse sur les côtés, le long de la carte.
static func _crete(x: float, z: float) -> float:
	var cotes := lerpf(smoothstep(21.0, 9.0, absf(x)), smoothstep(31.0, 21.0, absf(x)), smoothstep(-6.0, -20.0, z))
	return (HAUT + 0.9 * sin(x * 0.43 + z * 0.31) + 0.7 * sin(z * 0.57)) * cotes


static func _loin(x: float, z: float) -> float:
	var g := Vector2(maxf(absf(x) - Passages.GORGE - 0.7, 0.0), maxf(-Passages.GORGE_FIN - z, 0.0)).length()
	var c := Vector2(maxf(absf(x) - Passages.LARGE - 0.8, 0.0), maxf(maxf(z + Passages.GORGE_FIN, -Passages.FOND - 1.8 - z), 0.0)).length()
	return minf(minf(g, c), DEHORS - z)


static func passage(n: Node3D, k: int, rng: RandomNumberGenerator) -> void:
	n.add_child(_colline(k))
	var f := Formes.new()  # Les grandes faces, sans trait.
	var g := Formes.new()  # Les objets, cernés comme le reste du jeu.
	var gorge := Passages.GORGE + 0.7
	var large := Passages.LARGE + 0.8
	var fin := Passages.GORGE_FIN
	var fond := Passages.FOND + 1.8
	# De la façade ouest à la façade est, en faisant le tour de la clairière.
	var ligne := PackedVector2Array([Vector2(-19, -3.2), Vector2(-14, -1.5), Vector2(-gorge - 0.5, DEHORS), Vector2(-gorge, DEHORS - 0.6), Vector2(-gorge, -fin + 0.5), Vector2(-large, -fin - 0.6),
		Vector2(-large, -fond + 2.0), Vector2(-large + 2.4, -fond), Vector2(large - 2.4, -fond), Vector2(large, -fond + 2.0),
		Vector2(large, -fin - 0.6), Vector2(gorge, -fin + 0.5), Vector2(gorge, DEHORS - 0.6), Vector2(gorge + 0.5, DEHORS), Vector2(14, -1.5), Vector2(19, -3.2)])
	var plat := func(_x: float, _z: float) -> float: return 0.0
	match k:
		0: _haie(f, g, ligne, plat, rng)
		1: _cubes(n, f, g, ligne, plat, rng)
		2: _source(n, f, g, ligne, plat, rng)
		3: _cristaux(f, g, ligne, plat, rng)
		4: _enceinte(n, f, g, ligne, plat, rng)
	n.add_child(f.noeud(false))
	n.add_child(g.noeud())


## Une colline d'herbe, creusée de la clairière : elle remplit l'espace entre la paroi et les montagnes.
static func _colline(k: int) -> MeshInstance3D:
	const P := 2.4
	const NI := 27
	const NJ := 23
	var ps: Array[Vector3] = []
	for j in NJ:
		for i in NI:
			var x := (i - (NI - 1) * 0.5) * P
			var z := DEHORS - 0.4 - j * P
			var d := _loin(x, z)
			ps.append(Vector3(x, _crete(x, z) * smoothstep(20.0, 11.0, d) - 0.15 - (3.0 if d > 19.0 else 0.0), z))
	var normale := func(i: int, j: int) -> Vector3:
		return Vector3(ps[j * NI + maxi(i - 1, 0)].y - ps[j * NI + mini(i + 1, NI - 1)].y, P * 2.0, ps[mini(j + 1, NJ - 1) * NI + i].y - ps[maxi(j - 1, 0) * NI + i].y).normalized()
	var f := Formes.new()
	for j in NJ - 1:
		for i in NI - 1:
			var c := (ps[j * NI + i] + ps[(j + 1) * NI + i + 1]) * 0.5
			if _loin(c.x, c.z) < 2.2:
				continue
			var p: Array[Vector3] = []
			var n4: Array[Vector3] = []
			var c4: Array[Color] = []
			for d: Vector2i in [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]:
				var q := ps[(j + d.y) * NI + i + d.x]
				p.append(q)
				n4.append(normale.call(i + d.x, j + d.y))
				c4.append((HERBES[k] as Color).lerp(Color(0.3, 0.68, 0.45), 0.35 * smoothstep(2.0, 9.0, q.y)))
			for t: Array in [[0, 3, 2], [0, 2, 1]]:
				f.lisse3([p[t[0]], p[t[1]], p[t[2]]], [n4[t[0]], n4[t[1]], n4[t[2]]], [c4[t[0]], c4[t[1]], c4[t[2]]])
	var m := f.noeud(false)
	m.material_override = Formes.materiau_sol()
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return m


## Le jardin : une haie très haute, des roses, des buis en boule et une barrière blanche.
static func _haie(f: Formes, g: Formes, ligne: PackedVector2Array, plat: Callable, rng: RandomNumberGenerator) -> void:
	var haut := func(x: float, z: float) -> float: return _crete(x, z) * 0.86
	paroi(f, ligne, haut, plat, Color(0.42, 0.78, 0.34), Color(0.56, 0.88, 0.38), rng, 1.0, 0.35, 5)
	for s in pas(ligne, 1.5):
		var h: float = haut.call(s.p.x, s.p.y)
		var b := Basis(Vector3.UP, s.cap)
		var pied := Vector3(s.p.x, 0, s.p.y)
		if h > 2.0:
			for j in 2:
				var c: Color = [Color(1.0, 0.45, 0.55), Color(1.0, 0.95, 0.92), Color(1.0, 0.72, 0.35)][rng.randi() % 3]
				g.boule(Vector3.ONE * rng.randf_range(0.2, 0.32), pied + b * Vector3(rng.randf_range(-0.7, 0.7), rng.randf_range(1.6, h - 0.8), -0.05), c, 5, 3)
	for s in pas(ligne, 4.6):
		var h: float = haut.call(s.p.x, s.p.y)
		if h < 2.5:
			continue
		var p: Vector2 = s.p + s.dehors * 1.3
		g.boule(Vector3.ONE * 1.15, Vector3(p.x, h + 0.75, p.y), FEUILLE.lightened(0.1), 9, 6)
	# La barrière, seulement en façade.
	for cote: float in [-1.0, 1.0]:
		for i in 13:
			var x := cote * (5.6 + i * 0.72)
			g.boite(Vector3(0.46, 1.5 + 0.16 * (i % 2), 0.14), Vector3(x, 0.7, -0.3 - 0.05 * i), Color(1.0, 0.98, 0.94))
		for y: float in [0.45, 1.05]:
			g.boite(Vector3(9.2, 0.18, 0.12), Vector3(cote * 9.9, y, -0.62), Color(0.95, 0.92, 0.9), Vector3(0, cote * 0.069, 0))


## La réserve : des cubes de jeu empilés de travers, par un enfant très grand.
static func _cubes(n: Node3D, f: Formes, g: Formes, ligne: PackedVector2Array, plat: Callable, rng: RandomNumberGenerator) -> void:
	paroi(f, ligne, func(x: float, z: float) -> float: return _crete(x, z) * 0.7, plat, SABLE, HERBES[1], rng, 1.0, 0.3, 2)
	const C := 2.5
	for s in pas(ligne, C + 0.1):
		var h := _crete(s.p.x, s.p.y)
		var etages := 0 if h < 1.6 else maxi(1, roundi(h / C) + rng.randi_range(-1, 0))
		for j in etages:
			var c: Color = VIFS[rng.randi() % VIFS.size()]
			var p: Vector2 = s.p + s.dehors * (0.75 + 0.25 * rng.randf())
			var b := Basis(Vector3.UP, s.cap + rng.randf_range(-0.1, 0.1))
			var q := Vector3(p.x, C * (j + 0.5) - 0.1, p.y)
			var rot := b.get_euler()
			g.boite(Vector3(C, C, C) * 0.98, q, c, rot)
			g.boite(Vector3(C * 0.72, C * 0.72, 0.1), q + b * Vector3(0, 0, C * 0.5), Color(1.0, 0.96, 0.86), rot)
			var signe := q + b * Vector3(0, 0, C * 0.5 + 0.07)
			match rng.randi() % 4:
				0: g.cylindre(0.5, 0.5, 0.1, signe, c, (b * Basis(Vector3.RIGHT, PI / 2)).get_euler(), 12)
				1: g.cylindre(0.68, 0.68, 0.1, signe, c, (b * Basis(Vector3.RIGHT, PI / 2) * Basis(Vector3.UP, PI / 2)).get_euler(), 3)
				2: g.boite(Vector3(0.95, 0.95, 0.1), signe, c, (b * Basis(Vector3.BACK, PI / 4)).get_euler())
				_:
					g.boite(Vector3(1.2, 0.36, 0.1), signe, c, rot)
					g.boite(Vector3(0.36, 1.2, 0.12), signe, c, rot)
		if etages >= 3 and rng.randf() < 0.4:  # Un toit de château, ou une balle.
			var p: Vector2 = s.p + s.dehors * 0.9
			var y := C * etages
			if rng.randf() < 0.5:
				g.cylindre(1.4, 0.03, 2.4, Vector3(p.x, y + 1.05, p.y), VIFS[rng.randi() % 6], Vector3.ZERO, 10)
			else:
				g.boule(Vector3.ONE, Vector3(p.x, y + 0.85, p.y), VIFS[rng.randi() % 6], 10, 7)


## La source : une falaise claire et moussue, deux cascades en façade, des galets et des roseaux.
static func _source(n: Node3D, f: Formes, g: Formes, ligne: PackedVector2Array, plat: Callable, rng: RandomNumberGenerator) -> void:
	paroi(f, ligne, _crete, plat, SABLE, HERBES[2], rng)
	_verdure(g, ligne, _crete, plat, rng, Color(0.55, 0.85, 1.0))
	for q: Vector2 in [Vector2(-8.6, DEHORS), Vector2(8.6, DEHORS), Vector2(0, -Passages.FOND - 1.6)]:
		var h := _crete(q.x, q.y)
		var large := 2.4 if q.x else 4.0
		var z := q.y + 0.35
		var eau := MeshInstance3D.new()
		var nappe := QuadMesh.new()
		nappe.size = Vector2(large, h + 0.5)
		eau.mesh = nappe
		var mat := ShaderMaterial.new()
		mat.shader = load("res://ombrages/cascade.gdshader")
		eau.material_override = mat
		eau.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		eau.position = Vector3(q.x, h * 0.5 + 0.1, z + 0.12)
		n.add_child(eau)
		f.boite(Vector3(large, 0.3, 1.6), Vector3(q.x, h + 0.2, z - 0.7), Color(0.5, 0.88, 1.0))
		for j in 7:
			g.boule(Vector3.ONE * rng.randf_range(0.35, 0.6), Vector3(q.x + (j - 3) * large * 0.18, 0.15, z + rng.randf_range(0.0, 0.4)), Color(0.95, 0.99, 1.0), 7, 4)
		for s: float in [-1.0, 1.0]:
			g.boule(Vector3(0.9, 0.7, 0.8), Vector3(q.x + s * (large * 0.5 + 0.7), 0.2, z + 0.1), Color(0.9, 0.84, 0.86), 7, 4)
			g.boule(Vector3(0.8, 0.6, 0.8), Vector3(q.x + s * (large * 0.5 + 0.3), h + 0.3, z - 0.3), Color(0.9, 0.84, 0.86), 7, 4)
			for j in 4:
				var x := q.x + s * (large * 0.5 + 1.5 + 0.3 * j)
				var y := rng.randf_range(1.6, 2.8)
				g.cylindre(0.07, 0.05, y, Vector3(x, y * 0.5, z + 0.1), FEUILLE, Vector3(0, 0, -s * 0.06 * j), 5)
				g.cylindre(0.14, 0.14, 0.6, Vector3(x + s * 0.03 * j * y, y, z + 0.1), Color(0.62, 0.4, 0.28), Vector3(0, 0, -s * 0.06 * j), 6)


## L'arc-en-ciel : une roche pâle d'où sortent des cristaux, dans l'ordre des couleurs.
static func _cristaux(f: Formes, g: Formes, ligne: PackedVector2Array, plat: Callable, rng: RandomNumberGenerator) -> void:
	paroi(f, ligne, _crete, plat, Color(0.98, 0.9, 0.92), HERBES[3], rng)
	for s in pas(ligne, 3.3):
		var h := _crete(s.p.x, s.p.y)
		if h < 1.5:
			continue
		# De gauche à droite de la façade, puis tout autour : le rouge d'un côté, le violet de l'autre.
		var c := Color.from_hsv(clampf((s.p.x + 15.0) / 30.0, 0.0, 1.0) * 0.8, 0.48, 1.0)
		var b := Basis(Vector3.UP, s.cap)
		var pied := Vector3(s.p.x, 0, s.p.y)
		var penche := Basis(Vector3.UP, s.cap) * Basis(Vector3.RIGHT, rng.randf_range(0.02, 0.16))
		var serre := 0.4 if s.p.y > -9.0 and absf(s.p.x) < 6.0 else 1.0  # Rien ne dépasse dans le couloir.
		for j in 3:
			var x := (j - 1) * rng.randf_range(0.7, 1.0)
			var rot := (penche * Basis(Vector3.BACK, -x * 0.28)).get_euler()
			cristal(g, pied + b * Vector3(x, -0.3, -0.5 * (1.0 - serre) - 0.15), rng.randf_range(0.42, 0.68) * (0.7 + 0.3 * serre), rng.randf_range(2.2, 3.6) if j != 1 else h * rng.randf_range(0.5, 0.75), c.lightened(0.12 * j), rot)
		if rng.randf() < 0.7:
			var q: Vector2 = s.p + s.dehors * 1.6
			cristal(g, Vector3(q.x, h - 0.3, q.y), rng.randf_range(0.5, 0.8), rng.randf_range(2.0, 4.2), c, Vector3(rng.randf_range(-0.2, 0.2), 0, rng.randf_range(-0.3, 0.3)))


## Le hangar : l'enceinte d'une usine, avec ses poteaux, ses bandes jaunes, ses barbelés et ses projecteurs.
static func _enceinte(n: Node3D, f: Formes, g: Formes, ligne: PackedVector2Array, plat: Callable, rng: RandomNumberGenerator) -> void:
	paroi(f, ligne, func(x: float, z: float) -> float: return _crete(x, z) * 0.75, plat, Barrages.BETON.darkened(0.2), HERBES[4], rng, 1.0, 0.2, 2)
	var rang := 0
	for s in pas(ligne, 3.1):
		var h := _crete(s.p.x, s.p.y) * 0.92
		if h < 1.0:
			continue
		var b := Basis(Vector3.UP, s.cap)
		var rot := b.get_euler()
		var pied := Vector3(s.p.x, 0, s.p.y)
		var l: float = s.l
		var teinte := Color(0.9, 0.9, 0.96).darkened(0.07 * (rang % 2))
		g.boite(Vector3(l + 0.02, h + 0.6, 0.5), pied + b * Vector3(0, h * 0.5 - 0.3, -0.12), teinte, rot)
		g.boite(Vector3(l * 0.76, h * 0.32, 0.1), pied + b * Vector3(0, h * 0.68, 0.14), teinte.darkened(0.1), rot)
		g.boite(Vector3(0.5, h + 1.1, 0.8), pied + b * Vector3(l * 0.5, h * 0.5 - 0.1, -0.1), Color(0.5, 0.55, 0.78), rot)
		g.boite(Vector3(l, 0.34, 0.8), pied + b * Vector3(0, h + 0.1, -0.12), Color(0.5, 0.55, 0.78), rot)
		for j in 4:  # Bandes de chantier.
			f.boite(Vector3(l * 0.25, 0.8, 0.12), pied + b * Vector3((j - 1.5) * l * 0.25, 1.3, 0.15), Color(1.0, 0.8, 0.2) if j % 2 else Barrages.ENCRE, rot)
		for y in 2:
			g.cylindre(0.05, 0.05, l, pied + b * Vector3(0, h + 0.62 + 0.4 * y, -0.1), Barrages.ENCRE, (b * Basis(Vector3.BACK, PI / 2)).get_euler(), 4)
		for j in 3:
			g.boite(Vector3(0.07, 0.36, 0.07), pied + b * Vector3((j - 1) * l * 0.33, h + 0.62 + 0.4 * (j % 2), -0.1), Barrages.ENCRE, (b * Basis(Vector3.BACK, 0.8)).get_euler())
		if rang % 4 == 2 and h > 5.0:
			var p := pied + b * Vector3(l * 0.5, h + 0.4, -0.1)
			g.cylindre(0.1, 0.1, 2.0, p + Vector3.UP * 0.9, Barrages.ENCRE, Vector3.ZERO, 6)
			g.boite(Vector3(1.0, 0.7, 0.6), p + b * Vector3(0, 1.9, 0.25), Color(0.5, 0.55, 0.78), (b * Basis(Vector3.RIGHT, 0.4)).get_euler())
			g.boite(Vector3(0.8, 0.5, 0.1), p + b * Vector3(0, 1.78, 0.56), Color(1.0, 0.95, 0.6), (b * Basis(Vector3.RIGHT, 0.4)).get_euler())
		rang += 1
	for s: float in [-1.0, 1.0]:
		var plaque := Basis(Vector3.UP, s * 0.07)
		g.boite(Vector3(5.4 if s > 0.0 else 4.2, 1.5, 0.16), Vector3(s * 9.0, 4.6, -0.62), Barrages.ENCRE, plaque.get_euler())
		f.boite(Vector3(5.1 if s > 0.0 else 3.9, 1.2, 0.2), Vector3(s * 9.0, 4.6, -0.62), Color(1.0, 0.96, 0.86), plaque.get_euler())
		var t := Label3D.new()
		t.font = load("res://polices/LilitaOne.ttf")
		t.text = "NORMA" if s < 0.0 else "RIEN À VOIR"
		t.font_size = 90
		t.outline_size = 0
		t.modulate = Barrages.ROUGE
		t.pixel_size = 0.0105
		t.position = Vector3(s * 9.0, 4.6, -0.62) + plaque.z * 0.13
		t.rotation.y = s * 0.07
		n.add_child(t)


## Buissons en haut, pierres et touffes au pied, lianes entre les deux.
static func _verdure(g: Formes, ligne: PackedVector2Array, haut: Callable, pied: Callable, rng: RandomNumberGenerator, fleur: Color, cote := 1.0, ecart := 2.6) -> void:
	for s in pas(ligne, ecart, cote):
		var h: float = haut.call(s.p.x, s.p.y)
		var y0: float = pied.call(s.p.x, s.p.y)
		if h - y0 < 2.5:
			continue
		var tire := rng.randf()
		var arriere: Vector2 = s.p + s.dehors * 1.9
		if tire < 0.42:
			buisson(g, Vector3(arriere.x, h, arriere.y), rng.randf_range(0.8, 1.35), FEUILLE.lightened(0.14 * rng.randf()), rng)
		elif tire < 0.72:
			liane(g, Vector3(s.p.x, h, s.p.y), s.cap, rng.randf_range(0.35, 0.7) * (h - y0), rng, fleur)
		if rng.randf() < 0.45:
			var r := rng.randf_range(0.4, 0.75)
			g.boule(Vector3(r * 1.2, r, r * 0.8), Vector3(s.p.x, y0 + r * 0.3, s.p.y), Color(0.93, 0.86, 0.86), 6, 4)


# --- Le massif du tunnel -----------------------------------------------------------------

## Une seule longue falaise d'un bord à l'autre, vue du village et de la ville, avec une voûte de pierre au milieu.
static func massif(n: Node3D, monde: Monde, demi: float, haut_tunnel: float, z0: float, z1: float, haut_roc: float, rng: RandomNumberGenerator) -> void:
	var milieu := (z0 + z1) * 0.5
	var sol := monde.hauteur(0, milieu)
	var dessus := func(x: float, _z: float) -> float:
		var bosse := 0.35 * sin(x * 0.37) + 0.3 * sin(x * 0.83 + 1.0)
		return maxf(monde.hauteur(x, milieu) + haut_roc, sol + haut_roc * smoothstep(16.0, 8.0, absf(x))) + bosse + 1.6 * smoothstep(26.0, 6.0, absf(x))
	for s: float in [-1.0, 1.0]:  # Deux moitiés : hors de vue, elles ne sont pas dessinées.
		var f := Formes.new()
		var g := Formes.new()
		for face: float in [1.0, -1.0]:
			var z := z0 + 0.35 if face > 0.0 else z1 - 0.35
			var ligne := PackedVector2Array([Vector2(s * (demi + 0.9), z), Vector2(s * 65.0, z)])
			var cote := s * face
			var pied := func(x: float, zz: float) -> float: return monde.hauteur(x, zz)
			paroi(f, ligne, dessus, pied, SABLE, HERBES[1] if face > 0.0 else HERBES[3], rng, cote, 1.1, 5)
			_verdure(g, ligne, dessus, pied, rng, Color(1.0, 0.62, 0.8) if face > 0.0 else Color(1.0, 0.85, 0.4), cote, 3.1)
		var x := demi + 3.0  # Le dessus, et quelques sapins.
		while x < 65.0:
			var a: float = dessus.call(s * x, 0.0)
			if int(x * 7.0) % 3 == 0:
				var p := Vector3(s * x, a, milieu + rng.randf_range(-0.8, 0.8))
				var t := rng.randf_range(0.8, 1.25)
				g.cylindre(0.26 * t, 0.2 * t, 1.4 * t, p + Vector3.UP * 0.6 * t, Color(0.6, 0.4, 0.3), Vector3.ZERO, 6)
				for j in 3:
					g.cylindre((1.5 - 0.35 * j) * t, 0.05, 1.7 * t, p + Vector3.UP * (1.7 + 0.95 * j) * t, Color(0.28, 0.66, 0.42).lightened(0.07 * j), Vector3(0, j, 0), 7)
			x += 2.3
		x = demi + 0.9
		while x < 65.0:
			var a := Vector3(s * x, dessus.call(s * x, 0.0), 0)
			var b := Vector3(s * (x + 2.0), dessus.call(s * (x + 2.0), 0.0), 0)
			var d := Vector3(0, 0, z0 - 1.0)
			var e := Vector3(0, 0, z1 + 1.0)
			_face(f, a + d, b + d, b + e, HERBES[1], s)
			_face(f, a + d, b + e, a + e, HERBES[1], s)
			x += 2.0
		n.add_child(f.noeud(false))
		n.add_child(g.noeud())
	_voute(n, sol, demi, haut_tunnel, z0, z1, dessus, rng)


## L'encadrement : des pierres taillées, une clé rouge, et la colline qui passe par-dessus.
static func _voute(n: Node3D, sol: float, demi: float, haut: float, z0: float, z1: float, dessus: Callable, rng: RandomNumberGenerator) -> void:
	var g := Formes.new()
	var claire := Color(0.98, 0.95, 0.93)
	for face: float in [1.0, -1.0]:
		var z := z0 + 0.25 if face > 0.0 else z1 - 0.25
		for s: float in [-1.0, 1.0]:
			for j in 6:
				var l := 1.9 if j % 2 else 1.5
				g.boite(Vector3(l, 1.26, 1.1), Vector3(s * (demi + 0.05 + l * 0.5), sol - 0.3 + 1.28 * j, z), claire.darkened(0.1 * rng.randf()))
			g.boite(Vector3(2.3, 0.45, 1.3), Vector3(s * (demi + 1.0), sol + haut + 0.35, z), claire)
		var large := 2.0 * demi + 3.6
		g.boite(Vector3(large, 1.7, 0.9), Vector3(0, sol + haut + 1.35, z), claire.darkened(0.04))
		g.boite(Vector3(large + 0.7, 0.4, 1.3), Vector3(0, sol + haut + 2.35, z), claire)
		for s: float in [-1.0, 1.0]:
			g.boule(Vector3.ONE * 0.62, Vector3(s * (demi + 1.4), sol + haut + 3.05, z), Color(1.0, 0.8, 0.3), 10, 6)
		# Un fronton de verdure cache la jonction avec la falaise.
		for j in 7:
			var x := (j - 3) * 1.75
			buisson(g, Vector3(x, sol + haut + 2.5, z - face * 0.9), rng.randf_range(0.9, 1.3), FEUILLE.lightened(0.15 * rng.randf()), rng)
		for s: float in [-1.0, 1.0]:
			liane(g, Vector3(s * (demi + 1.9), sol + haut + 2.4, z + face * 0.5), 0.0 if face > 0.0 else PI, 4.6, rng, Color(1.0, 0.62, 0.8))
	# Le toit d'herbe au-dessus du tunnel.
	var y := sol + haut + 2.2
	var cote: float = dessus.call(demi + 1.0, 0.0)
	for s: float in [-1.0, 1.0]:
		var a := Vector3(0, y, 0)
		var b := Vector3(s * (demi + 1.2), maxf(cote, y), 0)
		var d := Vector3(0, 0, z0 - 0.3)
		var e := Vector3(0, 0, z1 + 0.3)
		_face(g, a + d, b + d, b + e, HERBES[1], s)
		_face(g, a + d, b + e, a + e, HERBES[1], s)
	n.add_child(g.noeud())


## Du lierre et des buis au bord d'un mur de soutènement, pour qu'il ait l'air d'une terrasse et pas d'une coupure.
static func terrasse(n: Node3D, monde: Monde, bords: Array[Vector3], rng: RandomNumberGenerator) -> void:
	var g := Formes.new()
	for i in bords.size():
		var p := bords[i]
		if i % 4 == 2:
			g.boite(Vector3(1.5, 0.9, 1.3), p + Vector3(0, 0.55, -1.2), Color(0.98, 0.97, 1.0))
			g.boule(Vector3.ONE * 0.95, p + Vector3(0, 1.75, -1.2), FEUILLE.lightened(0.08), 9, 6)
		elif i % 4 == 3 or i % 4 == 0:
			var libre := p.y - monde.hauteur(p.x, p.z) - 0.6
			if libre > 1.5:
				liane(g, p + Vector3(0, 0.1, 0.25), 0.0, minf(libre, rng.randf_range(1.6, 3.4)), rng, Color(1.0, 0.62, 0.8))
	n.add_child(g.noeud())


## La clôture qui part du pont : des planches de couleur entre des poteaux à boule.
static func cloture(f: Formes, g: Formes, a: Vector3, b: Vector3, rang: int) -> void:
	var d := b - a
	var cap := atan2(d.x, d.z)
	var pente := -atan2(d.y, Vector2(d.x, d.z).length())
	var rot := Vector3(pente, cap, 0)
	g.boite(Vector3(0.36, 2.5, 0.36), a + Vector3.UP * 1.0, Color(0.98, 0.97, 1.0))
	g.boule(Vector3.ONE * 0.32, a + Vector3.UP * 2.45, Barrages.ROUGE, 6, 3)
	for y: float in [0.75, 1.65]:
		g.boite(Vector3(0.14, 0.62, d.length()), (a + b) * 0.5 + Vector3.UP * y, Color(1.0, 0.98, 0.95), rot)
		for j in 3:
			var q := a.lerp(b, (j + 0.5 + 0.25 * float(rang % 2)) / 3.25) + Vector3.UP * y
			f.boite(Vector3(0.18, 0.6, d.length() / 6.5), q, Barrages.ROUGE, rot)
