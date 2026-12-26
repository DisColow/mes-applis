extends Node3D
## Chargement des cinq styles, puis essai libre.

var zone: Zone
var interface: Interface
var pret := false


func _ready() -> void:
	add_child(Jeu.new())
	zone = Zone.new()
	add_child(zone)
	interface = Interface.new()
	interface.zone = zone
	add_child(interface)
	for s in Styles.NOMS.size():
		interface.avance(s)
		await get_tree().process_frame
		await get_tree().process_frame
		var t := Time.get_ticks_msec()
		zone.prepare(s)
		print("%s préparé en %d ms" % [Styles.NOMS[s], Time.get_ticks_msec() - t])
	zone.change(Styles.AUBE)
	interface.fini(Styles.AUBE)
	pret = true
	var args := OS.get_cmdline_user_args()
	if args.size() > 0 and ResourceLoader.exists("res://tests/essai.gd"):
		var e: Node = load("res://tests/essai.gd").new()
		e.set("zone", zone)
		e.set("interface", interface)
		e.set("mode", args[0])
		add_child(e)


func _exit_tree() -> void:
	Batiment.libere_boite()
