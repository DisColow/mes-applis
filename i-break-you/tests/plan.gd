extends Node
## La carte de la région (voir explore.gd, plan_region.gd, plan_vue.gd). Lancés par essai.gd :
##   plan           vérifie le bouton, ce qui se découvre, les icônes, le repère et sa flèche, la sauvegarde ;
##   captures-plan  refait ses images.

var essai: Node
var ui: Interface
var m: Monde
var x: Explore


func ok(vrai: bool, quoi: String) -> void:
	essai.verifie(vrai, quoi)


func joue() -> void:
	ui = essai.principal.interface
	if essai.mode == "captures-plan":
		await captures()
	else:
		await verifie_tout()


func _commence() -> void:
	ui._lance(8)
	await essai.images(30)
	m = essai.monde()
	x = m.contrees.explore
	essai._calme()


func _pose(p: Vector2, n := 20) -> void:
	m.heros.position = Vector3(p.x, m.hauteur(p.x, p.y) + 0.2, p.y)
	m.heros.velocity = Vector3.ZERO
	await essai.images(n)


func _a(genre: int, p := Vector2.INF) -> bool:
	return ui.plan.plan.reperes.any(func(r: Dictionary) -> bool: return r.genre == genre and (p == Vector2.INF or r.p.distance_to(p) < 1.0))


func verifie_tout() -> void:
	await _commence()
	# Ce qui se découvre.
	ok(x.connu(x.ou()) and not x.connu(Contrees.VELOURS), "il connaît le départ, pas encore Velours")
	while not x.pret():
		await essai.images(10)
	var t := Time.get_ticks_usec()
	var f := x.fond().get_image()
	print("fond : ", (Time.get_ticks_usec() - t) / 1000, " ms pour finir")
	var haut := 0.0
	for k: Vector2 in [Relief.MONT, Contrees.VELOURS, Vector2(200, -110)]:
		var i := Vector2i(((k - m.boite.position) / Explore.PAS).round())
		var ecart := absf(f.get_pixelv(i).a - m.plaine.hauteur(m.boite.position.x + i.x * Explore.PAS, m.boite.position.y + i.y * Explore.PAS))
		haut = maxf(haut, ecart)
	ok(haut < 0.1, "le fond a la hauteur du vrai relief (écart %.3f m)" % haut)
	t = Time.get_ticks_usec()
	for k in 1000:
		x._point(m.boite.position.x + k, -300.0 + (k % 7) * 50.0)
	print("fond : ", (Time.get_ticks_usec() - t) * Explore.LOT / 1000, " µs par image pendant qu'on joue")
	# Le bouton.
	ok(ui.plan.disponible(), "le bouton est là dans la première région")
	essai._touche_ecran(ui.plan.pos())
	await essai.images(40)
	ok(ui.plan.ouverte() and get_tree().paused, "il ouvre la carte, et le jeu attend")
	var p: PlanRegion = ui.plan.plan
	var tout := Rect2(p.vers_ecran(m.boite.position), m.boite.size * p.zoom)
	ok(p.zoom > 0.5 and Rect2(Vector2.ZERO, p.size).encloses(tout), "toute la région tient à l'écran")
	ok(p.reperes.all(func(x: Dictionary) -> bool: return x.genre != PlanRegion.G.LIEU or x.nom == "LA FERME DE GASTON") and not _a(PlanRegion.G.CAMP), "rien n'est dévoilé d'avance")
	ok(_a(PlanRegion.G.BUT) or m.cible == null, "l'objectif y est")
	# Glisser, agrandir.
	_doigt(0, Vector2(700, 300), true)
	_doigt(1, Vector2(800, 300), true)
	_bouge(1, Vector2(1000, 300))
	ok(p.zoom > p.zoom_min() * 2.0, "deux doigts qui s'écartent agrandissent")
	_doigt(1, Vector2(1000, 300), false)
	var avant := p.centre
	_bouge(0, Vector2(600, 260))
	ok(p.centre.distance_to(avant) > 10.0, "un doigt la fait glisser")
	for k in 30:
		_bouge(0, Vector2(600 + k * 200, 260))
	_doigt(0, Vector2(900, 260), false)
	ok(p.vers_monde(Vector2(0, p.size.y / 2)).x < m.boite.position.x + 1.0 and p.vers_monde(p.size / 2).x > m.boite.position.x, "elle ne sort pas de l'écran")
	ok(p.choix.is_empty(), "glisser ne choisit rien")
	ui.plan.ferme()
	await essai.images(20)
	ok(not get_tree().paused and not ui.plan.ouverte(), "fermée, le jeu reprend")
	# Un lieu, un camp, le mont.
	await _pose(Vector2(200, -110), 60)
	var camp: Vector2 = Camps.LIEUX[0].centre
	await _pose(camp + Vector2(0, -40))
	t = Time.get_ticks_usec()
	ui.plan.ouvre()
	print("ouverture : ", (Time.get_ticks_usec() - t) / 1000, " ms")
	await essai.images(5)
	ok(_a(PlanRegion.G.LIEU, Vector2(200, -110)), "un lieu découvert porte son nom")
	ok(_a(PlanRegion.G.CAMP, camp), "le camp voisin est marqué")
	ok(not _a(PlanRegion.G.MYSTERE, Contrees.VELOURS), "un lieu lointain reste caché")
	ui.plan.ferme()
	m.contrees.vus["mont"] = true
	ui.plan.ouvre()
	await essai.images(5)
	ok(ui.plan.plan.reperes.filter(func(r: Dictionary) -> bool: return r.genre == PlanRegion.G.MYSTERE).size() == Contrees.LIEUX.size() - m.contrees.vus.size(), "du haut du mont Genou, tous les lieux restants deviennent des points d'interrogation")
	# Une grotte : un cadenas, et pas d'arche par-dessus.
	ui.plan.ferme()
	var g: Vector2 = Passages.LIEUX[0].bord
	await _pose(g + Vector2(9, 3), 60)
	ui.plan.ouvre()
	await essai.images(5)
	ok(ui.plan.plan.reperes.filter(func(r: Dictionary) -> bool: return r.p.distance_to(g) < 12.0).map(func(r: Dictionary) -> int: return r.genre) == [PlanRegion.G.PASSAGE], "la grotte vue n'est notée qu'une fois, par son cadenas")
	# Le repère.
	p = ui.plan.plan
	p.agrandit(3.0, p.size / 2, true)
	p.va(camp)
	await essai.images(60)
	p.touche(p.vers_ecran(camp))
	ok(not p.choix.is_empty() and p.choix.genre == PlanRegion.G.CAMP and is_instance_valid(ui.plan._fiche), "toucher le camp ouvre sa fiche")
	var b := ui.plan._fiche.find_children("*", "Button", true, false)
	(b[0] as Button).pressed.emit()
	ok(x.repere.distance_to(camp) < 0.1 and _a(PlanRegion.G.REPERE), "« Y aller » y plante le repère")
	ui.plan.ferme()
	ok(ui.plan.disponible() and x.repere != Vector2.INF and m.quetes.chemin(m.sol_pose(camp)) is Vector3, "la flèche rose a où aller")
	# La sauvegarde.
	var d: Dictionary = bytes_to_var(var_to_bytes(m.contrees.sauve()))
	var su := x.cases.duplicate()
	x.cases.fill(0)
	x.repere = Vector2.INF
	m.contrees.charge(d)
	ok(x.cases == su and x.repere.distance_to(camp) < 0.1, "la sauvegarde garde la carte et le repère")
	x.cases.fill(0)
	d.erase("carte")
	m.contrees.charge(d)
	ok(x.connu(Vector2(200, -110)) and not x.connu(Contrees.VELOURS), "une partie d'avant la carte retrouve ses lieux")
	x.repere = camp + Vector2(0, -40)
	await _pose(camp + Vector2(0, -40), 40)
	ok(x.repere == Vector2.INF, "arrivé, le repère s'enlève")
	# Un camp libéré, et le menu pause.
	m.camps.liste[0].etat = Camp.Etat.LIBRE
	ui.pause()
	await essai.images(5)
	var carte := ui._popup.find_children("*", "Button", true, false).filter(func(q: Button) -> bool: return q.text == "Carte")
	ok(carte.size() == 1, "la carte est aussi dans le menu pause")
	(carte[0] as Button).pressed.emit()
	await essai.images(5)
	ok(ui.plan.ouverte() and _a(PlanRegion.G.LIBRE, camp), "le camp libéré change d'icône")
	ui.plan.ferme(true)
	await essai.images(5)
	ok(ui._popup != null and get_tree().paused and not ui.plan.ouverte(), "on revient au menu pause")
	ui._reprend()


func _doigt(k: int, p: Vector2, appuie: bool) -> void:
	var e := InputEventScreenTouch.new()
	e.index = k
	e.position = p
	e.pressed = appuie
	ui.plan.plan._gui_input(e)


func _bouge(k: int, p: Vector2) -> void:
	var e := InputEventScreenDrag.new()
	e.index = k
	e.position = p
	ui.plan.plan._gui_input(e)


func captures() -> void:
	RenderingServer.render_loop_enabled = false  # Il faut --fixed-fps.
	await _commence()
	ui._menu.visible = false
	m.heros.tourne_vers(Vector3(0.3, 0, -1))
	await essai.images(150)
	await essai.photo("carte-bouton")
	ui.plan.ouvre()
	await essai.images(120)
	await essai.photo("carte-debut")
	ui.plan.ferme()
	# Une belle promenade : les prés, un camp libéré, l'automne, Velours, le mont.
	for l: Array in Contrees.LIEUX:
		if l[0] in ["pres", "bosses", "bowling", "automne", "velours", "mont"]:
			m.contrees.vus[l[0]] = true
			x.decouvre(l[3], 90.0)
	for r in [Plaine.spline(Plaine.BOUCLE, true, 30.0), Plaine.spline(Plaine.CHEMINS[0][0], false, 30.0).slice(0, 10), Plaine.spline(Vallon.SENTIER, false, 30.0), PackedVector2Array([Vector2(20, -42), Vector2(70, -42), Vector2(110, -45)])]:
		for p: Vector2 in r:
			x.decouvre(p, Explore.VUE)
	m.camps.liste[0].etat = Camp.Etat.LIBRE
	m.camps.peint(0, 99.0)
	await _pose(Vector2(262, -420))
	ui.plan.ouvre()
	await essai.images(120)
	await essai.photo("carte-region")
	var p: PlanRegion = ui.plan.plan
	p.agrandit(3.2, p.size / 2, true)
	p.va(Vector2(290, -480))
	await essai.images(60)
	p.touche(p.vers_ecran(Contrees.LIEUX[6][3]))
	await essai.images(40)
	await essai.photo("carte-velours")
	p.va(Vector2(20, -60), p.zoom_min() * 4.4)
	p.touche(Vector2(-500, -500))
	await essai.images(60)
	await essai.photo("carte-hameau")
	ui.plan.pose_repere(Contrees.VELOURS)
	ui.plan.ferme()
	await essai.images(90)
	await essai.photo("carte-fleche")
	ui.pause()
	await essai.images(40)
	await essai.photo("pause")
	RenderingServer.render_loop_enabled = true
