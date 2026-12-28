class_name SolGris
extends Sol
## Le rez-de-chaussée de la ville grise : plat, réglementaire, couleur trottoir. Il se creuse comme l'autre.

const TROTTOIR := Color(0.66, 0.68, 0.71, 0.0)


func _init() -> void:  # Pas de super() : aucun relief à calculer, tout est nivelé.
	_base.resize(NX * NZ)
	_hauteurs.resize(NX * NZ)


func _herbe(_x: float, _z: float) -> Color:
	return TROTTOIR


## Sans le cache des dalles neuves, qui appartient au monde ordinaire.
func construit() -> void:
	for d in COLONNES * RANGEES:
		var m := _maille(d)
		_dalles[d].mesh = m[0]
		_formes[d].shape = m[1]
