class_name Machine
extends CharacterBody3D
## Le Tamanorme, tamanoir-aspirateur municipal de NORMA. On le démonte pièce par pièce :
## chaque coup abîme la pièce la plus proche, une pièce abîmée se descelle, et le héros l'arrache.
## Chaque pièce perdue lui retire une attaque et change sa façon de bouger (voir `attaques`).

signal reveillee
signal piece_perdue(titre: String)
signal vaincue_par_heros

enum Etat { PATROUILLE, POURSUIT, PREPARE, ASPIRE, CHARGE, BALAIE, PIETINE, TIRE, BOUSCULE, SONNE, AGONIE, NOYAU, VAINCU }

const GRIS := Color(0.44, 0.54, 0.82)
const SOMBRE := Color(0.24, 0.21, 0.4)
const CREME := Color(1.0, 0.95, 0.8)
const ORANGE := Color(1.0, 0.55, 0.12)
const PLUMEAU := Color(1.0, 0.36, 0.64)
const CHEZ_LUI := Vector3(0, 0, -64)
const VUE := 25.0
const MODELE := "res://modeles/tamanorme.glb"  ## Dessiné dans 3D Builds, voir outils/dessin_tamanorme.py.
const RAYON_COLIS := 2.3
const DUREE_CHARGE := 1.5

## Secondes de préparation : c'est le temps qu'a le joueur pour réagir.
const PREPARATION := {Etat.ASPIRE: 0.9, Etat.CHARGE: 1.0, Etat.BALAIE: 0.55, Etat.PIETINE: 0.65, Etat.TIRE: 0.7, Etat.BOUSCULE: 0.5}
const ANNONCES := {
	Etat.ASPIRE: ["Aspiration réglementaire.", "Détritus détecté : vous."],
	Etat.CHARGE: ["Priorité à droite. À MOI.", "Dégagez la chaussée !"],
	Etat.BALAIE: ["Dépoussiérage arrière !"],
	Etat.PIETINE: ["Tampon officiel !"],
	Etat.TIRE: ["Expédition de colis !", "Retour des encombrants."],
	Etat.BOUSCULE: ["Coup de boule (article 7)."],
}
const PLAINTES := {
	"trompe": "Je ne sens plus rien. Littéralement.",
	"queue": "Équilibre : non fourni.",
	"cuve": "Oh, je me sens LÉGER.",
	"patte": "Patte manquante. Remplir le formulaire.",
	"pattes": "Je… vais ramper. Dignement.",
}


class Partie:
	var cle := ""
	var titre := ""
	var noeud: Node3D
	var centre := Vector3.ZERO  ## Dans le repère de `noeud`.
	var taille := Vector3.ONE
	var rayon := 1.0
	var pv := 1.0
	var pv_max := 1.0
	var descellee := false
	var perdue := false
	var pivot := Vector3.ZERO

	func centre_global() -> Vector3:
		return noeud.global_transform * centre


var monde: Monde
var etat := Etat.PATROUILLE
var parties: Array[Partie] = []
var vaincue := false
var active := false  ## Réveillée : le combat est en cours.
var temps := 0.0

var _t := 0.0
var _prochaine := Etat.ASPIRE
var _derniere := Etat.PATROUILLE
var _pause := 1.0
var _cap := PI
var _sens := 1.0
var _pas := 0.0
var _touche := false
var _tirs := 0
var _colis: Array[Dictionary] = []
var _secoue := 0.0
var _bulle_t := 0.0
var _fuite := 0.0
var _tenace := 0.0  ## Tant que c'est positif, rien ne l'assomme de nouveau.
var _abri := 0.0  ## Le noyau ne craint rien juste après sa sortie.

var _caisse := Node3D.new()
var _tete := Node3D.new()
var _segments: Array[Node3D] = []
var _roues: Array[Node3D] = []
var _noyau := Node3D.new()
var _bulle := Label3D.new()
var _forme := CollisionShape3D.new()
var _souffle := CPUParticles3D.new()
var _fumee := CPUParticles3D.new()
var _etoiles: MeshInstance3D
var _gyro := Node3D.new()
var _habits: Array[Dictionary] = []  ## Chaque pièce mobile a deux habits : le nouveau et l'ancien.

static var _brille: StandardMaterial3D
static var _maillages := {}


func _ready() -> void:
	collision_layer = 128
	collision_mask = 1 | 2
	floor_max_angle = deg_to_rad(65)  # Il doit pouvoir ressortir d'une tranchée.
	var b := BoxShape3D.new()
	b.size = Vector3(2.5, 2.8, 4.6)
	_forme.shape = b
	_forme.position.y = 1.45
	add_child(_forme)
	add_child(_caisse)
	_caisse.position.y = 2.0
	_modele()
	_cap = -PI / 2
	rotation.y = _cap


# --- Modèle --------------------------------------------------------------------

func _modele() -> void:
	# Le corps : rayé comme un tamanoir, avec des moignons câblés sous chaque pièce.
	var f := Formes.new() \
		.boule(Vector3(1.2, 1.05, 2.15), Vector3.ZERO, GRIS, 9, 6) \
		.boite(Vector3(2.3, 0.32, 0.34), Vector3(0, 0.25, -0.95), CREME, Vector3(0.5, 0, 0)) \
		.boite(Vector3(2.42, 0.34, 0.42), Vector3(0, 0.0, -0.55), SOMBRE, Vector3(0.5, 0, 0)) \
		.boite(Vector3(1.5, 0.3, 2.6), Vector3(0, -0.85, 0.1), SOMBRE) \
		.boite(Vector3(2.5, 0.2, 0.5), Vector3(0, -0.55, 1.2), ORANGE) \
		.cylindre(0.5, 0.5, 0.2, Vector3(0, 0.95, 0.35), SOMBRE, Vector3.ZERO, 8) \
		.cylindre(0.34, 0.34, 0.3, Vector3(0, 0.35, 2.0), SOMBRE, Vector3(PI / 2, 0, 0), 8)
	for s: float in [-1.0, 1.0]:
		f.cylindre(0.36, 0.36, 0.35, Vector3(1.05 * s, -0.25, -1.1), SOMBRE, Vector3(0, 0, PI / 2), 8)
		f.boite(Vector3(0.3, 0.9, 0.5), Vector3(1.05 * s, -0.9, 1.35), GRIS.darkened(0.2))
		f.boite(Vector3(0.06, 0.34, 1.0), Vector3(1.19 * s, 0.1, 0.5), CREME)
	for k in 5:  # Câbles coupés, cachés tant que la pièce est en place.
		var c: Color = [Color(0.9, 0.2, 0.2), Color(0.2, 0.7, 0.4), Color(0.95, 0.8, 0.2)][k % 3]
		f.cylindre(0.04, 0.04, 0.35, Vector3(-0.28 + k * 0.14, 1.12, 0.35 + 0.1 * (k % 2)), c, Vector3(0.3, 0, 0.4 * (k - 2)), 4)
		f.cylindre(0.04, 0.04, 0.35, Vector3(-0.2 + k * 0.1, 0.35 + 0.08 * (k % 2), 2.25), c, Vector3(PI / 2 + 0.3 * (k - 2), 0, 0), 4)
	_habille(_caisse, "caisse", f)
	for s: float in [-1.0, 1.0]:
		var r := Formes.new().cylindre(0.72, 0.72, 0.34, Vector3.ZERO, Color(0.13, 0.13, 0.16), Vector3(0, 0, PI / 2), 10) \
			.cylindre(0.4, 0.4, 0.38, Vector3.ZERO, ORANGE, Vector3(0, 0, PI / 2), 6) \
			.boite(Vector3(0.4, 0.9, 0.12), Vector3.ZERO, CREME)
		var roue := Node3D.new()
		roue.position = Vector3(1.3 * s, -1.28, 1.4)
		_caisse.add_child(roue)
		_habille(roue, "roue", r)
		_roues.append(roue)
	# La tête reste : ce sont ses yeux qui racontent la suite.
	_tete.position = Vector3(0, 0.3, -1.95)
	_caisse.add_child(_tete)
	var t := Formes.new() \
		.boule(Vector3(0.62, 0.6, 0.85), Vector3(0, 0.1, -0.35), GRIS.lightened(0.08), 8, 5) \
		.cylindre(0.34, 0.34, 0.3, Vector3(0, -0.02, -1.05), SOMBRE, Vector3(PI / 2, 0, 0), 8) \
		.boite(Vector3(1.0, 0.13, 0.3), Vector3(0, 0.52, -0.55), SOMBRE, Vector3(-0.2, 0, 0))
	for s: float in [-1.0, 1.0]:
		t.boite(Vector3(0.3, 0.3, 0.16), Vector3(0.36 * s, 0.3, -0.78), Color(1, 0.98, 0.85), Vector3(0, -0.35 * s, 0))
		t.boite(Vector3(0.11, 0.15, 0.06), Vector3(0.33 * s, 0.27, -0.88), Color(0.1, 0.1, 0.14), Vector3(0, -0.35 * s, 0))
		t.cylindre(0.2, 0.06, 0.4, Vector3(0.45 * s, 0.7, -0.05), GRIS, Vector3(0, 0, -0.4 * s), 5)
	_habille(_tete, "tete", t)
	var globe := Formes.new().cylindre(0.17, 0.13, 0.26, Vector3.ZERO, ORANGE, Vector3.ZERO, 6) \
		.boite(Vector3(0.4, 0.1, 0.1), Vector3.ZERO, Color(1, 0.9, 0.4))
	_habille(_gyro, "gyro", globe)
	_gyro.position = Vector3(0, 0.78, -0.25)
	_tete.add_child(_gyro)

	var trompe := _partie("trompe", "Trompe", _tete, Vector3(0, -0.02, -1.15), Vector3(0, -0.5, -1.5), Vector3(0.9, 0.9, 3.0), 0.9, 34.0)
	var parent := trompe
	for k in 4:  # Segments emboîtés : la trompe ondule.
		var g := Node3D.new()
		g.position = Vector3.ZERO if k == 0 else Vector3(0, 0, -0.72)
		var r0 := 0.42 - k * 0.055
		var m := Formes.new().cylindre(r0, r0 - 0.055, 0.78, Vector3(0, 0, -0.36), CREME if k % 2 else GRIS.lightened(0.15), Vector3(-PI / 2, 0, 0), 8) \
			.cylindre(r0 + 0.05, r0 + 0.05, 0.12, Vector3(0, 0, -0.04), ORANGE, Vector3(PI / 2, 0, 0), 8)
		if k == 3:  # La brosse au bout.
			m.boite(Vector3(1.25, 0.3, 0.42), Vector3(0, 0, -0.86), SOMBRE).boite(Vector3(1.0, 0.16, 0.06), Vector3(0, 0, -1.08), Color(0.05, 0.05, 0.07))
			for i in 6:
				m.boite(Vector3(0.1, 0.16, 0.34), Vector3(-0.5 + i * 0.2, -0.2, -0.86), PLUMEAU)
		_habille(g, "trompe%d" % (k + 1), m)
		parent.add_child(g)
		parent = g
		_segments.append(g)

	var queue := _partie("queue", "Queue-plumeau", _caisse, Vector3(0, 0.35, 2.05), Vector3(0, 0.35, 1.5), Vector3(1.4, 1.4, 2.8), 1.15, 26.0)
	var q := Formes.new().cylindre(0.2, 0.14, 1.2, Vector3(0, 0.05, 0.55), ORANGE, Vector3(PI / 2, 0, 0), 6)
	for k in 4:
		var r := 0.62 + 0.3 * sin((k + 0.6) * 0.8)
		q.cylindre(r, r * 0.35, 0.8, Vector3(0, 0.12 + k * 0.13, 1.05 + k * 0.5), PLUMEAU.lightened(k * 0.09), Vector3(PI / 2 - 0.25, k * 0.5, 0), 7)
	_habille(queue, "queue", q)

	var cuve := _partie("cuve", "Cuve à colis", _caisse, Vector3(0, 1.0, 0.35), Vector3(0, 0.65, 0), Vector3(1.7, 1.6, 2.2), 1.15, 30.0)
	var c := Formes.new().cylindre(0.75, 0.75, 1.9, Vector3(0, 0.72, 0.05), CREME, Vector3(PI / 2, 0, 0), 9) \
		.boite(Vector3(1.1, 0.3, 1.3), Vector3(0, 0.08, 0.05), SOMBRE) \
		.cylindre(0.42, 0.55, 0.8, Vector3(0, 1.45, -0.35), ORANGE, Vector3(-0.5, 0, 0), 8) \
		.cylindre(0.4, 0.4, 0.06, Vector3(0, 1.82, -0.56), SOMBRE, Vector3(-0.5, 0, 0), 8)
	for z: float in [-0.75, 0.85]:
		c.cylindre(0.79, 0.79, 0.14, Vector3(0, 0.72, z), ORANGE, Vector3(PI / 2, 0, 0), 9)
	_habille(cuve, "cuve", c)
	for s: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = "NORMA"
		l.font = load("res://polices/LilitaOne.ttf")
		l.font_size = 60
		l.outline_size = 0
		l.modulate = SOMBRE
		l.pixel_size = 0.006
		l.position = Vector3(0.77 * s, 0.75, 0.05)
		l.rotation.y = PI / 2 * s
		cuve.add_child(l)

	for s: float in [-1.0, 1.0]:
		var p := _partie("patte_g" if s < 0.0 else "patte_d", "Patte gauche" if s < 0.0 else "Patte droite", _caisse,
			Vector3(1.25 * s, -0.25, -1.1), Vector3(0.1 * s, -0.85, -0.15), Vector3(0.9, 2.1, 1.2), 0.95, 26.0)
		var g := Formes.new().boule(Vector3(0.42, 0.46, 0.5), Vector3.ZERO, ORANGE, 7, 4) \
			.cylindre(0.42, 0.3, 1.0, Vector3(0.06 * s, -0.6, 0), GRIS, Vector3.ZERO, 7) \
			.boite(Vector3(0.7, 0.2, 0.7), Vector3(0.06 * s, -0.85, 0), CREME) \
			.boite(Vector3(0.8, 0.55, 0.95), Vector3(0.08 * s, -1.4, -0.1), SOMBRE)
		for i in 3:
			g.cylindre(0.13, 0.01, 0.75, Vector3((0.08 * s) - 0.26 + i * 0.26, -1.5, -0.8), CREME, Vector3(-PI / 2 - 0.25, 0, 0), 4)
		_habille(p, "patteg" if s < 0.0 else "patted", g)

	# Le noyau : ce qu'il y avait dedans, en tout petit.
	_habille(_noyau, "noyau", Formes.new().cylindre(0.75, 0.62, 0.36, Vector3(0, 0.32, 0), CREME, Vector3.ZERO, 10) \
		.cylindre(0.78, 0.78, 0.1, Vector3(0, 0.26, 0), ORANGE, Vector3.ZERO, 10) \
		.boule(Vector3(0.34, 0.32, 0.4), Vector3(0, 0.68, -0.15), GRIS, 7, 4) \
		.cylindre(0.13, 0.05, 0.55, Vector3(0, 0.62, -0.72), GRIS.lightened(0.2), Vector3(-PI / 2 - 0.3, 0, 0), 6) \
		.boite(Vector3(0.18, 0.2, 0.08), Vector3(-0.16, 0.8, -0.46), Color.WHITE).boite(Vector3(0.18, 0.2, 0.08), Vector3(0.16, 0.8, -0.46), Color.WHITE) \
		.boite(Vector3(0.07, 0.09, 0.04), Vector3(-0.14, 0.78, -0.51), SOMBRE).boite(Vector3(0.07, 0.09, 0.04), Vector3(0.14, 0.78, -0.51), SOMBRE) \
		.cylindre(0.16, 0.02, 0.6, Vector3(0, 0.6, 0.75), PLUMEAU, Vector3(PI / 2 - 0.5, 0, 0), 6))
	_noyau.visible = false
	_noyau.scale = Vector3.ONE * 1.3
	add_child(_noyau)

	_bulle.font = load("res://polices/LilitaOne.ttf")
	_bulle.font_size = 58
	_bulle.outline_size = 18
	_bulle.modulate = Color(1, 0.86, 0.6)
	_bulle.outline_modulate = Color(0.1, 0.08, 0.16)
	_bulle.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	_bulle.no_depth_test = true
	_bulle.pixel_size = 0.013
	_bulle.visible = false
	add_child(_bulle)

	# Traits d'air avalés par la trompe.
	var trait_ := BoxMesh.new()
	trait_.size = Vector3(0.05, 0.05, 1.1)
	_souffle.mesh = trait_
	var blanc := StandardMaterial3D.new()
	blanc.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	blanc.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	blanc.albedo_color = Color(1, 1, 1, 0.6)
	_souffle.material_override = blanc
	_souffle.amount = 34
	_souffle.lifetime = 0.55
	_souffle.emission_shape = CPUParticles3D.EMISSION_SHAPE_BOX
	_souffle.emission_box_extents = Vector3(2.4, 1.0, 1.5)
	_souffle.position = Vector3(0, 1.4, -14.0)
	_souffle.direction = Vector3(0, 0, 1)
	_souffle.spread = 2.0
	_souffle.gravity = Vector3.ZERO
	_souffle.initial_velocity_min = 13.0
	_souffle.initial_velocity_max = 18.0
	_souffle.local_coords = true
	_souffle.emitting = false
	_souffle.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_souffle)

	# Fumée : il en sort davantage à chaque pièce perdue.
	var rond := SphereMesh.new()
	rond.radial_segments = 5
	rond.rings = 3
	rond.radius = 0.25
	rond.height = 0.5
	_fumee.mesh = Formes.seule(rond)
	_fumee.material_override = Formes.materiau()
	_fumee.color = Color(0.28, 0.27, 0.32)
	_fumee.amount = 12
	_fumee.lifetime = 1.4
	_fumee.direction = Vector3.UP
	_fumee.spread = 14.0
	_fumee.gravity = Vector3(0, 2.0, 0)
	_fumee.initial_velocity_min = 1.0
	_fumee.initial_velocity_max = 2.2
	_fumee.scale_amount_min = 0.5
	_fumee.scale_amount_max = 1.3
	_fumee.position.y = 0.9
	_fumee.emitting = false
	_fumee.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_caisse.add_child(_fumee)

	var e := Formes.new()
	for k in 5:
		var a := k * TAU / 5
		e.boite(Vector3(0.24, 0.24, 0.24), Vector3(cos(a), 0, sin(a)) * 0.95, Color(1, 0.85, 0.2), Vector3(0.8, a, 0.8))
	_etoiles = e.noeud()
	_etoiles.position = Vector3(0, 1.25, -0.3)
	_etoiles.visible = false
	_tete.add_child(_etoiles)


## Donne ses deux habits à une pièce mobile. L'ancien n'est fabriqué que si on le demande.
func _habille(support: Node3D, nom: String, ancien: Formes) -> void:
	_habits.append({"support": support, "nom": nom, "ancien": ancien, "noeuds": {}})
	_montre(_habits[-1])


## Le réglage « Nouveau Tamanorme » change d'habit tout de suite, même sur les pièces déjà arrachées.
func regle() -> void:
	for h in _habits:
		if is_instance_valid(h.support):
			_montre(h)


func _montre(h: Dictionary) -> void:
	var neuf: bool = Jeu.reglages.tamanorme
	if not h.noeuds.has(neuf):
		var n := MeshInstance3D.new()
		n.mesh = _maillage(h.nom) if neuf else (h.ancien as Formes).maillage()
		for p in parties:
			if p.descellee and (p.noeud == h.support or p.noeud.is_ancestor_of(h.support)):
				n.material_overlay = _materiau_brillant()
		h.support.add_child(n)
		h.noeuds[neuf] = n
	for k: bool in h.noeuds:
		h.noeuds[k].visible = k == neuf


## Lu une seule fois, puis gardé d'une partie à l'autre.
static func _maillage(nom: String) -> ArrayMesh:
	if _maillages.is_empty():
		var scene: Node3D = (load(MODELE) as PackedScene).instantiate()
		for n: MeshInstance3D in scene.find_children("*", "MeshInstance3D"):
			var f := Formes.new()
			for k in n.mesh.get_surface_count():
				f.surface(n.mesh, k, (n.mesh.surface_get_material(k) as BaseMaterial3D).albedo_color)
			_maillages[String(n.name)] = f.maillage()
		scene.free()
	return _maillages[nom]


func _partie(cle: String, titre: String, parent: Node3D, pivot: Vector3, centre: Vector3, taille: Vector3, rayon: float, pv: float) -> Node3D:
	var p := Partie.new()
	p.cle = cle
	p.titre = titre
	p.noeud = Node3D.new()
	p.noeud.position = pivot
	p.pivot = pivot
	p.centre = centre
	p.taille = taille
	p.rayon = rayon
	p.pv = pv
	p.pv_max = pv
	parent.add_child(p.noeud)
	parties.append(p)
	return p.noeud


# --- Pièces --------------------------------------------------------------------

func partie(cle: String) -> Partie:
	for p in parties:
		if p.cle == cle:
			return p
	return null


func reste(cle: String) -> bool:
	return not partie(cle).perdue


func pattes() -> int:
	return int(reste("patte_g")) + int(reste("patte_d"))


func restantes() -> int:
	var n := 0
	for p in parties:
		n += int(not p.perdue)
	return n


func bouche() -> Vector3:
	return _segments[3].global_transform * Vector3(0, 0, -1.0) if reste("trompe") else _tete.global_position


func hauteur() -> float:
	return 1.8 if etat == Etat.NOYAU else 5.0


## Le héros a tapé dans cette sphère. Renvoie 1 si la machine a été touchée.
func encaisse(centre: Vector3, rayon: float, degats: float, impulsion: Vector3) -> int:
	if vaincue or etat == Etat.AGONIE:
		return 0
	if etat == Etat.NOYAU:
		if _abri <= 0.0 and centre.distance_to(position + Vector3.UP * 0.6) < rayon + 1.2:
			_envole(impulsion)
			return 1
		return 0
	var touchees: Array[Partie] = []
	var mieux: Partie = null
	var ecart := 0.35
	for p in parties:
		if p.perdue:
			continue
		var d := centre.distance_to(p.centre_global()) - rayon - p.rayon
		if d < 0.0:
			touchees.append(p)
		if d < ecart:
			ecart = d
			mieux = p
	var vise := monde.visee.piece if monde.visee.active else null
	if vise and not vise.perdue and centre.distance_to(vise.centre_global()) - rayon - vise.rayon < 1.0:
		mieux = vise  # La pièce verrouillée passe avant les autres, avec un peu de marge.
		if not vise in touchees:
			touchees.append(vise)
	if mieux == null:
		var l := to_local(centre)
		if absf(l.x) < 1.2 + rayon and absf(l.z) < 2.3 + rayon and l.y < 3.2 + rayon:
			reveille()
			_secoue = 0.15
			Jeu.son("ting", -6.0, 0.7)
			return 1
		return 0
	reveille()
	_secoue = 0.3
	Jeu.son("ting", -8.0, 0.8)
	# Un coup normal vise une seule pièce ; un coup très large emporte tout ce qu'il touche.
	for p: Partie in (touchees if rayon > 3.4 else [mieux] as Array[Partie]):
		var force := degats * (1.6 if p.cle == "trompe" and etat == Etat.ASPIRE else 1.0)
		p.pv -= force
		if p.pv <= -p.pv_max * 0.8:  # Trop de coups : elle part toute seule.
			_detache(p, impulsion)
		elif p.pv <= 0.0 and not p.descellee:
			_descelle(p)
	return 1


func _descelle(p: Partie) -> void:
	p.descellee = true
	monde.destruction.texte(p.centre_global() + Vector3.UP, "ÇA BRANLE !", Color(1, 0.95, 0.4), 0.9)
	Jeu.son("casse", -2.0, 1.6)
	for m: MeshInstance3D in p.noeud.find_children("*", "MeshInstance3D", true, false):
		m.material_overlay = _materiau_brillant()
	if p.cle == "trompe" and etat == Etat.ASPIRE:
		_sonne(1.6)


static func _materiau_brillant() -> StandardMaterial3D:
	if _brille == null:
		_brille = StandardMaterial3D.new()
		_brille.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		_brille.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		_brille.albedo_color = Color(1, 0.85, 0.2, 0.4)
	return _brille


## La pièce descellée à portée de main, s'il y en a une.
func a_arracher(de: Vector3) -> Partie:
	var r: Partie = null
	var mieux := 3.9
	for p in parties:
		if monde.visee.active and p != monde.visee.piece:
			continue
		if p.descellee and not p.perdue:
			var c := p.centre_global()
			var d := Vector2(c.x - de.x, c.z - de.z).length()
			if d < mieux:
				mieux = d
				r = p
	return r


## Retire la pièce et la rend, prête à être portée.
func arrache(p: Partie) -> Piece:
	if p.perdue:
		return null
	var o := _separe(p)
	monde.destruction.texte(o.global_position + Vector3.UP, "SCRONTCH !", Color(1, 0.5, 0.25), 1.4)
	return o


func _detache(p: Partie, impulsion: Vector3) -> void:
	var o := _separe(p)
	o.part(impulsion * 1.1 + Vector3.UP * 7.0, false)


func _separe(p: Partie) -> Piece:
	p.perdue = true
	p.descellee = false
	for m: MeshInstance3D in p.noeud.find_children("*", "MeshInstance3D", true, false):
		m.material_overlay = null
	var o := Piece.new()
	o.prepare(monde, p)
	for k in 7:
		monde.destruction.debris(o.global_position, [ORANGE, SOMBRE, CREME][k % 3], Vector3.UP * 4.0)
	monde.destruction.poussiere(o.global_position, 1.3, Color(0.35, 0.34, 0.4))
	monde.secousse(o.global_position, 0.5)
	Jeu.son("arrache", 0.0)
	Jeu.vibre(90)
	monde.gagne_xp(50)
	_fumee.emitting = true
	_fumee.scale_amount_max = 1.3 + 0.35 * (5 - restantes())
	var plainte := p.cle
	if p.cle.begins_with("patte"):
		plainte = "patte" if pattes() == 1 else "pattes"
	dit(PLAINTES[plainte], 3.2)
	piece_perdue.emit(p.titre)
	if restantes() == 0:
		_agonise()
	else:
		if _tenace <= 0.0:
			_sonne(1.9)
		else:
			_repos(0.4)
	return o


## Une pièce lancée lui arrive dessus.
func recoit_piece(pos: Vector3) -> void:
	if vaincue or etat >= Etat.AGONIE or pos.distance_to(position + Vector3.UP * 1.5) > 5.5:
		return
	if etat == Etat.ASPIRE:
		dit("INDIGESTION !", 2.5)
		encaisse(bouche(), 1.0, 9.0, Vector3.UP * 5.0)
	if _tenace <= 0.0:
		_sonne(2.2)


# --- Combat --------------------------------------------------------------------

func dit(t: String, duree := 2.0) -> void:
	_bulle.text = t
	_bulle.visible = true
	_bulle_t = duree
	_bulle.scale = Vector3.ONE * 0.4
	_bulle.create_tween().tween_property(_bulle, "scale", Vector3.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func reveille() -> void:
	if active or vaincue:
		return
	active = true
	# Plus le héros est fort, plus elle est solide, mais bien moins vite que lui.
	var f := pow(maxf(1.0, Puissance.degats(monde.niveau) / 2.8), 0.45)
	if temps == 0.0:
		for p in parties:
			p.pv *= f
			p.pv_max *= f
	_change(Etat.POURSUIT)
	_pause = 1.6
	Jeu.son("alarme", -4.0)
	reveillee.emit()


## Les attaques possibles vu les pièces restantes. `devant` vaut 1 en face, -1 derrière.
func attaques(dist: float, devant: float) -> Array[Etat]:
	var r: Array[Etat] = []
	if reste("queue") and dist < 7.0 and devant < -0.1:
		return [Etat.BALAIE]
	if reste("trompe") and dist > 4.5 and dist < 16.0:
		r.append(Etat.ASPIRE)
	if pattes() > 0 and dist > 6.5:
		r.append(Etat.CHARGE)
	if reste("cuve") and dist > 6.0:
		r.append(Etat.TIRE)
	if pattes() > 0 and dist < 5.5 and devant > 0.2:
		r.append(Etat.PIETINE)
	if dist < 5.0 and devant > 0.4 and pattes() == 0:
		r.append(Etat.BOUSCULE)
	return r


func vitesse() -> float:
	return [1.5, 3.0, 4.4][pattes()] * (1.0 if reste("cuve") else 1.35)


func rotation_max() -> float:
	return ([0.8, 1.4, 1.9][pattes()] as float) * (1.0 if reste("queue") else 0.7)


func avant() -> Vector3:
	return Vector3(-sin(_cap), 0, -cos(_cap))


func _change(e: Etat) -> void:
	etat = e
	_t = 0.0
	_touche = false
	_souffle.emitting = e == Etat.ASPIRE
	_etoiles.visible = e == Etat.SONNE


func _sonne(duree: float) -> void:
	if etat >= Etat.AGONIE:
		return
	_change(Etat.SONNE)
	_pause = duree
	_tenace = duree + 6.0


func _prepare(e: Etat) -> void:
	_change(Etat.PREPARE)
	_prochaine = e
	_derniere = e
	dit(ANNONCES[e].pick_random(), 1.8)
	if e == Etat.CHARGE:
		Jeu.son("alarme", -8.0, 1.3)


func _physics_process(dt: float) -> void:
	_colis_volent(dt)
	if vaincue:
		return
	_t += dt
	_abri -= dt
	_tenace -= dt
	if active:
		temps += dt
	if _bulle.visible:
		_bulle_t -= dt
		_bulle.visible = _bulle_t > 0.0
	var h := monde.heros
	var d := h.position - position
	d.y = 0
	var dist := d.length()
	var u := d / maxf(dist, 0.01)
	var devant := avant().dot(u)
	var but := Vector3.ZERO
	var libre := not h.fige and h.sieste <= 0.0
	match etat:
		Etat.PATROUILLE:
			# Il aspire la route en rond, très consciencieusement.
			var a_ := _pas * 0.05
			var p := CHEZ_LUI + Vector3(cos(a_) * 8.0, 0, sin(a_) * 5.0) - position
			p.y = 0
			if p.length() > 1.0:
				_tourne(p.normalized(), dt, 1.5)
				but = avant() * 2.2
			if monde.en_jeu and libre and dist < VUE:
				reveille()
		Etat.POURSUIT:
			if not libre:  # Pause réglementaire pendant la sieste du héros.
				pass
			elif dist > 60.0:
				active = false
				_change(Etat.PATROUILLE)
			else:
				_tourne(u, dt)
				if dist > 5.0:
					but = avant() * vitesse()
				_pause -= dt
				if _pause <= 0.0:
					var choix := attaques(dist, devant)
					if choix.size() > 1:
						choix.erase(_derniere)
					if not choix.is_empty() and (devant > 0.6 or choix[0] == Etat.BALAIE or choix[0] == Etat.TIRE):
						_prepare(choix.pick_random())
		Etat.PREPARE:
			if _prochaine != Etat.BALAIE:
				_tourne(u, dt, rotation_max() * (0.5 if _t > PREPARATION[_prochaine] * 0.6 else 1.4))
			if _t > PREPARATION[_prochaine]:
				_change(_prochaine)
				if etat == Etat.ASPIRE:
					Jeu.son("aspire", -3.0)
		Etat.ASPIRE:
			_tourne(u, dt, 0.7)
			_aspire(h, dist, u, devant, dt)
			if _t > 2.6 and etat == Etat.ASPIRE:
				_repos(1.1)
		Etat.CHARGE:
			but = avant() * _elan_charge()
			if pattes() == 1:  # Une seule patte : il tire vers le côté qui manque.
				_cap += _virage() * dt
			_charge(h, dist)
		Etat.BALAIE:
			_cap += TAU / 0.55 * dt
			if not _touche and _t > 0.12 and dist < 6.2:
				_cogne(h, 15.0, u * 13.0 + Vector3.UP * 6.0)
			if _t > 0.55:
				monde.destruction.poussiere(position + Vector3.UP * 0.4, 2.6, Color(0.9, 0.85, 0.75))
				_repos(1.2)
		Etat.PIETINE:
			if not _touche:
				var c := position + avant() * 3.0
				monde.destruction.poussiere(c + Vector3.UP * 0.3, 2.4, Color(0.85, 0.78, 0.62))
				monde.secousse(c, 0.5)
				Jeu.son("boum", -4.0, 1.2)
				if h.position.distance_to(c) < 3.6 and h.position.y < position.y + 1.0:  # En l'air, on l'évite.
					_cogne(h, 14.0, u * 9.0 + Vector3.UP * 6.0)
				_touche = true
			if _t > 0.4:
				_repos(1.0)
		Etat.BOUSCULE:
			but = avant() * 5.0
			if not _touche and dist < 3.8 and devant > 0.2:
				_cogne(h, 8.0, u * 7.0 + Vector3.UP * 4.0)
			if _t > 0.35:
				_repos(2.4)
		Etat.TIRE:
			var nombre := 3 if pattes() > 0 else 5
			if _tirs < nombre and _t > _tirs * 0.32:
				_tirs += 1
				_lance_colis(h)
			if _t > nombre * 0.32 + 0.3:
				_repos(1.4)
		Etat.SONNE:
			if _t > _pause:
				_repos(0.5)
		Etat.AGONIE:
			_secoue = 0.6
			if _t > 1.7:
				_sort_noyau()
		Etat.NOYAU:
			but = _fuit(d, dist, dt)
	if etat != Etat.TIRE:
		_tirs = 0
	_montre_zone()
	rotation.y = _cap
	var accel := 60.0 if etat in [Etat.CHARGE, Etat.NOYAU] else 14.0
	velocity.x = move_toward(velocity.x, but.x, dt * accel)
	velocity.z = move_toward(velocity.z, but.z, dt * accel)
	velocity.y -= 24.0 * dt
	move_and_slide()
	position.x = clampf(position.x, -Monde.BORD_X, Monde.BORD_X)
	position.z = clampf(position.z, Monde.FOND_Z, Monde.DEBUT_Z)


## Jusqu'où montent ses attaques : planer ou sauter par-dessus les évite.
const HAUTEUR := 4.0


func _elan_charge() -> float:
	return 14.0 if pattes() == 2 else 10.0


func _virage() -> float:
	return 0.0 if pattes() != 1 else (0.95 if reste("patte_d") else -0.95)


## En rouge au sol, ce que son attaque va balayer : dès qu'il la prépare, puis tant qu'elle dure.
func _montre_zone() -> void:
	var prepare := etat == Etat.PREPARE
	var e := _prochaine if prepare else etat
	var part := clampf(_t / PREPARATION[e], 0.0, 1.0) if prepare else 1.0
	var z := monde.zones
	match e:
		Etat.ASPIRE:
			z.secteur("machine", position, _cap, acos(0.75), 17.0, Zones.DANGER, part, HAUTEUR)
		Etat.CHARGE:
			var v := _elan_charge()
			var reste_t := DUREE_CHARGE if prepare else maxf(0.0, DUREE_CHARGE - _t)
			z.couloir("machine", position, _cap, v * reste_t + 3.4, 3.4, Zones.DANGER, part, _virage() / v, INF, HAUTEUR)
		Etat.BALAIE:
			z.secteur("machine", position, 0.0, PI, 6.2, Zones.DANGER, part, HAUTEUR)
		Etat.PIETINE:
			z.secteur("machine", position + avant() * 3.0, 0.0, PI, 3.6, Zones.DANGER, part, 1.0)
		Etat.BOUSCULE:
			z.secteur("machine", position, _cap, acos(0.2), 3.8 + (1.2 if prepare else 0.0), Zones.DANGER, part, HAUTEUR)


func _repos(duree: float) -> void:
	_change(Etat.POURSUIT)
	# Sans trompe il boude moins longtemps : il charge plus souvent.
	_pause = duree * (1.0 if reste("trompe") else 0.65)


func _tourne(u: Vector3, dt: float, vit := -1.0) -> void:
	var v := rotation_max() if vit < 0.0 else vit
	var ecart := angle_difference(_cap, atan2(-u.x, -u.z))
	if absf(ecart) < 2.3:
		_sens = -1.0 if ecart < 0.0 else 1.0
	else:  # Pile derrière : il garde le même sens au lieu d'hésiter sur place.
		ecart = PI * _sens
	_cap += clampf(ecart, -v * dt, v * dt)


func _cogne(h: Heros, degats: float, elan: Vector3) -> void:
	if h.position.y > position.y + HAUTEUR:
		return
	if h.intouchable():  # Il a roulé dessous : l'attaque continue, elle peut encore le toucher ensuite.
		h.blesse(degats)
		return
	_touche = true
	if h.fige or h.sieste > 0.0:
		return
	h.blesse(degats)
	h.projette(elan)
	monde.destruction.texte(h.position + Vector3.UP * 2.5, ["AÏE !", "OUILLE !", "HÉ !"].pick_random(), Color(0.75, 0.9, 1), 0.9)
	Jeu.son("baffe", -2.0, 0.8)
	Jeu.vibre(50)


func _aspire(h: Heros, dist: float, u: Vector3, devant: float, dt: float) -> void:
	var b := bouche()
	monde.destruction.aspire(b, avant(), 15.0, dt)
	for o: Objet in monde.objets.duplicate():
		if o.fragile and o.global_position.distance_to(b) < 4.0:
			o.encaisse(5.0, -avant() * 6.0, monde)
	if h.sieste > 0.0 or h.fige or devant < 0.75 or dist > 17.0 or h.position.y > position.y + HAUTEUR:
		return
	h.aspiration = -u * 10.5 * (1.0 - dist / 24.0)
	if h.position.y < position.y + 2.5 and Vector2(h.position.x - b.x, h.position.z - b.z).length() < 1.5:
		# Avalé par devant, recraché par la cuve.
		h.lache_piece()
		h.position = position + Vector3.UP * 4.6 - avant() * 0.5
		_cogne(h, 14.0, -avant() * 9.0 + Vector3.UP * 13.0)
		dit("Pouah ! Goût slip.", 2.4)
		monde.destruction.texte(position + Vector3.UP * 5.0, "PTOUÏ !", Color(0.7, 1, 0.6), 1.5)
		_repos(1.8)


func _charge(h: Heros, dist: float) -> void:
	if not _touche and dist < 3.4:
		_cogne(h, 20.0, avant() * 14.0 + Vector3.UP * 8.0)
	for o: Objet in monde.objets.duplicate():
		if not o._parti and o.global_position.distance_to(position + avant() * 2.0) < 2.4:
			o.encaisse(9.0, avant() * 11.0, monde)
	var mur := position.x <= -Monde.BORD_X or position.x >= Monde.BORD_X or position.z >= Monde.DEBUT_Z
	for k in get_slide_collision_count():
		if absf(get_slide_collision(k).get_normal().y) < 0.5 and avant().dot(get_slide_collision(k).get_normal()) < -0.4:
			mur = true
	if mur and _t > 0.1:
		var c := position + avant() * 3.0 + Vector3.UP * 1.6
		monde.frappe_zone(c, 2.8, 7.0, avant() * 9.0, false)
		monde.destruction.texte(c + Vector3.UP * 2.0, "BOING !", Color(1, 0.85, 0.2), 1.5)
		monde.secousse(c, 0.8)
		Jeu.son("boum", 0.0)
		velocity = -avant() * 6.0
		dit("Mur non signalé !", 2.4)
		_sonne(2.8)
	elif _t > DUREE_CHARGE:
		if reste("queue"):
			_repos(1.1)
		else:  # Plus de queue, plus d'équilibre : il s'étale.
			monde.destruction.texte(position + Vector3.UP * 4.0, "PATATRAS !", Color(1, 0.85, 0.2), 1.3)
			monde.destruction.poussiere(position + Vector3.UP * 0.4, 2.8, Color(0.85, 0.78, 0.62))
			Jeu.son("boum", -3.0, 1.1)
			_sonne(2.4)


# --- Colis -----------------------------------------------------------------------

func _lance_colis(h: Heros) -> void:
	var de := partie("cuve").centre_global() + Vector3.UP * 1.4 if reste("cuve") else position + Vector3.UP * 3.0
	var duree := 1.35
	var vers := h.position + Vector3(h.velocity.x, 0, h.velocity.z) * 0.7 + Vector3(randf_range(-2, 2), 0, randf_range(-2, 2))
	vers.y = monde.sol.hauteur(vers.x, vers.z) + 0.1
	var n := Formes.new().boite(Vector3.ONE * 1.1, Vector3.ZERO, Color(0.72, 0.52, 0.34)) \
		.boite(Vector3(1.14, 1.14, 0.2), Vector3.ZERO, ORANGE).boite(Vector3(0.5, 0.36, 0.02), Vector3(0, 0.1, 0.57), CREME).noeud()
	monde.add_child(n)
	n.global_position = de
	_colis.append({"noeud": n, "de": de, "vers": vers, "t": 0.0, "duree": duree})
	Jeu.son("roquette", -8.0, 1.4)


func _colis_volent(dt: float) -> void:
	for k in range(_colis.size() - 1, -1, -1):
		var c := _colis[k]
		c.t += dt
		var p: float = c.t / c.duree
		c.noeud.position = (c.de as Vector3).lerp(c.vers, p) + Vector3.UP * 5.0 * sin(p * PI)
		c.noeud.rotation += Vector3(5, 3, 2) * dt
		monde.zones.disque("colis%d" % c.noeud.get_instance_id(), c.vers, RAYON_COLIS, Zones.DANGER, p)
		if p < 1.0:
			continue
		var ou: Vector3 = c.vers
		c.noeud.queue_free()
		_colis.remove_at(k)
		monde.frappe_zone(ou + Vector3.UP * 0.5, 1.8, 3.0, Vector3.UP * 5.0, false)
		monde.destruction.poussiere(ou, 1.7, Color(0.8, 0.65, 0.45))
		for i in 4:
			monde.destruction.debris(ou + Vector3.UP * 0.5, Color(0.72, 0.52, 0.34), Vector3.UP * 4.0)
		Jeu.son("boum", -7.0, 1.5)
		if not vaincue and monde.heros.position.distance_to(ou) < RAYON_COLIS:
			_cogne(monde.heros, 11.0, (monde.heros.position - ou).normalized() * 6.0 + Vector3.UP * 5.0)


func _exit_tree() -> void:
	_colis.clear()


# --- Fin -------------------------------------------------------------------------

func _agonise() -> void:
	_change(Etat.AGONIE)
	dit("Mode dégradé. Très, TRÈS dégradé.", 2.4)
	Jeu.son("alarme", 0.0, 0.7)


func _sort_noyau() -> void:
	_change(Etat.NOYAU)
	_abri = 0.7
	_caisse.visible = false
	_fumee.emitting = false
	_noyau.visible = true
	for k in 22:
		monde.destruction.debris(position + Vector3(randf_range(-1, 1), randf_range(1, 3), randf_range(-2, 2)), [GRIS, SOMBRE, CREME, ORANGE][k % 4], Vector3.UP * 6.0)
	monde.destruction.poussiere(position + Vector3.UP * 1.5, 3.5, Color(0.9, 0.88, 0.82))
	monde.destruction.texte(position + Vector3.UP * 3.5, "KRAKABOUM !", Color(1, 0.45, 0.2), 1.8)
	monde.secousse(position, 0.9)
	Jeu.son("boum", 2.0)
	var b := BoxShape3D.new()
	b.size = Vector3(1.5, 1.0, 1.5)
	_forme.shape = b
	_forme.position.y = 0.55
	dit("Pitié ! Je suis en stage !", 3.0)


## Le noyau détale en zigzag. Sa batterie faiblit : on finit toujours par le rattraper.
func _fuit(d: Vector3, dist: float, dt: float) -> Vector3:
	_fuite += dt
	var u := -d / maxf(dist, 0.01)
	var centre := CHEZ_LUI - position
	centre.y = 0
	if centre.length() > 24.0:
		u = (u * 0.5 + centre.normalized()).normalized()
	u = u.rotated(Vector3.UP, sin(_fuite * 3.2) * 0.9)
	_tourne(u, dt, 7.0)
	if _t > 3.2 and not _bulle.visible:
		dit(["Je voulais être grille-pain !", "Batterie faible !", "On peut en parler ?", "C'est la trompe qui a commencé !"].pick_random(), 2.4)
		_t = 0.0
	return avant() * lerpf(6.6, 1.5, clampf(_fuite / 20.0, 0.0, 1.0))


func _envole(impulsion: Vector3) -> void:
	vaincue = true
	active = false
	etat = Etat.VAINCU
	collision_layer = 0
	dit("Je démissioooonne !", 2.0)
	Jeu.son("envol", 0.0, 1.3)
	Jeu.vibre(120)
	monde.gagne_xp(150)
	var plat := Vector3(impulsion.x, 0, impulsion.z)
	var dir := (plat.normalized() if plat.length() > 0.5 else -monde.heros.avant()) * 34.0 + Vector3.UP * 40.0
	var tw := create_tween().set_parallel()
	tw.tween_property(self, "position", position + dir, 1.6)
	tw.tween_property(_noyau, "rotation", Vector3(22, 9, 14), 1.6)
	tw.chain().tween_callback(func() -> void:
		monde.destruction.texte(position, "✦", Color.WHITE, 5.0)
		Jeu.son("ting", 0.0, 1.5)
		visible = false
		vaincue_par_heros.emit())


# --- Animation -------------------------------------------------------------------

func _process(dt: float) -> void:
	if _brille:
		_brille.albedo_color.a = 0.28 + 0.28 * sin(Time.get_ticks_msec() * 0.014)
	var v := Vector2(velocity.x, velocity.z).length()
	_pas += dt * (2.0 + v * 1.1)
	_gyro.rotation.y += dt * (9.0 if active else 2.0)
	_etoiles.rotation.y += dt * 5.0
	_bulle.position.y = (2.6 if etat >= Etat.NOYAU else 5.4)
	if etat >= Etat.NOYAU:
		_noyau.position.y = absf(sin(_pas * 2.0)) * 0.1
		return
	_secoue = maxf(0.0, _secoue - dt)
	var n := pattes()
	var marche := clampf(v / 4.0, 0.0, 1.0)
	var s := sin(_pas)
	# Posture : penché du côté de la patte manquante, à plat ventre sans pattes.
	var bas: float = [1.35, 1.85, 2.0][n]
	var tangage: float = [-0.2, -0.03, 0.0][n]
	var roulis := 0.0
	if n == 1:
		roulis = 0.17 if not reste("patte_g") else -0.17
	var tete := 0.05 * sin(_pas * 0.7)
	var leve := 0.0
	match etat:
		Etat.SONNE:
			tete = -0.4 + 0.12 * sin(_t * 9.0)
			roulis += 0.06 * sin(_t * 7.0)
		Etat.PREPARE:
			var k := clampf(_t / PREPARATION[_prochaine], 0, 1)
			match _prochaine:
				Etat.PIETINE:
					tangage += 0.42 * k
					leve = 1.3 * k
				Etat.CHARGE:
					tangage -= 0.16 * k
					leve = 0.6 * absf(sin(_t * 12.0))  # Il gratte le sol.
				Etat.ASPIRE:
					tete = 0.35 * k
				Etat.TIRE:
					tangage += 0.12 * k
					bas -= 0.25 * k
				Etat.BALAIE:
					roulis += 0.2 * k
		Etat.ASPIRE:
			tete = 0.12 + 0.03 * sin(_t * 40.0)
		Etat.PIETINE:
			tangage -= 0.12
	var vit := minf(1.0, dt * 9.0)
	_caisse.position.y = lerpf(_caisse.position.y, bas + absf(s) * 0.1 * marche, vit)
	_caisse.position.x = randf_range(-1, 1) * _secoue * 0.25
	_caisse.rotation.x = lerpf(_caisse.rotation.x, tangage, vit * 1.6 if etat == Etat.PIETINE else vit)
	_caisse.rotation.z = lerpf(_caisse.rotation.z, roulis + s * 0.035 * marche, vit)
	_tete.rotation.x = lerpf(_tete.rotation.x, tete, vit)
	for r in _roues:
		r.rotation.x -= v * dt / 0.72
	for p in parties:
		if p.perdue:
			continue
		var tr := Vector3(randf_range(-1, 1), randf_range(-1, 1), randf_range(-1, 1)) * 0.05 if p.descellee else Vector3.ZERO
		p.noeud.position = p.pivot + tr
		match p.cle:
			"patte_g", "patte_d":
				var sens := 1.0 if p.cle == "patte_g" else -1.0
				p.noeud.rotation.x = sens * s * 0.5 * marche + leve
			"queue":
				p.noeud.rotation = Vector3(-0.15 + 0.08 * sin(_pas * 0.8), 0.4 * sin(_pas * 0.9), 0)
				if etat == Etat.PREPARE and _prochaine == Etat.BALAIE:
					p.noeud.rotation.y = 0.9 * sin(_t * 26.0)
				if p.descellee:
					p.noeud.rotation.x += 0.4
			"cuve":
				p.noeud.rotation.z = 0.2 if p.descellee else 0.0
				p.noeud.scale = Vector3.ONE * (1.0 + (0.08 * absf(sin(_t * 12.0)) if etat in [Etat.TIRE, Etat.ASPIRE] else 0.0))
	if reste("trompe"):
		var tendue := etat == Etat.ASPIRE or (etat == Etat.PREPARE and _prochaine == Etat.ASPIRE)
		for k in 4:
			var but := Vector3(-0.3 + 0.1 * sin(_pas * 0.8 + k), 0.12 * sin(_pas * 0.6 + k * 0.9), 0)
			if tendue:
				but = Vector3(-0.17 + 0.05 * sin(_t * 30.0 + k), 0, 0)
			if partie("trompe").descellee:
				but.x -= 0.12
			_segments[k].rotation = _segments[k].rotation.lerp(but, vit)
