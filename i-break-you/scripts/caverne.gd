class_name Caverne
extends Node3D
## Le dedans d'une grotte, creusé d'après un plan : des salles rondes et des galeries qui se fondent les unes dans les autres.
## Un sol, des parois bosselées et un plafond en voûte, d'un seul tenant, et la collision est faite des mêmes triangles.
##
## Une salle : {"c": Vector2, "r": rayon, "sol": hauteur, "haut": hauteur sous la voûte}
## Une galerie : {"pts": PackedVector2Array, "demi": demi-largeur, "sol": une hauteur ou une par point, "haut": idem}
## "eau" : au milieu, le sol se creuse de cette profondeur et l'eau y coule. "mare" : toute la salle est noyée à cette profondeur.

const BORD := 4  ## Cases gardées autour de chaque forme.
const BLOC := 14  ## Cases par côté d'un morceau de maillage.
const RANGS := 4  ## Étages de facettes sur une paroi.

var plan: Array = []
var teintes := {"sol": Color(0.8, 0.66, 0.6), "mur": Color(0.62, 0.5, 0.72), "voute": Color(0.4, 0.34, 0.58)}
var pas := 1.5
var x0 := 0.0
var z0 := 0.0
var nx := 0
var nz := 0
var _d := PackedFloat32Array()  ## Distance à la paroi, négative dedans.
var _sol := PackedFloat32Array()
var _voute := PackedFloat32Array()
var _eau := PackedFloat32Array()
var _flux := PackedVector2Array()
var _rng := RandomNumberGenerator.new()


func _init(salles: Array, couleurs := {}, maille := 1.5, graine := 5) -> void:
	plan = salles
	teintes.merge(couleurs, true)
	pas = maille
	_rng.seed = graine
	_creuse()


# --- Le plan -----------------------------------------------------------------------

static func _liste(v: Variant, n: int) -> PackedFloat32Array:
	if v is PackedFloat32Array:
		return v
	var l := PackedFloat32Array()
	l.resize(n)
	l.fill(float(v))
	return l


func _creuse() -> void:
	var coin := Vector2(INF, INF)
	var bout := -coin
	for s: Dictionary in plan:
		for p: Vector2 in (s.pts if s.has("pts") else [s.c]):
			var r: float = s.demi if s.has("pts") else s.r
			coin = coin.min(p - Vector2(r, r))
			bout = bout.max(p + Vector2(r, r))
	x0 = coin.x - BORD * pas
	z0 = coin.y - BORD * pas
	nx = ceili((bout.x - x0) / pas) + BORD
	nz = ceili((bout.y - z0) / pas) + BORD
	var n := nx * nz
	_d.resize(n)
	_d.fill(99.0)
	for l: PackedFloat32Array in [_sol, _voute]:
		l.resize(n)
	_sol.resize(n)
	_voute.resize(n)
	_eau.resize(n)
	_eau.fill(Eau.SEC)
	_flux.resize(n)
	var poids := PackedFloat32Array()
	poids.resize(n)
	var haut_eau := PackedFloat32Array()  # Le niveau de l'eau, pesé à part.
	haut_eau.resize(n)
	var poids_eau := PackedFloat32Array()
	poids_eau.resize(n)
	for s: Dictionary in plan:
		if s.has("pts"):
			var pts: PackedVector2Array = s.pts
			var sols := _liste(s.sol, pts.size())
			var hauts := _liste(s.haut, pts.size())
			for k in pts.size() - 1:
				var va := (pts[k + 1] - pts[k])
				var l2 := va.length_squared()
				_passe(pts[k].min(pts[k + 1]), pts[k].max(pts[k + 1]), s.demi, func(i: int, p: Vector2) -> void:
					var u := clampf((p - pts[k]).dot(va) / l2, 0.0, 1.0)
					var ecart := p.distance_to(pts[k] + va * u)
					_pese(i, ecart - float(s.demi), lerpf(sols[k], sols[k + 1], u), lerpf(hauts[k], hauts[k + 1], u), s, ecart / float(s.demi), va.normalized(), poids, haut_eau, poids_eau))
		else:
			_passe(s.c, s.c, s.r, func(i: int, p: Vector2) -> void:
				var ecart := p.distance_to(s.c)
				_pese(i, ecart - float(s.r), s.sol, s.haut, s, ecart / float(s.r), Vector2.ZERO, poids, haut_eau, poids_eau))
	for i in n:
		if poids[i] <= 0.0:
			continue
		_sol[i] /= poids[i]
		_voute[i] /= poids[i]
		if poids_eau[i] > 0.0:
			_eau[i] = haut_eau[i] / poids_eau[i]


func _passe(a: Vector2, b: Vector2, r: float, quoi: Callable) -> void:
	var marge := r + BORD * pas * 0.9
	for j in range(maxi(0, floori((a.y - marge - z0) / pas)), mini(nz - 1, ceili((b.y + marge - z0) / pas)) + 1):
		for i in range(maxi(0, floori((a.x - marge - x0) / pas)), mini(nx - 1, ceili((b.x + marge - x0) / pas)) + 1):
			quoi.call(j * nx + i, Vector2(x0 + i * pas, z0 + j * pas))


func _pese(i: int, d: float, sol_: float, haut: float, s: Dictionary, part: float, sens: Vector2, poids: PackedFloat32Array, haut_eau: PackedFloat32Array, poids_eau: PackedFloat32Array) -> void:
	_d[i] = minf(_d[i], d)
	var w := exp(clampf(-d * 1.4, -20.0, 20.0))
	poids[i] += w
	var y := sol_
	if s.has("eau"):
		y -= float(s.eau) * smoothstep(0.92, 0.62, part)
		haut_eau[i] += w * (sol_ - 0.22)
		poids_eau[i] += w
		_flux[i] = sens * 2.0
	elif s.has("mare"):
		haut_eau[i] += w * (sol_ + float(s.mare))
		poids_eau[i] += w
	_sol[i] += w * y
	_voute[i] += w * (sol_ + haut)


# --- Lire le relief ----------------------------------------------------------------

func _lit(l: PackedFloat32Array, x: float, z: float) -> float:
	var u := clampf((x - x0) / pas, 0.0, nx - 1.001)
	var v := clampf((z - z0) / pas, 0.0, nz - 1.001)
	var i := int(u)
	var j := int(v)
	u -= i
	v -= j
	var k := j * nx + i
	return lerpf(lerpf(l[k], l[k + 1], u), lerpf(l[k + nx], l[k + nx + 1], u), v)


func sol(x: float, z: float) -> float:
	return _lit(_sol, x, z)


## À quelle distance de la paroi : négatif dedans.
func ecart(x: float, z: float) -> float:
	return _lit(_d, x, z)


func voute(x: float, z: float) -> float:
	var bas := _lit(_sol, x, z)
	return _courbe(bas, _lit(_voute, x, z), -ecart(x, z))


static func _courbe(bas: float, haut: float, fond: float) -> float:
	var t := clampf(fond / maxf(2.0, minf((haut - bas) * 0.55, 9.0)), 0.0, 1.0)
	return lerpf(lerpf(bas, haut, 0.55), haut, sqrt(1.0 - (1.0 - t) * (1.0 - t)))


func eau(x: float, z: float) -> float:
	var i := clampi(roundi((x - x0) / pas), 0, nx - 1)
	var j := clampi(roundi((z - z0) / pas), 0, nz - 1)
	return _eau[j * nx + i] if _d[j * nx + i] < 0.5 else Eau.SEC


## Vers l'intérieur de la grotte, depuis un point près d'une paroi.
func vers_dedans(x: float, z: float) -> Vector2:
	var e := pas
	return -Vector2(ecart(x + e, z) - ecart(x - e, z), ecart(x, z + e) - ecart(x, z - e)).normalized()


## Ramène un point dans la grotte, à cette distance de la paroi.
func dedans(x: float, z: float, marge := 1.0) -> Vector2:
	var p := Vector2(x, z)
	for k in 6:
		var d := ecart(p.x, p.y) + marge
		if d <= 0.0:
			break
		p += vers_dedans(p.x, p.y) * (d + 0.05)
	return p


## Des endroits tirés au sort, à cette distance de la paroi (entre a et b) : [Vector3 au sol, Vector2 vers l'intérieur].
func places(combien: int, a: float, b: float, libre := Callable()) -> Array:
	var l := []
	for essai in combien * 60:
		if l.size() >= combien:
			break
		var p := Vector2(_rng.randf_range(x0, x0 + nx * pas), _rng.randf_range(z0, z0 + nz * pas))
		var d := -ecart(p.x, p.y)
		if d < a or d > b or (libre.is_valid() and not libre.call(p)):
			continue
		if l.any(func(q: Array) -> bool: return Vector2(q[0].x, q[0].z).distance_to(p) < 2.6):
			continue
		l.append([Vector3(p.x, sol(p.x, p.y), p.y), vers_dedans(p.x, p.y)])
	return l


# --- Le maillage ---------------------------------------------------------------------

func _hasard(k: int, j := 0) -> float:
	return fposmod(sin(float(k) * 12.9898 + float(j) * 78.233) * 43758.5453, 1.0)


func _ready() -> void:
	var dans := PackedByteArray()
	dans.resize(nx * nz)
	var ou := PackedVector2Array()  # Les coins proches de la paroi se posent dessus : le contour est lisse.
	ou.resize(nx * nz)
	var dehors := PackedVector2Array()
	dehors.resize(nx * nz)
	for j in range(1, nz - 1):
		for i in range(1, nx - 1):
			var k := j * nx + i
			var p := Vector2(x0 + i * pas, z0 + j * pas)
			ou[k] = p
			if _d[k] < 0.5 * pas:
				dans[k] = 1
				if _d[k] > -2.0 * pas:
					dehors[k] = Vector2(_d[k + 1] - _d[k - 1], _d[k + nx] - _d[k - nx]).normalized()
				if _d[k] > -0.5 * pas:
					ou[k] = p - dehors[k] * _d[k]
	var plein := func(i: int, j: int) -> bool:
		if i < 1 or j < 1 or i >= nx - 2 or j >= nz - 2:
			return false
		var k := j * nx + i
		return dans[k] and dans[k + 1] and dans[k + nx] and dans[k + nx + 1]
	var haut := func(k: int) -> float:
		var fond := maxf(0.0, -_d[k])
		return _courbe(_sol[k], _voute[k], 0.0 if absf(_d[k]) < 0.5 * pas else fond) + (_hasard(k) - 0.5) * 1.5 * smoothstep(0.5, 4.0, fond)
	for bj in range(0, nz, BLOC):
		for bi in range(0, nx, BLOC):
			var f := Formes.new()
			var g := Formes.new()
			var e := _nouvelle_eau()
			for j in range(bj, mini(bj + BLOC, nz - 1)):
				for i in range(bi, mini(bi + BLOC, nx - 1)):
					if plein.call(i, j):
						_case(f, g, e, j * nx + i, ou, haut)
						for c: Array in [[0, -1, 0, 1], [0, 1, nx, nx + 1], [-1, 0, 0, nx], [1, 0, 1, nx + 1]]:
							if not plein.call(i + c[0], j + c[1]):
								_mur(f, j * nx + i + c[2], j * nx + i + c[3], Vector2(c[0], c[1]), ou, dehors, haut)
			_pose(f, true)
			_pose(g, false)
			_pose_eau(e)


func _face(f: Formes, a: Vector3, b: Vector3, c: Vector3, vers: Vector3, coul: Color) -> void:
	if (c - a).cross(b - a).dot(vers) < 0.0:
		f.triangle(a, c, b, coul)
	else:
		f.triangle(a, b, c, coul)


func _case(f: Formes, g: Formes, e: Dictionary, k: int, ou: PackedVector2Array, haut: Callable) -> void:
	var l := [k, k + 1, k + nx + 1, k + nx]
	var bas: Array[Vector3] = []
	var dessus: Array[Vector3] = []
	var noye := true
	for c: int in l:
		bas.append(Vector3(ou[c].x, _sol[c], ou[c].y))
		dessus.append(Vector3(ou[c].x, haut.call(c), ou[c].y))
		noye = noye and _eau[c] != Eau.SEC
	for t: Array in [[0, 1, 2], [0, 2, 3]]:
		var h := _hasard(k, t[1])
		var pente := maxf(absf(bas[t[0]].y - bas[t[1]].y), absf(bas[t[1]].y - bas[t[2]].y))
		var c: Color = (teintes.sol as Color).lerp(teintes.mur, smoothstep(pas * 0.5, pas * 1.4, pente)).darkened(0.1 * h)
		_face(f, bas[t[0]], bas[t[1]], bas[t[2]], Vector3.UP, c)
		_face(g, dessus[t[0]], dessus[t[1]], dessus[t[2]], Vector3.DOWN, (teintes.voute as Color).lightened(0.12 * h))
	if noye:
		for t: int in [0, 2, 1, 0, 3, 2]:
			var c: int = l[t]
			e.s.append(Vector3(ou[c].x, _eau[c], ou[c].y))
			e.n.append(Vector3.UP)
			e.p.append(Vector2(_eau[c] - _sol[c], 0))
			e.f.append(_flux[c])


func _mur(f: Formes, a: int, b: int, cote: Vector2, ou: PackedVector2Array, dehors: PackedVector2Array, haut: Callable) -> void:
	var colonne := func(k: int) -> Array[Vector3]:
		var l: Array[Vector3] = []
		var y0 := _sol[k]
		var y1: float = haut.call(k)
		var vers := dehors[k] if dehors[k] != Vector2.ZERO else cote
		for j in RANGS + 1:
			var t := float(j) / RANGS
			var bosse := 0.0 if j == 0 or j == RANGS else sin(t * PI) * 0.9 + _hasard(k, j) * 1.3 - 0.2
			l.append(Vector3(ou[k].x + vers.x * bosse, lerpf(y0, y1, t), ou[k].y + vers.y * bosse))
		return l
	var p: Array[Vector3] = colonne.call(a)
	var q: Array[Vector3] = colonne.call(b)
	var biais := dehors[a] + dehors[b]  # La vraie direction de la paroi, et pas celle de la case : sinon des facettes tournent le dos.
	var vers := Vector3(-biais.x, 0, -biais.y) if biais.length() > 0.1 else Vector3(-cote.x, 0, -cote.y)
	for j in RANGS:
		var c: Color = (teintes.mur as Color).lerp(teintes.voute, float(j) / RANGS * 0.75).darkened(0.1 * (j % 2))
		_face(f, p[j], q[j], q[j + 1], vers, c.darkened(0.1 * _hasard(a, j)))
		_face(f, p[j], q[j + 1], p[j + 1], vers, c.lightened(0.09 * _hasard(b, j)))


func _pose(f: Formes, collision: bool) -> void:
	if f._sommets.is_empty():
		return
	var n := f.noeud(false)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF  # La lumière passe au travers de la voûte, comme dans une maison de poupée.
	add_child(n)
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	var c := CollisionShape3D.new()
	var forme := ConcavePolygonShape3D.new()
	forme.backface_collision = collision
	forme.set_faces(f._sommets)
	c.shape = forme
	corps.add_child(c)
	add_child(corps)


func _nouvelle_eau() -> Dictionary:
	return {"s": PackedVector3Array(), "n": PackedVector3Array(), "p": PackedVector2Array(), "f": PackedVector2Array()}


func _pose_eau(e: Dictionary) -> void:
	if e.s.is_empty():
		return
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = e.s
	a[Mesh.ARRAY_NORMAL] = e.n
	a[Mesh.ARRAY_TEX_UV] = e.p
	a[Mesh.ARRAY_TEX_UV2] = e.f
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	m.surface_set_material(0, Eau.materiau())
	var n := MeshInstance3D.new()
	n.mesh = m
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
