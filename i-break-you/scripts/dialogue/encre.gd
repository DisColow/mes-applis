class_name Encre
extends RefCounted
## Dessine des formes à l'encre : traits d'épaisseur variable, bords adoucis et ligne qui tremble un peu
## d'un dessin à l'autre, comme un dessin animé fait à la main. Tout part dans un seul maillage.

const NOIR := Color(0.1, 0.06, 0.15)

static var _trame: ImageTexture

var t := Transform2D.IDENTITY  ## Appliquée à chaque point de contrôle.
var echelle := 1.0  ## Taille à l'écran : les bords adoucis gardent un pixel de large.
var tremble := 1.3
var _appels: Array = []  ## [indices, points, couleurs, uv, texture]
var _dessin := 0
var _n := 0
var _p := PackedVector2Array()
var _c := PackedColorArray()


func commence(dessin: int, taille := 1.0) -> void:
	_appels.clear()
	_dessin = dessin
	_n = 0
	echelle = taille
	t = Transform2D.IDENTITY


## Ferme le lot en cours. Rien n'est encore envoyé au rendu : tout ce qui précède peut donc tourner dans un autre fil.
func fini() -> void:
	if _p.is_empty():
		return
	_appels.append([PackedInt32Array(range(_p.size())), _p, _c, PackedVector2Array(), RID()])
	_p = PackedVector2Array()
	_c = PackedColorArray()


## Envoie le dessin, depuis le fil principal et pendant le _draw de l'objet.
func rends(ci: RID) -> void:
	for a: Array in _appels:
		RenderingServer.canvas_item_add_triangle_array(ci, a[0], a[1], a[2], a[3], PackedInt32Array(), PackedFloat32Array(), a[4])


func _bouge(p: Vector2) -> Vector2:
	_n += 1
	var h := (_n * 374761 + _dessin * 668265) * 1274126
	h = (h ^ (h >> 13)) & 0xFFFF
	return t * p + Vector2((h & 0xFF) / 127.5 - 1.0, (h >> 8) / 127.5 - 1.0) * tremble


## Courbe souple qui passe par tous les points.
func lisse(pts: PackedVector2Array, ferme := true, n := 0) -> PackedVector2Array:
	if n == 0:
		n = 9 if echelle > 1.6 else 6  # Plus fin en gros plan et sur les grands écrans.
	var q := PackedVector2Array()
	for p in pts:
		q.append(_bouge(p))
	var r := PackedVector2Array()
	var m := q.size()
	for i in (m if ferme else m - 1):
		var a := q[posmod(i - 1, m) if ferme else maxi(i - 1, 0)]
		var b := q[i]
		var c := q[(i + 1) % m]
		var d := q[(i + 2) % m if ferme else mini(i + 2, m - 1)]
		for k in n:
			r.append(b.cubic_interpolate(c, a, d, float(k) / n))
	if not ferme:
		r.append(q[m - 1])
	return r


func ovale(c: Vector2, r: Vector2, rot := 0.0, n := 9) -> PackedVector2Array:
	var pts := PackedVector2Array()
	for i in n:
		pts.append(c + (Vector2.from_angle(TAU * i / n) * r).rotated(rot))
	return pts


func _triangle(a: Vector2, b: Vector2, c: Vector2, ca: Color, cb: Color, cc: Color) -> void:
	_p.append(a)
	_p.append(b)
	_p.append(c)
	_c.append(ca)
	_c.append(cb)
	_c.append(cc)


## Aplat, avec un dégradé du haut vers le bas si bas est donné. Forme quelconque sans croisement.
func aplat(poly: PackedVector2Array, haut: Color, bas := Color(0, 0, 0, 0)) -> void:
	var idx := Geometry2D.triangulate_polygon(poly) if poly.size() > 2 else PackedInt32Array()
	if bas.a == 0.0:
		bas = haut
	var y0 := INF
	var y1 := -INF
	for p in poly:
		y0 = minf(y0, p.y)
		y1 = maxf(y1, p.y)
	var h := maxf(y1 - y0, 0.01)
	if idx.is_empty():  # Contour croisé par une grimace extrême : éventail depuis le milieu.
		var c := Vector2.ZERO
		for p in poly:
			c += p / poly.size()
		var cc := haut.lerp(bas, clampf((c.y - y0) / h, 0, 1))
		for i in poly.size():
			var a := poly[i]
			var b := poly[(i + 1) % poly.size()]
			_triangle(c, a, b, cc, haut.lerp(bas, (a.y - y0) / h), haut.lerp(bas, (b.y - y0) / h))
		return
	if haut == bas:
		var k := _p.size()
		_p.resize(k + idx.size())
		_c.resize(k + idx.size())
		for i in idx:
			_p[k] = poly[i]
			_c[k] = haut
			k += 1
		return
	for i in idx:
		var p := poly[i]
		_p.append(p)
		_c.append(haut.lerp(bas, (p.y - y0) / h))


## Trait à l'encre. Fermé : plus épais en bas à droite. Ouvert : pointu aux deux bouts.
func contour(poly: PackedVector2Array, large := 7.0, coul := NOIR, ferme := true, pointu := true) -> void:
	var m := poly.size()
	if m < 2:
		return
	var f := 0.8 / echelle
	var clair := Color(coul, 0.0)
	var sens := -1.0 if ferme and Geometry2D.is_polygon_clockwise(poly) else 1.0
	var tours := m if ferme else m - 1
	# Quatre points par section : bord transparent, encre, encre, bord transparent.
	var k := _p.size()
	_p.resize(k + tours * 18)
	_c.resize(k + tours * 18)
	var a0 := Vector2.ZERO
	var a1 := Vector2.ZERO
	var a2 := Vector2.ZERO
	var a3 := Vector2.ZERO
	for i in tours + 1:
		var j := i % m
		var p := poly[j]
		var d := (poly[(j + 1) % m] - poly[j - 1 if j > 0 else m - 1]) if ferme else (poly[mini(j + 1, m - 1)] - poly[maxi(j - 1, 0)])
		var nn := d.normalized().orthogonal()
		var w := large * 0.5
		if ferme:
			w *= 0.85 + 0.35 * (nn.x * 0.6 + nn.y * 0.8) * sens
		elif pointu:
			w *= 0.18 + 0.95 * sqrt(maxf(sin(PI * i / tours), 0.0))
		w = maxf(w, 0.4)
		var large_ := nn * (w + f)
		var plein := nn * maxf(w - f, 0.0)
		var b0 := p - large_
		var b1 := p - plein
		var b2 := p + plein
		var b3 := p + large_
		if i > 0:
			_p[k] = a0; _p[k + 1] = a1; _p[k + 2] = b0
			_p[k + 3] = a1; _p[k + 4] = b1; _p[k + 5] = b0
			_p[k + 6] = a1; _p[k + 7] = a2; _p[k + 8] = b1
			_p[k + 9] = a2; _p[k + 10] = b2; _p[k + 11] = b1
			_p[k + 12] = a2; _p[k + 13] = a3; _p[k + 14] = b2
			_p[k + 15] = a3; _p[k + 16] = b3; _p[k + 17] = b2
			for q in 18:
				_c[k + q] = coul
			_c[k] = clair; _c[k + 2] = clair; _c[k + 5] = clair
			_c[k + 13] = clair; _c[k + 15] = clair; _c[k + 16] = clair
			k += 18
		a0 = b0
		a1 = b1
		a2 = b2
		a3 = b3


## Aplat et contour d'un coup. Renvoie le contour, pour y découper des ombres ou des détails.
func forme(pts: PackedVector2Array, coul: Color, large := 7.0, bas := Color(0, 0, 0, 0)) -> PackedVector2Array:
	var poly := lisse(pts)
	aplat(poly, coul, bas)
	if large > 0.0:
		contour(poly, large)
	return poly


func ligne(pts: PackedVector2Array, large := 5.0, coul := NOIR, pointu := true) -> void:
	contour(lisse(pts, false), large, coul, false, pointu)


## Dessine seulement ce qui tombe à l'intérieur de dans.
func dedans(pts: PackedVector2Array, dans: PackedVector2Array, coul: Color, large := 0.0, bas := Color(0, 0, 0, 0)) -> void:
	for q in Geometry2D.intersect_polygons(lisse(pts), dans):
		if q.size() > 2:
			aplat(q, coul, bas)
			if large > 0.0:
				contour(q, large)


func ligne_dedans(pts: PackedVector2Array, dans: PackedVector2Array, large := 4.0, coul := NOIR) -> void:
	for q in Geometry2D.intersect_polyline_with_polygon(lisse(pts, false), dans):
		contour(q, large, coul, false, false)


## Ombre dure sur le bord opposé à la lumière, avec une trame de points d'imprimerie devant.
func ombre(poly: PackedVector2Array, decale: Vector2, coul: Color, large := 7.0) -> void:
	for k in 2:
		var autre := PackedVector2Array()
		var d := t.basis_xform(decale) * (1.0 if k else 1.9)
		for p in poly:
			autre.append(p - d)
		for q in Geometry2D.clip_polygons(poly, autre):
			if q.size() > 2 and not Geometry2D.is_polygon_clockwise(q):
				if k:
					aplat(q, coul)
				else:
					trame(q, coul)
	if large > 0.0:  # L'ombre a mordu sur le contour : on le repasse.
		contour(poly, large)


func trame(poly: PackedVector2Array, coul: Color, pas := 11.0) -> void:
	var idx := Geometry2D.triangulate_polygon(poly)
	if idx.is_empty():
		return
	fini()
	var uv := PackedVector2Array()
	var cs := PackedColorArray()
	for p in poly:
		uv.append(p / pas)
		cs.append(coul)
	_appels.append([idx, poly, cs, uv, _trame.get_rid()])


## À appeler une fois avant de dessiner : la texture de points se fabrique sur le fil principal.
static func prepare() -> void:
	if _trame == null:
		var im := Image.create_empty(64, 64, true, Image.FORMAT_LA8)
		for y in 64:
			for x in 64:
				var u := Vector2(x + 0.5, y + 0.5) / 64.0
				var d := minf((u - Vector2(0.5, 0.5)).length(), 9.0)
				for coin: Vector2 in [Vector2.ZERO, Vector2.RIGHT, Vector2.DOWN, Vector2.ONE]:
					d = minf(d, (u - coin).length())
				im.set_pixel(x, y, Color(1, 1, 1, clampf((0.27 - d) * 14.0 + 0.5, 0, 1)))
		im.generate_mipmaps()
		_trame = ImageTexture.create_from_image(im)
