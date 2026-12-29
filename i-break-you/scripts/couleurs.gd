class_name Couleurs
extends Bombes
## Ce qui casse le fadamantium, à trouver dans les étages : des bombes de peinture à lancer, et des rouleaux
## de peinture jetables, bons pour deux coups. Le métal de NORMA supporte tout, sauf la couleur.

const COUPS := 2
const RETOUR_ROULEAU := 70.0

var rouleaux: Array[Dictionary] = []

static var _pot: ArrayMesh


static func pot() -> ArrayMesh:
	if _pot == null:
		var f := Formes.new().lisse().cylindre(0.55, 0.6, 1.0, Vector3.ZERO, Color(0.97, 0.97, 1.0), Vector3.ZERO, 10)
		for k in 5:
			f.cylindre(0.6, 0.61, 0.15, Vector3(0, -0.36 + 0.16 * k, 0), Color.from_hsv(k / 5.0, 0.78, 1.0), Vector3.ZERO, 10)
		f.cylindre(0.64, 0.64, 0.12, Vector3(0, 0.52, 0), Color(0.3, 0.3, 0.38), Vector3.ZERO, 10)
		for k in 4:  # Ça déborde.
			f.boule(Vector3(0.14, 0.3, 0.14), Vector3(0.6, 0.28, 0).rotated(Vector3.UP, k * 1.7), Color.from_hsv(k * 0.27, 0.8, 1.0), 6, 4)
		f.cylindre(0.05, 0.05, 0.4, Vector3(0.05, 0.76, 0), Color(0.9, 0.8, 0.6), Vector3(0, 0, -0.3), 5)
		f.boule(Vector3.ONE * 0.13, Vector3(0.12, 0.98, 0), Color(1.0, 0.72, 0.15), 6, 3)
		_pot = f.maillage()
	return _pot


func _noeud(p: Vector3) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = pot()
	n.position = p
	add_child(n)
	return n


## Une colonne de lumière : dans tout ce gris, on la voit de loin.
func _phare(n: Node3D, c: Color) -> void:
	var m := MeshInstance3D.new()
	var t := CylinderMesh.new()
	t.top_radius = 0.5
	t.bottom_radius = 0.75
	t.height = 9.0
	t.radial_segments = 10
	t.cap_top = false
	t.cap_bottom = false
	m.mesh = t
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.albedo_color = Color(c, 0.28)
	m.material_override = mat
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	m.position.y = 4.4
	n.add_child(m)


func pose(p: Vector3, sur_roche := false) -> void:
	super(p, sur_roche)
	_phare(places[-1].noeud, Color.from_hsv(places.size() * 0.17, 0.8, 1.0))


func pose_rouleau(p: Vector3) -> void:
	var l := {"pos": p + Vector3.UP * 1.9, "attente": 0.0, "noeud": null}
	l.noeud = _noeud_rouleau(l.pos)
	rouleaux.append(l)


func _noeud_rouleau(p: Vector3) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = Heros.maillage_arme(Puissance.Arme.ROULEAU)
	n.position = p
	add_child(n)
	_phare(n, Color(1.0, 0.4, 0.75))
	return n


func _physics_process(dt: float) -> void:
	super(dt)
	var h := monde.heros
	for l in rouleaux:
		if l.noeud == null:
			l.attente -= dt
			if l.attente <= 0.0:
				l.noeud = _noeud_rouleau(l.pos)
			continue
		l.noeud.rotation.y += dt * 1.2
		if not h.fige and h.rouleau_coups == 0 and (h.position + Vector3.UP).distance_to(l.pos) < 2.6:
			l.noeud.queue_free()
			l.noeud = null
			l.attente = RETOUR_ROULEAU
			h.prend_rouleau(COUPS)
			Jeu.son("pret", 0.0, 0.8)
			Jeu.vibre(40)
			monde.destruction.texte(l.pos + Vector3.UP, "SPLOTCH !", Color(1, 0.45, 0.8), 1.4)
			monde.message.emit("Rouleau de peinture ! %d coups. Un pilier par coup." % COUPS)


func _saute(ici: Vector3) -> void:
	monde.couleur = true
	super(ici)
	monde.couleur = false
	monde.call("eclabousse", ici, 7.0, 9)


## Là où il y a encore de quoi peindre, le plus près possible de p. Vector3.INF s'il n'y a rien.
func plus_proche(p: Vector3) -> Dictionary:
	var mieux := {}
	var loin := INF
	for l: Dictionary in places + rouleaux:
		if l.noeud != null and l.pos.distance_to(p) < loin:
			loin = l.pos.distance_to(p)
			mieux = l
	return mieux


## L'étage qui les portait s'est écrasé : elles se retrouvent sur les gravats, jamais perdues.
func redescend(depuis: float, sur: float, boite: Rect2) -> void:
	for l: Dictionary in places + rouleaux:
		if l.pos.y < depuis:
			continue
		var p := Vector2(l.pos.x, l.pos.z).clamp(boite.position + Vector2.ONE * 6.0, boite.end - Vector2.ONE * 6.0)
		l.pos = Vector3(p.x, sur + (0.75 if l.has("roche") else 1.9), p.y)
		if l.has("roche"):
			l.roche = true
		if l.noeud:
			l.noeud.position = l.pos


func sauve() -> Dictionary:
	var d := super()
	d.rouleaux = rouleaux.map(func(l: Dictionary) -> Array: return [l.pos, l.noeud != null, l.attente])
	return d


func charge(d: Dictionary) -> void:
	super(d)
	for l in rouleaux:
		if l.noeud:
			l.noeud.queue_free()
	rouleaux.clear()
	for l: Array in d.rouleaux:
		pose_rouleau(l[0] - Vector3.UP * 1.9)
		_vide(rouleaux[-1], l[1], l[2])
