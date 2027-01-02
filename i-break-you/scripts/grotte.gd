class_name Grotte
extends Monde
## Une grotte derrière un passage à casser (voir Passages) : sa propre carte, où l'on entre par une bouche dans la colline.
## Un vestibule, une épreuve (voir epreuve.gd), puis la salle du trésor et une arche pour ressortir.
## La partie continue : même héros, et la grotte reste comme on l'a laissée.

const ZONE := "grotte/"
const ENTREE := Vector2(0, 9)  ## L'arche par où l'on est venu. On avance vers le nord (z négatif).
enum E { ESCALADE, VAGUES, COURSE }
## Une par passage, dans l'ordre de Passages.LIEUX. `seuil` : où commence la salle du trésor (repère de Tresors).
const FICHES := [
	{"epreuve": E.ESCALADE, "regle": "De pot en champignon, jusqu'en haut. Le potager de pépé pousse à l'envers.",
		"sol": Color(0.9, 0.68, 0.5), "mur": Color(0.78, 0.52, 0.46), "voute": Color(0.5, 0.34, 0.46), "brume": Color(0.34, 0.2, 0.3), "soleil": Color(1.0, 0.9, 0.74)},
	{"epreuve": E.VAGUES, "regle": "Les jouets de NORMA gardent la réserve. Trois vagues, et le chaton est libre.",
		"sol": Color(0.96, 0.76, 0.6), "mur": Color(0.72, 0.55, 0.86), "voute": Color(0.42, 0.34, 0.68), "brume": Color(0.28, 0.2, 0.45), "soleil": Color(1.0, 0.92, 0.84)},
	{"epreuve": E.COURSE, "regle": "Descends la rivière en planche et bats le canard.",
		"sol": Color(0.66, 0.74, 0.84), "mur": Color(0.44, 0.56, 0.74), "voute": Color(0.28, 0.36, 0.58), "brume": Color(0.13, 0.24, 0.42), "soleil": Color(0.88, 0.97, 1.0)},
	{"epreuve": E.ESCALADE, "regle": "Les dalles vont et viennent par couleur. Compte, puis saute.",
		"sol": Color(0.56, 0.5, 0.8), "mur": Color(0.42, 0.38, 0.7), "voute": Color(0.26, 0.24, 0.5), "brume": Color(0.15, 0.12, 0.34), "soleil": Color(0.95, 0.9, 1.0)},
	{"epreuve": E.VAGUES, "regle": "NORMA défend son hangar. Quatre vagues, et de gros engins.",
		"sol": Color(0.62, 0.64, 0.74), "mur": Color(0.46, 0.5, 0.66), "voute": Color(0.28, 0.3, 0.46), "brume": Color(0.16, 0.17, 0.3), "soleil": Color(1.0, 0.94, 0.86)},
]

var rang := 0
var fiche: Dictionary
var lieu: Dictionary  ## Celle de Passages.LIEUX.
var caverne: Caverne
var epreuve: Epreuve
var fait := false  ## L'épreuve est réussie.
var pris := false
var chat: Chaton
var _salle := Node3D.new()  ## Le repère de Tresors.
var _tresor := {}
var _planche_a_lui := false
var _t := 0.0
var _noir := ColorRect.new()


static func zone_de(k: int) -> String:
	return ZONE + str(k)


## Le rang de cette grotte, ou -1 si la zone n'en est pas une.
static func rang_de(id: String) -> int:
	if not id.begins_with(ZONE):
		return -1
	var k := id.trim_prefix(ZONE).to_int()
	return k if k < Passages.LIEUX.size() else -1


func _init(k := 0) -> void:
	rang = k
	fiche = FICHES[k]
	lieu = Passages.LIEUX[k]
	zone = zone_de(k)
	_rng.seed = 400 + k
	_magasin_dit = true
	match int(fiche.epreuve):
		E.ESCALADE: epreuve = Escalade.new()
		E.VAGUES: epreuve = Vagues.new()
		E.COURSE: epreuve = Glisse.new()
	epreuve.g = self
	epreuve.prepare()
	caverne = Caverne.new(epreuve.plan(), {"sol": fiche.sol, "mur": fiche.mur, "voute": fiche.voute}, epreuve.maille(), 9 + k)
	sol.free()
	sol = SolGrotte.new(caverne)
	eau.free()
	eau = EauGrotte.new(caverne)


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, barrages, camps, sol, voisinage] + herbes:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _terrain() -> void:
	plan = Carte.new()
	plan.zone = zone
	eau.monde = self
	sol.monde = self
	ambiance.background_mode = Environment.BG_COLOR
	ambiance.background_color = fiche.brume
	ambiance.fog_light_color = fiche.brume
	ambiance.fog_depth_begin = 32.0
	ambiance.fog_depth_end = 150.0
	ambiance.fog_density = 0.85
	ambiance.fog_sky_affect = 1.0
	_soleil.light_color = fiche.soleil
	add_child(caverne)


func _construit() -> void:
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	livraisons.monde = self
	voisinage.monde = self
	add_child(voisinage)
	add_child(eau)
	_fixe = true
	pose_portail({"vers": "monde", "x": ENTREE.x, "z": ENTREE.y, "rot": PI})
	var s := epreuve.tresor()
	_salle.transform = Transform3D(Basis(Vector3.UP, s.w), Vector3(s.x, s.y, s.z))
	add_child(_salle)
	Tresors.decore(_salle, rang, _rng)
	_tresor = Tresors.pose(_salle, rang, 9.0)
	var bout := _salle.to_global(Tresors.ICI + Vector3(0, 0, -5.6))
	pose_portail({"vers": "monde", "x": bout.x, "z": bout.z, "rot": s.w})
	if rang == 1:
		chat = Chaton.cree(Chaton.Robe.NEIGE)
		chat.regarde = heros
		chat.scale = Vector3.ONE * 1.5
		chat.position = Vector3(2.6, 0.05, -18.5)
		chat.rotation.y = PI
		_salle.add_child(chat)
		chats_total = 1
	add_child(epreuve)
	epreuve.monte()
	epreuve.reussie.connect(_sur_reussite)
	_lanternes()
	var couche := CanvasLayer.new()
	couche.layer = 5
	_noir.color = Color(fiche.brume).darkened(0.5)
	_noir.modulate.a = 0.0
	_noir.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_noir.set_anchors_preset(Control.PRESET_FULL_RECT)
	couche.add_child(_noir)
	add_child(couche)


## Des pierres qui pendent, et de quoi y voir clair le long des parois.
func _lanternes() -> void:
	var f := Formes.new()
	var libre := func(p: Vector2) -> bool: return epreuve.libre(p)
	for p: Array in caverne.places(epreuve.combien() * 2, 2.0, 7.0):
		var q: Vector3 = p[0]
		var y := caverne.voute(q.x, q.z)
		var long := _rng.randf_range(1.2, 3.4)
		if y - long < q.y + 6.0:
			continue
		f.cylindre(0.75 * _rng.randf_range(0.7, 1.2), 0.04, long, Vector3(q.x, y - long * 0.5 + 0.5, q.z), (fiche.voute as Color).lightened(0.16), Vector3(PI, 0, 0), 6)
	for p: Array in caverne.places(epreuve.combien(), 0.7, 1.9, libre):
		var q: Vector3 = p[0]
		Abords.cristal(f, q, 0.4, _rng.randf_range(1.2, 2.3), (lieu.teinte as Color).lerp(Color.WHITE, _rng.randf() * 0.4), Vector3(_rng.randf_range(-0.3, 0.3), 0, _rng.randf_range(-0.3, 0.3)))
		Abords.cristal(f, q + Vector3(0.5, 0, 0.2), 0.26, _rng.randf_range(0.7, 1.3), lieu.teinte, Vector3(0.3, 0, -0.4))
	add_child(f.noeud())


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return caverne.sol(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return caverne.sol(x, z)


func sol_sous(p: Vector3) -> float:
	var q := PhysicsRayQueryParameters3D.create(p + Vector3.UP * 0.9, p + Vector3.DOWN * 40.0, 1 | Structure.COUCHE)
	var r := get_world_3d().direct_space_state.intersect_ray(q)
	return caverne.sol(p.x, p.z) if r.is_empty() else r.position.y


func jouable(p: Vector3) -> Vector3:
	var q := caverne.dedans(p.x, p.z, 0.6)
	return Vector3(q.x, p.y, q.y)


## La roche l'arrête toute seule : ceci ne sert que s'il passait au travers.
func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p) if caverne.ecart(p.x, p.z) > 1.5 else p


func borne_vol(avant: Vector3, p: Vector3) -> Vector3:
	return borne(avant, p)


## De la roche : elle ne se creuse pas.
func arrache_sol(pos: Vector3, rayon: float, _profondeur: float, dir: Vector3) -> void:
	destruction.plaques(pos, rayon, dir)


func places_reprises() -> Array:
	return []


func herbe_ici(_x: float, _z: float) -> Variant:
	return Color.TRANSPARENT


func refus_ici(_x: float, _z: float, _demi := 0.0) -> String:
	return "Une grotte ne se retouche pas"


func _installe_habitants() -> void:
	pass


# --- Partie ---------------------------------------------------------------------

func commence(niveau_depart := 1) -> void:
	heros.position = Vector3(0, hauteur(0, 2) + 0.1, 2)
	super(niveau_depart)
	_regle_heros()


func debarque(d: Dictionary, de: String) -> void:
	super(d, de)
	_regle_heros()


func reprend(d: Dictionary) -> void:
	super(d)
	_regle_heros()


func _regle_heros() -> void:
	_planche_a_lui = not heros.planche.verrouillee
	heros.envol.ferme = true
	epreuve.regle_heros()


func accueille() -> void:
	defi_annonce.emit(String(lieu.nom).to_upper(), "Rien n'a bougé ici." if pris else fiche.regle)


func _sur_reussite() -> void:
	if fait:
		return
	fait = true
	gagne_xp(lieu.xp)
	Jeu.son("niveau", 0.0, 1.1)
	_maj_objectif()
	sauvegarde.demande()
	if chat:
		chat.pose = Chaton.Pose.JOIE
		message.emit("Le chaton est libre ! Il file vers la sortie.")
		_sort_le_chat()


## En quelques bonds jusqu'à l'arche du fond.
func _sort_le_chat() -> void:
	var tw := chat.create_tween()
	tw.tween_interval(1.2)
	var a := chat.position
	var b := _salle.to_local(portails[1].global_position)
	tw.tween_callback(func() -> void:
		chat.regarde = null
		chat.rotation.y = atan2(a.x - b.x, a.z - b.z))
	for k in 6:
		var de := a.lerp(b, k / 6.0)
		var vers := a.lerp(b, (k + 1) / 6.0)
		tw.tween_method(func(t: float) -> void: chat.position = de.lerp(vers, t) + Vector3.UP * (0.05 + 1.1 * sin(t * PI)), 0.0, 1.0, 0.32)
	tw.tween_callback(func() -> void: chat.visible = false)


func _prend() -> void:
	pris = true
	sauvegarde.demande()
	heros.carrure.points += int(lieu.muscle)
	heros.competences.points += int(lieu.savoir)
	heros.vie = Heros.VIE_MAX
	var ici := _salle.to_global(Tresors.ICI)
	butin.lache(Butin.Q.PIECE, ici, lieu.pieces)
	message.emit(lieu.don)
	destruction.texte(ici + Vector3.UP * 4.0, "MIAM !" if lieu.muscle else "OH !", lieu.teinte, 2.0)
	Jeu.son("pret", 2.0, 0.8)
	Jeu.vibre(80)
	var n: Node3D = _tresor.tresor
	var tw := n.create_tween().set_parallel()
	tw.tween_property(n, "position:y", n.position.y + 2.5, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_property(n, "scale", Vector3.ONE * 0.01, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_property(_tresor.phare, "scale", Vector3(0.01, 1.0, 0.01), 0.6).set_trans(Tween.TRANS_QUAD)
	tw.chain().tween_callback(_range_tresor)
	_maj_objectif()


func _range_tresor() -> void:
	for c: String in _tresor:
		_tresor[c].queue_free()
	_tresor = {}


func _physics_process(dt: float) -> void:
	_t += dt
	if pris or _tresor.is_empty():
		return
	_tresor.tresor.rotation.y = _t * 1.1
	_tresor.tresor.position.y = 2.1 + 0.2 * sin(_t * 2.0)
	if en_jeu and fait and not heros.fige and heros.position.distance_to(_salle.to_global(Tresors.ICI)) < 3.4:
		_prend()


## Il a raté : un clin d'œil noir, et il est remis là. `p` : ses pieds.
func ramene(p: Vector3, cap: float) -> void:
	var tw := _noir.create_tween()
	tw.tween_property(_noir, "modulate:a", 1.0, 0.16)
	tw.tween_callback(func() -> void:
		if heros.planche.active:
			heros.planche.descend()
		heros.nage.arrete()
		heros.grimpe.lache()
		heros._ecrase = false
		heros._plongeon = false
		heros._pouvoir = -1
		heros.position = p + Vector3.UP * 0.15
		heros.velocity = Vector3.ZERO
		heros.repit = 1.5
		heros._cap = cap
		camera.lacet = cap
		camera.tangage = -0.3
		camera._cible = p + Vector3.UP * 1.9)
	tw.tween_interval(0.12)
	tw.tween_property(_noir, "modulate:a", 0.0, 0.25)


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = null
	var t := epreuve.objectif()
	if fait:
		t = "Ressors par l'arche" if pris else "Prends ce qui brille au fond"
	else:
		cible = epreuve.repere()
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


func hauteur_cible() -> float:
	return 3.2


func grande_quete() -> Dictionary:
	return {"nom": lieu.nom, "resume": fiche.regle, "etapes": [[epreuve.nom(), fait], ["Prendre ce qui brille au fond", pris]]}


# --- Sauvegarde -----------------------------------------------------------------

func sauvable() -> bool:
	return not epreuve.en_cours()


func sauve() -> Dictionary:
	var v := heros.planche.verrouillee
	heros.planche.verrouillee = not _planche_a_lui
	var d := super()
	heros.planche.verrouillee = v
	d.grotte = {"fait": fait, "pris": pris}
	return d


func charge(d: Dictionary) -> void:
	super(d)
	var s: Dictionary = d.get("grotte", {})
	fait = s.get("fait", false)
	pris = s.get("pris", false)
	if fait:
		epreuve.deja_faite()
		if chat:
			chat.visible = false
	if pris:
		_range_tresor()


## Le sol, pour ceux qui l'interrogent sans passer par le monde. Il n'est jamais dessiné : c'est la caverne qu'on voit.
class SolGrotte extends Sol:
	var c: Caverne

	func _init(caverne: Caverne) -> void:  # Pas de super() : pas de relief à calculer.
		c = caverne

	func hauteur(x: float, z: float) -> float:
		return c.sol(x, z)

	func hauteur_neuve(x: float, z: float) -> float:
		return c.sol(x, z)

	func trou(_x: float, _z: float) -> float:
		return 0.0

	func _surface(_x: float, _z: float) -> Color:
		return c.teintes.sol

	func sauve() -> Variant:
		return null


## Les rivières et les mares souterraines : leur niveau vient du plan de la caverne.
class EauGrotte extends Eau:
	var c: Caverne

	func _init(caverne: Caverne) -> void:
		c = caverne

	func surface(x: float, z: float) -> float:
		var y := c.eau(x, z)
		return y if y > c.sol(x, z) + 0.02 else SEC
