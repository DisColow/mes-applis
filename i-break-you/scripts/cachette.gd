class_name Cachette
extends Node3D
## La meilleure cachette du monde : un carton. Dessous, il marche à petits pas et aucun automate de NORMA ne fait le rapprochement.
## On ne l'enfile pas sous le nez d'un automate, et marcher juste à côté de lui finit par l'intriguer.
## Taper, sauter, rouler ou sortir la planche l'envoie valser.

const LENT := 0.36  ## Allure sous le carton.
const FLAIR := 5.0  ## À cette distance, un carton qui marche se remarque.
const DOUTE := 0.9  ## Au bout de ce temps.

var h: Heros
var actif := false
var _doute := 0.0
var _t := 0.0
var _pas := 0.0
var _repos := 0.0
var _boite := Node3D.new()
var _pieds: Array[MeshInstance3D] = []


func _ready() -> void:
	top_level = true
	visible = false
	add_child(_boite)
	_boite.add_child(_modele().noeud())
	for s: float in [-1.0, 1.0]:
		var p := Formes.new().boite(Vector3(0.36, 0.2, 0.56), Vector3(0, 0.1, -0.06), Color(0.97, 0.75, 0.55)).noeud()
		p.position.x = 0.34 * s
		add_child(p)
		_pieds.append(p)
	for z: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = "FRAGILE" if z < 0.0 else "PAS IBREK"
		l.font = load("res://polices/Bangers.ttf")
		l.font_size = 88
		l.outline_size = 0
		l.modulate = Color(0.8, 0.2, 0.18)
		l.pixel_size = 0.0052
		l.position = Vector3(0, 0.72, 0.812 * z)
		l.rotation = Vector3(0, PI if z < 0.0 else 0.0, 0.06 * z)
		_boite.add_child(l)


func _modele() -> Formes:
	var c := Color(0.82, 0.6, 0.36)
	var f := Formes.new().boite(Vector3(1.8, 1.55, 1.6), Vector3(0, 0.95, 0), c)
	f.boite(Vector3(0.24, 0.03, 1.64), Vector3(0, 1.74, 0), Color(0.93, 0.8, 0.55))  # Le scotch.
	f.boite(Vector3(0.24, 0.34, 0.03), Vector3(0, 1.58, -0.815), Color(0.93, 0.8, 0.55))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.05, 0.42, 1.5), Vector3(1.03 * s, 1.68, 0), c.darkened(0.12), Vector3(0, 0, 0.9 * s))  # Les rabats, mal fermés.
		f.boite(Vector3(0.34, 0.17, 0.03), Vector3(0.38 * s, 1.24, -0.81), Color(0.09, 0.06, 0.12))  # De quoi voir.
		f.boite(Vector3(0.09, 0.09, 0.03), Vector3(0.38 * s + 0.05, 1.23, -0.825), Color.WHITE)
	return f


## Peut-il l'enfiler ici ?
func possible() -> bool:
	return not actif and h.monde.recherche.possible() and _repos <= 0.0 and not h.fige and h.sieste <= 0.0 and h.is_on_floor() and not h.planche.active and not h.nage.actif \
		and not h.envol.vole and not h.fardeau.occupe() and h.porte == null and h._pouvoir < 0 and h._roule < 0.0 and h._arrachage <= 0.0


func bascule() -> void:
	if actif:
		sort()
	elif possible():
		var e := h.monde.recherche.temoin()
		if e:
			h.monde.destruction.texte(h.position + Vector3.UP * 3.2, "ON TE VOIT !", Color(1.0, 0.45, 0.35), 1.1)
			e.dit("Je vous vois. Avec un carton.", true)
			Jeu.vibre(30)
			return
		_enfile()


func _enfile() -> void:
	actif = true
	_doute = 0.0
	h.turbo = false
	h.charge = 0.0
	h._frappe = -1.0
	visible = true
	_suit()
	Jeu.son("vent", -4.0, 0.8)
	Jeu.vibre(25)
	var tw := create_tween()
	tw.tween_property(_boite, "position:y", 0.0, 0.2).from(3.4).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		if actif:
			h._modele.visible = false
			h.monde.destruction.poussiere(h.position + Vector3.UP * 0.2, 0.9, Color(0.85, 0.78, 0.62)))
	tw.tween_property(_boite, "scale", Vector3.ONE, 0.35).from(Vector3(1.18, 0.78, 1.18)).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


func sort() -> void:
	if not actif:
		return
	actif = false
	_repos = 0.5
	h._modele.visible = true
	for p in _pieds:
		p.visible = false
	Jeu.son("vent", -2.0, 1.4)
	var tw := create_tween().set_parallel()
	tw.tween_property(_boite, "position:y", 4.2, 0.28).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_property(_boite, "rotation:x", 2.4, 0.28)
	tw.tween_property(_boite, "scale", Vector3.ONE * 0.05, 0.28).set_ease(Tween.EASE_IN)
	tw.chain().tween_callback(func() -> void:
		if not actif:
			visible = false)


func _suit() -> void:
	global_position = h.vue()
	rotation.y = h._cap
	scale = Vector3.ONE * Puissance.echelle(h.monde.niveau)


## À chaque pas de physique. Tout autre geste que marcher le fait sortir.
func avance(dt: float) -> void:
	_repos = maxf(0.0, _repos - dt)
	if not actif:
		return
	h.turbo = false
	if h.bouton_frappe or h.veut_sauter or h.fige or h.sieste > 0.0 or h.planche.active or h.nage.actif or h.envol.vole or h._pouvoir >= 0 or h._roule >= 0.0 or h.fardeau.occupe():
		sort()
		return
	var marche := Vector2(h.velocity.x, h.velocity.z).length() > 0.6
	var e := h.monde.recherche.temoin(FLAIR) if marche and Engine.get_physics_frames() % 4 == 0 else null
	if e:
		_doute += dt * 4.0
		if _doute > DOUTE:
			sort()
			e.dit("Le carton a des pieds !", true)
			e._alerte = true
			e.distrait = 0.0
		elif _doute > DOUTE * 0.4:
			e.dit("Ce carton était là ?", true)
	elif not marche:
		_doute = maxf(0.0, _doute - dt)


func _process(dt: float) -> void:
	if not visible:
		return
	_suit()
	_t += dt
	var v := clampf(Vector2(h.velocity.x, h.velocity.z).length() / 2.5, 0.0, 1.0) if actif else 0.0
	_pas += dt * 13.0 * v
	if not actif:
		return
	_boite.rotation = Vector3(0, 0, 0.07 * sin(_pas) * v)
	if v > 0.1:
		_boite.position.y = 0.16 * v + 0.06 * absf(sin(_pas))
	elif h._modele.visible == false:
		_boite.position.y = move_toward(_boite.position.y, 0.0, dt)
	for k in 2:
		_pieds[k].visible = v > 0.1
		_pieds[k].position.z = 0.3 * sin(_pas + k * PI) * v
		_pieds[k].position.y = 0.14 * maxf(0.0, cos(_pas + k * PI)) * v
