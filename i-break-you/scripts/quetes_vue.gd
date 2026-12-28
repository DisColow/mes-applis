class_name QuetesVue
extends RefCounted
## L'écran des quêtes : le bandeau de l'objectif, la flèche, le bouton PARLER, la proposition et le carnet.

const BLEU := Color(0.45, 0.85, 1.0)  ## Les petites quêtes ; la grande est en jaune.
const VERT := Color(0.5, 0.85, 0.4)
const HAUT := 8.0
const LARGE_MAX := 540.0

var ui: Interface
var _grand_texte := ""
var _vu := ""  ## Ce que le bandeau affichait à l'image d'avant.
var _bat := 0.0
var _alerte := 0.0
var _large := 200.0
var _bandeau := Rect2()
var _parler_vu := 0.0


func _init(i: Interface) -> void:
	ui = i


func _q() -> Quetes:
	return ui.monde.quetes


func branche(m: Monde) -> void:
	_grand_texte = ""
	_vu = ""
	_bat = 0.0
	m.quetes.apparue.connect(func(q: Quete) -> void:
		_alerte = 1.0
		if q.annoncee and q.donneur.is_empty():
			ui._sur_message("Nouvelle quête dans le carnet : %s" % q.nom))
	m.quetes.etape_finie.connect(func(_quete: Quete) -> void:
		Jeu.son("ting", -3.0, 1.2))
	m.quetes.finie.connect(_sur_fin)


func objectif_change(t: String) -> void:
	_grand_texte = t


func _sur_fin(q: Quete) -> void:
	Jeu.son("niveau", -1.0, 1.1)
	Jeu.vibre(60)
	ui._montre_banniere("QUÊTE FINIE !", "%s : %s" % [q.nom, ", ".join(q.gains())], 2.2, 0.8)


# --- Pendant la partie ------------------------------------------------------------------

func dessine() -> void:
	var dt := ui._hud.get_process_delta_time()
	_dessine_bandeau(dt)
	_parler_vu = move_toward(_parler_vu, 1.0 if _q().proche() else 0.0, dt * 4.0)
	if _parler_vu > 0.0:
		var r := _boite_parler().grow(2.5 * sin(Time.get_ticks_msec() * 0.007))
		ui._hud.draw_style_box(ui._boite_ronde(ui.ENCRE, 26), r)
		ui._hud.draw_style_box(ui._boite_ronde(BLEU, 21), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 15)))
		ui._mot(r.get_center() + Vector2(0, -3), "PARLER", 34, ui.CREME, ui._titre_police)


## Une étiquette en haut au milieu : ce qu'il faut faire. La toucher ouvre le carnet.
func _dessine_bandeau(dt: float) -> void:
	var q := _q().en_vue()
	var texte := q.objectif() if q else _grand_texte
	_bandeau = Rect2()
	if texte == "" or ui.monde.livraisons.active >= 0:  # En livraison, la place est prise par la cargaison.
		return
	if texte != _vu:
		_bat = 1.0
		_vu = texte
	_bat = maxf(0.0, _bat - dt * 2.5)
	_alerte = maxf(0.0, _alerte - dt * 0.4)
	var h := ui._hud
	var coul := BLEU if q else ui.JAUNE
	var taille := 22
	while taille > 15 and _longueur(texte, taille) > LARGE_MAX - 84.0:
		taille -= 1
	var fond := minf(LARGE_MAX, _longueur(texte, taille) + 84.0)
	_large = lerpf(_large, fond, minf(1.0, dt * 12.0)) if _large < fond else fond
	var g := 5.0 * sin(_bat * PI)
	var haut := 44.0 if q == null else 54.0
	var r := Rect2(h.size.x / 2 - _large / 2 - g, HAUT - g, _large + 2 * g, haut + 2 * g)
	_bandeau = r
	h.draw_style_box(ui._boite_ronde(Color(ui.ENCRE, 0.72), 20), r)
	var c := Vector2(r.position.x + 30, r.get_center().y)
	_livre(c, coul, 1.0 + 0.25 * _bat)
	var x := r.position.x + 58 + (r.size.x - 74) / 2
	if q:
		ui._mot(Vector2(x, r.position.y + 13 + g), q.nom, 15, coul)
		ui._mot(Vector2(x, r.position.y + 34 + g), texte, taille, ui.CREME)
	else:
		ui._mot(Vector2(x, c.y), texte, taille, ui.CREME)
	var n := _q().neuves()
	if n > 0:
		var p := r.position + Vector2(8, 6)
		var e := 11.0 + 5.0 * _alerte * absf(sin(Time.get_ticks_msec() * 0.008))
		ui._disque(p, e, ui.ROUGE)
		ui._mot(p, str(n), 16, ui.CREME)


func _longueur(t: String, taille: int) -> float:
	return ui._police.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x


func _livre(c: Vector2, coul: Color, e: float) -> void:
	for s: float in [-1.0, 1.0]:
		ui._hud.draw_colored_polygon(PackedVector2Array([c + Vector2(0, -8) * e, c + Vector2(15 * s, -12) * e, c + Vector2(15 * s, 9) * e, c + Vector2(0, 13) * e]), ui.ENCRE)
		ui._hud.draw_colored_polygon(PackedVector2Array([c + Vector2(1.5 * s, -5) * e, c + Vector2(12 * s, -8.5) * e, c + Vector2(12 * s, 6.5) * e, c + Vector2(1.5 * s, 9.5) * e]), coul)


func _boite_parler() -> Rect2:
	var y := lerpf(ui._hud.size.y + 50.0, ui._hud.size.y - 250.0, ease(_parler_vu, 0.35))
	return Rect2(ui._hud.size.x / 2 - 150, y, 270, 72)


func touche(p: Vector2) -> bool:
	if _parler_vu > 0.7 and _boite_parler().grow(8).has_point(p):
		Jeu.son("clic")
		parle()
		return true
	if _bandeau.size.x > 0.0 and _bandeau.grow_individual(8, 8, 8, 2).has_point(p):
		Jeu.son("clic")
		ouvre()
		return true
	return false


## Vrai si la flèche est pour une petite quête, même quand il n'y a rien à montrer.
func fleche() -> bool:
	var q := _q().en_vue()
	if q == null:
		return false
	var but: Variant = q.but()
	if but != null:
		ui._fleche_vers(but + Vector3.UP * 3.0, int(ui.monde.heros.position.distance_to(but)), BLEU)
	return true


# --- Fenêtres ---------------------------------------------------------------------------

func parle() -> void:
	var q := _q().proche()
	if q == null or not ui._joue():
		return
	ui._relache()
	ui.get_tree().paused = true
	var rang := HBoxContainer.new()
	rang.add_theme_constant_override("separation", 24)
	var figure := Formes.new()
	Figurine.ajoute(figure, "mamie", q.donneur.teintes[0], q.donneur.teintes[1])
	var image := Vitrine.new(figure.maillage(), 210)
	image.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	rang.add_child(image)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	rang.add_child(v)
	var mot := _a_gauche(q.donneur.mot, 25, 520.0)
	v.add_child(mot)
	v.add_child(_etiquettes(q))
	var pied := HBoxContainer.new()
	pied.alignment = BoxContainer.ALIGNMENT_CENTER
	pied.add_theme_constant_override("separation", 14)
	pied.add_child(ui._bouton("Je m'en occupe !", ui.JAUNE, func() -> void:
		_q().accepte(q)
		Jeu.son("pret", 0.0, 1.1)
		ui._reprend()
		ui._montre_banniere(q.nom.to_upper(), q.ligne(0), 1.8, 0.75), 330.0))
	pied.add_child(ui._bouton("Plus tard", Color(0.8, 0.77, 0.72), ui._reprend, 230.0))
	ui._ouvre_popup(q.donneur.nom.to_upper(), [rang, pied])
	# Les mots arrivent un par un, comme quand elle parle.
	mot.visible_ratio = 0.0
	mot.create_tween().tween_property(mot, "visible_ratio", 1.0, 0.018 * mot.text.length()).set_delay(0.25)
	Jeu.son("voix_josette", -4.0, 1.1)


func ouvre() -> void:
	if ui._joue():
		ui._relache()
		ui.get_tree().paused = true
		carnet()


func _a_gauche(t: String, taille: int, large := 0.0, coul := Interface.ENCRE) -> Label:
	var l := ui._ligne(t, taille)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
	l.add_theme_color_override("font_color", coul)
	if large > 0.0:
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size.x = large
	return l


func _boite(coul: Color, marge := 12) -> PanelContainer:
	var p := PanelContainer.new()
	var s := ui._cadre(coul, 18, 4)
	s.set_content_margin_all(marge)
	s.content_margin_left = marge + 6
	s.content_margin_right = marge + 6
	s.content_margin_bottom = marge + 8
	p.add_theme_stylebox_override("panel", s)
	p.mouse_filter = Control.MOUSE_FILTER_PASS  # Le doigt qui part d'une carte fait défiler la liste.
	return p


## Ce qu'on gagne, en petites étiquettes.
func _etiquettes(q: Quete) -> HBoxContainer:
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 8)
	h.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for t in q.gains():
		var p := PanelContainer.new()
		var s := StyleBoxFlat.new()
		s.bg_color = ui.ENCRE
		s.set_corner_radius_all(12)
		s.content_margin_left = 12
		s.content_margin_right = 12
		s.content_margin_top = 3
		s.content_margin_bottom = 3
		p.add_theme_stylebox_override("panel", s)
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.add_child(_a_gauche(t, 17, 0.0, ui.JAUNE))
		h.add_child(p)
	return h


## À gauche la grande quête et ses étapes, à droite les petites. depuis_pause : le retour y ramène.
func carnet(depuis_pause := false) -> void:
	var qs := _q()
	var corps := HBoxContainer.new()
	corps.add_theme_constant_override("separation", 16)
	corps.add_child(_grande())
	var liste := VBoxContainer.new()
	liste.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	liste.add_theme_constant_override("separation", 10)
	var cartes: Array[Control] = []
	if qs.ouvertes():
		var ordre := qs.liste.filter(func(q: Quete) -> bool: return q.etat != Quete.Etat.CACHEE)
		var poids := func(q: Quete) -> int: return 0 if q == qs.suivie else [9, 2, 1, 3][q.etat]
		for p in 4:
			for q: Quete in ordre:
				if poids.call(q) == p:
					cartes.append(_carte(q))
	for c in cartes:
		liste.add_child(c)
	if cartes.is_empty():
		var mot := "Les petites quêtes attendront.\nLà, c'est sérieux." if not qs.ouvertes() else "Rien pour l'instant.\nPromène-toi un peu."
		var vide := ui._ligne(mot, 23)
		vide.size_flags_vertical = Control.SIZE_EXPAND_FILL
		vide.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		liste.size_flags_vertical = Control.SIZE_EXPAND_FILL
		liste.add_child(vide)
	var cadre := ScrollContainer.new()
	cadre.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	cadre.custom_minimum_size = Vector2(640, 410)
	cadre.scroll_deadzone = 12
	cadre.add_child(liste)
	corps.add_child(cadre)
	var pied := ui._bouton("Retour" if depuis_pause else "Reprendre", ui.JAUNE, ui._popup_pause if depuis_pause else ui._reprend, 330.0)
	pied.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	ui._ouvre_popup("CARNET DE QUÊTES", [corps, pied])
	for q in qs.liste:
		q.neuve = false
	for k in mini(cartes.size(), 5):  # Les cartes arrivent l'une après l'autre.
		cartes[k].modulate.a = 0.0
		cartes[k].create_tween().tween_property(cartes[k], "modulate:a", 1.0, 0.2).set_delay(0.12 + 0.06 * k)


func _coche(faite: bool, ici: bool) -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(26, 26)
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	c.draw.connect(func() -> void:
		var o := Vector2(13, c.size.y / 2)
		c.draw_circle(o, 12, ui.ENCRE, true, -1, true)
		c.draw_circle(o, 8.5, VERT if faite else (ui.JAUNE if ici else ui.CREME), true, -1, true)
		if faite:
			c.draw_polyline(PackedVector2Array([o + Vector2(-5, 0), o + Vector2(-1, 4), o + Vector2(6, -5)]), ui.ENCRE, 3.5, true))
	return c


func _grande() -> PanelContainer:
	var g := ui.monde.grande_quete()
	var p := _boite(Color(1.0, 0.88, 0.5), 14)
	p.custom_minimum_size.x = 440
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 9)
	p.add_child(v)
	v.add_child(_a_gauche("LA GRANDE QUÊTE", 16, 0.0, Color(0.62, 0.3, 0.05)))
	v.add_child(_a_gauche(g.nom, 29))
	v.add_child(_a_gauche(g.resume, 18, 400.0))
	var ici := false
	for e: Array in g.etapes:
		var courante: bool = not e[1] and not ici
		ici = ici or courante
		var rang := HBoxContainer.new()
		rang.add_theme_constant_override("separation", 10)
		rang.add_child(_coche(e[1], courante))
		var l := _a_gauche(e[0], 21 if courante else 19, 355.0, ui.ENCRE if courante or e[1] else Color(ui.ENCRE, 0.6))
		rang.add_child(l)
		v.add_child(rang)
	if _q().ouvertes():
		var reste := Control.new()
		reste.size_flags_vertical = Control.SIZE_EXPAND_FILL
		v.add_child(reste)
		v.add_child(_suivre(null, 400.0))
	return p


## Bas du bandeau : ce qui se range dessous s'en sert.
func bas() -> float:
	return _bandeau.end.y if _bandeau.size.x > 0.0 else 0.0


## Le bouton qui choisit la quête montrée par la flèche.
func _suivre(q: Quete, large: float) -> Button:
	var qs := _q()
	var suivie := qs.suivie == q
	var b := ui._petit("Suivie" if suivie else "Suivre", VERT if suivie else (BLEU if q else ui.JAUNE), large, Callable())
	b.mouse_filter = Control.MOUSE_FILTER_PASS
	b.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	b.disabled = suivie
	if suivie:
		b.add_theme_stylebox_override("disabled", b.get_theme_stylebox("normal"))
		b.add_theme_color_override("font_disabled_color", ui.ENCRE)
	b.pressed.connect(func() -> void:
		qs.suis(q)
		ui._reprend())
	return b


func _carte(q: Quete) -> PanelContainer:
	var finie := q.etat == Quete.Etat.FINIE
	var coul := Color(0.78, 0.9, 0.98)
	if finie:
		coul = Color(0.82, 0.93, 0.76)
	elif q.etat == Quete.Etat.PROPOSEE:
		coul = Color(0.97, 0.93, 0.86)
	var p := _boite(coul, 10)
	var rang := HBoxContainer.new()
	rang.mouse_filter = Control.MOUSE_FILTER_IGNORE
	rang.add_theme_constant_override("separation", 14)
	p.add_child(rang)
	var v := VBoxContainer.new()
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 5)
	rang.add_child(v)
	v.add_child(_a_gauche(("Nouveau ! " if q.neuve else "") + q.nom, 24))
	if finie:
		rang.add_child(_coche(true, false))
		return p
	if q == _q().suivie:
		v.add_child(_a_gauche(q.resume, 16, 420.0))
	v.add_child(_a_gauche(q.objectif(), 19, 420.0))
	if q.etat == Quete.Etat.EN_COURS and q.total(q.rang) > 1:
		v.add_child(_barre(float(q.compte(q.rang)) / q.total(q.rang)))
	v.add_child(_etiquettes(q))
	rang.add_child(_suivre(q, 128.0))
	return p


func _barre(part: float) -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(300, 16)
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	c.draw.connect(func() -> void:
		c.draw_style_box(ui._boite_ronde(ui.ENCRE, 8), Rect2(0, 0, 300, 16))
		if part > 0.0:
			c.draw_style_box(ui._boite_ronde(BLEU, 5), Rect2(3, 3, maxf(10.0, 294 * part), 10)))
	return c
