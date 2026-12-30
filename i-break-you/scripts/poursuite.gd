class_name Poursuite
extends RefCounted
## La course-poursuite : l'Hippopotanorme, un broyeur de NORMA haut comme un immeuble, court derrière Ibrek et sa planche.
## Ici, le parcours et ses règles, sans rien construire : le tracé, le relief, les cinq tronçons, ce qu'on y pose, les médailles.
## Le déroulement est dans terrain_poursuite.gd, la bête dans hippopotanorme.gd, l'écran dans poursuite_vue.gd.
##
## On mesure tout avec deux nombres : `s`, les mètres parcourus (z = -s), et `d`, l'écart au milieu de la route.

const PARTIE := -20
const NIVEAU := 12
const ROUTE := 7.0  ## Demi-largeur de la route.
const DEBUT := -120.0
const FIN := 2540.0
const DEPART := 14.0
const RAVIN := [2420.0, 2437.0]  ## Le vide du dernier saut.
const ARRIVEE := 2470.0
const PLUS_BAS := 3.0  ## L'autre bord du ravin est plus bas : on l'atteint même en étant passé un peu lentement.
const FOND := 34.0

## `face` : la caméra se retourne et montre la bête. `vite` : l'allure de la bête. `virages`, `bosses` : de 0 à 1.
## Chaque tronçon commence par un point de reprise.
const TRONCONS: Array[Dictionary] = [
	{"nom": "LA CAMPAGNE", "dit": "Suis les pièces !", "s": 0.0, "face": false, "vite": 22.3, "virages": 0.8, "bosses": 1.0,
		"herbe": Color(0.52, 0.82, 0.36), "route": Color(0.95, 0.79, 0.52)},
	{"nom": "LE VILLAGE", "dit": "Ne te retourne pas… Trop tard.", "s": 540.0, "face": true, "vite": 23.4, "virages": 0.25, "bosses": 0.0,
		"herbe": Color(0.66, 0.83, 0.36), "route": Color(0.86, 0.7, 0.56)},
	{"nom": "LA FORÊT", "dit": "Entre les arbres !", "s": 980.0, "face": false, "vite": 23.2, "virages": 1.0, "bosses": 0.8,
		"herbe": Color(0.3, 0.68, 0.42), "route": Color(0.72, 0.6, 0.42)},
	{"nom": "LA ZONE GRISE", "dit": "Elle mange même les immeubles.", "s": 1500.0, "face": true, "vite": 24.0, "virages": 0.25, "bosses": 0.0,
		"herbe": Color(0.76, 0.76, 0.83, 0.0), "route": Color(0.5, 0.52, 0.62)},
	{"nom": "LE CANYON", "dit": "Il n'y a plus de place pour deux.", "s": 1930.0, "face": false, "vite": 24.0, "virages": 0.8, "bosses": 0.7,
		"herbe": Color(0.93, 0.6, 0.4, 0.0), "route": Color(0.98, 0.8, 0.56)},
	{"nom": "LE GRAND SAUT", "dit": "TURBO, et ne regarde pas en bas !", "s": 2235.0, "face": false, "vite": 24.2, "virages": 0.0, "bosses": 0.0,
		"herbe": Color(0.96, 0.52, 0.38, 0.0), "route": Color(1.0, 0.82, 0.58)},
]

## Or : pas croqué une seule fois. Argent : deux fois au plus. Bronze : arrivé.
const CROQUES := [999, 2, 0]


static func troncon(s: float) -> int:
	var k := 0
	for i in TRONCONS.size():
		if s >= TRONCONS[i].s:
			k = i
	return k


## Une valeur qui passe en douceur d'un tronçon au suivant.
static func _fondu(s: float, cle: String, large := 45.0) -> float:
	var v := float(TRONCONS[0][cle])
	for i in range(1, TRONCONS.size()):
		v = lerpf(v, float(TRONCONS[i][cle]), smoothstep(TRONCONS[i].s - large, TRONCONS[i].s + large, s))
	return v


static func teinte(s: float, cle: String) -> Color:
	var c: Color = TRONCONS[0][cle]
	for i in range(1, TRONCONS.size()):
		c = c.lerp(TRONCONS[i][cle], smoothstep(TRONCONS[i].s - 14.0, TRONCONS[i].s + 14.0, s))
	return c


## Le milieu de la route.
static func axe(s: float) -> float:
	return (17.0 * sin(s / 92.0) + 6.0 * sin(s / 43.0 + 1.0)) * _fondu(s, "virages") * smoothstep(30.0, 130.0, s)


## La direction de la route, comme un cap de héros : 0 = vers le nord.
static func cap(s: float) -> float:
	return -atan2(axe(s + 2.0) - axe(s - 2.0), 4.0)


static func ecart(p: Vector3) -> float:
	return p.x - axe(-p.z)


static func point(s: float, d := 0.0) -> Vector3:
	return Vector3(axe(s) + d, hauteur(s, d), -s)


## Le canyon se resserre entre deux murs de roche.
static func canyon(s: float) -> float:
	return smoothstep(1925.0, 1965.0, s) * (1.0 - smoothstep(RAVIN[0] - 60.0, RAVIN[0] - 30.0, s))


## Jusqu'où il peut s'écarter du milieu.
static func large(s: float) -> float:
	return lerpf(20.0, 9.6, canyon(s))


static func hauteur(s: float, d: float) -> float:
	var y := (2.0 * sin(s / 44.0) + 0.8 * sin(s / 19.0)) * _fondu(s, "bosses") * smoothstep(30.0, 90.0, s)
	var a := absf(d)
	var k := canyon(s)
	var colline := 0.4 + 0.35 * sin(s / 61.0 + signf(d) * 1.3) + 0.25 * sin(s / 23.0 + d * 0.06)
	y += smoothstep(23.0, 72.0, a) * (13.0 + 17.0 * colline) * (1.0 - k)
	y += k * (smoothstep(10.5, 15.0, a) * (15.0 + 5.0 * sin(s / 17.0 + d)) + smoothstep(15.0, 60.0, a) * 12.0 * colline)
	if s > RAVIN[0]:
		var bord := 1.5 * sin(d * 0.35) * smoothstep(9.0, 16.0, a)
		if s < RAVIN[1] + bord:
			return -FOND
		y -= PLUS_BAS
		y += smoothstep(FIN - 45.0, FIN - 12.0, s) * 22.0
	return y


## Là où passe le bon chemin : les pièces le suivent, et rien de dur n'y est posé.
static func chemin(s: float) -> float:
	var face: bool = TRONCONS[troncon(s)].face
	return (4.4 if face else 5.0) * sin(s / (30.0 if face else 27.0)) * smoothstep(40.0, 80.0, s) * (1.0 - smoothstep(2330.0, 2370.0, s))


# --- Ce qu'on y pose --------------------------------------------------------------

## Toujours les mêmes choses aux mêmes places : la course s'apprend. {genre, quoi, s, d, rot, …}
static func elements() -> Array[Dictionary]:
	var l: Array[Dictionary] = []
	var de := RandomNumberGenerator.new()
	de.seed = 1789
	_campagne(l, de)
	_village(l, de)
	_foret(l, de)
	_zone_grise(l, de)
	_canyon(l, de)
	l.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.s < b.s)
	return l


static func _objet(l: Array[Dictionary], quoi: String, s: float, d: float, rot := 0.0) -> void:
	l.append({"genre": "objet", "quoi": quoi, "s": s, "d": d, "rot": rot})


## Une chose dure sur la route, à côté du bon chemin.
static func _gene(l: Array[Dictionary], de: RandomNumberGenerator, quoi: String, s: float, rot := 0.0, loin := 4.2) -> void:
	var c := chemin(s)
	var cote := -signf(c) if absf(c) > 1.2 else (1.0 if de.randf() < 0.5 else -1.0)
	_objet(l, quoi, s, clampf(c + cote * (loin + de.randf() * 1.6), -8.0, 8.0), rot)


static func _rampe(l: Array[Dictionary], s: float, d: float, large_ := 7.0, long := 9.0, haut := 2.3) -> void:
	l.append({"genre": "rampe", "s": s, "d": d, "large": large_, "long": long, "haut": haut})


static func _tapis(l: Array[Dictionary], s: float, d: float) -> void:
	l.append({"genre": "tapis", "s": s, "d": d})


static func _campagne(l: Array[Dictionary], de: RandomNumberGenerator) -> void:
	for p: Array in [[-34.0, 14.0], [-62.0, -14.5]]:  # De quoi grignoter pendant la présentation.
		l.append({"genre": "maison", "s": p[0], "d": p[1], "blocs": Vector3i(5, 2, 5), "teinte": 0, "graine": int(-p[0])})
	for s: int in range(70, 520, 34):
		_gene(l, de, ["tacot", "tracteur", "citadine"][(s / 34) % 3], s, de.randf_range(-0.5, 0.5), 4.8)
	for s: float in [96.0, 214.0, 330.0, 452.0]:  # Des barrières en travers : elles volent en éclats, et c'est tout l'intérêt.
		for k in 5:
			_objet(l, "cloture", s, -5.2 + 2.6 * k, 0.0)
	for s: float in [132.0, 266.0, 384.0, 492.0]:
		for k in 6:
			_objet(l, "botte", s + (k % 3) * 2.4, chemin(s) - 2.4 + 1.9 * (k % 2) + 0.9 * (k / 2), de.randf() * TAU)
	for s: int in range(24, 520, 13):
		var cote := 1.0 if (s / 13) % 2 else -1.0
		_objet(l, "arbre" if s % 3 else "sapin", s + de.randf_range(-3, 3), cote * de.randf_range(9.5, 18.0), de.randf() * TAU)
	for p: Array in [[176.0, -14.0], [300.0, 15.0], [420.0, -14.5]]:
		l.append({"genre": "maison", "s": p[0], "d": p[1], "blocs": Vector3i(5, 2, 6), "teinte": int(p[0]) % 3, "graine": int(p[0])})
	_rampe(l, 236.0, chemin(236.0))
	_rampe(l, 402.0, chemin(402.0))
	_tapis(l, 224.0, chemin(224.0))
	_tapis(l, 350.0, chemin(350.0))


static func _village(l: Array[Dictionary], de: RandomNumberGenerator) -> void:
	var k := 0
	for s: int in range(562, 950, 21):
		for cote: float in [-1.0, 1.0]:
			k += 1
			l.append({"genre": "maison", "s": s + 5.0 * cote, "d": cote * (13.6 + 1.6 * (k % 3)), "blocs": Vector3i(5, 2 + k % 2, 5 + k % 2), "teinte": k, "graine": k})
	for s: int in range(590, 950, 46):
		_gene(l, de, ["fourgon", "citadine", "tacot"][(s / 46) % 3], s, de.randf_range(-0.4, 0.4), 4.6)
	for s: int in range(572, 950, 38):
		_objet(l, "lampadaire", s, 8.4 if (s / 38) % 2 else -8.4, PI / 2)
	for s: float in [606.0, 702.0, 806.0, 902.0]:
		for i in 5:
			_objet(l, "caisse", s + 1.3 * (i % 2), chemin(s) - 2.6 + 1.3 * i, de.randf() * TAU)
	_tapis(l, 760.0, chemin(760.0))


static func _foret(l: Array[Dictionary], de: RandomNumberGenerator) -> void:
	for s: int in range(1006, 1488, 9):
		var c := chemin(s)
		for i in 5:
			var d := de.randf_range(-19.0, 19.0)
			if absf(d - c) > 3.5 and (absf(d) > 8.5 or i < 2):
				_objet(l, "sapin" if de.randf() < 0.7 else "arbre", s + de.randf_range(-3.0, 3.0), d, de.randf() * TAU)
	for s: float in [1072.0, 1216.0, 1352.0]:  # Des troncs couchés en travers : on saute, ou on y laisse son élan.
		l.append({"genre": "tronc", "s": s, "d": 0.0})
	_rampe(l, 1140.0, chemin(1140.0))
	_rampe(l, 1296.0, chemin(1296.0))
	_rampe(l, 1428.0, chemin(1428.0))
	_tapis(l, 1128.0, chemin(1128.0))
	_tapis(l, 1284.0, chemin(1284.0))


static func _zone_grise(l: Array[Dictionary], de: RandomNumberGenerator) -> void:
	var k := 0
	for s: int in range(1526, 1905, 30):
		for cote: float in [-1.0, 1.0]:
			k += 1
			l.append({"genre": "tour", "s": s + 7.0 * cote, "d": cote * 14.6, "blocs": Vector3i(4, 6 + (k * 5) % 5, 4), "teinte": k, "graine": 100 + k})
	for s: int in range(1548, 1905, 42):
		_gene(l, de, ["benne", "barriere", "sacs"][(s / 42) % 3], s, de.randf_range(-0.3, 0.3), 4.8)
	for s: int in range(1536, 1905, 34):
		_objet(l, "lampadaire", s, 8.4 if (s / 34) % 2 else -8.4, PI / 2)
	for s: float in [1590.0, 1734.0, 1850.0]:
		for i in 4:
			_objet(l, "bureau" if i % 2 else "photocopieuse", s + 1.4 * (i % 2), chemin(s) - 2.4 + 1.6 * i, de.randf_range(-0.6, 0.6))
	_tapis(l, 1690.0, chemin(1690.0))


static func _canyon(l: Array[Dictionary], de: RandomNumberGenerator) -> void:
	for s: int in range(1968, 2330, 31):
		_gene(l, de, ["barriere", "benne", "sacs", "fourgon"][(s / 31) % 4], s, de.randf_range(-0.3, 0.3), 4.6)
	for s: float in [2010.0, 2126.0, 2214.0]:
		for i in 4:
			_objet(l, "caisse", s + 1.3 * (i % 2), chemin(s) - 2.0 + 1.3 * i, de.randf() * TAU)
	_rampe(l, 2052.0, chemin(2052.0))
	_rampe(l, 2170.0, chemin(2170.0))
	_tapis(l, 2040.0, chemin(2040.0))
	_tapis(l, 2262.0, chemin(2262.0))
	for s: float in [2350.0, 2368.0, 2386.0]:  # La piste d'élan.
		for d: float in [-4.0, 0.0, 4.0]:
			_tapis(l, s, d)
	_rampe(l, RAVIN[0] - 11.5, 0.0, 15.0, 11.0, 3.4)
	for k in 7:
		_objet(l, "cloture", ARRIVEE + 28.0, -7.5 + 2.5 * k, 0.0)


## Les pièces, par files de huit le long du bon chemin. [s, d]
static func pieces() -> PackedVector2Array:
	var l := PackedVector2Array()
	var s := 48.0
	while s < 2340.0:
		for k in 8:
			l.append(Vector2(s + 3.4 * k, chemin(s + 3.4 * k)))
		s += 62.0
	return l


# --- Résultats --------------------------------------------------------------------

static func medaille_pour(croques: int) -> int:
	return 3 if croques <= CROQUES[2] else (2 if croques <= CROQUES[1] else 1)


static func medaille() -> int:
	return int(Jeu.records.get("POURSUITE MEDAILLE", 0.0))


static func record(quoi: String) -> float:
	return Jeu.records.get("POURSUITE " + quoi, -1.0)


## Garde ce qui est mieux qu'avant. Rend la liste de ce qui vient de tomber : "TEMPS", "PIECES".
static func retiens(croques: int, temps: float, pieces_: int) -> Array[String]:
	var l: Array[String] = []
	var m := medaille_pour(croques)
	if m > medaille():
		Jeu.records["POURSUITE MEDAILLE"] = float(m)
	if record("TEMPS") < 0.0 or temps < record("TEMPS"):
		Jeu.records["POURSUITE TEMPS"] = temps
		l.append("TEMPS")
	if pieces_ > record("PIECES"):
		Jeu.records["POURSUITE PIECES"] = float(pieces_)
		l.append("PIECES")
	Jeu.enregistre()
	return l


static func suite(croques: int) -> String:
	match medaille_pour(croques):
		3:
			return "Pas une égratignure. Elle a encore faim."
		2:
			return "Pour l'or : ne pas se faire croquer du tout."
	return "Pour l'argent : se faire croquer deux fois au plus."
