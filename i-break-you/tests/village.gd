extends Node
## Le hameau en terrasses. Lancés par essai.gd :
##   village           vérifie les étages, les ponts, l'escalier, le lacet, et qu'on ne reste pas coincé dans le ravin ;
##   captures-village  refait ses images ;  vue-village  les mêmes et d'autres, dans /tmp/vues.

var essai: Node

const VUES := [["depart", Vector3(1.5, 4.2, 15), Vector3(-7, 7.5, -30)], ["ciel", Vector3(34, 46, 12), Vector3(-2, 3, -36)], ["ravin", Vector3(-19, 5, -33.5), Vector3(6, 2, -29)],
	["pont", Vector3(-6.5, 8.2, -20.5), Vector3(3, 4, -32)], ["place", Vector3(9, 12.5, -35), Vector3(-8, 7.5, -52)], ["moulin", Vector3(-1, 14.5, -31), Vector3(-24, 18.5, -57)],
	["passerelle", Vector3(-19, 18, -60), Vector3(10, 12, -50)], ["est", Vector3(35, 9, -3), Vector3(16, 2, -22)], ["ouest", Vector3(-29, 9, -6), Vector3(-14, 3, -18)], ["nord", Vector3(9, 9, -74), Vector3(-10, 8, -52)]]


func joue() -> void:
	match essai.mode:
		"village": await verifie_tout()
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
