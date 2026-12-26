class_name Formes
extends RefCounted
## Assemble des formes simples en un seul maillage à facettes, coloré par sommet.
## Un personnage entier tient ainsi en quelques appels de dessin.

static var _materiau: StandardMaterial3D

var _sommets := PackedVector3Array()
var _normales := PackedVector3Array()
var _couleurs := PackedColorArray()


static func materiau() -> StandardMaterial3D:
	if _materiau == null:
		_materiau = StandardMaterial3D.new()
		_materiau.vertex_color_use_as_albedo = true
		_materiau.vertex_color_is_srgb = true
		_materiau.roughness = 1.0
		_materiau.metallic_specular = 0.1
	return _materiau


func ajoute(m: PrimitiveMesh, t: Transform3D, coul: Color, variation := 0.05) -> Formes:
	var a := m.get_mesh_arrays()
	var vs: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var idx: PackedInt32Array = a[Mesh.ARRAY_INDEX]
	for i in range(0, idx.size(), 3):
		var p0 := t * vs[idx[i]]
		var p1 := t * vs[idx[i + 1]]
		var p2 := t * vs[idx[i + 2]]
		var n := (p2 - p0).cross(p1 - p0)
		if n.length_squared() < 1e-12:
			continue
		n = n.normalized()
		# Teinte légèrement différente selon l'orientation : l'aspect « papier plié ».
		var c := coul.lightened(variation * absf(sin(n.x * 7.0 + n.z * 11.0 + n.y * 5.0)))
		for p: Vector3 in [p0, p1, p2]:
			_sommets.append(p)
			_normales.append(n)
			_couleurs.append(c)
	return self


## Triangle libre, dont la face visible est celle d'où l'on voit a, b, c dans le sens horaire.
func triangle(a: Vector3, b: Vector3, c: Vector3, coul: Color) -> void:
	var n := (c - a).cross(b - a).normalized()
	for p: Vector3 in [a, b, c]:
		_sommets.append(p)
		_normales.append(n)
		_couleurs.append(coul)


func boite(taille: Vector3, pos: Vector3, coul: Color, rot := Vector3.ZERO) -> Formes:
	var m := BoxMesh.new()
	m.size = taille
	return ajoute(m, Transform3D(Basis.from_euler(rot), pos), coul)


func boule(rayon: Vector3, pos: Vector3, coul: Color, cotes := 7, anneaux := 4) -> Formes:
	var m := SphereMesh.new()
	m.radius = 1.0
	m.height = 2.0
	m.radial_segments = cotes
	m.rings = anneaux
	return ajoute(m, Transform3D(Basis.from_scale(rayon), pos), coul)


func cylindre(bas: float, haut: float, h: float, pos: Vector3, coul: Color, rot := Vector3.ZERO, cotes := 7) -> Formes:
	var m := CylinderMesh.new()
	m.bottom_radius = bas
	m.top_radius = haut
	m.height = h
	m.radial_segments = cotes
	m.rings = 0
	return ajoute(m, Transform3D(Basis.from_euler(rot), pos), coul)


func maillage() -> ArrayMesh:
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = _sommets
	a[Mesh.ARRAY_NORMAL] = _normales
	a[Mesh.ARRAY_COLOR] = _couleurs
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	m.surface_set_material(0, materiau())
	return m


func noeud() -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = maillage()
	return n
