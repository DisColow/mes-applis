class_name Cave
extends RefCounted
## Les maisons du hameau, faites avec ce qui traînait dans la cave : une théière, une boîte d'allumettes, une boîte à œufs…
## Mêmes blocs et mêmes outils que Maisons et Metiers (leurs fiches sont dans Metiers). Une fonction par modèle, façade vers +z.

const T := Batiment.T
const SUCRE := Color(1.0, 0.95, 0.84)
const LAITON := Color(0.98, 0.76, 0.32)


## Les cases qui tiennent un décor.
static func _cases(b: Batiment, garde: Callable) -> Array:
	return b.cases.filter(garde)


## Une fenêtre ronde, comme un bouton de culotte.
static func _hublot(b: Batiment, ou: Vector3, cap: float, r: float, bord: Color) -> void:
	var f := Formes.new().lisse().cylindre(r * 1.3, r * 1.3, 0.24, Vector3.ZERO, bord, Vector3(PI / 2, 0, 0), 14).cylindre(r, r, 0.34, Vector3.ZERO, Color(1.0, 0.87, 0.45), Vector3(PI / 2, 0, 0), 14).lisse(false)
	f.boite(Vector3(0.09, r * 2.0, 0.38), Vector3.ZERO, bord).boite(Vector3(r * 2.0, 0.09, 0.38), Vector3.ZERO, bord)
	var tenu := _cases(b, func(c: Vector3i) -> bool: return Vector3(c.x - ou.x, c.y + 0.5 - ou.y, c.z - ou.z).length() < 1.5)
	Metiers._accroche(b, f, ou, tenu, bord, r).basis = Basis(Vector3.UP, cap)


static func _tube(f: Formes, points: Array[Vector3], r0: float, r1: float, coul: Color) -> void:
	for k in points.size() - 1:
		var d := points[k + 1] - points[k]
		var m := CylinderMesh.new()
		m.bottom_radius = lerpf(r0, r1, float(k) / (points.size() - 1))
		m.top_radius = lerpf(r0, r1, float(k + 1) / (points.size() - 1))
		m.height = d.length() * 1.08
		m.radial_segments = 10
		m.rings = 0
		f.ajoute(m, Transform3D(Basis(Quaternion(Vector3.UP, d.normalized())), (points[k] + points[k + 1]) * 0.5), coul, 0.0)


## Une théière ventrue. Ça fume par le bec.
static func theiere(b: Batiment, rng: RandomNumberGenerator) -> void:
	var bleu := Color(0.2, 0.68, 0.68)
	b.taille = Vector3i(7, 5, 7)
	b.portee = 5
	b.mur = bleu
	for y in 4:
		Metiers._anneau(b, 3, 3, y, [2.35, 2.75, 2.75, 2.2][y], [0.3, 0.1, -0.15, -0.5][y], 0.55, Batiment.Mat.BOIS, bleu if y != 1 else SUCRE, rng)
	for x in range(1, 6):
		for z in range(1, 6):
			if Vector2(x - 3, z - 3).length() < 2.3:  # Rentrés sous le couvercle.
				Metiers._bloc(b, x, 4, z, Batiment.Mat.BOIS, bleu.darkened(0.1), rng, Transform3D(Basis.from_scale(Vector3(0.75, 0.4, 0.75)), Vector3((3 - x) * 0.25, -0.3, (3 - z) * 0.25) * T))
	var haut := _cases(b, func(c: Vector3i) -> bool: return c.y == 4)
	var f := Formes.new().lisse().cylindre(2.5 * T, 2.2 * T, 0.35, Vector3(0, 0.1, 0), LAITON, Vector3.ZERO, 18).boule(Vector3(2.15 * T, 1.7, 2.15 * T), Vector3(0, 0.25, 0), bleu, 18, 8).boule(Vector3.ONE * 0.62, Vector3(0, 2.3, 0), LAITON, 12, 7)
	Metiers._accroche(b, f, Vector3(3, 4.4, 3), haut, bleu, 2.2)
	var flanc := func(s: float) -> Array: return _cases(b, func(c: Vector3i) -> bool: return (c.x - 3) * s > 1.6 and absi(c.z - 3) < 2 and c.y in [1, 2])
	var bec := Formes.new().lisse()
	_tube(bec, [Vector3(-0.4, -0.7, 0), Vector3(1.0, -0.2, 0), Vector3(1.7, 0.9, 0), Vector3(2.0, 2.1, 0), Vector3(2.7, 2.8, 0)], 0.95, 0.42, bleu)
	bec.cylindre(0.52, 0.52, 0.22, Vector3(2.75, 2.85, 0), LAITON, Vector3(0, 0, -0.8), 10)
	var d := Metiers._accroche(b, bec, Vector3(5.9, 1.9, 3), flanc.call(1.0), bleu, 1.6)
	var fume := Metiers._nuage(0.7)
	fume.amount = 6
	fume.position = Vector3(2.9, 3.3, 0)
	fume.visibility_range_end = 90.0
	d.add_child(fume)
	var anse := Formes.new().lisse()
	var pts: Array[Vector3] = []
	for k in 9:
		var a := PI * (0.5 + k / 8.0)
		pts.append(Vector3(cos(a) * 2.0, sin(a) * 1.75, 0))
	_tube(anse, pts, 0.36, 0.36, LAITON)
	Metiers._accroche(b, anse, Vector3(0.2, 2.0, 3), flanc.call(-1.0), LAITON, 1.5)
	Maisons._porte(b, Vector3(3, 0, 5.75), _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and absi(c.x - 3) < 2 and c.y < 2), Color(0.88, 0.36, 0.3), true, 1.5, 2.3)
	for a: float in [0.95, -0.95, 2.4, -2.4]:
		_hublot(b, Vector3(3 + sin(a) * 3.05, 2.4, 3 + cos(a) * 3.05), a, 0.55, LAITON)
	b.drapeau = Metiers._p(b, 6.2, 0, 6.2)


## Une boîte d'allumettes dressée, tiroir entrouvert. Son dessus est plat : la passerelle s'y accroche.
static func allumettes(b: Batiment, rng: RandomNumberGenerator) -> void:
	var rouge := Color(0.9, 0.33, 0.26)
	var gratte := Color(0.46, 0.3, 0.32)
	b.taille = Vector3i(5, 5, 5)
	b.portee = 5
	b.mur = rouge
	Metiers._murs(b, 0, 4, 0, 4, 0, 4, [2, 4], Batiment.Mat.BOIS, rng, func(x: int, y: int, z: int) -> Color:
		if y == 4 and x in [1, 2, 3] and z in [1, 2, 3]:
			return SUCRE
		return gratte if x in [0, 4] and z in [1, 2, 3] and y < 4 else rouge)
	for z: int in [0, 4]:
		for x: int in [1, 3]:
			Metiers._vitre(b, x, 1, z, Metiers.SUD if z else Metiers.NORD)
	for x: int in [0, 4]:
		Metiers._vitre(b, x, 3, 2, Metiers.EST if x else Metiers.OUEST)
	var devant := _cases(b, func(c: Vector3i) -> bool: return c.z == 4 and c.y in [2, 3, 4])
	var f := Formes.new().boite(Vector3(6.6, 3.6, 0.2), Vector3(0, 0, 0.1), SUCRE).lisse().cylindre(1.35, 1.35, 0.12, Vector3(0, 0.35, 0.22), Color(1.0, 0.78, 0.26), Vector3(PI / 2, 0, 0), 18)
	f.boule(Vector3(0.42, 0.75, 0.16), Vector3(0, 0.45, 0.3), rouge, 10, 7).boule(Vector3(0.22, 0.42, 0.16), Vector3(0, 0.3, 0.4), Color(1.0, 0.9, 0.5), 9, 6).lisse(false)
	var d := Metiers._accroche(b, f, Vector3(2, 3.55, 4.5), devant, SUCRE, 1.8)
	Metiers._mot(d, "ALLUMETTES", 0.8, Vector3(0, -1.35, 0.24), rouge, 5.8, "LilitaOne")
	Maisons._porte(b, Vector3(2, 0, 4.5), [Vector3i(2, 0, 4), Vector3i(2, 1, 4)], Color(0.24, 0.52, 0.56))
	for k in 3:  # Trois allumettes appuyées contre le mur du fond.
		var a := Formes.new()
		var pente := 0.12 + 0.07 * k
		a.boite(Vector3(0.34, 7.6, 0.34), Vector3(0, 3.8, 0), Color(1.0, 0.86, 0.6), Vector3(0, 0, pente)).lisse().boule(Vector3(0.36, 0.52, 0.36), Vector3(-sin(pente) * 7.7, 3.8 + cos(pente) * 4.0, 0), [rouge, Color(0.35, 0.25, 0.28), rouge][k], 9, 6)
		Metiers._accroche(b, a, Vector3(5.7 + 0.5 * k, 0, 3.4 - 0.9 * k), [Vector3i(4, 3, 3 - k), Vector3i(4, 2, 3 - k)], Color(1.0, 0.86, 0.6), 1.2)
	b.drapeau = Metiers._p(b, 3.6, 5, 0.4)


## Une boîte à œufs entrouverte, avec ses six œufs en guise de toit.
static func oeufs(b: Batiment, rng: RandomNumberGenerator) -> void:
	var pulpe := Color(0.82, 0.7, 0.56)
	b.taille = Vector3i(7, 3, 5)
	b.portee = 5
	b.mur = pulpe
	Metiers._murs(b, 0, 6, 0, 2, 0, 4, [2], Batiment.Mat.BOIS, rng, func(x: int, y: int, _z: int) -> Color: return pulpe.darkened(0.14 if x % 2 and y < 2 else 0.0))
	for x: int in [1, 5]:
		Metiers._vitre(b, x, 1, 4, Metiers.SUD)
		Metiers._vitre(b, x, 1, 0, Metiers.NORD)
	for x: int in [0, 6]:
		Metiers._vitre(b, x, 1, 2, Metiers.EST if x else Metiers.OUEST)
	Maisons._porte(b, Vector3(3, 0, 4.5), [Vector3i(3, 0, 4), Vector3i(3, 1, 4)], Color(0.95, 0.62, 0.24), true, 1.4, 2.2)
	for k in 6:
		var x := 1 + 2 * (k % 3)
		var z := 1.0 + 2.1 * (k / 3)
		var c: Color = [SUCRE, Color(0.95, 0.74, 0.55), SUCRE][(k + k / 3) % 3]
		var f := Formes.new().cylindre(1.75, 1.45, 0.7, Vector3(0, 0.25, 0), pulpe.darkened(0.08), Vector3.ZERO, 10).lisse().boule(Vector3(1.32, 1.75, 1.32), Vector3(0, 1.2, 0), c, 14, 9).lisse(false)
		if k == 1:  # Celui-là est habité.
			f.boite(Vector3(0.95, 0.95, 0.3), Vector3(0, 1.3, 1.2), Maisons.SOMBRE).boite(Vector3(0.75, 0.75, 0.34), Vector3(0, 1.3, 1.22), Color(1.0, 0.87, 0.45))
		var d := Metiers._accroche(b, f, Vector3(x, 3, z), _cases(b, func(q: Vector3i) -> bool: return q.y == 2 and absi(q.x - x) < 2 and absf(q.z - z) < 1.6), c, 1.5)
		if k == 4:
			d.rotation.z = 0.12
	# Le couvercle, resté ouvert derrière.
	var g := Formes.new().boite(Vector3(7 * T + 0.3, 3.4, 0.35), Vector3(0, 1.6, 0), pulpe.lightened(0.12), Vector3(-0.32, 0, 0))
	for k in 3:
		g.lisse().boule(Vector3(1.3, 1.1, 0.5), Vector3((k - 1) * 2 * T, 1.7, -0.2), pulpe, 10, 6).lisse(false)
	Metiers._accroche(b, g, Vector3(3, 3, -0.4), _cases(b, func(q: Vector3i) -> bool: return q.y == 2 and q.z == 0), pulpe, 1.8)
	b.drapeau = Metiers._p(b, 6.4, 3, 4.2)


## Une brique de lait, avec sa paille.
static func lait(b: Batiment, rng: RandomNumberGenerator) -> void:
	var bleu := Color(0.28, 0.56, 0.86)
	b.taille = Vector3i(5, 7, 5)
	b.portee = 4
	b.mur = SUCRE
	Metiers._murs(b, 0, 4, 0, 3, 0, 4, [2], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return bleu if y == 0 else SUCRE)
	Maisons._toit(b, 0, 4, 4, 0, 4, Batiment.Mat.BOIS, bleu, rng)
	for x: int in [0, 4]:
		for z: int in [1, 3]:
			Metiers._vitre(b, x, 1, z, Metiers.EST if x else Metiers.OUEST)
	for x: int in [1, 3]:
		Metiers._vitre(b, x, 1, 4, Metiers.SUD)
	var crete := Formes.new().boite(Vector3(0.22, 1.1, 5 * T + 0.1), Vector3(0, 0.5, 0), SUCRE)
	Metiers._accroche(b, crete, Vector3(2, 6.55, 2), _cases(b, func(c: Vector3i) -> bool: return c.y == 6), SUCRE, 1.2)
	var paille := Formes.new()
	for k in 8:
		paille.cylindre(0.24, 0.24, 0.5, Vector3(0, 0.25 + 0.5 * k, 0), Color(0.95, 0.35, 0.35) if k % 2 else SUCRE, Vector3.ZERO, 9)
	paille.cylindre(0.24, 0.24, 1.7, Vector3(0.62, 4.4, 0), Color(0.95, 0.35, 0.35), Vector3(0, 0, -1.1), 9)
	Metiers._accroche(b, paille, Vector3(3.3, 5.2, 1), [Vector3i(3, 5, 1), Vector3i(4, 4, 1), Vector3i(3, 5, 0)], Color(0.95, 0.35, 0.35), 1.0)
	var tenu := _cases(b, func(c: Vector3i) -> bool: return c.z == 4 and c.y in [2, 3])
	var f := Formes.new().lisse()  # Une grosse tache de vache, et le mot dedans.
	for t: Array in [[0, 0, 2.3, 1.15], [-1.5, 0.5, 1.2, 0.9], [1.6, -0.35, 1.2, 0.8]]:
		f.boule(Vector3(t[2], t[3], 0.14), Vector3(t[0], t[1], 0), bleu, 14, 7)
	var d := Metiers._accroche(b, f, Vector3(2, 3.0, 4.5), tenu, bleu, 1.4)
	Metiers._mot(d, "LAIT", 1.35, Vector3(0, 0, 0.18), Color.WHITE, 5.0, "LilitaOne")
	Maisons._porte(b, Vector3(2, 0, 4.5), [Vector3i(2, 0, 4), Vector3i(2, 1, 4)], Color(0.95, 0.72, 0.3))
	b.drapeau = Metiers._p(b, 4.9, 0, 4.9)


## Une petite maison coiffée d'un livre ouvert, posé à plat ventre.
static func livre(b: Batiment, rng: RandomNumberGenerator) -> void:
	var cuir := Color(0.72, 0.3, 0.36)
	var mur := Color(0.98, 0.8, 0.52)
	b.taille = Vector3i(5, 5, 5)
	b.portee = 4
	b.mur = mur
	Metiers._murs(b, 0, 4, 0, 1, 0, 4, [], Batiment.Mat.BOIS, rng, func(_x: int, y: int, _z: int) -> Color: return Maisons.PIERRE if y == 0 else mur)
	Maisons._toit(b, 0, 4, 2, 0, 4, Batiment.Mat.BOIS, SUCRE, rng)
	for s: float in [-1.0, 1.0]:  # La couverture, et la tranche des pages dessous.
		var f := Formes.new().boite(Vector3(6.9, 0.26, 5 * T + 1.7), Vector3(-2.35 * s, -2.05, 0), cuir, Vector3(0, 0, PI / 4 * s))
		f.boite(Vector3(6.4, 0.34, 5 * T + 1.3), Vector3(-2.35 * s + 0.2 * s, -2.27, 0), Color(1.0, 0.96, 0.86), Vector3(0, 0, PI / 4 * s))
		for z: float in [-3.4, 3.4]:
			f.boite(Vector3(5.6, 0.3, 0.22), Vector3(-2.4 * s, -2.0, z), LAITON, Vector3(0, 0, PI / 4 * s))
		Metiers._accroche(b, f, Vector3(2 + 0.12 * -s, 5.2, 2), _cases(b, func(c: Vector3i) -> bool: return c.y > 1 and (c.x - 2) * -s >= 0), cuir, 1.8)
	var dos := Formes.new().lisse().cylindre(0.42, 0.42, 5 * T + 1.7, Vector3.ZERO, cuir.darkened(0.12), Vector3(PI / 2, 0, 0), 12).lisse(false)
	for z: float in [-2.8, -0.9, 0.9, 2.8]:
		dos.cylindre(0.47, 0.47, 0.2, Vector3(0, 0, z), LAITON, Vector3(PI / 2, 0, 0), 12)
	Metiers._accroche(b, dos, Vector3(2, 5.15, 2), _cases(b, func(c: Vector3i) -> bool: return c.y == 4), cuir, 1.3)
	for z: int in [0, 4]:
		Metiers._vitre(b, 2, 3, z, Metiers.SUD if z else Metiers.NORD, Color(1.0, 0.86, 0.4), 0.8, 0.8)
		for x: int in [0, 4]:
			if z:
				Metiers._vitre(b, x, 1, z, Metiers.SUD)
				Maisons._fleurs(b, x, 0.98, 4.5, Vector3i(x, 1, 4), Color(1.0, 0.5, 0.6))
	for x: int in [0, 4]:
		Metiers._vitre(b, x, 1, 2, Metiers.EST if x else Metiers.OUEST)
	var page := Formes.new().boite(Vector3(0.75, 3.4, 0.06), Vector3(0, -1.5, 0), Color(0.93, 0.28, 0.3)).boite(Vector3(0.5, 0.5, 0.07), Vector3(0, -3.2, 0), Color(0.93, 0.28, 0.3), Vector3(0, 0, PI / 4))
	Metiers._accroche(b, page, Vector3(2.0, 5.0, 5.15), [Vector3i(2, 4, 4), Vector3i(2, 3, 4)], Color(0.93, 0.28, 0.3), 0.8).position.x += 1.0  # Le marque-page.
	Maisons._porte(b, Vector3(2, 0, 4.5), [Vector3i(2, 0, 4), Vector3i(2, 1, 4)], Color(0.24, 0.5, 0.46), true, 1.3, 2.1)
	b.set_meta("haut", 5.35 * T)  # Pour le chat.
	b.drapeau = Metiers._p(b, 5.4, 0, 5.0)


## Une vieille godasse, au fond du ravin. La porte est dans le talon.
static func chaussure(b: Batiment, rng: RandomNumberGenerator) -> void:
	var cuir := Color(0.82, 0.46, 0.24)
	var semelle := Color(0.32, 0.22, 0.24)
	b.taille = Vector3i(7, 5, 3)
	b.portee = 4
	b.mur = cuir
	Metiers._murs(b, 0, 2, 0, 3, 0, 2, [1, 3], Batiment.Mat.BOIS, rng, func(_x: int, _y: int, _z: int) -> Color: return cuir)
	Metiers._murs(b, 3, 6, 0, 1, 0, 2, [1], Batiment.Mat.BOIS, rng, func(x: int, _y: int, _z: int) -> Color: return cuir if x < 5 else cuir.lightened(0.12))
	var bas := _cases(b, func(c: Vector3i) -> bool: return c.y == 0)
	var f := Formes.new().boite(Vector3(7 * T + 0.5, 0.5, 3 * T + 0.6), Vector3(0, 0.2, 0), semelle).boite(Vector3(3 * T + 0.3, 0.55, 3 * T + 0.6), Vector3(-2 * T - 0.05, 0.4, 0), semelle)
	Metiers._accroche(b, f, Vector3(3, 0, 1), bas, semelle, 1.8)
	var bout := Formes.new().lisse().boule(Vector3(1.9, 1.75, 2.55), Vector3.ZERO, cuir.lightened(0.14), 14, 8)
	Metiers._accroche(b, bout, Vector3(5.9, 1.05, 1), _cases(b, func(c: Vector3i) -> bool: return c.x >= 5), cuir, 1.8)
	var pied := Formes.new().boite(Vector3(4.4, 0.55, 3.6), Vector3(0, 0, 0), cuir.lightened(0.25), Vector3(0, 0, -0.62))  # La languette et les lacets.
	for k in 3:
		var p := Vector3(-1.1 + 1.1 * k, 1.1 - 0.75 * k, 0)
		pied.boite(Vector3(0.24, 0.2, 4.2), p, SUCRE, Vector3(0, 0.3 if k % 2 else -0.3, 0))
	pied.lisse()
	for s: float in [-1.0, 1.0]:  # Un beau nœud.
		pied.boule(Vector3(0.3, 0.2, 0.75), Vector3(-1.5, 1.75, 0.8 * s), SUCRE, 9, 6)
	Metiers._accroche(b, pied, Vector3(3.4, 2.75, 1), _cases(b, func(c: Vector3i) -> bool: return c.x in [2, 3, 4] and c.y >= 1), cuir, 1.4)
	var col := Formes.new().boite(Vector3(3 * T + 0.5, 0.5, 3 * T + 0.5), Vector3.ZERO, SUCRE)
	Metiers._accroche(b, col, Vector3(1, 4.0, 1), _cases(b, func(c: Vector3i) -> bool: return c.y == 3), SUCRE, 1.5)
	Maisons._cheminee(b, 0, 4, 0, 1, Color(0.85, 0.42, 0.32), rng, 0.6)
	for z: int in [0, 2]:
		Metiers._vitre(b, 1, 2, z, Metiers.SUD if z else Metiers.NORD)
		Metiers._vitre(b, 4, 1, z, Metiers.SUD if z else Metiers.NORD, Metiers.VERRE, 0.8, 0.8)
	Maisons._porte(b, Vector3(1, 0, 2.55), [Vector3i(1, 0, 2), Vector3i(1, 1, 2)], Color(0.3, 0.6, 0.5), true, 1.3, 2.1)
	b.drapeau = Metiers._p(b, 1.9, 4.15, 1.9)


## Le moulin : une boîte à biscuits en fer, et quatre cartes à jouer qui tournent. On le voit de partout.
static func moulin_boite(b: Batiment, rng: RandomNumberGenerator) -> void:
	var fer := Color(0.93, 0.36, 0.32)
	b.taille = Vector3i(7, 9, 7)
	b.portee = 6
	b.mur = fer
	for y in 8:
		var c: Color = LAITON if y in [0, 7] else (SUCRE if y in [3, 4] else fer)
		Metiers._anneau(b, 3, 3, y, 2.85, 0.0, 0.5, Batiment.Mat.BRIQUE, c, rng)
	for y: int in [3, 7]:
		for x in 7:
			for z in 7:
				if Vector2(x - 3, z - 3).length() < 2.5 and not b.blocs.has(Vector3i(x, y, z)):
					Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, Maisons.BOIS, rng)
	var haut := _cases(b, func(c: Vector3i) -> bool: return c.y == 7)
	var f := Formes.new().lisse().cylindre(3.5 * T, 3.5 * T, 1.0, Vector3(0, 0.35, 0), fer.lightened(0.1), Vector3.ZERO, 22).cylindre(3.4 * T, 2.3 * T, 1.5, Vector3(0, 1.6, 0), fer, Vector3.ZERO, 22)
	f.cylindre(2.3 * T, 0.5, 1.2, Vector3(0, 2.9, 0), LAITON, Vector3.ZERO, 22).boule(Vector3.ONE * 0.85, Vector3(0, 4.0, 0), LAITON, 12, 8)
	Metiers._accroche(b, f, Vector3(3, 8.0, 3), haut, fer, 2.8)
	# L'étiquette, tournée vers l'entrée du hameau. Sous les ailes.
	var devant := _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and c.y in [2, 3, 4])
	var mot := Formes.new().lisse().boule(Vector3(3.2, 1.35, 0.28), Vector3.ZERO, SUCRE, 20, 8).boule(Vector3(2.95, 1.15, 0.36), Vector3.ZERO, Color(0.24, 0.5, 0.56), 20, 8)
	var d := Metiers._accroche(b, mot, Vector3(3, 3.95, 6.35), devant, SUCRE, 1.6)
	Metiers._mot(d, "BISCUITS", 1.15, Vector3(0, 0, 0.42), SUCRE, 4.9, "LilitaOne")
	Maisons._porte(b, Vector3(3, 0, 6.3), _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and absi(c.x - 3) < 2 and c.y < 2), Color(0.3, 0.6, 0.55), true, 1.8, 2.7)
	for a: float in [PI * 0.4, -PI * 0.4, PI * 0.75, -PI * 0.75, PI]:
		_hublot(b, Vector3(3 + sin(a) * 3.25, 5.6, 3 + cos(a) * 3.25), a, 0.65, LAITON)
		_hublot(b, Vector3(3 + sin(a) * 3.25, 2.0, 3 + cos(a) * 3.25), a, 0.55, LAITON)
	var axe := Formes.new().lisse().cylindre(0.45, 0.45, 2.2, Vector3(0, 0, 0.3), Maisons.SOMBRE, Vector3(PI / 2, 0, 0), 10).boule(Vector3.ONE * 0.75, Vector3(0, 0, 1.75), LAITON, 12, 8)
	var tenu := _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and c.y in [6, 7])
	var moyeu := Metiers._accroche(b, axe, Vector3(3, 7.3, 6.3), tenu, Maisons.SOMBRE, 4.0)
	moyeu.visibility_range_end = 420.0
	var ailes := Formes.new()
	for k in 4:
		var q := Basis(Vector3.BACK, k * PI / 2)
		var tour := Vector3(0, 0, k * PI / 2)
		ailes.boite(Vector3(0.34, 9.4, 0.24), q * Vector3(0, 4.7, 0), Color(0.95, 0.72, 0.42), tour)
		_carte(ailes, q, tour, k)
	var n := ailes.noeud()
	n.position.z = 1.45
	n.rotation.z = 0.4
	moyeu.add_child(n)
	moyeu.tourne = n
	b.drapeau = Metiers._p(b, 6.3, 0, 6.3)


## Une carte à jouer au bout d'une aile : cœur, trèfle, carreau, pique.
static func _carte(f: Formes, q: Basis, tour: Vector3, k: int) -> void:
	var c := Vector3(0.95, 6.1, 0.05)
	f.boite(Vector3(4.3, 6.2, 0.1), q * c, Color(0.75, 0.22, 0.26) if k % 2 == 0 else Color(0.22, 0.2, 0.32), tour)
	f.boite(Vector3(4.05, 5.95, 0.16), q * c, Color(1.0, 0.98, 0.93), tour)
	var coul := Color(0.92, 0.2, 0.22) if k % 2 == 0 else Color(0.18, 0.15, 0.26)
	for s: Array in [[Vector3.ZERO, 1.0, 1.0], [Vector3(-1.5, 2.3, 0), 0.38, 1.0], [Vector3(1.5, -2.3, 0), 0.38, -1.0]]:
		for z: float in [0.09, -0.09]:
			var m: Vector3 = c + s[0] + Vector3(0, 0, z)
			var g: float = s[1]
			var v: float = s[2]
			f.lisse()
			match k:
				0, 3:  # Un cœur ; à l'envers et sur un pied, c'est un pique.
					var w := v if k == 0 else -v
					for x: float in [-1.0, 1.0]:
						f.boule(Vector3(0.62, 0.62, 0.05) * g, q * (m + Vector3(0.45 * x, 0.4 * w, 0) * g), coul, 12, 5)
					f.lisse(false).boite(Vector3(1.2, 1.2, 0.08) * g, q * (m + Vector3(0, -0.05 * w, 0) * g), coul, tour + Vector3(0, 0, PI / 4))
				1:
					for p: Vector3 in [Vector3(0, 0.6, 0), Vector3(-0.58, -0.25, 0), Vector3(0.58, -0.25, 0)]:
						f.boule(Vector3(0.55, 0.55, 0.05) * g, q * (m + Vector3(p.x, p.y * v, 0) * g), coul, 12, 5)
				2:
					f.lisse(false).boite(Vector3(1.45, 1.45, 0.08) * g, q * m, coul, tour + Vector3(0, 0, PI / 4))
			f.lisse(false)
			if k in [1, 3]:
				f.boite(Vector3(0.3, 1.1, 0.08) * g, q * (m + Vector3(0, -0.75 * v, 0) * g), coul, tour)


## Le silo de Velours : une boîte de conserve, étiquette comprise, le couvercle à moitié ouvert.
static func silo_boite(b: Batiment, rng: RandomNumberGenerator) -> void:
	var fer := Color(0.76, 0.8, 0.88)
	var vert := Color(0.3, 0.6, 0.38)
	b.taille = Vector3i(7, 8, 7)
	b.portee = 6
	b.mur = fer
	for y in 8:
		Metiers._anneau(b, 3, 3, y, 2.7 if y in [0, 7] else 2.6, 0.0, 0.5, Batiment.Mat.BRIQUE, fer if y in [0, 1, 6, 7] else vert, rng)
	var haut := _cases(b, func(c: Vector3i) -> bool: return c.y == 7)
	var f := Formes.new().lisse().cylindre(3.1 * T, 3.1 * T, 0.3, Vector3(0, 0.2, 0), fer.darkened(0.12), Vector3.ZERO, 22)
	for k in 26:  # Il déborde un peu.
		var a := k * 2.4
		var r := 0.95 * sqrt(k)
		f.boule(Vector3(0.75, 0.6, 0.75), Vector3(cos(a) * r, 0.55 + 0.25 * (k % 3) - 0.02 * k, sin(a) * r), Color(1.0, 0.82, 0.24) if k % 4 else Color(1.0, 0.9, 0.5), 7, 5)
	f.cylindre(3.0 * T, 3.0 * T, 0.2, Vector3(0, 3.6, -4.4), fer.lightened(0.12), Vector3(1.05, 0, 0), 22).cylindre(2.3 * T, 2.3 * T, 0.26, Vector3(0, 3.6, -4.4), fer, Vector3(1.05, 0, 0), 22)
	Metiers._accroche(b, f, Vector3(3, 8.0, 3), haut, fer, 2.8)
	var devant := _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and c.y in [2, 3, 4, 5])
	var mot := Formes.new().lisse().boule(Vector3(2.9, 2.0, 0.3), Vector3.ZERO, SUCRE, 20, 8).boule(Vector3(0.55, 1.25, 0.3), Vector3(0, 0.45, 0.3), Color(1.0, 0.82, 0.24), 12, 8)
	for s: float in [-1.0, 1.0]:
		mot.boule(Vector3(0.3, 1.05, 0.2), Vector3(0.6 * s, 0.1, 0.35), vert.lightened(0.15), 9, 7)
	var d := Metiers._accroche(b, mot, Vector3(3, 4.2, 5.95), devant, SUCRE, 1.8)
	Metiers._mot(d, "MAÏS DOUX", 0.75, Vector3(0, -1.2, 0.36), Color(0.75, 0.25, 0.24), 3.6, "LilitaOne")
	Maisons._porte(b, Vector3(3, 0, 5.95), _cases(b, func(c: Vector3i) -> bool: return c.z >= 5 and absi(c.x - 3) < 2 and c.y < 2), Color(0.75, 0.25, 0.24), true, 1.6, 2.4)
	b.drapeau = Metiers._p(b, 6.3, 0, 6.3)
