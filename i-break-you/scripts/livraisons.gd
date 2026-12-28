class_name Livraisons
extends Node3D
## Les livraisons fragiles : une cargaison en équilibre sur la tête d'Ibrek, la planche, et rien à casser pour une fois.
## La cargaison est une masse au bout d'un ressort : tout ce qui change la vitesse (gaz, frein, virage, bosse, choc)
## la fait pencher, et elle continue sur son élan. Au-delà de 1, un morceau tombe. L'écran est dans livraisons_vue.gd.

signal finie(bilan: Dictionary)

enum L { OEUFS, GATEAU, BOMBE }
enum Fin { LIVREE, RATEE }

## route : le tracé conseillé, en flèches au sol. raideur, frottement et poids règlent le balancement.
const CATALOGUE := [
	{"nom": "Les œufs de Josette", "pour": "Huguette", "ou": "dans la clairière du Bois aux Mille Bosses", "conseil": "Doucement entre les sapins.",
		"unites": 6, "unite": ["œuf", "œufs"], "raideur": 6.5, "frottement": 0.3, "poids": 1.12, "prix": 4, "or": 32.0, "argent": 45.0,
		"route": [Vector2(114, -43), Vector2(140, -58), Vector2(178, -78), Vector2(212, -85), Vector2(250, -102), Vector2(288, -120), Vector2(318, -108),
			Vector2(340, -132), Vector2(328, -160), Vector2(350, -182), Vector2(376, -166), Vector2(369, -138), Vector2(380, -139)], "chez": Vector2(388.5, -142)},
	{"nom": "La pièce montée", "pour": "Berthe", "ou": "au milieu des Quenottes", "conseil": "Elle penche lentement, et longtemps.",
		"unites": 5, "unite": ["étage", "étages"], "raideur": 4.4, "frottement": 0.24, "poids": 0.82, "prix": 6, "or": 20.0, "argent": 30.0,
		"route": [Vector2(114, -43), Vector2(135, -75), Vector2(148, -115), Vector2(152, -160), Vector2(168, -202), Vector2(200, -218), Vector2(224, -238),
			Vector2(217, -256)], "chez": Vector2(212, -264)},
	{"nom": "Un cadeau pour NORMA", "pour": "NORMA", "ou": "au guichet, de l'autre côté du bois", "conseil": "Ça fait tic tac. C'est normal.",
		"unites": 3, "unite": ["mèche", "mèches"], "raideur": 7.6, "frottement": 0.26, "poids": 1.22, "prix": 12, "or": 47.0, "argent": 66.0,
		"route": [Vector2(114, -43), Vector2(140, -58), Vector2(178, -78), Vector2(212, -85), Vector2(250, -102), Vector2(288, -120), Vector2(318, -108),
			Vector2(340, -132), Vector2(328, -160), Vector2(350, -182), Vector2(376, -166), Vector2(368, -134), Vector2(392, -112), Vector2(414, -134),
			Vector2(402, -166), Vector2(424, -196), Vector2(424, -222), Vector2(402, -244)], "chez": Vector2(393, -252)},
]
const COMPTOIR := Vector2(117, -33.5)
const PORTEE := 13.0
const ARRIVEE := 6.0  ## Rayon du rond d'arrivée.
const DOUX := 6.0  ## Il faut presque s'arrêter pour livrer.
const FUITE := 2.6  ## Temps pour s'éloigner du cadeau de NORMA.
const AMENDE := 2  ## Pièces retenues par chose cassée en route.
const GRAVITE := 22.0
const BLANC := Color(1.0, 0.96, 0.87)
const OSIER := Color(0.8, 0.56, 0.3)

var monde: Monde
var active := -1  ## La livraison en cours, ou -1.
var reste := 0
var temps := 0.0
var partie := false  ## Le chrono attend qu'il démarre.
var casses := 0
var penche := Vector3.ZERO  ## x et z : de combien elle penche ; y : tassement. Longueur 1 = ça tombe.
var frein_demande := false  ## Il est arrivé, mais trop vite.
var livreurs: Array[Habitant] = []
var _elan := Vector3.ZERO
var _avant := Vector3.ZERO
var _repit := 0.0
var _frappait := false
var _charge := Node3D.new()  ## Ce qu'il porte sur la tête.
var _morceaux: Array[Node3D] = []
var _chutes: Array[Dictionary] = []
var _taches: Array[Node3D] = []
var _fleches := MeshInstance3D.new()
var _depot: Array[Objet] = []
var _t := 0.0
var _annonce := false
var _ordre := 0  ## Change à chaque départ : une fin en attente ne vaut plus rien.


## Tous les tracés, pour que la forêt et les rochers leur laissent la place.
static func traces() -> Array[PackedVector2Array]:
	var l: Array[PackedVector2Array] = []
	for c: Dictionary in CATALOGUE:
		l.append(Plaine.spline(c.route, false, 3.0))
	return l


static func dure(l: float) -> String:
	return "%d m" % (roundi(l / 10.0) * 10)


static func longueur(k: int) -> float:
	var l := 0.0
	var pts := Plaine.spline(CATALOGUE[k].route, false, 3.0)
	for i in pts.size() - 1:
		l += pts[i].distance_to(pts[i + 1])
	return l


func _ready() -> void:
	process_priority = 20  # Après le héros : elle suit sa tête, déjà posée.
	add_child(_charge)
	_charge.visible = false
	_fleches.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_fleches)
	_pose_comptoir()
	_pose_table(CATALOGUE[L.OEUFS].chez, Color(0.95, 0.4, 0.42))
	_pose_table(CATALOGUE[L.GATEAU].chez, Color(0.98, 0.72, 0.82))
	_pose_depot()


func sol(p: Vector2, plus := 0.0) -> Vector3:
	return Vector3(p.x, monde.hauteur(p.x, p.y) + plus, p.y)


func fin_de(k: int) -> Vector3:
	return sol(CATALOGUE[k].route[-1])


# --- Décor ---------------------------------------------------------------------

func _solide(taille: Vector3, ou: Transform3D) -> void:
	var c := StaticBody3D.new()
	c.collision_layer = 1
	c.collision_mask = 0
	var f := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = taille
	f.shape = b
	f.position.y = taille.y * 0.5
	c.add_child(f)
	c.transform = ou
	add_child(c)


## Le comptoir de Josette, à l'entrée de la plaine, tenu par sa poule.
func _pose_comptoir() -> void:
	var bois := Color(0.72, 0.46, 0.26)
	var f := Formes.new().boite(Vector3(3.6, 1.0, 1.0), Vector3(0, 0.5, 0), bois).boite(Vector3(4.0, 0.14, 1.3), Vector3(0, 1.05, 0), bois.lightened(0.25))
	for x: float in [-1.85, 1.85]:
		f.boite(Vector3(0.16, 4.0, 0.16), Vector3(x, 2.0, 0.5), bois.darkened(0.15))
	f.boite(Vector3(4.5, 1.15, 0.14), Vector3(0, 3.7, 0.4), Color(0.24, 0.2, 0.4))
	# Le nid et la poule.
	var paille := Color(0.96, 0.8, 0.36)
	f.cylindre(0.5, 0.66, 0.26, Vector3(0.7, 1.25, 0), paille, Vector3.ZERO, 11)
	f.lisse().boule(Vector3(0.5, 0.44, 0.58), Vector3(0.7, 1.68, 0), Color(0.99, 0.97, 0.92), 12, 7)
	f.boule(Vector3(0.24, 0.3, 0.24), Vector3(0.7, 2.12, -0.42), Color(0.99, 0.97, 0.92), 10, 6)
	f.boule(Vector3(0.18, 0.34, 0.24), Vector3(0.7, 1.98, 0.55), Color(0.93, 0.88, 0.8), 8, 5)
	for y: float in [0.0, 0.12, 0.24]:
		f.boule(Vector3(0.05, 0.11, 0.09), Vector3(0.7, 2.44 - y * 0.35, -0.5 + y), Color(0.93, 0.2, 0.2), 6, 4)
	f.cylindre(0.09, 0.0, 0.24, Vector3(0.7, 2.1, -0.74), Color(1.0, 0.66, 0.15), Vector3(-PI / 2, 0, 0), 5)
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3(0.05, 0.07, 0.05), Vector3(0.7 + 0.15 * s, 2.2, -0.6), Color(0.1, 0.07, 0.17), 6, 4)
	_dessine_panier(f, Vector3(-0.85, 1.12, 0), 0.8)
	for k in 5:
		f.boule(Vector3(0.17, 0.22, 0.17), Vector3(-0.85, 1.52, 0) + Vector3(cos(k * TAU / 5), 0, sin(k * TAU / 5)) * 0.25, BLANC if k % 2 else Color(0.96, 0.8, 0.62), 9, 6)
	var n := f.noeud()
	n.position = sol(COMPTOIR, -0.05)
	n.rotation.y = 0.5
	add_child(n)
	_solide(Vector3(3.8, 1.3, 1.2), n.transform)
	for x: Array in [["LIVRAISONS", 92, 0.27], ["fragiles, dit la poule", 46, -0.29]]:
		var l := Label3D.new()
		l.text = x[0]
		l.font = load("res://polices/LilitaOne.ttf")
		l.font_size = x[1]
		l.outline_size = 0
		l.pixel_size = 0.0068
		l.modulate = Color(1.0, 0.85, 0.3) if x[1] > 50 else BLANC
		l.position = Vector3(0, 3.7 + x[2] * 0.85, 0.32)
		l.rotation.y = PI
		n.add_child(l)


func _pose_table(ou: Vector2, nappe: Color) -> void:
	var f := Formes.new().cylindre(1.05, 1.05, 0.12, Vector3(0, 1.0, 0), nappe, Vector3.ZERO, 14).cylindre(1.12, 1.05, 0.3, Vector3(0, 0.84, 0), nappe.lightened(0.45), Vector3.ZERO, 14) \
		.cylindre(0.1, 0.1, 0.9, Vector3(0, 0.45, 0), Color(0.6, 0.4, 0.25)).cylindre(0.5, 0.2, 0.12, Vector3(0, 0.06, 0), Color(0.6, 0.4, 0.25), Vector3.ZERO, 9) \
		.cylindre(0.06, 0.06, 2.9, Vector3(0, 2.4, 0), Color(0.95, 0.93, 0.88), Vector3.ZERO, 6)
	for k in 10:  # Le parasol, en dix quartiers.
		var a := k * TAU / 10
		var b := (k + 1) * TAU / 10
		var c := nappe if k % 2 else BLANC
		var haut := Vector3(0, 4.35, 0)
		var p := Vector3(cos(a) * 2.2, 3.45, sin(a) * 2.2)
		var q := Vector3(cos(b) * 2.2, 3.45, sin(b) * 2.2)
		f.triangle(haut, p, q, c)
		f.triangle(haut, q, p, c.darkened(0.2))
	var n := f.noeud()
	n.position = sol(ou, -0.05)
	add_child(n)
	_solide(Vector3(1.5, 1.1, 1.5), n.transform)


## Ce qui attend le cadeau. Reconstruit à chaque départ : il ne tient jamais longtemps.
func _pose_depot() -> void:
	for o in _depot:
		if is_instance_valid(o) and not o._parti:
			monde.objets.erase(o)
			o.queue_free()
	_depot.clear()
	var c: Vector2 = CATALOGUE[L.BOMBE].chez
	var d: Vector2 = (c - Vector2(CATALOGUE[L.BOMBE].route[-1])).normalized()
	var t := d.orthogonal()
	var rot := atan2(-d.x, -d.y)
	for x: Array in [["fourgon", d * 5.5 + t * 3.6, rot + 1.3], ["fourgon", d * 5.0 - t * 4.0, rot - 1.1], ["benne", d * 1.8 + t * 5.2, rot + 0.3],
			["barriere", d * 1.4 + t * 1.4, rot], ["barriere", d * 1.4 - t * 2.4, rot], ["caisse", d * 3.4 + t * 0.4, 0.4], ["caisse", d * 3.8 - t * 1.0, 1.1], ["direction", -t * 4.4 - d * 0.6, rot]]:
		var p: Vector2 = c + x[1]
		var o := monde._objet(x[0], p.x, p.y, x[2])
		if x[0] == "direction":
			o.ecris("Colis suspects\nmerci de sonner", "Guichet NORMA")
		_depot.append(o)


func habitants() -> Array:
	var l := []
	for x: Array in [[L.OEUFS, [Color("d9512c"), Color("7fc4a0")]], [L.GATEAU, [Color("f0a6c0"), Color("fff0f4")]]]:
		var chez: Vector2 = CATALOGUE[x[0]].chez
		var d := (chez - Vector2(CATALOGUE[x[0]].route[-1])).normalized()
		l.append([chez + d * 0.3 + d.orthogonal() * 2.7, x[1]])
	return l


# --- La cargaison --------------------------------------------------------------

func _dessine_panier(f: Formes, ou: Vector3, e: float) -> void:
	f.cylindre(0.36 * e, 0.56 * e, 0.36 * e, ou + Vector3.UP * 0.18 * e, OSIER, Vector3.ZERO, 12)
	f.cylindre(0.62 * e, 0.62 * e, 0.09 * e, ou + Vector3.UP * 0.38 * e, OSIER.lightened(0.2), Vector3.ZERO, 12)


func _prepare_charge(k: int) -> void:
	for n in _charge.get_children():
		n.queue_free()
	_morceaux.clear()
	var fond := Formes.new()
	match k:
		L.OEUFS:
			_dessine_panier(fond, Vector3.ZERO, 1.0)
			for i in 6:
				var p := Vector3(0, 0.62, 0) if i == 5 else Vector3(cos(i * TAU / 5) * 0.3, 0.47, sin(i * TAU / 5) * 0.3)
				_morceaux.append(_morceau(Formes.new().lisse().boule(Vector3(0.19, 0.25, 0.19), Vector3.ZERO, [BLANC, Color(0.97, 0.82, 0.64)][i % 2], 12, 8), p))
		L.GATEAU:
			fond.cylindre(0.66, 0.66, 0.07, Vector3(0, 0.035, 0), Color(0.85, 0.87, 0.95), Vector3.ZERO, 14)
			var y := 0.07
			for i in 5:
				var r := 0.56 - 0.09 * i
				var f := Formes.new().lisse().cylindre(r, r * 0.96, 0.25, Vector3(0, 0.125, 0), [Color(1.0, 0.95, 0.88), Color(1.0, 0.62, 0.75)][i % 2], Vector3.ZERO, 14)
				for q in 6 - i:  # Une cerise par part.
					var a := (q + 0.5 * (i % 2)) * TAU / (6 - i)
					f.boule(Vector3.ONE * 0.075, Vector3(cos(a), 0, sin(a)) * (r - 0.05) + Vector3.UP * 0.28, Color(0.9, 0.16, 0.25), 7, 4)
				if i == 4:  # Les mariés.
					f.boite(Vector3(0.11, 0.26, 0.09), Vector3(-0.08, 0.42, 0), Color(0.16, 0.14, 0.24)).boule(Vector3.ONE * 0.075, Vector3(-0.08, 0.62, 0), Color(0.96, 0.75, 0.6), 7, 5)
					f.cylindre(0.12, 0.03, 0.28, Vector3(0.1, 0.42, 0), Color.WHITE, Vector3.ZERO, 8).boule(Vector3.ONE * 0.075, Vector3(0.1, 0.62, 0), Color(0.96, 0.75, 0.6), 7, 5)
				_morceaux.append(_morceau(f, Vector3(0, y, 0)))
				y += 0.27
		L.BOMBE:
			var ruban := Color(1.0, 0.78, 0.2)
			fond.lisse().boule(Vector3.ONE * 0.52, Vector3(0, 0.55, 0), Color(0.17, 0.15, 0.25), 16, 10)
			fond.cylindre(0.535, 0.535, 0.13, Vector3(0, 0.55, 0), ruban, Vector3.ZERO, 16).cylindre(0.535, 0.535, 0.13, Vector3(0, 0.55, 0), ruban, Vector3(PI / 2, 0, 0), 16)
			fond.cylindre(0.17, 0.17, 0.14, Vector3(0, 1.08, 0), Color(0.5, 0.5, 0.58), Vector3.ZERO, 10).cylindre(0.4, 0.3, 0.12, Vector3(0, 0.05, 0), Color(0.93, 0.3, 0.3), Vector3.ZERO, 12)
			for i in 3:
				var a := i * TAU / 3
				_morceaux.append(_morceau(Formes.new().cylindre(0.045, 0.045, 0.42, Vector3(0, 0.2, 0), Color(0.93, 0.88, 0.75), Vector3.ZERO, 6) \
					.boule(Vector3.ONE * 0.1, Vector3(0, 0.45, 0), Color(1.0, 0.55, 0.15), 7, 5), Vector3(cos(a) * 0.09, 1.12, sin(a) * 0.09), Vector3(sin(a) * 0.45, 0, -cos(a) * 0.45)))
	var n := fond.noeud()
	_charge.add_child(n)
	_charge.move_child(n, 0)


func _morceau(f: Formes, ou: Vector3, rot := Vector3.ZERO) -> Node3D:
	var n := f.noeud()
	n.position = ou
	n.rotation = rot
	n.set_meta("place", ou)
	_charge.add_child(n)
	return n


func force() -> float:
	return penche.length()


## Une secousse de plus, qui ne vient pas de la conduite.
func secoue(elan: Vector3) -> void:
	_elan += elan


func _balance(dt: float) -> void:
	var c: Dictionary = CATALOGUE[active]
	var v := monde.heros.velocity
	var dv := (v - _avant).limit_length(14.0)
	_avant = v
	dv.y = maxf(dv.y, 0.0) * 0.75  # Tomber ne fait rien ; atterrir, si.
	var w: float = c.raideur
	_elan += (-penche * w * w - _elan * 2.0 * float(c.frottement) * w) * dt - dv * float(c.poids)
	penche += _elan * dt
	_repit -= dt
	if force() < 1.0 or _repit > 0.0:
		if force() > 1.6:
			penche = penche.limit_length(1.6)
		return
	var n := 1 if force() < 1.35 else 2
	_repit = 0.75
	for i in n:
		if reste > 0:
			_perd()
	penche *= 0.45
	_elan *= 0.25
	if reste <= 0:
		_rate()


func _perd() -> void:
	reste -= 1
	var h := monde.heros
	var m := _morceaux[reste]
	var t := m.global_transform
	m.visible = false
	var ici := t.origin
	Jeu.vibre(45)
	if active == L.BOMBE:
		monde.destruction.texte(ici + Vector3.UP, ["PSCHITT !", "TIC TAC TIC TAC !"].pick_random(), Color(1.0, 0.55, 0.2), 1.2)
		monde.destruction.poussiere(ici, 0.8, Color(1.0, 0.6, 0.25))
		Jeu.son("alarme", -9.0, 1.5)
		return
	var n := m.duplicate() as Node3D
	n.visible = true
	add_child(n)
	n.global_transform = t
	var cote := Vector3(penche.x, 0, penche.z).normalized()
	_chutes.append({"n": n, "v": h.velocity * 0.75 + cote * 3.0 + Vector3.UP * 4.0, "quoi": active})
	Jeu.son("saut", -6.0, 1.7)


func _tombe(dt: float) -> void:
	for k in range(_chutes.size() - 1, -1, -1):
		var c := _chutes[k]
		var n: Node3D = c.n
		c.v.y -= GRAVITE * dt
		n.position += c.v * dt
		n.rotate_x(dt * 7.0)
		if n.position.y > monde.sol_sous(n.position + Vector3.UP) + 0.1:
			continue
		var p := Vector3(n.position.x, monde.hauteur(n.position.x, n.position.z), n.position.z)
		n.queue_free()
		_chutes.remove_at(k)
		_tache(p, c.quoi)


func _tache(p: Vector3, quoi: int) -> void:
	var f := Formes.new().lisse()
	var coul := BLANC if quoi == L.OEUFS else Color(1.0, 0.8, 0.86)
	for k in 6:
		var a := k * 1.1 + randf()
		f.cylindre(0.3 + randf() * 0.2, 0.25, 0.06, Vector3(cos(a), 0, sin(a)) * randf_range(0.2, 0.5) + Vector3.UP * 0.05, coul, Vector3.ZERO, 9)
	f.boule(Vector3(0.27, 0.16, 0.27), Vector3(0, 0.1, 0), Color(1.0, 0.72, 0.12) if quoi == L.OEUFS else Color(1.0, 0.95, 0.88), 10, 5)
	var n := f.noeud()
	n.basis = Basis(Quaternion(Vector3.UP, monde.plaine.normale(p.x, p.z)))
	n.position = p + Vector3.UP * 0.03
	add_child(n)
	_taches.append(n)
	n.create_tween().tween_property(n, "scale", Vector3.ONE * 1.3, 0.35).from(Vector3.ONE * 0.2).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	monde.destruction.texte(p + Vector3.UP * 1.6, (["PLOC !", "SPLOTCH !", "CROC !"] if quoi == L.OEUFS else ["FLOP !", "PLOUF !", "SPLATCH !"]).pick_random(), BLANC, 1.1)
	Jeu.son("casse", -9.0, 1.9)


# --- Déroulé -------------------------------------------------------------------

func proche() -> bool:
	if active >= 0 or monde.armee or not monde.en_jeu or monde.plaine.defi:
		return false
	if monde.mission and monde.mission.etape < Mission.E.FIN:  # Chouquette d'abord.
		return false
	var p := monde.heros.position
	return Vector2(p.x, p.z).distance_to(COMPTOIR) < PORTEE and not monde.heros.envol.vole


func demarre(k: int) -> void:
	range_tout()
	_ordre += 1
	var h := monde.heros
	if monde.plaine.defi:
		monde.plaine.arrete()
	var r: Array = CATALOGUE[k].route
	var d: Vector2 = (r[1] - r[0]).normalized()
	h.envol.arrete()
	h.sieste = 0.0
	h._zzz.visible = false
	h.vie = Heros.VIE_MAX
	h.position = sol(r[0], Planche.VOL)
	h.tourne_vers(Vector3(d.x, 0, d.y))
	if not h.planche.active:
		h.monte_descend()
	h.velocity = Vector3.ZERO
	h.planche.turbo = 1.0
	monde.camera.lacet = atan2(-d.x, -d.y)
	monde.camera._cible = h.position + Vector3.UP * 1.9
	active = k
	reste = CATALOGUE[k].unites
	temps = 0.0
	partie = false
	casses = 0
	_avant = Vector3.ZERO
	_repit = 0.6
	if k == L.BOMBE:
		_pose_depot()
	_prepare_charge(k)
	_charge.visible = true
	_charge.scale = Vector3.ONE
	h._casque.visible = false
	_trace(k)
	Jeu.son("pret", 0.0, 1.2)
	monde.defi_annonce.emit(CATALOGUE[k].nom, CATALOGUE[k].conseil)


## Des flèches posées au sol le long du tracé.
func _trace(k: int) -> void:
	var pts := Plaine.spline(CATALOGUE[k].route, false, 1.0)
	var f := Formes.new()
	var c := Color(1.0, 0.62, 0.16)
	for i in range(8, pts.size() - 6, 7):
		var d := (pts[i + 1] - pts[i - 1]).normalized()
		var t := d.orthogonal()
		for s: float in [-1.0, 1.0]:
			var q: Array[Vector3] = []
			for p: Vector2 in [pts[i] + d * 0.9, pts[i] + d * 0.1, pts[i] - d * 0.75 + t * s * 0.95, pts[i] + d * 0.05 + t * s * 0.95]:
				q.append(sol(p, 0.2))
			for tri: Array in [[0, 1, 2], [0, 2, 3]]:
				var a := q[tri[0]]
				var b := q[tri[1]]
				var e := q[tri[2]]
				if (b - a).cross(e - a).y > 0.0:  # Toujours visible d'en haut.
					f.triangle(a, e, b, c)
				else:
					f.triangle(a, b, e, c)
	_fleches.mesh = f.maillage(false)


## Appelé par la planche à chaque pas.
func suit(dt: float) -> void:
	if active < 0:
		return
	var h := monde.heros
	var allure := Vector2(h.velocity.x, h.velocity.z).length()
	if allure > 4.0 or h.planche.veut_gaz:
		partie = true
	if partie:
		temps += dt
	var frappe := h._frappe >= 0.0
	if frappe and not _frappait:
		secoue(h.avant() * 4.5)
		monde.destruction.texte(h.position + Vector3.UP * 3.6, "DOUCEMENT !", BLANC, 0.9)
	_frappait = frappe
	_balance(dt)
	if active < 0:
		return
	var but := fin_de(active)
	var dedans := Vector2(but.x - h.position.x, but.z - h.position.z).length() < ARRIVEE
	frein_demande = dedans and allure > DOUX
	if dedans and not frein_demande and h.planche.en_air < 0.2:
		_livre()


## Quelque chose s'est cassé sur son passage.
func casse() -> void:
	if active >= 0:
		casses += 1


func abandonne() -> void:
	if active < 0:
		return
	range_tout()
	monde.message.emit("Livraison abandonnée. La poule a tout vu.")


func range_tout() -> void:
	active = -1
	frein_demande = false
	penche = Vector3.ZERO
	_elan = Vector3.ZERO
	_charge.visible = false
	_fleches.mesh = null
	monde.heros._casque.visible = true
	for c in _chutes:
		c.n.queue_free()
	_chutes.clear()
	for n in _taches:
		n.queue_free()
	_taches.clear()


func pourboire(k: int, unites: int, sec: float, casse_: int) -> int:
	var c: Dictionary = CATALOGUE[k]
	return maxi(1, unites * int(c.prix) + (12 if sec <= c.or else (6 if sec <= c.argent else 0)) - casse_ * AMENDE)


func medaille(k: int, unites: int, sec: float, casse_: int) -> int:
	var c: Dictionary = CATALOGUE[k]
	if unites == int(c.unites) and casse_ == 0 and sec <= c.or:
		return 3
	return 2 if unites * 2 >= int(c.unites) and sec <= c.argent else 1


static func cle(k: int, quoi := "PIECES") -> String:
	return "LIVRAISON %s %d" % [quoi, k]


func _bilan(fin: Fin, k: int) -> Dictionary:
	var b := {"fin": fin, "livraison": k, "reste": reste, "temps": temps, "casses": casses, "pieces": 0, "medaille": 0, "record": false, "ordre": _ordre}
	if fin == Fin.LIVREE:
		b.pieces = pourboire(k, reste, temps, casses)
		b.medaille = medaille(k, reste, temps, casses)
		b.record = b.pieces > float(Jeu.records.get(cle(k), 0.0))
		if b.record:
			Jeu.records[cle(k)] = float(b.pieces)
		if b.medaille > int(Jeu.records.get(cle(k, "MEDAILLE"), 0.0)):
			Jeu.records[cle(k, "MEDAILLE")] = float(b.medaille)
			if b.medaille == 3:
				monde.heros.planche.gagne_points(1)
		Jeu.enregistre()
		monde.voisinage.recoit(b.pieces)
		if b.pieces > 0:
			monde.voisinage.calme(Voisinage.CALME_LIVRAISON)
	return b


func _livre() -> void:
	var k := active
	var b := _bilan(Fin.LIVREE, k)
	active = -1
	frein_demande = false
	_fleches.mesh = null
	monde.heros._casque.visible = true
	# La cargaison saute de la tête à la table.
	var de := _charge.global_position
	var vers := sol(CATALOGUE[k].chez, 1.05 if k != L.BOMBE else 0.05)
	var tw := create_tween()
	tw.tween_method(func(t: float) -> void:
		_charge.position = de.lerp(vers, t) + Vector3.UP * 5.0 * t * (1.0 - t)
		_charge.basis = Basis(Vector3.UP, t * TAU), 0.0, 1.0, 0.55)
	Jeu.son("ting", 0.0, 1.0)
	if k == L.BOMBE:
		_fait_sauter(b)
		return
	for x in monde.habitants:
		if x.position.distance_to(vers) < 6.0:
			x._joie = 2.5
			x.dit(_merci(b))
	await get_tree().create_timer(1.5, false).timeout
	_conclut(b)


func _merci(b: Dictionary) -> String:
	if b.reste == int(CATALOGUE[b.livraison].unites):
		return "Pas un de cassé ! Tu es malade ?"
	if b.reste == 1:
		return "Un seul. Je le mets sous verre."
	return "Il en manque. Tu as goûté ?" if b.livraison == L.OEUFS else "Il manque un bout. Classique."


## Le cadeau : un petit délai pour filer, puis NORMA l'ouvre.
func _fait_sauter(b: Dictionary) -> void:
	var ici := sol(CATALOGUE[L.BOMBE].chez, 0.6)
	monde.defi_annonce.emit("FILE !", "Il est livré. Il est surtout allumé.")
	var reste_t := FUITE
	while reste_t > 0.0:
		if _ordre != b.ordre:
			return
		monde.zones.disque("cadeau", ici, 9.0, Zones.DANGER, 1.0 - reste_t / FUITE)
		if int(reste_t * 4.0) != int((reste_t + get_physics_process_delta_time()) * 4.0):
			Jeu.son("clic", 2.0, 1.4)
		await get_tree().physics_frame
		if not get_tree().paused:
			reste_t -= get_physics_process_delta_time()
	_charge.visible = false
	monde.explosions.explose(ici, 9.0, 90.0)
	await get_tree().create_timer(1.9, false).timeout
	_conclut(b)


func _rate() -> void:
	var k := active
	var h := monde.heros
	var b := _bilan(Fin.RATEE, k)
	active = -1
	_fleches.mesh = null
	monde.heros._casque.visible = true
	h.planche.veut_gaz = false
	if k == L.BOMBE:
		_charge.visible = false
		monde.explosions._eclat(h.position + Vector3.UP * 2.0, 5.0)
		monde.destruction.poussiere(h.position + Vector3.UP * 2.0, 3.5, Color(0.4, 0.37, 0.42))
		monde.destruction.texte(h.position + Vector3.UP * 4.0, "BOUM !", Color(1.0, 0.55, 0.15), 2.0)
		monde.secousse(h.position, 0.9)
		Jeu.son("boum", 3.0, 0.8)
		h.velocity = h.velocity * 0.2 + Vector3.UP * 13.0
		h._etourdi = 1.5
	else:
		Jeu.son("foule", -4.0, 0.7)
	await get_tree().create_timer(1.6, false).timeout
	_charge.visible = false
	_conclut(b)


func _conclut(b: Dictionary) -> void:
	if _ordre == b.ordre and monde.en_jeu:
		finie.emit(b)


# --- Images --------------------------------------------------------------------

func _physics_process(dt: float) -> void:
	_tombe(dt)
	if not _annonce and proche():
		_annonce = true
		monde.message.emit("Josette cherche un livreur. La poule prend les candidatures.")


func _process(dt: float) -> void:
	_t += dt
	if active < 0:
		return
	var h := monde.heros
	var tete: Transform3D = (h.automate._os.tete as Node3D).global_transform
	var e := h._modele.scale.y
	var axe := Vector3(penche.z, 0, -penche.x)
	var angle := minf(Vector2(penche.x, penche.z).length(), 1.3)
	var debout := Basis(Vector3.UP, h._cap)
	# Le fond penche un peu, le haut beaucoup : une pile, ça se tord.
	var part := 0.3 if active == L.GATEAU else 0.55
	if angle > 0.001:
		debout = Basis(axe.normalized(), angle * part) * debout
	_charge.global_transform = Transform3D(debout.scaled(Vector3.ONE * e * 0.95), tete.origin + Vector3.UP * 0.5 * e)
	var ici := Basis(Vector3.UP, h._cap).inverse() * Vector3(penche.x, 0, penche.z)
	for k in _morceaux.size():
		var m := _morceaux[k]
		if not m.visible:
			continue
		var p: Vector3 = m.get_meta("place")
		match active:
			L.OEUFS:
				p += ici * 0.17 + Vector3.UP * (absf(sin(_t * 17.0 + k * 2.0)) * 0.13 * force() + maxf(-penche.y, 0.0) * 0.1)
				m.rotation = Vector3(ici.z, 0, -ici.x) * 0.8
			L.GATEAU:
				p += ici * 0.022 * k * (k + 2)
				p.y *= 1.0 + 0.12 * penche.y
				m.rotation = Vector3(ici.z, 0, -ici.x) * 0.075 * k
			L.BOMBE:
				m.scale = Vector3.ONE * (1.0 + 0.2 * sin(_t * 23.0 + k))
		m.position = p
	var but := fin_de(active)
	monde.zones.disque("livraison", but, ARRIVEE, Color(1.0, 0.75, 0.15), 0.5 + 0.5 * sin(_t * 4.0), 0.01, but.y)
