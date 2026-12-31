class_name Reperes
extends Node3D
## Les trois repères géants, oubliés là par quelqu'un de beaucoup plus grand : une pile de livres, une lampe de bureau et un réveil à moitié
## enterré. On les voit de toute la région (voir panorama.gd), ils se grimpent, et il y a quelque chose tout en haut.

enum R { LIVRES, LAMPE, REVEIL }
const PLACES: Array[Vector2] = [Vector2(150, -682), Vector2(800, 28), Vector2(893, -628)]
const NOMS := ["LA PILE DE LIVRES", "LA LAMPE DE BUREAU", "LE RÉVEIL ENTERRÉ"]
const TOITS := [Vector3(0, 34.0, 0), Vector3(-23.0, 41.2, 0), Vector3(0, 34.0, 0)]  ## Où attend la récompense, depuis le pied.
const ENCRE := Color(0.17, 0.14, 0.26)
const PAPIER := Color(1.0, 0.95, 0.83)
const LAITON := Color(0.98, 0.76, 0.32)
## Largeur, hauteur, profondeur, tour, couleur, titre, côté de l'échelle.
const LIVRES := [[42.0, 6.0, 33.0, 0.06, Color(0.75, 0.25, 0.27), "TOUT RANGER, tome 4", 0], [36.0, 5.5, 27.5, -0.1, Color(0.2, 0.55, 0.6), "L'ART DE LA CHUTE", 1], [30.0, 7.0, 22.0, 0.13, Color(0.95, 0.7, 0.25), "MÉCANIQUE DES CŒURS", 2],
	[24.5, 5.0, 17.5, -0.05, Color(0.42, 0.34, 0.68), "MES CHATS ET MOI", 3], [19.0, 6.0, 12.8, 0.16, Color(0.36, 0.66, 0.4), "NOTICE (incomplète)", 0], [13.0, 4.5, 8.0, -0.12, Color(0.88, 0.45, 0.35), "Carnet de P.", 1]]
const RAYON := 20.0  ## Du réveil.
const AXE := 14.0  ## Son milieu est à cette hauteur : le reste est sous terre.
const MIDI := Vector2(7.0, 12.0)  ## Il s'est arrêté à 7 h 12.

var monde: Monde
var pris := [false, false, false]
var sonne := false
var _aiguilles: Array[Node3D] = []
var _cloches: Node3D
var _marteau: Node3D
var _cadeaux: Array[Node3D] = []
var _faisceau: Node3D
var _t := 0.0
var _bruit := 0.0


static func pied(k: int) -> Vector3:
	var p := PLACES[k]
	return Vector3(p.x, Relief.lis(Relief.grille(), p) , p.y)


# --- Les dessins ------------------------------------------------------------------

static func dessin(k: int) -> Formes:
	var f := Formes.new()
	match k:
		R.LIVRES:
			var y := 0.0
			for l: Array in LIVRES:
				var b := Basis(Vector3.UP, l[3])
				var pose := func(taille: Vector3, pos: Vector3, c: Color) -> void:
					var m := BoxMesh.new()
					m.size = taille
					f.ajoute(m, Transform3D(b, b * pos + Vector3.UP * y), c, 0.02)
				pose.call(Vector3(l[0], 0.7, l[2]), Vector3(0, 0.35, 0), l[4])
				pose.call(Vector3(l[0], 0.7, l[2]), Vector3(0, l[1] - 0.35, 0), l[4])
				pose.call(Vector3(l[0] - 1.6, l[1] - 1.4, l[2] - 1.6), Vector3(-0.8, l[1] * 0.5, 0), PAPIER)
				for j in int(l[1]) - 2:  # Les pages.
					pose.call(Vector3(l[0] - 1.5, 0.09, l[2] - 1.5), Vector3(-0.8, 1.4 + j, 0), PAPIER.darkened(0.2))
				pose.call(Vector3(0.9, l[1], l[2]), Vector3(l[0] * 0.5, l[1] * 0.5, 0), l[4].darkened(0.12))
				for z: float in [-0.38, 0.38]:
					pose.call(Vector3(0.3, l[1] * 0.86, 0.8), Vector3(l[0] * 0.5 + 0.42, l[1] * 0.5, l[2] * z), LAITON)
				y += l[1]
		R.LAMPE:
			var vert := Color(0.24, 0.66, 0.56)
			f.lisse().cylindre(10.0, 9.0, 2.6, Vector3(0, 1.3, 0), vert, Vector3.ZERO, 22).cylindre(3.0, 2.2, 1.6, Vector3(0, 3.2, 0), LAITON, Vector3.ZERO, 14).lisse(false)
			f.boite(Vector3(2.6, 26.0, 2.6), Vector3(0, 15.0, 0), vert.lightened(0.1))
			f.boite(Vector3(9.2, 0.7, 9.2), Vector3(0, 15.0, 0), LAITON).boite(Vector3(6.4, 0.7, 6.4), Vector3(0, 28.0, 0), LAITON)
			f.lisse().cylindre(2.6, 2.6, 4.2, Vector3(0, 29.4, 0), LAITON, Vector3(PI / 2, 0, 0), 14).lisse(false)
			var a := Vector3(0, 29.0, 0)
			var b := Vector3(-22.0, 39.6, 0)
			f.boite(Vector3(a.distance_to(b), 1.4, 2.6), (a + b) * 0.5, vert.lightened(0.1), Vector3(0, 0, -atan2(b.y - a.y, -(b.x - a.x))))
			f.lisse().cylindre(9.5, 3.4, 9.0, Vector3(-23.0, 35.6, 0), vert, Vector3.ZERO, 20).cylindre(3.6, 3.6, 0.9, Vector3(-23.0, 40.4, 0), LAITON, Vector3.ZERO, 16)
			f.cylindre(9.7, 9.7, 0.6, Vector3(-23.0, 31.2, 0), LAITON, Vector3.ZERO, 20).boule(Vector3(3.6, 4.0, 3.6), Vector3(-23.0, 31.2, 0), Color(1.0, 0.95, 0.65), 12, 8).lisse(false)
		R.REVEIL:
			var rouge := Color(0.9, 0.3, 0.28)
			var o := Vector3(0, AXE, 0)
			var tourne := Vector3(0, 0, PI / 2)
			f.lisse().cylindre(RAYON, RAYON, 9.0, o, rouge, tourne, 36).cylindre(RAYON - 1.6, RAYON - 1.6, 0.5, o + Vector3(-4.6, 0, 0), PAPIER, tourne, 32).lisse(false)
			for h in 12:
				var u := Vector3(0, cos(h * TAU / 12.0), sin(h * TAU / 12.0))
				f.boite(Vector3(0.4, 3.2 if h % 3 == 0 else 1.8, 0.9 if h % 3 == 0 else 0.5), o + Vector3(-5.0, 0, 0) + u * (RAYON - 4.2), ENCRE, Vector3(h * TAU / 12.0, 0, 0))
			f.boite(Vector3(4.6, 1.8, 4.4), o + Vector3(-6.8, 0, 0), LAITON)
			for s: float in [-1.0, 1.0]:  # Un pied dépasse, l'autre s'est enfoncé.
				f.lisse().cylindre(1.6, 1.0, 9.0, Vector3(0, 1.5, 15.0 * s), LAITON, Vector3(0.5 * s, 0, 0), 10).lisse(false)
	return f


static func _dessin_cloches() -> Formes:
	var f := Formes.new().lisse()
	for s: float in [-1.0, 1.0]:
		f.cylindre(1.0, 0.8, 4.0, Vector3(0, 18.6, 10.5 * s), LAITON.darkened(0.2), Vector3(0.5 * s, 0, 0), 8)
		f.boule(Vector3(6.4, 4.6, 6.4), Vector3(0, 21.4, 12.0 * s), LAITON, 14, 9)
	return f


static func _aiguille(long: float, large: float, c: Color) -> Formes:
	return Formes.new().boite(Vector3(0.9, long, large), Vector3(0, long * 0.5 - 1.5, 0), c).boite(Vector3(0.9, large * 1.6, large * 1.6), Vector3(0, long - 1.5, 0), c, Vector3(PI / 4, 0, 0))


## Pour le panorama : les mêmes, d'un seul bloc.
static func silhouettes() -> Array[Array]:
	var l: Array[Array] = []
	for k in 3:
		l.append([dessin(k).maillage(false), Transform3D(Basis(), pied(k))])
	l.append([_dessin_cloches().maillage(false), Transform3D(Basis(), pied(R.REVEIL) + Vector3(0, AXE, 0))])
	return l


# --- La construction --------------------------------------------------------------

func _ready() -> void:
	for k in 3:
		var n := dessin(k).noeud()
		n.position = pied(k)
		add_child(n)
	_solides()
	_livres()
	_lampe()
	_reveil()
	for k in 3:  # Une étoile en laiton attend tout en haut.
		var c := Node3D.new()
		var f := Formes.new()
		for j in 5:
			var a := j * TAU / 5.0
			f.boite(Vector3(0.5, 1.1, 0.34), Vector3(sin(a), cos(a), 0) * 0.55, Color(1.0, 0.84, 0.25), Vector3(0, 0, -a))
		c.add_child(f.noeud())
		c.position = pied(k) + TOITS[k] + Vector3.UP * 1.5
		add_child(c)
		_cadeaux.append(c)


func _solides() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	var y := pied(R.LIVRES)
	for l: Array in LIVRES:
		_forme(corps, _bloc(Vector3(l[0] + 0.5, l[1], l[2])), Transform3D(Basis(Vector3.UP, l[3]), y + Vector3.UP * l[1] * 0.5))
		y.y += l[1]
	var p := pied(R.LAMPE)
	_forme(corps, _rond(9.6, 2.6), Transform3D(Basis(), p + Vector3.UP * 1.3))
	_forme(corps, _bloc(Vector3(2.6, 26.0, 2.6)), Transform3D(Basis(), p + Vector3.UP * 15.0))
	_forme(corps, _bloc(Vector3(9.2, 0.7, 9.2)), Transform3D(Basis(), p + Vector3.UP * 15.0))
	_forme(corps, _bloc(Vector3(6.4, 0.7, 6.4)), Transform3D(Basis(), p + Vector3.UP * 28.0))
	_forme(corps, _bloc(Vector3(24.6, 1.4, 2.6)), Transform3D(Basis(Vector3.BACK, -atan2(10.6, 22.0)), p + Vector3(-11.0, 34.3, 0)))
	_forme(corps, _rond(3.8, 1.2), Transform3D(Basis(), p + Vector3(-23.0, 40.3, 0)))
	_forme(corps, _rond(6.5, 8.4), Transform3D(Basis(), p + Vector3(-23.0, 35.4, 0)))
	p = pied(R.REVEIL)
	_forme(corps, _rond(RAYON, 9.0), Transform3D(Basis(Vector3.BACK, PI / 2), p + Vector3.UP * AXE))


func _forme(corps: StaticBody3D, s: Shape3D, t: Transform3D) -> void:
	var c := CollisionShape3D.new()
	c.shape = s
	c.transform = t
	corps.add_child(c)


func _bloc(taille: Vector3) -> BoxShape3D:
	var b := BoxShape3D.new()
	b.size = taille
	return b


func _rond(r: float, h: float) -> CylinderShape3D:
	var b := CylinderShape3D.new()
	b.radius = r
	b.height = h
	return b


func _livres() -> void:
	var y := pied(R.LIVRES)
	for k in LIVRES.size():
		var l: Array = LIVRES[k]
		var b := Basis(Vector3.UP, l[3])
		var n: Vector3 = b * [Vector3.BACK, Vector3.RIGHT, Vector3.FORWARD, Vector3.LEFT][l[6]]
		var loin: float = (l[0] if l[6] % 2 else l[2]) * 0.5 + (0.5 if l[6] % 2 else 0.05)
		var cote: Vector3 = Vector3.UP.cross(n) * (l[2] * 0.4 if l[6] % 2 else 0.0)
		monde.prises.ajoute(Prises.Type.LIANE if k in [2, 4] else Prises.Type.ECHELLE, y + n * loin + cote, n, 3.0 if k in [2, 4] else 1.6, l[1])
		var t := Label3D.new()
		t.text = l[5]
		t.font = load("res://polices/LilitaOne.ttf")
		t.font_size = 96
		t.outline_size = 0
		t.modulate = PAPIER
		t.pixel_size = minf(l[1] * 0.0058, l[2] * 0.62 / (String(l[5]).length() * 48.0))
		t.basis = b * Basis(Vector3.UP, PI / 2)
		t.position = y + b * Vector3(l[0] * 0.5 + 0.5, l[1] * 0.5, 0)
		t.visibility_range_end = 200.0
		add_child(t)
		y.y += l[1]


func _lampe() -> void:
	var p := pied(R.LAMPE)
	monde.prises.ajoute(Prises.Type.ECHELLE, p + Vector3(4.6, 2.6, 0), Vector3.RIGHT, 1.6, 12.75)
	monde.prises.ajoute(Prises.Type.ECHELLE, p + Vector3(0, 15.35, 3.2), Vector3.BACK, 1.6, 13.0)
	_faisceau = MeshInstance3D.new()
	var m := CylinderMesh.new()
	m.top_radius = 8.8
	m.bottom_radius = 17.0
	m.height = 31.0
	m.cap_top = false
	m.cap_bottom = false
	m.radial_segments = 24
	_faisceau.mesh = m
	var t := StandardMaterial3D.new()
	t.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	t.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	t.cull_mode = BaseMaterial3D.CULL_DISABLED
	t.albedo_color = Color(1.0, 0.93, 0.55, 0.2)
	_faisceau.material_override = t
	_faisceau.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_faisceau.position = p + Vector3(-23.0, 15.7, 0)
	_faisceau.visible = false
	add_child(_faisceau)


func _reveil() -> void:
	var p := pied(R.REVEIL) + Vector3(0, AXE, 0)
	for k in 2:
		var n := Node3D.new()
		n.position = p + Vector3(-5.4 - 0.5 * k, 0, 0)
		n.add_child((_aiguille(11.0, 1.6, ENCRE) if k == 0 else _aiguille(16.0, 1.5, Color(0.86, 0.26, 0.26))).noeud())
		add_child(n)
		_aiguilles.append(n)
	_heure(MIDI.x * 60.0 + MIDI.y)
	var corps := StaticBody3D.new()  # La grande aiguille sert de passerelle.
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	var a := MIDI.y * TAU / 60.0
	_forme(corps, _bloc(Vector3(2.6, 16.0, 1.5)), Transform3D(Basis(Vector3.RIGHT, a), p + Vector3(-5.8, 0, 0) + Vector3(0, cos(a), sin(a)) * 6.5))
	_forme(corps, _bloc(Vector3(4.6, 1.8, 4.4)), Transform3D(Basis(), p + Vector3(-6.8, 0, 0)))  # Le moyeu, où arrive l'échelle du réparateur.
	monde.prises.ajoute(Prises.Type.ECHELLE, p + Vector3(-9.1, -AXE, 0), Vector3.LEFT, 1.8, AXE + 0.9)
	monde.prises.ajoute(Prises.Type.ECHELLE, p + Vector3(-4.6, 2.1, 4.0), Vector3.LEFT, 1.8, 17.5)
	_cloches = Node3D.new()
	_cloches.position = p
	_cloches.add_child(_dessin_cloches().noeud())
	add_child(_cloches)
	_marteau = Node3D.new()
	_marteau.position = p + Vector3(0, 19.0, 0)
	_marteau.add_child(Formes.new().boite(Vector3(0.5, 6.0, 0.5), Vector3(2.6, 3.0, 0), LAITON.darkened(0.3)).boite(Vector3(1.2, 1.6, 3.2), Vector3(2.6, 6.0, 0), LAITON).noeud())
	add_child(_marteau)


## minutes depuis minuit. Vu de face, le sud est à droite.
func _heure(minutes: float) -> void:
	_aiguilles[0].rotation.x = fposmod(minutes / 720.0, 1.0) * TAU
	_aiguilles[1].rotation.x = fposmod(minutes / 60.0, 1.0) * TAU


# --- En jeu -----------------------------------------------------------------------

func toit(k: int) -> Vector3:
	return pied(k) + TOITS[k]


func _process(dt: float) -> void:
	_t += dt
	_bruit = maxf(0.0, _bruit - dt)
	if _bruit > 0.0:
		var tremble := minf(_bruit, 1.0)
		_cloches.position.z = pied(R.REVEIL).z + sin(_t * 70.0) * 0.35 * tremble
		_marteau.rotation.x = sin(_t * 45.0) * 0.4 * tremble
	var h := monde.heros
	for k in 3:
		if pris[k]:
			continue
		var c := _cadeaux[k]
		c.rotation.y = _t * 1.8
		if monde.en_jeu and h.position.distance_to(toit(k)) < 3.4:
			prend(k)


## Tout en haut : de quoi se muscler, et la vue.
func prend(k: int) -> void:
	pris[k] = true
	_cadeaux[k].visible = false
	monde.heros.carrure.points += 2
	monde.butin.lache(Butin.Q.PIECE, toit(k) + Vector3.UP, 30)
	monde.defi_annonce.emit(NOMS[k], ["Six livres, aucune page cornée.", "Et la lumière fut. Un peu fort.", "Il s'est arrêté à 7 h 12. Personne ne l'a remonté."][k] + "\n+2 points de muscle")
	Jeu.son("niveau", 0.0, 1.15)
	Jeu.vibre(90)
	if k == R.LAMPE:
		allume()
	monde.sauvegarde.demande()


func allume(anime := true) -> void:
	_faisceau.visible = true
	if anime:
		var tw := _faisceau.create_tween()
		for a: float in [0.3, 0.02, 0.34, 0.05, 0.2]:  # Elle clignote avant de se décider.
			tw.tween_property(_faisceau, "material_override:albedo_color:a", a, 0.12)


## La grande antenne ne le retient plus : il sonne, et toute la région se réveille.
func reveille(anime := true) -> void:
	if sonne:
		return
	sonne = true
	if not anime:
		_heure(MIDI.x * 60.0 + MIDI.y + 1.0)
		return
	_bruit = 9.0
	var tw := create_tween()
	tw.tween_method(_heure, MIDI.x * 60.0 + MIDI.y, MIDI.x * 60.0 + MIDI.y + 721.0, 6.0).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	for k in 6:
		get_tree().create_timer(0.2 + k * 0.7, false).timeout.connect(func() -> void:
			Jeu.son("ting", 4.0, 0.7 + 0.08 * (k % 2))
			monde.destruction.texte(toit(R.REVEIL) + Vector3(-6.0, 4.0 + k * 1.5, (k % 3 - 1) * 14.0), ["DRIIING !", "DRELIN !", "DRIIIIIING !"][k % 3], Color(1.0, 0.85, 0.3), 5.0)
			monde.secousse(monde.heros.position, 0.35))
	for k in 60:
		var a := k * 2.399963
		monde.destruction.debris(toit(R.REVEIL) + Vector3(-7.0, 2.0, 0), Color.from_hsv(k / 60.0, 0.75, 1.0), Vector3(cos(a) * 13.0, 10.0 + k % 7 * 2.0, sin(a) * 13.0))
