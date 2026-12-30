class_name Pont
extends Structure
## Un pont sur lequel on marche, on roule et on se bat, et qui cède si on tape trop dedans : il tombe tout droit et éclate.

const GRAVITE := 17.0

var tabliers: Array[Array] = []  ## [début, fin, demi-largeur], pour savoir où est le tablier.
var _chute := 0.0


func _init() -> void:
	super()
	collision_layer = COUCHE | 1  # Contrairement à une planche d'échafaudage, la planche volante doit le sentir.


## Un barreau d'un point à un autre.
static func barre(f: Formes, a: Vector3, b: Vector3, gros: Vector2, coul: Color) -> void:
	var m := BoxMesh.new()
	m.size = Vector3(gros.x, gros.y, a.distance_to(b))
	f.ajoute(m, _vers(a, b), coul)


static func _vers(a: Vector3, b: Vector3) -> Transform3D:
	var d := (b - a).normalized()
	return Transform3D(Basis.looking_at(d, Vector3.UP if absf(d.y) < 0.98 else Vector3.RIGHT), (a + b) * 0.5)


## Un bout de tablier : solide, dessiné ou pas. a et b sont sur le dessus.
func _tablier(a: Vector3, b: Vector3, large: float, epais: float, coul := Color.TRANSPARENT) -> void:
	var bas := Vector3.DOWN * epais * 0.5
	var c := CollisionShape3D.new()
	var s := BoxShape3D.new()
	s.size = Vector3(large, epais, a.distance_to(b) + 0.05)
	c.shape = s
	c.transform = _vers(a + bas, b + bas)
	add_child(c)
	_boites.append(AABB(a, Vector3.ZERO).expand(b).grow(epais))
	var travers := (b - a).cross(Vector3.UP).normalized().abs() * large * 0.5
	_boites[-1] = AABB(_boites[-1].position - travers, _boites[-1].size + travers * 2.0)
	tabliers.append([a, b, large * 0.5])
	_points.append((a + b) * 0.5)
	if coul.a > 0.0:
		barre(_forme, a + bas, b + bas, Vector2(large, epais), coul)


## La hauteur du tablier à cet endroit du monde, ou -INF.
func dessus(x: float, z: float) -> float:
	if tombe:
		return -INF
	var p := Vector2(x - position.x, z - position.z)
	for d in tabliers:
		var a := Vector2(d[0].x, d[0].z)
		var ab := Vector2(d[1].x, d[1].z) - a
		var t := (p - a).dot(ab) / ab.length_squared()
		if t >= 0.0 and t <= 1.0 and p.distance_to(a + ab * t) <= d[2]:
			return position.y + lerpf(d[0].y, d[1].y, t)
	return -INF


## Une règle d'écolier en bois au-dessus du ravin, calée sur des crayons.
static func regle(large: float) -> Pont:
	var p := Pont.new()
	p.pv = 34.0
	p.gain = 15
	p.teintes = [Color(1.0, 0.8, 0.36), Color(0.9, 0.6, 0.3), Color(0.95, 0.35, 0.3)]
	var bois := Color(1.0, 0.82, 0.42)
	var a := Vector3(0, 4.28, 6.4)
	var b := Vector3(0, 6.08, -6.4)
	for k in 4:
		p._tablier(a.lerp(b, k / 4.0), a.lerp(b, (k + 1) / 4.0), large, 0.45)
	barre(p._forme, a + Vector3.DOWN * 0.22, b + Vector3.DOWN * 0.22, Vector2(large, 0.45), bois)
	var encre := Color(0.2, 0.15, 0.24)
	for k in range(1, 64):  # Les millimètres, d'un seul côté.
		var ici := a.lerp(b, k / 64.0) + Vector3.UP * 0.015
		var l := 1.5 if k % 10 == 0 else (1.05 if k % 5 == 0 else 0.6)
		p._forme.boite(Vector3(l, 0.02, 0.045), ici + Vector3(large * 0.5 - l * 0.5 - 0.02, 0, 0), encre, Vector3(atan2(1.8, 12.8), 0, 0))
	for s: float in [-1.0, 1.0]:
		barre(p._forme, a + Vector3(s * large * 0.5, -0.1, 0), b + Vector3(s * large * 0.5, -0.1, 0), Vector2(0.1, 0.5), Color(0.78, 0.8, 0.86))  # La lame de métal.
		var teintes := [Color(0.93, 0.3, 0.28), Color(0.24, 0.62, 0.66), Color(0.98, 0.68, 0.2), Color(0.42, 0.66, 0.36)]
		var tetes: Array[Vector3] = []
		for k in 4:  # Des crayons de couleur en guise de poteaux.
			var pied := a.lerp(b, 0.04 + 0.92 * k / 3.0) + Vector3(s * (large * 0.5 + 0.12), 0, 0)
			crayon(p._forme, pied + Vector3.DOWN * 0.6, pied + Vector3.UP * 1.35, 0.15, teintes[(k + (1 if s > 0.0 else 0)) % 4])
			tetes.append(pied + Vector3.UP * 0.85)
		for k in 3:
			Village._corde(p._forme, tetes[k], tetes[k + 1], 0.3, 0.05, Color(0.93, 0.9, 0.82), 5)
		for z: float in [-2.1, 2.1]:  # Et deux gros crayons croisés, dessous.
			crayon(p._forme, Vector3(-s * 2.4, -2.7, z), Vector3(s * 2.2, 5.0 - z * 0.14, z + 0.25 * s), 0.3, teintes[2 if s > 0.0 else 0])
	p._fini()
	for k in range(1, 7):
		var l := Label3D.new()
		l.text = str(k)
		l.font = load("res://polices/LilitaOne.ttf")
		l.font_size = 96
		l.pixel_size = 0.0085
		l.modulate = encre
		l.outline_size = 0
		l.position = a.lerp(b, k * 10 / 64.0) + Vector3(large * 0.5 - 2.1, 0.03, 0)
		l.rotation = Vector3(-PI / 2 + atan2(1.8, 12.8), 0, 0)
		l.visibility_range_end = 45.0
		p._modele.add_child(l)
	return p


static func crayon(f: Formes, a: Vector3, b: Vector3, r: float, coul: Color) -> void:
	var d := (b - a).normalized()
	for t: Array in [[a, b, r, r, coul], [b, b + d * r * 2.2, r, r * 0.35, Color(1.0, 0.85, 0.62)], [b + d * r * 2.2, b + d * r * 3.2, r * 0.35, 0.0, coul.darkened(0.2)]]:
		var m := CylinderMesh.new()
		m.bottom_radius = t[2]
		m.top_radius = t[3]
		m.height = t[0].distance_to(t[1])
		m.radial_segments = 6
		m.rings = 0
		f.ajoute(m, Transform3D(Basis(Quaternion(Vector3.UP, d)), (t[0] + t[1]) * 0.5), t[4])


## Une passerelle de bâtons de glace pendue à des ficelles, d'un point à un autre. Elle se creuse au milieu.
static func passerelle(a: Vector3, b: Vector3) -> Pont:
	const LARGE := 2.6
	const MOU := 1.7
	var p := Pont.new()
	p.pv = 16.0
	p.gain = 25
	p.teintes = [Color(0.96, 0.8, 0.55), Color(0.9, 0.7, 0.45), Color(0.93, 0.9, 0.82)]
	for k in 10:
		p._tablier(Village._creux(a, b, k / 10.0, MOU), Village._creux(a, b, (k + 1) / 10.0, MOU), LARGE, 0.2)
	var n := int(a.distance_to(b) / 0.72)
	var taches := [Color(0.95, 0.4, 0.45), Color(1.0, 0.7, 0.3), Color(0.5, 0.75, 0.4)]
	var cote := (b - a).cross(Vector3.UP).normalized()
	for k in n:
		var ici := Village._creux(a, b, (k + 0.5) / n, MOU) + Vector3.DOWN * 0.07
		var bout := cote * LARGE * (0.5 + 0.03 * (k % 3))
		barre(p._forme, ici - bout, ici + bout, Vector2(0.56, 0.12), Color(0.97, 0.82, 0.58).darkened(0.05 * (k % 3)))
		if k % 4 == 1:  # Il reste un peu de sirop.
			barre(p._forme, ici + bout * 0.35, ici + bout * 1.02, Vector2(0.57, 0.13), taches[(k / 4) % 3])
	for s: float in [-1.0, 1.0]:
		var c := cote * s * (LARGE * 0.5 + 0.05)
		Village._corde(p._forme, a + c + Vector3.UP * 1.25, b + c + Vector3.UP * 1.25, MOU, 0.06, Color(0.93, 0.35, 0.32), 20)
		for k in range(1, 20):
			var ici := Village._creux(a, b, k / 20.0, MOU) + c
			barre(p._forme, ici, ici + Vector3.UP * 1.25, Vector2(0.05, 0.05), Color(0.93, 0.9, 0.82))
		for q: Vector3 in [a, b]:
			crayon(p._forme, q + c + Vector3.DOWN * 0.5, q + c + Vector3.UP * 1.7, 0.17, Color(0.24, 0.62, 0.66))
	p._fini()
	return p


func s_ecroule(_vers_: Vector3) -> void:
	if tombe:
		return
	tombe = true
	collision_layer = 0
	monde.gagne_xp(gain)
	monde.destruction.texte(global_position + _points[_points.size() / 2] + Vector3.UP * 2.0, "CRAAAC !", Color(1, 0.8, 0.3), 2.0)
	Jeu.son("casse", 3.0, 0.5)


func _physics_process(dt: float) -> void:
	if not tombe:
		if appui and (appui.souche or appui.detruit):
			s_ecroule(Vector3.ZERO)
		return
	_t += dt
	_chute += GRAVITE * dt
	position.y -= _chute * dt
	_modele.rotation.z = 0.05 * sin(_t * 19.0)
	var p := position + _points[_points.size() / 2]
	if p.y < monde.hauteur(p.x, p.z) + 1.0 or _t > 4.0:
		_eclate()
