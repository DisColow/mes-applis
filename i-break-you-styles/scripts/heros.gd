class_name Heros
extends CharacterBody3D
## Le héros : il court, il saute, il tape. Son corps change avec le style.

var zone: Zone
var entree := Vector2.ZERO
var veut_sauter := false
var cap := 0.0
var _d := {}
var _modele := Node3D.new()
var _corps := MeshInstance3D.new()
var _cape := MeshInstance3D.new()
var _bras: Array[MeshInstance3D] = []
var _jambes: Array[MeshInstance3D] = []
var _arme := MeshInstance3D.new()
var _pas := 0.0
var _frappe := -1.0
var _touche := false
var _au_sol := true
var _tasse := 0.0


func _ready() -> void:
	collision_layer = 4
	collision_mask = 1 | 2
	var f := CollisionShape3D.new()
	var c := CapsuleShape3D.new()
	c.radius = 0.55
	c.height = 1.9
	f.shape = c
	f.position.y = 0.95
	add_child(f)
	add_child(_modele)
	_modele.add_child(_corps)
	_corps.add_child(_cape)
	for k in 2:
		var b := MeshInstance3D.new()
		_corps.add_child(b)
		_bras.append(b)
		var j := MeshInstance3D.new()
		_modele.add_child(j)
		_jambes.append(j)
	_bras[1].add_child(_arme)


func habille(s: int) -> void:
	_d = Modeles.heros(s)
	_corps.mesh = _d.corps
	_cape.mesh = _d.cape
	_cape.position = _d.nuque
	_arme.mesh = _d.arme
	_arme.position.y = _d.main
	for k in 2:
		_bras[k].mesh = _d.bras
		_jambes[k].mesh = _d.jambe
		var e: Vector3 = _d.epaule
		e.x *= -1.0 if k == 0 else 1.0
		_bras[k].position = e
		_jambes[k].position = Vector3(_d.ecart * (-1.0 if k == 0 else 1.0), _d.hanche, 0)
	for n: MeshInstance3D in [_corps, _cape, _arme, _bras[0], _bras[1], _jambes[0], _jambes[1]]:
		n.material_override = Styles.matiere(s)


func avant() -> Vector3:
	return Vector3(-sin(cap), 0, -cos(cap))


func tape() -> void:
	if _frappe < 0.0 or _frappe > 0.3:
		_frappe = 0.0
		_touche = false
		Jeu.son("vent", -4.0)


func _physics_process(dt: float) -> void:
	var dir := Vector3.ZERO
	if entree.length() > 0.12:
		var v := entree.limit_length(1.0)
		dir = Vector3(v.x, 0, v.y).rotated(Vector3.UP, zone.camera.lacet)
		cap = lerp_angle(cap, atan2(-dir.x, -dir.z), minf(1.0, dt * 12.0))
	velocity.x = move_toward(velocity.x, dir.x * 8.0, dt * 60.0)
	velocity.z = move_toward(velocity.z, dir.z * 8.0, dt * 60.0)
	velocity.y -= 24.0 * dt
	if veut_sauter and is_on_floor():
		velocity.y = 11.0
		_tasse = -0.25
		Jeu.son("saut", -4.0)
	veut_sauter = false
	move_and_slide()
	var plat := Vector2(position.x, position.z).limit_length(Decor.RAYON - 1.0)
	position = Vector3(plat.x, maxf(position.y, 0.0), plat.y)
	if is_on_floor() and not _au_sol:
		_tasse = 0.3
	_au_sol = is_on_floor()
	if _frappe >= 0.0:
		_frappe += dt
		if not _touche and _frappe > 0.17:
			_touche = true
			_impact()
		if _frappe > 0.42:
			_frappe = -1.0


func _impact() -> void:
	var a := avant()
	var c := position + Vector3.UP * 1.7 + a * 2.0
	if zone.frappe(c, 2.3, 9.0, a * 15.0, true) > 0:
		Jeu.son("baffe")
		Jeu.vibre(45)
		zone.camera.secoue(0.32)
		zone.debris.poussiere(c + a, 1.2)
		zone.debris.texte(c + Vector3.UP * 2.0, ["PAF !", "BONK !", "VLAN !", "SPROTCH !", "BAM !"].pick_random(), Color(1, 0.85, 0.2), 1.2)


func _process(dt: float) -> void:
	if _d.is_empty():
		return
	_modele.rotation.y = lerp_angle(_modele.rotation.y, cap, minf(1.0, dt * 18.0))
	var v := Vector2(velocity.x, velocity.z).length()
	_pas += dt * (4.0 + v * 1.25)
	var course := clampf(v / 7.0, 0.0, 1.0)
	var s := sin(_pas)
	_tasse = lerpf(_tasse, 0.0, minf(1.0, dt * 9.0))
	_corps.scale = Vector3(1.0 + _tasse * 0.6, 1.0 - _tasse, 1.0 + _tasse * 0.6)
	_corps.position.y = _d.hanche + absf(s) * 0.12 * course + sin(_pas * 0.6) * 0.018
	_corps.rotation = Vector3(-0.14 * course, 0, s * 0.1 * course)
	_cape.rotation.x = -0.75 * course - 0.12 * sin(_pas * 1.3) * (0.4 + course)
	_jambes[0].rotation.x = s * 0.95 * course
	_jambes[1].rotation.x = -s * 0.95 * course
	var g := -s * 0.8 * course + 0.15
	var d := 1.05 + 0.1 * s * course
	var prise := 1.8  # La masse repose sur l'épaule.
	if _frappe >= 0.0:
		var a := _frappe / 0.42
		if a < 0.3:
			d = lerpf(1.05, 3.2, a / 0.3)
			prise = lerpf(1.8, 0.3, a / 0.3)
		elif a < 0.48:
			d = lerpf(3.2, 0.95, (a - 0.3) / 0.18)
			prise = 0.1
		else:
			d = 1.0
			prise = lerpf(0.1, 1.8, clampf((a - 0.6) / 0.4, 0.0, 1.0))
		g = d - 0.25
		_corps.rotation.x -= 0.35 * sin(a * PI)
	elif not _au_sol:
		g = 2.6
	_bras[0].rotation = Vector3(g, 0, -0.2)
	_bras[1].rotation = Vector3(d, 0, 0.14)
	_arme.rotation.x = prise
