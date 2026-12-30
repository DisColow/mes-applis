class_name Ennemi
extends CharacterBody3D
## Les soldats de NORMA, très bien équipés : fusil, lance-roquettes, char d'assaut ou mitrailleuse.
## Ce sont des jouets à ressort : il n'y a personne dedans. Cassés, ils perdent la tête, leurs ressorts et leurs boulons.
## Leurs grosses attaques, annoncées, sont dans grosses_attaques.gd.
## Ils font tout dans les règles. En face, ça tape avec une enclume.

enum Type { FUSIL, ROQUETTE, CHAR, MITRAILLEUR }

const CRIS_ALERTE := ["Bzzt. Formulaire 12-B ?", "Cible… en slip. Relecture.", "Clic clic. Intrus.",
	"Mode poli : désactivé.", "Posez. Cette. Masse."]
const CRIS_PEUR := ["Erreur : courage introuvable.", "Remontage requis. Vite.", "Notice, page 1 : fuir.",
	"Garantie expirée. Garantie expirée.", "Calcul des chances… zéro.", "Mon ressort tremble."]
const CRIS_ENVOL := ["Boiiiing !", "Tic tac tiiiiic…", "Pièce manquante. Toutes.", "Retour à l'usiiine !", "Dzoing !"]
const CRIS_FOUILLE := ["Cible égarée. Formulaire ?", "Rien ici. Un carton. Conforme.", "Slip aperçu. Slip perdu.", "Je cherche. Je cherche. Tic."]
const CRIS_RETOUR := ["Fin de service. Tic.", "Dossier classé.", "17 h. Je rentre.", "Rien vu. Tout signé."]

var monde: Monde
var type := Type.FUSIL
var vole := false
var pv := 1.0
var _elan := Vector3.ZERO
var _tour := Vector3.ZERO
var _temps_vol := 0.0
var _mouille := 0.0  ## Temps passé dans l'eau profonde.
var _tir := 0.0
var _rafale := 0
var _parachute: MeshInstance3D
var _modele := Node3D.new()
var _jambes: Array[Node3D] = []
var _bulle := Label3D.new()
var _bulle_t := 0.0
var _alerte := false
var camp: Camp  ## Il garde un camp : il reste à son poste et ne voit pas loin tant que tout est calme.
var poste := Vector3.INF
var renfort := false  ## Envoyé par la recherche (recherche.gd) : il repart quand la paix revient.
var rentre := false  ## Il remonte au ciel.
var distrait := 0.0  ## Il vient d'oublier le héros : pendant ce temps, il faut lui passer sous le nez pour qu'il se réveille.
var en_vue := false  ## Rien entre lui et le héros. Tenu à jour par la recherche.
var _tour_fouille := randf() * TAU  ## Son coin à fouiller, autour du dernier endroit où on l'a vu.
var occupe := false  ## En pleine grosse attaque.
var _grosse := 0.0  ## Temps avant d'en demander une autre.
var _errance := Vector3.ZERO
var _pas := 0.0
var _figurine := false
var _culbuto := Figurine.Culbuto.new()
var _couche := false
var _cle: MeshInstance3D

const TENUES := {"FUSIL": Color(0.3, 0.36, 0.76), "ROQUETTE": Color(0.66, 0.34, 0.62), "MITRAILLEUR": Color(0.36, 0.33, 0.52)}

static var _maillages := {}


static func maillage(quoi: String) -> ArrayMesh:
	if _maillages.has(quoi):
		return _maillages[quoi]
	var f := Formes.new()
	var tenue := Color(0.3, 0.36, 0.76)
	match quoi:
		"FUSIL", "ROQUETTE", "MITRAILLEUR":
			if quoi == "ROQUETTE":
				tenue = Color(0.66, 0.34, 0.62)
			elif quoi == "MITRAILLEUR":
				tenue = Color(0.36, 0.33, 0.52)
				f.boite(Vector3(0.95, 0.6, 0.6), Vector3(0, 1.05, 0.02), Color(0.22, 0.23, 0.28))  # Gros gilet
				f.cylindre(0.26, 0.26, 0.5, Vector3(0, 1.0, 0.45), Color(0.75, 0.6, 0.2), Vector3(0, 0, PI / 2), 8)
			f.boite(Vector3(0.62, 0.7, 0.4), Vector3(0, 0.95, 0), tenue)
			f.boite(Vector3(0.66, 0.3, 0.46), Vector3(0, 1.02, 0), Color(1.0, 0.56, 0.12))  # Gilet
			f.boite(Vector3(0.1, 0.34, 0.04), Vector3(0, 0.98, -0.24), Color(0.8, 0.15, 0.2))  # Cravate
			f.boule(Vector3(0.24, 0.26, 0.24), Vector3(0, 1.5, 0), Figurine.FER_BLANC.f7c89a, 7, 4)
			f.cylindre(0.31, 0.2, 0.24, Vector3(0, 1.7, 0), tenue.darkened(0.2), Vector3.ZERO, 8)
			f.boite(Vector3(0.34, 0.07, 0.05), Vector3(0, 1.52, -0.22), Color(0.1, 0.1, 0.14))
			f.cylindre(0.09, 0.09, 0.6, Vector3(0.38, 1.0, -0.2), tenue, Vector3(PI / 2.4, 0, 0))
			f.cylindre(0.09, 0.09, 0.6, Vector3(-0.3, 1.0, -0.24), tenue, Vector3(PI / 2.4, 0, -0.4))
			_arme(f, quoi, Vector3.ZERO)
		"CASSE_FUSIL", "CASSE_ROQUETTE", "CASSE_MITRAILLEUR":
			tenue = TENUES[quoi.trim_prefix("CASSE_")]
			Figurine.soldat(f, tenue, tenue.darkened(0.3), true, false)
		"TETE":
			Figurine.soldat(f, tenue, tenue, false)
		"FIGURINE_FUSIL", "FIGURINE_ROQUETTE", "FIGURINE_MITRAILLEUR":
			var genre := quoi.trim_prefix("FIGURINE_")
			if genre == "ROQUETTE":
				tenue = Color(0.66, 0.34, 0.62)
			elif genre == "MITRAILLEUR":
				tenue = Color(0.36, 0.33, 0.52)
				f.cylindre(0.26, 0.26, 0.5, Vector3(0, 0.95, 0.44), Color(0.75, 0.6, 0.2), Vector3(0, 0, PI / 2), 8)
			Figurine.soldat(f, tenue, tenue.darkened(0.3))
			if genre == "FUSIL":
				Figurine.ajoute(f, "norma_formulaire")
			_arme(f, genre, {"FUSIL": Vector3(0.156, -0.17, 0), "ROQUETTE": Vector3(0.2, -0.17, 0), "MITRAILLEUR": Vector3(0.18, -0.06, 0)}[genre])
		"JAMBE":
			f.boite(Vector3(0.22, 0.55, 0.26), Vector3(0, -0.28, 0), Color(0.25, 0.25, 0.55))
			f.boite(Vector3(0.24, 0.14, 0.38), Vector3(0, -0.55, -0.05), Color(0.12, 0.12, 0.14))
		"CHAR":
			Modeles.ajoute(f, "char")
		"CLE":
			Modeles.ajoute(f, "cle")
		"PARACHUTE":
			f.cylindre(1.5, 0.4, 0.8, Vector3(0, 3.6, 0), Color(1.0, 0.56, 0.12), Vector3.ZERO, 8)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.02, 0.02, 2.2, Vector3(0.6 * s, 2.3, 0), Color.WHITE, Vector3(0, 0, -0.45 * s), 3)
	_maillages[quoi] = f.maillage()
	return _maillages[quoi]


static func _arme(f: Formes, quoi: String, d: Vector3) -> void:
	if quoi == "FUSIL":
		f.boite(Vector3(0.09, 0.14, 0.95), d + Vector3(0.24, 1.08, -0.6), Color(0.14, 0.15, 0.18))
		f.boite(Vector3(0.07, 0.24, 0.1), d + Vector3(0.24, 0.92, -0.5), Color(0.2, 0.2, 0.24))
	elif quoi == "MITRAILLEUR":
		f.boite(Vector3(0.3, 0.32, 0.55), d + Vector3(0.2, 0.95, -0.55), Color(0.3, 0.32, 0.38))
		for k in 5:
			f.cylindre(0.05, 0.05, 0.95, d + Vector3(0.2 + 0.11 * cos(k * TAU / 5), 0.95 + 0.11 * sin(k * TAU / 5), -1.2), Color(0.15, 0.16, 0.2), Vector3(PI / 2, 0, 0), 5)
		f.cylindre(0.19, 0.19, 0.08, d + Vector3(0.2, 0.95, -1.45), Color(0.9, 0.3, 0.2), Vector3(PI / 2, 0, 0), 8)
	else:
		f.cylindre(0.15, 0.15, 1.5, d + Vector3(0.34, 1.5, -0.2), Color(0.3, 0.42, 0.25), Vector3(PI / 2, 0, 0))
		f.cylindre(0.2, 0.05, 0.35, d + Vector3(0.34, 1.5, -1.05), Color(0.85, 0.25, 0.15), Vector3(-PI / 2, 0, 0))


func _ready() -> void:
	collision_layer = 8
	collision_mask = 1 | 2 | 256
	var gros := type == Type.CHAR
	var f := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(2.8, 2.0, 3.6) if gros else Vector3(0.8, 1.8, 0.8)
	f.shape = b
	f.position.y = b.size.y * 0.5
	add_child(f)
	floor_max_angle = deg_to_rad(65)
	pv = 26.0 if gros else (3.0 if type == Type.MITRAILLEUR else 1.0)
	if type == Type.MITRAILLEUR:
		_modele.scale = Vector3.ONE * 1.55
	_grosse = randf_range(1.5, 4.0)
	add_child(_modele)
	habille()
	if position.y > monde.sol_sous(position) + 3.0:
		_parachute = MeshInstance3D.new()
		_parachute.mesh = maillage("PARACHUTE")
		add_child(_parachute)
	_bulle.font = load("res://polices/LilitaOne.ttf")
	_bulle.font_size = 52
	_bulle.outline_size = 16
	_bulle.outline_modulate = Color(0.1, 0.08, 0.16)
	_bulle.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	_bulle.pixel_size = 0.015
	_bulle.position.y = 3.4 if gros else 2.5
	_bulle.visible = false
	add_child(_bulle)
	_tir = randf_range(1.0, 2.5)


## Son apparence, selon le réglage « Figurines ». Le char reste un char.
func habille() -> void:
	for c in _modele.get_children():
		c.queue_free()
	_jambes.clear()
	var genre: String = Type.keys()[type]
	_figurine = Figurine.active() and type != Type.CHAR
	var m := MeshInstance3D.new()
	m.mesh = maillage("FIGURINE_" + genre if _figurine else genre)
	_modele.add_child(m)
	_modele.position.y = 0.0
	_cle = null
	if type == Type.CHAR or _figurine:  # Des jouets mécaniques : leur clé tourne dans leur dos.
		_cle = MeshInstance3D.new()
		_cle.mesh = maillage("CLE")
		_cle.position = Vector3(0, 0.9, 1.96) if type == Type.CHAR else Vector3(0, 0.92, 0.2 if type != Type.MITRAILLEUR else 0.5)
		if _figurine:
			_cle.scale = Vector3.ONE * 0.62
			_cle.visibility_range_end = 45.0
		_modele.add_child(_cle)
	if _figurine or type == Type.CHAR:
		return
	for s: float in [-1.0, 1.0]:
		var j := MeshInstance3D.new()
		j.mesh = maillage("JAMBE")
		j.position = Vector3(0.17 * s, 0.62, 0)
		_modele.add_child(j)
		_jambes.append(j)


func dit(t: String, important := false) -> void:
	if monde.bulles >= 3 and not important and not _bulle.visible:
		return
	if not _bulle.visible:
		monde.bulles += 1
	_bulle.text = t
	_bulle.visible = true
	_bulle_t = 2.4


func _tait() -> void:
	if _bulle.visible:
		_bulle.visible = false
		monde.bulles -= 1


func _exit_tree() -> void:
	_tait()


func encaisse(degats: float, elan: Vector3) -> bool:
	if vole:
		return false
	pv -= degats
	distrait = 0.0
	if pv > 0.0:
		_culbuto.pousse(8.0)
		velocity += elan * 0.15
		if type == Type.MITRAILLEUR:
			velocity += elan * 0.5
			_grosse = maxf(_grosse, 1.5)
			occupe = false  # Un coup l'interrompt.
			dit("Dzing ! Ressort numéro 4 !")
			Rouages.eclate(monde, position + Vector3.UP * 1.4, elan, 3)
		else:
			dit("Dégâts légers. Peinture à refaire.")
		return true
	vole = true
	occupe = false
	Rouages.eclate(monde, position + Vector3.UP * (1.2 if type == Type.CHAR else 1.0), elan, 14 if type == Type.CHAR else 7)
	if _figurine:
		_perd_la_tete(elan)
	if _parachute:
		_parachute.visible = false
	rentre = false
	_temps_vol = 0.0
	monde.recherche.ennemi_battu(self)
	collision_layer = 0
	var lourd := 0.75 if type == Type.CHAR else 1.0
	_elan = (elan * 1.5 + Vector3.UP * (5.0 + elan.length() * 0.55)) * lourd * randf_range(0.85, 1.15)
	_tour = Vector3(randf_range(-9, 9), randf_range(-6, 6), randf_range(-9, 9)) * lourd
	monde.gagne_xp({Type.CHAR: 60, Type.MITRAILLEUR: 30}.get(type, 12))
	monde.ennemis_envoles += 1
	monde.voisinage.calme(Voisinage.CALME_ENNEMI * (3.0 if type == Type.CHAR else 1.0))
	monde.casse.compte(Casse.EMPLOYES[type], Casse.Camp.NORMA, 1, position)
	monde.butin.ennemi(type, position)
	dit(CRIS_ENVOL.pick_random())
	Jeu.son("envol", -6.0, 0.7 if type == Type.CHAR else 1.2)
	return true


## La tête saute de son ressort et part de son côté.
func _perd_la_tete(elan: Vector3) -> void:
	(_modele.get_child(0) as MeshInstance3D).mesh = maillage("CASSE_" + String(Type.keys()[type]))
	monde.epaves.lance(maillage("TETE"), _modele.global_transform, elan * 0.4 + Vector3(randf_range(-2, 2), randf_range(8, 12), randf_range(-2, 2)))


func _physics_process(dt: float) -> void:
	if _bulle.visible:
		_bulle_t -= dt
		if _bulle_t <= 0.0:
			_tait()
	if vole:
		_physique_envol(dt)
		return
	if rentre:
		position.y += dt * minf(9.0, 2.0 + _temps_vol * 5.0)
		_temps_vol += dt
		if _temps_vol > 6.0:
			monde.retire_ennemi(self)
		return
	distrait = maxf(0.0, distrait - dt)
	var h := monde.heros
	var d := h.position - position
	d.y = 0
	var dist := d.length()
	if _parachute:
		velocity = Vector3(0, -4.0, 0)
		move_and_slide()
		if is_on_floor() or position.y < monde.sol_sous(position) + 0.1:
			_parachute.queue_free()
			_parachute = null
		return
	velocity.y -= 24.0 * dt
	var but := Vector3.ZERO
	var peur := Puissance.cran(monde.niveau) >= 8.0 and type in [Type.FUSIL, Type.ROQUETTE]
	if camp and not _alerte and dist < camp.vue() and dist > 11.0 and absf(position.y - h.position.y) > 9.0:
		dist = 99.0  # Il ne lève pas la tête.
	if dist < (camp.vue() if camp else 34.0) and h.sieste <= 0.0 and not h.fige and monde.recherche.voit(self, dist):
		if not _alerte:
			_alerte = true
			distrait = 0.0
			_durcit()
			dit((CRIS_PEUR if Puissance.cran(monde.niveau) >= 6.0 else CRIS_ALERTE).pick_random())
		var u := d / maxf(dist, 0.01)
		if not occupe:
			_modele.rotation.y = lerp_angle(_modele.rotation.y, atan2(-u.x, -u.z), minf(1.0, dt * 6.0))
			_grosse -= dt
			if _grosse <= 0.0 and type != Type.FUSIL and dist < 30.0:
				_grosse = randf_range(5.0, 8.0) if monde.attaques.demande(self) else 0.7
		if occupe:
			_tir = maxf(_tir, 1.0)
		elif peur and dist < 16.0:
			but = -u * 5.5
			if randf() < dt * 0.25:
				dit(CRIS_PEUR.pick_random())
		elif dist > 15.0:
			but = u * 3.2 if poste == Vector3.INF or position.distance_to(poste) < 24.0 else Vector3.ZERO
		elif dist < 7.0:
			but = -u * 2.0
		_tir -= dt
		if _tir <= 0.0 and dist < 28.0:
			_tire(h)
	elif _alerte and camp == null and monde.recherche.etat == Recherche.Etat.PERDU:
		but = _fouille(dt)
	else:
		if randf() < dt * 0.4:
			_errance = Vector3(randf_range(-1, 1), 0, randf_range(-1, 1)) * 1.5
		but = _errance
		var retour := poste - position
		retour.y = 0.0
		if poste != Vector3.INF and retour.length() > 3.0:  # Sa ronde : jamais loin de son poste.
			but = retour.normalized() * 2.0
			_errance = Vector3.ZERO
		if poste != Vector3.INF and but.length() > 0.5:
			_modele.rotation.y = lerp_angle(_modele.rotation.y, atan2(-but.x, -but.z), minf(1.0, dt * 4.0))
	if but != Vector3.ZERO and is_on_floor() and monde.sol_sous(position + but.normalized() * 1.5) < position.y - 3.0:
		but = Vector3.ZERO  # Le bord d'un étage : il s'arrête net, et repartira dans l'autre sens.
		velocity.x = 0.0
		velocity.z = 0.0
		_errance = -_errance
	elif but != Vector3.ZERO and monde.eau.profondeur(position.x + but.normalized().x * 1.6, position.z + but.normalized().z * 1.6) > 0.7 and monde.eau.profondeur(position.x, position.z) < 0.7:
		but = Vector3.ZERO  # De l'eau : ses ressorts n'aiment pas ça.
		_errance = -_errance
	if _prend_l_eau(dt):
		return
	velocity.x = move_toward(velocity.x, but.x, dt * 20.0)
	velocity.z = move_toward(velocity.z, but.z, dt * 20.0)
	move_and_slide()
	_pas += dt * 9.0
	var v := clampf(Vector2(velocity.x, velocity.z).length() / 3.0, 0, 1)
	if _figurine:
		_culbuto.avance(dt)
		Figurine.pose(_modele, _pas, v, _culbuto)
	if _cle and not vole:
		_cle.rotation.z += dt * (1.2 + 4.0 * v)
	for i in _jambes.size():
		_jambes[i].rotation.x = sin(_pas + i * PI) * 0.7 * v


## Tombé ou poussé dans l'eau profonde, un automate de NORMA grille en quelques instants.
func _prend_l_eau(dt: float) -> bool:
	var y := monde.eau.surface(position.x, position.z)
	if y == Eau.SEC or y - position.y < 1.2:
		return false
	if _mouille == 0.0:
		monde.eau.plouf(Vector3(position.x, y, position.z), 1.0, "PLOUF !")
	_mouille += dt
	if _mouille < 0.9:
		return false
	_mouille = -99.0
	monde.destruction.texte(Vector3(position.x, y + 1.5, position.z), ["BZZZT !", "GLOU GLOU…", "IL A ROUILLÉ."].pick_random(), Color(0.55, 0.9, 1.0), 1.2)
	encaisse(99999.0, Vector3.UP * 13.0)
	return true


## Il s'adapte au niveau du héros : les gros demandent toujours plusieurs coups.
func _durcit() -> void:
	var d := Puissance.degats(monde.niveau)
	if type == Type.MITRAILLEUR:
		pv = maxf(pv, d * 2.2)
	elif type == Type.CHAR:
		pv = maxf(pv, d * 2.6)


## Il l'a perdu de vue : il va voir au dernier endroit connu, et regarde partout sauf dans le carton.
func _fouille(dt: float) -> Vector3:
	occupe = false
	_tour_fouille += dt * 0.35
	var but := monde.recherche.lieu + Vector3(cos(_tour_fouille), 0, sin(_tour_fouille)) * 5.0 - position
	but.y = 0.0
	if randf() < dt * 0.12:
		dit(CRIS_FOUILLE.pick_random())
	if but.length() < 1.5:
		_modele.rotation.y += dt * 1.6
		return Vector3.ZERO
	_modele.rotation.y = lerp_angle(_modele.rotation.y, atan2(-but.x, -but.z), minf(1.0, dt * 4.0))
	return but.normalized() * 2.8


## La paix : il oublie tout. Un renfort rouvre son parachute et remonte d'où il vient.
func oublie() -> void:
	_alerte = false
	distrait = 40.0
	en_vue = false
	if not renfort or rentre:
		return
	rentre = true
	occupe = false
	_temps_vol = 0.0
	velocity = Vector3.ZERO
	collision_layer = 0
	if _parachute == null:
		_parachute = MeshInstance3D.new()
		_parachute.mesh = maillage("PARACHUTE")
		add_child(_parachute)
		_parachute.create_tween().tween_property(_parachute, "scale", Vector3.ONE, 0.5).from(Vector3.ONE * 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if randf() < 0.6:
		dit(CRIS_RETOUR.pick_random())


func regarde(sens: Vector3) -> void:
	_modele.rotation.y = atan2(-sens.x, -sens.z)


## Bout du canon, dans le monde.
func canon() -> Vector3:
	var sens := Vector3(-sin(_modele.rotation.y), 0, -cos(_modele.rotation.y))
	var haut: float = [1.08, 1.5, 1.88, 1.47][type]
	var loin: float = [1.1, 1.1, 1.35, 2.5][type]
	return position + Vector3.UP * haut + sens * loin


func _tire(h: Heros) -> void:
	_culbuto.pousse(1.2 if type == Type.FUSIL or type == Type.MITRAILLEUR else 4.0)
	var o := canon()
	var vise := (h.position + Vector3.UP * h.hauteur_visee() - o).normalized()
	if type == Type.FUSIL or type == Type.MITRAILLEUR:
		vise = (vise + Vector3(randf_range(-1, 1), randf_range(-0.5, 0.5), randf_range(-1, 1)) * 0.05).normalized()
		monde.projectiles.tire(o, vise * 34.0, false, 6.0)
		Jeu.son("tir", -12.0)
		_rafale += 1
		_tir = 0.13 if _rafale % 5 else randf_range(1.5, 2.5)
	else:
		monde.projectiles.tire(o, vise * 19.0, true, 30.0)
		Jeu.son("roquette", -8.0, 0.7 if type == Type.CHAR else 1.0)
		_tir = randf_range(3.2, 4.8)


func _physique_envol(dt: float) -> void:
	_temps_vol += dt
	_elan.y -= 15.0 * dt
	position += _elan * dt
	_modele.rotation += _tour * dt
	var bas := monde.sol_sous(position) + 0.2
	if position.y < bas and _elan.y < 0.0:
		if _elan.length() > 9.0:
			_elan = Vector3(_elan.x * 0.5, -_elan.y * 0.4, _elan.z * 0.5)
			_tour *= 0.6
			monde.destruction.poussiere(position, 1.0, Color(0.8, 0.75, 0.6))
		else:
			_elan = Vector3.ZERO
			_tour = Vector3.ZERO
			position.y = bas
			if _figurine and not _couche:  # Un pion renversé finit couché sur le flanc.
				_couche = true
				var r := _modele.rotation
				r.x = (roundf(r.x / PI - 0.5) + 0.5) * PI
				r.z = roundf(r.z / TAU) * TAU
				var tw := create_tween().set_parallel()
				tw.tween_property(_modele, "rotation", r, 0.18)
				tw.tween_property(_modele, "position:y", 0.25 * _modele.scale.y, 0.18)
	# Parti très loin : une petite étoile, et on n'en parle plus.
	if position.y > bas + 30.0 or _temps_vol > 3.4:
		if position.y > bas + 8.0:
			monde.destruction.texte(position, "✦", Color.WHITE, 3.0)
			Jeu.son("ting", -8.0, 1.5)
		else:
			monde.destruction.poussiere(position + Vector3.UP * 0.5, 0.8, Color.WHITE)
		monde.retire_ennemi(self)
