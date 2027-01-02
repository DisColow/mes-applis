class_name Passages
extends Node3D
## Des grottes fermées qu'on voit bien avant de pouvoir y entrer. Chacune est barrée par une matière : il faut
## assez de Force pour les unes, un objet rapporté d'une mission ou d'une autre zone pour les autres.
## Derrière le mur, un couloir noir mène à la grotte, une carte à part avec son épreuve et son trésor (voir grotte.gd).
## Dehors, c'est une vraie colline (voir colline) avec une bouche de pierre (voir Abords.bouche) : on peut en faire le tour.

enum Cle { AUCUNE, GRIFFE, COULEUR }
enum Matiere { BRIQUE, PNEUS, BETON, FADA, ACIER }

const CLES := {
	Cle.GRIFFE: {"id": "griffe", "nom": "la griffe du Tamanorme", "quoi": "GRIFFE", "ou": "Démonte le Tamanorme", "gagne": "Griffe du Tamanorme gardée : elle crève le caoutchouc."},
	Cle.COULEUR: {"id": "couleur", "nom": "la couleur de Morneville", "quoi": "COULEUR", "ou": "Fais tomber un étage de Morneville", "gagne": "Pot de couleur gardé : il ouvre le fadamantium, même hors de Morneville."},
}
## `bord` : milieu de l'entrée. `cap` : vers où l'on entre (PI/2 = l'ouest, PI = le sud).
const LIEUX := [
	{"nom": "Le jardin de pépé", "ou": "derrière la ferme, vers l'ouest", "bord": Vector2(-96, 38), "cap": PI / 2, "mat": Matiere.BRIQUE, "mur": "Mur de brique",
		"force": 60, "cle": Cle.AUCUNE, "xp": 120, "don": "Haltères de pépé : 2 points de muscle", "muscle": 2, "savoir": 0, "pieces": 25, "teinte": Color(0.55, 1.0, 0.45)},
	{"nom": "La réserve de jouets", "ou": "à gauche du vallon", "bord": Vector2(-58, -104), "cap": PI / 2, "mat": Matiere.PNEUS, "mur": "Mur de pneus",
		"force": 0, "cle": Cle.GRIFFE, "xp": 200, "don": "Livre à colorier : 2 points de compétence", "muscle": 0, "savoir": 2, "pieces": 30, "teinte": Color(1.0, 0.55, 0.8)},
	{"nom": "La source aux canards", "ou": "à gauche, au milieu du vallon", "bord": Vector2(-58, -178), "cap": PI / 2, "mat": Matiere.BETON, "mur": "Mur de béton",
		"force": 200, "cle": Cle.AUCUNE, "xp": 350, "don": "Bain tonique : 3 points de muscle", "muscle": 3, "savoir": 0, "pieces": 50, "teinte": Color(0.4, 0.9, 1.0)},
	{"nom": "Le dernier arc-en-ciel", "ou": "à gauche, au fond du vallon", "bord": Vector2(-58, -224), "cap": PI / 2, "mat": Matiere.FADA, "mur": "Fadamantium",
		"force": 0, "cle": Cle.COULEUR, "xp": 500, "don": "Bocal d'arc-en-ciel : 4 points de muscle", "muscle": 4, "savoir": 0, "pieces": 80, "teinte": Color(1.0, 0.85, 0.3)},
	{"nom": "Le hangar secret", "ou": "tout au bout du vallon", "bord": Vector2(-58, -284), "cap": PI / 2, "mat": Matiere.ACIER, "mur": "Porte en acier",
		"force": 500, "cle": Cle.AUCUNE, "xp": 500, "don": "Plans de NORMA : 5 points de compétence", "muscle": 0, "savoir": 5, "pieces": 80, "teinte": Color(1.0, 0.45, 0.3)},
]
# Dans le repère d'un passage : x en largeur, et -z vers le fond.
const GORGE := 4.2  ## Demi-largeur de ce que le mur bouche.
const COLLINE := [11.0, 12.5, 15.5, 13.5, 10.0]  ## Hauteur de chaque colline.
const LARGE := [1.12, 0.94, 1.0, 0.9, 1.2]  ## Plus ou moins étalée de chaque côté.
const DEMI := 23.0  ## Son rayon ; son sommet est à cette distance derrière l'entrée.
const MUR_Z := -1.8
const MUR_HAUT := 6.0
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


static func _loin(p: Vector2, de: Vector2, a: Vector2) -> float:
	return p.distance_to(p.clamp(de, a))


## Le relief autour des entrées. `h` : la hauteur sans elles. Rend la hauteur voulue : à plat devant la bouche, puis une
## colline ronde derrière, sur laquelle on marche. Loin des grottes, `h` ressort telle quelle.
## À appeler en dernier, une fois les routes posées.
static func colline(x: float, z: float, h: float) -> float:
	for k in LIEUX.size():
		var b: Vector2 = LIEUX[k].bord
		if absf(x - b.x) > 56.0 or absf(z - b.y) > 56.0:
			continue
		var l3 := _repere(k).affine_inverse() * Vector3(x, 0, z)
		var l := Vector2(l3.x, l3.z)
		h = lerpf(0.0, h, smoothstep(0.0, 13.0, _loin(l, Vector2(-7.5, -11.0), Vector2(7.5, 7.0))))
		var r := Vector2(l.x / LARGE[k], l.y + DEMI + 0.5).length() / DEMI
		if r < 1.25:
			var dome: float = COLLINE[k] * smoothstep(1.22, 0.35, r) + 0.7 * sin(l.x * 0.31 + k) * sin(l.y * 0.27) * smoothstep(1.0, 0.7, r)
			h = maxf(h, dome * smoothstep(0.0, 3.0, _loin(l, Vector2(-6.2, -9.5), Vector2(6.2, 20.0))))
	return h


## Rien ne doit se poser là : ni devant une entrée, qui se voit de loin, ni sur sa colline.
static func devant(x: float, z: float) -> bool:
	for k in LIEUX.size():
		var l := _repere(k).affine_inverse() * Vector3(x, 0, z)
		if (absf(l.x) < 7.5 and l.z < 26.0 and l.z > -2.0) or Vector2(l.x, l.z + DEMI).length() < DEMI + 2.0:
			return true
	return false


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
	monde.defi_annonce.emit(String(fiche.nom).to_upper(), "Entre, c'est ouvert")


## Le chaton de la réserve : il suit Ibrek dehors, en trois bonds.
func _sort_chat(l: Dictionary) -> void:
	var c: Chaton = l.chat
	c.visible = true
	var tw := c.create_tween()
	for k in 3:
		var de: Vector3 = c.position + Vector3(0, 0, 1.9 * k)
		tw.tween_method(func(u: float) -> void: c.position = de + Vector3(0, sin(u * PI) * 0.9, 1.9 * u), 0.0, 1.0, 0.32)
	tw.tween_callback(func() -> void:
		c.pose = Chaton.Pose.JOIE
		monde.chat_sauve())


## Ce qu'il a fait dans la grotte, lu dans la partie laissée là-bas.
func _suit_grottes() -> void:
	for k in lieux.size():
		var l := lieux[k]
		var la: Dictionary = monde.ailleurs.get(Grotte.zone_de(k), {}).get("grotte", {})
		if la.get("pris", false) and not l.pris:
			l.pris = true
			monde.sauvegarde.demande()
		if la.get("fait", false) and l.has("chat") and not l.libre:
			l.libre = true
			_sort_chat(l)


func _physics_process(dt: float) -> void:
	_t += dt
	_repos -= dt
	_dit -= dt
	var h := monde.heros
	if not monde.en_jeu or h.fige:
		return
	_regarde -= dt
	if _regarde > 0.0:
		return
	_regarde = 0.4
	_suit_grottes()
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
		var l := {"noeud": n, "ouvert": false, "pris": false, "annonce": false, "libre": false, "pret": false, "anime": null}
		lieux.append(l)
		Abords.bouche(n, k, _rng, monde)
		_pose_mur(l, k)
		_pose_panneau(l)
		_pose_phare(l, k)
		var b := Bouche.new(Grotte.zone_de(k))
		b.monde = monde
		b.position = Vector3(0, 0, -6.2)
		b.verrou = func() -> String: return "" if l.ouvert else "C'est bouché."
		n.add_child(b)
		monde.portails.append(b)
		if k == 1:
			l.chat = Chaton.cree(Chaton.Robe.NEIGE)
			l.chat.regarde = monde.heros
			l.chat.scale = Vector3.ONE * 1.5
			l.chat.position = Vector3(3.2, 0.1, -3.4)
			l.chat.rotation.y = PI
			l.chat.visible = false
			n.add_child(l.chat)
			monde.chats_total += 1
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
	_boite(corps, Vector3(2.0 * GORGE + 2.0, 6.9, 1.8), Vector3(0, 3.45, MUR_Z))  # Jusqu'à la voûte de pierre : au-dessus, on marche.
	l.noeud.add_child(corps)
	l.corps = corps


## Au-dessus du mur : un cadenas, ce qu'il faut, et où on en est.
func _pose_panneau(l: Dictionary) -> void:
	var p := Node3D.new()
	p.position = Vector3(0, 7.0, 1.7)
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


## Une colonne de lumière qui sort de la colline : on sait qu'il y a quelque chose dessous.
func _pose_phare(l: Dictionary, k: int) -> void:
	var t := CylinderMesh.new()
	t.top_radius = 1.5
	t.bottom_radius = 1.0
	t.height = 26.0
	t.radial_segments = 12
	t.cap_top = false
	t.cap_bottom = false
	var phare := MeshInstance3D.new()
	phare.mesh = t
	phare.material_override = Epreuve.lueur(LIEUX[k].teinte, 0.3)
	(phare.material_override as StandardMaterial3D).cull_mode = BaseMaterial3D.CULL_DISABLED
	phare.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	phare.position = Vector3(0, COLLINE[k] + 12.0, -DEMI)
	l.noeud.add_child(phare)
	l.phare = phare


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Array:
	return lieux.map(func(l: Dictionary) -> Array: return [l.ouvert, l.pris, l.annonce, l.libre])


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
		l.pris = d[k][1]
		if l.has("chat") and d[k][3]:
			l.libre = true
			l.chat.visible = true
			l.chat.position.z += 5.7
			l.chat.pose = Chaton.Pose.JOIE


## La bouche d'une grotte : on passe dans le noir, et le chargement fait le reste.
class Bouche extends Portail:
	func _dessine() -> void:
		demi = 5.0
		sortie_a = 11.5
		nom = Mondes.nom(vers)
		var noir := Color(Grotte.FICHES[Grotte.rang_de(vers)].brume).darkened(0.35)
		for k in 4:  # Le noir s'épaissit vers le fond.
			var m := MeshInstance3D.new()
			var q := QuadMesh.new()
			q.size = Vector2(10.6, 9.0)
			m.mesh = q
			m.material_override = Epreuve.lueur(noir, 1.0 if k == 0 else 0.34)
			m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			m.position = Vector3(0, 3.8, -1.6 + 1.3 * k)
			add_child(m)
