class_name Perchees
extends RefCounted
## Les tours géantes de NORMA, posées sur des dizaines de pieds (voir Pilotis). Façade vers +z.
## Pour en ajouter une : `_pattes`, un plancher à la hauteur PIEDS, puis tout ce qu'on veut dessus.

const T := Batiment.T
const PIEDS := 4  ## Hauteur des pieds, en blocs : la caméra passe dessous.
const PAS := 3  ## Un pied tous les trois blocs : le héros court entre deux.
const GRIS := Color(0.62, 0.66, 0.84)
const ORANGE := Color(1.0, 0.56, 0.12)
const NUIT := Color(0.24, 0.24, 0.42)


## Des pieds tous les PAS blocs, rayés comme un chantier pour qu'on les voie, et le plancher qu'ils portent.
static func _pattes(b: Batiment, l: int, p: int, mat: Batiment.Mat, coul: Color, plancher: Color, rng: RandomNumberGenerator) -> void:
	b.pieds = PIEDS
	b.portee = 12
	for x in range(0, l, PAS):
		for z in range(0, p, PAS):
			for y in PIEDS:
				Metiers._bloc(b, x, y, z, mat, coul if y % 2 else Metiers.JAUNE, rng, Transform3D(Basis.from_scale(Vector3(0.74, 1, 0.74)), Vector3.ZERO))
	for x in l:
		for z in p:
			Metiers._bloc(b, x, PIEDS, z, mat, plancher.darkened(0.12 * ((x + z) % 2)), rng)


static func _vitres(b: Batiment, x0: int, x1: int, y: int, z0: int, z1: int, pas := 2, coul := Metiers.VERRE) -> void:
	for x in range(x0 + 1, x1, pas):
		Metiers._vitre(b, x, y, z1, Metiers.SUD, coul)
		Metiers._vitre(b, x, y, z0, Metiers.NORD, coul)
	for z in range(z0 + 1, z1, pas):
		Metiers._vitre(b, x0, y, z, Metiers.OUEST, coul)
		Metiers._vitre(b, x1, y, z, Metiers.EST, coul)


## Douze pieds en bois : des cabanes empilées n'importe comment.
static func broc(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(10, 30, 7)
	b.mur = GRIS
	_pattes(b, 10, 7, Batiment.Mat.BOIS, Color(0.5, 0.32, 0.24), Color(0.72, 0.5, 0.32), rng)
	var y := PIEDS + 1
	var k := 0
	for e: Array in [[1, 8, 0, 6, 4], [0, 6, 1, 5, 3], [2, 9, 0, 5, 4], [3, 8, 1, 6, 3], [1, 6, 1, 5, 4], [3, 7, 1, 5, 3], [3, 6, 2, 5, 3]]:
		var c := Color.from_hsv(fposmod(0.04 + 0.17 * k, 1.0), 0.42, 0.92)
		Metiers._murs(b, e[0], e[1], y, y + e[4] - 1, e[2], e[3], [y + e[4] - 1], Batiment.Mat.BOIS, rng, func(_x: int, v: int, _z: int) -> Color: return c.darkened(0.28) if v == y + e[4] - 1 else c)
		_vitres(b, e[0], e[1], y + 1, e[2], e[3], 2, Metiers.VERRE if k % 2 else Color(1.0, 0.86, 0.4))
		if k in [0, 2, 4]:
			Metiers._enseigne(b, ["PROVISOIRE", "DEPUIS 30 ANS", "ÇA TIENT"][k / 2], 6.4, 1.3, Vector3((e[0] + e[1]) * 0.5, y + 2.9, e[3] + 0.5), Metiers._rangee(e[0] + 1, e[1] - 1, y + 2, e[3]), ORANGE, Metiers.ENCRE)
		y += e[4]
		k += 1
	var f := Formes.new().cylindre(0.12, 0.12, 6.0, Vector3(0, 3.0, 0), Metiers.FER, Vector3.ZERO, 6)
	for j in 4:
		f.boite(Vector3(2.6 - 0.5 * j, 0.12, 0.12), Vector3(0, 2.4 + 0.9 * j, 0), Metiers.FER, Vector3(0, 0.8 * j, 0))
	Metiers._accroche(b, f, Vector3(4.5, y, 3.5), [Vector3i(4, y - 1, 3), Vector3i(5, y - 1, 3), Vector3i(4, y - 1, 4), Vector3i(5, y - 1, 4)], Metiers.FER, 1.2)


## Neuf pieds en brique : une tour de guet, avec un œil géant qui surveille tout.
static func guet(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 27, 7)
	b.mur = GRIS
	_pattes(b, 7, 7, Batiment.Mat.BRIQUE, NUIT, ORANGE, rng)
	Metiers._murs(b, 1, 5, 5, 19, 1, 5, [10, 15, 19], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return ORANGE if y in [10, 15] else GRIS)
	for y: int in [6, 8, 12, 13, 17]:
		_vitres(b, 1, 5, y, 1, 5)
	for x in 7:
		for z in 7:
			Metiers._bloc(b, x, 20, z, Batiment.Mat.BOIS, NUIT, rng, Transform3D(Basis.from_scale(Vector3(1, 0.5, 1)), Vector3(0, 0.25 * T, 0)))
	Metiers._murs(b, 0, 6, 21, 23, 0, 6, [23], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return NUIT if y == 23 else GRIS.lightened(0.2))
	for y: int in [22]:
		for n in 5:
			for q in 4:
				var c: Vector3i = [Vector3i(n + 1, y, 6), Vector3i(6, y, n + 1), Vector3i(n + 1, y, 0), Vector3i(0, y, n + 1)][q]
				if q > 0 or n in [0, 4]:
					Metiers._vitre(b, c.x, c.y, c.z, q, Metiers.VERRE, 1.35, 1.1)
	Metiers._murs(b, 2, 4, 24, 25, 2, 4, [25], Batiment.Mat.BOIS, rng, func(_x: int, _y: int, _z: int) -> Color: return ORANGE)
	var oeil := Formes.new().lisse().boule(Vector3(2.5, 1.7, 0.7), Vector3.ZERO, Color.WHITE, 12, 6).boule(Vector3(1.15, 1.15, 0.6), Vector3(0, 0, 0.35), ORANGE, 10, 6).boule(Vector3(0.6, 0.75, 0.4), Vector3(0, 0, 0.68), Metiers.ENCRE, 9, 5).boule(Vector3(0.2, 0.2, 0.2), Vector3(0.28, 0.35, 1.0), Color.WHITE, 6, 4)
	Metiers._accroche(b, oeil, Vector3(3, 22.4, 6.6), Metiers._rangee(1, 5, 22, 6) + Metiers._rangee(1, 5, 21, 6), Color.WHITE, 2.0)
	var feu := Formes.new().cylindre(0.1, 0.1, 4.0, Vector3(0, 2.0, 0), Metiers.FER, Vector3.ZERO, 6).boule(Vector3.ONE * 0.5, Vector3(0, 4.1, 0), Metiers.ROUGE, 8, 5)
	Metiers._gyrophare(Metiers._accroche(b, feu, Vector3(3, 26, 3), [Vector3i(3, 25, 3)], Metiers.ROUGE, 0.9), Vector3(0, 4.1, 0), Metiers.ROUGE, 0.55)
	Metiers._enseigne(b, "ON VOUS VOIT", 7.6, 1.5, Vector3(3, 17.6, 5.5), Metiers._rangee(1, 5, 17, 5), ORANGE, Metiers.ENCRE)


## Vingt pieds en béton : un classeur grand comme un immeuble, où NORMA range ses formulaires.
static func archives(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(13, 32, 10)
	b.mur = GRIS
	_pattes(b, 13, 10, Batiment.Mat.BETON, NUIT.lightened(0.15), NUIT, rng)
	Metiers._murs(b, 0, 12, 5, 30, 0, 9, [12, 21, 30], Batiment.Mat.BRIQUE, rng, func(_x: int, y: int, _z: int) -> Color: return GRIS.darkened(0.3) if y % 5 == 0 else GRIS)
	Metiers._corniche(b, 0, 12, 31, 0, 9, Batiment.Mat.BRIQUE, NUIT, rng)
	var noms := ["A - C", "D - F", "G - M", "N - Z", "PLAINTES"]
	for t in 5:  # Cinq tiroirs ; l'un d'eux est resté ouvert.
		var y := 6 + 5 * t
		var ouvert := t == 3
		var sort := 3.6 if ouvert else 0.5
		var f := Formes.new().boite(Vector3(11.2 * T, 3.5 * T, sort), Vector3(0, 0, sort * 0.5), GRIS.lightened(0.25))
		f.boite(Vector3(5.4, 0.5, 0.5), Vector3(0, -1.1, sort + 0.35), Metiers.FER).boite(Vector3(0.4, 0.5, 0.4), Vector3(-2.5, -1.1, sort + 0.1), Metiers.FER).boite(Vector3(0.4, 0.5, 0.4), Vector3(2.5, -1.1, sort + 0.1), Metiers.FER)
		f.boite(Vector3(6.4, 1.9, 0.12), Vector3(0, 0.9, sort + 0.04), Metiers.BLANC)
		if ouvert:  # Des dossiers qui dépassent.
			for k in 9:
				f.boite(Vector3(15.0 - 0.8 * (k % 3), 1.5 + 0.3 * (k % 2), 0.12), Vector3(0.3 * (k % 3), 1.75 * T + 0.4, 0.35 + 0.35 * k), [Color(1.0, 0.85, 0.5), Metiers.BLANC, Color(1.0, 0.6, 0.6)][k % 3])
		var d := Metiers._accroche(b, f, Vector3(6, y + 1.9, 9.5), range(1, 12, 2).map(func(x: int) -> Vector3i: return Vector3i(x, y + 1, 9)) + range(1, 12, 2).map(func(x: int) -> Vector3i: return Vector3i(x, y + 2, 9)), GRIS.lightened(0.25), 2.6)
		Metiers._mot(d, noms[t], 1.3, Vector3(0, 0.9, sort + 0.13), Metiers.ENCRE, 6.0)
	for t in 5:
		for y: int in [7 + 5 * t, 8 + 5 * t]:
			for z in range(1, 9, 2):
				Metiers._vitre(b, 0, y, z, Metiers.OUEST)
				Metiers._vitre(b, 12, y, z, Metiers.EST)
			for x in range(1, 12, 2):
				Metiers._vitre(b, x, y, 0, Metiers.NORD)
	Metiers._enseigne(b, "ARCHIVES", 12.0, 2.6, Vector3(6, 32.4, 7), Metiers._rangee(2, 10, 30, 7), ORANGE, Metiers.ENCRE)


## Trente-six pieds en acier : le gratte-ciel de NORMA, en gradins, avec sa flèche.
static func siege(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(16, 46, 16)
	b.mur = GRIS
	_pattes(b, 16, 16, Batiment.Mat.ACIER, Color(0.45, 0.48, 0.62), NUIT, rng)
	var y := PIEDS + 1
	for e: Array in [[1, 14, 5], [3, 12, 12], [5, 10, 14], [6, 9, 8]]:
		var y0 := y
		var y1: int = y + e[2] - 1
		Metiers._murs(b, e[0], e[1], y0, y1, e[0], e[1], [y1], Batiment.Mat.BETON, rng, func(x: int, v: int, z: int) -> Color:
			if v == y1:
				return ORANGE
			return NUIT.lightened(0.12) if (x == e[0] or x == e[1]) and (z == e[0] or z == e[1]) else GRIS)
		for v in range(y0, y1):
			if (v - y0) % 3 != 2:
				_vitres(b, e[0], e[1], v, e[0], e[1], 2, Metiers.VERRE if v % 2 else Metiers.VERRE.darkened(0.15))
		y = y1 + 1
	Metiers._murs(b, 7, 8, y, y + 1, 7, 8, [y + 1], Batiment.Mat.BETON, rng, func(_x: int, _y: int, _z: int) -> Color: return ORANGE)
	var f := Formes.new().cylindre(1.5, 0.12, 9.0, Vector3(0, 4.5, 0), ORANGE, Vector3.ZERO, 6).cylindre(0.08, 0.08, 3.0, Vector3(0, 10.0, 0), Metiers.FER, Vector3.ZERO, 6).boule(Vector3.ONE * 0.4, Vector3(0, 11.5, 0), Metiers.ROUGE, 8, 5)
	Metiers._gyrophare(Metiers._accroche(b, f, Vector3(7.5, y + 2, 7.5), [Vector3i(7, y + 1, 7), Vector3i(8, y + 1, 7), Vector3i(7, y + 1, 8), Vector3i(8, y + 1, 8)], ORANGE, 1.8), Vector3(0, 11.5, 0), Metiers.ROUGE, 0.5)
	Metiers._enseigne(b, "NORMA", 11.0, 4.0, Vector3(7.5, 19.0, 12.5), Metiers._rangee(4, 11, 18, 12) + Metiers._rangee(4, 11, 19, 12), ORANGE, Color.WHITE)
	Metiers._enseigne(b, "TOUT EST SOUS CONTRÔLE", 17.0, 1.9, Vector3(7.5, 7.0, 14.5), Metiers._rangee(2, 13, 6, 14), Metiers.JAUNE, Metiers.ENCRE)
