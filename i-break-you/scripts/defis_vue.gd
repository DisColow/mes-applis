class_name DefisVue
extends RefCounted
## L'écran des défis de destruction : le choix, l'annonce et le décompte, la jauge pendant qu'on casse, puis la médaille.
## Les règles sont dans defis.gd, la partie dans terrain_defi.gd.

const GRIS := Color(0.8, 0.77, 0.72)

var ui: Interface
var couche := Control.new()  ## Au-dessus des commandes : l'annonce et le décompte.
var _dit := -1  ## Dernier chiffre du décompte.
var _choc := 0.0
var _reste := 0
var _bouton_vu := 0.0
var _jauge := 0.0


func _init(i: Interface) -> void:
	ui = i
	couche.set_anchors_preset(Control.PRESET_FULL_RECT)
	couche.mouse_filter = Control.MOUSE_FILTER_IGNORE
	couche.draw.connect(_dessine_annonce)


func terrain() -> TerrainDefi:
	return ui.monde as TerrainDefi


func en_cours() -> bool:
	return ui.monde is TerrainDefi


func branche(m: Monde) -> void:
	_dit = -1
	_reste = 0
	_jauge = 0.0
	if m is TerrainDefi:
		m.termine.connect(_resultat)


# --- Le choix -------------------------------------------------------------------

## Au stand du hameau : le même bouton que l'étal de Josette.
func boite() -> Rect2:
	var y := lerpf(ui._hud.size.y + 50.0, ui._hud.size.y - 250.0, ease(_bouton_vu, 0.35))
	return Rect2(ui._hud.size.x / 2 - 150, y, 270, 72)


func touche(p: Vector2) -> bool:
	if _bouton_vu < 0.7 or not boite().grow(8).has_point(p):
		return false
	Jeu.son("clic")
	au_stand()
	return true


func au_stand() -> void:
	if not ui._joue() or ui.monde.guichet == null or not ui.monde.guichet.proche():
		return
	ui._relache()
	ui.get_tree().paused = true
	ui.monde.guichet.paie()
	choix()


## Depuis le menu, le stand, ou la fin d'un défi.
func choix() -> void:
	var grille := GridContainer.new()
	grille.columns = 3
	grille.add_theme_constant_override("h_separation", 12)
	grille.add_theme_constant_override("v_separation", 12)
	for k in Defis.LISTE.size():
		grille.add_child(_carte(k))
	var pied := ui._bouton("Quitter les défis" if en_cours() else "Une autre fois", GRIS, _sors, 330.0)
	pied.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	ui._ouvre_popup("CASSE-TOUT", [ui._ligne("La force est prêtée : la même pour tout le monde. Le record, lui, est à toi.", 21), grille, pied])


func _sors() -> void:
	if en_cours():
		ui.quitter_defi.emit()
	elif ui._hud.visible:
		ui._reprend()
	else:
		ui._ferme_popup()


func _carte(k: int) -> Button:
	var d: Dictionary = Defis.LISTE[k]
	var c := ui._bouton("", d.teinte.lerp(Interface.CREME, 0.42), part.bind(k), 366.0)
	c.custom_minimum_size.y = 186
	var m := Defis.medaille(k)
	c.draw.connect(func() -> void:
		c.draw_set_transform(Vector2(62, 78))
		_picto(c, k)
		c.draw_set_transform(Vector2.ZERO)
		_medaille(c, Vector2(62, 152), 13.0, m)
		var t: String = "Pas encore de médaille" if m == 0 else String(Defis.NOMS[m]).capitalize()
		if Defis.record(k) >= 0.0:
			t = "%s%s" % ["" if m == 0 else t + " : ", Defis.dit(k, Defis.record(k))]
		c.draw_string(ui._police, Vector2(86, 159), t, HORIZONTAL_ALIGNMENT_LEFT, 266, 19, Interface.ENCRE))
	var nom := ui._ligne(d.nom, 27)
	nom.add_theme_font_override("font", ui._titre_police)
	nom.add_theme_font_size_override("font_size", 33 if String(d.nom).length() < 16 else 29)
	var regle := ui._ligne(d.regle, 19)
	regle.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	for l: Label in [nom, regle]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
		l.mouse_filter = Control.MOUSE_FILTER_IGNORE
		l.position = Vector2(126, 12 if l == nom else 56)
		l.size = Vector2(228, 40 if l == nom else 74)
		c.add_child(l)
	return c


static func _medaille(c: Control, p: Vector2, r: float, m: int) -> void:
	if m > 0:
		for s: float in [-1.0, 1.0]:
			c.draw_colored_polygon(PackedVector2Array([p + Vector2(0, -r * 0.4), p + Vector2(s * r * 1.15, -r * 1.7), p + Vector2(s * r * 0.35, -r * 1.7)]), Interface.ROUGE)
	c.draw_circle(p, r, Interface.ENCRE, true, -1, true)
	c.draw_circle(p, r * 0.76, Defis.TEINTES[m], true, -1, true)
	if m > 0:
		c.draw_circle(p - Vector2(r * 0.24, r * 0.26), r * 0.2, Color(1, 1, 1, 0.7), true, -1, true)


## Un petit dessin par défi, autour de l'origine, dans un carré de cent points.
func _picto(c: Control, k: int) -> void:
	var e := Interface.ENCRE
	c.draw_circle(Vector2.ZERO, 48, e, true, -1, true)
	c.draw_circle(Vector2.ZERO, 43, Defis.LISTE[k].teinte, true, -1, true)
	var blanc := Interface.CREME
	match String(Defis.LISTE[k].id):
		"un-coup":
			for i in 4:
				c.draw_set_transform(Vector2(62 - 24 + i * 17, 78 + 6), 0.62 - i * 0.2)
				c.draw_rect(Rect2(-7, -25, 14, 46), e)
				c.draw_rect(Rect2(-4, -22, 8, 40), blanc)
			c.draw_set_transform(Vector2(62, 78))
		"table-rase":
			c.draw_circle(Vector2(0, 3), 27, e, true, -1, true)
			c.draw_rect(Rect2(-6, -34, 12, 10), e)
			c.draw_circle(Vector2(0, 3), 21, blanc, true, -1, true)
			c.draw_line(Vector2(0, 3), Vector2(0, -12), e, 5, true)
			c.draw_line(Vector2(0, 3), Vector2(10, 9), Interface.ROUGE, 5, true)
		"voisins":
			_maison(c, Vector2(0, 8), 1.0, blanc)
			c.draw_string(ui._titre_police, Vector2(12, -14), "Z", HORIZONTAL_ALIGNMENT_LEFT, -1, 26, e)
			c.draw_string(ui._titre_police, Vector2(27, -24), "z", HORIZONTAL_ALIGNMENT_LEFT, -1, 19, e)
		"trois-bombes":
			for p: Vector2 in [Vector2(-17, 10), Vector2(17, 10), Vector2(0, -12)]:
				_bombe(c, p, 15.0)
		"demenageur":
			_maison(c, Vector2(0, -8), 0.85, blanc)
			for s: float in [-1.0, 1.0]:
				c.draw_line(Vector2(s * 12, 30), Vector2(s * 20, 12), e, 9, true)
				c.draw_line(Vector2(s * 12, 30), Vector2(s * 20, 12), Color(0.98, 0.78, 0.6), 4, true)
		_:
			c.draw_colored_polygon(PackedVector2Array([Vector2(34, -34), Vector2(6, 22), Vector2(-20, -4)]), Interface.ROUGE)
			c.draw_colored_polygon(PackedVector2Array([Vector2(24, -24), Vector2(4, 16), Vector2(-14, -2)]), Interface.JAUNE)
			c.draw_circle(Vector2(-8, 10), 17, e, true, -1, true)
			c.draw_circle(Vector2(-8, 10), 12, blanc, true, -1, true)


static func _maison(c: Control, p: Vector2, e: float, coul: Color) -> void:
	c.draw_colored_polygon(PackedVector2Array([p + Vector2(-30, -4) * e, p + Vector2(0, -30) * e, p + Vector2(30, -4) * e]), Interface.ENCRE)
	c.draw_rect(Rect2(p + Vector2(-22, -6) * e, Vector2(44, 32) * e), Interface.ENCRE)
	c.draw_rect(Rect2(p + Vector2(-17, -3) * e, Vector2(34, 24) * e), coul)
	c.draw_colored_polygon(PackedVector2Array([p + Vector2(-19, -8) * e, p + Vector2(0, -24) * e, p + Vector2(19, -8) * e]), Interface.ROUGE)
	c.draw_rect(Rect2(p + Vector2(-5, 6) * e, Vector2(10, 15) * e), Interface.ENCRE)


static func _bombe(c: Control, p: Vector2, r: float, coul := Interface.ENCRE) -> void:
	c.draw_line(p + Vector2(r * 0.4, -r * 0.7), p + Vector2(r * 0.95, -r * 1.35), coul, 4, true)
	c.draw_circle(p + Vector2(r * 0.95, -r * 1.35), r * 0.24, Interface.JAUNE, true, -1, true)
	c.draw_circle(p, r, coul, true, -1, true)
	c.draw_circle(p - Vector2(r * 0.35, r * 0.35), r * 0.22, Color(1, 1, 1, 0.75), true, -1, true)


func part(k: int, vite := false) -> void:
	ui.get_tree().paused = true
	ui._relache()
	ui.defier.emit(k, vite)


# --- Pendant le défi ------------------------------------------------------------

func dessine_stand() -> void:
	var g := ui.monde.guichet
	_bouton_vu = move_toward(_bouton_vu, 1.0 if g and g.proche() and ui._bascule < 0.5 else 0.0, ui._hud.get_process_delta_time() * 4.0)
	if _bouton_vu <= 0.0:
		return
	var r := boite().grow(2.5 * sin(Time.get_ticks_msec() * 0.007))
	ui._hud.draw_style_box(ui._boite_ronde(ui.ENCRE, 26), r)
	ui._hud.draw_style_box(ui._boite_ronde(Color(1.0, 0.62, 0.3), 21), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 15)))
	ui._mot(r.get_center() + Vector2(0, -3), "DÉFIS", 34, ui.CREME, ui._titre_police)


func dessine() -> void:
	var t := terrain()
	var h := ui._hud
	var dt := h.get_process_delta_time()
	var k := t.rang
	var d := t.fiche
	var o := Vector2(h.size.x / 2, 40)
	_choc = maxf(0.0, _choc - dt * 3.0)
	var n := t.note()
	if d.note == Defis.Note.VOISINS:
		var tours := t.debout()
		if n > _reste:
			_choc = 1.0
		_reste = int(n)
		for i in t._norma.size():
			var p := o + Vector2((i - (t._norma.size() - 1) * 0.5) * 34.0, 0)
			var la := not t._norma[i].detruit
			h.draw_rect(Rect2(p - Vector2(12, 19), Vector2(24, 40)), Color(ui.ENCRE, 1.0 if la else 0.35))
			if la:
				h.draw_rect(Rect2(p - Vector2(8, 15), Vector2(16, 32)), Color(0.72, 0.75, 0.84))
			else:
				ui._mot(p, "X", 26, ui.JAUNE, ui._titre_police)
		var m := Defis.medaille_pour(k, n)
		_medaille(h, o + Vector2(-172, 52), 14.0, m)
		ui._mot(o + Vector2(8, 48), "Chez les voisins : %s" % Defis.dit(k, n), 22, ui.CREME.lerp(ui.ROUGE, _choc))
		if tours == 0:
			ui._mot(o + Vector2(0, 80), "Tout est tombé !", 24, ui.JAUNE)
	else:
		var haut: float = d.medailles[2] * 1.12
		_jauge = lerpf(_jauge, clampf(n / haut, 0.0, 1.0), minf(1.0, dt * 9.0))
		var r := Rect2(o.x - 190, o.y - 11, 380, 24)
		var m := Defis.medaille_pour(k, n)
		ui._jauge(r, _jauge, Defis.TEINTES[m] if m else Color(0.98, 0.5, 0.35))
		for i in 3:
			_medaille(h, Vector2(r.position.x + r.size.x * d.medailles[i] / haut, r.get_center().y), 13.0 if m <= i else 16.0, i + 1 if m > i else 0)
			ui._mot(Vector2(r.position.x + r.size.x * d.medailles[i] / haut, r.end.y + 17), "%d k€" % (d.medailles[i] / 1000.0) if d.note == Defis.Note.EUROS else Defis.dit(k, d.medailles[i]), 16, Defis.TEINTES[i + 1])
		ui._mot(o + Vector2(0, 62), Defis.dit(k, n), 40, ui.CREME, ui._titre_police)
	if d.has("temps"):
		var presse: bool = t.reste < 10.0 and t.etape == TerrainDefi.E.JEU
		var s := ceili(t.reste)
		if presse and s != _dit:
			_dit = s
			_choc = 1.0
			Jeu.son("tic", 0.0, 1.0 + 0.04 * (10 - s))
		ui._mot(Vector2(o.x - 292, o.y + 8), "%d:%02d" % [s / 60, s % 60], int(52 + 16 * (_choc if presse else 0.0)), ui.ROUGE.lightened(0.15) if presse else ui.CREME, ui._titre_police)
	var quoi := t.outil()
	if quoi:
		for i in int(d[quoi]):
			_outil(o + Vector2(256 + i * 48, 4), quoi, i < t.restent())


func _outil(p: Vector2, quoi: String, la: bool) -> void:
	var h := ui._hud
	h.draw_circle(p, 22, Color(ui.ENCRE, 1.0 if la else 0.35), true, -1, true)
	if not la:
		return
	h.draw_circle(p, 18, ui.CREME, true, -1, true)
	match quoi:
		"coups":  # Une masse.
			h.draw_line(p + Vector2(-8, 10), p + Vector2(5, -5), Color(0.6, 0.38, 0.22), 5, true)
			h.draw_line(p + Vector2(-2, -11), p + Vector2(11, 2), ui.ENCRE, 10, true)
		"bombes":
			_bombe(h, p + Vector2(-2, 3), 9.0)
		"jets":
			_maison(h, p, 0.5, ui.CREME)
		_:
			h.draw_colored_polygon(PackedVector2Array([p + Vector2(12, -13), p + Vector2(4, 9), p + Vector2(-8, -3)]), ui.ROUGE)
			h.draw_circle(p + Vector2(-3, 4), 7, ui.ENCRE, true, -1, true)


## Toucher l'écran saute le tour de caméra.
func passe(e: InputEvent) -> bool:
	if not en_cours() or terrain().etape != TerrainDefi.E.VISITE or not ui.monde.en_jeu or ui.get_tree().paused:
		return false
	if (e is InputEventScreenTouch and e.pressed) or (e is InputEventKey and e.pressed and not e.echo):
		if terrain().t > 0.3:
			terrain().t = TerrainDefi.VISITE
			ui.monde.camera._film.reste = 0.0
	return true


func _ecris(p: Vector2, t: String, taille: float, coul: Color, a := 1.0) -> void:
	var f := ui._titre_police
	var n := int(taille)
	var l := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, n).x
	var o := p + Vector2(-l / 2, n * 0.35)
	couche.draw_string_outline(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, n, maxi(8, n / 5), Color(ui.ENCRE, a))
	couche.draw_string(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, n, Color(coul, a))


func avance() -> void:
	couche.visible = en_cours() and ui._hud.visible and ui._popup == null
	if couche.visible:
		couche.queue_redraw()


func _dessine_annonce() -> void:
	var t := terrain()
	if t == null or not t.en_jeu:
		return
	var o := couche.size / 2
	match t.etape:
		TerrainDefi.E.VISITE:
			var a := ease(clampf(t.t * 3.0, 0.0, 1.0), 0.3) * clampf((TerrainDefi.VISITE - t.t) * 4.0, 0.0, 1.0)
			var y := couche.size.y - 122.0 * a
			couche.draw_rect(Rect2(0, y, couche.size.x, 130), Color(ui.ENCRE, 0.86))
			couche.draw_rect(Rect2(0, y, couche.size.x, 6), t.fiche.teinte)
			_ecris(Vector2(o.x, y + 42), t.fiche.nom.to_upper(), 56, t.fiche.teinte)
			couche.draw_string(ui._police, Vector2(0, y + 98), t.fiche.regle, HORIZONTAL_ALIGNMENT_CENTER, couche.size.x, 26, ui.CREME)
		TerrainDefi.E.DECOMPTE:
			var u := t.t / TerrainDefi.DECOMPTE * 3.0
			var n := 3 - int(u)
			if n != _dit:
				_dit = n
				Jeu.son("tic", 2.0, 0.8)
			_ecris(o - Vector2(0, 70), str(maxi(n, 1)), lerpf(230.0, 150.0, ease(fposmod(u, 1.0), 0.3)), ui.JAUNE, 1.0 - smoothstep(0.75, 1.0, fposmod(u, 1.0)))
		TerrainDefi.E.JEU:
			if t.t < 0.8:
				_ecris(o - Vector2(0, 70), "CASSE !", lerpf(90.0, 190.0, ease(minf(1.0, t.t * 5.0), 0.3)), ui.ROUGE.lightened(0.1), 1.0 - smoothstep(0.5, 0.8, t.t))
				if _dit != 0:
					_dit = 0
					Jeu.son("cloche", 0.0, 1.3)
					Jeu.vibre(60)
		TerrainDefi.E.ATTENTE:
			var mot := "TERMINÉ !" if t.fiche.has("temps") else "ET MAINTENANT…"
			if t.t < 1.4:
				_ecris(o - Vector2(0, 120), mot, lerpf(60.0, 110.0, ease(minf(1.0, t.t * 5.0), 0.3)), ui.JAUNE, 1.0 - smoothstep(1.1, 1.4, t.t))


# --- La fin ---------------------------------------------------------------------

func _resultat(b: Dictionary) -> void:
	ui._relache()
	ui.get_tree().paused = true
	var k: int = b.rang
	var m: int = b.medaille
	var haut := HBoxContainer.new()
	haut.alignment = BoxContainer.ALIGNMENT_CENTER
	haut.add_theme_constant_override("separation", 30)
	var rond := Control.new()
	rond.custom_minimum_size = Vector2(170, 170)
	rond.pivot_offset = Vector2(85, 95)
	rond.draw.connect(func() -> void: _medaille(rond, Vector2(85, 95), 62.0, m))
	haut.add_child(rond)
	var cote := VBoxContainer.new()
	cote.alignment = BoxContainer.ALIGNMENT_CENTER
	cote.add_theme_constant_override("separation", 2)
	haut.add_child(cote)
	var note := ui._ligne(Defis.dit(k, b.note), 58)
	note.add_theme_font_override("font", ui._titre_police)
	note.custom_minimum_size.x = 420
	cote.add_child(note)
	for t: String in _details(k, b):
		cote.add_child(ui._ligne(t, 21))
	var pied := HBoxContainer.new()
	pied.alignment = BoxContainer.ALIGNMENT_CENTER
	pied.add_theme_constant_override("separation", 14)
	pied.add_child(ui._bouton("Recommencer", ui.JAUNE, part.bind(k, true), 250.0))
	pied.add_child(ui._bouton("Autre défi", Defis.LISTE[k].teinte, choix, 210.0))
	pied.add_child(ui._bouton("Quitter", Color(0.8, 0.77, 0.72), func() -> void: ui.quitter_defi.emit(), 180.0))
	var titre: String = ["PRESQUE !", "BRONZE !", "ARGENT !", "OR MASSIF !"][m]
	if b.rate:
		titre = "TOURS DEBOUT !"
	var suite := "Il restait des tours. Le voisinage dort, mais NORMA aussi." if b.rate else Defis.suite(k, m)
	ui._ouvre_popup(titre, [haut, ui._ligne(suite, 23), pied])
	# La médaille tombe comme un tampon, puis le score monte.
	rond.modulate.a = 0.0
	rond.scale = Vector2.ONE * 3.0
	var tw := rond.create_tween()
	tw.tween_interval(0.35)
	tw.tween_property(rond, "modulate:a", 1.0, 0.08)
	tw.parallel().tween_property(rond, "scale", Vector2.ONE, 0.22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		Jeu.son("boum" if m else "ting", -4.0, 1.2)
		Jeu.vibre(70))
	tw.tween_property(rond, "rotation", 0.09, 0.05)
	tw.tween_property(rond, "rotation", -0.05, 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	if m:
		tw.tween_callback(func() -> void: Jeu.son("niveau", -2.0))
	if b.note > 1.0:
		note.create_tween().tween_method(func(u: float) -> void: note.text = Defis.dit(k, roundf(b.note * u)), 0.0, 1.0, 0.8).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)


func _details(k: int, b: Dictionary) -> Array[String]:
	var l: Array[String] = []
	if b.record:
		l.append("Premier essai enregistré !" if b.ancien < 0.0 else "NOUVEAU RECORD ! Avant : %s" % Defis.dit(k, b.ancien))
	elif b.ancien >= 0.0:
		l.append("Ton record : %s" % Defis.dit(k, b.ancien))
	if Defis.LISTE[k].note == Defis.Note.PRECIS:
		l.append("NORMA : %d %% à terre" % int(b.norma))
		l.append("Les voisins : %d %% à terre" % ceili(b.gens))
	else:
		l.append("%d blocs par terre" % b.blocs)
		if b.chaine > 1:
			l.append("%d explosions" % b.chaine)
	return l
