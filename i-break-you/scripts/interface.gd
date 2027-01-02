class_name Interface
extends CanvasLayer
## Commandes tactiles, affichage en jeu, menu et popups.

signal carte_changee  ## Une autre mapmonde vient d'être choisie : le monde est à refaire.
signal jouer(niveau: int)
signal rencontre
signal glisser
signal bataille
signal visiter(niveau: int)  ## La ville grise.
signal mission
signal histoire  ## Le mode histoire, depuis le début (voir debut.gd).
signal hameau  ## La suite de l'histoire : la première mission.
signal voyage(vers: String)  ## Le héros est passé sous un portail.
signal chutt  ## Le village qui chuchote.
signal recommencer
signal reprendre(partie: Dictionary)  ## Une partie sauvegardée (voir sauvegarde.gd).
signal rejouer(quoi: int)  ## Un monde neuf, puis directement cette partie (voir _lance).
signal mesurer
signal defier(rang: int, vite: bool)  ## Un défi de destruction (voir Defis). vite : sans le tour de caméra.
signal quitter_defi
signal fuir(vite: bool)  ## La course-poursuite (voir Poursuite). vite : sans le film.

const ENCRE := Color(0.1, 0.07, 0.17)
const JAUNE := Color(1.0, 0.8, 0.2)
const ROUGE := Color(0.93, 0.27, 0.24)
const CREME := Color(1.0, 0.96, 0.87)

var ou_crier: PackedStringArray = []  ## Pour les essais : voir Partage.
var monde: Monde
var livraisons := LivraisonsVue.new(self)
var quetes := QuetesVue.new(self)
var plan := PlanVue.new(self)  ## La carte de la région.
var garde_robe := GardeRobe.new(self)
var lecon := LeconVue.new(self)
var defis := DefisVue.new(self)
var poursuite := PoursuiteVue.new(self)
var _titre_police: Font = load("res://polices/Bangers.ttf")
var _police: Font = load("res://polices/LilitaOne.ttf")
var _hud := Control.new()
var _fps := Label.new()
var _menu := Control.new()
var _voile := ColorRect.new()
var _iris := ColorRect.new()  ## Se referme en rond sur le héros en panne.
var _suite: Button  ## « Continuer », au menu.
var _popup: Control
var _banniere: Control
var _encore := false  ## On rejoue la mission dans la foulée.
var _radio := Radio.new()
var _messages: Array[String] = []
var _message_en_cours := false

var _doigt_manche := -1
var _doigt_vue := -1
var _doigt_frappe := -1
var _depart_frappe := Vector2.ZERO
var _doigt_bombe := -1
var _bombe_vue := 0.0
var _niveau_vu := 1  ## Pour annoncer chaque compétence une seule fois.
var _glisse_frappe := 0.0
var _bat_visee := 0.0
var _doigt_saut := -1
var _doigt_descend := -1
var _souleve_vu := 0.0
var _fonce_vu := 0.0
var _planche_connue := false
var _planche_dite := false
var _doigts_vire := {}  ## Doigts posés sur les flèches de la planche : -1 à gauche, 1 à droite.
var _virages := [0.0, 0.0]
var _virait := false
var _doigt_turbo := -1
var _doigt_gaz := -1
var _doigt_frein := -1
var _pedales := [0.0, 0.0]  ## Enfoncement affiché : gaz, frein.
var _bascule := 0.0  ## Passage des boutons de marche à ceux de la planche, de 0 à 1.
var _presse_planche := 0.0
var _turbo_vu := 1.0
var _cartes := 0.0  ## Apparition des trois cartes de caractéristiques.
var _carte_prise := [0.0, 0.0, 0.0]
var _vue_jeu := Transform3D()
var _vue_dir := Vector3.ZERO  ## D'où la caméra regarde le héros, fiche ouverte.
var _vue_loin := 0.0
var _cadrage: Tween
var _lampe: OmniLight3D
var _centre_manche := Vector2.ZERO
var _pos_manche := Vector2.ZERO
var _enfonce := 0.0
var _saut := 0.0
var _roulade := 0.0  ## Enfoncement du bouton.
var _roulade_prete := 1.0  ## Éclat quand elle revient.
var _xp_vue := 0.0
var _vie_vue := 1.0
var _touches := false
var _eclat := [0.0, 0.0, 0.0, 0.0]  ## 1 : vient d'être lancé, -1 : refusé.
var _charge_vue := [0.0, 0.0, 0.0, 0.0]


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	var theme := Theme.new()
	theme.default_font = _police
	theme.default_font_size = 26
	for c: Control in [_hud, _menu]:
		c.set_anchors_preset(Control.PRESET_FULL_RECT)
		c.mouse_filter = Control.MOUSE_FILTER_IGNORE
		c.theme = theme
		add_child(c)
	_hud.draw.connect(_dessine)
	_hud.visible = false
	_texte(_fps, 20, Color(0.7, 1, 0.7))
	_fps.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_LEFT)
	_fps.offset_left = 24
	_fps.offset_top = -40
	_hud.add_child(_fps)
	_radio.interface = self
	_hud.add_child(_radio)
	for c: Control in [defis.couche, poursuite.couche]:
		c.theme = theme
		add_child(c)
	_construit_menu()
	_voile.color = ENCRE
	_voile.set_anchors_preset(Control.PRESET_FULL_RECT)
	_voile.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_voile)
	var m := ShaderMaterial.new()
	m.shader = preload("res://ombrages/iris.gdshader")
	m.set_shader_parameter("encre", ENCRE)
	m.set_shader_parameter("bord", JAUNE)
	_iris.material = m
	_iris.visible = false
	_iris.set_anchors_preset(Control.PRESET_FULL_RECT)
	_iris.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_iris)


func branche(m: Monde) -> void:
	monde = m
	_xp_vue = 0.0
	_vie_vue = 1.0
	_messages.clear()
	_radio.vide()
	_panne_vue = false
	_sauve_vu = 0.0
	m.sauvegarde.faite.connect(func(_etape: bool) -> void: _sauve_vu = 2.2)
	m.mission_commence.connect(_sur_mission)
	m.niveau_monte.connect(_sur_niveau)
	m.objectif_change.connect(quetes.objectif_change)
	m.message.connect(_sur_message)
	m.gagne.connect(_sur_victoire)
	m.voyage.connect(voyage.emit)
	_recherche_vue = 0.0
	_paix_vue = 0.0
	m.recherche.paix_revenue.connect(func() -> void: _paix_vue = 2.2)
	m.machine_reveillee.connect(_sur_machine)
	m.machine.piece_perdue.connect(_sur_piece)
	m.machine_vaincue.connect(_sur_machine_vaincue)
	m.armee_vaincue.connect(_sur_armee_vaincue)
	m.ville_tombee.connect(_sur_ville_tombee)
	if m is VillageChutt:
		m.radio.connect(_radio.dit)
		m.scene.connect(func(nom: String, suite: Callable) -> void:
			_radio.vide()
			dialogue(nom).finie.connect(suite))
		m.village_sauve.connect(_sur_chutt_sauve)
	if m is Debut:
		lecon.branche()
		m.radio.connect(_radio.dit)
		m.tais_toi.connect(_radio.vide)
		m.film.connect(filme)
		m.scene.connect(func(nom: String, suite: Callable) -> void:
			_radio.vide()
			dialogue(nom).finie.connect(suite))
		m.arrive.connect(func() -> void:
			_relache()
			_radio.vide()
			m.heros.fige = true
			_rideau(func() -> void: hameau.emit()))
	m.livraisons.finie.connect(livraisons.bilan)
	quetes.branche(m)
	plan.branche(m)
	defis.branche(m)
	poursuite.branche(m)
	m.objet_trouve.connect(func(o: int) -> void: _sur_message("Trouvé : %s. %s. (Touche le nom de ton arme pour t'équiper)" % [Carrure.OBJETS[o].court, Carrure.OBJETS[o].effet]))
	m.defi_annonce.connect(func(t: String, sous: String) -> void: _montre_banniere(t, sous, 1.8))


# --- Petits outils d'habillage -------------------------------------------------

func _texte(l: Label, taille: int, coul: Color, titre := false) -> void:
	l.add_theme_font_override("font", _titre_police if titre else _police)
	l.add_theme_font_size_override("font_size", taille)
	l.add_theme_color_override("font_color", coul)
	l.add_theme_color_override("font_outline_color", ENCRE)
	l.add_theme_constant_override("outline_size", maxi(6, taille / 4))
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE


func _cadre(coul: Color, rayon := 22, bord := 5) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = coul
	s.set_corner_radius_all(rayon)
	s.set_border_width_all(bord)
	s.border_width_bottom = bord + 6
	s.border_color = ENCRE
	s.set_content_margin_all(14)
	s.anti_aliasing = true
	return s


func _bouton(texte: String, coul: Color, action: Callable, largeur := 330.0) -> Button:
	var b := Button.new()
	b.text = texte
	b.custom_minimum_size = Vector2(largeur, 68)
	b.focus_mode = Control.FOCUS_NONE
	b.add_theme_font_override("font", _police)
	b.add_theme_font_size_override("font_size", 28)
	for e: String in ["font_color", "font_hover_color", "font_pressed_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(e, ENCRE if coul.get_luminance() > 0.45 else CREME)
	b.add_theme_stylebox_override("normal", _cadre(coul))
	b.add_theme_stylebox_override("hover", _cadre(coul.lightened(0.08)))
	var p := _cadre(coul.darkened(0.12))
	p.border_width_bottom = 5
	p.content_margin_top = 20
	b.add_theme_stylebox_override("pressed", p)
	b.button_down.connect(func() -> void:
		Jeu.son("clic")
		b.pivot_offset = b.size / 2
		b.create_tween().tween_property(b, "scale", Vector2.ONE * 0.94, 0.06))
	b.button_up.connect(func() -> void:
		b.create_tween().tween_property(b, "scale", Vector2.ONE, 0.3).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT))
	if action.is_valid():
		b.pressed.connect(action)
	return b


## Rideau : l'écran se couvre, l'action se fait, puis l'écran se découvre.
func _rideau(action: Callable) -> void:
	_voile.mouse_filter = Control.MOUSE_FILTER_STOP
	var l := get_viewport().get_visible_rect().size.x
	_voile.set_anchors_preset(Control.PRESET_TOP_LEFT)
	_voile.size = get_viewport().get_visible_rect().size
	_voile.position.x = -l
	var tw := create_tween().set_trans(Tween.TRANS_CUBIC)
	tw.tween_property(_voile, "position:x", 0.0, 0.28).set_ease(Tween.EASE_OUT)
	tw.tween_callback(action)
	tw.tween_interval(0.12)
	tw.tween_property(_voile, "position:x", l, 0.34).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void: _voile.mouse_filter = Control.MOUSE_FILTER_IGNORE)


## Le chargement entre deux zones. Le monde change une fois l'écran entièrement couvert.
func passe_portail(titre: String, action: Callable) -> void:
	_voile.mouse_filter = Control.MOUSE_FILTER_STOP
	var taille := get_viewport().get_visible_rect().size
	_voile.set_anchors_preset(Control.PRESET_TOP_LEFT)
	_voile.size = taille
	_voile.position.x = -taille.x
	var l := Label.new()
	l.text = titre
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.add_theme_font_override("font", load("res://polices/Bangers.ttf"))
	l.add_theme_font_size_override("font_size", 84)
	l.add_theme_color_override("font_color", JAUNE)
	l.add_theme_color_override("font_outline_color", Color(0.11, 0.09, 0.2))
	l.add_theme_constant_override("outline_size", 22)
	l.size = taille
	l.pivot_offset = taille / 2
	_voile.add_child(l)
	var tw := create_tween().set_trans(Tween.TRANS_CUBIC)
	tw.tween_property(_voile, "position:x", 0.0, 0.28).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(l, "scale", Vector2.ONE, 0.3).from(Vector2.ONE * 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_interval(0.1)
	tw.tween_callback(action)
	tw.tween_interval(0.35)
	tw.tween_property(_voile, "position:x", taille.x, 0.34).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		l.queue_free()
		_voile.mouse_filter = Control.MOUSE_FILTER_IGNORE)


# --- Menu ----------------------------------------------------------------------

func _construit_menu() -> void:
	var v := VBoxContainer.new()
	v.name = "Colonne"
	v.set_anchors_and_offsets_preset(Control.PRESET_CENTER_LEFT)
	v.offset_left = 80
	v.grow_vertical = Control.GROW_DIRECTION_BOTH
	v.add_theme_constant_override("separation", 14)
	_menu.add_child(v)
	var t := Label.new()
	t.name = "Titre"
	t.text = "I BREAK YOU"
	_texte(t, 118, JAUNE, true)
	v.add_child(t)
	var s := Label.new()
	s.text = "Il ne sait que casser. Il va sauver le monde."
	_texte(s, 25, CREME)
	v.add_child(s)
	for paire: Array in [
		[_bouton("Histoire", JAUNE, func() -> void: _lance(-5), 240.0), _bouton("Première mission", Color(1.0, 0.68, 0.4), func() -> void: _lance(-3), 250.0), _bouton("Jeu libre", Color(1.0, 0.68, 0.4), _choisit_depart, 156.0)],
		[_bouton("Défis", Color(1.0, 0.55, 0.45), func() -> void: defis.choix(), 170.0), _bouton("Planche volante", Color(0.4, 0.82, 0.95), func() -> void: _lance(-1), 236.0), _bouton("Le Tamanorme", Color(0.98, 0.6, 0.25), func() -> void: _lance(0), 240.0)],
		[_bouton("Course-poursuite", Color(0.62, 0.62, 0.95), func() -> void: poursuite.part(), 250.0), _bouton("Armée géante", Color(0.78, 0.55, 0.95), func() -> void: _lance(-2), 210.0), _bouton("Cataclysme", ROUGE, func() -> void: _lance(Puissance.MAX), 186.0)],
		[_bouton("Chutt, on y chuchote", Color(0.72, 0.68, 0.98), func() -> void: _lance(-4)), _bouton("Morneville, ville grise", Color(0.76, 0.79, 0.84), _choisit_ville)],
		[_bouton("Réglages", Color(0.45, 0.75, 0.9), _reglages, 186.0), _bouton("Intro", Color(1.0, 0.62, 0.75), revoit_intro, 112.0),
			_bouton("Ma carte", Color(0.98, 0.9, 0.62), _popup_carte, 150.0), _bouton("Banc d'essai", Color(0.6, 0.85, 0.5), _explique_mesure, 184.0)]]:
		var rang := HBoxContainer.new()
		rang.add_theme_constant_override("separation", 14)
		for c: Button in paire:
			rang.add_child(c)
		v.add_child(rang)
	var essai := _bouton("Nouveau : film ou dessin ?", Color(0.98, 0.9, 0.62), compare_images, 350.0)
	_menu.add_child(essai)
	essai.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT, Control.PRESET_MODE_MINSIZE, 28)
	_suite = _bouton("", Color(0.5, 0.88, 0.45), _continue, 674.0)
	v.add_child(_suite)
	v.move_child(_suite, 2)
	for c: Control in v.get_children():
		if c is Button:
			c.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN


## Au lancement, tout est caché derrière le voile : il s'efface.
func leve_voile() -> void:
	_voile.set_anchors_preset(Control.PRESET_FULL_RECT)
	_voile.position = Vector2.ZERO
	_voile.color.a = 1.0
	var tw := create_tween()
	tw.tween_property(_voile, "color:a", 0.0, 0.5)
	tw.tween_callback(func() -> void:
		_voile.position.x = -9999
		_voile.color.a = 1.0)


## Vrai si on voit le jeu.
func degagee() -> bool:
	return not _voile.get_global_rect().intersects(get_viewport().get_visible_rect())


func montre_menu() -> void:
	_hud.visible = false
	_menu.visible = true
	var l := Sauvegarde.parties()
	_suite.visible = not l.is_empty()
	if not l.is_empty():
		_suite.text = "CONTINUER : %s" % _nom_partie(l[0])
	leve_voile()
	await get_tree().process_frame
	var k := 0
	for c: Control in _menu.get_node("Colonne").get_children():
		if not c.visible:
			continue
		c.pivot_offset = Vector2(0, c.size.y / 2)
		c.scale = Vector2(0.01, 0.6)
		c.create_tween().tween_property(c, "scale", Vector2.ONE, 0.45).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(0.12 + k * 0.08)
		k += 1


## Les niveaux montent lentement : pour essayer la suite sans attendre, on choisit d'où partir.
const DEPARTS := [[1, "Niveau 1", "Le maillet de pépé"], [12, "Niveau 12", "La masse"], [23, "Niveau 23", "L'enclume"],
	[34, "Niveau 34", "La camionnette"], [47, "Niveau 47", "Les poings nus"], [52, "Niveau 52", "Le vol"]]


func _choisit_depart() -> void:
	var grille := GridContainer.new()
	grille.columns = 2
	grille.add_theme_constant_override("h_separation", 14)
	grille.add_theme_constant_override("v_separation", 12)
	for d: Array in DEPARTS:
		var b := _bouton("%s\n%s" % [d[1], d[2]], JAUNE if d[0] == 1 else Color(1.0, 0.68, 0.4).lerp(ROUGE, d[0] / 80.0), func() -> void:
			_ferme_popup()
			_lance(d[0]), 330.0)
		b.add_theme_font_size_override("font_size", 25)
		grille.add_child(b)
	_ouvre_popup("JEU LIBRE", [
		_ligne("D'où veux-tu partir ?"),
		grille,
		_ligne("Plus haut, tu as déjà tes compétences, et tes points de muscle à placer.\nÀ partir du niveau 23, tu pars de Normopole, la dernière région.", 20),
		_bouton("Retour", Color(0.45, 0.75, 0.9), _ferme_popup, 330.0),
	])


## Deux façons d'y aller : monter chercher la couleur, ou venir avec le grand rouleau de la fin du jeu.
func _choisit_ville() -> void:
	_ouvre_popup("MORNEVILLE", [
		_ligne("La fadeur faite ville, sur quatre niveaux. Il faut tout faire tomber."),
		_ligne("Ses piliers sont en fadamantium : aucune force ne les casse.\nSeule la couleur y arrive, et NORMA la garde tout en haut.", 22),
		_bouton("Monter la chercher (niveau 35)", JAUNE, func() -> void:
			_ferme_popup()
			_lance(-35), 520.0),
		_bouton("Venir avec le grand rouleau (niveau %d)" % Puissance.MAX, ROUGE, func() -> void:
			_ferme_popup()
			_lance(-Puissance.MAX), 520.0),
		_bouton("Retour", Color(0.45, 0.75, 0.9), _ferme_popup, 520.0),
	])


## S'il y a déjà une partie dans ce mode, on ne l'écrase pas sans demander.
func _lance(niveau: int) -> void:
	var d := Sauvegarde.ouvre(Sauvegarde.case_de(niveau))
	if d.is_empty():
		_rideau(func() -> void: demarre(niveau))
		return
	_ouvre_popup("PARTIE EN COURS", [
		_ligne("%s\n%s" % [_nom_partie(d), Sauvegarde.age(d)]),
		_bouton("Continuer", JAUNE, _continue_partie.bind(d), 460.0),
		_bouton("Recommencer du début", ROUGE, func() -> void:
			_ferme_popup()
			Sauvegarde.efface(Sauvegarde.case_de(niveau))
			_rideau(func() -> void: demarre(niveau)), 460.0),
		_bouton("Retour", Color(0.45, 0.75, 0.9), _ferme_popup, 460.0),
	])


func _nom_partie(d: Dictionary) -> String:
	if d.has("debut"):
		return "Histoire, chez Odile"
	return "%s, niveau %d" % [Sauvegarde.CASES[Sauvegarde.case_de(d.partie)], d.niveau]


func _continue_partie(d: Dictionary) -> void:
	_ferme_popup()
	_rideau(func() -> void: reprendre.emit(d))


## Une seule partie en cours : on y retourne tout de suite. Plusieurs : laquelle ?
func _continue() -> void:
	var l := Sauvegarde.parties()
	if l.size() == 1:
		_continue_partie(l[0])
		return
	var contenu: Array = [_ligne("Quelle partie ?")]
	for d in l:
		contenu.append(_bouton("%s\n%s" % [_nom_partie(d), Sauvegarde.age(d)], JAUNE if d == l[0] else Color(1.0, 0.68, 0.4), _continue_partie.bind(d), 520.0))
		contenu[-1].add_theme_font_size_override("font_size", 25)
	contenu.append(_bouton("Retour", Color(0.45, 0.75, 0.9), _ferme_popup, 520.0))
	_ouvre_popup("CONTINUER", contenu)


## Le monde est prêt : on reprend les commandes.
func en_partie() -> void:
	_menu.visible = false
	_hud.visible = true
	_relache()
	_niveau_vu = monde.niveau
	_xp_vue = _fraction_xp()


## La partie choisie, une fois le rideau fermé. Zéro ou moins : un mode à part.
func demarre(niveau: int) -> void:
	_menu.visible = false
	_hud.visible = true
	_relache()
	if niveau == 0:
		rencontre.emit()
	elif niveau == -2:
		bataille.emit()
	elif niveau == -3:
		mission.emit()
	elif niveau == -4:
		chutt.emit()
	elif niveau == -5:
		histoire.emit()
	elif niveau <= -35:
		visiter.emit(-niveau)
	elif niveau < 0:
		glisser.emit()
	else:
		jouer.emit(niveau)
		if niveau == 1 and not Jeu.scenes_vues.has("arrivee"):
			dialogue("arrivee")


# --- Dialogues -----------------------------------------------------------------

## Joue une scène par-dessus la partie, héros figé, puis rend les commandes.
func dialogue(scene: String) -> SceneDialogue:
	_relache()
	_hud.visible = false
	var fige := monde.heros.fige
	monde.heros.fige = true
	var d := _ouvre_dialogue(scene)
	d.finie.connect(func() -> void:
		monde.heros.fige = fige
		_hud.visible = true)
	return d


## Une cinématique par-dessus la partie : commandes rangées, héros figé, puis tout revient et la suite commence.
func filme(recette: Callable, suite := Callable()) -> Cinema:
	_relache()
	_radio.vide()
	_hud.visible = false
	var fige := monde.heros.fige
	monde.heros.fige = true
	var c := Cinema.new()
	c.interface = self
	c.monde = monde
	add_child(c)
	move_child(c, _voile.get_index())
	c.finie.connect(func() -> void:
		monde.heros.fige = fige
		_hud.visible = true
		if suite.is_valid():
			suite.call())
	c.joue(recette)
	return c


## Depuis le menu : ce que Josette raconte.
func revoit_intro() -> void:
	_rideau(func() -> void:
		_menu.visible = false
		var films := FilmsMission.pour(monde)
		filme(films.flashback, func() -> void:
			films.queue_free()
			montre_menu()))


func _ouvre_dialogue(scene: String) -> SceneDialogue:
	var d := SceneDialogue.new()
	d.interface = self
	add_child(d)
	move_child(d, _voile.get_index())
	d.joue(scene)
	d.finie.connect(func() -> void:
		Jeu.scenes_vues[scene] = true
		Jeu.enregistre())
	return d


# --- Film ou dessin ? ----------------------------------------------------------

## Le même moment des dialogues, joué en film ou dessiné en plein écran : Po compare. La dernière façon choisie sert dans l'histoire.
func compare_images() -> void:
	var deja := monde is Debut
	_ouvre_popup("FILM OU DESSIN ?", [
		_ligne("Le même moment, de deux façons. Laquelle garde-t-on ?" if deja else "Ibrek remercie la table de pépé. Le même moment, de deux façons."),
		_bouton("Voir en cinématique", JAUNE, _montre_extrait.bind(0), 460.0),
		_bouton("Voir en illustration", Color(1.0, 0.68, 0.4), _montre_extrait.bind(1), 460.0),
		_ligne("La dernière que tu regardes sera celle de l'histoire.\nÇa se change aussi dans les réglages.", 20),
		_bouton("Retour au menu" if deja else "Retour", Color(0.45, 0.75, 0.9), func() -> void:
			Debut.extrait = ""
			_ferme_popup()
			if deja:
				_rideau(func() -> void: recommencer.emit()), 460.0),
	])


func _montre_extrait(facon: int) -> void:
	Jeu.reglages.moments = facon
	_ferme_popup()
	Debut.extrait = "extrait_table"
	_rideau(func() -> void:
		if not monde is Debut:
			demarre(-5)
		_hud.visible = false
		_ouvre_dialogue(Debut.extrait).finie.connect(func() -> void:
			Jeu.enregistre()  # Seulement une fois vu jusqu'au bout : une panne ne doit pas revenir dans l'histoire.
			compare_images()))


# --- Mission ------------------------------------------------------------------

func _sur_mission(m: Mission) -> void:
	m.radio.connect(_radio.dit)
	m.scene.connect(func(nom: String, suite: Callable) -> void:
		_radio.vide()
		dialogue(nom).finie.connect(suite))
	m.film.connect(filme)
	if monde.histoire:  # Pas de « Rejouer » ici : l'histoire continue, et la planche arrive.
		m.terminee.connect(func(f: Facture) -> void: montre_facture(f, [
			_bouton("Continuer l'histoire", JAUNE, func() -> void:
				_reprend()
				_donne_planche(), 460.0),
			_bouton("Retour au menu", ROUGE, _quitte, 360.0)]))
	else:
		m.terminee.connect(func(_f: Facture) -> void: Sauvegarde.efface("mission"))
		m.terminee.connect(func(f: Facture) -> void: montre_facture(f, [
			_bouton("Continuer librement", JAUNE, func() -> void:
				m.rends_la_main()
				_reprend(), 360.0),
			_bouton("Rejouer la mission", Color(0.4, 0.82, 0.95), func() -> void: _rejoue(-3), 360.0),
			_bouton("Retour au menu", ROUGE, _quitte, 360.0)]))
	if m.reprise:
		if not monde.sauvegarde.existe() and m.etape == Mission.E.CAISSES and m._attend:
			m.debute.call_deferred()
		return
	if _encore:  # Il vient de la finir : on ne lui remontre pas tout.
		_encore = false
		m.directe = true


## Le village suivant est loin : c'est là que l'histoire donne la planche volante.
func _donne_planche() -> void:
	var m := monde
	dialogue("histoire_planche").finie.connect(func() -> void:
		m.heros.planche.verrouillee = false
		_planche_connue = false
		_planche_dite = true
		_presse_planche = 1.0
		m.mission.rends_la_main()
		Jeu.son("niveau", 0.0, 0.8)
		Jeu.vibre(80)
		_montre_banniere("PLANCHE VOLANTE !", "Touche PLANCHE à droite pour sauter dessus, où tu veux", 3.4))


func montre_facture(f: Facture, boutons: Array) -> void:
	_relache()
	_ferme_popup(false)
	get_tree().paused = true
	var p := FeuilleFacture.new()
	p.interface = self
	p.facture = f
	p.boutons = boutons
	_popup = p
	add_child(p)
	move_child(p, _voile.get_index())


func _rejoue(quoi: int) -> void:
	_ferme_popup()
	_encore = true
	_rideau(func() -> void: rejouer.emit(quoi))


# --- Ma carte ------------------------------------------------------------------

## La mapmonde retouchée sur le PC (voir editeur.gd) : la recevoir, la relire d'un fichier, ou revenir à celle du jeu.
func _popup_carte() -> void:
	var c := Carte.courante()
	var contenu := [_ligne("Retouche le monde sur ton PC avec l'éditeur,\npuis reçois-le ici.", 24)]
	if Carte.recue_en_place():
		var t := Time.get_datetime_dict_from_unix_time(int(c.date) + Time.get_time_zone_from_system().bias * 60)
		contenu.append(_ligne("Ta carte du %d/%02d à %dh%02d est en place." % [t.day, t.month, t.hour, t.minute], 22))
	contenu.append(_bouton("Recevoir du PC", JAUNE, _recois_carte))
	if DisplayServer.has_feature(DisplayServer.FEATURE_NATIVE_DIALOG_FILE):
		contenu.append(_bouton("Ouvrir un fichier", Color(0.45, 0.75, 0.9), _ouvre_carte))
	if Carte.recue_en_place():
		contenu.append(_bouton("Remettre la carte du jeu", ROUGE, func() -> void:
			Carte.oublie_recue()
			_carte_changee("LA CARTE DU JEU", "Le monde est redevenu comme avant.")))
	contenu.append(_bouton("Retour", Color(0.8, 0.77, 0.72), _ferme_popup))
	_ouvre_popup("MA CARTE", contenu)


func _recois_carte() -> void:
	var points := _ligne("Je cherche le PC", 28)
	var p := Partage.new()
	if ou_crier.size():
		p.ou_crier = ou_crier
	_ouvre_popup("RÉCEPTION", [
		_ligne("Sur le PC, dans l'éditeur, appuie sur\n« Envoyer au téléphone ».", 24), points,
		_ligne("Les deux doivent être sur le même Wi-Fi.", 21),
		_bouton("Annuler", Color(0.8, 0.77, 0.72), _popup_carte),
	])
	_popup.add_child(p)  # Fermer la fenêtre arrête la recherche.
	var tw := points.create_tween().set_loops()
	for k in 4:
		tw.tween_callback(func() -> void: points.text = "Je cherche le PC" + ".".repeat(k))
		tw.tween_interval(0.35)
	p.recue.connect(_prends_carte)
	p.rate.connect(func(pourquoi: String) -> void:
		var l := _ligne(pourquoi, 24)
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size.x = 640
		_ouvre_popup("RATÉ", [l, _bouton("Réessayer", JAUNE, _recois_carte), _bouton("Retour", Color(0.8, 0.77, 0.72), _popup_carte)]))
	p.cherche()


func _ouvre_carte() -> void:
	DisplayServer.file_dialog_show("Choisis ta carte", "", "", false, DisplayServer.FILE_DIALOG_MODE_OPEN_FILE, PackedStringArray(["*.json;Carte;application/json"]),
		func(ok: bool, chemins: PackedStringArray, _filtre: int) -> void:
			if not ok or chemins.is_empty():
				return
			var c := Carte.ouvre(chemins[0])
			if c:
				_prends_carte.call_deferred(c)
			else:
				_ouvre_popup.call_deferred("RATÉ", [_ligne("Ce fichier n'est pas une carte de l'éditeur.\nIl s'appelle monde.json.", 24), _bouton("Retour", JAUNE, _popup_carte)]))


func _prends_carte(c: Carte) -> void:
	if not c.garde_recue():
		_ouvre_popup("RATÉ", [_ligne("Impossible de garder la carte sur ce téléphone.", 24), _bouton("Retour", JAUNE, _popup_carte)])
		return
	_carte_changee("NOUVELLE CARTE !", "Ton monde est en place.\nLance « Jeu libre » pour le visiter.")


## Le monde se refait derrière un rideau, puis on le dit.
func _carte_changee(titre: String, texte: String) -> void:
	_ferme_popup()
	_rideau(func() -> void: carte_changee.emit())
	await get_tree().create_timer(1.1).timeout
	if _menu.visible and _popup == null:
		_ouvre_popup(titre, [_ligne(texte), _bouton("Super", JAUNE, _ferme_popup)])


# --- Banc d'essai --------------------------------------------------------------

func _explique_mesure() -> void:
	_ouvre_popup("COMBIEN DE DÉBRIS ?", [
		_ligne("Des débris tombent, de plus en plus nombreux,\net le jeu mesure la fluidité."),
		_ligne("Environ 3 minutes au plus. Ça va finir par saccader : c'est voulu.\nNe touche à rien et ne quitte pas le jeu.\nCoupe l'économie d'énergie avant de commencer.", 21),
		_bouton("Lancer la mesure", JAUNE, func() -> void:
			_ferme_popup()
			_rideau(func() -> void:
				_menu.visible = false
				mesurer.emit())),
		_bouton("Plus tard", Color(0.8, 0.77, 0.72), _ferme_popup),
	])


func montre_mesures(series: Array, rapport: String) -> void:
	var grille := GridContainer.new()
	grille.columns = 5
	grille.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	grille.add_theme_constant_override("h_separation", 34)
	grille.add_theme_constant_override("v_separation", 1)
	for t: String in ["débris", "ombres", "creux", "sans ombres", "creux"]:
		grille.add_child(_ligne(t, 20))
	for k in maxi(series[0].size(), series[1].size()):
		var n: int = (series[0] if k < series[0].size() else series[1])[k].debris
		grille.add_child(_ligne(str(n), 24))
		for s: Array in series:
			for c: String in ["ips", "creux"]:
				var l := _ligne("%.0f" % s[k][c] if k < s.size() else "-", 24)
				if k < s.size():
					l.add_theme_color_override("font_color", _teinte_ips(s[k][c]))
				grille.add_child(l)
	var copier := _bouton("Copier les chiffres", JAUNE, Callable())
	copier.pressed.connect(func() -> void:
		DisplayServer.clipboard_set(rapport)
		copier.text = "Copié !")
	var bas := HBoxContainer.new()
	bas.alignment = BoxContainer.ALIGNMENT_CENTER
	bas.add_theme_constant_override("separation", 14)
	bas.add_child(copier)
	bas.add_child(_bouton("Retour au menu", ROUGE, _quitte))
	_ouvre_popup("RÉSULTATS", [_ligne("Images par seconde : moyenne, puis creux", 20), grille, bas])


func mesure_interrompue() -> void:
	_ouvre_popup("MESURE ARRÊTÉE", [
		_ligne("Elle ne compte que si elle va jusqu'au bout\nsans quitter le jeu."),
		_bouton("Retour au menu", JAUNE, _quitte),
	])


func _teinte_ips(v: float) -> Color:
	if v >= 55.0:
		return Color(0.1, 0.45, 0.2)
	return Color(0.62, 0.38, 0.0) if v >= 30.0 else Color(0.75, 0.12, 0.12)


# --- Popups --------------------------------------------------------------------

## gauche : début de la zone où le panneau se centre (0 = tout l'écran) ; sombre : opacité du fond.
func _ouvre_popup(titre: String, contenu: Array, coul := CREME, gauche := 0.0, sombre := 0.6, anime := true) -> void:
	_ferme_popup(false)
	var fond := ColorRect.new()
	fond.color = Color(ENCRE, 0.0 if anime else sombre)
	fond.set_anchors_preset(Control.PRESET_FULL_RECT)
	fond.theme = _hud.theme
	add_child(fond)
	move_child(fond, _voile.get_index())
	_popup = fond
	var centre := CenterContainer.new()
	centre.set_anchors_preset(Control.PRESET_FULL_RECT)
	centre.anchor_left = gauche
	fond.add_child(centre)
	var p := PanelContainer.new()
	var cadre := _cadre(coul, 30, 6)
	cadre.set_content_margin_all(26)
	cadre.shadow_color = Color(0, 0, 0, 0.35)
	cadre.shadow_size = 18
	p.add_theme_stylebox_override("panel", cadre)
	centre.add_child(p)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 11)
	p.add_child(v)
	var t := Label.new()
	t.text = titre
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_texte(t, 60, JAUNE, true)
	v.add_child(t)
	for c: Control in contenu:
		v.add_child(c)
	if not anime:  # On change juste de rayon : la fenêtre reste en place.
		return
	await get_tree().process_frame
	if not is_instance_valid(p):
		return
	p.pivot_offset = p.size / 2
	p.scale = Vector2.ONE * 0.6
	p.rotation = -0.05
	var tw := p.create_tween().set_parallel().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(p, "scale", Vector2.ONE, 0.32)
	tw.tween_property(p, "rotation", 0.0, 0.32)
	tw.tween_property(fond, "color:a", sombre, 0.2)


func _ferme_popup(anime := true) -> void:
	if _popup == null:
		return
	var f := _popup
	_popup = null
	if not anime:
		f.queue_free()
		return
	f.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var tw := f.create_tween()
	tw.tween_property(f, "modulate:a", 0.0, 0.16)
	tw.tween_callback(f.queue_free)


func _ligne(texte: String, taille := 25) -> Label:
	var l := Label.new()
	l.text = texte
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.add_theme_font_size_override("font_size", taille)
	l.add_theme_color_override("font_color", ENCRE)
	return l


func pause() -> void:
	if get_tree().paused:
		return
	_relache()
	get_tree().paused = true
	_popup_pause()


func _popup_pause() -> void:
	if poursuite.en_cours():
		poursuite.pause()
		return
	if defis.en_cours():
		_ouvre_popup("PAUSE", [
			_ligne("%s\n%s" % [defis.terrain().fiche.regle, defis.terrain().fiche.conseil], 22),
			_bouton("Reprendre", JAUNE, _reprend),
			_bouton("Recommencer", Color(1.0, 0.68, 0.4), func() -> void: defis.part(defis.terrain().rang, true)),
			_bouton("Réglages", Color(0.45, 0.75, 0.9), _reglages),
			_bouton("Quitter le défi", ROUGE, func() -> void: quitter_defi.emit())])
		return
	var contenu := [
		_ligne("Même les murs soufflent un peu."),
		_bouton("Reprendre", JAUNE, _reprend),
		_bouton("Réglages", Color(0.45, 0.75, 0.9), _reglages),
		_bouton("Retour au menu", ROUGE, _quitte),
	]
	if plan.disponible():  # Côte à côte : le menu garde sa hauteur.
		var rang := HBoxContainer.new()
		rang.add_theme_constant_override("separation", 10)
		rang.add_child(_bouton("Quêtes", Color(1.0, 0.68, 0.4), quetes.carnet.bind(true), 160.0))
		rang.add_child(_bouton("Carte", Color(0.72, 0.6, 0.95), plan.ouvre.bind(true), 160.0))
		for b: Button in rang.get_children():
			b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		contenu.insert(2, rang)
	else:
		contenu.insert(2, _bouton("Carnet de quêtes", Color(1.0, 0.68, 0.4), quetes.carnet.bind(true)))
	var p := monde.passages
	if not p.lieux.is_empty() or not monde.barrages.lieux.is_empty():
		contenu.insert(3, _bouton("Passages : %d sur %d" % [p.ouverts() + monde.barrages.ouverts(), p.lieux.size() + monde.barrages.sur.size()], Color(0.55, 0.85, 0.5), _popup_passages))
	_ouvre_popup("PAUSE", contenu)


## Les chemins fermés déjà vus : où ils sont, et ce qu'il manque pour y entrer.
func _popup_passages() -> void:
	var p := monde.passages
	var g := monde.barrages
	var contenu: Array = [_ligne("Les grands barrages : la suite de l'histoire est derrière.", 22)]
	for k: int in g.sur:
		var l := g.lieux[k]
		var fiche: Dictionary = Barrages.LIEUX[k]
		var etat := "Ouvert" if l.ouvert else ("Tu as %s !" % fiche.outil if l.outil else String(fiche.source))
		contenu.append(_rang_passage(fiche.nom, etat, l.ouvert, l.outil))
	if not p.lieux.is_empty():
		contenu.append(_ligne("Les grottes barrées : on y revient plus costaud.", 22))
	var grille := GridContainer.new()
	grille.columns = 2
	grille.add_theme_constant_override("h_separation", 10)
	grille.add_theme_constant_override("v_separation", 8)
	contenu.append(grille)
	for k in p.lieux.size():
		var l := p.lieux[k]
		var fiche: Dictionary = Passages.LIEUX[k]
		var bon := p.peut(k)
		var etat := String(fiche.ou)
		if l.ouvert:
			etat = "Ouvert" if l.pris else "Ouverte : il reste un trésor au fond"
		elif l.annonce:
			var manque: String = "Force %d" % fiche.force if fiche.force > 0 else String(Passages.CLES[fiche.cle].ou)
			etat = "Tu peux le casser !" if bon else "%s : %s" % [fiche.mur, manque]
		grille.add_child(_rang_passage(fiche.nom if l.annonce or l.ouvert else "Pas encore trouvé", etat, l.ouvert, bon and l.annonce, true))
	contenu.append(_bouton("Retour", Color(0.45, 0.75, 0.9), _popup_pause))
	_ouvre_popup("PASSAGES", contenu)


## Vert : ouvert. Jaune : il a ce qu'il faut.
func _rang_passage(nom: String, etat: String, ouvert: bool, bon: bool, petit := false) -> PanelContainer:
	var c := PanelContainer.new()
	var s := _cadre(Color(0.72, 0.92, 0.66) if ouvert else (Color(1.0, 0.9, 0.5) if bon else Color(0.94, 0.9, 0.84)), 14, 3)
	s.set_content_margin_all(7)
	s.content_margin_left = 16
	s.content_margin_right = 16
	c.add_theme_stylebox_override("panel", s)
	c.custom_minimum_size.x = 435 if petit else 880
	var boite: BoxContainer = VBoxContainer.new() if petit else HBoxContainer.new()
	boite.add_theme_constant_override("separation", 0 if petit else 24)
	c.add_child(boite)
	var t := _ligne(nom, 21 if petit else 24)
	t.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
	boite.add_child(t)
	var e := _ligne(etat, 17 if petit else 21)
	e.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT if petit else HORIZONTAL_ALIGNMENT_RIGHT
	boite.add_child(e)
	return c


## Fiche du héros : la caméra passe devant lui, et chaque choix se voit aussitôt.
## ecran : ce qui s'ouvre à droite, sa fiche ou sa garde-robe.
func fiche(ecran := _popup_fiche) -> void:
	if not _joue() or _a_part():
		return
	_relache()
	get_tree().paused = true
	_hud.visible = false
	var cam := monde.camera
	_vue_jeu = cam.global_transform
	var h := monde.heros
	var e := Puissance.echelle(monde.niveau)
	var vise := h.global_position + Vector3.UP * 1.35 * e
	var mieux := Vector3.ZERO
	var loin := 0.0
	for a: float in [0.35, -0.35, 0.9, -0.9, 1.6, -1.6, 2.6, -2.6]:  # Le premier angle dégagé.
		var d := h.avant().rotated(Vector3.UP, a) + Vector3.UP * 0.12
		var q := PhysicsRayQueryParameters3D.create(vise, vise + d * 7.5 * e, 1 | 2 | 128)
		var r := h.get_world_3d().direct_space_state.intersect_ray(q)
		var l := 6.4 * e if r.is_empty() else minf(6.4 * e, vise.distance_to(r.position) - 0.6)
		if l > loin + 0.5:
			loin = l
			mieux = d
	_vue_dir = mieux.normalized()
	_vue_loin = loin
	cadre_heros()
	var pos := vise + _vue_dir * loin
	_lampe = OmniLight3D.new()  # Un peu de lumière de face, sinon il pose à contre-jour.
	_lampe.omni_range = 16.0
	_lampe.omni_attenuation = 0.4
	_lampe.light_energy = 0.0
	_lampe.position = pos + Vector3.UP * 2.0
	monde.add_child(_lampe)
	_lampe.create_tween().set_pause_mode(Tween.TWEEN_PAUSE_PROCESS).tween_property(_lampe, "light_energy", 0.75, 0.4)
	ecran.call()


## Le regard se pose à cette hauteur du héros, plus ou moins près. Il se tient à gauche, le panneau à droite.
func cadre_heros(haut := 1.35, pres := 1.0) -> void:
	var vise := monde.heros.global_position + Vector3.UP * haut * Puissance.echelle(monde.niveau)
	var loin := _vue_loin * pres
	var but := Transform3D(Basis.looking_at(-_vue_dir), vise + _vue_dir * loin)
	but.origin += but.basis.x * loin * 0.44
	if _cadrage:
		_cadrage.kill()
	_cadrage = create_tween().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	_cadrage.tween_property(monde.camera, "global_transform", but, 0.45)


func _dit_force() -> String:
	var f := monde.heros.force(monde.niveau)
	var k := Puissance.fauchables(f)
	if k == 4:
		return "Puissance %d : il fauche tout d'un coup, même l'acier" % f
	return "Puissance %d : il fauchera %s d'un coup à %d" % [f, Puissance.MATIERES[k], Puissance.FORCES[k]]


func _popup_fiche() -> void:
	var h := monde.heros
	var c := h.carrure
	var reste := _ligne("", 23)
	var detail := _ligne("", 21)
	detail.custom_minimum_size = Vector2(610, 28)
	var majs: Array[Callable] = []
	var maj := func() -> void:
		for m in majs:
			m.call()
	var stats := GridContainer.new()
	stats.columns = 3
	stats.add_theme_constant_override("h_separation", 18)
	stats.add_theme_constant_override("v_separation", 4)
	for k in 3:
		var nom := _ligne(Carrure.NOMS[k], 26)
		nom.custom_minimum_size.x = 185
		nom.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
		var intitule := VBoxContainer.new()
		intitule.add_theme_constant_override("separation", -5)
		intitule.add_child(nom)
		var gain := _ligne("", 18)
		gain.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
		gain.add_theme_color_override("font_color", Carrure.COULEURS[k].darkened(0.25))
		intitule.add_child(gain)
		stats.add_child(intitule)
		var j := Control.new()
		j.custom_minimum_size = Vector2(340, 54)
		j.draw.connect(func() -> void:
			j.draw_style_box(_boite_ronde(ENCRE, 10), Rect2(0, 11, 332, 32))
			for i in Carrure.MAX:
				j.draw_style_box(_boite_ronde(Carrure.COULEURS[k] if i < c.stats[k] else Color(0.8, 0.77, 0.72), 3), Rect2(5 + i * 13, 16, 10, 22)))
		stats.add_child(j)
		var ajoute := func() -> void:
			if c.ajoute(k):
				h.sculpte()
				Jeu.son("pret", -2.0, 0.8 + 0.06 * c.part(k))
				detail.text = c.replique(k) if k != Carrure.C.FORCE else _dit_force()
				maj.call()
		var b := _petit("+", Carrure.COULEURS[k], 84, ajoute)
		b.button_down.connect(func() -> void: _tient(b, ajoute))
		b.add_theme_font_size_override("font_size", 32)
		stats.add_child(b)
		majs.append(func() -> void:
			b.disabled = c.points == 0 or c.stats[k] >= Carrure.MAX
			nom.text = "%s %d" % [Carrure.NOMS[k], c.stats[k]]
			gain.text = c.effet(k)
			j.queue_redraw())
	majs.append(func() -> void:
		reste.text = "Prochain niveau, prochain muscle." if c.points == 0 else ("1 point de muscle à placer" if c.points == 1 else "%d points de muscle à placer" % c.points))
	var tenue := garde_robe.resume()
	maj.call()
	var pied := HBoxContainer.new()
	pied.add_theme_constant_override("separation", 14)
	var pts := h.competences.points
	pied.add_child(_bouton("Compétences" + (" (%d)" % pts if pts > 0 else ""), Color(0.45, 0.75, 0.9), _popup_competences, 270))
	pied.add_child(_bouton("Retourner casser", JAUNE, _ferme_fiche, 310))
	pied.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	detail.text = _dit_force()
	_ouvre_popup("LE COSTAUD", [reste, stats, detail, tenue, pied], CREME, 0.42, 0.0)
	garde_robe.pose_sur(_popup)


## L'arbre de compétences. Ouvert depuis la fiche, il y revient ; depuis le jeu, il rend la main.
func _popup_competences(depuis_fiche := true) -> void:
	var c := monde.heros.competences
	var a := Arbre.new()
	a.c = c
	a.police = _police
	a.titre = _titre_police
	var cote := VBoxContainer.new()
	cote.custom_minimum_size = Vector2(368, 0)
	cote.add_theme_constant_override("separation", 10)
	var reste := _ligne("", 25)
	var film := FilmCompetence.new()
	film.police = _police
	film.titre = _titre_police
	film.loupe = true
	film.custom_minimum_size = Vector2(368, 207)
	film.touche.connect(func() -> void: _agrandit_film(film))
	var carte := PanelContainer.new()
	carte.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var textes := VBoxContainer.new()
	textes.alignment = BoxContainer.ALIGNMENT_CENTER
	textes.add_theme_constant_override("separation", 5)
	carte.add_child(textes)
	var nom := _ligne("", 28)
	var effet := _ligne("", 20)
	var dit := _ligne("", 18)
	for l: Label in [nom, effet, dit]:
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size.x = 330
		textes.add_child(l)
	dit.modulate.a = 0.7
	var apprendre := _bouton("", JAUNE, Callable(), 238)
	apprendre.add_theme_font_size_override("font_size", 21)
	var gris := _cadre(Color(0.8, 0.77, 0.72))
	apprendre.add_theme_stylebox_override("disabled", gris)
	apprendre.add_theme_color_override("font_disabled_color", Color(ENCRE, 0.6))
	var montre := func(s: int) -> void:
		reste.text = "%d point%s à dépenser" % [c.points, "s" if c.points > 1 else ""] if c.points > 0 else "Des points à chaque niveau"
		film.montre(s)
		var n: Dictionary = Competences.ARBRE[s]
		var coul: Color = Competences.COULEURS[n.b]
		var r := c.rang(s)
		var su := r > 0
		var manque := c.manque(s)
		var p := Competences.prix(s, mini(r + 1, Competences.RANGS))
		nom.text = n.nom + (" %d" % r if su else "")
		effet.text = ("Rang %d : " % (r + 1) if su and r < Competences.RANGS else "") + Competences.effet(s, mini(r + 1, Competences.RANGS))
		dit.text = "« %s »" % Competences.REPLIQUES[s]
		dit.visible = su and Competences.effet(s, mini(r + 1, Competences.RANGS)).length() < 70
		carte.add_theme_stylebox_override("panel", _cadre(coul.lerp(CREME, 0.45 if su else 0.75), 18, 4))
		apprendre.disabled = manque != ""
		apprendre.text = manque if manque != "" else "%s (%d pt%s)" % ["Améliorer" if su else "Apprendre", p, "s" if p > 1 else ""]
	var bat := func(quoi: Control, k: float) -> void:
		quoi.pivot_offset = quoi.size / 2
		quoi.create_tween().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).tween_property(quoi, "scale", Vector2.ONE, 0.25).from(Vector2.ONE * k)
	a.choisie.connect(func(s: int) -> void:
		Jeu.son("clic", -4.0)
		montre.call(s)
		bat.call(film, 0.94)
		bat.call(carte, 0.94))
	apprendre.pressed.connect(func() -> void:
		if c.apprend(a.choix):
			a.fete(a.choix)
			Jeu.son("pret", 0.0, 1.0 + 0.1 * Competences.ARBRE[a.choix].y)
			Jeu.vibre(25)
			montre.call(a.choix)
			bat.call(carte, 1.1))
	cote.add_child(reste)
	cote.add_child(film)
	cote.add_child(carte)
	var pied := HBoxContainer.new()
	pied.add_theme_constant_override("separation", 10)
	pied.add_child(apprendre)
	var retour := _bouton("Retour", Color(0.72, 0.9, 0.62), _popup_fiche if depuis_fiche else _reprend, 120)
	retour.add_theme_font_size_override("font_size", 23)
	pied.add_child(retour)
	cote.add_child(pied)
	# On ouvre sur ce qu'il peut apprendre tout de suite, sinon sur la prochaine à venir.
	var ordre := Competences.ARBRE.keys()
	ordre.sort_custom(func(x: int, y: int) -> bool: return Competences.ARBRE[x].niv < Competences.ARBRE[y].niv)
	a.choix = ordre[0]
	for passe in 3:  # Du moins au plus intéressant : à venir, à améliorer, à apprendre.
		for s: int in ordre:
			if not c.au_max(s) and (passe == 0 or c.manque(s) == "") and (passe < 2 or not c.sait(s)):
				a.choix = s
				break
	montre.call(a.choix)
	var tout := HBoxContainer.new()
	tout.add_theme_constant_override("separation", 14)
	tout.add_child(a)
	tout.add_child(cote)
	_ouvre_popup("IL APPREND", [tout], CREME, 0.0, 0.35)


## Le film d'une compétence en grand : il sort de sa petite case, et y retourne quand on touche l'écran.
func _agrandit_film(petit: FilmCompetence) -> void:
	if not FilmCompetence.existe(petit.s) or _popup == null:
		return
	Jeu.son("clic", -4.0)
	petit.arrete(true)
	var n: Dictionary = Competences.ARBRE[petit.s]
	var voile := ColorRect.new()
	voile.name = "GrandFilm"
	voile.color = Color(ENCRE, 0.0)
	voile.set_anchors_preset(Control.PRESET_FULL_RECT)
	_popup.add_child(voile)
	var ecran := voile.get_viewport_rect().size
	var film := FilmCompetence.new()
	film.police = _police
	film.titre = _titre_police
	var de := petit.get_global_rect()
	var l := minf(960.0, (ecran.y - 180.0) * 16.0 / 9.0)
	var vers := Rect2((ecran.x - l) / 2, 80, l, l * 9.0 / 16.0)
	voile.add_child(film)
	film.montre(petit.s)
	var nom := Label.new()
	nom.text = n.nom.to_upper()
	nom.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_texte(nom, 52, Competences.COULEURS[n.b].lightened(0.25), true)
	nom.position = Vector2(vers.position.x, 6)
	nom.size.x = l
	voile.add_child(nom)
	var effet := Label.new()
	_texte(effet, 25, CREME)
	effet.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	effet.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	effet.position = Vector2(vers.position.x + 6, vers.end.y + 12)
	effet.size = Vector2(l - 210, 76)
	voile.add_child(effet)
	var dit := func() -> void: effet.text = "Rang %d : %s" % [film.rang(), Competences.effet(film.s, film.rang())]
	dit.call()
	var ferme := func() -> void:
		if voile.has_meta("ferme"):
			return
		voile.set_meta("ferme", true)
		Jeu.son("clic", -6.0)
		var tw := voile.create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
		tw.tween_property(film, "position", petit.get_global_rect().position, 0.22)
		tw.tween_property(film, "size", petit.size, 0.22)
		tw.tween_property(voile, "color:a", 0.0, 0.22)
		for x: Control in voile.get_children():
			if x != film:
				tw.tween_property(x, "modulate:a", 0.0, 0.12)
		tw.chain().tween_callback(func() -> void:
			petit.arrete(false)
			voile.queue_free())
	var retour := _bouton("Retour", Color(0.72, 0.9, 0.62), ferme, 180)
	retour.position = Vector2(vers.end.x - 180, vers.end.y + 14)
	voile.add_child(retour)
	film.touche.connect(ferme)
	voile.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed:
			ferme.call())
	film.change_rang.connect(func() -> void:
		dit.call()
		effet.create_tween().tween_property(effet, "modulate:a", 1.0, 0.25).from(0.0))
	film.position = de.position
	film.size = de.size
	for x: Control in [nom, effet, retour]:
		x.modulate.a = 0.0
	var tw := voile.create_tween().set_parallel().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(film, "position", vers.position, 0.35)
	tw.tween_property(film, "size", vers.size, 0.35)
	tw.tween_property(voile, "color:a", 0.88, 0.25).set_trans(Tween.TRANS_LINEAR)
	for x: Control in [nom, effet, retour]:
		tw.tween_property(x, "modulate:a", 1.0, 0.2).set_delay(0.2).set_trans(Tween.TRANS_LINEAR)


## Le bouton qui bat sous le médaillon quand une compétence est à portée.
func _pos_arbre() -> Vector2:
	return Vector2(lerpf(-60.0, 56.0, ease(_arbre_vu, 0.3)), 152)


func arbre() -> void:
	if not _joue():
		return
	_relache()
	get_tree().paused = true
	_popup_competences(false)


## Sous l'eau : un voile bleu, plus sombre vers le bas, et des rais de lumière qui se balancent.
func _dessine_sous_l_eau() -> void:
	var a := monde.camera.sous_l_eau
	if a < 0.01:
		return
	var t := _hud.size
	var temps := Time.get_ticks_msec() * 0.001
	var haut := Color(0.25, 0.8, 1.0, 0.12 * a)
	var bas := Color(0.02, 0.2, 0.5, 0.42 * a)
	_hud.draw_polygon(PackedVector2Array([Vector2.ZERO, Vector2(t.x, 0), t, Vector2(0, t.y)]), PackedColorArray([haut, haut, bas, bas]))
	for k in 5:
		var x := t.x * (0.08 + 0.21 * k) + 40.0 * sin(temps * 0.5 + k * 1.9)
		var l := 26.0 + 20.0 * sin(temps * 0.8 + k * 2.3)
		var clair := Color(0.85, 1.0, 1.0, (0.1 + 0.05 * sin(temps * 1.1 + k)) * a)
		var p := t.y * (0.55 + 0.12 * sin(k * 2.7))
		_hud.draw_polygon(PackedVector2Array([Vector2(x - l, 0), Vector2(x + l, 0), Vector2(x + l * 2.2 - 150, p), Vector2(x - l * 1.6 - 150, p)]), PackedColorArray([clair, clair, Color(clair, 0.0), Color(clair, 0.0)]))


## Un coup reçu rougit les bords, d'autant plus qu'il a fait mal.
func _dessine_douleur() -> void:
	var a := monde.heros.douleur
	if a < 0.02:
		return
	var t := _hud.size
	var vif := Color(0.95, 0.12, 0.1, 0.55 * a)
	var rien := Color(vif, 0.0)
	var e := 60.0 + 80.0 * a
	var dehors := [Vector2.ZERO, Vector2(t.x, 0), t, Vector2(0, t.y)]
	var dedans := [Vector2(e, e), Vector2(t.x - e, e), t - Vector2(e, e), Vector2(e, t.y - e)]
	for k in 4:
		var s := (k + 1) % 4
		_hud.draw_polygon(PackedVector2Array([dehors[k], dehors[s], dedans[s], dedans[k]]), PackedColorArray([vif, vif, rien, rien]))


func _dessine_pieces() -> void:
	var n := monde.pieces
	if n > _pieces_vues:
		_pieces_bat = 1.0
	_pieces_vues = n
	_pieces_bat = maxf(0.0, _pieces_bat - get_process_delta_time() * 5.0)
	var p := Vector2(_hud.size.x - (200 if plan.disponible() else 128), 52)
	_disque(p, 17.0 + 5.0 * _pieces_bat, JAUNE)
	_hud.draw_circle(p, 9.0 + 3.0 * _pieces_bat, Color(1.0, 0.93, 0.6), true, -1, true)
	var l := _police.get_string_size(str(n), HORIZONTAL_ALIGNMENT_LEFT, -1, 28).x
	_mot(p + Vector2(-30 - l / 2, 0), str(n), 28, CREME)


## Il va taper chez des gens : le drapeau vert vient s'agiter au-dessus de sa tête.
func _dessine_habite() -> void:
	var a := monde.voisinage.alerte
	if a <= 0.0:
		return
	var e := Puissance.echelle(monde.niveau)
	var p := monde.camera.unproject_position(monde.heros.vue() + Vector3.UP * 3.3 * e).clamp(Vector2(260, 190), _hud.size - Vector2(480, 260))
	p.x += 4.0 * sin(Time.get_ticks_msec() * 0.03)
	var t := Vector2(236, 50) * ease(a, 0.3)
	_hud.draw_style_box(_boite_ronde(ENCRE, 18), Rect2(p - t / 2 - Vector2(5, 5), t + Vector2(10, 14)))
	_hud.draw_style_box(_boite_ronde(Voisinage.VERT, 14), Rect2(p - t / 2, t))
	if a < 0.6:
		return
	var c := p + Vector2(-92, 0)
	for s: float in [-1.0, 1.0]:
		_hud.draw_circle(c + Vector2(6 * s, -4), 8, CREME, true, -1, true)
	_hud.draw_colored_polygon(PackedVector2Array([c + Vector2(-13, 0), c + Vector2(13, 0), c + Vector2(0, 15)]), CREME)
	_mot(p + Vector2(18, 0), "ON Y HABITE !", 27, CREME, _titre_police)


## La tête des habitants, sous la bourse, dès qu'il a cassé chez eux : de moins en moins contente.
func _dessine_humeur() -> void:
	var v := monde.voisinage
	var dt := get_process_delta_time()
	_humeur_vue = move_toward(_humeur_vue, 1.0 if v.colere > 0.5 or v.ardoise > 0 else 0.0, dt * 3.0)
	if v.colere > _colere_vue + 0.5:
		_humeur_bat = 1.0
	_colere_vue = move_toward(_colere_vue, v.colere, dt * 60.0) if v.colere > _colere_vue else v.colere
	_humeur_bat = maxf(0.0, _humeur_bat - dt * 2.5)
	if _humeur_vue <= 0.0:
		return
	var a := ease(_humeur_vue, 0.3)
	var u := v.colere / 100.0
	var p := Vector2(_hud.size.x - 128 + 5.0 * _humeur_bat * sin(Time.get_ticks_msec() * 0.05), 112)
	var r := (22.0 + 6.0 * _humeur_bat) * a
	_disque(p, r, Color(0.55, 0.86, 0.42).lerp(JAUNE, minf(u * 2.5, 1.0)).lerp(ROUGE, clampf(u * 2.0 - 0.6, 0.0, 1.0)))
	var e := r / 22.0
	for s: float in [-1.0, 1.0]:
		_hud.draw_circle(p + Vector2(8 * s, -2) * e, 3.0 * e, ENCRE, true, -1, true)
		_hud.draw_line(p + Vector2(13 * s, -8 - 5 * u) * e, p + Vector2(4 * s, -9 + 5 * u) * e, ENCRE, 3.0 * e, true)
	var bouche := PackedVector2Array()
	for k in 9:
		var x := (k - 4) / 4.0
		bouche.append(p + Vector2(8 * x, 10 + (1.0 - x * x) * lerpf(4.0, -6.0, minf(u * 1.6, 1.0))) * e)
	_hud.draw_polyline(bouche, ENCRE, 3.0 * e, true)
	var mots: Array[String] = []
	if v.hausse() > 0:
		mots.append("prix +%d %%" % v.hausse())
	if v.ardoise > 0:
		mots.append("tu dois %d" % v.ardoise)
	for k in mots.size():
		var l := _police.get_string_size(mots[k], HORIZONTAL_ALIGNMENT_LEFT, -1, 20).x
		_mot(p + Vector2(-34 - l / 2, (k - (mots.size() - 1) * 0.5) * 25.0), mots[k], 20, CREME)


## Un anneau à côté du héros, seulement quand il n'est pas plein.
func _dessine_endurance() -> void:
	var h := monde.heros
	_endurance_vue = move_toward(_endurance_vue, 1.0 if (h.endurance < 0.995 or h.tonus > 0.0) and not h.envol.vole and not h.planche.active else 0.0, get_process_delta_time() * 4.0)
	if _endurance_vue <= 0.0:
		return
	var e := Puissance.echelle(monde.niveau)
	var cote := monde.camera.global_transform.basis.x
	var p := monde.camera.unproject_position(h.vue() + Vector3.UP * 2.1 * e + cote * 1.7 * e)
	p = p.clamp(Vector2(140, 150), _hud.size - Vector2(440, 160))
	var bat := 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.018)
	var coul := Color(1.0, 0.36, 0.28).lerp(Color(1.0, 0.7, 0.3), bat) if h.essouffle or h.endurance < 0.25 else (JAUNE if h.tonus > 0.0 else Color(0.5, 0.92, 0.35))
	var a := _endurance_vue
	_hud.draw_arc(p, 24, 0, TAU, 40, Color(ENCRE, 0.75 * a), 18, true)
	_hud.draw_arc(p, 24, -PI / 2, -PI / 2 + TAU * maxf(h.tonus / Magasin.TONUS if h.tonus > 0.0 else h.endurance, 0.01), 40, Color(coul, a), 10, true)


func _dessine_arbre() -> void:
	if _arbre_vu <= 0.0:
		return
	var p := _pos_arbre()
	var bat := sin(Time.get_ticks_msec() * 0.006)
	_disque(p, 32.0 + 2.5 * bat, Color(0.25, 0.62, 0.95))
	_hud.draw_arc(p, 38.0 + 2.5 * bat, 0, TAU, 40, Color(CREME, 0.45 + 0.35 * bat), 4, true)
	for l: Array in [[Vector2(0, 14), Vector2(0, -2)], [Vector2(0, 4), Vector2(-13, -6)], [Vector2(0, 4), Vector2(13, -6)]]:
		_hud.draw_line(p + l[0], p + l[1], CREME, 5, true)
	for q: Vector2 in [Vector2(0, -10), Vector2(-14, -9), Vector2(14, -9)]:
		_hud.draw_circle(p + q, 7, CREME, true, -1, true)
	_disque(p + Vector2(27, -25), 12, ROUGE)
	_mot(p + Vector2(27, -25), str(monde.heros.competences.points), 17, CREME)


## Un appui long répète l'action de plus en plus vite.
func _tient(b: Button, action: Callable) -> void:
	var attente := 0.4
	while true:
		await get_tree().create_timer(attente).timeout
		if not is_instance_valid(b) or b.disabled or not b.button_pressed:
			return
		action.call()
		attente = maxf(0.05, minf(attente, 0.2) * 0.85)


func _petit(texte: String, coul: Color, largeur: float, action: Callable) -> Button:
	var b := _bouton(texte, coul, action, largeur)
	b.custom_minimum_size.y = 54
	b.add_theme_font_size_override("font_size", 20)
	_coche(b, false, coul, coul)
	var gris := _cadre(Color(0.8, 0.77, 0.72), 16, 4)
	gris.set_content_margin_all(6)
	b.add_theme_stylebox_override("disabled", gris)
	b.add_theme_color_override("font_disabled_color", Color(ENCRE, 0.45))
	return b


func _coche(b: Button, oui: bool, coul: Color, sinon := Color(0.92, 0.88, 0.8)) -> void:
	for e: String in ["normal", "hover", "pressed"]:
		var s := _cadre(coul if oui else sinon, 16, 4)
		s.set_content_margin_all(6)
		b.add_theme_stylebox_override(e, s)


func _ferme_fiche() -> void:
	_ferme_popup()
	garde_robe.repose()
	if _cadrage:
		_cadrage.kill()
	if is_instance_valid(_lampe):
		_lampe.queue_free()
	var tw := create_tween().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	tw.tween_property(monde.camera, "global_transform", _vue_jeu, 0.35)
	tw.tween_callback(func() -> void:
		_hud.visible = true
		get_tree().paused = false)


## Cartes rapides : placer un point sans arrêter de jouer.
func _pos_carte(k: int) -> Rect2:
	var y := lerpf(-90.0, maxf(56.0, quetes.bas() + 6.0), ease(_cartes, 0.3))
	return Rect2(_hud.size.x / 2 - 264 + k * 180, y, 168, 62)


func _touche_carte(p: Vector2) -> bool:
	if _cartes < 0.8:
		return false
	for k in 3:
		if _pos_carte(k).grow(5).has_point(p):
			var c := monde.heros.carrure
			if c.ajoute(k):
				_carte_prise[k] = 1.0
				monde.heros.sculpte()
				Jeu.son("pret", -2.0, 0.8 + 0.06 * c.part(k))
				monde.destruction.texte(monde.heros.position + Vector3.UP * 4.0, c.replique(k), Carrure.COULEURS[k], 0.9)
			return true
	return false


func _dessine_cartes() -> void:
	if _cartes <= 0.0:
		return
	var c := monde.heros.carrure
	for k in 3:
		var r := _pos_carte(k).grow(5.0 * _carte_prise[k])
		_hud.draw_style_box(_boite_ronde(ENCRE, 18), r)
		_hud.draw_style_box(_boite_ronde(Carrure.COULEURS[k].lerp(Color.WHITE, _carte_prise[k] * 0.6), 14), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 14)))
		_mot(r.get_center() + Vector2(0, -12), "+ " + Carrure.NOMS[k], 21, CREME)
		_mot(r.get_center() + Vector2(0, 11), c.effet(k), 16, CREME)


## Atelier : chaque point gagné sur la planche s'y dépense.
func atelier() -> void:
	if not _joue() or monde.heros.planche.verrouillee:
		return
	_relache()
	get_tree().paused = true
	_popup_atelier()


func _popup_atelier() -> void:
	var pl := monde.heros.planche
	var reste := _ligne("", 25)
	var grille := GridContainer.new()
	grille.columns = 3
	grille.add_theme_constant_override("h_separation", 26)
	grille.add_theme_constant_override("v_separation", 8)
	var boutons: Array[Button] = []
	var jauges: Array[Control] = []
	var maj := func() -> void:
		reste.text = "Rien à dépenser : boulons et défis en donnent, le magasin aussi." if pl.points == 0 else ("1 point à dépenser" if pl.points == 1 else "%d points à dépenser" % pl.points)
		for k in 4:
			var plein: bool = pl.niveaux[k] >= Planche.MAX
			boutons[k].text = "Au max" if plein else "Améliorer"
			boutons[k].disabled = plein or pl.points == 0
			jauges[k].queue_redraw()
	for k in 4:
		var textes := VBoxContainer.new()
		textes.add_theme_constant_override("separation", -4)
		for t: Array in [[Planche.NOMS[k], 28], [Planche.EFFETS[k], 20]]:
			var l := _ligne(t[0], t[1])
			l.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
			textes.add_child(l)
		grille.add_child(textes)
		var j := Control.new()
		j.custom_minimum_size = Vector2(150, 60)
		j.draw.connect(func() -> void:
			for i in Planche.MAX:
				var c := Vector2(25 + i * 50, 30)
				j.draw_circle(c, 21, ENCRE, true, -1, true)
				j.draw_circle(c, 15, JAUNE if i < pl.niveaux[k] else Color(0.8, 0.77, 0.72), true, -1, true))
		jauges.append(j)
		grille.add_child(j)
		var b := _bouton("", JAUNE, Callable(), 200)
		b.add_theme_font_size_override("font_size", 24)
		b.add_theme_stylebox_override("disabled", _cadre(Color(0.8, 0.77, 0.72)))
		b.add_theme_color_override("font_disabled_color", Color(ENCRE, 0.55))
		b.pressed.connect(func() -> void:
			if pl.ameliore(k):
				Jeu.son("pret", -2.0, 1.0 + 0.15 * pl.niveaux[k])
				j.pivot_offset = j.size / 2
				j.create_tween().tween_property(j, "scale", Vector2.ONE, 0.4).from(Vector2.ONE * 1.35).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
				maj.call())
		boutons.append(b)
		grille.add_child(b)
	maj.call()
	var pied := _bouton("Repartir", Color(0.4, 0.82, 0.95), _reprend)
	pied.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_ouvre_popup("MA PLANCHE", [reste, grille, pied])


## Le magasin : trois rayons, et on reste jusqu'à ce qu'on parte.
func magasin() -> void:
	if not _joue() or monde.magasin_proche() == null:
		return
	_relache()
	get_tree().paused = true
	var fachees: Array = Magasin.FACHEES[monde.voisinage.humeur()]
	_popup_magasin(0, (Magasin.BIENVENUE if fachees.is_empty() else fachees).pick_random())


func _maillage_article(rayon: int, k: int) -> Mesh:
	if rayon == Magasin.R.EQUIPEMENT:
		return Carrure.maillage_objet(k, "corps" if Carrure.est_casque(k) else "pied")
	match k:
		Magasin.E.BURGER:
			return monde.butin.maillage(Butin.Q.BURGER)
		Magasin.E.BOMBE:
			return Bombes.maillage()
		Magasin.E.JUS:
			return Formes.new().lisse().cylindre(0.3, 0.24, 0.8, Vector3.ZERO, Color(0.45, 0.82, 0.3), Vector3.ZERO, 12) \
				.cylindre(0.32, 0.32, 0.08, Vector3(0, 0.42, 0), Color(0.95, 0.95, 0.95), Vector3.ZERO, 12) \
				.cylindre(0.04, 0.04, 0.5, Vector3(0.1, 0.62, 0), Color(0.95, 0.36, 0.3), Vector3(0, 0, -0.25), 6).maillage()
		Magasin.E.GALETTES:
			var f := Formes.new().lisse().cylindre(0.5, 0.42, 0.06, Vector3(0, -0.3, 0), Color(0.95, 0.95, 1.0), Vector3.ZERO, 16)
			for i in 4:
				f.cylindre(0.34, 0.34, 0.12, Vector3(0.04 * (i % 2), -0.2 + i * 0.15, 0.03 * (i % 3)), Color(0.93, 0.66, 0.3).lightened(0.12 * (i % 2)), Vector3.ZERO, 14)
			return f.boule(Vector3(0.1, 0.08, 0.1), Vector3(0, 0.36, 0), Color(0.9, 0.25, 0.3), 8, 5).maillage()
	return Formes.new().lisse().cylindre(0.27, 0.27, 0.85, Vector3.ZERO, Color(0.85, 0.3, 0.35), Vector3.ZERO, 12) \
		.cylindre(0.2, 0.24, 0.24, Vector3(0, 0.54, 0), Color(0.92, 0.92, 0.96), Vector3.ZERO, 12) \
		.boite(Vector3(0.1, 0.5, 0.16), Vector3(0.34, 0, 0), Color(0.3, 0.26, 0.4)).maillage()


## Les quatre pièces de la planche, au trait : moteur, ressort, accroche, turbo.
const TRAITS_PLANCHE := [
	[[-9, -5, 4, -5, 9, 0, 4, 5, -9, 5, -9, -5], [-4, -5, -4, 5], [1, -5, 1, 5]],
	[[-6, 9, 6, 6, -6, 2, 6, -1, -6, -5, 6, -8]],
	[[-8, -8, -8, 2, -4, 7, 4, 7, 8, 2, 8, -8], [-8, -4, -3, -4, -3, 1, 3, 1, 3, -4, 8, -4]],
	[[2, -9, -5, 1, 1, 1, -2, 9, 6, -2, 0, -2, 2, -9]],
]


func _icone_article(rayon: int, k: int, rang: int) -> Control:
	if rayon == Magasin.R.EQUIPEMENT and not Carrure.est_casque(k):
		var c: Dictionary = monde.heros.automate._cotes[0]
		var place: Transform3D = c.pied.get_child(0).global_transform.affine_inverse() * c.orteils.get_child(0).global_transform
		return Vitrine.new(_maillage_article(rayon, k), 88, rang == 0, Carrure.maillage_objet(k, "bout"), place)
	if rayon != Magasin.R.PLANCHE:
		return Vitrine.new(_maillage_article(rayon, k), 88, rayon == Magasin.R.EQUIPEMENT and rang == 0)
	var i := Control.new()
	i.custom_minimum_size = Vector2(88, 88)
	i.draw.connect(func() -> void:
		var c := Vector2(44, 44)
		i.draw_circle(c, 38, ENCRE, true, -1, true)
		i.draw_circle(c, 33, Magasin.COULEURS[rayon], true, -1, true)
		for l: Array in TRAITS_PLANCHE[k]:
			var pts := PackedVector2Array()
			for x in range(0, l.size(), 2):
				pts.append(c + Vector2(l[x], l[x + 1]) * 1.9)
			i.draw_polyline(pts, ENCRE, 5, true))
	return i


func _popup_magasin(rayon: int, mot: String, neuf := -1) -> void:
	var haut := HBoxContainer.new()
	haut.add_theme_constant_override("separation", 10)
	for k in 3:
		var b := _petit(Magasin.RAYONS[k], Color(0.92, 0.88, 0.8), 210, func() -> void:
			Jeu.son("clic", -4.0)
			_popup_magasin(k, mot))
		_coche(b, k == rayon, Magasin.COULEURS[k])
		b.add_theme_font_size_override("font_size", 24)
		haut.add_child(b)
	var bourse := Control.new()
	bourse.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bourse.custom_minimum_size.y = 54
	bourse.draw.connect(func() -> void:
		var p := Vector2(bourse.size.x - 24, 27)
		bourse.draw_circle(p, 22, ENCRE, true, -1, true)
		bourse.draw_circle(p, 17, JAUNE, true, -1, true)
		bourse.draw_circle(p, 9, Color(1.0, 0.93, 0.6), true, -1, true)
		var t := str(monde.pieces)
		var l := _police.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 34).x
		bourse.draw_string(_police, p + Vector2(-34 - l, 12), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 34, ENCRE))
	haut.add_child(bourse)
	var grille := GridContainer.new()
	grille.columns = 2
	grille.custom_minimum_size.y = 366
	grille.add_theme_constant_override("h_separation", 12)
	grille.add_theme_constant_override("v_separation", 10)
	for k in Magasin.combien(rayon):
		grille.add_child(_carte_article(rayon, k, neuf == k))
	var pied := HBoxContainer.new()
	pied.add_theme_constant_override("separation", 14)
	var dit := _ligne("« %s »" % mot, 23)
	dit.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	dit.modulate.a = 0.75
	pied.add_child(dit)
	pied.add_child(_bouton("Au revoir madame", JAUNE, _reprend, 330))
	var deja := is_instance_valid(_popup) and _popup.has_meta("magasin")
	_ouvre_popup(monde.magasin_proche().enseigne if monde.magasin_proche() else "MAGASIN", [haut, grille, pied], CREME, 0.0, 0.6, not deja)
	_popup.set_meta("magasin", true)


func _carte_article(rayon: int, k: int, neuf: bool) -> PanelContainer:
	var a := Magasin.article(monde, rayon, k)
	var carte := PanelContainer.new()
	carte.custom_minimum_size = Vector2(520, 115)
	var cadre := _cadre(Magasin.COULEURS[rayon].lerp(CREME, 0.6), 18, 4)
	cadre.set_content_margin_all(9)
	carte.add_theme_stylebox_override("panel", cadre)
	var l := HBoxContainer.new()
	l.add_theme_constant_override("separation", 10)
	carte.add_child(l)
	l.add_child(_icone_article(rayon, k, a.rang))
	var v := VBoxContainer.new()
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	v.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 1)
	l.add_child(v)
	var nom := _ligne(a.nom, 25)
	var effet := _ligne(a.effet, 17)
	for t: Label in [nom, effet]:
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
		t.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		v.add_child(t)
	if a.rangs > 0:
		var points := Control.new()
		points.custom_minimum_size.y = 17
		points.draw.connect(func() -> void:
			for i in int(a.rangs):
				var p := Vector2(9 + i * 21, 9)
				points.draw_circle(p, 8, ENCRE, true, -1, true)
				points.draw_circle(p, 5, JAUNE if i < int(a.rang) else Color(0.8, 0.77, 0.72), true, -1, true))
		v.add_child(points)
	var cher: bool = monde.pieces < int(a.prix)
	var b := _petit(a.bloque if a.bloque != "" else "%s\n%d pièces" % [a.verbe, a.prix], JAUNE, 136, func() -> void:
		if Magasin.achete(monde, rayon, k):
			Jeu.son("ting", 0.0, 0.8)
			Jeu.son("pret", -2.0, 1.1)
			Jeu.vibre(30)
			_popup_magasin(rayon, Magasin.MERCIS.pick_random(), k))
	b.custom_minimum_size.y = 74
	b.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	b.disabled = a.bloque != "" or cher
	l.add_child(b)
	if neuf:  # Ce qu'il vient d'acheter saute de joie.
		carte.ready.connect(func() -> void:
			await get_tree().process_frame
			if is_instance_valid(carte):
				carte.pivot_offset = carte.size / 2
				carte.create_tween().tween_property(carte, "scale", Vector2.ONE, 0.45).from(Vector2.ONE * 1.12).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT))
	return carte


func _boite_magasin() -> Rect2:
	var y := lerpf(_hud.size.y + 50.0, _hud.size.y - 250.0, ease(_magasin_vu, 0.35))
	return Rect2(_hud.size.x / 2 - 150, y, 270, 72)


func _dessine_magasin() -> void:
	_magasin_vu = move_toward(_magasin_vu, 1.0 if monde.magasin_proche() and _bascule < 0.5 else 0.0, get_process_delta_time() * 4.0)
	if _magasin_vu <= 0.0:
		return
	var r := _boite_magasin().grow(2.5 * sin(Time.get_ticks_msec() * 0.007))
	_hud.draw_style_box(_boite_ronde(ENCRE, 26), r)
	_hud.draw_style_box(_boite_ronde(JAUNE, 21), Rect2(r.position + Vector2(5, 5), r.size - Vector2(10, 15)))
	_mot(r.get_center() + Vector2(0, -3), "MAGASIN", 34, CREME, _titre_police)


func _reprend() -> void:
	get_tree().paused = false
	_ferme_popup()


## Avant de quitter : on garde la partie là où elle en est.
func garde() -> void:
	if monde.sauvegarde.possible():
		monde.sauvegarde.prend()


func _quitte() -> void:
	garde()
	_ferme_popup()
	_rideau(func() -> void: recommencer.emit())


func _reglages() -> void:
	var noms := {"musique": "Musique", "son": "Bruitages", "vibrations": "Vibrations", "ombres": "Ombres", "trait_": "Trait d'encre", "figurines": "Figurines", "herbe": "Herbe épaisse", "carton": "Dans un carton", "fps": "Afficher les images par seconde"}
	var grille := GridContainer.new()
	grille.columns = 2
	grille.add_theme_constant_override("h_separation", 12)
	grille.add_theme_constant_override("v_separation", 10)
	for k: String in noms:
		var b := _bouton("", CREME, Callable(), 400)
		var maj := func() -> void:
			b.text = "%s : %s" % [noms[k], "oui" if Jeu.reglages[k] else "non"]
			b.add_theme_stylebox_override("normal", _cadre(Color(0.6, 0.85, 0.5) if Jeu.reglages[k] else Color(0.8, 0.77, 0.72)))
			b.add_theme_stylebox_override("hover", b.get_theme_stylebox("normal"))
		b.add_theme_font_size_override("font_size", 23)
		b.pressed.connect(func() -> void:
			Jeu.reglages[k] = not Jeu.reglages[k]
			maj.call()
			Jeu.applique_musique()
			monde.regle_ombres()
			Formes.regle_trait()
			if k == "figurines":
				monde.regle_figurines()
			if k == "carton" and _menu.visible:  # Le monde du menu change tout de suite ; en partie, ce sera au retour.
				Jeu.enregistre()
				_ferme_popup()
				_rideau(func() -> void: recommencer.emit())
				return
			if monde.armee:
				monde.armee.regle_trait()
			Jeu.enregistre())
		maj.call()
		grille.add_child(b)
	var d := _bouton("", Color(0.6, 0.85, 0.5), Callable(), 400)
	d.add_theme_font_size_override("font_size", 23)
	var maj_d := func() -> void: d.text = "Débris : " + ["peu", "normal", "énormément"][Jeu.reglages.debris]
	d.pressed.connect(func() -> void:
		Jeu.reglages.debris = (int(Jeu.reglages.debris) + 1) % 3
		maj_d.call()
		Jeu.enregistre())
	maj_d.call()
	grille.add_child(d)
	var i := _bouton("", Color(0.6, 0.85, 0.5), Callable(), 400)  # Les moments imagés des dialogues.
	i.add_theme_font_size_override("font_size", 23)
	var maj_i := func() -> void: i.text = "Dialogues : " + ["cinématiques", "illustrations"][Jeu.reglages.moments]
	i.pressed.connect(func() -> void:
		Jeu.reglages.moments = 1 - int(Jeu.reglages.moments)
		maj_i.call()
		Jeu.enregistre())
	maj_i.call()
	grille.add_child(i)
	_ouvre_popup("RÉGLAGES", [grille, _ligne("Le carton et le nombre de débris (et de soldats) changent à la partie suivante.", 19),
		_bouton("Fermer", JAUNE, func() -> void:
			if get_tree().paused:
				_popup_pause()
			else:
				_ferme_popup())])


func _sur_victoire() -> void:
	_relache()
	Sauvegarde.efface("libre")
	var m := int(monde.temps) / 60
	var s := int(monde.temps) % 60
	_ouvre_popup("MONDE SAUVÉ !", [
		_ligne("(Il ne reste plus grand-chose, mais c'est sauvé.)", 21),
		_ligne("Temps : %d min %02d s" % [m, s]),
		_ligne("Blocs cassés : %d" % monde.blocs_casses),
		_ligne("Automates démontés : %d" % monde.ennemis_envoles),
		_ligne("Chatons sauvés : %d/%d" % [monde.chats_sauves, monde.chats_total]),
		_ligne("Habitants : %s, %d pièces de réparations" % [Voisinage.NOMS[monde.voisinage.humeur()].to_lower(), monde.voisinage.payees + monde.voisinage.ardoise]),
		_bouton("Voir la facture", Color(0.4, 0.82, 0.95), func() -> void:
			montre_facture(Facture.new(monde, "libre"), [_bouton("Retour au menu", JAUNE, _quitte)])),
		_bouton("Retour au menu", JAUNE, _quitte),
	])


func _sur_armee_vaincue() -> void:
	if not is_instance_valid(monde) or _popup or get_tree().paused:
		return
	_relache()
	get_tree().paused = true
	var a := monde.armee
	_ouvre_popup("ARMÉE BALAYÉE !", [
		_ligne("(Il croit que c'était l'échauffement.)", 21),
		_ligne("%d automates rangés dans leur boîte" % a.total),
		_ligne("Temps : %d min %02d s" % [int(a.temps) / 60, int(a.temps) % 60]),
		_ligne("Plus beau coup : %d d'un seul geste" % a.meilleur_coup),
		_bouton("Rester dans la plaine", JAUNE, _reprend),
		_bouton("Retour au menu", ROUGE, _quitte),
	])


func _sur_ville_tombee() -> void:
	_relache()
	var fin: Array = [_bouton("Retour au menu", JAUNE, _quitte)]
	if monde.retour != "":  # Venu par l'arche : sa partie continue.
		fin = [_bouton("RESTER UN PEU", JAUNE, _reste_ici), _bouton("Rentrer", Color(1.0, 0.68, 0.4), _rentre)]
	else:
		Sauvegarde.efface("ville")
	_ouvre_popup("MORNEVILLE EST TOMBÉE !", [
		_ligne("(Les habitants demandent enfin du papier peint.)", 21),
		_ligne("Temps : %d min %02d s" % [int(monde.temps) / 60, int(monde.temps) % 60]),
		_ligne("Blocs cassés : %d" % monde.blocs_casses),
		_ligne("Automates démontés : %d" % monde.ennemis_envoles),
		_bouton("Voir la facture", Color(0.4, 0.82, 0.95), func() -> void:
			montre_facture(Facture.new(monde, "ville"), [_bouton("RESTER UN PEU", JAUNE, _reste_ici), _bouton("Rentrer", Color(1.0, 0.68, 0.4), _rentre)] if monde.retour != "" else [_bouton("Retour au menu", JAUNE, _quitte)])),
	] + fin)


## La fin de Chutt ou de Morneville, quand il y est venu par l'arche.
func _reste_ici() -> void:
	_ferme_popup()
	get_tree().paused = false
	monde.heros.fige = false
	monde.call("reste")


func _rentre() -> void:
	_reste_ici()
	voyage.emit(monde.retour)


func _sur_chutt_sauve() -> void:
	_relache()
	var v: VillageChutt = monde
	if v.retour == "":
		Sauvegarde.efface("chutt")
	v.heros.fige = true
	var boutons: Array[Button] = [
		_bouton("RESTER UN PEU", JAUNE, _reste_ici),
		_bouton("Retour au menu", ROUGE, _quitte) if v.retour == "" else _bouton("Rentrer", Color(1.0, 0.68, 0.4), _rentre)]
	_ouvre_popup("CHUTT A RETROUVÉ SA VOIX !", [
		_ligne("(Les villages voisins l'ont entendue aussi.)", 21),
		_ligne("Temps : %d min %02d s" % [int(v.temps) / 60, int(v.temps) % 60]),
		_ligne("Pas un bruit de trop : le Dormeur n'a rien entendu !" if v.reveils == 0 else "Le Dormeur s'est réveillé %d fois" % v.reveils),
		_ligne("Couleur rendue : le ROUGE", 28),
	] + boutons)


# --- Annonces ------------------------------------------------------------------

func _sur_niveau(n: int, nouvelle_arme: bool) -> void:
	if _a_part():  # Une force prêtée ne se fête pas.
		return
	var a := Puissance.arme(n)
	var sous: String = Puissance.TITRES[n - 1]
	var neuves := Competences.ARBRE.keys().filter(func(k: int) -> bool: return Competences.ARBRE[k].niv <= n and Competences.ARBRE[k].niv > _niveau_vu)
	if neuves.size() == 1:
		sous += "\nÀ apprendre dans l'arbre : %s" % Competences.ARBRE[neuves[0]].nom
	elif neuves.size() > 1:  # Plusieurs niveaux d'un coup.
		sous += "\n%d compétences de plus dans l'arbre" % neuves.size()
	nouvelle_arme = nouvelle_arme or neuves.any(func(k: int) -> bool: return k in Competences.GRANDES)
	var longue := not neuves.is_empty()
	_niveau_vu = n
	if Puissance.arme(n) != Puissance.arme(maxi(1, n - 1)):
		sous = "%s\n« %s »" % [Puissance.NOMS_ARMES[a], Puissance.REPLIQUES[a]]
	if nouvelle_arme or Puissance.grand_niveau(n):
		_montre_banniere("NIVEAU %d !" % n, sous, 2.6)
	else:  # Il y en a soixante : les niveaux ordinaires passent vite et en petit.
		_montre_banniere("NIVEAU %d" % n, sous, 1.6 if longue else 0.9, 0.6)


func _montre_banniere(titre: String, sous: String, duree: float, taille := 1.0) -> void:
	if is_instance_valid(_banniere):
		_banniere.queue_free()
	var c := VBoxContainer.new()
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	c.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	c.grow_horizontal = Control.GROW_DIRECTION_BOTH
	c.offset_top = 128
	_banniere = c
	for x: Array in [[titre, 84, JAUNE, true], [sous, 32, CREME, false]]:
		var l := Label.new()
		l.text = x[0]
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_texte(l, int(x[1] * lerpf(taille, 1.0, 0.0 if x[3] else 0.4)), x[2], x[3])
		c.add_child(l)
	_hud.add_child(c)
	await get_tree().process_frame
	if not is_instance_valid(c):
		return
	c.pivot_offset = c.size / 2
	c.scale = Vector2.ONE * 0.2
	var tw := c.create_tween()
	tw.tween_property(c, "scale", Vector2.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_interval(duree)
	tw.tween_property(c, "modulate:a", 0.0, 0.3)
	tw.tween_callback(c.queue_free)


var _choc_piece := {}
var _camp: Camp
var _camp_vu := 0.0


func _sur_machine() -> void:
	_sur_message("Touche une icône à gauche pour verrouiller une pièce.")
	_montre_banniere("LE TAMANORME", "Aspirateur municipal, 14 tonnes\n« Objet non conforme. Le slip aussi. »", 2.4)


func _sur_piece(titre: String) -> void:
	_choc_piece[titre] = 1.0


func _sur_machine_vaincue() -> void:
	if not monde.rencontre:
		return
	await get_tree().create_timer(1.6).timeout
	if not is_instance_valid(monde) or not monde.machine.vaincue or get_tree().paused or _popup:
		return
	_relache()
	get_tree().paused = true
	var s := int(monde.machine.temps)
	_ouvre_popup("DÉMONTÉ !", [
		_ligne("Il ne reste que des pièces. Lui aussi, il est content."),
		_ligne("Temps : %d min %02d s" % [s / 60, s % 60]),
		_bouton("Continuer l'aventure", JAUNE, _reprend),
		_bouton("Retour au menu", ROUGE, _quitte),
	])


func _sur_message(t: String) -> void:
	_messages.append(t)
	if not _message_en_cours:
		_message_suivant()


func _message_suivant() -> void:
	if _messages.is_empty():
		_message_en_cours = false
		return
	_message_en_cours = true
	var l := Label.new()
	l.text = _messages.pop_front()
	_texte(l, 28, JAUNE)
	l.set_anchors_and_offsets_preset(Control.PRESET_CENTER_BOTTOM)
	l.grow_horizontal = Control.GROW_DIRECTION_BOTH
	l.grow_vertical = Control.GROW_DIRECTION_BEGIN
	l.modulate.a = 0.0
	_hud.add_child(l)
	var bas := -112  # Au-dessus de la vitesse et des boutons du bas.
	l.offset_top = bas
	l.offset_bottom = bas
	var tw := l.create_tween()
	tw.tween_property(l, "modulate:a", 1.0, 0.2)
	tw.parallel().tween_property(l, "position:y", -34.0, 0.3).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_interval(1.7)
	tw.tween_property(l, "modulate:a", 0.0, 0.25)
	tw.tween_callback(func() -> void:
		l.queue_free()
		_message_suivant())


# --- Commandes -----------------------------------------------------------------

## Place du plus gros bouton : CASSER à pied, GAZ sur la planche.
func _pos_pouce() -> Vector2:
	return _hud.size - Vector2(140, 135)


## Les deux flèches qui font tourner la planche, sous le pouce gauche.
func _pos_vire(k: int) -> Vector2:
	return Vector2(108 + 172 * k, _hud.size.y - 132)


func _cote_vire(p: Vector2) -> int:
	return -1 if p.x < (_pos_vire(0).x + _pos_vire(1).x) * 0.5 else 1


func _pos_frein() -> Vector2:
	return _pos_pouce() + Vector2(-164, 42)


## CASSER laisse sa place au gaz et rapetisse quand il monte sur la planche.
func _pos_frappe() -> Vector2:
	return _pos_pouce() + Vector2(84, -158) * ease(_bascule, 0.4)


func _pos_saut() -> Vector2:
	return _pos_pouce() + Vector2(-160, 45).lerp(Vector2(-146, -92), ease(_bascule, 0.4))


func _pos_bombe() -> Vector2:
	return _pos_pouce() + Vector2(-286, -54)


func _pos_souleve() -> Vector2:
	return _pos_pouce() + Vector2(-262, -156)


func _pos_fonce() -> Vector2:
	return _pos_pouce() + Vector2(-374, 66)


func _pos_roulade() -> Vector2:
	return _pos_pouce() + Vector2(-274, 58)


## Les pouvoirs sont en arc au-dessus du gros bouton, sous le pouce.
func _pos_pouvoir(p: int) -> Vector2:
	return _pos_pouce() + [Vector2(-172, -62), Vector2(-120, -152), Vector2(-24, -190), Vector2(76, -166)][p]


## Icônes des pièces, disposées comme la machine vue de dessus, au-dessus du manche.
func _pos_piece(cle: String) -> Vector2:
	return Vector2(148, 250) + {"trompe": Vector2(0, -84), "patte_g": Vector2(-86, 0), "cuve": Vector2.ZERO,
		"patte_d": Vector2(86, 0), "queue": Vector2(0, 84)}[cle]


func _pos_planche() -> Vector2:
	return Vector2(_hud.size.x - 78, 176)


## CACHE-TOI : à droite du manche, quand NORMA le cherche.
func _pos_carton() -> Vector2:
	return Vector2(344, _hud.size.y - 74)


func _pos_atelier() -> Vector2:
	return Vector2(_hud.size.x - 78, 280)


func _pos_turbo() -> Vector2:
	return _pos_pouce() + Vector2(-34, -178)


func _atelier_visible() -> bool:
	return not monde.heros.planche.verrouillee and (monde.heros.planche.active or monde.heros.planche.points > 0)


func _pos_pause() -> Vector2:
	return Vector2(_hud.size.x - 56, 52)


func _relache() -> void:
	_doigt_manche = -1
	_doigt_vue = -1
	_doigt_frappe = -1
	_doigt_saut = -1
	_doigt_descend = -1
	_doigts_vire.clear()
	_doigt_bombe = -1
	_doigt_turbo = -1
	_doigt_gaz = -1
	_doigt_frein = -1
	if monde:
		monde.heros.planche.veut_gaz = false
		monde.heros.planche.veut_frein = false
		monde.heros.planche.veut_turbo = false
		monde.heros.planche.veut_bondir = false
		monde.heros.entree = Vector2.ZERO
		monde.heros.bouton_frappe = false
		monde.heros.saut_tenu = false
		monde.heros.envol.descend = false
		monde.heros.nage.descend = false
		monde.bombes.vise = false


func _joue() -> bool:
	return _hud.visible and _popup == null and not get_tree().paused and monde.en_jeu and (not monde.heros.fige or poursuite.en_fuite())


## Un défi ou la course-poursuite : la force est prêtée, sa partie attend ailleurs.
func _a_part() -> bool:
	return defis.en_cours() or poursuite.en_cours()


func _input(e: InputEvent) -> void:
	if defis.passe(e) or poursuite.passe(e):
		return
	if not _joue():
		return
	if e is InputEventScreenTouch:
		_touches = true
		var p: Vector2 = e.position
		if not e.pressed:
			if e.index == _doigt_manche:
				_doigt_manche = -1
				monde.heros.entree = Vector2.ZERO
			_doigts_vire.erase(e.index)
			if e.index == _doigt_descend:
				_doigt_descend = -1
				monde.heros.envol.descend = false
				monde.heros.nage.descend = false
			if e.index == _doigt_vue:
				_doigt_vue = -1
			if e.index == _doigt_frappe:
				_doigt_frappe = -1
				monde.heros.bouton_frappe = false
			if e.index == _doigt_bombe:
				_doigt_bombe = -1
				if monde.bombes.vise:
					monde.bombes.lance()
			if e.index == _doigt_saut:
				_doigt_saut = -1
				monde.heros.saut_tenu = false
				monde.heros.planche.veut_bondir = false
			if e.index == _doigt_gaz:
				_doigt_gaz = -1
				monde.heros.planche.veut_gaz = false
				if _doigt_turbo < 0:
					monde.heros.planche.veut_turbo = false
			if e.index == _doigt_frein:
				_doigt_frein = -1
				monde.heros.planche.veut_frein = false
			if e.index == _doigt_turbo:
				_doigt_turbo = -1
				monde.heros.planche.veut_turbo = false
		elif lecon.touche(p):
			pass
		elif _carton_vu > 0.6 and p.distance_to(_pos_carton()) < 56:
			_presse_carton = 1.0
			monde.heros.carton.bascule()
		elif p.distance_to(_pos_pause()) < 48:
			Jeu.son("clic")
			pause()
		elif plan.touche(p):
			pass
		elif poursuite.touche(e.index, p):
			pass
		elif monde.heros.planche.active and p.distance_to(_pos_pouce()) < 92:
			_doigt_gaz = e.index
			monde.heros.planche.veut_gaz = true
		elif monde.heros.planche.active and p.distance_to(_pos_frein()) < 70:
			_doigt_frein = e.index
			monde.heros.planche.veut_frein = true
		elif p.distance_to(_pos_frappe()) < (54 if monde.heros.planche.active else 96):
			_doigt_frappe = e.index
			_depart_frappe = p
			monde.heros.fauche_sens = 0
			monde.heros.bouton_frappe = true
		elif _bascule < 0.5 and monde.bombes.stock > 0 and p.distance_to(_pos_bombe()) < 52:
			_doigt_bombe = e.index
			monde.bombes.vise = true
		elif monde.heros.fardeau.a_soulever() and p.distance_to(_pos_souleve()) < 54:
			monde.heros.fardeau.souleve()
		elif _bascule < 0.5 and p.distance_to(_pos_fonce()) < 48:
			monde.heros.bascule_turbo()
		elif _bascule < 0.5 and p.distance_to(_pos_roulade()) < 52:
			_roulade = 1.0
			if monde.heros.envol.vole or monde.heros.nage.actif:
				_doigt_descend = e.index
				monde.heros.envol.descend = monde.heros.envol.vole
				monde.heros.nage.descend = monde.heros.nage.actif
			else:
				monde.heros.roule()
		elif p.distance_to(_pos_saut()) < 62:
			_saut = 1.0
			_doigt_saut = e.index
			if monde.heros.planche.active:
				monde.heros.planche.veut_bondir = true
			else:
				monde.heros.saut_tenu = true
				monde.heros.veut_sauter = true
		elif not _a_part() and p.distance_to(Vector2(62, 54)) < 48:
			Jeu.son("clic")
			fiche()
		elif not _a_part() and garde_robe.touche(p):
			pass
		elif not _a_part() and _arbre_vu > 0.8 and p.distance_to(_pos_arbre()) < 44:
			Jeu.son("clic")
			arbre()
		elif _magasin_vu > 0.7 and _boite_magasin().grow(8).has_point(p):
			Jeu.son("clic")
			magasin()
		elif defis.touche(p) or livraisons.touche(p) or (not _a_part() and quetes.touche(p)):
			pass
		elif _touche_carte(p):
			pass
		elif not monde.heros.planche.verrouillee and p.distance_to(_pos_planche()) < 58:
			_presse_planche = 1.0
			_planche_connue = true
			monde.heros.monte_descend()
		elif _atelier_visible() and p.distance_to(_pos_atelier()) < 40:
			Jeu.son("clic")
			atelier()
		elif monde.heros.planche.active and p.distance_to(_pos_turbo()) < 62:
			_doigt_turbo = e.index
			monde.heros.planche.veut_turbo = true
		elif _touche_pouvoir(p):
			pass
		elif _touche_piece(p):
			pass
		elif monde.heros.planche.active and p.x < _hud.size.x * 0.45 and p.y > _hud.size.y - 270:
			_doigts_vire[e.index] = _cote_vire(p)
			Jeu.vibre(8)
		elif p.x < _hud.size.x * 0.45 and not monde.heros.planche.active:
			_doigt_manche = e.index
			_centre_manche = p
			_pos_manche = p
		else:
			_doigt_vue = e.index
	elif e is InputEventScreenDrag:
		if _doigts_vire.has(e.index):  # On peut glisser d'une flèche à l'autre.
			_doigts_vire[e.index] = _cote_vire(e.position)
		elif e.index == _doigt_manche:
			_pos_manche = e.position
			var d: Vector2 = _pos_manche - _centre_manche
			if d.length() > 85:  # Le manche suit le pouce au lieu de le perdre.
				_centre_manche = _pos_manche - d.normalized() * 85
			monde.heros.entree = ((_pos_manche - _centre_manche) / 85).limit_length(1.0)
		elif e.index == _doigt_gaz:  # Sans lever le pouce, glisser du gaz au turbo donne les deux.
			if _doigt_turbo < 0:
				monde.heros.planche.veut_turbo = e.position.distance_to(_pos_turbo()) < 66
		elif e.index == _doigt_frappe:  # De côté : coup horizontal. Revenir au centre le remet vertical.
			var d: Vector2 = e.position - _depart_frappe
			if absf(d.x) > 40.0 and absf(d.x) > absf(d.y) * 0.8:
				_choisit_fauche(1 if d.x > 0.0 else -1)
			elif absf(d.x) < 22.0:
				_choisit_fauche(0)
		elif e.index == _doigt_vue:
			monde.camera.tourne(e.relative)
	elif e is InputEventKey and not e.echo:
		_touches = false
		match e.physical_keycode:
			KEY_SPACE:
				monde.heros.planche.veut_bondir = e.pressed and monde.heros.planche.active
				monde.heros.saut_tenu = e.pressed and not monde.heros.planche.active
				if e.pressed and not monde.heros.planche.active:
					monde.heros.veut_sauter = true
			KEY_UP, KEY_W:
				monde.heros.planche.veut_gaz = e.pressed
			KEY_DOWN, KEY_S:
				monde.heros.planche.veut_frein = e.pressed
			KEY_SHIFT:
				monde.heros.planche.veut_turbo = e.pressed
				if e.pressed and not e.echo and not monde.heros.planche.active:
					monde.heros.bascule_turbo()
			KEY_K, KEY_ALT:
				monde.heros.envol.descend = e.pressed and monde.heros.envol.vole
				monde.heros.nage.descend = e.pressed and monde.heros.nage.actif
				if e.pressed:
					_roulade = 1.0
					monde.heros.roule()
			KEY_L:
				if e.pressed:
					monde.heros.fardeau.souleve()
			KEY_B:
				if e.pressed:
					monde.bombes.vise = monde.bombes.stock > 0
				elif monde.bombes.vise:
					monde.bombes.lance()
			KEY_E:
				if e.pressed:
					monde.heros.monte_descend()
			KEY_X:
				if e.pressed:
					monde.heros.carton.bascule()
			KEY_C:
				if e.pressed:
					fiche()
			KEY_I:
				if e.pressed:
					fiche(garde_robe.ouvre)
			KEY_U:
				if e.pressed:
					atelier()
			KEY_J, KEY_ENTER:
				if e.pressed:
					monde.heros.fauche_sens = 0
				monde.heros.bouton_frappe = e.pressed
			KEY_H, KEY_G:
				if e.pressed:
					monde.heros.fauche_sens = 1 if e.physical_keycode == KEY_H else -1
				monde.heros.bouton_frappe = e.pressed
			KEY_1, KEY_2, KEY_3, KEY_4:
				if e.pressed:
					_lance_pouvoir(e.physical_keycode - KEY_1)
			KEY_V:
				if e.pressed:
					monde.visee.lache()
			KEY_Q, KEY_F:
				if e.pressed and monde.visee.suivante(-1 if e.physical_keycode == KEY_Q else 1):
					_bat_visee = 1.0
			KEY_O:
				if e.pressed and not _a_part():
					quetes.ouvre()
			KEY_P:
				if e.pressed:
					plan.ouvre()
			KEY_N:
				if e.pressed:
					quetes.parle()
					magasin()
					livraisons.ouvre()
					defis.au_stand()
			KEY_ESCAPE:
				if e.pressed:
					pause()


func _choisit_fauche(sens: int) -> void:
	if monde.heros.fauche_sens != sens:
		monde.heros.fauche_sens = sens
		if sens:
			Jeu.vibre(12)


## Toucher l'icône d'une pièce la verrouille, ou la lâche si elle l'était déjà.
func _touche_piece(pos: Vector2) -> bool:
	var m := monde.machine
	if not m.active or m.etat >= Machine.Etat.AGONIE:
		return false
	for p in m.parties:
		if pos.distance_to(_pos_piece(p.cle)) < 43.0:
			if p.perdue or not monde.visee.bascule(p):
				_choc_piece[p.titre] = 0.4
			else:
				_bat_visee = 1.0
				_choc_piece[p.titre] = 1.0
			return true
	return false


func _touche_pouvoir(pos: Vector2) -> bool:
	if monde.heros.planche.active or monde.heros.sobre:
		return false
	for p in 4:
		if monde.heros.pouvoirs.debloque(p) and pos.distance_to(_pos_pouvoir(p)) < 50:
			_lance_pouvoir(p)
			return true
	return false


func _lance_pouvoir(p: int) -> void:
	_eclat[p] = 1.0 if monde.heros.lance_pouvoir(p) else -1.0


func _process(dt: float) -> void:
	if monde:
		defis.avance()
		poursuite.avance()
	garde_robe.anime(dt)
	for p in 4:
		_eclat[p] = move_toward(_eclat[p], 0.0, dt * 3.5)
		if monde:
			_charge_vue[p] = lerpf(_charge_vue[p], monde.heros.pouvoirs.fraction(p), minf(1, dt * 12))
	if _menu.visible:
		var t: Control = _menu.get_node("Colonne/Titre")
		t.rotation = sin(Time.get_ticks_msec() * 0.0016) * 0.012
	if not _hud.visible or monde == null:
		return
	_surveille_panne(dt)
	# Pendant un plan large, les commandes s'effacent : on regarde.
	_hud.modulate.a = move_toward(_hud.modulate.a, 0.0 if monde.camera.filme_encore() or (monde.heros.panne.active() and not monde.heros.fige) else 1.0, dt * 3.0)
	if monde.temps < 0.2:
		_niveau_vu = monde.niveau
	if not _touches and _joue():  # Clavier, pour essayer sur ordinateur (ZQSD, WASD ou flèches).
		var k := func(a: Key) -> float: return 1.0 if Input.is_physical_key_pressed(a) else 0.0
		var v := Vector2(maxf(k.call(KEY_D), k.call(KEY_RIGHT)) - maxf(k.call(KEY_A), k.call(KEY_LEFT)),
			maxf(k.call(KEY_S), k.call(KEY_DOWN)) - maxf(k.call(KEY_W), k.call(KEY_UP)))
		if v != Vector2.ZERO or Input.is_anything_pressed():
			monde.heros.entree = v
		elif _doigt_manche < 0 and monde.heros.entree != Vector2.ZERO:
			monde.heros.entree = Vector2.ZERO
	_vire(dt)
	for k in 2:
		var appuye: bool = monde.heros.planche.veut_gaz if k == 0 else monde.heros.planche.veut_frein
		_pedales[k] = lerpf(_pedales[k], 1.0 if appuye else 0.0, minf(1, dt * 20))
	_enfonce = lerpf(_enfonce, 1.0 if monde.heros.bouton_frappe else 0.0, minf(1, dt * 20))
	_saut = 1.0 if monde.heros.planche.veut_bondir else maxf(0.0, _saut - dt * 5)
	_cartes = move_toward(_cartes, 1.0 if monde.heros.carrure.points > 0 and monde.plaine.defi == null and monde.livraisons.active < 0 and not monde.heros.fige else 0.0, dt * 3)
	for k in 3:
		_carte_prise[k] = maxf(0.0, _carte_prise[k] - dt * 4)
	_presse_planche = maxf(0.0, _presse_planche - dt * 4)
	_bascule = move_toward(_bascule, 1.0 if monde.heros.planche.active else 0.0, dt * 5)
	_turbo_vu = lerpf(_turbo_vu, monde.heros.planche.turbo, minf(1, dt * 14))
	_arbre_vu = move_toward(_arbre_vu, 1.0 if monde.heros.competences.disponibles() > 0 and monde.plaine.defi == null and monde.livraisons.active < 0 and not monde.heros.fige else 0.0, dt * 3)
	_vie_vue = lerpf(_vie_vue, monde.heros.vie / Heros.VIE_MAX, minf(1, dt * 8))
	_xp_vue = lerpf(_xp_vue, _fraction_xp(), minf(1, dt * 8))
	_fps.visible = Jeu.reglages.fps
	if _fps.visible:
		_fps.text = "%d i/s · %d débris · %d dessins" % [Engine.get_frames_per_second(), monde.destruction.actifs,
			RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME)]
	_hud.queue_redraw()


## Planche : tout ou rien sous le doigt, mais le virage s'installe en un septième de seconde, pour pouvoir doser.
func _vire(dt: float) -> void:
	if monde.heros.planche.active and _doigt_manche >= 0:  # Il monte dessus sans lever le pouce du manche.
		_doigts_vire[_doigt_manche] = _cote_vire(_pos_manche)
		_doigt_manche = -1
		monde.heros.entree = Vector2.ZERO
	var sens := 0.0
	for d: int in _doigts_vire.values():
		sens += d
	sens = clampf(sens, -1.0, 1.0)
	if not monde.heros.planche.active:
		_doigts_vire.clear()
		if _virait:
			monde.heros.entree = Vector2.ZERO
		_virait = false
	elif not _doigts_vire.is_empty() or _virait:
		var x := move_toward(monde.heros.entree.x, sens, dt * 7.0)
		monde.heros.entree = Vector2(x, 0)
		_virait = not _doigts_vire.is_empty() or x != 0.0
	for k in 2:
		var cote := k * 2 - 1
		_virages[k] = lerpf(_virages[k], maxf(0.0, signf(monde.heros.entree.x) * cote) if monde.heros.planche.active else 0.0, minf(1, dt * 20))


func _fraction_xp() -> float:
	var n := monde.niveau
	if n >= Puissance.MAX:
		return 1.0
	var a: int = Puissance.seuil(n)
	var b: int = Puissance.seuil(n + 1)
	return clampf(float(monde.xp - a) / (b - a), 0, 1)


func _jauge(r: Rect2, part: float, coul: Color) -> void:
	_hud.draw_style_box(_boite_ronde(ENCRE, r.size.y / 2 + 4), r.grow(4))
	if part > 0.02:
		_hud.draw_style_box(_boite_ronde(coul, r.size.y / 2), Rect2(r.position, Vector2(maxf(r.size.y, r.size.x * part), r.size.y)))


var _boites := {}
var _arbre_vu := 0.0
var _pieces_vues := 0
var _panne_vue := false  ## L'écran se referme déjà pour cette panne.
var _sauve_vu := 0.0  ## Le petit mot « Sauvegardé ».
var _humeur_vue := 0.0
var _colere_vue := 0.0
var _humeur_bat := 0.0
var _magasin_vu := 0.0
var _pieces_bat := 0.0
var _endurance_vue := 0.0
var _recherche_vue := 0.0
var _etoiles_bat := [0.0, 0.0, 0.0, 0.0]
var _etoiles_vues := 0
var _paix_vue := 0.0  ## Le mot « La paix ! ».
var _carton_vu := 0.0
var _presse_carton := 0.0


func _boite_ronde(coul: Color, rayon: float) -> StyleBoxFlat:
	var cle := "%s%d" % [coul.to_html(), int(rayon)]
	if not _boites.has(cle):
		var s := StyleBoxFlat.new()
		s.bg_color = coul
		s.set_corner_radius_all(int(rayon))
		_boites[cle] = s
	return _boites[cle]


func _mot(p: Vector2, t: String, taille: int, coul: Color, police: Font = null) -> void:
	var f := police if police else _police
	var l := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	var o := p + Vector2(-l / 2, taille * 0.35)
	_hud.draw_string_outline(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, maxi(6, taille / 4), ENCRE)
	_hud.draw_string(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, coul)


func _disque(p: Vector2, r: float, coul: Color, a := 1.0) -> void:
	_hud.draw_circle(p + Vector2(0, 5), r + 5, Color(ENCRE, a), true, -1, true)
	_hud.draw_circle(p, r, Color(coul, a), true, -1, true)


## Le rideau passe juste au moment où il se réveille ailleurs.
func _surveille_panne(dt: float) -> void:
	_sauve_vu = maxf(0.0, _sauve_vu - dt)
	var h := monde.heros
	if _panne_vue or not h.panne.iris() or h.fige or monde.fini:
		return
	_panne_vue = true
	_perd_la_partie()


## L'écran se referme sur sa tête, le monde revient à la dernière sauvegarde, et l'écran se rouvre sur la borne.
func _perd_la_partie() -> void:
	_relache()
	_radio.vide()
	var d := monde.sauvegarde.lis()
	if not d.is_empty():
		d.siestes = monde.siestes  # Ses pannes restent sur la facture, et le temps ne revient pas en arrière.
		d.temps = maxf(d.temps, monde.temps)
	var perdu := monde.sauvegarde.depuis
	var tete: Node3D = monde.heros.automate._os.tete
	_vise_iris(tete.global_position)
	_iris.visible = true
	_iris.mouse_filter = Control.MOUSE_FILTER_STOP
	var tw := create_tween()
	tw.tween_method(_ouvre_iris, 1.6, 0.13, 0.42).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tw.tween_interval(0.16)
	tw.tween_method(_ouvre_iris, 0.13, -0.05, 0.16).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	await tw.finished
	var mots := _mot_de_panne(perdu, d.is_empty())
	var depuis := Time.get_ticks_msec()
	await get_tree().process_frame
	await get_tree().process_frame  # Le mot doit être à l'écran avant que le monde se reconstruise.
	if d.is_empty():
		rejouer.emit(monde.partie)
	else:
		reprendre.emit(d)
	await get_tree().create_timer(maxf(0.05, 1.1 - (Time.get_ticks_msec() - depuis) / 1000.0)).timeout
	mots.queue_free()
	if monde.heros.panne.r >= 0.0:
		monde.heros.panne.r = 0.0  # Le remontage commence quand on le voit.
	await get_tree().process_frame
	_vise_iris(monde.heros.position + Vector3.UP * 1.5)
	tw = create_tween()
	tw.tween_method(_ouvre_iris, -0.02, 1.6, 0.6).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	await tw.finished
	_iris.visible = false
	_iris.mouse_filter = Control.MOUSE_FILTER_IGNORE


func _ouvre_iris(r: float) -> void:
	(_iris.material as ShaderMaterial).set_shader_parameter("rayon", r)


func _vise_iris(p: Vector3) -> void:
	var l := get_viewport().get_visible_rect().size
	var c := monde.camera.unproject_position(p) / l if not monde.camera.is_position_behind(p) else Vector2(0.5, 0.5)
	var m: ShaderMaterial = _iris.material
	m.set_shader_parameter("centre", c.clamp(Vector2(0.15, 0.2), Vector2(0.85, 0.8)))
	m.set_shader_parameter("format", l.x / l.y)


## Sur l'écran noir : ce que la panne vient de coûter.
func _mot_de_panne(perdu: float, tout: bool) -> Control:
	var v := VBoxContainer.new()
	v.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
	v.grow_horizontal = Control.GROW_DIRECTION_BOTH
	v.grow_vertical = Control.GROW_DIRECTION_BOTH
	v.add_theme_constant_override("separation", 6)
	var sous := "Retour à la dernière sauvegarde, %s plus tôt" % (("%d s" % maxi(1, int(perdu))) if perdu < 60.0 else "%d min %02d s" % [int(perdu) / 60, int(perdu) % 60])
	for x: Array in [["RESSORT À PLAT", 78, JAUNE, true], ["On recommence du début" if tout else sous, 30, CREME, false]]:
		var l := Label.new()
		l.text = x[0]
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_texte(l, x[1], x[2], x[3])
		v.add_child(l)
	_iris.add_child(v)
	return v


## Un petit mot, une clé qui tourne : la partie vient d'être gardée.
func _dessine_sauvegarde() -> void:
	if _sauve_vu <= 0.0:
		return
	var a := minf(1.0, minf((2.2 - _sauve_vu) * 6.0, _sauve_vu * 3.0))
	var p := Vector2(_hud.size.x * 0.45, _hud.size.y - 34.0 + 50.0 * (1.0 - ease(a, 0.4)))
	_hud.draw_style_box(_boite_ronde(Color(ENCRE, 0.85 * a), 19), Rect2(p - Vector2(98, 19), Vector2(196, 38)))
	var o := p - Vector2(74, 0)
	var x := absf(cos((2.2 - _sauve_vu) * 5.0))  # Une clé vue de face, qui tourne sur elle-même.
	_hud.draw_line(o + Vector2(0, 2), o + Vector2(0, 13), Color(JAUNE, a), 4.0, true)
	for s: float in [-1.0, 1.0]:
		_hud.draw_circle(o + Vector2(6.5 * s * x, -5), 5.5, Color(JAUNE, a), true, -1, true)
	_mot(p + Vector2(14, 0), "Sauvegardé", 23, Color(CREME, a))


func _dessine() -> void:
	_dessine_sous_l_eau()
	# Médaillon du niveau, vie et progression.
	_dessine_douleur()
	_dessine_endurance()
	if defis.en_cours():
		defis.dessine()
	elif poursuite.en_cours():
		poursuite.dessine()
		if poursuite.en_fuite():
			poursuite.dessine_commandes()
		if not poursuite.a_pied():
			return
	else:
		_dessine_fiche()
	_dessine_commandes()


## Tout ce qui parle de sa partie : dans un défi, la force est prêtée et rien de tout ça ne compte.
func _dessine_fiche() -> void:
	var h := monde.heros
	_dessine_arbre()
	_dessine_pieces()
	plan.dessine()
	_dessine_humeur()
	_dessine_habite()
	_dessine_magasin()
	defis.dessine_stand()
	livraisons.dessine()
	quetes.dessine()
	_dessine_sauvegarde()
	_jauge(Rect2(92, 28, 250 + 7 * h.carrure.stats[Carrure.C.RESISTANCE], 22), _vie_vue, ROUGE)  # Plus il encaisse, plus elle est longue.
	_jauge(Rect2(92, 62, 210, 13), _xp_vue, JAUNE)
	_disque(Vector2(62, 54), 36, JAUNE)
	_mot(Vector2(62, 54), str(monde.niveau), 44, CREME, _titre_police)
	var pts := h.carrure.points
	_disque(Vector2(92, 84), 13, ROUGE if pts > 0 else CREME)  # Toucher le médaillon ouvre la fiche.
	_mot(Vector2(92, 84), str(pts) if pts > 0 else "+", 18, CREME if pts > 0 else JAUNE)
	garde_robe.dessine()
	_dessine_recherche()


func _dessine_commandes() -> void:
	var h := monde.heros
	# Pause.
	var pp := _pos_pause()
	_disque(pp, 28, CREME, 0.9)
	for x: float in [-7.0, 7.0]:
		_hud.draw_rect(Rect2(pp + Vector2(x - 4, -11), Vector2(8, 22)), ENCRE)
	# Manche.
	var actif := _doigt_manche >= 0
	var c := _centre_manche if actif else Vector2(165, _hud.size.y - 150)
	var reste := 1.0 - ease(_bascule, 0.4)
	if reste > 0.02:
		_hud.draw_circle(c, 85 * reste, Color(ENCRE, 0.28 if actif else 0.18), true, -1, true)
		_hud.draw_arc(c, 85 * reste, 0, TAU, 48, Color(CREME, 0.55 if actif else 0.3), 4, true)
		_disque(c + h.entree.limit_length(1.0) * 85 * reste, 36 * reste, CREME, 0.85 if actif else 0.45)
	if reste < 0.98:  # Sur la planche : deux flèches, pas de manche.
		var g := 1.0 - reste
		for k in 2:
			var x := k * 2.0 - 1.0
			var o := _pos_vire(k)
			var v: float = _virages[k]
			_disque(o, (76.0 - 7.0 * v) * g, Color(0.35, 0.68, 0.88).lightened(0.25 * v), 0.93)
			var t := (34.0 + 5.0 * v) * g
			o.x += x * 5.0 * v
			_hud.draw_colored_polygon(PackedVector2Array([o + Vector2(x * t, 0), o + Vector2(-x * t * 0.62, -t), o + Vector2(-x * t * 0.62, t)]), CREME)
	# Bouton pour casser, avec la charge autour.
	var pf := _pos_frappe()
	var b := ease(_bascule, 0.4)
	var r := lerpf(82.0, 46.0, b) - 8.0 * _enfonce
	var non := h.interdit and not h.fardeau.tient()
	_disque(pf, r, Color(0.5, 0.47, 0.52) if non else ROUGE, 0.45 if non else 0.92)
	var geste := h.geste()
	if geste != "CASSER" and not non:  # Le bouton change de rôle : il bat pour qu'on le remarque.
		_disque(pf, r + 4.0 * sin(Time.get_ticks_msec() * 0.012), JAUNE, 0.95)
	var sens := h.fauche_sens if _doigt_frappe >= 0 or h.bouton_frappe else 0
	_glisse_frappe = lerpf(_glisse_frappe, sens, minf(1, get_process_delta_time() * 18))
	if geste == "CASSER" and not non:  # Deux flèches : on peut aussi glisser de côté, pour faucher.
		for x: float in [-1.0, 1.0]:
			var vif := maxf(0.0, _glisse_frappe * x)
			var o := pf + Vector2(x * (r * 0.8 + 9.0 * vif), 0)
			var t := lerpf(9.0, 6.0, b) + 7.0 * vif
			_hud.draw_colored_polygon(PackedVector2Array([o + Vector2(x * t, 0), o + Vector2(0, -t), o + Vector2(0, t)]), Color(CREME, 0.6).lerp(JAUNE, vif))
		if sens:
			geste = "FAUCHER"
	_mot(pf + Vector2(10.0 * _glisse_frappe, 0), geste, int(lerpf(34 if not sens else 29, 21 if not sens else 17, b)), CREME, _titre_police)
	if h.charge > 0.0:
		_hud.draw_arc(pf, r + 14, -PI / 2, -PI / 2 + TAU * h.charge, 48, JAUNE if h.charge < 0.99 else Color.WHITE, 11, true)
	_dessine_roulade()
	_dessine_bombe()
	_dessine_demesure()
	_dessine_fonce()
	var ps := _pos_saut()
	_disque(ps, 48 - 6 * _saut, Color(0.35, 0.68, 0.88), 0.9)
	var dit := "SAUT"
	if h.envol.vole:
		dit = "MONTER"
	elif h.nage.actif:
		dit = "REMONTER" if h.nage.plonge else "SORTIR"
	elif h.grimpe.accroche():
		dit = "LÂCHER" if h.grimpe.etat == Grimpe.E.CORDE else "BONDIR"
	elif not h.planche.active and not h.is_on_floor() and not h.fige:
		if h.acro.sauts > 0 and h.acro.sait(Acrobaties.A.DOUBLE) and not h.acro.plane:
			dit = "ENCORE"
		elif h.acro.sait(Acrobaties.A.VOL):
			dit = "VOLER"
		elif h.acro.sait(Acrobaties.A.PLANE):
			dit = "PLANER"
	_mot(ps, dit, 25 if dit == "SAUT" else 20, CREME, _titre_police)
	if _bascule < 1.0 and not h.sobre:
		for p in 4:
			_dessine_pouvoir(p)
	_dessine_planche()
	_dessine_cartes()
	_compte_armee()
	_etat_ville()
	_etat_chutt()
	_etat_camp()
	_dessine_carton()
	_fleche_cible()
	_dessine_visee()
	_dessine_alertes()
	lecon.dessine()
	if monde.machine.active:
		_etat_machine()


## Une icône par pièce, avec sa vie autour. Elle bat quand la pièce branle, et finit barrée.
func _etat_machine() -> void:
	var m := monde.machine
	if m.etat >= Machine.Etat.AGONIE:
		return
	for a: String in ["trompe", "patte_g", "patte_d", "queue"]:  # Le corps relie les pièces.
		_hud.draw_line(_pos_piece("cuve"), _pos_piece(a), Color(ENCRE, 0.45), 20, true)
	for p in m.parties:
		var c := _pos_piece(p.cle)
		var choc: float = _choc_piece.get(p.titre, 0.0)
		_choc_piece[p.titre] = maxf(0.0, choc - get_process_delta_time() * 3.0)
		var visee := monde.visee.active and p == monde.visee.piece
		var bat := 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.014)
		var r := 30.0 + 7.0 * choc + (3.0 * bat if p.descellee else 0.0)
		if p.perdue:
			_hud.draw_circle(c, r + 3, Color(ENCRE, 0.5), true, -1, true)
			_icone_piece(p.cle, c, r / 30.0, Color(0.55, 0.53, 0.6, 0.6))
			for s: float in [-1.0, 1.0]:
				_hud.draw_line(c + Vector2(-17, -17 * s), c + Vector2(17, 17 * s), Color(ROUGE, 0.9), 6, true)
			continue
		if visee:
			_hud.draw_circle(c, r + 13, ENCRE, true, -1, true)
			_hud.draw_circle(c, r + 10, CREME, true, -1, true)
		_hud.draw_circle(c, r + 7, ENCRE, true, -1, true)
		_hud.draw_circle(c, r, JAUNE.lerp(CREME, bat) if p.descellee else (Color(0.98, 0.6, 0.25) if visee else Color(0.42, 0.48, 0.64)), true, -1, true)
		var vie := clampf(p.pv / p.pv_max, 0.0, 1.0)
		if vie > 0.0:
			_hud.draw_arc(c, r + 3, -PI / 2, -PI / 2 + TAU * vie, 40, ROUGE.lerp(Color(0.5, 0.85, 0.4), vie), 6, true)
		_icone_piece(p.cle, c, r / 30.0, ENCRE if p.descellee or visee else CREME)


## Pictogrammes dessinés à la main, dans un cercle de 30 de rayon.
func _icone_piece(cle: String, c: Vector2, e: float, coul: Color) -> void:
	var pts := func(l: Array) -> PackedVector2Array:
		var r := PackedVector2Array()
		for v: Vector2 in l:
			r.append(c + v * e)
		return r
	match cle:
		"trompe":
			_hud.draw_polyline(pts.call([Vector2(-13, -14), Vector2(-2, -13), Vector2(6, -6), Vector2(8, 5)]), coul, 9 * e, true)
			_hud.draw_colored_polygon(pts.call([Vector2(3, 5), Vector2(13, 5), Vector2(19, 16), Vector2(-4, 16)]), coul)
		"queue":
			_hud.draw_line(c + Vector2(0, -18) * e, c + Vector2(0, -4) * e, coul, 5 * e, true)
			for k in 3:
				var y := -5.0 + k * 7.0
				_hud.draw_colored_polygon(pts.call([Vector2(0, y - 6), Vector2(13 - k * 2, y + 7), Vector2(-13 + k * 2, y + 7)]), coul)
		"cuve":
			_hud.draw_colored_polygon(pts.call([Vector2(-12, -8), Vector2(12, -8), Vector2(14, 0), Vector2(12, 15), Vector2(-12, 15), Vector2(-14, 0)]), coul)
			_hud.draw_colored_polygon(pts.call([Vector2(-5, -9), Vector2(-8, -18), Vector2(8, -18), Vector2(5, -9)]), coul)
			_hud.draw_line(c + Vector2(-13, 4) * e, c + Vector2(13, 4) * e, Color(ENCRE if coul != ENCRE else CREME, coul.a), 3 * e, true)
		_:
			var s := -1.0 if cle == "patte_g" else 1.0
			_hud.draw_colored_polygon(pts.call([Vector2(-6, -18), Vector2(6, -18), Vector2(8, 0), Vector2(11, 7), Vector2(-11, 7), Vector2(-8, 0)]), coul)
			for x: float in [-8.0, 0.0, 8.0]:
				_hud.draw_colored_polygon(pts.call([Vector2(x - 3.5, 8), Vector2(x + 3.5, 8), Vector2(x + 2.5 * s, 18)]), coul)


## Repère autour de la pièce verrouillée.
func _dessine_visee() -> void:
	var v := monde.visee
	_bat_visee = maxf(0.0, _bat_visee - get_process_delta_time() * 4.0)
	var cam := monde.camera
	if not v.active or cam.is_position_behind(v.point()) or monde.machine.etat == Machine.Etat.AGONIE:
		return
	var c := cam.unproject_position(v.point())
	var r := clampf(420.0 / maxf(2.0, cam.position.distance_to(v.point())), 34.0, 74.0) * (1.0 + 0.9 * _bat_visee)
	var tour := Time.get_ticks_msec() * 0.0012 + _bat_visee * 1.5
	var coul := JAUNE if v.piece and v.piece.descellee else ROUGE
	for k in 4:
		var a0 := tour + k * PI / 2
		_hud.draw_arc(c, r, a0, a0 + 0.95, 12, ENCRE, 11, true)
		_hud.draw_arc(c, r, a0 + 0.04, a0 + 0.91, 12, coul, 6, true)
	if v.piece:
		_mot(c + Vector2(0, r + 20), v.piece.titre, 22, coul.lightened(0.35))


## Grosses attaques en préparation : un point d'exclamation sur l'ennemi, ou une flèche rouge au bord
## de l'écran s'il est hors champ. Et un bouclier près de la vie quand le héros est à couvert.
func _dessine_alertes() -> void:
	var h := monde.heros
	if h._accroupi > 0.0:
		var c := Vector2(382, 40)
		var e := ease(h._accroupi, 0.4) * 1.0
		var forme := func(k: float) -> PackedVector2Array:
			return PackedVector2Array([c + Vector2(-19, -20) * k * e, c + Vector2(0, -26) * k * e, c + Vector2(19, -20) * k * e, c + Vector2(16, 8) * k * e, c + Vector2(0, 25) * k * e, c + Vector2(-16, 8) * k * e])
		if e > 0.1:
			_hud.draw_colored_polygon(forme.call(1.0), ENCRE)
			_hud.draw_colored_polygon(forme.call(0.78), Color(0.45, 0.85, 0.5))
	var cam := monde.camera
	var bat := 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.02)
	var marge := Rect2(Vector2(60, 130), _hud.size - Vector2(120, 260))
	for a in monde.attaques.en_cours:
		if not is_instance_valid(a.ennemi) or a.t > GrossesAttaques.ANNONCES[a.genre]:
			continue
		var but: Vector3 = a.ennemi.position + Vector3.UP * 3.6
		var p := cam.unproject_position(but)
		var derriere := cam.is_position_behind(but)
		if derriere or not marge.has_point(p):
			var milieu := _hud.size / 2
			var d := (p - milieu) * (-1.0 if derriere else 1.0)
			if derriere:
				d.y = absf(d.y)  # Derrière soi : toujours vers le bas de l'écran.
			d = d.normalized() if d.length() > 1.0 else Vector2.DOWN
			p = (milieu + d * 2000).clamp(marge.position, marge.end)
			var u := d.orthogonal()
			_hud.draw_colored_polygon(PackedVector2Array([p + d * 52, p + u * 20 + d * 22, p - u * 20 + d * 22]), ROUGE)
		else:
			p.y -= 34.0  # Au-dessus de sa bulle.
		_disque(p, 25 + 5 * bat, ROUGE, 0.95)
		_mot(p, "!", 40, CREME, _titre_police)


func _etoile(c: Vector2, r: float, coul: Color) -> void:
	var p := PackedVector2Array()
	for k in 10:
		p.append(c + Vector2.UP.rotated(k * PI / 5.0) * (r if k % 2 == 0 else r * 0.48))
	_hud.draw_colored_polygon(p, coul)


## Sous la fiche : les étoiles, puis ce que NORMA sait. La barre se vide quand elle l'a perdu ; vide, c'est la paix.
func _dessine_recherche() -> void:
	var rch := monde.recherche
	var dt := get_process_delta_time()
	_paix_vue = maxf(0.0, _paix_vue - dt)
	_recherche_vue = move_toward(_recherche_vue, 1.0 if rch.traque() or _paix_vue > 0.0 else 0.0, dt * 4.0)
	if rch.etoiles > _etoiles_vues:
		for k in range(_etoiles_vues, rch.etoiles):
			_etoiles_bat[k] = 1.0
	_etoiles_vues = rch.etoiles
	if _recherche_vue <= 0.0:
		return
	var o := Vector2(lerpf(-190.0, 34.0, ease(_recherche_vue, 0.3)), 152)
	var t := Time.get_ticks_msec() * 0.001
	var perdu := rch.etat == Recherche.Etat.PERDU
	if rch.traque():
		for k in Recherche.SEUILS.size():
			_etoiles_bat[k] = maxf(0.0, _etoiles_bat[k] - dt * 2.0)
			if monde.niveau < Recherche.NIVEAUX[k]:
				continue
			var c := o + Vector2(16 + 42 * k, 0)
			var plein := k < rch.etoiles
			var coul := JAUNE if plein else Color(0.42, 0.4, 0.52)
			if plein and perdu and fposmod(t * 2.2, 1.0) < 0.4:
				coul = CREME
			var r := 17.0 + 11.0 * sin(_etoiles_bat[k] * PI)
			_etoile(c + Vector2(0, 2), r + 7.0, ENCRE)
			_etoile(c, r, coul)
	var mot := "LA PAIX !"
	var vert := Color(0.5, 0.88, 0.45)
	var teinte := vert
	if rch.cache and rch.traque():
		mot = "BIEN CACHÉ"
	elif perdu:
		mot = "ON TE CHERCHE"
		teinte = JAUNE
	elif rch.etat == Recherche.Etat.VU:
		mot = "REPÉRÉ !"
		teinte = Color(1.0, 0.45, 0.38)
	var y := 38.0 if rch.traque() else 0.0
	var l := _titre_police.get_string_size(mot, HORIZONTAL_ALIGNMENT_LEFT, -1, 24).x
	_mot(o + Vector2(l * 0.5, y), mot, 24, teinte, _titre_police)
	if rch.traque() and (perdu or rch.cache):
		_jauge(Rect2(o.x, o.y + y + 22, 150, 10), rch.reste(), teinte)


## Le bouton n'existe que quand il sert : NORMA le cherche, ou il est déjà dessous.
func _dessine_carton() -> void:
	var h := monde.heros
	var dt := get_process_delta_time()
	_presse_carton = maxf(0.0, _presse_carton - dt * 5.0)
	var oui := h.carton.actif or (monde.recherche.traque() and not h.planche.active and not h.nage.actif and not h.envol.vole)
	_carton_vu = move_toward(_carton_vu, 1.0 if oui else 0.0, dt * 5.0)
	if _carton_vu <= 0.0:
		return
	var c := _pos_carton()
	var r := (44.0 - 6.0 * _presse_carton) * ease(_carton_vu, 0.4)
	_disque(c, r, Color(0.78, 0.55, 0.32) if not h.carton.actif else Color(0.4, 0.75, 0.42), 0.95)
	if _carton_vu > 0.6:
		_mot(c, "CARTON" if not h.carton.actif else "SORTIR", 21, CREME, _titre_police)


func _compte_armee() -> void:
	var a := monde.armee
	if a == null or a.finie or is_instance_valid(_banniere):
		return
	var m := Vector2(_hud.size.x / 2, lerpf(74.0, 146.0, ease(_cartes, 0.3)))
	_mot(m, "%d" % maxi(a.restants, 0), 46, JAUNE, _titre_police)
	_jauge(Rect2(m.x - 150, m.y + 26, 300, 14), float(a.restants) / a.total, ROUGE)


## Morneville : ce qui tient encore, et les quatre piliers de chaque étage, empilés comme la ville.
func _etat_ville() -> void:
	var v := monde as VilleGrise
	if v == null or v.fini or is_instance_valid(_banniere):
		return
	var m := Vector2(_hud.size.x / 2, lerpf(74.0, 146.0, ease(_cartes, 0.3)))
	_jauge(Rect2(m.x - 150, m.y - 8, 300, 16), v.debout, Color(0.78, 0.81, 0.86))
	_mot(m + Vector2(0, 26), "Ville debout : %d %%" % ceili(v.debout * 100.0), 20, CREME)
	var ici := v.niveau_de(monde.heros.position)
	for k in 3:
		var e := v.etages[2 - k]
		var large := 92.0 + 30.0 * k
		var o := Vector2(100, 184 + 44 * k)
		var gronde := e.etat == Etage.Etat.GRONDE
		var c := Color(0.8, 0.83, 0.88)
		if not e.tient():
			c = Color(ENCRE, 0.25)
		elif gronde:
			c = ROUGE if int(Time.get_ticks_msec() / 140.0) % 2 else JAUNE
		_hud.draw_style_box(_boite_ronde(ENCRE if e.tient() else Color(ENCRE, 0.2), 6), Rect2(o.x - large * 0.5 - 3, o.y - 3, large + 6, 16))
		_hud.draw_style_box(_boite_ronde(c, 4), Rect2(o.x - large * 0.5, o.y, large, 10))
		if ici == e.num:  # Il est sur ce plancher-là.
			_hud.draw_circle(o + Vector2(-large * 0.5 - 13, 4), 6, JAUNE, true, -1, true)
		for j in 4:
			var p := o + Vector2((j - 1.5) * large * 0.25, 25)
			var casse := e.piliers[j].detruit or e.piliers[j].restants == 0
			if e.tient():
				_hud.draw_style_box(_boite_ronde(ENCRE, 4), Rect2(p.x - 8, p.y - 11, 16, 24))
				_hud.draw_style_box(_boite_ronde(Color.from_hsv(j * 0.24 + 0.02, 0.7, 1.0) if casse else Color(0.6, 0.64, 0.72), 3), Rect2(p.x - 5, p.y - 8, 10, 18))
	if ici == 0:
		_hud.draw_circle(Vector2(100 - 89, 184 + 44 * 3 + 4), 6, JAUNE, true, -1, true)
	if monde.heros.rouleau_coups > 0:
		_mot(Vector2(130, 340), "Rouleau : %d coup%s" % [monde.heros.rouleau_coups, "s" if monde.heros.rouleau_coups > 1 else ""], 22, Color(1.0, 0.6, 0.85))


## La jauge de bruit, avec son oreille, et la cloche qui approche. Pendant le combat, elle mesure le vacarme.
func _etat_chutt() -> void:
	var v := monde as VillageChutt
	if v == null or v.fini or v.etape == VillageChutt.E.ARRIVEE or v.etape > VillageChutt.E.OREILLE or is_instance_valid(_banniere):
		return
	var t := Time.get_ticks_msec() * 0.001
	var part := v.bruit / VillageChutt.BRUIT_MAX
	var combat := not v.discret()
	var m := Vector2(_hud.size.x / 2, lerpf(78.0, 150.0, ease(_cartes, 0.3)))
	var coul := Color(0.5, 0.85, 0.6).lerp(JAUNE, minf(1.0, part * 2.0)).lerp(ROUGE, maxf(0.0, part * 2.0 - 1.0))
	if combat:
		coul = JAUNE.lerp(Color(1.0, 0.5, 0.2), part)
	elif v.couvert():
		coul = Color(0.5, 0.8, 1.0)
	var e := m + Vector2(-172, 0) + Vector2(sin(t * 50.0), cos(t * 43.0)) * (3.0 * smoothstep(0.55, 1.0, part))
	_jauge(Rect2(m.x - 140, m.y - 9, 300, 18), v.oreille.sourde / Oreille.SOURDE if v.oreille.sourde > 0.0 else part, ROUGE if v.oreille.sourde > 0.0 else coul)
	_disque(e, 23.0 + 5.0 * part, Color(0.98, 0.76, 0.72))  # L'oreille.
	_hud.draw_arc(e + Vector2(1, -2), 13, -2.7, 1.5, 18, ENCRE, 4, true)
	_hud.draw_arc(e + Vector2(0, 0), 6, -2.4, 1.9, 12, ENCRE, 4, true)
	var dit := "Bruit"
	if v.oreille.sourde > 0.0:
		dit = "SOURDE ! TAPE !"
	elif combat:
		dit = "VACARME : fais-en plus !"
	elif v.couvert():
		dit = "LA CLOCHE COUVRE TOUT : TAPE !"
	elif part > 0.6:
		dit = "chut… chut… CHUT !"
	_mot(m + Vector2(10, 27), dit, 20, CREME)
	if combat:
		_jauge(Rect2(m.x - 110, m.y + 46, 240, 12), v.oreille.vie, Color(0.95, 0.55, 0.6))
		return
	if not v._clochette.visible:
		return
	var o := m + Vector2(200, 0)  # La cloche : l'anneau se remplit jusqu'à la prochaine volée.
	var sonne := v.cloche > 0.0
	_disque(o, 23.0 + (4.0 * absf(sin(t * 9.0)) if sonne else 0.0), JAUNE if sonne else CREME)
	var part_c := v.cloche / VillageChutt.CLOCHE_DURE if sonne else 1.0 - v.cloche_t / VillageChutt.CLOCHE_TOUS
	_hud.draw_arc(o, 29, -PI / 2, -PI / 2 + TAU * clampf(part_c, 0.0, 1.0), 32, JAUNE, 6, true)
	var a := 0.4 * sin(t * 12.0) if sonne else 0.0
	_hud.draw_set_transform(o, a)
	_hud.draw_colored_polygon(PackedVector2Array([Vector2(-5, -12), Vector2(5, -12), Vector2(9, 5), Vector2(13, 9), Vector2(-13, 9), Vector2(-9, 5)]), ENCRE)
	_hud.draw_circle(Vector2(0, 12), 4, ENCRE, true, -1, true)
	_hud.draw_set_transform(Vector2.ZERO)
	if sonne:  # C'est le moment : le gros bouton s'illumine.
		_hud.draw_arc(_pos_frappe(), 96 + 5 * sin(t * 12.0), 0, TAU, 48, Color(JAUNE, 0.9), 7, true)
## Le camp de NORMA où il se trouve : ce qui tient encore, barré au fur et à mesure, et la sirène.
func _etat_camp() -> void:
	var c := monde.camps.proche()
	_camp_vu = move_toward(_camp_vu, 1.0 if c and not is_instance_valid(_banniere) and monde.plaine.defi == null and monde.livraisons.active < 0 and _popup == null else 0.0, get_process_delta_time() * 4.0)
	if c:
		_camp = c
	if _camp_vu <= 0.0 or not is_instance_valid(_camp):
		return
	var m := Vector2(_hud.size.x / 2, lerpf(-70.0, lerpf(124.0, 168.0, ease(_cartes, 0.3)), ease(_camp_vu, 0.3)))
	_mot(m - Vector2(0, 30), _camp.fiche.nom, 22, CREME, _titre_police)
	var l := _camp.batiments.size() + _camp.miradors.size() + 1
	var x := m.x - (l - 1) * 23.0
	for b in _camp.batiments:
		if b == _camp.tour:
			var p := _camp.defense.pieds()
			_pastille_camp(Vector2(x, m.y + 6), "tour", b.detruit, float(p.x) / maxi(p.y, 1))
			x += 46.0
			continue
		_pastille_camp(Vector2(x, m.y + 6), "maison", b.detruit, 1.0 - clampf((1.0 - float(b.restants) / b.total) / 0.55, 0.0, 1.0))
		x += 46.0
	_pastille_camp(Vector2(x, m.y + 6), "pompe", _camp.pompe_cassee(), _camp.vie_pompe())
	x += 46.0
	for s in _camp.miradors:
		_pastille_camp(Vector2(x, m.y + 6), "sirene", not _camp.debout(s), 1.0)
		x += 46.0
	if _camp.defense and _camp.defense.fachee():  # Les pieds de la tour, un par un : on voit la fin arriver.
		var p := _camp.defense.pieds()
		var pas := minf(20.0, 340.0 / p.y)
		for k in p.y:
			var r := Rect2(m.x - pas * p.y * 0.5 + pas * k, m.y + 36, pas - 4.0, 20)
			_hud.draw_rect(r.grow(2.5), ENCRE)
			_hud.draw_rect(r, JAUNE if k < p.x else Color(0.35, 0.36, 0.45))


func _pastille_camp(c: Vector2, quoi: String, casse: bool, vie: float) -> void:
	var fond := Color(0.42, 0.48, 0.64)
	if quoi == "sirene" and _camp.etat == Camp.Etat.SIRENE and not casse:
		fond = ROUGE if int(Time.get_ticks_msec() / 160.0) % 2 else JAUNE
	_hud.draw_circle(c, 20, Color(ENCRE, 0.45 if casse else 1.0), true, -1, true)
	if not casse:
		_hud.draw_circle(c, 15, fond, true, -1, true)
		if vie < 1.0:
			_hud.draw_arc(c, 17.5, -PI / 2, -PI / 2 + TAU * vie, 28, ROUGE.lerp(Color(0.5, 0.85, 0.4), vie), 4, true)
	var t := Color(CREME, 0.5 if casse else 1.0)
	match quoi:
		"maison":
			_hud.draw_colored_polygon(PackedVector2Array([c + Vector2(-10, 0), c + Vector2(0, -9), c + Vector2(10, 0), c + Vector2(7, 0), c + Vector2(7, 8), c + Vector2(-7, 8), c + Vector2(-7, 0)]), t)
		"tour":
			_hud.draw_rect(Rect2(c + Vector2(-9, -10), Vector2(18, 9)), t)
			for k in 3:
				_hud.draw_rect(Rect2(c + Vector2(-8.5 + 7 * k, -1), Vector2(3, 10)), t)
		"pompe":
			for k in 4:
				_hud.draw_rect(Rect2(c + Vector2(-6, -9 + k * 4.5), Vector2(12, 4.5)), Color(Color.from_hsv(k * 0.22, 0.75, 1.0), t.a))
		"sirene":
			_hud.draw_colored_polygon(PackedVector2Array([c + Vector2(-9, -3), c + Vector2(-3, -3), c + Vector2(6, -9), c + Vector2(6, 9), c + Vector2(-3, 3), c + Vector2(-9, 3)]), t)
	if casse:
		_hud.draw_line(c + Vector2(-12, 12), c + Vector2(12, -12), Color(0.5, 0.85, 0.4), 5, true)


## Boutons de la planche, vitesse, et déroulé du défi en cours.
func _dessine_planche() -> void:
	var pl := monde.heros.planche
	if pl.verrouillee:
		return
	var c := _pos_planche()
	var appel := 0.0 if _planche_connue else 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.006)  # Il bat tant qu'on ne l'a jamais touché.
	if appel > 0.0:
		_hud.draw_arc(c, 54 + 8 * appel, 0, TAU, 40, Color(CREME, 0.7 * (1.0 - appel)), 6, true)
		if monde.temps > 5.0 and not _planche_dite and _joue():
			_planche_dite = true
			monde.message.emit("Touche PLANCHE pour la sortir, où tu veux")
	_disque(c, 46 + 3 * appel + 6 * _presse_planche, Color(0.4, 0.82, 0.95) if not pl.active else CREME, 0.95)
	_mot(c + Vector2(0, 24), "PLANCHE" if not pl.active else "RANGER", 17, CREME, _titre_police)
	c.y -= 8
	# Petite planche de profil ; une flèche vers le bas quand il s'agit d'en descendre.
	_hud.draw_polyline(PackedVector2Array([c + Vector2(-21, -7), c + Vector2(-14, 0), c + Vector2(14, 0), c + Vector2(21, -7)]), ENCRE, 6, true)
	for x: float in [-10.0, 10.0]:
		_hud.draw_line(c + Vector2(x, 7), c + Vector2(x, 14), ENCRE if not pl.active else Color(0.2, 0.6, 0.9), 5, true)
	if _atelier_visible():
		var a := _pos_atelier()
		var bat := 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.008)
		_disque(a, 29 + (4 * bat if pl.points > 0 else 0.0), JAUNE if pl.points > 0 else Color(0.8, 0.77, 0.72), 0.95)
		_hud.draw_line(a + Vector2(-11, 11), a + Vector2(6, -6), ENCRE, 7, true)  # Clé
		_hud.draw_arc(a + Vector2(9, -9), 7, -0.2, 4.9, 16, ENCRE, 6, true)
		if pl.points > 0:
			_disque(a + Vector2(-24, -20), 13, ROUGE)
			_mot(a + Vector2(-24, -20), str(pl.points), 18, CREME)
	if _bascule > 0.0:
		var pousse := ease(_bascule, 0.4)
		var g := _pos_pouce()
		var rg: float = (84.0 - 8.0 * _pedales[0]) * pousse
		_disque(g, rg, Color(0.36, 0.72, 0.36).lightened(0.18 * _pedales[0]), 0.93)
		_hud.draw_arc(g, rg + 9, -PI / 2, -PI / 2 + TAU * pl.gaz, 48, Color(0.75, 1.0, 0.6), 7, true)
		var f := _pos_frein()
		_disque(f, (56.0 - 6.0 * _pedales[1]) * pousse, ROUGE.lightened(0.15 * _pedales[1]), 0.93)
		if _bascule > 0.7:
			_mot(g, "GAZ", 46, CREME, _titre_police)
			_mot(f, "FREIN", 28, CREME, _titre_police)
		var t := _pos_turbo()
		var r := 50.0 * ease(_bascule, 0.4)
		var dispo := pl.turbo > 0.12
		_disque(t, r - (5.0 if pl.pousse else 0.0), Color(1.0, 0.6, 0.2) if dispo else Color(0.45, 0.32, 0.28), 0.93)
		_hud.draw_arc(t, r + 7, -PI / 2, -PI / 2 + TAU * _turbo_vu, 48, Color(1.0, 0.85, 0.35), 8, true)
		if _bascule > 0.7:
			_mot(t, "TURBO", 25, CREME, _titre_police)
		var v := Vector2(monde.heros.velocity.x, monde.heros.velocity.z).length()
		var bas := Vector2(_hud.size.x / 2, _hud.size.y - 46 + 90 * (1.0 - _bascule))
		_mot(bas, "%d km/h" % int(v * 3.6), 40, CREME.lerp(Color(1.0, 0.6, 0.2), clampf(v / 25.0 - 0.7, 0, 1)), _titre_police)
		if monde.plaine.boulons.size():
			_mot(bas - Vector2(0, 34), "Boulons : %d/%d" % [monde.plaine.boulons_pris, monde.plaine.boulons.size()], 20, JAUNE)
		if v > 24.0:
			_traits_vitesse(v)
	var defi := monde.plaine.defi
	if defi:
		var m := Vector2(_hud.size.x / 2, 82)
		_mot(m, "%.1f s" % defi.temps, 44, JAUNE if defi.temps <= defi.or_ else (CREME if defi.temps <= defi.argent else Color(0.95, 0.65, 0.4)), _titre_police)
		_mot(m + Vector2(0, 34), "Porte %d/%d" % [defi.prochaine, defi.portes.size() - 1], 20, CREME)


## Sombre pendant la recharge, avec un anneau qui se remplit et le temps qui reste ; un éclat quand elle revient.
func _dessine_bombe() -> void:
	var n := monde.bombes.stock
	_bombe_vue = move_toward(_bombe_vue, 1.0 if n > 0 and _bascule < 0.5 else 0.0, get_process_delta_time() * 5.0)
	if _bombe_vue <= 0.0:
		return
	var c := _pos_bombe()
	var r := 40.0 * ease(_bombe_vue, 0.4) * (0.88 if monde.bombes.vise else 1.0)
	_disque(c, r, Color(1.0, 0.62, 0.2), 0.92)
	_hud.draw_circle(c + Vector2(-2, 4), r * 0.5, ENCRE, true, -1, true)
	if monde is VilleGrise:  # Ici, elles sont pleines de peinture.
		for k in 5:
			_hud.draw_arc(c + Vector2(-2, 4), r * 0.34, k * TAU / 5, (k + 1) * TAU / 5, 8, Color.from_hsv(k / 5.0, 0.75, 1.0), r * 0.26, true)
	_hud.draw_circle(c + Vector2(-9, -3), r * 0.12, CREME, true, -1, true)
	_hud.draw_line(c + Vector2(6, -13), c + Vector2(15, -24), ENCRE, 5, true)
	_hud.draw_circle(c + Vector2(16, -26), 5.0 + 2.0 * sin(Time.get_ticks_msec() * 0.02), JAUNE, true, -1, true)
	_mot(c + Vector2(27, 25), "x%d" % n, 24, CREME, _titre_police)


## Vol, météorite et bâtiment à soulever.
func _dessine_demesure() -> void:
	var h := monde.heros
	var dt := get_process_delta_time()
	_souleve_vu = move_toward(_souleve_vu, 1.0 if h.fardeau.a_soulever() else 0.0, dt * 6.0)
	if _souleve_vu > 0.0:
		var c := _pos_souleve()
		var r := (45.0 + 3.0 * sin(Time.get_ticks_msec() * 0.01)) * ease(_souleve_vu, 0.4)
		_disque(c, r, JAUNE, 0.95)
		if _souleve_vu > 0.6:
			_mot(c, "SOULEVER", 19, CREME, _titre_police)
	if not h.envol.vole and h.envol.meteore < 0.0:
		return
	var v := h.velocity.length()
	var bas := Vector2(_hud.size.x / 2, _hud.size.y - 46)
	_mot(bas, "%d m" % int(h.position.y), 40, CREME, _titre_police)
	_mot(bas - Vector2(0, 34), "%d km/h" % int(v * 3.6), 20, JAUNE)
	if v > 26.0:
		_traits_vitesse(v)


## Traits de vitesse sur les bords.
func _traits_vitesse(v: float) -> void:
	var milieu := _hud.size / 2
	for k in 14:
		var ang := k * 2.399963 + int(Time.get_ticks_msec() / 60) * 0.7
		var d := Vector2(cos(ang), sin(ang) * 0.6)
		_hud.draw_line(milieu + d * 560, milieu + d * (610 + (v - 24.0) * 14), Color(1, 1, 1, clampf((v - 24.0) * 0.04, 0, 0.4)), 3, true)


## SPRINT au sol, TURBO en vol. Allumé, il s'éclaire et un arc tourne autour.
func _dessine_fonce() -> void:
	var h := monde.heros
	_fonce_vu = move_toward(_fonce_vu, 1.0 if h.turbo else 0.0, get_process_delta_time() * 6.0)
	var ouvert := 1.0 - ease(_bascule, 0.4)
	if ouvert < 0.05:
		return
	var c := _pos_fonce()
	var t := Time.get_ticks_msec() * 0.001
	_disque(c, (39.0 + 4.0 * _fonce_vu * (1.0 + 0.4 * sin(t * 9.0))) * ouvert, Color(0.55, 0.5, 0.85).darkened(0.5 if h.essouffle and not h.envol.vole else 0.0).lerp(JAUNE, _fonce_vu), 0.92)
	if _fonce_vu > 0.1:
		for k in 3:
			var a := t * 7.0 + k * TAU / 3.0
			_hud.draw_arc(c, 48.0, a, a + 1.1 * _fonce_vu, 12, Color(1.0, 0.95, 0.75, 0.9), 5, true)
	if ouvert > 0.6:
		_mot(c, "TURBO" if h.envol.vole else "SPRINT", 18, CREME, _titre_police)
	if h.sprint > 0.6:
		_traits_vitesse(24.0 + 10.0 * h.sprint)


func _dessine_roulade() -> void:
	var dt := get_process_delta_time()
	_roulade = maxf(0.0, _roulade - dt * 5)
	var h := monde.heros
	var repos := h.roulade_repos if not h.nage.actif else 0.0
	if repos > 0.0:
		_roulade_prete = 0.0
	else:
		_roulade_prete = minf(1.0, _roulade_prete + dt * 3.0)
	var ouvert := 1.0 - ease(_bascule, 0.4)
	if ouvert < 0.05:
		return
	var c := _pos_roulade()
	var coul := Color(0.3, 0.78, 0.68)
	var r := (43.0 - 6.0 * _roulade + 9.0 * sin(_roulade_prete * PI)) * ouvert
	_disque(c, r, coul if repos <= 0.0 else coul.darkened(0.55), 0.92 if repos <= 0.0 else 0.75)
	if repos > 0.0:
		var part := 1.0 - repos / (Heros.ROULADE + h.repos_roulade())
		_hud.draw_arc(c, r + 1, -PI / 2, -PI / 2 + TAU * part, 40, coul.lightened(0.2), 8, true)
	if ouvert < 0.6:
		return
	if h.nage.actif:
		_mot(c, "PLONGER" if not h.nage.plonge else "AU FOND", 20, CREME, _titre_police)
	elif repos > 0.0:
		_mot(c, "%.1f" % repos, 26, Color(CREME, 0.8), _titre_police)
	else:
		_mot(c, "ROULADE" if not h.envol.vole else "DESCENDRE", 20 if not h.envol.vole else 17, CREME, _titre_police)


func _dessine_pouvoir(p: int) -> void:
	if not monde.heros.pouvoirs.debloque(p):
		return
	var pret := monde.heros.pouvoirs.pret(p)
	var c := _pos_pouvoir(p)
	if _eclat[p] < 0.0:
		c.x += sin(_eclat[p] * 30.0) * 7.0 * -_eclat[p]
	var bat := sin(Time.get_ticks_msec() * 0.007 + p) * 0.5 + 0.5
	var r := (38.0 + (2.5 * bat if pret else -2.0) + 14.0 * maxf(_eclat[p], 0.0)) * (1.0 - _bascule)
	var coul: Color = Pouvoirs.COULEURS[p]
	_disque(c, r, coul if pret else coul.darkened(0.55), 0.95 if pret else 0.75)
	if pret:
		_hud.draw_arc(c, r + 5, 0, TAU, 40, Color(CREME, 0.5 + 0.5 * bat), 4, true)
	else:
		_hud.draw_arc(c, r + 1, -PI / 2, -PI / 2 + TAU * _charge_vue[p], 40, coul, 8, true)
	if _bascule < 0.4:
		_mot(c, Pouvoirs.COURTS[p], 21, CREME if pret else Color(CREME, 0.7), _titre_police)


## Flèche au bord de l'écran (ou marqueur sur la cible) vers le prochain bâtiment à abattre.
func _fleche_cible() -> void:
	if livraisons.fleche():
		return
	if monde.plaine.defi:
		_fleche_vers(monde.plaine.vise(), int(monde.heros.position.distance_to(monde.plaine.vise())))
		return
	if plan.fleche() or quetes.fleche() or monde.cible == null or monde.fini:
		return
	var b := monde.cible
	var haut := monde.hauteur_cible()
	if b is Batiment:
		haut = b.taille.y * b.cote + 3.0
	elif monde.machine.active and monde.machine.etat != Machine.Etat.NOYAU and monde.heros.position.distance_to(b.global_position) < 18.0:
		return  # Assez près : on ne voit que lui.
	_fleche_vers(b.global_position + Vector3.UP * haut, int(monde.heros.position.distance_to(b.global_position)))


func _fleche_vers(but: Vector3, dist: int, coul := JAUNE) -> void:
	var cam := monde.camera
	var ecran := _hud.size
	var p := cam.unproject_position(but)
	var derriere := cam.is_position_behind(but)
	var marge := Rect2(Vector2(90, 135), ecran - Vector2(180, 380))
	if not derriere and marge.has_point(p):
		p.y += sin(Time.get_ticks_msec() * 0.006) * 6
		_hud.draw_colored_polygon(PackedVector2Array([p + Vector2(-19, -24), p + Vector2(19, -24), p + Vector2(0, 8)]), ENCRE)
		_hud.draw_colored_polygon(PackedVector2Array([p + Vector2(-13, -20), p + Vector2(13, -20), p + Vector2(0, 1)]), coul)
		_mot(p + Vector2(0, -40), "%d m" % dist, 22, CREME)
		return
	var milieu := ecran / 2
	var d := (p - milieu) * (-1.0 if derriere else 1.0)
	if d.length() < 1.0:
		d = Vector2.DOWN
	d = d.normalized()
	var q := (milieu + d * 2000).clamp(marge.position, marge.end)
	var u := d.orthogonal()
	_hud.draw_colored_polygon(PackedVector2Array([q + d * 30, q + u * 24 - d * 14, q - u * 24 - d * 14]), ENCRE)
	_hud.draw_colored_polygon(PackedVector2Array([q + d * 21, q + u * 16 - d * 9, q - u * 16 - d * 9]), coul)
	_mot(q - d * 38, "%d m" % dist, 20, CREME)
