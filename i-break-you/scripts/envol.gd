class_name Envol
extends RefCounted
## La démesure : voler pour de vrai, puis retomber comme une météorite.
## heros.gd appelle avance() à chaque pas ; vrai veut dire « je m'occupe du mouvement ».

const APPUI := 0.16  ## SAUT tenu en l'air depuis ce temps-là : il décolle.
const PLAFOND := 320.0
const LIBRE := 48.0  ## Au-dessus de toutes les crêtes : il survole le monde entier, décor compris.
const LENT := 20.0
const VITE := 52.0
const BANG := 42.0
const CHUTE_MAX := 210.0
const HAUTEUR_METEORE := 22.0  ## En dessous, ce n'est qu'un plongeon.

var h: Heros
var vole := false
var descend := false  ## Bouton DESCENDRE.
var meteore := -1.0  ## Temps de chute, -1 sinon.
var haut := 0.0  ## D'où la météorite est partie, au-dessus du sol.
var elan := 0.0  ## De 0 à 1 : il accélère tant qu'il file.
var _tenu := 0.0
var _grimpe := 0.0
var _bang := false
var _t := 0.0
var _feu: MeshInstance3D
var _ondes: Array[Dictionary] = []


func arrete() -> void:
	vole = false
	descend = false
	elan = 0.0
	_grimpe = 0.0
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
		if h.is_on_floor() or _tenu < APPUI or h.velocity.y > 8.0 or h.porte or h._bouscule > 0.0 or not h.acro.sait(Acrobaties.A.VOL):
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
	var lourd := 0.7 if h.fardeau.tient() else 1.0
	elan = move_toward(elan, d.length() if d.length() > 0.6 else 0.0, dt * (0.5 if d.length() > 0.6 else 1.6))
	var vit := d * lerpf(LENT, VITE, smoothstep(0.0, 1.0, elan)) * lourd
	var plat := Vector3(h.velocity.x, 0, h.velocity.z).move_toward(vit, dt * (55.0 if d != Vector3.ZERO else 38.0))
	var vers := 0.0
	if h.saut_tenu:
		vers = 1.0
	elif descend:
		vers = -1.0
	_grimpe = move_toward(_grimpe, vers, dt * (0.6 if vers != 0.0 and signf(vers) == signf(_grimpe) else 3.0))
	var y := (18.0 * signf(vers) + 30.0 * _grimpe) * lourd if vers != 0.0 else 0.6 * sin(_t * 2.4)
	if h.position.y > PLAFOND and y > 0.0:
		y = 0.0
	if h.position.y < 14.0:
		y = maxf(y, -16.0)
	h.velocity = Vector3(plat.x, move_toward(h.velocity.y, y, dt * 90.0), plat.z)
	if d != Vector3.ZERO:
		h._cap = lerp_angle(h._cap, atan2(-d.x, -d.z), minf(1.0, dt * 7.0))
	var allure := plat.length()
	if allure > BANG and not _bang:  # Le mur du son, en slip.
		_bang = true
		h.monde.destruction.texte(h.position + Vector3.UP * 3.0, "BANG !", Color(0.75, 0.95, 1.0), 2.2)
		anneau(h.position + Vector3.UP, h.velocity.normalized(), 9.0, 0.45, Color(0.9, 0.97, 1.0, 0.6))
		Jeu.son("boum", 0.0, 1.5)
		Jeu.vibre(70)
		h.monde.camera.secoue(0.5)
	elif allure < BANG - 10.0:
		_bang = false


## Après le déplacement : il se pose dès qu'il touche le sol.
func fin_du_pas() -> void:
	if meteore >= 0.0:
		var bas := h.monde.sol_sous(h.position + Vector3.UP * 4.0)
		if h.is_on_floor() or h.position.y < bas:
			h.position.y = maxf(h.position.y, bas)
			_impact()
	elif vole and h.is_on_floor() and not h.saut_tenu:
		vole = false
		descend = false
		h._tassement = 0.35
		h.monde.destruction.poussiere(h.position + Vector3.UP * 0.2, 1.6, Color(0.88, 0.82, 0.7))


func force() -> float:
	return clampf((haut - 18.0) / 160.0, 0.0, 1.0)


func rayon() -> float:
	return lerpf(13.0, 34.0, force())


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


func pose() -> void:
	if not vole and meteore < 0.0:
		h._cape.rotation.x = 0.0
		return
	var m := h._modele
	var t := Time.get_ticks_msec() * 0.001
	var js := h._jambes
	var bs := h._bras
	h._corps.rotation = Vector3.ZERO
	h._corps.position.y = h._hanche
	if meteore >= 0.0:
		# Les deux poings devant, la tête en bas.
		var k := smoothstep(0.1, 0.35, meteore)
		m.rotation.x = -PI * 0.97 * k
		m.position = Vector3.UP * (1.9 * m.scale.y * k)
		m.rotation.z = 0.0
		for i in 2:
			bs[i].rotation = Vector3(3.05, 0, 0.12 if i == 0 else -0.12)
			js[i].rotation.x = 0.1 * sin(t * 30.0 + i * PI)
		h._cape.rotation.x = 0.4 + 0.2 * sin(t * 40.0)
		_feu.scale = Vector3(1.0 + 0.12 * sin(t * 37.0), clampf((meteore - 0.35) * 3.0, 0.1, 1.5) * (1.0 + 0.1 * sin(t * 51.0)), 1.0 + 0.12 * cos(t * 33.0))
		return
	var v := Vector2(h.velocity.x, h.velocity.z).length()
	var file := clampf(v / 34.0, 0.0, 1.0)
	m.rotation.x = -1.4 * file
	m.position = Vector3.UP * 0.7 * file
	var virage := 0.0
	if h.entree.length() > 0.12:
		var d := Vector3(h.entree.x, 0, h.entree.y).rotated(Vector3.UP, h.monde.camera.lacet)
		virage = clampf(angle_difference(h._cap, atan2(-d.x, -d.z)), -1.0, 1.0)
	m.rotation.z = lerpf(m.rotation.z, virage * 0.8, 0.5)
	if h.fardeau.tient():
		m.rotation.x = -0.35 * file
		bs[0].rotation = Vector3(2.95, 0, 0)
		bs[1].rotation = Vector3(2.95, 0, 0)
	else:  # Un poing en avant, l'autre sur la hanche ; à l'arrêt, les deux.
		bs[0].rotation = Vector3(lerpf(-0.35, 0.1, file), 0, lerpf(-0.75, -0.3, file))
		bs[1].rotation = Vector3(lerpf(-0.35, 3.0, file), 0, lerpf(0.75, 0.0, file))
		h._prise.rotation.x = lerpf(h._prise.rotation.x, 0.1, file)
	js[0].rotation.x = -0.1 + 0.1 * sin(t * 5.0)
	js[1].rotation.x = 0.35 * (1.0 - file) - 0.1 + 0.1 * sin(t * 5.0 + 2.0)
	h._cape.rotation.x = (0.12 + 0.1 * file) * sin(t * (6.0 + 22.0 * file)) + 0.15
