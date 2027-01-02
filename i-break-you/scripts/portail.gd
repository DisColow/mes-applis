class_name Portail
extends Node3D
## Une arche qui mène à une autre zone. Passer dessous lance un chargement, puis on ressort par le portail d'en face.

const LARGE := 2.3  ## Demi-largeur du passage.
const HAUT := 4.6
const ENCRE := Color(0.17, 0.14, 0.24)

var monde: Monde
var demi := LARGE  ## Celle de ce portail-ci : une bouche de grotte est plus large.
var sortie_a := 4.5  ## À quelle distance devant l'arche on arrive.
var vers := ""
var nom := ""
var verrou := Callable()  ## Rend ce qu'il reste à faire avant de passer, ou un texte vide quand c'est ouvert.
var _barre := MeshInstance3D.new()  ## Les planches clouées en travers tant que le verrou tient.
var _barree := false
var _regarde := 0.0
var _prevenu := false
var _arme := false  ## Il faut venir de dehors : une partie reprise sous l'arche n'emporte pas aussitôt.
var _dit := 0.0
var _t := 0.0
var _voile := MeshInstance3D.new()
var _anneaux: Array[MeshInstance3D] = []


func _init(ou := "") -> void:
	vers = ou
	_dessine()


## L'arche de pierre, sa pancarte et son rideau.
func _dessine() -> void:
	var ferme := vers == "" or not Mondes.visitable(vers)
	nom = "Fermé pour travaux" if ferme else Mondes.nom(vers)
	var coul := Color(0.7, 0.72, 0.8) if ferme else Mondes.teinte(vers).lerp(Color.WHITE, 0.12)
	var pierre := Color(0.84, 0.8, 0.95)
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(1.5, 0.5, 1.7), Vector3((LARGE + 0.45) * s, 0.2, 0), pierre.darkened(0.2))
		for k in 4:
			f.boite(Vector3(1.05 + 0.12 * (k % 2), 1.0, 1.15 + 0.1 * (k % 2)), Vector3((LARGE + 0.45) * s, 0.9 + 0.98 * k, 0), pierre.darkened(0.06 * (k % 2)), Vector3(0, 0.03 * (k - 1.5) * s, 0))
	for k in 7:  # Les pierres de la voûte.
		var a := PI * (k + 0.5) / 7.0
		f.boite(Vector3(1.0, 1.35, 1.2 + 0.1 * (k % 2)), Vector3(cos(a) * (LARGE + 0.45), HAUT - 0.2 + sin(a) * 1.75, 0), pierre.darkened(0.06 * (k % 2)) if k != 3 else coul, Vector3(0, 0, a - PI / 2))
	f.boite(Vector3(4.6, 1.0, 1.3), Vector3(0, HAUT + 2.75, 0.0), ENCRE).boite(Vector3(4.36, 0.78, 1.36), Vector3(0, HAUT + 2.75, 0), Color(1.0, 0.96, 0.87))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.14, 1.0, 0.14), Vector3(1.6 * s, HAUT + 1.75, 0), ENCRE)
	add_child(f.noeud())
	for s: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = nom
		l.font = load("res://polices/LilitaOne.ttf")
		l.font_size = 64
		l.outline_size = 0
		l.modulate = ENCRE
		l.pixel_size = minf(0.0088, 4.1 / maxf(1.0, nom.length() * 34.0))
		l.position = Vector3(0, HAUT + 2.75, 0.7 * s)  # Devant la clé de voûte, qui le cachait vu d'en bas.
		l.rotation.y = 0.0 if s > 0.0 else PI
		add_child(l)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.vertex_color_use_as_albedo = true
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	var g := Formes.new()
	if ferme:
		for s: float in [-1.0, 1.0]:
			g.boite(Vector3(5.2, 0.5, 0.2), Vector3(0, 2.1, 0), Color(1.0, 0.8, 0.22) if s > 0.0 else ENCRE, Vector3(0, 0, 0.55 * s))
	else:  # Un rideau de couleur : on devine l'autre côté.
		g.boite(Vector3(LARGE * 2.0, HAUT - 0.2, 0.06), Vector3(0, HAUT * 0.5, 0), coul.darkened(0.12)).cylindre(LARGE, LARGE, 0.06, Vector3(0, HAUT - 0.2, 0), coul.darkened(0.12), Vector3(PI / 2, 0, 0), 22)
	_voile.mesh = g.maillage(false)
	_voile.material_override = m
	_voile.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_voile)
	if ferme:
		return
	for k in 3:
		var t := TorusMesh.new()
		t.inner_radius = 0.86
		t.outer_radius = 1.0
		t.rings = 24
		t.ring_segments = 4
		var n := MeshInstance3D.new()
		n.mesh = t
		var blanc := StandardMaterial3D.new()
		blanc.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		blanc.albedo_color = coul.lightened(0.45)
		n.material_override = blanc
		n.rotation.x = PI / 2
		n.position.y = 2.7
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		_anneaux.append(n)
		add_child(n)
	_barre.mesh = Formes.new().boite(Vector3(5.4, 0.62, 0.24), Vector3(0, 1.5, 0.12), Color(0.86, 0.6, 0.34), Vector3(0, 0, 0.3)).boite(Vector3(5.4, 0.62, 0.24), Vector3(0, 2.5, -0.12), Color(0.72, 0.48, 0.28), Vector3(0, 0, -0.34)) \
		.boite(Vector3(1.5, 1.2, 0.4), Vector3(0, 2.0, 0), Color(1.0, 0.8, 0.22)).boite(Vector3(0.26, 0.5, 0.44), Vector3(0, 1.95, 0), ENCRE).maillage()
	_barre.material_override = Formes.materiau()
	_barre.visible = false
	add_child(_barre)
	_anime()


## Le verrou vient de changer d'avis : les planches se posent, ou s'envolent.
func _suit_verrou(dt: float) -> void:
	_regarde -= dt
	if _regarde > 0.0 or not verrou.is_valid():
		return
	_regarde = 0.3
	var ferme: bool = verrou.call() != ""
	if ferme == _barree:
		return
	_barree = ferme
	if ferme:
		_barre.visible = true
		return
	var pres := to_local(monde.heros.global_position).length() < 90.0
	if not pres:
		_barre.visible = false
		return
	Jeu.son("niveau", -4.0, 1.2)
	monde.destruction.poussiere(to_global(Vector3(0, 2.2, 0)), 2.4, Color(1.0, 0.9, 0.6))
	var tw := _barre.create_tween()
	tw.tween_property(_barre, "scale", Vector3.ONE * 0.01, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_callback(_barre.hide)


func _anime() -> void:
	for k in _anneaux.size():
		var u := fposmod(_t * 0.4 + k / 3.0, 1.0)
		_anneaux[k].scale = Vector3(1, 0.35, 1) * lerpf(2.1, 0.05, u)


func _process(dt: float) -> void:
	if monde == null:
		return
	_dit -= dt
	_suit_verrou(dt)
	var h := monde.heros
	var p := to_local(h.global_position)
	if p.length() < 90.0:
		_t += dt
		_anime()
		var oeil := to_local(monde.camera.global_position)  # Entre la caméra et le héros, le rideau s'ouvre : on arrive en le voyant.
		var ouvert := signf(oeil.z) != signf(p.z) and absf(p.z) > 0.9 and p.length() < 14.0 and oeil.length() < 16.0
		_voile.visible = not ouvert and not _barree
		for n in _anneaux:
			n.visible = not ouvert and not _barree
	if p.length() > 30.0:
		_prevenu = false
	elif p.length() < 13.0 and not _prevenu and monde.en_jeu and not h.fige:
		_prevenu = true
		var conseil: int = Mondes.A_PART.get(vers, {}).get("niveau", 0)
		if monde.niveau < conseil:
			monde.message.emit("%s : niveau %d conseillé. Tu es au %d." % [nom, conseil, monde.niveau])
	var dessous := absf(p.x) < demi and absf(p.z) < 0.9 and p.y > -1.5 and p.y < HAUT
	if not dessous:
		_arme = true
		return
	if not _arme or not monde.en_jeu or monde.fini or h.fige or h.sieste > 0.0:
		return
	if monde.mission or monde.armee or vers == "" or not Mondes.visitable(vers):
		if _dit <= 0.0:
			_dit = 5.0
			monde.message.emit("Finis d'abord ta mission." if monde.mission else "Ce portail est fermé pour travaux.")
		return
	var reste: String = verrou.call() if verrou.is_valid() else ""
	if reste != "":
		if _dit <= 0.0:
			_dit = 5.0
			monde.message.emit(reste)
		return
	_arme = false
	Jeu.son("pret", 0.0, 0.7)
	monde.voyage.emit(vers)


## Où l'on ressort, dos à l'arche.
func sortie() -> Vector3:
	var p := to_global(Vector3(0, 0, sortie_a))
	return Vector3(p.x, monde.hauteur(p.x, p.z) + 0.2, p.z)
