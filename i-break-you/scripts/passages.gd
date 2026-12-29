class_name Passages
extends Node3D
## Des chemins fermés qu'on voit bien avant de pouvoir les prendre. Chacun est barré par une matière : il faut
## assez de Force pour les unes, un objet rapporté d'une mission ou d'une autre zone pour les autres.
## Derrière, une clairière entre les rochers et une récompense. Tant que c'est fermé, l'endroit n'est pas sur
## la carte (voir Monde.borne et Monde.jouable) : ni la grimpe, ni le vol, ni la planche ne le contournent.

enum Cle { AUCUNE, GRIFFE, COULEUR }
enum Matiere { BRIQUE, PNEUS, BETON, FADA, ACIER }

const CLES := {
	Cle.GRIFFE: {"id": "griffe", "nom": "la griffe du Tamanorme", "quoi": "GRIFFE", "ou": "Démonte le Tamanorme", "gagne": "Griffe du Tamanorme gardée : elle crève le caoutchouc."},
	Cle.COULEUR: {"id": "couleur", "nom": "la couleur de Morneville", "quoi": "COULEUR", "ou": "Fais tomber un étage de Morneville", "gagne": "Pot de couleur gardé : il ouvre le fadamantium, même hors de Morneville."},
}
## `bord` : milieu de l'entrée, au bord de la carte. `cap` : vers où l'on entre (PI/2 = l'ouest, PI = le sud).
const LIEUX := [
	{"nom": "Le jardin de pépé", "ou": "juste derrière le départ", "bord": Vector2(0, 14), "cap": PI, "mat": Matiere.BRIQUE, "mur": "Mur de brique",
		"force": 60, "cle": Cle.AUCUNE, "xp": 120, "don": "Haltères de pépé : 2 points de muscle", "muscle": 2, "savoir": 0, "pieces": 25, "teinte": Color(0.55, 1.0, 0.45)},
	{"nom": "La réserve de jouets", "ou": "à gauche du village", "bord": Vector2(-58, -104), "cap": PI / 2, "mat": Matiere.PNEUS, "mur": "Mur de pneus",
		"force": 0, "cle": Cle.GRIFFE, "xp": 200, "don": "Livre à colorier : 2 points de compétence", "muscle": 0, "savoir": 2, "pieces": 30, "teinte": Color(1.0, 0.55, 0.8)},
	{"nom": "La source aux canards", "ou": "à gauche de la ville", "bord": Vector2(-58, -178), "cap": PI / 2, "mat": Matiere.BETON, "mur": "Mur de béton",
		"force": 200, "cle": Cle.AUCUNE, "xp": 350, "don": "Bain tonique : 3 points de muscle", "muscle": 3, "savoir": 0, "pieces": 50, "teinte": Color(0.4, 0.9, 1.0)},
	{"nom": "Le dernier arc-en-ciel", "ou": "à gauche, au fond de la ville", "bord": Vector2(-58, -224), "cap": PI / 2, "mat": Matiere.FADA, "mur": "Fadamantium",
		"force": 0, "cle": Cle.COULEUR, "xp": 500, "don": "Bocal d'arc-en-ciel : 4 points de muscle", "muscle": 4, "savoir": 0, "pieces": 80, "teinte": Color(1.0, 0.85, 0.3)},
	{"nom": "Le hangar secret", "ou": "à gauche du siège de NORMA", "bord": Vector2(-58, -284), "cap": PI / 2, "mat": Matiere.ACIER, "mur": "Porte en acier",
		"force": 500, "cle": Cle.AUCUNE, "xp": 500, "don": "Plans de NORMA : 5 points de compétence", "muscle": 0, "savoir": 5, "pieces": 80, "teinte": Color(1.0, 0.45, 0.3)},
]
# Dans le repère d'un passage : x en largeur, et -z vers le fond.
const GORGE := 4.2  ## Demi-largeur du couloir d'entrée.
const GORGE_FIN := 8.5
const LARGE := 8.6  ## Demi-largeur de la clairière.
const FOND := 29.0
const MUR_Z := -1.8
const MUR_HAUT := 6.0
const TRESOR := Vector3(0, 0, -22.5)
const PRES := 17.0
const PIERRE := Color(0.93, 0.82, 0.96)

var monde: Monde
var lieux: Array[Dictionary] = []  ## Un par passage : ouvert, pris, annonce, pret, et ses nœuds.
var _repos := 0.0  ## Un mur ne répond pas à chaque vague d'un même coup.
var _dit := 0.0
var _regarde := 0.0
var _t := 0.0
var _premier := true
var _rng := RandomNumberGenerator.new()


# --- Où l'on peut aller ----------------------------------------------------------

static func _repere(k: int) -> Transform3D:
	var b: Vector2 = LIEUX[k].bord
	return Transform3D(Basis(Vector3.UP, LIEUX[k].cap), Vector3(b.x, 0, b.y))


## Un rectangle du repère du passage, posé sur la carte.
static func _rect(k: int, demi: float, de: float, a: float) -> Rect2:
	var t := _repere(k)
	var p := t * Vector3(-demi, 0, -de)
	var q := t * Vector3(demi, 0, -a)
	return Rect2(Vector2(p.x, p.z), Vector2.ZERO).expand(Vector2(q.x, q.z))


static func gorge(k: int) -> Rect2:
	return _rect(k, GORGE, 0.0, GORGE_FIN)


static func clairiere(k: int) -> Rect2:
	return _rect(k, LARGE, GORGE_FIN - 0.5, FOND)


static func _loin(r: Rect2, x: float, z: float) -> float:
	return Vector2(x, z).distance_to(Vector2(x, z).clamp(r.position, r.end))


## Les crêtes s'effacent autour des clairières : 0 dedans, 1 au loin.
static func creux(x: float, z: float) -> float:
	var f := 1.0
	for k in LIEUX.size():
		f = minf(f, smoothstep(13.0, 30.0, minf(_loin(gorge(k), x, z), _loin(clairiere(k), x, z))))
	return f


## Rien ne doit pousser devant une entrée : elle se voit de la rue.
static func devant(x: float, z: float) -> bool:
	for k in LIEUX.size():
		var l := _repere(k).affine_inverse() * Vector3(x, 0, z)
		if absf(l.x) < 7.5 and l.z < 26.0:
			return true
	return false


## Les morceaux de carte que les passages ouverts ajoutent.
func zones() -> Array[Rect2]:
	var r: Array[Rect2] = []
	for k in lieux.size():
		if lieux[k].ouvert:
			r.append(gorge(k))
			r.append(clairiere(k))
	return r


## Dans un passage ouvert ou à son entrée : la position permise. Sinon Vector3.INF, et Monde.borne décide.
func borne(avant: Vector3, p: Vector3) -> Vector3:
	var carte := Rect2(-Monde.BORD_X, Monde.FOND_Z, 2.0 * Monde.BORD_X, Monde.DEBUT_Z - Monde.FOND_Z)
	var q := Vector2(p.x, p.z)
	if carte.has_point(q):
		return Vector3.INF
	for k in lieux.size():
		if not lieux[k].ouvert:
			continue
		var g := gorge(k)
		var c := clairiere(k)
		var a := Vector2(avant.x, avant.z)
		if not (g.has_point(q) or g.grow(0.3).has_point(a) or c.grow(0.3).has_point(a)):
			continue
		var mieux := q.clamp(g.position, g.end)
		for r: Rect2 in [c, carte]:
			var essai := q.clamp(r.position, r.end)
			if essai.distance_squared_to(q) < mieux.distance_squared_to(q):
				mieux = essai
		return Vector3(mieux.x, p.y, mieux.y)
	return Vector3.INF


# --- Les règles ------------------------------------------------------------------

## Ce qu'il faut est-il là ? La Force du héros, ou l'objet qui vient à bout de la matière.
func peut(k: int) -> bool:
	var l: Dictionary = LIEUX[k]
	if l.force > 0:
		return monde.heros.force(monde.niveau) >= int(l.force)
	if l.cle == Cle.COULEUR and (monde.couleur or monde.heros._arme_actuelle == Puissance.Arme.ROULEAU):
		return true
	return Jeu.cles.has(CLES[l.cle].id)


## Un objet qui ouvre un passage. Il reste acquis d'une partie à l'autre.
static func gagne(cle: Cle, m: Monde) -> void:
	if Jeu.cles.has(CLES[cle].id):
		return
	Jeu.cles[CLES[cle].id] = true
	Jeu.enregistre()
	m.message.emit(CLES[cle].gagne)
	Jeu.son("pret", 0.0, 0.8)


func manque(k: int) -> String:
	var l: Dictionary = LIEUX[k]
	if l.force > 0:
		return "il faut %d de Force, tu en as %d." % [l.force, monde.heros.force(monde.niveau)]
	return "il faut %s." % CLES[l.cle].nom


func ouverts() -> int:
	return lieux.filter(func(l: Dictionary) -> bool: return l.ouvert).size()


## Un coup du héros, quel qu'il soit. Renvoie 1 si un mur l'a pris.
func frappe(centre: Vector3, rayon: float) -> int:
	for k in lieux.size():
		var l := lieux[k]
		if l.ouvert:
			continue
		var c: Vector3 = l.noeud.to_local(centre)
		if c.distance_to(c.clamp(Vector3(-GORGE - 0.6, 0, MUR_Z - 0.9), Vector3(GORGE + 0.6, MUR_HAUT, MUR_Z + 0.9))) > rayon:
			continue
		if peut(k):
			ouvre(k)
			return 1
		if _repos > 0.0:
			return 0
		_repos = 0.5
		_refuse(k)
		return 1
	return 0


func _refuse(k: int) -> void:
	var l := lieux[k]
	var h := monde.heros
	var ici: Vector3 = l.noeud.to_global(Vector3(0, 3.4, 0.4))
	var mur: Node3D = l.mur
	if l.anime:
		l.anime.kill()
	l.anime = mur.create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	var mot := "BONK."
	match int(LIEUX[k].mat):
		Matiere.PNEUS:
			mot = ["BOIIING !", "BOÏNG !", "RETOUR À L'ENVOYEUR !"].pick_random()
			l.anime.tween_property(mur, "scale", Vector3.ONE, 1.0).from(Vector3(1.05, 0.94, 0.45))
			Jeu.son("saut", 2.0, 0.55)
			var d: Vector3 = l.noeud.basis.z
			if h._au_sol and h.position.distance_to(ici) < 9.0 and not h.planche.active:
				h.projette(d * 11.0 + Vector3.UP * 7.0)
		Matiere.FADA:
			mot = ["TING.", "NON.", "BOF."].pick_random()
			Jeu.son("ting", 2.0, 0.6)
			l.anime.tween_property(mur, "scale", Vector3.ONE, 0.3).from(Vector3(1.0, 1.0, 0.98))
		_:
			mot = ["BONK.", "AÏE LA MAIN.", "PAS MÊME UNE FISSURE."].pick_random()
			Jeu.son("ting" if LIEUX[k].mat == Matiere.ACIER else "baffe", 0.0, 0.7)
			monde.destruction.poussiere(ici - Vector3.UP * 1.5, 1.2, Color(0.88, 0.82, 0.76))
			l.anime.tween_property(mur, "position", Vector3(0, 0, MUR_Z), 0.7).from(Vector3(0.12, 0, MUR_Z - 0.16))
	monde.destruction.texte(ici, mot, Color(0.85, 0.88, 0.95), 1.2)
	var saute := create_tween().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	saute.tween_property(l.panneau, "scale", Vector3.ONE, 0.45).from(Vector3.ONE * 1.25)
	Jeu.vibre(30)
	if _dit <= 0.0:
		_dit = 6.0
		monde.message.emit("%s : %s" % [LIEUX[k].mur, manque(k)])


func ouvre(k: int) -> void:
	var l := lieux[k]
	l.ouvert = true
	var fiche: Dictionary = LIEUX[k]
	var dehors: Vector3 = -l.noeud.basis.z
	var arc: bool = fiche.mat == Matiere.FADA
	for x in 6:
		for y in 4:
			var p: Vector3 = l.noeud.to_global(Vector3((x - 2.5) * 1.5, 0.7 + y * 1.45, MUR_Z))
			var coul := Color.from_hsv(randf(), 0.75, 1.0) if arc else _teinte_mur(fiche.mat)
			monde.destruction.debris(p, coul, dehors * randf_range(5.0, 13.0) + Vector3(randf_range(-3, 3), randf_range(2, 7), randf_range(-3, 3)))
	for x: float in [-3.0, 0.0, 3.0]:
		monde.destruction.poussiere(l.noeud.to_global(Vector3(x, 2.0, MUR_Z)), 2.6, Color.from_hsv(randf(), 0.8, 1.0) if arc else Color(0.9, 0.85, 0.78))
	l.corps.queue_free()
	if l.anime:
		l.anime.kill()
	l.mur.queue_free()
	l.mur = null
	# Le panneau, lui, tombe en tournant.
	var tw := create_tween().set_parallel()
	tw.tween_property(l.panneau, "position", l.panneau.position + Vector3(1.5, 5.0, -7.0), 0.8).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_property(l.panneau, "rotation", Vector3(-5.0, 1.0, 2.0), 0.8)
	tw.tween_property(l.panneau, "scale", Vector3.ONE * 0.01, 0.8).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_QUAD)
	tw.chain().tween_callback(l.panneau.queue_free)
	var ici: Vector3 = l.noeud.to_global(Vector3(0, 4.0, 0))
	monde.destruction.texte(ici, {Matiere.PNEUS: "PSCHHHHHIT !", Matiere.FADA: "DE LA COULEUUUR !"}.get(fiche.mat, "PASSAGE !"), Color(1, 0.85, 0.3), 2.2)
	monde.secousse(ici, 0.8)
	monde.arret_sur_image(0.08)
	Jeu.son("casse", 2.0, 0.6)
	Jeu.son("niveau", -3.0, 1.15)
	Jeu.vibre(160)
	monde.gagne_xp(fiche.xp)
	monde.sauvegarde.demande()
	if l.has("chat"):
		_libere_chat(l)
	monde.defi_annonce.emit(String(fiche.nom).to_upper(), "Passage ouvert : %d sur %d" % [ouverts(), lieux.size()])


## Il attendait derrière les pneus : il sort en trois bonds.
func _libere_chat(l: Dictionary) -> void:
	var c: Chaton = l.chat
	var tw := c.create_tween()
	for k in 3:
		var de: Vector3 = c.position + Vector3(0, 0, 1.6 * k)
		tw.tween_method(func(u: float) -> void: c.position = de + Vector3(0, sin(u * PI) * 0.9, 1.6 * u), 0.0, 1.0, 0.32)
	tw.tween_callback(func() -> void:
		c.pose = Chaton.Pose.JOIE
		monde.chat_sauve())


func _prend(k: int) -> void:
	var l := lieux[k]
	var fiche: Dictionary = LIEUX[k]
	l.pris = true
	monde.sauvegarde.demande()
	var h := monde.heros
	h.carrure.points += int(fiche.muscle)
	h.competences.points += int(fiche.savoir)
	h.vie = Heros.VIE_MAX
	monde.butin.lache(Butin.Q.PIECE, l.noeud.to_global(TRESOR), fiche.pieces)
	monde.message.emit(fiche.don)
	monde.destruction.texte(l.noeud.to_global(TRESOR + Vector3.UP * 4.0), "MIAM !" if fiche.muscle else "OH !", fiche.teinte, 2.0)
	Jeu.son("pret", 2.0, 0.8)
	Jeu.vibre(80)
	var n: Node3D = l.tresor
	var tw := n.create_tween().set_parallel()
	tw.tween_property(n, "position:y", n.position.y + 2.5, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_property(n, "scale", Vector3.ONE * 0.01, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_property(l.phare, "scale", Vector3(0.01, 1.0, 0.01), 0.6).set_trans(Tween.TRANS_QUAD)
	tw.chain().tween_callback(n.queue_free)
	tw.tween_callback(l.phare.queue_free)


func _physics_process(dt: float) -> void:
	_t += dt
	_repos -= dt
	_dit -= dt
	var h := monde.heros
	for l in lieux:
		if l.pris:
			continue
		l.tresor.rotation.y = _t * 1.1
		l.tresor.position.y = 2.1 + 0.2 * sin(_t * 2.0)
	if not monde.en_jeu or h.fige:
		return
	for k in lieux.size():
		if lieux[k].ouvert and not lieux[k].pris and h.position.distance_to(lieux[k].noeud.to_global(TRESOR)) < 3.4:
			_prend(k)
	_regarde -= dt
	if _regarde > 0.0:
		return
	_regarde = 0.4
	for k in lieux.size():
		if not lieux[k].ouvert:
			_surveille(k)
	_premier = false


## Le panneau suit la Force du héros, et on le prévient quand un mur qu'il a déjà vu devient cassable.
func _surveille(k: int) -> void:
	var l := lieux[k]
	var bon := peut(k)
	var pres: bool = monde.heros.position.distance_to(l.noeud.position) < PRES
	if bon and not l.pret and not _premier and (l.annonce or LIEUX[k].force > 0):
		monde.message.emit("Tu peux ouvrir un passage : %s, %s." % [_petit_nom(k), LIEUX[k].ou])
	if bon != l.pret or _premier or (LIEUX[k].force > 0 and pres):
		l.pret = bon
		_ecrit(k)
	if pres and not l.annonce and monde.temps > 4.0:
		l.annonce = true
		monde.message.emit("%s : %s" % [LIEUX[k].mur, "tu peux le casser !" if bon else manque(k)])
	if pres and l.has("chat") and randf() < 0.07:
		Jeu.son("miaou", -4.0, 1.3)


static func _petit_nom(k: int) -> String:
	var n: String = LIEUX[k].nom
	return n[0].to_lower() + n.substr(1)


func _ecrit(k: int) -> void:
	var l := lieux[k]
	var fiche: Dictionary = LIEUX[k]
	var c := Color(0.35, 0.85, 0.4) if l.pret else Color(0.96, 0.32, 0.28)
	(l.teinte as StandardMaterial3D).albedo_color = c
	l.anse.position.y = 0.62 if l.pret else 0.4
	l.anse.rotation.y = 0.7 if l.pret else 0.0
	l.titre.text = "FORCE %d" % fiche.force if fiche.force > 0 else String(CLES[fiche.cle].quoi)
	if l.pret:
		l.sous.text = "Vas-y, tape !"
	elif fiche.force > 0:
		l.sous.text = "Tu as %d" % monde.heros.force(monde.niveau)
	else:
		l.sous.text = CLES[fiche.cle].ou


# --- Le décor --------------------------------------------------------------------

func _ready() -> void:
	_rng.seed = 77
	for k in LIEUX.size():
		var n := Node3D.new()
		n.transform = _repere(k)
		add_child(n)
		var l := {"noeud": n, "ouvert": false, "pris": false, "annonce": false, "pret": false, "anime": null}
		lieux.append(l)
		_rochers(n)
		_plancher(n, k)
		_pose_mur(l, k)
		_pose_panneau(l)
		_decore(l, k)
		_pose_tresor(l, k)
		for g: Node in n.find_children("*", "GeometryInstance3D", true, false):  # De loin, il ne reste que la lumière.
			if g != l.phare:
				(g as GeometryInstance3D).visibility_range_end = 190.0


func _boite(corps: StaticBody3D, taille: Vector3, pos: Vector3) -> void:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	c.shape = b
	c.position = pos
	corps.add_child(c)


## Un grand U de rochers, avec un couloir à l'entrée. La physique, elle, monte bien plus haut : rien à escalader.
func _rochers(n: Node3D) -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	n.add_child(corps)
	for s: float in [-1.0, 1.0]:
		_boite(corps, Vector3(9.0, 30.0, GORGE_FIN - 0.9), Vector3(s * (GORGE + 5.2), 15.0, -(GORGE_FIN + 0.9) * 0.5))
		_boite(corps, Vector3(4.0, 30.0, FOND + 4.0 - GORGE_FIN), Vector3(s * (LARGE + 2.8), 15.0, -(FOND + 4.0 + GORGE_FIN) * 0.5))
	_boite(corps, Vector3(2.0 * LARGE + 8.0, 30.0, 4.0), Vector3(0, 15.0, -FOND - 2.8))
	var f := Formes.new()
	var pierre := func(x: float, z: float, r: float, h: float) -> void:
		var c := PIERRE.lerp(Color(0.95, 0.74, 0.74), 0.4 * _rng.randf()).darkened(0.12 * _rng.randf())
		var rot := Vector3(_rng.randf_range(-0.06, 0.06), _rng.randf() * TAU, _rng.randf_range(-0.06, 0.06))
		f.cylindre(r, r * 0.74, h, Vector3(x, h * 0.5 - 0.4, z), c, rot, 7)
		f.cylindre(r * 0.76, r * 0.5, 0.8, Vector3(x, h - 0.1, z), Montagne.HERBE.lightened(0.12 * _rng.randf()), rot, 7)
	for s: float in [-1.0, 1.0]:
		pierre.call(s * (GORGE + 3.0), -3.2, 2.6, 8.6)
		pierre.call(s * (GORGE + 2.4), -7.0, 2.3, 7.4)
		pierre.call(s * (GORGE + 7.4), -4.2, 3.0, 6.6)
		pierre.call(s * (GORGE + 11.4), -5.0, 2.6, 4.2)
		var z := -10.0
		while z > -FOND - 2.0:
			var r := _rng.randf_range(2.3, 3.1)
			pierre.call(s * (LARGE + 0.7 + r), z, r, _rng.randf_range(6.5, 10.5))
			pierre.call(s * (LARGE + 4.8 + r), z - 1.8, r * 1.1, _rng.randf_range(4.0, 7.0))
			z -= r * 1.45
	var x := -LARGE - 1.0
	while x < LARGE + 2.5:
		var r := _rng.randf_range(2.4, 3.3)
		pierre.call(x, -FOND - 0.7 - r, r, _rng.randf_range(8.5, 12.5))
		x += r * 1.4
	n.add_child(f.noeud())


func _plancher(n: Node3D, k: int) -> void:
	var c: Color = [Color(0.5, 0.82, 0.36, 1), Color(0.98, 0.78, 0.6, 0), Color(0.6, 0.86, 0.55, 1), Color(0.55, 0.85, 0.42, 1), Color(0.5, 0.52, 0.62, 0)][k]
	var chemin: Color = [Color(0.95, 0.79, 0.52, 0), Color(0.95, 0.79, 0.52, 0), Color(0.53, 0.55, 0.65, 0), Color(0.53, 0.55, 0.65, 0), Color(0.53, 0.55, 0.65, 0)][k]
	var f := Formes.new()
	var plaque := func(x0: float, x1: float, z0: float, z1: float, y: float, coul: Color) -> void:
		f.triangle(Vector3(x0, y, z0), Vector3(x1, y, z1), Vector3(x1, y, z0), coul)
		f.triangle(Vector3(x0, y, z0), Vector3(x0, y, z1), Vector3(x1, y, z1), coul)
	plaque.call(-LARGE - 3.0, LARGE + 3.0, -FOND - 3.0, -GORGE_FIN + 1.0, 0.05, c)
	plaque.call(-GORGE - 2.0, GORGE + 2.0, -GORGE_FIN + 1.0, -7.2, 0.05, c)
	plaque.call(-2.4, 2.4, TRESOR.z + 2.0, 0.0, 0.1, chemin)
	var m := f.noeud(false)
	m.material_override = Formes.materiau_sol()
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.add_child(m)


static func _teinte_mur(mat: int) -> Color:
	return [Color(0.93, 0.47, 0.36), Color(0.3, 0.28, 0.36), Color(0.76, 0.78, 0.86), Color(0.5, 0.55, 0.64), Color(0.46, 0.52, 0.82)][mat]


## Chaque matière se reconnaît de loin, et toutes laissent voir ce qu'il y a derrière.
func _pose_mur(l: Dictionary, k: int) -> void:
	var mat: int = LIEUX[k].mat
	var f := Formes.new()
	var c := _teinte_mur(mat)
	if mat == Matiere.PNEUS:
		var t := TorusMesh.new()
		t.inner_radius = 0.52
		t.outer_radius = 1.03
		t.rings = 14
		t.ring_segments = 7
		f.lisse()
		for y in 3:
			for x in 5:
				var p := Vector3((x - 2) * 2.02, 1.02 + y * 1.98, 0.15 * ((x + y) % 2))
				var rot := Basis(Vector3.RIGHT, PI / 2)
				f.ajoute(t, Transform3D(rot, p), c.lightened(0.06 * ((x * 2 + y) % 3)), 0.0)
				f.cylindre(0.56, 0.56, 0.16, p, [Color(1.0, 0.5, 0.72), Color(1.0, 0.82, 0.3), Color(0.45, 0.85, 0.95)][(x + y) % 3], Vector3(PI / 2, 0, 0), 9) if (x + y) % 2 and y != 1 else null
	else:
		for y in 4:
			for x in 7:
				var decale := 0.7 if y % 2 and mat == Matiere.BRIQUE else 0.0
				var u := (x - 3) * 1.42 + decale - (0.35 if mat == Matiere.BRIQUE else 0.0)
				if absf(u) < 1.75 and y in [1, 2]:  # La fenêtre à barreaux.
					continue
				var teinte := c.lightened(_rng.randf() * 0.12).darkened(_rng.randf() * 0.08)
				if mat == Matiere.FADA and y % 2 == 1:
					teinte = Color(0.86, 0.9, 0.96)
				f.boite(Vector3(1.38, 1.46, 1.5 + 0.1 * _rng.randf()), Vector3(u, 0.74 + y * 1.5, 0), teinte)
		for s: float in [-1.0, 1.0]:  # Ce que le décalage des rangs laisse ouvert sur les bords.
			f.boite(Vector3(0.7, MUR_HAUT + 0.1, 1.7), Vector3(s * 4.75, MUR_HAUT * 0.5, 0), c.darkened(0.14))
			f.boite(Vector3(0.34, 3.0, 1.4), Vector3(s * 2.0, 3.0, 0), c.darkened(0.2))
		for x in 5:
			f.cylindre(0.1, 0.1, 3.1, Vector3((x - 2) * 0.72, 3.0, 0), Color(0.36, 0.36, 0.46), Vector3.ZERO, 6)
		if mat == Matiere.ACIER:
			for x in 9:
				f.boite(Vector3(0.6, 0.5, 0.1), Vector3((x - 4) * 1.02, 0.45, 0.82), Color(1.0, 0.8, 0.16) if x % 2 else Color(0.18, 0.16, 0.26), Vector3(0, 0, 0.4))
			for y in 4:
				for s: float in [-1.0, 1.0]:
					f.boule(Vector3.ONE * 0.16, Vector3(s * 3.4, 1.0 + y * 1.5, 0.82), Color(0.72, 0.78, 0.95), 6, 4)
		elif mat == Matiere.BETON:
			for x: float in [-4.2, -2.9, 0.4, 3.5]:
				f.cylindre(0.06, 0.06, 1.0, Vector3(x, MUR_HAUT + 0.4, 0.2), Color(0.75, 0.42, 0.3), Vector3(0.2, 0, x * 0.08), 5)
	var mur := f.noeud()
	mur.position.z = MUR_Z
	l.noeud.add_child(mur)
	l.mur = mur
	var corps := StaticBody3D.new()
	corps.collision_layer = 2
	corps.collision_mask = 0
	_boite(corps, Vector3(2.0 * GORGE + 2.0, 30.0, 1.8), Vector3(0, 15.0, MUR_Z))
	l.noeud.add_child(corps)
	l.corps = corps


## Au-dessus du mur : un cadenas, ce qu'il faut, et où on en est.
func _pose_panneau(l: Dictionary) -> void:
	var p := Node3D.new()
	p.position = Vector3(0, 6.75, -0.7)
	l.noeud.add_child(p)
	l.panneau = p
	var encre := Color(0.17, 0.14, 0.26)
	p.add_child(Formes.new().boite(Vector3(8.0, 2.5, 0.24), Vector3.ZERO, encre) \
		.cylindre(0.11, 0.11, 1.9, Vector3(-3.3, -1.9, -0.1), encre, Vector3.ZERO, 6) \
		.cylindre(0.11, 0.11, 1.9, Vector3(3.3, -1.9, -0.1), encre, Vector3.ZERO, 6).noeud())
	var fond := MeshInstance3D.new()  # Toujours en pleine lumière : il doit se lire à l'ombre du mur.
	fond.mesh = Formes.new().boite(Vector3(7.6, 2.1, 0.3), Vector3.ZERO, Color.WHITE).maillage(false)
	var papier := StandardMaterial3D.new()
	papier.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	papier.albedo_color = Color(1.0, 0.95, 0.82)
	fond.material_override = papier
	p.add_child(fond)
	var teinte := StandardMaterial3D.new()
	teinte.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	l.teinte = teinte
	var cadenas := Node3D.new()
	cadenas.position = Vector3(-2.75, -0.25, 0.3)
	p.add_child(cadenas)
	var tour := MeshInstance3D.new()
	tour.mesh = Formes.new().boite(Vector3(1.24, 1.04, 0.3), Vector3.ZERO, encre).maillage(false)
	cadenas.add_child(tour)
	var boite := MeshInstance3D.new()
	boite.mesh = Formes.new().boite(Vector3(1.06, 0.86, 0.36), Vector3.ZERO, Color.WHITE).maillage(false)
	boite.material_override = teinte
	cadenas.add_child(boite)
	cadenas.add_child(Formes.new().cylindre(0.14, 0.14, 0.1, Vector3(0, 0.08, 0.18), encre, Vector3(PI / 2, 0, 0), 9).boite(Vector3(0.12, 0.32, 0.1), Vector3(0, -0.12, 0.18), encre).noeud(false))
	var anneau := TorusMesh.new()
	anneau.inner_radius = 0.24
	anneau.outer_radius = 0.42
	anneau.rings = 14
	anneau.ring_segments = 6
	l.anse = Formes.new().ajoute(anneau, Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3.ZERO), encre, 0.0).noeud(false)
	cadenas.add_child(l.anse)
	cadenas.move_child(l.anse, 0)
	l.titre = _etiquette(p, 100, Vector3(0.85, 0.36, 0.2), encre)
	l.sous = _etiquette(p, 50, Vector3(0.85, -0.52, 0.2), Color(0.42, 0.32, 0.42))
	(l.sous as Label3D).autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	(l.sous as Label3D).width = 600


func _etiquette(p: Node3D, taille: int, pos: Vector3, coul: Color) -> Label3D:
	var t := Label3D.new()
	t.font = load("res://polices/LilitaOne.ttf")
	t.font_size = taille
	t.outline_size = 0
	t.line_spacing = -8.0
	t.modulate = coul
	t.pixel_size = 0.0096
	t.position = pos
	p.add_child(t)
	return t


func _pose_tresor(l: Dictionary, k: int) -> void:
	var c: Color = LIEUX[k].teinte
	var socle := Formes.new().lisse().cylindre(1.5, 1.3, 0.5, Vector3(0, 0.25, 0), Color(0.93, 0.9, 1.0), Vector3.ZERO, 10) \
		.cylindre(1.15, 1.05, 0.35, Vector3(0, 0.65, 0), c.lightened(0.25), Vector3.ZERO, 10).noeud()
	socle.position = TRESOR
	l.noeud.add_child(socle)
	var f := Formes.new().lisse()
	match k:
		0:  # Les haltères.
			f.cylindre(0.1, 0.1, 2.0, Vector3.ZERO, Color(0.75, 0.78, 0.88), Vector3(0, 0, PI / 2), 8)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.62, 0.62, 0.28, Vector3(s * 0.75, 0, 0), Color(0.3, 0.28, 0.42), Vector3(0, 0, PI / 2), 12)
				f.cylindre(0.44, 0.44, 0.24, Vector3(s * 1.0, 0, 0), Color(0.95, 0.35, 0.32), Vector3(0, 0, PI / 2), 12)
		1, 4:  # Le livre, ou les plans.
			var couv := Color(1.0, 0.45, 0.7) if k == 1 else Color(0.25, 0.45, 0.9)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.95, 0.1, 1.25), Vector3(s * 0.46, 0.05, 0), couv, Vector3(0.5, 0, s * 0.3))
				f.boite(Vector3(0.85, 0.14, 1.12), Vector3(s * 0.45, 0.15, 0), Color(1, 0.98, 0.9), Vector3(0.5, 0, s * 0.3))
		2:  # Le canard.
			f.boule(Vector3(0.75, 0.55, 0.9), Vector3.ZERO, Color(1.0, 0.85, 0.2), 10, 6)
			f.boule(Vector3(0.48, 0.46, 0.48), Vector3(0, 0.72, 0.45), Color(1.0, 0.85, 0.2), 10, 6)
			f.boule(Vector3(0.26, 0.1, 0.26), Vector3(0, 0.66, 0.95), Color(1.0, 0.5, 0.15), 8, 4)
			for s: float in [-1.0, 1.0]:
				f.boule(Vector3.ONE * 0.09, Vector3(s * 0.2, 0.86, 0.82), Color(0.12, 0.1, 0.2), 6, 4)
		3:  # Le bocal d'arc-en-ciel.
			for y in 6:
				f.cylindre(0.62, 0.62, 0.22, Vector3(0, -0.55 + 0.21 * y, 0), Color.from_hsv(y / 6.5, 0.72, 1.0), Vector3.ZERO, 12)
			f.cylindre(0.5, 0.5, 0.24, Vector3(0, 0.76, 0), Color(0.75, 0.55, 0.35), Vector3.ZERO, 10)
	var n := f.noeud()
	n.position = TRESOR + Vector3.UP * 2.1
	l.noeud.add_child(n)
	l.tresor = n
	# Une colonne de lumière qui dépasse du mur : on sait qu'il y a quelque chose.
	var phare := MeshInstance3D.new()
	var t := CylinderMesh.new()
	t.top_radius = 1.5
	t.bottom_radius = 1.0
	t.height = 34.0
	t.radial_segments = 12
	t.cap_top = false
	t.cap_bottom = false
	phare.mesh = t
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.albedo_color = Color(c, 0.3)
	phare.material_override = mat
	phare.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	phare.position = TRESOR + Vector3.UP * 17.5
	l.noeud.add_child(phare)
	l.phare = phare


## Ce qui donne envie d'entrer : un endroit différent à chaque fois.
func _decore(l: Dictionary, k: int) -> void:
	var n: Node3D = l.noeud
	var f := Formes.new()
	match k:
		0:  # Le potager, les nains en slip et le parasol.
			for s: float in [-1.0, 1.0]:
				for r in 2:
					f.boite(Vector3(1.4, 0.24, 7.0), Vector3(s * (4.0 + r * 2.3), 0.12, -16.0), Color(0.6, 0.38, 0.28))
					for j in 6:
						var p := Vector3(s * (4.0 + r * 2.3), 0.45, -13.2 - j * 1.15)
						f.boule(Vector3(0.36, 0.32, 0.36), p, [Color(0.42, 0.8, 0.34), Color(0.98, 0.5, 0.2)][r], 6, 4)
			for p: Vector3 in [Vector3(-3.2, 0, -10.6), Vector3(3.2, 0, -10.6), Vector3(-3.8, 0, -24.0), Vector3(3.8, 0, -24.0)]:
				f.cylindre(0.42, 0.34, 0.8, p + Vector3(0, 0.5, 0), Color(1.0, 0.8, 0.66), Vector3.ZERO, 8)
				f.cylindre(0.45, 0.45, 0.26, p + Vector3(0, 0.3, 0), Color(0.95, 0.96, 1.0), Vector3.ZERO, 8)
				f.boule(Vector3(0.36, 0.34, 0.36), p + Vector3(0, 1.1, 0), Color(1.0, 0.8, 0.66), 8, 5)
				f.boule(Vector3(0.32, 0.3, 0.2), p + Vector3(0, 0.98, 0.22), Color.WHITE, 7, 4)
				f.cylindre(0.42, 0.02, 0.9, p + Vector3(0, 1.7, 0), Color(0.95, 0.27, 0.27), Vector3.ZERO, 8)
			f.cylindre(0.08, 0.08, 4.0, Vector3(6.2, 2.0, -25.2), Color(0.6, 0.4, 0.25), Vector3.ZERO, 6)
			f.cylindre(2.3, 0.1, 1.0, Vector3(6.2, 4.1, -25.2), Color(1.0, 0.75, 0.2), Vector3.ZERO, 9)
			f.boite(Vector3(2.2, 0.16, 0.9), Vector3(6.0, 0.7, -25.0), Color(0.75, 0.5, 0.3), Vector3(0, -0.5, 0))
			for s: float in [-0.8, 0.8]:
				f.boite(Vector3(0.14, 0.7, 0.7), Vector3(6.0 + s * 0.9, 0.35, -25.0 + s * 0.45), Color(0.6, 0.38, 0.24), Vector3(0, -0.5, 0))
		1:  # Des cubes, des ballons, et le chaton qui attend.
			for p: Array in [[-6, -13, 1.7], [-6.2, -15.2, 1.4], [6.2, -14, 1.9], [5.9, -24.6, 1.6], [-6.3, -24, 2.0], [-4.4, -25.4, 1.2]]:
				f.boite(Vector3.ONE * float(p[2]), Vector3(p[0], p[2] * 0.5, p[1]), Color.from_hsv(_rng.randf(), 0.6, 1.0), Vector3(0, _rng.randf(), 0))
			f.boite(Vector3.ONE * 1.3, Vector3(6.2, 2.55, -14), Color(0.45, 0.85, 0.95), Vector3(0, 0.6, 0))
			f.lisse()
			for p: Array in [[4.6, -17.6, 1.1], [-4.9, -19.5, 0.9], [6.8, -20.4, 0.8]]:
				f.boule(Vector3.ONE * float(p[2]), Vector3(p[0], p[2], p[1]), Color.from_hsv(_rng.randf(), 0.65, 1.0), 10, 7)
			var chat := Chaton.cree(Chaton.Robe.NEIGE)
			chat.regarde = monde.heros
			chat.scale = Vector3.ONE * 1.5
			chat.position = Vector3(1.9, 0.1, -9.5)
			chat.rotation.y = PI
			n.add_child(chat)
			l.chat = chat
			monde.chats_total += 1
		2:  # Deux bassins d'eau chaude, des canards et une serviette.
			f.lisse()
			for p: Vector3 in [Vector3(-5.2, 0, -17), Vector3(5.2, 0, -17)]:
				f.cylindre(3.1, 2.9, 0.5, p + Vector3.UP * 0.25, Color(0.92, 0.86, 0.95), Vector3.ZERO, 12)
				f.cylindre(2.5, 2.5, 0.1, p + Vector3.UP * 0.52, Color(0.35, 0.86, 0.95), Vector3.ZERO, 12)
				for j in 3:
					var q := p + Vector3(cos(j * 2.1), 0.75, sin(j * 2.1)) * Vector3(1.4, 1, 1.4)
					f.boule(Vector3(0.34, 0.26, 0.4), q, Color(1.0, 0.85, 0.2), 8, 5)
					f.boule(Vector3.ONE * 0.2, q + Vector3(0, 0.32, 0.22), Color(1.0, 0.85, 0.2), 8, 5)
					f.boule(Vector3(0.1, 0.05, 0.12), q + Vector3(0, 0.3, 0.44), Color(1.0, 0.5, 0.15), 6, 4)
			f.boite(Vector3(1.5, 0.08, 2.6), Vector3(-4.8, 0.14, -24.0), Color(1.0, 0.45, 0.45), Vector3(0, 0.3, 0))
			f.boite(Vector3(1.52, 0.09, 0.5), Vector3(-4.8, 0.14, -24.0), Color.WHITE, Vector3(0, 0.3, 0))
			_vapeur(n, Vector3(-5.2, 0.8, -17))
			_vapeur(n, Vector3(5.2, 0.8, -17))
		3:  # L'arc-en-ciel que NORMA n'a pas trouvé.
			var t := TorusMesh.new()
			t.rings = 30
			t.ring_segments = 6
			for j in 6:
				t.outer_radius = 7.4 - j * 0.55
				t.inner_radius = t.outer_radius - 0.56
				f.ajoute(t, Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, 0, -25.5)), Color.from_hsv(j * 0.15, 0.7, 1.0), 0.0)
			for j in 26:
				var p := Vector3(_rng.randf_range(3.0, 8.0) * (1.0 if j % 2 else -1.0), 0, _rng.randf_range(-24.0, -10.5))
				f.cylindre(0.05, 0.05, 0.7, p + Vector3.UP * 0.35, Color(0.3, 0.7, 0.35), Vector3.ZERO, 4)
				f.boule(Vector3(0.36, 0.18, 0.36), p + Vector3.UP * 0.75, Color.from_hsv(_rng.randf(), 0.7, 1.0), 7, 4)
				f.boule(Vector3.ONE * 0.14, p + Vector3.UP * 0.88, Color(1.0, 0.9, 0.4), 6, 4)
		4:  # Ce que NORMA prépare pour la suite.
			for j in 8:
				f.boite(Vector3(0.7, 0.06, 1.7), Vector3(-7.4 + 14.8 * (j % 2), 0.12, -11.0 - (j / 2) * 4.4), Color(1.0, 0.8, 0.16), Vector3(0, 0.6, 0))
			for p: Array in [[-6.4, -24.5, 2.2], [6.6, -24.0, 1.8], [6.2, -21.6, 1.4]]:
				f.boite(Vector3.ONE * float(p[2]), Vector3(p[0], p[2] * 0.5, p[1]), Color(0.75, 0.55, 0.36), Vector3(0, 0.2, 0))
				f.boite(Vector3(p[2] + 0.04, 0.24, p[2] + 0.04), Vector3(p[0], p[2] * 0.5, p[1]), Color(0.88, 0.2, 0.2), Vector3(0, 0.2, 0))
			_prototype(n)
	n.add_child(f.noeud())


func _vapeur(n: Node3D, p: Vector3) -> void:
	var v := CPUParticles3D.new()
	var b := SphereMesh.new()
	b.radius = 0.35
	b.height = 0.7
	b.radial_segments = 7
	b.rings = 4
	v.mesh = b
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.albedo_color = Color(1, 1, 1, 0.4)
	v.material_override = m
	v.amount = 8
	v.lifetime = 3.0
	v.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	v.emission_sphere_radius = 1.8
	v.direction = Vector3.UP
	v.spread = 10.0
	v.gravity = Vector3.ZERO
	v.initial_velocity_min = 0.8
	v.initial_velocity_max = 1.4
	v.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	v.position = p
	n.add_child(v)


## Le Tamanorme 2, deux fois plus gros, endormi sous son étiquette. Il ne sert à rien d'autre qu'à inquiéter.
func _prototype(n: Node3D) -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	corps.position = Vector3(-4.7, 0, -16.5)
	corps.rotation.y = PI - 0.35
	n.add_child(corps)
	_boite(corps, Vector3(3.8, 6.0, 7.6), Vector3(0, 3.0, 0))
	var caisse := Node3D.new()
	caisse.position.y = 3.3
	caisse.scale = Vector3.ONE * 1.65
	corps.add_child(caisse)
	var pose := func(nom: String, p: Vector3, dans: Node3D = caisse) -> Node3D:
		var m := MeshInstance3D.new()
		m.mesh = Machine._maillage(nom)
		m.position = p
		dans.add_child(m)
		return m
	pose.call("caisse", Vector3.ZERO)
	for s: float in [-1.0, 1.0]:
		pose.call("roue", Vector3(1.3 * s, -1.28, 1.4))
	pose.call("queue", Vector3(0, 0.35, 2.05))
	pose.call("cuve", Vector3(0, 1.0, 0.35))
	pose.call("patteg", Vector3(-1.25, -0.25, -1.1))
	pose.call("patted", Vector3(1.25, -0.25, -1.1))
	var tete: Node3D = pose.call("tete", Vector3(0, 0.05, -1.95))
	tete.rotation.x = -0.3
	var bout := tete
	for k in 4:
		bout = pose.call("trompe%d" % (k + 1), Vector3(0, -0.02, -1.15) if k == 0 else Vector3(0, 0, -0.72), bout)
	var t := _etiquette(n, 72, Vector3(4.6, 3.3, -16.0), Color(0.17, 0.14, 0.26))
	t.text = "TAMANORME 2\nNe pas réveiller\navant la suite"
	t.rotation.y = -0.45
	var p := Formes.new().boite(Vector3(5.2, 2.7, 0.2), Vector3.ZERO, Color(1.0, 0.8, 0.16)) \
		.cylindre(0.1, 0.1, 2.2, Vector3(-2.0, -2.2, -0.05), Color(0.17, 0.14, 0.26), Vector3.ZERO, 6) \
		.cylindre(0.1, 0.1, 2.2, Vector3(2.0, -2.2, -0.05), Color(0.17, 0.14, 0.26), Vector3.ZERO, 6).noeud()
	p.position = t.position - Vector3(sin(-0.45), 0, cos(-0.45)) * 0.14
	p.rotation.y = -0.45
	n.add_child(p)


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Array:
	return lieux.map(func(l: Dictionary) -> Array: return [l.ouvert, l.pris, l.annonce, l.has("chat") and l.chat.pose == Chaton.Pose.JOIE])


func charge(d: Array) -> void:
	for k in mini(d.size(), lieux.size()):
		var l := lieux[k]
		l.annonce = d[k][2]
		if not d[k][0]:
			continue
		l.ouvert = true
		l.corps.queue_free()
		l.mur.queue_free()
		l.mur = null
		l.panneau.queue_free()
		if d[k][1]:
			l.pris = true
			l.tresor.queue_free()
			l.phare.queue_free()
		if l.has("chat"):
			if d[k][3]:
				l.chat.position.z += 4.8
				l.chat.pose = Chaton.Pose.JOIE
			else:  # La photo a été prise pendant qu'il sautait.
				_libere_chat(l)
