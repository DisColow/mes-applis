class_name Cachettes
extends Node3D
## Ce qui bouche la vue à Morneville, pour ne pas dessiner ce qu'il y a derrière (occlusion culling de Godot) : une
## boîte par tour, un pan par plancher. Rien d'autre ne doit prévenir ce nœud : il compare les blocs encore debout
## avant chaque image, donc coups, chutes et sauvegardes rechargées sont suivis de la même façon.
##
## Au passage, une tour intacte fait son ombre avec une simple boîte : même ombre, des milliers de triangles en moins.
##
## Dans le doute, on ne cache rien : une tour trouée ne bouche plus que par ses étages intacts, une tour qui bouge ou
## un plancher qui tombe ne bouche plus du tout.

const MARGE := 0.4  ## La boîte est plus petite que la tour, sinon la tour se cacherait elle-même.
const MIN_COUCHES := 2

var ville: Node  ## La VilleGrise.
var active := true  ## Pour comparer avec et sans, dans les essais.
var ombres_simples := true
var _tours: Array[Dictionary] = []  ## {b, occ, boite, vu, de, aabb, ombre}
var _sols: Array[Dictionary] = []  ## {e, occ, vu}


func _ready() -> void:
	process_priority = 1000  # Après tout le monde, juste avant l'image.
	process_mode = PROCESS_MODE_ALWAYS
	for b: Batiment in ville.batiments:
		if b.nom in ville.salles:
			continue  # On y entre : la vue passe par les portes.
		var boite := BoxOccluder3D.new()
		_tours.append({"b": b, "occ": _pose(boite), "boite": boite, "vu": -1, "plein": false, "de": b.position, "aabb": AABB(), "ombre": _ombre(b)})
	for e: Etage in ville.etages:
		_sols.append({"e": e, "occ": _pose(ArrayOccluder3D.new()), "vu": -1})


func _exit_tree() -> void:
	get_viewport().use_occlusion_culling = false


func _pose(o: Occluder3D) -> OccluderInstance3D:
	var n := OccluderInstance3D.new()
	n.occluder = o
	add_child(n)
	return n


## Un pavé invisible qui ne fait que de l'ombre. Il est posé dans la tour : il tombe avec elle.
func _ombre(b: Batiment) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = BoxMesh.new()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_SHADOWS_ONLY
	n.visible = false
	b.add_child(n)
	return n


func _simplifie_ombre(t: Dictionary) -> void:
	var b: Batiment = t.b
	var simple: bool = ombres_simples and t.plein
	if t.ombre.visible == simple:
		return
	t.ombre.visible = simple
	b.murs().cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF if simple else GeometryInstance3D.SHADOW_CASTING_SETTING_ON


func _process(_dt: float) -> void:
	for t in _tours:
		var b: Batiment = t.b
		if b.restants != t.vu:
			t.vu = b.restants
			_mesure(t)
		_simplifie_ombre(t)
		if t.occ.visible and b.position != t.de:
			t.occ.visible = false
	for s in _sols:
		var e: Etage = s.e
		var vu := e.dalles_restantes if e.tient() else 0
		if vu != s.vu:
			s.vu = vu
			_pave(s)
	var cam := get_viewport().get_camera_3d()
	get_viewport().use_occlusion_culling = active and cam != null and not _dans_un_mur(cam.global_position)


## Une caméra de cinéma peut traverser une tour : de l'intérieur, la boîte cacherait tout.
func _dans_un_mur(p: Vector3) -> bool:
	for t in _tours:
		if t.occ.visible and t.aabb.has_point(p):
			return true
	return false


## La plus haute pile de couches dont le tour est complet.
func _mesure(t: Dictionary) -> void:
	var b: Batiment = t.b
	t.occ.visible = false
	t.plein = false
	if b.restants == 0 or b.position != t.de:
		return
	var l := b.taille.x
	var p := b.taille.z
	var murs := PackedInt32Array()
	murs.resize(b.taille.y)
	for i in b.cases.size():
		var c := b.cases[i]
		if b.vivants[i] and c.y < b.taille.y and (c.x == 0 or c.x == l - 1 or c.z == 0 or c.z == p - 1):
			murs[c.y] += 1
	var plein := 2 * (l + p) - 4
	var debut := 0
	var bas := 0
	var n := 0
	for y in b.taille.y + 1:
		if y == b.taille.y or murs[y] < plein:
			if y - debut > n:
				n = y - debut
				bas = debut
			debut = y + 1
	if n < MIN_COUCHES:
		return
	var s := Vector3(l * b.cote - 2.0 * MARGE, n * b.cote - 2.0 * MARGE, p * b.cote - 2.0 * MARGE)
	t.boite.size = s
	# Seule la rangée de la porte peut manquer. Avec une antenne, la boîte ferait trop peu d'ombre.
	t.plein = b.restants == b.total and bas <= 1 and (bas + n == b.taille.y or murs[bas + n] == 0) and not "Direction" in b.nom
	(t.ombre.mesh as BoxMesh).size = Vector3(l * b.cote, (bas + n) * b.cote, p * b.cote) - Vector3.ONE * 0.04
	t.ombre.position.y = (bas + n) * b.cote * 0.5
	t.occ.position = b.position + Vector3(0, (bas + n * 0.5) * b.cote, 0)
	t.aabb = AABB(t.occ.position - s * 0.5, s).grow(0.3)
	t.occ.visible = true


## Un pan par rangée de dalles d'affilée, au cœur du plancher.
func _pave(s: Dictionary) -> void:
	var e: Etage = s.e
	s.occ.visible = s.vu > 0
	if s.vu == 0:
		return
	var points := PackedVector3Array()
	var faces := PackedInt32Array()
	var y := e.y - Etage.EP * 0.5
	for j in e.nz:
		var debut := -1
		for i in e.nx + 1:
			var la := i < e.nx and e._vivantes[j * e.nx + i] == 1
			if la and debut < 0:
				debut = i
			elif not la and debut >= 0:
				var k := points.size()
				for q: Vector2 in [Vector2(debut, j), Vector2(i, j), Vector2(i, j + 1), Vector2(debut, j + 1)]:
					points.append(Vector3(e.x0 + q.x * Etage.T, y, e.z0 - q.y * Etage.T))
				faces.append_array(PackedInt32Array([k, k + 1, k + 2, k, k + 2, k + 3]))
				debut = -1
	(s.occ.occluder as ArrayOccluder3D).set_arrays(points, faces)
