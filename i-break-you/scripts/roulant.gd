class_name Roulant
extends Node3D
## Une très grosse chose ronde qui roule droit devant et bouscule tout : la boule du bowling, la grande roue.
## Elle suit le relief sans moteur physique, donc elle ne se bloque jamais dans ses propres dégâts.

const GRAVITE := 22.0
const DUREE := 14.0

var monde: Node
var rayon := 2.0
var mince := false  ## Une roue : à la fin, elle se couche.
var coul := Color.WHITE
var libre := false
var corps: Node3D  ## Ce qui tourne.
var dir := Vector3.FORWARD
var v := 0.0
var rampe := []  ## [où elle est posée, vers où ça descend, longueur], en mètres.
var par_heros := true
var _cible := 0.0
var _vy := 0.0
var _t := 0.0
var _moi := false


func _ready() -> void:
	set_physics_process(false)


func pars(vers: Vector3, depart: float, cible: float, heros := true) -> void:
	if libre:
		return
	libre = true
	par_heros = heros
	dir = Vector3(vers.x, 0, vers.z).normalized()
	v = depart
	_cible = cible
	reparent(monde)
	corps.basis = global_basis * corps.basis  # Dès maintenant, c'est le corps seul qui porte la rotation.
	global_basis = Basis()
	set_physics_process(true)


## Un coup au passage la relance de ce côté.
func frappe(centre: Vector3, r: float, elan: Vector3) -> int:
	if _moi or _t < 0.4 or not is_physics_processing() or global_position.distance_to(centre) > r + rayon:
		return 0
	var plat := Vector3(elan.x, 0, elan.z)
	if plat.length() < 1.0:
		return 0
	var neuf := dir * v + plat.normalized() * 11.0
	if neuf.length() < 1.0:
		neuf = plat
	var avant := dir
	dir = neuf.normalized()
	corps.basis = Basis(Vector3.UP, avant.signed_angle_to(dir, Vector3.UP)) * corps.basis
	v = clampf(neuf.length(), 8.0, 18.0)
	_t = maxf(0.5, _t - 3.0)
	return 1


func _sol(p: Vector3) -> float:
	var y: float = monde.sol_sous(p) + rayon
	if not rampe.is_empty():
		var l: float = (p - rampe[0]).dot(rampe[1])
		if l < rampe[2]:
			y = maxf(y, lerpf(rampe[0].y, y, clampf(l / rampe[2], 0.0, 1.0)))
	return y


func _physics_process(dt: float) -> void:
	_t += dt
	var p := global_position
	if _t < 2.0:
		v = move_toward(v, _cible, 9.0 * dt)
	v += (clampf((_sol(p - dir * 1.5) - _sol(p + dir * 1.5)) / 3.0, -0.8, 0.8) * 10.0 - 0.7) * dt
	v = minf(v, 20.0)
	var q := p + dir * v * dt
	var la: Vector3 = monde.borne(p, q)
	if Vector2(la.x - q.x, la.z - q.z).length() > 0.05 or (v < 1.6 and _t > 1.0) or _t > DUREE:
		_finit()
		return
	_vy -= GRAVITE * dt
	q.y += _vy * dt
	var sol := _sol(q)
	if q.y < sol:
		if _vy < -5.0:
			monde.destruction.poussiere(q + Vector3.DOWN * rayon, rayon * 0.7, Color(0.88, 0.8, 0.72))
			monde.secousse(q, 0.5)
			Jeu.son("sol", 0.0, 0.8)
			_vy *= -0.3
		else:
			_vy = maxf(_vy, 0.0)
		q.y = sol
	global_position = q
	corps.basis = (Basis(Vector3.UP.cross(dir), v * dt / rayon) * corps.basis).orthonormalized()
	var h: Heros = monde.heros
	var vers := h.global_position + Vector3.UP - q
	var pres := absf(vers.dot(Vector3.UP.cross(dir))) < (1.6 if mince else rayon + 0.6) and vers.length() < rayon + 1.0
	if pres and v > 6.0 and _t > 0.6 and h._bouscule <= 0.0 and not h.intouchable():
		h.blesse(15.0, false)
		h.projette(dir * 9.0 + Vector3.UP * 8.0)
	if Engine.get_physics_frames() % 4 == 0:
		_moi = true
		monde.fautif = par_heros
		var n: int = monde.frappe_zone(Vector3(q.x, q.y - rayon * (0.5 if mince else 0.0), q.z) + dir * rayon * 0.4, rayon * 0.55 if mince else rayon + 0.7, 46.0, dir * v * 0.8 + Vector3.UP * 2.0, false)
		monde.fautif = true
		_moi = false
		if n > 0:
			v *= 0.95
			monde.secousse(q, 0.45)
			Jeu.son("baffe", -2.0, 0.6)
		elif Engine.get_physics_frames() % 12 == 0:
			monde.destruction.poussiere(q + Vector3.DOWN * rayon * 0.9, 1.4, Color(0.88, 0.8, 0.72))


func _finit() -> void:
	set_physics_process(false)
	if not mince:
		_eclate()
		return
	var axe := dir  # Elle hésite, puis se couche sur le côté.
	var debout := corps.basis
	var pied := global_position + Vector3.DOWN * rayon
	var couche := func(a: float) -> void:
		var r := Basis(axe, a)
		corps.basis = r * debout
		global_position = pied + r * (Vector3.UP * rayon) + Vector3.UP * 0.8 * sin(a)
	var tw := create_tween()
	tw.tween_method(couche, 0.0, -0.12, 0.35).set_trans(Tween.TRANS_SINE)
	tw.tween_method(couche, -0.12, PI / 2, 1.1).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(_eclate)


func _eclate() -> void:
	var p := global_position
	var d: Destruction = monde.destruction
	for k in 26 if mince else 14:
		var a := randf() * TAU
		var r := rayon * (randf_range(0.7, 1.0) if mince else randf_range(0.0, 0.8))
		d.debris(p + Vector3(cos(a) * r, randf_range(0, 1.2), sin(a) * r), coul if k % 3 else Color.from_hsv(randf(), 0.6, 1.0), Vector3.UP * randf_range(2, 7))
	d.poussiere(p, minf(rayon, 4.0), Color(0.9, 0.85, 0.78))
	d.texte(p + Vector3.UP * 3.0, "FIN DU TOUR !" if mince else "CROC !", Color(1, 0.85, 0.4), 2.0)
	monde.secousse(p, 0.8)
	Jeu.son("boum" if mince else "casse", 1.0, 0.7)
	queue_free()
