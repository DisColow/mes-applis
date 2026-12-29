class_name Guichet
extends StaticBody3D
## Le stand CASSE-TOUT, à l'entrée du hameau : on y lance les défis (voir Defis), et on y touche les primes de ses médailles.

const PLACE := Vector3(-10.5, 0, 1.5)
const CAP := -PI / 2
const PORTEE := 5.0

var monde: Monde


func _ready() -> void:
	collision_layer = 1
	collision_mask = 0
	var rouge := Color(0.95, 0.35, 0.32)
	var creme := Color(1.0, 0.96, 0.87)
	var bois := Color(0.72, 0.46, 0.26)
	var f := Formes.new()
	for k in 8:  # Le comptoir rayé.
		f.boite(Vector3(0.6, 1.1, 0.7), Vector3(-2.1 + k * 0.6, 0.55, -0.9), rouge if k % 2 else creme)
	f.boite(Vector3(5.1, 0.14, 1.0), Vector3(0, 1.16, -0.95), bois.lightened(0.2))
	f.boite(Vector3(4.8, 3.4, 0.16), Vector3(0, 1.7, 1.2), Color(0.36, 0.3, 0.62))
	for x: float in [-2.35, 2.35]:
		f.cylindre(0.12, 0.12, 3.7, Vector3(x, 1.85, -1.2), bois, Vector3.ZERO, 7)
		f.cylindre(0.12, 0.12, 3.7, Vector3(x, 1.85, 1.1), bois, Vector3.ZERO, 7)
	for k in 8:  # Le chapiteau.
		var c := rouge if k % 2 else creme
		var x0 := -2.6 + k * 0.65
		f.triangle(Vector3(x0, 3.7, -1.6), Vector3(0, 5.2, 0), Vector3(x0 + 0.65, 3.7, -1.6), c)
		f.triangle(Vector3(x0 + 0.65, 3.7, 1.4), Vector3(0, 5.2, 0), Vector3(x0, 3.7, 1.4), c)
		f.boule(Vector3(0.32, 0.26, 0.07), Vector3(x0 + 0.32, 3.62, -1.6), c, 9, 4)
	for k in 4:
		var c := rouge if k % 2 else creme
		var z0 := -1.6 + k * 0.75
		f.triangle(Vector3(-2.6, 3.7, z0 + 0.75), Vector3(0, 5.2, 0), Vector3(-2.6, 3.7, z0), c)
		f.triangle(Vector3(2.6, 3.7, z0), Vector3(0, 5.2, 0), Vector3(2.6, 3.7, z0 + 0.75), c)
	f.boule(Vector3.ONE * 0.28, Vector3(0, 5.3, 0), Color(1.0, 0.8, 0.25), 9, 6)
	for k in 6:  # La pyramide de boîtes, déjà à moitié tombée.
		var p: Vector3 = [Vector3(-1.5, 1.42, -0.9), Vector3(-1.1, 1.42, -0.9), Vector3(-0.7, 1.42, -0.9), Vector3(-1.3, 1.82, -0.9), Vector3(-0.9, 1.82, -0.9), Vector3(-0.1, 1.36, -1.1)][k]
		f.cylindre(0.17, 0.17, 0.36, p, Color(0.6, 0.65, 0.78) if k % 2 else Color(0.98, 0.72, 0.25), Vector3(0, 0, PI / 2) if k == 5 else Vector3.ZERO, 9)
	for k in 3:  # Les médailles à gagner.
		f.cylindre(0.27, 0.27, 0.08, Vector3(0.75 + k * 0.62, 2.35, 1.08), Defis.TEINTES[k + 1], Vector3(PI / 2, 0, 0), 14)
		f.boite(Vector3(0.16, 0.42, 0.05), Vector3(0.75 + k * 0.62, 2.72, 1.09), rouge)
	f.boite(Vector3(4.2, 0.85, 0.12), Vector3(0, 3.25, -1.5), Color(0.24, 0.2, 0.4))
	add_child(f.noeud())
	var l := Label3D.new()
	l.text = "CASSE-TOUT"
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 96
	l.outline_size = 0
	l.pixel_size = 0.0088
	l.modulate = Color(1.0, 0.85, 0.3)
	l.position = Vector3(0, 3.25, -1.58)
	l.rotation.y = PI
	add_child(l)
	var forme := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(4.9, 3.4, 2.4)
	forme.shape = b
	forme.position = Vector3(0, 1.7, 0.1)
	add_child(forme)


func _process(dt: float) -> void:
	visible = monde.en_jeu  # Au menu, il serait derrière les boutons.
	# Si le sol s'en va, le stand descend avec.
	position.y = move_toward(position.y, monde.hauteur(position.x, position.z), dt * 12.0)


## Fermé pendant les missions, et partout où la partie ne peut pas être gardée le temps du défi.
func proche() -> bool:
	return monde.mission == null and monde.armee == null and monde.livraisons.active < 0 and monde.heros.position.distance_to(position) < PORTEE \
		and not monde.heros.envol.vole and monde.sauvegarde.possible() and Sauvegarde.case_de(monde.partie) != ""


func devant() -> Vector3:
	return position + basis * Vector3(0, 0, -3.4)


## Les médailles gagnées depuis la dernière fois, d'ici ou du menu. Chacune n'est payée qu'une fois par partie.
func paie() -> void:
	var d := Defis.du(monde.defis_payes)
	for k in Defis.LISTE.size():
		if Defis.medaille(k) > 0:
			monde.defis_payes[Defis.LISTE[k].id] = Defis.medaille(k)
	if d.pieces == 0:
		return
	monde.voisinage.recoit(d.pieces)
	monde.heros.carrure.points += d.muscle
	monde.destruction.texte(position + Vector3.UP * 4.0, "+%d pièces !" % d.pieces, Color(1, 0.85, 0.3), 2.0)
	Jeu.son("pret", 0.0, 1.2)
	monde.message.emit("Tes médailles : %d pièces%s !" % [d.pieces, "" if d.muscle == 0 else (", et %d point%s de muscle" % [d.muscle, "s" if d.muscle > 1 else ""])])
