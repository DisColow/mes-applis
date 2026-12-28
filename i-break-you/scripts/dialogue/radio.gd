class_name Radio
extends Control
## L'oreillette : un petit portrait et une phrase, en bas de l'écran, sans arrêter le jeu. Les phrases font la queue.

const HAUT := 102.0
const LARGE := [452.0, 640.0]  ## Entre le manche et SPRINT : tout juste la place sur un écran 16/9.
const VISAGE := 84.0

var interface: Interface
var _file: Array = []
var _cadre := Control.new()
var _portrait: Portrait
var _texte := Label.new()
var _qui := ""
var _reste := 0.0
var _lettres := 0.0
var _blip := 0.0
var _vu := 0.0  ## De 0 (rangée) à 1.


func _ready() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE
	size = Vector2(LARGE[0], HAUT)
	visible = false
	_cadre.clip_contents = true
	_cadre.mouse_filter = MOUSE_FILTER_IGNORE
	_cadre.position = Vector2(8, (HAUT - VISAGE) / 2 - 3)
	_cadre.size = Vector2.ONE * VISAGE
	add_child(_cadre)
	interface._texte(_texte, 20, Interface.ENCRE)
	_texte.add_theme_constant_override("outline_size", 0)
	_texte.position = Vector2(106, 7)
	_texte.add_theme_constant_override("line_spacing", 0)
	_texte.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_texte.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	add_child(_texte)


func dit(qui: String, mine: String, t: String) -> void:
	_file.append([qui, mine, t])


func vide() -> void:
	_file.clear()
	_reste = 0.0


func _suivante() -> void:
	var r: Array = _file.pop_front()
	if _qui != r[0] or _portrait == null:
		if _portrait:
			_portrait.queue_free()
		_portrait = SceneDialogue.portrait(r[0])
		_portrait.scale = Vector2.ONE * 0.24
		_portrait.position = Vector2(VISAGE * 0.5, VISAGE * 0.5)
		_cadre.add_child(_portrait)
	_qui = r[0]
	_portrait.prends(r[1])
	_texte.text = r[2]
	_texte.visible_characters = 0
	_lettres = 0.0
	_reste = 2.2 + r[2].length() * 0.055
	Jeu.son("clic", -8.0, 1.6)
	queue_redraw()


func _process(dt: float) -> void:
	_reste -= dt
	if _reste <= 0.0 and _vu <= 0.0 and not _file.is_empty():
		_suivante()
	_vu = move_toward(_vu, 1.0 if _reste > 0.0 else 0.0, dt * 5.0)
	visible = _vu > 0.0
	if not visible:
		return
	var ecran := get_parent_control().size
	var large := clampf(ecran.x - 828.0, LARGE[0], LARGE[1])
	if large != size.x or _texte.size.x != large - 122.0:
		size = Vector2(large, HAUT)
		_texte.size = Vector2(large - 122.0, HAUT - 20.0)
		queue_redraw()
	position = Vector2(256, lerpf(ecran.y + 20, ecran.y - HAUT - 8, ease(_vu, 0.3)))
	var n := _texte.text.length()
	if _lettres < n:
		_lettres += dt * 45.0
		_texte.visible_characters = int(_lettres)
		_blip -= dt
		if _blip <= 0.0:
			_blip = 0.1
			Jeu.son("voix_" + _qui, -12.0)
	_portrait.parle = _lettres < n


func _draw() -> void:
	if _qui == "":
		return
	var r := Rect2(Vector2.ZERO, size)
	draw_style_box(interface._boite_ronde(Interface.ENCRE, 24), r)
	draw_style_box(interface._boite_ronde(Interface.CREME, 19), Rect2(5, 5, size.x - 10, HAUT - 16))
	draw_style_box(interface._boite_ronde(SceneDialogue.COULEURS[_qui], 16), Rect2(8, 8, VISAGE + 4, HAUT - 22))
