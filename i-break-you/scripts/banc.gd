class_name Banc
extends CanvasLayer
## Banc d'essai : fait pleuvoir de plus en plus de débris dans la ville et mesure la fluidité.
##
## Ce sont les vrais débris du jeu (mêmes corps physiques, même affichage) dans le vrai décor.
## Chaque débris est relancé dès qu'il disparaît : leur nombre reste constant pendant la mesure.
## Première série avec les ombres, deuxième sans.

signal termine(series: Array, rapport: String)
signal interrompu

const PALIERS := [0, 60, 140, 260, 400, 600, 800, 1100, 1500, 2000]
const CENTRE := Vector3(0, 0, -201)  ## Le carrefour de la ville.
const RAYON := 8.0
const PLACES_PAR_IMAGE := 60
const TEINTES := [Color(0.72, 0.73, 0.76), Color(0.8, 0.45, 0.35), Color(0.88, 0.62, 0.42), Color(0.45, 0.47, 0.52)]

var monde: Monde
var interface: Interface
var paliers: Array = PALIERS
var chauffe := 3.0  ## Secondes laissées à la scène pour se stabiliser avant de mesurer.
var mesure := 6.0
var plancher := 20.0  ## Sous cette moyenne d'images par seconde, la série s'arrête.
var series: Array = [[], []]  ## Une liste de résultats avec les ombres, une sans.

var _serie := 0
var _palier := 0
var _temps := 0.0
var _a_placer := 0
var _avant := 0
var _images := PackedFloat32Array()  ## Durée de chaque image mesurée, en millisecondes.
var _physique := 0.0
var _image := 0.0
var _poussiere := 0.0
var _rafraichit := 0.0
var _cumul := 0.0
var _nb := 0
var _fini := false
var _ips := Label.new()
var _nombre := Label.new()
var _etape := Label.new()
var _jauge := ProgressBar.new()


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	monde.camera.set_process(false)
	monde.camera.h_offset = 0.0
	monde.camera.v_offset = 0.0
	monde.camera.position = Vector3(0, 9.5, -173)
	monde.camera.look_at(CENTRE + Vector3(0, 3.5, 0))
	monde.heros.position = Vector3(-2.5, 0.1, -184)
	monde.heros.tourne_vers(Vector3.FORWARD)
	monde.destruction.renouvelle = _relance
	_habille()
	_avant = Time.get_ticks_usec()
	_commence_palier()


func _habille() -> void:
	var cadre := PanelContainer.new()
	cadre.add_theme_stylebox_override("panel", interface._cadre(Color(Interface.ENCRE, 0.72)))
	cadre.position = Vector2(28, 24)
	cadre.custom_minimum_size.x = 400
	add_child(cadre)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 4)
	cadre.add_child(v)
	interface._texte(_ips, 66, Interface.JAUNE, true)
	interface._texte(_nombre, 34, Interface.CREME)
	interface._texte(_etape, 21, Interface.CREME)
	_jauge.custom_minimum_size.y = 16
	_jauge.show_percentage = false
	_jauge.max_value = 1.0
	_jauge.step = 0.001
	_jauge.add_theme_stylebox_override("background", interface._boite_ronde(Interface.ENCRE, 8))
	_jauge.add_theme_stylebox_override("fill", interface._boite_ronde(Interface.JAUNE, 8))
	for c: Control in [_ips, _nombre, _etape, _jauge]:
		v.add_child(c)
	_ips.text = "… i/s"
	var b := interface._bouton("Arrêter", Interface.ROUGE, interromps, 190)
	b.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	b.grow_horizontal = Control.GROW_DIRECTION_BEGIN
	b.offset_right = -28
	b.offset_top = 24
	add_child(b)


func _commence_palier() -> void:
	var n: int = paliers[_palier]
	var d := monde.destruction
	if _palier == 0:
		monde.regle_ombres(_serie == 0)
		d.dimensionne(0)
	_a_placer = d.nombre()
	d.dimensionne(n)
	_temps = 0.0
	_physique = 0.0
	_image = 0.0
	_images.clear()
	_nombre.text = "%d débris" % n
	_nombre.pivot_offset = Vector2(0, 20)
	_nombre.scale = Vector2.ONE * 1.3
	_nombre.create_tween().tween_property(_nombre, "scale", Vector2.ONE, 0.4).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_etape.text = "Série %d sur 2, %s" % [_serie + 1, "avec ombres" if _serie == 0 else "sans ombres"]


## Remet un débris au-dessus du carrefour, avec la même durée de vie que dans une partie.
func _relance(i: int, age := -1.0) -> void:
	var a := randf() * TAU
	var r := RAYON * sqrt(randf())
	monde.destruction.lance(i, CENTRE + Vector3(cos(a) * r, randf_range(3, 16), sin(a) * r),
		TEINTES[i % TEINTES.size()], Vector3.ZERO, age)


func _process(_dt: float) -> void:
	if _fini:
		return
	var t := Time.get_ticks_usec()
	var ms := (t - _avant) / 1000.0
	_avant = t
	var n: int = paliers[_palier]
	for k in mini(PLACES_PAR_IMAGE, n - _a_placer):
		_relance(_a_placer, randf() * 6.5)  # Âges étalés : ils ne disparaissent pas tous ensemble.
		_a_placer += 1
	_temps += ms / 1000.0
	_affiche(ms)
	_poussiere -= ms / 1000.0
	if n > 0 and _poussiere <= 0.0:
		_poussiere = 1.0
		monde.destruction.poussiere(CENTRE + Vector3(randf_range(-6, 6), 0.6, randf_range(-6, 6)), 4.0, Color(0.88, 0.82, 0.72))
	if _temps < chauffe or _a_placer < n:
		return
	_images.append(ms)
	_physique += Performance.get_monitor(Performance.TIME_PHYSICS_PROCESS) * 1000.0
	_image += Performance.get_monitor(Performance.TIME_PROCESS) * 1000.0
	if _temps >= chauffe + mesure and _images.size() >= 20:
		_termine_palier()


func _affiche(ms: float) -> void:
	_cumul += ms
	_nb += 1
	_rafraichit += ms
	if _rafraichit > 400.0:
		_ips.text = "%.0f i/s" % (1000.0 * _nb / _cumul)
		_rafraichit = 0.0
		_cumul = 0.0
		_nb = 0
	_jauge.value = clampf(_temps / (chauffe + mesure), 0.0, 1.0)


static func resume(n: int, images: PackedFloat32Array) -> Dictionary:
	var total := 0.0
	for x in images:
		total += x
	var tri := images.duplicate()
	tri.sort()
	# Creux : la cadence que 95 % des images atteignent ou dépassent.
	var lente := tri[mini(tri.size() - 1, int(tri.size() * 0.95))]
	return {"debris": n, "ips": 1000.0 * images.size() / total, "creux": 1000.0 / lente}


func _termine_palier() -> void:
	var r := resume(paliers[_palier], _images)
	r.physique = _physique / _images.size()
	r.image = _image / _images.size()
	series[_serie].append(r)
	print("banc : ", r)
	_palier += 1
	if _palier >= paliers.size() or r.ips < plancher:
		_palier = 0
		_serie += 1
		if _serie >= series.size():
			_fini = true
			termine.emit(series, rapport())
			return
	_commence_palier()


func interromps() -> void:
	if _fini:
		return
	_fini = true
	interrompu.emit()


## Texte à copier : les chiffres et ce qu'il faut savoir du téléphone pour les comprendre.
func rapport() -> String:
	var taille := DisplayServer.window_get_size()
	var hz := DisplayServer.screen_get_refresh_rate()
	var l := PackedStringArray([
		"I break you %s, banc d'essai des débris" % ProjectSettings.get_setting("application/config/version"),
		"%s, %s %s, %s" % [OS.get_model_name(), OS.get_name(), OS.get_version(), RenderingServer.get_video_adapter_name()],
		"Écran %d x %d, %s" % [taille.x, taille.y, "%.0f Hz" % hz if hz > 0.0 else "fréquence inconnue"],
	])
	for s in series.size():
		l.append("")
		l.append("Avec ombres :" if s == 0 else "Sans ombres :")
		for r: Dictionary in series[s]:
			l.append("%d débris : %.0f i/s, creux %.0f (physique %.1f ms, image %.1f ms)" % [r.debris, r.ips, r.creux, r.physique, r.image])
	return "\n".join(l)
