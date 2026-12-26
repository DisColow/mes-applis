class_name Modeles
extends RefCounted
## Tous les objets de la scène, dans chaque style. Les maillages sont gardés en mémoire.

const T := 1.6
enum Genre { CUBE, PENTE_G, PENTE_D, FAITE, VITRE }

static var _cache := {}


static func _garde(cle: String, fait: Callable) -> ArrayMesh:
	if not _cache.has(cle):
		_cache[cle] = fait.call()
	return _cache[cle]


# --- Bâtiments ---

static func bloc(s: int, genre: int, beton: bool) -> ArrayMesh:
	return _garde("bloc%d/%d/%s" % [s, genre, beton], func() -> ArrayMesh:
		if genre == Genre.CUBE:
			return _cube(s, beton)
		if genre == Genre.VITRE:
			return _vitre(s, beton)
		return _pente(s, genre))


static func _cube(s: int, beton: bool) -> ArrayMesh:
	var f := Formes.new()
	var b := Color.WHITE
	match s:
		Styles.ACTUEL:
			f.boite(Vector3.ONE * T, Vector3.ZERO, b)
		Styles.AUBE:
			if beton:
				f.boite(Vector3(T, T, T), Vector3.ZERO, b.darkened(0.12))
				f.boite(Vector3(T * 0.9, T * 0.86, T + 0.1), Vector3(0, 0.02, 0), b)
				f.boite(Vector3(T + 0.1, T * 0.86, T * 0.9), Vector3(0, 0.02, 0), b)
			else:  # Rondins mal alignés
				for k in 4:
					var r := 0.06 if k % 2 else 0.0
					f.boite(Vector3(T + 0.1 - r, T * 0.25, T + 0.1 - r), Vector3(0, (k - 1.5) * T * 0.25, 0), b.darkened([0.02, 0.16, 0.0, 0.1][k]))
		Styles.BD:
			f.boite(Vector3.ONE * T, Vector3.ZERO, b, Vector3.ZERO, 0.0)
			if beton:
				f.boite(Vector3(T + 0.02, 0.07, T + 0.02), Vector3(0, -T * 0.5 + 0.035, 0), Color(0.12, 0.1, 0.25), Vector3.ZERO, 0.0)
			else:
				for y: float in [-0.5, 0.0]:
					f.boite(Vector3(T + 0.02, 0.06, T + 0.02), Vector3(0, y * T + 0.03, 0), Color(0.45, 0.2, 0.15), Vector3.ZERO, 0.0)
		Styles.JOUET:
			f.boite(Vector3.ONE * T, Vector3.ZERO, b, Vector3.ZERO, 0.26)
		Styles.VOXEL:
			var cases := {}
			for x in 6:
				for y in 6:
					for z in 6:
						if x % 5 and y % 5 and z % 5:
							continue
						var c := b.darkened(0.14 if (not beton and y % 2 == 0) or (beton and y == 0) else 0.0)
						cases[Vector3i(x, y, z)] = c
			var g := Formes.new()
			g.cubes(cases, T / 6.0, 0.13)
			for i in g._s.size():
				g._s[i] -= Vector3.ONE * T * 0.5
			return g.maillage(s)
	return f.cuit(s).maillage(s)


static func _vitre(s: int, beton: bool) -> ArrayMesh:
	var f := Formes.new()
	var v := Styles.coul("verre", s)
	if s == Styles.ACTUEL:
		return f.boite(Vector3(T * 0.6, T * 0.62, 0.12), Vector3.ZERO, v).cuit(s).maillage(s)
	var cadre := Styles.coul("tronc", s).lightened(0.25) if not beton else Color(0.32, 0.34, 0.45)
	if s >= Styles.BD:
		cadre = Color(1, 0.98, 0.95) if not beton else cadre.lightened(0.15)
	var volet := Styles.coul("volet", s)
	if beton:
		f.boite(Vector3(1.24, 0.92, 0.2), Vector3(0, 0.05, 0), cadre)
		f.boite(Vector3(1.02, 0.7, 0.24), Vector3(0, 0.05, 0), v)
		f.boite(Vector3(1.36, 0.12, 0.34), Vector3(0, -0.42, 0), cadre.lightened(0.2))
	else:
		f.boite(Vector3(0.84, 1.02, 0.2), Vector3.ZERO, cadre)
		f.boite(Vector3(0.62, 0.8, 0.24), Vector3.ZERO, v)
		f.boite(Vector3(0.08, 0.8, 0.28), Vector3.ZERO, cadre)
		f.boite(Vector3(0.62, 0.08, 0.28), Vector3.ZERO, cadre)
		for x: float in [-0.58, 0.58]:
			f.boite(Vector3(0.28, 1.04, 0.22), Vector3(x, 0, 0), volet)
		f.boite(Vector3(0.96, 0.2, 0.42), Vector3(0, -0.58, 0), cadre.darkened(0.2))
		if s != Styles.AUBE:
			for k in 4:
				f.boule(Vector3.ONE * 0.13, Vector3(-0.33 + 0.22 * k, -0.42, 0.1 if k % 2 else -0.1), [Color(1, 0.4, 0.45), Color(1, 0.85, 0.3)][k % 2], 6)
	return f.cuit(s, T / 12.0).maillage(s)


## Toit à 45°, en rangées de tuiles.
static func _pente(s: int, genre: int) -> ArrayMesh:
	var f := Formes.new()
	var b := Color.WHITE
	if s == Styles.ACTUEL:
		var p := PrismMesh.new()
		p.left_to_right = [1.0, 0.0, 0.5][genre - 1]
		p.size = Vector3.ONE * T
		var a := p.get_mesh_arrays()
		var vs: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
		var idx: PackedInt32Array = a[Mesh.ARRAY_INDEX]
		for i in range(0, idx.size(), 3):
			var m := (vs[idx[i]] + vs[idx[i + 1]] + vs[idx[i + 2]]) / 3.0
			f.triangle(vs[idx[i]], vs[idx[i + 1]], vs[idx[i + 2]], m - Vector3(-0.2 if genre == 2 else (0.2 if genre == 1 else 0.0), -0.3, 0), b, b, b)
		return f.maillage(s)
	if s == Styles.VOXEL:
		var cases := {}
		for x in 6:
			for y in 7:
				for z in 6:
					var h: int = [x + 1, 6 - x, mini(x, 5 - x) * 2 + 2][genre - 1]
					if y < h and y >= h - 3:
						cases[Vector3i(x, y, z)] = b.darkened(0.16 if (z + y) % 3 == 0 else 0.0)
		f.cubes(cases, T / 6.0, 0.13)
		for i in f._s.size():
			f._s[i] -= Vector3.ONE * T * 0.5
		return f.maillage(s)
	var rangs := 4 if s != Styles.JOUET else 3
	var cotes: Array[float] = []
	if genre == Genre.PENTE_G:
		cotes = [1.0]
	elif genre == Genre.PENTE_D:
		cotes = [-1.0]
	else:
		cotes = [1.0, -1.0]
	for c in cotes:
		var larg := T if genre != Genre.FAITE else T * 0.5
		var n := rangs if genre != Genre.FAITE else rangs / 2 + (1 if s == Styles.JOUET else 0)
		for k in n:
			var x := (-T * 0.5 + (k + 0.5) * larg / n)
			var y := x + (0.0 if genre != Genre.FAITE else 0.0)
			var l := larg / n * 1.414 * 1.25
			f.boite(Vector3(l, 0.2 if s != Styles.JOUET else 0.34, T * 1.0 + (0.03 if k % 2 else 0.0)), Vector3(x * c, y - 0.02, 0),
				b.darkened(0.0 if k % 2 else 0.13), Vector3(0, 0, (PI / 4 + 0.09) * c), 0.0 if s == Styles.BD else 0.45)
	if genre == Genre.FAITE:
		f.cylindre(0.17, 0.17, T, Vector3(0, 0.04, 0), b.darkened(0.2), Vector3(PI / 2, 0, 0), 6)
	return f.cuit(s).maillage(s)


## Ce que devient un bloc cassé. Toujours la même boîte pour la physique.
static func debris(s: int) -> ArrayMesh:
	return _garde("debris%d" % s, func() -> ArrayMesh:
		var f := Formes.new()
		match s:
			Styles.AUBE:
				return f.boite(Vector3(1, 1, 1), Vector3.ZERO, Color.WHITE, Vector3(0.1, 0, 0.1)).cuit(s, 0.1, 0.55).maillage(s)
			Styles.VOXEL:
				for x in 2:
					for y in 2:
						for z in 2:
							if x + y + z != 3:
								f.boite(Vector3.ONE * 0.4, Vector3(x - 0.5, y - 0.5, z - 0.5) * 0.5, Color.WHITE)
				return f.cuit(s, 0.5).maillage(s)
		return f.boite(Vector3.ONE, Vector3.ZERO, Color.WHITE, Vector3.ZERO, 0.3 if s == Styles.JOUET else 0.0).cuit(s).maillage(s))


static func bouffee(s: int) -> ArrayMesh:
	return _garde("bouffee%d" % s, func() -> ArrayMesh:
		var f := Formes.new()
		if s == Styles.VOXEL:
			return f.boite(Vector3.ONE * 0.5, Vector3.ZERO, Color.WHITE).cuit(s, 1.0, 0.0, Styles.Rendu.FACETTE).maillage(s)
		return f.boule(Vector3.ONE * 0.5, Vector3.ZERO, Color.WHITE, 6).cuit(s).maillage(s))


# --- Nature ---

static func pin(s: int, v: int) -> ArrayMesh:
	return _garde("pin%d/%d" % [s, v], func() -> ArrayMesh:
		var f := Formes.new()
		var tr := Styles.coul("tronc", s)
		var c := Styles.coul("pin", s)
		var h := 1.0 + 0.22 * v
		if s == Styles.ACTUEL:
			f.cylindre(0.4, 0.28, 1.8, Vector3(0, 0.9, 0), tr, Vector3.ZERO, 6)
			for k in 3:
				f.cylindre(2.1 - 0.55 * k, 0.35 if k < 2 else 0.0, 2.5, Vector3(0, 2.6 + 1.6 * k, 0) * h, c.lightened(0.05 * k), Vector3(0, k, 0), 8)
			return f.cuit(s).maillage(s)
		if s == Styles.JOUET:
			f.cylindre(0.42, 0.34, 1.6, Vector3(0, 0.8, 0), tr, Vector3.ZERO, 8)
			for k in 3:
				f.boule(Vector3(1.85 - 0.45 * k, 1.35 - 0.12 * k, 1.85 - 0.45 * k), Vector3(0, 2.3 + 1.35 * k * h, 0), c.lightened(0.1 * k), 8)
			return f.cuit(s).degrade(0.85, 1.08).maillage(s)
		f.cylindre(0.34, 0.16, 3.0, Vector3(0, 1.5, 0), tr, Vector3.ZERO, 6)
		var n := 6 if s == Styles.AUBE else 4
		for k in n:
			var a := float(k) / n
			var r := lerpf(1.9, 0.55, a) * (1.0 if k % 2 == 0 else 0.92)
			f.cylindre(r, r * 0.18 if k < n - 1 else 0.02, 5.6 / n * 1.55, Vector3(0, (1.7 + 5.4 * a + 0.5) * h, 0), c.lightened(0.1 * a), Vector3(0.05 * sin(k * 2.1 + v), k * 0.7, 0.05 * cos(k * 1.7)), 8)
		f.cuit(s, T / 6.0, 0.22 if s == Styles.AUBE else 0.0, Styles.Rendu.FACETTE if s == Styles.BD else -1)
		return f.degrade(0.62, 1.28 if s == Styles.AUBE else 1.12).maillage(s))


static func feuillu(s: int, v: int) -> ArrayMesh:
	return _garde("feuillu%d/%d" % [s, v], func() -> ArrayMesh:
		var f := Formes.new()
		var tr := Styles.coul("tronc", s)
		var c := Styles.coul("feuille", s)
		if v % 2 == 1:
			c = c.lerp([c.lightened(0.2), Color(0.88, 0.6, 0.2), Color(0.98, 0.48, 0.3), Color(1, 0.84, 0.55), Color(0.98, 0.72, 0.78)][s], 0.75)
		if s == Styles.ACTUEL:
			f.cylindre(0.32, 0.24, 2.4, Vector3(0, 1.2, 0), tr, Vector3.ZERO, 6)
			f.boule(Vector3(1.9, 1.7, 1.9), Vector3(0, 3.4, 0), c, 7)
			f.boule(Vector3(1.2, 1.1, 1.2), Vector3(1.0, 2.9, 0.5), c.lightened(0.08), 7)
			return f.cuit(s).maillage(s)
		f.cylindre(0.4, 0.24, 2.6, Vector3(0, 1.3, 0), tr, Vector3(0, 0, 0.06), 7)
		if s == Styles.JOUET:
			f.boule(Vector3(1.9, 1.8, 1.9), Vector3(0, 3.6, 0), c, 8)
			f.boule(Vector3(1.05, 1.0, 1.05), Vector3(1.25, 2.9, 0.5), c.lightened(0.12), 8)
			return f.cuit(s).degrade(0.88, 1.06).maillage(s)
		f.cylindre(0.15, 0.08, 1.7, Vector3(0.6, 2.4, 0.1), tr, Vector3(0, 0, -0.8), 5)
		f.cylindre(0.15, 0.08, 1.7, Vector3(-0.6, 2.5, -0.1), tr, Vector3(0, 0, 0.8), 5)
		for b: Array in [[0, 4.5, 0, 1.55], [1.3, 3.7, 0.4, 1.2], [-1.3, 3.8, -0.3, 1.25], [0.2, 3.7, 1.2, 1.1], [-0.2, 3.9, -1.2, 1.15]]:
			f.boule(Vector3(b[3], b[3] * 0.8, b[3]), Vector3(b[0], b[1], b[2]), c.lightened(0.07 * (b[1] - 3.7)), 7)
		f.cuit(s, T / 6.0, 0.4 if s == Styles.AUBE else 0.0, Styles.Rendu.FACETTE if s == Styles.BD else -1)
		return f.degrade(0.6, 1.2 if s == Styles.AUBE else 1.08).maillage(s))


static func rocher(s: int, v: int) -> ArrayMesh:
	return _garde("rocher%d/%d" % [s, v], func() -> ArrayMesh:
		var f := Formes.new()
		var c := Styles.coul("roche", s)
		f.boule(Vector3(1.2, 0.95 + 0.3 * v, 0.95), Vector3(0, 0.45, 0), c, 7, Vector3(0.2, v, 0.15))
		f.boule(Vector3(0.7, 0.55, 0.65), Vector3(1.05, 0.25, 0.4), c.lightened(0.08), 6)
		if s == Styles.AUBE or s == Styles.VOXEL:  # Mousse
			f.boule(Vector3(0.75, 0.3, 0.62), Vector3(-0.1, 1.15 + 0.3 * v, 0), Styles.coul("herbe", s), 6)
		f.cuit(s, T / 6.0, 0.0 if s == Styles.JOUET else 0.38, Styles.Rendu.FACETTE if s == Styles.BD else -1)
		return f.degrade(0.75, 1.1).maillage(s))


## Touffe d'herbe ou petite fleur (v = 1).
static func touffe(s: int, v: int) -> ArrayMesh:
	return _garde("touffe%d/%d" % [s, v], func() -> ArrayMesh:
		var f := Formes.new()
		var c := Styles.coul("herbe2", s)
		var fleur: Color = [Color(1, 0.9, 0.5), Color(0.95, 0.5, 0.3), Color(1, 0.35, 0.4), Color(1, 0.6, 0.75), Color(1, 0.85, 0.3)][s]
		if s == Styles.VOXEL:
			if v == 1:
				f.boite(Vector3(0.1, 0.36, 0.1), Vector3(0.067, 0.2, 0.067), c.darkened(0.2))
				f.boite(Vector3(0.38, 0.12, 0.12), Vector3(0.067, 0.467, 0.067), fleur)
				f.boite(Vector3(0.12, 0.12, 0.38), Vector3(0.067, 0.467, 0.067), fleur)
				f.boite(Vector3(0.12, 0.12, 0.12), Vector3(0.067, 0.467, 0.067), Color(1, 1, 0.9))
			else:
				for b: Array in [[0, 0, 0.4], [1, 1, 0.27], [-1, 0, 0.27], [0, -1, 0.14], [2, 0, 0.14]]:
					f.boite(Vector3(0.12, b[2], 0.12), Vector3(b[0] * 0.133 + 0.067, b[2] * 0.5, b[1] * 0.133 + 0.067), c)
			return f.cuit(s, 0.1333).degrade(0.85, 1.12).maillage(s)
		if s == Styles.JOUET:
			if v == 1:
				f.cylindre(0.035, 0.03, 0.4, Vector3(0, 0.2, 0), Styles.coul("pin", s), Vector3.ZERO, 4)
				for k in 5:
					f.boule(Vector3.ONE * 0.1, Vector3(cos(k * TAU / 5) * 0.12, 0.44, sin(k * TAU / 5) * 0.12), fleur, 5)
				f.boule(Vector3.ONE * 0.09, Vector3(0, 0.49, 0), Color(1, 0.9, 0.5), 5)
			else:
				for k in 3:
					f.boule(Vector3(0.1, 0.24, 0.1), Vector3(cos(k * 2.1) * 0.12, 0.16, sin(k * 2.1) * 0.12), c.darkened(0.06), 5, Vector3(sin(k * 2.1) * 0.4, 0, -cos(k * 2.1) * 0.4))
			return f.cuit(s).maillage(s)
		var n := 6 if s == Styles.AUBE else 4
		for k in n:
			var a := k * 2.4 + v
			var d := Vector3(cos(a), 0, sin(a))
			var h := (0.85 if s == Styles.AUBE else 0.5) * (0.65 + 0.35 * sin(k * 1.9 + 1.0))
			var o := d * (0.16 if s == Styles.AUBE else 0.07)
			var cote := Vector3(-d.z, 0, d.x) * 0.055
			var bout := o + d * h * 0.35 + Vector3.UP * h
			var bas := Styles.coul("herbe", s).darkened(0.12)
			var sommet := c.lightened(0.28) if s == Styles.AUBE else c
			if s == Styles.AUBE and k % 3 == 0:
				sommet = Color(0.98, 0.8, 0.42)
			for sens: float in [1.0, -1.0]:
				f.triangle(o - cote, o + cote, bout, d * sens, bas, bas, sommet, [Vector3.UP, Vector3.UP, Vector3.UP])
			if v == 1 and k < 2:
				f.boule(Vector3.ONE * 0.075, bout, fleur, 4)
		if v == 1:
			var l := Formes.new()
			l._prims = f._prims
			l.cuit(s, 0.1, 0.0, Styles.Rendu.FACETTE)
			f._s.append_array(l._s)
			f._n.append_array(l._n)
			f._c.append_array(l._c)
		return f.maillage(s))


static func nuage(s: int, v: int) -> ArrayMesh:
	return _garde("nuage%d/%d" % [s, v], func() -> ArrayMesh:
		var f := Formes.new()
		for j in 5:
			var r := (1.0 - absf(j - 2.0) * 0.23) * (1.0 + 0.2 * sin(j * 2.0 + v * 3.0))
			f.boule(Vector3(8.0, 5.0 if s != Styles.AUBE else 2.0, 5.5) * r, Vector3((j - 2) * 7.0, r * 1.5 if s != Styles.VOXEL else 0.0, 2.0 * sin(j * 3.0 + v)), Styles.coul("nuage", s), 7)
		return f.cuit(s, 2.4).degrade(0.86, 1.05).maillage(s))


static func caisse(s: int) -> ArrayMesh:
	return _garde("caisse%d" % s, func() -> ArrayMesh:
		var f := Formes.new()
		var b := Color(0.75, 0.52, 0.3).lerp(Styles.coul("mur", s), 0.3)
		f.boite(Vector3.ONE * 1.0, Vector3(0, 0.55, 0), b.darkened(0.14))
		if s != Styles.ACTUEL:
			for x: float in [-0.5, 0.5]:
				for z: float in [-0.5, 0.5]:
					f.boite(Vector3(0.18, 1.1, 0.18), Vector3(x, 0.55, z), b.lightened(0.12))
			for y: float in [0.09, 1.01]:
				for x: float in [-0.5, 0.5]:
					f.boite(Vector3(0.16, 0.18, 1.0), Vector3(x, y, 0), b.lightened(0.12))
					f.boite(Vector3(1.0, 0.18, 0.16), Vector3(0, y, x), b.lightened(0.12))
		return f.cuit(s, 0.1).maillage(s))


## Vigile de NORMA, un seul maillage.
static func vigile(s: int) -> ArrayMesh:
	return _garde("vigile%d" % s, func() -> ArrayMesh:
		var f := Formes.new()
		var peau := Styles.coul("peau", s)
		var bleu: Color = [Color(0.22, 0.26, 0.4), Color(0.2, 0.25, 0.32), Color(0.25, 0.25, 0.6), Color(0.42, 0.46, 0.72), Color(0.22, 0.26, 0.44)][s]
		var gilet: Color = [Color(1, 0.5, 0.2), Color(0.85, 0.42, 0.15), Color(1, 0.5, 0.1), Color(1, 0.65, 0.35), Color(0.98, 0.5, 0.16)][s]
		for x: float in [-0.17, 0.17]:
			f.boite(Vector3(0.24, 0.62, 0.28), Vector3(x, 0.42, 0), bleu)
			f.boite(Vector3(0.26, 0.16, 0.42), Vector3(x, 0.09, -0.06), Color(0.12, 0.11, 0.15))
			f.boite(Vector3(0.18, 0.6, 0.2), Vector3(x * 2.5, 0.98, -0.05), bleu, Vector3(0.35, 0, 0))
			f.boule(Vector3.ONE * 0.12, Vector3(x * 2.5, 0.68, -0.2), peau, 6)
		f.boite(Vector3(0.64, 0.66, 0.4), Vector3(0, 1.02, 0), gilet)
		f.boite(Vector3(0.67, 0.1, 0.43), Vector3(0, 0.95, 0), Color(1, 0.95, 0.65))
		f.boule(Vector3(0.24, 0.25, 0.23), Vector3(0, 1.56, 0), peau, 8)
		f.boite(Vector3(0.5, 0.17, 0.5), Vector3(0, 1.78, 0), bleu)
		f.boite(Vector3(0.42, 0.07, 0.24), Vector3(0, 1.7, -0.3), bleu.darkened(0.25))
		for x: float in [-0.09, 0.09]:
			f.boite(Vector3(0.07, 0.09, 0.05), Vector3(x, 1.58, -0.23), Color(0.08, 0.07, 0.1))
		return f.cuit(s, 0.085).maillage(s))


# --- Le héros ---

static func heros(s: int) -> Dictionary:
	if not _cache.has("heros%d" % s):
		_cache["heros%d" % s] = _heros_actuel() if s == Styles.ACTUEL else _heros_neuf(s)
	return _cache["heros%d" % s]


## Le héros du prototype, repris tel quel.
static func _heros_actuel() -> Dictionary:
	var s := Styles.ACTUEL
	var p := Styles.coul("peau", s)
	var bleu := Styles.coul("cape", s)
	var m := func(f: Formes) -> ArrayMesh: return f.cuit(s).maillage(s)
	return {
		"corps": m.call(Formes.new().boule(Vector3(0.62, 0.55, 0.46), Vector3(0, 0.62, 0), p, 8).boule(Vector3(0.5, 0.36, 0.42), Vector3(0, 0.2, 0), p, 8)
			.boite(Vector3(0.16, 0.16, 0.05), Vector3(-0.2, 0.78, -0.42), Color(1, 0.35, 0.45), Vector3(0, 0, PI / 4))
			.cylindre(0.36, 0.5, 0.3, Vector3(0, 0.06, 0), Color(0.85, 0.16, 0.2)).boite(Vector3(0.24, 0.12, 0.06), Vector3(0, 0.16, -0.45), Color(1, 0.82, 0.2))
			.boite(Vector3(0.5, 0.36, 0.46), Vector3(0, 1.28, -0.06), p).boite(Vector3(0.58, 0.2, 0.5), Vector3(0, 1.08, -0.1), p.darkened(0.06))
			.boite(Vector3(0.56, 0.1, 0.52), Vector3(0, 1.49, -0.05), Color(0.28, 0.16, 0.1)).boite(Vector3(0.46, 0.09, 0.08), Vector3(0, 1.41, -0.31), Color(0.22, 0.12, 0.08))
			.boite(Vector3(0.12, 0.12, 0.04), Vector3(-0.12, 1.3, -0.3), Color.WHITE).boite(Vector3(0.12, 0.12, 0.04), Vector3(0.12, 1.3, -0.3), Color.WHITE)
			.boite(Vector3(0.05, 0.05, 0.03), Vector3(-0.08, 1.29, -0.325), Color(0.1, 0.1, 0.1)).boite(Vector3(0.05, 0.05, 0.03), Vector3(0.14, 1.32, -0.325), Color(0.1, 0.1, 0.1))
			.boite(Vector3(0.14, 0.1, 0.12), Vector3(0, 1.2, -0.36), p.darkened(0.12)).boite(Vector3(0.26, 0.05, 0.03), Vector3(0.02, 1.07, -0.36), Color(1, 1, 0.95))),
		"cape": m.call(Formes.new().boite(Vector3(0.74, 0.12, 0.5), Vector3(0, 0.06, -0.34), bleu).boite(Vector3(0.78, 0.95, 0.06), Vector3(0, -0.42, 0.1), bleu, Vector3(-0.16, 0, 0))
			.boite(Vector3(0.79, 0.12, 0.07), Vector3(0, -0.67, 0.14), Color.WHITE, Vector3(-0.16, 0, 0))),
		"bras": m.call(Formes.new().boule(Vector3(0.2, 0.2, 0.2), Vector3.ZERO, p).cylindre(0.13, 0.17, 0.6, Vector3(0, -0.3, 0), p).boite(Vector3(0.38, 0.36, 0.4), Vector3(0, -0.74, 0), p.darkened(0.04))),
		"jambe": m.call(Formes.new().cylindre(0.13, 0.17, 0.45, Vector3(0, -0.2, 0), p).boite(Vector3(0.26, 0.16, 0.42), Vector3(0, -0.47, -0.06), Color(0.45, 0.27, 0.15))),
		"arme": m.call(Formes.new().cylindre(0.06, 0.06, 1.5, Vector3(0, -0.5, 0), Color(0.9, 0.7, 0.15)).boite(Vector3(0.42, 0.42, 0.85), Vector3(0, -1.25, 0), Color(0.45, 0.48, 0.55))),
		"hanche": 0.55, "epaule": Vector3(0.6, 0.86, 0), "nuque": Vector3(0, 0.98, 0.4), "ecart": 0.23, "main": -0.7,
	}


## Le même bonhomme, redessiné : torse en V, mâchoire en tiroir, front minuscule, serviette en cape.
static func _heros_neuf(s: int) -> Dictionary:
	var p := Styles.coul("peau", s)
	var ombre := p.darkened(0.1)
	var clair := p.lightened(0.14)
	var slip: Color = [Color.RED, Color(0.7, 0.16, 0.14), Color(0.95, 0.12, 0.2), Color(0.98, 0.35, 0.38), Color(0.85, 0.18, 0.2)][s]
	var bleu := Styles.coul("cape", s)
	var poil: Color = [Color.BLACK, Color(0.24, 0.12, 0.08), Color(0.32, 0.12, 0.1), Color(0.55, 0.32, 0.24), Color(0.3, 0.18, 0.11)][s]
	var cuir := Color(0.42, 0.25, 0.16).lerp(Styles.coul("tronc", s), 0.4)
	var noir := Color(0.08, 0.06, 0.1)
	var pas := 0.085
	var t := 1.18 if s == Styles.JOUET else 1.0  # Les jouets ont une grosse tête.
	var m := func(f: Formes) -> ArrayMesh: return f.cuit(s, pas, 0.0, -1, 0.035).maillage(s)
	var corps := Formes.new()
	corps.boule(Vector3(0.44, 0.34, 0.36), Vector3(0, 0.3, 0), p, 9)
	corps.boule(Vector3(0.72, 0.46, 0.46), Vector3(0, 0.78, 0.02), p, 10)
	for x: float in [-1.0, 1.0]:
		corps.boule(Vector3(0.34, 0.25, 0.2), Vector3(0.27 * x, 0.84, -0.32), clair, 8)
		corps.boule(Vector3(0.24, 0.24, 0.26), Vector3(0.42 * x, 1.08, 0.02), p, 7)
		if s != Styles.VOXEL:
			corps.boule(Vector3(0.12, 0.08, 0.06), Vector3(0.12 * x, 0.45, -0.35), clair, 6)
	corps.cylindre(0.34, 0.45, 0.3, Vector3(0, 0.06, 0), slip, Vector3.ZERO, 9)
	corps.cylindre(0.47, 0.47, 0.1, Vector3(0, 0.23, 0), cuir, Vector3.ZERO, 9)
	corps.boite(Vector3(0.28, 0.2, 0.1), Vector3(0, 0.23, -0.46), Color(1, 0.8, 0.25))
	# La tête
	var y := 1.2
	corps.boite(Vector3(0.44, 0.34, 0.42) * t, Vector3(0, y + 0.3 * t, -0.08), p)
	corps.boite(Vector3(0.56, 0.26, 0.5) * t, Vector3(0, y + 0.1 * t, -0.14), p.darkened(0.04))
	corps.boite(Vector3(0.42, 0.13, 0.05) * t, Vector3(0, y + 0.06 * t, -0.14 - 0.25 * t), Color(1, 0.99, 0.94))
	corps.boite(Vector3(0.46, 0.1, 0.1) * t, Vector3(0, y + 0.42 * t, -0.08 - 0.21 * t), poil)
	corps.boite(Vector3(0.48, 0.12, 0.46) * t, Vector3(0, y + 0.51 * t, -0.06), poil)
	corps.boite(Vector3(0.14, 0.2, 0.16) * t, Vector3(0.05, y + 0.62 * t, -0.16), poil, Vector3(0.4, 0, -0.35))
	corps.boite(Vector3(0.12, 0.14, 0.14) * t, Vector3(0, y + 0.25 * t, -0.08 - 0.25 * t), ombre)
	for x: float in [-1.0, 1.0]:
		if s == Styles.VOXEL:  # Un œil = un cube blanc et un noir, sinon il a l'air de porter des lunettes.
			corps.boite(Vector3(0.09, 0.08, 0.08), Vector3(0.2125 * x, 1.5725, -0.2975), Color.WHITE)
			corps.boite(Vector3(0.08, 0.08, 0.08), Vector3(0.1275 * x, 1.5725, -0.2975), noir)
			continue
		corps.boite(Vector3(0.13, 0.12, 0.05) * t, Vector3(0.13 * x * t, y + 0.33 * t, -0.08 - 0.205 * t), Color.WHITE)
		corps.boite(Vector3(0.06, 0.07, 0.04) * t, Vector3((0.13 * x - 0.02) * t, y + 0.32 * t, -0.08 - 0.23 * t), noir)
		corps.boule(Vector3(0.05, 0.09, 0.07) * t, Vector3(0.25 * x * t, y + 0.3 * t, -0.04), ombre, 6)
	var cape := Formes.new()
	cape.boite(Vector3(0.84, 0.16, 0.5), Vector3(0, 0.02, -0.22), bleu)
	for k in 4:
		cape.boite(Vector3(0.74 + 0.1 * k, 0.34, 0.1), Vector3(0, -0.13 - 0.29 * k, 0.1 + 0.03 * k * k), bleu.darkened(0.04 * (k % 2)), Vector3(-0.1 - 0.12 * k, 0, 0), 0.2)
	cape.boite(Vector3(1.08, 0.13, 0.12), Vector3(0, -1.07, 0.4), Color(1, 0.98, 0.93), Vector3(-0.46, 0, 0), 0.2)
	var bras := Formes.new()
	bras.boule(Vector3(0.26, 0.25, 0.27), Vector3(0, -0.02, 0), p, 8)
	bras.boule(Vector3(0.21, 0.29, 0.23), Vector3(0, -0.26, -0.02), clair, 8)
	bras.cylindre(0.2, 0.15, 0.4, Vector3(0, -0.6, 0), p, Vector3.ZERO, 8)
	bras.cylindre(0.22, 0.22, 0.17, Vector3(0, -0.66, 0), cuir, Vector3.ZERO, 8)
	bras.boite(Vector3(0.36, 0.32, 0.38), Vector3(0, -0.88, 0), ombre)
	bras.boite(Vector3(0.38, 0.13, 0.32), Vector3(0, -0.93, -0.05), p)
	var jambe := Formes.new()
	jambe.boule(Vector3(0.22, 0.3, 0.24), Vector3(0, -0.1, 0), p, 8)
	jambe.cylindre(0.14, 0.17, 0.3, Vector3(0, -0.32, 0), p, Vector3.ZERO, 7)
	jambe.cylindre(0.2, 0.22, 0.2, Vector3(0, -0.42, 0), cuir, Vector3.ZERO, 7)
	jambe.boite(Vector3(0.32, 0.2, 0.52), Vector3(0, -0.56, -0.08), cuir)
	var arme := Formes.new()
	var fer: Color = [Color.GRAY, Color(0.4, 0.4, 0.44), Color(0.5, 0.56, 0.78), Color(0.66, 0.72, 0.86), Color(0.45, 0.48, 0.56)][s]
	arme.cylindre(0.065, 0.065, 1.9, Vector3(0, -0.5, 0), Color(0.62, 0.4, 0.22), Vector3.ZERO, 6)
	arme.cylindre(0.085, 0.085, 0.4, Vector3(0, 0, 0), cuir, Vector3.ZERO, 6)
	arme.boite(Vector3(0.52, 0.52, 0.8), Vector3(0, -1.42, 0), fer)
	for z: float in [-1.0, 1.0]:
		arme.boite(Vector3(0.64, 0.64, 0.2), Vector3(0, -1.42, 0.46 * z), fer.lightened(0.16))
	arme.boite(Vector3(0.56, 0.56, 0.14), Vector3(0, -1.42, 0), Color(1, 0.75, 0.2))
	return {"corps": m.call(corps), "cape": m.call(cape), "bras": m.call(bras), "jambe": m.call(jambe), "arme": m.call(arme),
		"hanche": 0.66, "epaule": Vector3(0.8, 0.98, 0), "nuque": Vector3(0, 1.14, 0.42), "ecart": 0.24, "main": -0.88}
