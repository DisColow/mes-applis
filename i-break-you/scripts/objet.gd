class_name Objet
extends RigidBody3D
## Abri, arbre, caisse, clôture, voiture, lampadaire : immobile jusqu'à la première baffe.

var pv := 1.0
var xp := 2
var fragile := true  ## Éclate en débris ; sinon, s'envole en entier.
var couleur := Color(0.85, 0.6, 0.34)
var rayon := 0.8  ## Encombrement, pour la planche volante.
var frein := 0.96  ## Part de vitesse que garde la planche quand elle le percute.
var solidite := 8.0  ## Ce qu'il supporte des tirs ennemis (une balle vaut 1).
var abri := false  ## Solide : on ne passe pas au travers, on se cache derrière.
var _solidite_max := 8.0
var _parti := false
var _age := 0.0


static func maillage_arbre(quoi: String) -> ArrayMesh:
	return _arbre(Formes.new(), quoi).maillage()


static func _arbre(f: Formes, quoi: String) -> Formes:
	f.cylindre(0.24, 0.16, 1.6, Vector3(0, 0.8, 0), Color(0.62, 0.34, 0.24), Vector3.ZERO, 6)
	if quoi == "sapin":
		for k in 3:
			f.cylindre(1.35 - k * 0.35, 0.05, 1.5, Vector3(0, 1.9 + k * 0.85, 0), Color(0.1, 0.56, 0.47).lightened(k * 0.06), Vector3(0, k * 0.5, 0), 7)
	else:
		f.boule(Vector3(1.3, 1.1, 1.25), Vector3(0, 2.6, 0), Color(1.0, 0.66, 0.2), 7, 4)
		f.boule(Vector3(0.8, 0.75, 0.85), Vector3(0.6, 3.3, 0.2), Color(1.0, 0.76, 0.28), 6, 3)
	return f


static func cree(quoi: String) -> Objet:
	var o := Objet.new()
	var f := Formes.new()
	var t := Vector3.ONE
	match quoi:
		"caisse":
			t = Vector3(1.1, 1.1, 1.1)
			f.boite(t, Vector3(0, 0.55, 0), o.couleur)
			for y: float in [0.1, 1.0]:
				f.boite(Vector3(1.18, 0.16, 1.18), Vector3(0, y, 0), o.couleur.darkened(0.25))
			o.xp = 4
		"cloture":
			t = Vector3(2.4, 1.1, 0.2)
			for x: float in [-1.0, -0.33, 0.33, 1.0]:
				f.boite(Vector3(0.18, 1.1, 0.1), Vector3(x, 0.55, 0), Color(0.93, 0.9, 0.82))
			for y: float in [0.35, 0.8]:
				f.boite(Vector3(2.4, 0.13, 0.07), Vector3(0, y, 0.05), Color(0.85, 0.8, 0.7))
			o.couleur = Color(0.93, 0.9, 0.82)
			o.rayon = 1.1
		"botte":
			t = Vector3(1.6, 1.6, 1.4)
			o.couleur = Color(0.93, 0.78, 0.38)
			f.cylindre(0.85, 0.85, 1.4, Vector3(0, 0.85, 0), o.couleur, Vector3(PI / 2, 0, 0), 9)
			f.cylindre(0.45, 0.45, 1.44, Vector3(0, 0.85, 0), o.couleur.darkened(0.15), Vector3(PI / 2, 0, 0), 9)
		"arbre", "sapin":
			t = Vector3(0.8, 3.4, 0.8)
			_arbre(f, quoi)
			o.rayon = 0.35
			o.frein = 0.5
			o.fragile = false
			o.pv = 2.0
			o.xp = 3
		"voiture":
			t = Vector3(1.8, 1.4, 3.6)
			var c: Color = [Color(0.85, 0.3, 0.25), Color(0.25, 0.55, 0.8), Color(0.95, 0.8, 0.3), Color(0.9, 0.9, 0.9)].pick_random()
			f.boite(Vector3(1.8, 0.65, 3.6), Vector3(0, 0.65, 0), c)
			f.boite(Vector3(1.5, 0.6, 1.8), Vector3(0, 1.2, 0.15), Color(0.55, 0.88, 1.0))
			f.boite(Vector3(1.55, 0.12, 1.7), Vector3(0, 1.52, 0.15), c)
			for x: float in [-0.85, 0.85]:
				f.boite(Vector3(0.4, 0.2, 0.05), Vector3(x * 0.7, 0.7, -1.82), Color(1, 0.95, 0.7))
				for z: float in [-1.15, 1.15]:
					f.cylindre(0.36, 0.36, 0.25, Vector3(x, 0.36, z), Color(0.13, 0.13, 0.15), Vector3(0, 0, PI / 2), 8)
			o.fragile = false
			o.rayon = 1.7
			o.frein = 0.7
			o.pv = 4.0
			o.solidite = 40.0
			o.xp = 12
		"lampadaire":
			t = Vector3(0.3, 4.6, 0.3)
			f.cylindre(0.12, 0.08, 4.6, Vector3(0, 2.3, 0), Color(0.3, 0.33, 0.4), Vector3.ZERO, 6)
			f.boite(Vector3(0.25, 0.15, 1.1), Vector3(0, 4.55, -0.4), Color(0.3, 0.33, 0.4))
			f.boite(Vector3(0.2, 0.08, 0.5), Vector3(0, 4.45, -0.6), Color(1, 0.92, 0.6))
			o.fragile = false
			o.rayon = 0.3
			o.frein = 0.85
			o.pv = 3.0
			o.xp = 5
		"barriere":  # Béton, avec les couleurs de NORMA.
			t = Vector3(3.4, 1.55, 0.75)
			o.couleur = Color(0.78, 0.78, 0.8)
			f.boite(Vector3(3.4, 0.45, 1.1), Vector3(0, 0.22, 0), o.couleur.darkened(0.12))
			f.boite(Vector3(3.3, 1.2, 0.6), Vector3(0, 0.95, 0), o.couleur)
			for x: float in [-1.2, -0.4, 0.4, 1.2]:
				f.boite(Vector3(0.42, 0.34, 0.64), Vector3(x, 1.2, 0), Color(0.95, 0.5, 0.15), Vector3(0, 0, 0.35))
			o.rayon = 1.6
			o.frein = 0.6
			o.pv = 3.0
			o.solidite = 34.0
			o.abri = true
		"sacs":
			t = Vector3(3.2, 1.5, 1.0)
			o.couleur = Color(0.8, 0.7, 0.48)
			for y in 4:
				for x in 4 - y % 2:
					f.boule(Vector3(0.52, 0.27, 0.5), Vector3(-1.2 + x * 0.8 + (y % 2) * 0.4, 0.22 + y * 0.38, 0), o.couleur.darkened(0.05 * ((x + y) % 3)), 7, 4)
			o.rayon = 1.5
			o.frein = 0.7
			o.pv = 2.0
			o.solidite = 26.0
			o.abri = true
		"benne":
			t = Vector3(3.6, 2.1, 1.9)
			o.couleur = Color(0.24, 0.5, 0.42)
			f.boite(Vector3(3.6, 1.7, 1.8), Vector3(0, 1.05, 0), o.couleur)
			f.boite(Vector3(3.8, 0.2, 2.0), Vector3(0, 1.95, 0), o.couleur.darkened(0.25))
			for x: float in [-1.3, -0.45, 0.45, 1.3]:
				f.boite(Vector3(0.16, 1.5, 1.94), Vector3(x, 1.0, 0), o.couleur.lightened(0.12))
			f.boite(Vector3(1.9, 0.5, 1.9), Vector3(0.1, 2.05, 0), Color(0.6, 0.55, 0.5), Vector3(0.1, 0.3, 0.12))
			o.rayon = 1.9
			o.frein = 0.5
			o.pv = 6.0
			o.solidite = 70.0
			o.abri = true
		"panneau":
			t = Vector3(2.6, 2.2, 0.2)
			f.cylindre(0.08, 0.08, 1.6, Vector3(0, 0.8, 0), Color(0.4, 0.4, 0.45))
			f.boite(Vector3(3.4, 1.3, 0.12), Vector3(0, 2.0, 0), Color(0.93, 0.92, 0.86))
			o.couleur = Color(0.93, 0.92, 0.86)
	o.add_child(f.noeud())
	var s := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = t
	s.shape = b
	s.position.y = t.y * 0.5
	o.add_child(s)
	return o


func _ready() -> void:
	mass = 12.0
	collision_layer = 32 | 256 if abri else 32  # 256 : les abris, seuls à barrer le passage.
	_solidite_max = solidite
	collision_mask = 1 | 2
	freeze = true


func ecris(texte: String) -> void:
	for s: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = texte
		l.font = load("res://polices/LilitaOne.ttf")
		l.font_size = 40
		l.outline_size = 0
		l.modulate = Color(0.16, 0.18, 0.28)
		l.pixel_size = 0.0075
		l.position = Vector3(0, 2.0, 0.07 * s)
		l.rotation.y = 0.0 if s > 0.0 else PI
		add_child(l)


func encaisse(degats: float, impulsion: Vector3, monde: Monde) -> bool:
	if not _parti:
		pv -= degats
		if pv > 0.0:
			return true
		_parti = true
		monde.gagne_xp(xp)
		if fragile:
			for k in 6:
				monde.destruction.debris(global_position + Vector3(randf_range(-0.6, 0.6), randf_range(0.2, 1.4), randf_range(-0.6, 0.6)), couleur, impulsion * 0.6)
			Jeu.son("casse", -6.0, 1.5)
			monde.objets.erase(self)
			queue_free()
			return true
		freeze = false
		collision_layer = 32
		monde.objets_partis.append(self)
	linear_velocity = impulsion * randf_range(0.9, 1.3) + Vector3.UP * (3.0 + impulsion.length() * 0.35)
	angular_velocity = Vector3(randf_range(-5, 5), randf_range(-4, 4), randf_range(-5, 5))
	return true


## Un tir ennemi l'abîme : il noircit, penche, puis cède.
func use(degats: float, elan: Vector3, monde: Monde) -> void:
	if _parti:
		return
	solidite -= degats
	if solidite <= 0.0:
		if abri:
			for k in 8:
				monde.destruction.debris(global_position + Vector3(randf_range(-1.4, 1.4), randf_range(0.2, 1.6), randf_range(-0.5, 0.5)), couleur, elan * 0.5)
			monde.destruction.texte(global_position + Vector3.UP * 2.4, "CRAC !", Color(1, 0.8, 0.4), 1.2)
		encaisse(999.0, elan, monde)
		return
	if abri:
		var u := 1.0 - solidite / _solidite_max
		get_child(0).rotation = Vector3(0.12 * u * sin(solidite * 1.7), 0, 0.09 * u)
		get_child(0).scale = Vector3(1.0, 1.0 - 0.12 * u, 1.0)


func vieillit(dt: float) -> bool:
	_age += dt
	return _age > 9.0
