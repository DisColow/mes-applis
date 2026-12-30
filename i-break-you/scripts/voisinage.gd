class_name Voisinage
extends Node3D
## Les gens du hameau et du village. Casser chez eux se paie : les réparations d'abord, puis leur colère, qui
## fait monter les prix des mamies. Renvoyer les ennemis, sauver les chatons, livrer ou offrir des galettes les calme.
## Leurs maisons portent un drapeau vert. Ce que cassent les ennemis n'est jamais reproché au héros.

signal humeur_change(avant: int, maintenant: int)

enum H { CONTENTS, AGACES, FACHES, FURIEUX }

const NOMS := ["Contents", "Agacés", "Fâchés", "Furieux"]
const SEUILS := [0.0, 10.0, 40.0, 70.0]  ## Colère à partir de laquelle ils changent d'humeur.
const HAUSSES := [0, 25, 50, 100]  ## Ce que les mamies ajoutent à leurs prix, en %.
const PAR_MAISON := 22.0  ## Colère pour une maison entière.
const REPARATIONS := [15.0, 40.0, 60.0, 80.0]  ## Pièces pour une maison entière, selon sa matière (voir Batiment.Mat).
const POUR_LE_CHAT := 0.2  ## Part d'une maison qu'ils pardonnent quand un chaton est coincé sur le toit.
const CALME_ENNEMI := 3.0
const CALME_CHAT := 15.0
const CALME_MACHINE := 30.0
const CALME_LIVRAISON := 10.0
const CALME_GALETTES := 25.0
const VERT := Color(0.3, 0.74, 0.4)
const ROUGE := Color(0.95, 0.3, 0.26)

var monde: Monde
var colere := 0.0  ## De 0 à 100.
var ardoise := 0  ## Réparations qu'il n'a pas pu payer : ses prochaines pièces y passent.
var payees := 0  ## Pièces données pour les réparations depuis le début de la partie.
var _drapeaux: Array[Dictionary] = []
var _pardon := {}  ## Bâtiment -> blocs encore pardonnés.
var _tissu: ArrayMesh
var _coeur: ArrayMesh
var _reste := 0.0  ## Fraction de pièce pas encore réclamée.
var _note := 0  ## Ce qui s'affichera d'un coup, une fois la casse finie.
var _note_t := 0.0
var _note_ou := Vector3.ZERO
var _prevenu := false
var alerte := 0.0  ## 0 à 1 : il lève sa masse juste à côté d'une maison habitée.
var _t := 0.0


func _ready() -> void:
	monde.casse.bloc_perdu.connect(_sur_perte)
	for b in monde.batiments:
		if b.camp == Casse.Camp.VILLAGE and b.principal == null and b.restants > 0:
			plante(b)


## Le drapeau vert d'une maison habitée, sur son toit.
func plante(b: Batiment) -> void:
	if _tissu == null:
		_tissu = Formes.new().boite(Vector3(1.7, 1.1, 0.07), Vector3(0.95, 0, 0), Color.WHITE).maillage()
		var coeur := Formes.new()
		for s: float in [-1.0, 1.0]:
			coeur.boule(Vector3(0.21, 0.21, 0.1), Vector3(0.95 + 0.15 * s, 0.13, 0), Color(1.0, 0.97, 0.9), 10, 6)
			coeur.boite(Vector3(0.36, 0.36, 0.14), Vector3(0.95, -0.06, 0), Color(1.0, 0.97, 0.9), Vector3(0, 0, PI / 4))
		_coeur = coeur.maillage()
	var n := Node3D.new()
	n.position = b.position + b.drapeau if b.drapeau != Vector3.INF else b.position + Vector3(0, b.taille.y * Batiment.T - 0.3, (b.taille.z * 0.5 - 0.5) * Batiment.T)
	add_child(n)
	n.add_child(Formes.new().cylindre(0.07, 0.07, 3.0, Vector3(0, 1.5, 0), Color(0.5, 0.33, 0.2), Vector3.ZERO, 6) \
		.boule(Vector3.ONE * 0.14, Vector3(0, 3.05, 0), Color(1.0, 0.82, 0.3), 8, 5).noeud())
	var pivot := Node3D.new()
	pivot.position.y = 2.35
	n.add_child(pivot)
	var toile := MeshInstance3D.new()
	toile.mesh = _tissu
	var teinte := StandardMaterial3D.new()
	teinte.albedo_color = VERT
	teinte.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	toile.material_override = teinte
	pivot.add_child(toile)
	var c := MeshInstance3D.new()
	c.mesh = _coeur
	pivot.add_child(c)
	_drapeaux.append({"batiment": b, "noeud": n, "pivot": pivot, "teinte": teinte, "peur": 0.0, "tombe": false})


## Un chaton attend là-haut : ils ne comptent pas ce qu'il faut casser pour le faire descendre.
func pardonne(b: Batiment) -> void:
	_pardon[b] = ceili(b.total * POUR_LE_CHAT)


func humeur() -> int:
	for k in range(H.FURIEUX, -1, -1):
		if colere >= float(SEUILS[k]):
			return k
	return H.CONTENTS


func hausse() -> int:
	return HAUSSES[humeur()]


func prix(p: int) -> int:
	return ceili(p * (100 + hausse()) / 100.0)


## Une pièce ramassée rembourse d'abord ce qu'il doit.
func recoit(n: int) -> void:
	var rendu := mini(n, ardoise)
	ardoise -= rendu
	payees += rendu
	monde.pieces += n - rendu
	if rendu > 0 and ardoise == 0:
		monde.message.emit("Réparations payées : tes pièces sont de nouveau à toi.")


func calme(combien: float) -> void:
	_change(-combien)


func _change(d: float) -> void:
	var avant := humeur()
	colere = clampf(colere + d, 0.0, 100.0)
	var apres := humeur()
	if apres == avant:
		return
	humeur_change.emit(avant, apres)
	for h in monde.habitants:
		h.change_humeur()
	if apres == H.CONTENTS:
		monde.message.emit("Les habitants t'ont pardonné. Les prix redescendent.")
	elif apres > avant:
		monde.message.emit("Habitants %s : prix du magasin +%d %%" % [NOMS[apres].to_lower(), HAUSSES[apres]])
	else:
		monde.message.emit("Les habitants se calment : prix du magasin +%d %%" % HAUSSES[apres])


func _sur_perte(b: Batiment, combien: int) -> void:
	if b.camp != Casse.Camp.VILLAGE or not b.par_heros or not monde.en_jeu:
		return
	var gratuits := mini(int(_pardon.get(b, 0)), combien)
	if gratuits > 0:
		_pardon[b] -= gratuits
	var part := float(combien - gratuits) / b.total
	if part <= 0.0:
		return
	_reste += REPARATIONS[b.mats[0]] * part
	var du := int(_reste + 0.001)
	_reste -= du
	var paye := mini(du, monde.pieces)
	monde.pieces -= paye
	payees += paye
	ardoise += du - paye
	if _note == 0:
		_note_t = 0.7
	_note += du
	_note_ou = b.global_position + Vector3.UP * minf(b.taille.y * Batiment.T + 1.0, 4.5)
	_change(PAR_MAISON * part)


func _process(dt: float) -> void:
	_t += dt
	var h := monde.heros
	var arme := monde.en_jeu and not h.fige and (h.charge > 0.0 or h.bouton_frappe)
	var portee := Puissance.rayon(monde.niveau) + 2.0
	alerte = 0.0
	for d in _drapeaux:
		var b: Batiment = d.batiment
		if d.tombe:
			continue
		var n: Node3D = d.noeud
		if b.restants < b.total * 0.55:  # La hampe n'a plus de toit : le drapeau s'en va.
			d.tombe = true
			var tw := n.create_tween().set_parallel()
			tw.tween_property(n, "position:y", monde.hauteur(n.position.x, n.position.z), 0.9).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
			tw.tween_property(n, "rotation:x", 1.4, 0.9)
			tw.tween_property(n, "scale", Vector3.ONE * 0.05, 0.4).set_delay(1.2)
			tw.chain().tween_callback(n.queue_free)
			continue
		var pres := b.boite_englobante().grow(portee).has_point(h.position + Vector3.UP)
		d.peur = move_toward(d.peur, 1.0 if arme and pres else 0.0, dt * 6.0)
		var p: float = d.peur
		alerte = maxf(alerte, p)
		d.pivot.rotation.y = 0.35 * sin(_t * 1.7 + n.position.x) + 0.5 * p * sin(_t * 26.0)
		d.pivot.scale = Vector3.ONE * (1.0 + 0.5 * p)
		d.teinte.albedo_color = VERT.lerp(ROUGE, p)
		if not _prevenu and monde.en_jeu and not h.fige and not (monde.mission and monde.mission.treve) and n.position.distance_to(h.position) < 24.0:
			_prevenu = true
			monde.message.emit("Drapeau vert : on y habite ! Tape sur les baraques grises.")
	if _note > 0:
		_note_t -= dt
		if _note_t <= 0.0:
			monde.destruction.texte(_note_ou, "RÉPARATIONS : -%d" % _note, Color(1.0, 0.42, 0.34), 1.5)
			Jeu.son("ting", -2.0, 0.6)
			_note = 0


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	var pardons := {}
	for b: Batiment in _pardon:
		pardons[monde.batiments.find(b)] = _pardon[b]
	return {"colere": colere, "ardoise": ardoise, "payees": payees, "pardons": pardons, "prevenu": _prevenu}


## Après les bâtiments : les drapeaux des maisons cassées s'en vont sans bruit.
func charge(d: Dictionary) -> void:
	colere = d.colere
	ardoise = d.ardoise
	payees = d.payees
	_prevenu = d.prevenu
	for k: int in d.pardons:
		if k >= 0 and k < monde.batiments.size():
			_pardon[monde.batiments[k]] = d.pardons[k]
	for x in _drapeaux:
		if not x.tombe and x.batiment.restants < x.batiment.total * 0.55:
			x.tombe = true
			x.noeud.queue_free()
	for h in monde.habitants:
		h.change_humeur()
