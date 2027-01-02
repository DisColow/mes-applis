extends Node
## Le hameau en terrasses. Lancés par essai.gd :
##   village           vérifie les étages, les ponts, l'escalier, le lacet, et qu'on ne reste pas coincé dans le ravin ;
##   finesse  ce qui est loin est simplifié, et redevient entier de près ou au premier coup ;
##   calcul-planche [sans script.gd…]  le temps de calcul image par image, en planche à 30 m/s du hameau à la plaine ; mesure-planche  ce qui est dessiné en route ;
##   calcul-village  le temps de calcul par image, script par script ;
##   mesure-village [detail] [brut]  compte ce que l'écran dessine depuis le hameau, et ce que pèse chaque morceau du monde ;
##   captures-village  refait ses images ;  vue-village  les mêmes et d'autres, dans /tmp/vues.

var essai: Node

const VUES := [["depart", Vector3(1.5, 4.2, 15), Vector3(-7, 7.5, -30)], ["ciel", Vector3(34, 46, 12), Vector3(-2, 3, -36)], ["ravin", Vector3(-19, 5, -33.5), Vector3(6, 2, -29)],
	["pont", Vector3(-6.5, 8.2, -20.5), Vector3(3, 4, -32)], ["place", Vector3(9, 12.5, -35), Vector3(-8, 7.5, -52)], ["moulin", Vector3(-1, 14.5, -31), Vector3(-24, 18.5, -57)],
	["passerelle", Vector3(-19, 18, -60), Vector3(10, 12, -50)], ["est", Vector3(35, 9, -3), Vector3(16, 2, -22)], ["ouest", Vector3(-29, 9, -6), Vector3(-14, 3, -18)], ["nord", Vector3(9, 9, -74), Vector3(-10, 8, -52)]]


func joue() -> void:
	match essai.mode:
		"village": await verifie_tout()
		"mesure-village": await mesure()
		"calcul-village": await calcul()
		"calcul-planche": await calcul_planche()
		"traversee": await traversee()
		"calcul-herbe": await calcul_herbe()
		"poids-ombres": await ombres()
		"mesure-planche": await mesure_planche()
		"finesse": await finesse()
		"vue-village": await vues(VUES.map(func(v: Array) -> String: return v[0]), "/tmp/vues/village-")
		"captures-village": await vues(["depart", "ciel", "ravin", "moulin", "passerelle"], "village-")


func vues(noms: Array, ou: String) -> void:
	RenderingServer.render_loop_enabled = false
	essai.principal.interface._lance(8)
	await essai.images(40)
	var m: Monde = essai.monde()
	essai._calme()
	essai.principal.interface.visible = false
	m.camera.set_process(false)
	for v: Array in VUES:
		if v[0] in noms:
			m.heros.position = essai.au_sol(clampf(v[2].x, -40, 40), v[2].z)
			m.heros.visible = false
			m.camera.position = v[1]
			m.camera.look_at(v[2])
			await essai.images(5)
			await essai.photo(ou + v[0])
	RenderingServer.render_loop_enabled = true


## Le héros marche vers ces points, l'un après l'autre. Renvoie faux s'il n'y arrive pas.
func marche(points: Array, planche := false) -> bool:
	var m: Monde = essai.monde()
	var h := m.heros
	for p: Vector2 in points:
		var tours := 0
		while Vector2(h.position.x, h.position.z).distance_to(p) > (2.6 if planche else 1.2):
			var d := (p - Vector2(h.position.x, h.position.z)).normalized()
			h.velocity.x = d.x * 7.0
			h.velocity.z = d.y * 7.0
			h.entree = _entree(m, d)
			await get_tree().physics_frame
			tours += 1
			if tours > 900:
				print("  coincé en ", h.position, " vers ", p)
				h.entree = Vector2.ZERO
				return false
	h.entree = Vector2.ZERO
	return true


func _entree(m: Monde, d: Vector2) -> Vector2:
	var c := m.camera.global_basis
	return Vector2(d.dot(Vector2(c.x.x, c.x.z).normalized()), d.dot(Vector2(c.z.x, c.z.z).normalized()))


func _pose(x: float, z: float, plus := 0.2) -> void:
	var h: Heros = essai.monde().heros
	h.position = Vector3(x, essai.monde().hauteur(x, z) + plus, z)
	h.velocity = Vector3.ZERO
	await essai.images(10)


func verifie_tout() -> void:
	essai.principal.interface._lance(8)
	await essai.images(20)
	var m: Monde = essai.monde()
	var h := m.heros
	essai._calme()
	m.sans_arret = true
	var ponts := m.structures.filter(func(s: Structure) -> bool: return s is Pont)
	essai.verifie(ponts.size() == 2, "deux ponts")
	essai.verifie(absf(m.hauteur(0, -46) - 6.0) < 0.3 and m.hauteur(-27, -57) > 13.5 and m.hauteur(0, -30.5) < -1.5 and m.hauteur(0, 4) < 0.5, "trois étages et un ravin")
	essai.verifie(m.sol_sous(Vector3(0, 6, -30.5)) > 4.5 and m.sol_sous(Vector3(0, -1, -30.5)) < -1.0, "on sait si l'on est sur le pont ou dessous")
	for z: float in [14.0, 0.0, -38.0]:
		essai.verifie(absf(m.hauteur(57.5, z)) < 1.2, "le bord de la carte est resté bas (z = %d)" % z)
	await _pose(0, -18)
	var bas := INF
	essai.verifie(await marche([Vector2(0, -24), Vector2(0, -31)]), "on monte sur la règle")
	bas = h.position.y
	essai.verifie(bas > 4.4, "on marche dessus (%.1f m)" % bas)
	essai.verifie(await marche([Vector2(0, -38), Vector2(-3, -50), Vector2(-7, -56.5), Vector2(-19.5, -57)]) and h.position.y > 13.0, "l'escalier de livres mène au moulin (%.1f m)" % h.position.y)
	essai.verifie(await marche([Vector2(-21.4, -54.6), Vector2(-4, -52), Vector2(12, -50.2), Vector2(16, -50)]) and h.position.y > 12.5, "la passerelle mène sur la boîte d'allumettes (%.1f m)" % h.position.y)
	await _pose(-3, -56)
	essai.verifie(await marche([Vector2(-13, -64.5), Vector2(-21, -69), Vector2(-27.5, -64)]) and h.position.y > 13.0, "le chemin en lacet aussi (%.1f m)" % h.position.y)
	for p: Array in [[-6.0, "l'ouest"], [6.0, "l'est"]]:
		await _pose(p[0], -30.5)
		essai.verifie(await marche([Vector2(signf(p[0]) * (24.0 if p[0] < 0 else 6.5), -31.0), Vector2(signf(p[0]) * (27.0 if p[0] < 0 else 6.5), -31.0 if p[0] < 0 else -35.0)]), "on se promène au fond du ravin vers " + p[1])
	await _pose(3.5, -30.5)
	essai.verifie(await marche([Vector2(3.5, -40)]) and h.position.y > 5.0, "on remonte du ravin à pied")
	for x: float in [-17.0, -9.0, 7.5, 9.0, 23.5]:  # Sans sauter, de partout : personne ne reste coincé là.
		for z: float in [-41.0, -20.0]:
			if z < -30.0 or absf(x) < 8.0:  # Au sud, le reste est bâti.
				await _pose(x, -31.5)
				essai.verifie(await marche([Vector2(x, z)]), "on sort du ravin tout droit (x = %.0f, vers %.0f)" % [x, z])
	# La planche passe sur la règle et par le lacet.
	Barrages.leves = true
	for t: Array in [[Vector2(0, -16), [Vector2(0, -24), Vector2(0, -31), Vector2(0, -40)], 5.0, "la planche traverse la règle"]]:
		await _pose(t[0].x, t[0].y, 0.8)
		h.planche.monte() if h.planche.has_method("monte") else null
		await essai.images(10)
		essai.verifie(await marche(t[1], true) and h.position.y > t[2], t[3])
	if h.planche.get("active"):
		h.planche.descend() if h.planche.has_method("descend") else null
	# Ils cassent.
	await _pose(0, -18)
	var regle: Pont = ponts[0]
	m.frappe_zone(Vector3(0, 5, -30.5), 3.0, 20.0, Vector3.FORWARD * 5.0)
	essai.verifie(not regle.tombe, "un coup ne suffit pas à la règle")
	m.frappe_zone(Vector3(0, 5, -30.5), 3.0, 20.0, Vector3.FORWARD * 5.0)
	essai.verifie(regle.tombe and m.sol_sous(Vector3(0, 6, -30.5)) < 0.0, "deux gros coups, et elle tombe")
	await essai.images(150)
	essai.verifie(not is_instance_valid(regle) , "elle éclate au fond")
	essai.verifie(await marche([Vector2(0, -24), Vector2(0, -40)]) and h.position.y > 5.0, "sans le pont, on passe par le ravin")
	var passerelle: Pont = ponts[1]
	var tour := m.batiments[1]
	for k in 12:
		tour.frappe(tour.position + Vector3((k % 4 - 1.5) * 2.0, 0.8, (k / 4 - 1.0) * 2.6), 3.0, 60.0, Vector3.RIGHT * 9.0)
		await essai.images(4)
	await essai.images(60)
	essai.verifie(not is_instance_valid(passerelle) or passerelle.tombe, "si la boîte d'allumettes s'écroule, la passerelle suit")
	var moulin: Batiment = m.batiments.filter(func(b: Batiment) -> bool: return b.metier == "moulin_boite")[0]
	essai.verifie(moulin.decors.any(func(d: Decor) -> bool: return d.tourne != null), "les cartes du moulin tournent")
	essai.verifie(m.objets.filter(func(o: Objet) -> bool: return o.quoi == "arbre" and o.position.z > Village.NORD and o.position.x < 60.0).size() >= 10, "un verger autour du hameau")


## Ce que l'écran dessine depuis le hameau, et ce que pèse chaque morceau du monde : on le retire, et on recompte.
## Il faut un écran, et --fixed-fps.
const POINTS := [["départ", Vector2(0, 6), 0.0], ["bas du village", Vector2(2, -12), 0.0], ["place", Vector2(0, -42), 0.0], ["place, vers le sud", Vector2(0, -50), PI], ["moulin", Vector2(-20.5, -57), -0.7], ["devant la ville", Vector2(0, -72), 0.0]]


func mesure() -> void:
	Finesse.active = not "brut" in OS.get_cmdline_user_args()
	RenderingServer.render_loop_enabled = false
	get_window().size = Vector2i(768, 432)
	essai.principal.interface._lance(1)
	await essai.images(60)
	var m: Monde = essai.monde()
	essai._calme()
	essai.principal.interface.visible = false
	var detail := "detail" in OS.get_cmdline_user_args()
	for p: Array in POINTS:
		m.heros.position = essai.au_sol(p[1].x, p[1].y)
		m.heros.velocity = Vector3.ZERO
		m.camera.lacet = p[2]
		m.camera._sans_toucher = -99.0
		m.heros.tourne_vers(Vector3.FORWARD.rotated(Vector3.UP, p[2]))
		await essai.images(70)
		get_tree().paused = true
		var tout := await _compte()
		print("%-20s %4d dessins %5d k triangles + ombres %4d dessins %5d k" % ([p[0]] + tout))
		if detail:
			for g: Array in _morceaux(m):
				var caches: Array = g[1].filter(func(n: Variant) -> bool: return is_instance_valid(n) and n.is_visible_in_tree())
				for n: Node3D in caches:
					n.visible = false
				var sans := await _compte()
				for n: Node3D in caches:
					n.visible = true
				print("    %-24s %4d dessins %5d k + ombres %4d dessins %5d k" % [g[0], tout[0] - sans[0], tout[1] - sans[1], tout[2] - sans[2], tout[3] - sans[3]])
		get_tree().paused = false
	RenderingServer.render_loop_enabled = true


func _compte() -> Array:
	RenderingServer.render_loop_enabled = true
	for k in (12 if get_viewport().use_occlusion_culling else 2):
		await RenderingServer.frame_post_draw
	var r := []
	var vue := get_viewport().get_viewport_rid()
	for type in [RenderingServer.VIEWPORT_RENDER_INFO_TYPE_VISIBLE, RenderingServer.VIEWPORT_RENDER_INFO_TYPE_SHADOW]:
		r.append(RenderingServer.viewport_get_render_info(vue, type, RenderingServer.VIEWPORT_RENDER_INFO_DRAW_CALLS_IN_FRAME))
		r.append(RenderingServer.viewport_get_render_info(vue, type, RenderingServer.VIEWPORT_RENDER_INFO_PRIMITIVES_IN_FRAME) / 1000)
	RenderingServer.render_loop_enabled = false
	return r


func _morceaux(m: Monde) -> Array:
	var entre := func(l: Array, de: float, a: float) -> Array: return l.filter(func(n: Variant) -> bool: return is_instance_valid(n) and n.position.z <= de and n.position.z > a and n.position.x < 60.0)
	var decors := []
	for b in m.batiments:
		if is_instance_valid(b) and b.position.z > -76.0:
			decors.append_array(b.decors.filter(func(d: Variant) -> bool: return is_instance_valid(d)))
	return [["bâtiments, hameau", entre.call(m.batiments, 99, -76)], ["  dont décors", decors], ["bâtiments, village", entre.call(m.batiments, -76, -155)], ["bâtiments, ville et siège", entre.call(m.batiments, -155, -999)],
		["objets, hameau", entre.call(m.objets, 99, -76)], ["objets plus loin", entre.call(m.objets, -76, -999)], ["objets de la plaine", m.objets.filter(func(o: Variant) -> bool: return is_instance_valid(o) and o.position.x >= 60.0)],
		["ponts, grue", m.structures], ["vie du hameau", [m.village]], ["plaine", [m.plaine]], ["sol", [m.sol]], ["herbes", m.herbes], ["mont Bobo", [m.montagne]], ["ennemis", m.ennemis], ["habitants", m.habitants], ["héros", [m.heros]],
		["passages", [m.passages]], ["barrages", [m.barrages]], ["camps", [m.camps]], ["voisinage", [m.voisinage]], ["machine", [m.machine]], ["étals, bornes", m.magasins + [m.reprises, m.guichet, m.livraisons]], ["portails", m.portails], ["nuages", m.nuages],
		["carton", m.get_children().filter(func(n: Node) -> bool: return n is Carton)]]


## Le calcul par image, sans dessin : tout, puis en endormant chaque script l'un après l'autre.
func calcul() -> void:
	essai.principal.interface._lance(1)
	await essai.images(90)
	var m: Monde = essai.monde()
	essai._calme()
	print("tout : %.2f ms" % await _duree())
	var par := {}
	for n: Node in essai.principal.find_children("*", "", true, false):
		if n.get_script() and (n.is_processing() or n.is_physics_processing()) and n != essai:
			var q: String = n.get_script().resource_path.get_file()
			if not par.has(q):
				par[q] = []
			par[q].append(n)
	for q: String in par:
		var avant := await _duree(40)
		var l := []
		for n: Node in par[q]:
			if is_instance_valid(n):
				l.append([n, n.is_processing(), n.is_physics_processing()])
				n.set_process(false)
				n.set_physics_process(false)
		var sans := await _duree(40)
		for x: Array in l:
			if is_instance_valid(x[0]):
				x[0].set_process(x[1])
				x[0].set_physics_process(x[2])
		if absf(avant - sans) > 0.03:
			print("  %-22s x%-4d %.2f ms" % [q, l.size(), avant - sans])


func _duree(n := 120) -> float:
	var t := Time.get_ticks_usec()
	await essai.images(n)
	return (Time.get_ticks_usec() - t) / 1000.0 / n


## De près on voit tout, de loin l'essentiel ; et le premier coup rend à chaque décor sa liberté.
func finesse() -> void:
	essai.principal.interface._lance(1)
	await essai.images(200)
	var m: Monde = essai.monde()
	essai._calme()
	var f := m.finesse
	var maison: Batiment = null
	for b: Batiment in f._batis:
		if f._batis[b].grappe and b.position.z > -76.0:
			maison = b
	essai.verifie(maison != null, "les décors d'une maison proche ne font qu'un dessin")
	if maison == null:
		return
	var e: Dictionary = f._batis[maison]
	var l: Array = e.decors.duplicate()
	essai.verifie(l.size() > 1 and l.all(func(d: Decor) -> bool: return d.layers == 0), "et ne sont pas dessinés deux fois")
	maison.frappe(maison.global_position + Vector3(0, 1, maison.taille.z * 0.5 * maison.cote), 1.5, 1.0, Vector3.FORWARD)
	await essai.images(3)
	essai.verifie(e.grappe == null and l.all(func(d: Variant) -> bool: return not is_instance_valid(d) or d.layers == 1), "au premier coup, chacun redevient lui-même")
	var tours: Array = m.batiments.filter(func(b: Batiment) -> bool: return (b.nom == "la ferme" or b.nom == "le silo de maïs") and b.position.x > 200.0)
	essai.verifie(tours.size() > 0 and tours.all(func(b: Batiment) -> bool: return f._batis[b].niveau == 2), "Velours est simplifié, vu du hameau")
	var t: Batiment = tours[0]
	m.heros.position = essai.au_sol(t.position.x, t.position.z + 20.0)
	await essai.images(90)
	essai.verifie(f._batis[t].niveau == 0 and t._multi[0].mesh == Batiment.formes()[0], "de près, elle retrouve ses briques")
	essai.verifie(f._batis[maison].niveau == 2, "et le hameau est simplifié à son tour")


const BALADE: Array[Vector2] = [Vector2(0, 8), Vector2(0, -12), Vector2(-3, -28), Vector2(0, -50), Vector2(0, -110), Vector2(0, -60), Vector2(30, -41), Vector2(60, -41)]


## Glisse le long du hameau puis des routes de la plaine ; `chaque` est appelé à chaque image, avec son rang.
func _balade(chaque: Callable) -> void:
	essai.principal.interface._lance(8)
	await essai.images(60)
	var m: Monde = essai.monde()
	essai._calme()
	var pts := PackedVector2Array(Plaine.spline(BALADE, false, 2.0))
	pts.append_array(Plaine.toutes_les_routes()[0].pts)
	pts.append_array(Plaine.toutes_les_routes()[1].pts.slice(0, 130))
	var h := m.heros
	h.position = essai.au_sol(pts[0].x, pts[0].y)
	h.planche.monte()
	await essai.images(60)
	var k := 0
	var rang := 0
	var p := pts[0]
	while k < pts.size() - 1:
		var reste := 0.5
		while k < pts.size() - 1 and p.distance_to(pts[k + 1]) < reste:
			reste -= p.distance_to(pts[k + 1])
			k += 1
			p = pts[k]
		if k < pts.size() - 1:
			p = p.move_toward(pts[k + 1], reste)
			var d := (pts[k + 1] - p).normalized()
			h.velocity = Vector3(d.x, 0, d.y) * 30.0
			h.position = Vector3(p.x, m.hauteur(p.x, p.y) + 0.8, p.y)
			m.camera.lacet = atan2(-d.x, -d.y)
		await get_tree().process_frame
		await chaque.call(rang)
		rang += 1


## Combien de temps pour traverser la région tout droit, du pont de la plaine à l'arche de Chutt : en marchant, en sprint, en planche.
func traversee() -> void:
	essai.principal.interface._lance(1)
	await essai.images(60)
	var m: Monde = essai.monde()
	essai._calme()
	var h := m.heros
	var but := Vector2(860, -118)
	for facon: String in ["planche", "sprint", "marche"]:
		h.position = essai.au_sol(70, -41)
		h.velocity = Vector3.ZERO
		if facon == "planche":
			h.planche.monte()
		elif h.planche.active:
			h.planche.descend()
		await essai.images(60)
		var n := 0
		var cale := 0
		var avant := Vector2(h.position.x, h.position.z)
		var d0 := avant.distance_to(but)
		while avant.distance_to(but) > 15.0 and n < 60 * 240:
			var p := Vector2(h.position.x, h.position.z)
			cale = cale + 1 if p.distance_to(avant) < 0.05 else maxi(cale - 2, 0)
			avant = p
			h.vie = Heros.VIE_MAX
			var d := (but - p).normalized().rotated(1.2 * signf(sin(n * 0.01)) if cale > 20 else 0.0)
			m.camera.lacet = atan2(-d.x, -d.y)
			h.entree = Vector2(0, -1)
			h.turbo = facon == "sprint"
			if facon == "planche":
				h.planche.veut_gaz = true
				h.entree = Vector2(clampf(-wrapf(atan2(-d.x, -d.y) - h._cap, -PI, PI) * 2.5, -1.0, 1.0), 0)
			if cale > 20 and n % 30 == 0:
				h.veut_sauter = true
			await get_tree().physics_frame
			n += 1
		h.entree = Vector2.ZERO
		h.turbo = false
		h.planche.veut_gaz = false
		print("TRAVERSEE %s : %.0f m en %.0f s, arrivé à %.0f m du but" % [facon, d0, n / 60.0, avant.distance_to(but)])


func calcul_planche() -> void:
	var mots := Array(OS.get_cmdline_user_args())
	var temps: Array = []
	var t := [Time.get_ticks_usec()]
	var endors := mots.slice(mots.find("sans") + 1) if "sans" in mots else []
	await _balade(func(rang: int) -> void:
		var h: Heros = essai.monde().heros
		if rang == 0:
			for n: Node in essai.principal.find_children("*", "", true, false):
				if n.get_script() and n.get_script().resource_path.get_file() in endors:
					n.set_process(false)
					n.set_physics_process(false)
		if rang > 2:
			temps.append([(Time.get_ticks_usec() - t[0]) / 1000.0, rang, h.position, Performance.get_monitor(Performance.TIME_PHYSICS_PROCESS) * 1000.0])
		t[0] = Time.get_ticks_usec())
	var tri := temps.duplicate()
	tri.sort_custom(func(a: Array, b: Array) -> bool: return a[0] > b[0])
	var s := 0.0
	for x: Array in temps:
		s += x[0]
	print("%d images, moyenne %.2f ms, médiane %.2f, 99 %% %.2f, pire %.2f" % [temps.size(), s / temps.size(), tri[tri.size() / 2][0], tri[tri.size() / 100][0], tri[0][0]])
	for x: Array in tri.slice(0, 14):
		print("    %.1f ms (physique %.1f) image %d en %s" % [x[0], x[3], x[1], Vector3i(x[2])])


## Combien coûte chaque question posée avant de planter une touffe, en microsecondes.
func calcul_herbe() -> void:
	essai.principal.interface._lance(8)
	await essai.images(30)
	var m: Monde = essai.monde()
	for lieu: Array in [["hameau", Rect2(-20, -60, 40, 60)], ["vallon", Rect2(-20, -200, 40, 100)], ["plaine", Rect2(150, -60, 60, 60)], ["Velours", Rect2(260, -530, 60, 60)]]:
		var qs := {"rien": func(_x: float, _z: float) -> void: pass, "tout": func(x: float, z: float) -> void: m.herbes[0]._couleur_sol(x, z), "plage": m.eau.plage, "hauteur": m.hauteur}
		if lieu[1].position.x < 60.0:
			qs.merge({"peinture": m.sol.peinture, "couvert": m.sol.couvert, "réservé": m.reserve_ici, "trou": m.sol.trou, "route": m.sol.sur_route, "couleur": m.sol._herbe})
		else:
			qs.merge({"peinture": m.plaine.peinture, "couvert": m.plaine.couvert, "trou": m.plaine.trou, "route": Plaine.loin_des_routes, "couleur": func(x: float, z: float) -> void: m.plaine.couleur(x, 3.0, z)})
		var l := ""
		for q: String in qs:
			var c: Callable = qs[q]
			var t := Time.get_ticks_usec()
			for k in 2000:
				c.call(lieu[1].position.x + fmod(k * 7.31, lieu[1].size.x), lieu[1].position.y + fmod(k * 3.77, lieu[1].size.y))
			l += "  %s %.1f" % [q, (Time.get_ticks_usec() - t) / 2000.0]
		print(lieu[0], " :", l)


func mesure_planche() -> void:
	RenderingServer.render_loop_enabled = false
	get_window().size = Vector2i(768, 432)
	await _balade(func(rang: int) -> void:
		if rang % 24 == 0:
			get_tree().paused = true
			var r := await _compte()
			print("%4d %-16s %4d dessins %5d k + ombres %4d dessins %5d k" % ([rang, Vector3i(essai.monde().heros.position)] + r))
			get_tree().paused = false)
	RenderingServer.render_loop_enabled = true


## Ce qui pèse le plus dans l'ombre, ici.
func ombres() -> void:
	essai.principal.interface._lance(1)
	await essai.images(160)
	var m: Monde = essai.monde()
	var par := {}
	for g: GeometryInstance3D in m.find_children("*", "GeometryInstance3D", true, false):
		if not g.is_visible_in_tree() or g.cast_shadow == 0 or g.layers == 0 or not (g is MeshInstance3D or g is MultiMeshInstance3D) or g.global_position.distance_to(m.heros.position) > 75.0:
			continue
		var mesh: Mesh = g.mesh if g is MeshInstance3D else g.multimesh.mesh
		if mesh == null:
			continue
		var o: Mesh = (mesh as ArrayMesh).shadow_mesh if mesh is ArrayMesh and mesh.shadow_mesh else mesh
		var n := 0
		for s in o.get_surface_count():
			n += o.surface_get_array_index_len(s) / 3 if o is ArrayMesh and o.surface_get_array_index_len(s) else (o.surface_get_array_len(s) / 3 if o is ArrayMesh else o.surface_get_arrays(s)[0].size() / 3)
		if g is MultiMeshInstance3D:
			n *= g.multimesh.instance_count if g.multimesh.visible_instance_count < 0 else g.multimesh.visible_instance_count
		var p: Node = g
		while p.get_parent() != m:
			p = p.get_parent()
		var q := "%s %s %s" % [p.get_script().resource_path.get_file() if p.get_script() else p.name, p.get("nom") if p is Batiment else (p.get("quoi") if p is Objet else ""), p.position.round() if p is Batiment else ""]
		if not par.has(q):
			par[q] = [0, 0]
		par[q][0] += n
		par[q][1] += 1
	var l := par.keys()
	l.sort_custom(func(a: String, b: String) -> bool: return par[a][0] > par[b][0])
	for q: String in l.slice(0, 30):
		print("  ombre %-50s %6d triangles, %d formes" % [q, par[q][0], par[q][1]])
