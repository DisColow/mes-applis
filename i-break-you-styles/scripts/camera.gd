class_name CameraSuivi
extends Camera3D
## Derrière le héros ; le doigt à droite la fait tourner.

var zone: Zone
var lacet := 0.12
var tangage := -0.2
var _tremble := 0.0
var _recul := 7.6
var _cible := Vector3.ZERO
var _repos := 9.0


func _ready() -> void:
	fov = 60.0
	far = 480.0
	near = 0.15
	_cible = zone.heros.position + Vector3.UP * 1.9


func tourne(d: Vector2) -> void:
	lacet -= d.x * 0.0055
	tangage = clampf(tangage - d.y * 0.004, -1.1, 0.12)
	_repos = 0.0


func secoue(f: float) -> void:
	_tremble = minf(1.0, maxf(_tremble, f))


func _process(dt: float) -> void:
	var h := zone.heros
	_repos += dt
	if _repos > 1.2 and h.entree.length() > 0.3 and h.entree.y < 0.35:
		lacet -= h.entree.x * dt * 1.1
	_cible = _cible.lerp(h.position + Vector3.UP * 1.9, minf(1.0, dt * 12.0))
	var arriere := Basis.from_euler(Vector3(tangage, lacet, 0)) * Vector3(0, 0, 1)
	var voulu := 7.6
	var r := get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(_cible, _cible + arriere * 8.0, 1 | 2))
	if not r.is_empty():
		voulu = maxf(1.8, _cible.distance_to(r.position) - 0.4)
	_recul = lerpf(_recul, voulu, minf(1.0, dt * (14.0 if voulu < _recul else 3.0)))
	position = _cible + arriere * _recul
	basis = Basis.from_euler(Vector3(tangage, lacet, 0))
	_tremble = maxf(0.0, _tremble - dt * 1.9)
	h_offset = randf_range(-1, 1) * _tremble * _tremble * 0.5
	v_offset = randf_range(-1, 1) * _tremble * _tremble * 0.5
