class_name GardeRobe
extends RefCounted
## L'écran d'équipement : ses armes, ses casques, ses chaussures. Toucher un objet le lui fait essayer et montre
## ce que ça change, en chiffres ; rien n'est vraiment enfilé avant le bouton jaune.
## Une nouvelle famille d'objets tient en une ligne de FAMILLES et un cas dans porte(), a_lui() et _enfile().

enum F { ARMES, CASQUES, CHAUSSURES }
## haut et pres : où la caméra se pose, pour regarder ce dont on parle.
const FAMILLES := [
	{"nom": "Armes", "un": "ARME", "coul": Color(1.0, 0.68, 0.4), "haut": 1.35, "pres": 1.0},
	{"nom": "Casques", "un": "CASQUE", "coul": Color(0.45, 0.75, 0.9), "haut": 1.75, "pres": 0.62},
	{"nom": "Chaussures", "un": "CHAUSSURES", "coul": Color(0.6, 0.85, 0.5), "haut": 0.75, "pres": 0.68},
]
## Dans l'ordre d'affichage : nom, unité, chiffres après la virgule. Le temps de charge est le seul où moins vaut mieux.
const MESURES := {
	"degats": ["Dégâts", "", 0], "cadence": ["Coups par seconde", "", 1], "portee": ["Portée", " m", 1],
	"largeur": ["Largeur", " m", 1], "couleur": ["Fadamantium", "", -1], "encaisse": ["Encaisse", "x", 1],
	"charge": ["Coup chargé", " s", 1], "pouvoirs": ["Recharge pouvoirs", "x", 1], "saut": ["Hauteur de saut", " m", 1],
	"allure": ["Course", " km/h", 0], "chute": ["Écrasement", " m", 1],
}
const D_ARME := ["degats", "cadence", "portee", "largeur"]
const VERT := Color(0.13, 0.56, 0.24)
const RIEN := Color(0.92, 0.88, 0.8)
const TETE_EN_HAUT := Vector3(PI + 0.25, 0, 0.5)

var ui: Interface
var famille := F.ARMES
var choix := 0
var _cartes: Array[Button] = []
var _lignes: Array[Dictionary] = []
var _nom: Label
var _effet: Label
var _tableau: Control
var _agir: Button
var _vu := 0.0  ## Le tableau des changements se déroule.


func _init(i: Interface) -> void:
	ui = i


func _h() -> Heros:
	return ui.monde.heros


# --- Ce qu'il a, ce qu'il porte --------------------------------------------------

## Les objets d'une famille : numéros d'armes (Puissance.Arme) ou d'objets (Carrure.Objets).
static func objets(f: int) -> Array:
	if f == F.ARMES:
		return range(Carrure.ARMES.size())
	return range(Carrure.OBJETS.size()).filter(func(o: int) -> bool: return Carrure.est_casque(o) == (f == F.CASQUES))


func porte(f: int) -> int:
	return [_h()._arme_actuelle, _h().carrure.tete, _h().carrure.pieds][f]


func a_lui(f: int, o: int) -> bool:
	if f == F.ARMES:
		return ui.monde.niveau >= Puissance.deblocage(o) or (o == Puissance.Arme.ROULEAU and _h().rouleau_coups > 0)
	return o in _h().carrure.trouves


func _est_neuf(f: int, o: int) -> bool:
	return f != F.ARMES and o in _h().carrure.neufs


func neufs(f: int) -> bool:
	return objets(f).any(func(o: int) -> bool: return _est_neuf(f, o))


static func nom(f: int, o: int) -> String:
	if o < 0:
		return "Tête nue" if f == F.CASQUES else "Pieds nus"
	return Carrure.ARMES[o].court if f == F.ARMES else Carrure.OBJETS[o].court


## La tenue qu'il aurait avec cet objet : [arme, casque, chaussures].
func _tenue(f: int, o: int) -> Array:
	var t := [porte(0), porte(1), porte(2)]
	t[f] = o
	return t


## Ce que l'objet change par rapport à ce qu'il porte. S'il le porte déjà : par rapport à rien, ou ses chiffres si c'est une arme.
func change(f: int, o: int) -> Array[Dictionary]:
	var mis := porte(f) == o
	var avant := _h().bilan.callv(_tenue(f, -1) if mis and f != F.ARMES else _tenue(f, porte(f))) as Dictionary
	var apres := _h().bilan.callv(_tenue(f, o)) as Dictionary
	var l: Array[Dictionary] = []
	for m: String in MESURES:
		var a := _dit(m, avant[m])
		var b := _dit(m, apres[m])
		if a != b:
			l.append({"nom": MESURES[m][0], "avant": a, "apres": b, "mieux": (apres[m] > avant[m]) != (m == "charge")})
		elif mis and f == F.ARMES and m in D_ARME:
			l.append({"nom": MESURES[m][0], "avant": "", "apres": b, "mieux": true})
	return l


static func _dit(m: String, v: float) -> String:
	var u: Array = MESURES[m]
	if u[2] < 0:
		return "le casse" if v > 0.5 else "intact"
	var t := (str(roundi(v)) if u[2] == 0 else "%.*f" % [u[2], v]).replace(".", ",")
	return "x" + t if u[1] == "x" else t + String(u[1])


func _enfile() -> void:
	var h := _h()
	if not a_lui(famille, choix):
		return
	if famille == F.ARMES:
		if porte(F.ARMES) == choix:
			return
		h.equipe(choix as Puissance.Arme)
		Jeu.son("vent", -2.0)
	else:
		h.carrure.porte(choix)
		h.habille()
		Jeu.son("pret" if porte(famille) == choix else "clic", -2.0, 1.1)
	Jeu.vibre(25)
	_montre_choix(porte(famille) == choix)
	_bat(_cartes[objets(famille).find(choix)], 1.12)


# --- L'écran -------------------------------------------------------------------

func ouvre() -> void:
	montre(famille)


## neuf : la fenêtre arrive en sautant ; sinon on change juste de famille.
func montre(f: int, neuf := true) -> void:
	famille = f
	var liste := objets(f)
	choix = porte(f)
	for o: int in liste:  # On ouvre sur la nouveauté, sinon sur ce qu'il porte, sinon sur ce qu'il pourrait porter.
		if _est_neuf(f, o) or (choix < 0 and a_lui(f, o)):
			choix = o
			break
	if choix < 0:
		choix = liste[0]
	var onglets := HBoxContainer.new()
	onglets.add_theme_constant_override("separation", 9)
	for k in FAMILLES.size():
		var b := ui._petit(FAMILLES[k].nom, RIEN, 208, func() -> void:
			if k != famille:
				montre(k, false))
		ui._coche(b, k == f, FAMILLES[k].coul)
		b.add_theme_font_size_override("font_size", 24)
		_pastille(b, func() -> bool: return neufs(k))
		onglets.add_child(b)
	var grille := GridContainer.new()
	grille.columns = 3
	grille.add_theme_constant_override("h_separation", 9)
	grille.add_theme_constant_override("v_separation", 8)
	_cartes.clear()
	var grand := liste.size() <= 3
	for o: int in liste:
		var c := _carte(f, o, Vector2(208, 240 if grand else 116))
		_cartes.append(c)
		grille.add_child(c)
	var textes := VBoxContainer.new()
	textes.add_theme_constant_override("separation", 0)
	_nom = ui._ligne("", 27)
	_effet = ui._ligne("", 19)
	_effet.custom_minimum_size = Vector2(642, 26)
	textes.add_child(_nom)
	textes.add_child(_effet)
	_tableau = Control.new()
	_tableau.custom_minimum_size = Vector2(642, 74)
	_tableau.draw.connect(_dessine_tableau)
	var pied := HBoxContainer.new()
	pied.add_theme_constant_override("separation", 14)
	pied.add_child(ui._bouton("Retour", Color(0.45, 0.75, 0.9), _retour, 190))
	_agir = ui._bouton("", Interface.JAUNE, _enfile, 438)
	_agir.add_theme_stylebox_override("disabled", ui._cadre(Color(0.8, 0.77, 0.72)))
	_agir.add_theme_color_override("font_disabled_color", Color(Interface.ENCRE, 0.6))
	pied.add_child(_agir)
	ui._ouvre_popup("ÉQUIPEMENT", [onglets, grille, textes, _tableau, pied], Interface.CREME, 0.42, 0.0, neuf)
	pose_sur(ui._popup)
	ui.cadre_heros(FAMILLES[f].haut, FAMILLES[f].pres)
	for k in _cartes.size():
		var c := _cartes[k]
		c.pivot_offset = c.custom_minimum_size / 2
		c.scale = Vector2.ZERO
		c.create_tween().tween_property(c, "scale", Vector2.ONE, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(0.04 * k + (0.12 if neuf else 0.0))
	_montre_choix()


func _choisit(o: int) -> void:
	if o == choix:  # Toucher deux fois : il l'enfile, sans passer par le bouton.
		if porte(famille) != o:
			_enfile()
		return
	choix = o
	_montre_choix()


## essaie : il met l'objet pour voir. Non quand il vient justement de l'enlever.
func _montre_choix(essaie := true) -> void:
	var o := choix
	var h := _h()
	var ok := a_lui(famille, o)
	var mis := porte(famille) == o
	h.carrure.neufs.erase(o if famille != F.ARMES else -1)
	var t := _tenue(famille, o if ok and essaie else porte(famille))
	h.essaie(t[0], t[1], t[2])
	_lignes = change(famille, o)
	_vu = 0.0
	if famille == F.ARMES:
		_nom.text = Puissance.NOMS_ARMES[o] if ok else "Une arme à débloquer"
		_effet.text = Carrure.ARMES[o].effet if ok else "Elle arrive au niveau %d. Ce qu'elle ferait dans ses mains :" % Puissance.deblocage(o)
		if not Puissance.deblocage(o) <= ui.monde.niveau and h.rouleau_coups > 0 and ok:
			_effet.text += ". Encore %d coup%s" % [h.rouleau_coups, "s" if h.rouleau_coups > 1 else ""]
		_agir.text = "Déjà en main" if mis else ("Prendre en main" if ok else "Niveau %d" % Puissance.deblocage(o))
		_agir.disabled = mis or not ok
	else:
		var r := h.carrure.rang(o)
		_nom.text = Carrure.OBJETS[o].court + (", rang %d" % r if r > 1 else "")
		_effet.text = Carrure.effet_objet(o, r) if ok else "Il faut : %s. Ou %d pièces chez une mamie." % [Carrure.OBJETS[o].d_ou, ui.monde.voisinage.prix(Carrure.OBJETS[o].prix)]
		_agir.text = "Enlever" if mis else ("Enfiler" if ok else "Pas encore trouvé")
		_agir.disabled = not ok
	for c in _cartes:
		c.queue_redraw()
		var lui: int = c.get_meta("objet")
		ui._coche(c, lui == o, Interface.JAUNE, Color(0.74, 0.9, 0.66) if porte(famille) == lui else RIEN)
	_bat(_nom, 1.08)


func _retour() -> void:
	repose()
	ui.cadre_heros()
	ui._popup_fiche()


## Fin de l'essayage : il remet ce qu'il porte vraiment.
func repose() -> void:
	_h().habille()


## Une carte : l'objet qui tourne, son nom, son rang, une coche s'il est porté, un cadenas s'il ne l'a pas.
func _carte(f: int, o: int, taille: Vector2) -> Button:
	var c := ui._petit("", RIEN, taille.x, func() -> void: _choisit(o))
	c.custom_minimum_size = taille
	c.set_meta("objet", o)
	var ok := a_lui(f, o)
	var cote := taille.y - 45.0 if taille.y < 200.0 else 168.0
	var v := _vitrine(f, o, int(cote))
	v.position = Vector2((taille.x - cote) / 2, 4)
	v.size = Vector2.ONE * cote
	if not ok:  # Une ombre : on devine sans tout voir.
		v.modulate = Color(0.12, 0.1, 0.2, 0.75) if f == F.ARMES else Color(0.5, 0.48, 0.6, 0.8)
	c.add_child(v)
	var dit := "Niveau %d" % Puissance.deblocage(o) if f == F.ARMES and not ok else nom(f, o)
	var r := _h().carrure.rang(o) if f != F.ARMES else 0
	c.draw.connect(func() -> void:
		var bas := taille.y - 21.0 - (24.0 if f != F.ARMES else 0.0)
		c.draw_string(ui._police, Vector2(0, bas), dit, HORIZONTAL_ALIGNMENT_CENTER, taille.x, 22, Color(Interface.ENCRE, 1.0 if ok else 0.6)))
	var dessus := _calque(c)
	dessus.draw.connect(func() -> void:
		if f != F.ARMES:
			for i in Carrure.RANGS:
				var p := Vector2(taille.x / 2 + (i - 1) * 21, taille.y - 26)
				dessus.draw_circle(p, 8, Interface.ENCRE, true, -1, true)
				dessus.draw_circle(p, 5, Interface.JAUNE if i < r else Color(0.8, 0.77, 0.72), true, -1, true)
		var q := Vector2(taille.x - 24, 23)
		if porte(f) == o:
			dessus.draw_circle(q, 15, Interface.ENCRE, true, -1, true)
			dessus.draw_circle(q, 11.5, Color(0.35, 0.78, 0.36), true, -1, true)
			dessus.draw_polyline(PackedVector2Array([q + Vector2(-6, 0), q + Vector2(-1.5, 5), q + Vector2(6, -5)]), Interface.CREME, 4, true)
		elif not ok:
			dessus.draw_arc(q + Vector2(0, -3), 6, PI, TAU, 16, Interface.ENCRE, 4, true)
			dessus.draw_style_box(ui._boite_ronde(Interface.ENCRE, 4), Rect2(q + Vector2(-10, -3), Vector2(20, 15))))
	_pastille(c, func() -> bool: return _est_neuf(f, o))
	c.draw.connect(dessus.queue_redraw)
	return c


func _vitrine(f: int, o: int, cote: int) -> Vitrine:
	if f == F.ARMES:
		if o == Puissance.Arme.POINGS:
			var main: MeshInstance3D = _h().automate._cotes[1].main.get_child(0)
			return Vitrine.new(main.mesh, cote, false, null, Transform3D(), Basis.from_euler(Vector3(PI, 0, 0)))
		return Vitrine.new(Heros.maillage_arme(o as Puissance.Arme), cote, false, null, Transform3D(), Basis.from_euler(TETE_EN_HAUT))
	if Carrure.est_casque(o):
		return Vitrine.new(Carrure.maillage_objet(o), cote)
	var c: Dictionary = _h().automate._cotes[0]
	var place: Transform3D = c.pied.get_child(0).global_transform.affine_inverse() * c.orteils.get_child(0).global_transform
	return Vitrine.new(Carrure.maillage_objet(o, "pied"), cote, false, Carrure.maillage_objet(o, "bout"), place)


func _calque(b: Control) -> Control:
	var d := Control.new()
	d.mouse_filter = Control.MOUSE_FILTER_IGNORE
	b.add_child(d)
	return d


## Un point rouge qui bat, tant que la condition est vraie.
func _pastille(b: Control, si: Callable) -> void:
	var d := _calque(b)
	d.draw.connect(func() -> void:
		if si.call():
			var p := Vector2(b.size.x - 12, 10)
			var r := 8.0 + 1.5 * sin(Time.get_ticks_msec() * 0.008)
			d.draw_circle(p, r + 4, Interface.ENCRE, true, -1, true)
			d.draw_circle(p, r, Interface.ROUGE, true, -1, true))
	d.add_to_group("pastilles")


func _bat(c: Control, k: float) -> void:
	c.pivot_offset = c.size / 2
	c.create_tween().tween_property(c, "scale", Vector2.ONE, 0.35).from(Vector2.ONE * k).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## Avant, une flèche, après : vert s'il y gagne, rouge s'il y perd. Deux colonnes.
func _dessine_tableau() -> void:
	var t := _tableau
	if _lignes.is_empty():
		t.draw_string(ui._police, Vector2(0, 42), "Ça ne change rien. Mais quel style.", HORIZONTAL_ALIGNMENT_CENTER, t.size.x, 21, Color(Interface.ENCRE, 0.7))
		return
	var seul := _lignes.size() == 1
	var haut := 25.0 if _lignes.size() > 4 else 35.0
	var y0 := (74.0 - haut * ceilf(_lignes.size() / 2.0)) / 2.0
	for k in _lignes.size():
		var l := _lignes[k]
		var a := clampf(_vu * 5.0 - k * 0.6, 0.0, 1.0)
		if a <= 0.0:
			continue
		var large := 420.0 if seul else 314.0
		var x := (t.size.x - large) / 2 if seul else (k % 2) * 328.0
		var y := y0 + (k / 2) * haut
		var r := Rect2(x, y, large, haut - 4)
		var coul: Color = Interface.ENCRE if l.avant == "" else (VERT if l.mieux else Color(0.8, 0.16, 0.14))
		t.draw_style_box(ui._boite_ronde(Color(coul, 0.13), 9), r)
		var base := y + (haut - 4) / 2 + 7
		t.draw_string(ui._police, Vector2(x + 11, base), l.nom, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(Interface.ENCRE, a))
		var la := ui._police.get_string_size(l.apres, HORIZONTAL_ALIGNMENT_LEFT, -1, 21).x
		var fin := x + large - 11
		t.draw_string(ui._police, Vector2(fin - la, base), l.apres, HORIZONTAL_ALIGNMENT_LEFT, -1, 21, Color(coul, a))
		if l.avant == "":
			continue
		var f := Vector2(fin - la - 17 - 8.0 * (1.0 - ease(a, 0.3)), base - 7)
		t.draw_colored_polygon(PackedVector2Array([f + Vector2(-6, -6), f + Vector2(5, 0), f + Vector2(-6, 6)]), Color(coul, a))
		var lb := ui._police.get_string_size(l.avant, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x
		t.draw_string(ui._police, Vector2(fin - la - 31 - lb, base), l.avant, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color(Interface.ENCRE, 0.6 * a))


# --- Dans la fiche et dans le jeu -------------------------------------------------

## Les trois emplacements de la fiche : ce qu'il porte, et la porte de la garde-robe.
func resume() -> HBoxContainer:
	var l := HBoxContainer.new()
	l.add_theme_constant_override("separation", 9)
	var taille := Vector2(208, 146)
	for f in FAMILLES.size():
		var o := porte(f)
		var b := ui._petit("", Color(FAMILLES[f].coul).lerp(Interface.CREME, 0.5), taille.x, func() -> void: montre(f))
		b.custom_minimum_size = taille
		if o >= 0:
			var v := _vitrine(f, o, 84)
			v.position = Vector2((taille.x - 84) / 2, 26)
			v.size = Vector2.ONE * 84
			b.add_child(v)
		b.draw.connect(func() -> void:
			b.draw_string(ui._police, Vector2(0, 26), FAMILLES[f].un, HORIZONTAL_ALIGNMENT_CENTER, taille.x, 17, Color(Interface.ENCRE, 0.6))
			b.draw_string(ui._police, Vector2(0, taille.y - 21), nom(f, o), HORIZONTAL_ALIGNMENT_CENTER, taille.x, 22, Interface.ENCRE))
		_pastille(b, func() -> bool: return neufs(f))
		l.add_child(b)
	return l


## Le doigt posé sur le décor, à gauche, fait tourner le héros.
func pose_sur(fond: Control) -> void:
	fond.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseMotion and e.button_mask & MOUSE_BUTTON_MASK_LEFT:
			_h()._modele.rotation.y += e.relative.x * 0.012)


## Le jeu est en pause, mais lui respire, bouge et prend son arme sur l'épaule.
func anime(dt: float) -> void:
	if not is_instance_valid(ui._lampe) or ui._lampe.is_queued_for_deletion() or ui.monde == null:
		return
	var h := _h()
	var v := h.velocity
	h.velocity = Vector3.ZERO
	h.automate.pose(dt)
	h.velocity = v
	for p in ui.get_tree().get_nodes_in_group("pastilles"):
		p.queue_redraw()
	if is_instance_valid(_tableau) and _vu < 1.0:
		_vu = minf(1.0, _vu + dt * 2.2)
		_tableau.queue_redraw()


func _boite() -> Rect2:
	var l := ui._police.get_string_size(Puissance.NOMS_ARMES[porte(F.ARMES)], HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
	return Rect2(108, 82, l + 34, 30)


## Sous la vie, le nom de l'arme : le toucher ouvre l'équipement.
func dessine() -> void:
	if porte(F.ARMES) < 0:
		return
	var t: String = Puissance.NOMS_ARMES[porte(F.ARMES)]
	var hud := ui._hud
	var r := _boite()
	hud.draw_style_box(ui._boite_ronde(Color(Interface.ENCRE, 0.55), 12), r)
	hud.draw_string(ui._police, Vector2(115, 103), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Interface.CREME)
	var f := Vector2(r.end.x - 14, r.get_center().y)
	hud.draw_colored_polygon(PackedVector2Array([f + Vector2(-5, -6), f + Vector2(5, 0), f + Vector2(-5, 6)]), Interface.JAUNE)
	if neufs(F.CASQUES) or neufs(F.CHAUSSURES):
		ui._disque(Vector2(r.end.x, r.position.y + 2), 7.0 + 1.5 * sin(Time.get_ticks_msec() * 0.008), Interface.ROUGE)


func touche(p: Vector2) -> bool:
	if porte(F.ARMES) < 0 or not _boite().grow(7).has_point(p):
		return false
	Jeu.son("clic")
	for f in [F.CASQUES, F.CHAUSSURES]:
		if neufs(f):
			famille = f
	ui.fiche(ouvre)
	return true
