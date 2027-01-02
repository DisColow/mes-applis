class_name Relief
extends RefCounted
## Le relief de toute la première région, calculé une fois pour toutes puis rangé dans cartes/relief.bin : les grandes formes sont
## dessinées ici (contrées, crêtes à cols, mont central, montagnes du bord), la pluie les sculpte (erosion.gd), puis les routes,
## les camps et les villages y font leur place. Une grille au pas de la plaine, sur tout le carton. Pour la refaire après avoir
## changé quoi que ce soit ici, une route ou un camp :  godot --headless --path . -- relief

const FICHIER := "res://cartes/relief.bin"
const X0 := -155.0
const NX := 221
const NZ := Plaine.N + 1
const PAS := Plaine.PAS
const DEBUT := 44  ## La colonne où commence la plaine.
const MONT := Vector2(520, -345)  ## Le mont au milieu de la région, avec sa table d'orientation.
const SOMMET := 72.0
const COLS_OUEST := [Plaine.PASSAGE, Vallon.COL]  ## Les deux entrées, dans la crête de l'ouest.
const COLS_NORD := [262.0, 415.0]  ## Et les deux cols vers les collines d'automne.
const CRETE := -372.0
const GOUTTES := 150000
## Un replat : [centre, rayon plat, largeur du raccord, hauteur ou rien].
const PLATS := [
	[MONT, 9.0, 12.0],
	[Vector2(290, -502), 40.0, 34.0], [Vector2(205, -512), 34.0, 26.0],  # Velours et ses champs.
	[Vector2(150, -682), 26.0, 22.0], [Vector2(800, -655), 15.0, 16.0], [Vector2(893, -628), 24.0, 14.0], [Vector2(800, 28), 24.0, 22.0],  # Les livres, la grande antenne, le réveil, la lampe.
	[Vector2(872, -118), 11.0, 14.0], [Vector2(872, -700), 11.0, 14.0],  # Les arches.
	[Vector2(393, -41), 19.0, 16.0], [Vector2(333, -263), 19.0, 16.0], [Vector2(745, -548), 14.0, 14.0], [Vector2(560, -112), 11.0, 13.0], [Vector2(470, -472), 11.0, 13.0],
	[Vector2(622, -252), 12.0, 13.0], [Vector2(822, -402), 14.0, 14.0], [Vector2(625, -140), 24.0, 16.0], [Vector2(585, -690), 16.0, 14.0]]

static var _grille := PackedFloat32Array()


## Toute la grille, ligne par ligne du sud au nord.
static func grille() -> PackedFloat32Array:
	if _grille.is_empty():
		_grille = _lis()
		if _grille.is_empty():
			push_warning("Relief à refaire : godot --headless --path . -- relief")
			_grille = calcule()
	return _grille


static func a(i: int, j: int) -> float:
	return grille()[clampi(j, 0, NZ - 1) * NX + clampi(i, 0, NX - 1)]


## Ce dont le relief dépend : si ça change, le fichier n'est plus le bon.
static func signature() -> int:
	return hash([PLATS, Plaine.BOUCLE, Plaine.CHEMINS, Plaine.TREMPLINS, Camps.LIEUX.map(func(c: Dictionary) -> Array: return [c.centre, c.rayon]), MONT, SOMMET, COLS_OUEST, COLS_NORD, CRETE, GOUTTES, Plaine.N, Plaine.Z0, Ferme.PLAT, Passages.LIEUX.map(func(l: Dictionary) -> Array: return [l.bord, l.cap]), Passages.COLLINE, Passages.LARGE, Passages.DEMI, 12])


static func _lis() -> PackedFloat32Array:
	var h := PackedFloat32Array()
	var f := FileAccess.open(FICHIER, FileAccess.READ)
	if f == null or f.get_length() != 8 + NX * NZ * 2 or f.get_64() != signature():
		return h
	h.resize(NX * NZ)
	var o := f.get_buffer(NX * NZ * 2)
	for k in h.size():
		h[k] = o.decode_u16(k * 2) * 0.002
	return h


static func enregistre() -> void:
	var h := calcule()
	var o := PackedByteArray()
	o.resize(h.size() * 2)
	for k in h.size():
		o.encode_u16(k * 2, clampi(roundi(h[k] * 500.0), 0, 65535))
	var f := FileAccess.open(FICHIER, FileAccess.WRITE)
	f.store_64(signature())
	f.store_buffer(o)
	f.close()
	_grille = _lis()


static func _bruits() -> Array[FastNoiseLite]:
	var l: Array[FastNoiseLite] = []
	for b: Array in [[9, 0.0085, 3], [3, 0.05, 1], [27, 0.0062, 4], [55, 0.011, 4]]:
		var n := FastNoiseLite.new()
		n.seed = b[0]
		n.frequency = b[1]
		if b[2] > 1 and b[0] != 9:
			n.fractal_octaves = b[2]
		l.append(n)
	return l


## Les grandes formes, avant la pluie.
static func brut(x: float, z: float, b: Array[FastNoiseLite]) -> float:
	var fin := b[1].get_noise_2d(x, z)
	var large := b[2].get_noise_2d(x, z)
	var moyen := b[3].get_noise_2d(x, z)
	if x < Plaine.X0:
		if z < Monde.FOND_Z:  # Les montagnes derrière le vallon.
			return smoothstep(Monde.FOND_Z - 4.0, -380.0, z) * (30.0 + 26.0 * large + 14.0 * moyen) * smoothstep(-155.0, -110.0, x)
		if absf(x) <= 65.0 and z <= Sol.Z0:
			return 0.0
		# Autour du hameau : des collines qui montent vers le carton, à l'ouest et au sud.
		return maxf(0.0, 1.6 + 3.0 * large + (13.0 + 20.0 * large + 7.0 * moyen) * smoothstep(-92.0, -148.0, x)) + pow(clampf((z - 62.0) / 48.0, 0.0, 1.0), 1.6) * (15.0 + 14.0 * large) * smoothstep(48.0, 65.0, x)
	var h := 6.5 + 11.25 * b[0].get_noise_2d(x, z)
	h = lerpf(h, 16.0 + 30.0 * large + 9.0 * moyen, smoothstep(-352.0, -410.0, z) * smoothstep(560.0, 490.0, x))  # Les collines d'automne.
	var lavande := 21.0 + 24.0 * large + 2.0 * moyen
	lavande = 3.6 * (floorf(lavande / 3.6) + smoothstep(0.3, 1.0, fposmod(lavande / 3.6, 1.0)))  # En terrasses.
	h = lerpf(h, lavande, smoothstep(-300.0, -380.0, z) * smoothstep(500.0, 590.0, x))
	h = lerpf(h, 11.0 + 22.0 * moyen + 14.0 * large, smoothstep(500.0, 560.0, x) * smoothstep(-355.0, -285.0, z))  # La grande forêt et ses creux.
	# La crête de l'ouest, avec ses deux cols.
	var entree := clampf((x - Plaine.X0) / 42.0, 0.0, 1.0)
	var col := 1.0
	for c: float in COLS_OUEST:
		col *= smoothstep(9.0, 26.0, absf(z - c))
	if z > Monde.FOND_Z:
		h = lerpf(0.0, h, smoothstep(0.35, 1.0, entree)) + 24.0 * sin(PI * entree) * (0.75 + 0.5 * fin) * col
	else:
		var nord := smoothstep(Monde.FOND_Z, Monde.FOND_Z - 40.0, z)
		h = lerpf(h * smoothstep(0.35, 1.0, entree) + 24.0 * sin(PI * entree) * (0.75 + 0.5 * fin), h + (30.0 + 14.0 * moyen) * smoothstep(72.0, 0.0, x - Plaine.X0), nord)
	# La crête qui cache l'automne : on ne le découvre qu'en passant un col.
	var portes := 1.0
	for c: float in COLS_NORD:
		portes *= smoothstep(10.0, 34.0, absf(x - c))
	var dc := z - (CRETE + 9.0 * sin(x / 47.0))
	h += (25.0 + 12.0 * moyen) * exp(-dc * dc / 330.0) * portes * smoothstep(80.0, 130.0, x) * smoothstep(480.0, 430.0, x)
	# Le mont du milieu, qu'on voit de partout.
	var m := clampf(1.0 - Vector2(x, z).distance_to(MONT) / (150.0 + 60.0 * moyen), 0.0, 1.0)
	h = lerpf(h, SOMMET + 4.0 * moyen, pow(m, 0.8))
	# Les montagnes du bord.
	h += pow(clampf((-694.0 - z) / 76.0, 0.0, 1.0), 1.3) * (56.0 + 44.0 * large + 18.0 * moyen)
	h += pow(clampf((x - 880.0) / 65.0, 0.0, 1.0), 1.3) * (56.0 + 44.0 * large + 16.0 * moyen)
	h += pow(clampf((z - 62.0) / 48.0, 0.0, 1.0), 1.6) * (15.0 + 14.0 * large)
	if h > 60.0 and (x > 860.0 or z < -680.0 or z > 55.0):  # Jamais plus haut que le carton.
		h = 60.0 + (h - 60.0) * 0.35
	return maxf(h, 0.0)


## Là où la pluie creuse : fort dans les montagnes, à peine dans les prés, pas du tout au hameau.
static func _force(x: float, z: float) -> float:
	if x < Plaine.X0 and z > Monde.FOND_Z:
		return 0.0
	var f := 0.0  # Les prés du début gardent leur relief doux.
	f = maxf(f, 0.5 * smoothstep(-352.0, -410.0, z) * smoothstep(560.0, 490.0, x))
	f = maxf(f, 0.35 * smoothstep(500.0, 560.0, x) * smoothstep(-355.0, -285.0, z))
	f = maxf(f, 0.16 * smoothstep(500.0, 590.0, x))
	f = maxf(f, smoothstep(190.0, 140.0, Vector2(x, z).distance_to(MONT)))
	f = maxf(f, smoothstep(30.0, 14.0, absf(z - CRETE)) * smoothstep(490.0, 440.0, x))
	f = maxf(f, maxf(smoothstep(-672.0, -700.0, z), smoothstep(866.0, 890.0, x)))
	return maxf(f, smoothstep(Monde.FOND_Z, -345.0, z) * smoothstep(130.0, 80.0, x))


static func calcule() -> PackedFloat32Array:
	var b := _bruits()
	var h := PackedFloat32Array()
	h.resize(NX * NZ)
	var force := h.duplicate()
	for j in NZ:
		for i in NX:
			var x := X0 + i * PAS
			var z := Plaine.Z0 - j * PAS
			h[j * NX + i] = brut(x, z, b)
			force[j * NX + i] = _force(x, z)
	h = Erosion.pluie(h, NX, NZ, PAS, GOUTTES, 77, force)
	h = Erosion.adoucit(Erosion.eboule(h, NX, NZ, PAS, 1.0, 12), NX, NZ, 0.6, 2)
	_routes(h)
	for d: Array in Plaine.TREMPLINS:  # Un replat sous chaque tremplin, sinon la colline le mange.
		var cap := Vector2(-sin(deg_to_rad(d[2])), -cos(deg_to_rad(d[2])))
		var pied := Vector2(d[0], d[1])
		_plat(h, pied - cap * 6.0, pied + cap * 16.0, 8.0, 16.0)
	for c: Dictionary in Camps.LIEUX:  # Les camps de NORMA sont posés à plat.
		_plat(h, c.centre, c.centre, c.rayon + Camps.PLAT + 3.0, 14.0)
	for p: Array in PLATS:
		_plat(h, p[0], p[0], p[1], p[2])
	for j in NZ:
		for i in NX:
			var x := X0 + i * PAS
			var z := Plaine.Z0 - j * PAS
			var k := j * NX + i
			if x <= Plaine.X0:
				var dehors := maxf(absf(x) - 65.0, maxf(z - Sol.Z0, Monde.FOND_Z - 4.0 - z))
				var vallon := Vector2(maxf(Montagne.X0 - x, x - Montagne.X1), maxf(z - Montagne.Z0, Montagne.Z1 - z)).max(Vector2.ZERO).length()
				h[k] *= smoothstep(0.0, 30.0, dehors) * smoothstep(0.0, 20.0, vallon)  # Raccord exact avec le hameau.
				h[k] = Passages.colline(x, z, Ferme.relief(x, z, h[k]))
			h[k] = maxf(h[k], 0.0)
	return h


## Autour de chaque chemin, le sol prend sa hauteur, sans dévers.
static func _routes(h: PackedFloat32Array) -> void:
	var proche := PackedFloat32Array()
	proche.resize(h.size())
	proche.fill(99.0)
	var niveau := h.duplicate()
	var bord := PackedFloat32Array()
	bord.resize(h.size())
	bord.fill(14.0)
	var faites: Array[Array] = []
	for r: Dictionary in Plaine.toutes_les_routes():
		var pts: PackedVector2Array = r.pts
		var n := pts.size()
		var hs := PackedFloat32Array()
		if r.has("monte"):  # Une rampe du bas jusqu'en haut, de plus en plus raide comme le mont.
			var bas := lis(h, pts[0])
			var monte := 0.0
			for k in n:
				hs.append(lerpf(bas, r.monte, pow(float(k) / (n - 1), 1.5)))
		else:
			for p in pts:
				hs.append(lis(h, p))
			for tour in 4:
				var lisse := hs.duplicate()
				for k in n:
					var s := 0.0
					for d in range(-7, 8):
						s += hs[posmod(k + d, n) if r.ferme else clampi(k + d, 0, n - 1)]
					lisse[k] = s / 15.0
				hs = lisse
			for bout in 2:  # Une route qui part d'une autre commence à sa hauteur ; celle du col, à celle du vallon.
				var p := pts[-1 if bout else 0]
				var cible := 0.0 if p.x <= Plaine.X0 else INF
				for f: Array in faites:
					for k in f[0].size():
						if p.distance_to(f[0][k]) < 4.5:
							cible = f[1][k]
				if cible == INF or r.ferme:
					continue
				var ecart := cible - hs[-1 if bout else 0]
				for k in mini(n, 16):
					hs[n - 1 - k if bout else k] += ecart * smoothstep(16.0, 0.0, k)
		faites.append([pts, hs])
		var pres: float = 5.0 if r.demi < 3.0 else 9.0
		for k in n:
			var ci := roundi((pts[k].x - X0) / PAS)
			var cj := roundi((Plaine.Z0 - pts[k].y) / PAS)
			for j in range(maxi(0, cj - 5), mini(NZ - 1, cj + 5) + 1):
				for i in range(maxi(0, ci - 5), mini(NX - 1, ci + 5) + 1):
					var d := pts[k].distance_to(Vector2(X0 + i * PAS, Plaine.Z0 - j * PAS))
					var q := j * NX + i
					if d - pres < proche[q]:
						proche[q] = d - pres
						niveau[q] = hs[k]
						bord[q] = 8.0 if r.demi < 3.0 else 14.0
	for q in h.size():
		h[q] = lerpf(niveau[q], h[q], smoothstep(0.0, bord[q], proche[q]))


static func lis(h: PackedFloat32Array, p: Vector2) -> float:
	var i := clampf((p.x - X0) / PAS, 0.0, NX - 1.01)
	var j := clampf((Plaine.Z0 - p.y) / PAS, 0.0, NZ - 1.01)
	var k := int(j) * NX + int(i)
	return lerpf(lerpf(h[k], h[k + 1], fposmod(i, 1.0)), lerpf(h[k + NX], h[k + NX + 1], fposmod(i, 1.0)), fposmod(j, 1.0))


## Aplanit autour d'un segment, à la hauteur de son premier bout.
static func _plat(h: PackedFloat32Array, de: Vector2, vers: Vector2, rayon: float, raccord: float) -> void:
	var niv := lis(h, (de + vers) * 0.5)
	var loin := rayon + raccord
	var c := Rect2(de, Vector2.ZERO).expand(vers).grow(loin)
	for j in range(maxi(0, floori((Plaine.Z0 - c.end.y) / PAS)), mini(NZ - 1, ceili((Plaine.Z0 - c.position.y) / PAS)) + 1):
		for i in range(maxi(DEBUT, floori((c.position.x - X0) / PAS)), mini(NX - 1, ceili((c.end.x - X0) / PAS)) + 1):
			var q := Vector2(X0 + i * PAS, Plaine.Z0 - j * PAS)
			var k := j * NX + i
			h[k] = lerpf(niv, h[k], smoothstep(rayon, loin, q.distance_to(Geometry2D.get_closest_point_to_segment(q, de, vers))))


## Une image du relief éclairé, pour le juger d'un coup d'œil.
static func image() -> Image:
	var h := grille()
	var im := Image.create(NX * 4, NZ * 4, false, Image.FORMAT_RGB8)
	var lum := Vector3(-0.5, 0.72, 0.45).normalized()
	for y in NZ * 4:
		for x in NX * 4:
			var p := Vector2(X0 + x * PAS / 4.0, Plaine.Z0 - (NZ * 4 - 1 - y) * PAS / 4.0)
			var v := lis(h, p)
			var n := Vector3(lis(h, p - Vector2(2, 0)) - lis(h, p + Vector2(2, 0)), 4.0, lis(h, p - Vector2(0, 2)) - lis(h, p + Vector2(0, 2))).normalized()
			var c := Color(0.45, 0.7, 0.4).lerp(Color(0.95, 0.9, 0.75), v / 60.0) * (0.35 + 0.75 * maxf(0.0, n.dot(lum)))
			im.set_pixel(x, NZ * 4 - 1 - y if false else y, c)
	im.flip_y()
	return im
