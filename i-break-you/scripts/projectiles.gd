class_name Projectiles
extends Node3D
## Balles et roquettes. Pas de corps physique : un rayon par image et par projectile.
## Les roquettes cassent aussi les bâtiments, y compris ceux de NORMA.

const MAX := 64

var monde: Monde
var _tous: Array[Dictionary] = []
var _balles := MultiMesh.new()
var _roquettes := MultiMesh.new()


func _ready() -> void:
	var b := BoxMesh.new()
	b.size = Vector3(0.09, 0.09, 0.7)
	_prepare(_balles, b)
	var r := Formes.new().cylindre(0.14, 0.14, 0.7, Vector3.ZERO, Color(0.3, 0.42, 0.25), Vector3(PI / 2, 0, 0)) \
		.cylindre(0.2, 0.02, 0.35, Vector3(0, 0, -0.5), Color(0.9, 0.25, 0.15), Vector3(-PI / 2, 0, 0)) \
		.boule(Vector3(0.2, 0.2, 0.45), Vector3(0, 0, 0.6), Color(1, 0.75, 0.2)).maillage()
	_prepare(_roquettes, r)


func _prepare(mm: MultiMesh, m: Mesh) -> void:
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = m
	mm.instance_count = MAX
	mm.visible_instance_count = 0
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-400, -20, -500), Vector3(800, 300, 1000))
	if m is BoxMesh:
		var mat := StandardMaterial3D.new()
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		mat.albedo_color = Color(1, 0.9, 0.35)
		n.material_override = mat
	add_child(n)


func tire(pos: Vector3, vitesse: Vector3, roquette: bool) -> void:
	if _tous.size() < MAX:
		_tous.append({"pos": pos, "vit": vitesse, "roquette": roquette, "vie": 2.6, "ricochet": false})


func _physics_process(dt: float) -> void:
	var espace := get_world_3d().direct_space_state
	var nb := 0
	var nr := 0
	for k in range(_tous.size() - 1, -1, -1):
		var p := _tous[k]
		p.vie -= dt
		var de: Vector3 = p.pos
		var a: Vector3 = de + p.vit * dt
		var q := PhysicsRayQueryParameters3D.create(de, a, 1 | 2 if p.ricochet else 1 | 2 | 4)
		var r := espace.intersect_ray(q)
		var fini: bool = p.vie <= 0.0
		if not r.is_empty():
			fini = true
			if p.roquette:
				_explose(r.position)
			elif r.collider == monde.heros:
				monde.heros.blesse(4.0)
				if Puissance.cran(monde.niveau) >= 4.0:  # Les balles rebondissent sur lui.
					Jeu.son("ting", -14.0)
					p.vit = (r.normal + Vector3(randf_range(-1, 1), randf_range(0, 1), randf_range(-1, 1))).normalized() * 24.0
					p.ricochet = true
					p.vie = 0.5
					fini = false
					a = r.position
		p.pos = a
		if fini:
			_tous.remove_at(k)
			continue
		var t := Transform3D(Basis.looking_at(p.vit, Vector3.UP if absf(p.vit.normalized().y) < 0.99 else Vector3.RIGHT), a)
		if p.roquette:
			_roquettes.set_instance_transform(nr, t)
			nr += 1
		else:
			_balles.set_instance_transform(nb, t)
			nb += 1
	_balles.visible_instance_count = nb
	_roquettes.visible_instance_count = nr


func _explose(pos: Vector3) -> void:
	monde.frappe_zone(pos, 2.6, 5.0, Vector3.UP * 5.0, false)
	if monde.heros.position.distance_to(pos) < 3.6:
		monde.heros.blesse(24.0)
	monde.destruction.poussiere(pos, 2.0, Color(1, 0.6, 0.25))
	monde.destruction.poussiere(pos, 1.6, Color(0.35, 0.33, 0.36))
	monde.secousse(pos, 0.25)
	Jeu.son("boum", -6.0, 1.5)
