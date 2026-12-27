class_name Figurine
extends RefCounted
## Les personnages en figurines sur socle, dessinées en CAO (voir outils/modele_figurines.py).
## Rien ne se plie : elles sautillent, penchent et tombent d'un bloc, comme des pions qu'une main déplace.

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
		var genre := mat.resource_name.left(2)
		f.surface(m, k, claire if genre == "t_" else (sombre if genre == "s_" else mat.albedo_color))
	return f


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
