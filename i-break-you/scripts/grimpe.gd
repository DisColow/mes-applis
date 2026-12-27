class_name Grimpe
extends RefCounted
## S'accrocher : rebords de tout ce qui est solide, échelles, grilles, lianes et cordes.
## Tout est automatique : il saute vers la prise en poussant le manche, et il s'y tient.
## heros.gd appelle avance() à chaque pas ; vrai veut dire « je m'occupe du mouvement ».

enum E { RIEN, REBORD, PRISE, CORDE, MONTE }
const MURS := 1 | 2 | Structure.COUCHE
const BRAS := 2.1  ## Du bout des doigts aux pieds, bras levés, à la taille normale.
const CRIS := ["AAAH-IAAAAH-IAAAH !", "OUUUH-OUUUH !", "YAAAAA !"]
const AIDES := {
	E.REBORD: "Pousse vers le mur pour monter.",
	E.PRISE: "SAUT de côté : il bondit.",
	E.CORDE: "Balance-toi, puis SAUT !",
}

var h: Heros
var etat := E.RIEN
var n := Vector3.BACK  ## Sort du mur.
var prise: Prises.Prise
var corde: Prises.Corde
var _r := 5.0  ## Distance entre la main et l'ancre de la corde.
var _bord := 0.0  ## Hauteur du rebord tenu.
var _repos := 0.0
var _evite: Object  ## Prise qu'il vient de lâcher.
var _bond := 0.0  ## Il vient de sauter d'une prise : la suivante s'attrape sans pousser vers le mur.
var _coup_de_rein := 0.0
var _voulu := 0.0
var _t := 0.0
var _pas := 0.0
var _de := Vector3.ZERO
var _vers := Vector3.ZERO
var _vues := {}
var _dos := MeshInstance3D.new()


func accroche() -> bool:
	return etat != E.RIEN


func bras() -> float:
	return BRAS * Puissance.echelle(h.monde.niveau)


func _ecart() -> float:
	return 0.62 * Puissance.echelle(h.monde.niveau)


func _manche() -> Vector3:
	if h.entree.length() < 0.25:
		return Vector3.ZERO
	return Vector3(h.entree.x, 0, h.entree.y).rotated(Vector3.UP, h.monde.camera.lacet).limit_length(1.0)


func lache() -> void:
	if corde:
		corde.tenue = false
		_evite = corde
	elif prise:
		_evite = prise
	corde = null
	prise = null
	if etat != E.RIEN:
		_repos = 0.4
	etat = E.RIEN


func avance(dt: float, libre: bool) -> bool:
	_repos -= dt
	_bond -= dt
	if _repos <= 0.0 and h.is_on_floor():
		_evite = null
	var occupe := not libre or h.porte or h.fardeau.occupe() or h._pouvoir >= 0 or h._roule >= 0.0 or h._ecrase or h._bouscule > 0.0 or h._arrachage > 0.0
	if occupe:
		lache()
		return false
	if etat == E.RIEN and not _cherche():
		return false
	_t += dt
	var d := _manche()
	var saute := h.veut_sauter
	h.veut_sauter = false
	match etat:
		E.REBORD:
			_au_rebord(dt, d, saute)
		E.PRISE:
			_sur_prise(dt, d, saute)
		E.CORDE:
			_a_la_corde(dt, d, saute)
		E.MONTE:
			_monte()
	return true


func _tient(e: E) -> void:
	etat = e
	_t = 0.0
	_voulu = 0.0
	_coup_de_rein = 0.0
	h.acro.arrete()
	h.acro.sauts = h.acro.par_envol()
	h.charge = 0.0
	Jeu.son("clic", -2.0, 0.6)
	Jeu.vibre(18)
	if e in AIDES and not e in _vues:
		_vues[e] = true
		h.monde.message.emit(AIDES[e])


## Y a-t-il quelque chose à attraper d'ici ?
func _cherche() -> bool:
	var d := _manche()
	var vole := not h.is_on_floor()
	if vole and h.velocity.y < 9.0:
		var main := h.position + Vector3.UP * bras() * 0.85
		for c in h.monde.prises.cordes:
			if c == _evite and _repos > -0.4:
				continue
			var r := clampf((main - c.ancre).dot(c.dir), c.long * 0.35, c.long - 0.3)
			if main.distance_to(c.ancre + c.dir * r) < 1.7:
				_attrape(c, r)
				return true
	if d == Vector3.ZERO and _bond <= 0.0:
		return false
	for p in h.monde.prises.prises:
		if p == _evite and _repos > 0.0:
			continue
		var l := h.position - p.pied
		var loin := l.dot(p.n)
		var u := l.dot(p.droite)
		if loin < 0.0 or loin > (1.5 if vole else 1.15) or absf(u) > p.larg * 0.5 + 0.35 or l.y < -bras() * 0.7 or l.y > p.haut - 0.6:
			continue
		if d.normalized().dot(-p.n) < 0.5 and not (vole and _bond > 0.0):
			continue
		prise = p
		n = p.n
		_tient(E.PRISE)
		return true
	if vole and h.velocity.y < 3.0 and _repos <= 0.0 and not h.acro.plane:
		var vers := d.normalized() if d != Vector3.ZERO else h.avant()
		var b := _rebord(h.position, vers)
		if not b.is_empty() and vers.dot(-b.n) > 0.7:
			n = b.n
			_bord = b.haut
			_vers = b.pose
			_tient(E.REBORD)
			# Un rebord bas : pas la place de pendre, il l'enjambe d'un geste.
			var pend := Vector3(b.mur.x, b.haut - bras(), b.mur.z) + n * _ecart()
			if not _tape(h.position + Vector3.UP * 0.5, Vector3(pend.x, pend.y - 0.05, pend.z)).is_empty():
				if _libre(_vers):
					_commence_montee(_vers)
				else:
					etat = E.RIEN
					return false
			return true
	return false


func _tape(a: Vector3, b: Vector3) -> Dictionary:
	return h.get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(a, b, MURS))


## Cherche un mur devant, puis le dessus de ce mur à portée de main. Renvoie {n, haut, mur, pose}.
func _rebord(p: Vector3, vers: Vector3) -> Dictionary:
	for y: float in [1.1, 0.5, 1.8]:
		var m := _tape(p + Vector3.UP * y, p + Vector3.UP * y + vers * 1.5)
		if m.is_empty() or absf(m.normal.y) > 0.35:
			continue
		var nn := Vector3(m.normal.x, 0, m.normal.z).normalized()
		var dedans: Vector3 = m.position - nn * 0.3
		var s := _tape(Vector3(dedans.x, p.y + bras() + 0.35, dedans.z), Vector3(dedans.x, p.y + 0.7, dedans.z))
		if s.is_empty() or s.normal.y < 0.7:
			continue
		var q := PhysicsPointQueryParameters3D.new()  # Il faut de l'air au-dessus, pas la suite du mur.
		q.position = s.position + Vector3.UP * 0.4
		q.collision_mask = MURS
		if not h.get_world_3d().direct_space_state.intersect_point(q, 1).is_empty():
			continue
		return {"n": nn, "haut": s.position.y, "mur": m.position, "pose": Vector3(m.position.x, s.position.y, m.position.z) - nn * 0.75}
	return {}


## Assez de place pour se tenir debout là-haut ?
func _libre(p: Vector3) -> bool:
	var q := PhysicsShapeQueryParameters3D.new()
	var c := CapsuleShape3D.new()
	c.radius = 0.42
	c.height = 1.7
	q.shape = c
	q.transform.origin = p + Vector3.UP * 1.0
	q.collision_mask = MURS
	return h.get_world_3d().direct_space_state.intersect_shape(q, 1).is_empty()


func _commence_montee(vers: Vector3) -> void:
	etat = E.MONTE
	_t = 0.0
	_de = h.position
	_vers = vers
	Jeu.son("saut", -8.0, 0.8)


## Une traction, puis un pas en avant.
func _monte() -> void:
	var k := clampf(_t / 0.34, 0.0, 1.0)
	h.velocity = Vector3.ZERO
	h.position = Vector3(_de.x, lerpf(_de.y, _vers.y + 0.05, smoothstep(0.0, 0.7, k)), _de.z).lerp(Vector3(_vers.x, _vers.y + 0.05, _vers.z), smoothstep(0.55, 1.0, k))
	if k >= 1.0:
		prise = null
		etat = E.RIEN
		_repos = 0.1
		h._tassement = 0.2


## Quitte le mur d'un bond : de côté, en arrière, ou les deux.
func _saute_du_mur(d: Vector3) -> void:
	var droite := Vector3.UP.cross(n)
	var cote := d.dot(droite)
	lache()
	_repos = 0.3
	_bond = 0.0
	if absf(cote) > 0.4:
		h.velocity = droite * signf(cote) * 9.0 + n * 0.6 + Vector3.UP * 8.5
		_bond = 0.9
	else:
		h.velocity = n * 8.0 + Vector3.UP * 8.5
		h._bouscule = 0.2
		h.tourne_vers(n)
	h.acro.sauts = h.acro.par_envol()
	Jeu.son("saut", -3.0, 1.1)
	h.monde.destruction.poussiere(h.position + Vector3.UP, 0.7, Color(0.9, 0.9, 0.85))


func _au_rebord(dt: float, d: Vector3, saute: bool) -> void:
	h.velocity = Vector3.ZERO
	h.tourne_vers(-n)
	var b := _rebord(Vector3(h.position.x, _bord - bras(), h.position.z), -n)
	if b.is_empty():  # Le mur s'est cassé, ou la prise a bougé.
		lache()
		return
	n = b.n
	_bord = b.haut
	_vers = b.pose
	var but := Vector3(b.mur.x, _bord - bras(), b.mur.z) + n * _ecart()
	h.position = h.position.lerp(but, minf(1.0, dt * 18.0))
	var droite := Vector3.UP.cross(n)
	var cote := d.dot(droite)
	var pousse := d.dot(-n)
	if saute:
		if pousse > -0.3 and absf(cote) <= 0.4 and _libre(_vers):
			_commence_montee(_vers)
		else:
			_saute_du_mur(d)
		return
	_voulu = _voulu + dt if absf(pousse) > 0.45 else 0.0
	if _voulu > 0.16:
		if pousse < 0.0:
			lache()
			return
		if _libre(_vers):
			_commence_montee(_vers)
			return
	if absf(cote) > 0.3 and absf(cote) > absf(pousse):
		var pas := droite * cote * 3.4 * dt
		var suite := _rebord(but + pas + droite * signf(cote) * 0.25, -n)
		if not suite.is_empty() and absf(suite.haut - _bord) < 0.5:
			h.position += pas
			_pas += absf(cote) * 3.4 * dt


func _sur_prise(dt: float, d: Vector3, saute: bool) -> void:
	h.velocity = Vector3.ZERO
	h.tourne_vers(-n)
	var p := prise
	if saute:
		if d.dot(-n) > 0.6:  # Un coup de reins : il grimpe d'un trait.
			_coup_de_rein = 0.3
			Jeu.son("saut", -5.0, 1.3)
		else:
			_saute_du_mur(d)
			return
	_coup_de_rein -= dt
	var vite := 4.6 * h.carrure.allure()
	var l := h.position - p.pied
	var u := l.dot(p.droite)
	var y := l.y
	var montee := d.dot(-n) * vite
	if _coup_de_rein > 0.0:
		montee = vite * 2.4
	var marge := maxf(p.larg * 0.5 - 0.45, 0.0)
	var u2 := clampf(u + d.dot(p.droite) * vite * 0.85 * dt, minf(-marge, u), maxf(marge, u))
	var y2 := y + montee * dt
	_pas += absf(montee) * dt + absf(u2 - u)
	if montee > 0.0 and p.rebord and y2 > p.haut - bras() * 0.75:
		var haut := p.pied + p.droite * u2 + Vector3.UP * p.haut - n * 0.85
		if _libre(haut):
			_commence_montee(haut)
			return
	y2 = minf(y2, maxf(y, p.haut - bras() * 0.75))
	if montee < 0.0:
		var ici := p.pied + p.droite * u2 + n * _ecart()
		var sol := _tape(ici + Vector3.UP * (y + 0.6), ici + Vector3.UP * (y2 - 0.05))
		if not sol.is_empty() or y2 < -0.6:
			lache()
			return
	h.position = h.position.lerp(p.pied + p.droite * u2 + n * _ecart() + Vector3.UP * y2, minf(1.0, dt * 22.0))
	h.position.y = p.pied.y + y2


func _attrape(c: Prises.Corde, r: float) -> void:
	corde = c
	c.tenue = true
	_r = r
	c.vit = h.velocity * c.long / r
	c.vit -= c.dir * c.vit.dot(c.dir)
	_tient(E.CORDE)
	Jeu.son("vent", -3.0, 0.7)
	if h.velocity.length() > 5.0:
		h.monde.destruction.texte(h.position + Vector3.UP * 3.2, CRIS.pick_random(), Color(1, 0.85, 0.3), 1.3)
		Jeu.son("tarzan", -4.0)


func _a_la_corde(dt: float, d: Vector3, saute: bool) -> void:
	var c := corde
	var avant := c.dir
	c.balance(dt, _r, d * 13.0, 0.12 if d != Vector3.ZERO else 0.45)
	var v := c.vit * _r / c.long
	var main := c.ancre + c.dir * _r
	var but := main + c.dir * bras() * 0.93
	var bute := _tape(h.position + Vector3.UP * 0.9, h.position + Vector3.UP * 0.9 + v.normalized() * (0.8 + v.length() * dt)) if v.length() > 0.5 else {}
	if not bute.is_empty():  # Il rebondit contre la paroi.
		c.dir = avant
		c.vit = c.vit.bounce(bute.normal) * 0.4
		c.vit -= c.dir * c.vit.dot(c.dir)
		but = c.ancre + c.dir * (_r + bras() * 0.93)
		if v.length() > 5.0:
			Jeu.son("baffe", -6.0, 1.3)
			h.monde.destruction.texte(h.position + Vector3.UP * 3.0, "BONK !", Color(1, 0.8, 0.35), 1.0)
	h.velocity = v
	h.position = h.position.lerp(but, clampf(_t * 6.0, 0.25, 1.0))
	var plat := Vector3(v.x, 0, v.z)
	if d != Vector3.ZERO:
		h._cap = lerp_angle(h._cap, atan2(-d.x, -d.z), minf(1.0, dt * 6.0))
	if saute:
		lache()
		_repos = 0.5
		h.velocity = plat * 1.15 + d * 3.0 + Vector3.UP * (maxf(v.y, 0.0) * 0.5 + 8.5)
		h.acro.sauts = h.acro.par_envol()
		h.acro._salto = 0.0
		if plat.length() > 1.0:
			h.tourne_vers(plat)
		Jeu.son("saut", -2.0, 1.2)
		Jeu.vibre(20)


## Par-dessus la pose habituelle du héros.
func pose() -> void:
	_dos.visible = accroche() and h._arme_actuelle != Puissance.Arme.POINGS
	if not accroche():
		return
	h._prise.visible = false
	if _dos.visible and _dos.get_meta("arme", -1) != h._arme_actuelle:
		_dos.mesh = Heros.maillage_arme(h._arme_actuelle)
		_dos.set_meta("arme", h._arme_actuelle)
	var t := Time.get_ticks_msec() * 0.001
	var bs := h._bras
	var js := h._jambes
	h._corps.rotation = Vector3.ZERO
	h._modele.rotation.x = 0.0
	h._modele.rotation.z = 0.0
	h._modele.position = Vector3.ZERO
	match etat:
		E.REBORD:
			var b := sin(_pas * 5.0)
			for k in 2:
				bs[k].rotation = Vector3(2.95, 0, (0.12 + 0.1 * b) * (1.0 if k == 0 else -1.0))
				js[k].rotation.x = 0.12 * sin(t * 3.0 + k * PI) + 0.15
		E.PRISE:
			var s := sin(_pas * 3.2)
			for k in 2:
				var c := s if k == 0 else -s
				bs[k].rotation = Vector3(2.6 + 0.4 * c, 0, 0)
				bs[k].scale.y = 1.0 + 0.12 * c
				js[k].rotation.x = 0.7 - 0.55 * c
			h._corps.rotation.z = 0.08 * s
		E.CORDE:
			var a := h.avant()
			var dir := corde.dir
			h._modele.rotation.x = asin(clampf(dir.dot(a), -1.0, 1.0))
			h._modele.rotation.z = asin(clampf(dir.dot(a.cross(Vector3.UP)), -1.0, 1.0))
			var elan := clampf(corde.vit.dot(a) / 12.0, -1.0, 1.0)
			bs[0].rotation = Vector3(3.0, 0, 0.42)
			bs[1].rotation = Vector3(3.0, 0, -0.42)
			for k in 2:
				js[k].rotation.x = 0.9 * elan + 0.25 * (k * 2 - 1)
		E.MONTE:
			var k := clampf(_t / 0.34, 0.0, 1.0)
			for i in 2:
				bs[i].rotation = Vector3(lerpf(2.9, 0.4, k), 0, 0)
				js[i].rotation.x = (1.5 if i == 0 else 0.3) * sin(k * PI)
			h._corps.rotation.x = -0.4 * sin(k * PI)
