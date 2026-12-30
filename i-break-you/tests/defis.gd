extends Node
## Essais des défis de destruction (voir scripts/defis.gd), lancés par essai.gd :
##   defis     charge chaque défi, vérifie ses règles, sa fin, ses médailles, et le retour à la partie laissée au stand ;
##   defis-mesure ID  joue un défi de plein de façons et affiche les scores, pour régler les médailles ;
##   captures-defis  refait leurs images.

var essai: Node
var bilan := {}


func ui() -> Interface:
	return essai.principal.interface


func t() -> TerrainDefi:
	return essai.monde() as TerrainDefi


func _rang(id: String) -> int:
	return Defis.LISTE.find_custom(func(d: Dictionary) -> bool: return d.id == id)


## Droit au but : sans écran de chargement ni tour de caméra.
func charge(k: int) -> TerrainDefi:
	get_tree().paused = false
	ui()._ferme_popup(false)
	essai.principal._change_monde(TerrainDefi.new(k))
	await t().peuple()
	ui().en_partie()
	ui()._menu.visible = false
	t().sans_arret = true
	bilan = {}
	t().termine.connect(func(x: Dictionary) -> void: bilan = x)
	t().commence(0, true)
	while t().etape < TerrainDefi.E.JEU:
		await essai.images(5)
	return t()


## Attend le résultat, et rend son bilan.
func fin(max_s := 40.0) -> Dictionary:
	for k in int(max_s * 6):
		if not bilan.is_empty():
			break
		await essai.images(10)
	return bilan


func pose(x: float, z: float, vers: Vector3) -> void:
	var h := t().heros
	h.position = Vector3(x, t().hauteur(x, z) + 0.1, z)
	h.velocity = Vector3.ZERO
	h.tourne_vers(vers)
	t().camera.lacet = atan2(-vers.x, -vers.z)
	await essai.images(20)


# --- Vérifications --------------------------------------------------------------

func joue() -> void:
	var garde := Jeu.records.duplicate()
	Jeu.records = {}
	if "suite" in OS.get_cmdline_user_args():
		await _voisins()
		await _temps()
		await _aller_retour()
		return
	await _cartes()
	await _un_coup()
	await _bombes()
	await _jets()
	await _chute()
	await _voisins()
	await _temps()
	await _aller_retour()
	Jeu.records = garde
	Jeu.enregistre()


func _cartes() -> void:
	essai.verifie(Defis.est(-10) and Defis.est(-15) and not Defis.est(-9) and not Defis.est(-16) and not Defis.est(-35), "les codes des défis ne marchent sur aucun autre mode")
	for k in Defis.LISTE.size():
		var d: Dictionary = Defis.LISTE[k]
		var brute: Variant = JSON.parse_string(FileAccess.get_file_as_string(Defis.chemin(d.id)))
		var c := Carte.ouvre(Defis.chemin(d.id))
		essai.verifie(c != null and c.ajoute.size() == brute.ajoute.size(), "%s : la carte se lit en entier (%d choses)" % [d.id, c.ajoute.size() if c else 0])
		await charge(k)
		var m := t()
		var bati := c.ajoute.filter(func(a: Dictionary) -> bool: return a.genre in ["batiment", "metier"])
		essai.verifie(m.batiments.size() >= bati.size() and m._norma.size() + m._gens.size() == m.batiments.size(), "%s : tous ses bâtiments sont là (%d)" % [d.id, bati.size()])
		var dehors := c.ajoute.filter(func(a: Dictionary) -> bool: return m.refus_ici(a.x, a.z, maxf(Carte.emprise(a).x, Carte.emprise(a).y) * 0.8 if a in bati else 0.0) != "")
		essai.verifie(dehors.is_empty(), "%s : rien hors du terrain" % d.id)
		var serres := 0
		for i in m.batiments.size():
			for j in i:
				serres += int(m.batiments[i].boite_englobante().grow(-0.1).intersects(m.batiments[j].boite_englobante()))
		essai.verifie(serres == 0, "%s : aucun bâtiment dans un autre" % d.id)
		await essai.images(60)
		essai.verifie(m.note() == 0.0 and m.etape == TerrainDefi.E.JEU, "%s : rien ne tombe tout seul" % d.id)
		essai.verifie(m.niveau == d.niveau and m.heros.carrure.points == 0, "%s : la force est prêtée (niveau %d)" % [d.id, d.niveau])


func _un_coup() -> void:
	await charge(_rang("un-coup"))
	var h := t().heros
	await essai.coup()
	await essai.images(60)
	essai.verifie(t().faits == 0 and t().etape == TerrainDefi.E.JEU, "un coup dans le vide ne compte pas")
	h.pouvoirs.remplis(0)
	essai.verifie(not h.lance_pouvoir(0), "pas de pouvoir quand les coups sont comptés")
	var o: Objet = t().objets.filter(func(x: Objet) -> bool: return x.explosif)[0]
	await pose(o.position.x + 2.0, o.position.z, Vector3.LEFT)
	await essai.coup()
	await essai.images(60)
	essai.verifie(t().faits == 1 and t().etape == TerrainDefi.E.ATTENTE and h.interdit, "un coup qui porte, et c'est fini")
	var b := await fin()
	essai.verifie(b.medaille == Defis.M.OR and b.record and Defis.medaille(0) == Defis.M.OR, "la bonne caisse fait tout tomber : %s" % Defis.dit(0, b.note))
	essai.verifie(get_tree().paused and ui()._popup != null, "le résultat s'affiche")
	essai.verifie(t().xp == Puissance.seuil(23) and t().pieces == 0 and t().butin.au_sol[0].is_empty(), "rien ne se gagne dans un défi")
	essai.verifie(not Defis.retiens(0, 10.0, 1) and Defis.record(0) == b.note and Defis.medaille(0) == Defis.M.OR, "un moins bon score n'efface pas le record")


func _bombes() -> void:
	await charge(_rang("trois-bombes"))
	var m := t()
	await pose(0, 0, Vector3.FORWARD)
	var b0 := m.batiments[0]
	await pose(b0.position.x, b0.position.z + 4.4, Vector3.FORWARD)
	await essai.coup(40)
	await essai.images(60)
	essai.verifie(m.note() == 0.0, "les poings ne servent à rien")
	for k in 3:
		await pose(b0.position.x, b0.position.z + 14.0 - 2.0 * k, Vector3.FORWARD)
		essai.verifie(m.bombes.lance() and not m.fini, "bombe %d" % (k + 1))
		await essai.images(90)
	essai.verifie(m.faits == 3 and not m.bombes.lance(), "trois bombes, pas une de plus")
	var b := await fin()
	essai.verifie(b.note > 0.0, "les bombes ont cassé : %d %%" % b.note)


func _jets() -> void:
	await charge(_rang("demenageur"))
	for j in 3:
		await _jette(1)
	essai.verifie(t().faits == 3 and t().heros.fardeau.ferme and not t().heros.fardeau.souleve(), "trois maisons jetées, et plus rien à soulever")
	var b := await fin()
	essai.verifie(b.medaille > 0, "le déménagement a fait du dégât : %d %%" % b.note)


func _chute() -> void:
	await charge(_rang("meteorite"))
	var h := t().heros
	essai.verifie(h.envol.vole and h.position.y > 80.0, "il part en plein vol")
	h.position = Vector3(0, 40, -52)
	h.velocity = Vector3.ZERO
	await essai.images(3)
	await essai.coup()
	var b := await fin()
	essai.verifie(t().faits == 1 and b.medaille >= Defis.M.ARGENT and b.gens == 0.0, "une chute basse et bien visée épargne les voisins : %d" % b.note)


func _voisins() -> void:
	var k := _rang("voisins")
	await charge(k)
	t().reste = 0.5
	var b := await fin()
	essai.verifie(b.rate and b.medaille == 0 and Defis.record(k) < 0.0, "des tours debout : raté, sans record")
	await charge(k)
	await _fauche_tout(true)
	b = await fin()
	essai.verifie(not b.rate and b.medaille == Defis.M.OR, "du bon côté, les voisins dorment encore : %s" % Defis.dit(k, b.note))
	await charge(k)
	t().explosions.explose(t()._gens[0].position + Vector3(3.6, 0.8, 0))
	await essai.images(30)
	essai.verifie(t().degats_voisins() > 0 and t().voisinage.colere == 0.0 and t().voisinage.ardoise == 0, "les dégâts se comptent, mais personne n'envoie la note")


func _temps() -> void:
	var k := _rang("table-rase")
	await charge(k)
	var m := t()
	essai.verifie(not m.heros.sobre, "tout est permis contre la montre")
	m.heros.blesse(100000.0)
	essai.verifie(m.heros.vie >= 1.0 and not m.heros.panne.active(), "il ne tombe pas en panne")
	m.explosions.allume(m.objets.filter(func(o: Objet) -> bool: return o.explosif)[0])
	m.reste = 1.0
	await essai.images(75)
	essai.verifie(m.etape == TerrainDefi.E.ATTENTE and m.heros.interdit, "le temps passé, on ne tape plus")
	var b := await fin()
	essai.verifie(b.note > 0.0 and is_equal_approx(b.note, m.note()), "ce qui tombait encore compte : %s" % Defis.dit(k, b.note))


## Par les vrais boutons : du stand au défi, puis retour à la partie, et la prime une seule fois.
func _aller_retour() -> void:
	var p: Node = essai.principal
	ui()._ferme_popup(false)  # Le résultat de l'essai précédent.
	get_tree().paused = false
	p._recommencer(false)
	await essai.images(20)
	ui().demarre(12)
	await essai.images(30)
	var m: Monde = essai.monde()
	var g := m.guichet
	var genants := m.batiments.filter(func(b: Batiment) -> bool: return b.boite_englobante().grow(3.5).has_point(g.position + Vector3.UP)).size()
	genants += m.objets.filter(func(o: Objet) -> bool: return o.position.distance_to(g.position) < 3.0).size()
	essai.verifie(genants == 0, "le stand a la place (%d gêneurs)" % genants)
	essai.verifie(not g.proche(), "de loin, pas de bouton")
	m.explosions.explose(m.batiments[3].position + Vector3(4.6, 0.8, 0))
	await essai.images(200)
	var restants: int = m.batiments[3].restants
	m.heros.position = m.sol_pose(Vector2(g.devant().x, g.devant().z)) + Vector3.UP * 0.1
	m.heros.velocity = Vector3.ZERO
	await essai.images(20)
	essai.verifie(g.proche(), "devant le stand, le bouton arrive")
	Jeu.records = {}
	Defis.retiens(0, 100.0, 3)
	Defis.retiens(1, 1.0, 1)
	m.voisinage.ardoise = 0  # La maison cassée plus haut : ses réparations passeraient avant.
	var sous := m.pieces
	var points := m.heros.carrure.points
	ui().defis.au_stand()
	await essai.images(5)
	var du: int = Defis.PIECES[1] * 2 + Defis.PIECES[2] + Defis.PIECES[3]
	essai.verifie(m.pieces == sous + du and m.heros.carrure.points == points + 1, "les médailles sont payées : %d pièces (reçu %d, muscle +%d, dette %d)" % [du, m.pieces - sous, m.heros.carrure.points - points, m.voisinage.ardoise])
	g.paie()
	essai.verifie(m.pieces == sous + du, "une seule fois")
	ui().defis.part(5)
	for k in 600:
		await essai.images(1)
		if t() and t().en_jeu:
			break
	essai.verifie(t() != null and t().etape == TerrainDefi.E.VISITE and not get_tree().paused, "l'écran de chargement mène au tour de caméra")
	await essai.images(20)
	var doigt := InputEventScreenTouch.new()
	doigt.pressed = true
	doigt.position = Vector2(600, 300)
	Input.parse_input_event(doigt)
	await essai.images(20)
	essai.verifie(t().etape == TerrainDefi.E.DECOMPTE, "toucher l'écran passe le tour")
	await essai.images(130)
	essai.verifie(t().etape == TerrainDefi.E.JEU and not t().heros.fige, "et c'est parti")
	essai.verifie(not t().sauvegarde.possible(), "un défi ne se sauvegarde pas")
	ui().pause()
	await essai.images(5)
	ui().quitter_defi.emit()
	for k in 600:
		await essai.images(1)
		if not essai.monde() is TerrainDefi and essai.monde().en_jeu:
			break
	await essai.images(60)
	m = essai.monde()
	essai.verifie(not m is TerrainDefi and m.niveau == 12 and m.pieces == sous + du, "retour à la partie, avec ses pièces")
	essai.verifie(m.batiments[3].restants == restants and restants < m.batiments[3].total, "ce qui était cassé l'est toujours")
	essai.verifie(m.guichet.proche() and not m.heros.fige, "il est devant le stand")
	essai.verifie(Defis.du(m.defis_payes).pieces == 0, "la prime est notée dans la partie")


# --- Images ---------------------------------------------------------------------

func captures() -> void:
	RenderingServer.render_loop_enabled = false  # Bien plus rapide ; photo() la rallume. Va avec --fixed-fps.
	var args := OS.get_cmdline_user_args()
	var garde := Jeu.records.duplicate()
	Jeu.records = {}
	Defis.retiens(0, 59.0, 2)
	Defis.retiens(1, 1048200.0, 3)
	Defis.retiens(3, 51.0, 1)
	var quoi := args[1] if args.size() > 1 else ""
	if quoi in ["", "menu"]:
		await essai.images(70)
		await essai.photo("defis-menu")
		ui().defis.choix()
		await essai.images(40)
		await essai.photo("defis-choix")
		ui()._ferme_popup(false)
		ui().demarre(12)
		await essai.images(30)
		var g: Guichet = essai.monde().guichet
		var h: Heros = essai.monde().heros
		h.position = essai.monde().sol_pose(Vector2(g.devant().x + 1.0, g.devant().z + 0.5))
		h.tourne_vers(g.position - h.position)
		essai.monde().ennemis.clear()
		essai.monde().camera.lacet = h._cap - 0.5
		await essai.images(420)
		await essai.photo("defis-stand")
		ui().defis.part(1)
		while ui().get_children().filter(func(n: Node) -> bool: return n is Chargement and n._vu > 0.45).is_empty():
			await essai.images(1)
		await essai.photo("defis-chargement")
		while not t() or not t().en_jeu:
			await essai.images(1)
		await essai.images(80)
		await essai.photo("defis-annonce")
	for k in Defis.LISTE.size():
		var id: String = Defis.LISTE[k].id
		if quoi in ["", id]:
			await _photos(k, id)
	Jeu.records = garde
	Jeu.enregistre()


func _photos(k: int, id: String) -> void:
	await charge(k)
	var m := t()
	var v: Array = m.fiche.vue
	ui()._hud.visible = false
	m.camera.set_process(false)
	m.camera.global_transform = Transform3D(Basis.looking_at(v[1] - v[0]), v[0])
	await essai.images(8)
	await essai.photo("defi-" + id)
	m.camera.set_process(true)
	ui()._hud.visible = true
	var o: Array = m.objets.filter(func(x: Objet) -> bool: return x.explosif)
	match id:
		"un-coup":
			await pose(o[0].position.x + 2.4, o[0].position.z + 1.0, Vector3(-1, 0, -0.4))
			await essai.coup()
			await essai.images(190)
		"table-rase":
			await pose(-14, -26, Vector3(0, 0, -1))
			m.explosions.allume(o[2])
			await essai.coup(20)
			await essai.images(50)
			m.reste = 41.0
		"voisins":
			var b := m._norma[3]
			await pose(b.position.x + 4.6, b.position.z, Vector3.LEFT)
			m.heros.fauche_sens = 1
			await essai.coup(50)
			await essai.images(75)
		"trois-bombes":
			await pose(-17, -7, Vector3(0, 0, -1))
			m.bombes.lance()
			await essai.images(75)
		"demenageur":
			await pose(0, 0, Vector3.FORWARD)
			m.heros.fardeau.souleve()
			await essai.images(120)
		"meteorite":
			m.heros.position = Vector3(0, 60, -52)
			await essai.images(5)
			await essai.coup()
			await essai.images(32)
	await essai.photo("defi-%s-jeu" % id)
	if id in ["un-coup", "voisins"]:
		if id == "voisins":
			await _fauche_tout(true)
		await fin()
		await essai.images(100)
		await essai.photo("defi-%s-resultat" % id)


# --- Réglage --------------------------------------------------------------------

func mesure() -> void:
	var args := OS.get_cmdline_user_args()
	var k := _rang(args[1])
	if args.size() > 4:
		Defis.dossier = args[4]
	var de := int(args[2]) if args.size() > 2 else 0
	var pas := int(args[3]) if args.size() > 3 else 1
	match args[1]:
		"un-coup":
			var n := 999
			var i := de
			while i < n:
				await charge(k)
				var l := t().objets.filter(func(o: Objet) -> bool: return o.explosif)
				n = l.size()
				var p: Vector3 = l[i].position
				t().explosions.allume(l[i])
				t().faits = 1
				var b := await fin()
				print("caisse %d en (%d, %d) : %d %%, %d explosions" % [i, p.x, p.z, b.note, b.chaine])
				i += pas
		"trois-bombes":
			for essais in 6:
				await charge(k)
				for j in 3:
					var l := t().batiments.filter(func(b: Batiment) -> bool: return b.restants > b.total * 0.6)
					if l.is_empty():
						break
					var but: Vector3 = l.pick_random().position
					if essais % 2:  # Bien visé : au milieu de plusieurs.
						var mieux := -1.0
						for b: Batiment in l:
							for c: Batiment in l:
								var m := (b.position + c.position) * 0.5
								var s := 0.0
								for d: Batiment in l:
									s += maxf(0.0, 11.0 - d.position.distance_to(m))
								if s > mieux:
									mieux = s
									but = m
					t().bombes._saute(but + Vector3.UP * 0.8)
					t().bombes.stock -= 1
					await essai.images(150)
				var b := await fin()
				print("%s : %d %%" % ["visé" if essais % 2 else "au hasard", b.note])
		"meteorite":
			for x: Array in [[0, -52, 0.0], [0, -52, 0.1], [0, -52, 0.2], [0, -52, 0.35], [0, -52, 0.6], [0, -52, 1.0], [6, -52, 0.1], [0, -44, 0.2], [0, 0, 0.2]]:
				await charge(k)
				var h := t().heros
				var haut: float = lerpf(24.0, 178.0, x[2])
				h.position = Vector3(x[0], haut, x[1])
				h.envol.vole = true
				h.velocity = Vector3.ZERO
				await essai.images(3)
				h.bouton_frappe = true
				await essai.images(5)
				h.bouton_frappe = false
				var b := await fin()
				print("de %d m en (%d, %d) : %d, rayon %.0f, NORMA %d %%, voisins %d %%" % [haut, x[0], x[1], b.note, h.envol.rayon(), b.norma, b.gens])
		"voisins":
			for facon in 2:  # Le mauvais côté, puis le bon : une tour tombe vers celui qui la fauche.
				await charge(k)
				await _fauche_tout(facon == 1)
				var b := await fin(90.0)
				print("%s : %s, rate %s, en %.0f s, reste %d tours" % ["bien" if facon else "mal", Defis.dit(k, b.note), b.rate, 150.0 - t().reste, t().debout()])
		"table-rase":
			await charge(k)
			var n := await _robot_presse()
			var b := await fin(90.0)
			print("robot : %s en %d coups, %d explosions" % [Defis.dit(k, b.note), n, b.chaine])
		"demenageur":
			for essais in [1, 4, 5]:
				await charge(k)
				for j in 3:
					await _jette(essais)
				var b := await fin()
				print("lancer %d : %d %%, %d explosions" % [essais, b.note, b.chaine])
		_:
			await charge(k)
			print("%d bâtiments, %d blocs" % [t().batiments.size(), t().batiments.reduce(func(s: int, b: Batiment) -> int: return s + b.total, 0)])


## Va près de chaque tour grise et la fauche, en se tenant du côté le plus dégagé (ou le plus encombré).
func _fauche_tout(bien: bool) -> void:
	var m := t()
	for b in m._norma:
		var mieux := Vector3.FORWARD
		var score := INF
		for d: Vector3 in [Vector3.FORWARD, Vector3.BACK, Vector3.LEFT, Vector3.RIGHT]:
			var s := 0.0
			for g in m._gens:
				for l: float in [5.0, 9.0, 13.0]:
					s += maxf(0.0, 7.0 - (b.position + d * l).distance_to(g.position))
			s = s if bien else -s
			if s < score:
				score = s
				mieux = d
		for coup in 6:
			if b.detruit or m.etape != TerrainDefi.E.JEU:
				break
			var loin := b.taille.x * Batiment.T * 0.5 + 1.0
			await pose(b.position.x + mieux.x * loin, b.position.z + mieux.z * loin, -mieux)
			m.heros.fauche_sens = 1
			await essai.coup(50)
			await essai.images(90)
			await essai.images(60)


## Un joueur pressé : il court d'un bâtiment à l'autre et tape, à une seconde le trajet.
func _robot_presse() -> int:
	var m := t()
	var n := 0
	while m.etape == TerrainDefi.E.JEU:
		var l := m.batiments.filter(func(b: Batiment) -> bool: return b.restants > b.total * 0.3)
		if l.is_empty():
			break
		l.sort_custom(func(a: Batiment, b: Batiment) -> bool: return a.position.distance_to(m.heros.position) < b.position.distance_to(m.heros.position))
		var b: Batiment = l[0]
		var d := (m.heros.position - b.position) * Vector3(1, 0, 1)
		d = Vector3(signf(d.x), 0, 0) if absf(d.x) > absf(d.z) else Vector3(0, 0, signf(d.z) if d.z else 1.0)
		await pose(b.position.x + d.x * 5.2, b.position.z + d.z * 5.2, -d)
		m.heros.fauche_sens = 1
		await essai.coup(25)
		n += 1
		await essai.images(55)
	return n


## Soulève la maison la plus proche du départ et la jette sur le tas.
func _jette(facon: int) -> void:
	var m := t()
	var l := m.batiments.filter(func(b: Batiment) -> bool: return b.restants > 12 and b.position.z > -20.0)
	if l.is_empty():
		return
	var b: Batiment = l[0]
	await pose(b.position.x, b.position.z + 5.0, Vector3.FORWARD)
	m.heros.fardeau.souleve()
	await essai.images(110)
	var but := Vector3([0.0, -14.0, 14.0][m.faits] if facon % 2 else 0.0, 0, -54.0 if facon < 2 else -40.0)
	m.heros.tourne_vers(but - m.heros.position)
	m.camera.lacet = m.heros._cap
	if facon == 3:
		m.heros.position = Vector3(but.x, m.heros.position.y, -22.0)
	if facon >= 4:  # Une rangée à la fois, de près.
		m.heros.position = Vector3([-7.0, 0.0, 7.0][m.faits] if facon == 5 else 0.0, m.heros.position.y, [-26.0, -41.0, -56.0][m.faits])
		m.heros.tourne_vers(Vector3.FORWARD)
	await essai.images(20)
	var p := m.heros.position
	await essai.coup(2)
	await essai.images(200)
	var reste := {}
	for x in m.batiments:
		reste[int(x.position.z)] = str(reste.get(int(x.position.z), "")) + " %d%%" % (100 * x.restants / x.total)
	print("  jeté de ", p, " ", reste)
