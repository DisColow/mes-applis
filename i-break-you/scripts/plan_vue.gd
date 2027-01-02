class_name PlanVue
extends RefCounted
## L'écran de la carte : le bouton en jeu, la feuille en plein écran (voir plan_region.gd), ses boutons, et la flèche rose du repère.

var ui: Interface
var plan: PlanRegion
var _fiche: PanelContainer
var _presse := 0.0


func _init(i: Interface) -> void:
	ui = i


func branche(m: Monde) -> void:
	plan = null
	m.contrees.explore.arrive.connect(func() -> void: ui._sur_message("Te voilà à ton repère."))


## Il y a une carte de la première région. Ailleurs, et face à l'armée, on se débrouille.
func disponible() -> bool:
	var m := ui.monde
	return m.zone == "monde" and m.contrees.is_inside_tree() and m.armee == null and not ui._a_part()


func ouverte() -> bool:
	return is_instance_valid(plan) and ui._popup != null and ui._popup.is_ancestor_of(plan)


# --- En jeu ------------------------------------------------------------------------

func pos() -> Vector2:
	return ui._pos_pause() - Vector2(72, 0)


func touche(p: Vector2) -> bool:
	if not disponible() or p.distance_to(pos()) > 36.0:
		return false
	Jeu.son("clic")
	_presse = 1.0
	ouvre()
	return true


func dessine() -> void:
	if not disponible():
		return
	_presse = maxf(0.0, _presse - ui._hud.get_process_delta_time() * 4.0)
	var p := pos()
	var e := 1.0 - 0.12 * _presse
	ui._disque(p, 28 * e, ui.CREME, 0.9)
	_picto(ui._hud, p, e)


## Une carte pliée en trois, avec son épingle.
static func _picto(c: CanvasItem, p: Vector2, e: float) -> void:
	for k in 3:
		var x := -16.5 + k * 11.0
		var h := 3.0 if k % 2 else -3.0
		c.draw_colored_polygon(PackedVector2Array([p + Vector2(x, -9 - h) * e, p + Vector2(x + 11, -9 + h) * e, p + Vector2(x + 11, 13 + h) * e, p + Vector2(x, 13 - h) * e]), [Color(0.35, 0.72, 0.4), Color(0.26, 0.58, 0.36), Color(0.35, 0.72, 0.4)][k])
	c.draw_circle(p + Vector2(3, -8) * e, 7.5 * e, Interface.ENCRE, true, -1, true)
	c.draw_colored_polygon(PackedVector2Array([p + Vector2(-4, -6) * e, p + Vector2(10, -6) * e, p + Vector2(3, 7) * e]), Interface.ENCRE)
	c.draw_circle(p + Vector2(3, -8) * e, 4.6 * e, Interface.ROUGE, true, -1, true)


## La flèche vers le repère passe avant celle des quêtes : c'est lui qui vient de la demander.
func fleche() -> bool:
	if not disponible() or ui.monde.contrees.explore.repere == Vector2.INF:
		return false
	var r := ui.monde.contrees.explore.repere
	var m := ui.monde
	var but := m.quetes.chemin(Vector3(r.x, m.hauteur(r.x, r.y), r.y))
	ui._fleche_vers(but + Vector3.UP * 3.0, int(m.contrees.explore.ou().distance_to(r)), PlanRegion.ROSE)
	return true


# --- La carte ouverte ------------------------------------------------------------------

func ouvre(depuis_pause := false) -> void:
	if not disponible() or not (depuis_pause or ui._joue()):
		return
	ui._relache()
	ui.get_tree().paused = true
	ui._ferme_popup(false)
	var fond := ColorRect.new()
	fond.color = Color(0.2, 0.15, 0.3)
	fond.set_anchors_preset(Control.PRESET_FULL_RECT)
	fond.theme = ui._hud.theme
	ui.add_child(fond)
	ui.move_child(fond, ui._voile.get_index())
	ui._popup = fond
	plan = PlanRegion.new(ui.monde)
	plan.choisi.connect(_montre)
	fond.add_child(plan)
	_fiche = null
	var colonne := VBoxContainer.new()
	colonne.position = Vector2(26, 14)
	colonne.add_theme_constant_override("separation", 7)
	colonne.mouse_filter = Control.MOUSE_FILTER_IGNORE
	fond.add_child(colonne)
	var titre := Label.new()
	titre.text = "CARTE"
	ui._texte(titre, 60, ui.JAUNE, true)
	colonne.add_child(titre)
	var c := ui.monde.contrees
	colonne.add_child(_compte("Lieux", c.vus.size(), Contrees.LIEUX.size(), ui.JAUNE))
	colonne.add_child(_compte("Camps libérés", ui.monde.camps.liberes(), ui.monde.camps.liste.size(), Color(0.5, 0.85, 0.4)))
	var boutons: Array[Button] = [
		_rond("×", ui.ROUGE, func() -> void: ferme(depuis_pause)),
		_rond("+", ui.CREME, func() -> void: plan.agrandit(1.6)),
		_rond("−", ui.CREME, func() -> void: plan.agrandit(1.0 / 1.6)),
		_rond("", Color(1.0, 0.95, 0.5), func() -> void: plan.va(c.explore.ou(), plan.zoom_min() * 2.6))]
	boutons[3].draw.connect(func() -> void:
		var o := boutons[3].size / 2 - Vector2(0, 3)
		boutons[3].draw_colored_polygon(PackedVector2Array([o + Vector2(0, -16), o + Vector2(12, 12), o + Vector2(0, 6), o + Vector2(-12, 12)]), ui.ENCRE))
	for k in 4:
		var b := boutons[k]
		b.set_anchors_preset(Control.PRESET_TOP_RIGHT if k == 0 else Control.PRESET_BOTTOM_RIGHT)
		b.offset_left = -90
		b.offset_right = -26
		b.offset_top = 20 if k == 0 else -[0, 242, 166, 90][k]
		b.offset_bottom = b.offset_top + 64
		fond.add_child(b)
	# La feuille arrive en se dépliant, le reste glisse du bord.
	plan.pivot_offset = fond.size / 2
	var tw := fond.create_tween().set_parallel().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(plan, "scale", Vector2.ONE, 0.34).from(Vector2(0.72, 0.8))
	tw.tween_property(plan, "rotation", 0.0, 0.34).from(-0.05)
	tw.tween_property(colonne, "position:x", 26.0, 0.34).from(-320.0)
	tw.tween_property(fond, "modulate:a", 1.0, 0.14).from(0.0)
	Jeu.son("clic", -4.0, 0.7)


func ferme(vers_pause := false) -> void:
	if vers_pause:
		ui._popup_pause()
	else:
		ui._reprend()


func _rond(t: String, coul: Color, action: Callable) -> Button:
	var b := ui._bouton(t, coul, action, 64.0)
	b.custom_minimum_size = Vector2(64, 64)
	b.size = Vector2(64, 64)
	b.add_theme_font_size_override("font_size", 38)
	for e: String in ["normal", "hover", "pressed"]:
		var s: StyleBoxFlat = b.get_theme_stylebox(e).duplicate()
		s.set_corner_radius_all(32)
		s.set_content_margin_all(0)
		s.border_width_bottom = 8
		s.content_margin_bottom = 4
		b.add_theme_stylebox_override(e, s)
	return b


func _compte(t: String, n: int, sur: int, coul: Color) -> PanelContainer:
	var p := PanelContainer.new()
	var s := StyleBoxFlat.new()
	s.bg_color = ui.ENCRE
	s.set_corner_radius_all(14)
	s.content_margin_left = 14
	s.content_margin_right = 14
	s.content_margin_top = 4
	s.content_margin_bottom = 4
	p.add_theme_stylebox_override("panel", s)
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	p.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var l := ui._ligne("%s : %d sur %d" % [t, n, sur], 20)
	l.add_theme_color_override("font_color", coul)
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	p.add_child(l)
	return p


## La fiche de l'endroit touché, en bas à gauche.
func _montre(r: Dictionary) -> void:
	if is_instance_valid(_fiche):
		var vieille := _fiche
		vieille.create_tween().tween_property(vieille, "modulate:a", 0.0, 0.1).finished.connect(vieille.queue_free)
		_fiche = null
	if r.is_empty():
		return
	var x := ui.monde.contrees.explore
	_fiche = PanelContainer.new()
	var s := ui._cadre(ui.CREME, 22, 5)
	s.set_content_margin_all(16)
	s.content_margin_bottom = 20
	_fiche.add_theme_stylebox_override("panel", s)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 6)
	_fiche.add_child(v)
	var mystere: bool = r.genre == PlanRegion.G.MYSTERE
	for t: Array in [["ENDROIT INCONNU" if mystere else r.nom, 24, ui.ENCRE], [r.mot, 18, Color(ui.ENCRE, 0.8)], ["À %d m" % roundi(x.ou().distance_to(r.p)), 18, Color(0.62, 0.3, 0.05)]]:
		v.add_child(ui.quetes._a_gauche(t[0], t[1], 290.0, t[2]))
	var la: bool = x.repere != Vector2.INF and x.repere.distance_to(r.p) < 2.0
	v.add_child(ui._bouton("Enlever le repère" if la else "Y aller", Color(0.86, 0.82, 0.76) if la else PlanRegion.ROSE, func() -> void:
		pose_repere(Vector2.INF if la else r.p), 290.0))
	ui._popup.add_child(_fiche)
	_fiche.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_LEFT, Control.PRESET_MODE_MINSIZE, 24)
	_fiche.grow_vertical = Control.GROW_DIRECTION_BEGIN
	var tw := _fiche.create_tween().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(_fiche, "position:x", 24.0, 0.28).from(-360.0)


func pose_repere(p: Vector2) -> void:
	ui.monde.contrees.explore.repere = p
	Jeu.son("pret" if p != Vector2.INF else "clic", -3.0, 1.2)
	plan._releve()
	plan.choix = {}
	_montre({})
