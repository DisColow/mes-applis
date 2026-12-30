class_name PoursuiteVue
extends RefCounted
## L'écran de la course-poursuite : l'annonce, où en est la bête, ses mâchoires qui se referment, puis le bilan.
## Le parcours est dans poursuite.gd, le déroulement dans terrain_poursuite.gd.

const VIOLET := Color(0.6, 0.6, 0.92)
const MOU := ["botte", "cloture", "caisse", "lampadaire", "bureau", "photocopieuse"]  ## Se traverse sans dommage.

var ui: Interface
var couche := Control.new()
var _depuis := 9.0  ## Temps depuis le début du tronçon, pour son bandeau.
var _k := 0
var _bat := 0.0
var _pieces := 0
var _saut := 0.0
var _turbo := 0.0


func _init(i: Interface) -> void:
	ui = i
	couche.set_anchors_preset(Control.PRESET_FULL_RECT)
	couche.mouse_filter = Control.MOUSE_FILTER_IGNORE
	couche.draw.connect(_dessine_dessus)


func terrain() -> TerrainPoursuite:
	return ui.monde as TerrainPoursuite


func en_cours() -> bool:
	return ui.monde is TerrainPoursuite


## Sur la planche : ses commandes à elle, et rien d'autre.
func en_fuite() -> bool:
	return en_cours() and terrain().etape in [TerrainPoursuite.E.FUITE, TerrainPoursuite.E.CROQUE]


## À la fin, il redescend : les commandes ordinaires reviennent. Pendant les films, aucune.
func a_pied() -> bool:
	return en_cours() and terrain().etape == TerrainPoursuite.E.DUEL


func branche(m: Monde) -> void:
	_depuis = 9.0
	_pieces = 0
	if m is TerrainPoursuite:
		m.termine.connect(_resultat)
		m.nouveau_troncon.connect(func(k: int) -> void:
			_k = k
			_depuis = 0.0
			Jeu.son("cloche", -4.0, 1.2))


func part(vite := false) -> void:
	ui.get_tree().paused = true
	ui._relache()
	ui.fuir.emit(vite)


# --- Les doigts -----------------------------------------------------------------

func _pos_turbo() -> Vector2:
	return ui._pos_pouce() + Vector2(-188, 26)


## Rend vrai si ce doigt est à elle.
func touche(doigt: int, p: Vector2) -> bool:
	if not en_fuite():
		return false
	var pl := ui.monde.heros.planche
	if p.distance_to(ui._pos_pouce()) < 100.0:
		ui._doigt_saut = doigt
		pl.veut_bondir = true
	elif p.distance_to(_pos_turbo()) < 78.0:
		ui._doigt_turbo = doigt
		pl.veut_turbo = true
	elif p.x < ui._hud.size.x * 0.5 and p.y > 110.0:  # Toute la moitié gauche : on ne regarde pas ses pouces quand on fuit.
		ui._doigts_vire[doigt] = ui._cote_vire(p)
		Jeu.vibre(8)
	return true


## Toucher l'écran saute le film.
func passe(e: InputEvent) -> bool:
	if not en_cours() or terrain().etape != TerrainPoursuite.E.FILM or not ui.monde.en_jeu or ui.get_tree().paused:
		return false
	if ((e is InputEventScreenTouch and e.pressed) or (e is InputEventKey and e.pressed and not e.echo)) and terrain().t > 0.3:
		terrain().passe_film()
	return true


func pause() -> void:
	ui._ouvre_popup("PAUSE", [
		ui._ligne("La bête attend poliment. Elle ne le refera pas.", 22),
		ui._bouton("Reprendre", ui.JAUNE, ui._reprend),
		ui._bouton("Recommencer", Color(1.0, 0.68, 0.4), part.bind(true)),
		ui._bouton("Réglages", Color(0.45, 0.75, 0.9), ui._reglages),
		ui._bouton("Quitter la poursuite", ui.ROUGE, func() -> void: ui.quitter_defi.emit())])


# --- Pendant la course ------------------------------------------------------------

func dessine() -> void:
	var t := terrain()
	var h := ui._hud
	var dt := h.get_process_delta_time()
	_depuis += dt
	_bat = maxf(0.0, _bat - dt * 5.0)
	if t.ramassees > _pieces:
		_bat = 1.0
	_pieces = t.ramassees
	if not en_fuite():
		return
	# Pièces et coups de dents, en haut à gauche.
	h.draw_circle(Vector2(52, 50), 22 + 4 * _bat, ui.ENCRE, true, -1, true)
	h.draw_circle(Vector2(52, 50), 17 + 4 * _bat, ui.JAUNE, true, -1, true)
	h.draw_circle(Vector2(52, 50), 10 + 3 * _bat, Color(1.0, 0.66, 0.15), true, -1, true)
	ui._mot(Vector2(112, 50), str(t.ramassees), 40, ui.CREME, ui._titre_police)
	ui._mot(Vector2(98, 94), "Croqué : %d" % t.croques, 22, ui.CREME if t.croques == 0 else Color(1.0, 0.62, 0.5))
	_piste(t)


## La course vue d'avion : lui, elle, et ce qui reste.
func _piste(t: TerrainPoursuite) -> void:
	var h := ui._hud
	var l := 480.0
	var o := Vector2(h.size.x / 2 - l / 2, 44)
	var ou := func(s: float) -> float: return o.x + l * clampf(s / Poursuite.RAVIN[1], 0.0, 1.0)
	h.draw_style_box(ui._boite_ronde(ui.ENCRE, 11), Rect2(o - Vector2(6, 11), Vector2(l + 12, 22)))
	for k in Poursuite.TRONCONS.size():
		var a: float = ou.call(Poursuite.TRONCONS[k].s)
		var b: float = ou.call(Poursuite.TRONCONS[k + 1].s if k + 1 < Poursuite.TRONCONS.size() else Poursuite.RAVIN[1])
		var c: Color = Color(Poursuite.TRONCONS[k].herbe, 1.0)
		h.draw_rect(Rect2(a + 1.5, o.y - 6, b - a - 3, 12), c if t.troncon >= k else c.darkened(0.55))
	var lui: float = ou.call(-t.heros.position.z)
	var elle: float = minf(ou.call(t.s_bete), lui - 24.0)
	var pres := clampf(1.0 - t.ecart_bete() / 30.0, 0.0, 1.0)
	var p := Vector2(elle, o.y + 2.0 * sin(Time.get_ticks_msec() * 0.02))
	var r := 17.0 + 4.0 * pres
	h.draw_circle(p, r + 4, ui.ENCRE, true, -1, true)
	h.draw_circle(p, r, VIOLET.lerp(ui.ROUGE, pres * (0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.015))), true, -1, true)
	var g := 3.0 + 4.0 * absf(sin(Time.get_ticks_msec() * 0.008))  # Une petite gueule qui mâche.
	h.draw_rect(Rect2(p + Vector2(-9, 2 - g * 0.5), Vector2(20, g + 4)), ui.ENCRE)
	for k in 3:
		h.draw_rect(Rect2(p + Vector2(-8 + 7 * k, 2 - g * 0.5), Vector2(4, 4)), ui.CREME)
	for x: float in [-6.0, 6.0]:
		h.draw_circle(p + Vector2(x, -8), 3.4, ui.CREME, true, -1, true)
		h.draw_circle(p + Vector2(x + 1, -8), 1.6, ui.ENCRE, true, -1, true)
	h.draw_circle(Vector2(lui, o.y), 15, ui.ENCRE, true, -1, true)
	h.draw_circle(Vector2(lui, o.y), 11, ui.JAUNE, true, -1, true)
	if t.etape == TerrainPoursuite.E.FUITE:
		ui._mot(Vector2(h.size.x / 2, 84), "%d m" % maxi(1, int(t.ecart_bete())), int(28 + 10 * pres), ui.CREME.lerp(Color(1.0, 0.45, 0.35), pres), ui._titre_police)


func dessine_commandes() -> void:
	var h := ui._hud
	var pl := ui.monde.heros.planche
	var dt := h.get_process_delta_time()
	_saut = move_toward(_saut, 1.0 if pl.veut_bondir else 0.0, dt * 9.0)
	_turbo = move_toward(_turbo, 1.0 if pl.veut_turbo else 0.0, dt * 9.0)
	var pp := ui._pos_pause()
	ui._disque(pp, 28, ui.CREME, 0.9)
	for x: float in [-7.0, 7.0]:
		h.draw_rect(Rect2(pp + Vector2(x - 4, -11), Vector2(8, 22)), ui.ENCRE)
	for k in 2:
		var x := k * 2.0 - 1.0
		var o := ui._pos_vire(k)
		var v: float = ui._virages[k]
		ui._disque(o, 76.0 - 7.0 * v, Color(0.35, 0.68, 0.88).lightened(0.25 * v), 0.93)
		var t := 34.0 + 5.0 * v
		o.x += x * 5.0 * v
		h.draw_colored_polygon(PackedVector2Array([o + Vector2(x * t, 0), o + Vector2(-x * t * 0.62, -t), o + Vector2(-x * t * 0.62, t)]), ui.CREME)
	ui._disque(ui._pos_pouce(), 86.0 - 8.0 * _saut, Color(0.35, 0.68, 0.88).lightened(0.2 * _saut), 0.93)
	ui._mot(ui._pos_pouce(), "SAUT", 46, ui.CREME, ui._titre_police)
	var tu := _pos_turbo()
	var plein := pl.turbo > 0.12
	ui._disque(tu, 60.0 - 6.0 * _turbo, Color(1.0, 0.6, 0.2) if plein else Color(0.45, 0.32, 0.28), 0.93)
	h.draw_arc(tu, 68, -PI / 2, -PI / 2 + TAU * ui._turbo_vu, 48, Color(1.0, 0.85, 0.35), 8, true)
	ui._mot(tu, "TURBO", 30, ui.CREME, ui._titre_police)
	var v := Vector2(ui.monde.heros.velocity.x, ui.monde.heros.velocity.z).length()
	if v > 24.0 and terrain().vue().retournee < 0.3:
		ui._traits_vitesse(v)


func avance() -> void:
	couche.visible = en_cours() and ui._hud.visible and ui._popup == null
	if couche.visible:
		couche.queue_redraw()


func _ecris(p: Vector2, t: String, taille: float, coul: Color, a := 1.0) -> void:
	var f := ui._titre_police
	var n := int(taille)
	var l := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, n).x
	var o := p + Vector2(-l / 2, n * 0.35)
	couche.draw_string_outline(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, n, maxi(8, n / 5), Color(ui.ENCRE, a))
	couche.draw_string(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, n, Color(coul, a))


func _dessine_dessus() -> void:
	var t := terrain()
	if t == null or not t.en_jeu:
		return
	var o := couche.size / 2
	match t.etape:
		TerrainPoursuite.E.FILM:
			_bandes(1.0)
			if t.t > 0.75 and t.t < TerrainPoursuite.FILM[0]:
				var u := (t.t - 0.75) / 0.18
				_ecris(Vector2(o.x, couche.size.y - 168), "L'HIPPOPOTANORME", lerpf(210.0, 112.0, ease(minf(u, 1.0), 0.4)), VIOLET.lightened(0.3), minf(u, 1.0))
				if u > 2.0:
					_ecris(Vector2(o.x, couche.size.y - 96), "Broyeur de paysages. Modèle affamé.", 34, ui.CREME, minf(1.0, (u - 2.0) * 0.6))
			elif t.t > TerrainPoursuite.FILM[0] + 1.05:
				var u := (t.t - TerrainPoursuite.FILM[0] - 1.05) / 0.16
				_ecris(Vector2(o.x, couche.size.y - 150), "COURS !", lerpf(260.0, 150.0, ease(minf(u, 1.0), 0.4)), ui.JAUNE, minf(u, 1.0))
		TerrainPoursuite.E.FUITE:
			_danger(t)
			_obstacles(t)
			if t.troncon == 0 and t.croques == 0 and t.t < 3.6 and -t.heros.position.z < 140.0:
				_bandeau("SUIS LES PIÈCES !", "Elles montrent le bon chemin, et rechargent le turbo.", t.t, 3.6)
			elif _depuis < 2.6:
				_bandeau(Poursuite.TRONCONS[_k].nom, Poursuite.TRONCONS[_k].dit, _depuis, 2.6)
		TerrainPoursuite.E.CROQUE:
			_machoires(t.t)
		TerrainPoursuite.E.SAUT:
			_bandes(minf(1.0, t.t * 4.0))
			if t.t > 0.95 and t.t < 2.3:
				_ecris(Vector2(o.x, couche.size.y - 150), "ELLE SAIT SAUTER ?!", lerpf(170.0, 104.0, ease(minf((t.t - 0.95) * 6.0, 1.0), 0.4)), ui.JAUNE)
		TerrainPoursuite.E.DUEL:
			if t.t < 6.0 or fmod(t.t, 8.0) < 4.0:
				var mots: Array = [["ELLE EST COINCÉE !", "Va lui casser les dents."], ["TA MASSE EST REVENUE !", "Remercie-la comme il faut."], ["ENCORE UN !", "Elle ne tient plus que par le menton."]][mini(t.coups, 2)]
				_bandeau(mots[0], mots[1], t.t, 99.0)
		TerrainPoursuite.E.CHUTE:
			_bandes(minf(1.0, t.t * 4.0))


func _bandeau(titre: String, sous: String, t: float, duree: float) -> void:
	var a := minf(1.0, t * 6.0) * clampf((duree - t) * 4.0, 0.0, 1.0)
	var p := Vector2(couche.size.x / 2, 158 if en_fuite() else 84)
	_ecris(p, titre, lerpf(110.0, 72.0, ease(minf(1.0, t * 5.0), 0.35)), ui.JAUNE, a)
	_ecris(p + Vector2(0, 54), sous, 30, ui.CREME, a)


func _bandes(a: float) -> void:
	couche.draw_rect(Rect2(0, 0, couche.size.x, 58 * a), ui.ENCRE)
	couche.draw_rect(Rect2(0, couche.size.y - 58 * a, couche.size.x, 60), ui.ENCRE)


## Les bords rougissent quand elle est sur ses talons.
func _danger(t: TerrainPoursuite) -> void:
	var a := clampf(1.0 - (t.ecart_bete() - 3.0) / 13.0, 0.0, 1.0) * (0.75 + 0.25 * sin(Time.get_ticks_msec() * 0.014))
	if a < 0.02:
		return
	var l := couche.size
	var e := 70.0 + 70.0 * a
	var vif := Color(0.95, 0.15, 0.1, 0.6 * a)
	var dehors := [Vector2.ZERO, Vector2(l.x, 0), l, Vector2(0, l.y)]
	var dedans := [Vector2(e, e), Vector2(l.x - e, e), l - Vector2(e, e), Vector2(e, l.y - e)]
	for k in 4:
		var j := (k + 1) % 4
		couche.draw_polygon(PackedVector2Array([dehors[k], dehors[j], dedans[j], dedans[k]]), PackedColorArray([vif, vif, Color(vif, 0), Color(vif, 0)]))


## Face à la bête, ce qui arrive est dans notre dos : un panneau, en bas, dit de quel côté.
func _obstacles(t: TerrainPoursuite) -> void:
	var cam := t.vue()
	if cam.retournee < 0.75:
		return
	var s := -t.heros.position.z
	for k in range(t._suivant, t.poses.size()):
		var e: Dictionary = t.poses[k]
		if e.s > s + 52.0:
			break
		if e.s < s + 11.0 or absf(e.d) > 8.6 or e.abime or e.genre != "objet" or e.quoi in MOU:
			continue
		var pres: float = 1.0 - (e.s - s - 11.0) / 41.0
		var x := cam.unproject_position(Poursuite.point(s + 7.0, e.d)).x
		var r := lerpf(24.0, 52.0, pres)
		var p := Vector2(clampf(x, 370.0, couche.size.x - 440.0), couche.size.y - 40.0 - r)
		var f := ui.ROUGE if pres > 0.6 and fmod(Time.get_ticks_msec() * 0.008, 2.0) < 1.0 else ui.JAUNE
		for q: Array in [[r + 8.0, ui.ENCRE], [r, f]]:
			var g: float = q[0]
			couche.draw_colored_polygon(PackedVector2Array([p + Vector2(-g, -g * 0.8), p + Vector2(g, -g * 0.8), p + Vector2(0, g)]), q[1])  # La pointe vers nous : ça vient d'ici.
		couche.draw_string(ui._titre_police, p + Vector2(-r * 0.16, r * 0.2), "!", HORIZONTAL_ALIGNMENT_LEFT, -1, int(r * 1.15), ui.ENCRE)


## Deux rangées de dents se referment sur l'écran, puis se rouvrent.
func _machoires(t: float) -> void:
	var a := ease(clampf(t / 0.2, 0.0, 1.0), 2.0) if t < 0.72 else 1.0 - ease(clampf((t - 0.72) / 0.45, 0.0, 1.0), 2.0)
	var l := couche.size
	var m := l.y * 0.5
	var n := 9
	var w := l.x / n
	for haut in 2:
		var bord := lerpf(-90.0, m, a)  # Où en est la gencive.
		var y := func(v: float) -> float: return v if haut == 0 else l.y - v
		var x0 := -w * 0.5 if haut else 0.0
		for k in n + 1:
			var x := x0 + k * w
			for q: Array in [[0.0, ui.ENCRE], [7.0, Hippopotanorme.IVOIRE]]:
				var g: float = q[0]
				couche.draw_colored_polygon(PackedVector2Array([Vector2(x + g, y.call(bord - 60.0)), Vector2(x + w - g, y.call(bord - 60.0)),
					Vector2(x + w - g - 8.0, y.call(bord + 34.0 - g)), Vector2(x + w * 0.5, y.call(bord + 58.0 - g * 1.5)), Vector2(x + g + 8.0, y.call(bord + 34.0 - g))]), q[1])
		var h := maxf(0.0, bord - 44.0)
		couche.draw_rect(Rect2(0, 0.0 if haut == 0 else l.y - h, l.x, h), Hippopotanorme.PEAU)
		couche.draw_rect(Rect2(0, h - 26.0 if haut == 0 else l.y - h, l.x, 26.0), Color(0.86, 0.3, 0.42))
	if t > 0.2 and a > 0.0:
		_ecris(l / 2, "CROQUÉ !", lerpf(230.0, 140.0, ease(minf(1.0, (t - 0.2) * 7.0), 0.4)), ui.JAUNE, a)


# --- La fin ---------------------------------------------------------------------

static func dit_temps(s: float) -> String:
	return "%d:%04.1f" % [int(s) / 60, fmod(s, 60.0)]


func _resultat(b: Dictionary) -> void:
	ui._relache()
	ui.get_tree().paused = true
	var m: int = b.medaille
	var haut := HBoxContainer.new()
	haut.alignment = BoxContainer.ALIGNMENT_CENTER
	haut.add_theme_constant_override("separation", 34)
	var rond := Control.new()
	rond.custom_minimum_size = Vector2(170, 170)
	rond.pivot_offset = Vector2(85, 95)
	rond.draw.connect(func() -> void: DefisVue._medaille(rond, Vector2(85, 95), 62.0, m))
	haut.add_child(rond)
	var cote := VBoxContainer.new()
	cote.alignment = BoxContainer.ALIGNMENT_CENTER
	cote.add_theme_constant_override("separation", 4)
	haut.add_child(cote)
	var note := ui._ligne("Jamais croqué !" if b.croques == 0 else ("Croqué une fois" if b.croques == 1 else "Croqué %d fois" % b.croques), 50)
	note.add_theme_font_override("font", ui._titre_police)
	note.custom_minimum_size.x = 420
	cote.add_child(note)
	for x: Array in [["TEMPS", "Temps : %s" % dit_temps(b.temps), "avant : %s"], ["PIECES", "Pièces : %d sur %d" % [b.pieces, b.sur], "avant : %d"]]:
		var avant: float = b.ancien[x[0]]
		var suite := ""
		if avant >= 0.0:
			var dit: Variant = dit_temps(avant) if x[0] == "TEMPS" else int(avant)
			suite = "  (record ! %s)" % (x[2] % dit) if x[0] in b.records else "  (record : %s)" % dit
		cote.add_child(ui._ligne(x[1] + suite, 24))
	var pied := HBoxContainer.new()
	pied.alignment = BoxContainer.ALIGNMENT_CENTER
	pied.add_theme_constant_override("separation", 14)
	pied.add_child(ui._bouton("Recommencer", ui.JAUNE, part.bind(true), 260.0))
	pied.add_child(ui._bouton("Quitter", Color(0.8, 0.77, 0.72), func() -> void: ui.quitter_defi.emit(), 200.0))
	ui._ouvre_popup(["", "ARRIVÉ EN MIETTES !", "PRESQUE ENTIER !", "INDIGESTE !"][m], [haut, ui._ligne(Poursuite.suite(b.croques), 23), pied])
	rond.modulate.a = 0.0
	rond.scale = Vector2.ONE * 3.0
	var tw := rond.create_tween()
	tw.tween_interval(0.35)
	tw.tween_property(rond, "modulate:a", 1.0, 0.08)
	tw.parallel().tween_property(rond, "scale", Vector2.ONE, 0.22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		Jeu.son("boum", -4.0, 1.2)
		Jeu.vibre(70))
	tw.tween_property(rond, "rotation", 0.09, 0.05)
	tw.tween_property(rond, "rotation", -0.05, 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	tw.tween_callback(func() -> void: Jeu.son("niveau", -2.0))
