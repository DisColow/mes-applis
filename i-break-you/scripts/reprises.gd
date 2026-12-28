class_name Reprises
extends Node3D
## Les points de reprise : des lits de camp. En passer un l'allume, et quand Ibrek n'a plus de vie, il s'y réveille.
## Il ne perd rien : ce qu'il a cassé, gagné ou commencé reste comme il l'a laissé.

signal change(nom: String)

const PORTEE := 6.5
const REPIT := 2.5  ## Rien ne peut le blesser juste après le réveil.
const LOIN_MACHINE := 30.0  ## On ne le réveille pas sous les pattes du Tamanorme.
const PLACES := [
	[Vector2(6.8, -70.5), "l'entrée du village"], [Vector2(9.0, -147.0), "le chantier"], [Vector2(8.6, -226.0), "le centre-ville"],
	[Vector2(8.6, -256.0), "le siège de NORMA"], [Vector2(97.0, -47.5), "la Grande Plaine"], [Vector2(-71.0, -46.0), "le pied du mont Bobo"],
]
const ETEINT := Color(0.72, 0.76, 0.9)
const ALLUME := Color(1.0, 0.82, 0.25)

var monde: Monde
var points: Array[Dictionary] = []  ## {pos, nom, noeud, lune, teinte, passe}
var actif := -1
var reveils := 0
var _ordre := 0


func _ready() -> void:
	for p: Array in monde.places_reprises():
		ajoute(monde.sol_pose(p[0]), p[1], false)


## Là où commence la partie, il y a toujours un lit.
func depart(p: Vector3) -> void:
	ajoute(p, "le départ", true, false)


## Un point de plus, en cours de partie : un camp libéré, un étage atteint. allume : c'est le nouveau point de reprise.
func ajoute(p: Vector3, nom: String, allume := true, annonce := true) -> int:
	var n := Node3D.new()
	n.scale = Vector3.ONE * 1.3
	n.position = p + Vector3(2.0, 0.0, 0.0)
	n.position.y = monde.sol_sous(n.position + Vector3.UP)
	if absf(n.position.y - p.y) > 2.0:  # Au bord du vide, le lit reste avec lui.
		n.position = p
	var toile := Color(0.36, 0.62, 0.86)
	var bois := Color(0.55, 0.36, 0.22)
	var f := Formes.new().boite(Vector3(1.15, 0.12, 2.5), Vector3(0, 0.52, 0), toile) \
		.boite(Vector3(0.95, 0.2, 0.55), Vector3(0, 0.67, -0.9), Color(1.0, 0.97, 0.9)) \
		.boite(Vector3(1.2, 0.08, 1.2), Vector3(0, 0.62, 0.6), Color(0.92, 0.36, 0.32))
	for x: float in [-0.52, 0.52]:
		f.boite(Vector3(0.09, 0.09, 2.7), Vector3(x, 0.5, 0), bois)
		for z: float in [-1.0, 1.0]:
			f.boite(Vector3(0.09, 0.55, 0.09), Vector3(x, 0.26, z), bois)
	f.cylindre(0.05, 0.05, 2.9, Vector3(-0.75, 1.45, -1.1), bois, Vector3.ZERO, 6)
	n.add_child(f.noeud())
	var lune := Node3D.new()  # Une lune et trois Z, au bout du piquet.
	lune.position = Vector3(-0.75, 3.1, -1.1)
	var croissant := Formes.new()
	for k in 7:
		var a := lerpf(-2.1, 2.1, k / 6.0) + PI
		croissant.boule(Vector3.ONE * lerpf(0.29, 0.09, absf(k - 3) / 3.0), Vector3(cos(a), sin(a), 0) * 0.5, Color.WHITE, 8, 5)
	var m := MeshInstance3D.new()
	m.mesh = croissant.maillage()
	var teinte := StandardMaterial3D.new()
	teinte.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	teinte.albedo_color = ETEINT
	m.material_override = teinte
	lune.add_child(m)
	n.add_child(lune)
	add_child(n)
	points.append({"pos": p, "nom": nom, "noeud": n, "lune": lune, "teinte": teinte, "passe": 0})
	if allume:
		_allume(points.size() - 1, annonce)
	return points.size() - 1


func _allume(k: int, annonce := true) -> void:
	if actif == k:
		return
	if actif >= 0:
		points[actif].teinte.albedo_color = ETEINT
	actif = k
	_ordre += 1
	var p := points[k]
	p.passe = _ordre
	p.teinte.albedo_color = ALLUME
	var tw := create_tween()
	tw.tween_property(p.lune, "scale", Vector3.ONE * 1.35, 0.6).from(Vector3.ONE * 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	if annonce:
		Jeu.son("pret", -3.0, 1.3)
		monde.message.emit("Point de reprise : %s" % p.nom)
	change.emit(p.nom)


func _process(dt: float) -> void:
	var h := monde.heros
	for p in points:
		p.noeud.position.y = move_toward(p.noeud.position.y, monde.sol_sous(p.noeud.position + Vector3.UP), dt * 12.0)  # Le sol a pu partir.
	if actif >= 0:
		points[actif].lune.rotation.y += dt * 1.4
	if not monde.en_jeu or h.fige or h.sieste > 0.0 or h.envol.vole:
		return
	for k in points.size():
		if k != actif and points[k].noeud.position.distance_to(h.position) < PORTEE:
			_allume(k)
			return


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


## Où le poser : à côté du lit, là où aucun mur n'est venu s'installer.
func place(k: int) -> Vector3:
	var p: Vector3 = points[k].pos
	for essai in 40:
		var q := p + Vector3(cos(essai * 2.4), 0, sin(essai * 2.4)) * 0.8 * sqrt(essai)
		if monde.batiments.all(func(b: Batiment) -> bool: return b.restants == 0 or not b.boite_englobante().grow(0.8).has_point(q + Vector3.UP * 0.5)):
			p = q
			break
	p.y = monde.sol_sous(p + Vector3.UP) + 0.1
	return p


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
	h.position = place(k)
	h.velocity = Vector3.ZERO
	h.repit = REPIT
	var vers := Vector3.FORWARD
	if is_instance_valid(monde.cible):
		vers = monde.cible.global_position - h.position
	vers.y = 0.0
	vers = vers.normalized() if vers.length() > 1.0 else Vector3.FORWARD
	h.tourne_vers(vers)
	monde.camera.lacet = atan2(-vers.x, -vers.z)
	monde.camera._cible = h.position + Vector3.UP * 1.9
	monde.message.emit(["Bien dormi ? Reprise : %s.", "Debout ! Reprise : %s.", "Une petite sieste et ça repart : %s."].pick_random() % points[k].nom)
