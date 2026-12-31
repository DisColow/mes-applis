class_name SolVille
extends Sol
## Le sol de Normopole : une grande avenue qui ondule, pavée passé le massif, et le siège perché sur sa terrasse.

static var _dalles_neuves: Array[Array] = []
static var _dalles_de := 0


func _relief_ici(x: float, z: float, bruit: FastNoiseLite) -> float:
	return relief(x, z, bruit) + plateau(x, z)


func _herbe(_x: float, z: float) -> Color:
	if z < Monde.VILLE_Z:
		return Color(0.78, 0.77, 0.84, 0.0)  # Transparent = pas de l'herbe (voir ombrages/sol.gdshader).
	return Color(0.5, 0.72, 0.44)


func construit() -> void:
	var de := 0 if _plan == null or _plan.vide() else _plan.en_texte().hash()
	if _dalles_de != de or Carte.edition:
		_dalles_neuves = []
		_dalles_de = de
	_pose_dalles(_dalles_neuves)
