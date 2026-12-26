extends Node
## « logique » : casse tout dans chaque style. « captures » : refait les images de docs/.
## « rideau » : une image au milieu du changement de style.

var zone: Zone
var interface: Interface
var mode := ""


func _ready() -> void:
	if mode == "rideau":
		interface.choisit(4)
		await _attend(24)
		await _photo("rideau")
		get_tree().quit()
	elif mode == "captures":
		await _captures()
	else:
		await _logique()


func _attend(n: int) -> void:
	for i in n:
		await get_tree().process_frame


func _verifie(ok: bool, quoi: String) -> void:
	print(("ok   " if ok else "RATÉ ") + quoi)
	if not ok:
		get_tree().quit(1)


func _logique() -> void:
	var args := OS.get_cmdline_user_args()
	for s in 5:
		if args.size() > 1 and str(s) != args[1]:
			continue
		zone.change(s)
		zone.heros.position = Vector3(0.5, 0, 13)
		await _attend(20)
		var nom: String = Styles.NOMS[s]
		_verifie(zone.batiments.size() == 2 and zone._choses.size() == 17, nom + " : zone construite")
		zone.heros.cap = 0.0
		zone.heros.entree = Vector2(0, -1)
		zone.camera.lacet = 0.0
		var z0 := zone.heros.position.z
		await _attend(60)
		zone.heros.entree = Vector2.ZERO
		_verifie(zone.heros.position.z < z0 - 4.0, nom + " : le héros court")
		for b in zone.batiments:
			var coups := 0
			while b.restants > 0 and coups < 60:
				zone.heros.position = b.position + Vector3([-3.5, 0, 3.5][coups % 3], 0, 5.2 if coups % 2 == 0 else -5.2)
				zone.heros.cap = 0.0 if coups % 2 == 0 else PI
				zone.heros._frappe = -1.0
				zone.heros.tape()
				await _attend(26)
				coups += 1
				if b.detruit:
					break
			_verifie(b.detruit, "%s : bâtiment abattu en %d coups, %d débris" % [nom, coups, zone.debris.actifs])
		zone.reconstruit()
		await _attend(5)
		_verifie(zone.batiments[0].restants == zone.batiments[0].total, nom + " : reconstruit")
	await interface.choisit(2)
	_verifie(zone.style == 2, "le changement de style passe par le rideau")
	print("FIN")
	get_tree().quit()


func _photo(nom: String) -> void:
	# Le dessin est coupé entre deux photos (très lent sans carte graphique) : demande --fixed-fps.
	RenderingServer.render_loop_enabled = true
	await _attend(4)
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png("res://docs/%s.png" % nom)
	RenderingServer.render_loop_enabled = false


func _captures() -> void:
	RenderingServer.render_loop_enabled = false
	var cles := ["actuel", "aube", "bd", "jouets", "voxel"]
	var args := OS.get_cmdline_user_args()
	for s in 5:
		if args.size() > 1 and not cles[s] in args[1].split(","):
			continue
		zone.change(s)
		interface._affiche(s)
		zone.heros.position = Vector3(0.5, 0, 11)
		zone.heros.cap = 0.0
		zone.camera.lacet = 0.0
		zone.camera.tangage = -0.13
		await _attend(60)
		await _photo(cles[s])
		zone.heros.cap = PI - 0.45
		zone.heros.position = Vector3(-2.5, 0, 3.5)
		zone.camera.lacet = 0.35
		zone.camera.tangage = -0.08
		zone.camera._recul = 3.0
		zone.camera.set_process(false)
		zone.camera.position = Vector3(-1.0, 1.7, 7.4)
		zone.camera.look_at(Vector3(-2.3, 1.45, 3.5))
		await _attend(30)
		await _photo(cles[s] + "-heros")
		zone.camera.set_process(true)
		zone.camera.lacet = -0.25
		zone.camera.tangage = -0.16
		var b := zone.batiments[1]
		zone.heros.position = b.position + Vector3(-1.5, 0, 5.4)
		zone.heros.cap = 0.0
		await _attend(20)
		for q: Vector3 in [Vector3(-2, 1.5, -2), Vector3(2, 1.5, -2), Vector3(2, 1.5, 0.5), Vector3(-2, 1.5, 0.5), Vector3(0, 1.5, 2)]:
			zone.frappe(b.position + q, 2.3, 18.0, Vector3(0, 0, -6))
		zone.heros.tape()
		await _attend(24)
		zone.heros.position = b.position + Vector3(-4.0, 0, 11.0)
		await _attend(26)
		await _photo(cles[s] + "-casse")
	print("FIN")
	get_tree().quit()
