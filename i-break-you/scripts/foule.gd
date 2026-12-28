class_name Foule
extends Node3D
## Les habitants de Morneville : ils vont tous dans le même sens de chaque côté de l'avenue, au même pas, comme
## des globules dans une veine. Ils ne se plaignent jamais. On peut les bousculer : ils s'envolent, puis reviennent.

const N := 72
const LONG := 110.0  ## Longueur d'avenue peuplée, autour du héros.
const PAS := 2.1

var ville: Monde
var _multi := MultiMesh.new()
var _x := PackedFloat32Array()
var _z := PackedFloat32Array()
var _vol: Array[Vector3] = []  ## Vitesse de ceux qui s'envolent.
var _haut := PackedFloat32Array()  ## Au-dessus du sol pendant l'envol ; négatif : il attend de revenir.
var _loin := PackedFloat32Array()
var _y := PackedFloat32Array()
var _t := 0.0


func _ready() -> void:
	var f := Formes.new()
	f.boite(Vector3(0.2, 0.8, 0.22), Vector3(-0.13, 0.4, 0), Color(0.36, 0.38, 0.43)).boite(Vector3(0.2, 0.8, 0.22), Vector3(0.13, 0.4, 0), Color(0.36, 0.38, 0.43))
	f.boite(Vector3(0.58, 0.75, 0.32), Vector3(0, 1.15, 0), Color.WHITE)
	f.boite(Vector3(0.34, 0.36, 0.34), Vector3(0, 1.72, 0), Color(0.86, 0.86, 0.87)).boite(Vector3(0.36, 0.12, 0.36), Vector3(0, 1.9, 0), Color(0.3, 0.31, 0.35))
	f.boite(Vector3(0.14, 0.34, 0.44), Vector3(0.4, 0.75, 0), Color(0.42, 0.44, 0.5))  # La mallette.
	_multi.transform_format = MultiMesh.TRANSFORM_3D
	_multi.use_colors = true
	_multi.mesh = f.maillage()
	_multi.instance_count = N
	var n := MultiMeshInstance3D.new()
	n.multimesh = _multi
	n.material_override = Formes.materiau()
	n.custom_aabb = AABB(Vector3(-80, -20, -240), Vector3(160, 360, 300))
	add_child(n)
	for k in N:
		_x.append((1.0 if k % 2 else -1.0) * (4.3 + 0.55 * (k / 2 % 3)))
		_z.append(-LONG * k / N)
		_vol.append(Vector3.ZERO)
		_haut.append(0.0)
		_loin.append(0.0)
		_y.append(0.0)
		_multi.set_instance_color(k, Color(0.62, 0.65, 0.7).lightened(0.12 * (k % 3)))


func _physics_process(dt: float) -> void:
	_t += dt
	var h := ville.heros
	var pas := Engine.get_physics_frames()
	for k in N:
		var sens := 1.0 if k % 2 else -1.0
		if _haut[k] == 0.0:
			_z[k] += sens * PAS * dt
			if absf(_z[k] - h.position.z) > LONG * 0.5:
				_z[k] = h.position.z + fposmod(_z[k] - h.position.z + LONG * 0.5, LONG) - LONG * 0.5
				_y[k] = -INF
			if _y[k] == -INF or (pas + k) % 12 == 0:
				_y[k] = ville.sol_sous(Vector3(_x[k], h.position.y + 0.5, _z[k]))
			var d := Vector3(_x[k] - h.position.x, _y[k] - h.position.y, _z[k] - h.position.z)
			var portee := 1.5 + (2.6 if h._frappe >= 0.0 else 0.0)
			if d.length() < portee and (h._frappe >= 0.0 or h.velocity.length() > 5.0):
				_vol[k] = Vector3(d.x, 0, d.z).normalized() * randf_range(6, 12) + Vector3.UP * randf_range(9, 14)
				_haut[k] = 0.01
				Jeu.son("baffe", -10.0, 1.3)
				if randf() < 0.35:
					ville.destruction.texte(h.position + d + Vector3.UP * 2.5, ["PARDON.", "JE SUIS EN RETARD.", "C'EST MA FAUTE.", "BONNE JOURNÉE."].pick_random(), Color(0.85, 0.88, 0.93), 0.8)
		else:
			_vol[k].y -= 22.0 * dt
			_haut[k] += _vol[k].y * dt
			_loin[k] += dt
			if _haut[k] <= 0.0 and _loin[k] > 0.3:
				_haut[k] = -1.0
			if _loin[k] > 7.0:
				_haut[k] = 0.0
				_loin[k] = 0.0
				_z[k] = h.position.z - sens * LONG * 0.49
				_y[k] = -INF
		var ici := Vector3(_x[k], _y[k], _z[k])
		if _haut[k] < 0.0 or absf(_y[k] - h.position.y) > 9.0 or ici.z > VilleGrise.SUD or ici.z < VilleGrise.NORD:
			_multi.set_instance_transform(k, Transform3D(Basis.from_scale(Vector3.ZERO), ici))
			continue
		if _haut[k] > 0.0:
			var v := _vol[k]
			ici += Vector3(v.x, 0, v.z) * _loin[k] + Vector3.UP * _haut[k]
			_multi.set_instance_transform(k, Transform3D(Basis(Vector3(v.z, 0, -v.x).normalized(), _loin[k] * 9.0), ici))
			continue
		var b := Basis(Vector3.UP, 0.0 if sens < 0.0 else PI) * Basis(Vector3.BACK, 0.07 * sin(_t * 9.0 + (k % 2) * PI))
		_multi.set_instance_transform(k, Transform3D(b, ici + Vector3.UP * 0.09 * absf(sin(_t * 9.0))))
