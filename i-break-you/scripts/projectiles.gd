class_name Projectiles
extends Node3D
## Balles, roquettes et obus. Ce qui se trouve sur leur chemin les arrête : murs, voitures, abris. Pas de corps physique : un rayon par image et par projectile.
## Les roquettes cassent aussi les bâtiments, y compris ceux de NORMA.

const MAX := 64
const SOUFFLE := 3.4
const SOUFFLE_OBUS := 4.4

var monde: Monde
var _numero := 0
var _tous: Array[Dictionary] = []
var _balles := MultiMesh.new()
var _roquettes := MultiMesh.new()


func _ready() -> void:
	var b := BoxMesh.new()
	b.size = Vector3(0.09, 0.09, 0.7)
	_prepare(_balles, b)
	var r := Formes.new().cylindre(0.14, 0.14, 0.7, Vector3.ZERO, Color(0.4, 0.62, 0.32), Vector3(PI / 2, 0, 0)) \
		.cylindre(0.2, 0.02, 0.35, Vector3(0, 0, -0.5), Color(0.9, 0.25, 0.15), Vector3(-PI / 2, 0, 0)) \
		.boule(Vector3(0.2, 0.2, 0.45), Vector3(0, 0, 0.6), Color(1, 0.75, 0.2)).maillage()
	_prepare(_roquettes, r)


func _prepare(mm: MultiMesh, m: Mesh) -> void:
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = m
	mm.instance_count = MAX
	for i in MAX:
		mm.set_instance_color(i, Color.WHITE)
	mm.visible_instance_count = 0
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-600, -100, -1100), Vector3(1700, 600, 1700))
	if m is BoxMesh:
		var mat := StandardMaterial3D.new()
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		mat.albedo_color = Color(1, 0.9, 0.35)
		n.material_override = mat
	add_child(n)


func tire(pos: Vector3, vitesse: Vector3, roquette: bool, degats := 4.0, vie := 2.6) -> void:
	if _tous.size() < MAX:
		_tous.append({"pos": pos, "vit": vitesse, "roquette": roquette, "vie": vie, "ricochet": false, "degats": degats, "obus": false, "cle": _cle()})


func _cle() -> String:
	_numero += 1
	return "tir%d" % _numero


## Où va éclater cette roquette si rien ne bouge : un cercle rouge l'annonce au sol.
func _annonce(p: Dictionary) -> void:
	var fin: Vector3 = p.pos + p.vit * p.vie
	var r := get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(p.pos, fin, 1 | 2 | 4 | 32))
	if r.is_empty():
		return
	var reste: float = p.pos.distance_to(r.position) / p.vit.length()
	monde.zones.disque(p.cle, r.position - p.vit.normalized() * 0.3, SOUFFLE_OBUS if p.obus else SOUFFLE, Zones.DANGER, 1.0 - reste / 1.5)


## Le gros obus du char : il emporte un abri entier, ou presque un immeuble.
func tire_obus(pos: Vector3, vitesse: Vector3, degats: float) -> void:
	_tous.append({"pos": pos, "vit": vitesse, "roquette": true, "vie": 2.0, "ricochet": false, "degats": degats, "obus": true, "cle": _cle()})


func _physics_process(dt: float) -> void:
	var espace := get_world_3d().direct_space_state
	var nb := 0
	var nr := 0
	for k in range(_tous.size() - 1, -1, -1):
		var p := _tous[k]
		p.vie -= dt
		var de: Vector3 = p.pos
		var a: Vector3 = de + p.vit * dt
		var q := PhysicsRayQueryParameters3D.create(de, a, 1 | 2 if p.ricochet else 1 | 2 | 4 | 32)
		var r := espace.intersect_ray(q)
		var fini: bool = p.vie <= 0.0
		if not r.is_empty():
			fini = true
			if p.roquette:
				var ici: Vector3 = r.position - p.vit.normalized() * 0.3
				var direct: bool = r.collider == monde.heros
				if p.obus:
					explose(ici, SOUFFLE_OBUS, 18.0, p.degats, false, direct)
				else:
					explose(ici, SOUFFLE, 5.0, p.degats, false, direct)
			elif r.collider is Objet:
				r.collider.use(1.0, p.vit * 0.2, monde)
				if randf() < 0.3:
					monde.destruction.poussiere(r.position, 0.35, Color(0.8, 0.78, 0.72))
			elif r.collider == monde.heros:
				monde.heros.blesse(p.degats)
				if Puissance.cran(monde.niveau) >= 4.0:  # Les balles rebondissent sur lui.
					Jeu.son("ting", -14.0)
					p.vit = (r.normal + Vector3(randf_range(-1, 1), randf_range(0, 1), randf_range(-1, 1))).normalized() * 24.0
					p.ricochet = true
					p.vie = 0.5
					fini = false
					a = r.position
		p.pos = a
		if fini:
			_tous.remove_at(k)
			continue
		var t := Transform3D(Basis.looking_at(p.vit, Vector3.UP if absf(p.vit.normalized().y) < 0.99 else Vector3.RIGHT), a)
		if p.obus:
			t.basis = t.basis.scaled(Vector3.ONE * 3.2)
		if p.roquette:
			_annonce(p)
			_roquettes.set_instance_transform(nr, t)
			nr += 1
		else:
			_balles.set_instance_transform(nb, t)
			nb += 1
	_balles.visible_instance_count = nb
	_roquettes.visible_instance_count = nr


## Souffle d'une explosion. Un abri entre elle et le héros le protège, même s'il y laisse sa peau.
func explose(pos: Vector3, rayon: float, degats: float, blessure: float, du_ciel := false, direct := false) -> void:
	var h := monde.heros
	var corps := h.position + Vector3.UP * 0.8
	var touche := direct
	if not touche and Vector2(h.position.x - pos.x, h.position.z - pos.z).length() < rayon and absf(h.position.y - pos.y) < rayon:
		touche = du_ciel or get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(pos, corps, 2 | 32)).is_empty()
	monde.frappe_zone(pos, rayon * 0.75, degats, Vector3.UP * 5.0, false)
	if touche:
		h.blesse(blessure)
		if blessure > 30.0:
			var u := corps - pos
			u.y = 0
			h.projette(u.normalized() * 9.0 + Vector3.UP * 7.0)
	monde.destruction.poussiere(pos, rayon * 0.6, Color(1, 0.6, 0.25))
	monde.destruction.poussiere(pos, rayon * 0.5, Color(0.35, 0.33, 0.36))
	monde.secousse(pos, 0.07 * rayon if rayon < 4.0 else 0.7)
	Jeu.son("boum", -6.0 if rayon < 4.0 else 1.0, 1.5 if rayon < 4.0 else 1.0)
