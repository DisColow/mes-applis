class_name Formes
extends RefCounted
## Une recette de formes simples (boîtes, boules, cylindres), que chaque style cuisine à sa façon :
## à facettes, lisse aux coins arrondis, ou découpée en petits cubes ombrés dans les coins.

enum { BOITE, BOULE, CYLINDRE }
const DIRS: Array[Vector3i] = [Vector3i.RIGHT, Vector3i.LEFT, Vector3i.UP, Vector3i.DOWN, Vector3i.BACK, Vector3i.FORWARD]

var _prims: Array[Dictionary] = []
var _s := PackedVector3Array()
var _n := PackedVector3Array()
var _c := PackedColorArray()


func boite(t: Vector3, pos: Vector3, coul: Color, rot := Vector3.ZERO, rond := 0.3) -> Formes:
	_prims.append({"g": BOITE, "t": Transform3D(Basis.from_euler(rot), pos), "d": t * 0.5, "c": coul, "r": rond})
	return self


func boule(r: Vector3, pos: Vector3, coul: Color, seg := 8, rot := Vector3.ZERO) -> Formes:
	_prims.append({"g": BOULE, "t": Transform3D(Basis.from_euler(rot), pos), "d": r, "c": coul, "r": seg})
	return self


## d = (rayon du bas, demi-hauteur, rayon du haut)
func cylindre(bas: float, haut: float, h: float, pos: Vector3, coul: Color, rot := Vector3.ZERO, seg := 8) -> Formes:
	_prims.append({"g": CYLINDRE, "t": Transform3D(Basis.from_euler(rot), pos), "d": Vector3(bas, h * 0.5, haut), "c": coul, "r": seg})
	return self


## Triangle libre. La face visible est celle qui regarde vers « dehors ».
func triangle(a: Vector3, b: Vector3, c: Vector3, dehors: Vector3, ca: Color, cb: Color, cc: Color, lisses := []) -> void:
	var n := (c - a).cross(b - a)
	if n.length_squared() < 1e-14:
		return
	if n.dot(dehors) < 0.0:
		var p := b
		b = c
		c = p
		var q := cb
		cb = cc
		cc = q
		if not lisses.is_empty():
			lisses = [lisses[0], lisses[2], lisses[1]]
		n = -n
	n = n.normalized()
	_s.append(a); _s.append(b); _s.append(c)
	_c.append(ca); _c.append(cb); _c.append(cc)
	if lisses.is_empty():
		_n.append(n); _n.append(n); _n.append(n)
	else:
		_n.append(lisses[0]); _n.append(lisses[1]); _n.append(lisses[2])


func _maille(p: Dictionary, lisse: bool) -> Array:
	var m: PrimitiveMesh
	var seg: int = int(p.r) if p.g != BOITE else 0
	if lisse:
		seg = maxi(seg * 2, 12)
	match p.g:
		BOULE:
			var b := SphereMesh.new()
			b.radius = 1.0
			b.height = 2.0
			b.radial_segments = seg
			b.rings = maxi(3, seg / 2)
			m = b
		CYLINDRE:
			var c := CylinderMesh.new()
			c.bottom_radius = p.d.x
			c.top_radius = p.d.z
			c.height = p.d.y * 2.0
			c.radial_segments = seg
			c.rings = 0
			m = c
		_:
			var c := BoxMesh.new()
			c.size = p.d * 2.0
			m = c
	return m.get_mesh_arrays()


static func _alea(p: Vector3) -> float:
	var v := sin(p.dot(Vector3(12.9898, 78.233, 37.719))) * 43758.5453
	return v - floorf(v)


func _cuit(lisse: bool, froisse: float) -> void:
	for p in _prims:
		if lisse and p.g == BOITE and p.r > 0.0:
			_boite_ronde(p)
			continue
		var a := _maille(p, lisse)
		var vs: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
		var ns: PackedVector3Array = a[Mesh.ARRAY_NORMAL]
		var idx: PackedInt32Array = a[Mesh.ARRAY_INDEX]
		var t: Transform3D = p.t
		var e: Vector3 = p.d if p.g == BOULE else Vector3.ONE
		var pts := PackedVector3Array()
		var nn := PackedVector3Array()
		for i in vs.size():
			var q := t * (vs[i] * e)
			if froisse > 0.0:
				var k := (q * 200.0).round() * 0.005
				q += Vector3(_alea(k) - 0.5, _alea(k + Vector3.ONE) - 0.5, _alea(k + Vector3.UP * 3.0) - 0.5) * froisse
			pts.append(q)
			nn.append((t.basis * (ns[i] / e)).normalized())
		for i in range(0, idx.size(), 3):
			var p0 := pts[idx[i]]
			var p1 := pts[idx[i + 1]]
			var p2 := pts[idx[i + 2]]
			var n := (p2 - p0).cross(p1 - p0)
			if n.length_squared() < 1e-12:
				continue
			n = n.normalized()
			var c: Color = p.c
			if not lisse:
				c = c.lightened(0.05 * absf(sin(n.x * 7.0 + n.z * 11.0 + n.y * 5.0)))
			for k in 3:
				_s.append(pts[idx[i + k]])
				_n.append(nn[idx[i + k]] if lisse else n)
				_c.append(c)


func _boite_ronde(p: Dictionary) -> void:
	var d: Vector3 = p.d
	var r: float = minf(minf(d.x, d.y), d.z) * float(p.r)
	var t: Transform3D = p.t
	var dedans := d - Vector3.ONE * r
	for axe in 3:
		var u := (axe + 1) % 3
		var v := (axe + 2) % 3
		for s: float in [-1.0, 1.0]:
			var gp := []
			var gn := []
			for i in 4:
				for j in 4:
					var q := Vector3.ZERO
					q[axe] = s * d[axe]
					q[u] = [-d[u], -dedans[u], dedans[u], d[u]][i]
					q[v] = [-d[v], -dedans[v], dedans[v], d[v]][j]
					var c := q.clamp(-dedans, dedans)
					var n := (q - c).normalized()
					gp.append(t * (c + n * r))
					gn.append(t.basis * n)
			var dehors := Vector3.ZERO
			dehors[axe] = s
			dehors = t.basis * dehors
			for i in 3:
				for j in 3:
					var a := i * 4 + j
					for tr: Array in [[a, a + 1, a + 5], [a, a + 5, a + 4]]:
						triangle(gp[tr[0]], gp[tr[1]], gp[tr[2]], dehors + gn[tr[0]], p.c, p.c, p.c, [gn[tr[0]], gn[tr[1]], gn[tr[2]]])


## Découpe la recette en cubes de côté « pas », avec de l'ombre dans les creux.
func _cubes(pas: float, grain: float) -> void:
	var cases := {}
	for p in _prims:
		var t: Transform3D = p.t
		var d: Vector3 = p.d
		if p.g == CYLINDRE:
			d = Vector3(maxf(p.d.x, p.d.z), p.d.y, maxf(p.d.x, p.d.z))
		var mini_ := Vector3.ONE * pas * 0.501
		d = d.max(mini_)
		var b := t * AABB(-d, d * 2.0)
		var inv := t.affine_inverse()
		var i0 := Vector3i((b.position / pas).floor())
		var i1 := Vector3i((b.end / pas).ceil())
		for x in range(i0.x, i1.x + 1):
			for y in range(i0.y, i1.y + 1):
				for z in range(i0.z, i1.z + 1):
					var q := inv * ((Vector3(x, y, z) + Vector3.ONE * 0.5) * pas)
					var dedans := false
					match p.g:
						BOITE:
							dedans = absf(q.x) <= d.x and absf(q.y) <= d.y and absf(q.z) <= d.z
						BOULE:
							dedans = (q / d).length_squared() <= 1.0
						CYLINDRE:
							if absf(q.y) <= d.y:
								var r := maxf(lerpf(p.d.x, p.d.z, (q.y / d.y + 1.0) * 0.5), pas * 0.5)
								dedans = q.x * q.x + q.z * q.z <= r * r
					if dedans:
						cases[Vector3i(x, y, z)] = p.c
	cubes(cases, pas, grain)


## Affiche un dictionnaire case -> couleur : faces cachées retirées, coins assombris.
func cubes(cases: Dictionary, pas: float, grain := 0.06, sans_dessous := false) -> void:
	for k: Vector3i in cases:
		var c: Color = cases[k]
		var a := _alea(Vector3(k))
		c = c.lightened(a * grain) if a > 0.5 else c.darkened((0.5 - a) * grain * 2.0)
		for f in 6:
			var n := DIRS[f]
			if cases.has(k + n) or (sans_dessous and f == 3):
				continue
			var axe := f / 2
			var u := Vector3i.ZERO
			var v := Vector3i.ZERO
			u[(axe + 1) % 3] = 1
			v[(axe + 2) % 3] = 1
			var centre := (Vector3(k) + Vector3.ONE * 0.5 + Vector3(n) * 0.5) * pas
			var pts := []
			var cs := []
			var som := []
			for w: Vector2i in [Vector2i(-1, -1), Vector2i(1, -1), Vector2i(1, 1), Vector2i(-1, 1)]:
				var c1 := 1 if cases.has(k + n + u * w.x) else 0
				var c2 := 1 if cases.has(k + n + v * w.y) else 0
				var o := 3 if c1 + c2 == 2 else c1 + c2 + (1 if cases.has(k + n + u * w.x + v * w.y) else 0)
				som.append(o)
				var l := 1.0 - 0.14 * o
				cs.append(Color(c.r * l * (1.0 - 0.02 * o), c.g * l, minf(1.0, c.b * (l + 0.03 * o))))
				pts.append(centre + (Vector3(u) * w.x + Vector3(v) * w.y) * pas * 0.5)
			var tri := [[0, 1, 2], [0, 2, 3]] if som[0] + som[2] <= som[1] + som[3] else [[0, 1, 3], [1, 2, 3]]
			for q: Array in tri:
				triangle(pts[q[0]], pts[q[1]], pts[q[2]], Vector3(n), cs[q[0]], cs[q[1]], cs[q[2]])


## Fonce le bas et éclaircit le haut, comme un coup de pinceau.
func degrade(bas: float, haut: float) -> Formes:
	var y0 := 1e9
	var y1 := -1e9
	for p in _s:
		y0 = minf(y0, p.y)
		y1 = maxf(y1, p.y)
	for i in _s.size():
		var k := lerpf(bas, haut, (_s[i].y - y0) / maxf(0.001, y1 - y0))
		_c[i] = Color(_c[i].r * k, _c[i].g * k, _c[i].b * lerpf(k, 1.0, 0.25))
	return self


## Transforme la recette en triangles selon le style. « pas » : taille des cubes du voxel.
func cuit(s: int, pas := 0.1, froisse := 0.0, rendu := -1, grain := 0.09) -> Formes:
	var r: int = Styles.RENDU[s] if rendu < 0 else rendu
	if r == Styles.Rendu.VOXEL:
		_cubes(pas, grain)
	else:
		_cuit(r == Styles.Rendu.LISSE, froisse)
	_prims.clear()
	return self


func maillage(s: int) -> ArrayMesh:
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = _s
	a[Mesh.ARRAY_NORMAL] = _n
	a[Mesh.ARRAY_COLOR] = _c
	if s == Styles.BD:  # Le trait d'encre a besoin d'une normale commune à tous les triangles d'un coin.
		var somme := {}
		var cles := []
		for i in _s.size():
			var k := Vector3i((_s[i] * 500.0).round())
			cles.append(k)
			var deja: Array = somme.get(k, [])
			var nouveau := true
			for d: Vector3 in deja:
				if d.dot(_n[i]) > 0.98:
					nouveau = false
					break
			if nouveau:
				deja.append(_n[i])
				somme[k] = deja
		var uv := PackedVector2Array()
		var uv2 := PackedVector2Array()
		for k: Vector3i in cles:
			var n := Vector3.ZERO
			for d: Vector3 in somme[k]:
				n += d
			n = n.normalized()
			uv.append(Vector2(n.x, n.y))
			uv2.append(Vector2(n.z, 0))
		a[Mesh.ARRAY_TEX_UV] = uv
		a[Mesh.ARRAY_TEX_UV2] = uv2
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	return m
