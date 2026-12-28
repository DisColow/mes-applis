class_name PortraitJosette
extends Portrait
## Mamie Josette, marchande au hameau : une patate avec un chignon, des loupes et un poireau. Elle a connu pire.

const CHEVEUX := Color(0.93, 0.91, 0.98)
const GILET := Color(0.76, 0.25, 0.48)
const MONTURE := Color(0.2, 0.62, 0.62)
const PERLE := Color(1.0, 0.97, 0.9)


func _init() -> void:
	nom = "MAMIE JOSETTE"
	peau = Color(1.0, 0.8, 0.68)
	peau_sombre = Color(0.86, 0.52, 0.5)
	teinte_voix = 1.2


func _dessine(e: Encre) -> void:
	var f := frisson()
	var p := teinte(peau)
	var ps := teinte(peau_sombre)
	var ep: float = -m.ep * 30.0
	# Un corps en forme de théière, sous un gilet tricoté.
	e.t = Transform2D(0, f * 0.5)
	var corps := e.forme([Vector2(-236, 620), Vector2(-262, 470), Vector2(-222, 330 + ep), Vector2(-120, 244 + ep), Vector2(0, 226 + ep), Vector2(120, 244 + ep), Vector2(222, 330 + ep), Vector2(262, 470), Vector2(236, 620)], GILET, 9)
	e.ombre(corps, Vector2(24, 14), Color(0.5, 0.1, 0.36, 0.9))
	for j in 4:  # Les mailles.
		for i in 7:
			var c := Vector2(-204 + i * 68 + (j % 2) * 30, 330 + j * 58 + ep)
			e.ligne_dedans([c + Vector2(-11, -8), c + Vector2(0, 7), c + Vector2(11, -8)], corps, 4.5, GILET.darkened(0.35))
	e.forme([Vector2(-74, 226 + ep), Vector2(0, 340 + ep), Vector2(74, 226 + ep), Vector2(40, 206 + ep), Vector2(-40, 206 + ep)], Color(1.0, 0.86, 0.45), 7)
	for i in 7:  # Le collier.
		var u := i / 6.0 * 2.0 - 1.0
		e.forme(e.ovale(Vector2(u * 82, 262 - u * u * 34 + ep + sin(_temps * 3.0 + i) * 2.0), Vector2(15, 15)), PERLE, 5)
	if m.main > 0.05:
		_poireau(p, f)

	e.t = Transform2D(0, f) * tete(Vector2(0, 170))
	var k: float = ouverture() * 100.0
	var mou: float = clampf(m.mou, 0, 1)
	_chignon(e)
	fumee(Vector2(-140, -10), -1.0)
	fumee(Vector2(140, -10), 1.0)
	for s: float in [-1.0, 1.0]:  # Des oreilles qui n'ont jamais cessé de pousser.
		var o := e.forme([Vector2(s * 118, -46), Vector2(s * 160, -72), Vector2(s * 184, -26), Vector2(s * 170, 34), Vector2(s * 152, 74), Vector2(s * 128, 40)], p, 7)
		e.ombre(o, Vector2(6, 8), ps)
		e.ligne([Vector2(s * 138, -36), Vector2(s * 162, -34), Vector2(s * 148, 22)], 5)
		var b := Vector2(s * 153 + sin(_temps * 5.0) * 5.0 * m.tr, 92 + m.tr * 6.0)
		e.forme(e.ovale(b, Vector2(13, 16)), Color(0.3, 0.85, 0.75), 5)
	var visage := e.forme([Vector2(-96, -122), Vector2(0, -142), Vector2(96, -122), Vector2(134, -48), Vector2(144, 30), Vector2(140, 98 + k * 0.4 + mou * 50), Vector2(92, 158 + k * 0.9 + mou * 70), Vector2(30, 172 + k + mou * 20), Vector2(0, 184 + k), Vector2(-30, 172 + k + mou * 40), Vector2(-92, 158 + k * 0.9 + mou * 90), Vector2(-140, 98 + k * 0.4 + mou * 30), Vector2(-144, 30), Vector2(-134, -48)], p, 9)
	e.ombre(visage, Vector2(20, 10), Color(ps, 0.85))
	for s: float in [-1.0, 1.0]:  # Du rouge aux joues, posé sans miroir.
		e.dedans(e.ovale(Vector2(s * 98, 62), Vector2(27, 21) * (0.75 + 0.35 * m.joues)), visage, Color(0.98, 0.32, 0.45, 0.55))
		for i in 3:
			e.ligne([Vector2(s * (112 - i * 3), 4 + i * 11), Vector2(s * 126, 2 + i * 15)], 4.0)
	for i in 2:
		e.ligne([Vector2(-44 + i * 6, -112 - i * 11), Vector2(0, -117 - i * 11), Vector2(44 - i * 6, -112 - i * 11)], 4.0)
	# La verrue, et son poil qui a sa propre vie.
	var v := Vector2(66, 130 + k * 0.8)
	e.forme(e.ovale(v, Vector2(11, 10)), ps, 4.5)
	e.ligne([v, v + Vector2(10, -8), v + Vector2(16 + sin(_temps * 6.0) * 5.0, -24)], 3.5)
	if m.detail > 0.5:
		pores([Vector2(-88, 92), Vector2(-104, 74), Vector2(84, 96), Vector2(-40, 148 + k), Vector2(22, 152 + k), Vector2(-62, 126 + k)], visage)
		hachures(Vector2(-122, 28), Vector2(4, 11), Vector2(28, 5), 7)
		hachures(Vector2(96, 28), Vector2(-2, 11), Vector2(28, -5), 7)
		hachures(Vector2(-46, 78), Vector2(13, 0), Vector2(-3, 18), 8)  # La moustache qu'on ne mentionne pas.
	bouche(Vector2(0, 106), 62, 190, 3, 2, Color(0.72, 0.08, 0.3))
	if m.sort <= 0.3:
		_yeux(p)
		_lunettes(e)
	_nez(e, p, ps, mou)
	var h: float = m.sort * 26.0
	var fr := e.forme([Vector2(-132, -66), Vector2(-138, -124), Vector2(-82, -176 - h), Vector2(0, -190 - h), Vector2(82, -176 - h), Vector2(138, -124), Vector2(132, -66), Vector2(104, -108 - h), Vector2(58, -128 - h), Vector2(18, -118 - h), Vector2(-26, -132 - h), Vector2(-70, -112 - h), Vector2(-104, -112 - h)], CHEVEUX, 8)
	e.ombre(fr, Vector2(12, 9), Color(0.62, 0.58, 0.8))
	for i in 5:
		e.ligne([Vector2(-88 + i * 44, -128 - h), Vector2(-66 + i * 34, -154 - h), Vector2(-36 + i * 18, -176 - h)], 4.0, Color(0.6, 0.55, 0.75))
	if m.sort > 0.3:  # Les yeux sortis poussent les lunettes devant eux.
		_lunettes(e)
		_yeux(p)
	sourcil(Vector2(-18, -96), Vector2(-86, -90), 12, -1, Color(0.7, 0.66, 0.8))
	sourcil(Vector2(18, -96), Vector2(86, -90), 12, 1, Color(0.7, 0.66, 0.8))
	veine(Vector2(100, -110), 24)
	sueur([Vector2(-122, -86), Vector2(126, -72), Vector2(-140, 60)])


## Derrière de telles loupes, les yeux font le double.
func _yeux(p: Color) -> void:
	oeil(Vector2(-54, -26), Vector2(44, 43), -1, p.darkened(0.1), Color(0.5, 0.42, 0.85), 5.0)
	oeil(Vector2(54, -26), Vector2(44, 43), 1, p.darkened(0.1), Color(0.5, 0.42, 0.85), 5.0)
	larmes(Vector2(-60, 12), 54, 300)
	larmes(Vector2(60, 12), 54, 300)


func _lunettes(e: Encre) -> void:
	for s: float in [-1.0, 1.0]:
		var c := Vector2(s * 58, -26)
		var v := e.lisse(PackedVector2Array([c + Vector2(s * -48, -36), c + Vector2(0, -56), c + Vector2(s * 66, -66), c + Vector2(s * 58, 20), c + Vector2(s * 10, 56), c + Vector2(s * -46, 32)]))
		e.aplat(v, Color(0.8, 0.95, 1.0, 0.14))
		e.dedans([c + Vector2(-34, 24), c + Vector2(-2, -64), c + Vector2(14, -64), c + Vector2(-18, 24)], v, Color(1, 1, 1, 0.32))
		e.contour(v, 17)
		e.contour(v, 8, MONTURE)
	e.ligne([Vector2(-10, -40), Vector2(0, -47), Vector2(10, -40)], 14, Encre.NOIR, false)
	e.ligne([Vector2(-10, -40), Vector2(0, -47), Vector2(10, -40)], 6, MONTURE, false)


func _nez(e: Encre, p: Color, ps: Color, mou: float) -> void:
	var y := 30.0 + mou * 34.0
	var nez := e.forme([Vector2(-14, y - 42), Vector2(14, y - 42), Vector2(34, y), Vector2(24, y + 26), Vector2(0, y + 32 + mou * 20), Vector2(-24, y + 26), Vector2(-34, y)], p.lerp(Color(1, 0.4, 0.45), 0.28), 7)
	e.ombre(nez, Vector2(8, 8), Color(ps, 0.9))
	e.dedans(e.ovale(Vector2(-12, y + 2), Vector2(6, 9), 0.4), nez, Color(1, 0.95, 0.9, 0.85))


## Le chignon, tenu par deux aiguilles à tricoter. Il saute quand elle s'étonne.
func _chignon(e: Encre) -> void:
	var h: float = m.sort * 70.0 + m.tr * 8.0 * sin(_temps * 33.0)
	var c := Vector2(0, -226 - h)
	for s: float in [-1.0, 1.0]:
		var a := c + Vector2(-s * 40, 34)
		var b := c + Vector2(s * 128, -92)
		var q := (b - a).normalized().orthogonal() * 6.0
		e.forme([a - q, b - q, b + q, a + q], Color(0.98, 0.8, 0.25) if s > 0 else Color(0.35, 0.75, 0.95), 5)
		e.forme(e.ovale(b, Vector2(15, 15)), Color(0.95, 0.35, 0.3), 5)
	var ch := e.forme([c + Vector2(-86, 30), c + Vector2(-92, -26), c + Vector2(-48, -70), c + Vector2(0, -80), c + Vector2(48, -70), c + Vector2(92, -26), c + Vector2(86, 30), c + Vector2(0, 62)], CHEVEUX, 8)
	e.ombre(ch, Vector2(14, 14), Color(0.62, 0.58, 0.8))
	for i in 3:
		e.ligne([c + Vector2(-54 + i * 14, 22 - i * 16), c + Vector2(4, -44 + i * 22), c + Vector2(56 - i * 16, 16 - i * 12)], 4.5, Color(0.6, 0.55, 0.75))


## L'argument final.
func _poireau(p: Color, f: Vector2) -> void:
	var e := _e
	var y := lerpf(620, 268, clampf(m.main, 0, 1.15))
	e.t = Transform2D(0.2 + sin(_temps * 9.0) * 0.06, Vector2(236, y) + f)
	for i in 5:
		var a := -PI / 2 + (i - 2) * 0.3
		var d := Vector2.from_angle(a)
		var q := d.orthogonal() * 17.0
		e.forme([Vector2(0, -110) - q, Vector2(0, -110) + d * 110 - q * 1.2, Vector2(0, -110) + d * 176, Vector2(0, -110) + d * 110 + q * 1.2, Vector2(0, -110) + q], Color(0.22, 0.6, 0.3).lightened(0.12 * (i % 2)), 6)
	e.forme([Vector2(-26, -120), Vector2(26, -120), Vector2(24, 120), Vector2(-24, 120)], Color(0.93, 0.97, 0.82), 7, Color(0.98, 1.0, 0.94))
	for i in 4:
		e.ligne([Vector2(-14 + i * 9, 120), Vector2(-20 + i * 13, 158)], 4.0)
	e.forme([Vector2(-60, 70), Vector2(60, 70), Vector2(84, 380), Vector2(-84, 380)], GILET, 8)
	e.forme([Vector2(-54, 2), Vector2(0, -14), Vector2(54, 2), Vector2(58, 60), Vector2(0, 80), Vector2(-58, 60)], p, 8)
	for i in 3:
		e.ligne([Vector2(-48, 16 + i * 17), Vector2(-4, 12 + i * 17)], 5.5)
