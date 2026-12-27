class_name Fardeau
extends RefCounted
## Soulever un bâtiment entier et le jeter. Dans ses mains, c'est un Morceau que le héros déplace ;
## une fois lancé, il redevient un pan qui tombe, en bien plus violent.

const EFFORT := 0.75  ## Temps pour l'arracher à ses fondations.
const LANCER := 40.0
const BLOCS_MIN := 12

var h: Heros
var charge: Morceau
var _cible: Batiment
var _effort := -1.0
var _pris := 0.0
var _depuis := Transform3D()
var _cap0 := 0.0
var _bas := 0.0  ## Du centre du bâtiment à son point le plus bas.
var _proche: Batiment
var _tangue := Vector2.ZERO


func tient() -> bool:
	return is_instance_valid(charge) and charge.tenu


func occupe() -> bool:
	return tient() or _effort >= 0.0


func hauteur() -> float:
	return charge._haut if tient() else 0.0


## Le bâtiment à portée de main, ou null.
func a_soulever() -> Batiment:
	return _proche


func _cherche() -> void:
	_proche = null
	if occupe() or h.porte or h.fige or h.sieste > 0.0 or h.planche.active or h.envol.meteore >= 0.0 or h.grimpe.accroche() or not h.acro.sait(Acrobaties.A.COLOSSE):
		return
	var mieux := 3.6
	for b in h.monde.batiments:
		if b.restants < BLOCS_MIN:
			continue
		var bo := b.boite_englobante()
		var d := h.position.clamp(bo.position, bo.end).distance_to(h.position)
		if d < mieux:
			mieux = d
			_proche = b


func souleve() -> bool:
	if occupe() or _proche == null or _proche.restants < BLOCS_MIN or h._roule >= 0.0 or h._pouvoir >= 0:
		return false
	_cible = _proche
	_effort = 0.0
	h.charge = 0.0
	h._frappe = -1.0
	var d := _cible.position - h.position
	if Vector2(d.x, d.z).length() > 0.5:
		h.tourne_vers(Vector3(d.x, 0, d.z))
	Jeu.son("sol", 0.0, 1.5)
	Jeu.vibre(200)
	h.monde.destruction.texte(h.position + Vector3.UP * 3.4, ["HNNNGH !", "HOOOO HISSE !", "MOI DÉMÉNAGER."].pick_random(), Color(1, 0.85, 0.3), 1.8)
	return true


func avance(dt: float) -> void:
	if Engine.get_physics_frames() % 6 == 0:
		_cherche()
	if _effort >= 0.0:
		_effort += dt
		h.monde.camera.secoue(0.3)
		if int(_effort * 20.0) % 4 == 0:
			var a := randf() * TAU
			h.monde.destruction.poussiere(_cible.position + Vector3(cos(a), 0.1, sin(a)) * _cible.taille.x * 0.9, 1.8, Color(0.85, 0.76, 0.62))
		if h.sieste > 0.0 or _cible.restants < BLOCS_MIN:
			_effort = -1.0
		elif _effort > EFFORT:
			_effort = -1.0
			_arrache()
	if not tient():
		charge = null if not is_instance_valid(charge) else charge
		return
	if h.sieste > 0.0:  # Il s'endort dessous. Tant pis.
		charge.tenu = false
		charge.vitesse = Vector3.ZERO
		return
	_pris += dt
	_montre_ou()


func _arrache() -> void:
	var b := _cible
	var ids := PackedInt32Array()
	for i in b.cases.size():
		if b.vivants[i]:
			ids.append(i)
	if ids.size() < BLOCS_MIN:
		return
	b.souche = true
	charge = Morceau.new()
	charge.monde = h.monde
	charge.tenu = true
	charge.prepare(b, ids, h.avant())
	for i in ids:
		b._retire(i)
	h.monde.blocs_casses += ids.size()
	h.monde.destruction.suit_morceau(charge)
	_bas = 0.0
	for p in charge.blocs:
		_bas = maxf(_bas, -p.y)
	_bas += Batiment.T * 0.5
	_depuis = charge.transform
	_cap0 = h._cap
	_pris = 0.0
	h.monde.secousse(b.position, 0.9)
	h.monde.destruction.poussiere(b.position + Vector3.UP * 0.5, 6.0, Color(0.85, 0.76, 0.62))
	h.monde.fissure(b.position, 6.0)
	Jeu.son("casse", 3.0, 0.5)
	Jeu.son("boum", 0.0, 0.8)
	Jeu.vibre(120)
	h.monde.message.emit("CASSER pour le jeter !")


func _porte(dt: float) -> void:
	var mains := h.vue() + Vector3.UP * (2.25 * Puissance.echelle(h.monde.niveau) + h._epaules * 0.6)
	var v := h.basis.inverse() * h.velocity
	_tangue = _tangue.lerp(Vector2(v.x, v.z) * 0.006, 1.0 - exp(-3.0 * dt))
	var penche := Basis(Vector3(_tangue.y, 0, -_tangue.x).normalized(), -_tangue.length()) if _tangue.length() > 0.001 else Basis()
	var tourne := penche * Basis(Vector3.UP, angle_difference(_cap0, h._cap))
	var but := Transform3D(tourne, mains + tourne * Vector3.UP * _bas)
	var k := smoothstep(0.0, 1.0, minf(1.0, _pris / 0.45))
	charge.transform = Transform3D(Basis(Quaternion(_depuis.basis.orthonormalized()).slerp(Quaternion(tourne.orthonormalized()), k)), _depuis.origin.lerp(but.origin, k))


func _elan() -> Vector3:
	return h.avant() * LANCER * (1.4 if h.competences.sait(Competences.S.DEMENAGEUR) else 1.0) + Vector3(h.velocity.x, 0, h.velocity.z) * 0.6 + Vector3.UP * 7.0


## Le cercle bleu dit où il va s'écraser.
func _montre_ou() -> void:
	var p := charge.position
	var v := _elan()
	for k in 80:
		v.y -= Morceau.GRAVITE * 0.06
		p += v * 0.06
		var arret := p.y - _bas < h.monde.hauteur(p.x, p.z)
		if not arret and k > 3:
			for b in h.monde.batiments:
				if b.restants > 0 and b.boite_englobante().has_point(p):
					arret = true
					break
		if arret:
			break
	h.monde.zones.disque("jet", Vector3(p.x, h.monde.hauteur(p.x, p.z) + 1.0, p.z), charge.souffle(), Zones.HEROS, 0.6 + 0.4 * sin(Time.get_ticks_msec() * 0.008))


func jette() -> bool:
	if not tient() or _pris < 0.45:
		return false
	charge.tenu = false
	charge.lance = true
	charge.age = 0.0
	charge.vitesse = _elan()
	charge.axe = Vector3.UP.cross(h.avant())
	charge.tour = 1.5
	charge = null
	h._frappe = 0.0
	h._touche = true
	h._fauche = 0
	h._duree = 0.4
	h._tassement = -0.25
	h.monde.destruction.texte(h.position + Vector3.UP * 3.6, ["LIVRAISON !", "ATTRAPE !", "MOI PLUS VOULOIR."].pick_random(), Color(1, 0.8, 0.3), 2.0)
	Jeu.son("vent", 3.0, 0.4)
	Jeu.vibre(90)
	h.monde.secousse(h.position, 0.6)
	return true


func pose(dt: float) -> void:
	if tient():
		_porte(dt)
	if not occupe():
		return
	var tremble := 0.05 * sin(Time.get_ticks_msec() * 0.06)
	h._prise.visible = false
	for k in 2:
		h._bras[k].rotation = Vector3((1.5 if _effort >= 0.0 else 2.95) + tremble, 0, 0)
	if _effort >= 0.0:
		h._corps.rotation.x = 0.35 + tremble
