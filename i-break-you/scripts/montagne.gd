class_name Montagne
extends Node3D
## Le mont Bobo, à l'ouest du hameau : de larges plateaux reliés par des échelles, des cordes, des lianes,
## une grille et des corniches. Tout en haut, des bombes et le Caillou, qui dévale jusqu'au hameau.

const X0 := -130.0
const X1 := -65.0
const Z0 := -4.0  ## Bord sud.
const Z1 := -82.0
const PASSAGE := -40.0
const NEIGE := 28.0  ## Au-dessus, les plateaux sont blancs.
const PIERRE := Color(0.96, 0.8, 0.98)  ## Très clair : la face qu'on grimpe est à l'ombre.
const HERBE := Color(0.5, 0.82, 0.36)
const SOMMET := Vector3(-126, 36, -69)
const CAILLOU := Vector3(-123.6, 36, -70)
const RAYON := 2.5
const RETOUR := 60.0

## x de l'ouest à l'est, z du nord au sud, puis le haut.
const PLATEAUX := {
	"entree": [-96, -83, -58, -22, 5.0],
	"nord": [-96, -84, -72, -51, 8.8],
	"sud": [-96, -84, -28, -8, 10.0],
	"corniche1": [-96, -92.8, -71, -61.5, 12.2],
	"corniche2": [-96, -92.8, -62, -53, 15.4],
	"corniche3": [-96, -92.8, -53.5, -45.5, 18.3],
	"alpage": [-114, -96, -73, -7, 21.0],
	"creux": [-130, -114, -56, -42, 21.0],
	"replat": [-130, -114, -42, -12, 28.0],
	"epaule": [-130, -113, -76, -55, 29.0],
	"marche": [-121, -118, -75.5, -64, 32.6],
	"cime": [-130, -121, -77, -61, 36.0],
}

var monde: Monde
var caillou: RigidBody3D
var roule := -1.0  ## Temps depuis que le Caillou est parti, -1 s'il attend au sommet.
var sommet_atteint := false
var _corps := StaticBody3D.new()
var _drapeau: MeshInstance3D
var _attente := 0.0
var _immobile := 0.0
var _rng := RandomNumberGenerator.new()


static func dedans(p: Vector3) -> bool:
	return p.x < X1 and p.x > X0 - 1.5 and p.z < Z0 + 1.5 and p.z > Z1 - 1.5


func _ready() -> void:
	_rng.seed = 36
	_corps.collision_layer = 1
	_corps.collision_mask = 0
	add_child(_corps)
	for nom: String in PLATEAUX:
		var p: Array = PLATEAUX[nom]
		_roche(p[0], p[1], p[2], p[3], p[4])
	_troncs()
	_grimpettes()
	_pose_caillou()
	_pose_drapeau()


func _coul_haut(y: float) -> Color:
	return Color(0.86, 0.92, 1.0) if y >= NEIGE else HERBE


## Un gros bloc de roche : faces cabossées pour l'œil, boîte toute simple pour la physique.
func _roche(x0: float, x1: float, z0: float, z1: float, haut: float) -> void:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(x1 - x0, haut + 2.0, z1 - z0)
	c.shape = b
	c.position = Vector3((x0 + x1) * 0.5, haut * 0.5 - 1.0, (z0 + z1) * 0.5)
	_corps.add_child(c)
	var f := Formes.new()
	var coins := [Vector3(x1, 0, z1), Vector3(x1, 0, z0), Vector3(x0, 0, z0), Vector3(x0, 0, z1)]
	var bas := maxf(0.0, haut - 17.0)  # Le pied des hauts blocs est caché dans les autres.
	if x1 == -96.0 or x0 == -130.0:  # Ceux-là se voient d'en bas : on fait le tour de la montagne.
		bas = 0.0
	for k in 4:
		var a: Vector3 = coins[k]
		var d: Vector3 = coins[(k + 1) % 4] - a
		var nx := maxi(1, roundi(d.length() / 3.4))
		var ny := maxi(1, roundi((haut - bas) / 2.9))
		var dehors := Vector3(-d.z, 0, d.x).normalized()
		var pts: Array[PackedVector3Array] = []
		for j in ny + 1:
			var rang := PackedVector3Array()
			for i in nx + 1:
				var p := a + d * i / nx + Vector3.UP * lerpf(bas, haut, float(j) / ny)
				if i > 0 and i < nx and j < ny:  # Le bord du haut reste droit : c'est lui qu'on attrape.
					p += -dehors * _rng.randf_range(0.0, 0.34) + d.normalized() * _rng.randf_range(-0.8, 0.8)
					if j > 0:
						p.y += _rng.randf_range(-0.7, 0.7)
				rang.append(p)
			pts.append(rang)
		for j in ny:
			for i in nx:
				var q := [pts[j][i], pts[j][i + 1], pts[j + 1][i + 1], pts[j + 1][i]]
				var teinte := PIERRE.lerp(Color(1.0, 0.78, 0.76), 0.5 * _rng.randf()).darkened(0.1 * _rng.randf() + 0.1 * float((j + 1) % 2))
				f.triangle(q[0], q[3], q[2], teinte)
				f.triangle(q[0], q[2], q[1], teinte.darkened(0.05))
	var ht := _coul_haut(haut)
	f.triangle(Vector3(x0, haut, z0), Vector3(x1, haut, z0), Vector3(x1, haut, z1), ht)
	f.triangle(Vector3(x0, haut, z0), Vector3(x1, haut, z1), Vector3(x0, haut, z1), ht)
	add_child(f.noeud(false))
	# Le rebord : un bourrelet clair et continu, avec des coulures. Clair = ça s'attrape.
	var g := Formes.new()
	var vif := ht.lightened(0.45)
	for k in 4:
		var a: Vector3 = coins[k]
		var d: Vector3 = coins[(k + 1) % 4] - a
		var dehors := Vector3(-d.z, 0, d.x).normalized()
		var l := d.length()
		var cap := atan2(d.x, d.z)
		g.boite(Vector3(0.36, 0.3, l + 0.2), a + d * 0.5 + Vector3.UP * (haut - 0.13) - dehors * 0.06, vif, Vector3(0, cap, 0))
		var i := _rng.randf_range(0.6, 2.0)
		while i < l - 0.8:
			var t := _rng.randf_range(0.35, 0.95)
			g.boite(Vector3(0.2, t, _rng.randf_range(0.5, 1.2)), a + d.normalized() * i + Vector3.UP * (haut - 0.2 - t * 0.5) + dehors * 0.02, vif.darkened(0.06), Vector3(0, cap, 0))
			i += _rng.randf_range(1.6, 3.6)
	add_child(g.noeud())


## De vieux troncs qui dépassent de la paroi, pour tenir les cordes.
func _troncs() -> void:
	var f := Formes.new()
	var bois := Color(0.62, 0.4, 0.3)
	for z: float in [-45.5, -33.5]:
		f.cylindre(0.55, 0.34, 9.0, Vector3(-92.6, 21.3, z), bois, Vector3(0, 0, -PI / 2 + 0.1), 7)
		f.cylindre(0.2, 0.08, 1.8, Vector3(-91.0, 22.4, z + 0.3), bois, Vector3(0.4, 0, -0.5), 5)
		f.boule(Vector3(0.8, 0.5, 0.8), Vector3(-90.3, 23.2, z + 0.6), Color(0.36, 0.72, 0.34), 7, 4)
	# Un grand arbre mort au fond du creux.
	f.cylindre(1.1, 0.6, 20.0, Vector3(-128, 30.5, -48.8), bois, Vector3(0, 0, -0.05), 8)
	f.cylindre(0.55, 0.3, 10.0, Vector3(-123.2, 40.6, -48.8), bois, Vector3(0, 0, -PI / 2 + 0.1), 7)
	f.cylindre(0.3, 0.1, 4.0, Vector3(-128.2, 42.0, -47.6), bois, Vector3(0.6, 0, 0.3), 6)
	f.cylindre(0.3, 0.1, 3.0, Vector3(-127.6, 38.0, -50.4), bois, Vector3(-1.0, 0, 0), 6)
	add_child(f.noeud())


func _grimpettes() -> void:
	var p := monde.prises
	var est := Vector3.RIGHT
	p.ajoute(Prises.Type.ECHELLE, Vector3(-83, 0, PASSAGE), est, 2.4, 5.0)
	# Le long de la paroi : les cordes, vers le sud, puis deux rideaux de lianes.
	p.corde(Vector3(-89.5, 21.4, -45.5), 10.6)
	p.corde(Vector3(-89.5, 21.4, -33.5), 10.6)
	p.ajoute(Prises.Type.LIANE, Vector3(-96, 10.2, -23.4), est, 5.0, 6.6, false)
	p.ajoute(Prises.Type.LIANE, Vector3(-96, 13.0, -14.6), est, 6.6, 8.0)
	# Dans l'alpage : la grille de NORMA, puis une corde au-dessus du creux.
	p.ajoute(Prises.Type.GRILLE, Vector3(-114, 21, -27), est, 8.0, 7.0)
	p.corde(Vector3(-119.5, 40.7, -48.8), 10.4)
	# Au nord, par derrière : une échelle pour ceux que les cordes agacent.
	p.ajoute(Prises.Type.ECHELLE, Vector3(-113, 21, -66), est, 2.4, 8.0)


## Panneaux, sapins, caisses, gardiens et bombes : une fois que tout le reste du monde est là.
func meuble() -> void:
	monde._objet("agglo", -61.0, PASSAGE + 5.0, PI / 2).ecris("Altitude : trop haut", "MONT BOBO")
	monde._objet("interdit", -79.5, PASSAGE + 4.5, PI / 2).ecris("NORMA\nEscalade interdite. Et dangereuse. Et haute.")
	_en_haut("danger", Vector3(-119.5, 29, -58.5), PI / 2).ecris("CHUTE DE CAILLOU\nIl n'y en a qu'un.")
	for p: Vector3 in [Vector3(-93, 8.8, -69), Vector3(-93, 10, -10.5), Vector3(-86, 10, -10), Vector3(-110, 21, -11), Vector3(-104, 21, -10),
			Vector3(-111, 21, -42), Vector3(-99, 21, -70), Vector3(-126, 28, -15), Vector3(-119, 28, -14), Vector3(-127, 28, -38)]:
		_en_haut("sapin", p, _rng.randf() * TAU)
	for p: Vector3 in [Vector3(-108, 21, -20), Vector3(-109.6, 21, -20.6), Vector3(-108.6, 21, -35), Vector3(-90, 5, -53 + 3.5)]:
		_en_haut("caisse", p, _rng.randf())
	_en_haut("sacs", Vector3(-105, 21, -27), PI / 2)
	for z: float in [-22.0, -33.0]:
		monde.ajoute_ennemi(Vector3(-109, 21.1, z), 0)
	for p: Vector3 in [Vector3(-90, 8.8, -66), Vector3(-104, 21, -14), Vector3(-127, 36, -74), Vector3(-127, 36, -64)]:
		monde.bombes.pose(p, true)


func _en_haut(quoi: String, p: Vector3, rot: float) -> Objet:
	var o := monde._objet(quoi, p.x, p.z, rot)
	o.position.y = p.y
	return o


func _pose_drapeau() -> void:
	var f := Formes.new()
	f.cylindre(0.08, 0.08, 4.2, Vector3(0, 2.1, 0), Color(0.9, 0.9, 0.95), Vector3.ZERO, 6)
	f.boite(Vector3(1.9, 1.15, 0.06), Vector3(1.0, 3.5, 0), Color(0.95, 0.15, 0.25))
	f.boite(Vector3(0.7, 0.5, 0.08), Vector3(0.95, 3.2, 0), Color(1, 0.98, 0.93))
	_drapeau = f.noeud()
	_drapeau.position = Vector3(-128.6, 36, -69)
	_drapeau.rotation.y = 0.5
	_drapeau.scale = Vector3(1, 0.35, 1)
	add_child(_drapeau)


func _pose_caillou() -> void:
	caillou = RigidBody3D.new()
	caillou.collision_layer = 1
	caillou.collision_mask = 1
	caillou.mass = 900.0
	caillou.freeze = true
	caillou.continuous_cd = true
	var m := PhysicsMaterial.new()
	m.bounce = 0.25
	m.friction = 0.9
	caillou.physics_material_override = m
	var c := CollisionShape3D.new()
	var s := SphereShape3D.new()
	s.radius = RAYON
	c.shape = s
	caillou.add_child(c)
	var f := Formes.new().boule(Vector3.ONE * RAYON * 1.04, Vector3.ZERO, Color(0.78, 0.66, 0.72), 9, 6)
	for k in 7:
		var a := Vector3.UP.rotated(Vector3.RIGHT, k * 0.9).rotated(Vector3.UP, k * 2.4)
		f.boule(Vector3.ONE * RAYON * 0.42, a * RAYON * 0.72, Color(0.7, 0.58, 0.68), 6, 4)
	# Il a une tête à rouler loin.
	for x: float in [-0.62, 0.62]:
		f.boule(Vector3(0.42, 0.55, 0.3), Vector3(x, 0.5, RAYON * 0.96), Color.WHITE, 8, 5)
		f.boule(Vector3(0.18, 0.24, 0.2), Vector3(x + 0.08, 0.42, RAYON * 1.06), Color(0.1, 0.08, 0.14), 6, 4)
	f.boite(Vector3(1.0, 0.16, 0.2), Vector3(0, -0.5, RAYON * 1.0), Color(0.24, 0.12, 0.2), Vector3(0, 0, 0.12))
	caillou.add_child(f.noeud())
	caillou.position = CAILLOU + Vector3.UP * RAYON
	caillou.rotation.y = PI / 2
	add_child(caillou)


## Un coup, une explosion : si le Caillou est touché, il part.
func frappe(centre: Vector3, rayon: float, elan: Vector3) -> int:
	if caillou == null or centre.distance_to(caillou.position) > rayon + RAYON:
		return 0
	var plat := Vector3(elan.x, 0, elan.z)
	if roule < 0.0:
		roule = 0.0
		_immobile = 0.0
		caillou.freeze = false
		var vers := _vers_hameau()
		if plat.length() > 1.0:  # Il suit un peu le coup, mais la pente décide.
			vers = (vers * 1.6 + plat.normalized()).normalized()
			if vers.x < 0.5:
				vers = _vers_hameau()
		caillou.linear_velocity = vers * 13.0 + Vector3.UP * 3.0
		monde.gagne_xp(60)
		monde.destruction.texte(caillou.position + Vector3.UP * 4.0, ["OUPS.", "ÇA ROULE !", "ATTENTION EN BAS !"].pick_random(), Color(1, 0.8, 0.3), 2.0)
		Jeu.son("sol", -2.0, 1.3)
		Jeu.vibre(120)
	elif plat.length() > 1.0:
		caillou.linear_velocity += plat.normalized() * 9.0 + Vector3.UP * 3.0
	return 1


## Vers la première maison encore debout.
func _vers_hameau() -> Vector3:
	var but := Vector3(-13, 0, PASSAGE)
	for k in 6:
		var b := monde.batiments[k]
		if not b.detruit and b.position.x < 0.0:
			but = b.position
	var d := but - caillou.position
	return Vector3(d.x, 0, d.z).normalized()


func _physics_process(dt: float) -> void:
	var h := monde.heros
	if not sommet_atteint and h.is_on_floor() and h.position.y > SOMMET.y - 0.3 and dedans(h.position):
		_sommet()
	if caillou == null:
		_attente -= dt
		if _attente <= 0.0:
			roule = -1.0
			_pose_caillou()
			caillou.scale = Vector3.ONE
		return
	if roule < 0.0:
		return
	roule += dt
	var v := caillou.linear_velocity
	var plat := Vector3(v.x, 0, v.z)
	var p := caillou.position
	if roule < 11.0 and p.x < 6.0 and plat.length() < 17.0:  # Il garde son élan jusqu'au hameau.
		caillou.apply_central_force(_vers_hameau() * 900.0 * 15.0)
	if p.distance_to(h.position + Vector3.UP) < RAYON + 1.0 and v.length() > 7.0 and roule > 0.6 and h._bouscule <= 0.0 and not h.intouchable():
		h.blesse(22.0, false)
		h.projette(v.normalized() * 11.0 + Vector3.UP * 8.0)
	if Engine.get_physics_frames() % 4 == 0 and v.length() > 3.0:
		if monde.frappe_zone(p, RAYON + 0.9, 46.0, v * 0.7, false) > 0:
			monde.secousse(p, 0.5)
			Jeu.son("baffe", 0.0, 0.6)
			caillou.linear_velocity = v * 0.97
		elif p.y < RAYON + 1.0 or Engine.get_physics_frames() % 12 == 0:
			monde.destruction.poussiere(p - Vector3.UP * RAYON * 0.8, 1.6, Color(0.88, 0.8, 0.72))
	_immobile = _immobile + dt if v.length() < 1.5 else 0.0
	if _immobile > 0.8 or roule > 16.0 or p.y < -5.0:
		_brise()


func _brise() -> void:
	var p := caillou.position
	for k in 14:
		monde.destruction.debris(p + Vector3(randf_range(-1.6, 1.6), randf_range(-1, 1.6), randf_range(-1.6, 1.6)), PIERRE, Vector3.UP * 4.0)
	monde.destruction.poussiere(p, 3.0, Color(0.88, 0.8, 0.72))
	monde.destruction.texte(p + Vector3.UP * 3.0, "CROC !", Color(0.9, 0.8, 1.0), 1.6)
	Jeu.son("casse", 2.0, 0.6)
	caillou.queue_free()
	caillou = null
	_attente = RETOUR


func _sommet() -> void:
	sommet_atteint = true
	monde.gagne_xp(200)
	monde.message.emit("Sommet du mont Bobo ! Le Caillou a l'air mal fixé…")
	monde.destruction.texte(_drapeau.position + Vector3.UP * 5.0, "TOUT EN HAUT !", Color(1, 0.85, 0.3), 2.2)
	Jeu.son("niveau", -2.0, 1.2)
	create_tween().tween_property(_drapeau, "scale", Vector3.ONE, 0.9).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


## Il était déjà monté : le drapeau reste levé.
func charge(atteint: bool) -> void:
	sommet_atteint = atteint
	if atteint:
		_drapeau.scale = Vector3.ONE
