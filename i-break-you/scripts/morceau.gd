class_name Morceau
extends RigidBody3D
## Un pan de bâtiment qui tombe d'un seul tenant, puis éclate en touchant quelque chose.

signal eclate(morceau: Morceau)

var blocs: Array[Vector3] = []
var couleurs := PackedColorArray()
var xp := 0
var vitesse := Vector3.ZERO
var _age := 0.0
var _fini := false


func prepare(b: Batiment, indices: PackedInt32Array) -> void:
	var centre := Vector3.ZERO
	for i in indices:
		centre += b.centre_local(i)
	centre /= indices.size()
	position = b.position + centre
	var par_genre: Array[PackedInt32Array] = [PackedInt32Array(), PackedInt32Array(), PackedInt32Array(), PackedInt32Array()]
	for i in indices:
		par_genre[b.genres[i]].append(i)
		var o := b.centre_local(i) - centre
		blocs.append(o)
		couleurs.append(b.couleurs[i])
		xp += Batiment.XP[b.mats[i]]
		PhysicsServer3D.body_add_shape(get_rid(), Batiment.boite(), Transform3D(Basis.from_scale(Vector3.ONE), o))
	for g in 4:
		if par_genre[g].is_empty():
			continue
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = Batiment.formes()[g]
		mm.instance_count = par_genre[g].size()
		for k in par_genre[g].size():
			var i := par_genre[g][k]
			mm.set_instance_transform(k, Transform3D(Basis(), b.centre_local(i) - centre))
			mm.set_instance_color(k, b.couleurs[i])
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = Formes.materiau()
		add_child(n)
	mass = 20.0 * indices.size()
	collision_layer = 64
	collision_mask = 1 | 2 | 64
	contact_monitor = true
	max_contacts_reported = 4


func _integrate_forces(etat: PhysicsDirectBodyState3D) -> void:
	_age += etat.step
	var chute := vitesse.length()
	if not _fini and ((etat.get_contact_count() > 0 and chute > 3.5 and _age > 0.12) or _age > 5.0):
		_fini = true
		eclate.emit.call_deferred(self)
	if not _fini:
		vitesse = etat.linear_velocity
