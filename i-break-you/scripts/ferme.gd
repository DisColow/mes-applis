class_name Ferme
extends Node3D
## La ferme de Gaston, au sud du hameau : on part de là. Une grange et ses silos à grain, un grand pâturage plein de vaches, et un champ de maïs
## plus haut qu'Ibrek, qui se couche quand on passe dedans et qui éclate en pop-corn quand on tape. Son sol est celui de Pourtour.

const DEPART := Vector2(0, 42)  ## Où commence la partie, face au hameau.
const PRE := Rect2(-68, 52, 60, 46)
const MAIS := Rect2(9, 25, 45, 50)
const PLAT := Rect2(-70, 24, 126, 76)  ## Presque plat : on ne laboure pas une montagne.
## Les chemins : [points, demi-largeur].
const CHEMINS := [
	[[Vector2(0, 22), Vector2(0, 32), Vector2(-1.5, 48), Vector2(1, 72), Vector2(0, 92), Vector2(0, 106)], 3.2],
	[[Vector2(-1, 46), Vector2(-24, 45), Vector2(-52, 46), Vector2(-74, 42), Vector2(-89, 38), Vector2(-97, 38)], 1.8]]
const BATIMENTS := [["ferme", -23.0, 32.0, 0], ["silo_boite", -44.0, 31.0, 0]]
const VACHES := [[-22, 62, 0.6], [-35, 70, 2.2], [-47, 60, 4.0], [-28, 84, 5.2], [-56, 82, 1.1], [-16, 76, 3.1], [-43, 90, 0.2]]
const COUR := Vector2(-31, 42)
const PAS := Vector2(1.25, 1.1)  ## Entre deux rangs, entre deux plants.
const CARRE := 12.0
const LOIN := 55.0  ## Au-delà, le maïs n'est plus que des rangs dentelés.
const RANG := 1.8

var monde: Monde
var _lots: Array[MultiMesh] = []
var _plants := {}  ## Case de PAS -> [lot, rang, place], tant qu'il est debout.
var _vaches: Array[Vache] = []
var _repos := 0.0
static var _forme: ArrayMesh


## Le plat de la ferme, fondu dans les collines. Il rejoint le hameau à zéro.
static func relief(x: float, z: float, h: float) -> float:
	var d := Vector2(x, z).distance_to(Vector2(x, z).clamp(PLAT.position, PLAT.end))
	var cour := smoothstep(15.0, 30.0, (Vector2(x, z) - Vector2(-31, 32)).length())  # Tout plat sous la grange et le silo.
	return lerpf((0.9 + 0.6 * sin(x * 0.075 + 1.0) * cos(z * 0.06)) * smoothstep(Sol.Z0, Sol.Z0 + 14.0, z) * cour, h, smoothstep(0.0, 22.0, d))


## L'herbe grasse du pré, la terre brune sous le maïs et devant la grange.
static func teinte(x: float, z: float, c: Color) -> Color:
	var p := Vector2(x, z)
	c = c.lerp(Color(0.44, 0.8, 0.32, c.a), smoothstep(5.0, 0.0, p.distance_to(p.clamp(PRE.position, PRE.end))) * 0.7)
	c = c.lerp(Color(0.5, 0.45, 0.24, 0.0), smoothstep(3.0, 0.0, p.distance_to(p.clamp(MAIS.position, MAIS.end))))
	return c.lerp(Color(0.9, 0.72, 0.46, 0.0), smoothstep(13.0, 7.0, p.distance_to(Vector2(-25, 41))))


## Rien d'autre n'y pousse ni ne s'y pose.
static func pris(x: float, z: float) -> bool:
	return PLAT.grow(4.0).has_point(Vector2(x, z))


static func herbe(x: float, z: float) -> bool:
	return not MAIS.grow(1.0).has_point(Vector2(x, z)) and Vector2(x, z).distance_to(Vector2(-25, 41)) > 10.0 and Pourtour.hors_chemin(x, z)


## Les clôtures du pré et ce qui traîne. Tout se casse.
static func meuble(m: Monde) -> void:
	var village := func(o: Objet) -> void: o.camp = Casse.Camp.VILLAGE
	var tour := [PRE.position, Vector2(PRE.end.x, PRE.position.y), PRE.end, Vector2(PRE.position.x, PRE.end.y)]
	for k in 4:
		var a: Vector2 = tour[k]
		var b: Vector2 = tour[(k + 1) % 4]
		var n := roundi(a.distance_to(b) / 5.0)
		for i in n:
			var p := a.lerp(b, (i + 0.5) / n)
			if k == 0 and absf(p.x + 23.0) < 4.0:  # Le portail du pré, face à la grange, est resté ouvert.
				continue
			village.call(m._objet("pature", p.x, p.y, PI / 2 if k % 2 else 0.0))
	for a: Array in [["botte", -37, 42, 0.3], ["botte", -34.6, 41.4, 1.3], ["botte", -36, 39.2, 2.0], ["botte", -50, 72, 0.6], ["botte", -30, 92, 1.9], ["botte", -12, 88, 0.2], ["tacot", -11.0, 37.0, 0.9], ["caisse", -13.4, 30.0, 0.3], ["caisse", -13.0, 31.5, 0.9]]:
		village.call(m._objet(a[0], a[1], a[2], a[3]))
	for a: Array in [[-62, 92, 0], [-40, 76, 1], [-62, 58, 2], [-58, 26, 0], [-62, 34, 1], [6.5, 88, 2], [16, 90, 0], [30, 92, 1], [44, 88, 2], [58, 78, 0], [-6, 103, 1]]:
		m._objet("arbre", a[0], a[1], a[0] * 1.7, "", Village.FLEURS[2] if a[2] == 2 else Color.TRANSPARENT)
	m._objet("direction", 5.0, 27.0, -0.25).ecris("Le hameau, tout droit\nEssuyez vos pieds", "La ferme de Gaston")
	m._objet("agglo", 6.2, 61.0, PI - 0.2).ecris("Après, c'est du carton.", "Fin du monde")


func _ready() -> void:
	_seme()
	_abreuvoir()
	for v: Array in VACHES:
		var n := Vache.new()
		n.position = Vector3(v[0], monde.hauteur(v[0], v[1]), v[1])
		n.rotation.y = v[2]
		n.scale = Vector3.ONE * 1.25
		add_child(n)
		_vaches.append(n)
		for g: Node in n.get_children():
			if g is GeometryInstance3D:
				g.visibility_range_end = 130.0


static func _mais() -> ArrayMesh:
	if _forme == null:
		var f := Formes.new()
		f.cylindre(0.07, 0.04, 2.3, Vector3(0, 1.15, 0), Color(0.5, 0.72, 0.28), Vector3.ZERO, 3)
		for k in 5:  # Des feuilles qui retombent, une de chaque côté.
			var a := k * 2.5
			var d := Vector3(cos(a), 0, sin(a))
			var l := d.cross(Vector3.UP) * 0.17
			var y := 0.45 + 0.36 * k
			var c := Color(0.36, 0.68, 0.26) if k % 2 else Color(0.46, 0.76, 0.3)
			f.triangle(Vector3(0, y, 0) - l, d * 0.45 + Vector3.UP * (y + 0.42), Vector3(0, y, 0) + l, c)
			f.triangle(d * 0.45 + Vector3.UP * (y + 0.42) - l, d * 0.95 + Vector3.UP * (y + 0.05), d * 0.45 + Vector3.UP * (y + 0.42) + l, c)
		f.cylindre(0.1, 0.07, 0.42, Vector3(0.1, 1.35, 0.04), Color(1.0, 0.8, 0.24), Vector3(0, 0, -0.3), 5)
		f.cylindre(0.02, 0.1, 0.4, Vector3(0, 2.45, 0), Color(0.9, 0.76, 0.42), Vector3.ZERO, 4)
		_forme = f.maillage(false)
		var mat := Formes.materiau_sans_trait().duplicate()
		_forme.surface_set_material(0, mat)
	return _forme


## Un carré de douze mètres par dessin : on n'envoie que ceux qu'on a devant soi, et de loin de simples rangs.
func _seme() -> void:
	var r := RandomNumberGenerator.new()
	r.seed = 77
	var nx := ceili(MAIS.size.x / CARRE)
	var nz := ceili(MAIS.size.y / CARRE)
	for b in nx * nz:
		var c := Rect2(MAIS.position + Vector2(b % nx, b / nx) * CARRE, Vector2.ONE * CARRE).intersection(MAIS)
		var places: Array[Transform3D] = []
		for i in range(ceili(c.position.x / PAS.x), ceili(c.end.x / PAS.x)):
			for j in range(ceili(c.position.y / PAS.y), ceili(c.end.y / PAS.y)):
				var p := Vector2(i * PAS.x + r.randf_range(-0.16, 0.16), j * PAS.y + r.randf_range(-0.2, 0.2))
				_plants[Vector2i(i, j)] = [b, places.size(), p]
				places.append(Transform3D(Basis.from_euler(Vector3(r.randf_range(-0.07, 0.07), r.randf() * TAU, r.randf_range(-0.07, 0.07))).scaled(Vector3.ONE * r.randf_range(0.9, 1.15)), Vector3(p.x, monde.hauteur(p.x, p.y), p.y)))
		var m := MultiMesh.new()
		m.transform_format = MultiMesh.TRANSFORM_3D
		m.mesh = _mais()
		m.instance_count = places.size()
		for k in places.size():
			m.set_instance_transform(k, places[k])
		_lots.append(m)
		var n := MultiMeshInstance3D.new()
		n.multimesh = m
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.visibility_range_end = LOIN
		add_child(n)
		# De loin : des rangs dentelés, verts en bas, dorés en haut, avec la terre entre eux.
		var loin := Formes.new()
		for i in range(ceili(c.position.x / RANG), ceili(c.end.x / RANG)):
			var x := i * RANG
			var avant := Vector3(x, monde.hauteur(x, c.position.y) + 2.2, c.position.y)
			var z := c.position.y
			while z < c.end.y - 0.1:
				z = minf(z + 3.0, c.end.y)
				var apres := Vector3(x, monde.hauteur(x, z) + r.randf_range(1.9, 2.8), z)
				for cote: float in [-1.0, 1.0]:
					var large := Vector3(0.62 * cote, 0, 0)
					var bas := [avant + large - Vector3.UP * 2.3, apres + large - Vector3.UP * 2.3]
					var mi := [avant + large * 0.55 - Vector3.UP * 0.7, apres + large * 0.55 - Vector3.UP * 0.7]
					_pan(loin, bas[0], bas[1], mi[1], mi[0], cote, Color(0.4, 0.68, 0.27))
					_pan(loin, mi[0], mi[1], apres, avant, cote, Color(0.84, 0.74, 0.36))
				avant = apres
		var masse := loin.noeud(false)
		masse.visibility_range_begin = LOIN
		masse.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(masse)


func _pan(f: Formes, a: Vector3, b: Vector3, c: Vector3, d: Vector3, cote: float, teinte_: Color) -> void:
	if cote < 0.0:
		f.triangle(a, c, b, teinte_)
		f.triangle(a, d, c, teinte_)
	else:
		f.triangle(a, b, c, teinte_)
		f.triangle(a, c, d, teinte_)


## Une baignoire, évidemment.
func _abreuvoir() -> void:
	var f := Formes.new()
	var p := Vector3(-30, monde.hauteur(-30, 57), 57)
	f.boite(Vector3(3.4, 0.9, 1.5), p + Vector3.UP * 0.65, Color(0.98, 0.97, 1.0)).boite(Vector3(3.0, 0.1, 1.1), p + Vector3.UP * 1.08, Color(0.45, 0.8, 0.95))
	for u: Vector2 in [Vector2(-1.4, -0.5), Vector2(1.4, -0.5), Vector2(-1.4, 0.5), Vector2(1.4, 0.5)]:
		f.boite(Vector3(0.24, 0.4, 0.24), p + Vector3(u.x, 0.1, u.y), Color(1.0, 0.78, 0.3))
	f.cylindre(0.07, 0.07, 0.9, p + Vector3(1.6, 1.4, 0), Color(0.75, 0.78, 0.86), Vector3.ZERO, 6).cylindre(0.07, 0.07, 0.5, p + Vector3(1.38, 1.82, 0), Color(0.75, 0.78, 0.86), Vector3(0, 0, PI / 2), 6)
	var n := f.noeud()
	n.visibility_range_end = 150.0
	add_child(n)


## Ce qui passe dans le maïs le couche ; les vaches regardent passer.
func _process(dt: float) -> void:
	var h := monde.heros
	if h.position.z < 0.0 or h.position.x > 90.0:
		return
	_repos -= dt
	var v := Vector2(h.velocity.x, h.velocity.z)
	if MAIS.grow(1.5).has_point(Vector2(h.position.x, h.position.z)) and v.length() > 1.0 and h.position.y < monde.hauteur(h.position.x, h.position.z) + 1.9:
		var n := _touche(h.position, 1.3 if h.planche.active else 0.75, v.normalized())
		if n > 0 and _repos <= 0.0:
			_repos = 0.14
			monde.destruction.debris(h.position + Vector3.UP * 1.4, Color(0.5, 0.76, 0.3), Vector3(randf_range(-2, 2), randf_range(2, 4), randf_range(-2, 2)))
			Jeu.son("casse", -16.0, 1.7)
	for n in _vaches:
		n.relevee = n.position.distance_to(h.position) < 9.0


## Un coup dans le maïs : tout saute. Renvoie combien de plants ont éclaté.
func frappe(centre: Vector3, rayon: float) -> int:
	if not MAIS.grow(rayon).has_point(Vector2(centre.x, centre.z)) or centre.y - rayon > monde.hauteur(centre.x, centre.z) + 2.4:
		return 0
	var n := _touche(centre, rayon, Vector2.ZERO)
	for k in mini(n, 16):
		monde.destruction.debris(centre + Vector3(randf_range(-1, 1), 0.3, randf_range(-1, 1)) * rayon * 0.7, Color(1.0, 0.97, 0.82) if k % 3 else Color(1.0, 0.82, 0.3), Vector3(randf_range(-4, 4), randf_range(6, 12), randf_range(-4, 4)))
	if n > 3:
		monde.destruction.texte(centre + Vector3.UP * 2.0, ["POP !", "POP POP !", "POP-CORN !"].pick_random(), Color(1.0, 0.93, 0.6), 1.0)
	return n


## Couche les plants dans ce sens, ou les arrache s'il n'y en a pas.
func _touche(p: Vector3, r: float, sens: Vector2) -> int:
	var n := 0
	for i in range(floori((p.x - r) / PAS.x), ceili((p.x + r) / PAS.x) + 1):
		for j in range(floori((p.z - r) / PAS.y), ceili((p.z + r) / PAS.y) + 1):
			var c: Variant = _plants.get(Vector2i(i, j))
			if c == null or c[2].distance_to(Vector2(p.x, p.z)) > r:
				continue
			_plants.erase(Vector2i(i, j))
			n += 1
			var base := Basis(Vector3.UP, i * 1.7 + j)
			if sens == Vector2.ZERO:
				base = base.scaled(Vector3(1, 0.1, 1))
			else:
				base = Basis(Vector3(sens.y, 0, -sens.x).rotated(Vector3.UP, 0.3 * sin(i * 3.1 + j)), 1.42) * base
			_lots[c[0]].set_instance_transform(c[1], Transform3D(base, Vector3(c[2].x, monde.hauteur(c[2].x, c[2].y) + 0.04, c[2].y)))
	return n
