class_name Balayage
extends MeshInstance3D
## Le trait de vitesse d'un coup horizontal : un croissant blanc qui suit l'arme, puis s'efface.

const PAS := 14

var _sens := 1
var _rayon := 2.0
var _duree := 0.4
var _t := -1.0
var _matiere := StandardMaterial3D.new()


func _ready() -> void:
	mesh = ImmediateMesh.new()
	cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	position.y = 0.85
	visible = false
	_matiere.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	_matiere.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	_matiere.cull_mode = BaseMaterial3D.CULL_DISABLED
	_matiere.vertex_color_use_as_albedo = true


func part(sens: int, rayon: float, duree: float) -> void:
	_sens = sens
	_rayon = rayon
	_duree = duree
	_t = 0.0
	visible = true


func _process(dt: float) -> void:
	if _t < 0.0:
		return
	_t += dt / _duree
	var m: ImmediateMesh = mesh
	m.clear_surfaces()
	if _t > 1.3:
		_t = -1.0
		visible = false
		return
	var tete := lerpf(-1.0, 1.0, smoothstep(0.2, 0.65, _t))
	var queue := lerpf(-1.0, 1.0, smoothstep(0.45, 1.2, _t))
	if tete - queue < 0.02:
		return
	m.surface_begin(Mesh.PRIMITIVE_TRIANGLE_STRIP, _matiere)
	for k in PAS + 1:
		var f := float(k) / PAS
		var angle := lerpf(queue, tete, f) * Heros.DEMI_FAUCHE * _sens
		var d := Vector3(sin(angle), 0, -cos(angle))
		var c := Color(0.85, 0.97, 1.0).lerp(Color.WHITE, f)
		c.a = 0.85 * f * (1.0 - smoothstep(0.8, 1.3, _t))
		m.surface_set_color(c)
		m.surface_add_vertex(d * _rayon)
		m.surface_set_color(c)
		m.surface_add_vertex(d * _rayon * (1.0 - 0.38 * f))
	m.surface_end()
