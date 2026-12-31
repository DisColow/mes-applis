extends Node
## La recherche : ce qui attire NORMA, combien de renforts viennent, et surtout qu'on retrouve la paix sans peine.

var essai: Node


func verifie(ok: bool, quoi: String) -> void:
	essai.verifie(ok, quoi)


## Une partie neuve à ce niveau, sans aucun ennemi, le héros posé là.
func _neuf(niveau: int, x: float, z: float) -> Monde:
	await essai.principal._recommencer(false)
	await essai.images(20)
	essai.principal.interface._menu.visible = false
	essai.principal.interface._hud.visible = true
	essai.principal.interface._touches = true  # Sans ça, l'absence de clavier lâcherait le manche.
	var m: Monde = essai.monde()
	m.barrages.ouvre_tout()
	m.commence(niveau)
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.heros.carrure.points = 0
	m._magasin_dit = true
	_pose(x, z)
	await essai.images(10)
	return m


func _pose(x: float, z: float) -> void:
	var h: Heros = essai.monde().heros
	h.position = essai.au_sol(x, z)
	h.velocity = Vector3.ZERO
	h.entree = Vector2.ZERO


## Il ne meurt pas pendant qu'on regarde.
func _attend(n: int, fini := Callable()) -> int:
	for i in n:
		if fini.is_valid() and fini.call():
			return i
		essai.monde().heros.vie = 100.0
		await essai.images(1)
	return n


func _rase(b: Batiment) -> void:
	essai.monde().frappe_zone(b.position + Vector3.UP * 3, 9.0, 99999.0, Vector3.LEFT * 4)
	await essai.images(4)


func _de_norma(m: Monde, nom: String) -> Array:
	return m.batiments.filter(func(b: Batiment) -> bool: return b.nom == nom and not b.detruit)


func joue() -> void:
	# Chez les habitants, NORMA s'en moque.
	var m: Monde = await _neuf(5, 0, -20)
	var r := m.recherche
	await _rase(m.batiments[0])
	verifie(r.etat == Recherche.Etat.CALME and r.etoiles == 0, "casser chez les habitants n'alerte pas NORMA")
	await _attend(60 * 20)
	verifie(m.ennemis.is_empty(), "et sans rien casser, personne ne vient")
	# Une baraque : une étoile, puis une seule petite vague.
	_pose(0, -40)
	await _rase(_de_norma(m, "la baraque de NORMA")[0])
	verifie(r.etoiles == 1 and r.etat == Recherche.Etat.VU, "une baraque rasée : une étoile")
	# Il s'en va tout de suite : tout s'arrête avant la première vague.
	_pose(0, -10)
	var n := await _attend(60 * 20, func() -> bool: return r.etat == Recherche.Etat.CALME)
	verifie(n < 60 * 9 and m.ennemis.is_empty(), "s'il file, la paix revient en %.1f s, sans une seule vague" % (n / 60.0))
	# Il reste planté là : les renforts tombent.
	await _rase(_de_norma(m, "la baraque de NORMA")[0])
	_pose(0, -40)
	r.lieu = m.heros.position
	await _attend(60 * 6)
	var venus := m.ennemis.size()
	verifie(venus == 2 and m.ennemis.all(func(e: Ennemi) -> bool: return e.renfort), "une étoile : %d parachutistes" % venus)
	await _attend(60 * 12)
	verifie(r.etat == Recherche.Etat.VU and m.ennemis.size() == venus, "posés, ils le voient, et pas d'autre vague sans nouveau dégât")
	# On démonte les renforts : c'est aussi la paix.
	for e: Ennemi in m.ennemis.duplicate():
		e.encaisse(999.0, Vector3.UP * 5)
	verifie(r.etoiles == 1 and r.vagues == 0, "les démonter n'en appelle pas d'autres")
	n = await _attend(60 * 20, func() -> bool: return r.etat == Recherche.Etat.CALME)
	verifie(n < 60 * 9, "tous démontés : la paix en %.1f s" % (n / 60.0))
	# Le mur.
	m = await _neuf(12, 0, -120)
	r = m.recherche
	var h := m.heros
	for k in 3:
		r.degat(1.0)
	verifie(r.etoiles == 2, "au niveau 12, deux étoiles")
	r.degat(20.0)
	verifie(r.etoiles == 2 and r.vagues <= Recherche.EN_ATTENTE, "mais jamais trois avant le niveau 20, et %d vagues en réserve au plus" % Recherche.EN_ATTENTE)
	r.vagues = 0
	var mur: Batiment = _de_norma(m, "l'agence de NORMA")[0]
	var loin: float = mur.taille.z * mur.cote * 0.5
	m.ajoute_ennemi(mur.position + Vector3(0, 0.1, -loin - 10.0), 0)
	var e: Ennemi = m.ennemis[-1]
	h.position = mur.position + Vector3(0, 0.1, -loin - 4.0)
	await _attend(120, func() -> bool: return e.en_vue)
	verifie(e.en_vue and r.etat == Recherche.Etat.VU, "face à face, il le voit")
	h.position = mur.position + Vector3(0, 0.1, loin + 2.0)
	n = await _attend(60 * 20, func() -> bool:
		h.position = mur.position + Vector3(0, 0.1, -loin - 2.0) if e.position.z > mur.position.z else mur.position + Vector3(0, 0.1, loin + 2.0)
		return r.etat == Recherche.Etat.CALME)
	verifie(r.etat == Recherche.Etat.CALME and n < 60 * 14, "derrière un immeuble, la paix en %.1f s" % (n / 60.0))
	verifie(not e._alerte and e.distrait > 0.0, "et le garde a tout oublié")
	# Le carton : pas sous leur nez, mais dès qu'ils ne regardent pas.
	m = await _neuf(12, 0, -112)
	r = m.recherche
	h = m.heros
	m.ajoute_ennemi(essai.au_sol(0, -120), 0)
	e = m.ennemis[-1]
	r.degat(1.0)
	r.vagues = 0
	await _attend(30)
	h.carton.bascule()
	verifie(not h.carton.actif, "pas de carton à 8 m d'un automate qui regarde")
	e.set_physics_process(false)
	e.position = essai.au_sol(0, -132)
	await _attend(20)
	h.carton.bascule()
	verifie(h.carton.actif, "à 20 m, il l'enfile")
	e.set_physics_process(true)
	await _attend(30)
	verifie(r.cache and not h._modele.visible, "on ne voit plus que le carton")
	var tirs := m.projectiles._tous.size()
	n = await _attend(60 * 20, func() -> bool: return r.etat == Recherche.Etat.CALME)
	verifie(n < 60 * 4, "sous le carton, la paix en %.1f s" % ((n + 50) / 60.0))
	await _attend(120)
	verifie(m.projectiles._tous.size() <= tirs, "et plus personne ne tire")
	var avant := h.position
	h.entree = Vector2(0, -1)
	m.camera.lacet = PI
	await _attend(60)
	verifie(h.carton.actif and h.position.distance_to(avant) > 1.5 and h.position.distance_to(avant) < 5.0, "il avance à petits pas (%.1f m en une seconde)" % h.position.distance_to(avant))
	e.position = h.position + Vector3(0, 0, -3.0)
	h.entree = Vector2.ZERO
	await _attend(120)
	verifie(h.carton.actif, "immobile, même à 3 m, c'est un carton")
	e.set_physics_process(false)  # Sinon il flâne, parfois trop loin.
	e.position = h.position + Vector3(0, 0, -2.5)
	h.entree = Vector2(1, 0)
	await _attend(120, func() -> bool: return not h.carton.actif)
	h.entree = Vector2.ZERO
	verifie(not h.carton.actif and h._modele.visible, "mais un carton qui marche sous son nez se fait remarquer")
	await _attend(60)
	m.retire_ennemi(e)
	await _attend(60)
	h.carton.bascule()
	verifie(h.carton.actif, "il peut le remettre")
	h.bouton_frappe = true
	await _attend(4)
	h.bouton_frappe = false
	verifie(not h.carton.actif, "taper le fait sortir")
	# Les renforts rentrent chez eux.
	m = await _neuf(23, 0, -190)
	r = m.recherche
	h = m.heros
	r.degat(6.0)
	verifie(r.etoiles == 3, "au niveau 23, trois étoiles")
	r._vague_t = 0.1
	await _attend(60 * 9)
	venus = m.ennemis.size()
	verifie(venus >= 3, "de plus grosses vagues : %d automates" % venus)
	_pose(0, -40)
	n = await _attend(60 * 25, func() -> bool: return r.etat == Recherche.Etat.CALME)
	verifie(n < 60 * 11 and m.ennemis.all(func(x: Ennemi) -> bool: return x.rentre), "parti en courant : la paix en %.1f s, et ils remontent" % (n / 60.0))
	await _attend(60 * 7)
	verifie(m.ennemis.is_empty(), "le ciel les a repris")
	# Sous l'eau.
	r.degat(1.0)
	h.nage.plonge = true
	verifie(r.bien_cache(), "sous l'eau, il est caché")
	h.nage.plonge = false
	# Dans un camp, c'est la sirène qui décide.
	m = await _neuf(12, 0, -20)
	r = m.recherche
	h = m.heros
	var c := m.camps.liste[1]
	h.position = c.ou(0.0, 4.0) + Vector3.UP * 0.1
	await _attend(20)
	await _rase(c.batiments[0])
	verifie(r.etoiles >= 1 and r.vagues == 0, "dans un camp : des étoiles, mais aucune vague en plus de la sirène")
	await essai._casse_camp(c)
	await _attend(30)
	verifie(c.etat == Camp.Etat.LIBRE and r.etat == Recherche.Etat.CALME, "camp libéré : la paix aussitôt")
	h.position = c.ou(0.0, 6.0) + Vector3.UP * 0.1
	verifie(r.bien_cache(), "et c'est une cachette")
	# Il ne traîne rien d'une partie à l'autre, ni en livraison.
	m = await _neuf(12, 0, -120)
	m.recherche.degat(3.0)
	m.livraisons.active = 0
	await _attend(3)
	verifie(m.recherche.etat == Recherche.Etat.CALME, "personne ne cherche un livreur")
	m.livraisons.active = -1


func captures() -> void:
	RenderingServer.render_loop_enabled = false  # Il faut --fixed-fps ; photo() le rallume le temps d'une image.
	var m: Monde = await _neuf(23, 0, -108)
	var r := m.recherche
	var h := m.heros
	h.competences.points = 0
	var ui: Interface = essai.principal.interface
	await essai.place(0, -108, Vector3(0, 0, -1), 23)
	h.carrure.points = 0
	ui._messages.clear()
	r.degat(6.0)
	r._vague_t = 0.1
	r.lieu = essai.au_sol(0, -124)
	await _attend(110)
	m.camera.tangage = 0.02
	await _attend(20)
	await essai.photo("recherche-renforts")
	await _attend(60 * 6)
	m.camera.tangage = -0.2
	r.vagues = 0
	for e: Ennemi in m.ennemis.duplicate():
		if e.position.distance_to(h.position) < 13.0:
			m.retire_ennemi(e)
	h.carton.bascule()
	print("  carton : ", h.carton.actif)
	m.camera.lacet = 0.5
	await _attend(70)
	h.entree = Vector2(0.4, 0.6)
	await _attend(25)
	await essai.photo("recherche-carton-marche")
	h.entree = Vector2.ZERO
	await _attend(60 * 6, func() -> bool: return r.etat == Recherche.Etat.CALME)
	await _attend(70)
	m.camera.tangage = 0.02
	await _attend(10)
	await essai.photo("recherche-paix")
	h.carton.sort()
	await _attend(8)
	await essai.photo("/tmp/s/sort")
