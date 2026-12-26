class_name PortraitHeros
extends Portrait
## Le héros : une mâchoire, avec un peu de tête posée dessus.

const CHEVEUX := Color(0.36, 0.17, 0.12)
const CAPE := Color(0.2, 0.55, 0.98)


func _init() -> void:
	nom = "IBREK"
	peau = Color(1.0, 0.73, 0.52)
	peau_sombre = Color(0.86, 0.47, 0.36)
	teinte_voix = 0.62


func _dessine(e: Encre) -> void:
	var f := frisson()
	var p := teinte(peau)
	var ps := teinte(peau_sombre)
	var ep: float = -m.ep * 34.0
	# Corps.
	e.t = Transform2D(0, f * 0.5)
	e.forme([Vector2(-300, 560), Vector2(-318, 330 + ep), Vector2(-240, 190 + ep), Vector2(-110, 130 + ep), Vector2(110, 130 + ep), Vector2(240, 190 + ep), Vector2(318, 330 + ep), Vector2(300, 560)], CAPE.darkened(0.28), 8)
	var corps := e.forme([Vector2(-270, 580), Vector2(-338, 470), Vector2(-345, 350 + ep), Vector2(-285, 238 + ep), Vector2(-150, 160 + ep), Vector2(0, 175 + ep), Vector2(150, 160 + ep), Vector2(285, 238 + ep), Vector2(345, 350 + ep), Vector2(338, 470), Vector2(270, 580)], p, 9)
	e.ombre(corps, Vector2(26, 20), Color(ps, 0.9))
	e.ligne([Vector2(-215, 420 + ep), Vector2(-130, 462 + ep), Vector2(-14, 430 + ep), Vector2(0, 330 + ep)], 7)
	e.ligne([Vector2(215, 420 + ep), Vector2(130, 462 + ep), Vector2(14, 430 + ep)], 7)
	for s: float in [-1.0, 1.0]:  # Cape nouée.
		e.forme([Vector2(s * 262, 214 + ep), Vector2(s * 150, 150 + ep), Vector2(0, 232 + ep), Vector2(s * 10, 282 + ep), Vector2(s * 160, 246 + ep), Vector2(s * 290, 296 + ep)], CAPE, 7)
		e.forme([Vector2(0, 256 + ep), Vector2(s * 58, 232 + ep), Vector2(s * 76, 268 + ep), Vector2(s * 48, 300 + ep)], CAPE.lightened(0.12), 6)
	e.forme(e.ovale(Vector2(0, 258 + ep), Vector2(20, 22)), CAPE.lightened(0.25), 6)
	var co := Vector2(150, 352 + ep)  # Le cœur tatoué bat.
	var b := 1.0 + 0.12 * maxf(sin(_temps * 5.0), 0.0)
	e.forme([co + Vector2(0, 30) * b, co + Vector2(-34, -4) * b, co + Vector2(-20, -28) * b, co + Vector2(0, -12) * b, co + Vector2(20, -28) * b, co + Vector2(34, -4) * b], Color(0.95, 0.27, 0.45), 5)
	if m.main > 0.05:
		_poing(p, ps, f)

	# Tête.
	e.t = Transform2D(0, f) * tete(Vector2(0, 160))
	var k: float = ouverture() * 105.0
	var mou: float = clampf(m.mou, 0, 1)
	fumee(Vector2(-142, -40), -1.0)
	fumee(Vector2(142, -40), 1.0)
	for s: float in [-1.0, 1.0]:
		var o := e.forme([Vector2(s * 104, -62), Vector2(s * 150, -84), Vector2(s * 170, -46), Vector2(s * 154, 0), Vector2(s * 116, 12)], p, 7)
		e.ombre(o, Vector2(6, 8), ps)
		e.ligne([Vector2(s * 124, -48), Vector2(s * 150, -52), Vector2(s * 138, -14)], 5)
	var visage := e.forme([Vector2(-84, -150), Vector2(0, -158), Vector2(84, -150), Vector2(108, -62), Vector2(136, 20), Vector2(176, 92 + k * 0.4 + mou * 40), Vector2(158, 168 + k * 0.9 + mou * 30), Vector2(88, 196 + k + mou * 74), Vector2(22, 190 + k + mou * 12), Vector2(0, 182 + k), Vector2(-22, 190 + k + mou * 40), Vector2(-88, 196 + k + mou * 104), Vector2(-158, 168 + k * 0.9 + mou * 10), Vector2(-176, 92 + k * 0.4 + mou * 60), Vector2(-136, 20), Vector2(-108, -62)], p, 9)
	# Barbe naissante, découpée dans la mâchoire.
	e.dedans([Vector2(-190, 44), Vector2(-120, 48), Vector2(-70, 26), Vector2(0, 34), Vector2(70, 26), Vector2(120, 48), Vector2(190, 44), Vector2(230, 330 + k), Vector2(-230, 330 + k)], visage, p.lerp(Color(0.36, 0.34, 0.45), 0.36))
	e.ombre(visage, Vector2(22, 12), Color(ps, 0.85))
	for i in 26:  # Poils.
		var x := -140.0 + fposmod(i * 67.0, 280.0)
		var y := 150.0 + fposmod(i * 37.0, 34.0) + k * 0.92 - absf(x) * 0.08
		e.ligne_dedans([Vector2(x, y), Vector2(x + 3, y + 9)], visage, 3.0, Color(0.25, 0.14, 0.2, 0.8))
	e.ligne([Vector2(-16, 168 + k), Vector2(0, 158 + k), Vector2(16, 168 + k)], 6)  # Fossette du menton.
	if m.joues > 0.3:
		for s: float in [-1.0, 1.0]:
			e.dedans(e.ovale(Vector2(s * 112, 34), Vector2(32, 22) * m.joues), visage, Color(1.0, 0.36, 0.36, 0.55))
			hachures(Vector2(s * 112 - 14, 42), Vector2(12, 0), Vector2(8, -18), 3, Color(0.8, 0.15, 0.2), 3.6)
	if m.detail > 0.5:
		pores([Vector2(-96, 60), Vector2(-112, 82), Vector2(-84, 88), Vector2(104, 66), Vector2(120, 88), Vector2(92, 92), Vector2(-60, 142 + k), Vector2(48, 146 + k), Vector2(-120, 116), Vector2(132, 116)], visage)
		hachures(Vector2(-134, 40), Vector2(5, 12), Vector2(26, 4), 6)
		hachures(Vector2(108, 44), Vector2(5, 12), Vector2(26, -4), 6)
		hachures(Vector2(-52, 172 + k), Vector2(14, 1), Vector2(-7, 18), 8)
	bouche(Vector2(0, 92), 84, 200, 4, 5)
	# Yeux, trop rapprochés, puis le nez par-dessus.
	oeil(Vector2(-39, -66), Vector2(37, 41), -1, p.darkened(0.12), Color(0.3, 0.6, 0.95))
	oeil(Vector2(39, -66), Vector2(37, 41), 1, p.darkened(0.12), Color(0.3, 0.6, 0.95))
	larmes(Vector2(-62, -34), 62, 300 + k)
	larmes(Vector2(62, -34), 62, 300 + k)
	var ny := 6.0 + mou * 34.0
	var nez := e.forme([Vector2(-20, ny - 46), Vector2(20, ny - 46), Vector2(34, ny - 14), Vector2(56, ny + 8), Vector2(42, ny + 32), Vector2(0, ny + 38 + mou * 26), Vector2(-42, ny + 32), Vector2(-56, ny + 8), Vector2(-34, ny - 14)], p.lerp(Color(1, 0.4, 0.35), 0.35), 8)
	e.ombre(nez, Vector2(9, 9), Color(ps.lerp(Color(0.9, 0.25, 0.25), 0.3), 0.9))
	e.dedans(e.ovale(Vector2(-18, ny - 8), Vector2(8, 11), 0.4), nez, Color(1, 0.93, 0.85, 0.8))
	for s: float in [-1.0, 1.0]:
		e.aplat(e.lisse(e.ovale(Vector2(s * 20, ny + 25), Vector2(9, 6), 0, 7)), Encre.NOIR)
	if m.detail > 0.5:
		pores([Vector2(-8, ny + 8), Vector2(10, ny + 4), Vector2(24, ny + 12), Vector2(-28, ny + 14), Vector2(2, ny + 20)], nez)
		for s: float in [-1.0, 1.0]:
			e.ligne([Vector2(s * 18, ny + 26), Vector2(s * 22, ny + 42)], 3.5)
			e.ligne([Vector2(s * 24, ny + 26), Vector2(s * 31, ny + 39)], 3.5)
	# Pas de front : les cheveux commencent aux sourcils.
	var ch := PackedVector2Array([Vector2(-96, -122), Vector2(-112, -168)])
	for i in 9:
		ch.append(Vector2(-104 + i * 26, -204 - (16 if i % 2 else 0) + absf(i - 4) * 3))
	ch.append_array([Vector2(112, -168), Vector2(96, -122), Vector2(60, -138), Vector2(30, -128), Vector2(0, -140), Vector2(-30, -128), Vector2(-60, -138)])
	if m.sort > 0.35:  # Les cheveux décollent avec la surprise.
		for i in ch.size():
			ch[i] += Vector2(ch[i].x * 0.12, -88.0 * m.sort)
	var cheveux := e.forme(ch, CHEVEUX, 8)
	e.ombre(cheveux, Vector2(12, 8), CHEVEUX.darkened(0.45))
	for i in 5:
		var x := -70.0 + i * 34.0
		e.ligne([ch[0] + Vector2(96 + x, -30), ch[0] + Vector2(96 + x + 5, -62)], 5, CHEVEUX.lightened(0.28))
	sourcil(Vector2(-6, -116), Vector2(-92, -108), 27, -1, CHEVEUX.darkened(0.25))
	sourcil(Vector2(6, -116), Vector2(92, -108), 27, 1, CHEVEUX.darkened(0.25))
	veine(Vector2(92, -150), 27)
	sueur([Vector2(-120, -120), Vector2(128, -100), Vector2(150, 0), Vector2(-150, 20)])


func _poing(p: Color, ps: Color, f: Vector2) -> void:
	var e := _e
	var y := lerpf(560, 262, clampf(m.main, 0, 1.15))
	e.t = Transform2D(-0.16 + sin(_temps * 9.0) * 0.03, Vector2(-272, y) + f)
	e.forme([Vector2(-64, 60), Vector2(64, 60), Vector2(88, 360), Vector2(-88, 360)], p, 8)
	var main := e.forme([Vector2(-96, -52), Vector2(-60, -98), Vector2(0, -106), Vector2(64, -96), Vector2(98, -48), Vector2(100, 34), Vector2(66, 88), Vector2(-66, 88), Vector2(-102, 32)], p, 9)
	e.ombre(main, Vector2(18, 14), Color(ps, 0.9))
	for i in 3:
		e.ligne([Vector2(-50 + i * 50, -98), Vector2(-46 + i * 48, -40), Vector2(-49 + i * 48, 2)], 7)
	e.forme([Vector2(-92, 4), Vector2(-20, -8), Vector2(48, 2), Vector2(66, 28), Vector2(36, 50), Vector2(-40, 48), Vector2(-94, 52)], p.lightened(0.08), 8)
	hachures(Vector2(-60, -62), Vector2(48, 0), Vector2(16, 5), 3, Encre.NOIR, 4)
