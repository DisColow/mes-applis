class_name LeconVue
extends RefCounted
## La leçon en cours, à l'écran (voir debut.gd) : une carte en haut avec le geste à faire et où on en est, un anneau autour du
## vrai bouton, et un doigt qui montre le mouvement. Un bouton « Passer » demande avant de sauter tout l'entraînement.

const LARGE := 620.0
const HAUT := 112.0
const VERT := Color(0.5, 0.85, 0.4)
const CYCLE := 1.9  ## Durée d'une démonstration du doigt, en secondes.

var ui: Interface
var _vu := 0.0  ## De 0 (rangée au-dessus de l'écran) à 1.
var _affiche: Array = []  ## La leçon dessinée : elle sort avant que la suivante entre.
var _part := 0.0
var _bravo := 0.0
var _bat := 0.0
var _fait := 0.0
var _t := 0.0


func _init(i: Interface) -> void:
	ui = i


func _debut() -> Debut:
	return ui.monde as Debut


func branche() -> void:
	_vu = 0.0
	_affiche = []


func _carte() -> Rect2:
	return Rect2(ui._hud.size.x / 2 - LARGE / 2, lerpf(-HAUT - 60.0, 14.0, ease(_vu, 0.35)), LARGE, HAUT)


func _bouton() -> Rect2:
	var r := _carte()
	return Rect2(r.end.x - 118, r.end.y - 6, 112, 38)


func touche(p: Vector2) -> bool:
	if _debut() == null or _vu < 0.7 or not _bouton().grow(10).has_point(p):
		return false
	Jeu.son("clic")
	ui._relache()
	ui.get_tree().paused = true
	ui._ouvre_popup("PASSER L'ENTRAÎNEMENT ?", [
		ui._ligne("Odile voulait vérifier que tout marche.\nTu connais déjà tous les gestes ?"),
		ui._bouton("Oui, on y va", Interface.JAUNE, func() -> void:
			ui._reprend()
			_debut().passe_tout(), 420.0),
		ui._bouton("Non, je continue", Color(0.45, 0.75, 0.9), ui._reprend, 420.0)])
	return true


func dessine() -> void:
	var d := _debut()
	if d == null:
		return
	var dt := ui._hud.get_process_delta_time()
	var l := d.lecon()
	_t += dt
	_vu = move_toward(_vu, 1.0 if not l.is_empty() and l == _affiche else 0.0, dt * 3.6)
	if _vu <= 0.0 and l != _affiche:
		_affiche = l
		_part = 0.0
		_fait = 0.0
		_t = 0.0
	if _affiche.is_empty():
		return
	if l == _affiche:
		if d.fait > _fait + (0.4 if _affiche[2] > 1 else 9.0):
			_bat = 1.0
		_fait = d.fait
	_bat = maxf(0.0, _bat - dt * 3.0)
	_part = lerpf(_part, _fait, minf(1.0, dt * 14.0))
	_bravo = move_toward(_bravo, 1.0 if d.bravo > 0.0 and l == _affiche else 0.0, dt * 6.0)
	_dessine_carte(d)
	if _bravo <= 0.0 and _vu > 0.9 and ui._joue():
		_montre(_affiche[3])


func _dessine_carte(d: Debut) -> void:
	var h := ui._hud
	var r := _carte().grow(5.0 * sin(_bat * PI) + 7.0 * sin(_bravo * PI))
	var b := _bouton()
	h.draw_style_box(ui._boite_ronde(ui.ENCRE, 16), b)  # Dessous : il a l'air accroché à la carte.
	h.draw_style_box(ui._boite_ronde(Color(0.8, 0.77, 0.72), 12), Rect2(b.position + Vector2(4, 4), b.size - Vector2(8, 11)))
	var l := ui._police.get_string_size("Passer", HORIZONTAL_ALIGNMENT_LEFT, -1, 20).x
	h.draw_string(ui._police, b.get_center() + Vector2(-l / 2, 7), "Passer", HORIZONTAL_ALIGNMENT_LEFT, -1, 20, ui.ENCRE)
	h.draw_style_box(ui._boite_ronde(ui.ENCRE, 26), r)
	h.draw_style_box(ui._boite_ronde(ui.CREME.lerp(VERT, _bravo), 21), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 15)))
	var x := r.get_center().x
	if _bravo > 0.5:
		var g := int(lerpf(30.0, 62.0, ease((_bravo - 0.5) * 2.0, 0.3)))
		ui._mot(Vector2(x, r.get_center().y - 4), d.mot, g, ui.JAUNE, ui._titre_police)
		return
	ui._mot(Vector2(x, r.position.y + 28), _affiche[0], 38, ui.JAUNE, ui._titre_police)
	var taille := 21
	while taille > 15 and ui._police.get_string_size(_affiche[1], HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x > LARGE - 44.0:
		taille -= 1
	var lt := ui._police.get_string_size(_affiche[1], HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	h.draw_string(ui._police, Vector2(x - lt / 2, r.position.y + 68), _affiche[1], HORIZONTAL_ALIGNMENT_LEFT, -1, taille, ui.ENCRE)
	var n: int = _affiche[2]
	if n == 1:
		ui._jauge(Rect2(x - 130, r.position.y + 82, 260, 10), clampf(_part, 0.0, 1.0), VERT)
		return
	for k in n:
		var p := Vector2(x + (k - (n - 1) * 0.5) * 36.0, r.position.y + 87)
		var plein := clampf(_part - k, 0.0, 1.0)
		h.draw_circle(p, 12, ui.ENCRE, true, -1, true)
		h.draw_circle(p, 8, Color(0.82, 0.78, 0.7), true, -1, true)
		if plein > 0.05:
			h.draw_circle(p, 8 * plein + 3.0 * sin(plein * PI), VERT, true, -1, true)


## L'anneau et le doigt, par-dessus les commandes.
func _montre(quoi: String) -> void:
	var u := fposmod(_t, CYCLE) / CYCLE
	var pose := smoothstep(0.12, 0.2, u) - smoothstep(0.78, 0.86, u)  # Le doigt est sur l'écran.
	match quoi:
		"manche":
			if ui._doigt_manche >= 0:
				return
			var c := Vector2(165, ui._hud.size.y - 150)
			_anneau(c, 98)
			var a := u * TAU
			_doigt(c + Vector2(cos(a), sin(a)) * 46.0, 1.0)
		"vue":
			if ui._doigt_vue >= 0:
				return
			var c := Vector2(ui._hud.size.x * 0.66, ui._hud.size.y * 0.4)
			var x := lerpf(-120.0, 120.0, smoothstep(0.2, 0.78, u))
			for s: float in [-1.0, 1.0]:
				var p := c + Vector2(178.0 * s, 0)
				ui._hud.draw_colored_polygon(PackedVector2Array([p + Vector2(22 * s, 0), p + Vector2(-8 * s, -20), p + Vector2(-8 * s, 20)]), Color(ui.JAUNE, 0.85))
			ui._hud.draw_line(c + Vector2(-120, 0), c + Vector2(x, 0), Color(ui.JAUNE, 0.6 * pose), 10, true)
			_doigt(c + Vector2(x, 0), pose)
		"saut":
			_anneau(ui._pos_saut(), 58)
			_doigt(ui._pos_saut(), pose)
		"casser":
			_anneau(ui._pos_frappe(), 98)
			_doigt(ui._pos_frappe(), pose)
		"charger":
			if ui._doigt_frappe >= 0:
				return
			_anneau(ui._pos_frappe(), 98)
			ui._hud.draw_arc(ui._pos_frappe(), 96, -PI / 2, -PI / 2 + TAU * smoothstep(0.2, 0.74, u) * pose, 40, Color(ui.CREME, 0.9), 9, true)
			_doigt(ui._pos_frappe(), pose)
		"faucher":
			var c := ui._pos_frappe()
			var x := -92.0 * smoothstep(0.24, 0.6, u)
			_anneau(c, 98)
			ui._hud.draw_line(c, c + Vector2(x, 0), Color(ui.JAUNE, 0.8 * pose), 12, true)
			_doigt(c + Vector2(x, 0), pose)
		"piquer":  # D'abord l'un, puis l'autre.
			var en_l_air: bool = not ui.monde.heros._au_sol
			var c := ui._pos_frappe() if en_l_air else ui._pos_saut()
			_anneau(c, 98 if en_l_air else 58)
			_doigt(c, 1.0 if en_l_air else pose)
		"roulade":
			_anneau(ui._pos_roulade(), 54)
			if _debut()._coussin_t > 0.0:  # Seulement quand c'est le moment.
				_doigt(ui._pos_roulade(), 0.5 + 0.5 * sin(_t * 14.0))
		"sprint":
			if ui.monde.heros.turbo:
				return
			_anneau(ui._pos_fonce(), 50)
			_doigt(ui._pos_fonce(), pose)


func _anneau(c: Vector2, r: float) -> void:
	for k in 2:
		var u := fposmod(_t * 0.9 + k * 0.5, 1.0)
		ui._hud.draw_arc(c, r + 26.0 * u, 0, TAU, 48, Color(ui.JAUNE, 0.9 * (1.0 - u)), 7.0 * (1.0 - u) + 1.0, true)


## Un index qui vient d'en bas à droite. Levé, il est plus loin et plus pâle ; posé, l'écran s'enfonce un peu dessous.
func _doigt(p: Vector2, pose: float) -> void:
	var h := ui._hud
	var leve := 1.0 - clampf(pose, 0.0, 1.0)
	p += Vector2(16, 26) * leve
	var e := 1.0 + 0.12 * leve
	var bas := p + Vector2(30, 66) * e
	var peau := Color(1.0, 0.86, 0.7)
	if leve < 0.5:
		h.draw_arc(p, 20.0, 0, TAU, 28, Color(ui.CREME, 0.8), 4, true)
	for c: Array in [[ui.ENCRE, 44.0], [peau, 32.0]]:
		h.draw_line(p + Vector2(4, 9) * e, bas, c[0], c[1] * e, true)
		h.draw_circle(p + Vector2(4, 9) * e, c[1] * 0.5 * e, c[0], true, -1, true)
		h.draw_circle(bas, c[1] * 0.5 * e, c[0], true, -1, true)
	h.draw_circle(p + Vector2(1, 5) * e, 8.5 * e, Color(1.0, 0.95, 0.88), true, -1, true)  # L'ongle.
	h.draw_line(bas + Vector2(-13, -9), bas + Vector2(17, -1), ui.ENCRE, 6, true)  # La manche orange d'Odile.
	h.draw_line(bas + Vector2(-2, 5), bas + Vector2(8, 26), ui.ENCRE, 54 * e, true)
	h.draw_line(bas + Vector2(0, 8), bas + Vector2(7, 22), Color(0.98, 0.62, 0.12), 42 * e, true)
