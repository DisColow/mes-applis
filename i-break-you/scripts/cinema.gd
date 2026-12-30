class_name Cinema
extends Control
## Une petite cinématique : bandes noires, plans de caméra, sous-titres et carton de titre. Le bouton « Passer »
## la finit d'un coup. Une recette (voir films_mission.gd) enchaîne les plans avec await ; si on passe, elle se
## déroule jusqu'au bout sans attendre : elle doit donc toujours laisser le jeu dans son état final.
## Avec lis(), le plan attend qu'on touche l'écran ; plan() avance tout seul.

signal finie

const BANDE := 0.13  ## Hauteur d'une bande, en part de l'écran.
const VOIX := {"odile": "voix_odile", "ibrek": "voix_ibrek", "norma": "voix_plinthe", "ombre": "voix_plinthe", "josette": "voix_josette", "garde": "voix_plinthe"}
const NOMS := {"odile": "ODILE", "ibrek": "IBREK", "norma": "HAUT-PARLEUR", "ombre": "???", "josette": "MAMIE JOSETTE", "garde": "UN AUTOMATE DE GARDE"}
const TEINTES := {"odile": Color(1.0, 0.72, 0.3), "ibrek": Color(0.5, 0.78, 1.0), "norma": Color(0.8, 0.82, 0.88), "ombre": Color(0.86, 0.3, 0.34), "josette": Color(1.0, 0.65, 0.82), "garde": Color(0.8, 0.82, 0.88)}

static var allure := 1.0  ## Pendant qu'on lit, les armées marchent sur place : tout doit être encore là ensuite.

var interface: Interface
var monde: Monde
var camera := Camera3D.new()
var passe := false  ## Tout s'enchaîne sans attendre.
var _bandes := 0.0
var _finit := false
var _tremble := 0.0
var _flash := 0.0
var _texte := Label.new()
var _qui := Label.new()
var _voix := ""
var _hauteur := 1.0
var _lettres := 0.0
var _blip := 0.0
var _tait := 0.0
var _debit := 46.0  ## Lettres par seconde.
var _tient := false  ## Le texte et le carton restent tant qu'on n'a pas touché l'écran.
var _invite := -1.0  ## Depuis quand on peut toucher pour la suite, ou -1.
var _suite := false
var _lus := 0
var _derive := 0.0  ## La caméra respire un peu pendant qu'on lit.
var _temps := 0.0
var _noir := 0.0
var _noircit := 0.0
var _aide := Label.new()
var _passer: Button
var souvenir := 0.0  ## Vers 1 : l'image prend les bords crème et dorés de ce qu'on raconte.
var _souvient := 0.0
var _halo: GradientTexture2D
var _grand := ""  ## Le carton de titre.
var _petit := ""
var _carton := -1.0  ## Son âge, ou -1.
var _carton_duree := 0.0


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	theme = interface._hud.theme
	interface._texte(_qui, 30, Color.WHITE, true)
	interface._texte(_texte, 32, Interface.CREME)
	for l: Label in [_qui, _texte]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.visible = false
		add_child(l)
	interface._texte(_aide, 24, Interface.CREME)
	_aide.text = "Touche l'écran pour la suite"
	_aide.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	_aide.modulate.a = 0.0
	add_child(_aide)
	allure = 1.0
	_passer = interface._petit("Passer", Color(0.8, 0.77, 0.72), 130.0, arrete)
	add_child(_passer)
	camera.near = 0.1
	camera.far = 420.0
	camera.fov = 55.0
	monde.add_child(camera)
	camera.global_transform = monde.camera.global_transform
	camera.make_current()


func joue(recette: Callable) -> void:
	await recette.call(self)
	_termine()


## Le bouton « Passer ».
func arrete() -> void:
	passe = true


func _termine() -> void:
	_finit = true
	allure = 1.0
	_noircit = 0.0
	_invite = -1.0
	mouse_filter = MOUSE_FILTER_IGNORE
	_passer.visible = false
	_texte.visible = false
	_qui.visible = false
	if monde.camera.is_inside_tree():
		monde.camera.make_current()
	camera.queue_free()
	finie.emit()
	create_tween().tween_property(self, "_bandes", 0.0, 0.3).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN).finished.connect(queue_free)


# --- Ce qu'une recette peut demander --------------------------------------------

## Un plan : `ou` donne [position, point regardé] selon l'avancement, de 0 à 1.
func plan(duree: float, ou: Callable, fov := 55.0, fov_fin := 0.0) -> void:
	var t := 0.0
	while true:
		var u := minf(t / duree, 1.0)
		var p: Array = ou.call(u)
		if p[0].distance_squared_to(p[1]) > 0.01:
			camera.look_at_from_position(p[0], p[1])
		camera.fov = lerpf(fov, fov_fin if fov_fin > 0.0 else fov, u)
		if passe or t >= duree:
			return
		await get_tree().process_frame
		t += get_process_delta_time()


## Un plan qui se lit : la caméra bouge pendant `duree`, puis attend qu'on touche l'écran. Rien ne passe avant
## `pret` secondes, le temps de voir ce qui s'y joue.
func lis(duree: float, ou: Callable, fov := 55.0, fov_fin := 0.0, pret := 0.5) -> void:
	_tient = true
	_suite = false
	var t := 0.0
	while not passe and not _suite:
		var u := minf(t / duree, 1.0)
		var p: Array = ou.call(u)
		if p[0].distance_squared_to(p[1]) > 0.01:
			camera.look_at_from_position(p[0], p[1])
		camera.fov = lerpf(fov, fov_fin if fov_fin > 0.0 else fov, u)
		if t >= pret and _invite < 0.0 and _tout_ecrit():
			_invite = 0.0
		if t >= duree:
			allure = move_toward(allure, 0.0, get_process_delta_time() * 0.8)
		await get_tree().process_frame
		t += get_process_delta_time()
	_tient = false
	_invite = -1.0
	_texte.visible = false
	_qui.visible = false
	allure = 1.0
	if _carton >= 0.0:
		_carton = maxf(_carton, _carton_duree + 0.01)


func _tout_ecrit() -> bool:
	return not _texte.visible or _lettres >= _texte.text.length()


## Un appui : d'abord toute la phrase, ensuite la suite.
func avance() -> void:
	if _finit or passe:
		return
	if not _tout_ecrit():
		_lettres = _texte.text.length()
		_texte.visible_characters = -1
	elif _invite >= 0.0 and not _suite:
		_suite = true
		_lus += 1
		Jeu.son("clic", -8.0, 1.2)


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		avance()
		accept_event()


func _unhandled_key_input(e: InputEvent) -> void:
	if _finit or not e.is_pressed() or e.is_echo():
		return
	if e.keycode == KEY_ESCAPE:
		arrete()
	elif e.keycode in [KEY_SPACE, KEY_ENTER, KEY_J]:
		avance()
	get_viewport().set_input_as_handled()


## L'image se ferme à l'encre ; elle se rouvre toute seule sur le plan suivant.
func noir(duree := 0.28) -> void:
	_noircit = 1.0 / duree
	await attends(duree)
	_noircit = -1.0 / 0.4


## D'une place à une autre, départ et arrivée en douceur.
static func glisse(p0: Vector3, v0: Vector3, p1: Vector3, v1: Vector3) -> Callable:
	return func(u: float) -> Array:
		var k := smoothstep(0.0, 1.0, u)
		return [p0.lerp(p1, k), v0.lerp(v1, k)]


func attends(duree: float) -> void:
	var t := 0.0
	while t < duree and not passe:
		await get_tree().process_frame
		t += get_process_delta_time()


## Un sous-titre. Sans personne : c'est le narrateur.
func dis(qui: String, t: String, duree := 3.2) -> void:
	if passe:
		return
	_voix = VOIX.get(qui, "")
	_debit = 24.0 if qui == "ombre" else 46.0  # Celui-là n'est jamais pressé.
	_hauteur = {"norma": 0.72, "ombre": 0.45, "garde": 1.35}.get(qui, 1.0)
	_qui.text = NOMS.get(qui, "")
	_qui.add_theme_color_override("font_color", TEINTES.get(qui, Color.WHITE))
	_texte.text = t
	_texte.visible_characters = 0
	_texte.visible = true
	_qui.visible = _qui.text != ""
	_lettres = 0.0
	_tait = duree


## Le nom d'un personnage, claqué en grand sous son portrait.
func titre(grand: String, petit: String, duree := 3.0) -> void:
	if passe:
		return
	_grand = grand
	_petit = petit
	_carton = 0.0
	_carton_duree = duree


func secoue(force: float) -> void:
	_tremble = maxf(_tremble, force)


func eclair(force := 1.0) -> void:
	_flash = force


## Rapproche la caméra de ce qu'elle regarde s'il y a un mur entre les deux.
func degage(de: Vector3, vers: Vector3) -> Vector3:
	var q := PhysicsRayQueryParameters3D.create(de, vers, 1 | 2)
	var r := monde.get_world_3d().direct_space_state.intersect_ray(q)
	return vers if r.is_empty() else (r.position as Vector3).lerp(de, 0.12)


# --- Dessin ---------------------------------------------------------------------

func _process(dt: float) -> void:
	if not _finit:
		_bandes = move_toward(_bandes, 1.0, dt * 3.5)
	_tremble = maxf(0.0, _tremble - dt * 1.6)
	if is_instance_valid(camera):
		camera.h_offset = randf_range(-1, 1) * _tremble * _tremble * 0.6
		camera.v_offset = randf_range(-1, 1) * _tremble * _tremble * 0.6
	_temps += dt
	_souvient = move_toward(_souvient, 0.0 if _finit else souvenir, dt * 1.6)
	_derive = move_toward(_derive, 1.0 if _tient and _invite >= 0.0 else 0.0, dt * 0.6)
	if is_instance_valid(camera):
		camera.h_offset += sin(_temps * 0.7) * 0.05 * _derive
		camera.v_offset += sin(_temps * 0.5) * 0.03 * _derive
	_noir = clampf(_noir + _noircit * dt, 0.0, 1.0)
	if _invite >= 0.0:
		_invite += dt
	_aide.size = Vector2(300, 0)
	_aide.position = Vector2(size.x - 330, size.y - size.y * BANDE - 42)
	_aide.modulate.a = move_toward(_aide.modulate.a, 1.0 if _invite > 0.6 and _lus < 2 else 0.0, dt * 4.0)
	_flash = maxf(0.0, _flash - dt * 3.2)
	if _carton >= 0.0:
		_carton = minf(_carton + dt, _carton_duree) if _tient and _carton <= _carton_duree else _carton + dt
		if _carton > _carton_duree + 0.3:
			_carton = -1.0
	var bas := size.y * (1.0 - BANDE)
	_passer.position = Vector2(size.x - 158, 24)
	if _texte.visible:
		var n := _texte.text.length()
		if _lettres < n:
			_lettres = minf(_lettres + dt * _debit, n)
			_texte.visible_characters = int(_lettres)
			_blip -= dt
			if _blip <= 0.0 and _voix != "":
				_blip = 0.09
				Jeu.son(_voix, -9.0, _hauteur)
		_texte.size = Vector2(size.x, 0)
		_texte.position = Vector2(0, bas + size.y * BANDE * 0.5 - 18)
		_qui.size = Vector2(size.x, 0)
		_qui.position = Vector2(0, bas - 46)
		_tait -= dt
		if _tait <= 0.0 and not _tient:
			_texte.visible = false
			_qui.visible = false
	queue_redraw()


func _draw() -> void:
	var h := size.y * BANDE * ease(_bandes, 0.4)
	if _noir > 0.0:
		draw_rect(Rect2(Vector2.ZERO, size), Color(Interface.ENCRE, smoothstep(0.0, 1.0, _noir)))
	if _souvient > 0.0:
		_dessine_souvenir()
	draw_rect(Rect2(0, 0, size.x, h), Interface.ENCRE)
	draw_rect(Rect2(0, size.y - h, size.x, h), Interface.ENCRE)
	if _flash > 0.0:
		draw_rect(Rect2(Vector2.ZERO, size), Color(1, 0.97, 0.88, _flash * 0.85))
	if _carton >= 0.0:
		_dessine_carton()
	if _invite >= 0.0:  # La même flèche que dans les dialogues.
		var p := Vector2(size.x - 58, size.y - h * 0.5 + 4.0 * sin(_temps * 6.0))
		var g := 1.0 + 0.8 * maxf(0.0, 1.0 - _invite * 5.0)
		draw_colored_polygon(PackedVector2Array([p + Vector2(-15, -9) * g, p + Vector2(15, -9) * g, p + Vector2(0, 12) * g]), Interface.ROUGE)


## Un peu de doré partout, et des bords qui se perdent dans la crème.
func _dessine_souvenir() -> void:
	draw_rect(Rect2(Vector2.ZERO, size), Color(1.0, 0.72, 0.36, 0.09 * _souvient))
	if _halo == null:
		var g := Gradient.new()
		g.offsets = PackedFloat32Array([0.0, 0.62, 1.0])
		g.colors = PackedColorArray([Color(1, 0.93, 0.76, 0), Color(1, 0.93, 0.76, 0), Color(1, 0.93, 0.76, 0.85)])
		_halo = GradientTexture2D.new()
		_halo.gradient = g
		_halo.fill = GradientTexture2D.FILL_RADIAL
		_halo.fill_from = Vector2(0.5, 0.5)
		_halo.fill_to = Vector2(1.0, 1.0)
		_halo.width = 128
		_halo.height = 128
	draw_texture_rect(_halo, Rect2(Vector2.ZERO, size), false, Color(1, 1, 1, _souvient))


static func _bande(x: float, y: float, l: float, h: float, biais: float) -> PackedVector2Array:
	return PackedVector2Array([Vector2(x + biais, y), Vector2(x + l + biais, y), Vector2(x + l - biais, y + h), Vector2(x - biais, y + h)])


## Une bande d'encre barrée de rouge traverse l'écran, le nom tombe dessus lettre par lettre, puis le sous-titre.
func _dessine_carton() -> void:
	var t := _carton
	var sort := clampf((t - _carton_duree) / 0.3, 0.0, 1.0)
	var part := sort * sort * size.x * 1.3
	var entre := 1.0 - pow(1.0 - clampf(t / 0.22, 0.0, 1.0), 3.0)
	var police := interface._titre_police
	var taille := int(size.y * 0.2)
	var large := police.get_string_size(_grand, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	if large > size.x * 0.7:
		taille = int(taille * size.x * 0.7 / large)
		large = size.x * 0.7
	var y := size.y * 0.635
	var h := size.y * 0.175
	draw_set_transform(Vector2(0, 0), -0.035)
	draw_colored_polygon(_bande(-size.x * 1.25 * (1.0 - entre) - 60 + part, y + 20, size.x * 0.86, h, 26), Interface.ROUGE)
	draw_colored_polygon(_bande(-size.x * 1.4 * (1.0 - entre) - 60 + part, y + 6, size.x * 0.84, h, 26), Interface.ENCRE)
	draw_colored_polygon(_bande(-size.x * 1.5 * (1.0 - entre) - 60 + part, y - 4, size.x * 0.8, 6, 2), Interface.JAUNE)
	var x := size.x * 0.06 + part
	for k in _grand.length():
		var u := clampf((t - 0.16 - k * 0.028) / 0.13, 0.0, 1.0)
		var c := _grand[k]
		var l := police.get_string_size(c, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
		if u > 0.0:
			var gros := lerpf(2.4, 1.0, u * u)
			var pied := Vector2(x + l * 0.5, y + h * 0.9)
			draw_set_transform_matrix(Transform2D(-0.035, Vector2.ZERO) * Transform2D(0.0, Vector2.ONE * gros, 0.0, pied))
			var p := Vector2(-l * 0.5, 0)
			draw_string_outline(police, p + Vector2(5, 6), c, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, 26, Color(Interface.ROUGE, u))
			draw_string_outline(police, p, c, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, 24, Color(Interface.ENCRE, u))
			draw_string(police, p, c, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, Color(Interface.JAUNE, u))
		x += l
	var v := clampf((t - 0.45) / 0.25, 0.0, 1.0)
	if v > 0.0:
		v = 1.0 - pow(1.0 - v, 3.0)
		var tp := int(size.y * 0.043)
		var lp := interface._police.get_string_size(_petit, HORIZONTAL_ALIGNMENT_LEFT, -1, tp).x + 60
		var px := lerpf(size.x * 1.1, size.x * 0.1, v) + part
		draw_set_transform(Vector2.ZERO, -0.035)
		draw_colored_polygon(_bande(px + 5, y + h + 11, lp, tp * 1.75, 9), Interface.ENCRE)
		draw_colored_polygon(_bande(px, y + h + 4, lp, tp * 1.75, 9), Interface.JAUNE)
		draw_string(interface._police, Vector2(px + 30, y + h + 4 + tp * 1.25), _petit, HORIZONTAL_ALIGNMENT_LEFT, -1, tp, Interface.ENCRE)
	draw_set_transform(Vector2.ZERO, 0.0)
