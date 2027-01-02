class_name Escalade
extends Epreuve
## De plateforme en plateforme au-dessus d'un grand trou plein d'eau. Tomber ne coûte rien : on repart du dernier replat,
## celui dont la lanterne est allumée. Chez pépé, des pots de fleurs et des champignons qui font rebondir ;
## dans la grotte de l'arc-en-ciel, des dalles qui s'allument une couleur sur deux, et un manège.

const FOND := -13.0
const MARE := 3.4
const ELAN := 17.0  ## Un champignon l'envoie six mètres plus haut.
const TEMPS := 2.6  ## Une couleur de dalles, avant l'autre.
const ALERTE := 0.7  ## Elles clignotent avant de partir.
## Dans l'ordre du parcours : quoi, où (le dessus), rayon, et ce que sa sorte demande.
const PARCOURS := {
	0: [
		["pot", Vector3(-1, 0.3, -21), 2.1], ["pot", Vector3(3.2, 1.2, -25.2), 2.0], ["pot", Vector3(-1.2, 2.1, -29), 1.9],
		["repos", Vector3(-6, 2.9, -33), 2.8], ["champignon", Vector3(-1.2, 2.4, -37.4), 2.0], ["pot", Vector3(3.8, 7.0, -42), 2.4],
		["navette", Vector3(0, 7.2, -47), 2.2, Vector3(4.5, 0, 0), 6.0], ["repos", Vector3(-5.5, 7.8, -51.6), 2.8],
		["champignon", Vector3(-0.8, 6.6, -56), 2.0], ["pot", Vector3(4.2, 11.0, -60.6), 2.3], ["pot", Vector3(0.6, 10.6, -65), 1.8], ["pot", Vector3(-3, 10.0, -69.4), 2.0]],
	3: [
		["rouge", Vector3(0, 0.5, -21), 2.1], ["bleu", Vector3(3.2, 1.3, -25.2), 2.1], ["rouge", Vector3(-0.8, 2.1, -29.2), 2.0],
		["repos", Vector3(-5.4, 3.0, -33.4), 2.7], ["navette", Vector3(-1.2, 5.4, -38), 2.1, Vector3(0, 2.6, 0), 5.0], ["pilier", Vector3(3.8, 7.6, -42.2), 1.9],
		["rouge", Vector3(0, 8.4, -46.4), 2.0], ["bleu", Vector3(-4.2, 9.2, -50.2), 2.0], ["rouge", Vector3(-0.6, 10.0, -54.4), 1.9],
		["repos", Vector3(4, 10.8, -58.6), 2.7], ["manege", Vector3(0, 10.8, -67), 2.0, 5.0, 8.0],
		["bleu", Vector3(1.6, 11.4, -76), 2.1], ["rouge", Vector3(-1.6, 12.0, -80.2), 2.0]],
}

var _plats: Array[Dictionary] = []  ## {quoi, p, r, noeud, corps, …}
var _dernier := Vector3.ZERO
var _replats := 0
var _t := 0.0
var _allumee := 0  ## Quelle couleur est solide : 0 rouge, 1 bleu.
var _tombe := false
var _fin := Vector3.ZERO


func _bout() -> float:
	return -76.0 if g.rang == 0 else -88.0


func _haut() -> float:
	return 9.4 if g.rang == 0 else 11.6


func plan() -> Array:
	var b := _bout()
	var y := _haut()
	return [VESTIBULE,
		{"pts": PackedVector2Array([Vector2(0, -2), Vector2(0, -13)]), "demi": 5.5, "sol": 0.0, "haut": 9.0},
		{"pts": PackedVector2Array([Vector2(0, -31), Vector2(0, b + 9.0)]), "demi": 14.5, "sol": FOND, "haut": 24.0 - FOND, "mare": MARE},
		{"pts": PackedVector2Array([Vector2(0, b - 9.0), Vector2(0, b - 18.0)]), "demi": 5.5, "sol": y, "haut": 9.0},
		{"c": Vector2(0, b - 28.0), "r": 13.0, "sol": y, "haut": 11.5}]


func tresor() -> Vector4:
	return Vector4(0, _haut(), _bout() - 10.0, 0)


func libre(p: Vector2) -> bool:
	return absf(p.x) > 3.4 and (p.y > -10.0 or p.y < _bout() - 9.0)


func combien() -> int:
	return 16


func regle_heros() -> void:
	g.heros.planche.verrouillee = true


func objectif() -> String:
	var n: int = _plats.filter(func(d: Dictionary) -> bool: return d.quoi == "repos").size()
	return "Traverse le gouffre : replat %d sur %d" % [_replats, n] if _replats else "Traverse le gouffre de saut en saut"


func deja_faite() -> void:
	super()
	_dernier = _fin


# --- Ce qui se pose ----------------------------------------------------------------

func nom() -> String:
	return "Traverser sans finir à l'eau"


func monte() -> void:
	_dernier = Vector3(0, 0.1, -13.5)
	_ponton(Vector3(0, 0.1, -14.2), 5.0)
	var b := _bout()
	_fin = Vector3(0, _haut() + 0.1, b - 4.5)
	_ponton(_fin, 9.0)
	for l: Array in PARCOURS[g.rang]:
		_plats.append(_plat(l))
	_decor()


func _ponton(p: Vector3, long: float) -> void:
	var f := Formes.new()
	var n := roundi(long)
	for k in n:
		f.boite(Vector3(5.2, 0.24, 0.92), Vector3(0, -0.12, (k - (n - 1) * 0.5)), Color(0.82, 0.58, 0.36).darkened(0.09 * (k % 2)))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.3, 0.3, long), Vector3(2.2 * s, -0.36, 0), Color(0.58, 0.38, 0.28))
		for t: float in [-1.0, 1.0]:
			f.cylindre(0.22, 0.22, 7.0, Vector3(2.2 * s, -3.6, t * (long * 0.5 - 0.5)), Color(0.58, 0.38, 0.28), Vector3.ZERO, 6)
	var c := corps(Structure.COUCHE, pave(Vector3(5.2, 0.5, long)), Vector3(0, -0.25, 0))
	c.add_child(f.noeud())
	c.position = p
	add_child(c)


func _plat(l: Array) -> Dictionary:
	var quoi: String = l[0]
	var p: Vector3 = l[1]
	var r: float = l[2]
	var bouge := quoi in ["navette", "manege"]
	var d := {"quoi": quoi, "p": p, "r": r, "noeuds": []}
	var f := Formes.new()
	var chez_pepe := g.rang == 0
	var epais := 0.7
	match quoi:
		"pot":
			_pot(f, r, p.y - FOND)
		"pilier":
			_pilier(f, r, p.y - FOND, Color(0.66, 0.58, 0.9))
		"repos":
			_pilier(f, r, p.y - FOND, Color(0.74, 0.62, 0.58) if chez_pepe else Color(0.56, 0.5, 0.82))
			f.cylindre(r, r + 0.12, 0.5, Vector3(0, -0.24, 0), Color(0.5, 0.82, 0.36) if chez_pepe else Color(0.94, 0.9, 1.0), Vector3.ZERO, 12)
			f.cylindre(0.09, 0.12, 2.4, Vector3(-r + 0.5, 1.2, -r * 0.45), Color(0.3, 0.24, 0.36), Vector3.ZERO, 6)
			d.lampe = MeshInstance3D.new()
			(d.lampe as MeshInstance3D).mesh = Formes.new().cylindre(0.34, 0.26, 0.6, Vector3.ZERO, Color.WHITE, Vector3.ZERO, 8).maillage(false)
			d.teinte = lueur(Color(0.46, 0.44, 0.56))
			d.lampe.material_override = d.teinte
			d.lampe.position = Vector3(-r + 0.5, 2.6, -r * 0.45)
			d.vu = false
		"champignon":
			_champignon(f, r, p.y - FOND, Color(0.96, 0.33, 0.33))
		"navette":
			if chez_pepe:
				_soucoupe(f, r)
			else:
				_dalle(f, r, Color(1.0, 0.82, 0.3))
			d.de = l[3]
			d.tour = l[4]
		"manege":
			_dalle(f, r, Color(1.0, 0.82, 0.3))
			d.large = l[3]
			d.tour = l[4]
		"rouge", "bleu":
			d.groupe = int(quoi == "bleu")
			_dalle(f, r, [Color(1.0, 0.42, 0.5), Color(0.36, 0.76, 1.0)][d.groupe])
	for k in (2 if quoi == "manege" else 1):
		var c := corps(Structure.COUCHE, rond(r, epais), Vector3(0, -epais * 0.5, 0), bouge)
		var n := f.noeud()
		c.add_child(n)
		c.position = p
		add_child(c)
		d.noeuds.append(c)
		d.forme = n
		if d.has("lampe"):
			c.add_child(d.lampe)
	if quoi == "manege":  # Le moyeu, au milieu : on ne peut pas s'y poser.
		var m := Formes.new()
		_pilier(m, 0.7, p.y - FOND - 1.4, Color(0.56, 0.5, 0.82))
		m.boule(Vector3.ONE * 0.8, Vector3.ZERO, Color(1.0, 0.82, 0.3), 10, 6)
		var n := m.noeud()
		n.position = p + Vector3.DOWN * 1.4
		add_child(n)
	elif d.has("groupe"):  # Ce qui reste quand elle s'efface : un contour, pour savoir où elle reviendra.
		var t := TorusMesh.new()
		t.inner_radius = r - 0.14
		t.outer_radius = r
		t.rings = 18
		t.ring_segments = 4
		var n := MeshInstance3D.new()
		n.mesh = t
		n.material_override = lueur([Color(1.0, 0.42, 0.5), Color(0.36, 0.76, 1.0)][d.groupe])
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.position = p + Vector3.DOWN * 0.1
		add_child(n)
	return d


## Des pots empilés depuis le fond, le dernier plein de terre.
static func _pot(f: Formes, r: float, haut: float) -> void:
	var c := Color(0.93, 0.5, 0.34)
	f.cylindre(r * 0.95, r, 0.6, Vector3(0, -0.34, 0), c.lightened(0.1), Vector3.ZERO, 14)
	f.cylindre(r - 0.25, r - 0.25, 0.08, Vector3(0, -0.03, 0), Color(0.52, 0.34, 0.28), Vector3.ZERO, 14)
	f.cylindre(r * 0.62, r * 0.86, 1.9, Vector3(0, -1.55, 0), c, Vector3.ZERO, 14)
	var y := -2.5
	var k := 0
	while y > -haut:
		var rr := r * (0.66 if k % 2 else 0.72)
		f.cylindre(rr * 0.96, rr, 0.5, Vector3(0, y - 0.25, 0), c.darkened(0.08 + 0.05 * (k % 2)), Vector3.ZERO, 12)
		f.cylindre(rr * 0.66, rr * 0.85, 1.6, Vector3(0, y - 1.3, 0), c.darkened(0.14), Vector3.ZERO, 12)
		y -= 2.1
		k += 1


static func _pilier(f: Formes, r: float, haut: float, c: Color) -> void:
	var y := 0.0
	var k := 0
	while y < haut:
		var rr := r * (1.0 - 0.1 * float(k % 2)) * (1.0 - 0.012 * y)
		f.cylindre(rr, rr * 0.93, 1.7, Vector3(0.1 * float(k % 3 - 1) if k else 0.0, -y - 0.85, 0.08 * float(k % 2)), c.darkened(0.07 * (k % 3)), Vector3(0, k * 0.7, 0), 8)
		y += 1.68
		k += 1


static func _champignon(f: Formes, r: float, haut: float, c: Color) -> void:
	f.cylindre(0.95, 0.5, haut - 0.6, Vector3(0, -0.6 - (haut - 0.6) * 0.5, 0), Color(1.0, 0.94, 0.84), Vector3.ZERO, 9)
	f.cylindre(r * 0.55, r * 0.92, 0.5, Vector3(0, -0.85, 0), Color(1.0, 0.86, 0.74), Vector3.ZERO, 14)
	f.lisse().cylindre(r * 1.06, r * 0.84, 0.62, Vector3(0, -0.31, 0), c, Vector3.ZERO, 16).lisse(false)
	for k in 6:
		var a := k * TAU / 6
		f.cylindre(0.26, 0.26, 0.08, Vector3(cos(a) * r * 0.45, 0.0, sin(a) * r * 0.45), Color(1.0, 0.97, 0.9), Vector3.ZERO, 8)


## Une soucoupe de pot de fleurs, portée par une hélice.
static func _soucoupe(f: Formes, r: float) -> void:
	f.cylindre(r * 0.8, r, 0.5, Vector3(0, -0.25, 0), Color(1.0, 0.78, 0.3), Vector3.ZERO, 14)
	f.cylindre(0.18, 0.18, 1.0, Vector3(0, -0.9, 0), Color(0.3, 0.26, 0.4), Vector3.ZERO, 6)
	for k in 2:
		f.boite(Vector3(r * 1.5, 0.08, 0.42), Vector3(0, -1.35, 0), Color(0.95, 0.35, 0.33), Vector3(0.12, k * PI / 2, 0))


static func _dalle(f: Formes, r: float, c: Color) -> void:
	f.cylindre(r * 0.9, r, 0.34, Vector3(0, -0.17, 0), c, Vector3.ZERO, 8)
	f.cylindre(0.1, r * 0.86, 1.3, Vector3(0, -0.99, 0), c.darkened(0.18), Vector3.ZERO, 8)
	f.cylindre(r * 0.55, r * 0.55, 0.06, Vector3(0, 0.0, 0), c.lightened(0.4), Vector3.ZERO, 8)


## Chez pépé, des légumes géants percent le plafond, la tête en bas. Ailleurs, des cristaux partout.
func _decor() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 12
	var f := Formes.new().lisse()
	var b := _bout()
	for k in 16:
		var p := Vector2((1.0 if k % 2 else -1.0) * rng.randf_range(4.0, 10.5), lerpf(-24.0, b + 2.0, (k + 0.5) / 16.0))
		var y := g.caverne.voute(p.x, p.y)
		if g.rang == 0:
			var t := rng.randf_range(0.8, 1.35)
			match k % 3:
				0:  # Carotte.
					f.cylindre(0.06, 0.95 * t, 4.6 * t, Vector3(p.x, y - 1.6 * t, p.y), Color(1.0, 0.55, 0.2), Vector3.ZERO, 10)
				1:  # Radis.
					f.boule(Vector3(1.25, 1.35, 1.25) * t, Vector3(p.x, y - 1.0 * t, p.y), Color(0.95, 0.3, 0.5), 12, 8)
					f.cylindre(0.03, 0.3 * t, 1.8 * t, Vector3(p.x, y - 2.9 * t, p.y), Color(1.0, 0.9, 0.92), Vector3.ZERO, 6)
				2:  # Navet.
					f.boule(Vector3(1.3, 1.1, 1.3) * t, Vector3(p.x, y - 0.8 * t, p.y), Color(0.96, 0.93, 1.0), 12, 8)
					f.cylindre(0.03, 0.4 * t, 2.2 * t, Vector3(p.x, y - 2.5 * t, p.y), Color(0.82, 0.6, 0.9), Vector3.ZERO, 6)
		else:
			Abords.cristal(f.lisse(false), Vector3(p.x, y + 0.5, p.y), 0.7, rng.randf_range(2.5, 5.0), Color.from_hsv(k / 16.0, 0.6, 1.0), Vector3(PI + rng.randf_range(-0.2, 0.2), 0, rng.randf_range(-0.2, 0.2)))
	for k in 18:  # Et le long des parois : plantés loin dans la roche, petits et ternes, pour qu'on n'y voie pas une marche.
		var z := lerpf(-24.0, b + 4.0, (k + 0.5) / 18.0)
		var s := 1.0 if k % 2 else -1.0
		var y := rng.randf_range(FOND + 5.0, 9.0)
		if g.rang == 0:
			f.lisse()
			for j in 3:
				var t := rng.randf_range(0.75, 1.2)  # Des polypores : la moitié du chapeau est dans la roche, où qu'elle commence.
				f.boule(Vector3(2.1, 0.3 * t, 1.0 * t), Vector3((15.5 + 0.2 * j) * s, y - 0.9 * j, z + (j - 1) * 0.7), Color(0.7, 0.48, 0.44).lightened(0.14 * j), 12, 6)
		else:
			Abords.cristal(f.lisse(false), Vector3(16.6 * s, y - 1.2, z), 0.5, rng.randf_range(3.2, 4.0), Color.from_hsv(0.66 + 0.1 * rng.randf(), 0.42, 0.62), Vector3(0, 0, 1.1 * s))
	add_child(f.noeud())


# --- Les règles --------------------------------------------------------------------

func _physics_process(dt: float) -> void:
	_t += dt
	_bouge()
	var h := g.heros
	if not g.en_jeu or h.fige or h.sieste > 0.0:
		return
	if h.position.y < FOND + MARE - 0.5 and not _tombe:
		_a_l_eau()
		return
	if not h.is_on_floor() or _tombe:
		return
	for d in _plats:
		var p: Vector3 = d.noeuds[0].position
		if absf(h.position.y - p.y) > 0.5 or Vector2(h.position.x - p.x, h.position.z - p.z).length() > float(d.r) + 0.5:
			continue
		if d.quoi == "champignon" and h.velocity.y < 1.0:
			_rebond(d)
		elif d.quoi == "repos" and not d.vu:
			_replat(d)
		break
	if not faite and h.position.z < _fin.z + 4.0 and h.position.y > _haut() - 1.0:
		_dernier = _fin
		_gagne()
		g.defi_annonce.emit("TRAVERSÉ !", "Le trésor est juste là")


func _bouge() -> void:
	var phase := fposmod(_t, TEMPS * 2.0)
	_allumee = int(phase >= TEMPS)
	var reste := TEMPS - fposmod(_t, TEMPS)
	for d in _plats:
		match d.quoi:
			"navette":
				d.noeuds[0].position = d.p + d.de * sin(_t * TAU / float(d.tour))
			"manege":
				for k in 2:
					var a := _t * TAU / float(d.tour) + k * PI
					d.noeuds[k].position = d.p + Vector3(cos(a), 0, sin(a)) * float(d.large)
			"rouge", "bleu":
				var la: bool = d.groupe == _allumee
				var c: PhysicsBody3D = d.noeuds[0]
				if (c.collision_layer != 0) != la:
					c.collision_layer = Structure.COUCHE if la else 0
					var n: Node3D = d.forme
					n.visible = true
					var tw := n.create_tween()
					tw.tween_property(n, "scale", Vector3.ONE if la else Vector3.ONE * 0.01, 0.22).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT if la else Tween.EASE_IN)
				elif la:
					d.forme.visible = reste > ALERTE or fmod(reste, 0.2) > 0.07


func _rebond(d: Dictionary) -> void:
	var h := g.heros
	h.position.y += 0.12
	h.velocity.y = ELAN
	h._au_sol = false
	h._tassement = -0.35
	h.acro.sauts = h.acro.par_envol()
	Jeu.son("boing", 0.0, 1.0)
	Jeu.vibre(30)
	var n: Node3D = d.forme
	var tw := n.create_tween()
	tw.tween_property(n, "scale", Vector3.ONE, 0.7).from(Vector3(1.18, 0.82, 1.18)).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


func _replat(d: Dictionary) -> void:
	d.vu = true
	_replats += 1
	_dernier = d.p
	(d.teinte as StandardMaterial3D).albedo_color = Color(1.0, 0.84, 0.3)
	var n: Node3D = d.lampe
	n.create_tween().tween_property(n, "scale", Vector3.ONE, 0.6).from(Vector3.ONE * 1.9).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	g.destruction.texte(d.p + Vector3.UP * 3.6, "REPLAT !", Color(1.0, 0.84, 0.3), 1.2)
	Jeu.son("pret", -3.0, 1.3)
	g._maj_objectif()


func _a_l_eau() -> void:
	_tombe = true
	var h := g.heros
	g.eau.plouf(Vector3(h.position.x, FOND + MARE - 0.2, h.position.z), 1.2, ["PLOUF !", "GLOUPS !", "ENCORE RATÉ !"].pick_random())
	var vers := atan2(0.0, 1.0)
	g.ramene(_dernier, vers)
	get_tree().create_timer(0.3, false, true).timeout.connect(func() -> void: _tombe = false)
