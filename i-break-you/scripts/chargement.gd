class_name Chargement
extends Control
## L'écran entre deux cartes : un titre, un conseil, et un mur de briques qui tombe à mesure que ça avance.
##   await Chargement.passe(interface, "TABLE RASE", "Une minute, pas plus.", func(c: Chargement) -> void: …)
## L'action se fait écran couvert. Elle peut attendre des images ; `c.avance(0.4)` dit où elle en est.

const COLONNES := 15
const RANGS := 3
const BRIQUE := Vector2(46, 24)
const AU_MOINS := 0.9  ## En secondes : le temps de lire le conseil, sans traîner.
const ENCRE := Color(0.1, 0.07, 0.17)

var titre := ""
var conseil := ""
var teinte := Color(1.0, 0.8, 0.2)
var part := 0.0
var _vu := 0.0
var _volet := 0.0  ## 0 ouvert, 1 couvert.
var _sort := false
var _t := 0.0
var _chutes := {}  ## Brique -> temps depuis qu'elle est tombée.
var _police: Font = load("res://polices/LilitaOne.ttf")
var _titre_police: Font = load("res://polices/Bangers.ttf")


static func passe(parent: Node, titre_: String, conseil_: String, action: Callable, teinte_ := Color(1.0, 0.8, 0.2), dessous: Node = null) -> void:
	var c := Chargement.new()
	c.titre = titre_
	c.conseil = conseil_
	c.teinte = teinte_
	parent.add_child(c)
	if dessous:
		parent.move_child(c, dessous.get_index())
	var tw := c.create_tween()
	tw.tween_property(c, "_volet", 1.0, 0.3).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	await tw.finished
	await c.get_tree().process_frame
	await action.call(c)
	c.avance(1.0)
	while c._t < AU_MOINS or c._vu < 0.99:
		await c.get_tree().process_frame
	c._sort = true
	tw = c.create_tween()
	tw.tween_property(c, "_volet", 0.0, 0.34).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tw.tween_callback(c.queue_free)


func avance(p: float) -> void:
	part = maxf(part, p)


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP


func _process(dt: float) -> void:
	dt = minf(dt, 0.05)  # Une grosse étape gèle l'image : les briques ne sautent pas pour autant.
	_t += dt
	_vu = move_toward(_vu, part, dt * 2.2)
	var n := COLONNES * RANGS
	for k in int(_vu * n + 0.01):
		if not _chutes.has(k):
			_chutes[k] = 0.0
			if k % 6 == 0:
				Jeu.son("casse", -16.0, 1.5)
	for k: int in _chutes:
		_chutes[k] += dt
	queue_redraw()


func _ecris(p: Vector2, t: String, taille: int, coul: Color, police: Font, bord := 0) -> void:
	var l := police.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	if l > size.x - 80.0:
		taille = int(taille * (size.x - 80.0) / l)
		l = size.x - 80.0
	var o := p - Vector2(l / 2, 0)
	if bord:
		draw_string_outline(police, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, bord, ENCRE)
	draw_string(police, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, coul)


func _draw() -> void:
	# Un volet en biais : il entre par la gauche et repart par la droite.
	var biais := 160.0
	var large := size.x + 2.0 * biais
	var x0 := size.x * (1.0 - _volet) + (0.0 if _volet < 1.0 else -biais) if _sort else -biais
	var x1 := size.x + biais if _sort else -biais + large * _volet
	draw_colored_polygon(PackedVector2Array([Vector2(x0 + biais, 0), Vector2(x1 + biais, 0), Vector2(x1, size.y), Vector2(x0, size.y)]), ENCRE)
	var a := clampf((_volet - 0.75) * 4.0, 0.0, 1.0)
	if a <= 0.0:
		return
	var o := size / 2
	for k in 18:  # Des rayons, comme une couverture de bande dessinée.
		var u := k * TAU / 18.0 + _t * 0.06
		draw_colored_polygon(PackedVector2Array([o, o + Vector2.from_angle(u) * 1100.0, o + Vector2.from_angle(u + TAU / 36.0) * 1100.0]), Color(teinte, 0.07 * a))
	_ecris(o + Vector2(0, -70 + 3.0 * sin(_t * 2.4)), titre, 108, Color(teinte, a), _titre_police, 22)
	_ecris(o + Vector2(0, 0), conseil, 27, Color(1.0, 0.96, 0.87, a), _police)
	var coin := Vector2(o.x - COLONNES * BRIQUE.x / 2, o.y + 60)
	for k in COLONNES * RANGS:
		var c := k / RANGS
		var r := k % RANGS
		var p := coin + Vector2(c * BRIQUE.x + (BRIQUE.x * 0.25 if r % 2 else -BRIQUE.x * 0.25), r * BRIQUE.y)
		var tourne := 0.0
		var b := a
		if _chutes.has(k):
			var t: float = _chutes[k]
			if t > 0.7:
				continue
			p += Vector2((60.0 + 25.0 * (k % 4)) * t, -150.0 * t + 700.0 * t * t)
			tourne = t * (5.0 + k % 3)
			b *= 1.0 - smoothstep(0.4, 0.7, t)
		draw_set_transform(p + BRIQUE / 2, tourne)
		draw_rect(Rect2(-BRIQUE / 2, BRIQUE), Color(0.05, 0.03, 0.1, b))
		draw_rect(Rect2(-BRIQUE / 2 + Vector2(2, 2), BRIQUE - Vector2(4, 4)), Color(teinte.darkened(0.08 * ((k * 7) % 4)), b))
	draw_set_transform(Vector2.ZERO)
