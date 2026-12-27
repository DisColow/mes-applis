class_name Modeles
extends RefCounted
## Les voitures, caisses et objets de rue dessinés dans 3D Builds (modeles/objets.glb, voir outils/).
## Un objet intact tient en un seul maillage, partagé par tous ses semblables. Ses pièces ne se séparent
## qu'une fois arrachées (voir epaves.gd).

const FICHIER := "res://modeles/objets.glb"
const TEINTES := {
	"citadine": [Color(0.93, 0.3, 0.25), Color(0.2, 0.62, 0.85), Color(1.0, 0.78, 0.22), Color(0.5, 0.82, 0.62)],
	"tacot": [Color(0.24, 0.62, 0.62), Color(0.85, 0.42, 0.24), Color(0.62, 0.7, 0.36)],
	"fourgon": [Color(0.36, 0.45, 0.78), Color(0.6, 0.62, 0.72)],
}

static var _bruts := {}  ## Objet -> pièce -> tableaux du maillage, plus « teinte » : les sommets à peindre.
static var _maillages := {}


static func a(quoi: String) -> bool:
	_lis()
	return _bruts.has(quoi)


static func pieces(quoi: String) -> Array:
	_lis()
	return _bruts[quoi].keys()


static func teinte(quoi: String) -> Color:
	return TEINTES[quoi].pick_random() if TEINTES.has(quoi) else Color.WHITE


## Le maillage de l'objet, sans les pièces qu'il a perdues.
static func maillage(quoi: String, coul: Color, sans: Array = []) -> ArrayMesh:
	var reste := pieces(quoi).filter(func(p: String) -> bool: return p not in sans)
	return _maillage(quoi, coul, reste, sans.is_empty())


static func piece(quoi: String, nom: String, coul: Color) -> ArrayMesh:
	return _maillage(quoi, coul, [nom], true)


## Seuls les objets intacts et les pièces détachées sont gardés : les carcasses sont toutes différentes.
static func _maillage(quoi: String, coul: Color, noms: Array, garde: bool) -> ArrayMesh:
	var cle := [quoi, coul, noms]
	if _maillages.has(cle):
		return _maillages[cle]
	var tout := []
	tout.resize(Mesh.ARRAY_MAX)
	var sommets := PackedVector3Array()
	var normales := PackedVector3Array()
	var couleurs := PackedColorArray()
	var uv := PackedVector2Array()
	var uv2 := PackedVector2Array()
	for nom: String in noms:
		var b: Dictionary = _bruts[quoi][nom]
		var c: PackedColorArray = b.tableaux[Mesh.ARRAY_COLOR].duplicate()
		for plage: Vector2i in b.teinte:
			for i in range(plage.x, plage.y):
				c[i] = coul
		sommets.append_array(b.tableaux[Mesh.ARRAY_VERTEX])
		normales.append_array(b.tableaux[Mesh.ARRAY_NORMAL])
		couleurs.append_array(c)
		uv.append_array(b.tableaux[Mesh.ARRAY_TEX_UV])
		uv2.append_array(b.tableaux[Mesh.ARRAY_TEX_UV2])
	tout[Mesh.ARRAY_VERTEX] = sommets
	tout[Mesh.ARRAY_NORMAL] = normales
	tout[Mesh.ARRAY_COLOR] = couleurs
	tout[Mesh.ARRAY_TEX_UV] = uv
	tout[Mesh.ARRAY_TEX_UV2] = uv2
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, tout)
	m.surface_set_material(0, Formes.materiau())
	if garde:
		_maillages[cle] = m
	return m


static func _lis() -> void:
	if not _bruts.is_empty():
		return
	var scene: Node3D = (load(FICHIER) as PackedScene).instantiate()
	for n: MeshInstance3D in scene.find_children("*", "MeshInstance3D"):
		var nom := String(n.name).split("_")
		var f := Formes.new()
		var plages: Array[Vector2i] = []
		for k in n.mesh.get_surface_count():
			var mat := n.mesh.surface_get_material(k) as BaseMaterial3D
			var debut := f.nombre()
			f.surface(n.mesh, k, mat.albedo_color)
			if mat.resource_name == "teinte":
				plages.append(Vector2i(debut, f.nombre()))
		_bruts.get_or_add(nom[0], {})[nom[1]] = {"tableaux": f.tableaux(), "teinte": plages}
	scene.free()
