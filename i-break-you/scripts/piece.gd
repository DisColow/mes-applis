class_name Piece
extends RigidBody3D
## Une pièce de machine arrachée : le héros la porte au-dessus de sa tête, puis la lance.
## Elle cogne une fois, puis reste par terre en souvenir.

var monde: Monde
var titre := ""
var portee := false
var _lancee := false
var _vitesse := Vector3.ZERO


func prepare(m: Monde, p: Machine.Partie) -> void:
	monde = m
	titre = p.titre
	mass = 30.0
	collision_layer = 0
	collision_mask = 0
	freeze = true
	contact_monitor = true
	max_contacts_reported = 3
	var s := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = p.taille
	s.shape = b
	add_child(s)
	m.add_child(self)
	global_transform = Transform3D(p.noeud.global_basis.orthonormalized(), p.centre_global())
	p.noeud.reparent(self)
	body_entered.connect(_choc)


## Portée à bout de bras, en travers.
func suit(pos: Vector3, cap: float) -> void:
	global_transform = Transform3D(Basis(Vector3.UP, cap + PI / 2), pos)


func part(vitesse: Vector3, lancee := true) -> void:
	portee = false
	_lancee = lancee
	freeze = false
	collision_layer = 64
	collision_mask = 1 | 2 | 128 if lancee else 1 | 2
	linear_velocity = vitesse
	angular_velocity = Vector3(randf_range(-7, 7), randf_range(-5, 5), randf_range(-7, 7))


func _physics_process(_dt: float) -> void:
	if not _lancee:
		return
	_vitesse = linear_velocity
	# Une trompe qui aspire avale volontiers ses propres pièces. Elle le regrette.
	var m := monde.machine
	if m and m.etat == Machine.Etat.ASPIRE and global_position.distance_to(m.bouche()) < 3.0:
		_choc(m)


func _choc(_corps: Node) -> void:
	if not _lancee:
		return
	_lancee = false
	var v := _vitesse
	set_deferred("collision_mask", 1 | 2)
	monde.zones.disque("piece", global_position, 2.3, Zones.HEROS)
	monde.frappe_zone(global_position, 2.3, 9.0 + monde.heros.degats(monde.niveau), v * 0.5)
	if monde.machine:
		monde.machine.recoit_piece(global_position)
	monde.destruction.texte(global_position + Vector3.UP * 1.5, "RETOUR À L'ENVOYEUR !", Color(1, 0.6, 0.25), 0.9)
	monde.secousse(global_position, 0.4)
	Jeu.son("boum", -3.0, 1.2)
	Jeu.vibre(60)
