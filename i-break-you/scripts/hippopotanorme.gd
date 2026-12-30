class_name Hippopotanorme
extends Node3D
## L'Hippopotanorme : un broyeur de paysages de NORMA, en forme d'hippopotame, monté sur chenilles.
## Son origine est au sol, au ras de ses dents ; sa gueule regarde vers -z. Elle ne décide de rien : c'est
## terrain_poursuite.gd qui la fait avancer, ouvrir la gueule et perdre ses dents.

const DEMI := 9.5  ## Demi-largeur.
const PEAU := Color(0.5, 0.52, 0.78)
const CLAIR := Color(0.66, 0.67, 0.9)
const SOMBRE := Color(0.24, 0.23, 0.38)
const NOIR := Color(0.13, 0.11, 0.2)
const ROUGE := Color(0.9, 0.2, 0.2)
const JAUNE := Color(1.0, 0.8, 0.2)
const OEIL := Vector3(3.7, 6.7, -5.6)  ## L'œil droit ; l'autre est en face.
const IVOIRE := Color(1.0, 0.95, 0.82)

var bouche := 0.5  ## 0 fermée, 1 grande ouverte.
var allure := 0.0  ## Vitesse affichée : roues, rouleaux, secousses.
var colere := 0.0  ## De 0 à 1 : elle s'enfonce dans la tête et ses yeux rougissent.
var defenses: Array[MeshInstance3D] = []  ## Ses deux grandes dents du bas.
var _corps := Node3D.new()
var _tete := Node3D.new()
var _machoire := Node3D.new()
var _rouleaux: Array[MeshInstance3D] = []
var _roues: Array[MeshInstance3D] = []
var _patins: Array[MultiMeshInstance3D] = []
var _oreilles: Array[Node3D] = []
var _pupilles: Array[Node3D] = []
var _gyro: MeshInstance3D
var _fumees: Array[CPUParticles3D] = []
var _avance := 0.0
var _t := 0.0
var _vue := 0.5


func _ready() -> void:
	add_child(_corps)
	_dessine_corps()
	_tete.position = Vector3(0, 7.6, 12.0)
	_corps.add_child(_tete)
	_dessine_tete()
	_machoire.position = Vector3(0, 5.0, 11.0)
	_corps.add_child(_machoire)
	_dessine_machoire()
	_dessine_chenilles()
	for p: Array in [[Vector3(0, 5.4, 7.2), 1.0], [Vector3(0, 3.6, 10.2), -1.0]]:
		_rouleaux.append(_rouleau(p[0]))


func _dessine_corps() -> void:
	var f := Formes.new().lisse()
	f.boule(Vector3(8.6, 6.4, 11.5), Vector3(0, 8.0, 20.0), PEAU, 12, 7)
	f.boule(Vector3(7.4, 4.6, 6.0), Vector3(0, 7.6, 29.0), PEAU, 10, 6)
	f.lisse(false)
	f.boite(Vector3(12.0, 2.0, 24.0), Vector3(0, 3.4, 19.0), SOMBRE)
	f.boite(Vector3(11.0, 7.5, 1.0), Vector3(0, 6.0, 13.4), Color(0.42, 0.08, 0.14))  # Le fond de la gorge.
	for z: float in [15.0, 20.0, 25.0]:  # Des cerclages boulonnés, comme sur une citerne.
		var r := 1.0 - pow((z - 20.0) / 11.5, 2.0) * 0.5
		for k in 13:
			var a := PI * k / 12.0
			var p := Vector3(cos(a) * 8.7 * r, 8.0 + sin(a) * 6.5 * r, z)
			f.boite(Vector3(2.3 * r, 0.5, 0.9), p, CLAIR if k % 2 else SOMBRE.lightened(0.15), Vector3(0, 0, a - PI / 2))
	for s: float in [-1.0, 1.0]:  # Pots d'échappement sur le dos, plaques d'usine sur les flancs.
		f.lisse()
		f.cylindre(0.9, 0.75, 5.0, Vector3(3.6 * s, 14.6, 24.0), SOMBRE, Vector3(0.25, 0, 0), 9)
		f.cylindre(1.1, 1.1, 0.7, Vector3(3.6 * s, 16.9, 24.6), ROUGE, Vector3(0.25, 0, 0), 9)
		f.lisse(false)
		f.boite(Vector3(0.5, 3.0, 9.0), Vector3(8.5 * s, 9.0, 20.0), ROUGE)
		_fumees.append(_fumee(Vector3(3.6 * s, 17.4, 24.8)))
	f.cylindre(0.5, 0.2, 3.4, Vector3(0, 9.6, 35.4), PEAU, Vector3(0.9, 0, 0), 7)  # Une toute petite queue.
	f.boule(Vector3(0.8, 0.8, 0.8), Vector3(0, 10.8, 36.6), ROUGE, 7, 4)
	_corps.add_child(f.noeud())
	for s: float in [-1.0, 1.0]:
		var l := _ecriteau("NORMA", 0.03)
		l.position = Vector3(8.82 * s, 9.0, 20.0)
		l.rotation.y = PI / 2 * s
		_corps.add_child(l)


func _ecriteau(t: String, taille: float) -> Label3D:
	var l := Label3D.new()
	l.text = t
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 72
	l.pixel_size = taille
	l.outline_size = 0
	l.modulate = IVOIRE
	l.double_sided = false
	return l


## Repère de la tête : son pivot est à la nuque, le museau s'avance de 12 m vers -z.
func _dessine_tete() -> void:
	var f := Formes.new().lisse()
	f.boule(Vector3(7.4, 3.9, 7.0), Vector3(0, 2.2, -3.4), PEAU, 12, 6)  # Le crâne.
	f.boule(Vector3(8.6, 3.5, 4.4), Vector3(0, 1.5, -8.6), CLAIR, 12, 6)  # Le gros museau.
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3(3.6, 2.9, 3.2), Vector3(4.6 * s, 0.7, -8.8), CLAIR, 9, 5)  # Les bajoues.
		f.cylindre(1.25, 1.0, 1.6, Vector3(3.3 * s, 4.7, -9.4), CLAIR, Vector3(-0.25, 0, 0), 9)  # Les naseaux.
		f.cylindre(0.72, 0.72, 0.3, Vector3(3.3 * s, 5.5, -9.6), NOIR, Vector3(-0.25, 0, 0), 9)
		f.boule(Vector3(3.0, 3.4, 2.6), Vector3(3.7 * s, 6.4, -3.6), PEAU, 10, 6)  # Les yeux dépassent du crâne.
	f.lisse(false)
	f.boite(Vector3(13.4, 0.8, 10.6), Vector3(0, -0.5, -5.2), Color(0.62, 0.13, 0.2))  # Le palais.
	for k in 8:
		f.boite(Vector3(1.2, 1.7, 1.0), Vector3(-5.6 + 1.6 * k, -1.4, -10.6), IVOIRE)
	for s: float in [-1.0, 1.0]:
		for k in 5:
			f.boite(Vector3(1.0, 1.3, 1.2), Vector3(6.4 * s, -1.2, -9.0 + 1.9 * k), IVOIRE)
	f.boite(Vector3(6.6, 2.0, 0.4), Vector3(0, 4.6, -6.9), ROUGE, Vector3(-0.65, 0, 0))
	f.cylindre(0.7, 0.7, 0.5, Vector3(0, 6.3, -2.6), NOIR, Vector3.ZERO, 9)
	_tete.add_child(f.noeud())
	var l := _ecriteau("NORMA", 0.024)
	l.transform = Transform3D(Basis(Vector3.RIGHT, 0.65) * Basis(Vector3.UP, PI), Vector3(0, 4.75, -7.12))
	_tete.add_child(l)
	for s: float in [-1.0, 1.0]:
		_oeil(s)
		var o := Node3D.new()
		o.position = Vector3(6.4 * s, 5.4, 0.6)
		var g := Formes.new().lisse().boule(Vector3(1.0, 1.5, 0.5), Vector3(0.5 * s, 1.2, 0), PEAU, 8, 5).boule(Vector3(0.6, 1.0, 0.4), Vector3(0.5 * s, 1.2, -0.25), Color(0.95, 0.55, 0.62), 8, 5)
		o.add_child(g.noeud())
		_tete.add_child(o)
		_oreilles.append(o)
	_gyro = Formes.new().boite(Vector3(1.3, 0.9, 0.5), Vector3(0, 0, 0), JAUNE).boule(Vector3(0.6, 0.7, 0.6), Vector3.ZERO, Color(1.0, 0.55, 0.1), 7, 4).noeud()
	_gyro.position = Vector3(0, 6.95, -2.6)
	_tete.add_child(_gyro)
	for s: float in [-1.0, 1.0]:
		var p := _fumee(Vector3(3.3 * s, 6.0, -9.8), 1.0)
		_corps.remove_child(p)
		_tete.add_child(p)
		_fumees.append(p)


func _oeil(s: float) -> void:
	var ou := OEIL * Vector3(s, 1, 1)
	var f := Formes.new().lisse().boule(Vector3(2.35, 2.5, 1.5), ou, Color(1.0, 0.93, 0.5), 9, 6)
	f.lisse(false).boite(Vector3(5.4, 1.3, 2.2), ou + Vector3(-0.1 * s, 2.0, -0.8), SOMBRE, Vector3(0, 0, 0.42 * s))  # Le sourcil : fâché de naissance.
	_tete.add_child(f.noeud())
	var p := Node3D.new()
	p.position = ou + Vector3(-0.4 * s, -0.2, -1.3)
	p.add_child(Formes.new().lisse().boule(Vector3(1.0, 1.1, 0.45), Vector3.ZERO, ROUGE, 8, 5).boule(Vector3(0.45, 0.55, 0.3), Vector3(0, 0, -0.3), NOIR, 7, 4).noeud(false))
	_tete.add_child(p)
	_pupilles.append(p)


func _dessine_machoire() -> void:
	var f := Formes.new().lisse()
	f.boule(Vector3(7.9, 2.3, 4.6), Vector3(0, -2.2, -7.2), CLAIR, 12, 6)
	f.boule(Vector3(7.0, 2.2, 6.0), Vector3(0, -2.2, -2.5), PEAU, 12, 6)
	f.lisse(false)
	f.boite(Vector3(12.6, 0.8, 10.0), Vector3(0, -0.8, -5.4), Color(0.62, 0.13, 0.2))
	f.boite(Vector3(6.4, 0.5, 9.6), Vector3(0, -0.3, -5.4), Color(0.95, 0.42, 0.5))  # La langue est un tapis roulant.
	for k in 6:
		f.boite(Vector3(6.4, 0.24, 0.45), Vector3(0, 0.02, -9.6 + 1.7 * k), Color(0.8, 0.28, 0.38))
	for k in 5:
		f.boite(Vector3(1.3, 1.5, 1.0), Vector3(-3.4 + 1.7 * k, 0.3, -10.4), IVOIRE)
	for s: float in [-1.0, 1.0]:
		for k in 4:
			f.boite(Vector3(1.0, 1.2, 1.2), Vector3(5.9 * s, 0.1, -8.0 + 1.9 * k), IVOIRE)
	_machoire.add_child(f.noeud())
	for s: float in [-1.0, 1.0]:
		var d := Formes.new().lisse().cylindre(1.15, 0.85, 2.6, Vector3(0, 1.2, 0), IVOIRE, Vector3.ZERO, 9) \
			.cylindre(0.85, 0.15, 2.4, Vector3(0, 3.6, 0.35), IVOIRE, Vector3(0.3, 0, 0), 9) \
			.cylindre(1.35, 1.35, 0.6, Vector3(0, 0.1, 0), JAUNE, Vector3.ZERO, 9).noeud()
		d.position = Vector3(5.6 * s, -0.6, -9.9)
		_machoire.add_child(d)
		defenses.append(d)


func _rouleau(ou: Vector3) -> MeshInstance3D:
	var f := Formes.new()
	f.cylindre(1.5, 1.5, 11.4, Vector3.ZERO, SOMBRE, Vector3(0, 0, PI / 2), 9)
	for k in 9:
		for j in 5:
			var a := j * TAU / 5.0 + k * 0.45
			var u := Vector3(0, cos(a), sin(a))
			f.cylindre(0.55, 0.06, 1.3, Vector3(-4.8 + 1.2 * k, 0, 0) + u * 1.9, CLAIR.lightened(0.3), Vector3(a, 0, 0), 5)
	var n := f.noeud()
	n.position = ou
	_corps.add_child(n)
	return n


func _dessine_chenilles() -> void:
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(2.6, 2.4, 20.0), Vector3(7.7 * s, 2.5, 20.0), SOMBRE)
		f.boite(Vector3(3.6, 0.5, 23.0), Vector3(7.7 * s, 5.0, 20.0), JAUNE)
		for k in 8:
			f.boite(Vector3(3.64, 0.54, 1.2), Vector3(7.7 * s, 5.0, 10.4 + 2.8 * k), NOIR, Vector3(0, 0.6, 0))
		for k in 5:
			var r := Formes.new()
			r.cylindre(1.75, 1.75, 0.8, Vector3.ZERO, CLAIR, Vector3(0, 0, PI / 2), 10).cylindre(0.7, 0.7, 1.0, Vector3.ZERO, JAUNE, Vector3(0, 0, PI / 2), 6)
			for j in 5:
				r.boite(Vector3(0.9, 0.4, 0.4), Vector3(0, cos(j * TAU / 5), sin(j * TAU / 5)) * 1.2, SOMBRE)
			var n := r.noeud()
			n.position = Vector3(9.0 * s, 2.3, 11.6 + 4.2 * k)
			add_child(n)
			_roues.append(n)
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = Formes.new().boite(Vector3(3.4, 0.45, 1.25), Vector3.ZERO, Color.WHITE).boite(Vector3(3.4, 0.4, 0.35), Vector3(0, 0.35, 0), Color.WHITE).maillage()
		mm.instance_count = 32
		for k in 32:
			mm.set_instance_color(k, NOIR.lightened(0.12 if k % 2 else 0.22))
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.position = Vector3(7.7 * s, 0, 20.0)
		add_child(n)
		_patins.append(n)
	add_child(f.noeud())
	_pose_patins()


## Les patins font le tour des roues : dessous, devant, dessus, derrière.
func _pose_patins() -> void:
	const L := 17.0
	const R := 2.15
	const TOUR := 2.0 * L + TAU * R
	for p in _patins:
		for k in 32:
			var u := fposmod(k * TOUR / 32.0 + _avance, TOUR)
			var o: Vector3
			var a := 0.0  # 0 : posé au sol, les crampons vers le bas.
			if u < L:
				o = Vector3(0, 0.25, -L / 2 + u)
			elif u < L + PI * R:
				a = (u - L) / R
				o = Vector3(0, 2.4 - cos(a) * R, L / 2 + sin(a) * R)
			elif u < 2.0 * L + PI * R:
				a = PI
				o = Vector3(0, 2.4 + R, L / 2 - (u - L - PI * R))
			else:
				a = PI + (u - 2.0 * L - PI * R) / R
				o = Vector3(0, 2.4 - cos(a) * R, -L / 2 + sin(a) * R)
			p.multimesh.set_instance_transform(k, Transform3D(Basis(Vector3.RIGHT, PI - a), o))


func _fumee(ou: Vector3, gros := 1.6) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	var m := SphereMesh.new()
	m.radius = 0.8
	m.height = 1.6
	m.radial_segments = 8
	m.rings = 4
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.vertex_color_use_as_albedo = true
	m.material = mat
	p.mesh = m
	p.position = ou
	p.amount = 12
	p.lifetime = 1.3
	p.local_coords = false
	p.direction = Vector3(0, 1, 0.5)
	p.spread = 16.0
	p.gravity = Vector3(0, 3, 0)
	p.initial_velocity_min = 5.0
	p.initial_velocity_max = 8.0
	p.scale_amount_min = 0.7 * gros
	p.scale_amount_max = 1.3 * gros
	var c := Curve.new()
	c.add_point(Vector2(0, 0.4))
	c.add_point(Vector2(0.4, 1))
	c.add_point(Vector2(1, 0))
	p.scale_amount_curve = c
	p.color = Color(0.93, 0.91, 0.97)
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_corps.add_child(p)
	return p


func _process(dt: float) -> void:
	_t += dt
	_avance += allure * dt
	_vue = lerpf(_vue, bouche, 1.0 - exp(-14.0 * dt))
	_tete.rotation.x = lerpf(-0.12, 0.27, _vue)
	_machoire.rotation.x = lerpf(0.1, -0.3, _vue)
	for k in 2:
		_rouleaux[k].rotation.x += dt * (4.0 + allure * 0.5) * (1.0 if k else -1.0)
	for r in _roues:
		r.rotation.x = -_avance / 1.75
	_pose_patins()
	var force := clampf(allure / 22.0, 0.0, 1.0)
	_corps.position.y = 0.35 * absf(sin(_t * 9.0)) * force
	_corps.rotation = Vector3(0.018 * sin(_t * 9.0), 0, 0.03 * sin(_t * 4.5)) * force
	_gyro.rotation.y += dt * 9.0
	for k in 2:
		_oreilles[k].rotation.z = (0.25 * sin(_t * 13.0 + k)) * (0.3 + force)
		_pupilles[k].scale = Vector3.ONE * (1.0 + 0.35 * colere + 0.08 * sin(_t * 20.0) * colere)


## Ce que voient ses yeux : un petit décalage des pupilles vers la cible.
func regarde(p: Vector3) -> void:
	var l := _tete.to_local(p)
	for k in 2:
		var s := k * 2.0 - 1.0
		var d := (l - OEIL * Vector3(s, 1, 1)).normalized()
		_pupilles[k].position = OEIL * Vector3(s, 1, 1) + Vector3(-0.4 * s + clampf(d.x, -0.7, 0.7), -0.2 + clampf(d.y, -0.7, 0.4), -1.3)


## Le fond de sa gueule, là où tout disparaît.
func gorge() -> Vector3:
	return to_global(Vector3(0, 5.2, 6.0))


## Une défense saute. Rend son maillage et sa place, pour qu'elle s'envole (voir Epaves).
func perd_une_dent() -> Array:
	for d in defenses:
		if d.visible:
			d.visible = false
			return [d.mesh, d.global_transform]
	return []


func souffle(oui: bool) -> void:
	for p in _fumees:
		p.emitting = oui
