class_name CameraPoursuite
extends CameraSuivi
## La caméra de la course : derrière la planche, ou devant quand le tronçon veut qu'on voie la bête arriver.
## Pour passer de l'un à l'autre elle fait le tour du héros. À pied, à la fin, c'est la caméra ordinaire.

var fuite := false
var de_face := false
var plan := {}  ## Une vue de film : {de, vers}. Vide, elle suit le héros.
var retournee := 0.0  ## 0 derrière lui, 1 devant.
var _cap := 0.0
var _ouvre := 0.0


func recale() -> void:
	retournee = 1.0 if de_face else 0.0
	_cap = Poursuite.cap(-monde.heros.position.z)


func _process(dt: float) -> void:
	if not plan.is_empty():
		global_transform = Transform3D(Basis.looking_at(plan.vers - plan.de), plan.de)
		_secoue(dt)
		fov = lerpf(fov, 58.0, minf(1.0, dt * 6.0))
		return
	if menu or not fuite:
		super(dt)
		return
	var h := monde.heros
	var p := h.vue()
	var s := -p.z
	retournee = move_toward(retournee, 1.0 if de_face else 0.0, dt / 1.25)
	var k := smoothstep(0.0, 1.0, retournee)
	var v := Vector2(h.velocity.x, h.velocity.z)
	var route := Poursuite.cap(s + 6.0)
	var but := lerp_angle(route, atan2(-v.x, -v.y), 0.4 * (1.0 - k)) if v.length() > 6.0 else route
	_cap = lerp_angle(_cap, but, 1.0 - exp(-5.0 * dt))
	var bras := Vector3.FORWARD.rotated(Vector3.UP, _cap + PI * k)
	var allure := clampf(v.length() / 25.0, 0.0, 1.4)
	var ou := p - bras * lerpf(8.2 + 1.6 * allure, 13.5, k) + Vector3.UP * lerpf(4.3, 6.4, k)
	ou += bras.cross(Vector3.UP) * 5.0 * sin(PI * k)
	ou.x = lerpf(ou.x, Poursuite.axe(-ou.z), 0.35)
	ou.y = maxf(ou.y, Poursuite.hauteur(-ou.z, Poursuite.ecart(ou)) + 1.6)
	global_position = ou
	look_at(p + bras * lerpf(9.0, 7.0, k) + Vector3.UP * lerpf(1.0, 3.6, k))
	lacet = _cap + PI * k
	_secoue(dt)
	fov = lerpf(fov, lerpf(66.0 + 9.0 * allure + (9.0 if h.planche.pousse else 0.0), 66.0, k), minf(1.0, dt * 6.0))
	_cible = p + Vector3.UP * 1.9
	_recul = 7.0


func _secoue(dt: float) -> void:
	_tremble = maxf(0.0, _tremble - dt * 1.9)
	var a := _tremble * _tremble
	h_offset = randf_range(-1, 1) * a * 0.55
	v_offset = randf_range(-1, 1) * a * 0.55
