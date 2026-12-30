class_name VilleGrise
extends Monde
## Morneville, la ville grise de NORMA : la fadeur faite ville, sur quatre niveaux empilés.
## Chaque étage repose sur quatre piliers en fadamantium, un métal si fade que rien ne l'entame, sauf la couleur.
## Les couleurs confisquées sont rangées tout en haut. Il faut donc monter les chercher, redescendre, repeindre
## trois piliers sur quatre, et courir : l'étage tombe avec tout ce qu'il porte.

const HAUT := 65.6  ## Entre deux étages : une tour de vingt étages tient dessous.
const PLAFOND := 19  ## Le plus haut qu'un immeuble puisse monter sous un plancher, en grands panneaux.
const MILIEU := Vector3(0, 0, -110)
const NORD := -200.0
const SUD := 12.0
const RUES := [-25.0, -47.0, -70.0, -94.0, -118.0, -142.0, -168.0]  ## Les rues qui croisent l'avenue.
const NOMS := [["REZ-DE-CHAUSSÉE", "Le Stock. Tout y est rangé, même les passants."], ["ÉTAGE 1", "Les Bureaux. Des automates y soupirent, à la chaîne."],
	["ÉTAGE 2", "Les Logements. Personne n'y a jamais logé."], ["ÉTAGE 3", "La Direction. Les couleurs sont sous clé."]]
const GRIS_NIVEAUX := [[Color("8d9299"), Color("a0a4a9"), Color("7f868f")], [Color("a9afb6"), Color("b9bdc1"), Color("9aa2ab")],
	[Color("b5b6b8"), Color("a6a8ab"), Color("c1c3c5")], [Color("cdd2d8"), Color("bcc4cd"), Color("dadde0")]]
const OMBRE := Color(0.5, 0.54, 0.78)  ## Les ombres du monde ordinaire (ombrages/encre.gdshaderinc).
const OMBRE_BASSE := Color(0.6, 0.46, 0.6)
const COINS := [Vector2(-1, 1), Vector2(1, 1), Vector2(-1, -1), Vector2(1, -1)]
const APPUIS := [Vector2(38, 48), Vector2(30, 30), Vector2(20, 18)]  ## Écart des quatre piliers au centre, par étage.
const DEBOUT_FIN := 0.04  ## Sous cette part de la ville encore debout, elle est tombée.

var etages: Array[Etage] = []
var horloge := 0.0
var debout := 1.0  ## Part de la ville encore debout.
var salles := {}  ## Nom -> Batiment, pour les bâtiments où l'on entre.
var _blocs := 0
var _file: Array[Dictionary] = []  ## Bâtiments qui s'écrouleront d'ici une fraction de seconde.
var _vus := {}
var tombee := false  ## Il ne reste plus rien, et il se promène dans les restes.
var _tinte := 0.0
var _tinte_dit := 0.0
var _fadeur := 1.0
var _taches := MultiMesh.new()
var _tache := 0
var _ciel: ShaderMaterial
var pouls := 0.0  ## Avance d'une unité par battement. Voir ombrages/pouls.gdshaderinc.
var pompes: Array[Dictionary] = []  ## Le cœur de chaque étage : {noeud, pv, etage}
var _rythmes: Array[ShaderMaterial] = [Organes.matiere(), Batiment.verre()]
var _soufflets: Array[Node3D] = []
var _lointains: Array[Node3D] = []
var foule := Foule.new()
var cachettes := Cachettes.new()


func _init() -> void:
	zone = Mondes.MORNEVILLE
	sol.free()
	sol = SolGris.new()
	bombes.free()
	bombes = Couleurs.new()
	_magasin_dit = true  # Pas de marchande ici : ce serait trop gai.


func _exit_tree() -> void:
	super()
	for m in [Formes.materiau(), Formes.materiau_sans_trait(), Formes.materiau_sol(), Organes.matiere(), Batiment.verre()]:
		m.set_shader_parameter("ombre", null)
		m.set_shader_parameter("ombre_basse", null)
	for n: Node in [plaine, montagne, livraisons, passages, barrages, camps] + herbes:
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
	var bitume := Color(0.42, 0.44, 0.48)
	var trottoir := Color(0.78, 0.8, 0.83)
	sol.route(-6.0, 6.0, 20.0, NORD, 0.04, trottoir)
	sol.route(-3.6, 3.6, 20.0, NORD, 0.06, bitume)
	for z: float in RUES:
		sol.route(-56.0, 56.0, z + 2.2, z - 2.2, 0.05, bitume)
		for k in 5:  # Passages piétons, au cordeau.
			sol.route(-3.2 + k * 1.4, -2.5 + k * 1.4, z + 5.4, z + 3.0, 0.08, Color(0.9, 0.92, 0.94))
	for k in 32:
		sol.route(-0.12, 0.12, 10.0 - k * 6.4, 7.0 - k * 6.4, 0.07, Color(0.88, 0.9, 0.92))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	for n in nuages:  # Ils passent à mi-hauteur, autour de la ville.
		n.position.x = (1.0 if n.position.x > 0.0 else -1.0) * (78.0 + absf(fmod(n.position.x, 90.0)))
		n.position.y += 40.0
		if n.position.z > -110.0:  # Pas devant la caméra qui filme les chutes.
			n.position.z -= 170.0
		n.scale *= 1.5
	_mer(Color(0.6, 0.64, 0.68))
	_ville_au_loin()


## La ville continue dans la brume, à perte de vue. À chaque étage tombé, un tiers s'y enfonce.
func _ville_au_loin() -> void:
	var r := RandomNumberGenerator.new()
	r.seed = 9
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/lointain.gdshader")
	_rythmes.append(m)
	for g in 3:
		var f := Formes.new()
		for k in 34:
			var p := Vector2(r.randf_range(-250, 250), r.randf_range(-430, 170))
			while absf(p.x) < 128.0 and p.y < 75.0 and p.y > -245.0:
				p = Vector2(r.randf_range(-250, 250), r.randf_range(-430, 170))
			var l := r.randf_range(18, 34)
			var h := r.randf_range(90, 270)
			var c := Color(0.62, 0.65, 0.7).lightened(r.randf() * 0.2)
			f.boite(Vector3(l, h, l), Vector3(p.x, h * 0.5 - 14.0, p.y), c)
			if k % 2:
				f.boite(Vector3(l * 0.55, h * 0.3, l * 0.55), Vector3(p.x, h * 1.1 - 14.0, p.y), c.lightened(0.08))
		var n := f.noeud(false)
		n.material_override = m
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		_lointains.append(n)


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
	n.custom_aabb = AABB(Vector3(-80, -20, -230), Vector3(160, 400, 270))
	add_child(n)
	destruction.grosseur = 1.7
	foule.ville = self
	add_child(foule)
	_pose_etages()
	_rez_de_chaussee()
	_bureaux()
	_logements()
	_direction()
	_gardes()
	cachettes.ville = self
	add_child(cachettes)
	for b in batiments:
		_blocs += b.total
	_blocs += _dalles()


func _pose_etages() -> void:
	var a := Etage.new().prepare(1, HAUT, 0, -110, 12, 16, Color(0.76, 0.78, 0.82))
	a.troue(5, 7, 2, 2)  # Le Puits : du premier, on voit le rez-de-chaussée, et on peut y sauter.
	a.rampe = {"x0": 48.0, "x1": 57.0, "z0": 9.0, "z1": -104.0, "palier": -113.0, "y0": 0.0, "y1": HAUT}
	var b := Etage.new().prepare(2, HAUT * 2, 0, -110, 9, 11, Color(0.79, 0.8, 0.82))
	b.rampe = {"x0": -44.5, "x1": -36.0, "z0": -52.0, "z1": -145.0, "palier": -154.0, "y0": HAUT, "y1": HAUT * 2}
	var c := Etage.new().prepare(3, HAUT * 3, 0, -110, 7, 7, Color(0.86, 0.88, 0.9))
	etages = [a, b, c]
	for k in 3:
		var e := etages[k]
		e.ville = self
		if k > 0:
			for s: Vector2 in COINS:
				etages[k - 1].arme(s.x * APPUIS[k].x, -110 + s.y * APPUIS[k].y)
	for k in 3:
		var e := etages[k]
		e.construit()
		add_child(e)
		for s: Vector2 in COINS:
			var p := Batiment.new()
			p.monde = self
			p.cote = Batiment.GRAND
			p.nom = "un pilier de l'étage %d" % (k + 1)
			p.position = Vector3(s.x * APPUIS[k].x, k * HAUT, -110 + s.y * APPUIS[k].y)
			add_child(p)
			p.genere_pilier(20)
			p.finalise()
			batiments.append(p)
			e.piliers.append(p)
		# Deux ascenseurs express par étage, au milieu de l'avenue, l'un quand l'autre n'est pas là.
		var bord := e.nz * Etage.T * 0.5 + 3.2
		e.pose_ascenseur(0, -110 + bord, k * HAUT)
		e.pose_ascenseur(0, -110 - bord, k * HAUT)
		_organes(e, k)


## Le cœur de l'étage, pendu au-dessus du carrefour, et les artères qui en partent vers les quatre piliers.
func _organes(e: Etage, k: int) -> void:
	var gris := Color(0.6, 0.63, 0.69)
	var bas := k * HAUT
	var plafond := (k + 1) * HAUT - Etage.EP - 1.6
	var r := 7.0 - k
	var coeur := Vector3(0, bas + 33.0, -110)
	var n := Organes.pompe(r)
	n.position = coeur
	e.add_child(n)
	pompes.append({"noeud": n, "pv": 600.0, "etage": e, "rayon": r})
	var arteres := []
	for i in 4:
		var s: Vector2 = COINS[i]
		var pied := Vector3(s.x * APPUIS[k].x, 0, -110 + s.y * APPUIS[k].y)
		var vers := Vector3(-pied.x, 0, -110 - pied.z).normalized()
		var arrivee := pied + vers * 7.4
		arteres.append([PackedVector3Array([coeur + Vector3(s.x * r * 0.35, r * 0.9, s.y), coeur + Vector3(s.x * 3.5, 14.0, s.y * 3.0),
			Vector3(s.x * 6.5, plafond, -110 + s.y * 8.0), Vector3(pied.x * 0.7, plafond - 0.6, lerpf(-110.0, pied.z, 0.62)), Vector3(arrivee.x, plafond, arrivee.z)]), 1.05, 0.0])
		var a0 := atan2(vers.z, vers.x)
		var tours := []
		for j in 2:  # Autour du pilier, deux veines qui descendent en se croisant.
			var pts := PackedVector3Array()
			for u in 19:
				var a := a0 + j * PI + (1.0 if j else -1.0) * u * 0.6
				pts.append(Vector3(cos(a) * 7.3, plafond - bas - u * (plafond - bas) / 18.0, sin(a) * 7.3))
			tours.append([pts, 0.62, 60.0])
		var veines := Organes.tuyaux(tours, gris.lightened(0.12), 1.6)
		veines.set_meta("organe", true)
		e.piliers[i].add_child(veines)
	for x: float in [-3.4, 3.4]:  # Et deux gaines qui suivent l'avenue au plafond.
		arteres.append([PackedVector3Array([Vector3(x, plafond + 0.6, e.z0 - 2.0), Vector3(x, plafond + 0.2, -84.0), Vector3(x * 1.8, plafond + 0.6, -110.0), Vector3(x, plafond + 0.2, -134.0), Vector3(x, plafond + 0.6, e.z0 - e.nz * Etage.T + 2.0)]), 0.55, 20.0])
	e.add_child(Organes.tuyaux(arteres, gris))


func _teinte(k: int) -> Color:
	return GRIS_NIVEAUX[k][_rng.randi() % 3]


func _immeuble(k: int, x: float, z: float, l: int, p: int, h: int, ant := 0) -> Batiment:
	var b := Batiment.new()
	b.monde = self
	b.fade = true
	b.cote = Batiment.GRAND
	b.position = Vector3(x, k * HAUT, z)
	add_child(b)
	b.genere(l, p, h, Batiment.Mat.ACIER if k == 3 or (l + h) % 3 == 0 else Batiment.Mat.BETON, _teinte(k), Color(0.62, 0.65, 0.7), false, _rng)
	if ant > 0:
		b.antenne(ant, Color(0.5, 0.53, 0.58))
	elif (l + p) % 2 == 0 or h > 22:
		var s := Organes.soufflet(5.0)
		s.position.y = h * b.cote
		s.set_meta("organe", true)
		b.add_child(s)
		_soufflets.append(s)
	if absf(x) > 10.0 and absf(x) < 20.0:
		_veine(b, -signf(x) * (l * b.cote * 0.5 + 0.35), p * b.cote * 0.5 - 1.3, h * b.cote)
	b.finalise()
	batiments.append(b)
	return b


## Une artère sort du trottoir, grimpe la façade côté avenue, et se ramifie d'un angle à l'autre.
func _veine(b: Batiment, x: float, z: float, h: float) -> void:
	var s := 1.0 if _rng.randf() < 0.5 else -1.0
	var tronc := PackedVector3Array([Vector3(x * 1.12, 0.1, z * s), Vector3(x, 3.0, z * s)])
	var chemins := []
	for k in range(1, int(h / 16.0) + 1):
		var y := minf(k * 16.0, h)
		tronc.append(Vector3(x, y, z * s + _rng.randf_range(-0.5, 0.5)))
		if y < h - 9.0:
			chemins.append([PackedVector3Array([Vector3(x, y, z * s), Vector3(x, y + 3.2, z * s * 0.5), Vector3(x, y + 3.6, -z * s * 0.4), Vector3(x, y + 9.0, -z * s)]), 0.24, y])
	tronc.append(Vector3(x, h, z * s))
	tronc.append(Vector3(x * 0.8, h + 0.6, z * s * 0.7))
	chemins.append([tronc, 0.5, 0.0])
	var n := Organes.tuyaux(chemins, Color(0.66, 0.69, 0.75), 1.5)
	n.set_meta("organe", true)
	b.add_child(n)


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


## Tout ce qui borde l'avenue est collé au trottoir : on marche au fond d'un canyon.
func _rez_de_chaussee() -> void:
	for c: Array in [[-14, -14, 5, 5, 34], [14, -14, 5, 5, 40], [-38, -14, 5, 5, 26], [38, -14, 5, 5, 22], [-14, -36, 5, 5, 42], [14, -36, 5, 5, 30], [-38, -36, 5, 5, 36], [38, -36, 5, 5, 33],
			[-14, -58, 5, 5, 18], [14, -58, 5, 5, 19], [-14, -82, 5, 5, 19], [14, -82, 5, 5, 16], [38, -82, 5, 5, 18], [-38, -82, 5, 5, 15],
			[14, -106, 5, 5, 18], [38, -106, 5, 5, 14], [-38, -106, 5, 5, 19], [-14, -130, 5, 5, 17], [14, -130, 5, 5, 19], [-38, -130, 5, 5, 18],
			[-14, -154, 5, 5, 19], [14, -154, 5, 5, 15], [-14, -182, 5, 5, 38], [14, -182, 5, 5, 31], [-38, -182, 5, 5, 28], [38, -182, 5, 5, 41]]:
		_immeuble(0, c[0], c[1], c[2], c[3], c[4])
	_salle(0, "Entrepôt numéro 7", -14, -106, 9, 10, 11)
	for k in 6:
		_pose("etagere", 0, -18.4 if k % 2 else -9.6, -101.5 - (k / 2) * 4.5, PI / 2)
	# Le parking : la même voiture, encore et encore.
	for k in 12:
		_pose("citadine", 0, 31.0 + (k % 4) * 4.6, -124.5 - (k / 4) * 6.0, 0.0, Color(0.62, 0.65, 0.69))
	for k in 14:  # Et le long de l'avenue, garée au millimètre.
		var z := -10.0 - k * 12.6
		if absf(z + 42.8) > 6.0 and absf(z + 177.0) > 6.0:
			_pose("citadine" if k % 3 else "fourgon", 0, 2.6 if k % 2 else -2.6, z, 0.0, Color(0.7, 0.73, 0.77))
	_pose("agglo", 0, 5.2, 1.0, -0.25).ecris("0 habitant. 4 012 jouets à clé", "MORNEVILLE")
	_pose("interdit", 0, -5.2, -2.0, 0.25).ecris("COULEURS INTERDITES\nEmpilé par NORMA")
	_pose("direction", 0, 9.0, 8.0, -0.2).ecris("Ou l'ascenseur, au bout de l'avenue", "Étage 1")
	_pose("danger", 0, 5.4, -98.0, -0.3).ecris("PILIERS INCASSABLES\nVraiment, cette fois")
	for k in 12:
		_pose("lampadaire", 0, 5.7 if k % 2 else -5.7, -6.0 - k * 15.0, PI / 2 * (1.0 if k % 2 else -1.0))


func _bureaux() -> void:
	for c: Array in [[-14, -54, 5, 5, 26], [14, -54, 5, 5, 34], [40, -54, 4, 5, 22], [14, -78, 5, 5, 17], [-14, -78, 5, 5, 19], [40, -97, 5, 4, 28],
			[14, -126, 5, 5, 18], [-14, -148, 5, 4, 16], [14, -148, 5, 4, 19], [40, -122, 5, 4, 20], [-38, -166, 5, 5, 36], [-14, -167, 5, 4, 24], [14, -167, 5, 4, 38], [39, -166, 5, 5, 27]]:
		_immeuble(1, c[0], c[1], c[2], c[3], c[4])
	_salle(1, "Espace ouvert, fenêtres fermées", 15, -102, 9, 9, 10)
	for k in 9:
		_pose("bureau", 1, 10.6 + (k % 3) * 4.4, -98.6 - (k / 3) * 3.4, PI if k % 2 else 0.0)
	_pose("photocopieuse", 1, 20.6, -96.4)
	var musee := _salle(1, "Musée du gris", -16, -102, 8, 9, 10)
	for k in 6:
		_pose("toile", 1, -21.0 if k % 2 else -11.0, -98.0 - (k / 2) * 4.0, PI / 2 * (1.0 if k % 2 else -1.0))
	(bombes as Couleurs).pose_rouleau(musee.position)  # La pièce maîtresse, exposée comme une horreur.
	var cantine := _salle(1, "Cantine sans goût", -16, -125, 8, 10, 10)
	for k in 6:
		_pose("bancgris", 1, -19.0 + (k % 2) * 6.0, -120.5 - (k / 2) * 4.0)
	bombes.pose(cantine.position + Vector3(0, 0, -5.0), true)
	bombes.pose(Vector3(27, HAUT, -112), true)
	_pose("agglo", 1, -5.0, -50.0, 0.2).ecris("Sourire : sur rendez-vous", "BUREAUX")
	_pose("danger", 1, 9.6, -112.5, -0.4).ecris("LE PUITS\nNe pas y jeter d'espoir")
	_pose("direction", 1, -27.0, -51.0, 0.3).ecris("Par la rampe ouest", "Étage 2")
	for k in 6:
		_pose("lampadaire", 1, 5.6 if k % 2 else -5.6, -56.0 - k * 20.0, PI / 2 * (1.0 if k % 2 else -1.0))


func _logements() -> void:
	for c: Array in [[-14, -74, 5, 4, 24], [14, -74, 5, 4, 30], [15, -110, 5, 5, 19], [-32, -110, 2, 6, 17], [32, -110, 2, 6, 15], [31, -74, 3, 4, 20], [-31, -74, 3, 4, 27]]:
		_immeuble(2, c[0], c[1], c[2], c[3], c[4])
	var ecole := _salle(2, "École du silence", -15, -110, 9, 11, 10)
	for k in 9:
		_pose("bureau", 2, -19.4 + (k % 3) * 4.4, -106.0 - (k / 3) * 3.6)
	bombes.pose(ecole.position + Vector3(0, 0, 5.5), true)
	bombes.pose(Vector3(26, HAUT * 2, -110), true)
	# Le parc à regarder : des arbres en tôle, et des bancs tournés vers le mur.
	for k in 14:
		_pose("arbregris", 2, -31.5 + (k % 7) * 10.5, -142.5 - (k / 7) * 8.0)
	for k in 4:
		_pose("bancgris", 2, -26.0 + k * 17.0, -146.5, PI)
	bombes.pose(Vector3(16, HAUT * 2, -146.5), true)
	_pose("interdit", 2, -8.0, -139.0, PI + 0.2).ecris("PARC À REGARDER\nPas trop longtemps")
	_pose("agglo", 2, 5.2, -86.0, 0.2).ecris("Appartements témoins, sans témoin", "LOGEMENTS")
	_pose("direction", 2, -5.2, -84.0, 0.4).ecris("Ascenseur seulement : l'escalier plaisait", "Étage 3")


func _direction() -> void:
	var tour := _immeuble(3, 0, -120, 7, 7, 34, 8)
	tour.nom = "la tour de la Direction"
	for c: Array in [[-20, -92, 4, 4, 14], [20, -92, 4, 4, 19], [-20, -126, 4, 4, 22], [20, -126, 4, 4, 16]]:
		_immeuble(3, c[0], c[1], c[2], c[3], c[4])
	_salle(3, "Couleurs confisquées", 0, -97, 9, 9, 9)
	for k in 6:
		_pose("bocaux", 3, -5.1 if k % 2 else 5.1, -93.0 - (k / 2) * 4.0, PI / 2)
	for x: float in [-3.3, 0.0, 3.3]:
		bombes.pose(Vector3(x, HAUT * 3, -98.5), true)
	(bombes as Couleurs).pose_rouleau(Vector3(-20, HAUT * 3, -109))
	_pose("interdit", 3, 6.5, -87.0, -0.2).ecris("COULEURS CONFISQUÉES\nEntrée interdite aux joyeux")
	_pose("agglo", 3, -8.5, -85.0, 0.4).ecris("Essuyez-vous les pieds et le sourire", "DIRECTION")
	for nom_: String in ["Entrepôt numéro 7", "Cantine sans goût", "École du silence"]:
		_chat(salles[nom_])


func _gardes() -> void:
	for p: Array in [[0, 0, -24, 0], [0, -3, -48, 0], [0, 3, -70, 1], [0, -26, -94, 0], [0, 3, -118, 0], [0, 26, -118, 2], [0, 0, -142, 3], [0, -3, -166, 0],
			[1, 0, -56, 0], [1, 4, -66, 1], [1, 28, -66, 0], [1, -27, -92, 3], [1, 9.8, -115, 0], [1, 0, -137, 0], [1, 0, -146, 1], [1, 26, -157, 2],
			[2, 0, -84, 0], [2, 0, -98, 3], [2, 5, -122, 0], [2, 4, -130, 1], [2, -20, -140, 0],
			[3, 12, -84, 3], [3, -11, -84, 1], [3, 14, -108, 0], [3, -14, -112, 0]]:
		ajoute_ennemi(Vector3(p[1], p[0] * HAUT + 0.1, p[2]), p[3])


# --- Le pouls -------------------------------------------------------------------

func _process(dt: float) -> void:
	super(dt)
	var tombes := 0
	var gronde := false
	for e in etages:
		tombes += int(not e.tient())
		gronde = gronde or e.etat == Etage.Etat.GRONDE
	if tombes == 3:  # Plus rien ne bat.
		return
	var avant := pouls
	var battues := 0
	for p in pompes:
		battues += int(p.pv > 0.0)
	pouls += dt * (1.5 if gronde else 0.5 + 0.16 * tombes) * (1.0 if battues > 0 else 0.6 + 0.5 * sin(horloge * 2.3))
	for m in _rythmes:
		m.set_shader_parameter("pouls", fposmod(pouls, 1000.0))
	var u := fposmod(pouls, 1.0)
	var coup := exp(-pow((u - 0.12) / 0.07, 2.0)) + 0.6 * exp(-pow((u - 0.36) / 0.08, 2.0))
	var pres := INF
	for p in pompes:
		if p.pv > 0.0 and p.etage.tient():
			p.noeud.scale = Vector3(1.0 + 0.1 * coup, 1.0 - 0.05 * coup, 1.0 + 0.1 * coup)
			pres = minf(pres, p.noeud.position.distance_to(heros.position))
	if en_jeu and not heros.fige:
		for t: float in [0.12, 0.36]:
			if pres < 95.0 and fposmod(avant, 1.0) < t and u >= t:
				Jeu.son("sol", lerpf(-9.0, -26.0, pres / 95.0) - (4.0 if t > 0.3 else 0.0), 0.42 if t < 0.3 else 0.34)
	# Une respiration pour quatre battements : les toits se soulèvent, puis les rues soufflent.
	var souffle := 0.5 + 0.5 * sin(pouls * TAU * 0.25)
	for s in _soufflets:
		if is_instance_valid(s) and s.visible:
			s.scale.y = 0.72 + 0.55 * souffle
	var q := pouls * 0.25 - 0.25
	if en_jeu and floorf(q) > floorf(avant * 0.25 - 0.25):
		var bas := sol_sous(heros.position)
		var rue := snappedf(heros.position.z - 8.0, 12.0)
		for x: float in [-5.0, 5.0]:
			destruction.poussiere(Vector3(x, bas + 0.4, rue), 1.7, Color(0.9, 0.92, 0.95))
		Jeu.son("vent", -20.0, 0.5)


## Le cœur aussi se casse. Sans lui, la ville a des ratés.
func frappe_zone(centre: Vector3, rayon: float, degats: float, impulsion: Vector3, vient_du_heros := true) -> int:
	var n := super(centre, rayon, degats, impulsion, vient_du_heros)
	for p in pompes:
		if p.pv <= 0.0 or not p.etage.tient() or p.noeud.global_position.distance_to(centre) > rayon + p.rayon:
			continue
		p.pv -= degats
		n += 1
		destruction.poussiere(centre, 2.0, Color(0.9, 0.92, 0.95))
		Jeu.son("ting", 0.0, 0.4)
		if p.pv <= 0.0:
			var ici: Vector3 = p.noeud.global_position
			p.noeud.visible = false
			for k in 16:
				destruction.debris(ici + Vector3(randf_range(-4, 4), randf_range(-4, 4), randf_range(-4, 4)), Color(0.7, 0.73, 0.78), impulsion * 0.4)
			for k in 3:
				destruction.poussiere(ici, 7.0, Color(0.92, 0.94, 0.97))
			destruction.texte(ici, "ARYTHMIE !", Color(0.85, 0.9, 1.0), 4.0)
			secousse(ici, 1.0)
			gagne_xp(500)
			message.emit("Grande pompe cassée. La ville a des palpitations.")
	return n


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

func cache_restes(b: Batiment) -> void:
	for t in b.get_children():
		if t is Label3D or t.has_meta("organe"):
			t.visible = false


func batiment_detruit(b: Batiment) -> void:
	cache_restes(b)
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
	camera.filme(Vector3(112.0 * cote, e.y * 0.8 + 34.0, -14.0), c, 5.2)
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
	sauvegarde.demande()
	var restent := etages.filter(func(x: Etage) -> bool: return x.etat != Etage.Etat.FINI).size()
	create_tween().tween_method(_regle_fadeur, _fadeur, restent / 3.0 * 0.9 + 0.1, 3.0)
	var au_loin := _lointains[restent]
	create_tween().tween_property(au_loin, "position:y", -320.0, 7.0).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	_maj_objectif()


## Les restes du plancher, à plat sur ce qui l'a arrêté. S'il tombe à son tour, ils partent avec.
func _gravats(e: Etage, fond: float, r: Rect2) -> void:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = Formes.new().boite(Vector3(4.2, 0.7, 3.4), Vector3.ZERO, Color.WHITE).maillage()
	mm.instance_count = 100
	for k in 100:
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
	for m in [Formes.materiau(), Formes.materiau_sans_trait(), Formes.materiau_sol(), Organes.matiere(), Batiment.verre()]:  # Même les ombres sont grises.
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
		if _file[k].t <= 0.0 and partis < 1:  # Un seul à la fois : l'image ne doit pas se figer.
			partis += 1
			var x: Dictionary = _file.pop_at(k)
			x.b.ecroule(x.vers)
	if heros.protege and not camera.filme_encore() and not etages.any(func(e: Etage) -> bool: return e.etat == Etage.Etat.TOMBE):
		heros.protege = false
	if Engine.get_physics_frames() % 15 == 0 and en_jeu and not fini and not tombee:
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
			if k > 0:  # Chaque étage atteint devient le point de reprise.
				reprises.ajoute(heros.position, NOMS[k][0].to_lower().replace("étage", "l'étage"))
		_maj_objectif()


# --- Partie ---------------------------------------------------------------------

func places_reprises() -> Array:
	return []


func commence(niveau_depart := 35) -> void:
	partie = -niveau_depart
	heros.position = Vector3(0, 0.1, 9)
	super(niveau_depart)
	camera.pietonne = true
	camera.tangage = 0.1
	if niveau_depart < Puissance.MAX:  # On arrive en cours de jeu : ses points sont déjà répartis, à parts égales.
		while heros.carrure.points > 0:
			heros.carrure.ajoute(heros.carrure.points % 3)
		heros.change_niveau(niveau)
		heros.equipe(Puissance.Arme.POINGS)  # Une camionnette sur l'épaule cacherait les tours.
	if niveau_depart >= Puissance.deblocage(Puissance.Arme.ROULEAU):
		heros.equipe(Puissance.Arme.ROULEAU)
	get_tree().create_timer(6.0, false).timeout.connect(_rassure)


## Il arrive par l'arche, avec sa partie à lui.
func debarque(d: Dictionary, de: String) -> void:
	_pose_retour(de)
	super(d, de)
	camera.pietonne = true
	camera.tangage = 0.1


func accueille() -> void:
	super()
	if _neuve:
		get_tree().create_timer(6.0, false).timeout.connect(_rassure)


## On casse une ville, jamais des gens : autant le dire d'entrée.
func _rassure() -> void:
	if en_jeu:
		message.emit("Personne n'habite ici : que des jouets mécaniques. Tu peux tout casser.")


## Tant de blocs tombent d'un coup qu'il passerait dieu en deux piliers : ici, l'expérience compte moins.
func gagne_xp(n: int) -> void:
	super(ceili(n * 0.3))


func _a_de_la_couleur() -> bool:
	return bombes.stock > 0 or heros._arme_actuelle == Puissance.Arme.ROULEAU


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = null
	if tombee:
		if _objectif != "Morneville : supprimée.":
			_objectif = "Morneville : supprimée."
			objectif_change.emit(_objectif)
		return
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


func grande_quete() -> Dictionary:
	var l := []
	for k in etages.size():
		l.append(["Fais tomber l'étage %d" % (k + 1), not etages[k].tient()])
	l.append(["Finis ce qui reste debout", fini or tombee])
	return {"nom": "Effacer Morneville", "resume": "Une ville entière sans une couleur. Seule la peinture vient à bout de ses piliers.", "etapes": l}


func _victoire() -> void:
	cible = null
	objectif_change.emit("Morneville : supprimée.")
	create_tween().tween_method(_regle_fadeur, _fadeur, 0.0, 2.5)
	_arc_en_ciel()
	for k in 60:
		eclabousse(Vector3(randf_range(-50, 50), 1, randf_range(-185, 0)), 4.0, 1)
	Jeu.son("niveau", 2.0)
	camera.filme(Vector3(20, 26, 16), Vector3(0, 30, -120), 5.0)
	await get_tree().create_timer(5.5).timeout
	heros.fige = true
	ville_tombee.emit()


## Venu par l'arche, il peut rester : la partie continue.
func reste() -> void:
	tombee = true
	fini = false
	heros.fige = false
	sauvegarde.demande()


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
	if heros.position.z > -16.0 or heros.protege or tombee:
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


# --- Sauvegarde ------------------------------------------------------------------

## Pas pendant qu'un étage gronde, tombe ou finit de s'écrouler.
func sauvable() -> bool:
	return _file.is_empty() and not heros.protege and etages.all(func(e: Etage) -> bool: return e.etat == Etage.Etat.TIENT or e.etat == Etage.Etat.FINI)


func sauve() -> Dictionary:
	var d := super()
	d.etages = etages.map(func(e: Etage) -> Dictionary: return e.sauve())
	d.pompes = pompes.map(func(p: Dictionary) -> float: return p.pv)
	d.vus = _vus.keys()
	d.horloge = horloge
	if tombee:
		d.tombee = true
	return d


func charge(d: Dictionary) -> void:
	super(d)
	_pose_retour(d.get("retour", ""))
	camera.pietonne = true
	camera.tangage = 0.1
	if d.carte != _signature():
		return
	horloge = d.horloge
	for k: int in d.vus:
		_vus[k] = true
	var restent := 3
	for k in 3:
		var e := etages[k]
		e.charge(d.etages[k])
		if e.etat == Etage.Etat.FINI:
			restent -= 1
			_lointains[restent].position.y = -320.0
			_gravats(e, e.haut() - Etage.EP, Rect2(e.x0, e.z0 - e.nz * Etage.T, e.nx * Etage.T, e.nz * Etage.T))
		pompes[k].pv = d.pompes[k]
		pompes[k].noeud.visible = d.pompes[k] > 0.0
	tombee = d.get("tombee", false)
	if restent < 3:
		_regle_fadeur(0.0 if tombee else restent / 3.0 * 0.9 + 0.1)


func reprend(d: Dictionary) -> void:
	super(d)
	camera.pietonne = true
