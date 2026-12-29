class_name Maisons
extends RefCounted
## Les modèles de maisons que l'éditeur propose : chacun a sa silhouette. Mêmes blocs et mêmes outils que les bâtiments
## à métier (voir Metiers, où est leur fiche). Une fonction par modèle, façade vers +z.

const T := Batiment.T
const BOIS := Color(0.62, 0.4, 0.25)
const SOMBRE := Color(0.36, 0.22, 0.17)
const PAILLE := Color(0.93, 0.74, 0.36)
const PIERRE := Color(0.72, 0.7, 0.74)
const CREME := Color(1.0, 0.94, 0.8)
const VERT := Color(0.35, 0.66, 0.4)


# --- Des outils -------------------------------------------------------------------

## Un toit à deux pans, faîtage de l'arrière vers l'avant, sur une largeur impaire. debord : de combien de blocs il
## descend plus bas que le haut des murs.
static func _toit(b: Batiment, x0: int, x1: int, y: int, z0: int, z1: int, mat: Batiment.Mat, coul: Color, rng: RandomNumberGenerator, debord := 0) -> void:
	var n := (x1 - x0) / 2
	for k in range(-debord, n + 1):
		for z in range(z0, z1 + 1):
			var c := coul.lightened(rng.randf() * 0.1)
			if k == n:
				b._case(Vector3i(x0 + k, y + k, z), Batiment.Genre.FAITE, mat, c)
				continue
			b._case(Vector3i(x0 + k, y + k, z), Batiment.Genre.PENTE_G, mat, c)
			b._case(Vector3i(x1 - k, y + k, z), Batiment.Genre.PENTE_D, mat, c)
			if z == z0 or z == z1:
				for x in range(x0 + maxi(k, 0) + 1, x1 - maxi(k, 0)):
					if k >= 0:
						b._case(Vector3i(x, y + k, z), Batiment.Genre.CUBE, mat, b.mur)


## Les planches de rive, le long du pignon : elles cachent les marches du toit. pente : montée par bloc de largeur.
static func _rives(b: Batiment, x0: float, x1: float, y: float, z: float, pente: float, coul: Color, appuis: Array, epais := 0.36, cote := 1.0) -> Decor:
	var f := Formes.new()
	var demi := (x1 - x0) * 0.5 * T
	var haut := demi * pente
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(sqrt(demi * demi + haut * haut) + 0.3, epais, 0.3), Vector3(demi * 0.5 * s, haut * 0.5 + 0.02, 0.1 * cote), coul, Vector3(0, 0, -atan(pente) * s))
	return Metiers._accroche(b, f, Vector3((x0 + x1) * 0.5, y, z), appuis, coul, 1.2)


## Une porte de maison. ou : le milieu de son pied, en blocs.
static func _porte(b: Batiment, ou: Vector3, appuis: Array, coul: Color, ronde := false, large := 1.15, haut := 1.45, cote := Metiers.SUD) -> void:
	var f := Formes.new()
	if ronde:
		Metiers._arche(f, large + 0.3, haut * 0.65, 0.2, Vector3.ZERO, SOMBRE)
		Metiers._arche(f, large, haut * 0.65, 0.28, Vector3.ZERO, coul)
	else:
		f.boite(Vector3(large + 0.26, haut + 0.13, 0.2), Vector3(0, haut * 0.5 + 0.06, 0), SOMBRE).boite(Vector3(large, haut, 0.28), Vector3(0, haut * 0.5, 0), coul)
	for x: float in [-0.25, 0.25]:
		f.boite(Vector3(0.05, haut * 0.8, 0.31), Vector3(x * large, haut * 0.45, 0), coul.darkened(0.25))
	f.boule(Vector3.ONE * 0.09, Vector3(large * 0.36, haut * 0.45, 0.18), Metiers.OR, 6, 4)
	f.boite(Vector3(large + 0.7, 0.16, 0.7), Vector3(0, 0.08, 0.35), PIERRE)
	Metiers._accroche(b, f, ou, appuis, coul, 0.7, cote)


## Une jardinière fleurie, sous une fenêtre.
static func _fleurs(b: Batiment, x: float, y: float, z: float, bloc: Vector3i, coul: Color) -> void:
	var f := Formes.new().boite(Vector3(1.3, 0.26, 0.34), Vector3(0, 0, 0.32), BOIS)
	for k in 5:
		f.boule(Vector3.ONE * 0.17, Vector3(-0.5 + 0.25 * k, 0.2 + 0.07 * (k % 2), 0.34), coul if k % 2 == 0 else VERT, 6, 4)
	Metiers._accroche(b, f, Vector3(x, y, z), [bloc], coul, 0.4)


## Une souche de cheminée posée sur une case, avec un filet de fumée.
static func _cheminee(b: Batiment, x: int, y: int, z: int, haut: int, coul: Color, rng: RandomNumberGenerator, gros := 0.6) -> void:
	for k in haut:
		if b.blocs.has(Vector3i(x, y + k, z)):
			continue
		Metiers._bloc(b, x, y + k, z, Batiment.Mat.BRIQUE, coul, rng, Transform3D(Basis.from_scale(Vector3(gros, 1, gros)), Vector3.ZERO))
	var f := Formes.new().boite(Vector3(gros * T + 0.24, 0.2, gros * T + 0.24), Vector3(0, 0.1, 0), coul.darkened(0.25)).cylindre(0.24, 0.2, 0.45, Vector3(0, 0.35, 0), Color(0.8, 0.42, 0.3), Vector3.ZERO, 8)
	var d := Metiers._accroche(b, f, Vector3(x, y + haut, z), [Vector3i(x, y + haut - 1, z)], coul, 0.5)
	var p := Metiers._nuage(0.8)
	p.amount = 6
	p.position.y = 0.7
	p.visibility_range_end = 90.0
	d.add_child(p)


# --- Les modèles ------------------------------------------------------------------

## Basse, ronde de partout, avec un énorme toit de paille qui descend presque jusqu'à terre.
static func chaumiere(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 8, 6)
	b.mur = CREME
	Metiers._murs(b, 1, 7, 0, 1, 0, 5, [], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return PIERRE if y == 0 else CREME)
	_toit(b, 1, 7, 2, 0, 5, Batiment.Mat.BOIS, PAILLE, rng, 1)
	for z: int in [0, 5]:
		for x: int in [2, 6]:
			Metiers._vitre(b, x, 1, z, Metiers.SUD if z else Metiers.NORD, Metiers.VERRE, 1.0, 0.9)
	Metiers._vitre(b, 4, 3, 5, Metiers.SUD, Color(1.0, 0.86, 0.4), 0.8, 0.8)
	for x: float in [2.0, 6.0]:
		_fleurs(b, x, 0.98, 5.5, Vector3i(int(x), 1, 5), Color(1.0, 0.42, 0.5))
	_porte(b, Vector3(4, 0, 5.5), [Vector3i(4, 0, 5), Vector3i(4, 1, 5)], VERT, true, 1.7, 2.1)
	var f := Formes.new()  # Le bourrelet de paille, sur le faîtage et le long du pignon.
	f.lisse().cylindre(0.5, 0.5, 6 * T + 0.7, Vector3(0, 0.12, 0), PAILLE.darkened(0.14), Vector3(PI / 2, 0, 0), 9).lisse(false)
	for k in 7:
		f.boite(Vector3(1.5, 0.16, 0.16), Vector3(0, 0.42, -4.2 + 1.4 * k), SOMBRE)
	Metiers._accroche(b, f, Vector3(4, 5.55, 2.5), range(6).map(func(z: int) -> Vector3i: return Vector3i(4, 5, z)), PAILLE, 1.8)
	for z: float in [5.5, -0.5]:
		var zi := 5 if z > 0 else 0
		_rives(b, -0.5, 8.5, 1.05, z, 1.0, PAILLE.darkened(0.14), [Vector3i(1, 2, zi), Vector3i(2, 3, zi), Vector3i(6, 3, zi), Vector3i(7, 2, zi)], 0.62, signf(z))
	_cheminee(b, 6, 4, 2, 3, PIERRE, rng, 0.75)
	var puits := Formes.new().lisse().cylindre(0.75, 0.75, 0.9, Vector3(0, 0.45, 0), PIERRE, Vector3.ZERO, 11).cylindre(0.55, 0.55, 0.92, Vector3(0, 0.47, 0), Color(0.25, 0.5, 0.8), Vector3.ZERO, 11).lisse(false)
	for s: float in [-0.65, 0.65]:
		puits.boite(Vector3(0.12, 2.0, 0.12), Vector3(s, 1.3, 0), SOMBRE)
	puits.boite(Vector3(1.0, 0.12, 1.3), Vector3(-0.42, 2.45, 0), PAILLE, Vector3(0, 0, 0.6)).boite(Vector3(1.0, 0.12, 1.3), Vector3(0.42, 2.45, 0), PAILLE, Vector3(0, 0, -0.6))
	Metiers._accroche(b, puits, Vector3(7.4, 0, 6.5), [Vector3i(7, 0, 5), Vector3i(6, 0, 5)], PIERRE, 0.9)
	b.drapeau = Metiers._p(b, 1.6, 2.6, 4)


## Haute et étroite, l'étage plus large que le bas, des poutres partout et un toit très raide.
static func colombages(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(5, 11, 5)
	b.mur = CREME
	Metiers._murs(b, 0, 4, 0, 0, 0, 4, [], Batiment.Mat.BRIQUE, rng, func(_x: int, _y: int, _z: int) -> Color: return PIERRE)
	for y in range(1, 4):
		for x in 5:
			for z in 5:
				if x in [0, 4] or z in [0, 4] or y in [1, 3]:
					var s := 1.0 + 0.09 * mini(y, 2)  # Chaque étage déborde un peu plus.
					Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, CREME, rng, Transform3D(Basis.from_scale(Vector3(s, 1, s)), Vector3((x - 2) * (s - 1.0), 0, (z - 2) * (s - 1.0)) * T))
	var tuile := Color(0.72, 0.3, 0.26)
	for k in 3:  # Le toit raide : deux blocs de haut pour un de large.
		for z in 5:
			var gz := Transform3D(Basis.from_scale(Vector3(1.18, 2, 1.18)), Vector3((k - 2) * 0.18, 0.5, (z - 2) * 0.18) * T)
			var c := tuile.lightened(rng.randf() * 0.12)
			if k == 2:
				b.poses[b._case(Vector3i(2, 8, z), Batiment.Genre.FAITE, Batiment.Mat.BOIS, c)] = Transform3D(Basis.from_scale(Vector3(1.18, 2, 1.18)), Vector3(0, 0.5, (z - 2) * 0.18) * T)
			else:
				b.poses[b._case(Vector3i(k, 4 + 2 * k, z), Batiment.Genre.PENTE_G, Batiment.Mat.BOIS, c)] = gz
				b.poses[b._case(Vector3i(4 - k, 4 + 2 * k, z), Batiment.Genre.PENTE_D, Batiment.Mat.BOIS, c)] = Transform3D(gz.basis, Vector3(-gz.origin.x, gz.origin.y, gz.origin.z))
				for x in range(k + 1, 4 - k):
					for y in 2:
						if z in [0, 4] or x in [k + 1, 3 - k]:
							Metiers._bloc(b, x, 4 + 2 * k + y, z, Batiment.Mat.BOIS, CREME, rng, Transform3D(Basis.from_scale(Vector3(1.0, 1, 1.18)), Vector3(0, 0, (z - 2) * 0.18) * T))
	for c in 4:  # Les poutres d'une façade.
		var f := Formes.new()
		var l := 5 * T * 1.18
		for y: float in [0.0, T, 3 * T]:
			f.boite(Vector3(l + 0.1, 0.26, 0.24), Vector3(0, y, 0), SOMBRE)
		for x: float in [-l * 0.5 + 0.1, -l * 0.17, l * 0.17, l * 0.5 - 0.1]:
			f.boite(Vector3(0.24, 3 * T, 0.22), Vector3(x, 1.5 * T, 0), SOMBRE)
		for s: float in [-1.0, 1.0]:
			f.boite(Vector3(0.2, 2.3, 0.2), Vector3(s * l * 0.335, 0.52 * T, 0), SOMBRE, Vector3(0, 0, 0.9 * s))
			f.boite(Vector3(0.2, 2.2, 0.2), Vector3(s * l * 0.335, 2.75 * T, 0), SOMBRE, Vector3(0, 0, -0.95 * s))
		var dehors: float = 2.0 + 0.5 * 1.18 + 2.0 * 0.18
		var ou: Vector3 = [Vector3(2, 1, 2 + dehors), Vector3(2 + dehors, 1, 2), Vector3(2, 1, 2 - dehors), Vector3(2 - dehors, 1, 2)][c]
		var tenu := []
		for x in 5:
			for y: int in [1, 2, 3]:
				tenu.append([Vector3i(x, y, 4), Vector3i(4, y, x), Vector3i(x, y, 0), Vector3i(0, y, x)][c])
		Metiers._accroche(b, f, ou, tenu, SOMBRE, 1.6, c)
	for v: Array in [[2, 2, 4, 0], [2, 2, 0, 2], [0, 2, 2, 3], [4, 2, 2, 1], [2, 5, 4, 0]]:
		Metiers._vitre(b, v[0], v[1], v[2], v[3], Metiers.VERRE, 1.2, 1.05)
		b._vitres[-1].origin += Basis(Vector3.UP, v[3] * PI / 2) * Vector3(0, 0, 0.36 * T + 0.09 * T)
	for x: int in [0, 4]:
		Metiers._vitre(b, x, 0, 4, 0)
	_porte(b, Vector3(2, 0, 4.5), [Vector3i(2, 0, 4), Vector3i(2, 1, 4)], Color(0.75, 0.25, 0.25), true, 1.2, 1.7)
	for z: float in [4.95, -0.95]:
		var zi := 4 if z > 0 else 0
		_rives(b, -0.95, 4.95, 4.0, z, 2.0, SOMBRE, [Vector3i(0, 4, zi), Vector3i(1, 6, zi), Vector3i(3, 6, zi), Vector3i(4, 4, zi)], 0.34, signf(z))
	_fleurs(b, 2, 1.95, 5.2, Vector3i(2, 2, 4), Color(1.0, 0.45, 0.35))
	var enseigne := Formes.new().boite(Vector3(0.1, 0.1, 1.2), Vector3(0, 0.55, 0.6), SOMBRE).lisse().cylindre(0.5, 0.5, 0.12, Vector3(0, 0, 0.75), Metiers.OR, Vector3(0, 0, PI / 2), 12)
	Metiers._accroche(b, enseigne, Vector3(4, 1.7, 4.95), [Vector3i(4, 1, 4)], Metiers.OR, 0.5)
	_cheminee(b, 3, 7, 1, 3, Color(0.78, 0.42, 0.34), rng)
	b.drapeau = Metiers._p(b, 0.4, 5.2, 3)


## Tout en rondins sur un socle de pierre, avec un très large toit plat, un balcon et de la neige.
static func chalet(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 6, 7)
	b.portee = 4
	b.mur = BOIS
	Metiers._murs(b, 1, 7, 0, 2, 0, 5, [2], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return PIERRE if y == 0 else BOIS)
	for z in [0, 5]:
		for x in range(2, 7):
			var bas := 0.6 if x in [2, 6] else 1.0  # Sous la pente, sans la percer.
			Metiers._bloc(b, x, 3, z, Batiment.Mat.BOIS, BOIS, rng, Transform3D(Basis.from_scale(Vector3(1, bas, 1)), Vector3(0, (bas - 1.0) * 0.5 * T, 0)))
		Metiers._bloc(b, 4, 4, z, Batiment.Mat.BOIS, BOIS, rng, Transform3D(Basis.from_scale(Vector3(1, 0.5, 1)), Vector3(0, -0.25 * T, 0)))
	for x: int in [2, 6, 4]:
		for z in range(1, 5):
			Metiers._bloc(b, x, 3, z, Batiment.Mat.BOIS, BOIS, rng, Transform3D(Basis.from_scale(Vector3(1, 0.3, 1)), Vector3(0, -0.35 * T, 0)))
	var neige := Color(0.97, 0.98, 1.0)
	var a := atan(0.5)
	for x in 9:  # Des plaques posées en pente douce, qui débordent de partout.
		var s := x - 4
		var haut := (2.35 + (4.0 - absf(s)) * 0.5 + 0.42) * T
		for z in 7:
			var y := 3 if absi(s) > 2 else 4
			if b.blocs.has(Vector3i(x, y, z)):
				y += 1
			var i := Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, neige if absi(s) < 4 and (x + z * 3) % 11 else SOMBRE.lightened(0.12), rng)
			b.poses[i] = Transform3D(Basis(Vector3.BACK, -a * signf(s)) * Basis.from_scale(Vector3(1.13 if s else 1.0, 0.3, 1.02)), Vector3(0, haut - (y + 0.5) * T - (0.2 if s == 0 else 0.0), 0))
	for x: int in [2, 4, 6]:
		Metiers._vitre(b, x, 1, 5, Metiers.SUD, Color(1.0, 0.86, 0.4), 1.1, 1.1)
	for z: int in [1, 3]:
		Metiers._vitre(b, 1, 1, z, Metiers.OUEST)
		Metiers._vitre(b, 7, 1, z, Metiers.EST)
	Metiers._vitre(b, 3, 1, 0, Metiers.NORD)
	Metiers._vitre(b, 5, 1, 0, Metiers.NORD)
	Metiers._vitre(b, 4, 3, 5, Metiers.SUD, Color(1.0, 0.86, 0.4))
	var f := Formes.new()  # Le balcon, et ses cœurs découpés.
	f.boite(Vector3(7 * T + 0.2, 0.2, 1.5), Vector3(0, 0, 0.75), SOMBRE).boite(Vector3(7 * T + 0.3, 0.18, 0.18), Vector3(0, 1.05, 1.4), SOMBRE)
	for k in 12:
		f.boite(Vector3(0.62, 0.9, 0.1), Vector3(-5.2 + 0.945 * k, 0.52, 1.4), BOIS.lightened(0.18 if k % 2 else 0.05))
		if k % 3 == 1:
			f.boule(Vector3(0.12, 0.12, 0.06), Vector3(-5.3 + 0.945 * k, 0.6, 1.46), Metiers.ROUGE, 6, 4).boule(Vector3(0.12, 0.12, 0.06), Vector3(-5.1 + 0.945 * k, 0.6, 1.46), Metiers.ROUGE, 6, 4) \
				.boite(Vector3(0.17, 0.17, 0.05), Vector3(-5.2 + 0.945 * k, 0.5, 1.47), Metiers.ROUGE, Vector3(0, 0, PI / 4))
	Metiers._accroche(b, f, Vector3(4, 1.05, 5.5), Metiers._rangee(1, 7, 1, 5), BOIS, 1.7)
	_porte(b, Vector3(4, 0, 5.5), [Vector3i(4, 0, 5)], Color(0.3, 0.55, 0.42), false, 1.2, 1.35)
	for z: float in [6.55, -0.55]:
		_rives(b, -0.5, 8.5, 2.62, z, 0.5, SOMBRE, [Vector3i(2, 3, 5 if z > 0 else 0), Vector3i(6, 3, 5 if z > 0 else 0)], 0.42, signf(z))
	var tas := Formes.new()  # Le bois pour l'hiver.
	for r in 4:
		for k in 6 - r:
			tas.lisse().cylindre(0.2, 0.2, 1.1, Vector3(-1.0 + 0.4 * k + 0.2 * r, 0.2 + 0.35 * r, 0.6), Color(0.85, 0.65, 0.42), Vector3(PI / 2, 0, 0), 7)
	Metiers._accroche(b, tas, Vector3(6.4, 0, 5.5), [Vector3i(6, 0, 5), Vector3i(7, 0, 5)], BOIS, 0.9)
	_cheminee(b, 6, 4, 2, 2, PIERRE, rng, 0.7)
	b.drapeau = Metiers._p(b, 1.5, 3.4, 1)


## La grange rouge à toit brisé, et son silo.
static func grange(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 9, 8)
	var rouge := Color(0.8, 0.22, 0.2)
	var gris := Color(0.46, 0.44, 0.56)
	b.mur = rouge
	Metiers._murs(b, 0, 6, 0, 2, 0, 7, [], Batiment.Mat.BOIS, rng, func(_x: int, _y: int, _z: int) -> Color: return rouge)
	for z in 8:  # Raide en bas, plus doux en haut.
		b.poses[b._case(Vector3i(0, 3, z), Batiment.Genre.PENTE_G, Batiment.Mat.BOIS, gris)] = Transform3D(Basis.from_scale(Vector3(1, 2, 1)), Vector3(0, 0.5 * T, 0))
		b.poses[b._case(Vector3i(6, 3, z), Batiment.Genre.PENTE_D, Batiment.Mat.BOIS, gris)] = Transform3D(Basis.from_scale(Vector3(1, 2, 1)), Vector3(0, 0.5 * T, 0))
		for y: int in [3, 4]:
			for x in range(1, 6):
				if x in [1, 5] or z in [0, 7]:
					Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, rouge, rng)
	_toit(b, 1, 5, 5, 0, 7, Batiment.Mat.BOIS, gris.lightened(0.12), rng)
	var p := Formes.new()  # La grande porte, avec ses croix blanches.
	p.boite(Vector3(4.7, 4.1, 0.2), Vector3(0, 2.05, 0), Metiers.BLANC)
	for s: float in [-1.0, 1.0]:
		p.boite(Vector3(2.05, 3.7, 0.26), Vector3(1.12 * s, 1.95, 0), rouge.darkened(0.18))
		for t: float in [-1.0, 1.0]:
			p.boite(Vector3(0.24, 3.9, 0.32), Vector3(1.12 * s, 1.95, 0), Metiers.BLANC, Vector3(0, 0, 0.48 * t))
	Metiers._accroche(b, p, Vector3(3, 0, 7.55), Metiers._rangee(2, 4, 1, 7) + Metiers._rangee(2, 4, 2, 7), rouge, 1.9)
	var g := Formes.new().boite(Vector3(2.0, 2.0, 0.2), Vector3.ZERO, Metiers.BLANC).boite(Vector3(1.6, 1.6, 0.26), Vector3.ZERO, SOMBRE)
	g.boite(Vector3(1.3, 0.75, 0.6), Vector3(0, -0.35, 0.15), PAILLE).boite(Vector3(0.24, 0.24, 1.7), Vector3(0, 1.4, 0.7), SOMBRE)
	Metiers._accroche(b, g, Vector3(3, 4.2, 7.55), Metiers._rangee(2, 4, 4, 7) + Metiers._rangee(2, 4, 3, 7), PAILLE, 1.0)
	for z: float in [7.5, -0.5]:
		var s := signf(z)
		var zi := 7 if z > 0 else 0
		_rives(b, 0.5, 5.5, 5.0, z, 1.0, Metiers.BLANC, [Vector3i(2, 5, zi), Vector3i(3, 5, zi), Vector3i(4, 5, zi)], 0.32, s)
		for c: float in [-1.0, 1.0]:
			var f := Formes.new().boite(Vector3(0.32, 3.65, 0.3), Vector3(0, 0, 0.1 * s), Metiers.BLANC, Vector3(0, 0, atan(0.5) * c))
			Metiers._accroche(b, f, Vector3(3 + 3 * c, 4.0, z), [Vector3i(3 + int(3 * c), 3, zi), Vector3i(3 + int(2 * c), 4, zi)], Metiers.BLANC, 0.9)
	for z: int in [1, 3, 5]:
		Metiers._vitre(b, 0, 1, z, Metiers.OUEST)
		Metiers._vitre(b, 6, 1, z, Metiers.EST)
	var girouette := Formes.new().cylindre(0.05, 0.05, 1.6, Vector3(0, 0.8, 0), Metiers.FER, Vector3.ZERO, 5).boite(Vector3(1.3, 0.08, 0.08), Vector3(0, 1.2, 0), Metiers.FER)
	girouette.boule(Vector3(0.34, 0.26, 0.1), Vector3(0, 1.7, 0), Metiers.OR, 8, 5).boule(Vector3(0.14, 0.2, 0.08), Vector3(0.28, 1.98, 0), Metiers.OR, 7, 4).boite(Vector3(0.3, 0.36, 0.06), Vector3(-0.34, 1.88, 0), Metiers.OR, Vector3(0, 0, 0.5)).boule(Vector3(0.08, 0.1, 0.06), Vector3(0.28, 2.18, 0), Metiers.ROUGE, 5, 3)
	Metiers._accroche(b, girouette, Vector3(3, 7.6, 5.5), [Vector3i(3, 7, 5)], Metiers.OR, 0.5)
	b.drapeau = Metiers._p(b, 1, 6, 2)


static func silo(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(4, 9, 4)
	b.portee = 4
	b.mur = Metiers.FER
	for y in 7:
		Metiers._anneau(b, 1.5, 1.5, y, 1.5, 0.0, 0.5, Batiment.Mat.ACIER, Metiers.FER.lightened(0.25 if y % 2 else 0.12), rng)
	Metiers._anneau(b, 1.5, 1.5, 7, 1.28, -0.75, 0.5, Batiment.Mat.ACIER, Metiers.ROUGE, rng)
	var f := Formes.new().lisse().boule(Vector3(1.75, 1.25, 1.75), Vector3.ZERO, Metiers.ROUGE, 10, 6).boule(Vector3.ONE * 0.28, Vector3(0, 1.3, 0), Metiers.BLANC, 7, 4)
	Metiers._accroche(b, f, Vector3(1.5, 7.75, 1.5), b.cases.filter(func(c: Vector3i) -> bool: return c.y == 7), Metiers.ROUGE, 1.3)


## Une tour ronde, une coiffe pointue, et de grandes ailes qui tournent.
static func moulin(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 10, 7)
	b.portee = 5
	b.mur = CREME
	for y in 7:
		Metiers._anneau(b, 3, 3, y, 2.55 - 0.12 * y, -0.12, 0.5, Batiment.Mat.BRIQUE, PIERRE if y == 0 else CREME, rng)
	for x in range(1, 6):  # Le plancher du haut, qui porte la coiffe.
		for z in range(1, 6):
			if Vector2(x - 3, z - 3).length() < 1.9 and not b.blocs.has(Vector3i(x, 6, z)):
				Metiers._bloc(b, x, 6, z, Batiment.Mat.BOIS, BOIS, rng)
	for y in range(7, 10):
		var r: float = [1.95, 1.2, 0.0][y - 7]
		if r > 0.9:
			Metiers._anneau(b, 3, 3, y, r, -0.75, 0.5, Batiment.Mat.BOIS, Metiers.BLEU.lerp(Color(0.3, 0.35, 0.6), 0.5), rng)
		if r < 1.5:
			Metiers._bloc(b, 3, y, 3, Batiment.Mat.BOIS, Metiers.BLEU.lerp(Color(0.3, 0.35, 0.6), 0.5), rng, Transform3D(Basis(Vector3.UP, PI / 4) * Basis.from_scale(Vector3(0.95, 1, 0.95) if y == 8 else Vector3(0.6, 0.8, 0.6)), Vector3(0, 0.0 if y == 8 else -0.1 * T, 0)))
	if not b.blocs.has(Vector3i(3, 7, 3)):
		Metiers._bloc(b, 3, 7, 3, Batiment.Mat.BOIS, BOIS, rng)
	var bleu := Metiers.BLEU.lerp(Color(0.3, 0.35, 0.6), 0.5)
	var pointe := Formes.new().cylindre(1.75 * T, 0.0, 2.1 * T, Vector3(0, 1.05 * T, 0), bleu, Vector3.ZERO, 12).boule(Vector3.ONE * 0.3, Vector3(0, 2.1 * T, 0), Metiers.OR, 8, 5)
	Metiers._accroche(b, pointe, Vector3(3, 8.0, 3), b.cases.filter(func(c: Vector3i) -> bool: return c.y in [7, 8]), bleu, 1.6)
	_porte(b, Vector3(3, 0, 5.78), [Vector3i(3, 0, 5), Vector3i(3, 1, 5), Vector3i(3, 0, 6), Vector3i(3, 1, 6)], Metiers.ROUGE, true, 1.4, 2.2)
	for v: Array in [[3.0, 0.0], [4.2, PI / 2], [2.4, -PI / 2], [3.6, PI]]:
		var f := Formes.new()
		Metiers._arche(f, 1.0, 0.8, 0.3, Vector3.ZERO, SOMBRE)
		Metiers._arche(f, 0.74, 0.75, 0.4, Vector3(0, 0.08, 0), Metiers.VERRE)
		var r: float = 2.55 - 0.12 * v[0] + 0.16
		var vers := Vector3(sin(v[1]), 0, cos(v[1]))
		var tenu := b.cases.filter(func(c: Vector3i) -> bool: return c.y == int(v[0]) and Vector2(c.x - 3 - vers.x * 2.3, c.z - 3 - vers.z * 2.3).length() < 1.1)
		Metiers._accroche(b, f, Vector3(3 + vers.x * r, v[0], 3 + vers.z * r), tenu, Metiers.VERRE, 0.5).basis = Basis(Vector3.UP, v[1])
	var axe := Formes.new().lisse().cylindre(0.3, 0.3, 1.6, Vector3(0, 0, 0.2), SOMBRE, Vector3(PI / 2, 0, 0), 9).boule(Vector3.ONE * 0.42, Vector3(0, 0, 1.15), Metiers.OR, 9, 6)
	var haut := b.cases.filter(func(c: Vector3i) -> bool: return c.y in [6, 7] and c.z >= 4 and absi(c.x - 3) < 2)
	var d := Metiers._accroche(b, axe, Vector3(3, 6.9, 5.0), haut, SOMBRE, 2.6)
	var ailes := Formes.new()
	for k in 4:
		var q := Basis(Vector3.BACK, k * PI / 2)
		var tourne := Vector3(0, 0, k * PI / 2)
		ailes.boite(Vector3(0.2, 5.6, 0.16), q * Vector3(0, 2.8, 0), SOMBRE, tourne)
		ailes.boite(Vector3(1.15, 4.3, 0.06), q * Vector3(0.62, 3.35, 0.02), Metiers.BLANC, tourne)
		for j in 6:
			ailes.boite(Vector3(1.3, 0.09, 0.12), q * Vector3(0.6, 1.25 + 0.84 * j, 0.03), SOMBRE, tourne)
		ailes.boite(Vector3(0.09, 4.3, 0.12), q * Vector3(1.2, 3.35, 0.03), SOMBRE, tourne)
	var n := ailes.noeud()
	n.position.z = 0.95
	n.rotation.z = 0.4
	d.add_child(n)
	d.tourne = n
	b.drapeau = Metiers._p(b, 5.4, 0, 5.4)


## Deux boîtes blanches posées en travers l'une de l'autre, du verre partout, et une piscine.
static func villa(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(11, 5, 8)
	b.portee = 5
	var blanc := Color(0.97, 0.97, 1.0)
	var gris := Color(0.36, 0.38, 0.48)
	b.mur = blanc
	Metiers._murs(b, 0, 10, 0, 1, 0, 5, [1], Batiment.Mat.BETON, rng, func(x: int, y: int, z: int) -> Color:
		if z == 5 and y == 0 and x > 0 and x < 7:
			return Color.TRANSPARENT
		return gris if x > 7 else blanc)
	Metiers._murs(b, 4, 9, 2, 3, 1, 7, [2, 3], Batiment.Mat.BETON, rng, func(x: int, y: int, z: int) -> Color:
		if z == 7 and y == 2 and x > 4 and x < 9:
			return Color(0.8, 0.6, 0.4)
		return blanc)
	Metiers._corniche(b, 4, 9, 4, 1, 7, Batiment.Mat.BETON, gris, rng, 0.2)
	for v: Array in [[3.5, 0, 5.2, 6, 1, Metiers._rangee(1, 6, 1, 5)], [6.5, 2.5, 7.55, 4, 0.98, Metiers._rangee(5, 8, 3, 7)]]:
		var l: float = v[3] * T
		var h: float = v[4] * T
		var f := Formes.new().boite(Vector3(l, h, 0.14), Vector3(0, h * 0.5, 0), Metiers.ENCRE)
		for k: int in v[3]:
			f.boite(Vector3(T - 0.14, h - 0.24, 0.2), Vector3((k - (v[3] - 1) * 0.5) * T, h * 0.5, 0), Color(0.5, 0.82, 0.95) if k % 3 else Color(1.0, 0.88, 0.5))
		Metiers._accroche(b, f, Vector3(v[0], v[1], v[2]), v[5], Metiers.VERRE, 1.4)
	for z: int in [2, 4, 6]:
		Metiers._vitre(b, 4, 2, z, Metiers.OUEST, Metiers.VERRE, 1.35, 1.3)
		Metiers._vitre(b, 9, 2, z, Metiers.EST, Metiers.VERRE, 1.35, 1.3)
	for x: int in [1, 3, 5, 7]:
		Metiers._vitre(b, x, 1, 0, Metiers.NORD, Metiers.VERRE, 1.3, 0.7)
	_porte(b, Vector3(9, 0, 5.5), [Vector3i(9, 0, 5), Vector3i(9, 1, 5)], Color(1.0, 0.62, 0.2), false, 1.3, 1.5)
	var f := Formes.new().boite(Vector3(0.12, 1.0, 5 * T), Vector3(0, 0.5, 0), Color(0.6, 0.85, 0.95)).boite(Vector3(0.2, 0.1, 5 * T), Vector3(0, 1.03, 0), gris)
	Metiers._accroche(b, f, Vector3(-0.3, 2.0, 2.6), [Vector3i(0, 1, 1), Vector3i(0, 1, 3), Vector3i(0, 1, 5)], Metiers.VERRE, 0.9)
	var parasol := Formes.new().cylindre(0.06, 0.06, 2.2, Vector3(0, 1.1, 0), gris, Vector3.ZERO, 6).lisse().cylindre(1.35, 0.1, 0.6, Vector3(0, 2.3, 0), Color(1.0, 0.62, 0.2), Vector3.ZERO, 9)
	for s: float in [-0.9, 0.9]:
		parasol.lisse(false).boite(Vector3(0.6, 0.14, 1.5), Vector3(s, 0.4, 0), blanc).boite(Vector3(0.6, 0.14, 0.8), Vector3(s, 0.68, -0.95), blanc, Vector3(0.7, 0, 0))
	Metiers._accroche(b, parasol, Vector3(1.9, 2, 3), [Vector3i(1, 1, 3), Vector3i(2, 1, 3)], Color(1.0, 0.62, 0.2), 0.9)
	var bassin := Formes.new().boite(Vector3(6.6, 1.5, 3.4), Vector3(0, -0.45, 0), Color(0.93, 0.88, 0.8)).boite(Vector3(5.8, 0.32, 2.6), Vector3(0, 0.16, 0), Color(0.25, 0.75, 0.98))
	bassin.boite(Vector3(1.8, 0.08, 0.1), Vector3(-1.2, 0.33, 0.4), Color.WHITE).boite(Vector3(1.2, 0.08, 0.1), Vector3(1.0, 0.33, -0.5), Color.WHITE)
	bassin.lisse().cylindre(0.5, 0.5, 0.2, Vector3(1.6, 0.4, 0.4), Color(1.0, 0.5, 0.7), Vector3.ZERO, 11).cylindre(0.27, 0.27, 0.22, Vector3(1.6, 0.4, 0.4), Color(0.25, 0.75, 0.98), Vector3.ZERO, 9)
	Metiers._accroche(b, bassin, Vector3(1.7, 0, 7.6), [Vector3i(0, 0, 5), Vector3i(1, 1, 5), Vector3i(2, 1, 5), Vector3i(3, 1, 5)], Color(0.25, 0.75, 0.98), 1.8)
	b.drapeau = Metiers._p(b, 5, 4.1, 2)


## Une cabane de plage perchée sur des poteaux : casse-les, elle tombe.
static func pilotis(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 9, 7)
	b.portee = 5
	var bleu := Color(0.3, 0.76, 0.78)
	var corail := Color(1.0, 0.5, 0.4)
	b.mur = bleu
	for x: int in [1, 5]:
		for z: int in [0, 3, 6]:
			for y in 2:
				Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, BOIS, rng, Transform3D(Basis.from_scale(Vector3(0.32, 1.0 + 0.78 * y, 0.32)), Vector3(0, 0.39 * T * y, 0)))
	for x in 7:
		for z in 7:
			Metiers._bloc(b, x, 2, z, Batiment.Mat.BOIS, Color(0.85, 0.65, 0.42).darkened(0.1 * (x % 2)), rng, Transform3D(Basis.from_scale(Vector3(1, 0.24, 1)), Vector3(0, 0.38 * T, 0)))
	Metiers._murs(b, 1, 5, 3, 4, 0, 4, [], Batiment.Mat.BOIS, rng, func(_x: int, _y: int, _z: int) -> Color: return bleu)
	_toit(b, 1, 5, 5, 0, 4, Batiment.Mat.BOIS, corail, rng, 1)
	for x: int in [2, 4]:
		Metiers._vitre(b, x, 4, 0, Metiers.NORD)
	Metiers._vitre(b, 5, 3, 1, Metiers.EST)
	Metiers._vitre(b, 5, 3, 3, Metiers.EST)
	Metiers._vitre(b, 1, 3, 1, Metiers.OUEST)
	Metiers._vitre(b, 1, 3, 3, Metiers.OUEST)
	Metiers._vitre(b, 2, 3, 4, Metiers.SUD, Metiers.VERRE, 1.1, 1.0)
	_porte(b, Vector3(4, 3, 4.5), [Vector3i(4, 3, 4), Vector3i(4, 4, 4)], Metiers.JAUNE, false, 1.2, 2.0)
	for z: float in [4.5, -0.5]:
		var zi := 4 if z > 0 else 0
		_rives(b, -0.5, 6.5, 4.05, z, 1.0, Metiers.BLANC, [Vector3i(1, 5, zi), Vector3i(2, 6, zi), Vector3i(4, 6, zi), Vector3i(5, 5, zi)], 0.34, signf(z))
	for c: Array in [[Vector3(2.0, 3, 6.42), 5, Metiers.SUD, Metiers._rangee(0, 4, 2, 6)], [Vector3(6.42, 3, 3), 7, Metiers.EST, range(7).map(func(z: int) -> Vector3i: return Vector3i(6, 2, z))],
			[Vector3(-0.42, 3, 3), 7, Metiers.OUEST, range(7).map(func(z: int) -> Vector3i: return Vector3i(0, 2, z))]]:
		var l: float = c[1] * T
		var f := Formes.new()
		for y: float in [0.5, 1.0]:
			f.boite(Vector3(l, 0.12, 0.12), Vector3(0, y, 0), Metiers.BLANC)
		for k in c[1] + 1:
			f.boite(Vector3(0.14, 1.1, 0.14), Vector3(-l * 0.5 + k * T, 0.55, 0), Metiers.BLANC)
		Metiers._accroche(b, f, c[0], c[3], Metiers.BLANC, 1.1, c[2])
	var e := Formes.new()  # L'échelle.
	for s: float in [-0.45, 0.45]:
		e.boite(Vector3(0.14, 5.3, 0.14), Vector3(s, 2.4, 0.75), BOIS, Vector3(-0.32, 0, 0))
	for k in 9:
		e.boite(Vector3(0.95, 0.1, 0.12), Vector3(0, 0.35 + 0.52 * k, 1.42 - 0.172 * k), BOIS)
	Metiers._accroche(b, e, Vector3(5.5, 0, 6.5), [Vector3i(5, 2, 6), Vector3i(6, 2, 6)], BOIS, 1.1)
	var bouee := Formes.new().lisse()
	for k in 12:
		var a := k * TAU / 12
		bouee.boule(Vector3(0.24, 0.24, 0.16), Vector3(cos(a), sin(a), 0.1) * Vector3(0.55, 0.55, 1), Metiers.ROUGE if k % 3 == 0 else Metiers.BLANC, 6, 4)
	Metiers._accroche(b, bouee, Vector3(3, 6.05, 4.55), [Vector3i(3, 5, 4), Vector3i(3, 6, 4)], Metiers.ROUGE, 0.5)
	b.drapeau = Metiers._p(b, 0.2, 3, 0.3)


## Un gros champignon rouge à pois.
static func champignon(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 7, 9)
	b.portee = 9
	var rouge := Color(0.93, 0.2, 0.2)
	b.mur = CREME
	for y in 3:
		Metiers._anneau(b, 4, 4, y, 2.25 - 0.16 * y, -0.16, 0.6, Batiment.Mat.BOIS, CREME, rng)
	for x in 9:  # Les lamelles, sous le chapeau.
		for z in 9:
			var l := Vector2(x - 4, z - 4).length()
			if l < 3.45:
				Metiers._bloc(b, x, 3, z, Batiment.Mat.BOIS, Color(1.0, 0.85, 0.72), rng, Transform3D(Basis.from_scale(Vector3(1, 0.3, 1)), Vector3(0, -0.05 * T, 0)))
	Metiers._anneau(b, 4, 4, 3, 3.9, -0.35, 0.6, Batiment.Mat.BOIS, rouge, rng)
	Metiers._anneau(b, 4, 4, 4, 3.32, -0.85, 0.6, Batiment.Mat.BOIS, rouge, rng)
	Metiers._anneau(b, 4, 4, 5, 2.2, -1.5, 0.6, Batiment.Mat.BOIS, rouge, rng)
	for x in range(3, 6):
		for z in range(3, 6):
			if not b.blocs.has(Vector3i(x, 5, z)):
				Metiers._bloc(b, x, 5, z, Batiment.Mat.BOIS, rouge, rng, Transform3D(Basis.from_scale(Vector3(1, 0.5, 1)), Vector3(0, 0.15 * T, 0)))
	for c: Vector2i in [Vector2i(4, 4), Vector2i(3, 4), Vector2i(5, 4), Vector2i(4, 3), Vector2i(4, 5)]:  # Le cœur du chapeau, qui porte le dessus.
		Metiers._bloc(b, c.x, 4, c.y, Batiment.Mat.BOIS, CREME, rng)
	var tous := b.cases.duplicate()
	var dome := Formes.new().lisse().boule(Vector3(3.3, 1.35, 3.3), Vector3.ZERO, rouge, 12, 6)
	Metiers._accroche(b, dome, Vector3(4, 5.72, 4), tous.filter(func(c: Vector3i) -> bool: return c.y == 5), rouge, 2.0)
	for v: Array in [[0.15, 3.95, 0.85, 0.35], [1.25, 4.0, 0.7, 0.35], [2.3, 3.95, 0.9, 0.35], [3.4, 4.0, 0.7, 0.35], [4.4, 3.95, 0.85, 0.35], [5.4, 4.0, 0.7, 0.35],
			[0.75, 4.75, 0.62, 0.8], [1.9, 4.8, 0.7, 0.8], [3.0, 4.75, 0.6, 0.8], [4.0, 4.8, 0.7, 0.8], [5.0, 4.75, 0.62, 0.8], [6.0, 4.8, 0.55, 0.8]]:
		var vers := Vector3(sin(v[0]), 0, cos(v[0]))
		var r: float = 3.9 + 0.3 if v[1] < 4.3 else 3.62
		var ou := Vector3(4, v[1] - (0.35 if v[1] < 4.3 else 0.12), 4) + vers * r
		var f := Formes.new().lisse().boule(Vector3(v[2], v[2], 0.22), Vector3.ZERO, Metiers.BLANC, 9, 5)
		var pres: Array = tous.filter(func(c: Vector3i) -> bool: return c.y == int(v[1]) and Vector3(c.x - 4 - vers.x * 3.4, 0, c.z - 4 - vers.z * 3.4).length() < 1.3)
		Metiers._accroche(b, f, ou, pres, Metiers.BLANC, 0.6).basis = Basis(Vector3.UP, v[0]) * Basis(Vector3.RIGHT, -float(v[3]))
	Metiers._accroche(b, Formes.new().lisse().boule(Vector3(1.0, 0.3, 1.0), Vector3.ZERO, Metiers.BLANC, 10, 5), Vector3(4, 6.5, 4), [Vector3i(4, 5, 4)], Metiers.BLANC, 0.8)
	_porte(b, Vector3(4, 0, 6.5), tous.filter(func(c: Vector3i) -> bool: return c.y < 2 and c.z >= 5 and absi(c.x - 4) < 2), Color(0.45, 0.62, 0.3), true, 1.5, 2.3)
	for a: float in [PI / 3.2, -PI / 3.2, PI * 0.72, -PI * 0.72]:  # Des hublots.
		var f := Formes.new().lisse().cylindre(0.55, 0.55, 0.3, Vector3.ZERO, SOMBRE, Vector3(PI / 2, 0, 0), 12).cylindre(0.42, 0.42, 0.4, Vector3.ZERO, Color(1.0, 0.86, 0.4), Vector3(PI / 2, 0, 0), 11).lisse(false)
		f.boite(Vector3(0.08, 0.84, 0.44), Vector3.ZERO, SOMBRE).boite(Vector3(0.84, 0.08, 0.44), Vector3.ZERO, SOMBRE)
		var vers := Vector3(sin(a), 0, cos(a))
		var pres: Array = tous.filter(func(c: Vector3i) -> bool: return c.y == 1 and Vector3(c.x - 4 - vers.x * 2.1, 0, c.z - 4 - vers.z * 2.1).length() < 1.1)
		Metiers._accroche(b, f, Vector3(4, 1.6, 4) + vers * 2.4, pres, Color(1.0, 0.86, 0.4), 0.5).basis = Basis(Vector3.UP, a)
	b.drapeau = Metiers._p(b, 7.6, 0, 7)


## Trois façades étroites serrées l'une contre l'autre, avec leurs pignons en escalier.
static func rangee(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(9, 10, 5)
	b.portee = 4
	var murs := [Color(0.95, 0.6, 0.35), Color(0.35, 0.58, 0.72), Color(0.86, 0.36, 0.42)]
	b.mur = murs[1]
	for k in 3:
		var x0 := 3 * k
		var h: int = [5, 6, 4][k]
		var c: Color = murs[k]
		Metiers._murs(b, x0, x0 + 2, 0, h, 0, 4, [h], Batiment.Mat.BRIQUE, rng, func(_x: int, y: int, _z: int) -> Color: return c.darkened(0.2) if y == 0 else c)
		for z: int in [4, 0]:  # Les marches du pignon.
			var fond := Vector3(0, 0, 0.2 * T * (1.0 if z else -1.0))
			for j in 3:
				Metiers._bloc(b, x0 + j, h + 1, z, Batiment.Mat.BRIQUE, c, rng, Transform3D(Basis.from_scale(Vector3(1, 1.0 if j == 1 else 0.6, 0.6)), fond + Vector3(0, 0.0 if j == 1 else -0.2 * T, 0)))
			Metiers._bloc(b, x0 + 1, h + 2, z, Batiment.Mat.BRIQUE, c, rng, Transform3D(Basis.from_scale(Vector3(0.6, 0.5, 0.6)), fond + Vector3(0, -0.25 * T, 0)))
			var couvre := Formes.new()  # Une pierre claire sur chaque marche.
			for m: Array in [[-1.0, 0.6, 1.0], [1.0, 0.6, 1.0], [0.0, 1.0, 1.0], [0.0, 1.5, 0.6]]:
				couvre.boite(Vector3(m[2] * T + 0.16, 0.2, 0.6 * T + 0.24), Vector3(m[0], m[1], 0) * T + Vector3(0, 0.1, 0) + fond, CREME)
			couvre.boite(Vector3(3 * T - 0.1, 0.24, 0.6 * T + 0.2), Vector3(0, 0.0, 0) + fond, CREME)
			Metiers._accroche(b, couvre, Vector3(x0 + 1, h + 1, z), Metiers._rangee(x0, x0 + 2, h + 1, z), CREME, 1.1)
		for y in range(1, h):
			for x: int in [x0, x0 + 2]:
				Metiers._vitre(b, x, y, 4, Metiers.SUD, Metiers.VERRE, 1.0, 1.15)
			Metiers._vitre(b, x0 + 1, y, 0, Metiers.NORD)
		var croisee := Formes.new()
		Metiers._arche(croisee, 0.95, 0.6, 0.24, Vector3.ZERO, Metiers.ENCRE)
		Metiers._arche(croisee, 0.72, 0.56, 0.32, Vector3(0, 0.06, 0), Color(1.0, 0.86, 0.4))
		Metiers._accroche(b, croisee, Vector3(x0 + 1, h + 1.12, 4.52), [Vector3i(x0 + 1, h + 1, 4)], c, 0.4)
		var poulie := Formes.new().boite(Vector3(0.18, 0.18, 1.3), Vector3(0, 0, 0.6), SOMBRE).boite(Vector3(0.05, 0.9, 0.05), Vector3(0, -0.45, 1.1), CREME).boite(Vector3(0.5, 0.45, 0.45), Vector3(0, -1.0, 1.1), BOIS)
		Metiers._accroche(b, poulie, Vector3(x0 + 1, h + 2.2, 4.4), [Vector3i(x0 + 1, h + 2, 4)], BOIS, 0.5)
		_porte(b, Vector3(x0 + 1, 0, 4.5), [Vector3i(x0 + 1, 0, 4), Vector3i(x0 + 1, 1, 4)], [VERT, Metiers.JAUNE, Metiers.BLEU][k], false, 1.05, 1.5)
		Metiers._vitre(b, x0, 0, 4, Metiers.SUD, Color(1.0, 0.86, 0.4), 0.95, 0.9)
		_fleurs(b, x0 + 2, 0.75, 4.5, Vector3i(x0 + 2, 0, 4), [Color(1.0, 0.45, 0.6), Color(1.0, 0.8, 0.3), Color(0.75, 0.5, 1.0)][k])
	_cheminee(b, 5, 7, 2, 2, Color(0.7, 0.4, 0.35), rng)
	b.drapeau = Metiers._p(b, 1, 6, 2)
