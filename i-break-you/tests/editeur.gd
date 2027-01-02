extends Node
## Les essais de l'éditeur de mapmonde, lancés par essai.gd :
##   editeur           retouche tout ce qui peut l'être, enregistre, puis compare le vrai jeu à ce que montrait l'éditeur ;
##   mondes            crée une zone, la relie, y voyage, y reprend une partie, retouche Chutt ; captures-mondes refait ses images ;
##   captures-editeur  refait ses images (il faut un écran).
##   captures-editeur-eau  seulement celles de l'outil Eau.

const DOSSIER := "user://essai-editeur"

var essai: Node
var ed: Editeur


func ouvre() -> void:
	if DirAccess.dir_exists_absolute(DOSSIER + "/anciennes"):
		for f in DirAccess.get_files_at(DOSSIER + "/anciennes"):
			DirAccess.remove_absolute(DOSSIER + "/anciennes/" + f)
	for f: String in ["monde.json", "monde.json.abimee"]:
		DirAccess.remove_absolute(DOSSIER + "/" + f)
	Editeur.dossier = DOSSIER
	var p: Node = essai.principal
	p.interface.queue_free()
	p.monde.queue_free()
	p.interface = null
	p.monde = null
	await essai.images(3)
	ed = Editeur.new()
	p.add_child(ed)
	await essai.images(3)


func chose(genre: String, quoi: String, pres: Vector2) -> Editeur.Chose:
	var mieux: Editeur.Chose
	var loin := INF
	for c in ed.choses:
		if c.genre == genre and (quoi == "" or c.quoi == quoi) and not ed.enlevee(c):
			var p := ed.place(c)
			var d := Vector2(p[0], p[1]).distance_to(pres)
			if d < loin:
				loin = d
				mieux = c
	return mieux


func prends(c: Editeur.Chose) -> void:
	ed.choix.assign([c])


## Tire ce qui est pris jusqu'ici, comme à la souris. Vrai si l'éditeur a accepté.
func tire(vers: Vector2) -> bool:
	var avant := ed._annules.size()
	var p := ed.place(ed.choix[0])
	ed._places = {}
	for c in ed.choix:
		ed._places[ed.choses.find(c)] = ed.place(c)
	ed._depart = Vector3(p[0], 0, p[1])
	ed._sol = Vector3(vers.x, 0, vers.y)
	ed._depart_ecran = Vector2.ZERO
	ed._souris = Vector2(100, 100)
	ed._tire = "deplace"
	ed._relache()
	return ed._annules.size() > avant


func pose(genre: String, quoi: String, ou: Vector2, rot := 0.0) -> Editeur.Chose:
	ed.prend_modele(genre, quoi)
	ed._rot = rot
	ed.modele.rot = rot
	ed._sol = Vector3(ou.x, 0, ou.y)
	var n := ed.choses.size()
	ed._pose_modele()
	ed.modele = {}
	ed._lache_fantome()
	return ed.choses[-1] if ed.choses.size() > n else null


func trait_(o: Editeur.Outil, ou: Vector2, secondes := 0.5) -> void:
	ed.outil = o
	ed._commence()
	ed._trait_change = false
	ed._sol = Vector3(ou.x, 0, ou.y)
	ed._palier = ed.monde.hauteur(ou.x, ou.y)
	ed._tire = "pinceau"
	for k in int(secondes * 10):
		match o:
			Editeur.Outil.RELIEF: ed._sculpte(0.1)
			Editeur.Outil.PEINDRE: ed._peins()
			Editeur.Outil.FORET: ed._plante(0.1)
	ed._relache()
	ed.outil = Editeur.Outil.CHOISIR


## Toutes sortes de retouches, dans les deux parties de la carte.
func retouche() -> void:
	prends(chose("batiment", "", Vector2(24, -11)))
	essai.verifie(tire(Vector2(27, -6)), "une maison se déplace")
	prends(chose("batiment", "", Vector2(-22, -22)))
	essai.verifie(tire(Vector2(260, -70)), "une maison déménage dans la Grande Plaine")
	ed.tourne()
	essai.verifie(ed.choix[0].noeud.taille.x == 5 and ed.choix[0].noeud.taille.z == 7, "un bâtiment tourne d'un quart de tour")
	prends(chose("batiment", "", Vector2(-13, -46)))
	ed.supprime()
	essai.verifie(ed.carte.enleve.size() == 1, "un immeuble s'enlève")
	prends(chose("objet", "citadine", Vector2(0, -90)))
	tire(Vector2(20, 5))
	ed.tourne()
	prends(chose("objet", "caisse", Vector2(0, -20)))
	ed.supprime()
	prends(chose("ennemi", "0", Vector2(7, -88)))
	tire(Vector2(-10, 4))
	prends(chose("foret", "", Vector2(365, -148)))
	tire(Vector2(300, -60))
	prends(chose("foret", "", Vector2(365, -148)))
	ed.supprime()
	var m := pose("batiment", "brique", Vector2(-22, 14), PI / 2)
	essai.verifie(m != null and m.noeud.taille.x == 6, "une maison neuve se pose, tournée")
	ed.regle(m, "h", 6)
	ed.regle(m, "mur", Color("338cc7"))
	essai.verifie(m.noeud.taille.y > 6 and m.ajout.h == 6, "elle gagne des étages")
	pose("batiment", "beton", Vector2(300, -20))
	prends(chose("metier", "eglise", Vector2(-37, -19)))
	essai.verifie(tire(Vector2(-37, -36)), "l'église se déplace")
	prends(chose("metier", "station", Vector2(37, -55)))
	ed.supprime()
	prends(chose("metier", "garage", Vector2(42, -14)))
	ed.tourne(2.0)
	var h := pose("metier", "hopital", Vector2(330, -100), PI / 2)
	essai.verifie(h != null and ed.emprise(h) == Vector2i(8, 17), "un hôpital se pose dans la Grande Plaine")
	ed.regle(pose("objet", "agglo", Vector2(5, 9), 0.4), "dessus", "CHEZ PO")
	pose("ennemi", "2", Vector2(30, 6))
	ed._rng.seed = 5
	trait_(Editeur.Outil.FORET, Vector2(330, -40), 3.0)
	trait_(Editeur.Outil.FORET, Vector2(-40, 0), 1.0)
	ed.pinceau = Editeur.Pinceau.MONTER
	trait_(Editeur.Outil.RELIEF, Vector2(-42, -95), 1.0)
	trait_(Editeur.Outil.RELIEF, Vector2(230, -60), 1.0)
	ed.pinceau = Editeur.Pinceau.LISSER
	trait_(Editeur.Outil.RELIEF, Vector2(230, -60))
	ed.couleur = 5
	trait_(Editeur.Outil.PEINDRE, Vector2(-20, 5))
	trait_(Editeur.Outil.PEINDRE, Vector2(250, -40))
	eaux()
	ed.choix.clear()


## Dessine une rivière, comme à la souris.
func riviere(pts: Array) -> Editeur.Chose:
	ed.prend_outil(Editeur.Outil.EAU)
	ed.prend_modele("eau", "riviere")
	var n := ed.choses.size()
	ed._cours = PackedVector2Array()
	ed._pas_cours = 8.0
	ed._tire = "riviere"
	for k in pts.size() - 1:
		for i in 12:
			var p: Vector2 = pts[k].lerp(pts[k + 1], i / 11.0)
			ed._sol = Vector3(p.x, 0, p.y)
			ed._trace_riviere()
	ed._relache()
	ed.modele = {}
	ed.prend_outil(Editeur.Outil.CHOISIR)
	return ed.choses[-1] if ed.choses.size() > n else null


## Les rivières et les lacs : on en pose, on en règle, on en bouge, on en enlève.
func eaux() -> void:
	var v := func(ok: bool, quoi: String) -> void: essai.verifie(ok, quoi)
	var eau := ed.monde.eau
	var lac := pose("eau", "lac", Vector2(180, 40))
	v.call(lac != null and lac in ed.choix and eau.profondeur(180, 40) > 2.0, "un lac se pose et creuse son lit")
	v.call(eau.surface(200, 40) == Eau.SEC, "il s'arrête à sa rive")
	ed.regle(lac, "rx", 26.0)
	ed.regle(lac, "prof", 6.0)
	v.call(eau.surface(200, 40) != Eau.SEC and eau.profondeur(180, 40) > 4.5, "il s'agrandit et s'approfondit")
	var haut := eau.surface(180, 40)
	ed.regle(lac, "monte", -1.5)
	v.call(absf(eau.surface(180, 40) - haut + 1.5) < 0.05, "son niveau se règle")
	var r := riviere([Vector2(250, -12), Vector2(232, 12), Vector2(210, 34), Vector2(182, 40)])
	v.call(r != null and r.ajout.pts.size() >= 12 and eau.surface(232, 12) != Eau.SEC, "une rivière se dessine à la souris")
	# Du bout le plus haut au plus bas : dans le carton, sans la crête du bord, c'est le lac qui est en bas.
	var niv := [eau.surface(180, 40), eau.surface(210, 34), eau.surface(232, 12), eau.surface(248, -9)]
	print("niveaux de la rivière, du lac à l'autre bout : ", niv)
	var descend := range(3).all(func(k: int) -> bool: return niv[k] >= niv[k + 1] - 0.05)
	var monte := range(3).all(func(k: int) -> bool: return niv[k] <= niv[k + 1] + 0.05)
	v.call(not Eau.SEC in niv and (descend or monte), "reliée au lac, elle descend toujours dans le même sens, même dessinée à l'envers")
	v.call(riviere([Vector2(330, 0), Vector2(333, 0)]) == null, "un simple clic ne fait pas une rivière")
	ed._sol = Vector3(232, 0, 12)
	v.call(Eau.dedans(ed.eau_de(r), Vector2(232, 12)) and ed.nom_de(r) == "Rivière", "on la reprend en cliquant dans l'eau")
	var n := ed.carte.ajoute.size()
	prends(lac)
	ed.supprime()
	v.call(not eau.corps.any(func(c: Dictionary) -> bool: return c.quoi == "lac"), "un lac s'enlève")
	ed.annule()
	v.call(ed.carte.ajoute.size() == n and eau.surface(180, 40) != Eau.SEC, "et ça s'annule")
	ed._refait_eau()
	v.call(eau.coffres.filter(func(c: Dictionary) -> bool: return not c.has("cascade")).size() == 1, "chaque lac a son coffre")
	var chute := pose("eau", "cascade", Vector2(205, -120), 0.5)
	v.call(chute != null and ed.nom_de(chute) == "Cascade" and eau.surface(207, -115) != Eau.SEC, "une cascade se pose, avec son bassin")
	ed.regle(chute, "h", 18.0)
	ed.regle(chute, "l", 12.0)
	ed._refait_eau()
	v.call(eau.cascades.any(func(c: Cascade) -> bool: return c.haut == 18.0 and c.large == 12.0), "sa taille se règle")
	var cap: float = ed.place(chute)[2]
	prends(chute)
	ed.tourne()
	ed._refait_eau()
	v.call(absf(angle_difference(ed.place(ed.choix[0])[2], cap + PI / 12)) < 0.01 and eau.cascades.size() == 1, "elle se tourne")
	# Le portail du jeu vers la vallée.
	var la: Editeur.Chose = ed.choses.filter(func(c: Editeur.Chose) -> bool: return c.genre == "portail" and c.ajout == null)[0]
	v.call(ed.nom_de(la) == "Portail : Vallée des cascades", "le portail du jeu dit où il mène")
	prends(la)
	v.call(tire(Vector2(-40, 8)) and ed.carte.bouge.has(la.cle), "il se déplace")


## Ce que montre un monde : de quoi en comparer deux.
static func releve(m: Monde) -> Dictionary:
	return {"sol": m.sol._base.duplicate(), "plaine": m.plaine._h.duplicate()}


static func ecart(a: PackedFloat32Array, b: PackedFloat32Array) -> float:
	var e := 0.0
	for k in a.size():
		e = maxf(e, absf(a[k] - b[k]))
	return e


## Côté téléphone : « Ma carte » reçoit celle du PC, le monde se refait, puis on revient à celle du jeu.
func telephone() -> void:
	var p: Node = essai.principal
	var ui: Interface = p.interface
	var c := Carte.new()
	c.bouge[Carte.cle("batiment", -25, -7)] = [-20.0, 0.0, 0.0, 5.0, 5.0]
	c.date = 1767000000.0
	Carte.oublie_recue()
	Carte.permise = true
	ui._popup_carte()
	await essai.images(5)
	essai.verifie(ui._popup != null, "« Ma carte » s'ouvre au menu")
	var pc := Partage.new()
	essai.add_child(pc)
	pc.donne(c)
	ui.ou_crier = PackedStringArray(["127.0.0.1"])
	ui._recois_carte()
	for k in 200:
		await essai.images(1)
		OS.delay_msec(4)
		if Carte.recue():
			break
	await essai.images(90)
	pc.queue_free()
	var la := func() -> bool: return p.monde.batiments.any(func(b: Batiment) -> bool: return Vector2(b.position.x, b.position.z).distance_to(Vector2(-20, 0)) < 0.1)
	essai.verifie(Carte.recue() and la.call(), "la carte reçue du PC est dans le monde du téléphone")
	essai.verifie(ui._popup != null and ui._menu.visible, "et le menu le dit")
	var vieille := Carte.new()
	vieille.date = 100.0
	var officielle := Carte.new()
	officielle.date = 200.0
	essai.verifie(Carte.choisis(vieille, officielle) == officielle, "un monde officiel plus récent passe devant une vieille carte reçue")
	vieille.contre = 200.0
	essai.verifie(Carte.choisis(Carte.lis(vieille.en_texte()), officielle) != officielle and Carte.choisis(c, officielle) == c, "une carte reçue exprès ou plus récente reste")
	Carte.oublie_recue()
	ui._carte_changee("", "")
	await essai.images(90)
	essai.verifie(not la.call(), "« Remettre la carte du jeu » la retire")
	ui._ferme_popup(false)
	Carte.permise = false
	Carte.relis()


func joue() -> void:
	var v := func(ok: bool, quoi: String) -> void: essai.verifie(ok, quoi)
	await telephone()
	await ouvre()
	var neuf := releve(ed.monde)
	v.call(ed.choses.size() > 500 and ed.carte.vide(), "l'éditeur s'ouvre sur le monde d'origine (%d choses à prendre)" % ed.choses.size())
	# Ce qui est refusé.
	prends(chose("batiment", "", Vector2(0, -136)))
	ed.supprime()
	v.call(ed.carte.vide(), "l'antenne du village ne s'enlève pas")
	prends(chose("batiment", "", Vector2(24, -11)))
	v.call(not tire(Vector2(-22, -22)) and not tire(Vector2(990, -500)) and not tire(Vector2(55, -40)) and ed.carte.vide(), "pas de bâtiment sur un autre, hors de la carte ou sur un barrage")
	var ici := func(x: float, z: float, demi: float) -> bool: return ed.monde.refus_ici(x, z, demi) == ""
	v.call(ici.call(-30, 75, 4.0) and ici.call(-120, -200, 0.0) and not ici.call(-160, 20, 0.0) and not ici.call(-100, -40, 0.0), "on pose aussi autour du hameau, jusqu'aux parois")
	trait_(Editeur.Outil.RELIEF, Vector2(189, -29))
	v.call(ed.carte.vide(), "le sol d'un camp ne se creuse pas")
	# Une caisse explosive suit son bâtiment.
	var bati := chose("batiment", "", Vector2(14, -118))
	var caisse: Editeur.Chose = ed.choses.filter(func(c: Editeur.Chose) -> bool: return c.suit != null)[0]
	var avant := ed.place(caisse)
	var p := ed.place(caisse.suit)
	prends(caisse.suit)
	v.call(tire(Vector2(p[0], p[1] - 1.0)) and absf(ed.place(caisse)[1] - avant[1] + 1.0) < 0.01, "une caisse explosive suit son bâtiment")
	ed.annule()
	v.call(bati != null and ed.carte.vide() and ed.peut_refaire(), "annuler remet la carte d'avant")

	await foret()
	bazar()
	retouche()
	var depuis := Time.get_ticks_msec()
	ed._refait_sol()
	print("replats et relief recalculés en %d ms" % (Time.get_ticks_msec() - depuis))
	v.call(ed.enregistre(), "la carte s'enregistre")
	var vu := releve(ed.monde)
	v.call(ecart(vu.sol, neuf.sol) > 5.0 and ecart(vu.plaine, neuf.plaine) > 3.0, "le relief a bien changé")
	var places := []
	for c in ed.choses:
		if c.genre == "metier" and not ed.enlevee(c):
			for b: Node3D in c.noeud.get_children():
				places.append(["batiment" if b is Batiment else "objet", c.quoi, b.global_position])
		elif c.noeud and c.noeud.visible:
			places.append([c.genre, c.quoi, c.noeud.position])
	var vivants := ed.choses.filter(func(c: Editeur.Chose) -> bool: return c.genre == "foret" and ed.monde.plaine.arbres[c.k].vivant).size()
	var plantes := ed.carte.ajoute.filter(func(a: Dictionary) -> bool: return a.quoi in ["sapin", "arbre"] and a.x > Plaine.X0).size()
	v.call(plantes > 5, "le pinceau a planté %d arbres dans la plaine" % plantes)
	var texte := ed.carte.en_texte()
	print("fichier : %d Ko, %d Ko à envoyer" % [texte.length() / 1024, Partage.emballe(ed.carte).size() / 1024])

	# Le fichier relu donne la même carte.
	var relue := Carte.ouvre(Editeur.chemin())
	v.call(relue != null and relue.empreinte() == ed.carte.empreinte() and relue.en_texte() == texte, "le fichier relu est identique")
	for abime: String in ["", "[]", "{}", "{\"version\":99}", texte.left(400), "{\"version\":1,\"ajoute\":[{\"genre\":\"objet\"},5,{\"id\":1,\"genre\":\"ennemi\",\"quoi\":\"9\",\"x\":0,\"z\":0,\"rot\":0}],\"bouge\":{\"a\":[1,\"b\",2]},\"relief\":{\"sol\":[-4,1,9999999,2,3]},\"peinture\":[]}"]:
		var c := Carte.lis(abime)
		if c and not c.vide():
			v.call(false, "carte abîmée acceptée : " + abime.left(40))
	v.call(true, "les cartes abîmées sont refusées ou vidées")

	# Tout annuler, tout refaire.
	var n := ed._annules.size()
	while ed.peut_annuler():
		ed.annule()
	var retour := releve(ed.monde)
	v.call(ed.carte.vide() and ecart(retour.sol, neuf.sol) < 0.001 and ecart(retour.plaine, neuf.plaine) < 0.001, "tout annuler (%d fois) rend le monde d'origine" % n)
	while ed.peut_refaire():
		ed.refais()
	v.call(ed.carte.en_texte() == relue.en_texte().replace("\"date\":%s" % JSON.stringify(relue.date), "\"date\":%s" % JSON.stringify(ed.carte.date)), "tout refaire rend la carte retouchée")
	ed.remplace(relue)

	# Le vrai jeu montre la même chose.
	ed.vise = Vector2(0, 0)
	ed.niveau_essai = 34
	ed.essaie()
	await essai.images(6)
	var jeu: Monde = essai.principal.monde
	v.call(jeu != null and jeu.en_jeu and jeu.niveau == 34, "« Essayer ici » lance une partie")
	var la := releve(jeu)
	v.call(ecart(la.sol, vu.sol) < 0.02 and ecart(la.plaine, vu.plaine) < 0.02, "le relief du jeu est celui de l'éditeur (écart %.3f et %.3f)" % [ecart(la.sol, vu.sol), ecart(la.plaine, vu.plaine)])
	var perdus := []
	for x: Array in places:
		if x[0] == "ennemi" or (x[1] in ["sapin", "arbre"] and x[2].x > Plaine.X0):
			continue
		var l: Array = jeu.batiments if x[0] == "batiment" else (jeu.portails if x[0] == "portail" else jeu.objets)
		if not l.any(func(o: Node3D) -> bool: return o.visible and o.position.distance_to(x[2]) < 0.06):
			perdus.append(x)
	v.call(perdus.is_empty(), "chaque bâtiment et chaque objet est à la même place (%d perdus : %s)" % [perdus.size(), str(perdus.slice(0, 3))])
	v.call(jeu.plaine.arbres.filter(func(a: Dictionary) -> bool: return a.vivant).size() == vivants + plantes, "la forêt aussi, avec les arbres plantés")
	v.call(jeu.batiments.filter(func(b: Batiment) -> bool: return b.has_meta("ajout")).size() == 3 and jeu.objets.any(func(o: Objet) -> bool: return o.get_children().any(func(l: Node) -> bool: return l is Label3D and l.text == "CHEZ PO")), "les ajouts sont là, panneau compris")
	jeu.sans_arret = true
	var mien: Batiment = jeu.batiments.filter(func(b: Batiment) -> bool: return b.has_meta("ajout"))[0]
	jeu.frappe_zone(mien.position + Vector3.UP * 2, 9.0, 999.0, Vector3.LEFT * 5)
	await essai.images(60)
	v.call(mien.detruit, "un bâtiment ajouté se casse et s'écroule")
	var photo := jeu.sauve()
	ed.revient()
	await essai.images(8)
	v.call(ed.monde != null and not ed.en_essai and ed.carte.en_texte().length() > 1000, "F5 ramène à l'éditeur, carte intacte")

	# Une partie gardée ne se reprend pas à l'identique sur une autre carte.
	Carte.edition = false
	Carte.imposee = relue
	var autre := Monde.new()
	essai.principal.add_child(autre)
	v.call(autre._signature() == photo.carte, "une sauvegarde se reprend sur la même carte")
	autre.queue_free()
	Carte.imposee = Carte.new()
	autre = Monde.new()
	essai.principal.add_child(autre)
	v.call(autre._signature() != photo.carte, "et pas telle quelle sur une autre")
	autre.queue_free()

	# Du PC au téléphone.
	var pc := Partage.new()
	var tel := Partage.new()
	tel.ou_crier = PackedStringArray(["127.0.0.1"])
	essai.add_child(pc)
	essai.add_child(tel)
	var arrivee := []
	tel.recue.connect(func(c: Carte) -> void: arrivee.append(c))
	tel.rate.connect(func(t: String) -> void: arrivee.append(t))
	v.call(pc.donne(relue), "le PC attend le téléphone")
	tel.cherche()
	for k in 200:
		await essai.images(1)
		OS.delay_msec(5)
		if not arrivee.is_empty():
			break
	v.call(arrivee.size() == 1 and arrivee[0] is Carte and arrivee[0].en_texte() == relue.en_texte(), "le téléphone reçoit la même carte par le réseau")
	pc.arrete()


## Le pinceau de forêt se remplit tout de suite, sans figer l'éditeur ni coller les arbres.
func foret() -> void:
	ed.regle_rayon(30.0)
	ed.force = 0.5
	var pire := 0
	var total := Time.get_ticks_msec()
	ed.outil = Editeur.Outil.FORET
	ed._commence()
	ed._sol = Vector3(250, 0, -110)
	ed._prepare_semis()
	var images := 0
	for k in 60:
		var t := Time.get_ticks_msec()
		ed._plante(1.0 / 60.0)
		pire = maxi(pire, Time.get_ticks_msec() - t)
		if k == 20:
			images = ed.carte.ajoute.size()
	var n := ed.carte.ajoute.size()
	print("forêt : %d arbres, dont %d en un tiers de seconde, au pire %d ms par image" % [n, images, pire])
	essai.verifie(n > 60 and images > n * 0.85, "la forêt se remplit en un tiers de seconde (%d arbres)" % n)
	var serres := 0
	for a in ed.carte.ajoute:
		for b in ed.carte.ajoute:
			if a.id < b.id and Vector2(a.x, a.z).distance_to(Vector2(b.x, b.z)) < 5.0:
				serres += 1
	essai.verifie(serres == 0, "sans arbres collés")
	total = Time.get_ticks_msec()
	ed._tire = ""
	ed._valide(false)
	print("fin du coup de pinceau : %d ms" % (Time.get_ticks_msec() - total))
	ed.outil = Editeur.Outil.CHOISIR
	ed.annule()
	essai.verifie(ed.carte.vide(), "et s'annule d'un coup")
	ed._refaits.clear()
	ed.regle_rayon(9.0)
	await essai.images(2)


## Chaque objet de la palette se fabrique, tient dans sa boîte de choc, et revient du fichier.
func bazar() -> void:
	var ranges := {}
	for t: String in Bazar.TIROIRS:
		for k: String in Bazar.TIROIRS[t]:
			essai.verifie(not ranges.has(k), "%s rangé deux fois" % k) if ranges.has(k) else null
			ranges[k] = true
	var manque := (Carte.OBJETS.keys() + Bazar.FICHES.keys()).filter(func(k: String) -> bool: return not ranges.has(k))
	essai.verifie(manque.is_empty() and ranges.size() > 70, "les %d objets sont tous dans un tiroir %s" % [ranges.size(), manque])
	var faux := []
	for k: String in ranges:
		var o := Objet.cree(k)
		ed.monde.add_child(o)
		var b := EditeurVue._boite(o, Transform3D.IDENTITY)
		var t: Vector3 = Bazar.FICHES[k].t if Bazar.a(k) else b.size
		if b.size.y < 0.3 or b.position.y < -1.0 or absf(b.end.y - t.y) > 0.5 or absf(b.size.x - t.x) > 1.1 or absf(b.size.z - t.z) > 1.1:
			if Bazar.a(k) and k != "drapeau":
				faux.append("%s %s / %s" % [k, b.size.snappedf(0.1), t])
		o.free()
	essai.verifie(faux.is_empty(), "chaque objet tient dans sa boîte de choc\n%s" % "\n".join(faux))
	var c := Carte.new()
	c.ajoute = [{"id": 1, "genre": "objet", "quoi": "canard", "x": 0.0, "z": 0.0, "rot": 0.0}]
	essai.verifie(Carte.lis(c.en_texte()).ajoute.size() == 1, "un objet du bazar revient du fichier")


## Attend sans dessiner : sans carte graphique, c'est le dessin qui coûte. (Demande --fixed-fps.)
## Les zones : en créer une, la meubler, la relier par des portails, y voyager, y reprendre une partie, retoucher Chutt.
func zones() -> void:
	var v := func(ok: bool, quoi: String) -> void: essai.verifie(ok, quoi)
	await ouvre()
	var id := ed.neuve_zone("Les Dunes", "desert")
	var p := pose("portail", "portail", Vector2(0, 2))
	v.call(p != null and p.genre == "portail", "un portail se pose")
	ed.relie(p, id)
	v.call(p.ajout.vers == id and ed.racine.zones[id].ajoute.size() == 1 and ed.racine.zones[id].ajoute[0].vers == "monde", "le relier à une zone neuve y pose le portail du retour")
	await ed.ouvre_zone(id)
	await essai.images(3)
	v.call(ed.monde is ZoneLibre and ed.carte == ed.racine.zones[id] and not ed.peut_annuler(), "le sélecteur ouvre la zone")
	v.call(ed.choses.size() == 1 and ed.choses[0].genre == "portail", "elle est vide, à part ce portail")
	var maison := pose("batiment", Carte.MAISONS.keys()[0], Vector2(-20, -30))
	var cactus := pose("objet", "caisse" if Carte.OBJETS.has("caisse") else Carte.OBJETS.keys()[0], Vector2(20, -30))
	v.call(maison != null and cactus != null and pose("objet", cactus.quoi, Vector2(90, -30)) == null, "on y pose des choses, mais pas hors de ses bords")
	trait_(Editeur.Outil.RELIEF, Vector2(30, -80))
	trait_(Editeur.Outil.PEINDRE, Vector2(30, -80))
	trait_(Editeur.Outil.FORET, Vector2(-30, -90))
	v.call(not ed.carte.relief.sol.is_empty() and ed.carte.relief.plaine.is_empty() and ed.carte.ajoute.size() > 5, "relief, peinture et forêt y marchent")
	v.call(ed.vue._plan.size.y > ed.vue._plan.size.x, "la petite carte prend sa forme")
	var n: int = ed.carte.ajoute.size()
	while ed.peut_annuler():
		ed.annule()
	v.call(ed.racine.zones[id].ajoute.size() == 1 and ed.racine.ajoute.size() == 1, "annuler dans une zone ne touche pas aux autres")
	while ed.peut_refaire():
		ed.refais()
	v.call(ed.racine.zones[id].ajoute.size() == n, "refaire aussi")
	var relief := []
	for k in 40:
		relief.append(ed.monde.hauteur(30, -100 + k))
	# Chutt.
	await ed.ouvre_zone("chutt")
	await essai.images(3)
	v.call(ed.monde is VillageChutt and ed.choses.size() > 20, "Chutt s'ouvre dans l'éditeur (%d choses)" % ed.choses.size())
	v.call(ed.monde.refus_ici(0, -104) != "" and ed.monde.fige_ici(0, -104), "la butte de l'Oreille est protégée")
	var bat := chose("batiment", "", Vector2(0, -30))
	var ou := ed.place(bat)
	prends(bat)
	var bouge := false
	for d: Vector2 in [Vector2(2, 0), Vector2(-2, 0), Vector2(0, 2), Vector2(0, -2), Vector2(4, 0), Vector2(-4, 0)]:
		if tire(Vector2(ou[0], ou[1]) + d):
			bouge = true
			break
	v.call(bouge, "une de ses maisons se déplace")
	var la := ed.place(bat)
	v.call(ed.racine.zones.chutt.bouge.size() == 1 and ed.racine.bouge.is_empty(), "et c'est noté dans sa carte à lui")
	ed.enregistre()
	var relue := Carte.ouvre(Editeur.chemin())
	v.call(relue.en_texte() == ed.racine.en_texte() and relue.zones.size() == 2 and relue.zones[id].nom == "Les Dunes" and relue.zones[id].theme == "desert", "un seul fichier garde toutes les zones")
	# Dans le jeu, en partant de la grande carte.
	await ed.ouvre_zone("monde")
	ed.vise = Vector2(0, 12)
	ed.niveau_essai = 12
	ed.essaie()
	await essai.images(40)
	var pr: Node = essai.principal
	v.call(pr.interface.degagee(), "« Essayer ici » montre bien le jeu, sans voile noir")
	var jeu: Monde = pr.monde
	v.call(jeu.portail_vers(id) != null, "le portail est dans le jeu")
	jeu.pieces = 77
	jeu.sans_arret = true
	jeu.frappe_zone(jeu.batiments[0].position + Vector3.UP * 2, 6.0, 999.0, Vector3.LEFT)
	await essai.images(30)
	var casses: int = jeu.blocs_casses
	var sous: int = jeu.pieces
	jeu.heros.position = jeu.portails[-1].to_global(Vector3(0, 0.3, 0))
	await essai.images(150)
	jeu = pr.monde
	v.call(jeu is ZoneLibre and jeu.zone == id and jeu.en_jeu and not jeu.heros.fige, "passer dessous emmène dans la zone")
	v.call(pr.interface.degagee(), "et le chargement s'efface")
	v.call(jeu.niveau >= 12 and jeu.pieces == sous, "avec son niveau et ses pièces")
	v.call(jeu.portails[0].to_local(jeu.heros.position).z > 3.0 and jeu.zone == id, "on arrive devant le portail du retour, sans repartir aussitôt")
	var ecart_ := 0.0
	for k in 40:
		ecart_ = maxf(ecart_, absf(jeu.hauteur(30, -100 + k) - relief[k]))
	v.call(ecart_ < 0.02 and jeu.batiments.size() == 1, "la zone est celle de l'éditeur (écart %.3f)" % ecart_)
	jeu.frappe_zone(jeu.batiments[0].position + Vector3.UP * 2, 9.0, 999.0, Vector3.LEFT * 5)
	await essai.images(60)
	v.call(jeu.batiments[0].detruit, "ses maisons se cassent")
	# Une panne, là-bas.
	var photo: Dictionary = bytes_to_var(var_to_bytes(jeu.sauve()))
	sous = photo.pieces
	pr._reprends(photo)
	await essai.images(20)
	jeu = pr.monde
	v.call(jeu.zone == id and jeu.batiments[0].detruit and jeu.ailleurs.has("monde") and jeu.pieces >= sous, "une sauvegarde faite là-bas s'y reprend")
	jeu.pieces = 90
	jeu.heros.position = jeu.portails[0].to_global(Vector3(0, 0.3, 6))
	await essai.images(20)
	jeu.heros.position = jeu.portails[0].to_global(Vector3(0, 0.3, 0))
	await essai.images(150)
	jeu = pr.monde
	v.call(jeu.zone == "monde" and jeu.pieces >= 90 and jeu.blocs_casses == casses and jeu.ailleurs.has(id), "au retour, la grande carte est comme on l'avait laissée")
	# La zone disparaît d'une mise à jour.
	var seule := Carte.lis(relue.en_texte())
	seule.zones.erase(id)
	Carte.imposee = seule
	pr._reprends(photo)
	await essai.images(20)
	v.call(pr.monde.zone == "monde" and pr.monde.pieces >= sous, "si la zone n'existe plus, on reprend dans la grande carte")
	v.call(pr.monde.portails[-1].nom == "Fermé pour travaux", "et son portail est fermé")
	ed.revient()
	await essai.images(8)
	# Essayer Chutt retouché.
	await ed.ouvre_zone("chutt")
	ed.vise = Vector2(0, 0)
	ed.essaie()
	await essai.images(20)
	jeu = pr.monde
	v.call(jeu is VillageChutt and jeu.batiments.any(func(b: Batiment) -> bool: return Vector2(b.position.x, b.position.z).distance_to(Vector2(la[0], la[1])) < 0.1), "Chutt se joue avec sa maison déplacée")
	ed.revient()
	await essai.images(8)
	await ed.ouvre_zone("monde")
	ed.renomme_zone(id, "Le Grand Bac à sable")
	v.call(ed.nom_de(ed.choses[-1]).contains("Bac à sable"), "renommer change le panneau")
	ed.jette_zone(id)
	v.call(not Mondes.existe(id) and ed.choses[-1].noeud.nom == "Fermé pour travaux", "jeter une zone ferme son portail")


## Les défis de destruction s'ouvrent dans le même sélecteur, déjà meublés ; seules les retouches sont gardées.
func defis() -> void:
	var v := func(ok: bool, quoi: String) -> void: essai.verifie(ok, quoi)
	await ouvre()
	for d in Defis.LISTE:
		var id := Defis.zone(d.id)
		await ed.ouvre_zone(id)
		await essai.images(3)
		var n: int = Carte.ouvre(Defis.chemin(d.id)).ajoute.size()
		v.call(ed.monde is TerrainDefi and n > 0 and ed.choses.size() == n, "%s s'ouvre avec ses %d choses" % [d.nom, n])
	v.call(ed.racine.en_dictionnaire().get("zones", {}).is_empty(), "les ouvrir ne retouche rien")
	var id := Defis.zone("un-coup")
	await ed.ouvre_zone(id)
	v.call(ed.monde.refus_ici(0, 8) != "" and ed.monde.refus_ici(60, -30) != "" and ed.monde.refus_ici(30, -8) == "", "on ne pose ni sur le départ, ni dehors")
	var n: int = ed.choses.size()
	var m := pose("metier", "roue", Vector2(34, -14))
	v.call(m != null and ed.choses.size() == n + 1, "une grande roue s'y pose")
	var relue := Carte.lis(ed.racine.en_texte())
	v.call(relue.zones.keys() == [id] and relue.zones[id].ajoute.size() == n + 1, "seul le défi retouché va dans le fichier")
	ed.vise = Vector2(20, -20)
	ed.essaie()
	await essai.images(20)
	var pr: Node = ed.get_parent()
	var jeu: Monde = pr.monde
	v.call(jeu is TerrainDefi and jeu.en_jeu and jeu.niveau == Defis.LISTE[0].niveau and jeu.surprises.size() == 1, "F5 lance le défi, avec sa force prêtée et la roue")
	for k in 60:
		await essai.images(10)
		if jeu.etape == TerrainDefi.E.JEU:
			break
	v.call(jeu.etape == TerrainDefi.E.JEU and not jeu.heros.fige, "il se joue")
	pr.interface.quitter_defi.emit()
	await essai.images(10)
	v.call(not ed.en_essai and ed.monde is TerrainDefi and ed.choses.size() == n + 1, "« Quitter » ramène à l'éditeur")
	ed.annule()
	v.call(ed.racine.en_dictionnaire().get("zones", {}).is_empty(), "tout annuler rend le défi d'origine")


func captures_defis() -> void:
	await ouvre()
	await ed.ouvre_zone(Defis.zone("table-rase"))
	ed.vise = Vector2(0, -48)
	ed.recul = 95.0
	await essai.images(10)
	await photo("editeur-defi")
	ed.vue.zones()
	await essai.images(20)
	await photo("editeur-zones")


## Le carton dans l'éditeur, et ce qu'on y découpe soi-même : poser, aligner, régler, relire, puis s'y cogner en jeu.
func decoupes() -> void:
	var v := func(ok: bool, quoi: String) -> void: essai.verifie(ok, quoi)
	await ouvre()
	var cartons := func() -> Array: return ed.monde.get_children().filter(func(n: Node) -> bool: return n is Carton)
	v.call(ed.monde.carton and cartons.call().size() == 1, "la grande carte est dans son carton, dans l'éditeur aussi")
	var c: Carton = cartons.call()[0]
	ed.vise = Vector2(0, 30)
	ed.lacet = 0.0
	ed.recul = 190.0
	await patiente(60)
	v.call(c._rangees.size() == Carton.PANNEAUX.size() and c._rangees.all(func(r: Array) -> bool: return r[0].visible == (r[0].position.z < 90.0 or not (r[1] as Plane).distance_to(ed.monde.get_viewport().get_camera_3d().global_position) <= 1.0)) and c._rangees.any(func(r: Array) -> bool: return not r[0].visible), "les montagnes entre la vue et la carte s'effacent, les autres restent")
	for g: String in Decoupe.GENRES:
		var p := pose("decoupe", g, Vector2(-30, -40 - 12 * Decoupe.GENRES.keys().find(g)))
		v.call(p != null and p.noeud is Decoupe and ed.nom_de(p) == Decoupe.GENRES[g].nom, "se pose : " + g)
	var m := ed.choses[-1]
	ed.regle(m, "h", 18.0)
	ed.regle(m, "l", 30.0)
	v.call(m.ajout.h == 18.0 and ed.carte.ajoute[-1].l == 30.0, "sa taille se règle")
	# Tirer une ligne.
	var n := ed.choses.size()
	ed.prend_modele("decoupe", "colline")
	ed._depart = Vector3(200, 0, -100)
	ed._depart_ecran = Vector2.ZERO
	ed._souris = Vector2(200, 100)
	ed._sol = Vector3(272, 0, -100)
	ed._tire = "rangee"
	ed._relache()
	var ligne: Array = ed.choses.slice(n)
	v.call(ligne.size() == 3 and ligne.all(func(x: Editeur.Chose) -> bool: return absf(x.ajout.l - 25.0) < 0.1 and absf(x.ajout.z + 100.0) < 0.1), "tirer une ligne de 72 m en aligne trois")
	ed.annule()
	v.call(ed.choses.size() == n, "un seul « Annuler » enlève la ligne")
	ed.refais()
	ed.modele = {}
	ed._lache_fantome()
	ed.enregistre()
	var relue := Carte.ouvre(Editeur.chemin())
	v.call(relue.en_texte() == ed.racine.en_texte() and relue.ajoute.size() == 8, "le fichier les garde")
	# En jeu : on s'y cogne, et rien ne les casse.
	ed.vise = Vector2(236, -85)
	ed.niveau_essai = 30
	ed.essaie()
	await essai.images(30)
	var jeu: Monde = essai.principal.monde
	jeu.sans_arret = true
	var decors := jeu.get_children().filter(func(x: Node) -> bool: return x is Decoupe)
	v.call(decors.size() == 8, "ils sont dans le jeu")
	jeu.heros.position = Vector3(236, jeu.hauteur(236, -92) + 0.2, -92)
	await essai.images(5)
	for k in 90:
		jeu.heros.velocity = Vector3(0, jeu.heros.velocity.y, -12)
		jeu.heros.move_and_slide()
		await essai.images(1)
	v.call(jeu.heros.position.z > -100.5, "on ne passe pas au travers (%.1f)" % jeu.heros.position.z)
	jeu.frappe_zone(Vector3(236, 2, -99), 9.0, 999.0, Vector3.FORWARD * 9)
	await essai.images(20)
	v.call(decors.all(func(x: Node) -> bool: return is_instance_valid(x)), "ni les casser")
	ed.revient()
	await essai.images(8)
	# Une zone a son propre carton.
	var id := ed.neuve_zone("Le Bac à sable", "desert")
	await ed.ouvre_zone(id)
	await essai.images(5)
	v.call(ed.monde.carton and cartons.call().size() == 1 and cartons.call()[0]._rangees.size() == 4, "une zone neuve a son propre carton, fermé des quatre côtés")
	ed.vise = Vector2(0, 0)
	ed.essaie()
	await essai.images(30)
	jeu = essai.principal.monde
	jeu.sans_arret = true
	var dehors := 0
	for ou: Vector2 in [Vector2(-57.5, -100), Vector2(57.5, -100), Vector2(0, 13.5), Vector2(0, -311.5)]:
		jeu.heros.position = Vector3(ou.x, jeu.hauteur(ou.x, ou.y) + 0.2, ou.y)
		await essai.images(30)
		var oeil := jeu.camera.global_position
		if not jeu.boite.has_point(Vector2(oeil.x, oeil.z)) or not jeu.boite.has_point(Vector2(jeu.heros.position.x, jeu.heros.position.z)):
			dehors += 1
	v.call(dehors == 0, "ni le héros ni la caméra n'en sortent")
	ed.revient()
	await essai.images(8)
	Jeu.reglages.carton = false
	await ed.ouvre_zone("monde")
	v.call(not ed.monde.carton and cartons.call().is_empty(), "réglage éteint, les vraies montagnes reviennent dans l'éditeur aussi")
	Jeu.reglages.carton = true


func captures_decoupes() -> void:
	await ouvre()
	var regarde := func(ou: Vector2, recul: float, lacet := 0.0, tangage := -0.8) -> void:
		ed.vise = ou
		ed._vise = ou
		ed.recul = recul
		ed._recul = recul
		ed.lacet = lacet
		ed._lacet = lacet
		ed.tangage = tangage
		ed._tangage = tangage
	ed.vue.dis("")
	regarde.call(Vector2(20, -60), 150.0, 0.25, -0.5)
	await photo("editeur-carton")
	regarde.call(Vector2(200, -150), 420.0, 0.2, -0.75)
	await photo("editeur-carton-loin")
	regarde.call(Vector2(470, -150), 300.0, PI / 2, -0.35)
	await photo("/tmp/cap/dehors-est")
	regarde.call(Vector2(0, 40), 260.0, 0.0, -0.3)
	await photo("/tmp/cap/dehors-sud")
	await ed.ouvre_zone(ed.neuve_zone("Le Vallon", "prairie"))
	ed.vue.dis("")
	var x := -38.0
	for g: Array in [["cime", "prairie"], ["sapins", "prairie"], ["cime", "neige"]]:
		ed.regle(pose("decoupe", g[0], Vector2(x, -62)), "theme", g[1])
		x += 38.0
	x = -40.0
	for g: Array in [["colline", "prairie"], ["immeubles", "prairie"], ["paroi", "prairie"], ["colline", "desert"]]:
		ed.regle(pose("decoupe", g[0], Vector2(x, -34)), "theme", g[1])
		x += 27.0
	ed.prend_outil(Editeur.Outil.OBJETS)
	ed.vue._tiroir = "Limites"
	ed.vue._outil_vu = -1
	ed.vue._maj()
	regarde.call(Vector2(0, -42), 78.0, 0.0, -0.42)
	await photo("editeur-decoupes")
	ed.prend_outil(Editeur.Outil.CHOISIR)
	prends(chose("decoupe", "cime", Vector2(-38, -62)))
	ed.choix_change.emit()
	regarde.call(Vector2(-22, -50), 62.0, -0.35, -0.4)
	await photo("editeur-decoupe-reglee")
	for t: String in ["desert", "ville"]:
		var id := ed.neuve_zone(t.capitalize(), t)
		await ed.ouvre_zone(id)
		ed.vue.dis("")
		pose("batiment", Carte.MAISONS.keys()[0], Vector2(-18, -12))
		regarde.call(Vector2(0, -60), 150.0, 0.3, -0.55)
		await photo("editeur-zone-" + t)
		ed.prend_outil(Editeur.Outil.CHOISIR)
		ed.vise = Vector2(-20, 5)
		ed.niveau_essai = 1
		ed.essaie()
		await essai.images(60)
		essai.principal.monde.camera.lacet = 0.8
		essai.principal.monde.camera.tangage = 0.1
		await essai.images(20)
		await essai.photo("zone-%s-carton" % t)
		ed.revient()
		await essai.images(8)


func patiente(n: int) -> void:
	RenderingServer.render_loop_enabled = false
	ed.vue._labo_attend = true  # Sinon les vignettes seraient prises sans avoir été dessinées.
	await essai.images(n)
	ed.vue._labo_attend = false
	RenderingServer.render_loop_enabled = true


## Les vignettes de la palette, elles, se font en dessinant.
func vignettes() -> void:
	var gros := ed.get_viewport()
	gros.disable_3d = true
	while ed.vue._labo or not ed.vue._a_photographier.is_empty():
		await essai.images(1)
	gros.disable_3d = false


func photo(nom: String) -> void:
	await patiente(45)
	await vignettes()
	ed._souris = Vector2(620, 420)
	await essai.images(3)
	await essai.photo(nom)


func captures() -> void:
	var ui: Interface = essai.principal.interface
	await essai.images(50)
	ui._popup_carte()
	await essai.images(30)
	await essai.photo("carte-telephone")
	ui._ferme_popup(false)
	await essai.images(3)
	await essai.photo("menu")
	await ouvre()
	ed.vue.dis("")
	var regarde := func(ou: Vector2, recul: float, lacet := 0.0, tangage := -0.8) -> void:
		ed.vise = ou
		ed._vise = ou
		ed.recul = recul
		ed._recul = recul
		ed.lacet = lacet
		ed._lacet = lacet
		ed.tangage = tangage
		ed._tangage = tangage
	regarde.call(Vector2(0, -45), 95.0, 0.5)
	await photo("editeur")
	retouche()
	ed.vue.dis("")
	regarde.call(Vector2(-10, -5), 60.0, 0.4)
	ed.prend_outil(Editeur.Outil.CHOISIR)
	prends(ed.choses.filter(func(c: Editeur.Chose) -> bool: return c.ajout != null and c.genre == "batiment")[0])
	ed.choix_change.emit()
	await photo("editeur-maison")
	ed.prend_outil(Editeur.Outil.BATIMENTS)
	ed.prend_modele("metier", "eglise")
	regarde.call(Vector2(10, -60), 80.0, -0.3)
	await photo("editeur-batiments")
	ed.vue._defile.scroll_vertical = 590
	ed.prend_modele("metier", "roue")
	regarde.call(Vector2(170, -120), 70.0, -0.3)
	await photo("editeur-casse")
	ed.vue._defile.scroll_vertical = 850
	ed.prend_modele("metier", "tour_siege")
	regarde.call(Vector2(170, -120), 120.0, -0.3)
	await photo("editeur-tours")
	ed.prend_outil(Editeur.Outil.OBJETS)
	await photo("editeur-objets")
	ed.vue._tiroir = "À casser"
	ed.vue._outil_vu = -1
	ed.vue._maj()
	await photo("editeur-casser")
	await captures_eau(regarde)
	ed.prend_outil(Editeur.Outil.FORET)
	regarde.call(Vector2(235, -110), 110.0, 0.3)
	trait_(Editeur.Outil.FORET, Vector2(235, -110), 1.0)
	ed.prend_outil(Editeur.Outil.FORET)
	await photo("editeur-foret")
	ed.prend_outil(Editeur.Outil.RELIEF)
	regarde.call(Vector2(235, -60), 110.0, 0.3)
	await photo("editeur-relief")
	ed.prend_outil(Editeur.Outil.PEINDRE)
	await photo("editeur-peindre")
	ed.vue._cartes()
	await photo("editeur-cartes")
	ed.vue.donne_a_claude()
	await photo("editeur-donner")
	ed.vue.envoie()
	await photo("editeur-envoi")
	ed.vue.aide()
	await photo("editeur-aide")
	ed.vue._ferme()
	await zones_en_images(regarde)


## L'outil Eau : un lac pris avec ses réglages, puis une rivière en train d'être dessinée.
func captures_eau(regarde: Callable) -> void:
	ed.prend_outil(Editeur.Outil.EAU)
	pose("eau", "lac", Vector2(208, -92))
	ed.regle(ed.choix[0], "rx", 19.0)
	ed.prend_outil(Editeur.Outil.EAU)
	prends(chose("eau", "lac", Vector2(208, -92)))
	ed.choix_change.emit()
	ed.vue.dis("")
	regarde.call(Vector2(212, -90), 80.0, 0.35)
	await photo("editeur-lac")
	prends(chose("eau", "cascade", Vector2(205, -120)))
	ed.supprime()
	pose("eau", "cascade", Vector2(210, -108), -0.15)
	ed.prend_outil(Editeur.Outil.EAU)
	prends(chose("eau", "cascade", Vector2(210, -108)))
	ed.choix_change.emit()
	ed.vue.dis("")
	regarde.call(Vector2(212, -98), 62.0, 0.35, -0.6)
	await photo("editeur-cascade")
	ed.supprime()
	ed.choix.clear()
	ed.choix_change.emit()
	ed.prend_modele("eau", "riviere")
	regarde.call(Vector2(208, -70), 85.0, 0.2)
	ed.set_process(false)
	await essai.images(2)
	ed._tire = "riviere"
	ed._cours = PackedVector2Array([Vector2(205, -88), Vector2(202, -78), Vector2(205, -68), Vector2(213, -60), Vector2(222, -54)])
	ed._sol = Vector3(231, 0, -45)
	ed._place_camera(1.0)
	ed._dessine_traits()
	await photo("editeur-riviere")
	ed._relache()
	ed._refait_eau()
	ed.vue.dis("")
	ed.set_process(true)


func zones_en_images(regarde: Callable) -> void:
	var ids := []
	for z: Array in [["Les Dunes", "desert"], ["Pic Frisquet", "neige"], ["Le Quartier neuf", "ville"]]:
		ids.append(ed.neuve_zone(z[0], z[1]))
	var p := pose("portail", "portail", Vector2(0, 1))
	ed.relie(p, ids[0])
	ed.vue.dis("")
	ed.prend_outil(Editeur.Outil.CHOISIR)
	prends(p)
	ed.choix_change.emit()
	regarde.call(Vector2(0, 0), 26.0, 0.75, -0.6)
	await photo("editeur-portail")
	ed.vue.zones()
	await photo("editeur-zones")
	ed.vue._neuve_zone()
	await photo("editeur-zone-neuve")
	ed.vue._ferme()
	await ed.ouvre_zone(ids[0])
	pose("batiment", Carte.MAISONS.keys()[0], Vector2(-18, -12))
	pose("batiment", Carte.MAISONS.keys()[2], Vector2(18, -16))
	pose("metier", "eglise", Vector2(0, -45))
	ed.prend_outil(Editeur.Outil.CHOISIR)
	ed.vue.dis("")
	regarde.call(Vector2(0, -15), 80.0, 0.35, -0.6)
	await photo("editeur-dans-une-zone")
	await ed.ouvre_zone("monde")
	ed.vise = Vector2(0, 8)
	ed.niveau_essai = 1
	ed.lacet = 0.0
	ed.essaie()
	await essai.images(260)
	var pr: Node = essai.principal
	pr.monde.camera.lacet = 0.35
	var porte: Portail = pr.monde.portails.filter(func(x: Portail) -> bool: return Grotte.rang_de(x.vers) < 0)[-1]
	pr.monde.heros.position = porte.to_global(Vector3(0.6, 0.2, 5.0))
	await essai.images(40)
	await essai.photo("portail")
	pr.monde.heros.position = porte.to_global(Vector3(0, 0.3, 0))
	await essai.images(18)
	await essai.photo("portail-chargement")
	await essai.images(75)
	await essai.photo("portail-arrivee")


## Tous les objets de la palette côte à côte, pour les juger d'un coup d'œil.
func planche() -> void:
	await ouvre()
	ed.vue.visible = false
	ed.set_process(false)
	var tous := []
	for t: String in Bazar.TIROIRS:
		tous.append_array(Bazar.TIROIRS[t].filter(func(k: String) -> bool: return Bazar.a(k)))
	for page in 4:
		var mis := []
		for k in range(page * 16, mini(tous.size(), page * 16 + 16)):
			var o := Objet.cree(tous[k])
			var i := k % 16
			ed.monde.add_child(o)
			var ou := Vector2(200 + (i % 4) * 5.5, -95 + (i / 4) * 5.5)
			o.position = Vector3(ou.x, ed.monde.hauteur(ou.x, ou.y), ou.y)
			o.rotation.y = 0.5
			mis.append(o)
		ed.cam.global_position = Vector3(208, ed.monde.hauteur(208, -80) + 17, -62)
		ed.cam.look_at(Vector3(208, ed.monde.hauteur(208, -87) + 1.5, -87))
		await patiente(3)
		await essai.images(3)
		await essai.photo("/tmp/bazar-%d" % page)
		for o: Node in mis:
			o.queue_free()


func captures_eaux() -> void:
	await ouvre()
	ed.vue.dis("")
	eaux()
	await captures_eau(func(ou: Vector2, recul: float, lacet := 0.0, tangage := -0.8) -> void:
		ed.vise = ou
		ed._vise = ou
		ed.recul = recul
		ed._recul = recul
		ed.lacet = lacet
		ed._lacet = lacet
		ed.tangage = tangage
		ed._tangage = tangage)


func captures_zones() -> void:
	await ouvre()
	await zones_en_images(func(ou: Vector2, recul: float, lacet := 0.0, tangage := -0.8) -> void:
		ed.vise = ou
		ed._vise = ou
		ed.recul = recul
		ed._recul = recul
		ed.lacet = lacet
		ed._lacet = lacet
		ed.tangage = tangage
		ed._tangage = tangage)
