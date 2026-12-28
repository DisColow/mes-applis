class_name Structure
extends StaticBody3D
## Ce qui se grimpe sur le chantier : échafaudage et grue. Assez de coups, et le tout bascule d'un bloc,
## en écrasant ce qu'il y a dessous.

const COUCHE := 512  ## À part : ni les balles ni la caméra ne butent sur une planche.
const PAS_NIVEAU := 1.6  ## Entre deux étages d'échafaudage : un saut simple suffit.
const PUITS := 2.2
const HAUT_GRUE := 20.0
const FLECHE := 24.0

var monde: Monde
var pv := 14.0
var tombe := false
var appui: Batiment  ## S'il s'écroule, l'échafaudage suit.
var teintes := [Color(1.0, 0.76, 0.12), Color(0.8, 0.56, 0.34), Color(0.95, 0.68, 0.15)]  ## De ses débris.
var gain := 0  ## Expérience donnée en tombant ; 0 : selon sa taille.
var charge: AnimatableBody3D  ## Monte-charge de la grue.
var bocal: MeshInstance3D  ## La couleur volée (décolorateur).
var _boites: Array[AABB] = []
var _points := PackedVector3Array()  ## De quoi savoir ce qu'elle heurte en tombant.
var _forme := Formes.new()
var _modele: MeshInstance3D
var _axe := Vector3.RIGHT
var _angle := 0.0
var _tour := 0.25
var _depart: Transform3D
var _pas := 0
var _t := 0.0
var _debout: Tween


func _init() -> void:
	collision_layer = COUCHE
	collision_mask = 0


func _solide(taille: Vector3, pos: Vector3, coul: Color, visible_ := true) -> void:
	var f := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	f.shape = b
	f.position = pos
	add_child(f)
	_boites.append(AABB(pos - taille * 0.5, taille))
	if visible_:
		_forme.boite(taille, pos, coul)


func _fini() -> void:
	_modele = _forme.noeud()
	add_child(_modele)
	_forme = null


## Des planches en quinconce : une à gauche, une à droite, on saute de l'une à l'autre.
static func echafaudage(etages: int, long := 8.0) -> Structure:
	var s := Structure.new()
	var tube := Color(0.98, 0.72, 0.18)
	var bois := Color(0.8, 0.56, 0.34)
	var haut := etages * PAS_NIVEAU
	for z: float in [-long * 0.5, 0.0, long * 0.5]:
		for x: float in [-0.85, 0.85]:
			s._forme.cylindre(0.07, 0.07, haut + 0.9, Vector3(x, (haut + 0.9) * 0.5, z), tube, Vector3.ZERO, 5)
	for k in etages:
		var y := (k + 1) * PAS_NIVEAU
		var cote := -1.0 if k % 2 == 0 else 1.0
		# Chaque planche s'arrête avant le milieu : ce puits laisse la place de sauter sans se cogner.
		var l := long * 0.5 - PUITS * 0.5
		s._solide(Vector3(1.8, 0.14, l), Vector3(0, y - 0.07, cote * (long - l) * 0.5), bois.darkened(0.08 * (k % 2)))
		s._forme.cylindre(0.045, 0.045, long * 0.5 * 1.1, Vector3(0.85, y - PAS_NIVEAU * 0.5, -cote * long * 0.25), tube.darkened(0.15), Vector3(PI / 2 + 0.45 * cote, 0, 0), 4)
		s._forme.boite(Vector3(0.05, 0.05, long), Vector3(0.85, y, 0), tube)
		s._points.append(Vector3(0, y, long * 0.25))
		s._points.append(Vector3(0, y, -long * 0.25))
	s._fini()
	return s


## Un mât à escalader par des plateformes en colimaçon, une flèche où marcher, et un monte-charge.
static func grue() -> Structure:
	var s := Structure.new()
	s.pv = 60.0
	var jaune := Color(1.0, 0.76, 0.12)
	var fonce := Color(0.86, 0.5, 0.08)
	s._forme.boite(Vector3(4.4, 0.6, 4.4), Vector3(0, 0.3, 0), Color(0.72, 0.72, 0.78))
	s._solide(Vector3(1.8, HAUT_GRUE, 1.8), Vector3(0, HAUT_GRUE * 0.5, 0), jaune, false)
	for x: float in [-0.8, 0.8]:
		for z: float in [-0.8, 0.8]:
			s._forme.boite(Vector3(0.2, HAUT_GRUE, 0.2), Vector3(x, HAUT_GRUE * 0.5, z), jaune)
	for k in int(HAUT_GRUE / 1.8):  # Croisillons.
		var y := 1.5 + k * 1.8
		var pente := 0.78 if k % 2 else -0.78
		for c: float in [-0.8, 0.8]:
			s._forme.boite(Vector3(2.1, 0.11, 0.11), Vector3(0, y, c), fonce, Vector3(0, 0, pente))
			s._forme.boite(Vector3(0.11, 0.11, 2.1), Vector3(c, y, 0), fonce, Vector3(pente, 0, 0))
		s._points.append(Vector3(0, y, 0))
	var n := 6
	for k in n:  # Colimaçon : un double saut par marche, la dernière au ras de la flèche.
		var y := 2.2 + k * (HAUT_GRUE - 2.2) / n
		var d := Vector3(0, 0, 1).rotated(Vector3.UP, k * PI / 2)
		s._solide(Vector3(2.6, 0.18, 2.6), Vector3(0, y - 0.09, 0) + d * 2.2 + d.rotated(Vector3.UP, PI / 2) * 0.6, Color(0.8, 0.56, 0.34))
	# La flèche part vers -z, le contrepoids de l'autre côté.
	s._solide(Vector3(1.7, 0.3, FLECHE + 8.0), Vector3(0, HAUT_GRUE - 0.15, 4.0 - FLECHE * 0.5), jaune)
	for x: float in [-0.8, 0.8]:
		s._forme.boite(Vector3(0.1, 0.1, FLECHE), Vector3(x, HAUT_GRUE - 0.9, -FLECHE * 0.5), fonce)
	for k in 12:
		s._forme.boite(Vector3(0.09, 0.95, 0.09), Vector3(0.8 if k % 2 else -0.8, HAUT_GRUE - 0.5, -1.5 - k * 1.95), fonce, Vector3(0.5, 0, 0))
		s._points.append(Vector3(0, HAUT_GRUE, -1.0 - k * 2.0))
	s._solide(Vector3(2.4, 2.2, 2.2), Vector3(0, HAUT_GRUE - 1.4, 6.8), Color(0.55, 0.55, 0.62))
	s._forme.boite(Vector3(0.3, 4.2, 0.3), Vector3(0, HAUT_GRUE + 2.1, 0), jaune)
	for b: Array in [[FLECHE * 0.7, -1.0], [6.5, 1.0]]:  # Haubans.
		var l := Vector2(b[0], 4.0).length()
		s._forme.boite(Vector3(0.08, 0.08, l), Vector3(0, HAUT_GRUE + 2.1, b[0] * 0.5 * b[1]), Color(0.25, 0.22, 0.3), Vector3(atan2(4.0, b[0]) * -b[1], 0, 0))
	s._fini()
	return s


## Le mirador d'un camp : quatre pieds gris, une guérite rouge, et une sirène dessus.
static func mirador() -> Structure:
	var s := Structure.new()
	s.pv = 7.0
	s.gain = 30
	s.teintes = [Color(0.6, 0.64, 0.72), Color(0.88, 0.2, 0.2), Color(0.55, 0.58, 0.66)]
	var gris := Color(0.55, 0.59, 0.68)
	s._solide(Vector3(1.9, 6.0, 1.9), Vector3(0, 3.0, 0), gris, false)
	for x: float in [-0.85, 0.85]:
		for z: float in [-0.85, 0.85]:
			s._forme.boite(Vector3(0.2, 6.0, 0.2), Vector3(x, 3.0, z), gris)
	for k in 4:
		for c: float in [-0.85, 0.85]:
			s._forme.boite(Vector3(2.0, 0.1, 0.1), Vector3(0, 1.0 + k * 1.4, c), gris.darkened(0.2), Vector3(0, 0, 0.6 if k % 2 else -0.6))
			s._forme.boite(Vector3(0.1, 0.1, 2.0), Vector3(c, 1.0 + k * 1.4, 0), gris.darkened(0.2), Vector3(0.6 if k % 2 else -0.6, 0, 0))
	s._solide(Vector3(2.8, 0.2, 2.8), Vector3(0, 6.1, 0), gris.lightened(0.2))
	for r in 4:
		var b := Basis(Vector3.UP, r * PI / 2)
		s._forme.boite(Vector3(2.8, 0.8, 0.12), b * Vector3(0, 6.6, 1.35), Color(0.88, 0.2, 0.2), Vector3(0, r * PI / 2, 0))
	for x: float in [-1.2, 1.2]:
		for z: float in [-1.2, 1.2]:
			s._forme.boite(Vector3(0.12, 1.7, 0.12), Vector3(x, 7.6, z), gris)
	s._forme.cylindre(2.1, 0.3, 0.8, Vector3(0, 8.8, 0), Color(0.7, 0.73, 0.8), Vector3(0, PI / 4, 0), 4)
	for r in 4:  # Les pavillons de la sirène.
		var b := Basis(Vector3.UP, r * PI / 2)
		s._forme.cylindre(0.42, 0.1, 0.8, b * Vector3(0, 9.5, 0.5), Color(1.0, 0.8, 0.2), b.get_euler() + Vector3(-PI / 2, 0, 0), 8)
	for y in 5:
		s._points.append(Vector3(0, 1.0 + y * 1.8, 0))
	s._fini()
	return s


## Le décolorateur : une pompe sur pattes, avec toute la couleur du coin dans son bocal. `e` : sa taille.
static func decolorateur(e: float) -> Structure:
	var s := Structure.new()
	s.teintes = [Color(0.62, 0.66, 0.75), Color(0.42, 0.46, 0.56), Color(0.5, 0.54, 0.62)]
	var gris := Color(0.6, 0.64, 0.73)
	var noir := Color(0.3, 0.33, 0.42)
	s._solide(Vector3(3.4, 5.0, 3.4) * e, Vector3(0, 2.5, 0) * e, gris, false)
	s._forme.cylindre(2.6 * e, 2.2 * e, 0.8 * e, Vector3(0, 0.4, 0) * e, noir, Vector3.ZERO, 8)
	s._forme.cylindre(1.5 * e, 1.9 * e, 3.6 * e, Vector3(0, 2.6, 0) * e, gris, Vector3.ZERO, 8)
	s._forme.cylindre(2.5 * e, 2.5 * e, 0.5 * e, Vector3(0, 4.6, 0) * e, noir, Vector3.ZERO, 10)
	for k in 4:  # Des tuyaux qui boivent le sol.
		var b := Basis(Vector3.UP, k * PI / 2 + 0.5)
		var pts := [Vector3(1.6, 3.4, 0), Vector3(3.0, 3.9, 0), Vector3(4.2, 2.9, 0), Vector3(4.7, 1.2, 0), Vector3(4.8, 0.1, 0)]
		for i in 4:
			var v: Vector3 = b * (pts[i + 1] - pts[i]) * e
			var m := CylinderMesh.new()
			m.bottom_radius = (0.34 if i < 3 else 0.75) * e
			m.top_radius = 0.34 * e
			m.height = v.length() * 1.1
			m.radial_segments = 7
			m.rings = 0
			var droit := Quaternion(Vector3.DOWN, v.normalized())
			s._forme.ajoute(m, Transform3D(Basis(droit), b * (pts[i] + pts[i + 1]) * 0.5 * e), Color(0.88, 0.2, 0.2) if i % 2 else gris.lightened(0.25))
	s._solide(Vector3(3.6, 5.4, 3.6) * e, Vector3(0, 7.5, 0) * e, noir, false)
	s._forme.cylindre(2.5 * e, 1.6 * e, 0.9 * e, Vector3(0, 10.7, 0) * e, noir, Vector3.ZERO, 10)
	s._forme.cylindre(0.12 * e, 0.12 * e, 2.0 * e, Vector3(0, 12.0, 0) * e, noir, Vector3.ZERO, 5)
	s._forme.boule(Vector3.ONE * 0.4 * e, Vector3(0, 13.1, 0) * e, Color(0.95, 0.25, 0.22), 8, 5)
	for k in 6:  # L'armature du bocal.
		var p := Vector3(2.1, 0, 0).rotated(Vector3.UP, k * TAU / 6) * e
		s._forme.boite(Vector3(0.16, 5.6, 0.16) * e, Vector3(p.x, 7.5 * e, p.z), noir)
	for y in 7:
		s._points.append(Vector3(0, 1.0 + y * 1.8, 0) * e)
	s._fini()
	# La couleur tourne dedans : des bandes en spirale, qui ne prennent pas l'ombre.
	var f := Formes.new()
	const COTES := 18
	const HAUT := 8
	for i in COTES:
		for j in HAUT:
			var c := Color.from_hsv(fposmod(float(i + j * 2) / COTES, 1.0), 0.75, 1.0)
			var p := []
			for d: Vector2i in [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]:
				var a := (i + d.x) * TAU / COTES
				p.append(Vector3(cos(a) * 1.95, -2.7 + (j + d.y) * 5.4 / HAUT, sin(a) * 1.95) * e)
			f.triangle(p[0], p[2], p[1], c)
			f.triangle(p[0], p[3], p[2], c)
	s.bocal = f.noeud(false)
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.vertex_color_use_as_albedo = true
	mat.vertex_color_is_srgb = true
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	s.bocal.material_override = mat
	s.bocal.position.y = 7.5 * e
	s._modele.add_child(s.bocal)
	return s


## La palette qui monte et descend le long de la flèche.
func pose_monte_charge() -> void:
	charge = AnimatableBody3D.new()
	charge.collision_layer = COUCHE
	charge.collision_mask = 0
	charge.sync_to_physics = false
	var f := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(2.6, 0.3, 2.6)
	f.shape = b
	f.position.y = -0.15
	charge.add_child(f)
	var m := Formes.new().boite(Vector3(2.6, 0.16, 2.6), Vector3(0, -0.08, 0), Color(0.35, 0.72, 0.9))
	for x: float in [-0.9, 0.0, 0.9]:
		m.boite(Vector3(0.3, 0.16, 2.6), Vector3(x, -0.23, 0), Color(0.24, 0.5, 0.7))
	for x: float in [-1.2, 1.2]:
		m.boite(Vector3(0.09, 3.0, 0.09), Vector3(x, 1.5, -1.2), Color(0.25, 0.22, 0.3))
	m.boite(Vector3(2.5, 0.12, 0.12), Vector3(0, 3.0, -1.2), Color(0.25, 0.22, 0.3))
	charge.add_child(m.noeud())
	add_child(charge)
	_monte(0.0)


func _monte(t: float) -> void:
	# Il s'arrête en bas et en haut, le temps de monter dessus.
	var k := smoothstep(0.12, 0.44, t) - smoothstep(0.62, 0.94, t)
	charge.position = Vector3(2.25, lerpf(0.4, HAUT_GRUE, k), -10.0)


## Bout de la flèche, dans le repère du monde.
func bout() -> Vector3:
	return global_transform * Vector3(0, HAUT_GRUE, -FLECHE + 1.0)


func frappe(centre: Vector3, rayon: float, degats: float, impulsion: Vector3) -> int:
	if tombe:
		return 0
	var l := to_local(centre)
	var pres := false
	for b in _boites:
		if l.clamp(b.position, b.end).distance_to(l) < rayon:
			pres = true
			break
	if not pres:
		return 0
	pv -= degats
	if pv <= 0.0:
		var d := Vector3(impulsion.x, 0, impulsion.z)
		if d.length() < 1.0:  # Une explosion : elle tombe de l'autre côté.
			d = Vector3(global_position.x - centre.x, 0, global_position.z - centre.z)
		s_ecroule(d)
	else:
		if _debout:
			_debout.kill()
		_debout = create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
		_debout.tween_property(_modele, "rotation", Vector3.ZERO, 0.8).from(Vector3(randf_range(-0.02, 0.02), 0, 0.03))
	return 1


func s_ecroule(vers: Vector3) -> void:
	if tombe:
		return
	tombe = true
	collision_layer = 0
	if charge:
		charge.queue_free()
		charge = null
	_depart = global_transform
	_axe = Vector3.UP.cross(vers.normalized() if vers.length() > 0.1 else Vector3.FORWARD)
	monde.gagne_xp(gain if gain > 0 else (40 if _points.size() < 15 else 150))
	monde.destruction.texte(global_position + Vector3.UP * 6.0, "CRAAAC !", Color(1, 0.8, 0.3), 2.0)
	Jeu.son("casse", 3.0, 0.5)


func _physics_process(dt: float) -> void:
	if not tombe:
		_t += dt
		if charge:
			_monte(fposmod(_t / 11.0, 1.0))
		if appui and (appui.souche or appui.detruit):
			s_ecroule(appui._elan)
		return
	_pas += 1
	_tour += 1.6 * maxf(sin(_angle), 0.15) * dt * (1.0 if _points.size() > 15 else 1.8)
	_angle += _tour * dt
	global_transform = Transform3D(Basis(_axe, _angle) * _depart.basis, _depart.origin)
	var elan := _axe.cross(Vector3.UP) * -8.0
	if _pas % 3 == 0:
		for p in _points:
			var q := global_transform * p
			for b in monde.batiments:
				if b.restants > 0 and b.bloc_a(q) >= 0:
					b.frappe(q, 2.4, 44.0, elan)
					_tour *= 0.97
	if _angle > 1.5:
		_eclate()


func _eclate() -> void:
	var d := monde.destruction
	for k in _points.size():
		var q := global_transform * _points[k]
		q.y = maxf(q.y, monde.hauteur(q.x, q.z) + 0.4)
		d.debris(q, teintes[0], Vector3.UP * 5.0)
		d.debris(q + Vector3(randf(), 0.4, randf()), teintes[1], Vector3.UP * 3.0)
		d.gravat(q, teintes[2])
		if k % 4 == 0:
			d.poussiere(q, 2.5, Color(0.88, 0.8, 0.7))
			monde.ecrase(q, 3.0, 12.0, Vector3.UP * 3.0)
	monde.secousse(global_position, 0.8)
	Jeu.son("boum", 0.0, 0.8)
	monde.structures.erase(self)
	queue_free()
