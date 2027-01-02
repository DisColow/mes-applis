class_name EditeurVue
extends CanvasLayer
## L'écran de l'éditeur : outils à gauche, réglages de ce qui est pris à droite, petite carte en bas.

const ENCRE := Color(0.11, 0.09, 0.2)
const CREME := Color(1.0, 0.96, 0.87)
const JAUNE := Color(1.0, 0.82, 0.2)
const ROUGE := Color(0.95, 0.3, 0.25)
const BLEU := Color(0.45, 0.75, 0.9)
const VERT := Color(0.5, 0.88, 0.45)
const ORANGE := Color(1.0, 0.68, 0.4)
const GAUCHE := 232.0
const DROITE := 250.0
const HAUT := 62.0
const OUTILS := [["Choisir", BLEU], ["Bâtiments", ORANGE], ["Objets", ORANGE], ["Ennemis", ROUGE], ["Eau", BLEU], ["Relief", VERT], ["Peindre", VERT], ["Forêt", VERT]]
const AIDES := [
	"Clique pour prendre, tire pour déplacer. Tire dans le vide pour en prendre plusieurs.",
	"Choisis un bâtiment, puis clique sur la carte. R pour le tourner, clic droit pour le lâcher.",
	"Choisis un objet, puis clique sur la carte. R pour le tourner, clic droit pour le lâcher.",
	"Choisis un ennemi, puis clique sur la carte.",
	"Lac et cascade : clique pour poser, R pour tourner. Rivière : garde le bouton appuyé et dessine son chemin.",
	"Garde le bouton appuyé et passe sur le sol. Ctrl + molette : taille du pinceau.",
	"Garde le bouton appuyé et passe sur le sol. Ctrl + molette : taille du pinceau.",
	"Garde le bouton appuyé pour planter ou éclaircir. Ctrl + molette : taille du pinceau.",
]
const TEINTES := [Color("ffde8c"), Color("ffad73"), Color("f27861"), Color("e6443f"), Color("b35c99"), Color("338cc7"), Color("b3e6d6"), Color("66b35c"), Color("bdabe6"), Color("949ed9"), Color("d9d9e0"), Color("6b6b80")]

var editeur: Editeur
var _racine := Control.new()
var _boutons_outils: Array[Button] = []
var _palette := VBoxContainer.new()
var _defile := ScrollContainer.new()
var _fiche := PanelContainer.new()
var _message := Label.new()
var _aide := Label.new()
var _etat := Label.new()
var _annuler: Button
var _refaire: Button
var _plan := Control.new()
var _plan_image: ImageTexture
var _retour: Button
var _popup: Control
var _messager: Tween
var _outil_vu := -1
var _tuiles := {}
var _vignettes := {}  ## "genre/quoi" -> Texture2D, faites une par une.
var _a_photographier: Array[Array] = []
var _labo: SubViewport
var _labo_attend := false
var _labo_t := 0
var _taille: HSlider
var _plan_sale := true
var _plan_t := 0.0


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	var t := Theme.new()
	t.default_font = load("res://polices/LilitaOne.ttf")
	t.default_font_size = 17
	_racine.theme = t
	_racine.set_anchors_preset(Control.PRESET_FULL_RECT)
	_racine.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_racine)
	_fait_haut()
	_fait_gauche()
	_fait_bas()
	_fiche.add_theme_stylebox_override("panel", cadre(CREME, 18, 4))
	_fiche.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	_fiche.offset_left = -DROITE - 12
	_fiche.offset_right = -12
	_fiche.offset_top = HAUT + 22
	_fiche.visible = false
	_racine.add_child(_fiche)
	_retour = bouton("Retour à l'éditeur (F5)", JAUNE, func() -> void: editeur.revient(), 250)
	_retour.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	_retour.offset_left = -125
	_retour.offset_right = 125
	_retour.offset_top = 8
	_retour.offset_bottom = 48
	_retour.theme = t
	_retour.visible = false
	add_child(_retour)
	layer = 5
	editeur.change.connect(_maj)
	editeur.choix_change.connect(_maj_fiche)
	editeur.dit.connect(dis)
	editeur.partage.donnee.connect(func(_a: String) -> void: dis("Carte envoyée au téléphone !", false))


# --- Habillage ------------------------------------------------------------------------

static func cadre(coul: Color, rayon := 14, bord := 3) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = coul
	s.set_corner_radius_all(rayon)
	s.set_border_width_all(bord)
	s.border_width_bottom = bord + 3
	s.border_color = ENCRE
	s.content_margin_left = 12
	s.content_margin_right = 12
	s.content_margin_top = 8
	s.content_margin_bottom = 10
	return s


static func teinte_bouton(b: Button, coul: Color) -> void:
	for e: String in ["font_color", "font_hover_color", "font_pressed_color", "font_hover_pressed_color", "font_focus_color"]:
		b.add_theme_color_override(e, ENCRE)
	b.add_theme_color_override("font_disabled_color", Color(ENCRE, 0.35))
	b.add_theme_stylebox_override("normal", cadre(coul))
	b.add_theme_stylebox_override("hover", cadre(coul.lightened(0.25)))
	b.add_theme_stylebox_override("disabled", cadre(coul.lerp(Color(0.85, 0.82, 0.76), 0.75)))
	var p := cadre(coul.darkened(0.1))
	p.border_width_bottom = 3
	p.content_margin_top = 11
	b.add_theme_stylebox_override("pressed", p)


static func bouton(texte: String, coul: Color, action: Callable, large := 0.0) -> Button:
	var b := Button.new()
	b.text = texte
	b.focus_mode = Control.FOCUS_NONE
	b.custom_minimum_size = Vector2(large, 38)
	teinte_bouton(b, coul)
	b.button_down.connect(func() -> void:
		b.pivot_offset = b.size / 2
		b.create_tween().tween_property(b, "scale", Vector2.ONE * 0.95, 0.05))
	b.button_up.connect(func() -> void: b.create_tween().tween_property(b, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT))
	if action.is_valid():
		b.pressed.connect(action)
	return b


static func ligne(texte: String, taille := 17, coul := ENCRE) -> Label:
	var l := Label.new()
	l.text = texte
	l.add_theme_font_size_override("font_size", taille)
	l.add_theme_color_override("font_color", coul)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	return l


func _rang(l: Array, ecart := 8) -> HBoxContainer:
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", ecart)
	for c: Control in l:
		h.add_child(c)
	return h


# --- Cadre de l'écran -------------------------------------------------------------------

func _fait_haut() -> void:
	var p := PanelContainer.new()
	var s := cadre(CREME, 0, 0)
	s.border_width_bottom = 5
	p.add_theme_stylebox_override("panel", s)
	p.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	p.offset_bottom = HAUT
	_racine.add_child(p)
	var titre := Label.new()
	titre.text = "I BREAK YOU, l'éditeur"
	titre.add_theme_font_override("font", load("res://polices/Bangers.ttf"))
	titre.add_theme_font_size_override("font_size", 27)
	titre.add_theme_color_override("font_color", JAUNE)
	titre.add_theme_color_override("font_outline_color", ENCRE)
	titre.add_theme_constant_override("outline_size", 9)
	_annuler = bouton("Annuler", BLEU, func() -> void: editeur.annule())
	_refaire = bouton("Refaire", BLEU, func() -> void: editeur.refais())
	_etat.add_theme_color_override("font_color", Color(ENCRE, 0.6))
	_etat.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_etat.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(_rang([titre, _annuler, _refaire, _etat, bouton("Essayer ici (F5)", JAUNE, demande_essai),
		bouton("Envoyer au téléphone", VERT, envoie), bouton("Donner à Claude", Color(0.78, 0.68, 0.98), donne_a_claude), bouton("Cartes", ORANGE, _cartes), bouton("Aide", CREME, aide)], 10))


func _fait_gauche() -> void:
	var p := PanelContainer.new()
	var s := cadre(CREME, 0, 0)
	s.border_width_right = 5
	s.border_width_bottom = 0
	p.add_theme_stylebox_override("panel", s)
	p.set_anchors_and_offsets_preset(Control.PRESET_LEFT_WIDE)
	p.offset_top = HAUT
	p.offset_right = GAUCHE
	_racine.add_child(p)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 8)
	p.add_child(v)
	_bouton_zone = bouton("", BLEU, zones, 208)
	_bouton_zone.clip_text = true
	v.add_child(_bouton_zone)
	var g := GridContainer.new()
	g.columns = 2
	v.add_child(g)
	for k in OUTILS.size():
		var b := bouton(OUTILS[k][0], OUTILS[k][1], func() -> void: editeur.prend_outil(k as Editeur.Outil), 100)
		b.add_theme_font_size_override("font_size", 16)
		_boutons_outils.append(b)
		g.add_child(b)
	_defile.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_defile.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	v.add_child(_defile)
	_palette.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_palette.add_theme_constant_override("separation", 8)
	_defile.add_child(_palette)


func _fait_bas() -> void:
	for l: Label in [_aide, _message]:
		var s := cadre(CREME if l == _message else Color(ENCRE, 0.82), 16, 4 if l == _message else 0)
		s.content_margin_left = 16
		s.content_margin_right = 16
		s.content_margin_top = 6
		s.content_margin_bottom = 7
		l.add_theme_stylebox_override("normal", s)
		l.add_theme_color_override("font_color", CREME)
		l.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_racine.add_child(l)
	_aide.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_LEFT)
	_aide.offset_left = GAUCHE + 18
	_aide.grow_vertical = Control.GROW_DIRECTION_BEGIN
	_aide.offset_bottom = -12
	_aide.add_theme_font_size_override("font_size", 15)
	_message.add_theme_font_size_override("font_size", 20)
	_message.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	_message.grow_horizontal = Control.GROW_DIRECTION_BOTH
	_message.offset_top = HAUT + 18
	_message.modulate.a = 0.0
	_plan.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_RIGHT)
	_plan.offset_left = -242
	_plan.offset_top = -174
	_plan.offset_right = -12
	_plan.offset_bottom = -12
	_plan.draw.connect(_dessine_plan)
	_plan.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouse and e.button_mask & MOUSE_BUTTON_MASK_LEFT:
			var r := editeur.cadre_monde()
			editeur.vise = r.position + e.position / _plan.size * r.size
			editeur._borne_vise())
	_racine.add_child(_plan)


## Un mot en haut de l'écran, le temps de le lire.
func dis(texte: String, grave := false) -> void:
	_message.text = texte
	_message.add_theme_color_override("font_color", Color(0.8, 0.16, 0.12) if grave else ENCRE)
	_message.reset_size()
	if _messager:
		_messager.kill()
	if texte == "":
		_message.modulate.a = 0.0
		return
	_messager = create_tween()
	_message.pivot_offset = _message.get_combined_minimum_size() * 0.5
	_message.scale = Vector2.ONE * 0.85
	_messager.tween_property(_message, "modulate:a", 1.0, 0.1)
	_messager.parallel().tween_property(_message, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_messager.tween_interval(1.6 + texte.length() * 0.035)
	_messager.tween_property(_message, "modulate:a", 0.0, 0.4)


func cache(oui: bool) -> void:
	_racine.visible = not oui
	_retour.visible = oui
	if oui:
		_ferme()


# --- Mise à jour -------------------------------------------------------------------------

func _maj() -> void:
	_annuler.disabled = not editeur.peut_annuler()
	_refaire.disabled = not editeur.peut_refaire()
	_etat.text = "Enregistré" if editeur.enregistree else "Enregistrement…"
	_aide.text = AIDES[editeur.outil] if editeur.modele.get("genre", "") != "decoupe" else "Clique pour en poser un, ou garde le bouton appuyé et tire une ligne : ils s'alignent tout du long."
	_bouton_zone.text = "%s  ▾" % Mondes.nom(editeur.zone)
	teinte_bouton(_bouton_zone, Mondes.teinte(editeur.zone).lerp(CREME, 0.25))
	var r := editeur.cadre_monde() if editeur.monde else Rect2(0, 0, 230, 162)
	var haut := 162.0 if r.size.x > r.size.y else 230.0
	_plan.offset_top = -12 - haut
	_plan.offset_left = -12 - haut * r.size.x / r.size.y
	_plan_sale = true
	for k in _boutons_outils.size():
		teinte_bouton(_boutons_outils[k], JAUNE if k == editeur.outil else (OUTILS[k][1] as Color).lerp(CREME, 0.45))
	if _outil_vu != editeur.outil:
		_outil_vu = editeur.outil
		_fait_palette()
		_palette.modulate.a = 0.0
		_palette.create_tween().tween_property(_palette, "modulate:a", 1.0, 0.18)
		_maj_fiche()
	for cle: String in _tuiles:
		var pris: bool = not editeur.modele.is_empty() and cle == "%s/%s" % [editeur.modele.genre, editeur.modele.quoi]
		_tuiles[cle].add_theme_stylebox_override("normal", cadre(JAUNE if pris else Color(0.98, 0.91, 0.78), 12, 3))
	if _taille and is_instance_valid(_taille) and absf(_taille.value - editeur.rayon) > 0.1:
		_taille.set_value_no_signal(editeur.rayon)


func _fait_palette() -> void:
	for c in _palette.get_children():
		c.queue_free()
	_tuiles = {}
	_taille = null
	match editeur.outil:
		Editeur.Outil.CHOISIR:
			_palette.add_child(ligne("Prends une chose sur la carte pour la déplacer, la tourner ou l'enlever.\n\nMolette : approcher\nClic droit tenu : tourner la vue\nMolette tenue, ou ZQSD : avancer\nF : aller à ce qui est pris", 15))
		Editeur.Outil.BATIMENTS:
			var vers := func(k: String) -> Array: return ["metier", k, Editeur.nom_metier(k)]
			_palette.add_child(ligne("Maisons", 18))
			_grille(Metiers.FICHES.keys().filter(func(k: String) -> bool: return Metiers.FICHES[k].has("maison")).map(vers))
			_palette.add_child(ligne("À casser", 18))
			_grille(Metiers.FICHES.keys().filter(func(k: String) -> bool: return Metiers.FICHES[k].has("surprise")).map(vers))
			_palette.add_child(ligne("Tours sur pilotis", 18))
			_grille(Metiers.FICHES.keys().filter(func(k: String) -> bool: return Metiers.FICHES[k].has("perchee")).map(vers))
			_palette.add_child(ligne("Lieux", 18))
			_grille(Metiers.FICHES.keys().filter(func(k: String) -> bool: return not Metiers.FICHES[k].has("maison") and not Metiers.FICHES[k].has("surprise") and not Metiers.FICHES[k].has("perchee")).map(vers))
			_palette.add_child(ligne("À régler", 18))
			_grille(Carte.MAISONS.keys().map(func(k: String) -> Array: return ["batiment", k, Carte.MAISONS[k].nom]))
			_palette.add_child(ligne("Une fois posés, les maisons, immeubles et tours changent de taille et de couleurs.", 14))
		Editeur.Outil.OBJETS:
			_tiroirs()
		Editeur.Outil.ENNEMIS:
			_grille(Carte.ENNEMIS.keys().map(func(k: String) -> Array: return ["ennemi", k, Carte.ENNEMIS[k]]))
			_palette.add_child(ligne("Ils sont là en jeu libre. La première mission a ses propres ennemis au village.", 14))
		Editeur.Outil.EAU:
			_grille([["eau", "lac", "Lac"], ["eau", "riviere", "Rivière"], ["eau", "cascade", "Cascade"]])
			_palette.add_child(ligne("L'eau creuse son lit toute seule, et le sol s'y accorde. Une rivière qui touche un lac s'y jette.\n\nPour la reprendre, clique dessus : taille, profondeur et niveau se règlent à droite.\n\nChaque lac assez profond cache un coffre au fond. Derrière une cascade, une grotte cache le sien.", 14))
		Editeur.Outil.RELIEF:
			_choix_uni([["Monter", 0], ["Baisser", 1], ["Lisser", 2], ["Aplanir", 3], ["Comme avant", 4], ["Collines !", 5]], editeur.pinceau, func(v: int) -> void: editeur.prend_pinceau(v as Editeur.Pinceau))
			_palette.add_child(ligne("« Collines ! » en fabrique d'un seul clic, creusées par la pluie. Chaque clic donne une autre forme : Ctrl+Z si elle ne plaît pas, puis retouche avec les autres pinceaux.", 14))
			_glissieres()
		Editeur.Outil.PEINDRE:
			var l := []
			for k in Carte.PEINTURES.size():
				l.append([Carte.PEINTURES[k].nom, k, Color(Carte.PEINTURES[k].c, 1.0)])
			l.append(["Comme avant", -1])
			_choix_uni(l, editeur.couleur, func(v: int) -> void: editeur.couleur = v)
			_glissieres("")
		Editeur.Outil.FORET:
			_choix_uni([["Planter", 1], ["Éclaircir", 0]], int(editeur.plante), func(v: int) -> void: editeur.plante = v == 1)
			_palette.add_child(ligne("Arbres", 15))
			_choix_uni([["Mélangés", 0], ["Sapins", 1], ["Feuillus", 2]], editeur.essence, func(v: int) -> void: editeur.essence = v)
			_glissieres("Densité")


## Les objets, rangés par tiroirs. En chercher un par son nom les ouvre tous.
var _tiroir := "Nature"
var _bouton_zone: Button


func _tiroirs() -> void:
	var cherche := LineEdit.new()
	cherche.placeholder_text = "Chercher…"
	cherche.clear_button_enabled = true
	cherche.custom_minimum_size.y = 36
	cherche.add_theme_font_size_override("font_size", 16)
	cherche.add_theme_color_override("font_color", ENCRE)
	cherche.add_theme_color_override("font_placeholder_color", Color(ENCRE, 0.45))
	cherche.add_theme_color_override("caret_color", ENCRE)
	for e: String in ["normal", "focus"]:
		cherche.add_theme_stylebox_override(e, cadre(Color.WHITE if e == "focus" else Color(1.0, 0.98, 0.93), 12, 3))
	_palette.add_child(cherche)
	var dedans := VBoxContainer.new()
	dedans.add_theme_constant_override("separation", 8)
	_palette.add_child(dedans)
	var remplit := func(mot: String) -> void:
		for c in dedans.get_children():
			c.queue_free()
		_tuiles = {}
		if mot.strip_edges() != "":
			var l := []
			for t: String in Bazar.TIROIRS:
				for k: String in Bazar.TIROIRS[t]:
					if _simple(mot) in _simple(Carte.nom_objet(k) + " " + t):
						l.append([Bazar.genre(k), k, Carte.nom_objet(k)])
			if l.is_empty():
				dedans.add_child(ligne("Rien de ce nom.", 15, Color(ENCRE, 0.6)))
			else:
				_grille(l, dedans)
			return
		_choix_uni(range(Bazar.TIROIRS.size()).map(func(k: int) -> Array: return [Bazar.TIROIRS.keys()[k], k]), Bazar.TIROIRS.keys().find(_tiroir), func(v: int) -> void:
			_tiroir = Bazar.TIROIRS.keys()[v]
			_ouvre_tiroir(dedans), dedans)
		_ouvre_tiroir(dedans)
	cherche.text_changed.connect(remplit)
	cherche.text_submitted.connect(func(_t: String) -> void: cherche.release_focus())
	remplit.call("")


func _ouvre_tiroir(dedans: Control) -> void:
	var avant := dedans.get_node_or_null("tiroir")
	if avant:
		avant.name = "ferme"
		avant.queue_free()
	_tuiles = {}
	var g := _grille(Bazar.TIROIRS[_tiroir].map(func(k: String) -> Array: return [Bazar.genre(k), k, Carte.nom_objet(k)]), dedans)
	g.name = "tiroir"
	g.modulate.a = 0.0
	g.create_tween().tween_property(g, "modulate:a", 1.0, 0.16)


## Sans majuscules ni accents, pour chercher.
static func _simple(t: String) -> String:
	t = t.to_lower()
	for p: Array in [["é", "e"], ["è", "e"], ["ê", "e"], ["â", "a"], ["à", "a"], ["î", "i"], ["ô", "o"], ["û", "u"], ["ç", "c"]]:
		t = t.replace(p[0], p[1])
	return t


## Des tuiles avec l'image de chaque modèle.
func _grille(l: Array, ou: Control = _palette) -> GridContainer:
	var g := GridContainer.new()
	g.columns = 2
	g.add_theme_constant_override("h_separation", 6)
	g.add_theme_constant_override("v_separation", 6)
	ou.add_child(g)
	for x: Array in l:
		var cle := "%s/%s" % [x[0], x[1]]
		var b := bouton("", Color(0.98, 0.91, 0.78), func() -> void: editeur.prend_modele(x[0], x[1]))
		b.custom_minimum_size = Vector2(98, 112)
		b.tooltip_text = x[2]
		var i := TextureRect.new()
		i.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		i.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		i.position = Vector2(8, 5)
		i.size = Vector2(82, 68)
		i.mouse_filter = Control.MOUSE_FILTER_IGNORE
		i.texture = _vignettes.get(cle)
		b.add_child(i)
		var t := ligne(x[2], 13)
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		t.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		t.position = Vector2(5, 72)
		t.size = Vector2(88, 34)
		t.mouse_filter = Control.MOUSE_FILTER_IGNORE
		b.add_child(t)
		if i.texture == null:
			_a_photographier.append([x[0], x[1], i])
		_tuiles[cle] = b
		g.add_child(b)
	return g


## Un seul bouton allumé à la fois. Chaque choix : [nom, valeur], et une couleur si c'est de la peinture.
func _choix_uni(l: Array, actuel: int, action: Callable, ou: Control = _palette) -> void:
	var g := GridContainer.new()
	g.columns = 2
	ou.add_child(g)
	var tous: Array[Button] = []
	for x: Array in l:
		var b := bouton(x[0], CREME, Callable(), 98)
		b.add_theme_font_size_override("font_size", 14)
		b.set_meta("v", x[1])
		var fond: Color = x[2] if x.size() > 2 else Color(0.98, 0.91, 0.78)
		b.set_meta("fond", fond)
		tous.append(b)
		g.add_child(b)
	var peint := func(v: int) -> void:
		for b in tous:
			var pris: bool = b.get_meta("v") == v
			teinte_bouton(b, b.get_meta("fond"))
			if pris:
				var s := cadre(b.get_meta("fond"), 14, 5)
				s.border_color = Color(0.9, 0.35, 0.1)
				b.add_theme_stylebox_override("normal", s)
				b.add_theme_stylebox_override("hover", s)
	peint.call(actuel)
	for b in tous:
		b.pressed.connect(func() -> void:
			action.call(b.get_meta("v"))
			peint.call(b.get_meta("v")))


func _glissieres(force := "Force") -> void:
	_palette.add_child(ligne("Taille du pinceau", 15))
	_taille = _glissiere(2.0, 90.0, editeur.rayon, func(v: float) -> void: editeur.regle_rayon(v))
	if force != "":
		_palette.add_child(ligne(force, 15))
		_glissiere(0.0, 1.0, editeur.force, func(v: float) -> void: editeur.force = v)


func _glissiere(de: float, a: float, v: float, action: Callable, ou: Control = _palette) -> HSlider:
	var s := HSlider.new()
	s.min_value = de
	s.max_value = a
	s.step = (a - de) / 100.0
	s.value = v
	s.focus_mode = Control.FOCUS_NONE
	s.custom_minimum_size.y = 26
	var rail := StyleBoxFlat.new()
	rail.bg_color = Color(ENCRE, 0.35)
	rail.set_corner_radius_all(5)
	rail.content_margin_top = 5
	rail.content_margin_bottom = 5
	s.add_theme_stylebox_override("slider", rail)
	var plein := rail.duplicate()
	plein.bg_color = Color(0.98, 0.6, 0.2)
	s.add_theme_stylebox_override("grabber_area", plein)
	s.add_theme_stylebox_override("grabber_area_highlight", plein)
	s.value_changed.connect(action)
	ou.add_child(s)
	return s


# --- La fiche de ce qui est pris -----------------------------------------------------------

func _maj_fiche() -> void:
	for c in _fiche.get_children():
		_fiche.remove_child(c)
		c.queue_free()
	var l := editeur.choix
	_fiche.visible = not l.is_empty()
	if l.is_empty():
		return
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 7)
	_fiche.add_child(v)
	var c := l[0]
	v.add_child(ligne(editeur.nom_de(c) if l.size() == 1 else "%d choses prises" % l.size(), 21))
	if l.size() == 1:
		var p := editeur.place(c)
		v.add_child(ligne("%s, à %d m du départ" % ["Du jeu d'origine" if c.ajout == null else "Ajouté par toi", roundi(Vector2(p[0], p[1]).distance_to(Vector2(0, 6)))], 14, Color(ENCRE, 0.6)))
		if c.ajout and c.genre == "batiment":
			_fiche_batiment(v, c)
		elif c.genre == "eau":
			_fiche_eau(v, c)
		elif c.genre == "portail":
			_fiche_portail(v, c)
		elif c.genre == "decoupe":
			_fiche_decoupe(v, c)
		elif c.ajout and c.quoi in Carte.PANNEAUX:
			_fiche_panneau(v, c)
		elif c.ajout == null and c.genre == "batiment":
			v.add_child(ligne("Pour changer sa taille ou ses couleurs, fais-en une copie." if editeur.supprimable(c) else "Il sert à l'histoire : tu peux le déplacer, pas l'enlever.", 14))
	if l.any(func(x: Editeur.Chose) -> bool: return x.genre != "foret"):
		v.add_child(bouton("Tourner (R)", BLEU, func() -> void: editeur.tourne()))
	v.add_child(bouton("Copier (Ctrl D)", BLEU, func() -> void: editeur.duplique()))
	if l.any(func(x: Editeur.Chose) -> bool: return x.ajout == null and editeur.carte.bouge.has(x.cle)):
		v.add_child(bouton("Remettre à sa place", ORANGE, func() -> void: editeur.remet_en_place()))
	if l.any(editeur.supprimable):
		v.add_child(bouton("Enlever (Suppr)", ROUGE.lightened(0.25), func() -> void: editeur.supprime()))
	_fiche.reset_size.call_deferred()


func _fiche_batiment(v: VBoxContainer, c: Editeur.Chose) -> void:
	for x: Array in [["h", "Étages"], ["l", "Largeur"], ["p", "Profondeur"]]:
		var n: int = c.ajout[x[0]]
		var t := ligne("%s : %d" % [x[1], n], 16)
		t.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var moins := bouton("-", CREME, func() -> void: editeur.regle(c, x[0], n - 1), 38)
		var plus := bouton("+", CREME, func() -> void: editeur.regle(c, x[0], n + 1), 38)
		moins.disabled = n <= Carte.COTES[x[0]][0]
		plus.disabled = n >= Carte.COTES[x[0]][1]
		v.add_child(_rang([t, moins, plus], 5))
	for x: Array in [["mur", "Murs"], ["toit", "Toit"]]:
		v.add_child(ligne(x[1], 15))
		var g := GridContainer.new()
		g.columns = 6
		for coul: Color in TEINTES:
			var b := bouton("", coul, func() -> void: editeur.regle(c, x[0], coul), 33)
			b.custom_minimum_size.y = 28
			if (c.ajout[x[0]] as Color).is_equal_approx(coul):
				var s := cadre(coul, 10, 4)
				s.border_color = Color(0.9, 0.35, 0.1)
				b.add_theme_stylebox_override("normal", s)
			g.add_child(b)
		v.add_child(g)
	v.add_child(bouton("Toit pointu" if c.ajout.pignon else "Toit plat", CREME, func() -> void: editeur.regle(c, "pignon", not c.ajout.pignon)))
	var chez_eux: bool = c.ajout.camp == 0
	v.add_child(bouton("Aux habitants" if chez_eux else "À NORMA", VERT if chez_eux else ROUGE.lightened(0.25), func() -> void: editeur.regle(c, "camp", 1 - c.ajout.camp)))
	v.add_child(ligne("Le casser fâche les habitants." if chez_eux else "Le casser rapporte de l'expérience.", 13, Color(ENCRE, 0.6)))


## Les rives suivent la glissière en direct ; le lit se creuse quand on la lâche.
func _fiche_eau(v: VBoxContainer, c: Editeur.Chose) -> void:
	var e := editeur.eau_de(c)
	var l := [["rx", "Longueur", 2.0], ["rz", "Largeur", 2.0]] if c.quoi == "lac" else [["l", "Largeur", 1.0]]
	l.append(["h", "Hauteur", 1.0] if c.quoi == "cascade" else ["prof", "Profondeur", 1.0])
	for x: Array in l + [["monte", "Niveau", 1.0]]:
		var dis_ := func(n: float) -> String: return ("%s : %+.1f m" if x[0] == "monte" else "%s : %.1f m") % [x[1], n * x[2]]
		var t := ligne(dis_.call(e[x[0]]), 15)
		v.add_child(t)
		var s := _glissiere(Eau.COTES[x[0]][0], Eau.COTES[x[0]][1], e[x[0]], func(n: float) -> void:
			t.text = dis_.call(n)
			editeur.apercu = {"chose": c, "quoi": x[0], "v": n}, v)
		s.step = 0.5 if x[0] in ["rx", "rz"] else 0.1
		s.set_value_no_signal(e[x[0]])
		s.scrollable = false
		s.drag_ended.connect(func(_change: bool) -> void: editeur.regle.call_deferred(c, x[0], snappedf(s.value, 0.1)))


func _fiche_decoupe(v: VBoxContainer, c: Editeur.Chose) -> void:
	for x: Array in [["l", "Longueur"], ["h", "Hauteur"]]:
		var dis_ := func(n: float) -> String: return "%s : %d m" % [x[1], roundi(n)]
		var t := ligne(dis_.call(c.ajout[x[0]]), 15)
		v.add_child(t)
		var s := _glissiere(Decoupe.COTES[x[0]][0], Decoupe.COTES[x[0]][1], c.ajout[x[0]], func(n: float) -> void: t.text = dis_.call(n), v)
		s.step = 1.0
		s.set_value_no_signal(c.ajout[x[0]])
		s.scrollable = false
		s.drag_ended.connect(func(_change: bool) -> void: editeur.regle.call_deferred(c, x[0], s.value))
	if c.quoi in ["cime", "colline", "sapins"]:
		v.add_child(ligne("Peinture", 15))
		var g := GridContainer.new()
		g.columns = 2
		for k: String in ["prairie", "desert", "neige"]:
			var coul: Color = Decoupe.PEINTURES[k].colline[0]
			if c.quoi != "sapins" or k != "desert":
				g.add_child(bouton({"prairie": "Prairie", "desert": "Sable", "neige": "Neige"}[k], coul if c.ajout.theme == k else coul.lerp(CREME, 0.7), func() -> void: editeur.regle(c, "theme", k), 92))
		v.add_child(g)
	v.add_child(ligne("Rien ne le casse, rien ne passe à travers.", 13, Color(ENCRE, 0.6)))


func _fiche_portail(v: VBoxContainer, c: Editeur.Chose) -> void:
	var ou := editeur.voisines()
	if ou.is_empty():
		v.add_child(ligne("Crée d'abord une autre zone, avec le bouton en haut à gauche.", 14))
		v.add_child(bouton("Mes zones", JAUNE, zones))
		return
	if c.ajout == null:  # Celui du jeu garde sa destination.
		v.add_child(bouton("Aller voir", VERT, func() -> void: va_dans(editeur.vers_de(c))))
		return
	v.add_child(ligne("Il mène à", 15))
	for id: String in ou:
		v.add_child(bouton(Mondes.nom(id), JAUNE if c.ajout.vers == id else CREME, func() -> void: editeur.relie(c, id)))
	if c.ajout.vers in ou:
		v.add_child(bouton("Aller voir", VERT, func() -> void: va_dans(c.ajout.vers)))


func _fiche_panneau(v: VBoxContainer, c: Editeur.Chose) -> void:
	for x: Array in [["dessus", "En grand"], ["dessous", "En petit"]]:
		if x[0] == "dessus" and not c.quoi in ["agglo", "direction"]:
			continue
		v.add_child(ligne(x[1], 15))
		var e := LineEdit.new()
		e.text = str(c.ajout[x[0]]).replace("\n", " / ")
		e.max_length = 40 if x[0] == "dessus" else 80
		e.add_theme_stylebox_override("normal", cadre(Color.WHITE, 10, 3))
		e.add_theme_stylebox_override("focus", cadre(Color.WHITE, 10, 3))
		e.add_theme_color_override("font_color", ENCRE)
		e.add_theme_color_override("caret_color", ENCRE)
		e.text_submitted.connect(func(_t: String) -> void: e.release_focus())
		e.focus_exited.connect(func() -> void:
			if c in editeur.choix:
				editeur.regle.call_deferred(c, x[0], e.text.replace(" / ", "\n")))
		v.add_child(e)
	v.add_child(ligne("« / » pour passer à la ligne", 13, Color(ENCRE, 0.6)))


# --- Fenêtres ------------------------------------------------------------------------------

func _ouvre(titre: String, contenu: Array, large := 520.0) -> void:
	_ferme()
	var fond := ColorRect.new()
	fond.color = Color(ENCRE, 0.0)
	fond.set_anchors_preset(Control.PRESET_FULL_RECT)
	_racine.add_child(fond)
	_popup = fond
	var centre := CenterContainer.new()
	centre.set_anchors_preset(Control.PRESET_FULL_RECT)
	fond.add_child(centre)
	var p := PanelContainer.new()
	var s := cadre(CREME, 24, 5)
	s.set_content_margin_all(24)
	p.add_theme_stylebox_override("panel", s)
	centre.add_child(p)
	var v := VBoxContainer.new()
	v.custom_minimum_size.x = large
	v.add_theme_constant_override("separation", 12)
	p.add_child(v)
	var t := Label.new()
	t.text = titre
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	t.add_theme_font_override("font", load("res://polices/Bangers.ttf"))
	t.add_theme_font_size_override("font_size", 42)
	t.add_theme_color_override("font_color", JAUNE)
	t.add_theme_color_override("font_outline_color", ENCRE)
	t.add_theme_constant_override("outline_size", 12)
	v.add_child(t)
	for c: Control in contenu:
		v.add_child(c)
	fond.create_tween().tween_property(fond, "color:a", 0.55, 0.18)
	p.modulate.a = 0.0
	await get_tree().process_frame
	if is_instance_valid(p):
		p.pivot_offset = p.size / 2
		p.scale = Vector2.ONE * 0.8
		var tw := p.create_tween().set_parallel().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.tween_property(p, "scale", Vector2.ONE, 0.25)
		tw.tween_property(p, "modulate:a", 1.0, 0.12)


func _ferme() -> void:
	editeur.partage.arrete()
	if _popup:
		var f := _popup
		_popup = null
		f.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var tw := f.create_tween()
		tw.tween_property(f, "modulate:a", 0.0, 0.12)
		tw.tween_callback(f.queue_free)


func demande_essai() -> void:
	var g := GridContainer.new()
	g.columns = 3
	for n: int in Editeur.NIVEAUX:
		g.add_child(bouton("Niveau %d" % n, JAUNE if n == editeur.niveau_essai else ORANGE, func() -> void:
			editeur.niveau_essai = n
			editeur.essaie(), 166))
	_ouvre("ESSAYER TA CARTE", [ligne("Tu joues ici, à l'endroit que tu regardes, tous barrages ouverts. F5 pour revenir."), g,
		ligne("Clavier : ZQSD bouger, souris regarder, J taper, Espace sauter, K roulade, B planche, Maj courir.", 15, Color(ENCRE, 0.65)), bouton("Fermer", BLEU, _ferme)])


func envoie() -> void:
	editeur.enregistre()
	var ouvert := editeur.partage.donne(editeur.racine)
	if not ouvert:
		_ouvre("ENVOYER AU TÉLÉPHONE", [ligne("Le PC refuse d'ouvrir la connexion. L'éditeur est peut-être déjà ouvert dans une autre fenêtre."), bouton("Fermer", BLEU, _ferme)])
		return
	_ouvre("ENVOYER AU TÉLÉPHONE", [
		ligne("1. Le téléphone et le PC doivent être sur le même Wi-Fi."),
		ligne("2. Si Windows demande une autorisation pour le réseau, accepte."),
		ligne("3. Sur le téléphone : menu du jeu, « Ma carte », puis « Recevoir du PC »."),
		ligne("Laisse cette fenêtre ouverte pendant l'envoi. Rien ne passe par internet.", 15, Color(ENCRE, 0.65)),
		ligne("Sans Wi-Fi : copie le fichier monde.json sur le téléphone, puis « Ma carte », « Ouvrir un fichier ».", 15, Color(ENCRE, 0.65)),
		_rang([bouton("Ouvrir le dossier", ORANGE, _dossier, 200), bouton("Fermer", BLEU, _ferme, 200)])], 560)
	# partage.donne a été coupé par la fermeture de la fenêtre d'avant : on le rouvre.
	editeur.partage.donne(editeur.racine)


## La carte devient le monde officiel du jeu : Claude la met dans cartes/monde.json, à la version suivante.
func donne_a_claude() -> void:
	if not editeur.enregistre():
		return
	_ouvre("DONNER À CLAUDE", [
		ligne("Ta carte devient le monde du jeu, pour tout le monde, à la prochaine mise à jour."),
		ligne("1. Ouvre le dossier : le fichier monde.json y est déjà choisi."),
		ligne("2. Glisse-le dans la conversation avec Claude."),
		ligne("3. Dis ce que tu voulais faire, si tu veux."),
		ligne("Continue ensuite sur la même carte : la suite s'ajoutera à la version d'après.", 15, Color(ENCRE, 0.65)),
		_rang([bouton("Ouvrir le dossier", JAUNE, _dossier, 200), bouton("Fermer", BLEU, _ferme, 200)])], 560)


func _dossier() -> void:
	OS.shell_show_in_file_manager(ProjectSettings.globalize_path(Editeur.chemin()))


# --- Les zones -----------------------------------------------------------------------------

func va_dans(id: String) -> void:
	_ferme()
	dis("Chargement…")
	await get_tree().create_timer(0.15).timeout  # Le temps que le mot s'affiche.
	editeur.ouvre_zone(id)


## Toutes les cartes du jeu : on clique sur celle qu'on veut modifier.
func zones() -> void:
	var g := GridContainer.new()
	g.columns = 2
	g.add_theme_constant_override("h_separation", 10)
	g.add_theme_constant_override("v_separation", 10)
	for id: String in Mondes.toutes():
		var ici := id == editeur.zone
		var c := Carte.pour(id)
		var b := bouton("", JAUNE if ici else Mondes.teinte(id).lerp(CREME, 0.35), func() -> void: va_dans(id), 300)
		b.custom_minimum_size.y = 74
		var t := ligne(Mondes.nom(id), 21)
		t.position = Vector2(16, 9)
		t.size = Vector2(230, 28)
		t.clip_text = true
		t.autowrap_mode = TextServer.AUTOWRAP_OFF
		var s := ligne("Tu es ici" if ici else (Mondes.FIXES[id].quoi if Mondes.FIXES.has(id) else "%s, %s" % [Mondes.THEMES[c.theme].nom, "encore vide" if c.ajoute.is_empty() else ("%d chose%s" % [c.ajoute.size(), "s" if c.ajoute.size() > 1 else ""])]), 14, Color(ENCRE, 0.65))
		s.position = Vector2(16, 40)
		s.size = Vector2(270, 22)
		for l: Label in [t, s]:
			l.mouse_filter = Control.MOUSE_FILTER_IGNORE
			b.add_child(l)
		if not Mondes.FIXES.has(id):
			var r := bouton("…", CREME, func() -> void: _une_zone(id), 40)
			r.position = Vector2(248, 10)
			b.add_child(r)
		g.add_child(b)
	var d := ScrollContainer.new()
	d.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	d.custom_minimum_size = Vector2(626, minf(338.0, 84.0 * ceilf(Mondes.toutes().size() / 2.0)))
	d.add_child(g)
	var bas: Array = [bouton("Fermer", BLEU, _ferme, 200)]
	if editeur.racine.zones.size() < Mondes.MAX:
		bas.push_front(bouton("Nouvelle zone", VERT, _neuve_zone, 240))
	_ouvre("QUELLE CARTE ?", [ligne("Choisis la carte à modifier. On passe de l'une à l'autre dans le jeu par des portails : ils sont dans « Objets », tiroir « Passages »."), d, _rang(bas)], 640)


func _champ(texte: String, aide_: String) -> LineEdit:
	var e := LineEdit.new()
	e.text = texte
	e.placeholder_text = aide_
	e.max_length = 30
	e.custom_minimum_size.y = 42
	for s: String in ["normal", "focus"]:
		e.add_theme_stylebox_override(s, cadre(Color.WHITE, 12, 3))
	e.add_theme_color_override("font_color", ENCRE)
	e.add_theme_color_override("caret_color", ENCRE)
	e.add_theme_color_override("font_placeholder_color", Color(ENCRE, 0.45))
	return e


func _neuve_zone() -> void:
	var nom := _champ("", "Son nom")
	var g := GridContainer.new()
	g.columns = 2
	for t: String in Mondes.THEMES:
		var b := bouton(Mondes.THEMES[t].nom, Color(Mondes.THEMES[t].sol, 1.0), func() -> void:
			va_dans(editeur.neuve_zone(nom.text, t)), 250)
		b.custom_minimum_size.y = 60
		g.add_child(b)
	_ouvre("NOUVELLE ZONE", [nom, ligne("Puis choisis son sol : la zone s'ouvre, vide, prête à remplir. Elle fait 116 mètres sur 326."), g, bouton("Retour", BLEU, zones)])


func _une_zone(id: String) -> void:
	var nom := _champ(Mondes.nom(id), "Son nom")
	var jette := bouton("Jeter cette zone", ROUGE.lightened(0.25), func() -> void:
		_ouvre("JETER « %s » ?" % Mondes.nom(id).to_upper(), [ligne("Tout ce que tu y as posé s'en va. Les portails qui y mènent seront fermés. Une copie reste dans « Cartes », avec les anciennes."),
			_rang([bouton("Jeter", ROUGE.lightened(0.25), func() -> void:
				editeur.jette_zone(id)
				zones(), 200), bouton("Garder", BLEU, zones, 200)])]))
	jette.disabled = id == editeur.zone
	_ouvre("CETTE ZONE", [nom, _rang([bouton("Renommer", VERT, func() -> void:
		editeur.renomme_zone(id, nom.text)
		zones(), 200), jette]), ligne("Pour jeter la zone ouverte, ouvre d'abord une autre carte.", 14, Color(ENCRE, 0.6)) if id == editeur.zone else ligne("", 8), bouton("Retour", BLEU, zones)])


func _cartes() -> void:
	var c := editeur.carte
	var n: int = c.peinture.sol.size() + c.peinture.plaine.size()
	var l: Array = [ligne("%d choses ajoutées, %d déplacées, %d enlevées, %d points de sol modelés, %d points peints." % [c.ajoute.size(), c.bouge.size(), c.enleve.size(), c.relief.sol.size() + c.relief.plaine.size(), n])]
	if not c.enleve.is_empty():
		l.append(bouton("Faire revenir tout ce que j'ai enlevé", VERT, func() -> void:
			_ferme()
			editeur.rappelle_enleves()))
	var liste := VBoxContainer.new()
	liste.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for f in editeur.versions():
		liste.add_child(bouton(f.trim_prefix("monde ").trim_suffix(".json"), CREME, func() -> void:
			var v := Carte.ouvre(Editeur.ou().path_join("anciennes").path_join(f))
			_ferme()
			if v:
				for id: String in v.zones:  # Une zone jetée depuis revient avec.
					if not editeur.racine.zones.has(id):
						editeur.racine.zones[id] = v.zones[id]
				editeur.remplace(v if editeur.zone == "monde" else v.zones.get(editeur.zone, Carte.neuve(editeur.zone)))
				dis("Carte reprise. « Annuler » pour revenir à l'autre.")
			else:
				dis("Cette carte est illisible.", true)))
	if liste.get_child_count():
		l.append(ligne("Reprendre une ancienne carte"))
		var s := ScrollContainer.new()
		s.custom_minimum_size.y = 190
		s.add_child(liste)
		l.append(s)
	l.append(_rang([bouton("Ouvrir le dossier", ORANGE, _dossier, 170), bouton("Repartir du jeu d'origine", ROUGE.lightened(0.25), func() -> void:
		_ferme()
		var neuve := Carte.neuve(editeur.zone)
		neuve.nom = editeur.carte.nom
		neuve.theme = editeur.carte.theme
		editeur.remplace(neuve)
		dis("Monde d'origine. « Annuler » pour retrouver ta carte."), 215), bouton("Fermer", BLEU, _ferme, 110)]))
	_ouvre("MES CARTES", l)


func aide() -> void:
	var g := GridContainer.new()
	g.columns = 2
	g.add_theme_constant_override("h_separation", 24)
	for x: Array in [["Avancer", "ZQSD, flèches ou molette tenue"], ["Approcher", "Molette"], ["Tourner la vue", "Clic droit tenu"], ["Prendre plusieurs choses", "Tirer un cadre, ou Ctrl + clic"], ["Rivière", "Eau, Rivière, puis dessiner bouton appuyé"],
			["Déplacer bien aligné", "Maj pendant qu'on tire"], ["Tourner", "R, Maj + R dans l'autre sens"], ["Copier", "Ctrl + D"], ["Enlever", "Suppr"], ["Annuler, refaire", "Ctrl + Z, Ctrl + Y"],
			["Taille du pinceau", "Ctrl + molette"], ["Aller à ce qui est pris", "F"], ["Lâcher", "Clic droit ou Échap"], ["Essayer", "F5"]]:
		for k in 2:
			var t := ligne(x[k], 17, ENCRE if k == 0 else Color(ENCRE, 0.7))
			t.autowrap_mode = TextServer.AUTOWRAP_OFF
			g.add_child(t)
	_ouvre("AIDE", [g, ligne("Tout s'enregistre tout seul. Les barrages, les camps, le chantier, les étals et le mont Bobo appartiennent à l'histoire : ils ne bougent pas.", 15, Color(ENCRE, 0.65)), bouton("Fermer", BLEU, _ferme)])


# --- Petite carte ---------------------------------------------------------------------------

const PLAN_PAS := 5.0


func _refait_plan() -> void:
	var m := editeur.monde
	if m == null:
		return
	var PLAN := editeur.cadre_monde()
	var l := int(PLAN.size.x / PLAN_PAS)
	var h := int(PLAN.size.y / PLAN_PAS)
	var i := Image.create_empty(l, h, false, Image.FORMAT_RGB8)
	for y in h:
		for x in l:
			var p := PLAN.position + Vector2(x + 0.5, y + 0.5) * PLAN_PAS
			var c := Decoupe.KRAFT if m.carton else Color(0.45, 0.68, 0.86)
			if p.x > Plaine.X0 and editeur.a_plaine():
				if p.x < Plaine.X1 and p.y > Plaine.Z1 and p.y < Plaine.Z0:
					c = m.plaine.couleur(p.x, m.hauteur(p.x, p.y), p.y)
			elif p.x > Sol.X0 and p.x < -Sol.X0 and p.y < Sol.Z0 and p.y > Monde.FOND_Z - 4.0:
				var n: int = m.sol.peinture(p.x, p.y)
				c = Carte.PEINTURES[n].c if n >= 0 else (Color(0.62, 0.62, 0.7) if m.sol.sur_route(p.x, p.y) else m.sol._herbe(p.x, p.y))
			elif m.pourtour and Pourtour.la(p.x, p.y):
				c = m.pourtour.couleur(p.x, m.hauteur(p.x, p.y), p.y, m.pourtour.pente(p.x, p.y)) if Pourtour.hors_chemin(p.x, p.y, 1.0) else Village.SABLE
			if m.eau.surface(p.x, p.y) != Eau.SEC:
				c = Color(0.2, 0.55, 0.95)
			i.set_pixel(x, y, c)
	for r: Dictionary in Plaine.toutes_les_routes() if editeur.a_plaine() else []:
		for q: Vector2 in r.pts:
			var p := ((q - PLAN.position) / PLAN_PAS).floor()
			i.set_pixel(int(p.x), int(p.y), Plaine.GOUDRON if r.demi > 3.0 else Vallon.TERRE)
	for c in editeur.choses:
		if editeur.enlevee(c) or c.genre == "ennemi":
			continue
		var q := editeur.place(c)
		var p := (Vector2(q[0], q[1]) - PLAN.position) / PLAN_PAS
		if p.x < 1 or p.y < 1 or p.x >= l - 2 or p.y >= h - 2:
			continue
		if editeur.est_batiment(c):
			i.fill_rect(Rect2i(int(p.x - 0.5), int(p.y - 0.5), 2, 2), Color(0.86, 0.3, 0.26))
		elif c.quoi in ["sapin", "arbre"]:
			i.set_pixel(int(p.x), int(p.y), Color(0.2, 0.5, 0.28))
	_plan_image = ImageTexture.create_from_image(i)


func _dessine_plan() -> void:
	_plan.draw_style_box(cadre(CREME, 12, 4), Rect2(Vector2(-5, -5), _plan.size + Vector2(10, 12)))
	if _plan_image:
		_plan.draw_texture_rect(_plan_image, Rect2(Vector2.ZERO, _plan.size), false)
	if editeur.monde == null:
		return
	var PLAN := editeur.cadre_monde()
	var e := _plan.size / PLAN.size
	for c in editeur.choses:
		if c.genre == "decoupe":
			var q := editeur.place(c)
			var m: Vector2 = (Vector2(q[0], q[1]) - PLAN.position) * e
			var u: Vector2 = Vector2(cos(q[2]), -sin(q[2])) * c.ajout.l * 0.5 * e
			_plan.draw_line(m - u, m + u, Color(0.62, 0.4, 0.24), 3.0, true)
	var p := (editeur._vise - PLAN.position) * e
	var d := Vector2(0, -1).rotated(-editeur._lacet)
	var n := d.orthogonal()
	var t := clampf(editeur._recul * 0.16, 9.0, 40.0)
	_plan.draw_colored_polygon(PackedVector2Array([p, p + d * t + n * t * 0.6, p + d * t - n * t * 0.6]), Color(1, 1, 1, 0.45))
	_plan.draw_circle(p, 5.0, ENCRE)
	_plan.draw_circle(p, 3.2, JAUNE)


func _process(dt: float) -> void:
	if editeur.monde == null:
		return
	_plan_t -= dt
	if _plan_sale and _plan_t <= 0.0 and editeur._tire == "":
		_plan_sale = false
		_plan_t = 1.0
		_refait_plan()
	_plan.queue_redraw()
	_photographie()


# --- Vignettes --------------------------------------------------------------------------------

## Le vrai modèle, posé une seconde dans un studio à part. Un seul à la fois.
func _photographie() -> void:
	if DisplayServer.get_name() == "headless" or _labo_attend:
		return
	if _labo:
		_labo_t += 1
		if _labo_t < 3:
			return
		var x: Array = _a_photographier.pop_front()
		_vignettes["%s/%s" % [x[0], x[1]]] = ImageTexture.create_from_image(_labo.get_texture().get_image())
		if is_instance_valid(x[2]):
			x[2].texture = _vignettes["%s/%s" % [x[0], x[1]]]
			x[2].modulate.a = 0.0
			x[2].create_tween().tween_property(x[2], "modulate:a", 1.0, 0.2)
		_labo.queue_free()
		_labo = null
		return
	while not _a_photographier.is_empty() and (_vignettes.has("%s/%s" % [_a_photographier[0][0], _a_photographier[0][1]]) or not is_instance_valid(_a_photographier[0][2])):
		var x: Array = _a_photographier.pop_front()
		if is_instance_valid(x[2]):
			x[2].texture = _vignettes["%s/%s" % [x[0], x[1]]]
	if _a_photographier.is_empty():
		return
	_labo_t = 0
	_labo = SubViewport.new()
	_labo.own_world_3d = true
	_labo.transparent_bg = true
	_labo.msaa_3d = Viewport.MSAA_4X
	_labo.size = Vector2i(200, 166)
	_labo.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	add_child(_labo)
	var a := modele_neuf(_a_photographier[0][0], _a_photographier[0][1])
	var n := Editeur.fabrique(a, editeur.monde, _labo)
	n.process_mode = PROCESS_MODE_DISABLED
	var boite := _boite(n, n.global_transform.affine_inverse())
	var l := DirectionalLight3D.new()
	l.rotation = Vector3(-0.8, 0.5, 0)
	_labo.add_child(l)
	var env := Environment.new()
	env.background_mode = Environment.BG_CLEAR_COLOR
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color.BLACK
	var cam := Camera3D.new()
	cam.environment = env
	cam.fov = 28.0
	var d := Vector3(0.75, 0.6, 1.0).normalized() * boite.size.length() * 2.1
	cam.transform = Transform3D(Basis.looking_at(-d), boite.get_center() + d)
	_labo.add_child(cam)
	cam.make_current()


## Un ajout neuf, avec ses réglages de départ.
static func modele_neuf(genre: String, quoi: String) -> Dictionary:
	var a := {"id": 1, "genre": genre, "quoi": quoi, "x": 0.0, "z": 0.0, "rot": 0.0}
	if genre == "batiment":
		var m: Dictionary = Carte.MAISONS[quoi]
		for k: String in ["l", "p", "h", "mur", "toit", "pignon", "camp"]:
			a[k] = m[k]
	elif quoi in Carte.PANNEAUX:
		a.dessous = "Ton texte ici"
		a.dessus = "VILLAGE" if quoi in ["agglo", "direction"] else ""
	elif quoi in ["sapin", "arbre"]:
		a.e = 1.0
	elif genre == "eau":
		a.merge({"rx": 14.0, "rz": 10.0, "prof": 3.5, "monte": 0.0} if quoi == "lac" else {"l": 8.0, "h": 12.0, "monte": 0.0} if quoi == "cascade" else {"l": 12.0, "prof": 3.0, "monte": 0.0, "pts": [-16, -9, -6, -6, 0, 3, 8, 5, 18, 11]})
	elif genre == "decoupe":
		a.merge({"l": Decoupe.GENRES[quoi].l, "h": Decoupe.GENRES[quoi].h, "theme": "prairie"})
	elif genre == "portail":
		var ou := Mondes.toutes().filter(func(id: String) -> bool: return Mondes.visitable(id))
		a.vers = ou[-1] if ou.size() > 1 else ""
	return a


static func _boite(n: Node, t: Transform3D) -> AABB:
	var b := AABB()
	if n is VisualInstance3D and not n is Label3D and n.visible:
		b = (t * n.global_transform) * n.get_aabb()
	for c in n.get_children():
		var x := _boite(c, t)
		if x.size != Vector3.ZERO:
			b = x if b.size == Vector3.ZERO else b.merge(x)
	return b
