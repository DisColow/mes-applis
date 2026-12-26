extends Node
## Essais du jeu, lancés avec :  godot --path . -- <mode>
##   logique   vérifie la solidité des bâtiments, l'effondrement et la progression ;
##   machine   vérifie ce que change chaque pièce arrachée, puis un robot fait tout le combat ;
##   captures-machine  refait les images du combat ;
##   captures  joue tout seul et enregistre des images dans docs/ ;
##   parcours  un robot joue la partie du début à la fin.

var principal: Node
var mode := ""
var minutes := 14
var _echecs := 0


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	Jeu.reglages.merge({"son": false, "musique": false, "vibrations": false, "fps": false, "debris": 1, "ombres": true}, true)
	Jeu.applique_musique()
	Jeu.set_process(false)
	await images(5)
	match mode:
		"logique": await logique()
		"machine": await machine()
		"captures-machine": await captures_machine()
		"captures": await captures()
		"parcours": await parcours()
		"icone": await icone()
	print("ÉCHECS : %d" % _echecs)
	get_tree().paused = false
	get_tree().quit(1 if _echecs else 0)


func images(n: int) -> void:
	for i in n:
		await get_tree().physics_frame


func verifie(ok: bool, quoi: String) -> void:
	print(("ok      " if ok else "ÉCHEC   ") + quoi)
	if not ok:
		_echecs += 1


func monde() -> Monde:
	return principal.monde


func logique() -> void:
	var m := monde()
	var total := 0
	var gains := {}
	for b in m.batiments:
		total += b.total
		var g := 0
		for i in b.total:
			g += int(Batiment.XP[b.mats[i]])
		gains[b.mats[0]] = int(gains.get(b.mats[0], 0)) + g
		if not b.non_soutenus().is_empty():
			verifie(false, "bâtiment stable au départ : %s %s" % [b.taille, b.position])
	print("blocs : %d, gains par matériau : %s" % [total, gains])
	verifie(total > 2500, "le monde a de quoi casser")
	verifie(int(gains[0]) >= int(Puissance.SEUILS[3]), "le hameau suffit pour la masse suivante")
	verifie(int(gains[0]) + int(gains[1]) + int(gains[2]) >= int(Puissance.SEUILS[9]), "on peut finir niveau 10 avant le siège")
	for n in range(1, 9):
		verifie(Puissance.arme(n) != Puissance.Arme.POINGS, "niveau %d : pas encore les poings" % n)
	verifie(Puissance.arme(9) == Puissance.Arme.POINGS and Puissance.arme(10) == Puissance.Arme.POINGS, "les poings arrivent à la fin")
	m.en_jeu = true
	# Au niveau 1, un coup n'abat pas une maison ; au niveau 10, un seul coup de poing abat une tour.
	var maison := m.batiments[0]
	m.frappe_zone(maison.position + Vector3(4, 1, 0), Puissance.RAYONS[0], Puissance.DEGATS[0], Vector3.LEFT * 4)
	await images(3)
	verifie(maison.restants > maison.total * 0.85 and maison.restants < maison.total, "niveau 1 : une maison entamée, pas abattue (%d/%d)" % [maison.restants, maison.total])
	var tour := m.batiments[17]
	verifie(tour.mats[0] == Batiment.Mat.BETON, "la tour testée est en béton")
	m.niveau = 1
	m.frappe_zone(tour.position + Vector3(4, 1, 0), Puissance.RAYONS[0], Puissance.DEGATS[0], Vector3.LEFT * 4)
	verifie(tour.restants == tour.total, "niveau 1 : le béton résiste")
	m.frappe_zone(tour.position + Vector3(3.5, 3, 0), Puissance.RAYONS[9], Puissance.DEGATS[9], Vector3.LEFT * 30)
	await images(5)
	verifie(tour.detruit, "niveau 10 : la tour tombe d'un coup de poing (%d/%d)" % [tour.restants, tour.total])
	# Une tour privée de tout son rez-de-chaussée s'écroule entièrement.
	var ville := m.batiments[20]
	for i in ville.total:
		if ville.cases[i].y == 0:
			ville._retire(i)
	await images(5)
	verifie(ville.restants == 0, "sans rez-de-chaussée, tout s'écroule")
	await images(240)
	verifie(m.destruction._nb_morceaux == 0, "tous les pans ont fini par éclater (%d restants)" % m.destruction._nb_morceaux)
	# Victoire quand les trois antennes sont tombées.
	m.niveau = 10
	for a in m._antennes:
		m.frappe_zone(a.position + Vector3(0, 3, 3), 16.0, 500.0, Vector3.FORWARD * 10)
		await images(4)
	verifie(m.fini, "la partie est gagnée quand les trois tours de NORMA sont tombées")


func photo(nom: String) -> void:
	var saute := not RenderingServer.render_loop_enabled
	if saute:
		RenderingServer.render_loop_enabled = true
		await images(3)
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png("res://docs/%s.png" % nom)
	print("image ", nom)
	if saute:
		RenderingServer.render_loop_enabled = false


func place(x: float, z: float, vers: Vector3, niveau: int) -> void:
	var m := monde()
	m.xp = maxi(m.xp, int(Puissance.SEUILS[niveau - 1]))
	m.niveau = niveau
	m.heros.change_niveau(niveau)
	m.heros.position = Vector3(x, 0.1, z)
	m.heros.tourne_vers(vers)
	m.camera._cible = m.heros.position + Vector3.UP * 2
	m.camera.lacet = atan2(-vers.x, -vers.z) + 0.35
	m.camera.tangage = -0.2
	m.heros.vie = 100.0
	await images(50)


func coup(charge := 0) -> void:
	monde().heros.bouton_frappe = true
	await images(4 + charge)
	monde().heros.bouton_frappe = false


func captures() -> void:
	Engine.max_fps = 0
	await images(90)
	await photo("menu")
	principal.interface._reglages()
	await images(40)
	await photo("reglages")
	principal.interface._ferme_popup(false)
	principal.interface._lance(1)
	await images(110)
	await coup()
	await images(9)
	await photo("debut")
	await place(8, -46, Vector3(1, 0, -0.1), 3)
	await coup()
	await images(16)
	await photo("masse")
	await place(6, -88, Vector3(1, 0, 0.3), 5)
	await coup(70)
	await images(24)
	await photo("enclume")
	await place(2, -176, Vector3(1, 0, 0.9), 7)
	await photo("camionnette")
	await coup(60)
	await images(75)
	await photo("effondrement")
	await place(0, -196, Vector3(-1, 0, 0.55), 10)
	principal.interface._sur_niveau(9, true)
	await images(35)
	await photo("poings")
	await images(200)
	await coup(70)
	await images(40)
	await photo("cataclysme")
	principal.interface.pause()
	await images(40)
	await photo("pause")
	get_tree().paused = false


## Image carrée pour l'icône de l'appli.
func icone() -> void:
	principal.interface.visible = false
	var m := monde()
	m.camera.set_process(false)
	m.heros._corps.scale = Vector3.ONE
	m.camera.fov = 34
	m.camera.position = m.heros.position + Vector3(-0.35, 2.1, 5.2)
	m.camera.look_at(m.heros.position + Vector3(-0.32, 1.42, 0))
	await images(30)
	await RenderingServer.frame_post_draw
	var i := get_viewport().get_texture().get_image()
	var c := i.get_height()
	i = i.get_region(Rect2i((i.get_width() - c) / 2, 0, c, c))
	i.resize(432, 432, Image.INTERPOLATE_LANCZOS)
	i.save_png("res://images/icone_fond.png")
	i = i.get_region(Rect2i(66, 66, 300, 300))
	i.resize(256, 256, Image.INTERPOLATE_LANCZOS)
	i.save_png("res://images/icone.png")


## Le bloc encore debout le plus proche, à hauteur de coup.
func _bloc_bas(b: Batiment, de: Vector3) -> Vector3:
	var r := b.position
	var mieux := 1e9
	for i in b.total:
		if b.vivants[i] and b.cases[i].y <= 1:
			var p := b.position + b.centre_local(i)
			var d := Vector2(p.x - de.x, p.z - de.z).length()
			if d < mieux:
				mieux = d
				r = p
	return r


## Le robot va au bâtiment intact le plus proche, tape, recommence.
func parcours() -> void:
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	var dernier := 0
	var bloque := 0
	var derniere := Vector3.ZERO
	Engine.time_scale = 1.0
	var i := 0
	var pire := 0.0
	var lents := 0
	var horloge := Time.get_ticks_usec()
	while not m.fini and i < 60 * 60 * minutes:
		i += 1
		var cible := Vector3.INF
		var mieux := 1e9
		for o: Objet in m.objets:
			var d := o.position.distance_to(h.position)
			if m.niveau <= 2 and not o._parti and o.fragile and d < mieux:
				mieux = d
				cible = o.position
		for b in m.batiments:
			if b.detruit:
				continue
			var d: float = b.position.distance_to(h.position) + float(Batiment.PV[b.mats[0]]) * 6.0 / Puissance.DEGATS[m.niveau - 1] + (400.0 if b.mats[0] == 3 and m.niveau < 9 else 0.0)
			if d < mieux:
				mieux = d
				cible = _bloc_bas(b, h.position)
		var bat := m.machine.active
		if not bat and m.cible == m.machine:
			cible = m.machine.position
		var v := cible - h.position
		v.y = 0
		m.camera.lacet = 0.0
		var u := v.normalized()
		h.entree = Vector2(u.x, u.z)
		if i % 30 == 0:
			if h.position.distance_to(derniere) < 0.4:
				bloque += 1
			else:
				bloque = 0
			derniere = h.position
		if bloque > 30:
			h.entree = Vector2(u.z, -u.x)
			if bloque > 33:
				bloque = 0
		h.bouton_frappe = i % 26 < 5
		if bat:
			_robot_machine(i)
		if i % 3600 == 0:
			print("  %.0f s : xp %d, héros %s, vers %s" % [m.temps, m.xp, h.position.round(), cible.round()])
		if m.niveau != dernier:
			dernier = m.niveau
			print("niveau %d à %.0f s (xp %d, z %.0f)" % [dernier, m.temps, m.xp, h.position.z])
		await get_tree().physics_frame
		var ms := (Time.get_ticks_usec() - horloge) / 1000.0
		horloge = Time.get_ticks_usec()
		pire = maxf(pire, ms)
		if ms > 16.0:
			lents += 1
	print("calcul : pire image %.0f ms, %d images de plus de 16 ms sur %d" % [pire, lents, i])
	h.entree = Vector2.ZERO
	print("fin à %.0f s, niveau %d, %d blocs, %d envolés, chatons %d/%d" % [m.temps, m.niveau, m.blocs_casses, m.ennemis_envoles, m.chats_sauves, m.chats_total])
	verifie(m.fini, "le robot finit la partie")


# --- La machine ------------------------------------------------------------------

## Un pas du robot face à la machine : il va à la pièce la plus proche, tape, arrache, lance.
func _robot_machine(i: int) -> void:
	var m := monde()
	var h := m.heros
	var x := m.machine
	var but := x.position
	var portee := 2.0
	if x.etat != Machine.Etat.NOYAU:
		var mieux := 1e9
		for p in x.parties:
			if p.perdue:
				continue
			var d := p.centre_global().distance_to(h.position) - (6.0 if p.descellee else 0.0)
			if d < mieux:
				mieux = d
				but = p.centre_global()
				portee = 2.4
	var v := but - h.position
	v.y = 0
	m.camera.lacet = 0.0
	# La pièce est de l'autre côté : il fait le tour au lieu de foncer dans la carrosserie.
	var vers := x.position - h.position
	vers.y = 0
	var travers := vers.cross(v.normalized()).y
	if x.etat != Machine.Etat.NOYAU and v.length() > 2.6 and vers.dot(v) > 0.0 and v.length() > vers.length() + 0.6 and absf(travers) < 2.6:
		v = vers.normalized().rotated(Vector3.UP, (1.5 if vers.length() < 4.5 else 0.7)) * 5.0
	var u := v.normalized()
	h.entree = Vector2(u.x, u.z) if v.length() > portee else Vector2(u.x, u.z) * 0.13
	h.bouton_frappe = i % 24 < 4


func machine() -> void:
	var m := monde()
	var x := m.machine
	verifie(x.parties.size() == 5, "cinq pièces à arracher")
	verifie(Machine.Etat.ASPIRE in x.attaques(10, 1) and Machine.Etat.CHARGE in x.attaques(10, 1) and Machine.Etat.TIRE in x.attaques(10, 1), "entière : elle aspire, charge et tire")
	verifie(x.attaques(4, -1) == ([Machine.Etat.BALAIE] as Array[Machine.Etat]), "entière : elle balaie derrière elle")
	var v0 := x.vitesse()
	var r0 := x.rotation_max()
	x._separe(x.partie("trompe")).queue_free()
	verifie(not Machine.Etat.ASPIRE in x.attaques(10, 1), "sans trompe : plus d'aspiration")
	x._separe(x.partie("queue")).queue_free()
	verifie(x.attaques(4, -1).is_empty() and x.rotation_max() < r0, "sans queue : plus de balayage, elle tourne moins bien")
	x._separe(x.partie("cuve")).queue_free()
	verifie(not Machine.Etat.TIRE in x.attaques(10, 1) and x.vitesse() > v0, "sans cuve : plus de colis, mais plus rapide")
	x._separe(x.partie("patte_g")).queue_free()
	verifie(Machine.Etat.CHARGE in x.attaques(10, 1) and x.vitesse() < v0, "sans une patte : elle charge encore, en boitant")
	x._separe(x.partie("patte_d")).queue_free()
	verifie(x.attaques(10, 1).is_empty() and x.etat == Machine.Etat.AGONIE, "sans rien : c'est la fin")
	await images(130)
	verifie(x.etat == Machine.Etat.NOYAU, "le noyau sort de la carcasse")

	var tirage := 100
	for niveau in [3, 3, 3, 10]:
		await principal._recommencer()
		await images(5)
		m = monde()
		x = m.machine
		seed(tirage)
		tirage += 1
		principal.interface._lance(0)
		await images(60)
		if niveau > 3:
			m.xp = Puissance.SEUILS[niveau - 1]
			m.niveau = niveau
			m.heros.change_niveau(niveau)
		var siestes := 0
		var dort := false
		var arrachees := 0
		var porte := false
		var vus := {}
		var i := 0
		while not x.vaincue and i < 60 * 300:
			i += 1
			_robot_machine(i)
			vus[Machine.Etat.keys()[x.etat]] = true
			if m.heros.sieste > 0.0 and not dort:
				siestes += 1
			dort = m.heros.sieste > 0.0
			if m.heros.porte != null and not porte:
				arrachees += 1
			porte = m.heros.porte != null
			await get_tree().physics_frame
		m.heros.entree = Vector2.ZERO
		m.heros.bouton_frappe = false
		print("  niveau %d : %.0f s, %d siestes, %d pièces arrachées à la main, niveau final %d, états %s" % [niveau, x.temps, siestes, arrachees, m.niveau, vus.keys()])
		verifie(x.vaincue, "niveau %d : le robot démonte la machine jusqu'au bout" % niveau)
		if niveau == 3:
			verifie(arrachees >= 2, "des pièces ont été arrachées à la main")
			await images(260)
			verifie(principal.interface._popup != null, "l'écran de fin s'affiche")
			get_tree().paused = false
			principal.interface._ferme_popup(false)
			await images(5)
			verifie(m.cible == m._antennes[0] and m.en_jeu, "l'aventure peut continuer vers l'antenne")


func captures_machine() -> void:
	Engine.max_fps = 0
	# Seules les images gardées sont dessinées : il faut --fixed-fps 60, et pas de particules GPU dans le jeu.
	RenderingServer.render_loop_enabled = false
	await images(90)
	await photo("menu")
	principal.interface._lance(0)
	await images(75)
	var m := monde()
	var x := m.machine
	var h := m.heros
	var cadre := func(ou: Vector3, cote: float, haut := -0.2) -> void:
		h.position = ou
		h.velocity = Vector3.ZERO
		h.vie = 100.0
		var d := x.position - ou
		h.tourne_vers(Vector3(d.x, 0, d.z))
		m.camera.lacet = atan2(-d.x, -d.z) + cote
		m.camera.tangage = haut
		m.camera._cible = ou + Vector3.UP * 2.0
	x.position = Vector3(0, 0, -62)
	cadre.call(Vector3(0, 0.1, -52), 0.5)
	x._cap = PI - 0.9
	x.rotation.y = x._cap
	x.reveille()
	x._pause = 9.0
	x.set_physics_process(false)
	await images(220)
	cadre.call(Vector3(-1, 0.1, -50), 0.45)
	await images(20)
	await photo("machine")
	x.set_physics_process(true)
	x._cap = PI
	x._prepare(Machine.Etat.ASPIRE)
	cadre.call(Vector3(-1.5, 0.1, -46), 0.6)
	await images(62)
	await photo("machine-aspire")
	x._sonne(20.0)
	x._descelle(x.partie("patte_g"))
	x._cap = PI
	cadre.call(x.partie("patte_g").centre_global() * Vector3(1, 0, 1) + Vector3(3.0, 0.1, 1.0), 0.6)
	await images(45)
	await photo("machine-descellee")
	await coup()
	await images(48)
	await photo("machine-arrachee")
	x._change(Machine.Etat.POURSUIT)
	x._pause = 9.0
	for c in ["trompe", "queue"]:
		x._detache(x.partie(c), Vector3(3, 0, 3))
	x._change(Machine.Etat.TIRE)
	await images(45)
	await photo("machine-colis")
	for c in ["cuve", "patte_d"]:
		x._detache(x.partie(c), Vector3(-3, 0, 3))
	h.lache_piece()
	await images(135)
	cadre.call(x.position + Vector3(1.5, 0.1, 7.0), 0.75, -0.3)
	await images(12)
	await photo("machine-noyau")
	x._envole(Vector3.FORWARD)
	await images(260)
	await photo("machine-fin")
	RenderingServer.render_loop_enabled = true
	get_tree().paused = false
