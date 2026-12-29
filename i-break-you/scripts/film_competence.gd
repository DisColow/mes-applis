class_name FilmCompetence
extends Panel
## Le petit film qui montre une compétence, en boucle : d'abord le rang 1, puis le rang 3.
## Le rang et le bouton à presser se dessinent par-dessus, avec ce que dit FilmsCompetences.
## Les films se tournent dans le vrai jeu : outils/films_competences.sh.

signal touche
signal change_rang

const ENCRE := Color(0.13, 0.08, 0.2)
const JAUNE := Color(1.0, 0.8, 0.2)
const AVANT := 0.25  ## Le bouton se montre un peu avant d'être pressé…
const APRES := 0.45  ## … et reste un peu après.

var police: Font
var titre: Font
var loupe := false  ## Montre qu'on peut toucher pour agrandir.
var s := -1
var _film: Dictionary
var _video := VideoStreamPlayer.new()
var _dessus := Control.new()
var _noir := 1.0  ## Un fondu à chaque début de film et à chaque changement de rang.
var _rang := 1
var _saut := 0.0


func _init() -> void:
	var fond := StyleBoxFlat.new()
	fond.bg_color = ENCRE
	fond.set_corner_radius_all(18)
	add_theme_stylebox_override("panel", fond)
	clip_children = CanvasItem.CLIP_CHILDREN_AND_DRAW
	mouse_filter = Control.MOUSE_FILTER_STOP
	for c: Control in [_video, _dessus]:
		c.set_anchors_preset(Control.PRESET_FULL_RECT)
		c.mouse_filter = Control.MOUSE_FILTER_IGNORE
		add_child(c)
	_video.expand = true
	_video.loop = true
	_dessus.draw.connect(_dessine)


static func existe(quoi: int) -> bool:
	return FilmsCompetences.FILMS.has(quoi)


func montre(quoi: int) -> void:
	if quoi == s:
		return
	s = quoi
	_noir = 1.0
	_rang = 1
	_saut = 0.0
	_video.stop()
	visible = existe(s)
	if not visible:
		_film = {}
		return
	_film = FilmsCompetences.FILMS[s]
	_video.stream = load("res://films/%s.ogv" % _film.nom)
	if is_inside_tree():
		_video.play()


func _ready() -> void:
	if _video.stream:
		_video.play()


func arrete(oui: bool) -> void:
	_video.paused = oui


func temps() -> float:
	return _video.stream_position


func joue() -> bool:
	return _video.is_playing() and not _video.paused


func rang() -> int:
	return _rang


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		accept_event()
		touche.emit()


func _process(dt: float) -> void:
	if _film.is_empty() or _video.paused:
		return
	var t := temps()
	var r := 3 if t >= _film.coupe else 1
	if r != _rang:
		_rang = r
		_noir = 1.0
		_saut = 0.0
		change_rang.emit()
	if t > 0.0:
		_noir = move_toward(_noir, 0.0, dt * 4.0)
		_saut = minf(1.0, _saut + dt * 2.5)
	_dessus.queue_redraw()


func _dessine() -> void:
	var g := size.y / 207.0  # Tout grandit avec l'image.
	if _noir > 0.0:
		_dessus.draw_rect(Rect2(Vector2.ZERO, size), Color(ENCRE, _noir))
	if not _film.is_empty():
		_ecriteau(g)
		for geste: Array in _film.gestes:
			var t := temps()
			if t > geste[1] - AVANT and t < geste[2] + APRES:
				_bouton(geste, t, g)
				break
	if loupe:
		var p := size - Vector2(24, 24) * g
		_dessus.draw_circle(p, 14 * g, Color(ENCRE, 0.75), true, -1, true)
		for d: Vector2 in [Vector2(1, -1), Vector2(-1, 1)]:
			_dessus.draw_line(p + d * 2 * g, p + d * 6 * g, Color.WHITE, 2.4 * g, true)
			_dessus.draw_polyline([p + Vector2(d.x * 1.0, d.y * 6.5) * g, p + d * 6.5 * g, p + Vector2(d.x * 6.5, d.y * 1.0) * g], Color.WHITE, 2.4 * g, true)
	var bord := StyleBoxFlat.new()
	bord.draw_center = false
	bord.border_color = ENCRE
	bord.set_border_width_all(4)
	bord.set_corner_radius_all(18)
	_dessus.draw_style_box(bord, Rect2(Vector2.ZERO, size))


## « RANG 1 », puis « RANG 3 », qui claque en arrivant.
func _ecriteau(g: float) -> void:
	var gros := 1.0 + 0.5 * pow(1.0 - _saut, 3.0) * float(_rang == 3)
	var coul: Color = JAUNE if _rang == 3 else Color(1.0, 0.95, 0.87)
	_etiquette(Vector2(52, 24) * g, "RANG %d" % _rang, int(19 * g * gros), Vector2(78, 28) * g * gros, coul, ENCRE)


## Le bouton du jeu : il s'enfonce, et se remplit tant qu'on le tient.
func _bouton(geste: Array, t: float, g: float) -> void:
	var enfonce: bool = t >= geste[1] and t < maxf(geste[2], geste[1] + 0.15)
	var vu := minf(clampf((t - geste[1] + AVANT) / 0.12, 0.0, 1.0), clampf((geste[2] + APRES - t) / 0.2, 0.0, 1.0))
	var taille := int(20 * g)
	var l := titre.get_string_size(geste[0], HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x + 32 * g
	var boite := Vector2(l, 34 * g) * (0.92 if enfonce else 1.0)
	var p := Vector2(size.x / 2, size.y - (26 if enfonce else 30) * g)
	if t >= geste[1]:  # L'onde du doigt.
		var k := clampf((t - geste[1]) / 0.4, 0.0, 1.0)
		_dessus.draw_arc(p, l * (0.4 + 0.35 * k), 0, TAU, 40, Color(1, 1, 1, 0.8 * (1.0 - k)), 4 * g, true)
	_etiquette(p, geste[0], taille, boite, JAUNE if enfonce else Color.WHITE, ENCRE, vu)
	if geste[2] - geste[1] > 0.5:  # Un bouton qu'on garde appuyé.
		var plein := clampf((t - geste[1]) / (geste[2] - geste[1]), 0.0, 1.0)
		var y := p.y - boite.y / 2 - 9 * g
		_dessus.draw_line(Vector2(p.x - l / 2, y), Vector2(p.x + l / 2, y), Color(ENCRE, vu), 9 * g, true)
		_dessus.draw_line(Vector2(p.x - l / 2 + 2 * g, y), Vector2(p.x - l / 2 + 2 * g + (l - 4 * g) * plein, y), Color(JAUNE, vu), 5 * g, true)


func _etiquette(p: Vector2, t: String, taille: int, boite: Vector2, fond: Color, encre: Color, vu := 1.0) -> void:
	var b := StyleBoxFlat.new()
	b.bg_color = Color(fond, vu)
	b.border_color = Color(ENCRE, vu)
	b.set_border_width_all(maxi(2, int(boite.y * 0.1)))
	b.set_corner_radius_all(int(boite.y * 0.4))
	_dessus.draw_style_box(b, Rect2(p - boite / 2, boite))
	var l := titre.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	_dessus.draw_string(titre, p + Vector2(-l / 2, taille * 0.36), t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, Color(encre, vu))
