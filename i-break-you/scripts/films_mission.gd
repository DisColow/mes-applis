class_name FilmsMission
extends Node3D
## Les cinématiques de la première mission. Chaque fonction est une recette pour cinema.gd : elle attend entre
## les plans, et range tout derrière elle, qu'on l'ait regardée ou passée.

const HERBE := Vector3(-1.7, 0, 10.9)  ## Odile attend là, à l'entrée du hameau.
const PLACE := Vector2(13, -3.2)  ## La première baraque, celle qui tombe sur la voiture.
## Les gens de la place : où ils sont et où ils regardent, par rapport à son milieu.
const GENS := [[Vector2(-1.3, 0.7), Vector2(0.2, 0.6)], [Vector2(0.6, 0.0), Vector2(-0.6, 1.0)], [Vector2(0.4, 2.0), Vector2(-0.5, 0.2)], [Vector2(-4.0, 3.0), Vector2(-5.6, 3.2)],
	[Vector2(5.9, -4.0), Vector2(3.6, -0.6)], [Vector2(3.7, -1.0), Vector2(5.0, -2.6)], [Vector2(-5.6, -2.6), Vector2(-4.0, -3.6)], [Vector2(-3.9, -3.7), Vector2(-5.6, -2.6)], [Vector2(-11.5, 8.0), Vector2(-11.5, 11.0)],
	[Vector2(2.6, 4.6), Vector2(2.6, 9.0)], [Vector2(-2.0, -5.0), Vector2(0, 0)], [Vector2(6.5, 2.0), Vector2(0, 0)]]
const BALAYEUSE := 9
const PORTEUSE := 10
const FLANEUSE := 11

var monde: Monde
var odile: Odile
var _jetables: Array[Node] = []
var _caches: Array[Node3D] = []
var _colonne: MultiMesh
var _pas_colonne := 0.0
var _route_colonne := 0.0
var _t := 0.0
var _noeud_colonne: MultiMeshInstance3D
var _depart_colonne := 0.0
var _sens_colonne := 1.0
var _josette: Habitant
var _chat: Chaton
var _vaches: Array[Vache] = []
var _gens: Array[Habitant] = []
var _gardes: Array[Dictionary] = []
var _tours := 0
var _anime := Callable()  ## Ce qui bouge pendant le plan, à chaque image.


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
	_vaches.clear()
	_colonne = null
	_gens.clear()
	_gardes.clear()
	_josette = null
	_chat = null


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
	for g in _gardes:
		g.saut = maxf(0.0, g.saut - dt)
		g.n.rotation.y = lerp_angle(g.n.rotation.y, g.cap, minf(1.0, dt * 6.0))
		g.culbuto.avance(minf(dt, 0.03))
		Figurine.pose(g.modele, _t * 11.0, minf(g.saut * 4.0, 1.0), g.culbuto)
	if _anime.is_valid():
		_anime.call(dt)


# --- Le récit de Josette -------------------------------------------------------------

## Odile reste à l'entrée du hameau, à l'abri.
func pose_odile() -> void:
	odile = Odile.new()
	odile.position = _sol(HERBE.x, HERBE.z)
	odile.rotation.y = -0.1
	add_child(odile)


## Ce qui s'est passé quelque temps avant l'arrivée d'Ibrek, raconté par la mairesse : la vie tranquille, l'armée, la
## fuite, les méfaits, ceux qui restent, le loyer, et les audiences refusées. À la fin, on retrouve le présent tel quel.
func flashback(c: Cinema) -> void:
	c.souvenir = 1.0
	c.noir(0.01)
	var baraques: Array[Batiment] = []
	for b in monde.batiments:
		if b.nom == "la baraque de NORMA" and not b.detruit:
			baraques.append(b)
			_cache(b)
	for n: Node3D in monde.ennemis + monde.habitants:
		if n.position.z > -112.0:
			_cache(n)
	for o in monde.objets:  # NORMA n'a encore rien livré, ni planté ses panneaux.
		if o.position.z > Village.NORD and o.position.x < Monde.BORD_X and o.quoi in ["caisse", "interdit", "agglo", "danger"]:
			_cache(o)
	_cache(monde.heros)
	if odile:
		_cache(odile)
	if monde.reprises:
		_cache(monde.reprises)
	if monde.mission:
		for d in monde.mission._patrouille:
			_cache(d)
	var etal := monde.magasins[0]
	_josette = _figurant(etal.place_marchande(), [Color("c2417a"), Color("ffd166")])
	_josette.regard = etal.position + Vector3(9, 0, 0)
	_chat = Chaton.cree(Chaton.Robe.CHOUQUETTE)
	_chat.position = etal.position + etal.basis * Vector3(0.2, 1.06, -0.98)
	_chat.rotation.y = etal.rotation.y - 0.5
	_chat.scale = Vector3.ONE * 1.1
	_chat.pose = Chaton.Pose.DORT
	_jetable(_chat)
	if not c.passe:
		_peuple()

	await c.attends(0.3)
	await _quietude(c)
	await c.noir()
	await _champ(c)
	await c.noir()
	await _fuite(c)
	await c.noir()
	await _mefaits(c, baraques)
	await c.noir()
	await _depart(c)
	await c.noir()
	await _annonce(c)
	await c.noir()
	await _audiences(c)
	await c.noir(0.4)

	for b in baraques:
		b.position.y = b.get_meta("pose", b.position.y)
	_anime = Callable()
	_range()
	c.souvenir = 0.0


## Plusieurs phrases sur un même plan : la caméra avance d'un cran à chaque appui.
func _raconte(c: Cinema, qui: String, lignes: Array, duree: float, ou: Callable, fov := 52.0, pret := 0.5) -> void:
	for k in lignes.size():
		c.dis(qui, lignes[k])
		var bout := func(u: float) -> Array: return ou.call((k + u) / lignes.size())
		await c.lis(duree, bout, fov, 0.0, pret)


func _figurant(ou: Vector3, teintes: Array, taille := 1.0) -> Habitant:
	var m := Habitant.new()
	m.monde = monde
	m.teintes = [teintes[0], teintes[1]]
	m.position = ou
	m.taille = taille
	m._vu = true  # Personne ne dit bonjour au héros : il n'est pas là.
	_jetable(m)
	return m


## Les gens du village un jour ordinaire : ceux qui parlent, et ceux qui s'affairent.
func _peuple() -> void:
	var p := Village.PLACE
	for k in GENS.size():
		var g: Array = GENS[k]
		var m := _figurant(_sol(p.x + g[0].x, p.y + g[0].y), FilmsHistoire.ROBES[k % 6], [1.0, 0.92, 1.06, 0.97][k % 4])
		m.regard = _sol(p.x + g[1].x, p.y + g[1].y)
		_gens.append(m)
	# Un étalage de fruits, un balai, un panier.
	var f := Formes.new()
	var bois := Color(0.74, 0.48, 0.28)
	f.boite(Vector3(2.6, 0.8, 0.9), Vector3(0, 0.4, 0), bois).boite(Vector3(2.8, 0.1, 1.1), Vector3(0, 0.84, 0), bois.lightened(0.2))
	f.cylindre(0.05, 0.05, 2.7, Vector3(0, 1.35, -0.6), bois.darkened(0.2), Vector3.ZERO, 6)
	for k in 8:
		f.boite(Vector3(0.62, 0.08, 1.15), Basis(Vector3.UP, k * TAU / 8.0) * Vector3(0, 2.62, 0.6) + Vector3(0, 0, -0.6), Color(1.0, 0.8, 0.3) if k % 2 else Color(1.0, 0.97, 0.88), Vector3(0.3, k * TAU / 8.0, 0))
	f.lisse()
	for k in 24:
		var tas := k / 8
		f.boule(Vector3.ONE * 0.13, Vector3(-0.9 + tas * 0.9 + (k % 3 - 1) * 0.22, 1.0 + (0.17 if k % 8 > 5 else 0.0), (k % 8 / 3 - 1) * 0.24), [Color(0.95, 0.25, 0.22), Color(1.0, 0.62, 0.2), Color(0.55, 0.8, 0.3)][tas], 7, 5)
	var n := f.noeud()
	n.position = _sol(p.x + 5.0, p.y - 2.6)
	n.rotation.y = -0.5
	_jetable(n)
	var b := Formes.new().cylindre(0.035, 0.035, 1.7, Vector3(0, 0.95, 0), bois, Vector3.ZERO, 5).boite(Vector3(0.5, 0.34, 0.14), Vector3(0, 0.2, 0), Color(0.95, 0.78, 0.36)).noeud()
	b.position = Vector3(0.52, 0.05, -0.4)
	_gens[BALAYEUSE]._modele.add_child(b)
	var o := Formes.new().lisse().cylindre(0.2, 0.3, 0.32, Vector3.ZERO, Color(0.85, 0.62, 0.36), Vector3.ZERO, 9).boule(Vector3(0.26, 0.14, 0.26), Vector3(0, 0.18, 0), Color(1.0, 0.97, 0.88), 8, 5).noeud()
	o.position = Vector3(0.55, 0.85, -0.2)
	_gens[PORTEUSE]._modele.add_child(o)
	_anime = _vaque


func _vaque(_dt: float) -> void:
	var p := Village.PLACE
	for k in _gens.size():
		var m := _gens[k]
		if k == BALAYEUSE:  # Un coup par ici, un coup par là.
			m._modele.rotation.y = PI + 0.7 * sin(_t * 4.0)
			m._joie = 0.12
		elif k in [PORTEUSE, FLANEUSE]:
			if m.but == Vector3.INF:
				_tours += 1
				var a: float = _tours * 2.4 + k
				m.regard = Vector3.INF
				m.presse = 2.0
				m.but = _sol(p.x + cos(a) * 6.2, p.y + 1.0 + sin(a) * 4.6)
		elif k < 9:  # Ils se coupent la parole, chacun son tour.
			m._joie = 0.22 * maxf(0.0, sin(_t * 1.7 + k * 2.1))
	if _josette:
		_josette._joie = 0.0


func _quietude(c: Cinema) -> void:
	if c.passe:
		return
	# Des vaches.
	var pre := Vector2(11.5, -6.0)
	for k in 5:
		var v := Vache.new()
		var ou: Vector2 = pre + [Vector2(0, 0), Vector2(-3.6, -4.2), Vector2(4.6, -3.0), Vector2(0.6, -5.4), Vector2(-7.5, 1.5)][k]
		v.position = _sol(ou.x, ou.y)
		v.rotation.y = [-0.9, 1.2, 0.5, -2.2, 1.9][k]
		_jetable(v)
		_vaches.append(v)
	var pres := _sol(pre.x, pre.y)
	var broute := Cinema.glisse(pres + Vector3(3.6, 1.0, 3.2), pres + Vector3(-0.5, 1.0, -0.6), pres + Vector3(3.4, 1.7, 5.4), pres + Vector3(-1.6, 1.7, -2.0))
	c.dis("josette", "Avant, c'était un village tranquille. Il y avait des vaches, et de l'herbe.")
	await c.lis(5.0, func(u: float) -> Array: return broute.call(u * 0.6), 50.0, 0.0, 1.2)
	if c.passe:
		return
	_vaches[0].relevee = true
	c.dis("josette", "L'herbe n'avait pas beaucoup d'avis. Les vaches non plus.")
	await c.lis(3.5, func(u: float) -> Array: return broute.call(0.6 + 0.4 * u), 50.0)
	await c.noir()
	# Le village, vu du ciel.
	c.dis("josette", "Une rue, deux ponts, un moulin. J'en suis la mairesse depuis trente et un ans.")
	await c.lis(7.0, Cinema.glisse(Vector3(44, 41, 16), Vector3(4, 2, -30), Vector3(-30, 29, -8), Vector3(-5, 6, -46)), 52.0, 48.0, 1.5)
	await c.noir()
	for v in _vaches:  # Elles gêneraient la suite.
		v.queue_free()
	_vaches.clear()
	# La place.
	if not c.passe:
		var cancans := func() -> void:
			for x: Array in [[0, "Et là, elle me dit : « Des poireaux ! »"], [1, "Non !"], [2, "Si !"], [4, "Elles sont belles, mes tomates !"], [0, "Des POIREAUX."]]:
				await c.attends(1.1)
				if c.passe or _gens.is_empty():
					return
				_gens[x[0]].dit(x[1])
				_gens[x[0]].culbuto.pousse(1.6)
		cancans.call()
	var q := _sol(Village.PLACE.x, Village.PLACE.y)
	var place := Cinema.glisse(q + Vector3(8.4, 2.2, 8.2), q + Vector3(0, 1.0, -1.0), q + Vector3(-1.5, 2.0, 8.6), q + Vector3(0.3, 1.0, -1.5))
	await _raconte(c, "josette", ["Le matin, tout le monde se retrouvait sur la place.", "On achetait trois tomates, et on restait deux heures."], 5.0, place, 56.0, 1.2)
	await c.noir()
	# Chouquette.
	var museau := _chat.position + Vector3.UP * 0.22
	if not c.passe:
		_zzz(c)
	c.dis("josette", "Et Chouquette surveillait l'étal. Les yeux fermés, pour mieux se concentrer.")
	await c.lis(5.0, Cinema.glisse(museau + Vector3(2.7, 0.75, 1.5), museau + Vector3(-0.2, 0.1, 0), museau + Vector3(1.75, 0.35, 0.75), museau + Vector3(-0.1, 0.05, 0)), 44.0, 0.0, 1.0)


func _zzz(c: Cinema) -> void:
	for k in 30:
		await c.attends(1.5)
		if c.passe or not is_instance_valid(_chat) or _chat.pose != Chaton.Pose.DORT:
			return
		monde.destruction.texte(_chat.position + Vector3(0.1, 0.65, -0.1), "zZz", Color(0.75, 0.9, 1.0), 0.42)


## L'armée, dans un champ qui n'existe que dans ce film.
func _champ(c: Cinema) -> void:
	if c.passe:
		return
	var a := Champ.new()
	_jetable(a, monde)
	var marche := [true]
	c.dis("josette", "Et puis, un matin, le sol s'est mis à trembler.")
	_bruit_de_pas(c, marche).call()
	var o := Champ.OU
	var ble := Cinema.glisse(o + a.sol(0.0, 7.5, 1.25), o + a.sol(-0.8, -20, 2.6), o + a.sol(0.3, 6.6, 1.6), o + a.sol(-0.4, -30, 3.4))
	await c.lis(6.0, ble, 52.0, 48.0, 3.2)
	c.titre("L'ARMÉE DE NORMA", "%s automates · zéro couleur · aucun remords" % Facture.euros(a.total).trim_suffix(" €"))
	await c.lis(6.0, func(u: float) -> Array:
		var k := smoothstep(0.0, 1.0, u)
		return [o + Vector3(lerpf(2.0, 26.0, k), lerpf(8.0, 31.0, k), lerpf(-6.0, 14.0, k)), o + Vector3(lerpf(-1.0, -8.0, k), lerpf(5.0, 2.0, k), lerpf(-52.0, -92.0, k))], 56.0, 60.0, 1.6)
	marche[0] = false
	await c.noir()
	a.queue_free()


## Tout le monde prend ses jambes à son cou, et claque sa porte.
func _fuite(c: Cinema) -> void:
	if c.passe:
		return
	var marche := [true]
	_bruit_de_pas(c, marche).call()
	_pose_colonne(-93.0, 1.0)
	_vaisseau(Vector3(-16, 38, -112), Vector3(0.4, 0, 6.0))
	_vaisseau(Vector3(17, 30, -124), Vector3(-0.4, 0, 6.0))
	Jeu.son("alarme", -8.0, 0.7)
	for m in _gens:
		m.regard = _sol(0, -80)
		m.but = Vector3.INF
	_anime = Callable()
	var sauve_qui_peut := func() -> void:
		await c.attends(1.1)
		var cris := {0: "AAAAH !", 3: "Mes poireaux !", 4: "On FERME !", 8: "AAAAH !", 10: "Ma soupe !"}
		for k in _gens.size():
			if c.passe or k >= _gens.size():
				return
			_rentre(_gens[k])
			if cris.has(k):
				_gens[k].dit(cris[k])
			await c.attends(0.13)
		Jeu.son("foule", -6.0, 1.3)
	sauve_qui_peut.call()
	_anime = func(_dt: float) -> void: _claque()
	var q := _sol(Village.PLACE.x, Village.PLACE.y)
	c.dis("josette", "J'ai crié : « Tout le monde chez soi ! »")
	await c.lis(5.0, Cinema.glisse(q + Vector3(6.8, 1.9, 9.6), q + Vector3(-1.0, 1.4, -6), q + Vector3(7.6, 3.0, 10.4), q + Vector3(-2.2, 1.6, -6)), 60.0, 0.0, 1.8)
	if c.passe:
		return
	# En bas du village aussi.
	for m in _gens:
		m.queue_free()
	_gens.clear()
	for k in 11:
		var m := _figurant(_sol([3.0, -1.5, 5.0, 0.5, -3.0, 8.5, 6.5, 9.5, 4.0, 1.5, 8.0][k], [-14.0, -12.0, -17.0, -20.0, -15.5, -19.0, -13.5, -16.0, -21.0, -16.5, -22.0][k]), FilmsHistoire.ROBES[(k + 2) % 6], [1.0, 0.94, 1.05][k % 3])
		m.regard = _sol(0, -60)
		_gens.append(m)
	var a_leur_tour := func() -> void:
		for k: int in [1, 4, 0, 3, 9, 2, 8, 6, 5, 7, 10]:
			if c.passe or _gens.size() < 11:
				return
			_rentre(_gens[k])
			_gens[k].but = monde.batiments[2 if k % 3 == 0 else 0].position  # La théière, ou la boîte à œufs.
			if k == 8:
				_gens[k].dit("Attendez-moi !")
			await c.attends(0.16)
	a_leur_tour.call()
	c.dis("josette", "En trente et un ans, c'est la seule fois où l'on m'a écoutée.")
	await c.lis(4.5, Cinema.glisse(_sol(6.0, -5.5, 2.4), _sol(-4.0, -16, 1.2), _sol(4.0, -4.5, 3.4), _sol(-9.0, -17, 1.2)), 60.0, 0.0, 1.4)
	marche[0] = false


## Droit vers la maison la plus proche.
func _rentre(m: Habitant) -> void:
	var mieux := INF
	for b: Batiment in monde.batiments.slice(0, 6):
		var d := b.position.distance_to(m.position) * randf_range(0.7, 1.5)  # Dans la panique, pas toujours la plus proche.
		if d < mieux:
			mieux = d
			m.but = b.position
	m.regard = Vector3.INF
	m.presse = randf_range(5.6, 7.4)


func _claque() -> void:
	for m: Habitant in _gens.duplicate():
		if m.but == Vector3.INF or not m.visible:
			continue
		m._joie = 1.0
		if Vector2(m.but.x - m.position.x, m.but.z - m.position.z).length() < 4.3:
			m.visible = false
			m.but = Vector3.INF
			monde.destruction.texte(m.position + Vector3(randf_range(-0.8, 0.8), randf_range(1.6, 3.2), 0.6), "CLAC !", Color(1, 0.85, 0.35), 0.75)
			Jeu.son("sol", -6.0, randf_range(1.2, 1.6))


func _mefaits(c: Cinema, baraques: Array[Batiment]) -> void:
	_anime = Callable()
	for m in _gens:
		if is_instance_valid(m):
			m.queue_free()
	_gens.clear()
	_josette.visible = false
	if c.passe:
		return
	var auto := Objet.cree("tacot", Color(1.0, 0.25, 0.2))
	auto.position = _sol(PLACE.x - 0.4, PLACE.y + 0.4)
	auto.rotation.y = 0.5
	_jetable(auto)
	_vaisseau(Vector3(-5, 24, -78), Vector3(0.6, 0, 9.0))
	_vaisseau(Vector3(22, 36, -120), Vector3(-0.5, 0, 9.0))
	_pose_colonne(-52.0, 1.0)
	c.dis("norma", "« Village trop coloré. On corrige. »")
	var rue := Cinema.glisse(_sol(4.6, 1.0, 1.4), _sol(-1.5, -30, 6.5), _sol(3.4, -3.0, 1.9), _sol(-1.0, -30, 7.5))
	await c.lis(3.0, func(u: float) -> Array: return rue.call(u * 0.5), 62.0)
	if c.passe:
		return
	# On touche, et les baraques tombent : boum, boum, boum.
	var pluie := func() -> void:
		for b in baraques.slice(1):
			if c.passe:
				return
			_tombe(b, c)
			await c.attends(0.55)
	pluie.call()
	c.dis("josette", "Ils ont posé leurs baraques là où il y avait de la place. Et là où il n'y en avait pas.")
	await c.lis(3.4, func(u: float) -> Array: return rue.call(0.5 + 0.5 * u), 62.0, 0.0, 1.8)
	if c.passe:
		return
	# La voiture rouge.
	if not baraques.is_empty() and baraques[0].position.distance_to(auto.position) < 6.0:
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
	await _saisie(c)


## Chouquette saute du comptoir, et tombe pile sous le carton.
func _saisie(c: Cinema) -> void:
	var etal := monde.magasins[0]
	var caisse := Formes.new().boite(Vector3(1.1, 0.9, 1.1), Vector3(0, 0.45, 0), Color(0.82, 0.58, 0.34)).boite(Vector3(1.2, 0.12, 1.2), Vector3(0, 0.88, 0), Color(0.92, 0.7, 0.44)).noeud()
	caisse.position = _sol(etal.position.x + 2.6, etal.position.z + 2.9)
	_jetable(caisse)
	var but := caisse.position + Vector3.UP * 0.94
	_vaisseau(but + Vector3(0, 30, 0), Vector3(0, 0, 0.2))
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
	boite.position = but + Vector3.UP * 7.0
	var m := but + Vector3.UP * 0.35
	var vue := Cinema.glisse(m + Vector3(4.4, 1.3, 1.2), m + Vector3(-1.0, 0.2, -1.5), m + Vector3(5.4, 1.0, 1.8), m + Vector3(-0.8, 1.4, -1.6))
	c.dis("norma", "« Chaton : trop doux. Confisqué. »")
	await c.lis(2.5, func(u: float) -> Array: return vue.call(u * 0.25), 48.0)
	if c.passe:
		return
	_chat.pose = Chaton.Pose.PANIQUE
	var de := _chat.position
	var tw := boite.create_tween()
	tw.tween_method(func(u: float) -> void: _chat.position = de.lerp(but, u) + Vector3.UP * sin(u * PI) * 1.1, 0.0, 1.0, 0.5)
	tw.tween_interval(0.25)  # Juste le temps de comprendre.
	tw.tween_property(boite, "position:y", but.y, 0.45).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		Jeu.son("miaou", 0.0, 1.4)
		Jeu.son("boum", -8.0, 1.6)
		c.secoue(0.4)
		_josette.visible = true
		_josette.position = _sol(etal.position.x + 2.4, etal.position.z - 3.0)
		_josette.but = _sol(etal.position.x + 2.6, etal.position.z + 0.9)
		_josette.presse = 7.0
		_josette.regard = but + Vector3.UP
		_josette.culbuto.pousse(5.0))
	tw.tween_interval(0.75)
	tw.tween_property(boite, "position:y", 11.0, 1.5).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.parallel().tween_property(_chat, "position:y", 11.0, 1.5).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.parallel().tween_callback(func() -> void:
		if is_instance_valid(c):
			c.dis("josette", "CHOUQUETTE !")).set_delay(0.35)
	await c.lis(3.4, func(u: float) -> Array: return vue.call(0.25 + 0.75 * u), 48.0, 0.0, 3.4)
	_chat.visible = false


## L'armée s'en va comme elle est venue. Sauf quelques-uns.
func _depart(c: Cinema) -> void:
	_chat.visible = false
	if c.passe:
		return
	_pose_colonne(-57.0, -1.0)
	for v: Array in [[-14, 26, -92], [13, 34, -112]]:
		_vaisseau(Vector3(v[0], v[1], v[2]), Vector3(0, 1.2, -7.0))
	var q := _sol(Village.PLACE.x, Village.PLACE.y)
	for k in 3:
		_garde(_sol(-3.4 + 1.5 * k, -42.6 + 0.5 * k), PI if k < 2 else PI + 0.3)
	c.dis("josette", "Et puis ils sont repartis, au pas, comme ils étaient venus.")
	var vue := Cinema.glisse(q + Vector3(2.8, 1.5, 9.4), q + Vector3(0.4, 2.4, -10), q + Vector3(1.0, 1.7, 9.0), q + Vector3(-1.6, 1.4, 0))
	await c.lis(4.5, func(u: float) -> Array: return vue.call(u * 0.5), 58.0, 0.0, 1.0)
	if c.passe:
		return
	for g in _gardes:  # Ceux-là se retournent.
		g.cap = g.n.rotation.y - PI
		g.saut = 0.5
	c.dis("josette", "Enfin… presque tous. Il en est resté quelques-uns, pour nous garder à l'œil.")
	await c.lis(3.5, func(u: float) -> Array: return vue.call(0.5 + 0.5 * u), 58.0)


func _garde(ou: Vector3, cap: float) -> Dictionary:
	var n := Node3D.new()
	var modele := Node3D.new()
	var m := MeshInstance3D.new()
	m.mesh = Armee.maillage(true)
	modele.add_child(m)
	n.add_child(modele)
	n.position = ou
	n.rotation.y = cap
	_jetable(n)
	var g := {"n": n, "modele": modele, "cap": cap, "saut": 0.0, "culbuto": Figurine.Culbuto.new()}
	_gardes.append(g)
	return g


## Un automate monte sur une caisse et lit l'annonce. Rien ne change, sauf le loyer.
func _annonce(c: Cinema) -> void:
	for g in _gardes:
		g.n.queue_free()
	_gardes.clear()
	if c.passe:
		return
	var p := Village.PLACE
	var ici := _sol(p.x, p.y - 2.2)
	var caisse := Formes.new().boite(Vector3(1.7, 0.8, 1.3), Vector3(0, 0.4, 0), Color(0.6, 0.62, 0.72)).boite(Vector3(1.8, 0.1, 1.4), Vector3(0, 0.8, 0), Color(0.72, 0.74, 0.82)).noeud()
	caisse.position = ici
	_jetable(caisse)
	var chef := _garde(ici + Vector3.UP * 0.85, PI)
	var papier := Formes.new().boite(Vector3(0.62, 0.85, 0.03), Vector3.ZERO, Color(1, 0.99, 0.94)).boite(Vector3(0.44, 0.06, 0.04), Vector3(0, 0.24, 0), Color(0.86, 0.2, 0.2)).noeud()
	papier.position = Vector3(-0.42, 0.95, -0.5)
	papier.rotation.x = -0.35
	chef.modele.add_child(papier)
	_garde(ici + Vector3(-2.6, 0, 0.4), PI - 0.2)
	_garde(ici + Vector3(2.6, 0, 0.4), PI + 0.2)
	for k in 7:
		var a := lerpf(-1.05, 1.05, k / 6.0)
		var m := _figurant(ici + Vector3(sin(a) * 4.6, 0, 1.2 + cos(a) * 4.0), FilmsHistoire.ROBES[k % 6], [0.95, 1.04, 1.0][k % 3])
		m.regard = ici
		_gens.append(m)
	_josette.visible = true
	_josette.position = _sol(p.x - 1.9, p.y + 1.1)
	_josette.regard = ici
	_anime = func(_dt: float) -> void:
		for m in _gens:
			m._joie = 0.0
		if c._lettres < c._texte.text.length() and c._texte.visible:
			chef.saut = 0.25
	var tete := ici + Vector3.UP * 2.3
	c.dis("garde", "« Habitants ! Ce village est maintenant revendiqué par Norma. »")
	await c.lis(4.5, Cinema.glisse(ici + Vector3(4.2, 2.9, 8.6), tete - Vector3.UP * 0.9, ici + Vector3(2.6, 2.7, 7.2), tete - Vector3.UP * 0.6), 52.0)
	var pres := Cinema.glisse(tete + Vector3(-1.5, 0.0, 4.4), tete - Vector3.UP * 0.25, tete + Vector3(-0.7, -0.1, 3.0), tete - Vector3.UP * 0.2)
	c.dis("garde", "« Rassurez-vous : ça ne change rien. »")
	await c.lis(3.0, func(u: float) -> Array: return pres.call(u * 0.5), 46.0)
	c.dis("garde", "« Sauf pour le loyer. Il est maintenant à verser tous les mois. »")
	await c.lis(3.5, func(u: float) -> Array: return pres.call(0.5 + 0.5 * u), 46.0)
	if c.passe:
		return
	_gens[3].dit("Quel loyer ?")
	_gens[3].culbuto.pousse(3.0)
	var contre := func() -> void:
		await c.attends(1.2)
		if not c.passe and _gens.size() > 5:
			_gens[5].dit("C'est MA maison !")
			_gens[5].culbuto.pousse(3.0)
	contre.call()
	await c.lis(3.2, Cinema.glisse(ici + Vector3(-2.0, 2.4, -2.6), ici + Vector3(0.6, 1.2, 4.8), ici + Vector3(-1.4, 2.2, -1.4), ici + Vector3(0.6, 1.2, 4.8)), 60.0, 0.0, 2.2)


## Le comptoir, sans Chouquette. À sa place, le courrier revient.
func _audiences(c: Cinema) -> void:
	if c.passe:
		return
	_anime = Callable()
	var etal := monde.magasins[0]
	_josette.position = etal.place_marchande()
	_josette.regard = etal.position + Vector3(9, 0, 1)
	_josette._joie = 0.0
	var ici := etal.position + etal.basis * Vector3(0.2, 1.08, -0.98)
	var vue := Cinema.glisse(ici + Vector3(4.4, 0.9, 1.6), ici + Vector3(-0.8, 0.45, 0), ici + Vector3(2.5, 0.75, 0.7), ici + Vector3(-0.5, 0.2, 0))
	c.dis("josette", "On n'est que des villageois. Moi, je vends des palmes.")
	await c.lis(4.0, func(u: float) -> Array: return vue.call(u * 0.35), 48.0)
	c.dis("josette", "Contre une force pareille, on ne peut pas lutter.")
	await c.lis(3.0, func(u: float) -> Array: return vue.call(0.35 + 0.2 * u), 48.0)
	if c.passe:
		return
	c.dis("josette", "Alors j'ai voulu discuter. J'ai demandé une audience à Norma.")
	_lettre(ici, 0, 0.9)
	await c.lis(3.0, func(u: float) -> Array: return vue.call(0.55 + 0.2 * u), 48.0, 0.0, 1.6)
	if c.passe:
		return
	c.dis("josette", "Il les refuse toutes.")
	for k in range(1, 9):
		_lettre(ici, k, 0.2 + 0.26 * k)
	await c.lis(3.6, func(u: float) -> Array: return vue.call(0.75 + 0.25 * u), 48.0, 0.0, 2.8)


## Une lettre tombe sur la pile, avec son tampon.
func _lettre(ici: Vector3, k: int, delai: float) -> void:
	var n := Node3D.new()
	n.add_child(Formes.new().boite(Vector3(0.62, 0.05, 0.42), Vector3.ZERO, Color(1.0, 0.97, 0.88)).boite(Vector3(0.12, 0.055, 0.12), Vector3(0.2, 0.002, -0.1), Color(0.45, 0.72, 0.86)).noeud())
	var l := Label3D.new()
	l.text = "REFUSÉ"
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 96
	l.outline_size = 0
	l.pixel_size = 0.0017
	l.modulate = Color(0.86, 0.16, 0.18)
	l.rotation = Vector3(-PI / 2, 0, 0.18)
	l.position = Vector3(-0.04, 0.032, 0.04)
	n.add_child(l)
	n.rotation.y = PI / 2 + 0.35 * sin(k * 2.7)
	var but := ici + Vector3(0.06 * sin(k * 1.9), 0.03 + 0.052 * k, 0.07 * cos(k * 2.3))
	n.position = but + Vector3.UP * 3.0
	n.visible = false
	_jetable(n)
	var tw := n.create_tween()
	tw.tween_interval(delai)
	tw.tween_callback(n.show)
	tw.tween_property(n, "position", but, 0.22).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void: Jeu.son("sol", -5.0, 1.5 + 0.05 * k))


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


## Quarante-huit automates au pas, le long de la rue. sens : 1 vers le sud, -1 vers le nord.
func _pose_colonne(depart: float, sens: float) -> void:
	_colonne = MultiMesh.new()
	_colonne.transform_format = MultiMesh.TRANSFORM_3D
	_colonne.use_colors = true  # Sans couleur d'instance, le rendu Compatibility les peint en noir.
	_colonne.mesh = Armee.maillage(Figurine.active())
	_colonne.instance_count = 48
	for k in _colonne.instance_count:
		_colonne.set_instance_color(k, Color.WHITE)
	if is_instance_valid(_noeud_colonne):
		_noeud_colonne.queue_free()
	_noeud_colonne = MultiMeshInstance3D.new()
	_noeud_colonne.multimesh = _colonne
	_noeud_colonne.custom_aabb = AABB(Vector3(-8, -5, -120), Vector3(16, 30, 130))
	_pas_colonne = 0.0
	_route_colonne = 0.0
	_depart_colonne = depart
	_sens_colonne = sens
	_avance_colonne()
	_jetable(_noeud_colonne)


func _avance_colonne() -> void:
	for k in _colonne.instance_count:
		var z := _depart_colonne + _sens_colonne * ((k / 4) * 1.7 + _route_colonne * 2.6)
		var x := (k % 4 - 1.5) * 1.25 + 1.6 * sin(clampf((-54.0 - z) / 13.0, 0.0, 1.0) * PI)  # La rue tourne un peu, au nord.
		var pas := _pas_colonne * 9.0 + (k % 4) * 0.25
		var b := Basis(Vector3.UP, PI if _sens_colonne > 0.0 else 0.0) * Basis(Vector3.BACK, sin(pas) * 0.13)
		var ici := _sol(x, z, absf(sin(pas)) * 0.24)
		var bord := (z - Village.RAVIN) / 7.0
		if absf(bord) < 1.0:  # Sur le pont.
			ici.y += lerpf(monde.hauteur(x, Village.RAVIN - 7.0), monde.hauteur(x, Village.RAVIN + 7.0), bord * 0.5 + 0.5) + 0.25 - monde.hauteur(x, z)
		_colonne.set_instance_transform(k, Transform3D(b, ici))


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
