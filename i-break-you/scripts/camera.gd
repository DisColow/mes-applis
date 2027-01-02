class_name CameraSuivi
extends Camera3D
## Caméra derrière le héros. Elle recule quand il devient plus fort, et tremble quand ça tombe.

var monde: Monde
var lacet := 0.0
var tangage := -0.36
var menu := true
var _tremble := 0.0
var _recul := 7.0
var _cible := Vector3.ZERO
var _sans_toucher := 0.0
var _chute: Morceau  ## Bâtiment qui bascule sur le héros : elle recule et passe sur le côté pour tout montrer.
var _spectacle := 0.0
var _large := 0.0  ## Recul en plus : en vol, ou avec un immeuble sur les bras.
var _dessus := 0.0
var _ecart := Vector3.ZERO  ## En vol : son retard sur le héros.
var _accroche := false
var _tourne := 0.0
var _retour := 0.0  ## Où elle regardera une fois le héros remonté.
var _roulis := 0.0
var _vu_de := 0.0
var _film := {}  ## Plan large le temps d'une grande chute : d'où, vers où, temps restant.
var _film_k := 0.0
var sous_l_eau := 0.0  ## De 0 à 1 : l'interface pose alors un voile bleu (voir interface.gd).
var _fond := false
var _brume_avant := []
var pietonne := false  ## Au pied des tours : plus près, plus large, et le regard peut monter.


func _ready() -> void:
	fov = 62.0
	far = 420.0
	near = 0.15


## Dans le carton, on peut lever les yeux vers les rabats et l'ampoule.
func tourne(d: Vector2) -> void:
	lacet -= d.x * 0.0055
	tangage = clampf(tangage - d.y * 0.004, -1.3 if monde.heros.envol.vole else -1.1, 0.5 if monde.heros.envol.vole else (0.85 if pietonne else (0.5 if monde.carton else 0.12)))
	_sans_toucher = 0.0


func secoue(force: float) -> void:
	_tremble = minf(1.1, maxf(_tremble, force))


## Plan large : la caméra quitte le héros, regarde, puis revient en douceur.
func filme(de: Vector3, vers: Vector3, duree: float) -> void:
	_film = {"de": de, "vers": vers, "reste": duree}


func filme_encore() -> bool:
	return not _film.is_empty() and _film.reste > 0.0


func _plan_large(dt: float) -> void:
	if _film.is_empty():
		return
	_film.reste -= dt
	_film_k = move_toward(_film_k, 1.0 if _film.reste > 0.0 else 0.0, dt * 1.7)
	if _film_k <= 0.0:
		_film = {}
		return
	var but := Transform3D(Basis.looking_at(_film.vers - _film.de), _film.de)
	global_transform = global_transform.interpolate_with(but, smoothstep(0.0, 1.0, _film_k))


func regarde_tomber(m: Morceau) -> void:
	_chute = m


func _suit_chute(dt: float) -> float:
	var haut := 0.0
	if is_instance_valid(_chute) and _chute.age < 3.5:
		var h := monde.heros
		var vers := _chute.axe.cross(Vector3.UP)  # Direction de la chute.
		var d := h.position - _chute._charniere
		var devant := d.dot(vers)
		if devant > -3.0 and devant < _chute._haut + 6.0 and absf(d.dot(_chute.axe)) < 9.0:
			haut = _chute._haut
			if _sans_toucher > 0.4 and not monde.visee.active:
				var profil := atan2(-_chute.axe.x, -_chute.axe.z)
				if absf(angle_difference(lacet, profil)) > PI / 2:
					profil += PI
				lacet = lerp_angle(lacet, profil, minf(1.0, dt * 2.4))
				tangage = lerpf(tangage, -0.24, minf(1.0, dt * 2.0))
	_spectacle = lerpf(_spectacle, clampf(haut * 0.75, 0.0, 15.0), minf(1.0, dt * (3.0 if haut > 0.0 else 1.5)))
	return _spectacle


## Plus il est haut, plus la brume recule : on voit toute l'île.
func _voit_loin(y: float) -> void:
	y = maxf(0.0, y - 20.0)
	if absf(y - _vu_de) < 0.01:
		return
	if _fond:
		return
	_vu_de = y
	far = 420.0 + 5.0 * y
	monde.ambiance.fog_depth_begin = 70.0 + 2.5 * y
	monde.ambiance.fog_depth_end = 340.0 + 6.0 * y


func _process(dt: float) -> void:
	var h := monde.heros
	if menu:
		var t := Time.get_ticks_msec() * 0.00012
		var o := h.position + Vector3(sin(t) * 1.2 - 0.6, 1.9, 5.6)
		position = position.lerp(o, minf(1.0, dt * 3.0)) if position != Vector3.ZERO else o
		look_at(h.position + Vector3(-1.9, 1.35, 0))
		return
	_sans_toucher += dt
	# Revient doucement derrière lui quand il avance et que le doigt ne règle pas la vue.
	if _sans_toucher > 1.2 and not h.envol.vole and not h.planche.active and not monde.visee.active and h.entree.length() > 0.3 and h.entree.y < 0.35:
		lacet -= h.entree.x * dt * 1.1
	if h.grimpe.etat in [Grimpe.E.REBORD, Grimpe.E.PRISE] and _sans_toucher > 0.8:  # Face au mur : le manche vers le haut fait monter.
		lacet = lerp_angle(lacet, atan2(h.grimpe.n.x, h.grimpe.n.z), minf(1.0, dt * 3.0))
		tangage = lerpf(tangage, -0.12, minf(1.0, dt * 1.5))
	var envol := 0.0
	if h.envol.meteore >= 0.0:  # Le sol arrive : elle regarde droit dessous.
		tangage = lerpf(tangage, -1.05, minf(1.0, dt * 5.0))
		envol = 9.0
	elif h.envol.vole:
		envol = 3.0 + 4.0 * h.envol.elan + 3.0 * h.envol.turbo
		var calme := smoothstep(0.4, 1.4, _sans_toucher)  # Elle accompagne le vol, sauf si le doigt règle la vue.
		_tourne = lerpf(_tourne, h.entree.x * 1.5 * h.envol.elan * calme, 1.0 - exp(-4.0 * dt))
		lacet -= _tourne * dt
		var pente := clampf(h.velocity.y / 46.0, -1.0, 1.0)
		if absf(pente) > 0.15:
			tangage = lerpf(tangage, -0.28 + (0.3 if pente > 0.0 else 0.5) * pente, (1.0 - exp(-1.3 * dt)) * calme)
	else:
		envol = 1.6 * h.sprint - (1.0 if h.nage.plonge else 0.0)
	if h.fardeau.tient():
		envol += h.fardeau.hauteur() * 1.0 + 4.0
	_dessus = lerpf(_dessus, h.fardeau.hauteur() * 0.45, minf(1.0, dt * 2.5))  # Le bâtiment qu'il porte doit tenir dans l'image.
	_large = lerpf(_large, envol, minf(1.0, dt * 2.5))
	_voit_loin(h.vue().y)
	var allure := 0.0
	if h.planche.active:  # Elle suit l'élan, pas le nez : on voit où on dérape vraiment.
		var v := Vector2(h.velocity.x, h.velocity.z)
		allure = clampf(v.length() / 25.0, 0.0, 1.5)
		if not monde.visee.active and _sans_toucher > 0.9:
			var a := Vector2(-sin(h._cap), -cos(h._cap))
			var vers := v.normalized().lerp(a, lerpf(1.0, 0.4, minf(allure * 2.0, 1.0)))
			lacet = lerp_angle(lacet, atan2(-vers.x, -vers.y), minf(1.0, dt * 2.1 * minf(allure + 0.5, 1.0)))
			tangage = lerpf(tangage, -0.27, minf(1.0, dt * 1.2))
	if monde.visee.active and _sans_toucher > 0.8:  # Garde la pièce verrouillée devant, sans tournoyer quand il est collé dessus.
		var d := monde.visee.point() - h.position
		var l := Vector2(d.x, d.z).length()
		if l > 0.6:
			var epaule := 0.3 * clampf((12.0 - l) / 8.0, 0.0, 1.0)  # Un peu de biais de près : sinon il cache la pièce.
			lacet = lerp_angle(lacet, atan2(-d.x, -d.z) + epaule, minf(1.0, dt * 6.0 * clampf(l / 5.0, 0.3, 1.0)))
		tangage = lerpf(tangage, -0.3, minf(1.0, dt * 3.0))
	if h.panne.r >= 0.0 and _sans_toucher > 0.2:
		lacet = lerp_angle(_retour + 1.0, _retour, smoothstep(1.0, Panne.REMONTE, h.panne.r))
		tangage = lerpf(-0.2, -0.36 if not pietonne else 0.1, smoothstep(1.0, Panne.REMONTE, h.panne.r))
	var e := Puissance.echelle(monde.niveau)
	var but := h.vue() + Vector3.UP * (1.9 * e + _dessus)
	if h.envol.vole or h.envol.meteore >= 0.0:
		# Accrochée à lui, avec un petit retard qui varie doucement : poursuivre un point aussi rapide ferait trembler l'image.
		if not _accroche:
			_ecart = _cible - but
		_ecart = _ecart.lerp((-h.velocity * 0.05).limit_length(2.5), 1.0 - exp(-4.0 * dt))
		_cible = but + _ecart
	else:
		_cible = _cible.lerp(but, 1.0 - exp(-(12.0 + 10.0 * allure) * dt))
	_accroche = h.envol.vole or h.envol.meteore >= 0.0
	var arriere := Basis.from_euler(Vector3(tangage, lacet, 0)) * Vector3(0, 0, 1)
	var voulu := 6.4 + 0.62 * Puissance.cran(monde.niveau) + 1.6 * allure + _suit_chute(dt) + (2.5 if h.grimpe.accroche() else 0.0) + _large
	if pietonne and not h.envol.vole and not h.planche.active:
		voulu *= 0.94
		if _sans_toucher > 1.6 and h.entree.length() > 0.3:
			tangage = lerpf(tangage, 0.04, minf(1.0, dt * 0.7))
	if h.panne.active():  # De près : on veut voir les pièces.
		voulu = 4.6 * e
	var q := PhysicsRayQueryParameters3D.create(_cible, _cible + arriere * (voulu + 0.4), 1 | 2)
	var r := get_world_3d().direct_space_state.intersect_ray(q)
	if not r.is_empty():
		voulu = maxf(1.8, _cible.distance_to(r.position) - 0.4)
	_recul = lerpf(_recul, voulu, minf(1.0, dt * (14.0 if voulu < _recul else 3.0)))
	position = _cible + arriere * _recul
	if monde.carton:  # Le dos contre la paroi, elle monte au lieu de la traverser.
		var q2 := Vector2(position.x, position.z).clamp(monde.boite.position + Vector2(0.4, 0.4), monde.boite.end - Vector2(0.4, 0.4))
		position = Vector3(q2.x, position.y + Vector2(position.x, position.z).distance_to(q2) * 0.7, q2.y)
	_au_ras(dt)
	_roulis = lerpf(_roulis, h.envol._vire * 0.1 if h.envol.vole else 0.0, 1.0 - exp(-5.0 * dt))
	basis = Basis.from_euler(Vector3(tangage, lacet, _roulis))
	_plan_large(dt)
	_tremble = maxf(0.0, _tremble - dt * 1.9)
	var a := _tremble * _tremble
	h_offset = randf_range(-1, 1) * a * 0.55
	v_offset = randf_range(-1, 1) * a * 0.55
	fov = lerpf(fov, (74.0 if pietonne else 62.0) + 10.0 * h.charge + 11.0 * allure + (9.0 if h.planche.pousse else 0.0) + 14.0 * h.envol.elan + 12.0 * h.envol.turbo + 9.0 * h.sprint + (16.0 if h.envol.meteore > 0.35 else 0.0), minf(1.0, dt * 6.0))


## Jamais à moitié dans l'eau : tant qu'il nage en surface elle reste au-dessus, et s'il plonge elle plonge avec lui.
func _au_ras(dt: float) -> void:
	var h := monde.heros
	var y := monde.eau.surface(position.x, position.z)
	if y != Eau.SEC and absf(position.y - y) < 6.0:
		if h.nage.plonge and h.position.y < y - h.nage.flot() - 0.8:
			position.y = minf(position.y, y - 0.35)
		elif not h.nage.plonge:
			position.y = maxf(position.y, y + 0.4)
	var fond := y != Eau.SEC and position.y < y
	sous_l_eau = move_toward(sous_l_eau, 1.0 if fond else 0.0, dt * 6.0)
	if fond != _fond:
		_fond = fond
		_brume(fond)


## Sous l'eau, on ne voit pas loin, et tout est bleu.
func _brume(fond: bool) -> void:
	var a := monde.ambiance
	if fond:
		_brume_avant = [a.fog_depth_begin, a.fog_depth_end, a.fog_light_color, a.fog_density, a.fog_sky_affect]
		a.fog_depth_begin = 1.0
		a.fog_depth_end = 34.0
		a.fog_light_color = Color(0.13, 0.5, 0.78)
		a.fog_density = 0.93
		a.fog_sky_affect = 1.0
	else:
		a.fog_depth_begin = _brume_avant[0]
		a.fog_depth_end = _brume_avant[1]
		a.fog_light_color = _brume_avant[2]
		a.fog_density = _brume_avant[3]
		a.fog_sky_affect = _brume_avant[4]


## On le remonte : elle le montre de trois quarts dos, tout près, puis reprend sa place en tournant.
func au_remontage(cap: float) -> void:
	lacet = cap + 1.0
	_retour = cap
	_cible = monde.heros.position + Vector3.UP * 1.9
	_recul = 4.2
	tangage = -0.2


func debut() -> void:
	menu = false
	_cible = monde.heros.position + Vector3.UP * 1.9
	lacet = 0.0
	_recul = 4.0
