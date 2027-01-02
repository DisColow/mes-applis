class_name Finesse
extends Node
## Ne dessine de près que ce qui est près. À chaque image, selon la distance à la caméra :
##   un bâtiment lointain perd les joints de ses briques et ses rangées de tuiles (voir Batiment.finesse) ;
##   tout ce qui est loin perd son trait d'encre, déjà effacé par ombrages/trait.gdshaderinc, et qui coûte la moitié ;
##   les petites choses ne sont plus dessinées du tout ;
##   les petits décors d'une maison intacte ne font qu'un seul dessin. Au premier coup, chacun redevient lui-même ;
##   une maison intacte fait de l'ombre avec une seule coque très simple, et les petites choses n'en font plus au loin.
## Personne n'a à prévenir ce nœud : il regarde l'état des bâtiments avant chaque image.

const SIMPLE := 90.0  ## Au-delà, les joints des briques font à peine un demi-pixel.
const SANS_TRAIT := 110.0  ## À accorder avec ombrages/trait.gdshaderinc.
const JEU := 6.0  ## Pour ne pas changer d'avis à chaque pas.
const GRAPPE := 120.0  ## En dessous, on prépare d'avance les décors d'un seul tenant.
const OMBRES := 80.0  ## Le soleil n'en dessine pas plus loin (voir Monde).
const TOURNEE := 12  ## Chaque chose est revue toutes les douze images.

var monde: Node
static var active := true  ## Pour comparer avec et sans, dans les essais.
var _choses: Array[Dictionary] = []  ## {n, centre, r, loin}
var _batis := {}  ## Batiment -> {grappe, decors, nombre, niveau}
var _tour := 0
var _pret := 0
static var _noir: StandardMaterial3D


func _ready() -> void:
	process_priority = 1000  # Après tout le monde, juste avant l'image.
	process_mode = PROCESS_MODE_ALWAYS
	var agit: bool = active and not Carte.edition  # Dans l'éditeur, on regarde tout de haut : rien ne doit manquer.
	Formes.trait_au_loin(not agit)
	if not agit:
		set_process(false)
		return
	recense(monde)


## Ce qui est posé dans le monde et dessiné à l'encre.
func recense(n: Node) -> void:
	if n is Heros or n is Ennemi or n is Machine or n is Batiment or n is CanvasItem or n is CanvasLayer or n is Carton:
		return
	if n is GeometryInstance3D:
		_inscrit(n)
	for e in n.get_children():
		recense(e)


func _inscrit(g: GeometryInstance3D) -> void:
	if not (g is MeshInstance3D or g is MultiMeshInstance3D):
		return
	var encre := Formes.materiau()
	if g is MeshInstance3D:
		if g.mesh == null or g.material_override != null and g.material_override != encre:
			return
		if g.material_override == null:
			for s in g.mesh.get_surface_count():
				if g.mesh.surface_get_material(s) != encre:
					return
	elif g.material_override != encre:
		return
	var b := g.get_aabb()
	var r := b.size.length() * 0.5 * g.global_basis.get_scale().x
	if g is MeshInstance3D and g.visibility_range_end == 0.0 and r < 4.0 and r > 0.0:
		g.visibility_range_end = 45.0 + 110.0 * r
	_choses.append({"n": g, "avant": g.material_override, "centre": b.get_center(), "r": r, "loin": false, "ombre": r > 0.0 and r < 2.5 and g.cast_shadow == GeometryInstance3D.SHADOW_CASTING_SETTING_ON})


func _process(_dt: float) -> void:
	var cam := get_viewport().get_camera_3d()
	if cam == null:
		return
	var oeil := cam.global_position
	_tour = (_tour + 1) % TOURNEE
	for k in range(_choses.size() - 1 - _tour, -1, -TOURNEE):
		var c := _choses[k]
		if not is_instance_valid(c.n):
			_choses[k] = _choses[-1]
			_choses.pop_back()
			continue
		var g: GeometryInstance3D = c.n
		var d := oeil.distance_to(g.global_transform * (c.centre as Vector3)) - float(c.r)
		var loin := d > SANS_TRAIT + (0.0 if c.loin else JEU)
		if loin != c.loin:
			c.loin = loin
			g.material_override = Formes.materiau_sans_trait() if loin else c.avant
		if c.ombre:
			g.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if d < 8.0 + 20.0 * float(c.r) else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_pret -= 1
	for b: Variant in monde.batiments:
		if is_instance_valid(b) and b.visible:
			_batiment(b, oeil)


func _batiment(b: Batiment, oeil: Vector3) -> void:
	if not _batis.has(b):
		_batis[b] = {"niveau": 0, "grappe": null, "nombre": -1, "decors": [], "coque": null, "essai": false}
	var e: Dictionary = _batis[b]
	var boite := b.boite_englobante()
	var d := oeil.distance_to(oeil.clamp(boite.position, boite.end))
	var n: int = e.niveau
	while n < 2 and d > [SIMPLE, SANS_TRAIT][n] + JEU:
		n += 1
	while n > 0 and d < [SIMPLE, SANS_TRAIT][n - 1]:
		n -= 1
	if n != e.niveau:
		e.niveau = n
		b.finesse(n)
	if e.coque != null:
		if not b.intact:
			_rend_ombre(b, e)
	elif d < OMBRES and b.intact and not e.essai and _pret <= 0 and (e.grappe or b.surprise or b.decors.size() < 2 or e.nombre >= 0):  # Après la grappe.
		_pret = 2
		_coque(b, e)
	if e.grappe != null:
		if not b.intact or b.decors.size() != e.nombre:
			_defait(e)
		else:
			e.grappe.material_override = Formes.materiau_sans_trait() if n == 2 else null
	elif d < GRAPPE and b.intact and b.surprise == null and b.decors.size() > 1 and e.nombre < 0 and _pret <= 0:
		_pret = 4  # Une maison à la fois.
		_rassemble(b, e)


## Un décor rangé dans la grappe garde sa place et ses enfants (un mot, une ampoule) : seule sa propre forme est cachée.
func _rassemble(b: Batiment, e: Dictionary) -> void:
	e.nombre = b.decors.size()
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	var sommets := PackedVector3Array()
	var normales := PackedVector3Array()
	var couleurs := PackedColorArray()
	var uv := PackedVector2Array()
	var uv2 := PackedVector2Array()
	for d in b.decors:
		# Une grande enseigne se voit de bien plus loin que le reste : elle reste seule.
		if d.tombe or not d.visible or d.tourne or d.gros > 1.8 or d.mesh == null or d.mesh.get_surface_count() != 1 or d.mesh.surface_get_material(0) != Formes.materiau() or d.material_override != null or d.layers != 1:
			continue
		var s := d.mesh.surface_get_arrays(0)
		if s[Mesh.ARRAY_INDEX] != null or s[Mesh.ARRAY_TEX_UV] == null:
			continue
		var t := d.transform
		var base := t.basis.orthonormalized()
		sommets.append_array(t * (s[Mesh.ARRAY_VERTEX] as PackedVector3Array))
		normales.append_array(Transform3D(base) * (s[Mesh.ARRAY_NORMAL] as PackedVector3Array))
		couleurs.append_array(s[Mesh.ARRAY_COLOR])
		var u: PackedVector2Array = s[Mesh.ARRAY_TEX_UV]
		var u2: PackedVector2Array = s[Mesh.ARRAY_TEX_UV2]
		if not base.is_equal_approx(Basis()):  # La direction du trait tourne avec le décor.
			for i in u.size():
				var v := base * Vector3(u[i].x, u[i].y, u2[i].x)
				u[i] = Vector2(v.x, v.y)
				u2[i].x = v.z
		uv.append_array(u)
		uv2.append_array(u2)
		e.decors.append(d)
	if e.decors.size() < 2:
		e.decors.clear()
		return
	a[Mesh.ARRAY_VERTEX] = sommets
	a[Mesh.ARRAY_NORMAL] = normales
	a[Mesh.ARRAY_COLOR] = couleurs
	a[Mesh.ARRAY_TEX_UV] = uv
	a[Mesh.ARRAY_TEX_UV2] = uv2
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	m.surface_set_material(0, Formes.materiau())
	var g := MeshInstance3D.new()
	g.mesh = m
	g.visibility_range_end = 160.0
	b.add_child(g)
	e.grappe = g
	for d: Decor in e.decors:
		d.layers = 0


func _defait(e: Dictionary) -> void:
	e.grappe.queue_free()
	e.grappe.visible = false
	e.grappe = null
	for d: Variant in e.decors:
		if is_instance_valid(d):
			d.layers = 1
	e.decors.clear()


## Une seule forme creuse pour toute son ombre : les faces de dehors de ses blocs, et ses plus gros décors.
func _coque(b: Batiment, e: Dictionary) -> void:
	e.essai = true
	if b.surprise or b.pieds > 0 or not is_equal_approx(b.cote, Batiment.T):
		return
	var pts := PackedVector3Array()
	var droit := {}
	for c: Vector3i in b.blocs:
		var i: int = b.blocs[c]
		if b.genres[i] == Batiment.Genre.CUBE and not b.poses.has(i):
			droit[c] = true
	var m := Batiment.T * 0.5
	for c: Vector3i in b.blocs:
		var i: int = b.blocs[c]
		if not droit.has(c):
			var t := b.pose(i)
			for v: Vector3 in Batiment.formes_loin()[b.genres[i]].surface_get_arrays(0)[Mesh.ARRAY_VERTEX]:
				pts.append(t * v)
			continue
		var o := b.centre_local(i)
		for n in Batiment.VOISINS:
			if droit.has(c + n):
				continue
			var f := Vector3(n)
			var u := Vector3(f.y, f.z, f.x) * m
			var v := f.cross(u)
			var p := o + f * m
			pts.append_array([p - u - v, p + u + v, p + u - v, p - u - v, p - u + v, p + u + v])
	if e.grappe:  # Les petits restent avec la maison : leur ombre ne se voyait pas.
		for d: Decor in e.decors:
			if d.mesh.get_aabb().get_longest_axis_size() > 1.3:
				pts.append_array(d.transform * (d.mesh.surface_get_arrays(0)[Mesh.ARRAY_VERTEX] as PackedVector3Array))
	if pts.is_empty():
		return
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = pts
	var forme := ArrayMesh.new()
	forme.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	if _noir == null:
		_noir = StandardMaterial3D.new()
		_noir.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		_noir.cull_mode = BaseMaterial3D.CULL_DISABLED
	forme.surface_set_material(0, _noir)
	var g := MeshInstance3D.new()
	g.mesh = forme
	g.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_SHADOWS_ONLY
	b.add_child(g)
	e.coque = g
	for n in b.get_children():
		if n is MultiMeshInstance3D and n.multimesh in b._multi and n.cast_shadow == GeometryInstance3D.SHADOW_CASTING_SETTING_ON:
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			n.set_meta("ombre", true)
	if e.grappe:
		e.grappe.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


func _rend_ombre(b: Batiment, e: Dictionary) -> void:
	e.coque.queue_free()
	e.coque.visible = false
	e.coque = null
	for n in b.get_children():
		if n.has_meta("ombre"):
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
