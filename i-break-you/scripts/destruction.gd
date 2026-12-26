class_name Destruction
extends Node3D
## Tout ce qui vole : débris physiques, éclats décoratifs, poussière, ondes de choc, onomatopées.
## Le nombre de débris est plafonné (réglage) : au-delà, les plus vieux sont recyclés.

const BLOCS_EN_CHUTE := 3600  ## Au-delà, ce qui tombe part directement en débris.
const GRAVATS := 420
const ECLATS_PAR_IMAGE := 26
const PLAQUES_MAX := 90

var monde: Monde
var actifs := 0
var renouvelle := Callable()  ## Banc d'essai : appelé avec l'indice d'un débris arrivé en fin de vie.
var _debris: Array[RigidBody3D] = []
var _ages := PackedFloat32Array()
var _tailles: Array[Vector3] = []
var _couleurs := PackedColorArray()
var _suivant := 0
var _pieces := {}  ## Indice du débris -> pièce de maison (Details.Detail) qui vole à sa place.
var _multi: MultiMesh
var _quota := 0
var _nuages: Array[CPUParticles3D] = []
var _nuage := 0
var morceaux: Array[Morceau] = []
var _multi_gravats := MultiMesh.new()
var _places_gravats := PackedVector3Array()
var _gravat := 0
var _ondes: Array[Dictionary] = []
var _textes := 0
var _plaques: Array[Dictionary] = []
var _multi_plaques := MultiMesh.new()


func _ready() -> void:
	_multi = MultiMesh.new()
	_multi.transform_format = MultiMesh.TRANSFORM_3D
	_multi.use_colors = true
	var cube := BoxMesh.new()
	cube.size = Vector3.ONE
	var bloc := Formes.seule(cube)
	_multi.mesh = bloc
	var mi := MultiMeshInstance3D.new()
	mi.multimesh = _multi
	mi.material_override = Formes.materiau()
	mi.custom_aabb = AABB(Vector3(-400, -20, -500), Vector3(800, 300, 1000))
	add_child(mi)
	_multi_plaques.transform_format = MultiMesh.TRANSFORM_3D
	_multi_plaques.use_colors = true
	_multi_plaques.mesh = Formes.new().boule(Vector3(0.62, 0.34, 0.55), Vector3.ZERO, Color.WHITE, 6, 2).maillage()
	_multi_plaques.instance_count = PLAQUES_MAX
	_multi_plaques.visible_instance_count = 0
	var mp := MultiMeshInstance3D.new()
	mp.multimesh = _multi_plaques
	mp.material_override = Formes.materiau()
	mp.custom_aabb = mi.custom_aabb
	add_child(mp)
	_multi_gravats.transform_format = MultiMesh.TRANSFORM_3D
	_multi_gravats.use_colors = true
	_multi_gravats.mesh = bloc
	_multi_gravats.instance_count = GRAVATS
	_places_gravats.resize(GRAVATS)
	for i in GRAVATS:
		_multi_gravats.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
	var mg := MultiMeshInstance3D.new()
	mg.multimesh = _multi_gravats
	mg.material_override = Formes.materiau()
	mg.custom_aabb = mi.custom_aabb
	add_child(mg)
	dimensionne(Jeu.DEBRIS[Jeu.reglages.debris])
	var nuage := Formes.new().lisse().boule(Vector3.ONE * 0.5, Vector3.ZERO, Color.WHITE, 6, 3).maillage()
	for i in 10:
		var p := CPUParticles3D.new()
		p.emitting = false
		p.one_shot = true
		p.amount = 14
		p.lifetime = 1.3
		p.explosiveness = 0.95
		p.mesh = nuage
		p.material_override = Formes.materiau()
		p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
		p.direction = Vector3.UP
		p.spread = 85.0
		p.gravity = Vector3(0, 1.0, 0)
		p.damping_min = 3.0
		p.damping_max = 5.0
		var courbe := Curve.new()
		courbe.add_point(Vector2(0, 0.3))
		courbe.add_point(Vector2(0.25, 1))
		courbe.add_point(Vector2(1, 0))
		p.scale_amount_curve = courbe
		add_child(p)
		_nuages.append(p)


## Change le nombre maximal de débris, en gardant ceux qui volent déjà.
func dimensionne(n: int) -> void:
	for i: int in _pieces.keys():
		_libere(i)
	while _debris.size() > n:
		_debris.pop_back().queue_free()
	_ages.resize(n)
	_tailles.resize(n)
	_couleurs.resize(n)
	for i in range(_debris.size(), n):
		var c := RigidBody3D.new()
		var t := Vector3(randf_range(0.5, 1.0), randf_range(0.4, 0.8), randf_range(0.5, 1.0))
		var f := CollisionShape3D.new()
		var b := BoxShape3D.new()
		b.size = t
		f.shape = b
		c.add_child(f)
		c.mass = 4.0
		c.collision_layer = 16
		c.collision_mask = 1 | 2 | 4 | 16
		c.process_mode = PROCESS_MODE_DISABLED
		c.position = Vector3(0, -50, 0)
		add_child(c)
		_debris.append(c)
		_tailles[i] = t
		_ages[i] = -1.0
	_suivant = 0
	_multi.instance_count = n  # Efface le contenu : couleurs et positions sont à remettre.
	for i in n:
		_multi.set_instance_color(i, _couleurs[i])
		_multi.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))


func nombre() -> int:
	return _debris.size()


func _process(dt: float) -> void:
	_quota = ECLATS_PAR_IMAGE
	actifs = 0
	for i in _debris.size():
		var a := _ages[i]
		if a < 0.0:
			continue
		a += dt
		_ages[i] = a
		if a > 7.0 and renouvelle.is_valid():
			renouvelle.call(i)
		elif a > 7.0:
			_ages[i] = -1.0
			_libere(i)
			_debris[i].process_mode = PROCESS_MODE_DISABLED
			_multi.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
			continue
		actifs += 1
		var t := _debris[i].transform
		if _pieces.has(i):
			var p: Details.Detail = _pieces[i]
			t.basis = t.basis.scaled_local(Vector3.ONE * clampf((7.0 - _ages[i]) * 1.5, 0.01, 1.0))
			monde.details.montre(p, t.translated_local(-Details.gabarit(p.sorte).get_center()))
			continue
		t.basis = t.basis.scaled_local(_tailles[i] * clampf((7.0 - _ages[i]) * 1.5, 0.01, 1.0))
		_multi.set_instance_transform(i, t)


## Grosses plaques de sol qui volent. Purement visuelles (pas de collision), donc presque gratuites.
func plaques(pos: Vector3, rayon: float, dir: Vector3) -> void:
	for k in mini(11, PLAQUES_MAX - _plaques.size()):
		var a := randf() * TAU
		var o := Vector3(cos(a), 0, sin(a)) * rayon * sqrt(randf()) * 0.9
		var dessus := monde.sol._surface(pos.x + o.x, pos.z + o.z) if pos.x + o.x < Plaine.X0 else Plaine.PALE
		_plaques.append({"pos": Vector3(pos.x, 0, pos.z) + o,
			"vit": dir * randf_range(6, 20) + o * 0.9 + Vector3.UP * randf_range(9, 24),
			"rot": Basis.from_euler(Vector3(randf(), randf(), randf())), "axe": Vector3(randf() - 0.5, randf() - 0.5, randf() - 0.5).normalized(),
			"tour": randf_range(1.5, 6.0), "taille": randf_range(1.2, 3.6) * clampf(rayon / 8.0, 0.6, 1.3),
			"coul": [dessus, Sol.TERRE, Sol.ROCHE.lightened(0.15)].pick_random(), "age": 0.0})


func _anime_plaques(dt: float) -> void:
	for k in range(_plaques.size() - 1, -1, -1):
		var p := _plaques[k]
		p.age += dt
		p.vit.y -= 20.0 * dt
		p.pos += p.vit * dt
		p.rot = p.rot.rotated(p.axe, p.tour * dt)
		if p.vit.y < 0.0 and p.pos.y < monde.hauteur(p.pos.x, p.pos.z) - 0.4 or p.age > 6.0:
			if randf() < 0.4:
				poussiere(p.pos + Vector3.UP * 0.6, p.taille * 0.6, Color(0.72, 0.6, 0.48))
			_plaques.remove_at(k)
	_multi_plaques.visible_instance_count = _plaques.size()
	for k in _plaques.size():
		var p := _plaques[k]
		_multi_plaques.set_instance_transform(k, Transform3D(p.rot.scaled(Vector3.ONE * p.taille), p.pos))
		_multi_plaques.set_instance_color(k, p.coul)


func _physics_process(dt: float) -> void:
	_anime_plaques(dt)
	for k in range(_ondes.size() - 1, -1, -1):
		var o := _ondes[k]
		o.attente -= 1
		if o.attente > 0:
			continue
		o.attente = 3
		o.pas -= 1
		o.pos += o.dir * o.rayon * 0.9
		if o.pos.x > Plaine.X0:  # Dans la plaine, l'onde épouse les collines.
			o.pos.y = monde.hauteur(o.pos.x, o.pos.z) + minf(o.rayon * 0.6, 4.0)
		monde.frappe_zone(o.pos, o.rayon, o.degats, o.dir * o.impulsion)
		if o.sol:
			# Tranchée de plus en plus large, qui remonte à la toute fin.
			var fin := minf(1.0, (o.pas + 1) / 3.0)
			monde.arrache_sol(o.pos, (5.5 + o.fait * 0.8) * (0.6 + 0.4 * fin), (4.2 + o.fait * 0.35) * fin, o.dir)
			monde.secousse(monde.heros.position, 0.75)
			o.fait += 1
		poussiere(Vector3(o.pos.x, monde.hauteur(o.pos.x, o.pos.z) + 0.5, o.pos.z), o.rayon * 0.7, Color(0.85, 0.78, 0.65))
		if o.pas <= 0:
			_ondes.remove_at(k)


func onde(pos: Vector3, dir: Vector3, pas: int, rayon: float, degats: float, impulsion: float, avec_sol := false) -> void:
	_ondes.append({"sol": avec_sol, "fait": 0, "pos": pos, "dir": dir, "pas": pas, "rayon": rayon, "degats": degats, "impulsion": impulsion, "attente": 3})


func debris(pos: Vector3, coul: Color, vitesse: Vector3) -> void:
	if _quota <= 0:
		return
	_quota -= 1
	lance(_suivant, pos, coul, vitesse)
	_suivant = (_suivant + 1) % _debris.size()


## Fait partir le débris i. Sans âge précisé, il vit entre 5,5 et 7 secondes.
func lance(i: int, pos: Vector3, coul: Color, vitesse: Vector3, age := -1.0) -> void:
	_libere(i)
	var c := _debris[i]
	c.process_mode = PROCESS_MODE_INHERIT
	c.global_transform = Transform3D(Basis.from_euler(Vector3(randf(), randf(), randf()) * TAU), pos)
	c.linear_velocity = vitesse + Vector3(randf_range(-3, 3), randf_range(1, 6), randf_range(-3, 3))
	c.angular_velocity = Vector3(randf_range(-9, 9), randf_range(-9, 9), randf_range(-9, 9))
	c.reset_physics_interpolation()
	_ages[i] = age if age >= 0.0 else randf() * 1.5
	_couleurs[i] = coul
	_multi.set_instance_color(i, coul)


## Une pièce arrachée à une maison prend la place d'un débris : même budget, mêmes règles.
func lance_piece(p: Details.Detail, vitesse: Vector3) -> bool:
	if _quota <= 0 or _debris.is_empty():
		return false
	_quota -= 1
	var i := _suivant
	_suivant = (_suivant + 1) % _debris.size()
	var g := Details.gabarit(p.sorte)
	lance(i, p.place * g.get_center(), Color.WHITE, vitesse)
	var c := _debris[i]
	c.global_basis = p.place.basis.orthonormalized()
	c.angular_velocity *= 0.6
	c.reset_physics_interpolation()
	_forme(i).size = g.size.max(Vector3.ONE * 0.12)
	_pieces[i] = p
	_multi.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
	return true


func _forme(i: int) -> BoxShape3D:
	return (_debris[i].get_child(0) as CollisionShape3D).shape


## Le débris i redevient un simple bloc.
func _libere(i: int) -> void:
	if _pieces.has(i):
		monde.details.cache(_pieces[i])
		_pieces.erase(i)
		_forme(i).size = _tailles[i]


func souffle(centre: Vector3, rayon: float, impulsion: Vector3) -> void:
	for i in _debris.size():
		if _ages[i] >= 0.0 and _debris[i].position.distance_squared_to(centre) < rayon * rayon:
			_debris[i].sleeping = false
			_debris[i].linear_velocity += impulsion * randf_range(0.5, 1.1) + Vector3.UP * randf_range(2, 6)


## Les débris filent vers la trompe et y disparaissent.
func aspire(vers: Vector3, axe: Vector3, portee: float, dt: float) -> void:
	for i in _debris.size():
		if _ages[i] < 0.0:
			continue
		var d := vers - _debris[i].position
		var l := d.length()
		if l < 1.3:
			_ages[i] = 7.0
		elif l < portee and d.dot(axe) < 0.0:
			_debris[i].sleeping = false
			_debris[i].linear_velocity = _debris[i].linear_velocity.move_toward(d / l * 16.0, dt * 50.0)


func ajoute_morceau(b: Batiment, indices: PackedInt32Array, elan: Vector3) -> void:
	if indices.size() <= 3 or _blocs_en_chute() + indices.size() > BLOCS_EN_CHUTE:
		var gain := 0
		for i in indices:
			debris(b.global_position + b.centre_local(i), b.couleurs[i], Vector3.ZERO)
			gain += Batiment.XP[b.mats[i]]
		monde.gagne_xp(gain)
		return
	var m := Morceau.new()
	m.monde = monde
	m.prepare(b, indices, elan)
	suit_morceau(m)
	if indices.size() > 40:
		Jeu.son("casse", 2.0, 0.6)


## Même chose, mais autour d'une charnière : ce qui a été fauché bascule sans s'écraser par le bas.
func abat(b: Batiment, indices: PackedInt32Array, vers: Vector3, charniere: Vector3, sans_appui: bool) -> void:
	if indices.size() <= 3 or _blocs_en_chute() + indices.size() > BLOCS_EN_CHUTE:
		ajoute_morceau(b, indices, vers * 6.0)
		return
	var m := Morceau.new()
	m.monde = monde
	m.prepare(b, indices, vers * 6.0)
	m.pivote_sur(b, charniere, sans_appui)
	suit_morceau(m)
	Jeu.son("casse", 3.0, 0.45)
	if indices.size() > 30:
		monde.camera.regarde_tomber(m)


func suit_morceau(m: Morceau) -> void:
	morceaux.append(m)
	add_child(m)


func morceau_fini(m: Morceau) -> void:
	morceaux.erase(m)
	m.queue_free()


func _blocs_en_chute() -> int:
	var n := 0
	for m in morceaux:
		n += m.restants
	return n


## Un tas de blocs cassés qui reste au sol, là où quelque chose s'est écroulé. Purement visuel.
func gravat(pos: Vector3, coul: Color) -> void:
	var y := monde.hauteur(pos.x, pos.z)
	if pos.y > y + 3.0:
		return
	var t := randf_range(0.5, 1.5)
	var p := Vector3(pos.x + randf_range(-1, 1), y + t * 0.12, pos.z + randf_range(-1, 1))
	_multi_gravats.set_instance_transform(_gravat, Transform3D(Basis.from_euler(Vector3(randf_range(-0.5, 0.5), randf() * TAU, randf_range(-0.5, 0.5))).scaled_local(Vector3(t, t * 0.7, t * 0.9)), p))
	_multi_gravats.set_instance_color(_gravat, coul.darkened(randf() * 0.2))
	_places_gravats[_gravat] = p
	_gravat = (_gravat + 1) % GRAVATS


## Le sol s'est ouvert dessous.
func retire_gravats(pos: Vector3, rayon: float) -> void:
	for i in GRAVATS:
		var p := _places_gravats[i]
		if Vector2(p.x - pos.x, p.z - pos.z).length_squared() < rayon * rayon:
			_multi_gravats.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))


func poussiere(pos: Vector3, rayon: float, coul: Color) -> void:
	var p := _nuages[_nuage]
	_nuage = (_nuage + 1) % _nuages.size()
	p.position = pos
	p.emission_sphere_radius = rayon * 0.5
	p.initial_velocity_min = rayon * 1.2
	p.initial_velocity_max = rayon * 3.0
	p.scale_amount_min = rayon * 0.25
	p.scale_amount_max = rayon * 0.6
	p.color = coul.lerp(Color.WHITE, 0.6)  # Des nuages presque blancs, comme dans une case de BD.
	p.restart()


## Onomatopée de bande dessinée qui jaillit à l'endroit du choc.
func texte(pos: Vector3, mot: String, coul: Color, taille := 1.0) -> void:
	if _textes >= 7:
		return
	_textes += 1
	var l := Label3D.new()
	l.text = mot
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 96
	l.outline_size = 26
	l.modulate = coul
	l.outline_modulate = Color(0.1, 0.06, 0.15)
	l.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	l.no_depth_test = true
	l.render_priority = 5
	l.outline_render_priority = 4
	l.pixel_size = 0.012 * taille
	l.position = pos
	l.scale = Vector3.ONE * 0.2
	add_child(l)
	var tw := create_tween()
	tw.tween_property(l, "scale", Vector3.ONE, 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(l, "position", pos + Vector3(0, 1.2, 0), 0.7)
	tw.tween_property(l, "scale", Vector3.ONE * 0.01, 0.15)
	tw.tween_callback(func() -> void:
		_textes -= 1
		l.queue_free())
