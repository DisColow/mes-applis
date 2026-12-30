class_name Village
extends Node3D
## Le hameau du départ, en terrasses : le bas du village, un ravin sec, la place, puis le moulin tout en haut.
## Ici : son relief, ses chemins, ses ponts et sa vie. Ses maisons sont dans cave.gd, et leurs places dans Monde._construit.

const NORD := -76.0  ## Plus loin, le relief redevient celui de la grande rue.
const RAVIN := -30.5
const PLACE := Vector2(0, -46.5)
const HAUT_PLACE := 6.0
const MOULIN := Vector2(-27, -57)
const HAUT_MOULIN := 14.0
const SABLE := Color(0.97, 0.78, 0.5)
const RUE_BASSE: Array[Vector2] = [Vector2(0, 20), Vector2(0, 7), Vector2(2.6, -2), Vector2(2.4, -11), Vector2(-1.6, -18), Vector2(0, -24.7)]
const RUE_HAUTE: Array[Vector2] = [Vector2(0, -54), Vector2(2.4, -60), Vector2(0, -67)]
const ESCALIER: Array[Vector3] = [Vector3(-8, 6, -56.5), Vector3(-18.5, 14, -57)]  ## Des livres empilés, depuis la place.
const LACET: Array[Vector3] = [Vector3(-5, 6, -57.5), Vector3(-13, 8.2, -64.5), Vector3(-21, 10.8, -69), Vector3(-28, 14, -65)]  ## Le chemin en pente douce, pour la planche.
## Les maisons : [modèle, x, z]. Le rang compte : chats, caisses rouges et drapeaux s'en servent.
const MAISONS := [["theiere", -17.0, -9.5], ["allumettes", 17.0, -50.0], ["oeufs", -22.0, -22.0], ["lait", 24.0, -11.0], ["livre", -13.0, -46.0], ["chaussure", 16.0, -29.5]]
const BARAQUES: Array[Vector2] = [Vector2(13, -3.2), Vector2(12.5, -22), Vector2(27, -23), Vector2(12, -58.5)]
const VERGER := [[-50, -4], [-51, -13], [-49.5, -31], [-52, -22], [-33, 1], [-25, 2.5], [-27, -1.5], [31.5, 1], [33, -26.5], [40, -27], [47, -24.5], [52, -29], [37, -31], [44, -32.5], [27, -31.5], [52, -5], [48, 4], [-46, -46.5], [-50, -52], [-45, -60], [-51, -64], [24.5, -63], [51, -48], [51, -60]]  ## Des arbres en fleurs, en plus.
const FLEURS: Array[Color] = [Color(1.0, 0.83, 3.6), Color(1.0, 1.28, 4.4), Color(1.0, 0.72, 2.6)]  ## Trois roses.
const LINGE := [[Vector2(-9.5, -5.5), Vector2(-7.0, -12.5)], [Vector2(-18.0, -37.4), Vector2(-9.0, -37.4)], [Vector2(7.5, -13.0), Vector2(17.5, -14.5)]]

var monde: Monde
var _draps: Array[Dictionary] = []
var _poules: Array[Dictionary] = []
var _t := 0.0


# --- Le relief --------------------------------------------------------------------

## La hauteur du hameau. avant : le relief qu'il y aurait sans lui.
static func hauteur(x: float, z: float, avant: float) -> float:
	if z < NORD or z > 0.0 or absf(x) > 57.0:
		return avant
	var ax := absf(x)
	var sud := 4.2 * smoothstep(-9.0, -23.5, z) * smoothstep(31.0, 15.0, ax)
	var place := HAUT_PLACE * (1.0 - clampf((ax - 13.0) / 33.0, 0.0, 1.0))
	place = lerpf(place, avant, smoothstep(-64.0, NORD, z))
	var y := lerpf(sud, place, smoothstep(-26.0, -35.5, z))
	y = maxf(y, avant * smoothstep(26.0, 44.0, ax) * smoothstep(-2.0, -12.0, z)) if z < -2.0 else avant
	# Le ravin s'ouvre des deux côtés sur le bas : on y descend à pied, et on en remonte.
	var creux := 1.0 - clampf((absf(z - RAVIN - 0.8 * sin(x * 0.22)) - 2.0) / 4.2, 0.0, 1.0)
	y = lerpf(y, minf(y, lerpf(-1.8, y, smoothstep(16.0, 31.0, ax))), creux)
	var butte := 1.0 - clampf((Vector2(x, z).distance_to(MOULIN) - 7.5) / 6.0, 0.0, 1.0)
	y = maxf(y, lerpf(y, HAUT_MOULIN, butte))
	y = _pente(ESCALIER, 1.7, 1.8, x, z, y)
	return lerpf(_pente(LACET, 2.4, 3.0, x, z, y), avant, smoothstep(46.0, 52.0, ax))  # La rivière de la plaine garde son lit.


## Taille une montée dans le relief, le long de ces points.
static func _pente(points: Array[Vector3], demi: float, talus: float, x: float, z: float, y: float) -> float:
	var mieux := INF
	var haut := 0.0
	for k in points.size() - 1:
		var a := Vector2(points[k].x, points[k].z)
		var ab := Vector2(points[k + 1].x, points[k + 1].z) - a
		var t := clampf((Vector2(x, z) - a).dot(ab) / ab.length_squared(), 0.0, 1.0)
		var d := Vector2(x, z).distance_to(a + ab * t)
		if d < mieux:
			mieux = d
			haut = lerpf(points[k].y, points[k + 1].y, t)
	return lerpf(haut, y, clampf((mieux - demi) / talus, 0.0, 1.0))


## De l'herbe dorée sur le plat, de la terre ocre là où ça tombe à pic.
static func couleur(sol: Sol, x: float, z: float) -> Color:
	var c := Color(0.52, 0.82, 0.34).lerp(Color(0.78, 0.86, 0.36), smoothstep(-20.0, -50.0, z))
	c = c.lerp(Color(0.66, 0.83, 0.36), smoothstep(-62.0, NORD, z))
	var pente := Vector2(sol.hauteur_neuve(x + 1.0, z) - sol.hauteur_neuve(x - 1.0, z), sol.hauteur_neuve(x, z + 1.0) - sol.hauteur_neuve(x, z - 1.0)).length() * 0.5
	if pente < 0.75:
		return c
	return Color(0.93, 0.6, 0.36).lerp(Color(0.8, 0.44, 0.32), 0.5 + 0.5 * sin(sol.hauteur_neuve(x, z) * 1.6))  * Color(1, 1, 1, 0)


## Rien n'y pousse : les talus, le ravin, la butte, la place et les maisons.
static func pris(x: float, z: float) -> bool:
	if z < NORD:
		return false
	return Vector2(x, z).distance_to(MOULIN) < 15.5 or (absf(z - RAVIN) < 7.5 and absf(x) < 32.0) or Vector2(x, z).distance_to(PLACE) < 11.0 \
		or _pente(LACET, 3.0, 1.0, x, z, -1.0) > 0.0 \
		or MAISONS.any(func(m: Array) -> bool: return absf(x - m[1]) < 7.5 and absf(z - m[2]) < 7.0) \
		or BARAQUES.any(func(b: Vector2) -> bool: return absf(x - b.x) < 5.0 and absf(z - b.y) < 5.0)


static func trace(sol: Sol) -> void:
	sol.ruelle(RUE_BASSE, 3.2, 0.04, SABLE)
	sol.ruelle(RUE_HAUTE, 3.2, 0.04, SABLE)
	sol.ruelle(LACET.map(func(p: Vector3) -> Vector2: return Vector2(p.x, p.z)), 1.6, 0.045, SABLE.lightened(0.15))
	# La place est un grand bouton de manteau.
	sol.rond(PLACE, 9.2, 0.07, Color(0.86, 0.42, 0.3), 24)
	sol.rond(PLACE, 8.4, 0.09, Color(1.0, 0.86, 0.6), 24)
	sol.rond(PLACE, 6.4, 0.11, Color(0.95, 0.66, 0.4), 24)
	sol.rond(PLACE, 5.9, 0.13, Color(1.0, 0.8, 0.52), 24)
	for k in 4:
		sol.rond(PLACE + Vector2.from_angle(PI / 4 + k * PI / 2) * 2.6, 1.0, 0.15, Color(0.5, 0.25, 0.27), 10)


# --- Les ponts --------------------------------------------------------------------

func ponts() -> void:
	monde._structure(Pont.regle(5.2), Vector3(0, 0, RAVIN))
	var tour := monde.batiments[1]
	var toit := tour.position + Vector3(-tour.taille.x * Batiment.T * 0.5 + 0.3, tour.taille.y * Batiment.T, 0)
	if absf(toit.x - 17.0) < 6.0 and absf(toit.z + 50.0) < 6.0:  # L'éditeur a pu déplacer la maison.
		var p := Pont.passerelle(Vector3(-21.5, HAUT_MOULIN, -54.5), toit)
		p.appui = tour
		monde._structure(p, Vector3.ZERO)


# --- La vie -----------------------------------------------------------------------

func _ready() -> void:
	var fixe := Formes.new()
	for l: Array in LINGE:
		_etend(fixe, l[0], l[1])
	# Des fanions au-dessus de la place, d'une maison à l'autre.
	var teintes := [Color(0.95, 0.35, 0.3), Color(1.0, 0.8, 0.25), Color(0.3, 0.72, 0.68), Color(1.0, 0.6, 0.7)]
	for l: Array in [[Vector2(-8.4, -41.5), Vector2(8.6, -42.5)], [Vector2(-8.0, -52.0), Vector2(8.6, -42.5)]]:
		var a := _ici(l[0], 6.2)
		var b := _ici(l[1], 6.2)
		for p: Vector3 in [a, b]:
			fixe.cylindre(0.13, 0.1, 6.4, p - Vector3.UP * 3.1, Color(0.55, 0.36, 0.24), Vector3.ZERO, 6).boule(Vector3.ONE * 0.2, p + Vector3.UP * 0.15, Color(1.0, 0.8, 0.3), 7, 5)
		_corde(fixe, a, b, 1.3)
		for k in range(1, 14):
			var p := _creux(a, b, k / 14.0, 1.3)
			var cote := (b - a).normalized() * 0.42
			fixe.triangle(p - cote, p + cote, p + Vector3.DOWN * 0.95, teintes[k % 4])
			fixe.triangle(p + cote, p - cote, p + Vector3.DOWN * 0.95, teintes[k % 4])
	_livres(fixe)
	_puits(fixe)
	var n := fixe.noeud()
	n.visibility_range_end = 150.0
	add_child(n)
	for k in 7:
		var p := MeshInstance3D.new()
		p.mesh = Poules.maille()
		p.material_override = Formes.materiau()
		p.visibility_range_end = 60.0
		add_child(p)
		var chez: Vector2 = [Vector2(-8, -48.5), Vector2(21, -18.5), Vector2(-10.5, -13.5)][k % 3]
		p.position = _ici(chez + Vector2.from_angle(k * 2.4) * 1.5)
		_poules.append({"n": p, "chez": chez, "but": p.position, "attend": 0.6 * k, "peur": 0.0})


func _ici(p: Vector2, plus := 0.0) -> Vector3:
	return Vector3(p.x, monde.hauteur(p.x, p.y) + plus, p.y)


static func _creux(a: Vector3, b: Vector3, t: float, mou: float) -> Vector3:
	return a.lerp(b, t) + Vector3.DOWN * mou * 4.0 * t * (1.0 - t)


static func _corde(f: Formes, a: Vector3, b: Vector3, mou: float, gros := 0.035, coul := Color(0.35, 0.24, 0.22), pas := 10) -> void:
	for k in pas:
		Pont.barre(f, _creux(a, b, float(k) / pas, mou), _creux(a, b, float(k + 1) / pas, mou), Vector2(gros, gros) * 2.0, coul)


## Du linge entre deux épingles à linge géantes. Il se balance dans le vent.
func _etend(f: Formes, u: Vector2, v: Vector2) -> void:
	var a := _ici(u, 2.7)
	var b := _ici(v, 2.7)
	for p: Vector3 in [a, b]:
		for s: float in [-1.0, 1.0]:
			f.boite(Vector3(0.16, 3.2, 0.24), p + Vector3(0.1 * s, -1.2, 0), Color(0.86, 0.62, 0.38), Vector3(0, 0, 0.05 * s))
		f.boite(Vector3(0.42, 0.12, 0.3), p, Color(0.6, 0.63, 0.7))
	_corde(f, a, b, 0.25)
	var teintes := [Color(1, 0.97, 0.9), Color(0.95, 0.42, 0.36), Color(1.0, 0.82, 0.36), Color(0.45, 0.76, 0.74), Color(1.0, 0.7, 0.76)]
	var n := int(a.distance_to(b) / 1.55)
	for k in n:
		var d := MeshInstance3D.new()
		var g := Formes.new()
		var c: Color = teintes[(k * 3 + n) % 5]
		match k % 3:
			0: g.boite(Vector3(1.2, 1.35, 0.05), Vector3(0, -0.68, 0), c).boite(Vector3(1.21, 0.16, 0.06), Vector3(0, -1.1, 0), c.darkened(0.2))
			1: g.boite(Vector3(0.7, 0.95, 0.06), Vector3(0, -0.5, 0), c).boite(Vector3(1.25, 0.3, 0.06), Vector3(0, -0.2, 0), c)
			2:
				for s: float in [-0.22, 0.22]:
					g.boite(Vector3(0.24, 0.75, 0.08), Vector3(s, -0.38, 0), c).boite(Vector3(0.24, 0.2, 0.4), Vector3(s, -0.78, 0.13), c.darkened(0.15))
		d.mesh = g.maillage()
		d.visibility_range_end = 70.0
		add_child(d)
		d.position = _creux(a, b, (k + 0.7) / (n + 0.4), 0.25)
		d.rotation.y = -atan2(b.z - a.z, b.x - a.x)
		_draps.append({"n": d, "phase": d.position.x * 0.35 + d.position.z * 0.5})


## L'escalier : de vieux livres posés les uns sur les autres. Dessous, le sol monte en pente.
func _livres(f: Formes) -> void:
	var a := ESCALIER[0]
	var b := ESCALIER[1]
	var cap := -atan2(b.z - a.z, b.x - a.x)
	var teintes := [Color(0.8, 0.26, 0.26), Color(0.24, 0.52, 0.6), Color(0.92, 0.68, 0.26), Color(0.4, 0.58, 0.36), Color(0.62, 0.36, 0.56)]
	for k in 17:
		var t := (k + 0.5) / 17.0
		var p := a.lerp(b, t)
		p.y = monde.hauteur(p.x, p.z) - 0.02
		var c: Color = teintes[(k * 2) % 5]
		var de := cap + 0.05 * sin(k * 2.3)
		f.boite(Vector3(1.5, 0.12, 3.9), p + Vector3(0.1, 0.1, 0), c, Vector3(0, de, 0)).boite(Vector3(1.5, 0.12, 3.9), p + Vector3(0.1, -0.4, 0), c, Vector3(0, de, 0))
		f.boite(Vector3(1.38, 0.42, 3.75), p + Vector3(0.1, -0.15, 0), Color(1.0, 0.95, 0.82), Vector3(0, de, 0))


## Le puits de la place est un dé à coudre retourné.
func _puits(f: Formes) -> void:
	var p := _ici(PLACE + Vector2(-5.6, 3.2))
	var fer := Color(0.98, 0.78, 0.36)
	f.lisse().cylindre(0.85, 1.15, 1.25, p + Vector3.UP * 0.62, fer, Vector3.ZERO, 14).cylindre(1.24, 1.24, 0.2, p + Vector3.UP * 1.25, fer.lightened(0.2), Vector3.ZERO, 14)
	f.cylindre(0.98, 0.98, 0.06, p + Vector3.UP * 1.36, Color(0.3, 0.68, 0.85), Vector3.ZERO, 14).lisse(false)
	for k in 24:
		var a := k * TAU / 12.0 + (k / 12) * 0.26
		f.boule(Vector3.ONE * 0.09, p + Vector3(cos(a) * (0.95 + 0.1 * (k / 12)), 0.4 + 0.4 * (k / 12), sin(a) * (0.95 + 0.1 * (k / 12))), fer.darkened(0.35), 5, 3)
	var corps := StaticBody3D.new()
	var c := CollisionShape3D.new()
	var s := CylinderShape3D.new()
	s.radius = 1.2
	s.height = 1.4
	c.shape = s
	corps.position = p + Vector3.UP * 0.7
	corps.collision_mask = 0
	corps.add_child(c)
	add_child(corps)


func _process(dt: float) -> void:
	_t += dt
	var h := monde.heros.position
	if h.z < -110.0 or h.x > 90.0:
		return
	for d in _draps:
		d.n.rotation.x = 0.16 * sin(_t * 1.7 + d.phase) + 0.09 * sin(_t * 3.1 + d.phase * 2.0) + 0.1
	for p in _poules:
		var n: MeshInstance3D = p.n
		if not n.visible:
			continue
		p.attend -= dt
		p.peur = maxf(0.0, p.peur - dt)
		var loin := Vector2(n.position.x - h.x, n.position.z - h.z)
		if loin.length() < 3.4 and p.peur <= 0.0:  # Elle détale.
			p.peur = 1.4
			var la := Vector2(n.position.x, n.position.z) + loin.normalized() * 4.5
			p.but = _ici(la)
			p.attend = 1.4
		elif p.attend <= 0.0:
			p.attend = randf_range(1.5, 5.0)
			p.but = _ici(p.chez + Vector2.from_angle(randf() * TAU) * randf_range(0.5, 3.4))
		var d: Vector3 = p.but - n.position
		d.y = 0.0
		var y := monde.hauteur(n.position.x, n.position.z)
		if d.length() > 0.2:
			var v := 5.5 if p.peur > 0.0 else 1.3
			n.position += d.normalized() * minf(v * dt, d.length())
			n.rotation.y = lerp_angle(n.rotation.y, atan2(-d.x, -d.z), minf(1.0, dt * 9.0))
			n.position.y = y + absf(sin(_t * (22.0 if p.peur > 0.0 else 9.0))) * 0.1
			n.rotation.x = 0.0
		else:
			n.position.y = y
			n.rotation.x = -0.55 * maxf(0.0, sin(_t * 5.0 + p.chez.x))  # Elle picore.
