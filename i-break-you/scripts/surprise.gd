class_name Surprise
extends Node3D
## Ce qui se passe quand on casse une attraction (voir Amusements) : la cuve déborde, les dominos s'enchaînent, la boule
## dévale, la roue s'en va, les boules de gomme rebondissent, les fusées partent. Accrochée au bâtiment principal, façade vers +z.
##
## Rien à sauvegarder ici : si la surprise a eu lieu, ça se voit aux blocs qui manquent.

var monde: Node
var b: Batiment
var quoi := ""
var faite := false
var roulant: Roulant  ## La boule du bowling ou la grande roue.
var _chutes: Array[Dictionary] = []  ## Les dominos en train de tomber.
var _suite := 0  ## Combien de dominos d'affilée.
var _suivi: Morceau  ## Ce qui tombe, et qu'on attend au sol pour lâcher la surprise.
var _attend := false
var _ici := Vector3.ZERO
var _score := -1.0


static func ajoute(quoi_: String, b_: Batiment, quart: int) -> void:
	var s := Surprise.new()
	s.quoi = quoi_
	s.b = b_
	s.monde = b_.monde
	s.rotation.y = posmod(quart, 4) * PI / 2
	b_.surprise = s
	b_.add_child(s)
	if quoi_ == "bowling":
		s.roulant = Amusements.boule()
	elif quoi_ == "roue":
		s.roulant = Amusements.roue_seule()
	if s.roulant:
		s.roulant.monde = b_.monde
		s.add_child(s.roulant)


func _ready() -> void:
	set_physics_process(false)


## La part des blocs encore là, à partir de cet étage.
func _reste(depuis: int) -> float:
	var n := 0
	var tous := 0
	for i in b.cases.size():
		if b.cases[i].y >= depuis:
			tous += 1
			n += b.vivants[i]
	return float(n) / maxi(tous, 1)


func _parti() -> bool:
	match quoi:
		"chateau_eau": return _reste(6) < 0.8
		"bowling": return _reste(2) < 1.0  # La cale.
		"roue": return _reste(5) < 0.75  # L'axe.
		"distributeur": return _reste(4) < 0.75
		"artifices": return _reste(0) < 0.75
	return false


## Appelé par le bâtiment, chaque fois qu'il perd des blocs.
func regarde() -> void:
	if quoi == "dominos":
		var tous := _dominos()
		for k in tous.size():
			if tous[k].restants > 0 and tous[k].restants < tous[k].total * 0.7:
				_pousse(k, 1 if k == 0 else -1 if k == tous.size() - 1 else (1 if tous[k]._elan.dot(_vers(1)) >= 0.0 else -1))
		return
	if faite or not _parti():
		return
	faite = true
	match quoi:
		"bowling": _lance_boule(b._elan)
		"roue": _lache_roue()
		"artifices": _fusees()
		_:  # L'eau et les boules de gomme attendent que ça touche le sol.
			var l: Array[Morceau] = monde.destruction.morceaux
			_suivi = l.back() if not l.is_empty() and l.back().age < 0.1 and l.back().position.distance_to(b.global_position) < 20.0 else null
			_ici = _suivi.position if _suivi else b.global_position + Vector3.UP * b.taille.y * 0.7 * Batiment.T
			_attend = true
			set_physics_process(true)


## Une partie reprise : ce qui était parti n'est plus là.
func charge() -> void:
	if quoi != "dominos" and _parti():
		faite = true
		if roulant:
			roulant.queue_free()
			roulant = null


func _physics_process(dt: float) -> void:
	if _attend:
		if is_instance_valid(_suivi) and _suivi.age < 5.0 and _suivi._appui <= 0.0:
			_ici = _suivi.position
		else:
			_attend = false
			_ici.y = monde.sol_sous(_ici)
			if quoi == "chateau_eau":
				var v := Vague.new()
				v.monde = monde
				v.position = _ici
				monde.add_child(v)
			else:
				var x := Billes.new()
				x.monde = monde
				monde.add_child(x)
				x.repands(_ici + Vector3.UP * 3.0)
	for c in _chutes.duplicate():
		c.age += dt
		if (is_instance_valid(c.m) and c.m._penche > c.angle) or c.age > 2.5 or (not is_instance_valid(c.m) and c.age > 0.3):
			_chutes.erase(c)
			_pousse(c.k + c.sens, c.sens)
	if _score >= 0.0:
		_score += dt
		if _score > 4.5:
			_compte_quilles()
	if not _attend and _chutes.is_empty() and _score < 0.0:
		set_physics_process(false)


## Un coup, d'où qu'il vienne. Certaines attractions partent d'une pichenette.
func frappe(centre: Vector3, rayon: float, elan: Vector3) -> int:
	if quoi == "dominos":
		var tous := _dominos()
		for k in tous.size():
			if tous[k].restants > 0 and _touche(tous[k], centre, rayon):
				var vers := _vers(1)
				var pousse := Vector3(elan.x, 0, elan.z).normalized().dot(vers)
				if absf(pousse) < 0.25:
					pousse = signf((tous[k].global_position - centre).dot(vers))
				_suite = 0
				_pousse(k, 1 if pousse >= 0.0 else -1)
				return 1
	elif is_instance_valid(roulant):
		if not roulant.libre:
			if quoi == "bowling" and roulant.global_position.distance_to(centre) < rayon + roulant.rayon:
				faite = true
				_lance_boule(elan)
				return 1
		else:
			return roulant.frappe(centre, rayon, elan)
	return 0


static func _touche(d: Batiment, centre: Vector3, rayon: float) -> bool:
	var a := d.boite_englobante()
	return centre.distance_to(centre.clamp(a.position, a.end)) < rayon


# --- Les dominos ------------------------------------------------------------------

func _dominos() -> Array[Batiment]:
	var tous: Array[Batiment] = [b]
	tous.append_array(b.annexes)
	return tous


## Le sens où ils grandissent : vers le fond.
func _vers(sens: int) -> Vector3:
	return -global_basis.z * sens


func _pousse(k: int, sens: int) -> void:
	var tous := _dominos()
	if k < 0 or k >= tous.size() or tous[k].restants == 0:
		return
	var d := tous[k]
	_suite += 1
	var m := d.renverse(_vers(sens))
	var haut := d.global_position + Vector3.UP * (d.taille.y * Batiment.T + 1.0)
	monde.destruction.texte(haut, ["TAC !", "ET DE %d !" % _suite][int(_suite > 1)], Color.from_hsv(0.13 * k, 0.6, 1.0), 1.0 + 0.2 * _suite)
	Jeu.son("casse", -4.0 + _suite, 1.5 - 0.12 * k)
	var apres := k + sens
	if apres < 0 or apres >= tous.size() or tous[apres].restants == 0:
		if _suite >= tous.size():
			monde.gagne_xp(60)
			monde.destruction.texte(haut + Vector3.UP * 3.0, "DOMINOS !", Color(1, 0.85, 0.2), 3.2)
		return
	if m:
		m._souche = tous[apres]  # Il le pousse, il ne le casse pas.
	var ecart := d.global_position.distance_to(tous[apres].global_position) / (d.taille.y * Batiment.T)
	_chutes.append({"m": m, "k": k, "sens": sens, "angle": asin(minf(ecart, 0.95)) * 0.85, "age": 0.0})
	set_physics_process(true)


# --- Ce qui roule -----------------------------------------------------------------

func _lance_boule(elan: Vector3) -> void:
	if roulant == null or roulant.libre:
		return
	for i in b.cases.size():  # La cale saute : c'est elle qui dit, dans une sauvegarde, que la boule est partie.
		if b.vivants[i] and b.cases[i].y >= 2:
			b._retire(i)
			monde.bloc_casse(b.global_position + b.centre_local(i), b.couleurs[i], elan * 0.3, b.gain(i))
	var droit := -global_basis.z
	var plat := Vector3(elan.x, 0, elan.z).normalized()
	if plat.dot(droit) < 0.0:
		plat = Vector3.ZERO
	roulant.rampe = [roulant.global_position, droit, Amusements.RAMPE]
	roulant.pars((droit * 8.0 + plat).normalized(), 4.0, 15.0, b.par_heros)
	monde.destruction.texte(roulant.global_position + Vector3.UP * 3.0, "ÇA ROULE !", Color(1, 0.8, 0.3), 2.0)
	_score = 0.0
	set_physics_process(true)


func _quilles() -> Array:
	return monde.objets.filter(func(o: Objet) -> bool: return o.quoi == "quille_geante" and not o._parti and Vector2(o.position.x - b.global_position.x, o.position.z - b.global_position.z).length() < 34.0)


func _compte_quilles() -> void:
	_score = -1.0
	var n := 10 - mini(_quilles().size(), 10)
	var ou := b.global_position - global_basis.z * 18.0 + Vector3.UP * 7.0
	if n >= 10:
		monde.gagne_xp(80)
		monde.destruction.texte(ou, "STRIKE !", Color(1, 0.85, 0.2), 4.0)
		Jeu.son("niveau", -2.0, 1.2)
		for k in 4:
			Feux.gerbe(monde, ou + Vector3(randf_range(-4, 4), randf_range(0, 3), randf_range(-4, 4)), Color.from_hsv(k * 0.24, 0.7, 1.0))
	else:
		monde.destruction.texte(ou, "%d QUILLE%s !" % [n, "S" if n > 1 else ""], Color(1, 0.85, 0.2), 2.4)


func _lache_roue() -> void:
	if roulant == null:
		return
	var plan := global_basis.x  # Elle ne peut rouler que dans son plan : du côté opposé au héros.
	var loin: Vector3 = b.global_position - monde.heros.global_position
	roulant.pars(plan * (1.0 if plan.dot(loin) >= 0.0 else -1.0), 1.0, 11.0, b.par_heros)
	monde.destruction.texte(roulant.global_position + Vector3.UP * 8.0, ["ELLE S'EN VA !", "REVENEZ !", "TOUT LE MONDE DESCEND !"].pick_random(), Color(1, 0.8, 0.3), 2.6)
	Jeu.son("casse", 2.0, 0.6)


func _fusees() -> void:
	var f := Feux.new()
	f.monde = monde
	f.position = b.global_position + Vector3.UP * 1.5
	monde.add_child(f)
