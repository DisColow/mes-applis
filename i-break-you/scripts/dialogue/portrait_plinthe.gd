class_name PortraitPlinthe
extends Portrait
## Monsieur Plinthe, directeur régional de NORMA. Un rectangle. Quand il s'énerve, il n'est plus d'équerre.

const COSTUME := Color(0.42, 0.45, 0.53)
const CHEVEUX := Color(0.19, 0.18, 0.26)


func _init() -> void:
	nom = "M. PLINTHE"
	peau = Color(0.83, 0.8, 0.78)
	peau_sombre = Color(0.56, 0.52, 0.6)
	teinte_voix = 0.95


## Rectangle aux coins à peine arrondis, qui gondole avec g.
func _carre(x0: float, y0: float, x1: float, y1: float, g := 0.0) -> PackedVector2Array:
	var r := PackedVector2Array()
	var coins := [Vector2(x0, y0), Vector2(x1, y0), Vector2(x1, y1), Vector2(x0, y1)]
	for i in 4:
		var a: Vector2 = coins[i]
		var b: Vector2 = coins[(i + 1) % 4]
		var d := (b - a).normalized()
		var q := Vector2(d.y, -d.x)
		for u: float in [0.03, 0.06, 0.35, 0.65, 0.94, 0.97]:
			r.append(a.lerp(b, u) + q * sin(u * 9.0 + i * 2.0 + _temps * 6.0) * g * 26.0)
	return r


func _dessine(e: Encre) -> void:
	var f := frisson()
	var p := teinte(peau)
	var ps := teinte(peau_sombre)
	var ep: float = -m.ep * 30.0
	var g: float = clampf(m.tr * 0.9 + m.mou + m.rouge * 0.4, 0, 1.5)
	e.t = Transform2D(0, f * 0.5)
	var corps := e.forme(_carre(-222, 226 + ep, 222, 640, g * 0.4), COSTUME, 9)
	e.ombre(corps, Vector2(24, 12), Color(0.25, 0.26, 0.36, 0.95))
	e.forme(_carre(-52, 140 - m.y * 0.5, 52, 260, 0.0), p.darkened(0.12), 7)
	e.forme([Vector2(-74, 222 + ep), Vector2(74, 222 + ep), Vector2(46, 330 + ep), Vector2(0, 470 + ep), Vector2(-46, 330 + ep)], Color(0.97, 0.97, 0.95), 7)
	for s: float in [-1.0, 1.0]:
		e.forme([Vector2(s * 70, 212 + ep), Vector2(s * 12, 236 + ep), Vector2(s * 44, 292 + ep), Vector2(s * 92, 236 + ep)], Color(0.97, 0.97, 0.95), 6)
		e.forme([Vector2(s * 88, 226 + ep), Vector2(s * 40, 330 + ep), Vector2(s * 8, 480 + ep), Vector2(s * 104, 400 + ep), Vector2(s * 84, 364 + ep), Vector2(s * 128, 344 + ep)], COSTUME.lightened(0.12), 7)
	var vol: float = clampf(m.rouge + m.sort * 0.5, 0, 1.2)  # La cravate s'envole avec la colère.
	var cx := sin(_temps * 12.0) * 24.0 * vol
	e.forme([Vector2(-20, 240 + ep), Vector2(20, 240 + ep), Vector2(12, 276 + ep), Vector2(-12, 276 + ep)], Color(0.86, 0.2, 0.22), 6)
	e.forme([Vector2(-11, 276 + ep), Vector2(11, 276 + ep), Vector2(27 + vol * 60, 380 + ep - vol * 70), Vector2(cx + vol * 116, 450 + ep - vol * 150), Vector2(-27 + vol * 60, 390 + ep - vol * 40)], Color(0.86, 0.2, 0.22), 6)
	e.forme(_carre(116, 300 + ep, 192, 344 + ep), Color(0.98, 0.8, 0.25), 6)
	e.ligne([Vector2(128, 314 + ep), Vector2(180, 314 + ep)], 5, Encre.NOIR, false)
	e.ligne([Vector2(128, 329 + ep), Vector2(164, 329 + ep)], 5, Encre.NOIR, false)
	if m.main > 0.05:
		_tampon(p, f)

	e.t = Transform2D(0, f) * tete(Vector2(0, 170))
	var k: float = ouverture() * 118.0
	fumee(Vector2(-128, -30), -1.0)
	fumee(Vector2(128, -30), 1.0)
	for s: float in [-1.0, 1.0]:
		e.forme(_carre(s * 112 - 18, -52, s * 112 + 18, 24), p, 6)
	var tour := _carre(-112, -178, 112, 172 + k + m.mou * 60, g)
	var visage := e.forme(tour, p, 9)
	e.ombre(visage, Vector2(20, 10), Color(ps, 0.88))
	if m.joues > 0.3:
		for s: float in [-1.0, 1.0]:
			e.dedans(e.ovale(Vector2(s * 78, 44), Vector2(24, 15) * m.joues), visage, Color(1.0, 0.4, 0.45, 0.6))
	if m.detail > 0.5:
		pores([Vector2(-84, 70), Vector2(-70, 92), Vector2(76, 78), Vector2(88, 60), Vector2(-60, 140 + k), Vector2(54, 146 + k), Vector2(-20, 150 + k)], visage)
		hachures(Vector2(-98, 26), Vector2(3, 12), Vector2(26, 5), 7)
		hachures(Vector2(72, 34), Vector2(-2, 12), Vector2(26, -5), 7)
		for i in 3:
			e.ligne([Vector2(-62, -112 - i * 13), Vector2(0, -118 - i * 13), Vector2(62, -110 - i * 13)], 4.5)
	bouche(Vector2(0, 108), 50, 205, 7, 7)
	oeil(Vector2(-47, -38), Vector2(30, 27), -1, p.darkened(0.16), Color(0.6, 0.62, 0.7))
	oeil(Vector2(47, -38), Vector2(30, 27), 1, p.darkened(0.16), Color(0.6, 0.62, 0.7))
	larmes(Vector2(-54, -16), 46, 300 + k)
	larmes(Vector2(54, -16), 46, 300 + k)
	var nez := e.forme(_carre(-17, -28, 17, 46, g * 0.3), p.darkened(0.05), 7)
	e.ombre(nez, Vector2(9, 5), Color(ps, 0.9))
	# Moustache tracée à la règle. Elle se hérisse.
	var q: float = clampf(m.rouge * 1.3 + m.sort, 0, 1.4)
	var mo := PackedVector2Array([Vector2(-58, 52 - q * 34), Vector2(-57, 54 - q * 30)])
	for i in 7:
		mo.append(Vector2(-54 + i * 18, 76 + (q * 22 if i % 2 else 0.0)))
	mo.append_array([Vector2(57, 54 - q * 30), Vector2(58, 52 - q * 34), Vector2(20, 53), Vector2(-20, 53)])
	e.forme(mo, CHEVEUX, 6)
	# Cheveux plaqués, raie au cordeau. Une mèche lâche en cas de crise.
	var ch := e.forme([Vector2(-122, -112), Vector2(-124, -160), Vector2(-122, -204), Vector2(-60, -212), Vector2(60, -212), Vector2(122, -204), Vector2(124, -160), Vector2(122, -112), Vector2(104, -114), Vector2(100, -146), Vector2(0, -150), Vector2(-100, -146), Vector2(-104, -114)], CHEVEUX, 8)
	e.ombre(ch, Vector2(14, 10), Color(0.08, 0.06, 0.16))
	e.ligne([Vector2(-46, -210), Vector2(-46, -152)], 6, Color(0.75, 0.75, 0.86), false)
	e.ligne([Vector2(4, -196), Vector2(60, -196), Vector2(100, -188)], 7, Color(0.62, 0.64, 0.8))
	for i in 3:
		if g > 0.35:
			e.ligne([Vector2(-40 + i * 16, -206), Vector2(-60 + i * 26, -236 - g * 26), Vector2(-40 + i * 44, -252 - g * 40)], 8, CHEVEUX)
	sourcil(Vector2(-18, -84), Vector2(-80, -84), 15, -1, CHEVEUX)
	sourcil(Vector2(18, -84), Vector2(80, -84), 15, 1, CHEVEUX)
	veine(Vector2(74, -132), 27)
	sueur([Vector2(-96, -120), Vector2(100, -90), Vector2(94, 30)])


## Le tampon « REFUSÉ », toujours prêt.
func _tampon(p: Color, f: Vector2) -> void:
	var e := _e
	var y := lerpf(620, 250, clampf(m.main, 0, 1.15))
	e.t = Transform2D(-0.12 + sin(_temps * 10.0) * 0.09, Vector2(-214, y) + f)
	e.forme(_carre(-36, 60, 44, 400), COSTUME, 7)
	e.forme(_carre(-42, 46, 50, 84), Color(0.97, 0.97, 0.95), 6)
	e.forme(_carre(-14, -70, 14, 40), Color(0.6, 0.32, 0.2), 6)
	e.forme(e.ovale(Vector2(0, -78), Vector2(27, 24)), Color(0.72, 0.4, 0.24), 6)
	e.forme(_carre(-74, -150, 74, -100), Color(0.6, 0.32, 0.2), 7)
	e.forme(_carre(-80, -166, 80, -146), Color(0.86, 0.2, 0.22), 6)
	for i in 4:
		e.forme(_carre(-36, -42 + i * 24, 40, -20 + i * 24), p, 6)
