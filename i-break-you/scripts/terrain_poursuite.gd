class_name TerrainPoursuite
extends Monde
## La course-poursuite (voir Poursuite pour le parcours). Un film court, puis la bête poursuit la planche sur deux kilomètres et demi
## en broyant tout. Croqué, on repart du tronçon. Au bout, elle saute le ravin, reste accrochée au bord, et là on tape.

signal progresse(part: float)
signal termine(bilan: Dictionary)
signal croque_
signal nouveau_troncon(k: int)

enum E { FILM, FUITE, CROQUE, SAUT, DUEL, CHUTE, FINI }

const DALLE := 40.0
const COLONNES := [-78.0, -60.0, -46.0, -34.0, -24.0, -19.0, -15.0, -12.5, -10.5, -7.0, -3.5, 0.0, 3.5, 7.0, 10.5, 12.5, 15.0, 19.0, 24.0, 34.0, 46.0, 60.0, 78.0]
const LOIN := [34.0, 20.0, 32.0, 20.0, 30.0, 27.0]  ## Par tronçon : la bête ne se laisse guère distancer davantage. Plus près quand on la voit de face.
const PRES := 7.0  ## Si près, elle ralentit un peu : il reste une chance.
const CROC := 2.4
const REPRISE := 34.0  ## Son retard quand on repart.
const FILM := [2.7, 1.9]
const T_CROQUE := 1.25
const COUPS := 3
const MURS := [Color(1.0, 0.87, 0.55), Color(1.0, 0.68, 0.45), Color(0.7, 0.9, 0.84), Color(0.95, 0.47, 0.38), Color(1.0, 0.86, 0.6)]
const TOITS := [Color(0.93, 0.27, 0.25), Color(0.7, 0.36, 0.6), Color(0.2, 0.55, 0.78)]

var etape := E.FILM
var t := 0.0
var bete := Hippopotanorme.new()
var s_bete := -72.0  ## Où en sont ses dents.
var v_bete := 0.0
var troncon := 0
var reprise := 0.0  ## Où l'on repart.
var croques := 0
var ramassees := 0
var chrono := 0.0
var coups := 0
var poses: Array[Dictionary] = []
var pieces_: PackedVector2Array
var pret := false
var _prises := PackedByteArray()  ## Une par pièce : 1 prise.
var _prises_reprise := PackedByteArray()
var _mm_pieces := MultiMesh.new()
var _suivant := 0  ## Le premier élément qu'elle n'a pas encore avalé.
var _dalles: Array[Node3D] = []
var _boulons: Array[Dictionary] = []
var _recharge := 3.0
var _n_boulon := 0
var _gronde := AudioStreamPlayer.new()
var _masse: MeshInstance3D
var _corps_bete := StaticBody3D.new()
var _repris := false
var _mange := 0.0
var _pas := 0


func _init() -> void:
	zone = "poursuite"
	sol.free()
	sol = SolDefi.new()  # Seulement pour ceux qui l'interrogent : le vrai sol est fait de dalles, plus bas.
	camera.free()
	camera = CameraPoursuite.new()
	_magasin_dit = true
	poses = Poursuite.elements()
	pieces_ = Poursuite.pieces()
	_prises.resize(pieces_.size())
	_prises_reprise = _prises.duplicate()


func _exit_tree() -> void:
	super()
	Jeu.presse_musique(1.0)
	for n: Node in [plaine, montagne, livraisons, passages, barrages, camps, sol, voisinage]:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


func vue() -> CameraPoursuite:
	return camera as CameraPoursuite


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _terrain() -> void:
	plan = Carte.new()
	plan.zone = zone
	_eaux(false)
	_nuages_ciel()
	for n in nuages:
		n.position = Vector3(_rng.randf_range(-190, 190), _rng.randf_range(58, 92), _rng.randf_range(-2700, 60))


func _construit() -> void:
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	livraisons.monde = self
	plaine.monde = self
	voisinage.monde = self
	butin.ferme = true
	reprises.visible = false
	add_child(bete)
	var son: AudioStreamWAV = load("res://sons/broyeur.wav").duplicate()
	son.loop_mode = AudioStreamWAV.LOOP_FORWARD
	son.loop_end = son.data.size() / 2
	_gronde.stream = son
	add_child(_gronde)


## Tout ce qu'il y a à construire, en petits morceaux.
func _chantier() -> Array[Callable]:
	var l: Array[Callable] = []
	for k in int((Poursuite.FIN - Poursuite.DEBUT) / DALLE):
		l.append(_dalle.bind(Poursuite.DEBUT + k * DALLE))
	for k in poses.size():
		l.append(_pose_element.bind(k))
	l.append(_pose_pieces)
	l.append(func() -> void:
		add_child(eau)
		for h in herbes:
			h.monde = self
			add_child(h))
	return l


## Construit le parcours pendant que l'écran de chargement s'anime.
func peuple() -> void:
	process_mode = PROCESS_MODE_DISABLED
	var l := _chantier()
	var depuis := Time.get_ticks_msec()
	for k in l.size():
		l[k].call()
		if Time.get_ticks_msec() - depuis > 12:
			progresse.emit(float(k + 1) / l.size())
			await get_tree().process_frame
			depuis = Time.get_ticks_msec()
	progresse.emit(1.0)
	process_mode = PROCESS_MODE_INHERIT
	pret = true


static func _normale(s: float, d: float) -> Vector3:
	var gx := Poursuite.hauteur(s, d - 0.8) - Poursuite.hauteur(s, d + 0.8)
	var gz := Poursuite.hauteur(s + 0.8, d) - Poursuite.hauteur(s - 0.8, d)
	return Vector3(gx, 1.6, gz).normalized()


static func _teinte(s: float, d: float, y: float) -> Color:
	if absf(d) < Poursuite.ROUTE:
		return Color(Poursuite.teinte(s, "route"), 0.0)
	var c := Poursuite.teinte(s, "herbe")
	if s > 1925.0:  # La roche du canyon, par couches.
		return Color(c.darkened(0.1 * (floori(y / 2.4 + 0.3 * sin(s * 0.05)) % 3)), 0.0) if absf(d) > 11.0 or y < -5.0 else c
	return Monde.teinte_relief(c, y)


## Quarante mètres de route et de collines : le maillage, sa collision, et les arbres du fond.
func _dalle(s0: float) -> void:
	var f := Formes.new()
	var points := PackedVector3Array()
	var rangs := []
	var s := s0
	while s < s0 + DALLE - 0.01:
		rangs.append(s)
		s += 2.5
	rangs.append(s0 + DALLE)
	for bord: float in Poursuite.RAVIN:  # Des bords francs, pas des pentes.
		if bord > s0 and bord < s0 + DALLE:
			rangs.append_array([bord - 0.3, bord + 0.05])
	rangs.sort()
	for i in rangs.size() - 1:
		var a: float = rangs[i]
		var b: float = rangs[i + 1]
		if b - a < 0.01:
			continue
		for j in COLONNES.size() - 1:
			var d0: float = COLONNES[j]
			var d1: float = COLONNES[j + 1]
			var p: Array[Vector3] = [Poursuite.point(a, d0), Poursuite.point(b, d0), Poursuite.point(b, d1), Poursuite.point(a, d1)]
			var n: Array[Vector3] = [_normale(a, d0), _normale(b, d0), _normale(b, d1), _normale(a, d1)]
			if absf(p[0].y - p[1].y) > 8.0:  # La paroi du ravin.
				var plat := (p[1] - p[0]).cross(p[3] - p[0]).normalized() * (1.0 if p[0].y > p[1].y else 1.0)
				n = [plat, plat, plat, plat]
			var dm := (d0 + d1) * 0.5
			var c: Array[Color] = []
			for q in 4:
				c.append(_teinte([a, b, b, a][q], dm if absf(dm) < 11.0 else [d0, d0, d1, d1][q], p[q].y))
			f.lisse3([p[0], p[1], p[2]], [n[0], n[1], n[2]], [c[0], c[1], c[2]])
			f.lisse3([p[0], p[2], p[3]], [n[0], n[2], n[3]], [c[0], c[2], c[3]])
			points.append_array(PackedVector3Array([p[0], p[1], p[2], p[0], p[2], p[3]]))
	s = s0
	while s < s0 + DALLE - 1.0:  # Les pointillés, peints au milieu.
		if Poursuite.hauteur(s + 3.0, 0) > -20.0 and Poursuite.hauteur(s, 0) > -20.0:
			var q: Array[Vector3] = []
			for u: Array in [[s, -0.2], [s + 3.0, -0.2], [s + 3.0, 0.2], [s, 0.2]]:
				q.append(Poursuite.point(u[0], u[1]) + Vector3.UP * 0.06)
			var blanc := Color(1.0, 0.96, 0.8, 0.0)
			f.lisse3([q[0], q[1], q[2]], [Vector3.UP, Vector3.UP, Vector3.UP], [blanc, blanc, blanc])
			f.lisse3([q[0], q[2], q[3]], [Vector3.UP, Vector3.UP, Vector3.UP], [blanc, blanc, blanc])
		s += 8.0
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	var forme := CollisionShape3D.new()
	var c := ConcavePolygonShape3D.new()
	c.backface_collision = true
	c.set_faces(points)
	forme.shape = c
	corps.add_child(forme)
	var m := f.noeud(false)
	m.material_override = Formes.materiau_sol()
	corps.add_child(m)
	corps.set_meta("s", s0)
	add_child(corps)
	_dalles.append(corps)
	_arbres_du_fond(corps, s0)


func _arbres_du_fond(parent: Node3D, s0: float) -> void:
	if s0 > 1880.0 or (s0 > 1460.0 and s0 < 1520.0):
		return
	var gris := s0 >= 1520.0
	var foret := s0 > 960.0 and not gris
	var de := RandomNumberGenerator.new()
	de.seed = int(s0) + 5000
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = Modeles.de_foret("sapin") if not gris else Formes.new().boite(Vector3(3.0, 9.0, 3.0), Vector3(0, 4.5, 0), Color.WHITE).boite(Vector3(1.0, 3.0, 1.0), Vector3(0.6, 10.0, 0), Color.WHITE).maillage()
	mm.instance_count = 26 if foret else 12
	for k in mm.instance_count:
		var d := de.randf_range(24.0, 62.0) * (1.0 if k % 2 else -1.0)
		var s := s0 + de.randf() * DALLE
		var e := de.randf_range(1.2, 2.0) if not gris else de.randf_range(0.8, 1.9)
		mm.set_instance_transform(k, Transform3D(Basis(Vector3.UP, de.randf() * TAU).scaled(Vector3.ONE * e), Poursuite.point(s, d) + Vector3.DOWN * 0.3))
		mm.set_instance_color(k, Modeles.NUANCES.sapin[k % Modeles.NUANCES.sapin.size()] if not gris else GRIS[k % 4].darkened(0.15))
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	parent.add_child(n)


# --- Ce qui est posé dessus ---------------------------------------------------------

func _replat(x: float, z: float, _blocs: Vector2i) -> Vector3:
	return Vector3(x, hauteur(x, z) - 0.25, z)


func _pose_element(k: int) -> void:
	var e := poses[k]
	var p := Poursuite.point(e.s, e.d)
	var cap := Poursuite.cap(e.s)
	e.abime = false
	match e.genre:
		"objet":
			var o := _objet(e.quoi, p.x, p.z, cap + e.rot)
			o.get_child(0).visibility_range_end = 230.0
			if e.quoi == "barriere" or e.quoi == "sacs" or e.quoi == "benne":
				o.collision_layer = 32  # Rien n'arrête la planche net : elle percute, et repart.
			e.noeud = o
		"maison", "tour":
			_rng.seed = 40 + e.graine
			var tour: bool = e.genre == "tour"
			var b: Vector3i = e.blocs
			var n: int = e.teinte
			e.noeud = _batiment(p.x, p.z, b.x, b.z, b.y, Batiment.Mat.BOIS if not tour else Batiment.Mat.BRIQUE, MURS[n % 5] if not tour else GRIS[n % 4],
				TOITS[n % 3] if not tour else Color(0.88, 0.2, 0.2), not tour)
		"rampe":
			e.noeud = _rampe(e)
		"tapis":
			e.noeud = _tapis(p, cap)
		"tronc":
			e.noeud = _tronc(p, cap)


## Un tremplin de planches : on monte par le sud.
func _rampe(e: Dictionary) -> Node3D:
	var n := StaticBody3D.new()
	n.collision_layer = 1
	n.collision_mask = 0
	var pied := Poursuite.point(e.s, e.d)
	var bout := Poursuite.point(e.s + e.long, e.d)
	bout.y = maxf(bout.y, pied.y) + e.haut
	var l: float = e.large * 0.5
	var u := (bout - pied) * Vector3(1, 0, 1)
	var cote := u.normalized().cross(Vector3.UP) * l
	var f := Formes.new()
	var bas := pied + Vector3.DOWN * 0.15
	var bois := Color(0.86, 0.58, 0.3)
	for k in 6:
		var a := bas.lerp(bout, k / 6.0)
		var b := bas.lerp(bout, (k + 0.94) / 6.0)
		var c := bois.darkened(0.12 * (k % 2)) if k < 5 else Color(1.0, 0.8, 0.2)
		f.triangle(a - cote, b - cote, b + cote, c)
		f.triangle(a - cote, b + cote, a + cote, c)
	var sous := Vector3(bout.x, bas.y - 1.5, bout.z)
	var creux := bas + Vector3.DOWN * 1.5
	var flanc := bois.darkened(0.35)
	for x: float in [-1.0, 1.0]:
		var t3 := [bas + cote * x, bout + cote * x, sous + cote * x, creux + cote * x]
		if x > 0.0:
			t3.reverse()
		f.triangle(t3[2], t3[1], t3[0], flanc)
		f.triangle(t3[3], t3[2], t3[0], flanc)
	f.triangle(sous - cote, sous + cote, bout + cote, flanc.darkened(0.2))
	f.triangle(sous - cote, bout + cote, bout - cote, flanc.darkened(0.2))
	n.add_child(f.noeud())
	var s := CollisionShape3D.new()
	var c := ConvexPolygonShape3D.new()
	c.points = PackedVector3Array([bas - cote, bas + cote, bout - cote, bout + cote, sous - cote, sous + cote, creux - cote, creux + cote])
	s.shape = c
	n.add_child(s)
	add_child(n)
	return n


## Trois chevrons qui donnent du turbo.
func _tapis(p: Vector3, cap: float) -> Node3D:
	var f := Formes.new()
	for k in 3:
		var z := 1.8 - 1.8 * k
		for x: float in [-1.0, 1.0]:
			f.boite(Vector3(2.2, 0.1, 0.8), Vector3(0.85 * x, 0.1, z), Color(1.0, 0.62, 0.15) if k % 2 else Color(1.0, 0.85, 0.25), Vector3(0, -0.6 * x, 0))
	var n := f.noeud()
	n.transform = Transform3D(Basis(Vector3.UP, cap), p)
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)
	return n


func _tronc(p: Vector3, cap: float) -> Node3D:
	var f := Formes.new()
	f.cylindre(0.85, 0.7, 19.0, Vector3(0, 0.75, 0), Color(0.55, 0.36, 0.24), Vector3(0, 0, PI / 2), 9)
	f.cylindre(0.87, 0.87, 0.3, Vector3(9.5, 0.75, 0), Color(0.95, 0.78, 0.5), Vector3(0, 0, PI / 2), 9)
	f.cylindre(0.72, 0.72, 0.3, Vector3(-9.5, 0.75, 0), Color(0.95, 0.78, 0.5), Vector3(0, 0, PI / 2), 9)
	for x: float in [-6.0, -1.5, 3.0, 6.5]:
		f.cylindre(0.22, 0.1, 1.1, Vector3(x, 1.5, 0.2), Color(0.45, 0.29, 0.2), Vector3(0.4, 0, 0.3), 6)
		f.boule(Vector3(0.9, 0.18, 0.7), Vector3(x + 1.6, 1.5, 0), Color(0.45, 0.78, 0.35), 7, 3)
	var n := f.noeud()
	n.transform = Transform3D(Basis(Vector3.UP, cap), p)
	add_child(n)
	return n


## Remet à neuf tout ce qui a bougé depuis cet endroit.
func _refait(depuis: float) -> void:
	for m: Morceau in destruction.morceaux.duplicate():
		destruction.morceau_fini(m)
	for i in destruction.nombre():
		if destruction._ages[i] >= 0.0:
			destruction._ages[i] = 7.0
	for b in _boulons:
		b.noeud.queue_free()
	_boulons.clear()
	for k in poses.size():
		var e := poses[k]
		if e.s < depuis - 25.0:
			continue
		var n: Variant = e.noeud
		var la := is_instance_valid(n) and not (n as Node).is_queued_for_deletion()
		var neuf: bool = la and n.visible and not e.abime
		if neuf and n is Batiment:
			neuf = n.intact
		elif neuf and n is Objet:
			neuf = not n._parti and n.perdues.is_empty() and n.pv >= 1.0
		if neuf:
			continue
		if la:
			if n is Batiment:
				batiments.erase(n)
			elif n is Objet:
				objets.erase(n)
				objets_partis.erase(n)
			n.queue_free()
		_pose_element(k)
	_suivant = 0
	while _suivant < poses.size() and poses[_suivant].s < s_bete:
		_suivant += 1


func _pose_pieces() -> void:
	_mm_pieces.transform_format = MultiMesh.TRANSFORM_3D
	_mm_pieces.use_colors = true
	_mm_pieces.mesh = butin.maillage(Butin.Q.PIECE)
	_mm_pieces.instance_count = 40
	for k in 40:
		_mm_pieces.set_instance_color(k, Color.WHITE)
	var n := MultiMeshInstance3D.new()
	n.multimesh = _mm_pieces
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-100, -50, -2700), Vector3(200, 100, 2900))
	add_child(n)


## Seules les pièces proches existent vraiment : quarante au plus, qui tournent.
func _anime_pieces() -> void:
	var s := -heros.position.z
	var n := 0
	var u := Basis(Vector3.UP, Time.get_ticks_msec() * 0.005).scaled(Vector3.ONE * 1.9)
	for k in pieces_.size():
		var p := pieces_[k]
		if p.x < s - 26.0 or _prises[k]:
			continue
		if p.x > s + 130.0 or n >= 40:
			break
		_mm_pieces.set_instance_transform(n, Transform3D(u, Poursuite.point(p.x, p.y) + Vector3.UP * (1.4 + 0.15 * sin(p.x + Time.get_ticks_msec() * 0.004))))
		n += 1
	_mm_pieces.visible_instance_count = n


func _ramasse() -> void:
	var h := heros.position
	for k in pieces_.size():
		var p := pieces_[k]
		if p.x > -h.z + 4.0:
			break
		if _prises[k] or p.x < -h.z - 4.0:
			continue
		var q := Poursuite.point(p.x, p.y)
		if Vector2(q.x - h.x, q.z - h.z).length() < 2.3 and absf(q.y - h.y) < 4.0:
			_prises[k] = 1
			ramassees += 1
			heros.planche.turbo = minf(1.0, heros.planche.turbo + 0.035)
			Jeu.son("ting", -8.0, 1.0 + 0.07 * (k % 8))


# --- Le terrain -----------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return Poursuite.hauteur(-z, x - Poursuite.axe(-z))


func hauteur_neuve(x: float, z: float) -> float:
	return hauteur(x, z)


func sol_sous(p: Vector3) -> float:
	return hauteur(p.x, p.z)


func herbe_ici(x: float, z: float) -> Variant:
	var s := -z
	var d := x - Poursuite.axe(s)
	if absf(d) < Poursuite.ROUTE + 0.5 or absf(d) > 70.0 or s < Poursuite.DEBUT or s > 1920.0:
		return Color.TRANSPARENT
	return Poursuite.teinte(s, "herbe")


func jouable(p: Vector3) -> Vector3:
	var s := clampf(-p.z, Poursuite.DEBUT + 25.0, Poursuite.FIN - 40.0)
	if etape in [E.DUEL, E.CHUTE, E.FINI]:
		s = maxf(s, Poursuite.RAVIN[1] + 1.5)
	var l := Poursuite.large(s)
	return Vector3(clampf(p.x, Poursuite.axe(s) - l, Poursuite.axe(s) + l), p.y, -s)


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


## Ici, le sol tient bon : il a déjà assez à faire.
func arrache_sol(pos: Vector3, rayon: float, _profondeur: float, dir: Vector3) -> void:
	destruction.plaques(pos, rayon, dir)


func places_reprises() -> Array:
	return []


func _installe_habitants() -> void:
	pass


func _envoie_renfort() -> void:
	pass


func gagne_xp(_n: int) -> void:
	pass


func sauvable() -> bool:
	return false


func _maj_objectif() -> void:
	cible = null


func grande_quete() -> Dictionary:
	return {"nom": "L'Hippopotanorme", "resume": "Une seule consigne : devant.",
		"etapes": range(3).map(func(m: int) -> Array: return [["Arriver au bout", "Deux croqués au plus", "Ne pas se faire croquer"][m], Poursuite.medaille() > m])}


# --- Déroulement ------------------------------------------------------------------

## vite : on recommence, le film est déjà connu.
func commence(_niveau_depart := 0, vite := false) -> void:
	partie = Poursuite.PARTIE
	heros.position = Poursuite.point(Poursuite.DEPART) + Vector3.UP * 0.1
	super(Poursuite.NIVEAU)
	heros.carrure.points = 0
	heros.competences.points = 0
	heros.increvable = true
	heros.interdit = true
	heros.sobre = true
	heros.fardeau.ferme = true
	heros.planche.verrouillee = true
	heros.planche.auto = true
	bombes.stock = 0
	_gronde.volume_db = -60.0
	if Jeu.reglages.son:
		_gronde.play()
	Jeu.presse_musique(1.14)
	heros.fige = true
	if vite:
		heros.mains_vides = true
		s_bete = Poursuite.DEPART - REPRISE
		_place_bete()
		_pars()
	else:
		heros.tourne_vers(Vector3.BACK)
		_passe(E.FILM)


func _passe(e: E) -> void:
	etape = e
	t = 0.0


func passe_film() -> void:
	if etape == E.FILM:
		s_bete = maxf(s_bete, Poursuite.DEPART - REPRISE)
		if is_instance_valid(_masse):
			_masse.queue_free()
		_pars()


## Il saute sur sa planche, et c'est parti.
func _pars() -> void:
	vue().plan = {}
	vue().fuite = true
	vue().de_face = Poursuite.TRONCONS[troncon].face
	heros.mains_vides = true
	heros.fige = false
	heros._cap = Poursuite.cap(-heros.position.z)
	heros.velocity = heros.avant() * 14.0
	if not heros.planche.active:
		heros.planche.monte()
	heros.planche.turbo = 1.0
	v_bete = 16.0
	_recharge = 3.5
	_passe(E.FUITE)


func _physics_process(dt: float) -> void:
	if not en_jeu:
		return
	t += dt
	_pas += 1
	match etape:
		E.FILM:
			_film(dt)
		E.FUITE:
			_fuite(dt)
		E.CROQUE:
			_croque(dt)
		E.SAUT:
			_saut(dt)
		E.DUEL:
			_duel(dt)
		E.CHUTE:
			_chute(dt)
	_ambiance_bete(dt)
	_anime_pieces()


func ecart_bete() -> float:
	return -heros.position.z - s_bete


func _place_bete() -> void:
	var d := clampf(Poursuite.ecart(heros.position), -6.0, 6.0) * 0.5 if etape == E.FUITE else 0.0
	var avant := bete.position
	var p := Poursuite.point(s_bete, d)
	var pied := Poursuite.hauteur(maxf(s_bete - 18.0, Poursuite.DEBUT + 1.0), 0.0)
	p.x = lerpf(avant.x, p.x, 0.12) if etape == E.FUITE else p.x
	bete.position = p
	bete.rotation = Vector3(atan2(p.y - pied, 18.0), Poursuite.cap(s_bete - 8.0), 0)


func _ambiance_bete(dt: float) -> void:
	var g := ecart_bete()
	var pres := clampf(1.0 - g / 40.0, 0.0, 1.0)
	bete.allure = v_bete
	bete.colere = pres
	bete.regarde(heros.position + Vector3.UP)
	var fort := lerpf(-19.0, -3.0, pres) if etape in [E.FUITE, E.FILM, E.SAUT, E.DUEL] else -60.0
	_gronde.volume_db = lerpf(_gronde.volume_db, fort, minf(1.0, dt * 5.0))
	_gronde.pitch_scale = 0.8 + 0.012 * v_bete + 0.15 * pres
	if etape in [E.FUITE, E.FILM] and _pas % 14 == 0 and g < 60.0:
		secousse(heros.position, 0.12 + 0.34 * pres * pres)


# --- Le film ----------------------------------------------------------------------

func _film(dt: float) -> void:
	v_bete = 15.0 if t < FILM[0] else 3.0
	s_bete = minf(s_bete + v_bete * dt, Poursuite.DEPART - 24.0)
	_place_bete()
	_broie()
	bete.bouche = 0.65 + 0.35 * sin(t * 6.0) if t < 1.0 else 1.0
	if t < FILM[0]:  # Au ras du sol, devant elle : elle grandit jusqu'à remplir l'image.
		var u := t / FILM[0]
		vue().plan = {"de": Poursuite.point(-8.0, lerpf(-9.0, -5.5, u)) + Vector3.UP * lerpf(2.2, 1.4, u), "vers": bete.position + Vector3.UP * lerpf(6.0, 8.5, u) + Vector3(0, 0, -2.0)}
		if t - dt < 0.75 and t >= 0.75:
			Jeu.son("rugit", 4.0, 0.9)
			secousse(heros.position, 1.0)
		return
	var v := t - FILM[0]  # Puis derrière Ibrek, tout petit, sa masse levée.
	vue().plan = {"de": Poursuite.point(Poursuite.DEPART + 7.0, 2.8) + Vector3.UP * 1.3, "vers": Poursuite.point(Poursuite.DEPART - 8.0, 0.0) + Vector3.UP * 4.6}
	if v - dt < 0.35 and v >= 0.35:
		_avale_la_masse()
	if v >= FILM[1]:
		_pars()


## Elle aspire sa masse : le voilà les mains vides.
func _avale_la_masse() -> void:
	heros.mains_vides = true
	_masse = MeshInstance3D.new()
	_masse.mesh = Heros.maillage_arme(Puissance.arme(Poursuite.NIVEAU))
	add_child(_masse)
	var de := heros.position + Vector3(0.8, 2.6, 0.4)
	_masse.position = de
	Jeu.son("aspire", 2.0, 1.2)
	var tw := _masse.create_tween()
	tw.tween_method(func(u: float) -> void:
		_masse.global_position = de.lerp(bete.gorge(), u) + Vector3.UP * 3.0 * sin(PI * u)
		_masse.rotation = Vector3(u * 14.0, u * 9.0, 0), 0.0, 1.0, 0.75).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		_masse.queue_free()
		Jeu.son("croc", 4.0)
		bete.bouche = 0.0
		destruction.texte(bete.position + Vector3(-9, 15, -4), "GLOUPS !", Color(1.0, 0.8, 0.2), 1.9))


# --- La fuite ---------------------------------------------------------------------

func _fuite(dt: float) -> void:
	var h := heros
	var s := -h.position.z
	chrono += dt
	var k := Poursuite.troncon(s)
	if k > troncon:
		_entre(k)
	# La bête : son allure de tronçon, jamais trop loin, un peu de pitié tout près.
	var g := ecart_bete()
	var voulue: float = Poursuite.TRONCONS[troncon].vite
	var loin: float = LOIN[troncon]
	if g > loin:
		voulue = maxf(voulue, 23.0 + (g - loin) * 0.8)
	elif g < PRES:
		voulue *= 0.93
	v_bete = move_toward(v_bete, voulue, dt * 12.0)
	s_bete += v_bete * dt
	_place_bete()
	bete.bouche = (0.55 + 0.35 * sin(t * 7.0)) if g > 13.0 else (0.5 + 0.5 * signf(sin(t * 13.0)))
	if _pas % 200 == 0:
		Jeu.son("rugit", -4.0, randf_range(0.85, 1.05))
	_broie()
	_croise(s)
	_ramasse()
	_tire(dt)
	h.planche.miroir = -1.0 if vue().retournee > 0.5 else 1.0
	h.planche.cap_aide = Poursuite.cap(s + 5.0)
	vue().de_face = Poursuite.TRONCONS[troncon].face
	_teinte_air(s, dt)
	if s > Poursuite.RAVIN[0] and h.position.y < -7.0:
		_se_fait_croquer(true)
	elif s > Poursuite.RAVIN[1] + 3.0 and h.planche.en_air <= 0.0:
		_arrive()
	elif g < CROC and s < Poursuite.RAVIN[0]:
		_se_fait_croquer()


func _entre(k: int) -> void:
	troncon = k
	reprise = Poursuite.TRONCONS[k].s + 6.0
	_prises_reprise = _prises.duplicate()
	nouveau_troncon.emit(k)


func _teinte_air(s: float, dt: float) -> void:
	var vers: Color = [Color(0.7, 0.87, 1.0), Color(0.78, 0.9, 1.0), Color(0.62, 0.86, 0.82), Color(0.74, 0.76, 0.84), Color(1.0, 0.82, 0.68), Color(1.0, 0.8, 0.66)][Poursuite.troncon(s)]
	ambiance.fog_light_color = ambiance.fog_light_color.lerp(vers, minf(1.0, dt * 0.8))


## Ce qu'elle croque : tout ce qui est devant ses dents, à droite et à gauche.
func _broie() -> void:
	fautif = false
	var n := 0
	while _suivant < poses.size() and poses[_suivant].s < s_bete + 3.0:
		var e := poses[_suivant]
		_suivant += 1
		if not is_instance_valid(e.noeud):
			continue
		e.abime = true
		if e.noeud is Objet:
			var o: Objet = e.noeud
			if not o._parti:
				var elan := Vector3(randf_range(-5, 5), randf_range(7, 13), -randf_range(4, 20))
				o.encaisse(999.0, elan, self)
				if o.quoi in ["citadine", "tacot", "fourgon", "tracteur", "benne"]:
					destruction.texte(o.position + Vector3.UP * 4.0, ["CRUNCH !", "MIAM !", "CROC !", "SCROUNCH !"].pick_random(), Color(1.0, 0.8, 0.3), 1.8)
				n += 1
		elif not e.noeud is Batiment:
			e.noeud.visible = false
			if e.genre == "rampe":
				(e.noeud as StaticBody3D).collision_layer = 0
	if _pas % 4 == 0:
		for b in batiments:
			var s := -b.position.z
			if b.restants == 0 or s < s_bete - 22.0 or s > s_bete + 9.0:
				continue
			var cote := signf(Poursuite.ecart(b.position))
			var c := Vector3(bete.position.x + cote * 8.5, b.position.y + 3.5, -(s_bete + 1.5))
			for y: float in ([0.0, 7.0] if b.taille.y > 6 else [0.0]):
				n += b.frappe(c + Vector3.UP * y, 6.8, 999.0, Vector3(randf_range(-6, 6), 8.0, -randf_range(6, 17)))
	for b in batiments:
		if -b.position.z < s_bete - 34.0:
			b.visible = false
	fautif = true
	if n > 0:
		destruction.poussiere(bete.position + Vector3(randf_range(-8, 8), 2.0, -2.0), 4.0, Color(0.88, 0.82, 0.72))
		Jeu.son("casse", -3.0, 0.8)
		if _mange < t:
			_mange = t + 0.4
			secousse(heros.position, 0.45)


## Tapis et troncs couchés : ce que la planche franchit en passant.
func _croise(s: float) -> void:
	var h := heros
	var d := Poursuite.ecart(h.position)
	for k in range(_suivant, poses.size()):
		var e := poses[k]
		if e.s > s + 1.0:
			break
		if e.abime or not e.genre in ["tapis", "tronc"] or e.s < s - 3.0:
			continue
		if e.genre == "tapis" and absf(d - e.d) < 2.9 and h.planche.en_air < 0.2:
			e.abime = true  # Une fois par passage.
			h.planche.turbo = 1.0
			var a := h.avant()
			h.velocity += a * 8.0
			Jeu.son("envol", -4.0, 1.4)
			destruction.texte(h.position + Vector3.UP * 3.0, ["ZOUUU !", "PLUS VITE !", "VROUF !"].pick_random(), Color(1.0, 0.75, 0.25), 1.2)
		elif e.genre == "tronc" and absf(d) < 9.8:
			e.abime = true
			if h.position.y > Poursuite.hauteur(e.s, d) + 1.75:
				continue
			e.noeud.visible = false
			for i in 12:
				destruction.debris(Poursuite.point(e.s, -9.0 + 1.6 * i) + Vector3.UP, Color(0.6, 0.4, 0.26), h.velocity * 0.7 + Vector3.UP * 4.0)
			_cogne(0.42)


func _cogne(garde: float) -> void:
	heros.velocity.x *= garde
	heros.velocity.z *= garde
	heros.planche._bosse(18.0)


## Elle crache des écrous géants. Un disque rouge dit où ils tombent.
func _tire(dt: float) -> void:
	for k in range(_boulons.size() - 1, -1, -1):
		var b := _boulons[k]
		b.t += dt / 1.45
		var u: float = minf(b.t, 1.0)
		b.noeud.position = (b.de as Vector3).lerp(b.vers, u) + Vector3.UP * 13.0 * sin(PI * u)
		b.noeud.rotation += Vector3(7, 3, 0) * dt
		zones.disque(b.cle, b.vers, 3.6, Zones.DANGER, u)
		if u >= 1.0:
			_boulons.remove_at(k)
			b.noeud.queue_free()
			destruction.poussiere(b.vers + Vector3.UP, 3.4, Color(0.9, 0.8, 0.66))
			destruction.plaques(b.vers, 4.0, Vector3.ZERO)
			Jeu.son("boum", -3.0, 1.3)
			secousse(b.vers, 0.5)
			if heros.position.distance_to(b.vers) < 3.9:
				_cogne(0.4)
	_recharge -= dt
	if _recharge > 0.0 or not troncon in [0, 2, 4] or vue().retournee > 0.1 or -heros.position.z < 230.0:
		return
	_recharge = [2.9, 0.0, 2.6, 0.0, 1.9][troncon]
	var s := -heros.position.z + maxf(heros.velocity.length(), 15.0) * 1.45 + randf_range(-2.0, 5.0)
	if Poursuite.troncon(s) != troncon:
		return
	var n := Formes.new().cylindre(1.5, 1.5, 1.0, Vector3.ZERO, Color(1.0, 0.78, 0.25), Vector3.ZERO, 6).cylindre(0.75, 0.75, 1.06, Vector3.ZERO, Color(0.3, 0.25, 0.35), Vector3.ZERO, 9).noeud()
	add_child(n)
	n.position = bete.gorge()
	_n_boulon += 1
	# Une fois sur deux sur le bon chemin, sinon droit devant lui : il faut bouger, mais il reste toujours un côté libre.
	var d := clampf(Poursuite.ecart(heros.position) if _n_boulon % 2 else Poursuite.chemin(s), -6.5, 6.5)
	_boulons.append({"de": n.position, "vers": Poursuite.point(s, d), "t": 0.0, "noeud": n, "cle": "ecrou%d" % _n_boulon})
	Jeu.son("roquette", -5.0, 0.7)


# --- Croqué -----------------------------------------------------------------------

func _se_fait_croquer(tombe := false) -> void:
	croques += 1
	_repris = false
	_passe(E.CROQUE)
	bete.bouche = 0.0
	heros.fige = true
	heros.velocity = Vector3.ZERO
	Jeu.son("croc" if not tombe else "tarzan", 5.0)
	Jeu.vibre(220)
	secousse(heros.position, 1.1)
	croque_.emit()


func _croque(_dt: float) -> void:
	v_bete = 0.0
	heros.velocity = Vector3.ZERO
	if t > 0.5 and not _repris:  # Les dents sont fermées sur l'écran : on remet tout en place derrière.
		_repris = true
		_reprends_ici()
	if t > T_CROQUE:
		_pars()


func _reprends_ici() -> void:
	if heros.planche.active:
		heros.planche.descend()
	var s := maxf(reprise, Poursuite.DEPART)
	s_bete = s - REPRISE
	heros.position = Poursuite.point(s, Poursuite.chemin(s)) + Vector3.UP * 0.7
	heros.velocity = Vector3.ZERO
	heros._etourdi = 0.0
	troncon = Poursuite.troncon(s)
	_prises = _prises_reprise.duplicate()
	ramassees = _prises.count(1)
	_refait(s)
	for b in batiments:
		b.visible = -b.position.z > s_bete - 30.0
	bete.position.x = Poursuite.axe(s_bete)
	_place_bete()
	bete.bouche = 0.7
	vue().fuite = true
	vue().de_face = Poursuite.TRONCONS[troncon].face
	vue().recale()


# --- Le grand saut, puis le duel ----------------------------------------------------

## Il est de l'autre côté. Elle, elle n'a pas l'intention de s'arrêter.
func _arrive() -> void:
	_passe(E.SAUT)
	for b in _boulons:
		b.noeud.queue_free()
	_boulons.clear()
	heros.fige = true
	heros.planche.auto = false
	heros.planche.descend()
	heros.velocity = Vector3(0, 6, -9)
	heros.tourne_vers(Vector3.BACK)
	s_bete = maxf(s_bete, Poursuite.RAVIN[0] - 34.0)
	Jeu.son("rugit", 5.0, 0.8)


const ACCROC := 2442.0  ## Là où son menton se pose.


func _saut(dt: float) -> void:
	const ELAN := 0.9
	const VOL := 1.5
	var bord: float = Poursuite.RAVIN[0] - 2.0
	if t < ELAN:
		v_bete = 26.0
		s_bete = lerpf(maxf(s_bete, bord - 30.0), bord, clampf(dt * 4.0 / maxf(ELAN - t, 0.05), 0.0, 1.0))
		_place_bete()
		_broie()
		bete.bouche = 0.8
	elif t < ELAN + VOL:
		var u := (t - ELAN) / VOL
		s_bete = lerpf(bord, ACCROC, u)
		var y := lerpf(0.0, -Poursuite.PLUS_BAS - 1.2, u) + 11.0 * sin(PI * u)
		bete.position = Vector3(Poursuite.axe(s_bete), y, -s_bete)
		bete.rotation = Vector3(lerpf(0.25, 0.62, u * u) if u > 0.3 else 0.25 * u / 0.3 + 0.15, 0, 0.1 * sin(u * PI))
		bete.bouche = 1.0
	elif bete.position.z != -ACCROC:
		s_bete = ACCROC
		_accroche()
		secousse(heros.position, 1.1)
		destruction.plaques(bete.position, 8.0, Vector3.FORWARD)
		destruction.poussiere(bete.position + Vector3.UP, 7.0, Color(0.95, 0.8, 0.65))
		destruction.texte(bete.position + Vector3.UP * 13.0, "BLONK !", Color(1.0, 0.8, 0.2), 3.0)
		Jeu.son("sol", 5.0)
		Jeu.vibre(300)
	# De côté, pour voir toute la bête en l'air au-dessus du vide.
	var de := Vector3(-27.0, 5.0, -Poursuite.RAVIN[1] - 16.0)
	vue().plan = {"de": de, "vers": Vector3(0, 4.0, lerpf(-Poursuite.RAVIN[0], -Poursuite.RAVIN[1] - 3.0, clampf(t / (ELAN + VOL), 0.0, 1.0)))}
	if t > ELAN + VOL + 1.0:
		_commence_duel()


## Le menton posé sur le bord, le derrière dans le vide.
func _accroche() -> void:
	bete.position = Vector3(Poursuite.axe(ACCROC), -Poursuite.PLUS_BAS - 1.2, -ACCROC)
	bete.rotation = Vector3(0.62, 0, 0)


func _commence_duel() -> void:
	_passe(E.DUEL)
	vue().plan = {}
	vue().fuite = false
	var s := ACCROC + 17.0
	heros.position = Vector3(Poursuite.axe(s), hauteur(Poursuite.axe(s), -s) + 0.1, -s)
	heros.velocity = Vector3.ZERO
	heros.fige = false
	heros.interdit = false
	heros.tourne_vers(Vector3.BACK)
	camera.debut()
	camera.lacet = PI
	camera.tangage = -0.12
	_corps_bete.collision_layer = 1
	_corps_bete.collision_mask = 0
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(17.0, 12.0, 8.0)
	c.shape = b
	_corps_bete.add_child(c)
	_corps_bete.position = Vector3(bete.position.x, bete.position.y + 5.0, -ACCROC + 3.4)
	add_child(_corps_bete)


func _duel(_dt: float) -> void:
	v_bete = 20.0 * maxf(0.0, sin(t * 3.0))  # Elle patine dans le vide.
	bete.bouche = 0.5 + 0.35 * sin(t * 4.0)
	var u := maxf(0.0, 1.0 - t * 2.5) if coups > 0 else 0.0
	bete.position.z = -ACCROC + 0.9 * coups + 1.6 * u
	bete.rotation = Vector3(0.62 + 0.06 * coups + 0.02 * sin(t * 9.0), 0, 0.05 * sin(t * 5.0) + 0.12 * u * sin(t * 40.0))


## Peut-on la toucher d'ici ?
func a_portee() -> bool:
	return etape == E.DUEL and heros.position.distance_to(_museau()) < 9.0


func _museau() -> Vector3:
	return Vector3(bete.position.x, bete.position.y + 2.5, bete.position.z - 1.0)


func _encaisse(centre: Vector3, rayon: float) -> int:
	if etape != E.DUEL or t < 0.35:
		return 0
	var m := _museau()
	if centre.distance_to(centre.clamp(m - Vector3(8.0, 4.0, 1.5), m + Vector3(8.0, 8.0, 3.0))) > rayon + 0.8:
		return 0
	coups += 1
	t = 0.0
	var dent := bete.perd_une_dent()
	if not dent.is_empty():
		epaves.lance(dent[0], dent[1], Vector3(randf_range(-6, 6), 15.0, -9.0))
	arret_sur_image(0.12)
	secousse(centre, 1.0)
	destruction.poussiere(centre, 4.0, Color(0.95, 0.9, 0.85))
	for k in 14:
		destruction.debris(centre + Vector3(randf_range(-3, 3), randf_range(0, 4), 0), [Hippopotanorme.PEAU, Hippopotanorme.IVOIRE, Hippopotanorme.JAUNE].pick_random(), Vector3(randf_range(-9, 9), 8.0, -8.0))
	Jeu.son("boum", 2.0, 1.1)
	Jeu.vibre(160)
	if coups == 1:
		_rend_la_masse()
	elif coups < COUPS:
		Jeu.son("rugit", 2.0, 1.25)
		destruction.texte(m + Vector3.UP * 9.0, "AÏE !", Color(1.0, 0.5, 0.4), 2.4)
	else:
		_lache()
	return 1


## Le premier coup de poing lui fait recracher la masse.
func _rend_la_masse() -> void:
	destruction.texte(_museau() + Vector3.UP * 8.0, "BEUARK !", Color(0.6, 0.95, 0.5), 2.4)
	Jeu.son("rot", 3.0)
	var n := MeshInstance3D.new()
	n.mesh = Heros.maillage_arme(Puissance.arme(Poursuite.NIVEAU))
	add_child(n)
	var de := bete.gorge()
	var tw := n.create_tween()
	tw.tween_method(func(u: float) -> void:
		n.position = de.lerp(heros.position + Vector3.UP * 2.2, u) + Vector3.UP * 7.0 * sin(PI * u)
		n.rotation = Vector3(u * 15.0, u * 6.0, 0), 0.0, 1.0, 0.8)
	tw.tween_callback(func() -> void:
		n.queue_free()
		heros.mains_vides = false
		Jeu.son("pret", 0.0, 0.8)
		destruction.texte(heros.position + Vector3.UP * 4.0, "MA MASSE !", Color(1.0, 0.85, 0.2), 1.6))


func _lache() -> void:
	_passe(E.CHUTE)
	heros.fige = true
	heros.interdit = true
	_corps_bete.collision_layer = 0
	chrono += 0.0
	Jeu.son("rugit", 5.0, 1.4)
	Jeu.presse_musique(1.0)
	destruction.texte(_museau() + Vector3.UP * 9.0, "OUPS !", Color(1.0, 0.85, 0.2), 3.2)


## Elle glisse, bascule, et disparaît au fond.
func _chute(dt: float) -> void:
	v_bete = 30.0
	bete.bouche = 1.0
	var u := maxf(0.0, t - 0.45)
	bete.position += Vector3(0, -30.0 * u, 3.5) * dt
	bete.rotation.x += dt * 0.9 * minf(u * 2.0, 1.0)
	vue().plan = {"de": Vector3(-23.0, 6.0, -Poursuite.RAVIN[1] - 17.0), "vers": Vector3(0, 1.0 - 3.0 * minf(u, 1.5), -Poursuite.RAVIN[1] + 1.0)}
	if t - dt < 2.05 and t >= 2.05:
		bete.visible = false
		bete.souffle(false)
		Jeu.son("sol", 6.0, 0.8)
		Jeu.son("boum", 6.0, 0.6)
		Jeu.vibre(500)
		secousse(heros.position, 1.1)
		var o := Vector3(0, -6.0, -(Poursuite.RAVIN[0] + Poursuite.RAVIN[1]) * 0.5)
		for k in 5:
			destruction.poussiere(o + Vector3(randf_range(-9, 9), 4.0 + 3.0 * k, randf_range(-3, 3)), 9.0, Color(1.0, 0.75, 0.5))
		for k in 60:
			destruction.debris(o + Vector3(randf_range(-7, 7), 8.0, randf_range(-3, 3)), [Hippopotanorme.PEAU, Hippopotanorme.CLAIR, Hippopotanorme.JAUNE, Hippopotanorme.ROUGE].pick_random(), Vector3(randf_range(-14, 14), randf_range(18, 34), randf_range(-14, 14)))
		heros.envol.anneau(o + Vector3.UP * 8.0, Vector3.UP, 38.0, 0.9, Color(1.0, 0.9, 0.7, 0.8))
		destruction.texte(o + Vector3.UP * 9.0, "KRAKABOUM !", Color(1.0, 0.55, 0.2), 5.0)
		ecarte_nuages(heros.position, Vector3.BACK)
	if t > 4.4:
		_finis()


func _finis() -> void:
	_passe(E.FINI)
	fini = true
	_gronde.stop()
	var ancien := {"TEMPS": Poursuite.record("TEMPS"), "PIECES": Poursuite.record("PIECES")}
	var avant := Poursuite.medaille()
	var neufs := Poursuite.retiens(croques, chrono, ramassees)
	termine.emit({"croques": croques, "temps": chrono, "pieces": ramassees, "sur": pieces_.size(), "medaille": Poursuite.medaille_pour(croques), "avant": avant,
		"records": neufs, "ancien": ancien, "blocs": blocs_casses})


func frappe_zone(centre: Vector3, rayon: float, degats: float, impulsion: Vector3, vient_du_heros := true) -> int:
	var n := super(centre, rayon, degats, impulsion, vient_du_heros)
	return n + (_encaisse(centre, rayon) if vient_du_heros else 0)


func fauche_zone(centre: Vector3, a: Vector3, portee: float, demi_angle: float, degats: float, force: int, couches: int, impulsion: Vector3) -> int:
	return super(centre, a, portee, demi_angle, degats, force, couches, impulsion) + _encaisse(centre + a * portee * 0.5, portee * 0.5)
