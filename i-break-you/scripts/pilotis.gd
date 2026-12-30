class_name Pilotis
extends Node3D
## Une tour géante posée sur une forêt de pieds (voir Perchees). Elle tient tant qu'il en reste un seul. Chaque pied cassé
## la fait pencher un peu plus ; au dernier, elle craque, puis se couche du côté annoncé en rouge.
##
## Les pieds sont les blocs sous `Batiment.pieds`. Un pied est une colonne : un bloc cassé, et toute la colonne s'en va.

const CRAQUE := 1.3  ## Secondes entre le dernier pied et la chute : le temps de filer.
const PENCHE := 0.03  ## Inclinaison juste avant la fin, en radians.
const DEGATS := 40.0

var monde: Node
var b: Batiment
var cede := false
var vers := Vector3.ZERO  ## De quel côté elle tombera.
var _colonnes := {}  ## Vector2i -> indices des blocs du pied.
var _debout := {}  ## Les pieds encore entiers.
var _t := 0.0
var _penche := Vector3.ZERO  ## Vers où elle penche, et de combien.
var _tombee := false
var _touche := false
var _vagues := 0


func _init(b_: Batiment) -> void:
	b = b_
	monde = b_.monde
	b.pilotis = self
	b.add_child(self)


func _ready() -> void:
	set_physics_process(false)


## Une fois les blocs à leur place définitive.
func compte() -> void:
	_colonnes.clear()
	for i in b.cases.size():
		var c := b.cases[i]
		if c.y < b.pieds:
			var k := Vector2i(c.x, c.z)
			if not _colonnes.has(k):
				_colonnes[k] = PackedInt32Array()
			_colonnes[k].append(i)
	_debout = _colonnes.duplicate()


func total() -> int:
	return _colonnes.size()


func debout() -> int:
	return _debout.size()


func _entier(k: Vector2i) -> bool:
	for i: int in _colonnes[k]:
		if not b.vivants[i] or b._sans_sol.has(i):
			return false
	return true


func _place(k: Vector2i) -> Vector3:
	return Vector3((k.x - (b.taille.x - 1) * 0.5) * b.cote, 0, (k.y - (b.taille.z - 1) * 0.5) * b.cote)


## Appelé par le bâtiment quand il a perdu des blocs.
func regarde() -> void:
	if cede:
		return
	if b.restants == 0:  # Tout est parti par le haut : plus rien à faire tomber.
		cede = true
		return
	var avant := debout()
	var ici := Vector3.ZERO
	for k: Vector2i in _debout.keys():
		if _entier(k):
			continue
		_debout.erase(k)
		ici = b.global_position + _place(k)
		for i: int in _colonnes[k]:
			if b.vivants[i]:
				b._retire(i)
				monde.bloc_casse(b.global_position + b.centre_local(i), b.couleurs[i], Vector3(randf_range(-3, 3), 2, randf_range(-3, 3)), b.gain(i))
		b.pied_casse.emit(debout(), total())
	if debout() == avant:
		return
	if avant == total() and b.par_heros:
		monde.message.emit("%s ne tombera qu'une fois ses %d pieds cassés." % [b.nom[0].to_upper() + b.nom.substr(1), total()])
	var mot := "%d SUR %d" % [total() - debout(), total()]
	if debout() == 0:
		mot = "OH OH…"
	elif debout() <= 3:
		mot = "PLUS QUE %d !" % debout() if debout() > 1 else "PLUS QU'UN !"
	monde.destruction.texte(ici + Vector3.UP * 4.5, mot, Color(1.0, 0.85, 0.25) if debout() > 3 else Color(1.0, 0.45, 0.2), 1.6 if debout() > 3 else 2.4)
	monde.destruction.poussiere(ici + Vector3.UP * 5.5, 1.8, Color(0.85, 0.82, 0.8))
	monde.secousse(ici, 0.25 + 0.4 * (1.0 - float(debout()) / total()))
	Jeu.son("casse", 0.0, 0.55 + 0.3 * float(debout()) / total())
	_calcule_pente()
	if debout() == 0:
		cede = true
		_t = 0.0
		vers = _penche.normalized() if _penche.length() > 0.001 else b._elan
		vers = Vector3(vers.x, 0, vers.z).normalized() if Vector2(vers.x, vers.z).length() > 0.1 else Vector3.FORWARD
		b.cede.emit()
		Jeu.son("casse", 4.0, 0.35)
	elif b.gardes and b.par_heros:
		_appelle()
	set_physics_process(true)


## Elle penche du côté où il ne reste plus rien.
func _calcule_pente() -> void:
	if debout() == 0:  # Le dernier pied lâche : elle part à l'opposé.
		return
	var milieu := Vector3.ZERO
	for k: Vector2i in _debout:
		milieu += _place(k)
	milieu /= debout()
	var part := 1.0 - float(debout()) / total()
	var d := -milieu / (maxf(b.taille.x, b.taille.z) * b.cote * 0.5)
	_penche = d.limit_length(1.0) * PENCHE * part


## Des gardes, au premier pied puis à chaque tiers. Dans une base, c'est elle qui s'en occupe : `Batiment.gardes` y est faux.
func _appelle() -> void:
	var but := 1 + (total() - debout()) * 3 / total()
	if _vagues >= but:
		return
	_vagues = but
	var h: Vector3 = monde.heros.global_position
	var proches := 0
	for e: Ennemi in monde.ennemis:
		proches += int(not e.vole and Vector2(e.global_position.x - h.x, e.global_position.z - h.z).length() < 40.0)
	var cran := Puissance.cran(monde.niveau)
	var bord := maxf(b.taille.x, b.taille.z) * b.cote * 0.5 + 6.0
	for k in mini(1 + but, 7 - proches):
		var a := atan2(h.z - b.global_position.z, h.x - b.global_position.x) + randf_range(-1.1, 1.1)
		var p := b.global_position + Vector3(cos(a), 0, sin(a)) * (bord + randf_range(0, 5))
		if monde.borne(h, p).distance_to(p) > 0.5:
			continue
		var type := 0
		if cran >= 5.0 and randf() < 0.35:
			type = 1
		elif cran >= 3.5 and randf() < 0.25:
			type = 3
		monde.ajoute_ennemi(Vector3(p.x, monde.hauteur(p.x, p.z) + 24.0, p.z), type)


func _physics_process(dt: float) -> void:
	if not cede:
		_incline(_penche * (1.0 + 0.25 * sin(Time.get_ticks_msec() * 0.0015)), 2.0 * dt)
		if b.restants == 0:
			set_physics_process(false)
		return
	_t += dt
	if not _tombee:
		_annonce(_t / (CRAQUE + 1.6))
		_incline(_penche * (1.0 + 0.5 * _t / CRAQUE) + vers * sin(_t * 46.0) * 0.006 * _t / CRAQUE)
		if _t > CRAQUE:
			_tombe()
		return
	var morceaux: Array = monde.destruction.morceaux.filter(func(m: Morceau) -> bool: return m._souche == b)
	if morceaux.is_empty():
		set_physics_process(false)
		return
	_annonce(minf(1.0, _t / (CRAQUE + 1.6)))
	if not _touche:
		for m: Morceau in morceaux:
			_frappe_heros(m)


## Seul le dessin penche : les blocs qui arrêtent le héros restent droits.
func _incline(d: Vector3, part := 1.0) -> void:
	var axe := Vector3.UP.cross(d)
	var but := Basis(axe.normalized(), axe.length()) if axe.length() > 0.0001 else Basis()
	b.basis = b.basis.slerp(but, minf(part, 1.0)).orthonormalized()


func _long() -> float:
	return (b.taille.y - b.pieds) * b.cote


## Demi-largeur de ce qui va s'abattre.
func _demi() -> float:
	return (absf(vers.z) * b.taille.x + absf(vers.x) * b.taille.z) * b.cote * 0.5


func _annonce(part: float) -> void:
	var fond := (absf(vers.x) * b.taille.x + absf(vers.z) * b.taille.z) * b.cote * 0.5
	monde.zones.couloir("tour%d" % get_instance_id(), b.global_position - vers * fond, atan2(-vers.x, -vers.z), fond * 2.0 + _long(), _demi(), Zones.DANGER, part, 0.0, INF, 1.2)


func _tombe() -> void:
	_tombee = true
	b.basis = Basis()
	if b.restants == 0:
		return
	b.couche_tout(vers)
	monde.destruction.texte(b.global_position + Vector3.UP * 12.0, ["TIMBER… EUH, BÉTON !", "ELLE TOMBE !", "TOUS AUX ABRIS !"].pick_random(), Color(1, 0.85, 0.2), 3.0)
	Jeu.son("boum", 4.0, 0.5)
	monde.secousse(monde.heros.global_position, 0.8)


## Ce qui lui tombe dessus l'aplatit et le jette de côté, une seule fois.
func _frappe_heros(m: Morceau) -> void:
	var h: Heros = monde.heros
	var p: Vector3 = m.basis.inverse() * (h.global_position + Vector3.UP * 1.4 - m.position)
	if p.length() > m._rayon + 2.0:
		return
	for i in m.total:
		if m.vivants[i] and absf(m.blocs[i].x - p.x) < 1.6 and absf(m.blocs[i].y - p.y) < 1.6 and absf(m.blocs[i].z - p.z) < 1.6:
			_touche = true
			var cote := vers.cross(Vector3.UP)
			h.blesse(DEGATS, false)
			h.projette(cote * (10.0 if cote.dot(h.global_position - b.global_position) >= 0.0 else -10.0) + Vector3.UP * 8.0)
			return


## Tous les pieds d'un coup.
func balaie(vers_: Vector3) -> void:
	b._elan = vers_ * 6.0
	_penche = Vector3.ZERO
	for i in b.cases.size():
		if b.cases[i].y < b.pieds and b.vivants[i]:
			b._retire(i)


## Une partie reprise.
func charge() -> void:
	for k: Vector2i in _debout.keys():
		if not _entier(k):
			_debout.erase(k)
	if debout() == 0 or b.souche:
		cede = true
		b.vide()
	else:
		_vagues = 0 if debout() == total() else 1 + (total() - debout()) * 3 / total()
		_calcule_pente()
		if debout() < total():
			set_physics_process(true)
