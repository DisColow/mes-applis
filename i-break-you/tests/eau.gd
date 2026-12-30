extends Node
## Essais des rivières et des lacs (voir scripts/eau.gd et scripts/nage.gd), lancés par essai.gd :
##   eau           creuse, planche au-dessus, nage, plongée, sorties, trésors, ennemis, carte de l'éditeur ;
##   captures-eau  refait leurs images ;
##   cascades      entre derrière chacune, ouvre son coffre, ressort par la corniche ; captures-cascades refait leurs images ;
##   places-cascades  cherche où en poser une sans gêner ;
##   vue-eau       la plaine vue du ciel, dans /tmp/vues.

var essai: Node


func joue() -> void:
	await call(essai.mode.replace("-", "_"))


func vue_eau() -> void:
	RenderingServer.render_loop_enabled = false
	await essai.images(30)
	var m: Monde = essai.monde()
	essai._calme()
	m.commence(1)
	essai.principal.interface.visible = false
	m.camera.set_process(false)
	for n in m.nuages:
		n.visible = false
	for p: Array in [["mare", Vector3(-20, 14, 24), Vector3(-43, 0, 4)], ["lac", Vector3(255, 40, 30), Vector3(300, 8, -25)], ["riviere", Vector3(300, 45, -80), Vector3(275, 5, -170)],
			["pont", Vector3(47, 12, -14), Vector3(59, -2, -44)], ["embouchure", Vector3(325, 26, -20), Vector3(296, 8, -60)], ["ras", Vector3(272, 14, -140), Vector3(283, 9, -165)], ["bouche", Vector3(300, 13, -36), Vector3(302, 8, -62)]]:
		m.heros.position = essai.au_sol(p[2].x + 25, p[2].z)
		m.camera.position = p[1]
		m.camera.look_at(p[2])
		await essai.images(6)
		await essai.photo("/tmp/vues/eau-" + p[0])
	m.camera.projection = Camera3D.PROJECTION_ORTHOGONAL
	m.ambiance.fog_enabled = false
	m.camera.size = 440
	m.camera.position = Vector3(285, 200, -160)
	m.camera.rotation = Vector3(-PI / 2, 0, 0)
	await essai.images(4)
	await essai.photo("/tmp/vues/eau-plaine")
	RenderingServer.render_loop_enabled = true


func h() -> Heros:
	return m().heros


func m() -> Monde:
	return essai.monde()


func ok(oui: bool, quoi: String) -> void:
	essai.verifie(oui, quoi)


func images(n: int) -> void:
	await essai.images(n)


func _debut(niveau := 1) -> void:
	essai._calme()
	m().commence(niveau)
	m().temps = 10.0
	essai.principal.interface._menu.visible = false
	essai.principal.interface._hud.visible = true


func _pose(p: Vector3) -> void:
	h().nage.arrete()
	h().envol.arrete()
	h().position = p
	h()._depart = p
	h().velocity = Vector3.ZERO
	h().entree = Vector2.ZERO
	h().saut_tenu = false
	h().nage.descend = false


func _lac(k: int) -> Dictionary:
	return m().eau.corps[k]


## Le manche vers un point, quelle que soit la caméra.
func _vers(p: Vector3) -> void:
	var d := p - h().position
	h().entree = Vector2(d.x, d.z).normalized().rotated(m().camera.lacet)


func eau() -> void:
	await images(20)
	var e := m().eau
	# Les lits.
	ok(e.corps.size() == Eau.PLACES.size() + e.cascades.size() and e.cascades.size() == 3, "toutes les étendues d'eau sont là")
	for c in e.corps:
		if c.quoi == "lac" and not c.has("noye"):
			ok(absf(e.profondeur(c.x, c.z) - c.prof) < 1.0, "le lac en %d, %d a sa profondeur : %.1f m" % [c.x, c.z, e.profondeur(c.x, c.z)])
			var sec := 0
			for p in Eau.rive(c, 40, 6.0):
				sec += int(e.surface(p.x, p.y) == Eau.SEC)
			ok(sec >= 30, "à six mètres de la rive, on est au sec (%d sur 40)" % sec)
		elif c.quoi == "riviere":
			var pts := Eau.trace(c)
			var avant := INF
			var remonte := 0
			var trous := 0
			for p in pts:
				var y := e.surface(p.x, p.y)
				trous += int(y == Eau.SEC)
				if y != Eau.SEC:
					remonte += int(y > avant + 0.12)
					avant = y
			ok(trous == 0, "la rivière coule sans interruption (%d trous)" % trous)
			ok(remonte == 0, "elle ne remonte jamais (%d)" % remonte)
	ok(e.surface(58, -30) != Eau.SEC and e.surface(58, Plaine.PASSAGE) == Eau.SEC, "il y a de l'eau de part et d'autre du pont, pas dessus")
	for l: Array in [["la route", m().plaine.route_boucle], ["l'accès", m().plaine._acces()], ["le sentier du bois", m().plaine.sentier]]:
		var noyes := 0
		for p: Vector2 in l[1]:
			noyes += int(e.surface(p.x, p.y) != Eau.SEC)
		ok(noyes == 0, "%s reste au sec (%d points noyés)" % [l[0], noyes])
	for t in m().plaine.tremplins:
		ok(e.surface(t.x, t.z) == Eau.SEC, "le tremplin en %d, %d reste au sec" % [t.x, t.z])
	for o in m().objets:
		if e.profondeur(o.position.x, o.position.z) > 0.3:
			ok(false, "un objet a les pieds dans l'eau : %s en %s" % [o.modele, o.position])
	for b in m().batiments:
		ok(e.surface(b.position.x, b.position.z) == Eau.SEC, "bâtiment au sec") if e.surface(b.position.x, b.position.z) != Eau.SEC else null
	var arbres := 0
	for a in m().plaine.arbres:
		arbres += int(a.vivant and e.surface(a.p.x, a.p.z) != Eau.SEC)
	ok(arbres == 0, "aucun arbre dans l'eau (%d)" % arbres)

	# La planche.
	_debut()
	var lac := _lac(1)
	var y: float = lac.niveau
	_pose(Vector3(lac.x - 45.0, m().hauteur(lac.x - 45.0, lac.z) + 1.0, lac.z))
	h()._cap = -PI / 2
	h().monte_descend()
	h().planche.veut_gaz = true
	var bas := INF
	var haut := -INF
	var sur := 0
	for k in 400:
		await images(1)
		if h().planche.sur_eau and e.surface(h().position.x, h().position.z) != Eau.SEC:
			sur += 1
			if sur > 8:
				bas = minf(bas, h().position.y - e.surface(h().position.x, h().position.z))
				haut = maxf(haut, h().position.y - e.surface(h().position.x, h().position.z))
		if h().position.x > lac.x + 36.0:
			break
	ok(sur > 60, "la planche traverse le lac (%d pas sur l'eau)" % sur)
	ok(bas > 0.25 and haut < 1.4, "elle lévite juste au-dessus : entre %.2f et %.2f m" % [bas, haut])
	ok(h().planche.active and not h().nage.actif, "personne n'est mouillé")
	# La rivière dans toute sa longueur.
	var riv: PackedVector2Array = Eau.trace(m().eau.corps.filter(func(c: Dictionary) -> bool: return c.quoi == "riviere")[0])
	_pose(Vector3(riv[4].x, m().eau.surface(riv[4].x, riv[4].y) + 1.0, riv[4].y))
	var pas := 4
	var sec := 0
	for k in 2400:
		while pas < riv.size() - 1 and Vector2(h().position.x, h().position.z).distance_to(riv[pas]) < 7.0:
			pas += 1
		var d := riv[pas] - Vector2(h().position.x, h().position.z)
		var ecart := angle_difference(h()._cap, atan2(-d.x, -d.y))
		h().entree = Vector2(clampf(-ecart * 2.0, -1.0, 1.0), 0)
		h().planche.veut_gaz = Vector2(h().velocity.x, h().velocity.z).length() < 15.0
		await images(1)
		sec = maxi(sec, 0) + int(not h().planche.sur_eau)
		if pas >= riv.size() - 1:
			break
	ok(pas >= riv.size() - 1, "elle descend toute la rivière jusqu'au lac (point %d sur %d, %d pas hors de l'eau)" % [pas, riv.size() - 1, sec])
	h().planche.veut_gaz = false
	h().entree = Vector2.ZERO
	# À l'arrêt, puis on en descend : à l'eau !
	_pose(Vector3(lac.x + 6.0, y + 0.6, lac.z + 3.0))
	await images(120)
	ok(h().planche.active and absf(h().position.y - y - Planche.VOL) < 0.25, "à l'arrêt, elle flotte au-dessus de l'eau (%.2f)" % (h().position.y - y))
	h().monte_descend()
	await images(150)
	ok(h().nage.actif and not h().nage.plonge, "en descendre au milieu du lac met Ibrek à la nage")
	ok(absf(h().position.y - (y - h().nage.flot())) < 0.2, "il flotte, la tête dehors")

	# Nager jusqu'à la rive et en sortir à pied.
	var but := Vector3(lac.x - 48.0, 0, lac.z)
	var a_pied := false
	for k in 900:
		_vers(but)
		await images(1)
		if not h().nage.actif and h().is_on_floor() and e.surface(h().position.x, h().position.z) == Eau.SEC:
			a_pied = true
			break
	ok(a_pied, "il nage jusqu'à la rive et marche au sec")
	# Et y retourner à pied : il finit par flotter.
	for k in 600:
		_vers(Vector3(lac.x, 0, lac.z))
		await images(1)
		if h().nage.actif:
			break
	ok(h().nage.actif, "il entre dans le lac en marchant, et se met à nager")

	# Plonger jusqu'au coffre.
	h().entree = Vector2.ZERO
	_pose(Vector3(lac.x + 4.0, y - 1.3, lac.z))
	await images(30)
	var pieces := m().pieces
	h().nage.descend = true
	for k in 240:
		await images(1)
		if h().is_on_floor() or h().position.y < m().hauteur(h().position.x, h().position.z) + 0.3:
			break
	ok(h().nage.plonge and h().position.y < y - 4.0, "PLONGER l'emmène au fond (%.1f m)" % (y - h().position.y))
	for k in 180:
		_vers(Vector3(lac.x, 0, lac.z))
		await images(1)
		if h().position.distance_to(Vector3(lac.x, h().position.y, lac.z)) < 1.0:
			break
	h().nage.descend = false
	h().entree = Vector2.ZERO
	await images(150)
	ok(Eau.cle(Eau.PLACES[1]) in m().eau.sauve(), "le coffre du lac s'ouvre")
	ok(m().pieces > pieces + 10, "ses pièces sont ramassées sous l'eau (%d)" % (m().pieces - pieces))
	h().vie = Heros.VIE_MAX
	h().blesse(20.0)
	ok(h().vie == Heros.VIE_MAX or not h().nage.plonge, "sous l'eau, NORMA ne le touche pas")
	ok(not h().roule() and not h().lance_pouvoir(0), "ni roulade ni pouvoir sous l'eau")
	h().bouton_frappe = true
	await images(4)
	h().bouton_frappe = false
	await images(3)
	ok(h()._frappe >= 0.0 and not h()._ecrase, "mais il sait encore taper")
	h().saut_tenu = true
	for k in 240:
		await images(1)
		if not h().nage.actif:
			break
	ok(not h().nage.actif and h().velocity.y > 6.0, "SAUT tenu : il remonte et jaillit hors de l'eau (%.1f m/s)" % h().velocity.y)
	h().saut_tenu = false
	await images(200)
	ok(h().nage.actif and not h().nage.plonge, "il retombe, refait surface tout seul et flotte")
	h().veut_sauter = true
	await images(3)
	ok(not h().nage.actif and h().velocity.y > 5.0, "SAUT en surface : il bondit hors de l'eau")
	await images(150)

	# Tomber de haut, le plongeon, et le plat.
	_pose(Vector3(lac.x + 8.0, y + 14.0, lac.z))
	h()._au_sol = false
	await images(5)
	h().bouton_frappe = true
	await images(3)
	h().bouton_frappe = false
	await images(200)
	ok(h().nage.actif and not h()._ecrase, "un plongeon piqué finit dans l'eau, sans se planter dedans")

	# La mare du hameau et la rivière du pont : on en sort.
	for p: Array in [[_lac(0).x, _lac(0).z], [58.0, -26.0], [58.0, -55.0]]:
		var yy := e.surface(p[0], p[1])
		_pose(Vector3(p[0], yy - 1.0, p[1]))
		await images(20)
		var sorti := false
		for sens: Vector3 in [Vector3(-1, 0, 0), Vector3(1, 0, 0)]:
			for k in 420:
				h().entree = Vector2(sens.x, sens.z).rotated(m().camera.lacet)
				if k % 45 == 10 and h().nage.actif:
					h().veut_sauter = true
				await images(1)
				if h().is_on_floor() and not h().nage.actif and e.surface(h().position.x, h().position.z) == Eau.SEC:
					sorti = true
					break
			if sorti:
				break
		h().entree = Vector2.ZERO
		ok(sorti, "il ressort de l'eau en %d, %d" % p)

	# Un ennemi à l'eau.
	var n := m().ennemis.size()
	_pose(Vector3(lac.x - 50.0, m().hauteur(lac.x - 50.0, lac.z) + 0.2, lac.z))
	m().ajoute_ennemi(Vector3(lac.x + 2.0, y + 1.0, lac.z), 0)
	var en: Ennemi = m().ennemis[-1]
	await images(200)
	ok(not is_instance_valid(en) or en.vole or not en in m().ennemis, "un automate tombé à l'eau grille")

	# Un trou dans la rive se remplit ; le sol creusé reste cohérent.
	var bord := Eau.rive(lac, 24, 1.0)[6]
	m().arrache_sol(Vector3(bord.x, 0, bord.y), 9.0, 3.0, Vector3.ZERO)
	await images(20)
	ok(e.profondeur(bord.x, bord.y) > 0.8, "un trou au bord du lac se remplit d'eau (%.1f m)" % e.profondeur(bord.x, bord.y))

	# Sauvegarde.
	var d := m().sauve()
	ok(Eau.cle(Eau.PLACES[1]) in d.eau and not Eau.cle(Eau.PLACES[0]) in d.eau, "le coffre ouvert est gardé avec la partie")

	# La carte : un lac et une rivière ajoutés, un lac enlevé, un autre déplacé.
	var c := Carte.new()
	c.ajoute = [{"id": 1, "genre": "eau", "quoi": "lac", "x": 200.0, "z": 20.0, "rot": 0.4, "rx": 9.0, "rz": 6.0, "prof": 3.0, "monte": 0.0},
		{"id": 2, "genre": "eau", "quoi": "riviere", "x": 420.0, "z": -100.0, "rot": 0.0, "l": 14.0, "prof": 3.0, "monte": 0.0, "pts": [0, 0, 10, -20, 0, -45]}]
	c.enleve[Eau.cle(Eau.PLACES[0])] = true
	c.bouge[Eau.cle(Eau.PLACES[1])] = [310.0, -20.0, 0.3]
	var c2 := Carte.lis(c.en_texte())
	ok(c2 != null and c2.ajoute.size() == 2 and c2.ajoute[1].pts.size() == 6, "l'eau passe par le fichier de l'éditeur")
	for faux: Variant in [{"id": 3, "genre": "eau", "quoi": "mer", "x": 0, "z": 0, "rot": 0}, {"id": 3, "genre": "eau", "quoi": "riviere", "x": 0, "z": 0, "rot": 0, "pts": [0, 0]}, {"id": 3, "genre": "eau", "quoi": "riviere", "x": 0, "z": 0, "rot": 0, "pts": "non"}]:
		ok(Carte._ajout(faux).is_empty(), "une eau abîmée est refusée")
	Carte.permise = true
	Carte.imposee = c2
	essai.principal._change_monde(Monde.new())
	await images(10)
	e = m().eau
	ok(e.surface(-43, 5) == Eau.SEC, "le lac enlevé n'est plus là")
	ok(e.surface(200, 20) != Eau.SEC and e.surface(425, -110) != Eau.SEC, "le lac et la rivière ajoutés sont là")
	ok(e.surface(300, -22) != Eau.SEC and absf(m().eau.corps[0].x - 310.0) < 0.1, "le grand lac a bougé")
	Carte.imposee = null
	Carte.permise = false


## Derrière les cascades : on y va, on ouvre, on ressort.
func cascades() -> void:
	await images(20)
	_debut()
	var e := m().eau
	ok(e.cascades.size() == 3, "trois cascades")
	for k in e.cascades.size():
		var c := e.cascades[k]
		var coffre: Dictionary = e.coffres.filter(func(x: Dictionary) -> bool: return x.get("cascade") == c)[0]
		var points: int = h().carrure.points
		var pieces: int = m().butin.au_sol[0].size() + m().pieces
		for q: Vector3 in [Vector3(0, 0, -1), Vector3(0, 0, -7), Vector3(2, 0, -4), Vector3(0, 0, 1)]:
			var g := c.to_global(q)
			ok(m().hauteur(g.x, g.z) < c.position.y + 0.5, "cascade %d : le sol ne perce pas le plancher (%.2f)" % [k, m().hauteur(g.x, g.z) - c.position.y])
		# Par l'eau, à travers le rideau.
		_pose(c.to_global(Vector3(0, -1.2, 8)))
		await images(30)
		ok(h().nage.actif, "on nage dans son bassin")
		for i in 420:
			_vers(c.to_global(Vector3(0, 0, -5)))
			var p := c.to_local(h().position)
			h().veut_sauter = p.z < 5.0 and h().nage.actif
			await images(1)
			if coffre.ouvert:
				break
		ok(coffre.ouvert and c.to_local(h().position).z < 0.0, "on entre derrière le rideau et le coffre s'ouvre (%s)" % c.to_local(h().position))
		h().entree = Vector2.ZERO
		await images(90)
		ok(c.ouvert > 0.9 or c.to_local(m().camera.position).z < Cascade.RIDEAU, "de l'intérieur, on voit au travers")
		ok(h().carrure.points == points + 1 and m().butin.au_sol[0].size() + m().pieces > pieces, "des pièces et un point de muscle")
		# On ressort par la corniche, à pied, puis on revient par l'autre côté.
		for s: float in [-1.0, 1.0]:
			_pose(c.to_global(Vector3(s * (Cascade.demi_falaise(c.large) + 2.6), 2.5, 1.0)))
			await images(40)
			for i in 400:
				var p := c.to_local(h().position)
				_vers(c.to_global(Vector3(0, 0, 0.9) if absf(p.x) > 1.0 else Vector3(0, 0, -4)))
				h().veut_sauter = i % 60 == 59
				await images(1)
				if p.z < -2.5:
					break
			ok(c.to_local(h().position).z < -2.0, "la corniche mène à la grotte, côté %d (%s)" % [s, c.to_local(h().position)])
	var garde: Array = e.sauve()
	ok(garde.size() == 3, "les coffres ouverts sont gardés")
	# Posée par l'éditeur.
	var c := Carte.new()
	c.ajoute.append({"id": 1, "genre": "eau", "quoi": "cascade", "x": 210.0, "z": -110.0, "rot": 0.6, "l": 10.0, "h": 14.0, "monte": 0.0})
	c.enleve[Eau.cle(Eau.PLACES[4])] = true
	var c2 := Carte.lis(c.en_texte())
	ok(c2 != null and c2.ajoute.size() == 1 and c2.ajoute[0].h == 14.0, "la cascade passe par le fichier de l'éditeur")
	Carte.permise = true
	Carte.imposee = c2
	essai.principal._change_monde(Monde.new())
	await images(10)
	ok(m().eau.cascades.size() == 3 and m().eau.cascades.any(func(x: Cascade) -> bool: return x.large == 10.0), "elle est dans le jeu, et celle qu'on a enlevée n'y est plus")
	Carte.imposee = null
	Carte.permise = false


## Où poser une cascade sans gêner : loin des routes, tremplins, camps, rails, arbres et cours d'eau.
func places_cascades() -> void:
	await images(10)
	var p := m().plaine
	var genes := []
	for q in p.route_boucle:
		genes.append([q, 17.0])
	for q in p.sentier:
		genes.append([q, 14.0])
	for t in p.tremplins:
		genes.append([Vector2(t.x, t.z), 24.0])
	for r in p.rails:
		for q in r:
			genes.append([Vector2(q.x, q.z), 13.0])
	for o in m().objets:
		genes.append([Vector2(o.position.x, o.position.z), 17.0])
	var bons := []
	for x in range(110, 480, 6):
		for z in range(-350, 30, 6):
			var q := Vector2(x, z)
			var marge := INF
			for g: Array in genes:
				marge = minf(marge, q.distance_to(g[0]) - g[1])
			if marge < 0.0 or Camps.dedans(q, 18.0) or m().eau.mouille(x, z, 18.0):
				continue
			var arbres := p.arbres.filter(func(a: Dictionary) -> bool: return Vector2(a.p.x, a.p.z).distance_to(q) < 15.0).size()
			if arbres < 4:
				bons.append([marge, q, arbres])
	bons.sort_custom(func(a: Array, b: Array) -> bool: return a[0] > b[0])
	print("PLACES ", bons.slice(0, 30))
	for c in m().eau.cascades:
		var d := INF
		for q in p.route_boucle:
			d = minf(d, 0.0 if Cascade.dans_la_roche(c.fiche, q) else q.distance_to(Vector2(c.position.x, c.position.z)))
		print("ROUTE ", c.position, " ", d)


func captures_cascades() -> void:
	RenderingServer.render_loop_enabled = false  # Rapide, mais il faut garder --fixed-fps 60.
	await images(30)
	_debut()
	var ui: Interface = essai.principal.interface
	var cam := m().camera
	ui._hud.visible = false
	cam.set_process(false)
	for k in 3:
		var c := m().eau.cascades[k]
		_pose(c.to_global(Vector3(3, 0.6, 14)))
		for v: Array in [["face", Vector3(-7, 5, 25), Vector3(0, c.haut * 0.42, 0)], ["cote", Vector3(24, 11, 16), Vector3(0, c.haut * 0.4, -5)], ["dos", Vector3(-22, c.haut + 5, -28), Vector3(0, 4, -4)]]:
			cam.position = c.to_global(v[1])
			cam.position.y = maxf(cam.position.y, m().hauteur(cam.position.x, cam.position.z) + 1.5)
			cam.look_at(c.to_global(v[2]))
			await images(12)
			await essai.photo("/tmp/vues/cascade-%d-%s" % [k, v[0]])
	cam.set_process(true)
	ui._hud.visible = true
	var c := m().eau.cascades[1]
	cam.lacet = c.rotation.y
	cam.tangage = -0.12
	_pose(c.to_global(Vector3(0, -1.2, 10)))
	await images(70)
	await essai.photo("cascade-bassin")
	_pose(c.to_global(Vector3(0, 0.8, -1.0)))
	await images(70)
	_pose(c.to_global(Vector3(0, 0.8, -1.8)))
	h()._cap = c.rotation.y
	await images(40)
	await essai.photo("cascade-grotte")
	for i in 60:
		_vers(c.to_global(Vector3(0, 0, -5)))
		await images(1)
		if c._mat.get_shader_parameter("lueur") == 0.0:
			break
	h().entree = Vector2.ZERO
	await images(22)
	await essai.photo("cascade-tresor")
	_pose(c.to_global(Vector3(0, 0.8, -3.0)))
	cam.lacet = c.rotation.y + PI
	await images(60)
	cam.lacet = c.rotation.y + PI
	await images(20)
	await essai.photo("cascade-dedans")
	RenderingServer.render_loop_enabled = true


func captures_eau() -> void:
	RenderingServer.render_loop_enabled = false  # Rapide, mais il faut garder --fixed-fps 60.
	await images(30)
	_debut()
	var ui: Interface = essai.principal.interface
	ui._hud.visible = true
	var lac := _lac(1)
	var y: float = lac.niveau
	var cam := m().camera
	# La planche.
	_pose(Vector3(lac.x - 30.0, y + 1.0, lac.z + 4.0))
	h()._cap = -PI / 2
	cam.lacet = -PI / 2 - 0.55
	h().monte_descend()
	h().planche.veut_gaz = true
	for k in 85:
		await images(1)
		cam.lacet = -PI / 2 - 0.55
		cam.tangage = -0.2
	await essai.photo("eau-planche")
	# La nage.
	h().planche.veut_gaz = false
	h().monte_descend()
	_pose(Vector3(lac.x - 10.0, y - 1.3, lac.z))
	cam.lacet = 0.6
	cam.tangage = -0.22
	for k in 110:
		_vers(Vector3(lac.x + 40.0, 0, lac.z - 10))
		await images(1)
		cam.lacet = -0.9
	await essai.photo("eau-nage")
	h().entree = Vector2.ZERO
	await images(60)
	await essai.photo("eau-flotte")
	# La plongée.
	_pose(Vector3(lac.x + 9.0, y - 1.3, lac.z + 3.0))
	h().nage.descend = true
	for k in 75:
		if k > 15:
			_vers(Vector3(lac.x, 0, lac.z))
			h().entree *= 0.6
		await images(1)
		cam.lacet = 1.2
		cam.tangage = -0.18
	await essai.photo("eau-plongee")
	h().nage.descend = false
	for k in 24:
		_vers(Vector3(lac.x, 0, lac.z))
		await images(1)
	h().entree = Vector2.ZERO
	await images(14)
	await essai.photo("eau-coffre")
	# Le bond.
	await images(80)
	h().saut_tenu = true
	for k in 300:
		await images(1)
		if not h().nage.actif:
			break
	await images(9)
	await essai.photo("eau-bond")
	h().saut_tenu = false
	# Les paysages.
	ui._hud.visible = false
	cam.set_process(false)
	for p: Array in [["lac", Vector3(255, 40, 30), Vector3(300, 8, -25)], ["riviere", Vector3(300, 45, -80), Vector3(275, 5, -170)], ["mare", Vector3(-20, 14, 24), Vector3(-43, 0, 4)]]:
		_pose(essai.au_sol(p[2].x + 30, p[2].z))
		cam.position = p[1]
		cam.look_at(p[2])
		await images(8)
		await essai.photo("eau-vue-" + p[0])
	RenderingServer.render_loop_enabled = true
