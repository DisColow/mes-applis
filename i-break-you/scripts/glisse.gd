class_name Glisse
extends Epreuve
## Une rivière souterraine à descendre en planche, contre un canard mécanique qui ne ralentit jamais.
## Les portes, le chrono et les médailles sont ceux des courses de la plaine (voir Plaine.Defi).

const LARGE := 8.0
const DEPART := 20.0  ## Où est la première porte, en mètres de rivière.
const TROP_LOIN := 44.0  ## À pied jusque-là : on le ramène, c'est une course de planche.
const CANARD := 62.0  ## Son temps.
const OR := 46.0
const ARGENT := 54.0
const PORTES := 12
const TRACE := [Vector2(0, -2), Vector2(0, -42), Vector2(-26, -86), Vector2(-82, -100), Vector2(-132, -72), Vector2(-152, -16), Vector2(-200, 10), Vector2(-250, -24),
	Vector2(-256, -88), Vector2(-216, -134), Vector2(-152, -150), Vector2(-112, -192), Vector2(-126, -246), Vector2(-180, -268), Vector2(-236, -242), Vector2(-290, -216),
	Vector2(-334, -244), Vector2(-338, -302), Vector2(-292, -338), Vector2(-234, -338)]

var ligne := PackedVector2Array()
var course := Course.new()
var _s := PackedFloat32Array()  ## Distance parcourue à chaque point.
var _sols := PackedFloat32Array()
var _canard := Node3D.new()
var _c := 0.0  ## Où en est le canard.
var _rang := 0  ## Où en est le héros, en points de la ligne.
var _devant := true
var _courait := false
var _anneaux: Array[Dictionary] = []
var _rebours := 0.0
var _gene: Array[Array] = []  ## Rochers et tremplins : [où, de quel côté passe le canard].


func prepare() -> void:
	ligne = Plaine.spline(TRACE, false, 6.0)
	var s := 0.0
	for k in ligne.size():
		if k:
			s += ligne[k].distance_to(ligne[k - 1])
		_s.append(s)
	for k in ligne.size():
		var u := _s[k]
		var calme := smoothstep(18.0, 60.0, u) * smoothstep(0.0, 50.0, longueur() - u)
		_sols.append(15.0 * (1.0 - smoothstep(20.0, longueur() - 20.0, u)) + calme * (1.7 * sin(u * 0.047) + 0.9 * sin(u * 0.11)))


func longueur() -> float:
	return _s[-1]


func maille() -> float:
	return 2.0


func combien() -> int:
	return 70


func plan() -> Array:
	var v := VESTIBULE.duplicate()
	v.sol = _sols[0]
	var hauts := PackedFloat32Array()
	for k in ligne.size():
		hauts.append(11.0 + 3.0 * sin(_s[k] * 0.03))
	return [v, {"pts": ligne, "demi": LARGE, "sol": _sols, "haut": hauts, "eau": 1.1},
		{"c": ligne[-1] + (ligne[-1] - ligne[-2]).normalized() * 12.0, "r": 15.0, "sol": _sols[-1], "haut": 12.5}]


func tresor() -> Vector4:
	var d := (ligne[-1] - ligne[-2]).normalized()
	var p := ligne[-1] - d * 7.0
	return Vector4(p.x, _sols[-1], p.y, atan2(-d.x, -d.y))


func libre(p: Vector2) -> bool:
	return p.distance_to(Vector2(0, 2)) > 6.0


## Un point de la rivière, à cette distance du départ et décalé sur le côté.
func point(s: float, cote := 0.0) -> Transform3D:
	var k := clampi(_s.bsearch(s) - 1, 0, ligne.size() - 2)
	var u := clampf((s - _s[k]) / (_s[k + 1] - _s[k]), 0.0, 1.0)
	var d := (ligne[k + 1] - ligne[k]).normalized()
	var d2 := (ligne[mini(k + 2, ligne.size() - 1)] - ligne[mini(k + 1, ligne.size() - 2)]).normalized()
	d = d.lerp(d2, u).normalized()
	var p := ligne[k].lerp(ligne[k + 1], u) + d.orthogonal() * -cote
	return Transform3D(Basis.looking_at(Vector3(d.x, 0, d.y)), Vector3(p.x, lerpf(_sols[k], _sols[k + 1], u), p.y))


func nom() -> String:
	return "Battre le canard à la course"


func monte() -> void:
	course.monde = g
	g.plaine.free()
	g.plaine = course
	_portes()
	_obstacles()
	_dessine_canard()
	course.arrivee.connect(_sur_arrivee)


func regle_heros() -> void:
	g.heros.planche.verrouillee = false


func objectif() -> String:
	if course.defi:
		return "Bats le canard"
	return "Sors ta planche et passe la première porte"


func repere() -> Node3D:
	return null if course.defi else course.defis[0].noeuds[0]


func en_cours() -> bool:
	return course.defi != null


func deja_faite() -> void:
	super()
	_canard.visible = false


# --- Le décor ------------------------------------------------------------------------

func _portes() -> void:
	var d := Plaine.Defi.new()
	d.nom = "RIVIÈRE AUX CANARDS"
	d.or_ = OR
	d.argent = ARGENT
	d.large = 5.6
	for k in PORTES + 1:
		var t := point(lerpf(DEPART, longueur() - 14.0, float(k) / PORTES))
		d.portes.append(t)
		var coul := Color(1.0, 0.78, 0.18) if k == 0 else (Color(0.95, 0.35, 0.3) if k == PORTES else Color(0.35, 0.9, 0.95))
		var f := Formes.new()
		for s: float in [-1.0, 1.0]:
			f.cylindre(0.22, 0.16, 6.2, Vector3(s * d.large, 2.2, 0), Color(0.95, 0.93, 0.88), Vector3.ZERO, 7)
			f.boite(Vector3.ONE * 0.6, Vector3(s * d.large, 5.3, 0), coul, Vector3(0.6, 0.6, 0))
		f.boite(Vector3(d.large * 2.0, 0.8, 0.14), Vector3(0, 4.8, 0), coul)
		var n := f.noeud()
		n.transform = t
		n.visible = k == 0
		add_child(n)
		d.noeuds.append(n)
		if k in [0, PORTES]:
			var l := Tresors._etiquette(n, 72, Vector3(0, 4.8, 0.09), Color(0.12, 0.08, 0.2))
			l.text = "DÉPART" if k == 0 else "ARRIVÉE"
	course.defis = [d]


## Des rochers à contourner, des tremplins, et des anneaux qui donnent un coup de fouet.
func _obstacles() -> void:
	var f := Formes.new()
	var pierre: Color = (g.fiche.mur as Color).lightened(0.12)
	var k := 0
	var s := DEPART + 42.0
	while s < longueur() - 60.0:
		match k % 4:
			0, 2:
				var t := point(s, 3.6 if k % 8 < 4 else -3.6)
				f.cylindre(1.7, 0.35, 4.2, t.origin + Vector3.UP * 1.1, pierre, Vector3(0, k, 0), 7)
				f.cylindre(0.9, 0.2, 2.4, t.origin + t.basis.x * 1.5 + Vector3.UP * 0.3, pierre.darkened(0.1), Vector3(0, k, 0.15), 6)
				for r: Array in [[1.3, 3.4, 0.0, 0.7], [0.65, 1.8, 1.5, 0.1]]:  # Un peu moins que la pierre : on la frôle sans s'y cogner.
					var b := corps(1, rond(r[0], r[1]))
					b.position = t.origin + t.basis.x * float(r[2]) + Vector3.UP * float(r[3])
					add_child(b)
				_gene.append([s, 0.4 if k % 8 < 4 else 3.6])
			1:
				_anneau(s, 2.2 if k % 8 == 1 else -2.2)
			3:
				_tremplin(f, s)
				_gene.append([s, 4.5])
				_anneau(s + 17.0, 0.0, 4.2)
		k += 1
		s += 33.0
	add_child(f.noeud())


func _tremplin(f: Formes, s: float) -> void:
	var t := point(s)
	t.origin.y -= 0.25
	var demi := 2.6
	var haut := 2.1
	var long := 8.0
	var pts := PackedVector3Array()
	for x: float in [-demi, demi]:
		pts.append_array([Vector3(x, -1.0, long * 0.5), Vector3(x, 0.0, long * 0.5), Vector3(x, haut, -long * 0.5), Vector3(x, -1.0, -long * 0.5)])
	var c := ConvexPolygonShape3D.new()
	c.points = pts
	var b := corps(1, c)
	b.transform = t
	add_child(b)
	var n := 6
	var pente := atan2(haut, long)
	for k in n:
		var u := (k + 0.5) / n
		f.boite(Vector3(demi * 2.0, 0.24, long / n * 1.0), t * Vector3(0, haut * u - 0.1, long * (0.5 - u)), Color(1.0, 0.78, 0.3) if k % 2 else Color(1.0, 0.55, 0.35), (t.basis * Basis(Vector3.RIGHT, pente)).get_euler())
	for x: float in [-1.0, 1.0]:
		f.boite(Vector3(0.3, haut + 1.0, 0.3), t * Vector3(x * (demi - 0.3), haut * 0.5 - 0.7, -long * 0.5 + 0.3), Color(0.58, 0.38, 0.28), t.basis.get_euler())


func _anneau(s: float, cote: float, haut := 1.9) -> void:
	var t := TorusMesh.new()
	t.inner_radius = 1.55
	t.outer_radius = 1.95
	t.rings = 18
	t.ring_segments = 6
	var n := MeshInstance3D.new()
	n.mesh = t
	n.material_override = lueur(Color(1.0, 0.86, 0.3))
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var ou := point(s, cote)
	n.transform = Transform3D(ou.basis * Basis(Vector3.RIGHT, PI / 2), ou.origin + Vector3.UP * haut)
	add_child(n)
	_anneaux.append({"noeud": n, "p": n.position, "repos": 0.0})


## Un canard de bain à ressort, sur sa petite planche.
func _dessine_canard() -> void:
	var f := Formes.new()
	f.boite(Vector3(1.3, 0.16, 2.8), Vector3(0, 0.0, 0), Color(0.95, 0.35, 0.33))
	f.lisse()
	f.boule(Vector3(0.95, 0.75, 1.2), Vector3(0, 0.75, 0.1), Color(1.0, 0.85, 0.2), 14, 9)
	f.boule(Vector3(0.62, 0.6, 0.62), Vector3(0, 1.75, -0.6), Color(1.0, 0.85, 0.2), 12, 8)
	f.boule(Vector3(0.32, 0.13, 0.36), Vector3(0, 1.66, -1.25), Color(1.0, 0.5, 0.15), 9, 5)
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3.ONE * 0.13, Vector3(s * 0.28, 1.98, -1.08), Color(0.12, 0.1, 0.2), 7, 5)
		f.boite(Vector3(0.4, 0.09, 0.1), Vector3(s * 0.28, 2.17, -1.1), Color(0.12, 0.1, 0.2), Vector3(0, 0, -0.45 * s))  # Il est vexé d'avance.
		f.boule(Vector3(0.2, 0.42, 0.7), Vector3(s * 0.95, 0.85, 0.2), Color(1.0, 0.76, 0.12), 9, 6)
	f.cylindre(0.08, 0.08, 0.7, Vector3(0, 1.0, 1.45), Color(0.6, 0.64, 0.75), Vector3(PI / 2, 0, 0), 6)
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3(0.3, 0.2, 0.08), Vector3(s * 0.28, 1.0, 1.85), Color(0.6, 0.64, 0.75), 9, 5)
	_canard.add_child(f.noeud())
	_canard.scale = Vector3.ONE * 1.25
	_canard.transform = _pose_canard(DEPART - 2.0).scaled_local(_canard.scale)
	add_child(_canard)


func _pose_canard(s: float) -> Transform3D:
	var cote := 3.0 + 1.2 * sin(s * 0.05)
	for e in _gene:  # Lui aussi contourne.
		cote = lerpf(cote, e[1], smoothstep(18.0, 7.0, absf(s - float(e[0]))))
	var t := point(s, cote)
	t.origin.y += 0.35 + 0.15 * sin(s * 0.4)
	t.basis = t.basis * Basis(Vector3.BACK, 0.12 * sin(s * 0.16))
	return t


# --- La course -------------------------------------------------------------------------

func _physics_process(dt: float) -> void:
	if not g.en_jeu:
		return
	var h := g.heros
	var ici := Vector2(h.position.x, h.position.z)
	_suit_heros(ici)
	for a in _anneaux:
		a.repos -= dt
		if a.repos <= 0.0 and h.planche.active and h.position.distance_to(a.p) < 2.7:
			_fouette(a)
	if course.defi:
		if not _courait:
			_courait = true
			_c = DEPART - 2.0
			_devant = true
			_canard.visible = true
			Jeu.son("sol", -6.0, 1.6)
			g._maj_objectif()
		_c = minf(_c + dt * (longueur() - 14.0 - DEPART) / CANARD, longueur() - 6.0)
		_canard.transform = _pose_canard(_c).scaled_local(Vector3.ONE * 1.25)
		var devant := _s[_rang] >= _c - 3.0
		if devant != _devant:
			_devant = devant
			g.destruction.texte((h.position if devant else _canard.position) + Vector3.UP * 3.4, "DOUBLÉ !" if devant else "COIN COIN !", Color(1.0, 0.86, 0.3), 1.4)
			Jeu.son("pret" if devant else "boing", -2.0, 1.2)
		if _c >= longueur() - 14.0 and not faite:
			_rate("Le canard a gagné. Il en parlera longtemps.")
	elif _courait:  # Descendu de la planche, ou une porte ratée depuis trop longtemps.
		_rate("Course arrêtée. Elle est déjà gagnée, de toute façon." if faite else "On recommence depuis la source.")
	elif not faite and _s[_rang] > TROP_LOIN and g._noir.modulate.a == 0.0:
		_rate("C'est une course de planche : sors la tienne au départ.")


func _suit_heros(ici: Vector2) -> void:
	for k in range(maxi(0, _rang - 3), mini(ligne.size(), _rang + 6)):
		if ligne[k].distance_squared_to(ici) < ligne[_rang].distance_squared_to(ici):
			_rang = k


func _fouette(a: Dictionary) -> void:
	a.repos = 1.5
	var h := g.heros
	var v := Vector3(h.velocity.x, 0, h.velocity.z)
	var plus := v.normalized() * 9.0
	h.velocity += Vector3(plus.x, 0, plus.z)
	h.planche.turbo = minf(1.0, h.planche.turbo + 0.3)
	Jeu.son("pret", -4.0, 1.5)
	Jeu.vibre(30)
	var n: Node3D = a.noeud
	n.create_tween().tween_property(n, "scale", Vector3.ONE, 0.6).from(Vector3.ONE * 1.6).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


func _rate(pourquoi: String) -> void:
	_courait = false
	if course.defi:
		course.arrete()
	_rang = 0
	_c = DEPART - 2.0
	_canard.transform = _pose_canard(_c).scaled_local(Vector3.ONE * 1.25)
	_canard.visible = not faite
	g.message.emit(pourquoi)
	if not faite:
		var t := point(6.0)
		g.ramene(t.origin, atan2(t.basis.z.x, t.basis.z.z))
	g._maj_objectif()


func _sur_arrivee() -> void:
	_courait = false
	if not faite:
		_gagne()


## Les règles des courses de la plaine, sans la plaine.
class Course extends Plaine:
	signal arrivee

	func _init() -> void:  # Pas de super() : pas de plaine à calculer.
		pass

	func dedans(_x: float) -> bool:
		return false

	func peinture(_x: float, _z: float) -> int:
		return -1

	func _demarre(d: Plaine.Defi) -> void:
		super(d)
		monde.defi_annonce.emit("COIN COIN !", "Arrive avant le canard")

	func _arrivee() -> void:
		super()
		arrivee.emit()
