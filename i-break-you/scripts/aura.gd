class_name Aura
extends MeshInstance3D
## L'aura du sprint : tant qu'on la voit devant lui, il casse ce qu'il touche. Sans elle, courir ne casse rien.
## Bleue, elle emporte le décor ; dorée, les murs aussi (Tête dure) ; rouge, n'importe quel bâtiment (sprint au dernier rang).

const PRETE := 0.85  ## Part du sprint à partir de laquelle elle est là.
const BLEUE := Color(0.55, 0.9, 1.0)
const DOREE := Color(1.0, 0.78, 0.25)
const ARDENTE := Color(1.0, 0.36, 0.2)

var h: Heros
var active := false
var _mat := ShaderMaterial.new()
var _vue := 0.0
var _repos := 0.0
var _mot := 0.0


func _ready() -> void:
	var s := SphereMesh.new()
	s.radius = 1.0
	s.height = 1.0
	s.is_hemisphere = true
	s.radial_segments = 28
	s.rings = 8
	# Le dôme est tourné vers l'avant (-Z).
	var a := s.get_mesh_arrays()
	var tourne := Basis(Vector3.RIGHT, -PI / 2)
	for canal: int in [Mesh.ARRAY_VERTEX, Mesh.ARRAY_NORMAL]:
		var l: PackedVector3Array = a[canal]
		for i in l.size():
			l[i] = tourne * l[i]
		a[canal] = l
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	mesh = m
	_mat.shader = load("res://ombrages/aura.gdshader")
	material_override = _mat
	cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	visible = false


func murs() -> bool:
	return h.acro.sait(Acrobaties.A.TETE) or h.acro.fend_tout()


## À chaque pas de physique : casse ce qui est juste devant.
func avance(dt: float) -> void:
	_repos -= dt
	_mot -= dt
	var avant := active
	active = h.sprint > PRETE and not h.sobre and not h.envol.vole and not h.planche.active and h._roule < 0.0 and h._pouvoir < 0 and not h.grimpe.accroche()
	if active and not avant:
		Jeu.son("vent", 1.0, 1.3)
		Jeu.vibre(25)
	if not active or _repos > 0.0:
		return
	var v := Vector3(h.velocity.x, 0, h.velocity.z)
	if v.length() < 6.0:
		return
	var d := v.normalized()
	var ici := h.position + d * 1.2 + Vector3.UP * 0.9
	for o: Objet in h.monde.objets.duplicate():
		if not o._parti and o.loin_de(ici) < 1.5:
			o.encaisse(h.degats(h.monde.niveau) * 1.5, v * 0.7 + Vector3.UP * 3.0, h.monde)
			_repos = 0.1
			h.monde.secousse(ici, 0.2)
			Jeu.vibre(20)
	if murs():
		h.acro.enfonce(d, v.length())


func _process(dt: float) -> void:
	_vue = lerpf(_vue, 1.0 if active else 0.0, 1.0 - exp(-(14.0 if active else 9.0) * dt))
	visible = _vue > 0.02
	if not visible:
		return
	var e := Puissance.echelle(h.monde.niveau)
	var bat := 1.0 + 0.04 * sin(Time.get_ticks_msec() * 0.03)
	var c := ARDENTE if h.acro.fend_tout() else (DOREE if murs() else BLEUE)
	_mat.set_shader_parameter("teinte", c)
	_mat.set_shader_parameter("force", _vue)
	var large: float = (1.75 + 0.4 * (h._gab.bras - 1.0)) * e * bat
	basis = Basis(Vector3.UP, h._cap).scaled_local(Vector3(large, 1.7 * e * bat, 2.5 * e) * (1.6 - 0.6 * _vue))
	position = h.vue() - h.position + Vector3.UP * 1.05 * e - h.avant() * 0.5 * e
