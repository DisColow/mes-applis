class_name Vague
extends Node3D
## L'eau d'un château d'eau : une couronne qui s'étale en épousant le sol et emporte ce qu'elle rencontre, puis une flaque.

const COTES := 44
const LOIN := 19.0
const DUREE := 1.7
const EAU := Color(0.2, 0.62, 0.98)
const ECUME := Color(0.9, 0.98, 1.0)

var monde: Node
var _t := 0.0
var _r := 0.5
var _eau := MeshInstance3D.new()
var _flaque := MeshInstance3D.new()
var _mouilles := {}


func _ready() -> void:
	for n: MeshInstance3D in [_eau, _flaque]:
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
	var d: Destruction = monde.destruction
	for k in 24:
		var a := randf() * TAU
		d.debris(global_position + Vector3(cos(a), randf_range(0.5, 3.0), sin(a)) * 1.5, EAU.lightened(randf() * 0.4), Vector3(cos(a) * 9.0, randf_range(5, 12), sin(a) * 9.0))
	d.poussiere(global_position + Vector3.UP, 4.5, Color(0.6, 0.85, 1.0))
	d.texte(global_position + Vector3.UP * 5.0, "SPLAAAASH !", Color(0.4, 0.8, 1.0), 3.2)
	monde.secousse(global_position, 0.9)
	Jeu.son("boum", 2.0, 0.55)
	Jeu.son("vent", 2.0, 0.6)


func _physics_process(dt: float) -> void:
	_t += dt
	if _t < DUREE:
		var u := _t / DUREE
		_r = lerpf(1.0, LOIN, 1.0 - (1.0 - u) * (1.0 - u))
		_dessine(u)
		_emporte()
	elif _eau.visible:
		_eau.visible = false
	if _t > 12.0:
		_flaque.scale = Vector3.ONE * maxf(0.01, 1.0 - (_t - 12.0) / 2.0)
		if _t > 14.0:
			queue_free()


func _dessine(u: float) -> void:
	var f := Formes.new()
	var plat := Formes.new()
	var haut := 2.6 * (1.0 - u) + 0.12
	var prof := lerpf(2.4, 1.2, u)
	var c := global_position
	var rangs: Array[PackedVector3Array] = [PackedVector3Array(), PackedVector3Array(), PackedVector3Array(), PackedVector3Array()]
	for k in COTES + 1:
		var a := (k % COTES) * TAU / COTES
		var r := _r + 0.35 * sin(a * 7.0 + _t * 9.0)
		var o: Array[float] = [r, r - prof * 0.35, r - prof, r * 0.8]
		for j in 4:
			var p := Vector3(cos(a) * o[j], 0, sin(a) * o[j])
			var h: float = monde.sol_sous(c + p) - c.y
			rangs[j].append(p + Vector3.UP * (h + [0.02, haut * (0.85 + 0.15 * sin(a * 11.0 + _t * 14.0)), 0.02, 0.1][j]))
	for k in COTES:
		for j in 2:
			var teinte := ECUME if j == 0 else EAU
			f.triangle(rangs[j][k], rangs[j][k + 1], rangs[j + 1][k], teinte)
			f.triangle(rangs[j][k + 1], rangs[j + 1][k + 1], rangs[j + 1][k], teinte)
		plat.triangle(rangs[3][k], rangs[3][k + 1], Vector3.UP * 0.12, EAU.lightened(0.15 if k % 5 else 0.4))
	_eau.mesh = f.maillage(false)
	if u < 0.75:  # La flaque reste plus petite que la vague.
		_flaque.mesh = plat.maillage(false)


func _emporte() -> void:
	var c := global_position
	var dedans := func(p: Vector3) -> bool: return not p.y > c.y + 4.0 and Vector2(p.x - c.x, p.z - c.z).length() < _r + 0.5
	for e: Ennemi in monde.ennemis.duplicate():
		if not e.vole and not _mouilles.has(e.get_instance_id()) and dedans.call(e.global_position):
			_mouilles[e.get_instance_id()] = true
			e.encaisse(12.0, _dehors(e.global_position) * 11.0 + Vector3.UP * 6.0)
	for x in monde.habitants:
		if not _mouilles.has(x.get_instance_id()) and dedans.call(x.global_position):
			_mouilles[x.get_instance_id()] = true
			x.bouscule()
	for o: Objet in monde.objets.duplicate():
		if not o._parti and not o.explosif and not _mouilles.has(o.get_instance_id()) and dedans.call(o.global_position):
			_mouilles[o.get_instance_id()] = true
			o.encaisse(6.0, _dehors(o.global_position) * 9.0, monde)
	var h: Heros = monde.heros
	if not _mouilles.has(h.get_instance_id()) and dedans.call(h.global_position) and h.is_on_floor():
		_mouilles[h.get_instance_id()] = true
		h.projette(_dehors(h.global_position) * 9.0 + Vector3.UP * 7.0)
	for s: Surprise in monde.surprises:  # De quoi faire tomber un domino.
		if s.quoi in ["dominos", "bowling"] and not _mouilles.has(s.get_instance_id()):
			var p := c + _dehors(s.global_position) * _r
			if s.frappe(p + Vector3.UP, 1.5, _dehors(s.global_position) * 8.0) > 0:
				_mouilles[s.get_instance_id()] = true


func _dehors(p: Vector3) -> Vector3:
	var d := Vector3(p.x - global_position.x, 0, p.z - global_position.z)
	return d.normalized() if d.length() > 0.1 else Vector3.RIGHT
