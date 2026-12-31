class_name Camp
extends Node3D
## Un camp de NORMA : baraques grises, pompe à couleur, miradors à sirène et soldats à ressort. Personne n'y habite.
## Repéré, il sonne l'alarme et reçoit des renforts, sauf si la sirène tombe avant. Tout casser le libère.

enum Etat { CALME, REPERE, SIRENE, LIBRE }

const ALARME := 5.0  ## Temps pour casser la sirène, une fois repéré.
const ENTRE_RENFORTS := 11.0
const VAGUE := 3.4  ## Durée du retour de la couleur.
const GOUTTES := 22
const ROUGE := Color(0.88, 0.2, 0.2)
const ACCUEIL := ["On est rentrés !", "Plus de loyer ! Plus jamais !", "Mes géraniums sont rouges !", "J'avais oublié le vert.",
	"C'est toi, le petit en slip ?", "Ça sent de nouveau la soupe."]

var camps: Camps
var monde: Monde
var num := 0
var fiche: Dictionary
var etat := Etat.CALME
var batiments: Array[Batiment] = []
var maisons: Array[Batiment] = []
var miradors: Array = []  ## Des Structure, libérées une fois tombées.
var pompe: Variant  ## Une Structure, elle aussi libérée une fois tombée.
var gens: Array[Habitant] = []
var revenus := false
var tour: Batiment  ## Sur pilotis, dans certains camps seulement.
var defense: DefenseTour
var vagues := 0  ## Renforts déjà venus.
var _pv_pompe := 1.0
var _gardes: Array[Dictionary] = []  ## {type, poste, noeud} : noeud est null quand le héros est loin.
var _objets: Array[Objet] = []
var _drapeaux: Array[Dictionary] = []
var _nuage: MeshInstance3D
var _gouttes := MultiMeshInstance3D.new()
var _compte := 0.0
var _repos := 0.0
var _cri := 0.0
var _vu := false
var _t := 0.0
var _y := 0.0


func _ready() -> void:
	_y = monde.hauteur(fiche.centre.x, fiche.centre.y)
	position = Vector3(fiche.centre.x, _y, fiche.centre.y)
	_construit()


## Un point du camp : angle depuis l'entrée, en degrés, et distance au centre. Dans le repère du monde.
func ou(angle: float, r: float) -> Vector3:
	var a := deg_to_rad(angle + fiche.cap)
	var p: Vector2 = fiche.centre + Vector2(sin(a), cos(a)) * r
	return Vector3(p.x, monde.hauteur(p.x, p.y), p.y)


func entree() -> Vector3:
	return ou(0.0, fiche.rayon + 5.0) + Vector3.UP * 0.1


func loin() -> float:
	return Vector2(monde.heros.position.x, monde.heros.position.z).distance_to(fiche.centre)


func pompe_cassee() -> bool:
	return not debout(pompe)


func debout(s: Variant) -> bool:
	return is_instance_valid(s) and not s.tombe


func vie_pompe() -> float:
	return clampf(pompe.pv / _pv_pompe, 0.0, 1.0) if debout(pompe) else 0.0


func sirenes() -> int:
	return miradors.filter(debout).size()


## Ce qu'il reste à casser.
func reste() -> int:
	return batiments.filter(func(b: Batiment) -> bool: return not b.detruit).size() + (0 if pompe_cassee() else 1)


## Jusqu'où ses gardes voient. Personne ne tire sur un livreur.
func vue() -> float:
	if monde.livraisons.active >= 0:
		return 0.0
	return 19.0 if etat == Etat.CALME else 36.0


# --- Construction ----------------------------------------------------------------

func _construit() -> void:
	var r: float = fiche.rayon
	var rng := RandomNumberGenerator.new()
	rng.seed = 77 + num
	var n: int = fiche.nombre
	for k in n:
		var a := 180.0 + (k - (n - 1) * 0.5) * (250.0 / n)
		if fiche.has("tour"):  # Le fond est pris par la tour : les baraques se rangent sur les côtés.
			a = [62.0, -62.0, 105.0, -105.0][k]
		batiments.append(_batiment(ou(a, r * 0.64), fiche.blocs, fiche.mat, Color(0.62, 0.65, 0.74).darkened(0.06 * (k % 2)), ROUGE, false, rng))
	if fiche.has("tour"):
		_dresse_tour()
	pompe = monde._structure(Structure.decolorateur(fiche.taille), position)
	pompe.pv = fiche.pompe
	pompe.gain = 60 * (num + 1)
	_pv_pompe = fiche.pompe
	for k: int in fiche.miradors:
		var s := monde._structure(Structure.mirador(), ou(33.0 if k == 0 else -33.0, r * 0.82), deg_to_rad(fiche.cap))
		s.pv = 7.0 * [1.0, 2.2, 3.5, 5.0][num]
		miradors.append(s)
	# La clôture, avec des trous : NORMA a rogné sur le budget.
	var pans := roundi(TAU * r / 6.6)
	for k in pans:
		var a := 24.0 + 312.0 * k / (pans - 1)
		_pose("grillage", ou(a, r), deg_to_rad(a + fiche.cap))
	for k in 2 + num:
		_pose(["barriere", "sacs"][k % 2], ou((k - (1 + num) * 0.5) * 30.0, r * 0.5), deg_to_rad(fiche.cap))
	for k in 1 + num:
		var b := batiments[mini(k * 2, n - 1)]
		var d := (position - b.position).normalized()
		_pose("explosif", b.position + d * (b.taille.x * Batiment.T * 0.5 + 1.6), 0.3)
	for k in 2:
		var p := _pose(["agglo", "interdit"][k], ou(26.0 if k == 0 else -26.0, r + 3.5), deg_to_rad(fiche.cap))
		p.ecris(fiche.panneaux[k], "NORMA" if k == 0 else "")
	for a: float in [-15.0, 15.0]:
		_drapeau(ou(a, r + 0.5))
	for k: int in fiche.nombre - 1:
		_drapeau(ou(180.0 + (k - (fiche.nombre - 2) * 0.5) * (250.0 / fiche.nombre), r * 0.95))
	for k: int in fiche.gardes.size():
		_gardes.append({"type": fiche.gardes[k], "poste": ou(k * 137.5, r * (0.35 + 0.1 * (k % 4))), "noeud": null})
	_nuage = _un_nuage(rng)
	_fait_gouttes()


## La tour sur pilotis, au fond du camp. Ses propres gardes restent au vestiaire : le camp s'en charge.
func _dresse_tour() -> void:
	var p := ou(180.0, fiche.tour.recul)
	tour = monde._bati_metier(fiche.tour.quoi, Vector3(p.x, _y, p.z), 0)  # Sans passer par l'éditeur : un camp ne se déplace pas.
	tour.gardes = false
	tour.durete_pieds = fiche.tour.durete
	batiments.append(tour)
	defense = DefenseTour.new()
	defense.camp = self
	defense.monde = monde
	defense.tour = tour
	defense.blessure = fiche.tour.blessure
	defense.sauts = fiche.tour.sauts
	add_child(defense)


func _batiment(ou_: Vector3, blocs: Array, mat: Batiment.Mat, coul: Color, toit: Color, pignon: bool, rng: RandomNumberGenerator) -> Batiment:
	var b := Batiment.new()
	b.monde = monde
	b.nom = "un bâtiment du camp"
	b.position = Vector3(ou_.x, _y, ou_.z)
	monde.add_child(b)
	b.genere(blocs[0], blocs[1], blocs[2], mat, coul, toit, pignon, rng)
	b.finalise()
	monde.batiments.append(b)
	return b


func _pose(quoi: String, p: Vector3, rot: float) -> Objet:
	var o := monde._objet(quoi, p.x, p.z, rot)
	o.camp = Casse.Camp.NORMA
	_objets.append(o)
	return o


## Un étendard rouge à la marque de NORMA. Libéré, il change de couleur.
func _drapeau(p: Vector3) -> void:
	var n := Node3D.new()
	add_child(n)
	n.global_position = p
	n.add_child(Formes.new().cylindre(0.09, 0.07, 6.6, Vector3(0, 3.3, 0), Color(0.4, 0.43, 0.52), Vector3.ZERO, 6) \
		.boite(Vector3(0.1, 0.1, 1.9), Vector3(0, 6.4, 0.8), Color(0.4, 0.43, 0.52), Vector3.ZERO).noeud())
	n.rotation.y = deg_to_rad(fiche.cap + 90.0)
	var toile := MeshInstance3D.new()
	toile.mesh = Formes.new().boite(Vector3(0.07, 3.2, 1.5), Vector3(0, -1.6, 0), Color.WHITE).maillage()
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = ROUGE
	toile.material_override = m
	toile.position = Vector3(0, 6.35, 0.95)
	n.add_child(toile)
	for s: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = "N"
		l.font = load("res://polices/Bangers.ttf")
		l.font_size = 128
		l.outline_size = 0
		l.pixel_size = 0.0105
		l.position = Vector3(0.05 * s, -1.6, 0)
		l.rotation.y = PI / 2 * s
		toile.add_child(l)
	_drapeaux.append({"noeud": n, "toile": toile, "teinte": m})


## Le couvercle gris au-dessus du camp : on le voit de toute la plaine.
func _un_nuage(rng: RandomNumberGenerator) -> MeshInstance3D:
	var f := Formes.new().lisse()
	var r: float = fiche.rayon
	for k in 11:
		var p := Vector2.from_angle(k * 2.399963) * r * 0.27 * sqrt(k)
		var g := rng.randf_range(0.75, 1.15) * r * 0.36
		f.boule(Vector3(g, g * 0.42, g), Vector3(p.x, rng.randf_range(-1.0, 1.5), p.y), Color(0.6, 0.62, 0.69, 0.0).lightened(rng.randf() * 0.12), 6, 4)
	var n := f.noeud(false)
	n.material_override = Formes.materiau_sol()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.position.y = 30.0 + 5.0 * num
	add_child(n)
	return n


## Les gouttes de couleur que la pompe arrache au sol.
func _fait_gouttes() -> void:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.mesh = Formes.new().boule(Vector3(0.26, 0.26, 0.42), Vector3.ZERO, Color.WHITE, 6, 4).maillage(false)
	mm.instance_count = GOUTTES
	for k in GOUTTES:
		mm.set_instance_color(k, Color.from_hsv(k * 0.137, 0.75, 1.0))
	_gouttes.multimesh = mm
	_gouttes.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_gouttes.custom_aabb = AABB(Vector3(-40, -4, -40), Vector3(80, 24, 80))
	add_child(_gouttes)


func _anime_gouttes() -> void:
	var r: float = fiche.rayon + Camps.GRIS - 6.0
	for k in GOUTTES:
		var u := fposmod(_t * 0.13 + k * 0.6180339, 1.0)
		var d := lerpf(r, 4.4 * fiche.taille, pow(u, 1.5))
		var p := ou(k * 137.5 + 70.0 * u, d) - position
		p.y += 0.5 + 0.25 * sin(_t * 5.0 + k)
		var e := minf(1.0, minf(u * 8.0, (1.0 - u) * 14.0))
		var vers := Vector3(-p.x, 0, -p.z).normalized()
		_gouttes.multimesh.set_instance_transform(k, Transform3D(Basis.looking_at(vers).scaled(Vector3.ONE * maxf(e, 0.01)), p))


# --- La vie du camp ----------------------------------------------------------------

func _process(dt: float) -> void:
	_t += dt
	var d := loin()
	var pres := d < Camps.VUE
	if pres != _gouttes.visible or _t == dt:
		_montre(pres)
	if pres:
		for k in _drapeaux.size():
			_drapeaux[k].toile.rotation.z = 0.12 * sin(_t * 2.1 + k * 1.7)
	if etat == Etat.LIBRE:
		return
	_nuage.rotation.y += dt * 0.05
	if debout(pompe) and pompe.bocal:
		pompe.bocal.rotation.y += dt * 1.4
	if pres:
		_anime_gouttes()
	if not monde.en_jeu:
		return
	_tient_gardes(d)
	if reste() == 0:
		_libere()
		return
	if not _vu and d < fiche.rayon + 34.0:
		_vu = true
		monde.defi_annonce.emit(fiche.nom, "%s\nNiveau conseillé : %d" % [fiche.sous, fiche.niveau])
	_alerte(dt, d)


func _alerte(dt: float, d: float) -> void:
	if etat != Etat.CALME:
		_repos = _repos + dt if d > fiche.rayon + 60.0 else 0.0
		if _repos > 6.0:
			rendors()
			return
	match etat:
		Etat.CALME:
			for g in _gardes:
				if is_instance_valid(g.noeud) and g.noeud._alerte:
					bruit()
					return
		Etat.REPERE:
			if sirenes() > 0:
				_compte -= dt
				if _compte <= 0.0:
					etat = Etat.SIRENE
					_compte = 2.0
					_cri = 0.0
					monde.message.emit("La sirène ! Casse le mirador, ou d'autres arrivent.")
		Etat.SIRENE:
			if sirenes() == 0:
				etat = Etat.REPERE
				monde.message.emit("Sirène cassée : plus de renforts.")
				return
			_cri -= dt
			if _cri <= 0.0:
				_cri = 2.6
				Jeu.son("alarme", -8.0 - d * 0.1, 0.75)
			_compte -= dt
			if _compte <= 0.0 and vagues < fiche.renforts.size():
				_compte = ENTRE_RENFORTS
				for k: int in fiche.renforts[vagues].size():
					renfort(fiche.renforts[vagues][k], ou(randf() * 360.0, fiche.rayon * randf_range(0.25, 0.8)), 26.0 + 2.0 * k)
				vagues += 1


func gardes_debout() -> int:
	return _gardes.filter(func(g: Dictionary) -> bool: return is_instance_valid(g.noeud) and not g.noeud.vole).size()


## Un soldat de plus, qui descend en parachute vers ce poste.
func renfort(type: int, poste: Vector3, haut: float) -> void:
	_gardes.append({"type": type, "poste": poste, "noeud": null})
	_met_garde(_gardes[-1], haut)


## Il a semé tout le monde : le camp l'oublie, où qu'il soit.
func rendors() -> void:
	if etat == Etat.LIBRE:
		return
	etat = Etat.CALME
	for g in _gardes:
		if is_instance_valid(g.noeud):
			g.noeud._alerte = false


## Un coup, un mur qui tombe ou un garde qui l'a vu : tout le camp se réveille.
func bruit() -> void:
	if etat != Etat.CALME or not monde.en_jeu:
		return
	etat = Etat.REPERE
	_compte = ALARME
	if sirenes() > 0:
		monde.message.emit("Repéré ! La sirène va sonner.")


## Les gardes n'existent que lorsqu'on s'approche.
func _tient_gardes(d: float) -> void:
	for k in range(_gardes.size() - 1, -1, -1):
		var g := _gardes[k]
		if g.noeud != null and (not is_instance_valid(g.noeud) or g.noeud.vole):
			_gardes.remove_at(k)
		elif g.noeud == null and d < 105.0:
			_met_garde(g)
		elif g.noeud != null and d > 140.0:
			monde.retire_ennemi(g.noeud)
			g.noeud = null


func _met_garde(g: Dictionary, haut := 0.2) -> void:
	monde.ajoute_ennemi(g.poste + Vector3.UP * haut, g.type)
	g.noeud = monde.ennemis[-1]
	g.noeud.camp = self
	g.noeud.poste = g.poste


func _montre(oui: bool) -> void:
	_gouttes.visible = oui
	for l: Array in [batiments, maisons, miradors, _objets, gens]:
		for x: Variant in l:
			if is_instance_valid(x):
				x.visible = oui
	for x in _drapeaux:
		x.noeud.visible = oui


## Retire tout, sans rien casser.
func demonte() -> void:
	for g in _gardes:
		if is_instance_valid(g.noeud):
			monde.retire_ennemi(g.noeud)
	for b in batiments:
		monde.batiments.erase(b)
		b.queue_free()
	for s: Structure in miradors + [pompe]:
		monde.structures.erase(s)
		s.queue_free()
	for o in _objets:
		monde.objets.erase(o)
		o.queue_free()


# --- La libération -------------------------------------------------------------------

func _libere() -> void:
	etat = Etat.LIBRE
	var h := monde.heros
	h.vie = Heros.VIE_MAX
	h.carrure.points += int(fiche.muscle)
	monde.voisinage.calme(20.0)
	monde.butin.lache(Butin.Q.PIECE, entree().lerp(position, 0.4), fiche.pieces)
	monde.defi_annonce.emit("CAMP LIBÉRÉ !", "La couleur revient. +%d point%s de muscle" % [fiche.muscle, "s" if fiche.muscle > 1 else ""])
	Jeu.son("niveau", 2.0, 0.9)
	Jeu.vibre(120)
	for k in 26:  # Toute la couleur du bocal retombe en pluie.
		var a := k * 2.399963
		monde.destruction.debris(position + Vector3(cos(a), 4.0 + k * 0.15, sin(a)), Color.from_hsv(k / 26.0, 0.8, 1.0), Vector3(cos(a) * 9.0, 9.0 + k % 5 * 2.0, sin(a) * 9.0))
	for g in _gardes:  # Sans la pompe, plus rien ne remonte leur ressort.
		if is_instance_valid(g.noeud) and not g.noeud.vole:
			var p: Vector3 = g.noeud.position - position
			g.noeud.encaisse(99999.0, Vector3(p.x, 0, p.z).normalized() * 5.0 + Vector3.UP * 3.0)
	_gardes.clear()
	var bord: float = fiche.rayon + Camps.GRIS
	create_tween().tween_method(func(x: float) -> void: camps.peint(num, x), 0.0, bord + 4.0, VAGUE)
	_au_passage(bord)
	var tw := _gouttes.create_tween()
	tw.tween_property(_gouttes, "scale", Vector3.ONE * 0.01, 0.6)
	tw.tween_callback(_gouttes.multimesh.set.bind("visible_instance_count", 0))
	tw = _nuage.create_tween()
	tw.tween_property(_nuage, "scale", Vector3(1.7, 0.02, 1.7), 1.8).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(_nuage.hide)
	_arc_en_ciel()
	tw = create_tween()
	for k: int in 2 + num:
		tw.tween_interval(0.5 if k else VAGUE)
		tw.tween_callback(_pousse_maison.bind(k))
	tw.tween_callback(_guirlande)
	tw.tween_callback(func() -> void:
		revenus = true
		installe_habitants(true)
		monde.reprises.ajoute(entree(), "le camp libéré")
		monde.message.emit("Les habitants rentrent chez eux."))
	camps.libere.emit(self)


## Ce que la vague touche en passant : murs repeints, clôtures arrachées, drapeaux changés.
func _au_passage(bord: float) -> void:
	var quand := func(p: Vector3) -> float: return VAGUE * Vector2(p.x, p.z).distance_to(fiche.centre) / (bord + 4.0)
	for b in batiments:
		get_tree().create_timer(quand.call(b.position), false).timeout.connect(b.repeint)
	for s: Variant in miradors:
		if debout(s):
			get_tree().create_timer(quand.call(s.position), false).timeout.connect(func() -> void:
				if debout(s):
					s.s_ecroule(s.position - position))
	for k in _objets.size():
		var o: Variant = _objets[k]
		if not is_instance_valid(o) or o._parti:
			continue
		if o.quoi in ["grillage", "agglo", "interdit"]:
			var dehors: Vector3 = (o.position - position).normalized()
			create_tween().tween_callback(func() -> void:
				if is_instance_valid(o) and not o._parti:
					o.encaisse(999.0, dehors * 6.0 + Vector3.UP * 3.0, monde)).set_delay(quand.call(o.position))
	for k in _drapeaux.size():
		var x := _drapeaux[k]
		var toile: Node3D = x.toile
		var tw := toile.create_tween()
		tw.tween_interval(quand.call(x.noeud.global_position))
		tw.tween_property(toile, "scale:z", 0.05, 0.15)
		tw.tween_callback(_libere_drapeau.bind(k))
		tw.tween_property(toile, "scale:z", 1.0, 0.4).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func _libere_drapeau(k: int) -> void:
	_drapeaux[k].teinte.albedo_color = Color.from_hsv(fposmod(0.33 + k * 0.21, 1.0), 0.62, 0.95)
	for l in _drapeaux[k].toile.get_children():
		if l is Label3D:
			l.text = "♥"
			l.font = ThemeDB.fallback_font


## On le voit de toute la plaine : ici, c'est fait.
func _arc_en_ciel(anime := true) -> void:
	var f := Formes.new()
	const N := 28
	var r: float = fiche.rayon + 6.0
	for k in 6:
		var c := Color.from_hsv(k * 0.14, 0.72, 1.0)
		var r0 := r - k * 1.1
		for i in N:
			var p := []
			for d: Vector2i in [Vector2i(0, 0), Vector2i(1, 0), Vector2i(1, 1), Vector2i(0, 1)]:
				var a := PI * (i + d.x) / N
				p.append(Vector3(cos(a), sin(a), 0) * (r0 - d.y * 1.1))
			f.triangle(p[0], p[1], p[2], c)
			f.triangle(p[0], p[2], p[3], c)
	var n := f.noeud(false)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	m.vertex_color_use_as_albedo = true
	m.vertex_color_is_srgb = true
	m.albedo_color = Color(1, 1, 1, 0.72)
	n.material_override = m
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.rotation.y = deg_to_rad(fiche.cap)
	add_child(n)
	n.global_position = ou(180.0, fiche.rayon * 0.9) - Vector3.UP
	if anime:
		n.create_tween().tween_property(n, "scale", Vector3.ONE, 1.6).from(Vector3.ONE * 0.02).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT).set_delay(VAGUE * 0.6)


## Une vraie maison à drapeau vert, là où la vague est passée.
func _maison(k: int) -> Batiment:
	var rng := RandomNumberGenerator.new()
	rng.seed = 5 + num * 10 + k
	var p := ou(62.0 + 236.0 * k / (1 + num), fiche.rayon + 7.0)
	var murs := [Color(1.0, 0.87, 0.55), Color(1.0, 0.62, 0.5), Color(0.62, 0.88, 0.8), Color(0.85, 0.75, 1.0)]
	var toits := [Color(0.93, 0.27, 0.25), Color(0.2, 0.55, 0.78), Color(0.95, 0.6, 0.2), Color(0.3, 0.7, 0.45)]
	var b := _batiment(p, [4, 4, 2], Batiment.Mat.BOIS, murs[(k + num) % 4], toits[(k + num) % 4], true, rng)
	b.nom = "la maison"
	b.camp = Casse.Camp.VILLAGE
	maisons.append(b)
	return b


## Elle sort de terre.
func _pousse_maison(k: int) -> void:
	var b := _maison(k)
	var p := b.position
	monde.destruction.retire_gravats(p, 6.0)
	var h := monde.heros
	if b.boite_englobante().grow(1.0).has_point(h.position):  # Pas dans son salon.
		h.position = ou(62.0 + 236.0 * k / (1 + num), fiche.rayon - 1.0) + Vector3.UP * 0.3
	var bas := b.position - Vector3.UP * (b.taille.y * Batiment.T + 1.0)
	var haut := b.position
	b.deplace(Transform3D(Basis(), bas))
	var tw := b.create_tween()
	tw.tween_method(func(u: float) -> void: b.deplace(Transform3D(Basis(), bas.lerp(haut, u))), 0.0, 1.0, 0.9).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_callback(monde.voisinage.plante.bind(b))
	monde.destruction.poussiere(p + Vector3.UP * 0.4, 3.5, Color(0.95, 0.9, 0.75))
	Jeu.son("pret", -4.0, 0.8 + 0.12 * k)


## Des lampions autour de la place, là où était la pompe.
func _guirlande(anime := true) -> void:
	monde.destruction.retire_gravats(position, fiche.rayon * 0.6)  # On a balayé la place.
	const POTEAUX := 7
	var f := Formes.new()
	var r: float = fiche.rayon * 0.34
	for k in POTEAUX:
		var a := Vector3(sin(k * TAU / POTEAUX), 0, cos(k * TAU / POTEAUX)) * r
		var b := Vector3(sin((k + 1) * TAU / POTEAUX), 0, cos((k + 1) * TAU / POTEAUX)) * r
		f.cylindre(0.1, 0.07, 3.8, a + Vector3.UP * 1.9, Color(0.72, 0.46, 0.26), Vector3.ZERO, 6)
		var n := maxi(3, roundi(a.distance_to(b) / 1.1))
		for i in range(1, n):
			var u := float(i) / n
			f.boule(Vector3(0.2, 0.26, 0.2), a.lerp(b, u) + Vector3.UP * (3.6 - 2.6 * u * (1.0 - u)), Color.from_hsv(fposmod((k * n + i) * 0.17, 1.0), 0.7, 1.0), 7, 4)
	var n := f.noeud()
	add_child(n)
	if anime:
		n.create_tween().tween_property(n, "scale", Vector3.ONE, 0.7).from(Vector3(1, 0.02, 1)).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


## Ils arrivent des collines, en sautillant.
func installe_habitants(a_pied: bool) -> void:
	gens.clear()
	if not Figurine.active():
		return
	const ROBES := [[Color("e0669a"), Color("ffd166")], [Color("3aa17e"), Color("ff7a59")], [Color("2f7fc4"), Color("f2b632")], [Color("d9512c"), Color("7ad0c0")], [Color("8a4fb5"), Color("ff9a5c")]]
	for k: int in fiche.habitants:
		var x := Habitant.new()
		x.monde = monde
		x.teintes = ROBES[(k + num) % ROBES.size()]
		x.accueil = ACCUEIL
		var angle: float = (k - (fiche.habitants - 1) * 0.5) * 24.0
		var place := ou(angle, fiche.rayon * 0.5 + 1.5 * (k % 2))
		x.position = ou(angle * 0.8, fiche.rayon + Camps.GRIS + 4.0 + k * 1.6) if a_pied else place
		monde.add_child(x)
		x.scale = Vector3.ONE * (0.86 + 0.07 * (k * 2 % 3))
		if a_pied:
			x.but = place
		monde.habitants.append(x)
		gens.append(x)


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	return {"libre": etat == Etat.LIBRE, "vu": _vu, "vagues": vagues, "tour": defense.sauve() if defense else null, "gardes": _gardes.map(func(g: Dictionary) -> Array: return [g.type, g.poste]),
		"maisons": maisons.map(func(b: Batiment) -> Variant: return b.sauve())}


## Après les bâtiments, les objets et les structures. Un camp entamé redevient calme : on ne se réveille pas sous une sirène.
func charge(d: Dictionary) -> void:
	_vu = d.vu
	vagues = d.vagues
	if defense and d.get("tour"):
		defense.charge(d.tour)
	_gardes.clear()
	for g: Array in d.gardes:
		_gardes.append({"type": g[0], "poste": g[1], "noeud": null})
	if not d.libre:
		return
	etat = Etat.LIBRE
	camps.peint(num, fiche.rayon + Camps.GRIS + 4.0)
	_gouttes.multimesh.visible_instance_count = 0
	_nuage.hide()
	for b in batiments:
		b.repeint()
	for s: Variant in miradors:
		if debout(s):
			s.tombe = true
			monde.structures.erase(s)
			s.queue_free()
	for o: Variant in _objets:
		if is_instance_valid(o) and not o._parti and o.quoi in ["grillage", "agglo", "interdit"]:
			o._parti = true
			monde.objets.erase(o)
			o.queue_free()
	for k in _drapeaux.size():
		_libere_drapeau(k)
	_arc_en_ciel(false)
	for k: int in 2 + num:
		var b := _maison(k)
		if k < d.maisons.size():
			b.charge(d.maisons[k])
		monde.voisinage.plante(b)
	_guirlande(false)
	revenus = true
	installe_habitants(false)
