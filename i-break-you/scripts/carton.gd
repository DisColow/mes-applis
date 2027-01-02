class_name Carton
extends Node3D
## Essai demandé par Po : le monde tient dans un carton ouvert, posé sur une table, dans un sous-sol. Remplace les montagnes
## du tour, la mer, le ciel et le soleil de la mapmonde ; le réglage « Dans un carton » les fait revenir.
## À l'échelle : un mètre du jeu vaut un millimètre de sous-sol.

const COIN := Vector2(-155, Plaine.Z1)  ## x et z du fond à gauche.
const FIN := Vector2(Plaine.X1, Plaine.Z0)
const HAUT := 82.0  ## Des parois.
const MARGE := 0.5  ## Le milieu d'Ibrek s'arrête à cette distance de la paroi : il la touche.
const KRAFT := Color(0.93, 0.77, 0.57)
const RUBAN := Color(0.99, 0.89, 0.68)
const ENCRE := Color(0.3, 0.19, 0.19)
const BRUME := Color(0.96, 0.87, 0.71)
const TABLE := -3.0
const AMPOULE := 900.0  ## Du milieu du carton, dans la direction d'où vient déjà la lumière du jeu.
enum K { IMAGE, CARTON, IMPRESSION, UNI, PRAIRIE, AMPOULE, TABLE }

var monde: Monde
var theme := "prairie"  ## Le sol d'une zone de l'éditeur : il change les couleurs du fond et des découpes.
var _coin := COIN
var _fin := FIN
var _rangees := []  ## Chaque côté de découpes : [son nœud, son plan, tourné vers la carte].
var _s := PackedVector3Array()
var _c := PackedColorArray()
var _uv := PackedVector2Array()
var _uv2 := PackedVector2Array()
var _couche := 0
var _mat := ShaderMaterial.new()


static func actif() -> bool:
	return Jeu.reglages.carton


func milieu() -> Vector3:
	return Vector3((_coin.x + _fin.x) * 0.5, 0, (_coin.y + _fin.y) * 0.5)


## Même en vol, on reste entre les parois.
static func dedans(p: Vector3, boite := Rect2(COIN, FIN - COIN)) -> Vector3:
	return Vector3(clampf(p.x, boite.position.x + MARGE, boite.end.x - MARGE), p.y, clampf(p.z, boite.position.y + MARGE, boite.end.y - MARGE))


func _ready() -> void:
	_coin = monde.boite.position
	_fin = monde.boite.end
	if Carte.edition:  # Le temps y est arrêté, mais la caméra bouge.
		process_mode = PROCESS_MODE_ALWAYS
	_eclaire()
	_piece()
	_table()
	_boite()
	_mat.shader = load("res://ombrages/carton.gdshader")
	_mat.set_shader_parameter("planche", load("res://images/carton/planche.png"))
	_mat.set_shader_parameter("taches", Formes.taches())
	_mat.set_shader_parameter("ampoule", milieu() + Monde.SOLEIL.normalized() * AMPOULE)
	_mat.set_shader_parameter("brume", BRUME)
	_mat.set_shader_parameter("boite", Vector4(_coin.x, _coin.y, _fin.x, _fin.y))
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = _s
	a[Mesh.ARRAY_COLOR] = _c
	a[Mesh.ARRAY_TEX_UV] = _uv
	a[Mesh.ARRAY_TEX_UV2] = _uv2
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	m.surface_set_material(0, _mat)
	var n := MeshInstance3D.new()
	n.mesh = m
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	_murs()
	if monde.zone != Mondes.VALLEE:  # Là, le relief monte jusqu'aux parois.
		_decoupes()


func _process(_dt: float) -> void:
	var c := get_viewport().get_camera_3d()
	if c:
		_mat.set_shader_parameter("loin", c.far)
		_mat.set_shader_parameter("noye", monde.camera.sous_l_eau if c == monde.camera else 0.0)
		if Carte.edition:  # Vu de dehors, le côté le plus proche s'efface : il cacherait la carte.
			for r: Array in _rangees:
				r[0].visible = (r[1] as Plane).distance_to(c.global_position) > 1.0


## La lumière jaune d'une ampoule, et un air un peu poussiéreux.
func _eclaire() -> void:
	var a := monde.ambiance
	a.background_mode = Environment.BG_COLOR
	a.background_color = Color(0.2, 0.2, 0.3)
	a.fog_light_color = BRUME
	a.fog_density = 0.5
	monde._soleil.light_color = Color(1, 0.91, 0.72)


# --- Le dessin ------------------------------------------------------------------------

## Un quadrilatère a, b, c, d, dont on voit la face tournée vers `vu_de`. uv : les coins de a et de c.
func _quad(p: Array[Vector3], vu_de: Vector3, coul: Array, quoi: K, uv: Array[Vector2]) -> void:
	var ordre := [0, 1, 2, 0, 2, 3]
	if (p[2] - p[0]).cross(p[1] - p[0]).dot(vu_de - p[0]) < 0.0:
		ordre = [0, 2, 1, 0, 3, 2]
	for k: int in ordre:
		_s.append(p[k])
		_c.append(coul[k] if coul.size() > 1 else coul[0])
		_uv.append(uv[k])
		_uv2.append(Vector2(quoi, _couche))


static func _image(x: float, y: float, l: float, h: float) -> Array[Vector2]:
	var a := Vector2(x, y) / 2048.0
	var b := Vector2(x + l, y + h) / 2048.0
	return [Vector2(a.x, b.y), b, Vector2(b.x, a.y), a]  # En bas à gauche, en bas à droite, en haut à droite, en haut à gauche.


func _piece() -> void:
	var c := milieu()
	var x0 := c.x - 2600.0
	var x1 := c.x + 2600.0
	var z0 := c.z - 2300.0
	var z1 := c.z + 2300.0
	var bas := -830.0
	var haut := 1500.0
	var ici := c + Vector3.UP * 100.0
	var blanc := [Color.WHITE]
	var n := 1.0  # Un demi-point rentré : les images voisines ne bavent pas.
	_quad([Vector3(x0, bas, z0), Vector3(x1, bas, z0), Vector3(x1, haut, z0), Vector3(x0, haut, z0)], ici, blanc, K.IMAGE, _image(n, n, 1022, 510))
	_quad([Vector3(x1, bas, z0), Vector3(x1, bas, z1), Vector3(x1, haut, z1), Vector3(x1, haut, z0)], ici, blanc, K.IMAGE, _image(1024 + n, n, 1022, 510))
	_quad([Vector3(x1, bas, z1), Vector3(x0, bas, z1), Vector3(x0, haut, z1), Vector3(x1, haut, z1)], ici, blanc, K.IMAGE, _image(n, 512 + n, 1022, 510))
	_quad([Vector3(x0, bas, z1), Vector3(x0, bas, z0), Vector3(x0, haut, z0), Vector3(x0, haut, z1)], ici, blanc, K.IMAGE, _image(1024 + n, 512 + n, 1022, 510))
	_quad([Vector3(x0, haut, z0), Vector3(x1, haut, z0), Vector3(x1, haut, z1), Vector3(x0, haut, z1)], ici, blanc, K.IMAGE, _image(n, 1024 + n, 510, 510))
	_quad([Vector3(x0, bas, z0), Vector3(x1, bas, z0), Vector3(x1, bas, z1), Vector3(x0, bas, z1)], ici, [Color(0.36, 0.36, 0.46)], K.UNI, [Vector2.ZERO, Vector2.ZERO, Vector2.ZERO, Vector2.ZERO])
	_couche += 1
	var a := c + Monde.SOLEIL.normalized() * AMPOULE
	_solide(_cylindre(5, 5, haut - a.y), a + Vector3.UP * (haut - a.y) * 0.5, Vector3.ZERO, Color(0.2, 0.19, 0.27))
	_solide(_cylindre(24, 17, 58), a + Vector3.UP * 66.0, Vector3.ZERO, Color(0.34, 0.31, 0.38))
	var b := SphereMesh.new()
	b.radius = 44.0
	b.height = 96.0
	b.radial_segments = 20
	b.rings = 10
	_solide(b, a, Vector3.ZERO, Color(1.0, 0.97, 0.82), K.AMPOULE)


func _cylindre(bas: float, haut: float, h: float) -> CylinderMesh:
	var m := CylinderMesh.new()
	m.bottom_radius = bas
	m.top_radius = haut
	m.height = h
	m.radial_segments = 18
	m.rings = 0
	return m


## Une forme sans creux, seule sur sa couche.
func _solide(m: PrimitiveMesh, ou: Vector3, rot: Vector3, coul: Color, quoi := K.UNI) -> void:
	var t := Transform3D(Basis.from_euler(rot), ou)
	var a := m.get_mesh_arrays()
	var lum := Monde.SOLEIL.normalized()
	for i in a[Mesh.ARRAY_INDEX] as PackedInt32Array:
		_s.append(t * (a[Mesh.ARRAY_VERTEX][i] as Vector3))
		var l := (t.basis * (a[Mesh.ARRAY_NORMAL][i] as Vector3)).dot(lum)
		_c.append(coul if quoi == K.AMPOULE else coul.lerp(Color(0.24, 0.2, 0.4), 0.55 - 0.55 * smoothstep(-0.3, 0.6, l)))
		_uv.append(Vector2.ZERO)
		_uv2.append(Vector2(quoi, _couche))
	_couche += 1


func _table() -> void:
	var c := milieu()
	var l := Vector2(1150, 780)
	for k in 4:  # L'image du bois, quatre fois.
		var x := c.x + (float(k % 2) - 1.0) * l.x
		var z := c.z + (float(k / 2) - 1.0) * l.y
		_quad([Vector3(x, TABLE, z + l.y), Vector3(x + l.x, TABLE, z + l.y), Vector3(x + l.x, TABLE, z), Vector3(x, TABLE, z)], c + Vector3.UP * 900.0, [Color(1.0, 0.95, 0.9)], K.TABLE, _image(513, 1025, 1022, 510))
	_couche += 1
	var pot := Vector3(_fin.x + 155.0, TABLE, _coin.y - 165.0)  # Un pot à crayons, qui dépasse du carton.
	for k in 4:
		var h: float = [330.0, 290.0, 350.0, 270.0][k]
		var rot: Vector3 = [Vector3(0.1, 0, 0.16), Vector3(-0.12, 0, -0.2), Vector3(-0.1, 0, 0.08), Vector3(0.14, 0, -0.1)][k]
		var axe := Basis.from_euler(rot).y
		var coul: Color = [Color(0.95, 0.72, 0.2), Color(0.35, 0.6, 0.85), Color(0.86, 0.32, 0.28), Color(0.45, 0.7, 0.42)][k]
		_solide(_cylindre(9, 9, h), pot + axe * h * 0.5, rot, coul)
		_solide(_cylindre(9, 2, 26), pot + axe * (h + 13.0), rot, Color(0.95, 0.82, 0.62))
	_solide(_cylindre(62, 66, 150), pot + Vector3.UP * 75.0, Vector3.ZERO, Color(0.36, 0.62, 0.66))
	var tasse := Vector3(_coin.x - 174.0, TABLE, _fin.y + 90.0)
	var anse := BoxMesh.new()
	anse.size = Vector3(16, 62, 44)
	_solide(anse, tasse + Vector3(0, 60, -74), Vector3.ZERO, Color(0.86, 0.34, 0.3))
	_solide(_cylindre(56, 64, 120), tasse + Vector3.UP * 60.0, Vector3.ZERO, Color(0.92, 0.4, 0.34))
	_solide(_cylindre(56, 56, 2), tasse + Vector3.UP * 120.5, Vector3.ZERO, Color(0.36, 0.22, 0.18))
	var rouleau := Vector3(_coin.x - 224.0, TABLE, _coin.y - 50.0)  # Le rouleau de scotch qui a servi.
	_solide(_cylindre(88, 88, 44), rouleau + Vector3.UP * 22.0, Vector3.ZERO, Color(0.86, 0.68, 0.42))
	_solide(_cylindre(60, 60, 2), rouleau + Vector3.UP * 44.5, Vector3.ZERO, Color(0.96, 0.88, 0.72))
	_solide(_cylindre(50, 50, 2), rouleau + Vector3.UP * 45.5, Vector3.ZERO, Color(0.42, 0.29, 0.28))
	_solide(_cylindre(17, 17, 130), Vector3(_fin.x + 215.0, TABLE + 17, _fin.y - 80.0), Vector3(PI / 2, 0.5, 0), Color(0.9, 0.42, 0.2))  # Un tournevis.
	_solide(_cylindre(5, 5, 170), Vector3(_fin.x + 215.0, TABLE + 17, _fin.y - 80.0) + Vector3(sin(0.5), 0, cos(0.5)) * -148.0, Vector3(PI / 2, 0.5, 0), Color(0.75, 0.78, 0.84))


## Quatre parois et leurs rabats. Chaque côté : pied à gauche, pied à droite, vus de dedans, puis la pente du rabat et sa teinte.
func _boite() -> void:
	var c := milieu() + Vector3.UP * 60.0
	var rabat := minf(205.0, minf(_fin.x - _coin.x, _fin.y - _coin.y) * 0.5)
	var so := Vector3(_coin.x, TABLE, _fin.y)
	var se := Vector3(_fin.x, TABLE, _fin.y)
	var no := Vector3(_coin.x, TABLE, _coin.y)
	var ne := Vector3(_fin.x, TABLE, _coin.y)
	var cotes := [[no, ne, 33.0, 1.0], [ne, se, 24.0, 0.96], [se, so, 52.0, 0.86], [so, no, 14.0, 0.9]]
	for q: Array in cotes:  # Les rabats, grands ouverts.
		var a: Vector3 = q[0] + Vector3.UP * (HAUT - TABLE)
		var b: Vector3 = q[1] + Vector3.UP * (HAUT - TABLE)
		var u := (b - a).normalized()
		var dehors := u.cross(Vector3.DOWN)
		if dehors.dot(milieu() - a) > 0.0:
			dehors = -dehors
		var pente := deg_to_rad(q[2])
		var v := (dehors * cos(pente) + Vector3.UP * sin(pente)) * rabat
		var l := a.distance_to(b)
		var t := KRAFT * float(q[3])
		_quad([a, b, b + v - u * 3.0, a + v + u * 3.0], c + Vector3.UP * 400.0, [t.darkened(0.14), t.darkened(0.14), t.lightened(0.12), t.lightened(0.12)], K.CARTON, [Vector2(0, 0), Vector2(l, 0), Vector2(l, rabat), Vector2(0, rabat)])
		_couche += 1
		for k in 2:  # Les bouts de scotch arrachés, restés au milieu du rabat.
			var m := a.lerp(b, 0.5)
			var bout: float = [0.62, 1.0][k]
			var large: float = [24.0, 14.0][k]
			var p: Array[Vector3] = [m - u * large + v * [0.0, 0.62][k], m + u * large + v * [0.0, 0.62][k], m + u * (large - 2.0) + v * bout * 0.97, m - u * (large - 5.0) + v * bout]
			_quad(p, c + Vector3.UP * 400.0, [RUBAN * float(q[3])], K.CARTON, [Vector2.ZERO, Vector2(0, 0), Vector2(0, 60), Vector2(0, 60)])
		_couche += 1
	for q: Array in cotes:  # Les parois.
		var a: Vector3 = q[0]
		var b: Vector3 = q[1]
		var u := (b - a).normalized()
		var l := a.distance_to(b)
		var h := HAUT - TABLE
		var t := KRAFT * float(q[3])
		var sur := func(x: float, y: float) -> Vector3: return a + u * x + Vector3.UP * (y - TABLE)
		var bande := func(x0: float, x1: float, y0: float, y1: float, coul: Array, k: K) -> void:
			_quad([sur.call(x0, y0), sur.call(x1, y0), sur.call(x1, y1), sur.call(x0, y1)], c, coul, k, [Vector2(x0, y0), Vector2(x1, y0), Vector2(x1, y1), Vector2(x0, y1)])
		var coin := 46.0  # Plus sombre dans les coins et au pied.
		for z: Array in [[0.0, coin, 0.72, 1.0], [coin, l - coin, 1.0, 1.0], [l - coin, l, 1.0, 0.72]]:
			bande.call(z[0], z[1], TABLE, 24.0, [t * z[2] * 0.78, t * z[3] * 0.78, t * z[3], t * z[2]], K.CARTON)
			bande.call(z[0], z[1], 24.0, HAUT, [t * z[2], t * z[3], t * lerpf(z[3], 1.0, 0.5) * 1.06, t * lerpf(z[2], 1.0, 0.5) * 1.06], K.CARTON)
		_couche += 1
		var r := RUBAN * float(q[3])
		for x: float in [0.0, l]:  # Du scotch dans les angles.
			var x0 := minf(x, l - 17.0)
			bande.call(x0, x0 + 17.0, TABLE, HAUT, [r * 0.8], K.CARTON)
		for m: Array in [[0.2, 34.0], [0.71, 41.0]]:  # Et de vieilles réparations.
			var x: float = l * m[0]
			bande.call(x, x + 78.0, m[1], m[1] + 13.0, [r], K.CARTON)
			bande.call(x + 31.0, x + 45.0, m[1] - 19.0, m[1] + 33.0, [r * 1.03], K.CARTON)
		_couche += 1
		bande.call(0.0, l, HAUT - 0.9, HAUT, [ENCRE], K.UNI)  # Le pli, à l'encre comme le reste.
		for x: float in [0.0, l - 0.35]:
			bande.call(x, x + 0.35, TABLE, HAUT, [ENCRE], K.UNI)
		var imprime := func(x: float, y: float, large: float, img: Array) -> void:
			var haut: float = large * img[3] / img[2]
			_quad([sur.call(x, y), sur.call(x + large, y), sur.call(x + large, y + haut), sur.call(x, y + haut)], c, [Color.WHITE], K.IMPRESSION, _image(img[0], img[1], img[2], img[3]))
		var fragile := [0, 1600, 512, 200]
		var secouer := [520, 1600, 760, 200]
		var fleches := [1290, 1600, 200, 200]
		var verre := [1500, 1600, 200, 200]
		if l > 500.0:
			imprime.call(l * 0.36, 24.0, 118.0, fragile if q[3] == 1.0 else secouer)
			imprime.call(l * 0.36 + 126.0, 24.0, 44.0, verre if q[3] == 1.0 else fleches)
			imprime.call(l * 0.86, 22.0, 46.0, fleches if q[3] == 1.0 else verre)
		elif l < 200.0:
			imprime.call(l * 0.5 - 23.0, 34.0, 46.0, fleches)
		else:
			imprime.call(l * 0.4, 22.0, 46.0, fleches)
			imprime.call(l * 0.4 + 56.0, 25.0, 106.0, fragile)
		_couche += 1
	# Le fond, là où la prairie est trop loin pour être dessinée.
	_quad([Vector3(_coin.x, -1.5, _fin.y), Vector3(_fin.x, -1.5, _fin.y), Vector3(_fin.x, -1.5, _coin.y), Vector3(_coin.x, -1.5, _coin.y)], c, [Color(0.36, 0.66, 0.28) if theme == "prairie" else Color(Mondes.THEMES[theme].sol, 1.0)], K.PRAIRIE, [Vector2.ZERO, Vector2.ZERO, Vector2.ZERO, Vector2.ZERO])


# --- Ce qui se touche -------------------------------------------------------------------

func _bloc(corps: StaticBody3D, taille: Vector3, ou: Vector3) -> void:
	var f := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	f.shape = b
	f.position = ou
	corps.add_child(f)


## Les parois arrêtent la caméra, les tirs et les débris.
func _murs() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	var c := milieu()
	var t := _fin - _coin
	for s: float in [-1.0, 1.0]:
		_bloc(corps, Vector3(10, 420, t.y + 20), Vector3(c.x + s * (t.x * 0.5 + 5.0), 190, c.z))
		_bloc(corps, Vector3(t.x + 20, 420, 10), Vector3(c.x, 190, c.z + s * (t.y * 0.5 + 5.0)))


## Au bord de la carte, les montagnes sont devenues un décor de théâtre : des collines et des sommets découpés dans du carton,
## peints à la main, qui tiennent debout tout seuls (voir decoupe.gd).
func _decoupes() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	var r := RandomNumberGenerator.new()
	r.seed = 12
	# Chaque côté : ses trous et ses deux bouts, dans le sens de la marche, comment y poser un panneau, et de quel côté est la carte.
	var cotes := []
	if monde.zone == "monde":
		_debout()
	else:  # Une zone de l'éditeur, fermée des quatre côtés.
		var x := Monde.BORD_X + 2.5
		cotes = [
			[[], 18.0, Monde.FOND_Z - 2.0, func(v: float, loin: float) -> Transform3D: return Transform3D(Basis(Vector3.UP, PI / 2), Vector3(-x - loin, 0, v)), Plane(Vector3.RIGHT, -x)],
			[[], 18.0, Monde.FOND_Z - 2.0, func(v: float, loin: float) -> Transform3D: return Transform3D(Basis(Vector3.UP, -PI / 2), Vector3(x + loin, 0, v)), Plane(Vector3.LEFT, -x)],
			[[], x, -x, func(v: float, loin: float) -> Transform3D: return Transform3D(Basis(), Vector3(v, 0, Monde.FOND_Z - 2.5 - loin)), Plane(Vector3.BACK, Monde.FOND_Z - 2.5)],
			[[], x, -x, func(v: float, loin: float) -> Transform3D: return Transform3D(Basis(Vector3.UP, PI), Vector3(v, 0, Monde.DEBUT_Z + 3.0 + loin)), Plane(Vector3.FORWARD, -Monde.DEBUT_Z - 3.0)]]
	for cote: Array in cotes:
		var f := Formes.new()
		var de: float = cote[1]
		var bouts := []
		for t: Vector2 in cote[0]:
			bouts.append(Vector2(de, t.x))
			de = t.y
		bouts.append(Vector2(de, cote[2]))
		for b: Vector2 in bouts:
			var l := b.x - b.y
			if l < 7.0:
				continue
			var n := maxi(1, roundi(l / 42.0))
			for k in n:
				var large := l / n
				var milieu_ := b.x - large * (k + 0.5)
				_panneau(f, cote[3].call(milieu_, 7.0 + r.randf() * 2.0), large + (4.0 if n > 1 else 0.0), true, r)
				var t: Transform3D = cote[3].call(milieu_, r.randf() * 2.0)
				_panneau(f, t, large + (3.0 if n > 1 else 0.0), false, r)
				var bloc := CollisionShape3D.new()
				var s := BoxShape3D.new()
				s.size = Vector3(large, 34, 1.5)
				bloc.shape = s
				bloc.transform = t.translated_local(Vector3(0, 17, -0.6))
				corps.add_child(bloc)
		var noeud := f.noeud()
		add_child(noeud)
		_rangees.append([noeud, cote[4]])


## Dans la première région, elles n'enferment plus rien : quelques panneaux debout contre les parois, entre lesquels on passe pour
## aller toucher le carton. Ils sont solides, à leur vraie forme.
const PANNEAUX := [  ## [genre, x, z, vers où il regarde, largeur, hauteur]
	["cime", -148.0, 74.0, PI / 2, 40.0, 30.0], ["colline", -142.0, 50.0, PI / 2, 26.0, 11.0], ["cime", -149.0, -2.0, PI / 2, 44.0, 33.0], ["colline", -144.0, -96.0, PI / 2, 34.0, 12.0], ["cime", -149.0, -132.0, PI / 2, 46.0, 31.0],
	["cime", -149.0, -204.0, PI / 2, 42.0, 34.0], ["colline", -143.0, -252.0, PI / 2, 36.0, 13.0], ["cime", -149.0, -300.0, PI / 2, 44.0, 30.0],
	["colline", -104.0, 103.0, PI, 32.0, 11.0], ["cime", -52.0, 106.0, PI, 40.0, 28.0], ["colline", -18.0, 102.0, PI, 22.0, 9.0], ["cime", 36.0, 106.0, PI, 38.0, 27.0]]


func _debout() -> void:
	for k in PANNEAUX.size():
		var p: Array = PANNEAUX[k]
		var d := Decoupe.new({"id": k + 3, "quoi": p[0], "l": p[4], "h": p[5], "theme": theme})
		d.transform = Transform3D(Basis(Vector3.UP, p[3]), Vector3(p[1], Decoupe.pied(monde, p[1], p[2], p[3], p[4]), p[2]))
		add_child(d)
		_rangees.append([d, Plane(d.basis.z, d.position)])


func _panneau(f: Formes, t: Transform3D, large: float, sommet: bool, r: RandomNumberGenerator) -> void:
	var haut := (r.randf_range(25.0, 33.0) if sommet else r.randf_range(8.0, 12.0)) * clampf(large / 30.0, 0.55, 1.0)
	Decoupe.dessine(f, t, ("immeubles" if theme == "ville" else "cime") if sommet else "colline", large, haut, theme, r)
