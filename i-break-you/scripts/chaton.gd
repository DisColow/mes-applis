class_name Chaton
extends Node3D
## Un chaton à sauver, ou Chouquette. Dessiné dans 3D Builds (outils/dessin_chats.py) : une seule forme, assise,
## dont chaque morceau tourne autour de sa propre articulation. La robe se change en remplaçant ses couleurs.
## Il s'anime tout seul : il suffit de lui donner une pose, et quelqu'un à regarder.

enum Pose { ASSIS, CHUTE, PANIQUE, JOIE, PORTE, DORT }
enum Robe { ROUX, NUIT, NEIGE, CHOUQUETTE }

const MODELE := "res://modeles/chats.glb"
const DESSIN := ["f2984a", "c4622a", "fff2cc", "5fe08a"]  ## Poil, rayures, parties claires, yeux : voir dessin_chats.py.
const ROBES := [
	[Color(0.95, 0.6, 0.29), Color(0.77, 0.38, 0.16), Color(1.0, 0.95, 0.8), Color(0.37, 0.88, 0.54)],
	[Color(0.33, 0.33, 0.43), Color(0.21, 0.21, 0.3), Color(0.93, 0.92, 0.98), Color(1.0, 0.83, 0.25)],
	[Color(0.94, 0.91, 0.86), Color(0.7, 0.62, 0.58), Color(1.0, 1.0, 1.0), Color(0.35, 0.75, 1.0)],
	[Color(1.0, 0.7, 0.27), Color(0.93, 0.5, 0.13), Color(1.0, 0.96, 0.82), Color(0.35, 0.85, 0.62)],
]
const PLACES := {  ## Mêmes articulations que dans dessin_chats.py, en mètres.
	"corps": Vector3.ZERO, "tete": Vector3(0, 0.49, -0.02), "paupieres": Vector3.ZERO,
	"patteg": Vector3(-0.1, 0.33, -0.14), "patted": Vector3(0.1, 0.33, -0.14),
	"piedg": Vector3(-0.19, 0.07, -0.06), "piedd": Vector3(0.19, 0.07, -0.06),
	"queue": Vector3(0, 0.08, 0.24), "bout": Vector3(0, 0.02, 0.18),
}
const PARENTS := {"paupieres": "tete", "bout": "queue"}
const VOIT := 45.0  ## À cette distance, il voit arriver son sauveur et lui fait signe.

static var _mailles := {}

var robe := Robe.ROUX
var pose := Pose.ASSIS: set = _change_pose
var regarde: Node3D  ## Le héros, en général.
var ombrelle: MeshInstance3D
var _tout := Node3D.new()
var _os := {}
var _hasard := RandomNumberGenerator.new()  ## Le sien : ses clins d'œil ne dérangent pas le hasard du jeu.
var _t := _hasard.randf() * 10.0
var _depuis := 0.0  ## Temps passé dans cette pose.
var _clin := 2.0


static func cree(quelle: Robe) -> Chaton:
	var c := Chaton.new()
	c.robe = quelle
	return c


func _init() -> void:
	add_child(_tout)


func _ready() -> void:
	for nom: String in PLACES:
		var n := _piece("chat", nom)
		n.position = PLACES[nom]
		_os[nom] = n
		(_os[PARENTS[nom]] if PARENTS.has(nom) else _tout).add_child(n)
	if robe == Robe.CHOUQUETTE:
		for nom: String in ["corps", "tete"]:
			_os[nom].add_child(_piece("chouquette", nom))
	_os.paupieres.visible = false
	ombrelle = _piece("chat", "ombrelle")
	ombrelle.position = Vector3(0.33, 0.65, -0.14)
	ombrelle.rotation.z = 0.3
	ombrelle.visible = false
	_tout.add_child(ombrelle)
	_bouge(1.0)


func _piece(objet: String, nom: String) -> MeshInstance3D:
	var m := MeshInstance3D.new()
	m.mesh = _maille(objet + "_" + nom, robe)
	return m


static func _maille(nom: String, quelle: Robe) -> ArrayMesh:
	var cle := [nom, quelle]
	if not _mailles.has(cle):
		var scene: Node3D = (load(MODELE) as PackedScene).instantiate()
		var n: MeshInstance3D = scene.find_child(nom)
		var f := Formes.new()
		for k in n.mesh.get_surface_count():
			var mat := n.mesh.surface_get_material(k) as BaseMaterial3D
			var i := DESSIN.find(String(mat.resource_name))
			f.surface(n.mesh, k, ROBES[quelle][i] if i >= 0 and not nom.ends_with("ombrelle") else mat.albedo_color)
		_mailles[cle] = f.maillage()
		scene.free()
	return _mailles[cle]


func _change_pose(p: Pose) -> void:
	if p == pose:
		return
	pose = p
	_depuis = 0.0
	if not is_node_ready():
		return
	if p == Pose.CHUTE:
		ombrelle.visible = true
		create_tween().tween_property(ombrelle, "scale", Vector3.ONE, 0.45).from(Vector3(0.1, 0.8, 0.1)).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	else:
		ombrelle.visible = false


func _process(dt: float) -> void:
	if not is_visible_in_tree():
		return
	_t += dt
	_depuis += dt
	_bouge(1.0 - exp(-12.0 * dt))
	_clin -= dt
	if _clin < -0.13:
		_clin = _hasard.randf_range(1.5, 4.5)
	_os.paupieres.visible = pose in [Pose.PORTE, Pose.DORT] or (pose == Pose.JOIE and _depuis < 2.6) or (_clin < 0.0 and pose != Pose.PANIQUE)


## Perché : il se tourne vers son sauveur dès qu'il le voit ; sinon, il guette tout autour.
func guette(dt: float) -> void:
	if regarde and regarde.global_position.distance_to(global_position) < VOIT:
		var d := regarde.global_position - global_position
		rotation.y = lerp_angle(rotation.y, atan2(-d.x, -d.z), 1.0 - exp(-2.0 * dt))
	else:
		rotation.y += dt * 0.4


## Vise les angles de la pose, en douceur : k vaut 1 pour y être tout de suite.
func _bouge(k: float) -> void:
	var tete := Vector3(0.06 * sin(_t * 0.9), 0.35 * sin(_t * 0.55), 0.08 * sin(_t * 0.7))
	var pattes := [Vector3.ZERO, Vector3.ZERO]
	var pieds := [Vector3.ZERO, Vector3.ZERO]
	var queue := Vector3(0, 0.45 * sin(_t * 1.7), 0)
	var bout := Vector3(0, 0, 0.35 * sin(_t * 1.7 - 0.8))
	var tout := Vector3.ZERO
	var haut := 0.0
	var couche := 1.0 if pose == Pose.DORT else 0.0
	match pose:
		Pose.ASSIS:
			var vu := _vers_lui()
			if vu.length() < VOIT:
				tete = Vector3(clampf(atan2(vu.y, Vector2(vu.x, vu.z).length()), -0.55, 0.3), clampf(atan2(-vu.x, -vu.z), -1.0, 1.0), 0.1 * sin(_t * 3.0))
				if fmod(_t, 4.0) < 2.4:  # « Ici ! »
					pattes[1] = Vector3(0.3, 0, 2.5 + 0.35 * sin(_t * 11.0))
		Pose.CHUTE:  # Une patte tient l'ombrelle, le reste pédale dans le vide.
			tout = Vector3(0, 0, 0.16 * sin(_t * 2.4))
			pattes = [Vector3(0.7 + 0.5 * sin(_t * 9.0), 0, -0.6), Vector3(0, 0, 2.3)]
			pieds = [Vector3(-0.9 + 0.4 * sin(_t * 9.0), 0, -0.25), Vector3(-0.9 - 0.4 * sin(_t * 9.0), 0, 0.25)]
			tete = Vector3(-0.3, 0.3 * sin(_t * 1.5), -tout.z)
			queue = Vector3(-0.5, 0.5 * sin(_t * 5.0), 0)
		Pose.PANIQUE:
			var s := sin(_t * 26.0)
			pattes = [Vector3(0.6 * s, 0, -1.9), Vector3(-0.6 * s, 0, 1.9)]
			pieds = [Vector3(-1.0 + 0.5 * s, 0, -0.7), Vector3(-1.0 - 0.5 * s, 0, 0.7)]
			tete = Vector3(0.25, 0.4 * s, 0)
			queue = Vector3(0.4, 0.8 * s, 0)
		Pose.JOIE:
			var u := maxf(0.0, 1.0 - _depuis / 2.6)
			haut = 0.28 * absf(sin(_depuis * 7.0)) * u
			tete = Vector3(0.15, 0, 0.18 * sin(_depuis * 7.0))
			if u > 0.0:
				pattes = [Vector3(0.4, 0, -2.2), Vector3(0.4, 0, 2.2)]
		Pose.PORTE:  # Il ronronne : tout tremble un peu.
			tout = Vector3(0, 0, 0.05 * sin(_t * 2.0))
			haut = 0.006 * sin(_t * 55.0)
			tete = Vector3(-0.08, 0.12 * sin(_t * 0.8), 0.12 * sin(_t * 1.1))
			pattes = [Vector3(0.35 + 0.18 * sin(_t * 3.4), 0, 0), Vector3(0.35 - 0.18 * sin(_t * 3.4), 0, 0)]  # Et il pétrit.
		Pose.DORT:  # Le menton sur le comptoir, les pattes devant, le dos qui se soulève.
			tout = Vector3(0, 0, 0.03 * sin(_t * 1.6))
			tete = Vector3(-0.2 + 0.04 * sin(_t * 1.6), 0.1, 0.34)
			pattes = [Vector3(1.35, 0, 0.12), Vector3(1.35, 0, -0.12)]
			queue = Vector3(0, 0.9 + 0.08 * sin(_t * 1.1), 0)
			bout = Vector3(0, 0.7, 0)
	var souffle := 1.0 + 0.035 * sin(_t * 1.6) * couche
	_os.corps.scale = _os.corps.scale.lerp(Vector3.ONE.lerp(Vector3(1.2, 0.56 * souffle, 1.25), couche), k)
	for nom: String in ["tete", "patteg", "patted"]:  # Tout redescend avec le dos.
		var place: Vector3 = PLACES[nom]
		_os[nom].position = _os[nom].position.lerp(place.lerp(Vector3(place.x, 0.2 if nom == "tete" else 0.1, place.z - 0.17), couche), k)
	_tourne("tete", tete, k)
	_tourne("patteg", pattes[0], k)
	_tourne("patted", pattes[1], k)
	_tourne("piedg", pieds[0], k)
	_tourne("piedd", pieds[1], k)
	_tourne("queue", queue, k)
	_tourne("bout", bout, k)
	_tout.rotation = _tout.rotation.lerp(tout, k)
	_tout.position.y = haut


func _tourne(nom: String, vers: Vector3, k: float) -> void:
	var n: Node3D = _os[nom]
	n.rotation = n.rotation.lerp(vers, k)


## Où est celui qu'il regarde, vu de sa tête.
func _vers_lui() -> Vector3:
	if regarde == null or not regarde.is_inside_tree() or not is_inside_tree():
		return Vector3.INF
	return global_basis.orthonormalized().inverse() * (regarde.global_position + Vector3.UP * 1.5 - (global_position + Vector3.UP * 0.7))
