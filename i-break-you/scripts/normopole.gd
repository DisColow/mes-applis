class_name Normopole
extends Monde
## Normopole, la dernière région : le lotissement témoin, le faubourg en brique, la ville en béton puis le siège de NORMA, en
## ligne droite vers le nord. Autrefois, elle commençait juste derrière le hameau. On y arrive par l'arche derrière le réveil géant.

const METIERS := [["caserne", 34.5, -113.0, 0], ["commissariat", 35.0, -139.0, 3], ["hopital", -36.0, -239.0, 0], ["centrale", 37.0, -238.0, 0]]
const ETALS := [[Vector3(-10.2, 0, -153.0), -PI / 2, "CHEZ GINETTE"]]
const BORNES := [[Vector2(6.8, -70.5), "le faubourg"], [Vector2(9.0, -147.0), "le chantier"], [Vector2(8.6, -226.0), "le centre-ville"], [Vector2(11.0, -264.0), "le siège de NORMA"]]
const VERS_MORNEVILLE := Vector2(40, -286)  ## À droite du siège.
const VERS_PLAINE := Vector2(-40, 2)
const RUE := Color(0.5, 0.52, 0.62)
const ANTENNE_VILLE := 1
const SIEGE := 2


func _init() -> void:
	zone = Mondes.NORMOPOLE
	sol.free()
	sol = SolVille.new()
	_magasin_dit = true


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, camps, contrees]:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


func complete() -> bool:
	return true


func chez_norma(_x: float, z: float) -> bool:
	return z <= VILLE_Z


func reserve_ici(x: float, z: float) -> bool:
	return Barrages.reserve_ville(x, z)


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _terrain() -> void:
	carton = Carton.actif()
	boite = Rect2(-BORD_X - 15.0, FOND_Z - 15.0, BORD_X * 2.0 + 30.0, DEBUT_Z - FOND_Z + 31.0)
	plan = Carte.pour(zone)
	_eaux()
	sol.prend(plan)
	if not carton:
		_cretes()
	sol.route(-4.0, 4.0, 20.0, -270.0, 0.04, RUE)
	sol.route(-36.0, -4.0, 5.0, -1.0, 0.045, RUE)
	for z: float in [-104.0, -178.0, -201.0, -224.0]:
		sol.route(-54.0, 54.0, z + 3.0, z - 3.0, 0.05, Color(0.53, 0.55, 0.65))
	sol.route(-24.0, 24.0, -262.0, -308.0, 0.05, Color(0.72, 0.7, 0.84))
	for k in 45:
		sol.route(-0.2, 0.2, -2.0 - k * 6.0, -5.0 - k * 6.0, 0.07, Color(1, 0.95, 0.7))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	for n in nuages:  # Au-dessus de la ville, pas à côté.
		n.position.x = fposmod(n.position.x + 70.0, 140.0) - 70.0
	if carton:
		_met_en_carton("ville")
	else:
		_mer(Mondes.THEMES.ville.mer)


func places_magasins() -> Array:
	return ETALS


func places_metiers() -> Array:
	return METIERS


func places_reprises() -> Array:
	return BORNES


func _batit() -> void:
	var toits := [Color(0.93, 0.27, 0.25), Color(0.7, 0.36, 0.6), Color(0.2, 0.55, 0.78)]
	# Le lotissement témoin : six fois la même maison.
	for k in 6:
		_batiment((-14.0 if k % 2 == 0 else 14.0), -13.0 - (k / 2) * 21.0, 5, 5, 2, Batiment.Mat.BOIS, Color(0.86, 0.87, 0.93), Color(0.62, 0.64, 0.78), true)
		batiments[-1].camp = Casse.Camp.VILLAGE  # Il y a quand même des gens dedans.
	# Le faubourg, en brique.
	var briques := [Color(0.95, 0.47, 0.38), Color(1.0, 0.68, 0.4), Color(1.0, 0.86, 0.6)]
	for k in 8:
		var s := -1.0 if k % 2 == 0 else 1.0
		var loin := (k / 2) % 2 == 1
		_batiment(s * (32.0 if loin else 14.0), -80.0 - (k / 4) * 38.0 - (6.0 if loin else 0.0), 5, 6, 3 + k % 2, Batiment.Mat.BRIQUE, briques[k % 3], toits[(k + 1) % 3], true)
	_batiment(0, -136, 3, 3, 9, Batiment.Mat.BRIQUE, Color(0.85, 0.5, 0.42), Color.WHITE, false, 4, "l'antenne du faubourg")
	# La ville en béton.
	for k in 12:
		var s := -1.0 if k % 2 == 0 else 1.0
		var loin := (k / 2) % 2 == 1
		_batiment(s * (37.0 if loin else 16.0), -167.0 - (k / 4) * 23.0, 5 + k % 2, 5, 6 + (k * 5) % 7, Batiment.Mat.BETON, GRIS[k % 4], Color(0.9, 0.3, 0.3), false)
	_batiment(0, -234.5, 5, 5, 12, Batiment.Mat.BETON, Color(0.86, 0.66, 0.8), Color.WHITE, false, 4, "l'antenne de la ville")
	# Le siège de NORMA, en acier.
	_batiment(0, -286, 7, 7, 16, Batiment.Mat.ACIER, Color(0.5, 0.54, 0.82), Color(0.88, 0.2, 0.2), false, 6, "le siège de NORMA")
	for k in 4:
		_batiment(-30.0 + 60.0 * (k % 2), -272.0 - 24.0 * (k / 2), 4, 4, 5, Batiment.Mat.ACIER, Color(0.58, 0.62, 0.86), Color(0.88, 0.2, 0.2), false)
	for k in 46:
		var s := -1.0 if k % 2 == 0 else 1.0
		var z := 8.0 - k * 6.6
		var x := s * _rng.randf_range(42 if z < -66 else 26, 54)
		var rot := _rng.randf() * TAU
		if not reserve_ici(x, z) and Vector2(x, z).distance_to(VERS_PLAINE) > 9.0 and Vector2(x, z).distance_to(VERS_MORNEVILLE) > 9.0:
			_objet("sapin" if k % 3 else "arbre", x, z, rot)
	for k in 21:
		var s := -1.0 if k % 2 == 0 else 1.0
		if not reserve_ici(s * 5.2, -12.0 - k * 12.0):
			_objet("lampadaire", s * 5.2, -12.0 - k * 12.0, PI / 2 * s)
	for k in 20:
		var s := -1.0 if k % 2 == 0 else 1.0
		var x := s * _rng.randf_range(2.2, 7.5)
		var z := -38.0 - k * 11.5
		var rot := _rng.randf_range(-0.3, 0.3)
		if not reserve_ici(x, z):
			_objet(["citadine", "tacot", "citadine"][k % 3] if k < 10 else ["fourgon", "citadine", "citadine"][k % 3], x, z, rot)
	# De quoi se cacher, en travers de la rue : chaque combat a au moins deux abris à portée.
	for k in 19:
		var s := -1.0 if k % 2 == 0 else 1.0
		var x := s * _rng.randf_range(2.5, 7.0)
		var z := -99.0 - k * 9.6
		var rot := _rng.randf_range(-0.3, 0.3)
		if absf(z + 136.0) > 6.0 and absf(z + 234.5) > 7.0 and z > -276.0 and not reserve_ici(x, z):  # Pas dans les antennes.
			_objet(["barriere", "sacs", "benne"][k % 3], x, z, rot)
	_objet("agglo", -6.6, -5.0, 0.3).ecris("Bienvenue. Restez calme.", "NORMOPOLE")
	_objet("agglo", 8.4, -68.0, -0.3).ecris("Lotissement témoin", "NORMA")
	_objet("agglo", 8.4, -148.0, -0.3).ecris("Masses interdites", "VILLE")
	_objet("danger", -11.5, -245.0, 0.3).ecris("SIÈGE DE NORMA\nBâtiment incassable*")


## Un bâtiment tombe du côté de sa caisse : elles sont donc placées face au voisin, à la caisse suivante ou à la rue.
func _pose_caisses_rouges() -> void:
	const AVANT := Vector3(0, 0, -1)
	const ARRIERE := Vector3(0, 0, 1)
	for p: Array in [[3, "rue"], [6, AVANT], [7, "rue"], [10, ARRIERE], [11, AVANT], [15, AVANT], [16, "dehors"],
			[19, "dehors"], [20, AVANT], [23, "rue"], [24, "dehors"]]:
		var rue := Vector3(-signf(batiments[p[0]].position.x), 0, 0)
		_colle_explosif(p[0], p[1] if p[1] is Vector3 else (rue if p[1] == "rue" else -rue))
	for p: Vector2 in [Vector2(-4, -106), Vector2(4.5, -133), Vector2(4, -183), Vector2(-4.5, -208), Vector2(-3.6, -279.4), Vector2(0, -279.4), Vector2(3.6, -279.4)]:
		_objet("explosif", p.x, p.y, 0.2)


func _peuple_plaine() -> void:
	pass


## Entre le faubourg et la ville : un immeuble avec son échafaudage, une grue, et des bombes tout en haut.
func _pose_chantier() -> void:
	var y := sol.aplanit(Vector2(-31, -142), Vector2(14, 12))  # Tout le chantier est sur un même replat.
	var b := _batiment(-24, -143, 5, 5, 5, Batiment.Mat.BETON, Color(0.95, 0.72, 0.5), Color(0.9, 0.3, 0.3), false)
	var e := _structure(Structure.echafaudage(5), Vector3(-18.9, y, -143))
	e.appui = b
	var g := _structure(Structure.grue(), Vector3(-37, y, -143))
	var vers := Vector3(-16, y, -167) - g.position  # La flèche vise la ville : en tombant, elle fait mal.
	g.rotation.y = atan2(-vers.x, -vers.z)
	g.pose_monte_charge()
	bombes.pose(g.bout())
	bombes.pose(b.position + Vector3.UP * 5 * Batiment.T)
	for k in [17, 20, 22, 25]:  # Des toits de la ville, à atteindre en grimpant ou en planant.
		bombes.pose(_debout(k).position + Vector3.UP * (_debout(k).taille.y - 1) * Batiment.T)
	_objet("direction", -8.5, -132.0, 0.2).ecris("BOMBES\nTout en haut", "Chantier")


func _apres_batiments() -> void:
	pass


func _pose_camps() -> void:
	camps.monde = self


func _pose_machine() -> void:
	machine = Machine.new()  # Le Tamanorme est resté au hameau : l'interface trouve ici sa place vide, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)


func rangs_chats() -> Array:
	return [9, 12, 19, 24]


func _installe_lieux() -> void:
	livraisons.monde = self
	contrees.monde = self
	passages.monde = self
	barrages.monde = self
	barrages.sur = [Barrages.B.TUNNEL, Barrages.B.ESCALIER]
	add_child(barrages)


func gardes_du_debut() -> Array:
	return [[7, -88, 0], [-7, -100, 0], [6, -118, 0], [-9, -130, 3], [8, -165, 0], [-7, -178, 0], [9, -186, 1], [-8, -200, 3], [7, -212, 1], [0, -224, 2],
		[-9, -262, 3], [9, -264, 1], [-14, -268, 2], [14, -268, 2], [0, -262, 1]]


func _pose_portails() -> void:
	_portail_prevu("monde", VERS_PLAINE.x, VERS_PLAINE.y, PI / 2)
	_portail_prevu(Mondes.MORNEVILLE, VERS_MORNEVILLE.x, VERS_MORNEVILLE.y, -PI / 2)


func _pose_guichet() -> void:
	pass


## Personne dans les rues : tout le monde est au bureau. Sauf Ginette, derrière son étal.
func _installe_habitants() -> void:
	if not Figurine.active():
		return
	for x in magasins:
		var n := Habitant.new()
		n.monde = self
		n.marchande = true
		n.teintes = [Color("c2417a"), Color("ffd166")]
		n.position = x.place_marchande()
		add_child(n)
		habitants.append(n)


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func jouable(p: Vector3) -> Vector3:
	return Vector3(clampf(p.x, -BORD_X, BORD_X), p.y, clampf(p.z, barrages.nord(), DEBUT_Z))


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	for h in herbes:
		h.refait(pos, rayon * 1.4)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)
	for b in batiments:
		if b.restants > 0 and not barrages.abrite(b.position) and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, b.position.y + 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return sol.trou(x, z) > 0.8)
	for o: Objet in objets.duplicate():
		if not o._parti and sol.trou(o.position.x, o.position.z) > 0.6:
			o.encaisse(999.0, dir * 8.0 + Vector3.UP * 6.0, self)


# --- L'histoire -----------------------------------------------------------------

func commence(niveau_depart := 1) -> void:
	heros.position.y = hauteur(heros.position.x, heros.position.z) + 0.1
	super(niveau_depart)


## Les antennes, l'une après l'autre, jusqu'au siège. Le siège tombé, c'est la fin.
func prochain_but() -> String:
	for a in _antennes:
		if not a.detruit:
			cible = a
			break
	if cible == null:
		fini = true
		return ""
	var t := "Démolis %s" % cible.nom
	if cible == _antennes[SIEGE] and niveau < NIVEAU_SIEGE:
		t += " (reviens plus costaud : niveau %d)" % NIVEAU_SIEGE
	var k := barrages.devant(cible.global_position)
	if k >= 0:  # D'abord, il faut passer.
		cible = barrages.lieux[k].noeud
		t = "Ouvre la route : %s" % String(Barrages.LIEUX[k].mur).to_lower()
		if not barrages.peut(k):
			t = String(Barrages.LIEUX[k].source) + (", dans la grande forêt" if k == Barrages.B.ESCALIER else ", au hameau")
	return t


func grande_quete() -> Dictionary:
	var a := _antennes
	return {"nom": "Faire tomber NORMA", "resume": "Normopole. Tout y est droit, propre et à l'heure. Ibrek sait casser. Ça tombe bien.", "etapes": [
		["Démolis l'antenne du faubourg", a[0].detruit],
		["Ouvre le tunnel de la ville", not barrages._ferme(Barrages.B.TUNNEL)],
		["Démolis l'antenne de la ville", a[ANTENNE_VILLE].detruit],
		["Sauve Chutt, puis ouvre le grand escalier", not barrages._ferme(Barrages.B.ESCALIER)],
		["Démolis le siège de NORMA", a[SIEGE].detruit]]}
