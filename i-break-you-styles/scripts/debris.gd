class_name Debris
extends Node3D
## Débris physiques, pans de mur, poussière et onomatopées. Même budget que le jeu : 400 débris.

const MAX := 400
const PAR_IMAGE := 26

var zone: Zone
var style := 0
var actifs := 0
var _corps: Array[RigidBody3D] = []
var _ages := PackedFloat32Array()
var _tailles: Array[Vector3] = []
var _multi := MultiMesh.new()
var _dessin := MultiMeshInstance3D.new()
var _suivant := 0
var _quota := 0
var _nuages: Array[CPUParticles3D] = []
var _nuage := 0
var _file: Array[Morceau] = []


func _ready() -> void:
	_multi.transform_format = MultiMesh.TRANSFORM_3D
	_multi.use_colors = true
	_multi.mesh = Modeles.debris(0)
	_multi.instance_count = MAX
	_dessin.multimesh = _multi
	_dessin.custom_aabb = AABB(Vector3(-90, -10, -90), Vector3(180, 80, 180))
	add_child(_dessin)
	for i in MAX:
		var c := RigidBody3D.new()
		var t := Vector3(randf_range(0.5, 1.0), randf_range(0.4, 0.8), randf_range(0.5, 1.0))
		var f := CollisionShape3D.new()
		var b := BoxShape3D.new()
		b.size = t
		f.shape = b
		c.add_child(f)
		c.mass = 4.0
		c.collision_layer = 16
		c.collision_mask = 1 | 2 | 4 | 16
		c.process_mode = PROCESS_MODE_DISABLED
		c.position = Vector3(0, -50, 0)
		add_child(c)
		_corps.append(c)
		_tailles.append(t)
		_ages.append(-1.0)
		_multi.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
	for i in 8:
		var p := CPUParticles3D.new()
		p.emitting = false
		p.one_shot = true
		p.amount = 14
		p.lifetime = 1.3
		p.explosiveness = 0.95
		p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
		p.direction = Vector3.UP
		p.spread = 85.0
		p.gravity = Vector3(0, 1.0, 0)
		p.damping_min = 3.0
		p.damping_max = 5.0
		var courbe := Curve.new()
		courbe.add_point(Vector2(0, 0.3))
		courbe.add_point(Vector2(0.25, 1))
		courbe.add_point(Vector2(1, 0))
		p.scale_amount_curve = courbe
		add_child(p)
		_nuages.append(p)


func habille(s: int) -> void:
	style = s
	_multi.mesh = Modeles.debris(s)
	_dessin.material_override = Styles.matiere(s)
	for p in _nuages:
		p.amount = 34 if s == Styles.VOXEL else 14
		p.mesh = Modeles.bouffee(s)
		p.material_override = Styles.matiere(s)
	vide()


func vide() -> void:
	for i in MAX:
		_range(i)
	for m in _file:
		m.queue_free()
	_file.clear()
	for n in get_children():
		if n is Morceau:
			n.queue_free()


func _range(i: int) -> void:
	_ages[i] = -1.0
	_corps[i].process_mode = PROCESS_MODE_DISABLED
	_corps[i].position = Vector3(0, -50, 0)
	_multi.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))


func _process(dt: float) -> void:
	_quota = PAR_IMAGE
	actifs = 0
	for i in MAX:
		if _ages[i] < 0.0:
			continue
		_ages[i] += dt
		if _ages[i] > 9.0:
			_range(i)
			continue
		actifs += 1
		var t := _corps[i].transform
		var e := _tailles[i]
		if style == Styles.VOXEL:  # Des cubes, toujours des cubes.
			e = Vector3.ONE * (e.x + e.y + e.z) / 3.0
		t.basis = t.basis.scaled_local(e * clampf((9.0 - _ages[i]) * 1.5, 0.01, 1.0))
		_multi.set_instance_transform(i, t)


func _physics_process(_dt: float) -> void:
	if not _file.is_empty():
		_eclate(_file.pop_front())


func lance(pos: Vector3, coul: Color, vitesse: Vector3) -> void:
	if _quota <= 0:
		return
	_quota -= 1
	var i := _suivant
	_suivant = (_suivant + 1) % MAX
	var c := _corps[i]
	c.process_mode = PROCESS_MODE_INHERIT
	c.global_transform = Transform3D(Basis.from_euler(Vector3(randf(), randf(), randf()) * TAU), pos)
	c.linear_velocity = vitesse + Vector3(randf_range(-3, 3), randf_range(1, 6), randf_range(-3, 3))
	c.angular_velocity = Vector3(randf_range(-9, 9), randf_range(-9, 9), randf_range(-9, 9))
	_ages[i] = randf() * 1.5
	_multi.set_instance_color(i, coul)


func souffle(centre: Vector3, rayon: float, elan: Vector3) -> void:
	for i in MAX:
		if _ages[i] >= 0.0 and _corps[i].position.distance_squared_to(centre) < rayon * rayon:
			_corps[i].sleeping = false
			_corps[i].linear_velocity += elan * randf_range(0.5, 1.1) + Vector3.UP * randf_range(2, 5)


func ajoute_morceau(b: Batiment, indices: PackedInt32Array) -> void:
	if indices.size() <= 3:
		for i in indices:
			lance(b.global_position + b.centre_local(i), b.couleurs[i], Vector3.ZERO)
		return
	var m := Morceau.new()
	m.prepare(b, indices)
	add_child(m)
	m.angular_velocity = Vector3(randf_range(-0.5, 0.5), 0, randf_range(-0.5, 0.5))
	m.eclate.connect(func(x: Morceau) -> void: _file.append(x))
	if indices.size() > 40:
		Jeu.son("casse", 2.0, 0.6)


func _eclate(m: Morceau) -> void:
	if not is_instance_valid(m) or m.is_queued_for_deletion():
		return
	var t := m.global_transform
	var n := m.blocs.size()
	for k in range(0, n, maxi(1, ceili(float(n) / PAR_IMAGE))):
		lance(t * m.blocs[k], m.couleurs[k], m.vitesse * 0.35)
	var r := clampf(pow(n, 0.36) * 0.95, 1.5, 6.0)
	var bas := Vector3(t.origin.x, maxf(0.6, t.origin.y - r * 0.5), t.origin.z)
	poussiere(bas, r)
	if n > 50:
		poussiere(bas + Vector3(r, 0, 0), r * 0.8)
		poussiere(bas - Vector3(r, 0, 0), r * 0.8)
	zone.frappe(bas, r, clampf(n * 0.12, 1.0, 16.0), Vector3.ZERO, false)
	zone.camera.secoue(clampf(n * 0.007, 0.08, 0.9))
	Jeu.son("boum" if n > 25 else "casse", clampf(n * 0.05 - 6.0, -6.0, 4.0))
	m.queue_free()


func poussiere(pos: Vector3, rayon: float) -> void:
	var p := _nuages[_nuage]
	_nuage = (_nuage + 1) % _nuages.size()
	p.position = pos
	p.emission_sphere_radius = rayon * 0.5
	p.initial_velocity_min = rayon * 1.2
	p.initial_velocity_max = rayon * 3.0
	p.scale_amount_min = rayon * 0.25
	p.scale_amount_max = rayon * 0.6
	p.color = Styles.coul("poussiere", style)
	p.restart()


func texte(pos: Vector3, mot: String, coul: Color, taille := 1.0) -> void:
	var l := Label3D.new()
	l.text = mot
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 96
	l.outline_size = 26
	l.modulate = coul
	l.outline_modulate = Color(0.1, 0.06, 0.15)
	l.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	l.no_depth_test = true
	l.render_priority = 5
	l.outline_render_priority = 4
	l.pixel_size = 0.012 * taille
	l.position = pos
	l.scale = Vector3.ONE * 0.2
	add_child(l)
	var tw := l.create_tween()
	tw.tween_property(l, "scale", Vector3.ONE, 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(l, "position", pos + Vector3(0, 1.2, 0), 0.7)
	tw.tween_property(l, "scale", Vector3.ONE * 0.01, 0.15)
	tw.tween_callback(l.queue_free)
