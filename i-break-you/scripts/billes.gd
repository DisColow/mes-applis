class_name Billes
extends Node3D
## Des boules de gomme qui jaillissent d'un distributeur cassé et rebondissent partout. Un coup les renvoie.

const NOMBRE := 64
const R := 0.5
const VIE := 10.0

var monde: Node
var _corps: Array[RigidBody3D] = []
var _multi := MultiMesh.new()
var _t := 0.0


func repands(ici: Vector3) -> void:
	_multi.transform_format = MultiMesh.TRANSFORM_3D
	_multi.use_colors = true
	_multi.mesh = Formes.new().lisse().boule(Vector3.ONE * R, Vector3.ZERO, Color.WHITE, 6, 4).maillage()
	_multi.instance_count = NOMBRE
	var n := MultiMeshInstance3D.new()
	n.multimesh = _multi
	n.material_override = Formes.materiau()
	n.custom_aabb = AABB(ici - Vector3.ONE * 60.0, Vector3.ONE * 120.0)
	n.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF
	add_child(n)
	var forme := SphereShape3D.new()
	forme.radius = R
	var gomme := PhysicsMaterial.new()
	gomme.bounce = 0.82
	gomme.friction = 0.3
	for k in NOMBRE:
		var c := RigidBody3D.new()
		var s := CollisionShape3D.new()
		s.shape = forme
		c.add_child(s)
		c.mass = 1.0
		c.collision_layer = 16
		c.collision_mask = 1 | 2 | 4
		c.physics_material_override = gomme
		var a := k * 2.4
		var r := 2.6 * sqrt(float(k) / NOMBRE)
		c.position = ici + Vector3(cos(a) * r, randf_range(0, 2.5), sin(a) * r)
		c.linear_velocity = Vector3(cos(a), 0, sin(a)) * randf_range(4, 13) + Vector3.UP * randf_range(5, 15)
		add_child(c)
		_corps.append(c)
		_multi.set_instance_color(k, Color.from_hsv(fposmod(k * 0.29 + k / 7 * 0.13, 1.0), 0.72, 1.0))
		_multi.set_instance_transform(k, c.transform)
	monde.destruction.texte(ici + Vector3.UP * 4.0, "BOING BOING BOING !", Color(1.0, 0.55, 0.8), 2.8)
	monde.destruction.poussiere(ici, 3.0, Color(1.0, 0.8, 0.9))
	monde.secousse(ici, 0.6)
	Jeu.son("boing", 2.0, 0.8)
	monde.billes.append(self)


func frappe(centre: Vector3, rayon: float, elan: Vector3) -> int:
	var n := 0
	for c in _corps:
		if c.position.distance_to(centre) < rayon + R:
			c.sleeping = false
			c.linear_velocity = elan * randf_range(0.8, 1.6) + Vector3(randf_range(-3, 3), randf_range(5, 10), randf_range(-3, 3))
			n += 1
	return n


func _physics_process(dt: float) -> void:
	_t += dt
	var petit := clampf((VIE - _t) / 1.2, 0.0, 1.0)
	var pas := Engine.get_physics_frames()
	for k in _corps.size():
		var c := _corps[k]
		_multi.set_instance_transform(k, Transform3D(c.basis * petit, c.position))
		if (k + pas) % 8 == 0 and c.linear_velocity.y > 5.0 and c.position.y < monde.sol_sous(c.position) + 1.2 and randf() < 0.12:
			Jeu.son("boing", -14.0, randf_range(1.2, 1.9))
	if pas % 6 == 0:  # Une boule de gomme en pleine tête, ça bouscule.
		for e: Ennemi in monde.ennemis.duplicate():
			if not e.vole and e.global_position.distance_to(monde.heros.global_position) < 40.0:
				for c in _corps:
					if c.linear_velocity.length() > 6.0 and c.position.distance_to(e.global_position + Vector3.UP) < 1.4:
						e.encaisse(5.0, c.linear_velocity.limit_length(9.0) + Vector3.UP * 4.0)
						break
	if _t > VIE:
		monde.billes.erase(self)
		queue_free()
