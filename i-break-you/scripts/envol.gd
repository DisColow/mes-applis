class_name Envol
extends RefCounted
## La démesure : voler pour de vrai, puis retomber comme une météorite.
## heros.gd appelle avance() à chaque pas ; vrai veut dire « je m'occupe du mouvement ».

const APPUI := 0.22  ## SAUT tenu en l'air depuis ce temps-là : il décolle.
const TURBO := 2.1  ## Fois plus vite, à plat comme en montée : près de 400 km/h.
const PLAFOND := 320.0
const LIBRE := 48.0  ## Au-dessus de toutes les crêtes : il survole le monde entier, décor compris.
const LENT := 20.0
const VITE := 52.0
const MONTEE := 46.0
const BANG := 42.0
const CHUTE_MAX := 210.0
const HAUTEUR_METEORE := 22.0  ## En dessous, ce n'est qu'un plongeon.

var h: Heros
var vole := false
var descend := false  ## Bouton DESCENDRE.
var meteore := -1.0  ## Temps de chute, -1 sinon.
var haut := 0.0  ## D'où la météorite est partie, au-dessus du sol.
var turbo := 0.0  ## De 0 à 1.
var _anneaux := 0.0
var elan := 0.0  ## De 0 à 1 : il accélère tant qu'il file.
var _tenu := 0.0
var _vire := 0.0  ## Virage en cours, de -1 à 1 : il se penche dedans.
var _pose := 0.0  ## De 0 (debout) à 1 (en vol) : la posture se fond au lieu de sauter.
var _incl := 0.0
var _bat := 0.0
var _bang := false
var _t := 0.0
var _feu: MeshInstance3D
var _ondes: Array[Dictionary] = []


func arrete() -> void:
	vole = false
	descend = false
	elan = 0.0
	turbo = 0.0
	if meteore >= 0.0:
		meteore = -1.0
		_eteint()


func altitude() -> float:
	return h.position.y - h.monde.sol_sous(h.position)


func avance(dt: float, libre: bool) -> bool:
	_avance_ondes(dt)
	_t += dt
	_tenu = _tenu + dt if h.saut_tenu else 0.0
	if not libre or h.planche.active or h.grimpe.accroche() or h._pouvoir >= 0:
		arrete()
		return false
	if h._ecrase:
		if meteore < 0.0:
			var alt := altitude()
			var en_vol := vole
			vole = false
			if not (h.acro.sait(Acrobaties.A.METEORE) and (alt > HAUTEUR_METEORE or (en_vol and h.position.y >= LIBRE))):
				return false
			_part(alt)
		_tombe(dt)
		return true
	if meteore >= 0.0:
		arrete()
		return false
	if not vole:
		if h.is_on_floor() or _tenu < APPUI or h.porte or h._bouscule > 0.0 or not h.acro.sait(Acrobaties.A.VOL):
			return false
		vole = true
		h.acro.arrete()
		Jeu.son("vent", 2.0, 0.5)
		Jeu.vibre(50)
		h.monde.destruction.poussiere(h.position, 2.0, Color(0.92, 0.95, 1.0))
	_vole(dt)
	return true


func _vole(dt: float) -> void:
	var d := Vector3.ZERO
	if h.entree.length() > 0.12:
		d = Vector3(h.entree.x, 0, h.entree.y).limit_length(1.0).rotated(Vector3.UP, h.monde.camera.lacet)
	turbo = move_toward(turbo, 1.0 if h.turbo else 0.0, dt * (1.6 if h.turbo else 1.1))
	var fois := lerpf(1.0, TURBO * (1.38 if h.competences.sait(Competences.S.SUPERSONIQUE) else 1.0), smoothstep(0.0, 1.0, turbo))
	var lourd := (0.7 if h.fardeau.tient() else 1.0) * fois
	var pousse := d.length()
	elan = move_toward(elan, smoothstep(0.5, 0.95, pousse), dt * (0.55 if pousse > 0.5 else 1.1))
	_sillage(dt)
	var plat := Vector3(h.velocity.x, 0, h.velocity.z)
	var allure := plat.length()
	var but := pousse * lerpf(LENT, VITE, smoothstep(0.0, 1.0, elan)) * lourd
	if pousse > 0.0 and allure > 6.0 and plat.dot(d) > -0.5 * allure * pousse:
		# Il tourne en courbe : la direction pivote, la vitesse reste.
		var de := atan2(-plat.x, -plat.z)
		var ecart := angle_difference(de, atan2(-d.x, -d.z))
		var tour := lerpf(6.0, 2.6, clampf(allure / VITE, 0.0, 1.0)) * lerpf(1.0, 0.75, turbo)
		var cap := de + clampf(ecart * (1.0 - exp(-5.0 * dt)), -tour * dt, tour * dt)
		allure = lerpf(allure, but, 1.0 - exp(-2.6 * dt))
		plat = Vector3(-sin(cap), 0, -cos(cap)) * allure
	else:
		plat = plat.lerp(d.normalized() * but, 1.0 - exp(-(3.2 if pousse > 0.0 else 2.4) * dt))
	var vers := 0.0
	if h.saut_tenu:
		vers = MONTEE * lourd
	elif descend:
		vers = -MONTEE * lourd
	else:
		vers = 0.6 * sin(_t * 2.4)
	# Aux deux bouts, il ralentit au lieu de buter.
	vers = minf(vers, maxf(0.0, (PLAFOND - h.position.y) * 2.0))
	if vers < -1.0:
		var fond := h.monde.sol_sous(h.position)
		if h.position.y >= LIBRE and h.monde.jouable(h.position).distance_to(h.position) > 0.05:
			fond = LIBRE
			vers = maxf(vers, -(h.position.y - fond) * 2.5)
			if pousse == 0.0:  # Il veut se poser, mais dessous ce n'est que du décor : il glisse vers la carte.
				plat = plat.lerp((h.monde.jouable(h.position) - h.position).normalized() * 18.0, 1.0 - exp(-3.0 * dt))
		else:
			vers = maxf(vers, -4.0 - maxf(0.0, h.position.y - fond) * 1.8)
	if h.position.y < LIBRE + 2.0 and allure > 12.0:  # Une crête arrive : il passe par-dessus tout seul.
		var loin := h.position + plat * 0.9
		if h.monde.jouable(loin).distance_to(loin) > 0.5:
			vers = maxf(vers, 46.0 * fois)
	if not descend and allure > 3.0:  # En rase-mottes, il suit les collines au lieu de les raboter.
		var ici := h.position + plat * 0.45
		var sol := maxf(h.monde.hauteur(ici.x, ici.z), h.monde.hauteur(h.position.x, h.position.z))
		if h.position.y < sol + 2.0:
			vers = maxf(vers, (sol + 2.0 - h.position.y) * 5.0)
	h.velocity = Vector3(plat.x, lerpf(h.velocity.y, vers, 1.0 - exp(-(2.4 if absf(vers) > 1.0 else 3.4) * dt)), plat.z)
	var avant_cap := h._cap
	if pousse > 0.0 and allure > 1.0:
		h._cap = lerp_angle(h._cap, atan2(-plat.x, -plat.z), 1.0 - exp(-9.0 * dt))
	_vire = lerpf(_vire, clampf(angle_difference(avant_cap, h._cap) / dt * 0.4, -1.0, 1.0) * clampf(allure / 25.0, 0.0, 1.0), 1.0 - exp(-6.0 * dt))
	_perce()
	if allure > BANG and not _bang:  # Le mur du son, en slip.
		_bang = true
		h.monde.destruction.texte(h.position + Vector3.UP * 3.0, "BANG !", Color(0.75, 0.95, 1.0), 2.2)
		anneau(h.position + Vector3.UP, h.velocity.normalized(), 9.0, 0.45, Color(0.9, 0.97, 1.0, 0.6))
		Jeu.son("boum", 0.0, 1.5)
		Jeu.vibre(70)
	elif allure < BANG - 10.0:
		_bang = false


func allume_turbo() -> void:
	var d := h.velocity.normalized() if h.velocity.length() > 5.0 else h.avant()
	anneau(h.position + Vector3.UP, d, 7.0, 0.4, Color(1.0, 0.85, 0.4, 0.7))
	h.monde.destruction.texte(h.position + Vector3.UP * 3.0, ["TURBOOO !", "PLUS VITE !", "VROUM !"].pick_random(), Color(1, 0.8, 0.3), 1.8)


## En turbo, il laisse des anneaux derrière lui.
func _sillage(dt: float) -> void:
	_anneaux -= dt
	if turbo > 0.6 and _anneaux <= 0.0 and h.velocity.length() > 60.0:
		_anneaux = 0.28
		anneau(h.position + Vector3.UP, h.velocity.normalized(), 4.5, 0.5, Color(1.0, 0.95, 0.8, 0.4))


## Lancé, il traverse les immeubles au lieu de s'arrêter net dessus.
func _perce() -> void:
	var v := h.velocity.length()
	if v < 16.0 or h.fardeau.tient():
		return
	var d := h.velocity / v
	var devant := h.position + Vector3.UP * 0.9 + d * (1.4 + v * 0.05)
	for b in h.monde.batiments:
		if b.restants == 0 or not b.boite_englobante().has_point(devant):
			continue
		for cote: float in [0.0, 0.9, -0.9]:
			var i := b.bloc_a(devant + d.cross(Vector3.UP) * cote)
			if i >= 0 and h.force(h.monde.niveau) >= int(Puissance.FORCES[b.mats[i]]):
				h.acro._perce(b, devant, d)
				return


## Après le déplacement : il se pose dès qu'il touche le sol.
func fin_du_pas() -> void:
	if meteore >= 0.0:
		var bas := h.monde.sol_sous(h.position + Vector3.UP * 4.0)
		if h.is_on_floor() or h.position.y < bas:
			h.position.y = maxf(h.position.y, bas)
			_impact()
	elif vole and h.is_on_floor() and not h.saut_tenu and (descend or Vector2(h.velocity.x, h.velocity.z).length() < 14.0):
		vole = false
		descend = false
		h._tassement = 0.35
		h.monde.destruction.poussiere(h.position + Vector3.UP * 0.2, 1.6, Color(0.88, 0.82, 0.7))


func force() -> float:
	return clampf((haut - 18.0) / 160.0, 0.0, 1.0)


func rayon() -> float:
	return lerpf(13.0, 34.0, force()) * (1.25 if h.competences.sait(Competences.S.COMETE) else 1.0)


func _part(alt: float) -> void:
	meteore = 0.0
	haut = maxf(alt, h.position.y)
	h.collision_mask = 1  # Il traverse les toits : c'est le sol qu'il vise.
	h.velocity = Vector3(h.velocity.x * 0.3, 14.0, h.velocity.z * 0.3)
	Jeu.son("alarme", -6.0, 1.4)
	h.monde.destruction.texte(h.position + Vector3.UP * 3.0, ["MOI TOMBER !", "POUSSEZ-VOUS !", "MÉTÉO : MOI."].pick_random(), Color(1, 0.7, 0.25), 1.8)
	if _feu == null:
		var f := Formes.new()
		for k in 3:  # Trois flammes l'une dans l'autre, la pointe vers le haut.
			f.cylindre(1.7 - 0.45 * k, 0.05, 7.0 + 1.6 * k, Vector3(0, 3.6 + 0.7 * k, 0), [Color(1.0, 0.36, 0.1), Color(1.0, 0.66, 0.15), Color(1.0, 0.95, 0.55)][k], Vector3.ZERO, 7)
		f.boule(Vector3(1.75, 1.2, 1.75), Vector3(0, 0.3, 0), Color(1.0, 0.45, 0.12), 8, 4)
		_feu = f.noeud(false)
		_feu.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		_feu.visible = false
		h.add_child(_feu)


func _tombe(dt: float) -> void:
	meteore += dt
	var m := h.monde
	if meteore < 0.35:  # Il s'arrête, regarde en bas, puis part.
		h.velocity = h.velocity.move_toward(Vector3.UP * 2.0, dt * 60.0)
	else:
		if not _feu.visible:
			_feu.visible = true
			Jeu.son("roquette", 2.0, 0.6)
		h.velocity.y = maxf(minf(h.velocity.y, 0.0) - 190.0 * dt, -CHUTE_MAX)
		var d := Vector3(h.entree.x, 0, h.entree.y).rotated(Vector3.UP, m.camera.lacet) * 22.0
		var but := m.jouable(h.position)
		if but.distance_to(h.position) > 0.1:  # Au-dessus du décor : il revient vers la carte avant de toucher.
			d = (but - h.position) * 5.0
			if h.position.y < LIBRE + 8.0:
				h.position.x = but.x
				h.position.z = but.z
		h.velocity.x = move_toward(h.velocity.x, d.x, dt * 160.0)
		h.velocity.z = move_toward(h.velocity.z, d.z, dt * 160.0)
	var but := m.jouable(h.position)
	var cible := Vector3(but.x, m.sol_sous(Vector3(but.x, h.position.y, but.z)), but.z)
	m.zones.disque("meteore", cible, rayon(), Zones.HEROS, clampf(1.0 - (h.position.y - cible.y) / maxf(haut, 1.0), 0.0, 1.0), rayon() * 0.9)


func _eteint() -> void:
	h.collision_mask = Heros.MASQUE
	if _feu:
		_feu.visible = false


func _impact() -> void:
	var m := h.monde
	var k := force()
	var r := rayon()
	var ici := h.position
	meteore = -1.0
	h._ecrase = false
	h._au_sol = true
	h.velocity = Vector3.ZERO
	_eteint()
	m.frappe_zone(ici + Vector3.UP * 1.5, r * 0.9, 500.0, Vector3.UP * 26.0)
	if ici.x > -Monde.BORD_X - 3.0:  # Le mont Bobo, lui, tient bon.
		m.arrache_sol(ici, r, lerpf(4.0, 8.0, k), Vector3.ZERO)
	else:
		m.fissure(ici, 7.0)
	_ondes.append({"ici": ici, "r": r * 0.7, "max": r * 2.1, "faits": {}, "t": 0.0})
	anneau(ici + Vector3.UP * 1.2, Vector3.UP, r * 2.2, 0.75, Color(1.0, 0.86, 0.55, 0.75))
	anneau(ici + Vector3.UP * 3.0, Vector3.UP, r * 1.3, 0.5, Color(1.0, 1.0, 0.95, 0.8))
	m.explosions._eclat(ici + Vector3.UP * 2.0, r * 0.75)
	for j in 10:
		var a := j * TAU / 10.0
		m.destruction.poussiere(ici + Vector3(cos(a), 0.15, sin(a)) * r * 0.75, 5.0 + 3.0 * k, Color(0.85, 0.72, 0.58))
	for j in 4:
		m.ecarte_nuages(ici, Vector3.FORWARD.rotated(Vector3.UP, j * PI / 2))
	m.destruction.texte(ici + Vector3.UP * 7.0, ["MÉTÉORITE !", "NOUVEAU LAC !", "TROU OFFERT !", "ATTERRI. BIEN."].pick_random(), Color(1, 0.55, 0.15), 2.6 + 1.6 * k)
	m.secousse(ici, 1.1)
	m.arret_sur_image(0.2)
	Jeu.son("boum", 6.0, 0.5)
	Jeu.son("sol", 5.0, 0.8)
	Jeu.vibre(600)
	h._tassement = 0.6
	h._etourdi = 0.9
	h._recharge(4.0)


## Le souffle s'éloigne du cratère et couche tout vers l'extérieur.
func _avance_ondes(dt: float) -> void:
	var m := h.monde
	for i in range(_ondes.size() - 1, -1, -1):
		var o := _ondes[i]
		o.r += 60.0 * dt
		o.t += dt
		var ici: Vector3 = o.ici
		for b in m.batiments:
			if b.restants == 0 or o.faits.has(b):
				continue
			var d := Vector3(b.position.x - ici.x, 0, b.position.z - ici.z)
			if d.length() - b.taille.x * 0.8 < o.r:
				o.faits[b] = true
				if not b.souche and b.restants > 6:
					b._abat(d.normalized() if d.length() > 0.5 else Vector3.FORWARD)
		for e: Ennemi in m.ennemis.duplicate():
			var d := Vector3(e.position.x - ici.x, 0, e.position.z - ici.z)
			if not e.vole and d.length() < o.r:
				e.encaisse(80.0, d.normalized() * 22.0 + Vector3.UP * 12.0)
		for x: Objet in m.objets.duplicate():
			var d := Vector3(x.position.x - ici.x, 0, x.position.z - ici.z)
			if not x._parti and d.length() < o.r:
				x.encaisse(80.0, d.normalized() * 18.0 + Vector3.UP * 6.0, m)
		if m.armee and Engine.get_physics_frames() % 3 == 0:
			for j in 10:
				var u := Vector3.FORWARD.rotated(Vector3.UP, j * TAU / 10.0)
				var p: Vector3 = ici + u * o.r
				p.y = m.hauteur(p.x, p.z) + 1.0
				m.armee.frappe(p, 9.0, u * 24.0 + Vector3.UP * 8.0)
		if o.r > o.max:
			_ondes.remove_at(i)


## Un anneau plat qui grandit et s'efface.
func anneau(ici: Vector3, axe: Vector3, r: float, duree: float, coul: Color) -> void:
	var n := MeshInstance3D.new()
	var t := TorusMesh.new()
	t.inner_radius = 0.82
	t.outer_radius = 1.0
	t.rings = 40
	t.ring_segments = 4
	n.mesh = t
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.albedo_color = coul
	n.material_override = mat
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	h.monde.add_child(n)
	n.position = ici
	n.quaternion = Quaternion(Vector3.UP, axe.normalized()) if axe.normalized().dot(Vector3.UP) > -0.99 else Quaternion(Vector3.RIGHT, PI)
	var tw := n.create_tween().set_parallel()
	tw.tween_property(n, "scale", Vector3(r, r * 0.5, r), duree).from(Vector3.ONE * r * 0.1).set_trans(Tween.TRANS_QUART).set_ease(Tween.EASE_OUT)
	tw.tween_property(mat, "albedo_color:a", 0.0, duree).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.chain().tween_callback(n.queue_free)


func pose(dt: float) -> void:
	_pose = move_toward(_pose, 1.0 if vole or meteore >= 0.0 else 0.0, dt * (4.5 if vole else 6.0))
	if _pose <= 0.0:
		h._cape.rotation.x = 0.0
		_incl = clampf(-wrapf(h._modele.rotation.x, -PI, PI), 0.0, PI)  # Il repart de sa posture du moment.
		_vire = 0.0
		return
	var m := h._modele
	var t := Time.get_ticks_msec() * 0.001
	var js := h._jambes
	var bs := h._bras
	var k := smoothstep(0.0, 1.0, _pose)
	h._corps.rotation = h._corps.rotation.lerp(Vector3.ZERO, k)
	h._corps.position.y = lerpf(h._corps.position.y, h._hanche, k)
	if meteore >= 0.0:
		# Les deux poings devant, la tête en bas.
		_incl = lerpf(_incl, PI * 0.97, 1.0 - exp(-14.0 * dt))
		_couche(m, 0.0, k)
		for i in 2:
			bs[i].rotation = bs[i].rotation.lerp(Vector3(3.05, 0, 0.12 if i == 0 else -0.12), k)
			js[i].rotation.x = 0.1 * sin(t * 30.0 + i * PI)
		h._cape.rotation.x = 0.4 + 0.2 * sin(t * 40.0)
		_feu.position = h.vue() - h.position
		_feu.scale = Vector3(1.0 + 0.12 * sin(t * 37.0), clampf((meteore - 0.35) * 3.0, 0.1, 1.5) * (1.0 + 0.1 * sin(t * 51.0)), 1.0 + 0.12 * cos(t * 33.0))
		return
	var v := Vector2(h.velocity.x, h.velocity.z).length()
	var y := h.velocity.y
	# Le corps s'aligne sur la trajectoire : debout quand il monte droit, à plat quand il file, piqué quand il plonge.
	var file := clampf(v / 30.0, 0.0, 1.0)
	var file3 := clampf(Vector2(v, maxf(y, 0.0)).length() / 30.0, 0.0, 1.0)
	var vers := atan2(v, y) if v > 0.5 and y > 0.0 else file * (PI / 2 + atan2(-y, maxf(v, 8.0)))
	vers = clampf(vers * file3, 0.0, 2.3) if not h.fardeau.tient() else 0.35 * file
	_incl = lerpf(_incl, vers if vole else 0.0, 1.0 - exp(-7.0 * dt))
	_couche(m, _vire * 0.9, k)
	var b0 := Vector3(2.95, 0, 0)
	var b1 := Vector3(2.95, 0, 0)
	if not h.fardeau.tient():  # Un poing en avant, l'autre sur la hanche ; à l'arrêt, les deux.
		b0 = Vector3(lerpf(-0.35, 0.1, file3), 0, lerpf(-0.75, -0.3, file3))
		b1 = Vector3(lerpf(-0.35, 3.0, file3), 0, lerpf(0.75, 0.0, file3))
		h._prise.rotation.x = lerpf(h._prise.rotation.x, 0.1, file3 * k)
	bs[0].rotation = bs[0].rotation.lerp(b0, k)
	bs[1].rotation = bs[1].rotation.lerp(b1, k)
	js[0].rotation.x = lerpf(js[0].rotation.x, -0.1 + 0.1 * sin(t * 5.0), k)
	js[1].rotation.x = lerpf(js[1].rotation.x, 0.35 * (1.0 - file3) - 0.1 + 0.1 * sin(t * 5.0 + 2.0), k)
	_bat += dt * (6.0 + 22.0 * file3)
	h._cape.rotation.x = ((0.12 + 0.1 * file3) * sin(_bat) + 0.15) * k


## Bascule autour du ventre, pas des pieds : le corps ne se balance pas quand il se couche.
func _couche(m: Node3D, roulis: float, k: float) -> void:
	var milieu := 0.95 * m.scale.y
	m.rotation.x = -_incl
	m.rotation.z = roulis * k
	m.position = Vector3.UP * milieu - Basis.from_euler(m.rotation) * Vector3.UP * milieu
