extends Node
## Enchaîne menu, partie et fin. Tout le décor est construit par le code.

var monde: Monde
var interface: Interface


func _ready() -> void:
	get_tree().auto_accept_quit = true
	_nouveau_monde()
	interface = Interface.new()
	interface.monde = monde
	add_child(interface)
	interface.jouer.connect(_jouer)
	interface.rencontre.connect(func() -> void: monde.commence_rencontre())
	interface.recommencer.connect(_recommencer)
	interface.branche(monde)
	interface.montre_menu()
	var args := OS.get_cmdline_user_args()
	if args.size() > 0 and ResourceLoader.exists("res://tests/essai.gd"):
		var e: Node = load("res://tests/essai.gd").new()
		e.set("principal", self)
		e.set("mode", args[0])
		add_child(e)


func _nouveau_monde() -> void:
	monde = Monde.new()
	add_child(monde)
	move_child(monde, 0)


func _jouer(niveau: int) -> void:
	monde.commence(niveau)


func _recommencer() -> void:
	get_tree().paused = false
	monde.queue_free()
	await monde.tree_exited
	_nouveau_monde()
	interface.branche(monde)
	interface.montre_menu()


func _notification(quoi: int) -> void:
	if quoi == NOTIFICATION_APPLICATION_PAUSED or quoi == NOTIFICATION_WM_GO_BACK_REQUEST:
		if interface and monde and monde.en_jeu and not monde.heros.fige:
			interface.pause()


func _exit_tree() -> void:
	Batiment.libere_boite()
