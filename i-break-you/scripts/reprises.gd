class_name Reprises
extends Node3D
## Les points de reprise : des bornes de remontage. En passer une l'allume et sauvegarde la partie. Quand le ressort d'Ibrek
## est à plat, c'est là qu'on le remonte, avec le monde tel qu'il était à la dernière sauvegarde (voir sauvegarde.gd).

signal change(nom: String)

const PORTEE := 6.5
const REPIT := 2.5  ## Rien ne peut le blesser juste après le réveil.
const LOIN_MACHINE := 30.0  ## On ne le réveille pas sous les pattes du Tamanorme.
const PLACES := [
	[Vector2(6.8, -70.5), "l'entrée du vallon"], [Vector2(7.5, -254.0), "le col d'automne"], [Vector2(97.0, -47.5), "la Grande Plaine"], [Vector2(-71.0, -46.0), "le pied du mont Bobo"],
	[Vector2(259.0, -486.0), "Velours-sur-Sillon"], [Vector2(858.0, -596.0), "les lavandes"], [Vector2(660.0, -38.0), "la forêt des Chuchotis"],
]
const DOS := 1.55  ## Du socle au poteau.
const COTE := -1.1  ## Au réveil, le poteau est derrière lui mais sur le côté : juste derrière, il boucherait la vue.
const VIDE := 2.2  ## L'aiguille du cadran, puis quand la borne est allumée.
const A_BLOC := -2.2
const ETEINT := Color(0.72, 0.76, 0.9)
const ALLUME := Color(1.0, 0.82, 0.25)

var monde: Monde
var points: Array[Dictionary] = []  ## {pos, nom, noeud, passe, teinte, cle, aiguilles, main, pince, tige}
var actif := -1
var reveils := 0
var _ordre := 0


func _ready() -> void:
	for p: Array in monde.places_reprises():
		ajoute(monde.sol_pose(p[0]), p[1], false)


## Là où commence la partie, il y en a toujours une.
func depart(p: Vector3) -> void:
	ajoute(p, "le départ", true, false)


## Un point de plus, en cours de partie : un camp libéré, un étage atteint. allume : c'est le nouveau point de reprise.
func ajoute(p: Vector3, nom: String, allume := true, annonce := true) -> int:
	var n := Node3D.new()
	n.position = p + (Vector3(4.4, 0.0, -3.2) if nom == "le départ" else Vector3(2.0, 0.0, 0.0))  # Au départ, plus loin : la caméra est juste derrière lui.
	n.position.y = monde.sol_sous(n.position + Vector3.UP)
	if absf(n.position.y - p.y) > 2.0:  # Au bord du vide, elle reste avec lui.
		n.position = p
	n.rotation.y = -0.5
	var b := {"pos": p, "nom": nom, "noeud": n, "passe": 0}
	_monte(b)
	add_child(n)
	points.append(b)
	if allume:
		_allume(points.size() - 1, annonce)
	return points.size() - 1


## Une grosse boîte à remonter les automates : un socle où il se tient, un poteau dans son dos, un cadran, et une main
## qui vient tourner sa clé. Pépé en fabriquait déjà.
func _monte(b: Dictionary) -> void:
	var laiton := Color(1.0, 0.76, 0.3)
	var bleu := Color(0.16, 0.45, 0.58)
	var encre := Color(0.14, 0.11, 0.2)
	var f := Formes.new().lisse().cylindre(1.55, 1.42, 0.16, Vector3(0, 0.02, 0), encre, Vector3.ZERO, 20) \
		.cylindre(1.36, 1.3, 0.1, Vector3(0, 0.12, 0), laiton, Vector3.ZERO, 20).cylindre(1.05, 1.05, 0.06, Vector3(0, 0.16, 0), bleu, Vector3.ZERO, 20)
	f.lisse(false).boite(Vector3(0.95, 0.5, 0.75), Vector3(0, 0.25, DOS), bleu.darkened(0.15)).boite(Vector3(0.46, 3.3, 0.36), Vector3(0, 1.8, DOS), bleu)
	for y: float in [0.62, 1.7, 2.8]:
		f.boite(Vector3(0.58, 0.14, 0.48), Vector3(0, y, DOS), laiton)
	for k in 14:  # La crémaillère le long du poteau.
		f.boite(Vector3(0.2, 0.09, 0.1), Vector3(0, 0.85 + 0.14 * k, DOS - 0.2), laiton.darkened(0.12))
	f.lisse().cylindre(0.92, 0.92, 0.34, Vector3(0, 3.85, DOS), encre, Vector3(PI / 2, 0, 0), 22).cylindre(0.84, 0.84, 0.42, Vector3(0, 3.85, DOS), laiton, Vector3(PI / 2, 0, 0), 22)
	b.noeud.add_child(f.noeud())
	var teinte := StandardMaterial3D.new()
	teinte.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	teinte.albedo_color = ETEINT
	b.teinte = teinte
	var cadran := MeshInstance3D.new()
	cadran.mesh = Formes.new().lisse().cylindre(0.7, 0.7, 0.48, Vector3(0, 3.85, DOS), Color.WHITE, Vector3(PI / 2, 0, 0), 22).maillage(false)
	cadran.material_override = teinte
	b.noeud.add_child(cadran)
	var traits := Formes.new()
	for k in 7:  # Vide en bas à gauche, « à bloc » en bas à droite.
		var a := lerpf(-2.2, 2.2, k / 6.0)
		for s: float in [-1.0, 1.0]:
			traits.boite(Vector3(0.07, 0.16, 0.05), Vector3(sin(a) * 0.55, 3.85 + cos(a) * 0.55, DOS + 0.25 * s), encre, Vector3(0, 0, -a))
	b.noeud.add_child(traits.noeud(false))
	b.aiguilles = []
	for s: float in [-1.0, 1.0]:
		var a := Formes.new().boite(Vector3(0.09, 0.52, 0.05), Vector3(0, 0.2, 0), Color(0.88, 0.2, 0.2)).cylindre(0.11, 0.11, 0.07, Vector3.ZERO, encre, Vector3(PI / 2, 0, 0), 10).noeud(false)
		a.position = Vector3(0, 3.85, DOS + 0.28 * s)
		a.rotation.z = VIDE
		b.noeud.add_child(a)
		b.aiguilles.append(a)
	var cle := Formes.new().lisse().cylindre(0.09, 0.09, 0.6, Vector3(0, 0.25, 0), laiton, Vector3.ZERO, 8)  # Une grande clé qui tourne, tout en haut : on la voit de loin.
	for s: float in [-1.0, 1.0]:
		cle.boule(Vector3(0.36, 0.34, 0.13), Vector3(0.33 * s, 0.75, 0), laiton, 12, 8)
	b.cle = cle.noeud()
	b.cle.position = Vector3(0, 4.7, DOS)
	b.noeud.add_child(b.cle)
	b.main = Node3D.new()
	b.noeud.add_child(b.main)
	var pince := Formes.new().lisse().cylindre(0.13, 0.13, 0.3, Vector3(0, 0, 0.2), encre, Vector3(PI / 2, 0, 0), 10).lisse(false).boite(Vector3(0.5, 0.14, 0.14), Vector3(0, 0, 0.06), laiton)
	for s: float in [-1.0, 1.0]:
		pince.boite(Vector3(0.12, 0.16, 0.36), Vector3(0.22 * s, 0, -0.12), laiton)
	b.pince = pince.noeud()
	b.main.add_child(b.pince)
	b.tige = Formes.new().cylindre(0.08, 0.08, 1.0, Vector3(0, 0, 0.5), Color(0.55, 0.59, 0.67), Vector3(PI / 2, 0, 0), 8).noeud()
	b.main.add_child(b.tige)
	b.main.position = Vector3(0, 1.5, DOS - 0.35)
	b.tige.scale.z = 0.3


func _allume(k: int, annonce := true) -> void:
	if actif == k:
		return
	if actif >= 0:
		points[actif].teinte.albedo_color = ETEINT
		points[actif].cle.scale = Vector3.ONE
		for a: Node3D in points[actif].aiguilles:
			a.rotation.z = VIDE * (1.0 if a.position.z > DOS else -1.0)
	actif = k
	_ordre += 1
	var p := points[k]
	p.passe = _ordre
	p.teinte.albedo_color = ALLUME
	var tw := create_tween()
	tw.set_parallel()
	tw.tween_property(p.cle, "scale", Vector3.ONE * 1.35, 0.6).from(Vector3.ONE * 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	for a: Node3D in p.aiguilles:
		tw.tween_property(a, "rotation:z", A_BLOC * (1.0 if a.position.z > DOS else -1.0), 0.9).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if annonce:
		Jeu.son("pret", -3.0, 1.3)
		monde.message.emit("Borne de remontage : %s" % p.nom)
		if not Jeu.scenes_vues.has("borne"):  # Pour qui n'a pas fait l'entraînement.
			Jeu.scenes_vues["borne"] = true
			monde.message.emit("En panne, c'est ici qu'on te remonte.")
		monde.sauvegarde.demande()
	change.emit(p.nom)


func _process(dt: float) -> void:
	var h := monde.heros
	for p in points:
		p.noeud.position.y = move_toward(p.noeud.position.y, monde.sol_sous(p.noeud.position + Vector3.UP), dt * 12.0)  # Le sol a pu partir.
	if actif >= 0:
		points[actif].cle.rotation.y += dt * 1.6
		_tend_la_main(points[actif], dt)
	if not monde.en_jeu or h.fige or h.sieste > 0.0 or h.envol.vole:
		return
	var pres := -1
	var loin := PORTEE
	for k in points.size():  # Deux bornes côte à côte : seule la plus proche compte, sinon elles se la disputent.
		var d: float = points[k].noeud.position.distance_to(h.position)
		if d < loin:
			loin = d
			pres = k
	if pres >= 0 and pres != actif:
		_allume(pres)


## Le dernier point passé, sauf si le Tamanorme s'est installé à côté.
func choisi() -> int:
	var mieux := -1
	for k in points.size():
		var p := points[k]
		if p.passe == 0 or (monde.machine and monde.machine.active and monde.machine.position.distance_to(p.pos) < LOIN_MACHINE):
			continue
		if mieux < 0 or p.passe > points[mieux].passe:
			mieux = k
	return mieux if mieux >= 0 else actif


## La main sort du poteau, attrape la clé dans son dos et la tourne avec lui.
func _tend_la_main(p: Dictionary, dt: float) -> void:
	var h := monde.heros
	var but := Vector3(0, 1.5, DOS - 0.35)
	var prise := h.panne.r > 0.7 and h.panne.r < 1.55
	if prise:
		var c: Node3D = h.automate._os.cle
		but = p.noeud.to_local(c.global_position) + Vector3.ZERO
		p.pince.global_basis = c.global_basis.orthonormalized()
	p.main.position = p.main.position.lerp(but, 1.0 - exp(-dt * (24.0 if prise else 6.0)))
	var racine: Vector3 = Vector3(0, p.main.position.y, DOS) - p.main.position
	p.tige.rotation.y = atan2(racine.x, racine.z)
	p.tige.scale.z = maxf(0.1, racine.length())


## Où le poser : sur le socle, là où aucun mur n'est venu s'installer.
func place(k: int) -> Vector3:
	var p: Vector3 = points[k].noeud.position
	for essai in 40:
		var q := p + Vector3(cos(essai * 2.4), 0, sin(essai * 2.4)) * 0.8 * sqrt(essai)
		if monde.batiments.all(func(b: Batiment) -> bool: return b.restants == 0 or not b.boite_englobante().grow(0.8).has_point(q + Vector3.UP * 0.5)):
			p = q
			break
	p.y = monde.sol_sous(p + Vector3.UP)
	return p


## Il se remonte à la dernière borne passée, dos au poteau, face à ce qu'il doit casser.
func ramene() -> void:
	var k := choisi()
	if k < 0:
		return
	reveils += 1
	var h := monde.heros
	if monde.plaine.defi:
		monde.plaine.arrete()
	h.envol.arrete()
	h.grimpe.lache()
	var ici := place(k)
	points[k].noeud.position = ici
	h.position = ici + Vector3.UP * 0.1
	h.velocity = Vector3.ZERO
	var vers := Vector3.FORWARD
	if is_instance_valid(monde.cible):
		vers = monde.cible.global_position - h.position
	vers.y = 0.0
	vers = vers.normalized() if vers.length() > 1.0 else Vector3.FORWARD
	h.tourne_vers(vers)
	points[k].noeud.rotation.y = atan2(-vers.x, -vers.z) + COTE
	h.panne.remonte()
	monde.camera.au_remontage(atan2(-vers.x, -vers.z))
	monde.message.emit("Remonté à bloc ! Reprise : %s." % points[k].nom)


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	return {"actif": actif, "points": points.map(func(p: Dictionary) -> Array: return [p.pos, p.nom, p.passe])}


func charge(d: Dictionary) -> void:
	for k in d.points.size():
		var p: Array = d.points[k]
		if k >= points.size():
			ajoute(p[0], p[1], false)
		points[k].passe = p[2]
		_ordre = maxi(_ordre, p[2])
	if d.actif >= 0:
		_allume(d.actif, false)
		points[d.actif].passe = d.points[d.actif][2]
		_ordre -= 1
