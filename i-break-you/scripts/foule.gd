class_name Foule
extends Node3D
## Les passants de Morneville. Personne n'habite ici : NORMA a rempli la ville de jouets mécaniques, en fer-blanc
## peint, avec un socle, un ressort pour cou et une clé qui tourne dans le dos. Ils sautillent tous au même pas, comme
## des globules dans une veine. Bousculés, ils perdent leurs boulons en récitant leur phrase, et un autre arrive.

const N := 72
const LONG := 110.0  ## Longueur d'avenue peuplée, autour du héros.
const PAS := 2.1

var ville: Monde
var _multi := MultiMesh.new()
var _cles := MultiMesh.new()  ## Leurs clés de remontoir, qui tournent.
var _x := PackedFloat32Array()
var _z := PackedFloat32Array()
var _vol: Array[Vector3] = []  ## Vitesse de ceux qui s'envolent.
var _haut := PackedFloat32Array()  ## Au-dessus du sol pendant l'envol ; négatif : il attend de revenir.
var _loin := PackedFloat32Array()
var _y := PackedFloat32Array()
var _t := 0.0


func _ready() -> void:
	var f := Formes.new()
	var sombre := Color(0.3, 0.32, 0.38)
	var fer := Color(0.93, 0.95, 0.98)
	f.cylindre(0.46, 0.4, 0.14, Vector3(0, 0.07, 0), sombre, Vector3.ZERO, 10)  # Le socle des figurines.
	for c: float in [-1.0, 1.0]:
		f.boite(Vector3(0.2, 0.62, 0.24), Vector3(c * 0.13, 0.45, 0), Color(0.5, 0.52, 0.58))
		f.boite(Vector3(0.14, 0.62, 0.2), Vector3(c * 0.38, 1.1, 0), Color(0.82, 0.82, 0.82), Vector3(0, 0, c * 0.08))
		f.boite(Vector3(0.16, 0.14, 0.18), Vector3(c * 0.41, 0.74, 0), fer)
		f.boite(Vector3(0.07, 0.11, 0.03), Vector3(c * 0.1, 1.95, -0.2), sombre)  # Deux yeux peints, et une bouche de rien.
	f.cylindre(0.27, 0.34, 0.76, Vector3(0, 1.1, 0), Color.WHITE, Vector3.ZERO, 8)
	f.boite(Vector3(0.2, 0.34, 0.06), Vector3(0, 1.3, -0.3), fer).boite(Vector3(0.08, 0.36, 0.05), Vector3(0, 1.24, -0.33), sombre)
	for k in 3:  # Le cou est un ressort.
		f.boite(Vector3(0.22, 0.04, 0.22), Vector3(0, 1.52 + k * 0.08, 0), sombre, Vector3(0.22, k * 0.8, 0))
	f.boite(Vector3(0.4, 0.42, 0.38), Vector3(0, 1.93, 0), fer).boite(Vector3(0.16, 0.03, 0.03), Vector3(0, 1.8, -0.2), sombre)
	f.cylindre(0.3, 0.3, 0.05, Vector3(0, 2.13, 0), sombre, Vector3.ZERO, 9).cylindre(0.2, 0.19, 0.2, Vector3(0, 2.25, 0), sombre, Vector3.ZERO, 9)
	f.boite(Vector3(0.12, 0.3, 0.42), Vector3(0.48, 0.62, 0), Color(0.42, 0.44, 0.5))  # La mallette, vide aussi.
	var cle := Formes.new().boite(Vector3(0.07, 0.07, 0.26), Vector3(0, 0, 0.13), sombre)
	for c: float in [-1.0, 1.0]:
		cle.boite(Vector3(0.22, 0.24, 0.07), Vector3(c * 0.14, 0, 0.28), Color(0.84, 0.78, 0.6))
	_cles.transform_format = MultiMesh.TRANSFORM_3D
	_cles.use_colors = true
	_cles.mesh = cle.maillage()
	_cles.instance_count = N
	_multi.transform_format = MultiMesh.TRANSFORM_3D
	_multi.use_colors = true
	_multi.mesh = f.maillage()
	_multi.instance_count = N
	for mm: MultiMesh in [_multi, _cles]:
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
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
		_cles.set_instance_color(k, Color.WHITE)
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
				Jeu.son("casse", -10.0, 1.6)
				Rouages.eclate(ville, h.position + d + Vector3.UP * 1.3, _vol[k])
				if randf() < 0.35:
					ville.destruction.texte(h.position + d + Vector3.UP * 2.5, ["BONNE JOURNÉE. BONNE JOUR… KLONG.", "PASSANT N° 4 012 HORS SERVICE.", "RESSORT PERDU. MERCI.", "SOURIRE : NON FOURNI.", "IL N'Y A PERSONNE."].pick_random(), Color(0.85, 0.88, 0.93), 0.8)
		else:
			_vol[k].y -= 22.0 * dt
			_haut[k] += _vol[k].y * dt
			_loin[k] += dt
			if _haut[k] <= 0.0 and _loin[k] > 0.3:
				_haut[k] = -1.0
				if absf(_y[k] - h.position.y) < 9.0:
					Rouages.eclate(ville, Vector3(_x[k] + _vol[k].x * _loin[k], _y[k] + 0.6, _z[k] + _vol[k].z * _loin[k]), Vector3.ZERO, 4)
			if _loin[k] > 7.0:
				_haut[k] = 0.0
				_loin[k] = 0.0
				_z[k] = h.position.z - sens * LONG * 0.49
				_y[k] = -INF
		var ici := Vector3(_x[k], _y[k], _z[k])
		if _haut[k] < 0.0 or absf(_y[k] - h.position.y) > 9.0 or ici.z > VilleGrise.SUD or ici.z < VilleGrise.NORD:
			_place(k, Transform3D(Basis.from_scale(Vector3.ZERO), ici))
			continue
		if _haut[k] > 0.0:
			var v := _vol[k]
			ici += Vector3(v.x, 0, v.z) * _loin[k] + Vector3.UP * _haut[k]
			_place(k, Transform3D(Basis(Vector3(v.z, 0, -v.x).normalized(), _loin[k] * 9.0), ici))
			continue
		var b := Basis(Vector3.UP, 0.0 if sens < 0.0 else PI) * Basis(Vector3.BACK, 0.07 * sin(_t * 9.0 + (k % 2) * PI))
		_place(k, Transform3D(b, ici + Vector3.UP * 0.09 * absf(sin(_t * 9.0))))


func _place(k: int, t: Transform3D) -> void:
	_multi.set_instance_transform(k, t)
	_cles.set_instance_transform(k, t * Transform3D(Basis(Vector3.BACK, _t * 3.0 + k), Vector3(0, 1.2, 0.3)))
