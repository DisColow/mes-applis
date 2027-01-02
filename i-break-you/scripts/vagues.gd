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
	return [VESTIBULE,
		{"pts": PackedVector2Array([Vector2(0, -4), Vector2(0, -26)]), "demi": 5.0, "sol": 0.0, "haut": 8.5},
		{"c": CENTRE, "r": RAYON, "sol": 0.0, "haut": 17.0},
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
	# Des abris en croix : où qu'on soit, il y en a un à quelques pas.
	var abris := ["sacs", "barriere"]
	for k in 6:
		var a := k * TAU / 6 + 0.3
		var p := CENTRE + Vector2.from_angle(a) * (11.0 if k % 2 else 8.0)
		g._objet(abris[k % 2], p.x, p.y, -a + PI / 2)
	for k in 4:
		var p := CENTRE + Vector2.from_angle(k * TAU / 4 + 0.9) * 17.0
		g._objet("explosif", p.x, p.y, k)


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
		add_child(_mur(Vector3(t, 9.0, t), Vector3(p.x, 4.5, p.y), -a))
	for p: Array in [[-7.5, 5.5, 1.6], [7.8, 4.0, 1.2], [-15.0, -50.0, 1.8], [14.5, -33.0, 1.5], [6.5, -66.0, 0.9], [-7.0, -90.0, 1.3]]:
		if absf(p[0]) > 10.0 or p[2] > 1.0:
			g2.boule(Vector3.ONE * float(p[2]), Vector3(p[0], p[2], p[1]), vifs[int(absf(p[0])) % 6], 14, 9)
			add_child(_mur(Vector3.ONE * float(p[2]) * 1.5, Vector3(p[0], p[2], p[1]), 0.0))
	for z: float in [-9.0, -14.0, -64.0]:  # Des guirlandes dans les galeries.
		for k in 9:
			var x := (k - 4) * 1.1
			g2.boule(Vector3.ONE * 0.26, Vector3(x, 6.6 - 0.09 * (16.0 - x * x), z), vifs[k % 6], 8, 5)
	add_child(f.noeud())
	add_child(g2.noeud())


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
	for k in 12:
		var a := (k + 0.5) * TAU / 12
		if absf(cos(a)) < 0.3:
			continue
		var p := CENTRE + Vector2.from_angle(a) * 22.0
		f.boite(Vector3(1.1, 12.0, 1.1), Vector3(p.x, 6.0, p.y), acier, Vector3(0, -a, 0))
		f.boite(Vector3(1.5, 0.9, 1.5), Vector3(p.x, 0.45, p.y), nuit, Vector3(0, -a, 0))
		for j in 2:
			f.boite(Vector3(1.16, 0.5, 1.16), Vector3(p.x, 2.0 + j, p.y), jaune, Vector3(0, -a, 0))
		var q := CENTRE + Vector2.from_angle(a) * 17.5
		f.boite(Vector3(10.0, 0.9, 0.9), Vector3(q.x, 12.3, q.y), acier.darkened(0.12), Vector3(0, -a, 0))
		add_child(_mur(Vector3(1.3, 12.0, 1.3), Vector3(p.x, 6.0, p.y), -a))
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
