class_name Debut
extends Monde
## Le début du mode histoire. Deux films (films_histoire.gd) : le monde heureux, puis Odile qui trouve Ibrek à la décharge et le
## répare. Ensuite la cour de son atelier, où l'on apprend les commandes une par une, puis la route du hameau, où commence la
## première mission. La planche volante n'est pas là : elle se débloque après ce premier village (Interface._donne_planche).
##
## Pour ajouter une leçon : une valeur dans E, sa carte dans LECONS, ce qui la fait avancer dans _mesure().
## Les dialogues sont dans repliques.gd (histoire_…), la carte à l'écran dans lecon_vue.gd.

signal scene(nom: String, suite: Callable)  ## Un dialogue à jouer, puis ce qui vient après.
signal radio(qui: String, mine: String, texte: String)
signal tais_toi  ## La phrase en cours dans l'oreillette n'a plus lieu d'être.
signal film(recette: Callable, suite: Callable)
signal arrive  ## Au bout de la route : place au hameau.

enum E { FILMS, MARCHER, REGARDER, SAUTER, CASSER, CHARGER, FAUCHER, PIQUER, ROULER, SPRINTER, BORNE, ROUTE, FIN }

## Le titre, quoi faire, combien de fois (1 : une jauge qui se remplit), et ce que le doigt montre (voir LeconVue).
const LECONS := {
	E.MARCHER: ["MARCHER", "Pose le pouce à gauche et pousse où tu veux aller.", 1, "manche"],
	E.REGARDER: ["REGARDER", "Glisse un doigt à droite de l'écran pour tourner la tête.", 1, "vue"],
	E.SAUTER: ["SAUTER", "Touche SAUT.", 3, "saut"],
	E.CASSER: ["CASSER", "Va devant une caisse et touche CASSER.", 4, "casser"],
	E.CHARGER: ["COUP CHARGÉ", "Garde le doigt sur CASSER, puis lâche.", 2, "charger"],
	E.FAUCHER: ["FAUCHER", "Pose le doigt sur CASSER et glisse de côté. La base part, le reste tombe.", 2, "faucher"],
	E.PIQUER: ["ATTAQUE PIQUÉE", "Touche SAUT, puis CASSER pendant que tu es en l'air.", 2, "piquer"],
	E.ROULER: ["ROULADE", "Rouge au sol, danger ! Touche ROULADE avant que ça tombe.", 2, "roulade"],
	E.SPRINTER: ["SPRINT", "Touche SPRINT, et cours !", 1, "sprint"],
	E.BORNE: ["BORNE DE REMONTAGE", "Approche-toi de la borne : elle s'allume toute seule.", 1, "borne"],
}
## Ce qu'Odile dit au début de chaque leçon.
const MOTS := {
	E.MARCHER: ["content", "D'abord, les jambes. Fais un petit tour de la cour."],
	E.REGARDER: ["poli", "Maintenant, le cou. Regarde autour de toi. C'est beau, une décharge, non ?"],
	E.SAUTER: ["malin", "Les ressorts ! Saute. Je les ai pris dans un matelas."],
	E.CASSER: ["nerveux", "Tiens, le maillet de mon pépé. Ces caisses sont à NORMA. Donc… tu peux."],
	E.CHARGER: ["fier", "Plus tu attends, plus ça cogne. Compte jusqu'à deux. Tu sais compter jusqu'à deux ?"],
	E.FAUCHER: ["malin", "NORMA a oublié une cabane. Tape à la base, de côté, et écarte-toi."],
	E.PIQUER: ["extase", "Et maintenant, d'en haut ! Tu sautes, et tu tombes exprès."],
	E.ROULER: ["nerveux", "Ce qui est rouge au sol, ça va faire mal. Là, c'est des coussins. Après, non."],
	E.SPRINTER: ["content", "Maintenant, cours. Vite. Vers n'importe quoi."],
	E.BORNE: ["poli", "Dernière chose, et c'est la plus utile. Va voir la grosse clé qui vient d'arriver."],
}
const BRAVOS := ["BRAVO !", "PARFAIT !", "ÇA MARCHE !", "BIEN JOUÉ !", "QUELLE GRÂCE !"]
const DEPART := Vector2(0, 2)
const BORNE := Vector2(9, -8)  ## De remontage, au bord de la cour.
const BORNE_LECON := Vector2(-9, -20)  ## Celle qu'il apprend à allumer.
const ATELIER := Vector2(-19, -7)
const POSTE := Vector2(-8.5, -5.5)  ## D'où Odile regarde.
const PORTAIL := -38.5
const BOUT := -96.0  ## Le hameau commence derrière le virage.
const CHUTE_COUSSIN := 1.35
const RAYON_COUSSIN := 2.7

static var extrait := ""  ## Un dialogue à montrer seul, sans l'histoire autour (Interface.compare_images).

var etape := E.FILMS
var fait := 0.0  ## Où en est la leçon : de 0 à 1, ou combien de fois.
var bravo := 0.0  ## Au-dessus de zéro : elle est réussie, on souffle avant la suivante.
var mot := ""
var films: FilmsHistoire
var odile := Odile.new()
var horloge := Node3D.new()  ## Les aiguilles de la grande horloge de l'atelier.
var ouvert := false
var _attend := true
var _caisses: Array[Objet] = []
var _cabane: Batiment
var _portes: Array[Node3D] = []
var _panneau: Objet
var _lacet := 0.0
var _avant := {"sol": true, "touche": false, "ecrase": false}
var _coussin: Node3D
var _coussin_t := -1.6  ## Négatif : le suivant se prépare.
var _coussin_ou := Vector3.ZERO
var _roule_vu := false
var _coussin_dit := false


func _init() -> void:
	sol.free()
	sol = SolDebut.new()
	_magasin_dit = true
	_rng.seed = 11


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, camps] + herbes:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func places_reprises() -> Array:
	return []


func _terrain() -> void:
	_cretes(false)
	sol.route(-3.0, 3.0, PORTAIL + 6.0, -140.0, 0.05, Color(0.95, 0.82, 0.58))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	_mer(Color(0.3, 0.7, 0.95))


func _construit() -> void:
	sol.aplanit(ATELIER, Vector2(5.5, 6.5))
	sol.aplanit(FilmsDialogue.TABLE, Vector2(2.4, 3.4))
	sol.construit()
	_ordures()
	_pose_atelier()
	_pose_portail()
	for k in 26:  # Après la décharge, les arbres reviennent.
		var s := 1.0 if k % 2 else -1.0
		_objet("arbre" if k % 3 else "sapin", s * _rng.randf_range(8.0, 22.0), -66.0 - k * 2.2, _rng.randf() * TAU)
	for k in 8:
		_objet("cloture", (1.0 if k % 2 else -1.0) * 4.6, -70.0 - (k / 2) * 7.0, PI / 2)
	_panneau = _objet("agglo", 5.0, -91.0, -0.35)
	_panneau.ecris("mamie Josette", "Le hameau")
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	voisinage.monde = self
	add_child(voisinage)
	livraisons.monde = self
	for h in herbes:
		h.monde = self
		add_child(h)
	add_child(odile)
	_place_odile()
	heros.planche.verrouillee = true
	films = FilmsHistoire.new()
	films.monde = self
	add_child(films)


func au_sol(p: Vector2) -> Vector3:
	return Vector3(p.x, hauteur(p.x, p.y), p.y)


## Tout ce que NORMA jette parce que ça a encore une couleur.
func _ordures() -> void:
	var r := RandomNumberGenerator.new()
	r.seed = 4
	var lots := {}  ## Par carrés de 26 m : la caméra n'en dessine que ce qu'elle voit.
	for k in 520:
		var p := Vector2(r.randf_range(-50, 56), r.randf_range(14, -62))
		var dehors := (p - p.clamp(SolDebut.COUR.position, SolDebut.COUR.end)).length()
		if dehors < 1.6 or p.distance_to(SolDebut.TROUVAILLE) < 6.5 or (Vector2(p - ATELIER).abs() - Vector2(6.5, 7.5)).max(Vector2.ZERO).length() < 0.5 or (absf(p.x) < 6.5 and p.y < PORTAIL + 4.0) or _sur_la_piste(p):
			continue
		var cle := Vector2i(floori(p.x / 26.0), floori(p.y / 26.0))
		if not lots.has(cle):
			lots[cle] = Formes.new()
		var ou := Vector3(p.x, hauteur(p.x, p.y) + r.randf_range(-0.15, 0.35), p.y)
		dechet(lots[cle], r, Transform3D(Basis.from_euler(Vector3(r.randf_range(-0.7, 0.7), r.randf() * TAU, r.randf_range(-0.7, 0.7))).scaled(Vector3.ONE * r.randf_range(0.9, 1.7)), ou))
	for f: Formes in lots.values():
		add_child(f.noeud())
	for q: Array in [["citadine", 24.5, -10.0, 0.7, 0.3], ["tacot", 22.0, -31.0, 2.4, -0.4], ["fourgon", -20.0, -26.0, 0.5, 0.35], ["citadine", 5.0, 14.5, 1.4, 0.2]]:
		var n := MeshInstance3D.new()
		n.mesh = Modeles.maillage(q[0], Modeles.teinte(q[0]))
		n.position = au_sol(Vector2(q[1], q[2])) + Vector3.UP * 0.2
		n.rotation = Vector3(q[4], q[3], 0.3)
		add_child(n)


## Là où Odile le traîne sur la porte, et d'où la caméra les regarde passer.
static func _sur_la_piste(p: Vector2) -> bool:
	var sens := (ATELIER - SolDebut.TROUVAILLE).normalized()
	var d := p - SolDebut.TROUVAILLE
	var cote := d.cross(sens)
	return d.dot(sens) > 4.0 and cote > -9.0 and cote < 9.0 and p.x > 14.0


## Une saleté au hasard, posée par `t`.
static func dechet(f: Formes, r: RandomNumberGenerator, t: Transform3D) -> void:
	var c := Color.from_hsv(r.randf(), r.randf_range(0.55, 0.8), r.randf_range(0.85, 1.0))
	var met := func(m: PrimitiveMesh, p: Vector3, coul: Color, rot := Vector3.ZERO) -> void:
		f.ajoute(m, t * Transform3D(Basis.from_euler(rot), p), coul)
	var boite := func(x: float, y: float, z: float) -> BoxMesh:
		var m := BoxMesh.new()
		m.size = Vector3(x, y, z)
		return m
	var rond := func(bas: float, haut: float, h: float, cotes := 9) -> CylinderMesh:
		var m := CylinderMesh.new()
		m.bottom_radius = bas
		m.top_radius = haut
		m.height = h
		m.radial_segments = cotes
		m.rings = 0
		return m
	match r.randi() % 9:
		0:  # Un pneu.
			met.call(rond.call(0.62, 0.62, 0.36, 12), Vector3(0, 0.2, 0), Color(0.2, 0.18, 0.26))
			met.call(rond.call(0.32, 0.32, 0.38, 10), Vector3(0, 0.2, 0), c)
		1:  # Une armoire.
			met.call(boite.call(1.1, 1.9, 0.7), Vector3(0, 0.7, 0), c)
			met.call(boite.call(0.06, 1.7, 0.06), Vector3(0, 0.7, 0.36), c.darkened(0.45))
		2:  # Un tonneau.
			met.call(rond.call(0.42, 0.42, 1.1), Vector3(0, 0.5, 0), c)
			for y: float in [0.25, 0.75]:
				met.call(rond.call(0.46, 0.46, 0.1), Vector3(0, y, 0), c.darkened(0.35))
		3:  # Un frigo.
			met.call(boite.call(0.85, 1.7, 0.8), Vector3(0, 0.7, 0), c.lightened(0.55))
			met.call(boite.call(0.08, 0.5, 0.1), Vector3(0.3, 1.0, 0.42), Color(0.4, 0.4, 0.5))
		4:  # Un fauteuil.
			met.call(boite.call(1.2, 0.5, 1.0), Vector3(0, 0.3, 0), c)
			met.call(boite.call(1.2, 1.0, 0.3), Vector3(0, 0.8, -0.4), c.darkened(0.1))
			for x: float in [-0.6, 0.6]:
				met.call(boite.call(0.25, 0.75, 1.0), Vector3(x, 0.45, 0), c.lightened(0.15))
		5:  # Une horloge arrêtée.
			met.call(rond.call(0.6, 0.6, 0.25, 14), Vector3(0, 0.4, 0), c, Vector3(PI / 2, 0, 0))
			met.call(rond.call(0.48, 0.48, 0.27, 14), Vector3(0, 0.4, 0.02), Color(1.0, 0.96, 0.86), Vector3(PI / 2, 0, 0))
			met.call(boite.call(0.06, 0.36, 0.05), Vector3(0, 0.53, 0.17), Color(0.14, 0.1, 0.2))
		6:  # Un lampadaire de salon.
			met.call(rond.call(0.05, 0.05, 1.8, 6), Vector3(0, 0.8, 0), Color(0.85, 0.65, 0.3))
			met.call(rond.call(0.55, 0.3, 0.55), Vector3(0, 1.75, 0), c)
		7:  # Un ballon.
			var b := SphereMesh.new()
			b.radius = 0.5
			b.height = 1.0
			b.radial_segments = 10
			b.rings = 5
			met.call(b, Vector3(0, 0.35, 0), c)
		_:  # Des caisses à la couleur interdite.
			met.call(boite.call(0.9, 0.7, 0.8), Vector3(0, 0.3, 0), c)
			met.call(boite.call(0.6, 0.5, 0.6), Vector3(0.15, 0.9, 0.05), Color.from_hsv(fposmod(c.h + 0.3, 1.0), 0.65, 0.95), Vector3(0, 0.5, 0))


## Trois murs de tôle, un toit de traviole, les outils de pépé et des horloges partout. Ouvert vers la cour (+x).
func _pose_atelier() -> void:
	var n := Node3D.new()
	n.position = au_sol(ATELIER)
	add_child(n)
	var bois := Color(0.72, 0.46, 0.28)
	var bleu := Color(0.3, 0.68, 0.74)
	var rouge := Color(0.94, 0.42, 0.32)
	var jaune := Color(1.0, 0.8, 0.34)
	var f := Formes.new()
	f.boite(Vector3(8.6, 0.24, 11.0), Vector3(0, 0.08, 0), bois.darkened(0.2))
	for k in 7:  # Des planches de toutes les couleurs, récupérées à côté.
		var z := -4.7 + k * 1.57
		f.boite(Vector3(0.22, 4.3, 1.5), Vector3(-4.1, 2.2, z), [bleu, jaune, rouge, bleu.lightened(0.25), bois, rouge.lightened(0.2), jaune.darkened(0.12)][k])
	for s: float in [-1.0, 1.0]:
		for k in 5:
			f.boite(Vector3(1.55, 3.9 - 0.1 * k, 0.22), Vector3(-3.3 + k * 1.6, 2.0, 5.4 * s), [jaune, bleu, bois, rouge, bleu.lightened(0.2)][(k + int(s > 0.0) * 2) % 5])
		f.cylindre(0.16, 0.13, 4.2, Vector3(4.0, 2.1, 5.2 * s), bois.darkened(0.3), Vector3.ZERO, 7)
	for k in 6:  # Le toit laisse passer le jour, et la caméra.
		f.boite(Vector3(1.0, 0.16, 11.8), Vector3(-3.9 + k * 0.92, 4.5 - 0.05 * k, 0), Color(0.86, 0.5, 0.42) if k % 2 else Color(0.95, 0.62, 0.46), Vector3(0, 0, -0.06))
	# L'établi et ses horloges.
	f.boite(Vector3(1.0, 0.14, 7.4), Vector3(-3.4, 1.15, 0.4), bois.lightened(0.12))
	for z: float in [-3.0, 0.4, 3.8]:
		f.boite(Vector3(0.8, 1.1, 0.16), Vector3(-3.4, 0.6, z), bois.darkened(0.15))
	for h: Array in [[-3.5, 3.0, 0.5, rouge], [-1.7, 2.6, 0.36, bleu], [0.1, 3.1, 0.62, jaune], [2.0, 2.7, 0.4, bleu.lightened(0.3)], [3.7, 3.1, 0.48, rouge.lightened(0.2)]]:
		f.lisse().cylindre(h[2], h[2], 0.2, Vector3(-3.92, h[1], h[0]), h[3], Vector3(0, 0, PI / 2), 12).cylindre(h[2] * 0.8, h[2] * 0.8, 0.24, Vector3(-3.92, h[1], h[0]), Color(1.0, 0.97, 0.88), Vector3(0, 0, PI / 2), 12).lisse(false)
		if h[3] == jaune:  # La grande : ses aiguilles tournent pour de bon, le jour où elle repart.
			horloge.position = Vector3(-3.78, h[1], h[0])
			for q: Array in [[0.62, 0.07], [0.42, 0.1]]:
				var pivot := Node3D.new()
				pivot.add_child(Formes.new().boite(Vector3(0.05, h[2] * q[0], q[1]), Vector3(0, h[2] * q[0] * 0.42, 0), Color(0.14, 0.1, 0.2)).noeud())
				pivot.rotation.x = -TAU * (0.2 if horloge.get_child_count() == 0 else 0.6)  # Sept heures douze.
				horloge.add_child(pivot)
			continue
		for q: Array in [[0.62, 0.07, h[0] * 1.7], [0.42, 0.1, h[0] * 2.9 + 1.0]]:  # Arrêtées une par une, chacune à son heure.
			f.boite(Vector3(0.05, h[2] * q[0], q[1]), Vector3(-3.78, h[1] + cos(q[2]) * h[2] * q[0] * 0.42, h[0] + sin(q[2]) * h[2] * q[0] * 0.42), Color(0.14, 0.1, 0.2), Vector3(q[2], 0, 0))
	for k in 5:  # Des bricoles.
		f.boite(Vector3(0.3, 0.24 + 0.1 * (k % 3), 0.34), Vector3(-3.4, 1.36, -2.8 + k * 1.35), Color.from_hsv(k * 0.21, 0.6, 0.95))
	# La table, au milieu : c'est là qu'il sera réparé.
	f.boite(Vector3(1.7, 0.16, 3.2), Vector3(0, 0.95, 0), bois.lightened(0.05))
	for x: float in [-0.65, 0.65]:
		for z: float in [-1.35, 1.35]:
			f.boite(Vector3(0.18, 0.9, 0.18), Vector3(x, 0.5, z), bois.darkened(0.25))
	f.cylindre(0.03, 0.03, 1.4, Vector3(-0.2, 3.7, 0), Color(0.2, 0.18, 0.28), Vector3.ZERO, 5)  # La lampe.
	f.cylindre(0.55, 0.16, 0.36, Vector3(-0.2, 2.95, 0), jaune, Vector3.ZERO, 12)
	f.boule(Vector3(0.18, 0.18, 0.18), Vector3(-0.2, 2.76, 0), Color(1.0, 0.98, 0.82), 8, 5)
	n.add_child(f.noeud())
	n.add_child(horloge)
	var l := Label3D.new()
	l.text = "ATELIER"
	l.font = load("res://polices/Bangers.ttf")
	l.font_size = 150
	l.outline_size = 34
	l.modulate = jaune
	l.outline_modulate = Color(0.1, 0.07, 0.17)
	l.pixel_size = 0.011
	l.position = Vector3(1.7, 5.4, 0)
	l.rotation.y = PI / 2
	n.add_child(l)
	var corps := StaticBody3D.new()  # On n'y entre pas : la cour suffit, et la caméra n'aime pas les cabanes.
	corps.collision_layer = 1
	corps.collision_mask = 0
	var c := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(8.6, 5.0, 11.2)
	c.shape = b
	c.position.y = 2.5
	corps.add_child(c)
	n.add_child(corps)


## L'horloge de pépé se remet en marche en même temps qu'Ibrek. Personne ne sait pourquoi.
func horloge_repart() -> void:
	if horloge.has_meta("marche"):
		return
	horloge.set_meta("marche", true)
	for k in 2:
		var p: Node3D = horloge.get_child(k)
		var tw := p.create_tween().set_loops()
		tw.tween_property(p, "rotation:x", -TAU / (60.0 if k == 0 else 720.0), 0.12).as_relative().set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.tween_interval(0.88)


func _pose_portail() -> void:
	var bois := Color(0.62, 0.4, 0.3)
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		f.cylindre(0.34, 0.28, 4.6, Vector3(4.4 * s, 2.2, 0), bois, Vector3.ZERO, 8)
		for k in 5:
			f.boite(Vector3(0.34, 2.3 + 0.35 * (k % 2), 0.2), Vector3((5.3 + k * 0.62) * s, 1.1, 0), Color.from_hsv(0.08 + k * 0.17, 0.55, 0.95))
	f.boite(Vector3(9.8, 0.5, 0.42), Vector3(0, 4.5, 0), bois.lightened(0.1))
	var n := f.noeud()
	n.position = au_sol(Vector2(0, PORTAIL))
	add_child(n)
	for s: float in [-1.0, 1.0]:
		var porte := Node3D.new()
		var g := Formes.new()
		for k in 6:
			g.boite(Vector3(0.6, 2.5, 0.14), Vector3(-s * (0.35 + k * 0.68), 1.4, 0), [Color(0.95, 0.5, 0.36), Color(1.0, 0.8, 0.36), Color(0.36, 0.72, 0.76)][(k + int(s > 0.0)) % 3])
		for y: float in [0.7, 2.1]:
			g.boite(Vector3(4.1, 0.22, 0.2), Vector3(-s * 2.05, y, 0.08), bois)
		porte.add_child(g.noeud())
		porte.position = Vector3(4.15 * s, 0, 0)
		n.add_child(porte)
		_portes.append(porte)


func _ouvre_portail(vite := false) -> void:
	if ouvert:
		return
	ouvert = true
	for k in 2:
		var a := (1.0 if k == 0 else -1.0) * 1.9
		if vite:
			_portes[k].rotation.y = a
		else:
			create_tween().tween_property(_portes[k], "rotation:y", a, 1.1).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if not vite:
		Jeu.son("casse", -8.0, 0.6)


func _place_odile() -> void:
	odile.position = au_sol(POSTE)
	odile.marche = 0.0


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func jouable(p: Vector3) -> Vector3:
	var c := SolDebut.COUR
	if p.z < PORTAIL + 2.2 and ouvert:
		return Vector3(clampf(p.x, -4.0, 4.0) if p.z > -60.0 else clampf(p.x, -7.0, 7.0), p.y, maxf(p.z, BOUT - 2.0))
	return Vector3(clampf(p.x, c.position.x, c.end.x), p.y, clampf(p.z, PORTAIL + 1.2, c.end.y - 1.0))


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


# --- Partie ---------------------------------------------------------------------

func commence(_niveau_depart := 1) -> void:
	partie = -5
	histoire = true
	heros.position = au_sol(BORNE)  # La borne se pose là où il est : pas dans les pieds de la caméra.
	super(1)
	heros.position = au_sol(DEPART) + Vector3.UP * 0.1
	heros.mains_vides = true  # Le maillet, Odile le lui donnera.
	if extrait != "":  # Il reste « en scène » : rien n'est gardé, rien ne commence.
		heros.tourne_vers(Vector3.FORWARD)
		camera.debut()
		return
	film.emit(films.monde_heureux, func() -> void:
		film.emit(films.trouvaille, func() -> void:
			heros.position = au_sol(DEPART) + Vector3.UP * 0.1
			heros.tourne_vers(Vector3.FORWARD)
			camera.debut()
			_place_odile()
			_joue("histoire_reveil", func() -> void: _passe(E.MARCHER))))


func _joue(nom: String, suite: Callable) -> void:
	_attend = true
	scene.emit(nom, func() -> void:
		_attend = false
		suite.call())


## La leçon en cours, ou rien.
func lecon() -> Array:
	return LECONS.get(etape, []) if not _attend else []


func grande_quete() -> Dictionary:
	return {"nom": "Réparé !", "resume": "Odile t'a trouvé à la décharge. Elle vérifie que tout marche.", "etapes": [
		["Essaie tes bras, tes jambes et le reste dans la cour", etape >= E.ROUTE],
		["Suis la route jusqu'au hameau de mamie Josette", etape >= E.FIN]]}


func _passe(e: E) -> void:
	_attend = false
	etape = e
	fait = 0.0
	bravo = 0.0
	sauvegarde.demande()
	heros.mains_vides = e < E.CASSER
	if not heros.mains_vides:
		heros._prise.visible = true
	_lacet = camera.lacet
	if MOTS.has(e):  # Odile suit le rythme : ce qu'elle disait de la leçon d'avant n'a plus d'intérêt.
		tais_toi.emit()
		radio.emit("odile", MOTS[e][0], MOTS[e][1])
	match e:
		E.CASSER:
			Jeu.son("pret", -4.0)
			_livre_caisses(4)
		E.CHARGER:
			_livre_caisses(5)
		E.FAUCHER:
			_livre_cabane()
		E.ROULER:
			_coussin_t = -2.2
		E.BORNE:
			_livre_borne()
		E.ROUTE:
			_ouvre_portail()
			radio.emit("odile", "content", "Suis la route, tout droit. Je te parle dans l'oreillette. Enfin, dans ce qu'il en reste.")
	_maj_objectif()


## Le bouton « Passer » de la carte : tout droit à la quête.
func passe_tout() -> void:
	if etape < E.ROUTE and not _attend:
		_quete()


func _quete() -> void:
	bravo = 0.0
	_retire_coussin()
	_joue("histoire_quete", func() -> void: _passe(E.ROUTE))


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = _panneau if etape == E.ROUTE else (reprises.points[_borne()].noeud if etape == E.BORNE else null)
	var t := "Suis la route jusqu'au hameau de mamie Josette" if etape == E.ROUTE else ""  # Pendant les leçons, la carte suffit.
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


func hauteur_cible() -> float:
	return 6.4 if etape == E.BORNE else 4.0


## Rien ne tombe du ciel ici, à part des coussins.
func _envoie_renfort() -> void:
	pass


## On apprend, on ne grandit pas encore : la première mission commence au niveau 1.
func gagne_xp(_n: int) -> void:
	pass


# --- Les leçons ------------------------------------------------------------------

func _physics_process(dt: float) -> void:
	_regarde_heros(dt)
	if _attend or heros.fige or heros.sieste > 0.0 or not en_jeu:
		return
	if etape == E.ROUTE:
		if heros.position.z < BOUT + 2.5:
			etape = E.FIN
			_attend = true
			arrive.emit()
		return
	if not LECONS.has(etape):
		return
	if bravo > 0.0:
		bravo -= dt
		if bravo <= 0.0:
			if etape == E.BORNE:  # À quoi elle sert : le ressort à plat, et ce qu'on garde.
				_joue("histoire_borne", _quete)
			else:
				_passe((etape + 1) as E)
		_retiens()
		return
	var avant_ := fait
	_mesure(dt)
	_retiens()
	var but: int = LECONS[etape][2]
	if fait >= but:
		fait = but
		bravo = 1.5
		mot = BRAVOS[(etape * 3) % BRAVOS.size()]
		_retire_coussin()
		odile.sursaute()
		Jeu.son("niveau", -5.0, 1.25)
		Jeu.vibre(35)
	elif but > 1 and int(fait) > int(avant_):
		Jeu.son("ting", -3.0, 0.9 + 0.12 * fait)


## Ce qui fait avancer la leçon en cours.
func _mesure(dt: float) -> void:
	var h := heros
	match etape:
		E.MARCHER:
			fait += Vector2(h.velocity.x, h.velocity.z).length() * dt / 16.0
		E.REGARDER:
			if camera._sans_toucher < 0.12:  # Seulement quand c'est le doigt qui tourne la vue.
				fait += absf(angle_difference(_lacet, camera.lacet)) / 2.6
			_lacet = camera.lacet
		E.SAUTER:
			if _avant.sol and not h._au_sol and h.velocity.y > 3.0:
				fait += 1.0
		E.CASSER:
			fait = _caisses.filter(func(o: Variant) -> bool: return not is_instance_valid(o) or o._parti).size()
		E.CHARGER:
			if h._touche and not _avant.touche and h._puissante:
				fait += 1.0
		E.FAUCHER:
			if h._touche and not _avant.touche and h._fauche != 0:
				fait += 1.0
		E.PIQUER:
			if _avant.ecrase and not h._ecrase and h._au_sol:
				fait += 1.0
		E.ROULER:
			_lance_coussin(dt)
		E.SPRINTER:
			if h.sprint > 0.6 and Vector2(h.velocity.x, h.velocity.z).length() > 4.0:
				fait += dt / 1.8
		E.BORNE:
			fait = 1.0 if reprises.actif == _borne() else 0.0


func _retiens() -> void:
	_avant = {"sol": heros._au_sol, "touche": heros._touche, "ecrase": heros._ecrase}


func _regarde_heros(dt: float) -> void:
	if _attend:  # Dans les films, elle a autre chose à faire.
		return
	var d := heros.position - odile.position
	odile.rotation.y = lerp_angle(odile.rotation.y, atan2(-d.x, -d.z), minf(1.0, dt * 4.0))


func _livre_caisses(n: int) -> void:
	_caisses.clear()
	for k in n:
		var a := (k - (n - 1) * 0.5) * (0.5 if n < 5 else 0.42)
		var p := Vector2(2.0 + sin(a) * 9.0, -9.0 - cos(a) * 7.0)
		var o := _objet("caisse", p.x, p.y, _rng.randf() * TAU)
		_caisses.append(o)
		var bas := o.position.y
		o.position.y = bas + 16.0
		var tw := o.create_tween()
		tw.tween_interval(0.12 * k)
		tw.tween_property(o, "position:y", bas, 0.65).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(func() -> void:
			destruction.poussiere(o.position + Vector3.UP * 0.3, 1.4, Color(0.85, 0.78, 0.65))
			Jeu.son("boum", -14.0, 1.7))


## Le rang de la borne de la leçon, ou -1.
func _borne() -> int:
	for k in reprises.points.size():
		if reprises.points[k].nom == "la cour d'Odile":
			return k
	return -1


## Elle tombe du ciel, éteinte (Reprises la repose au sol). Après « Continuer », elle est déjà là.
func _livre_borne() -> void:
	Jeu.scenes_vues["borne"] = true  # Il aura l'explication complète.
	if _borne() >= 0:
		return
	var n: Node3D = reprises.points[reprises.ajoute(au_sol(BORNE_LECON), "la cour d'Odile", false)].noeud
	n.position.y += 12.0
	var tw := n.create_tween()
	tw.tween_interval(1.0)
	tw.tween_callback(func() -> void:
		destruction.poussiere(n.position + Vector3.UP * 0.2, 2.2, Color(0.85, 0.78, 0.65))
		secousse(n.position, 0.35)
		Jeu.son("boum", -6.0, 1.1))


func _livre_cabane() -> void:
	var p := Vector2(3.0, -23.0)
	_cabane = Batiment.new()
	_cabane.monde = self
	_cabane.nom = "la cabane oubliée"
	_cabane.position = au_sol(p)
	add_child(_cabane)
	_cabane.genere(3, 3, 6, Batiment.Mat.BOIS, Color(0.72, 0.74, 0.8), Color(0.88, 0.2, 0.2), false, _rng)
	_cabane.finalise()
	batiments.append(_cabane)
	for k in 8:
		var a := k * TAU / 8.0
		destruction.poussiere(_cabane.position + Vector3(cos(a), 0.1, sin(a)) * 3.2, 1.9, Color(0.85, 0.8, 0.7))
	secousse(_cabane.position, 0.45)
	Jeu.son("boum", -3.0, 0.9)


## Un rond rouge le suit, s'arrête, se remplit, et un gros coussin tombe dessus. Il ne fait pas mal, il apprend le rouge.
func _lance_coussin(dt: float) -> void:
	_coussin_t += dt
	if _coussin_t < 0.0:
		_coussin_ou = au_sol(Vector2(heros.position.x, heros.position.z))
		_roule_vu = false
		return
	zones.disque("coussin", _coussin_ou + Vector3.UP * 0.1, RAYON_COUSSIN, Zones.DANGER, clampf(_coussin_t / CHUTE_COUSSIN, 0.0, 1.0))
	if _coussin == null:
		_coussin = Formes.new().lisse().boule(Vector3(2.1, 0.75, 2.1), Vector3(0, 0.7, 0), Color(1.0, 0.62, 0.76), 14, 8) \
			.boule(Vector3(0.24, 0.16, 0.24), Vector3(0, 1.42, 0), Color(1.0, 0.86, 0.4), 8, 5).noeud()
		add_child(_coussin)
		Jeu.son("alarme", -12.0, 1.3)
	_coussin.position = _coussin_ou + Vector3.UP * 26.0 * (1.0 - pow(clampf(_coussin_t / CHUTE_COUSSIN, 0.0, 1.0), 2.0))
	_roule_vu = _roule_vu or heros._roule >= 0.0
	if _coussin_t < CHUTE_COUSSIN:
		return
	var d := heros.position - _coussin_ou
	var touche := Vector2(d.x, d.z).length() < RAYON_COUSSIN - 0.3 and not heros.intouchable()
	for k in 8:
		var a := k * TAU / 8.0
		destruction.poussiere(_coussin_ou + Vector3(cos(a), 0.15, sin(a)) * 2.0, 1.2, Color(1.0, 0.86, 0.92))
	Jeu.son("boum", -6.0, 1.5)
	secousse(_coussin_ou, 0.25)
	if touche:
		heros._tassement = 0.6
		destruction.texte(heros.position + Vector3.UP * 3.0, "POUF !", Color(1.0, 0.7, 0.85), 1.2)
		if not _coussin_dit:
			_coussin_dit = true
			radio.emit("odile", "mort", "En plein dessus. Dès que tu vois du rouge sous tes pieds, ROULADE !")
	elif _roule_vu:
		fait += 1.0
		destruction.texte(heros.position + Vector3.UP * 3.0, "ESQUIVÉ !", Color(0.6, 0.95, 1.0), 1.2)
	else:
		radio.emit("odile", "malin", "Raté ! Mais essaie avec ROULADE : c'est bien plus rapide.")
	var vieux := _coussin
	_coussin = null
	_coussin_t = -1.7
	var tw := vieux.create_tween()
	tw.tween_property(vieux, "scale", Vector3(1.35, 0.5, 1.35), 0.09)
	tw.tween_property(vieux, "scale", Vector3.ONE, 0.35).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(vieux, "scale", Vector3.ONE * 0.01, 0.25)
	tw.tween_callback(vieux.queue_free)


func _retire_coussin() -> void:
	if _coussin:
		_coussin.queue_free()
		_coussin = null


# --- Sauvegarde ------------------------------------------------------------------

## Pas de photo pendant un film ou un dialogue : chaque leçon se garde à son début.
func sauvable() -> bool:
	return not _attend and etape > E.FILMS and etape < E.FIN


func sauve() -> Dictionary:
	var d := super()
	d.debut = etape
	d.debut_borne = true
	return d


func charge(d: Dictionary) -> void:
	super(d)
	horloge_repart()
	var e: int = d.debut
	if not d.has("debut_borne") and e >= E.BORNE:  # Une partie d'avant la leçon de la borne : tout était décalé d'un rang.
		e += 1
	if e >= E.ROUTE:
		_ouvre_portail(true)
	_passe(e as E)
