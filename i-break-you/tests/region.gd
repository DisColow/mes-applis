extends Node
## La première région (voir relief.gd, contrees.gd). Lancés par essai.gd :
##   region         vérifie le relief, les chemins, les repères, le village et les découvertes ;
##   vue-region [nom…]  ses vues, dans /tmp/vues ;  captures-region  celles du README.

var essai: Node

## nom, œil (x, hauteur au-dessus du sol, z), ce qu'on regarde (pareil).
const VUES := [["bobo-so", Vector3(-146, 3, 14), Vector3(-134, 12, -30)], ["bobo-ouest", Vector3(-146, 3, -20), Vector3(-130, 14, -50)], ["jardin", Vector3(-79, 2, 42), Vector3(-100, 4, 38)], ["jouets", Vector3(-34, 15, -84), Vector3(-66, 0, -104)], ["source", Vector3(-78, 6, -220), Vector3(-76, 2, -178)], ["arc", Vector3(-78, 6, -266), Vector3(-76, 2, -224)], ["depart", Vector3(1.5, 4.5, 51), Vector3(-3, 3, 0)], ["ferme", Vector3(3, 6, 62), Vector3(-26, 3, 32)], ["pre", Vector3(-10, 7, 48), Vector3(-45, 1, 75)], ["mais", Vector3(4, 6, 74), Vector3(34, 1, 44)], ["ciel-sud", Vector3(0, 70, 118), Vector3(-5, 0, 10)],
	["bord-ouest", Vector3(-136, 5, 20), Vector3(-154, 4, 60)], ["ouest", Vector3(-72, 9, -100), Vector3(-140, 6, -150)], ["nord-vallon", Vector3(0, 8, -300), Vector3(-30, 24, -400)], ["ciel-ouest", Vector3(-40, 90, -250), Vector3(-130, 0, -60)], ["cloture", Vector3(44, 6, 20), Vector3(54, 3, 70)], ["col", Vector3(100, 4, -41), Vector3(300, 14, -250)], ["mont", Vector3(502, 14, -365), Vector3(300, -20, -560)], ["mont-est", Vector3(514, 6, -350), Vector3(850, 0, -600)], ["mont-sud", Vector3(520, 6, -345), Vector3(760, 0, 0)],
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
		"captures-region": await vues(["ferme", "pre", "mais", "mont", "col-automne", "velours", "champs", "livres", "reveil", "lampe", "lavande", "foret"], "region-")
		"mesure-champ": await mesure_champ()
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
	await _au_champ(m)
	await _bords(m)
	await _ferme(m)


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


## Rien n'est dessiné pour rien, et rien ne manque : ce qui vole se voit partout, l'herbe suit, les champs vides ne coûtent rien.
func _au_champ(m: Monde) -> void:
	var coin := Vector3(Plaine.X1 - 10.0, 40.0, Plaine.Z1 + 10.0)
	for n: Node in [m.destruction, m.projectiles]:
		for g: Node in n.find_children("*", "MultiMeshInstance3D", true, false):
			ok(g.custom_aabb.has_point(coin), "%s : ce qui vole se voit jusqu'au bout de la région" % n.get_script().resource_path.get_file())
	for p: Vector2 in [Vector2(250, -60), Vector2(262, -72), Vector2(700, -72)]:
		m.heros.position = essai.au_sol(p.x, p.y)
		await essai.images(3)
		for h: Herbes in m.herbes:
			var faux := 0
			var n := 0
			for k in h._carres.size():
				var mm := h._carres[k].multimesh
				if not h._carres[k].visible:
					continue
				var l := h.bord * h.case
				var d := p.distance_to(p.clamp(Vector2(h._ou[k]) * l, Vector2(h._ou[k] + Vector2i.ONE) * l))
				n += mm.visible_instance_count if d < h._portee else 0
				var b := h._carres[k].custom_aabb
				for i in 5:
					var x := b.position.x + b.size.x * (0.1 + 0.2 * i)
					var y := m.hauteur(x, b.get_center().z)
					faux += int(y < b.position.y or y > b.end.y - 1.0)
			ok(n > 150 and faux == 0, "herbe en %s : %d touffes, chacune dans sa boîte" % [p, n])


## Ce que Godot envoie au dessin parce qu'un bout dépasse dans le champ, et ce qui est vraiment devant la caméra, en milliers de
## triangles. Le compte est fait ici, pas par la carte graphique.
const MARCHES := [["hameau", Vector2(0, 6), 0.0], ["place", Vector2(0, -42), 0.0], ["prés", Vector2(165, 5), -0.8], ["prés, vers le nord", Vector2(250, -60), 0.0], ["bois", Vector2(365, -90), 0.0],
	["automne", Vector2(246, -410), 0.0], ["velours", Vector2(252, -487), -1.0], ["lavandes", Vector2(700, -424), -0.6], ["forêt", Vector2(700, -72), -1.2], ["forêt, vers l'ouest", Vector2(700, -72), 1.57], ["mont", Vector2(516, -340), 0.8]]


func mesure_champ() -> void:
	RenderingServer.render_loop_enabled = false  # Il faut un écran (les MultiMesh ne répondent pas sans), et --fixed-fps.
	essai.principal.interface._lance(8)
	await essai.images(60)
	var m: Monde = essai.monde()
	essai._calme()
	var total := {}
	for v: Array in MARCHES:
		m.heros.position = essai.au_sol(v[1].x, v[1].y)
		m.heros.velocity = Vector3.ZERO
		m.camera.lacet = v[2]
		m.heros.tourne_vers(Vector3.FORWARD.rotated(Vector3.UP, v[2]))
		await essai.images(70)
		var cam := get_viewport().get_camera_3d()
		var plans := cam.get_frustum()
		var par := {}
		var envoye := 0.0
		var utile := 0.0
		for g: GeometryInstance3D in m.find_children("*", "GeometryInstance3D", true, false):
			if not g.is_visible_in_tree() or g.layers & cam.cull_mask == 0 or g.cast_shadow == GeometryInstance3D.SHADOW_CASTING_SETTING_SHADOWS_ONLY or not (g is MeshInstance3D or g is MultiMeshInstance3D):
				continue
			var boite: AABB = g.custom_aabb if g.custom_aabb.has_surface() else g.get_aabb()
			if not _dedans(plans, g.global_transform, boite):
				continue
			var d := cam.global_position.distance_to(g.global_transform * boite.get_center())
			if g.visibility_range_end > 0.0 and d > g.visibility_range_end or d < g.visibility_range_begin:
				continue
			var r := _compte(g, plans)
			if r.is_empty():
				continue
			envoye += r[0]
			utile += r[1]
			var n: Node3D = g
			while n.get_parent() != m and n.get_parent() is Node3D:
				n = n.get_parent()
			var q: String = (n.get_script().resource_path.get_file() if n.get_script() else n.get_class()) + ("" if g is MeshInstance3D else " (multi)")
			if n == m.plaine and g is MeshInstance3D:
				q += " sol" if g in m.plaine._noeuds else " autre"
			for x: Dictionary in [par, total]:
				if not x.has(q):
					x[q] = [0.0, 0.0, 0]
				x[q][0] += r[0]
				x[q][1] += r[1]
				x[q][2] += 1
		print("%-20s envoyés %4d k, dans le champ %4d k (%d %% pour rien)" % [v[0], envoye / 1000, utile / 1000, 100.0 * (1.0 - utile / envoye)])
	var cles := total.keys()
	cles.sort_custom(func(a: String, b: String) -> bool: return total[a][0] - total[a][1] > total[b][0] - total[b][1])
	for q: String in cles.slice(0, 16):
		print("    %-28s envoyés %5d k, pour rien %5d k, %d dessins" % [q, total[q][0] / 1000, (total[q][0] - total[q][1]) / 1000, total[q][2]])


func _dedans(plans: Array[Plane], t: Transform3D, b: AABB) -> bool:
	for p in plans:
		var dehors := true
		for k in 8:
			if not p.is_point_over(t * b.get_endpoint(k)):
				dehors = false
				break
		if dehors:
			return false
	return true


var _sommets := {}


func _compte(g: GeometryInstance3D, plans: Array[Plane]) -> Array:
	var mesh: Mesh = g.mesh if g is MeshInstance3D else g.multimesh.mesh
	if mesh == null:
		return []
	var tri := 0
	for s in mesh.get_surface_count():
		tri += (mesh.surface_get_array_index_len(s) if mesh.surface_get_array_index_len(s) else mesh.surface_get_array_len(s)) / 3 if mesh is ArrayMesh else 12
	if g is MultiMeshInstance3D:
		var mm: MultiMesh = g.multimesh
		var n := mm.visible_instance_count if mm.visible_instance_count >= 0 else mm.instance_count
		var vus := 0
		for i in n:
			vus += int(_dedans(plans, g.global_transform * mm.get_instance_transform(i), mesh.get_aabb()))
		return [float(n * tri), float(vus * tri)]
	if g.get_aabb().size.length() < 12.0:
		return [float(tri), float(tri)]
	if not _sommets.has(mesh):
		_sommets[mesh] = mesh.get_faces()
	var f: PackedVector3Array = _sommets[mesh]
	var dans := 0
	var vu := 0
	for i in range(0, f.size() - 2, 9):  # Un triangle sur trois suffit.
		vu += 1
		var a := g.global_transform * f[i]
		var b := g.global_transform * f[i + 1]
		var c := g.global_transform * f[i + 2]
		dans += int(plans.all(func(p: Plane) -> bool: return not (p.is_point_over(a) and p.is_point_over(b) and p.is_point_over(c))))
	return [float(tri), float(tri) * dans / maxi(vu, 1)]


## Tout le carton se parcourt : le sol qu'on calcule est celui qu'on touche, et seule la paroi arrête.
func _bords(m: Monde) -> void:
	var espace := m.get_world_3d().direct_space_state
	var faux := 0
	var n := 0
	for i in 40:
		for j in 60:
			var x := -153.0 + i * 5.57
			var z := 108.0 - j * 14.7
			if x > 64.0 or Montagne.dedans(Vector3(x, 0, z)) or not Pourtour.la(x, z):
				continue
			var r := espace.intersect_ray(PhysicsRayQueryParameters3D.create(Vector3(x, 120, z), Vector3(x, -10, z), 1))
			if not r.is_empty() and r.position.y > m.hauteur(x, z) + 0.05:  # Un panneau, un rocher.
				continue
			n += 1
			faux += int(r.is_empty() or absf(r.position.y - m.hauteur(x, z)) > 0.05)
	ok(n > 300 and faux == 0, "autour du hameau, le sol calculé est celui qu'on touche (%d faux sur %d)" % [faux, n])
	var b := m.boite
	var h := m.heros
	for v: Array in [[Vector2(-138, 26), Vector2(-1, 0)], [Vector2(4, 90), Vector2(0, 1)], [Vector2(-100, -170), Vector2(-1, 0)], [Vector2(20, -740), Vector2(0, -1)], [Vector2(700, 85), Vector2(0, 1)], [Vector2(920, -300), Vector2(1, 0)]]:
		for planche: bool in [false, true]:
			h.position = m.sol_pose(v[0]) + Vector3.UP * 0.6
			h.velocity = Vector3.ZERO
			if planche != h.planche.active:
				if planche:
					h.planche.monte()
				else:
					h.planche.descend()
			var mur := func() -> float: return minf(minf(h.position.x - b.position.x, b.end.x - h.position.x), minf(h.position.z - b.position.y, b.end.y - h.position.z))
			var pres := INF
			for k in 420:
				h.velocity.x = v[1].x * 14.0
				h.velocity.z = v[1].y * 14.0
				await get_tree().physics_frame
				pres = minf(pres, mur.call())
				if pres < 1.2:
					break
			ok(pres < 1.2, "de %s, il touche le carton%s (à %.1f m)" % [v[0], " en planche" if planche else "", pres])
			ok(mur.call() > 0.0, "sans passer au travers")
	if h.planche.active:
		h.planche.descend()
	h.position = m.sol_pose(Ferme.DEPART) + Vector3.UP
	await essai.images(20)


func _ferme(m: Monde) -> void:
	for p: Array in Ferme.BATIMENTS:
		ok(m.batiments.any(func(x: Batiment) -> bool: return Vector2(x.position.x, x.position.z).distance_to(Vector2(p[1], p[2])) < 11.0), "%s est à la ferme" % p[0])
	var h := m.heros
	var avant := m.ferme._plants.size()
	h.position = m.sol_pose(Vector2(8, 50)) + Vector3.UP * 0.2
	for k in 150:
		h.velocity.x = 9.0
		h.velocity.z = 0.0
		await get_tree().physics_frame
	ok(avant - m.ferme._plants.size() > 10, "le maïs se couche sur son passage (%d plants)" % (avant - m.ferme._plants.size()))
	avant = m.ferme._plants.size()
	m.frappe_zone(m.sol_pose(Vector2(40, 60)) + Vector3.UP, 4.0, 5.0, Vector3.UP)
	ok(avant - m.ferme._plants.size() > 15, "et il saute en pop-corn sous un coup")
	m.arrache_sol(m.sol_pose(Vector2(-90, 70)), 9.0, 4.0, Vector3.ZERO)
	await essai.images(20)
	ok(m.pourtour.trou(-90, 70) > 2.0 and m.get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(Vector3(-90, 60, 70), Vector3(-90, -10, 70), 1)).position.y < m.hauteur_neuve(-90, 70) - 2.0, "le sol s'y creuse aussi")
