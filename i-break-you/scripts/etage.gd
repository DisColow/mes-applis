class_name Etage
extends AnimatableBody3D
## Un étage de la ville grise : un plancher de dalles posé sur quatre piliers, avec sa rampe et son ascenseur.
## Quand il ne lui reste qu'un pilier, il gronde, puis tombe avec tout ce qu'il porte, et tous les étages du dessus.
## Le nœud reste à l'origine du monde : sa transformation est donc directement celle de la chute.

enum Etat { TIENT, GRONDE, TOMBE, FINI }
const T := 8.0  ## Côté d'une dalle.
const EP := 1.6
const DELAI := 4.0  ## Le temps de sortir de dessous.
const GRAVITE := 13.0
const CYCLE := 17.0  ## Un aller-retour d'ascenseur.

var ville: Node  ## La VilleGrise.
var num := 1
var y := 24.0
var x0 := 0.0
var z0 := 0.0  ## Bord sud ; les rangées avancent vers le nord.
var nx := 0
var nz := 0
var coul := Color(0.72, 0.74, 0.78)
var etat := Etat.TIENT
var piliers: Array[Batiment] = []
var rampe := {}  ## x0, x1, z0 (bas), z1 (haut), y0, y1
var ascenseurs: Array[Dictionary] = []  ## {corps, bas, phase}
var descente := 0.0  ## De combien il est déjà tombé.
var dalles_total := 0
var dalles_restantes := 0
var _vivantes := PackedByteArray()
var _usure := PackedByteArray()
var _armee := PackedByteArray()  ## Sous un pilier, la dalle est en fadamantium.
var _dalles := MultiMesh.new()
var _neons := MultiMesh.new()
var _t := 0.0
var _v := 0.0
var _angle := 0.0
var _axe := Vector3.RIGHT
var _passagers: Array[Dictionary] = []


func prepare(n: int, haut: float, cx: float, cz: float, colonnes: int, rangees: int, teinte: Color) -> Etage:
	num = n
	y = haut
	nx = colonnes
	nz = rangees
	x0 = cx - nx * T * 0.5
	z0 = cz + nz * T * 0.5
	coul = teinte
	_vivantes.resize(nx * nz)
	_vivantes.fill(1)
	_usure.resize(nx * nz)
	_armee.resize(nx * nz)
	return self


## Un puits : des dalles qui n'ont jamais existé.
func troue(i0: int, j0: int, li: int, lj: int) -> void:
	for i in range(i0, i0 + li):
		for j in range(j0, j0 + lj):
			_vivantes[j * nx + i] = 0


func milieu() -> Vector3:
	return Vector3(x0 + nx * T * 0.5, y, z0 - nz * T * 0.5)


func haut() -> float:
	return y - descente


func tient() -> bool:
	return etat == Etat.TIENT or etat == Etat.GRONDE


func _place(k: int) -> Vector3:
	return Vector3(x0 + (k % nx + 0.5) * T, y - EP * 0.5, z0 - (k / nx + 0.5) * T)


func _case(x: float, z: float) -> int:
	var i := floori((x - x0) / T)
	var j := floori((z0 - z) / T)
	return j * nx + i if i >= 0 and j >= 0 and i < nx and j < nz else -1


func porte(x: float, z: float) -> bool:
	var k := _case(x, z)
	return etat != Etat.FINI and k >= 0 and _vivantes[k] == 1


func dedans(x: float, z: float) -> bool:
	return _case(x, z) >= 0


## Hauteur de ce qui porte au point p, s'il est au-dessus : plancher, rampe ou ascenseur. -INF sinon.
func appui(p: Vector3) -> float:
	if etat == Etat.FINI:
		return -INF
	var mieux := -INF
	var lim := p.y + 1.2
	if haut() <= lim and porte(p.x, p.z):
		mieux = haut()
	if not rampe.is_empty() and p.x > rampe.x0 and p.x < rampe.x1 and p.z < rampe.z0 and p.z > rampe.palier:
		var h: float = lerpf(rampe.y0, rampe.y1, clampf((rampe.z0 - p.z) / (rampe.z0 - rampe.z1), 0.0, 1.0)) - descente
		if h <= lim:
			mieux = maxf(mieux, h)
	for a in ascenseurs:
		var c: Vector3 = a.corps.global_position
		if absf(p.x - c.x) < 3.0 and absf(p.z - c.z) < 3.0 and c.y <= lim:
			mieux = maxf(mieux, c.y)
	return mieux


## À appeler une fois les puits, la rampe et l'ascenseur décidés.
func construit() -> void:
	collision_layer = 1
	collision_mask = 0
	sync_to_physics = false
	var boite := BoxShape3D.new()
	boite.size = Vector3(T, EP, T)
	var nb := 0
	for k in nx * nz:
		var o := create_shape_owner(self)
		shape_owner_set_transform(o, Transform3D(Basis(), _place(k)))
		shape_owner_add_shape(o, boite)
		shape_owner_set_disabled(o, _vivantes[k] == 0)
		nb += _vivantes[k]
	dalles_total = nb
	dalles_restantes = nb
	var f := Formes.new()
	f.boite(Vector3(T, EP, T), Vector3.ZERO, Color(0.8, 0.8, 0.82))
	f.boite(Vector3(T - 0.24, 0.06, T - 0.24), Vector3(0, EP * 0.5 + 0.0, 0), Color.WHITE)
	for s: float in [-1.0, 1.0]:  # Les poutres du plafond d'en dessous.
		f.boite(Vector3(T, 0.35, 0.4), Vector3(0, -EP * 0.5 - 0.17, s * 2.4), Color(0.62, 0.64, 0.7))
	_monte_multi(_dalles, f.maillage(false), true)
	var g := Formes.new()
	g.boite(Vector3(4.6, 0.12, 0.5), Vector3(0, -EP * 0.5 - 0.06, 0), Color.WHITE)
	_monte_multi(_neons, g.maillage(false), false)
	var blanc := StandardMaterial3D.new()
	blanc.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	blanc.albedo_color = Color(0.95, 0.98, 1.0)
	(get_child(-1) as MultiMeshInstance3D).material_override = blanc
	for k in nx * nz:
		_montre(k)
	_garde_corps()
	if not rampe.is_empty():
		_pose_rampe()


func _monte_multi(mm: MultiMesh, m: Mesh, ombre: bool) -> void:
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = m
	mm.instance_count = nx * nz
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.material_override = Formes.materiau_sans_trait()
	if not ombre:
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)


func _montre(k: int) -> void:
	var t := Transform3D(Basis(), _place(k)) if _vivantes[k] else Transform3D(Basis.from_scale(Vector3.ZERO), _place(k))
	_dalles.set_instance_transform(k, t)
	var c := (Color(0.5, 0.53, 0.58) if absf(_place(k).x) < T * 0.75 else coul).darkened(0.05 * ((k % nx + k / nx) % 2) + 0.16 * _usure[k])
	_dalles.set_instance_color(k, Color(0.45, 0.5, 0.6) if _armee[k] else c)
	_neons.set_instance_transform(k, t if (k % nx + k / nx) % 2 else Transform3D(Basis.from_scale(Vector3.ZERO), _place(k)))
	_neons.set_instance_color(k, Color.WHITE)


## Une lisière claire tout autour : de loin, elle dessine les étages.
func _garde_corps() -> void:
	var f := Formes.new()
	var c := Color(0.9, 0.92, 0.95)
	var m := milieu()
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(nx * T + 0.6, EP + 0.5, 0.35), Vector3(m.x, y - EP * 0.5 - 0.15, m.z + s * (nz * T * 0.5 + 0.17)), c)
		f.boite(Vector3(0.35, EP + 0.5, nz * T), Vector3(m.x + s * (nx * T * 0.5 + 0.17), y - EP * 0.5 - 0.15, m.z), c)
	add_child(f.noeud())


func _solide(b: Shape3D, t: Transform3D) -> void:
	var o := create_shape_owner(self)
	shape_owner_set_transform(o, t)
	shape_owner_add_shape(o, b)


func _pose_rampe() -> void:
	var r := rampe
	var cx: float = (r.x0 + r.x1) * 0.5
	var large: float = r.x1 - r.x0
	var bas := Vector3(cx, r.y0, r.z0)
	var fin := Vector3(cx, r.y1, r.z1)
	var d := fin - bas
	var b := Basis.looking_at(d)
	var boite := BoxShape3D.new()
	boite.size = Vector3(large, 0.8, d.length() + 0.4)
	var t := Transform3D(b, (bas + fin) * 0.5 - b.y * 0.4)
	_solide(boite, t)
	var f := Formes.new()
	f.boite(boite.size, t.origin, Color(0.8, 0.82, 0.86), b.get_euler())
	for k in int(d.length() / 1.6):  # Des stries, comme un escalator en panne.
		f.boite(Vector3(large - 1.0, 0.05, 0.22), bas + d.normalized() * (k + 0.5) * 1.6, Color(0.5, 0.53, 0.58), b.get_euler())
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.3, 0.5, d.length()), (bas + fin) * 0.5 + Vector3(s * (large * 0.5 - 0.15), 0.2, 0), Color(0.93, 0.95, 0.97), b.get_euler())
	if r.palier < r.z1:
		var p := BoxShape3D.new()
		p.size = Vector3(large, 0.8, r.z1 - r.palier)
		var o := Vector3(cx, r.y1 - 0.4, (r.z1 + r.palier) * 0.5)
		_solide(p, Transform3D(Basis(), o))
		f.boite(p.size, o, Color(0.8, 0.82, 0.86))
	add_child(f.noeud())


func pose_ascenseur(x: float, z: float, bas: float) -> void:
	var ascenseur := AnimatableBody3D.new()
	ascenseurs.append({"corps": ascenseur, "bas": bas, "phase": 0.5 * ascenseurs.size()})
	ascenseur.collision_layer = 1
	ascenseur.collision_mask = 0
	ascenseur.sync_to_physics = false
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(5.8, 0.4, 5.8)
	c.shape = b
	c.position.y = -0.2
	ascenseur.add_child(c)
	var f := Formes.new().boite(b.size, Vector3(0, -0.2, 0), Color(0.9, 0.92, 0.95)) \
		.boite(Vector3(4.6, 0.05, 4.6), Vector3(0, 0.0, 0), Color(0.55, 0.58, 0.64))
	for k in 3:  # Trois chevrons : ça monte.
		for s: float in [-1.0, 1.0]:
			f.boite(Vector3(1.5, 0.05, 0.34), Vector3(s * 0.5, 0.03, 1.1 - k * 1.1), Color(0.95, 0.97, 1.0), Vector3(0, s * -0.6, 0))
	ascenseur.add_child(f.noeud())
	add_child(ascenseur)
	ascenseur.position = Vector3(x, bas, z)
	var g := Formes.new()
	for s: float in [-1.0, 1.0]:
		for t: float in [-1.0, 1.0]:
			g.boite(Vector3(0.35, y - bas, 0.35), Vector3(x + s * 3.1, (y + bas) * 0.5, z + t * 3.1), Color(0.6, 0.63, 0.7))
	for k in range(1, int((y - bas) / 6.0) + 1):  # Des cerceaux qui défilent pendant la montée.
		for s: float in [-1.0, 1.0]:
			g.boite(Vector3(0.25, 0.3, 6.2), Vector3(x + s * 3.1, bas + k * 6.0, z), Color(0.8, 0.83, 0.88))
	add_child(g.noeud())


func arme(x: float, z: float) -> void:
	for dx: float in [-4.6, 0.0, 4.6]:
		for dz: float in [-4.6, 0.0, 4.6]:
			var k := _case(x + dx, z + dz)
			if k >= 0:
				_armee[k] = 1


## Un choc énorme par en haut ou par en bas : les dalles se fendent, puis cèdent. Renvoie combien sont tombées.
func creve(p: Vector3, rayon: float, dun_coup: bool) -> int:
	if etat == Etat.FINI or absf(p.y - haut()) > 5.0:
		return 0
	var n := 0
	var trous := PackedVector3Array()
	for k in nx * nz:
		if _vivantes[k] == 0 or _armee[k]:
			continue
		var o := _place(k)
		var d := Vector2(maxf(absf(o.x - p.x) - T * 0.5, 0.0), maxf(absf(o.z - p.z) - T * 0.5, 0.0)).length()
		if d > rayon:
			continue
		_usure[k] += 1
		if dun_coup or _usure[k] >= 2:
			_vivantes[k] = 0
			dalles_restantes -= 1
			shape_owner_set_disabled(k, true)
			trous.append(o - Vector3.UP * descente)
			n += 1
		_montre(k)
	if n > 0:
		var vus := PackedVector3Array()
		for k in 14:
			vus.append(trous[k % trous.size()] + Vector3(randf_range(-3, 3), 0, randf_range(-3, 3)))
		ville.destruction.dalles(vus, coul)
		for b: Batiment in ville.batiments:
			if b.restants > 0 and absf(b.position.y - y) < 1.0:
				b.mine(func(x: float, z: float) -> bool: return not porte(x, z))
	return n


func casses() -> int:
	var n := 0
	for b in piliers:
		if b.detruit or b.restants == 0:
			n += 1
	return n


# --- La chute -------------------------------------------------------------------

func gronde() -> void:
	if etat != Etat.TIENT:
		return
	etat = Etat.GRONDE
	_t = 0.0
	Jeu.son("alarme", 0.0, 0.8)
	Jeu.son("casse", 4.0, 0.35)


func tombe(axe: Vector3) -> void:
	if not tient():
		return
	etat = Etat.TOMBE
	_t = 0.0
	_axe = axe
	if ville.heros.position.y < haut() - 1.0:  # Dessous, il ne doit pas être poussé dans le sol.
		collision_layer = 0
	for b: Batiment in ville.batiments:
		if b.restants > 0 and absf(b.position.y - y) < 1.0:
			_passagers.append({"b": b, "de": b.transform})
	for o: Objet in ville.objets:
		if not o._parti and absf(o.position.y - y) < 1.5:
			_passagers.append({"o": o, "de": o.transform})


## Il penche du côté des piliers cassés.
func _cote() -> Vector3:
	var vers := Vector3.ZERO
	for b in piliers:
		if b.detruit or b.restants == 0:
			vers += Vector3(b.position.x - milieu().x, 0, b.position.z - milieu().z)
	return Vector3.UP.cross(vers.normalized() if vers.length() > 1.0 else Vector3.FORWARD)


func _physics_process(dt: float) -> void:
	_t += dt
	match etat:
		Etat.GRONDE:
			_craque()
			if _t > DELAI:
				ville.lache(self, _cote())
		Etat.TOMBE:
			_v += GRAVITE * dt
			descente += _v * dt
			_angle = minf(0.09, 0.04 * _t * _t)
			var fond: float = ville.fond_pour(self)
			if haut() - EP <= fond:
				descente = y - EP - fond
				_ecrase(fond)
				return
			var c := milieu()
			transform = Transform3D(Basis(), c + Vector3.DOWN * descente) * Transform3D(Basis(_axe, _angle), Vector3.ZERO) * Transform3D(Basis(), -c)
			for p in _passagers:
				if p.has("b"):
					p.b.deplace(transform * p.de)
				elif is_instance_valid(p.o) and not p.o._parti:
					p.o.transform = transform * p.de
			return
	for a in ascenseurs:
		var u := fposmod(ville.horloge / CYCLE + num * 0.3 + a.phase, 1.0)
		var k := smoothstep(0.14, 0.5, u) - smoothstep(0.64, 1.0, u)
		var avant: float = a.corps.position.y
		a.corps.position.y = lerpf(a.bas + 0.25, y, k)
		if a.corps.position.y < avant:
			_degage(a.corps.global_position, dt)


## L'ascenseur descend : qui traîne dessous est poussé sur le côté, sinon il l'enfonce dans le sol.
func _degage(c: Vector3, dt: float) -> void:
	for o: Node3D in ville.ennemis + [ville.heros]:
		var d := o.position - c
		if absf(d.x) > 3.5 or absf(d.z) > 3.5 or d.y > -0.5 or d.y < -4.0:
			continue
		if absf(d.x) > absf(d.z):
			o.position.x += (1.0 if d.x > 0.0 else -1.0) * 12.0 * dt
		else:
			o.position.z += (1.0 if d.z > 0.0 else -1.0) * 12.0 * dt


## Avant de céder : poussière qui tombe du plafond, craquements, et zone rouge dessous.
func _craque() -> void:
	var m := milieu()
	var bas: float = ville.fond_pour(self)
	var demi := nz * T * 0.5
	ville.zones.couloir("etage%d" % num, Vector3(m.x, bas + 0.5, z0), 0.0, demi * 2.0, nx * T * 0.5, Zones.DANGER, _t / DELAI, 0.0, INF, 1.6)
	if Engine.get_physics_frames() % 9 == 0:
		var p := Vector3(m.x + randf_range(-0.5, 0.5) * nx * T, y - EP - 0.5, m.z + randf_range(-0.5, 0.5) * nz * T)
		ville.destruction.poussiere(p, 2.2, Color(0.8, 0.8, 0.82))
		ville.destruction.debris(p, coul, Vector3.DOWN * 4.0)
		ville.camera.secoue(0.25 + 0.3 * _t / DELAI)
	if Engine.get_physics_frames() % 40 == 0:
		Jeu.son("casse", 0.0, randf_range(0.35, 0.6))
		Jeu.vibre(60)


func _ecrase(fond: float) -> void:
	etat = Etat.FINI
	dalles_restantes = 0
	collision_layer = 0
	for k in nx * nz:
		shape_owner_set_disabled(k, true)
	var points := PackedVector3Array()
	for k in 60:
		points.append(Vector3(x0 + randf() * nx * T, fond + randf_range(1.0, 4.0), z0 - randf() * nz * T))
	ville.destruction.dalles(points, coul)
	for a in ascenseurs:
		a.corps.queue_free()
	ascenseurs.clear()
	ville.etage_ecrase(self, fond, _passagers)
	_passagers.clear()
	# Le reste du plancher disparaît dans la poussière, sans rester une image entière en l'air.
	for c in get_children():
		if c is Node3D:
			c.visible = false


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	return {"fini": etat == Etat.FINI, "descente": descente, "dalles": _vivantes, "usure": _usure}


func charge(d: Dictionary) -> void:
	_vivantes = d.dalles
	_usure = d.usure
	descente = d.descente
	dalles_restantes = _vivantes.count(1)
	for k in nx * nz:
		shape_owner_set_disabled(k, d.fini or _vivantes[k] == 0)
		_montre(k)
	if not d.fini:
		return
	etat = Etat.FINI
	dalles_restantes = 0
	collision_layer = 0
	for a in ascenseurs:
		a.corps.queue_free()
	ascenseurs.clear()
	for c in get_children():
		if c is Node3D:
			c.visible = false
