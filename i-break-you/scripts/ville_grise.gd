class_name VilleGrise
extends Monde
## Morneville, la ville grise de NORMA : la fadeur faite ville, sur quatre niveaux empilés.
## Chaque étage repose sur quatre piliers en fadamantium, un métal si fade que rien ne l'entame, sauf la couleur.
## Les couleurs confisquées sont rangées tout en haut. Il faut donc monter les chercher, redescendre, repeindre
## trois piliers sur quatre, et courir : l'étage tombe avec tout ce qu'il porte.

const HAUT := 24.0  ## Entre deux étages.
const MILIEU := Vector3(0, 0, -110)
const NORD := -200.0
const SUD := 12.0
const NOMS := [["REZ-DE-CHAUSSÉE", "Le Stock. Tout y est rangé, même les gens."], ["ÉTAGE 1", "Les Bureaux. Merci de soupirer en silence."],
	["ÉTAGE 2", "Les Logements. Un seul modèle, en gris."], ["ÉTAGE 3", "La Direction. Les couleurs sont sous clé."]]
const GRIS_NIVEAUX := [[Color("8d9299"), Color("a0a4a9"), Color("7f868f")], [Color("a9afb6"), Color("b9bdc1"), Color("9aa2ab")],
	[Color("b5b6b8"), Color("a6a8ab"), Color("c1c3c5")], [Color("cdd2d8"), Color("bcc4cd"), Color("dadde0")]]
const OMBRE := Color(0.5, 0.54, 0.78)  ## Les ombres du monde ordinaire (ombrages/encre.gdshaderinc).
const OMBRE_BASSE := Color(0.6, 0.46, 0.6)
const DEBOUT_FIN := 0.04  ## Sous cette part de la ville encore debout, elle est tombée.

var etages: Array[Etage] = []
var horloge := 0.0
var debout := 1.0  ## Part de la ville encore debout.
var salles := {}  ## Nom -> Batiment, pour les bâtiments où l'on entre.
var _blocs := 0
var _file: Array[Dictionary] = []  ## Bâtiments qui s'écrouleront d'ici une fraction de seconde.
var _vus := {}
var _tinte := 0.0
var _tinte_dit := 0.0
var _fadeur := 1.0
var _taches := MultiMesh.new()
var _tache := 0
var _ciel: ShaderMaterial
var _par_bombe := false
var _dit_couleur := false


func _init() -> void:
	sol.free()
	sol = SolGris.new()
	bombes.free()
	bombes = Couleurs.new()
	_magasin_dit = true  # Pas de marchande ici : ce serait trop gai.


func _exit_tree() -> void:
	super()
	for m in [Formes.materiau(), Formes.materiau_sans_trait(), Formes.materiau_sol()]:
		m.set_shader_parameter("ombre", null)
		m.set_shader_parameter("ombre_basse", null)
	for n: Node in [plaine, montagne, livraisons, passages] + herbes:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _ambiance() -> void:
	super()
	_ciel = ambiance.sky.sky_material
	ambiance.fog_light_color = Color(0.8, 0.82, 0.85)
	_regle_fadeur(1.0)


func _terrain() -> void:
	_cretes(false)
	var bitume := Color(0.46, 0.48, 0.52)
	sol.route(-6.0, 6.0, 20.0, NORD, 0.04, bitume)
	for z: float in [-44.0, -104.0, -162.0]:
		sol.route(-56.0, 56.0, z + 3.5, z - 3.5, 0.05, bitume)
	for k in 32:
		sol.route(-0.2, 0.2, 10.0 - k * 6.4, 7.0 - k * 6.4, 0.07, Color(0.88, 0.9, 0.92))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	for n in nuages:  # Au-dessus de la tour de la Direction.
		n.position.y += 62.0
	_mer(Color(0.6, 0.64, 0.68))


func _construit() -> void:
	sol.construit()
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	voisinage.monde = self  # Personne à fâcher ici, et rien à livrer : ils restent là pour l'interface.
	add_child(voisinage)
	livraisons.monde = self
	_taches.transform_format = MultiMesh.TRANSFORM_3D
	_taches.use_colors = true
	_taches.mesh = Formes.new().lisse().cylindre(1.0, 0.94, 0.05, Vector3.ZERO, Color.WHITE, Vector3.ZERO, 9).maillage(false)
	_taches.instance_count = 140
	for k in 140:
		_taches.set_instance_transform(k, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
	var n := MultiMeshInstance3D.new()
	n.multimesh = _taches
	n.material_override = Formes.materiau_sans_trait()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-80, -20, -230), Vector3(160, 200, 270))
	add_child(n)
	_pose_etages()
	_rez_de_chaussee()
	_bureaux()
	_logements()
	_direction()
	_gardes()
	for b in batiments:
		_blocs += b.total
	_blocs += _dalles()


func _pose_etages() -> void:
	var a := Etage.new().prepare(1, HAUT, 0, -110, 14, 16, Color(0.76, 0.78, 0.82))
	a.troue(6, 7, 2, 2)  # Le Puits : du premier, on voit le rez-de-chaussée, et on peut y sauter.
	a.rampe = {"x0": -27.0, "x1": -17.0, "z0": 2.0, "z1": -46.0, "palier": -46.0, "y0": 0.0, "y1": HAUT}
	var b := Etage.new().prepare(2, HAUT * 2, 0, -110, 10, 11, Color(0.79, 0.8, 0.82))
	b.rampe = {"x0": 40.2, "x1": 49.2, "z0": -76.0, "z1": -124.0, "palier": -133.0, "y0": HAUT, "y1": HAUT * 2}
	var c := Etage.new().prepare(3, HAUT * 3, 0, -110, 7, 7, Color(0.86, 0.88, 0.9))
	c.rampe = {"x0": -36.2, "x1": -28.2, "z0": -76.0, "z1": -124.0, "palier": -133.0, "y0": HAUT * 2, "y1": HAUT * 3}
	var appuis := [Vector2(34, 40), Vector2(24, 28), Vector2(16, 16)]
	etages = [a, b, c]
	for k in 3:
		var e := etages[k]
		e.ville = self
		if k > 0:
			for s: Vector2 in [Vector2(-1, -1), Vector2(1, -1), Vector2(-1, 1), Vector2(1, 1)]:
				etages[k - 1].arme(s.x * appuis[k].x, -110 + s.y * appuis[k].y)
	for k in 3:
		var e := etages[k]
		e.construit()
		add_child(e)
		for s: Vector2 in [Vector2(-1, 1), Vector2(1, 1), Vector2(-1, -1), Vector2(1, -1)]:
			var p := Batiment.new()
			p.monde = self
			p.nom = "un pilier de l'étage %d" % (k + 1)
			p.position = Vector3(s.x * appuis[k].x, k * HAUT, -110 + s.y * appuis[k].y)
			add_child(p)
			p.genere_pilier(14)
			p.finalise()
			batiments.append(p)
			e.piliers.append(p)
	a.pose_ascenseur(24, -42.8, 0.0)
	b.pose_ascenseur(-43.3, -100, HAUT)
	c.pose_ascenseur(31.3, -100, HAUT * 2)


func _teinte(k: int) -> Color:
	return GRIS_NIVEAUX[k][_rng.randi() % 3]


func _immeuble(k: int, x: float, z: float, l: int, p: int, h: int, ant := 0) -> Batiment:
	var b := Batiment.new()
	b.monde = self
	b.fade = true
	b.position = Vector3(x, k * HAUT, z)
	add_child(b)
	b.genere(l, p, h, Batiment.Mat.ACIER if k == 3 or (l + h) % 3 == 0 else Batiment.Mat.BETON, _teinte(k), Color(0.62, 0.65, 0.7), false, _rng)
	if ant > 0:
		b.antenne(ant, Color(0.5, 0.53, 0.58))
	b.finalise()
	batiments.append(b)
	return b


## Un bâtiment où l'on entre, avec son enseigne au-dessus de chaque porte.
func _salle(k: int, nom_: String, x: float, z: float, l: int, p: int, h: int) -> Batiment:
	var b := Batiment.new()
	b.monde = self
	b.fade = true
	b.nom = nom_
	b.position = Vector3(x, k * HAUT, z)
	add_child(b)
	b.genere_salle(l, p, h, Batiment.Mat.BETON, _teinte(k).lightened(0.12), Color(0.66, 0.69, 0.73), _rng)
	b.finalise()
	batiments.append(b)
	salles[nom_] = b
	for s: float in [-1.0, 1.0]:
		var t := Label3D.new()
		t.text = nom_.to_upper()
		t.font = load("res://polices/LilitaOne.ttf")
		t.font_size = 72
		t.outline_size = 0
		t.modulate = Color(0.24, 0.26, 0.31)
		t.pixel_size = minf(0.0125, l * Batiment.T * 0.9 / maxf(1.0, t.font.get_string_size(nom_.to_upper(), HORIZONTAL_ALIGNMENT_LEFT, -1, 72).x))
		t.position = Vector3(0, 3.55 * Batiment.T, s * (p * Batiment.T * 0.5 + 0.12))
		t.rotation.y = 0.0 if s > 0.0 else PI
		b.add_child(t)
	return b


func _pose(quoi: String, k: int, x: float, z: float, rot := 0.0, nuance := Color.TRANSPARENT) -> Objet:
	var o := Objet.cree(quoi, nuance)
	o.position = Vector3(x, k * HAUT, z)
	o.rotation.y = rot
	add_child(o)
	objets.append(o)
	return o


func _rez_de_chaussee() -> void:
	for c: Array in [[-46, -24, 6, 6, 8], [44, -22, 6, 6, 6], [-42, -58, 5, 5, 10], [14, -62, 5, 5, 8], [48, -58, 5, 5, 11],
			[-14, -84, 5, 6, 12], [16, -86, 6, 5, 7], [-47, -90, 5, 6, 9], [47, -88, 5, 6, 12], [48, -124, 5, 7, 8],
			[-48, -122, 5, 6, 11], [-13, -146, 5, 5, 9], [14, -148, 6, 5, 12], [-46, -178, 6, 5, 7], [-18, -178, 6, 5, 10], [18, -178, 6, 5, 8], [46, -178, 6, 5, 11]]:
		_immeuble(0, c[0], c[1], c[2], c[3], c[4])
	_salle(0, "Entrepôt numéro 7", -23, -122, 8, 12, 5)
	for k in 6:
		_pose("etagere", 0, -26.2 if k % 2 else -19.8, -115.5 - (k / 2) * 5.5, PI / 2)
	# Le parking : douze fois la même voiture, bien alignées.
	for k in 12:
		_pose("citadine", 0, 14.0 + (k % 4) * 6.0, -112.5 - (k / 4) * 7.0, 0.0, Color(0.62, 0.65, 0.69))
	_pose("agglo", 0, 9.0, -8.0, -0.25).ecris("Ville zéro émotion", "MORNEVILLE")
	_pose("interdit", 0, -9.0, -14.0, 0.25).ecris("COULEURS INTERDITES\nEmpilé par NORMA")
	_pose("direction", 0, -13.5, 3.0, 0.2).ecris("Rampe en panne depuis 2009", "Étage 1")
	_pose("danger", 0, 10.0, -100.0, -0.3).ecris("PILIERS INCASSABLES\nVraiment, cette fois")
	for k in 7:
		_pose("lampadaire", 0, 7.4 if k % 2 else -7.4, -20.0 - k * 24.0, PI / 2 * (1.0 if k % 2 else -1.0))
	for p: Vector2 in [Vector2(-4, -36), Vector2(4, -52), Vector2(-5, -76), Vector2(5, -128), Vector2(-4, -160)]:
		_pose(["barriere", "benne"][int(p.y) % 2], 0, p.x, p.y, 0.2)


func _bureaux() -> void:
	for c: Array in [[0, -57, 5, 5, 6], [-46, -57, 6, 5, 8], [46, -57, 6, 5, 10], [-50, -76, 4, 6, 9], [-50, -128, 4, 7, 12],
			[0, -139, 6, 5, 9], [-41, -165, 6, 6, 12], [-14, -165, 6, 6, 8], [14, -165, 6, 6, 14], [41, -164, 6, 6, 9]]:
		_immeuble(1, c[0], c[1], c[2], c[3], c[4])
	_salle(1, "Espace ouvert, fenêtres fermées", 0, -84, 9, 9, 5)
	for k in 9:
		_pose("bureau", 1, -4.4 + (k % 3) * 4.4, -80.5 - (k / 3) * 3.4, PI if k % 2 else 0.0)
	_pose("photocopieuse", 1, 5.6, -78.4)
	var musee := _salle(1, "Musée du gris", -25, -110, 8, 11, 5)
	for k in 8:
		_pose("toile", 1, -30.0 if k % 2 else -20.0, -104.0 - (k / 2) * 4.0, PI / 2 * (1.0 if k % 2 else -1.0))
	(bombes as Couleurs).pose_rouleau(musee.position)  # La pièce maîtresse, exposée comme une horreur.
	_salle(1, "Cantine sans goût", 25, -110, 8, 11, 5)
	for k in 6:
		_pose("bancgris", 1, 22.0 + (k % 2) * 6.0, -105.0 - (k / 2) * 5.0)
	bombes.pose(Vector3(0, HAUT + 10 * Batiment.T - Batiment.T, -139))
	_pose("agglo", 1, -9.5, -50.0, 0.2).ecris("Sourire : sur rendez-vous", "BUREAUX")
	_pose("danger", 1, 10.6, -98.5, -0.4).ecris("LE PUITS\nNe pas y jeter d'espoir")
	_pose("direction", 1, 36.5, -72.0, -0.3).ecris("Par la terrasse est", "Étage 2")


func _logements() -> void:
	for c: Array in [[-24, -75, 5, 5, 6], [0, -75, 6, 5, 8], [22, -75, 5, 5, 5], [-19, -110, 3, 5, 9], [22, -111, 4, 5, 10], [0, -90, 5, 4, 7]]:
		_immeuble(2, c[0], c[1], c[2], c[3], c[4])
	_salle(2, "École du silence", 0, -112, 9, 11, 5)
	for k in 9:
		_pose("bureau", 2, -4.4 + (k % 3) * 4.4, -108.0 - (k / 3) * 3.6)
	bombes.pose(Vector3(0, HAUT * 2, -105), true)
	bombes.pose(Vector3(22, HAUT * 2 + 10 * Batiment.T, -111))
	# Le parc à regarder : des arbres en tôle, et des bancs tournés vers le mur.
	for k in 14:
		_pose("arbregris", 2, -33.0 + (k % 7) * 11.0, -141.0 - (k / 7) * 8.0)
	for k in 4:
		_pose("bancgris", 2, -24.0 + k * 16.0, -145.0, PI)
	bombes.pose(Vector3(5, HAUT * 2, -145.0), true)
	_pose("interdit", 2, -8.0, -136.0, PI + 0.2).ecris("PARC À REGARDER\nPas trop longtemps")
	_pose("agglo", 2, 34.0, -118.0, 0.6).ecris("Un voisin = un bonjour maximum", "LOGEMENTS")
	_pose("direction", 2, -24.0, -83.5, 0.4).ecris("Par la terrasse ouest", "Étage 3")


func _direction() -> void:
	var tour := _immeuble(3, 0, -120, 7, 7, 15, 7)
	tour.nom = "la tour de la Direction"
	for c: Array in [[-18, -112, 4, 4, 6], [19, -120, 4, 4, 8], [20, -90, 4, 4, 4]]:
		_immeuble(3, c[0], c[1], c[2], c[3], c[4])
	_salle(3, "Couleurs confisquées", 0, -95, 9, 9, 5)
	for k in 6:
		_pose("bocaux", 3, -5.1 if k % 2 else 5.1, -91.0 - (k / 2) * 4.0, PI / 2)
	for x: float in [-3.3, 0.0, 3.3]:
		bombes.pose(Vector3(x, HAUT * 3, -96.5), true)
	(bombes as Couleurs).pose_rouleau(Vector3(-18, HAUT * 3 + 6 * Batiment.T, -112))
	_pose("interdit", 3, 6.5, -85.0, -0.2).ecris("COULEURS CONFISQUÉES\nEntrée interdite aux joyeux")
	_pose("agglo", 3, -21.5, -127.0, 0.5).ecris("Essuyez-vous les pieds et le sourire", "DIRECTION")
	for k in [16, 33, 40]:
		if k < batiments.size() and not batiments[k].fada:
			_chat(batiments[k])


func _gardes() -> void:
	for p: Array in [[0, 0, -30, 0], [0, -5, -64, 0], [0, 5, -96, 1], [0, -8, -132, 0], [0, 6, -168, 3], [0, 30, -100, 2],
			[1, -12, -66, 0], [1, 14, -70, 1], [1, 36, -94, 0], [1, -38, -112, 3], [1, 10, -126, 0], [1, -26, -152, 1], [1, 28, -152, 2],
			[2, 10, -82, 0], [2, 30, -92, 3], [2, -10, -98, 0], [2, 12, -132, 1], [2, -28, -138, 0],
			[3, 12, -86, 3], [3, -12, -86, 1], [3, 12, -108, 0], [3, -10, -106, 0]]:
		ajoute_ennemi(Vector3(p[1], p[0] * HAUT + 0.1, p[2]), p[3])


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	var y := sol.hauteur(p.x, p.z)
	for e in etages:
		y = maxf(y, e.appui(p))
	return y


func neuf_sous(p: Vector3) -> float:
	return sol_sous(p)


func niveau_de(p: Vector3) -> int:
	return clampi(floori((p.y + 1.5) / HAUT), 0, 3)


func jouable(p: Vector3) -> Vector3:
	return Vector3(clampf(p.x, -BORD_X, BORD_X), p.y, clampf(p.z, NORD, SUD))


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


## Un coup qui emporte le sol : au rez-de-chaussée, il creuse ; dans les étages, le plancher cède.
func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	var e := _etage_sous(pos)
	if e:
		e.creve(Vector3(pos.x, e.haut(), pos.z), rayon * 0.6, true)
		return
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)
	for b in batiments:
		if b.restants > 0 and not b.fada and b.position.y < 1.0 and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return sol.trou(x, z) > 0.8)


## Un gros plongeon fend les dalles ; au deuxième, on passe à l'étage d'en dessous.
func fissure(pos: Vector3, rayon: float) -> void:
	super(pos, rayon)
	var e := _etage_sous(pos)
	if e:
		e.creve(pos, minf(rayon, 5.0) * 0.4, false)


func _etage_sous(p: Vector3) -> Etage:
	for k in range(etages.size() - 1, -1, -1):
		var e := etages[k]
		if e.tient() and p.y > e.haut() - 1.0 and p.y < e.haut() + 9.0 and e.dedans(p.x, p.z):
			return e
	return null


# --- Le fadamantium et la couleur -----------------------------------------------

func tinte(pos: Vector3) -> void:
	if horloge - _tinte > 0.3:
		_tinte = horloge
		Jeu.son("ting", 2.0, 0.6)
		destruction.texte(pos + Vector3.UP, ["TING.", "TOC.", "NON.", "BOF."].pick_random(), Color(0.8, 0.84, 0.9), 1.3)
	if horloge - _tinte_dit > 9.0:
		_tinte_dit = horloge
		message.emit("Fadamantium : trop fade pour casser. Il lui faut de la COULEUR, d'en haut.")


func peint(b: Batiment, pos: Vector3) -> void:
	if heros._arme_actuelle == Puissance.Arme.ROULEAU and heros._frappe >= 0.0:
		heros._use_rouleau()
		eclabousse(pos, 5.0, 7)
	destruction.texte(pos + Vector3.UP * 4.0, ["DE LA COULEUUUR !", "C'EST PAS RÉGLEMENTAIRE !", "RAVALEMENT !"].pick_random(), Color.from_hsv(randf(), 0.6, 1.0), 2.2)
	secousse(pos, 0.8)
	gagne_xp(b.total)


## Des taches de peinture qui restent.
func eclabousse(ici: Vector3, rayon: float, n: int) -> void:
	for k in n:
		var a := randf() * TAU
		var p := ici + Vector3(cos(a), 0, sin(a)) * rayon * sqrt(randf())
		p.y = sol_sous(p) + 0.06 + 0.008 * (_tache % 9)
		var t := randf_range(0.7, 2.4)
		_taches.set_instance_transform(_tache, Transform3D(Basis(Vector3.UP, a).scaled_local(Vector3(t, 1.0, t * randf_range(0.7, 1.0))), p))
		_taches.set_instance_color(_tache, Color.from_hsv(randf(), 0.75, 1.0))
		_tache = (_tache + 1) % _taches.instance_count
	for k in 3:
		destruction.poussiere(ici + Vector3(randf_range(-2, 2), 1.0, randf_range(-2, 2)), rayon * 0.35, Color.from_hsv(randf(), 0.9, 1.0))


# --- La chute -------------------------------------------------------------------

func batiment_detruit(b: Batiment) -> void:
	for t in b.get_children():
		if t is Label3D:
			t.visible = false
	for e in etages:
		if b in e.piliers and e.etat == Etage.Etat.TIENT:
			var n := e.casses()
			if n >= 3:
				e.gronde()
				message.emit("Ça craque ! SORS DE LÀ-DESSOUS !")
				defi_annonce.emit("L'ÉTAGE %d VA TOMBER" % e.num, "Cours. Loin. Vite.")
			else:
				message.emit("Étage %d : pilier %d sur 3 repeint." % [e.num, n])
	_maj_objectif()


## Ce qui arrêtera cet étage : le premier plancher encore solide en dessous, ou le sol.
func fond_pour(e: Etage) -> float:
	for k in range(e.num - 2, -1, -1):
		if etages[k].tient():
			return etages[k].haut()
	return 0.0


## Un étage part, et tous ceux qu'il porte partent avec lui, d'un bloc.
func lache(e: Etage, axe: Vector3) -> void:
	for k in range(e.num - 1, 3):
		etages[k].tombe(axe)
	var c := MILIEU + Vector3.UP * (e.y * 0.55)
	var cote := 1.0 if heros.position.x >= 0.0 else -1.0
	camera.filme(Vector3(38.0 * cote, e.y * 0.8 + 16.0, 6.0), c, 3.6)
	heros.protege = true
	for x: Ennemi in ennemis.duplicate():
		if x.position.y > e.haut() - 1.0:
			x.encaisse(999.0, Vector3(randf_range(-6, 6), 8.0, randf_range(-6, 6)))
	destruction.texte(e.milieu() + Vector3.UP * 6.0, "CRAAAAAC !", Color(1, 0.85, 0.3), 5.0)
	Jeu.son("sol", 6.0, 0.5)
	Jeu.vibre(400)


func etage_ecrase(e: Etage, fond: float, passagers: Array[Dictionary]) -> void:
	var vers := -e._axe.cross(Vector3.UP) * -6.0
	var r := Rect2(e.x0, e.z0 - e.nz * Etage.T, e.nx * Etage.T, e.nz * Etage.T)
	# Ce qu'il portait, puis ce qu'il y avait dessous : tout s'écroule, avec un petit décalage pour qu'on voie.
	for p in passagers:
		if p.has("b"):
			_file.append({"b": p.b, "t": randf_range(0.2, 0.7), "vers": vers})
		elif is_instance_valid(p.o) and not p.o._parti:
			p.o.encaisse(999.0, Vector3(randf_range(-7, 7), 6, randf_range(-7, 7)), self)
	for b in batiments:
		if b.restants > 0 and absf(b.position.y - fond) < 2.0 and r.has_point(Vector2(b.position.x, b.position.z)):
			if b.fada and not b in e.piliers:
				continue  # Les piliers de l'étage suivant sont plus têtus que ça.
			_file.append({"b": b, "t": randf_range(0.0, 0.25), "vers": vers})
	for o: Objet in objets.duplicate():
		if not o._parti and absf(o.position.y - fond) < 2.0 and r.has_point(Vector2(o.position.x, o.position.z)):
			o.encaisse(999.0, Vector3(randf_range(-9, 9), 5, randf_range(-9, 9)), self)
	for x: Ennemi in ennemis.duplicate():
		if absf(x.position.y - fond) < 6.0 and r.has_point(Vector2(x.position.x, x.position.z)):
			x.encaisse(999.0, Vector3(randf_range(-9, 9), 7, randf_range(-9, 9)))
	(bombes as Couleurs).redescend(e.y - 1.0, fond, r)
	for k in _taches.instance_count:  # Les taches de peinture descendent avec le plancher.
		var t := _taches.get_instance_transform(k)
		if t.origin.y > e.y - 1.0:
			t.origin.y = fond + 0.06 + 0.008 * (k % 9)
			_taches.set_instance_transform(k, t)
	_gravats(e, fond, r)
	for k in 9:
		destruction.poussiere(Vector3(r.position.x + r.size.x * (0.1 + 0.4 * (k % 3)), fond + 1.5, r.position.y + r.size.y * (0.1 + 0.4 * (k / 3))), 9.0, Color(0.82, 0.83, 0.85))
	destruction.texte(Vector3(0, fond + 12.0, -80.0), ["BADABOUM !", "ÉTAGE LIVRÉ !", "OUPS. L'IMMOBILIER."].pick_random(), Color(1, 0.6, 0.25), 6.0)
	var h := heros
	if absf(h.position.y - fond) < 3.0 and r.has_point(Vector2(h.position.x, h.position.z)):
		h.vie = maxf(20.0, h.vie - 45.0)  # Un étage entier sur la tête. Il a surtout mal pour l'étage.
		message.emit("Plafond tombé sur tête. Tête gagne.")
	secousse(h.position, 1.1)
	Jeu.son("boum", 6.0, 0.45)
	Jeu.son("sol", 5.0, 0.7)
	Jeu.vibre(700)
	gagne_xp(400)
	Passages.gagne(Passages.Cle.COULEUR, self)
	casse.compte("etage", Casse.Camp.NORMA, 1, Vector3(0, fond, MILIEU.z))
	var restent := etages.filter(func(x: Etage) -> bool: return x.etat != Etage.Etat.FINI).size()
	create_tween().tween_method(_regle_fadeur, _fadeur, restent / 3.0 * 0.9 + 0.1, 3.0)
	_maj_objectif()


## Les restes du plancher, à plat sur ce qui l'a arrêté. S'il tombe à son tour, ils partent avec.
func _gravats(e: Etage, fond: float, r: Rect2) -> void:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = Formes.new().boite(Vector3(4.2, 0.7, 3.4), Vector3.ZERO, Color.WHITE).maillage()
	mm.instance_count = 70
	for k in 70:
		var p := Vector3(r.position.x + randf() * r.size.x, fond + randf_range(0.0, 0.25), r.position.y + randf() * r.size.y)
		if sol_sous(p + Vector3.UP) < fond - 1.0:
			p.y = -50.0  # Au-dessus du Puits.
		mm.set_instance_transform(k, Transform3D(Basis.from_euler(Vector3(randf_range(-0.16, 0.16), randf() * TAU, randf_range(-0.16, 0.16))).scaled_local(Vector3.ONE * randf_range(0.4, 1.2)), p))
		mm.set_instance_color(k, e.coul.darkened(randf() * 0.3))
	var n := MultiMeshInstance3D.new()
	n.multimesh = mm
	n.material_override = Formes.materiau()
	var porteur: Node3D = self
	for x in etages:
		if x.tient() and absf(x.haut() - fond) < 0.5:
			porteur = x
	porteur.add_child(n)


func _regle_fadeur(f: float) -> void:
	_fadeur = f
	Formes.materiau_sol().set_shader_parameter("fadeur", f)
	for m in [Formes.materiau(), Formes.materiau_sans_trait(), Formes.materiau_sol()]:  # Même les ombres sont grises.
		m.set_shader_parameter("ombre", OMBRE.lerp(Color(0.64, 0.66, 0.71), f))
		m.set_shader_parameter("ombre_basse", OMBRE_BASSE.lerp(Color(0.6, 0.61, 0.64), f))
	_ciel.set_shader_parameter("fadeur", f)
	ambiance.fog_light_color = Color(0.7, 0.87, 1.0).lerp(Color(0.82, 0.84, 0.87), f)


func _dalles() -> int:
	var n := 0
	for e in etages:
		n += e.dalles_restantes * 6
	return n


func _physics_process(dt: float) -> void:
	horloge += dt
	var partis := 0
	for k in range(_file.size() - 1, -1, -1):
		_file[k].t -= dt
		if _file[k].t <= 0.0 and partis < 2:  # Pas plus de deux à la fois : l'image ne doit pas se figer.
			partis += 1
			var x: Dictionary = _file.pop_at(k)
			x.b.ecroule(x.vers)
	if heros.protege and not camera.filme_encore() and not etages.any(func(e: Etage) -> bool: return e.etat == Etage.Etat.TOMBE):
		heros.protege = false
	if Engine.get_physics_frames() % 15 == 0 and en_jeu and not fini:
		var n := _dalles()
		for b in batiments:
			n += b.restants
		debout = float(n) / _blocs
		if debout < DEBOUT_FIN and etages.all(func(e: Etage) -> bool: return e.etat == Etage.Etat.FINI):
			fini = true
			_victoire()
			return
		var k := niveau_de(heros.position)
		if not _vus.has(k) and heros.is_on_floor():
			_vus[k] = true
			defi_annonce.emit(NOMS[k][0], NOMS[k][1])
		_maj_objectif()


# --- Partie ---------------------------------------------------------------------

func commence(niveau_depart := 35) -> void:
	heros.position = Vector3(0, 0.1, 9)
	super(niveau_depart)
	if niveau_depart < Puissance.MAX:  # On arrive en cours de jeu : ses points sont déjà répartis, à parts égales.
		while heros.carrure.points > 0:
			heros.carrure.ajoute(heros.carrure.points % 3)
		heros.change_niveau(niveau)
	if niveau_depart >= Puissance.deblocage(Puissance.Arme.ROULEAU):
		heros.equipe(Puissance.Arme.ROULEAU)


## Tant de blocs tombent d'un coup qu'il passerait dieu en deux piliers : ici, l'expérience compte moins.
func gagne_xp(n: int) -> void:
	super(ceili(n * 0.3))


func _a_de_la_couleur() -> bool:
	return bombes.stock > 0 or heros._arme_actuelle == Puissance.Arme.ROULEAU


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = null
	var t := "Finis le travail : il reste %d %% de la ville" % ceili(debout * 100.0)
	var hauts := etages.filter(func(e: Etage) -> bool: return e.tient())
	if hauts.any(func(e: Etage) -> bool: return e.etat == Etage.Etat.GRONDE):
		t = "COURS !"
	elif not hauts.is_empty():
		if _a_de_la_couleur():
			var mieux := INF
			var son_etage: Etage
			for e: Etage in hauts:
				for p in e.piliers:
					# Le plus proche, en préférant l'étage déjà bien entamé.
					var d := p.position.distance_to(heros.position) + absf(p.position.y - heros.position.y) * 2.0 - e.casses() * 45.0
					if p.restants > 0 and not p.detruit and d < mieux:
						mieux = d
						cible = p
						son_etage = e
			t = "Repeins 3 piliers de l'étage %d (%d sur 3)" % [son_etage.num, son_etage.casses()]
		else:
			t = "Monte chercher de la couleur dans les étages"
			var l := (bombes as Couleurs).plus_proche(heros.position)
			if not l.is_empty():
				cible = l.noeud
	else:
		var loin := INF
		for b in batiments:
			if b.restants > 3 and b.position.distance_to(heros.position) < loin:
				loin = b.position.distance_to(heros.position)
				cible = b
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


func hauteur_cible() -> float:
	return 1.4


func _victoire() -> void:
	cible = null
	objectif_change.emit("Morneville : supprimée.")
	create_tween().tween_method(_regle_fadeur, _fadeur, 0.0, 2.5)
	_arc_en_ciel()
	for k in 60:
		eclabousse(Vector3(randf_range(-50, 50), 1, randf_range(-185, 0)), 4.0, 1)
	Jeu.son("niveau", 2.0)
	camera.filme(Vector3(20, 22, 14), Vector3(0, 26, -120), 5.0)
	await get_tree().create_timer(5.5).timeout
	heros.fige = true
	ville_tombee.emit()


func _arc_en_ciel() -> void:
	for k in 6:
		var n := MeshInstance3D.new()
		var t := TorusMesh.new()
		t.inner_radius = 74.0 - k * 4.0
		t.outer_radius = 78.0 - k * 4.0
		t.rings = 48
		t.ring_segments = 6
		n.mesh = t
		var m := StandardMaterial3D.new()
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.albedo_color = Color(Color.from_hsv(k * 0.155, 0.7, 1.0), 0.75)
		m.disable_fog = true
		n.material_override = m
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.position = Vector3(0, -12, -190)
		n.rotation.x = PI / 2
		add_child(n)
		n.create_tween().tween_property(n, "scale", Vector3.ONE, 1.4).from(Vector3.ONE * 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(0.12 * k)


## Des renforts en parachute, sous le plafond, sur le plancher où se trouve le héros.
func _envoie_renfort() -> void:
	if heros.position.z > -16.0 or heros.protege:
		return
	var bas := sol_sous(heros.position)
	var proches := 0
	for e in ennemis:
		if not e.vole and e.position.distance_to(heros.position) < 45.0:
			proches += 1
	for k in mini(2, 4 - proches):
		var a := randf() * TAU
		var p := heros.position + Vector3(cos(a), 0, sin(a)) * randf_range(11, 17)
		p.y = bas + 0.5
		if jouable(p) != p or absf(sol_sous(p) - bas) > 1.0:
			continue
		p.y = bas + 14.0
		var r := randf()
		ajoute_ennemi(p, 0 if r < 0.6 else (1 if r < 0.85 else 3))
