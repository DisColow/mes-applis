class_name Metiers
extends RefCounted
## Les bâtiments qu'on reconnaît à leur métier : caserne, centrale, commissariat, hôpital, église, station, garage.
## Ils sont faits des mêmes blocs que les autres, donc ils cassent et s'écroulent pareil (voir Batiment). Ce qui les fait
## reconnaître, portes, enseignes, cloche, est accroché à ces blocs et tombe avec eux (voir Decor).
##
## Pour en ajouter un : une ligne dans FICHES, une fonction du même nom qui remplit les blocs, et c'est tout.
## Une clé de FICHES ne change plus jamais : les cartes enregistrées la contiennent.

const T := Batiment.T
enum { SUD, EST, NORD, OUEST }  ## Les côtés d'un bâtiment. La façade est au sud, vers +z.

## parties : [ce qu'on construit, x, z] en mètres autour du centre. La première commande, les autres sont ses annexes.
## emprise : largeur et profondeur du tout, en blocs, façade au sud.
const FICHES := {
	"caserne": {"nom": "la caserne de pompiers", "emprise": Vector2i(13, 7), "camp": Casse.Camp.VILLAGE, "parties": [["caserne", 0, 0]]},
	"commissariat": {"nom": "le commissariat", "emprise": Vector2i(11, 8), "camp": Casse.Camp.NORMA, "parties": [["commissariat", 0, 0]]},
	"hopital": {"nom": "l'hôpital", "emprise": Vector2i(17, 8), "camp": Casse.Camp.VILLAGE, "parties": [["hopital", 0, 0]]},
	"eglise": {"nom": "l'église", "emprise": Vector2i(9, 15), "camp": Casse.Camp.VILLAGE, "parties": [["eglise", 0, 0]]},
	"garage": {"nom": "le garage", "emprise": Vector2i(11, 7), "camp": Casse.Camp.VILLAGE, "parties": [["garage", 0, 0]]},
	"station": {"nom": "la station essence", "emprise": Vector2i(12, 11), "camp": Casse.Camp.VILLAGE,
		"parties": [["boutique", -0.8, -5.6], ["auvent", -0.8, 3.2], ["totem", 8.4, 6.4]]},
	"centrale": {"nom": "la centrale électrique", "emprise": Vector2i(24, 16), "camp": Casse.Camp.NORMA,
		"parties": [["centrale", -9.6, 8.0], ["refroidisseur", -9.6, -4.8], ["refroidisseur", 8.0, -3.2], ["cheminee", 1.6, 8.6], ["pylone", 14.4, 9.6]]},
	# Les maisons : `maison` dit que leur construction est dans maisons.gd. Elles ne sont pas dans PLACES, c'est l'éditeur qui les pose.
	"chaumiere": {"nom": "la chaumière", "maison": true, "emprise": Vector2i(9, 7), "camp": Casse.Camp.VILLAGE, "parties": [["chaumiere", 0, 0]]},
	"colombages": {"nom": "la maison à colombages", "maison": true, "emprise": Vector2i(6, 6), "camp": Casse.Camp.VILLAGE, "parties": [["colombages", 0, 0]]},
	"chalet": {"nom": "le chalet", "maison": true, "emprise": Vector2i(9, 7), "camp": Casse.Camp.VILLAGE, "parties": [["chalet", 0, 0]]},
	"ferme": {"nom": "la ferme", "maison": true, "emprise": Vector2i(12, 9), "camp": Casse.Camp.VILLAGE, "parties": [["grange", -4.0, 0], ["silo", 6.4, -1.6]]},
	"moulin": {"nom": "le moulin à vent", "maison": true, "emprise": Vector2i(7, 7), "camp": Casse.Camp.VILLAGE, "parties": [["moulin", 0, 0]]},
	"villa": {"nom": "la villa moderne", "maison": true, "emprise": Vector2i(11, 10), "camp": Casse.Camp.VILLAGE, "parties": [["villa", 0, -1.6]]},
	"pilotis": {"nom": "la cabane sur pilotis", "maison": true, "emprise": Vector2i(7, 8), "camp": Casse.Camp.VILLAGE, "parties": [["pilotis", 0, 0]]},
	"champignon": {"nom": "la maison champignon", "maison": true, "emprise": Vector2i(9, 9), "camp": Casse.Camp.VILLAGE, "parties": [["champignon", 0, 0]]},
	"rangee": {"nom": "les maisons de ville", "maison": true, "emprise": Vector2i(9, 6), "camp": Casse.Camp.VILLAGE, "parties": [["rangee", 0, 0]]},
	# Les maisons du hameau, en objets de la cave : `cave` dit que leur construction est dans cave.gd.
	"theiere": {"nom": "la théière", "maison": true, "cave": true, "emprise": Vector2i(7, 7), "camp": Casse.Camp.VILLAGE, "parties": [["theiere", 0, 0]]},
	"allumettes": {"nom": "la boîte d'allumettes", "maison": true, "cave": true, "emprise": Vector2i(5, 5), "camp": Casse.Camp.VILLAGE, "parties": [["allumettes", 0, 0]]},
	"oeufs": {"nom": "la boîte à œufs", "maison": true, "cave": true, "emprise": Vector2i(7, 5), "camp": Casse.Camp.VILLAGE, "parties": [["oeufs", 0, 0]]},
	"silo_boite": {"nom": "le silo de maïs", "maison": true, "cave": true, "emprise": Vector2i(7, 7), "camp": Casse.Camp.VILLAGE, "parties": [["silo_boite", 0, 0]]},
	"lait": {"nom": "la brique de lait", "maison": true, "cave": true, "emprise": Vector2i(5, 5), "camp": Casse.Camp.VILLAGE, "parties": [["lait", 0, 0]]},
	"livre": {"nom": "la maison au livre", "maison": true, "cave": true, "emprise": Vector2i(5, 5), "camp": Casse.Camp.VILLAGE, "parties": [["livre", 0, 0]]},
	"chaussure": {"nom": "la godasse", "maison": true, "cave": true, "emprise": Vector2i(7, 3), "camp": Casse.Camp.VILLAGE, "parties": [["chaussure", 0, 0]]},
	"moulin_boite": {"nom": "le grand moulin", "maison": true, "cave": true, "emprise": Vector2i(7, 7), "camp": Casse.Camp.VILLAGE, "parties": [["moulin_boite", 0, 0]]},
	# Les attractions : leur construction est dans amusements.gd, et `surprise` dit ce qui arrive quand on les casse (voir Surprise).
	"chateau_eau": {"nom": "le château d'eau", "surprise": true, "emprise": Vector2i(7, 7), "camp": Casse.Camp.NORMA, "parties": [["chateau_eau", 0, 0]]},
	"dominos": {"nom": "les dominos géants", "surprise": true, "emprise": Vector2i(5, 18), "camp": Casse.Camp.NORMA,
		"parties": [["domino", 0, 13.6, 0], ["domino", 0, 10.4, 1], ["domino", 0, 7.2, 2], ["domino", 0, 2.4, 3], ["domino", 0, -2.4, 4], ["domino", 0, -7.2, 5], ["domino", 0, -13.6, 6]]},
	"bowling": {"nom": "le bowling géant", "surprise": true, "emprise": Vector2i(7, 18), "camp": Casse.Camp.NORMA, "parties": [["lanceur", 0, 12.0], ["fronton", 0, -13.6]]},
	"roue": {"nom": "la grande roue", "surprise": true, "emprise": Vector2i(10, 4), "camp": Casse.Camp.NORMA, "parties": [["roue", 0, 0]]},
	"distributeur": {"nom": "le distributeur de gommes", "surprise": true, "emprise": Vector2i(5, 5), "camp": Casse.Camp.NORMA, "parties": [["distributeur", 0, 0]]},
	"artifices": {"nom": "le stand de feux d'artifice", "surprise": true, "emprise": Vector2i(6, 5), "camp": Casse.Camp.NORMA, "parties": [["artifices", 0, 0]]},
	# Les tours géantes : leur construction est dans perchees.gd, et `perchee` dit qu'elles tiennent sur des pieds (voir Pilotis).
	"tour_broc": {"nom": "la tour de bric et de broc", "perchee": true, "emprise": Vector2i(10, 7), "camp": Casse.Camp.NORMA, "parties": [["broc", 0, 0]]},
	"tour_guet": {"nom": "la tour de guet", "perchee": true, "emprise": Vector2i(7, 8), "camp": Casse.Camp.NORMA, "parties": [["guet", 0, 0]]},
	"tour_archives": {"nom": "la tour des archives", "perchee": true, "emprise": Vector2i(13, 12), "camp": Casse.Camp.NORMA, "parties": [["archives", 0, 0]]},
	"tour_siege": {"nom": "le gratte-ciel de NORMA", "perchee": true, "emprise": Vector2i(16, 16), "camp": Casse.Camp.NORMA, "parties": [["siege", 0, 0]]},
}

## Où ils sont dans la première région (ceux de la ville sont dans Normopole) : [métier, x, z, quarts de tour]. 0 = façade vers +z, 1 = vers +x.
const PLACES := [["eglise", -37.0, -19.0, 0], ["station", 37.0, -55.0, 0], ["garage", 42.0, -14.0, 0], ["moulin_boite", -27.0, -57.0, 0]]

const ENCRE := Color(0.16, 0.13, 0.24)
const BLANC := Color(0.98, 0.97, 0.94)
const ROUGE := Color(0.88, 0.16, 0.15)
const JAUNE := Color(1.0, 0.8, 0.2)
const BLEU := Color(0.16, 0.38, 0.82)
const VERRE := Color(0.55, 0.88, 1.0)
const OR := Color(1.0, 0.78, 0.26)
const FER := Color(0.6, 0.65, 0.74)


## Construit tout le lieu, et renvoie ses bâtiments, le principal en premier. Reste à les placer puis à les finaliser.
static func construit(quoi: String, quart: int, monde: Node, rng: RandomNumberGenerator) -> Array[Batiment]:
	var tout: Array[Batiment] = []
	var fiche: Dictionary = FICHES[quoi]
	for p: Array in fiche.parties:
		var b := Batiment.new()
		b.monde = monde
		b.nom = fiche.nom
		b.metier = quoi
		b.camp = fiche.camp
		if fiche.has("maison"):
			Callable(Cave if fiche.has("cave") else Maisons, p[0]).call(b, rng)
		elif fiche.has("surprise"):
			Callable(Amusements, p[0]).callv([b, rng] + p.slice(3))
		elif fiche.has("perchee"):
			Callable(Perchees, p[0]).call(b, rng)
		else:
			Callable(Metiers, "_" + p[0]).call(b, rng)
		b.tourne(quart)
		if b.pieds:
			Pilotis.new(b).compte()
		b.position = Basis(Vector3.UP, posmod(quart, 4) * PI / 2) * Vector3(p[1], 0, p[2])
		if not tout.is_empty():
			b.principal = tout[0]
			tout[0].annexes.append(b)
		tout.append(b)
	if fiche.has("surprise"):
		Surprise.ajoute(quoi, tout[0], quart)
	return tout


static func emprise(quoi: String, quart: int) -> Vector2i:
	var e: Vector2i = FICHES[quoi].emprise
	return e if posmod(quart, 2) == 0 else Vector2i(e.y, e.x)


## Ce qui poussait ou traînait ici est-il pris sous ses murs ?
static func recouvre(centre: Vector3, demi: Vector2, p: Vector3) -> bool:
	return absf(p.x - centre.x) < demi.x + 0.8 and absf(p.z - centre.z) < demi.y + 0.8


## Ce qui est garé ou posé devant : [objet, x, z, cap, couleur], dans le repère de la façade.
static func alentours(quoi: String) -> Array:
	match quoi:
		"bowling":  # Dix quilles, en triangle.
			var l := []
			for r in 4:
				for k in r + 1:
					l.append(["quille_geante", (k - r * 0.5) * 1.55, -6.2 - 1.5 * r, 0.0])
			return l
		"caserne": return [["pompiers", -2.4, 7.4, 0.0]]
		"commissariat": return [["citadine", 5.2, 9.0, PI / 2 - 0.2, BLEU.lightened(0.1)]]
		"hopital": return [["fourgon", -8.4, 8.6, PI / 2, BLANC]]
		"garage": return [["tacot", 6.4, 8.0, 0.5, Color(0.55, 0.75, 0.5)]]
		"station": return [["pompe", -3.2, 3.2, 0.0], ["pompe", 1.6, 3.2, 0.0], ["citadine", -0.7, 6.2, PI / 2, JAUNE]]
	return []


# --- Des blocs --------------------------------------------------------------------

## Un point du bâtiment en mètres : x et z comptés en blocs depuis le centre du premier, y depuis le sol.
static func _p(b: Batiment, x: float, y: float, z: float) -> Vector3:
	return Vector3((x - (b.taille.x - 1) * 0.5) * T, y * T, (z - (b.taille.z - 1) * 0.5) * T)


static func _bloc(b: Batiment, x: int, y: int, z: int, mat: Batiment.Mat, coul: Color, rng: RandomNumberGenerator, pose: Variant = null) -> int:
	var i := b._case(Vector3i(x, y, z), Batiment.Genre.CUBE, mat, coul.lightened(rng.randf() * 0.07).darkened(rng.randf() * 0.06))
	if pose != null:
		b.poses[i] = pose
	return i


## Une boîte creuse, de x0 à x1, y0 à y1 et z0 à z1 compris. `plein` : les étages qui ont un plancher ou un toit.
## `teinte(x, y, z)` donne la couleur d'un bloc, ou Color.TRANSPARENT pour laisser un trou.
static func _murs(b: Batiment, x0: int, x1: int, y0: int, y1: int, z0: int, z1: int, plein: Array, mat: Batiment.Mat, rng: RandomNumberGenerator, teinte: Callable) -> void:
	for y in range(y0, y1 + 1):
		for x in range(x0, x1 + 1):
			for z in range(z0, z1 + 1):
				if (x == x0 or x == x1 or z == z0 or z == z1) or y in plein:
					var c: Color = teinte.call(x, y, z)
					if c.a > 0.0:
						_bloc(b, x, y, z, mat, c, rng)


## Une bordure fine tout autour d'un toit, un peu en saillie.
static func _corniche(b: Batiment, x0: int, x1: int, y: int, z0: int, z1: int, mat: Batiment.Mat, coul: Color, rng: RandomNumberGenerator, haut := 0.34) -> void:
	for x in range(x0, x1 + 1):
		for z in range(z0, z1 + 1):
			if x == x0 or x == x1 or z == z0 or z == z1:
				var dehors := Vector3(signf(x - x0 - 0.5) if x == x0 or x == x1 else 0.0, 0, signf(z - z0 - 0.5) if z == z0 or z == z1 else 0.0) * 0.1
				_bloc(b, x, y, z, mat, coul, rng, Transform3D(Basis.from_scale(Vector3(1.04, haut, 1.04)), dehors + Vector3(0, (haut - 1.0) * 0.5 * T, 0)))


## Une rangée de blocs en rond, chacun tourné vers le centre et ajusté à ses voisins : le mur est vraiment courbe.
## r : rayon en blocs, au milieu de la rangée ; pente : de combien il change d'une rangée à l'autre.
static func _anneau(b: Batiment, cx: float, cz: float, y: int, r: float, pente: float, epais: float, mat: Batiment.Mat, coul: Color, rng: RandomNumberGenerator) -> void:
	var l: Array[Array] = []
	for x in b.taille.x:
		for z in b.taille.z:
			var d := Vector2(x - cx, z - cz)
			if absf(d.length() - r) <= 0.62 and not b.blocs.has(Vector3i(x, y, z)):
				l.append([d.angle(), x, z])
	l.sort()
	var n := l.size()
	for k in n:
		var a: float = l[k][0]
		var avant := a - wrapf(a - float(l[(k + n - 1) % n][0]), 0.0, TAU) * 0.5
		var apres := a + wrapf(float(l[(k + 1) % n][0]) - a, 0.0, TAU) * 0.5
		var milieu := (avant + apres) * 0.5
		var large := 2.0 * (r + epais * 0.5) * tan((apres - avant) * 0.5)
		var vers := Vector3(cos(milieu), 0, sin(milieu))
		var base := Basis(vers.cross(Vector3.UP).normalized(), Vector3.UP, -vers)
		base = base * Basis(Vector3.RIGHT, atan(-pente)) * Basis.from_scale(Vector3(large * 1.015, sqrt(1.0 + pente * pente) * 1.01, epais))
		_bloc(b, l[k][1], y, l[k][2], mat, coul, rng, Transform3D(base, (Vector3(cx - l[k][1], 0, cz - l[k][2]) + vers * r) * T))


## Une vitre sur un côté d'un bloc. gx et gy l'étirent.
static func _vitre(b: Batiment, x: int, y: int, z: int, cote: int, coul := VERRE, gx := 1.0, gy := 1.0) -> void:
	var i: int = b.blocs.get(Vector3i(x, y, z), -1)
	if i < 0 or b._vitre[i] >= 0:
		return
	var t := Basis(Vector3.UP, cote * PI / 2)
	b._vitre[i] = b._vitres.size()
	b._vitres.append(Transform3D(t * Basis.from_scale(Vector3(gx, gy, 1.0)), Vector3((x - (b.taille.x - 1) * 0.5) * T, (y + 0.5) * T, (z - (b.taille.z - 1) * 0.5) * T) + t * Vector3(0, 0, T * 0.5)))
	b._teintes.append(Color(1.0, 0.86, 0.4) if coul == VERRE and b._vitres.size() % 6 == 0 else coul)


# --- Des décors -------------------------------------------------------------------

## Accroche un objet. ou : sa place, en blocs (voir _p) ; appuis : les cases qui le tiennent.
static func _accroche(b: Batiment, f: Formes, ou: Vector3, appuis: Array, coul: Color, gros := 1.0, cote := SUD) -> Decor:
	var d := Decor.new()
	d.monde = b.monde
	d.mesh = f.maillage()
	d.coul = coul
	d.gros = gros
	d.visibility_range_end = 100.0 + 70.0 * gros  # Les petites choses ne se voient plus de loin.
	d.transform = Transform3D(Basis(Vector3.UP, cote * PI / 2), _p(b, ou.x, ou.y, ou.z))
	for c: Vector3i in appuis:
		if b.blocs.has(c):
			d.appuis.append(b.blocs[c])
	assert(not d.appuis.is_empty(), "un décor doit tenir à quelque chose")
	b.decors.append(d)
	b.add_child(d)
	return d


static func _rangee(x0: int, x1: int, y: int, z: int) -> Array:
	return range(x0, x1 + 1).map(func(x: int) -> Vector3i: return Vector3i(x, y, z))


static func _mot(d: Node3D, mot: String, haut: float, ou: Vector3, coul := Color.WHITE, large := 99.0, police := "Bangers", tour := 0.0) -> void:
	var l := Label3D.new()
	l.text = mot
	l.font = load("res://polices/%s.ttf" % police)
	l.font_size = 96
	l.outline_size = 0
	l.line_spacing = -14.0
	l.pixel_size = minf(haut / 72.0, large / l.font.get_multiline_string_size(mot, HORIZONTAL_ALIGNMENT_CENTER, -1, 96).x)
	l.modulate = coul
	l.double_sided = false
	l.alpha_cut = Label3D.ALPHA_CUT_OPAQUE_PREPASS
	l.visibility_range_end = 70.0 + 70.0 * haut
	l.position = ou
	l.rotation.y = tour
	d.add_child(l)


## Une plaque à liseré, avec un mot dessus.
static func _enseigne(b: Batiment, mot: String, large: float, haut: float, ou: Vector3, appuis: Array, fond: Color, encre := Color.WHITE, bord := BLANC, cote := SUD) -> Decor:
	var f := Formes.new().boite(Vector3(large, haut, 0.22), Vector3(0, 0, 0.11), bord).boite(Vector3(large - 0.24, haut - 0.24, 0.22), Vector3(0, 0, 0.17), fond)
	var d := _accroche(b, f, ou, appuis, fond, minf(large * 0.3, 2.0), cote)
	_mot(d, mot, haut * (0.62 if "\n" not in mot else 0.3), Vector3(0, 0, 0.3), encre, large - 0.6)
	return d


## Une forme de fenêtre d'église : un rectangle coiffé d'un demi-cercle. `ou` : le milieu de son pied.
static func _arche(f: Formes, large: float, haut: float, epais: float, ou: Vector3, coul: Color) -> void:
	f.boite(Vector3(large, haut, epais), ou + Vector3(0, haut * 0.5, 0), coul)
	f.lisse().cylindre(large * 0.5, large * 0.5, epais, ou + Vector3(0, haut, 0), coul, Vector3(PI / 2, 0, 0), 10).lisse(false)


static func _gyrophare(d: Decor, ou: Vector3, coul: Color, r := 0.34) -> void:
	var n := MeshInstance3D.new()
	n.mesh = Formes.new().lisse().boule(Vector3(r * 1.5, r * 1.5, r * 1.5), ou, coul.lightened(0.3), 9, 6).maillage(false)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	d.add_child(n)
	d.clignote = n


static func _drapeau_tricolore(f: Formes, ou: Vector3, haut := 3.2) -> void:
	f.cylindre(0.06, 0.06, haut, ou + Vector3(0, haut * 0.5, 0), FER, Vector3.ZERO, 6)
	f.boule(Vector3.ONE * 0.12, ou + Vector3(0, haut, 0), OR, 7, 4)
	for k in 3:
		f.boite(Vector3(0.5, 0.95, 0.05), ou + Vector3(0.3 + 0.5 * k, haut - 0.6, 0.07 * sin(k * 1.7)), [BLEU, BLANC, ROUGE][k])


# --- La caserne -------------------------------------------------------------------

static func _caserne(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(13, 12, 7)
	b.portee = 4
	var brique := Color(0.86, 0.3, 0.24)
	b.mur = brique
	var clair := Color(0.97, 0.92, 0.82)
	var portes := [1, 2, 4, 5, 7, 8]
	_murs(b, 0, 9, 0, 4, 0, 6, [3, 4], Batiment.Mat.BRIQUE, rng, func(x: int, y: int, z: int) -> Color:
		if z == 6 and y < 3 and x in portes:
			return Color.TRANSPARENT
		if y == 3 or (z == 6 and y < 3):
			return clair
		return brique)
	_corniche(b, 0, 9, 5, 0, 6, Batiment.Mat.BRIQUE, clair, rng)
	for x: int in [1, 2, 4, 5, 7, 8]:
		_vitre(b, x, 4, 6, SUD, VERRE, 1.1, 1.0)
		_vitre(b, x, 4, 0, NORD)
	for z: int in [1, 3, 5]:
		_vitre(b, 0, 1, z, OUEST)
		_vitre(b, 0, 4, z, OUEST)
	# La tour où sèchent les tuyaux.
	_murs(b, 10, 12, 0, 9, 3, 5, [9], Batiment.Mat.BRIQUE, rng, func(_x: int, y: int, _z: int) -> Color: return clair if y in [3, 8] else brique)
	_corniche(b, 10, 12, 10, 3, 5, Batiment.Mat.BRIQUE, ROUGE, rng, 0.5)
	for y: int in [1, 5, 7]:
		_vitre(b, 11, y, 5, SUD, VERRE, 0.75, 1.25)
		_vitre(b, 12, y, 4, EST, VERRE, 0.75, 1.25)
	b.drapeau = _p(b, 1, 5.2, 5)
	for k in 3:  # Trois grandes portes rouges ; celle du milieu est ouverte, le camion est sorti.
		var f := Formes.new()
		var ouverte := k == 1
		var haut := 3.0 * T
		for r in 4:
			if ouverte and r < 3:
				continue
			var y := haut * (r + 0.5) / 4.0
			f.boite(Vector3(T * 2.0, haut / 4.0 - 0.05, 0.18), Vector3(0, y, 0), ROUGE.darkened(0.06 * (r % 2)))
			for c in 4:
				f.boite(Vector3(0.52, haut / 4.0 - 0.5, 0.22), Vector3(-1.17 + 0.78 * c, y, 0.02), Color(0.62, 0.86, 0.95) if r == 2 else ROUGE.lightened(0.16))
		var x := 1.5 + 3.0 * k
		_accroche(b, f, Vector3(x, 0, 6.32), _rangee(int(x), int(x) + 1, 3, 6), ROUGE, 1.8)
	_enseigne(b, "SAPEURS-POMPIERS", 11.0, 1.3, Vector3(4.5, 3.5, 6.5), _rangee(1, 8, 3, 6), ROUGE)
	var ecu := Formes.new().lisse().cylindre(1.0, 1.0, 0.24, Vector3.ZERO, OR, Vector3(PI / 2, 0, 0), 14).cylindre(0.82, 0.82, 0.3, Vector3.ZERO, ROUGE, Vector3(PI / 2, 0, 0), 14)
	_mot(_accroche(b, ecu, Vector3(11, 9.05, 5.56), _rangee(10, 12, 8, 5), OR, 0.9), "18", 1.1, Vector3(0, 0, 0.17), Color.WHITE)
	# La sirène, en haut de la tour : deux pavillons et un gyrophare.
	var s := Formes.new().cylindre(0.12, 0.12, 1.5, Vector3(0, 0.75, 0), FER, Vector3.ZERO, 6)
	for c: float in [-1.0, 1.0]:
		s.lisse().cylindre(0.55, 0.12, 0.9, Vector3(0.6 * c, 1.3, 0), JAUNE, Vector3(0, 0, PI / 2 * c), 10)
	s.boule(Vector3.ONE * 0.36, Vector3(0, 1.75, 0), ROUGE, 9, 6)
	_gyrophare(_accroche(b, s, Vector3(11, 10, 4), [Vector3i(11, 9, 4)], JAUNE, 0.8), Vector3(0, 1.75, 0), ROUGE)
	var e := Formes.new()  # L'échelle de service, sur le côté.
	for c: float in [-0.4, 0.4]:
		e.boite(Vector3(0.1, 12.0, 0.1), Vector3(c, 6.0, 0.25), FER.lightened(0.3))
	for k in 20:
		e.boite(Vector3(0.8, 0.07, 0.07), Vector3(0, 0.4 + k * 0.6, 0.25), FER.lightened(0.3))
	_accroche(b, e, Vector3(12.5, 0.6, 5), range(2, 9).map(func(y: int) -> Vector3i: return Vector3i(12, y, 5)), FER, 1.2, EST)
	var dr := Formes.new()
	_drapeau_tricolore(dr, Vector3.ZERO, 3.4)
	_accroche(b, dr, Vector3(8.4, 5.2, 5.6), [Vector3i(8, 4, 5), Vector3i(8, 4, 6)], BLEU, 0.6)


# --- Le commissariat --------------------------------------------------------------

static func _commissariat(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(11, 7, 8)
	var mur := Color(0.86, 0.9, 0.97)
	b.mur = mur
	_murs(b, 0, 10, 0, 3, 0, 6, [1, 3], Batiment.Mat.BETON, rng, func(x: int, y: int, z: int) -> Color:
		if z == 6 and x == 5 and y == 0:
			return Color.TRANSPARENT
		return BLEU.darkened(0.15) if y == 0 else (BLEU if y == 3 else mur))
	_corniche(b, 0, 10, 4, 0, 6, Batiment.Mat.BETON, BLANC, rng)
	_murs(b, 3, 7, 4, 4, 2, 5, [4], Batiment.Mat.BETON, rng, func(_x: int, _y: int, _z: int) -> Color: return mur)
	_corniche(b, 3, 7, 5, 2, 5, Batiment.Mat.BETON, BLEU, rng)
	for x: int in [1, 2, 8, 9]:
		for y in 3:
			_vitre(b, x, y, 6, SUD, VERRE, 1.05, 0.95)
			_vitre(b, x, y, 0, NORD)
	for x: int in [4, 5, 6]:
		_vitre(b, x, 2, 6, SUD, VERRE, 1.2, 0.8)
	for z: int in [1, 3, 5]:
		for y: int in [1, 2]:
			_vitre(b, 0, y, z, OUEST)
			_vitre(b, 10, y, z, EST)
	for x: int in [1, 2, 8, 9]:  # Des barreaux au rez-de-chaussée.
		var f := Formes.new()
		for k in 4:
			f.boite(Vector3(0.09, 1.2, 0.09), Vector3(-0.42 + 0.28 * k, 0, 0.24), ENCRE)
		for y: float in [-0.56, 0.56]:
			f.boite(Vector3(1.15, 0.09, 0.12), Vector3(0, y, 0.24), ENCRE)
		_accroche(b, f, Vector3(x, 0.5, 6.5), [Vector3i(x, 0, 6)], ENCRE, 0.4)
	# Le perron : deux piliers, un auvent, deux lanternes bleues.
	for x: int in [3, 7]:
		_bloc(b, x, 0, 7, Batiment.Mat.BETON, BLANC, rng, Transform3D(Basis.from_scale(Vector3(0.45, 1, 0.45)), Vector3(0, 0, -0.1)))
	for x in range(3, 8):
		_bloc(b, x, 1, 7, Batiment.Mat.BETON, BLEU.darkened(0.2), rng, Transform3D(Basis.from_scale(Vector3(1.05, 0.4, 1.05)), Vector3(0, -0.45, 0)))
	var porte := Formes.new().boite(Vector3(1.6, 1.6, 0.16), Vector3(0, 0.8, 0), ENCRE)
	for c: float in [-0.37, 0.37]:
		porte.boite(Vector3(0.62, 1.38, 0.2), Vector3(c, 0.78, 0.02), VERRE)
	_accroche(b, porte, Vector3(5, 0, 6.2), [Vector3i(5, 1, 6)], VERRE, 0.8)
	for x: int in [3, 7]:
		var f := Formes.new().cylindre(0.05, 0.05, 0.5, Vector3(0, 0.55, 0), ENCRE, Vector3.ZERO, 5) \
			.lisse().boule(Vector3.ONE * 0.36, Vector3(0, 0.1, 0), Color(0.35, 0.65, 1.0), 9, 6)
		_accroche(b, f, Vector3(x, 0.62, 7.75), [Vector3i(x, 1, 7)], BLEU, 0.4)
	_enseigne(b, "POLICE", 7.4, 1.75, Vector3(5, 3.55, 6.5), _rangee(3, 7, 3, 6), BLEU.darkened(0.1))
	# Un très gros gyrophare, qu'on voit de loin.
	var g := Formes.new().lisse().cylindre(1.15, 1.15, 0.35, Vector3(0, 0.18, 0), ENCRE, Vector3.ZERO, 14) \
		.cylindre(0.95, 0.85, 1.0, Vector3(0, 0.8, 0), Color(0.2, 0.45, 1.0), Vector3.ZERO, 14).boule(Vector3(0.85, 0.6, 0.85), Vector3(0, 1.3, 0), Color(0.2, 0.45, 1.0), 10, 6)
	_gyrophare(_accroche(b, g, Vector3(5, 5.05, 3.5), [Vector3i(5, 4, 3), Vector3i(5, 4, 4)], BLEU, 1.0), Vector3(0, 1.0, 0), Color(0.4, 0.7, 1.0), 0.86)
	var a := Formes.new().cylindre(0.08, 0.05, 4.4, Vector3(0, 2.2, 0), FER, Vector3.ZERO, 6)
	for k in 3:
		a.boite(Vector3(1.5 - 0.35 * k, 0.07, 0.07), Vector3(0, 2.6 + 0.6 * k, 0), FER)
	_accroche(b, a, Vector3(9, 4.1, 1.5), [Vector3i(9, 3, 1), Vector3i(9, 3, 2)], FER, 0.6)
	var dr := Formes.new()
	_drapeau_tricolore(dr, Vector3.ZERO)
	_accroche(b, dr, Vector3(0.8, 4.1, 5.6), [Vector3i(0, 3, 5), Vector3i(1, 3, 6)], BLEU, 0.6)


# --- L'hôpital --------------------------------------------------------------------

static func _hopital(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(17, 9, 8)
	var mur := Color(0.97, 0.98, 1.0)
	var bande := Color(0.35, 0.78, 0.76)
	b.mur = mur
	_murs(b, 5, 11, 0, 6, 0, 6, [1, 3, 5, 6], Batiment.Mat.BETON, rng, func(x: int, y: int, z: int) -> Color:
		if z == 6 and y == 0 and x in [7, 8, 9]:
			return Color.TRANSPARENT
		return bande if y == 6 else mur)
	for x0: int in [0, 12]:
		_murs(b, x0, x0 + 4, 0, 3, 1, 5, [1, 3], Batiment.Mat.BETON, rng, func(_x: int, y: int, _z: int) -> Color: return bande if y == 3 else mur)
		_corniche(b, x0, x0 + 4, 4, 1, 5, Batiment.Mat.BETON, BLANC, rng)
		for x in range(x0, x0 + 5):
			for y in 3:
				if x != 2 and x != 14:
					_vitre(b, x, y, 5, SUD, VERRE, 1.1, 0.9)
				_vitre(b, x, y, 1, NORD)
		for z: int in [2, 4]:
			for y in 3:
				_vitre(b, x0 if x0 == 0 else x0 + 4, y, z, OUEST if x0 == 0 else EST)
	_corniche(b, 5, 11, 7, 0, 6, Batiment.Mat.BETON, BLANC, rng)
	for x: int in [5, 6, 10, 11]:
		for y in range(1, 6):
			_vitre(b, x, y, 6, SUD, VERRE, 1.1, 0.9)
	for x in range(5, 12):
		for y in range(1, 6, 2):
			_vitre(b, x, y, 0, NORD, VERRE, 1.1, 0.9)
	b.drapeau = _p(b, 1, 4.2, 4)
	var porte := Formes.new().boite(Vector3(T * 3.0, T, 0.14), Vector3(0, T * 0.5, 0), bande.darkened(0.45))
	for k in 4:
		porte.boite(Vector3(1.0, T - 0.2, 0.18), Vector3(-1.65 + 1.1 * k, T * 0.5 - 0.04, 0.02), VERRE)
	_accroche(b, porte, Vector3(8, 0, 6.2), _rangee(7, 9, 1, 6), VERRE, 1.2)
	# L'auvent des urgences.
	for x: int in [6, 10]:
		_bloc(b, x, 0, 7, Batiment.Mat.BETON, BLANC, rng, Transform3D(Basis.from_scale(Vector3(0.35, 1, 0.35)), Vector3.ZERO))
	for x in range(6, 11):
		_bloc(b, x, 1, 7, Batiment.Mat.BETON, ROUGE, rng, Transform3D(Basis.from_scale(Vector3(1.04, 0.62, 1.2)), Vector3(0, -0.3, 0.1)))
	_mot(_accroche(b, Formes.new().boite(Vector3(6.6, 0.8, 0.1), Vector3.ZERO, ROUGE), Vector3(8, 1.31, 7.7), _rangee(6, 10, 1, 7), ROUGE, 1.2), "URGENCES", 0.72, Vector3(0, 0, 0.07))
	# Le H : au milieu de la façade, et sur le toit pour l'hélicoptère.
	var f := Formes.new().boite(Vector3(4.1, 4.1, 0.24), Vector3.ZERO, BLANC).boite(Vector3(3.75, 3.75, 0.24), Vector3(0, 0, 0.07), BLEU)
	for c: float in [-0.85, 0.85]:
		f.boite(Vector3(0.62, 2.6, 0.24), Vector3(c, 0, 0.16), BLANC)
	f.boite(Vector3(1.4, 0.62, 0.24), Vector3(0, 0, 0.16), BLANC)
	var au_mur: Array = []
	for y: int in [2, 3, 4]:
		au_mur.append_array(_rangee(7, 9, y, 6))
	_accroche(b, f, Vector3(8, 3.6, 6.58), au_mur, BLEU, 1.6)
	_enseigne(b, "HÔPITAL", 6.0, 1.35, Vector3(8, 6.4, 6.6), _rangee(6, 10, 6, 6), BLANC, BLEU.darkened(0.1), bande.darkened(0.2))
	var h := Formes.new().lisse().cylindre(4.6, 4.6, 0.4, Vector3(0, 0.2, 0), Color(0.5, 0.55, 0.66), Vector3.ZERO, 16) \
		.cylindre(4.0, 4.0, 0.42, Vector3(0, 0.21, 0), JAUNE, Vector3.ZERO, 16).cylindre(3.6, 3.6, 0.44, Vector3(0, 0.22, 0), Color(0.5, 0.55, 0.66), Vector3.ZERO, 16).lisse(false)
	for c: float in [-1.15, 1.15]:
		h.boite(Vector3(0.75, 0.1, 3.6), Vector3(c, 0.44, 0), BLANC)
	h.boite(Vector3(2.0, 0.1, 0.75), Vector3(0, 0.44, 0), BLANC)
	for k in 8:
		h.boule(Vector3.ONE * 0.2, Vector3(cos(k * TAU / 8) * 4.4, 0.42, sin(k * TAU / 8) * 4.4), ROUGE, 6, 4)
	var toit: Array = []
	for z in range(1, 6):
		toit.append_array(_rangee(6, 10, 6, z))
	_accroche(b, h, Vector3(8, 7.3, 3), toit, FER, 3.4)
	var m := Formes.new().cylindre(0.07, 0.07, 3.0, Vector3(0, 1.5, 0), FER, Vector3.ZERO, 6)
	for k in 4:  # La manche à air.
		m.lisse().cylindre(0.4 - 0.06 * k, 0.34 - 0.06 * k, 0.5, Vector3(0.35 + 0.5 * k, 2.8 - 0.05 * k, 0), ROUGE if k % 2 == 0 else BLANC, Vector3(0, 0, -PI / 2 - 0.1), 9)
	_accroche(b, m, Vector3(14, 4.1, 2), [Vector3i(14, 3, 2)], ROUGE, 0.7)


# --- L'église ---------------------------------------------------------------------

static func _eglise(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 19, 15)
	b.portee = 5
	var pierre := Color(0.95, 0.87, 0.73)
	var ardoise := Color(0.36, 0.42, 0.62)
	b.mur = pierre
	# La nef et son toit pointu.
	_murs(b, 1, 7, 0, 3, 0, 10, [], Batiment.Mat.BRIQUE, rng, func(_x: int, y: int, _z: int) -> Color: return pierre.darkened(0.12) if y == 0 else pierre)
	for k in 4:
		for z in 11:
			for x in range(1 + k, 8 - k):
				var g := Batiment.Genre.CUBE
				if k == 3:
					g = Batiment.Genre.FAITE
				elif x == 1 + k:
					g = Batiment.Genre.PENTE_G
				elif x == 7 - k:
					g = Batiment.Genre.PENTE_D
				elif z > 0:
					continue
				b._case(Vector3i(x, 4 + k, z), g, Batiment.Mat.BRIQUE, pierre if g == Batiment.Genre.CUBE else ardoise.lightened(rng.randf() * 0.12))
	for z: int in [1, 4, 7, 10]:  # Les contreforts, en pente vers le haut.
		for s: int in [0, 1]:
			for y in 3:
				var l := 0.8 - 0.2 * y
				_bloc(b, 8 * s, y, z, Batiment.Mat.BRIQUE, pierre.darkened(0.08), rng, Transform3D(Basis.from_scale(Vector3(l, 1, 0.62)), Vector3((1.0 - l) * 0.5 * T * (1.0 if s == 0 else -1.0), 0, 0)))
	# Le clocher.
	_murs(b, 2, 6, 0, 8, 10, 14, [4, 7, 8], Batiment.Mat.BRIQUE, rng, func(_x: int, y: int, _z: int) -> Color: return pierre.darkened(0.12) if y in [0, 4, 8] else pierre)
	for y: int in [9, 10]:  # Là-haut, quatre piliers et la cloche.
		for x: int in [2, 6]:
			for z: int in [10, 14]:
				_bloc(b, x, y, z, Batiment.Mat.BRIQUE, pierre, rng)
	_murs(b, 2, 6, 11, 11, 10, 14, [11], Batiment.Mat.BRIQUE, rng, func(_x: int, _y: int, _z: int) -> Color: return pierre.darkened(0.12))
	for y in range(12, 18):
		var r := lerpf(2.35, 0.3, (y - 12) / 5.0)
		if r > 0.9:
			_anneau(b, 4, 12, y, r, -0.41, 0.4, Batiment.Mat.BRIQUE, ardoise, rng)
		if r <= 1.6:
			_bloc(b, 4, y, 12, Batiment.Mat.BRIQUE, ardoise, rng, Transform3D(Basis(Vector3.UP, PI / 4).scaled(Vector3.ONE) * Basis.from_scale(Vector3(maxf(r, 0.24) * 1.35, 1, maxf(r, 0.24) * 1.35))))
	b.drapeau = _p(b, 6, 7.3, 2)
	var croix := Formes.new().boite(Vector3(0.24, 2.6, 0.24), Vector3(0, 1.3, 0), OR).boite(Vector3(1.5, 0.24, 0.24), Vector3(0, 1.75, 0), OR).lisse().boule(Vector3.ONE * 0.3, Vector3(0, 0.1, 0), OR, 8, 5)
	_accroche(b, croix, Vector3(4, 18, 12), [Vector3i(4, 17, 12)], OR, 0.9)
	var cloche := Formes.new().boite(Vector3(4.6, 0.3, 0.3), Vector3(0, 0, 0), Color(0.5, 0.33, 0.22)).lisse() \
		.cylindre(0.95, 0.55, 1.3, Vector3(0, -0.9, 0), OR, Vector3.ZERO, 14).cylindre(1.1, 0.95, 0.25, Vector3(0, -1.65, 0), OR.darkened(0.12), Vector3.ZERO, 14) \
		.boule(Vector3(0.55, 0.35, 0.55), Vector3(0, -0.28, 0), OR, 9, 5).boule(Vector3.ONE * 0.26, Vector3(0, -1.85, 0), ENCRE, 7, 5)
	_accroche(b, cloche, Vector3(4, 10.85, 12), _rangee(3, 5, 11, 12), OR, 1.1)
	# Le portail, la rosace et l'horloge.
	var p := Formes.new()
	_arche(p, 3.5, 2.5, 0.3, Vector3.ZERO, pierre.darkened(0.25))
	_arche(p, 2.8, 2.4, 0.4, Vector3.ZERO, Color(0.55, 0.32, 0.2))
	p.boite(Vector3(0.08, 3.7, 0.46), Vector3(0, 1.9, 0), ENCRE)
	for c: float in [-1.0, 1.0]:
		for y: float in [0.8, 2.2]:
			p.boite(Vector3(1.1, 0.16, 0.46), Vector3(0.68 * c, y, 0), ENCRE)
		p.boule(Vector3.ONE * 0.13, Vector3(0.24 * c, 1.5, 0.24), OR, 6, 4)
	for k in 2:
		p.boite(Vector3(4.6 - 0.7 * k, 0.24, 1.0 - 0.4 * k), Vector3(0, 0.12 + 0.22 * k, 0.5 - 0.2 * k), pierre.darkened(0.16))
	var devant: Array = []
	for y: int in [1, 2]:
		devant.append_array(_rangee(3, 5, y, 14))
	_accroche(b, p, Vector3(4, 0, 14.5), devant, Color(0.55, 0.32, 0.2), 1.5)
	var r := Formes.new().lisse().cylindre(1.5, 1.5, 0.3, Vector3.ZERO, pierre.darkened(0.25), Vector3(PI / 2, 0, 0), 16).cylindre(1.25, 1.25, 0.36, Vector3.ZERO, ENCRE, Vector3(PI / 2, 0, 0), 16)
	for k in 8:
		var a := k * TAU / 8
		r.cylindre(0.34, 0.34, 0.42, Vector3(cos(a) * 0.82, sin(a) * 0.82, 0), Color.from_hsv(k / 8.0, 0.65, 1.0), Vector3(PI / 2, 0, 0), 8)
	r.cylindre(0.4, 0.4, 0.44, Vector3.ZERO, JAUNE, Vector3(PI / 2, 0, 0), 9)
	_accroche(b, r, Vector3(4, 4.0, 14.52), _rangee(3, 5, 3, 14) + _rangee(3, 5, 4, 14), Color(0.9, 0.4, 0.5), 1.1)
	for c: int in [SUD, EST, OUEST]:
		var f := Formes.new().lisse().cylindre(1.15, 1.15, 0.24, Vector3.ZERO, OR, Vector3(PI / 2, 0, 0), 16).cylindre(0.98, 0.98, 0.3, Vector3.ZERO, BLANC, Vector3(PI / 2, 0, 0), 16).lisse(false)
		for k in 12:
			f.boite(Vector3(0.07, 0.2, 0.05), Vector3(sin(k * TAU / 12) * 0.8, cos(k * TAU / 12) * 0.8, 0.16), ENCRE, Vector3(0, 0, -k * TAU / 12))
		f.boite(Vector3(0.11, 0.5, 0.05), Vector3(0.14, 0.2, 0.18), ENCRE, Vector3(0, 0, -0.6)).boite(Vector3(0.08, 0.75, 0.05), Vector3(-0.1, 0.35, 0.2), ENCRE, Vector3(0, 0, 0.28))
		var ou: Vector3 = {SUD: Vector3(4, 7.1, 14.52), EST: Vector3(6.52, 7.1, 12), OUEST: Vector3(1.48, 7.1, 12)}[c]
		var tenu: Array = _rangee(3, 5, 6, 14) if c == SUD else range(11, 14).map(func(z: int) -> Vector3i: return Vector3i(6 if c == EST else 2, 6, z))
		_accroche(b, f, ou, tenu, OR, 0.9, c)
	for z: float in [2.5, 5.5, 8.5]:  # Les vitraux.
		for s: int in [EST, OUEST]:
			var f := Formes.new()
			_arche(f, 1.75, 2.7, 0.24, Vector3.ZERO, pierre.darkened(0.25))
			_arche(f, 1.4, 2.65, 0.32, Vector3(0, 0.1, 0), ENCRE)
			for j in 4:
				for c: float in [-0.33, 0.33]:
					f.boite(Vector3(0.54, 0.58, 0.38), Vector3(c, 0.5 + 0.68 * j, 0), Color.from_hsv(fposmod(0.09 * z + j * 0.21 + (0.3 if c > 0 else 0.0), 1.0), 0.62, 1.0))
			f.lisse().cylindre(0.42, 0.42, 0.38, Vector3(0, 3.0, 0), JAUNE, Vector3(PI / 2, 0, 0), 9)
			var x := 7 if s == EST else 1
			_accroche(b, f, Vector3(7.5 if s == EST else 0.5, 0.75, z), [Vector3i(x, 1, floori(z)), Vector3i(x, 1, ceili(z)), Vector3i(x, 2, floori(z)), Vector3i(x, 2, ceili(z))], Color(0.5, 0.6, 1.0), 0.9, s)


# --- Le garage --------------------------------------------------------------------

static func _garage(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(11, 6, 7)
	b.portee = 4
	var mur := Color(0.36, 0.62, 0.78)
	b.mur = mur
	_murs(b, 0, 10, 0, 3, 0, 6, [3], Batiment.Mat.BRIQUE, rng, func(x: int, y: int, z: int) -> Color:
		if z == 6 and y < 3 and x in [1, 2, 3, 5, 6, 7]:
			return Color.TRANSPARENT
		if y == 3:
			return JAUNE
		return mur.darkened(0.25) if y == 0 else mur)
	_corniche(b, 0, 10, 4, 0, 6, Batiment.Mat.BRIQUE, BLANC, rng)
	_vitre(b, 9, 1, 6, SUD, VERRE, 1.3, 1.1)
	for z: int in [1, 3, 5]:
		_vitre(b, 10, 1, z, EST)
		_vitre(b, 0, 2, z, OUEST)
	for x in range(1, 10, 2):
		_vitre(b, x, 2, 0, NORD)
	b.drapeau = _p(b, 9.5, 4.2, 1)
	var damier := Formes.new()  # Le damier des courses, au ras du toit.
	for k in 22:
		for j in 2:
			damier.boite(Vector3(0.8, 0.28, 0.14), Vector3(-8.4 + 0.8 * k, 0.28 * j, 0), BLANC if (k + j) % 2 else ENCRE)
	_accroche(b, damier, Vector3(5, 3.1, 6.55), _rangee(0, 10, 3, 6), ENCRE, 1.4)
	var enseigne := _enseigne(b, "GARAGE", 6.6, 1.9, Vector3(4, 4.3, 6.5), _rangee(2, 6, 3, 6), ROUGE, Color.WHITE, ENCRE)
	var cle := Formes.new()  # Une clé plate en travers.
	cle.boite(Vector3(2.4, 0.4, 0.2), Vector3.ZERO, FER.lightened(0.35))
	for c: float in [-1.0, 1.0]:
		cle.lisse().cylindre(0.55, 0.55, 0.2, Vector3(1.35 * c, 0, 0), FER.lightened(0.35), Vector3(PI / 2, 0, 0), 10).lisse(false)
		cle.boite(Vector3(0.75, 0.42, 0.24), Vector3(1.7 * c, 0, 0), ENCRE)
	var n := cle.noeud()
	n.position = Vector3(4.6, 0.1, 0.2)
	n.rotation.z = 0.75
	enseigne.add_child(n)
	# Un pneu géant sur le toit : c'est lui qu'on voit de loin.
	var pneu := Formes.new().lisse().cylindre(2.0, 2.0, 1.1, Vector3(0, 2.0, 0), Color(0.22, 0.2, 0.28), Vector3(PI / 2, 0, 0), 14) \
		.cylindre(1.25, 1.25, 1.16, Vector3(0, 2.0, 0), BLANC, Vector3(PI / 2, 0, 0), 14).cylindre(1.05, 1.05, 1.24, Vector3(0, 2.0, 0), FER, Vector3(PI / 2, 0, 0), 14) \
		.cylindre(0.4, 0.4, 1.36, Vector3(0, 2.0, 0), JAUNE, Vector3(PI / 2, 0, 0), 9).lisse(false)
	for k in 16:
		pneu.boite(Vector3(0.34, 0.2, 1.14), Vector3(cos(k * TAU / 16) * 2.0, 2.0 + sin(k * TAU / 16) * 2.0, 0), Color(0.22, 0.2, 0.28), Vector3(0, 0, k * TAU / 16 + PI / 2))
	_accroche(b, pneu, Vector3(8.6, 4.0, 4), [Vector3i(8, 3, 4), Vector3i(9, 3, 4), Vector3i(8, 3, 3), Vector3i(9, 3, 3)], ENCRE, 1.9)
	# À gauche, le pont élévateur ; à droite, un rideau à moitié baissé.
	var pont := Formes.new()
	for c: float in [-1.9, 1.9]:
		pont.boite(Vector3(0.36, 3.9, 0.5), Vector3(c, 1.95, 0), JAUNE)
		pont.boite(Vector3(1.4, 0.16, 0.3), Vector3(c * 0.62, 2.0, 0), ENCRE)
	Modeles.ajoute(pont, "citadine", Transform3D(Basis(Vector3.UP, 0.0), Vector3(0, 2.1, 0)))
	_accroche(b, pont, Vector3(2, 0, 4.4), _rangee(1, 3, 3, 6), JAUNE, 1.6)
	var rideau := Formes.new()
	for k in 8:
		rideau.boite(Vector3(T * 3.0, 0.26, 0.16), Vector3(0, -0.15 - 0.3 * k, 0.05 * (k % 2)), FER.lightened(0.3 - 0.1 * (k % 2)))
	_accroche(b, rideau, Vector3(6, 3.0, 6.2), _rangee(5, 7, 3, 6), FER, 1.6)
	var pile := Formes.new()  # Des pneus empilés contre le mur.
	for k in 5:
		pile.lisse().cylindre(0.62, 0.62, 0.36, Vector3(0.05 * (k % 2), 0.2 + 0.38 * k, 0), Color(0.24, 0.22, 0.3), Vector3.ZERO, 11)
	for k in 3:
		pile.lisse().cylindre(0.62, 0.62, 0.36, Vector3(1.35, 0.2 + 0.38 * k, 0.1), Color(0.24, 0.22, 0.3), Vector3.ZERO, 11)
	_accroche(b, pile, Vector3(8.7, 0, 7.05), [Vector3i(8, 0, 6), Vector3i(9, 0, 6)], ENCRE, 1.0)


# --- La station essence -----------------------------------------------------------

static func _boutique(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(8, 4, 4)
	b.mur = BLANC
	_murs(b, 0, 7, 0, 2, 0, 3, [2], Batiment.Mat.BRIQUE, rng, func(x: int, y: int, z: int) -> Color:
		if z == 3 and y < 2 and x in [1, 2, 3, 5, 6]:
			return Color.TRANSPARENT
		return ROUGE if y == 2 else BLANC)
	_corniche(b, 0, 7, 3, 0, 3, Batiment.Mat.BRIQUE, JAUNE, rng)
	b.drapeau = _p(b, 0.5, 3.2, 1)
	for v: Array in [[2.0, 3, 1], [5.5, 2, 5]]:  # La vitrine, puis la porte.
		var l: float = v[1] * T
		var f := Formes.new().boite(Vector3(l, 2.0 * T, 0.14), Vector3(0, T, 0), ENCRE)
		for k: int in v[1]:
			f.boite(Vector3(T - 0.2, 2.0 * T - 0.3, 0.2), Vector3((k - (v[1] - 1) * 0.5) * T, T, 0), VERRE)
		_accroche(b, f, Vector3(v[0], 0, 3.2), _rangee(v[2], v[2] + v[1] - 1, 2, 3), VERRE, 1.3)
	_enseigne(b, "BOUTIQUE", 4.6, 1.1, Vector3(3.5, 2.5, 3.5), _rangee(2, 5, 2, 3), BLANC, ROUGE, JAUNE)


static func _auvent(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 5, 5)
	b.portee = 4
	for x: int in [1, 7]:
		for z: int in [1, 3]:
			for y in 3:
				_bloc(b, x, y, z, Batiment.Mat.ACIER, BLANC if y else ROUGE, rng, Transform3D(Basis.from_scale(Vector3(0.45, 1, 0.45)), Vector3.ZERO))
	for x in 9:
		for z in 5:
			_bloc(b, x, 3, z, Batiment.Mat.BETON, BLANC, rng, Transform3D(Basis.from_scale(Vector3(1, 0.55, 1)), Vector3(0, -0.36, 0)))
	for c: Array in [[SUD, Vector3(4, 3.28, 4.5), 9 * T, _rangee(0, 8, 3, 4)], [NORD, Vector3(4, 3.28, -0.5), 9 * T, _rangee(0, 8, 3, 0)],
			[EST, Vector3(8.5, 3.28, 2), 5 * T, range(5).map(func(z: int) -> Vector3i: return Vector3i(8, 3, z))], [OUEST, Vector3(-0.5, 3.28, 2), 5 * T, range(5).map(func(z: int) -> Vector3i: return Vector3i(0, 3, z))]]:
		var f := Formes.new()
		for k in 3:
			f.boite(Vector3(c[2] + 0.3, 0.36, 0.2), Vector3(0, -0.36 + 0.36 * k, 0.05), [JAUNE, ROUGE, ROUGE][k])
		var d := _accroche(b, f, c[1], c[3], ROUGE, 1.6, c[0])
		if c[0] == SUD:
			_mot(d, "STATION ESSENCE", 0.62, Vector3(0, 0.18, 0.17))
	b.mur = BLANC


static func _totem(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(2, 5, 1)
	b.mur = ROUGE
	for y in 5:
		for x in 2:
			_bloc(b, x, y, 0, Batiment.Mat.ACIER, ROUGE if y else ENCRE, rng, Transform3D(Basis.from_scale(Vector3(1, 1, 0.45)), Vector3.ZERO))
	for c: int in [SUD, NORD]:
		var f := Formes.new().boite(Vector3(2.8, 5.8, 0.12), Vector3.ZERO, BLANC)
		f.boite(Vector3(1.0, 1.25, 0.2), Vector3(-0.2, 1.9, 0), ROUGE).boite(Vector3(0.7, 0.42, 0.26), Vector3(-0.2, 2.15, 0), BLANC)  # Le dessin d'une pompe.
		f.boite(Vector3(1.3, 0.2, 0.2), Vector3(-0.2, 1.22, 0), ROUGE).boite(Vector3(0.16, 1.0, 0.2), Vector3(0.65, 1.9, 0), ROUGE).boite(Vector3(0.45, 0.14, 0.2), Vector3(0.45, 1.42, 0), ROUGE)
		for k in 3:
			f.boite(Vector3(2.5, 0.95, 0.2), Vector3(0, 0.45 - 1.1 * k, 0), ENCRE)
		var d := _accroche(b, f, Vector3(0.5, 2.9, 0.3 if c == SUD else -0.3), [Vector3i(0, 2, 0), Vector3i(1, 2, 0), Vector3i(0, 3, 0), Vector3i(1, 3, 0)], BLANC, 1.3, c)
		for k in 3:
			_mot(d, ["CHER 9,99", "TRÈS CHER 99,9", "GRATUIT 999"][k], 0.6, Vector3(0, 0.45 - 1.1 * k, 0.12), JAUNE, 2.3)


# --- La centrale ------------------------------------------------------------------

static func _centrale(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(11, 6, 5)
	var mur := Color(0.72, 0.76, 0.88)
	b.mur = mur
	b.portee = 4
	_murs(b, 0, 10, 0, 4, 0, 4, [4], Batiment.Mat.BETON, rng, func(_x: int, y: int, _z: int) -> Color: return JAUNE if y == 0 else (mur.darkened(0.2) if y == 4 else mur))
	_corniche(b, 0, 10, 5, 0, 4, Batiment.Mat.BETON, mur.darkened(0.35), rng)
	for x: int in [1, 9]:
		for y in range(1, 4):
			_vitre(b, x, y, 4, SUD, JAUNE, 1.1, 1.3)
	for x in range(1, 10, 2):
		_vitre(b, x, 2, 0, NORD, JAUNE, 1.1, 1.3)
	_enseigne(b, "CENTRALE\nÉLECTRIQUE", 6.4, 2.6, Vector3(6.2, 2.9, 4.5), _rangee(5, 7, 2, 4) + _rangee(5, 7, 3, 4), ENCRE, JAUNE, JAUNE)
	# L'éclair.
	var pts := [Vector2(0.35, 1.7), Vector2(-0.95, -0.2), Vector2(-0.1, -0.2), Vector2(-0.45, -1.7), Vector2(0.95, 0.35), Vector2(0.1, 0.35), Vector2(0.95, 1.7)]
	var f := Formes.new().boite(Vector3(3.0, 4.0, 0.2), Vector3.ZERO, ENCRE)
	for t: Array in [[0, 6, 5], [0, 5, 1], [1, 5, 2], [2, 5, 4], [2, 4, 3]]:
		f.triangle(Vector3(pts[t[0]].x, pts[t[0]].y, 0.16), Vector3(pts[t[1]].x, pts[t[1]].y, 0.16), Vector3(pts[t[2]].x, pts[t[2]].y, 0.16), JAUNE)
	_accroche(b, f, Vector3(2.9, 2.6, 4.56), _rangee(2, 3, 2, 4) + _rangee(2, 3, 3, 4), JAUNE, 1.3)
	for x: int in [2, 5, 8]:  # Des transformateurs ronronnent sur le toit.
		var g := Formes.new().boite(Vector3(1.8, 1.3, 1.8), Vector3(0, 0.65, 0), Color(0.45, 0.6, 0.55))
		for k in 5:
			g.boite(Vector3(0.12, 1.0, 2.1), Vector3(-0.72 + 0.36 * k, 0.65, 0), Color(0.35, 0.5, 0.46))
		for c: float in [-0.5, 0.0, 0.5]:
			for k in 3:
				g.lisse().cylindre(0.2, 0.2, 0.12, Vector3(c, 1.45 + 0.2 * k, 0), Color(0.75, 0.4, 0.3), Vector3.ZERO, 8).lisse(false)
			g.cylindre(0.07, 0.07, 0.8, Vector3(c, 1.6, 0), FER, Vector3.ZERO, 5)
		_accroche(b, g, Vector3(x, 5.05, 2), [Vector3i(x, 4, 2)], Color(0.45, 0.6, 0.55), 1.0)


## La grande tour évasée, avec son nuage.
static func _refroidisseur(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(11, 13, 11)
	b.mur = BLANC
	var beton := Color(0.86, 0.87, 0.92)
	var rayon := func(y: float) -> float: return sqrt(2.9 * 2.9 + pow((y - 9.6) * 0.4, 2.0))
	for y in 13:
		var c := ROUGE.lightened(0.1) if y in [11] else beton
		_anneau(b, 5, 5, y, rayon.call(float(y)), rayon.call(y + 0.5) - rayon.call(y - 0.5), 0.55, Batiment.Mat.BETON, c, rng)
	var haut: Array = b.cases.filter(func(c: Vector3i) -> bool: return c.y == 12)
	var d := _accroche(b, Formes.new().lisse().cylindre(0.3, 0.3, 0.3, Vector3.ZERO, beton, Vector3.ZERO, 6), Vector3(5, 11.5, 5), haut, beton, 2.0)
	d.add_child(_nuage(4.2))


static func _cheminee(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(3, 15, 3)
	b.mur = BLANC
	for y in 15:
		_anneau(b, 1, 1, y, 1.2 - 0.02 * y, -0.02, 0.6, Batiment.Mat.BETON, ROUGE if y % 4 > 1 and y > 5 else BLANC, rng)
	var haut: Array = b.cases.filter(func(c: Vector3i) -> bool: return c.y == 14)
	var d := _accroche(b, Formes.new().lisse().cylindre(0.3, 0.3, 0.3, Vector3.ZERO, ENCRE, Vector3.ZERO, 6), Vector3(1, 14.0, 1), haut, ENCRE, 1.0)
	d.add_child(_nuage(1.7))


static func _nuage(r: float) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	var boule := SphereMesh.new()
	boule.radius = 1.0
	boule.height = 2.0
	boule.radial_segments = 12
	boule.rings = 7
	var blanc := StandardMaterial3D.new()
	blanc.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	blanc.vertex_color_use_as_albedo = true
	boule.material = blanc
	p.mesh = boule
	p.amount = 12
	p.lifetime = 6.0
	p.preprocess = 6.0
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.emission_sphere_radius = r * 0.55
	p.direction = Vector3(0.35, 1, 0)
	p.spread = 9.0
	p.gravity = Vector3(0.25, 0, 0)
	p.initial_velocity_min = r * 0.45
	p.initial_velocity_max = r * 0.65
	p.scale_amount_min = r * 0.42
	p.scale_amount_max = r * 0.7
	var c := Curve.new()
	for k: Array in [[0.0, 0.5], [0.45, 1.0], [1.0, 0.0]]:
		c.add_point(Vector2(k[0], k[1]))
	p.scale_amount_curve = c
	var teinte := Gradient.new()
	teinte.colors = PackedColorArray([Color(0.86, 0.88, 0.95), Color(1, 1, 1)])
	p.color_ramp = teinte
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return p


## Un pylône : un fût d'acier, et son treillis par tronçons.
static func _pylone(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(1, 9, 1)
	b.mur = FER
	for y in 9:
		_bloc(b, 0, y, 0, Batiment.Mat.ACIER, FER, rng, Transform3D(Basis.from_scale(Vector3(0.14, 1, 0.14)), Vector3.ZERO))
	var large := func(y: float) -> float: return lerpf(1.5, 0.35, y / 9.0)
	for k in 3:
		var f := Formes.new()
		for e in 3:
			var y0 := 3.0 * k + e
			var bas: float = large.call(y0)
			var haut: float = large.call(y0 + 1.0)
			for q in 4:
				var a := Basis(Vector3.UP, q * PI / 2)
				_barre(f, a * Vector3(bas, e * T, bas), a * Vector3(haut, (e + 1) * T, haut), 0.13)
				_barre(f, a * Vector3(bas, e * T, bas), a * Vector3(haut, (e + 1) * T, -haut), 0.08)
				_barre(f, a * Vector3(haut, (e + 1) * T, haut), a * Vector3(haut, (e + 1) * T, -haut), 0.08)
		_accroche(b, f, Vector3(0, 3.0 * k, 0), [Vector3i(0, 3 * k, 0), Vector3i(0, 3 * k + 1, 0), Vector3i(0, 3 * k + 2, 0)], FER, 1.4)
	for y: int in [6, 8]:
		var f := Formes.new()
		var l := 3.4 if y == 6 else 2.4
		f.boite(Vector3(l * 2.0, 0.18, 0.3), Vector3.ZERO, FER)
		for c: float in [-1.0, 1.0]:
			_barre(f, Vector3(l * c, 0, 0), Vector3(0.2 * c, 0.9, 0), 0.1)
			for k in 3:
				f.lisse().cylindre(0.2, 0.2, 0.12, Vector3(l * 0.92 * c, -0.25 - 0.2 * k, 0), Color(0.75, 0.4, 0.3), Vector3.ZERO, 8).lisse(false)
		_accroche(b, f, Vector3(0, y + 0.3, 0), [Vector3i(0, y, 0)], FER, 1.2)


static func _barre(f: Formes, a: Vector3, z: Vector3, e: float) -> void:
	var d := z - a
	var m := BoxMesh.new()
	m.size = Vector3(e, e, d.length())
	f.ajoute(m, Transform3D(Basis.looking_at(d.normalized(), Vector3.UP if absf(d.normalized().y) < 0.99 else Vector3.RIGHT), (a + z) * 0.5), FER)
