class_name SolZone
extends Sol
## Le sol d'une zone créée dans l'éditeur : à peine ondulé, prêt à être modelé. Tout revient à zéro au bord, pour se raccorder aux montagnes.

var theme := "prairie"


func _init(t := "prairie") -> void:  # Pas de super() : cette zone a son propre relief.
	theme = t
	_base.resize(NX * NZ)
	var bruit := FastNoiseLite.new()
	bruit.seed = 77
	bruit.frequency = 0.02
	for j in NZ:
		for i in NX:
			var x := X0 + i * PAS
			var z := Z0 - j * PAS
			_base[j * NX + i] = maxf(0.0, 0.8 + 1.6 * bruit.get_noise_2d(x, z)) * smoothstep(64.0, 46.0, absf(x)) * smoothstep(20.0, 0.0, z) * smoothstep(-316.0, -296.0, z)
	_brut = _base.duplicate()
	_hauteurs = _base.duplicate()


func _herbe(_x: float, _z: float) -> Color:
	return Mondes.THEMES[theme].sol


## Sans le cache des dalles neuves, qui appartient à la grande carte.
func construit() -> void:
	_cherche_roche()
	for d in COLONNES * RANGEES:
		var m := _maille(d)
		_dalles[d].mesh = m[0]
		_formes[d].shape = m[1]
