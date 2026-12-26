class_name CameraSuivi
extends Camera3D
## Caméra derrière le héros. Elle recule quand il devient plus fort, et tremble quand ça tombe.

var monde: Monde
var lacet := 0.0
var tangage := -0.36
var menu := true
var _tremble := 0.0
var _recul := 7.0
var _cible := Vector3.ZERO
var _sans_toucher := 0.0


func _ready() -> void:
	fov = 62.0
	far = 330.0
	near = 0.15


func tourne(d: Vector2) -> void:
	lacet -= d.x * 0.0055
	tangage = clampf(tangage - d.y * 0.004, -1.1, 0.12)
	_sans_toucher = 0.0


func secoue(force: float) -> void:
	_tremble = minf(1.1, maxf(_tremble, force))


func _process(dt: float) -> void:
	var h := monde.heros
	if menu:
		var t := Time.get_ticks_msec() * 0.00012
		var o := h.position + Vector3(sin(t) * 1.2 - 0.6, 1.9, 5.6)
		position = position.lerp(o, minf(1.0, dt * 3.0)) if position != Vector3.ZERO else o
		look_at(h.position + Vector3(-1.9, 1.35, 0))
		return
	_sans_toucher += dt
	# Revient doucement derrière lui quand il avance et que le doigt ne règle pas la vue.
	if _sans_toucher > 1.2 and h.entree.length() > 0.3 and h.entree.y < 0.35 and not monde.visee.active:
		lacet -= h.entree.x * dt * 1.1
	if monde.visee.active and _sans_toucher > 0.8:  # Garde la pièce verrouillée devant, sans tournoyer quand il est collé dessus.
		var d := monde.visee.point() - h.position
		var l := Vector2(d.x, d.z).length()
		if l > 0.6:
			lacet = lerp_angle(lacet, atan2(-d.x, -d.z), minf(1.0, dt * 6.0 * clampf(l / 5.0, 0.3, 1.0)))
		tangage = lerpf(tangage, -0.3, minf(1.0, dt * 3.0))
	var e := Puissance.echelle(monde.niveau)
	_cible = _cible.lerp(h.position + Vector3.UP * 1.9 * e, minf(1.0, dt * 12.0))
	var arriere := Basis.from_euler(Vector3(tangage, lacet, 0)) * Vector3(0, 0, 1)
	var voulu := 6.4 + 0.62 * monde.niveau
	var q := PhysicsRayQueryParameters3D.create(_cible, _cible + arriere * (voulu + 0.4), 1 | 2)
	var r := get_world_3d().direct_space_state.intersect_ray(q)
	if not r.is_empty():
		voulu = maxf(1.8, _cible.distance_to(r.position) - 0.4)
	_recul = lerpf(_recul, voulu, minf(1.0, dt * (14.0 if voulu < _recul else 3.0)))
	position = _cible + arriere * _recul
	basis = Basis.from_euler(Vector3(tangage, lacet, 0))
	_tremble = maxf(0.0, _tremble - dt * 1.9)
	var a := _tremble * _tremble
	h_offset = randf_range(-1, 1) * a * 0.55
	v_offset = randf_range(-1, 1) * a * 0.55
	fov = lerpf(fov, 62.0 + 10.0 * h.charge, minf(1.0, dt * 6.0))


func debut() -> void:
	menu = false
	_cible = monde.heros.position + Vector3.UP * 1.9
	lacet = 0.0
	_recul = 4.0
