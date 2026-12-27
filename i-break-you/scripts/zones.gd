class_name Zones
extends Node3D
## Les zones d'effet dessinées au sol : bleues pour le héros, rouges pour ce qui le menace.
## Celui qui attaque redemande sa zone à chaque pas ; dès qu'il arrête, elle s'efface.
## Chaque zone épouse le relief, et une teinte plus forte avance du départ vers le bord à mesure
## que l'attaque se prépare (`part`, de 0 à 1).
## Le volume touché se voit aussi : une bulle pour ce qui frappe tout autour, un tunnel pour ce qui avance,
## un muret pour ce qui balaie à plat. Son sommet dit jusqu'où ça monte.

const HEROS := Color(0.1, 0.72, 1.0)
const DANGER := Color(1.0, 0.16, 0.12)
const DESSUS := 0.14  ## Hauteur au-dessus du sol.
const BORD := 0.2

var monde: Monde
var _zones := {}
var _matiere := StandardMaterial3D.new()


func _ready() -> void:
	_matiere.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	_matiere.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	_matiere.cull_mode = BaseMaterial3D.CULL_DISABLED
	_matiere.vertex_color_use_as_albedo = true
	_matiere.vertex_color_is_srgb = true


## Part de camembert. demi_angle = PI donne un disque entier.
func secteur(cle: String, centre: Vector3, cap: float, demi_angle: float, rayon: float, coul: Color, part := 1.0, muret := 2.2) -> void:
	_pose(cle, {"muret": muret, "bulle": 0.0, "axe": centre.y, "centre": centre, "cap": cap, "angle": demi_angle, "long": rayon, "large": 0.0, "courbe": 0.0, "coul": coul, "part": part})


## Une boule centrée sur `centre`. `bulle` : son rayon, s'il est plus petit que la zone au sol ; `axe` : hauteur de son centre.
func disque(cle: String, centre: Vector3, rayon: float, coul: Color, part := 1.0, bulle := -1.0, axe := INF) -> void:
	_pose(cle, {"muret": 0.0, "bulle": rayon if bulle < 0.0 else bulle, "axe": centre.y if axe == INF else axe,
		"centre": centre, "cap": 0.0, "angle": PI, "long": rayon, "large": 0.0, "courbe": 0.0, "coul": coul, "part": part})


## Bande droite, ou courbée de `courbe` radians par mètre.
func couloir(cle: String, depart: Vector3, cap: float, longueur: float, demi_largeur: float, coul: Color, part := 1.0, courbe := 0.0, axe := INF, muret := 0.0) -> void:
	_pose(cle, {"muret": muret, "bulle": 0.0 if muret > 0.0 else demi_largeur, "axe": depart.y + demi_largeur * 0.5 if axe == INF else axe, "centre": depart, "cap": cap, "angle": 0.0, "long": longueur, "large": demi_largeur, "courbe": courbe, "coul": coul, "part": part})


func _pose(cle: String, z: Dictionary) -> void:
	z.vu = Engine.get_physics_frames()
	if _zones.has(cle):
		z.noeud = _zones[cle].noeud
		z.force = _zones[cle].force
	else:
		var n := MeshInstance3D.new()
		n.mesh = ImmediateMesh.new()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		z.noeud = n
		z.force = 0.0
	_zones[cle] = z


func visibles() -> Array:
	return _zones.keys().filter(func(c: String) -> bool: return Engine.get_physics_frames() - _zones[c].vu <= 2)


func zone(cle: String) -> Dictionary:
	return _zones.get(cle, {})


## Jusqu'où monte la zone, dans le monde.
func sommet(cle: String) -> float:
	var z := zone(cle)
	if z.is_empty():
		return 0.0
	return z.axe + z.bulle if z.bulle > 0.0 else monde.sol_sous(z.centre) + z.muret


func _process(dt: float) -> void:
	for cle: String in _zones.keys():
		var z: Dictionary = _zones[cle]
		var demandee: bool = Engine.get_physics_frames() - z.vu <= 2
		z.force = move_toward(z.force, 1.0 if demandee else 0.0, dt * (9.0 if demandee else 4.0))
		if z.force <= 0.0 and not demandee:
			z.noeud.queue_free()
			_zones.erase(cle)
		else:
			_dessine(z)


## Point de la zone : a va de 0 (départ) à 1 (bout), b de -1 à 1 (d'un côté à l'autre).
func _point(z: Dictionary, a: float, b: float) -> Vector3:
	var p: Vector3 = z.centre
	if z.large > 0.0:
		var s: float = a * z.long
		var cap: float = z.cap + z.courbe * s
		var milieu := Vector3(-sin(z.cap), 0, -cos(z.cap)) * s
		if absf(z.courbe) > 0.001:  # Arc de cercle.
			milieu = Vector3(cos(cap) - cos(z.cap), 0, sin(z.cap) - sin(cap)) / z.courbe
		p += milieu + Vector3(cos(cap), 0, -sin(cap)) * b * z.large
	else:
		var cap: float = z.cap + b * z.angle
		p += Vector3(-sin(cap), 0, -cos(cap)) * a * z.long
	p.y = monde.sol_sous(Vector3(p.x, z.centre.y, p.z)) + DESSUS
	return p


func _dessine(z: Dictionary) -> void:
	var m: ImmediateMesh = z.noeud.mesh
	m.clear_surfaces()
	if z.long < 0.05:
		return
	var na := clampi(ceili(z.long / 2.5), 2, 14)
	var nb := 2 if z.large > 0.0 else clampi(ceili(z.angle * 9.0), 3, 28)
	var grille: Array[PackedVector3Array] = []
	for i in na + 1:
		var rang := PackedVector3Array()
		for j in nb + 1:
			rang.append(_point(z, float(i) / na, 2.0 * j / nb - 1.0))
		grille.append(rang)
	var c: Color = z.coul
	var pale := Color(c, 0.22 * z.force)
	var fort := Color(c, 0.46 * z.force)
	var part: float = clampf(z.part, 0.0, 1.0)
	m.surface_begin(Mesh.PRIMITIVE_TRIANGLES, _matiere)
	for i in na:
		var a0 := float(i) / na
		var a1 := float(i + 1) / na
		var coupe := clampf((part - a0) / (a1 - a0), 0.0, 1.0)
		for j in nb:
			var p := [grille[i][j], grille[i][j + 1], grille[i + 1][j + 1], grille[i + 1][j]]
			var g: Vector3 = p[0].lerp(p[3], coupe)
			var d: Vector3 = p[1].lerp(p[2], coupe)
			if coupe > 0.0:
				_quad(m, p[0], p[1], d, g, fort)
			if coupe < 1.0:
				_quad(m, g, d, p[2], p[3], pale)
	# Le contour, bien net : c'est lui qui dit où ça s'arrête.
	var vif := Color(c.lightened(0.4), 0.95 * z.force)
	var ea := minf(0.5, BORD / z.long)
	for j in nb:
		var b0 := 2.0 * j / nb - 1.0
		var b1 := 2.0 * (j + 1) / nb - 1.0
		_quad(m, _point(z, 1.0 - ea, b0), _point(z, 1.0 - ea, b1), grille[na][j + 1], grille[na][j], vif)
		if z.large > 0.0:
			_quad(m, grille[0][j], grille[0][j + 1], _point(z, ea, b1), _point(z, ea, b0), vif)
	if z.angle < PI - 0.01:
		for i in na:
			for s: float in [-1.0, 1.0]:
				var cote := 0 if s < 0.0 else nb
				var e0: float = BORD / z.large if z.large > 0.0 else minf(1.0, BORD / maxf(0.01, z.long * z.angle * i / na))
				var e1: float = BORD / z.large if z.large > 0.0 else minf(1.0, BORD / (z.long * z.angle * (i + 1) / na))
				_quad(m, grille[i][cote], _point(z, float(i) / na, s * (1.0 - e0)), _point(z, float(i + 1) / na, s * (1.0 - e1)), grille[i + 1][cote], vif)
	if z.bulle > 0.0:
		if z.large > 0.0:
			_tunnel(m, z)
		else:
			_bulle(m, z)
	else:
		_muret(m, z, grille)
	m.surface_end()


func _voile(z: Dictionary) -> Color:
	return Color(z.coul, 0.15 * z.force)


func _arete(z: Dictionary) -> Color:
	return Color((z.coul as Color).lightened(0.35), 0.85 * z.force)


## Elle gonfle avec l'attaque : à `part` = 1, elle a sa vraie taille.
func _bulle(m: ImmediateMesh, z: Dictionary) -> void:
	var r: float = z.bulle * lerpf(0.55, 1.0, clampf(z.part, 0.0, 1.0)) * minf(1.0, 0.6 + 0.4 * z.force)
	var o := Vector3(z.centre.x, z.axe, z.centre.z)
	var sol := monde.sol_sous(o)
	var phi0 := asin(clampf((sol + DESSUS - o.y) / r, -0.95, 0.95))
	var p := func(k: float, a: float) -> Vector3:
		var phi := lerpf(phi0, PI / 2, k)
		return o + Vector3(cos(a) * cos(phi), sin(phi), sin(a) * cos(phi)) * r
	var voile := _voile(z)
	var arete := _arete(z)
	const COTES := 16
	const ETAGES := 5
	for j in COTES:
		var a0 := TAU * j / COTES
		var a1 := TAU * (j + 1) / COTES
		for i in ETAGES:
			var k0 := float(i) / ETAGES
			var k1 := float(i + 1) / ETAGES
			_quad(m, p.call(k0, a0), p.call(k0, a1), p.call(k1, a1), p.call(k1, a0), voile)
		# Deux anneaux : à mi-hauteur, et tout près du sommet.
		for k: float in [0.5, 0.86]:
			var e := clampf(0.055 / r, 0.004, 0.03)
			_quad(m, p.call(k - e, a0), p.call(k - e, a1), p.call(k + e, a1), p.call(k + e, a0), arete)
	for q in 4:  # Et quatre arêtes, du sol au sommet.
		var a := PI / 4 + q * PI / 2
		for i in 8:
			var k0 := i / 8.0
			var k1 := (i + 1) / 8.0
			var e0 := 0.055 / (r * maxf(0.05, cos(lerpf(phi0, PI / 2, k0))))
			var e1 := 0.055 / (r * maxf(0.05, cos(lerpf(phi0, PI / 2, k1))))
			_quad(m, p.call(k0, a - e0), p.call(k0, a + e0), p.call(k1, a + e1), p.call(k1, a - e1), arete)


## Une voûte tout le long de la bande, avec des arceaux.
func _tunnel(m: ImmediateMesh, z: Dictionary) -> void:
	var r: float = z.bulle
	var part := clampf(z.part, 0.0, 1.0)
	var sol := monde.sol_sous(z.centre)
	var th0 := asin(clampf((sol + DESSUS - z.axe) / r, -0.95, 0.95))
	var p := func(a: float, k: float) -> Vector3:
		var th := lerpf(th0, PI - th0, k)
		var q := _point(z, a, cos(th))
		q.y += z.axe - sol - DESSUS + sin(th) * r
		return q
	var na := clampi(ceili(z.long / 3.5), 2, 10)
	var voile := _voile(z)
	var arete := _arete(z)
	const COTES := 8
	for i in na:
		var a0 := part * i / na
		var a1 := part * (i + 1) / na
		for j in COTES:
			_quad(m, p.call(a0, float(j) / COTES), p.call(a0, float(j + 1) / COTES), p.call(a1, float(j + 1) / COTES), p.call(a1, float(j) / COTES), voile)
		var f := 0.04 / (PI * r)
		_quad(m, p.call(a0, 0.5 - f), p.call(a0, 0.5 + f), p.call(a1, 0.5 + f), p.call(a1, 0.5 - f), arete)
	var e := minf(0.2, 0.045 / z.long)
	for i in 4:
		var a := lerpf(e, part - e, i / 3.0)
		for j in 12:
			_quad(m, p.call(a - e, j / 12.0), p.call(a - e, (j + 1) / 12.0), p.call(a + e, (j + 1) / 12.0), p.call(a + e, j / 12.0), arete)


## Un muret au bord de l'éventail, plus transparent vers le haut, avec un trait net au sommet.
func _muret(m: ImmediateMesh, z: Dictionary, grille: Array[PackedVector3Array]) -> void:
	var haut: Vector3 = Vector3.UP * float(z.muret) * lerpf(0.4, 1.0, clampf(z.part, 0.0, 1.0)) * z.force
	var bord: Array[Vector3] = []
	var ferme: bool = z.angle > PI - 0.01
	if not ferme:
		for rang in grille:
			bord.append(rang[0])
	for q in grille[-1]:
		bord.append(q)
	if not ferme:
		for i in range(grille.size() - 1, -1, -1):
			bord.append(grille[i][-1])
	var arete := _arete(z)
	for k in bord.size() - 1:
		var a := bord[k]
		var b := bord[k + 1]
		if a.distance_squared_to(b) < 0.0001:
			continue
		_quad(m, a, b, b + haut, a + haut, _voile(z) * Color(1, 1, 1, 1.5))
		_quad(m, a + haut * 0.95, b + haut * 0.95, b + haut, a + haut, arete)


func _quad(m: ImmediateMesh, a: Vector3, b: Vector3, c: Vector3, d: Vector3, coul: Color) -> void:
	for p: Vector3 in [a, b, c, a, c, d]:
		m.surface_set_color(coul)
		m.surface_add_vertex(p)
