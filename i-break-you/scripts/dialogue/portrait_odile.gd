class_name PortraitOdile
extends Portrait
## Odile, la voix dans l'oreillette : tout en longueur, de grosses lunettes, plus un nerf intact.

const CHEVEUX := Color(0.08, 0.56, 0.56)
const PULL := Color(0.98, 0.62, 0.12)
const MONTURE := Color(0.93, 0.2, 0.36)


func _init() -> void:
	nom = "ODILE"
	peau = Color(0.73, 0.46, 0.33)
	peau_sombre = Color(0.48, 0.24, 0.28)
	teinte_voix = 1.45


func _dessine(e: Encre) -> void:
	var f := frisson()
	var p := teinte(peau)
	var ps := teinte(peau_sombre)
	var ep: float = -m.ep * 34.0
	e.t = Transform2D(0, f) * tete(Vector2(0, 150))
	_masse(e)
	# Cou de girafe, puis épaules étroites.
	e.t = Transform2D(0, f * 0.5)
	var cou := e.forme([Vector2(-27, 110 - m.y), Vector2(27, 110 - m.y), Vector2(31, 220), Vector2(46, 330 + ep), Vector2(-46, 330 + ep), Vector2(-31, 220)], p, 7)
	e.ombre(cou, Vector2(14, 0), Color(ps, 0.95))
	e.ligne([Vector2(-10, 216), Vector2(2, 240), Vector2(-6, 262)], 4.5)
	var pull := e.forme([Vector2(-170, 600), Vector2(-178, 440 + ep), Vector2(-140, 348 + ep), Vector2(-58, 304 + ep), Vector2(58, 304 + ep), Vector2(140, 348 + ep), Vector2(178, 440 + ep), Vector2(170, 600)], PULL, 9)
	e.ombre(pull, Vector2(22, 10), Color(0.8, 0.32, 0.1, 0.9))
	var col := e.forme([Vector2(-60, 300 + ep), Vector2(0, 288 + ep), Vector2(60, 300 + ep), Vector2(68, 334 + ep), Vector2(0, 352 + ep), Vector2(-68, 334 + ep)], PULL.lightened(0.18), 7)
	for i in 6:
		e.ligne_dedans([Vector2(-50 + i * 20, 296 + ep), Vector2(-54 + i * 22, 344 + ep)], col, 4, Color(0.75, 0.3, 0.08))
	if m.main > 0.05:
		_tasse(p, f)

	# Tête.
	e.t = Transform2D(0, f) * tete(Vector2(0, 150))
	var k: float = ouverture() * 96.0
	var mou: float = clampf(m.mou, 0, 1)
	fumee(Vector2(-104, -20), -1.0)
	fumee(Vector2(104, -20), 1.0)
	for s: float in [-1.0, 1.0]:
		e.forme([Vector2(s * 84, -30), Vector2(s * 112, -46), Vector2(s * 120, -8), Vector2(s * 104, 24), Vector2(s * 84, 20)], p, 6)
	var visage := e.forme([Vector2(-78, -128), Vector2(0, -150), Vector2(78, -128), Vector2(98, -60), Vector2(92, 14), Vector2(76, 76 + k * 0.35 + mou * 30), Vector2(46, 140 + k * 0.92 + mou * 70), Vector2(0, 160 + k + mou * 24), Vector2(-46, 140 + k * 0.92 + mou * 40), Vector2(-76, 76 + k * 0.35 + mou * 50), Vector2(-92, 14), Vector2(-98, -60)], p, 8)
	e.ombre(visage, Vector2(18, 8), Color(ps, 0.88))
	if m.joues > 0.3:
		for s: float in [-1.0, 1.0]:
			e.dedans(e.ovale(Vector2(s * 58, 58), Vector2(22, 14) * m.joues), visage, Color(1.0, 0.3, 0.35, 0.6))
	for i in 3:
		e.aplat(e.lisse(e.ovale(Vector2(-60 + i * 13, 54 + (i % 2) * 9), Vector2(3, 3), 0, 6)), ps)
	if m.detail > 0.5:
		pores([Vector2(-54, 82), Vector2(-40, 96), Vector2(52, 74), Vector2(60, 60), Vector2(-24, 140 + k), Vector2(20, 142 + k)], visage)
		hachures(Vector2(-80, 40), Vector2(4, 10), Vector2(20, 5), 5)
		hachures(Vector2(56, 50), Vector2(-2, 10), Vector2(20, -5), 5)
		hachures(Vector2(-24, -132), Vector2(12, 0), Vector2(-3, 26), 5)
	bouche(Vector2(0, 98), 47, 178, 4, 4, Color(0.5, 0.06, 0.2))
	if m.sort <= 0.3:
		_yeux(p)
		_lunettes(e)
	if m.sort <= 0.3:
		_nez(p, ps, k, mou)
	_meches(e)
	_sourcils()
	# Casque et micro.
	e.ligne([Vector2(-108, -40), Vector2(-112, -120), Vector2(-60, -182), Vector2(0, -196), Vector2(60, -182), Vector2(112, -120), Vector2(108, -40)], 21, Encre.NOIR, false)
	e.ligne([Vector2(-108, -40), Vector2(-112, -120), Vector2(-60, -182), Vector2(0, -196), Vector2(60, -182), Vector2(112, -120), Vector2(108, -40)], 9, Color(0.9, 0.9, 0.95), false)
	e.forme([Vector2(96, -52), Vector2(134, -46), Vector2(140, -8), Vector2(130, 30), Vector2(98, 32)], Color(0.28, 0.26, 0.4), 7)
	e.forme([Vector2(-96, -52), Vector2(-134, -46), Vector2(-140, -8), Vector2(-130, 30), Vector2(-98, 32)], Color(0.28, 0.26, 0.4), 7)
	e.ligne([Vector2(-126, 24), Vector2(-124, 88 + k * 0.4), Vector2(-74, 124 + k * 0.6)], 8, Encre.NOIR, false)
	e.forme(e.ovale(Vector2(-66, 124 + k * 0.6), Vector2(19, 14), 0.3), Color(0.28, 0.26, 0.4), 6)
	if m.sort > 0.3:  # Les yeux sortis passent devant tout, lunettes et casque compris.
		_lunettes(e)
		_yeux(p)
		_nez(p, ps, k, mou)
		_sourcils()
	veine(Vector2(66, -126), 23)
	sueur([Vector2(-92, -110), Vector2(100, -96), Vector2(82, 40)])


func _yeux(p: Color) -> void:
	for s: int in [-1, 1]:
		oeil(Vector2(s * 53, -32), Vector2(41, 42), s, p.lightened(0.14), Color(0.55, 0.85, 0.3), 5.0)
		if m.sort < 0.5:  # Cils.
			var g: float = m.og if s < 0 else m.od
			for i in 3:
				var a := -PI / 2 + s * (0.55 + i * 0.32)
				var c := Vector2(s * 53, -32) + Vector2(s * 26.0 * (g - 1.0), -14.0 * (g - 1.0))
				_e.ligne([c + Vector2.from_angle(a) * 42 * g, c + Vector2.from_angle(a) * 55 * g + Vector2(s * 3, -2)], 6)


func _nez(p: Color, ps: Color, k: float, mou: float) -> void:
	var e := _e
	larmes(Vector2(-58, 6), 50, 280 + k)
	larmes(Vector2(58, 6), 50, 280 + k)
	var nb: float = 62.0 + mou * 40.0
	var nez := e.lisse([Vector2(-8, -30), Vector2(-13, 14), Vector2(-24, nb - 14), Vector2(-14, nb), Vector2(6, nb + 4), Vector2(22, nb - 8), Vector2(12, 14), Vector2(8, -30)])
	e.aplat(nez, p.lightened(0.05))
	e.ombre(nez, Vector2(9, 2), Color(ps, 0.85), 0.0)
	e.ligne([Vector2(-9, -18), Vector2(-13, 14), Vector2(-26, nb - 14), Vector2(-14, nb + 1), Vector2(6, nb + 5), Vector2(23, nb - 8), Vector2(15, nb - 24)], 7)


func _sourcils() -> void:
	sourcil(Vector2(-20, -104), Vector2(-90, -98), 13, -1, CHEVEUX.darkened(0.55))
	sourcil(Vector2(20, -104), Vector2(90, -98), 13, 1, CHEVEUX.darkened(0.55))


func _lunettes(e: Encre) -> void:
	for s: float in [-1.0, 1.0]:
		var c := Vector2(s * 55, -31)
		var v := e.lisse(e.ovale(c, Vector2(56, 55), 0, 10))
		e.aplat(v, Color(0.75, 0.95, 1.0, 0.13))
		for i in 2:
			e.dedans([c + Vector2(-36 + i * 24, 20), c + Vector2(-4 + i * 24, -60), c + Vector2(8 - i * 4 + i * 24, -60), c + Vector2(-24 - i * 4 + i * 24, 20)], v, Color(1, 1, 1, 0.3))
		e.contour(v, 16)
		e.contour(v, 7, MONTURE)
	e.ligne([Vector2(-6, -44), Vector2(0, -50), Vector2(6, -44)], 13, Encre.NOIR, false)
	e.ligne([Vector2(-6, -44), Vector2(0, -50), Vector2(6, -44)], 5, MONTURE, false)


## Chignon en bataille, avec deux crayons plantés dedans.
func _masse(e: Encre) -> void:
	var h: float = m.sort * 46.0 + m.tr * 8.0 * sin(_temps * 31.0)
	for s: float in [-1.0, 1.0]:
		var a := Vector2(s * 20, -190 - h)
		var b := Vector2(s * 118, -318 - h)
		var q := (b - a).normalized().orthogonal() * 9.0
		e.forme([a - q, b - q, b + (b - a).normalized() * 16.0, b + q, a + q], Color(1, 0.82, 0.2) if s > 0 else Color(0.95, 0.35, 0.3), 6)
	var ch := e.forme([Vector2(-24, -196), Vector2(-84, -214 - h * 0.6), Vector2(-104, -262 - h), Vector2(-66, -300 - h), Vector2(-52, -340 - h * 1.5), Vector2(-12, -314 - h), Vector2(40, -350 - h * 1.5), Vector2(52, -302 - h), Vector2(104, -276 - h), Vector2(80, -222 - h * 0.6), Vector2(24, -196)], CHEVEUX, 8)
	e.ombre(ch, Vector2(14, 14), CHEVEUX.darkened(0.45))
	for i in 4:
		e.ligne([Vector2(-60 + i * 36, -222 - h * 0.7), Vector2(-50 + i * 30, -258 - h), Vector2(-24 + i * 18, -290 - h)], 5, CHEVEUX.darkened(0.5))
	var d := e.forme([Vector2(-60, -190), Vector2(0, -206), Vector2(60, -190), Vector2(124, -130), Vector2(134, -40), Vector2(168, 20), Vector2(130, 26), Vector2(146, 82), Vector2(104, 62), Vector2(-104, 62), Vector2(-150, 92), Vector2(-132, 32), Vector2(-172, 12), Vector2(-134, -40), Vector2(-124, -130)], CHEVEUX, 8)
	e.ombre(d, Vector2(14, 14), CHEVEUX.darkened(0.45))


func _meches(e: Encre) -> void:
	var h: float = m.sort * 30.0
	var fr := e.forme([Vector2(-106, -92), Vector2(-104, -148), Vector2(-50, -188), Vector2(20, -192), Vector2(84, -166), Vector2(108, -100), Vector2(84, -126 - h), Vector2(66, -92 - h), Vector2(40, -136 - h), Vector2(8, -88 - h), Vector2(-14, -138 - h), Vector2(-52, -90 - h), Vector2(-70, -134 - h)], CHEVEUX, 7)
	e.ombre(fr, Vector2(10, 7), CHEVEUX.darkened(0.45))
	for i in 4:
		e.ligne([Vector2(-66 + i * 40, -168), Vector2(-62 + i * 40, -138 - h * 0.5)], 5, CHEVEUX.lightened(0.35))


func _tasse(p: Color, f: Vector2) -> void:
	var e := _e
	var y := lerpf(600, 268, clampf(m.main, 0, 1.15))
	e.t = Transform2D(sin(_temps * 26.0) * 0.07, Vector2(196, y) + f * 1.6)
	for i in 4:  # Le café saute.
		var g := fposmod(_temps * 1.9 + i * 0.27, 1.0)
		var c := Vector2(-40 + i * 27 + (i - 1.5) * g * 34, -70 - sin(g * PI) * 82)
		e.forme(e.ovale(c, Vector2(8, 11), 0, 6), Color(0.4, 0.2, 0.12), 4)
	e.forme([Vector2(-26, 60), Vector2(34, 60), Vector2(50, 380), Vector2(-20, 380)], PULL, 7)
	e.forme([Vector2(52, -32), Vector2(98, -36), Vector2(104, 14), Vector2(56, 34), Vector2(54, 14), Vector2(80, 4), Vector2(78, -14), Vector2(54, -12)], Color(0.96, 0.95, 0.9), 6)
	var t := e.forme([Vector2(-60, -64), Vector2(0, -60), Vector2(60, -64), Vector2(56, 0), Vector2(48, 58), Vector2(0, 64), Vector2(-48, 58), Vector2(-56, 0)], Color(0.96, 0.95, 0.9), 7)
	e.ombre(t, Vector2(14, 6), Color(0.62, 0.6, 0.72))
	e.forme(e.ovale(Vector2(0, -62), Vector2(58, 13)), Color(0.4, 0.2, 0.12), 6)
	for i in 4:
		e.forme(e.ovale(Vector2(-38 + i * 4, 0 + i * 19), Vector2(34, 11), 0.12), p, 5.5)
