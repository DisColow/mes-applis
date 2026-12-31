extends Node
## La première région (voir relief.gd, contrees.gd). Lancés par essai.gd :
##   region         vérifie le relief, les chemins, les repères, le village et les découvertes ;
##   vue-region [nom…]  ses vues, dans /tmp/vues ;  captures-region  celles du README.

var essai: Node

## nom, œil (x, hauteur au-dessus du sol, z), ce qu'on regarde (pareil).
const VUES := [["col", Vector3(100, 4, -41), Vector3(300, 14, -250)], ["mont", Vector3(502, 14, -365), Vector3(300, -20, -560)], ["mont-est", Vector3(514, 6, -350), Vector3(850, 0, -600)], ["mont-sud", Vector3(520, 6, -345), Vector3(760, 0, 0)],
	["vallon", Vector3(2, 5, -76), Vector3(-6, 4, -130)], ["vallon-nord", Vector3(12, 8, -214), Vector3(0, 8, -290)], ["hameau", Vector3(1.5, 4, 15), Vector3(-7, 1, -30)],
	["col-automne", Vector3(262, 5, -352), Vector3(250, 6, -500)], ["velours", Vector3(252, 5, -487), Vector3(300, 4, -510)], ["velours-place", Vector3(285, 3, -486), Vector3(292, 4, -520)], ["velours-ciel", Vector3(170, 42, -455), Vector3(262, 0, -508)], ["champs", Vector3(246, 4, -478), Vector3(200, 4, -530)],
	["livres", Vector3(215, 8, -625), Vector3(150, 20, -682)], ["automne", Vector3(330, 9, -650), Vector3(560, 10, -620)],
	["lavande", Vector3(845, 8, -560), Vector3(740, 6, -430)], ["reveil", Vector3(790, 8, -590), Vector3(893, 18, -628)], ["foret", Vector3(620, 6, -40), Vector3(740, 6, -110)], ["lampe", Vector3(730, 8, -45), Vector3(800, 24, 28)],
	["mont-route", Vector3(640, 6, -318), Vector3(520, 40, -345)], ["loin", Vector3(130, 5, -60), Vector3(520, 40, -345)], ["scierie", Vector3(640, 14, -18), Vector3(672, 4, 26)], ["usine", Vector3(715, 20, -424), Vector3(656, 5, -505)],
	["ciel", Vector3(300, 230, 60), Vector3(520, 0, -420)], ["theiere", Vector3(565, 5, -668), Vector3(585, 4, -690)], ["champignons", Vector3(625, 4, -116), Vector3(625, 3, -145)], ["roue", Vector3(780, 5, -530), Vector3(745, 8, -548)], ["bowling", Vector3(420, 7, -15), Vector3(393, 3, -45)], ["normopole", Vector3(832, 6, -690), Vector3(872, 3, -700)], ["chutt", Vector3(835, 5, -131), Vector3(872, 3, -118)]]


func ok(vrai: bool, quoi: String) -> void:
	essai.verifie(vrai, quoi)


func joue() -> void:
	match essai.mode:
		"region": await verifie_tout()
		"captures-region": await vues(["mont", "col-automne", "velours", "champs", "livres", "reveil", "lampe", "lavande", "foret"], "region-")
		"vue-region":
			var noms := Array(OS.get_cmdline_user_args()).slice(1)
			await vues(noms if noms else VUES.map(func(v: Array) -> String: return v[0]), "/tmp/vues/r-")


func vues(noms: Array, ou: String) -> void:
	RenderingServer.render_loop_enabled = false
	essai.principal.interface._lance(8)
	await essai.images(40)
	var m: Monde = essai.monde()
	essai._calme()
	essai.principal.interface.visible = false
	m.camera.set_process(false)
	m.heros.visible = false
	if "champs" in noms:  # À moitié labourés.
		for k in m.contrees.sillons.size():
			if m.contrees.sillons[k][0].z < -512.0:
				m.contrees.laboure(m.contrees.sillons[k][0])
	for v: Array in VUES:
		if v[0] in noms:
			m.camera.position = Vector3(v[1].x, m.hauteur(v[1].x, v[1].z) + v[1].y, v[1].z)
			m.camera.look_at(Vector3(v[2].x, m.hauteur(v[2].x, v[2].z) + v[2].y, v[2].z))
			m.heros.position = m.camera.position + m.camera.basis.z * 3.0
			await essai.images(16)
			await essai.photo(ou + v[0])
			print(v[0], " : ", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME), " dessins, ", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME) / 1000, " k triangles")
	RenderingServer.render_loop_enabled = true


func verifie_tout() -> void:
	ok(not Relief._lis().is_empty(), "cartes/relief.bin est à jour (sinon : godot --headless --path . -- relief)")
	_routes()
	essai.principal.interface._lance(8)
	await essai.images(30)
	var m: Monde = essai.monde()
	essai._calme()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	_places(m)
	_collines()
	await _reperes(m)
	await _champs(m)
	_lieux(m)
	_vent(m)
	await _antenne(m)
	_garde(m)


func _routes() -> void:
	for r: Dictionary in Plaine.toutes_les_routes():
		var pire := 0.0
		var ou := Vector2.ZERO
		var pts: PackedVector2Array = r.pts
		for k in range(2, pts.size()):
			var a := Relief.lis(Relief.grille(), pts[k - 2])
			var pente := absf(Relief.lis(Relief.grille(), pts[k]) - a) / pts[k].distance_to(pts[k - 2])
			if pente > pire:
				pire = pente
				ou = pts[k]
		ok(pire < 0.42, "la route de %s à %s se monte (pente au pire %d %% en %s)" % [pts[0].round(), pts[-1].round(), roundi(pire * 100), ou.round()])


## Rien sur une route, rien dans une pente, et chaque lieu nommé au sec sur la carte.
func _places(m: Monde) -> void:
	for p: Array in Contrees.METIERS:
		var c := Vector2(p[1], p[2])
		var demi := Vector2(Metiers.emprise(p[0], p[3])) * Batiment.T * 0.5
		var bas := INF
		var haut := -INF
		for u: float in [-1.0, 0.0, 1.0]:
			for v: float in [-1.0, 0.0, 1.0]:
				var h := m.plaine.hauteur(c.x + demi.x * u, c.y + demi.y * v)
				bas = minf(bas, h)
				haut = maxf(haut, h)
		ok(haut - bas < 1.2 and Plaine.loin_des_routes(c.x, c.y) > minf(demi.x, demi.y) - 1.0, "%s : à plat (%.1f m) et à côté de la route (%.1f)" % [p[0], haut - bas, Plaine.loin_des_routes(c.x, c.y)])
	for p: Array in Reprises.PLACES.slice(4):
		ok(Plaine.loin_des_routes(p[0].x, p[0].y) > 1.0, "la borne « %s » n'est pas sur la route" % p[1])
	ok(m.quetes.liste.size() > 12 and Contrees.rangs_chats(m).size() == 3, "trois chatons de plus dans les contrées")
	var ville := m.batiments.filter(func(b: Batiment) -> bool: return b.metier in ["commissariat", "centrale", "caserne"])
	ok(ville.is_empty(), "plus un bâtiment de la ville dans la première région")
	var loin := 0.0
	for a: Array in Contrees.LIEUX:
		var pres := INF
		for b: Array in Contrees.LIEUX:
			if a != b:
				pres = minf(pres, (a[3] as Vector2).distance_to(b[3]))
		loin = maxf(loin, pres)
	ok(loin < 270.0, "jamais plus de %d m entre un lieu et le suivant" % roundi(loin))


func _collines() -> void:
	var a := Erosion.collines(41, 2.0, 20.0, 5)
	var haut := 0.0
	var bord := 0.0
	for k in a.size():
		haut = maxf(haut, a[k])
		if k % 41 in [0, 40] or k < 41 or k >= 1640:
			bord = maxf(bord, a[k])
	ok(haut > 8.0 and haut < 32.0 and bord < 0.01 and a != Erosion.collines(41, 2.0, 20.0, 6), "des collines toutes faites : %.1f m, à zéro au bord, jamais les mêmes" % haut)


## Chaque échelle se monte vraiment, et chacune mène à la suivante.
func _reperes(m: Monde) -> void:
	var h := m.heros
	var noms := ["livres", "lampe", "réveil"]
	for k in 3:
		var pied := Reperes.pied(k)
		var l: Array = m.prises.prises.filter(func(p: Prises.Prise) -> bool: return Vector2(p.pied.x - pied.x, p.pied.z - pied.z).length() < 26.0)
		var fautes := []
		for p: Prises.Prise in l:
			h.grimpe.lache()
			h.position = p.pied + p.n * 1.1 + Vector3.UP * 0.2
			h.velocity = Vector3.ZERO
			await essai.images(12)
			if h.position.y < p.pied.y - 1.5:
				fautes.append("on tombe avant %.0f m" % (p.pied.y - pied.y))
				continue
			var fini: bool = await essai._pousse_jusque(-p.n, func() -> bool: return h.position.y > p.pied.y + p.haut - 0.35 and h.grimpe.etat == Grimpe.E.RIEN and h.is_on_floor(), 900)
			if not fini:
				fautes.append("échelle de %.0f m : arrêté à %.1f / %.1f" % [p.pied.y - pied.y, h.position.y - p.pied.y, p.haut])
		ok(fautes.is_empty(), "%s : les %d échelles se montent %s" % [noms[k], l.size(), fautes])
		h.grimpe.lache()
		h.position = m.contrees.reperes.toit(k) + Vector3.UP * 2.0
		h.velocity = Vector3.ZERO
		var points := h.carrure.points
		await essai.images(60)
		ok(m.contrees.reperes.pris[k] and h.carrure.points >= points + 2 and h.position.y > pied.y + Reperes.TOITS[k].y - 1.6, "%s : on tient tout en haut (%.1f m) et on y gagne deux muscles (%d)" % [noms[k], h.position.y - pied.y, h.carrure.points - points])


func _champs(m: Monde) -> void:
	var h := m.heros
	var c := m.contrees
	h.position = m.sol_pose(Vector2(190, -528)) + Vector3.UP * 0.5
	h.planche.verrouillee = false
	h.planche.monte()
	await essai.images(3)
	var avant := c.laboures
	for k in 30:
		h.position = m.sol_pose(Vector2(190, -528 + k)) + Vector3.UP * 0.8
		await essai.images(1)
	ok(c.laboures > avant + 6, "la planche laboure en passant (%d morceaux)" % (c.laboures - avant))
	h.planche.descend()
	for s: Array in c.sillons:
		c.laboure(s[0])
	ok(c.laboures == c.sillons.size() and c.a_labourer() == null, "les %d morceaux de sillon se labourent tous" % c.sillons.size())


func _lieux(m: Monde) -> void:
	var c := m.contrees
	c.vus.clear()
	var h := m.heros
	for l: Array in Contrees.LIEUX:
		h.position = m.sol_pose(l[3]) + Vector3.UP
		c._cherche()
	ok(c.vus.size() == Contrees.LIEUX.size() and c.prochain().is_empty(), "les %d lieux se découvrent" % c.vus.size())


func _vent(m: Monde) -> void:
	var c := m.contrees
	c.vus.erase("lampe")
	c.get_node("Petales").visible = false
	m.heros.position = m.sol_pose(Vector2(700, -60))
	c._rafale = -0.01
	c._souffle(0.02)
	ok(c.get_node("Petales").visible and c._vers.dot((Vector3(800, 0, 28) - Vector3(700, 0, -60)).normalized()) > 0.99, "les pétales partent vers le lieu qui manque")
	c.vus["lampe"] = true


func _antenne(m: Monde) -> void:
	var a := m._antennes[1]
	ok(Vector2(a.position.x, a.position.z).distance_to(Monde.GRANDE_ANTENNE) < 1.0 and not m.contrees.reperes.sonne, "la grande antenne tient le réveil en sommeil")
	m.batiment_detruit(a)
	await essai.images(30)
	ok(m.contrees.reperes.sonne, "elle tombe : le réveil sonne")


func _garde(m: Monde) -> void:
	var d := m.contrees.sauve()
	var c := Contrees.new()
	c.monde = m
	m.add_child(c)
	c.charge(d)
	ok(c.vus.size() == Contrees.LIEUX.size() and c.laboures == c.sillons.size() and c.reperes.pris == [true, true, true] and c.reperes.sonne, "tout est retenu dans la sauvegarde")
	c.queue_free()
