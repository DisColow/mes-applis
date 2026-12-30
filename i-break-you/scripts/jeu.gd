extends Node
## Réglages, sons et petites choses partagées par tout le jeu.

const FICHIER := "user://reglages.cfg"
## Nombre de débris physiques simultanés selon le réglage. Choisi d'après le banc d'essai sur un
## Poco F7 : 60 i/s de moyenne jusqu'à 600, premières baisses à 800, chute à partir de 1500.
const DEBRIS := [140, 400, 600]
## Sons que la sourdine de Chutt laisse passer.
const PAS_SOURDS := ["cloche", "chant", "clic", "voix_ibrek", "voix_odile", "voix_philomene", "voix_diva"]

var reglages := {"son": true, "musique": true, "vibrations": true, "ombres": true, "trait_": true, "herbe": true, "debris": 1, "fps": false, "figurines": true, "carton": true,
	"moments": 0}  ## moments : les moments imagés des dialogues, 0 en film, 1 en dessin.
var meilleur_temps := 0.0
var records := {}  ## Meilleur temps de chaque défi.
var factures := {}  ## La plus grosse facture de chaque mission.
var cles := {}  ## Objets qui ouvrent des passages (voir Passages.CLES), gardés d'une partie à l'autre.
var scenes_vues := {}  ## Dialogues déjà joués : ils ne se relancent plus tout seuls.
var _sons := {}
var _voix: Array[AudioStreamPlayer] = []
var sourdine := 0.0  ## De 0 à 1 : à Chutt, tout est assourdi.
var _dernier := {}
var _musique: AudioStreamPlayer


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	var f := ConfigFile.new()
	if f.load(FICHIER) == OK:
		for k: String in reglages:
			reglages[k] = f.get_value("reglages", k, reglages[k])
		meilleur_temps = f.get_value("scores", "temps", 0.0)
		factures = f.get_value("scores", "factures", {})
		cles = f.get_value("scores", "cles", {})
		scenes_vues = f.get_value("scores", "scenes", {})
		records = f.get_value("scores", "defis", {})
	for n: String in ["baffe", "vent", "casse", "boum", "ting", "tir", "roquette", "saut", "clic", "miaou", "niveau", "envol",
			"rot", "toupie", "pret", "sol", "foule",
			"tarzan", "aspire", "arrache", "alarme", "voix_ibrek", "voix_odile", "voix_plinthe", "voix_josette", "cloche", "chant", "voix_philomene", "voix_diva", "tic", "boing", "plouf", "rugit", "croc"]:
		_sons[n] = load("res://sons/%s.wav" % n)
	for i in 14:
		var v := AudioStreamPlayer.new()
		add_child(v)
		_voix.append(v)
	_musique = AudioStreamPlayer.new()
	var m: AudioStreamOggVorbis = load("res://sons/musique.ogg")
	m.loop = true
	_musique.stream = m
	_musique.volume_db = -15
	add_child(_musique)
	applique_musique()


func enregistre() -> void:
	var f := ConfigFile.new()
	for k: String in reglages:
		f.set_value("reglages", k, reglages[k])
	f.set_value("scores", "temps", meilleur_temps)
	f.set_value("scores", "defis", records)
	f.set_value("scores", "factures", factures)
	f.set_value("scores", "cles", cles)
	f.set_value("scores", "scenes", scenes_vues)
	f.save(FICHIER)


func applique_musique() -> void:
	if reglages.musique and not _musique.playing:
		_musique.play()
	elif not reglages.musique:
		_musique.stop()


## Joue un son, avec une hauteur un peu variable. Le même son ne se répète pas à moins de 45 ms.
func son(nom: String, volume := 0.0, hauteur := 1.0) -> void:
	if not reglages.son:
		return
	var t := Time.get_ticks_msec()
	if t - int(_dernier.get(nom, -1000)) < 45:
		return
	_dernier[nom] = t
	for v in _voix:
		if not v.playing:
			v.stream = _sons[nom]
			var bas := 0.0 if nom in PAS_SOURDS else sourdine
			v.volume_db = volume - 13.0 * bas
			v.pitch_scale = hauteur * randf_range(0.92, 1.08) * (1.0 - 0.25 * bas)
			v.play()
			return


## La poursuite presse un peu le tempo. À 1, tout redevient normal.
func presse_musique(v: float) -> void:
	_musique.pitch_scale = v


func regle_sourdine(s: float) -> void:
	sourdine = s
	_musique.volume_db = -15.0 - 22.0 * s


func vibre(ms: int) -> void:
	if reglages.vibrations:
		Input.vibrate_handheld(ms)
