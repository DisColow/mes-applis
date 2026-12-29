extends Node
## Tourne les films de l'arbre de compétences : un par compétence, d'abord au premier rang, puis au rang 3.
## Le vrai jeu joue sur un plateau (plateau.gd) ; ici, on place la caméra et on appuie sur les boutons.
## outils/films_competences.sh lance tout, puis assemble les images dans films/.

const Plateau := preload("res://tests/plateau.gd")
const IPS := 30
const S := Competences.S
const M := Batiment.Mat
const DOSSIER := "/tmp/films"

var principal: Node
var essai: Node
var m: Monde
var h: Heros
var rang := 1
var _cam := {}
var _ou := Vector3.ZERO  ## Le héros, suivi en douceur.
var _base := Vector3.ZERO
var _t := 0.0
var _duree := 1.0
var _k := 0
var _nom := ""
var _gestes := []
var _coupe := 0.0
var _un_sur := 1
var _scene := 0

signal _jamais


func _ready() -> void:
	process_priority = 3000


func tourne(quoi: String, un_sur := 1) -> void:
	_un_sur = un_sur
	RenderingServer.render_loop_enabled = false  # Il faut --fixed-fps : on ne dessine que les images gardées.
	var s: int = S.keys().find(quoi)
	_nom = quoi.to_lower()
	DirAccess.make_dir_recursive_absolute(DOSSIER.path_join(_nom))
	for r in [1, 3]:
		rang = r
		if r == 3:
			_coupe = _k / float(IPS)
		seed(7)
		await call("_" + _nom)
	var f := FileAccess.open(DOSSIER.path_join(_nom + ".json"), FileAccess.WRITE)
	f.store_string(JSON.stringify({"cle": s, "nom": _nom, "coupe": _coupe, "duree": _k / float(IPS), "gestes": _gestes}))
	f.close()
	print("film %s : %d images, coupe à %.1f s" % [_nom, _k, _coupe])


# --- Le tournage --------------------------------------------------------------------

## Une scène finie n'appuie plus sur rien : ce qui restait à jouer s'arrête là.
func images(n: int) -> void:
	var scene := _scene
	await essai.images(n)
	if scene != _scene:
		await _jamais


## Un monde neuf avec son décor ; le héros a la compétence voulue, au rang voulu, et ce qu'il faut avant elle.
func plateau(s: int, niveau: int, muscles: Array, decor: Callable, avec := {}, arme := -1) -> void:
	var p := Plateau.new()
	p.decor = decor
	principal._change_monde(p)
	principal.interface.visible = false
	principal.interface._touches = true
	m = p
	h = m.heros
	Competences.automatique = false
	m.niveau = niveau
	m.xp = Puissance.seuil(niveau)
	h.fige = false
	h.competences.apprises = avec.duplicate()
	h.competences.apprises[s] = rang
	h.carrure.stats = muscles
	h.change_niveau(niveau)
	h.sculpte()
	if arme >= 0:
		h.equipe(arme)
	m.camera.menu = false
	m.camera.set_process(false)
	m.camera.lacet = 0.0
	m.camera.fov = 50.0
	h.position = Vector3(0, 0.1, 0)
	h.tourne_vers(Vector3.FORWARD)
	await images(70)


## Filme pendant `duree` secondes pendant que `jeu` appuie sur les boutons.
## cam : de, vers (décalages par rapport au héros), de2, vers2 (où ils finissent), suit (ce qu'elle suit de lui),
## champ, champ2, mou (vivacité du suivi).
func prise(duree: float, cam: Dictionary, jeu: Callable) -> void:
	_cam = cam
	_t = 0.0
	_duree = duree
	_base = h.position
	_ou = h.position
	jeu.call()
	for i in roundi(duree * IPS):
		RenderingServer.render_loop_enabled = _k % _un_sur == 0
		if RenderingServer.render_loop_enabled:
			await RenderingServer.frame_post_draw
			get_viewport().get_texture().get_image().save_jpg("%s/%s/%04d.jpg" % [DOSSIER, _nom, _k / _un_sur], 0.95)
		else:
			await get_tree().process_frame
		_k += 1
	_scene += 1
	RenderingServer.render_loop_enabled = false
	_cam = {}
	h.entree = Vector2.ZERO
	h.saut_tenu = false
	h.bouton_frappe = false


func _process(dt: float) -> void:
	if _cam.is_empty():
		return
	_t += dt
	var u := smoothstep(0.0, 1.0, clampf(_t / _duree, 0.0, 1.0))
	var suit: Vector3 = _cam.get("suit", Vector3.ONE)
	_ou = _ou.lerp(_base + (h.vue() - _base) * suit, 1.0 - exp(-float(_cam.get("mou", 7.0)) * dt))
	var de: Vector3 = _cam.de
	var vers: Vector3 = _cam.vers
	de = de.lerp(_cam.get("de2", de), u)
	vers = vers.lerp(_cam.get("vers2", vers), u)
	var c := m.camera
	c.look_at_from_position(_ou + de, _ou + vers)
	c.fov = lerpf(_cam.get("champ", 50.0), _cam.get("champ2", _cam.get("champ", 50.0)), u)
	c._tremble = maxf(0.0, c._tremble - dt * 1.9)
	var a := c._tremble * c._tremble * 0.45
	c.h_offset = randf_range(-1, 1) * a
	c.v_offset = randf_range(-1, 1) * a


# --- Les boutons, notés pour être montrés par-dessus le film ------------------------------

func _note(quoi: String, pas: int) -> void:
	_gestes.append([quoi, snappedf(_k / float(IPS), 0.01), snappedf((_k + pas * 0.5) / IPS, 0.01)])


func casse(tenu := 6) -> void:
	_note("CASSER", tenu)
	h.bouton_frappe = true
	await images(tenu)
	h.bouton_frappe = false


func saute(tenu := 6) -> void:
	_note("SAUT", tenu)
	h.veut_sauter = true
	h.saut_tenu = tenu > 10
	await images(tenu)
	h.saut_tenu = false


func pouvoir(p: int, nom: String) -> void:
	_note(nom, 8)
	h.pouvoirs.remplis(p)
	h.lance_pouvoir(p)


func court() -> void:
	_note("SPRINT", 10)
	h.endurance = 1.0
	h.entree = Vector2(0, -1)
	h.bascule_turbo()


func jusqua(quand: Callable, n := 400) -> void:
	for i in n:
		if quand.call():
			return
		await images(1)


# --- Destruction --------------------------------------------------------------------

func _rot() -> void:
	await plateau(S.ROT, 14, [5, 4, 4], func(p) -> void:
		for x in range(-4, 5):
			for z in 4:
				p.soldat(x * 1.5 + 0.4 * (z % 2), -5.0 - z * 2.6)
		for k in 6:
			p.pose("caisse", -6.0 + k * 2.4, -16.5, k)
		p.maison(-14, -20)
		p.maison(14, -20))
	await prise(3.6, {"de": Vector3(5.5, 4.6, 7.5), "vers": Vector3(-0.6, 0.8, -5.0), "de2": Vector3(6.5, 5.4, 8.5), "suit": Vector3.ZERO}, func() -> void:
		await images(22)
		pouvoir(0, "ROT"))


func _elan() -> void:
	await plateau(S.ELAN, 16, [5, 3, 0], func(p) -> void:
		for k in 5:
			p.maison(0.0, -5.6 - k * 7.6, M.BOIS, 2, 5, 3, false))
	await prise(5.0, {"de": Vector3(9.5, 4.0, 5.0), "vers": Vector3(0, 1.4, -3.0), "mou": 4.0}, func() -> void:
		await images(20)
		for k in 6:
			_note("CASSER", 1)
			var g: Array = _gestes[-1]
			h.bouton_frappe = true
			await jusqua(func() -> bool: return h.charge >= 0.99)
			h.bouton_frappe = false
			g[2] = snappedf(_k / float(IPS), 0.01)
			g.append(true)
			await images(26)
			h.entree = Vector2(0, -1)
			await images(28)
			h.entree = Vector2.ZERO
			await images(3))


func _boule() -> void:
	await plateau(S.BOULE, 18, [6, 4, 4], func(p) -> void:
		for k in 4:
			p.pose("caisse", 0.5 * (k % 2), -6.0 - k * 1.6, k)
			p.pose("cloture", 0, -13.0 - k * 1.6)
		for k in 6:
			p.mur(0, -20.0 - k * 5.0), {S.ROT: 1})
	await prise(2.7 if rang == 1 else 3.2, {"de": Vector3(12.5, 4.4, 2.0), "vers": Vector3(0, 1.5, -5.0), "mou": 9.0}, func() -> void:
		await images(20)
		pouvoir(1, "COUP DE BOULE"))


func _plongeon() -> void:
	await plateau(S.PLONGEON, 20, [6, 4, 4], func(p) -> void:
		p.maison(0, 0, M.BRIQUE, 5, 4, 3, false)
		for a in 3:
			for k in 8 + a * 5:
				var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / (8 + a * 5)) * (2.2 + a * 2.2)
				if d.z < 3.5:
					p.soldat(d.x, d.z - 10.0)
		for k in 9:
			p.pose("caisse", -8.0 + k * 2.0, -18.5, k), {S.ELAN: 1, S.DOUBLE: 1})
	h.position = Vector3(0, 8.2, -0.8)
	await images(40)
	await prise(3.8, {"de": Vector3(20.0, 2.0, 4.0), "vers": Vector3(0, -3.5, -5.0), "de2": Vector3(17.0, 5.5, 3.0), "vers2": Vector3(0, 0.0, -3.0), "suit": Vector3(0, 0.8, 0.6), "mou": 6.0, "champ": 54.0}, func() -> void:
		await images(20)
		h.entree = Vector2(0, -0.9)
		await saute()
		await images(26)
		await saute()
		await jusqua(func() -> bool: return h.position.z < -9.5, 60)
		h.entree = Vector2.ZERO
		h.velocity.x = 0.0
		h.velocity.z = 0.0
		casse())


func _onde() -> void:
	await plateau(S.ONDE, 24, [5, 4, 4], func(p) -> void:
		for k in 12:
			p.soldat(0.9 if k % 2 else -0.9, -4.0 - k * 2.3)
			if k % 2:
				p.pose("caisse", 0, -5.0 - k * 2.3, k)
		for k in 7:
			p.pose("lampadaire", -6.5, -4.0 - k * 5.0, PI / 2), {S.ELAN: 1})
	await prise(3.4, {"de": Vector3(9.0, 5.2, 6.5), "vers": Vector3(-0.6, 0.2, -7.5), "de2": Vector3(10.0, 6.2, 6.5), "vers2": Vector3(-0.6, 0.0, -10.0), "suit": Vector3.ZERO}, func() -> void:
		await images(34)
		casse())


func _toupie() -> void:
	await plateau(S.TOUPIE, 26, [6, 5, 4], func(p) -> void:
		for a in 3:
			for k in 7 + a * 5:
				var d := Vector3.FORWARD.rotated(Vector3.UP, (k + 0.5 * a) * TAU / (7 + a * 5)) * (3.2 + a * 2.0)
				if k % 3:
					p.soldat(d.x, d.z, 0, atan2(d.x, d.z))
				else:
					p.pose("caisse", d.x, d.z, k), {S.ROT: 1, S.BOULE: 1})
	await prise(4.2, {"de": Vector3(3.0, 8.0, 12.0), "vers": Vector3(0, 0.6, -0.6), "de2": Vector3(-3.0, 8.0, 12.0), "suit": Vector3.ZERO}, func() -> void:
		await images(20)
		pouvoir(2, "TOUPIE"))


func _tete() -> void:
	await plateau(S.TETE, 26, [5, 4, 4], func(p) -> void:
		for k in 5:
			p.mur(0, -20.0 - k * 8.0, M.BETON if rang == 3 else M.BRIQUE), {S.ROT: 1, S.BOULE: 1})
	await prise(4.4, {"de": Vector3(13.0, 5.0, 4.5), "vers": Vector3(0, 1.8, -5.5), "mou": 9.0}, func() -> void:
		await images(16)
		court())


func _plat() -> void:
	await plateau(S.PLAT, 33, [16, 7, 7], func(p) -> void:
		for k in 8:
			var d := Vector3.FORWARD.rotated(Vector3.UP, (k + 0.5) * TAU / 8) * 15.0
			p.maison(d.x, d.z, M.BRIQUE, 2, 4, 4)
		for k in 14:
			var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / 14) * (6.0 + 2.0 * (k % 2))
			p.soldat(d.x, d.z, 0, atan2(d.x, d.z)), {S.ROT: 1, S.BOULE: 1, S.TOUPIE: 1})
	await prise(4.4, {"de": Vector3(11.0, 18.0, 27.0), "vers": Vector3(0, 2.6, -1.0), "de2": Vector3(8.0, 17.0, 25.0), "suit": Vector3.ZERO}, func() -> void:
		await images(20)
		pouvoir(3, "PLAT DU VENTRE"))


# --- Mouvement ----------------------------------------------------------------------

func _double() -> void:
	await plateau(S.DOUBLE, 6, [2, 1, 2], func(p) -> void:
		p.maison(0, -7.5, M.BRIQUE, 3 if rang == 3 else 2, 4, 3, false))
	await prise(3.4, {"de": Vector3(12.0, 3.6, 2.0), "vers": Vector3(0, 2.4, -3.5), "suit": Vector3(0, 0.2, 0.35)}, func() -> void:
		await images(26)
		h.entree = Vector2(0, -0.35)
		await saute()
		await jusqua(func() -> bool: return h.velocity.y < 1.0)
		await saute()
		await jusqua(func() -> bool: return h.velocity.y < 3.0)
		h.entree = Vector2(0, -1)
		await images(40)
		h.entree = Vector2.ZERO)


func _eclair() -> void:
	await plateau(S.ECLAIR, 14, [3, 3, 0], func(p) -> void:
		for k in 26:
			p.pose("cloture", -5.5, 2.0 - k * 2.6, PI / 2))
	await prise(4.4, {"de": Vector3(10.5, 3.6, 2.5), "vers": Vector3(0, 1.0, -2.0), "mou": 6.0}, func() -> void:
		await images(20)
		for k in 9:
			h.entree = Vector2(0, -1)
			await jusqua(func() -> bool: return h.roulade_repos <= 0.0 and h.is_on_floor())
			_note("ROULADE", 6)
			h.roule()
			await images(4))


func _plane() -> void:
	await plateau(S.PLANE, 16, [3, 3, 3], func(p) -> void:
		p.maison(0, 1.5, M.BETON, 6, 4, 4, false)
		for k in 9:
			p.pose("botte", 2.4 if k % 2 else -2.4, -9.0 - k * 7.0, k)
		p.maison(-14, -14)
		p.maison(-15, -34, M.BRIQUE, 3)
		p.maison(-14, -54), {S.DOUBLE: 1})
	h.position = Vector3(0, 9.8, 0.4)
	await images(40)
	await prise(4.6, {"de": Vector3(9.5, 1.6, 6.5), "vers": Vector3(0, 0.2, -3.5), "mou": 9.0}, func() -> void:
		await images(16)
		h.entree = Vector2(0, -1)
		await saute()
		await images(16)
		await saute(400))


func _triple() -> void:
	await plateau(S.TRIPLE, 18, [3, 3, 3], func(p) -> void:
		p.maison(0, -9.0, M.BRIQUE, 9 if rang == 3 else 5, 4, 4, false), {S.DOUBLE: 1})
	h.position.x = 0.8  # Face à un créneau vide.
	await images(5)
	await prise(4.0, {"de": Vector3(17.0, 5.5, 5.0), "vers": Vector3(0, 4.5, -4.0), "suit": Vector3(0, 0.75, 0.35), "mou": 5.0}, func() -> void:
		await images(20)
		await saute()
		for k in 2 if rang == 1 else 4:
			await jusqua(func() -> bool: return h.velocity.y < 1.0)
			await saute()
		await jusqua(func() -> bool: return h.velocity.y < 5.0)
		h.entree = Vector2(0, -1)
		await images(50)
		h.entree = Vector2.ZERO)


func _grande() -> void:
	await plateau(S.GRANDE, 22, [4, 4, 4], func(p) -> void:
		for k in 14:
			p.pose("cloture", -5.5, 2.0 - k * 2.6, PI / 2)
		for x: float in [-1.6, 0.0, 1.6]:
			p.soldat(x, -28.0), {S.ECLAIR: 1})
	await prise(2.5, {"de": Vector3(12.0, 4.2, -1.0), "vers": Vector3(0, 0.8, -6.5), "suit": Vector3(0, 0, 0.4)}, func() -> void:
		await images(4)
		for k in 9:  # Une rafale lui passe dessus pendant qu'il roule.
			m.projectiles.tire(Vector3(-0.8 + 0.8 * (k % 3), 1.0, -27.0 - 0.7 * k), Vector3(0, 0, 34), false)
		await images(16)
		h.entree = Vector2(0, -1)
		await images(12)
		_note("ROULADE", 8)
		h.roule()
		await images(34)
		h.entree = Vector2.ZERO)


func _fusee() -> void:
	await plateau(S.FUSEE, 30, [4, 4, 4], func(p) -> void:
		p.maison(0, 1.5, M.BETON, 5, 4, 4, false)
		for k in 16:
			p.pose("botte", 2.4 if k % 2 else -2.4, -9.0 - k * 7.0, k)
		for k in 6:
			p.maison(-15, -14.0 - k * 19.0, M.BRIQUE if k % 2 else M.BOIS, 2 + k % 2), {S.DOUBLE: 1, S.PLANE: 1})
	h.position = Vector3(0, 8.2, 0.4)
	await images(40)
	await prise(5.0, {"de": Vector3(9.5, 1.6, 7.0), "vers": Vector3(0, 0.2, -4.5), "mou": 10.0, "champ2": 58.0}, func() -> void:
		await images(16)
		h.entree = Vector2(0, -1)
		await saute()
		await images(16)
		await saute(400))


func _fulgurant() -> void:
	await plateau(S.FULGURANT, 46 if rang == 3 else 24, [5, 5, 8], func(p) -> void:
		for k in 30:
			p.pose("cloture", -5.5, -2.0 - k * 3.6, PI / 2)
		if rang == 3:
			for k in 8:
				p.mur(0, -28.0 - k * 9.0, M.ACIER, 4)
		else:
			for k in 10:
				p.pose("caisse", 0.6 * (k % 3 - 1), -26.0 - k * 6.0, k), {S.ECLAIR: 1, S.GRANDE: 1}, Puissance.Arme.ENCLUME)
	await prise(4.4, {"de": Vector3(12.0, 4.6, 5.5), "vers": Vector3(0, 1.8, -6.0), "mou": 10.0, "champ2": 60.0}, func() -> void:
		await images(14)
		court())


# --- Cataclysme ---------------------------------------------------------------------

func _quartier(p, x := 15.0, n := 7) -> void:
	for k in n:
		for s: float in [-1.0, 1.0]:
			p.maison(s * x, -12.0 - k * 17.0, [M.BRIQUE, M.BETON][k % 2], 3 + (k * 3) % 5, 5, 5, k % 2 == 0)


func _vol() -> void:
	await plateau(S.VOL, 56, [12, 12, 12], func(p) -> void: _quartier(p), {S.DOUBLE: 1})
	await prise(5.4, {"de": Vector3(5.5, 1.5, 11.0), "vers": Vector3(0, 2.6, -4.0), "de2": Vector3(6.0, 4.0, 11.0), "vers2": Vector3(0, 1.4, -4.0), "mou": 16.0, "champ2": 66.0}, func() -> void:
		await images(16)
		h.veut_sauter = true
		_note("SAUT", 54)
		h.saut_tenu = true
		await images(54)
		h.saut_tenu = false
		h.entree = Vector2(0, -1)
		await images(200))


func _colosse() -> void:
	await plateau(S.COLOSSE, 57, [16, 10, 8], func(p) -> void:
		p.maison(0, -7.0, M.BRIQUE, 4, 4, 4)
		for k in 3:
			p.maison(-13.0 + 13.0 * k, -44.0, M.BETON, 4, 5, 5, false), {S.VOL: 1})
	h.position = Vector3(0, 0.1, -1.6)
	await images(30)
	await prise(5.0, {"de": Vector3(15.0, 7.0, 16.0), "vers": Vector3(-1.0, 4.5, -7.0), "vers2": Vector3(-1.0, 3.5, -16.0), "suit": Vector3.ZERO, "champ": 54.0}, func() -> void:
		await images(20)
		_note("SOULEVER", 8)
		h.fardeau._cherche()
		h.fardeau.souleve()
		await jusqua(func() -> bool: return h.fardeau.tient())
		await images(66)
		_note("JETER", 8)
		h.fardeau.jette())


func _supersonique() -> void:
	await plateau(S.SUPERSONIQUE, 56, [10, 10, 14], func(p) -> void: _quartier(p, 21.0, 14), {S.VOL: 1})
	await essai._decolle_ici(h)
	h.position = Vector3(0, 13, 6)
	h.velocity = Vector3.ZERO
	h.entree = Vector2(0, -1)
	await images(30)
	await prise(2.9, {"de": Vector3(3.0, 3.6, 10.0), "vers": Vector3(0, 0.4, -6.0), "mou": 26.0, "champ": 52.0, "champ2": 74.0}, func() -> void:
		await images(28)
		_note("TURBO", 8)
		h.bascule_turbo()
		await images(300))


func _meteore() -> void:
	await plateau(S.METEORE, 58, [12, 14, 8], func(p) -> void:
		for k in 8:
			var d := Vector3.FORWARD.rotated(Vector3.UP, (k + 0.5) * TAU / 8) * 21.0
			p.maison(d.x, d.z - 30.0, M.BRIQUE, 3, 4, 4), {S.VOL: 1})
	await _pique(26.0 if rang == 1 else 12.0)


func _comete() -> void:
	await plateau(S.COMETE, 60, [14, 14, 8], func(p) -> void:
		for a in 2:
			for k in 8 + 6 * a:
				var d := Vector3.FORWARD.rotated(Vector3.UP, (k + 0.5) * TAU / (8 + 6 * a)) * (24.0 + 15.0 * a)
				if absf(d.x) < 40.0 and d.z < 26.0:
					p.maison(d.x, d.z - 40.0, M.BETON if a else M.BRIQUE, 3 + a, 4, 4, a == 0), {S.VOL: 1, S.METEORE: 1})
	await _pique(120.0)


## Il se laisse tomber, la tête la première.
func _pique(alt: float) -> void:
	var ici := Vector3(0, 0, -30.0 if alt < 60.0 else -40.0)
	await essai._decolle_ici(h)
	h.position = ici + Vector3.UP * alt
	h.velocity = Vector3.ZERO
	await images(75)
	var loin := 1.0 if alt < 60.0 else 1.55
	var cam := {"de": Vector3(16, 15, 44) * loin, "vers": Vector3(0, 7.0, 0), "de2": Vector3(11, 19, 40) * loin, "vers2": Vector3(0, 1.0, 0), "suit": Vector3.ZERO, "champ": 56.0}
	await prise(4.6, cam, func() -> void:
		_base = ici
		_ou = ici
		await images(18)
		casse(8))


func _demenageur() -> void:
	await plateau(S.DEMENAGEUR, 59, [16, 10, 8], func(p) -> void:
		p.maison(0, -7.0, M.BRIQUE, 4, 4, 4)
		for k in 6:
			p.maison(-15.0 if k % 2 else 15.0, -38.0 - k * 11.0, M.BETON, 3 + k % 3, 5, 5, false)
		for k in 21:
			p.soldat(-3.6 + 1.2 * (k % 7), -52.0 - 2.0 * (k / 7))
		p.maison(0, -84.0, M.BETON, 7, 5, 5, false), {S.VOL: 1, S.COLOSSE: 3})
	h.position = Vector3(0, 0.1, -1.6)
	await images(30)
	h.fardeau._cherche()
	h.fardeau.souleve()
	await jusqua(func() -> bool: return h.fardeau.tient())
	await images(50)
	await prise(4.2, {"de": Vector3(19.0, 14.0, 17.0), "vers": Vector3(-1.0, 4.0, -18.0), "de2": Vector3(21.0, 15.0, -8.0), "vers2": Vector3(-1.0, 2.0, -58.0), "suit": Vector3.ZERO, "champ": 58.0}, func() -> void:
		await images(30)
		_note("JETER", 8)
		h.fardeau.jette())
