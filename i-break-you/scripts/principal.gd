extends Node
## Enchaîne menu, partie et fin. Tout le décor est construit par le code.

var monde: Monde
var interface: Interface
var banc: Banc
var _partie_laissee := {}  ## La partie qu'il a quittée au stand pour aller faire un défi, ou sous l'arche de la course-poursuite.
var _par_l_arche := false
var depart := "monde"  ## La région où commence la prochaine partie. Les essais de la ville partent de Normopole.
var _echappe := false  ## Il est allé au bout de la course-poursuite.


func _ready() -> void:
	get_tree().auto_accept_quit = true
	var args := OS.get_cmdline_user_args()
	var essai := args.size() > 0 and args[0] != "ouvre-editeur" and ResourceLoader.exists("res://tests/essai.gd")
	Carte.permise = not essai
	if essai and "monde-officiel" in args:  # Rejoue un essai sur la carte livrée avec le jeu.
		Carte.imposee = Carte.ouvre(Carte.LIVREE)
		assert(Carte.imposee != null)
	if OS.has_feature("editeur") or "ouvre-editeur" in args:
		add_child(Editeur.new())
		return
	if essai and args[0] == "relief":  # Recalcule le relief de la première région (voir relief.gd).
		Relief.enregistre()
		Relief.image().save_png("/tmp/relief.png")
		get_tree().quit()
		return
	if essai:
		depart = load("res://tests/essai.gd").depart(args[0])
	_nouveau_monde()
	_branche_interface()
	interface.montre_menu()
	if essai:
		var e: Node = load("res://tests/essai.gd").new()
		e.set("principal", self)
		e.set("mode", args[0])
		add_child(e)


## Un portail : le monde d'après se construit derrière un écran de chargement, avec le même héros.
func _voyage(vers: String) -> void:
	var de := monde.zone
	if vers == Mondes.POURSUITE:  # Elle prête sa force et sa planche : la partie attend devant l'arche.
		_partie_laissee = monde.sauve()
		monde.heros.fige = true
		_par_l_arche = true
		_a_la_poursuite(false)
		return
	monde.heros.fige = true
	interface.passe_portail(Mondes.nom(vers), func() -> void:
		var d := monde.sauve()
		_change_monde(Mondes.cree(vers))
		monde.debarque(d, de)
		interface.en_partie()
		monde.accueille())


func _branche_interface() -> void:
	interface = Interface.new()
	interface.monde = monde
	add_child(interface)
	interface.jouer.connect(_jouer)
	interface.rencontre.connect(func() -> void: monde.commence_rencontre())
	interface.glisser.connect(func() -> void: monde.commence_planche())
	interface.bataille.connect(func() -> void: monde.commence_armee())
	interface.visiter.connect(_visite)
	interface.mission.connect(func() -> void: monde.commence_mission())
	interface.chutt.connect(func() -> void:
		_change_monde(VillageChutt.new())
		monde.commence(VillageChutt.NIVEAU))
	interface.histoire.connect(func() -> void:
		_change_monde(Debut.new())
		monde.commence())
	interface.hameau.connect(_au_hameau)
	interface.rejouer.connect(_rejoue)
	interface.recommencer.connect(_recommencer)
	interface.reprendre.connect(_reprends)
	interface.mesurer.connect(_mesurer)
	interface.carte_changee.connect(_recommencer)
	interface.defier.connect(_au_defi)
	interface.quitter_defi.connect(_sort_du_defi)
	interface.fuir.connect(_a_la_poursuite)
	interface.voyage.connect(_voyage)
	interface.branche(monde)


## L'éditeur essaie sa carte : une vraie partie, à l'endroit regardé, tous barrages ouverts.
func essaie(ici: Vector2, cap: float, niveau: int, zone := "monde") -> void:
	Barrages.leves = true
	Sauvegarde.sur_disque = false
	monde = Mondes.cree(zone)
	add_child(monde)
	move_child(monde, 0)
	_branche_interface()
	monde.heros.position = Vector3(ici.x, monde.hauteur(ici.x, ici.y) + 0.3, ici.y)
	interface.en_partie()
	interface.leve_voile()
	monde.commence(niveau)
	if monde is TerrainDefi:  # Un défi a son départ, sa force et ses règles.
		return
	if zone != "monde":  # Certaines cartes ont leur propre départ.
		monde.heros.position = Vector3(ici.x, monde.hauteur(ici.x, ici.y) + 0.3, ici.y)
	monde.heros.tourne_vers(Vector3(-sin(cap), 0, -cos(cap)))
	monde.camera.lacet = cap


func arrete_essai() -> void:
	get_tree().paused = false
	interface.queue_free()
	monde.queue_free()
	interface = null
	monde = null


func _nouveau_monde() -> void:
	monde = Mondes.cree(depart)
	add_child(monde)
	move_child(monde, 0)


## La ville grise et Chutt ont leur propre monde : on range l'autre d'abord.
func _change_monde(m: Monde) -> void:
	var avant := monde
	remove_child(avant)
	avant.queue_free()
	monde = m
	add_child(monde)
	move_child(monde, 0)
	interface.branche(monde)


## La fin de la route : le hameau, avec sa mission, dans le monde ordinaire.
func _au_hameau() -> void:
	var sous := monde.pieces
	_change_monde(Monde.new())
	monde.histoire = true
	monde.pieces = sous
	monde.commence_mission()


static func _monde_pour(d: Dictionary) -> Monde:
	if d.has("debut"):
		return Debut.new()
	if d.has("zone") and Mondes.visitable(d.zone):
		return Mondes.cree(d.zone)
	var partie: int = d.partie
	return VillageChutt.new() if partie == -4 else (VilleGrise.new() if partie <= -35 else Monde.new())


## Un monde neuf, où l'on remet la partie telle qu'elle était à la sauvegarde. C'est ce que coûte une panne, et aussi « Continuer ».
func _reprends(d: Dictionary) -> void:
	get_tree().paused = false
	if d.has("zone") and not Mondes.visitable(d.zone) and d.get("ailleurs", {}).has("monde"):
		var chez_lui: Dictionary = d.ailleurs.monde.duplicate()  # Sa zone n'existe plus : on le remet dans la grande carte.
		for k: String in Monde.JOUEUR:
			chez_lui[k] = d[k]
		d = chez_lui
	_change_monde(_monde_pour(d))
	monde.reprend(d)
	interface.en_partie()


## Un défi : son monde à lui, construit derrière un écran de chargement. La partie laissée au stand attend.
func _au_defi(k: int, vite: bool) -> void:
	if monde.guichet and monde.guichet.proche():
		monde.sauvegarde.prend()
		_partie_laissee = monde.sauvegarde.lis()
	var d: Dictionary = Defis.LISTE[k]
	Chargement.passe(interface, d.nom.to_upper(), d.conseil, func(c: Chargement) -> void:
		interface._ferme_popup(false)
		get_tree().paused = false
		var t: TerrainDefi = TerrainDefi.new(k)
		_change_monde(t)
		t.progresse.connect(func(p: float) -> void: c.avance(0.15 + 0.85 * p))
		await t.peuple()
		interface.en_partie()
		t.commence(0, vite), d.teinte)


## La course-poursuite, sur son parcours à elle.
func _a_la_poursuite(vite: bool) -> void:
	Chargement.passe(interface, "COURSE-POURSUITE", "Ne te retourne pas. De toute façon, on le fera pour toi.", func(c: Chargement) -> void:
		interface._ferme_popup(false)
		get_tree().paused = false
		var t := TerrainPoursuite.new()
		_change_monde(t)
		t.progresse.connect(func(p: float) -> void: c.avance(0.1 + 0.9 * p))
		t.termine.connect(func(_b: Dictionary) -> void: _echappe = true)
		await t.peuple()
		interface.en_partie()
		t.commence(0, vite), Color(0.62, 0.62, 0.95))


## Retour à la partie laissée, devant le stand, ou au menu si on en venait.
func _sort_du_defi() -> void:
	for n in get_children():
		if n is Editeur:
			n.revient()
			return
	var d := _partie_laissee
	var arche := _par_l_arche
	var echappe := _echappe
	_partie_laissee = {}
	_par_l_arche = false
	_echappe = false
	var au_menu := d.is_empty()
	Chargement.passe(interface, ("RETOUR À LA PLAINE" if arche else "RETOUR AU HAMEAU") if not au_menu else "I BREAK YOU", "Rien n'a bougé. C'est louche." if not au_menu else "Il ne sait que casser. Il va sauver le monde.", func(c: Chargement) -> void:
		interface._ferme_popup(false)
		get_tree().paused = false
		c.avance(0.4)
		await get_tree().process_frame
		_change_monde(Monde.new())
		if au_menu:
			interface.montre_menu()
		elif arche:
			monde.revient_du_defi(d, monde.portail_vers(Mondes.POURSUITE))
			interface.en_partie()
			if echappe:
				monde.poursuite_faite = true
				monde.sauvegarde.demande()
		else:
			monde.revient_du_defi(d)
			interface.en_partie()
			monde.guichet.paie())


func _visite(niveau: int) -> void:
	_change_monde(VilleGrise.new())
	monde.commence(niveau)


## Les costauds commencent dans la dernière région : ici, il n'y a plus rien à leur mesure.
func _jouer(niveau: int) -> void:
	var ou := Mondes.NORMOPOLE if niveau >= Monde.DEPART_VILLE else "monde"
	if monde.zone != ou:
		_change_monde(Mondes.cree(ou))
	monde.commence(niveau)


func _mesurer() -> void:
	if monde.zone != Mondes.NORMOPOLE:  # Le carrefour de la ville : le pire à dessiner, et de quoi comparer avec les mesures d'avant.
		_change_monde(Mondes.cree(Mondes.NORMOPOLE))
	banc = Banc.new()
	banc.monde = monde
	banc.interface = interface
	banc.termine.connect(interface.montre_mesures)
	banc.interrompu.connect(interface.mesure_interrompue)
	add_child(banc)
	move_child(banc, interface.get_index())


func _recommencer(menu := true) -> void:
	if banc:
		banc.queue_free()
		banc = null
	get_tree().paused = false
	monde.queue_free()
	await monde.tree_exited
	_nouveau_monde()
	interface.branche(monde)
	if menu:
		interface.montre_menu()


func _rejoue(quoi: int) -> void:
	await _recommencer(false)
	interface.demarre(quoi)


func _notification(quoi: int) -> void:
	if quoi == NOTIFICATION_APPLICATION_PAUSED or quoi == NOTIFICATION_WM_GO_BACK_REQUEST:
		if banc:
			banc.interromps()
			return
		if interface and monde and monde.en_jeu and not monde.heros.fige:
			interface.pause()
			interface.garde()


func _exit_tree() -> void:
	Batiment.libere_boite()
