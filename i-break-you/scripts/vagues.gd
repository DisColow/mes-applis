class_name Vagues
extends Epreuve
## Une arène sous la colline : on y entre, la grille tombe, et les automates de NORMA descendent du plafond par vagues.
## Entre deux vagues, un peu de souffle et de quoi se soigner. À la fin, la grille du trésor s'ouvre.

const CENTRE := Vector2(0, -44)
const RAYON := 24.0
const DEDANS := 19.0  ## Il faut être entré pour de bon : la grille ne lui tombe pas dessus.
const SOUFFLE := 3.5
const TARD := 25.0  ## Plus rien depuis ce temps-là : les derniers viennent à lui.
enum T { ATTEND, SOUFFLE, COMBAT, FINI }
## Par grotte : chaque vague est une liste [Ennemi.Type, combien].
const VAGUES := {
	1: [[[0, 4]], [[0, 5], [1, 1]], [[0, 5], [3, 1]]],
	4: [[[0, 7], [1, 2]], [[3, 3], [1, 3]], [[2, 1], [0, 6]], [[2, 2], [3, 2], [0, 4]]],
}

var etat := T.ATTEND
var vague := 0
var _t := 0.0
var _ici: Array[Ennemi] = []
var _attente: Array = []  ## Ceux qui vont tomber : [type, Vector2].
var _dernier := 0.0
var _entree: Grille
var _sortie: Grille
var _rng := RandomNumberGenerator.new()


func plan() -> Array:
	# La réserve est ronde ; le hangar, tout en largeur.
	var salle := {"c": CENTRE, "r": RAYON, "sol": 0.0, "haut": 17.0} if g.rang == 1 else {
		"pts": PackedVector2Array([CENTRE - Vector2(13, 0), CENTRE + Vector2(13, 0)]), "demi": RAYON, "sol": 0.0, "haut": 18.0}
	return [VESTIBULE,
		{"pts": PackedVector2Array([Vector2(0, -4), Vector2(0, -26)]), "demi": 5.0, "sol": 0.0, "haut": 8.5},
		salle,
		{"pts": PackedVector2Array([Vector2(0, -62), Vector2(0, -88)]), "demi": 5.0, "sol": 0.0, "haut": 8.5},
		{"c": Vector2(0, -99), "r": 13.0, "sol": 0.0, "haut": 12.0}]


func tresor() -> Vector4:
	return Vector4(0, 0, -81, 0)


func libre(p: Vector2) -> bool:
	return absf(p.x) > 3.4


func nom() -> String:
	return "Repousser toutes les vagues"


func monte() -> void:
	_rng.seed = 31 + g.rang
	var fer := Color(0.95, 0.5, 0.66) if g.rang == 1 else Color(0.48, 0.55, 0.8)
	_entree = _grille(-17.5, fer)
	_entree.bouge(true, true)
	_sortie = _grille(-71.5, fer)
	if g.rang == 1:
		_reserve()
	else:
		_hangar()


func _grille(z: float, coul: Color) -> Grille:
	var n := Grille.new(6.6, coul)
	n.position = Vector3(0, 0, z)
	add_child(n)
	return n


## Chez les jouets : des cubes et des ballons géants, et des coffres d'où ils sont sortis.
func _reserve() -> void:
	var f := Formes.new()
	var g2 := Formes.new().lisse()
	var vifs := Abords.VIFS
	for k in 9:
		var a := k * TAU / 9 + 0.17
		if absf(cos(a)) < 0.35:
			continue
		var p := CENTRE + Vector2.from_angle(a) * 21.0
		var t := _rng.randf_range(2.6, 4.0)
		_cube(f, Vector3(p.x, t * 0.5, p.y), t, vifs[k % 6], -a)
		if k % 2:
			_cube(f, Vector3(p.x, t + 1.1, p.y), 2.2, vifs[(k + 2) % 6], -a + 0.5)
		add_child(_mur(Vector3.ONE * t, Vector3(p.x, t * 0.5, p.y), -a))
		if k % 2:
			add_child(_mur(Vector3.ONE * 2.2, Vector3(p.x, t + 1.1, p.y), -a + 0.5))
	for p: Array in [[-15.0, -50.0, 1.8], [14.5, -33.0, 1.5]]:
		g2.boule(Vector3.ONE * float(p[2]), Vector3(p[0], p[2], p[1]), vifs[int(absf(p[0])) % 6], 14, 9)
		var rond_ := SphereShape3D.new()
		rond_.radius = p[2]
		var b := corps(1, rond_)
		b.position = Vector3(p[0], p[2], p[1])
		add_child(b)
	# Pour s'abriter : des briques de construction, avec leurs plots, que quelqu'un a laissé traîner.
	for p: Array in [[-7.5, -37.0, 0.5, 0], [7.0, -38.5, -0.7, 1], [-9.5, -49.5, -0.4, 2], [8.5, -51.0, 0.35, 3], [0.5, -56.0, 0.0, 4], [0.0, -44.5, 1.2, 5]]:
		_brique(f, Vector3(p[0], 0, p[1]), p[2], vifs[p[3]])
	for p: Array in [[-17.0, -36.0], [16.0, -56.0]]:
		g._objet("explosif", p[0], p[1], 0)
	for z: float in [-9.0, -14.0, -64.0]:  # Des guirlandes dans les galeries.
		for k in 9:
			var x := (k - 4) * 1.1
			g2.boule(Vector3.ONE * 0.26, Vector3(x, 6.6 - 0.09 * (16.0 - x * x), z), vifs[k % 6], 8, 5)
	add_child(f.noeud())
	add_child(g2.noeud())


func _brique(f: Formes, p: Vector3, rot: float, c: Color) -> void:
	var b := Basis(Vector3.UP, rot)
	f.boite(Vector3(4.0, 1.5, 1.9), p + Vector3.UP * 0.75, c, Vector3(0, rot, 0))
	for x in 4:
		for z in 2:
			f.cylindre(0.3, 0.3, 0.3, p + b * Vector3(x - 1.5, 1.62, z * 0.95 - 0.475), c.lightened(0.12), Vector3.ZERO, 10)
	add_child(_mur(Vector3(4.0, 1.5, 1.9), p + Vector3.UP * 0.75, rot))


func _cube(f: Formes, p: Vector3, t: float, c: Color, rot: float) -> void:
	f.boite(Vector3.ONE * t, p, c, Vector3(0, rot, 0))
	var b := Basis(Vector3.UP, rot)
	for k in 4:  # Une gommette sur chaque face.
		var d := b * Basis(Vector3.UP, k * PI / 2)
		f.boite(Vector3(t * 0.72, t * 0.72, 0.06), p + d * Vector3(0, 0, t * 0.5), Color(1.0, 0.97, 0.9), d.get_euler())
		f.boite(Vector3(t * 0.34, t * 0.34, 0.06), p + d * Vector3(0, 0, t * 0.5 + 0.05), c.darkened(0.1), (d * Basis(Vector3.BACK, PI / 4)).get_euler())


func _mur(taille: Vector3, ou: Vector3, rot: float) -> PhysicsBody3D:
	var b := corps(1, pave(taille))
	b.position = ou
	b.rotation.y = rot
	return b


## Chez NORMA : des portiques d'acier, des caisses et des bandes jaunes au sol.
func _hangar() -> void:
	var f := Formes.new()
	var acier := Color(0.5, 0.58, 0.86)
	var jaune := Color(1.0, 0.8, 0.16)
	var nuit := Color(0.18, 0.16, 0.26)
	for z: float in [-33.0, -55.0]:  # Deux portiques d'un mur à l'autre, et leur palan.
		for s: float in [-1.0, 1.0]:
			var p := Vector3(28.0 * s, 0, z)
			f.boite(Vector3(1.3, 13.0, 1.3), p + Vector3.UP * 6.5, acier)
			f.boite(Vector3(1.9, 0.9, 1.9), p + Vector3.UP * 0.45, nuit)
			for j in 2:
				f.boite(Vector3(1.36, 0.5, 1.36), p + Vector3.UP * (2.0 + j), jaune)
			f.boite(Vector3(4.6, 0.6, 0.7), p + Vector3(-1.9 * s, 11.2, 0), acier.darkened(0.1), Vector3(0, 0, -0.75 * s))
			add_child(_mur(Vector3(1.4, 13.0, 1.4), p + Vector3.UP * 6.5, 0.0))
		f.boite(Vector3(57.3, 1.2, 1.1), Vector3(0, 13.0, z), acier.darkened(0.12))
		var x := 9.0 if z > -44.0 else -8.0
		f.boite(Vector3(2.2, 1.0, 1.7), Vector3(x, 12.2, z), jaune)
		f.cylindre(0.07, 0.07, 3.2, Vector3(x, 10.2, z), nuit, Vector3.ZERO, 5)
		f.boite(Vector3(0.8, 0.8, 0.5), Vector3(x, 8.4, z), nuit)
	for s: float in [-1.0, 1.0]:
		_passerelle(f, 21.0 * s, acier, jaune, nuit)
	for p: Array in [[-8.0, -36.0, 0.25, 0], [9.0, -35.0, -0.5, 1], [-10.0, -52.0, -0.3, 1], [8.0, -53.5, 0.15, 0]]:  # Des conteneurs pour s'abriter.
		_conteneur(f, Vector3(p[0], 0, p[1]), p[2], [Color(0.9, 0.42, 0.34), Color(0.4, 0.62, 0.9)][p[3]])
	for p: Array in [[0.0, -38.0, 0.0], [0.0, -50.0, PI]]:
		g._objet("barriere", p[0], p[1], p[2])
	for p: Array in [[-21.0, -44.0], [21.0, -44.0], [-3.0, -60.0], [14.0, -44.0]]:
		g._objet("explosif", p[0], p[1], 0)
	for k in 28:  # Le grand cercle peint.
		var a := k * TAU / 28
		var p := CENTRE + Vector2.from_angle(a) * 14.0
		f.boite(Vector3(0.7, 0.05, 2.1), Vector3(p.x, 0.07, p.y), jaune if k % 2 else nuit, Vector3(0, -a, 0))
	for z: float in [-8.0, -13.0, -66.0, -76.0]:
		for s: float in [-1.0, 1.0]:
			f.boite(Vector3(0.7, 7.4, 0.9), Vector3(4.5 * s, 3.7, z), acier)
		f.boite(Vector3(9.6, 0.8, 0.9), Vector3(0, 7.2, z), acier)
		f.boite(Vector3(2.6, 0.3, 0.5), Vector3(0, 6.65, z), Color(1.0, 0.96, 0.75))
	add_child(f.noeud())
	var t := Tresors._etiquette(self, 110, Vector3(0, 9.6, -17.2), Color(1.0, 0.96, 0.87))
	t.text = "NORMA   HANGAR B\nRien à voir. Vraiment."


## Un étage de chaque côté, avec une rampe au bout : on y monte pour choisir sur qui retomber.
func _passerelle(f: Formes, x: float, acier: Color, jaune: Color, nuit: Color) -> void:
	const HAUT := 3.4
	const LONG := 20.0
	var c := Vector3(x, HAUT - 0.2, -48.0)
	f.boite(Vector3(4.4, 0.4, LONG), c, acier)
	add_child(_plancher(Vector3(4.4, 0.4, LONG), c, 0.0))
	for k in 10:  # Un bord rayé, pour voir où ça s'arrête.
		for cote: float in [-1.0, 1.0]:
			f.boite(Vector3(0.24, 0.44, LONG / 10.0), c + Vector3(cote * 2.1, 0.02, (k - 4.5) * LONG / 10.0), jaune if k % 2 else nuit)
	for z: float in [-9.0, 0.0, 9.0]:
		for cote: float in [-1.0, 1.0]:
			var p := Vector3(x + cote * 1.9, (HAUT - 0.4) * 0.5, c.z + z)
			f.boite(Vector3(0.4, HAUT - 0.4, 0.4), p, acier.darkened(0.15))
			add_child(_mur(Vector3(0.4, HAUT - 0.4, 0.4), p, 0.0))
	var pente := atan2(HAUT, 9.0)
	var rampe := Vector3(x, HAUT * 0.5 - 0.2, c.z + LONG * 0.5 + 4.5)
	var taille := Vector3(4.0, 0.4, Vector2(HAUT, 9.0).length() + 0.3)
	f.boite(taille, rampe, acier.lightened(0.08), Vector3(pente, 0, 0))
	for k in 7:
		var u := (k - 3.0) * 1.3
		f.boite(Vector3(3.9, 0.06, 0.24), rampe + Basis(Vector3.RIGHT, pente) * Vector3(0, 0.22, u), nuit, Vector3(pente, 0, 0))
	add_child(_plancher(taille, rampe, pente))


func _plancher(taille: Vector3, ou: Vector3, pente: float) -> PhysicsBody3D:
	var b := corps(Structure.COUCHE, pave(taille))
	b.position = ou
	b.rotation.x = pente
	return b


func _conteneur(f: Formes, p: Vector3, rot: float, c: Color) -> void:
	var b := Basis(Vector3.UP, rot)
	f.boite(Vector3(5.4, 2.3, 2.3), p + Vector3.UP * 1.25, c, Vector3(0, rot, 0))
	for k in 8:  # La tôle ondulée.
		f.boite(Vector3(0.28, 2.0, 2.42), p + b * Vector3((k - 3.5) * 0.64, 1.25, 0), c.darkened(0.12), Vector3(0, rot, 0))
	for x: float in [-2.6, 2.6]:
		f.boite(Vector3(0.3, 2.5, 2.5), p + b * Vector3(x, 1.25, 0), c.darkened(0.3), Vector3(0, rot, 0))
	add_child(_mur(Vector3(5.5, 2.5, 2.5), p + Vector3.UP * 1.25, rot))


# --- Le combat -------------------------------------------------------------------

func en_cours() -> bool:
	return etat == T.SOUFFLE or etat == T.COMBAT


func vagues() -> Array:
	return VAGUES[g.rang]


func restent() -> int:
	return _attente.size() + _ici.size()


func objectif() -> String:
	match etat:
		T.ATTEND: return "Entre dans l'arène"
		T.SOUFFLE: return "Vague %d sur %d : prépare-toi" % [vague + 1, vagues().size()]
	return "Vague %d sur %d : encore %d" % [vague + 1, vagues().size(), restent()]


func repere() -> Node3D:
	return _ici[0] if etat == T.COMBAT and _attente.is_empty() and _ici.size() in [1, 2] else null


func deja_faite() -> void:
	super()
	etat = T.FINI
	_sortie.bouge(true, true)


func _physics_process(dt: float) -> void:
	if not g.en_jeu or etat == T.FINI:
		return
	_t += dt
	var h := g.heros
	match etat:
		T.ATTEND:
			if not h.fige and Vector2(h.position.x, h.position.z).distance_to(CENTRE) < DEDANS:
				_entree.bouge(false)
				g.secousse(Vector3(0, 0, -17.5), 0.5)
				_annonce()
		T.SOUFFLE:
			if _t > SOUFFLE:
				_lance()
		T.COMBAT:
			_suit(dt)


func _annonce() -> void:
	etat = T.SOUFFLE
	_t = 0.0
	g.defi_annonce.emit("VAGUE %d" % (vague + 1), "La dernière !" if vague == vagues().size() - 1 else "")
	Jeu.son("alarme", -8.0, 1.1)
	g._maj_objectif()


func _lance() -> void:
	etat = T.COMBAT
	_t = 0.0
	_dernier = 0.0
	_attente.clear()
	var h := Vector2(g.heros.position.x, g.heros.position.z)
	var total := 0
	for v: Array in vagues()[vague]:
		total += v[1]
	var k := 0
	var depart := (h - CENTRE).angle() + PI
	for v: Array in vagues()[vague]:
		for j: int in v[1]:  # En éventail, de l'autre côté de l'arène.
			var a := depart + (float(k) / maxf(1.0, total - 1) - 0.5) * 3.6
			_attente.append([v[0], CENTRE + Vector2.from_angle(a) * _rng.randf_range(12.0, 16.5)])
			k += 1
	_attente.shuffle()
	g._maj_objectif()


func _suit(dt: float) -> void:
	if not _attente.is_empty() and _t > 0.28:
		_t = 0.0
		var a: Array = _attente.pop_back()
		var p: Vector2 = a[1]
		g.ajoute_ennemi(Vector3(p.x, g.caverne.voute(p.x, p.y) - 4.5, p.y), a[0])
		var e := g.ennemis[-1]
		e.poste = Vector3(p.x, 0, p.y)
		e.collision_mask |= Structure.COUCHE  # Les passerelles comptent aussi pour eux.
		_ici.append(e)
		g.destruction.poussiere(e.position + Vector3.UP * 3.0, 1.2, Color(0.9, 0.86, 0.95))
	var avant := _ici.size()
	_ici.assign(_ici.filter(func(e: Variant) -> bool: return is_instance_valid(e) and not e.vole and not e.is_queued_for_deletion()))
	_dernier += dt
	if _ici.size() != avant:
		_dernier = 0.0
		g._maj_objectif()
	if _dernier > TARD:  # Il en reste un dans un coin : il vient.
		_dernier = 0.0
		for e in _ici:
			e.poste = Vector3.INF
	if _attente.is_empty() and _ici.is_empty():
		_vague_finie()


func _vague_finie() -> void:
	vague += 1
	var c := Vector3(CENTRE.x, 0.5, CENTRE.y)
	if vague < vagues().size():
		g.butin.lache(Butin.Q.BURGER, c, 1)
		g.butin.lache(Butin.Q.PIECE, c, 6)
		_annonce()
		return
	etat = T.FINI
	g.defi_annonce.emit("ARÈNE VIDÉE !", "La grille du fond s'ouvre")
	_entree.bouge(true)
	_sortie.bouge(true)
	_gagne()
