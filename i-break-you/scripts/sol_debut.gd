class_name SolDebut
extends Sol
## Le sol du début de l'histoire : la cour de l'atelier au milieu des montagnes d'ordures, puis la route du hameau.
## Tout au nord, hors d'atteinte, une prairie plate : le village heureux du premier film.

const COUR := Rect2(-13, -37, 31, 46)  ## x, z, largeur, profondeur.
const TROUVAILLE := Vector2(37, -22)  ## Là où Odile trouve Ibrek.
const PRAIRIE := Vector2(0, -215)


func _init() -> void:  # Pas de super() : ce monde a son propre relief.
	_base.resize(NX * NZ)
	var bruit := FastNoiseLite.new()
	bruit.seed = 12
	bruit.frequency = 0.035
	for j in NZ:
		for i in NX:
			_base[j * NX + i] = _pente(X0 + i * PAS, Z0 - j * PAS, bruit)
	_hauteurs = _base.duplicate()


## Tout revient à zéro au bord de la grille, pour se raccorder aux montagnes.
static func _pente(x: float, z: float, bruit: FastNoiseLite) -> float:
	var p := Vector2(x, z)
	var hors := (p - p.clamp(COUR.position, COUR.end)).length()
	var ordures := (8.5 + 5.0 * bruit.get_noise_2d(x, z)) * smoothstep(1.5, 15.0, hors)
	ordures *= smoothstep(4.0, 14.0, absf(x)) if z < COUR.position.y else 1.0  # La route passe entre deux tas.
	ordures *= smoothstep(9.0, 17.0, p.distance_to(TROUVAILLE)) * smoothstep(21.5, 13.0, z)
	var collines := maxf(0.0, 2.5 + 5.0 * bruit.get_noise_2d(x * 0.6, z * 0.6)) * smoothstep(7.0, 30.0, absf(x)) * smoothstep(-296.0, -270.0, z)
	collines *= smoothstep(26.0, 48.0, p.distance_to(PRAIRIE))
	return lerpf(ordures, collines, smoothstep(-52.0, -74.0, z)) * smoothstep(64.5, 54.0, absf(x))


## Transparente là où l'herbe ne pousse pas.
func _herbe(x: float, z: float) -> Color:
	var terre := Color(0.8, 0.66, 0.52, 0.0).lerp(Color(0.72, 0.58, 0.55, 0.0), 0.5 + 0.5 * sin(x * 0.21 + z * 0.13))
	return terre.lerp(Color(0.5, 0.82, 0.42), smoothstep(-48.0, -72.0, z))


## Sans le cache des dalles neuves, qui appartient au monde ordinaire.
func construit() -> void:
	for d in COLONNES * RANGEES:
		var m := _maille(d)
		_dalles[d].mesh = m[0]
		_formes[d].shape = m[1]
