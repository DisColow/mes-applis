class_name Epaves
extends Node3D
## Les pièces arrachées aux voitures et aux caisses : portières, roues, planches. Elles volent, rebondissent
## et roulent sans moteur physique, pour ne rien coûter aux débris des bâtiments.

const MAX := 48
const VIE := 8.0

var monde: Monde
var _vols: Array[Dictionary] = []


func lance(m: Mesh, place: Transform3D, vitesse: Vector3) -> void:
	if _vols.size() >= MAX:
		_vols.pop_front().noeud.queue_free()
	var boite := m.get_aabb()
	var n := MeshInstance3D.new()
	n.mesh = m
	add_child(n)
	var base := place.basis.orthonormalized()
	var v := {"noeud": n, "milieu": boite.get_center(), "p": place * boite.get_center(), "b": base, "v": vitesse,
		"tour": Vector3(randf_range(-11, 11), randf_range(-8, 8), randf_range(-11, 11)),
		"rayon": maxf(0.06, minf(boite.size.x, minf(boite.size.y, boite.size.z)) * 0.5), "age": randf() * 1.5,
		"plat": boite.size.min_axis_index()}
	_vols.append(v)
	_montre(v)


func nombre() -> int:
	return _vols.size()


func _process(dt: float) -> void:
	for k in range(_vols.size() - 1, -1, -1):
		var o := _vols[k]
		o.age += dt
		if o.age > VIE:
			o.noeud.queue_free()
			_vols.remove_at(k)
			continue
		var p: Vector3 = o.p
		var v: Vector3 = o.v
		v.y -= 22.0 * dt
		p += v * dt
		var sol := monde.hauteur(p.x, p.z) + float(o.rayon)
		var tour: Vector3 = o.tour
		if p.y < sol:
			p.y = sol
			if v.y < -3.0 and p.distance_squared_to(monde.heros.position) < 900.0:
				Jeu.son("ting", -16.0, 0.6)
			v = Vector3(v.x * 0.72, -v.y * 0.38 if v.y < -1.5 else 0.0, v.z * 0.72)
			tour *= 0.6
			# Elle finit à plat, sur sa plus petite épaisseur.
			var axe: Vector3 = (o.b as Basis)[o.plat]
			var vers := Vector3.UP * (1.0 if axe.y >= 0.0 else -1.0)
			var pivot := axe.cross(vers)
			if pivot.length() > 0.01:
				o.b = Basis(pivot.normalized(), axe.angle_to(vers) * minf(1.0, 9.0 * dt)) * (o.b as Basis)
		if tour.length() > 0.05:
			o.b = (Basis(tour.normalized(), tour.length() * dt) * (o.b as Basis)).orthonormalized()
		o.p = p
		o.v = v
		o.tour = tour
		_montre(o)


func _montre(o: Dictionary) -> void:
	var b: Basis = (o.b as Basis).scaled_local(Vector3.ONE * clampf((VIE - o.age) * 1.6, 0.01, 1.0))
	o.noeud.transform = Transform3D(b, o.p - b * (o.milieu as Vector3))
