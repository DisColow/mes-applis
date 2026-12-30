class_name Heros
extends CharacterBody3D
## Le héros : front bas, cœur immense, une seule idée. Il tape devant lui, et c'est tout.

signal a_cogne(touches: int)  ## Un coup vient de porter : combien de choses il a touchées. Les défis les comptent.

const VIE_MAX := 100.0
const CHARGE_MAX := 1.0
const HANCHE := 0.55
const DEMI_FAUCHE := 1.25  ## Demi-ouverture du coup horizontal, en radians.
const MASQUE := 1 | 2 | 128 | 256 | Structure.COUCHE | Plaine.COUCHE_TUYAUX  ## 128 : la machine, 256 : les abris.
const SPRINT := 1.75  ## Fois plus vite au sol.
const NORMA := 1.6  ## Dégâts de tous les ennemis, d'un seul bouton.
const SOUFFLE := 6.0  ## Secondes de sprint, au départ.
const ELAN_PIQUE := 0.13  ## Il se ramasse en l'air avant de plonger : sans ça, le geste ne se voit pas.
const GRAVITE_SAUT := 24.0
const COUP := 0.34  ## Durée d'un coup ordinaire.
const ROULADE := 0.55  ## Durée, en secondes.
const ROULADE_ABRI := 0.42  ## Pendant ce temps-là, rien ne le touche ; la fin de la roulade est vulnérable.
const ROULADE_REPOS := 1.5

var monde: Monde
var entree := Vector2.ZERO  ## Joystick, y négatif = vers l'avant de la caméra.
var bouton_frappe := false
var turbo := false  ## Sprint au sol, turbo en vol : le même bouton, qui reste enclenché.
var sprint := 0.0  ## De 0 à 1 : il ne passe pas à fond d'un coup.
var _repos_turbo := 0.0
var endurance := 1.0  ## De 0 à 1. Le sprint la vide ; en vol, le turbo ne coûte rien.
var essouffle := false  ## À sec : il doit reprendre son souffle avant de resprinter.
var douleur := 0.0  ## De 0 à 1 : les bords de l'écran rougissent.
var tonus := 0.0  ## Jus de mollet : secondes de sprint gratuit qui restent.
var _souffle := 0.0  ## Temps depuis la dernière foulée de sprint.
var _depart := Vector3.ZERO
var _decalage := Vector3.ZERO
var veut_sauter := false
var saut_tenu := false
var acro := Acrobaties.new()
var grimpe := Grimpe.new()
var envol := Envol.new()
var carton := Cachette.new()
var nage := Nage.new()
var fardeau := Fardeau.new()
var aura := Aura.new()
var competences := Competences.new()
var automate: Automate  ## Le corps articulé, dessiné à la place de l'ancien selon le réglage.
var _depart_chute := 0.0  ## Hauteur d'où il a commencé à s'écraser.
var vie := VIE_MAX
var charge := 0.0
var sieste := 0.0  ## Au-dessus de zéro, il est en panne ou se remonte : il ne fait rien, et tout le monde l'oublie.
var panne := Panne.new()
var repit := 0.0  ## Au réveil, rien ne le blesse pendant un instant.
var fige := false  ## Vrai dans le menu et à la fin : il attend, l'air content.

var gisant := 0.0  ## À 1, il est couché sur le dos, la tête derrière lui : dans les films seulement.

var _cap := 0.0
var _pas := 0.0
var _appui := 0.0
var _frappe := -1.0
var _duree := 0.36
var _puissante := false
var _touche := false
var fauche_sens := 0  ## Doigt glissé de côté sur CASSER : -1 vers la gauche, 1 vers la droite, 0 = coup vertical.
var _fauche := 0  ## Sens du coup en cours.
var _fauchables := -1
var _verticaux := 0  ## Coups portés sans avoir jamais fauché : au bout de quelques-uns, on lui souffle l'idée.
var _trait := Balayage.new()
var _gauche := false
var _ecrase := false
var _pique := 0.0  ## Temps depuis le début du plongeon.
var _salte := false  ## Assez haut pour un tour complet pendant le plongeon.
var _plante := -1.0  ## Temps depuis qu'il s'est planté dans le sol, -1 sinon.
var _plante_duree := 0.75
var _au_sol := true
var _sans_coup := 99.0
var _arme_actuelle := -1
var _arme_vue := -1  ## Celle qu'on voit dans sa main : la même, sauf pendant un essayage.
var rouleau_coups := 0  ## Coups restants du rouleau jetable de la ville grise.
var _arme_avant := 0
var interdit := false  ## Dans un défi : plus le droit de taper (soulever et jeter reste permis).
var sobre := false  ## Dans un défi où les coups sont comptés : ni pouvoirs, ni aura du sprint.
var increvable := false  ## Dans un défi, il est secoué mais ne tombe jamais en panne.
var protege := false  ## Pendant qu'on regarde un étage tomber : rien ne lui arrive.
var _derniere_debloquee := -1
var _tassement := 0.0
var pouvoirs := Pouvoirs.new()
var planche := Planche.new()
var carrure := Carrure.new()
var _pouvoir := -1  ## Pouvoir en cours, -1 sinon.
var _pt := 0.0
var _coup_pt := 0
var _plongeon := false
var _etourdi := 0.0
var aspiration := Vector3.ZERO  ## Poussée de la trompe, remise à zéro à chaque pas.
var porte: Piece  ## Pièce de machine tenue à bout de bras.
var _arrachage := 0.0
var _zone_t := 0.0  ## Temps pendant lequel la zone du coup donné reste au sol.
var _zone := {}
var _depart_boule := Vector3.ZERO
var roulade_repos := 0.0  ## Temps avant de pouvoir rouler à nouveau.
var _roule := -1.0  ## Temps écoulé dans la roulade, -1 sinon.
var _roule_dir := Vector3.FORWARD
var _esquive := false
var a_couvert := false  ## Accroupi derrière un abri.
var _accroupi := 0.0
var _a_arracher: Machine.Partie
var _bouscule := 0.0

var _modele := Node3D.new()
var _casque := MeshInstance3D.new()
var _chausses: Array[MeshInstance3D] = []  ## Gauche, droite, puis leurs bouts, qui suivent les orteils.
var _gab := {}
var _gonfle: Tween
var _grosseur := 1.0
var _grandit: Tween
var _epaules := 0.0
var mains_vides := false  ## Personne ne lui a encore donné d'arme.
var _prise := Node3D.new()


func _ready() -> void:
	collision_layer = 4
	floor_max_angle = deg_to_rad(68)  # Il remonte tout seul des tranchées qu'il creuse.
	floor_snap_length = 0.4
	collision_mask = MASQUE
	var f := CollisionShape3D.new()
	var c := CapsuleShape3D.new()
	c.radius = 0.55
	c.height = 1.9
	f.shape = c
	f.position.y = 0.95
	add_child(f)
	add_child(_modele)
	for k in 4:
		_chausses.append(MeshInstance3D.new())
	_gab = carrure.gabarit()
	_sculpte(_gab)
	planche.h = self
	acro.h = self
	grimpe.h = self
	envol.h = self
	carton.h = self
	add_child(carton)
	nage.h = self
	fardeau.h = self
	aura.h = self
	panne.h = self
	competences.h = self
	pouvoirs.competences = competences
	add_child(aura)
	_modele.add_child(planche)
	_modele.add_child(_trait)
	automate = Automate.new(self)
	_modele.add_child(automate)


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
			Modeles.ajoute(f, "enclume", Transform3D(Basis(Vector3.BACK, PI), Vector3(0, -1.2, 0)))  # La tête en bas : la table cogne.
		Puissance.Arme.ROULEAU:
			f.cylindre(0.07, 0.07, 1.7, Vector3(0, -0.45, 0), Color(0.95, 0.95, 0.98))
			f.cylindre(0.1, 0.1, 0.5, Vector3(0, 0.1, 0), Color(0.2, 0.18, 0.3))
			f.boite(Vector3(0.09, 0.09, 0.95), Vector3(0, -1.3, -0.4), fer)
			f.boite(Vector3(0.09, 0.5, 0.09), Vector3(0, -1.5, -0.86), fer)
			for k in 6:  # Il goutte encore de toutes les couleurs.
				f.cylindre(0.36, 0.36, 0.27, Vector3(0, -1.72, -0.67 + k * 0.27), Color.from_hsv(k / 6.0, 0.75, 1.0), Vector3(PI / 2, 0, 0), 10)
		Puissance.Arme.CAMIONNETTE:
			f.cylindre(0.1, 0.1, 2.4, Vector3(0, -0.8, 0), fer)
			Modeles.ajoute(f, "camionnette", Transform3D(Basis(), Vector3(0, -3.4, 0)))
	return f.maillage()


func change_niveau(n: int) -> void:
	var e := Puissance.echelle(n)
	if _grandit:
		_grandit.kill()
	_grandit = create_tween().set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	_grandit.tween_property(_modele, "scale", Vector3.ONE * e, 0.8).from(Vector3.ONE * e * (1.35 if Puissance.grand_niveau(n) else 1.15))
	_grosseur = Puissance.poings(n)
	sculpte()
	var neuve := Puissance.arme(n)
	if neuve != _derniere_debloquee:  # Sinon, on respecte l'arme choisie dans la fiche.
		_derniere_debloquee = neuve
		equipe(neuve)


## Un rouleau jetable : il repeint quelques fois, puis il rend l'arme d'avant.
func prend_rouleau(coups: int) -> void:
	if rouleau_coups <= 0 and _arme_actuelle != Puissance.Arme.ROULEAU:
		_arme_avant = _arme_actuelle
	rouleau_coups += coups
	equipe(Puissance.Arme.ROULEAU)


func _use_rouleau() -> void:
	if rouleau_coups <= 0:
		return
	rouleau_coups -= 1
	if rouleau_coups == 0 and monde.niveau < Puissance.deblocage(Puissance.Arme.ROULEAU):
		monde.message.emit("Rouleau à sec. Il en faut un autre.")
		equipe(_arme_avant as Puissance.Arme)


## Prend une arme déjà débloquée. Les anciennes restent bonnes : leur force suit le niveau.
func equipe(a: Puissance.Arme) -> void:
	if a == _arme_actuelle:
		return
	_arme_actuelle = a
	_montre_arme(a)


func _montre_arme(a: int) -> void:
	if a == _arme_vue:
		return
	_arme_vue = a
	for x in _prise.get_children():
		x.queue_free()
	if a >= 0 and a != Puissance.Arme.POINGS:
		var m := MeshInstance3D.new()
		m.mesh = maillage_arme(a)
		_prise.add_child(m)
		m.scale = Vector3.ONE * 0.1
		_anime(m).tween_property(m, "scale", Vector3.ONE, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## Continue même en pause : la fiche du héros montre le résultat tout de suite.
func _anime(n: Node) -> Tween:
	var tw := n.create_tween()
	tw.set_pause_mode(Tween.TWEEN_PAUSE_PROCESS)
	return tw


## Met sur lui ce qu'il porte vraiment.
func habille() -> void:
	essaie(_arme_actuelle, carrure.tete, carrure.pieds)


## Montre une tenue sans la lui donner : seul ce qui change bouge.
func essaie(arme: int, tete: int, pieds: int) -> void:
	_montre_arme(arme)
	var avant: Array[Mesh] = [_casque.mesh]
	for n in _chausses:
		avant.append(n.mesh)
	_casque.mesh = Carrure.maillage_objet(tete) if tete >= 0 else null
	for k in 4:
		_chausses[k].mesh = Carrure.maillage_objet(pieds, "pied" if k < 2 else "bout") if pieds >= 0 else null
	var tout: Array[MeshInstance3D] = [_casque]
	tout.append_array(_chausses)
	for k in tout.size():
		var n := tout[k]
		if n.mesh and n.mesh != avant[k]:
			_anime(n).tween_property(n, "scale", Vector3.ONE, 0.4).from(Vector3.ONE * 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## Passe en douceur (enfin, en gonflant) au corps que demandent les caractéristiques.
func sculpte() -> void:
	var de := _gab.duplicate()
	var vers := carrure.gabarit()
	if _gonfle:
		_gonfle.kill()
	_gonfle = _anime(self)
	_gonfle.tween_method(func(t: float) -> void:
		for k: String in vers:
			_gab[k] = lerp(de[k], vers[k], t)
		_sculpte(_gab), 0.0, 1.0, 0.7).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


## Le corps lit ces mesures lui-même (automate.gd) ; ici, on note seulement de combien les épaules ont monté.
func _sculpte(g: Dictionary) -> void:
	_epaules = 0.66 * (g.torse.y - 1.0) + HANCHE * (g.jambe - 1.0)


## Force d'un coup : le niveau, les gros bras, puis l'arme en main.
func degats(n: int, avec_arme := false) -> float:
	var d: float = Puissance.degats(n) * carrure.degats()
	if avec_arme:
		d *= Carrure.ARMES[_arme_actuelle].d * (Carrure.FORCE_FINALE if carnage(n) else 1.0)
	return d


func rayon(n: int, avec_arme := false) -> float:
	var r: float = Puissance.rayon(n) * carrure.portee()
	return r * (Carrure.ARMES[_arme_actuelle].r * (1.15 if carnage(n) else 1.0) if avec_arme else 1.0)


## Ce que vaut une tenue, en chiffres, avec son niveau, ses muscles et ses compétences du moment.
func bilan(arme: int, tete: int, pieds: int) -> Dictionary:
	var vrai := [_arme_actuelle, carrure.tete, carrure.pieds]
	_arme_actuelle = arme
	carrure.tete = tete
	carrure.pieds = pieds
	var n := monde.niveau
	var saut := elan_saut()
	var coup := _portee(n, false)
	var b := {
		"degats": degats(n, true) * 10.0,
		"cadence": carrure.cadence() * float(Carrure.ARMES[arme].v) / COUP,
		"portee": 0.7 + coup.rayon * (1.6 if coup.pas == 0 else 1.6 + coup.pas * 0.9),
		"largeur": coup.rayon * 2.0,
		"couleur": 1.0 if arme == Puissance.Arme.ROULEAU else 0.0,
		"encaisse": carrure.protection(),
		"charge": CHARGE_MAX / _vitesse_charge(),
		"pouvoirs": carrure.objet(Carrure.Objets.CUVE),
		"saut": saut * saut / (2.0 * GRAVITE_SAUT),
		"allure": _allure_sol() * 3.6,
		"chute": rayon(n) * 1.6 * carrure.objet(Carrure.Objets.BOTTES),
	}
	_arme_actuelle = vrai[0]
	carrure.tete = vrai[1]
	carrure.pieds = vrai[2]
	return b


## La Force affichée au joueur : son niveau et ses points de Force, sans l'arme.
func force(n: int) -> int:
	return roundi(degats(n) * 10.0)


## Prévient quand il devient assez fort pour faucher une nouvelle matière d'un coup.
func _suit_force(n: int) -> void:
	var k := Puissance.fauchables(force(n))
	if _fauchables >= 0 and k > _fauchables and not fige:
		monde.message.emit("Il fauche %s d'un coup !" % Puissance.MATIERES[k - 1])
	_fauchables = k


## Force de la fin ET une arme en main.
func carnage(n: int) -> bool:
	return n >= Puissance.deblocage(Puissance.Arme.POINGS) and _arme_actuelle != Puissance.Arme.POINGS


func avant() -> Vector3:
	return Vector3(-sin(_cap), 0, -cos(_cap))


func tourne_vers(d: Vector3) -> void:
	_cap = atan2(-d.x, -d.z)


## Pour une mise en scène : il est posé là d'un coup, debout ou couché, et la physique ne le touche plus.
func met_en_scene(p: Vector3, cap: float, couche := false) -> void:
	set_physics_process(false)
	position = p
	_depart = p
	velocity = Vector3.ZERO
	_au_sol = true
	gisant = 1.0 if couche else 0.0
	_cap = cap
	_modele.rotation = Vector3(PI / 2 * gisant, cap, 0)
	_modele.position = Vector3.UP * 0.42 * gisant
	_decalage = Vector3.ZERO


## Fin de la mise en scène : tout lui revient.
func rend_au_jeu() -> void:
	gisant = 0.0
	_modele.rotation.x = 0.0
	_modele.position = Vector3.ZERO
	automate.eteint = false
	automate.tour_cle = 0.0
	automate.humeur = 0.0
	automate.geste = Callable()
	for k in 2:
		automate.montre_bras(k, true)
	set_physics_process(true)


## Où les ennemis visent : plus bas quand il est accroupi.
func hauteur_visee() -> float:
	return 0.6 if a_couvert or nage.actif else 1.1


## Derrière un abri, il se baisse tout seul dès qu'il s'arrête et que des ennemis sont là.
func _cherche_abri(dt: float) -> void:
	_accroupi = move_toward(_accroupi, 1.0 if a_couvert else 0.0, dt * 6.0)
	if Engine.get_physics_frames() % 6:
		return
	a_couvert = false
	if planche.active or nage.actif or fige or sieste > 0.0 or _pouvoir >= 0 or charge > 0.0 or _frappe >= 0.0 or not _au_sol or entree.length() > 0.3:
		return
	var danger := not monde.attaques.en_cours.is_empty()
	for e in monde.ennemis:
		danger = danger or (not e.vole and e.position.distance_to(position) < 32.0)
	if danger:
		for o in monde.objets:
			if o.abri and not o._parti and o.position.distance_to(position) < o.rayon + 1.3:
				a_couvert = true
				return


func _vitesse_charge() -> float:
	return 1.1 * carrure.objet(Carrure.Objets.CONE) * carrure.cadence() * competences.vaut(Competences.S.ELAN)


func _allure_sol() -> float:
	return (7.0 + 0.35 * Puissance.cran(monde.niveau)) * carrure.allure()


func elan_saut() -> float:
	return (10.0 + 0.5 * Puissance.cran(monde.niveau)) * carrure.objet(Carrure.Objets.CHAUSSONS) * carrure.detente()


## Plongeon : de 1 (petit saut) à 3 (une quinzaine de mètres de chute).
func plongeon() -> float:
	if not acro.sait(Acrobaties.A.PLONGEON):
		return 1.0
	var vaut := competences.vaut(Competences.S.PLONGEON)
	return clampf(1.0 + (_depart_chute - monde.sol_sous(position) - 3.5) / 6.0 * vaut, 1.0, 1.0 + 2.0 * vaut)


func repos_roulade() -> float:
	return ROULADE_REPOS / carrure.cadence() * competences.vaut(Competences.S.ECLAIR)


## Esquive : il part en boule dans la direction du manche, ou droit devant lui.
func roule() -> bool:
	if fige or sieste > 0.0 or planche.active or nage.actif or roulade_repos > 0.0 or _roule >= 0.0 or _pouvoir >= 0 or _arrachage > 0.0 or _bouscule > 0.0 or not _au_sol or fardeau.occupe():
		return false
	_roule_dir = avant()
	if entree.length() > 0.12:
		_roule_dir = Vector3(entree.x, 0, entree.y).normalized().rotated(Vector3.UP, monde.camera.lacet)
	lache_piece()
	_roule = 0.0
	roulade_repos = ROULADE + repos_roulade()
	_esquive = false
	charge = 0.0
	_frappe = -1.0
	_appui = -99.0 if bouton_frappe else 0.0  # Un coup en préparation est annulé.
	Jeu.son("vent", 0.0, 0.7)
	Jeu.vibre(25)
	monde.destruction.poussiere(position + Vector3.UP * 0.2, 0.8, Color(0.85, 0.78, 0.62))
	return true


func intouchable() -> bool:
	return protege or _pouvoir >= 0 or envol.meteore >= 0.0 or fardeau._effort >= 0.0 or (_roule >= 0.0 and _roule < ROULADE_ABRI)


## Une attaque qui aurait dû faire mal : on le dit une fois par roulade.
func _annonce_esquive() -> void:
	if _roule >= 0.0 and not _esquive:
		_esquive = true
		monde.destruction.texte(position + Vector3.UP * 3.0, "ESQUIVÉ !", Color(0.6, 0.95, 1.0), 1.3)
		Jeu.son("ting", -4.0, 1.3)


## Face à NORMA, son niveau ne le protège pas : seuls les points de Résistance et la casserole comptent.
## Un seul coup ne met jamais K.-O. un héros en pleine forme.
func blesse(d: float, de_norma := true) -> void:
	if fige or sieste > 0.0 or repit > 0.0 or carton.actif:  # Une balle perdue ne le trahit pas.
		return
	if nage.plonge and de_norma:  # Sous l'eau, plus rien de NORMA ne l'atteint.
		return
	if intouchable():
		_annonce_esquive()
		return
	_sans_coup = 0.0
	var perdu := (d * NORMA if de_norma else d / (1.0 + 0.45 * (Puissance.cran(monde.niveau) - 1.0))) / carrure.protection()
	perdu = minf(perdu, VIE_MAX * 0.85)
	vie = maxf(1.0, vie - perdu) if increvable else vie - perdu
	douleur = minf(1.0, douleur + perdu / 30.0)
	if vie <= 0.0:
		vie = 0.0
		sieste = Panne.FIN
		panne.commence()
		_roule = -1.0
		_range_planche()
		lache_piece()
		charge = 0.0
		_frappe = -1.0
		_ecrase = false
		_plongeon = false
		_pouvoir = -1
		envol.arrete()
		nage.arrete()
		grimpe.lache()


## Un choc l'envoie valser : il ne contrôle plus grand-chose pendant un instant.
func projette(elan: Vector3) -> void:
	if intouchable():
		return
	if _arrachage > 0.0 or envol.vole or fardeau.occupe():  # Quand il tire sur quelque chose, rien ne le fait lâcher.
		return
	velocity = elan / carrure.aplomb()
	_bouscule = 0.55 / sqrt(carrure.aplomb())
	_roule = -1.0
	charge = 0.0


## Bouton PLANCHE : il saute dessus ou en descend, n'importe où : en courant, en roulade, en chute ou en plein vol.
func monte_descend() -> void:
	if planche.active:
		_range_planche()
	elif not planche.verrouillee and not fige and sieste <= 0.0 and _pouvoir < 0 and _arrachage <= 0.0 and not _ecrase and not fardeau.occupe():
		envol.arrete()
		nage.arrete()
		grimpe.lache()
		_roule = -1.0
		_bouscule = 0.0
		lache_piece()
		charge = 0.0
		planche.monte()


func _range_planche() -> void:
	if planche.active:
		planche.descend()


func lache_piece() -> void:
	_arrachage = 0.0
	if porte:
		porte.part(Vector3.UP * 4.0, false)
		porte = null


## Ce que fera le prochain appui sur le gros bouton.
func geste() -> String:
	if fardeau.tient():
		return "JETER"
	if envol.vole:
		return "PIQUER"
	if porte:
		return "LANCER"
	if _arrachage > 0.0 or (not planche.active and monde.machine and monde.machine.a_arracher(position)):
		return "ARRACHER"
	return "CASSER"


func _commence_arrachage() -> bool:
	if planche.active or porte or _arrachage > 0.0 or monde.machine == null:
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
		var d := (monde.visee.point() if monde.visee.active else m.position) - position
		d.y = 0
		if d.length() < 26.0 and (monde.visee.active or d.normalized().dot(dir) > 0.1):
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


## Bouton SPRINT / TURBO. Se coupe tout seul après une seconde sans bouger.
func bascule_turbo() -> void:
	if essouffle and not envol.vole:
		monde.destruction.texte(position + Vector3.UP * 3.2, "PFFF…", Color(0.75, 0.85, 1.0), 1.0)
		return
	turbo = not turbo and not fige and sieste <= 0.0 and not planche.active
	_repos_turbo = 0.0
	if not turbo:
		return
	Jeu.vibre(35)
	Jeu.son("vent", 0.0, 0.9)
	if envol.vole:
		envol.allume_turbo()
	elif is_on_floor():
		monde.destruction.poussiere(position + Vector3.UP * 0.3 - avant() * 0.8, 1.5, Color(0.88, 0.82, 0.7))


## Combien de secondes de sprint d'affilée : les points de Vitesse et le rang du sprint l'allongent.
func duree_sprint() -> float:
	return SOUFFLE * (1.0 + 0.04 * carrure.stats[Carrure.C.VITESSE]) * [1.0, 1.0, 1.5, 2.0][competences.rang(Competences.S.FULGURANT)]


func _respire(dt: float, court: bool) -> void:
	tonus = maxf(0.0, tonus - dt)
	if court and tonus <= 0.0:
		_souffle = 0.0
		endurance = maxf(0.0, endurance - dt / duree_sprint())
		if endurance <= 0.0:
			essouffle = true
			turbo = false
			Jeu.vibre(30)
			monde.destruction.texte(position + Vector3.UP * 3.2, ["PFFF… PFFF…", "MOI… PAUSE…", "POINT DE CÔTÉ !"].pick_random(), Color(0.75, 0.85, 1.0), 1.2)
		return
	_souffle += dt
	if _souffle > 0.7:
		endurance = minf(1.0, endurance + dt / 3.5)
	if endurance >= 0.35:
		essouffle = false


func _tient_turbo(dt: float) -> void:
	var bouge := entree.length() > 0.3 or (envol.vole and (saut_tenu or envol.descend)) or (nage.actif and (saut_tenu or nage.descend))
	_repos_turbo = 0.0 if bouge else _repos_turbo + dt
	if fige or sieste > 0.0 or planche.active or _repos_turbo > 1.0:
		turbo = false
	var court := turbo and not envol.vole and entree.length() > 0.5 and charge <= 0.0 and _arrachage <= 0.0
	sprint = move_toward(sprint, 1.0 if court else 0.0, dt * (2.2 if court else 4.0))
	_respire(dt, court)
	if sprint > 0.7 and is_on_floor() and Engine.get_physics_frames() % 9 == 0:
		monde.destruction.poussiere(position + Vector3.UP * 0.2 - avant() * 0.7, 0.7, Color(0.88, 0.82, 0.7))


## Où le dessiner : entre les deux derniers pas de physique. Sans ça, l'image saute dès que l'écran
## et la physique se décalent, et ça se voit d'autant plus qu'il va vite.
func vue() -> Vector3:
	if _depart.distance_squared_to(position) > 64.0:  # Il vient d'être déplacé d'un coup.
		return position
	return _depart.lerp(position, clampf(Engine.get_physics_interpolation_fraction(), 0.0, 1.0))


func _physics_process(dt: float) -> void:
	_depart = position
	var n := monde.niveau
	var cran := Puissance.cran(n)
	monde.visee.suit()
	_cherche_abri(dt)
	_montre_zones(n, dt)
	if Engine.get_physics_frames() % 20 == 0:
		_suit_force(n)
	_sans_coup += dt
	repit = maxf(0.0, repit - dt)
	douleur = maxf(0.0, douleur - dt * 1.6)
	roulade_repos = maxf(0.0, roulade_repos - dt)
	if sieste > 0.0:
		if not panne.active():  # Un essai l'a endormi à la main.
			sieste = maxf(0.0, sieste - dt)
		panne.avance(dt)
		if panne.r >= 0.0:
			vie = VIE_MAX
			if panne.remontee():
				panne.arrete()
				repit = Reprises.REPIT
		elif panne.finie() and (fige or monde.fini):  # Une scène a commencé entre-temps : elle le garde où il est.
			panne.remonte()
	elif _sans_coup > 4.0 / sqrt(carrure.aplomb()):
		vie = minf(VIE_MAX, vie + dt * 15.0 * carrure.aplomb())
	var libre := not fige and sieste <= 0.0
	carton.avance(dt)
	_tient_turbo(dt)
	aura.avance(dt)
	if planche.active:
		if _bouscule > 0.0:
			_bouscule -= dt
		acro.arrete()
		grimpe.lache()
		planche.pilote(dt, libre)
		aspiration = Vector3.ZERO
		_au_sol = true  # Pas d'écrasement au sol depuis la planche.
		veut_sauter = false
		_gere_frappe(dt, libre, n)
		return
	fardeau.avance(dt)
	if nage.avance(dt, libre):
		_gere_frappe(dt, libre, n)
		return
	if envol.avance(dt, libre):
		aspiration = Vector3.ZERO
		veut_sauter = false
		_au_sol = false
		var d_ici := position
		move_and_slide()
		position = monde.borne_vol(d_ici, position)
		envol.fin_du_pas()
		_gere_frappe(dt, envol.meteore < 0.0, n)
		return
	if grimpe.avance(dt, libre):
		aspiration = Vector3.ZERO
		_au_sol = false
		_gere_frappe(dt, true, n)
		return
	var dir := Vector3.ZERO
	if libre and entree.length() > 0.12:
		var v := entree.limit_length(1.0)
		dir = Vector3(v.x, 0, v.y).rotated(Vector3.UP, monde.camera.lacet)
		_cap = lerp_angle(_cap, atan2(-dir.x, -dir.z), minf(1.0, dt * 12.0))
	var vit := dir * _allure_sol() * lerpf(1.0, SPRINT * competences.vaut(Competences.S.FULGURANT), sprint) * (0.55 if charge > 0.0 else (0.8 if porte or fardeau.tient() else 1.0)) * (0.0 if _arrachage > 0.0 or fardeau._effort >= 0.0 else 1.0) * nage.patauge() * (Cachette.LENT if carton.actif else 1.0) + aspiration
	aspiration = Vector3.ZERO
	if monde.visee.active and libre and _pouvoir < 0 and monde.visee.point().distance_to(position) < 11.0:
		var face := monde.visee.point() - position  # Verrouillé : il tourne autour sans quitter la pièce des yeux.
		if Vector2(face.x, face.z).length() > 0.4:
			_cap = lerp_angle(_cap, atan2(-face.x, -face.z), minf(1.0, dt * 14.0))
	_bouscule -= dt
	if _plante >= 0.0 and _plante < 0.16:  # Les deux pieds dans le sol, le temps de s'en extraire.
		vit *= 0.2
	var reprise := 9.0 if _bouscule > 0.0 else 60.0
	velocity.x = move_toward(velocity.x, vit.x, dt * reprise)
	velocity.z = move_toward(velocity.z, vit.z, dt * reprise)
	if _ecrase:
		_pique += dt
	if _ecrase and _pique < ELAN_PIQUE:
		velocity.y = 3.0
	else:
		velocity.y -= (70.0 if _ecrase or _plongeon else GRAVITE_SAUT) * dt
	if _pouvoir == Pouvoirs.P.BOULE:
		velocity.x = avant().x * (30.0 + cran)
		velocity.z = avant().z * (30.0 + cran)
	elif _pouvoir == Pouvoirs.P.PLAT and not _plongeon and velocity.y < 1.0 and _pt > 0.2:
		_plongeon = true
	if _roule >= 0.0:
		_roule += dt
		var vif := (15.0 + 0.6 * cran) * sqrt(carrure.allure()) * competences.vaut(Competences.S.GRANDE) * lerpf(1.0, 0.45, smoothstep(0.55, 1.0, _roule / ROULADE))
		velocity.x = _roule_dir.x * vif
		velocity.z = _roule_dir.z * vif
		_cap = atan2(-_roule_dir.x, -_roule_dir.z)
		if _roule >= ROULADE:
			_roule = -1.0
			_tassement = 0.2
	if veut_sauter and libre and _roule < 0.0:
		if is_on_floor():
			velocity.y = elan_saut()
			Jeu.son("saut", -4.0)
			_tassement = -0.25
		else:
			acro.saute()
	veut_sauter = false
	acro.avance(dt, libre)
	var avant_ := position
	move_and_slide()
	position = monde.borne(avant_, position)
	var fond := monde.hauteur(position.x, position.z)
	if position.y < fond - 0.8 and not Montagne.dedans(position):  # Jamais sous le terrain, quoi qu'il arrive.
		position.y = fond + 0.1
		velocity.y = 0.0
	if is_on_floor() and not _au_sol:
		_tassement = 0.35
		if _plongeon:
			_plongeon = false
			_pouvoir = -1
			_plat(n)
		elif _ecrase:
			_ecrase = false
			_atterrit(n)
			_se_plante(0.75)
	_au_sol = is_on_floor()
	_gere_pouvoir(dt, n)
	_gere_frappe(dt, libre and _pouvoir < 0 and _roule < 0.0, n)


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
	if fardeau.occupe():
		if bouton_frappe and _appui == 0.0:
			fardeau.jette()
		_appui = -99.0 if bouton_frappe else 0.0
		return
	if interdit and _frappe < 0.0:
		_appui = -99.0 if bouton_frappe else 0.0
		charge = 0.0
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
			_depart_chute = position.y
			_pique = 0.0
			_salte = position.y - monde.sol_sous(position) > 1.6
			acro._salto = -1.0
			_appui = -99.0  # Ce geste-là ne sert qu'à s'écraser au sol.
		if _appui >= 0.0:
			_appui += dt
			if _appui > 0.3 and _frappe < 0.0:
				charge = minf(CHARGE_MAX, charge + dt * _vitesse_charge())
		else:
			_appui += dt
	else:
		if _appui > 0.0 and (_frappe < 0.0 or _frappe > _duree * 0.75):
			_puissante = charge > 0.45
			_fauche = fauche_sens
			_frappe = 0.0
			_touche = false
			_gauche = not _gauche
			_duree = (0.5 if _puissante else COUP) / (carrure.cadence() * float(Carrure.ARMES[_arme_actuelle].v))
			_vise()
			if _fauche:
				_duree *= 1.15
				_trait.part(_fauche, _portee(n, _puissante, true).rayon / _modele.scale.x, _duree)
			Jeu.son("vent", -4.0, 1.3 - 0.05 * Puissance.cran(n))
		charge = 0.0
		_appui = 0.0
	if _frappe >= 0.0:
		_frappe += dt
		if not _touche and _frappe > _duree * 0.45:
			_touche = true
			monde.couleur = _arme_actuelle == Puissance.Arme.ROULEAU
			_impact(n)
			monde.couleur = false
		if _frappe > _duree:
			_frappe = -1.0


## Petit coup de pouce au doigt : il se tourne vers l'ennemi proche qui est à peu près devant.
func _vise() -> void:
	if monde.visee.active:
		var v := monde.visee.point() - position
		v.y = 0
		var l := v.length()
		# Sur la planche, un coup ne la retourne pas : il faut déjà foncer à peu près vers la pièce.
		if l < 11.0 and l > 0.1 and (not planche.active or v.normalized().dot(avant()) > 0.35):
			tourne_vers(v)
			var ecart: float = l - (monde.visee.piece.rayon if monde.visee.piece else 0.5) - rayon(monde.niveau, true)
			if ecart > 0.6 and ecart < 4.0 and _au_sol and not planche.active:  # Un petit bond pour arriver à portée.
				velocity += v / l * (4.0 + ecart * 3.0)
			return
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


## Ce que touche un coup donné d'ici : la sphère, puis les pas de l'onde de choc.
func _portee(n: int, puissante: bool, fauche := false) -> Dictionary:
	var r := rayon(n, true) * (1.5 if puissante else 1.0)
	if fauche:
		return {"fauche": true, "centre": position + Vector3.UP * 0.8, "rayon": 1.6 + r * 1.65, "cap": _cap}
	var pas: int = (Puissance.ondes(n) + int(competences.vaut(Competences.S.ONDE, 0.0)) + (int(Carrure.ARMES[_arme_actuelle].o) if Puissance.cran(n) >= 5.0 else 0) + (2 if carnage(n) else 0)) * (2 if puissante else 1)
	return {"centre": position + Vector3.UP * (0.5 + r * 0.65) + avant() * (0.7 + r * 0.6), "rayon": r, "pas": pas, "cap": _cap, "ultime": puissante and n >= Puissance.ULTIME, "ici": position}


func _rayon_chute(n: int) -> float:
	return rayon(n) * 1.6 * carrure.objet(Carrure.Objets.BOTTES) * (0.55 + 0.45 * plongeon())


## Rayon total d'un choc au sol, ondes comprises.
func _etendue(n: int, r: float, large: float) -> float:
	var pas := roundi(Puissance.cran(n)) - 6
	return r if Puissance.cran(n) < 7.0 else maxf(r, r * 0.5 + (pas * 0.9 + 1.0) * large)


## Montre au sol, en bleu, ce que l'attaque en cours va toucher.
func _montre_zones(n: int, dt: float) -> void:
	var z := monde.zones
	var bleu := Zones.HEROS
	_zone_t -= dt
	if charge > 0.0:
		var plein := charge >= 0.99 and int(Time.get_ticks_msec() / 110.0) % 2 == 0
		_zone_du_coup(_portee(n, charge > 0.45, fauche_sens != 0), bleu.lightened(0.35) if plein else bleu, charge)
	elif _zone_t > 0.0:
		_zone_du_coup(_zone, bleu, 1.0)
	if _ecrase and envol.meteore < 0.0:
		var r := _rayon_chute(n)
		z.disque("chute", position, _etendue(n, r, rayon(n) * 0.7), bleu, 1.0, r, monde.sol_sous(position) + 0.6)
	match _pouvoir:
		Pouvoirs.P.ROT:
			if _pt < 0.6:
				var r := rayon(n) * competences.vaut(Competences.S.ROT)
				var loin := 0.8 + r * 0.7
				var pas := 3 + int(Puissance.cran(n) / 2.0)
				z.couloir("rot", position, _cap, loin + r * 1.15 * (0.9 * pas + 1.0), r * 1.2, bleu, _pt / 0.35, 0.0, position.y + 0.9 + r * 0.4)
		Pouvoirs.P.BOULE:
			var r := rayon(n)
			z.couloir("boule", _depart_boule, _cap, (30.0 + Puissance.cran(n)) * _duree_boule() + 0.8 + r * 1.45, r * 0.95, bleu, _pt / _duree_boule(), 0.0, _depart_boule.y + 0.4 + r * 0.6)
		Pouvoirs.P.TOUPIE:
			z.disque("toupie", position, _rayon_toupie(n), bleu, 1.0, _rayon_toupie(n), position.y + 0.5 + rayon(n) * 0.6)
		Pouvoirs.P.PLAT:
			var r := rayon(n) * 1.9 * competences.vaut(Competences.S.PLAT)
			z.disque("plat", position, _etendue(n, r, rayon(n) * 0.75), bleu, 1.0 if _plongeon else _pt * 0.8, r, monde.sol_sous(position) + r * 0.4)


func _zone_du_coup(p: Dictionary, coul: Color, part: float) -> void:
	var r: float = p.rayon
	if p.has("fauche"):
		monde.zones.secteur("coup", p.centre, p.cap, DEMI_FAUCHE, r, coul, part)
		return
	if p.ultime:  # La tranchée.
		monde.zones.couloir("coup", p.ici, p.cap, 1.5 + (Puissance.PAS_TRANCHEE * 0.9 + 1.0) * r * 0.82, r * 0.82, coul, part, 0.0, p.centre.y)
	elif p.pas > 0:
		monde.zones.couloir("coup", p.ici, p.cap, 0.7 + r * 0.6 + (p.pas * 0.9 + 1.0) * r, r, coul, part, 0.0, p.centre.y)
	else:
		monde.zones.disque("coup", p.centre, r, coul, part)


func _impact(n: int) -> void:
	var cran := Puissance.cran(n)
	var f := 1.5 if _puissante else 1.0
	if _fauche:
		_impact_fauche(n)
		return
	_zone = _portee(n, _puissante)
	_zone_t = 0.22
	var r: float = _zone.rayon
	var deg := degats(n, true) * (2.4 if _puissante else 1.0)
	var imp: float = (Puissance.impulsion(n) * carrure.elan()) * f
	var a := avant()
	var c: Vector3 = _zone.centre
	var touches := monde.frappe_zone(c, r, deg, a * imp)
	a_cogne.emit(touches)
	var pas: int = _zone.pas
	if pas > 0 and not (n >= Puissance.ULTIME and _puissante):
		monde.destruction.onde(c, a, pas, r, deg * 0.8, imp)
	if touches > 0:
		_recharge(2.0 if _puissante else 1.0)
		_verticaux += 1
		if _verticaux == 6:
			monde.message.emit("Glisse de côté sur CASSER : il fauche !")
	if n >= Puissance.ULTIME and _puissante:
		_coup_ultime(c, a, r, deg, imp)
		return
	if touches > 0:
		Jeu.son("baffe", 0.0, 1.25 - 0.06 * cran)
		Jeu.vibre(20 + int(6 * cran))
		monde.secousse(c, 0.06 + 0.035 * cran * f)
		monde.arret_sur_image(0.03 + 0.006 * cran)
		var mots := ["PAF !", "BONK !", "VLAN !", "SPROTCH !", "BAM !"]
		if cran >= 7.0:
			mots = ["KRAKABOUM !", "BADABOUM !", "PATATRAS !", "OUPS !"]
		monde.destruction.texte(c + Vector3.UP * (1.0 + r * 0.4), mots.pick_random(), Color(1, 0.85, 0.2) if cran < 7.0 else Color(1, 0.45, 0.2), 0.9 + 0.13 * cran)
	elif cran >= 8.0:
		monde.secousse(c, 0.25)


## Coup horizontal : moins fort, mais il balaie tout devant lui et entaille la base des bâtiments.
func _impact_fauche(n: int) -> void:
	var cran := Puissance.cran(n)
	_verticaux = 99
	_zone = _portee(n, _puissante, true)
	_zone_t = 0.22
	var a := avant()
	var cote := Vector3(-a.z, 0, a.x) * _fauche
	var elan: Vector3 = (a * 0.55 + cote * 0.85) * (Puissance.impulsion(n) * carrure.elan()) * (1.5 if _puissante else 1.0) + Vector3.UP * 2.0
	var couches := 1 if cran < 6.0 else 2
	var touches := monde.fauche_zone(_zone.centre, a, _zone.rayon, DEMI_FAUCHE, degats(n, true) * (2.4 if _puissante else 1.0), force(n), couches, elan)
	a_cogne.emit(touches)
	if touches == 0:
		return
	_recharge(2.0 if _puissante else 1.0)
	Jeu.son("baffe", 0.0, 1.05 - 0.05 * cran)
	Jeu.vibre(25 + int(7 * cran))
	monde.secousse(position, 0.08 + 0.04 * cran)
	monde.arret_sur_image(0.04 + 0.006 * cran)
	monde.destruction.texte(_zone.centre + a * _zone.rayon * 0.5 + Vector3.UP * 1.6, ["TCHAC !", "SCHLAK !", "ZWIIIP !", "FAUCHÉ !"].pick_random(), Color(0.6, 0.95, 1.0), 0.9 + 0.12 * cran)


## Fin d'un plongeon ou d'une météorite : il reste fiché dans le sol, puis se relève.
func _se_plante(duree: float) -> void:
	_plante = 0.0
	_plante_duree = duree
	_modele.rotation.x = wrapf(_modele.rotation.x, -PI, PI)


func _atterrit(n: int) -> void:
	var cran := Puissance.cran(n)
	var r := _rayon_chute(n)
	var fort := plongeon()
	var touches := monde.frappe_zone(position + Vector3.UP * 0.6, r, degats(n) * 1.3 * fort, Vector3.UP * (Puissance.impulsion(n) * carrure.elan()) * 0.7)
	a_cogne.emit(touches)
	if touches > 0:
		_recharge(1.0)
	for k in 6:  # En anneau : au milieu, on doit voir le héros planté dans le sol.
		var d := Vector3.FORWARD.rotated(Vector3.UP, (k + 0.5) * TAU / 6)
		monde.destruction.poussiere(position + d * maxf(r * 0.8, 2.6) + Vector3.UP * 0.2, r * 0.3, Color(0.85, 0.78, 0.62))
	monde.secousse(position, 0.15 + 0.05 * cran + 0.3 * (fort - 1.0))
	Jeu.son("boum", -8.0 + cran + 3.0 * (fort - 1.0), 1.4 - 0.05 * cran - 0.15 * (fort - 1.0))
	if fort > 1.4:  # Le sol se fissure autour de lui.
		monde.fissure(position, r)
		monde.arret_sur_image(0.05 * fort)
		monde.destruction.texte(position + Vector3.UP * 3.0, ["SPLOTCH !", "PLAF !", "BOMBE HUMAINE !"].pick_random(), Color(1, 0.7, 0.3), 0.8 + 0.25 * fort)
	Jeu.vibre(40 + int(6 * cran))
	if cran >= 7.0:
		for k in 8:
			var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / 8)
			monde.destruction.onde(position + Vector3.UP * 1.5 + d * r * 0.5, d, roundi(cran) - 6, rayon(n) * 0.7, degats(n) * 0.6, 12.0)


func _recharge(points: float) -> void:
	if pouvoirs.recharge(points * carrure.objet(Carrure.Objets.CUVE)):
		Jeu.son("pret", -4.0)


## Puissance maximale et coup chargé : le sol part avec le reste, et les nuages s'écartent.
func _coup_ultime(c: Vector3, a: Vector3, r: float, deg: float, imp: float) -> void:
	var depart := position + a * 1.5
	monde.destruction.onde(Vector3(depart.x, c.y, depart.z), a, Puissance.PAS_TRANCHEE, r * 0.82, deg * 0.8, imp, true)
	monde.ecarte_nuages(position, a)
	Jeu.son("sol", 4.0)
	Jeu.son("baffe", 2.0, 0.6)
	Jeu.vibre(450)
	monde.secousse(position, 1.1)
	monde.arret_sur_image(0.16)
	monde.destruction.texte(c + Vector3.UP * 4.0, ["OUPS. LE SOL.", "KRAAAKABOUM !", "PARDON LA TERRE !"].pick_random(), Color(1, 0.4, 0.2), 2.6)


func lance_pouvoir(p: int) -> bool:
	var n := monde.niveau
	if fige or interdit or sobre or planche.active or sieste > 0.0 or fardeau.occupe() or nage.actif or _pouvoir >= 0 or _ecrase or _arrachage > 0.0 or _roule >= 0.0 or not pouvoirs.pret(p):
		return false
	lache_piece()
	pouvoirs.vide(p)
	_pouvoir = p
	_depart_boule = position
	_pt = 0.0
	_coup_pt = 0
	_frappe = -1.0
	charge = 0.0
	_appui = 0.0
	_touche = false
	match p:
		Pouvoirs.P.ROT:
			_vise()
			_tassement = -0.3
		Pouvoirs.P.BOULE:
			_vise()
			Jeu.son("vent", 0.0, 0.7)
		Pouvoirs.P.TOUPIE:
			Jeu.son("toupie", 0.0)
		Pouvoirs.P.PLAT:
			velocity.y = 25.0
			_au_sol = false
			position.y += 0.3
			Jeu.son("saut", 0.0, 0.6)
			monde.destruction.poussiere(position, 2.0, Color(0.85, 0.78, 0.62))
	return true


func _gere_pouvoir(dt: float, n: int) -> void:
	if _pouvoir < 0:
		return
	_pt += dt
	var cran := Puissance.cran(n)
	var r: float = rayon(n)
	var deg: float = degats(n)
	var imp: float = (Puissance.impulsion(n) * carrure.elan())
	var a := avant()
	match _pouvoir:
		Pouvoirs.P.ROT:
			if not _touche and _pt > 0.35:
				_touche = true
				r *= competences.vaut(Competences.S.ROT)
				var c := position + Vector3.UP * (0.9 + r * 0.4) + a * (0.8 + r * 0.7)
				monde.frappe_zone(c, r * 1.2, deg, a * imp * 1.7 + Vector3.UP * 3.0)
				monde.destruction.onde(c, a, 3 + int(cran / 2.0), r * 1.15, deg * 0.7, imp * 1.6)
				for k in 3:
					monde.destruction.poussiere(c + a * k * r * 1.2, r * (0.8 + 0.4 * k), Color(0.62, 0.8, 0.35))
				monde.destruction.texte(c + Vector3.UP * 2.2, "BUUUURP !", Color(0.7, 0.95, 0.35), 1.5 + 0.1 * cran)
				monde.secousse(position, 0.4 + 0.05 * cran)
				Jeu.son("rot", 3.0, 1.15 - 0.04 * cran)
				Jeu.vibre(300)
			if _pt > 0.9:
				_pouvoir = -1
		Pouvoirs.P.BOULE:
			var etape := int(_pt / 0.06)
			if etape > _coup_pt:
				_coup_pt = etape
				var c := position + Vector3.UP * (0.4 + r * 0.6) + a * (0.8 + r * 0.5)
				if monde.frappe_zone(c, r * 0.95, deg * 1.5, a * imp * 1.3) > 0:
					monde.secousse(c, 0.3 + 0.04 * cran)
					Jeu.son("baffe", 0.0, 0.8)
					if not _touche:
						_touche = true
						Jeu.vibre(80)
						monde.destruction.texte(c + Vector3.UP * 2.0, "BOUM LA TÊTE !", Color(1, 0.7, 0.25), 1.3 + 0.1 * cran)
				monde.destruction.poussiere(position + Vector3.UP * 0.3, 0.8, Color(0.85, 0.78, 0.62))
			if _pt > _duree_boule():
				_pouvoir = -1
		Pouvoirs.P.TOUPIE:
			var etape := int(_pt / 0.13)
			if etape > _coup_pt:
				_coup_pt = etape
				var d := Vector3.FORWARD.rotated(Vector3.UP, _coup_pt * 2.4)
				if monde.frappe_zone(position + Vector3.UP * (0.5 + r * 0.6), _rayon_toupie(n), deg * 0.55, d * imp + Vector3.UP * 3.0) > 0:
					monde.secousse(position, 0.25 + 0.03 * cran)
					Jeu.son("baffe", -4.0, 1.2)
			if _pt > 2.3:
				_pouvoir = -1
				_etourdi = 1.2
				monde.destruction.texte(position + Vector3.UP * 3.2, "Ouh là…", Color(0.8, 0.7, 1.0), 1.0)


func _duree_boule() -> float:
	return 0.62 * competences.vaut(Competences.S.BOULE)


func _rayon_toupie(n: int) -> float:
	return rayon(n) * 1.25 * competences.vaut(Competences.S.TOUPIE) + 0.8


func _plat(n: int) -> void:
	var r: float = rayon(n) * 1.9 * competences.vaut(Competences.S.PLAT)
	var deg: float = degats(n)
	monde.frappe_zone(position + Vector3.UP * r * 0.4, r, deg * 2.0, Vector3.UP * (Puissance.impulsion(n) * carrure.elan()))
	for k in 8:
		var d := Vector3.FORWARD.rotated(Vector3.UP, k * TAU / 8)
		monde.destruction.onde(position + Vector3.UP * 1.5 + d * r * 0.5, d, roundi(Puissance.cran(n)) - 6, rayon(n) * 0.75, deg * 0.8, 14.0)
	if n >= Puissance.ULTIME:
		monde.arrache_sol(position, 11.0, 4.2, Vector3.ZERO)
		Jeu.son("sol", 0.0, 1.2)
	monde.destruction.poussiere(position + Vector3.UP * 0.4, r * 0.8, Color(0.85, 0.78, 0.62))
	monde.destruction.texte(position + Vector3.UP * 4.0, "SPLAF !", Color(1, 0.6, 0.75), 2.2)
	monde.secousse(position, 1.0)
	monde.arret_sur_image(0.09)
	Jeu.son("boum", 3.0, 0.7)
	Jeu.vibre(250)
	_tassement = 0.5
	_etourdi = 0.35


func _process(dt: float) -> void:
	_modele.position -= _decalage
	if _pouvoir != Pouvoirs.P.TOUPIE:
		_modele.rotation.y = lerp_angle(_modele.rotation.y, _cap, minf(1.0, dt * 18.0))
	var v := Vector2(velocity.x, velocity.z).length()
	_pas += dt * (4.0 + v * 1.25)
	_tassement = lerpf(_tassement, 0.0, minf(1.0, dt * 9.0))
	if porte and _arrachage <= 0.0:  # La pièce portée tressaute au rythme de la course.
		var saute := absf(sin(_pas)) * 0.12 * clampf(v / 7.0, 0.0, 1.0)
		porte.suit(vue() + Vector3.UP * ((3.2 + _epaules) * Puissance.echelle(monde.niveau) + saute), _modele.rotation.y)
	var couche := 0.0
	var leve := 0.0
	_etourdi = maxf(0.0, _etourdi - dt)
	_modele.rotation.z = sin(_etourdi * 14.0) * 0.18 * minf(1.0, _etourdi)
	match _pouvoir:
		Pouvoirs.P.BOULE:
			couche = -1.35
			leve = 0.75
		Pouvoirs.P.TOUPIE:
			_modele.rotation.y += dt * 24.0
		Pouvoirs.P.PLAT:
			couche = -1.5 if _plongeon else -0.2
			leve = 0.6 if _plongeon else 0.0
	if acro.plane:
		couche = -1.3
		leve = 0.6
	if gisant > 0.0:
		couche = PI / 2 * gisant
		leve = 0.42 * gisant
	_modele.rotation.x = lerpf(_modele.rotation.x, couche, minf(1.0, dt * 12.0))
	_modele.position.y = lerpf(_modele.position.y, leve, minf(1.0, dt * 12.0))
	_modele.position.x = 0.0
	_modele.position.z = 0.0
	if _roule >= 0.0:  # En boule : un tour complet autour du ventre.
		var k := clampf(_roule / (ROULADE * 0.9), 0.0, 1.0)
		var boule := sin(minf(1.0, k * 1.15) * PI)
		var milieu := 0.85 * _modele.scale.y
		_modele.rotation = Vector3(-TAU * smoothstep(0.0, 1.0, k), _cap, 0)
		_modele.position = Vector3.UP * milieu * (1.0 - 0.3 * boule) - Basis.from_euler(_modele.rotation) * Vector3.UP * milieu
		if k >= 1.0:
			_modele.rotation.x = 0.0
			_modele.position = Vector3.ZERO
	if _ecrase and _salte and envol.meteore < 0.0 and not envol.vole:  # Un tour complet, puis il pique, penché en avant.
		var k := smoothstep(0.02, 0.3, _pique)
		var milieu := 0.95 * _modele.scale.y
		_modele.rotation = Vector3(-(TAU + 0.3) * k, _cap, 0)
		_modele.position = Vector3.UP * milieu - Basis.from_euler(_modele.rotation) * Vector3.UP * milieu
	if _plante >= 0.0:
		var presse := _plante > 0.2 and (entree.length() > 0.12 or bouton_frappe)  # Le joueur repart : il se relève plus vite.
		_plante += dt * (2.5 if presse else 1.0)
		if _plante > _plante_duree or not _au_sol or _roule >= 0.0 or _pouvoir >= 0 or planche.active:
			_plante = -1.0
	acro.pose(dt)
	grimpe.pose()
	envol.pose(dt)
	nage.pose(dt)
	fardeau.pose(dt)
	if planche.active:
		planche.pose(dt)
	_decalage = vue() - position
	_modele.position += _decalage
	automate.pose(dt)


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	var c := carrure
	return {"carrure": [c.points, c.stats, c.tete, c.pieds, c.trouves, c.neufs, c.rangs], "competences": [competences.points, competences.apprises],
		"charges": pouvoirs.charges, "planche": [planche.niveaux, planche.points, planche.turbo, planche.verrouillee], "arme": [_arme_actuelle, _arme_avant, rouleau_coups], "tonus": tonus}


## Une fois son niveau remis. Il repart en pleine forme.
func charge_partie(d: Dictionary) -> void:
	var c := carrure
	c.points = d.carrure[0]
	c.stats = d.carrure[1]
	c.tete = d.carrure[2]
	c.pieds = d.carrure[3]
	c.trouves.assign(d.carrure[4])
	c.neufs.assign(d.carrure[5])
	c.rangs = d.carrure[6]
	competences.points = d.competences[0]
	competences.apprises = d.competences[1]
	pouvoirs.charges = d.charges
	planche.niveaux = d.planche[0]
	planche.points = d.planche[1]
	planche.turbo = d.planche[2]
	planche.verrouillee = d.planche.size() > 3 and d.planche[3]
	planche._grossit_reacteurs()
	tonus = d.tonus
	rouleau_coups = d.arme[2]
	change_niveau(monde.niveau)
	equipe(d.arme[0])
	_arme_avant = d.arme[1]
	habille()
	vie = VIE_MAX
