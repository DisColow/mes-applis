class_name Planche
extends Node3D
## La planche volante. Elle glisse : le nez tourne vite, la trajectoire suit avec du retard.
## Tout le plaisir est là, donc même améliorée à fond elle garde de l'élan à dompter.

enum A { MOTEUR, RESSORT, ACCROCHE, TURBO }
const NOMS := ["Moteur", "Ressorts", "Accroche", "Turbo"]
const EFFETS := ["Accélère plus fort", "Saute plus haut", "Dérape moins", "Dure plus longtemps"]
const MAX := 3
## Une porte d'entrée arrachée, dessinée en CAO (voir outils/modele_planche.py).
const MODELE := "res://modeles/planche.glb"
const VOL := 0.6  ## Hauteur au-dessus du sol.

var h: Heros
var active := false
var verrouillee := false  ## Au début de l'histoire, il ne l'a pas encore : ni bouton, ni atelier, ni livraisons.
var niveaux := [0, 0, 0, 0]
var points := 0
var turbo := 1.0
var veut_turbo := false
var veut_gaz := false
var veut_frein := false
var auto := false  ## Dans la course-poursuite, elle accélère toute seule.
var miroir := 1.0  ## -1 quand la caméra est devant lui : la flèche de droite reste la droite de l'écran.
var cap_aide := INF  ## Sans doigt sur les flèches, elle se remet doucement dans ce cap.
var gaz := 0.0  ## Pédale réelle, de 0 à 1.
var veut_bondir := false  ## Doigt sur SAUT : la planche se tasse, le relâcher la détend.
var en_air := 0.0
var sur_eau := false  ## C'est de l'eau qu'elle survole.
var _embruns: CPUParticles3D
var _rond := 0.0
var derape := 0.0  ## Vitesse de côté, pour le son, les étincelles et l'affichage.
var pousse := false  ## Turbo en marche.
var rail := -1
var _s := 0.0
var _sens := 1.0
var _tasse := 0.0
var _vrille := 0.0
var _penche := 0.0
var _tangage := 0.0
var _normale := Vector3.UP
var _lien := 0.0
var _choc := 0.0
var _reacteurs: Array[Node3D] = []
var _flammes: Array[MeshInstance3D] = []
var _feu := CPUParticles3D.new()
var _etincelles := CPUParticles3D.new()
var _moteur := AudioStreamPlayer.new()
var _lueur := StandardMaterial3D.new()


func _ready() -> void:
	_lueur.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	_lueur.albedo_color = Color(0.45, 0.9, 1.0)
	_dessine()
	for p: CPUParticles3D in [_feu, _etincelles]:
		var b := BoxMesh.new()
		b.size = Vector3.ONE * (0.24 if p == _feu else 0.12)
		var mat := StandardMaterial3D.new()
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		mat.vertex_color_use_as_albedo = true
		b.material = mat
		p.mesh = b
		p.emitting = false
		p.local_coords = false
		p.amount = 22
		p.lifetime = 0.45
		p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		p.position = Vector3(0, -0.15, 0.95)
		p.direction = Vector3(0, 0.3, 1)
		p.spread = 25.0
		p.gravity = Vector3(0, 1.0, 0) if p == _feu else Vector3(0, -14, 0)
		p.initial_velocity_min = 2.0
		p.initial_velocity_max = 5.0
		var courbe := Curve.new()
		courbe.add_point(Vector2(0, 1))
		courbe.add_point(Vector2(1, 0))
		p.scale_amount_curve = courbe
		p.color = Color(0.5, 0.9, 1.0) if p == _feu else Color(1.0, 0.85, 0.35)
		add_child(p)
	var son: AudioStreamWAV = load("res://sons/planche.wav").duplicate()
	son.loop_mode = AudioStreamWAV.LOOP_FORWARD
	son.loop_end = son.data.size() / 2
	_moteur.stream = son
	add_child(_moteur)
	visible = false


## Range le modèle dans nos formes, pour lui donner les aplats et le trait d'encre du jeu.
func _dessine() -> void:
	var modele: Node3D = (load(MODELE) as PackedScene).instantiate()
	for piece: MeshInstance3D in modele.find_children("*", "MeshInstance3D"):
		var n: MeshInstance3D
		var lumineux := piece.name.begins_with("flamme") or piece.name.begins_with("halo")
		var f := Formes.new()
		for k in piece.mesh.get_surface_count():
			f.surface(piece.mesh, k, (piece.mesh.surface_get_material(k) as BaseMaterial3D).albedo_color)
		n = f.noeud(not lumineux)
		n.position = piece.position
		if lumineux:
			n.material_override = _lueur
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		if piece.name.begins_with("flamme") or piece.name.begins_with("reacteur"):
			_reacteurs.append(n)
		if piece.name.begins_with("flamme"):
			_flammes.append(_flamme(n))
		add_child(n)
	modele.free()
	# Une traînée par réacteur.
	_feu.emission_shape = CPUParticles3D.EMISSION_SHAPE_POINTS
	_feu.emission_points = PackedVector3Array([Vector3(-0.39, 0.11, 0.05), Vector3(0.39, 0.11, 0.05)])


## Le jet qui sort de la tuyère. Il s'allonge avec la vitesse (voir pose).
func _flamme(tuyere: MeshInstance3D) -> MeshInstance3D:
	var c := CylinderMesh.new()
	c.top_radius = 0.0
	c.bottom_radius = 0.085
	c.height = 1.0
	c.radial_segments = 8
	c.rings = 0
	var m := MeshInstance3D.new()
	m.mesh = Formes.new().ajoute(c, Transform3D(Basis.from_euler(Vector3(PI / 2, 0, 0)), Vector3(0, 0, 0.5)), Color.WHITE, 0.0).maillage(false)
	m.material_override = _lueur
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	m.position = tuyere.mesh.get_aabb().get_center()
	tuyere.add_child(m)
	return m


func acceleration() -> float:
	return 15.0 + 3.0 * niveaux[A.MOTEUR]


func vitesse_max() -> float:
	return 25.0 + 1.0 * niveaux[A.MOTEUR] + (10.0 if pousse else 0.0)


func accroche() -> float:
	return 1.5 + 0.4 * niveaux[A.ACCROCHE]


func gagne_points(n: int) -> void:
	points += n
	h.monde.message.emit("Amélioration disponible ! Touche la clé.")


func ameliore(quoi: int) -> bool:
	if points <= 0 or niveaux[quoi] >= MAX:
		return false
	points -= 1
	niveaux[quoi] += 1
	_grossit_reacteurs()
	return true


## Le moteur amélioré se voit : les réacteurs enflent, plus en largeur qu'en longueur.
func _grossit_reacteurs() -> void:
	var n: int = niveaux[A.MOTEUR]
	for r in _reacteurs:
		r.scale = Vector3(1.0 + 0.2 * n, 1.0 + 0.2 * n, 1.0 + 0.12 * n)


func monte() -> void:
	active = true
	h.collision_mask &= ~256  # Les abris volent en éclats, comme les caisses.
	visible = true
	veut_bondir = false
	veut_turbo = false
	veut_gaz = false
	veut_frein = false
	gaz = 0.0
	_tasse = 0.0
	_vrille = 0.0
	rail = -1
	en_air = 0.0
	h.motion_mode = CharacterBody3D.MOTION_MODE_FLOATING
	h.velocity += h.avant() * 5.0 + Vector3.UP * 3.0
	scale = Vector3.ONE * 0.1
	create_tween().tween_property(self, "scale", Vector3.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	Jeu.son("pret", -4.0, 0.8)
	if Jeu.reglages.son:
		_moteur.play()


func descend() -> void:
	if not active:
		return
	active = false
	sur_eau = false
	if _embruns:
		_embruns.emitting = false
	h.collision_mask |= 256 | Plaine.COUCHE_TUYAUX
	visible = false
	pousse = false
	_moteur.stop()
	h.motion_mode = CharacterBody3D.MOTION_MODE_GROUNDED
	var v := Vector3(h.velocity.x, 0, h.velocity.z).limit_length(12.0)
	h.velocity = v + Vector3.UP * 6.0
	if h.monde.plaine.defi:
		h.monde.plaine.arrete()
	h.monde.livraisons.abandonne()


## Un pas de conduite. Remplace toute la marche tant que la planche est active.
func pilote(dt: float, libre: bool) -> void:
	var m := h.monde
	var depart := h.position
	_choc = maxf(0.0, _choc - dt)
	turbo = minf(1.0, turbo + dt * 0.03)
	var volant := clampf(h.entree.x, -1.0, 1.0) if libre and absf(h.entree.x) > 0.08 else 0.0
	# Le gaz retombe en douceur : le pouce a le temps d'aller sur SAUT ou TURBO et de revenir.
	volant *= miroir
	var appuie := veut_gaz or (auto and not veut_frein)
	gaz = move_toward(gaz, 1.0 if libre and appuie else 0.0, dt * (6.0 if appuie else 1.4))
	pousse = libre and veut_turbo and turbo > 0.0
	if pousse:
		turbo -= dt / (2.0 + 0.8 * niveaux[A.TURBO])
		if turbo <= 0.0:
			veut_turbo = false  # Il faut relâcher et réappuyer.
	if rail >= 0:
		_glisse_sur_rail(dt)
	else:
		_conduit(dt, volant)
	var avant_choc := h.velocity
	h.set_collision_mask_value(11, rail < 0)  # Plaine.COUCHE_TUYAUX : on glisse sur un tuyau, ou on s'y cogne.
	h.move_and_slide()
	_murs(avant_choc)
	_obstacles(m)
	var borne := m.borne(depart, h.position)
	if not borne.is_equal_approx(h.position):
		if absf(borne.x - h.position.x) > 0.001:
			h.velocity.x *= -0.4
		if absf(borne.z - h.position.z) > 0.001:
			h.velocity.z *= -0.4
		h.position = borne
	_sillage(dt)
	var fond := m.hauteur(h.position.x, h.position.z)
	if h.position.y < fond - 0.5:  # Jamais sous le terrain, quoi qu'il arrive.
		h.position.y = fond + VOL
		h.velocity.y = maxf(h.velocity.y, 0.0)
	m.plaine.suit_defis(depart, h.position, dt)
	m.livraisons.suit(dt)
	_ambiance_sonore()


func _conduit(dt: float, volant: float) -> void:
	var v := Vector2(h.velocity.x, h.velocity.z)
	var sol := _palpe()
	var au_sol := en_air <= 0.0
	var vmax := vitesse_max()
	var allure := clampf(v.length() / 25.0, 0.0, 1.0)
	# Le manche ne fait que tourner. Au frein, elle pivote plus fort et accroche moins : ça part en travers.
	var tour := lerpf(3.4, 2.5, allure) * (1.35 if veut_frein else 1.0) * (1.0 if au_sol else 0.6)
	h._cap = wrapf(h._cap - volant * (0.5 + 0.5 * absf(volant)) * tour * dt, -PI, PI)
	if cap_aide != INF and volant == 0.0:
		h._cap = lerp_angle(h._cap, cap_aide, minf(1.0, 2.2 * dt))
	var a := Vector2(-sin(h._cap), -cos(h._cap))
	var long := v.dot(a)
	if au_sol:
		var pedale := maxf(gaz, 0.6) if pousse else gaz
		if long < vmax:
			v += a * pedale * (acceleration() + (16.0 if pousse else 0.0)) * (1.0 - 0.75 * clampf(long / vmax, 0.0, 1.0)) * dt
		if veut_frein:
			if long > 1.0:
				v = v.move_toward(Vector2.ZERO, 19.0 * dt)
			elif gaz < 0.1:  # Presque arrêtée : elle recule doucement, pour se sortir d'un mur.
				v = v.move_toward(-a * 5.0, 9.0 * dt)
		v += Vector2(_normale.x, _normale.z) * 13.0 * dt
		# Le cœur de la conduite : l'élan de côté ne s'efface que peu à peu, et repart en partie devant.
		long = v.dot(a)
		var cote := v - a * long
		var reste := cote * exp(-accroche() * (0.6 if veut_frein else 1.0) * dt)
		if long > 0.0 and not veut_frein:
			long += (cote.length() - reste.length()) * 0.55
		v = a * long + reste
		derape = reste.length()
		if derape > 6.0:
			turbo = minf(1.0, turbo + dt * 0.12)
	else:
		derape = 0.0
		v += a * gaz * 4.0 * dt
	v *= exp(-(0.05 if gaz > 0.1 else 0.2) * dt)
	if v.length() > vmax:
		v = v.limit_length(maxf(vmax, v.length() - 7.0 * dt))
	v += Vector2(h.aspiration.x, h.aspiration.z) * dt * 2.0
	h.velocity.x = v.x
	h.velocity.z = v.y
	_altitude(dt, sol)
	if en_air > 0.0:
		if absf(h.entree.x) > 0.45:
			_vrille += -signf(h.entree.x) * 7.5 * dt
		_cherche_rail()


## Hauteur du sol sous la planche (rampes, toits et décombres compris), et sa pente.
func _palpe() -> float:
	var q := PhysicsRayQueryParameters3D.create(h.position + Vector3.UP * 0.9, h.position + Vector3.DOWN * 4.0, 1 | 2)
	var r := h.get_world_3d().direct_space_state.intersect_ray(q)
	var y := h.monde.eau.surface(h.position.x, h.position.z)
	sur_eau = y != Eau.SEC and h.position.y < y + 4.0 and (r.is_empty() or r.position.y < y)
	if sur_eau:  # Elle lévite au-dessus de l'eau comme au-dessus de la route.
		_normale = Vector3.UP
		return y
	if r.is_empty():
		_normale = Vector3.UP
		return h.position.y - 99.0
	_normale = r.normal if r.normal.y > 0.35 else Vector3.UP
	return r.position.y


func _altitude(dt: float, sol: float) -> void:
	var cible := sol + VOL
	var ecart := h.position.y - cible
	var pente := -(_normale.x * h.velocity.x + _normale.z * h.velocity.z) / _normale.y
	if veut_bondir and en_air <= 0.0:
		_tasse = minf(1.0, _tasse + dt * 1.9)
	elif _tasse > 0.0:
		if en_air <= 0.12:
			_bondit(maxf(pente, 0.0) * 0.6)
			_tasse = 0.0
			return
		_tasse = 0.0
	if ecart < 0.75 and (en_air <= 0.0 or h.velocity.y <= pente + 0.5):
		if en_air > 0.25:
			_reception(pente)
		en_air = 0.0
		var voulue := minf(pente - ecart * 11.0, maxf(pente, 0.0) + 16.0)  # Sortie du fond d'un lac, elle remonte sans être catapultée.
		# Elle monte sans discuter, mais ne plonge pas d'un coup : une bosse prise vite fait décoller.
		h.velocity.y = voulue if voulue > h.velocity.y else move_toward(h.velocity.y, voulue, 40.0 * dt)
	else:
		en_air += dt
		h.velocity.y -= 23.0 * dt


## Au ras de l'eau, elle soulève deux gerbes d'embruns et laisse des ronds derrière elle.
func _sillage(dt: float) -> void:
	var allure := Vector2(h.velocity.x, h.velocity.z).length()
	var ras := sur_eau and en_air <= 0.0 and rail < 0
	if _embruns == null:
		if not ras:
			return
		_fait_embruns()
	_embruns.emitting = ras and allure > 4.0
	_embruns.initial_velocity_max = 2.0 + minf(allure, 32.0) * 0.16
	_embruns.scale_amount_max = 0.6 + minf(allure, 32.0) * 0.035
	_rond -= dt
	if ras and _rond <= 0.0:
		_rond = 0.5 if allure < 3.0 else clampf(2.4 / allure, 0.09, 0.4)
		h.monde.eau.rond(h.position - h.avant() * 0.6, h.position.y - VOL, 1.6 + 0.05 * allure)


func _fait_embruns() -> void:
	_embruns = CPUParticles3D.new()
	var g := SphereMesh.new()
	g.radius = 0.13
	g.height = 0.26
	g.radial_segments = 6
	g.rings = 3
	_embruns.mesh = g
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.albedo_color = Color(0.92, 0.99, 1.0)
	_embruns.material_override = mat
	_embruns.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_embruns.amount = 34
	_embruns.lifetime = 0.55
	_embruns.emission_shape = CPUParticles3D.EMISSION_SHAPE_POINTS
	_embruns.emission_points = PackedVector3Array([Vector3(-0.55, -0.5, 0.6), Vector3(0.55, -0.5, 0.6), Vector3(-0.5, -0.5, 1.1), Vector3(0.5, -0.5, 1.1)])
	_embruns.direction = Vector3(0, 1.0, 0.7)
	_embruns.spread = 38.0
	_embruns.gravity = Vector3(0, -13, 0)
	_embruns.initial_velocity_min = 1.5
	_embruns.scale_amount_min = 0.3
	var courbe := Curve.new()
	courbe.add_point(Vector2(0, 1))
	courbe.add_point(Vector2(1, 0))
	_embruns.scale_amount_curve = courbe
	add_child(_embruns)


func _bondit(elan := 0.0) -> void:
	h.velocity.y = 8.5 + 1.3 * niveaux[A.RESSORT] + 5.5 * _tasse + elan
	en_air = 0.01
	_vrille = 0.0
	h._tassement = -0.3
	Jeu.son("saut", -2.0, 0.9)


func _reception(pente: float) -> void:
	var tours := roundi(absf(_vrille) / TAU)
	h._tassement = clampf((pente - h.velocity.y) * 0.025, 0.1, 0.45)
	if sur_eau:
		h.monde.eau.plouf(h.position - Vector3.UP * VOL, clampf(-h.velocity.y / 14.0, 0.4, 1.6), "")
	turbo = minf(1.0, turbo + minf(en_air, 2.0) * 0.12 + tours * 0.25)
	Jeu.son("baffe", -10.0, 0.8)
	if tours > 0:
		h.monde.destruction.texte(h.position + Vector3.UP * 3.0, "%d° !" % (tours * 360), Color(0.5, 0.9, 1.0), 1.3)
		h.monde.gagne_xp(6 * tours)
	elif en_air > 1.3:
		h.monde.destruction.texte(h.position + Vector3.UP * 3.0, ["YOUHOU !", "IL VOLE !", "MAMAN !"].pick_random(), Color(0.5, 0.9, 1.0), 1.2)
	_vrille = wrapf(_vrille, -PI, PI)


# --- Tuyaux --------------------------------------------------------------------

func _cherche_rail() -> void:
	if h.velocity.y > 3.0 or _choc > 0.0:
		return
	for r in h.monde.plaine.rails.size():
		var l := h.monde.plaine.rails[r]
		for k in l.size() - 1:
			if absf(l[k].x - h.position.x) > 8.0 or absf(l[k].z - h.position.z) > 8.0:
				continue
			var p := Geometry3D.get_closest_point_to_segment(h.position, l[k], l[k + 1])
			var d := h.position - p
			if absf(d.y) < 1.3 and Vector2(d.x, d.z).length() < 1.7:
				rail = r
				_s = k + p.distance_to(l[k]) / l[k].distance_to(l[k + 1])
				_sens = 1.0 if h.velocity.dot(l[k + 1] - l[k]) >= 0.0 else -1.0
				en_air = 0.0
				_vrille = 0.0
				Jeu.son("ting", 0.0, 0.7)
				h.monde.destruction.texte(p + Vector3.UP * 3.0, "SCRIIITCH !", Color(1, 0.8, 0.3), 1.1)
				return


func _glisse_sur_rail(dt: float) -> void:
	var l := h.monde.plaine.rails[rail]
	var k := clampi(int(_s), 0, l.size() - 2)
	var seg := l[k + 1] - l[k]
	var plat := maxf(16.0, Vector2(h.velocity.x, h.velocity.z).length() + 2.5 * dt)
	turbo = minf(1.0, turbo + dt * 0.35)
	_s += _sens * plat * dt / seg.length()
	var fini := _s <= 0.0 or _s >= l.size() - 1.0
	k = clampi(int(_s), 0, l.size() - 2)
	seg = (l[k + 1] - l[k]).normalized() * _sens
	var but := l[k].lerp(l[k + 1], clampf(_s - k, 0.0, 1.0)) + Vector3.UP * 0.25
	h._cap = lerp_angle(h._cap, atan2(-seg.x, -seg.z), minf(1.0, dt * 10.0))
	_normale = Vector3.UP
	derape = 0.0
	if veut_bondir:
		_tasse = minf(1.0, _tasse + dt * 1.9)
	if fini or (_tasse > 0.0 and not veut_bondir):
		rail = -1
		h.velocity = Vector3(seg.x, 0, seg.z).normalized() * plat
		_choc = 0.35  # Ne se raccroche pas aussitôt.
		_bondit()
		_tasse = 0.0
		return
	h.position = h.position.lerp(but, minf(1.0, dt * 18.0))
	h.velocity = seg * plat


# --- Chocs ---------------------------------------------------------------------

func _murs(avant: Vector3) -> void:
	if rail >= 0:
		return
	for k in h.get_slide_collision_count():
		var c := h.get_slide_collision(k)
		var n := c.get_normal()
		if n.y > 0.5:
			continue
		var force := -avant.dot(n)
		if force < 7.0 or _choc > 0.0:
			continue
		_choc = 0.3
		var m := h.monde
		var niv := m.niveau
		var casse := 0
		if c.get_collider() and (c.get_collider() as CollisionObject3D).collision_layer & 2:
			casse = m.blocs_casses
			m.frappe_zone(c.get_position(), Puissance.rayon(niv) * 1.1, h.degats(niv) * 1.6, avant * 0.9)
			casse = m.blocs_casses - casse
			if casse > 0:
				m.livraisons.casse()
		if casse > 6 and Puissance.cran(niv) >= 6.0:  # Il est passé au travers.
			h.velocity = avant * 0.85
		else:
			h.velocity = avant.bounce(n) * 0.45 + Vector3.UP * 2.0
			_bosse(force)
			if c.get_collider() and (c.get_collider() as CollisionObject3D).collision_layer & Plaine.COUCHE_TUYAUX:
				Jeu.son("ting", 2.0, 0.55)  # Un tuyau, ça résonne.
		return


func _bosse(force: float) -> void:
	h._etourdi = 0.8
	h.monde.secousse(h.position, clampf(force * 0.02, 0.15, 0.6))
	h.monde.destruction.texte(h.position + Vector3.UP * 2.6, ["BONK !", "AÏE.", "PARDON !", "OUILLE !"].pick_random(), Color(1, 0.7, 0.3), 1.1)
	Jeu.son("baffe", 0.0, 0.9)
	Jeu.vibre(60)
	if h.monde.plaine.defi:
		h.monde.plaine.defi.chocs += 1


## Les petites choses éclatent sans presque ralentir ; un arbre, lui, se fait sentir.
func _obstacles(m: Monde) -> void:
	var v := h.velocity
	var allure := Vector2(v.x, v.z).length()
	if allure < 5.0:
		return
	for o: Objet in m.objets.duplicate():
		var d := o.position - h.position
		if o._parti or absf(d.x) > 2.6 or absf(d.z) > 2.6 or d.y < -3.6 or d.y > 2.0:
			continue
		if Vector2(d.x, d.z).length() < o.rayon + 0.6:
			o.encaisse(99.0, v * 0.8 + Vector3.UP * 3.0, m)
			m.livraisons.casse()
			h.velocity *= o.frein
			turbo = minf(1.0, turbo + 0.05)
			if o.frein < 0.75:
				_bosse(allure)
	for e: Ennemi in m.ennemis.duplicate():
		if not e.vole and e.position.distance_to(h.position) < (3.0 if e.type == Ennemi.Type.CHAR else 1.8):
			if e.encaisse(h.degats(m.niveau) * (1.0 + allure * 0.08), v * 0.9 + Vector3.UP * 7.0):
				turbo = minf(1.0, turbo + 0.1)
				Jeu.son("baffe", -2.0, 1.2)
	if m.plaine.dedans(h.position.x):
		for k in m.plaine.arbres_pres(h.position, 2.3):
			var arbre := m.plaine.arbres[k]
			var d := Vector2(arbre.p.x - h.position.x, arbre.p.z - h.position.z).length()
			if d < 0.95:
				m.plaine.deracine(k, v * 0.7 + Vector3.UP * 4.0)
				m.livraisons.casse()
				h.velocity.x *= 0.4
				h.velocity.z *= 0.4
				_bosse(allure)
				return
			if allure > 14.0 and Time.get_ticks_msec() > arbre.frole:
				arbre.frole = Time.get_ticks_msec() + 4000.0
				turbo = minf(1.0, turbo + 0.08)
				if randf() < 0.3:
					m.destruction.texte(arbre.p + Vector3.UP * 2.5, "FRÔLÉ !", Color(0.6, 1.0, 0.6), 0.7)


# --- Allure --------------------------------------------------------------------

func _ambiance_sonore() -> void:
	var allure := Vector2(h.velocity.x, h.velocity.z).length()
	_moteur.pitch_scale = 0.7 + allure * 0.03 + (0.25 if pousse else 0.0)
	_moteur.volume_db = -20.0 + minf(allure, 30.0) * 0.25


## Place le héros sur la planche. Appelé à la fin de son animation habituelle.
func pose(dt: float) -> void:
	var mo := h._modele
	var allure := Vector2(h.velocity.x, h.velocity.z).length()
	var a := Vector2(-sin(h._cap), -cos(h._cap))
	var cote := a.orthogonal().dot(Vector2(h.velocity.x, h.velocity.z))  # Vers où il dérape.
	_penche = lerpf(_penche, clampf(cote * 0.035, -0.6, 0.6), minf(1.0, dt * 8.0))
	var av := Vector3(a.x, 0, a.y)
	var pente := atan2(-_normale.dot(av), _normale.y) if en_air <= 0.0 else clampf(h.velocity.y * 0.03, -0.45, 0.45)
	_tangage = lerpf(_tangage, pente, minf(1.0, dt * 10.0))
	if en_air <= 0.0:
		_vrille = lerpf(_vrille, 0.0, minf(1.0, dt * 9.0))
	mo.rotation = Vector3(_tangage, h._cap + _vrille, _penche + sin(h._etourdi * 14.0) * 0.2 * minf(1.0, h._etourdi))
	mo.position.y = sin(Time.get_ticks_msec() * 0.004) * 0.05
	_lueur.albedo_color = _lueur.albedo_color.lerp(Color(1.0, 0.62, 0.25) if pousse else Color(0.45, 0.9, 1.0), minf(1.0, dt * 10.0))
	var jet := 0.15 + 0.02 * minf(allure, 30.0) + (0.6 if pousse else 0.0)
	for f in _flammes:  # Il tremble un peu, sinon on dirait du plastique.
		f.scale.z = lerpf(f.scale.z, jet, minf(1.0, dt * 8.0)) * randf_range(0.94, 1.06)
	_feu.emitting = pousse or allure > 12.0
	_feu.color = Color(1.0, 0.6, 0.2) if pousse else Color(0.55, 0.9, 1.0)
	_etincelles.emitting = rail >= 0 or (derape > 7.0 and en_air <= 0.0)
	_etincelles.color = Color(1.0, 0.85, 0.35) if rail >= 0 else Color(0.85, 0.8, 0.6)
