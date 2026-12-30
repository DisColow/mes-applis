class_name VillageChutt
extends Monde
## Chutt, le village où l'on chuchote. NORMA y écoute tout avec une oreille géante, que les gens prennent pour un
## monstre endormi. On y casse sans bruit, la masse dans un oreiller, ou fort, mais pendant la cloche. Trop de bruit,
## et l'Oreille mange la couleur d'une maison. À la fin, tout s'inverse : c'est le vacarme qui la rend sourde.
## Les dialogues sont dans repliques.gd (chutt_…).

signal scene(nom: String, suite: Callable)  ## Un dialogue à jouer, puis ce qui vient après.
signal radio(qui: String, mine: String, texte: String)
signal village_sauve

enum E { ARRIVEE, CORNETS, CENTRAUX, HORLOGE, BUTTE, OREILLE, CHUTE, PORTRAIT, FIN }

const NIVEAU := 12  ## Avec la masse, comme à la sortie de la première mission.
const CLE := "chutt"  ## Dans Jeu.cles : le village est sauvé, gardé d'une partie à l'autre.
const NORD := -128.0
const COTE := 45.0
const BRUIT_MAX := 100.0
const BRUIT_COUP := 17.0  ## Un coup dans l'oreiller.
const BRUIT_POUVOIR := 45.0
const BRUIT_CHUTE := 28.0  ## Un pan de bâtiment qui part.
const CALME := 9.0  ## Ce que le silence efface par seconde.
const CLOCHE_TOUS := 12.0
const CLOCHE_DURE := 4.0  ## Pendant ce temps-là, rien ne s'entend.
const PLACE_HORLOGE := Vector2(-7.4, -34.0)
const PLACE_PORTRAIT := Vector2(9.0, -92.0)
const PLACES_CORNETS := [Vector2(6.8, -13), Vector2(-7.2, -23), Vector2(7.2, -41), Vector2(-6.8, -53)]
const GENS := [[-6.0, -5.0, [Color("5a7fd0"), Color("f2b632")]], [6.2, -24.0, [Color("3d9a7c"), Color("d98ad0")]], [-6.4, -45.0, [Color("8a4fb5"), Color("6ec4e8")]], [5.8, -55.0, [Color("d8863a"), Color("4c66b0")]]]
const GRIS_TOIT := Color(0.6, 0.61, 0.66)
const ROUGE := Color(0.95, 0.24, 0.22)
const EXCUSES := ["J'ai éternué.", "Mon bras avait un truc à faire.", "Lui a triché. Lui pas de figure."]

var etape := E.ARRIVEE
var bruit := 0.0  ## De 0 à 100 : la discrétion, puis le vacarme pendant le combat.
var libre := false  ## Le village a retrouvé sa voix.
var reveils := 0
var oreille := Oreille.new()
var cornets: Array[Cornet] = []
var centraux: Array[Batiment] = []
var maisons: Array[Batiment] = []
var clocher: Batiment
var cloche_t := 5.0  ## Avant la prochaine volée.
var cloche := 0.0  ## Ce qu'il reste de la volée en cours.
var rates := 0
var poules := Poules.new()
var _dongs := 0
var _attend := false
var _bruit_t := 9.0  ## Depuis le dernier bruit.
var _repos := 0.0
var _sommeil := 0.0  ## Après un réveil, elle se rendort un moment.
var _pouvoir_vu := -1
var _origine := {}  ## Bâtiment -> ses couleurs à la construction.
var _mangees: Array[Batiment] = []
var _toits := {}  ## Bâtiment -> indices des tuiles.
var _oreiller: MeshInstance3D
var _balancier := Node3D.new()
var _clochette := Node3D.new()
var _portrait := Node3D.new()
var _reperes := {}  ## Points à montrer par la flèche.
var _rouges: Array[Node3D] = []  ## Ce qui ne revient qu'avec le rouge.
var _ternes: Array[Node3D] = []
var _temps := 0.0
var _conseil := false
var _portrait_tombe := false


func _init() -> void:
	zone = "chutt"
	sol.free()
	sol = SolChutt.new()
	_magasin_dit = true
	_rng.seed = 5


func _exit_tree() -> void:
	super()
	Jeu.regle_sourdine(0.0)
	for n: Node in [plaine, montagne, livraisons, passages, barrages]:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _terrain() -> void:
	plan = Carte.pour("chutt")
	_eaux()
	if not plan.vide() or Carte.edition:
		sol.prend(plan)
	_cretes(false)
	sol.route(-3.2, 3.2, 20.0, -62.0, 0.04, Color(0.93, 0.8, 0.6))
	sol.route(-20.0, 20.0, -27.8, -32.2, 0.045, Color(0.93, 0.8, 0.6))
	sol.route(-2.2, 2.2, -62.0, -92.0, 0.04, Color(0.8, 0.72, 0.62))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	_mer(Color(0.3, 0.7, 0.95))


func _construit() -> void:
	_fixe = false  # Les maisons et le décor se retouchent dans l'éditeur. Ce qui sert à l'histoire, non.
	var murs := [Color(0.72, 0.84, 0.98), Color(1.0, 0.9, 0.62), Color(0.76, 0.94, 0.8), Color(0.9, 0.8, 0.98)]
	for k in 8:
		var s := -1.0 if k % 2 == 0 else 1.0
		var loin := (k / 2) % 2 == 1
		var b := _batiment(s * (22.0 if loin else 14.0), -9.0 - (k / 2) * 14.0, 5, 5, 2 + int(loin), Batiment.Mat.BRIQUE if loin else Batiment.Mat.BOIS, murs[(k + k / 4) % 4], GRIS_TOIT, true)
		maisons.append(b)
		_emballe(b)
	_fixe = true
	clocher = _batiment(12.5, -58.0, 3, 3, 6, Batiment.Mat.BRIQUE, Color(1.0, 0.95, 0.84), GRIS_TOIT, false)
	maisons.append(clocher)
	for b in maisons:
		b.camp = Casse.Camp.VILLAGE
		_origine[b] = b.couleurs.duplicate()
		var t := {}
		for i in b.total:
			if Batiment.est_toit(b.genres[i]) or (b == clocher and b.cases[i].y >= 6):
				t[i] = true
		_toits[b] = t
	_pose_cloche()
	for x: float in [-16.0, 16.0]:
		var b := _batiment(x, -76.0, 4, 4, 3, Batiment.Mat.BRIQUE, Color(0.55, 0.58, 0.76), Color(0.34, 0.36, 0.5), false, 0, "le central d'écoute")
		centraux.append(b)
		_enseigne(b, "ÉCOUTES\nParlez, on note")
	var y := sol.aplanit(SolChutt.BUTTE, Vector2(5, 5))
	sol.aplanit(PLACE_PORTRAIT, Vector2(2.5, 2.5))
	_fixe = false
	_decor()
	_pose_ajouts(["batiment", "metier"])
	_recouche()
	_fixe = true
	sol.construit()
	add_child(eau)
	eau.construit()
	oreille.village = self
	oreille.position = Vector3(SolChutt.BUTTE.x, y, SolChutt.BUTTE.y)
	oreille.tombee.connect(_sur_chute)
	add_child(oreille)
	for p: Vector2 in PLACES_CORNETS:
		var c := Cornet.new()
		c.position = _au_sol(p)
		add_child(c)
		cornets.append(c)
	_pose_horloge()
	_pose_portrait()
	for h in herbes:
		h.monde = self
		add_child(h)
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
	_installe_habitants()
	_pose_ajouts(["objet", "ennemi", "decoupe"])
	_fixe = true
	poules.monde = self
	add_child(poules)
	_pose_rouges()
	destruction.chuchote = true


func _au_sol(p: Vector2) -> Vector3:
	return Vector3(p.x, hauteur(p.x, p.y), p.y)


## Une couverture sur la porte, ficelée : ici, même les portes se taisent.
func _emballe(b: Batiment) -> void:
	var c: Color = [Color(0.55, 0.7, 0.95), Color(0.98, 0.8, 0.45), Color(0.7, 0.6, 0.9), Color(0.5, 0.8, 0.68)][maisons.size() % 4]
	var z := b.taille.z * 0.5 * Batiment.T
	var f := Formes.new().boite(Vector3(1.75, 2.1, 0.34), Vector3(0, 1.05, z + 0.16), c)
	for i in 3:
		for j in 3:
			f.boite(Vector3(0.5, 0.6, 0.1), Vector3((i - 1) * 0.55, 0.42 + j * 0.66, z + 0.35), c.lightened(0.22) if (i + j) % 2 else c.darkened(0.12))
	for h: float in [0.6, 1.55]:
		f.boite(Vector3(1.85, 0.09, 0.44), Vector3(0, h, z + 0.2), Color(0.95, 0.88, 0.7))
	f.boule(Vector3(0.6, 0.22, 0.4), Vector3(1.6, 0.2, z + 0.6), Color(0.98, 0.97, 1.0), 8, 5)  # Un coussin pour poser les pieds.
	var n := f.noeud()
	n.set_meta("porte", true)
	b.add_child(n)


func _enseigne(b: Batiment, t: String) -> void:
	var l := Label3D.new()
	l.text = t
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 64
	l.outline_size = 18
	l.outline_modulate = Color(0.1, 0.08, 0.16)
	l.pixel_size = 0.0105
	l.position = Vector3(0, 3.5, b.taille.z * 0.5 * Batiment.T + 0.25)
	l.set_meta("porte", true)
	b.add_child(l)


func _pose_cloche() -> void:
	var haut := clocher.position + Vector3.UP * 7.0 * Batiment.T
	var bois := Color(0.55, 0.36, 0.24)
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.3, 3.0, 0.3), Vector3(1.7 * s, 0.6, 0), bois)
	f.boite(Vector3(4.0, 0.34, 0.4), Vector3(0, 2.1, 0), bois)
	var n := f.noeud()
	n.position = haut
	add_child(n)
	_clochette.position = haut + Vector3.UP * 2.0
	add_child(_clochette)
	var or_ := Color(1.0, 0.78, 0.28)
	_clochette.add_child(Formes.new().lisse().cylindre(1.05, 0.55, 1.35, Vector3(0, -0.95, 0), or_, Vector3.ZERO, 16).cylindre(1.22, 1.08, 0.24, Vector3(0, -1.7, 0), or_.darkened(0.12), Vector3.ZERO, 16) \
		.boule(Vector3(0.56, 0.4, 0.56), Vector3(0, -0.3, 0), or_, 12, 7).boule(Vector3.ONE * 0.26, Vector3(0, -1.95, 0), bois, 8, 6).noeud())
	_clochette.set_meta("socle", n)


## La petite horloge que pépé a réparée. Son balancier et le cœur d'Ibrek battent ensemble.
func _pose_horloge() -> void:
	var bois := Color(0.62, 0.38, 0.24)
	var n := Formes.new().boite(Vector3(1.3, 0.4, 0.9), Vector3(0, 0.2, 0), bois.darkened(0.15)).boite(Vector3(0.95, 2.0, 0.7), Vector3(0, 1.3, 0), bois) \
		.boite(Vector3(0.68, 1.45, 0.08), Vector3(0, 1.25, 0.34), Color(0.24, 0.16, 0.22)).boite(Vector3(1.35, 1.2, 0.85), Vector3(0, 2.75, 0), bois) \
		.boite(Vector3(1.6, 0.2, 1.05), Vector3(0, 3.42, 0), bois.darkened(0.2)) \
		.cylindre(0.5, 0.5, 0.1, Vector3(0, 2.78, 0.44), Color(1.0, 0.96, 0.86), Vector3(PI / 2, 0, 0), 16) \
		.boite(Vector3(0.07, 0.4, 0.06), Vector3(0, 2.93, 0.52), Color(0.1, 0.07, 0.17)).boite(Vector3(0.3, 0.07, 0.06), Vector3(0.12, 2.78, 0.52), Color(0.1, 0.07, 0.17)).noeud()
	n.position = _au_sol(PLACE_HORLOGE)
	n.rotation.y = 1.1
	add_child(n)
	_balancier.position = Vector3(0, 1.9, 0.42)
	_balancier.add_child(Formes.new().boite(Vector3(0.06, 0.8, 0.05), Vector3(0, -0.4, 0), Color(1.0, 0.8, 0.3)).cylindre(0.2, 0.2, 0.08, Vector3(0, -0.85, 0), Color(1.0, 0.8, 0.3), Vector3(PI / 2, 0, 0), 12).noeud())
	n.add_child(_balancier)
	_reperes.horloge = n


## Norma, en peinture. Sans visage : personne ne se souvient de l'avoir bien vu.
func _pose_portrait() -> void:
	var gris := Color(0.62, 0.64, 0.7)
	var f := Formes.new()
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(0.22, 4.4, 0.22), Vector3(1.1 * s, 2.2, -0.15), Color(0.4, 0.42, 0.5))
	f.boite(Vector3(3.3, 3.9, 0.2), Vector3(0, 3.1, 0), Color(0.28, 0.29, 0.36)).boite(Vector3(2.9, 3.5, 0.1), Vector3(0, 3.1, 0.1), Color(0.86, 0.87, 0.9))
	f.boite(Vector3(2.2, 0.9, 0.08), Vector3(0, 1.85, 0.16), Color(0.2, 0.2, 0.26)).boite(Vector3(0.26, 0.8, 0.06), Vector3(0, 1.85, 0.22), Color(0.5, 0.52, 0.6))
	f.lisse().cylindre(0.72, 0.72, 0.08, Vector3(0, 3.3, 0.18), gris, Vector3(PI / 2, 0, 0), 20).lisse(false)
	f.boite(Vector3(1.5, 0.35, 0.08), Vector3(0, 3.98, 0.22), Color(0.2, 0.2, 0.26)).boite(Vector3(1.0, 0.6, 0.08), Vector3(0, 4.25, 0.21), Color(0.2, 0.2, 0.26))
	_portrait.add_child(f.noeud())
	var l := Label3D.new()
	l.text = "N. NORMA"
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 64
	l.outline_size = 0
	l.modulate = Color(0.95, 0.95, 1.0)
	l.pixel_size = 0.006
	l.position = Vector3(0, 1.28, 0.14)
	_portrait.add_child(l)
	_portrait.position = _au_sol(PLACE_PORTRAIT)
	_portrait.rotation.y = -0.35
	add_child(_portrait)


func _decor() -> void:
	for k in 34:
		var a := _rng.randf_range(27, 43) * (1.0 if k % 2 else -1.0)
		_objet("sapin" if k % 3 else "arbre", a, 9.0 - k * 4.0, _rng.randf() * TAU)
	for k in 10:
		var s := 1.0 if k % 2 else -1.0
		_objet("cloture", s * 5.2, 1.0 - (k / 2) * 12.5, PI / 2)
	for p: Vector2 in [Vector2(-5, -68), Vector2(5.5, -70), Vector2(-7, -83), Vector2(8, -85), Vector2(-11, -98), Vector2(12, -106), Vector2(-9, -112), Vector2(6, -115)]:
		_objet("caisse", p.x, p.y, _rng.randf() * TAU)
	for p: Vector2 in [Vector2(-13, -91), Vector2(13.5, -99), Vector2(-6, -119)]:
		_objet("explosif", p.x, p.y, 0.3)
	for p: Vector2 in [Vector2(-9, -90), Vector2(3, -89), Vector2(12, -112)]:
		_objet("sacs", p.x, p.y, _rng.randf_range(-0.4, 0.4))
	_objet("agglo", 5.6, 5.0, -0.3).ecris("chut. merci. chut.", "chutt")
	_objet("interdit", -5.0, -64.0, 0.3).ecris("NE PAS RÉVEILLER\nLE DORMEUR")


## Des lampions éteints en travers de la rue, et leurs jumeaux rouges qui attendent la fin.
func _pose_rouges() -> void:
	for quoi in 2:
		var c := GRIS_TOIT if quoi == 0 else ROUGE
		for r in 4:
			var z := -4.0 - r * 14.5
			var f := Formes.new()
			for k in 13:
				var u := k / 12.0 * 2.0 - 1.0
				var p := Vector3(u * 8.5, 5.4 + 1.5 * u * u, 0)
				if quoi == 0:
					f.boite(Vector3(1.45, 0.05, 0.05), p, Color(0.3, 0.25, 0.35), Vector3(0, 0, 0.35 * u))
				if k % 2 == 0:
					f.lisse().boule(Vector3(0.36, 0.44, 0.36) * (1.0 if quoi == 0 else 1.12), p + Vector3.DOWN * 0.5, c, 10, 7).lisse(false)
			var n := f.noeud()
			n.position = Vector3(0, hauteur(0, z), z)
			add_child(n)
			if quoi == 0:
				_ternes.append(n)
				for s: float in [-1.0, 1.0]:
					add_child(_mat(Vector3(8.5 * s, 0, z)))
			else:
				_rouges.append(n)
	for k in 26:  # Les fraises de Philomène.
		var x := (1.0 if k % 2 else -1.0) * _rng.randf_range(5.0, 9.5)
		var z := -2.0 - k * 2.2
		var f := Formes.new().lisse()
		for j in 4:
			f.boule(Vector3(0.14, 0.17, 0.14), Vector3(cos(j * 1.7) * 0.3, 0.2, sin(j * 1.7) * 0.3), ROUGE, 7, 5)
		f.boule(Vector3(0.34, 0.2, 0.34), Vector3(0, 0.12, 0), Color(0.3, 0.7, 0.35), 8, 5)
		var n := f.noeud()
		n.position = _au_sol(Vector2(x, z))
		n.visibility_range_end = 60.0
		add_child(n)
		_rouges.append(n)
	for n in _rouges:
		n.visible = false


func _mat(p: Vector3) -> Node3D:
	var n := Formes.new().cylindre(0.11, 0.09, 7.2, Vector3(0, 3.5, 0), Color(0.5, 0.36, 0.26), Vector3.ZERO, 6).noeud()
	n.position = Vector3(p.x, hauteur(p.x, p.z), p.z)
	return n


func _installe_habitants() -> void:
	if not Figurine.active():
		return
	for p: Array in GENS + [[PLACE_HORLOGE.x + 2.2, PLACE_HORLOGE.y + 1.6, [Color(0.16, 0.5, 0.52), Color(0.99, 0.78, 0.42)]]]:
		var n := Chuchoteur.new()
		n.monde = self
		n.teintes = p[2]
		n.position = Vector3(p[0], 0, p[1])
		add_child(n)
		habitants.append(n)


# --- Où est le sol --------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func refus_ici(x: float, z: float, demi := 0.0) -> String:
	if absf(x) + demi > COTE or z + demi > DEBUT_Z or z - demi < NORD:
		return "Hors de la carte"
	return "Réservé à l'Oreille" if Vector2(x, z).distance_to(SolChutt.BUTTE) < 12.0 + demi else ""


func fige_ici(x: float, z: float) -> bool:
	return Carte.au_bord(x, z) or Vector2(x, z).distance_to(SolChutt.BUTTE) < 24.0


func jouable(p: Vector3) -> Vector3:
	return Vector3(clampf(p.x, -COTE, COTE), p.y, clampf(p.z, NORD, DEBUT_Z))


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


# --- Partie ---------------------------------------------------------------------

func commence(niveau_depart := NIVEAU) -> void:
	partie = -4
	heros.position = Vector3(0, hauteur(0, 9) + 0.1, 9)
	super(niveau_depart)
	while heros.carrure.points > 0:  # On arrive en cours de jeu : ses points sont déjà répartis, à parts égales.
		heros.carrure.ajoute(heros.carrure.points % 3)
	heros.change_niveau(niveau)
	Jeu.regle_sourdine(1.0)
	_joue("chutt_debut", func() -> void: _passe(E.CORNETS))


## Il arrive par l'arche, avec sa partie à lui : l'histoire du village commence, ou reprend où il l'avait laissée.
func debarque(d: Dictionary, de: String) -> void:
	_pose_retour(de)
	super(d, de)


func accueille() -> void:
	if not _neuve:
		super()
		return
	Jeu.regle_sourdine(1.0)
	_joue("chutt_debut", func() -> void: _passe(E.CORNETS))


func _joue(nom: String, suite: Callable) -> void:
	_attend = true
	scene.emit(nom, func() -> void:
		_attend = false
		suite.call())


## Ce que le carnet de quêtes affiche ici.
func grande_quete() -> Dictionary:
	return {"nom": "Chutt : le Dormeur", "resume": "Un village où l'on chuchote, de peur de réveiller ce qui dort sur la butte.", "etapes": [
		["Casse les quatre cornets, sans bruit", etape > E.CORNETS],
		["Fais tomber les deux centraux d'écoute", etape > E.CENTRAUX],
		["Va voir l'horloge", etape > E.HORLOGE],
		["Monte voir le Dormeur", etape > E.BUTTE],
		["Rends l'Oreille sourde, et casse-la", etape > E.OREILLE],
		["Casse le portrait de Norma", _portrait_tombe]]}


func _passe(e: E) -> void:
	etape = e
	sauvegarde.demande()
	_temps = 0.0
	_conseil = false
	match e:
		E.CORNETS:
			_met_oreiller()
			defi_annonce.emit("chutt", "le village qui chuchote")
		E.CENTRAUX:
			radio.emit("odile", "poli", "Au nord, deux bâtiments gris : tout le village y est sur écoute. Fais-les tomber pendant la cloche.")
		E.HORLOGE:
			radio.emit("odile", "content", "Beau travail. Enfin, je crois : je n'ai rien entendu. La dame à l'ardoise te fait signe.")
		E.BUTTE:
			radio.emit("odile", "nerveux", "Monte à la butte. Sur la pointe des pieds.")
		E.OREILLE:
			_enleve_oreiller()
			heros.vie = Heros.VIE_MAX
			bruit = 0.0
			destruction.chuchote = false
			create_tween().tween_method(Jeu.regle_sourdine, 1.0, 0.0, 0.8)
			oreille.active = true
			defi_annonce.emit("LE DORMEUR", "Oreille municipale, modèle unique\n« Chut. »")
		E.PORTRAIT:
			radio.emit("ibrek", "fier", "Un coup. Un seul.")
	_maj_objectif()


func _maj_objectif() -> void:
	if fini or not en_jeu:
		return
	cible = null
	var t := ""
	match etape:
		E.ARRIVEE, E.CHUTE:
			t = "…"
		E.CORNETS:
			var restent := cornets.filter(func(c: Cornet) -> bool: return not c.casse)
			t = "Casse les cornets de NORMA, sans bruit (%d/%d)" % [cornets.size() - restent.size(), cornets.size()]
			cible = _plus_proche(restent)
		E.CENTRAUX:
			var restent := centraux.filter(func(b: Batiment) -> bool: return not _a_plat(b))
			t = "Fais tomber les centraux d'écoute, sans bruit (%d/%d)" % [centraux.size() - restent.size(), centraux.size()]
			cible = _plus_proche(restent)
		E.HORLOGE:
			t = "Va voir Philomène, près de l'horloge"
			cible = _reperes.horloge
		E.BUTTE:
			t = "Monte voir le Dormeur"
			cible = oreille
		E.OREILLE:
			t = "Elle est sourde : TAPE !" if oreille.sourde > 0.0 else "Fais un maximum de BRUIT, et casse l'Oreille"
			cible = oreille
		E.PORTRAIT:
			t = "Casse le portrait de Norma"
			cible = _portrait
		E.FIN:
			t = "CHUTT EST LIBRE !"
	if t != _objectif:
		_objectif = t
		objectif_change.emit(t)


func _a_plat(b: Batiment) -> bool:
	return b.detruit or b.souche or b.restants < b.total * 0.35


func _plus_proche(l: Array) -> Node3D:
	var r: Node3D = null
	var mieux := INF
	for n: Node3D in l:
		var d := n.global_position.distance_to(heros.position)
		if d < mieux:
			mieux = d
			r = n
	return r


func hauteur_cible() -> float:
	if cible == oreille:
		return oreille.hauteur()
	return 5.8 if cible == _portrait else 4.0


## Rien ne tombe du ciel ici, sauf quand on fait trop de bruit.
func _envoie_renfort() -> void:
	pass


# --- Le bruit -------------------------------------------------------------------

func discret() -> bool:
	return etape < E.OREILLE


## Du bruit, à cet endroit. La cloche couvre tout.
func fait_du_bruit(combien: float, ou: Vector3) -> void:
	if not en_jeu or fini or etape == E.ARRIVEE or etape > E.OREILLE:
		return
	if discret():
		if cloche > 0.0 or _sommeil > 0.0:
			return
		bruit = minf(BRUIT_MAX, bruit + combien)
		_bruit_t = 0.0
		if combien > 10.0:
			oreille.sursaute(ou)
		if bruit >= BRUIT_MAX:
			_reveille()
	elif oreille.active and oreille.sourde <= 0.0:
		bruit = minf(BRUIT_MAX, bruit + combien * 0.75)
		_bruit_t = 0.0
		if bruit >= BRUIT_MAX:
			bruit = 0.0
			oreille.assourdit()
			destruction.texte(oreille.global_position + Vector3.UP * 11.0, "HEIN ?!", Color(1, 0.8, 0.3), 3.0)
			message.emit("Elle est SOURDE ! Tape, tape, tape !")
			Jeu.son("alarme", -4.0, 0.7)
			secousse(heros.position, 0.6)


## Trop de bruit : l'Oreille aspire la couleur d'une maison, et NORMA envoie des automates vérifier.
func _reveille() -> void:
	reveils += 1
	bruit = 40.0
	_sommeil = 5.0
	destruction.texte(oreille.global_position + Vector3.UP * 12.0, "CHUUUUUT !", Color(1, 0.4, 0.4), 6.0)
	Jeu.son("aspire", 8.0, 0.8)
	Jeu.vibre(200)
	secousse(heros.position, 0.5)
	var restent := maisons.filter(func(b: Batiment) -> bool: return not b in _mangees and b.restants > b.total / 2)
	var m := _plus_proche(restent) as Batiment
	if m:
		_mange(m)
		message.emit("Trop de bruit ! Le Dormeur a mangé la couleur d'une maison.")
	else:
		message.emit("Trop de bruit ! Il n'a plus de couleur à manger. Il boude.")
	if reveils == 1:
		radio.emit("odile", "panique", "Il t'a entendu ! Attends la cloche, ou laisse passer un peu de silence entre deux coups.")
	for k in 2 + int(reveils > 2):
		var a := randf() * TAU
		var p := jouable(heros.position + Vector3(cos(a), 0, sin(a)) * 11.0)
		ajoute_ennemi(Vector3(p.x, hauteur(p.x, p.z) + 18.0 + 2.0 * k, p.z), Ennemi.Type.FUSIL)


static func _sans_couleur(c: Color) -> Color:
	var g := c.get_luminance()
	return Color(g, g, g * 1.04).lerp(Color(0.62, 0.63, 0.67), 0.4)


func _mange(m: Batiment) -> void:
	_mangees.append(m)
	var avant := m.couleurs.duplicate()
	_teinte_vers(m, avant, func(i: int) -> Color: return _sans_couleur(avant[i]), 1.4)
	# La couleur s'envole vers l'Oreille, goutte à goutte.
	for k in 14:
		var n := Formes.new().lisse().boule(Vector3.ONE * _rng.randf_range(0.25, 0.5), Vector3.ZERO, avant[_rng.randi() % avant.size()], 8, 6).noeud()
		var de := m.position + Vector3(_rng.randf_range(-3.5, 3.5), _rng.randf_range(1, 6), _rng.randf_range(-3.5, 3.5))
		n.position = de
		n.scale = Vector3.ONE * 0.05
		add_child(n)
		var tw := n.create_tween()
		tw.tween_interval(0.07 * k)
		tw.tween_property(n, "scale", Vector3.ONE, 0.2)
		tw.tween_method(func(u: float) -> void: n.position = de.lerp(oreille.trou(), u) + Vector3.UP * sin(u * PI) * 12.0, 0.0, 1.0, 1.3).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(n.queue_free)


## Passe un bâtiment d'une teinte à l'autre, en huit fois : chaque passage redessine tous ses blocs.
func _teinte_vers(b: Batiment, de: PackedColorArray, vers: Callable, duree: float, retard := 0.0) -> void:
	var but := PackedColorArray()
	for i in b.total:
		but.append(vers.call(i))
	var tw := create_tween()
	tw.tween_interval(retard)
	for k in range(1, 9):
		tw.tween_callback(func() -> void:
			if is_instance_valid(b):
				b.reteinte(func(i: int) -> Color: return de[i].lerp(but[i], k / 8.0)))
		tw.tween_interval(duree / 8.0)


func _sonne(dt: float) -> void:
	if clocher.restants < clocher.total / 2:  # Plus de clocher, plus de cloche. C'est malin.
		if _clochette.visible:
			_clochette.visible = false
			(_clochette.get_meta("socle") as Node3D).visible = false
			destruction.debris(_clochette.global_position, Color(1.0, 0.78, 0.28), Vector3.UP * 5.0)
			radio.emit("odile", "mort", "Tu as cassé la cloche. Il ne te reste que l'oreiller, et ta conscience.")
			Jeu.son("cloche", 0.0, 0.7)
			cloche = 0.0
		return
	cloche_t -= dt
	if cloche_t <= 0.0:
		cloche_t = CLOCHE_TOUS
		cloche = CLOCHE_DURE
		_dongs = 0
	if cloche > 0.0:
		cloche -= dt
		var k := int((CLOCHE_DURE - cloche) / (CLOCHE_DURE / 3.0))
		if k >= _dongs and _dongs < 3:
			_dongs += 1
			Jeu.son("cloche", 1.0)
			destruction.texte(_clochette.global_position + Vector3.UP * 2.0, "DONG !", Color(1, 0.85, 0.3), 3.4)


## Vrai quand un coup maintenant ne s'entendrait pas.
func couvert() -> bool:
	return discret() and cloche > 0.0


func frappe_zone(centre: Vector3, rayon: float, degats: float, impulsion: Vector3, vient_du_heros := true) -> int:
	var n := super(centre, rayon, degats, impulsion, vient_du_heros)
	if vient_du_heros:
		n += _frappe_norma(centre, rayon, degats, impulsion)
	if n > 0 and _repos <= 0.0:
		_repos = 0.2
		fait_du_bruit((BRUIT_COUP if vient_du_heros else 6.0) * (1.8 if rayon > 4.5 else 1.0), centre)
	return n


func fauche_zone(centre: Vector3, a: Vector3, portee: float, demi_angle: float, degats: float, force: int, couches: int, impulsion: Vector3) -> int:
	var n := super(centre, a, portee, demi_angle, degats, force, couches, impulsion)
	n += _frappe_norma(centre + a * portee * 0.5, portee * 0.5, degats * 0.8, impulsion)
	if n > 0 and _repos <= 0.0:
		_repos = 0.2
		fait_du_bruit(BRUIT_COUP, centre)
	return n


func _frappe_norma(centre: Vector3, rayon: float, degats: float, impulsion: Vector3) -> int:
	var n := 0
	var part := clampf(degats / heros.degats(niveau, true), 0.3, 3.0)
	for c in cornets:
		n += c.encaisse(centre, rayon, part, self)
	n += oreille.encaisse(centre, rayon, part)
	if not _portrait_tombe and centre.distance_to(_portrait.position + Vector3.UP * 2.5) < rayon + 2.4 and heros._frappe >= 0.0:
		_rate_le_portrait(impulsion)
	return n


## Il rate toujours le visage de Norma, et il a toujours une excuse. Le joueur comprendra bien plus tard.
func _rate_le_portrait(impulsion: Vector3) -> void:
	destruction.texte(heros.position + Vector3.UP * 3.4, "RATÉ !", Color(0.8, 0.85, 1.0), 1.5)
	Jeu.son("vent", 2.0, 0.8)
	var cote := Vector3(-impulsion.z, 0, impulsion.x).normalized() * (1.0 if rates % 2 else -1.0)
	heros.velocity += cote * 9.0 + Vector3.UP * 4.0
	heros._etourdi = 0.6
	if etape != E.PORTRAIT or _attend or rates >= EXCUSES.size():
		return
	radio.emit("ibrek", ["nerveux", "vide", "degout"][rates], EXCUSES[rates])
	rates += 1
	if rates == 2:
		radio.emit("odile", "mort", "Tu as raté un mur. Qui ne bouge pas. À un mètre.")
	elif rates == EXCUSES.size():
		_poule_s_en_charge()


func _poule_s_en_charge() -> void:
	_attend = true
	var n := MeshInstance3D.new()
	n.mesh = Poules.maille()
	n.material_override = Formes.materiau()
	n.scale = Vector3.ONE * 1.5
	add_child(n)
	var but := _portrait.position + Vector3.UP * 5.05
	var de := but + Vector3(-9, 6, 9)
	n.look_at_from_position(de, Vector3(but.x, de.y, but.z))
	camera.filme(_portrait.position + _portrait.basis * Vector3(3.5, 3.6, 11.0), _portrait.position + Vector3.UP * 3.0, 4.6)
	var tw := create_tween()
	tw.tween_interval(1.1)
	tw.tween_method(func(u: float) -> void:
		n.position = de.lerp(but, u) + Vector3.UP * sin(u * PI) * 2.0
		n.rotation.z = 0.25 * sin(u * 40.0), 0.0, 1.0, 1.3)
	tw.tween_callback(func() -> void:
		Jeu.son("ting", -4.0, 1.6)
		destruction.texte(but + Vector3.UP * 1.4, "Cot.", Color.WHITE, 1.2))
	tw.tween_interval(0.9)
	tw.tween_callback(func() -> void: _portrait_tombe = true)
	tw.tween_property(_portrait, "rotation:x", -PI * 0.49, 0.7).set_trans(Tween.TRANS_BOUNCE).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(n, "position:y", _portrait.position.y, 0.55).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.parallel().tween_callback(func() -> void:
		Jeu.son("boum", -2.0, 1.2)
		destruction.poussiere(_portrait.position + Vector3.UP * 0.4, 3.0, Color(0.9, 0.9, 0.95))
		secousse(_portrait.position, 0.4)).set_delay(0.3)
	tw.tween_interval(1.3)
	tw.tween_callback(func() -> void: _joue("chutt_fin", _libere))


func ajoute_morceau(b: Batiment, indices: PackedInt32Array, elan: Vector3) -> void:
	super(b, indices, elan)
	if indices.size() > 12:
		fait_du_bruit(BRUIT_CHUTE, b.position)


func abat(b: Batiment, indices: PackedInt32Array, vers: Vector3, charniere: Vector3, sans_appui: bool) -> void:
	super(b, indices, vers, charniere, sans_appui)
	fait_du_bruit(BRUIT_CHUTE, b.position)


func cache_restes(b: Batiment) -> void:
	for n in b.get_children():
		if n.has_meta("porte"):
			n.visible = false


func batiment_detruit(b: Batiment) -> void:
	cache_restes(b)
	_maj_objectif()


## Au ras du sol, il ne creuse que chez lui : ni plaine, ni mont Bobo.
func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	for h in herbes:
		h.refait(pos, rayon * 1.4)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)


# --- L'oreiller -----------------------------------------------------------------

func _met_oreiller() -> void:
	if is_instance_valid(_oreiller):
		return
	var blanc := Color(0.98, 0.97, 1.0)
	var f := Formes.new().lisse().boule(Vector3(0.62, 0.5, 0.82), Vector3.ZERO, blanc, 14, 9)
	for x: float in [-1.0, 1.0]:
		for z: float in [-1.0, 1.0]:
			f.boule(Vector3.ONE * 0.2, Vector3(0.44 * x, 0, 0.62 * z), blanc, 8, 5)
	f.lisse(false)
	for z: float in [-0.3, 0.3]:  # Ficelé, avec un nœud.
		f.cylindre(0.57, 0.57, 0.07, Vector3(0, 0, z), Color(0.5, 0.65, 0.95), Vector3(PI / 2, 0, 0), 12)
	_oreiller = f.noeud()
	_oreiller.position = Vector3(0, -1.25, 0)
	heros._prise.add_child(_oreiller)
	_oreiller.create_tween().tween_property(_oreiller, "scale", Vector3.ONE, 0.5).from(Vector3.ONE * 0.1).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## Il l'arrache, et les plumes volent.
func _enleve_oreiller() -> void:
	if is_instance_valid(_oreiller):
		_oreiller.queue_free()
	for k in 24:
		destruction.debris(heros.position + Vector3.UP * 2.5, Color(1, 1, 1), Vector3(randf_range(-6, 6), randf_range(3, 9), randf_range(-6, 6)))
	destruction.poussiere(heros.position + Vector3.UP * 2.0, 2.5, Color.WHITE)
	Jeu.son("arrache", 0.0, 1.3)


# --- Déroulement ----------------------------------------------------------------

func _process(dt: float) -> void:
	super(dt)
	var u := Time.get_ticks_msec() * 0.001
	_balancier.rotation.z = 0.3 * sin(u * PI)
	_clochette.rotation.z = lerpf(_clochette.rotation.z, 0.75 * sin(cloche * 4.7) if cloche > 0.0 else 0.0, minf(1.0, dt * 8.0))
	if not en_jeu or fini or heros.fige:
		return
	_repos -= dt
	_bruit_t += dt
	_sommeil -= dt
	if discret():
		_sonne(dt)
		if not is_instance_valid(_oreiller) and etape > E.ARRIVEE:  # Il vient de changer d'arme : on la remballe.
			_met_oreiller()
	if heros.sprint > 0.6 and heros.velocity.length() > 5.0:
		fait_du_bruit(13.0 * dt, heros.position)
	elif heros.planche.active:
		fait_du_bruit(6.0 * dt, heros.position)
	if heros._pouvoir >= 0 and _pouvoir_vu < 0:
		fait_du_bruit(BRUIT_POUVOIR, heros.position)
	_pouvoir_vu = heros._pouvoir
	if _bruit_t > (0.7 if discret() else 1.6):
		bruit = maxf(0.0, bruit - (CALME if discret() else 5.0) * dt)
	if _attend:
		return
	_temps += dt
	match etape:
		E.CORNETS:
			if not _conseil and _temps > 14.0:
				_conseil = true
				radio.emit("odile", "malin", "La jauge en haut, c'est ton bruit. Quand la cloche sonne, plus rien ne compte. Profites-en !")
			if cornets.all(func(c: Cornet) -> bool: return c.casse):
				_passe(E.CENTRAUX)
		E.CENTRAUX:
			if not _conseil and _temps > 8.0:
				_conseil = true
				radio.emit("odile", "malin", "Glisse le doigt de côté sur CASSER : tu fauches la base, et tout tombe d'un coup.")
			if centraux.all(_a_plat):
				_passe(E.HORLOGE)
		E.HORLOGE:
			if heros.position.distance_to(_reperes.horloge.position) < 5.5 and heros.is_on_floor():
				_joue("chutt_horloge", func() -> void: _passe(E.BUTTE))
		E.BUTTE:
			if heros.position.distance_to(oreille.position) < 17.0 and heros.is_on_floor():
				_joue("chutt_colline", func() -> void: _passe(E.OREILLE))
	if Engine.get_process_frames() % 10 == 0:
		_maj_objectif()


func _sur_chute() -> void:
	gagne_xp(400)
	butin.lache(Butin.Q.PIECE, heros.position, 30)
	for e: Ennemi in ennemis.duplicate():
		if not e.vole:
			e.encaisse(999.0, Vector3(randf_range(-5, 5), 9, randf_range(-5, 5)))
	_joue("chutt_portrait", func() -> void: _passe(E.PORTRAIT))


## Philomène a chanté : le rouge revient, de maison en maison, et tout le monde se met à hurler.
func _libere() -> void:
	_passe(E.FIN)
	fini = true
	libre = true
	bruit = 0.0
	cible = null
	Jeu.cles[CLE] = true
	Jeu.enregistre()
	heros.position = Vector3(0, hauteur(0, -30) + 0.1, -30)
	heros.velocity = Vector3.ZERO
	heros.tourne_vers(Vector3.BACK)
	camera.filme(Vector3(-3.5, hauteur(0, -66) + 15.0, -68), Vector3(0, 1.0, -22), 8.0)
	Jeu.son("chant", 4.0)
	Jeu.son("cloche", 0.0)
	_attend = true
	for k in maisons.size():
		var b := maisons[k]
		var depuis: PackedColorArray = b.couleurs.duplicate()
		var origine: PackedColorArray = _origine[b]
		var tuiles: Dictionary = _toits[b]
		_teinte_vers(b, depuis, func(i: int) -> Color: return _rouge(i) if tuiles.has(i) else origine[i], 0.7, 0.9 + 0.28 * (maisons.size() - 1 - k))
	for k in _ternes.size():
		_eclot(_rouges[k], 1.2 + 0.4 * (_ternes.size() - k), _ternes[k])
	for k in range(_ternes.size(), _rouges.size()):
		_eclot(_rouges[k], 1.6 + 0.07 * (_rouges.size() - k))
	for k in 12:
		create_tween().tween_callback(func() -> void:
			destruction.poussiere(Vector3(randf_range(-9, 9), hauteur(0, -30) + 6.0, randf_range(-50, 0)), 2.6, Color.from_hsv(randf_range(-0.03, 0.04) + 0.03, 0.8, 1.0))).set_delay(1.0 + 0.4 * k)
	for k in habitants.size():
		create_tween().tween_callback(func() -> void:
			if k < habitants.size():
				habitants[k]._joie = 30.0
				habitants[k].dit("")).set_delay(1.4 + 0.8 * k)
	await get_tree().create_timer(8.6).timeout
	village_sauve.emit()


func _eclot(n: Node3D, retard: float, remplace: Node3D = null) -> void:
	var tw := n.create_tween()
	tw.tween_interval(retard)
	tw.tween_callback(func() -> void: n.visible = true)
	tw.tween_property(n, "scale", Vector3.ONE, 0.5).from(Vector3(1.0, 0.4, 1.0) if remplace else Vector3.ONE * 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## On peut rester dans le village : il est devenu très bruyant.
func reste() -> void:
	_attend = false
	if retour != "":  # Il est venu à pied : la partie continue, et l'arche du retour l'attend.
		fini = false
		sauvegarde.demande()
	objectif_change.emit("Reste autant que tu veux. BOUCHE-TOI LES OREILLES !")


# --- Sauvegarde ------------------------------------------------------------------

func sauvable() -> bool:
	return not _attend and etape not in [E.ARRIVEE, E.CHUTE] and (etape != E.FIN or retour != "")


func sauve() -> Dictionary:
	var d := super()
	d.etape = etape
	d.cornets = cornets.map(func(c: Cornet) -> bool: return c.casse)
	d.mangees = _mangees.map(func(b: Batiment) -> int: return batiments.find(b))
	d.reveils = reveils
	d.cloche = clocher.restants >= clocher.total / 2
	return d


## Chaque étape repart de son début, sans ses dialogues. Contre l'Oreille, le combat recommence.
func charge(d: Dictionary) -> void:
	super(d)
	_pose_retour(d.get("retour", ""))
	etape = E.CORNETS
	Jeu.regle_sourdine(1.0)
	if d.carte != _signature():
		return
	etape = d.etape as E
	reveils = d.reveils
	for k in cornets.size():
		if d.cornets[k]:
			cornets[k].deja_casse()
	for k: int in d.mangees:
		var b := batiments[k]
		_mangees.append(b)
		b.reteinte(func(i: int) -> Color: return _sans_couleur(b.couleurs[i]))
		b.charge_couleurs()
	if not d.cloche:
		_clochette.visible = false
		(_clochette.get_meta("socle") as Node3D).visible = false
	if discret():
		return
	Jeu.regle_sourdine(0.0)
	destruction.chuchote = false
	if etape == E.OREILLE:
		oreille.active = true
	else:
		oreille.deja_a_terre()
	if etape == E.FIN:
		_deja_libre()


## Une partie reprise après la fête : les toits rouges, les lampions, et le portrait par terre.
func _deja_libre() -> void:
	libre = true
	_mangees.clear()
	for b in maisons:
		var origine: PackedColorArray = _origine[b]
		var tuiles: Dictionary = _toits[b]
		b.reteinte(func(i: int) -> Color: return _rouge(i) if tuiles.has(i) else origine[i])
		b.charge_couleurs()
	for n in _ternes:
		n.visible = false
	for n in _rouges:
		n.visible = true
	_portrait_tombe = true
	_portrait.rotation.x = -PI * 0.49


static func _rouge(i: int) -> Color:
	return ROUGE.lightened(0.12 * ((i * 7) % 5) / 5.0)
