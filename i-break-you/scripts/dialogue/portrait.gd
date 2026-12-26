class_name Portrait
extends Node2D
## Un personnage de dialogue dessiné par le code. L'origine est le milieu du visage au repos.
## Les mouvements suivent des ressorts à chaque image ; le dessin, lui, est refait 12 fois par seconde, dans un
## autre fil pour ne jamais ralentir le jeu.

const PAS := 1.0 / 12.0
const RAIDEUR := 330.0
const FREIN := 17.0

var nom := ""
var peau := Color.WHITE
var peau_sombre := Color.GRAY
var parle := false
var teinte_voix := 1.0
var regard := 0.0  ## Vers où il regarde au repos : l'autre personnage.
var mine := "repos"
var m := Mines.REPOS.duplicate()  ## Valeurs du dessin en cours, figées pendant qu'il se fait.
var _vals := Mines.REPOS.duplicate()  ## Valeurs des ressorts.
var _but := Mines.REPOS.duplicate()
var _vit := {}
var _e := Encre.new()
var _temps := 0.0
var _prochain := 0.0
var _dessin := 0
var _cligne := 2.0
var _bouche := 0.0
var _rng := RandomNumberGenerator.new()
var _hasard := RandomNumberGenerator.new()  ## Celui du dessin, dans son fil.
var _tache := -1


func _ready() -> void:
	Encre.prepare()
	_rng.randomize()
	_hasard.randomize()
	texture_repeat = TEXTURE_REPEAT_ENABLED  # Pour la trame de points.
	texture_filter = TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	for k: String in _vals:
		_vit[k] = 0.0


func _exit_tree() -> void:
	if _tache >= 0:
		WorkerThreadPool.wait_for_task_completion(_tache)
		_tache = -1


func prends(nouvelle: String, gros := false, sec := false) -> void:
	_but = Mines.complete(nouvelle, gros)
	_vals.detail = _but.detail
	if sec:
		_vals = _but.duplicate()
	mine = nouvelle
	if sec and is_inside_tree():  # Coupe franche : le nouveau visage doit être là dès la première image.
		if _tache >= 0:
			WorkerThreadPool.wait_for_task_completion(_tache)
			_tache = -1
		_prepare_dessin()
		_fais_dessin()
		queue_redraw()


func _process(dt: float) -> void:
	dt = minf(dt, 0.05)
	_temps += dt
	for i in 2:  # Deux petits pas : le ressort reste stable même quand le jeu ralentit.
		var h := dt * 0.5
		for k: String in _vals:
			_vit[k] += ((_but[k] - _vals[k]) * RAIDEUR - _vit[k] * FREIN) * h
			_vals[k] += _vit[k] * h
	_cligne -= dt
	if _cligne < -0.12:
		_cligne = _rng.randf_range(1.6, 4.5)
	_prochain -= dt
	if _tache >= 0:
		if not WorkerThreadPool.is_task_completed(_tache):
			return
		WorkerThreadPool.wait_for_task_completion(_tache)
		_tache = -1
		queue_redraw()
	elif _prochain <= 0.0:
		_prochain = PAS
		_dessin = (_dessin + 1) % 4 if _rng.randf() < 0.75 else (_dessin + 2) % 4
		_bouche = _rng.randf_range(0.15, 1.0) if parle else 0.0
		_prepare_dessin()
		_tache = WorkerThreadPool.add_task(_fais_dessin)


func _prepare_dessin() -> void:
	m = _vals.duplicate()
	_e.commence(_dessin, maxf(get_global_transform_with_canvas().get_scale().x, 0.1))


func _fais_dessin() -> void:
	_dessine(_e)
	_e.fini()


func _draw() -> void:
	if _tache < 0:
		_e.rends(get_canvas_item())


func _dessine(_enc: Encre) -> void:
	pass


# --- Ce que partagent les trois visages ------------------------------------------

func teinte(c: Color) -> Color:
	c = c.lerp(Color(0.95, 0.2, 0.12), clampf(m.rouge, 0, 1) * 0.62)
	c = c.lerp(Color(0.5, 0.72, 0.25), clampf(m.vert, 0, 1) * 0.6)
	return c.lerp(Color(0.86, 0.9, 0.96), clampf(m.pale, 0, 1) * 0.5)


func frisson() -> Vector2:
	return Vector2(_hasard.randf_range(-1, 1), _hasard.randf_range(-1, 1)) * 9.0 * maxf(m.tr, 0.0)


func tete(pivot: Vector2) -> Transform2D:
	var souffle := sin(_temps * 2.4) * 0.008
	return Transform2D(m.pen + sin(_temps * 1.3) * 0.012, Vector2(m.la - souffle, m.ht + souffle), 0.0, pivot + Vector2(0, -m.y)) * Transform2D(0, -pivot)


func ouverture() -> float:
	var o: float = maxf(m.bo, 0.0)
	if not parle:
		return o
	return maxf(o * (0.5 + 0.6 * _bouche), 0.08 + 0.42 * _bouche) if m.serre < 0.5 else o * (0.55 + 0.6 * _bouche)


## Œil entier. cote : -1 à gauche, 1 à droite.
func oeil(c: Vector2, r: Vector2, cote: int, paupiere: Color, iris: Color, lobe := 5.5) -> void:
	var e := _e
	var k: float = maxf(m.og if cote < 0 else m.od, 0.2)
	var s: float = maxf(m.sort, 0.0)
	r *= k * (1.0 + 0.45 * s)
	c += Vector2(cote * 26.0 * (k - 1.0), -30.0 * s - 14.0 * (k - 1.0))
	if s > 0.25:  # L'œil est sorti : on voit son attache derrière.
		e.forme(e.ovale(c + Vector2(-cote * 7, 16) * s, r * 0.98), teinte(peau_sombre), 5.0)
	var blanc := e.lisse(e.ovale(c, r))
	e.aplat(blanc, Color(1, 0.99, 0.95), Color(0.9, 0.9, 0.86).lerp(Color(1.0, 0.78, 0.7), clampf(m.detail * 0.8 + m.cerne * 0.2, 0, 1)))
	if m.detail > 0.5 or s > 0.6 or m.veine > 0.6:
		for i in 7:  # Veines éclatées.
			var a := i * TAU / 7 + cote * 0.4
			var d := Vector2.from_angle(a)
			var q := d.orthogonal() * (4.0 if i % 2 else -4.0)
			e.ligne_dedans([c + d * r * 1.02, c + d * r * 0.84 + q, c + d * r * 0.72 - q, c + d * r * 0.58 + q], blanc, 2.2, Color(0.85, 0.15, 0.15, 0.85))
	# Pupille.
	var rp: float = minf(r.x, r.y) * 0.4 * maxf(m.pup, 0.12)
	var pc := c + Vector2(clampf(m.px + regard * (1.0 - clampf(m.detail, 0, 1)), -1, 1), clampf(m.py, -1, 1)) * (r - Vector2.ONE * rp * 1.15).max(Vector2.ZERO) * 0.85 - Vector2(cote * r.x * 0.16, 0)
	if m.pup > 0.55:
		e.dedans(e.ovale(pc, Vector2.ONE * rp * 1.45), blanc, iris, 3.0)
	if m.etoile > 0.5:
		var et := PackedVector2Array()
		for i in 10:
			et.append(e.t * (pc + Vector2.from_angle(i * PI / 5 - PI / 2 + sin(_temps * 3) * 0.15) * rp * (1.35 if i % 2 == 0 else 0.62)))
		e.aplat(et, Color(1, 0.85, 0.15))
		e.contour(et, 4.0)
	else:
		e.dedans(e.ovale(pc, Vector2.ONE * rp), blanc, Encre.NOIR)
		e.dedans(e.ovale(pc + Vector2(-rp, -rp) * 0.4, Vector2.ONE * rp * 0.34, 0, 6), blanc, Color.WHITE)
	# Paupières.
	var haut: float = clampf(m.pg if cote < 0 else m.pd, 0.0, 1.0)
	if _cligne < 0.0 and s < 0.3 and m.etoile < 0.5:
		haut = 1.0
	var pente: float = m.inc * cote * -r.y * 0.62
	if haut > 0.02:
		_paupiere(blanc, c, r, c.y - r.y + 2.0 * r.y * haut, pente, paupiere, -1)
	if m.bas > 0.02 and haut < 0.98:
		_paupiere(blanc, c, r, c.y + r.y - 2.0 * r.y * clampf(m.bas, 0, 0.6), -pente * 0.4, paupiere, 1)
	e.contour(blanc, lobe)
	if m.cerne > 0.1:
		for i in 3:
			var y := c.y + r.y + 5.0 + i * 8.0
			e.ligne([Vector2(c.x - r.x * (0.8 - i * 0.16), y - 7), Vector2(c.x, y + 5), Vector2(c.x + r.x * (0.8 - i * 0.16), y - 7)], 3.6 * m.cerne, Color(0.35, 0.12, 0.35, 0.75))


func _paupiere(blanc: PackedVector2Array, c: Vector2, r: Vector2, y: float, pente: float, coul: Color, sens: int) -> void:
	var e := _e
	var g := e.t * Vector2(c.x - r.x * 1.3, y - pente * 1.3)
	var d := e.t * Vector2(c.x + r.x * 1.3, y + pente * 1.3)
	var loin := e.t.basis_xform(Vector2(0, sens * r.y * 4.0))
	for q in Geometry2D.intersect_polygons(PackedVector2Array([g, d, d + loin, g + loin]), blanc):
		e.aplat(q, teinte(coul))
	for q in Geometry2D.intersect_polyline_with_polygon(PackedVector2Array([g, d]), blanc):
		e.contour(q, 6.5, Encre.NOIR, false, false)


## Bouche. l : demi-largeur ; h : hauteur quand elle est grande ouverte ; dents : combien en haut, en bas.
func bouche(c: Vector2, l: float, h: float, dents_haut: int, dents_bas: int, levre := Color(0.55, 0.1, 0.16)) -> void:
	var e := _e
	l *= maxf(m.bl, 0.25)
	var o := ouverture()
	var ouvert := o * h
	var courbe: float = -m.bs * l * 0.42
	var haut := PackedVector2Array()
	var bas := PackedVector2Array()
	var n := 10
	for i in n + 1:
		var u := i * 2.0 / n - 1.0
		var x: float = c.x + u * l * (1.0 - 0.08 * absf(u)) + m.bx * 16.0
		var y: float = c.y + courbe * (u * u - 0.35) + sin(u * 7.0 + _temps * 9.0) * 9.0 * m.ond * (1.0 - u * u * 0.5)
		y -= m.bx * u * 17.0
		haut.append(Vector2(x, y - ouvert * 0.16 * (1.0 - u * u)))
		bas.append(Vector2(x, y + ouvert * 0.84 * (1.0 - pow(absf(u), 2.6)) + sin(u * 9.0 - _temps * 8.0) * 6.0 * m.ond * (1.0 - u * u)))
	if ouvert < 9.0:
		e.ligne(haut, 8.5)
	else:
		var tour := haut.duplicate()
		for i in range(n - 1, 0, -1):
			tour.append(bas[i])
		var trou := PackedVector2Array()
		var a := e.lisse(haut, false)
		var b := e.lisse(bas, false)
		b[0] = a[0]
		b[b.size() - 1] = a[a.size() - 1]
		trou.append_array(a)
		for i in range(b.size() - 2, 0, -1):
			trou.append(b[i])
		e.aplat(trou, Color(0.2, 0.02, 0.08), levre)
		var mil := c + Vector2(m.bx * 16.0, 0)
		if m.serre > 0.5:
			_dents_serrees(trou, haut, bas, maxi(dents_haut, 5))
		else:
			if ouvert > 95.0:  # La luette, qui se balance.
				var bal := sin(_temps * 14.0) * 7.0
				e.dedans(e.ovale(mil + Vector2(0, ouvert * 0.1), Vector2(l * 0.5, ouvert * 0.42)), trou, Color(0.36, 0.03, 0.12))
				e.dedans([mil + Vector2(-9, -ouvert * 0.2), mil + Vector2(9, -ouvert * 0.2), mil + Vector2(11 + bal, ouvert * 0.12), mil + Vector2(bal, ouvert * 0.24), mil + Vector2(-11 + bal, ouvert * 0.12)], trou, Color(0.95, 0.4, 0.45), 4.0)
			var ly := mil.y + ouvert * 0.84
			e.dedans(e.ovale(Vector2(mil.x, ly + ouvert * 0.05), Vector2(l * 0.66, ouvert * 0.42)), trou, Color(0.93, 0.36, 0.42), 4.5, Color(0.98, 0.52, 0.55))
			e.ligne_dedans([Vector2(mil.x, ly - ouvert * 0.32), Vector2(mil.x + 3, ly - ouvert * 0.1), Vector2(mil.x, ly)], trou, 3.5, Color(0.6, 0.1, 0.2))
			_rang(trou, haut, dents_haut, minf(ouvert * 0.3, h * 0.17), 1)
			if ouvert > 45.0:
				_rang(trou, bas, dents_bas, minf(ouvert * 0.2, h * 0.12), -1)
		e.contour(trou, 8.0)
	# Plis au coin des lèvres.
	for s: int in [0, n]:
		var p := haut[s]
		var d := -1.0 if s == 0 else 1.0
		e.ligne([p + Vector2(d * 3, -11), p + Vector2(d * 9, -1), p + Vector2(d * 4, 10)], 5.0)
	if m.langue > 0.3 and m.serre < 0.9:  # Langue pendante, sur le côté.
		var p := bas[7]
		var g: float = (24.0 + 46.0 * m.langue) * (1.0 + 0.1 * sin(_temps * 7.0))
		var w := l * 0.23
		var lg := e.forme([p + Vector2(-w, -6), p + Vector2(w, -6), p + Vector2(w * 1.15, g * 0.6), p + Vector2(w * 0.3, g), p + Vector2(-w * 0.8, g * 0.72)], Color(0.95, 0.4, 0.45), 6.0, Color(1.0, 0.56, 0.58))
		e.ombre(lg, Vector2(4, 4), Color(0.8, 0.25, 0.35, 0.8), 6.0)
		e.ligne([p + Vector2(0, 2), p + Vector2(3, g * 0.35), p + Vector2(1, g * 0.65)], 4.0, Color(0.6, 0.1, 0.2))


func _rang(trou: PackedVector2Array, bord: PackedVector2Array, combien: int, h: float, sens: int) -> void:
	for i in combien:
		var a := (i + 0.06) / combien * 0.86 + 0.07
		var b := (i + 0.94) / combien * 0.86 + 0.07
		var pa := _sur(bord, a)
		var pb := _sur(bord, b)
		var hh := h * (1.0 + 0.32 * sin(i * 2.7 + combien))
		_e.dedans([pa + Vector2(0, -8 * sens), pb + Vector2(0, -8 * sens), pb + Vector2(-2, hh * sens), (pa + pb) * 0.5 + Vector2(0, hh * 1.12 * sens), pa + Vector2(2, hh * sens)], trou, Color(1, 0.98, 0.88), 4.0, Color(0.96, 0.86, 0.6))


func _dents_serrees(trou: PackedVector2Array, haut: PackedVector2Array, bas: PackedVector2Array, combien: int) -> void:
	var e := _e
	e.aplat(trou, Color(1, 0.98, 0.88), Color(0.97, 0.88, 0.66))
	var mil := PackedVector2Array()
	for i in haut.size():
		mil.append(haut[i].lerp(bas[i], 0.52) + Vector2(0, 3.0 if i % 2 else -3.0))
	e.ligne_dedans(mil, trou, 4.5)
	for i in range(1, combien):
		var u := float(i) / combien
		e.ligne_dedans([_sur(haut, u), _sur(mil, u) + Vector2(1.5, 0)], trou, 4.0)
		u = (i - 0.45) / combien
		e.ligne_dedans([_sur(mil, u), _sur(bas, u)], trou, 4.0)


func _sur(l: PackedVector2Array, u: float) -> Vector2:
	var x := clampf(u, 0, 1) * (l.size() - 1)
	var i := mini(int(x), l.size() - 2)
	return l[i].lerp(l[i + 1], x - i)


func sourcil(a: Vector2, b: Vector2, epais: float, cote: int, coul: Color) -> void:
	var h: float = m.sg if cote < 0 else m.sd
	var d := Vector2(0, -h)
	var pente: float = m.sa * 24.0
	# a est le bout près du nez, b l'autre bout.
	a += d + Vector2(0, pente)
	b += d - Vector2(0, pente * 0.7)
	var mil := (a + b) * 0.5 + Vector2(0, -10 - absf(h) * 0.12)
	_e.forme([a + Vector2(0, epais * 0.55), a - Vector2(0, epais * 0.55), mil - Vector2(0, epais * 0.62), b, mil + Vector2(0, epais * 0.42)], coul, 5.5)


func larmes(c: Vector2, l: float, bas: float) -> void:
	if m.larmes < 0.2:
		return
	var e := _e
	var w: float = l * 0.42 * clampf(m.larmes, 0, 1.2)
	var o := _temps * 11.0
	var g := PackedVector2Array()
	var d := PackedVector2Array()
	for i in 6:
		var y := lerpf(c.y, bas, i / 5.0)
		g.append(Vector2(c.x - w * (1.0 + i * 0.1) + sin(o + i * 1.7) * 6, y))
		d.append(Vector2(c.x + w * (1.0 + i * 0.1) + sin(o + i * 2.1 + 2) * 6, y))
	d.reverse()
	g.append_array(d)
	e.forme(g, Color(0.45, 0.82, 1.0, 0.93), 6.0, Color(0.75, 0.95, 1.0, 0.93))
	for k in 2:
		var y := lerpf(c.y, bas, fposmod(_temps * 1.7 + k * 0.5, 1.0))
		e.ligne([Vector2(c.x - w * 0.4 + k * w * 0.6, y - 26), Vector2(c.x - w * 0.3 + k * w * 0.6, y + 12)], 7.0, Color.WHITE)


func sueur(points: Array) -> void:
	if m.sueur < 0.3:
		return
	for i in points.size():
		var f := fposmod(_temps * 0.7 + i * 0.37, 1.0)
		var p: Vector2 = points[i] + Vector2(0, f * 70)
		var r := 11.0 * minf(f * 5.0, 1.0) * minf((1.0 - f) * 5.0, 1.0) + 1.0
		_e.forme([p + Vector2(0, -r * 1.9), p + Vector2(r, 0), p + Vector2(0, r), p + Vector2(-r, 0)], Color(0.62, 0.9, 1.0), 4.0, Color(0.9, 1, 1))


func veine(c: Vector2, r: float) -> void:
	if m.veine < 0.4:
		return
	var b := r * (1.0 + 0.18 * sin(_temps * 13.0))
	for i in 4:
		var d := Vector2.from_angle(i * PI / 2 + 0.35)
		var q := d.orthogonal()
		_e.ligne([c + d * b + q * b * 0.3, c + d * b * 0.42 + q * b * 0.36, c + d * b * 0.36 + q * b * 0.44, c + d * b * 0.3 + q * b], 7.0, Color(0.75, 0.04, 0.1))


func fumee(c: Vector2, sens: float) -> void:
	if m.fumee < 0.2:
		return
	for i in 3:
		var f := fposmod(_temps * 1.4 + i / 3.0, 1.0)
		var p := c + Vector2(sens * f * 95, -f * 46)
		var r: float = (9.0 + 30.0 * f) * m.fumee * minf((1.0 - f) * 4.0, 1.0) + 0.5
		_e.forme([p + Vector2(-r, 2), p + Vector2(-r * 0.6, -r * 0.8), p + Vector2(r * 0.2, -r), p + Vector2(r, -r * 0.3), p + Vector2(r * 0.8, r * 0.6), p + Vector2(-r * 0.3, r * 0.8)], Color(1, 1, 1), 5.0 * (1.0 - f) + 1.0)


func pores(points: Array, poly: PackedVector2Array) -> void:
	for p: Vector2 in points:
		_e.dedans(_e.ovale(p, Vector2(4.2, 3.0), 0.3, 6), poly, Color(0.35, 0.08, 0.1, 0.55))


func hachures(c: Vector2, pas: Vector2, long: Vector2, n: int, coul := Encre.NOIR, large := 3.6) -> void:
	for i in n:
		var p := c + pas * i
		var k := 1.0 - 0.09 * absf(i - n * 0.5)
		_e.ligne([p, p + long * 0.5 * k + pas * 0.12, p + long * k], large, coul)
