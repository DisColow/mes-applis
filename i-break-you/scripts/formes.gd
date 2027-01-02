class_name Formes
extends RefCounted
## Assemble des formes simples en un seul maillage coloré par sommet, dessiné façon bande dessinée.
## Un personnage entier tient ainsi en quelques appels de dessin.

static var _materiau: ShaderMaterial
static var _sans_trait: ShaderMaterial
static var _trait: ShaderMaterial
static var _sol: ShaderMaterial
static var _taches: ImageTexture

var _sommets := PackedVector3Array()
var _normales := PackedVector3Array()
var _couleurs := PackedColorArray()
var _nappes := PackedVector2Array()  ## Le sable et ce qui est peint sur le sol, voir nappe3 et ombrages/sol.gdshader.
var _fonds := PackedVector2Array()
var _peintes := PackedVector3Array()
var _lisse := false


static func materiau() -> ShaderMaterial:
	if _materiau == null:
		_materiau = ShaderMaterial.new()
		_materiau.shader = load("res://ombrages/bd.gdshader")
		_trait = ShaderMaterial.new()
		_trait.shader = load("res://ombrages/trait.gdshader")
		_trait.render_priority = -100
		regle_trait()
	return _materiau


## Pour les sols, les routes et les montagnes : mêmes aplats, mais pas de contour.
static func materiau_sans_trait() -> ShaderMaterial:
	if _sans_trait == null:
		_sans_trait = ShaderMaterial.new()
		_sans_trait.shader = load("res://ombrages/bd.gdshader")
	return _sans_trait


## L'herbe, les collines et les routes : teintes peintes, ombres des nuages qui passent.
static func materiau_sol() -> ShaderMaterial:
	if _sol == null:
		_sol = ShaderMaterial.new()
		_sol.shader = load("res://ombrages/sol.gdshader")
		_sol.set_shader_parameter("taches", taches())
	return _sol


## Un bruit doux qui se répète, partagé par le sol et l'herbe pour que leurs teintes se confondent.
static func taches() -> ImageTexture:
	if _taches == null:
		var b := FastNoiseLite.new()
		b.seed = 8
		b.frequency = 0.022
		b.fractal_octaves = 3
		var i := b.get_seamless_image(128, 128)
		i.convert(Image.FORMAT_L8)
		i.generate_mipmaps()
		_taches = ImageTexture.create_from_image(i)
	return _taches


## Réglage « Trait d'encre » : le contour double le nombre de triangles à dessiner.
static func regle_trait(actif: bool = Jeu.reglages.trait_) -> void:
	materiau().next_pass = _trait if actif else null


## Dans l'éditeur, le trait reste visible de loin.
static func trait_au_loin(oui: bool) -> void:
	materiau()
	_trait.set_shader_parameter("efface", 0.0 if oui else 1.0)


## Les boules et les cylindres qui suivent seront bien ronds, sans facettes.
func lisse(oui := true) -> Formes:
	_lisse = oui
	return self


## Une forme de base, toute seule et blanche, prête à être teintée.
static func seule(m: PrimitiveMesh) -> ArrayMesh:
	return Formes.new().ajoute(m, Transform3D(), Color.WHITE, 0.0).maillage()


func ajoute(m: PrimitiveMesh, t: Transform3D, coul: Color, variation := 0.05) -> Formes:
	var a := m.get_mesh_arrays()
	var vs: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var idx: PackedInt32Array = a[Mesh.ARRAY_INDEX]
	var ns: PackedVector3Array = a[Mesh.ARRAY_NORMAL]
	var doux := _lisse and not m is BoxMesh
	var bn := t.basis.inverse().transposed()
	for i in range(0, idx.size(), 3):
		var p0 := t * vs[idx[i]]
		var p1 := t * vs[idx[i + 1]]
		var p2 := t * vs[idx[i + 2]]
		var n := (p2 - p0).cross(p1 - p0)
		if n.length_squared() < 1e-12:
			continue
		n = n.normalized()
		# Teinte légèrement différente selon l'orientation : l'aspect « papier plié ».
		var c := coul.lightened(variation * absf(sin(n.x * 7.0 + n.z * 11.0 + n.y * 5.0)))
		for k in 3:
			_sommets.append([p0, p1, p2][k])
			_normales.append((bn * ns[idx[i + k]]).normalized() if doux else n)
			_couleurs.append(coul if doux else c)
	return self


## Une surface venue d'un fichier 3D, d'une seule couleur. Au besoin, seulement ses triangles entre deux hauteurs.
func surface(m: Mesh, rang: int, coul: Color, de := -INF, a_ := INF, monte := 0.0) -> void:
	var a := m.surface_get_arrays(rang)
	var vs: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var ns: PackedVector3Array = a[Mesh.ARRAY_NORMAL]
	var idx: PackedInt32Array = a[Mesh.ARRAY_INDEX] if a[Mesh.ARRAY_INDEX] else PackedInt32Array(range(vs.size()))
	for t in range(0, idx.size(), 3):
		var pied := minf(vs[idx[t]].y, minf(vs[idx[t + 1]].y, vs[idx[t + 2]].y))
		if pied < de or pied >= a_:
			continue
		for i: int in [idx[t], idx[t + 1], idx[t + 2]]:
			_sommets.append(vs[i] + Vector3.UP * monte)
			_normales.append(ns[i])
			_couleurs.append(coul)


## Un maillage déjà coloré, à placer.
func tableau(a: Array, t: Transform3D) -> void:
	var b := t.basis.orthonormalized()
	for v in a[Mesh.ARRAY_VERTEX] as PackedVector3Array:
		_sommets.append(t * v)
	for n in a[Mesh.ARRAY_NORMAL] as PackedVector3Array:
		_normales.append(b * n)
	_couleurs.append_array(a[Mesh.ARRAY_COLOR])


## Triangle libre, dont la face visible est celle d'où l'on voit a, b, c dans le sens horaire.
func triangle(a: Vector3, b: Vector3, c: Vector3, coul: Color) -> void:
	var n := (c - a).cross(b - a).normalized()
	for p: Vector3 in [a, b, c]:
		_sommets.append(p)
		_normales.append(n)
		_couleurs.append(coul)


## Triangle d'une surface lisse : une normale et une couleur par coin.
func lisse3(p: Array[Vector3], n: Array[Vector3], c: Array[Color]) -> void:
	for k in 3:
		_sommets.append(p[k])
		_normales.append(n[k])
		_couleurs.append(c[k])


## Pareil, avec ce qui recouvre l'herbe. `sable` et `peint` viennent de Eau.sable et Carte.couvert : le bord passe là où
## leur poids vaut un demi, au pixel près, sans suivre les cases de la grille.
func nappe3(p: Array[Vector3], n: Array[Vector3], c: Array[Color], sable: Array[Vector2], peint: Array[Color], roche: Array[float] = [0.0, 0.0, 0.0]) -> void:
	_nappes.resize(_sommets.size())  # Ce qui a été posé avant n'est pas recouvert.
	_fonds.resize(_sommets.size())
	_peintes.resize(_sommets.size())
	lisse3(p, n, c)
	for k in 3:
		_nappes.append(Vector2(sable[k].x, peint[k].a))
		_fonds.append(Vector2(sable[k].y, roche[k]))
		_peintes.append(Vector3(peint[k].r, peint[k].g, peint[k].b))


func boite(taille: Vector3, pos: Vector3, coul: Color, rot := Vector3.ZERO) -> Formes:
	var m := BoxMesh.new()
	m.size = taille
	return ajoute(m, Transform3D(Basis.from_euler(rot), pos), coul)


## Un rectangle droit, tourné vers +z ou -z.
func plan(taille: Vector2, pos: Vector3, coul: Color, sens := 1.0) -> Formes:
	var m := QuadMesh.new()
	m.size = taille
	return ajoute(m, Transform3D(Basis() if sens > 0.0 else Basis(Vector3.UP, PI), pos), coul)


func boule(rayon: Vector3, pos: Vector3, coul: Color, cotes := 7, anneaux := 4) -> Formes:
	var m := SphereMesh.new()
	m.radius = 1.0
	m.height = 2.0
	m.radial_segments = maxi(cotes * 2, 14) if _lisse else cotes
	m.rings = maxi(anneaux * 2, 7) if _lisse else anneaux
	return ajoute(m, Transform3D(Basis.from_scale(rayon), pos), coul)


func cylindre(bas: float, haut: float, h: float, pos: Vector3, coul: Color, rot := Vector3.ZERO, cotes := 7) -> Formes:
	var m := CylinderMesh.new()
	m.bottom_radius = bas
	m.top_radius = haut
	m.height = h
	m.radial_segments = maxi(cotes * 2, 14) if _lisse else cotes
	m.rings = 0
	return ajoute(m, Transform3D(Basis.from_euler(rot), pos), coul)


func nombre() -> int:
	return _sommets.size()


func maillage(contour := true) -> ArrayMesh:
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, tableaux(contour), [], {}, 0 if _nappes.is_empty() else Mesh.ARRAY_CUSTOM_RGB_FLOAT << Mesh.ARRAY_FORMAT_CUSTOM0_SHIFT)
	m.surface_set_material(0, materiau() if contour else materiau_sans_trait())
	return m


func tableaux(contour := true) -> Array:
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = _sommets
	a[Mesh.ARRAY_NORMAL] = _normales
	a[Mesh.ARRAY_COLOR] = _couleurs
	if contour:
		_range_contour(a)
	elif not _nappes.is_empty():
		_nappes.resize(_sommets.size())
		_fonds.resize(_sommets.size())
		_peintes.resize(_sommets.size())
		a[Mesh.ARRAY_TEX_UV] = _nappes
		a[Mesh.ARRAY_TEX_UV2] = _fonds
		a[Mesh.ARRAY_CUSTOM0] = _peintes.to_byte_array().to_float32_array()
	return a


## Le trait d'encre gonfle chaque coin dans une seule direction, sinon il se déchire entre les facettes.
## C'est la moyenne des faces qui s'y touchent, chacune comptée une seule fois.
func _range_contour(a: Array) -> void:
	var rang := {}
	var de := PackedInt32Array()
	var faces: Array[PackedVector3Array] = []
	for i in _sommets.size():
		var k := Vector3i((_sommets[i] * 500.0).round())
		var r: int = rang.get(k, -1)
		if r < 0:
			r = faces.size()
			rang[k] = r
			faces.append(PackedVector3Array())
		de.append(r)
		var neuve := true
		for d in faces[r]:
			if d.dot(_normales[i]) > 0.98:
				neuve = false
				break
		if neuve:
			faces[r].append(_normales[i])
	var dirs := PackedVector3Array()
	for f in faces:
		var n := Vector3.ZERO
		for d in f:
			n += d
		dirs.append(n.normalized())
	var uv := PackedVector2Array()
	var uv2 := PackedVector2Array()
	for r in de:
		uv.append(Vector2(dirs[r].x, dirs[r].y))
		uv2.append(Vector2(dirs[r].z, 0))
	a[Mesh.ARRAY_TEX_UV] = uv
	a[Mesh.ARRAY_TEX_UV2] = uv2


func noeud(contour := true) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = maillage(contour)
	return n
