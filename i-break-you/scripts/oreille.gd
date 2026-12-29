class_name Oreille
extends Node3D
## Le Dormeur : l'oreille géante de NORMA, plantée sur sa butte. Elle se tourne vers le bruit. Pendant le combat,
## elle réclame le silence à coups d'ondes de choc ; assez de vacarme la rend sourde, et là elle souffre trois fois plus.

signal tombee

const COUPS := 26.0  ## Coups ordinaires pour l'abattre quand elle entend bien.
const SOURDE := 7.0
const RAYON := 4.2
const PREPARE := 1.35  ## Temps pour s'écarter d'un « CHUT ! ».

var village: Node3D
var vie := 1.0
var active := false
var sourde := 0.0
var a_terre := false
var _pivot := Node3D.new()
var _t := 0.0
var _cap := 0.0
var _choc := 0.0
var _attaque := 3.0
var _vise := Vector3.ZERO
var _tremble := 0.0


func _ready() -> void:
	var fer := Color(0.46, 0.48, 0.58)
	var f := Formes.new()
	f.cylindre(2.9, 2.4, 0.9, Vector3(0, 0.45, 0), Color(0.6, 0.63, 0.74), Vector3.ZERO, 12)
	f.cylindre(0.75, 0.6, 5.0, Vector3(0, 3.2, 0), fer, Vector3.ZERO, 10)
	for k in 4:  # Des haubans, et un câble vers chaque cornet du village.
		var a := k * PI / 2 + PI / 4
		f.cylindre(0.13, 0.13, 4.4, Vector3(cos(a) * 1.35, 2.3, sin(a) * 1.35), fer.darkened(0.25), Vector3(sin(a) * -0.55, 0, cos(a) * 0.55), 6)
	add_child(f.noeud())
	_pivot.position.y = 5.2
	add_child(_pivot)
	var peau := Color(0.93, 0.72, 0.7)
	var creux := Color(0.68, 0.42, 0.52)
	var o := Formes.new().lisse()
	o.boule(Vector3(3.3, 4.4, 0.9), Vector3(0.2, 4.6, 0.2), peau.darkened(0.1), 22, 14)
	o.boule(Vector3(2.45, 3.4, 0.75), Vector3(0.0, 4.6, -0.42), creux, 20, 12)
	for k in 30:  # L'ourlet, en virgule : du haut de la joue jusqu'au lobe.
		var u := k / 29.0
		var a := lerpf(2.75, -1.95, u)
		var g := lerpf(0.62, 1.0, sin(u * PI)) * 0.8
		o.boule(Vector3(g, g, g * 0.95), Vector3(cos(a) * 3.0 + 0.2, 4.7 + sin(a) * 4.0, -0.5), peau, 10, 7)
	o.boule(Vector3(1.15, 1.35, 0.8), Vector3(-0.7, 0.9, -0.35), peau, 14, 9)
	for k in 16:  # Le pli intérieur.
		var u := k / 15.0
		var a := lerpf(2.2, -1.3, u)
		o.boule(Vector3.ONE * lerpf(0.42, 0.6, u), Vector3(cos(a) * 1.6 + 0.25, 4.7 + sin(a) * 2.3, -0.85), peau.lightened(0.04), 9, 6)
	o.boule(Vector3(0.62, 0.85, 0.5), Vector3(-1.75, 3.9, -0.95), peau, 10, 7)
	o.boule(Vector3(0.95, 1.15, 0.35), Vector3(-0.65, 3.8, -1.02), Color(0.16, 0.08, 0.2), 14, 9)  # Le trou, tout noir.
	_pivot.add_child(o.noeud())
	var b := Formes.new()  # L'étiquette de NORMA, en boucle d'oreille.
	b.cylindre(0.05, 0.05, 0.7, Vector3(-0.7, -0.35, -0.9), fer, Vector3.ZERO, 6)
	b.boite(Vector3(1.7, 0.75, 0.12), Vector3(-0.7, -1.0, -0.9), Color(1.0, 0.96, 0.87))
	_pivot.add_child(b.noeud())
	var l := Label3D.new()
	l.text = "NORMA"
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 72
	l.outline_size = 0
	l.modulate = Color(0.2, 0.2, 0.3)
	l.pixel_size = 0.0058
	l.position = Vector3(-0.7, -1.0, -0.98)
	l.rotation.y = PI
	_pivot.add_child(l)
	_cap = PI  # Tournée vers le village, au sud.
	_pivot.rotation.y = _cap


func trou() -> Vector3:
	return _pivot.global_transform * Vector3(-0.65, 3.8, -1.2)


func hauteur() -> float:
	return 14.5


## Un sursaut : elle a entendu quelque chose.
func sursaute(d_ou: Vector3) -> void:
	_choc = 1.0
	var d := d_ou - global_position
	_cap = atan2(-d.x, -d.z)


func assourdit() -> void:
	sourde = SOURDE
	_attaque = 2.0
	_choc = 1.0


## Un coup du héros. `part` : fraction d'un coup ordinaire.
func encaisse(centre: Vector3, rayon: float, part: float) -> int:
	if a_terre:
		return 0
	var d := Vector2(centre.x - global_position.x, centre.z - global_position.z).length()
	if d > rayon + 2.6 or centre.y > global_position.y + 15.0:
		return 0
	_choc = 1.0
	if not active:
		return 1
	vie -= part * (3.0 if sourde > 0.0 else 1.0) / COUPS
	if vie <= 0.0:
		_tombe()
	return 1


func _tombe() -> void:
	a_terre = true
	active = false
	Jeu.son("sol", 3.0, 0.8)
	var v: Vector3 = village.heros.position - global_position
	var cote := -1.0 if v.x > 0.0 else 1.0  # Du côté où il n'est pas.
	var tw := create_tween()
	tw.tween_property(_pivot, "rotation:z", 0.25 * cote, 0.5).set_trans(Tween.TRANS_BACK)
	tw.tween_property(self, "rotation:z", -PI * 0.47 * cote, 1.1).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func() -> void:
		var ou := global_position + Vector3(cote * 9.0, 0.5, 0)
		for k in 5:
			village.destruction.poussiere(ou + Vector3(randf_range(-5, 5), 0, randf_range(-3, 3)), 5.0, Color(0.95, 0.85, 0.85))
		for k in 26:
			village.destruction.debris(ou + Vector3(randf_range(-5, 5), randf_range(0, 4), randf_range(-3, 3)), Color(0.93, 0.72, 0.7), Vector3(randf_range(-9, 9), 9, randf_range(-9, 9)))
		village.secousse(ou, 1.1)
		Jeu.son("boum", 5.0, 0.5)
		Jeu.vibre(500)
		village.destruction.texte(ou + Vector3.UP * 5.0, "AÏE, MON OREILLE !", Color(1, 0.6, 0.6), 3.0)
		village.casse.compte("oreille", Casse.Camp.NORMA, 1, ou))
	tw.tween_property(self, "scale", Vector3(1.0, 1.0, 1.0) * 0.96, 0.12)
	tw.tween_property(self, "scale", Vector3.ONE, 0.4).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	tw.tween_interval(0.8)
	tw.tween_callback(func() -> void: tombee.emit())


func _physics_process(dt: float) -> void:
	if not active or village.heros.fige:
		return
	if sourde > 0.0:
		sourde -= dt
		return
	var h: Heros = village.heros
	if h.position.distance_to(global_position) > 46.0:
		return
	_attaque -= dt
	if _attaque > PREPARE:
		_vise = h.position
		return
	village.zones.disque("chut", Vector3(_vise.x, village.sol_sous(_vise), _vise.z), RAYON, Zones.DANGER, 1.0 - _attaque / PREPARE, 0.01)
	if _attaque <= 0.0:
		_attaque = randf_range(3.2, 4.4)
		_choc = 1.0
		village.destruction.texte(_vise + Vector3.UP * 2.5, "CHUT !", Color(1, 0.45, 0.4), 1.8)
		village.destruction.poussiere(_vise + Vector3.UP * 0.5, 3.0, Color(1, 0.9, 0.9))
		village.secousse(_vise, 0.35)
		Jeu.son("vent", 4.0, 0.45)
		var d := h.position - _vise
		d.y = 0.0
		if d.length() < RAYON and h.position.y < village.sol_sous(_vise) + 3.5:
			h.blesse(11.0)
			h.projette((d.normalized() if d.length() > 0.2 else Vector3.BACK) * 11.0 + Vector3.UP * 6.0)


func _process(dt: float) -> void:
	_t += dt
	if a_terre:
		return
	if active and sourde <= 0.0:
		var d: Vector3 = village.heros.position - global_position
		_cap = atan2(-d.x, -d.z)
	_pivot.rotation.y = lerp_angle(_pivot.rotation.y, _cap, minf(1.0, dt * (5.0 if _choc > 0.2 else 1.4)))
	_choc = move_toward(_choc, 0.0, dt * 1.7)
	var mou := clampf(sourde, 0.0, 1.0)
	_pivot.rotation.z = lerpf(_pivot.rotation.z, 0.5 * mou + 0.1 * sin(_t * 32.0) * _choc + 0.03 * sin(_t * 1.3), minf(1.0, dt * 9.0))
	_pivot.rotation.x = 0.22 * mou * sin(_t * 4.0) - 0.12 * _choc
	var souffle := 1.0 + 0.025 * sin(_t * 1.7)
	_pivot.scale = Vector3(1.0 + 0.14 * _choc, souffle - 0.1 * _choc, 1.0)


func deja_a_terre() -> void:
	a_terre = true
	active = false
	rotation.z = -PI * 0.47
