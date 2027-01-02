class_name Sol
extends Node3D
## Le sol de la zone de jeu : une grille de 2 m doucement vallonnée, découpée en dalles de 26 m
## refaites seulement quand on les creuse. Chaque bâtiment repose sur un replat.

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
var eau: Eau  ## Creuse ses lits dans le relief, avant les replats.
var creuse_total := 0  ## Nombre de points de grille abaissés.
var _hauteurs := PackedFloat32Array()
var _base := PackedFloat32Array()  ## Le relief d'origine, avant les coups.
var _dalles: Array[MeshInstance3D] = []
var _formes: Array[CollisionShape3D] = []
var _a_refaire: Array[int] = []
var _touche := false
var profond := false  ## Entouré de vrai sol (voir Pourtour) : les planchers de sécurité descendent.
var village := false  ## Le hameau en terrasses est sur ce sol-là (voir village.gd).
var _routes: Array[Dictionary] = []
var _pres := {}  ## Carré de 8 m -> les routes qui y passent.


## Dalles intactes, gardées d'une partie à l'autre : elles ne changent jamais.
static var _neuves: Array[Array] = []
static var _neuves_de := 0  ## La carte pour laquelle elles ont été faites.

var _brut := PackedFloat32Array()  ## Le relief avant les replats et les retouches de l'éditeur.
var _replats: Array[Array] = []  ## [centre, demi-emprise, hauteur], dans l'ordre où ils ont été faits.
var _plan: Carte
var falaise := false  ## Là où ça monte raide, la roche affleure (zones à part).
var _roche := PackedFloat32Array()  ## Son poids, point par point : un demi au bord.
var _peint := {}  ## Point de grille -> rang dans Carte.PEINTURES.


func _init() -> void:
	_base.resize(NX * NZ)
	var bruit := FastNoiseLite.new()
	bruit.seed = 21
	bruit.frequency = 0.017
	for j in NZ:
		for i in NX:
			var x := X0 + i * PAS
			var z := Z0 - j * PAS
			_base[j * NX + i] = _relief_ici(x, z, bruit)
	_brut = _base.duplicate()
	_hauteurs = _base.duplicate()


## Le relief et les couleurs retouchés dans l'éditeur. À appeler avant le premier replat.
func prend(plan: Carte) -> void:
	_plan = plan
	_peint = plan.peinture.sol
	for k: int in plan.relief.sol:
		_base[k] = _brut[k] + float(plan.relief.sol[k])
	_lits()
	_hauteurs = _base.duplicate()


func _lits() -> void:
	if eau:
		_base = eau.creuse("sol", _base, X0, Z0, PAS, NX, NZ, DALLE)


## Dans l'éditeur : le relief, puis chaque replat à sa nouvelle place. Ne redessine que les dalles qui ont changé.
func refait(replats: Array[Array]) -> void:
	var avant := _base
	_base = _brut.duplicate()
	for k: int in _plan.relief.sol:
		_base[k] += float(_plan.relief.sol[k])
	_lits()
	_hauteurs = _base.duplicate()
	_replats = []
	for r in replats:
		aplanit(r[0], r[1])
	_cherche_roche()
	for k in _base.size():
		if absf(_base[k] - avant[k]) > 0.0005:
			salit(k)


## Où la roche affleure : la pente, adoucie sur quelques cases pour que le bord soit d'un seul trait, sans éclats.
func _cherche_roche() -> void:
	if not falaise:
		return
	_roche.resize(NX * NZ)
	_roche.fill(0.0)
	for j in range(1, NZ - 1):
		for i in range(1, NX - 1):
			var k := j * NX + i
			var p := Vector2(_base[k + 1] - _base[k - 1], _base[k + NX] - _base[k - NX]).length() / (PAS * 2.0)
			if p < 0.75 or eau and eau.berge("sol", k, X0 + i * PAS, Z0 - j * PAS):
				continue
			# Une vraie falaise a de la hauteur : ni éclats isolés, ni dents le long des berges.
			var bas := _base[k]
			var haut := bas
			for dj in range(maxi(-3, -j), mini(3, NZ - 1 - j) + 1):
				for di in range(maxi(-3, -i), mini(3, NX - 1 - i) + 1):
					var y := _base[k + dj * NX + di]
					bas = minf(bas, y)
					haut = maxf(haut, y)
			_roche[k] = smoothstep(0.75, 1.45, p) * smoothstep(6.5, 9.0, haut - bas)
	for j in NZ:  # Les bords de la grille continuent leurs voisins.
		_roche[j * NX] = _roche[j * NX + 1]
		_roche[j * NX + NX - 1] = _roche[j * NX + NX - 2]
	for fois in 2:
		var avant := _roche.duplicate()
		for j in range(1, NZ - 1):
			for i in range(1, NX - 1):
				var k := j * NX + i
				_roche[k] = avant[k] * 0.25 + (avant[k - 1] + avant[k + 1] + avant[k - NX] + avant[k + NX]) * 0.125 + (avant[k - NX - 1] + avant[k - NX + 1] + avant[k + NX - 1] + avant[k + NX + 1]) * 0.0625


## Ici, de la roche ?
func rocheux(x: float, z: float) -> bool:
	return not _roche.is_empty() and _lit(_roche, x, z) > 0.42


## Les dalles autour d'un point de grille sont à redessiner.
func salit(k: int) -> void:
	var i := k % NX
	var j := k / NX
	for di in range(maxi(0, i - 3) / DALLE, mini(COLONNES - 1, (i + 2) / DALLE) + 1):
		for dj in range(maxi(0, j - 3) / DALLE, mini(RANGEES - 1, (j + 2) / DALLE) + 1):
			var d := dj * COLONNES + di
			if not d in _a_refaire:
				_a_refaire.append(d)


## Dans l'éditeur, le temps est arrêté : c'est lui qui redessine les dalles.
func redessine(combien: int) -> int:
	for n in mini(combien, _a_refaire.size()):
		_dalles[_a_refaire[0]].mesh = _maille(_a_refaire[0])[0]
		_a_refaire.remove_at(0)
	return _a_refaire.size()


static func point(x: float, z: float) -> int:
	return clampi(roundi((Z0 - z) / PAS), 0, NZ - 1) * NX + clampi(roundi((x - X0) / PAS), 0, NX - 1)


## Ce qui a été peint à cet endroit, ou -1.
func peinture(x: float, z: float) -> int:
	return _peint.get(point(x, z), -1)


## Ici, une peinture cache-t-elle l'herbe ? Au même endroit que le bord qu'on voit.
func couvert(x: float, z: float) -> bool:
	return Carte.recouvre(_peint, clampf((x - X0) / PAS, 0, NX - 1.001), clampf((Z0 - z) / PAS, 0, NZ - 1.001), NX)


## Le relief d'origine de ce sol-ci, en chaque point.
func _relief_ici(x: float, z: float, bruit: FastNoiseLite) -> float:
	if x <= X0 + 0.01:  # Le bord touche une maille plus large (pourtour.gd) : on suit sa ligne, sinon le sol s'ouvre en fentes.
		var j := (Plaine.Z0 - z) / Relief.PAS
		var z0 := maxf(Plaine.Z0 - ceilf(j) * Relief.PAS, Monde.FOND_Z - 4.0)
		var z1 := minf(Plaine.Z0 - floorf(j) * Relief.PAS, Z0)
		return lerpf(_forme(x, z0, bruit), _forme(x, z1, bruit), inverse_lerp(z0, z1, z) if z1 > z0 else 0.0)
	return _forme(x, z, bruit)


func _forme(x: float, z: float, bruit: FastNoiseLite) -> float:
	return Passages.colline(x, z, Village.hauteur(x, z, Vallon.hauteur(x, z, relief(x, z, bruit))) - ravin(x, z))


## La rue monte et descend en pente douce ; les côtés font de petites collines. Tout finit à zéro au bord,
## pour se raccorder à la plaine, au mont Bobo et aux montagnes.
static func relief(x: float, z: float, bruit: FastNoiseLite) -> float:
	var bout := smoothstep(2.0, -24.0, z) * smoothstep(-316.0, -296.0, z)
	var rue := 1.7 + 1.3 * sin(z * 0.061 + 1.1) + 0.45 * sin(z * 0.127)
	rue *= lerpf(1.0, 0.25, smoothstep(-228.0, -262.0, z))  # Presque plat devant le siège de NORMA.
	var colline := maxf(0.0, 2.6 + 6.5 * bruit.get_noise_2d(x, z)) * smoothstep(9.0, 34.0, absf(x))
	return maxf(0.0, rue * bout + colline * smoothstep(20.0, -10.0, z) * smoothstep(-316.0, -290.0, z)) * smoothstep(64.0, 46.0, absf(x))


## Le siège de NORMA est perché : un escalier au milieu, un mur à pic de chaque côté (décor dans barrages.gd).
static func plateau(x: float, z: float) -> float:
	return 5.0 * clampf((-250.0 - z) / (10.0 if absf(x) < 8.0 else 2.0), 0.0, 1.0) * smoothstep(56.0, 44.0, absf(x)) * smoothstep(-314.0, -300.0, z)


## Une rivière au pied du col de la plaine. Le pont est un morceau de sol laissé en place.
static func ravin(x: float, z: float) -> float:
	var d := absf(z - Plaine.PASSAGE)
	return 4.8 * clampf(1.0 - pow((x - 58.0) / 5.0, 2.0), 0.0, 1.0) * clampf((d - 4.0) * 0.5, 0.0, 1.0) * smoothstep(27.0, 17.0, d)


## Un replat pour poser un bâtiment, à fondre dans la pente. Renvoie sa hauteur.
func aplanit(centre: Vector2, demi: Vector2) -> float:
	var niveau := hauteur(centre.x, centre.y)
	var serre := village and centre.y > Village.NORD  # En terrasses : un replat trop large mangerait les talus.
	var bord := 4.8 if serre else 9.0
	for j in range(maxi(0, floori((Z0 - centre.y - demi.y - bord) / PAS)), mini(NZ - 1, ceili((Z0 - centre.y + demi.y + bord) / PAS)) + 1):
		for i in range(maxi(0, floori((centre.x - demi.x - bord - X0) / PAS)), mini(NX - 1, ceili((centre.x + demi.x + bord - X0) / PAS)) + 1):
			var p := Vector2(X0 + i * PAS, Z0 - j * PAS)
			var d := ((p - centre).abs() - demi).max(Vector2.ZERO).length()
			var k := j * NX + i
			_base[k] = lerpf(niveau, _base[k], smoothstep(2.3 if serre else 2.4, bord, d))
			_hauteurs[k] = _base[k]
	_replats.append([centre, demi, niveau])
	return niveau


func route(x0: float, x1: float, z0: float, z1: float, y: float, c: Color) -> void:
	_routes.append({"r": Rect2(x0, z1, x1 - x0, z0 - z1), "y": y, "c": c})


## Un morceau de chemin de n'importe quelle forme sans creux : ses coins, dans l'ordre.
func pave(coins: PackedVector2Array, y: float, c: Color) -> void:
	var milieu := Vector2.ZERO
	var cadre := Rect2(coins[0], Vector2.ZERO)
	for p in coins:
		milieu += p / coins.size()
		cadre = cadre.expand(p)
	var plans: Array[Plane] = []
	for k in coins.size():
		var a := coins[k]
		var t := (coins[(k + 1) % coins.size()] - a).normalized()
		var n := Vector2(t.y, -t.x)
		if n.dot(milieu - a) > 0.0:
			n = -n
		plans.append(Plane(Vector3(n.x, 0, n.y), n.dot(a)))
	_routes.append({"r": cadre, "y": y, "c": c, "plans": plans})


## Une rue qui tourne, le long de ces points.
func ruelle(points: PackedVector2Array, demi: float, y: float, c: Color) -> void:
	for k in points.size():
		if k > 0:
			var cote := (points[k] - points[k - 1]).orthogonal().normalized() * demi
			pave([points[k - 1] + cote, points[k] + cote, points[k] - cote, points[k - 1] - cote], y, c)
		if k > 0 and k < points.size() - 1:
			rond(points[k], demi, y, c)


func rond(centre: Vector2, rayon: float, y: float, c: Color, cotes := 14) -> void:
	pave(range(cotes).map(func(k: int) -> Vector2: return centre + Vector2.from_angle((k + 0.5) * TAU / cotes) * rayon), y, c)


static func _dans(plans: Array[Plane], p: Vector2, marge := 0.0) -> bool:
	for q in plans:
		if q.distance_to(Vector3(p.x, 0, p.y)) > marge:
			return false
	return true


func _ready() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	for d in COLONNES * RANGEES:
		var c := CollisionShape3D.new()
		corps.add_child(c)
		_formes.append(c)
		var n := MeshInstance3D.new()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		_dalles.append(n)
	# Autour de la zone de jeu, et tout au fond par sécurité.
	var zc := Z0 - RANGEES * COTE * 0.5
	for s: float in [-1.0, 1.0]:
		_boite(corps, Vector3(300, 6, 900), Vector3(s * (150 - X0), -3 if s < 0.0 and not profond else -24, zc))  # Bien plus bas sous la plaine, qui se creuse.
		_boite(corps, Vector3(-X0 * 2, 6, 300), Vector3(0, -24 if profond else -3, zc + s * (150 + RANGEES * COTE * 0.5)))
	_boite(corps, Vector3(900, 4, 900), Vector3(0, -12, zc))


## À appeler une fois tous les replats faits.
func construit() -> void:
	var de := 0 if _plan == null or _plan.vide() else _plan.en_texte().hash()
	if _neuves_de != de or Carte.edition:
		_neuves = []
		_neuves_de = de
	_pose_dalles(_neuves)


## Les dalles gardées d'une partie à l'autre, faites la première fois.
func _pose_dalles(neuves: Array[Array]) -> void:
	if neuves.is_empty():
		for d in COLONNES * RANGEES:
			neuves.append(_maille(d))
	for d in COLONNES * RANGEES:
		_dalles[d].mesh = neuves[d][0]
		_formes[d].shape = neuves[d][1]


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
	return _lit(_hauteurs, x, z)


## La hauteur d'avant les coups.
func hauteur_neuve(x: float, z: float) -> float:
	return _lit(_base, x, z)


## De combien le sol a été creusé à cet endroit (négatif sur les bourrelets).
func trou(x: float, z: float) -> float:
	return _lit(_base, x, z) - _lit(_hauteurs, x, z)


## Hauteur exacte des triangles affichés.
func _lit(h: PackedFloat32Array, x: float, z: float) -> float:
	var i := clampf((x - X0) / PAS, 0, NX - 1.001)
	var j := clampf((Z0 - z) / PAS, 0, NZ - 1.001)
	var u := i - floorf(i)
	var v := j - floorf(j)
	var k := int(j) * NX + int(i)
	var a := h[k]
	var c := h[k + NX + 1]
	if u > v:
		var b := h[k + 1]
		return a + (b - a) * u + (c - b) * v
	var e := h[k + NX]
	return a + (e - a) * v + (c - e) * u


## Couleur du sol : une par quartier, fondues l'une dans l'autre.
func _herbe(x: float, z: float) -> Color:
	if village and z > Village.NORD and absf(x) < Monde.BORD_X:
		return Village.couleur(self, x, z)
	return Vallon.couleur(x, z)


func sur_route(x: float, z: float) -> bool:
	if _pres.is_empty():  # Rangées par carrés de 8 m : l'herbe pose la question mille fois par seconde.
		_pres[Vector2i.MAX] = []
		for r in _routes:
			var c: Rect2 = r.r.grow(0.3)
			for i in range(floori(c.position.x / 8.0), floori(c.end.x / 8.0) + 1):
				for j in range(floori(c.position.y / 8.0), floori(c.end.y / 8.0) + 1):
					_pres.get_or_add(Vector2i(i, j), []).append(r)
	var p := Vector2(x, z)
	for r: Dictionary in _pres.get(Vector2i(floori(x / 8.0), floori(z / 8.0)), []):
		if r.r.grow(0.3).has_point(p) and (_dans(r.plans, p, 0.3) if r.has("plans") else r.r.size.x > 1.0):  # Pas les pointillés : ils sont déjà sur la route.
			return true
	return false


func _surface(x: float, z: float) -> Color:
	# La route se décide case par case, sinon son bord serait en dents de scie.
	var i := Vector2(X0 + (floorf((x - X0) / PAS) + 0.5) * PAS, Z0 - (floorf((Z0 - z) / PAS) + 0.5) * PAS)
	var c := _herbe(x, z)
	for r in _routes:
		if r.has("plans"):
			if _dans(r.plans, i):
				c = r.c
		elif r.r.size.x > 1.0 and r.r.has_point(i):
			c = r.c
	return c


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
			var h := _hauteurs[k] - _base[k]
			var n := h
			if t < 1.0:
				n = minf(h, -profondeur * (1.0 - t * t) * (1.0 + bosse * 0.3))
			elif t < 1.35 and h > -0.05:
				n = maxf(h, (1.35 - t) * 2.6 * (0.7 + bosse))
			if is_equal_approx(n, h):
				continue
			if n < -0.3 and h >= -0.3:
				creuse_total += 1
			_hauteurs[k] = _base[k] + n
			_touche = true
			for di: int in [i - 1, i]:
				for dj: int in [j - 1, j]:
					touchees[(dj / DALLE) * COLONNES + di / DALLE] = true
	for d: int in touchees:
		if not d in _a_refaire:
			_a_refaire.append(d)
	if eau and not touchees.is_empty():
		eau.refait_vers("sol", x, z, large + PAS)


## Deux dalles refaites par pas au maximum : la tranchée s'ouvre sans figer le jeu.
func _physics_process(_dt: float) -> void:
	for n in mini(2, _a_refaire.size()):
		var d: int = _a_refaire.pop_front()
		var m := _maille(d)
		_dalles[d].mesh = m[0]
		_formes[d].shape = m[1]


func _normale(i: int, j: int) -> Vector3:
	var k := j * NX + i
	var g := _hauteurs[k - 1 if i > 0 else k] - _hauteurs[k + 1 if i < NX - 1 else k]
	var p := _hauteurs[k + NX if j < NZ - 1 else k] - _hauteurs[k - NX if j > 0 else k]
	return Vector3(g, PAS * 2.0, p).normalized()


## Le maillage et la collision d'une dalle. Lisse là où le sol est intact, à facettes là où il est éventré.
func _maille(d: int) -> Array:
	var f := Formes.new()
	var points := PackedVector3Array()
	var i0 := (d % COLONNES) * DALLE
	var j0 := (d / COLONNES) * DALLE
	var entieres := {}
	var vus := {}  ## Ce qui est peint, point par point.
	for j in range(j0, j0 + DALLE):
		for i in range(i0, i0 + DALLE):
			var k := j * NX + i
			var x := X0 + i * PAS
			var z := Z0 - j * PAS
			var a := Vector3(x, _hauteurs[k], z)
			var b := Vector3(x + PAS, _hauteurs[k + 1], z)
			var c := Vector3(x + PAS, _hauteurs[k + NX + 1], z - PAS)
			var e := Vector3(x, _hauteurs[k + NX], z - PAS)
			points.append_array(PackedVector3Array([a, e, c, a, c, b]))
			var fond := 0.0
			for q: int in [k, k + 1, k + NX, k + NX + 1]:
				var h := _hauteurs[q] - _base[q]
				if absf(h) > absf(fond):
					fond = h
			if absf(fond) < 0.05:
				var ns: Array[Vector3] = [_normale(i, j), _normale(i, j + 1), _normale(i + 1, j + 1), _normale(i + 1, j)]
				var bas := _herbe(x, z - 0.01)
				var haut := _herbe(x, z - PAS + 0.01)
				var teintes: Array[Color] = [bas, haut, haut, bas]
				var peints := 0
				var nu := true  # Que de l'herbe : rien à recouvrir.
				var sable: Array[Vector2] = [Vector2.ZERO, Vector2.ZERO, Vector2.ZERO, Vector2.ZERO]
				var peint: Array[Color] = [Color(0, 0, 0, 0), Color(0, 0, 0, 0), Color(0, 0, 0, 0), Color(0, 0, 0, 0)]
				if not _peint.is_empty():
					for q in 4:
						var n: int = [k, k + NX, k + NX + 1, k + 1][q]
						peints += int(_peint.has(n))
						teintes[q] = Carte.herbe_peinte(_peint, n, teintes[q])
						if not vus.has(n):
							vus[n] = Carte.couvert(_peint, n, NX)
						peint[q] = vus[n]
						nu = nu and peint[q].a == 0.0
				if eau:
					for q in 4:
						var n: int = [k, k + NX, k + NX + 1, k + 1][q]
						sable[q] = eau.sable("sol", n, _hauteurs[n])
						nu = nu and sable[q].x == 0.0
				var roche: Array[float] = [0.0, 0.0, 0.0, 0.0]
				if falaise:
					roche = [_roche[k], _roche[k + NX], _roche[k + NX + 1], _roche[k + 1]]
					nu = nu and roche[0] + roche[1] + roche[2] + roche[3] == 0.0
				if nu:
					f.lisse3([a, e, c], [ns[0], ns[1], ns[2]], [teintes[0], teintes[1], teintes[2]])
					f.lisse3([a, c, b], [ns[0], ns[2], ns[3]], [teintes[0], teintes[2], teintes[3]])
				else:
					f.nappe3([a, e, c], [ns[0], ns[1], ns[2]], [teintes[0], teintes[1], teintes[2]], [sable[0], sable[1], sable[2]], [peint[0], peint[1], peint[2]], [roche[0], roche[1], roche[2]])
					f.nappe3([a, c, b], [ns[0], ns[2], ns[3]], [teintes[0], teintes[2], teintes[3]], [sable[0], sable[2], sable[3]], [peint[0], peint[2], peint[3]], [roche[0], roche[2], roche[3]])
				if peints < 4:  # Peint partout : la route qui passait là est recouverte.
					entieres[Vector2i(i, j)] = [a, b, c, e, ns]
				continue
			for t: Array in [[a, e, c], [a, c, b]]:
				var coul := TERRE.lightened(0.06 * ((i * 5 + j * 3) % 4))
				if fond < -2.4:
					coul = ROCHE.lightened(0.06 * ((i * 7 + j * 3) % 3))
				f.triangle(t[0], t[1], t[2], Color(coul, 0.0))
	var cadre := _cadre(d)
	for r in _routes:
		var q: Rect2 = r.r.intersection(cadre)
		if q.size.x > 0.01 and q.size.y > 0.01:
			_drape(f, q, r.y, Color(r.c, 0.0), entieres, r.get("plans", _bords(r.r)))
	var m := f.maillage(false)
	m.surface_set_material(0, Formes.materiau_sol())
	var s := ConcavePolygonShape3D.new()
	s.backface_collision = true
	s.set_faces(points)
	return [m, s]


## Pose un rectangle de route sur le relief : chaque triangle du sol est découpé à ses bords.
func _drape(f: Formes, q: Rect2, y: float, coul: Color, entieres: Dictionary, plans: Array[Plane]) -> void:
	var leve := Vector3.UP * y
	for j in range(floori((Z0 - q.end.y) / PAS + 0.001), ceili((Z0 - q.position.y) / PAS - 0.001)):
		for i in range(floori((q.position.x - X0) / PAS + 0.001), ceili((q.end.x - X0) / PAS - 0.001)):
			if not entieres.has(Vector2i(i, j)):
				continue
			var v: Array = entieres[Vector2i(i, j)]
			var n: Vector3 = v[4][0]
			for t: Array in [[v[0], v[3], v[2]], [v[0], v[2], v[1]]]:
				var p := _coupe(PackedVector3Array(t), plans)
				for k in range(2, p.size()):
					f.lisse3([p[0] + leve, p[k - 1] + leve, p[k] + leve], [n, n, n], [coul, coul, coul])


static func _bords(q: Rect2) -> Array[Plane]:
	return [Plane(Vector3(1, 0, 0), q.end.x), Plane(Vector3(-1, 0, 0), -q.position.x), Plane(Vector3(0, 0, 1), q.end.y), Plane(Vector3(0, 0, -1), -q.position.y)]


static func _coupe(p: PackedVector3Array, plans: Array[Plane]) -> PackedVector3Array:
	for plan in plans:
		var r := PackedVector3Array()
		for k in p.size():
			var a := p[k]
			var b := p[(k + 1) % p.size()]
			var da := plan.distance_to(a)
			var db := plan.distance_to(b)
			if da <= 0.0:
				r.append(a)
			if da * db < 0.0:
				r.append(a.lerp(b, da / (da - db)))
		p = r
		if p.size() < 3:
			break
	return p


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Variant:
	return _hauteurs if _touche else null


## Remet les trous. Tout de suite : le héros va marcher dessus.
func charge(d: Variant) -> void:
	if d == null or d.size() != _hauteurs.size():
		return
	_hauteurs = d
	_touche = true
	creuse_total = 0
	var touchees := {}
	for k in _hauteurs.size():
		if is_equal_approx(_hauteurs[k], _base[k]):
			continue
		creuse_total += int(_hauteurs[k] - _base[k] < -0.3)
		var i := k % NX
		var j := k / NX
		for di: int in [i - 1, i]:
			for dj: int in [j - 1, j]:
				touchees[clampi(dj / DALLE, 0, RANGEES - 1) * COLONNES + clampi(di / DALLE, 0, COLONNES - 1)] = true
	for t: int in touchees:
		var m := _maille(t)
		_dalles[t].mesh = m[0]
		_formes[t].shape = m[1]
	if eau and not touchees.is_empty():
		eau.refait_vers("sol", X0 + COLONNES * COTE * 0.5, Z0 - RANGEES * COTE * 0.5, RANGEES * COTE)
