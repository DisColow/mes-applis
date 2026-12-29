class_name Decor
extends MeshInstance3D
## Ce qui est accroché à un bâtiment : une enseigne, une porte de garage, une cloche. Ses `appuis` sont des blocs. Quand
## plus de la moitié sont cassés, il se décroche, tombe et éclate. Si tout un pan part d'un coup, il part avec (voir Morceau).

const GRAVITE := 17.0

var monde: Node
var coul := Color.WHITE
var gros := 1.0  ## Rayon, pour savoir quand il touche le sol et combien de débris il fait.
var appuis := PackedInt32Array()
var clignote: Node3D  ## Un gyrophare : ce nœud s'allume et s'éteint.
var tourne: Node3D  ## Les ailes d'un moulin : ce nœud tourne sur lui-même.
var tombe := false
var _t := 0.0
var _vitesse := Vector3.ZERO
var _axe := Vector3.RIGHT
var _tour := 0.0


func _ready() -> void:
	set_physics_process(tombe)
	set_process(clignote != null or tourne != null)


func _process(dt: float) -> void:
	_t += dt
	if clignote:
		clignote.visible = fmod(_t, 0.7) < 0.35
	if tourne and not tombe:
		tourne.rotate_z(-0.7 * dt)


func perdu(b: Batiment) -> bool:
	var n := 0
	for i in appuis:
		n += b.vivants[i]
	return n * 2 < appuis.size() or n == 0


## Il se décroche, du côté du dernier coup.
func lache(elan: Vector3) -> void:
	if tombe:
		return
	tombe = true
	reparent(monde.destruction)
	_vitesse = Vector3(elan.x, 0, elan.z).limit_length(6.0) * randf_range(0.3, 0.8) + Vector3.UP * randf_range(0.5, 2.5)
	_axe = Vector3.UP.cross(_vitesse).normalized() if Vector2(_vitesse.x, _vitesse.z).length() > 0.3 else Vector3.RIGHT
	_tour = randf_range(0.6, 2.2)
	set_physics_process(true)


func _physics_process(dt: float) -> void:
	_vitesse.y -= GRAVITE * dt
	global_position += _vitesse * dt
	global_basis = Basis(_axe, _tour * dt) * global_basis
	_t += dt
	if global_position.y < monde.sol_sous(global_position) + gros * 0.4 or _t > 9.0:
		eclate()


func eclate() -> void:
	if is_queued_for_deletion():
		return
	var d: Destruction = monde.destruction
	for k in clampi(int(gros * 3.0), 2, 8):
		d.debris(global_position + Vector3(randf_range(-1, 1), randf_range(0, 0.6), randf_range(-1, 1)) * gros, coul, Vector3(randf_range(-3, 3), randf_range(1, 5), randf_range(-3, 3)))
	if gros > 0.9:
		d.poussiere(global_position, gros * 0.8, coul.lightened(0.4))
		Jeu.son("casse", -5.0, 1.15)
	queue_free()
