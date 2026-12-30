class_name Champ
extends Node3D
## Le champ de blé où l'armée de NORMA défile, dans le récit de Josette. Il n'est nulle part dans le jeu : c'est un décor
## de cinéma, posé loin sous la carte, qui n'existe que le temps d'un plan. Rien de la vraie carte ne peut donc le gêner.

const OU := Vector3(3000, -1500, 0)
const COTE := 480.0
const PAS := 6.0
const N := 80
const COMBIEN := [18, 24, 36]  ## Régiments, selon le réglage des débris.
const PAR_RANG := 6
const ALLURE := 2.6
const BLES := 6500

var total := 0
var avance := 0.0  ## Le chemin fait par l'armée.
var _rangs: Array[Node3D] = []
var _chars: Array[Node3D] = []


## Une crête barre l'horizon : on entend l'armée avant de la voir.
static func hauteur(x: float, z: float) -> float:
	return 5.2 * exp(-pow((z + 34.0) / 17.0, 2.0)) + 1.3 * sin(x * 0.031 + 1.0) * sin(z * 0.024) + 26.0 * smoothstep(110.0, 230.0, absf(x) - 0.12 * z)


func sol(x: float, z: float, haut := 0.0) -> Vector3:
	return Vector3(x, hauteur(x, z) + haut, z)


func _ready() -> void:
	position = OU
	_ciel()
	_terre()
	_ble()
	_decor()
	_armee()


## Son ciel à lui : dehors, il n'y a que la cave.
func _ciel() -> void:
	var g := Gradient.new()
	g.offsets = PackedFloat32Array([0.0, 0.36, 0.5, 0.58])
	g.colors = PackedColorArray([Color(0.3, 0.62, 0.93), Color(0.56, 0.82, 0.98), Color(1.0, 0.9, 0.66), Color(1.0, 0.86, 0.6)])
	var t := GradientTexture2D.new()
	t.gradient = g
	t.fill_from = Vector2(0, 0)
	t.fill_to = Vector2(0, 1)
	t.width = 4
	t.height = 256
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.disable_fog = true
	mat.albedo_texture = t
	var s := SphereMesh.new()
	s.radius = 365.0  # La caméra ne voit pas au-delà de 420.
	s.height = 730.0
	s.flip_faces = true
	s.material = mat
	var n := MeshInstance3D.new()
	n.mesh = s
	n.position.z = -10.0
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	var f := Formes.new().lisse()
	for k in 7:
		var a := -PI / 2 + (k - 3) * 0.33
		var c := Vector3(cos(a) * 300.0, 74.0 + 26.0 * (k * 5 % 3), sin(a) * 300.0 - 10.0)
		for b: Array in [[0.0, 0.0, 15.0], [17.0, -3.0, 10.0], [-16.0, -2.0, 11.0], [7.0, 7.0, 10.0]]:
			f.boule(Vector3(b[2] * 1.4, b[2] * 0.62, b[2]), c + Basis(Vector3.UP, -a - PI / 2) * Vector3(b[0], b[1], 0), Color(1.0, 0.98, 0.93), 9, 6)
	var nuages := f.noeud(false)
	var blanc := mat.duplicate() as StandardMaterial3D
	blanc.albedo_texture = null
	blanc.vertex_color_use_as_albedo = true
	nuages.material_override = blanc
	nuages.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(nuages)


## Des bandes de blé, coupé ou pas, jusqu'aux collines.
func _terre() -> void:
	var f := Formes.new()
	var or_ := Color(0.98, 0.76, 0.3)
	var teinte := func(x: float, z: float) -> Color:
		if absf(x) - 0.12 * z > 118.0:
			return Color(0.56, 0.78, 0.36, 1.0)
		var bande := int(floorf((x + 0.25 * z + 400.0) / 21.0)) % 3
		return Color([or_, or_.lightened(0.18), Color(0.93, 0.66, 0.27)][bande], 0.0)
	for i in N:
		for j in N:
			var x := -COTE * 0.5 + i * PAS
			var z := COTE * 0.25 - (j + 1) * PAS
			var c: Color = teinte.call(x, z)
			var p: Array[Vector3] = []
			var n: Array[Vector3] = []
			for d: Vector2 in [Vector2(0, 0), Vector2(PAS, 0), Vector2(PAS, PAS), Vector2(0, PAS)]:
				p.append(sol(x + d.x, z + d.y))
				n.append(Vector3(hauteur(x + d.x - 1, z + d.y) - hauteur(x + d.x + 1, z + d.y), 2.0, hauteur(x + d.x, z + d.y - 1) - hauteur(x + d.x, z + d.y + 1)).normalized())
			for t: Array in [[0, 1, 2], [0, 2, 3]]:
				f.lisse3([p[t[0]], p[t[1]], p[t[2]]], [n[t[0]], n[t[1]], n[t[2]]], [c, c, c])
	var m := f.noeud(false)
	m.material_override = Formes.materiau_sol()
	add_child(m)


func _ble() -> void:
	var hasard := RandomNumberGenerator.new()
	hasard.seed = 5
	var f := Formes.new()
	for k in 5:
		var a := k * 2.4
		var pied := Vector3(cos(a), 0, sin(a)) * 0.2
		var haut := pied * 1.7 + Vector3.UP * (0.8 + 0.09 * k)
		var l := Vector3(-sin(a), 0, cos(a)) * 0.035
		f.lisse3([pied - l, haut, pied + l], [Vector3.UP, Vector3.UP, Vector3.UP], [Color(0.8, 0.62, 0.25), Color(0.95, 0.76, 0.34), Color(0.8, 0.62, 0.25)])
		f.boule(Vector3(0.06, 0.17, 0.06), haut + Vector3.UP * 0.1, Color(1.0, 0.82, 0.38), 4, 2)
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = f.maillage(false)
	mm.instance_count = BLES
	for k in BLES:
		var loin := pow(hasard.randf(), 0.75)
		var x := hasard.randf_range(-1, 1) * lerpf(16.0, 75.0, loin)
		var z := lerpf(9.0, -52.0, loin)
		if Vector2(x, z).distance_to(Vector2(0, 6.5)) < 2.4:  # Un creux pour la caméra.
			x += 5.0
		mm.set_instance_transform(k, Transform3D(Basis(Vector3.UP, hasard.randf() * TAU).scaled(Vector3.ONE * hasard.randf_range(0.8, 1.2)), sol(x, z)))
		mm.set_instance_color(k, Color.WHITE.darkened(hasard.randf() * 0.12))
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)


## Des coquelicots, un épouvantail, une ferme et des arbres au loin.
func _decor() -> void:
	var f := Formes.new()
	var hasard := RandomNumberGenerator.new()
	hasard.seed = 3
	for k in 46:
		var p := sol(hasard.randf_range(-13, 13), hasard.randf_range(-12, 3.5), hasard.randf_range(0.85, 1.15))
		f.boule(Vector3(0.14, 0.09, 0.14), p, Color(0.95, 0.24, 0.2), 6, 3).boule(Vector3.ONE * 0.05, p + Vector3.UP * 0.07, Color(0.15, 0.1, 0.16), 4, 3)
	var e := sol(-6.6, -13.0)
	var toile := Color(0.95, 0.84, 0.6)
	f.boite(Vector3(0.14, 3.0, 0.14), e + Vector3(0, 1.5, 0), Color(0.5, 0.33, 0.22)).boite(Vector3(2.5, 0.12, 0.12), e + Vector3(0, 2.15, 0), Color(0.5, 0.33, 0.22), Vector3(0, 0, 0.07))
	f.boite(Vector3(0.85, 1.05, 0.34), e + Vector3(0, 1.75, 0), Color(0.82, 0.3, 0.26)).boite(Vector3(1.9, 0.36, 0.3), e + Vector3(0, 2.13, 0), Color(0.82, 0.3, 0.26), Vector3(0, 0, 0.07))
	f.lisse().boule(Vector3(0.36, 0.4, 0.36), e + Vector3(0, 2.85, 0), toile, 9, 6).cylindre(0.72, 0.66, 0.07, e + Vector3(0, 3.12, 0), Color(0.86, 0.66, 0.3), Vector3(0.08, 0, 0.1), 10).cylindre(0.36, 0.2, 0.42, e + Vector3(0.02, 3.34, 0), Color(0.86, 0.66, 0.3), Vector3(0.08, 0, 0.1), 9).lisse(false)
	for s: float in [-0.13, 0.13]:
		f.boule(Vector3.ONE * 0.055, e + Vector3(s, 2.92, 0.33), Color(0.12, 0.1, 0.18), 6, 4)
	f.boite(Vector3(0.26, 0.04, 0.05), e + Vector3(0, 2.7, 0.34), Color(0.12, 0.1, 0.18), Vector3(0, 0, 0.12))
	# La ferme.
	var g := sol(-104, -96)
	f.boite(Vector3(16, 8, 11), g + Vector3(0, 4, 0), Color(0.93, 0.38, 0.3))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(17.4, 0.6, 7.6), g + Vector3(0, 9.8, 3.0 * s), Color(1.0, 0.95, 0.82), Vector3(0.62 * s, 0, 0))
	f.boite(Vector3(5, 5.4, 0.3), g + Vector3(0, 2.7, 5.6), Color(1.0, 0.95, 0.82))
	f.lisse().cylindre(3.6, 3.6, 15, g + Vector3(14, 7.5, 0), Color(0.72, 0.8, 0.84), Vector3.ZERO, 12).boule(Vector3(3.6, 2.4, 3.6), g + Vector3(14, 15, 0), Color(0.9, 0.36, 0.3), 12, 6)
	add_child(f.noeud())
	for lot in 2:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = Modeles.de_foret(["arbre", "sapin"][lot])
		mm.instance_count = 46
		for k in mm.instance_count:
			var s := -1.0 if k % 2 else 1.0
			var z := hasard.randf_range(-300, -20)
			var x := s * (hasard.randf_range(122, 190) + 0.12 * z)
			mm.set_instance_transform(k, Transform3D(Basis(Vector3.UP, hasard.randf() * TAU).scaled(Vector3.ONE * hasard.randf_range(1.3, 2.2)), sol(x, z)))
			mm.set_instance_color(k, Modeles.NUANCES[["arbre", "sapin"][lot]][k % 4])
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		add_child(n)


## Les mêmes régiments que dans la bataille : un dessin par régiment, et le pas est donné par la carte graphique.
func _armee() -> void:
	var relief := PackedFloat32Array()
	for j in N + 1:
		for i in N + 1:
			relief.append(hauteur(-COTE * 0.5 + i * PAS, COTE * 0.25 - j * PAS))
	var carte := ImageTexture.create_from_image(Image.create_from_data(N + 1, N + 1, false, Image.FORMAT_RF, relief.to_byte_array()))
	var mat := ShaderMaterial.new()
	mat.shader = load("res://scripts/soldat.gdshader")
	var trait_ := ShaderMaterial.new()
	trait_.shader = load("res://ombrages/trait_soldat.gdshader")
	for m: ShaderMaterial in [mat, trait_]:
		m.set_shader_parameter("relief", carte)
		m.set_shader_parameter("origine", Vector2(OU.x - COTE * 0.5, OU.z + COTE * 0.25))
		m.set_shader_parameter("pas", PAS)
		m.set_shader_parameter("cases", float(N))
		m.set_shader_parameter("figurine", 1.0 if Figurine.active() else 0.0)
	mat.next_pass = trait_ if Jeu.reglages.trait_ else null
	var maille := Armee.maillage(Figurine.active())
	var files := Armee.FILES
	var rangs := Armee.RANGS
	for k: int in COMBIEN[Jeu.reglages.debris]:
		var r := Node3D.new()
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_custom_data = true
		mm.use_colors = true
		mm.mesh = maille
		mm.instance_count = files * rangs
		for i in files * rangs:
			mm.set_instance_transform(i, Transform3D(Basis(Vector3.UP, PI), Vector3((i % files - (files - 1) * 0.5) * Armee.ECART, 0, (i / files - (rangs - 1) * 0.5) * Armee.ECART * 1.15)))
			mm.set_instance_color(i, Color.WHITE)
			mm.set_instance_custom_data(i, Color(fposmod(i * 0.618, 1.0) * 0.12, 1.0, fposmod(i * 0.377, 1.0), 0))
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = mat
		n.custom_aabb = AABB(Vector3(-14, -8, -9), Vector3(28, 70, 18))
		r.add_child(n)
		r.add_child(_etendard(Armee.NOMS[k % Armee.NOMS.size()]))
		r.position = Vector3((k % PAR_RANG - (PAR_RANG - 1) * 0.5) * 27.0, 0, -46.0 - (k / PAR_RANG) * 21.0)
		add_child(r)
		_rangs.append(r)
		total += files * rangs
	for k in 4:
		var n := Node3D.new()
		n.position = Vector3((k - 1.5) * 27.0, 0, -36.0)
		n.rotation.y = PI
		for quoi: String in ["CHAR", "CLE"]:
			var m := MeshInstance3D.new()
			m.mesh = Ennemi.maillage(quoi)
			n.add_child(m)
			if quoi == "CLE":
				m.position = Vector3(0, 0.9, 1.96)
				m.create_tween().set_loops().tween_property(m, "rotation:z", TAU, 1.4).as_relative()
		add_child(n)
		_chars.append(n)
	for p: Array in [[-62, 40, -120], [-16, 54, -190], [40, 38, -140], [86, 56, -200], [6, 66, -255]]:
		var d := Dirigeable.new()
		d.position = Vector3(p[0], p[1], p[2])
		d.vitesse = Vector3(0, 0, 6.0)
		d.rotation.y = PI
		add_child(d)
	_marche(0.0)


static func _etendard(nom: String) -> Node3D:
	var n := Formes.new().cylindre(0.07, 0.07, 5.4, Vector3(0, 2.7, 0), Color(0.5, 0.35, 0.22), Vector3.ZERO, 5) \
		.boite(Vector3(4.6, 1.1, 0.06), Vector3(0, 4.9, 0), Color(0.88, 0.22, 0.22)).noeud()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var l := Label3D.new()
	l.text = nom
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 64
	l.outline_size = 0
	l.pixel_size = 0.0085 if nom.length() < 16 else 0.0062
	l.position = Vector3(0, 4.9, 0.05)
	n.add_child(l)
	return n


func _marche(dt: float) -> void:
	var d := dt * ALLURE * Cinema.allure
	avance += d
	for r in _rangs:
		r.position.z += d
		(r.get_child(1) as Node3D).position.y = hauteur(r.position.x, r.position.z)
	for c in _chars:
		c.position.z += d
		c.position.y = hauteur(c.position.x, c.position.z)
		c.rotation.x = atan2(hauteur(c.position.x, c.position.z + 1.5) - hauteur(c.position.x, c.position.z - 1.5), 3.0)


func _process(dt: float) -> void:
	_marche(dt)
