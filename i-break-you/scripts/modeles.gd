class_name Modeles
extends RefCounted
## Les voitures, caisses, objets de rue, arbres et équipement du héros dessinés dans 3D Builds (dossier modeles/, voir outils/).
## Un objet intact tient en un seul maillage, partagé par tous ses semblables. Ses pièces ne se séparent
## qu'une fois arrachées (voir epaves.gd).

const FICHIERS := ["res://modeles/objets.glb", "res://modeles/arbres.glb", "res://modeles/engins.glb", "res://modeles/equipement.glb"]
const TEINTES := {
	"citadine": [Color(0.93, 0.3, 0.25), Color(0.2, 0.62, 0.85), Color(1.0, 0.78, 0.22), Color(0.5, 0.82, 0.62)],
	"tacot": [Color(0.24, 0.62, 0.62), Color(0.85, 0.42, 0.24), Color(0.62, 0.7, 0.36)],
	"fourgon": [Color(0.36, 0.45, 0.78), Color(0.6, 0.62, 0.72)],
}
## Un arbre est teinté en entier, comme le font les couleurs d'instance de la forêt : il ne change pas de
## couleur quand on l'arrache.
const NUANCES := {
	"sapin": [Color.WHITE, Color(1.25, 1.08, 0.72), Color(0.82, 0.93, 1.05), Color(0.9, 0.84, 0.8)],
	"arbre": [Color.WHITE, Color(1.0, 0.68, 0.62), Color(1.0, 1.17, 1.0), Color(0.72, 0.98, 0.95)],
}
const BOIS := ["tronc", "racines", "houppier", "cime"]  ## Ce que la nuance d'un arbre recouvre.
const CARCASSE := ["corps", "mat", "tronc", "racines", "houppier"]  ## Ce qui ne s'arrache jamais.

static var _bruts := {}  ## Objet -> pièce -> tableaux du maillage, plus « teinte » : les sommets à peindre.
static var _maillages := {}


static func a(quoi: String) -> bool:
	_lis()
	return _bruts.has(quoi)


static func pieces(quoi: String) -> Array:
	_lis()
	return _bruts[quoi].keys()


static func teinte(quoi: String) -> Color:
	var choix: Array = TEINTES.get(quoi, NUANCES.get(quoi, [Color.WHITE]))
	return choix.pick_random()


## Le maillage de l'objet, sans les pièces qu'il a perdues.
static func maillage(quoi: String, coul: Color, sans: Array = []) -> ArrayMesh:
	var reste := pieces(quoi).filter(func(p: String) -> bool: return p not in sans)
	return _maillage(quoi, coul, reste, sans.is_empty() or NUANCES.has(quoi))


## L'arbre de la forêt : ni racines, ni nid, ni pommes de pin, il y en a 400.
static func de_foret(quoi: String) -> ArrayMesh:
	_lis()
	return _maillage(quoi, Color.WHITE, ["tronc", "houppier", "cime"], true)


## La couleur moyenne de son feuillage, et sa taille : de quoi le résumer en trois cônes.
static func resume(quoi: String) -> Array:
	var a := de_foret(quoi).surface_get_arrays(0)
	var c := Color(0, 0, 0)
	var n := 0
	for k in (a[Mesh.ARRAY_VERTEX] as PackedVector3Array).size():
		if a[Mesh.ARRAY_VERTEX][k].y > 1.4:
			c += a[Mesh.ARRAY_COLOR][k]
			n += 1
	return [Color(c / maxi(n, 1), 1.0), de_foret(quoi).get_aabb()]


static func piece(quoi: String, nom: String, coul: Color) -> ArrayMesh:
	return _maillage(quoi, coul, [nom], true)


## Pour les engins faits en partie dans le jeu, comme l'enclume au bout de son poteau.
static func ajoute(f: Formes, quoi: String, t := Transform3D()) -> Formes:
	_lis()
	for nom: String in pieces(quoi):
		f.tableau(_bruts[quoi][nom].tableaux, t)
	return f


## Les carcasses de voitures ne sont pas gardées : elles sont toutes différentes.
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
		if NUANCES.has(quoi) and nom in BOIS and coul != Color.WHITE:
			for i in c.size():
				c[i] *= coul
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
	for f: String in FICHIERS:
		_lis_fichier(f)


static func _lis_fichier(fichier: String) -> void:
	var scene: Node3D = (load(fichier) as PackedScene).instantiate()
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
