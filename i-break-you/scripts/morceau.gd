class_name Morceau
extends Node3D
## Un pan de bâtiment qui s'écroule : il tombe avec la gravité, bascule, se casse en deux, et ses
## blocs s'écrasent un par un en touchant le sol ou un autre bâtiment (qu'ils abîment au passage).
##
## Le mouvement est calculé ici plutôt que par Jolt : un vrai corps rigide se reposerait debout sur
## ses gravats. Et un pan de 500 blocs ne coûte ainsi qu'une petite boucle par pas.

const GRAVITE := 17.0
const FREIN := -7.0  ## Vitesse de chute tant qu'il s'écrase par le bas : on a le temps de regarder.
const CASSE_MIN := 80  ## Nombre de blocs à partir duquel un pan se fend en tombant.

var monde: Monde
var tenu := false  ## Porté par le héros : il ne tombe pas (voir Fardeau).
var lance := false  ## Jeté par le héros : il fait beaucoup plus de dégâts.
var _choc := false
var vitesse := Vector3.ZERO
var axe := Vector3.RIGHT  ## Axe horizontal autour duquel il bascule.
var tour := 0.0  ## Vitesse de bascule.
var cote := Batiment.T
var restants := 0
var total := 0
var blocs := PackedVector3Array()
var genres := PackedByteArray()
var couleurs := PackedColorArray()
var gains := PackedByteArray()
var vivants := PackedByteArray()
var vitres := {}  ## Indice du bloc -> place de sa vitre par rapport à lui.
var _places_vitres := {}
var teintes := {}  ## Indice du bloc -> couleur de sa vitre ou de sa porte.
var poses := {}  ## Indice du bloc -> sa pose, s'il n'est pas un simple cube (voir Batiment.poses).
var decors := {}  ## Indice du bloc -> les enseignes et autres objets qu'il emporte.
var mur := Color.WHITE
var age := 0.0
var _places := PackedInt32Array()
var _multi: Array[MultiMesh] = []
var _penche := 0.0
var _haut := 1.0
var _rayon := 1.0
var _appui := 0.0  ## Temps restant pendant lequel il s'écrase encore sur quelque chose.
var _pas := 0
var _curseur := 0
var _voisins: Array[Batiment] = []
var _ecrases := PackedInt32Array()
var _attente := 0  ## Pas avant le prochain nuage et le prochain bruit.
var _fendu := false
var par_heros := true  ## Ce qu'il écrase est la faute de qui l'a fait tomber.
var _souche: Batiment  ## Fauché : ce qui reste planté, qu'il ne peut pas heurter.
var _pivote := false  ## Il tourne encore autour de sa charnière.
var _charniere := Vector3.ZERO
var _levier := Vector3.ZERO  ## De la charnière au centre du morceau.
var _descend := false


## elan : direction du coup qui l'a fait tomber. Le pan part de ce côté-là, comme un arbre.
func prepare(b: Batiment, indices: PackedInt32Array, elan: Vector3) -> void:
	var centre := Vector3.ZERO
	for i in indices:
		centre += b.centre_local(i)
	centre /= indices.size()
	position = b.transform * centre
	basis = b.basis
	mur = b.mur
	cote = b.cote
	par_heros = b.par_heros
	var rangs := {}
	for i in indices:
		rangs[i] = blocs.size()
		if b.poses.has(i):
			poses[blocs.size()] = b.poses[i]
		blocs.append(b.centre_local(i) - centre)
		genres.append(b.genres[i])
		couleurs.append(b.couleurs[i])
		gains.append(b.gain(i))
		if b._vitre[i] >= 0:
			var v := b._vitres[b._vitre[i]]
			vitres[blocs.size() - 1] = Transform3D(v.basis, v.origin - b.centre_local(i))
			teintes[blocs.size() - 1] = b._teintes[b._vitre[i]]
	for d: Decor in b.decors.duplicate():
		if d.perdu(b):
			for i in d.appuis:
				if rangs.has(i):
					b.decors.erase(d)
					b.remove_child(d)
					d.position -= centre
					_emporte(d, rangs[i])
					break
	elan.y = 0.0
	if elan.length() < 1.0:
		elan = Vector3.FORWARD.rotated(Vector3.UP, randf() * TAU)
	axe = Vector3.UP.cross(elan.normalized())
	tour = randf_range(0.14, 0.26)


func _emporte(d: Decor, i: int) -> void:
	if not decors.has(i):
		decors[i] = []
	decors[i].append(d)
	add_child(d)


## Bascule autour d'un point du monde, comme un arbre, au lieu de tomber sur lui-même.
func pivote_sur(b: Batiment, charniere: Vector3, sans_appui: bool) -> void:
	_souche = b
	_pivote = true
	_charniere = charniere
	_descend = sans_appui
	_levier = position - charniere
	tour = 0.3


func _bascule_sur_pivot(dt: float) -> void:
	tour = minf(tour + 1.5 * GRAVITE / maxf(_haut, 5.0) * maxf(sin(_penche), 0.12) * dt, 2.0)
	_penche += tour * dt
	basis = (Basis(axe, tour * dt) * basis).orthonormalized()
	_levier = _levier.rotated(axe, tour * dt)
	if _descend:
		_charniere.y = maxf(monde.sol_sous(_charniere), _charniere.y - 5.0 * dt)
	position = _charniere + _levier
	vitesse = axe.cross(_levier) * tour
	_pivote = _penche < 1.25


func _ready() -> void:
	total = blocs.size()
	restants = total
	vivants.resize(total)
	vivants.fill(1)
	_places.resize(total)
	var comptes := [0, 0, 0, 0]
	var bas := 1e9
	var haut := -1e9
	for i in total:
		_places[i] = comptes[genres[i]]
		comptes[genres[i]] += 1
		bas = minf(bas, blocs[i].y)
		haut = maxf(haut, blocs[i].y)
		_rayon = maxf(_rayon, blocs[i].length())
	_haut = haut - bas + cote
	comptes.append(vitres.size())
	for g in 5:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.use_custom_data = Batiment.est_toit(g)
		mm.mesh = Batiment.modeles(cote)[g]
		mm.instance_count = comptes[g]
		_multi.append(mm)
		if comptes[g] == 0:
			continue
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = Formes.materiau()
		if g == Batiment.Genre.VITRE:
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
	for i: int in vitres:
		var t: Transform3D = vitres[i]
		_places_vitres[i] = _places_vitres.size()
		_multi[4].set_instance_transform(_places_vitres[i], Transform3D(t.basis, t.origin + blocs[i]))
		_multi[4].set_instance_color(_places_vitres[i], teintes[i])
	for i in total:
		var p: Transform3D = poses.get(i, Transform3D())
		_multi[genres[i]].set_instance_transform(_places[i], Transform3D(p.basis, p.origin + blocs[i]))
		_multi[genres[i]].set_instance_color(_places[i], couleurs[i])
		if Batiment.est_toit(genres[i]):
			_multi[genres[i]].set_instance_custom_data(_places[i], mur)


func _physics_process(dt: float) -> void:
	if tenu:
		return
	age += dt
	_pas += 1
	_appui -= dt
	_attente -= 1
	if _pivote:
		_bascule_sur_pivot(dt)
	else:
		_tombe(dt)
	if _pas % 10 == 1:
		_voisins.clear()
		for b in monde.batiments:
			if b != _souche and b.restants > 0 and b.boite_englobante().grow(_rayon).has_point(position):
				_voisins.append(b)
	_ecrases.clear()
	monde.fautif = par_heros
	_heurte()
	if _pas % 2 == 0:
		_touche_sol()
	monde.fautif = true
	if not _ecrases.is_empty():
		_ecrase()
	if restants <= maxi(3, total / 16) or age > 8.0 + _haut * 0.05:
		for i in total:
			if vivants[i]:
				_ecrases.append(i)
				vivants[i] = 0
		restants = 0
		if not _ecrases.is_empty():
			_ecrase()
		monde.destruction.morceau_fini(self)
	elif not _fendu and restants > CASSE_MIN and _haut > 7.0 and (_penche > 0.95 if _souche else (_penche > 0.3 or age > 0.9)):
		_fend()


func _tombe(dt: float) -> void:
	vitesse.y -= GRAVITE * dt
	if _appui > 0.0:  # Posé sur ses propres gravats, il bascule de plus en plus vite.
		vitesse.y = maxf(vitesse.y, FREIN)
		tour += 26.0 / maxf(_haut, 5.0) * maxf(sin(_penche), 0.16) * dt
	tour = minf(tour, 1.7)
	_penche += tour * dt
	basis = (Basis(axe, tour * dt) * basis).orthonormalized()
	position += vitesse * dt


## Rayon de ce qu'un bâtiment jeté démolit en arrivant.
func souffle() -> float:
	return clampf(4.0 + sqrt(restants) * 0.45, 6.0, 14.0) * sqrt(monde.heros.competences.vaut(Competences.S.DEMENAGEUR))


func _percute(ici: Vector3) -> void:
	_choc = true
	var r := souffle()
	monde.explosions.total += 1
	monde.frappe_zone(ici, r, 140.0, Vector3(vitesse.x, 4.0, vitesse.z) * 0.6)
	monde.heros.envol.anneau(ici, Vector3.UP, r * 1.6, 0.5, Color(1.0, 0.95, 0.8, 0.7))
	monde.destruction.poussiere(ici, r * 0.6, mur.lightened(0.3))
	monde.destruction.texte(ici + Vector3.UP * 4.0, ["COLIS LIVRÉ !", "KRAKABOUM !", "STRIKE !", "EMMÉNAGEMENT !"].pick_random(), Color(1, 0.6, 0.2), 2.8)
	monde.secousse(ici, 1.1)
	monde.arret_sur_image(0.09)
	Jeu.son("boum", 5.0, 0.6)
	Jeu.vibre(250)


func _touche_sol() -> void:
	var lim := monde.sol_sous(position) + 0.45 - position.y
	if lim < -_rayon:
		return
	var avant_choc := _ecrases.size()
	var y := Vector3(basis.x.y, basis.y.y, basis.z.y)
	for i in total:
		if vivants[i] and y.dot(blocs[i]) < lim:
			vivants[i] = 0
			_ecrases.append(i)
	if lance and not _choc and _ecrases.size() > avant_choc:
		_percute(Vector3(position.x, monde.sol_sous(position) + 1.0, position.z))


## Quelques blocs par pas, à tour de rôle, cherchent un bâtiment sur leur chemin.
func _heurte() -> void:
	if _voisins.is_empty():
		return
	for k in 26:
		_curseur = (_curseur + 7) % total
		if not vivants[_curseur]:
			continue
		var p := position + basis * blocs[_curseur]
		for b in _voisins:
			if b.bloc_a(p) < 0 or (b.pieds and not lance and p.y < b.global_position.y + (b.pieds + 2) * b.cote):  # Les pieds d'une tour, c'est au joueur de les casser.
				continue
			if lance:
				if not _choc:
					_percute(p)
					if not b.souche and b.restants > 6 and not b.pieds:
						b._abat(Vector3(vitesse.x, 0, vitesse.z).normalized())
				b.frappe(p, 2.4, 160.0, vitesse * 0.6)
				vivants[_curseur] = 0
				_ecrases.append(_curseur)
				vitesse *= 0.99
				break
			b.frappe(p, 1.5, clampf(restants * 0.08, 2.0, 20.0), Vector3(vitesse.x, 0.0, vitesse.z) + _bascule_de(blocs[_curseur]) * 0.5)
			vivants[_curseur] = 0
			_ecrases.append(_curseur)
			vitesse *= 0.975
			if _pivote:
				tour *= 0.985
			break


func _cache(i: int) -> void:
	var nul := Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO)
	_multi[genres[i]].set_instance_transform(_places[i], nul)
	if _places_vitres.has(i):
		_multi[4].set_instance_transform(_places_vitres[i], nul)
	if decors.has(i):
		for d: Decor in decors[i]:
			d.eclate()
		decors.erase(i)


func _bascule_de(local: Vector3) -> Vector3:
	return axe.cross(basis * local) * tour


func _ecrase() -> void:
	var d := monde.destruction
	var n := _ecrases.size()
	var gain := 0
	var centre := Vector3.ZERO
	var pas := maxi(2, n / 9)
	for k in n:
		var i := _ecrases[k]
		_cache(i)
		gain += gains[i]
		var p := position + basis * blocs[i]
		centre += p
		if k % pas == 0:
			var dehors := Vector3(p.x - position.x, 0, p.z - position.z).normalized()
			d.debris(p + Vector3.UP * 0.6, couleurs[i], dehors * randf_range(2, 7) + Vector3.UP * randf_range(0, 4))
		if randf() < 0.3:
			d.gravat(p, couleurs[i])
	centre /= n
	restants = maxi(0, restants - n)
	monde.gagne_xp(gain)
	if _appui <= 0.0:
		vitesse.y *= 0.6
	_appui = 0.12
	# Sa base accroche : le haut part en avant, le bas reste sur place.
	var retenu := axe.cross(position - centre) * tour
	vitesse.x = lerpf(vitesse.x, retenu.x, 0.15)
	vitesse.z = lerpf(vitesse.z, retenu.z, 0.15)
	if _attente > 0:
		return
	_attente = 7
	var force := clampf(sqrt(restants + n) / 22.0, 0.15, 1.0)
	var c := couleurs[_ecrases[0]].lightened(0.35)
	d.poussiere(centre + Vector3.UP * 0.5, 1.2 + 5.5 * force, c)
	monde.secousse(centre, 0.12 + 0.55 * force)
	Jeu.son("boum" if force > 0.3 else "casse", lerpf(-9.0, 1.0, force), randf_range(0.75, 1.0) - 0.2 * force)
	monde.ecrase(centre, 1.5 + 4.0 * force, 2.0 + 16.0 * force, vitesse)


## Il se casse en travers : le haut continue de son côté, un peu plus vite.
func _fend() -> void:
	_fendu = true
	var haut := Morceau.new()
	var milieu := randf_range(-0.12, 0.12) * _haut
	var pris := PackedInt32Array()
	var centre := Vector3.ZERO
	for i in total:
		if vivants[i] and blocs[i].y > milieu + cote * 0.8 * sin(blocs[i].x * 1.9 + blocs[i].z * 1.3):
			pris.append(i)
			centre += blocs[i]
	if pris.size() < 20 or pris.size() > restants - 12:
		return
	centre /= pris.size()
	for i in pris:
		haut.blocs.append(blocs[i] - centre)
		haut.genres.append(genres[i])
		haut.couleurs.append(couleurs[i])
		haut.gains.append(gains[i])
		if vitres.has(i):
			haut.vitres[haut.blocs.size() - 1] = vitres[i]
			haut.teintes[haut.blocs.size() - 1] = teintes[i]
		if poses.has(i):
			haut.poses[haut.blocs.size() - 1] = poses[i]
		if decors.has(i):
			for d: Decor in decors[i]:
				remove_child(d)
				d.position -= centre
				haut._emporte(d, haut.blocs.size() - 1)
			decors.erase(i)
		vivants[i] = 0
		_cache(i)
	restants -= pris.size()
	haut.monde = monde
	haut.cote = cote
	haut.basis = basis
	haut.position = position + basis * centre
	haut.vitesse = vitesse + _bascule_de(centre) + Vector3.UP * 1.5
	haut.axe = axe.rotated(Vector3.UP, randf_range(-0.35, 0.35))
	haut.tour = tour * 1.3 + 0.15
	haut._penche = _penche
	haut._souche = _souche
	haut.par_heros = par_heros
	haut.age = 0.2
	haut._fendu = pris.size() < CASSE_MIN * 2
	monde.destruction.poussiere(position + basis * Vector3(0, milieu, 0), 3.0, couleurs[pris[0]].lightened(0.35))
	Jeu.son("casse", 0.0, 0.6)
	monde.destruction.suit_morceau(haut)


## Un coup du héros pendant la chute : on peut finir un immeuble au vol.
func frappe(centre: Vector3, rayon: float) -> int:
	if tenu or lance or age < 0.35 or centre.distance_to(position) > rayon + _rayon:
		return 0
	var local := basis.inverse() * (centre - position)
	_ecrases.clear()
	for i in total:
		if vivants[i] and blocs[i].distance_squared_to(local) < rayon * rayon:
			vivants[i] = 0
			_ecrases.append(i)
	var n := _ecrases.size()
	if n > 0:
		_ecrase()
	return n
