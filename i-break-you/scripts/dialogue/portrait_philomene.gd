class_name PortraitPhilomene
extends Portrait
## Philomène, la diva de Chutt : un cou interminable, un chignon en ruche, et une ardoise. Elle se tait depuis vingt ans.

const CHEVEUX := Color(0.55, 0.42, 0.78)
const ROBE := Color(0.16, 0.5, 0.52)
const PLUME := Color(0.99, 0.78, 0.42)


func _init() -> void:
	nom = "PHILOMÈNE"
	peau = Color(0.98, 0.84, 0.74)
	peau_sombre = Color(0.8, 0.55, 0.62)
	teinte_voix = 1.1


func _dessine(e: Encre) -> void:
	var f := frisson()
	var p := teinte(peau)
	var ps := teinte(peau_sombre)
	var ep: float = -m.ep * 30.0
	e.t = Transform2D(0, f * 0.5)
	var corps := e.forme([Vector2(-190, 620), Vector2(-216, 470), Vector2(-188, 372 + ep), Vector2(-88, 322 + ep), Vector2(0, 340 + ep), Vector2(88, 322 + ep), Vector2(188, 372 + ep), Vector2(216, 470), Vector2(190, 620)], ROBE, 9)
	e.ombre(corps, Vector2(24, 14), Color(0.06, 0.2, 0.36, 0.9))
	for i in 11:  # Des paillettes qui ont connu de meilleurs soirs.
		var c := Vector2(-160 + (i * 67) % 330, 430 + (i * 41) % 150)
		var s := 7.0 + 3.0 * sin(_temps * 4.0 + i * 1.7)
		e.dedans([c + Vector2(0, -s), c + Vector2(s * 0.5, 0), c + Vector2(0, s), c + Vector2(-s * 0.5, 0)], corps, Color(0.75, 1.0, 0.95, 0.85))
	# Le cou s'allonge quand elle s'étonne.
	var haut: float = 130.0 - m.sort * 24.0
	var cou := e.forme([Vector2(-50, 372 + ep), Vector2(-40, haut), Vector2(40, haut), Vector2(50, 372 + ep)], p, 8)
	e.ombre(cou, Vector2(14, 10), ps)
	for i in 3:
		e.ligne([Vector2(-34, 226 + i * 28), Vector2(0, 234 + i * 28), Vector2(34, 226 + i * 28)], 4.0)
	for i in 9:  # Le boa, qui ondule tout seul.
		var u := i / 8.0 * 2.0 - 1.0
		var c := Vector2(u * 176, 372 - (1.0 - u * u) * 26 + ep + sin(_temps * 2.4 + i) * 5.0)
		e.forme(e.ovale(c, Vector2(42, 34), 0.3 * sin(i * 2.0)), PLUME.lightened(0.12 * (i % 2)), 6)
	if m.main > 0.05:
		_ardoise(p, f)

	e.t = Transform2D(0, f) * tete(Vector2(0, 170))
	var k: float = ouverture() * 100.0
	var mou: float = clampf(m.mou, 0, 1)
	_ruche(e)
	fumee(Vector2(-118, -10), -1.0)
	fumee(Vector2(118, -10), 1.0)
	for s: float in [-1.0, 1.0]:
		e.forme([Vector2(s * 96, -30), Vector2(s * 124, -44), Vector2(s * 132, 2), Vector2(s * 104, 34)], p, 7)
		var b := Vector2(s * 122, 58 + sin(_temps * 4.0 + s) * 5.0 * (0.3 + m.tr))
		e.ligne([Vector2(s * 122, 20), b], 4.0)
		e.forme(e.ovale(b + Vector2(0, 14), Vector2(15, 19)), Color(1.0, 0.97, 0.9), 5)
	var visage := e.forme([Vector2(-72, -132), Vector2(0, -146), Vector2(72, -132), Vector2(108, -58), Vector2(110, 30), Vector2(98, 104 + k * 0.5 + mou * 50), Vector2(58, 168 + k * 0.95 + mou * 60), Vector2(0, 196 + k + mou * 30), Vector2(-58, 168 + k * 0.95 + mou * 80), Vector2(-98, 104 + k * 0.5 + mou * 40), Vector2(-110, 30), Vector2(-108, -58)], p, 9)
	e.ombre(visage, Vector2(18, 10), Color(ps, 0.85))
	for s: float in [-1.0, 1.0]:  # Le fard, posé pour être vu du dernier rang.
		e.dedans(e.ovale(Vector2(s * 76, 62), Vector2(26, 15) * (0.8 + 0.35 * m.joues), s * 0.5), visage, Color(0.96, 0.4, 0.55, 0.6))
		e.dedans(e.ovale(Vector2(s * 46, -58), Vector2(46, 36)), visage, Color(0.35, 0.7, 0.8, 0.55))
	if m.detail > 0.5:
		pores([Vector2(-70, 96), Vector2(-58, 116), Vector2(66, 92), Vector2(-24, 162 + k), Vector2(28, 160 + k)], visage)
		hachures(Vector2(-88, 26), Vector2(3, 10), Vector2(22, 5), 6)
		hachures(Vector2(72, 26), Vector2(-2, 10), Vector2(22, -5), 6)
	bouche(Vector2(0, 112), 52, 205, 4, 2, Color(0.8, 0.1, 0.32))
	e.forme(e.ovale(Vector2(48, 92), Vector2(6, 6)), Color(0.2, 0.1, 0.16), 2)  # Le grain de beauté.
	oeil(Vector2(-46, -26), Vector2(37, 40), -1, Color(0.35, 0.62, 0.72), Color(0.32, 0.62, 0.45), 5.0)
	oeil(Vector2(46, -26), Vector2(37, 40), 1, Color(0.35, 0.62, 0.72), Color(0.32, 0.62, 0.45), 5.0)
	for s: float in [-1.0, 1.0]:  # Des cils comme des balais.
		for i in 3:
			var a := Vector2(s * (66 + i * 7), -52 + i * 10)
			e.ligne([a, a + Vector2(s * 20, -20 + i * 7)], 6.0)
	larmes(Vector2(-50, 10), 48, 300)
	larmes(Vector2(50, 10), 48, 300)
	var y := 34.0 + mou * 30.0
	var nez := e.forme([Vector2(-10, y - 56), Vector2(10, y - 56), Vector2(20, y + 4), Vector2(11, y + 24), Vector2(-11, y + 24), Vector2(-20, y + 4)], p.lerp(Color(1, 0.5, 0.5), 0.15), 7)
	e.ombre(nez, Vector2(7, 7), Color(ps, 0.9))
	sourcil(Vector2(-16, -100), Vector2(-78, -104), 8, -1, Color(0.36, 0.24, 0.5))
	sourcil(Vector2(16, -100), Vector2(78, -104), 8, 1, Color(0.36, 0.24, 0.5))
	veine(Vector2(76, -116), 20)
	sueur([Vector2(-98, -90), Vector2(102, -76), Vector2(-112, 52)])


## Une ruche de cheveux, avec une plume et une épingle. Elle vacille au moindre frisson.
func _ruche(e: Encre) -> void:
	var h: float = m.sort * 50.0
	var x: float = sin(_temps * 1.6) * 6.0 + m.tr * 10.0 * sin(_temps * 31.0)
	var larges := [104.0, 112.0, 98.0, 74.0, 44.0]
	for i in range(4, -1, -1):
		var c := Vector2(x * (i + 1) * 0.35, -122.0 - i * 44.0 - h * i * 0.3)
		var l: float = larges[i]
		var b := e.forme(e.ovale(c, Vector2(l, 42)), CHEVEUX.lightened(0.05 * (i % 2)), 8)
		e.ombre(b, Vector2(14, 12), Color(0.34, 0.2, 0.6))
		e.ligne([c + Vector2(-l * 0.6, -8), c + Vector2(0, 6), c + Vector2(l * 0.55, -10)], 4.0, Color(0.3, 0.18, 0.5))
	var q := Vector2(70 + x, -210 - h)
	e.forme([q, q + Vector2(26, -60), q + Vector2(76 + x, -128), q + Vector2(62, -56), q + Vector2(14, 12)], PLUME, 6)
	e.ligne([q, q + Vector2(36, -58), q + Vector2(74 + x, -124)], 4.0)
	e.forme(e.ovale(q, Vector2(15, 15)), Color(0.35, 0.85, 0.75), 5)


## Son seul moyen de parler.
func _ardoise(p: Color, f: Vector2) -> void:
	var e := _e
	var y := lerpf(640, 356, clampf(m.main, 0, 1.15))
	e.t = Transform2D(0.1 + sin(_temps * 7.0) * 0.03, Vector2(218, y) + f)
	e.forme([Vector2(-112, -88), Vector2(112, -88), Vector2(112, 88), Vector2(-112, 88)], Color(0.72, 0.46, 0.26), 8)
	e.aplat([Vector2(-94, -70), Vector2(94, -70), Vector2(94, 70), Vector2(-94, 70)], Color(0.14, 0.22, 0.24))
	var c := Color(0.96, 0.98, 0.95)
	for l: Array in [[Vector2(-58, -30), Vector2(-76, -22), Vector2(-76, 14), Vector2(-56, 20)], [Vector2(-42, -32), Vector2(-42, 20)], [Vector2(-42, -6), Vector2(-20, -6)], [Vector2(-20, -32), Vector2(-20, 20)],
			[Vector2(-4, -32), Vector2(-4, 12), Vector2(8, 20), Vector2(20, 12), Vector2(20, -32)], [Vector2(32, -32), Vector2(64, -32)], [Vector2(48, -32), Vector2(48, 20)], [Vector2(78, -34), Vector2(78, 4)], [Vector2(78, 18), Vector2(78, 22)]]:
		e.ligne(l, 7.0, c, false)
	for i in 3:
		e.forme(e.ovale(Vector2(-108, 6 + i * 24), Vector2(24, 13)), p, 6)
