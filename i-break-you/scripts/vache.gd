class_name Vache
extends Node3D
## Une vache qui broute, et rien d'autre. En figurine sur son carré d'herbe, une marguerite pas encore mangée au coin de la bouche.

const COU := Vector3(0, 1.28, -0.86)

var relevee := false  ## Elle lève la tête et regarde droit devant, l'air de réfléchir.
var _tete := MeshInstance3D.new()
var _queue := MeshInstance3D.new()
var _t := randf() * 9.0
var _haut := 0.0

static var _mailles: Array[ArrayMesh] = []


func _ready() -> void:
	if _mailles.is_empty():
		_mailles = [_corps(), _dessine_tete(), _dessine_queue()]
	var n := MeshInstance3D.new()
	n.mesh = _mailles[0]
	add_child(n)
	_tete.mesh = _mailles[1]
	_tete.position = COU
	add_child(_tete)
	_queue.mesh = _mailles[2]
	_queue.position = Vector3(0, 1.5, 0.98)
	add_child(_queue)


static func _corps() -> ArrayMesh:
	var blanc := Color(1.0, 0.97, 0.9)
	var brun := Color(0.62, 0.3, 0.2)
	var sabot := Color(0.26, 0.18, 0.2)
	var f := Formes.new().lisse()
	f.cylindre(1.3, 1.24, 0.14, Vector3(0, 0.07, 0.05), Color(0.42, 0.72, 0.32), Vector3.ZERO, 14)  # Le socle.
	f.boule(Vector3(0.56, 0.58, 1.02), Vector3(0, 1.2, 0.08), blanc, 12, 8)
	f.boule(Vector3(0.5, 0.52, 0.5), Vector3(0, 1.28, -0.6), blanc, 10, 7)
	# Les taches, un peu plus gonflées que la robe.
	f.boule(Vector3(0.36, 0.4, 0.4), Vector3(0.25, 1.4, 0.3), brun, 9, 6)
	f.boule(Vector3(0.3, 0.32, 0.34), Vector3(-0.3, 1.24, -0.3), brun, 9, 6)
	f.boule(Vector3(0.28, 0.3, 0.3), Vector3(-0.26, 1.42, 0.68), brun, 9, 6)
	for x: float in [-0.32, 0.32]:
		for z: float in [-0.58, 0.72]:
			f.cylindre(0.13, 0.17, 0.75, Vector3(x, 0.55, z), blanc, Vector3.ZERO, 7)
			f.cylindre(0.16, 0.14, 0.16, Vector3(x, 0.2, z), sabot, Vector3.ZERO, 7)
	f.boule(Vector3(0.25, 0.18, 0.27), Vector3(0, 0.7, 0.45), Color(1.0, 0.68, 0.66), 8, 5)
	return f.maillage()


## Son articulation est à l'encolure ; droite devant elle, elle regarde.
static func _dessine_tete() -> ArrayMesh:
	var blanc := Color(1.0, 0.97, 0.9)
	var brun := Color(0.62, 0.3, 0.2)
	var f := Formes.new().lisse()
	f.cylindre(0.33, 0.22, 0.7, Vector3(0, 0.12, -0.22), blanc, Vector3(-1.15, 0, 0), 9)
	f.boule(Vector3(0.27, 0.29, 0.36), Vector3(0, 0.3, -0.62), brun, 10, 7)
	f.boule(Vector3(0.1, 0.2, 0.3), Vector3(0, 0.4, -0.76), blanc, 8, 5)
	f.boule(Vector3(0.25, 0.2, 0.2), Vector3(0, 0.18, -0.94), Color(1.0, 0.72, 0.68), 10, 6)
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3(0.24, 0.1, 0.12), Vector3(0.36 * s, 0.4, -0.5), brun, 8, 5)
		f.cylindre(0.065, 0.02, 0.3, Vector3(0.18 * s, 0.64, -0.52), Color(1.0, 0.88, 0.62), Vector3(0, 0, -0.45 * s), 6)
		f.boule(Vector3(0.075, 0.1, 0.07), Vector3(0.19 * s, 0.4, -0.84), Color.WHITE, 7, 5)
		f.boule(Vector3(0.045, 0.06, 0.04), Vector3(0.2 * s, 0.38, -0.9), Color(0.1, 0.08, 0.16), 6, 4)
		f.boule(Vector3(0.035, 0.045, 0.03), Vector3(0.09 * s, 0.2, -1.12), Color(0.55, 0.25, 0.28), 5, 4)
	# La clochette, et la marguerite qu'elle mâche.
	f.cylindre(0.27, 0.25, 0.09, Vector3(0, 0.1, -0.24), Color(0.9, 0.26, 0.24), Vector3(-1.15, 0, 0), 9)
	f.cylindre(0.15, 0.08, 0.2, Vector3(0, -0.26, -0.36), Color(0.98, 0.76, 0.3), Vector3.ZERO, 8)
	f.cylindre(0.018, 0.018, 0.42, Vector3(0.3, 0.1, -1.02), Color(0.35, 0.65, 0.3), Vector3(0, 0, 1.15), 4)
	f.boule(Vector3(0.09, 0.09, 0.09), Vector3(0.5, 0.19, -1.02), Color(1.0, 0.8, 0.25), 6, 4)
	for k in 6:
		var a := k * TAU / 6.0
		f.boule(Vector3(0.065, 0.065, 0.03), Vector3(0.5 + 0.11 * cos(a), 0.19 + 0.11 * sin(a), -1.02), Color.WHITE, 5, 3)
	return f.maillage()


static func _dessine_queue() -> ArrayMesh:
	var f := Formes.new().lisse()
	f.cylindre(0.035, 0.05, 0.75, Vector3(0, -0.36, 0.06), Color(1.0, 0.97, 0.9), Vector3(-0.14, 0, 0), 5)
	return f.boule(Vector3(0.1, 0.17, 0.1), Vector3(0, -0.8, 0.12), Color(0.62, 0.3, 0.2), 7, 5).maillage()


func _process(dt: float) -> void:
	_t += dt
	_haut = move_toward(_haut, 1.0 if relevee else 0.0, dt * 1.6)
	var k := smoothstep(0.0, 1.0, _haut)
	var mache := sin(_t * 6.5)
	_tete.rotation = Vector3(lerpf(-0.98 + 0.07 * mache, 0.04 * mache, k), 0.16 * sin(_t * 0.6) * (1.0 - k), 0.05 * sin(_t * 3.25))
	_queue.rotation.z = 0.55 * sin(_t * 1.9) * maxf(0.2, sin(_t * 0.5))
