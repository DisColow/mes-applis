class_name Vallon
extends RefCounted
## Le vallon derrière le hameau : là où commençait autrefois la ville, il n'y a plus qu'un sentier, des bosquets et des
## buttes qui le cachent d'un virage à l'autre. NORMA n'y a posé que deux agences et une antenne. Tout au bout, un col mène
## aux collines d'automne : une deuxième entrée dans la Grande Plaine. Ici : son relief, son sentier, ses couleurs, ses objets.

const SUD := -70.0  ## Le hameau s'arrête là.
const COL := -262.0  ## Le col du nord, vers la plaine.
const TERRE := Color(0.93, 0.76, 0.5)
const SENTIER: Array[Vector2] = [Vector2(0, -66), Vector2(3, -80), Vector2(0, -99), Vector2(-6, -118), Vector2(-11, -138), Vector2(-16, -158), Vector2(-6, -178),
	Vector2(8, -198), Vector2(12, -220), Vector2(2, -242), Vector2(2, -262), Vector2(-8, -284)]
## Du sentier vers les passages fermés de l'ouest, et vers le col.
const BRANCHES: Array[Array] = [[Vector2(0, -99), Vector2(-26, -109), Vector2(-60, -104)], [Vector2(-6, -178), Vector2(-32, -182), Vector2(-60, -178)],
	[Vector2(12, -220), Vector2(-20, -228), Vector2(-60, -224)], [Vector2(-8, -284), Vector2(-34, -280), Vector2(-60, -284)],
	[Vector2(2, -262), Vector2(30, -258), Vector2(66, -262)]]
const MARE := Vector2(26, -286)


static func _au_chemin(p: Vector2) -> float:
	var d := INF
	for k in SENTIER.size() - 1:
		d = minf(d, p.distance_squared_to(Geometry2D.get_closest_point_to_segment(p, SENTIER[k], SENTIER[k + 1])))
	for b in BRANCHES:
		for k in b.size() - 1:
			d = minf(d, p.distance_squared_to(Geometry2D.get_closest_point_to_segment(p, b[k], b[k + 1])))
	return sqrt(d)


## Des buttes de part et d'autre du sentier : on ne voit jamais plus loin que le virage suivant.
static func hauteur(x: float, z: float, avant: float) -> float:
	if z > SUD:
		return avant
	var d := _au_chemin(Vector2(x, z))
	var butte := 5.2 + 3.4 * sin(x * 0.083 + z * 0.041) + 2.6 * sin(z * 0.112 - x * 0.05)
	var y := 0.6 + 0.5 * sin(z * 0.06) + maxf(butte, 0.5) * smoothstep(4.5, 23.0, d) + avant * 0.6 * smoothstep(8.0, 26.0, d)
	y = lerpf(y, 0.35, smoothstep(13.0, 6.0, Vector2(x, z).distance_to(MARE)))
	y *= smoothstep(64.0, 47.0, absf(x)) * smoothstep(-316.0, -298.0, z)
	return lerpf(avant, y, smoothstep(SUD, -90.0, z))


## Le vert du hameau tourne peu à peu au doré : au bout, c'est déjà l'automne.
static func couleur(_x: float, z: float) -> Color:
	var c := Color(0.66, 0.83, 0.36).lerp(Color(0.46, 0.78, 0.4), smoothstep(-85.0, -130.0, z))
	return c.lerp(Color(0.93, 0.76, 0.36), smoothstep(-205.0, -275.0, z))


static func trace(sol: Sol) -> void:
	sol.ruelle(Plaine.spline(SENTIER, false, 7.0), 2.3, 0.045, TERRE)
	for b in BRANCHES:
		sol.ruelle(Plaine.spline(b, false, 7.0), 1.6, 0.04, TERRE.darkened(0.05))


## Ce qui pousse et ce qui traîne : des bosquets serrés, avec de l'espace entre eux.
static func meuble(m: Monde) -> void:
	var r := RandomNumberGenerator.new()
	r.seed = 4321
	for b: Array in [[-31, -86, 5, 0], [37, -92, 6, 0], [-41, -134, 6, 1], [22, -121, 4, 0], [38, -146, 7, 1], [10, -170, 3, 1], [-34, -157, 5, 1],
			[36, -188, 6, 1], [-24, -204, 5, 2], [44, -224, 6, 2], [-42, -252, 6, 2], [20, -243, 3, 2], [-28, -300, 5, 2], [46, -296, 5, 2]]:
		for k: int in b[2]:
			var p := Vector2(b[0], b[1]) + Vector2.from_angle(k * 2.4 + b[0]) * 2.9 * sqrt(k + 0.4)
			if absf(p.x) > 54.0 or _au_chemin(p) < 4.0 or Passages.devant(p.x, p.y):
				continue
			var roux: bool = b[3] == 2 or (b[3] == 1 and k % 3 == 0)
			m._objet("arbre" if roux or k % 2 else "sapin", p.x, p.y, r.randf() * TAU, "", Contrees.ROUX[k % 3] if roux else Color.TRANSPARENT)
	# De quoi se cacher autour des agences et de l'antenne : chaque combat a au moins deux abris à portée.
	for a: Array in [["barriere", -4.6, -88.0], ["sacs", 5.4, -92.0], ["benne", 6.2, -106.0], ["barriere", -5.0, -111.0], ["sacs", -14.0, -127.0], ["barriere", 5.5, -128.0], ["benne", -17.0, -146.0]]:
		m._objet(a[0], a[1], a[2], r.randf_range(-0.3, 0.3))
	m._objet("tacot", 7.0, -84.0, 0.25)
	m._objet("fourgon", -8.4, -106.0, -0.2)
	for a: Array in [[-24, -176], [-26, -180], [25, -206], [28, -203], [-14, -236], [-17, -239]]:
		m._objet("botte", a[0], a[1], r.randf() * TAU)
	m._objet("agglo", -6.4, -74.0, 0.3).ecris("0 dégât depuis 412 jours", "VALLON")
	m._objet("direction", 6.0, -257.0, -0.5).ecris("Collines d'automne\nLe raccourci", "Grande Plaine")
	m._objet("direction", -3.0, -166.0, 0.2).ecris("La ville a déménagé.\nBon débarras.", "Vallon")
