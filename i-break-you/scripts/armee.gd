class_name Armee
extends Node3D
## L'armée de NORMA : des régiments entiers en formation, contre un seul type en slip.
## Un régiment est un seul dessin et se déplace d'un bloc ; les soldats n'existent un par un
## que lorsqu'ils prennent un coup. C'est ce qui permet d'en aligner des milliers.

signal vaincue

enum Etat { MARCHE, TIR, FUITE }
const REGIMENTS := [12, 20, 30]  ## Selon le réglage des débris.
const RANGS := 8
const FILES := 15
const ECART := 1.55
const VOLANTS := 420  ## Soldats en l'air en même temps ; au-delà, ils s'envolent sans être dessinés.
const NOMS := ["COMPTABILITÉ", "RESSOURCES HUMAINES", "SERVICE JURIDIQUE", "LES STAGIAIRES", "CONTRÔLE QUALITÉ", "SERVICE APRÈS-VENTE",
	"ACHATS", "COMMUNICATION", "LA CANTINE", "INFORMATIQUE", "ARCHIVES", "NORMES ET NORMES", "MARKETING", "PARKING", "LA PHOTOCOPIEUSE",
	"DIRECTION ADJOINTE", "SOUS-DIRECTION", "SÉMINAIRES", "MACHINE À CAFÉ", "FORMULAIRES 12-B", "INTÉRIMAIRES", "BADGES", "PLANNING",
	"SURSIS", "AUDIT", "PLANTES VERTES", "SÉCURITÉ", "TROMBONES", "RÉUNIONS", "PAUSE DÉJEUNER"]
const CRIS := ["Repli. REPLI. Bzzt.", "Stock de soldats : en baisse.", "Retour à la boîte !", "Qui a remonté ça ?!", "Il est TOUT SEUL ?", "Notice introuvable !"]

const DEFILE := [18, 24, 36]  ## La même chose, pour la cinématique : elle ne fait que passer.

var monde: Monde
var defile := false  ## Elle marche au pas vers le sud, en colonnes, sans voir personne.
var regiments: Array[Regiment] = []
var total := 0
var restants := 0
var temps := 0.0
var meilleur_coup := 0
var finie := false
var _vols: Array[Dictionary] = []
var _mm_vols := MultiMesh.new()
var _matiere := ShaderMaterial.new()
var _trait := ShaderMaterial.new()
var _relief: ImageTexture
var _pres: ArrayMesh
var _loin: ArrayMesh
var _coup := 0  ## Soldats envolés par le coup en cours.
var _coup_t := 0.0
var _coup_pos := Vector3.ZERO
var _cri := 0.0
var _rng := RandomNumberGenerator.new()


class Regiment:
	var noeud := MultiMeshInstance3D.new()
	var drapeau := Node3D.new()
	var places := PackedVector2Array()
	var vivants := PackedByteArray()
	var n := 0
	var depart := 0
	var pos := Vector2.ZERO
	var cap := 0.0
	var etat := Etat.MARCHE
	var tir := 0.0
	var fuite := 0.0


## De loin, la figurine perd sa moustache, ses lunettes et sa cravate : autant de triangles que l'ancien soldat.
static func maillage(figurine := false, loin := false) -> ArrayMesh:
	if figurine:
		var f := Figurine.ajoute(Formes.new(), "recrue")
		if not loin:
			Figurine.ajoute(f, "recrue_visage")
			f.boite(Vector3(0.05, 0.05, 0.3), Vector3(0, 0.9, 0.3), Color(0.95, 0.75, 0.25)).boite(Vector3(0.36, 0.2, 0.05), Vector3(0, 0.9, 0.46), Color(0.95, 0.75, 0.25))  # Sa clé.
		return f.boite(Vector3(0.1, 0.13, 1.0), Vector3(0.38, 0.95, -0.4), Color(0.14, 0.15, 0.18)).maillage()
	var tenue := Color(0.3, 0.36, 0.76)
	return Formes.new() \
		.boite(Vector3(0.62, 0.66, 0.4), Vector3(0, 0.95, 0), tenue) \
		.boite(Vector3(0.12, 0.36, 0.04), Vector3(0, 0.98, -0.22), Color(0.85, 0.15, 0.2)) \
		.boite(Vector3(0.4, 0.38, 0.4), Vector3(0, 1.48, 0), Figurine.FER_BLANC.f7c89a) \
		.boite(Vector3(0.54, 0.2, 0.56), Vector3(0, 1.72, 0), Color(1.0, 0.56, 0.12)) \
		.boite(Vector3(0.1, 0.13, 1.0), Vector3(0.26, 1.05, -0.5), Color(0.14, 0.15, 0.18)) \
		.boite(Vector3(0.22, 0.62, 0.28), Vector3(0.17, 0.31, 0), Color(0.25, 0.25, 0.55)) \
		.boite(Vector3(0.22, 0.62, 0.28), Vector3(-0.17, 0.31, 0), Color(0.25, 0.25, 0.55)).maillage()


func _ready() -> void:
	_rng.seed = 1812
	_matiere.shader = load("res://scripts/soldat.gdshader")
	_trait.shader = load("res://ombrages/trait_soldat.gdshader")
	for m: ShaderMaterial in [_matiere, _trait]:
		m.set_shader_parameter("origine", Vector2(Plaine.X0, Plaine.Z0))
		m.set_shader_parameter("pas", Plaine.PAS)
		m.set_shader_parameter("cases", float(Plaine.N))
	regle_trait()
	refait_relief()
	_choisit_maillage()
	var m := _pres
	var n: int = REGIMENTS[Jeu.reglages.debris]
	if defile:
		n = 0
		for k: int in DEFILE[Jeu.reglages.debris]:
			_regiment(m, Vector2(200.0 + (k % 6 - 2.5) * 27.0, -92.0 - (k / 6) * 21.0), NOMS[k % NOMS.size()])
			regiments[-1].cap = PI
	for k in n:
		# En arc de cercle face au héros, sur plusieurs lignes.
		var ligne := k / 6
		var a := (k % 6 - 2.5) * 0.36 + (0.18 if ligne % 2 else 0.0)
		var h := monde.heros.position
		var d := 58.0 + ligne * 24.0
		_regiment(m, Vector2(h.x, h.z) + Vector2(sin(a), -cos(a)) * d, NOMS[k % NOMS.size()])
	restants = total
	_mm_vols.transform_format = MultiMesh.TRANSFORM_3D
	_mm_vols.use_colors = true
	_mm_vols.mesh = m
	_mm_vols.instance_count = VOLANTS
	_mm_vols.visible_instance_count = 0
	for i in VOLANTS:
		_mm_vols.set_instance_color(i, Color.WHITE)
	var v := MultiMeshInstance3D.new()
	v.multimesh = _mm_vols
	v.custom_aabb = AABB(Vector3(-100, -20, -500), Vector3(800, 300, 700))
	add_child(v)


func _choisit_maillage() -> void:
	var f := Figurine.active()
	_pres = maillage(f)
	_loin = maillage(f, true) if f else _pres
	for m: ShaderMaterial in [_matiere, _trait]:
		m.set_shader_parameter("figurine", 1.0 if f else 0.0)


## Le réglage « Figurines » a changé en pleine bataille.
func habille() -> void:
	_choisit_maillage()
	_mm_vols.mesh = _pres
	for r in regiments:
		r.noeud.multimesh.mesh = _pres


func regle_trait() -> void:
	_matiere.next_pass = _trait if Jeu.reglages.trait_ else null


func _regiment(m: ArrayMesh, pos: Vector2, nom: String) -> void:
	var r := Regiment.new()
	pos.x = clampf(pos.x, Plaine.X0 + 50, Plaine.X1 - 50)
	pos.y = clampf(pos.y, Plaine.Z1 + 50, Plaine.Z0 - 50)
	r.pos = pos
	r.tir = _rng.randf_range(1.0, 4.0)
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_custom_data = true
	mm.use_colors = true  # Sans couleur d'instance, le rendu Compatibility les peint en noir.
	mm.mesh = m
	mm.instance_count = RANGS * FILES
	for i in RANGS * FILES:
		var p := Vector2((i % FILES - (FILES - 1) * 0.5) * ECART, (i / FILES - (RANGS - 1) * 0.5) * ECART * 1.15)
		p += Vector2(_rng.randf_range(-0.16, 0.16), _rng.randf_range(-0.16, 0.16))
		r.places.append(p)
		r.vivants.append(1)
		mm.set_instance_transform(i, Transform3D(Basis.IDENTITY, Vector3(p.x, 0, p.y)))
		mm.set_instance_color(i, Color.WHITE)
	r.n = RANGS * FILES
	r.depart = r.n
	r.noeud.multimesh = mm
	r.noeud.material_override = _matiere
	r.noeud.custom_aabb = AABB(Vector3(-14, -8, -9), Vector3(28, 70, 18))
	add_child(r.noeud)
	_allure(r, 1.0)
	# Un étendard par service : on sait qui on renvoie chez lui.
	var f := Formes.new().cylindre(0.07, 0.07, 5.4, Vector3(0, 2.7, 0), Color(0.5, 0.35, 0.22), Vector3.ZERO, 5) \
		.boite(Vector3(4.6, 1.1, 0.06), Vector3(0, 4.9, 0), Color(0.88, 0.22, 0.22)).noeud()
	f.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	r.drapeau.add_child(f)
	for s: float in [-1.0, 1.0]:
		var l := Label3D.new()
		l.text = nom
		l.font = load("res://polices/Bangers.ttf")
		l.font_size = 64
		l.outline_size = 0
		l.pixel_size = minf(0.011, 4.2 / (nom.length() * 28.0))
		l.position = Vector3(0, 4.88, 0.05 * s)
		l.rotation.y = 0.0 if s > 0.0 else PI
		l.visibility_range_end = 120.0
		r.drapeau.add_child(l)
	add_child(r.drapeau)
	regiments.append(r)
	total += r.n


func _allure(r: Regiment, v: float) -> void:
	for i in r.places.size():
		r.noeud.multimesh.set_instance_custom_data(i, Color(fposmod(i * 0.618, 1.0) * (0.12 if v < 1.5 else 1.0), v, fposmod(i * 0.377, 1.0), 0))


## À rappeler quand le sol de la plaine a été creusé.
func refait_relief() -> void:
	var im := Image.create_from_data(Plaine.N + 1, Plaine.N + 1, false, Image.FORMAT_RF, monde.plaine.relief().to_byte_array())
	if _relief:
		_relief.update(im)
		return
	_relief = ImageTexture.create_from_image(im)
	_matiere.set_shader_parameter("relief", _relief)
	_trait.set_shader_parameter("relief", _relief)


func place(r: Regiment, i: int) -> Vector3:
	var p := r.pos + r.places[i].rotated(-r.cap)
	return Vector3(p.x, monde.plaine.hauteur(p.x, p.y), p.y)


## Tous les soldats dans le rayon décollent. La hauteur compte peu : une armée, ça se balaie.
func frappe(centre: Vector3, rayon: float, impulsion: Vector3, compte := true) -> int:
	var c := Vector2(centre.x, centre.z)
	var touches := 0
	for r in regiments:
		if r.n == 0 or r.pos.distance_to(c) > rayon + 15.0:
			continue
		var l := (c - r.pos).rotated(r.cap)
		for i in r.places.size():
			if r.vivants[i] == 0 or r.places[i].distance_squared_to(l) > rayon * rayon:
				continue
			var p := place(r, i)
			if absf(p.y - centre.y) > rayon + 5.0:
				continue
			_retire(r, i)
			touches += 1
			if _rng.randf() < 0.05:
				monde.butin.lache(Butin.Q.PIECE, p)
			var dehors := Vector3(p.x - c.x, 0, p.z - c.y).normalized()
			_envole(p, impulsion * _rng.randf_range(0.7, 1.3) + dehors * _rng.randf_range(3, 9) + Vector3.UP * (7.0 + impulsion.length() * _rng.randf_range(0.3, 0.75)))
		if r.etat != Etat.FUITE and r.n < r.depart * 0.3:
			_fuit(r)
	if touches > 0:
		Rouages.eclate(monde, centre + Vector3.UP, impulsion, mini(4 + touches / 2, 16))
	if touches > 0 and compte:
		if _coup_t <= 0.0:
			_coup = 0
		_coup += touches
		_coup_t = 0.45
		_coup_pos = centre
	return touches


func _retire(r: Regiment, i: int) -> void:
	r.vivants[i] = 0
	r.n -= 1
	restants -= 1
	monde.ennemis_envoles += 1
	monde.casse.compte("employe", Casse.Camp.NORMA, 1, monde.heros.position)
	r.noeud.multimesh.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3(r.places[i].x, 0, r.places[i].y)))


func _envole(pos: Vector3, vit: Vector3) -> void:
	if _vols.size() < VOLANTS:
		_vols.append({"p": pos, "v": vit, "r": Vector3(0, _rng.randf() * TAU, 0), "w": Vector3(_rng.randf_range(-9, 9), _rng.randf_range(-5, 5), _rng.randf_range(-9, 9)), "t": 0.0})


func _fuit(r: Regiment) -> void:
	r.etat = Etat.FUITE
	r.fuite = 0.0
	_allure(r, 2.0)
	r.drapeau.visible = false  # L'étendard d'abord.
	if _cri <= 0.0:
		_cri = 1.6
		Jeu.son("foule", -2.0)
		monde.destruction.texte(Vector3(r.pos.x, monde.plaine.hauteur(r.pos.x, r.pos.y) + 6.0, r.pos.y), CRIS.pick_random(), Color(1, 0.95, 0.85), 1.4)


func _physics_process(dt: float) -> void:
	_cri -= dt
	_anime_vols(dt)
	if defile:
		temps += dt
		for r in regiments:
			r.pos.y += 4.2 * dt * Cinema.allure
			_place(r, monde.get_viewport().get_camera_3d().global_position.distance_to(Vector3(r.pos.x, 0, r.pos.y)))
		return
	if finie or not monde.en_jeu:
		return
	temps += dt
	var h := monde.heros
	var hp := Vector2(h.position.x, h.position.z)
	var v := Vector2(h.velocity.x, h.velocity.z)
	if v.length() > 5.0 and h.sieste <= 0.0 and (h.aura.active or h.planche.active or h.envol.vole or h._roule >= 0.0 or h._pouvoir >= 0):  # Il traverse les rangs sans même les remarquer.
		frappe(h.position, 1.9 if not h.planche.active else 2.6, Vector3(v.x, 0, v.y) * 0.7, false)
	if _coup_t > 0.0:
		_coup_t -= dt
		if _coup_t <= 0.0:
			_annonce()
	var proches := 0
	for r in regiments:
		if r.n == 0:
			r.noeud.visible = false
			r.drapeau.visible = false
			continue
		var d := hp - r.pos
		var dist := d.length()
		if r.etat == Etat.FUITE:
			r.fuite += dt
			r.pos -= d / maxf(dist, 0.1) * 9.0 * dt
			r.cap = lerp_angle(r.cap, atan2(d.x, d.y), minf(1.0, dt * 5.0))
			if r.fuite > 7.0:  # Rentrés chez eux.
				restants -= r.n
				r.n = 0
		else:
			var u := d / maxf(dist, 0.1)
			r.cap = lerp_angle(r.cap, atan2(-u.x, -u.y), minf(1.0, dt * 1.6))
			var pousse := Vector2.ZERO
			for o in regiments:
				var e := r.pos - o.pos
				if o != r and o.n > 0 and e.length_squared() < 23.0 * 23.0:
					pousse += e.normalized() * (23.0 - e.length()) * 0.4
			var arrete := dist < 30.0 or (dist < 52.0 and proches >= 7)
			if dist < 60.0:
				proches += 1
			if arrete != (r.etat == Etat.TIR):
				r.etat = Etat.TIR if arrete else Etat.MARCHE
				_allure(r, 0.0 if arrete else 1.0)
			r.pos += ((Vector2.ZERO if arrete else u * 4.2) + pousse.limit_length(3.0)) * dt
			r.tir -= dt
			if r.tir <= 0.0 and dist < 62.0:
				_salve(r, h)
		r.pos.x = clampf(r.pos.x, Plaine.X0 + 45, Plaine.X1 - 40)
		r.pos.y = clampf(r.pos.y, Plaine.Z1 + 40, Plaine.Z0 - 40)
		_place(r, dist)
	if restants <= 0:
		finie = true
		_annonce()
		vaincue.emit()


func _place(r: Regiment, dist: float) -> void:
	var modele := _loin if dist > 62.0 else _pres
	if r.noeud.multimesh.mesh != modele:
		r.noeud.multimesh.mesh = modele
	r.noeud.position = Vector3(r.pos.x, 0, r.pos.y)
	r.noeud.rotation.y = r.cap
	r.noeud.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if dist < 45.0 else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	if r.drapeau.visible:
		var devant := r.pos + Vector2(0, -RANGS * ECART * 0.75).rotated(-r.cap)
		r.drapeau.position = Vector3(devant.x, monde.plaine.hauteur(devant.x, devant.y), devant.y)
		r.drapeau.rotation = Vector3(0.05 * sin(temps * 3.0 + r.pos.x), r.cap, 0.06 * sin(temps * 4.0 + r.pos.y))


func _salve(r: Regiment, h: Heros) -> void:
	r.tir = _rng.randf_range(2.6, 4.6)
	for k in 5:
		var i := _rng.randi() % r.places.size()
		if r.vivants[i]:
			var o := place(r, i) + Vector3.UP * 1.1
			var vise := (h.position + Vector3.UP * 1.1 - o).normalized() + Vector3(_rng.randf_range(-1, 1), _rng.randf_range(-0.4, 0.8), _rng.randf_range(-1, 1)) * 0.05
			monde.projectiles.tire(o, vise.normalized() * 40.0, false, 1.6)  # Ils sont 2 400 : chacun ne fait que chatouiller.
	Jeu.son("tir", -8.0, 0.8)


## Le compte du coup, une fois l'onde de choc passée.
func _annonce() -> void:
	meilleur_coup = maxi(meilleur_coup, _coup)
	if _coup >= 25:
		monde.destruction.texte(_coup_pos + Vector3.UP * 7.0, "%d D'UN COUP !" % _coup, Color(1, 0.8, 0.25) if _coup < 100 else Color(1, 0.45, 0.2), 2.2 + minf(_coup, 300) * 0.008)
		Jeu.son("envol", -3.0, 0.8)
		if _coup >= 60 and _cri <= 0.0:
			_cri = 1.6
			Jeu.son("foule", 0.0, 1.1)
	_coup = 0


func _anime_vols(dt: float) -> void:
	var n := 0
	for k in range(_vols.size() - 1, -1, -1):
		var s := _vols[k]
		s.t += dt
		s.v.y -= 17.0 * dt
		s.p += s.v * dt
		s.r += s.w * dt
		if s.v.y < 0.0:
			var bas := monde.hauteur(s.p.x, s.p.z) + 0.3
			if s.p.y < bas:
				s.p.y = bas
				if s.v.length() > 11.0:
					s.v = Vector3(s.v.x * 0.5, -s.v.y * 0.35, s.v.z * 0.5)
				else:
					s.v = Vector3.ZERO
					s.w = Vector3.ZERO
		if s.t > 3.6:
			_vols.remove_at(k)
			continue
		_mm_vols.set_instance_transform(n, Transform3D(Basis.from_euler(s.r).scaled(Vector3.ONE * clampf((3.6 - s.t) * 2.5, 0.01, 1.0)), s.p))
		n += 1
	_mm_vols.visible_instance_count = n
