class_name Batiment
extends Node3D
## Un bâtiment fait de blocs. Chaque bloc peut casser, et ce qui n'est plus soutenu s'effondre.
##
## Affichage : un MultiMesh par forme (cube, pentes du toit, faîtage, vitres), donc 5 appels de
## dessin par bâtiment quel que soit le nombre de blocs.
## Physique : un seul corps statique, une boîte partagée par bloc.

const T := 1.6  ## Côté d'un bloc, en mètres.
const GRAND := 3.2  ## Côté des grands panneaux de Morneville.
const PORTEE := 3  ## Porte-à-faux maximal, en blocs, avant que ça tombe.
const APPUI_MIN := 0.42  ## Part du rez-de-chaussée sous laquelle tout le bâtiment s'écroule.
const VOISINS: Array[Vector3i] = [Vector3i.UP, Vector3i.DOWN, Vector3i.LEFT, Vector3i.RIGHT, Vector3i.FORWARD, Vector3i.BACK]

enum Mat { BOIS, BRIQUE, BETON, ACIER, FADA }  ## FADA : le fadamantium, qui ne cède qu'à la couleur (voir Monde.couleur).
enum Genre { CUBE, PENTE_G, PENTE_D, FAITE, VITRE }
const PV := [1.0, 4.0, 16.0, 40.0, 60.0]
const XP := [1, 2, 3, 4, 5]

static var _formes: Array[Mesh] = []
static var _panneaux: Array[Mesh] = []
static var _formes_loin: Array[Mesh] = []
static var _verre: ShaderMaterial
static var _boites := {}  ## Côté du bloc -> forme de collision.

var monde: Node  ## Reçoit bloc_casse(), ajoute_morceau() et batiment_detruit().
var nom := ""
var fada := false  ## Entièrement en fadamantium : aucune force ne le casse ni ne le soulève.
var fade := false  ## Fenêtres grises et froides, façon ville de NORMA.
var cote := T  ## Côté de ses blocs. Les tours de Morneville sont en grands panneaux, deux fois plus gros.
var portee := PORTEE  ## Une salle au grand plafond porte plus loin.
var taille := Vector3i.ZERO
var total := 0
var restants := 0
var detruit := false
var intact := true  ## Jamais abîmé : rien à sauvegarder.
var camp := Casse.Camp.NORMA
var par_heros := true  ## Le dernier coup reçu venait du héros.
var ruine := false  ## A perdu la moitié de ses blocs.
var _pertes := {}  ## Ce qui est tombé depuis le dernier compte (voir Casse).
var _blocs_perdus := 0
var blocs := {}  ## Vector3i -> indice
var cases: Array[Vector3i] = []
var genres := PackedInt32Array()
var mats := PackedInt32Array()
var pv := PackedFloat32Array()
var couleurs := PackedColorArray()
var vivants := PackedByteArray()
var _place := PackedInt32Array()  ## Rang du bloc dans le MultiMesh de sa forme.
var _vitre := PackedInt32Array()
var _vitres: Array[Transform3D] = []
var _teintes := PackedColorArray()  ## Couleur de chaque vitre ; marron pour la porte d'une petite maison.
var _multi: Array[MultiMesh] = []
var _corps: RID
var mur := Color.WHITE  ## Couleur des pignons, sous les tuiles.
var _appuis := 0
var _sans_sol := {}
var _a_verifier := false
var _corps_touche := false  ## Sur pilotis : elle a perdu autre chose que des pieds.
var _entaille := Vector3.ZERO  ## Côté où sa base a été fauchée : il basculera par là.
var souche := false  ## Abattu : seuls quelques blocs du bas restent plantés.
var poses := {}  ## Blocs qui ne sont pas de simples cubes bien droits : indice -> Transform3D par rapport à leur case.
var decors: Array[Decor] = []  ## Enseignes, portes, cloches : elles tombent avec ce qui les tient.
var metier := ""  ## Son identifiant dans Metiers.FICHES, ou vide.
var annexes: Array[Batiment] = []  ## Les autres morceaux du même lieu : une tour de la centrale, l'auvent de la station.
var principal: Batiment  ## Pour une annexe : le bâtiment qui la commande.
var drapeau := Vector3.INF  ## Où planter le drapeau des habitants ; sinon, au bord du toit.
var surprise: Surprise  ## Ce qui arrive quand on casse une attraction.
var pieds := 0  ## Hauteur de ses pieds, en blocs, pour une tour sur pilotis. Elle tient tant qu'il en reste un.
var pilotis: Pilotis
var durete_pieds := 1.0  ## Des pieds plus coriaces : leurs dégâts sont divisés d'autant.
var gardes := true  ## Une tour sur pilotis appelle des gardes quand on casse ses pieds. À éteindre là où il y a déjà une défense.
var _elan := Vector3.ZERO  ## Dernier coup reçu : le bâtiment tombe de ce côté.


signal pied_casse(restants: int, total: int)
signal cede  ## Le dernier pied vient de lâcher : elle tombe dans Pilotis.CRAQUE secondes.


## Combien de pieds elle avait, et combien il en reste.
func nb_pieds() -> int:
	return pilotis.total() if pilotis else 0


func pieds_debout() -> int:
	return pilotis.debout() if pilotis and not souche else 0


static func formes() -> Array[Mesh]:
	if _formes.is_empty():
		var joint := Color(0.3, 0.2, 0.28)  # Se teinte comme le bloc : brun sur la brique, bleu nuit sur le béton.
		var c := Formes.new().boite(Vector3.ONE * T, Vector3.ZERO, Color.WHITE)
		for y: float in [-0.5, 0.0]:
			c.boite(Vector3(T + 0.02, 0.055, T + 0.02), Vector3(0, y * T + 0.0275, 0), joint)
		_formes.append(c.maillage())
		for genre in [Genre.PENTE_G, Genre.PENTE_D, Genre.FAITE]:
			_formes.append(_toit(genre))
		# La vitre prend la teinte de l'instance ; l'encadrement est presque noir, il ne bouge pas.
		var cadre := Color(0.16, 0.13, 0.24)
		var v := Formes.new().boite(Vector3(T * 0.66, T * 0.68, 0.16), Vector3.ZERO, cadre) \
			.boite(Vector3(T * 0.54, T * 0.56, 0.2), Vector3.ZERO, Color.WHITE) \
			.boite(Vector3(0.05, T * 0.56, 0.23), Vector3.ZERO, cadre).boite(Vector3(T * 0.54, 0.05, 0.23), Vector3.ZERO, cadre) \
			.boite(Vector3(T * 0.74, 0.1, 0.34), Vector3(0, -T * 0.36, 0), cadre)
		_formes.append(v.maillage())
		var loin := formes_loin()
		for g in 4:  # L'ombre d'un joint ou d'une tuile ne se voit pas.
			(_formes[g] as ArrayMesh).shadow_mesh = loin[g]
	return _formes


## Les mêmes, vues de loin : un cube nu, un toit sans tuiles, une vitre sans croisillons.
static func formes_loin() -> Array[Mesh]:
	if _formes_loin.is_empty():
		_formes_loin.append(Formes.new().boite(Vector3.ONE * T, Vector3.ZERO, Color.WHITE.darkened(0.05)).maillage())
		for genre in [Genre.PENTE_G, Genre.PENTE_D, Genre.FAITE]:
			_formes_loin.append(_toit(genre, true))
		_formes_loin.append(Formes.new().boite(Vector3(T * 0.66, T * 0.68, 0.16), Vector3.ZERO, Color(0.16, 0.13, 0.24)) \
			.boite(Vector3(T * 0.54, T * 0.56, 0.2), Vector3.ZERO, Color.WHITE.darkened(0.08)).maillage())
	return _formes_loin


## Ce qu'on dessine de lui : 0 de près, 1 sans les petits détails, 2 sans le trait non plus (voir Finesse).
func finesse(n: int) -> void:
	for m in get_children():
		var g := _multi.find(m.multimesh) if m is MultiMeshInstance3D else -1
		if g < 0:
			continue
		if is_equal_approx(cote, T):
			_multi[g].mesh = (formes_loin() if n > 0 else formes())[g]
		if g != Genre.VITRE or not fade:
			m.material_override = Formes.materiau_sans_trait() if n == 2 or n == 1 and g == Genre.VITRE else Formes.materiau()


## Les grands panneaux gris : un cube nu, et une façade de quatre petites fenêtres. Vues de la rue, elles
## disent la vraie taille de la tour.
static func panneaux() -> Array[Mesh]:
	if _panneaux.is_empty():
		var c := Formes.new().boite(Vector3.ONE * GRAND, Vector3.ZERO, Color.WHITE).maillage()
		_panneaux = [c, c, c, c]
		var v := Formes.new().lisse(false)
		for x: float in [-0.75, 0.75]:
			for y: float in [-0.8, 0.8]:
				for s: float in [-1.0, 1.0]:  # Que des plans : il y en a des milliers.
					v.plan(Vector2(1.02, 1.16), Vector3(x, y, 0.03 * s), Color(0.2, 0.22, 0.27), s)
					v.plan(Vector2(0.86, 0.98), Vector3(x, y, 0.06 * s), Color.WHITE, s)
		_panneaux.append(v.maillage(false))
	return _panneaux


static func modeles(c: float) -> Array[Mesh]:
	return formes() if is_equal_approx(c, T) else panneaux()


## Les vitres de Morneville : elles s'allument par vagues, au rythme du pouls de la ville.
static func verre() -> ShaderMaterial:
	if _verre == null:
		_verre = ShaderMaterial.new()
		_verre.shader = load("res://ombrages/vitre_grise.gdshader")
	return _verre


## Un pan de toit à 45°, en rangées de tuiles, avec le mur qui monte jusque dessous.
static func _toit(genre: Genre, loin := false) -> ArrayMesh:
	var f := Formes.new()
	var large := T if genre != Genre.FAITE else T * 0.5
	var n := 4 if genre != Genre.FAITE else 2
	for s: float in ([1.0] if genre == Genre.PENTE_G else ([-1.0] if genre == Genre.PENTE_D else [1.0, -1.0])):
		if loin:
			f.boite(Vector3(large * 1.42, 0.2, T), Vector3((-T * 0.5 + large * 0.5) * s, (large - T) * 0.5, 0), Color.WHITE.darkened(0.08), Vector3(0, 0, PI / 4 * s))
			continue
		for k in n:
			var x := -T * 0.5 + (k + 0.5) * large / n
			f.boite(Vector3(large / n * 1.77, 0.2, T + (0.06 if k % 2 else 0.03)), Vector3(x * s, x - 0.02, 0), Color.WHITE.darkened(0.0 if k % 2 else 0.13), Vector3(0, 0, (PI / 4 + 0.09) * s))
	var bas := -T * 0.5
	var a := Vector2(-bas if genre == Genre.PENTE_D else bas, bas)  # Pied de la pente, puis son sommet.
	var haut := Vector2(0, 0) if genre == Genre.FAITE else Vector2(-a.x, -bas)
	var b := Vector2(-a.x, bas)
	var mur := Color(1, 1, 1, 0)  # Voir ombrages/bd.gdshader.
	for z: float in [bas, -bas]:
		var p := [Vector3(a.x, a.y, z), Vector3(haut.x, haut.y, z), Vector3(b.x, b.y, z)]
		if (z > 0.0) == (a.x > 0.0):
			p.reverse()
		f.triangle(p[0], p[1], p[2], mur)
	if genre != Genre.FAITE:
		f.boite(Vector3(T * 0.5, 0.055, T + 0.02), Vector3(haut.x * 0.5, 0.0275, 0), Color(1, 1, 1, 0.25))
		var h := [Vector3(b.x, bas, bas), Vector3(b.x, -bas, bas), Vector3(b.x, -bas, -bas), Vector3(b.x, bas, -bas)]
		if b.x < 0.0:
			h.reverse()
		f.triangle(h[2], h[1], h[0], mur)
		f.triangle(h[0], h[3], h[2], mur)
	if genre == Genre.FAITE and not loin:
		f.cylindre(0.17, 0.17, T, Vector3(0, 0.04, 0), Color.WHITE.darkened(0.2), Vector3(PI / 2, 0, 0), 6)
	return f.maillage()


static func est_toit(g: int) -> bool:
	return g != Genre.CUBE and g != Genre.VITRE


static func boite(c := T) -> RID:
	if not _boites.has(c):
		_boites[c] = PhysicsServer3D.box_shape_create()
		PhysicsServer3D.shape_set_data(_boites[c], Vector3.ONE * c * 0.49)
	return _boites[c]


static func libere_boite() -> void:
	for c: float in _boites:
		PhysicsServer3D.free_rid(_boites[c])
	_boites.clear()


func _case(c: Vector3i, genre: Genre, mat: Mat, coul: Color) -> int:
	if blocs.has(c):
		return blocs[c]
	var i := cases.size()
	blocs[c] = i
	cases.append(c)
	genres.append(genre)
	mats.append(mat)
	pv.append(PV[mat])
	couleurs.append(coul)
	vivants.append(1)
	_vitre.append(-1)
	return i


## Construit une maison ou une tour de l x p blocs au sol et h blocs de haut.
func genere(l: int, p: int, h: int, mat: Mat, coul: Color, coul_toit: Color, pignon: bool, rng: RandomNumberGenerator) -> void:
	taille = Vector3i(l, h, p)
	mur = coul
	for y in h:
		var plancher := y == h - 1 or y % 3 == 2
		for x in l:
			for z in p:
				var bord := x == 0 or z == 0 or x == l - 1 or z == p - 1
				if not bord and not plancher:
					continue
				var porte := y == 0 and z == p - 1 and x == l / 2
				if porte and h > 2:
					continue
				var bande := plancher and mat >= Mat.BETON
				var c := coul.darkened(0.16) if bande else coul
				c = c.lightened(rng.randf() * 0.09).darkened(rng.randf() * 0.07)
				var i := _case(Vector3i(x, y, z), Genre.CUBE, mat, c)
				if porte:
					_pose_vitre(i, x, z, p, true)
				elif bord and (_facade(x, y, z, l, p) if cote > T else _a_une_fenetre(x, y, z, l, p, mat)):
					_pose_vitre(i, x, z, p)
	if pignon:
		var k := 0
		while k * 2 < l:
			var y := h + k
			for z in p:
				for x in range(k, l - k):
					var g := Genre.CUBE
					if l - 2 * k == 1:
						g = Genre.FAITE
					elif x == k:
						g = Genre.PENTE_G
					elif x == l - 1 - k:
						g = Genre.PENTE_D
					var c := coul if g == Genre.CUBE else coul_toit.lightened(rng.randf() * 0.12)
					var i := _case(Vector3i(x, y, z), g, mat, c)
					if k == 0 and x == l / 2 and (z == 0 or z == p - 1):  # Lucarne du grenier.
						_pose_vitre(i, x, z, p)
			k += 1
		taille.y = h + k
	else:
		for x in l:  # Muret au bord du toit-terrasse.
			for z in p:
				if not fade and (x == 0 or z == 0 or x == l - 1 or z == p - 1) and (x + z) % 2 == 0:
					_case(Vector3i(x, h, z), Genre.CUBE, mat, coul_toit)
		taille.y = h + 1


## Une grande salle vide où l'on entre : deux portes larges face à face, un plafond, et des vitres en haut.
func genere_salle(l: int, p: int, h: int, mat: Mat, coul: Color, coul_toit: Color, rng: RandomNumberGenerator) -> void:
	taille = Vector3i(l, h + 1, p)
	mur = coul
	portee = maxi(PORTEE, mini(l, p) / 2)
	for y in h + 1:
		for x in l:
			for z in p:
				var bord := x == 0 or z == 0 or x == l - 1 or z == p - 1
				if y < h and not bord:
					continue
				if y < 3 and (z == 0 or z == p - 1) and absf(x - (l - 1) * 0.5) < 1.9:
					continue
				var i := _case(Vector3i(x, y, z), Genre.CUBE, mat, (coul_toit if y == h else coul).lightened(rng.randf() * 0.06))
				if bord and y == h - 1 and (x + z) % 2 == 1 and not ((x == 0 or x == l - 1) and (z == 0 or z == p - 1)):
					_pose_vitre(i, x, z, p)


## Un poteau plein, creux au milieu, tout en fadamantium et cerclé de clair.
func genere_pilier(h: int) -> void:
	taille = Vector3i(3, h, 3)
	fada = true
	for y in h:
		for x in 3:
			for z in 3:
				if x != 1 or z != 1:
					var cercle := y % 5 == 1
					_case(Vector3i(x, y, z), Genre.CUBE, Mat.FADA, Color(0.86, 0.9, 0.96) if cercle else Color(0.4, 0.45, 0.56).lightened(0.07 * ((x + y + z) % 2)))


## Ajoute une colonne au centre du toit (antenne des tours de NORMA).
func antenne(h: int, coul: Color) -> void:
	var y0 := taille.y - 1
	for k in h:
		_case(Vector3i(taille.x / 2, y0 + k, taille.z / 2), Genre.CUBE, Mat.ACIER, coul if k % 2 == 0 else Color.WHITE)
	taille.y += h


## Une rangée de fenêtres par étage, alignées d'un étage à l'autre et jamais dans les angles.
## Une travée sur deux, symétrique ; toutes les travées pour les bureaux de NORMA, en acier.
static func _a_une_fenetre(x: int, y: int, z: int, l: int, p: int, mat: Mat) -> bool:
	var face := z == 0 or z == p - 1
	var travee := mini(x, l - 1 - x) if face else mini(z, p - 1 - z)
	if travee == 0 or (mat != Mat.ACIER and travee % 2 == 0):
		return false
	return y % (3 if mat >= Mat.BETON else 2) == 1


## Une tour en grands panneaux a des fenêtres partout, sauf aux angles et au rez-de-chaussée.
static func _facade(x: int, y: int, z: int, l: int, p: int) -> bool:
	return y > 0 and not ((x == 0 or x == l - 1) and (z == 0 or z == p - 1))


func _pose_vitre(i: int, x: int, z: int, p: int, porte := false) -> void:
	var o := centre_local(i)
	var d := cote * 0.5
	var t := Transform3D(Basis(), o + Vector3(0, 0, d))
	if z == 0:
		t.origin = o - Vector3(0, 0, d)
	elif z != p - 1:
		var s := -1.0 if x == 0 else 1.0
		t = Transform3D(Basis(Vector3.UP, PI / 2), o + Vector3(d * s, 0, 0))
	if porte:
		t.basis = Basis.from_scale(Vector3(1.0, 1.36, 1.0))
	_vitre[i] = _vitres.size()
	_vitres.append(t)
	var allumee := _vitres.size() % 7 == 0
	if fade:
		_teintes.append(Color(0.5, 0.53, 0.58) if porte else (Color(0.93, 0.95, 0.97) if allumee else Color(0.6, 0.65, 0.7)))
		return
	_teintes.append(Color(0.62, 0.3, 0.16) if porte else (Color(1.0, 0.86, 0.4) if allumee else Color(0.55, 0.88, 1.0)))


## L'expérience d'un bloc. Casser chez les gens n'apprend rien.
func gain(i: int) -> int:
	if camp == Casse.Camp.VILLAGE:
		return 0
	var x := int(XP[mats[i]])
	return maxi(1, x / 2) if pieds and cases[i].y >= pieds else x  # Une tour entière d'un coup : sinon il prend cinq niveaux.


## Change la couleur de chaque bloc : `donne` reçoit son indice et renvoie sa nouvelle teinte.
func reteinte(donne: Callable) -> void:
	for i in cases.size():
		couleurs[i] = donne.call(i)
		_multi[genres[i]].set_instance_color(_place[i], couleurs[i])


## À appeler une fois les blocs posés et le nœud placé dans la scène.
func finalise() -> void:
	total = cases.size()
	restants = total
	var comptes := PackedInt32Array([0, 0, 0, 0, _vitres.size()])
	_place.resize(total)
	for i in total:
		_place[i] = comptes[genres[i]]
		comptes[genres[i]] += 1
		if cases[i].y == 0:
			_appuis += 1
	for g in 5:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.use_custom_data = est_toit(g)
		mm.mesh = modeles(cote)[g]
		mm.instance_count = comptes[g]
		_multi.append(mm)
		if comptes[g] == 0:
			continue
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = Formes.materiau()
		if g == Genre.VITRE:
			if fade:
				n.material_override = verre()
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
	_corps = PhysicsServer3D.body_create()
	PhysicsServer3D.body_set_mode(_corps, PhysicsServer3D.BODY_MODE_STATIC)
	PhysicsServer3D.body_set_collision_layer(_corps, 2)
	PhysicsServer3D.body_set_collision_mask(_corps, 0)
	for i in total:
		var o := centre_local(i)
		_multi[genres[i]].set_instance_transform(_place[i], pose(i))
		_multi[genres[i]].set_instance_color(_place[i], couleurs[i])
		if est_toit(genres[i]):
			_multi[genres[i]].set_instance_custom_data(_place[i], mur)
		PhysicsServer3D.body_add_shape(_corps, boite(cote), Transform3D(Basis(), o))
	for v in _vitres.size():
		_multi[Genre.VITRE].set_instance_transform(v, _vitres[v])
		_multi[Genre.VITRE].set_instance_color(v, _teintes[v])
	PhysicsServer3D.body_set_state(_corps, PhysicsServer3D.BODY_STATE_TRANSFORM, global_transform)
	PhysicsServer3D.body_attach_object_instance_id(_corps, get_instance_id())
	PhysicsServer3D.body_set_space(_corps, get_world_3d().space)


## Enlevé dans l'éditeur : il garde son rang dans la liste, mais il n'y a plus rien.
func efface() -> void:
	restants = 0
	detruit = true
	intact = true
	visible = false
	PhysicsServer3D.body_set_space(_corps, RID())


## Les blocs droits, seuls à faire de l'ombre dans une tour en grands panneaux.
func murs() -> MultiMeshInstance3D:
	for n in get_children():
		if n is MultiMeshInstance3D and n.multimesh == _multi[Genre.CUBE]:
			return n
	return null


func _exit_tree() -> void:
	if _corps.is_valid():
		PhysicsServer3D.free_rid(_corps)
		_corps = RID()


func centre_local(i: int) -> Vector3:
	var c := cases[i]
	return Vector3((c.x - (taille.x - 1) * 0.5) * cote, (c.y + 0.5) * cote, (c.z - (taille.z - 1) * 0.5) * cote)


## Où dessiner un bloc. Sa case, elle, reste droite : c'est elle qui porte ses voisins et qui arrête le héros.
func pose(i: int) -> Transform3D:
	var o := centre_local(i)
	if not poses.has(i):
		return Transform3D(Basis(), o)
	var p: Transform3D = poses[i]
	return Transform3D(p.basis, o + p.origin)


## Tourne tout par quarts de tour, avant finalise() : les blocs restent sur la grille.
func tourne(quart: int) -> void:
	quart = posmod(quart, 4)
	if quart == 0:
		return
	var b := Basis(Vector3.UP, quart * PI / 2)
	for k in quart:
		blocs.clear()
		for i in cases.size():
			var c := cases[i]
			cases[i] = Vector3i(c.z, c.y, taille.x - 1 - c.x)
			blocs[cases[i]] = i
		taille = Vector3i(taille.z, taille.y, taille.x)
	for i in cases.size():
		if poses.has(i) or est_toit(genres[i]):
			var p: Transform3D = poses.get(i, Transform3D())
			poses[i] = Transform3D(b * p.basis, b * p.origin)
	for v in _vitres.size():
		_vitres[v] = Transform3D(b * _vitres[v].basis, b * _vitres[v].origin)
	for d in decors:
		d.transform = Transform3D(b) * d.transform
	if drapeau != Vector3.INF:
		drapeau = b * drapeau


## Le bloc encore debout à cet endroit (repère global), ou -1.
func bloc_a(p: Vector3) -> int:
	var l := p - global_position
	var i: int = blocs.get(Vector3i(roundi(l.x / cote + (taille.x - 1) * 0.5), roundi(l.y / cote - 0.5), roundi(l.z / cote + (taille.z - 1) * 0.5)), -1)
	return i if i >= 0 and vivants[i] else -1


func boite_englobante() -> AABB:
	var s := Vector3(taille) * cote
	return AABB(global_position - Vector3(s.x * 0.5, 0, s.z * 0.5), s)


## Abîme les blocs autour d'un point (repère global). Renvoie le nombre de blocs touchés.
func frappe(centre: Vector3, rayon: float, degats: float, impulsion: Vector3) -> int:
	if restants == 0 or not boite_englobante().grow(rayon).has_point(centre):
		return 0
	if fada:
		return _colore(centre, rayon, impulsion)
	var l := centre - global_position
	var o := Vector3(l.x / cote + (taille.x - 1) * 0.5, l.y / cote - 0.5, l.z / cote + (taille.z - 1) * 0.5)
	var r := rayon / cote + 0.5
	var touches := 0
	if Vector2(impulsion.x, impulsion.z).length() > 1.0:
		_elan = impulsion
	for x in range(maxi(0, ceili(o.x - r)), mini(taille.x - 1, floori(o.x + r)) + 1):
		for y in range(maxi(0, ceili(o.y - r)), mini(taille.y - 1, floori(o.y + r)) + 1):
			for z in range(maxi(0, ceili(o.z - r)), mini(taille.z - 1, floori(o.z + r)) + 1):
				var i: int = blocs.get(Vector3i(x, y, z), -1)
				if i < 0 or not vivants[i]:
					continue
				var d := Vector3(x, y, z).distance_to(o)
				if d > r:
					continue
				touches += 1
				pv[i] -= degats * (1.0 - 0.5 * d / r) / (durete_pieds if y < pieds else 1.0)
				if pv[i] <= 0.0:
					_retire(i)
					monde.bloc_casse(global_position + centre_local(i), couleurs[i], impulsion, gain(i))
				else:
					var usure := 1.0 - pv[i] / float(PV[mats[i]])
					_multi[genres[i]].set_instance_color(_place[i], couleurs[i].darkened(usure * 0.5))
	if touches > 0:
		intact = false
		par_heros = monde.fautif
	return touches


## Le fadamantium : la couleur en efface une tranche entière, le reste ne lui fait rien.
func _colore(centre: Vector3, rayon: float, impulsion: Vector3) -> int:
	var b := boite_englobante()
	if centre.clamp(b.position, b.end).distance_to(centre) > rayon:
		return 0
	if not monde.couleur:
		monde.tinte(centre.clamp(b.position, b.end))
		return 1
	var n := 0
	for i in cases.size():
		if vivants[i] and absf(global_position.y + centre_local(i).y - centre.y) < rayon + cote * 0.5:
			_retire(i)
			n += 1
			monde.bloc_casse(global_position + centre_local(i), Color.from_hsv(randf(), 0.75, 1.0), impulsion, gain(i))
	if n > 0:
		monde.peint(self, centre)
	return n


## Après une reteinte, qui efface l'usure : on la remet.
func charge_couleurs() -> void:
	for i in cases.size():
		if vivants[i] and pv[i] < float(PV[mats[i]]):
			_multi[genres[i]].set_instance_color(_place[i], couleurs[i].darkened((1.0 - pv[i] / float(PV[mats[i]])) * 0.5))


## Tout ce qui tient encore part d'un bloc : son étage vient de s'écraser.
func ecroule(elan: Vector3) -> void:
	var ids := PackedInt32Array()
	for i in cases.size():
		if vivants[i]:
			ids.append(i)
	if ids.is_empty():
		return
	souche = true
	PhysicsServer3D.body_set_space(_corps, RID())  # Tout part d'un coup : inutile d'éteindre les blocs un par un.
	for i in ids:
		_retire(i, false)
	monde.ajoute_morceau(self, ids, elan)


## Tout tombe d'un bloc, comme un domino, autour de l'arête posée au sol.
func renverse(vers: Vector3) -> Morceau:
	var ids := PackedInt32Array()
	for i in cases.size():
		if vivants[i]:
			ids.append(i)
	souche = true
	_elan = vers * 6.0
	par_heros = monde.fautif
	for i in ids:
		_retire(i)
	var n: int = monde.destruction.morceaux.size()
	monde.abat(self, ids, vers, global_position + vers * 0.3 * cote, false)
	return monde.destruction.morceaux.back() if monde.destruction.morceaux.size() > n else null


## Ses pieds ont tous lâché : elle se couche en tombant.
func couche_tout(vers: Vector3) -> Morceau:
	var ids := PackedInt32Array()
	var bord := 0.0
	for i in cases.size():
		if vivants[i]:
			ids.append(i)
			if cases[i].y == pieds:
				bord = maxf(bord, vers.dot(centre_local(i)))
	souche = true
	_elan = vers * 6.0
	for i in ids:
		_retire(i, false)
	PhysicsServer3D.body_set_space(_corps, RID())
	var n: int = monde.destruction.morceaux.size()
	monde.abat(self, ids, vers, global_position + vers * bord * 0.5 + Vector3.UP * pieds * cote, true)
	return monde.destruction.morceaux.back() if monde.destruction.morceaux.size() > n else null


## Plus rien, sans bruit : une partie reprise après sa chute.
func vide() -> void:
	souche = true
	detruit = true
	restants = 0
	for i in cases.size():
		if vivants[i]:
			vivants[i] = 0
			_multi[genres[i]].set_instance_transform(_place[i], Transform3D(Basis.from_scale(Vector3.ZERO), centre_local(i)))
			if _vitre[i] >= 0:
				_multi[Genre.VITRE].set_instance_transform(_vitre[i], Transform3D(Basis.from_scale(Vector3.ZERO), centre_local(i)))
	for d in decors:
		d.queue_free()
	decors.clear()


## Le bâtiment suit son étage qui tombe.
func deplace(t: Transform3D) -> void:
	transform = t
	PhysicsServer3D.body_set_state(_corps, PhysicsServer3D.BODY_STATE_TRANSFORM, t)


## Coup horizontal au ras du sol, depuis `centre` : un éventail tourné vers `a`. Il entaille la base, et le
## bâtiment finit par basculer du côté entaillé, comme un arbre. Avec assez de force pour sa matière,
## un seul coup la traverse de part en part. Renvoie le nombre de blocs touchés.
func fauche(centre: Vector3, a: Vector3, portee: float, demi_angle: float, degats: float, force: int, couches: int, impulsion: Vector3) -> int:
	if restants == 0 or not boite_englobante().grow(portee).has_point(centre):
		return 0
	if fada:
		return _colore(centre + a * minf(portee, 2.0), portee * 0.8, impulsion)
	var bas := floori((centre.y - global_position.y) / cote)
	couches = maxi(1, ceili(couches * T / cote))
	var touches := PackedInt32Array()
	for x in taille.x:
		for z in taille.z:
			var p := Vector2(global_position.x - centre.x + (x - (taille.x - 1) * 0.5) * cote, global_position.z - centre.z + (z - (taille.z - 1) * 0.5) * cote)
			var l := p.length()
			if l - cote * 0.5 > portee or (l > cote * 1.3 and absf(p.angle_to(Vector2(a.x, a.z))) > demi_angle):
				continue
			for y in range(maxi(bas, 0), bas + couches):
				var i: int = blocs.get(Vector3i(x, y, z), -1)
				if i >= 0 and vivants[i]:
					touches.append(i)
	if touches.is_empty():
		return 0
	var vers := Vector3(centre.x - global_position.x, 0, centre.z - global_position.z)
	if vers.length() < 0.5:
		vers = -a
	_elan = vers.normalized() * 6.0
	if bas <= 0 and not pieds:
		_entaille = vers.normalized()
	var dun_coup := bas <= 0 and not pieds and not souche and force >= int(Puissance.FORCES[mats[touches[0]]])
	if dun_coup:  # Tout le bas s'en va, sauf la rangée du fond : c'est la charnière.
		var selon_x := absf(vers.x) / taille.x > absf(vers.z) / taille.z
		var fond := (0 if vers.x > 0.0 else taille.x - 1) if selon_x else (0 if vers.z > 0.0 else taille.z - 1)
		if (taille.x if selon_x else taille.z) == 1:
			fond = -1  # Trop mince pour une charnière : un pylône, un panneau.
		touches.clear()
		for i in cases.size():
			if vivants[i] and cases[i].y < couches and (cases[i].x if selon_x else cases[i].z) != fond:
				touches.append(i)
	par_heros = monde.fautif
	intact = false
	for i in touches:
		pv[i] -= degats / (durete_pieds if cases[i].y < pieds else 1.0)
		if pv[i] <= 0.0 or dun_coup:
			_retire(i)
			monde.bloc_casse(global_position + centre_local(i), couleurs[i], impulsion, gain(i))
		else:
			_multi[genres[i]].set_instance_color(_place[i], couleurs[i].darkened((1.0 - pv[i] / float(PV[mats[i]])) * 0.5))
	return touches.size()


## Une explosion au pied du mur : si elle emporte assez d'appuis, il basculera de son côté.
func mine_base(ici: Vector3, rayon: float) -> void:
	if restants == 0 or fada or pieds or not boite_englobante().grow(rayon).has_point(ici) or ici.y - global_position.y > rayon * 0.7:
		return
	var vers := Vector3(ici.x - global_position.x, 0, ici.z - global_position.z)
	if vers.length() > 0.5:
		_entaille = vers.normalized()
		_elan = _entaille * 6.0


## Direction dans laquelle un bâtiment entaillé perd l'équilibre, ou zéro s'il tient encore : son poids
## doit rester au-dessus de ce qui le porte, à un demi-bloc près.
func _desequilibre() -> Vector3:
	var poids := Vector3.ZERO
	var n := 0
	var appuis: Array[Vector3] = []
	for i in cases.size():
		if not vivants[i]:
			continue
		if cases[i].y > 0:
			poids += centre_local(i)
			n += 1
		elif not _sans_sol.has(i):
			appuis.append(centre_local(i))
	if n == 0:
		return Vector3.ZERO
	poids /= n
	if appuis.is_empty():
		return _entaille
	var pire := -cote * 0.6
	var vers := Vector3.ZERO
	for k in 16:
		var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / 16.0)
		var tient := -INF
		for s in appuis:
			tient = maxf(tient, d.dot(s - poids))
		var vide := -(tient + cote * 0.5)
		if vide > pire:
			pire = vide
			vers = d
	return vers


## Il bascule d'un bloc autour de ses derniers appuis, qui restent plantés comme une souche.
func _abat(vers: Vector3) -> void:
	if fada and not monde.couleur:
		return
	if pilotis:  # La vague de fin du monde : tous les pieds d'un coup.
		pilotis.balaie(vers)
		return
	souche = true
	_elan = vers * 6.0
	var haut := PackedInt32Array()
	var poids := Vector3.ZERO
	var bord := -INF
	for i in cases.size():
		if not vivants[i]:
			continue
		if cases[i].y > 0:
			haut.append(i)
			poids += centre_local(i)
		else:
			bord = maxf(bord, vers.dot(centre_local(i)) + cote * 0.5)
	poids /= haut.size()
	var charniere := Vector3(poids.x, cote, poids.z)
	if bord > -INF:
		charniere += vers * (minf(bord, vers.dot(poids)) - vers.dot(poids))
	for i in haut:
		_retire(i)
	monde.abat(self, haut, vers, global_position + charniere, bord == -INF)


## Ce qui tient encore prend de belles couleurs : la vague vient de passer.
func repeint() -> void:
	for i in cases.size():
		if vivants[i]:
			couleurs[i] = Color.from_hsv(fposmod(cases[i].y * 0.09 + (cases[i].x + cases[i].z) * 0.03, 1.0), 0.55, 1.0)
			_multi[genres[i]].set_instance_color(_place[i], couleurs[i])


func _retire(i: int, solide := true) -> void:
	intact = false
	vivants[i] = 0
	restants -= 1
	_blocs_perdus += 1
	_corps_touche = _corps_touche or cases[i].y >= pieds
	var quoi: String = Casse.MATIERES[mats[i]]
	_pertes[quoi] = int(_pertes.get(quoi, 0)) + 1
	var nul := Transform3D(Basis.from_scale(Vector3.ZERO), centre_local(i))
	_multi[genres[i]].set_instance_transform(_place[i], nul)
	if _vitre[i] >= 0:
		_pertes["vitre"] = int(_pertes.get("vitre", 0)) + 1
		_multi[Genre.VITRE].set_instance_transform(_vitre[i], nul)
	if solide:
		PhysicsServer3D.body_set_shape_disabled(_corps, i, true)
	if not _a_verifier:
		_a_verifier = true
		verifie.call_deferred()


## Les blocs qui ne sont plus soutenus. Un appui se transmet gratuitement vers le haut ;
## vers les côtés ou vers le bas il coûte 1, et au-delà de PORTEE le bloc tombe.
func non_soutenus() -> PackedInt32Array:
	var cout := PackedInt32Array()
	cout.resize(cases.size())
	cout.fill(99)
	var paliers: Array[PackedInt32Array] = []
	for k in portee + 1:
		paliers.append(PackedInt32Array())
	var au_sol := 0
	if pieds and not souche:  # Sur pilotis, le plancher ne bouge pas tant que le dernier pied n'a pas lâché.
		for i in cases.size():
			if cases[i].y <= pieds and vivants[i]:
				cout[i] = 0
				paliers[0].append(i)
		au_sol = _appuis
	for i in cases.size():
		if cases[i].y == 0 and vivants[i] and cout[i] == 99 and not _sans_sol.has(i):
			au_sol += 1
			cout[i] = 0
			paliers[0].append(i)
	if not souche and au_sol < _appuis * APPUI_MIN:
		cout.fill(99)
		paliers[0].clear()
	for k in portee + 1:
		var n := 0
		while n < paliers[k].size():
			var i := paliers[k][n]
			n += 1
			if cout[i] < k:
				continue
			for v in VOISINS:
				var j: int = blocs.get(cases[i] + v, -1)
				if j < 0 or not vivants[j]:
					continue
				var c := k if v == Vector3i.UP else k + 1
				if c <= portee and c < cout[j]:
					cout[j] = c
					paliers[c].append(j)
	var r := PackedInt32Array()
	for i in cases.size():
		if vivants[i] and cout[i] == 99:
			r.append(i)
	return r


## Le sol s'est ouvert dessous : les blocs du bas qui pendent dans le vide ne portent plus rien.
func mine(vide: Callable) -> void:
	for i in cases.size():
		if cases[i].y == 0 and vivants[i] and not _sans_sol.has(i):
			var p := global_position + centre_local(i)
			if vide.call(p.x, p.z):
				_sans_sol[i] = true
				par_heros = monde.fautif
				if not _a_verifier:
					_a_verifier = true
					verifie.call_deferred()


func verifie() -> void:
	_a_verifier = false
	if pilotis and not souche:
		pilotis.regarde()
		_a_verifier = false
	if _entaille != Vector3.ZERO and not souche:
		var vers := _desequilibre()
		if vers != Vector3.ZERO:
			_abat(vers)
			_a_verifier = false
	var chutes := non_soutenus() if not pieds or souche or _corps_touche else PackedInt32Array()  # Un pied de moins ne change rien au reste.
	_corps_touche = false
	if not chutes.is_empty():
		var attente := {}
		for i in chutes:
			attente[i] = true
		for depart in chutes:
			if not attente.has(depart):
				continue
			attente.erase(depart)
			var groupe := PackedInt32Array([depart])
			var n := 0
			while n < groupe.size():
				for v in VOISINS:
					var j: int = blocs.get(cases[groupe[n]] + v, -1)
					if j >= 0 and attente.has(j):
						attente.erase(j)
						groupe.append(j)
				n += 1
			for i in groupe:
				_retire(i)
			monde.ajoute_morceau(self, groupe, _elan)
		_a_verifier = false
	for d: Decor in decors.duplicate():  # Ce qu'un pan entier n'a pas emporté avec lui.
		if d.perdu(self):
			decors.erase(d)
			d.lache(_elan)
	var s := principal.surprise if principal else surprise
	if s:
		s.regarde()
	if not detruit and restants < total * 0.45:
		detruit = true
		monde.batiment_detruit(self)
	if _blocs_perdus > 0:
		var pertes := _pertes
		var blocs_ := _blocs_perdus
		_pertes = {}
		_blocs_perdus = 0
		monde.casse.batiment(self, pertes, blocs_)


# --- Sauvegarde ------------------------------------------------------------------

## Ce qu'il en reste, ou null si rien ne l'a touché.
func sauve() -> Variant:
	if _a_verifier:
		verifie()
	if intact and _sans_sol.is_empty():
		return null
	return {"vivants": vivants, "pv": pv, "souche": souche, "detruit": detruit, "ruine": ruine, "heros": par_heros, "entaille": _entaille, "vide": PackedInt32Array(_sans_sol.keys())}


func charge(d: Variant) -> void:
	if d == null or d.vivants.size() != cases.size():
		return
	intact = false
	souche = d.souche
	detruit = d.detruit
	ruine = d.ruine
	par_heros = d.heros
	_entaille = d.entaille
	pv = d.pv
	for i: int in d.vide:
		_sans_sol[i] = true
	PhysicsServer3D.body_set_space(_corps, RID())
	for i in cases.size():
		if d.vivants[i]:
			if pv[i] < float(PV[mats[i]]):
				_multi[genres[i]].set_instance_color(_place[i], couleurs[i].darkened((1.0 - pv[i] / float(PV[mats[i]])) * 0.5))
			continue
		vivants[i] = 0
		restants -= 1
		var nul := Transform3D(Basis.from_scale(Vector3.ZERO), centre_local(i))
		_multi[genres[i]].set_instance_transform(_place[i], nul)
		if _vitre[i] >= 0:
			_multi[Genre.VITRE].set_instance_transform(_vitre[i], nul)
		PhysicsServer3D.body_set_shape_disabled(_corps, i, true)
	for k: Decor in decors.duplicate():
		if k.perdu(self):
			decors.erase(k)
			k.queue_free()
	if surprise:
		surprise.charge()
	if pilotis:
		pilotis.charge()
	if restants > 0:
		PhysicsServer3D.body_set_space(_corps, get_world_3d().space)
