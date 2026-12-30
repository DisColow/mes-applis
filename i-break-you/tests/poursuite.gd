extends Node
## Essais de la course-poursuite (voir scripts/poursuite.gd), lancés par essai.gd :
##   poursuite            un robot va au bout sans se faire croquer, puis traîne exprès, tombe dans le ravin, recommence, quitte ;
##   poursuite-mesure ADRESSE  compte ses défaites selon son adresse, de 0 à 1 ;
##   captures-poursuite   refait ses images.

var essai: Node
var bilan := {}
var pres := 99.0  ## Le plus près qu'elle soit passée depuis `suis`.
var journal := false


func ui() -> Interface:
	return essai.principal.interface


func t() -> TerrainPoursuite:
	return essai.monde() as TerrainPoursuite


func charge(vite := true) -> TerrainPoursuite:
	get_tree().paused = false
	ui()._ferme_popup(false)
	essai.principal._change_monde(TerrainPoursuite.new())
	await t().peuple()
	ui().en_partie()
	ui()._menu.visible = false
	t().sans_arret = true
	bilan = {}
	t().termine.connect(func(x: Dictionary) -> void: bilan = x)
	t().commence(0, vite)
	return t()


## Un pouce raisonnable : il vise le bon chemin quinze mètres plus loin, saute les troncs, garde le turbo pour les mauvais moments.
func conduis(adroit := 1.0) -> void:
	var m := t()
	var h := m.heros
	if m.etape != TerrainPoursuite.E.FUITE:
		h.entree = Vector2.ZERO
		h.planche.veut_bondir = false
		h.planche.veut_turbo = false
		return
	var s := -h.position.z
	var loin := 9.0 + 0.35 * h.velocity.length()
	var but := Poursuite.point(s + loin, Poursuite.chemin(s + loin) * adroit)
	var cap := atan2(-(but.x - h.position.x), -(but.z - h.position.z))
	var tort := angle_difference(h._cap, cap)
	h.entree = Vector2(clampf(-tort * 4.0, -1.0, 1.0) * h.planche.miroir if absf(tort) > 0.04 else 0.0, 0)
	h.planche.veut_turbo = (m.ecart_bete() < 14.0 or s > 2340.0) and h.planche.turbo > 0.05
	var saute := false
	for e in m.poses:
		if e.genre == "tronc" and not e.abime and e.s > s + 9.0 and e.s < s + 24.0:
			saute = true
	h.planche.veut_bondir = saute


## Conduit jusqu'à cette condition. Rend faux si ça n'arrive pas.
func suis(jusque: Callable, max_s: float, adroit := 1.0) -> bool:
	pres = 99.0
	for k in int(max_s * 60.0):
		if jusque.call():
			return true
		conduis(adroit)
		if t().etape == TerrainPoursuite.E.FUITE:
			pres = minf(pres, t().ecart_bete())
		if journal and k % 60 == 0:
			var h := t().heros
			print("t%5.1f s%6.0f d%5.1f y%5.1f v%5.1f ecart%5.1f croque %d turbo %.2f troncon %d etape %d" % [k / 60.0, -h.position.z, Poursuite.ecart(h.position), h.position.y, h.velocity.length(), t().ecart_bete(), t().croques, h.planche.turbo, t().troncon, t().etape])
		await essai.images(1)
	return jusque.call()


func duel() -> void:
	for k in 60 * 20:
		if t().etape != TerrainPoursuite.E.DUEL:
			break
		var h := t().heros
		var v := t()._museau() - h.position
		h.tourne_vers(Vector3(v.x, 0, v.z).normalized())
		h.entree = Vector2(0, -1) if v.length() > 5.5 else Vector2.ZERO
		t().camera.lacet = atan2(-v.x, -v.z)
		h.bouton_frappe = v.length() < 7.0 and k % 40 < 4
		await essai.images(1)
	t().heros.entree = Vector2.ZERO
	t().heros.bouton_frappe = false


func doigt(p: Vector2, appuie: bool, index := 0) -> void:
	var e := InputEventScreenTouch.new()
	e.index = index
	e.position = p
	e.pressed = appuie
	ui()._input(e)
	await essai.images(10)


## Les vrais boutons, au doigt, y compris pendant que ses dents couvrent l'écran.
func doigts() -> void:
	var h := t().heros
	h.entree = Vector2.ZERO
	await doigt(ui()._pos_vire(1), true)
	essai.verifie(t().etape == TerrainPoursuite.E.FUITE and h.entree.x > 0.5, "la flèche de droite tourne à droite")
	await doigt(ui()._pos_pouce(), true, 1)
	await doigt(ui().poursuite._pos_turbo(), true, 2)
	essai.verifie(h.planche.veut_bondir and h.planche.veut_turbo, "SAUT et TURBO répondent ensemble")
	t()._se_fait_croquer()
	for k in 3:
		await doigt(Vector2.ZERO, false, k)
	await essai.images(90)
	essai.verifie(t().etape == TerrainPoursuite.E.FUITE and h.entree.x == 0.0 and not h.planche.veut_turbo and not h.planche.veut_bondir, "lever les doigts pendant qu'il est croqué ne coince rien")
	await doigt(ui()._pos_pause(), true)
	essai.verifie(get_tree().paused and ui()._popup != null, "la pause s'ouvre")
	var avant := t()
	ui().poursuite.part(true)
	for k in 900:
		await essai.images(1)
		if t() != avant and t().chrono > 0.5:
			break
	essai.verifie(t().croques == 0 and t().etape == TerrainPoursuite.E.FUITE, "« Recommencer » relance la course, sans le film")


func joue() -> void:
	journal = "journal" in OS.get_cmdline_user_args()
	Jeu.records.clear()
	var m := await charge(false)
	essai.verifie(m.etape == TerrainPoursuite.E.FILM and m.heros.fige, "le film commence")
	await suis(func() -> bool: return m.etape == TerrainPoursuite.E.FUITE, 8.0)
	essai.verifie(m.heros.mains_vides and m.heros.planche.active, "elle a mangé sa masse, il part en planche")
	var fini := await suis(func() -> bool: return m.etape == TerrainPoursuite.E.DUEL, 220.0)
	essai.verifie(fini, "le robot arrive de l'autre côté du ravin")
	essai.verifie(m.croques <= 1, "en suivant les pièces, il s'en sort (croqué %d fois, au plus près %.0f m, %.0f s)" % [m.croques, pres, m.chrono])
	essai.verifie(m.ramassees > m.pieces_.size() * 0.6, "il ramasse les pièces (%d sur %d)" % [m.ramassees, m.pieces_.size()])
	essai.verifie(m.blocs_casses > 500, "elle a rasé le décor (%d blocs)" % m.blocs_casses)
	await duel()
	essai.verifie(m.coups == 3 and not m.heros.mains_vides, "trois coups, et la masse est revenue")
	for k in 60:
		if not bilan.is_empty():
			break
		await essai.images(10)
	essai.verifie(not bilan.is_empty() and Poursuite.medaille() >= 2, "le bilan s'affiche, avec sa médaille")
	# Celui qui ne bouge pas se fait croquer, et repart entier.
	m = await charge()
	m.heros.position = Poursuite.point(560.0) + Vector3.UP
	m.s_bete = 526.0
	await suis(func() -> bool: return m.troncon == 1, 3.0)
	for k in 200:
		await suis(func() -> bool: return m.etape == TerrainPoursuite.E.CROQUE, 0.1)
		if m.etape == TerrainPoursuite.E.CROQUE:
			break
		m.heros.velocity *= 0.5
	essai.verifie(m.croques == 1, "qui traîne se fait croquer")
	await essai.images(50)
	essai.verifie(absf(-m.heros.position.z - 546.0) < 6.0 and m.ecart_bete() > 25.0, "et repart au début du village")
	var neufs := m.batiments.filter(func(b: Batiment) -> bool: return -b.position.z > 560.0 and b.restants < b.total).size()
	essai.verifie(neufs == 0 and m.batiments.size() > 40, "le village est remis debout")
	# Le ravin.
	await suis(func() -> bool: return m.etape == TerrainPoursuite.E.FUITE, 3.0)
	m.heros.position = Poursuite.point(2425.0) + Vector3.UP * 20.0
	m.heros.velocity = Vector3.ZERO
	await suis(func() -> bool: return m.croques == 2, 4.0)
	essai.verifie(m.croques == 2 and m.troncon == 5, "tomber dans le ravin compte aussi")
	await essai.images(100)
	await doigts()
	essai.principal._sort_du_defi()
	await essai.images(200)
	essai.verifie(not essai.monde() is TerrainPoursuite and ui()._menu.visible, "retour au menu")


## poursuite-mesure [adresse] : la course d'un pouce plus ou moins adroit (1 suit les pièces, 0 reste au milieu), pour régler la difficulté.
func mesure() -> void:
	RenderingServer.render_loop_enabled = false
	var args := OS.get_cmdline_user_args()
	var adroit := float(args[1]) if args.size() > 1 else 0.0
	var m := await charge()
	m.croque_.connect(func() -> void: print("croqué à %d m" % int(-m.heros.position.z)))
	var fini := await suis(func() -> bool: return m.etape == TerrainPoursuite.E.DUEL, 500.0, adroit)
	print("adresse %.1f : %s, croqué %d fois, %.0f s, %d pièces" % [adroit, "arrivé" if fini else "PAS arrivé", m.croques, m.chrono, m.ramassees])


## captures-poursuite [film|un|deux|trois|quatre] [dossier] : en morceaux, pour les refaire en même temps.
## Le jeu tourne sans dessiner entre deux images : à lancer avec --fixed-fps 60, et sans particules sur la carte graphique.
func captures() -> void:
	RenderingServer.render_loop_enabled = false
	var args := OS.get_cmdline_user_args()
	var dossier: String = args[2] if args.size() > 2 else "/tmp"
	var quoi: String = args[1] if args.size() > 1 else "film"
	var m := await charge(quoi != "film")
	if quoi == "film":
		for p: Array in [[0.95, "film"], [1.1, "film-2"], [1.3, "film-3"], [0.8, "film-4"]]:
			await essai.images(int(p[0] * 60))
			await essai.photo("%s/p-%s" % [dossier, p[1]])
		return
	var plan: Array = {"un": [0.0, [[90.0, "campagne"], [240.0, "campagne-2"], [420.0, "campagne-3"], [548.0, "tour"], [600.0, "village"], [700.0, "village-2"]]],
		"deux": [980.0, [[1080.0, "foret"], [1150.0, "foret-2"], [1220.0, "foret-3"]]],
		"trois": [1500.0, [[1580.0, "zone-grise"], [1700.0, "zone-grise-2"], [1800.0, "zone-grise-3"], [2020.0, "canyon"], [2180.0, "canyon-2"]]],
		"quatre": [2235.0, [[2360.0, "elan"], [2424.0, "saut"]]]}[quoi]
	if plan[0] > 0.0:
		m.reprise = plan[0] + 6.0
		m._suivant = 0
		m._reprends_ici()
		m._pars()
	for x: Array in plan[1]:
		await suis(func() -> bool: return -m.heros.position.z > x[0], 60.0)
		await essai.photo("%s/p-%s" % [dossier, x[1]])
		print("%d dessins, %d triangles" % [Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME), Performance.get_monitor(Performance.RENDER_TOTAL_PRIMITIVES_IN_FRAME)])
	if quoi == "deux":
		m._se_fait_croquer()
		await essai.images(18)
		await essai.photo(dossier + "/p-croque")
	if quoi != "quatre":
		return
	await suis(func() -> bool: return m.etape == TerrainPoursuite.E.SAUT and m.t > 1.6, 20.0)
	await essai.photo(dossier + "/p-elle-saute")
	await suis(func() -> bool: return m.etape == TerrainPoursuite.E.DUEL, 9.0)
	await essai.images(50)
	await essai.photo(dossier + "/p-duel")
	await duel()
	await essai.images(60)
	await essai.photo(dossier + "/p-chute")
	await essai.images(100)
	await essai.photo(dossier + "/p-boum")
	await essai.images(300)
	await essai.photo(dossier + "/p-bilan")
