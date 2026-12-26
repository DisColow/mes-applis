class_name Interface
extends CanvasLayer
## Commandes tactiles et choix du style.

const ENCRE := Color(0.1, 0.07, 0.17)

var zone: Zone
var secouer := false
var _racine := Control.new()
var _toile := Toile.new()
var _voile := ColorRect.new()
var _titre_charge := Label.new()
var _barre := ProgressBar.new()
var _rideau := TextureRect.new()
var _ruban := PanelContainer.new()
var _nom := Label.new()
var _phrase := Label.new()
var _fps := Label.new()
var _pastilles: Array[Button] = []
var _occupe := false
var _style := 1
var _images: Array[float] = []


## Dessine et écoute le manche, les deux gros boutons et le balayage de caméra.
class Toile extends Control:
	var chef: Interface
	var manche := -1
	var vue := -1
	var base := Vector2.ZERO
	var bout := Vector2.ZERO
	var appuis := {}
	var enfonce := [0.0, 0.0]
	const ROUGE := Color(0.88, 0.25, 0.24)
	const BLEU := Color(0.33, 0.62, 0.84)

	func _centres() -> Array:
		return [Vector2(size.x - 138, size.y - 135), Vector2(size.x - 300, size.y - 92), Vector2(165, size.y - 155)]

	func _input(e: InputEvent) -> void:
		if not visible or chef.zone == null:
			return
		var c := _centres()
		if e is InputEventScreenTouch:
			var p: Vector2 = get_global_transform_with_canvas().affine_inverse() * e.position
			if e.pressed:
				if p.distance_to(c[0]) < 92:
					appuis[e.index] = 0
					chef.zone.heros.tape()
				elif p.distance_to(c[1]) < 62:
					appuis[e.index] = 1
					chef.zone.heros.veut_sauter = true
				elif p.x < size.x * 0.42 and p.y > 180 and manche < 0:
					manche = e.index
					base = p
					bout = p
				elif p.y > 130 and p.y < size.y - 74 or p.x > size.x * 0.42 and p.y > 130 and p.x > size.x - 420:
					vue = e.index
			else:
				appuis.erase(e.index)
				if e.index == manche:
					manche = -1
					chef.zone.heros.entree = Vector2.ZERO
				if e.index == vue:
					vue = -1
		elif e is InputEventScreenDrag:
			if e.index == manche:
				bout = get_global_transform_with_canvas().affine_inverse() * e.position
				chef.zone.heros.entree = ((bout - base) / 72.0).limit_length(1.0)
			elif e.index == vue:
				chef.zone.camera.tourne(e.relative)

	func _process(dt: float) -> void:
		for k in 2:
			enfonce[k] = move_toward(enfonce[k], 1.0 if k in appuis.values() else 0.0, dt * 9.0)
		queue_redraw()

	func _draw() -> void:
		var c := _centres()
		var police: Font = load("res://polices/Bangers.ttf")
		var b: Vector2 = base if manche >= 0 else c[2]
		var d := ((bout - base).limit_length(66.0)) if manche >= 0 else Vector2.ZERO
		draw_circle(b, 80, Color(0.1, 0.07, 0.17, 0.28))
		draw_arc(b, 80, 0, TAU, 48, Color(1, 1, 1, 0.45), 4, true)
		draw_circle(b + d, 36, Color(1, 1, 1, 0.75))
		for k in 2:
			var r: float = [84.0, 54.0][k] * (1.0 - 0.08 * enfonce[k])
			var bas := Vector2(0, 7.0 * (1.0 - enfonce[k]))
			draw_circle(c[k] + Vector2(0, 7), r + 5, Interface.ENCRE)
			draw_circle(c[k] - bas * 0.3, r, [ROUGE, BLEU][k].lightened(0.12 * enfonce[k]))
			draw_arc(c[k] - bas * 0.3, r - 7, PI * 1.12, PI * 1.6, 20, Color(1, 1, 1, 0.45), 5, true)
			var mot: String = ["CASSER", "SAUT"][k]
			var t: int = [40, 28][k]
			var l := police.get_string_size(mot, HORIZONTAL_ALIGNMENT_LEFT, -1, t).x
			var p: Vector2 = c[k] + Vector2(-l * 0.5, t * 0.36) - bas * 0.3
			draw_string_outline(police, p, mot, HORIZONTAL_ALIGNMENT_LEFT, -1, t, 12, Interface.ENCRE)
			draw_string(police, p, mot, HORIZONTAL_ALIGNMENT_LEFT, -1, t, Color.WHITE)


func _boite(coul: Color, rayon := 22, bord := 4) -> StyleBoxFlat:
	var b := StyleBoxFlat.new()
	b.bg_color = coul
	b.set_corner_radius_all(rayon)
	b.set_border_width_all(bord)
	b.border_width_bottom = bord + 4
	b.border_color = ENCRE
	b.content_margin_left = 20
	b.content_margin_right = 20
	b.content_margin_top = 8
	b.content_margin_bottom = 12
	b.anti_aliasing_size = 1.2
	return b


func _ecrit(l: Label, police: String, taille: int, coul := Color.WHITE, contour := 10) -> void:
	l.add_theme_font_override("font", load("res://polices/%s.ttf" % police))
	l.add_theme_font_size_override("font_size", taille)
	l.add_theme_color_override("font_color", coul)
	l.add_theme_color_override("font_outline_color", ENCRE)
	l.add_theme_constant_override("outline_size", contour)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER


func _bouton(texte: String, coul: Color, taille := 26) -> Button:
	var b := Button.new()
	b.text = texte
	b.focus_mode = Control.FOCUS_NONE
	b.add_theme_font_override("font", load("res://polices/LilitaOne.ttf"))
	b.add_theme_font_size_override("font_size", taille)
	b.add_theme_constant_override("outline_size", 8)
	b.add_theme_color_override("font_outline_color", ENCRE)
	for e: String in ["font_color", "font_hover_color", "font_pressed_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(e, Color.WHITE)
	b.add_theme_stylebox_override("normal", _boite(coul))
	b.add_theme_stylebox_override("hover", _boite(coul))
	var p := _boite(coul.lightened(0.15))
	p.border_width_bottom = 4
	p.border_width_top = 8
	b.add_theme_stylebox_override("pressed", p)
	b.button_down.connect(func() -> void:
		b.pivot_offset = b.size * 0.5
		var tw := b.create_tween()
		tw.tween_property(b, "scale", Vector2.ONE * 0.93, 0.06)
		tw.tween_property(b, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT))
	return b


func _ready() -> void:
	_racine.set_anchors_preset(Control.PRESET_FULL_RECT)
	_racine.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_racine)
	_toile.chef = self
	_toile.set_anchors_preset(Control.PRESET_FULL_RECT)
	_toile.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_toile.visible = false
	_racine.add_child(_toile)
	# Le ruban du haut : flèches, nom du style, phrase.
	var haut := VBoxContainer.new()
	haut.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	haut.grow_horizontal = Control.GROW_DIRECTION_BOTH
	haut.offset_top = 14
	haut.alignment = BoxContainer.ALIGNMENT_CENTER
	haut.add_theme_constant_override("separation", 8)
	haut.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_racine.add_child(haut)
	var ligne := HBoxContainer.new()
	ligne.alignment = BoxContainer.ALIGNMENT_CENTER
	ligne.add_theme_constant_override("separation", 12)
	ligne.mouse_filter = Control.MOUSE_FILTER_IGNORE
	haut.add_child(ligne)
	var g := _bouton("<", Color(0.25, 0.2, 0.4), 34)
	var d := _bouton(">", Color(0.25, 0.2, 0.4), 34)
	for b: Button in [g, d]:
		b.custom_minimum_size = Vector2(72, 72)
	g.pressed.connect(func() -> void: choisit(posmod(_style - 1, 5)))
	d.pressed.connect(func() -> void: choisit(posmod(_style + 1, 5)))
	ligne.add_child(g)
	_ruban.custom_minimum_size = Vector2(430, 80)
	ligne.add_child(_ruban)
	ligne.add_child(d)
	var textes := VBoxContainer.new()
	textes.add_theme_constant_override("separation", -2)
	textes.alignment = BoxContainer.ALIGNMENT_CENTER
	_ruban.add_child(textes)
	_ecrit(_nom, "Bangers", 34)
	_ecrit(_phrase, "LilitaOne", 17, Color(1, 1, 1, 0.95), 5)
	textes.add_child(_nom)
	textes.add_child(_phrase)
	var points := HBoxContainer.new()
	points.alignment = BoxContainer.ALIGNMENT_CENTER
	points.add_theme_constant_override("separation", 10)
	points.mouse_filter = Control.MOUSE_FILTER_IGNORE
	haut.add_child(points)
	for s in 5:
		var b := Button.new()
		b.focus_mode = Control.FOCUS_NONE
		b.custom_minimum_size = Vector2(40, 22)
		for e: String in ["normal", "hover", "pressed"]:
			b.add_theme_stylebox_override(e, _boite(Styles.ACCENTS[s], 11, 3))
		b.pressed.connect(func() -> void: choisit(s))
		points.add_child(b)
		_pastilles.append(b)
	# À droite : reconstruire. À gauche : la fluidité.
	var r := _bouton("Reconstruire", Color(0.36, 0.7, 0.42), 24)
	r.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	r.grow_horizontal = Control.GROW_DIRECTION_BEGIN
	r.offset_right = -20
	r.offset_top = 20
	r.pressed.connect(_reconstruit)
	_racine.add_child(r)
	var boite := PanelContainer.new()
	boite.add_theme_stylebox_override("panel", _boite(Color(0.16, 0.12, 0.26, 0.85), 18, 0))
	boite.position = Vector2(20, 20)
	boite.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_ecrit(_fps, "LilitaOne", 20, Color.WHITE, 0)
	_fps.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
	_fps.custom_minimum_size.x = 150
	boite.add_child(_fps)
	_racine.add_child(boite)
	_rideau.set_anchors_preset(Control.PRESET_FULL_RECT)
	_rideau.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_rideau.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_rideau.visible = false
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/rideau.gdshader")
	_rideau.material = m
	_racine.add_child(_rideau)
	_racine.move_child(_rideau, 0)
	_charge()


func _charge() -> void:
	_voile.color = Color(0.09, 0.07, 0.16)
	_voile.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(_voile)
	var c := CenterContainer.new()
	c.set_anchors_preset(Control.PRESET_FULL_RECT)
	_voile.add_child(c)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 22)
	c.add_child(v)
	var t := Label.new()
	t.text = "Quel look pour le jeu ?"
	_ecrit(t, "Bangers", 64, Color(1, 0.82, 0.25), 16)
	v.add_child(t)
	_ecrit(_titre_charge, "LilitaOne", 26, Color.WHITE, 0)
	v.add_child(_titre_charge)
	_barre.custom_minimum_size = Vector2(520, 30)
	_barre.max_value = 5
	_barre.show_percentage = false
	_barre.add_theme_stylebox_override("background", _boite(Color(0.2, 0.16, 0.32), 15, 0))
	_barre.add_theme_stylebox_override("fill", _boite(Color(0.9, 0.3, 0.3), 15, 0))
	v.add_child(_barre)


func avance(s: int) -> void:
	_barre.value = s + 0.4
	_titre_charge.text = "Préparation : " + Styles.NOMS[s]


func fini(s: int) -> void:
	_barre.value = 5
	_affiche(s)
	_toile.visible = true
	var tw := create_tween()
	tw.tween_property(_voile, "modulate:a", 0.0, 0.5)
	tw.tween_callback(_voile.queue_free)


func _affiche(s: int) -> void:
	_style = s
	_images.clear()
	_nom.text = Styles.NOMS[s]
	_phrase.text = Styles.PHRASES[s]
	_ruban.add_theme_stylebox_override("panel", _boite(Styles.ACCENTS[s].darkened(0.08), 26, 5))
	_ruban.pivot_offset = _ruban.size * 0.5
	var tw := _ruban.create_tween()
	tw.tween_property(_ruban, "scale", Vector2.ONE, 0.45).from(Vector2.ONE * 0.8).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	for k in 5:
		var p := _pastilles[k].create_tween().set_parallel()
		p.tween_property(_pastilles[k], "custom_minimum_size:x", 74.0 if k == s else 40.0, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		p.tween_property(_pastilles[k], "modulate:a", 1.0 if k == s else 0.6, 0.3)


## Change de style : l'image d'avant s'ouvre en rond sur la nouvelle.
func choisit(s: int) -> void:
	if _occupe or s == _style:
		return
	_occupe = true
	Jeu.son("clic", -4.0)
	_racine.visible = false
	var image: Image
	if DisplayServer.get_name() != "headless":  # Sans écran, rien n'est jamais dessiné.
		await RenderingServer.frame_post_draw
		image = get_viewport().get_texture().get_image()
	_racine.visible = true
	if image and not image.is_empty():
		_rideau.texture = ImageTexture.create_from_image(image)
		var m: ShaderMaterial = _rideau.material
		m.set_shader_parameter("ouverture", 0.0)
		m.set_shader_parameter("forme", _racine.size.x / maxf(1.0, _racine.size.y))
		m.set_shader_parameter("lisere", Styles.ACCENTS[s])
		_rideau.visible = true
	zone.change(s)
	_affiche(s)
	await get_tree().process_frame
	await get_tree().process_frame
	var tw := create_tween()
	tw.tween_method(func(k: float) -> void: (_rideau.material as ShaderMaterial).set_shader_parameter("ouverture", k), 0.0, 1.0, 0.65).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	await tw.finished
	_rideau.visible = false
	_rideau.texture = null
	_images.clear()
	_occupe = false


func _reconstruit() -> void:
	if _occupe:
		return
	Jeu.son("ting", -4.0)
	zone.reconstruit()


func _process(dt: float) -> void:
	_images.append(dt)
	if _images.size() > 90:
		_images.pop_front()
	if Engine.get_process_frames() % 15 == 0 and not _images.is_empty():
		var somme := 0.0
		for i in _images:
			somme += i
		_fps.text = "%d images/s\n%d débris" % [roundi(_images.size() / somme), zone.debris.actifs]
