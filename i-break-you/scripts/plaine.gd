class_name Plaine
extends Node3D
## La Grande Plaine, à l'est du hameau : de l'espace pour la planche volante. Une route en
## boucle, des tremplins et des tuyaux à dévaler, puis deux coins pour les pilotes habiles :
## le Bois aux Mille Bosses et les Quenottes.

const X0 := 65.0
const Z0 := 60.0  ## Bord sud ; la grille avance vers le nord.
const PAS := 5.0
const N := 88  ## Cases par côté, soit 440 m.
const X1 := X0 + PAS * N
const Z1 := Z0 - PAS * N
const PASSAGE := -40.0  ## Le col qui relie la plaine au hameau.
const PALE := Color(0.55, 0.82, 0.36)
const GOUDRON := Color(0.52, 0.54, 0.64)
const BOUCLE := [Vector2(125, -45), Vector2(165, 5), Vector2(240, 22), Vector2(330, 2), Vector2(415, 12), Vector2(458, -50),
	Vector2(448, -140), Vector2(460, -230), Vector2(425, -318), Vector2(340, -334), Vector2(270, -300), Vector2(190, -334),
	Vector2(126, -285), Vector2(140, -205), Vector2(118, -120)]
const SENTIER := [Vector2(288, -120), Vector2(318, -108), Vector2(340, -132), Vector2(328, -160), Vector2(350, -182), Vector2(376, -166),
	Vector2(368, -134), Vector2(392, -112), Vector2(414, -134), Vector2(402, -166), Vector2(424, -196)]
const BOIS := Vector2(365, -148)
const BOIS_R := 64.0
const QUENOTTES := Vector2(215, -262)
## x, z, cap en degrés (0 = nord, 90 = ouest), hauteur.
const TREMPLINS := [[205, -95, 0, 2.8], [250, -150, -90, 3.4], [180, -170, 40, 2.8], [285, -215, 90, 3.6], [240, -40, 60, 3.0], [160, -240, -80, 3.0]]
const COUCHE_TUYAUX := 1024  ## À part : la planche s'y cogne, mais n'y voit pas un sol où monter, et passe quand elle glisse dessus.
const PAR_POINT := 5  ## Boulons dorés pour un point d'amélioration.

var monde: Monde
var eau: Eau
var arbres: Array[Dictionary] = []  ## {p, vivant, frole, lot, i, e, nuance}
var rails: Array[PackedVector3Array] = []
var tremplins: Array[Vector3] = []
var boulons: Array[Vector3] = []
var boulons_pris := 0
var defis: Array[Defi] = []
var defi: Defi  ## Défi en cours.
var route_boucle: PackedVector2Array
var sentier: PackedVector2Array
var _cases := {}  ## Arbres rangés par cases de 6 m.
var _lots: Array[MultiMeshInstance3D] = []
var _mm_boulons := MultiMesh.new()
var _rng := RandomNumberGenerator.new()
var _t := 0.0

## Relief et maillages, gardés d'une partie à l'autre : ils ne changent jamais.
static var _h0 := PackedFloat32Array()
static var _mailles: Array[ArrayMesh] = []
static var _collisions: Array[ConcavePolygonShape3D] = []
static var _rubans: Array[ArrayMesh] = []
static var _plate := false  ## Relief fait pour le carton : il reste bas jusqu'aux parois, sans crêtes autour.

const LOTS := 4  ## Le terrain est découpé en 4 x 4 morceaux, refaits un par un quand on creuse.
const BANDE := 26  ## Longueur d'un morceau de route, en pas de 4 m.
static var _refaites := {}  ## Les morceaux que la carte de l'éditeur a changés : rang -> [maillage, collision].
static var _refaites_de := 0
var _plan: Carte
var _peint := {}  ## Point de grille -> rang dans Carte.PEINTURES.
var _lots_neufs := {}
var _h := PackedFloat32Array()  ## Relief d'avant les coups, retouches de l'éditeur comprises.
var _sol := PackedFloat32Array()  ## Relief de cette partie, trous compris.
var _noeuds: Array[MeshInstance3D] = []
var _formes: Array[CollisionShape3D] = []
var _noeuds_route: Array[MeshInstance3D] = []
var _lots_a_refaire: Array[int] = []
var _routes_a_refaire: Array[int] = []


class Defi:
	var nom := ""
	var portes: Array[Transform3D] = []
	var or_ := 0.0
	var argent := 0.0
	var prochaine := 0
	var temps := 0.0
	var depuis := 0.0  ## Temps écoulé depuis la dernière porte.
	var chocs := 0
	var fini := false  ## Récompense déjà touchée.
	var medaille := 0
	var noeuds: Array[Node3D] = []


static func spline(pts: Array, ferme: bool, ecart: float) -> PackedVector2Array:
	var fin := PackedVector2Array()
	var n := pts.size()
	for k in (n if ferme else n - 1):
		var a: Vector2 = pts[(k - 1 + n) % n] if ferme or k > 0 else pts[0]
		var b: Vector2 = pts[k]
		var c: Vector2 = pts[(k + 1) % n]
		var d: Vector2 = pts[(k + 2) % n] if ferme or k + 2 < n else c
		var m := maxi(1, roundi(b.distance_to(c) / ecart))
		for i in m:
			fin.append(b.cubic_interpolate(c, a, d, float(i) / m))
	if not ferme:
		fin.append(pts[-1])
	return fin


func _init() -> void:
	_rng.seed = 512
	route_boucle = spline(BOUCLE, true, 4.0)
	sentier = spline(SENTIER, false, 2.5)
	if _plate != Carton.actif():
		_plate = Carton.actif()
		_h0 = PackedFloat32Array()
		_mailles = []
		_collisions = []
		_rubans = []
		_refaites = {}
	var neuf := _h0.is_empty()
	if neuf:
		_releve()
	_h = _h0
	_sol = _h.duplicate()
	if neuf:
		_mailles.resize(LOTS * LOTS)
		_collisions.resize(LOTS * LOTS)


## Le relief et les couleurs retouchés dans l'éditeur, puis les replats sous ce qu'il a posé ici. À appeler avant _ready.
func prend(plan: Carte) -> void:
	_plan = plan
	_peint = plan.peinture.plaine
	refait()
	for k: int in _peint:
		salit(k)
	_lots_neufs = {}
	for b in _lots_a_refaire:
		_lots_neufs[b] = true
	_lots_a_refaire = []


## Les replats posés par le jeu lui-même, comme Metiers.PLACES : [centre, demi-emprise en mètres].
func _replats() -> Array:
	return _plan.replats_plaine()


func refait() -> void:
	var avant := _h
	_h = _h0.duplicate()
	for k: int in _plan.relief.plaine:
		_h[k] += float(_plan.relief.plaine[k])
	if eau:
		_h = eau.creuse("plaine", _h, X0, Z0, PAS, N + 1, N + 1, N / LOTS)
	_sol = _h
	for r: Array in _replats():
		_aplanit(r[0], r[1])
	_sol = _h.duplicate()
	for k in _h.size():
		if absf(_h[k] - avant[k]) > 0.0005:
			salit(k)


## Un replat sous un bâtiment. La grille est grosse : le plat déborde d'une case.
func _aplanit(centre: Vector2, demi: Vector2) -> void:
	_sol = _h
	var niveau := hauteur(centre.x, centre.y)
	var bord := 16.0
	for j in range(maxi(1, floori((Z0 - centre.y - demi.y - bord) / PAS)), mini(N - 1, ceili((Z0 - centre.y + demi.y + bord) / PAS)) + 1):
		for i in range(maxi(1, floori((centre.x - demi.x - bord - X0) / PAS)), mini(N - 1, ceili((centre.x + demi.x + bord - X0) / PAS)) + 1):
			var d := ((Vector2(X0 + i * PAS, Z0 - j * PAS) - centre).abs() - demi).max(Vector2.ZERO).length()
			var k := j * (N + 1) + i
			_h[k] = lerpf(niveau, _h[k], smoothstep(PAS * 1.5, bord, d))


func salit(k: int) -> void:
	var lot := N / LOTS
	var i := k % (N + 1)
	var j := k / (N + 1)
	for bi in range(maxi(0, i - 3) / lot, mini(LOTS - 1, (i + 2) / lot) + 1):
		for bj in range(maxi(0, j - 3) / lot, mini(LOTS - 1, (j + 2) / lot) + 1):
			if not bj * LOTS + bi in _lots_a_refaire:
				_lots_a_refaire.append(bj * LOTS + bi)


static func point(x: float, z: float) -> int:
	return clampi(roundi((Z0 - z) / PAS), 0, N) * (N + 1) + clampi(roundi((x - X0) / PAS), 0, N)


func peinture(x: float, z: float) -> int:
	return _peint.get(point(x, z), -1)


## Ici, une peinture cache-t-elle l'herbe ? Au même endroit que le bord qu'on voit.
func couvert(x: float, z: float) -> bool:
	return Carte.recouvre(_peint, clampf((x - X0) / PAS, 0, N - 0.001), clampf((Z0 - z) / PAS, 0, N - 0.001), N + 1)


## Le sable et la peinture d'un point de grille, pour Formes.nappe3. Ce que Po peint passe par-dessus le sable.
func _nappe(k: int) -> Array:
	var p := Carte.couvert(_peint, k, N + 1) if not _peint.is_empty() else Color(0, 0, 0, 0)
	var s := eau.sable("plaine", k, _sol[k]) if eau else Vector2.ZERO
	return [Vector2(minf(s.x, 0.4), s.y) if _peint.has(k) else s, p]


## Dans l'éditeur, le temps est arrêté : c'est lui qui redessine. Renvoie ce qu'il reste à faire.
func redessine(combien: int, routes := false) -> int:
	for n in combien:
		if _lots_a_refaire.is_empty():
			break
		var m: Array[ArrayMesh] = []
		var c: Array[ConcavePolygonShape3D] = []
		var b: int = _lots_a_refaire.pop_front()
		_maille_lot(b, m, c)
		_noeuds[b].mesh = m[0]
	if routes:
		for k in _nb_rubans():
			_noeuds_route[k].mesh = _maille_ruban(k)
	return _lots_a_refaire.size()


func dedans(x: float) -> bool:
	return x >= X0


## Relief : collines douces, crêtes tout autour, et une route posée en travers sans dévers.
func _releve() -> void:
	var bruit := FastNoiseLite.new()
	bruit.seed = 9
	bruit.frequency = 0.0085
	var fin := FastNoiseLite.new()
	fin.seed = 3
	fin.frequency = 0.05
	var brut := func(x: float, z: float) -> float:
		var h := 6.5 + 7.5 * bruit.get_noise_2d(x, z) * 1.5
		# Le col, plat, et la crête qui sépare la plaine du reste.
		var col := smoothstep(9.0, 26.0, absf(z - PASSAGE))
		var entree := clampf((x - X0) / 42.0, 0.0, 1.0)
		h = lerpf(0.0, h, smoothstep(0.35, 1.0, entree))
		h += 24.0 * sin(PI * entree) * (0.75 + 0.5 * fin.get_noise_2d(x, z)) * col
		var bord := minf(X1 - x, minf(Z0 - z, z - Z1))
		if not _plate:
			h += pow(clampf((42.0 - bord) / 42.0, 0.0, 1.0), 1.6) * 44.0 * (0.85 + 0.5 * fin.get_noise_2d(x, z))
		return maxf(h, 0.0)
	_h0.resize((N + 1) * (N + 1))
	for j in N + 1:
		for i in N + 1:
			_h0[j * (N + 1) + i] = brut.call(X0 + i * PAS, Z0 - j * PAS)
	var proche := PackedFloat32Array()
	proche.resize(_h0.size())
	proche.fill(99.0)
	var niveau := _h0.duplicate()
	for ferme: bool in [true, false]:
		var pts := route_boucle if ferme else _acces()
		var hs := PackedFloat32Array()
		for p in pts:
			hs.append(brut.call(p.x, p.y))
		var n := pts.size()
		for k in n:
			var s := 0.0
			for d in range(-7, 8):
				s += hs[posmod(k + d, n) if ferme else clampi(k + d, 0, n - 1)]
			s /= 15.0
			var ci := roundi((pts[k].x - X0) / PAS)
			var cj := roundi((Z0 - pts[k].y) / PAS)
			for j in range(maxi(0, cj - 5), mini(N, cj + 5) + 1):
				for i in range(maxi(0, ci - 5), mini(N, ci + 5) + 1):
					var d := pts[k].distance_to(Vector2(X0 + i * PAS, Z0 - j * PAS))
					var q := j * (N + 1) + i
					if d < proche[q]:
						proche[q] = d
						niveau[q] = s
	for q in _h0.size():
		_h0[q] = lerpf(niveau[q], _h0[q], smoothstep(9.0, 23.0, proche[q]))
	for d: Array in TREMPLINS:  # Un replat sous chaque tremplin, sinon la colline le mange.
		var pied := Vector2(d[0], d[1])
		var cap := Vector2(-sin(deg_to_rad(d[2])), -cos(deg_to_rad(d[2])))
		var niv: float = brut.call(pied.x, pied.y)
		var ci := roundi((pied.x - X0) / PAS)
		var cj := roundi((Z0 - pied.y) / PAS)
		for j in range(maxi(0, cj - 9), mini(N, cj + 9) + 1):
			for i in range(maxi(0, ci - 9), mini(N, ci + 9) + 1):
				var q := Vector2(X0 + i * PAS, Z0 - j * PAS)
				var e := q.distance_to(Geometry2D.get_closest_point_to_segment(q, pied - cap * 6.0, pied + cap * 16.0))
				var k := j * (N + 1) + i
				_h0[k] = lerpf(niv, _h0[k], smoothstep(8.0, 24.0, e))
	for c in Camps.LIEUX:  # Les camps de NORMA sont posés à plat.
		var niv: float = brut.call(c.centre.x, c.centre.y)
		var plat: float = c.rayon + Camps.PLAT
		for j in N + 1:
			for i in N + 1:
				var e: float = c.centre.distance_to(Vector2(X0 + i * PAS, Z0 - j * PAS))
				if e < plat + 16.0:
					_h0[j * (N + 1) + i] = lerpf(niv, _h0[j * (N + 1) + i], smoothstep(plat + 3.0, plat + 16.0, e))
	for j in N + 1:  # Raccord exact avec le sol du hameau.
		_h0[j * (N + 1)] = 0.0


func _acces() -> PackedVector2Array:
	return spline([Vector2(X0, PASSAGE), Vector2(90, PASSAGE), Vector2(118, -44), Vector2(128, -52)], false, 4.0)


func hauteur(x: float, z: float) -> float:
	var i := clampf((x - X0) / PAS, 0, N - 0.001)
	var j := clampf((Z0 - z) / PAS, 0, N - 0.001)
	var u := i - floorf(i)
	var v := j - floorf(j)
	var k := int(j) * (N + 1) + int(i)
	var a := _sol[k]
	var c := _sol[k + N + 2]
	if u > v:
		var b := _sol[k + 1]
		return a + (b - a) * u + (c - b) * v
	var e := _sol[k + N + 1]
	return a + (e - a) * v + (c - e) * u


func relief() -> PackedFloat32Array:
	return _sol


## De combien le sol a été creusé à cet endroit.
func trou(x: float, z: float) -> float:
	var i := clampi(roundi((x - X0) / PAS), 0, N)
	var j := clampi(roundi((Z0 - z) / PAS), 0, N)
	return _h[j * (N + 1) + i] - _sol[j * (N + 1) + i]


## Même principe que Sol.creuse, sur une grille plus grosse : les cratères ont de grandes facettes.
func creuse(x: float, z: float, rayon: float, profondeur: float) -> void:
	if x + rayon < X0 + 6.0:
		return
	var large := maxf(rayon, 6.0) * 1.3
	var touche := false
	for j in range(maxi(1, ceili((Z0 - z - large) / PAS)), mini(N - 1, floori((Z0 - z + large) / PAS)) + 1):
		for i in range(maxi(2, ceili((x - large - X0) / PAS)), mini(N - 1, floori((x + large - X0) / PAS)) + 1):
			var t := Vector2(X0 + i * PAS, Z0 - j * PAS).distance_to(Vector2(x, z)) / maxf(rayon, 6.0)
			var k := j * (N + 1) + i
			var bosse := 0.5 + 0.5 * sin(i * 2.3 + j * 3.7)
			var h := _sol[k]
			if t < 1.0:
				h = minf(h, _h[k] - profondeur * (1.0 - t * t) * (0.85 + 0.3 * bosse))
			elif t < 1.3 and h >= _h[k]:
				h = maxf(h, _h[k] + 0.9 * bosse)
			if h == _sol[k]:
				continue
			_sol[k] = h
			touche = true
			for bi: int in [(i - 1) / (N / LOTS), mini(i, N - 1) / (N / LOTS)]:
				for bj: int in [(j - 1) / (N / LOTS), mini(j, N - 1) / (N / LOTS)]:
					if not bj * LOTS + bi in _lots_a_refaire:
						_lots_a_refaire.append(bj * LOTS + bi)
	if not touche:
		return
	if eau:
		eau.refait_vers("plaine", x, z, large + PAS)
	for k in route_boucle.size():
		if route_boucle[k].distance_squared_to(Vector2(x, z)) < (large + 12.0) * (large + 12.0) and not k / BANDE + 1 in _routes_a_refaire:
			_routes_a_refaire.append(k / BANDE + 1)
	if x < 150.0 and not 0 in _routes_a_refaire:
		_routes_a_refaire.append(0)


## Un seul morceau par pas : le sol s'ouvre sans figer le jeu.
func _physics_process(_dt: float) -> void:
	if not _lots_a_refaire.is_empty():
		var b: int = _lots_a_refaire.pop_front()
		var m: Array[ArrayMesh] = []
		var c: Array[ConcavePolygonShape3D] = []
		_maille_lot(b, m, c)
		_noeuds[b].mesh = m[0]
		_formes[b].shape = c[0]
		if _lots_a_refaire.is_empty() and monde.armee:
			monde.armee.refait_relief()
	elif not _routes_a_refaire.is_empty():
		var k: int = _routes_a_refaire.pop_front()
		_noeuds_route[k].mesh = _maille_ruban(k)


func normale(x: float, z: float) -> Vector3:
	return Vector3(hauteur(x - 1, z) - hauteur(x + 1, z), 2.0, hauteur(x, z - 1) - hauteur(x, z + 1)).normalized()


func couleur(x: float, y: float, z: float) -> Color:
	if not _peint.is_empty():
		var n := peinture(x, z)
		if n >= 0 and Carte.PEINTURES[n].c.a > 0.5:
			return Carte.PEINTURES[n].c
	var c := PALE
	var d := Vector2(x, z).distance_to(BOIS)
	if d < BOIS_R + 6.0:
		c = c.lerp(Color(0.34, 0.66, 0.36), smoothstep(BOIS_R + 6.0, BOIS_R - 4.0, d))
	var s := smoothstep(47.0, 37.0, Vector2(x, z).distance_to(QUENOTTES))
	c = c.lerp(Color(0.97, 0.8, 0.5, 0.0), s)
	return Monde.teinte_relief(c, y - 11.0, 8.0, 21.0)


func _normale(i: int, j: int) -> Vector3:
	var g := func(u: int, v: int) -> float: return _sol[clampi(v, 0, N) * (N + 1) + clampi(u, 0, N)]
	return Vector3(g.call(i - 1, j) - g.call(i + 1, j), PAS * 2.0, g.call(i, j + 1) - g.call(i, j - 1)).normalized()


func _maille_lot(b: int, mailles: Array[ArrayMesh], collisions: Array[ConcavePolygonShape3D]) -> void:
	var points := PackedVector3Array()
	var lot := N / LOTS
	var bi := b % LOTS
	var bj := b / LOTS
	var f := Formes.new()
	for j in range(bj * lot, (bj + 1) * lot):
		for i in range(bi * lot, (bi + 1) * lot):
			var k := j * (N + 1) + i
			var x := X0 + i * PAS
			var z := Z0 - j * PAS
			var a := Vector3(x, _sol[k], z)
			var q := Vector3(x + PAS, _sol[k + 1], z)
			var c := Vector3(x + PAS, _sol[k + N + 2], z - PAS)
			var e := Vector3(x, _sol[k + N + 1], z - PAS)
			var coul := Sol.TERRE
			var fond := maxf(maxf(_h[k] - _sol[k], _h[k + 1] - _sol[k + 1]), maxf(_h[k + N + 2] - _sol[k + N + 2], _h[k + N + 1] - _sol[k + N + 1]))
			if fond > 3.0:
				coul = Sol.ROCHE
			if fond > 0.25:  # Les cratères gardent leurs facettes.
				f.triangle(a, e, c, Color(coul, 0.0))
				f.triangle(a, c, q, Color(coul.darkened(0.06), 0.0))
			else:
				var na := _normale(i, j)
				var nc := _normale(i + 1, j + 1)
				var ca := couleur(a.x, a.y, a.z)
				var cc := couleur(c.x, c.y, c.z)
				if _peint.is_empty() and (eau == null or eau.vide()):
					f.lisse3([a, e, c], [na, _normale(i, j + 1), nc], [ca, couleur(e.x, e.y, e.z), cc])
					f.lisse3([a, c, q], [na, nc, _normale(i + 1, j)], [ca, cc, couleur(q.x, q.y, q.z)])
				else:
					var va := _nappe(k)
					var vq := _nappe(k + 1)
					var vc := _nappe(k + N + 2)
					var ve := _nappe(k + N + 1)
					f.nappe3([a, e, c], [na, _normale(i, j + 1), nc], [ca, couleur(e.x, e.y, e.z), cc], [va[0], ve[0], vc[0]], [va[1], ve[1], vc[1]])
					f.nappe3([a, c, q], [na, nc, _normale(i + 1, j)], [ca, cc, couleur(q.x, q.y, q.z)], [va[0], vc[0], vq[0]], [va[1], vc[1], vq[1]])
			points.append_array(PackedVector3Array([a, e, c, a, c, q]))
	mailles.append(f.maillage(false))
	mailles[-1].surface_set_material(0, Formes.materiau_sol())
	var s := ConcavePolygonShape3D.new()
	s.backface_collision = true
	s.set_faces(points)
	collisions.append(s)


## Morceau 0 : la route du hameau ; les suivants : la boucle.
func _nb_rubans() -> int:
	return 1 + ceili(float(route_boucle.size()) / BANDE)


func _maille_ruban(k: int) -> ArrayMesh:
	var r := Formes.new()
	if k == 0:
		var a := _acces()
		_pose_ruban(r, a, false, 3.6, 0, a.size() - 1)
	else:
		_pose_ruban(r, route_boucle, true, 5.5, (k - 1) * BANDE, mini(k * BANDE, route_boucle.size()))
	r.triangle(Vector3.ZERO, Vector3.ZERO, Vector3.ZERO, Color.BLACK)  # Jamais vide, même toute arrachée.
	return r.maillage(false)


func _pose_ruban(f: Formes, pts: PackedVector2Array, ferme: bool, demi: float, de: int, a_: int) -> void:
	var n := pts.size()
	var bande := func(k0: int, larg0: float, larg1: float, y: float, coul: Color) -> void:
		for moitie in 2:  # Deux morceaux par pas, pour épouser les facettes du terrain.
			var p := []
			for m: float in [moitie * 0.5, moitie * 0.5 + 0.5]:
				var i := k0
				var a := pts[i % n]
				var b := pts[(i + 1) % n]
				var t0 := (b - pts[posmod(i - 1, n) if ferme else maxi(i - 1, 0)]).normalized()
				var t1 := (pts[(i + 2) % n if ferme else mini(i + 2, n - 1)] - a).normalized()
				var c := a.lerp(b, m)
				var t := t0.lerp(t1, m).normalized()
				var cote := Vector2(-t.y, t.x)
				for l: float in [larg0, larg1]:
					var q := c + cote * l
					p.append(Vector3(q.x, hauteur(q.x, q.y) + y, q.y))
			f.triangle(p[0], p[2], p[3], coul)
			f.triangle(p[0], p[3], p[1], coul)
	for k in range(de, a_):
		if trou(pts[k].x, pts[k].y) > 0.4 or trou(pts[(k + 1) % n].x, pts[(k + 1) % n].y) > 0.4:
			continue  # Cette partie de la route est partie avec le sol.
		if not _peint.is_empty() and peinture(pts[k].x, pts[k].y) >= 0:
			continue  # Repeinte dans l'éditeur.
		var c := GOUDRON.lightened(0.03 * (k % 3))
		for s in 4:
			bande.call(k, -demi + demi * 0.5 * s, -demi + demi * 0.5 * (s + 1), 0.1, c)
		if k % 3 == 0:
			bande.call(k, -0.18, 0.18, 0.15, Color(0.96, 0.9, 0.7))
		if ferme:
			for s: float in [-1.0, 1.0]:
				bande.call(k, s * demi - 0.16, s * demi + 0.16, 0.14, Color(0.93, 0.93, 0.9) if k % 2 else Color(0.88, 0.3, 0.26))


func _ready() -> void:
	var corps := _corps()
	var de := 0 if _plan == null or _plan.vide() else _plan.en_texte().hash()
	if de != _refaites_de or Carte.edition:
		_refaites = {}
		_refaites_de = de
	for b in LOTS * LOTS:
		if _lots_neufs.has(b) and not _refaites.has(b):
			var m: Array[ArrayMesh] = []
			var s: Array[ConcavePolygonShape3D] = []
			_maille_lot(b, m, s)
			_refaites[b] = [m[0], s[0]]
		elif not _lots_neufs.has(b) and _mailles[b] == null:
			var m: Array[ArrayMesh] = []
			var s: Array[ConcavePolygonShape3D] = []
			_maille_lot(b, m, s)
			_mailles[b] = m[0]
			_collisions[b] = s[0]
		_noeuds.append(_pose(_refaites[b][0] if _refaites.has(b) else _mailles[b]))
		var c := CollisionShape3D.new()
		c.shape = _refaites[b][1] if _refaites.has(b) else _collisions[b]
		corps.add_child(c)
		_formes.append(c)
	if not _refaites.is_empty() and not _refaites.has("rubans"):
		_refaites.rubans = range(_nb_rubans()).map(func(k: int) -> ArrayMesh: return _maille_ruban(k))
	if _refaites.is_empty() and _rubans.is_empty():
		for k in _nb_rubans():
			_rubans.append(_maille_ruban(k))
	for m: ArrayMesh in _refaites.get("rubans", _rubans):
		_noeuds_route.append(_pose(m))
	_tremplins()
	_rails()
	_quenottes()
	_foret()
	_boulons()
	_defis()


func _pose(m: Mesh, ombre := false) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = m
	if not ombre:
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	return n


func _corps() -> StaticBody3D:
	var b := StaticBody3D.new()
	b.collision_layer = 1
	b.collision_mask = 0
	add_child(b)
	return b


func _tremplins() -> void:
	var f := Formes.new()
	var corps := _corps()
	for d: Array in TREMPLINS:
		var base := Transform3D(Basis(Vector3.UP, deg_to_rad(d[2])), Vector3(d[0], hauteur(d[0], d[1]) - 0.15, d[1]))
		var h: float = d[3]
		var l := 3.6
		var lg := 9.5
		var p := PackedVector3Array()
		for v: Vector3 in [Vector3(-l, -3, 0), Vector3(l, -3, 0), Vector3(-l, 0, 0), Vector3(l, 0, 0), Vector3(-l, -3, -lg), Vector3(l, -3, -lg), Vector3(-l, h, -lg), Vector3(l, h, -lg)]:
			p.append(base * v)
		var bois := Color(0.72, 0.5, 0.32)
		for t: Array in [[4, 6, 2], [4, 2, 0], [1, 3, 7], [1, 7, 5], [5, 7, 6], [5, 6, 4]]:
			f.triangle(p[t[0]], p[t[1]], p[t[2]], bois)
		for k in 6:  # Bandes jaunes et noires.
			var a0 := p[2].lerp(p[6], k / 6.0)
			var b0 := p[3].lerp(p[7], k / 6.0)
			var a1 := p[2].lerp(p[6], (k + 1) / 6.0)
			var b1 := p[3].lerp(p[7], (k + 1) / 6.0)
			var c := Color(1.0, 0.78, 0.18) if k % 2 else Color(0.2, 0.18, 0.26)
			f.triangle(a0, a1, b1, c)
			f.triangle(a0, b1, b0, c)
		var s := ConvexPolygonShape3D.new()
		s.points = p
		var forme := CollisionShape3D.new()
		forme.shape = s
		corps.add_child(forme)
		tremplins.append(base.origin)
		for k in 3:
			boulons.append(base * Vector3(0, h + 3.0 + [0.0, 1.0, 0.6][k], -lg - 5.0 - k * 5.0))
	_pose(f.maillage(), true)


func _rails() -> void:
	var f := Formes.new()
	var corps := _corps()
	corps.collision_layer = COUCHE_TUYAUX
	for d: Array in [
		[[Vector2(178, -62), Vector2(225, -72), Vector2(275, -60), Vector2(310, -48)], 1.5],
		[[Vector2(160, -140), Vector2(200, -132), Vector2(228, -170), Vector2(262, -186)], 1.5],
		[[Vector2(178, -232), Vector2(205, -250), Vector2(232, -272), Vector2(262, -272)], 3.2]]:
		var pts := spline(d[0], false, 5.0)
		var l := PackedVector3Array()
		for k in pts.size():
			var s := 0.0
			for e in range(-2, 3):
				var q := pts[clampi(k + e, 0, pts.size() - 1)]
				s += _dessus(q.x, q.y) / 5.0
			l.append(Vector3(pts[k].x, maxf(s, _dessus(pts[k].x, pts[k].y)) + d[1], pts[k].y))
		rails.append(l)
		for k in l.size() - 1:
			var v := l[k + 1] - l[k]
			var b := Basis.looking_at(v, Vector3.UP) * Basis(Vector3.RIGHT, PI / 2)
			f.ajoute(_tuyau(v.length() + 0.1), Transform3D(b, (l[k] + l[k + 1]) * 0.5 - Vector3.UP * 0.18), Color(0.92, 0.3, 0.26) if k % 2 else Color(0.95, 0.92, 0.86))
			var tube := CapsuleShape3D.new()  # Des bouts ronds : pas d'arête entre deux morceaux.
			tube.radius = 0.2
			tube.height = v.length() + 0.4
			_solide(corps, tube, Transform3D(b.orthonormalized(), (l[k] + l[k + 1]) * 0.5 - Vector3.UP * 0.18))
			if k % 2 == 0:
				var sol := hauteur(l[k].x, l[k].z) - 0.5
				f.cylindre(0.09, 0.09, l[k].y - sol, Vector3(l[k].x, (l[k].y + sol) * 0.5 - 0.2, l[k].z), Color(0.35, 0.37, 0.45), Vector3.ZERO, 5)
				var pied := CylinderShape3D.new()
				pied.radius = 0.12
				pied.height = l[k].y - sol
				_solide(corps, pied, Transform3D(Basis.IDENTITY, Vector3(l[k].x, (l[k].y + sol) * 0.5 - 0.2, l[k].z)))
		for k in 3:
			boulons.append(l[l.size() * (k + 1) / 4] + Vector3.UP * 1.0)
	_pose(f.maillage(), true)


func _solide(corps: StaticBody3D, forme: Shape3D, ou: Transform3D) -> void:
	var c := CollisionShape3D.new()
	c.shape = forme
	c.transform = ou
	corps.add_child(c)


func _dessus(x: float, z: float) -> float:
	return eau.dessus(x, z) if eau else hauteur(x, z)


func _tuyau(l: float) -> CylinderMesh:
	var m := CylinderMesh.new()
	m.bottom_radius = 0.2
	m.top_radius = 0.2
	m.height = l
	m.radial_segments = 7
	m.rings = 0
	return m


## Des dents de pierre plantées de travers : elles, elles ne cassent pas.
func _quenottes() -> void:
	var f := Formes.new()
	var corps := _corps()
	for k in 30:
		var a := k * 2.399963
		var p := QUENOTTES + Vector2(cos(a), sin(a)) * 6.8 * sqrt(k + 0.6)
		var r := _rng.randf_range(1.2, 2.1)
		var h := _rng.randf_range(5.0, 11.0)
		var libre := true
		for q in rails[2]:
			if Vector2(q.x, q.z).distance_to(p) < r + 2.4:
				libre = false
		for d in route_boucle:
			if d.distance_to(p) < 12.0:
				libre = false
		if not libre or not _hors_livraisons(p, r + 1.9):
			continue
		var pos := Vector3(p.x, hauteur(p.x, p.y) + h * 0.5 - 0.8, p.y)
		var rot := Vector3(_rng.randf_range(-0.12, 0.12), _rng.randf() * TAU, _rng.randf_range(-0.12, 0.12))
		f.cylindre(r, r * 0.45, h, pos, Color(0.86, 0.8, 0.68).darkened(_rng.randf() * 0.12), rot, 6)
		var s := CylinderShape3D.new()
		s.radius = r * 0.9
		s.height = h
		var c := CollisionShape3D.new()
		c.shape = s
		c.transform = Transform3D(Basis.from_euler(rot), pos)
		corps.add_child(c)
	for k in 4:
		var p := QUENOTTES + Vector2(1, 0).rotated(k * TAU / 4 + 0.6) * 17.0
		boulons.append(Vector3(p.x, hauteur(p.x, p.y) + 1.4, p.y))
	_pose(f.maillage(), true)


func _loin(p: Vector2, pts: PackedVector2Array, d: float) -> bool:
	for q in pts:
		if q.distance_squared_to(p) < d * d:
			return false
	return true


## Les tracés des livraisons, avec un peu de place autour des arrivées.
func _hors_livraisons(p: Vector2, marge: float) -> bool:
	for t in Livraisons.traces():
		if not _loin(p, t, marge):
			return false
	for c: Dictionary in Livraisons.CATALOGUE:
		if p.distance_to(c.chez) < 9.5 or p.distance_to(c.route[-1]) < 6.5:
			return false
	return p.distance_to(Livraisons.COMPTOIR) > 7.0


func _foret() -> void:
	var places: Array[Vector2] = []
	var pas := 5.6
	var n := int(BOIS_R / pas)
	for i in range(-n, n + 1):
		for j in range(-n, n + 1):
			var p := BOIS + Vector2(i, j) * pas + Vector2(_rng.randf_range(-1.6, 1.6), _rng.randf_range(-1.6, 1.6))
			if p.distance_to(BOIS) < BOIS_R and _loin(p, sentier, 2.7) and _loin(p, route_boucle, 9.0) and _hors_livraisons(p, 3.4):
				places.append(p)
	for k in 90:  # Quelques arbres isolés, loin des lignes de conduite.
		var p := Vector2(_rng.randf_range(X0 + 48, X1 - 30), _rng.randf_range(Z1 + 30, Z0 - 28))
		if p.distance_to(BOIS) > BOIS_R + 8 and p.distance_to(QUENOTTES) > 46 and _loin(p, route_boucle, 12.0) and _loin(p, _acces(), 10.0) and _libre(p) and _hors_livraisons(p, 4.0) and not Camps.dedans(p, 14.0):
			places.append(p)
	var par_lot: Array = []
	for k in 10:
		par_lot.append([])
	var batis := _plan.replats_plaine() if _plan else []
	for p in places:
		var secteur := 4
		if p.distance_to(BOIS) < BOIS_R:
			secteur = (1 if p.x > BOIS.x else 0) + (2 if p.y > BOIS.y else 0)
		var espece := 1 if _rng.randf() < 0.28 else 0
		par_lot[secteur * 2 + espece].append(p)
	for l in 10:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true  # Sans couleur d'instance, le rendu Compatibility les peint en noir.
		mm.mesh = Modeles.de_foret("arbre" if l % 2 else "sapin")
		mm.instance_count = par_lot[l].size()
		var noeud := MultiMeshInstance3D.new()
		noeud.multimesh = mm
		add_child(noeud)
		_lots.append(noeud)
		for i in par_lot[l].size():
			var p: Vector2 = par_lot[l][i]
			var cle := Carte.cle("foret", p.x, p.y)
			var origine := p
			if _plan and _plan.bouge.has(cle):
				p = Vector2(_plan.bouge[cle][0], _plan.bouge[cle][1])
			var pos := Vector3(p.x, hauteur(p.x, p.y) - 0.1, p.y)
			var e := _rng.randf_range(1.15, 1.75)
			var nuances: Array = Modeles.NUANCES["arbre" if l % 2 else "sapin"]
			var nuance: Color = nuances[(arbres.size() * 7 + i) % 5 % nuances.size()]
			mm.set_instance_color(i, nuance)
			mm.set_instance_transform(i, Transform3D(Basis(Vector3.UP, _rng.randf() * TAU).scaled(Vector3.ONE * e), pos))
			var c := Vector2i((p / 6.0).floor())
			if not _cases.has(c):
				_cases[c] = PackedInt32Array()
			_cases[c].append(arbres.size())
			arbres.append({"p": pos, "vivant": true, "frole": 0.0, "lot": l, "i": i, "e": e, "nuance": nuance, "cle": cle, "origine": origine})
			if not Carte.edition and (eau and eau.mouille(p.x, p.y) or _plan and _plan.enleve.has(cle) or batis.any(func(r: Array) -> bool: return ((p - r[0]).abs() - r[1] - Vector2.ONE * 1.5).max(Vector2.ZERO) == Vector2.ZERO)):
				coupe(arbres.size() - 1)
	if _plan and not Carte.edition:
		_plante_ajouts()
	for k in 12:
		var p := sentier[(k + 1) * (sentier.size() - 1) / 13]
		boulons.append(Vector3(p.x, hauteur(p.x, p.y) + 1.3, p.y))


## Retiré avant même le début : ni vu, ni cogné.
func coupe(k: int) -> void:
	arbres[k].vivant = false
	_lots[arbres[k].lot].multimesh.set_instance_transform(arbres[k].i, Transform3D(Basis.from_scale(Vector3.ONE * 0.001), arbres[k].p))


## Les arbres plantés dans l'éditeur rejoignent la forêt : il peut y en avoir des centaines.
func _plante_ajouts() -> void:
	for espece: String in ["sapin", "arbre"]:
		var l := _plan.ajoute.filter(func(a: Dictionary) -> bool: return a.genre == "objet" and a.quoi == espece and Carte.dans_plaine(a.x))
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = Modeles.de_foret(espece)
		mm.instance_count = l.size()
		var lot := _lots.size()
		for i in l.size():
			var a: Dictionary = l[i]
			var pos := Vector3(a.x, hauteur(a.x, a.z) - 0.1, a.z)
			var e: float = a.get("e", 1.4)
			var nuance: Color = Modeles.NUANCES[espece][a.id % Modeles.NUANCES[espece].size()]
			mm.set_instance_color(i, nuance)
			mm.set_instance_transform(i, Transform3D(Basis(Vector3.UP, a.rot).scaled(Vector3.ONE * e), pos))
			var c := Vector2i((Vector2(a.x, a.z) / 6.0).floor())
			if not _cases.has(c):
				_cases[c] = PackedInt32Array()
			_cases[c].append(arbres.size())
			arbres.append({"p": pos, "vivant": true, "frole": 0.0, "lot": lot, "i": i, "e": e, "nuance": nuance, "cle": ""})
		var noeud := MultiMeshInstance3D.new()
		noeud.multimesh = mm
		add_child(noeud)
		_lots.append(noeud)


## Ni tremplin, ni tuyau, ni piste d'élan à cet endroit.
func _libre(p: Vector2) -> bool:
	for t in tremplins:
		if Vector2(t.x, t.z).distance_to(p) < 30.0:
			return false
	for l in rails:
		for q in l:
			if Vector2(q.x, q.z).distance_to(p) < 9.0:
				return false
	return true


func arbres_pres(p: Vector3, r: float) -> PackedInt32Array:
	var fin := PackedInt32Array()
	var a := Vector2i(((Vector2(p.x, p.z) - Vector2.ONE * r) / 6.0).floor())
	var b := Vector2i(((Vector2(p.x, p.z) + Vector2.ONE * r) / 6.0).floor())
	for i in range(a.x, b.x + 1):
		for j in range(a.y, b.y + 1):
			for k: int in _cases.get(Vector2i(i, j), PackedInt32Array()):
				var t: Vector3 = arbres[k].p
				if arbres[k].vivant and Vector2(t.x - p.x, t.z - p.z).length_squared() < r * r and p.y < t.y + 5.0:
					fin.append(k)
	return fin


## L'arbre quitte la forêt en entier, avec ses racines et sa dignité.
func deracine(k: int, impulsion: Vector3) -> void:
	var a := arbres[k]
	a.vivant = false
	_lots[a.lot].multimesh.set_instance_transform(a.i, Transform3D(Basis.from_scale(Vector3.ONE * 0.001), a.p))
	var o := Objet.cree("arbre" if a.lot % 2 else "sapin", a.nuance)
	o.position = a.p + Vector3.UP * 0.2
	monde.add_child(o)
	o.pv = 0.0
	o.encaisse(1.0, impulsion, monde)


func frappe(centre: Vector3, rayon: float, impulsion: Vector3) -> int:
	if not dedans(centre.x + rayon):
		return 0
	var n := 0
	for k in arbres_pres(centre - Vector3.UP * rayon, rayon + 0.6):
		if n < 25:  # Au-delà, les autres tomberont au coup suivant.
			deracine(k, impulsion if impulsion.length() > 1.0 else (arbres[k].p - centre).normalized() * 8.0)
		n += 1
	return n


# --- Boulons dorés -------------------------------------------------------------

func _boulons() -> void:
	_mm_boulons.transform_format = MultiMesh.TRANSFORM_3D
	_mm_boulons.use_colors = true
	_mm_boulons.mesh = Formes.new() \
		.cylindre(0.42, 0.42, 0.3, Vector3(0, 0.3, 0), Color(1.0, 0.78, 0.15), Vector3.ZERO, 6) \
		.cylindre(0.2, 0.2, 0.75, Vector3(0, -0.2, 0), Color(1.0, 0.88, 0.45), Vector3.ZERO, 7).maillage()
	_mm_boulons.instance_count = boulons.size()
	for k in boulons.size():
		_mm_boulons.set_instance_color(k, Color.WHITE)
	var n := MultiMeshInstance3D.new()
	n.multimesh = _mm_boulons
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(X0, 0, Z1), Vector3(X1 - X0, 60, Z0 - Z1))
	add_child(n)


func _process(dt: float) -> void:
	var h := monde.heros
	if h.position.x < X0 - 60.0:
		visible = monde.camera.position.x > -40.0
		return
	visible = true
	_t += dt
	var b := Basis.from_euler(Vector3(0.35, _t * 2.6, 0))
	for k in boulons.size():
		if boulons[k].y < -50.0:
			continue
		if h.planche.active and boulons[k].distance_to(h.position + Vector3.UP * 0.9) < 2.6:
			monde.destruction.texte(boulons[k], "+1", Color(1, 0.85, 0.2), 0.8)
			boulons[k].y = -99.0
			boulons_pris += 1
			Jeu.son("ting", 0.0, 1.0 + 0.08 * (boulons_pris % PAR_POINT))
			h.planche.turbo = minf(1.0, h.planche.turbo + 0.1)
			if boulons_pris % PAR_POINT == 0:
				h.planche.gagne_points(1)
		_mm_boulons.set_instance_transform(k, Transform3D(b, boulons[k] + Vector3.UP * 0.15 * sin(_t * 3.0 + k)))


# --- Défis ---------------------------------------------------------------------

func _defis() -> void:
	var tour := Defi.new()
	tour.nom = "TOUR DE LA PLAINE"
	tour.or_ = 55.0
	tour.argent = 72.0
	var n := route_boucle.size()
	for k in 13:
		var i := (k * n / 12 + 8) % n
		tour.portes.append(_porte(route_boucle[i], route_boucle[(i + 1) % n]))
	var bois := Defi.new()
	bois.nom = "BOIS AUX MILLE BOSSES"
	bois.or_ = 20.0
	bois.argent = 30.0
	for k in 11:
		var i := k * (sentier.size() - 2) / 10
		bois.portes.append(_porte(sentier[i], sentier[i + 1]))
	defis = [tour, bois]
	for d in defis:
		for k in d.portes.size():
			var larg := 6.2 if d == tour else 2.5
			var f := Formes.new()
			var coul := Color(1.0, 0.78, 0.18) if k == 0 else (Color(0.95, 0.35, 0.3) if k == d.portes.size() - 1 else Color(0.35, 0.75, 0.95))
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.2, 0.14, 5.6, Vector3(s * larg, 2.3, 0), Color(0.95, 0.93, 0.88), Vector3.ZERO, 6)
				f.boite(Vector3(0.55, 0.55, 0.55), Vector3(s * larg, 5.2, 0), coul, Vector3(0.6, 0.6, 0))
			f.boite(Vector3(larg * 2, 0.7, 0.12), Vector3(0, 4.7, 0), coul)
			var noeud := _pose(f.maillage())
			noeud.transform = d.portes[k]
			noeud.visible = k == 0
			d.noeuds.append(noeud)
			if k == 0:
				for s: float in [-1.0, 1.0]:
					var l := Label3D.new()
					l.text = "DÉFI : " + d.nom
					l.font = load("res://polices/Bangers.ttf")
					l.font_size = 72
					l.pixel_size = 0.0098 if d == tour else 0.0056
					l.outline_size = 0
					l.modulate = Color(0.12, 0.08, 0.2)
					l.position = Vector3(0, 4.7, 0.08 * s)
					l.rotation.y = 0.0 if s > 0.0 else PI
					noeud.add_child(l)


func _porte(p: Vector2, suite: Vector2) -> Transform3D:
	var d := (suite - p).normalized()
	return Transform3D(Basis.looking_at(Vector3(d.x, 0, d.y)), Vector3(p.x, hauteur(p.x, p.y), p.y))


## Prochaine porte à passer, pour la flèche de l'écran.
func vise() -> Vector3:
	return defi.portes[defi.prochaine].origin + Vector3.UP * 3.0


func _franchit(d: Defi, k: int, avant: Vector3, apres: Vector3) -> bool:
	var t := d.portes[k].affine_inverse()
	var a := t * avant
	var b := t * apres
	if a.z < 0.0 or b.z >= 0.0:
		return false
	return absf(b.x) < (7.4 if d == defis[0] else 3.6) and b.y > -3.0 and b.y < 12.0


## Appelé par la planche à chaque pas, avec le trajet qu'elle vient de faire.
func suit_defis(avant: Vector3, apres: Vector3, dt: float) -> void:
	if monde == null:  # Une autre carte que la grande : la plaine n'y est pas.
		return
	if defi == null:
		if monde.livraisons.active >= 0:
			return
		for d in defis:
			if _franchit(d, 0, avant, apres):
				_demarre(d)
		return
	defi.temps += dt
	defi.depuis += dt
	if defi.depuis > 20.0:
		monde.message.emit("Défi abandonné. La porte t'attend toujours.")
		arrete()
	elif _franchit(defi, defi.prochaine, avant, apres):
		defi.depuis = 0.0
		Jeu.son("pret", -6.0, 1.0 + 0.03 * defi.prochaine)
		defi.noeuds[defi.prochaine].visible = false
		defi.prochaine += 1
		monde.heros.planche.turbo = minf(1.0, monde.heros.planche.turbo + 0.15)
		if defi.prochaine >= defi.portes.size():
			_arrivee()
		else:
			_montre_portes()


func _demarre(d: Defi) -> void:
	defi = d
	d.prochaine = 1
	d.temps = 0.0
	d.depuis = 0.0
	d.chocs = 0
	Jeu.son("niveau", -6.0, 1.3)
	monde.defi_annonce.emit(d.nom, "Or : %.0f s    Argent : %.0f s" % [d.or_, d.argent])
	_montre_portes()


func _montre_portes() -> void:
	for k in defi.noeuds.size():
		defi.noeuds[k].visible = k >= defi.prochaine and k < defi.prochaine + 2


func _arrivee() -> void:
	var d := defi
	var m := 3 if d.temps <= d.or_ else (2 if d.temps <= d.argent else 1)
	var points := (0 if d.fini else 2) + (1 if m == 3 and d.medaille < 3 else 0)
	d.fini = true
	d.medaille = maxi(d.medaille, m)
	var record: float = Jeu.records.get(d.nom, 0.0)
	var neuf := record <= 0.0 or d.temps < record
	if neuf:
		Jeu.records[d.nom] = d.temps
		Jeu.enregistre()
	arrete()
	monde.trouve(Carrure.Objets.PALMES)
	var chocs := "sans une bosse !" if d.chocs == 0 else ("1 bosse" if d.chocs == 1 else "%d bosses" % d.chocs)
	monde.defi_annonce.emit(["", "BRONZE", "ARGENT", "OR"][m] + " : %.1f s" % d.temps, chocs + ("   Record !" if neuf else ""))
	Jeu.son("niveau")
	if points > 0:
		monde.heros.planche.gagne_points(points)


func arrete() -> void:
	var d := defi
	defi = null
	for k in d.noeuds.size():
		d.noeuds[k].visible = k == 0


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	var morts := PackedInt32Array()
	for k in arbres.size():
		if not arbres[k].vivant:
			morts.append(k)
	var pris := PackedInt32Array()
	for k in boulons.size():
		if boulons[k].y < -50.0:
			pris.append(k)
	return {"sol": _sol if _sol != _h else null, "arbres": morts, "boulons": pris, "defis": defis.map(func(d: Defi) -> Array: return [d.fini, d.medaille])}


func charge(d: Dictionary) -> void:
	for k: int in d.arbres:
		arbres[k].vivant = false
		_lots[arbres[k].lot].multimesh.set_instance_transform(arbres[k].i, Transform3D(Basis.from_scale(Vector3.ONE * 0.001), arbres[k].p))
	for k: int in d.boulons:
		boulons[k].y = -99.0
		_mm_boulons.set_instance_transform(k, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
	boulons_pris = d.boulons.size()
	for k in defis.size():
		defis[k].fini = d.defis[k][0]
		defis[k].medaille = d.defis[k][1]
	if d.sol == null or d.sol.size() != _h.size():
		return
	_sol = d.sol
	var lots := {}
	for k in _h.size():
		if _sol[k] != _h[k]:
			var i := k % (N + 1)
			var j := k / (N + 1)
			for bi: int in [maxi(i - 1, 0) / (N / LOTS), mini(i, N - 1) / (N / LOTS)]:
				for bj: int in [maxi(j - 1, 0) / (N / LOTS), mini(j, N - 1) / (N / LOTS)]:
					lots[bj * LOTS + bi] = true
	for b: int in lots:
		var m: Array[ArrayMesh] = []
		var c: Array[ConcavePolygonShape3D] = []
		_maille_lot(b, m, c)
		_noeuds[b].mesh = m[0]
		_formes[b].shape = c[0]
	for k in _nb_rubans():
		_routes_a_refaire.append(k)
