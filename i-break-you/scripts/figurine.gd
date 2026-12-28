class_name Figurine
extends RefCounted
## Les personnages en figurines sur socle, dessinées en CAO (voir outils/modele_figurines.py).
## Rien ne se plie : elles sautillent, penchent et tombent d'un bloc, comme des pions qu'une main déplace.

## Les soldats de NORMA sont des jouets à ressort : personne dedans. Fer-blanc à la place de la peau, nez peint.
const FER_BLANC := {"f7c89a": Color("cdd6e0"), "ee9f78": Color("e8453c")}
const COU := 1.17  ## Au-dessus : la tête du soldat, posée sur un ressort.
const RESSORT := 0.13
const MODELE := "res://modeles/figurines.glb"

static var _pieces := {}  ## Nom de la figure -> maillage importé.


static func active() -> bool:
	return Jeu.reglages.figurines


## Ajoute une figure à des formes. Les parties teintées prennent les deux couleurs, claire et sombre.
static func ajoute(f: Formes, nom: String, claire := Color.WHITE, sombre := Color.WHITE) -> Formes:
	if _pieces.is_empty():
		var scene: Node3D = (load(MODELE) as PackedScene).instantiate()
		for p: MeshInstance3D in scene.find_children("*", "MeshInstance3D"):
			_pieces[String(p.name)] = p.mesh
		scene.free()
	var m: Mesh = _pieces[nom]
	for k in m.get_surface_count():
		var mat: BaseMaterial3D = m.surface_get_material(k)
		var coul: Color = {"claire": claire, "sombre": sombre}.get(mat.resource_name, mat.albedo_color)
		f.surface(m, k, _fer_blanc(mat, coul) if nom == "recrue" else coul)
	return f


## Le soldat de NORMA, en entier, sans sa tête ou seulement sa tête : elle saute quand on le casse.
static func soldat(f: Formes, claire: Color, sombre: Color, corps := true, tete := true) -> Formes:
	if _pieces.is_empty():
		ajoute(Formes.new(), "norma")
	var m: Mesh = _pieces.norma
	for k in m.get_surface_count():
		var mat: BaseMaterial3D = m.surface_get_material(k)
		var coul := _fer_blanc(mat, {"claire": claire, "sombre": sombre}.get(mat.resource_name, mat.albedo_color))
		if corps:
			f.surface(m, k, coul, -INF, COU)
		if tete:
			f.surface(m, k, coul, COU, INF, RESSORT)
	if corps:  # Le ressort du cou. Sans tête, il se détend.
		var n := 3 if tete else 5
		for k in n:
			f.cylindre(0.13, 0.13, 0.035, Vector3(0.0 if tete else 0.03 * k, COU + 0.02 + k * (0.05 if tete else 0.09), 0), Color("8d97a8"), Vector3(0.12, 0, 0.12 * (1 if k % 2 else -1)), 8)
	return f


static func _fer_blanc(mat: BaseMaterial3D, sinon: Color) -> Color:
	return FER_BLANC.get(mat.albedo_color.to_html(false), sinon)


## Le balancement d'une figure bousculée ou qui tire : elle penche, puis revient d'aplomb comme un culbuto.
class Culbuto:
	var angle := 0.0  ## Positif : penchée en arrière.
	var _v := 0.0

	func pousse(force: float) -> void:
		_v += force

	func avance(dt: float) -> void:
		_v += (-angle * 130.0 - _v * 5.0) * dt
		angle = clampf(angle + _v * dt, -0.55, 0.55)


## Pose un modèle : sauts selon l'allure (0 à 1), un coup à gauche, un coup à droite, et le balancement.
static func pose(modele: Node3D, pas: float, allure: float, c: Culbuto) -> void:
	modele.rotation.z = sin(pas) * 0.17 * allure
	modele.rotation.x = c.angle
	# Penchée, elle porte sur le bord de son socle : on la remonte d'autant pour qu'il ne s'enfonce pas.
	modele.position.y = absf(sin(pas)) * 0.3 * allure + absf(sin(c.angle)) * 0.44 * modele.scale.y
