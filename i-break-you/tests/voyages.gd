extends Node
## Essais des chemins entre les cartes, et des rampes, lancés par essai.gd :
##   voyages   passe à pied sous les arches de Chutt, de Morneville et de la course-poursuite, finit l'histoire de là-bas, rentre, y retourne ;
##   captures-voyages  les images des arches et des arrivées, dans docs ;
##   rampes    fonce en planche et à pied dans chaque rampe, par le dos, les flancs et la montée ;

var essai: Node


func m() -> Monde:
	return essai.monde()


func h() -> Heros:
	return m().heros


func ok(vrai: bool, quoi: String) -> void:
	essai.verifie(vrai, quoi)


func images(n: int) -> void:
	for k in n:
		await get_tree().physics_frame


func ui() -> Interface:
	return essai.principal.interface


## À pied, sous l'arche qui mène là. Rend vrai une fois arrivé.
func passe(vers: String, max_images := 260) -> bool:
	var p := m().portail_vers(vers)
	if p == null:
		return false
	var de := p.sortie() + p.global_basis.z * 2.0
	h().position = Vector3(de.x, m().hauteur(de.x, de.z) + 0.3, de.z)
	h().velocity = Vector3.ZERO
	var avant := m()
	for k in max_images:
		if m() == avant and not h().fige:
			var d := p.global_position - h().position
			h().entree = Vector2(d.x, d.z).normalized().rotated(m().camera.lacet)
			if d.length() < 0.5:
				h().entree = Vector2.ZERO
		await images(1)
		if m() != avant and m().en_jeu:
			await images(40)
			return true
	h().entree = Vector2.ZERO
	print("  pas passé : héros %s, arche %s, figé %s, en jeu %s, sieste %s" % [h().global_position, p.global_position, h().fige, m().en_jeu, h().sieste])
	return false


func _bouton(texte: String) -> bool:
	if ui()._popup == null:
		return false
	for b: Button in ui()._popup.find_children("*", "Button", true, false):
		if b.text == texte:
			b.pressed.emit()
			return true
	return false


func _attends(quoi: Callable, n := 400) -> bool:
	for k in n:
		if quoi.call():
			return true
		await images(1)
	return quoi.call()


## La dernière sauvegarde, comme après une panne ou « Continuer ».
func _reprend() -> void:
	m().sauvegarde.prend()
	essai.principal._reprends(m().sauvegarde.lis())
	await images(10)


func voyages() -> void:
	Jeu.cles.erase(VillageChutt.CLE)
	Jeu.cles.erase("chutt_payee")
	Barrages.leves = true
	essai._calme()
	m().commence(12)
	ui()._menu.visible = false
	m().pieces = 41
	m().temps = 60.0
	await images(10)
	_arches([Mondes.CHUTT, Mondes.NORMOPOLE, Mondes.POURSUITE])
	ok(m().portail_vers(Mondes.MORNEVILLE) == null, "Morneville n'est pas dans la première région")
	ok(Mondes.toutes().all(func(id: String) -> bool: return not Mondes.A_PART.has(id)), "l'éditeur ne propose pas les cartes qu'il ne sait pas ouvrir")
	await _la_poursuite()
	await _chutt()
	await _normopole()
	await _morneville()
	ok(await passe(Mondes.NORMOPOLE), "de Morneville, on revient dans Normopole")
	essai._calme()
	ok(await passe("monde"), "de Normopole, on rentre dans la première région")
	ok(m().zone == "monde" and h().position.distance_to(m().portail_vers(Mondes.NORMOPOLE).position) < 9.0 and m().poursuite_faite, "au pied du réveil, comme on l'avait laissée")


## Chaque arche est là, bien nommée, et rien ne gêne le passage.
func _arches(ou: Array) -> void:
	for vers: String in ou:
		var p := m().portail_vers(vers)
		ok(p != null and p.nom == Mondes.nom(vers), "une arche mène à : %s" % Mondes.nom(vers))
		for o in m().objets + m().batiments + m().structures:
			if Vector2(o.position.x - p.position.x, o.position.z - p.position.z).length() < 5.0:
				ok(false, "gêne l'arche %s : %s" % [vers, o])
		if m().plaine:
			ok(m().plaine.arbres_pres(p.position, 5.0).is_empty(), "pas d'arbre dans le passage")
		ok(not Barrages.reserve(p.position.x, p.position.z), "ni de barrage")


func _la_poursuite() -> void:
	var q := m().quetes.trouve("courses")
	await images(40)
	ok(q.etat == Quete.Etat.EN_COURS and q.but() is Vector3, "le carnet demande d'abord les courses")
	var p := m().portail_vers(Mondes.POURSUITE)
	ok(p._barree and p._barre.visible, "l'arche de la course-poursuite est barrée")
	var dit := [""]
	m().message.connect(func(t: String) -> void: dit[0] = t)
	ok(not await passe(Mondes.POURSUITE, 150) and m().zone == "monde" and "courses" in dit[0], "sans les courses, on ne passe pas : « %s »" % dit[0])
	h().position = p.sortie()
	m().plaine.defis[0].fini = true
	ok("bois" in m().verrou_poursuite(), "une seule ne suffit pas : « %s »" % m().verrou_poursuite())
	m().plaine.defis[1].fini = true
	await images(60)
	ok(not p._barree and not p._barre.visible and q.rang == 2, "les deux courses faites, les planches s'envolent")
	ok(await passe(Mondes.POURSUITE, 1500) and ui().poursuite.en_cours(), "on passe dessous, et la bête arrive")
	await _attends(func() -> bool: return get_tree().paused == false and m().en_jeu)
	ui().poursuite.part(true)
	ok(await _attends(func() -> bool: return m() is TerrainPoursuite and m().en_jeu and (m() as TerrainPoursuite).etape == TerrainPoursuite.E.FUITE, 1500), "on peut recommencer")
	(m() as TerrainPoursuite)._finis()
	await images(30)
	ui().quitter_defi.emit()
	ok(await _attends(func() -> bool: return m().zone == "monde" and m().en_jeu and not h().fige, 1500), "retour dans la partie")
	essai._calme()
	await images(40)
	p = m().portail_vers(Mondes.POURSUITE)
	ok(h().position.distance_to(p.position) < 9.0 and m().pieces >= 41 and m().niveau == 12 and m().partie == 12, "devant l'arche, avec son niveau et ses pièces")
	ok(m().poursuite_faite and m().quetes.trouve("courses").etat == Quete.Etat.FINIE, "la quête est finie")
	await _reprend()
	ok(m().poursuite_faite and not m().portail_vers(Mondes.POURSUITE)._barree, "et ça se garde")


func _chutt() -> void:
	essai._calme()
	var pieces := m().pieces
	ok(await passe(Mondes.CHUTT), "on passe sous l'arche de Chutt")
	var v := m() as VillageChutt
	ok(v != null and essai._scene_ouverte() != null and v.partie == 12 and v.pieces == pieces, "Philomène accueille, et la partie continue")
	await essai._lis()
	await images(40)
	ok(v.etape == VillageChutt.E.CORNETS and Jeu.sourdine == 1.0 and v.sauvegarde.existe(), "l'histoire du village commence, et se garde")
	v.cornets[0].deja_casse()
	v._passe(VillageChutt.E.CENTRAUX)
	await _reprend()
	v = m() as VillageChutt
	ok(v != null and v.etape == VillageChutt.E.CENTRAUX and v.portails.size() == 1 and v.partie == 12, "après une panne, il reprend dans Chutt, l'arche du retour est là")
	ok(await passe("monde"), "on ressort par l'arche")
	ok(m().zone == "monde" and h().position.distance_to(m().portail_vers(Mondes.CHUTT).position) < 9.0 and Jeu.sourdine == 0.0, "au bout de la plaine, et le son revient")
	essai._calme()
	ok(await passe(Mondes.CHUTT), "on y retourne")
	v = m() as VillageChutt
	ok(v.etape == VillageChutt.E.CENTRAUX and v.cornets[0].casse and essai._scene_ouverte() == null, "le village est comme on l'avait laissé")
	v._libere()
	ok(await _attends(func() -> bool: return ui()._popup != null, 900), "Chutt est sauvé")
	ok(_bouton("RESTER UN PEU"), "on peut rester")
	await images(60)
	ok(v.sauvegarde.possible() and not h().fige, "et la partie peut se garder")
	await _reprend()
	v = m() as VillageChutt
	ok(v.libre and v.etape == VillageChutt.E.FIN and v._rouges[0].visible and not v._ternes[0].visible and Jeu.sourdine == 0.0, "au retour, il est toujours rouge et bruyant")
	ok(await passe("monde"), "on rentre")
	essai._calme()
	m().temps = 60.0
	await images(60)
	ok(m().quetes.trouve("chutt").etat == Quete.Etat.FINIE, "la quête de Chutt est finie")


func _normopole() -> void:
	var pieces := m().pieces
	ok(await passe(Mondes.NORMOPOLE), "on passe la porte de Normopole")
	essai._calme()
	ok(m() is Normopole and m().partie == 12 and m().niveau == 12 and m().pieces >= pieces, "avec son niveau et ses pièces (%d, %d, %d)" % [m().niveau, pieces, m().pieces])
	await _reprend()
	ok(m() is Normopole and m().partie == 12, "après une panne, il reprend dans Normopole")
	essai._calme()
	_arches([Mondes.MORNEVILLE, "monde"])
	m().barrages.ouvre_tout()
	m().temps = 60.0
	await images(60)


func _morneville() -> void:
	ok(m().quetes.trouve("morneville").etat == Quete.Etat.EN_COURS, "le carnet parle de Morneville")
	var dit := [""]
	m().message.connect(func(t: String) -> void: dit[0] = t if "conseillé" in t else dit[0])
	ok(await passe(Mondes.MORNEVILLE), "on passe sous l'arche de Morneville")
	ok("35" in dit[0], "prévenu avant d'entrer : « %s »" % dit[0])
	var v := m() as VilleGrise
	ok(v != null and v.camera.pietonne and v.partie == 12 and v.portails.size() == 1, "la ville grise, vue de la rue, avec l'arche du retour")
	v._vus[1] = true
	ok(await passe(Mondes.NORMOPOLE), "on en ressort")
	ok(m().zone == Mondes.NORMOPOLE and not m().camera.pietonne and h().position.distance_to(m().portail_vers(Mondes.MORNEVILLE).position) < 9.0, "à côté du siège de NORMA")
	essai._calme()
	ok(await passe(Mondes.MORNEVILLE), "on y retourne")
	v = m() as VilleGrise
	ok(v._vus.has(1) and v.camera.pietonne, "la ville se souvient")
	v.fini = true
	v._victoire()
	ok(await _attends(func() -> bool: return ui()._popup != null, 900), "la ville est tombée")
	ok(_bouton("Rentrer"), "on peut rentrer tout de suite")
	ok(await _attends(func() -> bool: return m().zone == Mondes.NORMOPOLE and m().en_jeu and not h().fige, 600), "retour dans la ville de NORMA")
	essai._calme()
	await images(90)
	ok(m().ailleurs[Mondes.MORNEVILLE].get("tombee", false) and m().quetes.trouve("morneville").etat == Quete.Etat.FINIE, "la quête de Morneville est finie")
	ok(await passe(Mondes.MORNEVILLE), "on peut y revenir")
	v = m() as VilleGrise
	await images(60)
	ok(v.tombee and not v.fini and ui()._popup == null, "sans revoir la fin")


## Fonce tout droit vers `but` à cette allure. Rend [la plus grande hauteur, la distance la plus proche, l'allure à la fin, le côté de sortie].
func fonce(but: Vector3, sens: Vector3, recul: float, allure: float) -> Dictionary:
	var de := but - sens * recul
	h().planche.descend() if h().planche.active else null
	h().position = Vector3(de.x, m().sol_sous(de) + 1.0, de.z)
	h().velocity = Vector3.ZERO
	h().tourne_vers(sens)
	h().planche.monte()
	h()._cap = atan2(-sens.x, -sens.z)
	await images(20)
	h().position = Vector3(de.x, m().sol_sous(de) + 0.9, de.z)
	h().velocity = sens * allure
	h()._cap = atan2(-sens.x, -sens.z)
	h().planche.veut_gaz = true
	var r := {"loin": -INF, "haut": -INF, "min": INF, "glisse": false}
	for k in 90:
		await images(1)
		var d := (h().position - but).dot(sens)
		r.loin = maxf(r.loin, d)
		r.haut = maxf(r.haut, h().position.y - m().sol_sous(h().position))
		r.glisse = r.glisse or h().planche.rail >= 0
		r.min = minf(r.min, Vector2(h().velocity.x, h().velocity.z).length())
	h().planche.veut_gaz = false
	return r


## Les tremplins arrêtent par le dos et les flancs, et se montent par devant. Les tuyaux arrêtent aussi, sauf si on saute dessus.
func rampes() -> void:
	Barrages.leves = true
	essai._calme()
	m().commence(12)
	essai.principal.interface._menu.visible = false
	await images(10)
	for e: Ennemi in m().ennemis.duplicate():
		m().retire_ennemi(e)
	for d: Array in Plaine.TREMPLINS:
		var b := Basis(Vector3.UP, deg_to_rad(d[2]))
		var pied := Vector3(d[0], 0, d[1])
		var murs := 0
		for x: Array in [[b * Vector3(0, 0, -9.5), b * Vector3(0, 0, 1)], [b * Vector3(-3.6, 0, -7), b * Vector3(1, 0, 0)], [b * Vector3(3.6, 0, -7), b * Vector3(-1, 0, 0)]]:
			for v: float in [12.0, 25.0]:
				var r: Dictionary = await fonce(pied + x[0], x[1], 14.0, v)
				murs += int(r.loin < 0.5)
		var monte: Dictionary = await fonce(pied, b * Vector3(0, 0, -1), 14.0, 25.0)
		ok(murs == 6 and monte.loin > 15.0 and monte.haut > 2.5, "tremplin en %d, %d : il arrête par le dos et les flancs (%d/6), et se monte par devant" % [d[0], d[1], murs])
	for l: PackedVector3Array in m().plaine.rails.slice(0, 2):
		var arrete := 0
		var bonk := 0
		var essais := 0
		for u: float in [0.2, 0.35, 0.5, 0.65, 0.8]:
			var k := int(u * (l.size() - 1))
			var p := l[k].lerp(l[k + 1], 0.5)
			var travers := (l[k + 1] - l[k]).cross(Vector3.UP).normalized()
			for s: float in [-1.0, 1.0]:
				for v: float in [12.0, 25.0, 38.0]:
					var r: Dictionary = await fonce(p, travers * s, 9.0, v)
					if r.glisse or r.haut > 1.9:  # Une bosse l'a fait décoller : il se pose dessus ou saute par-dessus.
						continue
					essais += 1
					arrete += int(r.loin < 0.6)
					bonk += int(r.min < v * 0.5)
					if r.loin >= 0.6:
						print("  passe : %s à %d m/s, %s" % [p, v, r])
		ok(essais > 20 and arrete == essais and bonk == essais, "tuyau : on s'y cogne, %d fois sur %d" % [arrete, essais])
		# On saute dessus, on glisse jusqu'au bout, on repart.
		var a := l[2]
		var sens := (l[3] - l[2]).normalized()
		h().planche.descend()
		h().position = a - sens * 2.0 + Vector3.UP * 1.6
		h().planche.monte()
		h().velocity = sens * 18.0 - Vector3.UP
		h().planche.en_air = 0.3
		var glisse := 0
		var fin := 0
		for k in 900:
			await images(1)
			glisse += int(h().planche.rail >= 0)
			if glisse > 0 and h().planche.rail < 0:
				fin += 1
				if fin > 30:
					break
		ok(glisse > 120 and h().position.distance_to(l[-1]) < 25.0, "sauté dessus, il glisse jusqu'au bout (%d images)" % glisse)
	h().planche.descend()
	var l: PackedVector3Array = m().plaine.rails[0]
	var q := l[4].lerp(l[5], 0.5)
	var t := (l[5] - l[4]).cross(Vector3.UP).normalized()
	h().position = q - t * 4.0
	h().position.y = m().sol_sous(h().position) + 0.2
	h().velocity = Vector3.ZERO
	for k in 150:
		h().entree = Vector2(t.x, t.z).rotated(m().camera.lacet)
		await images(1)
	h().entree = Vector2.ZERO
	ok((h().position - q).dot(t) < 0.0, "à pied aussi, le tuyau arrête")


func _vue(p: Portail, recul: Vector3, nom: String, vise := Vector3.UP * 3.2) -> void:
	var d := p.global_basis * recul
	h().position = p.global_position + d
	h().position.y = m().sol_sous(h().position) + 0.2
	var v := (p.global_position - h().position) * Vector3(1, 0, 1)
	h().tourne_vers(v.normalized())
	m().camera.lacet = atan2(-v.x, -v.z)
	await images(70)
	await essai.photo(nom)


func captures() -> void:
	RenderingServer.render_loop_enabled = false
	Jeu.cles.erase(VillageChutt.CLE)
	Barrages.leves = true
	essai._calme()
	m().commence(12)
	ui().en_partie()
	await images(200)
	h().carrure.points = 0
	h().competences.points = 0
	m()._renfort = 9999.0
	if m() is Normopole:  # ZONE=normopole : l'arche de là-bas seulement.
		await _vue(m().portail_vers(Mondes.MORNEVILLE), Vector3(2, 0, 19), "arche-morneville")
		RenderingServer.render_loop_enabled = true
		return
	await _vue(m().portail_vers(Mondes.POURSUITE), Vector3(-4, 0, 20), "arche-poursuite")
	await _vue(m().portail_vers(Mondes.CHUTT), Vector3(-1, 0, 13), "arche-chutt")
	await _vue(m().portail_vers(Mondes.NORMOPOLE), Vector3(-3, 0, 19), "arche-normopole")
	var l := m().plaine.rails[0]
	var t := (l[5] - l[4]).cross(Vector3.UP).normalized()
	h().position = l[4] - t * 12.0
	h().position.y = m().sol_sous(h().position) + 1.0
	h().tourne_vers(t)
	m().camera.lacet = atan2(-t.x, -t.z)
	h().planche.monte()
	await images(30)
	h()._cap = atan2(-t.x, -t.z)
	h().velocity = t * 24.0
	for k in 60:
		await images(1)
		if h()._etourdi > 0.0:
			break
	await images(6)
	await essai.photo("rampe-bonk")
	h().planche.descend()
	await passe(Mondes.CHUTT)
	await essai._lis()
	await images(150)
	await _vue(m().portails[0], Vector3(2, 0, 12), "/tmp/vues/retour-chutt")
	await passe("monde")
	await passe(Mondes.MORNEVILLE)
	await images(20)
	await essai.photo("/tmp/vues/arrivee-morneville")
	await _vue(m().portails[0], Vector3(1, 0, 14), "/tmp/vues/retour-morneville")
