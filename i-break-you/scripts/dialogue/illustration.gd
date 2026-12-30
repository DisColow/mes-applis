class_name Illustration
extends Control
## Une image plein écran pendant un dialogue, à la visual novel : le décor, les personnages et ce qu'ils cassent, dessinés à
## l'encre comme les portraits. Elle a deux temps : avant, puis frappe(), et tout s'envole au ralenti derrière le texte.
##
## Pour en ajouter une : une fonction qui remplit la scène (comme _table), son nom dans NOMS, et "image": "nom" sur les
## répliques qu'elle accompagne (repliques.gd). Puis lancer l'essai « fabrique-images » : il range tous les dessins dans des
## planches (images/dialogues), et le jeu n'affiche que ces planches. Jamais de tracé en direct ici : 450 000 sommets, renvoyés
## sept fois par seconde, ont fait redémarrer le téléphone de Po (0.78). À refaire après chaque retouche. La scène fait 1600 × 720 ; seuls les 1280 du milieu se voient partout, et la
## boîte de texte couvre le bas à partir de 540.

const NOMS := ["table"]
const SCENE := Vector2(1600, 720)
const CADRE := Rect2(-40, -30, 1680, 780)  ## Ce qui dépasse ne se voit jamais, même quand l'image tremble.
const FINESSE := 1.5  ## Points des planches pour un point de la scène.
const BOIS := Color(0.8, 0.5, 0.29)
const LAITON := Color(1.0, 0.76, 0.26)
const PEAU := Color(1.0, 0.73, 0.52)
const PEAU_OMBRE := Color(0.86, 0.47, 0.36)

var interface: Interface
var acteurs := {}  ## Qui parle -> son portrait.
var frappee := false
var _scene := Node2D.new()
var _croquis: Array[Croquis] = []
var _avant: Array[CanvasItem] = []  ## Visible avant le coup seulement.
var _apres: Array[CanvasItem] = []
var _volants: Array[Dictionary] = []  ## Ce qui s'envole : noeud, de, vers, tour.
var _lampe: Croquis
var _mot := Node2D.new()
var _eclair := ColorRect.new()
var _nom := ""
var _posee := false
var _temps := 0.0
var _depuis := 0.0  ## Depuis le coup.
var _zoom := 0.0
var _secousse := 0.0


## Un dessin à l'encre pris dans les planches, en plusieurs exemplaires un peu différents : on passe de l'un à l'autre et le trait
## vit. À l'écran, ce n'est qu'un rectangle.
class Croquis:
	extends Sprite2D
	var dessin: Callable
	var combien := 3
	var _regions: Array = []
	var _planches: Array = []  ## La planche de chaque exemplaire.

	func _init(quoi: Callable, n := 3) -> void:
		dessin = quoi
		combien = n
		centered = false
		region_enabled = true

	func cle() -> String:
		return String(dessin.get_method()) + "".join(dessin.get_bound_arguments().map(func(x: Variant) -> String: return "_%s" % x))

	func pose(cases: Dictionary, planches: Array) -> void:
		var c: Dictionary = cases[cle()]
		_planches = c.planches.map(func(k: int) -> Texture2D: return planches[k])
		_regions = c.regions
		offset = c.origine * FINESSE
		scale /= FINESSE
		anime(0)

	func anime(pas: int) -> void:
		texture = _planches[pas % _regions.size()]
		region_rect = _regions[pas % _regions.size()]


func _init(nom: String) -> void:
	name = "Illustration"
	Encre.prepare()
	assert(nom in NOMS)
	_nom = nom
	call("_" + nom)
	ResourceLoader.load_threaded_request(chemin(nom))  # Chargées pendant qu'on lit les répliques d'avant.


static func chemin(nom: String) -> String:
	return "res://images/dialogues/%s.tres" % nom


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_IGNORE
	clip_contents = true
	texture_filter = TEXTURE_FILTER_LINEAR
	add_child(_scene)
	_eclair.set_anchors_preset(PRESET_FULL_RECT)
	_eclair.mouse_filter = MOUSE_FILTER_IGNORE
	_eclair.color = Color(1, 0.97, 0.88, 0.0)
	add_child(_eclair)
	visible = false
	_cadre()


func montre() -> void:
	if not _posee:
		_posee = true
		var r: Resource = ResourceLoader.load_threaded_get(chemin(_nom))
		for c in _croquis:
			c.pose(r.get_meta("cases"), r.get_meta("planches"))
	for n in _apres:
		n.visible = false
	visible = true
	_temps = 0.0
	modulate.a = 0.0
	create_tween().tween_property(self, "modulate:a", 1.0, 0.3)


func cache() -> void:
	var tw := create_tween()
	tw.tween_property(self, "modulate:a", 0.0, 0.3)
	tw.tween_callback(func() -> void: visible = false)


## Le deuxième temps : le coup part.
func frappe() -> void:
	if frappee:
		return
	frappee = true
	_depuis = 0.0
	for n in _avant:
		n.visible = false
	for n in _apres:
		n.visible = true
	_eclair.color.a = 1.0
	_secousse = 1.0
	_mot.scale = Vector2.ONE * 2.4
	_mot.create_tween().tween_property(_mot, "scale", Vector2.ONE, 0.18).set_ease(Tween.EASE_IN)


func _cadre() -> void:
	var s := maxf(maxf(size.x / SCENE.x, size.y / SCENE.y), 0.01) * (1.015 + 0.05 * _zoom)
	_scene.scale = Vector2.ONE * s
	var tremble := Vector2(sin(_temps * 71.0), cos(_temps * 83.0)) * 20.0 * _secousse * _secousse
	_scene.position = Vector2(size.x * 0.5 - 800.0 * s, size.y * 0.5 - 360.0 * s) + tremble


func _process(dt: float) -> void:
	if not visible:
		return
	dt = minf(dt, 0.05)
	_temps += dt
	_secousse = move_toward(_secousse, 0.0, dt * 1.8)
	_eclair.color.a = move_toward(_eclair.color.a, 0.0, dt * 4.0)
	_zoom = lerpf(_zoom, 1.0, 1.0 - exp(-dt * (0.25 if not frappee else 0.5)))
	_cadre()
	for c in _croquis:
		c.anime(int(_temps * 7.0))
	if _lampe:
		_lampe.rotation = 0.02 * sin(_temps * 1.4) if not frappee else 0.34 * exp(-_depuis * 0.35) * sin(_depuis * 3.2 + 0.6)
	if frappee:  # Tout part d'un coup, puis reste suspendu en l'air.
		_depuis += dt
		var u := 1.0 - exp(-_depuis * 7.0)
		for v in _volants:
			var n: Node2D = v.noeud
			n.position = (v.de as Vector2).lerp(v.vers, u + 0.016 * minf(_depuis, 12.0)) + Vector2(0, 5.0 * sin(_temps * 1.3 + n.get_index()))
			n.rotation = v.tour * (u + 0.05 * minf(_depuis, 12.0))


func _ajoute(quoi: Callable, quand := 0, combien := 3) -> Croquis:
	var c := Croquis.new(quoi, combien)
	_croquis.append(c)
	_scene.add_child(c)
	_range(c, quand)
	return c


## quand : 0 toujours, -1 avant le coup, 1 après.
func _range(n: CanvasItem, quand: int) -> void:
	if quand < 0:
		_avant.append(n)
	elif quand > 0:
		_apres.append(n)


func _envole(quoi: Callable, de: Vector2, vers: Vector2, tour: float, taille := 1.0) -> void:
	var c := _ajoute(quoi, 1)
	c.position = de
	c.scale = Vector2.ONE * taille
	_volants.append({"noeud": c, "de": de, "vers": vers, "tour": tour})


func _acteur(qui: String, ou: Vector2, taille: float, penche := 0.0, regard := 0.0) -> Portrait:
	var p := SceneDialogue.portrait(qui)
	p.position = ou
	p.scale = Vector2.ONE * taille
	p.rotation = penche
	p.regard = regard
	_scene.add_child(p)
	acteurs[qui] = p
	return p


# --- La table de pépé ---------------------------------------------------------------

func _table() -> void:
	_ajoute(_fond_avant, -1, 1)
	_ajoute(_fond_apres, 1, 2)
	_lampe = _ajoute(_dessine_lampe)
	_lampe.position = Vector2(800, -30)
	_acteur("odile", Vector2(1165, 262), 0.76, 0.03, -0.7)
	_ajoute(_bras_odile, 1, 2)
	_mot.position = Vector2(838, 128)
	_scene.add_child(_mot)
	_range(_mot, 1)
	var etoile := Croquis.new(_dessine_etoile, 2)
	_croquis.append(etoile)
	_mot.add_child(etoile)
	var l := Label.new()
	l.text = "CRAC !"
	l.add_theme_font_override("font", load("res://polices/Bangers.ttf"))
	l.add_theme_font_size_override("font_size", 168)
	l.add_theme_color_override("font_color", Interface.JAUNE)
	l.add_theme_color_override("font_outline_color", Encre.NOIR)
	l.add_theme_constant_override("outline_size", 40)
	l.size = Vector2(560, 210)
	l.position = -l.size / 2
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.rotation = -0.1
	l.pivot_offset = l.size / 2
	_mot.add_child(l)
	_acteur("ibrek", Vector2(452, 232), 0.84, 0.05, 0.6)
	# Avant : la table est mise.
	_ajoute(_table_entiere, -1, 2)
	for q: Array in [[_assiette, Vector2(560, 468)], [_reveil, Vector2(400, 440)], [_grille_pain, Vector2(1000, 430)], [_tasse, Vector2(1190, 462)]]:
		var c := _ajoute(q[0], -1)
		c.position = q[1]
	_ajoute(_main_douce, -1, 2)
	# Après : elle ne l'est plus.
	_ajoute(_bras_fort, 1)
	_envole(_moitie.bind(-1.0), Vector2(780, 520), Vector2(712, 548), 0.2)
	_envole(_moitie.bind(1.0), Vector2(800, 520), Vector2(868, 548), -0.27)
	_ajoute(_main_forte, 1)
	# Rien ne passe devant les visages ni devant le mot : chaque objet a sa place.
	_envole(_pied, Vector2(1080, 560), Vector2(1408, 470), 0.7)
	_envole(_pied, Vector2(480, 560), Vector2(205, 500), -0.6)
	_envole(_assiette, Vector2(560, 468), Vector2(645, 392), -0.5, 0.62)
	_envole(_reveil, Vector2(400, 440), Vector2(222, 170), -0.4, 1.1)
	_envole(_grille_pain, Vector2(1000, 430), Vector2(955, 402), 0.3, 0.92)
	_envole(_tartine, Vector2(980, 380), Vector2(872, 282), -0.5)
	_envole(_tartine, Vector2(1020, 380), Vector2(976, 292), 0.45)
	_envole(_tasse, Vector2(1190, 462), Vector2(1392, 280), 0.75)
	_envole(_cafe, Vector2(1190, 450), Vector2(1335, 176), 0.2)
	for q: Array in [[682, 292, 0.8, 0.9], [770, 330, -0.7, 0.8], [660, 210, 1.4, 0.75], [212, 352, -0.9, 0.95], [1310, 372, 1.1, 0.8]]:
		_envole(_chouquette, Vector2(560, 460), Vector2(q[0], q[1]), q[2], q[3])
	var k := 0
	for q: Array in [[846, 400, 1.2, 0.6], [270, 268, -1.4, 0.8], [1452, 372, 1.5, 0.95], [1040, 330, -1.0, 0.6], [628, 268, 1.1, 0.6]]:
		_envole(_engrenage.bind(k), Vector2(790, 500), Vector2(q[0], q[1]), q[2], q[3])
		k += 1
	k = 0
	for q: Vector2 in [Vector2(740, 250), Vector2(836, 248), Vector2(716, 356), Vector2(884, 336), Vector2(1078, 402), Vector2(1280, 300), Vector2(1476, 240), Vector2(166, 262), Vector2(290, 388), Vector2(1330, 440), Vector2(640, 330), Vector2(1440, 160)]:
		_envole(_eclat.bind(k), Vector2(790, 510), q, (q - Vector2(790, 510)).angle(), 1.0)
		k += 1
	for s: float in [1.0, -1.0]:
		var c := _ajoute(_coin, 0, 1)
		c.position = Vector2(-20 if s > 0 else 1620, -20)
		c.scale.x = s


func _fond_avant(e: Encre) -> void:
	_atelier(e)
	_douceur(e)


func _fond_apres(e: Encre) -> void:
	_atelier(e)
	_rayons(e)


## Le mur de planches de l'atelier, ses horloges arrêtées et les grille-pain déjà réparés.
func _atelier(e: Encre) -> void:
	e.tremble = 1.0
	var nuit := Color(0.27, 0.16, 0.3)
	var teintes := [Color(0.3, 0.68, 0.74), Color(1.0, 0.8, 0.34), Color(0.94, 0.42, 0.32), Color(0.5, 0.8, 0.85), Color(0.72, 0.46, 0.28), Color(0.98, 0.58, 0.45)]
	e.aplat(PackedVector2Array([Vector2(-80, -60), Vector2(1680, -60), Vector2(1680, 780), Vector2(-80, 780)]), nuit)
	for k in 15:
		var x := -70.0 + k * 118.0
		var c: Color = (teintes[(k * 5 + 1) % 6] as Color).lerp(nuit, 0.44)
		var p := e.lisse([Vector2(x, -50), Vector2(x + 112, -50), Vector2(x + 109 + 5 * sin(k), 300), Vector2(x + 113, 760), Vector2(x + 2, 760), Vector2(x + 4 * cos(k), 330)], true, 3)
		e.aplat(p, c.lightened(0.08), c.darkened(0.28))
		e.contour(p, 6.0)
		for j in 3:  # Les veines du bois, et un clou.
			var y := 40.0 + fposmod(k * 137.0 + j * 210.0, 560.0)
			e.ligne([Vector2(x + 24 + j * 24, y), Vector2(x + 30 + j * 22, y + 62), Vector2(x + 22 + j * 24, y + 130)], 3.5, c.darkened(0.42))
		e.aplat(e.lisse(e.ovale(Vector2(x + 56, 24), Vector2(5, 5), 0, 6), true, 2), Encre.NOIR)
	# La fenêtre, et la décharge derrière.
	var vitre := e.lisse([Vector2(196, 44), Vector2(392, 38), Vector2(396, 236), Vector2(192, 240)], true, 1)
	e.aplat(vitre, Color(0.55, 0.86, 1.0), Color(1.0, 0.93, 0.74))
	for q: Array in [[210.0, 74.0, Color(0.94, 0.5, 0.4)], [278.0, 104.0, Color(0.45, 0.72, 0.6)], [350.0, 66.0, Color(0.72, 0.56, 0.85)]]:
		e.dedans([Vector2(q[0] - 70, 250), Vector2(q[0] - 22, 250 - q[1]), Vector2(q[0] + 14, 240 - q[1]), Vector2(q[0] + 76, 250)], vitre, q[2], 4.0)
	e.contour(vitre, 22, Color(0.5, 0.29, 0.22))
	e.contour(vitre, 6)
	e.ligne([Vector2(294, 40), Vector2(294, 238)], 13, Color(0.5, 0.29, 0.22), false)
	e.ligne([Vector2(194, 142), Vector2(394, 138)], 13, Color(0.5, 0.29, 0.22), false)
	# Les horloges de pépé, chacune arrêtée à son heure.
	for h: Array in [[620.0, 92.0, 54.0, 1.9, 4.2, Color(0.94, 0.42, 0.32)], [745.0, 196.0, 36.0, 5.0, 0.8, Color(0.3, 0.68, 0.74)], [985.0, 78.0, 44.0, 3.9, 2.3, Color(0.52, 0.8, 0.5)], [1392.0, 112.0, 74.0, 3.77, 1.26, LAITON], [1262.0, 40.0, 30.0, 0.6, 2.9, Color(0.8, 0.55, 0.9)]]:
		_horloge(e, Vector2(h[0], h[1]), h[2], h[3], h[4], (h[5] as Color).lerp(nuit, 0.18))
	# L'étagère : cent quarante grille-pain, dont ceux-ci.
	e.forme([Vector2(840, 300), Vector2(1560, 292), Vector2(1562, 316), Vector2(842, 324)], Color(0.6, 0.36, 0.25), 6)
	for k in 5:
		var o := Vector2(910 + k * 148, 252)
		var c := Color.from_hsv(fposmod(0.02 + k * 0.23, 1.0), 0.55, 0.8).lerp(nuit, 0.3)
		e.forme([o + Vector2(-44, 44), o + Vector2(-46, -16), o + Vector2(-26, -36), o + Vector2(26, -36), o + Vector2(46, -16), o + Vector2(44, 44)], c, 6, c.darkened(0.2))
		e.ligne([o + Vector2(-24, -20), o + Vector2(24, -20)], 6)
		e.ligne([o + Vector2(30, 0), o + Vector2(30, 24)], 5)


static func _horloge(e: Encre, c: Vector2, r: float, petite: float, grande: float, coul: Color) -> void:
	var o := e.forme(e.ovale(c, Vector2(r, r)), coul, 7)
	e.ombre(o, Vector2(r, r) * 0.12, coul.darkened(0.4))
	e.forme(e.ovale(c, Vector2(r, r) * 0.76), Color(1.0, 0.95, 0.84), 5)
	for k in 12:
		var d := Vector2.from_angle(k * TAU / 12)
		e.ligne([c + d * r * 0.64, c + d * r * (0.54 if k % 3 else 0.46)], 3.6)
	e.ligne([c, c + Vector2.from_angle(petite - PI / 2) * r * 0.38], r * 0.12, Encre.NOIR, false)
	e.ligne([c, c + Vector2.from_angle(grande - PI / 2) * r * 0.58], r * 0.09, Encre.NOIR, false)
	e.aplat(e.lisse(e.ovale(c, Vector2(r, r) * 0.08, 0, 7)), Encre.NOIR)


## Avant : le soleil de la fenêtre tombe sur la table, tout est tendre.
func _douceur(e: Encre) -> void:
	e.aplat(PackedVector2Array([Vector2(196, 60), Vector2(396, 60), Vector2(1260, 720), Vector2(520, 720)]), Color(1.0, 0.92, 0.6, 0.36), Color(1.0, 0.86, 0.55, 0.12))
	for k in 16:
		var c := Vector2(500 + fposmod(k * 173.0, 640.0), 90 + fposmod(k * 97.0, 330.0))
		var r := 5.0 + 4.0 * (k % 3)
		e.aplat(PackedVector2Array([c + Vector2(0, -r * 2), c + Vector2(r * 0.5, -r * 0.5), c + Vector2(r * 2, 0), c + Vector2(r * 0.5, r * 0.5), c + Vector2(0, r * 2), c + Vector2(-r * 0.5, r * 0.5), c + Vector2(-r * 2, 0), c + Vector2(-r * 0.5, -r * 0.5)]), Color(1, 0.97, 0.8, 0.85))


## Après : le choc part de la main et raye tout le mur.
func _rayons(e: Encre) -> void:
	e.aplat(PackedVector2Array([Vector2(-80, -60), Vector2(1680, -60), Vector2(1680, 780), Vector2(-80, 780)]), Color(0.36, 0.05, 0.16, 0.42))
	var c := Vector2(790, 505)
	for k in 46:
		var a := -PI * 1.04 + k * (PI * 1.08) / 45.0 + sin(k * 5.3) * 0.022
		var d := Vector2.from_angle(a)
		var q := d.orthogonal()
		var de := 210.0 + 90.0 * absf(sin(k * 3.7))
		var l := (7.0 + 15.0 * absf(sin(k * 1.9))) * (1.6 if k % 5 == 0 else 1.0)
		e.aplat(PackedVector2Array([e._bouge(c + d * de), c + d * 1150 + q * l * 1.8, c + d * 1150 - q * l * 1.8]), Color(1.0, 0.86, 0.36, 0.9) if k % 3 else Color(1, 0.98, 0.88, 0.95))
	var souffle := PackedVector2Array()
	for k in 40:
		var r := Vector2(330, 236) if k % 2 else Vector2(250, 172)
		souffle.append(e._bouge(c + Vector2.from_angle(k * TAU / 40) * r * (1.0 + 0.16 * sin(k * 2.3))))
	e.aplat(souffle, Color(1.0, 0.52, 0.2))
	e.contour(souffle, 8)
	var coeur := PackedVector2Array()
	for k in souffle.size():
		coeur.append(c + (souffle[k] - c) * 0.74)
	e.aplat(coeur, Color(1.0, 0.93, 0.6))


func _dessine_lampe(e: Encre) -> void:
	e.ligne([Vector2(0, -20), Vector2(0, 50)], 7, Encre.NOIR, false)
	e.aplat(e.lisse(e.ovale(Vector2(0, 92), Vector2(23, 23))), Color(1.0, 0.98, 0.8))
	e.contour(e.lisse(e.ovale(Vector2(0, 92), Vector2(23, 23))), 5)
	var a := e.forme([Vector2(-20, 40), Vector2(20, 40), Vector2(72, 88), Vector2(-72, 88)], Color(1.0, 0.8, 0.34), 7)
	e.ombre(a, Vector2(12, 4), Color(0.85, 0.5, 0.2))


func _dessine_etoile(e: Encre) -> void:
	for tour in 2:
		var p := PackedVector2Array()
		for k in 30:
			var r := Vector2(345, 150) if k % 2 else Vector2(262, 98)
			p.append(e._bouge(Vector2.from_angle(k * TAU / 30 + 0.05) * r * (1.0 + 0.13 * sin(k * 3.1)) * (1.0 if tour == 0 else 0.9)))
		e.aplat(p, Encre.NOIR if tour == 0 else Interface.ROUGE)
		if tour == 1:
			e.trame(p, Color(0.62, 0.06, 0.16, 0.55), 13.0)


## Une manche, un poignet, une main ouverte sur chaque tempe : elle n'en croit pas ses lunettes.
func _bras_odile(e: Encre) -> void:
	var pull := PortraitOdile.PULL
	var peau := Color(0.73, 0.46, 0.33)
	for s: float in [-1.0, 1.0]:
		var c := Vector2(1165, 262)
		var m := e.forme([c + Vector2(s * 84, 330), c + Vector2(s * 128, 260), c + Vector2(s * 186, 196), c + Vector2(s * 158, 96), c + Vector2(s * 196, 88), c + Vector2(s * 238, 196), c + Vector2(s * 178, 320), c + Vector2(s * 140, 400)], pull, 8)
		e.ombre(m, Vector2(12, 8), Color(0.8, 0.32, 0.1, 0.9))
		e.ligne([c + Vector2(s * 160, 112), c + Vector2(s * 200, 104)], 5, Color(0.75, 0.3, 0.08))
		e.forme([c + Vector2(s * 160, 98), c + Vector2(s * 150, 44), c + Vector2(s * 188, 40), c + Vector2(s * 192, 92)], peau, 7)
		for k in 4:  # Les doigts écartés.
			var de := c + Vector2(s * (150 + k * 13), 26 - k * 4)
			var a := c + Vector2(s * (92 + k * 36), -34 - (30 if k in [1, 2] else 8))
			_doigt(e, de, a, 11.0, peau)
		e.forme([c + Vector2(s * 142, 52), c + Vector2(s * 142, 14), c + Vector2(s * 172, 2), c + Vector2(s * 202, 18), c + Vector2(s * 198, 54), c + Vector2(s * 170, 66)], peau, 7)
		_doigt(e, c + Vector2(s * 146, 44), c + Vector2(s * 104, 40), 11.0, peau)


static func _doigt(e: Encre, de: Vector2, a: Vector2, gros: float, coul: Color) -> void:
	var d := (a - de).normalized()
	var q := d.orthogonal() * gros
	e.forme([de - q, de.lerp(a, 0.55) - q * 0.92, a - q * 0.7, a + d * gros * 0.8, a + q * 0.7, de.lerp(a, 0.55) + q * 0.92, de + q], coul, 6)


func _table_entiere(e: Encre) -> void:
	for x: float in [420.0, 1130.0]:
		e.forme([Vector2(x - 26, 540), Vector2(x + 26, 540), Vector2(x + 20, 760), Vector2(x - 20, 760)], BOIS.darkened(0.25), 8)
	var dessus := e.lisse([Vector2(338, 446), Vector2(1262, 446), Vector2(1346, 528), Vector2(262, 528)], true, 1)
	e.aplat(dessus, BOIS.lightened(0.22), BOIS)
	for k in 3:
		var y := 464.0 + k * 21.0
		e.ligne([Vector2(326 - k * 24, y), Vector2(700, y + 3), Vector2(1276 + k * 24, y)], 4.0, BOIS.darkened(0.35))
	for k in 9:
		var x := 380.0 + k * 101.0
		e.ligne([Vector2(x, 455 + (k % 3) * 21), Vector2(x + 34, 453 + (k % 3) * 21), Vector2(x + 62, 456 + (k % 3) * 21)], 3.0, BOIS.darkened(0.2))
	e.contour(dessus, 9)
	var champ := e.lisse([Vector2(262, 528), Vector2(1346, 528), Vector2(1342, 560), Vector2(266, 560)], true, 1)
	e.aplat(champ, BOIS.darkened(0.15))
	e.ombre(champ, Vector2(0, 9), BOIS.darkened(0.45), 8)


## Une moitié de table, cassée du côté du milieu (0, 0). s : de quel côté elle part.
func _moitie(e: Encre, s: float) -> void:
	var bord := [Vector2(-30, -74), Vector2(26, -58), Vector2(-14, -44), Vector2(44, -26), Vector2(2, -14), Vector2(58, 6), Vector2(14, 24), Vector2(46, 44)]
	var haut := PackedVector2Array([e._bouge(Vector2(s * 400, -74))])
	for k in 6:
		haut.append(e._bouge(Vector2(-(bord[k] as Vector2).x * s, (bord[k] as Vector2).y)))
	haut.append(e._bouge(Vector2(s * 470, 6)))
	e.aplat(haut, BOIS.lightened(0.25), BOIS.lightened(0.04))
	for k in 3:
		e.ligne_dedans([Vector2(s * -40, -52 + k * 20), Vector2(s * 240, -54 + k * 20), Vector2(s * 470, -52 + k * 20)], haut, 4.0, BOIS.darkened(0.35))
	e.contour(haut, 9)
	var champ := PackedVector2Array([e._bouge(Vector2(s * 470, 6))])
	for k in range(5, 8):
		champ.append(e._bouge(Vector2(-(bord[k] as Vector2).x * s, (bord[k] as Vector2).y)))
	champ.append(e._bouge(Vector2(s * 466, 44)))
	e.aplat(champ, BOIS.darkened(0.18))
	e.contour(champ, 8)
	for k in 6:  # Le bois arraché, clair et pointu.
		var y := -66.0 + k * 19.0
		var de := Vector2(s * (14 - 10 * (k % 2)), y)
		e.forme([de + Vector2(s * 26, -8), de + Vector2(-s * (34 + 26 * absf(sin(k * 2.2))), -2 + 5 * sin(k)), de + Vector2(s * 24, 8)], Color(1.0, 0.86, 0.6), 4.5)


func _pied(e: Encre) -> void:
	var c := BOIS.lightened(0.08)
	var bas := e.lisse([Vector2(-24, -40), Vector2(24, -40), Vector2(14, 118), Vector2(-14, 118)], true, 1)
	e.aplat(bas, c, c.darkened(0.15))
	e.ombre(bas, Vector2(11, 0), c.darkened(0.42), 7)
	for k in 5:  # Arraché net, avec ses échardes.
		var x := -22.0 + k * 11.0
		e.aplat(PackedVector2Array([e._bouge(Vector2(x - 7, -92)), e._bouge(Vector2(x, -112 - 12 * (k % 2))), e._bouge(Vector2(x + 7, -92))]), Color(1.0, 0.86, 0.6))
	var haut := e.lisse([Vector2(-32, -96), Vector2(32, -96), Vector2(32, -40), Vector2(-32, -40)], true, 1)
	e.aplat(haut, c.lightened(0.12))
	e.ombre(haut, Vector2(12, 8), c.darkened(0.42), 7)


func _assiette(e: Encre) -> void:
	e.forme(e.ovale(Vector2(0, 14), Vector2(92, 19)), Color(0.96, 0.97, 1.0), 6, Color(0.7, 0.76, 0.9))
	e.ligne([Vector2(-68, 14), Vector2(0, 24), Vector2(68, 14)], 4, Color(0.36, 0.56, 0.9))
	if not e.t.is_equal_approx(Transform2D.IDENTITY):
		return
	for q: Vector2 in [Vector2(-40, -4), Vector2(38, -4), Vector2(0, -8), Vector2(-18, -38), Vector2(20, -38)]:
		e.t = Transform2D(0, Vector2.ONE * 0.72, 0, q)
		_chouquette(e)
	e.t = Transform2D.IDENTITY


func _chouquette(e: Encre) -> void:
	var c := e.forme([Vector2(-34, 18), Vector2(-40, -6), Vector2(-24, -28), Vector2(2, -34), Vector2(28, -26), Vector2(40, -4), Vector2(32, 20), Vector2(0, 26)], Color(0.96, 0.68, 0.32), 6)
	e.ombre(c, Vector2(9, 9), Color(0.8, 0.42, 0.2), 6)
	for k in 8:
		var p := Vector2(-24 + k * 7, -16 + 9 * sin(k * 2.4))
		e.aplat(PackedVector2Array([e.t * (p + Vector2(-4, -3)), e.t * (p + Vector2(4, -4)), e.t * (p + Vector2(5, 4)), e.t * (p + Vector2(-3, 4))]), Color(1, 1, 0.97))


func _reveil(e: Encre) -> void:
	var rouge := Color(0.93, 0.24, 0.3)
	for s: float in [-1.0, 1.0]:
		e.forme([Vector2(s * 24, 36), Vector2(s * 44, 58), Vector2(s * 32, 62), Vector2(s * 14, 44)], LAITON, 5)
		e.forme(e.ovale(Vector2(s * 32, -52), Vector2(24, 16), s * 0.6), LAITON, 6)
	e.ligne([Vector2(-14, -66), Vector2(0, -80), Vector2(14, -66)], 7, Encre.NOIR, false)
	_horloge(e, Vector2.ZERO, 50.0, 3.77, 1.26, rouge)


func _grille_pain(e: Encre) -> void:
	var c := Color(0.62, 0.82, 0.9)
	var p := e.forme([Vector2(-78, 48), Vector2(-82, -18), Vector2(-58, -46), Vector2(58, -46), Vector2(82, -18), Vector2(78, 48)], c, 8, c.darkened(0.12))
	e.ombre(p, Vector2(16, 10), c.darkened(0.42), 8)
	e.dedans([Vector2(-62, 0), Vector2(-46, -36), Vector2(-28, -36), Vector2(-46, 0)], p, Color(1, 1, 1, 0.75))
	e.forme([Vector2(-54, -44), Vector2(54, -44), Vector2(46, -33), Vector2(-46, -33)], Color(0.24, 0.16, 0.26), 5)
	e.ligne([Vector2(62, -14), Vector2(62, 24)], 6)
	e.forme(e.ovale(Vector2(62, -10), Vector2(12, 8)), Color(0.93, 0.24, 0.3), 5)


func _tartine(e: Encre) -> void:
	var p := e.forme([Vector2(-36, 40), Vector2(-38, -14), Vector2(-46, -30), Vector2(-26, -44), Vector2(26, -44), Vector2(46, -30), Vector2(38, -14), Vector2(36, 40)], Color(0.76, 0.45, 0.2), 7)
	e.dedans([Vector2(-26, 31), Vector2(-28, -12), Vector2(-34, -26), Vector2(-20, -35), Vector2(20, -35), Vector2(34, -26), Vector2(28, -12), Vector2(26, 31)], p, Color(1.0, 0.84, 0.52))
	e.forme([Vector2(-12, 6), Vector2(-9, -12), Vector2(10, -11), Vector2(12, 5)], Color(1.0, 0.96, 0.6), 4)


func _tasse(e: Encre) -> void:
	var blanc := Color(0.98, 0.98, 1.0)
	e.ligne([Vector2(38, -22), Vector2(70, -18), Vector2(66, 12), Vector2(34, 18)], 19, Encre.NOIR, false)
	e.ligne([Vector2(38, -22), Vector2(70, -18), Vector2(66, 12), Vector2(34, 18)], 8, blanc, false)
	var t := e.forme([Vector2(-46, -40), Vector2(46, -40), Vector2(40, 22), Vector2(26, 40), Vector2(-26, 40), Vector2(-40, 22)], blanc, 7)
	e.ombre(t, Vector2(13, 5), Color(0.66, 0.72, 0.9))
	e.forme(e.ovale(Vector2(0, -40), Vector2(46, 12)), Color(0.4, 0.22, 0.13), 6)
	var c := Vector2(-6, 0)
	e.forme([c + Vector2(0, 16), c + Vector2(-19, -3), c + Vector2(-11, -14), c + Vector2(0, -6), c + Vector2(11, -14), c + Vector2(19, -3)], Color(0.95, 0.27, 0.45), 4)


func _cafe(e: Encre) -> void:
	var brun := Color(0.46, 0.25, 0.14)
	var p := e.forme([Vector2(60, 66), Vector2(6, 40), Vector2(-52, 48), Vector2(-108, 20), Vector2(-88, 4), Vector2(-120, -26), Vector2(-68, -18), Vector2(-44, -58), Vector2(-14, -16), Vector2(28, -34), Vector2(34, 4), Vector2(82, 32)], brun, 7)
	e.dedans([Vector2(-70, 2), Vector2(-30, -16), Vector2(10, -4), Vector2(-28, 4)], p, brun.lightened(0.35))
	for q: Array in [[-150, -50, 12], [-96, -76, 9], [2, -70, 11], [-160, 6, 8], [66, -52, 8]]:
		e.forme(e.ovale(Vector2(q[0], q[1]), Vector2(q[2], q[2] * 0.8), 0.5, 7), brun, 5)


func _engrenage(e: Encre, k: int) -> void:
	var c := LAITON if k % 2 else Color(0.62, 0.68, 0.78)
	var p := PackedVector2Array()
	for i in 32:
		p.append(e._bouge(Vector2.from_angle((i + 0.5) * TAU / 32) * (42.0 if i % 4 < 2 else 31.0)))
	e.aplat(p, c)
	e.ombre(p, Vector2(7, 7), c.darkened(0.4), 6)
	e.forme(e.ovale(Vector2.ZERO, Vector2(12, 12), 0, 7), Color(0.3, 0.14, 0.24), 5)


func _eclat(e: Encre, k: int) -> void:
	var l := 24.0 + 7.0 * (k * 5 % 6)
	var g := 6.0 + 2.0 * (k % 4)
	var p := e.lisse([Vector2(-l, 1), Vector2(-l * 0.5, -g), Vector2(l * 0.5, -g * 0.7), Vector2(l, -2), Vector2(l * 0.6, g), Vector2(-l * 0.6, g * 0.6)], true, 1)
	e.aplat(p, BOIS.lightened(0.3) if k % 3 else Color(1.0, 0.86, 0.6))
	e.contour(p, 5)


## Un membre épais, du haut du bras au poignet.
static func _bras(e: Encre, pts: Array, larges: Array) -> void:
	var g := PackedVector2Array()
	var d := PackedVector2Array()
	for k in pts.size():
		var de: Vector2 = pts[maxi(k - 1, 0)]
		var a: Vector2 = pts[mini(k + 1, pts.size() - 1)]
		var q := (a - de).normalized().orthogonal() * float(larges[k])
		g.append(pts[k] + q)
		d.append(pts[k] - q)
	d.reverse()
	g.append_array(d)
	var p := e.forme(g, PEAU, 9)
	e.ombre(p, Vector2(16, 14), PEAU_OMBRE)


## Avant : la main se lève tout doucement, le petit doigt en l'air.
func _main_douce(e: Encre) -> void:
	_bras(e, [Vector2(650, 430), Vector2(716, 452), Vector2(782, 420), Vector2(806, 350), Vector2(812, 300)], [70, 66, 62, 48, 40])
	e.ligne([Vector2(746, 470), Vector2(776, 452), Vector2(790, 424)], 6)
	_doigt(e, Vector2(846, 238), Vector2(902, 176), 13, PEAU)  # Le petit doigt.
	for k in 3:
		_doigt(e, Vector2(790 + k * 23, 232), Vector2(776 + k * 25, 158 - 12 * (k % 2)), 15, PEAU)
	var p := e.forme([Vector2(770, 300), Vector2(764, 240), Vector2(786, 216), Vector2(840, 214), Vector2(866, 240), Vector2(858, 300), Vector2(814, 316)], PEAU, 8)
	e.ombre(p, Vector2(12, 10), PEAU_OMBRE, 8)
	_doigt(e, Vector2(778, 276), Vector2(738, 224), 15, PEAU)
	for k in 3:
		var c := Vector2(936 + k * 20, 262 - k * 46)
		var r := 0.42 + 0.14 * k
		e.forme([c + Vector2(0, 30) * r, c + Vector2(-34, -4) * r, c + Vector2(-20, -28) * r, c + Vector2(0, -12) * r, c + Vector2(20, -28) * r, c + Vector2(34, -4) * r], Color(1.0, 0.45, 0.6), 5)


## Après : bien à plat, au milieu de ce qui était une table.
func _bras_fort(e: Encre) -> void:
	_bras(e, [Vector2(590, 470), Vector2(660, 404), Vector2(740, 392), Vector2(786, 430), Vector2(800, 500)], [70, 74, 68, 56, 48])
	e.ligne([Vector2(676, 446), Vector2(716, 452), Vector2(738, 434)], 6)


func _main_forte(e: Encre) -> void:
	for k in 4:
		_doigt(e, Vector2(748 + k * 30, 514), Vector2(722 + k * 46, 562 + 8 * (k % 3)), 19, PEAU)
	_doigt(e, Vector2(842, 486), Vector2(896, 500), 18, PEAU)
	var p := e.forme([Vector2(730, 488), Vector2(748, 452), Vector2(800, 440), Vector2(846, 458), Vector2(864, 500), Vector2(842, 532), Vector2(748, 534)], PEAU, 9)
	e.ombre(p, Vector2(14, 14), PEAU_OMBRE)
	for k in 3:
		e.ligne([Vector2(768 + k * 30, 508), Vector2(764 + k * 32, 528)], 6)


func _coin(e: Encre) -> void:
	e.trame(PackedVector2Array([Vector2.ZERO, Vector2(330, 0), Vector2(115.5, 87.5), Vector2(0, 250)]), Color(0.1, 0.06, 0.15, 0.5), 15.0)
