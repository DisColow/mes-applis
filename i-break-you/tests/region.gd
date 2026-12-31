extends Node
## La première région (voir relief.gd, contrees.gd). Lancés par essai.gd :
##   region         vérifie le relief, les chemins, les repères, le village et les découvertes ;
##   vue-region [nom…]  ses vues, dans /tmp/vues ;  captures-region  celles du README.

var essai: Node

## nom, œil (x, hauteur au-dessus du sol, z), ce qu'on regarde (pareil).
const VUES := [["col", Vector3(100, 4, -41), Vector3(300, 14, -250)], ["mont", Vector3(530, 5, -336), Vector3(300, -20, -560)], ["mont-est", Vector3(516, 6, -350), Vector3(850, 0, -600)], ["mont-sud", Vector3(520, 6, -345), Vector3(760, 0, 0)],
	["vallon", Vector3(2, 5, -76), Vector3(-6, 4, -130)], ["vallon-nord", Vector3(12, 8, -214), Vector3(0, 8, -290)], ["hameau", Vector3(1.5, 4, 15), Vector3(-7, 1, -30)],
	["col-automne", Vector3(262, 5, -352), Vector3(250, 6, -500)], ["velours", Vector3(250, 9, -455), Vector3(292, 2, -505)], ["velours-ciel", Vector3(200, 45, -430), Vector3(280, 0, -505)], ["champs", Vector3(238, 7, -540), Vector3(196, 0, -505)],
	["livres", Vector3(215, 8, -625), Vector3(150, 20, -682)], ["automne", Vector3(330, 9, -650), Vector3(560, 10, -620)],
	["lavande", Vector3(845, 8, -560), Vector3(740, 6, -430)], ["reveil", Vector3(790, 8, -590), Vector3(893, 18, -628)], ["foret", Vector3(620, 6, -40), Vector3(740, 6, -110)], ["lampe", Vector3(730, 8, -45), Vector3(800, 24, 28)],
	["mont-route", Vector3(640, 6, -318), Vector3(520, 40, -345)], ["loin", Vector3(130, 5, -60), Vector3(520, 40, -345)], ["scierie", Vector3(640, 14, -18), Vector3(672, 4, 26)], ["usine", Vector3(715, 20, -424), Vector3(656, 5, -505)],
	["ciel", Vector3(300, 230, 60), Vector3(520, 0, -420)], ["normopole", Vector3(832, 6, -690), Vector3(872, 3, -700)], ["chutt", Vector3(835, 5, -131), Vector3(872, 3, -118)]]


func ok(vrai: bool, quoi: String) -> void:
	essai.verifie(vrai, quoi)


func joue() -> void:
	match essai.mode:
		"region": await verifie_tout()
		"captures-region": await vues(["mont", "col-automne", "velours", "livres", "reveil", "lampe", "lavande", "foret"], "region-")
		"vue-region":
			var noms := Array(OS.get_cmdline_user_args()).slice(1)
			await vues(noms if noms else VUES.map(func(v: Array) -> String: return v[0]), "/tmp/vues/r-")


func vues(noms: Array, ou: String) -> void:
	RenderingServer.render_loop_enabled = false
	essai.principal.interface._lance(8)
	await essai.images(40)
	var m: Monde = essai.monde()
	essai._calme()
	essai.principal.interface.visible = false
	m.camera.set_process(false)
	m.heros.visible = false
	for v: Array in VUES:
		if v[0] in noms:
			m.camera.position = Vector3(v[1].x, m.hauteur(v[1].x, v[1].z) + v[1].y, v[1].z)
			m.camera.look_at(Vector3(v[2].x, m.hauteur(v[2].x, v[2].z) + v[2].y, v[2].z))
			m.heros.position = m.camera.position + m.camera.basis.z * 3.0
			await essai.images(16)
			await essai.photo(ou + v[0])
			print(v[0], " : ", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME), " dessins, ", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME) / 1000, " k triangles")
	RenderingServer.render_loop_enabled = true


func verifie_tout() -> void:
	pass
