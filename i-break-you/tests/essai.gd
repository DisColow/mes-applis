extends Node
## Essais du jeu, lancés avec :  godot --path . -- <mode>
##   logique   vérifie la solidité des bâtiments, l'effondrement et la progression ;
##   captures  joue tout seul et enregistre des images dans docs/ (et captures-pouvoirs pour le reste) ;
##   casse     vérifie le compteur de casse : camps, matières, pans qui tombent, qui a tapé ;
##   reprise   vérifie les points de reprise : où il se réveille, et ce qu'il garde ;
##   captures-reprise  refait leurs images ;
##   sauvegardes  garde, quitte, reprend et compare la partie dans chaque mode ;
##   voisins   vérifie ce que coûte la casse chez les habitants, et comment se faire pardonner ;
##   captures-voisins  refait leurs images ;
##   mission   un robot joue la première mission jusqu'à la facture, puis la rejoue ;
##   captures-films [arrivee|vagues|boss] [n]  une image toutes les n (40) des cinématiques, dans /tmp/film, à créer ;
##   histoire  un robot suit le début de l'histoire : films, chaque leçon, quête, hameau, puis la planche débloquée ;
##   captures-histoire [monde|trouvaille|lecons|route|planche|textes] [n]  une image toutes les n (40 ; 0 : une par phrase), dans /tmp/film, à créer ;
##   captures-mission  refait ses images, de Josette à la facture ;
##   combat    vérifie les abris et les grosses attaques ;
##   captures-combat  refait leurs images ;
##   zones     compare les zones dessinées au sol à ce qui est vraiment touché ;
##   captures-zones  refait leurs images ;
##   roulade   vérifie l'esquive, son temps de recharge et son bouton ;
##   captures-roulade  refait ses images ;
##   fauche    vérifie le coup horizontal, la bascule et les seuils de Force ;
##   captures-fauche  refait ses images ;
##   explosifs vérifie les caisses explosives et leurs réactions en chaîne ;
##   captures-explosifs  refait leurs images ;
##   objets    vérifie que voitures, caisses et abris perdent leurs vraies pièces ;
##   captures-objets  refait leurs images ;
##   equipement vérifie casques et chaussures ; captures-equipement les montre sur le héros (détails dans /tmp/vues, à créer) ;
##   garde-robe  vérifie l'écran d'équipement : essayage, chiffres, enfiler, enlever ; captures-garde-robe refait ses images ;
##   chats     vérifie les chatons et Chouquette ; captures-chats les montre dans toutes leurs poses ;
##   engins    vérifie le char mécanique ; captures-engins fait les images du char, de l'enclume et de la camionnette ;
##   arbres    vérifie que sapins et arbres se déracinent et perdent peu de pièces, forêt comprise ;
##   captures-arbres  refait leurs images, et compte les triangles de la forêt ;
##   acrobaties  vérifie le double saut, le vol plané, le plongeon et la tête dure ;
##   butin     vérifie l'endurance, les pièces et les burgers ; captures-butin refait leurs images ;
##   livraisons  un robot livre les œufs, la pièce montée et le cadeau, trop vite puis en douceur ; captures-livraisons refait leurs images ;
##   poursuite  un robot court devant l'Hippopotanorme jusqu'au bout, puis se fait croquer exprès ;
##   voyages   va à Chutt, à Morneville et à la course-poursuite par les portails, et en revient (voir tests/voyages.gd) ;
##   grottes   un robot joue l'épreuve de chaque grotte, prend le trésor et ressort (GROTTE=2 pour une seule, voir tests/grottes.gd) ;
##   captures-grottes  refait leurs images ;
##   rampes    fonce dans les rampes, par tous les côtés ; captures-voyages : les images des deux ;
##   captures-poursuite [film|un|deux|trois|quatre]  refait ses images (voir tests/poursuite.gd) ;
##   magasin   vérifie les étals, chaque achat et les effets ; captures-magasin refait leurs images ;
##   arbre     vérifie l'arbre de compétences : points, prix, ordre, panneau, films ; captures-arbre refait ses images ;
##   film-competence NOM  tourne le film d'une compétence, voir outils/films_competences.sh ;
##   captures-acrobaties  refait leurs images ;
##   chantier  un robot grimpe l'échafaudage et la grue, puis lance les bombes ;
##   captures-chantier  refait leurs images ;
##   montagne  un robot de niveau 1 grimpe tout le mont Bobo, puis pousse le Caillou ;
##   captures-montagne  refait ses images ;
##   demesure  vole, monte à 300 m, tombe en météorite, soulève un bâtiment et le jette ;
##   captures-demesure  refait leurs images ;
##   regularite  vérifie que l'image avance sans à-coups en vol (avec --fixed-fps 90) ;
##   turbo     vérifie le sprint au sol et le turbo en vol ;
##   planche-partout  sort et range la planche partout dans une partie normale ;
##   aura      vérifie que seul le sprint casse le décor ;
##   captures-turbo  refait leurs images ;
##   mesure-vol  compte ce que l'écran dessine selon l'altitude (il faut un écran) ;
##   captures-panneaux  photographie les panneaux de signalisation ;
##   captures-chute  photographie une tour qui s'écroule ;
##   carrure   vérifie les caractéristiques, le corps, les armes et l'équipement ;
##   captures-carrure  refait leurs images ;
##   armee     un robot balaie l'armée géante ;
##   captures-armee  refait ses images ;
##   captures-menu  refait les images du menu, des réglages et de la pause ;
##   parcours  un robot joue la partie du début à la fin ;
##   banc      déroule le banc d'essai en accéléré, et refait ses images si l'écran est disponible.
##   machine   vérifie ce que change chaque pièce arrachée, puis un robot fait tout le combat ;
##   planche   vérifie l'élan et les chocs, puis un pilote fait la route et la forêt ;
##   captures-planche  refait les images de la planche ;
##   captures-modele  photographie la planche de près ;
##   dialogue  vérifie les textes et les grimaces, puis joue la scène avec chacun des choix ;
##   images-dialogue  joue un moment imagé en film puis en dessin, lu et passé ; fabrique-images  redessine leurs planches (images/dialogues), à refaire après toute retouche, puis --import ; captures-images [film|dessin] [n] : une image toutes les n (0 : aucune, à filmer avec --write-movie), dans /tmp/film ;
##   captures-dialogue  refait les images des dialogues ;
##   film-dialogue  joue la scène au rythme d'un lecteur, à filmer avec --write-movie ;
##   captures-machine  refait les images du combat ;
##   captures-tamanorme  la machine sous tous les angles, dans /tmp/vues ;
##   figurines  vérifie les figurines : sauts, balancement, chute, réglage et mamies du village ;
##   captures-figurines  refait leurs images, avant et après ;
##   film-figurines  enregistre leur marche image par image, dans un dossier donné en plus ;

##   passages  essaie de contourner chaque passage fermé, puis les ouvre ; captures-passages refait leurs images ;
##   barrages  essaie de contourner les trois grands barrages, gagne chaque équipement, ouvre et passe ; captures-barrages refait leurs images ;
##   quetes    vérifie les petites quêtes, le carnet, la flèche et les récompenses ; captures-quetes refait leurs images ;
##   plan      vérifie la carte de la région : ce qui se découvre, les icônes, le repère, la sauvegarde ; captures-plan refait ses images ;
##   recherche vérifie que casser chez NORMA attire des renforts, et qu'on a facilement la paix ; captures-recherche refait ses images ;
##   camps     vérifie les camps de NORMA : gardes, sirène, renforts, libération, habitants ; captures-camps refait leurs images ;
##   camp-partie  un robot du niveau conseillé attaque chaque camp, gardes et sirène compris ;
##   pilotis   casse un à un les pieds des tours géantes : rien ne tombe avant le dernier ; captures-pilotis refait leurs images ;
##   attractions  casse les six attractions et vérifie leur réaction ; captures-attractions refait leurs images ;
##   metiers   vérifie caserne, centrale, commissariat, hôpital, église, garage et station : place, enseignes, chutes ;
##   captures-metiers  refait leurs images ;  carte  photographie la carte vue du ciel, dans /tmp/vues ;
##   ville     vérifie Morneville : fadamantium, rampes, ascenseurs, salles, couleurs et planchers ;
##   ville-partie  y joue au niveau 35, avec les gardes et des bombes lancées à la main ;
##   ville-chute  fait tomber toute la ville, et affiche le pire temps de calcul ;
##   captures-ville  refait ses images ;
##   carton    vérifie les parois du carton, à pied, en planche et en vol, et le retour aux montagnes ; captures-carton refait ses images ;
##             « sans-carton » après un mode : le rejoue dans le monde aux montagnes ;
##   village   vérifie le hameau en terrasses : étages, ponts, montées, ravin (voir tests/village.gd) ; captures-village refait ses images ;
##   editeur   retouche la mapmonde dans l'éditeur, puis la compare au vrai jeu ; captures-editeur refait ses images ;
##   chutt     vérifie Chutt : bruit, oreiller, cloche, couleurs mangées, portrait qu'on rate ;
##   chutt-partie  un robot joue tout le village en silence, puis en vacarme ; captures-chutt refait ses images ;

signal fin_image  ## Tout est en place, juste avant le dessin.

## Les essais qui se passent dans la ville : ils commencent dans Normopole.
const EN_VILLE := ["logique", "arbre", "acrobaties", "fauche", "explosifs", "chantier"]


## Où commence cet essai. ZONE=... pour en imposer une autre.
static func depart(mode_: String) -> String:
	var z := OS.get_environment("ZONE")
	return z if z else ("normopole" if mode_ in EN_VILLE else "monde")

var principal: Node
var mode := ""
var minutes := 14
var _echecs := 0
var _tombes := 0  ## Pannes évitées.


func _ready() -> void:
	Sauvegarde.sur_disque = false
	process_mode = PROCESS_MODE_ALWAYS
	process_priority = 1000
	Jeu.reglages.merge({"son": false, "musique": false, "vibrations": false, "fps": false, "debris": 1, "ombres": true}, true)
	Jeu.applique_musique()
	Jeu.set_process(false)
	Competences.automatique = not mode in ["arbre", "captures-arbre", "captures-butin"]
	Jeu.scenes_vues["arrivee"] = true  # Les parties d'essai commencent sans dialogue.
	Barrages.leves = not mode in ["barrages", "captures-barrages", "mission", "captures-mission", "captures-films", "captures-abords"]
	if Barrages.leves:
		monde().barrages.ouvre_tout()
	await images(5)
	if "sans-carton" in OS.get_cmdline_user_args():
		Jeu.reglages.carton = false
		await principal._recommencer()
		if Barrages.leves:
			monde().barrages.ouvre_tout()
		await images(5)
	match mode:
		"carton": await carton()
		"captures-carton": await captures_carton()
		"village", "captures-village", "vue-village", "mesure-village", "calcul-village", "calcul-planche", "traversee", "calcul-herbe", "poids-ombres", "mesure-planche", "finesse": await _village()
		"region", "vue-region", "mesure-champ", "captures-region": await _region()
		"plan", "captures-plan": await _plan()
		"editeur": await _editeur().joue()
		"decoupes": await _editeur().decoupes()
		"captures-decoupes": await _editeur().captures_decoupes()
		"mondes": await _editeur().zones()
		"defis-editeur": await _editeur().defis()
		"captures-defis-editeur": await _editeur().captures_defis()
		"captures-mondes": await _editeur().captures_zones()
		"planche-bazar": await _editeur().planche()
		"captures-editeur-eau": await _editeur().captures_eaux()
		"captures-editeur": await _editeur().captures()
		"defis", "defis-mesure", "captures-defis": await _defis()
		"voyages", "rampes", "captures-voyages": await _voyages()
		"grottes", "plan-grottes", "captures-grottes": await _grottes()
		"poursuite", "poursuite-mesure", "captures-poursuite": await _poursuite()
		"eau", "captures-eau", "vue-eau", "cascades", "captures-cascades": await _eau()
		"barrages": await barrages()
		"captures-barrages": await captures_barrages()
		"logique": await logique()
		"camps": await camps()
		"recherche", "captures-recherche": await _recherche()
		"camp-partie": await camp_partie()
		"captures-camps": await captures_camps()
		"machine": await machine()
		"casse": await casse()
		"mission": await mission()
		"captures-mission": await captures_mission()
		"histoire": await histoire()
		"captures-histoire": await captures_histoire()
		"images-dialogue": await images_dialogue()
		"captures-images": await captures_images()
		"fabrique-images": await fabrique_images()
		"captures-films": await captures_films()
		"film-competence": await film_competence()
		"captures-machine": await captures_machine()
		"captures-tamanorme": await captures_tamanorme()
		"captures": await captures()
		"captures-pouvoirs": await captures_pouvoirs()
		"parcours": await parcours()
		"banc": await banc()
		"planche": await planche()
		"captures-planche": await captures_planche()
		"captures-modele": await captures_modele()
		"captures-menu": await captures_menu()
		"carrure": await carrure()
		"captures-carrure": await captures_carrure()
		"armee": await armee()
		"captures-armee": await captures_armee()
		"combat": await combat()
		"captures-combat": await captures_combat()
		"zones": await zones()
		"captures-zones": await captures_zones()
		"roulade": await roulade()
		"captures-roulade": await captures_roulade()
		"fauche": await fauche()
		"captures-fauche": await captures_fauche()
		"objets": await objets()
		"captures-objets": await captures_objets()
		"arbres": await arbres()
		"engins": await engins()
		"captures-engins": await captures_engins()
		"chats": await chats()
		"metiers": await metiers()
		"captures-metiers": await captures_metiers()
		"captures-maisons": await captures_metiers(true)
		"attractions": await attractions()
		"pilotis": await pilotis()
		"captures-pilotis": await captures_pilotis()
		"captures-attractions": await captures_attractions()
		"carte": await carte()
		"captures-chats": await captures_chats()
		"equipement": await equipement()
		"captures-equipement": await captures_equipement()
		"garde-robe": await garde_robe()
		"captures-garde-robe": await captures_garde_robe()
		"captures-arbres": await captures_arbres()
		"explosifs": await explosifs()
		"captures-explosifs": await captures_explosifs()
		"acrobaties": await acrobaties()
		"captures-acrobaties": await captures_acrobaties()
		"chantier": await chantier()
		"captures-chantier": await captures_chantier()
		"montagne": await montagne()
		"captures-montagne": await captures_montagne()
		"demesure": await demesure()
		"regularite": await regularite()
		"turbo": await turbo()
		"planche-partout": await planche_partout()
		"aura": await aura()
		"arbre": await arbre()
		"butin": await butin()
		"captures-butin": await captures_butin()
		"magasin": await magasin()
		"livraisons": await livraisons()
		"captures-livraisons": await captures_livraisons()
		"captures-magasin": await captures_magasin()
		"passages": await passages()
		"captures-passages": await captures_passages()
		"captures-abords": await captures_abords()
		"quetes": await quetes()
		"captures-quetes": await captures_quetes()
		"ville": await ville()
		"ville-partie": await ville_partie()
		"ville-chute": await ville_chute()
		"captures-ville": await captures_ville()
		"captures-rue": await captures_rue()
		"cachettes": await cachettes()
		"mesure-cachettes": await mesure_cachettes(false)
		"mesure-cachettes-casse": await mesure_cachettes(true)
		"chutt": await chutt()
		"chutt-partie": await chutt_partie()
		"captures-chutt": await captures_chutt()
		"captures-passants": await captures_passants()
		"voisins": await voisins()
		"reprise": await reprise()
		"captures-reprise": await captures_reprise()
		"sauvegardes": await sauvegardes()
		"captures-voisins": await captures_voisins()
		"captures-arbre": await captures_arbre()
		"captures-turbo": await captures_turbo()
		"mesure-vol": await mesure_vol()
		"captures-demesure": await captures_demesure()
		"captures-panneaux": await captures_panneaux()
		"automate": await automate()
		"captures-automate": await captures_automate()
		"captures-chute": await captures_chute()
		"dialogue": await dialogue()
		"captures-dialogue": await captures_dialogue()
		"film-dialogue": await film_dialogue()
		"icone": await icone()
		"figurines": await figurines()
		"captures-figurines": await captures_figurines()
		"film-figurines": await film_figurines()
	print("ÉCHECS : %d" % _echecs)
	get_tree().paused = false
	get_tree().quit(1 if _echecs else 0)


## Les essais gardent leur monde sous la main : quand il tombe en panne, il repart sur place au lieu de tout recharger.
## Sauf ceux qui essaient justement la panne.
func _process(_dt: float) -> void:
	if not mode in ["reprise", "captures-reprise", "sauvegardes", "mission", "histoire"] and monde() and monde().heros and monde().heros.panne.t >= 0.0:
		var h := monde().heros
		_tombes += 1
		h.panne.arrete()
		h.vie = Heros.VIE_MAX
		h.repit = 2.0
	fin_image.emit()


## Les essais de l'éditeur de mapmonde sont dans tests/editeur.gd.
func _editeur() -> Node:
	var e: Node = load("res://tests/editeur.gd").new()
	e.essai = self
	add_child(e)
	return e


func _eau() -> void:
	var e: Node = load("res://tests/eau.gd").new()
	e.essai = self
	add_child(e)
	await e.joue()


func _village() -> void:
	var e: Node = load("res://tests/village.gd").new()
	e.essai = self
	add_child(e)
	await e.joue()


func _plan() -> void:
	var e: Node = load("res://tests/plan.gd").new()
	e.essai = self
	add_child(e)
	await e.joue()


func _region() -> void:
	var e: Node = load("res://tests/region.gd").new()
	e.essai = self
	add_child(e)
	await e.joue()


func _recherche() -> void:
	var e: Node = load("res://tests/recherche.gd").new()
	e.essai = self
	add_child(e)
	await e.call({"recherche": "joue", "captures-recherche": "captures"}[mode])


func _grottes() -> void:
	var e: Node = load("res://tests/grottes.gd").new()
	e.essai = self
	add_child(e)
	await e.call({"plan-grottes": "plans", "captures-grottes": "captures"}.get(mode, mode))


func _voyages() -> void:
	var e: Node = load("res://tests/voyages.gd").new()
	e.essai = self
	add_child(e)
	await e.call({"captures-voyages": "captures"}.get(mode, mode))


func _poursuite() -> void:
	var e: Node = load("res://tests/poursuite.gd").new()
	e.essai = self
	add_child(e)
	await e.call({"poursuite": "joue", "poursuite-mesure": "mesure", "captures-poursuite": "captures"}[mode])


func _defis() -> void:
	var e: Node = load("res://tests/defis.gd").new()
	e.essai = self
	add_child(e)
	await e.call({"defis": "joue", "defis-mesure": "mesure", "captures-defis": "captures"}[mode])


func images(n: int) -> void:
	for i in n:
		await get_tree().physics_frame


func verifie(ok: bool, quoi: String) -> void:
	print(("ok      " if ok else "ÉCHEC   ") + quoi)
	if not ok:
		_echecs += 1


func monde() -> Monde:
	return principal.monde


func logique() -> void:
	var m := monde()
	m.sans_arret = true
	# La machine a ses propres essais : ici, réveillée par le voisinage, elle cognerait le héros en pleine charge.
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	var total := 0
	var gains := {}
	for b in m.batiments:
		total += b.total
		var g := 0
		for i in b.total:
			g += int(Batiment.XP[b.mats[i]])
		gains[b.mats[0]] = int(gains.get(b.mats[0], 0)) + g
		if not b.non_soutenus().is_empty():
			verifie(false, "bâtiment stable au départ : %s %s" % [b.taille, b.position])
	print("blocs : %d, gains par matériau : %s" % [total, gains])
	verifie(total > 2500, "le monde a de quoi casser")
	# La montée : assez lente pour savourer, assez rapide pour que la carte mène au siège.
	var chez_norma := 0
	for b in m.batiments:
		for i in b.total:
			chez_norma += b.gain(i)
	var bout := Puissance.niveau(chez_norma)
	for d: Array in Interface.DEPARTS:
		verifie(d[0] == 1 or d[0] in Puissance.DEBLOCAGES or d[0] == Competences.ARBRE[Competences.S.VOL].niv, "départ au niveau %d : quelque chose de neuf à essayer" % d[0])
	principal.interface._choisit_depart()
	await images(20)
	verifie(get_viewport().get_visible_rect().encloses(principal.interface._popup.get_child(0).get_child(0).get_global_rect()), "le choix du départ tient dans l'écran")
	principal.interface._ferme_popup(false)
	print("niveau après avoir tout rasé chez NORMA : %d (%d)" % [bout, chez_norma])
	verifie(bout >= Monde.NIVEAU_SIEGE and bout <= 35, "raser toute la carte mène vers le niveau 30, pas plus")
	for n in range(2, Puissance.MAX):
		if Puissance.seuil(n + 1) - Puissance.seuil(n) < Puissance.seuil(n) - Puissance.seuil(n - 1):
			verifie(false, "le niveau %d coûte moins que le précédent" % (n + 1))
	verifie(Puissance.niveau(Puissance.seuil(60)) == 60 and Puissance.niveau(0) == 1, "du niveau 1 au 60")
	for n in range(1, 47):
		verifie(Puissance.arme(n) != Puissance.Arme.POINGS, "niveau %d : pas encore les poings" % n)
	verifie(Puissance.arme(47) == Puissance.Arme.POINGS and Puissance.arme(50) == Puissance.Arme.POINGS, "les poings arrivent à la fin")
	m.en_jeu = true
	# Au niveau 1, un coup n'abat pas une maison ; au niveau 50, un seul coup de poing abat une tour.
	var maison := m.batiments[0]
	m.frappe_zone(maison.position + Vector3(4, 1, 0), Puissance.rayon(1), Puissance.degats(1), Vector3.LEFT * 4)
	await images(3)
	verifie(maison.restants > maison.total * 0.85 and maison.restants < maison.total, "niveau 1 : une maison entamée, pas abattue (%d/%d)" % [maison.restants, maison.total])
	var tour := m.batiments[17]
	verifie(tour.mats[0] == Batiment.Mat.BETON, "la tour testée est en béton")
	m.niveau = 1
	m.frappe_zone(tour.position + Vector3(4, 1, 0), Puissance.rayon(1), Puissance.degats(1), Vector3.LEFT * 4)
	verifie(tour.restants == tour.total, "niveau 1 : le béton résiste")
	m.frappe_zone(tour.position + Vector3(3.5, 3, 0), Puissance.rayon(50), Puissance.degats(50), Vector3.LEFT * 30)
	await images(5)
	verifie(tour.detruit, "niveau 50 : la tour tombe d'un coup de poing (%d/%d)" % [tour.restants, tour.total])
	# Une tour privée de tout son rez-de-chaussée s'écroule entièrement.
	var ville := m.batiments[20]
	for i in ville.total:
		if ville.cases[i].y == 0:
			ville._retire(i)
	await images(5)
	verifie(ville.restants == 0, "sans rez-de-chaussée, tout s'écroule")
	await images(240)
	verifie(m.destruction.morceaux.is_empty(), "tous les pans ont fini par éclater (%d restants)" % m.destruction.morceaux.size())
	# Les pouvoirs ne se rechargent qu'avec l'attaque de base.
	var h := m.heros
	h.fige = false
	m.niveau = 7
	m.xp = Puissance.seuil(7)
	for p in 4:
		h.pouvoirs.vide(p)
	verifie(not h.pouvoirs.pret(0) and not h.lance_pouvoir(0), "pouvoir vide : refusé")
	h.position = m.batiments[7].position + Vector3(5.4, 0.1, 0)  # Maison en brique : elle résiste à quelques coups.
	h.tourne_vers(Vector3.LEFT)
	m.camera.lacet = 0.0
	h.entree = Vector2(-0.16, 0)
	h.equipe(Puissance.Arme.MAILLET)
	for k in 14:
		await coup()
		await images(24)
	h.entree = Vector2.ZERO
	verifie(h.pouvoirs.pret(0), "le rot est prêt après quelques coups (%.0f/%d)" % [h.pouvoirs.charges[0], Pouvoirs.COUPS[0]])
	verifie(h.pouvoirs.charges[1] == 0.0, "un pouvoir pas encore débloqué ne se charge pas")
	verifie(h.lance_pouvoir(0) and h.pouvoirs.charges[0] == 0.0, "le rot part et sa jauge se vide")
	await images(120)
	verifie(h.pouvoirs.charges[0] == 0.0, "un pouvoir ne se recharge pas lui-même")
	m.niveau = 40
	for p: int in [1, 2, 3]:
		h.pouvoirs.remplis(p)
		if h.sieste > 0.0:
			print("  il dormait : les ennemis l'ont eu")
		h.panne.arrete()  # Les ennemis cognent fort : ici, on n'essaie que les pouvoirs.
		h.vie = Heros.VIE_MAX
		var etat := "écrase %s, roule %.1f, arrache %.1f, pouvoir %d, planche %s, fardeau %s" % [h._ecrase, h._roule, h._arrachage, h._pouvoir, h.planche.active, h.fardeau.occupe()]
		verifie(h.lance_pouvoir(p), "%s part (%s)" % [Pouvoirs.NOMS[p], etat])
		await images(240)
		verifie(h._pouvoir == -1, "%s se termine" % Pouvoirs.NOMS[p])
	# Le sol : seul le coup chargé au niveau maximal l'emporte.
	# Les ennemis ont leurs propres essais : ici, ils pourraient assommer le héros en pleine charge.
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = INF
	h.vie = 100.0
	h.panne.arrete()
	m.niveau = 45
	h.position = au_sol(0, -60)
	h.tourne_vers(Vector3.FORWARD)
	await coup(70)
	await images(90)
	verifie(m.sol.creuse_total == 0, "niveau 45 : le sol tient bon")
	m.niveau = 50
	h.position = au_sol(0, -60)
	h.tourne_vers(Vector3.FORWARD)
	await coup()
	await images(60)
	verifie(m.sol.creuse_total == 0, "niveau 50, coup normal : le sol tient bon")
	await coup(70)
	await images(90)
	print("points creusés : %d, fond à %.1f m" % [m.sol.creuse_total, -m.sol.trou(0, -90)])
	verifie(m.sol.creuse_total > 100 and -m.sol.trou(0, -90) < -3.0, "niveau 50, coup chargé : le sol est emporté")
	verifie(m.sol.trou(40, -90) == 0.0, "le sol est intact sur les côtés")
	h.position = Vector3(0, 0.5, -90)
	await images(60)
	var fond := h.position.y - m.hauteur_neuve(h.position.x, h.position.z)
	verifie(fond < -2.5 and fond > -8.0, "le héros descend dans la tranchée (%.1f m)" % fond)
	h.entree = Vector2(1, 0)
	m.camera.lacet = 0.0
	await images(150)
	h.entree = Vector2.ZERO
	fond = h.position.y - m.hauteur_neuve(h.position.x, h.position.z)
	verifie(fond > -0.5, "et il en ressort à pied (%.1f m)" % fond)
	h.fige = true
	# Un bâtiment dont on retire le sol s'écroule.
	var b := m.batiments[24]
	verifie(b.restants == b.total, "bâtiment témoin intact")
	m.arrache_sol(b.position, 14.0, 5.0, Vector3.ZERO)
	await images(6)
	verifie(b.restants == 0, "sans sol dessous, un bâtiment s'écroule (%d/%d)" % [b.restants, b.total])
	# Victoire quand les trois antennes sont tombées.
	m.niveau = 50
	for a in m._antennes:
		m.frappe_zone(a.position + Vector3(0, 3, 3), 16.0, 500.0, Vector3.FORWARD * 10)
		await images(4)
	verifie(m.fini, "la partie est gagnée quand les trois tours de NORMA sont tombées")


## Le compteur de casse : rien ne doit lui échapper, et chacun ses dégâts.
func casse() -> void:
	var m := monde()
	m.en_jeu = true
	m.machine.set_physics_process(false)
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for k in m.batiments.size():
		if m.batiments[k].metier == "" and (m.batiments[k].camp == Casse.Camp.VILLAGE) != (k < Village.MAISONS.size()):
			verifie(false, "camp du bâtiment %d" % k)
	var perdus := {}
	var ruines: Array[Batiment] = []
	m.casse.bloc_perdu.connect(func(b: Batiment, n: int) -> void: perdus[b] = int(perdus.get(b, 0)) + n)
	m.casse.batiment_ruine.connect(func(b: Batiment) -> void: ruines.append(b))
	var maison := m.batiments[0]
	var tour := m._antennes[0]
	for b: Batiment in [maison, tour]:  # Tout le rez-de-chaussée : le reste tombe par pans.
		for i in b.total:
			if b.cases[i].y == 0:
				b._retire(i)
	await images(10)
	verifie(maison.restants == 0 and perdus.get(maison, 0) == maison.total, "maison rasée : tous ses blocs comptés, pans compris (%d/%d)" % [perdus.get(maison, 0), maison.total])
	verifie(m.casse.combien_de("bois", Casse.Camp.VILLAGE) == maison.total and m.casse.combien_de("bois", Casse.Camp.NORMA) == 0, "le bois du hameau est au village")
	verifie(m.casse.combien_de("brique", Casse.Camp.NORMA) >= tour.total * 0.8 and m.casse.combien_de("brique", Casse.Camp.VILLAGE) == 0, "les briques de l'antenne sont à NORMA")
	verifie(m.casse.combien_de("vitre", Casse.Camp.VILLAGE) == maison._vitres.size(), "les vitres sont comptées")
	verifie(ruines.count(maison) == 1 and ruines.count(tour) == 1, "chaque ruine s'annonce une seule fois")
	var autre := m.batiments[1]
	autre.par_heros = false
	var avant := m.casse.combien_de("bois", Casse.Camp.VILLAGE)
	for i in 5:
		autre._retire(i)
	await images(4)
	verifie(perdus.get(autre, 0) >= 5 and m.casse.combien_de("bois", Casse.Camp.VILLAGE) == avant, "ce que NORMA casse n'est pas compté au héros")
	var caisses := m.objets.filter(func(o: Objet) -> bool: return o.quoi == "caisse")
	caisses[0].encaisse(99.0, Vector3.UP, m)
	caisses[1].use(999.0, Vector3.UP, m)
	verifie(m.casse.combien_de("caisse", Casse.Camp.NORMA) == 1, "une caisse cassée par le héros, l'autre par un tir")
	var voiture: Objet = m.objets.filter(func(o: Objet) -> bool: return o.vehicule and o.position.z > Monde.VILLE_Z)[0]
	voiture.encaisse(99.0, Vector3.UP, m)
	verifie(m.casse.combien_de(voiture.quoi, Casse.Camp.VILLAGE) == 1, "une voiture du village")
	m.ajoute_ennemi(Vector3(0, 1, 0), Ennemi.Type.ROQUETTE)
	m.ennemis[-1].encaisse(99.0, Vector3.UP * 5.0)
	verifie(m.casse.combien_de("roquettiste", Casse.Camp.NORMA) == 1, "un employé renvoyé")
	await _essai_ardoise()


## Lit le dialogue ouvert en entier. choix : le bouton pris à chaque question.
func _lis(choix := 0) -> void:
	var d := _scene_ouverte()
	while is_instance_valid(d) and not d._fin:
		if d._choix:
			await images(30)
			if is_instance_valid(d) and d._choix:
				d._choix.get_child(choix).pressed.emit()
		else:
			d.avance()
		await images(10)
	for i in 60:  # Le jeu ne reprend la main qu'une fois la boîte refermée.
		if not is_instance_valid(d):
			break
		await images(1)
	await images(2)


## Passe les dialogues jusqu'à ce que la mission en soit là.
func _lis_jusqu_a(la: Callable) -> void:
	for k in 200:
		if la.call():
			return
		await _lis()
		await images(5)
	verifie(false, "la mission avance")


## Un pas du robot de la mission : il suit la flèche et tape.
var _bloque := 0
var _etait_la := Vector3.INF


func _robot_mission(i: int) -> void:
	var m := monde()
	var h := m.heros
	h.bouton_frappe = false
	if h.carrure.points > 0:
		h.carrure.ajoute(h.carrure.points % 3)
		h.sculpte()
	if m.cible == null or not is_instance_valid(m.cible):
		h.entree = Vector2.ZERO
		return
	if m.mission.etape == Mission.E.BOSS:
		_robot_machine(i)
		return
	var but := m.cible.global_position
	if m.cible is Batiment:
		but = _bloc_bas(m.cible, h.position)
	var v := but - h.position
	v.y = 0
	m.camera.lacet = 0.0
	var u := v.normalized()
	if m.mission.etape in [Mission.E.ARRIVEE, Mission.E.RETOUR]:  # Il ne casse plus rien : s'il n'avance pas, il fait le tour, plus large à chaque fois.
		if i % 180 == 0:
			_bloque = _bloque + 1 if h.position.distance_to(_etait_la) < 4.0 else 0
			_etait_la = h.position
		if _bloque > 0:
			u = u.rotated(Vector3.UP, (1.6 if _bloque % 4 < 2 else -1.6) if (i % 180) < 130 else 0.0)
	elif (i / 90) % 5 == 4:  # Il contourne ce qui le bloque.
		u = u.rotated(Vector3.UP, 0.9)
	h.entree = Vector2(u.x, u.z)
	if m.mission.etape != Mission.E.RETOUR or _bloque > 8:  # Entré dans une maison par un trou, il en ressort comme il y est entré.
		h.bouton_frappe = i % 26 < 5 or i % 260 < 50


func _film() -> Cinema:
	for c in principal.interface.get_children():
		if c is Cinema and not c._finit and not c.is_queued_for_deletion():
			return c
	return null


## Lit l'ouverture comme quelqu'un : un appui pour toute la phrase, un autre pour la suite.
func _lis_film() -> void:
	var c := _film()
	await images(400)
	verifie(_film() == c and c._lus == 0 and c._texte.visible, "sans y toucher, la cinématique attend")
	c._lus = 0
	c.avance()
	await images(40)
	verifie(c._lus == 1 and c._texte.visible, "un appui, et la suite arrive")
	await images(6)
	while _film() and c._lus < 4:
		await images(1)
		c.avance()
	var debut := c._lus
	for k in 60:
		await images(1)
	c.avance()
	verifie(c._lus - debut <= 1, "un appui ne saute pas deux répliques")
	var appuis := 0
	for k in 3000:
		if not is_instance_valid(c) or c._finit:
			break
		if c._invite > 0.2:
			c.avance()
			appuis += 1
		await images(1)
	verifie(_film() == null and appuis >= 4, "on peut la lire jusqu'au bout (%d appuis de plus)" % appuis)
	verifie(Cinema.allure == 1.0, "et tout repart à la bonne allure")
	await images(6)


## Va parler à la mairesse, et lit jusqu'au film.
func _chez_josette() -> void:
	var m := monde()
	if m.mission == null or m.mission.etape != Mission.E.ARRIVEE:
		return
	m.heros.position = m.magasins[0].position + Vector3(3.5, 0.2, 0)
	await images(10)
	await _lis()
	await images(10)


func _passe_film() -> void:
	if _film():
		_film()._passer.pressed.emit()
	await images(6)


func _joue_mission(choix: int) -> Dictionary:
	var m := monde()
	var r := {"etapes": {}, "scenes": 0, "i": 0}
	var derniere := -1
	var arrivee := 0.0
	var tues := {}
	while m.mission and m.mission.etape != Mission.E.FIN and r.i < 60 * 400:
		if _film():
			r.films = r.get("films", 0) + 1
			if choix > 0:  # La première fois, il regarde tout ; ensuite, il passe.
				await _passe_film()
			else:
				while _film():
					await images(5)
			continue
		if _scene_ouverte():
			r.scenes += 1
			m.heros.bouton_frappe = false
			m.heros.entree = Vector2.ZERO
			await _lis(choix)
			await images(40)
			continue
		if m.heros.panne.active() or principal.interface._iris.visible or monde() != m:  # Une panne : le monde revient en arrière.
			await images(1)
			m = monde()
			continue
		if choix == 1 and not tues.has(m.mission.etape) and m.mission.etape == derniere and m.temps - arrivee > 4.0 and m.mission.sauvable() and m.sauvegarde.existe():
			tues[m.mission.etape] = true  # La deuxième fois, il tombe en panne à chaque étape.
			var gardee: Dictionary = m.sauvegarde.lis()
			await _meurt()
			m = monde()
			verifie(m.mission != null and m.mission.etape == gardee.mission.etape and not _film(), "panne à l'étape %s : il y revient, sans revoir le film" % Mission.E.keys()[derniere])
			verifie(gardee.mission.etape == derniere, "et l'étape avait été gardée à son début")
			continue
		if m.mission.etape != derniere:
			if derniere >= 0:
				r.etapes[Mission.E.keys()[derniere]] = roundi(m.temps - arrivee)
			arrivee = m.temps
			derniere = m.mission.etape
		r.i += 1
		_robot_mission(r.i)
		await get_tree().physics_frame
	m.heros.bouton_frappe = false
	m.heros.entree = Vector2.ZERO
	return r


func mission() -> void:
	verifie(Facture.euros(1234567) == "1 234 567 €" and Facture.euros(-900) == "- 900 €" and Facture.euros(1000) == "1 000 €", "les sommes se lisent bien")
	Jeu.factures.clear()
	Jeu.scenes_vues.clear()
	var ecran: Interface = principal.interface
	ecran._lance(-3)
	await images(60)
	var m := monde()
	verifie(m.mission != null and _film() == null and _scene_ouverte() == null and not m.heros.fige, "on arrive au village sans film")
	verifie(m.mission.etape == Mission.E.ARRIVEE and m.cible == m.magasins[0], "et la flèche mène à Josette")
	var garde: Ennemi = m.ennemis.filter(func(e: Ennemi) -> bool: return e.position.z > -40.0)[0]
	_met(garde.position + Vector3(2.5, 0.3, 0), Vector3.FORWARD)
	var vie := m.heros.vie
	await images(240)
	verifie(m.heros.vie == vie and not garde._alerte and m.mission.treve, "les gardes le laissent passer")
	verifie(m.mission.sauvable() and int(m.mission.sauve().etape) == -1, "l'arrivée se garde aussi")
	await _chez_josette()
	verifie(_film() != null and m.heros.fige and not m.heros.visible, "Josette raconte, et le film montre ce qui s'est passé avant lui")
	await _lis_film()
	verifie(m.heros.visible and m.habitants.all(func(x: Habitant) -> bool: return x.visible) and m.mission.baraques.all(func(b: Batiment) -> bool: return b.visible), "tout est revenu comme avant")
	verifie(_scene_ouverte() != null and m.heros.fige and m.camera.current, "puis on se retrouve devant l'étal")
	verifie(m.mission.baraques.size() == 4 and m.mission.agences.size() == 2, "quatre baraques et deux agences à raser (%d, %d)" % [m.mission.baraques.size(), m.mission.agences.size()])
	verifie((m.mission.baraques + m.mission.agences).all(func(b: Batiment) -> bool: return b.camp == Casse.Camp.NORMA), "aucune maison du village dans les objectifs")
	verifie(m.machine.encaisse(m.machine.position, 9.0, 99.0, Vector3.UP) == 0 and not m.machine.visible, "le Tamanorme n'est pas encore là")
	var depart := m.heros.position
	m.heros.position = m.livraisons.sol(Livraisons.COMPTOIR)
	verifie(not m.livraisons.proche(), "pas de livraison tant que Chouquette n'est pas rentrée")
	m.heros.position = depart
	var toits := 0
	var avant := 0
	for x in range(-24, 25, 6):
		for z in range(-90, 1, 6):
			for k in 5:
				var c := Vector3(x, 0, z)
				toits += int(not m.mission._a_ciel_ouvert(m.mission._degage(c, k * TAU / 5.0)) and m.mission._a_ciel_ouvert(c))
				avant += int(not m.mission._a_ciel_ouvert(c + Vector3(cos(k * TAU / 5.0), 0, sin(k * TAU / 5.0)) * 11.0))
	verifie(toits == 0 and avant > 0, "aucun renfort ne se pose sur un toit (%d, contre %d sans regarder)" % [toits, avant])
	for passage in 3:
		seed(40 + passage)
		var r := await _joue_mission(passage)
		m = monde()
		print("  passage %d : %.0f s de jeu, niveau %d, %d dialogues, pannes %d, étapes %s" % [passage + 1, m.temps, m.niveau, r.scenes, m.siestes, r.etapes])
		verifie(m.mission != null and m.mission.etape == Mission.E.FIN, "passage %d : la mission va au bout" % (passage + 1))
		verifie(m.machine.vaincue and m.chats_sauves >= 1, "le Tamanorme est démonté et Chouquette rentrée")
		if m.mission == null or m.mission.etape != Mission.E.FIN:
			print("  le robot est arrêté en %s, cible en %s" % [m.heros.position, m.cible.global_position if m.cible else "rien"])
			for b in m.batiments:
				if not b.detruit and b.position.distance_to(m.heros.position) < 12.0:
					print("  à côté : ", b.position, b.taille)
			return
		await images(20)
		verifie(_scene_ouverte() != null, "Josette remercie")
		await _lis()
		await images(60)
		var p := ecran._popup as FeuilleFacture
		verifie(p != null and get_tree().paused, "la facture arrive, le jeu attend")
		if p == null:
			return
		var f := p.facture
		var somme := 0
		for l in f.lignes:
			somme += int(l.total)
		for l in f.lignes:
			print("    %-40s %4d x %6d = %8d" % [l.nom, l.combien, l.prix, l.total])
		print("    village -%d, total %d, record %d, %s" % [f.ardoise, f.total, f.record, f.rang()])
		verifie(somme == f.degats and f.total == maxi(0, f.degats - f.ardoise), "les lignes font le total")
		if passage == 0:
			verifie(f.nouveau and f.record == 0 and Jeu.factures[Mission.NOM] == f.total, "premier record enregistré")
			await images(400)
		else:
			await images(60)
			var e := InputEventMouseButton.new()
			e.pressed = true
			p._gui_input(e)
		await images(40)
		verifie(p.finie and p._tampon.visible and p._somme.text == Facture.euros(f.total), "le tampon tombe et le bon total est affiché")
		verifie(not (p._bas.get_child(0) as Button).disabled, "les boutons marchent")
		if passage < 2:
			Jeu.factures[Mission.NOM] = 1 if passage == 0 else 99999999
			(p._bas.get_child(1) as Button).pressed.emit()
			await images(60)
			verifie(monde() != m and monde().mission != null and _scene_ouverte() != null, "on peut la rejouer tout de suite")
		else:
			verifie(not f.nouveau and f.record == 99999999, "un record plus haut reste à battre")
			(p._bas.get_child(0) as Button).pressed.emit()
			await images(30)
			verifie(m.mission == null and not get_tree().paused and m.en_jeu and m.cible == m._antennes[0], "ou continuer librement, vers l'antenne")


## Les dégâts chez les gens : comptés à part, au double, et retirés.
func _essai_ardoise() -> void:
	var m := monde()
	var avant := Facture.new(m, "essai")
	for k in 10:
		m.batiments[2]._retire(k)
	await images(4)
	var f := Facture.new(m, "essai")
	verifie(avant.total - f.total >= 10 * int(Facture.PRIX.bois[1]) and avant.total - f.total == f.ardoise - avant.ardoise and f.degats == avant.degats, "casser chez les gens fait baisser le total (%d)" % f.total)
	Jeu.factures.erase("essai")


## Tourne le film d'une compétence de l'arbre (voir films_competences.gd) : son nom dans Competences.S,
## puis « une image sur combien », pour un brouillon.
func film_competence() -> void:
	var f: Node = load("res://tests/films_competences.gd").new()
	f.principal = principal
	f.essai = self
	add_child(f)
	var args := OS.get_cmdline_user_args()
	await f.tourne(args[1], int(args[2]) if args.size() > 2 else 1)


## Il vole, où qu'il soit.
func _decolle_ici(h: Heros) -> void:
	h.veut_sauter = true
	h.saut_tenu = true
	await _attend(func() -> bool: return h.envol.vole, 90)
	h.saut_tenu = false


## Regarde les cinématiques en accéléré, pour régler les plans.
func captures_films() -> void:
	RenderingServer.render_loop_enabled = false
	var quoi: String = OS.get_cmdline_user_args()[1] if OS.get_cmdline_user_args().size() > 1 else ""
	var pas := int(OS.get_cmdline_user_args()[2]) if OS.get_cmdline_user_args().size() > 2 else 40
	principal.interface._lance(-3)
	await images(20)
	var m := monde()
	await _chez_josette()
	if quoi in ["", "arrivee"]:
		await _filme_tout("arrivee", pas)
	else:
		await _passe_film()
	await images(10)
	await _lis()
	await images(20)
	await _lis()
	await images(30)
	m.heros.position = au_sol(1, -26)
	m.heros.tourne_vers(Vector3(0, 0, -1))
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	if quoi in ["", "vagues"]:
		for k in 2:
			m.mission._vague()
			await _filme_tout("vague%d" % (k + 1), pas)
			await images(200)
			await photo("/tmp/film/vague%d-apres" % (k + 1))
			for e in m.ennemis.duplicate():
				m.retire_ennemi(e)
	if quoi in ["", "boss"]:
		for b in m.mission.baraques:
			b.frappe(b.position, 30.0, 999.0, Vector3.UP)
		m.mission._passe(Mission.E.FOURRIERE)
		m.heros.position = au_sol(6, -57)
		m.heros.tourne_vers(Vector3(1, 0, -1))
		await images(30)
		m.mission._chat_tombe()
		await _filme_tout("boss", pas)
	RenderingServer.render_loop_enabled = true


func _filme_tout(nom: String, pas: int) -> void:
	var k := 0
	var temps := 0
	while pas == 0 and _film():  # Une image par phrase, quand elle est toute écrite, et une de temps en temps quand personne ne parle.
		await images(1)
		temps += 1
		var c := _film()
		if c and pas == 0 and (c._invite > 1.6 or not c._tient and temps % 40 == 0):
			await photo("/tmp/film/%s-%02d" % [nom, k])
			k += 1
			if _film() and c._tient:
				c.avance()
	while _film():
		await photo("/tmp/film/%s-%02d" % [nom, k])
		for i in pas:
			await images(1)
			temps += 1
			if _film() and _film()._invite > 2.5:  # Quelqu'un qui lit, puis touche.
				_film().avance()
		k += 1
	print("  %s : %.1f s" % [nom, temps / 60.0])


# --- Le début de l'histoire ------------------------------------------------------

## Le geste d'une leçon, fait par les vrais boutons. Appelé jusqu'à ce qu'elle soit réussie.
func _fait_lecon(m: Debut, i: int) -> void:
	var ui: Interface = principal.interface
	var h := m.heros
	match m.etape:
		Debut.E.MARCHER:
			m.camera.lacet = 0.0
			h.entree = Vector2(0, -1).rotated(i * 1.6)
			await images(40)
		Debut.E.REGARDER:
			h.entree = Vector2.ZERO
			await _glisse_doigt(Vector2(700, 300), Vector2(980, 300))
		Debut.E.SAUTER:
			await doigt(ui._pos_saut())
			await images(70)
		Debut.E.CASSER:
			var reste := m._caisses.filter(func(o: Variant) -> bool: return is_instance_valid(o) and not o._parti)
			if not reste.is_empty():
				await images(80 if i == 0 else 0)
				var o: Objet = reste[0]
				_met(au_sol(o.position.x, o.position.z + 1.5), Vector3.FORWARD)
				await images(4)
				await doigt(ui._pos_frappe())
				await images(30)
		Debut.E.CHARGER:
			_met(au_sol(2, -8), Vector3.FORWARD)
			h.bouton_frappe = true
			await images(90)
			h.bouton_frappe = false
			await images(50)
		Debut.E.FAUCHER:
			_met(au_sol(3, -18.2), Vector3.FORWARD)
			await images(4)
			await _glisse_doigt(ui._pos_frappe(), ui._pos_frappe() + Vector2(-90, 0))
			await images(60)
		Debut.E.PIQUER:
			await doigt(ui._pos_saut())
			await images(14)
			await doigt(ui._pos_frappe())
			await images(80)
		Debut.E.ROULER:
			while m._coussin_t < 0.95 and m.etape == Debut.E.ROULER and m.bravo <= 0.0:
				await images(1)
			await doigt(ui._pos_roulade())
			await images(60)
		Debut.E.SPRINTER:
			if not h.turbo:
				await doigt(ui._pos_fonce())
			m.camera.lacet = 0.0
			h.entree = Vector2(0, -1).rotated(i * PI / 2)
			await images(40)
		Debut.E.BORNE:  # Il y va à pied.
			m.camera.lacet = 0.0
			var d: Vector3 = m.cible.position - h.position
			h.entree = Vector2(d.x, d.z).normalized()
			await images(30)


func _glisse_doigt(de: Vector2, vers: Vector2) -> void:
	var ui: Interface = principal.interface
	var e := InputEventScreenTouch.new()
	e.index = 6
	e.position = de
	e.pressed = true
	ui._input(e)
	for k in 12:
		var g := InputEventScreenDrag.new()
		g.index = 6
		g.position = de.lerp(vers, (k + 1) / 12.0)
		g.relative = (vers - de) / 12.0
		ui._input(g)
		await images(1)
	e = e.duplicate()
	e.position = vers
	e.pressed = false
	ui._input(e)


## Lit un film à toute allure, sans en sauter une réplique.
func _devore_film() -> int:
	var c := _film()
	var lues := 0
	for k in 60 * 120:
		if not is_instance_valid(c) or c._finit:
			break
		if c._tient:
			var avant := c._lus
			c.avance()
			lues += c._lus - avant
		await images(1)
	await images(2)
	return lues


func histoire() -> void:
	var ui: Interface = principal.interface
	Sauvegarde.dossier = "user://essai_histoire"
	Sauvegarde.sur_disque = true
	for c: String in Sauvegarde.CASES:
		Sauvegarde.efface(c)
	var gris := func() -> float: return Formes.materiau_sol().get_shader_parameter("fadeur")
	ui._lance(-5)
	await images(60)
	var m := monde() as Debut
	verifie(m != null and _film() != null and m.partie == -5, "« Histoire » s'ouvre sur le film du monde heureux")
	var lues := await _devore_film()
	verifie(lues == 8, "huit phrases à lire (%d)" % lues)
	verifie(gris.call() == 0.0, "le film a tout rangé, couleurs comprises")
	verifie(_film() != null and m.heros.automate.eteint, "puis la décharge : Ibrek ne bouge plus")
	verifie(not m.horloge.has_meta("marche"), "l'horloge de pépé est arrêtée")
	lues = await _devore_film()
	verifie(lues == 46, "toutes les phrases à lire (%d)" % lues)
	var h := m.heros
	verifie(not h.automate.eteint and h.gisant == 0.0 and h.is_physics_processing() and h.automate._cotes[0].main.visible, "il est réparé, et debout")
	verifie(_scene_ouverte() != null and m.camera.current and h.fige, "Odile et lui font connaissance")
	verifie(not m.sauvable(), "pas de sauvegarde pendant les scènes")
	await _lis()
	verifie(m.etape == Debut.E.MARCHER and not h.fige and not h._prise.visible, "première leçon, les mains vides")
	var xp := m.xp
	for e in range(Debut.E.MARCHER, Debut.E.ROUTE):
		var nom: String = Debut.E.keys()[e]
		if m.etape != e:
			verifie(false, "on en est à la leçon %s (%s)" % [nom, Debut.E.keys()[m.etape]])
			return
		verifie(not m.lecon().is_empty() and ui.quetes._grand_texte == "", "%s : la carte est là" % nom)
		await doigt(ui._pos_planche())
		verifie(not h.planche.active, "%s : pas de planche" % nom)
		if e == Debut.E.CASSER:
			verifie(h._prise.visible, "Odile lui a donné le maillet de pépé")
			await _essai_reprise_lecon()
			m = monde() as Debut
			h = m.heros
		if e == Debut.E.ROULER:  # D'abord sans rien faire : ça ne compte pas, et ça ne fait pas mal.
			h.entree = Vector2.ZERO
			while m._coussin_t < 0.0:
				await images(1)
			while m._coussin_t > 0.0:
				await images(1)
			verifie(m.fait == 0.0 and h.vie == Heros.VIE_MAX, "un coussin sur la tête ne compte pas, et ne blesse pas")
		var i := 0
		while m.etape == e and _scene_ouverte() == null and i < 40:
			if m.bravo > 0.0:
				h.entree = Vector2.ZERO
				await images(1)
				continue
			await _fait_lecon(m, i)
			i += 1
		verifie(m.etape != e or _scene_ouverte() != null, "%s : réussie en %d gestes" % [nom, i])
	verifie(m.xp == xp and m.niveau == 1, "l'entraînement ne fait pas monter de niveau")
	h.entree = Vector2.ZERO
	verifie(m.reprises.points[m.reprises.actif].nom == "la cour d'Odile" and m.reprises.points.size() == 2, "la borne de la leçon est allumée")
	verifie(_scene_ouverte() != null and var_to_str(_scene_ouverte()._file).contains("morceaux"), "Odile explique à quoi elle sert")
	await _lis()
	verifie(_scene_ouverte() != null and not m.ouvert, "Odile a quelque chose à demander, le portail est fermé")
	verifie(var_to_str(Repliques.scene("histoire_quete")).contains("[b]pépé[/b]"), "elle nomme pépé")
	await _lis()
	verifie(m.etape == Debut.E.ROUTE and m.ouvert and m.cible != null, "le portail s'ouvre sur la route")
	await images(60)
	verifie(m.sauvegarde.lis().get("debut", -1) == Debut.E.ROUTE, "et la partie est gardée")
	h.turbo = true
	m.camera.lacet = 0.0
	var t := 0
	while is_instance_valid(h) and monde() == m and t < 60 * 60:
		var d := Vector3(0, 0, -110) - h.position
		h.entree = Vector2(d.x, d.z).normalized()
		await images(1)
		t += 1
	verifie(not is_instance_valid(h), "au bout de la route, le hameau (%.0f s de marche)" % (t / 60.0))
	await images(30)
	await _suite_au_hameau()


## Quitter au milieu d'une leçon, puis « Continuer ».
func _essai_reprise_lecon() -> void:
	var ui: Interface = principal.interface
	await images(60)
	verifie(ui._nom_partie(Sauvegarde.ouvre("histoire")) == "Histoire, chez Odile", "la leçon est gardée sur le téléphone")
	ui._quitte()
	await images(60)
	ui._continue_partie(Sauvegarde.ouvre("histoire"))
	await images(40)
	var m := monde() as Debut
	verifie(m != null and m.etape == Debut.E.CASSER and _film() == null and _scene_ouverte() == null, "« Continuer » ramène à la même leçon, sans film")
	for k in 300:
		if not m.heros.panne.active():
			break
		await images(1)
	verifie(m.heros.planche.verrouillee and m.heros._prise.visible and m.histoire, "avec le maillet, et sans la planche")


func _suite_au_hameau() -> void:
	var ui: Interface = principal.interface
	var m := monde()
	verifie(not m is Debut and m.mission != null and m.partie == -5 and m.histoire, "la première mission commence, dans l'histoire")
	verifie(_film() == null and m.mission.etape == Mission.E.ARRIVEE, "sans film à l'arrivée")
	await _chez_josette()
	verifie(_film() != null, "c'est Josette qui raconte")
	await _passe_film()
	var d := _scene_ouverte()
	verifie(d != null and not var_to_str(d._file).contains("Ibrek comment"), "sans refaire les présentations")
	await _lis()
	await _lis()
	verifie(m.mission.etape == Mission.E.CAISSES and not m.mission._attend, "et la mission se joue")
	verifie(m.niveau == 1, "au niveau 1 (%d)" % m.niveau)
	await images(50)
	verifie(m.sauvegarde.lis().partie == -5 and not m.sauvegarde.lis().has("debut"), "la case « Histoire » passe au hameau")
	verifie(Sauvegarde.ouvre("mission").is_empty(), "sans toucher à celle de la première mission")
	await doigt(ui._pos_planche())
	m.heros.monte_descend()
	verifie(not m.heros.planche.active and not ui._atelier_visible(), "toujours pas de planche")
	m.heros.planche.points = 2
	verifie(not ui._atelier_visible(), "ni d'atelier")
	# Droit à la fin de la mission : elle a son propre essai.
	_au_calme(m)
	m.mission._pose_fourriere()
	m.mission.chat.visible = true
	m.mission._finit()
	await images(10)
	await _lis()
	await images(30)
	verifie(ui._popup is FeuilleFacture and ui._popup.boutons.size() == 2, "la facture propose de continuer l'histoire")
	ui._popup.boutons[0].pressed.emit()
	await images(5)
	verifie(_scene_ouverte() != null, "Odile repense à la porte")
	await _lis()
	verifie(not m.heros.planche.verrouillee and m.mission == null, "la planche est débloquée")
	await images(40)
	await doigt(ui._pos_planche())
	await images(5)
	verifie(m.heros.planche.active, "et son bouton marche")
	await images(200)
	ui._quitte()
	await images(60)
	ui._continue_partie(Sauvegarde.ouvre("histoire"))
	await images(60)
	m = monde()
	verifie(m.partie == -5 and m.histoire and not m.heros.planche.verrouillee and m.mission == null, "elle le reste après « Continuer »")
	# Quelqu'un de pressé : il passe tout.
	ui.recommencer.emit()
	await images(20)
	Sauvegarde.efface("histoire")
	ui._lance(-5)
	await images(60)
	await _passe_film()
	await images(4)
	verifie(_film() != null and Formes.materiau_sol().get_shader_parameter("fadeur") == 0.0, "le premier film passé, voilà le deuxième")
	await _passe_film()
	await images(4)
	_scene_ouverte().termine()
	await images(60)
	var n := monde() as Debut
	verifie(n.etape == Debut.E.MARCHER and not n.heros.automate.eteint and n.heros.is_physics_processing(), "tout passé, on arrive quand même debout à la première leçon")
	await images(40)
	await doigt(ui.lecon._bouton().get_center())
	await images(20)
	verifie(ui._popup != null and get_tree().paused, "« Passer » demande d'abord")
	ui._reprend()
	n.passe_tout()
	await images(5)
	verifie(_scene_ouverte() != null, "puis va droit à la quête")
	await _lis()
	verifie(n.etape == Debut.E.ROUTE and n.heros._prise.visible, "le maillet en main")
	for c: String in Sauvegarde.CASES:
		Sauvegarde.efface(c)


func captures_histoire() -> void:
	RenderingServer.render_loop_enabled = false
	var args := OS.get_cmdline_user_args()
	var quoi: String = args[1] if args.size() > 1 else ""
	var pas := int(args[2]) if args.size() > 2 else 40
	if quoi == "planche":
		await _captures_planche()
		return
	if quoi == "textes":  # Le réveil et la quête, réplique par réplique.
		principal.interface._lance(-5)
		await images(30)
		await _passe_film()
		await _passe_film()
		await images(20)
		_scene_ouverte().termine()
		await images(30)
		for nom: String in ["histoire_reveil", "histoire_quete"]:
			var d: SceneDialogue = principal.interface.dialogue(nom)
			await images(20)
			var k := 0
			while is_instance_valid(d) and not d._fin:
				if d._choix:
					await images(30)
					await photo("/tmp/film/%s-%02d" % [nom, k])
					d._choix.get_child(d._choix.get_child_count() - 1).pressed.emit()
				else:
					d.avance()
					await images(24)
					await photo("/tmp/film/%s-%02d" % [nom, k])
					d.avance()
				k += 1
				await images(12)
			await images(60)
		return
	principal.interface._lance(-5)
	await images(30)
	if quoi in ["", "monde"]:
		await _filme_tout("monde", pas)
		if quoi != "":
			return
	else:
		await _passe_film()
	if quoi in ["", "trouvaille"]:
		await _filme_tout("trouvaille", pas)
		if quoi != "":
			return
	else:
		await _passe_film()
	await images(20)
	await photo("/tmp/film/reveil")
	_scene_ouverte().termine()
	await images(30)
	var m := monde() as Debut
	principal.interface._touches = true
	for e in range(Debut.E.MARCHER, Debut.E.ROUTE):
		if quoi == "route":
			break
		if e != m.etape:
			m._passe(e as Debut.E)
		if e in [Debut.E.CASSER, Debut.E.CHARGER, Debut.E.FAUCHER]:
			_met(au_sol(1, -4 if e != Debut.E.FAUCHER else -11), Vector3.FORWARD)
		await images(95)
		await photo("/tmp/film/lecon-%d" % e)
		if e == Debut.E.ROULER:
			while m._coussin_t < 0.85:
				await images(1)
			await photo("/tmp/film/lecon-%d-rouge" % e)
		elif e == Debut.E.BORNE:
			_met(m.cible.position + Vector3(0.9, 0, 2.6), Vector3.FORWARD)
			await images(24)
			await photo("/tmp/film/lecon-borne")
			while _scene_ouverte() == null:
				await images(1)
			for k in 9:
				await images(24)
				_scene_ouverte().avance()
				await images(30)
				await photo("/tmp/film/borne-%d" % k)
				_scene_ouverte().avance()
			await images(60)
			_scene_ouverte().termine()  # La quête a sa propre série.
			await images(60)
			m._passe(e as Debut.E)
			await images(10)
		elif e != Debut.E.FAUCHER:
			m.fait = Debut.LECONS[e][2]
			await images(24)
			if e == Debut.E.MARCHER:
				await photo("/tmp/film/lecon-bravo")
		else:
			await _fait_lecon(m, 0)
			await photo("/tmp/film/lecon-fauche")
	principal.interface.lecon.touche(principal.interface.lecon._bouton().get_center())
	await images(40)
	await photo("/tmp/film/passer")
	principal.interface._reprend()
	m._quete()
	await images(20)
	for k in 7:
		_scene_ouverte().avance()
		await images(60)
		await photo("/tmp/film/quete-%d" % k)
		_scene_ouverte().avance()
		await images(20)
	if _scene_ouverte():
		_scene_ouverte().termine()
	await images(80)
	_met(au_sol(0, -30), Vector3.FORWARD)
	await images(30)
	await photo("/tmp/film/route")
	_met(au_sol(0, -72), Vector3.FORWARD)
	await images(30)
	await photo("/tmp/film/route-bout")


func _captures_planche() -> void:
	await images(90)
	await photo("/tmp/film/menu")
	principal.interface._lance(-5)
	await images(30)
	await _passe_film()
	await images(4)
	await _passe_film()
	await images(4)
	_scene_ouverte().termine()
	await images(20)
	principal._au_hameau()
	await images(30)
	await _chez_josette()
	await _passe_film()
	await images(4)
	await _lis()
	await images(20)
	await _lis()
	await images(40)
	await photo("/tmp/film/hameau")
	var m := monde()
	_au_calme(m)
	m.mission._pose_fourriere()
	m.mission.chat.visible = true
	m.mission._finit()
	await images(10)
	await _lis()
	for k in 400:
		if principal.interface._popup is FeuilleFacture:
			break
		await images(1)
	await images(260)
	await photo("/tmp/film/facture")
	principal.interface._popup.boutons[0].pressed.emit()
	await images(20)
	for k in 3:
		_scene_ouverte().avance()
		await images(50)
		await photo("/tmp/film/planche-%d" % k)
		_scene_ouverte().avance()
		await images(20)
	if _scene_ouverte():
		_scene_ouverte().termine()
	await images(50)
	await photo("/tmp/film/planche-la")


func captures_mission() -> void:
	RenderingServer.render_loop_enabled = false
	var ecran: Interface = principal.interface
	await images(60)
	await photo("menu")
	ecran._lance(-3)
	await images(40)
	var m := monde()
	Jeu.scenes_vues["arrivee"] = true
	await images(110)
	await photo("mission-arrivee")
	await _chez_josette()
	await _photos_lues({0: "flashback-vaches", 2: "flashback-village", 3: "flashback-place", 5: "flashback-chouquette", 6: "flashback-champ", 7: "mission-armee", 8: "flashback-fuite", 11: "flashback-baraques", 12: "mission-voiture", 15: "flashback-depart", 17: "flashback-loyer", 23: "flashback-audiences"})
	await images(150)
	await photo("mission-josette")
	await _lis()
	await images(60)
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.heros.position = au_sol(0, -24)
	m.mission._passe(Mission.E.BARAQUES)
	await images(110)
	await photo("mission-radio")
	for b in m.mission.baraques:
		for k in b.total:
			b._retire(k)
	await _lis_jusqu_a(func() -> bool: return _film() != null)
	await _photos_film({110: "mission-dirigeable", 200: "mission-parachutes", 390: "mission-casseroles"})
	await images(10)
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.mission._vagues = Mission.VAGUES
	m.mission._renforts.clear()
	await images(10)
	await _lis()
	await images(60)
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.mission._passe(Mission.E.FOURRIERE)
	m.heros.position = au_sol(4, -60)
	m.heros.tourne_vers(Vector3(1, 0, -0.6))
	m.camera.lacet = -1.0
	m.camera.tangage = 0.02
	await images(90)
	m.camera.tangage = 0.02
	await photo("mission-fourriere")
	m.mission._chat_tombe()
	await _photos_film({60: "mission-chute", 262: "mission-livraison", 400: "mission-titre", 590: "mission-slurp"})
	await _lis()
	await images(60)
	await photo("mission-boss")
	for p in m.machine.parties.duplicate():
		m.machine._detache(p, Vector3.UP * 4.0)
	m.machine._sort_noyau()
	m.machine._envole(Vector3.FORWARD * 9.0)
	await _lis_jusqu_a(func() -> bool: return m.mission.etape == Mission.E.RETOUR)
	m.heros.position = au_sol(0, -34)
	m.camera.lacet = 0.3
	m.heros.entree = Vector2(0.1, 1)
	await images(50)
	await photo("mission-retour")
	m.camera.lacet = PI - 0.5
	m.heros.entree = Vector2(0.0, -1)
	await images(40)
	var oeil := Camera3D.new()
	oeil.fov = 40
	m.add_child(oeil)
	for cote in 2:  # Le chaton de près : de face, puis de dos.
		var h := m.heros
		var devant: Vector3 = h.automate.global_basis.z.normalized() * (-1.0 if cote == 0 else 1.0)
		var la := h.global_position + Vector3.UP * 1.9
		oeil.look_at_from_position(la + devant * 3.6 + devant.cross(Vector3.UP) * 1.3 + Vector3.UP * 0.4, la)
		oeil.make_current()
		principal.interface._hud.visible = false
		await photo("mission-epaule" if cote == 0 else "/tmp/film/epaule-dos")
	m.camera.make_current()
	oeil.queue_free()
	principal.interface._hud.visible = true
	m.heros.entree = Vector2.ZERO
	for k in 260:
		m.casse.compte("bois", Casse.Camp.NORMA, 1, Vector3.ZERO)
	m.casse.compte("vitre", Casse.Camp.NORMA, 17, Vector3.ZERO)
	m.casse.compte("employe", Casse.Camp.NORMA, 18, Vector3.ZERO)
	m.casse.compte("caisse", Casse.Camp.NORMA, 9, Vector3.ZERO)
	m.casse.compte("brique", Casse.Camp.NORMA, 44, Vector3.ZERO)
	m.casse.compte("barriere", Casse.Camp.NORMA, 2, Vector3.ZERO)
	m.casse.compte("explosif", Casse.Camp.NORMA, 2, Vector3.ZERO)
	m.casse.compte("cloture", Casse.Camp.VILLAGE, 5, Vector3.ZERO)
	Jeu.factures[Mission.NOM] = 61200
	m.heros.position = au_sol(-7.5, -20.6)
	await images(20)
	await _lis()
	await images(100)
	await photo("facture-en-cours")
	await images(400)
	await photo("facture")
	RenderingServer.render_loop_enabled = true


## Des images d'une cinématique qui se lit, après tant d'appuis.
func _photos_lues(quand: Dictionary) -> void:
	while _film():
		await images(1)
		var c := _film()
		if c and quand.get(8) == "flashback-fuite" and c._texte.text.begins_with("J'ai crié") and c._lettres > 30.0:  # En pleine course.
			await images(62)
			await photo(quand[8])
			quand.erase(8)
		if c and c._invite > 0.4:
			if quand.has(c._lus):
				await photo(quand[c._lus])
			c.avance()


## Des images d'une cinématique, à tel ou tel moment (en images depuis son début).
func _photos_film(quand: Dictionary) -> void:
	for attente in 90:
		if not _film():
			await images(1)
	var k := 0
	while _film():
		if quand.has(k):
			await photo(quand[k])
			k += 3
		else:
			await images(1)
			k += 1
		if k > quand.keys().max() + 10 and _film():
			await _passe_film()


func photo(nom: String) -> void:
	var saute := not RenderingServer.render_loop_enabled
	if saute:
		RenderingServer.render_loop_enabled = true
		await images(3)
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(nom + ".png" if nom.begins_with("/") else "res://docs/%s.png" % nom)
	print("image ", nom)
	if saute:
		RenderingServer.render_loop_enabled = false


## Un point posé sur le relief.
func au_sol(x: float, z: float) -> Vector3:
	return Vector3(x, monde().hauteur(x, z) + 0.1, z)


func place(x: float, z: float, vers: Vector3, niveau: int) -> void:
	var m := monde()
	m.xp = Puissance.seuil(niveau)
	m.niveau = niveau
	m.heros.change_niveau(niveau)
	m.heros.position = au_sol(x, z)
	m.heros.tourne_vers(vers)
	m.camera._cible = m.heros.position + Vector3.UP * 2
	m.camera.lacet = atan2(-vers.x, -vers.z) + 0.35
	m.camera.tangage = -0.2
	m.heros.vie = 100.0
	await images(50)


func coup(charge := 0) -> void:
	monde().heros.bouton_frappe = true
	await images(4 + charge)
	monde().heros.bouton_frappe = false


## Menu, réglages et pause.
func captures_menu() -> void:
	RenderingServer.render_loop_enabled = false
	Sauvegarde.dossier = "user://essai_menu"
	Sauvegarde.sur_disque = true
	principal.interface.demarre(12)
	await images(60)
	monde().sauvegarde.prend()
	principal.interface.recommencer.emit()
	await images(90)
	await photo("menu")
	principal.interface._lance(12)
	await images(40)
	await photo("partie-en-cours")
	principal.interface._ferme_popup(false)
	Sauvegarde.efface("libre")
	Sauvegarde.sur_disque = false
	principal.interface._choisit_depart()
	await images(40)
	await photo("jeu-libre")
	principal.interface._ferme_popup(false)
	principal.interface._reglages()
	await images(40)
	await photo("reglages")
	principal.interface._ferme_popup(false)
	principal.interface._lance(1)
	await images(90)
	principal.interface.pause()
	await images(40)
	await photo("pause")


func captures() -> void:
	Engine.max_fps = 0
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(110)
	await coup()
	await images(9)
	await photo("debut")
	await place(8, -46, Vector3(1, 0, -0.1), 12)
	await coup()
	await images(16)
	await photo("masse")
	await place(6, -88, Vector3(1, 0, 0.3), 23)
	await coup(70)
	await images(24)
	await photo("enclume")
	await place(2, -176, Vector3(1, 0, 0.9), 34)
	await photo("camionnette")
	await coup(60)
	await images(75)
	await photo("effondrement")
	await place(0, -196, Vector3(-1, 0, 0.55), 50)
	principal.interface._sur_niveau(47, true)
	await images(35)
	await photo("poings")
	await images(200)
	await coup(70)
	await images(40)
	await photo("cataclysme")
	RenderingServer.render_loop_enabled = true


## Un ennemi seul face au héros, dans la plaine du hameau vidée de tout le reste.
func _duel(type: int, z := -22.0) -> Ennemi:
	var m := monde()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.ajoute_ennemi(au_sol(0, z), type)
	var e: Ennemi = m.ennemis[0]
	m.heros.position = au_sol(0, 0)
	m.heros.velocity = Vector3.ZERO
	m.heros.vie = 100.0
	m.heros.panne.arrete()
	m.heros.entree = Vector2.ZERO
	e.set_physics_process(false)  # Il ne bouge pas : seule sa grosse attaque compte.
	return e


func combat() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for o: Objet in m.objets.duplicate():
		if o.position.z > -40.0 and o.position.x < 60.0:
			m.objets.erase(o)
			o.queue_free()
	h.fige = false
	m.niveau = 12
	h.change_niveau(12)
	h.carrure.stats = [4, 4, 3]
	await images(20)
	# Le canon, à découvert : il s'annonce, puis fait très mal.
	var e := _duel(Ennemi.Type.CHAR)
	m.attaques.lance(e, GrossesAttaques.CANON)
	var n := 0
	while m.projectiles._tous.is_empty() and n < 400:
		n += 1
		await images(1)
	verifie(n > 110 and n < 140, "le canon prévient %.1f s avant de tirer" % (n / 60.0))
	await images(60)
	verifie(h.vie < 75.0 and h.vie > 20.0, "à découvert, l'obus fait très mal (%.0f de vie restante)" % h.vie)
	# Le même, derrière une barrière.
	e = _duel(Ennemi.Type.CHAR)
	var o := m._objet("barriere", 0, -2.2)
	await images(20)
	verifie(h.a_couvert, "arrêté derrière un abri, il s'accroupit")
	m.attaques.lance(e, GrossesAttaques.CANON)
	await images(200)
	verifie(h.vie == 100.0, "derrière la barrière, pas une égratignure (%.0f)" % h.vie)
	verifie(not is_instance_valid(o) or o._parti, "mais la barrière y passe")
	# On peut aussi courir de côté au dernier moment.
	e = _duel(Ennemi.Type.CHAR)
	m.camera.lacet = 0.0
	m.attaques.lance(e, GrossesAttaques.CANON)
	await images(98)
	h.entree = Vector2(1, 0)
	await images(100)
	h.entree = Vector2.ZERO
	verifie(h.vie == 100.0, "un écart au dernier moment évite l'obus (%.0f)" % h.vie)
	# La rafale : une benne tient, un coup l'interrompt.
	e = _duel(Ennemi.Type.MITRAILLEUR, -16.0)
	o = m._objet("benne", 0, -2.8)
	await images(20)
	m.attaques.lance(e, GrossesAttaques.RAFALE)
	await images(260)
	verifie(h.vie == 100.0 and is_instance_valid(o) and o.solidite < o._solidite_max - 8.0, "la benne arrête la rafale et s'abîme (%.0f/%.0f)" % [o.solidite, o._solidite_max])
	m.objets.erase(o)
	o.queue_free()
	e = _duel(Ennemi.Type.MITRAILLEUR, -16.0)
	var tombes := _tombes
	m.attaques.lance(e, GrossesAttaques.RAFALE)
	await images(260)
	verifie(h.vie < 80.0 or _tombes > tombes, "à découvert, la rafale fait mal (%.0f de vie restante)" % h.vie)
	e = _duel(Ennemi.Type.MITRAILLEUR, -16.0)
	e.pv = 50.0
	m.attaques.lance(e, GrossesAttaques.RAFALE)
	await images(40)
	e.encaisse(5.0, Vector3.FORWARD * 5.0)
	await images(5)
	verifie(m.attaques.en_cours.is_empty(), "un coup interrompt la rafale")
	# Les bombes : rester dedans fait mal, en sortir suffit.
	e = _duel(Ennemi.Type.ROQUETTE)
	m.attaques.lance(e, GrossesAttaques.BOMBES)
	await images(200)
	verifie(h.vie < 85.0, "rester dans le cercle fait mal (%.0f)" % h.vie)
	e = _duel(Ennemi.Type.ROQUETTE)
	m.attaques.bombarde(h.position, 1.9)
	await images(20)
	h.entree = Vector2(0, 1)
	await images(130)
	h.entree = Vector2.ZERO
	verifie(h.vie == 100.0, "en sortir suffit (%.0f)" % h.vie)
	# Même au sommet, l'obus se sent.
	for niv: int in [1, 23, 50]:
		m.niveau = niv
		h.change_niveau(niv)
		var part := (niv - 1) / 3
		_repartis(part, part, part)
		e = _duel(Ennemi.Type.CHAR)
		m.attaques.lance(e, GrossesAttaques.CANON)
		await images(190)
		verifie(h.vie < 65.0 and h.sieste <= 0.0, "niveau %d : l'obus retire %.0f de vie" % [niv, 100.0 - h.vie])
	_essai_blessures()


## Ce que perd le héros par rafale de cinq balles, selon son niveau et sa Résistance : sert à régler Heros.NORMA.
func _essai_blessures() -> void:
	var h := monde().heros
	var pertes := []
	for s: Array in [[1, 0], [25, 0], [25, 8], [50, 0], [50, 16], [50, 25]]:
		monde().niveau = s[0]
		h.carrure.stats = [0, s[1], 0]
		h.panne.arrete()
		h.vie = 100.0
		for k in 5:
			h.blesse(6.0)
		pertes.append(100.0 - h.vie)
		print("  niveau %d, Résistance %d : une rafale retire %.0f" % [s[0], s[1], pertes[-1]])
	verifie(pertes[0] > 40.0 and pertes[3] > 40.0, "sans Résistance, une rafale fait mal à tout niveau")
	verifie(pertes[2] < pertes[1] * 0.55 and pertes[5] < pertes[3] * 0.3, "la Résistance change tout")
	h.vie = 100.0
	h.blesse(500.0)
	verifie(h.vie > 10.0 and h.sieste <= 0.0, "un seul coup ne le met jamais K.-O. d'un trait")


func captures_combat() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	await place(0, -108, Vector3(0, 0, -1), 23)
	h.carrure.points = 0
	_repartis(8, 7, 7)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for o: Objet in m.objets.duplicate():
		if absf(o.position.x) < 9.0 and o.position.z < -100.0 and o.position.z > -135.0:
			m.objets.erase(o)
			o.queue_free()
	m._objet("barriere", 0, -110.4)
	m._objet("sacs", 5, -114, 0.3)
	m._objet("benne", -6, -116, -0.2)
	m.ajoute_ennemi(au_sol(2, -128), Ennemi.Type.CHAR)
	m.ajoute_ennemi(au_sol(-4, -124), Ennemi.Type.FUSIL)
	m.camera.lacet = 0.25
	m.camera.tangage = -0.3
	m._renfort = 99.0
	await images(150)
	h.vie = 100
	m.attaques.lance(m.ennemis[0], GrossesAttaques.CANON)
	await images(85)
	await photo("combat-canon")
	await images(120)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.ajoute_ennemi(au_sol(-3, -122), Ennemi.Type.MITRAILLEUR)
	h.position = au_sol(3.6, -110)
	await images(40)
	m.attaques.lance(m.ennemis[0], GrossesAttaques.RAFALE)
	await images(125)
	await photo("combat-rafale")
	await images(150)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.ajoute_ennemi(au_sol(1, -124), Ennemi.Type.ROQUETTE)
	await images(60)
	m.attaques.lance(m.ennemis[0], GrossesAttaques.BOMBES)
	await images(80)
	await photo("combat-bombes")


## Pose des témoins (des ennemis) tout autour et vérifie que ceux qui prennent le coup sont dans la zone.
func zones() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	h.fige = false
	for niv: int in [1, 23, 40]:
		m.niveau = niv
		h.change_niveau(niv)
		for charge: bool in [false, true]:
			var e := _duel(Ennemi.Type.FUSIL)
			m.retire_ennemi(e)
			var poses: Array[Ennemi] = []
			h.tourne_vers(Vector3.FORWARD)
			await images(5)
			for x in range(-16, 17, 2):
				for z in range(-60, 9, 2):
					m.ajoute_ennemi(au_sol(x, z), Ennemi.Type.FUSIL)
					var t: Ennemi = m.ennemis[-1]
					t.set_physics_process(false)
					poses.append(t)
			for t in m.structures.duplicate():  # Un pont qui tombe écrase aussi : ce n'est pas le coup.
				m.structures.erase(t)
				t.queue_free()
			for o: Objet in m.objets.duplicate():
				if absf(o.position.x) < 26.0:
					m.objets.erase(o)
					o.queue_free()
			var p := h._portee(niv, charge)
			h._puissante = charge
			h._impact(niv)
			await images(2)
			verifie("coup" in m.zones.visibles(), "niveau %d%s : la zone du coup est au sol" % [niv, ", chargé" if charge else ""])
			await images(60)
			var dehors := 0
			var dedans := 0
			for t in poses:
				if is_instance_valid(t) and t.vole or not is_instance_valid(t):
					dedans += 1
			var long: float = 0.7 + p.rayon * 0.6 + (p.pas * 0.9 + 1.0) * p.rayon
			for x in range(-16, 17, 2):
				for z in range(-60, 9, 2):
					var k := (x + 16) / 2 * 35 + (z + 60) / 2
					var touche: bool = not is_instance_valid(poses[k]) or poses[k].vole
					var ecart: float = maxf(absf(x) - p.rayon, maxf(-z - long, z - p.rayon)) if p.pas > 0 else Vector2(x, z - p.centre.z).length() - p.rayon
					if touche and ecart > 1.0:
						dehors += 1
			verifie(dedans > 0 and dehors == 0, "niveau %d%s : %d touchés, %d hors de la zone" % [niv, ", chargé" if charge else "", dedans, dehors])
			for t in m.ennemis.duplicate():
				m.retire_ennemi(t)
	# La hauteur : un témoin juste sous le sommet affiché est touché, un autre juste au-dessus ne l'est pas.
	for niv: int in [1, 23, 40]:
		m.niveau = niv
		h.change_niveau(niv)
		_duel(Ennemi.Type.FUSIL)
		for t in m.ennemis.duplicate():
			m.retire_ennemi(t)
		h.tourne_vers(Vector3.FORWARD)
		var p := h._portee(niv, false)
		h._zone_du_coup(p, Zones.HEROS, 1.0)
		var haut: float = m.zones.sommet("coup")
		var temoins: Array[Ennemi] = []
		for y: float in [haut - 1.4, haut + 0.6]:
			m.ajoute_ennemi(Vector3(p.centre.x, y, p.centre.z), Ennemi.Type.FUSIL)
			temoins.append(m.ennemis[-1])
			temoins[-1].set_physics_process(false)
		h._puissante = false
		h._impact(niv)
		verifie(temoins[0].vole and not temoins[1].vole, "niveau %d : la zone monte à %.1f m, et le coup aussi" % [niv, haut])
		for t in temoins:
			m.retire_ennemi(t)
	# Les pouvoirs et les menaces ont tous leur zone.
	m.niveau = 40
	for p in 4:
		h.position = au_sol(0, 0)
		h.pouvoirs.remplis(p)
		h.lance_pouvoir(p)
		await images(6)
		verifie(["rot", "boule", "toupie", "plat"][p] in m.zones.visibles(), "%s : zone visible" % Pouvoirs.NOMS[p])
		await images(240)
	verifie(m.zones.visibles().is_empty() and m.zones.get_child_count() == 0, "et tout s'efface ensuite")
	for x: Array in [[Ennemi.Type.CHAR, 0, "obus"], [Ennemi.Type.MITRAILLEUR, 1, "rafale"], [Ennemi.Type.ROQUETTE, 2, "bombe"]]:
		var e := _duel(x[0], -16.0)
		m.attaques.lance(e, x[1])
		await images(40)
		verifie(m.zones.visibles().any(func(c: String) -> bool: return c.begins_with(x[2])), "%s : zone visible" % x[2])
		await images(260)
	var e := _duel(Ennemi.Type.ROQUETTE)
	e._tire(h)
	await images(10)
	verifie(m.zones.visibles().any(func(c: String) -> bool: return c.begins_with("tir")), "une roquette ordinaire annonce où elle éclate")
	m.retire_ennemi(e)
	await images(120)
	m.niveau = 12
	h.position = au_sol(0, 0)
	m.machine.position = au_sol(0, -9)
	m.machine._cap = PI
	m.machine.active = true
	m.machine.set_physics_process(true)
	for a: int in [Machine.Etat.ASPIRE, Machine.Etat.CHARGE, Machine.Etat.BALAIE, Machine.Etat.PIETINE, Machine.Etat.BOUSCULE]:
		m.machine._prepare(a)
		await images(12)
		verifie("machine" in m.zones.visibles(), "Tamanorme, %s : zone visible" % Machine.Etat.keys()[a])


func captures_zones() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	m._renfort = 999.0
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	await place(0, -98, Vector3(0, 0, -1), 34)
	h.carrure.points = 0
	_repartis(12, 11, 10)
	h.equipe(Puissance.Arme.ENCLUME)
	m.camera.lacet = 0.4
	m.camera.tangage = -0.6
	await images(170)
	h.bouton_frappe = true
	await images(62)
	await photo("zone-coup")
	h.bouton_frappe = false
	await images(200)
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	await place(8.2, -79, Vector3(1, 0, 0), 34)
	m.camera.lacet = -1.15
	m.camera.tangage = -0.12
	await images(150)
	h.bouton_frappe = true
	await images(62)
	await photo("zone-hauteur")
	h.bouton_frappe = false
	await images(200)
	m.machine.set_physics_process(true)
	await place(-3, -108, Vector3(0, 0, -1), 40)
	m.camera.lacet = 0.4
	m.camera.tangage = -0.55
	await images(170)
	h.pouvoirs.remplis(3)
	h.lance_pouvoir(3)
	await images(48)
	await photo("zone-plat")
	await images(200)
	h.carrure.stats = [4, 4, 3]
	h.sculpte()
	await place(0, -38, Vector3(0, 0, -1), 12)
	m.machine.position = au_sol(0, -52)
	m.machine._cap = PI
	m.machine.active = true
	m.camera.lacet = 0.35
	m.camera.tangage = -0.5
	await images(170)
	h.position = au_sol(0, m.machine.position.z + 13)
	h.vie = 100
	for a: Array in [[Machine.Etat.CHARGE, "zone-charge", 45], [Machine.Etat.ASPIRE, "zone-aspire", 50]]:
		m.machine._cap = atan2(m.machine.position.x - h.position.x, m.machine.position.z - h.position.z)
		m.machine._prepare(a[0])
		m.camera.lacet = 0.35
		m.camera.tangage = -0.5
		await images(a[2])
		await photo(a[1])
		h.position = au_sol(0, m.machine.position.z + 11)


func roulade() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for o: Objet in m.objets.duplicate():
		if absf(o.position.x) < 20.0:
			m.objets.erase(o)
			o.queue_free()
	h.fige = false
	m.camera.lacet = 0.0
	var e := _duel(Ennemi.Type.CHAR, -20.0)
	h.tourne_vers(Vector3.FORWARD)
	await images(20)
	verifie(h.roule(), "la roulade part")
	await images(2)
	verifie(h.intouchable() and not h.roule(), "intouchable, et pas deux à la fois")
	h.blesse(50.0)
	h.projette(Vector3.UP * 20.0)
	verifie(h.vie == 100.0 and h.velocity.y < 5.0, "un coup au début passe à travers")
	await images(26)
	verifie(h._roule >= 0.0 and not h.intouchable(), "la fin de la roulade est vulnérable")
	await images(10)
	verifie(h._roule < 0.0 and -h.position.z > 5.0 and -h.position.z < 11.0, "elle avance de %.1f m" % -h.position.z)
	verifie(absf(h._modele.rotation.x) < 0.05 and h._modele.position.length() < 0.1, "et il se relève bien droit")
	verifie(not h.roule(), "il faut attendre la recharge")
	var n := 0
	while h.roulade_repos > 0.0 and n < 300:
		n += 1
		await images(1)
	verifie(n > 80 and n < 95, "recharge : %.1f s après la fin" % (n / 60.0))
	# Dans la direction du manche, et en annulant un coup en préparation.
	h.position = au_sol(0, 0)
	h.bouton_frappe = true
	await images(45)
	verifie(h.charge > 0.2, "coup en charge")
	h.entree = Vector2(1, 0)
	h.roule()
	await images(36)
	verifie(h.position.x > 5.0 and h.charge == 0.0, "de côté, le coup chargé est annulé (%.1f m)" % h.position.x)
	h.bouton_frappe = false
	h.entree = Vector2.ZERO
	await images(100)
	# Rouler au bon moment à travers l'explosion d'un obus.
	e = _duel(Ennemi.Type.CHAR, -20.0)
	m.attaques.lance(e, GrossesAttaques.CANON)
	while m.projectiles._tous.is_empty():
		await images(1)
	await images(10)
	h.entree = Vector2(1, 0)
	h.roule()
	await images(60)
	h.entree = Vector2.ZERO
	verifie(h.vie == 100.0, "roulade au bon moment : l'obus ne fait rien (%.0f)" % h.vie)
	m.retire_ennemi(e)
	# Sans elle, en plein saut ou sur la planche : refusée.
	h.position.y = 5.0
	await images(3)
	h.roulade_repos = 0.0
	verifie(not h.roule(), "pas en l'air")
	await images(80)
	h.monte_descend()
	await images(20)
	verifie(not h.roule(), "pas sur la planche")
	h.monte_descend()
	await images(60)
	# Le bouton, au doigt, dans une vraie partie.
	principal.interface._lance(1)
	await images(120)
	h = monde().heros
	_doigt(principal.interface._pos_roulade(), true)
	await images(2)
	_doigt(principal.interface._pos_roulade(), false)
	verifie(h._roule >= 0.0, "le bouton déclenche la roulade")


## Donne un coup horizontal et attend l'impact.
func _fauche_ici(sens := 1) -> void:
	var h := monde().heros
	h.fauche_sens = sens
	await coup()
	await images(40)
	h.fauche_sens = 0


func _devant(b: Batiment, niveau: int) -> void:
	var h := monde().heros
	monde().niveau = niveau
	h.change_niveau(niveau)
	h.position = b.position + Vector3(0, 0.1, b.taille.z * Batiment.T * 0.5 + 1.6)
	h.velocity = Vector3.ZERO
	h.tourne_vers(Vector3.FORWARD)
	await images(20)


func fauche() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	h.fige = false
	m.en_jeu = false
	for o: Objet in m.objets.duplicate():
		m.objets.erase(o)
		o.queue_free()
	# Une maison en bois au niveau 1 : plusieurs coups, en avançant, et elle vient vers lui.
	var maison := m.batiments[0]
	await _devant(maison, 1)
	var coups := 0
	while not maison.souche and coups < 12:
		h.position = maison.position + Vector3([0.0, -2.6, 2.6][coups % 3], 0.1, 5.4 if coups < 3 else 3.4)
		h.tourne_vers(Vector3.FORWARD)
		await images(5)
		await _fauche_ici(1 if coups % 2 else -1)
		coups += 1
	verifie(maison.souche and coups >= 2 and coups <= 8, "niveau 1 : une maison en bois fauchée en %d coups" % coups)
	verifie(maison._elan.z > 1.0, "elle bascule du côté entaillé, vers lui")
	verifie(maison.restants > 0 and maison.non_soutenus().is_empty(), "il reste une souche (%d blocs)" % maison.restants)
	verifie(not m.destruction.morceaux.is_empty(), "le reste tombe d'un seul morceau")
	var mo: Morceau = m.destruction.morceaux[0]
	var depart := mo.position
	await images(45)
	verifie(not is_instance_valid(mo) or mo.position.z > depart.z + 0.5, "et part bien de ce côté")
	await images(400)
	verifie(m.destruction.morceaux.is_empty() and h.vie == 100.0, "tout a fini par éclater, sans blesser le héros")
	# Les seuils : loin en dessous, un coup ne suffit pas ; au seuil, un seul suffit.
	for essai: Array in [[1, 0], [8, 1], [17, 2], [28, 3]]:
		var b := m.batiments[essai[0]]
		var niv := 1
		while h.force(niv) < Puissance.FORCES[essai[1]]:
			niv += 1
		verifie(b.mats[0] == essai[1], "matière %d" % essai[1])
		var faible := 1
		while h.force(faible + 1) < Puissance.FORCES[essai[1]] * 0.6:
			faible += 1
		if faible > 1:
			await _devant(b, faible)
			h.equipe(Puissance.Arme.MAILLET)
			var fait := h.force(faible)
			await _fauche_ici()
			verifie(not b.souche, "Force %d : %s tient encore" % [fait, Puissance.MATIERES[essai[1]]])
		await _devant(b, niv)
		h.equipe(Puissance.Arme.MAILLET)
		await _fauche_ici()
		verifie(b.souche, "Force %d, niveau %d : %s fauché d'un coup (%s)" % [h.force(niv), niv, Puissance.MATIERES[essai[1]], b.taille])
		await images(420)
		verifie(b.detruit, "et le bâtiment compte comme détruit")
	# Contre les employés : tout ce qui est devant, rien derrière.
	h.position = au_sol(0, 0)
	h.tourne_vers(Vector3.FORWARD)
	m.niveau = 12
	h.change_niveau(12)
	for p: Vector3 in [au_sol(-2, -1.5), au_sol(0, -3), au_sol(2, -1.5), au_sol(0, 3)]:
		m.ajoute_ennemi(p, Ennemi.Type.FUSIL)
		m.ennemis[-1].set_physics_process(false)
	await images(3)
	var tous := m.ennemis.duplicate()
	h._fauche = 1
	h._impact(12)
	verifie(tous[0].vole and tous[1].vole and tous[2].vole and not tous[3].vole, "il balaie les trois de devant, pas celui de derrière")
	# Au doigt, dans une vraie partie : glisser choisit, revenir annule.
	principal.interface._lance(1)
	await images(120)
	h = monde().heros
	var f: Vector2 = principal.interface._pos_frappe()
	_doigt(f, true)
	_glisse(f + Vector2(60, 5))
	verifie(h.fauche_sens == 1, "glisser à droite prépare le coup horizontal")
	_glisse(f + Vector2(5, 0))
	verifie(h.fauche_sens == 0, "revenir au centre l'annule")
	_glisse(f + Vector2(-60, 0))
	await images(3)
	_doigt(f + Vector2(-60, 0), false)
	await images(2)
	verifie(h._fauche == -1 and h._frappe >= 0.0, "relâcher à gauche fauche vers la gauche")
	await images(60)
	_doigt(f, true)
	await images(3)
	_doigt(f, false)
	await images(2)
	verifie(h._fauche == 0 and h._frappe >= 0.0, "un simple appui reste vertical")


func _glisse(p: Vector2) -> void:
	var t := InputEventScreenDrag.new()
	t.index = 3
	t.position = p
	principal.interface._input(t)


func captures_fauche() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	var b := m.batiments[17]
	await place(b.position.x, b.position.z + 7.5, Vector3(0, 0, -1), 38)
	h.carrure.points = 0
	_repartis(20, 9, 8)
	h.equipe(Puissance.Arme.ENCLUME)
	m.camera.lacet = 0.5
	m.camera.tangage = -0.12
	await images(170)
	var f: Vector2 = principal.interface._pos_frappe()
	_doigt(f, true)
	_glisse(f + Vector2(60, 0))
	await images(40)
	await photo("fauche-charge")
	_doigt(f + Vector2(60, 0), false)
	for k in 14:
		await images(6 if k < 5 else 14)
		await photo("/tmp/fauche%02d" % k)
		if k == 6:
			await photo("fauche")


func _rue_vide() -> void:
	var m := monde()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for o: Objet in m.objets.duplicate():
		if absf(o.position.x) < 12.0 and o.position.z > -132.0 and o.position.z < -84.0 and not o.explosif:
			m.objets.erase(o)
			o.queue_free()


func objets() -> void:
	principal.interface._lance(1)
	await images(30)
	var m := monde()
	_rue_vide()
	for quoi: String in ["citadine", "tacot", "fourgon", "caisse", "lampadaire", "barriere", "benne"]:
		verifie(Modeles.a(quoi), "%s : modélisé (%d pièces)" % [quoi, Modeles.pieces(quoi).size()])
		var o := m._objet(quoi, 0, -110)
		await images(2)
		var avant := m.epaves.nombre()
		if o.vehicule:
			var bout := o.global_position + Vector3(0, 0.6, 2.5)
			verifie(m.frappe_zone(bout, 1.0, 1.0, Vector3.FORWARD * 8.0) >= 1 and o.perdues.size() == 1 and not o._parti, "%s : un coup sur le pare-chocs arrache une pièce (%s)" % [quoi, o.perdues])
			o.use(o._solidite_max * 0.3, Vector3.BACK, m)
			verifie(o.perdues.size() == 2, "%s : les tirs aussi" % quoi)
		o.encaisse(99.0, Vector3.FORWARD * 14.0, m)
		verifie(m.epaves.nombre() > avant and not m.objets.has(o) if o.fragile else o._parti, "%s : cède en %d pièces" % [quoi, m.epaves.nombre() - avant])
		if not o.fragile:
			for k in 6:
				o.encaisse(5.0, Vector3.UP * 3.0, m)
			verifie("corps" not in o.perdues and "mat" not in o.perdues, "%s : la carcasse reste" % quoi)
		await images(20)
	for k in 30:
		m._objet("caisse", 0, -110).encaisse(99.0, Vector3.FORWARD * 9.0, m)
	verifie(m.epaves.nombre() == Epaves.MAX, "jamais plus de %d pièces en l'air" % Epaves.MAX)
	await images(150)
	var bas := 99.0
	for v in m.epaves._vols:
		bas = minf(bas, v.p.y - m.hauteur(v.p.x, v.p.z))
	verifie(bas >= 0.0, "aucune ne s'enfonce dans le sol (%.2f m)" % bas)
	await images(500)
	verifie(m.epaves.nombre() == 0, "et elles finissent par disparaître")


func captures_objets() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	_rue_vide()
	for o: Objet in m.objets:
		if o.explosif and absf(o.position.z + 106.0) < 9.0:
			o.visible = false
	await place(0, -104, Vector3.FORWARD, 12)
	m.heros.carrure.points = 0
	principal.interface.visible = false
	m.camera.set_process(false)
	var liste: Array[Objet] = []
	seed(3)
	for c: Array in [["citadine", -4.3, -107.5, 2.55], ["tacot", -0.7, -109.5, 2.6], ["fourgon", 3.3, -110.5, 2.6], ["caisse", 0.9, -105.0, 0.3], ["caisse", 2.2, -105.2, 1.1], ["barriere", 5.4, -105.0, -0.35], ["benne", -8.6, -109.5, 0.6], ["lampadaire", 6.6, -109.0, 1.57]]:
		liste.append(m._objet(c[0], c[1], c[2], c[3]))
	m.heros.position = Vector3(-1.9, 0.1, -103.6)
	m.heros.tourne_vers(Vector3(-0.1, 0, 1))
	m.camera.position = Vector3(0.1, 2.3, -98.4)
	m.camera.look_at(Vector3(-0.3, 1.35, -107))
	m.heros.visible = false
	await images(40)
	await photo("objets")
	m.heros.visible = true
	for k in [0, 1, 2]:
		liste[k].encaisse(2.0, Vector3.FORWARD * 3.0, m)
	await images(40)
	for k in [0, 1, 3, 4, 5]:
		liste[k].encaisse(60.0, Vector3(randf_range(-0.4, 0.4), 0.2, -0.5) * 8.0, m)
	await images(16)
	await photo("objets-casse")


func arbres() -> void:
	principal.interface._lance(1)
	await images(30)
	var m := monde()
	_rue_vide()
	for quoi: String in ["sapin", "arbre"]:
		verifie(Modeles.a(quoi), "%s : modélisé (%d pièces)" % [quoi, Modeles.pieces(quoi).size()])
		var n := Modeles.de_foret(quoi).get_faces().size() / 3
		verifie(n <= 240, "%s : léger dans la forêt (%d triangles)" % [quoi, n])
		var o := m._objet(quoi, -20, -110)
		verifie(o.basis.y.is_equal_approx(Vector3.UP), "%s : pousse droit, même sur une pente" % quoi)
		await images(2)
		o.encaisse(1.0, Vector3.FORWARD * 3.0, m)
		verifie(o.perdues.size() == 1 and not o._parti, "%s : un petit coup fait tomber une pièce (%s)" % [quoi, o.perdues])
		o.encaisse(99.0, Vector3.FORWARD * 14.0, m)
		verifie(o._parti and o.perdues.size() == 2, "%s : un gros le déracine presque entier" % quoi)
		for k in 6:
			o.encaisse(5.0, Vector3.UP * 3.0, m)
		verifie(o.perdues.all(func(p: String) -> bool: return p not in Modeles.CARCASSE), "%s : il garde tronc, racines et feuillage" % quoi)
		await images(20)
	# La forêt : l'arbre arraché garde sa couleur, et sa place reste vide.
	var p := m.plaine
	var k: int = range(p.arbres.size()).filter(func(i: int) -> bool: return p.arbres[i].nuance != Color.WHITE)[0]
	var avant := m.objets_partis.size()
	p.deracine(k, Vector3(8, 2, 0))
	verifie(not p.arbres[k].vivant and m.objets_partis.size() == avant + 1 and m.objets_partis[-1].teinte == p.arbres[k].nuance, "arraché à la forêt, il garde sa couleur")
	var debut := Time.get_ticks_usec()
	var tombes := p.frappe(au_sol(Plaine.BOIS.x, Plaine.BOIS.y), 16.0, Vector3(9, 3, 0))
	verifie(tombes >= 15, "un grand coup couche %d arbres (%.0f ms ici)" % [tombes, (Time.get_ticks_usec() - debut) / 1000.0])
	await images(60)


## Les deux arbres de près, la forêt, puis la forêt après un coup.
func captures_arbres() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	_rue_vide()
	principal.interface.visible = false
	m.heros.set_physics_process(false)
	m.camera.set_process(false)
	seed(5)
	var pres := Vector3(-26, 0, -60)
	for o: Objet in m.objets:
		o.visible = o.position.distance_to(au_sol(pres.x, pres.z)) > 24.0
	for c: Array in [["sapin", -2.6, 0.0], ["arbre", 1.5, 0.4], ["sapin", 5.2, -4.0], ["arbre", -6.6, -5.0]]:
		m._objet(c[0], pres.x + c[1], pres.z + c[2], 0.4)
	m.heros.position = au_sol(pres.x - 0.6, pres.z + 1.8)
	m.camera.position = au_sol(pres.x - 0.5, pres.z + 9.5) + Vector3.UP * 2.6
	m.camera.look_at(au_sol(pres.x - 0.3, pres.z) + Vector3.UP * 2.2)
	await images(30)
	await photo("arbres")
	var ou := Vector2(Plaine.BOIS.x - Plaine.BOIS_R - 16.0, Plaine.BOIS.y)
	m.heros.position = au_sol(ou.x + 9.0, ou.y)
	m.camera.position = au_sol(ou.x, ou.y) + Vector3.UP * 5.0
	m.camera.look_at(au_sol(Plaine.BOIS.x - Plaine.BOIS_R * 0.5, ou.y) + Vector3.UP * 2.0)
	await images(30)
	await photo("arbres-foret")
	print("forêt : %d arbres, %d triangles, %d appels de dessin" % [m.plaine.arbres.size(), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME)])
	m.plaine.frappe(au_sol(Plaine.BOIS.x - Plaine.BOIS_R + 8.0, ou.y), 13.0, Vector3(9, 3, 0))
	await images(24)
	await photo("arbres-couches")


func engins() -> void:
	principal.interface._lance(1)
	await images(30)
	var m := monde()
	_rue_vide()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.niveau = 23
	m.heros.position = au_sol(0, -108)
	m.ajoute_ennemi(au_sol(0, -124), Ennemi.Type.CHAR)
	var c: Ennemi = m.ennemis[-1]
	var cle := c._cle.rotation.z
	await images(20)
	verifie(c._cle.rotation.z > cle, "char : sa clé tourne dans son dos")
	c.regarde(Vector3.FORWARD)
	var bout := c._modele.to_local(c.canon())
	var devant := Ennemi.maillage("CHAR").get_aabb()
	verifie(absf(bout.x) < 0.05 and bout.z < -1.1 and bout.y < devant.end.y, "char : les tirs partent du bout du canon (%s)" % bout)
	verifie(c.encaisse(999.0, Vector3.FORWARD * 9.0), "char : un gros coup l'envoie valser")
	for a: Puissance.Arme in [Puissance.Arme.ENCLUME, Puissance.Arme.CAMIONNETTE]:
		var b := Heros.maillage_arme(a).get_aabb()
		verifie(b.position.y < -1.9 and absf(b.get_center().x) < 0.1, "%s : au bout du manche (%s)" % [Puissance.NOMS_ARMES[a], b])


func captures_engins() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	_rue_vide()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	principal.interface.visible = false
	m.camera.set_process(false)
	m.heros.visible = false
	for o: Objet in m.objets:
		o.visible = not o.explosif
	m.camera.position = au_sol(-3.6, -103) + Vector3.UP * 3.0
	m.camera.look_at(au_sol(0, -110) + Vector3.UP * 1.2)
	for x: Array in [[-2.0, -109.5, 0.35], [2.6, -111.0, 2.6]]:
		m.ajoute_ennemi(au_sol(x[0], x[1]), Ennemi.Type.CHAR)
		m.ennemis[-1].set_physics_process(false)
		m.ennemis[-1]._modele.rotation.y = x[2] + PI
	await images(20)
	await photo("char")
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for k in 2:
		var n := MeshInstance3D.new()
		n.mesh = Heros.maillage_arme([Puissance.Arme.ENCLUME, Puissance.Arme.CAMIONNETTE][k])
		m.add_child(n)
		n.position = au_sol(-2.2 + 3.4 * k, -108.5 - k) + Vector3.UP * (2.4 + 1.5 * k)
		n.rotation = Vector3(0, 2.4 + 0.4 * k, 0.12)
	await images(5)
	await photo("engins")


## Les casques et les chaussures sur le héros, en entier, de près et de dos.
func captures_equipement() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(8)
	await images(60)
	var m := monde()
	var h := m.heros
	m.en_jeu = true
	m.sans_arret = true
	principal.interface.visible = false
	principal.interface.set_process(false)
	m.camera.set_process(false)
	h.equipe(Puissance.Arme.POINGS)
	for o in 6:
		h.carrure.trouve(o)
	for k in 3:
		await place(-1, 45, Vector3(0, 0, -1), 8)
		h.carrure.tete = k
		h.carrure.pieds = 3 + k
		h.habille()
		h.entree = Vector2.ZERO
		await images(90)
		for vue: Array in [["corps", Vector3(1.5, 0.9, -3.0), 1.2], ["tete", Vector3(1.0, 0.7, -1.7), 2.25], ["pieds", Vector3(0.55, 0.55, -1.7), 0.15], ["dos", Vector3(-1.6, 1.1, 2.9), 1.2]]:
			var but: Vector3 = h.position + Vector3.UP * float(vue[2]) * h._modele.scale.y
			m.camera.position = but + vue[1] * h._modele.scale.y
			m.camera.look_at(but)
			await photo(("" if vue[0] == "corps" else "/tmp/vues/") + "equipement-%s-%d" % [vue[0], k + 1])
		h.entree = Vector2(0, -1)  # En courant, la semelle doit plier avec les orteils.
		await images(47)
		var pas := h.position + Vector3.UP * 0.6
		m.camera.position = pas + Vector3(3.0, 0.2, -0.6)
		m.camera.look_at(pas)
		await photo("/tmp/vues/equipement-course-%d" % (k + 1))


func explosifs() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	h.fige = false
	# Aucune n'est dans un mur, et chacune touche son bâtiment.
	var caisses: Array = m.objets.filter(func(o: Objet) -> bool: return o.quoi == "explosif")
	var dedans := 0
	for o: Objet in caisses:
		for b in m.batiments:
			dedans += int(b.bloc_a(o.position + Vector3.UP * 0.6) >= 0)
	verifie(caisses.size() == 18 and dedans == 0, "%d caisses, %d dans un mur" % [caisses.size(), dedans])
	# Au niveau 1, une seule caisse abat une tour en béton, de son côté.
	h.position = au_sol(0, 0)
	var tour := m.batiments[15]
	var c: Objet = caisses.filter(func(o: Objet) -> bool: return absf(o.position.x - tour.position.x) < 2.0 and absf(o.position.z - tour.position.z) < 6.0)[0]
	c.encaisse(1.0, Vector3.ZERO, m)
	await images(40)
	verifie(m.explosions.total == 0 and "caisse%d" % c.get_instance_id() in m.zones.visibles(), "la mèche brûle, la zone rouge prévient")
	await images(40)
	verifie(m.explosions.total == 1 and not is_instance_valid(c), "puis elle explose")
	verifie(tour.souche and tour._elan.z < -1.0, "une tour en béton bascule du côté de la caisse")
	await images(420)
	verifie(tour.detruit, "et elle est détruite (%d/%d)" % [tour.restants, tour.total])
	# Une rangée de caisses : la première allume les autres.
	var avant := m.explosions.total
	h.position = au_sol(0, -12)
	for k in 5:
		m._objet("explosif", -20.0 + k * 7.0, 13.0)
	m.objets[-5].encaisse(1.0, Vector3.ZERO, m)
	await images(68)
	verifie(m.explosions.total - avant < 5, "elles ne partent pas toutes en même temps")
	await images(110)
	verifie(m.explosions.total - avant == 5 and m.explosions.chaine == 5, "réaction en chaîne : %d" % (m.explosions.total - avant))
	# Le héros : blessé s'il reste, pas s'il roule au bon moment, et un coup pousse la caisse au loin.
	for roule: bool in [false, true]:
		h.vie = 100.0
		h._sans_coup = 0.0
		h.position = au_sol(0, 4)
		m._objet("explosif", 1.8, 4.0)
		m.objets[-1].encaisse(1.0, Vector3.ZERO, m)
		await images(56)
		if roule:
			h.entree = Vector2(-1, 0)
			h.roule()
		await images(14)
		verifie((h.vie == 100.0) == roule, "%s : %.0f de vie" % ["roulade au bon moment" if roule else "resté à côté", h.vie])
		h.entree = Vector2.ZERO
		await images(120)
	h.position = au_sol(0, 4)
	h.tourne_vers(Vector3.FORWARD)
	h.vie = 100.0
	m._objet("explosif", 0.0, 2.2)
	c = m.objets[-1]
	h._fauche = 0
	h._impact(1)
	await images(60)
	# L'élan est tiré au hasard (0,9 à 1,3 fois, voir objet.gd) : de 1,3 à 2,3 m selon le tirage.
	verifie(c.position.z < 1.2, "un coup la pousse de %.1f m" % (2.2 - c.position.z))
	await images(100)


func captures_explosifs() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	await place(1, -207, Vector3(-0.85, 0, -0.5), 20)
	h.carrure.points = 0
	m.camera.tangage = -0.12
	m.camera.lacet = 1.35
	await images(170)
	for o in m.objets:
		if o.explosif and o.position.distance_to(m.batiments[23].position) < 7.0:
			o.encaisse(1.0, Vector3.ZERO, m)
	await images(50)
	await photo("/tmp/explo00")
	for k in range(1, 12):
		await images(5 if k < 7 else 16)
		await photo("/tmp/explo%02d" % k)
		if k in [4, 9]:
			await photo("explosif" if k == 4 else "explosion")


func _pose_heros(p: Vector3, vers: Vector3, niveau: int) -> void:
	var h := monde().heros
	monde().niveau = niveau
	h.change_niveau(niveau)
	h.acro.arrete()
	h.grimpe.lache()
	h.entree = Vector2.ZERO
	h.saut_tenu = false
	h.position = p
	h.velocity = Vector3.ZERO
	h.tourne_vers(vers)
	await images(20)


func _saute(tenu := false) -> void:
	monde().heros.veut_sauter = true
	monde().heros.saut_tenu = tenu


func _au_sol(limite := 900) -> int:
	var n := 0
	while not monde().heros.is_on_floor() and n < limite:
		n += 1
		await images(1)
	return n


func acrobaties() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	for o: Objet in m.objets.duplicate():
		m.objets.erase(o)
		o.queue_free()
	h.fige = false
	m.camera.lacet = 0.0
	# Double saut : refusé avant son niveau, une seule fois par envol ensuite.
	var hauts: Array[float] = []
	for niv: int in [1, 2]:
		await _pose_heros(au_sol(0, 5), Vector3.FORWARD, niv)
		_saute()
		var haut := 0.0
		for i in 120:
			await images(1)
			if i in [22, 40]:
				_saute()
			haut = maxf(haut, h.position.y)
		hauts.append(haut)
		await _au_sol()
	verifie(hauts[1] > hauts[0] * 1.6 and hauts[1] < hauts[0] * 2.3, "double saut : %.1f m au lieu de %.1f" % [hauts[1], hauts[0]])
	# Vol plané, du haut de 12 m.
	var loin: Array[float] = []
	for niv: int in [6, 9, 32]:
		await _pose_heros(au_sol(3.8, -68), Vector3.FORWARD, niv)  # Au bout du hameau : plus au sud, la place est trop haute.
		h.position.y = 12.5
		h.saut_tenu = true
		await images(2)
		var n := await _au_sol()
		loin.append(-68.0 - h.position.z)
		h.saut_tenu = false
		print("  niveau %d : %.0f m en %.1f s" % [niv, loin[-1], n / 60.0])
	verifie(loin[0] < 3.0, "avant de l'apprendre, il tombe comme une pierre")
	verifie(loin[1] > 45.0 and loin[1] < 90.0, "il plane sur %.0f m" % loin[1])
	verifie(loin[2] > loin[1] * 1.4, "bien plus loin au niveau 32 (%.0f m)" % loin[2])
	await _pose_heros(au_sol(0, 5), Vector3.FORWARD, 9)
	h.position.y = 12.0
	h.saut_tenu = true
	await images(40)
	h.entree = Vector2(1, 0)
	await images(60)
	verifie(h.acro.plane and h.avant().x > 0.9, "il tourne en planant")
	h.saut_tenu = false
	await images(2)
	verifie(not h.acro.plane, "relâcher SAUT le fait tomber")
	h.entree = Vector2.ZERO
	await _au_sol()
	# Contre un mur, il saute et retombe : pas de course murale.
	var b := m.batiments[7]
	await _pose_heros(b.position + Vector3(0, 0.1, b.taille.z * 0.8 + 1.0), Vector3.FORWARD, 14)
	h.entree = Vector2(0, -0.8)
	_saute()
	var haut := 0.0
	for i in 90:
		await images(1)
		haut = maxf(haut, h.position.y - b.position.y)
	verifie(haut < 4.0 and h.is_on_floor(), "il ne court pas sur les murs (%.1f m)" % haut)
	h.entree = Vector2.ZERO
	await _au_sol()
	# Plongeon : la hauteur compte.
	var force: Array[float] = []
	for y: float in [2.5, 9.0, 25.0]:
		await _pose_heros(au_sol(0, -40), Vector3.FORWARD, 20)
		h.position.y += y
		await images(1)
		await coup()
		force.append(h.plongeon())
		await _au_sol()
	await images(3)
	verifie(force[0] < 1.05 and force[1] > 1.6 and force[1] < 2.2 and force[2] == 3.0, "plongeon : x%.1f, x%.1f, x%.1f" % force)
	# Tête dure : en sprint, il traverse une maison en brique, mais pas une tour en béton. En courant, il ne casse rien.
	for essai: Array in [[9, 26, true, true, "la brique cède au sprint"], [8, 60, false, false, "en courant, il s'arrête"], [17, 26, true, false, "le béton tient"], [10, 19, true, false, "pas avant de l'apprendre"]]:
		b = m.batiments[essai[0]]
		await _pose_heros(b.position + Vector3(0.8, 0.1, b.taille.z * 0.8 + 9.0), Vector3.FORWARD, essai[1])
		var avant := b.restants
		h.entree = Vector2(0, -1)
		if essai[2]:
			h.bascule_turbo()
		await images(150)
		h.turbo = false
		h.entree = Vector2.ZERO
		var passe: bool = b.restants < avant and h.position.z < b.position.z - 3.0
		verifie(passe == essai[3], "tête dure, %s (%d blocs, z %.1f)" % [essai[4], avant - b.restants, h.position.z - b.position.z])
		if essai[3]:
			verifie(not b.detruit, "la maison reste debout, avec un trou")
	# Au doigt : garder SAUT appuyé.
	principal.interface._lance(9)
	await images(120)
	h = monde().heros
	h.position.y = 9.0
	_doigt(principal.interface._pos_saut(), true)
	await images(30)
	verifie(h.saut_tenu and h.acro.plane, "le bouton SAUT gardé appuyé fait planer")
	_doigt(principal.interface._pos_saut(), false)
	verifie(not h.saut_tenu, "et le relâcher arrête")


func captures_acrobaties() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true  # Sinon, le clavier au repos remet le manche à zéro.
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	await place(3, -150, Vector3(0, 0, -1), 26)
	h.carrure.points = 0
	_repartis(9, 8, 8)
	m.camera.lacet = 0.0
	await images(170)
	h.position = Vector3(3, 19, -150)
	h.saut_tenu = true
	m.camera.tangage = -0.35
	await images(55)
	h.entree = Vector2(-0.6, -0.8)
	await images(12)
	await photo("vol-plane")
	h.saut_tenu = false
	h.entree = Vector2.ZERO
	await coup()
	await _au_sol()
	await images(9)
	await photo("plongeon")
	await images(120)
	var b := m.batiments[7]
	m.camera.tangage = -0.2
	h.position = b.position + Vector3(0.8, 0.1, b.taille.z * 0.8 + 9.0)
	h.tourne_vers(Vector3.FORWARD)
	m.camera.lacet = 0.6
	await images(100)
	h.entree = Vector2(0, -1).rotated(0.6)
	h.bascule_turbo()
	for k in 150:
		await images(1)
		if b.restants < b.total:
			break
	await images(6)
	await photo("tete-dure")
	h.entree = Vector2.ZERO
	await images(60)


## Marche puis saute jusqu'à un point, avec un double saut si besoin. Vrai s'il y prend pied.
func _bondit(vers: Vector3, double := false, lance := false) -> bool:
	var h := monde().heros
	monde().camera.lacet = 0.0
	var d := Vector3(vers.x - h.position.x, 0, vers.z - h.position.z)
	h.tourne_vers(d)
	_saute()
	for i in 90:
		d = Vector3(vers.x - h.position.x, 0, vers.z - h.position.z)
		# Il monte d'abord, puis avance une fois au-dessus de la planche.
		var pret := lance or h.position.y > vers.y - 0.05 or h.velocity.y < 1.0
		h.entree = Vector2(d.x, d.z).limit_length(1.0) if pret and d.length() > 0.25 else Vector2.ZERO
		await images(1)
		if double and h.velocity.y < 1.0 and h.acro.sauts > 0 and h.position.y < vers.y + 0.3:
			_saute()
		if i > 5 and h.is_on_floor():
			break
	h.entree = Vector2.ZERO
	await images(8)
	return absf(h.position.y - vers.y) < 0.4


func _va(vers: Vector3, n := 90) -> void:
	var h := monde().heros
	monde().camera.lacet = 0.0
	for i in n:
		var d := Vector2(vers.x - h.position.x, vers.z - h.position.z)
		if d.length() < 0.3:
			break
		h.entree = d.limit_length(1.0) * 0.8
		await images(1)
	h.entree = Vector2.ZERO
	await images(6)


func _calme() -> void:
	var m := monde()
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	m.heros.fige = false


func chantier() -> void:
	var m := monde()
	var h := m.heros
	_calme()
	verifie(m.structures.size() == 2 and m.bombes.places.size() == 6, "un échafaudage, une grue et leurs bombes (%d, %d)" % [m.structures.size(), m.bombes.places.size()])
	await images(30)
	verifie(m.bombes.places.all(func(l: Dictionary) -> bool: return l.noeud != null) and m.bombes._vol.is_empty(), "les bombes tiennent en place")
	# L'échafaudage : un saut simple par étage, dès le niveau 1.
	var e := m.structures[0]
	var immeuble := e.appui
	await _pose_heros(e.position + Vector3(0, 0.1, 1.4), Vector3.FORWARD, 1)
	var monte := 0
	for k in 5:
		var cote := -1.0 if k % 2 == 0 else 1.0
		await _va(e.position + Vector3(0, 0, -cote * 1.2))
		if await _bondit(e.position + Vector3(0, (k + 1) * Structure.PAS_NIVEAU, cote * 2.4), false, true):
			monte += 1
		else:
			print("  étage %d raté : %s" % [k + 1, h.position - e.position])
			break
	verifie(monte == 5, "échafaudage grimpé au niveau 1 : %d étages sur 5" % monte)
	h.entree = Vector2(-0.8, 0)
	_saute()
	await images(60)
	h.entree = Vector2.ZERO
	await _au_sol()
	await _va(immeuble.position, 120)
	verifie(m.bombes.stock == 1, "la bombe du toit est ramassée (il est à %s)" % (h.position - immeuble.position))
	# La grue : le colimaçon avec le double saut, puis la flèche jusqu'au bout.
	var g := m.structures[1]
	await _pose_heros(g.position + g.basis * Vector3(0.6, 0.6, 4.6), Vector3.FORWARD, 9)
	monte = 0
	for k in 6:
		var d := Vector3(0, 0, 1).rotated(Vector3.UP, k * PI / 2)
		var but := g.position + g.basis * (d * 2.4 + d.rotated(Vector3.UP, PI / 2) * 0.4 + Vector3.UP * (2.2 + k * (Structure.HAUT_GRUE - 2.2) / 6))
		if await _bondit(but, true):
			monte += 1
		else:
			print("  marche %d ratée : %s, but %s" % [k + 1, h.position - g.position, but - g.position])
			break
	verifie(monte == 6, "grue grimpée au niveau 9 : %d marches sur 6" % monte)
	var fleche: bool = await _bondit(g.global_transform * Vector3(0, Structure.HAUT_GRUE, -2.5), true)
	verifie(fleche, "il prend pied sur la flèche (%.1f m)" % h.position.y)
	await _va(g.bout(), 260)
	verifie(m.bombes.stock == 2, "la bombe du bout de la flèche est ramassée")
	# Le monte-charge.
	h.position = g.charge.global_position + Vector3.UP * 0.3
	h.velocity = Vector3.ZERO
	var haut := 0.0
	for i in 700:
		await images(1)
		haut = maxf(haut, h.position.y)
	verifie(haut > Structure.HAUT_GRUE - 0.3, "le monte-charge l'emmène en haut (%.1f m)" % haut)
	# Lancer une bombe : sur une tour en acier, qui n'y résiste pas.
	var tour := m.batiments[29]
	await _pose_heros(tour.position + Vector3(0, 0.1, 18), Vector3.FORWARD, 9)
	principal.interface.visible = true
	m.bombes.vise = true
	await images(3)
	var prevu: Vector3 = m.zones.zone("visee_bombe").centre
	m.bombes.lance()
	verifie(m.bombes.stock == 1 and m.bombes._vol.size() == 1, "une bombe part")
	var avant := m.explosions.total
	var ici := Vector3.ZERO
	for i in 120:
		if m.bombes._vol.is_empty():
			break
		ici = m.bombes._vol[0].noeud.position
		await images(1)
	verifie(m.explosions.total == avant + 1 and Vector2(ici.x - prevu.x, ici.z - prevu.z).length() < 1.5, "elle éclate là où le cercle le disait (à %.1f m près)" % Vector2(ici.x - prevu.x, ici.z - prevu.z).length())
	verifie(h.vie == 100.0, "sans le blesser")
	await images(420)
	verifie(tour.detruit, "la tour en acier s'écroule (%d/%d)" % [tour.restants, tour.total])
	# Support détruit : la bombe tombe et explose.
	var b := m.batiments[17]
	h.position = au_sol(0, 0)
	avant = m.explosions.total
	b.fauche(b.position + Vector3(0, 0.8, 5.5), Vector3.FORWARD, 9.0, 1.25, 999.0, 999, 1, Vector3.ZERO)
	await images(420)
	verifie(m.explosions.total > avant, "immeuble abattu : sa bombe tombe et explose")
	# La grue tombe d'un bloc et abîme la ville.
	avant = 0
	for x in m.batiments:
		avant += x.restants
	g.frappe(g.position + Vector3.UP, 3.0, 999.0, Vector3(20, 0, -24))
	await images(400)
	var apres := 0
	for x in m.batiments:
		apres += x.restants
	verifie(not is_instance_valid(g) and apres < avant - 20, "la grue tombe et casse %d blocs" % (avant - apres))
	immeuble.fauche(immeuble.position + Vector3(0, 0.8, 5.5), Vector3.FORWARD, 9.0, 1.25, 999.0, 999, 1, Vector3.ZERO)
	await images(300)
	verifie(m.structures.is_empty(), "l'échafaudage tombe avec son immeuble")
	# Le bouton : tenir pour viser, relâcher pour lancer.
	principal.interface._lance(1)
	await images(120)
	m = monde()
	m.bombes.stock = 1
	await images(20)
	var p: Vector2 = principal.interface._pos_bombe()
	_doigt(p, true)
	await images(5)
	verifie(m.bombes.vise and "visee_bombe" in m.zones.visibles(), "tenir le bouton montre le point de chute")
	_doigt(p, false)
	verifie(m.bombes.stock == 0 and m.bombes._vol.size() == 1, "le relâcher lance la bombe")


## Pousse le manche vers un point du monde, quelle que soit la vue.
func _pousse(d: Vector3) -> void:
	var v := Vector3(d.x, 0, d.z).rotated(Vector3.UP, -monde().camera.lacet)
	monde().heros.entree = Vector2(v.x, v.z).limit_length(1.0)


## Pousse dans une direction jusqu'à ce que la condition soit vraie.
func _pousse_jusque(d: Vector3, fini: Callable, n := 400) -> bool:
	for i in n:
		_pousse(d)
		await images(1)
		if fini.call():
			monde().heros.entree = Vector2.ZERO
			return true
	monde().heros.entree = Vector2.ZERO
	return false


func _marche(x: float, z: float, n := 400) -> bool:
	var h := monde().heros
	for i in n:
		var d := Vector3(x - h.position.x, 0, z - h.position.z)
		if d.length() < 0.4:
			h.entree = Vector2.ZERO
			await images(8)
			return true
		_pousse(d.limit_length(1.0) if d.length() > 1.0 else d.normalized() * 0.5)
		await images(1)
	h.entree = Vector2.ZERO
	return false


## Se balance dans l'axe jusqu'à être lancé vers l'avant, puis lâche.
func _tarzan(axe: Vector3, elan: float, n := 900) -> bool:
	var h := monde().heros
	for i in n:
		if h.grimpe.etat != Grimpe.E.CORDE:
			return false
		var c := h.grimpe.corde
		var v := h.velocity.dot(axe)
		_pousse(axe * signf(v if absf(v) > 0.3 else 1.0))
		if v > elan and c.dir.dot(axe) > 0.35:
			_pousse(axe)
			_saute()
			await images(2)
			return true
		await images(1)
	return false


func montagne() -> void:
	var m := monde()
	var h := m.heros
	var g := h.grimpe
	_calme()
	await images(30)
	var ouest := Vector3.LEFT
	var nord := Vector3.FORWARD
	var sud := Vector3.BACK
	verifie(m.bombes.places.size() >= 3 and m.bombes._vol.is_empty(), "les bombes du sommet tiennent en place (%d)" % m.bombes.places.size())
	# Tout au niveau 1 : rien ne doit demander une compétence.
	await _pose_heros(au_sol(-50, Montagne.PASSAGE), ouest, 1)
	verifie(await _marche(-81.5, Montagne.PASSAGE), "il entre dans le vallon à pied (%s)" % h.position)
	await _pousse_jusque(ouest, func() -> bool: return g.etat == Grimpe.E.PRISE, 60)
	verifie(g.etat == Grimpe.E.PRISE, "il attrape l'échelle")
	verifie(await _pousse_jusque(ouest, func() -> bool: return h.is_on_floor() and h.position.y > 4.9, 200), "et prend pied à 5 m (%s)" % h.position)
	# Un rebord, 3,8 m plus haut.
	await _marche(-90, -48.5)
	_pousse(nord)
	_saute()
	verifie(await _pousse_jusque(nord, func() -> bool: return g.etat == Grimpe.E.REBORD, 90), "il s'accroche au rebord")
	verifie(await _pousse_jusque(nord, func() -> bool: return h.is_on_floor() and h.position.y > 8.7, 90), "et se hisse (%s)" % h.position)
	# Les deux cordes.
	await _marche(-89.5, -54)
	h.tourne_vers(sud)
	await _pousse_jusque(sud, func() -> bool: return h.position.z > -51.4, 90)
	_saute()
	verifie(await _pousse_jusque(sud, func() -> bool: return g.etat == Grimpe.E.CORDE, 90), "il attrape la première corde (%s)" % h.position)
	verifie(await _tarzan(sud, 6.0), "il se balance et lâche (%s)" % h.position)
	verifie(await _pousse_jusque(sud, func() -> bool: return g.etat == Grimpe.E.CORDE, 90), "il attrape la seconde au vol (%s)" % h.position)
	await _tarzan(sud, 6.0)
	verifie(await _pousse_jusque(sud, func() -> bool: return (h.is_on_floor() or g.etat == Grimpe.E.REBORD) and h.position.y > 7.0, 90), "il arrive de l'autre côté (%s)" % h.position)
	await _pousse_jusque(sud, func() -> bool: return h.is_on_floor(), 60)
	# Les lianes : monter, bondir de l'une à l'autre.
	await _marche(-93.5, -23.4)
	await _pousse_jusque(ouest, func() -> bool: return g.etat == Grimpe.E.PRISE and h.position.y > 14.0, 300)
	await _pousse_jusque(sud, func() -> bool: return h.position.z > -21.6, 90)
	_pousse(sud)
	_saute()
	verifie(await _pousse_jusque(sud, func() -> bool: return g.prise == m.prises.prises[2], 60), "il bondit d'une liane à l'autre (%s)" % h.position)
	verifie(await _pousse_jusque(ouest, func() -> bool: return h.is_on_floor() and h.position.y > 20.9, 300), "l'alpage, à 21 m (%s)" % h.position)
	# L'autre chemin : les trois corniches.
	h.position = Vector3(-90, 8.9, -66)
	await images(10)
	for c: Array in [[-66.0, -90.0, 12.2], [-60.0, -94.4, 15.4], [-52.0, -94.4, 18.3], [-48.0, -94.4, 21.0]]:
		await _marche(c[1], c[0] - (3.4 if c[2] > 13.0 and c[2] < 20.0 else 0.0))
		var vers := ouest if c[2] < 13.0 or c[2] > 20.0 else sud
		_pousse(vers)
		_saute()
		var ok: bool = await _pousse_jusque(vers, func() -> bool: return h.is_on_floor() and h.position.y > c[2] - 0.1, 200)
		verifie(ok, "corniche à %.1f m (%s)" % [c[2], h.position])
	# La grille, puis la corde au-dessus du creux.
	await _marche(-111.5, -27, 600)
	verifie(await _pousse_jusque(ouest, func() -> bool: return h.is_on_floor() and h.position.y > 27.9, 400), "la grille mène au replat (%s)" % h.position)
	await _marche(-119.5, -38)
	await _pousse_jusque(nord, func() -> bool: return h.position.z < -41.6, 90)
	_saute()
	verifie(await _pousse_jusque(nord, func() -> bool: return g.etat == Grimpe.E.CORDE, 90), "la corde du creux (%s)" % h.position)
	await _tarzan(nord, 7.0)
	await _pousse_jusque(nord, func() -> bool: return h.is_on_floor(), 120)
	verifie(h.position.y > 28.9, "il se pose sur l'épaule, à 29 m (%s)" % h.position)
	for y: float in [32.6, 36.0]:
		await _marche(-116.5 if y < 33.0 else -119.5, -73.0)
		_pousse(ouest)
		_saute()
		verifie(await _pousse_jusque(ouest, func() -> bool: return h.is_on_floor() and h.position.y > y - 0.1, 200), "il monte à %.1f m (%s)" % [y, h.position])
	await images(5)
	verifie(m.montagne.sommet_atteint, "le sommet est fêté")
	await _marche(-126.5, -74)
	await _marche(-126.5, -64)
	verifie(m.bombes.stock == 3, "poches pleines : une bombe en route, deux au sommet (%d)" % m.bombes.stock)
	# Suspendu : on longe, on lâche, on ne passe pas à travers le sol.
	h.position = Vector3(-82.2, 3.1, -48)
	h.velocity = Vector3.ZERO
	await _pousse_jusque(ouest, func() -> bool: return g.etat == Grimpe.E.REBORD, 30)
	var z0 := h.position.z
	await _pousse_jusque(nord, func() -> bool: return h.position.z < z0 - 3.0, 120)
	verifie(g.etat == Grimpe.E.REBORD and h.position.z < z0 - 2.9, "accroché, il longe le rebord de %.1f m" % (z0 - h.position.z))
	await _pousse_jusque(Vector3.RIGHT, func() -> bool: return h.is_on_floor(), 90)
	verifie(h.is_on_floor() and h.position.y < 0.3, "tirer en arrière le fait lâcher (%s)" % h.position)
	# Une maison aussi a des rebords.
	var b := m.batiments[17]
	h.position = b.position + Vector3(0.4, b.taille.y * Batiment.T - 1.9, b.taille.z * 0.8 + 0.7)
	h.velocity = Vector3.ZERO
	verifie(await _pousse_jusque(nord, func() -> bool: return g.accroche(), 30), "il s'accroche aussi au bord d'un toit de la ville")
	b.frappe(h.position + Vector3.UP * 2.0, 4.0, 999.0, Vector3.ZERO)
	await images(6)
	verifie(not g.accroche(), "si le bord casse, il tombe")
	# Le Caillou.
	await _pose_heros(Montagne.CAILLOU + Vector3(-3.6, 0.1, 0), Vector3.RIGHT, 1)
	var avant := 0
	for k in 6:
		avant += m.batiments[k].restants
	await coup()
	await images(25)
	verifie(m.montagne.roule >= 0.0, "un coup, et le Caillou part")
	var loin := -200.0
	for i in 960:
		await images(1)
		if m.montagne.caillou:
			loin = maxf(loin, m.montagne.caillou.position.x)
	var apres := 0
	for k in 6:
		apres += m.batiments[k].restants
	verifie(apres < avant - 30, "il dévale jusqu'au hameau (x %.0f) et casse %d blocs" % [loin, avant - apres])


## Attend que la condition soit vraie, au plus n images.
func _attend(quand: Callable, n: int) -> bool:
	for i in n:
		if quand.call():
			return true
		await images(1)
	return quand.call()


## Décolle comme un joueur : un saut, et SAUT reste appuyé.
func _decolle() -> bool:
	var h := monde().heros
	_saute(true)
	return await _attend(func() -> bool: return h.envol.vole, 90)


## Pique d'une altitude donnée. Renvoie le trou creusé, en mètres.
func _meteorite(p: Vector3, alt: float) -> float:
	var m := monde()
	var h := m.heros
	await _pose_heros(p, Vector3.FORWARD, 60)
	await _decolle()
	h.saut_tenu = false
	h.position = p + Vector3.UP * alt
	h.velocity = Vector3.ZERO
	await images(3)
	await coup()
	verifie(h.envol.meteore >= 0.0, "de %d m, le piqué est une météorite" % alt)
	await _attend(func() -> bool: return h.envol.meteore < 0.0, 600)
	await images(20)
	return -m.hauteur(p.x, p.z)


func demesure() -> void:
	var m := monde()
	var h := m.heros
	var v := h.envol
	_calme()
	m.camera.lacet = 0.0
	# Avant son niveau, il plane, il ne vole pas.
	await _pose_heros(au_sol(0, 5), Vector3.FORWARD, 51)
	verifie(not await _decolle(), "niveau 51 : pas de vol")
	h.saut_tenu = false
	await _au_sol()
	await _pose_heros(au_sol(0, 5), Vector3.FORWARD, 52)
	verifie(await _decolle(), "niveau 52 : SAUT maintenu, il décolle (%s)" % h.position)
	await images(180)
	verifie(h.position.y > 80.0, "il monte vite (%.0f m en 3 s)" % h.position.y)
	h.saut_tenu = false
	await images(60)
	var y0 := h.position.y
	await images(120)
	verifie(v.vole and absf(h.position.y - y0) < 1.5, "relâché, il reste en l'air (%.1f m)" % h.position.y)
	h.saut_tenu = true
	await images(600)
	verifie(h.position.y > 280.0 and h.position.y < 340.0, "il plafonne à %.0f m" % h.position.y)
	h.saut_tenu = false
	h.entree = Vector2(0, -1)
	await images(240)
	verifie(Vector2(h.velocity.x, h.velocity.z).length() > 48.0, "il file à %.0f km/h" % (h.velocity.length() * 3.6))
	# Bords du monde : libre en l'air, mais il redescend toujours sur la carte.
	h.entree = Vector2(0, 1)
	await images(900)
	verifie(h.position.z < Plaine.Z0 + 61.0, "le ciel a un bord (%s)" % h.position)
	h.entree = Vector2.ZERO
	v.descend = true
	verifie(await _attend(func() -> bool: return h.is_on_floor(), 900) and h.position.z > 100.0, "il se pose jusque contre la paroi (%s)" % h.position)
	v.descend = false
	await _pose_heros(Vector3(0, au_sol(0, 0).y, 0), Vector3.FORWARD, 57)
	await _decolle()
	h.saut_tenu = false
	h.position = Vector3(0, 60, 0)
	v.descend = true
	await images(5)
	verifie(await _attend(func() -> bool: return h.is_on_floor(), 600), "DESCENDRE le ramène au sol")
	await images(5)
	verifie(not v.vole and h.position.y < 1.0, "et il se remet à marcher (%s)" % h.position)
	v.descend = false
	# Météorite : refusée avant son niveau, puis d'autant plus forte qu'il part de haut.
	await _pose_heros(au_sol(-40, 5), Vector3.FORWARD, 57)
	await _decolle()
	h.position.y = 60.0
	h.saut_tenu = false
	await coup()
	verifie(v.meteore < 0.0, "niveau 57 : un simple plongeon")
	await _au_sol()
	await images(60)
	var avant := m.blocs_casses
	await _meteorite(Vector3(250, m.hauteur(250, -90) + 0.1, -90), 40)
	var fond := m.plaine.trou(250, -90)
	verifie(fond > 3.0, "cratère de %.1f m de fond, de 40 m de haut" % fond)
	await _meteorite(au_sol(0, -92), 300)
	fond = m.sol.trou(0, -92)
	var bord := 0.0
	for x in range(0, 46):
		if m.sol.trou(x, -92) > 0.5:
			bord = x
	verifie(fond > 6.0 and bord > 20.0, "de 300 m : %.1f m de fond, %.0f m de rayon" % [fond, bord])
	await images(300)
	verifie(m.blocs_casses - avant > 800, "%d blocs soufflés autour" % (m.blocs_casses - avant))
	verifie(m.destruction.morceaux.is_empty(), "tout est retombé (%d)" % m.destruction.morceaux.size())
	await images(60)
	h.saut_tenu = true
	verifie(await _decolle(), "il ressort du cratère en volant")
	h.saut_tenu = false
	# Au-dessus du décor, la météorite revient sur la carte.
	h.position = Vector3(-100, 200, 50)
	await images(3)
	await coup()
	await _attend(func() -> bool: return v.meteore < 0.0, 600)
	verifie(m.jouable(h.position).distance_to(h.position) < 0.5, "partie de travers, elle tombe sur la carte (%s)" % h.position)
	# Sur la montagne : un choc, pas de trou.
	await _pose_heros(Vector3(-100, 25, -30), Vector3.FORWARD, 60)
	await _au_sol()
	var sol := m.sol_sous(h.position)
	await _decolle()
	h.saut_tenu = false
	h.position.y = 180.0
	await coup()
	await _attend(func() -> bool: return v.meteore < 0.0, 600)
	await images(30)
	verifie(h.position.y > sol - 1.0, "la montagne encaisse (%s)" % h.position)
	# Soulever.
	var f := h.fardeau
	var b: Batiment = null
	var cible: Batiment = null
	for x in m.batiments:
		if x.restants == x.total and x.total > 60:
			if b == null:
				b = x
			elif cible == null and x.position.distance_to(b.position) > 12.0:
				cible = x
	verifie(b != null and cible != null, "il reste deux bâtiments entiers")
	var cote := b.position + Vector3(0, 0.1, b.taille.z * 0.8 + 1.5)
	await _pose_heros(cote, Vector3.FORWARD, 54)
	verifie(f.a_soulever() == null, "niveau 54 : trop lourd")
	await _pose_heros(cote, Vector3.FORWARD, 60)
	verifie(f.a_soulever() == b, "niveau 60 : le bouton SOULEVER apparaît")
	var blocs := b.restants
	verifie(f.souleve(), "il empoigne la maison")
	await images(90)
	verifie(f.tient() and f.charge.restants == blocs and b.restants == 0, "elle est entière sur ses bras (%d blocs)" % blocs)
	verifie(f.charge.position.y > h.position.y + 3.0, "au-dessus de sa tête (%.1f m)" % (f.charge.position.y - h.position.y))
	verifie(await _decolle(), "il décolle avec")
	await images(60)
	h.saut_tenu = false
	verifie(f.tient() and h.position.y > 15.0, "et vole avec (%.0f m)" % h.position.y)
	h.position = cible.position + Vector3(0, 6, 26)
	h.velocity = Vector3.ZERO
	h.tourne_vers(Vector3.FORWARD)
	v.arrete()
	await _au_sol()
	h.tourne_vers(Vector3.FORWARD)
	await images(20)
	avant = m.blocs_casses
	var c := f.charge
	await coup()
	verifie(not f.tient() and c.lance, "CASSER : il la jette")
	await images(200)
	verifie(cible.restants < cible.total * 0.4, "la maison visée est démolie (%d/%d)" % [cible.restants, cible.total])
	await images(240)
	verifie(m.destruction.morceaux.is_empty(), "rien ne reste en l'air")


## Régularité de l'image en montée. À lancer avec --fixed-fps 90 : la physique reste à 60, comme quand
## l'écran et elle se décalent sur un téléphone.
func regularite() -> void:
	principal.interface._lance(1)  # Sinon, c'est la caméra du menu qui filme.
	await images(60)
	principal.interface._touches = true
	var m := monde()
	var h := m.heros
	var vu: Node3D = h._modele
	_calme()
	m.camera.lacet = 0.0
	for essai: Array in [["montée", Vector2.ZERO, true], ["à plat", Vector2(0, -1), false], ["en virage", Vector2(0.8, -0.6), false]]:
		await _pose_heros(au_sol(0, 40), Vector3.FORWARD, 60)
		await _decolle()
		h.position.y = 30.0  # Au-dessus des toits et des collines : ici, on ne juge que l'image.
		h.saut_tenu = essai[2]
		h.entree = essai[1]
		await images(80)
		var pas: Array[float] = []
		var ecran: Array[float] = []
		var elan := Vector3.ZERO
		var avant := vu.global_position
		var cadre := m.camera.global_transform.affine_inverse() * vu.global_position
		for i in 60:
			await fin_image
			var ici := vu.global_position
			pas.append(ici.distance_to(avant))
			avant = ici
			var c := m.camera.global_transform.affine_inverse() * ici
			if i > 0:  # Glisser doucement dans le cadre est normal ; ce qui se voit, c'est l'à-coup.
				ecran.append((c - cadre).distance_to(elan))
			elan = c - cadre
			cadre = c
		var moy: float = pas.reduce(func(a: float, b: float) -> float: return a + b) / pas.size()
		print("  %s : pas moyen %.2f m, du plus court %.2f au plus long %.2f, à-coup dans le cadre %.3f m" % [essai[0], moy, pas.min(), pas.max(), ecran.max()])
		verifie(moy > 0.2 and pas.min() > moy * 0.8 and pas.max() < moy * 1.2, "%s : il avance d'autant à chaque image" % essai[0])
		verifie(ecran.max() < 0.05, "%s : il ne saute pas dans le cadre" % essai[0])
		h.saut_tenu = false
		h.entree = Vector2.ZERO


func turbo() -> void:
	var m := monde()
	var h := m.heros
	_calme()
	m.camera.lacet = 0.0
	for o: Objet in m.objets.duplicate():
		m.objets.erase(o)
		o.queue_free()
	# Au sol, dès le niveau 1.
	var vites: Array[float] = []
	for avec: bool in [false, true]:
		await _pose_heros(au_sol(0, 10), Vector3.FORWARD, 1)
		h.entree = Vector2(0, -1)
		if avec:
			h.bascule_turbo()
		await images(70)
		vites.append(-h.velocity.z)
	verifie(vites[1] > vites[0] * 1.6, "sprint : %.1f m/s au lieu de %.1f" % [vites[1], vites[0]])
	verifie(h.is_on_floor() and h.turbo, "le mode reste enclenché")
	h.bouton_frappe = true
	await images(50)
	verifie(h.sprint < 0.1, "préparer un coup chargé coupe l'élan")
	h.bouton_frappe = false
	h.entree = Vector2.ZERO
	await images(80)
	verifie(not h.turbo, "à l'arrêt, il se coupe tout seul")
	h.entree = Vector2(0, -1)
	h.bascule_turbo()
	h.bascule_turbo()
	verifie(not h.turbo, "un second appui le coupe")
	# En vol, plus vite et plus haut.
	for avec: bool in [false, true]:
		await _pose_heros(Vector3(250, m.hauteur(250, 40) + 0.1, 40), Vector3.FORWARD, 60)
		await _decolle()
		var y0 := h.position.y
		if avec:
			h.bascule_turbo()
		await images(60)
		vites.append(h.position.y - y0)
		h.saut_tenu = false
		h.entree = Vector2(0, -1)
		await images(150)
		vites.append(Vector2(h.velocity.x, h.velocity.z).length())
	verifie(vites[4] > vites[2] * 1.4, "turbo : %.0f m de montée en une seconde au lieu de %.0f" % [vites[4], vites[2]])
	verifie(vites[5] > vites[3] * 1.8, "turbo : %.0f km/h au lieu de %.0f" % [vites[5] * 3.6, vites[3] * 3.6])
	h.bascule_turbo()
	await images(150)
	verifie(Vector2(h.velocity.x, h.velocity.z).length() < 56.0, "coupé, il revient à %.0f km/h" % (h.velocity.length() * 3.6))
	# À fond vers une crête, au ras du sol : il passe par-dessus sans buter.
	h.entree = Vector2.ZERO
	await _pose_heros(Vector3(250, m.hauteur(250, -40) + 0.1, -40), Vector3.BACK, 60)
	await _decolle()
	h.saut_tenu = false
	h.bascule_turbo()
	h.entree = Vector2(0, 1)
	var bute := 0
	for i in 240:
		var z := h.position.z
		await images(1)
		if i > 90 and h.position.z < m.boite.end.y - 2.0 and h.position.z - z < 0.5:
			bute += 1
	if m.carton:
		verifie(h.position.z < Carton.FIN.y, "la paroi du carton l'arrête, même en turbo (%s)" % h.position)
		return
	verifie(bute < 6, "il file en turbo jusqu'au bord de la carte sans buter (%d pas à l'arrêt, %s)" % [bute, h.position])


## La planche se sort et se range partout, dans une partie normale, dès le niveau 1.
func planche_partout() -> void:
	var m := monde()
	var h := m.heros
	principal.interface._lance(1)
	await images(60)
	principal.interface._touches = true
	_calme()
	m.camera.lacet = 0.0
	for lieu: Array in [["au hameau", au_sol(0, 5)], ["au village", au_sol(0, -92)], ["dans le vallon", au_sol(0, -175)], ["sur le mont Bobo", Vector3(-100, 21.2, -30)], ["dans la plaine", Vector3(180, m.hauteur(180, -60) + 0.2, -60)]]:
		await _pose_heros(lieu[1], Vector3.FORWARD, 1)
		# Par le vrai bouton, comme un doigt.
		await doigt(principal.interface._pos_planche())
		await images(2)
		var sortie := h.planche.active
		h.planche.veut_gaz = true
		await images(70)
		var v := Vector2(h.velocity.x, h.velocity.z).length()
		h.planche.veut_gaz = false
		await doigt(principal.interface._pos_planche())
		await images(30)
		verifie(sortie and v > 4.0 and not h.planche.active, "%s : sortie, %.0f m/s, rangée" % [lieu[0], v])
	for cas: String in ["en roulade", "en chute", "en vol", "pendant un coup", "en sprint"]:
		await _pose_heros(au_sol(0, 5), Vector3.FORWARD, 60)
		h.roulade_repos = 0.0
		match cas:
			"en roulade": h.roule()
			"en chute": h.position.y = 15.0
			"en vol":
				await _decolle()
				h.saut_tenu = false
			"pendant un coup": await coup(30)
			"en sprint":
				h.entree = Vector2(0, -1)
				h.bascule_turbo()
		await images(8)
		h.monte_descend()
		await images(60)
		verifie(h.planche.active and not h.envol.vole and not h.turbo and h._roule < 0.0, "%s : il saute sur la planche" % cas)
		h.entree = Vector2.ZERO
		h.monte_descend()
		await images(60)
		verifie(not h.planche.active and h.is_on_floor(), "%s : et il en redescend" % cas)


## Seul le sprint casse le décor, et l'aura le dit.
func aura() -> void:
	var m := monde()
	var h := m.heros
	_calme()
	m.camera.lacet = 0.0
	for o: Objet in m.objets.duplicate():
		m.objets.erase(o)
		o.queue_free()
	var casses: Array[int] = []
	for sprinte: bool in [false, true]:
		var poses: Array[Objet] = []
		for k in 5:
			poses.append(m._objet("caisse", 0.0, 2.0 - k * 4.0, 0.0))
		await _pose_heros(au_sol(0, 16), Vector3.FORWARD, 1)
		h.entree = Vector2(0, -1)
		if sprinte:
			h.bascule_turbo()
		var vue := 0
		for i in 270 if not sprinte else 150:
			await images(1)
			vue += int(h.aura.visible)
		h.entree = Vector2.ZERO
		h.turbo = false
		var n := 0
		for o in poses:
			if not is_instance_valid(o) or o._parti:
				n += 1
			else:
				m.objets.erase(o)
				o.queue_free()
		casses.append(n)
		verifie(h.position.z < -14.0, "il a parcouru toute la rangée (z %.1f)" % h.position.z)
		verifie((vue > 60) == sprinte, "aura %s (%d images)" % ["visible en sprint" if sprinte else "absente en courant", vue])
	verifie(casses[0] == 0, "en courant, aucune caisse cassée (%d)" % casses[0])
	verifie(casses[1] == 5, "en sprint, les cinq caisses volent (%d)" % casses[1])
	await _pose_heros(au_sol(0, 16), Vector3.FORWARD, 1)
	h.entree = Vector2(0, -1)
	h.bascule_turbo()
	await images(60)
	h.entree = Vector2.ZERO
	await images(30)
	verifie(not h.aura.active, "à l'arrêt, l'aura s'éteint")


## L'endurance du sprint, puis ce qui tombe du décor et des ennemis.
func butin() -> void:
	var m := monde()
	var h := m.heros
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	h.fige = false
	m.en_jeu = true
	for o: Objet in m.objets.duplicate():
		m.objets.erase(o)
		o.queue_free()
	await _pose_heros(au_sol(0, 8), Vector3.FORWARD, 1)
	var sprinte := func() -> int:  # Il tourne en rond jusqu'à ce qu'il n'en puisse plus.
		h.bascule_turbo()
		for i in 1500:
			h.entree = Vector2(0, -1).rotated(i * 0.03)
			await images(1)
			if h.essouffle:
				return i
		return -1
	var tient: int = await sprinte.call()
	verifie(tient > 300 and tient < 480, "il sprinte %.1f s, puis il est essoufflé" % (tient / 60.0))
	verifie(not h.turbo, "le sprint se coupe tout seul")
	h.bascule_turbo()
	verifie(not h.turbo, "essoufflé, il ne peut pas repartir")
	await images(130)
	verifie(not h.essouffle and h.endurance < 0.9, "il récupère même en trottinant")
	h.entree = Vector2.ZERO
	await images(200)
	verifie(h.endurance == 1.0, "et l'endurance redevient pleine")
	h.carrure.stats = [0, 0, 25]
	verifie(h.duree_sprint() > Heros.SOUFFLE * 1.9, "les points de Vitesse l'allongent")
	h.carrure.stats = [0, 0, 0]
	# Le butin.
	h.entree = Vector2.ZERO
	await _pose_heros(au_sol(0, 8), Vector3.FORWARD, 1)
	m.butin.au_sol = [[], []]
	var o := m._objet("caisse", 0, -8)
	await images(10)
	o.encaisse(999.0, Vector3.FORWARD, m)
	var n: int = m.butin.au_sol[Butin.Q.PIECE].size()
	verifie(n >= 1, "une caisse cassée lâche des pièces (%d)" % n)
	await images(150)
	verifie(m.pieces == 0 and m.butin.au_sol[0].all(func(x: Dictionary) -> bool: return x.pose and absf(x.p.y - 0.5 - m.sol_sous(x.p)) < 0.05), "elles se posent au sol et attendent")
	await _pose_heros(au_sol(0, -7), Vector3.FORWARD, 1)
	await images(60)
	verifie(m.pieces == n, "il les aspire en passant (%d)" % m.pieces)
	for t: int in [Ennemi.Type.FUSIL, Ennemi.Type.CHAR]:
		m.butin.au_sol = [[], []]
		m.butin.ennemi(t, au_sol(0, -30))
		verifie(m.butin.au_sol[0].size() == (8 if t == Ennemi.Type.CHAR else 2), "un ennemi renvoyé en lâche aussi")
	verifie(m.butin.au_sol[1].size() == 1, "un char donne toujours un burger")
	m.butin.au_sol = [[], []]
	m.butin.lache(Butin.Q.BURGER, h.position)
	h.vie = 100.0
	await images(90)
	verifie(m.butin.au_sol[1].size() == 1, "en pleine forme, il laisse le burger")
	h.vie = 40.0
	h._sans_coup = 0.0
	await images(60)
	verifie(m.butin.au_sol[1].is_empty() and h.vie >= 60.0 and h.vie < 75.0, "blessé, il le mange : %.0f de vie" % h.vie)
	m.butin.lache(Butin.Q.PIECE, au_sol(0, -40), 300)
	verifie(m.butin.au_sol[0].size() == Butin.MAX[0], "jamais plus de %d pièces au sol" % Butin.MAX[0])


## Le magasin : on s'approche, on achète, et ça sert.
func magasin() -> void:
	var m := monde()
	var h := m.heros
	var c := h.carrure
	var ui: Interface = principal.interface
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	m.en_jeu = true
	h.fige = false
	ui._menu.visible = false
	ui._hud.visible = true
	ui._touches = true
	verifie(m.magasins.size() == 2, "deux étals")
	for x in m.magasins:
		for b in m.batiments:
			if b.boite_englobante().grow(1.5).has_point(x.position + Vector3.UP):
				verifie(false, "%s est dans un mur" % x.enseigne)
		var devant := x.position + x.basis * Vector3(0, 0, -3.2)
		await _pose_heros(au_sol(devant.x, devant.z), Vector3.FORWARD, 10)
		await images(40)
		verifie(m.magasin_proche() == x and ui._magasin_vu > 0.9, "le bouton apparaît devant %s" % x.enseigne)
	c.points = 0
	await _doigt(ui._boite_magasin().get_center(), true)
	await images(30)
	verifie(get_tree().paused and ui._popup != null, "le bouton ouvre le magasin, jeu en pause")
	verifie(get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect()), "la fenêtre tient dans l'écran")
	verifie(not Magasin.achete(m, 0, 0), "sans pièces, rien")
	m.pieces = 30
	verifie(Magasin.achete(m, 0, Carrure.Objets.CASSEROLE) and m.pieces == 0 and c.tete == Carrure.Objets.CASSEROLE and h._casque.mesh != null, "la casserole est payée et portée")
	var avant := c.protection()
	m.pieces = 90
	verifie(Magasin.achete(m, 0, Carrure.Objets.CASSEROLE) and Magasin.achete(m, 0, Carrure.Objets.CASSEROLE), "puis renforcée deux fois")
	verifie(m.pieces == 0 and c.rang(Carrure.Objets.CASSEROLE) == 3 and c.protection() > avant * 1.3, "elle protège mieux")
	m.pieces = 9999
	verifie(not Magasin.achete(m, 0, Carrure.Objets.CASSEROLE), "pas de rang 4")
	for k in 4:
		for n in 3:
			verifie(Magasin.achete(m, 1, k), "planche : %s rang %d" % [Planche.NOMS[k], n + 1])
		verifie(not Magasin.achete(m, 1, k) and h.planche.niveaux[k] == 3 and h.planche.points == 0, "%s au maximum" % Planche.NOMS[k])
	h.vie = 30.0
	verifie(Magasin.achete(m, 2, Magasin.E.BURGER) and h.vie == 100.0 and not Magasin.achete(m, 2, Magasin.E.BURGER), "un burger remet d'aplomb, et on n'en vend pas à qui n'a pas faim")
	for k in 3:
		Magasin.achete(m, 2, Magasin.E.BOMBE)
	verifie(m.bombes.stock == 3 and not Magasin.achete(m, 2, Magasin.E.BOMBE), "trois bombes au plus")
	h.pouvoirs.vide(0)
	verifie(Magasin.achete(m, 2, Magasin.E.THERMOS) and h.pouvoirs.pret(0), "le thermos recharge les pouvoirs")
	verifie(Magasin.achete(m, 2, Magasin.E.JUS) and h.tonus == Magasin.TONUS, "jus de mollet bu")
	for r in 3:
		ui._popup_magasin(r, "")
		await images(3)
		verifie(get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect()), "rayon %s : tout tient" % Magasin.RAYONS[r])
	ui._reprend()
	await images(20)
	verifie(not get_tree().paused, "et le jeu reprend")
	h.bascule_turbo()
	for i in 600:
		h.entree = Vector2(0, -1).rotated(i * 0.05)
		await images(1)
	verifie(h.endurance == 1.0 and h.turbo, "dix secondes de sprint sans fatigue")
	h.turbo = false
	h.entree = Vector2.ZERO
	m.butin.au_sol = [[], []]
	m.trouve(Carrure.Objets.CASSEROLE)
	verifie(m.butin.au_sol[0].size() == 15, "un cadeau déjà acheté devient des pièces")


## Il tombe en panne, et on attend qu'il soit remonté. Le monde a changé : à relire avec monde().
func _meurt() -> void:
	var h := monde().heros
	h.repit = 0.0
	h.vie = 1.0
	h.blesse(50.0)
	await images(10)
	for i in 900:
		if not monde().heros.panne.active() and not principal.interface._iris.visible:
			break
		await images(1)


func _au_calme(m: Monde) -> void:
	m.sans_arret = true
	m._renfort = 999.0
	if m.machine:
		m.machine.set_physics_process(false)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)


## Plus de vie : il tombe en panne, le monde revient à la dernière sauvegarde, et on le remonte à la dernière borne passée.
func reprise() -> void:
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	var r := m.reprises
	_au_calme(m)
	h.fige = false
	verifie(r.points.size() == Reprises.PLACES.size() + 1 and r.points[r.actif].nom == "le départ", "une borne au départ, déjà allumée, et %d autres" % Reprises.PLACES.size())
	for p in r.points:
		for b in m.batiments:
			if b.boite_englobante().grow(1.2).has_point(p.noeud.position + Vector3.UP):
				verifie(false, "la borne « %s » est dans un mur" % p.nom)
		for o in m.objets:
			if o.position.distance_to(p.noeud.position) < 1.9:
				verifie(false, "la borne « %s » touche un objet (%s)" % [p.nom, o.quoi])
	verifie(m.sauvegarde.existe(), "une première sauvegarde dès le début")
	h.position = au_sol(0, -40)
	await images(5)
	m.pieces = 33
	m.xp = 40
	m.sauvegarde.prend()
	m.pieces = 90
	m.xp = 70
	var casse_apres: Batiment = m.batiments[0]
	m.frappe_zone(casse_apres.position + Vector3.UP, 6.0, 999.0, Vector3.LEFT * 4)
	await images(20)
	verifie(casse_apres.detruit, "une maison cassée après la sauvegarde")
	var avant := m
	await _meurt()
	m = monde()
	h = m.heros
	r = m.reprises
	verifie(m != avant, "la panne recharge le monde")
	verifie(h.position.distance_to(r.points[-1].noeud.position) < 2.0 and h.vie == 100.0 and h.sieste <= 0.0, "K.-O. au hameau : on le remonte au départ (%s)" % h.position.round())
	verifie(m.pieces == 33 and m.xp == 40, "il perd ce qu'il a gagné depuis la sauvegarde (%d pièces, %d xp)" % [m.pieces, m.xp])
	verifie(not m.batiments[0].detruit and m.siestes == 1, "la maison est de nouveau debout, et la panne est comptée")
	h.repit = 1.0
	h.blesse(50.0)
	verifie(h.vie == 100.0, "et rien ne le blesse au réveil")
	for k in Reprises.PLACES.size():
		m = monde()
		_au_calme(m)
		var ou: Vector3 = m.reprises.points[k].noeud.position
		var n := m.sauvegarde.nombre
		m.heros.position = au_sol(ou.x - 1.5, ou.z)
		await images(50)
		verifie(m.reprises.actif == k and m.sauvegarde.nombre > n, "passer « %s » l'allume et sauvegarde" % m.reprises.points[k].nom)
		m.heros.position = au_sol(ou.x * 0.5, ou.z - 12.0)
		await _meurt()
		verifie(monde().heros.position.distance_to(ou) < 7.0, "et on l'y remonte (à %.1f m)" % monde().heros.position.distance_to(ou))
	m = monde()
	_au_calme(m)
	# Un trou à la place de la borne.
	m.arrache_sol(m.reprises.points[m.reprises.actif].pos, 9.0, 4.0, Vector3.ZERO)
	m.sauvegarde.prend()
	m.heros.position = au_sol(0, -200)
	await _meurt()
	m = monde()
	_au_calme(m)
	h = m.heros
	verifie(absf(h.position.y - m.sol_sous(h.position)) < 1.0, "sol arraché : on le remonte au fond du trou, pas dans le vide")
	# Une scène démarre pendant la panne : on le remonte sur place.
	h.position = au_sol(0, -20)
	h.repit = 0.0
	h.vie = 1.0
	h.blesse(50.0)
	await images(30)
	h.fige = true
	await images(400)
	verifie(monde() == m and h.position.distance_to(au_sol(0, -20)) < 2.0 and h.sieste <= 0.0, "une scène en cours n'est pas interrompue")
	h.fige = false
	# Un camp libéré ajoute la sienne.
	var nb := m.reprises.points.size()
	m.reprises.ajoute(au_sol(20, -30), "un camp libéré")
	m.sauvegarde.prend()
	h.position = au_sol(0, -10)
	await _meurt()
	verifie(monde().reprises.points.size() == nb + 1 and monde().heros.position.distance_to(au_sol(20, -30)) < 6.0, "une borne ajoutée en cours de partie est retenue")
	# À Morneville, chaque étage atteint en devient une.
	principal.interface.demarre(-35)
	await images(60)
	m = monde()
	_au_calme(m)
	verifie(m.reprises.points.size() == 1 and m.reprises.actif == 0, "Morneville : une borne en bas")
	m.heros.position = Vector3(0, VilleGrise.HAUT + 1.5, -100)
	await images(90)
	verifie(m.reprises.points.size() == 2 and m.reprises.actif == 1, "une autre à l'étage 1")
	var la := m.heros.position
	m.heros.position += Vector3(6, 0, 20)
	await _meurt()
	verifie(monde() is VilleGrise and monde().heros.position.distance_to(la) < 5.0, "et on l'y remonte (à %.1f m)" % monde().heros.position.distance_to(la))


## Un état complet, sans l'heure ni les photos : deux sauvegardes d'un même monde doivent se ressembler.
func _pareil(a: Variant, b: Variant, ou := "") -> int:
	if typeof(a) != typeof(b):
		print("  différent : %s (%s / %s)" % [ou, str(a).left(80), str(b).left(80)])
		return 1
	var n := 0
	if a is Dictionary:
		for k: Variant in a:
			if k in ["date", "temps", "horloge"]:
				continue
			if k is String and k == "cases" and b.has(k):  # La carte : il en découvre un peu plus là où il se réveille. Rien ne doit se perdre.
				if a[k].size() != b[k].size() or range(a[k].size()).any(func(i: int) -> bool: return b[k][i] < a[k][i]):
					print("  la carte a perdu des endroits")
					n += 1
				continue
			if not b.has(k):
				print("  manque : %s.%s" % [ou, k])
				n += 1
			else:
				n += _pareil(a[k], b[k], "%s.%s" % [ou, k])
	elif a is Array:
		if a.size() != b.size():
			print("  taille : %s (%d / %d)" % [ou, a.size(), b.size()])
			return 1
		for k in a.size():
			n += _pareil(a[k], b[k], "%s[%d]" % [ou, k])
	elif a is float:
		n = 0 if is_equal_approx(a, b) or absf(a - b) < 0.05 else 1
	elif a is Vector3:
		n = 0 if a.distance_to(b) < 0.6 else 1
	else:
		n = 0 if a == b else 1
	if n and not a is Dictionary and not a is Array:
		print("  différent : %s (%s / %s)" % [ou, str(a).left(80), str(b).left(80)])
	return n


## La même partie, gardée sur le téléphone puis reprise depuis le menu, dans les quatre modes.
func sauvegardes() -> void:
	Sauvegarde.dossier = "user://essai_parties"
	Sauvegarde.sur_disque = true
	for c: String in Sauvegarde.CASES:
		Sauvegarde.efface(c)
	for partie: int in [9, -3, -35, -4]:
		var ui: Interface = principal.interface
		var c := Sauvegarde.case_de(partie)
		principal.interface.recommencer.emit()
		await images(10)
		ui.demarre(partie)
		await images(30)
		if partie == -3:
			await _chez_josette()
			for i in 40:
				if monde().mission.sauvable():
					break
				await _passe_film()
				if _scene_ouverte():
					await _lis()
				await images(30)
		var m := monde()
		_au_calme(m)
		m.heros.fige = false
		if partie == -3:  # L'essai l'a téléporté à l'étal. À pied, il aurait vu le jardin de pépé, près de la borne où il reviendra.
			m.heros.position = au_sol(1, 4)
		# Un peu de casse, de l'argent, un niveau : de quoi avoir quelque chose à perdre.
		m.gagne_xp(150)
		m.pieces = 77
		m.heros.carrure.points = 1
		for k in mini(3, m.batiments.size()):
			m.frappe_zone(m.batiments[k].position + Vector3.UP * 1.5, 4.0, 999.0, Vector3.LEFT * 4)
		if partie != -35 and partie != -4:
			m.arrache_sol(au_sol(3, -20), 5.0, 2.0, Vector3.ZERO)
		await images(240)
		_au_calme(m)
		if _scene_ouverte():
			await _lis()
		verifie(m.sauvable(), "%s : on peut sauvegarder%s" % [c, "" if partie != -3 else " (étape %d)" % m.mission.etape])
		m.sauvegarde.prend()
		var a := m.sauve()
		verifie(not Sauvegarde.ouvre(c).is_empty(), "%s : la partie est sur le téléphone" % c)
		ui._quitte()
		await images(60)
		verifie(ui._menu.visible and ui._suite.visible, "%s : « Continuer » au menu (%s)" % [c, ui._suite.text])
		var t := Time.get_ticks_msec()
		ui._continue_partie(Sauvegarde.ouvre(c))
		await images(30)
		print("  repris en %d ms" % (Time.get_ticks_msec() - t))
		m = monde()
		verifie(m.partie == partie and not ui._menu.visible, "%s : la partie reprend" % c)
		verifie(m.pieces == a.pieces and m.niveau == a.niveau, "%s : pièces et niveau retrouvés" % c)
		for i in 300:
			if not m.heros.panne.active():
				break
			await images(1)
		verifie(_pareil(a, m.sauve()) == 0, "%s : le monde est comme on l'avait laissé" % c)
		await _meurt()
		verifie(monde() != m and monde().partie == partie and monde().pieces >= a.pieces and monde().pieces < a.pieces + 9, "%s : mourir y ramène aussi" % c)
	verifie(Sauvegarde.parties().size() == 4, "les quatre parties sont gardées côte à côte")
	principal.interface.recommencer.emit()
	await images(20)
	principal.interface._lance(1)
	await images(20)
	verifie(principal.interface._menu.visible, "une partie existe déjà : le jeu demande avant de l'écraser")
	for c: String in Sauvegarde.CASES:
		Sauvegarde.efface(c)
	verifie(Sauvegarde.parties().is_empty(), "et tout s'efface")


func captures_reprise() -> void:
	principal.interface.demarre(9)
	await images(40)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_au_calme(m)
	m.machine.position = Vector3(-50, 0, 8)
	m._magasin_dit = true
	m.voisinage._prevenu = true
	h.carrure.points = 0
	place(6.8, -64.5, Vector3(0.35, 0, -1).normalized(), 9)
	for i in 160:
		m.visee.lache()
		m.camera.lacet = -0.3
		await images(1)
		if i == 45:
			await photo("sauvegarde")
	await photo("reprise")
	h.position = au_sol(0, -48)
	await images(40)
	h.repit = 0.0
	h.vie = 1.0
	h.blesse(50.0)
	var photos := {}
	for i in 420:
		await images(1)
		if i == 105:
			await photo("panne")
		if not photos.has("ecran") and principal.interface._iris.get_child_count() > 0:
			photos.ecran = true
			await photo("panne-ecran")
		if not photos.has("cle") and monde() != m and monde().heros.panne.r > 1.15:
			photos.cle = true
			await photo("remontage")
			return


## Casser chez les gens : réparations, colère, prix. Et tout ce qui ne doit pas être reproché au héros.
func voisins() -> void:
	var m := monde()
	var h := m.heros
	var v := m.voisinage
	var ui: Interface = principal.interface
	ui._menu.visible = false
	ui._hud.visible = true
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.position = Vector3(-50, 0, 8)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	h.fige = false
	m.camera.menu = false
	m.en_jeu = true
	var habites := m.batiments.filter(func(b: Batiment) -> bool: return b.camp == Casse.Camp.VILLAGE and b.principal == null).size()
	verifie(habites > 12 and v._drapeaux.size() == habites, "un drapeau sur chaque maison habitée, sur l'église, le garage, la station, et à Velours (%d)" % habites)
	for x in m.magasins:
		for b in m.batiments:
			if b.nom.contains("baraque") and b.position.distance_to(x.position) < 8.0:
				verifie(false, "une baraque gêne %s" % x.enseigne)
	# Chez NORMA : de l'expérience, et personne ne râle.
	m.pieces = 100
	var baraque: Batiment = m.batiments.filter(func(b: Batiment) -> bool: return b.nom.contains("baraque"))[0]
	m.frappe_zone(baraque.position + Vector3.UP, 6.0, 999.0, Vector3.LEFT * 4)
	await images(10)
	verifie(baraque.detruit and v.colere == 0.0 and m.pieces >= 100 and m.xp > 0, "une baraque de NORMA : que du bonheur")
	# Les ennemis cassent une maison : pas sa faute, même quand elle finit de tomber plus tard.
	var maison := m.batiments[0]
	m.frappe_zone(maison.position + Vector3.UP, 6.0, 999.0, Vector3.LEFT * 4, false)
	await images(200)
	verifie(maison.detruit and v.colere == 0.0 and v.ardoise == 0 and v.payees == 0, "maison rasée par NORMA : rien ne lui est reproché")
	var c := Objet.cree("explosif")
	c.position = m.batiments[2].position + Vector3(5.0, 0, 0)
	m.add_child(c)
	m.objets.append(c)
	c.use(999.0, Vector3.ZERO, m)
	await images(150)
	verifie(m.batiments[2].restants < m.batiments[2].total and v.colere == 0.0, "caisse allumée par un tir ennemi : pas sa faute non plus")
	h.position = au_sol(9.2, -31)
	h.bouton_frappe = true
	await images(20)
	verifie(v.alerte > 0.9, "il lève sa masse devant une maison habitée : le drapeau prévient")
	h.bouton_frappe = false
	h.charge = 0.0
	h.position = au_sol(0, 8)
	await images(40)
	verifie(v.alerte == 0.0, "loin des maisons, plus d'alerte")
	# Le héros rase une maison : 15 pièces, de la colère, aucune expérience.
	m.butin.au_sol = [[], []]
	h.position = au_sol(0, 8)
	m.pieces = 100
	maison = m.batiments[3]
	m.frappe_zone(maison.position + Vector3.UP * 2, 9.0, 999.0, Vector3.LEFT * 4)
	await images(200)
	verifie(maison.restants == 0 and m.pieces == 85, "une maison du hameau rasée : 15 pièces de réparations (reste %d)" % m.pieces)
	verifie(absf(v.colere - Voisinage.PAR_MAISON) < 0.5 and v.humeur() == Voisinage.H.AGACES, "les habitants sont agacés (%.1f)" % v.colere)
	verifie(range(maison.total).all(func(i: int) -> bool: return maison.gain(i) == 0) and baraque.gain(0) > 0, "et casser chez les gens n'apprend rien")
	verifie(Magasin.article(m, 0, 0).prix == 38, "la casserole passe de 30 à %d pièces" % Magasin.article(m, 0, 0).prix)
	# Fauchée ou emportée par un pan : le compte est le même.
	maison = m.batiments[5]
	m.fauche_zone(maison.position + Vector3(-5.5, 0.8, 0), Vector3.RIGHT, 9.0, 1.25, 999.0, 999, 1, Vector3.ZERO)
	await images(500)
	verifie(absf(v.colere - Voisinage.PAR_MAISON * (1.0 + 1.0 - float(maison.restants) / maison.total)) < 0.6, "fauchée, elle compte pareil (%.1f)" % v.colere)
	# Le chaton d'abord.
	var avant := v.colere
	maison = m.batiments[4]
	var n := 0
	for i in range(maison.total - 1, -1, -1):
		if maison.vivants[i] and n < int(maison.total * 0.17):
			maison._retire(i)
			n += 1
	await images(5)
	verifie(v.colere <= avant, "un bout de toit cassé pour un chaton est pardonné")
	await images(700)
	verifie(m.chats_sauves == 1 and absf(v.colere - (avant - Voisinage.CALME_CHAT)) < 0.6, "et le chaton sauvé les calme (%.1f, puis %.1f ; %d/%d blocs, %d sauvé)" % [avant, v.colere, maison.restants, maison.total, m.chats_sauves])
	# Plus un sou : l'ardoise, remboursée par les pièces suivantes.
	m.pieces = 10
	maison = m.batiments.filter(func(b: Batiment) -> bool: return b.metier == "moulin_boite")[0]
	m.frappe_zone(maison.position + Vector3.UP * 3, 12.0, 999.0, Vector3.LEFT * 4)
	await images(200)
	verifie(m.pieces == 0 and v.ardoise >= 28 and v.ardoise <= 31, "une maison en brique coûte 40 : il en doit encore %d" % v.ardoise)
	v.recoit(20)
	verifie(m.pieces == 0 and v.ardoise <= 11, "les pièces ramassées remboursent d'abord")
	v.recoit(20)
	verifie(v.ardoise == 0 and m.pieces > 8, "puis elles sont de nouveau à lui (%d)" % m.pieces)
	# Tout le village : furieux, prix doublés, et ça ne dépasse pas.
	for b: Batiment in m.batiments.filter(func(x: Batiment) -> bool: return x.camp == Casse.Camp.VILLAGE and x.principal == null and x.restants == x.total and not m._chats.any(func(q: Dictionary) -> bool: return q.batiment == x)).slice(0, 14):
		m.frappe_zone(b.position + Vector3.UP * 3, 12.0, 999.0, Vector3.LEFT * 4)
		await images(30)
	await images(100)
	verifie(v.colere == 100.0 and v.humeur() == Voisinage.H.FURIEUX and Magasin.article(m, 0, 0).prix == 60, "furieux : tout coûte le double")
	verifie(ui._humeur_vue > 0.9, "et leur tête s'affiche sous la bourse")
	for r in 3:
		ui._popup_magasin(r, Magasin.FACHEES[3][0])
		await images(3)
		verifie(get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect()), "rayon %s : tout tient" % Magasin.RAYONS[r])
	ui._reprend()
	# Se faire pardonner.
	m.pieces = 40
	verifie(Magasin.achete(m, 2, Magasin.E.GALETTES) and m.pieces == 0 and v.colere == 75.0, "des galettes pour tous : ils se calment (%d pièces, colère %.1f)" % [m.pieces, v.colere])
	for k in 25:
		m.ajoute_ennemi(Vector3(0, 1, -30), 0)
		m.ennemis[-1].encaisse(999.0, Vector3.UP * 5.0)
	verifie(v.colere == 0.0 and v.humeur() == Voisinage.H.CONTENTS, "vingt-cinq soldats renvoyés : tout est pardonné")
	m.pieces = 100
	verifie(Magasin.article(m, 0, 0).prix == 30 and not Magasin.achete(m, 2, Magasin.E.GALETTES), "les prix sont revenus, les galettes attendront")
	ui._sur_victoire()
	await images(30)
	verifie(get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect()), "le bilan de fin tient dans l'écran")


func captures_voisins() -> void:
	var m := monde()
	var h := m.heros
	var ui: Interface = principal.interface
	ui._menu.visible = false
	ui._hud.visible = true
	ui._touches = true
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.active = false
	m.en_jeu = true
	h.fige = false
	m.camera.menu = false
	m._magasin_dit = true
	place(0, 6, Vector3.FORWARD, 9)
	h.carrure.points = 0
	for i in 50:
		m.machine.active = false
		m.visee.lache()
		m.camera.lacet = -0.25
		await images(1)
	await photo("voisins-drapeaux")
	place(9.2, -31, Vector3.RIGHT, 12)
	h.carrure.points = 0
	for o: Objet in m.objets.duplicate():
		if o.position.distance_to(m.batiments[3].position) < 10.0:
			m.objets.erase(o)
			o.queue_free()
	for i in 160:
		m.machine.active = false
		m.visee.lache()
		m.camera.lacet = -PI / 2 + 0.75
		h.bouton_frappe = i > 100
		await images(1)
	await photo("voisins-alerte")
	h.charge = 0.0
	h.bouton_frappe = false
	m.voisinage.colere = 0.0
	m.pieces = 12
	place(6.5, -33, Vector3.RIGHT, 12)
	h.carrure.points = 0
	for i in 88:
		m.machine.active = false
		m.visee.lache()
		m.camera.lacet = -PI / 2 + 0.75
		if i == 20:
			m.voisinage.calme(-45.0)
		if i == 28:
			m.frappe_zone(m.batiments[3].position + Vector3(-3.5, 1.5, 0), 3.4, 999.0, Vector3.RIGHT * 6)
		await images(1)
	await photo("voisins-reparations")
	var x := m.magasins[0]
	var devant := x.position + x.basis * Vector3(-0.4, 0, -3.8)
	place(devant.x, devant.z, Vector3.LEFT, 14)
	h.carrure.points = 0
	m.pieces = 214
	await images(20)
	ui._popup_magasin(2, Magasin.FACHEES[2][1])
	await images(25)
	await photo("voisins-magasin")


func captures_magasin() -> void:
	var m := monde()
	var h := m.heros
	var ui: Interface = principal.interface
	ui._menu.visible = false
	ui._hud.visible = true
	ui._touches = true
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.active = false
	m.en_jeu = true
	h.fige = false
	m.camera.menu = false
	h.carrure.points = 0
	var x := m.magasins[0]
	var devant := x.position + x.basis * Vector3(-0.4, 0, -3.8)
	place(devant.x, devant.z, Vector3.LEFT, 14)
	m.pieces = 214
	m._magasin_dit = true
	h.carrure.points = 0
	h.carrure.trouve(Carrure.Objets.CHAUSSONS)
	h.planche.niveaux = [2, 1, 0, 3]
	for i in 60:  # Rien ne recadre la vue pendant ce temps.
		m.machine.active = false
		m.visee.lache()
		m.camera.lacet = PI / 2 - 0.45
		await images(1)
	await photo("magasin-etal")
	ui.magasin()
	await images(25)
	await photo("magasin")
	ui._popup_magasin(1, Magasin.MERCIS[1])
	await images(4)
	await photo("magasin-planche")
	h.vie = 60.0
	ui._popup_magasin(2, Magasin.MERCIS[2])
	await images(4)
	await photo("magasin-epicerie")


func captures_butin() -> void:
	var m := monde()
	var h := m.heros
	principal.interface._menu.visible = false
	principal.interface._hud.visible = true
	principal.interface._touches = true  # Sinon le clavier remet le manche à zéro.
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.en_jeu = true
	h.fige = false
	h.carrure.points = 0
	place(0, 6, Vector3.FORWARD, 6)
	h.vie = 55.0
	m.pieces = 37
	m.camera.lacet = 0.0
	await images(20)
	m.butin.lache(Butin.Q.PIECE, h.position + Vector3(3.0, 0, -6), 14)
	m.butin.lache(Butin.Q.BURGER, h.position + Vector3(-3.5, 0, -6), 2)
	h._sans_coup = 0.0
	await images(60)
	await photo("butin")
	h.competences.apprises = {Competences.S.FULGURANT: 3}
	Competences.automatique = false
	h.endurance = 0.75
	h.vie = 100.0
	h.entree = Vector2(0, -1)
	h.bascule_turbo()
	await images(55)
	await photo("endurance")


## L'arbre de compétences : rien ne s'apprend tout seul, chaque point se choisit.
func arbre() -> void:
	var m := monde()
	var h := m.heros
	var c := h.competences
	var S := Competences.S
	m.sans_arret = true
	m.en_jeu = true
	h.fige = false
	var total := 0
	for s: int in Competences.ARBRE:
		var n: Dictionary = Competences.ARBRE[s]
		for r in range(1, Competences.RANGS + 1):
			total += Competences.prix(s, r)
		if n.pere >= 0:
			verifie(Competences.ARBRE[n.pere].niv < n.niv and Competences.ARBRE[n.pere].b == n.b, "%s vient après %s" % [n.nom, Competences.ARBRE[n.pere].nom])
	verifie(total == Competences.points_entre(1, Puissance.MAX), "au niveau 60, de quoi tout avoir au maximum (%d points sur %d)" % [total, Competences.points_entre(1, Puissance.MAX)])
	verifie(not c.apprend(S.DOUBLE) and c.points == 0, "rien à dépenser au départ")
	m.gagne_xp(Puissance.seuil(12))
	verifie(m.niveau == 12 and c.points == 11 and h.carrure.points == 11, "un point de compétence par niveau, en plus de celui des muscles")
	verifie(not h.acro.sait(Acrobaties.A.DOUBLE) and not h.pouvoirs.debloque(0), "monter de niveau n'apprend rien tout seul")
	verifie(not c.apprend(S.BOULE) and c.points == 11, "il faut d'abord la compétence d'avant")
	verifie(not c.apprend(S.VOL), "le vol attend la fin du jeu")
	verifie(c.apprend(S.ROT) and h.pouvoirs.pret(0), "un pouvoir appris arrive chargé")
	verifie(c.apprend(S.BOULE) and c.points == 8 and h.pouvoirs.pret(1), "puis la suivante, payée 2 points")
	verifie(not c.apprend(S.ROT) and c.points == 8, "le rang 2 attend le niveau 13")
	h.carrure.points = 0
	place(0, -60, Vector3.FORWARD, 12)
	await images(20)
	var haut := h.position.y
	await _saute()
	await images(12)
	h.veut_sauter = true
	await images(4)
	verifie(h.acro.sauts == 1, "double saut pas appris : rien en l'air")
	await _au_sol()
	c.apprend(S.DOUBLE)
	verifie(h.acro.par_envol() == 1 and h.acro.sait(Acrobaties.A.DOUBLE), "double saut appris")
	var repos := h.repos_roulade()
	c.apprend(S.ECLAIR)
	verifie(absf(h.repos_roulade() - repos / 2) < 0.01, "roulade éclair : %.2f s au lieu de %.2f" % [h.repos_roulade(), repos])
	# Le panneau : le bouton du jeu, une pastille, Apprendre, et retour au jeu.
	var ui: Interface = principal.interface
	ui._menu.visible = false
	ui._hud.visible = true
	await images(60)
	verifie(ui._arbre_vu > 0.9, "le bouton de l'arbre apparaît quand une compétence est à portée")
	await _doigt(ui._pos_arbre(), true)
	await images(40)
	verifie(get_tree().paused and ui._popup != null, "il ouvre l'arbre, jeu en pause")
	var dessin: Arbre = ui._popup.find_children("*", "Arbre", true, false)[0] if ui._popup.find_children("*", "Arbre", true, false).size() else null
	if dessin == null:
		for n in ui._popup.find_children("*", "Control", true, false):
			if n is Arbre:
				dessin = n
	var ecran := get_viewport().get_visible_rect()
	verifie(dessin != null and ecran.encloses(dessin.get_parent().get_parent().get_parent().get_global_rect()), "le panneau tient dans l'écran")
	for s: int in Competences.ARBRE:
		for t: int in Competences.ARBRE:
			if s < t and dessin.place(s).distance_to(dessin.place(t)) < 76.0:
				verifie(false, "pastilles trop proches : %d et %d" % [s, t])
	await _films_de_l_arbre(ui, dessin)
	dessin.choisie.emit(S.PLONGEON)
	dessin.choix = S.PLONGEON
	verifie(not c.sait(S.PLONGEON) and c.manque(S.PLONGEON).begins_with("D'abord"), "l'arbre dit ce qui manque : %s" % c.manque(S.PLONGEON))
	dessin.choix = S.ELAN
	dessin.choisie.emit(S.ELAN)
	for b: Button in ui._popup.find_children("*", "Button", true, false):
		if b.text.begins_with("Apprendre") or b.text.begins_with("Améliorer"):
			b.pressed.emit()
	verifie(c.sait(S.ELAN), "le bouton Apprendre apprend")
	ui._reprend()
	await images(20)
	verifie(not get_tree().paused, "et le jeu reprend")
	# Commencer tout en haut : il sait tout.
	c.apprises.clear()
	m.niveau = Puissance.MAX
	c.points = Competences.points_entre(1, Puissance.MAX)
	c.rattrape()
	verifie(Competences.ARBRE.keys().all(func(s: int) -> bool: return c.au_max(s)) and c.points == 0, "mode Cataclysme : tout est au maximum")
	verifie(h.acro.par_envol() == 4 and c.disponibles() == 0, "au maximum : cinq sauts, et plus rien à acheter")
	# Sprint au dernier rang : même une tour en acier ne l'arrête pas, à une puissance ridicule.
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for o: Objet in m.objets.duplicate():  # Une caisse rouge ferait le travail à sa place.
		m.objets.erase(o)
		o.queue_free()
	m._renfort = 999.0
	m.machine.set_physics_process(false)
	for rang in [2, 3]:
		c.apprises = {S.FULGURANT: rang}
		var b: Batiment = null
		for x in m.batiments:
			if x.mats[0] == Batiment.Mat.ACIER and x.restants == x.total:
				b = x
				break
		if b == null:
			verifie(false, "il reste une tour en acier pour l'essai")
			break
		await _pose_heros(b.position + Vector3(0.8, 0.1, b.taille.z * 0.8 + 11.0), Vector3.FORWARD, 30)
		c.points = 0
		m.camera.lacet = 0.0
		h.endurance = 1.0
		h.entree = Vector2(0, -1)
		h.bascule_turbo()
		await images(170)
		h.turbo = false
		h.entree = Vector2.ZERO
		verifie((h.position.z < b.position.z - 2.0) == (rang == 3), "sprint rang %d face à l'acier : z %.1f, %d blocs" % [rang, h.position.z - b.position.z, b.total - b.restants])
	print("hauteur de départ %.1f" % haut)


## Chaque compétence a son film : il tourne en boucle malgré la pause, et s'agrandit au toucher.
func _films_de_l_arbre(ui: Interface, dessin: Arbre) -> void:
	for s: int in Competences.ARBRE:
		var nom: String = Competences.S.keys()[s]
		if not FilmCompetence.existe(s):
			verifie(false, "%s a son film" % nom)
			continue
		var f: Dictionary = FilmsCompetences.FILMS[s]
		var tout: bool = ResourceLoader.exists("res://films/%s.ogv" % f.nom) and f.nom == nom.to_lower() and f.coupe > 1.0 and f.duree > f.coupe + 1.0
		for part in 2:  # Au moins un bouton à montrer à chaque rang.
			tout = tout and f.gestes.any(func(g: Array) -> bool: return (g[1] >= f.coupe) == (part == 1))
		verifie(tout, "%s a son film, aux deux rangs, avec ses boutons" % nom)
	var film: FilmCompetence = ui._popup.find_children("*", "Panel", true, false).filter(func(n: Node) -> bool: return n is FilmCompetence)[0]
	dessin.choisie.emit(Competences.S.BOULE)
	await images(10)
	var t := film.temps()
	await images(40)
	verifie(film.joue() and film.temps() > t, "le film avance pendant la pause (%.2f puis %.2f s)" % [t, film.temps()])
	verifie(film.rang() == 1, "il commence par le rang 1")
	film.touche.emit()
	await images(40)
	var voile := ui._popup.get_node_or_null("GrandFilm")
	verifie(voile != null and not film.joue(), "touché, il s'agrandit")
	if voile == null:
		return
	var grand: FilmCompetence = voile.get_child(0)
	verifie(grand.size.x > 800 and grand.joue() and get_viewport().get_visible_rect().encloses(grand.get_global_rect()), "en grand : %s" % grand.size)
	for i in 600:
		if grand.rang() == 3:
			break
		await images(1)
	verifie(grand.rang() == 3, "puis il montre le rang 3")
	for i in 600:
		if grand.rang() == 1:
			break
		await images(1)
	verifie(grand.rang() == 1 and grand.joue(), "et il recommence")
	grand.touche.emit()
	await images(40)
	verifie(ui._popup.get_node_or_null("GrandFilm") == null and film.joue(), "touché encore, il reprend sa place")


func captures_arbre() -> void:
	RenderingServer.render_loop_enabled = false  # Il faut --fixed-fps ; photo() rallume le dessin.
	var m := monde()
	var h := m.heros
	var ui: Interface = principal.interface
	ui._menu.visible = false
	ui._hud.visible = true
	m.sans_arret = true
	m.en_jeu = true
	h.fige = false
	m.gagne_xp(Puissance.seuil(24))
	h.change_niveau(24)
	_repartis(8, 6, 5)
	for s in [Competences.S.ROT, Competences.S.ELAN, Competences.S.BOULE, Competences.S.DOUBLE, Competences.S.PLANE, Competences.S.ECLAIR]:
		h.competences.apprend(s)
	place(0, -20, Vector3.FORWARD, 24)
	h.carrure.points = 4
	await images(50)
	await photo("arbre-bouton")
	ui.arbre()
	await images(50)
	await photo("arbre")
	# Toutes les autres cases, pour vérifier que les textes tiennent, puis un film en grand.
	var dessin: Arbre
	var film: FilmCompetence
	for n in ui._popup.find_children("*", "Control", true, false):
		if n is Arbre:
			dessin = n
		elif n is FilmCompetence:
			film = n
	var choix := dessin.choix
	for s: int in Competences.ARBRE:
		dessin.choix = s
		dessin.choisie.emit(s)
		await images(2)
		verifie(dessin.get_parent().size.y < 500.0, "%s : le texte tient (%.0f de haut)" % [Competences.S.keys()[s], dessin.get_parent().size.y])
	dessin.choix = Competences.S.ELAN
	dessin.choisie.emit(Competences.S.ELAN)
	await images(5)
	film.touche.emit()
	await images(355)  # Rang 3, bouton tenu.
	await photo("arbre-film")
	(ui._popup.get_node("GrandFilm").get_child(0) as FilmCompetence).touche.emit()
	await images(30)
	dessin.choix = choix
	dessin.choisie.emit(choix)
	await images(30)
	for b: Button in ui._popup.find_children("*", "Button", true, false):
		if b.text.begins_with("Apprendre"):
			b.pressed.emit()
	await images(14)
	await photo("arbre-appris")


func captures_turbo() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_calme()
	await place(1, 8, Vector3.FORWARD, 14)
	m.camera._sans_toucher = -99.0
	m.camera.lacet = 0.5
	h.entree = Vector2(0, -1).rotated(0.5)
	h.bascule_turbo()
	await images(75)
	await photo("sprint")
	h.entree = Vector2.ZERO
	await images(90)
	await place(4, 40, Vector3.FORWARD, 30)
	h.carrure.points = 0
	_repartis(9, 9, 9)
	var bm := m.batiments[7]
	h.position = bm.position + Vector3(0.8, 0.1, bm.taille.z * 0.8 + 12.0)
	h.tourne_vers(Vector3.FORWARD)
	m.camera._sans_toucher = -99.0
	m.camera.lacet = 0.9
	await images(200)
	h.entree = Vector2(0, -1).rotated(0.9)
	h.bascule_turbo()
	for k in 150:
		await images(1)
		if h.position.z < bm.position.z + bm.taille.z * 0.8 + 4.5:
			break
	await photo("aura-doree")
	await place(20, -20, Vector3.FORWARD, 60)
	h.carrure.points = 0
	_repartis(20, 20, 19)
	m.camera._sans_toucher = -99.0
	h.entree = Vector2.ZERO
	await images(200)
	await _decolle()
	h.position = Vector3(150, 90, 30)
	h.saut_tenu = false
	m.camera.lacet = -0.5
	m.camera.tangage = -0.3
	h.entree = Vector2(0, -1)
	h.bascule_turbo()
	await images(120)
	await photo("turbo")


func mesure_vol() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_calme()
	await _pose_heros(au_sol(20, -20), Vector3.FORWARD, 60)
	await images(60)
	await _decolle()
	h.saut_tenu = false
	for y: float in [3.0, 20.0, 50.0, 100.0, 200.0, 300.0]:
		h.position = Vector3(20, y, 0)
		h.velocity = Vector3.ZERO
		m.camera.tangage = -0.45
		await images(120)
		RenderingServer.render_loop_enabled = true
		await images(2)
		await RenderingServer.frame_post_draw
		print("  %3d m : %d dessins (%d visibles, %d ombres), %d k triangles" % [y, RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME),
			get_viewport().get_render_info(Viewport.RENDER_INFO_TYPE_VISIBLE, Viewport.RENDER_INFO_DRAW_CALLS_IN_FRAME),
			get_viewport().get_render_info(Viewport.RENDER_INFO_TYPE_SHADOW, Viewport.RENDER_INFO_DRAW_CALLS_IN_FRAME),
			RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME) / 1000])
		RenderingServer.render_loop_enabled = false


func captures_demesure() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_calme()
	await place(20, -20, Vector3.FORWARD, 60)
	h.carrure.points = 0
	_repartis(20, 20, 19)
	m.camera._sans_toucher = -99.0
	m.camera.lacet = 0.3
	await images(200)
	var b := m.batiments[17]
	h.position = b.position + Vector3(0, 0.1, b.taille.z * 0.8 + 1.5)
	h.velocity = Vector3.ZERO
	h.tourne_vers(Vector3.FORWARD)
	m.camera.lacet = -0.35
	m.camera.tangage = -0.05
	await images(120)
	await photo("bouton-soulever")
	h.fardeau.souleve()
	await images(150)
	await photo("soulever")
	h.tourne_vers(Vector3.FORWARD)
	await coup()
	await images(24)
	await photo("jeter")
	await images(150)
	m.camera.lacet = 0.3
	await _decolle()
	h.position = Vector3(20, 150, 20)
	h.saut_tenu = false
	h.entree = Vector2(0, -1)
	m.camera.tangage = -0.45
	await images(110)
	m.camera.lacet = -0.9
	m.camera.tangage = -0.3
	h.entree = Vector2(0, -1)
	await images(12)
	await photo("vol")
	h.entree = Vector2.ZERO
	h.position = Vector3(0, 170, -96)
	h.velocity = Vector3.ZERO
	await images(30)
	await coup()
	await _attend(func() -> bool: return h.position.y < 75.0, 300)
	await photo("meteorite")
	await _attend(func() -> bool: return h.envol.meteore < 0.0, 300)
	await images(14)
	await photo("impact")
	await images(400)
	m.camera.tangage = -0.75
	await _decolle()
	h.position = Vector3(0, 45, -60)
	h.saut_tenu = false
	await images(80)
	await photo("cratere")
	await images(120)


func captures_montagne() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_calme()
	await place(-62, -41, Vector3.LEFT, 5)
	m.camera.lacet = PI / 2
	m.camera.tangage = 0.02
	await images(150)
	await photo("montagne")
	h.position = Vector3(-94.6, 12.0, -23)
	await images(4)
	await _pousse_jusque(Vector3.LEFT, func() -> bool: return h.position.y > 14.0, 90)
	_pousse(Vector3(-1, 0, 1))
	m.camera.lacet = PI / 2 - 0.5
	m.camera._sans_toucher = -5.0
	await images(12)
	await photo("lianes")
	h.entree = Vector2.ZERO
	h.position = Vector3(-90, 8.9, -53)
	h.grimpe.lache()
	await images(30)
	await _pousse_jusque(Vector3.BACK, func() -> bool: return h.position.z > -51.4, 90)
	_saute()
	await _pousse_jusque(Vector3.BACK, func() -> bool: return h.grimpe.etat == Grimpe.E.CORDE, 90)
	m.camera.lacet = PI / 2 - 0.12
	m.camera.tangage = -0.1
	m.camera._sans_toucher = -9.0
	for i in 400:
		var v := h.velocity.z
		_pousse(Vector3.BACK * signf(v))
		await images(1)
		if v > 4.0 and h.grimpe.corde.dir.z > 0.45:
			break
	await photo("tarzan")
	h.grimpe.lache()
	h.entree = Vector2.ZERO
	h.grimpe._repos = 0.0
	h.position = Vector3(-112.2, 27.4, -61)
	h.velocity = Vector3.ZERO
	m.camera.lacet = PI / 2 + 0.5
	await _pousse_jusque(Vector3.LEFT, func() -> bool: return h.grimpe.etat == Grimpe.E.REBORD, 40)
	h.entree = Vector2.ZERO
	m.camera._sans_toucher = -9.0
	await images(40)
	await photo("rebord")
	h.grimpe.lache()
	h.position = Vector3(-109, 23, -29)
	await images(30)
	await _pousse_jusque(Vector3.LEFT, func() -> bool: return h.position.y > 23.0, 200)
	await photo("/tmp/grille")
	h.grimpe.lache()
	h.entree = Vector2.ZERO
	h.position = Vector3(-126.8, 36.1, -72)
	h.tourne_vers(Vector3.RIGHT)
	m.camera.lacet = -PI / 2 + 0.25
	m.camera.tangage = -0.3
	m.camera._sans_toucher = -9.0
	await images(170)
	await photo("sommet")
	await coup()
	m.camera.tangage = -0.45
	for k in 9:
		await images(35)
		await photo("/tmp/caillou%d" % k)


func captures_chantier() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	principal.interface._touches = true
	_calme()
	await place(-5, -128, Vector3(-0.85, 0, -0.6), 26)
	h.carrure.points = 0
	_repartis(9, 8, 8)
	m.camera.lacet = 0.95
	m.camera.tangage = 0.03
	await images(170)
	await photo("chantier")
	var g := m.structures[1]
	h.position = g.global_transform * Vector3(0, Structure.HAUT_GRUE + 0.1, -13.0)
	h.tourne_vers(g.bout() - g.position)
	m.camera.lacet = g.rotation.y + 0.35
	m.camera.tangage = -0.4
	h.velocity = Vector3.ZERO
	await images(50)
	await photo("grue")
	m.bombes.stock = 2
	h.position = au_sol(-3, -196)
	h.tourne_vers(Vector3(-0.8, 0, -0.75))
	m.camera.lacet = 0.65
	m.camera.tangage = -0.2
	h.velocity = Vector3.ZERO
	await images(60)
	m.bombes.vise = true
	await images(12)
	await photo("bombe")
	m.bombes.lance()
	for k in 8:
		await images(16)
		await photo("/tmp/bombe%d" % k)


func captures_panneaux() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	principal.interface.visible = false
	var oeil := Camera3D.new()
	oeil.fov = 40.0
	m.add_child(oeil)
	oeil.make_current()
	var k := 0
	for o in m.objets:
		if not o.has_meta("panneau"):
			continue
		m.heros.position = o.position + o.basis * Vector3(3.5, 0.1, 2.0)
		oeil.look_at_from_position(o.position + o.basis * Vector3(1.2, 2.2, 6.5), o.position + Vector3.UP * 1.7)
		await images(4)
		k += 1
		await photo("panneau-%d" % k)


func captures_roulade() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	await place(0, -108, Vector3(0, 0, -1), 23)
	h.carrure.points = 0
	_repartis(8, 7, 7)
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m._renfort = 999.0
	m.ajoute_ennemi(au_sol(2, -128), Ennemi.Type.ROQUETTE)
	m.camera.lacet = 0.3
	m.camera.tangage = -0.4
	await images(170)
	for o: Objet in m.objets.duplicate():
		if o.position.x > -2.0 and o.position.x < 9.0 and o.position.z < -100.0 and o.position.z > -118.0:
			m.objets.erase(o)
			o.queue_free()
	m.attaques.lance(m.ennemis[0], GrossesAttaques.BOMBES)
	await images(95)
	h.entree = Vector2(1, 0)
	h.roule()
	for k in 5:
		await images(6)
		await photo("/tmp/roulade%d" % k)
		if k == 1:
			await photo("roulade")
	h.entree = Vector2.ZERO


## Une tour qui s'écroule, image par image.
func captures_chute() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	await place(-6, -176, Vector3(-1, 0, 0.9), 40)
	h.carrure.points = 0
	principal.interface.visible = false
	var b := m.batiments[16]
	m.camera.set_process(false)
	m.camera.position = b.position + Vector3(30, 13, 26)
	m.camera.look_at(b.position + Vector3(0, 7, 0))
	await images(5)
	for i in b.total:
		if b.cases[i].y <= 1 and b.cases[i].x >= 1:
			b._retire(i)
	b._elan = Vector3(6, 0, 2)
	for k in 8:
		await images(20)
		await photo("/tmp/chute%d" % k)
		if k in [2, 4]:
			await photo("chute" if k == 2 else "gravats")


## Image carrée pour l'icône de l'appli.
func icone() -> void:
	principal.interface.visible = false
	var m := monde()
	m.camera.set_process(false)
	m.camera.fov = 34
	m.camera.position = m.heros.position + Vector3(-0.35, 2.1, 5.2)
	m.camera.look_at(m.heros.position + Vector3(-0.32, 1.42, 0))
	await images(30)
	await RenderingServer.frame_post_draw
	var i := get_viewport().get_texture().get_image()
	var c := i.get_height()
	i = i.get_region(Rect2i((i.get_width() - c) / 2, 0, c, c))
	i.resize(432, 432, Image.INTERPOLATE_LANCZOS)
	i.save_png("res://images/icone_fond.png")
	i = i.get_region(Rect2i(66, 66, 300, 300))
	i.resize(256, 256, Image.INTERPOLATE_LANCZOS)
	i.save_png("res://images/icone.png")


## Le bloc encore debout le plus proche, à hauteur de coup.
func _bloc_bas(b: Batiment, de: Vector3) -> Vector3:
	var r := b.position
	var mieux := 1e9
	for i in b.total:
		if b.vivants[i] and b.cases[i].y <= 1:
			var p := b.position + b.centre_local(i)
			var d := Vector2(p.x - de.x, p.z - de.z).length()
			if d < mieux:
				mieux = d
				r = p
	return r


func captures_pouvoirs() -> void:
	var m := monde()
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	await place(0, -150, Vector3(0, 0, -1), 50)
	m.camera.lacet = 0.12
	m.camera.tangage = -0.32
	await coup(70)
	await images(30)
	await photo("sol-arrache")
	await images(150)
	m.camera.tangage = -0.5
	await images(10)
	await photo("tranchee")
	for p: int in [0, 2, 3]:
		await place(-22, -112, Vector3(0, 0, 1), 40)
		m.heros.pouvoirs.remplis(p)
		m.heros.pouvoirs.vide(1)
		m.heros.pouvoirs.recharge(5)
		m.heros.lance_pouvoir(p)
		await images([30, 34, 48][p if p == 0 else p - 1])
		await photo("pouvoir-" + ["rot", "", "toupie", "plat"][p])
		await images(60)
	RenderingServer.render_loop_enabled = true


## Le robot va au bâtiment intact le plus proche, tape, recommence.
## Dans la première région, du niveau 1 à la porte de Normopole ; avec ZONE=normopole, du niveau 23 à la chute du siège.
func parcours() -> void:
	var ville: bool = principal.depart == Mondes.NORMOPOLE
	principal.interface._lance(Monde.DEPART_VILLE if ville else 1)
	await images(60)
	var m := monde()
	var gagne := func() -> bool: return m.fini if ville else m.camps.prochain() == null and m._antennes[1].detruit
	var h := m.heros
	var dernier := 0
	var bloque := 0
	var derniere := Vector3.ZERO
	Engine.time_scale = 1.0
	var i := 0
	var pire := 0.0
	var lents := 0
	var lances := 0
	var horloge := Time.get_ticks_usec()
	while not gagne.call() and i < 60 * 60 * minutes:
		i += 1
		var cible := Vector3.INF
		var mieux := 1e9
		for o: Objet in m.objets:
			var d := o.position.distance_to(h.position)
			if m.niveau <= 7 and not o._parti and o.fragile and d < mieux:
				mieux = d
				cible = o.position
		for b in m.batiments:
			if b.detruit or b.camp == Casse.Camp.VILLAGE:  # Un gentil robot : il ne casse que chez NORMA.
				continue
			var d: float = b.position.distance_to(h.position) + float(Batiment.PV[b.mats[0]]) * 6.0 / Puissance.degats(m.niveau) + (400.0 if b.mats[0] == 3 and m.niveau < Monde.NIVEAU_SIEGE else 0.0)
			if d < mieux:
				mieux = d
				cible = _bloc_bas(b, h.position)
		for c: Camp in (m.camps.liste if m.camps else []):  # Plus un bâtiment debout : restent les miradors et la machine à gris.
			for t: Variant in c.miradors + [c.pompe]:
				if c.etat != Camp.Etat.LIBRE and c.debout(t) and t.position.distance_to(h.position) + 60.0 < mieux:
					mieux = t.position.distance_to(h.position) + 60.0
					cible = t.position
		var bat := m.machine.active
		if not bat and m.cible == m.machine:
			cible = m.machine.position
		for bord: Vector2 in [Vector2(-150, -163), Vector2(-247, -262)] if ville else []:  # Par le tunnel, puis par l'escalier.
			var nord := cible.z < h.position.z
			var de := bord.x if nord else bord.y
			var a := bord.y if nord else bord.x
			if signf(h.position.z - a) != signf(cible.z - a) and absf(h.position.z - a) < 40.0:
				cible = Vector3(0, 0, a) if absf(h.position.x) < 3.0 else Vector3(0, 0, de)
				break
		var v := cible - h.position
		v.y = 0
		m.camera.lacet = 0.0
		var u := v.normalized()
		h.entree = Vector2(u.x, u.z)
		if i % 30 == 0:
			if h.position.distance_to(derniere) < 0.4:
				bloque += 1
			else:
				bloque = 0
			derniere = h.position
		if bloque > 30:
			h.entree = Vector2(u.z, -u.x)
			if bloque > 33:
				bloque = 0
		# Coup simple, puis de temps en temps un coup chargé ; un pouvoir dès qu'il est prêt.
		h.bouton_frappe = i % 26 < 5 or i % 260 < 60
		if i % 40 == 0:
			for p in 4:
				if h.lance_pouvoir(p):
					lances += 1
					break
		if bat:
			_robot_machine(i)
		if i % 3600 == 0:
			print("  %.0f s : xp %d, héros %s, vers %s" % [m.temps, m.xp, h.position.round(), cible.round()])
		if h.carrure.points > 0:
			h.carrure.ajoute((m.niveau + h.carrure.points) % 3)
			h.sculpte()
		if m.niveau != dernier:
			dernier = m.niveau
			print("niveau %d à %.0f s (xp %d, z %.0f)" % [dernier, m.temps, m.xp, h.position.z])
		await get_tree().physics_frame
		var ms := (Time.get_ticks_usec() - horloge) / 1000.0
		horloge = Time.get_ticks_usec()
		pire = maxf(pire, ms)
		if ms > 16.0:
			lents += 1
	print("calcul : pire image %.0f ms, %d images de plus de 16 ms sur %d" % [pire, lents, i])
	h.entree = Vector2.ZERO
	print("pouvoirs lancés : %d, sol creusé : %d points" % [lances, m.sol.creuse_total])
	verifie(lances >= 5, "les pouvoirs reviennent assez souvent")
	print("pannes : %d" % _tombes)
	print("voisinage : colère %.0f, %d pièces de réparations" % [m.voisinage.colere, m.voisinage.payees + m.voisinage.ardoise])
	print("fin à %.0f s, niveau %d, %d blocs, %d envolés, chatons %d/%d" % [m.temps, m.niveau, m.blocs_casses, m.ennemis_envoles, m.chats_sauves, m.chats_total])
	verifie(gagne.call(), "le robot fait tomber NORMA" if ville else "le robot libère les quatre camps et fait tomber la grande antenne")
	verifie(ville or m.verrou_normopole() == "", "et la porte de Normopole est ouverte")


## Vérifie que chaque palier contient le bon nombre de débris et que la mesure va au bout.
func banc() -> void:
	var r := Banc.resume(5, PackedFloat32Array([10, 10, 10, 10, 10, 10, 10, 10, 10, 110]))
	verifie(is_equal_approx(r.ips, 50.0) and r.creux < 10.0, "moyenne et creux calculés sur la durée des images")
	var vue := DisplayServer.get_name() != "headless"
	var ecran: Interface = principal.interface
	if vue:
		await images(90)
		await photo("menu")
	ecran._explique_mesure()
	await images(40)
	if vue:
		await photo("mesure-avant")
	ecran._ferme_popup(false)
	ecran._menu.visible = false
	principal._mesurer()
	var b: Banc = principal.banc
	b.paliers = [0, 60, 260, 600]
	b.chauffe = 1.5
	b.mesure = 1.0
	b.plancher = 0.0  # Tous les paliers, même sur une machine lente.
	var fini := [false]
	b.termine.connect(func(_s: Array, _r: String) -> void: fini[0] = true)
	var vus := {}
	var limite := Time.get_ticks_msec() + 200000
	while not fini[0] and Time.get_ticks_msec() < limite:
		await get_tree().process_frame
		var n: int = b.paliers[b._palier]
		if b._temps > b.chauffe and b._a_placer == n:
			vus[n] = maxi(int(vus.get(n, 0)), monde().destruction.actifs)
			if vue and n == 260 and b._serie == 0 and b._temps < b.chauffe + 0.4:
				await photo("mesure")
	verifie(fini[0], "le banc va jusqu'au bout des deux séries")
	for n: int in vus:
		verifie(vus[n] == n, "palier %d : %d débris actifs" % [n, vus[n]])
	print(b.rapport())
	verifie(b.series[0].size() > 0 and b.series[1].size() > 0, "chaque série a des résultats")
	await images(40)
	if vue:
		await photo("mesure-resultats")
	principal._recommencer()
	await images(10)
	verifie(monde().destruction.nombre() == Jeu.DEBRIS[1] and principal.banc == null, "retour au menu avec un monde neuf")
	principal._mesurer()
	await images(10)
	principal.notification(NOTIFICATION_APPLICATION_PAUSED)
	verifie(principal.banc._fini, "quitter le jeu arrête la mesure")


# --- La machine ------------------------------------------------------------------

## Un pas du robot face à la machine : il va à la pièce la plus proche, tape, arrache, lance.
func _robot_machine(i: int) -> void:
	var m := monde()
	var h := m.heros
	var x := m.machine
	var but := x.position
	var portee := 2.0
	if x.etat != Machine.Etat.NOYAU:
		var mieux := 1e9
		for p in x.parties:
			if p.perdue or (m.visee.active and p != m.visee.piece):
				continue
			var d := p.centre_global().distance_to(h.position) - (6.0 if p.descellee else 0.0)
			if d < mieux:
				mieux = d
				but = p.centre_global()
				portee = 2.4
	var v := but - h.position
	v.y = 0
	if not m.visee.active:
		m.camera.lacet = 0.0
	# La pièce est de l'autre côté : il fait le tour au lieu de foncer dans la carrosserie.
	var vers := x.position - h.position
	vers.y = 0
	var travers := vers.cross(v.normalized()).y
	if x.etat != Machine.Etat.NOYAU and v.length() > 2.6 and vers.dot(v) > 0.0 and v.length() > vers.length() + 0.6 and absf(travers) < 2.6:
		v = vers.normalized().rotated(Vector3.UP, (1.5 if vers.length() < 4.5 else 0.7)) * 5.0
	var u := v.normalized()
	h.entree = (Vector2(u.x, u.z) if v.length() > portee else Vector2(u.x, u.z) * 0.13).rotated(m.camera.lacet)
	h.bouton_frappe = i % 24 < 4


## Touche l'écran comme le ferait un doigt.
func doigt(pos: Vector2, index := 5) -> void:
	for appuie: bool in [true, false]:
		var e := InputEventScreenTouch.new()
		e.index = index
		e.position = pos
		e.pressed = appuie
		principal.interface._input(e)
		await images(2)


func _essai_verrou() -> void:
	var ecran: Interface = principal.interface
	ecran._lance(0)
	await images(60)
	var m := monde()
	var x := m.machine
	var h := m.heros
	await doigt(ecran._pos_piece("queue"))
	verifie(not m.visee.active, "pas de verrou tant que la machine dort")
	h.position = au_sol(0, -50)
	x.position = au_sol(0, -60)
	x.reveille()
	x._sonne(60.0)
	await images(5)
	for p in x.parties:
		await doigt(ecran._pos_piece(p.cle))
		verifie(m.visee.piece == p and ecran._doigt_manche == -1, "toucher l'icône verrouille : %s" % p.titre)
	# Le manche marche toujours pendant qu'un autre doigt choisit une pièce.
	var e := InputEventScreenTouch.new()
	e.index = 0
	e.position = Vector2(165, 570)
	e.pressed = true
	ecran._input(e)
	await doigt(ecran._pos_piece("patte_g"), 1)
	verifie(ecran._doigt_manche == 0 and m.visee.piece == x.partie("patte_g"), "changer de pièce ne lâche pas le manche")
	ecran._relache()
	# Entre deux pièces, le coup va à celle qui est verrouillée.
	m.visee.verrouille(x.partie("cuve"))
	var g := x.partie("patte_g")
	var c := x.partie("cuve")
	h.position = au_sol(g.centre_global().x * 1.9, x.position.z)
	await images(70)
	var d := x.position - h.position
	verifie(absf(angle_difference(m.camera.lacet, atan2(-d.x, -d.z))) < 0.35, "la caméra suit la pièce verrouillée")
	var avant_c := c.pv
	var avant_g := g.pv
	h.bouton_frappe = true
	await images(4)
	h.bouton_frappe = false
	await images(30)
	verifie(c.pv < avant_c and g.pv == avant_g, "le coup touche la pièce verrouillée, pas sa voisine")
	x._separe(c).queue_free()
	await images(3)
	verifie(m.visee.active and m.visee.piece != c, "pièce arrachée : le verrou passe à une autre")
	await doigt(ecran._pos_piece(m.visee.piece.cle))
	verifie(not m.visee.active, "retoucher l'icône lâche le verrou")
	await doigt(ecran._pos_piece("cuve"))
	verifie(not m.visee.active, "une pièce déjà partie ne se verrouille pas")


func machine() -> void:
	var m := monde()
	var x := m.machine
	verifie(x.parties.size() == 5, "cinq pièces à arracher")
	verifie(Machine.Etat.ASPIRE in x.attaques(10, 1) and Machine.Etat.CHARGE in x.attaques(10, 1) and Machine.Etat.TIRE in x.attaques(10, 1), "entière : elle aspire, charge et tire")
	verifie(x.attaques(4, -1) == ([Machine.Etat.BALAIE] as Array[Machine.Etat]), "entière : elle balaie derrière elle")
	await _essai_verrou()
	await principal._recommencer()
	await images(5)
	m = monde()
	x = m.machine
	var v0 := x.vitesse()
	var r0 := x.rotation_max()
	x._separe(x.partie("trompe")).queue_free()
	verifie(not Machine.Etat.ASPIRE in x.attaques(10, 1), "sans trompe : plus d'aspiration")
	x._separe(x.partie("queue")).queue_free()
	verifie(x.attaques(4, -1).is_empty() and x.rotation_max() < r0, "sans queue : plus de balayage, elle tourne moins bien")
	x._separe(x.partie("cuve")).queue_free()
	verifie(not Machine.Etat.TIRE in x.attaques(10, 1) and x.vitesse() > v0, "sans cuve : plus de colis, mais plus rapide")
	x._separe(x.partie("patte_g")).queue_free()
	verifie(Machine.Etat.CHARGE in x.attaques(10, 1) and x.vitesse() < v0, "sans une patte : elle charge encore, en boitant")
	x._separe(x.partie("patte_d")).queue_free()
	verifie(x.attaques(10, 1).is_empty() and x.etat == Machine.Etat.AGONIE, "sans rien : c'est la fin")
	await images(130)
	verifie(x.etat == Machine.Etat.NOYAU, "le noyau sort de la carcasse")

	var tirage := 100
	for niveau in [12, 12, 12, 50]:
		await principal._recommencer()
		await images(5)
		m = monde()
		x = m.machine
		seed(tirage)
		tirage += 1
		principal.interface._lance(0)
		await images(60)
		if niveau > 12:
			m.xp = Puissance.seuil(niveau)
			m.niveau = niveau
			m.heros.change_niveau(niveau)
		var tombes := _tombes
		var arrachees := 0
		var porte := false
		var vus := {}
		var i := 0
		while not x.vaincue and i < 60 * 300:
			i += 1
			_robot_machine(i)
			# Un combat sur deux se joue verrouillé, une pièce après l'autre dans l'ordre inverse.
			if tirage % 2 and x.active and x.restantes() > 0 and not m.visee.active:
				var dernieres := x.parties.filter(func(p: Machine.Partie) -> bool: return not p.perdue)
				m.visee.verrouille(dernieres[-1])
			vus[Machine.Etat.keys()[x.etat]] = true
			if m.heros.porte != null and not porte:
				arrachees += 1
			porte = m.heros.porte != null
			await get_tree().physics_frame
		m.heros.entree = Vector2.ZERO
		m.heros.bouton_frappe = false
		print("  niveau %d : %.0f s, %d pannes, %d pièces arrachées à la main, niveau final %d, états %s" % [niveau, x.temps, _tombes - tombes, arrachees, m.niveau, vus.keys()])
		verifie(x.vaincue, "niveau %d : le robot démonte la machine jusqu'au bout" % niveau)
		if niveau == 12:
			verifie(arrachees >= 2, "des pièces ont été arrachées à la main")
			await images(260)
			verifie(principal.interface._popup != null, "l'écran de fin s'affiche")
			get_tree().paused = false
			principal.interface._ferme_popup(false)
			await images(5)
			verifie(m.cible == m._antennes[0] and m.en_jeu, "l'aventure peut continuer vers l'antenne")


## Le réglage rend l'ancien modèle, pièce par pièce, sans rien changer d'autre.


## La machine immobile sous plusieurs angles, puis en morceaux.
func captures_tamanorme() -> void:
	Engine.max_fps = 0
	DirAccess.make_dir_recursive_absolute("/tmp/vues")
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(0)
	await images(75)
	var m := monde()
	var x := m.machine
	x.position = au_sol(0, -62)
	x.active = true
	x.set_physics_process(false)
	principal.interface.visible = false
	m.heros.position = au_sol(20, -40)
	m.heros.set_physics_process(false)
	var cam := Camera3D.new()
	cam.fov = 42
	m.add_child(cam)
	cam.make_current()
	for vue: Array in [["face", 0.5, 11.0, 2.6], ["profil", 1.5, 12.0, 2.4], ["dos", 2.6, 12.0, 4.0], ["morceaux", 0.6, 10.0, 3.2], ["noyau", 0.4, 4.6, 1.6]]:
		x._cap = PI
		x.rotation.y = PI
		if vue[0] == "morceaux":
			for c in ["cuve", "patte_d"]:
				x._separe(x.partie(c)).position = x.position + Vector3(-4.2 if c == "cuve" else 3.6, 1.2, 1.5)
			x._descelle(x.partie("queue"))
		elif vue[0] == "noyau":
			x._change(Machine.Etat.NOYAU)
			x._caisse.visible = false
			x._noyau.visible = true
			for p in m.get_children():
				if p is Piece:
					p.visible = false
		x._bulle.visible = false
		cam.position = x.position + Vector3(sin(vue[1]) * vue[2], vue[3], cos(vue[1]) * vue[2])
		cam.look_at(x.position + Vector3.UP * (0.8 if vue[0] == "noyau" else 1.9))
		await images(40)
		await photo("/tmp/vues/tama-%s" % vue[0])
	RenderingServer.render_loop_enabled = true


func captures_machine() -> void:
	Engine.max_fps = 0
	# Seules les images gardées sont dessinées : il faut --fixed-fps 60, et pas de particules GPU dans le jeu.
	RenderingServer.render_loop_enabled = false
	await images(90)
	await photo("menu")
	principal.interface._lance(0)
	await images(75)
	var m := monde()
	var x := m.machine
	var h := m.heros
	var cadre := func(ou: Vector3, cote: float, haut := -0.2) -> void:
		h.position = ou
		h.velocity = Vector3.ZERO
		h.vie = 100.0
		var d := x.position - ou
		h.tourne_vers(Vector3(d.x, 0, d.z))
		m.camera.lacet = atan2(-d.x, -d.z) + cote
		m.camera.tangage = haut
		m.camera._cible = ou + Vector3.UP * 2.0
	x.position = Vector3(0, 0, -62)
	cadre.call(au_sol(0, -52), 0.5)
	x._cap = PI - 0.9
	x.rotation.y = x._cap
	x.reveille()
	x._pause = 9.0
	x.set_physics_process(false)
	await images(220)
	cadre.call(au_sol(-1, -50), 0.45)
	await images(20)
	x._cap = PI - 0.9
	m.visee.verrouille(x.partie("cuve"))
	await images(30)
	await photo("machine")
	await images(1)
	x.set_physics_process(true)
	x._cap = PI
	x._prepare(Machine.Etat.ASPIRE)
	cadre.call(au_sol(-1.5, -46), 0.6)
	await images(62)
	await photo("machine-aspire")
	x._sonne(20.0)
	m.visee.verrouille(x.partie("patte_g"))
	x.partie("patte_g").pv = 0.0
	x.partie("cuve").pv *= 0.6
	x.partie("trompe").pv *= 0.35
	x._descelle(x.partie("patte_g"))
	x._cap = PI
	cadre.call(x.partie("patte_g").centre_global() * Vector3(1, 0, 1) + Vector3(3.0, 0.1, 1.0), 0.6)
	await images(45)
	await photo("machine-descellee")
	await coup()
	await images(48)
	await photo("machine-arrachee")
	x._change(Machine.Etat.POURSUIT)
	x._pause = 9.0
	for c in ["trompe", "queue"]:
		x._detache(x.partie(c), Vector3(3, 0, 3))
	x._change(Machine.Etat.TIRE)
	await images(45)
	await photo("machine-colis")
	for c in ["cuve", "patte_d"]:
		x._detache(x.partie(c), Vector3(-3, 0, 3))
	h.lache_piece()
	await images(135)
	cadre.call(x.position + Vector3(1.5, 0.1, 7.0), 0.75, -0.3)
	await images(12)
	await photo("machine-noyau")
	x._envole(Vector3.FORWARD)
	await images(260)
	await photo("machine-fin")
	RenderingServer.render_loop_enabled = true
	get_tree().paused = false


# --- Planche volante -----------------------------------------------------------

func _allure() -> float:
	var v := monde().heros.velocity
	return Vector2(v.x, v.z).length()


## Pose le héros sur la planche, à l'arrêt.
func _sur_planche(x: float, z: float, vers: Vector2) -> void:
	var m := monde()
	var h := m.heros
	h.fige = false
	if h.planche.active:
		h.monte_descend()
	h.position = Vector3(x, m.hauteur(x, z) + 0.6, z)
	h.velocity = Vector3.ZERO
	h.tourne_vers(Vector3(vers.x, 0, vers.y))
	h.monte_descend()
	m.camera.lacet = 0.0
	m.camera._sans_toucher = -999.0  # La caméra ne tourne pas : les directions du manche restent simples.


## Vrais appuis sur l'écran : gaz, turbo en glissant, frein, saut.
func _appuis() -> void:
	var it: Interface = principal.interface
	var pl := monde().heros.planche
	it._menu.visible = false
	it._hud.visible = true
	_sur_planche(150, -110, Vector2.RIGHT)
	await images(40)
	_doigt(it._pos_pouce(), true)
	await images(20)
	verifie(pl.veut_gaz and pl.gaz > 0.9 and not monde().heros.bouton_frappe, "le pouce sur GAZ accélère")
	var g := InputEventScreenDrag.new()
	g.index = 3
	g.position = it._pos_turbo()
	it._input(g)
	verifie(pl.veut_gaz and pl.veut_turbo, "glisser vers TURBO garde le gaz")
	_doigt(it._pos_turbo(), false)
	verifie(not pl.veut_gaz and not pl.veut_turbo, "lever le pouce relâche tout")
	_doigt(it._pos_frein(), true)
	verifie(pl.veut_frein, "FREIN freine")
	_doigt(it._pos_frein(), false)
	_doigt(it._pos_saut(), true)
	verifie(pl.veut_bondir and not pl.veut_frein, "SAUT saute")
	_doigt(it._pos_saut(), false)
	_doigt(it._pos_frappe(), true)
	verifie(monde().heros.bouton_frappe and not pl.veut_gaz, "CASSER casse toujours")
	_doigt(it._pos_frappe(), false)
	it._touches = true
	for k in 2:
		_doigt(it._pos_vire(k), true)
		await images(3)
		var leger: float = absf(monde().heros.entree.x)
		await images(15)
		verifie(leger < 0.6 and monde().heros.entree.x == k * 2.0 - 1.0, "la flèche %s tourne, en douceur (%.2f puis %.0f)" % [["gauche", "droite"][k], leger, monde().heros.entree.x])
		_doigt(it._pos_vire(k), false)
		await images(20)
		verifie(monde().heros.entree == Vector2.ZERO, "la lâcher remet droit")
	_doigt(Vector2(300, 200), true)
	verifie(it._doigt_manche == -1 and it._doigts_vire.is_empty(), "plus de manche sur la planche")
	_doigt(Vector2(300, 200), false)
	it._touches = false
	await images(60)


func _doigt(p: Vector2, appuye: bool) -> void:
	var t := InputEventScreenTouch.new()
	t.index = 3
	t.position = p
	t.pressed = appuye
	principal.interface._input(t)


func _leve() -> void:
	var h := monde().heros
	h.entree = Vector2.ZERO
	h.planche.veut_gaz = false
	h.planche.veut_frein = false


## Traduit une direction voulue en manche et pédales, comme le ferait un joueur.
func _commande(vers: Vector2, frein := false) -> void:
	var h := monde().heros
	var ecart := wrapf(atan2(-vers.x, -vers.y) - h._cap, -PI, PI)
	h.entree = Vector2(clampf(-ecart * 3.5, -1.0, 1.0), 0)
	h.planche.veut_frein = frein
	h.planche.veut_gaz = not frein and vers.length() > 0.1 and absf(ecart) < 1.9


func _mene(vers: Vector2, n: int) -> void:
	for k in n:
		_commande(vers)
		await images(1)


## Un pilote ordinaire : il vise un point devant lui sur le tracé, et lève le pied dans les virages.
func _pilote(pts: PackedVector2Array, ferme: bool, vmax: float, avance: float, jusqua: Callable, limite: int, suivi := Callable()) -> int:
	var h := monde().heros
	var k := 0
	var mieux := INF
	for i in pts.size():
		var d := pts[i].distance_squared_to(Vector2(h.position.x, h.position.z))
		if d < mieux:
			mieux = d
			k = i
	for n in limite:
		if jusqua.call():
			_leve()
			return n
		var p := Vector2(h.position.x, h.position.z)
		var v := Vector2(h.velocity.x, h.velocity.z)
		for e in 6:
			var s := (k + 1) % pts.size() if ferme else mini(k + 1, pts.size() - 1)
			if pts[s].distance_squared_to(p) <= pts[k].distance_squared_to(p):
				k = s
		var loin := avance + v.length() * 0.35
		var j := k
		var fait := 0.0
		while fait < loin and (ferme or j < pts.size() - 1):
			fait += pts[j].distance_to(pts[(j + 1) % pts.size()])
			j = (j + 1) % pts.size()
		var but := pts[j]
		if not ferme and j == pts.size() - 1:
			but += (pts[j] - pts[j - 1]).normalized() * 12.0
		var d := (but - p).normalized()
		var vise := d * vmax
		var correction := vise - v
		if v.length() > vmax + 3.0 or (v.length() > 8.0 and v.normalized().dot(d) < 0.2):
			_commande(d, true)
		else:
			_commande(correction.normalized() if correction.length() > 2.0 else d)
			h.planche.veut_gaz = h.planche.veut_gaz and v.length() < vmax + 1.0
		if suivi.is_valid():
			suivi.call(n)
		await get_tree().physics_frame
	_leve()
	return limite


func planche() -> void:
	var m := monde()
	var h := m.heros
	var pl := h.planche
	m.sans_arret = true
	m.en_jeu = true
	m.niveau = 12
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	# Le relief : jamais sous zéro, raccordé au hameau, route sans marche.
	var pire := 0.0
	var r := m.plaine.route_boucle
	for i in r.size():
		pire = maxf(pire, absf(m.hauteur(r[i].x, r[i].y) - m.hauteur(r[(i + 1) % r.size()].x, r[(i + 1) % r.size()].y)) / 4.0)
	verifie(pire < 0.3, "route : pente maximale %.0f %%" % (pire * 100))
	print("boucle : %d m, arbres : %d, boulons : %d" % [r.size() * 4, m.plaine.arbres.size(), m.plaine.boulons.size()])
	# Passage du hameau à la plaine, sans mur.
	_sur_planche(20, -40, Vector2.RIGHT)
	await _mene(Vector2(1, 0), 360)
	verifie(h.position.x > 100.0, "on passe du hameau à la plaine (x = %.0f)" % h.position.x)
	# L'élan : lancé, il glisse longtemps ; en virage, la trajectoire suit avec du retard.
	_sur_planche(150, -110, Vector2.RIGHT)
	await _mene(Vector2(1, 0), 170)
	var v := _allure()
	verifie(v > 20.0 and v < 31.0, "vitesse après 3 s : %.0f m/s" % v)
	await _mene(Vector2(0, 1), 20)
	var ecart := absf(wrapf(atan2(-h.velocity.x, -h.velocity.z) - h._cap, -PI, PI))
	verifie(ecart > 0.4, "virage : le nez devance la trajectoire de %.0f degrés" % rad_to_deg(ecart))
	verifie(pl.derape > 6.0, "ça dérape (%.0f m/s de côté)" % pl.derape)
	await _mene(Vector2(0, 1), 72)
	ecart = absf(wrapf(atan2(-h.velocity.x, -h.velocity.z) - h._cap, -PI, PI))
	verifie(ecart < 0.25 and _allure() > 12.0, "puis elle raccroche (%.0f degrés, %.0f m/s)" % [rad_to_deg(ecart), _allure()])
	_sur_planche(150, -110, Vector2.RIGHT)
	h.velocity = Vector3(25, 0, 0)
	pl.veut_gaz = false
	h.entree = Vector2.ZERO
	var de := h.position
	await images(120)
	verifie(de.distance_to(h.position) > 25.0, "manche lâché : il glisse %.0f m en 2 s" % de.distance_to(h.position))
	# Le frein arrête court, puis fait reculer ; freiner en tournant met en travers.
	_sur_planche(150, -110, Vector2.RIGHT)
	h.velocity = Vector3(24, 0, 0)
	de = h.position
	pl.veut_frein = true
	var arret := 0
	while _allure() > 1.0 and arret < 240:
		await images(1)
		arret += 1
	verifie(arret < 110 and de.distance_to(h.position) < 24.0, "frein : arrêt en %.1f s et %.0f m" % [arret / 60.0, de.distance_to(h.position)])
	await images(70)
	verifie(h.velocity.x < -1.0, "puis elle recule doucement")
	pl.veut_frein = false
	var travers := []
	for frein: bool in [false, true]:
		_sur_planche(150, -110, Vector2.RIGHT)
		h.velocity = Vector3(24, 0, 0)
		pl.veut_frein = frein
		h.entree = Vector2(1, 0)
		await images(24)
		travers.append(absf(wrapf(atan2(-h.velocity.x, -h.velocity.z) - h._cap, -PI, PI)))
		pl.veut_frein = false
	verifie(travers[1] > travers[0] * 1.2, "freiner en virage la met en travers (%.0f degrés contre %.0f)" % [rad_to_deg(travers[1]), rad_to_deg(travers[0])])
	h.entree = Vector2.ZERO
	await _appuis()
	# Saut simple, saut chargé, et améliorations.
	var sommets := []
	for charge: int in [2, 40]:
		_sur_planche(230, -110, Vector2.RIGHT)
		await images(50)
		pl.veut_bondir = true
		await images(charge)
		pl.veut_bondir = false
		var haut := 0.0
		for k in 90:
			await images(1)
			haut = maxf(haut, h.position.y - m.hauteur(h.position.x, h.position.z))
		sommets.append(haut)
	verifie(sommets[0] > 1.5 and sommets[1] > sommets[0] * 1.4, "saut court %.1f m, saut chargé %.1f m" % sommets)
	verifie(not pl.ameliore(0), "pas d'amélioration sans point")
	pl.points = 13
	var avant := pl.acceleration()
	for k in 13:
		pl.ameliore(k % 4)
	verifie(pl.niveaux == [3, 3, 3, 3] and pl.points == 1 and pl.acceleration() > avant, "améliorations limitées à trois par pièce")
	# Tout amélioré, elle doit encore déraper.
	_sur_planche(150, -110, Vector2.RIGHT)
	await _mene(Vector2(1, 0), 170)
	await _mene(Vector2(0, 1), 20)
	verifie(pl.derape > 5.0 and _allure() < 35.0, "au maximum, encore de l'élan (%.0f m/s, %.0f de côté)" % [_allure(), pl.derape])
	pl.niveaux = [0, 0, 0, 0]
	# Chaque tremplin envoie vraiment en l'air. Et un tuyau.
	for t: Array in Plaine.TREMPLINS:
		var cap := Vector2(-sin(deg_to_rad(t[2])), -cos(deg_to_rad(t[2])))
		_sur_planche(t[0] - cap.x * 12, t[1] - cap.y * 12, cap)
		h.velocity = Vector3(cap.x, 0, cap.y) * 24.0
		var air := 0.0
		for k in 150:
			_commande(cap)
			await images(1)
			air = maxf(air, pl.en_air)
		verifie(air > 0.7, "tremplin : %.1f s en l'air" % air)
	var rl := m.plaine.rails[0]
	_sur_planche(rl[2].x, rl[2].z, Vector2(rl[3].x - rl[2].x, rl[3].z - rl[2].z))
	h.velocity = (rl[3] - rl[2]).normalized() * 18.0
	h.position = rl[2] + Vector3.UP * 0.9
	pl.en_air = 0.5
	var sur := 0
	for k in 720:
		await images(1)
		if pl.rail >= 0:
			sur += 1
	verifie(sur > 90 and pl.rail < 0, "tuyau : %.1f s de glisse, puis il en sort" % (sur / 60.0))
	# Chocs : une botte éclate sans ralentir, un arbre coûte cher.
	var botte: Objet
	for o in m.objets:
		if o.couleur == Color(0.93, 0.78, 0.38):
			botte = o
			break
	_sur_planche(botte.position.x - 6, botte.position.z, Vector2.RIGHT)
	h.velocity = Vector3(20, 0, 0)
	await _mene(Vector2(1, 0), 30)
	verifie(not is_instance_valid(botte) and _allure() > 17.0, "une botte de foin éclate au passage (%.0f m/s après)" % _allure())
	var a: Dictionary
	for x in m.plaine.arbres:
		if x.vivant and m.plaine.arbres_pres(x.p - Vector3(4, 0, 0), 3.0).is_empty():
			a = x
			break
	_sur_planche(a.p.x - 5, a.p.z, Vector2.RIGHT)
	h.velocity = Vector3(20, 0, 0)
	await _mene(Vector2(1, 0), 17)
	verifie(not a.vivant and _allure() < 13.0, "un arbre arrête presque (%.0f m/s après)" % _allure())
	# Un pilote ordinaire boucle la route, puis la forêt : lentement sans bosse, vite avec.
	m._peuple_plaine()
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	var tour := m.plaine.defis[0]
	var g := tour.portes[0]
	var dep := g * Vector3(0, 0, 14)
	_sur_planche(dep.x, dep.z, Vector2(-g.basis.z.x, -g.basis.z.z))
	await _pilote(r, true, 24.0, 7.0, func() -> bool: return tour.fini, 60 * 110)
	verifie(tour.fini, "tour de la plaine : %.1f s, %d bosses, médaille %d" % [tour.temps, tour.chocs, tour.medaille])
	var bois := m.plaine.defis[1]
	for vm: float in [11.0, 17.0, 24.0]:
		bois.fini = false
		bois.medaille = 0
		g = bois.portes[0]
		dep = g * Vector3(0, 0, 10)
		_sur_planche(dep.x, dep.z, Vector2(-g.basis.z.x, -g.basis.z.z))
		await _pilote(m.plaine.sentier, false, vm, 2.5, func() -> bool: return bois.fini, 60 * 60)
		print("forêt à %.0f m/s : %s en %.1f s, %d bosses, médaille %d, porte %d" % [vm, "finie" if bois.fini else "RATÉE", bois.temps, bois.chocs, bois.medaille, bois.prochaine])
		if vm < 12.0:
			verifie(bois.fini and bois.chocs <= 2, "la forêt se traverse prudemment presque sans bosse")
	verifie(pl.points > 1, "les défis donnent des points (%d)" % pl.points)
	h.monte_descend()
	await images(60)
	verifie(h.is_on_floor(), "il redescend et marche dans la plaine")
	print("boulons ramassés : %d" % m.plaine.boulons_pris)


## La planche sous plusieurs angles, sans l'interface, puis en route.
func captures_modele() -> void:
	var m := monde()
	var h := m.heros
	var pl := h.planche
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(-1)
	await images(90)
	m.en_jeu = true
	_sur_planche(150, -110, Vector2.RIGHT)
	await images(60)
	principal.interface.visible = false
	m.camera.set_process(false)
	for vue: Array in [["dos", Vector3(-0.8, 1.3, 1.9)], ["face", Vector3(1.2, 0.7, -2.0)], ["dessus", Vector3(1.0, 2.0, 1.1)]]:
		for seule in [false, true]:
			for c in h._modele.get_children():
				if c != pl:
					c.visible = not seule
			var o := h.position + Vector3.UP * (0.0 if seule else 0.6)
			var v: Vector3 = vue[1] * (0.85 if seule else 1.45)
			m.camera.position = o + v.rotated(Vector3.UP, h._cap)
			m.camera.look_at(o)
			await images(2)
			await photo("modele-%s%s" % [vue[0], "-seule" if seule else ""])
	for c in h._modele.get_children():
		c.visible = c != pl or pl.active
	principal.interface.visible = true
	m.camera.set_process(true)
	var tour := m.plaine.defis[0]
	var dep := tour.portes[0] * Vector3(0, 0, 14)
	_sur_planche(dep.x, dep.z, Vector2(-tour.portes[0].basis.z.x, -tour.portes[0].basis.z.z))
	m.camera.lacet = atan2(tour.portes[0].basis.z.x, tour.portes[0].basis.z.z)
	await _filme(m.plaine.route_boucle, true, 24.0, 7.0, 420)
	await photo("modele-route")
	pl.points = 3
	for k in 3:
		pl.ameliore(Planche.A.MOTEUR)
	pl.veut_turbo = true
	await _filme(m.plaine.route_boucle, true, 30.0, 7.0, 40)
	await photo("modele-moteur3")


func captures_planche() -> void:
	var m := monde()
	var h := m.heros
	var pl := h.planche
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(-1)
	await images(90)
	m.en_jeu = true
	var suivre := func() -> void: m.camera._sans_toucher = 5.0
	suivre.call()
	var tour := m.plaine.defis[0]
	var dep := tour.portes[0] * Vector3(0, 0, 14)
	await photo("planche-entree")
	_sur_planche(dep.x, dep.z, Vector2(-tour.portes[0].basis.z.x, -tour.portes[0].basis.z.z))
	m.camera.lacet = atan2(tour.portes[0].basis.z.x, tour.portes[0].basis.z.z)
	await _filme(m.plaine.route_boucle, true, 24.0, 7.0, 420)
	await photo("planche-route")
	# Tremplin
	var t := m.plaine.tremplins[0]
	_sur_planche(t.x, t.z + 26, Vector2.UP)
	h.velocity = Vector3(0, 0, -25)
	pl.veut_turbo = true
	await _mene(Vector2(0, -1), 88)
	await photo("planche-tremplin")
	pl.veut_turbo = false
	# Forêt
	var bois := m.plaine.defis[1]
	dep = bois.portes[0] * Vector3(0, 0, 10)
	_sur_planche(dep.x, dep.z, Vector2(-bois.portes[0].basis.z.x, -bois.portes[0].basis.z.z))
	m.camera.lacet = atan2(bois.portes[0].basis.z.x, bois.portes[0].basis.z.z)
	await _filme(m.plaine.sentier, false, 14.0, 2.5, 330)
	await photo("planche-foret")
	# Tuyau
	var rl := m.plaine.rails[2]
	_sur_planche(rl[1].x, rl[1].z, Vector2(rl[2].x - rl[1].x, rl[2].z - rl[1].z))
	m.camera.lacet = h._cap + 0.5
	h.velocity = (rl[2] - rl[1]).normalized() * 20.0
	h.position = rl[1] + Vector3.UP * 0.9
	pl.en_air = 0.5
	await images(75)
	await photo("planche-tuyau")
	pl.points = 3
	pl.niveaux = [2, 1, 0, 1]
	principal.interface.atelier()
	await images(50)
	await photo("planche-atelier")
	get_tree().paused = false
	# Vue d'ensemble, pour contrôler le relief.
	principal.interface._ferme_popup(false)
	principal.interface.visible = false
	m.camera.set_process(false)
	m.camera.position = Vector3(170, 150, 90)
	m.camera.look_at(Vector3(285, 0, -160))
	m.get_children().filter(func(n: Node) -> bool: return n is WorldEnvironment)[0].environment.fog_enabled = false
	m.camera.far = 900
	await images(3)
	await photo("/tmp/plaine-haut")


func _filme(pts: PackedVector2Array, ferme: bool, v: float, avance: float, n: int) -> void:
	var c := monde().camera
	await _pilote(pts, ferme, v, avance, func() -> bool: return false, n, func(_k: int) -> void:
		c._sans_toucher = 5.0)


# --- Carrure et équipement ------------------------------------------------------

func _repartis(f: int, r: int, v: int) -> void:
	var c := monde().heros.carrure
	c.points = 0
	c.stats = [f, r, v]
	monde().heros.sculpte()


func carrure() -> void:
	var m := monde()
	var h := m.heros
	var c := h.carrure
	m.sans_arret = true
	m.en_jeu = true
	h.fige = false
	verifie(not c.ajoute(0), "pas de point au départ")
	m.gagne_xp(Puissance.seuil(18))
	verifie(m.niveau == 18 and c.points == 17, "un point par niveau, même en montant de plusieurs d'un coup")
	var base := [h.degats(18), c.protection(), c.allure()]
	await images(3)
	var corps := h.automate
	var taille := func(os: Node3D) -> float: return (os.get_child(0) as Node3D).global_basis.x.length() / h._modele.scale.x
	var bras: float = taille.call(corps._cotes[0].muscle_bras)
	var torse: float = taille.call(corps._os.torse)
	var cuisse: float = taille.call(corps._cotes[0].muscle_cuisse)
	for k in 15:
		c.ajoute(k % 3)
	h.sculpte()
	await images(90)
	verifie(h.degats(18) > base[0] and c.protection() > base[1] and c.allure() > base[2], "chaque point sert à quelque chose")
	verifie(taille.call(corps._cotes[0].muscle_bras) > bras + 0.1 and taille.call(corps._os.torse) > torse + 0.1 and taille.call(corps._cotes[0].muscle_cuisse) > cuisse + 0.1, "et chaque point se voit")
	for s: Array in [[25, 0, 0], [0, 25, 0], [0, 0, 25], [17, 16, 16]]:
		_repartis(s[0], s[1], s[2])
		await images(90)
		var p: Vector3 = corps._cotes[1].pied.global_position
		var pied: float = p.y - m.hauteur(p.x, p.z) - Automate.CHEVILLE * h._modele.scale.y
		verifie(absf(pied) < 0.06 and corps._cotes[1].bras.position.x > corps._gab.torse.x * 0.45, "corps %s : pieds au sol, épaules dehors" % [s])
	# Résistance et vitesse, en vrai.
	_repartis(0, 0, 0)
	h.vie = 100.0
	h.blesse(20.0)
	var perdu := 100.0 - h.vie
	_repartis(0, 25, 0)
	h.vie = 100.0
	h.blesse(20.0)
	verifie(100.0 - h.vie < perdu * 0.4, "torse énorme : %.1f points perdus au lieu de %.1f" % [100.0 - h.vie, perdu])
	# Les armes : jamais avant leur niveau, toujours utilisables après.
	for a in 5:
		verifie(Puissance.deblocage(a) == [1, 12, 23, 34, 47][a], "%s au niveau %d" % [Carrure.ARMES[a].court, Puissance.deblocage(a)])
	_repartis(25, 0, 0)
	m.niveau = 50
	h.change_niveau(50)
	verifie(h._arme_actuelle == Puissance.Arme.POINGS, "niveau 50 : les poings arrivent")
	var poings := h.degats(50, true) * h.rayon(50, true) * float(Carrure.ARMES[4].v)
	for a in 4:
		h.equipe(a)
		var arme: float = h.degats(50, true) * h.rayon(50, true) * float(Carrure.ARMES[a].v)
		verifie(arme > poings, "niveau 50 : %s fait plus de dégâts que les poings (x %.1f)" % [Carrure.ARMES[a].court, arme / poings])
	h.position = au_sol(0, -60)
	h.tourne_vers(Vector3.FORWARD)
	m.machine.position = Vector3(50, 0, -300)
	h.equipe(Puissance.Arme.CAMIONNETTE)
	await images(30)
	await coup(90)
	await images(90)
	verifie(m.sol.creuse_total > 100, "une arme aussi peut emporter le sol (%d points)" % m.sol.creuse_total)
	m.niveau = 34
	h.change_niveau(34)
	h.equipe(Puissance.Arme.MAILLET)
	h.change_niveau(40)
	verifie(h._arme_actuelle == Puissance.Arme.MAILLET, "monter de niveau garde l'arme choisie")
	h.change_niveau(47)
	verifie(h._arme_actuelle == Puissance.Arme.POINGS, "sauf si une nouvelle arrive")
	# Équipement.
	verifie(c.trouves.is_empty(), "aucun objet au départ")
	c.porte(Carrure.Objets.PALMES)
	verifie(c.pieds == -1, "impossible de porter un objet pas trouvé")
	m.trouve(Carrure.Objets.CASSEROLE)
	verifie(c.tete == Carrure.Objets.CASSEROLE and h._casque.mesh != null, "le premier casque trouvé est enfilé")
	m.trouve(Carrure.Objets.CONE)
	verifie(c.tete == Carrure.Objets.CASSEROLE, "le suivant attend dans la fiche")
	c.porte(Carrure.Objets.CONE)
	verifie(c.tete == Carrure.Objets.CONE, "on peut changer")
	c.porte(Carrure.Objets.CONE)
	h.habille()
	verifie(c.tete == -1 and h._casque.mesh == null, "et tout enlever")
	# La fiche s'ouvre, place un point et rend la main.
	principal.interface._menu.visible = false
	principal.interface._hud.visible = true
	principal.interface.fiche()
	await images(60)
	verifie(get_tree().paused and principal.interface._popup != null, "la fiche s'ouvre en pause")
	_repartis(24, 0, 0)
	c.points = 12
	var essai := Button.new()
	essai.toggle_mode = true
	add_child(essai)
	essai.button_pressed = true
	principal.interface._tient(essai, func() -> void: c.ajoute(1))
	await images(90)
	essai.button_pressed = false
	await images(20)
	var places: int = c.stats[1]
	await images(30)
	verifie(places > 3 and c.stats[1] == places, "rester appuyé place plusieurs points, relâcher arrête (%d)" % places)
	essai.queue_free()
	c.points = 5
	verifie(c.ajoute(0) and not c.ajoute(0) and c.stats[0] == Carrure.MAX and c.points == 4, "25 points au plus par muscle, sans en perdre")
	principal.interface._ferme_fiche()
	await images(60)
	verifie(not get_tree().paused and principal.interface._hud.visible, "et le jeu reprend")


func captures_carrure() -> void:
	RenderingServer.render_loop_enabled = false
	var m := monde()
	var h := m.heros
	principal.interface._lance(23)
	await images(90)
	m.en_jeu = true
	await place(0, 4, Vector3(0, 0, -1), 23)
	await images(120)
	await photo("cartes")
	m.niveau = 50
	h.change_niveau(50)
	for o in 6:
		h.carrure.trouve(o)
	var n := 0
	for s: Array in [[25, 12, 12, 4, -1, -1], [12, 25, 12, 1, 0, 5], [12, 12, 25, 2, 1, 3], [17, 16, 16, 3, 2, 4]]:
		_repartis(s[0], s[1], s[2])
		h.equipe(s[3])
		h.carrure.tete = s[4]
		h.carrure.pieds = s[5]
		h.habille()
		await images(100)
		principal.interface.fiche()
		await images(60)
		await photo("fiche-" + ["bras", "torse", "cuisses", "melange"][n])
		principal.interface._ferme_fiche()
		await images(60)
		n += 1
	_repartis(25, 0, 0)
	h.equipe(Puissance.Arme.ENCLUME)
	await place(2, -176, Vector3(1, 0, 0.9), 50)
	h.equipe(Puissance.Arme.ENCLUME)
	await images(60)
	await coup(60)
	await images(24)
	await photo("carnage")


# --- Armée géante ---------------------------------------------------------------

func armee() -> void:
	principal.interface._lance(-2)
	await images(60)
	var m := monde()
	var h := m.heros
	var a := m.armee
	m.sans_arret = true
	verifie(a != null and a.total == Armee.REGIMENTS[1] * 120, "%d employés en rang" % a.total)
	var compte := 0
	for r in a.regiments:
		for v in r.vivants:
			compte += v
	verifie(compte == a.restants, "le compteur dit vrai")
	# Un coup de poing ordinaire n'atteint que ceux qu'il touche.
	var avant := a.restants
	m.frappe_zone(Vector3(a.regiments[0].pos.x, m.hauteur(a.regiments[0].pos.x, a.regiments[0].pos.y) + 1.0, a.regiments[0].pos.y), 3.0, 60.0, Vector3.FORWARD * 30.0)
	verifie(avant - a.restants > 8 and avant - a.restants < 25, "un rayon de 3 m en envoie %d" % (avant - a.restants))
	# Le sol de la plaine s'arrache aussi, et se remonte à pied.
	h.position = Vector3(180, m.hauteur(180, -110) + 0.2, -110)
	h.tourne_vers(Vector3.FORWARD)
	await images(20)
	await coup(70)
	await images(100)
	var fond := 0.0
	for k in 60:
		fond = maxf(fond, m.plaine.trou(180, -115.0 - k))
	verifie(fond > 2.5, "coup chargé dans la plaine : trou de %.1f m" % fond)
	verifie(Plaine._h0 != m.plaine.relief(), "le relief d'origine reste intact pour la partie suivante")
	# Un robot simple : il va vers le régiment le plus proche et tape, avec un coup chargé de temps en temps.
	var i := 0
	var pire := 0.0
	var lents := 0
	var horloge := Time.get_ticks_usec()
	while not a.finie and i < 60 * 150:
		i += 1
		var mieux := 1e9
		var but := Vector2.ZERO
		for r in a.regiments:
			var d := r.pos.distance_to(Vector2(h.position.x, h.position.z))
			if r.n > 0 and r.etat != Armee.Etat.FUITE and d < mieux:
				mieux = d
				but = r.pos
		var u := (but - Vector2(h.position.x, h.position.z)).normalized()
		m.camera.lacet = 0.0
		h.entree = u if mieux < 1e8 else Vector2.ZERO
		h.turbo = true
		h.bouton_frappe = i % 200 < 70 or i % 26 < 5
		if i % 240 == 0:
			for p in 4:
				if h.lance_pouvoir(p):
					break
		await get_tree().physics_frame
		var ms := (Time.get_ticks_usec() - horloge) / 1000.0
		horloge = Time.get_ticks_usec()
		pire = maxf(pire, ms)
		if ms > 16.0:
			lents += 1
	h.entree = Vector2.ZERO
	h.bouton_frappe = false
	print("armée : %.0f s, %d restants, plus beau coup %d, pire image %.0f ms, %d lentes sur %d" % [a.temps, a.restants, a.meilleur_coup, pire, lents, i])
	verifie(a.finie and a.restants == 0, "l'armée est balayée")
	verifie(a.meilleur_coup >= 80, "un coup en balaie plus de 80 (%d)" % a.meilleur_coup)
	verifie(h.position.y > m.hauteur(h.position.x, h.position.z) - 1.0, "il est toujours sur le sol")
	await images(260)
	verifie(principal.interface._popup != null, "l'écran de fin s'affiche")


func captures_armee() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(-2)
	await images(70)
	var m := monde()
	var h := m.heros
	await photo("armee-annonce")
	await images(330)
	h.carrure.points = 0
	h.carrure.stats = [5, 2, 2]
	h.sculpte()
	h.equipe(Puissance.Arme.ENCLUME)
	h.tourne_vers(Vector3.FORWARD)
	m.camera.lacet = 0.12
	m.camera.tangage = -0.22
	await images(120)
	await photo("armee")
	h.tourne_vers(Vector3.FORWARD)
	await coup(70)
	await images(34)
	await photo("armee-coup")
	await images(26)
	await photo("armee-balayee")
	principal.interface.visible = false
	m.camera.set_process(false)
	m.camera.position = h.position + Vector3(-50, 60, 45)
	m.camera.look_at(h.position + Vector3(0, 0, -40))
	await images(3)
	await photo("/tmp/armee-haut")


## Le moment de la table, dans l'extrait à comparer puis dans l'histoire. De chaque façon, lu puis passé : tout doit revenir en place.
func images_dialogue() -> void:
	var ui: Interface = principal.interface
	verifie(ui._menu.get_children().any(func(n: Node) -> bool: return n is Button), "le bouton pour comparer est au menu")
	var lignes := Repliques.scene("extrait_table")
	verifie(lignes.size() == 7 and lignes[3].image == "table" and lignes[4].image == "table", "l'extrait entoure le moment de la table")
	for r: Dictionary in Repliques.SCENES.histoire_reveil:
		if r.has("image"):
			verifie(r.image in Illustration.NOMS and ("film_" + String(r.image)) in (FilmsDialogue as Script).get_script_method_list().map(func(x: Dictionary) -> String: return x.name), "« %s » existe en film et en dessin" % r.image)
	verifie("|".join(FilmsDialogue.decoupe("Toi réparer moi. Toi gentille. [b]Moi[/b] dire merci à la table aussi.")) == "Toi réparer moi. Toi gentille.|Moi dire merci à la table aussi.", "une réplique se coupe en sous-titres")
	for facon: int in [0, 1, 0]:
		var passe: bool = facon == 0 and ui.monde is Debut  # Le deuxième film est passé d'un coup.
		ui._montre_extrait(facon)
		await images(60)
		var d := _scene_ouverte()
		var m := monde() as Debut
		verifie(m != null and d != null and not ui._hud.visible, "l'extrait s'ouvre")
		if d == null:
			return
		verifie((d._image != null) == (facon == 1), "avec son image seulement en dessin")
		var film := false
		var coup := false
		var lues := 0
		for k in 6000:
			if not is_instance_valid(d) or d._fin:
				break
			await images(1)
			if not is_instance_valid(d):
				break
			if d._film:
				if not film:
					film = true
					await images(20)
					verifie(not d.visible and d._film.camera.current, "le dialogue s'efface devant le film")
				if passe:
					await _passe_film()
				elif is_instance_valid(d) and d._film:
					d._film.avance()
				continue
			if d._illustre:
				if not coup and d._image.frappee:
					_pese_image(d._image)
				coup = coup or d._image.frappee
			if k % 25 == 0:
				d.avance()
				lues += 1
		verifie(film == (facon == 0), "le film se joue" if facon == 0 else "pas de film en dessin")
		if facon == 1:
			verifie(coup, "le dessin a ses deux temps, et la table casse")
		await images(60)
		verifie(m.camera.current and m.heros.is_physics_processing() and not m.heros.automate.geste.is_valid() and m.heros.position.distance_to(m.au_sol(Debut.DEPART)) < 0.6, "Ibrek est revenu à sa place")
		verifie(ui._popup != null and not m.sauvable(), "on peut regarder l'autre, et rien n'est sauvegardé")
	Debut.extrait = ""
	ui._ferme_popup()
	ui.recommencer.emit()
	await images(30)
	# Et ailleurs qu'à l'atelier, le dessin prend le relais.
	Jeu.reglages.moments = 0
	var x := ui.dialogue("extrait_table")
	await images(10)
	verifie(x._image != null, "sans son décor, le film laisse la place au dessin")
	x.termine()
	await images(60)


## Refait les planches des illustrations. Relancer « --import » ensuite.
func fabrique_images() -> void:
	RenderingServer.render_loop_enabled = true
	var p := Planches.new()
	add_child(p)
	for nom: String in Illustration.NOMS:
		await p.fabrique(nom)


## Ce qu'une illustration demande au téléphone : que des rectangles, et des planches qui tiennent en mémoire.
func _pese_image(i: Illustration) -> void:
	var planches := {}
	var legers := true
	for c in i._croquis:
		for t: Texture2D in c._planches:
			planches[t] = true
		legers = legers and c.texture != null and c.get_child_count() == 0
	var octets := 0
	for t: Texture2D in planches:
		octets += t.get_width() * t.get_height() * 4
	verifie(legers and octets < 80_000_000 and i._croquis.size() < 80, "le dessin tient en %d rectangles et %d Mo" % [i._croquis.size(), octets / 1_000_000])


func captures_images() -> void:
	var args := OS.get_cmdline_user_args()
	var pas := int(args[2]) if args.size() > 2 else 12
	RenderingServer.render_loop_enabled = pas == 0
	Jeu.reglages.son = pas == 0
	var ui: Interface = principal.interface
	if args[1] == "menu":
		await images(80)
		await photo("/tmp/film/menu")
		ui.compare_images()
		await images(40)
		await photo("/tmp/film/popup")
		ui._ferme_popup()
		ui._reglages()
		await images(40)
		await photo("/tmp/film/reglages")
		return
	ui._montre_extrait(0 if args[1] == "film" else 1)
	await images(40)
	var d := _scene_ouverte()
	while not d._film and not d._illustre:
		await images(3)
		d.avance()
	var n := 0
	var ecrit := 0
	while is_instance_valid(d) and (d._film or d._illustre):
		if pas > 0 and n % pas == 0:
			await photo("/tmp/film/%s-%03d" % [args[1], n / pas])
		await images(1)
		n += 1
		if d._film:
			ecrit = ecrit + 1 if d._film._invite >= 0.0 else 0
			if ecrit > 50:
				d._film.avance()
				ecrit = 0
		elif d._illustre:
			ecrit = ecrit + 1 if d._lettres >= d._brut.length() and d._coup < 0.0 else 0
			if ecrit > 130:
				d.avance()
				ecrit = 0


func _repliques(l: Array) -> Array:
	var r := []
	for x: Dictionary in l:
		if x.has("choix"):
			for c: Array in x.choix:
				r.append_array(_repliques(c[1]))
		else:
			r.append(x)
	return r


func _scene_ouverte() -> SceneDialogue:
	for c in principal.interface.get_children():
		if c is SceneDialogue and not c.is_queued_for_deletion():
			return c
	return null


func dialogue() -> void:
	for nom: String in Repliques.SCENES:
		for r: Dictionary in _repliques(Repliques.SCENES[nom]):
			if not Mines.MINES.has(r.mine) or not Mines.MINES.has(r.get("face", "repos")) or not SceneDialogue.COULEURS.has(r.qui) \
					or (r.has("gros") and not Mines.DECORS.has(r.gros)) or (r.has("son") and not Jeu._sons.has(r.son)):
				verifie(false, "réplique valable : %s" % r.t)
	for m: String in Mines.MINES:
		for k: String in Mines.MINES[m]:
			if not Mines.REPOS.has(k):
				verifie(false, "la mine %s règle quelque chose de connu : %s" % [m, k])
	verifie(true, "%d grimaces relues" % Mines.MINES.size())
	var trop := ""  # Chaque réplique de chaque scène tient dans sa boîte.
	for nom: String in Repliques.SCENES:
		for r: Dictionary in _repliques(Repliques.SCENES[nom]):
			var x := RichTextLabel.new()
			x.bbcode_enabled = true
			for f: String in ["normal_font_size", "bold_font_size"]:
				x.add_theme_font_size_override(f, 33)
			x.theme = principal.interface._hud.theme
			x.add_theme_font_override("bold_font", principal.interface._titre_police)
			x.size = Vector2(1070, 110)  # Sur un écran 16/9, le plus étroit.
			x.text = r.t
			principal.add_child(x)
			if x.get_line_count() > (1 if r.has("gros") else 2):
				trop += "\n%d lignes, %s : %s" % [x.get_line_count(), nom, r.t]
			x.free()
	verifie(trop == "", "toutes les répliques tiennent dans leur boîte%s" % trop)
	var h := monde().heros
	# La première partie s'ouvre sur la scène, et chaque choix mène au bout.
	Jeu.scenes_vues.clear()
	principal.interface._lance(1)
	await images(60)
	verifie(_film() == null and _scene_ouverte() != null, "la première partie s'ouvre sur les présentations")
	for choix in 3:
		var d := _scene_ouverte()
		verifie(d != null and h.fige and not principal.interface._hud.visible, "choix %d : la scène s'ouvre, héros figé" % (choix + 1))
		if d == null:
			return
		var deborde := ""
		var vues := 0
		var tours := 0
		while is_instance_valid(d) and not d._fin and tours < 200:
			tours += 1
			await images(12)
			if not is_instance_valid(d):
				break
			if d._choix:
				await images(30)
				d._choix.get_child(choix).pressed.emit()
				vues += 1
				continue
			if d._texte.get_content_height() > d._texte.size.y:
				deborde = d._brut
			if d._lettres < d._brut.length():
				d.avance()
				await images(3)
				if d._texte.visible_characters != d._brut.length():
					verifie(false, "un appui affiche tout : %s" % d._brut)
			vues += 1
			d.avance()
		await images(60)
		verifie(vues > 20 and _scene_ouverte() == null, "choix %d : %d répliques jusqu'à la fin" % [choix + 1, vues])
		verifie(deborde == "", "tout le texte tient dans la boîte (%s)" % deborde)
		verifie(not h.fige and principal.interface._hud.visible, "les commandes reviennent")
		if choix < 2:
			principal.interface.dialogue("arrivee")
			await images(20)
	verifie(Jeu.scenes_vues.has("arrivee"), "la scène ne se relancera pas toute seule")
	principal.interface.dialogue("arrivee")
	await images(30)
	_scene_ouverte()._passer.pressed.emit()
	await images(60)
	verifie(_scene_ouverte() == null and not h.fige, "Passer ferme la scène")


func captures_dialogue() -> void:
	# Sans rendu entre deux photos : bien plus rapide sans carte graphique (à lancer avec --fixed-fps).
	RenderingServer.render_loop_enabled = false
	Jeu.scenes_vues["arrivee"] = true  # Sans la cinématique.
	principal.interface._lance(1)
	await images(60)
	principal.interface.dialogue("arrivee")
	var d := _scene_ouverte()
	var garde := {0: "dialogue", 1: "dialogue-pense", 2: "dialogue-surpris", 9: "dialogue-crac", 14: "dialogue-ibrek", 17: "dialogue-odile", 19: "dialogue-hurle", 20: "dialogue-pleure", 21: "dialogue-plinthe", 24: "dialogue-gris", 26: "dialogue-choix", 29: "dialogue-fond"}
	var tout := OS.get_cmdline_user_args().size() > 1  # Avec un dossier en plus : toutes les répliques, pour relire.
	var k := 0
	while is_instance_valid(d) and not d._fin:
		await images(14 if d._brut == "C'est fait !" or d._brut == "Quelle oreillette ?" else 95)
		if tout:
			await photo("%s/%02d" % [OS.get_cmdline_user_args()[1], k])
		elif garde.has(k):
			await photo(garde[k])
		if d._choix:
			d._choix.get_child(0).pressed.emit()
		else:
			d.avance()
			if d._lettres >= d._brut.length() and d._texte.visible_characters < d._brut.length():
				await images(12)
				d.avance()
		await images(12)
		k += 1
	RenderingServer.render_loop_enabled = true


func film_dialogue() -> void:
	Jeu.reglages.merge({"son": true, "ombres": false}, true)
	monde().regle_ombres()
	principal.interface._menu.visible = false
	principal.interface._lance(1)
	await images(30)
	principal.interface.dialogue("arrivee")
	var d := _scene_ouverte()
	while is_instance_valid(d) and not d._fin:
		if d._choix:
			await get_tree().create_timer(1.2).timeout
			d._choix.get_child(0).pressed.emit()
		elif d._lettres >= d._brut.length():
			await get_tree().create_timer(0.75).timeout
			d.avance()
		await get_tree().process_frame
	await get_tree().create_timer(0.6).timeout


# --- Le héros mécanique ---------------------------------------------------------

func automate() -> void:
	var m := monde()
	var h := m.heros
	var a := h.automate
	principal.interface._lance(30)
	await images(60)
	m.en_jeu = true
	m.sans_arret = true
	principal.interface.set_process(false)
	await place(2, 30, Vector3(0, 0, -1), 30)
	verifie(h._prise.get_parent() == a._cotes[1].main and h._casque.get_parent() == a._os.tete, "l'arme et le casque suivent les os")
	verifie(a._cotes[0].size() == 18 and a._cotes[1].size() == 18 and a._os.size() == 11, "%d pièces mobiles" % (a._os.size() + a._cotes[0].size() * 2))
	var bas := 9.0
	for k in 2:
		var p: Vector3 = a._cotes[k].pied.global_position
		bas = minf(bas, absf(p.y - m.hauteur(p.x, p.z) - Automate.CHEVILLE * h._modele.scale.y))
	verifie(bas < 0.06, "les semelles touchent le sol (à %.3f m)" % bas)
	var ailes := [9.0, -9.0]
	# Un pied posé ne glisse pas.
	h.entree = Vector2(0, -0.6)
	m.camera.lacet = 0.0
	await images(60)
	var glisse := 0.0
	var poses := 0
	var avant := [Vector3.ZERO, Vector3.ZERO]
	for i in 90:
		var tot := h.position
		await get_tree().process_frame
		var ecart: float = a._cotes[0].cuisse.position.y - a._cotes[1].cuisse.position.y
		ailes = [minf(ailes[0], ecart), maxf(ailes[1], ecart)]
		for k in 2:
			var p: Vector3 = a._cotes[k].orteils.global_position - h._decalage
			var au_sol: bool = fposmod(a._phase + 0.5 * k, 1.0) < 0.2 and fposmod(a._phase + 0.5 * k, 1.0) > 0.08
			if au_sol and avant[k] != Vector3.ZERO and h.position != tot:
				glisse += Vector2(p.x - avant[k].x, p.z - avant[k].z).length()
				poses += 1
			avant[k] = p if au_sol else Vector3.ZERO
	glisse /= maxi(poses, 1)
	verifie(poses > 8 and glisse < 0.05, "un pied posé reste en place (%.3f m par image, le héros avance de %.3f)" % [glisse, h.velocity.length() / 60.0])
	verifie(ailes[0] < -0.04 and ailes[1] > 0.04, "les hanches montent et descendent chacune leur tour (%.0f à %.0f mm)" % [ailes[0] * 1000, ailes[1] * 1000])
	h.entree = Vector2.ZERO
	# Les os gardent leur longueur et rien n'explose, quoi qu'il fasse.
	var pire := 0.0
	var fous := 0
	for geste in ["poing", "masse", "saut", "roulade", "rot", "toupie", "planche"]:
		await place(2, 30, Vector3(0, 0, -1), 30)
		h.equipe(Puissance.Arme.POINGS if geste == "poing" else Puissance.Arme.MASSE)
		h.pouvoirs.remplis(0)
		h.pouvoirs.remplis(2)
		match geste:
			"saut": h.veut_sauter = true
			"roulade": h.roule()
			"rot": h.lance_pouvoir(0)
			"toupie": h.lance_pouvoir(2)
			"planche": h.monte_descend()
			_: await coup()
		for i in 70:
			await get_tree().process_frame
			for k in 2:
				var c: Dictionary = a._cotes[k]
				var l: float = c.bras.position.distance_to(c.avbras.position)
				pire = maxf(pire, absf(l / (Automate.BRAS * a._gab.long) - 1.0))
				l = c.cuisse.position.distance_to(c.tibia.position)
				pire = maxf(pire, absf(l / (Automate.CUISSE * a._gab.jambe) - 1.0))
				for n: Node3D in c.values():
					if not n.transform.is_finite() or n.position.length() > 4.0:
						fous += 1
	verifie(pire < 0.01 and fous == 0, "bras et cuisses gardent leur longueur (écart %.4f, %d pièces folles)" % [pire, fous])
	if h.planche.active:
		h.monte_descend()
	# L'attaque piquée : un tour en l'air, les bras levés, puis le poing dans le sol, et il se relève.
	for arme_: int in [Puissance.Arme.POINGS, Puissance.Arme.MASSE]:
		await place(2, 30, Vector3(0, 0, -1), 30)
		h.equipe(arme_)
		await images(30)
		var debout: float = a._os.torse.position.y
		h.veut_sauter = true
		await images(20)
		await coup()
		var renverse := false
		var leve := false
		for i in 90:
			await images(1)
			renverse = renverse or h._modele.global_basis.y.y < -0.5 * h._modele.scale.y
			leve = leve or a._cotes[1].main.position.y > a._os.torse.position.y + 0.8
			if h._plante >= 0.0:
				break
		await images(12)
		var tasse: float = a._os.torse.position.y
		var droit := absf(h._modele.rotation.x) < 0.2
		await images(80)
		verifie(renverse and leve and droit and tasse < debout - 0.15 and a._os.torse.position.y > debout - 0.08, "attaque piquée, %s : il tourne, frappe, se ramasse (%.2f m) et se relève" % [Carrure.ARMES[arme_].court, debout - tasse])


## Planches de mouvement : chaque ligne montre un geste image par image.
## Usage : -- captures-automate [geste,geste…] [face|dos] [film]
func captures_automate() -> void:
	var m := monde()
	var h := m.heros
	var args := OS.get_cmdline_user_args()
	var vue := Vector3(0.9, 0.2, -3.6) if "face" in args else (Vector3(-0.9, 0.9, 3.8) if "dos" in args else Vector3(3.6, 0.5, -2.4))
	var voulus := args[1].split(",") if args.size() > 1 else PackedStringArray()
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(30)
	await images(60)
	m.en_jeu = true
	m.sans_arret = true
	principal.interface.visible = false
	principal.interface.set_process(false)  # Sinon le clavier remet le manche à zéro.
	m.camera.set_process(false)
	var arme := func(a: int) -> void: h.equipe(a)
	var frappe_ := func(oui: bool) -> void: h.bouton_frappe = oui
	# nom : [préparation, images avant, images entre deux vues, geste lancé juste avant]
	var gestes := {
		"repos": [func() -> void: arme.call(4), 200, 12, func() -> void: pass],
		"panne": [func() -> void: arme.call(4), 390, 34, func() -> void: pass],
		"marche": [func() -> void: h.entree = Vector2(0, -0.25), 60, 5, func() -> void: pass],
		"course": [func() -> void: arme.call(4); h.entree = Vector2(0, -1), 40, 3, func() -> void: pass],
		"course-arme": [func() -> void: arme.call(1); h.entree = Vector2(0, -1), 40, 3, func() -> void: pass],
		"poing": [func() -> void: arme.call(4), 60, 3, func() -> void: frappe_.call(true); await images(3); frappe_.call(false)],
		"masse": [func() -> void: arme.call(1), 60, 3, func() -> void: frappe_.call(true); await images(3); frappe_.call(false)],
		"charge": [func() -> void: arme.call(4), 60, 7, func() -> void: frappe_.call(true); get_tree().create_timer(1.0).timeout.connect(func() -> void: frappe_.call(false))],
		"charge-masse": [func() -> void: arme.call(1), 60, 7, func() -> void: frappe_.call(true); get_tree().create_timer(1.0).timeout.connect(func() -> void: frappe_.call(false))],
		"sprint": [func() -> void: arme.call(4); h.entree = Vector2(0, -1); h.turbo = true, 60, 3, func() -> void: pass],
		"saut": [func() -> void: arme.call(4), 60, 6, func() -> void: h.veut_sauter = true],
		"roulade": [func() -> void: arme.call(4), 60, 3, func() -> void: h.roule()],
		"pique": [func() -> void: arme.call(4), 60, 5, func() -> void: h.veut_sauter = true; await images(20); frappe_.call(true); await images(2); frappe_.call(false)],
		"pique-masse": [func() -> void: arme.call(1), 60, 5, func() -> void: h.veut_sauter = true; await images(20); frappe_.call(true); await images(2); frappe_.call(false)],
		"meteorite": [func() -> void: m.niveau = 60; h.change_niveau(60); h.position.y += 130.0; h._ecrase = true, 1, 9, func() -> void: pass],
		"meteorite-fin": [func() -> void: arme.call(4), 60, 9, func() -> void: h._se_plante(1.3); h._etourdi = 0.9],
		"plante": [func() -> void: arme.call(4), 60, 5, func() -> void: h._se_plante(0.75); h._tassement = 0.35],  # Sans la poussière.
		"plante-masse": [func() -> void: arme.call(1), 60, 5, func() -> void: h._se_plante(0.75); h._tassement = 0.35],
		"rot": [func() -> void: h.pouvoirs.remplis(0); h.pouvoirs.remplis(2), 60, 6, func() -> void: h.lance_pouvoir(0)],
		"toupie": [func() -> void: h.pouvoirs.remplis(0); h.pouvoirs.remplis(2), 60, 6, func() -> void: h.lance_pouvoir(2)],
	}
	for nom: String in gestes:
		if voulus.size() and voulus[0] != "tout" and not nom in voulus:
			continue
		var g: Array = gestes[nom]
		h.entree = Vector2.ZERO
		await place(-1, 45, Vector3(0, 0, -1), 30)
		m.camera.lacet = 0.0
		g[0].call()
		await images(g[1])
		await g[3].call()
		if "film" in args:  # Une image sur deux, pour un film à 30 images par seconde.
			for i in 66:
				var haut := h.position + Vector3.UP * 1.25
				m.camera.position = haut + vue * 1.1
				m.camera.look_at(haut)
				RenderingServer.render_loop_enabled = true
				await get_tree().process_frame
				await RenderingServer.frame_post_draw
				var im := get_viewport().get_texture().get_image()
				RenderingServer.render_loop_enabled = false
				im.save_jpg("/tmp/film/%s%s-%03d.jpg" % [nom, "-face" if "face" in args else ("-dos" if "dos" in args else ""), i], 0.92)
				await images(1)
			continue
		var planche_ := Image.create(10 * 250, 330, false, Image.FORMAT_RGB8)
		for i in 10:
			var haut := h.position + Vector3.UP * 1.15
			m.camera.position = haut + vue
			m.camera.look_at(haut)
			RenderingServer.render_loop_enabled = true
			await get_tree().process_frame
			await RenderingServer.frame_post_draw
			var im := get_viewport().get_texture().get_image()
			RenderingServer.render_loop_enabled = false
			im.convert(Image.FORMAT_RGB8)
			var l := im.get_height() * 0.8
			im = im.get_region(Rect2i(int((im.get_width() - l * 0.76) / 2), int(im.get_height() * 0.1), int(l * 0.76), int(l)))
			im.resize(250, 330)
			planche_.blit_rect(im, Rect2i(0, 0, 250, 330), Vector2i(250 * i, 0))
			await images(maxi(g[2] - 1, 1))
		planche_.save_png("/tmp/vues/%s%s.png" % [nom, "-face" if "face" in args else ("-dos" if "dos" in args else "")])
		print("planche ", nom)
	h.entree = Vector2.ZERO


func figurines() -> void:
	var m := monde()
	var h := m.heros
	principal.interface._lance(1)
	await images(60)
	m._renfort = 999.0
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	verifie(m.habitants.size() == 7 + Contrees.HABITANTS.size(), "trois mamies au village, deux marchandes, deux qui attendent un colis, et celles de la plaine")
	var mamie := m.habitants[0]
	await place(mamie.position.x - 5.0, mamie.position.z, Vector3.RIGHT, 5)
	await images(30)
	verifie(mamie._vu, "la mamie salue le héros")
	m.frappe_zone(mamie.position + Vector3.UP, 1.5, 50.0, Vector3(20, 5, 0))
	var penche := 0.0
	for i in 40:
		await images(1)
		penche = maxf(penche, absf(mamie._modele.rotation.x))
	verifie(mamie.touches == 1 and penche > 0.2, "un coup la fait balancer (%.2f rad)" % penche)
	await images(200)
	verifie(absf(mamie._modele.rotation.x) < 0.02, "puis elle revient d'aplomb")
	await place(0, -108, Vector3(0, 0, -1), 23)
	h.vie = 100.0
	for t: int in [Ennemi.Type.FUSIL, Ennemi.Type.ROQUETTE, Ennemi.Type.MITRAILLEUR]:
		m.ajoute_ennemi(au_sol(3, -132), t)
		var e: Ennemi = m.ennemis[-1]
		var saut := 0.0
		for i in 90:
			h.vie = 100.0
			await images(1)
			saut = maxf(saut, e._modele.position.y)
		verifie(e._figurine and e._jambes.is_empty() and saut > 0.15, "%s avance en sautillant (%.2f m)" % [Ennemi.Type.keys()[t], saut])
		e.encaisse(9999.0, Vector3(2, 2, -4))
		var couche := false
		for i in 200:
			await images(1)
			if not is_instance_valid(e):
				break
			couche = couche or (e._couche and absf(absf(wrapf(e._modele.rotation.x, -PI, PI)) - PI / 2) < 0.05)
		verifie(couche, "touché, il finit couché d'un bloc")
	m.ajoute_ennemi(au_sol(3, -132), Ennemi.Type.FUSIL)
	Jeu.reglages.figurines = false
	m.regle_figurines()
	await images(3)
	verifie(not m.ennemis[-1]._figurine and m.ennemis[-1]._jambes.size() == 2 and m.habitants.is_empty(), "le réglage rend les anciens personnages")
	Jeu.reglages.figurines = true
	m.regle_figurines()
	await images(3)
	verifie(m.ennemis[-1]._figurine and m.habitants.size() == 7 + Contrees.HABITANTS.size(), "et remet les figurines")
	for loin: bool in [false, true]:
		var n := Armee.maillage(true, loin).surface_get_array_len(0) / 3
		verifie(n <= (95 if loin else 155), "un soldat de l'armée tient en %d triangles%s" % [n, " de loin" if loin else ""])


func captures_figurines() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	m._renfort = 999.0
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for o: Objet in m.objets.duplicate():  # La rue vide, pour qu'on ne voie qu'eux.
		if absf(o.position.x) < 6.0 and o.position.z < -84.0 and o.position.z > -125.0:
			m.objets.erase(o)
			o.queue_free()
	principal.interface.visible = false
	var oeil := Camera3D.new()
	oeil.fov = 38.0
	m.add_child(oeil)
	oeil.make_current()
	await place(0, -96, Vector3.FORWARD, 5)
	h.fige = true
	h.position = au_sol(0, -80)
	for k in 4:
		m.ajoute_ennemi(au_sol(-3.6 + 2.3 * k, -100), [0, 1, 3, 0][k])
		m.ennemis[-1].set_physics_process(false)
		m.ennemis[-1]._modele.rotation.y = PI + 0.25 - 0.12 * k
	oeil.position = au_sol(0.2, -92.5) + Vector3.UP * 2.0
	oeil.look_at(au_sol(0, -100) + Vector3.UP)
	for figu: bool in [false, true]:
		Jeu.reglages.figurines = figu
		m.regle_figurines()
		await images(5)
		await photo("personnages-apres" if figu else "personnages-avant")
	# En pleine marche, penchées.
	for k in 4:
		Figurine.pose(m.ennemis[k]._modele, 0.7 + k * 1.3, 1.0, m.ennemis[k]._culbuto)
	await photo("figurines-marche")
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	var x := m.habitants[1]
	h.position = au_sol(x.position.x + 2.7, x.position.z + 0.9)
	h.fige = false
	h.tourne_vers(Vector3(-1, 0, -0.3))
	oeil.position = x.position + Vector3(2.4, 2.1, 6.0)
	oeil.look_at(x.position + Vector3(1.0, 1.4, 0))
	await images(24)
	await photo("mamie")


## Quelques secondes de marche et une bonne claque, image par image, dans le dossier donné en plus.
func film_figurines() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(1)
	await images(60)
	var m := monde()
	var h := m.heros
	m._renfort = 999.0
	for e: Ennemi in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for o: Objet in m.objets.duplicate():  # La rue vide, pour qu'on ne voie qu'eux.
		if absf(o.position.x) < 6.0 and o.position.z < -84.0 and o.position.z > -125.0:
			m.objets.erase(o)
			o.queue_free()
	principal.interface.visible = false
	await place(0, -96, Vector3.FORWARD, 14)
	h.carrure.points = 0
	for k in 5:
		m.ajoute_ennemi(au_sol(-3.6 + 1.8 * k, -121 - (k % 2) * 2.0), [0, 1, 0, 3, 0][k])
		m.ennemis[-1]._grosse = 99.0
	m.bulles = 2  # Une seule bulle à la fois.
	var oeil := Camera3D.new()
	oeil.fov = 42.0
	m.add_child(oeil)
	oeil.make_current()
	oeil.position = au_sol(1.6, -103.5) + Vector3.UP * 1.8
	oeil.look_at(au_sol(-0.2, -113) + Vector3.UP * 1.4)
	for i in 130:
		h.vie = 100.0
		if i == 85:
			h.tourne_vers(Vector3.FORWARD)
			m.frappe_zone(au_sol(0, -112) + Vector3.UP, 7.0, 9999.0, Vector3(1, 3, -7))
		await images(2)
		RenderingServer.render_loop_enabled = true
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_jpg("%s/%03d.jpg" % [OS.get_cmdline_user_args()[1], i], 0.9)
		RenderingServer.render_loop_enabled = false


func equipement() -> void:
	principal.interface._lance(8)
	await images(30)
	var h := monde().heros
	var c := h.carrure
	for o in 6:
		c.trouve(o)
		c.tete = o if Carrure.est_casque(o) else -1
		c.pieds = -1 if Carrure.est_casque(o) else o
		h.habille()
		var nom: String = Carrure.OBJETS[o].court
		if Carrure.est_casque(o):
			var b := h._casque.mesh.get_aabb()
			verifie(b.position.y > 0.38 and b.position.y < 0.5 and b.end.y > 0.6 and h._chausses.all(func(n: MeshInstance3D) -> bool: return n.mesh == null), "%s : posé au-dessus des yeux, pieds nus" % nom)
		else:
			var b := h._chausses[0].mesh.get_aabb()
			var d := h._chausses[2].mesh.get_aabb()
			verifie(absf(b.position.y + 0.096) < 0.005 and absf(d.position.y + 0.034) < 0.05 and d.position.z < -0.2, "%s : semelle au sol, bout devant" % nom)
			verifie(h._casque.mesh == null, "%s : tête nue" % nom)
	await images(40)
	var taille := func() -> float: return h._chausses[0].global_basis.x.length() / h._modele.scale.x
	var avant: float = taille.call()
	_repartis(0, 0, 25)
	await images(90)
	verifie(taille.call() > avant * 1.2, "les chaussures grandissent avec les cuisses (x %.1f)" % (taille.call() / avant))
	principal.interface.set_process(false)  # Sinon le clavier remet le manche à zéro.
	monde().en_jeu = true
	h.fige = false
	h.entree = Vector2(0, -1)
	var pli := 0.0
	for i in 40:
		await images(1)
		pli = maxf(pli, h._chausses[2].global_basis.z.normalized().angle_to(h._chausses[0].global_basis.z.normalized()))
	verifie(pli > 0.15, "et plient avec les orteils en courant (%.2f)" % pli)


# --- L'écran d'équipement ----------------------------------------------------------

func garde_robe() -> void:
	principal.interface._lance(12)
	await images(90)
	var m := monde()
	var h := m.heros
	var c := h.carrure
	var ui: Interface = principal.interface
	var g := ui.garde_robe
	m.sans_arret = true
	m.en_jeu = true
	h.fige = false
	c.points = 0
	var tient := func() -> bool: return get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect())
	m.trouve(Carrure.Objets.CASSEROLE)
	m.trouve(Carrure.Objets.CONE)
	verifie(c.tete == Carrure.Objets.CASSEROLE and c.neufs == [Carrure.Objets.CONE] and g.neufs(GardeRobe.F.CASQUES), "la casserole est sur sa tête, le cône attend avec un point rouge")
	await _doigt(g._boite().get_center(), true)
	await images(60)
	verifie(get_tree().paused and g.famille == GardeRobe.F.CASQUES and g.choix == Carrure.Objets.CONE, "toucher le nom de l'arme ouvre l'équipement, sur la nouveauté")
	verifie(tient.call(), "la fenêtre tient dans l'écran")
	verifie(c.tete == Carrure.Objets.CASSEROLE and h._casque.mesh == Carrure.maillage_objet(Carrure.Objets.CONE) and c.neufs.is_empty(), "il essaie le cône, sans le porter")
	var mots := g.change(GardeRobe.F.CASQUES, Carrure.Objets.CONE)
	verifie(mots.size() == 2 and mots[0].nom == "Encaisse" and not mots[0].mieux and mots[1].nom == "Coup chargé" and mots[1].mieux, "le cône : encaisse moins, charge plus vite %s" % [mots])
	g._retour()
	await images(30)
	verifie(h._casque.mesh == Carrure.maillage_objet(Carrure.Objets.CASSEROLE), "partir sans enfiler lui rend sa casserole")
	verifie(tient.call(), "la fiche tient dans l'écran")
	g.montre(GardeRobe.F.CASQUES)
	await images(40)
	g._choisit(Carrure.Objets.CONE)
	g._enfile()
	verifie(c.tete == Carrure.Objets.CONE, "enfiler le lui donne")
	g._enfile()
	verifie(c.tete == -1 and h._casque.mesh == null, "enlever aussi")
	g._choisit(Carrure.Objets.CUVE)
	g._enfile()
	verifie(c.tete == -1 and g._agir.disabled and h._casque.mesh == null, "pas trouvé : ni essayé, ni enfilé")
	mots = g.change(GardeRobe.F.CASQUES, Carrure.Objets.CUVE)
	verifie(mots.size() == 1 and mots[0].apres == "x2,0", "mais on voit ce que la cuve ferait, au premier rang")
	# Les chiffres annoncés sont ceux du jeu.
	g.montre(GardeRobe.F.ARMES, false)
	await images(20)
	verifie(tient.call(), "les armes tiennent dans l'écran")
	g._choisit(Puissance.Arme.MAILLET)
	verifie(h._arme_actuelle == Puissance.Arme.MASSE and h._arme_vue == Puissance.Arme.MAILLET, "il soupèse le maillet, sans lâcher la masse")
	var promis := h.bilan(Puissance.Arme.MAILLET, -1, -1)
	verifie(h._arme_actuelle == Puissance.Arme.MASSE and c.tete == -1, "calculer ne change rien")
	g._choisit(Puissance.Arme.MAILLET)
	verifie(h._arme_actuelle == Puissance.Arme.MAILLET and is_equal_approx(promis.degats, h.degats(m.niveau, true) * 10.0), "toucher deux fois l'équipe, avec les dégâts promis")
	g._choisit(Puissance.Arme.ENCLUME)
	g._enfile()
	verifie(h._arme_actuelle == Puissance.Arme.MAILLET and g._agir.disabled, "l'enclume attend le niveau 23")
	for o in 6:
		c.trouve(o)
		c.rangs[o] = 3
	for f in 3:
		g.montre(f, false)
		for o: int in GardeRobe.objets(f):
			g._choisit(o)
			await images(2)
			verifie(tient.call() and g._lignes.size() <= 6 and (f == 0 or not g._lignes.is_empty()), "%s : %d changements" % [GardeRobe.nom(f, o), g._lignes.size()])
	ui._ferme_fiche()
	await images(60)
	verifie(not get_tree().paused and ui._hud.visible and h._arme_vue == h._arme_actuelle and h._chausses[0].mesh == (Carrure.maillage_objet(c.pieds, "pied") if c.pieds >= 0 else null), "et le jeu reprend, dans sa vraie tenue")


func captures_garde_robe() -> void:
	RenderingServer.render_loop_enabled = false  # Il faut --fixed-fps ; à retirer si le jeu gagne des particules GPU.
	principal.interface._lance(23)
	await images(90)
	var m := monde()
	var h := m.heros
	var g: GardeRobe = principal.interface.garde_robe
	m.en_jeu = true
	await place(0, 4, Vector3(0, 0, -1), 25)
	_repartis(12, 6, 6)
	for o: int in [0, 1, 3, 4]:
		h.carrure.trouve(o)
	h.carrure.rangs[0] = 2
	h.carrure.porte(0)
	h.carrure.porte(3)
	h.habille()
	h.equipe(Puissance.Arme.MASSE)
	await images(120)
	await photo("equipement-jeu")
	principal.interface.fiche()
	await images(60)
	await photo("fiche")
	for x: Array in [[0, 2, "armes"], [0, 3, "verrou"], [1, 1, "casques"], [2, 4, "chaussures"]]:
		g.montre(x[0], x[1] == 2)
		await images(30)
		if g.choix != x[1]:
			g._choisit(x[1])
		await images(60)
		await photo("equipement-" + x[2])


# --- Morneville, la ville grise --------------------------------------------------

func _va_en_ville(niveau: int) -> VilleGrise:
	principal.interface._menu.visible = false
	principal.interface._hud.visible = true
	principal.interface._touches = true
	principal._visite(niveau)
	await images(12)
	var v: VilleGrise = principal.monde
	v.sans_arret = true
	return v


func _met(p: Vector3, vers: Vector3) -> void:
	var h := monde().heros
	h.position = p
	h.velocity = Vector3.ZERO
	h.tourne_vers(vers)
	monde().camera._cible = p + Vector3.UP * 2
	monde().camera.lacet = atan2(-vers.x, -vers.z)
	monde().camera.tangage = -0.2


func _vire_ennemis() -> void:
	for e: Ennemi in monde().ennemis.duplicate():
		monde().ennemis.erase(e)
		e.queue_free()


## Les règles : ce que le fadamantium supporte, ce qui le casse, et où l'on peut aller.
func ville() -> void:
	var v := await _va_en_ville(60)
	var h := v.heros
	_vire_ennemis()
	verifie(h._arme_actuelle == Puissance.Arme.ROULEAU, "au niveau 60, on arrive avec le grand rouleau")
	print("        %d bâtiments, %d blocs, %d objets" % [v.batiments.size(), v._blocs, v.objets.size()])
	# On monte à pied, par les deux rampes.
	h.equipe(Puissance.Arme.POINGS)
	_met(Vector3(-22, 0.1, 6), Vector3.FORWARD)
	for e in v.etages:
		var r := e.rampe
		if r.is_empty():  # Au dernier étage, ascenseur obligatoire.
			continue
		var cx: float = (r.x0 + r.x1) * 0.5
		_met(Vector3(cx, r.y0 + 0.1, minf(r.z0 + 3.0, 10.0)), Vector3.FORWARD)
		await images(10)
		var ok := await _marche(cx, r.palier + (1.5 if r.palier < r.z1 else -4.0), 1800)
		if r.palier < r.z1:  # Sur le palier, on tourne vers le plancher.
			ok = ok and await _marche(signf(-cx) * -(absf(cx) - 9.0), r.palier + 4.5, 400)
		verifie(ok and absf(h.position.y - e.haut()) < 0.6, "la rampe mène à l'étage %d (hauteur %.1f)" % [e.num, h.position.y])
	# Les ascenseurs portent.
	for e in v.etages:
		var a: Vector3 = e.ascenseurs[0].corps.position
		_met(a + Vector3.UP * 0.3, Vector3.FORWARD)
		a.y = e.ascenseurs[0].bas
		var bas := INF
		var haut := -INF
		for i in 1060:
			await images(1)
			bas = minf(bas, h.position.y)
			haut = maxf(haut, h.position.y)
		verifie(bas < a.y + 1.0 and haut > e.y - 0.8, "l'ascenseur de l'étage %d fait l'aller-retour (%.1f à %.1f)" % [e.num, bas, haut])
	# Personne ne se fait enfoncer dans le sol par l'ascenseur qui redescend.
	var cage: Dictionary = v.etages[0].ascenseurs[0]
	for quoi in 2:  # Un garde, puis le héros.
		while cage.corps.position.y < v.etages[0].y - 0.1:
			await images(1)
		var dessous := Vector3(cage.corps.position.x + 0.4, cage.bas + 0.1, cage.corps.position.z)
		if quoi == 0:
			_met(dessous + Vector3(0, 0, 60), Vector3.FORWARD)
			v.ajoute_ennemi(dessous, Ennemi.Type.FUSIL)
		else:
			_met(dessous, Vector3.FORWARD)
		var qui: Node3D = v.ennemis.back() if quoi == 0 else h
		var plus_bas := INF
		while cage.corps.position.y > cage.bas + 0.3:
			await images(1)
			plus_bas = minf(plus_bas, qui.position.y)
		verifie(plus_bas > cage.bas - 0.2, "l'ascenseur pousse %s de côté sans l'enfoncer (%.2f)" % ["le garde" if quoi == 0 else "le héros", plus_bas - cage.bas])
	_vire_ennemis()
	# Les couleurs se ramassent toutes, et sont bien posées sur quelque chose.
	for l: Dictionary in v.bombes.places + (v.bombes as Couleurs).rouleaux:
		_met(l.pos + Vector3(1.0, 0.2, 0), Vector3.LEFT)
		v.bombes.stock = 0
		h.rouleau_coups = 0
		await images(25)
		verifie(v.bombes.stock > 0 or h.rouleau_coups > 0, "couleur ramassée en %v" % l.pos)
	h.rouleau_coups = 0
	h.equipe(Puissance.Arme.POINGS)
	# On entre dans les salles.
	for nom: String in v.salles:
		var b: Batiment = v.salles[nom]
		_met(b.position + Vector3(0, 0.1, b.taille.z * 0.8 + 3.0), Vector3.FORWARD)
		await images(6)
		var ok := await _marche(b.position.x, b.position.z + b.taille.z * 0.8 - 3.0, 260)
		verifie(ok and b.restants == b.total, "on entre dans « %s » sans rien casser" % nom)
	# Elle a un pouls, qui survit mal à la casse de ses pompes, et des passants qu'on bouscule.
	var pouls := v.pouls
	await images(120)
	verifie(v.pouls > pouls + 0.6, "la ville bat (%.2f battement en deux secondes)" % (v.pouls - pouls))
	v.frappe_zone(v.pompes[0].noeud.global_position, 3.0, 5000.0, Vector3.FORWARD)
	verifie(v.pompes[0].pv <= 0.0 and not v.pompes[0].noeud.visible and v.pompes[1].pv > 0.0, "une grande pompe se casse")
	_met(Vector3(4.9, 0.1, -30), Vector3.FORWARD)
	for i in 5:
		await coup()
		await images(25)
	verifie(Array(v.foule._haut).any(func(y: float) -> bool: return y != 0.0), "un coup de poing fait s'envoler des passants")
	verifie(v.has_meta("rouages"), "et il n'en sort que des ressorts et des boulons")
	# Le fadamantium.
	var p := v.etages[0].piliers[0]
	h.equipe(Puissance.Arme.POINGS)
	_met(p.position + Vector3(0, 0.1, 4.6), Vector3.FORWARD)
	for i in 4:
		await coup()
		await images(30)
	await coup(80)
	await images(60)
	verifie(p.restants == p.total, "les poings de niveau 60 ne lui font rien")
	v.arrache_sol(p.position + Vector3(0, 0, 4), 14.0, 5.0, Vector3.FORWARD)
	await images(60)
	verifie(p.restants == p.total, "arracher le sol ne le fait pas tomber")
	var immeuble: Batiment = null
	for b in v.batiments:
		if not b.fada and b.taille.y >= 8 and b.position.y < 1.0:
			immeuble = b
			break
	immeuble.frappe(immeuble.position + Vector3(0, 2, 0), 9.0, 5000.0, Vector3.FORWARD)
	await images(90)
	verifie(immeuble.restants < immeuble.total, "un immeuble gris, lui, casse")
	# Une bombe de peinture.
	v.bombes._saute(p.position + Vector3(0, 2, 2.6))
	await images(30)
	verifie(p.restants == 0 or p.detruit, "une bombe de peinture casse un pilier entier")
	verifie(v.etages[0].casses() == 1 and v.etages[0].etat == Etage.Etat.TIENT, "l'étage tient sur trois piliers")
	# Le rouleau jetable, porté à la main.
	var q := v.etages[0].piliers[1]
	h.prend_rouleau(2)
	_met(q.position + Vector3(0, 0.1, 4.4), Vector3.FORWARD)
	await images(10)
	await coup()
	await images(60)
	verifie(q.detruit or q.restants == 0, "un coup de rouleau casse un pilier (reste %d coup)" % h.rouleau_coups)
	verifie(h.rouleau_coups == 1, "il use bien un coup")
	# Le plancher.
	var e := v.etages[1]
	var n := e.dalles_restantes
	_met(Vector3(8, e.haut() + 0.1, -134), Vector3.FORWARD)
	v.fissure(h.position, 5.0)
	verifie(e.dalles_restantes == n, "un premier plongeon fend seulement les dalles")
	v.fissure(h.position, 5.0)
	await images(70)
	print("        ", h.position, " vitesse ", h.velocity)
	verifie(e.dalles_restantes < n and h.position.y < e.haut() - 5.0, "le deuxième passe à travers (%d dalles)" % (n - e.dalles_restantes))


## La ville tombe, étage par étage, du bas vers le haut puis d'un seul coup.
func ville_chute() -> void:
	var v := await _va_en_ville(60)
	var h := v.heros
	_vire_ennemis()
	_met(Vector3(0, 0.1, -92), Vector3.FORWARD)
	var pire := 0.0
	# Le dernier étage d'abord : il tombe sur celui du dessous, qui tient.
	for k in 3:
		v.bombes._saute(v.etages[2].piliers[k].position + Vector3(0, 2, 2.6))
		await images(12)
	verifie(v.etages[2].etat == Etage.Etat.GRONDE, "trois piliers cassés : l'étage 3 gronde")
	var vues := 0
	while v.etages[2].etat != Etage.Etat.FINI and vues < 900:
		await images(1)
		vues += 1
	verifie(v.etages[2].etat == Etage.Etat.FINI, "il tombe (%d images)" % vues)
	verifie(v.etages[1].tient() and v.etages[0].tient(), "les étages du dessous tiennent")
	await images(150)
	for l: Dictionary in v.bombes.places + (v.bombes as Couleurs).rouleaux:
		if l.pos.y > VilleGrise.HAUT * 2.0 + 10.0:
			verifie(false, "couleur restée en l'air en %v" % l.pos)
	print("        ville debout : %.0f %%" % (v.debout * 100))
	# Puis le premier, qui porte le deuxième.
	_met(Vector3(0, 0.1, -92), Vector3.FORWARD)
	h.vie = h.vie_max() if h.has_method("vie_max") else h.vie
	for k in 3:
		v.bombes._saute(v.etages[0].piliers[k].position + Vector3(0, 2, 2.6))
		await images(12)
	vues = 0
	while v.etages[0].etat != Etage.Etat.FINI and vues < 900:
		await images(1)
		vues += 1
	var t0 := Time.get_ticks_usec()
	for i in 240:
		var t1 := Time.get_ticks_usec()
		await images(1)
		pire = maxf(pire, (Time.get_ticks_usec() - t1) / 1000.0)
		if OS.has_environment("DETAIL") and Time.get_ticks_usec() - t1 > 25000:
			print("        image %d : %.0f ms, dont physique %.0f" % [i, (Time.get_ticks_usec() - t1) / 1000.0, Performance.get_monitor(Performance.TIME_PHYSICS_PROCESS) * 1000.0])
	print("        pendant l'écrasement : %.1f ms de moyenne par image, pire calcul %.1f ms" % [(Time.get_ticks_usec() - t0) / 240000.0, pire])
	for i in 400:
		if v.etages[1].etat == Etage.Etat.FINI:
			break
		await images(1)
	verifie(v.etages.all(func(x: Etage) -> bool: return x.etat == Etage.Etat.FINI), "le deuxième l'a suivi : plus aucun étage")
	verifie(h.vie > 0.0 and h.position.y > -6.0 and h.position.y < 12.0, "le héros a tout pris sur la tête et tient debout (vie %.0f, hauteur %.1f)" % [h.vie, h.position.y])
	await images(300)
	verifie(not h.protege, "le héros n'est plus protégé une fois la poussière retombée")
	print("        ville debout : %.0f %%, objectif : %s" % [v.debout * 100, v._objectif])
	verifie(v.debout > VilleGrise.DEBOUT_FIN, "il reste des immeubles à finir à la main")
	var gagne := [false]
	v.ville_tombee.connect(func() -> void: gagne[0] = true)
	for b in v.batiments:
		if b.restants > 0:
			b.ecroule(Vector3.FORWARD)
	await images(500)
	verifie(gagne[0], "tout est par terre : la ville est tombée (%.1f %%)" % (v.debout * 100))
	principal._recommencer()
	await images(10)
	verifie(not principal.monde is VilleGrise, "on retrouve le monde ordinaire au menu")


func _vue_ville(nom: String, de: Vector3, vers: Vector3) -> void:
	monde().camera._film_k = 1.0
	monde().camera.filme(de, vers, 9.0)
	await images(4)
	await photo(nom)


## Une vraie partie au niveau 35 : des gardes à chaque étage, une bombe lancée à la main, un étage qui tombe.
func ville_partie() -> void:
	var v := await _va_en_ville(35)
	v.sans_arret = false
	var h := v.heros
	verifie(h.carrure.points == 0, "au niveau 35, les points de muscle sont déjà placés")
	verifie(h._arme_actuelle != Puissance.Arme.ROULEAU and v.bombes.stock == 0, "on arrive sans couleur")
	verifie(v.cible != null and v._objectif.begins_with("Monte"), "l'objectif envoie chercher la couleur")
	var hauts := {}
	for e in v.ennemis:
		hauts[e.get_instance_id()] = e.position.y
	_met(Vector3(4, VilleGrise.HAUT * 2.0 + 0.2, -92), Vector3.FORWARD)
	var vie := h.vie
	var touche := false
	for i in 900:
		await images(1)
		touche = touche or h.vie < vie
	verifie(touche, "les gardes de l'étage attaquent (vie %.0f)" % h.vie)
	var tombes := 0
	for e in v.ennemis:
		if e.position.y < hauts.get(e.get_instance_id(), -INF) - 4.0:
			tombes += 1
	verifie(tombes == 0, "aucun garde ne tombe de son étage (%d)" % tombes)
	verifie(v.ennemis.all(func(e: Ennemi) -> bool: return e.position.y > -2.0), "aucun ne passe sous le sol")
	_vire_ennemis()
	v.bombes.stock = 3
	h.vie = Heros.VIE_MAX
	h.panne.arrete()
	var e := v.etages[1]
	for k in 3:
		var p := e.piliers[k]
		_met(p.position + Vector3(0, 0.1, 13.0), Vector3.FORWARD)
		await images(20)
		v.bombes.vise = true
		await images(4)
		v.bombes.lance()
		await images(140)
	verifie(e.casses() == 3, "trois bombes lancées à la main, trois piliers cassés (%d)" % e.casses())
	print("        niveau %d après les piliers" % v.niveau)
	_met(Vector3(0, 0.1, 6), Vector3.FORWARD)
	for i in 700:
		await images(1)
		if e.etat == Etage.Etat.FINI:
			break
	await images(300)
	verifie(e.etat == Etage.Etat.FINI and v.etages[2].etat == Etage.Etat.FINI, "l'étage 2 tombe, et le 3 avec")
	verifie(h.vie > 50.0, "à l'écart, le héros n'a rien")
	print("        niveau %d, ville debout %.0f %%, objectif : %s" % [v.niveau, v.debout * 100, v._objectif])


func _compte_image(quoi: String) -> void:
	RenderingServer.render_loop_enabled = true
	await images(2)
	await RenderingServer.frame_post_draw
	print("        %s : %d appels de dessin, %d k triangles" % [quoi, RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME),
		RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME) / 1000])
	RenderingServer.render_loop_enabled = false


## Sans dessin entre les images : à lancer avec --fixed-fps 60.
## Une tour ne cache que tant qu'elle est debout, quelle que soit la façon dont elle s'abîme.
func cachettes() -> void:
	var v := await _va_en_ville(60)
	_vire_ennemis()
	var c := v.cachettes
	await images(5)
	verifie(get_viewport().use_occlusion_culling, "le masquage est en marche à Morneville")
	verifie(c._tours.all(func(t: Dictionary) -> bool: return t.occ.visible), "les %d tours cachent ce qu'elles ont derrière" % c._tours.size())
	verifie(c._tours.filter(func(t: Dictionary) -> bool: return t.ombre.visible).size() >= c._tours.size() - 1, "et font une ombre simple")
	var t: Dictionary = c._tours.filter(func(x: Dictionary) -> bool: return not x.b.fada and x.b.taille.y > 25)[0]
	var b: Batiment = t.b
	var avant: float = t.boite.size.y
	b.frappe(b.position + Vector3(0, 45.0, b.taille.z * b.cote * 0.5), 5.0, 9000.0, Vector3.FORWARD)
	await images(2)
	var trou: float = b.position.y + 45.0
	verifie(t.occ.visible and t.boite.size.y < avant - 4.0 and absf(t.occ.position.y - trou) > t.boite.size.y * 0.5, "trouée, elle ne cache plus que de l'autre côté du trou")
	verifie(not t.ombre.visible and b.murs().cast_shadow == GeometryInstance3D.SHADOW_CASTING_SETTING_ON, "et reprend sa vraie ombre")
	v.camera._film_k = 1.0
	v.camera.filme(b.position + Vector3(0, t.occ.position.y, 0), Vector3.ZERO, 2.0)
	await images(20)
	verifie(not get_viewport().use_occlusion_culling, "une caméra dans une tour voit quand même")
	v.camera._film = {}
	v.camera._film_k = 0.0
	b.ecroule(Vector3.FORWARD)
	await images(2)
	verifie(not t.occ.visible, "écroulée, elle ne cache plus rien")
	var s: Dictionary = c._sols[0]
	var n: int = (s.occ.occluder as ArrayOccluder3D).vertices.size()
	v.etages[0].creve(Vector3(4, VilleGrise.HAUT, -78), 9.0, true)
	await images(2)
	verifie((s.occ.occluder as ArrayOccluder3D).vertices.size() != n and s.occ.visible, "un plancher crevé laisse voir par le trou")
	for k in 3:
		v.bombes._saute(v.etages[0].piliers[k].position + Vector3(0, 2, 2.6))
	var faux := 0
	for i in 900:
		await images(1)
		for x: Dictionary in c._tours:
			if x.occ.visible and (x.b.restants == 0 or x.b.position.distance_to(x.de) > 1.5):
				faux += 1
		if v.etages[0].etat == Etage.Etat.FINI:
			break
	await images(200)
	verifie(faux < 80 and c._sols.all(func(x: Dictionary) -> bool: return not x.occ.visible), "pendant et après la chute, rien ne cache ce qui est tombé (%d)" % faux)
	principal._recommencer()
	await images(5)
	verifie(not get_viewport().use_occlusion_culling, "ailleurs, le masquage est éteint")


## La même image avec et sans masquage : combien on gagne, et si quelque chose disparaît à tort.
func mesure_cachettes(casse: bool) -> void:
	RenderingServer.render_loop_enabled = false  # Demande --fixed-fps.
	var v := await _va_en_ville(35)
	principal.interface.visible = false
	get_window().size = Vector2i(768, 432)  # Sans carte graphique, une petite image suffit.
	var h := VilleGrise.HAUT
	var vues := [["entrée", Vector3(0, 0.2, 9), 0.12, 0.12], ["avenue", Vector3(1, 0.2, -62), -0.1, 0.12], ["puits", Vector3(-1, 0.2, -96), 0.0, 0.35],
		["rue de côté", Vector3(-26, 0.2, -94), 1.2, 0.1], ["étage 1", Vector3(0, h + 0.2, -60), 0.15, 0.12], ["étage 2", Vector3(4, h * 2 + 0.2, -92), 2.6, 0.0],
		["étage 3", Vector3(6, h * 3 + 0.2, -84), 0.3, 0.12], ["bord du 3", Vector3(26, h * 3 + 0.2, -100), -1.4, -0.5]]
	if casse:  # Des tours trouées, un plancher crevé, un étage à terre.
		for b: Batiment in v.batiments:
			if not b.fada and b.taille.y > 12:
				b.frappe(b.position + Vector3(0, b.taille.y * 1.6, b.taille.z * 1.6), 6.0, 9000.0, Vector3.FORWARD)
		v.etages[0].creve(Vector3(4, h, -78), 9.0, true)
		for k in 3:
			v.bombes._saute(v.etages[2].piliers[k].position + Vector3(0, 2, 2.6))
		await images(1100)
	for c: Array in vues:
		_met(c[1], Vector3.FORWARD)
		v.camera.lacet = c[2]
		v.camera.tangage = c[3]
		await images(100)
		await _compare(c[0] + (", après la casse" if casse else ""))
	principal.interface.visible = true


func _compare(nom: String) -> void:
	var v: VilleGrise = principal.monde
	var vue := get_viewport().get_viewport_rid()
	var photos: Array[Image] = []
	var ligne := "        %-28s" % nom
	get_tree().paused = true
	for etape in 3:  # Rien, puis les ombres simples, puis le masquage : lui ne doit pas changer un point.
		var oui := etape == 2
		v.cachettes.ombres_simples = etape > 0
		v.cachettes.active = oui
		RenderingServer.render_loop_enabled = true
		for i in (13 if oui else 2):  # Godot attend neuf images avant de cacher.
			await get_tree().process_frame
			await RenderingServer.frame_post_draw
		photos.append(get_viewport().get_texture().get_image())
		var n := []
		for type in [RenderingServer.VIEWPORT_RENDER_INFO_TYPE_VISIBLE, RenderingServer.VIEWPORT_RENDER_INFO_TYPE_SHADOW]:
			n.append(RenderingServer.viewport_get_render_info(vue, type, RenderingServer.VIEWPORT_RENDER_INFO_DRAW_CALLS_IN_FRAME))
			n.append(RenderingServer.viewport_get_render_info(vue, type, RenderingServer.VIEWPORT_RENDER_INFO_PRIMITIVES_IN_FRAME) / 1000)
		if etape != 1:
			ligne += "%s : %d dessins %d k + ombres %d k   " % ["avec" if oui else "sans", n[0], n[1], n[3]]
	# Des tours s'effacent : en combien d'images le décor derrière revient-il ?
	var cache := RenderingServer.viewport_get_render_info(vue, 0, 2)
	for x in v.cachettes._tours + v.cachettes._sols:
		x.occ.visible = false
	var retard := 0
	while RenderingServer.viewport_get_render_info(vue, 0, 2) == cache and retard < 12:
		await get_tree().process_frame
		await RenderingServer.frame_post_draw
		retard += 1
	for x in v.cachettes._tours + v.cachettes._sols:
		x.vu = -1
	ligne += "réveil en %d images" % retard
	RenderingServer.render_loop_enabled = false
	get_tree().paused = false
	var a := photos[1]
	var b := photos[2]
	var ecarts := 0
	for y in range(0, 0 if a.get_data() == b.get_data() else a.get_height(), 2):
		for x in range(0, a.get_width(), 2):
			var p := a.get_pixel(x, y)
			var q := b.get_pixel(x, y)
			if absf(p.r - q.r) + absf(p.g - q.g) + absf(p.b - q.b) > 0.08:
				ecarts += 1
	print(ligne)
	if ecarts > 0:
		a.save_png("/tmp/vues/sans-%s.png" % nom)
		b.save_png("/tmp/vues/avec-%s.png" % nom)
	verifie(ecarts <= 20, "%s : l'image est la même (%d points d'écart)" % [nom, ecarts])


## Un tour rapide à hauteur d'homme.
func captures_rue() -> void:
	RenderingServer.render_loop_enabled = false
	var v := await _va_en_ville(35)
	_vire_ennemis()
	for c: Array in [["entree", 0, 9, 0.12], ["avenue", 1, -62, -0.1], ["puits", -1, -96, 0.0], ["etage1", 0, -60, 0.15], ["etage3", 6, -84, 0.3]]:
		var y: float = {"etage1": VilleGrise.HAUT, "etage3": VilleGrise.HAUT * 3}.get(c[0], 0.0)
		_met(Vector3(c[1], y + 0.2, c[2]), Vector3.FORWARD)
		v.camera.lacet = c[3]
		v.camera.tangage = 0.35 if c[0] == "puits" else 0.12
		await images(110)
		await photo("/tmp/vues/rue-" + c[0])
		await _compte_image(c[0])
	await _photo_pompe("/tmp/vues/pompe")


## Les passants : des automates vides, puis ce qui en sort.
func captures_passants() -> void:
	RenderingServer.render_loop_enabled = false
	var v := await _va_en_ville(35)
	var h := v.heros
	_vire_ennemis()
	principal.interface._hud.visible = false
	_met(Vector3(2.6, 0.1, -3), Vector3.RIGHT)
	await images(60)
	v.camera._film_k = 1.0
	v.camera.filme(h.position + Vector3(-1.6, 2.6, -6.0), h.position + Vector3(1.6, 1.6, 0.6), 60.0)
	await images(30)
	await photo("ville-automates")
	await coup()
	await images(9)
	await photo("ville-ressorts")


## Le cœur de la ville, en plein battement.
func _photo_pompe(nom: String) -> void:
	var v: VilleGrise = principal.monde
	principal.interface._hud.visible = false
	v.camera._film_k = 1.0
	v.camera.filme(Vector3(3, 14, -82), Vector3(0, 36, -110), 20.0)
	await images(4)
	for i in 200:
		if fposmod(v.pouls, 1.0) > 0.1 and fposmod(v.pouls, 1.0) < 0.14:
			break
		await images(1)
	await photo(nom)
	v.camera._film = {}
	v.camera._film_k = 0.0
	principal.interface._hud.visible = true


func captures_ville() -> void:
	RenderingServer.render_loop_enabled = false
	var ui: Interface = principal.interface
	await images(60)
	ui._choisit_ville()
	await images(40)
	await photo("ville-menu")
	ui._ferme_popup()
	await images(30)
	await _compte_image("le menu du jeu ordinaire")
	place(0, Monde.VILLE_Z + 30.0, Vector3.FORWARD, 20)
	await images(30)
	await _compte_image("la ville ordinaire")
	var v := await _va_en_ville(35)
	var h := v.heros
	_vire_ennemis()
	ui._hud.visible = false
	await _vue_ville("ville", Vector3(118, 150, 64), Vector3(0, 104, -110))
	await _compte_image("la ville entière")
	await _photo_pompe("ville-pompe")
	v.camera._film = {}
	v.camera._film_k = 0.0
	ui._hud.visible = true
	_met(Vector3(0, 0.1, 9), Vector3.FORWARD)
	v.camera.lacet = 0.12
	v.camera.tangage = 0.08
	await images(200)
	await photo("ville-entree")
	await _compte_image("l'entrée")
	_met(Vector3(0.6, VilleGrise.HAUT * 3.0 + 0.2, -89.6), Vector3.FORWARD)
	await images(170)
	await photo("ville-couleurs")
	# Un pilier du deuxième étage, une bombe, puis les deux autres.
	_met(Vector3(22, VilleGrise.HAUT + 0.2, -66), Vector3(0.25, 0, -1))
	v.bombes.stock = 1
	await images(170)
	v.bombes._saute(v.etages[1].piliers[1].position + Vector3(0, 2, 2.6))
	await images(9)
	await photo("ville-peinture")
	await images(50)
	for k: int in [0, 2]:
		v.bombes._saute(v.etages[1].piliers[k].position + Vector3(0, 2, 2.6))
	_met(Vector3(3, VilleGrise.HAUT + 0.2, -52), Vector3.FORWARD)
	await images(150)
	await photo("ville-gronde")
	while v.etages[1].etat == Etage.Etat.GRONDE:
		await images(1)
	for k in 5:
		await images(32)
		await photo("ville-chute" if k == 3 else "/tmp/vues/chute%d" % k)
		await _compte_image("la chute %d" % k)
	_met(Vector3(0, 0.1, 8), Vector3.FORWARD)
	for k: int in [0, 1, 2]:
		v.bombes._saute(v.etages[0].piliers[k].position + Vector3(0, 2, 2.6))
	await images(20)
	while v.etages[0].etat == Etage.Etat.GRONDE:
		await images(1)
	for k in 5:
		await images(30)
		await photo("/tmp/vues/chute%d" % (k + 5))
	await images(240)
	await photo("/tmp/vues/apres")
	for b in v.batiments:
		if b.restants > 0:
			b.ecroule(Vector3.FORWARD)
	await images(260)
	await photo("ville-fin")
	await images(200)
	await photo("ville-victoire")
	ui.montre_facture(Facture.new(v, "ville"), [])
	await images(400)
	await photo("ville-facture")


# --- Livraisons fragiles ---------------------------------------------------------

func _prepare_livraisons() -> void:
	var m := monde()
	m.sans_arret = true
	m.machine.set_physics_process(false)
	m.machine.active = false
	m.en_jeu = true
	m.camera.menu = false
	m.niveau = 12
	m.heros.change_niveau(12)
	m.heros.carrure.points = 0
	m.heros.competences.points = 0
	m.heros.fige = false
	m._magasin_dit = true
	principal.interface._menu.visible = false
	principal.interface._hud.visible = true
	principal.interface._touches = true


## Conduit une livraison jusqu'au bout. Un pilote doux donne du gaz par petits coups et freine tôt.
func _livraison(k: int, vmax: float, limite := 60 * 150, jusqua := Callable()) -> Dictionary:
	var m := monde()
	var l := m.livraisons
	var h := m.heros
	var bilan := []
	var recoit := func(b: Dictionary) -> void: bilan.append(b)
	l.finie.connect(recoit)
	l.demarre(k)
	var pts := Plaine.spline(Livraisons.CATALOGUE[k].route, false, 1.0)
	var fin: Vector2 = pts[-1]
	var pire := 0.0
	var i := 0
	for n in limite:
		if l.active < 0 or (jusqua.is_valid() and jusqua.call()):
			break
		var p := Vector2(h.position.x, h.position.z)
		while i < pts.size() - 1 and pts[i + 1].distance_to(p) <= pts[i].distance_to(p):
			i += 1
		var v := Vector2(h.velocity.x, h.velocity.z)
		var j := mini(i + 3 + int(v.length() * 0.45), pts.size() - 1)
		var d := (pts[j] - p).normalized()
		var vise := minf(vmax, sqrt(2.0 * 6.0 * maxf(p.distance_to(fin) - 3.0, 0.5)))
		var loin := mini(i + 5 + int(v.length() * 1.1), pts.size() - 1)  # Le virage qui vient.
		if loin > i + 2:
			var tourne := absf(d.angle_to((pts[loin] - pts[maxi(loin - 3, 0)]).normalized()))
			vise = minf(vise, lerpf(vmax, minf(vmax, 9.0), clampf(tourne / 1.1, 0.0, 1.0)))
		var ecart := wrapf(atan2(-d.x, -d.y) - h._cap, -PI, PI)
		h.entree = h.entree.move_toward(Vector2(clampf(-ecart * 2.2, -1.0, 1.0), 0), 7.0 / 60.0)
		h.planche.veut_frein = v.length() > vise + 2.5
		h.planche.veut_gaz = v.length() < vise and absf(ecart) < 1.5
		pire = maxf(pire, l.force())
		m.camera._sans_toucher = 5.0
		await images(1)
	_leve()
	var attente := 0
	while bilan.is_empty() and attente < 420 and not jusqua.is_valid():
		await images(1)
		attente += 1
	l.finie.disconnect(recoit)
	if bilan.is_empty():
		return {"fin": -1, "reste": l.reste, "temps": l.temps, "casses": l.casses, "medaille": 0, "pire": pire}
	bilan[0].pire = pire
	print("%s à %.0f m/s : %s" % [Livraisons.CATALOGUE[k].nom, vmax, bilan[0]])
	principal.interface._reprend()
	return bilan[0]


func livraisons() -> void:
	_prepare_livraisons()
	var m := monde()
	var h := m.heros
	var l := m.livraisons
	var ui: Interface = principal.interface
	var records: Dictionary = Jeu.records.duplicate()
	for k in 3:
		for q: String in ["PIECES", "MEDAILLE"]:
			Jeu.records.erase(Livraisons.cle(k, q))
		verifie(m.plaine._hors_livraisons(Vector2(-500, 0), 3.0), "tracé %d : %.0f m" % [k, Livraisons.longueur(k)])
	# Le comptoir, le bouton, la fenêtre.
	h.position = au_sol(112, -38)
	await images(40)
	verifie(l.proche() and ui.livraisons._bouton_vu > 0.9, "le bouton LIVRER apparaît devant le comptoir")
	_doigt(ui.livraisons.boite().get_center(), true)
	await images(30)
	verifie(get_tree().paused and ui._popup != null, "il ouvre le choix, jeu en pause")
	verifie(get_viewport().get_visible_rect().encloses(ui._popup.get_child(0).get_child(0).get_global_rect()), "la fenêtre tient dans l'écran")
	ui.livraisons.part(0)
	await get_tree().create_timer(1.0).timeout
	verifie(l.active == 0 and l.reste == 6 and h.planche.active and not get_tree().paused, "départ sur la planche avec six œufs")
	await images(60)
	verifie(l.temps == 0.0 and l.reste == 6, "le chrono attend le départ, et rien ne tombe à l'arrêt")
	# Une conduite normale ne casse rien ; une brusquerie, si.
	h.planche.veut_gaz = true
	await images(70)
	verifie(l.reste == 6 and l.temps > 0.5, "plein gaz en ligne droite : les œufs tiennent (%.2f)" % l.force())
	h.planche.veut_gaz = false
	l._avant = h.avant() * 22.0  # Comme un arbre pris de face.
	h.velocity = h.avant() * 9.0
	await images(60)
	verifie(l.reste < 6 and l.reste > 2, "un choc à pleine vitesse casse des œufs, pas tous (reste %d)" % l.reste)
	h.monte_descend()
	await images(5)
	verifie(l.active < 0 and h._casque.visible, "descendre de la planche abandonne la livraison")
	for k in 3:
		var b := await _livraison(k, 15.0)
		verifie(b.fin == Livraisons.Fin.LIVREE and b.reste * 2 >= int(Livraisons.CATALOGUE[k].unites) and b.casses <= 1, "%s : livré en douceur (reste %d, %.1f s, médaille %d)" % [Livraisons.CATALOGUE[k].nom, b.reste, b.temps, b.medaille])
	verifie(m.pieces > 0 and Jeu.records.has(Livraisons.cle(0)), "le pourboire est versé et le record gardé (%d pièces)" % m.pieces)
	verifie(l.pourboire(0, 6, 10.0, 0) > l.pourboire(0, 6, 10.0, 3) and l.pourboire(0, 1, 500.0, 40) == 1, "casser en route coûte, sans jamais rien devoir")
	verifie(l.medaille(0, 6, 30.0, 0) == 3 and l.medaille(0, 6, 30.0, 1) == 2 and l.medaille(0, 1, 30.0, 0) == 1, "l'or demande tout intact et rien de cassé")
	# Tout perdre : le bilan propose de recommencer.
	l.demarre(0)
	await images(30)
	var ratee := []
	l.finie.connect(func(b: Dictionary) -> void: ratee.append(b), CONNECT_ONE_SHOT)
	for k in 8:
		l.secoue(Vector3(14, 0, 0))
		await images(60)
	await images(120)
	verifie(ratee.size() == 1 and ratee[0].fin == Livraisons.Fin.RATEE and get_tree().paused, "plus d'œufs : c'est raté, et on peut recommencer")
	ui._reprend()
	Jeu.records = records
	Jeu.enregistre()


func captures_livraisons() -> void:
	_prepare_livraisons()
	var m := monde()
	var h := m.heros
	var l := m.livraisons
	var ui: Interface = principal.interface
	RenderingServer.render_loop_enabled = false
	h.position = au_sol(112.5, -40)
	h.tourne_vers(Vector3(0.6, 0, 0.8))
	m.camera._cible = h.position + Vector3.UP * 2
	for i in 60:
		m.camera.lacet = atan2(-0.62, -0.78)
		m.camera.tangage = -0.12
		await images(1)
	await photo("livraisons-comptoir")
	ui.livraisons.ouvre()
	await images(40)
	await photo("livraisons-choix")
	ui._reprend()
	for k in 3:
		var stop: Array = [[330, -150], [186, -211], [404, -158]][k]
		await _livraison(k, 14.0, 60 * 90, func() -> bool: return Vector2(h.position.x, h.position.z).distance_to(Vector2(stop[0], stop[1])) < 9.0)
		await photo("livraisons-%d" % k)
	await _livraison(0, 14.0, 60 * 90, func() -> bool: return l.fin_de(0).distance_to(h.position) < 7.5)
	h.planche.veut_frein = true
	for i in 75:
		if l.active < 0:
			break
		await images(1)
	h.planche.veut_frein = false
	h.velocity = Vector3.ZERO
	var vers := l.sol(Livraisons.CATALOGUE[0].chez) - h.position
	for i in 45:
		m.camera.lacet = atan2(-vers.x, -vers.z) - 0.3
		m.camera._sans_toucher = 0.0
		await images(1)
	await photo("livraisons-arrivee")
	l.demarre(1)  # Un départ propre, puis une secousse : on voit pencher, puis tomber.
	await images(170)
	h.velocity = h.avant() * 14.0
	l._avant = h.velocity
	h.planche.veut_gaz = true
	await images(45)
	l.secoue(m.camera.global_transform.basis.x * 6.0)
	await images(18)
	await photo("livraisons-penche")
	h.planche.veut_gaz = false
	await _livraison(2, 14.0, 60 * 90, func() -> bool: return l.fin_de(2).distance_to(h.position) < 7.0)
	h.planche.veut_frein = true
	for i in 90:
		m.camera._sans_toucher = 5.0
		await images(1)
		if l.active < 0:
			break
	h.planche.veut_frein = false
	h.velocity = Vector3.ZERO
	vers = l.sol(Livraisons.CATALOGUE[2].chez) - h.position
	for i in 162:
		m.camera.lacet = atan2(-vers.x, -vers.z) + 0.3
		m.camera._sans_toucher = 0.0
		await images(1)
	await photo("livraisons-norma")
	await images(200)
	ui._reprend()
	l.range_tout()
	ui.livraisons.bilan({"fin": 0, "livraison": 0, "reste": 5, "temps": 52.3, "casses": 1, "pieces": 24, "medaille": 2, "record": true, "ordre": l._ordre})
	await images(40)
	await photo("livraisons-bilan")


# --- Passages fermés ---------------------------------------------------------------

## Devant l'entrée d'un passage, tourné vers lui.
func _devant_passage(k: int, loin := 1.2) -> void:
	var h := monde().heros
	var n: Node3D = monde().passages.lieux[k].noeud
	h.position = n.to_global(Vector3(0, 0, loin))
	h.position.y = monde().hauteur(h.position.x, h.position.z) + 0.1
	h.velocity = Vector3.ZERO
	h.planche.descend() if h.planche.active else null
	h.tourne_vers(-n.basis.z)
	monde().camera._cible = h.position + Vector3.UP * 2
	monde().camera.lacet = Passages.LIEUX[k].cap
	monde().camera.tangage = -0.2


## Où il est, dans le repère du passage : z négatif = entré.
func _dedans(k: int) -> Vector3:
	return monde().passages.lieux[k].noeud.to_local(monde().heros.position)


func _pres_barrage(k: int, loin := 3.2, cote := 0.0) -> void:
	var m := monde()
	var n: Node3D = m.barrages.lieux[k].noeud
	var p := n.to_global(Vector3(cote, 0, loin))
	m.heros.position = Vector3(p.x, m.hauteur(p.x, p.z) + 0.2, p.z)
	m.heros.velocity = Vector3.ZERO
	m.heros.vie = 100.0
	m.heros.sieste = 0.0
	m.heros.tourne_vers(-n.basis.z)
	m.camera.lacet = Barrages.LIEUX[k].cap


## Combien il a dépassé le mur (négatif : il est encore devant).
func _passe_barrage(k: int) -> float:
	return -monde().barrages.lieux[k].noeud.to_local(monde().heros.position).z


func barrages() -> void:
	Jeu.cles.clear()
	_calme()
	var m := monde()
	var h := m.heros
	var g := m.barrages
	m.commence(1)
	m.temps = 10.0
	await images(40)
	verifie(g.lieux.size() == 3 and g.ouverts() == 0, "trois grands barrages, fermés")
	verifie(m.passages.lieux.size() == 5, "les petits passages sont toujours là")
	m.niveau = 59  # Même au sommet de sa force.
	h.change_niveau(59)
	for k: int in [0, 1, 2]:
		if k == 1:  # Les deux autres sont dans la dernière région.
			principal.depart = Mondes.NORMOPOLE
			principal._recommencer(false)
			await images(30)
			m = monde()
			h = m.heros
			g = m.barrages
			_calme()
			m.commence(1)
			m.temps = 10.0
			m.niveau = 59
			h.change_niveau(59)
		if k == 2:
			g._enleve(1)  # Pour arriver jusqu'au dernier.
		var nom: String = Barrages.LIEUX[k].nom
		var n: Node3D = g.lieux[k].noeud
		var derriere := n.to_global(Vector3(0, 0, -20))
		verifie(m.jouable(derriere).distance_to(derriere) > 15.0, "%s : la suite est hors de la carte" % nom)
		_pres_barrage(k)
		for essai in 4:
			await coup(30 if essai % 2 else 0)
			await images(50)
		m.explosions.explose(n.to_global(Vector3(0, 1, 1)))
		m.frappe_zone(n.to_global(Vector3(0, 2, 0)), 30.0, 9999.0, Vector3.UP)
		verifie(not g.lieux[k].ouvert and not g.lieux[k].part, "%s : la Force n'y fait rien" % nom)
		for cote: float in [0.0, -14.0, 14.0, -40.0]:
			if k == 0 and cote < -30.0:
				continue
			_pres_barrage(k, 4.0, cote)
			var loin := -99.0
			await _pousse_jusque(-n.basis.z, func() -> bool:
				loin = maxf(loin, _passe_barrage(k))
				h.veut_sauter = Engine.get_physics_frames() % 20 == 0
				return false, 150)
			verifie(loin < 0.0, "%s : ni en sautant, à %d m du milieu (%.1f)" % [nom, cote, loin])
		_pres_barrage(k, 14.0)
		h.monte_descend()
		h.planche.veut_gaz = true
		await images(110)
		h.planche.veut_gaz = false
		verifie(_passe_barrage(k) < 0.0, "%s : ni en planche (%.1f)" % [nom, _passe_barrage(k)])
		if h.planche.active:
			h.monte_descend()
		h.position = derriere + Vector3.UP * 60.0
		await images(200)
		verifie(_passe_barrage(k) < 0.5, "%s : ni en tombant du ciel (%.1f)" % [nom, _passe_barrage(k)])
	verifie(not m.batiments.any(func(b: Batiment) -> bool: return b.position.z < -262.0 and b.restants < b.total), "rien d'abîmé derrière le dernier")
	principal.depart = "monde"
	principal._recommencer(false)
	await images(30)
	m = monde()
	h = m.heros
	g = m.barrages
	_vire_ennemis()
	m._renfort = INF
	m.commence(1)
	m.temps = 10.0
	# L'histoire, dans l'ordre.
	verifie(not g.peut(0) and not g.peut(1) and not g.peut(2), "les mains vides")
	verifie(m.quetes.chemin(Vector3(200, 0, -100)).distance_to(g.entree(0)) < 0.1, "la flèche de la plaine mène au pont")
	for b: Batiment in g.agences_debout():
		verifie(not g.peut(0), "pas de tampon tant qu'une agence tient")
		b.frappe(b.position + Vector3.UP * 2.0, 20.0, 9999.0, Vector3.UP)
		await images(90)
	await images(130)
	verifie(g.peut(0) and is_instance_valid(g.lieux[0].breloque), "les agences rasées donnent le tampon, qu'il porte à la ceinture")
	await _passe_le_barrage(0)
	m.niveau = 12
	h.change_niveau(12)
	m._sur_machine_vaincue()
	m.machine.deja_vaincue()
	m._maj_objectif()
	verifie(g.peut(1) and not g.peut(2), "le Tamanorme donne la griffe")
	m._antennes[0].detruit = true
	verifie(m.verrou_normopole() != "", "la porte de Normopole reste fermée tant que la grande antenne tient")
	m._antennes[1].detruit = true
	verifie(m.verrou_normopole() == "", "la grande antenne tombée, elle s'ouvre")
	var ceinture: Array = g.sauve()
	principal.depart = Mondes.NORMOPOLE
	principal._recommencer(false)
	await images(30)
	m = monde()
	h = m.heros
	g = m.barrages
	_vire_ennemis()
	m._renfort = INF
	m.commence(12)
	g.herite(ceinture)
	m.temps = 10.0
	m._antennes[0].detruit = true
	m._maj_objectif()
	verifie(m.cible == g.lieux[1].noeud and m._objectif.begins_with("Ouvre la route"), "l'objectif montre le tunnel : " + m._objectif)
	await _passe_le_barrage(1)
	m._maj_objectif()
	verifie(m.cible == m._antennes[1], "puis l'antenne de la ville")
	m._antennes[1].detruit = true
	m._maj_objectif()
	verifie(m._objectif.begins_with(Barrages.LIEUX[2].source), "sans la voix, il faut aller à Chutt : " + m._objectif)
	# La partie gardée se souvient de tout.
	var d: Dictionary = bytes_to_var(var_to_bytes(m.sauve()))
	principal._recommencer(false)
	await images(30)
	m = monde()
	h = m.heros
	g = m.barrages
	m.reprend(d)
	_vire_ennemis()
	m._renfort = INF
	await images(20)
	verifie(g.ouverts() == 1 and g.peut(1) and not g.peut(2), "reprise : le tunnel ouvert, et l'équipement avec")
	d.erase("barrages")
	d.niveau = 25
	principal._recommencer(false)
	await images(30)
	monde().reprend(d)
	verifie(monde().barrages.ouverts() >= 1, "une partie d'avant les barrages n'est pas enfermée")
	Jeu.cles[VillageChutt.CLE] = true
	monde().temps = 10.0
	await images(60)
	verifie(monde().barrages.peut(2), "Chutt sauvé donne la voix")
	_vire_ennemis()
	monde()._renfort = INF
	await _passe_le_barrage(2)
	verifie(monde().jouable(Vector3(0, 0, -300)).z < -299.0, "toute la carte est ouverte")
	principal.depart = "monde"
	principal._recommencer(false)
	await images(20)
	monde().commence(12)
	principal.interface.pause()
	principal.interface._popup_passages()
	await images(20)
	verifie(get_viewport().get_visible_rect().encloses(principal.interface._popup.get_child(0).get_child(0).get_global_rect()), "la liste tient dans l'écran")
	principal.interface._reprend()
	for p: Array in [[1, 0], [12, 1], [23, 2], [34, 3], [Puissance.MAX, 3]]:
		principal._recommencer(false)
		await images(20)
		monde().commence(p[0])
		var n: int = monde().barrages.lieux.filter(func(l: Dictionary) -> bool: return l.outil).size()
		verifie(n == p[1], "départ au niveau %d : %d équipement(s)" % [p[0], n])
	Jeu.cles.clear()
	Jeu.enregistre()


## Un vrai coup, l'équipement fait son numéro, et il traverse à pied.
func _passe_le_barrage(k: int) -> void:
	var m := monde()
	var h := m.heros
	var g := m.barrages
	_pres_barrage(k, 2.6)
	h.fige = false
	await images(20)
	await coup()
	await images(170)
	verifie(g.lieux[k].ouvert, "%s : un coup l'ouvre" % Barrages.LIEUX[k].nom)
	await _pousse_jusque(-g.lieux[k].noeud.basis.z, func() -> bool: return _passe_barrage(k) > 16.0, 500)
	verifie(_passe_barrage(k) > 16.0, "et il passe à pied (%.1f, hauteur %.1f)" % [_passe_barrage(k), h.position.y])


func captures_barrages() -> void:
	RenderingServer.render_loop_enabled = false  # Rapide, mais il faut garder --fixed-fps 60.
	await images(60)
	Jeu.cles.clear()
	_calme()
	var m := monde()
	var h := m.heros
	var g := m.barrages
	m.commence(1)
	m.temps = 10.0
	principal.interface._menu.visible = false
	principal.interface._hud.visible = true
	for k: int in g.sur:  # Le pont dans la première région ; avec ZONE=normopole, le tunnel et l'escalier.
		for sur_soi in 2:
			if sur_soi:
				g.gagne(k)
				_pres_barrage(k, 5.0, 1.5)
				await images(75)
				await photo("barrage-gagne-%d" % (k + 1))
				await images(200)
			_pres_barrage(k, [9.0, 6.0, 6.0][k], [0.0, 2.5, 2.5][k])
			m.camera.tangage = -0.02
			await images(170)
			await photo("barrage-%d%s" % [k + 1, "-pret" if sur_soi else ""])
		_pres_barrage(k, 5.0, 1.5)
		await images(40)
		g.ouvre(k)
		for j in 5:
			await images(16)
			await photo("barrage-ouvre-%d-%d" % [k + 1, j])
		await images(150)
		_pres_barrage(k, 5.0)
		await images(100)
		await photo("barrage-ouvert-%d" % (k + 1))
	m.camera.set_process(false)
	for p: Array in [["pont", Vector3(38, 16, -14), Vector3(60, 0, -42)], ["tunnel", Vector3(-16, 15, -126), Vector3(2, 6, -158)], ["escalier", Vector3(-19, 13, -236), Vector3(0, 6, -262)]]:
		m.camera.position = p[1]
		m.camera.look_at(p[2])
		await images(10)
		await photo("barrage-vue-" + p[0])
	RenderingServer.render_loop_enabled = true
	principal.interface.pause()
	principal.interface._popup_passages()
	await images(40)
	await photo("passages-liste")
	Jeu.cles.clear()


func passages() -> void:
	Jeu.cles.clear()
	_calme()
	var m := monde()
	var h := m.heros
	var p := m.passages
	m.commence(1)
	m.temps = 10.0
	await images(40)
	verifie(p.lieux.size() == Passages.LIEUX.size() and p.ouverts() == 0, "cinq passages, tous fermés")
	_devant_passage(0, 9.0)
	await images(40)
	verifie(p.lieux[0].annonce, "le premier se voit en approchant")
	for k in p.lieux.size():
		var n: Node3D = p.lieux[k].noeud
		var nom: String = Passages.LIEUX[k].nom
		# Tout ce qui pourrait passer le mur. Niveau 1, sans objet.
		_devant_passage(k)
		for essai in 6:
			await coup(30 if essai % 3 == 2 else 0)
			await images(50)
		m.explosions.explose(n.to_global(Vector3(0, 1, 0)))
		m.frappe_zone(n.to_global(Vector3(0, 2, 0)), 9.0, 999.0, Vector3.UP)
		h.vie = 100.0
		h.panne.arrete()
		verifie(not p.lieux[k].ouvert, "%s : niveau 1, coups et explosions n'y font rien" % nom)
		_devant_passage(k)
		h.entree = Vector2(0, -1)
		for essai in 5:
			h.veut_sauter = true
			await images(14)
			h.veut_sauter = true
			await images(40)
		verifie(monde() == m and (_dedans(k).z > -1.0 or h.position.y > 4.0), "%s : ni en sautant ni en s'accrochant (%s)" % [nom, _dedans(k)])
		h.entree = Vector2.ZERO
		_devant_passage(k, 14.0)
		h.monte_descend()
		h.planche.veut_gaz = true
		await images(110)
		h.planche.veut_gaz = false
		verifie(monde() == m, "%s : ni en planche" % nom)
		if h.planche.active:
			h.monte_descend()
		h.vie = 100.0
		h.panne.arrete()
		await _sur_la_colline(k)
	# La Force : juste en dessous, puis juste au-dessus.
	for k in p.lieux.size():
		var f: Dictionary = Passages.LIEUX[k]
		if f.force == 0:
			continue
		m.niveau = 1
		while h.force(m.niveau + 1) < int(f.force):
			m.niveau += 1
		_devant_passage(k)
		await images(5)
		verifie(p.frappe(p.lieux[k].noeud.to_global(Vector3(0, 1, 0)), 3.0) == 1 and not p.lieux[k].ouvert, "%s : fermé au niveau %d (Force %d)" % [f.nom, m.niveau, h.force(m.niveau)])
		m.niveau += 1
		m.xp = Puissance.seuil(m.niveau)
		await images(40)
		verifie(p.lieux[k].pret and p.lieux[k].titre.text == "FORCE %d" % f.force, "le panneau passe au vert au niveau %d" % m.niveau)
		await _entre(k)
		m = monde()
		h = m.heros
		p = m.passages
	# Les objets : la griffe vient du Tamanorme, la couleur de Morneville.
	m.niveau = 59
	verifie(p.frappe(p.lieux[1].noeud.to_global(Vector3(0, 1, 0)), 3.0) == 1 and not p.lieux[1].ouvert, "les pneus rebondissent même au niveau 59")
	m._sur_machine_vaincue()
	verifie(Jeu.cles.has("griffe") and p.peut(1) and not p.peut(3), "le Tamanorme donne la griffe, pas la couleur")
	await _entre(1)
	verifie(Jeu.cles.has("griffe"), "la griffe reste à la ceinture après la grotte")
	m = monde()
	h = m.heros
	p = m.passages
	verifie(m.chats_sauves == 1, "le chaton de la réserve est sauvé")
	h.equipe(Puissance.Arme.MASSE)
	verifie(not p.peut(3), "la Force ne casse pas le fadamantium")
	h.equipe(Puissance.Arme.ROULEAU)
	verifie(p.peut(3), "le grand rouleau, si")
	h.equipe(Puissance.Arme.MASSE)
	Passages.gagne(Passages.Cle.COULEUR, m)
	await _entre(3)
	p = monde().passages
	verifie(p.ouverts() == 5 and p.lieux.all(func(l: Dictionary) -> bool: return l.pris), "tout est ouvert et ramassé")
	principal.interface.pause()
	principal.interface._popup_passages()
	verifie(principal.interface._popup != null, "la liste s'affiche")
	principal.interface._reprend()
	var v := await _va_en_ville(60)
	Jeu.cles.clear()
	_vire_ennemis()
	for k in 3:
		v.bombes._saute(v.etages[2].piliers[k].position + Vector3(0, 2, 2.6))
		await images(12)
	for k in 900:
		if v.etages[2].etat == Etage.Etat.FINI:
			break
		await images(1)
	verifie(Jeu.cles.has("couleur"), "un étage de Morneville tombé donne la couleur")
	Jeu.cles.clear()
	Jeu.enregistre()


## La colline est du vrai relief : on lui monte dessus et on en fait le tour, sans rien traverser.
func _sur_la_colline(k: int) -> void:
	var m := monde()
	var h := m.heros
	var n: Node3D = m.passages.lieux[k].noeud
	var nom: String = Passages.LIEUX[k].nom
	var haut := n.to_global(Vector3(0, 0, -Passages.DEMI))
	h.position = Vector3(haut.x, m.hauteur(haut.x, haut.z) + 3.0, haut.z)
	h.velocity = Vector3.ZERO
	await images(60)
	verifie(h.is_on_floor() and h.position.y > 9.0 and h.position.distance_to(haut) < 20.0, "%s : on se tient sur la colline (%s)" % [nom, h.position])
	var coince := 0
	for cote in 5:
		var d := n.basis * Vector3.FORWARD.rotated(Vector3.UP, (cote - 2) * 0.9)
		h.position = Vector3(haut.x, m.hauteur(haut.x, haut.z) + 1.0, haut.z)
		h.velocity = Vector3.ZERO
		await _pousse_jusque(d, func() -> bool: return Vector2(h.position.x - haut.x, h.position.z - haut.z).length() > 22.0, 420)
		if Vector2(h.position.x - haut.x, h.position.z - haut.z).length() < 15.0 or h.position.y < m.hauteur(h.position.x, h.position.z) - 1.0:
			coince += 1
			print("        coincé vers %s : %s" % [d, h.position])
	verifie(coince == 0, "%s : on en redescend par l'arrière et les côtés" % nom)
	# Et sur la bouche de pierre, mur fermé : de gauche à droite, puis tout droit dans le vide par la façade.
	for devant: bool in [false, true]:
		var a := n.to_global(Vector3(0, 22, -12) if devant else Vector3(-4, 22, -2.2))
		var d := n.basis * (Vector3.BACK if devant else Vector3.RIGHT)
		h.position = a
		h.velocity = Vector3.ZERO
		await images(70)
		var depart := _dedans(k)
		await _pousse_jusque(d, func() -> bool: return _dedans(k).z > 3.0 if devant else _dedans(k).x > 5.0, 300)
		verifie(depart.y > 6.5 and not m.passages.lieux[k].ouvert and (_dedans(k).z > 3.0 if devant else _dedans(k).x > 5.0), "%s : rien d'invisible au-dessus de la bouche, %s (%s → %s)" % [nom, "par la façade" if devant else "de gauche à droite", depart, _dedans(k)])


## Casse le mur d'un vrai coup, entre à pied dans la grotte, la finit d'office (les robots de grottes.gd la jouent) et ressort.
func _entre(k: int) -> void:
	var m := monde()
	var h := m.heros
	var l := m.passages.lieux[k]
	var nom: String = Passages.LIEUX[k].nom
	_devant_passage(k)
	h.fige = false
	h.vie = 100.0
	h.panne.arrete()
	await images(20)
	await coup()
	await images(40)
	verifie(l.ouvert, "%s : un coup l'ouvre" % nom)
	m.camera.lacet = Passages.LIEUX[k].cap
	h.entree = Vector2(0, -1)
	for i in 400:
		if monde() != m and monde().en_jeu:
			break
		if monde() == m:
			h.entree = Vector2(0, -1)  # À chaque image : l'écran de commande le remet à zéro.
		await images(1)
	var g := monde() as Grotte
	verifie(g != null and g.rang == k, "%s : il entre à pied dans la grotte (%s)" % [nom, "" if g else str(_dedans(k))])
	if g == null:
		return
	await images(20)
	g._sur_reussite()
	g._prend()
	await images(70)
	principal._voyage("monde")
	for i in 400:
		if monde() != g and monde().en_jeu:
			break
		await images(1)
	await images(90)
	_calme()
	verifie(monde().passages.lieux[k].pris and monde().heros.position.distance_to(monde().passages.lieux[k].noeud.position) < 14.0, "%s : il ressort devant, le trésor en poche (%s)" % [nom, _dedans(k)])


## Les limites des zones, vues par une caméra libre et sans interface.
func captures_abords() -> void:
	RenderingServer.render_loop_enabled = false  # Rapide, mais il faut garder --fixed-fps 60.
	await images(60)
	_calme()
	var m := monde()
	m.commence(1)
	principal.interface._menu.visible = false
	principal.interface._hud.visible = false
	await images(60)
	var cam := Camera3D.new()
	cam.fov = 62.0
	cam.far = 1500.0
	add_child(cam)
	cam.make_current()
	var vue := func(nom: String, de: Vector3, vers: Vector3) -> void:
		m.heros.position = au_sol(de.x, de.z) + Vector3.UP * 0.2
		m.heros.visible = false
		de.y += m.hauteur(de.x, de.z)
		await images(12)
		cam.look_at_from_position(de, vers)
		cam.make_current()
		await photo(nom)
		print("%s : %d triangles, %d appels de dessin" % [nom, RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME)])
	for k in 5:
		var n: Node3D = m.passages.lieux[k].noeud
		await vue.call("abords-%d" % (k + 1), n.to_global(Vector3(5.0 if k == 2 else 9.0, 5.5, 13.0 if k == 2 else 21.0)), n.to_global(Vector3(0, 3.6, 0)))
		await vue.call("abords-haut-%d" % (k + 1), n.to_global(Vector3(6, 24, 24)), n.to_global(Vector3(0, 0, -14)))
		await vue.call("abords-cote-%d" % (k + 1), n.to_global(Vector3(-34, 9, 4)), n.to_global(Vector3(0, 5.0, -16)))
	cam.queue_free()
	RenderingServer.render_loop_enabled = true


func captures_passages() -> void:
	RenderingServer.render_loop_enabled = false
	Jeu.cles.clear()
	var ui: Interface = principal.interface
	await images(60)
	ui._menu.visible = false
	ui._hud.visible = true
	_calme()
	var m := monde()
	m.commence(1)
	await images(500)
	for k in 5:
		ui._messages.clear()
		_devant_passage(k, 7.0)
		m.camera.tangage = -0.1
		m.passages.lieux[k].annonce = false
		await images(150)  # Le temps que passe le message du passage d'avant.
		await photo("passage-%d" % (k + 1))
	_devant_passage(1)
	await images(20)
	await coup()
	await images(17)
	await photo("passage-rebond")
	await images(160)
	ui.pause()
	ui._popup_passages()
	await images(40)
	await photo("passages-liste")
	ui._reprend()
	await images(30)
	Jeu.cles = {"griffe": true, "couleur": true}
	_devant_passage(0, 7.0)
	await images(15)
	m.passages.ouvre(0)
	await images(9)
	await photo("passage-ouvert")
	await images(170)
	await photo("passage-entree")
	Jeu.cles.clear()
	RenderingServer.render_loop_enabled = true



func chats() -> void:
	principal.interface._lance(8)
	await images(30)
	var m := monde()
	var h := m.heros
	verifie(not m._chats.is_empty() and m._chats.size() + 1 == m.chats_total, "%d chatons à sauver, dont un au fond d'une grotte" % m.chats_total)
	var robes := {}
	for c in m._chats:
		robes[(c.noeud as Chaton).robe] = true
	verifie(robes.size() == 3 and not robes.has(Chaton.Robe.CHOUQUETTE), "trois robes différentes, et une seule Chouquette")
	var c: Dictionary = m._chats[0]
	var n: Chaton = c.noeud
	h.position = au_sol(n.position.x + 12.0, n.position.z + 14.0)
	await images(200)
	var vers := h.position - n.position
	verifie(absf(angle_difference(n.rotation.y, atan2(-vers.x, -vers.z))) < 0.15, "perché, il se tourne vers le héros")
	var haut := 0.0
	for i in 240:
		await images(1)
		haut = maxf(haut, (n._os.patted as Node3D).rotation.z)
	verifie(haut > 1.8 and not n.ombrelle.visible, "et lui fait signe de la patte")
	c.batiment.restants = 0
	await images(3)
	verifie(n.pose == Chaton.Pose.CHUTE and n.ombrelle.visible, "son toit cassé, il ouvre son ombrelle")
	for i in 1500:
		if c.sauve:
			break
		await images(1)
	verifie(c.sauve and n.pose == Chaton.Pose.JOIE and not n.ombrelle.visible, "et fait la fête en bas")
	verifie(absf(n.position.y - m.sol_sous(n.position)) < 0.05, "les pattes au sol")
	var chou := Chaton.cree(Chaton.Robe.CHOUQUETTE)
	m.add_child(chou)
	verifie(chou._os.corps.get_child_count() == 1 and n._os.corps.get_child_count() == 0, "seule Chouquette a un grelot et du sucre")


func captures_chats() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(8)
	await images(60)
	var m := monde()
	var h := m.heros
	m.en_jeu = true
	m.sans_arret = true
	principal.interface.visible = false
	principal.interface.set_process(false)
	m.camera.set_process(false)
	_rue_vide()
	await place(9, -100, Vector3(0, 0, -1), 8)
	for o: Objet in m.objets:
		o.visible = false
	var tous: Array[Chaton] = []
	var poses := [Chaton.Pose.ASSIS, Chaton.Pose.ASSIS, Chaton.Pose.ASSIS, Chaton.Pose.ASSIS, Chaton.Pose.CHUTE, Chaton.Pose.JOIE]
	for k in 6:
		var n := Chaton.cree(([0, 1, 2, 3, 1, 0] as Array)[k] as Chaton.Robe)
		m.add_child(n)
		n.position = au_sol(-4.4 + 1.15 * k, -108) + Vector3.UP * (0.6 if k == 4 else -0.08)
		n.rotation.y = PI
		n.regarde = m.camera
		n.pose = poses[k]
		tous.append(n)
	m.camera.fov = 50
	m.camera.position = au_sol(-1.5, -103.9) + Vector3.UP * 1.5
	m.camera.look_at(au_sol(-1.5, -108) + Vector3.UP * 0.75)
	await images(33)
	await photo("chats")
	m.camera.position = tous[3].position + Vector3(-0.4, 0.95, 1.5)
	m.camera.look_at(tous[3].position + Vector3.UP * 0.55)
	await images(20)
	await photo("chouquette")
	m.camera.position = tous[3].position + Vector3(0.7, 1.1, -1.5)
	m.camera.look_at(tous[3].position + Vector3.UP * 0.5)
	await photo("/tmp/vues/chouquette-dos")
	h.tourne_vers(Vector3(0, 0, 1))
	tous[3].pose = Chaton.Pose.PORTE
	h.position = au_sol(0, -100)
	await images(60)
	var haut := 2.35 * Puissance.echelle(m.niveau)
	tous[3].scale = Vector3.ONE * 0.85
	tous[3].position = h.vue() + Vector3.UP * haut
	tous[3].rotation = Vector3(0, h._cap, 0)
	m.camera.position = h.position + Vector3(-1.2, 2.3, 4.2)
	m.camera.look_at(h.position + Vector3.UP * 2.1)
	await images(20)
	await photo("/tmp/vues/chouquette-portee")


# --- Les quêtes -----------------------------------------------------------------------

func _entrer(vide := true) -> Monde:
	var ui: Interface = principal.interface
	ui.demarre(1)
	var m := monde()
	m.sans_arret = true
	m._renfort = 9999.0
	if vide:
		for e: Ennemi in m.ennemis.duplicate():
			m.retire_ennemi(e)
	return m


func _touche_ecran(p: Vector2) -> void:
	for appuye: bool in [true, false]:
		var e := InputEventScreenTouch.new()
		e.index = 3
		e.position = p
		e.pressed = appuye
		principal.interface._input(e)


func quetes() -> void:
	for c: String in [VillageChutt.CLE, "chutt_payee"]:
		Jeu.cles.erase(c)
	var ui: Interface = principal.interface
	var m := _entrer()
	var qs := m.quetes
	m.machine.set_physics_process(false)
	await images(30)
	verifie(qs.liste.size() == 12 + Passages.LIEUX.size(), "%d petites quêtes au catalogue" % qs.liste.size())
	verifie(qs.suivie == null and qs.en_vue() == null, "au départ, la grande quête est suivie")
	var caisses := qs.trouve("caisses")
	verifie(caisses.etat == Quete.Etat.PROPOSEE and qs._signes[caisses].visible, "Paulette attend, avec son point d'exclamation")
	verifie(qs.trouve("livreur").etat == Quete.Etat.EN_COURS and qs.trouve("artifice").etat == Quete.Etat.CACHEE, "certaines commencent seules, d'autres restent cachées")
	verifie(qs.trouve("camps").etat == Quete.Etat.CACHEE, "les camps attendent qu'il voie la plaine")
	# Elle parle, il accepte.
	verifie(qs.proche() == null, "personne à qui parler au départ")
	m.heros.position = au_sol(5.5, -5.5)
	await images(40)
	verifie(qs.proche() == caisses, "à côté de Paulette, on peut parler")
	_touche_ecran(ui.quetes._boite_parler().get_center())
	await images(5)
	verifie(get_tree().paused and ui._popup != null, "le bouton PARLER ouvre sa demande")
	(ui._popup.find_children("*", "Button", true, false)[0] as Button).pressed.emit()
	await images(30)
	verifie(not get_tree().paused and caisses.etat == Quete.Etat.EN_COURS and qs.suivie == caisses, "acceptée, donc suivie")
	var but: Variant = caisses.but()
	verifie(but is Vector3 and but.distance_to(m.heros.position) < 60.0, "la flèche mène à une caisse")
	var cible := m.cible
	m._maj_objectif()
	verifie(m.cible == cible, "la grande quête garde sa cible")
	# Elle avance, puis paie.
	m.casse.compte("caisse", Casse.Camp.NORMA, 5, Vector3.ZERO)
	verifie(caisses.objectif() == "Casse les caisses de NORMA (5/8)", "le compteur suit : " + caisses.objectif())
	m.casse.compte("caisse", Casse.Camp.NORMA, 5, Vector3.ZERO, false)
	verifie(caisses.compte(0) == 5, "ce que cassent les ennemis ne compte pas")
	m.casse.compte("caisse", Casse.Camp.NORMA, 4, Vector3.ZERO)
	await images(30)
	verifie(caisses.rang == 1 and caisses.but() is Vector3, "deuxième étape : les baraques")
	var avant := m.pieces
	for b in m.batiments.filter(func(x: Batiment) -> bool: return x.nom == "la baraque de NORMA").slice(0, 2):
		b.detruit = true
	await images(30)
	verifie(caisses.etat == Quete.Etat.FINIE and m.pieces == avant + 40, "finie : 40 pièces")
	verifie(qs.suivie == null, "la flèche revient à la grande quête")
	await images(30)
	verifie(m.pieces == avant + 40, "payée une seule fois")
	# Chatons.
	var minous := qs.trouve("chatons")
	m.heros.position = au_sol(-6.5, -41.5)
	await images(20)
	qs.accepte(qs.proche())
	verifie(minous.etat == Quete.Etat.EN_COURS and minous.but() is Vector3, "Simone envoie vers un chaton")
	m.chats_sauves = m.chats_total
	await images(30)
	verifie(minous.etat == Quete.Etat.FINIE, "tous sauvés, deux étapes d'un coup")
	# Mont Bobo : par le col, et l'étape franchie le reste.
	var vue := qs.trouve("sommet")
	m.heros.position = au_sol(6.5, -49.5)
	await images(20)
	qs.accepte(vue)
	var col: Vector3 = vue.but()
	verifie(absf(col.x - Montagne.X1) < 0.1 and absf(col.z - Montagne.PASSAGE) < 0.1, "la flèche passe d'abord par le col")
	verifie(vue.rang == 0, "parler à Yvonne ne suffit pas")
	m.heros.position = Vector3(Montagne.X1 + 3.0, m.hauteur(Montagne.X1 + 3.0, Montagne.PASSAGE), Montagne.PASSAGE)
	verifie(vue.but().distance_to(Montagne.SOMMET) < 1.0, "puis elle montre le sommet")
	m.heros.position = Montagne.SOMMET + Vector3.UP
	await images(20)
	verifie(vue.rang == 1, "au sommet, il faut revenir raconter")
	m.heros.position = au_sol(6.5, -49.5)
	var muscle := m.heros.carrure.points
	await images(20)
	verifie(vue.etat == Quete.Etat.FINIE and m.heros.carrure.points == muscle + 1, "Yvonne paie en muscle")
	# Livraisons : dans l'ordre qu'on veut.
	var livreur := qs.trouve("livreur")
	m.livraisons.finie.disconnect(ui.livraisons.bilan)
	m.livraisons.finie.emit({"fin": Livraisons.Fin.RATEE, "livraison": 0})
	await images(20)
	verifie(livreur.rang == 0, "une livraison ratée ne compte pas")
	for k: int in [1, 0]:
		m.livraisons.finie.emit({"fin": Livraisons.Fin.LIVREE, "livraison": k})
		await images(20)
	verifie(livreur.rang == 3, "deux colis livrés, reste le cadeau : " + livreur.objectif())
	# Passages.
	var jardin := qs.trouve("passage0")
	_devant_passage(0, 6.0)
	m.temps = 5.0
	await images(60)
	verifie(jardin.etat == Quete.Etat.EN_COURS and jardin.objectif().begins_with("Prends des muscles"), "un mur vu devient une quête : " + jardin.objectif())
	verifie(jardin.but() == null, "rien à montrer tant qu'il manque de force")
	qs.suis(jardin)
	verifie(ui.quetes.fleche(), "la flèche de la grande quête se tait")
	m.passages.ouvre(0)
	await images(30)
	verifie(jardin.rang == 2 and jardin.but() is Vector3, "ouvert : il reste le cadeau")
	m.passages.lieux[0].pris = true
	await images(20)
	verifie(jardin.etat == Quete.Etat.FINIE, "cadeau pris, quête finie")
	# Une quête ajoutée par un autre fichier, en pleine partie.
	var etat := {"n": 0}
	qs.ajoute(Quete.new("essai", "Essai", "Pour voir.").etape("Compte", func() -> int: return etat.n, 2).donne({"pieces": 3}))
	await images(20)
	verifie(qs.trouve("essai").etat == Quete.Etat.EN_COURS and qs.neuves() > 0, "une quête ajoutée apparaît toute seule")
	etat.n = 9
	await images(20)
	verifie(qs.trouve("essai").etat == Quete.Etat.FINIE, "et se termine")
	m.temps = 50.0
	Jeu.cles[VillageChutt.CLE] = true
	await images(20)
	verifie(qs.trouve("chutt").etat == Quete.Etat.FINIE and Jeu.cles.has("chutt_payee"), "Chutt libéré est payé au retour, une seule fois")
	# Camps de NORMA.
	var camps_ := qs.trouve("camps")
	m.heros.position = au_sol(Plaine.X0 + 20.0, Plaine.PASSAGE)
	await images(20)
	verifie(camps_.but() == m.camps.prochain().position, "dans la plaine, la flèche mène au camp le plus proche")
	for c in m.camps.liste:
		c.etat = Camp.Etat.LIBRE
	await images(20)
	verifie(camps_.etat == Quete.Etat.FINIE, "trois camps libérés, quête finie")
	# Le carnet.
	m.heros.position = au_sol(0, -14)
	await images(10)
	_touche_ecran(ui.quetes._bandeau.get_center())
	await images(30)
	verifie(ui._popup != null and get_tree().paused and qs.neuves() == 0, "toucher le bandeau ouvre le carnet")
	var suivre := ui._popup.find_children("*", "Button", true, false).filter(func(b: Button) -> bool: return b.text == "Suivre")
	verifie(suivre.size() >= 2, "d'autres quêtes à suivre encore : le livreur d'abord, les courses (%d)" % suivre.size())
	suivre[0].pressed.emit()
	await images(20)
	verifie(qs.suivie == livreur and not get_tree().paused, "on choisit la quête suivie")
	var e := m.grande_quete()
	verifie(e.etapes.size() == 7 and not e.etapes[0][1], "la grande quête a ses sept étapes")
	# Les modes à part n'ont que la leur.
	ui._quitte()
	await images(120)
	ui.demarre(-3)
	await images(30)
	m = monde()
	verifie(m.mission != null and not m.quetes.ouvertes() and m.grande_quete().nom == "Rendez-nous Chouquette", "pendant la mission, seulement la mission")
	verifie(m.quetes.liste[0].etat == Quete.Etat.CACHEE, "et les petites quêtes attendent")
	_passe_film()  # On ne quitte pas une cinématique en route.
	await images(30)
	ui._quitte()
	await images(120)
	ui.demarre(-35)
	await images(30)
	m = monde()
	for c: String in [VillageChutt.CLE, "chutt_payee"]:
		Jeu.cles.erase(c)
	verifie(m is VilleGrise and m.quetes.liste.is_empty() and m.grande_quete().etapes.size() == 4, "Morneville a sa propre grande quête")


func captures_quetes() -> void:
	RenderingServer.render_loop_enabled = false
	var ui: Interface = principal.interface
	var m := _entrer()
	ui._menu.visible = false
	var qs := m.quetes
	await images(60)
	m.heros.position = au_sol(3.0, -4.4)
	m.heros.tourne_vers(Vector3(0.4, 0, -1))
	m.camera.lacet = -0.35
	await images(200)
	await photo("quete-parler")
	ui.quetes.parle()
	await images(200)
	await photo("quete-demande")
	ui._reprend()
	qs.accepte(qs.trouve("caisses"))
	m.casse.compte("caisse", Casse.Camp.NORMA, 3, Vector3.ZERO)
	m.heros.position = au_sol(-1, -7)  # Loin du lit de camp, qui boucherait la vue.
	m.camera.lacet = 0.0
	m.temps = 5.0
	await images(150)
	await photo("quete-suivie")
	qs.trouve("sommet").etat = Quete.Etat.FINIE
	qs.trouve("chatons").etat = Quete.Etat.EN_COURS
	m.chats_sauves = 1
	ui.quetes.ouvre()
	await images(60)
	await photo("quete-carnet")
	ui._reprend()
	m.casse.compte("caisse", Casse.Camp.NORMA, 5, Vector3.ZERO)
	for b in m.batiments.filter(func(x: Batiment) -> bool: return x.nom == "la baraque de NORMA").slice(0, 2):
		b.detruit = true
	await images(55)
	await photo("quete-finie")
	qs.suis(null)
	await images(200)
	await photo("quete-grande")
	ui.pause()
	await images(40)
	await photo("pause")
	RenderingServer.render_loop_enabled = true
# --- Chutt, le village qui chuchote ----------------------------------------------

func _va_a_chutt() -> VillageChutt:
	principal.interface._menu.visible = false
	principal.interface._touches = true
	principal.interface.demarre(-4)
	await images(12)
	var v: VillageChutt = principal.monde
	v.sans_arret = true
	return v


## Se place devant un point, à `loin` mètres, et le regarde.
func _face_a(p: Vector3, loin: float, de := Vector3.BACK) -> void:
	var ici := p + de.normalized() * loin
	ici.y = monde().hauteur(ici.x, ici.z) + 0.1
	_met(ici, -de.normalized())


func _attend_cloche(v: VillageChutt) -> void:
	while v.cloche < 2.5:
		await images(1)


func chutt() -> void:
	Jeu.cles.erase(VillageChutt.CLE)
	var v := await _va_a_chutt()
	var h := v.heros
	verifie(_scene_ouverte() != null and h.fige, "Philomène nous accueille")
	await _lis()
	await images(5)
	verifie(v.etape == VillageChutt.E.CORNETS and is_instance_valid(v._oreiller) and Jeu.sourdine == 1.0, "la masse est dans son oreiller, et le son est en sourdine")
	verifie(h.carrure.points == 0 and v.niveau == VillageChutt.NIVEAU and h._arme_actuelle == Puissance.Arme.MASSE, "on arrive avec la masse, muscles déjà placés")
	for b in v.batiments:
		if not b.non_soutenus().is_empty():
			verifie(false, "bâtiment stable au départ : %s" % b.position)
	for c in v.cornets:
		verifie(c.position.y < 3.0 and v.batiments.all(func(b: Batiment) -> bool: return not b.boite_englobante().grow(0.4).has_point(c.position + Vector3.UP)), "le cornet est posé dans la rue, pas dans un mur")
	# Le bruit : il monte aux coups, redescend en silence, et la cloche le couvre.
	v.cloche = 0.0
	v.cloche_t = 11.0
	v.fait_du_bruit(VillageChutt.BRUIT_COUP, h.position)
	var haut := v.bruit
	await images(120)
	verifie(haut > 10.0 and v.bruit < haut, "un coup s'entend, le silence l'efface (%.0f puis %.0f)" % [haut, v.bruit])
	v.bruit = 0.0
	v.cloche = 4.0
	v._dongs = 0
	v.fait_du_bruit(80.0, h.position)
	verifie(v.bruit == 0.0 and v.couvert(), "pendant la cloche, rien ne s'entend")
	await images(300)
	verifie(v.cloche <= 0.0, "la cloche finit par se taire")
	v.cloche_t = 11.0
	h.turbo = true
	h.entree = Vector2(0, -1)
	await images(80)
	verifie(v.bruit > 5.0, "sprinter s'entend (%.0f)" % v.bruit)
	h.turbo = false
	h.entree = Vector2.ZERO
	# Le réveil.
	v.cloche_t = 60.0
	var ennemis := v.ennemis.size()
	v.fait_du_bruit(100.0, h.position)
	await images(150)
	verifie(v.reveils == 1 and v._mangees.size() == 1 and v.ennemis.size() > ennemis, "trop de bruit : une couleur mangée, et des automates viennent voir")
	var m := v._mangees[0]
	var c0: Color = m.couleurs[0]
	verifie(c0.s < 0.1, "la maison est devenue grise (saturation %.2f)" % c0.s)
	_vire_ennemis()
	# Casser le clocher ne bloque pas l'histoire.
	v.clocher.ecroule(Vector3.RIGHT)
	await images(10)
	verifie(not v._clochette.visible, "sans clocher, plus de cloche")
	# Le combat : le bruit sert enfin à quelque chose.
	v._passe(VillageChutt.E.OREILLE)
	await images(80)
	verifie(Jeu.sourdine == 0.0 and not is_instance_valid(v._oreiller) and v.oreille.active, "oreiller arraché, le son revient")
	_met(au_sol(0, -84), Vector3.FORWARD)
	h.vie = Heros.VIE_MAX
	var touche := false
	for i in 420:
		await images(1)
		touche = touche or h.vie < 95.0
	verifie(touche, "immobile, on prend les « CHUT ! » de l'Oreille (vie %.0f)" % h.vie)
	h.vie = Heros.VIE_MAX
	v.bruit = 0.0
	for k in 12:
		v.fait_du_bruit(VillageChutt.BRUIT_COUP, h.position)
	verifie(v.oreille.sourde > 0.0, "assez de vacarme, et elle devient sourde")
	var avant := v.oreille.vie
	v.oreille.encaisse(v.oreille.global_position + Vector3.UP, 2.0, 1.0)
	verifie(is_equal_approx(avant - v.oreille.vie, 3.0 / Oreille.COUPS), "sourde, elle souffre trois fois plus")
	# Le portrait : rien ne le touche, à aucun moment.
	_face_a(v._portrait.position, 2.6)
	await images(10)
	v._rate_le_portrait(Vector3.FORWARD)
	verifie(v.rates == 0 and not v._portrait_tombe, "avant l'heure, il rate le portrait sans le commenter")
	for p: Vector3 in [Vector3(200, 0, 0), Vector3(-200, 0, 0), Vector3(0, 0, 200), Vector3(0, 0, -400)]:
		var q := v.borne(Vector3.ZERO, p)
		verifie(absf(q.x) <= VillageChutt.COTE and q.z >= VillageChutt.NORD and q.z <= Monde.DEBUT_Z, "on ne sort pas du village")
	principal._recommencer()
	await images(30)
	verifie(Jeu.sourdine == 0.0, "de retour au menu, le son est normal")


## Le robot tape, en silence s'il le faut : il attend la cloche dès que la jauge monte.
func _tape_chutt(v: VillageChutt, but: Callable, ou: Callable, tours := 160) -> bool:
	for k in tours:
		if _scene_ouverte():
			await _lis()
		if but.call():
			return true
		if v.discret():
			while not v.couvert() and v.bruit > 55.0:
				await images(3)
		ou.call()
		await images(3)
		await coup()
		await images(24)
	return but.call()


func chutt_partie() -> void:
	Jeu.cles.erase(VillageChutt.CLE)
	var v := await _va_a_chutt()
	var h := v.heros
	await _lis()
	verifie(await _tape_chutt(v, func() -> bool: return v.etape == VillageChutt.E.CENTRAUX, func() -> void:
		if v.cible:
			_face_a(v.cible.global_position, 2.0)), "les quatre cornets cassés")
	print("        réveils après les cornets : %d, à %.0f s" % [v.reveils, v.temps])
	verifie(v.reveils == 0, "en faisant attention, on n'est jamais entendu")
	h.fauche_sens = 1
	verifie(await _tape_chutt(v, func() -> bool: return v.etape == VillageChutt.E.HORLOGE, func() -> void:
		h.fauche_sens = 1
		if v.cible is Batiment:
			_face_a(v.cible.global_position, 5.2)), "les deux centraux tombent")
	h.fauche_sens = 0
	print("        réveils après les centraux : %d, à %.0f s, niveau %d" % [v.reveils, v.temps, v.niveau])
	_face_a(v._reperes.horloge.position, 3.5)
	await images(30)
	verifie(_scene_ouverte() != null, "Philomène montre l'horloge de pépé")
	await _lis()
	verifie(v.etape == VillageChutt.E.BUTTE, "la butte est le prochain but")
	_face_a(v.oreille.position, 14.0)
	await images(30)
	verifie(_scene_ouverte() != null, "le Dormeur se découvre")
	await _lis(1)
	verifie(v.etape == VillageChutt.E.OREILLE, "le combat commence")
	var debut := v.temps
	var sourde := [0]
	var etait := [false]
	verifie(await _tape_chutt(v, func() -> bool:
		if v.oreille.sourde > 0.0 and not etait[0]:
			sourde[0] += 1
		etait[0] = v.oreille.sourde > 0.0
		return v.etape >= VillageChutt.E.PORTRAIT, func() -> void:
		if v.oreille.active:
			_face_a(v.oreille.position, 4.2)
		h.vie = Heros.VIE_MAX, 120), "l'Oreille tombe (rendue sourde %d fois, en %.0f s)" % [sourde[0], v.temps - debut])
	verifie(sourde[0] >= 1, "le vacarme l'a rendue sourde")
	verifie(await _tape_chutt(v, func() -> bool: return v.rates >= 3, func() -> void: _face_a(v._portrait.position, 2.4), 30), "Ibrek rate trois fois le portrait")
	for i in 900:
		await images(1)
		if _scene_ouverte():
			break
	verifie(v._portrait_tombe and _scene_ouverte() != null, "une poule règle la question, puis Philomène parle")
	var fini := [false]
	v.village_sauve.connect(func() -> void: fini[0] = true)
	await _lis()
	await images(700)
	verifie(v.grande_quete().etapes.all(func(e: Array) -> bool: return e[1]), "le carnet coche toutes les étapes")
	verifie(fini[0] and v.libre and Jeu.cles.has(VillageChutt.CLE), "le village est libre, et le jeu s'en souvient")
	var rouge := 0
	for i: int in v._toits[v.maisons[0]]:
		rouge += int(v.maisons[0].couleurs[i].s > 0.5)
	verifie(rouge > 0, "les toits ont retrouvé leur rouge")
	verifie(principal.interface._popup != null, "le bilan s'affiche")
	print("        durée du robot, sans les dialogues : %.0f s, réveils : %d, niveau %d" % [v.temps, v.reveils, v.niveau])


func captures_chutt() -> void:
	RenderingServer.render_loop_enabled = false
	await images(90)
	await photo("menu")
	var v := await _va_a_chutt()
	var h := v.heros
	var ui: Interface = principal.interface
	await images(95)
	await photo("/tmp/vues/chutt-d0")
	_scene_ouverte().avance()
	_scene_ouverte().avance()
	await images(95)
	await photo("chutt-ardoise")
	await _lis()
	_met(au_sol(0.5, 3), Vector3.FORWARD)
	await images(230)
	await photo("chutt-rue")
	await _compte_image("la rue de Chutt")
	_met(au_sol(3.2, -9.5), Vector3(0.55, 0, -1).normalized())
	v.cloche_t = 0.1
	v._dongs = 0
	await images(16)
	await coup(3)
	await images(16)
	await photo("chutt-cloche")
	ui._hud.visible = false
	await _vue_ville("chutt-village", Vector3(24, 24, 18), Vector3(-2, 0, -42))
	v.camera._film = {}
	v.camera._film_k = 0.0
	ui._hud.visible = true
	_met(au_sol(-2, -14), Vector3.FORWARD)
	await images(290)
	v.cloche_t = 30.0
	v.fait_du_bruit(100.0, h.position)
	await images(75)
	await photo("chutt-reveil")
	_vire_ennemis()
	v._joue("chutt_horloge", func() -> void: pass)
	await images(20)
	for k in 5:
		_scene_ouverte().avance()
		_scene_ouverte().avance()
		await images(12)
	await images(90)
	await photo("chutt-horloge")
	await _lis()
	_met(au_sol(PLACE_VUE_HORLOGE.x, PLACE_VUE_HORLOGE.y), Vector3(-0.9, 0, -0.3).normalized())
	await images(60)
	await photo("/tmp/vues/chutt-horloge-3d")
	v._passe(VillageChutt.E.BUTTE)
	v._attend = true
	_met(au_sol(0, -82), Vector3.FORWARD)
	v.camera.tangage = 0.1
	await images(60)
	await photo("/tmp/vues/chutt-butte")
	v._attend = false
	v._passe(VillageChutt.E.OREILLE)
	await images(230)
	_met(au_sol(-1.5, -90), Vector3(0.12, 0, -1).normalized())
	v.camera.tangage = 0.12
	v.bruit = 64.0
	v.oreille._attaque = 1.0
	await images(24)
	await photo("chutt-oreille")
	h.vie = Heros.VIE_MAX
	v.oreille.vie = 0.01
	v.oreille.encaisse(v.oreille.global_position + Vector3.UP, 2.0, 1.0)
	await images(150)
	await photo("/tmp/vues/chutt-tombee")
	while not _scene_ouverte():
		await images(5)
	await _lis()
	_face_a(v._portrait.position, 3.0, v._portrait.basis.z)
	await images(30)
	await coup(3)
	await images(26)
	await photo("chutt-portrait")
	v.rates = 2
	await images(60)
	_face_a(v._portrait.position, 2.6, v._portrait.basis.z)
	await coup(3)
	await images(200)
	await photo("chutt-poule")
	while not _scene_ouverte():
		await images(5)
	for k in 2:
		_scene_ouverte().avance()
		_scene_ouverte().avance()
		await images(14)
	await images(30)
	await photo("chutt-chant")
	await _lis()
	await images(400)
	await photo("chutt-fin")
	await images(200)
	await photo("chutt-bilan")
	RenderingServer.render_loop_enabled = true


const PLACE_VUE_HORLOGE := Vector2(-2.6, -32.0)
# --- Les camps de NORMA ------------------------------------------------------------

## Le héros devant l'entrée du camp k, à `d` mètres de la clôture.
func _devant_camp(k: int, d: float) -> Camp:
	var m := monde()
	var c := m.camps.liste[k]
	var h := m.heros
	h.fige = false
	h.velocity = Vector3.ZERO
	h.position = c.ou(0.0, c.fiche.rayon + d) + Vector3.UP * 0.1
	var vers := (c.position - h.position).normalized()
	h.tourne_vers(vers)
	m.camera._cible = h.position + Vector3.UP * 2
	m.camera.lacet = atan2(-vers.x, -vers.z)
	m.camera.tangage = -0.16
	h.vie = 100.0
	return c


func _casse_camp(c: Camp) -> void:
	var m := monde()
	for b in c.batiments:
		m.frappe_zone(b.position + Vector3.UP * 3, 12.0, 99999.0, Vector3.LEFT * 4)
		await images(4)
	if c.debout(c.pompe):
		m.frappe_zone(c.position + Vector3.UP * 2, 4.0, 99999.0, Vector3.LEFT * 4)


func camps() -> void:
	principal.interface._lance(5)
	await images(60)
	_calme()
	var m := monde()
	var h := m.heros
	h.carrure.points = 0
	verifie(m.camps.liste.size() == 4 and m.camps.liberes() == 0, "quatre camps, aucun libéré")
	for k in 4:
		var c := m.camps.liste[k]
		var creux := 0.0
		for i in 24:
			for r: float in [0.3, 0.7, 1.0]:
				creux = maxf(creux, absf(c.ou(i * 15.0, (c.fiche.rayon + Camps.PLAT) * r).y - c.position.y))
		verifie(creux < 0.35, "%s : le sol est plat (%.2f m)" % [c.fiche.nom, creux])
		var libre := true
		for t: PackedVector2Array in [m.plaine.route_boucle, m.plaine._acces()] + Livraisons.traces():
			libre = libre and m.plaine._loin(c.fiche.centre, t, c.fiche.rayon + 5.0)
		for t: Vector3 in m.plaine.tremplins + m.plaine.boulons:
			libre = libre and Vector2(t.x, t.z).distance_to(c.fiche.centre) > c.fiche.rayon
		verifie(libre, "ni route, ni livraison, ni tremplin dedans")
		for a in c.batiments.size():
			for b in a:
				if c.batiments[a].boite_englobante().grow(0.8).intersects(c.batiments[b].boite_englobante()):
					verifie(false, "deux baraques se touchent")
			if c.batiments[a].boite_englobante().grow(4.0 * c.fiche.taille).has_point(c.position):
				verifie(false, "une baraque touche la pompe")
		verifie(c.batiments.all(func(b: Batiment) -> bool: return b.camp == Casse.Camp.NORMA), "tout y est à NORMA")
	# Premier camp : on s'approche sans bruit.
	var c := _devant_camp(0, 30.0)
	await images(90)
	verifie(m.ennemis.size() == c.fiche.gardes.size() and c.etat == Camp.Etat.CALME, "à 30 m : %d gardes, et personne ne l'a vu" % m.ennemis.size())
	await images(900)
	verifie(m.ennemis.all(func(e: Ennemi) -> bool: return e.position.distance_to(e.poste) < 9.0), "quinze secondes plus tard, ils sont toujours à leur poste")
	_devant_camp(0, -4.0)
	for i in 60:
		h.vie = 100.0
		await images(1)
	verifie(c.etat == Camp.Etat.REPERE, "à l'entrée, il est repéré")
	for i in 330:
		h.vie = 100.0
		await images(1)
	verifie(c.etat == Camp.Etat.SIRENE, "cinq secondes après, la sirène sonne")
	var avant := c._gardes.size()
	for i in 200:
		h.vie = 100.0
		await images(1)
	verifie(c.vagues == 1 and c._gardes.size() > avant, "des renforts tombent du ciel")
	m.frappe_zone(c.miradors[0].position + Vector3.UP * 2, 2.5, 999.0, Vector3.LEFT * 4)
	await images(5)
	verifie(c.sirenes() == 0 and c.etat == Camp.Etat.REPERE, "mirador cassé : la sirène se tait")
	for i in 900:
		h.vie = 100.0
		await images(1)
	verifie(c.vagues == 1, "et plus personne ne vient")
	var points := h.carrure.points
	await _casse_camp(c)
	await images(30)
	verifie(c.etat == Camp.Etat.LIBRE and m.camps.liberes() == 1 and h.carrure.points > points, "tout est cassé : camp libéré")
	await images(420)
	verifie(m.camps._zones[0].w > m.camps._zones[0].z, "la couleur est revenue jusqu'au bord")
	verifie(c.maisons.size() == 2 and c.maisons.all(func(b: Batiment) -> bool: return b.camp == Casse.Camp.VILLAGE and absf(b.position.y - c.position.y) < 0.05 and b.restants == b.total), "deux maisons ont poussé, entières et bien posées")
	verifie(c.gens.size() == 3 and m.reprises.points[-1].pos.distance_to(c.entree()) < 0.1, "trois habitants rentrent, et on peut reprendre ici")
	await images(900)
	verifie(c.gens.all(func(x: Habitant) -> bool: return x.but == Vector3.INF and x.position.distance_to(c.position) < c.fiche.rayon), "ils sont arrivés sur la place")
	verifie(m.voisinage.colere == 0.0 and m.voisinage.ardoise == 0, "rien ne lui est reproché")
	m.frappe_zone(c.maisons[0].position + Vector3.UP * 2, 8.0, 999.0, Vector3.LEFT * 4)
	await images(100)
	verifie(m.voisinage.colere > 10.0, "mais casser leurs maisons neuves les fâche")
	m.regle_figurines()
	verifie(m.habitants.size() == 10 + Contrees.HABITANTS.size(), "le réglage Figurines les remet aussi")
	# La sirène d'abord : personne n'entend rien.
	c = m.camps.liste[1]
	m.frappe_zone(c.miradors[0].position + Vector3.UP * 2, 2.5, 999.0, Vector3.LEFT * 4)
	_devant_camp(1, -4.0)
	for i in 600:
		h.vie = 100.0
		await images(1)
	verifie(c.etat == Camp.Etat.REPERE and c.vagues == 0, "sirène cassée d'avance : repéré, mais seul contre les gardes")
	h.position = au_sol(300, -190)
	await images(420)
	verifie(c.etat == Camp.Etat.CALME, "parti assez loin, le camp se rendort")
	await _tour_de_camp(1)
	# Le dernier, d'un seul coup énorme.
	c = _devant_camp(2, 10.0)
	await images(20)
	m.frappe_zone(c.position, 60.0, 99999.0, Vector3.UP * 4)
	await images(900)
	verifie(c.etat == Camp.Etat.LIBRE and c.maisons.size() == 4 and c.maisons.all(func(b: Batiment) -> bool: return b.restants == b.total), "rasé d'un coup : libéré, et les maisons neuves tiennent (%s)" % [c.maisons.map(func(b: Batiment) -> int: return b.total - b.restants)])
	principal._recommencer()
	await images(20)
	monde().commence_armee()
	await images(5)
	verifie(monde().camps.liste.is_empty() and monde().camps.proche() == null, "pas de camps pendant l'armée géante")


## La tour sur pilotis d'un camp : elle ne fait rien tant qu'on n'y touche pas, elle se défend dessous, et sortir donne la paix.
func _tour_de_camp(k: int) -> void:
	var m := monde()
	var h := m.heros
	var c := m.camps.liste[k]
	var f := c.defense
	var place := func(p: Vector3) -> void:
		h.position = p + Vector3.UP * 0.1
		h.velocity = Vector3.ZERO
	var pieds := f.pieds()
	verifie(pieds.x == pieds.y and pieds.y >= 9 and not f.fachee(), "la tour a ses %d pieds" % pieds.y)
	for g in c._gardes:  # Seul avec elle.
		if is_instance_valid(g.noeud):
			m.retire_ennemi(g.noeud)
	c._gardes.clear()
	var ici := Vector3(c.tour.position.x + 2.4, c.position.y, c.tour.position.z + 2.4)
	place.call(ici)
	for i in 200:
		h.vie = 100.0
		await images(1)
	verifie(f._n == 0, "sous la tour intacte, rien ne tombe")
	var i_pied := -1
	for j in c.tour.cases.size():
		if c.tour.cases[j].y == 0 and c.tour.vivants[j]:
			i_pied = j
			break
	m.frappe_zone(c.tour.global_position + c.tour.centre_local(i_pied), 1.2, 999.0, Vector3.LEFT)
	await images(5)
	verifie(f.pieds().x == pieds.y - 1 and f.fachee(), "un pied cassé sur %d : elle se fâche et tient debout" % pieds.y)
	h.vie = 100.0
	h.repit = 0.0
	var touche := false
	var annonce := false
	for i in 420:
		place.call(ici)
		annonce = annonce or m.zones.visibles().any(func(z: String) -> bool: return z.begins_with("colis"))
		touche = touche or h.vie < 99.0
		h.vie = 100.0
		await images(1)
	verifie(f._n >= 2 and annonce and touche, "%d colis en sept secondes, annoncés en rouge ; immobile dessous, il en prend un" % f._n)
	place.call(c.entree())
	await images(100)
	var n := f._n
	for i in 300:
		h.vie = 100.0
		await images(1)
	verifie(f._n == n and f._colis.is_empty(), "sorti de dessous, il a la paix")
	c.rendors()
	verifie(c.etat == Camp.Etat.CALME, "caché, le camp l'oublie")


## Un robot sans finesse : la sirène, puis les murs, puis la pompe, en tapant sur les gardes qui gênent.
func camp_partie() -> void:
	var seul := OS.get_environment("CAMP")  # CAMP=2 : seulement le troisième.
	for k in 3:
		if seul != "" and int(seul) != k:
			continue
		if k and seul == "":
			await principal._recommencer(false)
			await images(20)
		principal.interface._menu.visible = false
		principal.interface._hud.visible = true
		var m := monde()
		m.sans_arret = true
		m.commence(Camps.LIEUX[k].niveau)
		m.en_jeu = true
		await images(20)
		_calme()
		var c := _devant_camp(k, 12.0)
		var h := m.heros
		var i := 0
		var coince := 0
		var au_pied := 0  # Temps passé sous la tour, et réveils à cause d'elle.
		var pannes := 0
		var avant := 0
		var perdu := 0.0
		var vie := h.vie
		while c.etat != Camp.Etat.LIBRE and i < 60 * 420:
			i += 1
			if c.defense and c.defense.fachee():
				au_pied += 1
				pannes += m.reprises.reveils - avant
			avant = m.reprises.reveils
			perdu += maxf(0.0, vie - h.vie)
			vie = h.vie
			if h.carrure.points > 0:
				h.carrure.ajoute(h.carrure.points % 3)
				h.sculpte()
			var but := c.position
			if c.sirenes() > 0:
				but = c.miradors.filter(c.debout)[0].position
			else:
				var pres := INF
				for b in c.batiments:
					if not b.detruit:
						for j in range(0, b.cases.size(), 1 if b == c.tour else 3):
							var p := b.global_position + b.centre_local(j)
							if b.vivants[j] and b.cases[j].y == 0 and p.distance_to(h.position) < pres:
								pres = p.distance_to(h.position)
								but = p
			if h.position.distance_to(c.position) > c.fiche.rayon + 25.0:  # Réveillé plus loin : il revient.
				but = c.entree()
			for e in m.ennemis:
				if not e.vole and e.position.distance_to(h.position) < 5.0:
					but = e.position
			var d := but - h.position
			d.y = 0.0
			var u := d.normalized()
			coince = coince + 1 if d.length() > 3.5 and Vector2(h.velocity.x, h.velocity.z).length() < 0.6 else 0
			if coince > 40:
				u = u.rotated(Vector3.UP, 1.4 if (i / 200) % 2 else -1.4)
				if coince > 100:
					coince = 0
			m.camera.lacet = 0.0
			h.entree = Vector2(u.x, u.z) if d.length() > 2.2 else Vector2(u.x, u.z) * 0.15
			h.bouton_frappe = i % 40 < 14 and (d.length() < 5.0 or coince > 20)
			await images(1)
		h.bouton_frappe = false
		h.entree = Vector2.ZERO
		if c.etat != Camp.Etat.LIBRE:
			print("  le robot est en %s ; il reste %s" % [h.position - c.position, c.batiments.filter(func(b: Batiment) -> bool: return not b.detruit).map(func(b: Batiment) -> String: return "%s %d/%d" % [b.position - c.position, b.restants, b.total])])
		verifie(c.etat == Camp.Etat.LIBRE, "%s au niveau %d : libéré en %d s, %d réveils, %d renforts, fini au niveau %d (reste %d) ; tour : %d s, %d réveils, %d colis ; %d points de vie perdus en tout" % [c.fiche.nom, c.fiche.niveau, i / 60, m.reprises.reveils, c.vagues, m.niveau, c.reste(), au_pied / 60, pannes, c.defense._n if c.defense else 0, perdu])


func captures_camps() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(14)
	await images(60)
	_calme()
	var m := monde()
	var h := m.heros
	var ui: Interface = principal.interface
	h.carrure.points = 0
	h.competences.points = 0
	m._magasin_dit = true
	m.camps._dit = true
	for k in 3:
		var c := _devant_camp(k, 24.0)
		ui._messages.clear()
		m.camera.tangage = -0.1
		await images(40 if k == 0 else 190)
		_devant_camp(k, 24.0 if k else 20.0)
		await images(20)
		await photo("camp-%d" % (k + 1))
		print("  appels de dessin : %d, triangles : %d" % [RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME)])
	var c := _devant_camp(0, -3.0)
	for i in 480:
		h.vie = 100.0
		m.camera.lacet = atan2(c.position.x - h.position.x, c.position.z - h.position.z) + PI
		await images(1)
		if c.etat == Camp.Etat.SIRENE and c.vagues == 1 and c._compte < 9.6:
			break
	await photo("camp-sirene")
	_devant_camp(0, 9.0)
	await _casse_camp(c)
	for i in 400:
		if c.etat == Camp.Etat.LIBRE:
			break
		await images(1)
	for l: Array in [[80, "camp-vague"], [560, "camp-libre"]]:
		for i: int in l[0]:
			if i % 10 == 0:
				_devant_camp(0, 9.0 if l[1] == "camp-vague" else 13.0)
				m.camera.tangage = -0.2
			await images(1)
		await photo(l[1])
	# Sous les pilotis de L'usine à gris : les colis tombent, puis le dernier pied lâche.
	c = m.camps.liste[2]
	var tour := c.tour
	_devant_camp(2, 6.0)
	await images(60)
	await photo("camp-tour")
	var pied := func() -> int:
		for j in tour.cases.size():
			if tour.cases[j].y == 0 and tour.vivants[j]:
				return j
		return -1
	h.position = Vector3(tour.position.x + 2.4, c.position.y + 0.1, tour.position.z + 2.4)
	for k in 9:
		m.frappe_zone(tour.global_position + tour.centre_local(pied.call()), 1.2, 999.0, Vector3.LEFT)
		await images(4)
	for i in 400:
		h.vie = 100.0
		m.camera.lacet = 0.6
		m.camera.tangage = -0.3
		await images(1)
		if c.defense._colis.any(func(x: Dictionary) -> bool: return x.t > 0.85) and i > 150:
			break
	await photo("camp-tour-colis")
	h.position = c.entree()
	while c.defense.pieds().x > 0:
		m.frappe_zone(tour.global_position + tour.centre_local(pied.call()), 1.2, 999.0, Vector3.LEFT)
		await images(3)
	for i in 220:
		h.vie = 100.0
		if i % 10 == 0:
			_devant_camp(2, 16.0)
			m.camera.tangage = -0.08
		await images(1)
		if i in [60, 130, 219]:
			await photo("/tmp/s/chute-%d" % i if i != 130 else "camp-tour-chute")
	for x: float in [0.0, 60.0]:  # Pour comparer : le hameau et la ville.
		h.position = au_sol(0, -30.0 - 3.0 * x)
		m.camera.lacet = 0.0
		await images(40)
		await photo("/tmp/s/compare-%d" % x)
		print("  appels de dessin : %d, triangles : %d" % [RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME), RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME)])
	RenderingServer.render_loop_enabled = true


## Le terrain est dessiné une fois pour toutes : ce qu'on pose après coup l'a aplani sans qu'il se voie.
func _sol_a_jour() -> void:
	var s := monde().sol
	s._a_refaire.assign(range(Sol.COLONNES * Sol.RANGEES))
	s.redessine(Sol.COLONNES * Sol.RANGEES)


func captures_metiers(maisons := false) -> void:
	RenderingServer.render_loop_enabled = false  # À lancer avec --fixed-fps.
	principal.interface._lance(8)
	await images(60)
	var m := monde()
	m.en_jeu = true
	m.sans_arret = true
	principal.interface.visible = false
	principal.interface.set_process(false)
	m.camera.set_process(false)
	m.heros.position = au_sol(0, -100)
	m.camera.fov = 50
	if maisons:
		for quoi: String in Metiers.FICHES:
			if Metiers.FICHES[quoi].has("maison"):
				m.pose_metier(quoi, 30.0, -20.0, 0)
		_sol_a_jour()
	for b in m.batiments.duplicate():
		if b.metier == "" or b.principal or Metiers.FICHES[b.metier].has("maison") != maisons:
			continue
		var p: Array = [b.metier, 30.0, -20.0, 0] if maisons else Metiers.PLACES.filter(func(q: Array) -> bool: return q[0] == b.metier)[0]
		var e := Vector2(Metiers.emprise(b.metier, 0)) * Batiment.T
		var cap := Basis(Vector3.UP, p[3] * PI / 2)
		var c := au_sol(p[1], p[2])
		var haut := 0.0
		for x in m.batiments:  # Les voisins s'écartent pour la photo.
			x.visible = x == b or x.principal == b
			if x.visible:
				haut = maxf(haut, x.taille.y * Batiment.T)
		m.voisinage.visible = false
		for o: Objet in m.objets:
			o.visible = Vector2(o.position.x - c.x, o.position.z - c.z).length() < maxf(e.x, e.y) * 0.5 + 3.0 and o.quoi not in ["sapin", "arbre"]
		for v: Array in [["", 0.55, 1.0], ["-dos", 3.6, 1.1]]:
			m.camera.position = c + cap * Vector3(sin(v[1]), 0, cos(v[1])) * (maxf(e.x, haut * 1.5) * 1.05 + 5.0) * v[2] + Vector3.UP * (haut * 0.55 + 3.0)
			m.camera.look_at(c + Vector3.UP * haut * 0.42)
			await images(4)
			await photo((("maison-" if maisons else "metier-") if v[0] == "" else "/tmp/vues/") + b.metier + v[0])
	if maisons:  # Un hameau fait avec les neuf.
		for x in m.batiments:
			x.visible = false
		for o: Objet in m.objets:
			o.visible = o.quoi in ["lampadaire", "cloture"] or (absf(o.position.x) > 24.0 and o.quoi in ["sapin", "arbre"])
		for a: Array in [["chaumiere", -14, -12, 1], ["colombages", 11, -14, 3], ["chalet", -14, -29, 1], ["rangee", 11.5, -28, 3], ["moulin", -27, -21, 0], ["ferme", 17, -56, 0],
				["champignon", 26, -20, 3], ["villa", -15, -52, 1], ["pilotis", 27, -36, 3]]:
			m.pose_metier(a[0], a[1], a[2], a[3])
		_sol_a_jour()
		m.camera.position = au_sol(3, 12) + Vector3.UP * 13
		m.camera.look_at(au_sol(0, -26) + Vector3.UP * 3)
		await images(4)
		await photo("maisons-hameau")
		var cabane: Batiment = m.batiments[-1]
		for o: Objet in m.objets:
			o.visible = false
		m.camera.position = cabane.position + Vector3(20, 6, 9)
		m.camera.look_at(cabane.position + Vector3.UP * 4)
		cabane.fauche(cabane.position + Vector3(-6.4, 1.0, 0), Vector3(1, 0, 0), 14.0, 1.2, 999.0, 100000, 1, Vector3(8, 2, 0))
		await images(34)
		await photo("maison-chute")
		return
	# Et quand ils s'écroulent.
	for o: Objet in m.objets:
		o.visible = true
	for v: Array in [["eglise", "eglise", 50], ["centrale", "centrale", 88], ["commissariat", "enseigne", 24]]:
		for x in m.batiments:
			x.visible = x.metier == v[0]
		var b: Batiment = m.batiments.filter(func(x: Batiment) -> bool: return x.metier == v[0])[0]
		var vers := Vector3(0, 0, 1) if v[0] != "commissariat" else Vector3(-1, 0, 0)
		m.heros.position = b.position + vers * 30.0 + Vector3.UP * 0.1
		var haut := 30.0
		if v[0] == "commissariat":
			haut = 11.0
		m.camera.position = b.position + vers * haut * 1.45 + vers.cross(Vector3.UP) * -haut * 0.75 + Vector3.UP * haut * 0.5
		m.camera.look_at(b.position + Vector3.UP * haut * 0.32 + (Vector3(9, 0, -6) if v[0] == "centrale" else Vector3.ZERO))
		for x: Batiment in ([b] if v[0] == "eglise" else b.annexes.filter(func(y: Batiment) -> bool: return y.taille.y > 12)):
			x.fauche(x.position + Vector3(0, 1.0, x.taille.z * 0.5 * Batiment.T + 0.8), Vector3(0, 0, -1), 12.0, 1.2, 999.0, 100000, 1, Vector3(0, 2, -8))
		if v[0] == "commissariat":
			m.frappe_zone(b.position + vers * 5.4 + Vector3.UP * 5.0, 3.4, 999.0, vers * -5.0)
		await images(v[2])
		await photo("metier-chute-" + v[1])
		await images(400)


## Une tour sur pilotis tient jusqu'à son dernier pied, puis se couche. Ses gardes arrivent, une partie reprise s'en souvient.
func pilotis() -> void:
	principal.interface._lance(8)
	await images(40)
	var m := monde()
	m.en_jeu = true
	m.sans_arret = true
	m.heros.fige = true
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	var rang := 0
	for quoi: String in Metiers.FICHES:
		if not Metiers.FICHES[quoi].has("perchee"):
			continue
		var b := m.pose_metier(quoi, 170.0 + 60.0 * (rang % 2), -100.0 - 70.0 * (rang / 2), rang % 4)
		rang += 1
		await images(5)
		verifie(b.non_soutenus().is_empty() and b.nb_pieds() == b.pieds_debout(), "%s : %d pieds, %.0f m de haut, %d blocs, %d décors" % [b.nom, b.nb_pieds(), b.taille.y * Batiment.T, b.total, b.decors.size()])
		var suivi := []
		b.pied_casse.connect(func(r: int, _t: int) -> void: suivi.append(r))
		var a_cede := [false]
		b.cede.connect(func() -> void: a_cede[0] = true)
		var colonnes: Array = b.pilotis._colonnes.keys()
		var corps := b.restants - colonnes.size() * Perchees.PIEDS
		m.heros.position = b.position + Vector3(b.taille.x * 0.8 + 12.0, 0.2, 0)
		m.niveau = 12
		var pire := 0.0
		# Un coup de masse au ras du sol, à force maximale : il ne prend que les pieds à sa portée.
		var p0 := b.position + b.pilotis._place(colonnes[0])
		m.fauche_zone(p0 + Vector3(-1.4, 1.0, 0), Vector3(1, 0, 0), 2.6, 1.0, 999.0, 100000, 1, Vector3(8, 0, 0))
		await images(3)
		verifie(b.pieds_debout() >= b.nb_pieds() - 2 and b.pieds_debout() < b.nb_pieds() and b.restants >= corps, "un grand coup : %d pieds sur %d tiennent encore, rien n'est tombé" % [b.pieds_debout(), b.nb_pieds()])
		for k: Vector2i in colonnes:
			if b.pieds_debout() == 1:
				break
			if b.pilotis._debout.has(k):
				var t := Time.get_ticks_usec()
				m.frappe_zone(b.position + b.pilotis._place(k) + Vector3.UP, 0.4, 999.0, Vector3(4, 0, 0))
				await images(2)
				pire = maxf(pire, (Time.get_ticks_usec() - t) / 2000.0)
		await images(60)
		verifie(b.pieds_debout() == 1 and b.restants == corps + Perchees.PIEDS and not a_cede[0] and m.destruction.morceaux.is_empty(), "un seul pied : elle tient (penche de %.1f degrés, pire image %.0f ms)" % [rad_to_deg(b.basis.y.angle_to(Vector3.UP)), pire])
		verifie(m.ennemis.filter(func(e: Ennemi) -> bool: return not e.vole).size() >= 3, "%d gardes sont venus" % m.ennemis.size())
		var avant: Dictionary = bytes_to_var(var_to_bytes(b.sauve()))
		m.frappe_zone(b.position + b.pilotis._place(b.pilotis._debout.keys()[0]) + Vector3.UP, 0.4, 999.0, Vector3(4, 0, 0))
		await images(3)
		verifie(a_cede[0] and suivi.back() == 0 and b.pieds_debout() == 0 and b.restants == corps, "le dernier pied lâche : elle craque")
		var pendant: Dictionary = bytes_to_var(var_to_bytes(b.sauve()))
		await images(40)
		verifie(m.zones.visibles().any(func(c: String) -> bool: return c.begins_with("tour")), "la zone de chute est annoncée")
		m.heros.position = b.position + b.pilotis.vers * (b.taille.y * 0.4 * Batiment.T)
		m.heros.position.y = m.hauteur(m.heros.position.x, m.heros.position.z) + 0.1
		m.heros.vie = Heros.VIE_MAX
		m.heros.fige = false
		for e in m.ennemis.duplicate():
			m.retire_ennemi(e)
		pire = 0.0
		var duree := 0
		var vie: float = m.heros.vie
		for i in 1200:
			var t := Time.get_ticks_usec()
			await images(1)
			pire = maxf(pire, (Time.get_ticks_usec() - t) / 1000.0)
			vie = minf(vie, m.heros.vie)
			if i > 100 and m.destruction.morceaux.is_empty():
				duree = i
				break
		m.heros.fige = true
		verifie(b.detruit and b.restants == 0 and duree > 0, "elle se couche en %.1f s, pire image %.0f ms" % [duree / 60.0, pire])
		verifie(b.pilotis._touche and vie < Heros.VIE_MAX, "le héros resté dessous prend cher (reste %d)" % vie)
		for d: Array in [[avant, 1], [pendant, 0]]:
			var x := Metiers.construit(quoi, (rang - 1) % 4, m, RandomNumberGenerator.new())[0]
			x.position = b.position + Vector3.UP * 400.0
			m.add_child(x)
			x.finalise()
			x.charge(d[0])
			await images(3)
			verifie(x.pieds_debout() == d[1] and (x.restants > 0) == (d[1] > 0), "partie reprise : %d pied, %d blocs" % [x.pieds_debout(), x.restants])
			x.free()
	var calme := m.pose_metier("tour_guet", 170.0, -240.0, 0)
	calme.gardes = false
	await images(3)
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	m.frappe_zone(calme.position + calme.pilotis._place(calme.pilotis._colonnes.keys()[0]) + Vector3.UP, 0.4, 999.0, Vector3(4, 0, 0))
	await images(5)
	verifie(calme.pieds_debout() == 8 and m.ennemis.is_empty(), "gardes éteints : personne ne vient")
	m.frappe_zone(calme.position + Vector3.UP * 20.0, 6.0, 999.0, Vector3(4, 0, 0))
	await images(300)
	verifie(calme.pieds_debout() == 8 and calme.restants > 0 and not calme.pilotis.cede, "coupée en deux par le haut : le bas reste sur ses pieds (%d pieds, %d blocs)" % [calme.pieds_debout(), calme.restants])
	calme._abat(Vector3.RIGHT)
	await images(3)
	verifie(calme.pilotis.cede, "la vague de fin du monde balaie tous les pieds")
	await images(700)
	verifie(calme.detruit and calme.restants == 0, "et la tour tombe")
	await images(200)
	verifie(m.destruction.find_children("*", "Decor", true, false).is_empty(), "aucun décor ne traîne")


func captures_pilotis() -> void:
	principal.interface._lance(8)
	await images(40)
	var m := monde()
	m.en_jeu = false
	principal.interface.visible = false
	m.camera.set_physics_process(false)
	m.camera.set_process(false)
	m.camera.fov = 55
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for x in m.batiments:
		x.efface()
	for o: Objet in m.objets:
		o.queue_free()
	m.objets.clear()
	m.machine.visible = false
	m.voisinage.visible = false
	var attend := func(n: int) -> void:  # Sans dessiner entre deux photos. Il faut --fixed-fps.
		RenderingServer.render_loop_enabled = false
		await images(maxi(n - 5, 1))
		RenderingServer.render_loop_enabled = true
		await images(5)
	for quoi: String in Metiers.FICHES:
		if not Metiers.FICHES[quoi].has("perchee"):
			continue
		m.destruction.retire_gravats(au_sol(0, -30), 200.0)
		var b := m.pose_metier(quoi, 0.0, -30.0, 0)
		b.gardes = false
		_sol_a_jour()
		var haut := b.taille.y * Batiment.T
		var c := au_sol(0, -30)
		m.heros.position = au_sol(6, -30 + b.taille.z * 0.8 + 6.0)
		m.heros.visible = true
		m.camera.position = c + Vector3(0.55, 0, 0.83) * (haut * 0.95 + 8.0) + Vector3.UP * haut * 0.35
		m.camera.look_at(c + Vector3.UP * haut * 0.47)
		await images(4)
		await photo(quoi)
		m.camera.position = c + Vector3(b.taille.x * 0.8 + 5.0, 2.6, b.taille.z * 0.8 + 7.0)
		m.camera.look_at(c + Vector3(0, 5.0, 0))
		await images(4)
		await photo("%s-pieds" % quoi)
		m.en_jeu = true
		m.sans_arret = true
		for k: Vector2i in b.pilotis._colonnes.keys():
			m.frappe_zone(b.position + b.pilotis._place(k) + Vector3.UP, 0.4, 999.0, Vector3(4, 0, 0))
			await images(1)
		var d: Vector3 = b.pilotis.vers.cross(Vector3.UP)
		if d.dot(Vector3(0, 0, 1)) < 0.0:
			d = -d
		m.camera.position = c + d * (haut * 1.0 + 10.0) + b.pilotis.vers * haut * 0.35 + Vector3.UP * haut * 0.35
		m.camera.look_at(c + Vector3.UP * haut * 0.3 + b.pilotis.vers * haut * 0.3)
		await attend.call(60)
		await photo("/tmp/vues/%s-0" % quoi)
		await attend.call(130)
		await photo("%s-chute" % quoi)
		await attend.call(60)
		await photo("/tmp/vues/%s-2" % quoi)
		await attend.call(900)


## Les attractions à casser : chacune tient debout, puis fait son numéro. Une partie sauvegardée s'en souvient.
func attractions() -> void:
	principal.interface._lance(8)
	await images(40)
	var m := monde()
	m.en_jeu = true
	m.sans_arret = true
	m.heros.fige = true
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	var les := {}
	var rang := 0
	for quoi: String in Metiers.FICHES:
		if not Metiers.FICHES[quoi].has("surprise"):
			continue
		var b := m.pose_metier(quoi, 150.0 + 45.0 * (rang % 3), -85.0 - 60.0 * (rang / 3), rang % 4)
		les[quoi] = b
		rang += 1
		for x: Batiment in [b] + b.annexes:
			verifie(x.non_soutenus().is_empty(), "%s %s : %d blocs, %d décors, %d en l'air" % [quoi, x.taille, x.total, x.decors.size(), x.non_soutenus().size()])
	await images(10)
	for quoi: String in les:
		var b: Batiment = les[quoi]
		var s := b.surprise
		verifie(s != null and not s.faite, "%s : rien ne part tout seul" % quoi)
		var face := s.global_basis.z
		m.heros.position = b.position + face * 16.0
		m.heros.position.y = m.hauteur(m.heros.position.x, m.heros.position.z)
		var ailleurs: Array = m.objets.filter(func(o: Objet) -> bool: return o.quoi == "quille_geante" and o.position.distance_to(b.position) > 45.0)  # Celui de la région.
		var avant := m.objets.filter(func(o: Objet) -> bool: return o.quoi == "quille_geante" and not o in ailleurs).size()
		var c := b.position + face * (Vector2(b.taille.x, b.taille.z).x * 0.5 if absf(face.x) > 0.5 else b.taille.z * 0.5) * Batiment.T + Vector3.UP
		if quoi in ["dominos"]:
			m.frappe_zone(c, 1.0, 1.0, -face * 5.0)
		elif quoi == "bowling":
			m.frappe_zone(s.roulant.global_position, 0.6, 1.0, -face * 5.0)
		else:
			m.fauche_zone(c, -face, 12.0, 1.2, 999.0, 100000, 1, -face * 8.0)
		var pire := 0.0
		var somme := 0.0
		var n := 0
		var vu := {}
		for i in 700:
			var t := Time.get_ticks_usec()
			await images(1)
			var ms := (Time.get_ticks_usec() - t) / 1000.0
			pire = maxf(pire, ms)
			somme += ms
			n += 1
			for x in m.get_children():
				if x is Vague or x is Billes or x is Feux or x is Roulant:
					vu[x.get_script().get_global_name()] = maxf(vu.get(x.get_script().get_global_name(), 0.0), (Vector2(x.position.x, x.position.z) - Vector2(b.position.x, b.position.z)).length() if x is Roulant else 1.0)
		print("   %s : image moyenne %.1f ms, pire %.0f ms, %s" % [quoi, somme / n, pire, vu])
		match quoi:
			"chateau_eau": verifie(vu.has("Vague"), "la cuve tombe, la vague part")
			"dominos": verifie(([b] + b.annexes).all(func(x: Batiment) -> bool: return x.restants == 0), "une pichenette : les sept dominos sont tombés")
			"bowling":
				var reste := m.objets.filter(func(o: Objet) -> bool: return o.quoi == "quille_geante" and not o._parti and not o in ailleurs).size()
				verifie(vu.get("Roulant", 0.0) > 20.0 and avant == 10 and reste == 0, "la boule traverse : %d quilles, il en reste %d" % [avant, reste])
				verifie(b.annexes[0].restants < b.annexes[0].total, "et finit dans le fronton (%d blocs sur %d)" % [b.annexes[0].restants, b.annexes[0].total])
			"roue": verifie(vu.get("Roulant", 0.0) > 25.0, "la roue s'en va à %.0f m" % vu.get("Roulant", 0.0))
			"distributeur": verifie(vu.has("Billes") and m.billes.is_empty() == (m.billes.size() == 0), "les boules de gomme se répandent")
			"artifices": verifie(vu.has("Feux"), "les fusées partent")
		if quoi != "dominos":
			var d: Dictionary = b.sauve()
			var double := Metiers.construit(quoi, 0, m, RandomNumberGenerator.new())
			for x in double:
				x.position += b.position + Vector3.UP * 300.0
				m.add_child(x)
				x.finalise()
			double[0].charge(d)
			await images(5)
			verifie(double[0].surprise.faite and not is_instance_valid(double[0].surprise.roulant), "%s : une partie reprise ne la rejoue pas" % quoi)
			for x in double:
				x.queue_free()
	await images(500)
	verifie(m.billes.is_empty() and m.get_children().filter(func(x: Node) -> bool: return x is Vague or x is Billes or x is Feux or x is Roulant).is_empty(), "tout finit par disparaître")
	verifie(m.destruction.find_children("*", "Decor", true, false).is_empty(), "aucun décor ne traîne")


func captures_attractions() -> void:
	principal.interface._lance(8)
	await images(40)
	var m := monde()
	m.en_jeu = false
	principal.interface.visible = false
	m.camera.set_physics_process(false)
	m.camera.set_process(false)
	m.heros.position = au_sol(0, -100)
	m.camera.fov = 50
	for e in m.ennemis.duplicate():
		m.retire_ennemi(e)
	for x in m.batiments:  # Le terrain vague qu'il faut pour en voir une seule à la fois.
		x.efface()
	for o: Objet in m.objets:
		o.queue_free()
	m.objets.clear()
	m.machine.visible = false
	m.voisinage.visible = false
	# Entre deux photos, on calcule sans dessiner. Il faut --fixed-fps ; à enlever si le jeu a un jour des particules GPU.
	var attend := func(n: int) -> void:
		RenderingServer.render_loop_enabled = false
		await images(maxi(n - 5, 1))
		RenderingServer.render_loop_enabled = true
		await images(5)
	for quoi: String in Metiers.FICHES:
		if not Metiers.FICHES[quoi].has("surprise"):
			continue
		m.destruction.retire_gravats(au_sol(0, -30), 200.0)
		var b := m.pose_metier(quoi, 0.0, -30.0, 0)
		_sol_a_jour()
		var e := Vector2(Metiers.emprise(quoi, 0)) * Batiment.T
		var haut := 0.0
		for x: Batiment in [b] + b.annexes:
			haut = maxf(haut, x.taille.y * Batiment.T)
		if quoi == "roue":
			haut = 16.0
		var c := au_sol(0, -30)
		var loin := maxf(maxf(e.x, haut * 1.3), e.y * 0.8) * 1.1 + 7.0
		var a := 0.6 if e.y < 20.0 else 1.0
		m.camera.position = c + Vector3(sin(a), 0, cos(a)) * loin + Vector3.UP * (haut * 0.6 + 3.0)
		m.camera.look_at(c + Vector3.UP * haut * 0.4)
		await images(4)
		await photo("casse-" + quoi)
		m.en_jeu = true
		m.sans_arret = true
		var face := Vector3(0, 0, 1)
		var p := b.position + face * b.taille.z * 0.5 * Batiment.T + Vector3.UP
		m.heros.visible = false
		if quoi == "dominos":
			m.frappe_zone(p, 1.0, 1.0, -face * 5.0)
		elif quoi == "bowling":
			m.frappe_zone(b.surprise.roulant.global_position, 0.6, 1.0, -face * 5.0)
		else:
			m.fauche_zone(p, -face, 12.0, 1.2, 999.0, 100000, 1, -face * 8.0)
		if quoi in ["roue", "artifices", "chateau_eau", "distributeur"]:
			m.camera.position = c + Vector3(sin(a), 0, cos(a)) * loin * 1.5 + Vector3.UP * (haut * 0.7 + 4.0)
			m.camera.look_at(c + Vector3.UP * haut * (0.8 if quoi == "artifices" else 0.3))
		var temps: Array = {"chateau_eau": [60, 110, 150], "dominos": [50, 150, 270], "bowling": [70, 110, 160], "roue": [40, 90, 150], "distributeur": [40, 80, 130], "artifices": [70, 130, 220]}[quoi]
		var fait := 0
		for k in 3:
			await attend.call(temps[k] - fait)
			fait = temps[k]
			await photo("/tmp/vues/%s-%d" % [quoi, k])
		await attend.call(900)
		for x: Batiment in [b] + b.annexes:
			x.efface()
		for o: Objet in m.objets:
			o.visible = false


## La carte vue du ciel, et ce qui se chevauche.
func carte() -> void:
	RenderingServer.render_loop_enabled = false
	principal.interface._lance(8)
	await images(60)
	var m := monde()
	principal.interface.visible = false
	principal.interface.set_process(false)
	m.camera.set_process(false)
	m.camera.projection = Camera3D.PROJECTION_ORTHOGONAL
	m.camera.size = 125
	m.camera.far = 400
	for z: float in [-30.0, -110.0, -200.0, -260.0]:
		m.camera.position = Vector3(0, 150, z)
		m.camera.basis = Basis(Vector3.RIGHT, -PI / 2)
		await images(4)
		await photo("/tmp/vues/carte%d" % int(-z))


func metiers() -> void:
	principal.interface._lance(8)
	await images(40)
	var m := monde()
	m.en_jeu = true
	m.sans_arret = true
	var ville := 0
	for q: String in ["commissariat", "centrale", "caserne", "hopital"]:  # Ceux-là sont à Normopole.
		m.pose_metier(q, 290.0 + 52.0 * ville, 20.0)
		ville += 1
	var les: Array[Batiment] = m.batiments.filter(func(b: Batiment) -> bool: return b.metier != "" and not b.pieds)  # Les tours des camps ont leur essai, pilotis.
	verifie(Metiers.FICHES.keys().filter(func(q: String) -> bool: return not Metiers.FICHES[q].has("maison") and not Metiers.FICHES[q].has("surprise") and not Metiers.FICHES[q].has("perchee")).all(func(q: String) -> bool: return Normopole.METIERS.any(func(p: Array) -> bool: return p[0] == q) or les.any(func(b: Batiment) -> bool: return b.metier == q)), "les métiers sont tous sur la carte")
	var blocs := 0
	for b in les:
		blocs += b.total
		if b.principal == null:
			var n := 0
			for x in b.annexes:
				n += x.decors.size()
			verifie(b.decors.size() + n > 2 or b.surprise != null, "%s : %d blocs, %d décors" % [b.nom, b.total, b.decors.size() + n])
		if not b.non_soutenus().is_empty():
			verifie(false, "%s tient debout tout seul (%d blocs en l'air)" % [b.nom, b.non_soutenus().size()])
		for x in m.batiments:
			if x != b and x.boite_englobante().grow(-0.05 if x.metier == b.metier else 0.4).intersects(b.boite_englobante().grow(-0.1)):
				verifie(false, "%s ne touche pas %s" % [b.nom, x.nom if x.nom else str(x.position)])
	print("   en tout, %d blocs de plus" % blocs)
	# Les maisons ne sont que dans l'éditeur : on les pose ici dans la plaine.
	var rang := 0
	for quoi: String in Metiers.FICHES:
		if not Metiers.FICHES[quoi].has("maison"):
			continue
		var b := m.pose_metier(quoi, 150.0 + 26.0 * (rang % 5), -90.0 - 34.0 * (rang / 5), rang % 4)
		rang += 1
		for x: Batiment in [b] + b.annexes:
			les.append(x)
			verifie(x.non_soutenus().is_empty(), "%s : %d blocs, %d décors, %d en l'air" % [quoi, x.total, x.decors.size(), x.non_soutenus().size()])
	# Chaque quart de tour donne le même bâtiment, tourné.
	var hasard := RandomNumberGenerator.new()
	for quoi: String in Metiers.FICHES:
		var ref := []
		for q in 4:
			var tout := Metiers.construit(quoi, q, m, hasard)
			var e := Metiers.emprise(quoi, q)
			var compte := []
			for b in tout:
				compte.append([b.cases.size(), b.decors.size(), b._vitres.size()])
				var bord := Vector2(b.position.x, b.position.z).abs() + Vector2(b.taille.x, b.taille.z) * Batiment.T * 0.5
				if bord.x > e.x * Batiment.T * 0.5 + 0.9 or bord.y > e.y * Batiment.T * 0.5 + 0.9:
					verifie(false, "%s, %d quart : %s tient dans son emprise %s" % [quoi, q, bord / Batiment.T * 2.0, e])
				for c in b.cases:
					if c.x < 0 or c.y < 0 or c.z < 0 or c.x >= b.taille.x or c.y >= b.taille.y or c.z >= b.taille.z:
						verifie(false, "%s : le bloc %s est dans sa boîte" % [quoi, c])
						break
				b.free()
			if q == 0:
				ref = compte
			elif compte != ref:
				verifie(false, "%s : pareil après %d quarts de tour" % [quoi, q])
	# Une enseigne tombe avec les blocs qui la tiennent, et pas avant.
	var police: Batiment = les.filter(func(b: Batiment) -> bool: return b.metier == "commissariat")[0]
	var plaque: Decor = police.decors.filter(func(d: Decor) -> bool: return d.appuis.size() == 5 and d.get_child_count() > 0)[0]
	var tient := plaque.appuis
	police._retire(tient[0])
	await images(3)
	verifie(is_instance_valid(plaque) and not plaque.tombe, "un bloc cassé : l'enseigne tient encore")
	police._retire(tient[1])
	police._retire(tient[2])
	await images(3)
	verifie(plaque.tombe, "trois sur cinq : elle se décroche")
	await images(200)
	verifie(not is_instance_valid(plaque), "et éclate par terre")
	# Le jeu sauvegardé la retrouve cassée.
	var reste := police.decors.size()
	var d: Dictionary = police.sauve()
	var double := Metiers.construit("commissariat", 3, m, hasard)[0]
	double.position = police.position + Vector3.UP * 300.0
	m.add_child(double)
	double.finalise()
	double.charge(d)
	await images(2)
	verifie(double.decors.size() == reste and double.restants == police.restants, "une sauvegarde reprise la rend cassée")
	double.queue_free()
	# Fauchés ou minés, ils s'écroulent en entier, décors compris.
	for b in les:
		if b.surprise:  # Les attractions ont leur essai.
			continue
		m.heros.position = b.position + Vector3(0, 0.1, 22)
		var avant := b.decors.size()
		var c := b.position + Vector3(0, 1.0, b.taille.z * 0.5 * Batiment.T + 0.8)
		b.fauche(c, Vector3(0, 0, -1), 12.0, 1.2, 999.0, 100000, 1, Vector3(0, 2, -8))
		var pire := 0.0
		var fini_ := -1
		for i in 900:
			var t := Time.get_ticks_usec()
			await images(1)
			pire = maxf(pire, (Time.get_ticks_usec() - t) / 1000.0)
			if m.destruction.morceaux.is_empty() and i > 30:
				fini_ = i
				break
		verifie(b.detruit and fini_ > 0 and b.decors.size() <= avant / 3, "%s (%s) fauché : détruit, %d blocs et %d décors restent, pire image %.0f ms" % [b.metier, b.taille, b.restants, b.decors.size(), pire])
	var pompe: Objet = m.objets.filter(func(o: Objet) -> bool: return o.quoi == "pompe").pop_front()
	if pompe == null:  # Le toit de la station vient de lui tomber dessus.
		pompe = m._objet("pompe", 0, 6)
	var booms := m.explosions.total
	pompe.encaisse(5.0, Vector3.ZERO, m)
	await images(90)
	verifie(m.explosions.total > booms, "une pompe à essence saute")
	verifie(m.destruction.find_children("*", "Decor", true, false).is_empty(), "aucun décor ne traîne en l'air")


## Le monde dans un carton : on touche les parois, on ne les traverse jamais, et rien d'autre n'a bougé.
func carton() -> void:
	var m := monde()
	_calme()
	m.camera.debut()
	verifie(m.carton, "le monde est dans un carton")
	var arbres_ := m.plaine.arbres.map(func(a: Dictionary) -> String: return a.cle)
	var batis := m.batiments.map(func(b: Batiment) -> Vector2: return Vector2(b.position.x, b.position.z))
	var bas := 0.0
	for k in 80:
		for p: Vector2 in [Vector2(Plaine.X1 - 1.0, Plaine.Z1 + 5.0 + k * 10.8), Vector2(110.0 + k * 10.3, Plaine.Z0 - 1.0), Vector2(110.0 + k * 10.3, Plaine.Z1 + 1.0)]:
			bas = maxf(bas, m.hauteur(p.x, p.y))
	verifie(bas < Carton.HAUT - 2.0, "les montagnes du bord ne dépassent pas des parois (%.1f m)" % bas)
	var h := m.heros
	for d: Array in [[Vector3(Plaine.X1 - 25.0, 0, -100), Vector3.RIGHT], [Vector3(300, 0, Plaine.Z0 - 25.0), Vector3.BACK], [Vector3(300, 0, Plaine.Z1 + 25.0), Vector3.FORWARD]]:
		await _pose_heros(au_sol(d[0].x, d[0].z), d[1], 60)
		m.camera.lacet = 0.0
		h.entree = Vector2(d[1].x, d[1].z)
		for i in 420:
			m.camera.lacet = 0.0
			await images(1)
		h.entree = Vector2.ZERO
		var reste := minf(Carton.FIN.x - h.position.x, minf(Carton.FIN.y - h.position.z, h.position.z - Carton.COIN.y))
		verifie(reste > 0.3 and reste < 1.5, "à pied, il touche la paroi (%.1f m)" % reste)
		var cam := m.camera.global_position
		verifie(Carton.COIN.x < cam.x and cam.x < Carton.FIN.x and Carton.COIN.y < cam.z and cam.z < Carton.FIN.y, "la caméra reste dans le carton (%s)" % cam)
	for d: Vector2 in [Vector2(1, 0), Vector2(-1, 0), Vector2(0, 1), Vector2(0, -1)]:
		await _pose_heros(au_sol(200, -100), Vector3.FORWARD, 60)
		await _decolle()
		h.saut_tenu = false
		m.camera.lacet = 0.0
		h.position.y = 200.0
		h.bascule_turbo()
		var pire := 0.0
		for i in 600:
			m.camera.lacet = 0.0
			h.entree = d
			await images(1)
			pire = maxf(pire, Carton.dedans(h.position).distance_to(h.position))
		h.entree = Vector2.ZERO
		h.bascule_turbo()
		verifie(pire < 0.1 and h.envol.vole, "en vol turbo vers %s, il reste au-dessus du carton (%s)" % [d, h.position])
		h.envol.arrete()
	Jeu.reglages.carton = false
	await principal._recommencer()
	await images(10)
	m = monde()
	verifie(not m.carton, "sans le réglage, plus de carton")
	verifie(m.plaine.arbres.map(func(a: Dictionary) -> String: return a.cle) == arbres_, "les arbres sont à la même place dans les deux mondes")
	verifie(m.batiments.map(func(b: Batiment) -> Vector2: return Vector2(b.position.x, b.position.z)) == batis, "les bâtiments aussi")
	Jeu.reglages.carton = true
	await principal._recommencer()
	await images(10)
	verifie(monde().carton, "et le carton aussi revient")


func captures_carton() -> void:
	RenderingServer.render_loop_enabled = false
	# Le réglage, touché pour de vrai dans le menu : le monde change tout de suite, dans les deux sens.
	for voulu: bool in [false, true]:
		principal.interface._reglages()
		await images(30)
		var b: Button = principal.interface._popup.find_children("*", "Button", true, false).filter(func(x: Button) -> bool: return x.text.begins_with("Dans un carton"))[0]
		b.pressed.emit()
		await images(150)
		verifie(monde().carton == voulu and Jeu.reglages.carton == voulu and principal.interface._menu.visible, "réglage « Dans un carton » : %s" % voulu)
	principal.interface._reglages()
	await images(40)
	await photo("reglages")
	principal.interface._ferme_popup(false)
	await images(30)
	await photo("carton-menu")
	principal.interface._lance(12)
	await images(60)
	principal.interface._ferme_popup(false)
	var m := monde()
	_calme()
	principal.interface.visible = false
	var h := m.heros
	h.set_physics_process(false)
	for v: Array in [["depart", 0, 4, 0.0, -0.1], ["sud", 20, -20, PI - 0.5, 0.12], ["plaine", 240, -120, 0.35, 0.1], ["est", 330, -60, -1.9, 0.1], ["paroi", 470, -340, -0.75, 0.05], ["ouest", 2, -118, PI / 2 - 0.35, 0.05], ["ville", 0, -196, 0.0, 0.12], ["ampoule", 260, -200, 2.3, 0.5]]:
		h.position = au_sol(v[1], v[2])
		h.tourne_vers(Vector3(-sin(v[3]), 0, -cos(v[3])))
		m.camera.lacet = v[3]
		m.camera.tangage = v[4]
		m.camera._sans_toucher = -99.0
		m.camera._cible = h.position + Vector3.UP * 2.0
		await images(90)
		await photo("carton-" + v[0])
	m.camera.set_process(false)
	m.camera._voit_loin(320.0)
	for v: Array in [["vol", Vector3(420, 320, 40), Vector3(120, 0, -230)], ["dessus", Vector3(170, 330, -30), Vector3(170, 0, -200)]]:
		h.position = v[1]
		m.camera.look_at_from_position(v[1], v[2])
		await images(20)
		await photo("carton-" + v[0])
