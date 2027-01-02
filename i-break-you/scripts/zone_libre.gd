class_name ZoneLibre
extends Monde
## Une zone à part : un terrain vide entouré de montagnes, et tout ce que la carte y pose.
## Créée dans l'éditeur, ou livrée avec le jeu (cartes/zones/, voir Carte.livree).
## On y vient et on en repart par un portail (voir portail.gd), sans quitter la partie en cours.

const CONTRE := 0.6  ## Le nez contre le carton.


func _init(id := "") -> void:
	zone = id
	plan = Carte.pour(id)
	sol.free()
	sol = SolZone.new(plan.theme)
	_magasin_dit = true
	_rng.seed = hash(id)


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, barrages, camps] + herbes:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


func _montagnes() -> void:
	pass


func places_reprises() -> Array:
	return []


func _terrain() -> void:
	carton = Carton.actif()
	boite = Rect2(-BORD_X - 15.0, FOND_Z - 15.0, BORD_X * 2.0 + 30.0, DEBUT_Z - FOND_Z + 31.0)
	if zone == Mondes.VALLEE:  # Son relief va jusqu'aux parois : on peut les toucher.
		boite = Rect2(-64, -315, 128, 336)
	_eaux()
	Formes.materiau_sol().set_shader_parameter("falaise", 1.0)
	sol.prend(plan)
	if not carton:
		_cretes()
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	if carton:
		_met_en_carton(plan.theme)
	else:
		_mer(Mondes.THEMES[plan.theme].mer)


func _construit() -> void:
	_pose_ajouts(["batiment", "metier"])
	_recouche()
	sol.construit()
	add_child(eau)
	eau.construit()
	for h in herbes:
		h.monde = self
		add_child(h)
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	voisinage.monde = self
	add_child(voisinage)
	livraisons.monde = self
	_pose_ajouts(["objet", "ennemi", "portail", "decoupe"])


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func jouable(p: Vector3) -> Vector3:
	if zone == Mondes.VALLEE and carton:
		return Vector3(clampf(p.x, boite.position.x + CONTRE, boite.end.x - CONTRE), p.y, clampf(p.z, boite.position.y + CONTRE, boite.end.y - CONTRE))
	return Vector3(clampf(p.x, -BORD_X, BORD_X), p.y, clampf(p.z, FOND_Z, DEBUT_Z))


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
		if b.restants > 0 and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, b.position.y + 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return sol.trou(x, z) > 0.8)
	for o: Objet in objets.duplicate():
		if not o._parti and sol.trou(o.position.x, o.position.z) > 0.6:
			o.encaisse(999.0, dir * 8.0 + Vector3.UP * 6.0, self)


func refus_ici(x: float, z: float, demi := 0.0) -> String:
	return "Hors de la carte" if absf(x) + demi > BORD_X or z + demi > DEBUT_Z or z - demi < FOND_Z else ""


func fige_ici(x: float, z: float) -> bool:
	return zone != Mondes.VALLEE and Carte.au_bord(x, z)


# --- Partie ---------------------------------------------------------------------

func commence(niveau_depart := 1) -> void:
	heros.position.y = hauteur(heros.position.x, heros.position.z) + 0.1
	super(niveau_depart)


func _envoie_renfort() -> void:
	pass  # Les ennemis d'ici sont ceux que l'éditeur a posés.


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = null
	var t := "Explore : %s" % plan.nom
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


func grande_quete() -> Dictionary:
	var etapes := [["Tout casser, ou pas", false]]
	if eau.coffres.size():
		var n := eau.coffres.filter(func(c: Dictionary) -> bool: return c.ouvert).size()
		etapes.push_front(["Les trésors de l'eau : %d sur %d" % [n, eau.coffres.size()], n == eau.coffres.size()])
	return {"nom": plan.nom, "resume": "Un coin du monde, derrière un portail.", "etapes": etapes}
