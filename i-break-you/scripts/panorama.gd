class_name Panorama
extends MeshInstance3D
## Toute la région en un seul dessin, au-delà de ce que la caméra voit : montagnes, contrées et repères géants, dans des couleurs
## de plus en plus pâles (voir ombrages/lointain_region.gdshader). Du haut du mont, on embrasse tout.

const MAILLE := 3  ## Une case du panorama pour trois du relief.
const LUMIERE := Color(1.04, 0.98, 0.86)
const OMBRE := Color(0.62, 0.6, 0.86)

var monde: Monde
static var _maille: ArrayMesh


func _ready() -> void:
	if _maille == null or Carte.edition:
		_maille = _dessine()
	mesh = _maille
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/lointain_region.gdshader")
	m.set_shader_parameter("brume", monde.ambiance.fog_light_color)
	material_override = m
	cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	custom_aabb = AABB(Vector3(-2000, -500, -2000), Vector3(4000, 1500, 4000))


func _process(_dt: float) -> void:
	visible = monde.camera.sous_l_eau < 0.5


static func eclaire(c: Color, n: Vector3) -> Color:
	return c * OMBRE.lerp(LUMIERE, smoothstep(0.25, 0.6, n.dot(Monde.SOLEIL.normalized())))


func _dessine() -> ArrayMesh:
	var s := PackedVector3Array()
	var c := PackedColorArray()
	var uv := PackedVector2Array()
	var rangs := PackedInt32Array()
	var ni := (Relief.NX - 1) / MAILLE + 1
	var nj := (Relief.NZ - 1) / MAILLE + 1
	for j in nj:
		for i in ni:
			var a := i * MAILLE
			var b := j * MAILLE
			var x := Relief.X0 + a * Relief.PAS
			var z := Plaine.Z0 - b * Relief.PAS
			var y := Relief.a(a, b)
			var n := Vector3(Relief.a(a - 1, b) - Relief.a(a + 1, b), 10.0, Relief.a(a, b + 1) - Relief.a(a, b - 1)).normalized()
			s.append(Vector3(x, y - 1.0, z))
			c.append(eclaire(monde.plaine.couleur(x, y, z, n.y) if x > Plaine.X0 else Monde.teinte_decor(x, y, z, n.y), n))
			uv.append(Vector2.ZERO)
			if i < ni - 1 and j < nj - 1:
				var k := j * ni + i
				rangs.append_array([k, k + ni, k + ni + 1, k, k + ni + 1, k + 1])
	for r: Array in Contrees.silhouettes():  # [maillage, où, couleur unie ou rien]
		var t: Transform3D = r[1]
		var m: Array = (r[0] as Mesh).surface_get_arrays(0)
		var de := s.size()
		for k in (m[Mesh.ARRAY_VERTEX] as PackedVector3Array).size():
			s.append(t * (m[Mesh.ARRAY_VERTEX][k] as Vector3))
			c.append(eclaire(m[Mesh.ARRAY_COLOR][k], (t.basis * (m[Mesh.ARRAY_NORMAL][k] as Vector3)).normalized()))
			uv.append(Vector2(t.origin.x, t.origin.z))
		var ix: Variant = m[Mesh.ARRAY_INDEX]
		if ix == null:
			rangs.append_array(range(de, s.size()))
		else:
			for q: int in ix:
				rangs.append(de + q)
	var t := []
	t.resize(Mesh.ARRAY_MAX)
	t[Mesh.ARRAY_VERTEX] = s
	t[Mesh.ARRAY_COLOR] = c
	t[Mesh.ARRAY_TEX_UV2] = uv
	t[Mesh.ARRAY_INDEX] = rangs
	var fin := ArrayMesh.new()
	fin.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, t)
	return fin
