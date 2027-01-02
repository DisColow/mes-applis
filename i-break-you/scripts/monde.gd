class_name Monde
extends Node3D
## La première région, en monde ouvert : le hameau et son vallon à l'ouest, puis la Grande Plaine (plaine.gd), ses quatre
## contrées, ses villages, ses camps et ses repères géants. La ville et le siège de NORMA sont dans la dernière région : normopole.gd.

signal niveau_monte(niveau: int, nouvelle_arme: bool)
signal objectif_change(texte: String)
signal voyage(vers: String)  ## Il vient de passer sous un portail.
signal message(texte: String)
signal gagne
signal machine_reveillee
signal machine_vaincue
signal defi_annonce(titre: String, sous: String)
signal objet_trouve(o: int)
signal armee_vaincue
signal ville_tombee
signal mission_commence(m: Mission)

const BORD_X := 58.0
## Où se tiennent les mamies du village, avec la couleur de leur robe et de leur gilet.
const PLACES_HABITANTS := [[5.5, -8.0, [Color("8a4fb5"), Color("19a3a3")]], [-6.5, -44.0, [Color("d9512c"), Color("f2b632")]], [6.5, -52.0, [Color("2f7fc4"), Color("e0669a")]]]
const DEBUT_Z := 14.0
const FOND_Z := -312.0
const VERS_VALLEE := Vector2(-43, 5)  ## Le portail du hameau vers la Vallée des cascades.
const CAP_VALLEE := PI / 2
const VERS_CHUTT := Vector2(872, -118)  ## Tout au bout de la grande forêt : on y va en planche.
const VERS_NORMOPOLE := Vector2(872, -700)  ## Derrière le réveil, tout au fond : la porte de la dernière région.
const GRANDE_ANTENNE := Vector2(800, -655)  ## Elle empêche le réveil géant de sonner.
const VERS_POURSUITE := Vector2(137, -61)  ## À l'entrée de la plaine, près de la première porte du tour.
const VILLE_Z := -155.0  ## Au-delà, le sol est pavé.
const SOLEIL := Vector3(-0.5, 0.72, 0.45)  ## D'où vient la lumière.
const GRIS := [Color(0.6, 0.7, 0.92), Color(0.74, 0.67, 0.9), Color(0.9, 0.82, 0.86), Color(0.56, 0.78, 0.86)]

var heros := Heros.new()
var ambiance := Environment.new()
var camera := CameraSuivi.new()
var destruction := Destruction.new()
var projectiles := Projectiles.new()
var attaques := GrossesAttaques.new()
var zones := Zones.new()
var explosions := Explosions.new()
var epaves := Epaves.new()
var bombes := Bombes.new()
var butin := Butin.new()
var casse := Casse.new()
var voisinage := Voisinage.new()
var fautif := true  ## Faux pendant qu'un coup des ennemis porte : les habitants ne le reprochent pas au héros.
var mission: Mission  ## Seulement pendant la première mission.
var siestes := 0
var _dormait := false
var recherche := Recherche.new()
var reprises := Reprises.new()
var sauvegarde := Sauvegarde.new()
var zone := "monde"  ## Quelle carte du jeu c'est (voir Mondes).
var retour := ""  ## Dans une carte à histoire (Chutt, Morneville) : la zone d'où il est venu par une arche. Vide : lancée du menu.
var poursuite_faite := false  ## Il est revenu entier de la course-poursuite, dans cette partie.
var _neuve := false  ## Il découvre cette zone.
var ailleurs := {}  ## Les autres zones visitées pendant cette partie, telles qu'on les a laissées : id -> sauvegarde.
var portails: Array[Portail] = []
var partie := 0  ## Le code du mode, celui d'Interface.demarre.
var histoire := false  ## Vrai dans le mode histoire, du début (debut.gd) à la suite, dans ce monde-ci.
var _modele := {}  ## Le monde tel qu'il vient d'être construit : c'est par leur rang qu'une sauvegarde nomme les choses.
var pieces := 0
var magasins: Array[Magasin] = []
var livraisons := Livraisons.new()
var guichet: Guichet  ## Le stand des défis, dans le hameau.
var defis_payes := {}  ## Défi -> médaille déjà payée dans cette partie (voir Guichet.paie).
var plan: Carte  ## Les retouches de l'éditeur, dans ce monde-ci seulement (ni Morneville, ni Chutt).
var elements: Array[Dictionary] = []  ## Dans l'éditeur : tout ce qui peut être pris à la souris.
var rang_ajouts := 0  ## Dans l'éditeur : après combien de replats viennent ceux de ses bâtiments.
var _couches := []  ## Les objets posés pendant la construction : [objet, x, z, rotation, place].
var _fixe := true  ## Ce qui se pose en ce moment appartient à l'histoire : l'éditeur n'y touche pas.
var _cles := {}
var _jetes: Array[Node] = []
var passages := Passages.new()
var barrages := Barrages.new()
var quetes := Quetes.new()
var camps := Camps.new()
var _magasin_dit := false
var structures: Array[Structure] = []
var prises := Prises.new()
var montagne := Montagne.new()
var sol := Sol.new()
var finesse := Finesse.new()
var plaine := Plaine.new()
var contrees := Contrees.new()  ## Les contrées de la plaine : villages, repères géants, lieux à découvrir.
var village: Village  ## Seulement sur la grande carte.
var boite := Rect2(Carton.COIN, Carton.FIN - Carton.COIN)  ## Les parois de ce carton-là.
var carton := false  ## Cette mapmonde-ci est dans un carton (voir carton.gd). Jamais Morneville, Chutt ni le début de l'histoire.
var eau := Eau.new()
var herbes: Array[Herbes] = [Herbes.gazon(), Herbes.touffes()]
var armee: Armee  ## Seulement dans le mode « Armée géante ».
var nuages: Array[MeshInstance3D] = []
var batiments: Array[Batiment] = []
var ennemis: Array[Ennemi] = []
var objets: Array[Objet] = []
var surprises: Array[Surprise] = []  ## Celles des attractions (voir Amusements).
var billes: Array[Billes] = []
var objets_partis: Array[Objet] = []
const NIVEAU_MACHINE := 12  ## Avec la masse de chantier.
const NIVEAU_SIEGE := 25
const DEPART_VILLE := 23  ## En jeu libre, à partir de ce niveau, on part de Normopole.
var niveau := 1
var xp := 0
var blocs_casses := 0
var ennemis_envoles := 0
var chats_sauves := 0
var chats_total := 0
var temps := 0.0
var bulles := 0
var fini := false
var en_jeu := false
var machine: Machine
var visee := Visee.new(self)
var rencontre := false  ## Partie lancée directement sur la machine, depuis le menu.
var cible: Node3D  ## Prochain bâtiment ou machine à abattre (null tant qu'il faut juste devenir costaud).
var _antennes: Array[Batiment] = []
var _chats: Array[Dictionary] = []
var habitants: Array[Habitant] = []
var _renfort := 6.0
var _rng := RandomNumberGenerator.new()
var _soleil := DirectionalLight3D.new()
var _objectif := ""
var _arret := false
var couleur := false  ## Vrai le temps d'un coup de peinture : le fadamantium cède.
var sans_arret := false  ## Essais accélérés : le temps ralenti y fausserait les durées.


func _ready() -> void:
	_rng.seed = 20261226
	_ambiance()
	_terrain()
	destruction.monde = self
	add_child(destruction)
	projectiles.monde = self
	add_child(projectiles)
	zones.monde = self
	add_child(zones)
	attaques.monde = self
	add_child(attaques)
	explosions.monde = self
	add_child(explosions)
	epaves.monde = self
	add_child(epaves)
	butin.monde = self
	add_child(butin)
	bombes.monde = self
	add_child(bombes)
	prises.monde = self
	add_child(prises)
	_montagnes()
	heros.monde = self
	heros.fige = true
	heros.position = Vector3(0, 0.1, 6)
	add_child(heros)
	heros.tourne_vers(Vector3(-0.35, 0, 1))
	heros.change_niveau(1)
	camera.monde = self
	add_child(camera)
	camera.make_current()
	_construit()
	quetes.monde = self
	add_child(quetes)
	recherche.monde = self
	add_child(recherche)
	reprises.monde = self
	add_child(reprises)
	finesse.monde = self
	add_child(finesse)
	_modele = {"batiments": [], "objets": [], "structures": [], "ennemis": [], "chats": chats_total}
	for l: Array in [["batiments", batiments], ["objets", objets], ["structures", structures], ["ennemis", ennemis]]:
		_modele[l[0]].append_array(l[1])
	sauvegarde.monde = self
	add_child(sauvegarde)


func _montagnes() -> void:
	montagne.monde = self
	add_child(montagne)


func _ambiance() -> void:
	Formes.materiau_sol().set_shader_parameter("camps", PackedVector4Array([Vector4.ZERO, Vector4.ZERO, Vector4.ZERO, Vector4.ZERO]))
	Formes.materiau_sol().set_shader_parameter("falaise", 0.0)
	Formes.materiau_sol().set_shader_parameter("fadeur", 0.0)  # Partagé : la ville grise a pu le changer.
	var env := ambiance
	var ciel := Sky.new()
	var mat := ShaderMaterial.new()
	mat.shader = load("res://ombrages/ciel.gdshader")
	mat.set_shader_parameter("vers_soleil", SOLEIL)
	mat.set_shader_parameter("taches", Formes.taches())
	ciel.sky_material = mat
	ciel.radiance_size = Sky.RADIANCE_SIZE_64
	env.background_mode = Environment.BG_SKY
	env.sky = ciel
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color.BLACK  # L'ombre est un aplat, dans ombrages/encre.gdshaderinc.
	env.fog_enabled = true
	env.fog_mode = Environment.FOG_MODE_DEPTH
	env.fog_light_color = Color(0.7, 0.87, 1.0)
	env.fog_depth_begin = 70.0
	env.fog_depth_end = 340.0
	env.fog_density = 0.7
	env.fog_sky_affect = 0.0
	env.tonemap_mode = Environment.TONE_MAPPER_LINEAR
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)
	_soleil.look_at_from_position(Vector3.ZERO, -SOLEIL)
	_soleil.light_color = Color(1, 0.95, 0.83)
	_soleil.light_energy = 0.54
	_soleil.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL
	_soleil.directional_shadow_max_distance = 75.0
	_soleil.shadow_blur = 0.2
	add_child(_soleil)
	regle_ombres()


func regle_ombres(actives: bool = Jeu.reglages.ombres) -> void:
	_soleil.shadow_enabled = actives


## Les montagnes tout autour d'une petite carte, qu'on ne fait que regarder.
func _cretes() -> void:
	var bruit := FastNoiseLite.new()
	bruit.seed = 4
	bruit.frequency = 0.012
	var pas := 13.0
	var haut := func(x: float, z: float) -> float:
		var dehors := maxf(absf(x) - BORD_X - 8.0, maxf(z - DEBUT_Z - 14.0, FOND_Z - 10.0 - z))
		if dehors <= 0.0:
			return 0.0
		return (0.5 + 0.5 * bruit.get_noise_2d(x * 1.5, z * 1.5) + 0.3 * sin(x * 0.3 + z * 0.21)) * minf(dehors * 0.75, 46.0)
	const NI := 25
	const NJ := 41
	var hs := PackedFloat32Array()
	for j in NJ:
		for i in NI:
			hs.append(haut.call(-156.0 + i * pas, 100.0 - j * pas))
	var normale := func(i: int, j: int) -> Vector3:
		return Vector3(hs[j * NI + maxi(i - 1, 0)] - hs[j * NI + mini(i + 1, NI - 1)], pas * 2.0, hs[mini(j + 1, NJ - 1) * NI + i] - hs[maxi(j - 1, 0) * NI + i]).normalized()
	var g := Formes.new()
	for i in NI - 1:
		for j in NJ - 1:
			if i >= 7 and i < 17 and j >= 6 and j < 32:
				continue  # La zone de jeu, gérée par Sol.
			var p: Array[Vector3] = []
			var n4: Array[Vector3] = []
			var c4: Array[Color] = []
			for d: Vector2i in [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]:
				var q := Vector3(-156.0 + (i + d.x) * pas, hs[(j + d.y) * NI + i + d.x], 100.0 - (j + d.y) * pas)
				p.append(q)
				n4.append(normale.call(i + d.x, j + d.y))
				c4.append(teinte_relief(sol._herbe(q.x, q.z), q.y))
			for t: Array in [[0, 3, 2], [0, 2, 1]]:
				g.lisse3([p[t[0]], p[t[1]], p[t[2]]], [n4[t[0]], n4[t[1]], n4[t[2]]], [c4[t[0]], c4[t[1]], c4[t[2]]])
	var n := g.noeud(false)
	n.material_override = Formes.materiau_sol()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(n)


static var _maille_decor: Array[ArrayMesh] = []


## La couleur du relief qu'on ne fait que regarder, à l'ouest et au nord du vallon.
static func teinte_decor(x: float, y: float, z: float, pente: float) -> Color:
	var c := Color(0.48, 0.78, 0.38).lerp(Color(0.93, 0.76, 0.36), smoothstep(-205.0, -290.0, z))
	c = c.lerp(Color(0.92, 0.6, 0.32), smoothstep(10.0, 30.0, y) * (0.5 + 0.5 * sin(x * 0.05 + z * 0.03)))
	c = c.lerp(Color(0.66, 0.56, 0.8, 0.0), smoothstep(0.86, 0.72, pente))
	return c.lerp(Color(1, 1, 1, 0.0), smoothstep(42.0, 50.0, y))


## Les montagnes tout autour du hameau et du vallon : la suite du relief de la plaine (voir relief.gd). On ne fait que les regarder.
func _decor() -> void:
	if _maille_decor.is_empty():
		for bout in 3:  # Trois morceaux, pour ne dessiner que ce qu'on regarde.
			var g := Formes.new()
			for j in range([0, 38, 84][bout], [38, 84, Relief.NZ - 1][bout]):
				for i in Relief.DEBUT:
					var zs := Plaine.Z0 - j * Relief.PAS
					if i >= 18 and zs - Relief.PAS < Sol.Z0 and zs > FOND_Z - 4.0 and (zs <= Sol.Z0 and zs - Relief.PAS >= FOND_Z - 4.0):
						continue  # Le hameau et son vallon, gérés par Sol.
					var p: Array[Vector3] = []
					var n4: Array[Vector3] = []
					var c4: Array[Color] = []
					for d: Vector2i in [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]:
						var a := i + d.x
						var b := j + d.y
						var q := Vector3(Relief.X0 + a * Relief.PAS, Relief.a(a, b), Plaine.Z0 - b * Relief.PAS)
						if i >= 18 and zs > Sol.Z0:
							q.z = maxf(q.z, Sol.Z0)
						elif i >= 18 and zs > FOND_Z - 4.0:
							q.z = minf(q.z, FOND_Z - 4.0)
						var n := Vector3(Relief.a(a - 1, b) - Relief.a(a + 1, b), Relief.PAS * 2.0, Relief.a(a, b + 1) - Relief.a(a, b - 1)).normalized()
						p.append(q)
						n4.append(n)
						c4.append(teinte_decor(q.x, q.y, q.z, n.y))
					for t: Array in [[0, 3, 2], [0, 2, 1]]:
						g.lisse3([p[t[0]], p[t[1]], p[t[2]]], [n4[t[0]], n4[t[1]], n4[t[2]]], [c4[t[0]], c4[t[1]], c4[t[2]]])
			_maille_decor.append(g.maillage(false))
			_maille_decor[-1].surface_set_material(0, Formes.materiau_sol())
	for m in _maille_decor:
		var n := MeshInstance3D.new()
		n.mesh = m
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)


func _terrain() -> void:
	carton = Carton.actif()
	plan = Carte.courante()
	_eaux()
	sol.prend(plan)
	plaine.eau = eau
	plaine.prend(plan)
	_decor()
	sol.village = true
	Village.trace(sol)
	Vallon.trace(sol)
	sol.route(-65.0, -3.5, Montagne.PASSAGE + 2.4, Montagne.PASSAGE - 2.4, 0.045, Color(0.95, 0.79, 0.52))
	sol.route(3.5, 45.0, Plaine.PASSAGE + 3.0, Plaine.PASSAGE - 3.0, 0.05, Village.SABLE)
	sol.route(45.0, 65.0, Plaine.PASSAGE + 3.6, Plaine.PASSAGE - 3.6, 0.05, Plaine.GOUDRON)
	sol.monde = self
	add_child(sol)
	plaine.monde = self
	add_child(plaine)
	_nuages_ciel()
	if not carton:
		_mer(Color(0.3, 0.7, 0.95))
	else:
		_met_en_carton()
	if not Carte.edition:  # L'éditeur voit déjà tout, d'en haut.
		var p := Panorama.new()
		p.monde = self
		add_child(p)


## Le carton, sa table et son sous-sol.
func _met_en_carton(theme := "prairie") -> void:
	var c := Carton.new()
	c.monde = self
	c.theme = theme
	add_child(c)


## Les rivières et les lacs de la carte.
func _eaux() -> void:
	eau.monde = self
	eau.prend(plan)
	sol.eau = eau


func _mer(coul: Color) -> void:
	var mer := MeshInstance3D.new()  # Vu d'en haut, le monde est une île.
	var eau := PlaneMesh.new()
	eau.size = Vector2(6000, 6000)
	mer.mesh = eau
	var bleu := StandardMaterial3D.new()
	bleu.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	bleu.albedo_color = coul
	mer.material_override = bleu
	mer.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	mer.position = Vector3(180, -13, -150)
	add_child(mer)


## La carte s'arrête là, au nord, du côté du vallon ; au-delà, les montagnes viennent jusqu'à la plaine.
const PIED := 68.0


func hauteur(x: float, z: float) -> float:
	return plaine.hauteur(x, z) if x > Plaine.X0 else (sol.hauteur(x, z) if x > Montagne.X1 else 0.0)


## Un monde dont le sol n'est ni Sol ni Plaine dit ici la couleur de son herbe ; transparent, il n'en pousse pas.
func herbe_ici(_x: float, _z: float) -> Variant:
	return null


## La même, avant que le sol soit creusé.
func hauteur_neuve(x: float, z: float) -> float:
	return plaine.hauteur(x, z) + plaine.trou(x, z) if x > Plaine.X0 else (sol.hauteur_neuve(x, z) if x > Montagne.X1 else 0.0)


## De l'herbe en bas, de la roche mauve plus haut, puis la neige : les couleurs se fondent.
static func teinte_relief(bas: Color, y: float, roche := 14.0, neige := 27.0) -> Color:
	var c := bas.lerp(Color(0.3, 0.68, 0.45, bas.a), smoothstep(0.5, 6.0, y))
	c = c.lerp(Color(0.6, 0.55, 0.8, 0.0), smoothstep(roche - 5.0, roche + 2.0, y))
	return c.lerp(Color(1, 1, 1, 0.0), smoothstep(neige - 2.0, neige + 2.0, y))


## L'endroit de la carte le plus proche, à la même hauteur : ailleurs, ce n'est que du décor.
func jouable(p: Vector3) -> Vector3:
	var mieux := p
	var loin := INF
	var ouvertes := passages.zones()
	ouvertes.append_array([Rect2(-BORD_X, barrages.nord(), BORD_X + barrages.est(), DEBUT_Z - barrages.nord()),
			Rect2(Montagne.X0 + 0.7, Montagne.Z1 + 1.6, -BORD_X - Montagne.X0 - 0.7, Montagne.Z0 - Montagne.Z1 - 3.2)])
	if barrages.plaine_ouverte():
		ouvertes.append(Rect2(BORD_X, Plaine.Z1 + _marge(), Plaine.X1 - _marge() - BORD_X, Plaine.Z0 - Plaine.Z1 - 2.0 * _marge()))
	for r in ouvertes:
		var q := Vector3(clampf(p.x, r.position.x, r.end.x), p.y, clampf(p.z, r.position.y, r.end.y))
		if q.distance_to(p) < loin:
			loin = q.distance_to(p)
			mieux = q
	return mieux


## Jusqu'où l'on s'approche du bord de la plaine : au pied des crêtes, ou contre la paroi du carton.
func _marge() -> float:
	return Carton.MARGE if carton else 12.0


## En vol : libre au-dessus des crêtes, mais on ne redescend que sur la carte.
func borne_vol(avant: Vector3, p: Vector3) -> Vector3:
	if avant.y < Envol.LIBRE - 1.0 and p.y < Envol.LIBRE:
		var q := jouable(p)
		return Vector3(q.x, p.y, q.z)
	p.x = clampf(p.x, Montagne.X0 - 60.0, Plaine.X1 + 60.0)
	p.z = clampf(p.z, Plaine.Z1 - 60.0, Plaine.Z0 + 60.0)
	if carton:
		p = Carton.dedans(p, boite)
	if p.y < Envol.LIBRE and jouable(p).distance_to(p) > 0.05:
		p.y = Envol.LIBRE
	return p


## Hauteur du sol sous un point. Au mont Bobo, il y a plusieurs étages les uns au-dessus des autres.
func sol_sous(p: Vector3) -> float:
	if p.x > Montagne.X1:
		var y := hauteur(p.x, p.z)
		for s in structures:
			if s is Pont:
				var d: float = s.dessus(p.x, p.z)
				if d > y and p.y > d - 0.7:
					y = d
		return y
	var q := PhysicsRayQueryParameters3D.create(p + Vector3.UP * 1.2, Vector3(p.x, -1, p.z), 1)
	var r := get_world_3d().direct_space_state.intersect_ray(q)
	return 0.0 if r.is_empty() else r.position.y


## Le sol sous un point, ou la surface de l'eau s'il est au-dessus.
func dessus_sous(p: Vector3) -> float:
	var y := eau.surface(p.x, p.z)
	return maxf(sol_sous(p), y) if y != Eau.SEC else sol_sous(p)


## La même, avant que le sol soit creusé.
func neuf_sous(p: Vector3) -> float:
	return hauteur_neuve(p.x, p.z)


## Un coup sur du fadamantium sans couleur : ça sonne, et c'est tout. La ville grise y répond (voir ville_grise.gd).
func tinte(_pos: Vector3) -> void:
	pass


## Du fadamantium vient de céder à la couleur.
func peint(_b: Batiment, _pos: Vector3) -> void:
	pass


## Ce qui s'affiche au-dessus de la cible quand ce n'est ni un bâtiment ni la machine.
func hauteur_cible() -> float:
	return machine.hauteur() + 0.6 if cible == machine else 7.0


## Ramène une position dans le monde : la carte du départ, plus la plaine à l'est.
func borne(avant: Vector3, p: Vector3) -> Vector3:
	var la := passages.borne(avant, p)
	if la != Vector3.INF:
		return la
	if p.x < -BORD_X and p.z < Montagne.Z0 - 1.5 and p.z > Montagne.Z1 + 1.5:
		p.x = maxf(p.x, Montagne.X0 + 0.6)
		return p
	if avant.x < -BORD_X - 1.0:  # Il longe le bord du vallon.
		p.z = clampf(p.z, Montagne.Z1 + 1.51, Montagne.Z0 - 1.51)
		return p
	p.x = clampf(p.x, -BORD_X, Plaine.X1 - _marge() if barrages.plaine_ouverte() else barrages.est())
	var fond := barrages.nord()
	if p.x > BORD_X:
		if p.z < fond or p.z > DEBUT_Z:
			p.x = maxf(p.x, PIED)
		p.z = clampf(p.z, Plaine.Z1 + _marge(), Plaine.Z0 - _marge())
	elif p.z != clampf(p.z, fond, DEBUT_Z):
		if avant.x > BORD_X:  # Il revient de la plaine par la crête : la crête s'arrête là.
			p.x = PIED
		else:
			p.z = clampf(p.z, fond, DEBUT_Z)
	return p


func _nuages_ciel() -> void:
	for k in 26:
		var f := Formes.new()
		f.lisse()
		for j in 4:  # Un ventre presque plat, et des bouillons dessus.
			var x := j * 8.0 - 12.0
			var gros := _rng.randf_range(0.7, 1.1) * (1.0 if j in [1, 2] else 0.7)
			f.boule(Vector3(9, 3.2, 6.5) * gros, Vector3(x, 0, _rng.randf_range(-3, 3)), Color(0.97, 0.97, 1.0, 0.0), 6, 4)
			f.boule(Vector3(5.5, 5.5, 5) * gros, Vector3(x + _rng.randf_range(-2, 2), 3.6 * gros, _rng.randf_range(-2, 2)), Color(1, 1, 1, 0.0), 6, 4)
		if carton:  # Du coton, pendu à un fil.
			f.boite(Vector3(0.3, 260, 0.3), Vector3(0, 132, 0), Color(0.96, 0.93, 0.88, 0.0))
		var n := f.noeud(false)
		n.material_override = Formes.materiau_sol()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.position = Vector3(_rng.randf_range(-150, 150), _rng.randf_range(62, 88), 40.0 - k * 26.0)
		if k >= 16:
			n.position = Vector3(110.0 + (k - 16) * 82.0, n.position.y + 16.0, _rng.randf_range(-720, 90))
		add_child(n)
		nuages.append(n)


## Le coup est si fort que les nuages s'écartent.
func ecarte_nuages(pos: Vector3, dir: Vector3) -> void:
	for n in nuages:
		var d := n.position - pos
		d.y = 0
		var devant := d.dot(dir)
		if devant < -30.0 or devant > 230.0:
			continue
		var cote := d - dir * devant
		if cote.length() > 90.0:
			continue
		var vers := cote.normalized() if cote.length() > 1.0 else dir.cross(Vector3.UP)
		var tw := n.create_tween().set_trans(Tween.TRANS_EXPO).set_ease(Tween.EASE_OUT)
		tw.tween_interval(clampf(devant * 0.004, 0.0, 0.7))
		var la := n.position + vers * (110.0 - cote.length()) + dir * 25.0
		tw.tween_property(n, "position", Carton.dedans(la, boite) if carton else la, 1.6)


## Arrache le sol : cuvette, plaques de terre qui volent, et tout ce qui était posé dessus tombe.
func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	plaine.creuse(pos.x, pos.z, rayon, profondeur)
	for h in herbes:
		h.refait(pos, rayon * 1.4)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)
	for b in batiments:
		if b.restants > 0 and not barrages.abrite(b.position) and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, b.position.y + 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return (sol.trou(x, z) if x < Plaine.X0 else plaine.trou(x, z)) > 0.8)
	for o: Objet in objets.duplicate():
		if not o._parti and (sol.trou(o.position.x, o.position.z) > 0.6 if o.position.x < Plaine.X0 else plaine.trou(o.position.x, o.position.z) > 0.6):
			o.encaisse(999.0, dir * 8.0 + Vector3.UP * 6.0, self)


func _batiment(x: float, z: float, l: int, p: int, h: int, mat: Batiment.Mat, coul: Color, toit: Color, pignon: bool, ant := 0, nom_ := "", modele := "") -> Batiment:
	var cle := _cle("batiment", x, z)
	var place := [x, z, 0.0]
	var fiche := {"l": l, "p": p, "h": h, "mat": mat, "mur": coul, "toit": toit, "pignon": pignon, "ant": ant, "nom": nom_}
	if modele:  # Une maison en objet de la cave.
		var e := Metiers.emprise(modele, 0)
		l = e.x
		p = e.y
	if cle != "" and plan.bouge.has(cle):
		place = plan.bouge[cle]
		if Carte.quart(place[2]) % 2:
			var q := l
			l = p
			p = q
	var b := Batiment.new()
	b.monde = self
	b.nom = nom_
	var rang := sol._replats.size()
	b.position = _replat(place[0], place[1], Vector2i(l, p))
	add_child(b)
	if modele:
		_hasard_de(5, 5, 2)
		b.nom = Metiers.FICHES[modele].nom
		var hasard := RandomNumberGenerator.new()
		hasard.seed = hash(modele)
		Callable(Cave, modele).call(b, hasard)
		b.tourne(Carte.quart(place[2]))
	else:
		b.genere(l, p, h, mat, coul, toit, pignon, _rng)
	if ant > 0:
		b.antenne(ant, Color(0.88, 0.2, 0.2))
		_antennes.append(b)
	b.finalise()
	batiments.append(b)
	if cle != "":
		if plan.enleve.has(cle) and nom_ == "" and not Carte.edition:
			b.efface()
		_note({"cle": cle, "genre": "batiment", "quoi": "", "noeud": b, "base": [x, z, 0.0], "rang": rang, "fiche": fiche.merged({"l": l, "p": p}, true)})
	return b


## Fait autant de tirages au sort qu'une maison ordinaire : le reste du décor garde sa place, et les retouches de Po aussi.
func _hasard_de(l: int, p: int, h: int) -> void:
	var b := Batiment.new()
	b.genere(l, p, h, Batiment.Mat.BOIS, Color.WHITE, Color.WHITE, true, _rng)
	b.free()


## La clé d'une chose du monde d'origine, ou rien si l'éditeur ne s'en occupe pas.
func _cle(quoi: String, x: float, z: float) -> String:
	if _fixe or plan == null:
		return ""
	var c := Carte.cle(quoi, x, z)
	_cles[c] = int(_cles.get(c, 0)) + 1
	return c if _cles[c] == 1 else "%s#%d" % [c, _cles[c]]


func _note(e: Dictionary) -> void:
	if Carte.edition:
		elements.append(e)


## Où poser un bâtiment : le sol s'aplanit dessous. Dans la plaine, c'est déjà fait (voir Plaine.prend).
func _replat(x: float, z: float, blocs: Vector2i) -> Vector3:
	if x > Plaine.X0:
		return Vector3(x, plaine.hauteur(x, z), z)
	return Vector3(x, sol.aplanit(Vector2(x, z), Vector2(blocs) * Batiment.T * 0.5), z)


## Une chose ajoutée dans l'éditeur. Son tirage au sort lui est propre : le reste du monde ne bouge pas.
func pose_ajout(a: Dictionary) -> Node3D:
	var n: Node3D
	match a.genre:
		"batiment":
			var de := _rng
			_rng = RandomNumberGenerator.new()
			_rng.seed = int(a.id) * 7919 + 13
			var e := Carte.emprise(a)
			var b := _batiment(a.x, a.z, e.x, e.y, a.h, Carte.MAISONS[a.quoi].mat, a.mur, a.toit, a.pignon)
			_rng = de
			b.camp = Casse.Camp.VILLAGE if a.camp == 0 else Casse.Camp.NORMA
			b.set_meta("ajout", true)
			n = b
		"metier":
			if not Metiers.FICHES.has(a.quoi):
				return null
			n = pose_metier(a.quoi, a.x, a.z, Carte.quart(a.rot))
			n.set_meta("ajout", true)
		"objet":
			n = _objet(a.quoi, a.x, a.z, a.rot)
			if a.quoi in Carte.PANNEAUX:
				n.ecris(a.dessous, a.dessus)
		"ennemi":
			ajoute_ennemi(Vector3(a.x, 0.1, a.z), int(a.quoi))
			n = ennemis[-1]
			n.rotation.y = a.rot
		"portail":
			n = pose_portail(a)
		"decoupe":
			n = Decoupe.new(a)
			n.transform = Transform3D(Basis(Vector3.UP, a.rot), Vector3(a.x, Decoupe.pied(self, a.x, a.z, a.rot, a.l), a.z))
			add_child(n)
	return n


func pose_portail(a: Dictionary) -> Portail:
	var p := Portail.new(a.vers)
	p.monde = self
	if a.vers == Mondes.POURSUITE:
		p.verrou = verrou_poursuite
	elif a.vers == Mondes.NORMOPOLE and zone == "monde":  # De Morneville, on y revient sans permission.
		p.verrou = verrou_normopole
	p.transform = Transform3D(Basis(Vector3.UP, a.rot), Vector3(a.x, hauteur(a.x, a.z), a.z))
	add_child(p)
	portails.append(p)
	return p


## L'arche qui mène à cette zone, si elle existe encore.
func portail_vers(id: String) -> Portail:
	for p in portails:
		if p.vers == id:
			return p
	return null


## Fuir une bête en planche, ça s'apprend : d'abord les deux courses de la plaine.
func verrou_poursuite() -> String:
	var restent := plaine.defis.slice(0, 2).filter(func(d: Plaine.Defi) -> bool: return not d.fini)
	if restent.is_empty():
		return ""
	return "Termine d'abord les deux courses de la plaine." if restent.size() > 1 else "Encore une course à terminer : %s." % String(restent[0].nom).to_lower()


## L'arche du retour, dos au départ, dans une carte à histoire où il est venu à pied. Ne la pose qu'une fois.
func _pose_retour(vers: String) -> void:
	if retour != "" or vers == "":
		return
	retour = vers
	pose_portail({"vers": vers, "x": 0.0, "z": 11.5, "rot": PI})


## Les règles de l'éditeur pour cette carte-ci : pourquoi on ne pose rien là, et où le sol ne se retouche pas.
func refus_ici(x: float, z: float, demi := 0.0) -> String:
	return Carte.refus(x, z, demi)


func fige_ici(x: float, z: float) -> bool:
	return Carte.fige(x, z)


## Un portail du monde d'origine, sauf si l'éditeur l'a déplacé ou retiré.
func _portail_prevu(vers: String, x: float, z: float, rot: float) -> void:
	var cle := _cle("portail-" + vers, x, z)
	if plan.enleve.has(cle) and not Carte.edition:
		return
	var ici: Array = plan.bouge.get(cle, [x, z, rot])
	var p := pose_portail({"vers": vers, "x": ici[0], "z": ici[1], "rot": ici[2]})
	_note({"cle": cle, "genre": "portail", "quoi": "portail", "noeud": p, "base": [x, z, rot], "fiche": {"vers": vers}})


func _pose_ajouts(genres: Array) -> void:
	if "batiment" in genres:
		rang_ajouts = sol._replats.size()
	_fixe = true
	for a in plan.ajoute:
		if Carte.edition:  # L'éditeur les pose lui-même.
			break
		if a.genre in genres and not (a.quoi in ["sapin", "arbre"] and a.x > Plaine.X0):  # Ceux-là sont dans la forêt.
			pose_ajout(a)
	_fixe = false


## Un bâtiment à métier (voir Metiers), avec ses annexes et ce qui est garé devant. Renvoie le principal.
func pose_metier(quoi: String, x: float, z: float, quart := 0) -> Batiment:
	var place := _replat(x, z, Metiers.emprise(quoi, quart))
	return _bati_metier(quoi, place, quart)


func _bati_metier(quoi: String, place: Vector3, quart: int) -> Batiment:
	var demi := Vector2(Metiers.emprise(quoi, quart)) * Batiment.T * 0.5
	var hasard := RandomNumberGenerator.new()  # À lui : le reste du décor garde sa place.
	hasard.seed = hash([quoi, roundi(place.x), roundi(place.z)])
	var tout := Metiers.construit(quoi, quart, self, hasard)
	for b in tout:
		b.position += place
		add_child(b)
		b.finalise()
		batiments.append(b)
	if tout[0].surprise:
		surprises.append(tout[0].surprise)
	for o: Objet in objets.duplicate():  # Un arbre ne pousse pas dans un mur. Ce que l'éditeur a déplacé exprès reste.
		if not o.has_meta("bouge") and Metiers.recouvre(place, demi, o.position):
			objets.erase(o)
			remove_child(o)
			o.queue_free()
	var cap := posmod(quart, 4) * PI / 2
	for a: Array in Metiers.alentours(quoi):
		var p := place + Basis(Vector3.UP, cap) * Vector3(a[1], 0, a[2])
		var o := _objet(a[0], p.x, p.z, cap + a[3], "", a[4] if a.size() > 4 else Color.TRANSPARENT)
		o.camp = tout[0].camp
	return tout[0]


## Quels bâtiments à métier sont ici.
func places_metiers() -> Array:
	return Metiers.PLACES + Contrees.METIERS


## Ceux du monde d'origine, sauf si l'éditeur les a déplacés ou retirés. Dans l'éditeur, c'est lui qui les construit.
func _pose_metiers() -> void:
	for p: Array in places_metiers():
		_fixe = false
		var cle := _cle("metier-" + p[0], p[1], p[2])
		_fixe = true
		var ici: Array = plan.bouge.get(cle, [p[1], p[2], p[3] * PI / 2])
		var quart := Carte.quart(ici[2])
		var rang := sol._replats.size()
		var place := _replat(ici[0], ici[1], Metiers.emprise(p[0], quart))
		if Carte.edition:
			var e := Metiers.emprise(p[0], 0)
			_note({"cle": cle, "genre": "metier", "quoi": p[0], "noeud": null, "base": [p[1], p[2], p[3] * PI / 2], "rang": rang, "fiche": {"l": e.x, "p": e.y, "nom": ""}})
		elif not plan.enleve.has(cle):
			_bati_metier(p[0], place, quart)


## Un objet posé par terre, à plat sur la pente.
func couche(o: Objet, x: float, z: float, rot: float) -> void:
	o.transform = Transform3D(Basis(Vector3.UP, rot), Vector3(x, hauteur(x, z), z))
	if o.modele and o.quoi not in ["lampadaire", "sapin", "arbre"]:
		var pente := Vector3(hauteur(x - 0.8, z) - hauteur(x + 0.8, z), 1.6, hauteur(x, z - 0.8) - hauteur(x, z + 0.8)).normalized()
		o.basis = Basis(Quaternion(Vector3.UP, pente)) * o.basis


## Les replats faits après coup ont changé le sol sous certains objets : on les repose dessus.
func _recouche() -> void:
	for c: Array in _couches:
		if is_instance_valid(c[0]) and not c[0].is_queued_for_deletion() and c[0].transform == c[4]:
			couche(c[0], c[1], c[2], c[3])
	_couches.clear()


## Ici, même les réverbères sont à NORMA.
func chez_norma(x: float, z: float) -> bool:
	return Camps.dedans(Vector2(x, z), 0.0)


## Rien ne pousse ni ne se pose là : un grand barrage a besoin de la place.
func reserve_ici(x: float, z: float) -> bool:
	return Barrages.reserve(x, z)


## Une région entière, avec ses barrages, ses quêtes et ses renforts. Une petite carte à part, non.
func complete() -> bool:
	return passages.is_inside_tree()


## repere : une clé pour l'éditeur, quand sa place dépend d'autre chose.
func _objet(quoi: String, x: float, z: float, rot := 0.0, repere := "", nuance := Color.TRANSPARENT) -> Objet:
	var cle := _cle(repere if repere else quoi, x if repere == "" else 0.0, z if repere == "" else 0.0)
	var base := [x, z, rot]
	var enleve := cle != "" and plan.enleve.has(cle)
	if cle != "" and plan.bouge.has(cle):
		x = plan.bouge[cle][0]
		z = plan.bouge[cle][1]
		rot = plan.bouge[cle][2]
	var o := Objet.cree(quoi, nuance)
	if cle != "" and plan.bouge.has(cle):
		o.set_meta("bouge", true)
	var noye := cle != "" and not plan.bouge.has(cle) and eau.mouille(x, z, 0.8)  # Le décor d'origine laisse la place à l'eau.
	if (noye or enleve) and not Carte.edition:
		_jetes.append(o)
		return o
	couche(o, x, z, rot)
	_couches.append([o, x, z, rot, o.transform])
	if quoi in Casse.DU_VILLAGE and not chez_norma(x, z):
		o.camp = Casse.Camp.VILLAGE
	add_child(o)
	objets.append(o)
	if cle != "":
		_note({"cle": cle, "genre": "objet", "quoi": quoi, "noeud": o, "base": base})
	return o


func _construit() -> void:
	_pose_magasins()  # D'abord : les bâtiments voisins refont ensuite leur replat par-dessus.
	_fixe = false
	_batit()
	_pose_caisses_rouges()
	_peuple_plaine()
	_fixe = true
	_pose_chantier()
	_pose_metiers()
	_pose_ajouts(["batiment", "metier"])
	_fixe = true
	_apres_batiments()
	_recouche()
	_pose_camps()
	sol.construit()
	add_child(eau)
	eau.construit()
	for h in herbes:
		h.monde = self
		add_child(h)
	_pose_machine()
	for k: int in rangs_chats():
		_chat(_debout(k))
		voisinage.pardonne(_debout(k))
	voisinage.monde = self
	add_child(voisinage)
	_installe_lieux()
	_installe_habitants()
	_fixe = false
	for p: Array in gardes_du_debut():
		_ennemi_prevu(Vector3(p[0], 0.1, p[1]), p[2])
	_pose_portails()
	_pose_ajouts(["objet", "ennemi", "portail", "decoupe"])
	_fixe = true
	_pose_guichet()
	for n in _jetes:
		n.free()
	_jetes.clear()


## Le hameau en objets de la cave, les agences de NORMA dans le vallon, et le bois derrière.
func _batit() -> void:
	var murs := [Color(1.0, 0.87, 0.55), Color(1.0, 0.68, 0.45), Color(0.7, 0.9, 0.84)]
	var toits := [Color(0.93, 0.27, 0.25), Color(0.7, 0.36, 0.6), Color(0.2, 0.55, 0.78)]
	for k in 6:
		var m: Array = Village.MAISONS[k]
		_batiment(m[1], m[2], 5, 5, 2, Batiment.Mat.BOIS, murs[k % 3], toits[k % 3], true, 0, "", m[0])
	for k in 14:
		_objet("caisse", _rng.randf_range(-7, 7) + (3.0 if k % 2 else -3.0), -3.0 - k * 3.6, _rng.randf() * TAU)
	for k in 10:
		var s := -1.0 if k % 2 == 0 else 1.0
		if k < 6 or k > 7:  # Pas en travers du ravin.
			_objet("cloture", s * 6.4, -6.0 - (k / 2) * 9.0, PI / 2)
	for b in batiments:
		b.camp = Casse.Camp.VILLAGE  # Tout ce qui suit est à NORMA.
	_batiment(0, -140, 3, 3, 9, Batiment.Mat.BRIQUE, Color(0.85, 0.5, 0.42), Color.WHITE, false, 4, "l'antenne du vallon")
	_batiment(GRANDE_ANTENNE.x, GRANDE_ANTENNE.y, 5, 5, 11, Batiment.Mat.BRIQUE, Color(0.58, 0.6, 0.8), Color.WHITE, false, 6, "la grande antenne")
	_pose_baraques()
	for k in 24:
		var s := -1.0 if k % 2 == 0 else 1.0
		var z := 8.0 - k * 3.3
		var x := s * _rng.randf_range(42 if z < -66 else 22, 55)
		var rot := _rng.randf() * TAU
		if absf(z - Plaine.PASSAGE) > 7.0 and Vector2(x, z).distance_to(VERS_VALLEE) > 7.0 and not Passages.devant(x, z) and not Barrages.reserve(x, z) and not Village.pris(x, z):  # Rien sur la route de la plaine, ni sur le chemin du mont Bobo.
			_objet("arbre", x, z, rot, "", Village.FLEURS[k % 3])  # Des vergers en fleurs, autour du hameau.
	for k in Village.VERGER.size():
		_objet("arbre", Village.VERGER[k][0], Village.VERGER[k][1], k * 2.4, "", Village.FLEURS[k % 3])
	Vallon.meuble(self)
	_objet("interdit", 5.0, -1.0, -0.3).ecris("NORMA\nIci, on ne casse rien. Merci.")
	_objet("agglo", 8.2, 1.6, -0.5).ecris("Bientôt partout", "NORMA")
	_objet("direction", -15.0, 8.5, 0.7).ecris("Vallée des cascades\nBaignade autorisée")
	_objet("agglo", -8.4, -95.0, 0.4).ecris("Ici, on range les gens", "NORMA")


## Ce qui s'appuie sur des bâtiments déjà debout.
func _apres_batiments() -> void:
	village = Village.new()
	village.monde = self
	village.ponts()


func _pose_camps() -> void:
	camps.monde = self
	add_child(camps)


func _pose_machine() -> void:
	montagne.meuble()
	add_child(village)
	machine = Machine.new()
	machine.monde = self
	machine.position = Machine.CHEZ_LUI + Vector3.UP * hauteur(Machine.CHEZ_LUI.x, Machine.CHEZ_LUI.z)
	machine.reveillee.connect(func() -> void: machine_reveillee.emit())
	machine.vaincue_par_heros.connect(_sur_machine_vaincue)
	add_child(machine)


## Les bâtiments qui ont un chaton sur le toit, par leur rang.
func rangs_chats() -> Array:
	return [1, 4] + Contrees.rangs_chats(self)


func _installe_lieux() -> void:
	livraisons.monde = self
	add_child(livraisons)
	passages.monde = self
	add_child(passages)
	barrages.monde = self
	barrages.sur = [Barrages.B.PONT]
	add_child(barrages)
	contrees.monde = self
	add_child(contrees)


func gardes_du_debut() -> Array:
	return [[-6, -58, 0], [7, -88, 0], [-7, -100, 0], [6, -122, 0], [-6, -133, 3], [-22, -186, 0], [18, -214, 1], [-20, -262, 0]]


func _pose_portails() -> void:
	_portail_prevu(Mondes.VALLEE, VERS_VALLEE.x, VERS_VALLEE.y, CAP_VALLEE)
	_portail_prevu(Mondes.CHUTT, VERS_CHUTT.x, VERS_CHUTT.y, -PI / 2)
	_portail_prevu(Mondes.NORMOPOLE, VERS_NORMOPOLE.x, VERS_NORMOPOLE.y, -PI / 2)
	_portail_prevu(Mondes.POURSUITE, VERS_POURSUITE.x, VERS_POURSUITE.y, -PI / 2)


func _pose_guichet() -> void:
	guichet = Guichet.new()
	guichet.monde = self
	guichet.position = sol_pose(Vector2(Guichet.PLACE.x, Guichet.PLACE.z))
	guichet.rotation.y = Guichet.CAP
	add_child(guichet)


## Un ennemi du monde d'origine, sauf si l'éditeur l'a déplacé ou retiré.
func _ennemi_prevu(pos: Vector3, type: int) -> void:
	var cle := _cle("ennemi%d" % type, pos.x, pos.z)
	var base := [pos.x, pos.z, 0.0]
	if plan.enleve.has(cle) and not Carte.edition:
		return
	if plan.bouge.has(cle):
		pos.x = plan.bouge[cle][0]
		pos.z = plan.bouge[cle][1]
	ajoute_ennemi(pos, type)
	if plan.bouge.has(cle):
		ennemis[-1].rotation.y = plan.bouge[cle][2]
	_note({"cle": cle, "genre": "ennemi", "quoi": str(type), "noeud": ennemis[-1], "base": base})


## Le bâtiment de ce rang, ou le plus proche encore là s'il a été enlevé dans l'éditeur.
func _debout(k: int) -> Batiment:
	var b := batiments[k]
	if b.restants > 0:
		return b
	var mieux := b
	var loin := INF
	for x in batiments:
		if x.restants > 0 and x.position.distance_to(b.position) < loin:
			loin = x.position.distance_to(b.position)
			mieux = x
	return mieux


## De quoi percuter dans la plaine : bottes de foin, caisses, barrages de NORMA et quelques voitures.
func _structure(s: Structure, pos: Vector3, cap := 0.0) -> Structure:
	s.monde = self
	s.position = pos
	s.rotation.y = cap
	add_child(s)
	structures.append(s)
	return s


## NORMA s'installe chez les gens : quatre baraques grises au hameau et deux agences dans le vallon.
## C'est là-dessus qu'on tape au début, plutôt que sur les maisons des habitants.
func _pose_baraques() -> void:
	var tirage := _rng.state  # Le reste du décor garde sa place.
	var rouge := Color(0.88, 0.2, 0.2)
	for p: Vector2 in Village.BARAQUES:
		_batiment(p.x, p.y, 4, 4, 2, Batiment.Mat.BOIS, Color(0.6, 0.63, 0.78), rouge, false, 0, "la baraque de NORMA")
	for x: float in [-14.0, 14.0]:
		_batiment(x, -99, 5, 5, 3, Batiment.Mat.BRIQUE, Color(0.55, 0.58, 0.76), rouge, false, 0, "l'agence de NORMA")
	_rng.state = tirage


## Le chantier est en ville (voir Normopole).
func _pose_chantier() -> void:
	pass


## Où sont les étals d'ici.
func places_magasins() -> Array:
	return Magasin.PLACES + [Contrees.ETAL]


func _pose_magasins() -> void:
	for p: Array in places_magasins():
		var x := Magasin.new()
		x.monde = self
		x.enseigne = p[2]
		x.position = p[0] + Vector3.UP * (sol.aplanit(Vector2(p[0].x, p[0].z), Vector2(3.5, 3.5)) if p[0].x < Plaine.X0 else plaine.hauteur(p[0].x, p[0].z))
		x.rotation.y = p[1]
		add_child(x)
		magasins.append(x)


func magasin_proche() -> Magasin:
	for x in magasins:
		if x.proche():
			return x
	return null


## Une caisse rouge collée à un mur, du côté `d` : le bâtiment tombera par là.
func _colle_explosif(rang: int, d: Vector3) -> void:
	var b := batiments[rang]
	var loin: float = (b.taille.x if d.x else b.taille.z) * Batiment.T * 0.5 + 0.9
	_objet("explosif", b.position.x + d.x * loin, b.position.z + d.z * loin, 0.2, "explosif-%d-%d%d" % [rang, d.x, d.z])


## Des caisses explosives au pied des murs, tournées vers le voisin, la caisse suivante ou la rue.
func _pose_caisses_rouges() -> void:
	_colle_explosif(3, Vector3.LEFT)
	_colle_explosif(6, Vector3(0, 0, 1))
	_colle_explosif(7, Vector3(0, 0, 1))
	for b in range(8, batiments.size()):
		if batiments[b].nom == "l'agence de NORMA":
			_colle_explosif(b, Vector3(-signf(batiments[b].position.x), 0, 0))
	for p: Vector2 in [Vector2(-4, -106), Vector2(4.5, -131)]:
		_objet("explosif", p.x, p.y, 0.2)
	_objet("danger", 6.2, -20.5, -0.4).ecris("CAISSES ROUGES\nNe pas taper. Vraiment.")


func _peuple_plaine() -> void:
	_objet("direction", 10.5, Plaine.PASSAGE - 5.2, -0.2).ecris("Planches interdites", "La Grande Plaine")
	var r := plaine.route_boucle
	for k in 9:
		var i := (k * r.size() / 9 + 22) % r.size()
		var t := (r[(i + 1) % r.size()] - r[i]).normalized()
		var cote := Vector2(-t.y, t.x)
		var rot := atan2(t.x, t.y)
		if k % 3 == 0:  # Un barrage, qui ne barrera pas longtemps.
			for c in 4:
				var p := r[i] + cote * (-3.9 + 2.6 * c)
				_objet("cloture", p.x, p.y, rot)
			for s: float in [-1.0, 1.0]:
				var p := r[i] + cote * s * 2.5 + t * 3.0
				_ennemi_prevu(Vector3(p.x, hauteur(p.x, p.y) + 0.2, p.y), 0)
		elif k % 3 == 1:
			for c in 3:
				var p := r[i] + cote * (2.4 + 0.6 * c) + t * (c * 1.5)
				_objet("caisse", p.x, p.y, rot + c)
		else:
			var p := r[i] + cote * 2.8
			_objet("tacot" if k % 2 else "citadine", p.x, p.y, rot)
	for k in 22:
		var a := k * 2.399963
		var p := Vector2(225, -120) + Vector2(cos(a), sin(a) * 0.9) * 13.0 * sqrt(k + 1.0)
		if plaine._loin(p, r, 9.0) and plaine._hors_livraisons(p, 3.4):
			_objet("botte", p.x, p.y, _rng.randf() * TAU)
	Contrees.meuble(self)


func _chat(b: Batiment) -> void:
	var n := Chaton.cree(chats_total % 3 as Chaton.Robe)
	n.scale = Vector3.ONE * 1.5
	n.position = b.position + Vector3(0, b.get_meta("haut", b.taille.y * b.cote), 0)
	add_child(n)
	_chats.append({"noeud": n, "batiment": b, "tombe": false, "sauve": false})
	chats_total += 1


## Trois mamies au village, et une derrière chaque étal. Sans figurines, il n'y a personne : elles n'existent que sous cette forme.
func _installe_habitants() -> void:
	if not Figurine.active():
		return
	for p: Array in PLACES_HABITANTS:
		var n := Habitant.new()
		n.monde = self
		n.teintes = p[2]
		n.position = Vector3(p[0], 0, p[1])
		add_child(n)
		habitants.append(n)
	for x in magasins:
		var n := Habitant.new()
		n.monde = self
		n.marchande = true
		n.teintes = [Color("c2417a"), Color("ffd166")]
		n.position = x.place_marchande()
		add_child(n)
		habitants.append(n)
	for x: Array in livraisons.habitants():  # Celles qui attendent leur colis dans la plaine.
		var n := Habitant.new()
		n.monde = self
		n.teintes = x[1]
		n.position = Vector3(x[0].x, 0, x[0].y)
		add_child(n)
		habitants.append(n)
	for x: Array in Contrees.HABITANTS if contrees.is_inside_tree() else []:
		var n := Habitant.new()
		n.monde = self
		n.teintes = x[1]
		n.position = sol_pose(x[0])
		add_child(n)
		habitants.append(n)
	camps.rappelle_habitants()


## Le réglage « Figurines » s'applique tout de suite, pour comparer.
func regle_figurines() -> void:
	for h in habitants:
		h.queue_free()
	habitants.clear()
	_installe_habitants()
	for e in ennemis:
		if not e.vole:
			e.habille()
	if armee:
		armee.habille()


func ajoute_ennemi(pos: Vector3, type: int) -> void:
	var e := Ennemi.new()
	e.monde = self
	e.type = type as Ennemi.Type
	e.position = Vector3(pos.x, maxf(pos.y, hauteur(pos.x, pos.z) + 0.1), pos.z)
	add_child(e)
	ennemis.append(e)


func retire_ennemi(e: Ennemi) -> void:
	ennemis.erase(e)
	e.queue_free()


## Les bornes posées d'avance (voir Reprises).
func places_reprises() -> Array:
	return Reprises.PLACES


func sol_pose(p: Vector2) -> Vector3:
	return Vector3(p.x, hauteur(p.x, p.y), p.y)


func commence(niveau_depart := 1) -> void:
	if partie == 0 and not rencontre:
		partie = niveau_depart
	heros.fige = false
	heros.tourne_vers(Vector3.FORWARD)
	en_jeu = true
	camera.debut()
	reprises.depart(heros.position)
	if niveau_depart == Puissance.MAX or rencontre or Barrages.leves or heros.position.x > BORD_X:
		barrages.ouvre_tout()
	else:
		barrages.equipe_pour(niveau_depart)
	if niveau_depart > 1:
		xp = Puissance.seuil(niveau_depart)
		niveau = niveau_depart
		heros.carrure.points = niveau - 1
		heros.competences.points = Competences.points_entre(1, niveau)
		heros.competences.rattrape()
		if niveau == Puissance.MAX:  # Le mode Cataclysme donne aussi toute la garde-robe.
			for o in Carrure.OBJETS.size():
				heros.carrure.trouve(o)
			pieces = 600
		heros.change_niveau(niveau)
		for p in 4:
			if heros.pouvoirs.debloque(p):
				heros.pouvoirs.remplis(p)
		niveau_monte.emit(niveau, true)
	_maj_objectif()
	sauvegarde.demande()


## Commence juste devant la machine, avec la première masse.
func commence_rencontre() -> void:
	rencontre = true
	for e: Ennemi in ennemis.duplicate():  # Un duel, sans spectateurs.
		if e.position.z > -95.0:
			retire_ennemi(e)
	heros.position = Vector3(0, hauteur(0, -30) + 0.1, -30)
	commence(NIVEAU_MACHINE)


func commence_mission() -> void:
	partie = -5 if histoire else -3
	heros.planche.verrouillee = histoire  # Elle vient après ce premier village.
	mission = Mission.new()
	mission.monde = self
	mission.prepare()
	commence()
	mission_commence.emit(mission)
	mission.commence()


## Toute l'armée de NORMA, dans la plaine, contre un seul héros au sommet de sa forme.
func commence_armee() -> void:
	camps.range_tout()
	for e: Ennemi in ennemis.duplicate():
		retire_ennemi(e)
	partie = -2
	heros.position = Vector3(200, plaine.hauteur(200, -44) + 0.2, -44)
	armee = Armee.new()
	armee.monde = self
	add_child(armee)
	armee.vaincue.connect(func() -> void:
		objectif_change.emit("Plus personne au bureau.")
		await get_tree().create_timer(3.2).timeout
		armee_vaincue.emit())
	for k in 6:
		var p := Vector2(200 + (k - 2.5) * 24.0, -100.0 - absf(k - 2.5) * 6.0)
		ajoute_ennemi(Vector3(p.x, plaine.hauteur(p.x, p.y) + 0.3, p.y), Ennemi.Type.CHAR)
	for k in 8:
		var a := (k - 3.5) * 0.5
		_objet(["barriere", "sacs", "benne"][k % 3], 200 + sin(a) * 15.0, -44.0 - cos(a) * 15.0, a)
	commence(Puissance.MAX)
	defi_annonce.emit("L'ARMÉE DE NORMA", "%d automates contre un slip" % armee.total)


## Commence sur la planche, à l'entrée de la plaine.
func commence_planche() -> void:
	partie = -1
	heros.position = Vector3(104, hauteur(104, Plaine.PASSAGE) + 0.7, Plaine.PASSAGE)
	commence(NIVEAU_MACHINE)
	heros.tourne_vers(Vector3.RIGHT)
	camera.lacet = -PI / 2
	heros.monte_descend()


## Un nouvel objet : il l'enfile tout de suite si la place est libre.
func trouve(o: int) -> void:
	var c := heros.carrure
	if not c.trouve(o):  # Déjà acheté : il ne perd pas son cadeau.
		butin.lache(Butin.Q.PIECE, heros.position, int(Carrure.OBJETS[o].prix) / 2)
		message.emit("%s : tu l'as déjà. Voilà des pièces à la place." % Carrure.OBJETS[o].court)
		return
	if (c.tete if Carrure.est_casque(o) else c.pieds) < 0:
		c.porte(o)
		heros.habille()
	Jeu.son("pret", 0.0, 0.8)
	objet_trouve.emit(o)


func _sur_machine_vaincue() -> void:
	voisinage.calme(Voisinage.CALME_MACHINE)
	Passages.gagne(Passages.Cle.GRIFFE, self)
	barrages.gagne(Barrages.B.TUNNEL, machine.global_position + Vector3.UP * 2.0)
	trouve(Carrure.Objets.CUVE)
	butin.lache(Butin.Q.PIECE, machine.position, 40)
	butin.lache(Butin.Q.BURGER, machine.position, 3)
	_maj_objectif()
	message.emit("Tamanorme démonté. Garantie annulée.")
	machine_vaincue.emit()


## Frappe tout ce qui se trouve dans une sphère. Renvoie le nombre de choses touchées.
func frappe_zone(centre: Vector3, rayon: float, degats: float, impulsion: Vector3, vient_du_heros := true) -> int:
	var n := 0
	var avant := fautif
	fautif = fautif and vient_du_heros
	for x in surprises:
		n += x.frappe(centre, rayon, impulsion)
	for x in billes:
		n += x.frappe(centre, rayon, impulsion)
	for b in batiments:
		if not barrages.abrite(b.position):
			n += b.frappe(centre, rayon, degats, impulsion)
	fautif = avant
	if n > 0:
		destruction.poussiere(centre, minf(rayon, 4.0) * 0.7, Color(0.88, 0.82, 0.72))
		Jeu.son("casse", -4.0)
	for e: Ennemi in ennemis.duplicate():
		var gros := e.type == Ennemi.Type.CHAR
		if not e.vole and (e.position + Vector3.UP).distance_to(centre) < rayon + (2.0 if gros else 0.8):
			var elan := impulsion
			if not vient_du_heros or elan.length() < 1.0:
				elan = (e.position - centre).normalized() * 7.0 + Vector3.UP * 4.0
			if e.encaisse(degats, elan):
				n += 1
	for x in habitants:
		if (x.position + Vector3.UP).distance_to(centre) < rayon + 0.8:
			x.bouscule()
	for o: Objet in objets.duplicate():
		if o.loin_de(centre) < rayon + 0.9:
			if not vient_du_heros:
				o.use(degats * 2.5, (o.position - centre).normalized() * 6.0 + impulsion, self)
			elif o.encaisse(degats, impulsion, self):
				n += 1
	if vient_du_heros:
		for m: Morceau in destruction.morceaux.duplicate():
			n += m.frappe(centre, rayon)
		n += machine.encaisse(centre, rayon, degats, impulsion)
		n += plaine.frappe(centre, rayon, impulsion)
		n += passages.frappe(centre, rayon) + barrages.frappe(centre, rayon)
		if armee:
			n += armee.frappe(centre, rayon, impulsion)
	for s: Structure in structures.duplicate():
		n += s.frappe(centre, rayon, degats, impulsion)
	n += montagne.frappe(centre, rayon, impulsion)
	destruction.souffle(centre, rayon + 1.0, impulsion)
	return n


## Coup horizontal du héros : un éventail au ras du sol, large mais moins fort que le coup vertical.
func fauche_zone(centre: Vector3, a: Vector3, portee: float, demi_angle: float, degats: float, force: int, couches: int, impulsion: Vector3) -> int:
	var n := 0
	for x in surprises:
		n += x.frappe(centre + a * portee * 0.5, portee * 0.5, a * 9.0)
	for x in billes:
		n += x.frappe(centre + a * portee * 0.5, portee * 0.5, a * 9.0)
	for b in batiments:
		if not barrages.abrite(b.position):
			n += b.fauche(centre, a, portee, demi_angle, degats * 1.3, force, couches, impulsion)
	if n > 0:
		destruction.poussiere(centre + a * portee * 0.5, minf(portee * 0.5, 4.0), Color(0.88, 0.82, 0.72))
		Jeu.son("casse", -2.0, 0.8)
	var dedans := func(p: Vector3, gros: float) -> bool:
		var d := Vector2(p.x - centre.x, p.z - centre.z)
		return absf(p.y - centre.y) < 2.2 and d.length() < portee + gros and (d.length() < gros + 0.6 or absf(d.angle_to(Vector2(a.x, a.z))) < demi_angle + gros / maxf(d.length(), 1.0))
	for e: Ennemi in ennemis.duplicate():
		if not e.vole and dedans.call(e.position + Vector3.UP * 0.8, 1.6 if e.type == Ennemi.Type.CHAR else 0.4) and e.encaisse(degats * 0.8, impulsion):
			n += 1
	for x in habitants:
		if dedans.call(x.position + Vector3.UP * 0.8, 0.4):
			x.bouscule()
	for o: Objet in objets.duplicate():
		if dedans.call(o.global_position + Vector3.UP * 0.6, 0.6) and o.encaisse(degats * 0.8, impulsion, self):
			n += 1
	# Le reste ne connaît que des boules : une seule, qui tient dans l'éventail.
	var r := portee * 0.5
	var c := centre + a * r
	for m: Morceau in destruction.morceaux.duplicate():
		n += m.frappe(c, r)
	n += machine.encaisse(c, r, degats * 0.8, impulsion)
	n += plaine.frappe(c, r, impulsion)
	n += passages.frappe(c, r) + barrages.frappe(c, r)
	if armee:
		n += armee.frappe(c, r, impulsion)
	for s: Structure in structures.duplicate():
		n += s.frappe(c, r, degats, impulsion)
	n += montagne.frappe(c, r, impulsion)
	destruction.souffle(c, r + 1.0, impulsion)
	return n


## Ce qui tombe d'un bâtiment assomme ce qui se trouve dessous. Le héros, lui, a la tête dure.
func ecrase(centre: Vector3, rayon: float, degats: float, vitesse: Vector3) -> void:
	for e: Ennemi in ennemis.duplicate():
		if not e.vole and e.position.distance_to(centre) < rayon + 0.5:
			e.encaisse(degats, (e.position - centre).normalized() * 7.0 + Vector3.UP * 4.0)
	for o: Objet in objets.duplicate():
		if not o._parti and o.global_position.distance_to(centre) < rayon:
			o.encaisse(degats, vitesse * 0.4, self)
	for s: Structure in structures.duplicate():
		s.frappe(centre, rayon, degats, vitesse)
	if machine and machine.active:
		machine.encaisse(centre, minf(rayon, 3.0), minf(degats, 10.0), Vector3.ZERO)


## Des plaques de sol sautent autour d'un atterrissage brutal.
func fissure(pos: Vector3, rayon: float) -> void:
	destruction.plaques(pos, minf(rayon, 7.0), Vector3.ZERO)
	for k in 10:
		var a := k * TAU / 10.0
		var p := pos + Vector3(cos(a), 0, sin(a)) * rayon * randf_range(0.45, 0.9)
		destruction.gravat(p, Sol.ROCHE)


func bloc_casse(pos: Vector3, coul: Color, impulsion: Vector3, gain: int) -> void:
	blocs_casses += 1
	if gain > 0:
		butin.bloc(pos)
	destruction.debris(pos, coul, impulsion * randf_range(0.5, 1.0))
	gagne_xp(gain)


func ajoute_morceau(b: Batiment, indices: PackedInt32Array, elan: Vector3) -> void:
	blocs_casses += indices.size()
	destruction.ajoute_morceau(b, indices, elan)


## Un bâtiment fauché à la base part d'un seul morceau, comme un arbre.
func abat(b: Batiment, indices: PackedInt32Array, vers: Vector3, charniere: Vector3, sans_appui: bool) -> void:
	blocs_casses += indices.size()
	destruction.abat(b, indices, vers, charniere, sans_appui)
	if indices.size() > 30:
		destruction.texte(b.global_position + Vector3.UP * minf(b.taille.y * b.cote * 0.6, 8.0), ["ÇA TOMBE !", "BOIS !", "CHAUD DEVANT !", "ATTENTION LES DOIGTS !"].pick_random(), Color(1, 0.85, 0.2), 1.8)


func batiment_detruit(b: Batiment) -> void:
	if b in _antennes:
		sauvegarde.demande()
		message.emit("%s est tombé%s !" % [b.nom[0].to_upper() + b.nom.substr(1), "" if b.nom.begins_with("le ") else "e"])
		secousse(heros.position, 1.0)
	if b.nom == "l'agence de NORMA":
		barrages.agence_tombee(b)
	if contrees.is_inside_tree():
		contrees.batiment_tombe(b)
	_maj_objectif()


func gagne_xp(n: int) -> void:
	if not en_jeu or n <= 0:
		return
	xp += n
	var nouveau := Puissance.niveau(xp)
	if nouveau > niveau:
		var avant := Puissance.arme(niveau)
		heros.carrure.points += nouveau - niveau
		heros.competences.points += Competences.points_entre(niveau, nouveau)
		niveau = nouveau
		heros.vie = Heros.VIE_MAX
		heros.change_niveau(niveau)
		Jeu.son("niveau", -2.0)
		niveau_monte.emit(niveau, Puissance.arme(niveau) != avant)
		_maj_objectif()


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	if mission:  # Elle a ses propres objectifs.
		mission.maj()
		return
	cible = null
	if armee:
		objectif_change.emit("Renvoie-les tous chez eux")
		return
	var t := prochain_but()
	if fini:
		_victoire()
		return
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


## La suite de l'histoire dans cette région : pose `cible` et dit quoi faire.
func prochain_but() -> String:
	if niveau < NIVEAU_MACHINE and not _antennes[0].detruit and camps.liberes() == 0:
		return "Casse ce qui est à NORMA pour devenir costaud (niveau %d)" % NIVEAU_MACHINE
	var t := ""
	if not machine.vaincue and not _antennes[0].detruit:
		cible = machine
		t = "Démonte le Tamanorme, pièce par pièce"
	elif not _antennes[0].detruit:
		cible = _antennes[0]
		t = "Démolis l'antenne du vallon"
	elif camps.prochain():
		cible = camps.prochain()
		t = "Libère les camps de la plaine (%d sur %d)" % [camps.liberes(), Camps.LIEUX.size()]
	elif not _antennes[1].detruit:
		cible = _antennes[1]
		t = "Démolis la grande antenne, au pied du réveil"
	else:
		cible = portail_vers(Mondes.NORMOPOLE)
		return "Passe la porte de Normopole, derrière le réveil"
	if barrages.devant(cible.global_position) >= 0:  # D'abord, il faut passer.
		cible = barrages.lieux[Barrages.B.PONT].noeud
		t = "Ouvre la route : %s" % String(Barrages.LIEUX[Barrages.B.PONT].mur).to_lower() if barrages.peut(Barrages.B.PONT) else String(Barrages.LIEUX[Barrages.B.PONT].source)
	return t


## La dernière région ne s'ouvre qu'une fois celle-ci réveillée. Ceux qui partent déjà costauds y vont quand ils veulent.
func verrou_normopole() -> String:
	if _antennes[1].detruit or partie >= DEPART_VILLE or Barrages.leves:
		return ""
	return "Fais d'abord sonner le réveil géant : la grande antenne l'en empêche."


## Ce que le carnet montre en grand : nom, résumé et étapes ([texte, faite]). À redéfinir dans un monde à part.
func grande_quete() -> Dictionary:
	return quetes.grande()


func _victoire() -> void:
	objectif_change.emit("Monde sauvé. À peu près.")
	if Jeu.meilleur_temps <= 0.0 or temps < Jeu.meilleur_temps:
		Jeu.meilleur_temps = temps
		Jeu.enregistre()
	await get_tree().create_timer(4.5).timeout
	heros.fige = true
	gagne.emit()


func secousse(pos: Vector3, force: float) -> void:
	camera.secoue(force * clampf(1.4 - pos.distance_to(heros.position) / 60.0, 0.15, 1.0))


func arret_sur_image(duree: float) -> void:
	if _arret or sans_arret:
		return
	_arret = true
	Engine.time_scale = 0.06
	await get_tree().create_timer(duree, true, false, true).timeout
	Engine.time_scale = 1.0
	_arret = false


func _exit_tree() -> void:
	if not eau.is_inside_tree():
		eau.queue_free()
	Engine.time_scale = 1.0


func _process(dt: float) -> void:
	for c in _chats:
		_anime_chat(c, dt)
	for k in range(objets_partis.size() - 1, -1, -1):
		var o := objets_partis[k]
		if o.vieillit(dt):
			objets_partis.remove_at(k)
			objets.erase(o)
			o.queue_free()
	if not en_jeu or fini or heros.fige:
		return
	temps += dt
	if heros.sieste > 0.0 and not _dormait:
		siestes += 1
	_dormait = heros.sieste > 0.0
	if not _magasin_dit and mission == null and pieces >= 40 and armee == null:
		_magasin_dit = true
		message.emit("Josette vend de tout, à gauche dans le hameau.")
	if livraisons.active < 0:  # Personne ne vient embêter un livreur.
		_renfort -= dt
	if _renfort <= 0.0:
		_renfort = 7.5
		_envoie_renfort()


## Ici, les renforts ne viennent que si on les a cherchés : voir recherche.gd. Morneville a les siens.
func _envoie_renfort() -> void:
	pass


## NORMA livre aussi des barrières, au cas où il n'en resterait plus dans le coin.
func _livre_abri() -> void:
	var pres := 0
	for o in objets:
		if o.abri and not o._parti and o.position.distance_to(heros.position) < 24.0:
			pres += 1
	if pres >= 2:
		return
	for essai in 8:
		var a := randf() * TAU
		var p := heros.position + Vector3(cos(a), 0, sin(a)) * randf_range(6.0, 11.0)
		var libre := absf(p.x) < BORD_X - 5.0 and p.z > barrages.nord() + 3.0 and not reserve_ici(p.x, p.z) and sol.hauteur(p.x, p.z) > -0.2 and not eau.mouille(p.x, p.z)
		for b in batiments:
			libre = libre and (b.restants == 0 or not b.boite_englobante().grow(2.5).has_point(Vector3(p.x, 1, p.z)))
		if not libre:
			continue
		var o := _objet(["barriere", "sacs", "benne"].pick_random(), p.x, p.z, -a + PI / 2)
		var bas := o.position.y
		o.position.y = bas + 24.0
		var tw := o.create_tween()
		tw.tween_property(o, "position:y", bas, 0.9).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(func() -> void:
			destruction.poussiere(o.position + Vector3.UP * 0.3, 2.0, Color(0.85, 0.78, 0.65))
			secousse(o.position, 0.25)
			Jeu.son("boum", -8.0, 1.4))
		return


func _anime_chat(c: Dictionary, dt: float) -> void:
	var n: Chaton = c.noeud
	if c.sauve:
		return
	if not c.tombe:
		var b: Batiment = c.batiment
		n.regarde = heros
		n.guette(dt)
		if b.restants < b.total * 0.85:
			c.tombe = true
			n.pose = Chaton.Pose.CHUTE
			Jeu.son("miaou")
		return
	var bas := sol_sous(n.position)
	n.position.y = maxf(bas, n.position.y - dt * 2.6)
	if n.position.y <= bas + 0.01:  # Arrondi : sans marge, certains chatons ne touchaient jamais le sol.
		c.sauve = true
		n.pose = Chaton.Pose.JOIE
		chat_sauve()


func chat_sauve() -> void:
	chats_sauves += 1
	voisinage.calme(Voisinage.CALME_CHAT)
	Jeu.son("miaou", 0.0, 1.2)
	message.emit("Chaton sauvé ! %d/%d" % [chats_sauves, chats_total])
	var cadeaux := [Carrure.Objets.CASSEROLE, Carrure.Objets.CHAUSSONS, Carrure.Objets.CONE, Carrure.Objets.BOTTES]
	if chats_sauves <= cadeaux.size():
		trouve(cadeaux[chats_sauves - 1])


# --- Sauvegarde ------------------------------------------------------------------

## Peut-on prendre une photo maintenant ? Pas pendant une mise en scène, ni tant qu'une récompense est en route.
func sauvable() -> bool:
	return armee == null and (mission == null or mission.sauvable()) and not (machine.vaincue and machine.visible)


## Le monde ordinaire et ce qu'il contient. Morneville et Chutt y ajoutent le leur.
func sauve() -> Dictionary:
	var d := {"partie": partie, "date": Time.get_unix_time_from_system(), "carte": _signature(), "rencontre": rencontre, "histoire": histoire,
		"niveau": niveau, "xp": xp, "pieces": pieces, "blocs": blocs_casses, "envoles": ennemis_envoles, "chats_sauves": chats_sauves, "temps": temps, "siestes": siestes,
		"magasin": _magasin_dit, "chats": _chats.map(func(c: Dictionary) -> Array: return [c.tombe, c.sauve]), "chats_extra": chats_total - int(_modele.chats),
		"batiments": _modele.batiments.map(func(b: Variant) -> Variant: return b.sauve() if is_instance_valid(b) else null),
		"objets": PackedByteArray(_modele.objets.map(func(o: Variant) -> int: return int(is_instance_valid(o) and not o._parti))),
		"structures": PackedFloat32Array(_modele.structures.map(func(s: Variant) -> float: return s.pv if is_instance_valid(s) and not s.tombe else 0.0)),
		"ennemis": PackedByteArray(_modele.ennemis.map(func(e: Variant) -> int: return int(is_instance_valid(e) and not e.vole and e in ennemis))),
		"heros": heros.sauve(), "bombes": bombes.sauve(), "butin": butin.sauve(), "casse": casse.totaux, "sol": sol.sauve(), "eau": eau.sauve(), "voisinage": voisinage.sauve(), "reprises": reprises.sauve()}
	if zone != "monde":
		d.zone = zone
	if retour != "":
		d.retour = retour
	if poursuite_faite:
		d.poursuite = true
	if not ailleurs.is_empty():
		d.ailleurs = ailleurs
	if mission:
		d.mission = mission.sauve()
	if complete():
		d.barrages = barrages.sauve()
		d.quetes = quetes.sauve()
	if passages.is_inside_tree():
		d.machine = machine.vaincue
		d.plaine = plaine.sauve()
		d.montagne = montagne.sommet_atteint
		d.passages = passages.sauve()
		d.camps = camps.sauve()
		d.contrees = contrees.sauve()
		d.defis = defis_payes
	return d


## Une autre carte ? Une mise à jour a déplacé des choses : les rangs de l'ancienne sauvegarde ne veulent plus rien dire.
func _signature() -> int:
	var blocs := 0
	for b: Variant in _modele.batiments:
		if is_instance_valid(b):
			blocs += b.total
	return hash([_modele.batiments.size(), _modele.objets.size(), _modele.structures.size(), _modele.ennemis.size(), plaine.arbres.size(), plaine.boulons.size(), plaine.defis.size(), blocs, RELIEF] + ([plan.empreinte()] if plan and plan.empreinte() else []))


## Remet cette partie-là dans un monde qui vient d'être construit, puis pose le héros à son point de reprise.
func reprend(d: Dictionary) -> void:
	charge(d)
	heros.fige = false
	en_jeu = true
	camera.debut()
	_maj_objectif()
	reprises.ramene()
	_dormait = true  # On le remonte : c'est encore la même panne.
	sauvegarde.herite(d)


## Au retour d'un défi : il reprend devant le stand, sans avoir été en panne. Ou devant l'arche par où il était parti.
func revient_du_defi(d: Dictionary, arche: Portail = null) -> void:
	charge(d)
	var p := arche.sortie() if arche else guichet.devant()
	heros.position = Vector3(p.x, hauteur(p.x, p.z) + 0.1, p.z)
	heros.fige = false
	en_jeu = true
	camera.debut()
	heros.tourne_vers(arche.global_basis.z if arche else guichet.position - heros.position)
	camera.lacet = heros._cap
	_maj_objectif()
	sauvegarde.herite(d)


## On arrive par un portail, au milieu d'une partie. `d` : celle qu'on vient de quitter, dans la zone `de`.
func debarque(d: Dictionary, de: String) -> void:
	var laissee: Dictionary = d.get("ailleurs", {}).get(zone, {})
	_neuve = laissee.is_empty()
	if laissee.is_empty():
		_charge_joueur(d)
	else:  # La zone telle qu'on l'avait laissée, avec le héros tel qu'il est maintenant.
		var e := laissee.duplicate()
		for k: String in JOUEUR:
			e[k] = d[k]
		charge(e)
	ailleurs = d.get("ailleurs", {}).duplicate()
	ailleurs.erase(zone)
	var garde := d.duplicate()
	garde.erase("ailleurs")
	ailleurs[de] = garde
	if complete():  # Le tampon, la griffe et la voix restent à sa ceinture.
		barrages.herite(d.get("barrages", []))
	var vers := Vector3.FORWARD
	heros.position = Vector3(0, hauteur(0, 6) + 0.2, 6)
	for p in portails:
		if p.vers == de:
			heros.position = p.sortie()
			vers = p.global_basis.z
			break
	heros.fige = false
	heros.tourne_vers(vers)
	en_jeu = true
	camera.debut()
	camera.lacet = atan2(-vers.x, -vers.z)
	if laissee.is_empty():
		reprises.depart(heros.position)
	_maj_objectif()
	sauvegarde.demande()


## Une fois l'écran prêt : la zone se présente. Celles qui ont une histoire la commencent ici.
func accueille() -> void:
	defi_annonce.emit(Mondes.nom(zone).to_upper(), "")


const RELIEF := 84  ## À changer quand une version refait le relief : une vieille partie ne doit pas remettre l'ancien.
const JOUEUR := ["partie", "rencontre", "histoire", "niveau", "xp", "pieces", "temps", "siestes", "magasin", "heros"]


func _charge_joueur(d: Dictionary) -> void:
	partie = d.partie
	histoire = d.get("histoire", false)
	niveau = d.niveau
	xp = d.xp
	pieces = d.pieces
	temps = d.temps
	siestes = d.siestes
	_magasin_dit = d.magasin
	heros.charge_partie(d.heros)


func charge(d: Dictionary) -> void:
	ailleurs = d.get("ailleurs", {})
	partie = d.partie
	rencontre = d.rencontre
	histoire = d.get("histoire", false)
	niveau = d.niveau
	xp = d.xp
	pieces = d.pieces
	temps = d.temps
	siestes = d.siestes
	defis_payes = d.get("defis", {})
	poursuite_faite = d.get("poursuite", false)
	_magasin_dit = d.magasin
	heros.charge_partie(d.heros)
	if d.has("quetes"):
		quetes.charge(d.quetes)
	if complete():
		barrages.charge(d.get("barrages", []), niveau)
	if contrees.is_inside_tree():
		contrees.charge(d.get("contrees", {}))
	if d.carte != _signature():  # On garde ses muscles et ses quêtes ; la carte, elle, est neuve.
		message.emit("Le jeu a changé depuis : la carte est comme neuve.")
		if d.has("mission"):
			_recommence_mission()
		return
	blocs_casses = d.blocs
	ennemis_envoles = d.envoles
	chats_sauves = d.chats_sauves
	casse.totaux = d.casse
	sol.charge(d.sol)
	eau.charge(d.get("eau", []))
	for k in d.batiments.size():
		batiments[k].charge(d.batiments[k])
		if batiments[k].detruit:
			cache_restes(batiments[k])
	for k in d.objets.size():
		if not d.objets[k]:
			var o: Objet = _modele.objets[k]
			o._parti = true
			objets.erase(o)
			o.queue_free()
	for k in d.structures.size():
		var s: Structure = _modele.structures[k]
		s.pv = d.structures[k]
		if s.pv <= 0.0:
			s.tombe = true
			s.collision_layer = 0
			structures.erase(s)
			s.queue_free()
	for k in d.ennemis.size():
		if not d.ennemis[k]:
			retire_ennemi(_modele.ennemis[k])
	for k in _chats.size():
		_charge_chat(_chats[k], d.chats[k][0], d.chats[k][1])
	chats_total += d.chats_extra
	bombes.charge(d.bombes)
	voisinage.charge(d.voisinage)
	if d.has("plaine"):
		if d.machine:
			machine.deja_vaincue()
		plaine.charge(d.plaine)
		montagne.charge(d.montagne)
		passages.charge(d.passages)
		camps.charge(d.camps)
	for h in herbes:
		if h.is_inside_tree():
			h.refait(Vector3.ZERO, 10000.0)
	butin.charge(d.butin)
	reprises.charge(d.reprises)
	if d.has("mission"):
		mission = Mission.new()
		mission.monde = self
		mission.prepare()
		mission.charge(d.mission)
		mission_commence.emit(mission)


func _recommence_mission() -> void:
	mission = Mission.new()
	mission.monde = self
	mission.prepare()
	mission.reprise = true
	mission_commence.emit(mission)


func _charge_chat(c: Dictionary, tombe: bool, sauve_: bool) -> void:
	if not tombe:
		return
	var n: Chaton = c.noeud
	c.tombe = true
	c.sauve = sauve_
	n.pose = Chaton.Pose.JOIE if sauve_ else Chaton.Pose.CHUTE
	if sauve_:
		n.position.y = hauteur(n.position.x, n.position.z)


## Ce qui était accroché à un bâtiment disparaît avec lui.
func cache_restes(_b: Batiment) -> void:
	pass
