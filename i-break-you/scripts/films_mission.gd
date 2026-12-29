class_name FilmsMission
extends Node3D
## Les cinématiques de la première mission. Chaque fonction est une recette pour cinema.gd : elle attend entre
## les plans, et range tout derrière elle, qu'on l'ait regardée ou passée.

const ENTREE := Vector3(0.6, 0, 10.5)  ## Là où Ibrek et Odile découvrent le hameau.
const HERBE := Vector3(-1.7, 0, 10.9)
const PLACE := Vector2(13, -3.2)  ## La première baraque, celle qui tombe sur la voiture.
const DEFILE := Vector3(200, 0, -92)

var monde: Monde
var odile: Odile
var _jetables: Array[Node] = []
var _caches: Array[Node3D] = []
var _colonne: MultiMesh
var _pas_colonne := 0.0
var _route_colonne := 0.0
var _t := 0.0


static func pour(m: Monde) -> FilmsMission:
	var f := FilmsMission.new()
	f.monde = m
	m.add_child(f)
	return f


func _sol(x: float, z: float, haut := 0.0) -> Vector3:
	return Vector3(x, monde.hauteur(x, z) + haut, z)


func _jetable(n: Node, chez: Node = self) -> Node:
	chez.add_child(n)
	_jetables.append(n)
	return n


func _cache(n: Node3D) -> void:
	if n.visible:
		n.visible = false
		_caches.append(n)


func _range() -> void:
	for n in _jetables:
		if is_instance_valid(n):
			n.queue_free()
	_jetables.clear()
	for n in _caches:
		if is_instance_valid(n):
			n.visible = true
	_caches.clear()
	_colonne = null


func _vaisseau(ou: Vector3, vitesse: Vector3) -> Dirigeable:
	var d := Dirigeable.new()
	d.position = ou
	d.vitesse = vitesse
	d.rotation.y = atan2(-vitesse.x, -vitesse.z)
	_jetable(d)
	return d


func _process(dt: float) -> void:
	_t += dt
	if _colonne:
		_pas_colonne += dt
		_route_colonne = minf(_route_colonne + dt * Cinema.allure, 6.2)  # Elle n'atteint jamais les spectateurs.
		_avance_colonne()


# --- L'ouverture : NORMA arrive au hameau ----------------------------------------

## Un matin tranquille, une armée sans fin, puis la « mise en conformité ». Ibrek et Odile tombent dessus.
func ouverture(c: Cinema) -> void:
	var h := monde.heros
	var avant := h.position
	if odile == null:
		odile = Odile.new()
		add_child(odile)
	odile.position = _sol(HERBE.x, HERBE.z)
	odile.rotation.y = -0.1
	h.position = _sol(ENTREE.x, ENTREE.z, 0.1)
	h.velocity = Vector3.ZERO
	h.tourne_vers(Vector3(0.1, 0, -1))
	var baraques: Array[Batiment] = []
	for b in monde.batiments:
		if b.nom == "la baraque de NORMA":
			baraques.append(b)
			_cache(b)
	for e in monde.ennemis:
		if e.position.z > -70.0:
			_cache(e)
	if monde.reprises:  # Le point de reprise du départ serait juste derrière eux.
		_cache(monde.reprises)
	var etal := monde.magasins[0]
	var chat := Chaton.cree(Chaton.Robe.CHOUQUETTE)
	var caisse := Objet.cree("caisse")  # Elle prend le soleil à côté de l'étal.
	caisse.position = _sol(etal.position.x + 2.3, etal.position.z + 2.7)
	_jetable(caisse)
	for o in monde.objets:  # Personne n'a encore planté ces panneaux.
		if o.position.z > -30.0 and o.position.x < Monde.BORD_X and o.quoi in ["interdit", "agglo", "danger"]:
			_cache(o)
	chat.position = caisse.position + Vector3.UP * 1.1
	chat.rotation.y = -PI / 2 - 0.5
	chat.scale = Vector3.ONE * 1.1
	_jetable(chat)
	var mamies := monde.habitants.filter(func(x: Habitant) -> bool: return x.position.z > -70.0)

	# Avant : du soleil, des couleurs, un chaton.
	c.dis("", "Au hameau, il n'y a ni télé, ni téléphone. Les nouvelles arrivent à pied.")
	var museau := chat.position + Vector3.UP * 0.35
	await c.lis(5.0, Cinema.glisse(museau + Vector3(2.0, 0.5, 1.5), museau, museau + Vector3(5.4, 1.4, 4.6), museau + Vector3(-0.6, 0.9, -1.6)), 48.0)
	# Pendant : l'armée.
	await c.noir()
	await _armee(c)
	await c.noir()
	# Le hameau, vu par ceux qui le prennent.
	await _invasion(c, baraques, mamies, chat, museau)
	# Ibrek et Odile tombent dessus.
	await _temoins(c)

	for b in baraques:
		b.position.y = b.get_meta("pose", b.position.y)
	_range()
	if not monde.en_jeu:
		h.position = avant


func _armee(c: Cinema) -> void:
	if c.passe:
		return
	for o in monde.objets:  # Les bottes de foin gêneraient les rangs.
		if o.quoi == "botte" or (o.position.x > 110.0 and o.position.x < 300.0 and o.position.z < -60.0):
			_cache(o)
	for e in monde.ennemis:
		if e.position.x > Monde.BORD_X:
			_cache(e)
	var a := Armee.new()
	a.monde = monde
	a.defile = true
	_jetable(a, monde)
	var rang := a.regiments[0]
	var debut := rang.pos.y
	var chars: Array[Node3D] = []
	for k in 6:  # Les chars ouvrent la marche.
		var n := Node3D.new()
		var x := 200.0 + (k - 2.5) * 27.0
		n.position = _sol(x, -78.0)
		n.rotation.y = PI
		_jetable(n)
		chars.append(n)
		for quoi: String in ["CHAR", "CLE"]:
			var m := MeshInstance3D.new()
			m.mesh = Ennemi.maillage(quoi)
			n.add_child(m)
			if quoi == "CLE":
				m.position = Vector3(0, 0.9, 1.96)
				m.create_tween().set_loops().tween_property(m, "rotation:z", TAU, 1.4).as_relative()
	for p: Array in [[-58, 44, -140], [-18, 58, -205], [36, 42, -158], [84, 60, -215], [8, 70, -275]]:
		_vaisseau(Vector3(200.0 + p[0], p[1], p[2]), Vector3(0, 0, 6.0))
	c.dis("", "Celle-ci est arrivée au pas.")
	var marche := [true]
	var pas := _bruit_de_pas(c, marche)
	pas.call()
	# Au ras du sol, entre deux régiments.
	var p0 := _sol(212.5, -84.0, 0.7)
	var suivent := func() -> float:  # Tout avance du même pas, et la caméra avec.
		var fait := rang.pos.y - debut
		for n in chars:
			n.position = _sol(n.position.x, -78.0 + fait)
		return fait
	var entre := Cinema.glisse(p0, p0 + Vector3(-7, 1.0, -12), p0 + Vector3(0.4, 0.5, 1.2), p0 + Vector3(-7, 1.4, -12))
	await c.lis(4.0, func(u: float) -> Array:
		var suit := Vector3(0, 0, suivent.call())
		var r: Array = entre.call(u)
		return [r[0] + suit, r[1] + suit], 60.0)
	# Puis on monte, et il y en a encore.
	var fait: float = suivent.call()
	var p1 := _sol(206, -60 + fait, 2.4)
	var p2 := _sol(222, -46 + fait, 27)
	c.titre("L'ARMÉE DE NORMA", "%s automates · zéro couleur · aucun remords" % Facture.euros(a.total).trim_suffix(" €"))
	var monte := Cinema.glisse(p1, p1 + Vector3(-2, 1, -30), p2, DEFILE + Vector3(0, 13, -62 + fait))
	await c.lis(5.5, func(u: float) -> Array:
		var suit := Vector3(0, 0, suivent.call() - fait)
		var r: Array = monte.call(u)
		return [r[0] + suit, r[1] + suit], 58.0, 64.0, 1.6)
	await c.noir()
	marche[0] = false
	# Tout en haut, quelqu'un regarde. On n'en saura pas plus.
	var v := _vaisseau(Vector3(200, 60, -120), Vector3(0, 0, 2.0))
	v.rotation.y = PI
	var ombre := _ombre()
	v.add_child(ombre)
	ombre.position = Vector3(0, -6.4, -7.7)
	ombre.scale = Vector3.ONE * 0.74
	var approche := func(u: float) -> Array:
		var o := ombre.global_position + Vector3.UP * 1.15
		return [o + Vector3(4.4 - 0.9 * u, 0.0, -1.9), o + Vector3(0, 0.0, 0.8 - 0.3 * u)]
	await c.plan(1.2, func(u: float) -> Array: return approche.call(u * 0.2), 46.0)  # Un silence d'abord.
	c.dis("ombre", "« Prenez leurs couleurs. Laissez-leur le loyer. »")
	await c.lis(5.0, func(u: float) -> Array: return approche.call(0.2 + 0.8 * u), 46.0)
	a.visible = false


## Une grande silhouette en manteau, de dos : ni visage, ni nom.
func _ombre() -> Node3D:
	var f := Formes.new()
	var noir := Color(0.05, 0.04, 0.09)
	f.cylindre(0.62, 0.3, 1.7, Vector3(0, 0.85, 0), noir, Vector3.ZERO, 8)
	f.cylindre(0.42, 0.2, 0.35, Vector3(0, 1.8, 0), noir, Vector3.ZERO, 8)
	f.cylindre(0.3, 0.2, 0.3, Vector3(0, 1.98, 0.02), noir, Vector3.ZERO, 6)  # Le col relevé.
	f.boule(Vector3(0.17, 0.22, 0.18), Vector3(0, 2.2, 0), noir, 8, 5)
	f.cylindre(0.2, 0.18, 0.34, Vector3(0, 2.48, 0), noir, Vector3.ZERO, 8)
	f.cylindre(0.33, 0.33, 0.04, Vector3(0, 2.32, 0), noir, Vector3.ZERO, 10)
	f.boite(Vector3(0.05, 1.5, 0.05), Vector3(0.62, 0.75, -0.1), noir)
	f.boite(Vector3(0.16, 0.16, 0.7), Vector3(0.45, 1.45, -0.1), noir, Vector3(-0.3, -0.5, 0))
	var n := Node3D.new()
	var corps := f.noeud(false)
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.albedo_color = noir
	corps.material_override = mat
	n.add_child(corps)
	return n


## Il dure jusqu'à ce que `marche[0]` devienne faux.
func _bruit_de_pas(c: Cinema, marche: Array) -> Callable:
	return func() -> void:
		for k in 400:
			if not is_instance_valid(c) or c.passe or not marche[0]:
				return
			var loin := clampf(1.0 - k * 0.04, 0.25, 1.0)  # On s'y habitue.
			Jeu.son("boum", -13.0 - 9.0 * (1.0 - loin), 1.5 if k % 2 else 1.3)
			c.secoue(0.16 * loin)
			await c.attends(0.46)


func _tombe(b: Batiment, c: Cinema, duree := 0.5) -> void:
	var bas: float = b.position.y
	b.set_meta("pose", bas)
	_caches.erase(b)
	b.visible = true
	b.position.y = bas + 40.0
	var tw := b.create_tween()
	tw.tween_property(b, "position:y", bas, duree).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		if not is_instance_valid(c):
			return
		for x: float in [-2.6, 2.6]:
			for z: float in [-2.6, 2.6]:
				monde.destruction.poussiere(Vector3(b.position.x + x, bas + 0.4, b.position.z + z), 2.2, Color(0.85, 0.8, 0.7))
		Jeu.son("boum", 1.0, 0.8)
		Jeu.vibre(90)
		c.secoue(0.9))


func _invasion(c: Cinema, baraques: Array[Batiment], mamies: Array, chat: Chaton, museau: Vector3) -> void:
	if c.passe:
		return
	var auto := Objet.cree("tacot", Color(1.0, 0.25, 0.2))
	auto.position = _sol(PLACE.x - 0.4, PLACE.y + 0.4)
	auto.rotation.y = 0.5
	_jetable(auto)
	_vaisseau(Vector3(-5, 24, -78), Vector3(0.6, 0, 9.0))
	_vaisseau(Vector3(22, 36, -120), Vector3(-0.5, 0, 9.0))
	_pose_colonne()
	Jeu.son("alarme", -8.0, 0.7)
	c.dis("norma", "« Habitants. Vos maisons sont à nous. »")
	var rue := Cinema.glisse(_sol(4.6, 1.0, 1.4), _sol(-1.5, -30, 6.5), _sol(3.4, -3.0, 1.9), _sol(-1.0, -30, 7.5))
	await c.lis(4.0, func(u: float) -> Array: return rue.call(u * 0.6), 62.0)
	if c.passe:
		return
	# On touche, et les baraques tombent : boum, boum, boum.
	var pluie := func() -> void:
		for k in range(1, baraques.size()):
			if c.passe:
				return
			_tombe(baraques[k], c)
			for m: Habitant in mamies:
				m.culbuto.pousse(3.0)
			await c.attends(0.55)
	pluie.call()
	await c.plan(2.3, func(_u: float) -> Array: return rue.call(0.6), 62.0)
	c.dis("norma", "« Le loyer est dû depuis hier. »")
	await c.lis(3.0, func(u: float) -> Array: return rue.call(0.6 + 0.4 * u), 62.0)
	if c.passe:
		return
	# La voiture rouge.
	var a := auto.position
	var face := Cinema.glisse(a + Vector3(-7.0, 1.2, 5.4), a + Vector3(0, 0.9, 0), a + Vector3(-8.2, 1.7, 6.6), a + Vector3(0, 1.5, 0))
	c.dis("norma", "« Véhicule rouge : interdit. »")
	await c.lis(3.5, func(u: float) -> Array: return face.call(u * 0.5), 46.0)
	if c.passe:
		return
	var ecrase := func() -> void:
		_tombe(baraques[0], c, 0.45)
		await c.attends(0.43)
		if c.passe or not is_instance_valid(auto):
			return
		Jeu.son("casse", 0.0, 0.8)
		auto.create_tween().tween_property(auto, "scale:y", 0.06, 0.05)
		for k in 26:
			var s := Vector3(randf_range(-1, 1), 0, randf_range(-1, 1)).normalized()
			monde.destruction.debris(a + s * 2.6 + Vector3.UP * 0.5, Color(1.0, 0.25, 0.2) if k % 3 else Color(0.2, 0.2, 0.25), s * randf_range(4, 10) + Vector3.UP * randf_range(3, 9))
		monde.destruction.texte(a + Vector3(-2.6, 2.6, 2.6), "CROUNCH !", Color(1, 0.75, 0.2), 1.3)
	ecrase.call()
	await c.plan(2.2, func(u: float) -> Array: return face.call(0.5 + 0.5 * u), 46.0)
	if c.passe:
		return
	# Chouquette.
	_vaisseau(chat.position + Vector3(0, 30, 0), Vector3(0, 0, 0.2))
	var boite := Node3D.new()
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:  # Un carton sans fond, au bout d'un câble.
		f.boite(Vector3(0.06, 0.95, 1.1), Vector3(0.55 * s, 0.48, 0), Color(0.62, 0.64, 0.72))
		f.boite(Vector3(1.16, 0.95, 0.06), Vector3(0, 0.48, 0.55 * s), Color(0.62, 0.64, 0.72))
	f.boite(Vector3(1.2, 0.06, 1.2), Vector3(0, 0.96, 0), Color(0.5, 0.52, 0.62))
	f.cylindre(0.03, 0.03, 30.0, Vector3(0, 16, 0), Color(0.15, 0.13, 0.2), Vector3.ZERO, 4)
	boite.add_child(f.noeud())
	var l := Label3D.new()
	l.text = "SAISI"
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 96
	l.outline_size = 0
	l.pixel_size = 0.0045
	l.modulate = Color(0.86, 0.18, 0.2)
	l.position = Vector3(0.6, 0.5, 0)
	l.rotation.y = PI / 2
	boite.add_child(l)
	_jetable(boite)
	boite.position = chat.position + Vector3.UP * 7.0
	var etal := Cinema.glisse(museau + Vector3(4.2, 0.5, 3.4), museau + Vector3(-0.4, 0.5, -0.6), museau + Vector3(5.0, 0.1, 4.2), museau + Vector3(-0.4, 2.0, -0.6))
	c.dis("norma", "« Chaton : trop doux. Confisqué. »")
	await c.lis(2.5, func(u: float) -> Array: return etal.call(u * 0.25), 48.0)
	if c.passe:
		return
	chat.pose = Chaton.Pose.PANIQUE
	var tw := boite.create_tween()
	tw.tween_interval(0.35)  # Juste le temps de comprendre.
	tw.tween_property(boite, "position:y", chat.position.y, 0.55).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		Jeu.son("miaou", 0.0, 1.4)
		Jeu.son("boum", -8.0, 1.6)
		c.secoue(0.4))
	tw.tween_interval(0.75)
	tw.tween_property(boite, "position:y", 11.0, 1.5).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.parallel().tween_property(chat, "position:y", 11.0, 1.5).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.parallel().tween_callback(func() -> void:
		if is_instance_valid(c):
			c.dis("josette", "CHOUQUETTE !")).set_delay(0.35)
	for m: Habitant in mamies:
		if m.marchande:
			tw.parallel().tween_callback(func() -> void:
				m.culbuto.pousse(5.0)).set_delay(0.4)
	await c.lis(3.2, func(u: float) -> Array: return etal.call(0.25 + 0.75 * u), 48.0, 0.0, 3.0)


## Les deux témoins : de dos devant le désastre, puis la tête d'Ibrek.
func _temoins(c: Cinema) -> void:
	if c.passe:
		return
	var h := monde.heros
	_vaisseau(Vector3(9, 27, -62), Vector3(0, 0, 3.0))
	_route_colonne = 2.0
	c.dis("odile", "Toute une armée, et le village d'à côté n'en saura rien.")
	await c.lis(4.5, Cinema.glisse(_sol(-0.2, 15.4, 2.0), _sol(0.2, 0, 1.9), _sol(-0.4, 14.2, 1.8), _sol(0.2, 0, 2.3)), 56.0)
	if _colonne:
		_colonne.visible_instance_count = 0
	c.dis("ibrek", "Moi, je sais. Et moi pas content.")
	Jeu.son("pret", -4.0, 0.7)
	h.automate.humeur = -1.0
	var tete := h.position + Vector3.UP * 1.75
	await c.lis(3.6, Cinema.glisse(tete + Vector3(0.9, -0.2, -2.9), tete + Vector3(-0.2, -0.1, 0), tete + Vector3(0.45, -0.1, -1.9), tete), 44.0)
	h.automate.humeur = 0.0


## Quarante-huit automates au pas, qui remontent la rue.
func _pose_colonne() -> void:
	_colonne = MultiMesh.new()
	_colonne.transform_format = MultiMesh.TRANSFORM_3D
	_colonne.use_colors = true  # Sans couleur d'instance, le rendu Compatibility les peint en noir.
	_colonne.mesh = Armee.maillage(Figurine.active())
	_colonne.instance_count = 48
	for k in _colonne.instance_count:
		_colonne.set_instance_color(k, Color.WHITE)
	var n := MultiMeshInstance3D.new()
	n.multimesh = _colonne
	n.custom_aabb = AABB(Vector3(-8, -5, -90), Vector3(16, 20, 110))
	_pas_colonne = 0.0
	_route_colonne = 0.0
	_avance_colonne()
	_jetable(n)


func _avance_colonne() -> void:
	for k in _colonne.instance_count:
		var x := (k % 4 - 1.5) * 1.25
		var z := -52.0 + (k / 4) * 1.7 + _route_colonne * 2.6
		var pas := _pas_colonne * 9.0 + (k % 4) * 0.25
		var b := Basis(Vector3.UP, PI) * Basis(Vector3.BACK, sin(pas) * 0.13)
		_colonne.set_instance_transform(k, Transform3D(b, _sol(x, z, absf(sin(pas)) * 0.24)))


# --- Les parachutistes -------------------------------------------------------------

## La première vague prend son temps, les suivantes sont plus courtes. `largue` les fait vraiment sauter.
func parachutes(c: Cinema, vague: int, largue: Callable) -> void:
	var h := monde.heros
	var p := h.position
	var dos := Vector3(sin(h._cap), 0, cos(h._cap))
	if vague == 1:
		var v := _vaisseau(p + Vector3(-3, 31, -62), Vector3(0, 0, 21.0))
		Jeu.son("alarme", -4.0, 0.8)
		c.dis("norma", "« Automates de renfort ! Sautez ! Par numéro de série ! »", 3.6)
		var bas := c.degage(p + Vector3.UP * 1.4, p + Vector3(1.6, 0.8, 4.6))
		await c.plan(2.1, func(u: float) -> Array:
			c.secoue(0.12 + 0.2 * u)
			return [bas, (p + Vector3(0, 4.5, -8)).lerp(v.position, 0.55)], 66.0)
		largue.call()
		v.vitesse = Vector3(0, 0, 5.0)
		v.position = p + Vector3(0, 35, 0)
		await _saut(c, p, 2.9)
		c.dis("ibrek", "Il pleut des casseroles.", 2.2)
		var face := c.degage(p + Vector3.UP * 1.6, p - dos * 3.4 + Vector3(0, 0.5, 0) + dos.cross(Vector3.UP) * 1.2)
		h.automate.humeur = 1.0
		await c.plan(2.3, Cinema.glisse(face, p + Vector3.UP * 2.6, face + Vector3(0, -0.1, 0), p + Vector3.UP * 3.3), 58.0)
		h.automate.humeur = 0.0
	else:
		_vaisseau(p + Vector3(0, 35, -8), Vector3(0, 0, 7.0))
		largue.call()
		Jeu.son("alarme", -6.0, 1.1)
		c.dis("norma", "« Deuxième vague ! La première est en révision. »" if vague == 2 else "« Dernière vague ! Le stock est vide. »", 2.4)
		await _saut(c, p, 2.4)
	_range()


## Au milieu des parachutes, on tombe avec eux.
func _saut(c: Cinema, p: Vector3, duree: float) -> void:
	await c.plan(duree, func(u: float) -> Array:
		var y := p.y + lerpf(33.0, 27.0, u)
		return [Vector3(p.x + 15.0 - 3.0 * u, y, p.z + 13.0), Vector3(p.x, y - 6.0 - 3.0 * u, p.z)], 56.0)


# --- Le Tamanorme --------------------------------------------------------------------

## Chouquette descend, une ombre grandit, et quatorze tonnes tombent du ciel.
func tamanorme(c: Cinema, chat: Chaton) -> void:
	var m := monde.machine
	var h := monde.heros
	var bas := Machine.CHEZ_LUI + Vector3.UP * monde.hauteur(Machine.CHEZ_LUI.x, Machine.CHEZ_LUI.z)
	var depart := chat.position + Vector3(-3.0, 1.3, 1.2)  # Elle vient de sauter du toit.
	chat.position = depart
	chat.pose = Chaton.Pose.CHUTE
	Jeu.son("miaou", 0.0, 1.2)
	var flotte := chat.create_tween()
	flotte.tween_property(chat, "position", depart + Vector3(-6.0, -1.8, 1.5), 7.0).set_trans(Tween.TRANS_SINE)
	# Elle descend, toute contente.
	await c.plan(2.0, func(u: float) -> Array: return [chat.position + Vector3(-2.5 - 0.8 * u, 0.3, 2.4), chat.position + Vector3.UP * 0.5], 46.0)
	# Le sol tremble, l'ombre grandit.
	var ombre := _tache()
	ombre.position = bas + Vector3.UP * 0.12
	var face := h.position - bas
	face.y = 0.0
	face = face.normalized() if face.length() > 1.0 else Vector3.BACK
	var cote := face.cross(Vector3.UP)
	var v := _vaisseau(bas + Vector3(0, 52, 0) + face * 3.0, face * 2.0)
	v.scale = Vector3.ONE * 1.3
	Jeu.son("alarme", 0.0, 0.55)
	ombre.create_tween().tween_property(ombre, "scale", Vector3(3.6, 1, 3.6), 2.1).from(Vector3(0.2, 1, 0.2)).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_CUBIC)
	var tremble := func() -> void:
		for k in 4:
			if c.passe:
				return
			c.secoue(0.3 + 0.08 * k)
			Jeu.son("boum", -9.0 + k * 2.0, 0.7)
			await c.attends(0.3)
		if not c.passe:
			m.livre(0.9)
	tremble.call()
	await c.plan(2.05, func(u: float) -> Array:
		var ici := bas + face * 10.5 + cote * 3.6 + Vector3.UP * 0.7
		if not m.visible:
			return [ici, bas + Vector3.UP * lerpf(1.0, 26.0, smoothstep(0.0, 0.5, u))]
		return [ici, bas.lerp(m.position, 0.95) + Vector3.UP * 2.4], 62.0)
	if not c.passe:
		c.eclair(0.9)
		c.secoue(1.1)
		m.rugis()
		monde.arret_sur_image(0.16)
		for k in 14:
			var a := k * TAU / 14.0
			monde.destruction.poussiere(bas + Vector3(cos(a), 0.1, sin(a)) * 5.5, 2.4, Color(0.9, 0.85, 0.75))
	await c.plan(1.0, Cinema.glisse(bas + face * 10.5 + cote * 3.6 + Vector3.UP * 0.7, bas + Vector3.UP * 2.6, bas + face * 11.5 + cote * 3.8 + Vector3.UP * 0.8, bas + Vector3.UP * 2.8), 62.0)
	# Gros plan, et son nom.
	if not c.passe:
		c.titre("LE TAMANORME", "Aspirateur municipal · 14 tonnes · avale tout, même les regrets", 3.3)
		Jeu.son("foule", -6.0, 0.6)
		Jeu.vibre(180)
	var gueule := bas + Vector3.UP * 2.7 + face * 2.6
	var rugit := func() -> void:
		await c.attends(0.9)
		if not c.passe:
			m.rugis()
			c.secoue(0.6)
	rugit.call()
	await c.plan(3.6, Cinema.glisse(bas + face * 10.4 - cote * 3.4 + Vector3.UP * 0.8, gueule - Vector3.UP * 1.0, bas + face * 8.6 - cote * 2.6 + Vector3.UP * 1.0, gueule - Vector3.UP * 0.9), 52.0, 47.0)
	# SLURP.
	flotte.kill()
	if not c.passe:
		var de := bas + face * 8.0 + cote * 2.5 + Vector3.UP * 5.2
		chat.position = de
		chat.pose = Chaton.Pose.PANIQUE
		m._souffle.emitting = true
		Jeu.son("aspire", 0.0)
		Jeu.son("miaou", 0.0, 1.3)
		var but := m.bouche()
		await c.plan(1.5, func(u: float) -> Array:
			var k := pow(clampf((u - 0.3) / 0.5, 0.0, 1.0), 2.0)
			chat.position = de.lerp(but, k) + Vector3.UP * sin(k * PI) * 1.2 + Vector3(sin(u * 60.0), cos(u * 47.0), 0) * 0.07
			chat.rotation = Vector3(k * 14.0, k * 9.0, 0)
			chat.scale = Vector3.ONE * lerpf(1.5, 0.2, k * k)
			chat.visible = k < 1.0
			return [bas + face * 7.0 + cote * 9.5 + Vector3.UP * 2.6, bas + face * 4.8 + Vector3.UP * 3.0], 52.0)
	chat.visible = false
	m._souffle.emitting = false
	if not c.passe:
		monde.destruction.texte(m.bouche() + Vector3.UP * 1.6, "SLURP !", Color(1, 0.5, 0.25), 1.7)
		Jeu.son("rot", -2.0, 0.6)
		m.dit("Objet trop mignon : saisi.", 2.5)
	await c.plan(1.2, func(_u: float) -> Array: return [bas + face * 7.0 + cote * 9.5 + Vector3.UP * 2.6, bas + face * 4.0 + Vector3.UP * 3.0], 52.0)
	m.pose()
	_range()


## Une tache d'ombre ronde, posée au sol.
func _tache() -> MeshInstance3D:
	var d := CylinderMesh.new()
	d.top_radius = 1.0
	d.bottom_radius = 1.0
	d.height = 0.02
	d.rings = 0
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.albedo_color = Color(0.08, 0.05, 0.16, 0.62)
	d.material = mat
	var n := MeshInstance3D.new()
	n.mesh = d
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_jetable(n)
	return n
