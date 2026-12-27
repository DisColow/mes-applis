class_name Habitant
extends Node3D
## Les gens du village, en figurines sur socle vert. Ils applaudissent, ils râlent, et rien ne les renverse.

const PORTEE := 18.0
const BONJOUR := ["Bonjour mon grand !", "Mets donc un pantalon.", "Tu as mangé, au moins ?", "Vas-y, casse, je regarde."]
const CASSE := ["Ma véranda !", "Il est assuré, lui ?", "Oh, la belle bleue !", "C'était porteur, ça.", "J'ai rien vu, continue !"]
const MARCHANDE := ["Approche, approche !", "J'ai des palmes à ta pointure.", "Des sous, mon grand ?"]
const TOUCHE := ["On ne tape pas les mamies !", "Même pas mal !", "J'ai connu pire en 58.", "Attention à mes poireaux !"]

var monde: Monde
var teintes := [Color("8a4fb5"), Color("19a3a3")]  ## La robe, puis le gilet.
var culbuto := Figurine.Culbuto.new()
var touches := 0
var marchande := false
var _modele := Node3D.new()
var _bulle := Label3D.new()
var _bulle_t := 0.0
var _pas := 0.0
var _joie := 0.0
var _vu := false
var _blocs := -1
var _guet := 0.0
var _voisins: Array[Batiment] = []


func _ready() -> void:
	add_child(_modele)
	var f := Formes.new()
	Figurine.ajoute(f, "mamie", teintes[0], teintes[1])
	var n := f.noeud()
	n.visibility_range_end = 110.0
	_modele.add_child(n)
	_bulle.font = load("res://polices/LilitaOne.ttf")
	_bulle.font_size = 52
	_bulle.outline_size = 16
	_bulle.outline_modulate = Color(0.1, 0.08, 0.16)
	_bulle.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	_bulle.pixel_size = 0.0105
	_bulle.position.y = 2.6
	_bulle.visible = false
	add_child(_bulle)
	for b in monde.batiments:
		if b.position.distance_to(position) < PORTEE + 6.0:
			_voisins.append(b)


func dit(t: String) -> void:
	if not _bulle.visible:
		if monde.bulles >= 3:
			return
		monde.bulles += 1
	_bulle.text = t
	_bulle.visible = true
	_bulle_t = 2.6


func _exit_tree() -> void:
	if _bulle.visible:
		monde.bulles -= 1


## Un coup la fait balancer, sans plus.
func bouscule() -> void:
	touches += 1
	culbuto.pousse(7.0)
	dit(TOUCHE.pick_random())


func _process(dt: float) -> void:
	var h := monde.heros
	position.y = monde.hauteur(position.x, position.z)
	if _bulle.visible:
		_bulle_t -= dt
		if _bulle_t <= 0.0:
			_bulle.visible = false
			monde.bulles -= 1
	var d := h.position - position
	d.y = 0.0
	if d.length() < PORTEE:
		_modele.rotation.y = lerp_angle(_modele.rotation.y, atan2(-d.x, -d.z), minf(1.0, dt * 5.0))
		if not _vu and monde.en_jeu and d.length() < 11.0:
			_vu = true
			_joie = 1.4
			dit((MARCHANDE if marchande else BONJOUR).pick_random())
	_guet -= dt
	if _guet <= 0.0:
		_guet = 0.4
		var n := 0
		for b in _voisins:
			n += b.restants
		if _blocs >= 0 and n < _blocs - 3:
			if _joie <= 0.0:
				dit(CASSE.pick_random())
			_joie = 1.6
		_blocs = n
	_joie = maxf(0.0, _joie - dt)
	_pas += dt * 11.0
	culbuto.avance(minf(dt, 0.03))
	Figurine.pose(_modele, _pas, minf(_joie * 2.0, 1.0), culbuto)
