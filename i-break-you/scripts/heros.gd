class_name Heros
extends CharacterBody3D
## Le héros : front bas, cœur immense, une seule idée. Il tape devant lui, et c'est tout.

const PEAU := Color(0.93, 0.68, 0.5)
const SLIP := Color(0.85, 0.16, 0.2)
const VIE_MAX := 100.0
const CHARGE_MAX := 1.0

var monde: Monde
var entree := Vector2.ZERO  ## Joystick, y négatif = vers l'avant de la caméra.
var bouton_frappe := false
var veut_sauter := false
var vie := VIE_MAX
var charge := 0.0
var sieste := 0.0
var fige := false  ## Vrai dans le menu et à la fin : il attend, l'air content.

var _cap := 0.0
var _pas := 0.0
var _appui := 0.0
var _frappe := -1.0
var _duree := 0.36
var _puissante := false
var _touche := false
var _gauche := false
var _ecrase := false
var _au_sol := true
var _sans_coup := 99.0
var _arme_actuelle := -1
var _tassement := 0.0
var aspiration := Vector3.ZERO  ## Poussée de la trompe, remise à zéro à chaque pas.
var porte: Piece  ## Pièce de machine tenue à bout de bras.
var _arrachage := 0.0
var _a_arracher: Machine.Partie
var _bouscule := 0.0

var _modele := Node3D.new()
var _corps := Node3D.new()
var _bras: Array[Node3D] = []
var _poings: Array[MeshInstance3D] = []
var _jambes: Array[Node3D] = []
var _prise := Node3D.new()
var _zzz := Label3D.new()


func _ready() -> void:
	collision_layer = 4
	collision_mask = 1 | 2 | 128  # 128 : la machine
	var f := CollisionShape3D.new()
	var c := CapsuleShape3D.new()
	c.radius = 0.55
	c.height = 1.9
	f.shape = c
	f.position.y = 0.95
	add_child(f)
	add_child(_modele)
	_modele.add_child(_corps)
	_corps.position.y = 0.55
	_corps.add_child(Formes.new()
		.boule(Vector3(0.62, 0.55, 0.46), Vector3(0, 0.62, 0), PEAU, 8, 5)  # Torse
		.boule(Vector3(0.5, 0.36, 0.42), Vector3(0, 0.2, 0), PEAU, 8, 4)
		.cylindre(0.36, 0.5, 0.3, Vector3(0, 0.06, 0), SLIP, Vector3.ZERO, 8)  # Slip
		.boite(Vector3(0.24, 0.12, 0.06), Vector3(0, 0.16, -0.45), Color(1, 0.82, 0.2))
		.boite(Vector3(0.16, 0.16, 0.05), Vector3(-0.2, 0.78, -0.42), Color(1, 0.35, 0.45), Vector3(0, 0, PI / 4))  # Cœur
		.boite(Vector3(0.5, 0.36, 0.46), Vector3(0, 1.28, -0.06), PEAU)  # Tête
		.boite(Vector3(0.58, 0.2, 0.5), Vector3(0, 1.08, -0.1), PEAU.darkened(0.06))  # Mâchoire
		.boite(Vector3(0.56, 0.1, 0.52), Vector3(0, 1.49, -0.05), Color(0.28, 0.16, 0.1))  # Cheveux
		.boite(Vector3(0.46, 0.09, 0.08), Vector3(0, 1.41, -0.31), Color(0.22, 0.12, 0.08))  # Monosourcil
		.boite(Vector3(0.12, 0.12, 0.04), Vector3(-0.12, 1.3, -0.3), Color.WHITE)
		.boite(Vector3(0.12, 0.12, 0.04), Vector3(0.12, 1.3, -0.3), Color.WHITE)
		.boite(Vector3(0.05, 0.05, 0.03), Vector3(-0.08, 1.29, -0.325), Color(0.1, 0.1, 0.1))
		.boite(Vector3(0.05, 0.05, 0.03), Vector3(0.14, 1.32, -0.325), Color(0.1, 0.1, 0.1))
		.boite(Vector3(0.14, 0.1, 0.12), Vector3(0, 1.2, -0.36), PEAU.darkened(0.12))  # Nez
		.boite(Vector3(0.26, 0.05, 0.03), Vector3(0.02, 1.07, -0.36), Color(1, 1, 0.95))  # Sourire
		.boite(Vector3(0.74, 0.12, 0.5), Vector3(0, 0.98, 0.06), Color(0.25, 0.55, 0.85))  # Serviette-cape
		.boite(Vector3(0.78, 0.95, 0.06), Vector3(0, 0.5, 0.5), Color(0.25, 0.55, 0.85), Vector3(-0.16, 0, 0))
		.boite(Vector3(0.79, 0.12, 0.07), Vector3(0, 0.25, 0.54), Color.WHITE, Vector3(-0.16, 0, 0))
		.noeud())
	var bras := Formes.new().boule(Vector3(0.2, 0.2, 0.2), Vector3.ZERO, PEAU).cylindre(0.13, 0.17, 0.6, Vector3(0, -0.3, 0), PEAU).maillage()
	var poing := Formes.new().boite(Vector3(0.32, 0.3, 0.34), Vector3(0, -0.08, 0), PEAU.darkened(0.04)) \
		.boite(Vector3(0.1, 0.12, 0.3), Vector3(0.17, -0.02, -0.04), PEAU.darkened(0.12)).boite(Vector3(0.27, 0.12, 0.3), Vector3(0, -0.13, -0.05), PEAU.lightened(0.12)).maillage()
	var jambe := Formes.new().cylindre(0.13, 0.17, 0.45, Vector3(0, -0.2, 0), PEAU).boite(Vector3(0.26, 0.16, 0.42), Vector3(0, -0.47, -0.06), Color(0.45, 0.27, 0.15)).maillage()
	for s: float in [-1.0, 1.0]:
		var b := Node3D.new()
		b.position = Vector3(0.6 * s, 0.86, 0)
		_corps.add_child(b)
		var mb := MeshInstance3D.new()
		mb.mesh = bras
		b.add_child(mb)
		var mp := MeshInstance3D.new()
		mp.mesh = poing
		mp.position.y = -0.66
		b.add_child(mp)
		_bras.append(b)
		_poings.append(mp)
		var j := Node3D.new()
		j.position = Vector3(0.23 * s, 0.55, 0)
		_modele.add_child(j)
		var mj := MeshInstance3D.new()
		mj.mesh = jambe
		j.add_child(mj)
		_jambes.append(j)
	_prise.position.y = -0.7
	_bras[1].add_child(_prise)
	_zzz.text = "Zzz… (petite sieste)"
	_zzz.font = load("res://polices/LilitaOne.ttf")
	_zzz.font_size = 64
	_zzz.outline_size = 18
	_zzz.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	_zzz.no_depth_test = true
	_zzz.position.y = 2.6
	_zzz.visible = false
	add_child(_zzz)


static func maillage_arme(a: Puissance.Arme) -> ArrayMesh:
	var f := Formes.new()
	var bois := Color(0.55, 0.35, 0.2)
	var fer := Color(0.45, 0.48, 0.55)
	match a:
		Puissance.Arme.MAILLET:
			f.cylindre(0.05, 0.05, 1.2, Vector3(0, -0.4, 0), bois)
			f.cylindre(0.2, 0.2, 0.55, Vector3(0, -1.0, 0), Color(0.72, 0.5, 0.3), Vector3(PI / 2, 0, 0), 8)
			f.boite(Vector3(0.22, 0.42, 0.2), Vector3(0, -1.0, 0.05), Color(0.8, 0.78, 0.7))  # Réparé au scotch
		Puissance.Arme.MASSE:
			f.cylindre(0.06, 0.06, 1.5, Vector3(0, -0.5, 0), Color(0.9, 0.7, 0.15))
			f.boite(Vector3(0.42, 0.42, 0.85), Vector3(0, -1.25, 0), fer)
			f.boite(Vector3(0.46, 0.46, 0.12), Vector3(0, -1.25, 0.4), fer.darkened(0.3))
			f.boite(Vector3(0.46, 0.46, 0.12), Vector3(0, -1.25, -0.4), fer.darkened(0.3))
		Puissance.Arme.ENCLUME:
			f.cylindre(0.08, 0.08, 1.8, Vector3(0, -0.6, 0), bois.darkened(0.2))
			f.boite(Vector3(0.6, 0.35, 1.2), Vector3(0, -1.75, 0), Color(0.25, 0.27, 0.33))
			f.boite(Vector3(0.36, 0.35, 0.6), Vector3(0, -1.45, 0), Color(0.2, 0.22, 0.27))
			f.cylindre(0.26, 0.02, 0.7, Vector3(0, -1.75, -0.9), Color(0.25, 0.27, 0.33), Vector3(-PI / 2, 0, 0))
		Puissance.Arme.CAMIONNETTE:
			f.cylindre(0.1, 0.1, 2.4, Vector3(0, -0.8, 0), fer)
			var o := Vector3(0, -2.6, 0)
			f.boite(Vector3(1.5, 1.2, 2.9), o, Color(0.95, 0.75, 0.2))
			f.boite(Vector3(1.4, 0.7, 0.9), o + Vector3(0, -0.1, -1.7), Color(0.95, 0.95, 0.92))
			f.boite(Vector3(1.2, 0.4, 0.1), o + Vector3(0, 0.05, -2.15), Color(0.3, 0.5, 0.65))
			for x: float in [-0.75, 0.75]:
				for z: float in [-1.4, 0.9]:
					f.cylindre(0.32, 0.32, 0.22, o + Vector3(x, -0.6, z), Color(0.12, 0.12, 0.14), Vector3(0, 0, PI / 2), 8)
	return f.maillage()


func change_niveau(n: int) -> void:
	var e := Puissance.echelle(n)
	var tw := create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(_modele, "scale", Vector3.ONE * e, 0.8).from(Vector3.ONE * e * 1.35)
	for p in _poings:
		p.scale = Vector3.ONE * Puissance.poings(n)
	var a := Puissance.arme(n)
	if a == _arme_actuelle:
		return
	_arme_actuelle = a
	for x in _prise.get_children():
		x.queue_free()
	if a != Puissance.Arme.POINGS:
		var m := MeshInstance3D.new()
		m.mesh = maillage_arme(a)
		_prise.add_child(m)
		m.scale = Vector3.ONE * 0.1
		m.create_tween().tween_property(m, "scale", Vector3.ONE, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func avant() -> Vector3:
	return Vector3(-sin(_cap), 0, -cos(_cap))


func tourne_vers(d: Vector3) -> void:
	_cap = atan2(-d.x, -d.z)


func blesse(d: float) -> void:
	if fige or sieste > 0.0:
		return
	_sans_coup = 0.0
	vie -= d / (1.0 + 0.45 * (monde.niveau - 1))
	if vie <= 0.0:
		vie = 0.0
		sieste = 3.0
		lache_piece()
		charge = 0.0
		_frappe = -1.0
		_zzz.visible = true


## Un choc l'envoie valser : il ne contrôle plus grand-chose pendant un instant.
func projette(elan: Vector3) -> void:
	if _arrachage > 0.0:  # Quand il tire sur quelque chose, rien ne le fait lâcher.
		return
	velocity = elan
	_bouscule = 0.55
	charge = 0.0


func lache_piece() -> void:
	_arrachage = 0.0
	if porte:
		porte.part(Vector3.UP * 4.0, false)
		porte = null


## Ce que fera le prochain appui sur le gros bouton.
func geste() -> String:
	if porte:
		return "LANCER"
	if _arrachage > 0.0 or (monde.machine and monde.machine.a_arracher(position)):
		return "ARRACHER"
	return "CASSER"


func _commence_arrachage() -> bool:
	if porte or _arrachage > 0.0 or monde.machine == null:
		return false
	_a_arracher = monde.machine.a_arracher(position)
	if _a_arracher == null:
		return false
	_arrachage = 0.5
	_frappe = -1.0
	charge = 0.0
	var d := _a_arracher.centre_global() - position
	tourne_vers(Vector3(d.x, 0, d.z))
	Jeu.son("casse", -6.0, 1.8)
	return true


func _finit_arrachage() -> void:
	var p := monde.machine.arrache(_a_arracher)
	_a_arracher = null
	if p == null:
		return
	porte = p
	porte.portee = true
	velocity = -avant() * 5.0 + Vector3.UP * 4.0
	monde.arret_sur_image(0.07)


## Lance la pièce vers la machine si elle est à peu près devant, sinon tout droit.
func _lance_piece() -> void:
	var p := porte
	porte = null
	var dir := avant()
	var portee := 13.0
	var m := monde.machine
	if m and not m.vaincue:
		var d := m.position - position
		d.y = 0
		if d.length() < 26.0 and d.normalized().dot(dir) > 0.1:
			portee = d.length()
			dir = d.normalized()
			tourne_vers(dir)
	p.global_position += dir * 0.9
	var duree := clampf(portee / 24.0, 0.25, 1.0)
	var chute := p.global_position.y - 1.6
	p.part(dir * portee / duree + Vector3.UP * (8.0 * duree - chute / duree))
	_frappe = 0.0
	_touche = true
	_duree = 0.34
	Jeu.son("vent", 0.0, 0.7)


func _physics_process(dt: float) -> void:
	var n := monde.niveau
	_sans_coup += dt
	if sieste > 0.0:
		sieste -= dt
		vie = minf(VIE_MAX, vie + dt * 34.0)
		if sieste <= 0.0:
			_zzz.visible = false
			vie = VIE_MAX
	elif _sans_coup > 4.0:
		vie = minf(VIE_MAX, vie + dt * 15.0)
	var libre := not fige and sieste <= 0.0
	var dir := Vector3.ZERO
	if libre and entree.length() > 0.12:
		var v := entree.limit_length(1.0)
		dir = Vector3(v.x, 0, v.y).rotated(Vector3.UP, monde.camera.lacet)
		_cap = lerp_angle(_cap, atan2(-dir.x, -dir.z), minf(1.0, dt * 12.0))
	var vit := dir * (7.0 + 0.35 * n) * (0.55 if charge > 0.0 else (0.8 if porte else 1.0)) * (0.0 if _arrachage > 0.0 else 1.0) + aspiration
	aspiration = Vector3.ZERO
	_bouscule -= dt
	var reprise := 9.0 if _bouscule > 0.0 else 60.0
	velocity.x = move_toward(velocity.x, vit.x, dt * reprise)
	velocity.z = move_toward(velocity.z, vit.z, dt * reprise)
	velocity.y -= (70.0 if _ecrase else 24.0) * dt
	if veut_sauter and libre and is_on_floor():
		velocity.y = 10.0 + 0.5 * n
		Jeu.son("saut", -4.0)
		_tassement = -0.25
	veut_sauter = false
	move_and_slide()
	position.x = clampf(position.x, -Monde.BORD_X, Monde.BORD_X)
	position.z = clampf(position.z, Monde.FOND_Z, Monde.DEBUT_Z)
	if is_on_floor() and not _au_sol:
		_tassement = 0.35
		if _ecrase:
			_ecrase = false
			_atterrit(n)
	_au_sol = is_on_floor()
	_gere_frappe(dt, libre, n)


func _gere_frappe(dt: float, libre: bool, n: int) -> void:
	if not libre:
		_appui = 0.0
		charge = 0.0
		return
	if _arrachage > 0.0:
		_arrachage -= dt
		_appui = -99.0
		if _arrachage <= 0.0:
			_finit_arrachage()
		return
	if bouton_frappe and _appui == 0.0 and (_frappe < 0.0 or _frappe > _duree * 0.5):
		if porte:
			_lance_piece()
			_appui = -99.0  # Il faut relâcher avant le geste suivant.
		elif _commence_arrachage():
			return
	if bouton_frappe:
		if _appui == 0.0 and not _au_sol and not _ecrase:
			_ecrase = true
			velocity.y = minf(velocity.y, -6.0)
			_appui = -99.0  # Ce geste-là ne sert qu'à s'écraser au sol.
		if _appui >= 0.0:
			_appui += dt
			if _appui > 0.3 and _frappe < 0.0:
				charge = minf(CHARGE_MAX, charge + dt * 1.1)
		else:
			_appui += dt
	else:
		if _appui > 0.0 and (_frappe < 0.0 or _frappe > _duree * 0.75):
			_puissante = charge > 0.45
			_frappe = 0.0
			_touche = false
			_gauche = not _gauche
			_duree = 0.5 if _puissante else 0.34
			_vise()
			Jeu.son("vent", -4.0, 1.3 - 0.05 * n)
		charge = 0.0
		_appui = 0.0
	if _frappe >= 0.0:
		_frappe += dt
		if not _touche and _frappe > _duree * 0.45:
			_touche = true
			_impact(n)
		if _frappe > _duree:
			_frappe = -1.0


## Petit coup de pouce au doigt : il se tourne vers l'ennemi proche qui est à peu près devant.
func _vise() -> void:
	var meilleur := 7.0
	var cible := Vector3.ZERO
	for e: Ennemi in monde.ennemis:
		var d := e.position - position
		d.y = 0
		var l := d.length()
		if not e.vole and l < meilleur and l > 0.1 and d.normalized().dot(avant()) > 0.35:
			meilleur = l
			cible = d
	if monde.machine and monde.machine.active:
		for p in monde.machine.parties:
			var d := p.centre_global() - position
			d.y = 0
			if not p.perdue and d.length() - p.rayon < meilleur and d.length() > 0.1 and d.normalized().dot(avant()) > 0.35:
				meilleur = d.length() - p.rayon
				cible = d
	if cible != Vector3.ZERO:
		tourne_vers(cible)


func _impact(n: int) -> void:
	var f := 1.5 if _puissante else 1.0
	var r: float = Puissance.RAYONS[n - 1] * f
	var deg: float = Puissance.DEGATS[n - 1] * (2.4 if _puissante else 1.0)
	var imp: float = Puissance.IMPULSIONS[n - 1] * f
	var a := avant()
	var c := position + Vector3.UP * (0.5 + r * 0.65) + a * (0.7 + r * 0.6)
	var touches := monde.frappe_zone(c, r, deg, a * imp)
	var pas: int = Puissance.ONDES[n - 1] * (2 if _puissante else 1)
	if pas > 0:
		monde.destruction.onde(c, a, pas, r, deg * 0.8, imp)
	if touches > 0:
		Jeu.son("baffe", 0.0, 1.25 - 0.06 * n)
		Jeu.vibre(20 + 6 * n)
		monde.secousse(c, 0.06 + 0.035 * n * f)
		monde.arret_sur_image(0.03 + 0.006 * n)
		var mots := ["PAF !", "BONK !", "VLAN !", "SPROTCH !", "BAM !"]
		if n >= 7:
			mots = ["KRAKABOUM !", "BADABOUM !", "PATATRAS !", "OUPS !"]
		monde.destruction.texte(c + Vector3.UP * (1.0 + r * 0.4), mots.pick_random(), Color(1, 0.85, 0.2) if n < 7 else Color(1, 0.45, 0.2), 0.9 + 0.13 * n)
	elif n >= 8:
		monde.secousse(c, 0.25)


func _atterrit(n: int) -> void:
	var r: float = Puissance.RAYONS[n - 1] * 1.6
	monde.frappe_zone(position + Vector3.UP * 0.6, r, Puissance.DEGATS[n - 1] * 1.3, Vector3.UP * Puissance.IMPULSIONS[n - 1] * 0.7)
	monde.destruction.poussiere(position + Vector3.UP * 0.3, r * 0.8, Color(0.85, 0.78, 0.62))
	monde.secousse(position, 0.15 + 0.05 * n)
	Jeu.son("boum", -8.0 + n, 1.4 - 0.05 * n)
	Jeu.vibre(40 + 6 * n)
	if n >= 7:
		for k in 8:
			var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / 8)
			monde.destruction.onde(position + Vector3.UP * 1.5 + d * r * 0.5, d, n - 6, Puissance.RAYONS[n - 1] * 0.7, Puissance.DEGATS[n - 1] * 0.6, 12.0)


func _process(dt: float) -> void:
	_modele.rotation.y = lerp_angle(_modele.rotation.y, _cap, minf(1.0, dt * 18.0))
	var v := Vector2(velocity.x, velocity.z).length()
	_pas += dt * (4.0 + v * 1.25)
	var course := clampf(v / 7.0, 0.0, 1.0)
	var s := sin(_pas)
	_tassement = lerpf(_tassement, 0.0, minf(1.0, dt * 9.0))
	_corps.scale = Vector3(1.0 + _tassement * 0.6, 1.0 - _tassement, 1.0 + _tassement * 0.6)
	_corps.position.y = 0.55 + absf(s) * 0.12 * course + sin(_pas * 0.6) * 0.015
	_corps.rotation = Vector3(-0.14 * course, 0, s * 0.1 * course)
	_jambes[0].rotation.x = s * 0.95 * course
	_jambes[1].rotation.x = -s * 0.95 * course
	var arme := _arme_actuelle != Puissance.Arme.POINGS and _arme_actuelle >= 0
	var repos := 0.15 if arme else 0.55
	var g := -s * 0.8 * course + repos
	var d := s * 0.8 * course + repos
	var prise := 0.0
	if arme:
		d = 1.0 + 0.1 * s * course
		prise = 1.75  # La masse repose sur l'épaule.
	var allonge := [1.0, 1.0]
	if charge > 0.0:
		var tr := sin(Time.get_ticks_msec() * 0.05) * 0.06 * charge
		if arme:
			d = lerpf(1.0, 3.3, charge) + tr
			g = d - 0.2
			prise = lerpf(1.75, 0.5, charge)
		else:  # Poings : il fait des moulinets.
			d = 0.15 - _pas * 0.0 + charge * 22.0
			g = -0.6
		_corps.rotation.x += 0.18 * charge
	if _frappe >= 0.0:
		var a := _frappe / _duree
		if arme:
			if a < 0.35:
				d = lerpf(1.0, 3.2, a / 0.35)
				prise = lerpf(1.75, 0.3, a / 0.35)
			elif a < 0.5:
				d = lerpf(3.2, 0.95, (a - 0.35) / 0.15)
				prise = 0.1
			else:
				d = lerpf(0.95, 1.0, (a - 0.5) * 2.0)
				prise = lerpf(0.1, 1.75, clampf((a - 0.6) / 0.4, 0, 1))
			g = d - 0.25
			_corps.rotation.x -= 0.35 * sin(a * PI)
		else:
			var e := sin(clampf(a * 1.1, 0, 1) * PI)
			var k := 0 if _gauche else 1
			allonge[k] = 1.0 + 0.9 * e
			if k == 0:
				g = 1.6 * minf(1.0, a * 4.0) * (1.0 if a < 0.8 else 0.6)
			else:
				d = 1.6 * minf(1.0, a * 4.0) * (1.0 if a < 0.8 else 0.6)
			_corps.rotation.y = (-0.55 if k == 0 else 0.55) * e
	if _frappe < 0.0:
		_corps.rotation.y = 0.0
	if not _au_sol and _frappe < 0.0 and charge <= 0.0:
		g = 2.6
		if not arme:
			d = 2.6
	if _arrachage > 0.0:  # Il s'arc-boute et tire.
		g = 1.6 + 0.12 * sin(Time.get_ticks_msec() * 0.06)
		d = g
		_corps.rotation.x = 0.45
	elif porte:
		g = 2.95
		d = 2.95
		porte.suit(position + Vector3.UP * (3.2 * Puissance.echelle(monde.niveau) + absf(s) * 0.12 * course), _modele.rotation.y)
	_prise.visible = _arrachage <= 0.0 and porte == null
	_bras[0].rotation.x = g
	_bras[1].rotation.x = d
	# Quand les poings sont énormes, il les porte écartés, comme un gorille.
	var ecart := 0.0 if arme else 0.55
	_bras[0].rotation.z = -ecart * (2.0 - allonge[0])
	_bras[1].rotation.z = ecart * (2.0 - allonge[1])
	_bras[0].scale.y = allonge[0]
	_bras[1].scale.y = allonge[1]
	_prise.rotation.x = prise
	_modele.rotation.x = lerpf(_modele.rotation.x, PI / 2 if sieste > 0.0 else 0.0, minf(1.0, dt * 10.0))
	_modele.position.y = lerpf(_modele.position.y, 0.4 if sieste > 0.0 else 0.0, minf(1.0, dt * 10.0))
