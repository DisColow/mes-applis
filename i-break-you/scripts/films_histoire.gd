class_name FilmsHistoire
extends Node3D
## Les deux films du début de l'histoire : le monde heureux jusqu'à l'arrivée de NORMA, puis la décharge, où Odile trouve
## Ibrek, le traîne à son atelier et le répare. Des recettes pour cinema.gd, comme celles de films_mission.gd : elles
## rangent tout derrière elles, qu'on les ait regardées ou passées.

const VILLAGE := Vector3(0, 0, -215)
const GRIS := Color(0.66, 0.68, 0.74)
const ROBES := [[Color("8a4fb5"), Color("19a3a3")], [Color("d9512c"), Color("f2b632")], [Color("2f7fc4"), Color("e0669a")], [Color("3d9a7c"), Color("d98ad0")], [Color("e0486a"), Color("6ec4e8")], [Color("d8863a"), Color("4c66b0")]]

var monde: Debut
var _jetables: Array[Node] = []
var _maisons: Array[Batiment] = []
var _couleurs := {}  ## Une guirlande ou un hameau lointain -> son jumeau gris.
var _mamies: Array[Habitant] = []
var _ronde := 0.0  ## La vitesse de la farandole.
var _tour := 0.0
var _t := 0.0
var _anime := Callable()  ## Ce qui bouge pendant le plan, à chaque image.
var _tarte: Node3D
var _recul: Tween  ## Odile qui se déplace pendant un plan.


func _process(dt: float) -> void:
	_t += dt
	_tour += dt * _ronde
	for k in _mamies.size():
		if _ronde > 0.0:
			var a := _tour + k * TAU / _mamies.size()
			_mamies[k].position = _sol(cos(a) * 4.2, VILLAGE.z + sin(a) * 4.2)
			_mamies[k]._modele.rotation.y = -a + PI  # Dans le sens de la marche.
			_mamies[k]._joie = 1.0
	if _anime.is_valid():
		_anime.call(dt)


func _sol(x: float, z: float, haut := 0.0) -> Vector3:
	return Vector3(x, monde.hauteur(x, z) + haut, z)


func _jetable(n: Node, chez: Node = self) -> Node:
	chez.add_child(n)
	_jetables.append(n)
	return n


func _range() -> void:
	if _recul:
		_recul.kill()
	_anime = Callable()
	_ronde = 0.0
	for n in _jetables:
		if is_instance_valid(n):
			n.queue_free()
	_jetables.clear()
	_maisons.clear()
	_mamies.clear()
	_couleurs.clear()


## Les couleurs du monde, de 0 (toutes) à 1 (aucune).
func _fadeur(f: float) -> void:
	Formes.materiau_sol().set_shader_parameter("fadeur", f)
	(monde.ambiance.sky.sky_material as ShaderMaterial).set_shader_parameter("fadeur", f)
	monde.ambiance.fog_light_color = Color(0.7, 0.87, 1.0).lerp(Color(0.8, 0.82, 0.86), f)


func _mot_en_l_air(ou: Vector3, t: String, coul: Color, taille := 1.0) -> void:
	monde.destruction.texte(ou, t, coul, taille)


# --- 1. Le monde heureux -----------------------------------------------------------

func monde_heureux(c: Cinema) -> void:
	_plante_village()
	monde.odile.visible = false
	var v := _sol(VILLAGE.x, VILLAGE.z)
	_ronde = 0.55
	# D'en haut : chaque village a sa couleur.
	c.dis("", "Il était une fois un monde où chaque village avait sa couleur.")
	await c.lis(6.0, Cinema.glisse(v + Vector3(-34, 34, 62), v + Vector3(4, 0, -34), v + Vector3(-12, 13, 32), v + Vector3(0, 1, -6)), 58.0, 52.0)
	# La place : la ronde autour de la tarte.
	c.dis("", "On y dansait. On y mangeait. Souvent les deux en même temps.")
	await c.lis(5.0, Cinema.glisse(v + Vector3(7.6, 1.5, 8.6), v + Vector3(-0.5, 1.6, 0), v + Vector3(-2.6, 2.3, 9.8), v + Vector3(0.2, 1.5, 0)), 52.0)
	# La dispute annuelle.
	if not c.passe:
		_ronde = 0.0
		var cote := [Vector3(-1.75, 0, 0.35), Vector3(1.75, 0, 0.35)]
		for k in _mamies.size():
			var ici: Vector3 = cote[k] if k < 2 else Vector3(-4.6 + k * 1.85, 0, -4.2)
			_mamies[k].position = _sol(v.x + ici.x, v.z + ici.z)
			_mamies[k]._joie = 0.0
		_anime = func(_dt: float) -> void:
			for k in _mamies.size():
				_mamies[k]._modele.rotation.y = [-PI / 2, PI / 2][k] if k < 2 else PI
				_mamies[k]._joie = (0.5 + 0.5 * sin(_t * 3.0 + PI * k)) if k < 2 else 0.0
		var querelle := func() -> void:
			var cris := ["AVEC de la cannelle !", "SANS cannelle !", "AVEC !", "SANS !"]
			for k in 4:
				await c.attends(0.7)
				if c.passe or _mamies.is_empty():
					return
				var m := _mamies[k % 2]
				m.culbuto.pousse(3.5)
				m._bulle.visible = false
				_dit(m, cris[k])
				Jeu.son("voix_josette", -4.0, 0.9 + 0.3 * (k % 2))
		querelle.call()
	c.dis("", "On ne se disputait qu'une fois par an. Pour la recette de la tarte.")
	await c.lis(4.5, Cinema.glisse(v + Vector3(0.8, 1.7, 7.4), v + Vector3(0, 1.75, 0), v + Vector3(0, 1.55, 5.9), v + Vector3(0, 1.7, 0)), 50.0, 46.0, 1.8)
	if not c.passe:
		_anime = Callable()
		for m in _mamies:
			_tait(m)
		_ronde = 0.55
	c.dis("", "Et puis on en reprenait une part. Tout le monde vivait heureux, en harmonie…")
	await c.lis(4.5, Cinema.glisse(v + Vector3(-9.5, 1.0, 9.0), v + Vector3(1, 3.0, -2), v + Vector3(-9.8, 1.6, 9.6), v + Vector3(1, 5.0, -4)), 60.0)
	# Jusqu'au jour où…
	if not c.passe:
		_ronde = 0.12
		Jeu._musique.volume_db = -60.0
		_flotte()
		_anime = func(_dt: float) -> void: _fadeur(minf(0.35, _t * 0.12))
		_t = 0.0
	c.dis("", "… jusqu'au jour où.")
	await c.lis(4.5, Cinema.glisse(v + Vector3(-1.5, 1.3, 8.2), v + Vector3(0.5, 5.0, -14), v + Vector3(-1.5, 0.9, 9.4), v + Vector3(1.0, 15.0, -24)), 62.0, 68.0, 1.2)
	if not c.passe:
		_ronde = 0.0
		for m in _mamies:
			m.culbuto.pousse(4.0)
			_dit(m, "?")
		Jeu.son("alarme", -7.0, 0.65)
	c.dis("norma", "« Bonjour. Tout ceci est à NORMA. Merci de votre compréhension. »")
	await c.lis(4.0, Cinema.glisse(v + Vector3(3.4, 1.4, 5.8), v + Vector3(-1.0, 2.4, -3), v + Vector3(4.0, 1.8, 7.2), v + Vector3(-1.2, 3.4, -5)), 60.0, 0.0, 1.0)
	# Maison après maison, la couleur s'en va.
	if not c.passe:
		for m in _mamies:
			_tait(m)
		_t = 0.0
		_anime = func(_dt: float) -> void: _fadeur(minf(1.0, 0.35 + _t * 0.2))
		var vide := func() -> void:
			await c.attends(0.5)
			for k in _maisons.size():
				if c.passe or _maisons.is_empty():
					return
				_grise(_maisons[k], c)
				await c.attends(0.36)
			for n: Node3D in _couleurs:
				if c.passe or not is_instance_valid(n):
					return
				n.visible = false
				_couleurs[n].visible = true
				Jeu.son("clic", -10.0, 0.6)
				await c.attends(0.12)
		vide.call()
	c.dis("", "NORMA a pris les couleurs. Elle a laissé le loyer.")
	await c.lis(6.0, Cinema.glisse(v + Vector3(-1.0, 7.5, 21), v + Vector3(0, 1.5, -4), v + Vector3(-3.0, 9.5, 25), v + Vector3(0, 1.5, -5)), 56.0, 0.0, 4.2)
	# Il reste une tarte.
	if not c.passe:
		_anime = Callable()
		_fadeur(1.0)
		for k in _mamies.size():
			_mamies[k].position = _sol(v.x + (k - 2.5) * 1.9, v.z - 4.8)
			_mamies[k]._joie = 0.0
		_mamies[0].position = _sol(v.x - 0.5, v.z + 2.2)
		_mamies[0]._modele.rotation.y = 0.0
	c.dis("", "Et tout ce qui avait encore une couleur, elle l'a jeté à la décharge.")
	var t := v + Vector3(0, 1.45, 0)
	if not c.passe:
		var emporte := func() -> void:
			await c.attends(1.7)
			if c.passe or not is_instance_valid(_tarte):
				return
			_mot_en_l_air(t + Vector3(0, 1.2, 0), "CONFISQUÉ !", Color(0.95, 0.35, 0.3), 1.0)
			Jeu.son("aspire", -4.0, 1.2)
			_tarte.create_tween().tween_property(_tarte, "position:y", 16.0, 1.1).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
		emporte.call()
	await c.lis(4.6, Cinema.glisse(t + Vector3(1.4, 0.9, 3.8), t, t + Vector3(1.8, 0.7, 5.2), t + Vector3(0, 0.5, 0)), 46.0, 0.0, 3.0)
	await c.noir(0.5)
	_range()
	_fadeur(0.0)
	monde.odile.visible = true
	Jeu.regle_sourdine(0.0)


## Une bulle, sans compter dans les trois que le jeu s'autorise.
func _dit(m: Habitant, t: String) -> void:
	m.dit(t)


func _tait(m: Habitant) -> void:
	if m._bulle.visible:
		m._bulle_t = 0.0


func _plante_village() -> void:
	var r := RandomNumberGenerator.new()
	r.seed = 8
	var murs := [Color(1.0, 0.72, 0.42), Color(0.55, 0.82, 0.98), Color(1.0, 0.9, 0.5), Color(0.98, 0.62, 0.7), Color(0.66, 0.9, 0.6), Color(0.8, 0.7, 0.98), Color(1.0, 0.8, 0.62)]
	var toits := [Color(0.9, 0.3, 0.28), Color(0.95, 0.55, 0.2), Color(0.3, 0.6, 0.8), Color(0.55, 0.35, 0.75), Color(0.92, 0.4, 0.45), Color(0.98, 0.7, 0.25), Color(0.25, 0.65, 0.55)]
	for k in 7:  # Un cercle de maisons, ouvert vers la caméra.
		var a := -PI / 2 + (k - 3) * 0.62
		var b := Batiment.new()
		b.monde = monde
		b.position = _sol(VILLAGE.x + cos(a) * 14.5, VILLAGE.z + sin(a) * 13.0)
		_jetable(b)
		b.genere(4 if k % 2 else 5, 4, 2 + k % 2, Batiment.Mat.BOIS, murs[k], toits[k], true, r)
		b.finalise()
		_maisons.append(b)
	for q: Array in [[-26, -38, 0.0], [28, -44, 0.58], [-2, -62, 0.78], [-44, -68, 0.33], [44, -72, 0.12]]:  # Les villages voisins, chacun la sienne.
		var hue: float = q[2]
		_a_griser(_hameau_au_loin.bind(hue, r.randi()), _sol(VILLAGE.x + q[0], VILLAGE.z + q[1]))
	for k in 4:
		var a := -PI / 2 + (k - 1.5) * 0.9
		_a_griser(_guirlande.bind(k), _sol(VILLAGE.x, VILLAGE.z), -a - PI / 2)
	# La table, et la tarte : grande comme une roue de camion.
	_jetable(Formes.new().cylindre(1.0, 1.15, 0.9, Vector3.UP * 0.45, Color(1.0, 0.97, 0.92), Vector3.ZERO, 14).cylindre(1.35, 1.35, 0.12, Vector3.UP * 0.96, Color(0.97, 0.4, 0.42), Vector3.ZERO, 16).noeud())
	_jetables[-1].position = _sol(VILLAGE.x, VILLAGE.z)
	var f := Formes.new().lisse().cylindre(0.85, 1.05, 0.3, Vector3.UP * 0.15, Color(0.93, 0.68, 0.34), Vector3.ZERO, 14).cylindre(0.92, 0.92, 0.06, Vector3.UP * 0.31, Color(1.0, 0.45, 0.35), Vector3.ZERO, 14)
	for k in 13:
		var a := k * 2.39996
		var d := 0.24 * sqrt(float(k))
		f.boule(Vector3(0.15, 0.11, 0.15), Vector3(cos(a) * d, 0.37, sin(a) * d), Color(0.96, 0.22, 0.3), 7, 4)
	_tarte = f.noeud()
	_jetable(_tarte)
	_tarte.position = _sol(VILLAGE.x, VILLAGE.z, 1.02)
	for k in ROBES.size():
		var m := Habitant.new()
		m.monde = monde
		m.teintes = ROBES[k]
		m.position = _sol(VILLAGE.x + k, VILLAGE.z)
		_jetable(m)
		_mamies.append(m)
	for k in 3:  # Trois chats font la queue pour la tarte.
		var chat := Chaton.cree([Chaton.Robe.ROUX, Chaton.Robe.NUIT, Chaton.Robe.NEIGE][k])
		chat.position = _sol(VILLAGE.x + 6.4, VILLAGE.z + 2.4 - k * 1.3)
		chat.rotation.y = PI / 2
		chat.scale = Vector3.ONE * 1.25
		_jetable(chat)
	for k in 16:
		var a := k * 2.39996
		var o := Objet.cree("arbre" if k % 4 else "sapin")
		o.position = _sol(VILLAGE.x + cos(a) * (23.0 + k * 0.7), VILLAGE.z + sin(a) * (23.0 + k * 0.7))
		if o.position.z > VILLAGE.z + 6.0 and absf(o.position.x) < 16.0:  # Pas devant la caméra.
			o.free()
			continue
		_jetable(o)


## Construit deux fois la même chose, en couleur et en gris : le jour venu, on échange.
func _a_griser(dessine: Callable, ou: Vector3, cap := 0.0) -> void:
	var deux: Array[Node3D] = []
	for gris: bool in [false, true]:
		var f := Formes.new()
		dessine.call(f)
		if gris:
			for i in f._couleurs.size():
				f._couleurs[i] = _fane(f._couleurs[i])
		var n := f.noeud()
		n.position = ou
		n.rotation.y = cap
		n.visible = not gris
		_jetable(n)
		deux.append(n)
	_couleurs[deux[0]] = deux[1]


static func _fane(c: Color) -> Color:
	var l := lerpf(c.get_luminance(), 0.66, 0.35)
	return Color(l * 0.97, l, l * 1.06)


func _hameau_au_loin(f: Formes, hue: float, graine: int) -> void:
	var r := RandomNumberGenerator.new()
	r.seed = graine
	for k in 9:
		var a := k * 2.39996
		var p := Vector3(cos(a), 0, sin(a)) * (2.0 + 3.1 * sqrt(float(k)))
		var h := r.randf_range(2.4, 4.0)
		var b := Basis(Vector3.UP, r.randf() * TAU)
		f.boite(Vector3(3.4, h, 3.4), p + Vector3.UP * h * 0.5, Color.from_hsv(hue, 0.35, 1.0), b.get_euler())
		f.cylindre(3.0, 0.1, 2.3, p + Vector3.UP * (h + 1.1), Color.from_hsv(hue, 0.75, 0.95), (b * Basis(Vector3.UP, PI / 4)).get_euler(), 4)


func _guirlande(f: Formes, rang: int) -> void:
	for k in 15:
		var u := k / 14.0 * 2.0 - 1.0
		var p := Vector3(u * 7.0, 5.0 + 1.5 * u * u, 8.6)
		f.boite(Vector3(1.05, 0.05, 0.05), p, Color(0.35, 0.26, 0.4), Vector3(0, 0, 0.42 * u))
		var c := Color.from_hsv(fposmod(k * 0.17 + rang * 0.31, 1.0), 0.68, 1.0)
		f.cylindre(0.0, 0.3, 0.62, p + Vector3.DOWN * 0.36, c, Vector3.ZERO, 3)


func _flotte() -> void:
	for p: Array in [[4, 30, -62, 1.0], [-30, 42, -96, 1.0], [36, 48, -108, 1.1], [-8, 60, -140, 1.2]]:
		var d := Dirigeable.new()
		d.position = VILLAGE + Vector3(p[0], p[1], p[2])
		d.vitesse = Vector3(0, 0, 5.5)
		d.rotation.y = PI
		d.scale = Vector3.ONE * p[3]
		_jetable(d)


## Une maison perd sa couleur d'un coup, tressaute, et reçoit sa plaque.
func _grise(b: Batiment, c: Cinema) -> void:
	var de := b.couleurs.duplicate()
	b.reteinte(func(i: int) -> Color: return _fane(de[i]))
	var tw := b.create_tween()
	tw.tween_property(b, "scale", Vector3(1.05, 0.9, 1.05), 0.07)
	tw.tween_property(b, "scale", Vector3.ONE, 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	for k in 10:  # Ce qui s'envole, c'est elle.
		monde.destruction.debris(b.position + Vector3(randf_range(-2, 2), randf_range(1.5, 4.5), 3.0), de[randi() % de.size()], Vector3(randf_range(-1, 1), randf_range(9, 15), randf_range(0, 3)))
	Jeu.son("aspire" if randf() < 0.4 else "clic", -8.0, randf_range(0.6, 0.9))
	c.secoue(0.18)
	var l := Label3D.new()
	l.text = "LOYER\nDÛ"
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 120
	l.outline_size = 26
	l.pixel_size = 0.012
	l.modulate = Color(0.95, 0.28, 0.26)
	l.outline_modulate = Color(1, 1, 1)
	l.position = Vector3(0, 2.6, b.taille.z * 0.5 * Batiment.T + 0.3)
	l.rotation.z = randf_range(-0.2, 0.2)
	b.add_child(l)


# --- 2. La décharge, l'atelier ---------------------------------------------------------
# Odile est seule depuis deux cent douze jours. Elle parle à la montre de pépé, puis à quelqu'un qui ne répond pas, puis…
# Le grelot dit tout bas pourquoi Ibrek a été jeté, l'horloge et le tic-tac disent tout bas ce qu'il a dans le ventre :
# personne ne l'explique ici, et Odile n'en sait rien.

## Plusieurs phrases sur un même mouvement de caméra : chacune en fait un bout, puis attend qu'on touche l'écran.
func _parle(c: Cinema, qui: String, lignes: Array, duree: float, ou: Callable, fov := 50.0, pret := 0.5) -> void:
	for k in lignes.size():
		c.dis(qui, lignes[k])
		var bout := func(u: float) -> Array: return ou.call((k + u) / lignes.size())
		await c.lis(duree, bout, fov, 0.0, pret)


## Odile fouille, trouve un pied, puis tout ce qui va avec. Elle l'emporte sur une porte, et lui rend un bras et son ressort.
func trouvaille(c: Cinema) -> void:
	var h := monde.heros
	var o := monde.odile
	h._prise.visible = false
	h.met_en_scene(monde.au_sol(SolDebut.TROUVAILLE), 0.0, true)
	h.automate.eteint = true
	h.automate.montre_bras(0, false)
	if monde.reprises:
		monde.reprises.visible = false
	await _fouille(c)
	await c.noir()
	await _traine(c)
	await c.noir()
	await _repare(c)
	_range()
	h.rend_au_jeu()
	h._prise.visible = false
	o.marche = 0.0
	o._modele.rotation.x = 0.0
	monde.horloge_repart()
	if monde.reprises:
		monde.reprises.visible = true


func _fouille(c: Cinema) -> void:
	if c.passe:
		return
	var h := monde.heros
	var o := monde.odile
	var t := monde.au_sol(SolDebut.TROUVAILLE)
	var tas := _ensevelit(t)
	o.position = t + Vector3(-1.5, 0, -0.9)
	o.rotation.y = -2.0
	# Où l'on est.
	var d := Dirigeable.new()
	d.position = t + Vector3(-34, 27, -46)
	d.vitesse = Vector3(3.2, 0, 1.4)
	d.rotation.y = atan2(-d.vitesse.x, -d.vitesse.z)
	_jetable(d)
	_pluie_d_ordures(c, d)
	c.titre("LA DÉCHARGE", "Tout ce que NORMA trouve trop coloré", 2.8)
	await c.lis(3.4, Cinema.glisse(t + Vector3(-9, 9.5, 21), t + Vector3(-9, 6.0, -14), t + Vector3(-9.3, 9.2, 20), t + Vector3(-9, 7.0, -14)), 60.0, 0.0, 1.4)
	await _parle(c, "norma", [
		"« Livraison du jour : un manège, trente cerfs-volants, un facteur jovial. »",
		"« Motif : couleur. Rappel : fouiller est interdit. Sourire aussi. »"],
		3.4, Cinema.glisse(t + Vector3(-9.3, 9.2, 20), t + Vector3(-9, 7.0, -14), t + Vector3(-9.8, 8.6, 18), t + Vector3(-7, 5.0, -12)), 58.0)
	if c.passe:
		return
	# Odile creuse, et raconte sa journée.
	_anime = func(_dt: float) -> void: o._modele.rotation.x += 0.16 * sin(_t * 14.0)
	o.marche = 0.35
	var fouille := [true]
	var creuse := func() -> void:
		while fouille[0] and not c.passe:
			if Cinema.allure > 0.4:
				_jette(o.position + Vector3.UP * 0.8, Vector3(randf_range(-3.5, -1.5), randf_range(6, 8.5), randf_range(2.0, 4.5)))
				Jeu.son("clic", -9.0, randf_range(0.5, 0.9))
			await c.attends(0.42)
	creuse.call()
	await _parle(c, "odile", [
		"Jour deux cent douze. Bonjour, pépé.",
		"J'ai fouillé tout le côté nord. Un fauteuil, un frigo, un deuxième frigo.",
		"Toujours rien de toi. Pas une vis. Pas une miette de moustache."],
		3.2, Cinema.glisse(t + Vector3(-5.4, 2.0, 4.6), t + Vector3(-0.9, 1.0, -0.6), t + Vector3(-3.5, 1.4, 2.0), t + Vector3(-1.1, 1.25, -0.7)), 52.0)
	fouille[0] = false
	if c.passe:
		return
	for n in _jetables:  # Rien ne doit voler devant elle, ni devant la montre.
		if is_instance_valid(n) and n.has_meta("jete"):
			n.queue_free()
	# Elle s'arrête de creuser.
	_anime = Callable()
	o.marche = 0.0
	o._modele.rotation.x = 0.0
	await _parle(c, "odile", ["Je me demande si je cherche au bon endroit."], 3.2,
		Cinema.glisse(t + Vector3(-3.5, 1.4, 2.0), t + Vector3(-1.1, 1.25, -0.7), t + Vector3(-3.2, 1.35, 1.6), t + Vector3(-1.2, 1.3, -0.7)), 52.0, 1.0)
	if c.passe:
		return
	# La montre.
	o.rotation.y = PI * 0.8
	var montre := _montre()
	_jetable(montre, o)
	montre.position = Vector3(-0.2, 1.62, -0.62)
	_anime = func(_dt: float) -> void: montre.rotation.z = 0.16 * sin(_t * 2.1)
	var devant := -o.basis.z
	var droite := o.basis.x
	var oeil := o.position + devant * 1.9 + Vector3.UP * 1.5 - droite * 0.45
	await _parle(c, "odile", [
		"Ta montre dit encore sept heures douze. L'heure où ils t'ont pris.",
		"Je ne la remonte pas. C'est toi qui le feras, en rentrant.",
		"Tu vas rentrer, hein ?"],
		3.6, Cinema.glisse(oeil, o.position + Vector3.UP * 1.45 - droite * 0.12, oeil - devant * 0.35, o.position + Vector3.UP * 1.47 - droite * 0.12), 42.0)
	await _parle(c, "odile", ["… Voilà. Tu me réponds quand tu peux."], 3.4,
		Cinema.glisse(oeil + devant * 1.6 + Vector3.UP * 0.4, o.position + Vector3.UP * 1.3, oeil + devant * 4.0 + Vector3.UP * 1.7, o.position + Vector3.UP * 1.3), 46.0)
	if c.passe:
		return
	# Le chargement suivant lui tombe presque dessus.
	montre.visible = false
	for k in 9:
		var gros := _bricole(90 + k, 1.3)
		_jetable(gros)
		var ou := t + Vector3(-5.2 + (k % 3) * 0.9, 0.2, -3.4 - (k / 3) * 0.9)
		gros.position = ou + Vector3.UP * (14.0 + k * 1.5)
		var tw := gros.create_tween()
		tw.tween_property(gros, "position", ou, 0.62 + 0.07 * k).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_QUAD)
		tw.parallel().tween_property(gros, "rotation", Vector3(k, k * 2.0, 1.0), 0.62 + 0.07 * k)
		tw.tween_callback(func() -> void:
			c.secoue(0.45)
			Jeu.son("casse", -7.0, 0.6 + 0.05 * k)
			monde.destruction.poussiere(ou, 1.4, Color(0.85, 0.75, 0.62)))
	var peur := func() -> void:
		await c.attends(0.65)
		if not c.passe:
			o.sursaute()
			o.rotation.y = 0.5
	peur.call()
	await c.plan(1.5, Cinema.glisse(t + Vector3(2.0, 1.7, -4.2), t + Vector3(-3.2, 2.2, -2.2), t + Vector3(2.3, 1.8, -4.4), t + Vector3(-3.0, 1.6, -2.1)), 58.0)
	await _parle(c, "odile", [
		"HÉ ! Il y a quelqu'un, en dessous !",
		"… Bon. Il n'y a que moi. Mais quand même."],
		2.6, Cinema.glisse(t + Vector3(2.3, 1.8, -4.4), t + Vector3(-3.0, 1.6, -2.1), t + Vector3(1.5, 1.6, -3.4), t + Vector3(-2.0, 1.35, -1.4)), 55.0)
	if c.passe:
		return
	# Un pied.
	o.position = t + Vector3(-0.6, 0, -2.0)
	o.rotation.y = PI - 0.3
	Jeu.son("ting", -4.0, 0.7)
	await _parle(c, "odile", ["Tiens. Une chaussure."], 2.6,
		Cinema.glisse(t + Vector3(1.9, 0.75, -2.7), t + Vector3(0, 0.45, 0.1), t + Vector3(1.4, 0.65, -2.1), t + Vector3(0, 0.45, 0.2)), 44.0)
	if c.passe:
		return
	_degage_tas(tas)
	o.sursaute()
	c.secoue(0.3)
	await _parle(c, "odile", ["… Avec quelqu'un au bout."], 3.0,
		Cinema.glisse(t + Vector3(2.9, 2.3, -1.7), t + Vector3(0, 0.4, 0.9), t + Vector3(2.5, 3.0, -0.9), t + Vector3(0, 0.4, 1.0)), 52.0, 1.0)
	if c.passe:
		return
	# Elle s'approche. Un peu trop.
	o.position = t + Vector3(-1.5, 0, 1.35)
	o.rotation.y = -PI / 2
	await _parle(c, "odile", ["Monsieur ? Il vous manque un bras. Vous le saviez ?"], 3.0,
		Cinema.glisse(t + Vector3(2.4, 1.1, 2.7), t + Vector3(-0.6, 0.95, 1.4), t + Vector3(2.0, 1.05, 2.5), t + Vector3(-0.7, 1.05, 1.4)), 50.0)
	if c.passe:
		return
	o.sursaute()
	Jeu.son("alarme", -12.0, 1.2)
	_recul = create_tween()
	_recul.tween_property(o, "position", t + Vector3(-3.0, 0, 1.2), 0.35).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_BACK)
	await _parle(c, "odile", ["Des engrenages… Un automate ! C'est un soldat de NORMA !"], 2.6,
		Cinema.glisse(t + Vector3(1.9, 1.75, 2.3), t + Vector3(-2.6, 1.0, 1.2), t + Vector3(1.4, 1.65, 2.1), t + Vector3(-2.8, 1.1, 1.2)), 46.0)
	if c.passe:
		return
	# Toc, toc.
	o.position = t + Vector3(-1.2, 0, 1.0)
	var toque := func() -> void:
		await c.attends(0.5)
		for k in 3:
			if c.passe:
				return
			o._culbuto.pousse(-2.2)
			Jeu.son("sol", 0.0, 1.5)
			_mot_en_l_air(t + Vector3(-0.1, 1.5 + 0.15 * k, 1.0), "TOC !", Color(1, 0.85, 0.4), 0.55)
			await c.attends(0.34)
	c.dis("odile", "Pourtant, leurs soldats sont vides. On tape dessus, ça fait gling.")
	var torse := Cinema.glisse(t + Vector3(2.3, 1.5, 0.0), t + Vector3(-0.6, 1.1, 1.1), t + Vector3(1.9, 1.4, 0.2), t + Vector3(-0.6, 1.1, 1.1))
	await c.lis(3.0, func(u: float) -> Array: return torse.call(u * 0.5), 50.0)
	toque.call()
	c.dis("odile", "Toi, tu fais toc. Pourquoi est-ce que tu fais toc ?")
	await c.lis(3.0, func(u: float) -> Array: return torse.call(0.5 + u * 0.5), 50.0, 0.0, 1.5)
	if c.passe:
		return
	# Ce qu'il a dans la main.
	var main: Vector3 = (h.automate._cotes[1].main as Node3D).global_position
	var grelot := _grelot()
	_jetable(grelot)
	grelot.position = main + Vector3(0, 0.12, 0)
	var vu := main + Vector3(0, 0.1, 0)
	o.position = t + Vector3(signf(main.x - t.x) * 2.7, 0, 1.9)
	o.rotation.y = PI / 2 if main.x > t.x else -PI / 2
	var cote := signf(main.x - t.x)
	Jeu.son("ting", -6.0, 1.7)
	await _parle(c, "odile", [
		"Et ça, dans ta main ? Tu le serres drôlement fort…",
		"Un grelot. Un grelot de chat."],
		3.0, Cinema.glisse(vu + Vector3(cote * 0.9, 0.95, -1.5), vu, vu + Vector3(cote * 0.45, 0.75, -0.85), vu), 40.0)
	if c.passe:
		return
	o.position = t + Vector3(-1.2, 0, 1.5)
	o.rotation.y = -PI / 2
	await _parle(c, "odile", [
		"On t'a cassé, on t'a jeté, et toi, tu n'as pas lâché ton grelot.",
		"Est-ce qu'un méchant ferait ça ? … Je n'en sais rien.",
		"Et si tu te réveilles, et que tu casses tout ?"],
		3.4, Cinema.glisse(t + Vector3(1.8, 0.9, 2.5), t + Vector3(-0.6, 1.0, 1.5), t + Vector3(1.3, 1.1, 2.3), t + Vector3(-0.8, 1.25, 1.5)), 50.0)
	if c.passe:
		return
	# Elle s'en va. Presque.
	o.rotation.y = PI / 2
	o.marche = 0.4
	_recul = create_tween()
	_recul.tween_property(o, "position", t + Vector3(-4.6, 0, 1.9), 2.6)
	var part := Cinema.glisse(t + Vector3(2.7, 1.25, 2.1), t + Vector3(-1.6, 0.95, 1.5), t + Vector3(2.3, 1.15, 2.0), t + Vector3(-2.6, 1.0, 1.6))
	await _parle(c, "odile", ["Non. On ne ramène pas un soldat chez soi. Pépé dirait non."], 2.8, func(u: float) -> Array: return part.call(u * 0.7), 50.0, 2.2)
	o.marche = 0.0
	if c.passe:
		return
	Jeu.son("ting", -9.0, 1.7)  # Le vent, dans le grelot.
	await c.plan(1.3, func(u: float) -> Array: return part.call(0.7 + 0.3 * u), 50.0)
	if c.passe:
		return
	o.rotation.y = -PI / 2
	var retour := o.position + Vector3.UP * 1.6
	await _parle(c, "odile", ["… Pépé dirait oui. Il ramenait même des pigeons."], 3.0,
		Cinema.glisse(retour + Vector3(2.3, 0.1, 0.5), retour, retour + Vector3(1.9, 0.05, 0.4), retour), 42.0)
	if not c.passe:
		o.position = t + Vector3(-1.2, 0, 1.5)
		o.sursaute()
		Jeu.son("pret", -5.0, 1.2)
	await _parle(c, "odile", ["D'accord. Je t'emmène. Mais je garde un marteau."], 2.2, func(_u: float) -> Array: return [t + Vector3(0.35, 1.7, 1.9), o.position + Vector3.UP * 1.65], 40.0)
	for n in tas:
		if is_instance_valid(n):
			n.queue_free()


## La montre de pépé, arrêtée à sept heures douze, au bout de sa chaîne. Le cadran regarde vers -z.
func _montre() -> Node3D:
	var n := Node3D.new()
	var or_ := Color(1.0, 0.76, 0.26)
	var plat := Vector3(PI / 2, 0, 0)
	var f := Formes.new().lisse()
	f.cylindre(0.2, 0.2, 0.07, Vector3(0, -0.3, 0), or_, plat, 18)
	f.cylindre(0.165, 0.165, 0.08, Vector3(0, -0.3, -0.002), Color(1.0, 0.97, 0.88), plat, 18)
	f.cylindre(0.035, 0.035, 0.06, Vector3(0, -0.08, 0), or_, Vector3.ZERO, 8)
	f.lisse(false)
	for k in 12:
		var a := k * TAU / 12.0
		f.boite(Vector3(0.012, 0.03 if k % 3 else 0.045, 0.01), Vector3(-sin(a) * 0.135, -0.3 + cos(a) * 0.135, -0.045), Color(0.3, 0.2, 0.3), Vector3(0, 0, a))
	for q: Array in [[TAU * 7.2 / 12.0, 0.08, 0.022], [TAU * 12.0 / 60.0, 0.12, 0.015]]:  # Vue de face, une aiguille tourne vers les -x.
		f.boite(Vector3(q[2], q[1], 0.012), Vector3(-sin(q[0]) * q[1] * 0.5, -0.3 + cos(q[0]) * q[1] * 0.5, -0.052), Color(0.14, 0.1, 0.2), Vector3(0, 0, q[0]))
	for k in 9:
		f.boite(Vector3(0.022, 0.04, 0.012), Vector3(0, -0.03 + k * 0.045, 0), or_.darkened(0.15 * (k % 2)), Vector3(0, PI / 2 * (k % 2), 0))
	n.add_child(f.noeud())
	return n


## Un grelot de chat, sur un bout de ruban rouge.
func _grelot() -> Node3D:
	var f := Formes.new()
	f.boite(Vector3(0.5, 0.05, 0.09), Vector3(0, 0.05, 0), Color(0.92, 0.2, 0.28), Vector3(0, 0.3, 0.12))
	f.lisse().boule(Vector3.ONE * 0.13, Vector3(0, 0.13, 0), Color(1.0, 0.8, 0.25), 12, 8).lisse(false)
	f.boite(Vector3(0.02, 0.05, 0.16), Vector3(0, 0.2, -0.04), Color(0.3, 0.2, 0.15))
	return f.noeud()


## Un objet de la décharge, seul.
func _bricole(graine: int, taille := 1.0) -> MeshInstance3D:
	var r := RandomNumberGenerator.new()
	r.seed = graine
	var f := Formes.new()
	Debut.dechet(f, r, Transform3D(Basis().scaled(Vector3.ONE * taille), Vector3.ZERO))
	return f.noeud()


## Il est dessous ; un seul pied dépasse.
func _ensevelit(t: Vector3) -> Array[Node3D]:
	var l: Array[Node3D] = []
	for p: Array in [[-0.5, 0.75, 1.0, 0.9], [0.55, 0.7, 1.1, 0.9], [0.0, 0.95, 1.7, 1.1], [-0.8, 0.4, 2.1, 1.0], [0.8, 0.45, 2.2, 1.0], [0.1, 0.35, 2.9, 1.2], [1.1, 0.1, 1.3, 0.9], [-1.15, 0.1, 1.4, 0.9]]:
		var n := _bricole(31 + l.size() * 7, p[3])
		n.position = t + Vector3(p[0], p[1], p[2])
		n.rotation = Vector3(0.4 * sin(l.size() * 2.0), l.size() * 1.3, 0.5 * cos(l.size() * 3.0))
		_jetable(n)
		l.append(n)
	return l


func _degage_tas(l: Array[Node3D]) -> void:
	Jeu.son("casse", -5.0, 0.8)
	for k in l.size():
		var n := l[k]
		var dehors := Vector3(-1.0 if k % 2 else 1.0, 0, 0.5) * (5.0 + k * 0.4)
		var tw := n.create_tween()
		tw.tween_property(n, "position", n.position + dehors * 0.5 + Vector3.UP * 2.6, 0.24).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_QUAD)
		tw.parallel().tween_property(n, "rotation", n.rotation + Vector3(3, 1, 4), 0.5)
		tw.tween_property(n, "position", n.position + dehors + Vector3.UP * 0.1, 0.3).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_QUAD)


func _jette(de: Vector3, v: Vector3) -> void:
	var n := _bricole(randi(), 0.55)
	n.set_meta("jete", true)
	n.position = de
	_jetable(n)
	var tw := n.create_tween()
	tw.tween_method(func(t: float) -> void:
		n.position = de + v * t + Vector3.DOWN * 9.0 * t * t
		n.rotation = Vector3(t * 7.0, t * 4.0, t * 5.0), 0.0, 1.3, 1.3)
	tw.tween_callback(n.queue_free)


func _pluie_d_ordures(c: Cinema, d: Dirigeable) -> void:
	for k in 22:
		if c.passe or not is_instance_valid(d):
			return
		_jette(d.trappe() + Vector3(randf_range(-1, 1), 0, randf_range(-1, 1)), Vector3(3.0 + randf_range(-1, 1), -4.0, randf_range(-1, 1)))
		await c.attends(0.32)


## La future planche volante : pour l'instant, c'est une porte avec une corde.
func _porte() -> Node3D:
	var n := Node3D.new()
	var f := Formes.new()
	var modele: Node3D = (load(Planche.MODELE) as PackedScene).instantiate()
	for piece: MeshInstance3D in modele.find_children("*", "MeshInstance3D"):
		if piece.name.begins_with("flamme") or piece.name.begins_with("halo") or piece.name.begins_with("reacteur"):
			continue
		var g := Formes.new()
		for k in piece.mesh.get_surface_count():
			g.surface(piece.mesh, k, (piece.mesh.surface_get_material(k) as BaseMaterial3D).albedo_color)
		var m := g.noeud()
		m.position = piece.position
		n.add_child(m)
	modele.free()
	for s: float in [-1.0, 1.0]:  # La corde, vers les mains d'Odile.
		var de := Vector3(0.4 * s, 0.1, -1.2)
		var a := Vector3(0.2 * s, 0.9, -3.0)
		var b := Basis(Quaternion(Vector3.UP, (a - de).normalized()))
		f.cylindre(0.035, 0.035, de.distance_to(a), (de + a) * 0.5, Color(0.93, 0.82, 0.58), b.get_euler(), 5)
	n.add_child(f.noeud())
	return n


func _traine(c: Cinema) -> void:
	if c.passe:
		return
	var h := monde.heros
	var o := monde.odile
	var porte := _porte()
	_jetable(porte)
	var de := Vector2(27.0, -21.0)
	var vers := Vector2(-6.0, -9.0)
	var cap := atan2(-(vers - de).x, -(vers - de).y)
	var route := [0.0]
	o.marche = 0.55
	var place := func(dt: float) -> void:
		route[0] += dt * 2.3 * Cinema.allure
		var p := de.move_toward(vers, route[0])
		var ici := monde.au_sol(p)
		var avant := (vers - de).normalized()
		var bute := absf(sin(route[0] * 2.7)) * 0.1
		var pente := monde.hauteur(p.x + avant.x, p.y + avant.y) - monde.hauteur(p.x - avant.x, p.y - avant.y)
		porte.position = ici + Vector3.UP * (0.16 + bute)
		porte.rotation = Vector3(atan2(pente, 2.0) + bute * 0.4, cap, 0.04 * sin(route[0] * 3.1))
		h.met_en_scene(porte.position + porte.basis * Vector3(0, -0.16, -0.95), cap, true)
		h._modele.rotation.z = 0.05 * sin(route[0] * 3.1)
		o.position = monde.au_sol(p + avant * 3.3)
		o.rotation.y = cap
		if Cinema.allure > 0.5 and int(route[0] * 1.72) != int((route[0] - dt * 2.3) * 1.72):
			Jeu.son("clic", -10.0, 0.45)
			monde.destruction.poussiere(ici + Vector3.UP * 0.1, 0.8, Color(0.85, 0.75, 0.62))
	place.call(0.0)
	_anime = place
	var cote := Vector3((vers - de).y, 0, -(vers - de).x).normalized() * -1.0
	var suit := func(u: float) -> Array:
		return [porte.position + cote * (6.6 - 0.8 * u) + Vector3(0, 2.3, 0), porte.position.lerp(o.position, 0.55) + Vector3.UP * 0.85]
	await _parle(c, "odile", ["Tu pèses combien, toi ? … Non. Ne réponds pas."], 3.4, suit, 52.0)
	if c.passe:
		return
	# Un dirigeable passe au-dessus d'eux.
	var d := Dirigeable.new()
	var ciel := Vector3(porte.position.x + 9.0, porte.position.y + 21.0, porte.position.z - 17.0)
	d.position = ciel
	d.vitesse = Vector3(-4.5, 0, 0.6)
	d.rotation.y = atan2(-d.vitesse.x, -d.vitesse.z)
	_jetable(d)
	Jeu.son("vent", -4.0, 0.5)
	var dessous := func(_u: float) -> Array:
		var ici := porte.position.lerp(o.position, 0.5)
		return [ici - cote * 5.6 + Vector3(0, 1.5, 0), ici + Vector3.UP * 2.5]
	await _parle(c, "odile", ["Attention, un dirigeable ! Fais le mort.", "… Tu es très doué."], 2.8, dessous, 66.0, 0.8)
	if not c.passe:
		d.queue_free()
	var devant := func(u: float) -> Array:
		return [o.position + (o.position - porte.position).normalized() * (3.6 - 0.4 * u) + cote * 1.1 + Vector3(0, 1.9, 0), porte.position.lerp(o.position, 0.6) + Vector3.UP * 0.8]
	await _parle(c, "odile", [
		"Je te préviens, je n'ai jamais réparé quelqu'un. Que des grille-pain.",
		"Cent quarante. Il y en a un qui vole. Je n'ai pas fait exprès."], 3.2, devant, 54.0)
	_anime = Callable()
	o.marche = 0.0
	porte.queue_free()
	h._modele.rotation.z = 0.0


func _repare(c: Cinema) -> void:
	if c.passe:
		return
	var h := monde.heros
	var a := h.automate
	var o := monde.odile
	var ici := monde.au_sol(Debut.ATELIER)
	h.met_en_scene(ici + Vector3(0, 0.98, -1.05), 0.0, true)
	o.position = ici + Vector3(-1.45, 0.2, 0.5)
	o.rotation.y = -PI / 2
	var fil := ici + Vector3(0, 1.4, 0)
	await _parle(c, "odile", ["Voilà, c'est ici. L'atelier de pépé. Excuse le silence."], 4.0,
		Cinema.glisse(ici + Vector3(10.5, 3.6, 3.8), ici + Vector3(-0.6, 1.9, 0), ici + Vector3(6.6, 2.9, 2.6), ici + Vector3(-0.8, 1.8, 0)), 54.0)
	# Les horloges arrêtées.
	await _parle(c, "odile", [
		"Avant, ça faisait tic-tac de partout. Il remontait tout, chaque matin.",
		"Depuis qu'il n'est plus là, elles s'arrêtent. Une par une."],
		3.8, Cinema.glisse(ici + Vector3(-0.6, 2.7, 4.2), ici + Vector3(-3.9, 2.9, 3.0), ici + Vector3(-0.6, 2.7, -2.4), ici + Vector3(-3.9, 2.9, -2.6)), 50.0)
	# Ce qu'il lui manque.
	var tete := h._modele.global_transform * Vector3(0, 1.75, 0)
	await _parle(c, "odile", [
		"Bon. À toi. Un bras en moins, le ressort à plat… et là, un trou."],
		3.4, Cinema.glisse(fil + Vector3(2.8, 1.2, 2.0), fil + Vector3(-0.4, 0.1, 0.4), fil + Vector3(2.4, 0.9, 1.7), fil + Vector3(-0.5, 0.15, 0.5)), 48.0)
	if not c.passe:
		o.position = ici + Vector3(-1.2, 0.2, 0.95)
	await _parle(c, "odile", [
		"Ta mémoire, je crois. Elle n'est pas tombée. On te l'a arrachée.",
		"Qui peut faire une chose pareille ?"],
		3.4, Cinema.glisse(tete + Vector3(1.5, 0.9, 0.9), tete + Vector3(-0.5, 0.35, -0.1), tete + Vector3(1.2, 0.75, 0.7), tete + Vector3(-0.6, 0.5, -0.1)), 46.0)
	if c.passe:
		return
	# Le bras, à coups de marteau.
	o.position = ici + Vector3(-1.45, 0.2, 0.5)
	await _parle(c, "odile", ["Je n'ai pas ton bras. J'ai un bras de grue. C'est presque pareil."], 3.0,
		Cinema.glisse(fil + Vector3(2.9, 1.2, 2.2), fil + Vector3(-0.4, 0.15, 0.3), fil + Vector3(2.6, 1.0, 1.9), fil + Vector3(-0.4, 0.15, 0.3)), 48.0)
	if c.passe:
		return
	var epaule := ici + Vector3(-0.65, 1.55, 0.45)
	var cogne := func(n: int) -> void:
		for k in n:
			if c.passe or not a.eteint:
				return
			o._culbuto.pousse(-3.2)
			Jeu.son("ting", -4.0, 0.7 + 0.07 * k)
			c.secoue(0.16)
			for j in 3:
				monde.destruction.debris(epaule, Color(1.0, 0.86, 0.35) if j % 2 else Color(1.0, 0.6, 0.25), Vector3(randf_range(-2, 4), randf_range(2, 6), randf_range(-3, 3)))
			await c.attends(0.36)
	a.montre_bras(0, true)
	_mot_en_l_air(epaule + Vector3(0.6, 1.0, 0), "CLONC !", Color(1, 0.82, 0.3), 0.8)
	Jeu.son("casse", -5.0, 1.5)
	c.secoue(0.35)
	cogne.call(4)
	await _parle(c, "odile", ["Le pouce… C'est de ce côté, le pouce ?", "Bon. Tu ne sentiras pas la différence. Les portes, si."], 3.4,
		Cinema.glisse(fil + Vector3(2.6, 1.0, 1.9), fil + Vector3(-0.4, 0.15, 0.3), fil + Vector3(2.1, 0.8, 1.4), fil + Vector3(-0.5, 0.15, 0.3)), 48.0, 1.6)
	# Trois jours en trois plans.
	for q: Array in [["JOUR 213", Vector3(-1.45, 0.2, 0.9), Vector3(0.3, 2.9, 3.4), Vector3(0, 1.1, 0)], ["JOUR 214", Vector3(1.45, 0.2, -0.4), Vector3(4.6, 1.3, -1.6), Vector3(0, 1.4, 0)], ["JOUR 215", Vector3(-1.45, 0.2, 0.2), Vector3(-0.4, 1.9, -3.9), Vector3(-0.3, 1.2, 0)]]:
		await c.noir(0.14)
		if c.passe:
			return
		o.position = ici + q[1]
		o.rotation.y = -PI / 2 if q[1].x < 0.0 else PI / 2
		cogne.call(3)
		_mot_en_l_air(ici + q[3] + Vector3.UP * 0.55, q[0], Color(1.0, 0.97, 0.86), 0.7)
		await c.plan(1.35, Cinema.glisse(ici + q[2], ici + q[3], ici + q[2] * 0.93, ici + q[3]), 56.0)
	await c.noir(0.2)
	if c.passe:
		return
	o.position = ici + Vector3(-1.45, 0.2, 0.5)
	o.rotation.y = -PI / 2
	await _parle(c, "odile", [
		"Jour deux cent quinze, pépé. Plus de café, plus de scotch.",
		"Et il me reste une pièce. Toi, tu aurais su où elle va."],
		3.2, Cinema.glisse(fil + Vector3(2.4, 0.7, 2.3), fil + Vector3(-0.8, 0.25, 0.4), fil + Vector3(1.9, 0.6, 1.9), fil + Vector3(-0.9, 0.3, 0.4)), 48.0)
	if c.passe:
		return
	# Elle écoute.
	var tictac := func() -> void:
		for k in 400:
			if c.passe or not a.eteint or h.gisant < 0.5:
				return
			Jeu.son("tic", -3.0, 1.0 if k % 2 else 0.8)
			await c.attends(0.52)
	tictac.call()
	await c.plan(2.1, Cinema.glisse(fil + Vector3(1.3, 0.9, 0.7), fil + Vector3(-0.1, 0.0, 0.4), fil + Vector3(1.0, 0.75, 0.6), fil + Vector3(-0.1, 0.0, 0.4)), 42.0)
	if c.passe:
		return
	o.position = ici + Vector3(-1.05, 0.2, 0.75)
	_anime = func(_dt: float) -> void: o._modele.rotation.z += 0.2
	await _parle(c, "odile", [
		"… Attends. C'est toi qui fais tic-tac ?",
		"Je ne t'ai pas encore remonté. Ton ressort est à plat.",
		"Alors c'est quoi, ce bruit ?"],
		3.2, Cinema.glisse(fil + Vector3(2.0, 0.45, 1.9), fil + Vector3(-0.5, 0.35, 0.5), fil + Vector3(1.4, 0.4, 1.4), fil + Vector3(-0.6, 0.35, 0.5)), 44.0)
	_anime = Callable()
	await c.noir(0.2)
	if c.passe:
		return
	# La clé.
	var debout := monde.au_sol(Vector2(Debut.ATELIER.x + 7.2, Debut.ATELIER.y))
	h.met_en_scene(debout, -PI / 2, false)
	o.position = debout + Vector3(-1.35, 0, 0.35)
	o.rotation.y = -PI / 2 - 0.1
	var dos := Cinema.glisse(debout + Vector3(-2.8, 2.2, 2.9), debout + Vector3(-0.3, 1.25, 0), debout + Vector3(-1.7, 1.9, 2.7), debout + Vector3(-0.2, 1.25, 0))
	await _parle(c, "odile", ["Bon. Un tour de clé. Soit tu te réveilles, soit on perd le toit.", "À droite, ou à gauche ? Pépé me l'a dit cent fois. Je n'écoutais pas."], 3.0, func(u: float) -> Array: return dos.call(u * 0.4), 48.0)
	if c.passe:
		return
	var tour := func() -> void:
		for k in 15:
			if c.passe:
				return
			a.tour_cle = 1.0 + 0.12 * k
			Jeu.son("tic", 0.0, 0.9 + 0.05 * k)
			o._culbuto.pousse(-0.9)
			await c.attends(0.19)
		a.tour_cle = 0.0
	tour.call()
	await c.plan(3.1, func(u: float) -> Array: return dos.call(0.4 + u * 0.6), 48.0)
	var visage := o.position + Vector3.UP * 1.7
	await _parle(c, "odile", ["Allez. S'il te plaît. J'aimerais qu'on me réponde, pour une fois."], 3.2,
		Cinema.glisse(visage + Vector3(1.5, 0.1, 1.5), visage + Vector3(0.1, -0.05, 0), visage + Vector3(1.1, 0.05, 1.2), visage + Vector3(0.1, -0.03, 0)), 42.0)
	# Rien.
	var face := debout + Vector3.UP * 1.5
	await c.plan(1.9, Cinema.glisse(face + Vector3(4.4, 0.2, 0.9), face + Vector3(-0.4, -0.3, 0), face + Vector3(4.2, 0.2, 0.9), face + Vector3(-0.4, -0.3, 0)), 46.0)
	await _parle(c, "odile", ["… Rien.", "J'ai dû me tromper quelque part. Ou partout."], 2.2, Cinema.glisse(face + Vector3(4.2, 0.2, 0.9), face + Vector3(-0.4, -0.3, 0), face + Vector3(3.9, 0.2, 0.9), face + Vector3(-0.4, -0.3, 0)), 46.0)
	if c.passe:
		return
	o.rotation.y = PI / 2
	o.marche = 0.3
	_recul = create_tween()
	_recul.tween_property(o, "position", debout + Vector3(-3.3, 0, 0.9), 1.8)
	var loin := o.position
	await _parle(c, "odile", ["Ce n'est pas grave. Tu écoutes très bien, tu sais."], 3.0,
		Cinema.glisse(loin + Vector3(-4.6, 1.5, 0.6), loin + Vector3(0.4, 1.35, -0.1), loin + Vector3(-4.4, 1.55, 0.6), loin + Vector3(0.4, 1.35, -0.1)), 48.0)
	o.marche = 0.0
	if c.passe:
		return
	# Il ouvre les yeux, dans son dos.
	var reveil := func() -> void:
		await c.attends(0.8)
		if c.passe:
			return
		a.eteint = false
		a.humeur = 1.0
		h._tassement = -0.35
		c.eclair(0.5)
		Jeu.son("ting", 3.0, 0.8)
		Jeu.vibre(60)
		_mot_en_l_air(debout + Vector3(0.6, 2.7, 0), "DING !", Color(1, 0.85, 0.3), 1.0)
	reveil.call()
	var haut := debout + Vector3.UP * 1.75
	await c.plan(2.9, Cinema.glisse(haut + Vector3(2.9, -0.35, 0.8), haut + Vector3(0, -0.25, 0), haut + Vector3(2.1, -0.1, 0.45), haut + Vector3(0, -0.05, 0)), 46.0)
	if c.passe:
		return
	# Au mur, une horloge repart. Odile ne voit qu'elle.
	monde.horloge_repart()
	var tic := func() -> void:
		for k in 60:
			if c.passe or _anime.is_null() and k > 0:
				return
			Jeu.son("tic", -4.0, 1.1 if k % 2 else 0.9)
			await c.attends(0.5)
	_anime = func(_dt: float) -> void: pass
	tic.call()
	var mur: Vector3 = monde.horloge.global_position
	await _parle(c, "odile", ["L'horloge de pépé… Elle repart ?!"], 2.8,
		Cinema.glisse(mur + Vector3(3.0, -0.5, 1.0), mur, mur + Vector3(2.1, -0.3, 0.6), mur), 46.0, 0.9)
	if c.passe:
		return
	h.met_en_scene(o.position + Vector3(1.5, 0, -1.55), PI / 2 - 0.25, false)
	a.humeur = 1.0
	Jeu.son("boum", -14.0, 0.7)
	c.secoue(0.2)
	await _parle(c, "odile", ["… Il y a quelqu'un derrière moi, c'est ça ?"], 2.8,
		Cinema.glisse(o.position + Vector3(-3.4, 1.35, 0.5), o.position + Vector3(0.5, 1.55, -0.55), o.position + Vector3(-2.9, 1.3, 0.4), o.position + Vector3(0.6, 1.65, -0.7)), 50.0, 1.0)
	_anime = Callable()
	a.humeur = 0.0
	await c.noir(0.2)
