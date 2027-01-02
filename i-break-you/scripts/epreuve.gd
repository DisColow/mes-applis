class_name Epreuve
extends Node3D
## Ce qu'il y a à faire dans une grotte (voir grotte.gd), entre le vestibule et la salle du trésor.
## Une épreuve dessine le plan de sa caverne, y pose ce qu'il faut, et dit quand c'est réussi.

signal reussie

const VESTIBULE := {"c": Vector2(0, 2), "r": 10.5, "sol": 0.0, "haut": 9.5}

var g: Grotte
var faite := false


## Avant tout le reste : rien n'est encore construit.
func prepare() -> void:
	pass


## Les salles et les galeries (voir Caverne).
func nom() -> String:
	return ""


func plan() -> Array:
	return [VESTIBULE]


func maille() -> float:
	return 1.5


## Combien de cristaux le long des parois.
func combien() -> int:
	return 22


## Peut-on poser un décor là ?
func libre(_p: Vector2) -> bool:
	return true


## Le repère de la salle du trésor : position, et cap dans w.
func tresor() -> Vector4:
	return Vector4(0, 0, -78, 0)


func monte() -> void:
	pass


func regle_heros() -> void:
	pass


func objectif() -> String:
	return "Avance"


## Vers quoi pointe la flèche, ou rien.
func repere() -> Node3D:
	return null


func en_cours() -> bool:
	return false


## La partie reprend, et c'était déjà réussi.
func deja_faite() -> void:
	faite = true


func _gagne() -> void:
	faite = true
	reussie.emit()


static func corps(couche: int, forme: Shape3D, ou := Vector3.ZERO, anime := false) -> PhysicsBody3D:
	var b: PhysicsBody3D = AnimatableBody3D.new() if anime else StaticBody3D.new()
	b.collision_layer = couche
	b.collision_mask = 0
	var c := CollisionShape3D.new()
	c.shape = forme
	c.position = ou
	b.add_child(c)
	return b


static func pave(taille: Vector3) -> BoxShape3D:
	var b := BoxShape3D.new()
	b.size = taille
	return b


static func rond(r: float, h: float) -> CylinderShape3D:
	var c := CylinderShape3D.new()
	c.radius = r
	c.height = h
	return c


static func lueur(coul: Color, alpha := 1.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = Color(coul, alpha)
	if alpha < 1.0:
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	return m


## Une grosse grille qui sort du sol, ou qui y rentre.
class Grille extends AnimatableBody3D:
	const HAUT := 9.0
	var ouverte := false

	func _init(demi: float, coul: Color) -> void:
		collision_layer = 1
		collision_mask = 0
		sync_to_physics = false
		var c := CollisionShape3D.new()
		c.shape = Epreuve.pave(Vector3(demi * 2.0, HAUT + 6.0, 1.0))
		c.position.y = HAUT * 0.5 + 3.0
		add_child(c)
		var f := Formes.new()
		var n := ceili(demi / 0.85)
		for k in range(-n, n + 1):
			f.cylindre(0.2, 0.2, HAUT, Vector3(k * 0.85, HAUT * 0.5, 0), coul, Vector3.ZERO, 7)
			f.cylindre(0.3, 0.0, 0.7, Vector3(k * 0.85, HAUT + 0.3, 0), coul.lightened(0.3), Vector3.ZERO, 7)
		for y: float in [1.2, 4.2, 7.4]:
			f.boite(Vector3(demi * 2.0, 0.5, 0.5), Vector3(0, y, 0), coul.darkened(0.25))
		add_child(f.noeud())

	func bouge(ouvre: bool, vite := false) -> void:
		ouverte = ouvre
		var y := -HAUT - 7.0 if ouvre else 0.0
		if vite or not is_inside_tree():
			position.y = y + float(get_meta("y", 0.0))
			return
		var tw := create_tween().set_process_mode(Tween.TWEEN_PROCESS_PHYSICS)
		tw.tween_property(self, "position:y", y + float(get_meta("y", 0.0)), 1.1 if ouvre else 0.45).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN if ouvre else Tween.EASE_OUT)
		Jeu.son("arrache", -2.0, 0.7 if ouvre else 1.0)
