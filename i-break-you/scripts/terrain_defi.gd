class_name TerrainDefi
extends Monde
## Une carte de défi (voir Defis) : son propre monde, son propre chargement. Un tour de caméra, un décompte, puis on casse ;
## quand les coups, les bombes ou le temps sont épuisés, on attend que tout ait fini de tomber, et on compte.
## L'écran (décompte, jauge, résultat) est dans defis_vue.gd.

signal progresse(part: float)
signal termine(bilan: Dictionary)

enum E { VISITE, DECOMPTE, JEU, ATTENTE, FINI }

const VISITE := 2.6
const DECOMPTE := 1.8
const DEPART := Vector2(0, 8)
const CALME := 1.1  ## Plus rien ne bouge depuis ce temps-là : on compte.
const PATIENCE := 30.0
const ALTITUDE := 110.0  ## Pour les chutes : trop haut pour être précis, il faut d'abord redescendre.

var rang := 0
var fiche: Dictionary
var etape := E.VISITE
var t := 0.0  ## Depuis le début de l'étape.
var reste := 0.0  ## Secondes de jeu qu'il reste, quand le temps est compté.
var faits := 0  ## Coups, bombes, jets ou chutes déjà dépensés.
var d_un_coup := false  ## Construit d'une traite, sans écran de chargement : pour l'éditeur.
var pret := false  ## Tout est construit.
var _calme := 0.0
var _norma: Array[Batiment] = []
var _gens: Array[Batiment] = []
var _bombes_vues := 0


## quel : le rang du défi dans Defis.LISTE, ou son identifiant.
func _init(quel: Variant = 0) -> void:
	rang = quel if quel is int else Defis.LISTE.find_custom(func(d: Dictionary) -> bool: return d.id == quel)
	fiche = Defis.LISTE[rang]
	zone = Defis.zone(fiche.id)
	sol.free()
	sol = SolDefi.new()
	sol.herbe = fiche.herbe
	_magasin_dit = true
	_rng.seed = 77 + rang


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, barrages, camps]:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


# --- Construction ---------------------------------------------------------------

func _montagnes() -> void:
	pass


func _terrain() -> void:
	plan = Carte.pour(zone)
	_eaux(false)
	sol.prend(plan)
	_cretes(false)
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	_mer(Color(0.3, 0.7, 0.95))


func _construit() -> void:
	machine = Machine.new()  # L'interface la cherche partout : elle est là, éteinte, loin sous terre.
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	livraisons.monde = self
	voisinage.monde = self
	butin.ferme = true
	reprises.visible = false
	if d_un_coup:
		for e in _chantier():
			e.call()
		pret = true


## Tout ce qu'il y a à construire, en petits morceaux.
func _chantier() -> Array[Callable]:
	var l: Array[Callable] = []
	if not Carte.edition:  # L'éditeur les pose lui-même.
		for genres: Array in [["batiment", "metier"], ["objet", "ennemi", "decoupe"]]:
			for a in plan.ajoute:
				if a.genre in genres:
					l.append(pose_ajout.bind(a))
	var dalles := range(Sol.COLONNES * Sol.RANGEES).map(func(d: int) -> Callable: return sol.construit_dalle.bind(d))
	var au_milieu := plan.ajoute.filter(func(a: Dictionary) -> bool: return a.genre in ["batiment", "metier"]).size() if not Carte.edition else 0
	for d: Callable in dalles:  # Après les replats, avant ce qui se couche sur la pente.
		l.insert(au_milieu, d)
	l.append(func() -> void:
		add_child(eau)
		eau.construit())
	l.append(_decor)
	l.append(func() -> void:
		for h in herbes:
			h.monde = self
			add_child(h))
	l.append(_range)
	return l


## Construit la carte pendant que l'écran de chargement s'anime.
func peuple() -> void:
	process_mode = PROCESS_MODE_DISABLED
	var l := _chantier()
	var depuis := Time.get_ticks_msec()
	for k in l.size():
		l[k].call()
		if Time.get_ticks_msec() - depuis > 12:
			progresse.emit(float(k + 1) / l.size())
			await get_tree().process_frame
			depuis = Time.get_ticks_msec()
	progresse.emit(1.0)
	process_mode = PROCESS_MODE_INHERIT
	pret = true


## Des fanions de fête foraine tout autour, et le panneau du défi.
func _decor() -> void:
	var f := Formes.new()
	var teintes: Array[Color] = [fiche.teinte, Color(1.0, 0.96, 0.87), Color(0.95, 0.35, 0.32)]
	var c := SolDefi.COTE_JEU
	var coins: Array[Vector3] = []
	for k in 8:
		coins.append(Vector3(-c, 0, DEBUT_Z + 1.0 - k * 15.5))
	for k in 6:
		coins.append(Vector3(-c + (k + 0.5) * c / 3.0, 0, SolDefi.NORD))
	for k in 8:
		coins.append(Vector3(c, 0, DEBUT_Z + 1.0 - (7 - k) * 15.5))
	for k in coins.size():
		var a := coins[k]
		a.y = hauteur(a.x, a.z)
		coins[k] = a
		f.cylindre(0.16, 0.12, 6.4, a + Vector3.UP * 3.1, teintes[k % 2], Vector3.ZERO, 7)
		f.boule(Vector3.ONE * 0.3, a + Vector3.UP * 6.4, Color(1.0, 0.8, 0.3), 9, 6)
	for k in coins.size() - 1:
		var a := coins[k] + Vector3.UP * 6.1
		var b := coins[k + 1] + Vector3.UP * 6.1
		var u := (b - a).normalized()
		var n := 11
		for i in range(1, n):
			var p := a.lerp(b, float(i) / n) + Vector3.DOWN * 1.5 * sin(PI * i / n)
			var coul: Color = teintes[i % 3]
			f.triangle(p - u * 0.5, p + Vector3.DOWN * 1.1, p + u * 0.5, coul)
			f.triangle(p + u * 0.5, p + Vector3.DOWN * 1.1, p - u * 0.5, coul)
	var d := f.noeud(false)
	d.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(d)


func _range() -> void:
	var gens: bool = fiche.note in [Defis.Note.VOISINS, Defis.Note.PRECIS]
	for b in batiments:
		if not gens:  # Dans ces défis-là, tout est bon à casser.
			b.camp = Casse.Camp.NORMA
		(_gens if b.camp == Casse.Camp.VILLAGE else _norma).append(b)
	if not gens:
		for o in objets:
			o.camp = Casse.Camp.NORMA
	add_child(voisinage)  # Seulement pour les drapeaux verts : ici, personne ne réclame rien.
	voisinage._prevenu = true
	casse.bloc_perdu.disconnect(voisinage._sur_perte)


# --- Le terrain -----------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func jouable(p: Vector3) -> Vector3:
	var c := SolDefi.COTE_JEU - 1.5
	return Vector3(clampf(p.x, -c, c), p.y, clampf(p.z, SolDefi.NORD + 1.5, DEBUT_Z))


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return jouable(p)


func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	for h in herbes:
		h.refait(pos, rayon * 1.4)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)
	for b in batiments:
		if b.restants > 0 and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, b.position.y + 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return sol.trou(x, z) > 0.8)
	for o: Objet in objets.duplicate():
		if not o._parti and sol.trou(o.position.x, o.position.z) > 0.6:
			o.encaisse(999.0, dir * 8.0 + Vector3.UP * 6.0, self)


## Pour l'éditeur : peut-on poser ici ? Vide si oui, sinon la raison.
func refus_ici(x: float, z: float, demi := 0.0) -> String:
	var dehors := absf(x) + demi > SolDefi.COTE_JEU or z + demi > DEBUT_Z or z - demi < SolDefi.NORD
	return "Hors de la carte" if dehors else ("Le départ du héros" if Vector2(x, z).distance_to(DEPART) < demi + 2.5 else "")


## Pour l'éditeur : là où le relief ne se retouche pas.
func fige_ici(x: float, z: float) -> bool:
	return Carte.au_bord(x, z)


func places_reprises() -> Array:
	return []


func _installe_habitants() -> void:
	pass


func _envoie_renfort() -> void:
	pass


## La force est prêtée : rien ne se gagne ici.
func gagne_xp(_n: int) -> void:
	pass


func sauvable() -> bool:
	return false


func _maj_objectif() -> void:
	cible = null


func grande_quete() -> Dictionary:
	return {"nom": fiche.nom, "resume": fiche.regle,
		"etapes": range(3).map(func(m: int) -> Array: return [Defis.suite(rang, m), Defis.medaille(rang) > m])}


# --- Partie ---------------------------------------------------------------------

## vite : on recommence, la carte est déjà connue.
func commence(_niveau_depart := 0, vite := false) -> void:
	partie = Defis.PARTIE - rang
	heros.position = Vector3(DEPART.x, hauteur(DEPART.x, DEPART.y) + 0.1, DEPART.y)
	super(fiche.niveau)
	while heros.carrure.points > 0:  # Des muscles prêtés, à parts égales.
		heros.carrure.ajoute(heros.carrure.points % 3)
	heros.change_niveau(niveau)
	heros.increvable = true
	heros.planche.verrouillee = true
	heros.sobre = not fiche.has("temps") or fiche.note == Defis.Note.VOISINS
	heros.fige = true
	bombes.stock = int(fiche.get("bombes", 0))
	_bombes_vues = bombes.stock
	reste = float(fiche.get("temps", 0.0))
	heros.a_cogne.connect(_sur_coup)
	heros.fardeau.jete.connect(func() -> void: faits += 1)
	if vite:
		_passe(E.DECOMPTE)
	else:
		var v: Array = fiche.vue
		camera.global_transform = Transform3D(Basis.looking_at(v[1] - v[0]), v[0])
		camera.filme(v[0], v[1], VISITE)
		camera._film_k = 1.0


func _passe(e: E) -> void:
	etape = e
	t = 0.0
	match e:
		E.JEU:
			heros.fige = false
			if fiche.has("chutes"):  # On le lâche en plein vol.
				heros.position.y += ALTITUDE
				heros.envol.vole = true
			_regle_droits()
		E.ATTENTE:
			_calme = 0.0
			_regle_droits()
			if fiche.has("coups") or fiche.has("chutes"):  # On regarde le spectacle.
				camera.filme(fiche.vue[0], fiche.vue[1], PATIENCE)
		E.FINI:
			heros.fige = true
			fini = true
			if camera.filme_encore():
				camera._film.reste = 0.0


## Ce qui se compte dans ce défi, et combien il en reste.
func outil() -> String:
	for k: String in ["coups", "bombes", "jets", "chutes"]:
		if fiche.has(k):
			return k
	return ""


func restent() -> int:
	return int(fiche[outil()]) - faits if outil() else 0


func _regle_droits() -> void:
	var o := outil()
	var h := heros
	match o:
		"":
			h.interdit = etape != E.JEU
		"coups":
			h.interdit = etape != E.JEU or restent() <= 0
		"chutes":  # À terre, il ne peut que redécoller.
			h.interdit = etape != E.JEU or restent() <= 0 or not (h.envol.vole or h._ecrase)
		_:
			h.interdit = true
	h.fardeau.ferme = etape != E.JEU or (o != "" and (o != "jets" or restent() <= 0))


func _sur_coup(touches: int) -> void:
	if etape == E.JEU and outil() in ["coups", "chutes"] and touches > 0:  # Dans le vide, ça ne compte pas.
		faits += 1


func _physics_process(dt: float) -> void:
	if not en_jeu:
		return
	t += dt
	match etape:
		E.VISITE:
			if t >= VISITE:
				_passe(E.DECOMPTE)
		E.DECOMPTE:
			if t >= DECOMPTE:
				_passe(E.JEU)
		E.JEU:
			if outil() == "bombes":
				faits += maxi(0, _bombes_vues - bombes.stock)
				_bombes_vues = bombes.stock
			_regle_droits()
			if fiche.has("temps"):
				reste = maxf(0.0, reste - dt)
			if (fiche.has("temps") and reste <= 0.0) or (outil() and restent() <= 0) or _tout_est_fait():
				_passe(E.ATTENTE)
		E.ATTENTE:
			_regle_droits()
			_calme = _calme + dt if _repos() else 0.0
			if _calme > CALME or t > PATIENCE:
				_compte()


func _tout_est_fait() -> bool:
	if outil() == "jets" and not heros.fardeau.occupe() and batiments.all(func(b: Batiment) -> bool: return b.restants < Fardeau.BLOCS_MIN):
		return true  # Plus rien d'assez gros à soulever.
	return _norma.all(func(b: Batiment) -> bool: return b.detruit if fiche.note == Defis.Note.VOISINS else b.restants == 0)


## Plus rien ne tombe, ne brûle ni ne vole.
func _repos() -> bool:
	var h := heros
	for s in surprises:  # La grande roue qui roule encore, l'eau qui arrive.
		if s.is_physics_processing() or (is_instance_valid(s.roulant) and s.roulant.is_physics_processing()):
			return false
	return destruction.morceaux.is_empty() and destruction._ondes.is_empty() and explosions._meches.is_empty() and bombes._vol.is_empty() \
		and h.envol._ondes.is_empty() and h._frappe < 0.0 and not h._ecrase


static func _part(l: Array[Batiment]) -> float:
	var total := 0
	var la := 0
	for b in l:
		total += b.total
		la += b.restants
	return 100.0 * (total - la) / total if total else 0.0


func debout() -> int:
	return _norma.filter(func(b: Batiment) -> bool: return not b.detruit).size()


func degats_voisins() -> int:
	var n := 0
	for b in _gens:
		n += b.total - b.restants
	return n


func note() -> float:
	match int(fiche.note):
		Defis.Note.EUROS:
			return float(Facture.valeur(casse.totaux[Casse.Camp.NORMA]))
		Defis.Note.VOISINS:
			return float(degats_voisins())
		Defis.Note.PRECIS:
			return maxf(0.0, floorf(_part(_norma)) - ceilf(_part(_gens)))
	return floorf(_part(_norma))


func _compte() -> void:
	if etape == E.FINI:
		return
	_passe(E.FINI)
	var n := note()
	var rate: bool = fiche.note == Defis.Note.VOISINS and debout() > 0
	var m := 0 if rate else Defis.medaille_pour(rang, n)
	var avant := Defis.medaille(rang)
	var ancien := Defis.record(rang)
	termine.emit({"rang": rang, "note": n, "rate": rate, "medaille": m, "avant": avant, "ancien": ancien, "record": not rate and Defis.retiens(rang, n, m),
		"euros": Facture.valeur(casse.totaux[Casse.Camp.NORMA]), "blocs": blocs_casses, "chaine": explosions.total, "norma": _part(_norma), "gens": _part(_gens)})
