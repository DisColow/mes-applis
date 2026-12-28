class_name Explosions
extends Node3D
## Les caisses explosives : un coup les allume et les pousse, puis tout saute. Une explosion creuse la base
## des bâtiments proches, qui basculent de son côté, et allume les caisses voisines : ça s'enchaîne.

const MECHE := 1.1  ## Temps pour filer, en secondes.
const RAYON := 5.6
const DEGATS := 46.0  ## Assez pour le béton dans tout le rayon, pour l'acier seulement de près.
const BLESSURE := 34.0
const POUSSEE := 11.0  ## Vitesse maximale d'une caisse tapée.

var monde: Monde
var total := 0  ## Explosions depuis le début de la partie.
var chaine := 0  ## Explosions qui se suivent.
var _meches: Array[Dictionary] = []
var _derniere := 99.0


## Allume une caisse, ou repousse celle qui l'est déjà.
func allume(o: Objet, elan := Vector3.ZERO, delai := MECHE) -> void:
	if not o._parti:
		o._parti = true
		monde.gagne_xp(o.xp)
		monde.casse.objet(o)
		_meches.append({"objet": o, "reste": delai, "delai": delai})
		Jeu.son("vent", -6.0, 2.2)
	if elan.length() > 1.0:
		var plat := Vector3(elan.x, 0, elan.z).limit_length(POUSSEE)
		o.freeze = false
		o.linear_velocity = plat + Vector3.UP * (2.0 + 0.3 * plat.length())
		o.angular_velocity = Vector3(randf_range(-3, 3), randf_range(-3, 3), randf_range(-3, 3))


func _physics_process(dt: float) -> void:
	_derniere += dt
	if _derniere > 2.5:
		chaine = 0
	var pretes: Array[Dictionary] = []
	for m in _meches:
		m.reste -= dt
		var o: Objet = m.objet
		var part: float = 1.0 - m.reste / m.delai
		monde.zones.disque("caisse%d" % o.get_instance_id(), o.position + Vector3.UP * 0.6, RAYON, Zones.DANGER, part)
		o.get_child(0).scale = Vector3.ONE * (1.0 + 0.14 * absf(sin(part * part * 26.0)))
		if m.reste <= 0.0:
			pretes.append(m)
	for m in pretes:
		_meches.erase(m)
		var o: Objet = m.objet
		var ici := o.global_position + Vector3.UP * 0.6
		monde.objets.erase(o)
		o.queue_free()
		explose(ici, RAYON, DEGATS, o.par_heros)


func explose(ici: Vector3, rayon := RAYON, degats := DEGATS, par_heros := true) -> void:
	total += 1
	chaine += 1
	_derniere = 0.0
	var h := monde.heros
	var corps := h.position + Vector3.UP * 0.8
	var expose := corps.distance_to(ici) < rayon and get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(ici, corps, 2 | 256)).is_empty()
	for b in monde.batiments:
		b.mine_base(ici, rayon)
	for o in monde.objets:
		if o.explosif and not o._parti:
			var l := o.global_position.distance_to(ici)
			if l < rayon * 1.5:
				o.par_heros = par_heros
				allume(o, Vector3.ZERO, 0.12 + 0.03 * l)
	monde.bombes.souffle(ici, rayon)
	monde.fautif = par_heros
	monde.frappe_zone(ici, rayon, degats, Vector3.UP * 0.9)
	monde.fautif = true
	monde.destruction.souffle(ici, rayon * 1.3, Vector3.UP * 9.0)
	if expose:
		h.blesse(BLESSURE, false)
		var u := corps - ici
		u.y = 0
		h.projette(u.normalized() * 10.0 + Vector3.UP * 8.0)
	_eclat(ici, rayon)
	var d := monde.destruction
	d.poussiere(ici, rayon * 0.6, Color(1, 0.55, 0.2))
	d.poussiere(ici + Vector3.UP * 1.5, rayon * 0.7, Color(0.4, 0.37, 0.42))
	d.texte(ici + Vector3.UP * (2.5 + randf()), "BOUM !" if chaine < 2 else "BOUM x%d !" % chaine, Color(1, 0.55, 0.15), minf(1.6 + 0.2 * chaine, 3.0))
	monde.secousse(ici, 0.9)
	Jeu.son("boum", 3.0, randf_range(0.7, 0.9))
	if ici.distance_to(h.position) < 25.0:
		Jeu.vibre(160)


## Boule de feu de bande dessinée : deux étoiles qui gonflent et disparaissent.
func _eclat(ici: Vector3, rayon: float) -> void:
	for k in 2:
		var n := MeshInstance3D.new()
		var f := Formes.new()
		var c := Color(1.0, 0.45, 0.12) if k == 0 else Color(1.0, 0.93, 0.5)
		for i in 9:
			var a := Vector3(randf_range(-1, 1), randf_range(-0.3, 1), randf_range(-1, 1)).normalized()
			f.boule(Vector3.ONE * randf_range(0.28, 0.45), a * 0.5, c, 6, 4)
		n.mesh = f.maillage()
		n.material_override = Formes.materiau()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.position = ici
		add_child(n)
		var r := rayon * (0.95 if k == 0 else 0.7)
		var tw := n.create_tween()
		tw.tween_property(n, "scale", Vector3.ONE * r, 0.13).from(Vector3.ONE * 0.4).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tw.tween_property(n, "scale", Vector3.ONE * 0.05, 0.22 - 0.06 * k).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(n.queue_free)
