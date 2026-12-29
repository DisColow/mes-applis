class_name Odile
extends Node3D
## Odile en figurine, au bord du hameau : grandes lunettes, casque sur les oreilles, tasse à la main.

var marche := 0.0  ## Son allure : de 0, elle attend, à 1, elle trotte.
var _modele := Node3D.new()
var _culbuto := Figurine.Culbuto.new()
var _t := 0.0

static var _maille: ArrayMesh


func _ready() -> void:
	add_child(_modele)
	if _maille == null:
		_maille = _dessine()
	var n := MeshInstance3D.new()
	n.mesh = _maille
	_modele.add_child(n)


static func _dessine() -> ArrayMesh:
	var peau := Color(0.73, 0.46, 0.33)
	var cheveux := Color(0.08, 0.56, 0.56)
	var pull := Color(0.98, 0.62, 0.12)
	var monture := Color(0.93, 0.2, 0.36)
	var casque := Color(0.28, 0.26, 0.4)
	var droit := Vector3(0, PI / 8, 0)  # Un pan bien en face, comme les autres figurines.
	var f := Formes.new()
	f.cylindre(0.46, 0.46, 0.08, Vector3(0, 0.04, 0), Color("63b34a"), Vector3.ZERO, 12)
	f.cylindre(0.46, 0.42, 0.04, Vector3(0, 0.1, 0), Color("63b34a"), Vector3.ZERO, 12)
	f.boite(Vector3(0.2, 0.05, 0.02), Vector3(0, 0.045, -0.455), Color("ffcc33"))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.16, 0.12, 0.32), Vector3(0.12 * s, 0.18, -0.04), Color(0.93, 0.93, 0.98))
		f.cylindre(0.085, 0.1, 0.5, Vector3(0.12 * s, 0.48, 0.01), Color(0.24, 0.3, 0.52), droit, 8)
	f.cylindre(0.235, 0.21, 0.12, Vector3(0, 0.76, 0), Color(0.24, 0.3, 0.52), droit, 8)
	f.cylindre(0.23, 0.27, 0.42, Vector3(0, 1.0, 0), pull, droit, 8)
	f.cylindre(0.27, 0.15, 0.1, Vector3(0, 1.26, 0), pull, droit, 8)
	f.cylindre(0.15, 0.14, 0.1, Vector3(0, 1.33, 0), pull.lightened(0.25), droit, 8)
	f.cylindre(0.085, 0.085, 0.16, Vector3(0, 1.42, 0), peau, droit, 8)  # Un cou de girafe.
	f.cylindre(0.13, 0.22, 0.12, Vector3(0, 1.53, -0.01), peau, droit, 8)
	f.cylindre(0.22, 0.225, 0.3, Vector3(0, 1.74, -0.01), peau, droit, 8)
	f.boite(Vector3(0.07, 0.15, 0.1), Vector3(0, 1.68, -0.25), peau.lightened(0.08))
	f.boite(Vector3(0.14, 0.03, 0.02), Vector3(0, 1.575, -0.2), Color(0.45, 0.12, 0.2))
	f.cylindre(0.27, 0.26, 0.14, Vector3(0, 1.93, 0.015), cheveux, droit, 8)
	f.cylindre(0.26, 0.12, 0.09, Vector3(0, 2.045, 0.015), cheveux, droit, 8)
	f.boite(Vector3(0.46, 0.5, 0.14), Vector3(0, 1.72, 0.19), cheveux)
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.1, 0.46, 0.16), Vector3(0.23 * s, 1.68, 0.12), cheveux, Vector3(0, 0, 0.18 * s))
		f.boite(Vector3(0.16, 0.11, 0.05), Vector3(0.11 * s, 1.89, -0.22), cheveux, Vector3(0, 0, 0.35 * s))  # La frange.
		f.cylindre(0.115, 0.115, 0.05, Vector3(0.115 * s, 1.755, -0.225), monture, Vector3(PI / 2, 0, 0), 10)
		f.cylindre(0.088, 0.088, 0.05, Vector3(0.115 * s, 1.755, -0.235), Color(1, 1, 0.97), Vector3(PI / 2, 0, 0), 10)
		f.boite(Vector3(0.045, 0.055, 0.02), Vector3(0.105 * s, 1.75, -0.265), Color(0.1, 0.08, 0.16))
		f.cylindre(0.1, 0.1, 0.09, Vector3(0.265 * s, 1.74, 0), casque, Vector3(0, 0, PI / 2), 10)  # Le casque.
		f.boite(Vector3(0.05, 0.3, 0.07), Vector3(0.255 * s, 1.9, 0), Color(0.9, 0.9, 0.95), Vector3(0, 0, 0.12 * s))
	f.boite(Vector3(0.5, 0.05, 0.07), Vector3(0, 2.08, 0), Color(0.9, 0.9, 0.95))
	f.boite(Vector3(0.03, 0.03, 0.24), Vector3(-0.24, 1.62, -0.13), casque, Vector3(-0.25, 0, 0))  # Le micro.
	f.boite(Vector3(0.09, 0.07, 0.07), Vector3(-0.2, 1.59, -0.26), casque)
	f.boite(Vector3(0.12, 0.38, 0.14), Vector3(0.31, 1.05, 0), pull, Vector3(0, 0, 0.1))  # Un bras tient la tasse.
	f.boite(Vector3(0.12, 0.13, 0.32), Vector3(0.33, 0.9, -0.16), pull)
	f.boite(Vector3(0.11, 0.12, 0.1), Vector3(0.33, 0.9, -0.36), peau)
	f.cylindre(0.08, 0.09, 0.17, Vector3(0.33, 0.98, -0.42), Color(0.97, 0.97, 1.0), Vector3.ZERO, 8)
	f.cylindre(0.07, 0.07, 0.02, Vector3(0.33, 1.066, -0.42), Color(0.35, 0.2, 0.12), Vector3.ZERO, 8)
	f.boite(Vector3(0.12, 0.34, 0.14), Vector3(-0.32, 1.06, 0), pull, Vector3(0, 0, -0.18))  # L'autre se pose sur la hanche.
	f.boite(Vector3(0.12, 0.3, 0.12), Vector3(-0.3, 0.86, -0.02), pull, Vector3(0, 0, 0.75))
	return f.maillage()


func sursaute() -> void:
	_culbuto.pousse(5.0)


func _process(dt: float) -> void:
	_t += dt
	_culbuto.avance(minf(dt, 0.03))
	Figurine.pose(_modele, _t * 9.0, marche, _culbuto)
	_modele.rotation.z += 0.02 * sin(_t * 1.6)
