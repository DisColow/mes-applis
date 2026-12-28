class_name Mission
extends Node3D
## La première mission, « Rendez-nous Chouquette » : les caisses, les baraques de NORMA, les renforts, les
## agences du village, la fourrière où le chaton est enfermé, le Tamanorme qui l'avale, puis le retour chez Josette et la facture.
## Elle se joue sur la carte normale. Les dialogues sont dans repliques.gd, la facture dans facture.gd.

signal scene(nom: String, suite: Callable)  ## Un dialogue à jouer, puis ce qui vient après.
signal radio(qui: String, mine: String, texte: String)  ## Une phrase dans l'oreillette, sans arrêter le jeu.
signal terminee(facture: Facture)

enum E { CAISSES, BARAQUES, RENFORTS, AGENCES, FOURRIERE, CHUTE, BOSS, RETOUR, FIN }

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
var _caisses_avant := 0
var _vagues := 0
var _renforts: Array[Ennemi] = []
var _temps := 0.0  ## Depuis le début de l'étape.
var _rappel := 0.0
var _conseil := false
var _texte := ""
var _attend := false  ## Un dialogue ou une petite mise en scène est en cours.
var _sur_epaule := false
var _miaule := 6.0


func prepare() -> void:
	name = "Mission"
	monde.add_child(self)
	# NORMA n'envoie que ce qui est prévu ici, et le Tamanorme attend d'être livré.
	monde._renfort = INF
	for e: Ennemi in monde.ennemis.duplicate():
		if e.position.z > LIMITE - 12.0:
			monde.retire_ennemi(e)
	for b in monde.batiments:
		if b.camp == Casse.Camp.NORMA and b.position.z > LIMITE and b.position.x < Plaine.X0:  # Les camps de la plaine attendront.
			if b.mats[0] == Batiment.Mat.BOIS and b.position.z > HAMEAU:
				baraques.append(b)
			elif b.position.z < HAMEAU:
				agences.append(b)
	monde.machine.remballe()
	for b in baraques + agences:  # Deux employés de garde côté rue, trois devant une agence.
		var large := (b.taille.x * Batiment.T) * 0.5 + 2.2
		for k in 2 if b in baraques else 3:
			monde.ajoute_ennemi(Vector3(b.position.x - signf(b.position.x) * large, 0.1, b.position.z + (k - 0.5) * 2.8), Ennemi.Type.ROQUETTE if k == 2 else Ennemi.Type.FUSIL)
	monde.machine.piece_perdue.connect(_sur_piece)


func commence() -> void:
	_joue("mission_debut", func() -> void: _passe(E.CAISSES))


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


func _passe(e: E) -> void:
	etape = e
	_temps = 0.0
	_conseil = false
	_miaule = 6.0
	match e:
		E.CAISSES:
			_caisses_avant = monde.casse.combien_de("caisse", Casse.Camp.NORMA)
		E.BARAQUES:
			radio.emit("odile", "poli", "Maintenant, les baraques grises. Les maisons en couleur, c'est chez les gens !")
		E.RENFORTS:
			radio.emit("plinthe", "colere", "Personnel de renfort ! Sautez ! Dans l'ordre alphabétique !")
			_largue()
		E.AGENCES:
			radio.emit("odile", "poli", "C'est au nord, au village. Touche PLANCHE à droite, tu iras plus vite qu'à pied.")
		E.FOURRIERE:
			_pose_fourriere()
			monde.heros.vie = Heros.VIE_MAX
		E.BOSS:
			if monde.niveau < Monde.NIVEAU_MACHINE:  # La masse que Josette vient de lui donner.
				monde.gagne_xp(Puissance.seuil(Monde.NIVEAU_MACHINE) - monde.xp)
			monde.heros.vie = Heros.VIE_MAX
			monde.machine.reveille()
		E.RETOUR:
			_sur_epaule = true
			chat.pose = Chaton.Pose.PORTE
			chat.visible = true
			radio.emit("josette", "extase", "Je la vois ! Ramène-la à l'étal, mon grand. Doucement !")
	maj()


## Ce que montrent la ligne du haut et la flèche.
func maj() -> void:
	if etape >= E.FIN:
		return
	monde.cible = null
	var t := ""
	match etape:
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
			t = "Renvoie les renforts chez eux (encore %d)" % (_renforts.size() + (VAGUES - _vagues) * PAR_VAGUE)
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
	if _sur_epaule:
		_porte_chat(dt)
	if _attend or monde.heros.fige:
		return
	_temps += dt
	maj()
	var h := monde.heros
	match etape:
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
				_largue()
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


## Cinq employés en parachute autour de lui.
func _largue() -> void:
	_vagues += 1
	var c := monde.heros.position
	for k in PAR_VAGUE:
		var a := k * TAU / 5.0 + 0.4 * _vagues
		var p := Vector3(clampf(c.x + cos(a) * 11.0, -30.0, 30.0), 24.0 + 2.0 * k, clampf(c.z + sin(a) * 11.0, LIMITE, 8.0))
		var type := Ennemi.Type.FUSIL
		if k == 0 and _vagues > 1:
			type = Ennemi.Type.ROQUETTE if _vagues == 2 else Ennemi.Type.MITRAILLEUR
		monde.ajoute_ennemi(p, type)
		_renforts.append(monde.ennemis[-1])
	Jeu.son("alarme", -9.0, 1.2)


## Il descend en ombrelle, et le Tamanorme arrive juste à temps pour tout gâcher.
func _chat_tombe() -> void:
	_passe(E.CHUTE)
	_attend = true
	chat.pose = Chaton.Pose.CHUTE
	Jeu.son("miaou", 0.0, 1.2)
	var m := monde.machine
	var tw := create_tween()
	tw.tween_property(chat, "position", chat.position + Vector3(-5.0, -1.6, 2.0), 1.7).set_trans(Tween.TRANS_SINE)
	tw.parallel().tween_callback(m.livre).set_delay(0.5)
	tw.tween_callback(func() -> void:
		Jeu.son("aspire", 0.0)
		m._souffle.emitting = true
		chat.pose = Chaton.Pose.PANIQUE)
	var depart := {"p": Vector3.ZERO}
	tw.tween_callback(func() -> void: depart.p = chat.position)
	tw.tween_method(func(u: float) -> void:
		chat.position = depart.p.lerp(m.bouche(), u) + Vector3.UP * sin(u * PI) * 1.5
		chat.rotation = Vector3(u * 14.0, u * 9.0, 0)
		chat.scale = Vector3.ONE * lerpf(1.5, 0.3, u * u), 0.0, 1.0, 0.8).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		chat.visible = false
		m._souffle.emitting = false
		monde.destruction.texte(m.bouche() + Vector3.UP * 1.5, "SLURP !", Color(1, 0.5, 0.25), 1.6)
		Jeu.son("miaou", 0.0, 0.7)
		m.dit("Objet trop mignon : saisi.", 2.5))
	tw.tween_interval(1.1)
	tw.tween_callback(func() -> void: _joue("mission_boss", func() -> void: _passe(E.BOSS)))


func _sur_piece(titre: String) -> void:
	if etape != E.BOSS:
		return
	if titre == "Cuve à colis":
		radio.emit("odile", "extase", "La cuve est ouverte ! Chouquette va bien, elle est dans un carton. Forcément.")
		Jeu.son("miaou", 0.0, 1.2)
	elif monde.machine.restantes() == 4:
		radio.emit("odile", "poli", "Continue ! Chouquette est dans la cuve, sur son dos. Touche l'icône pour la viser.")


## Elle s'installe sur ses épaules, et n'en bouge plus.
func _porte_chat(_dt: float) -> void:
	var h := monde.heros
	var haut := (2.35 if h.carrure.tete < 0 else 3.1) * Puissance.echelle(monde.niveau) + 0.06 * sin(Time.get_ticks_msec() * 0.006)
	chat.scale = Vector3.ONE * 0.85
	chat.position = h.vue() + Vector3.UP * haut
	chat.rotation = Vector3(0, h._cap, 0.08 * sin(Time.get_ticks_msec() * 0.004))


func _finit() -> void:
	_sur_epaule = false
	etape = E.FIN
	monde.cible = null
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
