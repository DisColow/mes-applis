class_name FeuilleFacture
extends ColorRect
## La facture à l'écran : la feuille sort de l'imprimante, les lignes tombent une à une, le total grimpe,
## puis le tampon. À droite, M. Plinthe suit l'addition. Toucher la feuille affiche tout d'un coup.

const PAPIER := Vector2(700, 640)
const VISIBLES := 9  ## Lignes affichées ; les plus petites sont regroupées dans « Divers ».

var interface: Interface
var facture: Facture
var boutons: Array = []  ## Ceux du bas, à droite.
var finie := false  ## Tout est affiché.
var _papier := Control.new()
var _rangs: Array[Control] = []
var _somme := Label.new()
var _affiche := 0.0
var _tampon := Label.new()
var _portrait := PortraitPlinthe.new()
var _bulle := Label.new()
var _bas := VBoxContainer.new()
var _film: Tween


func _ready() -> void:
	color = Color(Interface.ENCRE, 0.0)
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	theme = interface._hud.theme
	_papier.custom_minimum_size = PAPIER
	_papier.size = PAPIER
	_papier.pivot_offset = PAPIER / 2
	_papier.mouse_filter = MOUSE_FILTER_IGNORE
	_papier.draw.connect(_dessine_papier)
	_portrait.scale = Vector2.ONE * 0.62
	add_child(_portrait)
	add_child(_papier)
	_remplis()
	_bulle.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_bulle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	interface._texte(_bulle, 26, Interface.CREME)
	add_child(_bulle)
	_bas.add_theme_constant_override("separation", 10)
	_bas.modulate.a = 0.0
	add_child(_bas)
	for b: Button in boutons:
		b.disabled = true
		_bas.add_child(b)
	_place()
	_portrait.position.x = size.x + 300
	resized.connect(_place)
	_portrait.prends("malin")
	_joue()


func _place() -> void:
	var marge := maxf(24.0, (size.x - PAPIER.x - 460.0) / 3.0)
	_papier.position = Vector2(marge, (size.y - PAPIER.y) / 2)
	_bas.reset_size()
	var milieu := (marge * 2.0 + PAPIER.x + size.x - marge) / 2.0
	_bas.position = Vector2(milieu - _bas.size.x / 2, size.y - _bas.size.y - 24)
	_portrait.position = Vector2(milieu, 190)
	_bulle.size = Vector2(430, 76)
	_bulle.position = Vector2(milieu - 215, _bas.position.y - 86)


func _label(t: String, taille: int, r: Rect2, coul := Interface.ENCRE, a := HORIZONTAL_ALIGNMENT_LEFT, titre := false) -> Label:
	var l := Label.new()
	l.text = t
	l.horizontal_alignment = a
	interface._texte(l, taille, coul, titre)
	l.add_theme_constant_override("outline_size", 0)
	l.position = r.position
	l.size = r.size
	l.clip_text = true
	return l


func _remplis() -> void:
	var d := HORIZONTAL_ALIGNMENT_RIGHT
	_papier.add_child(_label("NORMA", 58, Rect2(34, 14, 300, 66), Color(0.86, 0.2, 0.22), HORIZONTAL_ALIGNMENT_LEFT, true))
	_papier.add_child(_label("FACTURE", 40, Rect2(366, 16, 300, 48), Interface.ENCRE, d, true))
	_papier.add_child(_label("à régler sous 3 jours, en souriant", 16, Rect2(366, 60, 300, 22), Color(0.45, 0.42, 0.52), d))
	_papier.add_child(_label("Client : M. Ibrek Iou, en slip", 19, Rect2(34, 84, 500, 26)))
	var l := facture.lignes.duplicate()
	if l.size() > VISIBLES:  # Les petites sommes ensemble, sans changer l'ordre des autres.
		var tri := l.duplicate()
		tri.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.total > b.total)
		var petites := tri.slice(VISIBLES - 1)
		l = l.filter(func(x: Dictionary) -> bool: return x not in petites)
		var reste := 0
		for x: Dictionary in petites:
			reste += int(x.total)
		l.append({"nom": "Divers, éparpillé partout", "combien": 0, "prix": 0, "total": reste})
	var y := 124.0
	for x: Dictionary in l:
		_rang(y, x.nom, "" if x.combien == 0 else "%d x %s" % [x.combien, Facture.euros(x.prix)], Facture.euros(x.total), Interface.ENCRE)
		y += 38.0
	y = 124.0 + VISIBLES * 38.0 + 8.0
	if facture.ardoise > 0:
		_rang(y, "Dégâts chez les villageois (retirés)", "", Facture.euros(-facture.ardoise), Color(0.86, 0.2, 0.22))
	else:
		_rang(y, "Dégâts chez les villageois", "", "aucun, bravo", Color(0.16, 0.55, 0.3))
	_papier.add_child(_label("TOTAL", 46, Rect2(34, 548, 220, 60), Interface.ENCRE, HORIZONTAL_ALIGNMENT_LEFT, true))
	_somme = _label(Facture.euros(0), 58, Rect2(240, 538, 426, 74), Color(0.86, 0.2, 0.22), d, true)
	_papier.add_child(_somme)
	_tampon.text = "NOUVEAU RECORD !" if facture.nouveau and facture.record > 0 else "IMPAYÉ"
	interface._texte(_tampon, 50 if facture.nouveau and facture.record > 0 else 76, Color(0.86, 0.2, 0.22), true)
	_tampon.add_theme_color_override("font_outline_color", Color(1.0, 0.97, 0.9))
	_tampon.visible = false
	_papier.add_child(_tampon)


func _rang(y: float, nom: String, detail: String, somme: String, coul: Color) -> void:
	var r := Control.new()
	r.position = Vector2(0, y)
	r.size = Vector2(PAPIER.x, 38)
	r.mouse_filter = MOUSE_FILTER_IGNORE
	r.add_child(_label(nom, 21, Rect2(34, 4, 376, 30), coul))
	r.add_child(_label(detail, 18, Rect2(400, 6, 140, 28), Color(0.45, 0.42, 0.52), HORIZONTAL_ALIGNMENT_RIGHT))
	r.add_child(_label(somme, 22, Rect2(526, 4, 140, 30), coul, HORIZONTAL_ALIGNMENT_RIGHT))
	r.modulate.a = 0.0
	_papier.add_child(r)
	_rangs.append(r)


func _dessine_papier() -> void:
	var s := StyleBoxFlat.new()
	s.bg_color = Color(1.0, 0.98, 0.93)
	s.set_corner_radius_all(6)
	s.set_border_width_all(5)
	s.border_color = Interface.ENCRE
	s.shadow_color = Color(0, 0, 0, 0.4)
	s.shadow_size = 20
	_papier.draw_style_box(s, Rect2(Vector2.ZERO, PAPIER))
	for k in VISIBLES:
		if k % 2 == 0:
			_papier.draw_rect(Rect2(24, 124 + k * 38, PAPIER.x - 48, 38), Color(0.9, 0.92, 0.98))
	for y: float in [116.0, 124.0 + VISIBLES * 38.0 + 3.0, 530.0]:
		_papier.draw_line(Vector2(24, y), Vector2(PAPIER.x - 24, y), Interface.ENCRE, 3.0)
	for k in 17:  # Le bord perforé de l'imprimante.
		for x: float in [12.0, PAPIER.x - 12.0]:
			_papier.draw_circle(Vector2(x, 24 + k * 37), 4.5, Color(Interface.ENCRE, 0.3), true, -1, true)


func _joue() -> void:
	var fin := _papier.position
	_papier.position.y = size.y + 40.0
	_papier.rotation = 0.05
	_film = create_tween()
	_film.tween_property(self, "color:a", 0.72, 0.25)
	_film.parallel().tween_property(_papier, "position:y", fin.y, 0.7).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_film.parallel().tween_property(_papier, "rotation", -0.012, 0.7).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	var milieu := _bas.position.x + _bas.size.x / 2
	_film.parallel().tween_property(_portrait, "position:x", milieu, 0.6).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(0.2)
	var n := _rangs.size()
	for k in n:
		var r := _rangs[k]
		_film.tween_callback(func() -> void:
			Jeu.son("clic", -4.0, 0.9 + 0.05 * k)
			r.position.x = -26.0)
		_film.tween_property(r, "modulate:a", 1.0, 0.12)
		_film.parallel().tween_property(r, "position:x", 0.0, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		_film.parallel().tween_method(_compte, facture.degats * float(k) / n, facture.degats * float(k + 1) / n if k < n - 1 else float(facture.total), 0.24)
		if k == n / 3:
			_film.tween_callback(func() -> void: _portrait.prends("nerveux"))
		elif k == n * 2 / 3:
			_film.tween_callback(func() -> void: _portrait.prends("panique"))
	_film.tween_interval(0.3)
	_film.tween_callback(_conclut)


func _compte(v: float) -> void:
	_affiche = v
	_somme.text = Facture.euros(int(v))


## Le tampon tombe, M. Plinthe réagit et les boutons arrivent.
func _conclut() -> void:
	if finie:
		return
	finie = true
	_compte(facture.total)
	for r in _rangs:
		r.modulate.a = 1.0
		r.position.x = 0.0
	_tampon.visible = true
	_tampon.reset_size()
	_tampon.pivot_offset = _tampon.size / 2
	_tampon.position = Vector2(PAPIER.x * 0.5 + 8.0, 62) - _tampon.size / 2
	_tampon.rotation = -0.12
	_tampon.scale = Vector2.ONE * 3.0
	_tampon.modulate.a = 0.0
	var tw := create_tween()
	tw.tween_property(_tampon, "scale", Vector2.ONE, 0.16).set_ease(Tween.EASE_IN)
	tw.parallel().tween_property(_tampon, "modulate:a", 0.92, 0.1)
	tw.tween_callback(func() -> void:
		Jeu.son("boum", -4.0, 1.4)
		Jeu.vibre(70))
	tw.tween_property(_papier, "scale", Vector2.ONE * 0.985, 0.05)
	tw.tween_property(_papier, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if facture.record <= 0:
		_bulle.text = "« %s. »\nÀ battre la prochaine fois !" % facture.rang()
	elif facture.nouveau:
		_bulle.text = "« %s ! »\nAncien record : %s" % [facture.rang(), Facture.euros(facture.record)]
	else:
		_bulle.text = "« %s. »\nRecord à battre : %s" % [facture.rang(), Facture.euros(facture.record)]
	_portrait.prends("fond" if facture.nouveau else "malin")
	for b: Button in boutons:
		b.disabled = false
	_bulle.modulate.a = 0.0
	var y := _bas.position.y
	_bas.position.y = y + 50.0
	var tb := create_tween().set_parallel()
	tb.tween_property(_bas, "modulate:a", 1.0, 0.25)
	tb.tween_property(_bulle, "modulate:a", 1.0, 0.25)
	tb.tween_property(_bas, "position:y", y, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and not finie:
		accept_event()
		if _film.get_total_elapsed_time() < 0.8:  # Le doigt qui terminait le dialogue.
			return
		_film.kill()
		_place()
		_papier.rotation = -0.012
		color.a = 0.72
		_conclut()
