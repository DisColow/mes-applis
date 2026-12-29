class_name Panne
extends RefCounted
## Plus de vie : son ressort se vide, tic par tic, il se fige, puis tombe en morceaux. À la borne de remontage, les morceaux
## se remettent en place et la clé tourne. Rien n'est figé : les pièces suivent de vraies petites chutes.
## L'écran et la sauvegarde s'occupent du reste (Interface._surveille_panne, Principal._recharge).

const TICS := [0.0, 0.14, 0.31, 0.53, 0.82]  ## De plus en plus espacés.
const FIGE := 1.0
const CASSE := 1.3
const IRIS := 2.35  ## L'écran se referme sur sa tête.
const FIN := 2.85
const REMONTE := 1.75
const VITE := 3.0  ## Un doigt sur l'écran, et tout s'accélère.
const GRAVITE := 21.0
## Os du corps -> le morceau auquel ils appartiennent. Les autres suivent le torse.
const DU_CORPS := {"tete": "tete", "machoire": "tete", "sourcil": "tete", "pupilles": "tete", "cle": "cle", "bassin": "bassin", "ventre": "ventre"}
const D_UN_COTE := {"bras": "bras", "muscle_bras": "bras", "verin_bras": "bras", "tige_bras": "avbras", "avbras": "avbras", "muscle_avbras": "avbras", "main": "avbras",
	"hanche": "cuisse", "cuisse": "cuisse", "muscle_cuisse": "cuisse", "verin_jambe": "cuisse", "tige_jambe": "tibia", "tibia": "tibia", "muscle_tibia": "tibia",
	"pied": "tibia", "orteils": "tibia", "verin_flanc": "ventre", "tige_flanc": "torse"}
## Quand part chaque morceau, après la casse : la tête d'abord, les jambes en dernier.
const DEPARTS := {"cle": 0.0, "tete": 0.06, "avbras0": 0.12, "bras0": 0.16, "avbras1": 0.2, "bras1": 0.24, "torse": 0.3, "perchoir": 0.3, "ventre": 0.38, "bassin": 0.42, "cuisse0": 0.46, "tibia0": 0.6, "cuisse1": 0.52, "tibia1": 0.66}
const ORDRE := ["tibia0", "tibia1", "cuisse0", "cuisse1", "bassin", "ventre", "torse", "perchoir", "bras0", "bras1", "avbras0", "avbras1", "tete", "cle"]  ## Et pour se rassembler, l'inverse.
const EPAIS := {"tete": 0.3, "torse": 0.34, "bassin": 0.2, "ventre": 0.18, "cle": 0.12, "perchoir": 0.0}

var h: Heros
var t := -1.0  ## Depuis la panne, -1 sinon.
var r := -1.0  ## Depuis le début du remontage, -1 sinon.
var _tic := 0
var _morceaux := {}  ## Nom -> {os, p, v, base, tour}
var _appui := false
var _dents := 0.0
var _hasard := RandomNumberGenerator.new()


func active() -> bool:
	return t >= 0.0 or r >= 0.0


func commence() -> void:
	t = 0.0
	r = -1.0
	_tic = 0
	_appui = true  # Le doigt qui tapait encore ne compte pas.
	_morceaux.clear()
	_hasard.seed = Time.get_ticks_usec()


## À la borne : il est en morceaux, et se remonte.
func remonte() -> void:
	t = -1.0
	r = 0.0
	_dents = 0.0
	_appui = true
	_morceaux.clear()
	h.sieste = REMONTE


func arrete() -> void:
	t = -1.0
	r = -1.0
	_morceaux.clear()
	h.sieste = 0.0


## Le temps de la mise en scène. Un appui la presse.
func avance(dt: float) -> void:
	var tape := h.bouton_frappe or h.veut_sauter
	var vite := VITE if tape and not _appui else 1.0
	if not tape:
		_appui = false
	h.veut_sauter = false
	if t >= 0.0:
		var avant := t
		t += dt * vite
		h.sieste = maxf(0.01, FIN - t)
		while _tic < TICS.size() and t >= float(TICS[_tic]):
			Jeu.son("tic", 1.0 - _tic, 1.15 - 0.1 * _tic)
			_tic += 1
		if avant < CASSE and t >= CASSE:
			_casse()
	elif r >= 0.0:
		var avant := r
		r += dt * vite
		h.sieste = maxf(0.01, REMONTE - r)
		if avant < 0.95 and r >= 0.95:
			_dents = 0.0
		if r > 0.95 and r < 1.5:
			_dents -= dt * vite
			if _dents <= 0.0:
				_dents = 0.085
				Jeu.son("tic", 0.0, 1.1 + 0.5 * (r - 0.95))
		if avant < 1.5 and r >= 1.5:
			Jeu.son("ting", 3.0, 0.8)
			Jeu.vibre(40)
			h.monde.destruction.texte(h.position + Vector3.UP * 3.0 * Puissance.echelle(h.monde.niveau), "DING !", Color(1, 0.85, 0.3), 0.8)
			h._tassement = -0.3


## Il est temps que l'écran se ferme.
func iris() -> bool:
	return t >= IRIS


func finie() -> bool:
	return t >= FIN


func remontee() -> bool:
	return r >= REMONTE


func _casse() -> void:
	Jeu.son("boing", 2.0)
	Jeu.son("casse", -6.0, 1.5)
	Jeu.vibre(120)
	var ici := h.position + Vector3.UP * 2.6 * Puissance.echelle(h.monde.niveau)
	h.monde.destruction.texte(ici, ["BOÏNG !", "CLONC.", "PLUS DE RESSORT !"].pick_random(), Color(1, 0.8, 0.3), 0.75)


# --- La pose ---------------------------------------------------------------------

## Ce qu'il fait encore de lui-même : un pas de plus en plus court, puis plus rien.
func pose(a: Automate) -> void:
	a._repos = 0.0
	if r >= 0.0:
		var fier := smoothstep(1.45, 1.6, r)
		a.torse_r.x = lerpf(-0.12, 0.1, fier)
		a.tete_r = Vector3(lerpf(-0.35, 0.12, fier), 0, 0)
		for k in 2:
			a._bras_angles(k, Vector3(0.05, 0, (0.25 + 0.5 * fier) * a._cote(k)), 0.3 + 1.1 * fier)
			a._jambe_angles(k, 0.05, 0.1, 0.12)
		a.cle = 5.0 if r > 0.95 and r < 1.5 else 0.0
		a.sourcil = fier
		a.bouche = 0.6 * fier
		a.vif = 22.0
		return
	var n := _tic  # À chaque tic, il s'affaisse d'un cran.
	var bas := float(n) / TICS.size()
	var cote := 1.0 if n % 2 else -1.0
	a.torse_r = Vector3(-0.12 - 0.4 * bas, 0.22 * cote * (1.0 - bas), 0.05 * cote)
	a.tete_r = Vector3(-0.1 - 0.35 * bas, 0, 0.16 * cote)
	a.bassin.y -= 0.12 * bas
	for k in 2:
		var s := a._cote(k)
		var devant := cote * s * 0.55 * (1.0 - 0.6 * bas)
		a._bras_angles(k, Vector3(devant + 0.25, 0, 0.22 * s), 0.5 + 0.5 * bas)
		a._jambe_angles(k, -devant * 0.5 + 0.1, 0.25 + 0.3 * bas, 0.1)
		a.plie[k] = 0.0
	a.cle = -2.4 * (1.0 - bas) if t < FIGE else 0.0
	a.bouche = 0.55 * bas
	a.sourcil = 0.7
	a.regard = Vector2(0.0, 0.0) if t < FIGE else Vector2(0.9 * sin(t * 40.0) * (1.0 if t > FIGE + 0.12 else 0.0), -0.4)
	a.vif = 34.0  # Des gestes secs, d'automate en fin de course.


# --- Les morceaux ----------------------------------------------------------------

## Après que l'automate a rangé ses os : chaque morceau détaché reprend sa place à lui.
func disperse(a: Automate, dt: float) -> void:
	if t >= CASSE:
		_tombe(a, dt)
	elif r >= 0.0 and r < 1.0:
		_rassemble(a)


func _groupes(a: Automate) -> Dictionary:
	var g := {}
	var met := func(nom: String, n: Node3D) -> void:
		if not g.has(nom):
			g[nom] = []
		g[nom].append(n)
	for nom: String in DU_CORPS:  # L'os principal vient en premier : c'est lui qui mène.
		met.call(DU_CORPS[nom], a._os[nom])
	met.call("torse", a._os.torse)
	for nom: String in a._os:
		if not DU_CORPS.has(nom) and nom != "torse":
			met.call("torse", a._os[nom])
	for k in 2:
		for nom: String in D_UN_COTE:
			if a._cotes[k].has(nom):
				var m: String = D_UN_COTE[nom]
				met.call(m if m in ["torse", "ventre"] else "%s%d" % [m, k], a._cotes[k][nom])
	met.call("perchoir", a.perchoir)
	return g


func _tombe(a: Automate, dt: float) -> void:
	var ech := maxf(h._modele.scale.y, 0.1)
	if _morceaux.is_empty():
		var g := _groupes(a)
		for nom: String in g:
			_morceaux[nom] = {"os": g[nom], "libre": false}
	for nom: String in _morceaux:
		var m: Dictionary = _morceaux[nom]
		if not m.libre:
			if t - CASSE < float(DEPARTS.get(nom, 0.3)):
				continue
			_detache(nom, m, a, ech)
		_chute(nom, m, dt, ech)
		for i in m.os.size():
			m.os[i].global_transform = m.place * (m.ecarts[i] as Transform3D)


func _detache(nom: String, m: Dictionary, a: Automate, ech: float) -> void:
	m.libre = true
	m.place = (m.os[0] as Node3D).global_transform.orthonormalized()
	m.ecarts = m.os.map(func(n: Node3D) -> Transform3D: return m.place.affine_inverse() * n.global_transform)
	var dehors: Vector3 = m.place.origin - h.global_position
	dehors.y = 0.0
	var cote := Vector3(_hasard.randf_range(-1, 1), 0, _hasard.randf_range(-1, 1))
	m.v = (dehors.normalized() * 1.6 + cote * 1.1 + Vector3.UP * _hasard.randf_range(0.6, 2.2)) * sqrt(ech)
	m.tour = Vector3(_hasard.randf_range(-5, 5), _hasard.randf_range(-3, 3), _hasard.randf_range(-5, 5))
	match nom:
		"cle":  # Le ressort l'envoie en l'air.
			m.v = (h._modele.global_basis.orthonormalized() * Vector3(0.25, 1.75, 0.35)) * 7.0 * sqrt(ech)
			m.tour = Vector3(3, 0, 16)
		"tete":
			m.v = (-h._modele.global_basis.z.normalized() * 1.7 + Vector3.UP * 2.6) * sqrt(ech)
			m.tour = h._modele.global_basis.x.normalized() * -5.0
		"perchoir":  # Un chaton retombe toujours sur ses pattes.
			m.v = Vector3.UP * 1.5
			m.tour = Vector3.ZERO
	if nom != "perchoir":
		Jeu.son("ting" if nom == "cle" else "clic", -7.0, _hasard.randf_range(0.6, 0.9))


func _chute(nom: String, m: Dictionary, dt: float, ech: float) -> void:
	dt = minf(dt, 0.05)
	m.v.y -= GRAVITE * dt
	var p: Vector3 = m.place.origin + m.v * dt
	var epais: float = EPAIS.get(nom, 0.13) * ech
	var sol := h.monde.sol_sous(p + Vector3.UP * 0.5) + epais
	if p.y < sol and m.v.y < 0.0:
		p.y = sol
		if m.v.y < -2.5 and nom != "perchoir":
			Jeu.son("clic", -8.0 + minf(4.0, -m.v.y * 0.4), _hasard.randf_range(0.45, 0.8))
		m.v = Vector3(m.v.x * 0.62, -m.v.y * (0.42 if nom != "perchoir" else 0.0), m.v.z * 0.62)
		m.tour *= 0.6
		if m.v.y < 1.0:
			m.v.y = 0.0
			m.tour *= 0.4
	var b: Basis = m.place.basis
	var w: float = m.tour.length()
	if w > 0.05:
		b = Basis(m.tour / w, w * dt) * b
	if nom == "perchoir":
		b = Basis(Vector3.UP, h._modele.global_rotation.y)
	m.place = Transform3D(b.orthonormalized(), p)


## Chaque morceau saute à sa place, des pieds à la clé.
func _rassemble(a: Automate) -> void:
	var ech := maxf(h._modele.scale.y, 0.1)
	if _morceaux.is_empty():
		_hasard.seed = 5
		var g := _groupes(a)
		for nom: String in g:
			var o := ORDRE.find(nom) * 2.39996
			var p := h.global_position + Vector3(cos(o), 0, sin(o)) * _hasard.randf_range(0.7, 1.7) * ech
			p.y = h.monde.sol_sous(p + Vector3.UP) + float(EPAIS.get(nom, 0.13)) * ech
			var b := Basis.from_euler(Vector3(_hasard.randf_range(-1.6, 1.6), _hasard.randf() * TAU, _hasard.randf_range(1.0, 2.2)))
			if nom in ["perchoir", "tete"]:
				b = Basis(Vector3.UP, h._modele.global_rotation.y)
			_morceaux[nom] = {"os": g[nom], "place": Transform3D(b, p), "mis": false}
	for nom: String in _morceaux:
		var m: Dictionary = _morceaux[nom]
		var u := clampf((r - 0.18 - 0.052 * ORDRE.find(nom)) / 0.2, 0.0, 1.0)
		if u >= 1.0:
			if not m.mis:
				m.mis = true
				if nom != "perchoir":
					Jeu.son("clic", -5.0, 0.6 + 0.05 * ORDRE.find(nom))
			continue
		var but: Transform3D = (m.os[0] as Node3D).global_transform.orthonormalized()
		var ici := (m.place as Transform3D).interpolate_with(but, u * u * (3.0 - 2.0 * u))
		ici.origin.y += sin(u * PI) * 0.7 * ech
		for n: Node3D in m.os:
			n.global_transform = ici * but.affine_inverse() * n.global_transform
