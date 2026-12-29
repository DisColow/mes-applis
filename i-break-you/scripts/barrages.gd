class_name Barrages
extends Node3D
## Les grands barrages de NORMA : chacun coupe la carte en deux et ferme la suite de l'histoire. Aucune force n'en vient à bout,
## il faut un équipement gagné en avançant : un tampon géant pour le pont, la griffe du Tamanorme pour le tunnel, une voix de
## diva pour le verre du grand escalier. Équipement et barrages ouverts vont avec la partie (voir Monde.sauve).
## Les petits endroits cachés, liés à la Force, sont dans passages.gd.

enum B { PONT, TUNNEL, ESCALIER }

## `bord` : le milieu du mur. `cap` : vers où l'on passe (0 = le nord, -PI/2 = l'est). `demi` : la moitié de sa largeur.
## `depart` : le jeu libre commencé à ce niveau ou plus haut donne déjà l'équipement.
const LIEUX := [
	{"nom": "Le pont de la plaine", "ou": "à l'est du hameau", "mur": "Mur de paperasse", "bord": Vector2(53.6, -40), "cap": -PI / 2, "demi": 5.2, "haut": 6.2, "depart": 12, "xp": 60,
		"outil": "le tampon géant", "court": "TAMPON GÉANT", "source": "Fouille les agences de NORMA, au village", "gagne": "NORMA ne refuse rien à un tampon.", "mene": "La Grande Plaine est ouverte"},
	{"nom": "Le tunnel de la ville", "ou": "au nord du village", "mur": "Rideau de fer", "bord": Vector2(0, -153.4), "cap": 0.0, "demi": 4.7, "haut": 6.6, "depart": 23, "xp": 150,
		"outil": "la griffe du Tamanorme", "court": "GRIFFE", "source": "Démonte le Tamanorme", "gagne": "Elle ouvre les rideaux de fer comme des paquets de chips.", "mene": "La ville est ouverte"},
	{"nom": "Le grand escalier", "ou": "devant le siège de NORMA", "mur": "Verre blindé", "bord": Vector2(0, -249.2), "cap": 0.0, "demi": 7.8, "haut": 7.0, "depart": 34, "xp": 400,
		"outil": "la voix de Philomène", "court": "VOIX DE DIVA", "source": "Sauve le village de Chutt", "gagne": "Le contre-ut de Philomène, en conserve. Loin des verres.", "mene": "Le siège de NORMA est ouvert"},
]
const AVANT := 1.6  ## Fermé, on s'arrête à cette distance du mur.
const PRES := 26.0
const ENCRE := Color(0.17, 0.14, 0.26)
const BETON := Color(0.74, 0.76, 0.86)
const ROUGE := Color(0.88, 0.2, 0.2)
# Le massif du tunnel.
const ROC_Z0 := -153.0
const ROC_Z1 := -160.0
const ROC_HAUT := 9.5

static var leves := false  ## Les essais des autres parties du jeu commencent avec tout ouvert.

var monde: Monde
var lieux: Array[Dictionary] = []
var _repos := 0.0
var _dit := 0.0
var _regarde := 0.0
var _rng := RandomNumberGenerator.new()


# --- Où l'on peut aller -----------------------------------------------------------

## Rien d'autre ne pousse ici : le ravin, le massif et l'escalier ont besoin de la place.
static func reserve(x: float, z: float) -> bool:
	return (z < -150.5 and z > -161.5) or (z < -246.5 and z > -261.5 and absf(x) < 13.0) or (x > 48.0 and x < 65.0 and absf(z - Plaine.PASSAGE) < 28.0)


func _ferme(k: int) -> bool:
	return not lieux.is_empty() and not lieux[k].ouvert


## Jusqu'où va la carte, vers le nord.
func nord() -> float:
	for k: int in [B.TUNNEL, B.ESCALIER]:
		if _ferme(k):
			return LIEUX[k].bord.y + AVANT
	return Monde.FOND_Z


## Et vers l'est. Au-delà, la Grande Plaine n'existe pas encore.
func est() -> float:
	return LIEUX[B.PONT].bord.x - AVANT if _ferme(B.PONT) else Monde.BORD_X


func plaine_ouverte() -> bool:
	return not _ferme(B.PONT)


## Hors d'atteinte : même un très gros coup n'entame pas ce qui est derrière un barrage.
func abrite(p: Vector3) -> bool:
	return (p.z < nord() and p.x < Monde.BORD_X) or (p.x > Monde.BORD_X and not plaine_ouverte())


## Pour les flèches : le barrage qui coupe la route vers ce point, ou -1.
func devant(p: Vector3) -> int:
	if p.x > Monde.BORD_X:
		return B.PONT if _ferme(B.PONT) else -1
	for k: int in [B.TUNNEL, B.ESCALIER]:
		if _ferme(k) and p.z < LIEUX[k].bord.y:
			return k
	return -1


func entree(k: int) -> Vector3:
	return lieux[k].noeud.to_global(Vector3(0, 0, 3.0))


# --- L'équipement -----------------------------------------------------------------

func peut(k: int) -> bool:
	return lieux[k].outil


func ouverts() -> int:
	return lieux.filter(func(l: Dictionary) -> bool: return l.ouvert).size()


## L'équipement qui ouvre ce barrage. Il apparaît là où il l'a gagné, tourne au-dessus de sa tête, puis va à sa ceinture.
func gagne(k: int, depuis := Vector3.INF) -> void:
	if lieux.is_empty() or lieux[k].outil:
		return
	lieux[k].outil = true
	_ecrit(k)
	monde._maj_objectif()
	monde.sauvegarde.demande()
	monde.defi_annonce.emit("ÉQUIPEMENT : %s" % LIEUX[k].court, LIEUX[k].gagne)
	Jeu.son("niveau", 0.0, 1.25)
	Jeu.vibre(120)
	var h := monde.heros
	var n := outil(k)
	n.scale = Vector3.ONE * 0.01
	add_child(n)
	var de := depuis if depuis != Vector3.INF else h.global_position + Vector3.UP * 2.0
	n.global_position = de
	var tw := n.create_tween()
	tw.tween_method(func(u: float) -> void:
		var tete := h.global_position + Vector3.UP * (3.4 * Puissance.echelle(monde.niveau) + 0.6)
		var a := smoothstep(0.0, 0.3, u)
		n.global_position = de.lerp(tete, a) + Vector3.UP * sin(a * PI) * 3.0
		n.rotation = Vector3(0.25, u * TAU * 2.5, 0)
		n.scale = Vector3.ONE * maxf(0.01, 1.5 * smoothstep(0.0, 0.2, u) * smoothstep(1.0, 0.9, u)), 0.0, 1.0, 3.0)
	tw.tween_callback(n.queue_free)
	tw.tween_callback(_a_la_ceinture)


## Partie commencée plus loin dans l'histoire : ce qu'il aurait déjà sur lui. Les murs, eux, restent à ouvrir.
func equipe_pour(niveau: int) -> void:
	for k in lieux.size():
		if niveau >= int(LIEUX[k].depart):
			lieux[k].outil = true
			_ecrit(k)
	_a_la_ceinture()


func ouvre_tout() -> void:
	for k in lieux.size():
		lieux[k].outil = true
		_enleve(k)
	_a_la_ceinture()


## Trois breloques qui se balancent à sa taille : on voit d'un coup d'œil ce qu'il a déjà.
func _a_la_ceinture() -> void:
	if lieux.is_empty():  # Morneville et Chutt n'ont pas de barrages.
		return
	var os: Node3D = monde.heros.automate._os.bassin
	for k in lieux.size():
		if not lieux[k].outil or is_instance_valid(lieux[k].breloque):
			continue
		var n := outil(k)
		n.scale = Vector3.ONE * 0.24
		n.position = [Vector3(0.34, 0.02, 0.1), Vector3(-0.34, 0.02, 0.1), Vector3(0.0, 0.0, 0.34)][k]
		n.rotation = [Vector3(0, PI / 2, 0), Vector3(0, -PI / 2, 0), Vector3(0, 0, 0.5)][k]
		os.add_child(n)
		lieux[k].breloque = n


## Le dessin de l'équipement, environ un mètre et demi de haut. Le même sert au panneau, à la ceinture et à l'ouverture.
static func outil(k: int, uni := Color.TRANSPARENT) -> MeshInstance3D:
	var f := Formes.new().lisse()
	var c := func(vrai: Color) -> Color: return uni if uni.a > 0.0 else vrai
	match k:
		B.PONT:
			var bois: Color = c.call(Color(0.72, 0.43, 0.24))
			f.boule(Vector3.ONE * 0.34, Vector3(0, 0.62, 0), bois, 10, 7)
			f.cylindre(0.13, 0.17, 0.7, Vector3(0, 0.15, 0), bois, Vector3.ZERO, 9)
			f.boite(Vector3(1.15, 0.26, 0.8), Vector3(0, -0.28, 0), c.call(Color(0.55, 0.3, 0.17)))
			f.boite(Vector3(1.05, 0.2, 0.7), Vector3(0, -0.48, 0), c.call(Color(0.25, 0.8, 0.4)))
		B.TUNNEL:
			var acier: Color = c.call(Color(0.8, 0.86, 0.98))
			f.boite(Vector3(1.0, 0.42, 0.42), Vector3(0, 0.5, 0), c.call(Color(0.98, 0.6, 0.2)))
			f.cylindre(0.15, 0.15, 1.2, Vector3(0, 0.5, 0), c.call(Color(0.35, 0.34, 0.46)), Vector3(0, 0, PI / 2), 9)
			for x: float in [-0.36, 0.0, 0.36]:
				f.cylindre(0.14, 0.1, 0.55, Vector3(x, 0.12, 0.08), acier, Vector3(-0.3, 0, 0), 7)
				f.cylindre(0.02, 0.11, 0.65, Vector3(x, -0.4, 0.03), acier, Vector3(0.35, 0, 0), 7)
		B.ESCALIER:
			var dore: Color = c.call(Color(1.0, 0.8, 0.25))
			f.cylindre(0.62, 0.14, 0.95, Vector3(0, -0.15, 0), dore, Vector3.ZERO, 14)
			f.cylindre(0.66, 0.66, 0.1, Vector3(0, -0.62, 0), c.call(Color(1.0, 0.93, 0.6)), Vector3.ZERO, 14)
			f.cylindre(0.12, 0.12, 0.4, Vector3(0, 0.45, 0), dore, Vector3.ZERO, 9)
			f.boule(Vector3(0.2, 0.12, 0.2), Vector3(0, 0.68, 0), c.call(Color(0.95, 0.24, 0.32)), 9, 5)
			f.boule(Vector3(0.12, 0.1, 0.08), Vector3(0.72, 0.28, 0), c.call(Color(0.95, 0.24, 0.32)), 8, 5)
			f.boite(Vector3(0.06, 0.55, 0.06), Vector3(0.82, 0.54, 0), c.call(Color(0.95, 0.24, 0.32)))
			f.boite(Vector3(0.26, 0.1, 0.06), Vector3(0.92, 0.78, 0), c.call(Color(0.95, 0.24, 0.32)), Vector3(0, 0, -0.4))
	return f.noeud(uni.a <= 0.0)


# --- Les coups --------------------------------------------------------------------

## Un coup du héros, quel qu'il soit. Renvoie 1 si un barrage l'a pris.
func frappe(centre: Vector3, rayon: float) -> int:
	for k in lieux.size():
		var l := lieux[k]
		if l.ouvert or l.part:
			continue
		var c: Vector3 = l.noeud.to_local(centre)
		var d: float = LIEUX[k].demi
		if c.distance_to(c.clamp(Vector3(-d, 0, -0.9), Vector3(d, LIEUX[k].haut, 0.9))) > rayon + 0.4:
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
	var ici: Vector3 = l.noeud.to_global(Vector3(0, 3.2, 1.0))
	var mot: String = [["REFUSÉ.", "FORMULAIRE INCOMPLET.", "REVENEZ MARDI."], ["CLONG.", "SCROUIC.", "ÇA GRINCE. C'EST TOUT."], ["TOC.", "TOC TOC.", "ON VOUS VOIT, MONSIEUR."]][k].pick_random()
	if l.anime:
		l.anime.kill()
	l.anime = (l.mur as Node3D).create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	l.anime.tween_property(l.mur, "scale", Vector3.ONE, 0.8).from(Vector3(1.01, 0.985, 0.8))
	if k == B.PONT:  # Quelques formulaires s'envolent. Il en reste.
		for j in 7:
			monde.destruction.debris(l.noeud.to_global(Vector3(randf_range(-3, 3), randf_range(2, 5), 1.0)), Color(1.0, 0.98, 0.9), l.noeud.basis.z * randf_range(1, 4) + Vector3.UP * randf_range(3, 7))
		Jeu.son("vent", 0.0, 1.4)
	else:
		Jeu.son("ting", 1.0, 0.45 if k == B.TUNNEL else 1.5)
	monde.destruction.texte(ici, mot, Color(0.9, 0.92, 1.0), 1.3)
	var saute := create_tween().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	saute.tween_property(l.panneau, "scale", Vector3.ONE, 0.45).from(Vector3.ONE * 1.2)
	Jeu.vibre(40)
	if _dit <= 0.0:
		_dit = 6.0
		monde.message.emit(manque(k))


func manque(k: int) -> String:
	return "%s : il faut %s. %s." % [LIEUX[k].mur, LIEUX[k].outil, LIEUX[k].source]


## L'équipement fait son numéro, puis le mur s'en va.
func ouvre(k: int) -> void:
	var l := lieux[k]
	if l.ouvert or l.part:
		return
	l.part = true
	if l.anime:
		l.anime.kill()
	var n: Node3D = l.noeud
	var tw := create_tween()
	match k:
		B.PONT:
			var t := outil(k)
			t.scale = Vector3.ONE * 3.2
			n.add_child(t)
			t.position = Vector3(0, 9.5, 9.0)
			tw.tween_property(t, "position", Vector3(0, 5.2, 6.0), 0.45).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
			tw.parallel().tween_property(t, "rotation:x", PI / 2, 0.45)
			tw.tween_property(t, "position", Vector3(0, 4.3, 2.6), 0.1).set_ease(Tween.EASE_IN)
			tw.tween_callback(func() -> void:
				var e := _etiquette(n, "APPROUVÉ", 190, Vector3(0, 4.2, 1.3), Color(0.1, 0.62, 0.28))
				e.rotation.z = 0.14
				l.tampon = e
				monde.destruction.texte(n.to_global(Vector3(0, 7.6, 1.5)), "TCHAC !", Color(0.45, 1.0, 0.55), 2.4)
				monde.secousse(n.global_position, 0.8)
				Jeu.son("boum", 0.0, 1.2))
			tw.tween_property(t, "position", Vector3(0, 10.0, 5.0), 0.3).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
			tw.tween_property(t, "scale", Vector3.ONE * 0.01, 0.25)
			tw.tween_callback(t.queue_free)
			tw.tween_interval(0.45)
		B.TUNNEL:
			for j in 3:
				tw.tween_callback(func() -> void:
					var s := MeshInstance3D.new()  # Trois coups de griffe, en travers.
					s.mesh = Formes.new().boite(Vector3(9.5, 0.34, 0.1), Vector3.ZERO, Color.WHITE).maillage(false)
					s.material_override = _lumiere(Color(1.0, 0.95, 0.6))
					s.position = Vector3(0, 1.7 + 1.5 * j, 0.55)
					s.rotation.z = 0.5
					n.add_child(s)
					var ts := s.create_tween()
					ts.tween_property(s, "scale", Vector3.ONE, 0.1).from(Vector3(0.02, 1, 1))
					ts.tween_property(s, "scale", Vector3(1, 0.05, 1), 0.5)
					ts.tween_callback(s.queue_free)
					monde.destruction.texte(n.to_global(Vector3(2.5 * (j - 1), 2.5 + 1.4 * j, 1.2)), ["SCRAAA", "SCRIIII", "SCRATCH !"][j], Color(1, 0.9, 0.4), 1.5)
					monde.secousse(n.global_position, 0.4)
					Jeu.son("arrache", 0.0, 0.9 + 0.15 * j))
				tw.tween_interval(0.24)
			tw.tween_interval(0.15)
		B.ESCALIER:
			Jeu.son("chant", 3.0, 1.35)
			monde.destruction.texte(monde.heros.position + Vector3.UP * 4.0, "LAAAAAAA !", Color(1.0, 0.75, 0.9), 2.2)
			for j in 5:
				tw.tween_callback(func() -> void: monde.heros.envol.anneau(n.to_global(Vector3(0, 3.2, 1.0 - 0.1 * j)), n.basis.z, 6.0, 0.6, Color(1.0, 0.8, 0.95, 0.7)))
				tw.tween_property(l.mur, "position:x", 0.12 if j % 2 else -0.12, 0.05)
				tw.tween_property(l.mur, "position:x", 0.0, 0.17)
			tw.tween_property(l.mur, "scale", Vector3(1.02, 1.03, 1.0), 0.1)
	tw.tween_callback(_cede.bind(k))


func _cede(k: int) -> void:
	var l := lieux[k]
	var n: Node3D = l.noeud
	var fiche: Dictionary = LIEUX[k]
	for x in 9:
		for y in 5:
			var p: Vector3 = n.to_global(Vector3((x - 4) / 4.0 * float(fiche.demi), 0.6 + y * float(fiche.haut) / 5.0, 0))
			var c: Color = [Color(1.0, 0.97, 0.88) if randf() < 0.8 else ROUGE, Color(0.62, 0.66, 0.78), Color(0.65, 0.95, 1.0)][k]
			monde.destruction.debris(p, c, -n.basis.z * randf_range(2.0, 9.0) + Vector3(randf_range(-4, 4), randf_range(2, 9), randf_range(-3, 3)))
	for x: float in [-0.7, 0.0, 0.7]:
		monde.destruction.poussiere(n.to_global(Vector3(x * float(fiche.demi), 2.0, 0)), 3.0, [Color(1, 0.98, 0.9), Color(0.7, 0.72, 0.8), Color(0.85, 1.0, 1.0)][k])
	monde.destruction.texte(n.to_global(Vector3(0, 4.5, 0)), ["DOSSIER CLOS !", "OUVERT !", "DZIIIIING !"][k], Color(1, 0.85, 0.3), 2.6)
	monde.secousse(n.global_position, 1.0)
	monde.arret_sur_image(0.1)
	Jeu.son("casse", 3.0, [1.2, 0.6, 1.6][k])
	Jeu.vibre(220)
	_enleve(k, true)
	monde.gagne_xp(fiche.xp)
	monde.defi_annonce.emit(String(fiche.nom).to_upper(), fiche.mene)
	monde.sauvegarde.demande()
	monde._maj_objectif()


## Le mur, son panneau et la clôture qui va avec s'en vont, avec ou sans cérémonie.
func _enleve(k: int, anime := false) -> void:
	var l := lieux[k]
	if l.ouvert:
		return
	l.ouvert = true
	l.corps.queue_free()
	l.mur.queue_free()
	if is_instance_valid(l.tampon):
		l.tampon.queue_free()
	var p: Node3D = l.panneau
	var c: Node3D = l.cloture
	if not anime:
		p.queue_free()
		c.queue_free()
		return
	var tw := create_tween().set_parallel()
	tw.tween_property(p, "position", p.position + Vector3(2.5, 7.0, -9.0), 1.0).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_property(p, "rotation", Vector3(-6.0, 1.0, 2.0), 1.0)
	tw.tween_property(p, "scale", Vector3.ONE * 0.01, 1.0).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_property(c, "position:y", -4.0, 1.6).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.chain().tween_callback(p.queue_free)
	tw.tween_callback(c.queue_free)


# --- En jeu -----------------------------------------------------------------------

func _physics_process(dt: float) -> void:
	_repos -= dt
	_dit -= dt
	_regarde -= dt
	if _regarde > 0.0 or not monde.en_jeu or monde.heros.fige:
		return
	_regarde = 0.4
	if monde.mission == null and monde.temps > 6.0 and Jeu.cles.has(VillageChutt.CLE):  # Philomène n'oublie pas ceux qui l'ont sauvée.
		gagne(B.ESCALIER)
	for k in lieux.size():
		var l := lieux[k]
		if l.ouvert or l.annonce or monde.temps < 4.0 or monde.heros.position.distance_to(l.noeud.position) > PRES:
			continue
		l.annonce = true
		monde.message.emit("%s : tape dessus, %s s'en charge !" % [LIEUX[k].mur, LIEUX[k].outil] if peut(k) else manque(k))


## Une des agences vient de tomber. Dans la dernière dort le tampon du chef.
func agence_tombee(b: Batiment) -> void:
	if lieux.is_empty() or lieux[B.PONT].outil:
		return
	if agences_debout().is_empty():
		gagne(B.PONT, b.global_position + Vector3.UP * 2.0)


func agences_debout() -> Array:
	return monde.batiments.filter(func(b: Batiment) -> bool: return b.nom == "l'agence de NORMA" and not b.detruit)


func sauve() -> Array:
	return lieux.map(func(l: Dictionary) -> Array: return [l.outil, l.ouvert or l.part, l.annonce])


## `d` est vide pour une partie d'avant les barrages : on ouvre ce qu'il avait forcément déjà passé.
func charge(d: Array, niveau: int) -> void:
	if d.is_empty():
		equipe_pour(niveau)
		for k in lieux.size():
			if lieux[k].outil:
				_enleve(k)
		return
	for k in lieux.size():
		lieux[k].outil = d[k][0]
		lieux[k].annonce = d[k][2]
		_ecrit(k)
		if d[k][1]:
			_enleve(k)
	_a_la_ceinture()


# --- Le décor ---------------------------------------------------------------------

func _ready() -> void:
	_rng.seed = 153
	for k in LIEUX.size():
		var b: Vector2 = LIEUX[k].bord
		var n := Node3D.new()
		n.transform = Transform3D(Basis(Vector3.UP, LIEUX[k].cap), Vector3(b.x, monde.hauteur(b.x, b.y), b.y))
		add_child(n)
		var l := {"noeud": n, "ouvert": false, "part": false, "outil": false, "annonce": false, "anime": null, "tampon": null, "breloque": null}
		lieux.append(l)
		_pose_mur(l, k)
		_pose_panneau(l, k)
	lieux[B.PONT].cloture = _cloture(LIEUX[B.PONT].bord.x, 13.0, -150.0, true)
	lieux[B.TUNNEL].cloture = _cloture(57.4, -161.0, -248.0)
	lieux[B.ESCALIER].cloture = _cloture(57.4, -250.0, -310.0)
	_ravin()
	_massif()
	_escalier()


static func _lumiere(c: Color) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = c
	if c.a < 1.0:
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
	return m


func _etiquette(p: Node3D, mot: String, taille: int, pos: Vector3, coul: Color) -> Label3D:
	var t := Label3D.new()
	t.font = load("res://polices/LilitaOne.ttf")
	t.font_size = taille
	t.outline_size = 0
	t.line_spacing = -8.0
	t.modulate = coul
	t.pixel_size = 0.0096
	t.position = pos
	t.text = mot
	p.add_child(t)
	return t


func _solide(corps: StaticBody3D, taille: Vector3, pos: Vector3) -> void:
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	c.shape = b
	c.position = pos
	corps.add_child(c)


## Trois matières qu'aucun autre mur du jeu n'a : du papier, un rideau de fer et du verre.
func _pose_mur(l: Dictionary, k: int) -> void:
	var d: float = LIEUX[k].demi
	var haut: float = LIEUX[k].haut
	var f := Formes.new()
	var mur := Node3D.new()
	l.noeud.add_child(mur)
	l.mur = mur
	match k:
		B.PONT:  # Des ballots de formulaires ficelés, tous refusés.
			for y in 5:
				for x in 7:
					var u := (x - 3) * 1.5 + (0.7 if y % 2 else 0.0) - 0.35
					var c := Color(1.0, 0.97, 0.88).lerp(Color(0.86, 0.9, 1.0), _rng.randf()).darkened(0.08 * _rng.randf())
					var p := Vector3(u, 0.55 + y * 1.18, _rng.randf_range(-0.12, 0.12))
					f.boite(Vector3(1.44, 1.12, 1.5), p, c, Vector3(0, _rng.randf_range(-0.06, 0.06), 0))
					f.boite(Vector3(0.12, 1.16, 1.56), p, ROUGE)
					for j in 3:
						f.boite(Vector3(1.47, 0.03, 1.54), p + Vector3(0, -0.3 + 0.3 * j, 0), c.darkened(0.25))
			for p: Array in [[-3.6, 1.6, 0.2], [0.4, 1.1, -0.15], [3.2, 2.3, 0.12], [-1.6, 3.6, -0.1], [2.6, 4.6, 0.2]]:
				_etiquette(mur, "REFUSÉ", 84, Vector3(p[0], p[1], 0.97), Color(0.85, 0.16, 0.16)).rotation.z = p[2]
		B.TUNNEL:  # Un rideau de fer à lames, avec un énorme verrou.
			for y in 13:
				f.boite(Vector3(2.0 * d, 0.44, 0.3 if y % 2 else 0.42), Vector3(0, 0.25 + y * 0.5, 0), Color(0.6, 0.65, 0.8) if y % 2 else Color(0.7, 0.75, 0.9))
			for x in 11:
				f.boite(Vector3(0.62, 0.6, 0.1), Vector3((x - 5) * 0.86, 0.5, 0.26), Color(1.0, 0.8, 0.16) if x % 2 else ENCRE, Vector3(0, 0, 0.4))
			f.boite(Vector3(2.0, 1.5, 0.5), Vector3(0, 2.5, 0.3), ENCRE)
			f.boite(Vector3(1.7, 1.2, 0.6), Vector3(0, 2.5, 0.3), ROUGE)
			f.cylindre(0.2, 0.2, 0.2, Vector3(0, 2.65, 0.6), ENCRE, Vector3(PI / 2, 0, 0), 9)
			f.boite(Vector3(0.16, 0.45, 0.16), Vector3(0, 2.3, 0.6), ENCRE)
		B.ESCALIER:  # Du verre : tout est là, derrière, bien visible. C'est ce qui agace.
			var vitre := MeshInstance3D.new()
			var g := Formes.new()
			for x in 4:
				g.boite(Vector3(d / 2.0 - 0.16, haut, 0.12), Vector3((x - 1.5) * d / 2.0, haut * 0.5, 0), Color.WHITE)
			vitre.mesh = g.maillage(false)
			vitre.material_override = _lumiere(Color(0.62, 0.95, 1.0, 0.3))
			vitre.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			mur.add_child(vitre)
			var reflet := MeshInstance3D.new()
			var r := Formes.new()
			for x in 4:
				for j in 2:
					r.boite(Vector3(0.2 + 0.2 * j, 4.4, 0.02), Vector3((x - 1.5) * d / 2.0 - 0.5 + 0.7 * j, haut * 0.55, 0.1), Color.WHITE, Vector3(0, 0, -0.45))
			reflet.mesh = r.maillage(false)
			reflet.material_override = _lumiere(Color(1, 1, 1, 0.45))
			reflet.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			mur.add_child(reflet)
			for x in 5:
				f.boite(Vector3(0.24, haut + 0.2, 0.4), Vector3((x - 2) * d / 2.0, haut * 0.5, 0), Color(0.55, 0.6, 0.76))
			for y: float in [0.12, haut]:
				f.boite(Vector3(2.0 * d + 0.24, 0.26, 0.44), Vector3(0, y, 0), Color(0.55, 0.6, 0.76))
	mur.add_child(f.noeud())
	var corps := StaticBody3D.new()
	corps.collision_layer = 2
	corps.collision_mask = 0
	_solide(corps, Vector3(2.0 * d + 0.6, 30.0, 1.6), Vector3(0, 15.0, 0))
	l.noeud.add_child(corps)
	l.corps = corps


## Le panneau montre l'équipement lui-même : une ombre grise tant qu'il manque, l'objet en couleur une fois gagné.
func _pose_panneau(l: Dictionary, k: int) -> void:
	var p := Node3D.new()
	p.position = Vector3(0, 8.1, 0.5) if k == B.PONT else Vector3(0, 5.1, 1.0)  # Assez bas pour se lire de près.
	l.noeud.add_child(p)
	l.panneau = p
	p.add_child(Formes.new().boite(Vector3(9.6, 3.0, 0.24), Vector3.ZERO, ENCRE) \
		.cylindre(0.13, 0.13, 2.2, Vector3(-3.9, -2.2, -0.15), ENCRE, Vector3.ZERO, 6) \
		.cylindre(0.13, 0.13, 2.2, Vector3(3.9, -2.2, -0.15), ENCRE, Vector3.ZERO, 6).noeud())
	var fond := MeshInstance3D.new()
	fond.mesh = Formes.new().boite(Vector3(9.2, 2.6, 0.3), Vector3.ZERO, Color.WHITE).maillage(false)
	fond.material_override = _lumiere(Color(1.0, 0.95, 0.82))
	p.add_child(fond)
	l.titre = _etiquette(p, LIEUX[k].court, 96, Vector3(1.2, 0.5, 0.2), ENCRE)
	l.sous = _etiquette(p, "", 52, Vector3(1.2, -0.6, 0.2), Color(0.42, 0.32, 0.42))
	(l.sous as Label3D).autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	(l.sous as Label3D).width = 640
	_ecrit(k)


func _ecrit(k: int) -> void:
	var l := lieux[k]
	if l.ouvert:
		return
	if l.has("image"):
		l.image.queue_free()
	var n := outil(k, Color.TRANSPARENT if l.outil else Color(0.62, 0.6, 0.68))
	if not l.outil:
		n.material_override = _lumiere(Color(0.62, 0.6, 0.68))
	n.scale = Vector3(1.5, 1.5, 0.5)
	n.position = Vector3(-3.2, -0.05, 0.45)
	l.panneau.add_child(n)
	l.image = n
	l.sous.text = "Tu l'as : tape !" if l.outil else LIEUX[k].source
	l.sous.modulate = Color(0.12, 0.55, 0.25) if l.outil else Color(0.42, 0.32, 0.42)


## Une clôture de NORMA suit la crête, du sud (z0) au nord (z1). Elle dit pourquoi on ne passe pas à côté.
func _cloture(x: float, z0: float, z1: float, trou := false) -> Node3D:
	var f := Formes.new()
	var n := Node3D.new()
	add_child(n)
	var avant := Vector3.INF
	var z := z0
	var rang := 0
	while z >= z1:
		var p := Vector3(x, monde.hauteur(x, z), z)
		if trou and absf(z - Plaine.PASSAGE) < 5.6:
			avant = Vector3.INF
		else:
			f.boite(Vector3(0.24, 2.6, 0.24), p + Vector3.UP * 1.2, ROUGE if rang % 2 else Color(0.95, 0.95, 1.0))
			if avant != Vector3.INF:
				for h: float in [0.9, 1.6, 2.3]:
					var de := avant + Vector3.UP * h
					var a := p + Vector3.UP * h
					f.cylindre(0.05, 0.05, de.distance_to(a), (de + a) * 0.5, ENCRE, Vector3(-PI / 2 - atan2(a.y - de.y, de.z - a.z), 0, 0), 4)
			avant = p
			if rang % 9 == 4:
				f.boite(Vector3(0.12, 1.0, 2.4), p + Vector3(-0.16, 1.9, 0), Color(1.0, 0.95, 0.82))
				var e := _etiquette(n, "Zone NORMA\nLa suite : plus tard", 40, p + Vector3(-0.24, 1.9, 0), ENCRE)
				e.rotation.y = -PI / 2
				e.pixel_size = 0.0068
				e.visibility_range_end = 60.0
		z -= 3.0
		rang += 1
	var m := f.noeud(false)
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.add_child(m)
	return n


## Sous le pont, une petite rivière. Le relief est creusé dans sol.gd.
func _ravin() -> void:
	var eau := MeshInstance3D.new()
	var p := PlaneMesh.new()
	p.size = Vector2(11, 54)
	eau.mesh = p
	eau.material_override = _lumiere(Color(0.3, 0.72, 0.95))
	eau.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	eau.position = Vector3(58, -2.7, Plaine.PASSAGE)
	add_child(eau)
	var f := Formes.new()
	var pierre := Color(0.86, 0.8, 0.95)
	for s: float in [-1.0, 1.0]:
		var z := Plaine.PASSAGE + s * 4.75
		for i in 6:  # Des parapets, et une arche peinte sur le flanc.
			var x := 53.0 + 2.0 * i
			var y := monde.hauteur(x, Plaine.PASSAGE + s * 3.9)
			f.boite(Vector3(2.02, 1.0, 0.5), Vector3(x, y + 0.35, z), pierre.darkened(0.06 * (i % 2)))
			f.boite(Vector3(2.02, 4.4, 0.5), Vector3(x, y - 2.3, z + s * 0.45), pierre.darkened(0.12 + 0.05 * (i % 2)))
		for x: float in [52.6, 63.4]:
			var y := monde.hauteur(x, z)
			f.boite(Vector3(0.9, 2.2, 0.9), Vector3(x, y + 0.8, z), pierre)
			f.boule(Vector3.ONE * 0.5, Vector3(x, y + 2.3, z), Color(1.0, 0.8, 0.3), 9, 6)
		var arche := Vector3(58, -2.7, z + s * 0.72)
		f.cylindre(2.3, 2.3, 0.06, arche, pierre.lightened(0.3), Vector3(PI / 2, 0, 0), 18)
		f.cylindre(1.9, 1.9, 0.1, arche, Color(0.2, 0.24, 0.42), Vector3(PI / 2, 0, 0), 18)
	add_child(f.noeud())


## D'un bord à l'autre de la carte, des rochers. Un seul trou : le tunnel.
func _massif() -> void:
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	add_child(corps)
	var demi: float = LIEUX[B.TUNNEL].demi
	var haut: float = LIEUX[B.TUNNEL].haut
	var milieu := (ROC_Z0 + ROC_Z1) * 0.5
	var long := ROC_Z0 - ROC_Z1
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		var x := demi + 0.6
		while x < 64.0:
			var h := monde.hauteur(s * (x + 2.0), milieu)
			_solide(corps, Vector3(4.0, ROC_HAUT + 8.0, long), Vector3(s * (x + 2.0), h + ROC_HAUT * 0.5 - 4.0, milieu))
			for rang in 2:
				var r := _rng.randf_range(2.5, 3.0)
				var y := ROC_HAUT + _rng.randf_range(-0.2, 1.4)
				var p := Vector3(s * (x + 2.4 + 1.3 * rang), h, milieu + (1.2 if rang else -1.2))
				var c := Passages.PIERRE.lerp(Color(0.95, 0.74, 0.74), 0.4 * _rng.randf()).darkened(0.12 * _rng.randf())
				f.cylindre(r, r * 0.8, y + 4.0, p + Vector3.UP * (y * 0.5 - 2.0), c, Vector3(0, _rng.randf() * TAU, 0), 7)
				f.cylindre(r * 0.84, r * 0.6, 0.8, p + Vector3.UP * (y + 0.2), Montagne.HERBE.lightened(0.12 * _rng.randf()), Vector3(0, _rng.randf() * TAU, 0), 7)
			x += 4.0
	var sol := monde.hauteur(0, milieu)
	var clair := Color(0.86, 0.87, 0.96)
	_solide(corps, Vector3(2.0 * demi + 1.4, 3.0, long), Vector3(0, sol + haut + 1.5, milieu))
	f.boite(Vector3(2.0 * demi + 2.0, 2.9, long), Vector3(0, sol + haut + 1.5, milieu), BETON)
	for s: float in [-1.0, 1.0]:
		_solide(corps, Vector3(1.4, haut + 4.0, long), Vector3(s * (demi + 0.7), sol + haut * 0.5, milieu))
		f.boite(Vector3(1.3, haut + 3.0, long + 0.1), Vector3(s * (demi + 0.7), sol + haut * 0.5 - 1.2, milieu), BETON.darkened(0.1))
	for z: float in [ROC_Z0 + 0.1, ROC_Z1 - 0.1]:  # Les deux entrées.
		for s: float in [-1.0, 1.0]:
			f.boite(Vector3(1.7, haut + 3.0, 1.0), Vector3(s * (demi + 0.75), sol + haut * 0.5 - 1.2, z), clair)
		f.boite(Vector3(2.0 * demi + 3.2, 1.4, 1.0), Vector3(0, sol + haut + 0.7, z), clair)
	add_child(f.noeud())
	var lampes := MeshInstance3D.new()
	var g := Formes.new()
	for j in 3:
		g.boite(Vector3(3.0, 0.14, 0.7), Vector3(0, sol + haut - 0.1, ROC_Z0 - 1.6 - 1.9 * j), Color.WHITE)
	lampes.mesh = g.maillage(false)
	lampes.material_override = _lumiere(Color(1.0, 0.94, 0.66))
	add_child(lampes)
	_etiquette(self, "VILLE", 120, Vector3(0, sol + haut + 0.7, ROC_Z0 + 0.66), ENCRE)
	_etiquette(self, "VILLAGE", 120, Vector3(0, sol + haut + 0.7, ROC_Z1 - 0.66), ENCRE).rotation.y = PI


## Des marches pour géants, et un haut mur de pierre de chaque côté. Le relief est dans sol.gd (Sol.plateau).
func _escalier() -> void:
	var f := Formes.new()
	var marbre := Color(0.93, 0.92, 1.0)
	for i in 20:
		var z := -250.25 - 0.5 * i
		f.boite(Vector3(15.4, 0.6, 0.52), Vector3(0, monde.hauteur(0, z) - 0.12, z), marbre.darkened(0.1 * (i % 2)))
		f.boite(Vector3(3.4, 0.6, 0.54), Vector3(0, monde.hauteur(0, z) - 0.09, z), ROUGE.darkened(0.12 * (i % 2)))
	for s: float in [-1.0, 1.0]:
		for i in 5:
			var z := -251.0 - 2.0 * i
			f.boite(Vector3(0.9, 6.0, 2.04), Vector3(s * 8.05, monde.hauteur(0, z) - 1.4, z), BETON)
		for i in 24:  # Le mur de soutènement, sous toute la largeur du siège.
			var x := s * (9.4 + 2.0 * i)
			var bas := monde.hauteur(x, -249.6)
			var y := maxf(monde.hauteur(x, -252.6) - bas, 0.0) + 0.7
			f.boite(Vector3(2.02, y + 1.0, 2.4), Vector3(x, bas + (y - 1.0) * 0.5, -251.2), BETON.darkened(0.05 + 0.06 * (i % 2)))
			f.boite(Vector3(2.02, 0.3, 2.7), Vector3(x, bas + y, -251.2), marbre)
			if i % 4 == 1:
				f.boite(Vector3(1.3, 3.2, 0.1), Vector3(x, bas + y - 2.0, -249.95), ROUGE)
		var y := monde.hauteur(0, -261.0)
		f.boite(Vector3(1.6, 9.0, 1.6), Vector3(s * 9.0, y + 4.4, -261.0), marbre)
		f.boite(Vector3(2.2, 0.6, 2.2), Vector3(s * 9.0, y + 9.0, -261.0), ROUGE)
	var y := monde.hauteur(0, -261.0)
	f.boite(Vector3(20.4, 2.2, 1.0), Vector3(0, y + 10.2, -261.0), ENCRE)
	add_child(f.noeud())
	var t := _etiquette(self, "SIÈGE DE NORMA", 170, Vector3(0, y + 10.2, -260.4), Color(1.0, 0.95, 0.85))
	t.no_depth_test = false
