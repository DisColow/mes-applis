class_name SolDefi
extends Sol
## Le sol d'un défi : un terrain plat aux couleurs du défi, avec un talus tout autour. Même grille que le monde ordinaire :
## le relief et la peinture d'une carte de l'éditeur s'y posent pareil.

const COTE_JEU := 46.0  ## Demi-largeur du terrain.
const NORD := -110.0

var herbe := Color(0.5, 0.8, 0.38)


func _init() -> void:  # Pas de super() : un terrain de défi a son propre relief.
	_base.resize(NX * NZ)
	for j in NZ:
		for i in NX:
			_base[j * NX + i] = _talus(X0 + i * PAS, Z0 - j * PAS)
	_brut = _base.duplicate()
	_hauteurs = _base.duplicate()


## Tout revient à zéro au bord de la grille, pour se raccorder aux montagnes.
static func _talus(x: float, z: float) -> float:
	var h := 2.4 * sin(clampf((absf(x) - COTE_JEU - 1.0) / 16.0, 0.0, 1.0) * PI) * smoothstep(21.0, 12.0, z)
	return maxf(h, 3.5 * sin(clampf((NORD - 1.0 - z) / 40.0, 0.0, 1.0) * PI) * smoothstep(64.0, 56.0, absf(x)))


## De grands carreaux, comme une piste de cirque.
func _herbe(x: float, z: float) -> Color:
	if absf(x) > COTE_JEU or z < NORD:
		return herbe.darkened(0.12)
	return herbe if (floori(x / 8.0) + floori(z / 8.0)) % 2 == 0 else Color(herbe.lightened(0.16), herbe.a)


## Une dalle après l'autre, sans le cache du monde ordinaire : l'écran de chargement avance entre deux.
func construit_dalle(d: int) -> void:
	var m := _maille(d)
	_dalles[d].mesh = m[0]
	_formes[d].shape = m[1]


func construit() -> void:
	for d in COLONNES * RANGEES:
		construit_dalle(d)
