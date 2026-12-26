extends Node
## Essais du jeu, lancés avec :  godot --path . -- <mode>
##   logique   vérifie la solidité des bâtiments, l'effondrement et la progression ;
##   captures  joue tout seul et enregistre des images dans docs/ ;
##   parcours  un robot joue la partie du début à la fin ;
##   banc      déroule le banc d'essai en accéléré, et refait ses images si l'écran est disponible.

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
		"captures": await captures()
		"parcours": await parcours()
		"banc": await banc()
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
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png("res://docs/%s.png" % nom)
	print("image ", nom)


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


## Vérifie que chaque palier contient le bon nombre de débris et que la mesure va au bout.
func banc() -> void:
	var r := Banc.resume(5, PackedFloat32Array([10, 10, 10, 10, 10, 10, 10, 10, 10, 110]))
	verifie(is_equal_approx(r.ips, 50.0) and r.creux < 10.0, "moyenne et creux calculés sur la durée des images")
	var vue := DisplayServer.get_name() != "headless"
	var ecran: Interface = principal.interface
	if vue:
		await images(90)
		await photo("menu")
	ecran._explique_mesure()
	await images(40)
	if vue:
		await photo("mesure-avant")
	ecran._ferme_popup(false)
	ecran._menu.visible = false
	principal._mesurer()
	var b: Banc = principal.banc
	b.paliers = [0, 60, 260, 600]
	b.chauffe = 1.5
	b.mesure = 1.0
	b.plancher = 0.0  # Tous les paliers, même sur une machine lente.
	var fini := [false]
	b.termine.connect(func(_s: Array, _r: String) -> void: fini[0] = true)
	var vus := {}
	var limite := Time.get_ticks_msec() + 200000
	while not fini[0] and Time.get_ticks_msec() < limite:
		await get_tree().process_frame
		var n: int = b.paliers[b._palier]
		if b._temps > b.chauffe and b._a_placer == n:
			vus[n] = maxi(int(vus.get(n, 0)), monde().destruction.actifs)
			if vue and n == 260 and b._serie == 0 and b._temps < b.chauffe + 0.4:
				await photo("mesure")
	verifie(fini[0], "le banc va jusqu'au bout des deux séries")
	for n: int in vus:
		verifie(vus[n] == n, "palier %d : %d débris actifs" % [n, vus[n]])
	print(b.rapport())
	verifie(b.series[0].size() > 0 and b.series[1].size() > 0, "chaque série a des résultats")
	await images(40)
	if vue:
		await photo("mesure-resultats")
	principal._recommencer()
	await images(10)
	verifie(monde().destruction.nombre() == Jeu.DEBRIS[1] and principal.banc == null, "retour au menu avec un monde neuf")
	principal._mesurer()
	await images(10)
	principal.notification(NOTIFICATION_APPLICATION_PAUSED)
	verifie(principal.banc._fini, "quitter le jeu arrête la mesure")
