class_name Butin
extends Node3D
## Ce qui tombe du décor cassé et des ennemis renvoyés chez eux : des pièces, et des burgers qui soignent.
## Tout est dessiné en deux MultiMesh ; le héros aspire ce qui est tout près.

enum Q { PIECE, BURGER }

const MAX := [90, 16]  ## Au sol en même temps ; au-delà, le plus vieux disparaît.
const SOIN := 20.0
const DUREE := 40.0
const AIMANT := 4.5
const GRAVITE := 24.0

var monde: Monde
var ferme := false  ## Dans un défi, rien à ramasser.
var au_sol: Array = [[], []]
var burgers_manges := 0
var _mm: Array[MultiMesh] = []
var _t := 0.0
var _serie := 0  ## Pièces ramassées coup sur coup : le son monte.
var _serie_t := 0.0
var _murs := 0


func _ready() -> void:
	var piece := Formes.new().lisse() \
		.cylindre(0.34, 0.34, 0.12, Vector3.ZERO, Color(1.0, 0.76, 0.14), Vector3(PI / 2, 0, 0), 14) \
		.cylindre(0.22, 0.22, 0.17, Vector3.ZERO, Color(1.0, 0.92, 0.5), Vector3(PI / 2, 0, 0), 12)
	var burger := Formes.new().lisse() \
		.cylindre(0.4, 0.42, 0.16, Vector3(0, -0.2, 0), Color(0.9, 0.6, 0.26), Vector3.ZERO, 12) \
		.cylindre(0.45, 0.45, 0.13, Vector3(0, -0.06, 0), Color(0.42, 0.22, 0.14), Vector3.ZERO, 12) \
		.boite(Vector3(0.72, 0.05, 0.72), Vector3(0, 0.03, 0), Color(1.0, 0.8, 0.2), Vector3(0, 0.5, 0)) \
		.cylindre(0.5, 0.5, 0.07, Vector3(0, 0.09, 0), Color(0.45, 0.82, 0.3), Vector3.ZERO, 9) \
		.boule(Vector3(0.44, 0.32, 0.44), Vector3(0, 0.15, 0), Color(0.95, 0.66, 0.3), 12, 6)
	for q in 2:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = [piece, burger][q].maillage()
		mm.instance_count = MAX[q]
		for k in mm.instance_count:
			mm.set_instance_color(k, Color.WHITE)
		mm.visible_instance_count = 0
		_mm.append(mm)
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.custom_aabb = AABB(Vector3(-1000, -50, -1000), Vector3(3000, 500, 3000))
		add_child(n)


func maillage(q: int) -> Mesh:
	return _mm[q].mesh


func lache(q: int, ou: Vector3, combien := 1) -> void:
	if not monde.en_jeu or ferme:
		return
	for k in combien:
		if au_sol[q].size() >= int(MAX[q]):
			au_sol[q].pop_front()
		var a := randf() * TAU
		var p := ou + Vector3.UP * 0.6
		au_sol[q].append({"p": p, "v": Vector3(cos(a) * randf_range(1.0, 3.2), randf_range(5.0, 8.5), sin(a) * randf_range(1.0, 3.2)),
			"sol": monde.sol_sous(p), "t": 0.0, "pose": false})


## Un burger de temps en temps, plus souvent quand il en a besoin.
func _burger(chance: float, ou: Vector3) -> void:
	if randf() < chance * (2.5 if monde.heros.vie < Heros.VIE_MAX * 0.5 else 1.0):
		lache(Q.BURGER, ou)


func decor(o: Objet) -> void:
	var ou := o.global_position
	if o.vehicule:
		lache(Q.PIECE, ou, 5)
		_burger(0.2, ou)
	elif Modeles.NUANCES.has(o.modele):  # Un arbre : on ne cache pas grand-chose dedans.
		if randf() < 0.2:
			lache(Q.PIECE, ou)
		_burger(0.04, ou)
	else:
		lache(Q.PIECE, ou, 3 if o.abri else randi_range(1, 2))
		_burger(0.12, ou)


func ennemi(type: int, ou: Vector3) -> void:
	lache(Q.PIECE, ou, {Ennemi.Type.CHAR: 8, Ennemi.Type.MITRAILLEUR: 5}.get(type, 2))
	_burger({Ennemi.Type.CHAR: 1.0, Ennemi.Type.MITRAILLEUR: 0.5}.get(type, 0.18), ou)


## Les murs cachent quelques économies : une pièce tous les trente blocs.
func bloc(ou: Vector3) -> void:
	_murs += 1
	if _murs % 30 == 0:
		lache(Q.PIECE, ou)


func _physics_process(dt: float) -> void:
	_t += dt
	_serie_t -= dt
	if _serie_t <= 0.0:
		_serie = 0
	var h := monde.heros
	var ventre := h.position + Vector3.UP * 0.9
	var portee := AIMANT * Puissance.echelle(monde.niveau)
	for q in 2:
		var l: Array = au_sol[q]
		for k in range(l.size() - 1, -1, -1):
			var o: Dictionary = l[k]
			o.t += dt
			var d: float = ventre.distance_to(o.p)
			var veut: bool = o.t > 0.45 and not h.fige and (q == Q.PIECE or h.vie < Heros.VIE_MAX)
			if veut and d < 1.3:
				_ramasse(q, o.p)
				l.remove_at(k)
				continue
			if o.t > DUREE:
				l.remove_at(k)
				continue
			if veut and d < portee:  # Aspiré, de plus en plus vite.
				o.pose = false
				o.v = (ventre - o.p) / d * (9.0 + Vector2(h.velocity.x, h.velocity.z).length() * 1.2 + (portee - d) * 3.0)
				o.p += o.v * dt
				continue
			if o.pose:
				if (Engine.get_physics_frames() + k) % 30 == 0:  # Le sol a pu partir.
					o.sol = monde.sol_sous(o.p)
					o.pose = o.p.y - o.sol < 0.6
				continue
			o.v.y -= GRAVITE * dt
			o.p += o.v * dt
			if o.p.y < o.sol + 0.5 and o.v.y < 0.0:
				o.sol = monde.sol_sous(o.p)
				if o.p.y < o.sol + 0.5:
					o.p.y = o.sol + 0.5
					o.v *= Vector3(0.5, -0.42, 0.5)
					if absf(o.v.y) < 1.5:
						o.pose = true
						o.v = Vector3.ZERO


func _ramasse(q: int, ou: Vector3) -> void:
	if q == Q.PIECE:
		monde.voisinage.recoit(1)
		_serie = mini(_serie + 1, 14)
		_serie_t = 0.8
		Jeu.son("ting", -5.0, 1.1 + 0.05 * _serie)
		return
	burgers_manges += 1
	monde.heros.vie = minf(Heros.VIE_MAX, monde.heros.vie + SOIN)
	Jeu.son("pret", 0.0, 1.25)
	Jeu.vibre(25)
	# Devant lui : en sprint, le mot resterait sinon dans l'objectif de la caméra.
	monde.destruction.texte(ou + monde.heros.velocity * 0.7 + Vector3.UP * 2.6, ["MIAM ! +%d", "SCROUNCH ! +%d", "BURGER ! +%d"].pick_random() % int(SOIN), Color(0.55, 0.95, 0.45), 0.9)


func _process(_dt: float) -> void:
	for q in 2:
		var l: Array = au_sol[q]
		_mm[q].visible_instance_count = l.size()
		for k in l.size():
			var o: Dictionary = l[k]
			var e := minf(1.0, o.t * 5.0) * (1.0 if o.t < DUREE - 5.0 or int(o.t * 7.0) % 2 == 0 else 0.25)  # Il clignote avant de disparaître.
			var b := Basis(Vector3.UP, _t * 3.0 + k).scaled(Vector3.ONE * maxf(e, 0.01) * (1.0 if q == Q.PIECE else 1.25))
			_mm[q].set_instance_transform(k, Transform3D(b, o.p + Vector3.UP * (0.1 * sin(_t * 4.0 + k) + (0.12 if o.pose else 0.0))))


## Ce qui traîne encore par terre au moment de la sauvegarde.
func sauve() -> Array:
	return au_sol.map(func(l: Array) -> Array: return l.map(func(o: Dictionary) -> Vector3: return o.p))


func charge(d: Array) -> void:
	for q in 2:
		for p: Vector3 in d[q]:
			au_sol[q].append({"p": p, "v": Vector3.ZERO, "sol": monde.sol_sous(p), "t": 0.0, "pose": false})
