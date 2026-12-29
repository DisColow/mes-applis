extends Node
## Enchaîne menu, partie et fin. Tout le décor est construit par le code.

var monde: Monde
var interface: Interface
var banc: Banc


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
	_nouveau_monde()
	_branche_interface()
	interface.montre_menu()
	if essai:
		var e: Node = load("res://tests/essai.gd").new()
		e.set("principal", self)
		e.set("mode", args[0])
		add_child(e)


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
	interface.branche(monde)


## L'éditeur essaie sa carte : une vraie partie, à l'endroit regardé, tous barrages ouverts.
func essaie(ici: Vector2, cap: float, niveau: int) -> void:
	Barrages.leves = true
	Sauvegarde.sur_disque = false
	_nouveau_monde()
	_branche_interface()
	monde.heros.position = Vector3(ici.x, monde.hauteur(ici.x, ici.y) + 0.3, ici.y)
	interface.en_partie()
	monde.commence(niveau)
	monde.heros.tourne_vers(Vector3(-sin(cap), 0, -cos(cap)))
	monde.camera.lacet = cap


func arrete_essai() -> void:
	get_tree().paused = false
	interface.queue_free()
	monde.queue_free()
	interface = null
	monde = null


func _nouveau_monde() -> void:
	monde = Monde.new()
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
	var partie: int = d.partie
	return VillageChutt.new() if partie == -4 else (VilleGrise.new() if partie <= -35 else Monde.new())


## Un monde neuf, où l'on remet la partie telle qu'elle était à la sauvegarde. C'est ce que coûte une panne, et aussi « Continuer ».
func _reprends(d: Dictionary) -> void:
	get_tree().paused = false
	_change_monde(_monde_pour(d))
	monde.reprend(d)
	interface.en_partie()


func _visite(niveau: int) -> void:
	_change_monde(VilleGrise.new())
	monde.commence(niveau)


func _jouer(niveau: int) -> void:
	monde.commence(niveau)


func _mesurer() -> void:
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
