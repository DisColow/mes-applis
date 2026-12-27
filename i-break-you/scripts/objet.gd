class_name Objet
extends RigidBody3D
## Abri, arbre, caisse, clôture, voiture, lampadaire : immobile jusqu'à la première baffe.
## Ceux qui viennent de modeles.gd perdent leurs vraies pièces : une portière, une roue, des planches.

var pv := 1.0
var xp := 2
var fragile := true  ## Éclate en débris ; sinon, s'envole en entier.
var couleur := Color(0.85, 0.6, 0.34)
var rayon := 0.8  ## Encombrement, pour la planche volante.
var frein := 0.96  ## Part de vitesse que garde la planche quand elle le percute.
var solidite := 8.0  ## Ce qu'il supporte des tirs ennemis (une balle vaut 1).
var abri := false  ## Solide : on ne passe pas au travers, on se cache derrière.
var explosif := false  ## Un coup l'allume au lieu de le casser (voir explosions.gd).
var vehicule := false
var modele := ""  ## Son nom dans Modeles ; vide s'il est dessiné ici.
var teinte := Color.WHITE
var perdues: Array[String] = []  ## Les pièces déjà arrachées.
var _bosse: Tween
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
			o.xp = 4
		"explosif":
			t = Vector3(1.25, 1.25, 1.25)
			o.couleur = Color(0.95, 0.2, 0.16)
			f.boite(t, Vector3(0, 0.63, 0), o.couleur)
			var noir := Color(0.13, 0.11, 0.17)
			for y: float in [0.1, 1.16]:
				f.boite(Vector3(1.34, 0.17, 1.34), Vector3(0, y, 0), Color(1.0, 0.8, 0.2))
			for k in 4:  # Une bombe dessinée sur chaque face.
				var b := Basis(Vector3.UP, k * PI / 2)
				f.boite(Vector3(0.74, 0.74, 0.04), b * Vector3(0, 0.63, 0.63), Color(1.0, 0.97, 0.9), Vector3(0, k * PI / 2, 0))
				f.boule(Vector3(0.24, 0.24, 0.24), b * Vector3(-0.03, 0.58, 0.52), noir, 8, 5)
				f.boite(Vector3(0.09, 0.2, 0.05), b * Vector3(0.15, 0.82, 0.66), noir, Vector3(0, k * PI / 2, 0))
			f.cylindre(0.05, 0.05, 0.4, Vector3(0.1, 1.42, 0), noir, Vector3(0, 0, -0.4), 5)
			f.boule(Vector3(0.12, 0.12, 0.12), Vector3(0.19, 1.63, 0), Color(1.0, 0.75, 0.2), 6, 3)
			o.explosif = true
			o.solidite = 4.0
			o.xp = 6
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
		"citadine", "tacot", "fourgon":
			t = {"citadine": Vector3(1.85, 1.55, 3.6), "tacot": Vector3(1.9, 1.75, 4.1), "fourgon": Vector3(1.95, 2.3, 4.6)}[quoi]
			o.vehicule = true
			o.fragile = false
			o.rayon = {"citadine": 1.7, "tacot": 1.9, "fourgon": 2.1}[quoi]
			o.frein = 0.55 if quoi == "fourgon" else 0.7
			o.pv = 6.0 if quoi == "fourgon" else 4.0
			o.solidite = 60.0 if quoi == "fourgon" else 40.0
			o.xp = 16 if quoi == "fourgon" else 12
		"lampadaire":
			t = Vector3(0.3, 4.6, 0.3)
			o.fragile = false
			o.rayon = 0.3
			o.frein = 0.85
			o.pv = 3.0
			o.xp = 5
		"barriere":  # Béton, avec les couleurs de NORMA.
			t = Vector3(3.4, 1.55, 0.75)
			o.couleur = Color(0.78, 0.78, 0.8)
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
			o.couleur = Color(0.6, 0.55, 0.5)
			o.rayon = 1.9
			o.frein = 0.5
			o.pv = 6.0
			o.solidite = 70.0
			o.abri = true
		"interdit", "danger", "agglo", "direction":
			t = Vector3(2.0, 2.9, 0.2)
			o.couleur = Color(0.96, 0.96, 0.98)
			_panneau(f, quoi)
			o.set_meta("panneau", quoi)
	if Modeles.a(quoi):
		o.modele = quoi
		o.teinte = Modeles.teinte(quoi)
		var n := MeshInstance3D.new()
		n.mesh = Modeles.maillage(quoi, o.teinte)
		o.add_child(n)
	else:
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


## Panneaux de signalisation à la française, sur poteau gris, avec un panonceau dessous.
static func _panneau(f: Formes, quoi: String) -> void:
	var gris := Color(0.66, 0.69, 0.76)
	var blanc := Color(0.97, 0.97, 0.99)
	var noir := Color(0.12, 0.11, 0.17)
	var rouge := Color(0.88, 0.12, 0.16)
	var debout := Vector3(PI / 2, 0, 0)
	f.lisse()
	for x: float in ([-0.95, 0.95] if quoi in ["agglo", "direction"] else [0.0]):
		f.cylindre(0.07, 0.07, 2.9, Vector3(x, 1.45, -0.09), gris)
	f.boite(Vector3(2.3, 0.62, 0.06), Vector3(0, 1.3, 0), noir)  # Panonceau : blanc, liseré noir.
	f.boite(Vector3(2.22, 0.54, 0.06), Vector3(0, 1.3, 0.012), blanc)
	match quoi:
		"interdit":  # Rond à couronne rouge, un marteau barré.
			f.cylindre(0.72, 0.72, 0.06, Vector3(0, 2.4, 0), rouge, debout, 16)
			f.cylindre(0.55, 0.55, 0.06, Vector3(0, 2.4, 0.014), blanc, debout, 16)
			f.boite(Vector3(0.1, 0.72, 0.03), Vector3(-0.02, 2.33, 0.045), noir, Vector3(0, 0, -0.5))
			f.boite(Vector3(0.46, 0.24, 0.03), Vector3(0.14, 2.62, 0.05), noir, Vector3(0, 0, -0.5))
			f.boite(Vector3(1.16, 0.12, 0.03), Vector3(0, 2.4, 0.07), rouge, Vector3(0, 0, -PI / 4))
		"danger":  # Triangle à bord rouge, point d'exclamation.
			for c: Array in [[0.92, rouge, 0.03], [0.6, blanc, 0.045], [0.92, gris, -0.03]]:
				var pts: Array[Vector3] = []
				for k in 3:
					var a := PI / 2 - k * TAU / 3.0  # Sens horaire vu de face.
					pts.append(Vector3(cos(a) * c[0], 2.2 + sin(a) * c[0], c[2]))
				if c[2] < 0.0:
					pts.reverse()
				f.triangle(pts[0], pts[1], pts[2], c[1])
			f.boite(Vector3(0.12, 0.42, 0.03), Vector3(0, 2.32, 0.05), noir)
			f.boite(Vector3(0.12, 0.12, 0.03), Vector3(0, 2.0, 0.05), noir)
		"agglo":  # Entrée d'agglomération : blanc à bord rouge.
			f.boite(Vector3(2.7, 0.95, 0.06), Vector3(0, 2.25, 0), rouge)
			f.boite(Vector3(2.5, 0.75, 0.06), Vector3(0, 2.25, 0.014), blanc)
		"direction":  # Flèche verte des grands axes, liseré blanc.
			var vert := Color(0.0, 0.5, 0.32)
			for c: Array in [[0.0, blanc, 0.0], [0.07, vert, 0.05]]:
				var e: float = c[0]
				var z: float = c[2]
				var pts := [Vector2(-1.6 + e, 1.85 + e), Vector2(-1.6 + e, 2.65 - e), Vector2(1.3 - e * 0.4, 2.65 - e), Vector2(1.75 - e * 1.5, 2.25), Vector2(1.3 - e * 0.4, 1.85 + e)]
				for k in range(1, 4):
					for face: float in [0.05 + z, -0.02]:
						var tri := [Vector3(pts[0].x, pts[0].y, face), Vector3(pts[k].x, pts[k].y, face), Vector3(pts[k + 1].x, pts[k + 1].y, face)]
						if face < 0.0:
							tri.reverse()
						f.triangle(tri[0], tri[1], tri[2], c[1] if face > 0.0 else gris)


## dessous : le panonceau ; dessus : le nom, sur les panneaux d'agglomération et de direction.
func ecris(dessous: String, dessus := "") -> void:
	var police := FontVariation.new()
	police.base_font = ThemeDB.fallback_font
	police.variation_embolden = 0.7
	for c: Array in [[dessous, 1.3, 2.05, 24.0], [dessus, 2.25, 2.3, 60.0]]:
		if c[0] == "":
			continue
		var l := Label3D.new()
		l.text = c[0]
		l.font = police
		l.font_size = 64
		l.outline_size = 0
		l.line_spacing = -10.0
		var large := police.get_multiline_string_size(c[0], HORIZONTAL_ALIGNMENT_CENTER, -1, 64).x
		l.pixel_size = minf(c[3] / 64.0 * 0.0085, c[2] / large)
		l.modulate = Color(0.12, 0.11, 0.17) if c[0] != "La Grande Plaine" else Color.WHITE
		l.position = Vector3(0, c[1], 0.12)
		add_child(l)


func encaisse(degats: float, impulsion: Vector3, monde: Monde) -> bool:
	if explosif:
		monde.explosions.allume(self, impulsion)
		return true
	if not _parti:
		pv -= degats
		if pv > 0.0:
			_abime(1, impulsion, monde)
			return true
		_parti = true
		monde.gagne_xp(xp)
		if fragile:
			_abime(99, impulsion, monde)
			for k in 2 if modele else 6:
				monde.destruction.debris(global_position + Vector3(randf_range(-0.6, 0.6), randf_range(0.2, 1.4), randf_range(-0.6, 0.6)), couleur, impulsion * 0.6)
			Jeu.son("casse", -6.0, 1.5)
			monde.objets.erase(self)
			queue_free()
			return true
		freeze = false
		collision_layer = 32
		monde.objets_partis.append(self)
		_abime(3 + int(minf(degats * 0.1, 5.0)), impulsion, monde)
	else:
		_abime(1, impulsion, monde)
	linear_velocity = impulsion * randf_range(0.9, 1.3) + Vector3.UP * (3.0 + impulsion.length() * 0.35)
	angular_velocity = Vector3(randf_range(-5, 5), randf_range(-4, 4), randf_range(-5, 5))
	return true


## Un tir ennemi l'abîme : il noircit, penche, puis cède.
func use(degats: float, elan: Vector3, monde: Monde) -> void:
	if _parti:
		return
	var avant := ceili(solidite * 4.0 / _solidite_max)
	solidite -= degats
	if vehicule and solidite > 0.0 and ceili(solidite * 4.0 / _solidite_max) < avant:
		_abime(1, elan, monde)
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


## Des pièces sautent, et la tôle se tasse un peu plus à chaque coup.
func _abime(combien: int, impulsion: Vector3, monde: Monde) -> void:
	if modele == "":
		return
	var restent := Modeles.pieces(modele).filter(func(p: String) -> bool: return p not in perdues and (fragile or p not in ["corps", "mat"]))
	restent.shuffle()
	var n := mini(combien, restent.size())
	var visuel: MeshInstance3D = get_child(0)
	for k in n:
		var nom: String = restent[k]
		var m := Modeles.piece(modele, nom, teinte)
		var place := visuel.global_transform
		var dehors := place * m.get_aabb().get_center() - place * Modeles.maillage(modele, teinte).get_aabb().get_center()
		dehors.y = maxf(dehors.y, 0.0)
		monde.epaves.lance(m, place, dehors.normalized() * randf_range(2.5, 6.0) + impulsion.limit_length(26.0) * randf_range(0.35, 0.75) + Vector3.UP * randf_range(3.0, 8.0))
		perdues.append(nom)
	if n == 0 or fragile:
		return
	visuel.mesh = Modeles.maillage(modele, teinte, perdues)
	Jeu.son("casse", -8.0, 1.4)
	if vehicule:
		if perdues.size() == n:
			monde.destruction.texte(global_position + Vector3.UP * 2.6, "POUET !", Color(1, 0.9, 0.4), 1.1)
		var tasse := Vector3(1.0 + 0.025 * minf(perdues.size(), 5), maxf(0.68, 1.0 - 0.055 * perdues.size()), 1.0)
		if _bosse:
			_bosse.kill()
		_bosse = create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
		_bosse.tween_property(visuel, "scale", tasse, 0.55).from(tasse * Vector3(1.12, 0.72, 1.06))


## Distance d'un coup à l'objet. Une voiture est longue : c'est sa tôle qui compte, pas son milieu.
func loin_de(p: Vector3) -> float:
	if not vehicule:
		return (global_position + Vector3.UP * 0.6).distance_to(p)
	var forme: CollisionShape3D = get_child(1)
	var demi := (forme.shape as BoxShape3D).size * 0.5
	var l := forme.global_transform.affine_inverse() * p
	return l.distance_to(l.clamp(-demi, demi)) + 0.6


func vieillit(dt: float) -> bool:
	_age += dt
	return _age > 9.0
