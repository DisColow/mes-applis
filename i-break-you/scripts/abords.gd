class_name Abords
extends RefCounted
## L'habillage des limites : les bouches des grottes, solides, et le massif du tunnel (sa physique est dans barrages.gd).
## Chaque bouche annonce de loin ce qu'elle cache : des légumes géants pour le jardin, des cubes pour les jouets, des
## cascades pour la source, des cristaux pour l'arc-en-ciel, un portique d'acier pour le hangar.
## Derrière, la colline est du vrai relief : voir Passages.colline.

const HERBES := [Color(0.5, 0.82, 0.36), Color(0.62, 0.83, 0.38), Color(0.46, 0.8, 0.36), Color(0.56, 0.8, 0.34), Color(0.94, 0.72, 0.3)]
const SABLE := Color(1.0, 0.87, 0.72)
const FEUILLE := Color(0.4, 0.76, 0.34)
const VIFS := [Color(1.0, 0.42, 0.4), Color(1.0, 0.8, 0.28), Color(0.36, 0.76, 0.98), Color(0.5, 0.86, 0.42), Color(1.0, 0.6, 0.82), Color(0.72, 0.55, 1.0)]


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


# --- Les bouches des grottes ---------------------------------------------------------

const PROFOND := 8.0  ## Le couloir de la bouche, jusqu'au noir.


## Le tour de l'ouverture, de pied en pied : deux jambes droites et une voûte.
static func _profil() -> PackedVector2Array:
	var l := PackedVector2Array([Vector2(-5.0, -2.0), Vector2(-5.05, 0.4), Vector2(-5.1, 2.2)])
	for k in 9:
		var a := PI - PI * (k + 0.5) / 9.0
		l.append(Vector2(cos(a) * 5.1, 3.4 + sin(a) * 3.3))
	l.append_array([Vector2(5.1, 2.2), Vector2(5.05, 0.4), Vector2(5.0, -2.0)])
	return l


## Une vraie bouche de pierre, solide, qui sort de la colline (voir Passages.colline) : on peut tourner autour et monter dessus.
## Chaque grotte a la sienne : elle annonce ce qu'il y a dedans.
static func bouche(n: Node3D, k: int, rng: RandomNumberGenerator, m: Monde) -> void:
	var f := Formes.new()
	var toit := Formes.new()  ## Le dessus : même matière et même couleur que la colline, pour qu'on ne voie pas la couture.
	var g := Formes.new()
	var roc: Color = [Color(0.86, 0.66, 0.52), Color(0.84, 0.7, 0.86), Color(0.7, 0.76, 0.88), Color(0.66, 0.6, 0.86), Color(0.62, 0.66, 0.8)][k]
	var profil := _profil()
	# [de combien on s'écarte de l'ouverture, z, désordre]
	var couches := [[0.0, -PROFOND - 0.6, 0.0], [0.0, -4.0, 0.15], [0.1, -0.7, 0.1], [1.9, 0.9, 0.5], [3.7, -0.7, 0.9], [5.2, -4.4, 1.0], [6.2, -10.0, 0.8], [6.3, -16.0, 0.5], [4.4, -21.5, 0.2], [0.4, -27.0, 0.0]]
	var grille: Array[PackedVector3Array] = []
	for c: Array in couches:
		var l := PackedVector3Array()
		for i in profil.size():
			var p := profil[i]
			var vers := Vector2(signf(p.x), 0.12) if p.y < 2.5 else (p - Vector2(0, 2.4)).normalized()
			var q := p + vers.normalized() * float(c[0])
			q.x *= 1.0 + 0.36 * smoothstep(-0.7, -10.0, float(c[1])) * float(c[0] > 1.0)  # Il s'évase, pour remplir toute l'entaille de la colline.
			if p.y <= -2.0:
				q.y = -2.0
			if p.y > 2.5 and float(c[0]) > 1.0:
				q.y = p.y + (q.y - p.y) * Passages.COLLINE[k] / 12.5
			q.y -= 3.0 * smoothstep(-5.0, -14.0, float(c[1])) * smoothstep(5.5, 2.5, p.y)  # Les flancs s'enfoncent dans la colline.
			var j: float = c[2]
			l.append(Vector3(q.x + rng.randf_range(-j, j) * 0.7, q.y + (rng.randf_range(-j, j) * 0.6 if p.y > -1.0 else 0.0), float(c[1]) + rng.randf_range(-j, j) * 0.6))
		grille.append(l)
	var faces := PackedVector3Array()
	var normales: Array[PackedVector3Array] = []
	for c in couches.size():
		var l := PackedVector3Array()
		for i in profil.size():
			var u := grille[mini(c + 1, couches.size() - 1)][i] - grille[maxi(c - 1, 0)][i]
			var v := grille[c][mini(i + 1, profil.size() - 1)] - grille[c][maxi(i - 1, 0)]
			l.append(v.cross(u).normalized())
		normales.append(l)
	var teinte := func(p: Vector3) -> Color:
		var q := n.to_global(p)
		return m.pourtour.couleur(q.x, minf(q.y, 9.0), q.z, 1.0) if m.pourtour and q.x <= Sol.X0 else m.sol._herbe(q.x, q.z)
	for c in couches.size() - 1:
		for i in profil.size() - 1:
			for u: Array in [[c, i, c + 1, i, c, i + 1], [c, i + 1, c + 1, i, c + 1, i + 1]]:
				var t: Array[Vector3] = [grille[u[0]][u[1]], grille[u[2]][u[3]], grille[u[4]][u[5]]]
				var normale: Vector3 = (t[2] - t[0]).cross(t[1] - t[0]).normalized()
				var coul := roc.darkened(0.14 * rng.randf() + (0.5 if c == 0 else (0.28 if c == 1 else 0.0)))
				if c >= 3 and i >= 3 and i < profil.size() - 4:  # Les flancs en roche, le dessus en herbe : une ligne nette, sans dents de scie.
					var dessus: Array[Vector3] = [normales[u[0]][u[1]], normales[u[2]][u[3]], normales[u[4]][u[5]]]
					var teintes: Array[Color] = [teinte.call(t[0]), teinte.call(t[1]), teinte.call(t[2])]
					toit.lisse3(t, dessus, teintes)
					faces.append_array([t[0], t[1], t[2]])
					continue
				elif c >= 2:
					coul = coul.darkened(0.1 * float(i % 2))
				f.triangle(t[0], t[1], t[2], coul)
				faces.append_array([t[0], t[1], t[2]])
	# Le sol du couloir.
	for t: Array in [[Vector3(-5.2, 0.05, -PROFOND - 1.0), Vector3(5.2, 0.05, 1.2), Vector3(5.2, 0.05, -PROFOND - 1.0)], [Vector3(-5.2, 0.05, -PROFOND - 1.0), Vector3(-5.2, 0.05, 1.2), Vector3(5.2, 0.05, 1.2)]]:
		f.triangle(t[0], t[1], t[2], roc.darkened(0.2))
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	var s := CollisionShape3D.new()
	var forme := ConcavePolygonShape3D.new()
	forme.backface_collision = true
	forme.set_faces(faces)
	s.shape = forme
	corps.add_child(s)
	Tresors._boite(corps, Vector3(10.4, 1.0, PROFOND + 2.0), Vector3(0, -0.5, -PROFOND * 0.5))
	Tresors._boite(corps, Vector3(11.0, 10.0, 1.0), Vector3(0, 4.0, -PROFOND - 0.9))  # Le fond : on n'y arrive pas, l'arche noire prend avant.
	n.add_child(corps)
	# Des éboulis au pied, de chaque côté.
	for cote: float in [-1.0, 1.0]:
		for j in 5:
			var p := Vector3(cote * rng.randf_range(6.4, 11.5), 0.1, rng.randf_range(0.2, 2.6))
			var r := rng.randf_range(0.35, 1.0)
			g.boule(Vector3(r, r * 0.75, r * 0.9), p, roc.darkened(0.12 * rng.randf()), 6, 4)
	# Et des buissons là où la roche entre dans la colline.
	for cote: float in [-1.0, 1.0]:
		for c: int in [4, 5, 6]:
			var q := grille[c][2 if cote < 0.0 else profil.size() - 3] + Vector3(cote * 0.5, 0, rng.randf_range(-1.5, 1.5))
			q.y = m.hauteur(n.to_global(q).x, n.to_global(q).z)
			buisson(g, q, rng.randf_range(0.8, 1.4), HERBES[k].darkened(0.12 * rng.randf()), rng)
	match k:
		0: _bouche_jardin(n, g, corps, rng, m)
		1: _bouche_jouets(g, corps, rng)
		2: _bouche_source(n, g, corps, roc, rng)
		3: _bouche_cristaux(g, corps, rng)
		4: _bouche_hangar(n, g, corps)
	n.add_child(f.noeud(false))
	var dessus := toit.noeud(false)
	dessus.material_override = Formes.materiau_sol()
	n.add_child(dessus)
	n.add_child(g.noeud())


## Des légumes géants qui dépassent, des roses et une barrière blanche.
static func _bouche_jardin(n: Node3D, g: Formes, corps: StaticBody3D, rng: RandomNumberGenerator, m: Monde) -> void:
	g.lisse()
	Tresors._boite(corps, Vector3(2.6, 4.4, 2.6), Vector3(-8.8, 2.2, 1.6))
	Tresors._boite(corps, Vector3(3.4, 2.8, 3.4), Vector3(9.0, 1.4, 1.5))
	g.cylindre(0.35, 1.5, 4.6, Vector3(-8.6, 2.2, 1.6), Color(1.0, 0.55, 0.2), Vector3(0.1, 0, 0.35), 12)
	for j in 5:
		g.cylindre(0.05, 0.3, 2.4, Vector3(-9.6 + (j - 2) * 0.35, 5.4, 1.9), FEUILLE.lightened(0.1 * (j % 2)), Vector3(0.15 * (j - 2), 0, 0.35 - 0.2 * (j - 2)), 6)
	g.boule(Vector3(1.9, 1.7, 1.9), Vector3(9.0, 1.2, 1.5), Color(0.95, 0.3, 0.5), 14, 9)
	for j in 5:
		g.cylindre(0.05, 0.28, 2.0, Vector3(9.0 + (j - 2) * 0.35, 3.6, 1.5), FEUILLE.lightened(0.1 * (j % 2)), Vector3(0.1, 0, -0.3 * (j - 2)), 6)
	g.lisse(false)
	for p: Array in [[-3.4, 8.3, 2.2], [0.4, 9.0, 1.3], [3.8, 8.2, 2.6], [-6.4, 6.6, 3.0], [6.6, 6.4, 2.6]]:
		liane(g, Vector3(p[0], p[1], 1.25), 0.0, p[2], rng, Color(1.0, 0.5, 0.6))
	for cote: float in [-1.0, 1.0]:
		for i in 9:
			var p := Vector3(cote * (11.4 + i * 0.72), 0, 2.2 + 0.1 * i)
			p.y = m.hauteur(n.to_global(p).x, n.to_global(p).z)  # Chaque planche suit la pente.
			var q := p + Vector3(cote * 0.72, 0, 0.1)
			q.y = m.hauteur(n.to_global(q).x, n.to_global(q).z)
			g.boite(Vector3(0.46, 1.4 + 0.16 * (i % 2), 0.14), p + Vector3.UP * 0.6, Color(1.0, 0.98, 0.94))
			for y: float in [0.4, 0.95]:
				if i < 8:
					g.boite(Vector3(p.distance_to(q) + 0.05, 0.18, 0.12), (p + q) * 0.5 + Vector3(0, y, -0.1), Color(0.95, 0.92, 0.9), Vector3(0, cote * -0.138, cote * atan2(q.y - p.y, 0.72)))


## Des cubes de jeu empilés de travers, par un enfant très grand.
static func _bouche_jouets(g: Formes, corps: StaticBody3D, rng: RandomNumberGenerator) -> void:
	const C := 2.5
	for p: Array in [[-8.2, 0, 1.9, 0.1], [-11.0, 0, 1.2, -0.25], [-8.6, 1, 1.5, -0.15], [8.3, 0, 1.9, -0.12], [8.0, 1, 1.5, 0.2], [8.5, 2, 1.1, -0.1], [11.2, 0, 1.4, 0.3]]:
		var c: Color = VIFS[rng.randi() % VIFS.size()]
		var b := Basis(Vector3.UP, p[3])
		var q := Vector3(p[0], C * (p[1] + 0.5) - 0.1, p[2])
		g.boite(Vector3.ONE * C * 0.98, q, c, b.get_euler())
		g.boite(Vector3(C * 0.72, C * 0.72, 0.1), q + b * Vector3(0, 0, C * 0.5), Color(1.0, 0.96, 0.86), b.get_euler())
		g.boite(Vector3(0.95, 0.95, 0.1), q + b * Vector3(0, 0, C * 0.5 + 0.07), c, (b * Basis(Vector3.BACK, PI / 4)).get_euler())
		Tresors._boite(corps, Vector3.ONE * C, q)
	g.cylindre(1.4, 0.03, 2.2, Vector3(-8.6, 6.0, 1.5), VIFS[2], Vector3.ZERO, 10)
	g.lisse().boule(Vector3.ONE * 1.5, Vector3(0.6, 11.0, -3.2), VIFS[0], 14, 9)
	g.boule(Vector3.ONE * 0.9, Vector3(-4.6, 10.2, -2.6), VIFS[1], 12, 8).lisse(false)


## Deux vraies cascades tombent de la colline dans des vasques, avec leurs canards.
static func _bouche_source(n: Node3D, g: Formes, corps: StaticBody3D, roc: Color, rng: RandomNumberGenerator) -> void:
	for s: float in [-1.0, 1.0]:
		var x := 8.4 * s
		# L'avancée de roche d'où elle tombe, prise dans la bouche.
		for j in 4:
			g.cylindre(2.5 - 0.14 * j, 2.3 - 0.14 * j, 2.2, Vector3(x + 0.18 * s * (j % 2), 0.7 + 2.0 * j, -0.75 - 0.1 * j), roc.darkened(0.07 * (j % 3)), Vector3(0, 0.5 * j, 0), 7)
		Tresors._boite(corps, Vector3(4.2, 7.8, 4.0), Vector3(x, 3.9, -0.7))
		Tresors._boite(corps, Vector3(4.6, 0.7, 4.6), Vector3(x, 0.3, 2.9))
		var eau := MeshInstance3D.new()
		var nappe := QuadMesh.new()
		nappe.size = Vector2(2.6, 7.6)
		eau.mesh = nappe
		var mat := ShaderMaterial.new()
		mat.shader = load("res://ombrages/cascade.gdshader")
		eau.material_override = mat
		eau.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		eau.position = Vector3(x, 4.1, 1.75)
		n.add_child(eau)
		for c: float in [-1.0, 1.0]:  # Elle sort d'une lèvre de pierre.
			g.boule(Vector3(0.75, 0.6, 1.3), Vector3(x + c * 1.6, 7.9, 1.0), Color(0.78, 0.82, 0.92), 7, 5)
		g.boite(Vector3(2.7, 0.3, 2.6), Vector3(x, 7.85, 0.5), Color(0.5, 0.88, 1.0))
		g.cylindre(2.7, 2.4, 0.7, Vector3(x, 0.3, 2.9), Color(0.78, 0.82, 0.92), Vector3.ZERO, 12)
		g.cylindre(2.3, 2.3, 0.1, Vector3(x, 0.64, 2.9), Color(0.35, 0.82, 1.0), Vector3.ZERO, 12)
		for j in 6:
			g.boule(Vector3.ONE * rng.randf_range(0.3, 0.5), Vector3(x + (j - 2.5) * 0.45, 0.7, 2.0 + rng.randf() * 0.3), Color(0.95, 0.99, 1.0), 7, 4)
		var q := Vector3(x + 0.7 * s, 0.9, 3.9)
		g.boule(Vector3(0.42, 0.32, 0.5), q, Color(1.0, 0.85, 0.2), 9, 6)
		g.boule(Vector3.ONE * 0.26, q + Vector3(0, 0.4, 0.28), Color(1.0, 0.85, 0.2), 8, 5)
		g.boule(Vector3(0.13, 0.06, 0.15), q + Vector3(0, 0.37, 0.56), Color(1.0, 0.5, 0.15), 6, 4)
		for j in 5:
			var r := Vector3(x + s * (2.9 + 0.3 * j), 0, 2.0 + 0.5 * (j % 3))
			g.cylindre(0.05, 0.05, 1.9, r + Vector3.UP * 0.9, Color(0.42, 0.7, 0.35), Vector3(0, 0, 0.05 * (j - 2)), 4)
			g.cylindre(0.15, 0.15, 0.6, r + Vector3.UP * 1.9, Color(0.5, 0.32, 0.24), Vector3(0, 0, 0.05 * (j - 2)), 6)


## Des cristaux de toutes les couleurs, rangés en arc-en-ciel autour de l'ouverture.
static func _bouche_cristaux(g: Formes, corps: StaticBody3D, rng: RandomNumberGenerator) -> void:
	for j in 15:
		var a := PI * (j + 0.5) / 15.0
		var d := Vector2(-cos(a), sin(a))
		var p := Vector3(d.x * 7.4, 2.0 + d.y * 6.0, 0.7)
		cristal(g, p, rng.randf_range(0.4, 0.62), rng.randf_range(2.2, 3.8), Color.from_hsv(0.86 * j / 15.0, 0.62, 1.0), Vector3(0.5, 0, a - PI / 2))
	for s: float in [-1.0, 1.0]:
		Tresors._boite(corps, Vector3(5.4, 2.2, 1.4), Vector3(s * 10.6, 1.0, 1.3))
		for j in 4:
			cristal(g, Vector3(s * (8.6 + 1.3 * j), -0.2, 1.8 - 0.3 * j), 0.5 + 0.1 * (j % 2), rng.randf_range(1.6, 3.4), Color.from_hsv(rng.randf(), 0.55, 1.0), Vector3(0.1, 0, -s * rng.randf_range(0.1, 0.5)))


## Un portique d'acier boulonné dans la roche, des bandes jaunes et deux projecteurs.
static func _bouche_hangar(n: Node3D, g: Formes, corps: StaticBody3D) -> void:
	var acier := Color(0.46, 0.52, 0.82)
	var jaune := Color(1.0, 0.8, 0.16)
	var nuit := Color(0.18, 0.16, 0.26)
	for s: float in [-1.0, 1.0]:
		g.boite(Vector3(1.5, 9.4, 2.2), Vector3(s * 6.2, 4.4, 0.9), acier)
		Tresors._boite(corps, Vector3(1.5, 9.4, 2.2), Vector3(s * 6.2, 4.4, 0.9))
		for j in 5:
			g.boite(Vector3(1.56, 0.5, 2.26), Vector3(s * 6.2, 0.6 + j * 1.0, 0.9), jaune if j % 2 == 0 else nuit)
		for j in 3:
			g.boule(Vector3.ONE * 0.2, Vector3(s * 6.2, 6.3 + j * 0.9, 2.05), Color(0.75, 0.8, 0.95), 7, 4)
		g.cylindre(0.12, 0.12, 2.6, Vector3(s * 9.6, 1.2, 2.2), nuit, Vector3.ZERO, 6)
		g.boite(Vector3(1.3, 0.9, 0.9), Vector3(s * 9.6, 2.8, 2.2), acier.darkened(0.2), Vector3(-0.3, s * 0.5, 0))
		g.boite(Vector3(1.05, 0.65, 0.1), Vector3(s * 9.6 - s * 0.22, 2.68, 2.66), Color(1.0, 0.95, 0.65), Vector3(-0.3, s * 0.5, 0))
	g.boite(Vector3(14.4, 1.5, 2.3), Vector3(0, 9.3, 0.9), acier.darkened(0.08))
	Tresors._boite(corps, Vector3(14.4, 1.5, 2.3), Vector3(0, 9.3, 0.9))
	for p: Array in [["RIEN À VOIR", Vector3(-9.9, 5.2, 1.9), 0.06], ["NORMA", Vector3(0, 9.3, 2.1), 0.0]]:
		var t := Tresors._etiquette(n, 100, p[1], Color(1.0, 0.96, 0.87))
		t.text = p[0]
		t.rotation.z = p[2]
	g.boite(Vector3(5.4, 1.3, 0.2), Vector3(-9.9, 5.2, 1.75), Color(0.88, 0.25, 0.25), Vector3(0, 0, 0.06))
	for x: float in [-11.8, -8.2]:
		g.cylindre(0.13, 0.11, 6.4, Vector3(x, 2.4, 1.55), nuit, Vector3.ZERO, 6)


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
