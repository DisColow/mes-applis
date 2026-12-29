class_name LivraisonsVue
extends RefCounted
## L'écran des livraisons fragiles : le bouton du comptoir, le choix, l'équilibre pendant le trajet et le bilan.

const COULEURS := [Color(0.98, 0.83, 0.5), Color(1.0, 0.72, 0.82), Color(0.98, 0.6, 0.35)]
const MEDAILLES := ["", "BRONZE", "ARGENT", "OR"]
const TEINTES := [Color(0.8, 0.77, 0.72), Color(0.86, 0.56, 0.34), Color(0.8, 0.84, 0.92), Color(1.0, 0.8, 0.2)]

var ui: Interface
var _bouton_vu := 0.0
var _hud_vu := 0.0
var _force := 0.0
var _reste := 0
var _choc := 0.0


func _init(i: Interface) -> void:
	ui = i


func _l() -> Livraisons:
	return ui.monde.livraisons


func boite() -> Rect2:
	var y := lerpf(ui._hud.size.y + 50.0, ui._hud.size.y - 250.0, ease(_bouton_vu, 0.35))
	return Rect2(ui._hud.size.x / 2 - 150, y, 300, 72)


func touche(p: Vector2) -> bool:
	if _bouton_vu < 0.7 or not boite().grow(8).has_point(p):
		return false
	Jeu.son("clic")
	ouvre()
	return true


# --- Pendant le trajet ----------------------------------------------------------

func dessine() -> void:
	var l := _l()
	var h := ui._hud
	var dt := h.get_process_delta_time()
	_bouton_vu = move_toward(_bouton_vu, 1.0 if l.proche() else 0.0, dt * 4.0)
	if _bouton_vu > 0.0:
		var r := boite().grow(2.5 * sin(Time.get_ticks_msec() * 0.007))
		h.draw_style_box(ui._boite_ronde(ui.ENCRE, 26), r)
		h.draw_style_box(ui._boite_ronde(COULEURS[0], 21), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 15)))
		ui._mot(r.get_center() + Vector2(0, -3), "LIVRER", 34, ui.CREME, ui._titre_police)
	_hud_vu = move_toward(_hud_vu, 1.0 if l.active >= 0 and not is_instance_valid(ui._banniere) else 0.0, dt * 4.0)  # Après l'annonce, qui occupe la même place.
	if l.active < 0:
		_reste = 0
		return
	if l.reste < _reste:
		_choc = 1.0
	_reste = l.reste
	_choc = maxf(0.0, _choc - dt * 2.5)
	_force = lerpf(_force, l.force(), minf(1.0, dt * 18.0))
	var c: Dictionary = Livraisons.CATALOGUE[l.active]
	var o := Vector2(h.size.x / 2, lerpf(-80.0, 88.0, ease(_hud_vu, 0.35)))
	var danger := clampf((_force - 0.55) / 0.4, 0.0, 1.0)
	var coul := Color(0.45, 0.85, 0.4).lerp(ui.JAUNE, clampf(_force / 0.55, 0.0, 1.0)).lerp(ui.ROUGE, danger)
	# Une icône par morceau ; elles tremblent quand ça penche.
	var n: int = c.unites
	for k in n:
		var p := o + Vector2((k - (n - 1) * 0.5) * 46.0, 0)
		if k < l.reste:
			p += Vector2(sin(Time.get_ticks_msec() * 0.03 + k * 2.0), cos(Time.get_ticks_msec() * 0.037 + k)) * 4.0 * danger
		_icone(p, l.active, k < l.reste, 1.0 + (0.8 * _choc if k == l.reste else 0.0))
	ui._jauge(Rect2(o.x - 130, o.y + 34, 260, 17), clampf(_force, 0.03, 1.0), coul)
	var or_: bool = l.temps <= c.or
	ui._mot(o + Vector2(0, 74), "%.1f s" % l.temps, 32, ui.JAUNE if or_ else (ui.CREME if l.temps <= c.argent else Color(0.95, 0.65, 0.4)), ui._titre_police)
	if l.casses:
		ui._mot(o + Vector2(212, 0), "casse : %d" % l.casses, 22, ui.ROUGE.lightened(0.25))
	if l.frein_demande:
		ui._mot(Vector2(h.size.x / 2, 236 + 5 * sin(Time.get_ticks_msec() * 0.02)), "FREINE !", 62, ui.JAUNE, ui._titre_police)


func _ovale(p: Vector2, rx: float, ry: float, coul: Color) -> void:
	var pts := PackedVector2Array()
	for k in 22:
		var a := k * TAU / 22
		var y := sin(a)
		pts.append(p + Vector2(cos(a) * rx * (1.0 - 0.16 * -y), y * ry))
	ui._hud.draw_colored_polygon(pts, coul)


func _icone(p: Vector2, quoi: int, la: bool, e: float) -> void:
	var encre: Color = ui.ENCRE if la else Color(ui.ENCRE, 0.45)
	match quoi:
		Livraisons.L.OEUFS:
			_ovale(p, 18 * e, 23 * e, encre)
			if la:
				_ovale(p, 13, 18, ui.CREME)
				ui._hud.draw_circle(p + Vector2(-4, -6), 3.5, Color.WHITE, true, -1, true)
		Livraisons.L.GATEAU:
			ui._hud.draw_style_box(ui._boite_ronde(encre, 8), Rect2(p - Vector2(20, 17) * e, Vector2(40, 34) * e))
			if la:
				ui._hud.draw_rect(Rect2(p + Vector2(-15, -2), Vector2(30, 14)), Color(1.0, 0.72, 0.82))
				for x: float in [-10.0, 0.0, 10.0]:
					ui._hud.draw_circle(p + Vector2(x, -5), 6.5, ui.CREME, true, -1, true)
		_:
			ui._hud.draw_circle(p, 21 * e, encre, true, -1, true)
			if la:
				var v := 3.0 * sin(Time.get_ticks_msec() * 0.02 + p.x)
				ui._hud.draw_colored_polygon(PackedVector2Array([p + Vector2(v, -17), p + Vector2(11, 3), p + Vector2(7, 12), p + Vector2(-7, 12), p + Vector2(-11, 3)]), Color(1.0, 0.5, 0.15))
				ui._hud.draw_circle(p + Vector2(0, 6), 5.5, ui.JAUNE, true, -1, true)


## La flèche vise le tracé, un peu devant lui, pour contourner les arbres avec lui.
func fleche() -> bool:
	var l := _l()
	if l.active < 0:
		return false
	var but := l.fin_de(l.active)
	var d := ui.monde.heros.position.distance_to(but)
	if d < 60.0:
		ui._fleche_vers(but + Vector3.UP * 3.0, int(d))
	return true


# --- Fenêtres ------------------------------------------------------------------

func ouvre() -> void:
	if not ui._joue() or not _l().proche():
		return
	if ui.monde.heros.planche.verrouillee:
		ui.monde.message.emit("Les livraisons se font en planche. Il faudra attendre d'en avoir une.")
		return
	ui._relache()
	ui.get_tree().paused = true
	choix()


func choix() -> void:
	var rang := HBoxContainer.new()
	rang.alignment = BoxContainer.ALIGNMENT_CENTER
	rang.add_theme_constant_override("separation", 14)
	for k in Livraisons.CATALOGUE.size():
		rang.add_child(_carte(k))
	var pied := ui._bouton("Une autre fois", Color(0.8, 0.77, 0.72), ui._reprend)
	pied.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	ui._ouvre_popup("LIVRAISONS FRAGILES", [ui._ligne("Tout sur la tête, rien par terre. Gaz, frein et virages en douceur.", 22), rang, pied])


func _carte(k: int) -> PanelContainer:
	var c: Dictionary = Livraisons.CATALOGUE[k]
	var carte := PanelContainer.new()
	carte.custom_minimum_size = Vector2(345, 340)
	var cadre := ui._cadre(COULEURS[k].lerp(ui.CREME, 0.45), 20, 4)
	cadre.set_content_margin_all(12)
	carte.add_theme_stylebox_override("panel", cadre)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 5)
	carte.add_child(v)
	var image := Vitrine.new(_modele(k), 104)
	image.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	v.add_child(image)
	v.add_child(ui._ligne(c.nom, 27))
	for t: String in ["Pour %s, %s" % [c.pour, c.ou], "%s   ·   or en %d s" % [Livraisons.dure(Livraisons.longueur(k)), int(c.or)]]:
		var l := ui._ligne(t, 18)
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		v.add_child(l)
	var m := int(Jeu.records.get(Livraisons.cle(k, "MEDAILLE"), 0.0))
	var record := Control.new()
	record.custom_minimum_size.y = 34
	record.size_flags_vertical = Control.SIZE_EXPAND_FILL
	record.draw.connect(func() -> void:
		var t := "Pas encore livré" if m == 0 else "%s, %d pièces" % [MEDAILLES[m].capitalize(), int(Jeu.records.get(Livraisons.cle(k), 0.0))]
		var large := ui._police.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
		var x := (record.size.x - large) / 2 + 16
		var y := record.size.y / 2
		record.draw_circle(Vector2(x - 20, y), 13, ui.ENCRE, true, -1, true)
		record.draw_circle(Vector2(x - 20, y), 9, TEINTES[m], true, -1, true)
		record.draw_string(ui._police, Vector2(x, y + 7), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, ui.ENCRE))
	v.add_child(record)
	v.add_child(ui._bouton("Livrer", ui.JAUNE, part.bind(k), 300.0))
	return carte


## La cargaison entière en un seul maillage, pour la vitrine.
func _modele(k: int) -> Mesh:
	var l := _l()
	var mesh := ArrayMesh.new()
	var f := Formes.new()
	l._prepare_charge(k)
	for n in l._charge.get_children():
		if n is MeshInstance3D and not n.is_queued_for_deletion():
			for s in (n.mesh as Mesh).get_surface_count():
				f.tableau((n.mesh as Mesh).surface_get_arrays(s), n.transform)
	mesh = f.maillage()
	return mesh


func part(k: int) -> void:
	ui._ferme_popup()
	ui._rideau(func() -> void:
		ui.get_tree().paused = false
		ui._relache()
		_l().demarre(k))


func bilan(b: Dictionary) -> void:
	if ui._popup or ui.get_tree().paused:
		return
	ui._relache()
	ui.get_tree().paused = true
	var k: int = b.livraison
	var c: Dictionary = Livraisons.CATALOGUE[k]
	var pied := HBoxContainer.new()
	pied.alignment = BoxContainer.ALIGNMENT_CENTER
	pied.add_theme_constant_override("separation", 14)
	pied.add_child(ui._bouton("Recommencer", ui.JAUNE, part.bind(k), 270.0))
	pied.add_child(ui._bouton("Autre livraison", COULEURS[1], choix, 270.0))
	pied.add_child(ui._bouton("Continuer", Color(0.4, 0.82, 0.95), ui._reprend, 220.0))
	if b.fin == Livraisons.Fin.RATEE:
		Jeu.son("alarme", -8.0, 0.7)
		var titre: String = ["OMELETTE !", "ENTREMETS !", "TROP TÔT !"][k]
		var mot: String = ["Plus un seul œuf. La poule te regarde.", "Il reste l'assiette. Elle est jolie, l'assiette.", "Le cadeau s'est ouvert tout seul."][k]
		ui._ouvre_popup(titre, [ui._ligne(mot), ui._ligne("Freine avant les virages, et n'accélère pas d'un coup.", 21), pied])
		return
	Jeu.son("niveau", -2.0)
	var grille := GridContainer.new()
	grille.columns = 2
	grille.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	grille.add_theme_constant_override("h_separation", 60)
	var lignes := [["%s : %d sur %d" % [String(c.unite[1]).capitalize(), b.reste, c.unites], "+%d" % (b.reste * int(c.prix))]]
	var vite: int = 12 if b.temps <= c.or else (6 if b.temps <= c.argent else 0)
	lignes.append(["Temps : %.1f s" % b.temps, "+%d" % vite])
	lignes.append(["Rien cassé en route" if b.casses == 0 else "Cassé en route : %d" % b.casses, "0" if b.casses == 0 else "-%d" % (b.casses * Livraisons.AMENDE)])
	lignes.append(["Pourboire" + ("   Record !" if b.record else ""), "%d pièce%s" % [b.pieces, "s" if b.pieces > 1 else ""]])
	for i in lignes.size():
		for j in 2:
			var l := ui._ligne(lignes[i][j], 24 if i < lignes.size() - 1 else 30)
			l.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT if j == 0 else HORIZONTAL_ALIGNMENT_RIGHT
			grille.add_child(l)
	var mieux := "Sans faute. Ibrek ne comprend pas ce qui s'est passé."
	if b.medaille < 3:
		mieux = "Pour l'or : tout intact, rien cassé, en moins de %d s." % int(c.or)
	ui._ouvre_popup("LIVRÉ : %s" % MEDAILLES[b.medaille], [grille, ui._ligne(mieux, 20), pied])
