class_name Cornet
extends Node3D
## Un cornet acoustique de NORMA, sur son poteau. Il écoute le village et répète tout à l'Oreille.

var pv := 3.0  ## En coups ordinaires.
var casse := false
var _tete := Node3D.new()
var _t := randf() * 6.0
var _choc := 0.0


func _ready() -> void:
	var fer := Color(0.46, 0.48, 0.58)
	add_child(Formes.new().cylindre(0.55, 0.42, 0.3, Vector3(0, 0.15, 0), Color(0.6, 0.63, 0.74), Vector3.ZERO, 8) \
		.cylindre(0.13, 0.1, 2.2, Vector3(0, 1.3, 0), fer, Vector3.ZERO, 8).noeud())
	_tete.position.y = 2.4
	add_child(_tete)
	var f := Formes.new().lisse()
	f.cylindre(0.95, 0.16, 1.3, Vector3(0, 0.25, -0.5), Color(0.74, 0.77, 0.86), Vector3(PI / 2, 0, 0), 16)
	f.cylindre(0.8, 0.1, 0.1, Vector3(0, 0.25, -1.13), Color(0.2, 0.18, 0.3), Vector3(PI / 2, 0, 0), 16)
	f.boule(Vector3(0.3, 0.3, 0.45), Vector3(0, 0.25, 0.3), fer, 10, 7)
	f.boule(Vector3.ONE * 0.13, Vector3(0, 0.68, 0.25), Color(1.0, 0.8, 0.2), 8, 5)  # Le voyant.
	_tete.add_child(f.noeud())


func encaisse(centre: Vector3, rayon: float, part: float, village: Monde) -> int:
	if casse or centre.distance_to(global_position + Vector3.UP * clampf(centre.y - global_position.y, 0.3, 2.8)) > rayon + 0.7:
		return 0
	pv -= part
	_choc = 1.0
	if pv <= 0.0:
		casse = true
		for k in 9:
			village.destruction.debris(global_position + Vector3(0, 2.2, 0), Color(0.74, 0.77, 0.86), Vector3(randf_range(-5, 5), 6, randf_range(-5, 5)))
		village.destruction.poussiere(global_position + Vector3.UP * 1.5, 1.6, Color(0.9, 0.9, 1.0))
		village.casse.compte("cornet", Casse.Camp.NORMA, 1, global_position)
		village.gagne_xp(25)
		var tw := create_tween()
		tw.tween_property(_tete, "position", Vector3(0.8, 0.35, 0.4), 0.45).set_trans(Tween.TRANS_BOUNCE).set_ease(Tween.EASE_OUT)
		tw.parallel().tween_property(_tete, "rotation", Vector3(0.7, _tete.rotation.y, 1.9), 0.4)
	return 1


func _process(dt: float) -> void:
	if casse:
		return
	_t += dt
	_choc = move_toward(_choc, 0.0, dt * 2.5)
	_tete.rotation.y = 0.9 * sin(_t * 0.6)
	_tete.rotation.z = 0.35 * _choc * sin(_t * 40.0)
	_tete.scale = Vector3.ONE * (1.0 + 0.2 * _choc)


func deja_casse() -> void:
	casse = true
	_tete.position = Vector3(0.8, 0.35, 0.4)
	_tete.rotation = Vector3(0.7, 0, 1.9)
