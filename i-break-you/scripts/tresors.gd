class_name Tresors
## Ce qui attend au fond des grottes (voir grotte.gd) : le cadeau sur son socle, et la salle autour.

const ICI := Vector3(0, 0, -22.5)


## Le socle, le cadeau et sa colonne de lumière, dans le nœud n. Rend {"tresor", "phare"}.
static func pose(n_: Node3D, k: int, haut := 34.0) -> Dictionary:
	var c: Color = Passages.LIEUX[k].teinte
	var socle := Formes.new().lisse().cylindre(1.5, 1.3, 0.5, Vector3(0, 0.25, 0), Color(0.93, 0.9, 1.0), Vector3.ZERO, 10) \
		.cylindre(1.15, 1.05, 0.35, Vector3(0, 0.65, 0), c.lightened(0.25), Vector3.ZERO, 10).noeud()
	socle.position = ICI
	n_.add_child(socle)
	var f := Formes.new().lisse()
	match k:
		0:  # Les haltères.
			f.cylindre(0.1, 0.1, 2.0, Vector3.ZERO, Color(0.75, 0.78, 0.88), Vector3(0, 0, PI / 2), 8)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.62, 0.62, 0.28, Vector3(s * 0.75, 0, 0), Color(0.3, 0.28, 0.42), Vector3(0, 0, PI / 2), 12)
				f.cylindre(0.44, 0.44, 0.24, Vector3(s * 1.0, 0, 0), Color(0.95, 0.35, 0.32), Vector3(0, 0, PI / 2), 12)
		1, 4:  # Le livre, ou les plans.
			var couv := Color(1.0, 0.45, 0.7) if k == 1 else Color(0.25, 0.45, 0.9)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.95, 0.1, 1.25), Vector3(s * 0.46, 0.05, 0), couv, Vector3(0.5, 0, s * 0.3))
				f.boite(Vector3(0.85, 0.14, 1.12), Vector3(s * 0.45, 0.15, 0), Color(1, 0.98, 0.9), Vector3(0.5, 0, s * 0.3))
		2:  # Le canard.
			f.boule(Vector3(0.75, 0.55, 0.9), Vector3.ZERO, Color(1.0, 0.85, 0.2), 10, 6)
			f.boule(Vector3(0.48, 0.46, 0.48), Vector3(0, 0.72, 0.45), Color(1.0, 0.85, 0.2), 10, 6)
			f.boule(Vector3(0.26, 0.1, 0.26), Vector3(0, 0.66, 0.95), Color(1.0, 0.5, 0.15), 8, 4)
			for s: float in [-1.0, 1.0]:
				f.boule(Vector3.ONE * 0.09, Vector3(s * 0.2, 0.86, 0.82), Color(0.12, 0.1, 0.2), 6, 4)
		3:  # Le bocal d'arc-en-ciel.
			for y in 6:
				f.cylindre(0.62, 0.62, 0.22, Vector3(0, -0.55 + 0.21 * y, 0), Color.from_hsv(y / 6.5, 0.72, 1.0), Vector3.ZERO, 12)
			f.cylindre(0.5, 0.5, 0.24, Vector3(0, 0.76, 0), Color(0.75, 0.55, 0.35), Vector3.ZERO, 10)
	var n := f.noeud()
	n.position = ICI + Vector3.UP * 2.1
	n_.add_child(n)
	# Une colonne de lumière qui dépasse du mur : on sait qu'il y a quelque chose.
	var phare := MeshInstance3D.new()
	var t := CylinderMesh.new()
	t.top_radius = 1.5
	t.bottom_radius = 1.0
	t.height = haut
	t.radial_segments = 12
	t.cap_top = false
	t.cap_bottom = false
	phare.mesh = t
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.albedo_color = Color(c, 0.3)
	phare.material_override = mat
	phare.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	phare.position = ICI + Vector3.UP * (haut * 0.5 + 0.5)
	n_.add_child(phare)
	return {"tresor": n, "phare": phare}


## La salle du trésor : un endroit différent à chaque fois, dans le repère où z = ICI.z est le cadeau.
static func decore(n: Node3D, k: int, rng: RandomNumberGenerator) -> void:
	var f := Formes.new()
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	n.add_child(corps)
	match k:
		0:  # Le potager, les nains en slip et le parasol.
			for s: float in [-1.0, 1.0]:
				for r in 2:
					f.boite(Vector3(1.4, 0.24, 7.0), Vector3(s * (4.0 + r * 2.3), 0.12, -16.0), Color(0.6, 0.38, 0.28))
					_boite(corps, Vector3(1.3, 0.7, 7.0), Vector3(s * (4.0 + r * 2.3), 0.35, -16.0))
					for j in 6:
						var p := Vector3(s * (4.0 + r * 2.3), 0.45, -13.2 - j * 1.15)
						f.boule(Vector3(0.36, 0.32, 0.36), p, [Color(0.42, 0.8, 0.34), Color(0.98, 0.5, 0.2)][r], 6, 4)
			for p: Vector3 in [Vector3(-3.2, 0, -10.6), Vector3(3.2, 0, -10.6), Vector3(-3.8, 0, -24.0), Vector3(3.8, 0, -24.0)]:
				_boite(corps, Vector3(0.8, 2.0, 0.8), p + Vector3.UP)
				f.cylindre(0.42, 0.34, 0.8, p + Vector3(0, 0.5, 0), Color(1.0, 0.8, 0.66), Vector3.ZERO, 8)
				f.cylindre(0.45, 0.45, 0.26, p + Vector3(0, 0.3, 0), Color(0.95, 0.96, 1.0), Vector3.ZERO, 8)
				f.boule(Vector3(0.36, 0.34, 0.36), p + Vector3(0, 1.1, 0), Color(1.0, 0.8, 0.66), 8, 5)
				f.boule(Vector3(0.32, 0.3, 0.2), p + Vector3(0, 0.98, 0.22), Color.WHITE, 7, 4)
				f.cylindre(0.42, 0.02, 0.9, p + Vector3(0, 1.7, 0), Color(0.95, 0.27, 0.27), Vector3.ZERO, 8)
			_boite(corps, Vector3(2.2, 0.8, 1.6), Vector3(6.0, 0.4, -25.0))
			f.cylindre(0.08, 0.08, 4.0, Vector3(6.2, 2.0, -25.2), Color(0.6, 0.4, 0.25), Vector3.ZERO, 6)
			f.cylindre(2.3, 0.1, 1.0, Vector3(6.2, 4.1, -25.2), Color(1.0, 0.75, 0.2), Vector3.ZERO, 9)
			f.boite(Vector3(2.2, 0.16, 0.9), Vector3(6.0, 0.7, -25.0), Color(0.75, 0.5, 0.3), Vector3(0, -0.5, 0))
			for s: float in [-0.8, 0.8]:
				f.boite(Vector3(0.14, 0.7, 0.7), Vector3(6.0 + s * 0.9, 0.35, -25.0 + s * 0.45), Color(0.6, 0.38, 0.24), Vector3(0, -0.5, 0))
		1:  # Des cubes, des ballons, et un chaton (posé par grotte.gd).
			for p: Array in [[-6, -13, 1.7], [-6.2, -15.2, 1.4], [6.2, -14, 1.9], [5.9, -24.6, 1.6], [-6.3, -24, 2.0], [-4.4, -25.4, 1.2]]:
				_boite(corps, Vector3(p[2] * 1.1, p[2], p[2] * 1.1), Vector3(p[0], p[2] * 0.5, p[1]))
				f.boite(Vector3.ONE * float(p[2]), Vector3(p[0], p[2] * 0.5, p[1]), Color.from_hsv(rng.randf(), 0.6, 1.0), Vector3(0, rng.randf(), 0))
			_boite(corps, Vector3.ONE * 1.4, Vector3(6.2, 2.55, -14))
			f.boite(Vector3.ONE * 1.3, Vector3(6.2, 2.55, -14), Color(0.45, 0.85, 0.95), Vector3(0, 0.6, 0))
			f.lisse()
			for p: Array in [[4.6, -17.6, 1.1], [-4.9, -19.5, 0.9], [6.8, -20.4, 0.8]]:
				var b := CollisionShape3D.new()
				b.shape = SphereShape3D.new()
				b.shape.radius = float(p[2])
				b.position = Vector3(p[0], p[2], p[1])
				corps.add_child(b)
				f.boule(Vector3.ONE * float(p[2]), Vector3(p[0], p[2], p[1]), Color.from_hsv(rng.randf(), 0.65, 1.0), 10, 7)
		2:  # Deux bassins d'eau chaude, des canards et une serviette.
			f.lisse()
			for p: Vector3 in [Vector3(-5.2, 0, -17), Vector3(5.2, 0, -17)]:
				var b := CollisionShape3D.new()
				b.shape = Epreuve.rond(3.0, 0.5)
				b.position = p + Vector3.UP * 0.25
				corps.add_child(b)
				f.cylindre(3.1, 2.9, 0.5, p + Vector3.UP * 0.25, Color(0.92, 0.86, 0.95), Vector3.ZERO, 12)
				f.cylindre(2.5, 2.5, 0.1, p + Vector3.UP * 0.52, Color(0.35, 0.86, 0.95), Vector3.ZERO, 12)
				for j in 3:
					var q := p + Vector3(cos(j * 2.1), 0.75, sin(j * 2.1)) * Vector3(1.4, 1, 1.4)
					f.boule(Vector3(0.34, 0.26, 0.4), q, Color(1.0, 0.85, 0.2), 8, 5)
					f.boule(Vector3.ONE * 0.2, q + Vector3(0, 0.32, 0.22), Color(1.0, 0.85, 0.2), 8, 5)
					f.boule(Vector3(0.1, 0.05, 0.12), q + Vector3(0, 0.3, 0.44), Color(1.0, 0.5, 0.15), 6, 4)
			f.boite(Vector3(1.5, 0.08, 2.6), Vector3(-4.8, 0.14, -24.0), Color(1.0, 0.45, 0.45), Vector3(0, 0.3, 0))
			f.boite(Vector3(1.52, 0.09, 0.5), Vector3(-4.8, 0.14, -24.0), Color.WHITE, Vector3(0, 0.3, 0))
			_vapeur(n, Vector3(-5.2, 0.8, -17))
			_vapeur(n, Vector3(5.2, 0.8, -17))
		3:  # L'arc-en-ciel que NORMA n'a pas trouvé.
			var t := TorusMesh.new()
			t.rings = 30
			t.ring_segments = 6
			for j in 6:
				t.outer_radius = 10.0 - j * 0.55
				t.inner_radius = t.outer_radius - 0.56
				f.ajoute(t, Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, 0, -25.0)), Color.from_hsv(j * 0.15, 0.7, 1.0), 0.0)
			for s: float in [-1.0, 1.0]:
				_boite(corps, Vector3(3.2, 3.0, 0.6), Vector3(s * 8.2, 1.5, -25.0))
			for j in 26:
				var p := Vector3(rng.randf_range(3.0, 8.0) * (1.0 if j % 2 else -1.0), 0, rng.randf_range(-24.0, -10.5))
				f.cylindre(0.05, 0.05, 0.7, p + Vector3.UP * 0.35, Color(0.3, 0.7, 0.35), Vector3.ZERO, 4)
				f.boule(Vector3(0.36, 0.18, 0.36), p + Vector3.UP * 0.75, Color.from_hsv(rng.randf(), 0.7, 1.0), 7, 4)
				f.boule(Vector3.ONE * 0.14, p + Vector3.UP * 0.88, Color(1.0, 0.9, 0.4), 6, 4)
		4:  # Ce que NORMA prépare pour la suite.
			for j in 8:
				f.boite(Vector3(0.7, 0.06, 1.7), Vector3(-7.4 + 14.8 * (j % 2), 0.12, -11.0 - (j / 2) * 4.4), Color(1.0, 0.8, 0.16), Vector3(0, 0.6, 0))
			for p: Array in [[-6.4, -24.5, 2.2], [6.6, -24.0, 1.8], [6.2, -21.6, 1.4]]:
				_boite(corps, Vector3(p[2] * 1.1, p[2], p[2] * 1.1), Vector3(p[0], p[2] * 0.5, p[1]))
				f.boite(Vector3.ONE * float(p[2]), Vector3(p[0], p[2] * 0.5, p[1]), Color(0.75, 0.55, 0.36), Vector3(0, 0.2, 0))
				f.boite(Vector3(p[2] + 0.04, 0.24, p[2] + 0.04), Vector3(p[0], p[2] * 0.5, p[1]), Color(0.88, 0.2, 0.2), Vector3(0, 0.2, 0))
			_prototype(n)
	n.add_child(f.noeud())


static func _vapeur(n: Node3D, p: Vector3) -> void:
	var v := CPUParticles3D.new()
	var b := SphereMesh.new()
	b.radius = 0.35
	b.height = 0.7
	b.radial_segments = 7
	b.rings = 4
	v.mesh = b
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.albedo_color = Color(1, 1, 1, 0.4)
	v.material_override = m
	v.amount = 8
	v.lifetime = 3.0
	v.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	v.emission_sphere_radius = 1.8
	v.direction = Vector3.UP
	v.spread = 10.0
	v.gravity = Vector3.ZERO
	v.initial_velocity_min = 0.8
	v.initial_velocity_max = 1.4
	v.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	v.position = p
	n.add_child(v)


## Le Tamanorme 2, deux fois plus gros, endormi sous son étiquette. Il ne sert à rien d'autre qu'à inquiéter.
static func _prototype(n: Node3D) -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	corps.position = Vector3(-4.7, 0, -16.5)
	corps.rotation.y = PI - 0.35
	n.add_child(corps)
	_boite(corps, Vector3(3.8, 6.0, 7.6), Vector3(0, 3.0, 0))
	var caisse := Node3D.new()
	caisse.position.y = 3.3
	caisse.scale = Vector3.ONE * 1.65
	corps.add_child(caisse)
	var pose := func(nom: String, p: Vector3, dans: Node3D = caisse) -> Node3D:
		var m := MeshInstance3D.new()
		m.mesh = Machine._maillage(nom)
		m.position = p
		dans.add_child(m)
		return m
	pose.call("caisse", Vector3.ZERO)
	for s: float in [-1.0, 1.0]:
		pose.call("roue", Vector3(1.3 * s, -1.28, 1.4))
	pose.call("queue", Vector3(0, 0.35, 2.05))
	pose.call("cuve", Vector3(0, 1.0, 0.35))
	pose.call("patteg", Vector3(-1.25, -0.25, -1.1))
	pose.call("patted", Vector3(1.25, -0.25, -1.1))
	var tete: Node3D = pose.call("tete", Vector3(0, 0.05, -1.95))
	tete.rotation.x = -0.3
	var bout := tete
	for k in 4:
		bout = pose.call("trompe%d" % (k + 1), Vector3(0, -0.02, -1.15) if k == 0 else Vector3(0, 0, -0.72), bout)
	var t := _etiquette(n, 72, Vector3(4.6, 3.3, -16.0), Color(0.17, 0.14, 0.26))
	t.text = "TAMANORME 2\nNe pas réveiller\navant la suite"
	t.rotation.y = -0.45
	var p := Formes.new().boite(Vector3(5.2, 2.7, 0.2), Vector3.ZERO, Color(1.0, 0.8, 0.16)) \
		.cylindre(0.1, 0.1, 2.2, Vector3(-2.0, -2.2, -0.05), Color(0.17, 0.14, 0.26), Vector3.ZERO, 6) \
		.cylindre(0.1, 0.1, 2.2, Vector3(2.0, -2.2, -0.05), Color(0.17, 0.14, 0.26), Vector3.ZERO, 6).noeud()
	p.position = t.position - Vector3(sin(-0.45), 0, cos(-0.45)) * 0.14
	p.rotation.y = -0.45
	n.add_child(p)


static func _boite(corps: StaticBody3D, taille: Vector3, pos: Vector3) -> void:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	c.shape = b
	c.position = pos
	corps.add_child(c)


static func _etiquette(p: Node3D, taille: int, pos: Vector3, coul: Color) -> Label3D:
	var t := Label3D.new()
	t.font = load("res://polices/LilitaOne.ttf")
	t.font_size = taille
	t.outline_size = 0
	t.line_spacing = -8.0
	t.modulate = coul
	t.pixel_size = 0.0096
	t.position = pos
	p.add_child(t)
	return t
