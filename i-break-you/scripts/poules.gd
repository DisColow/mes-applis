class_name Poules
extends Node3D
## Les poules de Chutt portent des chaussons, pour ne pas faire de bruit. Au moindre vacarme, elles se couchent.

const N := 8

var monde: Node3D  ## Le village.
var _poules: Array[Dictionary] = []
var _t := 0.0

static var _maille: ArrayMesh


static func maille() -> ArrayMesh:
	if _maille == null:
		var f := Formes.new().lisse()
		var blanc := Color(1.0, 0.97, 0.9)
		f.boule(Vector3(0.3, 0.28, 0.4), Vector3(0, 0.5, 0), blanc, 10, 6)
		f.boule(Vector3(0.12, 0.24, 0.16), Vector3(0, 0.68, 0.36), blanc.darkened(0.08), 8, 5)
		f.boule(Vector3(0.17, 0.2, 0.17), Vector3(0, 0.92, -0.26), blanc, 8, 5)
		for s: float in [-1.0, 1.0]:
			f.boule(Vector3(0.09, 0.17, 0.26), Vector3(0.29 * s, 0.52, 0.04), blanc.darkened(0.12), 8, 5)
			f.boule(Vector3.ONE * 0.04, Vector3(0.13 * s, 0.97, -0.36), Color(0.1, 0.08, 0.16), 6, 4)
			f.cylindre(0.03, 0.03, 0.26, Vector3(0.13 * s, 0.2, 0), Color(1.0, 0.7, 0.2), Vector3.ZERO, 5)
			f.boule(Vector3(0.12, 0.09, 0.2), Vector3(0.13 * s, 0.08, -0.05), Color(0.45, 0.62, 0.95), 8, 5)  # Les chaussons.
			f.boule(Vector3.ONE * 0.065, Vector3(0.13 * s, 0.15, -0.2), Color(1, 1, 1), 6, 4)
		f.boule(Vector3(0.05, 0.05, 0.13), Vector3(0, 0.9, -0.44), Color(1.0, 0.7, 0.2), 6, 4)
		f.boule(Vector3(0.04, 0.12, 0.14), Vector3(0, 1.13, -0.26), Color(0.72, 0.72, 0.76), 6, 4)
		_maille = f.maillage()
	return _maille


func _ready() -> void:
	for k in N:
		var n := MeshInstance3D.new()
		n.mesh = maille()
		n.material_override = Formes.materiau()
		n.visibility_range_end = 90.0
		add_child(n)
		var a := k * 2.4
		var ici := Vector3(cos(a) * (6.0 + k % 3 * 2.0), 0, -8.0 - k * 6.0)
		n.position = ici
		_poules.append({"n": n, "but": ici, "attend": 0.5 * k, "cap": a})


func _process(dt: float) -> void:
	_t += dt
	var libre: bool = monde.libre
	var peur: bool = not libre and monde.bruit > 55.0
	for k in N:
		var p := _poules[k]
		var n: MeshInstance3D = p.n
		if not n.visible:
			continue
		var d: Vector3 = p.but - n.position
		d.y = 0.0
		var marche := false
		if peur:
			pass
		elif d.length() > 0.3:
			marche = true
			n.position += d.normalized() * dt * (4.5 if libre else 0.9)
			p.cap = atan2(-d.x, -d.z)
		else:
			p.attend -= dt
			if p.attend <= 0.0:
				p.attend = randf_range(0.2, 1.0) if libre else randf_range(1.5, 5.0)
				p.but = Vector3(randf_range(-9.0, 9.0), 0, clampf(n.position.z + randf_range(-7.0, 7.0), -52.0, 4.0))
		var saut := absf(sin(_t * (13.0 if libre else 6.0) + k)) * (0.5 if libre else 0.07) if marche or libre else 0.0
		n.position.y = monde.hauteur(n.position.x, n.position.z) + saut
		n.rotation.y = lerp_angle(n.rotation.y, p.cap, minf(1.0, dt * 7.0))
		n.rotation.z = 0.12 * sin(_t * 9.0 + k) if marche else 0.0
		n.scale.y = move_toward(n.scale.y, 0.55 if peur else 1.0, dt * 5.0)
