class_name Nage
extends RefCounted
## L'eau : il flotte, il nage, il plonge. SAUT le fait remonter ou bondir hors de l'eau, PLONGER l'emmène au fond.
## Il ne se noie pas : c'est un automate, il n'a pas de poumons.
## heros.gd appelle avance() à chaque pas ; vrai veut dire « je m'occupe du mouvement ».

const FLOT := 1.35  ## Il flotte, les pieds à cette profondeur : la tête dépasse.
const ALLURE := 6.2
const FOND := 7.0  ## Sous l'eau, il file un peu mieux.
const VITE := 1.75  ## En sprint.
const COULE := 6.0
const MOTS := ["PLOUF !", "SPLASH !", "PLAOUF !"]

var h: Heros
var actif := false
var plonge := false  ## La tête sous l'eau.
var descend := false  ## Bouton PLONGER.
var niveau := 0.0  ## Celui de l'eau où il nage.
var _repos := 0.0  ## Il vient de sortir d'un bond.
var _remonte := false  ## Entré d'un grand saut : il refait surface tout seul.
var _calme := 0.0
var _t := 0.0
var _pose := 0.0  ## De 0 (debout) à 1 (dans l'eau).
var _incl := 0.0
var _roule := 0.0
var _brasse := 0.0
var _rond := 0.0
var _bulles: CPUParticles3D
static var _dit := false


func arrete() -> void:
	actif = false
	plonge = false
	descend = false
	_remonte = false


func flot() -> float:
	return FLOT * Puissance.echelle(h.monde.niveau)


## En marchant dans l'eau peu profonde, il traîne les pieds.
func patauge() -> float:
	return lerpf(1.0, 0.6, clampf(_eau_aux_pieds() / flot(), 0.0, 1.0))


func _eau_aux_pieds() -> float:
	var y := h.monde.eau.surface(h.position.x, h.position.z)
	return 0.0 if y == Eau.SEC else maxf(0.0, y - h.position.y)


func avance(dt: float, libre: bool) -> bool:
	_repos -= dt
	_t += dt
	var m := h.monde
	var y := m.eau.surface(h.position.x, h.position.z)
	if y == Eau.SEC or h.planche.active or h.sieste > 0.0 or h.fardeau.occupe() or h.envol.meteore >= 0.0:
		if actif:
			arrete()
		return false
	var pieds := y - h.position.y
	var fl := flot()
	if not actif:
		_remue(dt, y, pieds)
		if _repos > 0.0 or pieds < fl or y - m.hauteur(h.position.x, h.position.z) < fl + 0.15 or (h.envol.vole and not h.envol.descend):
			return false
		_entre(y)
	niveau = y
	h.envol._tenu = 0.0
	if not plonge and not h.is_on_floor() and h.velocity.y > -1.0 and y - m.hauteur(h.position.x, h.position.z) < fl - 0.1:  # Il a pied.
		arrete()
		return false
	var d := Vector3.ZERO
	if libre and h.entree.length() > 0.12:
		d = Vector3(h.entree.x, 0, h.entree.y).limit_length(1.0).rotated(Vector3.UP, m.camera.lacet)
		h._cap = lerp_angle(h._cap, atan2(-d.x, -d.z), 1.0 - exp(-7.0 * dt))
	var monte := libre and h.saut_tenu
	var bas := libre and descend
	var allure := (FOND if plonge else ALLURE) * h.carrure.allure() * lerpf(1.0, VITE, h.sprint) * (0.6 if h.charge > 0.0 or h.porte else 1.0)
	var but := d * allure + m.eau.courant(h.position.x, h.position.z) * (0.35 if plonge else 0.7) + h.aspiration
	h.aspiration = Vector3.ZERO
	var plat := Vector3(h.velocity.x, 0, h.velocity.z).lerp(but, 1.0 - exp(-(4.0 if d != Vector3.ZERO else 2.2) * dt))
	var vy := h.velocity.y
	if plonge:
		_calme = 0.0 if d != Vector3.ZERO or monte or bas else _calme + dt
		var vers := 0.0
		if bas:
			_remonte = false
			vers = -COULE
		elif monte:
			vers = COULE * 1.25
		elif _remonte:
			vers = COULE * 0.8
		elif _calme > 2.5:  # Il ne fait rien : il remonte doucement, comme un bouchon.
			vers = 1.6
		vy = lerpf(vy, vers, 1.0 - exp(-(3.2 if absf(vers) > 1.0 else 2.4) * dt))
		if pieds < fl + 0.1 and vy >= 0.0:
			plonge = false
			_remonte = false
			m.eau.rond(h.position, y, 2.2)
			if monte and vy > 5.0:
				_bondit(1.12, true)
				vy = h.velocity.y
			else:
				Jeu.son("plouf", -14.0, 1.7)
	else:
		if libre and h.veut_sauter:
			_bondit(1.0, false)
			vy = h.velocity.y
		elif bas:
			plonge = true
			_calme = 0.0
			vy = minf(vy, -3.0)
			m.eau.rond(h.position, y, 2.0)
			Jeu.son("plouf", -10.0, 1.4)
		else:
			var tient := y - fl + 0.05 * sin(_t * 2.6)
			vy = lerpf(vy, clampf((tient - h.position.y) * 7.0, -4.0, 5.0), 1.0 - exp(-9.0 * dt))
	h.veut_sauter = false
	h.velocity = Vector3(plat.x, vy, plat.z)
	var avant := h.position
	h.move_and_slide()
	h.position = m.borne(avant, h.position)
	var fond := m.hauteur(h.position.x, h.position.z)
	if h.position.y < fond - 0.4:
		h.position.y = fond + 0.05
		h.velocity.y = maxf(h.velocity.y, 0.0)
	h._au_sol = actif  # Dans l'eau, un coup est un coup : pas de plongeon sur place.
	_remous(dt, y)
	return true


func _entre(y: float) -> void:
	var m := h.monde
	var vite := -h.velocity.y
	var plat := h._pouvoir == Pouvoirs.P.PLAT and h._plongeon
	actif = true
	plonge = vite > 7.0
	_remonte = plonge
	_calme = 0.0
	h.velocity *= 0.55
	h.velocity.y = maxf(h.velocity.y, -13.0)
	h._ecrase = false
	h._plongeon = false
	h._roule = -1.0
	h._plante = -1.0
	h.envol.arrete()
	h.grimpe.lache()
	h.acro.arrete()
	h.acro.sauts = h.acro.par_envol()
	if h._pouvoir >= 0:
		h._pouvoir = -1
	if vite > 3.0:
		m.eau.plouf(Vector3(h.position.x, y, h.position.z), clampf(vite / 14.0, 0.35, 2.4) * (1.6 if plat else 1.0), "" if vite < 7.0 else ("LE PLAT !" if plat else MOTS.pick_random()))
		Jeu.vibre(int(clampf(vite * 3.0, 15.0, 120.0)))
	else:
		m.eau.rond(h.position, y, 1.6)
	if not _dit:
		_dit = true
		m.message.emit("Il flotte ! PLONGER pour aller au fond, SAUT pour remonter ou sortir de l'eau.")


## Hors de l'eau d'un bond, comme un dauphin bien nourri.
func _bondit(fois: float, dauphin: bool) -> void:
	actif = false
	plonge = false
	descend = false
	_repos = 0.35
	h.velocity.y = maxf(h.elan_saut(), 11.0) * fois
	h._tassement = -0.3
	h._au_sol = false
	h.monde.eau.plouf(Vector3(h.position.x, niveau, h.position.z), 0.75 if dauphin else 0.45, "")
	Jeu.son("saut", -4.0)


## Il marche ou se tient dans l'eau : des ronds autour des jambes.
func _remue(dt: float, y: float, pieds: float) -> void:
	_rond -= dt
	if pieds > 0.05 and _rond <= 0.0 and h.is_on_floor() and Vector2(h.velocity.x, h.velocity.z).length() > 1.0:
		_rond = 0.22
		h.monde.eau.rond(h.position + h.avant() * 0.3, y, 1.1)
		if h.sprint > 0.5:
			h.monde.eau.plouf(Vector3(h.position.x, y, h.position.z), 0.22, "")


func _remous(dt: float, y: float) -> void:
	_rond -= dt
	var v := Vector2(h.velocity.x, h.velocity.z).length()
	if not plonge and actif and _rond <= 0.0:
		_rond = 0.25 if v > 2.0 else 0.9
		h.monde.eau.rond(h.position + h.avant() * (0.9 if v > 2.0 else 0.0), y, 1.5 + 0.12 * v)
	if _bulles == null:
		_bulles = _fait_bulles()
	_bulles.emitting = plonge


func _fait_bulles() -> CPUParticles3D:
	var p := CPUParticles3D.new()
	var b := SphereMesh.new()
	b.radius = 0.09
	b.height = 0.18
	b.radial_segments = 8
	b.rings = 4
	p.mesh = b
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.albedo_color = Color(0.85, 0.97, 1.0)
	p.material_override = mat
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.amount = 16
	p.lifetime = 1.1
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.emission_sphere_radius = 0.35
	p.position = Vector3(0, 1.5, 0)
	p.direction = Vector3.UP
	p.spread = 25.0
	p.gravity = Vector3(0, 5.0, 0)
	p.initial_velocity_min = 0.5
	p.initial_velocity_max = 1.6
	p.scale_amount_min = 0.4
	p.scale_amount_max = 1.5
	h.add_child(p)
	return p


# --- L'allure ----------------------------------------------------------------------

## Il s'allonge pour nager, pique du nez pour descendre, se redresse pour souffler.
func pose(dt: float) -> void:
	_pose = move_toward(_pose, 1.0 if actif else 0.0, dt * 5.0)
	if _bulles and not actif:
		_bulles.emitting = false
	if _pose <= 0.0:
		_incl = 0.0
		return
	var m := h._modele
	var v := Vector2(h.velocity.x, h.velocity.z).length()
	var file := clampf(v / 5.0, 0.0, 1.0)
	_brasse += dt * (2.0 + 1.1 * v + (2.5 if plonge and absf(h.velocity.y) > 2.0 else 0.0))
	var vers := 0.0
	if actif and plonge:
		vers = clampf(atan2(v, h.velocity.y), 0.0, 2.7) if Vector2(v, h.velocity.y).length() > 1.2 else 0.3
	elif actif:
		vers = 1.32 * smoothstep(0.15, 0.8, file)
	_incl = lerpf(_incl, vers, 1.0 - exp(-(6.0 if actif else 12.0) * dt))
	_roule = lerpf(_roule, clampf(angle_difference(h._cap, m.rotation.y) * 0.9, -0.5, 0.5), 1.0 - exp(-6.0 * dt))
	var milieu := 0.95 * m.scale.y
	m.rotation.x = -_incl
	m.rotation.z = -_roule * _pose
	m.position = Vector3.UP * milieu - Basis.from_euler(m.rotation) * Vector3.UP * milieu
	if not plonge:  # Couché, il remonte un peu : le dos affleure.
		m.position.y += 0.28 * m.scale.y * smoothstep(0.0, 1.3, _incl) * _pose
