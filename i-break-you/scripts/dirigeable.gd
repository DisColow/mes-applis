class_name Dirigeable
extends Node3D
## Un dirigeable de NORMA, gris comme il se doit. Sous son ventre, une cuve de verre : les couleurs volées aux villages.

const VENTRE := -7.4  ## Hauteur de la trappe, sous le centre.

static var _coque: ArrayMesh
static var _helice: ArrayMesh

var vitesse := Vector3.ZERO
var _helices: Array[MeshInstance3D] = []
var _t := randf() * 9.0


func _ready() -> void:
	if _coque == null:
		_dessine()
	var n := MeshInstance3D.new()
	n.mesh = _coque
	add_child(n)
	for s: float in [-1.0, 1.0]:
		var h := MeshInstance3D.new()
		h.mesh = _helice
		h.position = Vector3(4.6 * s, -4.2, 7.4)
		add_child(h)
		_helices.append(h)
		var l := Label3D.new()
		l.text = "NORMA"
		l.font = load("res://polices/Bangers.ttf")
		l.font_size = 220
		l.outline_size = 0
		l.modulate = Color(0.86, 0.18, 0.2)
		l.pixel_size = 0.019
		l.position = Vector3(5.2 * s, 0.5, -1.0)
		l.rotation.y = PI / 2 * s
		add_child(l)


static func _dessine() -> void:
	var gris := Color(0.56, 0.59, 0.68)
	var sombre := Color(0.33, 0.35, 0.45)
	var rouge := Color(0.86, 0.18, 0.2)
	var f := Formes.new().lisse()
	f.boule(Vector3(5.0, 5.0, 15.0), Vector3.ZERO, gris, 10, 7)
	for z: float in [-9.0, -4.5, 4.5, 9.0]:  # Des cerclages, comme une armure.
		var r := 5.0 * sqrt(1.0 - z * z / 225.0) + 0.12
		f.cylindre(r, r, 0.5, Vector3(0, 0, z), sombre, Vector3(PI / 2, 0, 0), 12)
	f.cylindre(1.9, 0.5, 1.8, Vector3(0, 0, -14.6), rouge, Vector3(-PI / 2, 0, 0), 10)
	f.lisse(false)
	for a in 4:
		var b := Basis(Vector3.BACK, a * PI / 2 + PI / 4)
		f.boite(Vector3(0.4, 4.6, 4.2), b * Vector3(0, 4.0, 0) + Vector3(0, 0, 12.2), sombre, b.get_euler())
		f.boite(Vector3(0.5, 0.9, 4.3), b * Vector3(0, 6.2, 0) + Vector3(0, 0, 12.2), rouge, b.get_euler())
	f.boite(Vector3(3.0, 1.7, 9.0), Vector3(0, -5.7, -1.5), sombre)  # La nacelle.
	f.boite(Vector3(3.2, 0.5, 9.4), Vector3(0, -6.6, -1.5), rouge)
	f.boite(Vector3(3.06, 0.6, 6.4), Vector3(0, -5.5, -1.8), Color(1.0, 0.86, 0.4))
	f.boite(Vector3(2.3, 0.7, 3.4), Vector3(0, -7.0, -0.5), Color(0.14, 0.12, 0.2))  # La trappe.
	f.boite(Vector3(2.6, 0.2, 2.8), Vector3(0, -6.5, -7.2), sombre)  # Le balcon.
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(3.0, 0.4, 0.8), Vector3(3.2 * s, -4.2, 6.2), sombre)
		f.cylindre(0.7, 0.55, 2.2, Vector3(4.6 * s, -4.2, 6.2), rouge, Vector3(PI / 2, 0, 0), 8)
	var pots := [Color(0.98, 0.3, 0.3), Color(1.0, 0.62, 0.15), Color(1.0, 0.88, 0.25), Color(0.35, 0.85, 0.4), Color(0.25, 0.65, 1.0), Color(0.72, 0.42, 0.95)]
	for k in 6:  # Les couleurs volées.
		f.cylindre(1.25, 1.25, 0.75, Vector3(0, -5.4, 4.0 + k * 0.75), pots[k], Vector3(PI / 2, 0, 0), 10)
	for z: float in [3.5, 8.3]:
		f.cylindre(1.45, 1.45, 0.4, Vector3(0, -5.4, z), sombre, Vector3(PI / 2, 0, 0), 10)
	_coque = f.maillage()
	_helice = Formes.new().boite(Vector3(0.3, 3.4, 0.14), Vector3.ZERO, sombre).boite(Vector3(3.4, 0.3, 0.14), Vector3.ZERO, sombre).maillage()


## La trappe, dans le monde.
func trappe() -> Vector3:
	return global_transform * Vector3(0, VENTRE, -0.5)


func _process(dt: float) -> void:
	_t += dt
	position += vitesse * dt * Cinema.allure
	rotation.z = 0.035 * sin(_t * 0.8)
	for h in _helices:
		h.rotation.z += dt * 15.0
