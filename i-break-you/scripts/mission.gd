class_name Mission
extends Node3D
## La première mission, « Rendez-nous Chouquette » : les caisses, les baraques de NORMA, les renforts, les
## agences du village, la fourrière où le chaton est enfermé, le Tamanorme qui l'avale, puis le retour chez Josette et la facture.
## Elle se joue sur la carte normale. Les dialogues sont dans repliques.gd, la facture dans facture.gd.

signal scene(nom: String, suite: Callable)  ## Un dialogue à jouer, puis ce qui vient après.
signal radio(qui: String, mine: String, texte: String)  ## Une phrase dans l'oreillette, sans arrêter le jeu.
signal film(recette: Callable, suite: Callable)  ## Une cinématique (voir films_mission.gd), puis ce qui vient après.
signal terminee(facture: Facture)

enum E { ARRIVEE = -1, CAISSES, BARAQUES, RENFORTS, AGENCES, FOURRIERE, CHUTE, BOSS, RETOUR, FIN }

const NOM := "mission1"
const CAISSES := 8
const VAGUES := 3
const PAR_VAGUE := 5
const FOURRIERE := Vector2(15.0, -67.0)
const HAMEAU := -76.0
const LIMITE := -112.0  ## Au-delà, Odile le rappelle.

var monde: Monde
var etape := E.CAISSES
var baraques: Array[Batiment] = []
var agences: Array[Batiment] = []
var fourriere: Batiment
var chat: Chaton
var films: FilmsMission
var _patrouille: Array[Dirigeable] = []
var _caisses_avant := 0
var _vagues := 0
var _tombees := 0  ## Baraques et agences rasées : chacune se garde.
var _renforts: Array[Ennemi] = []
var _temps := 0.0  ## Depuis le début de l'étape.
var _rappel := 0.0
var _conseil := false
var _texte := ""
var _attend := false  ## Un dialogue ou une petite mise en scène est en cours.
var _miaule := 6.0
var treve := false  ## Tant que rien n'est cassé, les automates de garde laissent passer les visiteurs.
var directe := false  ## Il vient de la finir : ni arrivée, ni récit.
var _casse_avant := 0
var reprise := false  ## Elle continue une partie sauvegardée : ni ouverture, ni présentations.


func prepare() -> void:
	name = "Mission"
	monde.add_child(self)
	films = FilmsMission.pour(monde)
	films.pose_odile()
	for k in 3:  # Au loin, ils tournent : NORMA est partout.
		var d := Dirigeable.new()
		add_child(d)
		_patrouille.append(d)
	# NORMA n'envoie que ce qui est prévu ici, et le Tamanorme attend d'être livré.
	monde._renfort = INF
	for e: Ennemi in monde.ennemis.duplicate():
		if e.position.z > LIMITE - 12.0:
			monde.retire_ennemi(e)
	for b in monde.batiments:
		if not b.has_meta("ajout") and b.camp == Casse.Camp.NORMA and b.position.z > LIMITE and b.position.x < Plaine.X0:  # Les camps de la plaine attendront.
			if b.mats[0] == Batiment.Mat.BOIS and b.position.z > HAMEAU:
				baraques.append(b)
			elif b.position.z < HAMEAU:
				agences.append(b)
	monde.machine.remballe()
	for b in baraques + agences:  # Deux automates de garde côté rue, trois devant une agence.
		if b.detruit:
			continue
		var large := (b.taille.x * Batiment.T) * 0.5 + 2.2
		for k in 2 if b in baraques else 3:
			monde.ajoute_ennemi(Vector3(b.position.x - signf(b.position.x) * large, 0.1, b.position.z + (k - 0.5) * 2.8), Ennemi.Type.ROQUETTE if k == 2 else Ennemi.Type.FUSIL)
	monde.machine.piece_perdue.connect(_sur_piece)


func commence() -> void:
	if directe:
		_attend = true
		debute.call_deferred()
	else:
		_passe(E.ARRIVEE)


## Josette raconte, et le film montre. Ensuite, on revient à son étal.
func _raconte() -> void:
	treve = false
	_joue("josette_raconte", func() -> void:
		_filme(films.flashback, func() -> void:
			if monde.histoire:
				_joue("histoire_arrivee", debute)
			elif Jeu.scenes_vues.has("arrivee"):
				debute()
			else:  # Odile n'a pas encore fait les présentations.
				_joue("arrivee", debute)))


func debute() -> void:
	if directe:
		_accueil()
		treve = false
	_joue("mission_debut", func() -> void: _passe(E.CAISSES))


## Ce qu'il casse avant d'avoir parlé à Josette compte déjà.
func _accueil() -> void:
	treve = true
	_caisses_avant = monde.casse.combien_de("caisse", Casse.Camp.NORMA)
	_casse_avant = _degats()


func _degats() -> int:
	var n := monde.ennemis_envoles
	for quoi: String in monde.casse.totaux[Casse.Camp.NORMA]:
		n += monde.casse.combien_de(quoi, Casse.Camp.NORMA)
	return n


## NORMA la livre pendant le dialogue : un bâtiment gris, ça se pose en quatre secondes.
func _pose_fourriere() -> void:
	var bas := INF  # Enfoncée dans la pente : le sol est déjà construit, on n'y touche plus.
	for x: float in [-2.4, 2.4]:
		for z: float in [-2.4, 2.4]:
			bas = minf(bas, monde.hauteur(FOURRIERE.x + x, FOURRIERE.y + z))
	fourriere = Batiment.new()
	fourriere.monde = monde
	fourriere.nom = "la fourrière"
	fourriere.position = Vector3(FOURRIERE.x, bas, FOURRIERE.y)
	monde.add_child(fourriere)
	var hasard := RandomNumberGenerator.new()
	hasard.seed = 9
	fourriere.genere(3, 3, 5, Batiment.Mat.BRIQUE, Color(0.55, 0.58, 0.76), Color(0.88, 0.2, 0.2), false, hasard)
	fourriere.finalise()
	monde.batiments.append(fourriere)
	var l := Label3D.new()
	l.text = "FOURRIÈRE\nObjets\ntrop mignons"
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 64
	l.outline_size = 18
	l.outline_modulate = Color(0.1, 0.08, 0.16)
	l.pixel_size = 0.0098
	l.rotation.y = -PI / 2
	l.position = Vector3(-2.75, 5.6, 0)
	fourriere.add_child(l)
	chat = Chaton.cree(Chaton.Robe.CHOUQUETTE)
	chat.regarde = monde.heros
	chat.position = fourriere.position + Vector3.UP * (fourriere.taille.y - 1) * Batiment.T
	add_child(chat)


func _joue(nom: String, suite: Callable) -> void:
	_attend = true
	scene.emit(nom, func() -> void:
		_attend = false
		suite.call())


func _filme(recette: Callable, suite: Callable) -> void:
	_attend = true
	film.emit(recette, func() -> void:
		_attend = false
		suite.call())


func _passe(e: E) -> void:
	reprise = false  # La suite, il ne l'a pas encore vue.
	etape = e
	monde.sauvegarde.demande()
	_temps = 0.0
	_conseil = false
	_miaule = 6.0
	match e:
		E.ARRIVEE:
			_accueil()
			radio.emit("odile", "poli", "Un village ! Quelqu'un y a peut-être vu pépé. Demande à la dame, à son étal." if monde.histoire else "Il y a du gris partout, par ici. Va voir la dame, à son étal.")
		E.BARAQUES:
			radio.emit("odile", "poli", "Maintenant, les baraques grises. Les maisons en couleur, c'est chez les gens !")
		E.RENFORTS:
			_vague()
		E.AGENCES:
			radio.emit("odile", "poli", "C'est au nord, au village. Suis la rue, et touche SPRINT : c'est tout droit." if monde.heros.planche.verrouillee else "C'est au nord, au village. Touche PLANCHE à droite, tu iras plus vite qu'à pied.")
		E.FOURRIERE:
			_pose_fourriere()
			monde.heros.vie = Heros.VIE_MAX
		E.BOSS:
			if monde.niveau < Monde.NIVEAU_MACHINE:  # La masse que Josette vient de lui donner.
				monde.gagne_xp(Puissance.seuil(Monde.NIVEAU_MACHINE) - monde.xp)
			monde.heros.vie = Heros.VIE_MAX
			monde.machine.reveille()
		E.RETOUR:
			_perche_chat()
			radio.emit("josette", "extase", "Je la vois ! Ramène-la à l'étal, mon grand. Doucement !")
	maj()


## Ce que montrent la ligne du haut et la flèche.
func maj() -> void:
	if etape >= E.FIN:
		return
	monde.cible = null
	var t := ""
	match etape:
		E.ARRIVEE:
			t = "Va voir mamie Josette, la mairesse"
			monde.cible = monde.magasins[0]
		E.CAISSES:
			var n := clampi(monde.casse.combien_de("caisse", Casse.Camp.NORMA) - _caisses_avant, 0, CAISSES)
			t = "Casse les caisses de NORMA (%d/%d)" % [n, CAISSES]
			monde.cible = _plus_proche(monde.objets.filter(func(o: Objet) -> bool: return o.quoi == "caisse" and not o._parti and o.position.x < Monde.BORD_X))
		E.BARAQUES:
			var debout := baraques.filter(func(b: Batiment) -> bool: return not b.detruit)
			t = "Rase les baraques grises de NORMA (%d/%d)" % [baraques.size() - debout.size(), baraques.size()]
			monde.cible = _plus_proche(debout)
		E.RENFORTS:
			_renforts = _renforts.filter(func(e: Variant) -> bool: return is_instance_valid(e) and not e.vole)
			t = "Casse les automates de renfort (encore %d)" % (_renforts.size() + (VAGUES - _vagues) * PAR_VAGUE)
			monde.cible = _plus_proche(_renforts)
		E.AGENCES:
			var debout := agences.filter(func(b: Batiment) -> bool: return not b.detruit)
			t = "Fouille les agences de NORMA, à ta façon (%d/%d)" % [agences.size() - debout.size(), agences.size()]
			monde.cible = _plus_proche(debout)
		E.FOURRIERE:
			t = "Démolis la fourrière et délivre Chouquette"
			monde.cible = fourriere
		E.CHUTE:
			t = "Chouquette descend…"
		E.BOSS:
			t = "Démonte le Tamanorme et récupère Chouquette" if monde.machine.reste("cuve") else "Termine le Tamanorme"
			monde.cible = monde.machine
		E.RETOUR:
			t = "Ramène Chouquette à mamie Josette"
			monde.cible = monde.magasins[0]
	if t != _texte:
		_texte = t
		monde.objectif_change.emit(t)


func _plus_proche(l: Array) -> Node3D:
	var r: Node3D = null
	var mieux := INF
	for n: Node3D in l:
		var d := n.global_position.distance_to(monde.heros.position)
		if d < mieux:
			mieux = d
			r = n
	return r


func _process(dt: float) -> void:
	if etape >= E.FIN:
		return
	_tourne_patrouille(dt)
	if _attend or monde.heros.fige or monde.heros.sieste > 0.0:  # Rien ne se déclenche pendant qu'il dort.
		return
	_temps += dt
	maj()
	var tombees := (baraques + agences).filter(func(b: Batiment) -> bool: return b.detruit).size()
	if tombees > _tombees:
		_tombees = tombees
		monde.sauvegarde.demande()
	var h := monde.heros
	match etape:
		E.ARRIVEE:
			if treve and _degats() > _casse_avant:
				treve = false
				radio.emit("odile", "nerveux", "Pas tout de suite ! On ne sait même pas ce qui se passe, ici !")
			if monde.magasins[0].proche():
				_raconte()
				return
		E.CAISSES:
			if monde.casse.combien_de("caisse", Casse.Camp.NORMA) - _caisses_avant >= CAISSES:
				_passe(E.BARAQUES)
		E.BARAQUES:
			if not _conseil and _temps > 9.0:
				_conseil = true
				radio.emit("odile", "malin", "Glisse le doigt de côté sur CASSER : tu fauches la base, et le reste tombe tout seul.")
			if baraques.all(func(b: Batiment) -> bool: return b.detruit):
				_joue("mission_baraques", func() -> void: _passe(E.RENFORTS))
		E.RENFORTS:
			if _vagues < VAGUES and _renforts.size() <= 1:
				_vague()
			elif _vagues >= VAGUES and _renforts.is_empty():
				_joue("mission_agences", func() -> void: _passe(E.AGENCES))
		E.AGENCES:
			if agences.all(func(b: Batiment) -> bool: return b.detruit):
				_joue("mission_fourriere", func() -> void: _passe(E.FOURRIERE))
		E.FOURRIERE:
			_miaule -= dt
			if _miaule <= 0.0:
				_miaule = 7.0
				Jeu.son("miaou", -4.0, 1.3)
			chat.guette(dt)
			if fourriere.restants < fourriere.total * 0.85:
				_chat_tombe()
		E.BOSS:
			if monde.machine.vaincue and not monde.machine.visible:
				_joue("mission_sauvee", func() -> void: _passe(E.RETOUR))
		E.RETOUR:
			if monde.magasins[0].proche():
				_finit()
				return
	_rappel -= dt
	if h.position.z < LIMITE and etape != E.BOSS and _rappel <= 0.0:
		_rappel = 18.0
		radio.emit("odile", "nerveux", "Pas par là ! Demi-tour, l'autre sens. Non, l'AUTRE autre sens.")


## Un dirigeable passe, et cinq automates en sautent.
func _vague() -> void:
	_vagues += 1
	monde.sauvegarde.demande()
	if reprise:  # Le film, il l'a déjà vu avant sa panne.
		reprise = false
		_largue()
		return
	_filme(func(c: Cinema) -> void: await films.parachutes(c, _vagues, _largue), func() -> void:
		if _vagues == 1:
			radio.emit("odile", "nerveux", "Ils tombent autour de toi ! Attends qu'ils touchent le sol, et bing !"))


## Autour de lui, là où ils se poseront.
func _largue() -> void:
	var c := monde.heros.position
	for k in PAR_VAGUE:
		var a := k * TAU / 5.0 + 0.4 * _vagues
		var p := _degage(c, a)
		p.y = 24.0 + 2.0 * k
		var type := Ennemi.Type.FUSIL
		if k == 0 and _vagues > 1:
			type = Ennemi.Type.ROQUETTE if _vagues == 2 else Ennemi.Type.MITRAILLEUR
		monde.ajoute_ennemi(p, type)
		_renforts.append(monde.ennemis[-1])


## Où se poser autour de `c`, dans la direction `a` ou pas loin : jamais sur un toit, d'où on ne pourrait pas le déloger.
func _degage(c: Vector3, a: float) -> Vector3:
	for rayon: float in [11.0, 8.5, 14.0, 6.0, 17.0, 4.0]:
		for ecart: float in [0.0, 0.3, -0.3, 0.6, -0.6]:
			var p := Vector3(clampf(c.x + cos(a + ecart) * rayon, -30.0, 30.0), 0.0, clampf(c.z + sin(a + ecart) * rayon, LIMITE, 8.0))
			if _a_ciel_ouvert(p):
				return p
	return c


func _a_ciel_ouvert(p: Vector3) -> bool:
	for d: Vector3 in [Vector3.ZERO, Vector3(0.8, 0, 0), Vector3(-0.8, 0, 0), Vector3(0, 0, 0.8), Vector3(0, 0, -0.8)]:
		var q := p + d
		var sol := monde.hauteur(q.x, q.z)
		var rayon := PhysicsRayQueryParameters3D.create(Vector3(q.x, 60.0, q.z), Vector3(q.x, sol + 0.6, q.z), 1 | 2 | 256)  # Tout ce qui arrête un ennemi.
		if monde.get_world_3d().direct_space_state.intersect_ray(rayon):
			return false
	return true


## Il descend en ombrelle, et le Tamanorme arrive juste à temps pour tout gâcher.
func _chat_tombe() -> void:
	_passe(E.CHUTE)
	_filme(func(c: Cinema) -> void: await films.tamanorme(c, chat), func() -> void:
		_joue("mission_boss", func() -> void: _passe(E.BOSS)))


func _sur_piece(titre: String) -> void:
	if etape != E.BOSS:
		return
	if titre == "Cuve à colis":
		radio.emit("odile", "extase", "La cuve est ouverte ! Chouquette va bien, elle est dans un carton. Forcément.")
		Jeu.son("miaou", 0.0, 1.2)
	elif monde.machine.restantes() == 4:
		radio.emit("odile", "poli", "Continue ! Chouquette est dans la cuve, sur son dos. Touche l'icône pour la viser.")


## Elle s'installe sur son épaule, et n'en bouge plus, même quand il court.
func _perche_chat() -> void:
	chat.reparent(monde.heros.automate.perchoir, false)
	chat.transform = Transform3D(Basis(Vector3.UP, 0.12).scaled(Vector3.ONE * 0.62), Vector3.ZERO)
	chat.pose = Chaton.Pose.PORTE
	chat.visible = true


func _tourne_patrouille(_dt: float) -> void:
	for k in _patrouille.size():
		var a := monde.temps * 0.035 + k * TAU / 3.0
		var d := _patrouille[k]
		d.position = Vector3(cos(a) * (72.0 + 14.0 * k), 48.0 + 9.0 * k, -70.0 + sin(a) * 95.0)
		d.rotation.y = -a + PI


func _finit() -> void:
	etape = E.FIN
	monde.cible = null
	chat.reparent(self, false)
	chat.transform = Transform3D()
	chat.position = monde.magasins[0].position + monde.magasins[0].basis * Vector3(0.5, 1.05, -0.9)
	chat.rotation = Vector3(0, monde.magasins[0].rotation.y, 0)
	chat.scale = Vector3.ONE * 1.1
	chat.pose = Chaton.Pose.JOIE
	monde.chats_sauves += 1
	monde.chats_total += 1
	monde.voisinage.calme(Voisinage.CALME_CHAT)
	Jeu.son("miaou", 0.0, 1.2)
	monde.objectif_change.emit("Chouquette est rentrée !")
	var f := Facture.new(monde, NOM)
	scene.emit("mission_fin", func() -> void: terminee.emit(f))


## Après la facture, la partie continue comme si de rien n'était.
func rends_la_main() -> void:
	monde.mission = null
	monde._renfort = 8.0
	monde._maj_objectif()
	monde.sauvegarde.demande()


# --- Sauvegarde ------------------------------------------------------------------

## Pas de photo pendant une mise en scène : chaque étape se garde à son début, une fois les dialogues finis.
func sauvable() -> bool:
	return not _attend and etape != E.CHUTE and etape < E.FIN


func sauve() -> Dictionary:
	return {"etape": etape, "caisses": _caisses_avant, "vagues": _vagues - int(not _renforts.is_empty()), "fourriere": fourriere.sauve() if fourriere else null}


## Après les bâtiments, une fois `prepare` fait. Chaque étape repart de son début, avec ce qui était déjà cassé.
func charge(d: Dictionary) -> void:
	reprise = true
	etape = d.etape as E
	_caisses_avant = d.caisses
	_vagues = maxi(0, d.vagues)
	if etape == E.ARRIVEE:
		_accueil()
	if etape >= E.FOURRIERE:
		_pose_fourriere()
		fourriere.charge(d.fourriere)
	if etape == E.BOSS:
		chat.visible = false
		monde.machine.deja_livree()
	elif etape == E.RETOUR:
		monde.machine.deja_vaincue()
		_perche_chat()
