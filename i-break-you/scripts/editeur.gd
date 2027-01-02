class_name Editeur
extends Node
## L'éditeur de mapmonde, sur PC. Il ouvre le vrai monde du jeu, temps arrêté, et note chaque retouche dans une Carte.
## Rien n'est jamais écrit dans le monde lui-même : la carte change, puis _accorde() remet tout à sa place d'après elle.
## Annuler, c'est donc remettre la carte d'avant.
##   godot --path . -- ouvre-editeur
## L'écran (boutons, palettes, fiches) est dans editeur_vue.gd.

signal change  ## La carte vient de changer.
signal choix_change
signal dit(texte: String, grave: bool)

enum Outil { CHOISIR, BATIMENTS, OBJETS, ENNEMIS, EAU, RELIEF, PEINDRE, FORET }
enum Pinceau { MONTER, BAISSER, LISSER, APLANIR, ORIGINE, COLLINES }

const JAUNE := Color(1.0, 0.82, 0.2)
const ROUGE := Color(0.95, 0.3, 0.25)
const HISTORIQUE := 100
const VERSIONS := 30  ## Anciennes cartes gardées.
const NIVEAUX := [1, 12, 23, 34, 47, 60]


## Une chose qu'on peut prendre à la souris : du monde d'origine (elle a une clé), ou ajoutée (elle a son `ajout`).
class Chose:
	var cle := ""
	var genre := ""
	var quoi := ""
	var noeud: Node3D
	var base := []  ## Sa place d'origine : [x, z, rotation].
	var ajout: Variant  ## Son dictionnaire dans Carte.ajoute, ou null.
	var fiche := {}  ## Taille, matière et couleurs d'un bâtiment d'origine.
	var fiche_faite := {}  ## Pour un ajout : ce que montre son modèle.
	var rang := 0
	var haut := INF  ## Hauteur de son replat.
	var suit: Chose  ## Une caisse explosive collée à un bâtiment.
	var cote := Vector2.ZERO
	var k := -1  ## Son rang dans la forêt.
	var socle := Basis()


static var dossier := ""  ## Vide : Documents/I break you. Les essais en prennent un autre.

var racine: Carte  ## La grande carte, qui porte aussi toutes les zones. C'est elle qui va dans le fichier.
var carte: Carte  ## La carte de la zone ouverte.
var zone := "monde"  ## voir Mondes.
var monde: Monde
var vue: EditeurVue
var partage := Partage.new()
var cam := Camera3D.new()
var choses: Array[Chose] = []
var choix: Array[Chose] = []
var outil := Outil.CHOISIR
var modele := {}  ## Ce qu'on est en train de poser : un ajout sans place.
var pinceau := Pinceau.MONTER
var couleur := 3  ## Rang dans Carte.PEINTURES, ou -1 pour effacer.
var plante := true  ## Le pinceau de forêt plante, ou éclaircit.
var essence := 0  ## Mélangés, sapins, feuillus.
var rayon := 9.0
var force := 0.5
var niveau_essai := 12
var apercu := {}  ## Une étendue d'eau en train d'être réglée : {chose, quoi, v}.
var enregistree := true
var en_essai := false
var _eau_sale := false
var _eau_vue := 0
var _cours := PackedVector2Array()  ## La rivière qu'on est en train de dessiner.
var _pas_cours := 8.0

# La caméra tourne autour d'un point du sol.
var vise := Vector2(0, -30)
var recul := 75.0
var lacet := 0.0
var tangage := -0.95
var _vise := Vector2(0, -30)
var _recul := 120.0
var _lacet := 0.0
var _tangage := -0.95

var _annules: Array[Carte] = []
var _refaits: Array[Carte] = []
var _attente := -1.0
var _fixes: Array[Array] = []  ## Les replats qui ne bougent pas : [rang, centre, demi].
var _batis_fixes: Array[Rect2] = []  ## Les bâtiments de l'histoire : chantier et camps.
var _suiveurs: Array[Dictionary] = []  ## Chatons, drapeaux et bombes posés sur un toit.
var _poses_fixes: Array[Dictionary] = []  ## Bornes, habitants, étals : ils restent au ras du sol.
var _fantome: Node3D
var _rot := 0.0
var _souris := Vector2.ZERO
var _sol := Vector3.ZERO  ## Le point du sol sous la souris.
var _tire := ""  ## Ce que fait la souris tant que le bouton est tenu.
var _depart := Vector3.ZERO
var _depart_ecran := Vector2.ZERO
var _places := {}  ## Au début d'un déplacement : chose -> sa place.
var _avant: Carte
var _trait_change := false
var _palier := 0.0
var _troncs := {}
var _murs: Array[Rect2] = []
var _traits := ImmediateMesh.new()
var _trait_noeud := MeshInstance3D.new()
var _rng := RandomNumberGenerator.new()


static func ou() -> String:
	if dossier != "":
		return dossier
	var d := OS.get_system_dir(OS.SYSTEM_DIR_DOCUMENTS)
	return (d if d != "" else OS.get_user_data_dir()).path_join("I break you")


static func chemin() -> String:
	return ou().path_join("monde.json")


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	get_window().title = "I break you, l'éditeur"
	carte = Carte.ouvre(chemin())
	if carte == null:
		if FileAccess.file_exists(chemin()):  # Illisible : on ne l'écrase pas, on la met de côté.
			DirAccess.rename_absolute(chemin(), chemin() + ".abimee")
		carte = Carte.ouvre(Carte.LIVREE)
	if carte == null:
		carte = Carte.new()
	racine = carte
	_garde_version()
	add_child(partage)
	cam.fov = 45.0
	cam.near = 0.5
	cam.far = 1800.0
	add_child(cam)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.vertex_color_use_as_albedo = true
	m.no_depth_test = true
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	m.render_priority = 120  # Après le trait d'encre, qui repeint tout l'écran.
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	_trait_noeud.mesh = _traits
	_trait_noeud.material_override = m
	_trait_noeud.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_trait_noeud)
	vue = EditeurVue.new()
	vue.editeur = self
	add_child(vue)
	Jeu.reglages.merge({"son": false, "musique": false}, true)
	Jeu.applique_musique()
	_ouvre_monde()


## Seule la grande carte a sa Grande Plaine.
func a_plaine() -> bool:
	return monde.plaine.is_inside_tree()


## Jusqu'où l'on se promène, et ce que montre la petite carte.
func cadre_monde() -> Rect2:
	return Rect2(-130, -385, 635, 445) if a_plaine() else Rect2(-65, -316, 130, 338)


# --- Les zones ------------------------------------------------------------------------

## Range la zone ouverte et ouvre une autre carte du jeu.
func ouvre_zone(id: String) -> void:
	if en_essai or monde == null or id == zone:
		return
	enregistre()
	_ferme_monde()
	await get_tree().process_frame
	_annules.clear()
	_refaits.clear()
	zone = id
	if id != "monde" and not racine.zones.has(id):
		racine.zones[id] = Carte.neuve(id)
	carte = racine if id == "monde" else racine.zones[id]
	modele = {}
	outil = Outil.CHOISIR
	vise = Vector2(0, -20)
	recul = 75.0
	lacet = 0.0
	tangage = -0.95
	_ouvre_monde()
	dit.emit(Mondes.nom(id), false)


func neuve_zone(nom: String, theme: String) -> String:
	var n := 1
	while racine.zones.has("zone%d" % n):
		n += 1
	var c := Carte.neuve("zone%d" % n)
	c.nom = nom if nom.strip_edges() != "" else "Zone %d" % n
	c.theme = theme
	racine.zones[c.zone] = c
	_a_enregistrer()
	return c.zone


## La carte enlevée reste dans les anciennes versions, sur le disque.
func jette_zone(id: String) -> void:
	if id == zone or Mondes.FIXES.has(id):
		return
	enregistre()
	_garde_version()
	racine.zones.erase(id)
	_refait_portails()
	_a_enregistrer()


func renomme_zone(id: String, nom: String) -> void:
	if nom.strip_edges() == "" or Mondes.FIXES.has(id) or racine.zones[id].nom == nom:
		return
	racine.zones[id].nom = nom.strip_edges().left(30)
	_refait_portails()
	_a_enregistrer()


## Leur panneau porte le nom de la zone d'en face.
func _refait_portails() -> void:
	for c in choses:
		if c.genre == "portail":
			c.noeud.queue_free()
			c.noeud = fabrique({"genre": "portail", "vers": vers_de(c)}, monde, monde)
			_pose_noeud(c, place(c))
	choix_change.emit()


## Où peut mener un portail posé ici.
func voisines() -> Array:
	return Mondes.toutes().filter(func(id: String) -> bool: return id != zone and Mondes.visitable(id))


## Choisit où mène un portail. Une zone neuve reçoit tout de suite le portail du retour, près de son départ.
func relie(c: Chose, vers: String) -> void:
	regle(c, "vers", vers)
	if Carte.livree(vers) and not racine.zones.has(vers):
		racine.zones[vers] = Carte.neuve(vers)
	if vers in ["monde", Mondes.CHUTT] or not racine.zones.has(vers):
		return
	var la: Carte = racine.zones[vers]
	if la.ajoute.any(func(a: Dictionary) -> bool: return a.genre == "portail" and a.vers == zone):
		return
	var n := la.ajoute.filter(func(a: Dictionary) -> bool: return a.genre == "portail").size()
	la.ajoute.append({"id": la.neuf_id(), "genre": "portail", "quoi": "portail", "x": 9.0 * ceilf(n / 2.0) * (1.0 if n % 2 else -1.0), "z": 10.0, "rot": PI})
	la.ajoute[-1].vers = zone
	dit.emit("Le portail du retour est posé dans « %s »." % la.nom, false)


func _exit_tree() -> void:
	Carte.edition = false
	Carte.imposee = null


# --- Le monde -----------------------------------------------------------------------

func _ouvre_monde() -> void:
	Carte.edition = true
	Carte.imposee = racine
	Barrages.leves = true
	monde = Mondes.cree(zone)
	monde.process_mode = PROCESS_MODE_DISABLED
	add_child(monde)
	move_child(monde, 0)
	monde.heros.visible = false
	monde.ambiance.fog_enabled = false
	for n in monde.nuages:  # Vus d'en haut, ils cachent la carte.
		n.visible = false
	cam.make_current()
	choses = []
	var par_noeud := {}
	for e in monde.elements:
		var c := Chose.new()
		c.cle = e.cle
		c.genre = e.genre
		c.quoi = e.quoi
		c.noeud = e.noeud
		c.base = e.base
		c.fiche = e.get("fiche", {})
		c.rang = e.get("rang", 0)
		choses.append(c)
		if c.genre == "metier":  # Droit une fois pour toutes : le tourner, c'est tourner le tout.
			c.noeud = fabrique({"genre": "metier", "quoi": c.quoi}, monde, monde)
			continue
		par_noeud[c.noeud] = c
		if c.genre == "batiment" and Carte.quart(place(c)[2]) % 2:
			var l: int = c.fiche.l
			c.fiche.l = c.fiche.p
			c.fiche.p = l
	for c in choses:
		if c.cle.begins_with("explosif-"):  # Collée à son bâtiment : elle le suit.
			var m: PackedStringArray = c.cle.get_slice("@", 0).split("-", true, 2)
			c.suit = par_noeud[monde.batiments[int(m[1])]]
			c.cote = {"10": Vector2(1, 0), "-10": Vector2(-1, 0), "01": Vector2(0, 1), "0-1": Vector2(0, -1)}[m[2]]
	for k in monde.plaine.arbres.size():
		var a: Dictionary = monde.plaine.arbres[k]
		var mm: MultiMesh = monde.plaine._lots[a.lot].multimesh
		var c := Chose.new()
		c.cle = a.cle
		c.genre = "foret"
		c.quoi = monde.plaine._lots[a.lot].get_meta("quoi")
		c.k = k
		c.base = [a.origine.x, a.origine.y, 0.0]
		c.socle = mm.get_instance_transform(a.i).basis
		choses.append(c)
	_batis_fixes = []
	for b in monde.batiments:
		if not par_noeud.has(b):
			var d := Vector2(b.taille.x, b.taille.z) * b.cote
			_batis_fixes.append(Rect2(Vector2(b.position.x, b.position.z) - d * 0.5, d))
	_fixes = []
	var mobiles := {}
	for c in choses:
		if est_batiment(c) and not Carte.dans_plaine(place(c)[0]):
			mobiles[c.rang] = true
	for k in monde.sol._replats.size():
		if not mobiles.has(k):
			_fixes.append([k, monde.sol._replats[k][0], monde.sol._replats[k][1]])
	_suiveurs = []
	for x: Dictionary in monde._chats + monde.voisinage._drapeaux:
		if par_noeud.has(x.batiment):
			_suiveurs.append({"noeud": x.noeud, "chose": par_noeud[x.batiment], "ecart": x.noeud.position - x.batiment.position})
	for x: Dictionary in monde.bombes.places:
		for c in choses:
			if c.genre == "batiment" and Vector2(c.noeud.position.x, c.noeud.position.z).distance_to(Vector2(x.pos.x, x.pos.z)) < 0.05:
				_suiveurs.append({"noeud": x.noeud, "chose": c, "ecart": x.noeud.position - c.noeud.position})
	_poses_fixes = []
	var debout: Array = monde.habitants + monde.magasins + monde.reprises.points.map(func(p: Dictionary) -> Node3D: return p.noeud) + [monde.machine]
	for n: Node3D in debout:
		if n.position.x > Sol.X0:
			_poses_fixes.append({"noeud": n, "ecart": n.position.y - monde.hauteur(n.position.x, n.position.z)})
	for a in carte.ajoute:
		choses.append(_chose_ajoutee(a))
	_accorde(true)
	while _redessine() > 0:
		pass
	_refait_eau()
	change.emit()


func _ferme_monde() -> void:
	_lache_fantome()
	choix.clear()
	choses = []
	_suiveurs = []
	_poses_fixes = []
	_traits.clear_surfaces()
	monde.queue_free()
	monde = null


## Où est cette chose, d'après la carte : [x, z, rotation].
func place(c: Chose) -> Array:
	if c.ajout:
		return [c.ajout.x, c.ajout.z, c.ajout.rot]
	if carte.bouge.has(c.cle):
		return carte.bouge[c.cle].slice(0, 3)
	return base(c).duplicate()


func base(c: Chose) -> Array:
	if c.suit == null:
		return c.base
	var p := place(c.suit)
	var e := Vector2(emprise(c.suit))
	var loin := (e.x if c.cote.x else e.y) * Batiment.T * 0.5 + 0.9
	return [p[0] + c.cote.x * loin, p[1] + c.cote.y * loin, 0.2]


func enlevee(c: Chose) -> bool:
	return c.ajout == null and carte.enleve.has(c.cle)


func est_batiment(c: Chose) -> bool:
	return c.genre in ["batiment", "metier"]


## Un bâtiment aplanit le sol, l'eau y creuse son lit : quand ça bouge, le relief est à refaire.
func marque_le_sol(c: Chose) -> bool:
	return est_batiment(c) or c.genre == "eau"


## Une étendue d'eau comme Eau les veut. `p` : ailleurs qu'à sa place.
func eau_de(c: Chose, p: Array = []) -> Dictionary:
	var d: Dictionary = c.ajout.duplicate()
	if p.is_empty():
		p = place(c)
	d.merge({"x": p[0], "z": p[1], "rot": p[2]}, true)
	if apercu.get("chose") == c:
		d[apercu.quoi] = apercu.v
	return d


func vers_de(c: Chose) -> String:
	return c.ajout.vers if c.ajout else c.fiche.vers


## Largeur et profondeur en blocs, une fois tourné.
func emprise(c: Chose) -> Vector2i:
	if c.ajout:
		return Carte.emprise(c.ajout)
	return Vector2i(c.fiche.p, c.fiche.l) if Carte.quart(place(c)[2]) % 2 else Vector2i(c.fiche.l, c.fiche.p)


func nom_de(c: Chose) -> String:
	match c.genre:
		"batiment":
			if c.ajout:
				return Carte.MAISONS[c.quoi].nom
			if c.fiche.nom != "":
				return c.fiche.nom[0].to_upper() + c.fiche.nom.substr(1)
			return Carte.MAISONS[["bois", "brique", "beton", "acier"][c.fiche.mat]].nom
		"metier":
			return nom_metier(c.quoi)
		"ennemi":
			return Carte.ENNEMIS[c.quoi]
		"eau":
			return {"lac": "Lac", "riviere": "Rivière", "cascade": "Cascade"}[c.quoi]
		"portail":
			return "Portail : %s" % (Mondes.nom(vers_de(c)) if Mondes.existe(vers_de(c)) else "à régler")
	return Carte.nom_objet(c.quoi)


## « la caserne de pompiers » devient « Caserne de pompiers ».
static func nom_metier(quoi: String) -> String:
	if not Metiers.FICHES.has(quoi):
		return quoi.capitalize()
	var n: String = Metiers.FICHES[quoi].nom
	for a: String in ["la ", "le ", "l'"]:
		n = n.trim_prefix(a)
	return n[0].to_upper() + n.substr(1)


func _chose_ajoutee(a: Dictionary) -> Chose:
	var c := Chose.new()
	c.genre = a.genre
	c.quoi = a.quoi
	c.ajout = a
	c.fiche_faite = _fiche(a)
	c.noeud = fabrique(a, monde, monde)
	return c


## Ce qui oblige à refaire son modèle quand ça change. Sa place n'en fait pas partie, sauf le sens d'un bâtiment.
func _fiche(a: Dictionary) -> Dictionary:
	var f := a.duplicate()
	f.erase("x")
	f.erase("z")
	f.rot = Carte.quart(a.rot) if a.genre == "batiment" else 0
	return f


## Le modèle d'un ajout, tel qu'il sera dans le jeu, sans le ranger dans les listes du monde.
static func fabrique(a: Dictionary, m: Monde, parent: Node) -> Node3D:
	match a.genre:
		"batiment":
			var e := Carte.emprise(a)
			var rng := RandomNumberGenerator.new()
			rng.seed = int(a.get("id", 1)) * 7919 + 13
			return _fabrique_batiment(m, parent, e.x, e.y, a.h, Carte.MAISONS[a.quoi].mat, a.mur, a.toit, a.pignon, 0, rng)
		"metier":
			var tout := Node3D.new()
			parent.add_child(tout)
			if Metiers.FICHES.has(a.quoi):
				var rng := RandomNumberGenerator.new()
				rng.seed = hash(a.quoi)
				for b in Metiers.construit(a.quoi, 0, m, rng):
					tout.add_child(b)
					b.finalise()
				for f: CPUParticles3D in tout.find_children("*", "CPUParticles3D", true, false):  # Le temps est arrêté : la fumée resterait en l'air.
					f.visible = false
				for g: Array in Metiers.alentours(a.quoi):
					var o := Objet.cree(g[0], g[4] if g.size() > 4 else Color.TRANSPARENT)
					o.set_meta("alentour", [g[1], g[2], g[3]])
					o.transform = Transform3D(Basis(Vector3.UP, g[3]), Vector3(g[1], 0, g[2]))
					tout.add_child(o)
			return tout
		"objet":
			var o := Objet.cree(a.quoi)
			parent.add_child(o)
			if a.quoi in Carte.PANNEAUX:
				o.ecris(a.dessous, a.dessus)
			return o
		"decoupe":
			var d := Decoupe.new(a)
			parent.add_child(d)
			return d
		"portail":
			var p := Portail.new(a.vers)
			parent.add_child(p)
			return p
		"ennemi":
			var e := Ennemi.new()
			e.monde = m
			e.type = int(a.quoi) as Ennemi.Type
			parent.add_child(e)
			return e
		"eau":
			var n := Eau.maquette(a)
			parent.add_child(n)
			return n
	return null


static func _fabrique_batiment(m: Monde, parent: Node, l: int, p: int, h: int, mat: Batiment.Mat, mur: Color, toit: Color, pignon: bool, ant: int, rng: RandomNumberGenerator) -> Batiment:
	var b := Batiment.new()
	b.monde = m
	parent.add_child(b)
	b.genere(l, p, h, mat, mur, toit, pignon, rng)
	if ant > 0:
		b.antenne(ant, Color(0.88, 0.2, 0.2))
	b.finalise()
	return b


## Un bâtiment d'origine tourné ou remis droit.
func _refait_origine(c: Chose) -> void:
	var e := emprise(c)
	if c.noeud.taille.x == e.x and c.noeud.taille.z == e.y:
		return
	c.noeud.queue_free()
	var f: Dictionary = c.fiche
	_rng.seed = hash(c.cle)
	c.noeud = _fabrique_batiment(monde, monde, e.x, e.y, f.h, f.mat, f.mur, f.toit, f.pignon, f.ant, _rng)


## Remet chaque chose là où la carte le dit. `relief` : le sol a pu changer, on le recalcule aussi.
func _accorde(relief: bool) -> void:
	monde.plan = carte
	monde.sol._plan = carte
	monde.sol._peint = carte.peinture.sol
	if a_plaine():
		monde.plaine._plan = carte
		monde.plaine._peint = carte.peinture.plaine
	if relief:
		_refait_sol()
	for c in choses:
		_pose_noeud(c, place(c))
	_accorde_suiveurs()


func _refait_sol() -> void:
	monde.eau.prend(carte)
	_eau_sale = true
	var l: Array[Array] = []
	var qui: Array = []
	var batis := choses.filter(func(c: Chose) -> bool: return est_batiment(c) and not Carte.dans_plaine(place(c)[0]))
	var fixes := _fixes.duplicate()
	var prend := func(c: Chose) -> void:
		var p := place(c)
		l.append([Vector2(p[0], p[1]), Vector2(emprise(c)) * Batiment.T * 0.5])
		qui.append(c)
	# Dans l'ordre exact où le jeu les fera : quand deux replats se touchent, le dernier l'emporte.
	var origine := batis.filter(func(c: Chose) -> bool: return c.ajout == null)
	var ajouts := batis.filter(func(c: Chose) -> bool: return c.ajout != null)
	origine.sort_custom(func(a: Chose, b: Chose) -> bool: return a.rang < b.rang)
	ajouts.sort_custom(func(a: Chose, b: Chose) -> bool: return carte.ajoute.find(a.ajout) < carte.ajoute.find(b.ajout))
	while not origine.is_empty() or not ajouts.is_empty() or not fixes.is_empty():
		var rang_fixe: int = fixes[0][0] if fixes.size() else 1 << 30
		if not origine.is_empty() and origine[0].rang <= rang_fixe:
			prend.call(origine.pop_front())
		elif not ajouts.is_empty() and rang_fixe >= monde.rang_ajouts:
			prend.call(ajouts.pop_front())
		else:
			var f: Array = fixes.pop_front()
			l.append([f[1], f[2]])
			qui.append(null)
	monde.sol.refait(l)
	if a_plaine():
		monde.plaine.refait()
	for k in qui.size():
		if qui[k]:
			qui[k].haut = monde.sol._replats[k][2]


## La surface de l'eau. Pas pendant un coup de pinceau : ce serait trop long à chaque image.
func _refait_eau() -> void:
	_eau_sale = false
	monde.eau.construit()
	var h := var_to_str(monde.eau.corps).hash()
	if h != _eau_vue:
		_eau_vue = h
		_herbe_partout()


func _pose_noeud(c: Chose, p: Array) -> void:
	if c.genre == "eau":  # Sa maquette ne se voit que pendant qu'on la tire.
		c.noeud.transform = Transform3D(Basis(Vector3.UP, p[2]), Vector3(p[0], monde.eau.dessus(p[0], p[1]), p[1]))
		c.noeud.visible = false
		return
	if c.genre == "foret":
		var a: Dictionary = monde.plaine.arbres[c.k]
		var ici := Vector2(p[0], p[1])
		a.p = Vector3(ici.x, monde.hauteur(ici.x, ici.y) - 0.1, ici.y)
		a.vivant = not enlevee(c) and not monde.eau.mouille(ici.x, ici.y) and not carte.replats_plaine().any(func(r: Array) -> bool: return ((ici - r[0]).abs() - r[1] - Vector2.ONE * 1.5).max(Vector2.ZERO) == Vector2.ZERO)
		monde.plaine._lots[a.lot].multimesh.set_instance_transform(a.i, Transform3D(c.socle if a.vivant else Basis.from_scale(Vector3.ONE * 0.001), a.p))
		return
	if est_batiment(c):
		if c.ajout == null and c.genre == "batiment":
			_refait_origine(c)
		c.noeud.position = Vector3(p[0], monde.hauteur(p[0], p[1]) if Carte.dans_plaine(p[0]) or c.haut == INF else c.haut, p[1])
		if c.genre == "metier":
			_pose_alentours(c.noeud, p)
	elif c.genre == "objet":
		monde.couche(c.noeud, p[0], p[1], p[2])
		if c.ajout and c.quoi in ["sapin", "arbre"]:
			c.noeud.get_child(0).scale = Vector3.ONE * float(c.ajout.get("e", 1.0))
	else:
		c.noeud.position = Vector3(p[0], monde.hauteur(p[0], p[1]) + (0.0 if c.genre == "portail" else 0.1), p[1])
		c.noeud.rotation.y = p[2]
	c.noeud.visible = not enlevee(c) and not _recouvert(c, p)


## Tourne un bâtiment à métier, et met sur le sol ce qui est garé devant.
func _pose_alentours(n: Node3D, p: Array) -> void:
	n.rotation.y = Carte.quart(p[2]) * PI / 2
	for o in n.get_children():
		if o.has_meta("alentour"):
			var g: Array = o.get_meta("alentour")
			var ici := Vector3(p[0], 0, p[1]) + n.basis * Vector3(g[0], 0, g[1])
			monde.couche(o, ici.x, ici.z, n.rotation.y + g[2])
			o.transform = n.transform.affine_inverse() * o.transform


## Un objet d'origine sous un bâtiment à métier ou dans l'eau : le jeu l'enlève (voir Monde.pose_metier et Monde._objet).
func _recouvert(c: Chose, p: Array) -> bool:
	if c.genre != "objet" or c.ajout or carte.bouge.has(c.cle):
		return false
	if monde.eau.mouille(p[0], p[1], 0.8):
		return true
	for m in choses:
		if m.genre == "metier" and not enlevee(m):
			var q := place(m)
			if Metiers.recouvre(Vector3(q[0], 0, q[1]), Vector2(emprise(m)) * Batiment.T * 0.5, Vector3(p[0], 0, p[1])):
				return true
	return false


func _accorde_suiveurs() -> void:
	for s in _suiveurs:
		s.noeud.position = s.chose.noeud.position + s.ecart
		s.noeud.visible = not enlevee(s.chose)
	for s in _poses_fixes:
		s.noeud.position.y = monde.hauteur(s.noeud.position.x, s.noeud.position.z) + s.ecart


# --- Changer, annuler, enregistrer ---------------------------------------------------

## À appeler avant de toucher à la carte.
func _commence() -> void:
	_avant = carte.copie()


## La carte vient de changer : on peut revenir en arrière, et elle sera enregistrée toute seule.
func _valide(relief: bool) -> void:
	_annules.append(_avant)
	if _annules.size() > HISTORIQUE:
		_annules.pop_front()
	_refaits.clear()
	_avant = null
	_accorde(relief)
	_a_enregistrer()


func _a_enregistrer() -> void:
	enregistree = false
	_attente = 1.2
	change.emit()


func peut_annuler() -> bool:
	return not _annules.is_empty()


func peut_refaire() -> bool:
	return not _refaits.is_empty()


func annule() -> void:
	if _tire == "" and peut_annuler():
		_refaits.append(carte)
		_reprend(_annules.pop_back())


func refais() -> void:
	if _tire == "" and peut_refaire():
		_annules.append(carte)
		_reprend(_refaits.pop_back())


## Remplace la carte entière, et ne refait que les modèles qui diffèrent.
func _reprend(c: Carte) -> void:
	var peints := [carte.peinture.sol, carte.peinture.plaine]
	c.zone = zone
	carte = c
	if zone == "monde":
		c.zones = racine.zones
		racine = c
	else:
		racine.zones[zone] = c
	Carte.imposee = racine
	var gardees := choix.map(func(x: Chose) -> String: return x.cle if x.ajout == null else "+%d" % x.ajout.id)
	var faites := {}
	for x: Chose in choses.duplicate():
		if x.ajout == null:
			continue
		var a: Array = carte.ajoute.filter(func(y: Dictionary) -> bool: return y.id == x.ajout.id)
		if a.is_empty() or _fiche(a[0]) != x.fiche_faite:
			x.noeud.queue_free()
			choses.erase(x)
		else:
			x.ajout = a[0]
			faites[a[0].id] = true
	for a in carte.ajoute:
		if not faites.has(a.id):
			choses.append(_chose_ajoutee(a))
	for k in 2:
		var neuf: Dictionary = [carte.peinture.sol, carte.peinture.plaine][k]
		for q: int in peints[k].keys() + neuf.keys():
			if peints[k].get(q) != neuf.get(q):
				if k == 0:
					monde.sol.salit(q)
				else:
					monde.plaine.salit(q)
	_accorde(true)
	_herbe_partout()
	choix.assign(choses.filter(func(x: Chose) -> bool: return (x.cle if x.ajout == null else "+%d" % x.ajout.id) in gardees and not enlevee(x)))
	choix_change.emit()
	_a_enregistrer()


func enregistre() -> bool:
	_attente = -1.0
	racine.date = Time.get_unix_time_from_system()
	enregistree = racine.enregistre(chemin())
	if not enregistree:
		dit.emit("Impossible d'écrire dans %s" % ou(), true)
	change.emit()
	return enregistree


## Une copie datée de la carte sur le disque, à chaque ouverture et avant de repartir d'une autre.
func _garde_version() -> void:
	if not FileAccess.file_exists(chemin()):
		return
	var d := ou().path_join("anciennes")
	DirAccess.make_dir_recursive_absolute(d)
	var t := Time.get_datetime_dict_from_system()
	DirAccess.copy_absolute(chemin(), d.path_join("monde %04d-%02d-%02d %02dh%02d %02d.json" % [t.year, t.month, t.day, t.hour, t.minute, t.second]))
	var l := versions()
	for k in range(VERSIONS, l.size()):
		DirAccess.remove_absolute(d.path_join(l[k]))


## De la plus récente à la plus ancienne.
func versions() -> PackedStringArray:
	var d := ou().path_join("anciennes")
	var l := PackedStringArray()
	if DirAccess.dir_exists_absolute(d):
		for f in DirAccess.get_files_at(d):
			if f.begins_with("monde ") and f.ends_with(".json"):
				l.append(f)
	l.sort()
	l.reverse()
	return l


## Repart d'une autre carte. L'actuelle est gardée dans les anciennes, et « Annuler » y revient aussi.
func remplace(c: Carte) -> void:
	enregistre()
	_garde_version()
	_annules.append(carte)
	_refaits.clear()
	_reprend(c)


# --- Retoucher ----------------------------------------------------------------------

## Pourquoi cette chose ne peut pas aller là, ou rien.
func refus(c: Chose, x: float, z: float, avec: Array = []) -> String:
	if not est_batiment(c):
		return monde.refus_ici(x, z)
	return _refus_bati(emprise(c), x, z, [c] + avec)


func _refus_bati(blocs: Vector2i, x: float, z: float, sauf: Array) -> String:
	var demi := Vector2(blocs) * Batiment.T * 0.5
	var r := monde.refus_ici(x, z, maxf(demi.x, demi.y))
	if r != "":
		return r
	var boite := Rect2(Vector2(x, z) - demi, demi * 2.0).grow(-0.05)
	for c in choses:
		if est_batiment(c) and not c in sauf and not enlevee(c):
			var p := place(c)
			var d := Vector2(emprise(c)) * Batiment.T * 0.5
			if boite.intersects(Rect2(Vector2(p[0], p[1]) - d, d * 2.0)):
				return "Il y a déjà un bâtiment ici"
	for r2 in _batis_fixes:
		if boite.intersects(r2):
			return "Il y a déjà un bâtiment ici"
	for m in monde.magasins:
		if boite.grow(2.5).has_point(Vector2(m.position.x, m.position.z)):
			return "Trop près d'un étal"
	return ""


func _deplace(c: Chose, p: Array) -> void:
	if c.ajout:
		c.ajout.x = snappedf(p[0], 0.01)
		c.ajout.z = snappedf(p[1], 0.01)
		c.ajout.rot = snappedf(p[2], 0.0001)
		return
	var b := base(c)
	if absf(p[0] - b[0]) < 0.02 and absf(p[1] - b[1]) < 0.02 and absf(angle_difference(p[2], b[2])) < 0.01:
		carte.bouge.erase(c.cle)
		return
	var l := [snappedf(p[0], 0.01), snappedf(p[1], 0.01), snappedf(p[2], 0.0001)]
	if est_batiment(c):
		carte.bouge[c.cle] = l  # emprise() lit la rotation ici.
		var e := emprise(c)
		l += [float(e.x), float(e.y)]
	carte.bouge[c.cle] = l


func tourne(sens := 1.0) -> void:
	if not modele.is_empty():
		_rot = fposmod(_rot + (PI / 2 if modele.genre in ["batiment", "metier"] else PI / 12) * sens, TAU)
		_montre_fantome()
		return
	if choix.is_empty():
		return
	_commence()
	var bati := false
	for c in choix:
		if c.genre == "foret":
			continue
		var p := place(c)
		if est_batiment(c):
			bati = true
			p[2] = Carte.quart(p[2] + PI / 2 * sens) * PI / 2
			var e := emprise(c)
			var tourne_ := _refus_bati(Vector2i(e.y, e.x) if int(sens) % 2 else e, p[0], p[1], choix)
			if tourne_ != "":
				dit.emit("Pas la place de tourner : %s" % tourne_.to_lower(), true)
				continue
		else:
			p[2] = fposmod(p[2] + PI / 12 * sens, TAU)
			bati = bati or c.genre == "eau"
		_deplace(c, p)
	_refait_ajouts()
	_valide(bati)
	choix_change.emit()


## Les ajouts dont la fiche a changé : leur modèle est refait.
func _refait_ajouts() -> void:
	for c in choses:
		if c.ajout and _fiche(c.ajout) != c.fiche_faite:
			c.noeud.queue_free()
			c.fiche_faite = _fiche(c.ajout)
			c.noeud = fabrique(c.ajout, monde, monde)


func supprimable(c: Chose) -> bool:
	if zone == "chutt" and c.ajout == null and c.genre == "batiment":
		return false
	return c.ajout != null or c.genre != "batiment" or c.fiche.nom == ""


func supprime() -> void:
	var l := choix.filter(supprimable)
	if l.size() < choix.size():
		dit.emit("%s sert à l'histoire : tu peux le déplacer, pas l'enlever." % nom_de(choix.filter(func(c: Chose) -> bool: return not supprimable(c))[0]), true)
	if l.is_empty():
		return
	_commence()
	var bati := false
	for c: Chose in l:
		bati = bati or marque_le_sol(c)
		_ote(c)
	choix.clear()
	_valide(bati)
	choix_change.emit()


func _ote(c: Chose) -> void:
	if c.ajout:
		carte.ajoute.erase(c.ajout)
		choses.erase(c)
		c.noeud.queue_free()
	else:
		carte.enleve[c.cle] = true
		carte.bouge.erase(c.cle)


## Une copie juste à côté, déjà prise : il n'y a plus qu'à la tirer.
func duplique() -> void:
	if choix.is_empty():
		return
	_commence()
	var neuves: Array[Chose] = []
	for c in choix:
		var a := ajout_comme(c)
		if a.is_empty():
			continue
		var pas := (Carte.emprise(a).x + 1) * Batiment.T if est_batiment(c) else 2.5
		if c.genre == "eau":
			pas = float(a.rx) * 2.0 + 8.0 if c.quoi == "lac" else float(a.l) + (16.0 if c.quoi == "cascade" else 10.0)
		var place_libre := false
		for k in 16:  # À droite, à gauche, devant, derrière, puis plus loin.
			var d: Vector2 = [Vector2(1, 0), Vector2(-1, 0), Vector2(0, 1), Vector2(0, -1)][k % 4] * pas * (1.0 + k / 4)
			var r := _refus_bati(Carte.emprise(a), a.x + d.x, a.z + d.y, []) if est_batiment(c) else monde.refus_ici(a.x + d.x, a.z + d.y)
			if r == "":
				a.x += d.x
				a.z += d.y
				place_libre = true
				break
		if place_libre:
			neuves.append(_ajoute(a))
	if neuves.is_empty():
		_avant = null
		dit.emit("Pas de place à côté pour une copie.", true)
		return
	choix = neuves
	_valide(neuves.any(marque_le_sol))
	choix_change.emit()


## Un ajout qui ressemble à cette chose.
func ajout_comme(c: Chose) -> Dictionary:
	if c.ajout:
		return c.ajout.duplicate()
	var p := place(c)
	var a := {"id": 0, "genre": "objet" if c.genre == "foret" else c.genre, "quoi": c.quoi, "x": p[0], "z": p[1], "rot": p[2]}
	if c.genre == "metier":
		pass
	elif c.genre == "portail":
		a.vers = c.fiche.vers
	elif c.genre == "batiment":
		var f: Dictionary = c.fiche
		a.merge({"quoi": ["bois", "brique", "beton", "acier"][f.mat], "l": f.l, "p": f.p, "h": f.h, "mur": f.mur, "toit": f.toit, "pignon": f.pignon,
			"camp": 0 if c.noeud.camp == Casse.Camp.VILLAGE else 1}, true)
	elif c.quoi in Carte.PANNEAUX:
		var l: Array = c.noeud.get_children().filter(func(n: Node) -> bool: return n is Label3D).map(func(n: Label3D) -> String: return n.text)
		a.dessous = l[0] if l.size() > 0 else ""
		a.dessus = l[1] if l.size() > 1 else ""
	elif c.genre == "foret":
		a.e = snappedf(monde.plaine.arbres[c.k].e, 0.01)
	return a


func _ajoute(a: Dictionary) -> Chose:
	a.id = carte.neuf_id()
	for k: String in ["x", "z"]:
		a[k] = snappedf(a[k], 0.01)
	a.rot = snappedf(a.rot, 0.0001)
	carte.ajoute.append(a)
	var c := _chose_ajoutee(a)
	choses.append(c)
	return c


## Règle une chose ajoutée : étages, couleurs, texte d'un panneau…
func regle(c: Chose, quoi: String, valeur: Variant) -> void:
	apercu = {}
	if c.ajout == null or c.ajout.get(quoi) == valeur:
		return
	if quoi in ["l", "p"] and c.genre == "batiment":
		var a: Dictionary = c.ajout.duplicate()
		a[quoi] = valeur
		var r := _refus_bati(Carte.emprise(a), a.x, a.z, [c])
		if r != "":
			dit.emit("Pas la place d'agrandir : %s" % r.to_lower(), true)
			choix_change.emit()
			return
	_commence()
	c.ajout[quoi] = valeur
	_refait_ajouts()
	_valide(quoi in ["l", "p"] or c.genre == "eau")
	choix_change.emit()


func remet_en_place() -> void:
	var l := choix.filter(func(c: Chose) -> bool: return c.ajout == null and carte.bouge.has(c.cle))
	if l.is_empty():
		return
	for c: Chose in l:
		var b := base(c)
		if est_batiment(c) and _refus_bati(Vector2i(c.fiche.p, c.fiche.l) if Carte.quart(b[2]) % 2 else Vector2i(c.fiche.l, c.fiche.p), b[0], b[1], l) != "":
			dit.emit("Sa place d'origine est prise.", true)
			return
	_commence()
	for c: Chose in l:
		carte.bouge.erase(c.cle)
	_valide(l.any(marque_le_sol))
	choix_change.emit()


## Tout ce qui a été enlevé du monde d'origine revient.
func rappelle_enleves() -> void:
	if carte.enleve.is_empty():
		return
	_commence()
	var n := 0
	for c in choses:
		if enlevee(c):
			if est_batiment(c) and _refus_bati(emprise(c), place(c)[0], place(c)[1], [c]) != "":
				continue
			carte.enleve.erase(c.cle)
			n += 1
	_valide(true)
	dit.emit("%d choses remises en place." % n, false)


# --- Poser --------------------------------------------------------------------------

func prend_outil(o: Outil) -> void:
	if o == Outil.FORET and outil != o:  # Une forêt se plante à grands coups.
		rayon = maxf(rayon, 20.0)
	if o == Outil.RELIEF and pinceau == Pinceau.COLLINES:
		rayon = maxf(rayon, 35.0)
	outil = o
	modele = {}
	_lache_fantome()
	if o != Outil.CHOISIR:
		choix.clear()
		choix_change.emit()
	change.emit()


func prend_pinceau(p: Pinceau) -> void:
	pinceau = p
	if p == Pinceau.COLLINES and rayon < 35.0:  # Une colline ne tient pas dans un mouchoir.
		regle_rayon(40.0)


func prend_modele(genre: String, quoi: String) -> void:
	modele = EditeurVue.modele_neuf(genre, quoi)
	_rot = 0.0
	choix.clear()
	choix_change.emit()
	_montre_fantome()
	change.emit()


func _lache_fantome() -> void:
	if _fantome:
		_fantome.queue_free()
	_fantome = null


func _montre_fantome() -> void:
	_lache_fantome()
	if modele.genre == "eau" and modele.quoi == "riviere":  # Elle se dessine à la souris (voir _trace_riviere).
		return
	modele.rot = _rot
	_fantome = fabrique(modele, monde, monde)
	_suit_fantome()


## Tirer avec un décor de carton en main en aligne assez pour aller jusqu'à la souris : [milieu, sens, longueur, combien], ou rien.
func _rangee() -> Array:
	var d := Vector2(_sol.x - _depart.x, _sol.z - _depart.z)
	if _tire != "rangee" and _tire != "" or not _bouge_vraiment() or d.length() < 5.0:
		return []
	var rot := atan2(-d.y, d.x)
	var m := (_sol + _depart) * 0.5
	if Vector3(sin(rot), 0, cos(rot)).dot(cam.global_position - m) < 0.0:  # La face peinte vers celui qui dessine.
		rot += PI
	return [m, rot, d.length(), maxi(1, roundi(d.length() / modele.l))]


func _pose_rangee() -> void:
	var r := _rangee()
	if r.is_empty():
		_sol = _depart
		_pose_modele()
		return
	_commence()
	var n: int = r[3]
	var refuses := 0
	for k in n:
		var p: Vector3 = _depart.lerp(_sol, (k + 0.5) / n)
		if monde.refus_ici(p.x, p.z) != "":
			refuses += 1
			continue
		var a := modele.duplicate()
		a.x = p.x
		a.z = p.z
		a.rot = r[1]
		a.l = clampf(r[2] / n + (1.0 if n > 1 else 0.0), Decoupe.COTES.l[0], Decoupe.COTES.l[1])  # Ils se recouvrent un peu.
		_ajoute(a)
	_valide(false)
	if refuses > 0:
		dit.emit("Une partie de la ligne n'a pas la place.", true)


func _suit_fantome() -> void:
	if _fantome and modele.genre == "decoupe":
		var r := _rangee() if _tire == "rangee" else []
		var ou: Vector3 = _sol if r.is_empty() else r[0]
		var rot: float = _rot if r.is_empty() else r[1]
		var long: float = modele.l if r.is_empty() else r[2]
		_fantome.transform = Transform3D(Basis(Vector3.UP, rot) * Basis.from_scale(Vector3(long / modele.l, 1, 1)), Vector3(ou.x, Decoupe.pied(monde, ou.x, ou.z, rot, long), ou.z))
	elif _fantome:
		_fantome.position = Vector3(_sol.x, monde.hauteur(_sol.x, _sol.z) if modele.genre != "eau" else monde.eau.dessus(_sol.x, _sol.z) + 0.3, _sol.z)
		_fantome.rotation.y = 0.0 if modele.genre == "batiment" else _rot


func _refus_modele() -> String:
	if modele.genre in ["batiment", "metier"]:
		return _refus_bati(Carte.emprise(modele), _sol.x, _sol.z, [])
	return monde.refus_ici(_sol.x, _sol.z)


func _pose_modele() -> void:
	var r := _refus_modele()
	if r != "":
		dit.emit(r + ".", true)
		return
	_commence()
	var a := modele.duplicate()
	a.x = _sol.x
	a.z = _sol.z
	a.rot = _rot
	var c := _ajoute(a)
	_valide(marque_le_sol(c))
	if c.genre == "eau":
		_eau_posee(c)
		return
	if c.noeud:  # Un petit rebond, comme un jouet qu'on pose.
		var n: Node3D = c.noeud
		var bas := n.position.y
		n.position.y = bas + 1.6
		create_tween().set_trans(Tween.TRANS_BOUNCE).set_ease(Tween.EASE_OUT).tween_property(n, "position:y", bas, 0.35)


## Elle est prise tout de suite : ses réglages s'ouvrent.
func _eau_posee(c: Chose) -> void:
	modele = {}
	_lache_fantome()
	choix.assign([c])
	choix_change.emit()
	change.emit()
	dit.emit("Règle sa taille à droite. R pour la tourner." if c.quoi != "riviere" else "Elle coule toute seule vers le plus bas des deux bouts.", false)


## La souris trace la rivière : un point tous les 8 m, de plus en plus espacés si elle est très longue.
func _trace_riviere() -> void:
	var p := Vector2(_sol.x, _sol.z)
	if monde.refus_ici(p.x, p.y) == "Hors de la carte":
		return
	if _cours.is_empty() or _cours[-1].distance_to(p) > _pas_cours:
		_cours.append(p)
	if _cours.size() >= Eau.MAX_POINTS:
		for k in range(_cours.size() - 2, 0, -2):
			_cours.remove_at(k)
		_pas_cours *= 2.0


func _finit_riviere() -> void:
	var p := Vector2(_sol.x, _sol.z)
	if not _cours.is_empty() and _cours[-1].distance_to(p) > 3.0 and monde.refus_ici(p.x, p.y) != "Hors de la carte":
		_cours.append(p)
	var pts := _cours
	_cours = PackedVector2Array()
	var long := 0.0
	for k in range(1, pts.size()):
		long += pts[k].distance_to(pts[k - 1])
	if long < 12.0:
		dit.emit("Garde le bouton appuyé et dessine son chemin.", true)
		return
	if pts.size() > 3:  # La main tremble.
		var doux := pts.duplicate()
		for k in range(1, pts.size() - 1):
			doux[k] = (pts[k - 1] + pts[k] * 2.0 + pts[k + 1]) * 0.25
		pts = doux
	var c := pts[pts.size() / 2]
	var a := modele.duplicate()
	a.x = snappedf(c.x, 0.01)
	a.z = snappedf(c.y, 0.01)
	a.rot = 0.0
	a.pts = []
	for q in pts:
		a.pts.append(snappedf(q.x - a.x, 0.1))
		a.pts.append(snappedf(q.y - a.z, 0.1))
	_commence()
	var n := _ajoute(a)
	_valide(true)
	_eau_posee(n)


# --- Pinceaux -----------------------------------------------------------------------

## Appelle `fait` pour chaque point de grille sous le pinceau : (plaine ?, rang, douceur de 0 à 1).
func _sous_pinceau(fait: Callable, au_moins_un := false) -> void:
	var c := Vector2(_sol.x, _sol.z)
	for plaine: bool in ([false, true] if a_plaine() else [false]):
		var pas := Plaine.PAS if plaine else Sol.PAS
		var x0 := Plaine.X0 if plaine else Sol.X0
		var z0 := Plaine.Z0 if plaine else Sol.Z0
		var ni: int = Plaine.N + 1 if plaine else Sol.NX
		var nj: int = Plaine.N + 1 if plaine else Sol.NZ
		if a_plaine() and (c.x > Plaine.X0) != plaine and absf(c.x - Plaine.X0) > rayon:
			continue
		var touche := false
		for j in range(maxi(0, ceili((z0 - c.y - rayon) / pas)), mini(nj - 1, floori((z0 - c.y + rayon) / pas)) + 1):
			for i in range(maxi(0, ceili((c.x - rayon - x0) / pas)), mini(ni - 1, floori((c.x + rayon - x0) / pas)) + 1):
				var d := Vector2(x0 + i * pas, z0 - j * pas).distance_to(c)
				if d <= rayon:
					touche = true
					fait.call(plaine, j * ni + i, 1.0 - smoothstep(0.25, 1.0, d / rayon))
		if not touche and au_moins_un and (c.x > Plaine.X0) == plaine and c.x > Sol.X0:
			fait.call(plaine, Plaine.point(c.x, c.y) if plaine else Sol.point(c.x, c.y), 1.0)


static func _point(plaine: bool, k: int) -> Vector2:
	var ni := Plaine.N + 1 if plaine else Sol.NX
	return Vector2(Plaine.X0 + (k % ni) * Plaine.PAS, Plaine.Z0 - (k / ni) * Plaine.PAS) if plaine else Vector2(Sol.X0 + (k % ni) * Sol.PAS, Sol.Z0 - (k / ni) * Sol.PAS)


## Des collines toutes faites, creusées par la pluie, dans le rond du pinceau : un clic, un relief, jamais deux fois le même.
## Elles s'ajoutent à ce qui est là, et se retouchent ensuite avec les autres pinceaux.
func genere_collines(graine := randi() % 100000) -> void:
	var n := 41
	var pas := rayon * 2.0 / (n - 1)
	var h := Erosion.collines(n, pas, minf(Carte.HAUT, rayon * (0.15 + 0.5 * force)), graine)
	var coin := Vector2(_sol.x, _sol.z) - Vector2.ONE * rayon
	var touche := [0]
	_sous_pinceau(func(plaine: bool, k: int, _doux: float) -> void:
		var p := _point(plaine, k)
		if monde.fige_ici(p.x, p.y):
			return
		var u := ((p - coin) / pas).clamp(Vector2.ZERO, Vector2.ONE * (n - 1.01))
		var q := int(u.y) * n + int(u.x)
		var e := lerpf(lerpf(h[q], h[q + 1], fposmod(u.x, 1.0)), lerpf(h[q + n], h[q + n + 1], fposmod(u.x, 1.0)), fposmod(u.y, 1.0))
		if e < 0.05:
			return
		var d: Dictionary = carte.relief.plaine if plaine else carte.relief.sol
		d[k] = clampf(float(d.get(k, 0.0)) + e, -Carte.HAUT, Carte.HAUT)
		touche[0] += 1)
	if touche[0] > 0:
		_trait_change = true
		_refait_sol()
	else:
		dit.emit("Le sol est fixe ici : un lieu de l'histoire en dépend.", true)


func _sculpte(dt: float) -> void:
	if pinceau == Pinceau.COLLINES:
		return
	var touche := [false, false]
	var bloque := [0]
	_sous_pinceau(func(plaine: bool, k: int, doux: float) -> void:
		var ici := _point(plaine, k)
		if monde.fige_ici(ici.x, ici.y):
			bloque[0] += 1
			return
		var d: Dictionary = carte.relief.plaine if plaine else carte.relief.sol
		var brut: float = Plaine._h0[k] if plaine else monde.sol._brut[k]
		var h: float = brut + float(d.get(k, 0.0))
		var part := minf(1.0, dt * (1.0 + 9.0 * force)) * doux
		match pinceau:
			Pinceau.MONTER:
				h += dt * (2.0 + 16.0 * force) * doux
			Pinceau.BAISSER:
				h -= dt * (2.0 + 16.0 * force) * doux
			Pinceau.APLANIR:
				h = lerpf(h, _palier, part)
			Pinceau.LISSER:
				var ni := Plaine.N + 1 if plaine else Sol.NX
				var s := 0.0
				for v: int in [k - 1, k + 1, k - ni, k + ni]:
					s += (Plaine._h0[v] if plaine else monde.sol._brut[v]) + float(d.get(v, 0.0))
				h = lerpf(h, s * 0.25, part)
			Pinceau.ORIGINE:
				h = lerpf(h, brut, part)
		var e := clampf(clampf(h, -6.0, 90.0) - brut, -Carte.HAUT, Carte.HAUT)
		if absf(e) < 0.02:
			d.erase(k)
		else:
			d[k] = e
		touche[int(plaine)] = true)
	if touche[0] or touche[1]:
		_trait_change = true
		_refait_sol()
	elif bloque[0] > 0:
		dit.emit("Le sol est fixe ici : un lieu de l'histoire en dépend.", true)


func _peins() -> void:
	_sous_pinceau(func(plaine: bool, k: int, _doux: float) -> void:
		var d: Dictionary = carte.peinture.plaine if plaine else carte.peinture.sol
		if d.get(k, -1) == couleur:
			return
		if couleur < 0:
			d.erase(k)
		else:
			d[k] = couleur
		_trait_change = true
		if plaine:
			monde.plaine.salit(k)
		else:
			monde.sol.salit(k), true)


## Des arbres au hasard sous le pinceau, jamais collés. Ou l'inverse.
func _plante(dt: float) -> void:
	var c := Vector2(_sol.x, _sol.z)
	if not plante:
		for x: Chose in choses.duplicate():
			if x.quoi in ["sapin", "arbre"] and not enlevee(x) and Vector2(place(x)[0], place(x)[1]).distance_to(c) < rayon and _rng.randf() < dt * (4.0 + 26.0 * force):
				_ote(x)
				if x.ajout == null:
					_pose_noeud(x, place(x))
				_trait_change = true
		return
	# Le pinceau se remplit d'un coup : on tire des places jusqu'à ne plus en trouver de libre.
	var ecart := lerpf(7.5, 2.6, force)
	var debut := Time.get_ticks_msec()
	var rates := 0
	while rates < 40 and Time.get_ticks_msec() - debut < 14:
		var p := c + Vector2.from_angle(_rng.randf() * TAU) * rayon * sqrt(_rng.randf())
		if not _place_d_arbre(p, ecart):
			rates += 1
			continue
		rates = 0
		var feuillu: bool = _rng.randf() < [0.3, 0.0, 1.0][essence]
		var n := _ajoute({"genre": "objet", "quoi": "arbre" if feuillu else "sapin", "x": p.x, "z": p.y, "rot": _rng.randf() * TAU, "e": snappedf(_rng.randf_range(1.0, 1.7), 0.01)})
		_pose_noeud(n, place(n))
		_note_tronc(p)
		_trait_change = true


## Au début d'un coup de pinceau : tout ce qui gêne un arbre, rangé par cases pour répondre vite.
func _prepare_semis() -> void:
	_troncs = {}
	_murs = []
	for x in choses:
		if enlevee(x):
			continue
		var q := place(x)
		if est_batiment(x):
			var d := Vector2(emprise(x)) * Batiment.T * 0.5 + Vector2.ONE * 1.6
			_murs.append(Rect2(Vector2(q[0], q[1]) - d, d * 2.0))
		else:
			_note_tronc(Vector2(q[0], q[1]))
	for r: Rect2 in _batis_fixes:
		_murs.append(r.grow(1.6))
	if a_plaine():
		for r in Plaine.toutes_les_routes():
			for q: Vector2 in r.pts:
				_murs.append(Rect2(q - Vector2.ONE * (r.demi + 1.0), Vector2.ONE * (r.demi + 1.0) * 2.0))


func _note_tronc(p: Vector2) -> void:
	var c := Vector2i((p / 8.0).floor())
	if not _troncs.has(c):
		_troncs[c] = PackedVector2Array()
	_troncs[c].append(p)


func _place_d_arbre(p: Vector2, ecart: float) -> bool:
	var c := Vector2i((p / 8.0).floor())
	for i in range(-1, 2):
		for j in range(-1, 2):
			for q: Vector2 in _troncs.get(c + Vector2i(i, j), PackedVector2Array()):
				if q.distance_squared_to(p) < ecart * ecart:
					return false
	return monde.refus_ici(p.x, p.y) == "" and not monde.sol.sur_route(p.x, p.y) and not _murs.any(func(r: Rect2) -> bool: return r.has_point(p))


func _herbe_partout() -> void:
	for h in monde.herbes:
		h.refait(Vector3.ZERO, 10000.0)


## Quelques morceaux de sol par image : le trait reste fluide. Renvoie ce qu'il reste.
func _redessine() -> int:
	return monde.sol.redessine(4) + (monde.plaine.redessine(2) if a_plaine() else 0)


# --- Souris et clavier ----------------------------------------------------------------

func _rayon_souris() -> Array:
	return [cam.project_ray_origin(_souris), cam.project_ray_normal(_souris)]


## Le sol sous la souris, en suivant le relief.
func _touche_sol() -> Vector3:
	var r := _rayon_souris()
	var o: Vector3 = r[0]
	var d: Vector3 = r[1]
	if d.y > -0.01:
		return _sol
	var h := func(p: Vector3) -> float: return monde.eau.dessus(clampf(p.x, monde.boite.position.x if monde.pourtour else Sol.X0, Plaine.X1), p.z)
	var t := maxf(0.0, (o.y - 75.0) / -d.y)
	var fin := (o.y + 12.0) / -d.y
	while t < fin:
		var p := o + d * t
		if p.y <= h.call(p):
			var avant := t - 1.5
			for k in 8:
				var m := (avant + t) * 0.5
				var q := o + d * m
				if q.y <= h.call(q):
					t = m
				else:
					avant = m
			return o + d * t
		t += 1.5
	return o + d * (o.y / -d.y)


func _boite_de(c: Chose) -> Array:
	if c.genre == "eau":
		return [Transform3D(Basis(), c.noeud.position), AABB(Vector3(-1, -0.5, -1), Vector3(2, 1, 2))]
	if c.genre == "foret":
		var a: Dictionary = monde.plaine.arbres[c.k]
		return [Transform3D(Basis(), a.p), AABB(Vector3(-1.1, 0, -1.1) * a.e, Vector3(2.2, 4.4, 2.2) * a.e)]
	if c.genre == "metier":
		var e := Vector2(emprise(c)) * Batiment.T
		var haut := 4.0
		for b in c.noeud.get_children():
			if b is Batiment:
				haut = maxf(haut, b.taille.y * Batiment.T)
		return [Transform3D(Basis(), c.noeud.position), AABB(Vector3(-e.x * 0.5, 0, -e.y * 0.5), Vector3(e.x, haut, e.y))]
	if est_batiment(c):
		var s := Vector3(c.noeud.taille) * Batiment.T
		return [Transform3D(Basis(), c.noeud.position), AABB(Vector3(-s.x * 0.5, 0, -s.z * 0.5), s)]
	if c.genre == "decoupe":
		return [c.noeud.transform, AABB(Vector3(-c.ajout.l * 0.5, 0, -0.8), Vector3(c.ajout.l, c.ajout.h, 1.2))]
	if c.genre == "portail":
		return [c.noeud.transform, AABB(Vector3(-3.4, 0, -0.9), Vector3(6.8, 7.6, 1.8))]
	if c.quoi in ["sapin", "arbre"]:
		return [Transform3D(Basis(), c.noeud.position), AABB(Vector3(-1.1, 0, -1.1), Vector3(2.2, 4.4, 2.2))]
	for n: Node in c.noeud.get_children():
		if n is CollisionShape3D:
			var s: Vector3 = (n.shape as BoxShape3D).size.max(Vector3.ONE)
			return [c.noeud.transform, AABB(n.position - s * 0.5, s)]
	return [c.noeud.transform, AABB(Vector3(-0.6, 0, -0.6), Vector3(1.2, 1.8, 1.2))]


func _sous_souris() -> Chose:
	var r := _rayon_souris()
	var mieux: Chose = null
	var loin: float = _sol.distance_to(r[0]) + 2.0
	for c in choses:
		if c.genre == "eau" or enlevee(c) or (c.genre != "foret" and not c.noeud.visible) or (c.genre == "foret" and not monde.plaine.arbres[c.k].vivant):
			continue
		var b := _boite_de(c)
		var t: Transform3D = b[0].affine_inverse()
		var p: Variant = b[1].intersects_ray(t * r[0], t.basis * r[1])
		if p != null:
			var d: float = (b[0] * p).distance_to(r[0])
			if d < loin:
				loin = d
				mieux = c
	if mieux == null:  # Rien dessus : c'est l'eau elle-même.
		for c in choses:
			if c.genre == "eau" and not enlevee(c) and Eau.dedans(eau_de(c), Vector2(_sol.x, _sol.z)):
				return c
	return mieux


## Un lieu de l'histoire sous la souris ? On explique pourquoi il ne bouge pas.
func _explique() -> void:
	if zone != "monde":
		if monde.refus_ici(_sol.x, _sol.z) not in ["", "Hors de la carte"]:
			dit.emit("Un lieu de l'histoire : il reste à sa place.", false)
		return
	var p := Vector2(_sol.x, _sol.z)
	if Camps.dedans(p, 2.0):
		dit.emit("Un camp de NORMA : il reste à sa place.", false)
	elif Barrages.reserve(p.x, p.y):
		dit.emit("Un grand barrage de l'histoire : il reste à sa place.", false)
	elif Rect2(-45, -154, 31, 24).has_point(p):
		dit.emit("Le chantier et ses bombes : il reste à sa place.", false)


func _unhandled_input(e: InputEvent) -> void:
	if monde == null or en_essai:
		if en_essai and e is InputEventKey and e.pressed and not e.echo and e.keycode == KEY_F5:
			revient()
			get_viewport().set_input_as_handled()
		return
	if e is InputEventMouseMotion:
		_souris = e.position
		if e.button_mask & MOUSE_BUTTON_MASK_RIGHT:
			lacet -= e.relative.x * 0.006
			tangage = clampf(tangage - e.relative.y * 0.005, -1.55, -0.12)
		elif e.button_mask & MOUSE_BUTTON_MASK_MIDDLE:
			vise -= Vector2(e.relative.x, e.relative.y / maxf(0.3, -sin(tangage))).rotated(-lacet) * recul * 0.00125
			_borne_vise()
	elif e is InputEventMouseButton:
		_souris = e.position
		_bouton_souris(e)
	elif e is InputEventKey and e.pressed:
		_touche(e)


func _bouton_souris(e: InputEventMouseButton) -> void:
	if e.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN] and e.pressed:
		var s := -1.0 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 1.0
		if e.ctrl_pressed and outil >= Outil.RELIEF:
			regle_rayon(rayon * (1.0 - 0.12 * s))
			return
		var avant := recul
		recul = clampf(recul * (1.0 + 0.13 * s), 9.0, 620.0)
		if s < 0.0:  # On s'approche de ce que montre la souris.
			vise = vise.lerp(Vector2(_sol.x, _sol.z), 1.0 - recul / avant)
			_borne_vise()
	elif e.button_index == MOUSE_BUTTON_RIGHT and e.pressed:
		_depart_ecran = e.position
	elif e.button_index == MOUSE_BUTTON_RIGHT:
		if e.position.distance_to(_depart_ecran) < 4.0 and not modele.is_empty():  # Un simple clic droit repose ce qu'on tient.
			modele = {}
			_lache_fantome()
			change.emit()
	elif e.button_index == MOUSE_BUTTON_LEFT:
		if e.pressed:
			_sol = _touche_sol()
			_appuie(e)
		else:
			_relache()


func _appuie(e: InputEventMouseButton) -> void:
	_depart = _sol
	_depart_ecran = e.position
	if outil >= Outil.RELIEF:
		_commence()
		_trait_change = false
		_palier = monde.hauteur(_sol.x, _sol.z)
		if outil == Outil.FORET:
			_prepare_semis()
		_tire = "pinceau"
		if outil == Outil.RELIEF and pinceau == Pinceau.COLLINES:
			genere_collines()
		return
	if modele.get("quoi", "") == "riviere":
		_cours = PackedVector2Array()
		_pas_cours = 8.0
		_tire = "riviere"
		return
	if modele.get("genre", "") == "decoupe":
		_tire = "rangee"
		return
	if not modele.is_empty():
		_pose_modele()
		return
	var c := _sous_souris()
	if c == null:
		if not e.ctrl_pressed:
			choix.clear()
		_tire = "cadre"
		_explique()
	elif e.ctrl_pressed:
		if c in choix:
			choix.erase(c)
		else:
			choix.append(c)
	else:
		if not c in choix:
			choix.assign([c])
		_tire = "deplace"
		_places = {}
		for x in choix:
			_places[choses.find(x)] = place(x)
	choix_change.emit()


## Où irait chaque chose prise, avec le déplacement en cours. Maj : par pas d'un bloc.
func _tirees() -> Array:
	var d := _sol - _depart
	if Input.is_key_pressed(KEY_SHIFT):
		d = d.snapped(Vector3.ONE * Batiment.T)
	var l := []
	for k: int in _places:
		var p: Array = _places[k]
		l.append([choses[k], [p[0] + d.x, p[1] + d.z, p[2]]])
	return l


func _bouge_vraiment() -> bool:
	return _souris.distance_to(_depart_ecran) > 5.0


func _relache() -> void:
	var quoi := _tire
	_tire = ""
	match quoi:
		"riviere":
			if not modele.is_empty():
				_finit_riviere()
		"rangee":
			if not modele.is_empty():
				_pose_rangee()
		"pinceau":
			if _trait_change:
				_valide(outil == Outil.RELIEF)
				if a_plaine() and (outil == Outil.RELIEF or carte.peinture.plaine != _annules[-1].peinture.plaine):
					monde.plaine.redessine(0, true)
				_herbe_partout()
			_avant = null
		"deplace":
			if not _bouge_vraiment():
				return
			var l := _tirees()
			for x: Array in l:
				var r := refus(x[0], x[1][0], x[1][1], choix)
				if r != "":
					dit.emit(r + ".", true)
					_accorde(false)
					return
			_commence()
			for x: Array in l:
				if x[0].suit == null or not x[0].suit in choix or carte.bouge.has(x[0].cle):  # Sa caisse suit déjà le bâtiment.
					_deplace(x[0], x[1])
			_valide(choix.any(marque_le_sol))
			choix_change.emit()
		"cadre":
			if _bouge_vraiment():
				var r := Rect2(_depart_ecran, Vector2.ZERO).expand(_souris)
				for c in choses:
					var b := _boite_de(c)
					var p: Vector3 = b[0] * b[1].get_center()
					if not enlevee(c) and not c in choix and not cam.is_position_behind(p) and r.has_point(cam.unproject_position(p)) and (c.genre != "foret" or monde.plaine.arbres[c.k].vivant):
						choix.append(c)
				choix_change.emit()


func regle_rayon(r: float) -> void:
	rayon = clampf(r, 2.0, 90.0)
	change.emit()


func _touche(e: InputEventKey) -> void:
	if e.ctrl_pressed:
		match e.keycode:
			KEY_Z:
				if e.shift_pressed:
					refais()
				else:
					annule()
			KEY_Y: refais()
			KEY_D: duplique()
			KEY_S:
				if enregistre():
					dit.emit("Carte enregistrée.", false)
			_: return
	else:
		match e.keycode:
			KEY_DELETE, KEY_BACKSPACE: supprime()
			KEY_R: tourne(-1.0 if e.shift_pressed else 1.0)
			KEY_F5: vue.demande_essai()
			KEY_F1: vue.aide()
			KEY_F: cadre_choix()
			KEY_ESCAPE:
				if not modele.is_empty():
					modele = {}
					_lache_fantome()
					change.emit()
				elif outil != Outil.CHOISIR:
					prend_outil(Outil.CHOISIR)
				else:
					choix.clear()
					choix_change.emit()
			_: return
	get_viewport().set_input_as_handled()


## Va se placer devant ce qui est pris.
func cadre_choix() -> void:
	if choix.is_empty():
		return
	var s := Vector2.ZERO
	for c in choix:
		s += Vector2(place(c)[0], place(c)[1])
	vise = s / choix.size()
	recul = 45.0


func _borne_vise() -> void:
	var r := cadre_monde()
	vise = vise.clamp(r.position, r.end)


# --- Chaque image ---------------------------------------------------------------------

func _process(dt: float) -> void:
	if _attente > 0.0 and _tire == "":
		_attente -= dt
		if _attente <= 0.0:
			enregistre()
	if monde == null:
		return
	if get_viewport().gui_get_focus_owner() == null and not Input.is_key_pressed(KEY_CTRL):
		var v := Vector2(float(Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT)) - float(Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT)),
			float(Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN)) - float(Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP)))
		if v != Vector2.ZERO:
			vise += v.normalized().rotated(-lacet) * recul * dt * 0.9
			_borne_vise()
	_place_camera(dt)
	_sol = _touche_sol()
	if _tire == "pinceau":
		match outil:
			Outil.RELIEF: _sculpte(dt)
			Outil.PEINDRE: _peins()
			Outil.FORET: _plante(dt)
	elif _tire == "riviere":
		_trace_riviere()
	elif _tire == "deplace" and _bouge_vraiment():
		for x: Array in _tirees():
			_montre_ailleurs(x[0], x[1])
		_accorde_suiveurs()
	_suit_fantome()
	_redessine()
	if _eau_sale and _tire != "pinceau":
		_refait_eau()
	monde.heros.position = Vector3(vise.x, monde.hauteur(clampf(vise.x, monde.boite.position.x if monde.pourtour else Sol.X0, Plaine.X1), vise.y), vise.y)
	for h in monde.herbes:
		h._process(dt)
	_dessine_traits()


func _montre_ailleurs(c: Chose, p: Array) -> void:
	if c.genre == "foret":
		var a: Dictionary = monde.plaine.arbres[c.k]
		a.p = Vector3(p[0], monde.hauteur(p[0], p[1]) - 0.1, p[1])
		monde.plaine._lots[a.lot].multimesh.set_instance_transform(a.i, Transform3D(c.socle, a.p))
	elif c.genre == "objet":
		monde.couche(c.noeud, p[0], p[1], p[2])
	else:
		c.noeud.position = Vector3(p[0], monde.hauteur(p[0], p[1]) if c.genre != "decoupe" else Decoupe.pied(monde, p[0], p[1], p[2], c.ajout.l), p[1])
		if c.genre == "metier":
			_pose_alentours(c.noeud, p)
		elif c.genre == "eau":
			c.noeud.visible = true


func _place_camera(dt: float) -> void:
	var k := 1.0 - exp(-dt * 12.0)
	_vise = _vise.lerp(vise, k)
	_recul = lerpf(_recul, recul, k)
	_lacet = lerpf(_lacet, lacet, k)
	_tangage = lerpf(_tangage, tangage, k)
	var bas := monde.hauteur(clampf(_vise.x, monde.boite.position.x if monde.pourtour else Sol.X0, Plaine.X1), _vise.y)
	var b := Basis.from_euler(Vector3(_tangage, _lacet, 0))
	cam.global_transform = Transform3D(b, Vector3(_vise.x, bas, _vise.y) + b.z * _recul)
	cam.near = clampf(_recul * 0.02, 0.2, 4.0)
	monde._soleil.directional_shadow_max_distance = clampf(_recul * 2.2, 60.0, 420.0)


func _dessine_traits() -> void:
	_traits.clear_surfaces()
	_traits.surface_begin(Mesh.PRIMITIVE_TRIANGLES)
	_segment(Vector3.ZERO, Vector3.ZERO, Color.TRANSPARENT)
	var tire := _tire == "deplace" and _bouge_vraiment()
	var tirees := {}
	if tire:
		for x: Array in _tirees():
			tirees[x[0]] = refus(x[0], x[1][0], x[1][1], choix) != ""
	for c in choix:
		if c.genre == "eau":
			_contour(eau_de(c, [c.noeud.position.x, c.noeud.position.z, c.noeud.rotation.y] if tire else []), ROUGE if tirees.get(c, false) else JAUNE)
		else:
			_boite_traits(_boite_de(c), ROUGE if tirees.get(c, false) else JAUNE)
	if _tire == "riviere" and _cours.size() > 0:
		var pts := []
		for p in _cours + PackedVector2Array([Vector2(_sol.x, _sol.z)]):
			pts.append_array([p.x, p.y])
		_contour(modele.merged({"x": 0.0, "z": 0.0, "rot": 0.0, "pts": pts}, true), JAUNE)
	if _fantome and modele.genre == "eau":
		_contour(modele.merged({"x": _sol.x, "z": _sol.z, "rot": _rot}, true), JAUNE if _refus_modele() == "" else ROUGE)
	elif _fantome:
		var c := Chose.new()
		c.genre = modele.genre
		c.quoi = modele.quoi
		c.noeud = _fantome
		c.ajout = modele
		_boite_traits(_boite_de(c), JAUNE if _refus_modele() == "" else ROUGE)
	if outil >= Outil.RELIEF:
		var coul := Color.WHITE
		if outil == Outil.PEINDRE and couleur >= 0:
			coul = Color(Carte.PEINTURES[couleur].c, 1.0).lightened(0.2)
		if monde.refus_ici(_sol.x, _sol.z) == "Hors de la carte":
			coul = ROUGE
		for k in 48:
			var a := _sol_a(Vector2(_sol.x, _sol.z) + Vector2.from_angle(k * TAU / 48) * rayon)
			_segment(a, _sol_a(Vector2(_sol.x, _sol.z) + Vector2.from_angle((k + 1) * TAU / 48) * rayon), coul)
	_traits.surface_end()


## Les rives d'une étendue d'eau.
func _contour(e: Dictionary, coul: Color) -> void:
	for l in Eau.contour(e):
		for k in l.size() - 1:
			_segment(_sol_a(l[k]), _sol_a(l[k + 1]), coul)


func _sol_a(p: Vector2) -> Vector3:
	return Vector3(p.x, monde.eau.dessus(clampf(p.x, monde.boite.position.x if monde.pourtour else Sol.X0, Plaine.X1), p.y) + 0.15, p.y)


## Un trait plat, toujours de la même épaisseur à l'écran.
func _segment(a: Vector3, b: Vector3, coul: Color) -> void:
	var vers := cam.global_position - (a + b) * 0.5
	var l := (b - a).cross(vers).normalized() * vers.length() * 0.0021
	for p: Vector3 in [a - l, a + l, b + l, a - l, b + l, b - l]:
		_traits.surface_set_color(coul)
		_traits.surface_add_vertex(p)


func _boite_traits(b: Array, coul: Color) -> void:
	var a: AABB = b[1].grow(0.08)
	for k in 8:
		for bit: int in [1, 2, 4]:
			if not k & bit:
				_segment(b[0] * _coin(a, k), b[0] * _coin(a, k | bit), coul)


static func _coin(a: AABB, k: int) -> Vector3:
	return a.position + a.size * Vector3(k & 1, (k >> 1) & 1, (k >> 2) & 1)


# --- Essayer --------------------------------------------------------------------------

## Une vraie partie sur cette carte, là où l'on regarde.
func essaie() -> void:
	if en_essai:
		return
	enregistre()
	var ici := vise
	if monde.refus_ici(ici.x, ici.y) != "":
		ici = Vector2(0, 6)
	var murs := _batis_fixes.duplicate()
	for c in choses:
		if est_batiment(c) and not enlevee(c):
			var d := Vector2(emprise(c)) * Batiment.T
			murs.append(Rect2(Vector2(place(c)[0], place(c)[1]) - d * 0.5, d))
	for r: Rect2 in murs:  # Pas dans un mur.
		if r.grow(1.0).has_point(ici):
			ici = Vector2(r.get_center().x, r.end.y + 3.0)
	en_essai = true
	_ferme_monde()
	await get_tree().process_frame
	Carte.edition = false
	Carte.imposee = racine
	vue.cache(true)
	Jeu.reglages.merge({"son": true}, true)
	get_parent().essaie(ici, lacet, niveau_essai, zone)


func revient() -> void:
	if not en_essai:
		return
	get_parent().arrete_essai()
	Jeu.reglages.merge({"son": false}, true)
	await get_tree().process_frame
	await get_tree().process_frame
	en_essai = false
	vue.cache(false)
	_ouvre_monde()


func _notification(quoi: int) -> void:
	if quoi == NOTIFICATION_WM_CLOSE_REQUEST and carte and not enregistree:
		enregistre()
