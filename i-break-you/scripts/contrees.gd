class_name Contrees
extends Node3D
## Les contrées de la Grande Plaine : ce qu'on y découvre, village de Velours, repères géants, lieux nommés.

const ROUX: Array[Color] = [Color(1.75, 0.85, 0.45), Color(1.9, 1.1, 0.4), Color(1.5, 0.6, 0.5)]  ## Multiplient la couleur du feuillage.
const CYPRES := Color(0.85, 1.15, 1.05)
const SOMBRE: Array[Color] = [Color(0.62, 0.8, 0.86), Color(0.72, 0.86, 0.72), Color(0.55, 0.74, 0.9)]

var monde: Monde


## Les repères géants, tels qu'on les voit de l'autre bout de la région (voir panorama.gd).
static func silhouettes() -> Array[Array]:
	return []


static func rangs_chats(_m: Monde) -> Array:
	return []


func batiment_tombe(_b: Batiment) -> void:
	pass


func sauve() -> Dictionary:
	return {}


func charge(_d: Dictionary) -> void:
	pass
