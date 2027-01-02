class_name PlanRegion
extends Control
## La carte de la région, plein écran : on la fait glisser, on l'agrandit à deux doigts, on touche un endroit.
## Rien n'y est recopié : le relief vient d'explore.gd, les routes, les bâtiments, les arbres et les lieux du monde en cours.
## L'écran autour (titre, compteurs, fiche de l'endroit) est dans plan_vue.gd.

signal choisi(r: Dictionary)  ## L'endroit touché, ou un dictionnaire vide.

enum G { REGION, LIEU, MYSTERE, CAMP, LIBRE, PORTAIL, BARRAGE, PASSAGE, CADEAU, COURSE, MAGASIN, STAND, COLIS, BORNE, PARLER, BUT, REPERE }

const ENCRE := Interface.ENCRE
const CREME := Interface.CREME
const JAUNE := Interface.JAUNE
const ROSE := Color(1.0, 0.42, 0.72)  ## Le repère du joueur, et sa flèche.
const CRAYON := Color(0.52, 0.36, 0.28)
const ZOOM_MAX := 5.0
const MARGE := 26.0
const DOIGT := 40.0  ## On touche une icône à cette distance.

var monde: Monde
var explore: Explore
var reperes: Array[Dictionary] = []  ## {p, genre, nom, mot, rang, coul} : le rang le plus petit gagne quand deux icônes se gênent.
var choix := {}
var zoom := 1.0
var centre := Vector2.ZERO
var _zoom_voulu := 1.0
var _centre_voulu := Vector2.ZERO
var _feuille := Control.new()  ## En mètres : x vers l'est, y vers le sud.
var _icones := Control.new()
var _matiere := ShaderMaterial.new()
var _arbres: MultiMeshInstance2D
var _doigts := {}  ## Doigt -> sa place.
var _depart := Vector2.ZERO
var _glisse := false
var _t := 0.0
var _vus: Array[Dictionary] = []  ## Ceux qui sont dessinés en ce moment, donc touchables.
var _police: Font = load("res://polices/LilitaOne.ttf")
var _titre: Font = load("res://polices/Bangers.ttf")


func _init(m: Monde) -> void:
	monde = m
	explore = m.contrees.explore


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	clip_contents = true
	_feuille.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_feuille)
	var carton := Control.new()
	carton.mouse_filter = MOUSE_FILTER_IGNORE
	carton.draw.connect(_dessine_carton.bind(carton))
	_feuille.add_child(carton)
	var sol := ColorRect.new()
	sol.mouse_filter = MOUSE_FILTER_IGNORE
	sol.position = monde.boite.position
	sol.size = monde.boite.size
	_matiere.shader = load("res://ombrages/plan.gdshader")
	var f := explore.fond()
	_matiere.set_shader_parameter("fond", f)
	_matiere.set_shader_parameter("points", f.get_size())
	_matiere.set_shader_parameter("voile", explore.voile())
	_matiere.set_shader_parameter("cases", Vector2(explore.nx, explore.nz))
	_matiere.set_shader_parameter("boite", Vector4(monde.boite.position.x, monde.boite.position.y, monde.boite.size.x, monde.boite.size.y))
	_matiere.set_shader_parameter("camps", monde.camps._zones)
	_matiere.set_shader_parameter("encrage", 0.0)
	create_tween().tween_method(func(v: float) -> void: _matiere.set_shader_parameter("encrage", v), 0.0, 1.0, 0.9).set_delay(0.35)
	sol.material = _matiere
	_feuille.add_child(sol)
	var dessin := Control.new()
	dessin.mouse_filter = MOUSE_FILTER_IGNORE
	dessin.draw.connect(_dessine_monde.bind(dessin))
	_feuille.add_child(dessin)
	_plante()
	_icones.mouse_filter = MOUSE_FILTER_IGNORE
	_icones.draw.connect(_dessine_icones)
	add_child(_icones)
	_icones.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_releve()
	zoom = zoom_min()
	_zoom_voulu = zoom
	centre = monde.boite.get_center()
	_centre_voulu = centre
	_cadre()


# --- Se promener sur la carte ------------------------------------------------------

func zoom_min() -> float:
	var s := size - Vector2.ONE * MARGE * 2.0
	return minf(s.x / monde.boite.size.x, s.y / monde.boite.size.y)


func vers_ecran(p: Vector2) -> Vector2:
	return (p - centre) * zoom + size / 2


func vers_monde(e: Vector2) -> Vector2:
	return (e - size / 2) / zoom + centre


## Agrandit en gardant sous le doigt ce qui y était.
func agrandit(facteur: float, autour := size / 2, vite := false) -> void:
	var z := clampf(_zoom_voulu * facteur, zoom_min(), zoom_min() * ZOOM_MAX)
	_centre_voulu += (autour - size / 2) * (1.0 / _zoom_voulu - 1.0 / z)
	_zoom_voulu = z
	_borne()
	if vite:
		zoom = _zoom_voulu
		centre = _centre_voulu


func va(p: Vector2, z := 0.0) -> void:
	_centre_voulu = p
	if z > 0.0:
		_zoom_voulu = clampf(z, zoom_min(), zoom_min() * ZOOM_MAX)
	_borne()


## La feuille ne quitte jamais l'écran.
func _borne() -> void:
	var b := monde.boite
	for a in 2:
		var reste: float = maxf(0.0, b.size[a] * 0.5 + MARGE / _zoom_voulu - size[a] * 0.5 / _zoom_voulu)
		_centre_voulu[a] = clampf(_centre_voulu[a], b.get_center()[a] - reste, b.get_center()[a] + reste)


func _cadre() -> void:
	_feuille.scale = Vector2.ONE * zoom
	_feuille.position = size / 2 - centre * zoom
	_arbres.visible = zoom > 1.25
	_arbres.modulate.a = smoothstep(1.25, 2.0, zoom)
	_icones.queue_redraw()


func _process(dt: float) -> void:
	_t += dt
	var k := 1.0 - exp(-dt * 14.0)
	zoom = lerpf(zoom, _zoom_voulu, k)
	centre = centre.lerp(_centre_voulu, k)
	_cadre()


func _gui_input(e: InputEvent) -> void:
	if e is InputEventScreenTouch:
		if e.pressed:
			if _doigts.is_empty():
				_depart = e.position
				_glisse = false
			else:
				_glisse = true
			_doigts[e.index] = e.position
		else:
			_doigts.erase(e.index)
			if not _glisse and _doigts.is_empty():
				touche(e.position)
		accept_event()
	elif e is InputEventScreenDrag and _doigts.has(e.index):
		var avant := _milieu()
		var ecart := _ecart()
		_doigts[e.index] = e.position
		if not _glisse and e.position.distance_to(_depart) > 14.0:
			_glisse = true
		if _glisse:
			_centre_voulu -= (_milieu() - avant) / _zoom_voulu
			if _doigts.size() > 1 and ecart > 20.0:
				agrandit(_ecart() / ecart, _milieu())
			_borne()
			zoom = _zoom_voulu
			centre = _centre_voulu
		accept_event()
	elif e is InputEventMouseButton and e.pressed and e.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN]:
		agrandit(1.25 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 0.8, e.position)
		accept_event()


func _milieu() -> Vector2:
	var m := Vector2.ZERO
	for p: Vector2 in _doigts.values():
		m += p / _doigts.size()
	return m


func _ecart() -> float:
	var l := _doigts.values()
	return (l[0] as Vector2).distance_to(l[1]) if l.size() > 1 else 0.0


## L'icône la plus proche du doigt ; sinon, l'endroit lui-même.
func touche(e: Vector2) -> void:
	var mieux := DOIGT
	var r := {}
	for x in _vus:
		var d := (x.e as Vector2).distance_to(e)
		if d < mieux:
			mieux = d
			r = x
	if r.is_empty():
		var p := vers_monde(e)
		if monde.boite.has_point(p) and choix.is_empty():
			r = {"p": p, "genre": G.REPERE, "nom": "Par là", "mot": "Un endroit comme un autre. Pour l'instant.", "rang": 0, "coul": ROSE}
	Jeu.son("clic")
	choix = r
	choisi.emit(r)


# --- Le relevé ---------------------------------------------------------------------

func _note(p: Vector2, genre: G, nom: String, mot: String, rang: int, coul: Color) -> void:
	reperes.append({"p": p, "genre": genre, "nom": nom, "mot": mot, "rang": rang, "coul": coul})


static func _plat(p: Vector3) -> Vector2:
	return Vector2(p.x, p.z)


func _releve() -> void:
	reperes.clear()
	var vus := monde.contrees.vus
	var panorama := vus.has("mont")  # D'en haut du mont, on a tout repéré.
	for z: Array in [[Village.PLACE, "LE HAMEAU"], [Vector2(0, (Vallon.SUD + Monde.FOND_Z) / 2), "LE VALLON"], [_plat(Montagne.SOMMET), "LE MONT BOBO"]]:
		if explore.connu(z[0]):
			_note(z[0], G.REGION, z[1], "", 5, CREME)
	for l: Array in Contrees.LIEUX:
		if vus.has(l[0]):
			_note(l[3], G.LIEU, l[1], l[2], 3, JAUNE)
		elif panorama or explore.connu(l[3]):
			_note(l[3], G.MYSTERE, "?", "Il y a quelque chose, par là. Va voir.", 4, Color(0.8, 0.77, 0.86))
	if monde.ferme and explore.connu(Ferme.COUR):
		_note(Ferme.COUR, G.LIEU, "LA FERME DE GASTON", "Une grange, un pré, du maïs. Gaston n'est jamais là.", 3, JAUNE)
	for c in monde.camps.liste:
		var f: Dictionary = c.fiche
		if c.etat == Camp.Etat.LIBRE:
			_note(f.centre, G.LIBRE, f.nom, "Libéré. L'herbe ne paie plus de loyer.", 3, Color(0.5, 0.85, 0.4))
		elif panorama or explore.connu(f.centre):
			_note(f.centre, G.CAMP, f.nom, "%s. Niveau conseillé : %d." % [f.sous, f.niveau], 2, Interface.ROUGE)
	for p in monde.portails:
		if p.vers != "" and Grotte.rang_de(p.vers) < 0 and explore.connu(_plat(p.global_position)):
			var ferme: String = p.verrou.call() if p.verrou.is_valid() else ""
			_note(_plat(p.global_position), G.PORTAIL, p.nom.to_upper(), ferme if ferme else "Une arche. De l'autre côté, c'est ailleurs.", 2, Mondes.teinte(p.vers))
	var g := monde.barrages
	for k: int in g.sur:
		if k < g.lieux.size() and not g.lieux[k].ouvert and explore.connu(Barrages.LIEUX[k].bord):
			_note(Barrages.LIEUX[k].bord, G.BARRAGE, String(Barrages.LIEUX[k].nom).to_upper(), "%s. %s." % [Barrages.LIEUX[k].mur, "Tu as de quoi passer" if g.lieux[k].outil else Barrages.LIEUX[k].source], 4, Color(1.0, 0.55, 0.3))
	for k in monde.passages.lieux.size():
		var l := monde.passages.lieux[k]
		var f: Dictionary = Passages.LIEUX[k]
		if l.pris or not (l.annonce or l.ouvert):
			continue
		var p := _plat(l.noeud.global_position) if is_instance_valid(l.noeud) else f.bord as Vector2
		if l.ouvert:
			_note(p, G.CADEAU, String(f.nom).to_upper(), "C'est ouvert, et il reste un cadeau au fond.", 6, Color(0.5, 0.85, 0.4))
		else:
			_note(p, G.PASSAGE, String(f.nom).to_upper(), "%s. %s" % [f.mur, "Tu peux le casser !" if monde.passages.peut(k) else "Il te manque quelque chose."], 6, Color(0.72, 0.6, 0.95))
	for d in monde.plaine.defis:
		if not d.portes.is_empty() and explore.connu(_plat(d.portes[0].origin)):
			_note(_plat(d.portes[0].origin), G.COURSE, String(d.nom).to_upper(), "Une course de planche. Déjà terminée, mais rien n'empêche d'aller plus vite." if d.fini else "Une course de planche.", 6, CREME)
	for m in monde.magasins:
		if explore.connu(_plat(m.global_position)):
			_note(_plat(m.global_position), G.MAGASIN, m.enseigne.to_upper(), "De quoi dépenser tes pièces.", 7, Color(1.0, 0.68, 0.4))
	if monde.guichet and explore.connu(_plat(monde.guichet.global_position)):
		_note(_plat(monde.guichet.global_position), G.STAND, "LES DÉFIS", "Le stand des défis de destruction.", 7, Color(0.45, 0.75, 0.9))
	if monde.livraisons.is_inside_tree() and explore.connu(Livraisons.COMPTOIR):
		_note(Livraisons.COMPTOIR, G.COLIS, "LES LIVRAISONS", "Une poule, un comptoir, des colis fragiles.", 7, Color(0.95, 0.8, 0.6))
	for b in monde.reprises.points:
		if b.passe > 0 and b.nom != "le départ":
			_note(_plat(b.pos), G.BORNE, "BORNE DE REMONTAGE", "Ici, on te remonte quand ton ressort est à plat.", 8, Color(1.0, 0.82, 0.25))
	if monde.quetes.ouvertes():
		for q in monde.quetes.liste:
			if q.etat == Quete.Etat.PROPOSEE and not q.donneur.is_empty():
				var p := _plat(q.donneur.ou.call())
				if explore.connu(p):
					_note(p, G.PARLER, String(q.donneur.nom).to_upper(), "A quelque chose à te demander.", 6, QuetesVue.BLEU)
	var but := objectif()
	if not but.is_empty():
		reperes.append(but)
	if explore.repere != Vector2.INF:
		_note(explore.repere, G.REPERE, "TON REPÈRE", "La flèche rose y mène.", 0, ROSE)
	reperes.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.rang < b.rang)


## Là où mène la quête suivie, comme la flèche de l'écran de jeu.
func objectif() -> Dictionary:
	var q := monde.quetes.en_vue()
	if q:
		var but: Variant = q.but()
		return {"p": _plat(but), "genre": G.BUT, "nom": q.nom.to_upper(), "mot": q.objectif(), "rang": 1, "coul": QuetesVue.BLEU} if but != null else {}
	if is_instance_valid(monde.cible) and not monde.fini:
		return {"p": _plat(monde.cible.global_position), "genre": G.BUT, "nom": "TA QUÊTE", "mot": monde._objectif, "rang": 1, "coul": JAUNE}
	return {}


# --- Le dessin, en mètres ------------------------------------------------------------

## La carte est posée au fond du carton.
func _dessine_carton(c: Control) -> void:
	RenderingServer.canvas_item_set_custom_rect(c.get_canvas_item(), true, monde.boite.grow(40))
	var b := monde.boite
	c.draw_rect(b.grow(17), ENCRE)
	c.draw_rect(b.grow(14), Color(0.83, 0.62, 0.42))
	c.draw_rect(b.grow(14).grow_individual(0, -b.size.y - 14, 0, 0), Color(0.72, 0.51, 0.35))
	c.draw_rect(b.grow(3.5), ENCRE)


func _dessine_monde(c: Control) -> void:
	RenderingServer.canvas_item_set_custom_rect(c.get_canvas_item(), true, monde.boite.grow(40))  # Sans quoi les routes disparaissent quand on agrandit loin du hameau.
	for e in monde.eau.corps:
		if e.quoi == "lac":
			var r := Eau.rive(e, 40)
			if explore.connu(Vector2(e.x, e.z)):
				c.draw_colored_polygon(r, Color(0.3, 0.72, 0.95))
				r.append(r[0])
				c.draw_polyline(r, ENCRE, 1.6, true)
		elif e.quoi == "riviere":
			_trace(c, Eau.trace(e), float(e.l), Color(0.3, 0.72, 0.95))
	for r: Dictionary in monde.sol._routes:  # Les rues du hameau et le sentier du vallon, pavé par pavé.
		var coins := _coins(r)
		if coins.size() > 2 and explore.connu(_milieu_de(coins)):
			c.draw_colored_polygon(coins, Color(r.c, 1.0))
	for passe in 2:  # Tous les bords d'abord : aux carrefours, rien ne barre la route.
		for r in Plaine.toutes_les_routes():
			var pts: PackedVector2Array = r.pts.duplicate()
			if r.ferme:
				pts.append(pts[0])
			_trace(c, pts, maxf(r.demi * 1.7, 5.0), Color(0.99, 0.93, 0.78) if r.demi > 3.0 else Color(0.9, 0.7, 0.47), passe)
	if monde.ferme:
		_ferme(c)
	for b in monde.batiments:
		if is_instance_valid(b):
			_maison(c, b)


## La ferme de Gaston : ses chemins, le maïs en rangs, la clôture du pré.
func _ferme(c: Control) -> void:
	for l: Array in Ferme.CHEMINS:  # Comme les rues du hameau, sans bord.
		_trace(c, Plaine.spline(l[0], false, 1.25), l[1] * 2.0, Village.SABLE, 1)
	var vu := func(r: Rect2) -> bool: return explore.connu(r.get_center()) or explore.connu(r.position) or explore.connu(r.end)
	var r := Ferme.MAIS
	if vu.call(r):
		c.draw_rect(r.grow(1.0), ENCRE)
		c.draw_rect(r, Color(0.45, 0.72, 0.3))
		var x := r.position.x + 1.2
		while x < r.end.x:
			c.draw_line(Vector2(x, r.position.y + 0.8), Vector2(x, r.end.y - 0.8), Color(0.98, 0.82, 0.36), 1.3, true)
			x += 2.6
	if vu.call(Ferme.PRE):
		var p := Ferme.PRE
		var bord := PackedVector2Array([Vector2(-19, p.position.y), Vector2(p.end.x, p.position.y), p.end, Vector2(p.position.x, p.end.y), p.position, Vector2(-27, p.position.y)])
		c.draw_polyline(bord, ENCRE, 2.0, true)
		c.draw_polyline(bord, Color(0.72, 0.42, 0.28), 1.0, true)
		for v: Array in Ferme.VACHES:
			c.draw_circle(Vector2(v[0], v[1]), 1.5, ENCRE)
			c.draw_circle(Vector2(v[0], v[1]), 1.1, Color.WHITE)


static func _milieu_de(pts: PackedVector2Array) -> Vector2:
	var m := Vector2.ZERO
	for p in pts:
		m += p / pts.size()
	return m


## Les coins d'un pavé, d'après ses bords (voir Sol.pave).
static func _coins(r: Dictionary) -> PackedVector2Array:
	var l := PackedVector2Array()
	if not r.has("plans"):
		var q: Rect2 = r.r
		return [q.position, Vector2(q.end.x, q.position.y), q.end, Vector2(q.position.x, q.end.y)]
	var n: int = r.plans.size()
	for k in n:
		var a: Plane = r.plans[k]
		var b: Plane = r.plans[(k + 1) % n]
		var d := a.normal.x * b.normal.z - a.normal.z * b.normal.x
		if absf(d) < 0.001:
			return PackedVector2Array()
		l.append(Vector2(a.d * b.normal.z - b.d * a.normal.z, a.normal.x * b.d - b.normal.x * a.d) / d)
	return l


## Un chemin : plein là où il est passé, un trait de crayon ailleurs. passe : 0 le bord, 1 le dessus, -1 les deux.
func _trace(c: Control, pts: PackedVector2Array, large: float, coul: Color, passe := -1) -> void:
	var bout := PackedVector2Array()
	var su := explore.connu(pts[0])
	for k in pts.size():
		bout.append(pts[k])
		var ici := explore.connu(pts[k])
		if ici == su and k < pts.size() - 1:
			continue
		if bout.size() > 1:
			if not su:
				if passe != 1:
					c.draw_polyline(bout, Color(CRAYON, 0.4), 2.2, true)
			else:
				if passe != 1:
					c.draw_polyline(bout, ENCRE, large + 3.0, true)
				if passe != 0:
					c.draw_polyline(bout, coul, large, true)
		su = ici
		bout = PackedVector2Array([pts[k]])


func _maison(c: Control, b: Batiment) -> void:
	var p := _plat(b.global_position)
	if b.taille == Vector3i.ZERO or not explore.connu(p):
		return
	var demi := Vector2(b.taille.x, b.taille.z) * b.cote * 0.5
	if b.detruit:  # Un petit tas de gravats.
		for k in 4:
			c.draw_circle(p + Vector2.from_angle(k * 1.7 + p.x) * demi.x * 0.45, demi.x * 0.24, Color(0.42, 0.34, 0.42))
		return
	var coul: Color = b.couleurs[b.couleurs.size() - 1] if b.couleurs.size() else Color.WHITE
	c.draw_rect(Rect2(p - demi, demi * 2.0).grow(1.0), ENCRE)
	c.draw_rect(Rect2(p - demi, demi * 2.0), Color(coul, 1.0))
	c.draw_rect(Rect2(p - demi, Vector2(demi.x * 2.0, demi.y)), Color(coul.lightened(0.22), 1.0))  # Le pan de toit à la lumière.


## Les arbres debout, d'un seul dessin.
func _plante() -> void:
	var s := PackedVector3Array()
	var t := PackedColorArray()
	for rond: Array in [[2.7, Vector2.ZERO, ENCRE], [2.2, Vector2.ZERO, Color(0.78, 0.74, 0.9)], [1.5, Vector2(-0.45, -0.45), Color.WHITE]]:
		for k in 8:
			for p: Vector2 in [Vector2.ZERO, Vector2.from_angle(k * TAU / 8), Vector2.from_angle((k + 1) * TAU / 8)]:
				s.append(Vector3(p.x * rond[0] + rond[1].x, p.y * rond[0] + rond[1].y, 0))
				t.append(rond[2])
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = s
	a[Mesh.ARRAY_COLOR] = t
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	var l := monde.plaine.arbres.filter(func(x: Dictionary) -> bool: return x.vivant and explore.connu(_plat(x.p)))
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_2D
	mm.use_colors = true
	mm.mesh = m
	mm.instance_count = l.size()
	for k in l.size():
		var p := _plat(l[k].p)
		var c := monde.plaine.couleur(p.x, 0.0, p.y, 1.0)
		mm.set_instance_transform_2d(k, Transform2D(0.0, Vector2.ONE * clampf(l[k].e * 0.75, 0.8, 1.7), 0.0, p))
		mm.set_instance_color(k, Color(c.darkened(0.12), 1.0))
	_arbres = MultiMeshInstance2D.new()
	_arbres.multimesh = mm
	_feuille.add_child(_arbres)


# --- Les icônes, à taille fixe ----------------------------------------------------------

func _mot(p: Vector2, t: String, taille: int, coul: Color, police: Font = null) -> void:
	var f := police if police else _police
	var l := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	var o := p + Vector2(-l / 2, taille * 0.35)
	_icones.draw_string_outline(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, maxi(6, taille / 3), ENCRE)
	_icones.draw_string(f, o, t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, coul)


func _rayon(genre: G) -> float:
	return 17.0 if genre <= G.PORTAIL or genre == G.PARLER else 13.0


func _dessine_icones() -> void:
	_vus.clear()
	var pris: Array[Rect2] = []
	var moi := vers_ecran(explore.ou())
	pris.append(Rect2(moi - Vector2.ONE * 15, Vector2.ONE * 30))
	var loin := zoom / zoom_min()
	for r in reperes:
		var e := vers_ecran(r.p)
		if not Rect2(Vector2.ZERO, size).grow(40).has_point(e):
			continue
		if r.genre == G.REGION:
			continue
		if r.rang > 5 and loin < 1.6:  # Les petites choses, seulement de près.
			continue
		var rayon := _rayon(r.genre)
		var boite := Rect2(e - Vector2.ONE * rayon, Vector2.ONE * rayon * 2.0)
		var epingle: bool = r.genre in [G.BUT, G.REPERE]
		if epingle:
			boite = Rect2(e + Vector2(-14, -40), Vector2(28, 40))
		elif pris.any(func(q: Rect2) -> bool: return q.grow(-4).intersects(boite)):
			continue
		pris.append(boite)
		r.e = boite.get_center()
		_vus.append(r)
	for k in range(_vus.size() - 1, -1, -1):
		_icone(_vus[k])
	_moi(moi)
	# Les noms ensuite, là où il reste de la place.
	for r in reperes:
		var region: bool = r.genre == G.REGION
		if not region and not r in _vus or r.genre in [G.MYSTERE, G.REPERE, G.BUT]:
			continue
		if region and loin > 3.4:
			continue
		var taille := 19 if region else 15
		var police := _titre if region else _police
		var l := police.get_string_size(r.nom, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
		var e := vers_ecran(r.p)
		for dessous: float in ([0.0, 30.0, -30.0] if region else [_rayon(r.genre) + 13.0, -_rayon(r.genre) - 12.0]):
			var p := e + Vector2(0, dessous)
			var b := Rect2(p - Vector2(l / 2 + 3, 9), Vector2(l + 6, 18))
			if pris.any(func(q: Rect2) -> bool: return q.intersects(b)):
				continue
			pris.append(b)
			_mot(p, r.nom, taille, CREME if r.genre != G.CAMP else Color(1.0, 0.72, 0.66), police)
			break


func _rond(p: Vector2, r: float, coul: Color) -> void:
	_icones.draw_circle(p + Vector2(0, 2.5), r + 2.5, ENCRE, true, -1, true)
	_icones.draw_circle(p, r, coul, true, -1, true)


func _forme(pts: Array, o: Vector2, coul: Color, e := 1.0) -> void:
	var l := PackedVector2Array()
	for p: Array in pts:
		l.append(o + Vector2(p[0], p[1]) * e)
	_icones.draw_colored_polygon(l, coul)


func _etoile(o: Vector2, r: float, coul: Color) -> void:
	var l := []
	for k in 10:
		var v := Vector2.from_angle(-PI / 2 + k * PI / 5) * (r if k % 2 == 0 else r * 0.48)
		l.append([v.x, v.y])
	_forme(l, o, coul)


func _icone(r: Dictionary) -> void:
	var e: Vector2 = r.e
	var c := _icones
	var vise: bool = not choix.is_empty() and choix.p == r.p and choix.genre == r.genre
	if r.genre in [G.BUT, G.REPERE]:
		_epingle(vers_ecran(r.p), r.coul, r.genre == G.BUT)
		return
	var n := _rayon(r.genre) + (3.0 + 1.5 * sin(_t * 7.0) if vise else 0.0)
	var k := n / 17.0
	if vise:
		c.draw_circle(e + Vector2(0, 1), n + 7.0, CREME, true, -1, true)
	_rond(e, n, r.coul)
	match int(r.genre):
		G.LIEU: _etoile(e + Vector2(0, 0.5), 11.5 * k, ENCRE)
		G.MYSTERE: _mot(e, "?", 24, CREME, _titre)
		G.CAMP:  # Une usine qui fume.
			_forme([[-10, 8], [-10, -1], [-4, -5], [-4, -1], [2, -5], [2, -1], [5, -1], [5, -10], [9, -10], [9, 8]], e, ENCRE, k)
		G.LIBRE: c.draw_polyline(PackedVector2Array([e + Vector2(-8, 0) * k, e + Vector2(-2, 6) * k, e + Vector2(8, -7) * k]), ENCRE, 5.0, true)
		G.PORTAIL:
			c.draw_circle(e + Vector2(0, -2) * k, 9.5 * k, ENCRE, true, -1, true)
			c.draw_rect(Rect2(e + Vector2(-9.5, -2) * k, Vector2(19, 11) * k), ENCRE)
			c.draw_circle(e + Vector2(0, -1) * k, 5.2 * k, r.coul, true, -1, true)
			c.draw_rect(Rect2(e + Vector2(-5.2, -1) * k, Vector2(10.4, 10) * k), r.coul)
		G.BARRAGE, G.PASSAGE:
			c.draw_arc(e + Vector2(0, -2) * k, 5.5 * k, PI, TAU, 14, ENCRE, 3.5 * k, true)
			c.draw_rect(Rect2(e + Vector2(-8, -2) * k, Vector2(16, 11) * k), ENCRE)
		G.CADEAU:
			c.draw_rect(Rect2(e + Vector2(-9, -4) * k, Vector2(18, 13) * k), ENCRE)
			c.draw_rect(Rect2(e + Vector2(-2, -4) * k, Vector2(4, 13) * k), r.coul)
			for s: float in [-1.0, 1.0]:
				c.draw_circle(e + Vector2(4 * s, -7) * k, 3.5 * k, ENCRE, true, -1, true)
		G.COURSE:
			c.draw_rect(Rect2(e + Vector2(-9, -10) * k, Vector2(3, 20) * k), ENCRE)
			for x in 3:
				for y in 2:
					if (x + y) % 2 == 0:
						c.draw_rect(Rect2(e + Vector2(-6 + x * 5, -9 + y * 5) * k, Vector2(5, 5) * k), ENCRE)
		G.MAGASIN:
			_forme([[-9, -3], [9, -3], [7, 10], [-7, 10]], e, ENCRE, k)
			c.draw_arc(e + Vector2(0, -3) * k, 5.0 * k, PI, TAU, 12, ENCRE, 2.6 * k, true)
		G.STAND:
			c.draw_circle(e, 9.5 * k, ENCRE, true, -1, true)
			c.draw_circle(e, 6.0 * k, CREME, true, -1, true)
			c.draw_circle(e, 3.0 * k, Interface.ROUGE, true, -1, true)
		G.COLIS:
			c.draw_rect(Rect2(e + Vector2(-9, -8) * k, Vector2(18, 16) * k), ENCRE)
			c.draw_rect(Rect2(e + Vector2(-2, -8) * k, Vector2(4, 16) * k), r.coul)
			c.draw_rect(Rect2(e + Vector2(-9, -3) * k, Vector2(18, 2.5) * k), r.coul)
		G.BORNE:  # Sa grande clé.
			for s: float in [-1.0, 1.0]:
				c.draw_circle(e + Vector2(4.5 * s, -4) * k, 5.0 * k, ENCRE, true, -1, true)
			c.draw_rect(Rect2(e + Vector2(-1.8, -4) * k, Vector2(3.6, 14) * k), ENCRE)
		G.PARLER: _mot(e, "!", 26, CREME, _titre)


## Une épingle plantée dans la carte. Celle de la quête sautille.
func _epingle(p: Vector2, coul: Color, saute: bool) -> void:
	var c := _icones
	c.draw_circle(p, 4.0, Color(ENCRE, 0.5), true, -1, true)
	var o := p - Vector2(0, 27 + (4.0 * absf(sin(_t * 3.6)) if saute else 0.0))
	_forme([[-13.5, 4], [13.5, 4], [0, 27]], o, ENCRE)
	c.draw_circle(o, 15.5, ENCRE, true, -1, true)
	_forme([[-9.5, 5], [9.5, 5], [0, 20]], o, coul)
	c.draw_circle(o, 12.0, coul, true, -1, true)
	c.draw_circle(o, 5.0, CREME if not saute else ENCRE, true, -1, true)


## Le héros : une flèche qui montre où il regarde.
func _moi(p: Vector2) -> void:
	var pouls := fposmod(_t * 0.7, 1.0)
	_icones.draw_arc(p, 14.0 + 26.0 * pouls, 0, TAU, 40, Color(CREME, 1.0 - pouls), 4.0, true)
	var a := -monde.heros._cap
	for passe: Array in [[1.0, ENCRE], [0.66, Color(1.0, 0.95, 0.5)]]:
		var l := PackedVector2Array()
		for q: Vector2 in [Vector2(0, -23), Vector2(17, 17), Vector2(0, 9), Vector2(-17, 17)]:
			l.append(p + (q * passe[0]).rotated(a))
		_icones.draw_colored_polygon(l, passe[1])
