class_name Portail
extends Node3D
## Une arche qui mène à une autre zone. Passer dessous lance un chargement, puis on ressort par le portail d'en face.

const LARGE := 2.3  ## Demi-largeur du passage.
const HAUT := 4.6
const SORTIE := 4.5  ## À quelle distance devant l'arche on arrive.
const ENCRE := Color(0.17, 0.14, 0.24)

var monde: Monde
var vers := ""
var nom := ""
var _arme := false  ## Il faut venir de dehors : une partie reprise sous l'arche n'emporte pas aussitôt.
var _dit := 0.0
var _t := 0.0
var _voile := MeshInstance3D.new()
var _anneaux: Array[MeshInstance3D] = []


func _init(ou := "") -> void:
	vers = ou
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
	_anime()


func _anime() -> void:
	for k in _anneaux.size():
		var u := fposmod(_t * 0.4 + k / 3.0, 1.0)
		_anneaux[k].scale = Vector3(1, 0.35, 1) * lerpf(2.1, 0.05, u)


func _process(dt: float) -> void:
	if monde == null:
		return
	_dit -= dt
	var h := monde.heros
	var p := to_local(h.global_position)
	if p.length() < 90.0:
		_t += dt
		_anime()
		var oeil := to_local(monde.camera.global_position)  # Entre la caméra et le héros, le rideau s'ouvre : on arrive en le voyant.
		var ouvert := signf(oeil.z) != signf(p.z) and absf(p.z) > 0.9 and p.length() < 14.0 and oeil.length() < 16.0
		_voile.visible = not ouvert
		for n in _anneaux:
			n.visible = not ouvert
	var dessous := absf(p.x) < LARGE and absf(p.z) < 0.9 and p.y > -1.5 and p.y < HAUT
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
	_arme = false
	Jeu.son("pret", 0.0, 0.7)
	monde.voyage.emit(vers)


## Où l'on ressort, dos à l'arche.
func sortie() -> Vector3:
	var p := to_global(Vector3(0, 0, SORTIE))
	return Vector3(p.x, monde.hauteur(p.x, p.z) + 0.2, p.z)
