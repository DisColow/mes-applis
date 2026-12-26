class_name Details
extends Node3D
## Les détails des maisons : portes, volets, cheminées, balcons… Dessinés en CAO (voir
## outils/modele_details.py), posés sur les blocs, et qui s'arrachent au moindre coup.
##
## Affichage : un MultiMesh par sorte de pièce pour toute la rue, et la même instance du mur jusqu'au sol.
## Physique : une pièce arrachée prend la place d'un débris (voir Destruction), donc le budget ne bouge pas.

const MODELE := "res://modeles/details.glb"
enum Sorte { PORTE, VOLET, CHEMINEE, BALCON, LUCARNE, BOITE, CROISSANT, POISSON, STORE, JARDINIERE, LANTERNE, GIROUETTE }
const NOMS := ["porte", "volet", "cheminee", "balcon", "lucarne", "boite", "croissant", "poisson", "store", "jardiniere", "lanterne", "girouette"]
const PV := [3.0, 1.0, 5.0, 5.0, 3.0, 1.0, 1.5, 1.5, 2.0, 1.0, 1.0, 1.0]
enum Etat { POSE, DETACHE, TOMBE, VOLE, PARTI }
const T := Batiment.T
const CREME := Color(1.0, 0.95, 0.84)
## Par maison : teinte de la porte, des volets, du store et des bacs à fleurs.
const TEINTES := [
	[Color(0.16, 0.62, 0.56), Color(1.0, 0.95, 0.84), Color(0.16, 0.62, 0.56), Color(1.0, 0.95, 0.84)],
	[Color(0.2, 0.36, 0.75), Color(0.2, 0.36, 0.75), Color(0.9, 0.25, 0.25), Color(1.0, 0.95, 0.84)],
	[Color(0.9, 0.25, 0.25), Color(0.25, 0.65, 0.4), Color(0.25, 0.65, 0.4), Color(0.9, 0.5, 0.25)],
	[Color(1.0, 0.78, 0.2), Color(0.25, 0.3, 0.5), Color(1.0, 0.78, 0.2), Color(0.25, 0.3, 0.5)],
	[Color(0.55, 0.3, 0.65), Color(0.55, 0.3, 0.65), Color(0.2, 0.45, 0.8), Color(1.0, 0.95, 0.84)],
	[Color(0.2, 0.55, 0.8), Color(0.9, 0.35, 0.3), Color(0.9, 0.35, 0.3), Color(0.2, 0.55, 0.8)],
	[Color(1.0, 0.78, 0.2), Color(0.3, 0.7, 0.7), Color(0.3, 0.7, 0.7), Color(0.9, 0.5, 0.25)],
	[Color(0.35, 0.6, 0.3), Color(0.35, 0.6, 0.3), Color(0.9, 0.35, 0.3), Color(1.0, 0.95, 0.84)],
]


class Detail:
	var sorte: int
	var rang: int  ## Dans le MultiMesh de sa sorte.
	var place: Transform3D  ## Dans le monde ; par rapport au pan tant qu'elle tombe avec lui.
	var teinte: Color
	var pv: float
	var etat := Etat.POSE
	var boite: AABB  ## Dans le monde, tant qu'elle est posée.
	var elan := Vector3.ZERO
	var batiment: Batiment
	var bloc := -1


static var _maillages: Array[ArrayMesh] = []
static var _gabarits: Array[AABB] = []

var monde: Monde
var pieces: Array[Detail] = []
var _multi: Array[MultiMesh] = []
var _detachees: Array[Detail] = []
var _etendue := AABB()


## Le modèle passe par Formes pour avoir les aplats et le trait d'encre du jeu. Les parties à teinter
## ont un alpha presque nul : la couleur vient alors de l'instance (voir ombrages/bd.gdshader).
static func maillages() -> Array[ArrayMesh]:
	if _maillages.is_empty():
		var modele: Node3D = (load(MODELE) as PackedScene).instantiate()
		for nom: String in NOMS:
			var m := (modele.get_node(nom) as MeshInstance3D).mesh
			var f := Formes.new()
			for k in m.get_surface_count():
				var mat := m.surface_get_material(k) as BaseMaterial3D
				var c := mat.albedo_color
				if mat.resource_name == "teinte":
					c = Color(1, 1, 1, 0)
				elif mat.resource_name == "sombre":
					c = Color(1, 1, 1, 0.1)
				f.surface(m, k, c)
			_maillages.append(f.maillage())
			_gabarits.append(_maillages[-1].get_aabb())
		modele.free()
	return _maillages


static func gabarit(sorte: int) -> AABB:
	maillages()
	return _gabarits[sorte]


## Habille une rangée de maisons à pignon. À appeler une fois, quand elles sont finies.
func habille(maisons: Array[Batiment]) -> void:
	for k in maisons.size():
		_habille(maisons[k], k)
	for sorte in NOMS.size():
		var posees := pieces.filter(func(p: Detail) -> bool: return p.sorte == sorte)
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.use_custom_data = true
		mm.mesh = maillages()[sorte]
		mm.instance_count = posees.size()
		_multi.append(mm)
		for i in posees.size():
			var p: Detail = posees[i]
			p.rang = i
			mm.set_instance_transform(i, p.place)
			mm.set_instance_color(i, Color.WHITE)
			mm.set_instance_custom_data(i, p.teinte)
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = Formes.materiau()
		n.custom_aabb = _etendue.grow(40.0)  # De quoi suivre les pièces qui s'envolent.
		add_child(n)


## Toutes les maisons ont une porte ; le reste change de l'une à l'autre.
func _habille(b: Batiment, k: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 700 + k
	var l := b.taille.x
	var p := b.taille.z
	var h := b.taille.y - ceili(l / 2.0)  # Le reste, c'est le toit.
	var teintes: Array = TEINTES[k % TEINTES.size()]
	var rue := -1 if b.position.x > 0.0 else 1  # De quel côté est la rue.
	var x_rue := l - 1 if rue > 0 else 0
	var face := Basis()
	var cote := Basis(Vector3.UP, PI / 2 * rue)
	var mur_face := (p * 0.5) * T
	var mur_cote := (l * 0.5) * T * rue
	var boutique := k % 3 == 1
	var toit := b.couleurs[b.blocs[Vector3i(l / 2, h + l / 2, 0)]]

	_pose(b, Vector3i(l / 2, 1, p - 1), Sorte.PORTE, Transform3D(face, Vector3(0, 0, mur_face)), teintes[0])
	if boutique:
		_pose(b, Vector3i(l / 2, 1, p - 1), Sorte.STORE, Transform3D(face, Vector3(0, 2.75, mur_face)), teintes[2])
		_pose(b, Vector3i(x_rue, 2, p - 1), Sorte.CROISSANT if k % 2 else Sorte.POISSON,
			Transform3D(cote, Vector3(mur_cote, 4.65, (p * 0.5 - 0.5) * T)), Color(0.9, 0.25, 0.25) if k % 2 else Color(0.15, 0.45, 0.8))
	else:
		_pose(b, Vector3i(l / 2, 1, p - 1), Sorte.LANTERNE, Transform3D(face, Vector3(0, 2.95, mur_face)), Color.WHITE)
	var s := -1.0 if k % 2 else 1.0
	_pose(b, Vector3i(l / 2 + int(s), 0, p - 1), Sorte.BOITE, Transform3D(face, Vector3(1.35 * s, 1.05, mur_face)),
		[Color(1.0, 0.8, 0.2), Color(0.9, 0.25, 0.25), Color(0.25, 0.5, 0.85)][k % 3])

	# Le balcon : à l'étage côté rue, ou sous le pignon pour les maisons basses. Sa fenêtre descend au plancher.
	var balcon := Vector3i(-1, -1, -1)
	if h > 3:
		balcon = Vector3i(x_rue, 3, p - 2)
	elif k % 4 == 0:
		balcon = Vector3i(l / 2, h, p - 1)
	for i in b.total:
		if b._vitre[i] < 0:
			continue
		var c := b.cases[i]
		var v := b._vitres[b._vitre[i]]
		var devant := c.z == p - 1
		var base := v.basis
		if c.z == 0:
			base = Basis(Vector3.UP, PI)
		elif not devant and c.x == 0:
			base = Basis(Vector3.UP, -PI / 2)
		if c == balcon:
			_pose(b, c, Sorte.BALCON, Transform3D(base, v.origin - Vector3.UP * 0.8), CREME)
			v = Transform3D(v.basis * Basis.from_scale(Vector3(1.0, 1.3, 1.0)), v.origin - Vector3.UP * 0.12)
			b._vitres[b._vitre[i]] = v
			b._multi[Batiment.Genre.VITRE].set_instance_transform(b._vitre[i], v)
		var fleurie := devant and (c.y == 1 or c.y == h) or (c.x == x_rue and c.y == 1 and rng.randf() < 0.4)
		if fleurie and c != balcon:
			_pose(b, c, Sorte.JARDINIERE, Transform3D(base, v.origin - Vector3.UP * 0.68), teintes[3])
		if devant and c.y == 1:
			continue  # La porte prend déjà toute la place.
		for cote_volet: float in [-1.0, 1.0]:
			if rng.randf() < 0.06:
				continue  # Celui-là est tombé tout seul.
			var pend := cote_volet * 0.2 if rng.randf() < 0.08 else 0.0
			_pose(b, c, Sorte.VOLET, Transform3D(base * Basis(Vector3.BACK, pend), v.origin * Vector3(1, 0, 1) + Vector3.UP * ((c.y + 0.5) * T - absf(pend) * 0.7) + base.x * 0.8 * cote_volet), teintes[1])

	# Sur le toit : la lucarne côté rue, la cheminée de l'autre, et parfois un coq au bout du faîtage.
	if k % 3 != 2:
		var c := Vector3i(x_rue, h, 2 + k % 2)
		_pose(b, c, Sorte.LUCARNE, Transform3D(cote, b.centre_local(b.blocs[c])), toit)
	var ch := Vector3i(l - 2 if rue < 0 else 1, h + 1, 1 if k % 2 else p - 3)
	if k % 3 == 2:
		ch.x = l - 1 - ch.x
	_pose(b, ch, Sorte.CHEMINEE, Transform3D(cote, b.centre_local(b.blocs[ch])), b.mur.darkened(0.22))
	if k % 3 != 1:
		var g := Vector3i(l / 2, h + l / 2, p - 1)
		_pose(b, g, Sorte.GIROUETTE, Transform3D(Basis(Vector3.UP, rng.randf() * TAU), b.centre_local(b.blocs[g]) + Vector3.UP * 0.1), Color(1.0, 0.79, 0.24))


func _pose(b: Batiment, c: Vector3i, sorte: int, local: Transform3D, teinte: Color) -> void:
	var p := Detail.new()
	p.sorte = sorte
	p.place = Transform3D(local.basis, local.origin + b.position)
	p.teinte = teinte
	p.pv = PV[sorte]
	p.boite = p.place * gabarit(sorte)
	p.batiment = b
	p.bloc = b.blocs[c]
	_etendue = p.boite if pieces.is_empty() else _etendue.merge(p.boite)
	pieces.append(p)
	if not b.details.has(p.bloc):
		b.details[p.bloc] = []
	b.details[p.bloc].append(p)


## Un coup : les pièces cèdent bien avant le mur. Renvoie le nombre de pièces touchées.
func frappe(centre: Vector3, rayon: float, degats: float, impulsion: Vector3) -> int:
	if not _etendue.grow(rayon).has_point(centre):
		return 0
	var n := 0
	for p in pieces:
		if p.etat != Etat.POSE or centre.distance_squared_to(centre.clamp(p.boite.position, p.boite.end)) > rayon * rayon:
			continue
		n += 1
		p.pv -= degats
		if p.pv <= 0.0:
			p.batiment.details[p.bloc].erase(p)
			arrache(p, impulsion * randf_range(0.6, 1.0) + Vector3.UP * randf_range(1, 4))
	return n


## Le bloc qui portait ces pièces vient de céder. Si un pan entier tombe, il les reprend aussitôt
## (voir Morceau.prepare) ; sinon elles partent toutes seules au pas suivant.
func detache(b: Batiment, i: int) -> void:
	for p: Detail in b.details[i]:
		p.etat = Etat.DETACHE
		p.elan = b._elan * randf_range(0.4, 0.8)
		_detachees.append(p)


func _physics_process(_dt: float) -> void:
	if _detachees.is_empty():
		return
	for p in _detachees:
		if p.etat == Etat.DETACHE:
			arrache(p, p.elan)
	_detachees.clear()


## La pièce, à sa place dans le monde, s'envole comme un débris.
func arrache(p: Detail, vitesse: Vector3) -> void:
	p.etat = Etat.VOLE
	monde.gagne_xp(1)
	Jeu.son("casse", -9.0, 1.7)
	if not monde.destruction.lance_piece(p, vitesse):
		cache(p)


func montre(p: Detail, t: Transform3D) -> void:
	_multi[p.sorte].set_instance_transform(p.rang, t)


func cache(p: Detail) -> void:
	p.etat = Etat.PARTI
	montre(p, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
