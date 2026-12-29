class_name SolChutt
extends Sol
## Le sol de Chutt : une cuvette bien tranquille entourée de collines, et au nord la butte de l'Oreille.

const BUTTE := Vector2(0, -104)
const HAUT := 9.0


func _init() -> void:  # Pas de super() : ce village a son propre relief.
	_base.resize(NX * NZ)
	var bruit := FastNoiseLite.new()
	bruit.seed = 33
	bruit.frequency = 0.02
	for j in NZ:
		for i in NX:
			_base[j * NX + i] = _pente(X0 + i * PAS, Z0 - j * PAS, bruit)
	_brut = _base.duplicate()
	_hauteurs = _base.duplicate()


## Tout revient à zéro au bord de la grille, pour se raccorder aux montagnes.
static func _pente(x: float, z: float, bruit: FastNoiseLite) -> float:
	var h := HAUT * smoothstep(38.0, 13.0, Vector2(x, z).distance_to(BUTTE))
	h += maxf(0.0, 1.4 + 3.0 * bruit.get_noise_2d(x, z)) * smoothstep(16.0, 34.0, absf(x)) * smoothstep(12.0, -4.0, z)
	h += 7.0 * sin(clampf((absf(x) - 45.0) / 19.0, 0.0, 1.0) * PI) * smoothstep(20.0, 0.0, z)
	h += 9.0 * sin(clampf((-132.0 - z) / 50.0, 0.0, 1.0) * PI)
	return h * smoothstep(64.5, 58.0, absf(x))


func _herbe(_x: float, z: float) -> Color:
	return Color(0.5, 0.78, 0.5).lerp(Color(0.42, 0.7, 0.55), smoothstep(-50.0, -95.0, z))


## Sans le cache des dalles neuves, qui appartient au monde ordinaire.
func construit() -> void:
	for d in COLONNES * RANGEES:
		var m := _maille(d)
		_dalles[d].mesh = m[0]
		_formes[d].shape = m[1]
