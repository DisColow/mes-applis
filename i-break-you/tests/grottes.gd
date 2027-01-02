extends Node
## Essais des grottes, lancés par essai.gd. GROTTE=2 pour n'en jouer qu'une (0 à 4).
##   grottes           un robot joue chaque épreuve pour de bon, prend le trésor et ressort ;
##   captures-grottes  leurs images, dans docs ;
##   plan-grottes      une vue de chaque caverne, sans rien jouer, dans /tmp/grotte-k-*.png.

const NIVEAUX := [6, 13, 18, 20, 32]
var essai: Node
var en_photo := false  ## Le robot de la course s'arrête en route, le temps d'une image.


func m() -> Monde:
	return essai.monde()


func g() -> Grotte:
	return essai.monde() as Grotte


func h() -> Heros:
	return m().heros


func ok(vrai: bool, quoi: String) -> void:
	essai.verifie(vrai, quoi)


func images(n: int) -> void:
	for k in n:
		await get_tree().physics_frame


func lesquelles() -> Array:
	var q := OS.get_environment("GROTTE")
	return [q.to_int()] if q else range(5)


func attends(quoi: Callable, n := 600) -> bool:
	for k in n:
		if quoi.call():
			return true
		await images(1)
	return quoi.call()


## Une partie neuve, mur déjà cassé, et le chargement comme si on passait dans la bouche.
func entre(k: int, niveau := -1) -> void:
	essai.principal._recommencer(false)
	await images(20)
	Jeu.cles = {"griffe": true, "couleur": true}
	essai.principal.interface.en_partie()
	m().partie = NIVEAUX[k] if niveau < 0 else niveau
	m().commence(m().partie)
	essai._calme()
	await images(10)
	m().passages.ouvre(k)
	m().passages.lieux[k].annonce = true
	await images(5)
	essai.principal._voyage(Grotte.zone_de(k))
	ok(await attends(func() -> bool: return m() is Grotte and m().en_jeu), "%s : on y entre" % Passages.LIEUX[k].nom)
	await images(40)


func vers(p: Vector3, force := 1.0) -> void:
	var d := Vector2(p.x - h().position.x, p.z - h().position.z)
	h().entree = d.normalized().rotated(m().camera.lacet) * force if d.length() > 0.15 else Vector2.ZERO


func marche(p: Vector3, pres := 1.2, n := 900) -> bool:
	for k in n:
		vers(p)
		if k % 90 == 89:  # Un caisson sur le chemin : il saute par-dessus.
			h().veut_sauter = true
		await images(1)
		if Vector2(p.x - h().position.x, p.z - h().position.z).length() < pres:
			h().entree = Vector2.ZERO
			return true
	h().entree = Vector2.ZERO
	return false


# --- Les robots ------------------------------------------------------------------------

func grottes() -> void:
	for k: int in lesquelles():
		await entre(k)
		var w := g()
		print("        %s : niveau %d, Force %d, %d points de grille" % [w.lieu.nom, w.niveau, h().force(w.niveau), w.caverne.nx * w.caverne.nz])
		ok(h().is_on_floor() and w.caverne.ecart(h().position.x, h().position.z) < -2.0, "il arrive debout dans le vestibule (%s)" % h().position)
		ok(not h().envol.vole and h().envol.ferme, "on n'y vole pas")
		var muscle := h().carrure.points
		var savoir := h().competences.points
		var t := w.temps
		match int(w.fiche.epreuve):
			Grotte.E.ESCALADE: await escalade(w)
			Grotte.E.VAGUES: await vagues(w)
			Grotte.E.COURSE: await course(w)
		print("        %.0f s" % (w.temps - t))
		ok(w.fait, "l'épreuve est réussie")
		if not w.fait:
			w._sur_reussite()
			w.epreuve.deja_faite()
			h().position = w._salle.to_global(Vector3(0, 0.3, -12))
			await images(20)
		if h().planche.active:
			h().planche.descend()
		await images(30)
		var ici := w._salle.to_global(Tresors.ICI)
		h().vie = 100.0
		await marche(ici, 3.0)
		await images(60)
		ok(w.pris, "le trésor est pris (à %.1f m)" % h().position.distance_to(ici))
		ok(h().carrure.points >= muscle + int(w.lieu.muscle) and h().competences.points >= savoir + int(w.lieu.savoir), "et il le reçoit")
		await fermee(w)
		# Une panne dans la grotte : elle reste finie.
		w.sauvegarde.prend()
		essai.principal._reprends(w.sauvegarde.lis())
		await images(20)
		w = g()
		ok(w != null and w.fait and w.pris and w._tresor.is_empty(), "après une panne, la grotte reste finie")
		var chats := 0
		var bout := w.portails[1]
		h().position = bout.sortie() + Vector3.UP * 0.2
		for i in 400:
			if not m() is Grotte:
				break
			if not h().fige:
				vers(bout.global_position)
			await images(1)
		ok(await attends(func() -> bool: return not m() is Grotte and m().en_jeu), "il ressort par l'arche du fond")
		await images(150)
		var l := m().passages.lieux[k]
		ok(l.ouvert and l.pris, "dehors, le passage est noté comme fini")
		ok(l.noeud.to_local(h().position).length() < 14.0, "il ressort devant la bouche (%s)" % l.noeud.to_local(h().position))
		ok(not h().planche.verrouillee and not h().envol.ferme, "la planche et le vol lui reviennent")
		if k == 1:
			ok(m().chats_sauves == chats + 1 and l.libre, "le chaton est sorti avec lui")
	h().entree = Vector2.ZERO


## On ne passe nulle part à travers la roche : ni dans le vestibule, ni dans l'épreuve, ni dans la salle du trésor.
func fermee(w: Grotte) -> void:
	var pire := -99.0
	var departs: Array[Vector3] = [Vector3(0, 0.3, 4), w._salle.to_global(Vector3(0, 0.4, -18))]
	match int(w.fiche.epreuve):
		Grotte.E.VAGUES: departs.append_array([Vector3(4, 0.3, -47), Vector3(-15, 0.3, -42)])
		Grotte.E.ESCALADE: departs.append_array([w.epreuve._plats[3].p + Vector3.UP * 0.2, w.epreuve._plats[9].p + Vector3.UP * 0.2])
		Grotte.E.COURSE:
			for s: float in [150.0, 480.0, 800.0]:
				departs.append(w.epreuve.point(s).origin + Vector3.UP * 0.4)
	for ou in departs:
		for k in 6:
			if h().fige:
				await attends(func() -> bool: return not h().fige, 200)
			h().position = ou
			h().velocity = Vector3.ZERO
			var d := Vector2.from_angle(k * TAU / 6 + 0.1)
			for i in 90:
				h().entree = d
				h().turbo = true
				h().veut_sauter = i % 25 == 0
				await images(1)
				if h().fige or m() != w or w.portails.any(func(p: Portail) -> bool: return h().position.distance_to(p.global_position) < 5.5):
					break  # Devant une arche : il partirait.
				pire = maxf(pire, w.caverne.ecart(h().position.x, h().position.z))
			if m() != w:
				break
	h().entree = Vector2.ZERO
	ok(pire < 1.5, "la roche l'arrête partout (%.2f)" % pire)


func escalade(w: Grotte) -> void:
	var e: Escalade = w.epreuve
	h().monte_descend()
	ok(not h().planche.active, "pas de planche au-dessus du gouffre")
	# Une chute, d'abord.
	h().position = Vector3(6, 1, -24)
	await images(150)
	ok(h().position.distance_to(Vector3(0, 0.1, -13.5)) < 2.0 and h().vie > 99.0, "une chute le ramène au bord, sans mal (%s)" % h().position)
	await marche(Vector3(0, 0, -16.0), 0.5)
	var chutes := 0
	var k := 0
	var essais := 0
	while k <= e._plats.size() and essais < 60:
		essais += 1
		if await saute(w, e, k):
			k += 1
		else:
			chutes += 1
			print("        raté : saut %d (%s), héros en %s" % [k, e._plats[k].quoi if k < e._plats.size() else "fin", h().position])
			await images(60)
			k = 0
			for j in e._plats.size():
				if e._plats[j].quoi == "repos" and e._plats[j].vu:
					k = j + 1
			if k == 0:
				await marche(Vector3(0, 0, -16.0), 0.5)
	h().entree = Vector2.ZERO
	print("        robot : %d chutes" % chutes)
	ok(chutes <= 6, "un robot tout simple y arrive sans trop tomber")
	await images(20)


func _dessus(d: Dictionary) -> Vector3:
	var mieux: Vector3 = d.noeuds[0].position
	for n: Node3D in d.noeuds:
		if n.position.distance_to(h().position) < mieux.distance_to(h().position):
			mieux = n.position
	return mieux


## Du plat k-1 au plat k.
func saute(w: Grotte, e: Escalade, k: int) -> bool:
	var fin := k == e._plats.size()
	var d: Dictionary = {} if fin else e._plats[k]
	var avant: Dictionary = {} if k == 0 else e._plats[k - 1]
	var quel := 0
	if not fin and d.quoi == "manege":
		quel = -1
	var but := func() -> Vector3:
		if fin:
			return e._fin + Vector3(0, 0, 3.4)
		return d.noeuds[maxi(quel, 0)].position
	var rebond: bool = not avant.is_empty() and avant.quoi == "champignon"
	var mien := 0
	if not avant.is_empty() and avant.quoi == "manege":
		mien = 0 if avant.noeuds[0].position.distance_to(h().position) < avant.noeuds[1].position.distance_to(h().position) else 1
	# On attend le bon moment.
	if not rebond:
		for i in 1200:
			var bon := true
			if d.has("groupe"):
				var depuis := fposmod(e._t - Escalade.TEMPS * d.groupe + 0.55, Escalade.TEMPS * 2.0)
				bon = depuis < (0.45 if avant.has("groupe") else 1.4)
			if bon and not avant.is_empty() and avant.quoi in ["manege", "navette"]:
				bon = avant.noeuds[mien].position.distance_to(but.call()) < float(avant.r) + 5.4
			if bon and not fin and d.quoi == "navette":
				bon = d.noeuds[0].position.y < h().position.y + 1.5 and d.noeuds[0].position.distance_to(h().position) < 7.0
			if bon and quel < 0:
				bon = false
				for q in 2:
					var p: Vector3 = d.noeuds[q].position
					if p.z > d.p.z and absf(p.x - h().position.x) < 4.0 and p.distance_to(h().position) < 7.4:
						quel = q
						bon = true
			if bon:
				break
			if not avant.is_empty():
				vers(avant.noeuds[mien].position, 0.6)
				if Vector2(h().position.x - avant.noeuds[mien].position.x, h().position.z - avant.noeuds[mien].position.z).length() < 0.4:
					h().entree = Vector2.ZERO
			await images(1)
			if h().position.y < Escalade.FOND + 6.0:
				return false
	var parti := false
	for i in 240:
		var p: Vector3 = but.call()
		vers(p)
		var ici: Vector3 = Vector3(0, 0.1, -14.6) if avant.is_empty() else avant.noeuds[mien].position
		var bord: float = 2.0 if avant.is_empty() else float(avant.r) - 0.45
		var fait := Vector2(h().position.x - ici.x, h().position.z - ici.z).length()
		if not parti and not rebond and h().is_on_floor() and fait >= bord:
			h().veut_sauter = true
			parti = true
		elif not h().is_on_floor():
			parti = true
		await images(1)
		if e._tombe:
			h().entree = Vector2.ZERO
			return false
		p = but.call()
		var plat := Vector2(h().position.x - p.x, h().position.z - p.z).length()
		if fin:
			if w.fait:
				return true
		elif d.quoi == "champignon":
			if h().velocity.y > 12.0 and plat < 3.0:
				return true
		elif parti and h().is_on_floor() and absf(h().position.y - p.y) < 0.7 and plat < float(d.r) + 0.4:
			h().entree = Vector2.ZERO
			for j in 30:  # Il se recentre.
				vers(but.call(), 0.7)
				if Vector2(h().position.x - but.call().x, h().position.z - but.call().z).length() < 0.4:
					break
				await images(1)
			h().entree = Vector2.ZERO
			return true
	return false


func vagues(w: Grotte) -> void:
	var e: Vagues = w.epreuve
	ok(e._sortie.position.y > -1.0, "la grille du trésor est fermée")
	await marche(Vector3(0, 0, -30), 1.0)
	await images(40)
	ok(e.etat != Vagues.T.ATTEND and e._entree.position.y > -1.0, "la grille tombe derrière lui")
	ok(not w.sauvable(), "rien ne se sauvegarde pendant le combat")
	var pire := 100.0
	var pannes := 0
	var depuis := 0
	var contourne := 0
	var cote := 1.0
	var avant := Vector3.ZERO
	var dite := -1
	for i in 60 * 150:
		if w.fait:
			break
		if e.vague != dite:
			dite = e.vague
			print("        vague %d à %.0f s, vie %.0f" % [dite + 1, w.temps, h().vie])
		pire = minf(pire, h().vie)
		if h().vie < 30.0:  # Le robot ne se met pas à l'abri : on lui pardonne, mais on compte.
			h().vie = 100.0
			pannes += 1
		var proche: Ennemi = null
		for x in w.ennemis:
			if not x.vole and x._parachute == null and (proche == null or x.position.distance_to(h().position) < proche.position.distance_to(h().position)):
				proche = x
		if i % 30 == 0:  # Arrêté par un abri : il saute et le contourne un moment.
			if h().position.distance_to(avant) < 0.6 and (proche == null or proche.position.distance_to(h().position) > 3.5):
				contourne = 50
				cote = -cote
			avant = h().position
		contourne -= 1
		if proche:
			vers(proche.position)
			if contourne > 0:
				h().entree = h().entree.rotated(1.25 * cote)
				h().veut_sauter = contourne == 49
			depuis += 1
			if depuis % 40 < 4 and proche.position.distance_to(h().position) < 4.0:
				h().bouton_frappe = true
			else:
				h().bouton_frappe = false
		else:
			h().bouton_frappe = false
			vers(Vector3(0, 0, -44))
		await images(1)
	h().bouton_frappe = false
	h().entree = Vector2.ZERO
	if not w.fait and not w.ennemis.is_empty():
		print("        reste ", w.ennemis.map(func(x: Ennemi) -> Array: return [x.position, x.vole]), " héros ", h().position)
	print("        robot : %d barres de vie perdues, pire %.0f" % [pannes, pire])
	ok(pannes <= 5, "un robot qui n'esquive rien ne perd pas plus de cinq barres")
	await images(100)
	ok(e._sortie.position.y < -8.0, "la grille du trésor s'ouvre")


func course(w: Grotte) -> void:
	var e: Glisse = w.epreuve
	print("        rivière : %.0f m" % e.longueur())
	# À pied, on ne va pas loin.
	h().position = e.point(Glisse.TROP_LOIN + 4.0).origin + Vector3.UP * 0.5
	e._rang = 8
	await images(80)
	ok(h().position.distance_to(e.point(6.0).origin) < 4.0, "à pied, on est ramené au départ (%s)" % h().position)
	h().monte_descend()
	ok(h().planche.active, "la planche est là")
	var chrono := 0.0
	var pire := 0.0
	for essai_ in 3:
		if not h().planche.active:
			h().monte_descend()
		h().planche.veut_gaz = true
		for i in 60 * 130:
			var s := e._s[e._rang]
			var v := Vector2(h().velocity.x, h().velocity.z).length()
			var t := e.point(minf(s + 12.0 + v * 0.45, e.longueur() - 1.0), _ecarte(e, s + 14.0))
			var d := t.origin - h().position
			var ecart := angle_difference(h()._cap, atan2(-d.x, -d.z))
			h().entree = Vector2(clampf(-ecart * 2.2, -1.0, 1.0), 0)
			h().planche.veut_frein = absf(ecart) > 0.9 and v > 15.0
			if e.course.defi:
				chrono = e.course.defi.temps
			pire = maxf(pire, w.caverne.ecart(h().position.x, h().position.z))
			await images(1)
			if w.fait or not h().planche.active:
				break
			if en_photo and s > 330.0:
				e._c = s + 10.0  # Le canard juste devant, pour l'image.
				await images(2)
				RenderingServer.render_loop_enabled = true
				await essai.photo("grotte-2")
				RenderingServer.render_loop_enabled = false
				h().planche.veut_gaz = false
				h().entree = Vector2.ZERO
				return
			if i % 600 == 599:
				print("        %.0f m, porte %d, %.1f s, canard à %.0f m, %d km/h" % [s, e.course.defi.prochaine if e.course.defi else -1, chrono, e._c, int(v * 3.6)])
		if w.fait:
			break
		print("        raté, on recommence (%.1f s)" % chrono)
		await images(60)
	h().planche.veut_gaz = false
	h().planche.veut_frein = false
	h().entree = Vector2.ZERO
	print("        robot : %.1f s, canard %.0f s, chocs %d, paroi %.2f" % [chrono, Glisse.CANARD, e.course.defis[0].chocs, pire])


## De quel côté passer pour éviter le prochain rocher.
func _ecarte(e: Glisse, s: float) -> float:
	var k := roundi((s - Glisse.DEPART - 42.0) / 33.0)
	if k < 0 or k % 2:
		return 0.0 if k % 4 == 3 else (2.2 if k % 8 == 1 else -2.2)
	return -2.4 if k % 8 < 4 else 2.4


# --- Les images ------------------------------------------------------------------------

func plans() -> void:
	RenderingServer.render_loop_enabled = false
	for k: int in lesquelles():
		await entre(k)
		var w := g()
		essai.principal.interface._hud.visible = false
		var cam := Camera3D.new()
		cam.fov = 70.0
		cam.far = 800.0
		w.add_child(cam)
		var vues := []
		match int(w.fiche.epreuve):
			Grotte.E.ESCALADE: vues = [[Vector3(3, 4, 7), Vector3(0, 2, -14)], [Vector3(4, 5, -14), Vector3(-1, 1, -40)], [Vector3(9, 14, -36), Vector3(-2, 5, -62)], [Vector3(5, 15, w.epreuve._bout() - 12.0), Vector3(-1, 10, w.epreuve._bout() - 32.0)]]
			Grotte.E.VAGUES: vues = [[Vector3(3, 4, 7), Vector3(0, 2, -14)], [Vector3(0, 6, -21), Vector3(0, 3, -50)], [Vector3(17, 9, -40), Vector3(-8, 2, -46)], [Vector3(5, 5, -88), Vector3(-1, 2, -104)]]
			Grotte.E.COURSE:
				var e: Glisse = w.epreuve
				vues = [[e.point(8.0, 3.0).origin + Vector3.UP * 5.0, e.point(40.0).origin + Vector3.UP * 2.0]]
				for s: float in [150.0, 262.0]:
					vues.append([e.point(s, -2.0).origin + Vector3.UP * 5.0, e.point(s + 30.0).origin + Vector3.UP])
				vues.append([e.point(e.longueur() - 20.0, 3.0).origin + Vector3.UP * 6.0, w._salle.to_global(Vector3(0, 2, -24))])
		for i in vues.size():
			h().visible = false
			cam.look_at_from_position(vues[i][0], vues[i][1])
			cam.make_current()
			await images(6)
			await essai.photo("/tmp/grotte-%d-%d" % [k, i])
			print("        %d triangles, %d appels" % [RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME)])
	RenderingServer.render_loop_enabled = true


# --- Les images ------------------------------------------------------------------------

## Dans docs : pour chaque grotte, le héros en pleine épreuve, puis devant le trésor.
func captures() -> void:
	RenderingServer.render_loop_enabled = false  # Rapide, mais il faut garder --fixed-fps 60.
	for k: int in lesquelles():
		await entre(k)
		var w := g()
		w.camera.tangage = -0.2
		match int(w.fiche.epreuve):
			Grotte.E.ESCALADE:
				var e: Escalade = w.epreuve
				await cliche(e._plats[3].p + Vector3.UP * 0.2, 0.0, 260, "grotte-%d" % k)
			Grotte.E.VAGUES:
				h().position = Vector3(0, 0.2, -31)
				w.camera.lacet = 0.0
				for i in 900:
					h().vie = 100.0
					if w.ennemis.filter(func(x: Ennemi) -> bool: return x._parachute == null).size() >= 3:
						break
					await images(1)
				await cliche(h().position, 0.0, 10, "grotte-%d" % k)
			Grotte.E.COURSE:
				en_photo = true
				await course(w)
				h().planche.descend()
		for x in w.ennemis:
			x.queue_free()
		w.ennemis.clear()
		w._sur_reussite()
		w.epreuve.deja_faite()
		await images(5)
		w.camera.tangage = -0.2
		h().vie = 100.0
		await cliche(w._salle.to_global(Vector3(2.0, 0.3, -8.5)), w._salle.global_rotation.y, 420, "grotte-tresor-%d" % k)
	RenderingServer.render_loop_enabled = true


func cliche(ou: Vector3, cap: float, attend: int, nom: String) -> void:
	if h().position.distance_to(ou) > 0.1:
		h().position = ou
		h().velocity = Vector3.ZERO
	h().entree = Vector2.ZERO
	g().camera.lacet = cap
	await images(30 + attend)
	RenderingServer.render_loop_enabled = true
	await essai.photo(nom)
	RenderingServer.render_loop_enabled = false
