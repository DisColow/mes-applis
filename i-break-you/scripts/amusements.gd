class_name Amusements
extends RefCounted
## Les attractions à casser : faites de blocs comme les autres bâtiments, mais ce qui arrive quand elles cèdent est le
## vrai spectacle (voir Surprise). Façade vers +z ; les choses partent vers le fond, à l'opposé de qui les frappe.

const T := Batiment.T
const ROSE := Color(1.0, 0.45, 0.68)
const RAMPE := 7.0  ## Longueur de la pente du bowling, en mètres.
const DOMINOS := [[3, 3], [3, 4], [3, 5], [4, 6], [4, 7], [5, 8], [5, 10]]  ## Largeur et hauteur de chacun, en blocs.
const RANGS := [0, 2, 4, 7, 10, 13, 17]  ## Leur place, en blocs, depuis la façade.
const R_ROUE := 7.2


static func _mince(x: float, y: float, z: float, ou := Vector3.ZERO) -> Transform3D:
	return Transform3D(Basis.from_scale(Vector3(x, y, z)), ou * T)


## Une cuve sur quatre pattes : qu'elle tombe ou qu'elle se perce, tout ce qui l'entoure est emporté.
static func chateau_eau(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 10, 7)
	b.portee = 7
	var bois := Color(0.55, 0.34, 0.22)
	var cuve := Color(0.3, 0.62, 0.9)
	b.mur = cuve
	for x: int in [1, 5]:
		for z: int in [1, 5]:
			for y in 5:
				Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, bois, rng, _mince(0.42, 1, 0.42))
	for x in 7:
		for z in 7:
			if Vector2(x - 3, z - 3).length() < 3.3:
				Metiers._bloc(b, x, 5, z, Batiment.Mat.BOIS, bois.lightened(0.15), rng, _mince(1, 0.3, 1, Vector3(0, 0.35, 0)))
	for y in range(6, 9):
		Metiers._anneau(b, 3, 3, y, 2.5, 0.0, 0.5, Batiment.Mat.BOIS, cuve if y != 7 else cuve.lightened(0.35), rng)
	for x in range(1, 6):  # L'eau, que l'on voit quand un bloc saute.
		for z in range(1, 6):
			if not b.blocs.has(Vector3i(x, 8, z)):
				Metiers._bloc(b, x, 8, z, Batiment.Mat.BOIS, Vague.EAU, rng)
	var f := Formes.new().cylindre(3.05 * T, 0.25, 2.6, Vector3(0, 1.3, 0), Metiers.ROUGE, Vector3.ZERO, 14).boule(Vector3.ONE * 0.4, Vector3(0, 2.7, 0), Metiers.OR, 8, 5)
	Metiers._accroche(b, f, Vector3(3, 9, 3), b.cases.filter(func(c: Vector3i) -> bool: return c.y == 8), Metiers.ROUGE, 2.0)
	for q in 4:  # Les croix entre les pattes.
		var croix := Formes.new()
		for y in 2:
			Metiers._barre(croix, Vector3(-2.0 * T, (0.3 + 2.4 * y) * T, 0), Vector3(2.0 * T, (2.5 + 2.4 * y) * T, 0), 0.16)
			Metiers._barre(croix, Vector3(2.0 * T, (0.3 + 2.4 * y) * T, 0), Vector3(-2.0 * T, (2.5 + 2.4 * y) * T, 0), 0.16)
		var ou: Vector3 = [Vector3(3, 0, 5), Vector3(5, 0, 3), Vector3(3, 0, 1), Vector3(1, 0, 3)][q]
		var pieds := []
		for y in 5:
			for c: int in [1, 5]:
				pieds.append(Vector3i(c, y, int(ou.z)) if q % 2 == 0 else Vector3i(int(ou.x), y, c))
		Metiers._accroche(b, croix, ou, pieds, Metiers.FER, 1.2, q)
	var goutte := Formes.new().lisse().boule(Vector3(0.95, 0.95, 0.3), Vector3.ZERO, Color.WHITE, 10, 6).cylindre(0.85, 0.02, 1.5, Vector3(0, 1.05, 0), Color.WHITE, Vector3.ZERO, 10).lisse(false)
	goutte.lisse().boule(Vector3(0.7, 0.7, 0.36), Vector3(0, 0, 0.02), Vague.EAU, 10, 6).boule(Vector3(0.16, 0.24, 0.3), Vector3(-0.32, 0.12, 0.2), Color.WHITE, 6, 4)
	Metiers._accroche(b, goutte, Vector3(3, 7.3, 5.85), b.cases.filter(func(c: Vector3i) -> bool: return c.y == 7 and c.z >= 5), Color.WHITE, 1.0)


## Un domino de la rangée. Chacun est un bâtiment à lui tout seul, pour tomber d'un bloc.
static func domino(b: Batiment, rng: RandomNumberGenerator, k: int) -> void:
	var l: int = DOMINOS[k][0]
	var h: int = DOMINOS[k][1]
	b.taille = Vector3i(l, h, 1)
	var c := Color.from_hsv(0.13 * k, 0.72, 0.98)
	b.mur = c
	for x in l:
		for y in h:
			Metiers._bloc(b, x, y, 0, Batiment.Mat.BOIS, c, rng, _mince(1, 1, 0.62))
	var r := minf(0.17 * l * T * 0.62, 0.12 * h * T * 0.7)
	for cote: int in [Metiers.SUD, Metiers.NORD]:
		var f := Formes.new().boite(Vector3(l * T * 0.84, 0.14, 0.1), Vector3.ZERO, Color.WHITE)
		f.lisse()
		for moitie: float in [-1.0, 1.0]:
			var n := 1 + (k + (2 if moitie > 0.0 else 0)) % 6
			for p: Vector2 in _points(n):
				f.cylindre(r, r, 0.12, Vector3(p.x * l * T * 0.27, moitie * h * T * 0.25 + p.y * h * T * 0.15, 0), Color.WHITE, Vector3(PI / 2, 0, 0), 8)
		Metiers._accroche(b, f, Vector3((l - 1) * 0.5, h * 0.5, 0.31 if cote == Metiers.SUD else -0.31), b.cases, Color.WHITE, 1.0, cote)


static func _points(n: int) -> Array[Vector2]:
	var p: Array[Vector2] = []
	if n % 2:
		p.append(Vector2.ZERO)
	if n > 1:
		p.append_array([Vector2(-1, 1), Vector2(1, -1)] as Array[Vector2])
	if n > 3:
		p.append_array([Vector2(1, 1), Vector2(-1, -1)] as Array[Vector2])
	if n > 5:
		p.append_array([Vector2(-1, 0), Vector2(1, 0)] as Array[Vector2])
	return p


## Le lanceur : une boule énorme en haut d'une pente, retenue par une cale.
static func lanceur(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(3, 3, 3)
	b.mur = Metiers.JAUNE
	for x in 3:
		for z in 3:
			for y in 2:
				Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, Metiers.JAUNE if (x + y + z) % 2 else Metiers.ROUGE, rng)
	for x in 3:
		Metiers._bloc(b, x, 2, 0, Batiment.Mat.BOIS, Metiers.BLANC, rng, _mince(1, 0.3, 0.3, Vector3(0, -0.35, -0.3)))
	var f := Formes.new()  # La pente, puis la piste, avec ses flèches et ses gouttières.
	var bas := 0.06
	var haut := 2.0 * T
	var g := 1.5 * T
	var clair := Color(0.93, 0.72, 0.42)
	var u := Vector3(-g, haut, 0)
	var v := Vector3(g, haut, 0)
	var w := Vector3(g, bas, -RAMPE)
	var y_ := Vector3(-g, bas, -RAMPE)
	f.triangle(y_, w, u, clair)
	f.triangle(w, v, u, clair)
	f.triangle(u, Vector3(-g, 0, 0), y_, clair.darkened(0.25))
	f.triangle(v, w, Vector3(g, 0, 0), clair.darkened(0.25))
	for k in 3:
		var z := -1.6 - 1.7 * k
		var a := atan2(haut - bas, RAMPE)
		for c: float in [-1.0, 1.0]:
			f.boite(Vector3(1.1, 0.08, 0.3), Vector3(0.36 * c, haut * (1.0 + z / RAMPE) + 0.06, z), Metiers.ROUGE, Vector3(-a, 0.7 * c, 0))
	Metiers._accroche(b, f, Vector3(1, 0, -0.5), Metiers._rangee(0, 2, 0, 0) + Metiers._rangee(0, 2, 1, 0), clair, 2.0)


## Le fond de la piste, qui attend la boule.
static func fronton(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 6, 1)
	b.portee = 4
	b.mur = Metiers.BLEU
	for x in 7:
		for y in 6:
			if y == 5 and x in [0, 6]:
				continue
			var bord := x in [0, 6] or y >= 4
			Metiers._bloc(b, x, y, 0, Batiment.Mat.BOIS, Metiers.ROUGE if bord else Color(0.25, 0.2, 0.42), rng)
	Metiers._enseigne(b, "BOWLING", 8.6, 1.9, Vector3(3, 5.0, 0.5), Metiers._rangee(1, 5, 4, 0), Metiers.JAUNE, Metiers.ENCRE)
	var f := Formes.new()
	var bois := Color(0.95, 0.77, 0.5)
	var loin := 15.4  # De la fin de la pente au fronton.
	f.boite(Vector3(6.6, 0.1, loin), Vector3(0, 0.05, loin * 0.5), bois)
	for c: float in [-1.0, 1.0]:
		f.boite(Vector3(0.5, 0.36, loin), Vector3(3.55 * c, 0.18, loin * 0.5), Color(0.25, 0.2, 0.42))
	for k in 5:
		f.boite(Vector3(0.05, 0.13, loin), Vector3(-2.2 + 1.1 * k, 0.05, loin * 0.5), bois.darkened(0.2))
	Metiers._accroche(b, f, Vector3(3, 0, 0.5), Metiers._rangee(0, 6, 0, 0), bois, 2.4)


static func boule() -> Roulant:
	var r := Roulant.new()
	r.rayon = 1.9
	r.coul = Color(0.42, 0.2, 0.72)
	var f := Formes.new().lisse().boule(Vector3.ONE * r.rayon, Vector3.ZERO, r.coul, 12, 7)
	for k in 5:  # Des étoiles, pour voir qu'elle tourne.
		var a := Vector3.UP.rotated(Vector3.RIGHT, 0.9 + k * 1.1).rotated(Vector3.UP, k * 2.1)
		f.boule(Vector3.ONE * 0.55, a * (r.rayon - 0.42), ROSE, 7, 4)
	for a: Vector2 in [Vector2(-0.3, 0.75), Vector2(0.3, 0.75), Vector2(0, 0.3)]:
		f.boule(Vector3.ONE * 0.24, Vector3(a.x, a.y, 1.0).normalized() * (r.rayon - 0.07), Metiers.ENCRE, 7, 4)
	r.corps = f.noeud()
	r.add_child(r.corps)
	r.position = Vector3(0, 2 * T + r.rayon, 0)
	return r


## Une quille géante, à la taille du héros et demie.
static func quille(f: Formes) -> void:
	f.lisse()
	var profil := [[0.0, 0.34], [0.5, 0.55], [1.1, 0.62], [1.7, 0.42], [2.1, 0.27], [2.45, 0.32], [2.75, 0.3]]
	for k in profil.size() - 1:
		var y0: float = profil[k][0]
		var y1: float = profil[k + 1][0]
		f.cylindre(profil[k][1], profil[k + 1][1], y1 - y0, Vector3(0, (y0 + y1) * 0.5, 0), Metiers.BLANC if k != 3 else Metiers.ROUGE, Vector3.ZERO, 8)
	f.boule(Vector3(0.31, 0.26, 0.31), Vector3(0, 2.76, 0), Metiers.BLANC, 8, 5)


## Les deux pieds en A d'une grande roue, et son axe. La roue, elle, est posée par Surprise.
static func roue(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(7, 6, 3)
	b.portee = 6
	var c := Color(0.96, 0.93, 0.88)
	b.mur = c
	for z: int in [0, 2]:
		for y in 5:
			for s: int in [-1, 1]:
				var x := 1 if y == 4 else 2
				var ou := Vector3((2.7 - 0.6 * y - x) * s, 0, 0)
				Metiers._bloc(b, 3 + x * s, y, z, Batiment.Mat.BOIS, c, rng, Transform3D(Basis(Vector3.BACK, 0.54 * s) * Basis.from_scale(Vector3(0.42, 1.2, 0.42)), ou * T))
				if y == 4:  # La traverse du A, qui relie les étages.
					Metiers._bloc(b, 3 + 2 * s, 4, z, Batiment.Mat.BOIS, Metiers.ROUGE, rng, _mince(0.9, 0.25, 0.3, Vector3(-1.3 * s, -0.6, 0)))
		Metiers._bloc(b, 3, 4, z, Batiment.Mat.BOIS, Metiers.ROUGE, rng, _mince(0.9, 0.25, 0.3, Vector3(0, -0.6, 0)))
		Metiers._bloc(b, 3, 5, z, Batiment.Mat.BOIS, Metiers.ROUGE, rng, _mince(0.7, 0.7, 0.6))
	Metiers._bloc(b, 3, 5, 1, Batiment.Mat.BOIS, Metiers.JAUNE, rng, _mince(0.4, 0.4, 1.4))
	Metiers._enseigne(b, "GRANDE ROUE", 5.6, 1.1, Vector3(3, 2.6, 2.4), [Vector3i(1, 2, 2), Vector3i(5, 2, 2), Vector3i(1, 3, 2), Vector3i(5, 3, 2)], Metiers.BLEU)


static func roue_seule() -> Roulant:
	var r := Roulant.new()
	r.rayon = R_ROUE
	r.mince = true
	r.coul = Metiers.ROUGE
	var f := Formes.new()
	for z: float in [-0.5, 0.5]:
		for k in 20:
			var a := k * TAU / 20
			f.boite(Vector3(0.3, TAU * 6.6 / 20 + 0.12, 0.22), Vector3(cos(a) * 6.6, sin(a) * 6.6, z), Metiers.ROUGE if k % 2 else Metiers.BLANC, Vector3(0, 0, a))
		for k in 10:
			var a := k * TAU / 10
			f.boite(Vector3(6.5, 0.16, 0.14), Vector3(cos(a) * 3.3, sin(a) * 3.3, z), Color(0.75, 0.8, 0.9), Vector3(0, 0, a))
	f.lisse().cylindre(0.95, 0.95, 1.5, Vector3.ZERO, Metiers.JAUNE, Vector3(PI / 2, 0, 0), 10).lisse(false)
	for k in 10:  # Les nacelles, entre les deux cercles.
		var a := k * TAU / 10
		var ou := Vector3(cos(a), sin(a), 0) * 6.35
		var c := Color.from_hsv(k * 0.1, 0.65, 1.0)
		f.lisse().cylindre(0.5, 0.82, 0.85, ou + Vector3(0, -0.35, 0), c, Vector3.ZERO, 7).cylindre(0.95, 0.1, 0.45, ou + Vector3(0, 0.72, 0), c.lightened(0.45), Vector3.ZERO, 7).lisse(false)
	r.corps = f.noeud()
	r.add_child(r.corps)
	r.position = Vector3(0, 5.5 * T, 0)
	return r


## Le distributeur : un socle rouge, et un globe plein de boules de gomme.
static func distributeur(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(5, 7, 5)
	b.portee = 6
	b.mur = Metiers.ROUGE
	for y in 3:
		Metiers._anneau(b, 2, 2, y, 1.75 - 0.12 * y, -0.12, 0.5, Batiment.Mat.BRIQUE, Metiers.ROUGE, rng)
	for x in 5:
		for z in 5:
			if Vector2(x - 2, z - 2).length() < 2.3:
				Metiers._bloc(b, x, 3, z, Batiment.Mat.BRIQUE, Metiers.JAUNE, rng, _mince(1, 0.5, 1, Vector3(0, -0.25, 0)))
	for y in range(4, 7):
		for c: Vector2i in [Vector2i(2, 2), Vector2i(1, 2), Vector2i(3, 2), Vector2i(2, 1), Vector2i(2, 3)]:
			Metiers._bloc(b, c.x, y, c.y, Batiment.Mat.BOIS, Color.from_hsv(rng.randf(), 0.7, 1.0), rng, _mince(0.7, 0.7, 0.7))
	var f := Formes.new()
	var r := 3.3
	f.lisse()
	for k in 84:  # Une spirale de boules, tout contre le verre.
		var y := 1.0 - 2.0 * (k + 0.5) / 84
		var a := k * 2.39996
		var q := sqrt(1.0 - y * y)
		f._lisse = false
		f.boule(Vector3.ONE * 0.56, Vector3(cos(a) * q, y, sin(a) * q) * (r - 0.6), Color.from_hsv(fposmod(k * 0.29 + k / 7 * 0.13, 1.0), 0.72, 1.0), 8, 5)
	var tient := b.cases.filter(func(c: Vector3i) -> bool: return c.y >= 4)
	var milieu := 5.05
	var globe := Metiers._accroche(b, f, Vector3(2, milieu, 2), tient, ROSE, 2.4)
	var verre := MeshInstance3D.new()
	var s := SphereMesh.new()
	s.radius = r
	s.height = r * 2.0
	s.radial_segments = 28
	s.rings = 14
	var m := StandardMaterial3D.new()
	m.albedo_color = Color(0.75, 0.93, 1.0, 0.2)
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	s.material = m
	verre.mesh = s
	verre.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	globe.add_child(verre)
	var chapeau := Formes.new().lisse().cylindre(2.1, 1.5, 0.7, Vector3(0, 0.1, 0), Metiers.ROUGE, Vector3.ZERO, 12).boule(Vector3(1.3, 0.55, 1.3), Vector3(0, 0.45, 0), Metiers.ROUGE, 10, 5).boule(Vector3.ONE * 0.42, Vector3(0, 1.2, 0), Metiers.JAUNE, 8, 5)
	Metiers._accroche(b, chapeau, Vector3(2, milieu + r / T - 0.1, 2), tient, Metiers.ROUGE, 1.3)
	var devant := b.cases.filter(func(c: Vector3i) -> bool: return c.y in [1, 2] and c.z == 4)
	var fente := Formes.new().boite(Vector3(1.9, 2.1, 0.3), Vector3.ZERO, Color(0.85, 0.88, 0.95)).lisse().cylindre(0.62, 0.62, 0.3, Vector3(0, 0.25, 0.2), Metiers.FER, Vector3(PI / 2, 0, 0), 10).lisse(false)
	fente.boite(Vector3(0.24, 1.0, 0.24), Vector3(0, 0.25, 0.42), Metiers.ENCRE, Vector3(0, 0, 0.5)).boite(Vector3(0.5, 0.1, 0.1), Vector3(0.5, 0.85, 0.18), Metiers.ENCRE)
	Metiers._accroche(b, fente, Vector3(2, 1.85, 4.05), devant, Metiers.FER, 0.8)
	var sortie := Formes.new()
	Metiers._arche(sortie, 1.3, 0.55, 0.3, Vector3.ZERO, Metiers.ENCRE)
	Metiers._accroche(b, sortie, Vector3(2, 0.15, 4.12), b.cases.filter(func(c: Vector3i) -> bool: return c.y == 0 and c.z == 4), Metiers.ENCRE, 0.5)


static func fusee(coul: Color) -> Formes:
	var f := Formes.new().boite(Vector3(0.07, 1.5, 0.07), Vector3(0.2, -0.5, 0), Color(0.75, 0.55, 0.35))
	return f.cylindre(0.2, 0.2, 0.85, Vector3.ZERO, coul, Vector3.ZERO, 7).cylindre(0.3, 0.0, 0.45, Vector3(0, 0.64, 0), Metiers.BLANC, Vector3.ZERO, 7).cylindre(0.21, 0.21, 0.16, Vector3(0, 0.05, 0), Metiers.JAUNE, Vector3.ZERO, 7)


## Un stand trop plein de fusées de fête.
static func artifices(b: Batiment, rng: RandomNumberGenerator) -> void:
	b.taille = Vector3i(6, 5, 4)
	b.portee = 4
	var violet := Color(0.45, 0.3, 0.72)
	b.mur = violet
	for x in 6:
		for z in 4:
			if x in [0, 5] or z in [0, 3]:
				Metiers._bloc(b, x, 0, z, Batiment.Mat.BOIS, violet if x % 2 else violet.lightened(0.18), rng)
			if x in [0, 5] and z in [0, 3]:
				for y in [1, 2]:
					Metiers._bloc(b, x, y, z, Batiment.Mat.BOIS, Metiers.BLANC, rng, _mince(0.3, 1, 0.3))
			Metiers._bloc(b, x, 3, z, Batiment.Mat.BOIS, Metiers.ROUGE if x % 2 else Metiers.JAUNE, rng, _mince(1.06, 0.3, 1.12, Vector3(0, -0.35 + 0.04 * (3 - z), 0)))
	for z in 4:
		for x in range(1, 5):
			if z == 0:
				Metiers._bloc(b, x, 1, 0, Batiment.Mat.BOIS, violet.darkened(0.2), rng, _mince(1, 1, 0.3, Vector3(0, 0, -0.3)))
	for k in 5:  # Le comptoir déborde.
		var f := Formes.new()
		f.boite(Vector3(1.2, 0.7, 1.0), Vector3(0, 0.35, 0), Color(0.8, 0.6, 0.38))
		for j in 5:
			f.tableau(fusee(Color.from_hsv(fposmod(0.17 * (k * 2 + j), 1.0), 0.75, 1.0)).tableaux(false), Transform3D(Basis(Vector3.BACK, 0.12 * (2 - j)), Vector3(-0.44 + 0.22 * j, 1.25 + 0.12 * (j % 2), 0.2 * (j % 3) - 0.2)))
		Metiers._accroche(b, f, Vector3(0.5 + k * 1.25, 1, 3), [Vector3i(mini(int(0.5 + k * 1.25), 5), 0, 3)], Metiers.JAUNE, 0.8)
	var grosse := Formes.new()
	grosse.tableau(fusee(Metiers.BLEU).tableaux(false), Transform3D(Basis(Vector3.BACK, 0.5) * Basis.from_scale(Vector3.ONE * 3.6), Vector3(0, 3.0, 0)))
	Metiers._accroche(b, grosse, Vector3(3.6, 3.2, 1.5), [Vector3i(3, 3, 1), Vector3i(3, 3, 2), Vector3i(2, 3, 1), Vector3i(2, 3, 2)], Metiers.BLEU, 1.6)
	Metiers._enseigne(b, "FEUX D'ARTIFICE", 7.4, 1.2, Vector3(2.5, 3.0, 3.62), Metiers._rangee(1, 4, 3, 3), Color(0.95, 0.3, 0.5))
	Metiers._enseigne(b, "NE PAS SECOUER", 3.4, 0.7, Vector3(2.5, 0.5, 3.5), Metiers._rangee(2, 3, 0, 3), Metiers.JAUNE, Metiers.ENCRE)
