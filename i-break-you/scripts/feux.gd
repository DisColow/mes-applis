class_name Feux
extends Node3D
## Le stand de feux d'artifice qui part d'un seul coup : la plupart des fusées montent, quelques-unes se trompent de sens.

const NOMBRE := 26

var monde: Node
var _t := 0.0
var _parties := 0
var _vols: Array[Dictionary] = []

static var _etincelle: BoxMesh
static var _courbe: Curve


func _ready() -> void:
	monde.destruction.texte(position + Vector3.UP * 5.0, "OH LA BELLE BLEUE !", Color(0.5, 0.75, 1.0), 2.4)


## Une gerbe d'étincelles, qui s'efface toute seule.
static func gerbe(m: Node, ici: Vector3, coul: Color, force := 1.0) -> void:
	if _etincelle == null:
		var s := StandardMaterial3D.new()
		s.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		s.vertex_color_use_as_albedo = true
		_etincelle = BoxMesh.new()
		_etincelle.size = Vector3.ONE * 0.5
		_etincelle.material = s
		_courbe = Curve.new()
		_courbe.add_point(Vector2(0, 1))
		_courbe.add_point(Vector2(0.6, 0.8))
		_courbe.add_point(Vector2(1, 0))
	var p := CPUParticles3D.new()
	p.mesh = _etincelle
	p.amount = int(44 * force)
	p.lifetime = 1.3
	p.one_shot = true
	p.explosiveness = 1.0
	p.direction = Vector3.UP
	p.spread = 180.0
	p.initial_velocity_min = 11.0 * force
	p.initial_velocity_max = 15.0 * force
	p.damping_min = 7.0
	p.damping_max = 9.0
	p.gravity = Vector3(0, -5, 0)
	p.angular_velocity_max = 300.0
	p.scale_amount_curve = _courbe
	p.color = coul
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.position = ici
	m.add_child(p)
	p.emitting = true
	p.finished.connect(p.queue_free)


func _physics_process(dt: float) -> void:
	_t += dt
	while _parties < NOMBRE and _t > _parties * 0.17:
		_lance(_parties)
		_parties += 1
	for o in _vols.duplicate():
		o.age += dt
		var n: Node3D = o.noeud
		var v: Vector3 = o.v
		if o.rase:  # Celle-là zigzague au ras du sol.
			v = v.rotated(Vector3.UP, sin(o.age * 9.0 + o.phase) * 5.0 * dt)
			n.position += v * dt
			n.position.y = lerpf(n.position.y, monde.sol_sous(n.global_position) + 1.0 - position.y, 8.0 * dt)
		else:
			v += Vector3(cos(o.age * 14.0 + o.phase), 0.6, sin(o.age * 14.0 + o.phase)) * 16.0 * dt
			n.position += v * dt
		o.v = v
		n.basis = Basis(Quaternion(Vector3.UP, v.normalized()))
		if o.age > o.vie:
			_vols.erase(o)
			_eclate(n.global_position, o.coul, o.rase)
			n.queue_free()
	if _parties >= NOMBRE and _vols.is_empty():
		queue_free()


func _lance(k: int) -> void:
	var coul := Color.from_hsv(fposmod(k * 0.382, 1.0), 0.75, 1.0)
	var n := Amusements.fusee(coul).noeud()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.position = Vector3(randf_range(-2.5, 2.5), 0.5, randf_range(-1.5, 1.5))
	add_child(n)
	var rase := k % 6 == 3
	var a := randf() * TAU
	var v := Vector3(cos(a) * 11.0, 0, sin(a) * 11.0) if rase else Vector3(cos(a) * 4.5, randf_range(17, 24), sin(a) * 4.5)
	_vols.append({"noeud": n, "v": v, "coul": coul, "rase": rase, "age": 0.0, "vie": randf_range(1.0, 1.5), "phase": randf() * TAU})
	Jeu.son("vent", -7.0, randf_range(1.8, 2.6))


func _eclate(ici: Vector3, coul: Color, rase: bool) -> void:
	gerbe(monde, ici, coul, 0.7 if rase else 1.0)
	if not rase:
		gerbe(monde, ici, coul.lightened(0.6), 0.5)
	Jeu.son("boum", -11.0, randf_range(1.3, 1.9))
	if rase:
		monde.frappe_zone(ici, 3.0, 10.0, Vector3.UP * 5.0, false)
		if randf() < 0.5:
			monde.destruction.texte(ici + Vector3.UP * 2.0, "PAF !", coul, 1.3)
