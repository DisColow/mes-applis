class_name SceneDialogue
extends Control
## Joue une scène de Repliques : deux personnages en 2D devant le jeu en 3D, une boîte de texte, des gros plans
## et des choix. Toucher l'écran affiche toute la réplique, puis passe à la suivante.

signal finie

const VITESSE := 42.0  ## Lettres par seconde.
const COULEURS := {"ibrek": Color(0.25, 0.6, 1.0), "odile": Color(1.0, 0.66, 0.16), "plinthe": Color(0.66, 0.68, 0.74), "josette": Color(0.95, 0.5, 0.72),
	"philomene": Color(0.3, 0.76, 0.72), "diva": Color(0.3, 0.76, 0.72)}  ## « diva » : Philomène, une fois sa voix retrouvée.

var interface: Interface  ## Prête ses boutons et ses polices.
var _file: Array = []
var _acteurs := {}
var _elans := {}  ## Le mouvement en cours de chaque acteur.
var _droite := ""
var _decor := ColorRect.new()
var _mat := ShaderMaterial.new()
var _plateau := Node2D.new()
var _boite := Control.new()
var _texte := RichTextLabel.new()
var _nom := Label.new()
var _passer: Button
var _choix: VBoxContainer
var _encre := Encre.new()
var _qui := ""
var _brut := ""
var _lettres := 0.0
var _attente := 0.0
var _blip := 0.0
var _gros := false
var _temps := 0.0
var _pas := 0
var _secousse := 0.0
var _verrou := 0.0  ## Évite de sauter une réplique par un double appui.
var _fin := false
var _elan_boite := 1.0
var _image: Illustration  ## L'image plein écran de la scène, si elle en a une.
var _illustre := false  ## Elle est à l'écran.
var _coup := -1.0  ## Le temps qui reste avant qu'elle ne frappe, une fois la réplique écrite.
var _film: Cinema  ## Le moment joué en 3D, à la place des répliques marquées.


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	theme = interface._hud.theme
	_mat.shader = load("res://scripts/dialogue/decor.gdshader")
	_mat.set_shader_parameter("sombre", Encre.NOIR)
	_mat.set_shader_parameter("force", 0.0)
	_decor.material = _mat
	_decor.set_anchors_preset(PRESET_FULL_RECT)
	_decor.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_decor)
	add_child(_plateau)
	_boite.set_anchors_preset(PRESET_FULL_RECT)
	_boite.mouse_filter = MOUSE_FILTER_IGNORE
	_boite.draw.connect(_dessine_boite)
	add_child(_boite)
	_texte.bbcode_enabled = true
	_texte.scroll_active = false
	_texte.mouse_filter = MOUSE_FILTER_IGNORE
	_texte.add_theme_font_size_override("normal_font_size", 33)
	_texte.add_theme_font_size_override("bold_font_size", 33)
	_texte.add_theme_font_override("bold_font", interface._titre_police)
	_texte.add_theme_color_override("default_color", Encre.NOIR)
	_boite.add_child(_texte)
	interface._texte(_nom, 34, Interface.CREME, true)
	_boite.add_child(_nom)
	_passer = interface._petit("Passer", Color(0.8, 0.77, 0.72), 130.0, termine)
	add_child(_passer)
	create_tween().tween_method(func(v: float) -> void: _mat.set_shader_parameter("force", v), 0.0, 1.0, 0.35)


func joue(scene: String) -> void:
	_file = Repliques.scene(scene)
	for r: Dictionary in _file:  # Dessinée pendant qu'on lit ce qui vient avant.
		if r.has("image") and not _en_film():
			_image = Illustration.new(r.image)
			_image.interface = interface
			add_child(_image)
			move_child(_image, _boite.get_index())
			break
	_suivante()


## Les moments marqués « image » (repliques.gd) se jouent en 3D ou en dessin, au choix du joueur. Le film a besoin de son lieu.
func _en_film() -> bool:
	return Jeu.reglages.moments == 0 and interface.monde is Debut


## Toutes les répliques marquées qui se suivent forment un seul film. La scène reprend ensuite, là où elle en était.
func _filme(r: Dictionary) -> void:
	var lignes: Array = [r]
	while not _file.is_empty() and _file[0].get("image", "") == r.image:
		lignes.append(_file.pop_front())
	visible = false
	_qui = ""
	_brut = ""
	var c := Cinema.new()
	c.interface = interface
	c.monde = interface.monde
	_film = c
	get_parent().add_child(c)
	get_parent().move_child(c, get_index() + 1)
	var films := FilmsDialogue.new()
	films.monde = interface.monde
	interface.monde.add_child(films)
	c.finie.connect(func() -> void:
		_film = null
		films.queue_free()
		visible = true
		_verrou = 0.3
		_suivante())
	c.joue(films.recette(r.image, lignes))


func _cote(qui: String) -> int:
	return -1 if qui == "ibrek" else 1


## Place au repos : à gauche ou à droite, un peu plus grand quand il parle.
func _place(qui: String) -> Vector2:
	return Vector2(size.x * (0.5 + _cote(qui) * 0.255), size.y - (456 if qui == _qui else 432))


static func portrait(qui: String) -> Portrait:
	return {"ibrek": PortraitHeros, "odile": PortraitOdile, "plinthe": PortraitPlinthe, "josette": PortraitJosette, "philomene": PortraitPhilomene, "diva": PortraitPhilomene}[qui].new()


func _acteur(qui: String) -> Portrait:
	if not _acteurs.has(qui):
		var p: Portrait = portrait(qui)
		p.regard = -0.5 * _cote(qui)
		p.position = _place(qui) + Vector2(_cote(qui) * size.x * 0.5, 0)
		_plateau.add_child(p)
		_acteurs[qui] = p
	return _acteurs[qui]


func _suivante() -> void:
	if _file.is_empty():
		termine()
		return
	var r: Dictionary = _file.pop_front()
	if r.has("choix"):
		_montre_choix(r.choix)
		return
	if r.has("image") and _en_film():
		_filme(r)
		return
	var avant := _qui
	_qui = r.qui
	if _qui != "ibrek":
		_droite = _qui
	elif _droite == "":
		_droite = "odile"
	_nom.text = _acteur(_qui).nom
	if r.has("image"):
		_montre_image(r)
		_ecris(r)
		return
	if _illustre:
		_illustre = false
		_cache_monde(false)
		_image.cache()
		_plateau.visible = true
		_decor.visible = true
	var gros: bool = r.has("gros")
	var coupe := gros != _gros or (gros and avant != _qui)
	_gros = gros
	var p := _acteur(_qui)
	_plateau.move_child(p, -1)
	p.prends(r.mine, gros, gros)
	if not gros:
		_acteur("ibrek" if _qui != "ibrek" else _droite).prends(r.get("face", "repos"))
	_met_decor(r.get("gros", ""))
	for q: String in _acteurs:
		var a: Portrait = _acteurs[q]
		a.parle = false
		var present := q == _qui if gros else (q == "ibrek" or q == _droite)
		var pos := _place(q)
		var taille := 1.0 if q == _qui else 0.84
		var lumiere := Color.WHITE if q == _qui else Color(0.8, 0.78, 0.88)
		if gros:
			pos = Vector2(size.x * 0.5, size.y * (0.35 if q == "ibrek" else 0.36))
			taille = 1.3
		if not present:
			pos.x = size.x * 0.5 + _cote(q) * size.x
		if coupe and (gros or a.scale.x > 1.3):  # Coupe franche, comme au montage.
			a.position = pos
			a.scale = Vector2.ONE * taille
			a.modulate = lumiere
		if q == _qui:  # Il s'écrase puis s'étire avant de prendre sa nouvelle mine.
			a.scale = Vector2(taille * 1.13, taille * 0.86)
		if _elans.has(q):
			_elans[q].kill()
		var tw := a.create_tween().set_parallel()
		_elans[q] = tw
		tw.tween_property(a, "position", pos, 0.38).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.tween_property(a, "scale", Vector2.ONE * taille, 0.55).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
		tw.tween_property(a, "modulate", lumiere, 0.2)
		if gros and q == _qui:  # Puis la caméra s'approche lentement.
			tw.chain().tween_property(a, "scale", Vector2.ONE * taille * 1.1, 5.0)
	if gros:
		_secousse = 1.0
		Jeu.vibre(60)
	if r.has("son"):
		Jeu.son(r.son, -3.0)
	if r.has("effet"):
		_onomatopee(r.effet, p.position)
	_ecris(r)


func _ecris(r: Dictionary) -> void:
	_texte.text = r.t
	_brut = _texte.get_parsed_text()
	_texte.visible_characters = 0
	_lettres = 0.0
	_attente = 0.18
	_verrou = 0.15
	_elan_boite = 1.0
	_boite.queue_redraw()


## L'image occupe tout l'écran. L'onomatopée et le bruit attendent le coup.
func _montre_image(r: Dictionary) -> void:
	_gros = false
	if not _illustre:
		_illustre = true
		_image.montre()
		_image.acteurs[_qui].prends(r.mine)
		_image.acteurs[_autre(_qui)].prends("content")
		create_tween().tween_callback(func() -> void:
			if _illustre:
				_plateau.visible = false
				_decor.visible = false
				_cache_monde(true)).set_delay(0.35)
		if r.has("effet"):
			_coup = 0.45
			_image.set_meta("coup", r)
		return
	_image.acteurs[_qui].prends(r.mine)
	_image.acteurs[_autre(_qui)].prends(r.get("face", "repos"))
	if r.has("son"):
		Jeu.son(r.son, -3.0)


## L'image couvre tout : inutile de faire dessiner le monde derrière.
func _cache_monde(oui: bool) -> void:
	if is_instance_valid(interface.monde):
		interface.monde.visible = not oui


func _autre(qui: String) -> String:
	for q: String in _image.acteurs:
		if q != qui:
			return q
	return qui


func _frappe_image() -> void:
	_coup = -1.0
	_verrou = 0.8  # Le temps de voir.
	var r: Dictionary = _image.get_meta("coup")
	_image.frappe()
	_image.acteurs[_autre(_qui)].prends(r.get("face", "surpris"), false, true)
	Jeu.son(r.get("son", "casse"), 0.0, 0.8)
	Jeu.son("boum", -4.0)
	Jeu.vibre(140)


func _met_decor(nom: String) -> void:
	var d: Array = Mines.DECORS.get(nom, [0, Color.WHITE, Encre.NOIR])
	_mat.set_shader_parameter("genre", d[0])
	_mat.set_shader_parameter("clair", d[1])
	_mat.set_shader_parameter("sombre", d[2])


func _onomatopee(t: String, pres: Vector2) -> void:
	_secousse = 1.0
	Jeu.vibre(90)
	var l := Label.new()
	l.text = t
	interface._texte(l, 130, Interface.JAUNE, true)
	l.add_theme_constant_override("outline_size", 34)
	add_child(l)
	move_child(l, _boite.get_index())
	l.reset_size()
	l.pivot_offset = l.size / 2
	l.position = Vector2(clampf(pres.x + size.x * 0.1, 30, size.x - l.size.x - 30), size.y * 0.1)
	l.scale = Vector2.ONE * 2.6
	l.rotation = 0.25
	var tw := l.create_tween()
	tw.tween_property(l, "scale", Vector2.ONE, 0.16).set_ease(Tween.EASE_IN)
	tw.parallel().tween_property(l, "rotation", -0.12, 0.16)
	tw.tween_interval(0.7)
	tw.tween_property(l, "modulate:a", 0.0, 0.25)
	tw.parallel().tween_property(l, "scale", Vector2.ONE * 1.25, 0.25)
	tw.tween_callback(l.queue_free)


func _montre_choix(options: Array) -> void:
	_acteur("ibrek").prends("pense")
	_choix = VBoxContainer.new()
	_choix.add_theme_constant_override("separation", 14)
	add_child(_choix)
	var k := 0
	for o: Array in options:
		var b: Button = interface._bouton(o[0], [Interface.ROUGE, Interface.JAUNE, Color(0.4, 0.82, 0.95)][k % 3], func() -> void: _choisit(o[1]), 430.0)
		_choix.add_child(b)
		k += 1
	_choix.reset_size()
	_choix.position = Vector2((size.x - _choix.size.x) / 2, (size.y - 210 - _choix.size.y) / 2 + 20)
	await get_tree().process_frame
	if not is_instance_valid(_choix):
		return
	k = 0
	for b: Control in _choix.get_children():
		b.pivot_offset = b.size / 2
		b.scale = Vector2(0.01, 0.6)
		b.create_tween().tween_property(b, "scale", Vector2.ONE, 0.4).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(k * 0.09)
		k += 1


func _choisit(suite: Array) -> void:
	if _choix == null or _fin:
		return
	var c := _choix
	_choix = null
	c.create_tween().tween_property(c, "modulate:a", 0.0, 0.12).finished.connect(c.queue_free)
	_file = suite + _file
	_suivante()


func avance() -> void:
	if _film:  # Le film attend, pas la boîte cachée derrière lui.
		_film.avance()
		return
	if _choix or _fin or _verrou > 0.0:
		return
	if _texte.visible_characters >= 0 and _texte.visible_characters < _brut.length():
		_lettres = _brut.length()
		_attente = 0.0
		return
	if _coup > 0.0:
		_frappe_image()
		return
	Jeu.son("clic", -8.0)
	_suivante()


func termine() -> void:
	if _fin:
		return
	_fin = true
	mouse_filter = MOUSE_FILTER_IGNORE
	_passer.visible = false
	if _choix:
		_choix.queue_free()
		_choix = null
	_met_decor("")
	if _illustre:
		_cache_monde(false)
		_image.cache()
	for q: String in _acteurs:
		var a: Portrait = _acteurs[q]
		a.parle = false
		if _elans.has(q):
			_elans[q].kill()
		a.create_tween().tween_property(a, "position:x", size.x * 0.5 + _cote(q) * size.x, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	var tw := create_tween()
	tw.tween_property(_boite, "position:y", 320.0, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.parallel().tween_method(func(v: float) -> void: _mat.set_shader_parameter("force", v), 1.0, 0.0, 0.38)
	tw.tween_callback(func() -> void:
		finie.emit()
		queue_free())


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		avance()
		accept_event()


func _unhandled_key_input(e: InputEvent) -> void:
	if _film or not e.is_pressed() or e.is_echo():
		return
	if e.keycode == KEY_ESCAPE:
		termine()
	elif e.keycode in [KEY_SPACE, KEY_ENTER, KEY_J]:
		avance()
	get_viewport().set_input_as_handled()


func _process(dt: float) -> void:
	dt = minf(dt, 0.05)
	_temps += dt
	_verrou -= dt
	_secousse = move_toward(_secousse, 0.0, dt * 2.6)
	_plateau.position = Vector2(sin(_temps * 71), cos(_temps * 83)) * 16.0 * _secousse
	_elan_boite = move_toward(_elan_boite, 0.0, dt * 4.5)
	_passer.position = Vector2(size.x - 158, 24)
	var r := _cadre_boite()
	_texte.position = r.position + Vector2(38, (26 if _gros else 30) - 16.0 * sin(_elan_boite * PI))
	_texte.size = Vector2(r.size.x - 120, r.size.y - (30 if _gros else 40))
	_ecrit(dt)
	var pas := int(_temps * 12.0)
	if pas != _pas:
		_pas = pas
		_mat.set_shader_parameter("t", pas / 12.0)
		_mat.set_shader_parameter("taille", size)
		_boite.queue_redraw()


## Fait apparaître le texte lettre par lettre, avec une petite voix par syllabe et des pauses à la ponctuation.
func _ecrit(dt: float) -> void:
	if _brut == "" or _qui == "" or _fin:
		return
	_attente -= dt
	_blip -= dt
	var n := _brut.length()
	if _attente <= 0.0 and _lettres < n:
		var avant := int(_lettres)
		_lettres = minf(_lettres + VITESSE * dt, n)
		if int(_lettres) > avant and int(_lettres) < n:
			var c := _brut[int(_lettres) - 1]
			if c in ".!?…":
				_attente = 0.2
			elif c == ",":
				_attente = 0.1
			elif c != " " and _blip <= 0.0:
				_blip = 0.085
				Jeu.son("voix_" + _qui, -7.0, 1.18 if _gros else 1.0)
	_texte.visible_characters = int(_lettres)
	var p: Portrait = _image.acteurs[_qui] if _illustre else _acteurs[_qui]
	p.parle = _lettres < n and _attente < 0.1
	if _coup > 0.0 and _lettres >= n:
		_coup -= dt
		if _coup <= 0.0:
			_frappe_image()


func _cadre_boite() -> Rect2:
	var l := minf(size.x - 90.0, 1240.0)
	var h := 92.0 if _gros else 150.0  # Plus basse en gros plan, pour laisser la place aux mentons.
	return Rect2((size.x - l) / 2, size.y - 26 - h, l, h)


func _dessine_boite() -> void:
	if _qui == "":
		return
	var e := _encre
	e.tremble = 1.6
	e.commence(_pas % 4, maxf(_boite.get_global_transform_with_canvas().get_scale().x, 0.1))
	var r := _cadre_boite()
	var cote := _cote(_qui)
	var saut := -16.0 * sin(_elan_boite * PI)
	r.position.y += saut
	var coul: Color = COULEURS[_qui]
	var a := r.position
	var b := r.end
	# Un panneau de travers, bosselé, avec une pointe vers celui qui parle.
	var px := size.x * 0.5 if _gros else _place(_qui).x + cote * -90.0
	var pts := PackedVector2Array([a + Vector2(-6, 16), a + Vector2(8, 0), Vector2(px - 30, a.y - 6), Vector2(px + cote * 34, a.y - 42), Vector2(px + 30, a.y - 7),
		Vector2(b.x - 12, a.y - 9), Vector2(b.x + 4, a.y + 6), Vector2(b.x - 3, b.y - 12), Vector2(b.x - 18, b.y + 3), Vector2(a.x + 16, b.y - 2), Vector2(a.x, b.y - 16)])
	var dec := PackedVector2Array()
	for p in pts:
		dec.append(p + Vector2(9, 11))
	e.aplat(e.lisse(dec, true, 1), coul)
	var poly := e.lisse(pts, true, 1)
	e.aplat(poly, Interface.CREME)
	e.contour(poly, 9.0)
	# Étiquette du nom.
	_nom.reset_size()
	var ln := _nom.size.x + 52
	var nx := a.x + 26 if cote < 0 else b.x - 26 - ln
	var ny := a.y - 34
	var et := e.lisse([Vector2(nx, ny + 8), Vector2(nx + 8, ny), Vector2(nx + ln, ny - 5), Vector2(nx + ln + 7, ny + 4), Vector2(nx + ln - 4, ny + 45), Vector2(nx + 2, ny + 50)], true, 1)
	e.aplat(et, coul)
	e.contour(et, 7.0)
	_nom.position = Vector2(nx + 26, ny + 23 - _nom.size.y / 2)
	if _choix == null and _coup < 0.0 and _lettres >= _brut.length():  # On peut continuer.
		var c := Vector2(b.x - 46, b.y - 34 + absf(sin(_temps * 5.0)) * -9.0)
		var fl := e.lisse([c + Vector2(-15, -9), c + Vector2(15, -9), c + Vector2(0, 13)], true, 1)
		e.aplat(fl, Interface.ROUGE)
		e.contour(fl, 5.0)
	e.fini()
	e.rends(_boite.get_canvas_item())
