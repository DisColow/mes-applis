class_name Jeu
extends Node
## Sons et vibrations.

static var _moi: Jeu
var _sons := {}
var _voix: Array[AudioStreamPlayer] = []
var _dernier := {}


func _ready() -> void:
	_moi = self
	for n: String in ["baffe", "vent", "casse", "boum", "saut", "clic", "envol", "ting"]:
		_sons[n] = load("res://sons/%s.wav" % n)
	for i in 10:
		var v := AudioStreamPlayer.new()
		add_child(v)
		_voix.append(v)


static func son(nom: String, volume := 0.0, hauteur := 1.0) -> void:
	var t := Time.get_ticks_msec()
	if _moi == null or t - int(_moi._dernier.get(nom, -1000)) < 45:
		return
	_moi._dernier[nom] = t
	for v in _moi._voix:
		if not v.playing:
			v.stream = _moi._sons[nom]
			v.volume_db = volume
			v.pitch_scale = hauteur * randf_range(0.92, 1.08)
			v.play()
			return


static func vibre(ms: int) -> void:
	Input.vibrate_handheld(ms)
