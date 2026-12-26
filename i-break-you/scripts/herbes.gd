class_name Herbes
extends MultiMeshInstance3D
## Touffes d'herbe autour du héros. Une seule petite grille le suit partout : les touffes qu'il
## laisse derrière lui sont replacées devant. Leur place ne dépend que de l'endroit.

const CASE := 3.2  ## Une touffe au plus par case, en mètres.
const COTE := 28  ## Cases par côté de la grille.

var monde: Monde
var _posees: Array[Vector2i] = []  ## Case du monde affichée à chaque place de la grille.
var _routes := {}  ## Cases de la plaine où passe une route.
var _centre := Vector2i(99999, 0)


func _ready() -> void:
	var f := Formes.new()
	for k in 7:
		var a := k * 2.4
		var pied := Vector3(cos(a), 0, sin(a)) * (0.06 + 0.045 * k)
		var large := Vector3(-sin(a), 0, cos(a)) * 0.075
		var bout := pied * 2.1 + Vector3.UP * (0.62 - 0.05 * k)
		f.triangle(pied - large, bout, pied + large, Color.WHITE.darkened(0.12 * (k % 3)))
	multimesh = MultiMesh.new()
	multimesh.transform_format = MultiMesh.TRANSFORM_3D
	multimesh.use_colors = true
	multimesh.mesh = f.maillage(false)
	multimesh.instance_count = COTE * COTE
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/herbe.gdshader")
	m.set_shader_parameter("portee", CASE * (COTE / 2 - 1))
	material_override = m
	cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	custom_aabb = AABB(Vector3(-600, -60, -600), Vector3(1200, 160, 1200))  # Toujours autour du héros, donc toujours à dessiner.
	_posees.resize(COTE * COTE)
	refait()
	for pts: PackedVector2Array in [monde.plaine.route_boucle, monde.plaine._acces()]:
		for p in pts:
			var c := Vector2i((p / CASE).floor())
			for i in range(-3, 4):
				for j in range(-3, 4):
					var v := c + Vector2i(i, j)
					if (Vector2(v) * CASE + Vector2.ONE * CASE * 0.5).distance_to(p) < 8.0:
						_routes[v] = true


func _process(_dt: float) -> void:
	var h := monde.heros.position
	(material_override as ShaderMaterial).set_shader_parameter("centre", h)
	var c := Vector2i(floori(h.x / CASE), floori(h.z / CASE))
	if c == _centre:
		return
	_centre = c
	for i in range(c.x - COTE / 2, c.x + COTE / 2):
		for j in range(c.y - COTE / 2, c.y + COTE / 2):
			_pose(Vector2i(i, j))


## Tout se replace : la grille vient de bouger, ou le sol vient de s'ouvrir.
func refait() -> void:
	_centre = Vector2i(99999, 0)
	_posees.fill(Vector2i(99999, 0))


func _pose(v: Vector2i) -> void:
	var k := posmod(v.x, COTE) + posmod(v.y, COTE) * COTE
	if _posees[k] == v:
		return
	_posees[k] = v
	multimesh.set_instance_transform(k, _place(v, k))


func _place(v: Vector2i, k: int) -> Transform3D:
	var rien := Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO)
	var r := hash(v)
	if r % 100 < 38:
		return rien
	var x := (v.x + 0.15 + 0.7 * ((r >> 8) % 100) / 100.0) * CASE
	var z := (v.y + 0.15 + 0.7 * ((r >> 16) % 100) / 100.0) * CASE
	var sol := _couleur_sol(x, z, v)
	if sol.a == 0.0:
		return rien
	multimesh.set_instance_color(k, sol)
	var t := Basis(Vector3.UP, r % 628 / 100.0).scaled(Vector3.ONE * (0.75 + 0.6 * ((r >> 4) % 100) / 100.0))
	return Transform3D(t, Vector3(x, monde.hauteur(x, z) - 0.03, z))


## Couleur de la touffe, ou transparent là où l'herbe ne pousse pas.
func _couleur_sol(x: float, z: float, v: Vector2i) -> Color:
	var c := Color.TRANSPARENT
	if x > Plaine.X0:
		if x > Plaine.X1 or z < Plaine.Z1 or z > Plaine.Z0 or _routes.has(v) or monde.plaine.trou(x, z) > 0.2:
			return c
		c = monde.plaine.couleur(x, monde.hauteur(x, z), z)
		if c.g < c.r or c.g < c.b:  # Sable, neige ou roche.
			return Color.TRANSPARENT
	else:
		if x < Sol.X0 + 2.0 or z > Sol.Z0 - 2.0 or z < Monde.VILLE_Z or absf(monde.sol.hauteur(x, z)) > 0.1 or monde.sol.sur_route(x, z):
			return c
		for b in monde.batiments:
			if b.boite_englobante().grow(0.5).has_point(Vector3(x, 0.5, z)):
				return c
		c = monde.sol._herbe(x, z)
	return Color(c.r * 0.62, c.g * 0.84, c.b * 0.6)
