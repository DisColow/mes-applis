class_name Acrobaties
extends RefCounted
## Les compétences passives : elles s'apprennent avec les niveaux et marchent toutes seules.
## heros.gd appelle avance() à chaque pas, une fois sa vitesse calculée, et pose() à chaque image.

enum A { DOUBLE, PLANE, MUR, PLONGEON, TETE, VOL, COLOSSE, METEORE }  ## Les trois derniers : envol.gd et fardeau.gd.
const NIVEAUX := [3, 9, 14, 20, 26, 52, 55, 58]
const NIVEAU_FUSEE := 32  ## Vol plané plus rapide.
const NOMS := ["Double saut", "Vol plané", "Course murale", "Plongeon", "Tête dure", "Vol, le vrai", "Déménagement", "Météorite"]
const EFFETS := ["SAUT une deuxième fois, en l'air", "Garde SAUT appuyé en l'air pour planer", "Saute contre un mur en poussant le manche : il y court",
	"CASSER en l'air : plus il tombe de haut, plus ça casse", "Lancé à fond, il traverse les murs sans ralentir",
	"Garde SAUT en l'air : il vole, et monte tant que tu appuies", "SOULEVER près d'un bâtiment, puis JETER", "PIQUER de très haut : plus il tombe de haut, plus le cratère est grand"]
const REPLIQUES := ["Sauter sur l'air. Facile.", "Moi oiseau. Gros oiseau.", "Mur être sol debout.", "Tomber exprès. Malin.", "Porte ? Mur pareil.",
	"Tomber, mais vers le haut.", "Maison pas lourde. Locataires oui.", "Moi être la météo."]

const APPUI_VOL := 0.16  ## SAUT tenu depuis ce temps-là : il veut planer.
const DUREE_MUR := 0.8
const ELAN_TETE := 0.7  ## Temps de course à fond avant de traverser les murs.

var h: Heros
var sauts := 0  ## Sauts en l'air encore possibles.
var plane := false
var mur := -1.0  ## Temps passé à courir sur le mur, -1 sinon.
var grimpe := false
var _normale := Vector3.ZERO
var _le_long := Vector3.ZERO
var _murs := 0
var _decolle := 0.0  ## Temps sans toucher le mur.
var _tenu := 0.0
var _salto := -1.0
var _lancee := 0.0
var _mot := 0.0
var _vol := Vector3.ZERO  ## Vitesse à plat pendant le vol plané.


func sait(a: int) -> bool:
	return h.monde.niveau >= int(NIVEAUX[a])


func arrete() -> void:
	plane = false
	mur = -1.0
	_salto = -1.0
	_lancee = 0.0


func _direction() -> Vector3:
	if h.entree.length() < 0.12:
		return Vector3.ZERO
	return Vector3(h.entree.x, 0, h.entree.y).rotated(Vector3.UP, h.monde.camera.lacet).normalized()


## SAUT en l'air : il rebondit sur le mur s'il y court, sinon sur rien du tout.
func saute() -> void:
	if mur >= 0.0:
		mur = -1.0
		_tenu = 0.0
		sauts = 1
		h.velocity = _normale * 9.0 + _le_long * 5.0 + Vector3.UP * (10.0 + 0.5 * Puissance.cran(h.monde.niveau))
		h._bouscule = 0.25
		h.tourne_vers(_normale)
	elif sauts > 0 and sait(A.DOUBLE) and not h._ecrase and h._pouvoir < 0:
		sauts -= 1
		plane = false
		_tenu = 0.0
		var d := _direction()
		if d != Vector3.ZERO:
			var v := maxf(Vector2(h.velocity.x, h.velocity.z).length(), 7.0)
			h.velocity = Vector3(d.x * v, 0, d.z * v)
		h.velocity.y = h.elan_saut()
	else:
		return
	_salto = 0.0
	h.monde.destruction.poussiere(h.position + Vector3.UP * 0.2, 1.0, Color(0.9, 0.95, 1.0))
	Jeu.son("saut", -3.0, 1.25)
	Jeu.vibre(15)


func avance(dt: float, libre: bool) -> void:
	_mot -= dt
	_tenu = _tenu + dt if h.saut_tenu else 0.0
	if _salto >= 0.0:
		_salto += dt / 0.42
		if _salto >= 1.0:
			_salto = -1.0
	if h.is_on_floor():
		sauts = 1
		_murs = 2
	var occupe := not libre or h._pouvoir >= 0 or h._roule >= 0.0 or h._ecrase or h._bouscule > 0.0 or h._arrachage > 0.0
	_court_au_mur(dt, occupe)
	_plane(dt, occupe)
	_fonce(dt, occupe)


func _court_au_mur(dt: float, occupe: bool) -> void:
	var d := _direction()
	if occupe or h.is_on_floor() or h.entree.length() < 0.5:
		mur = -1.0
		return
	if mur < 0.0:
		if _murs <= 0 or not sait(A.MUR) or h.porte or not h.is_on_wall() or h.velocity.y < -14.0:
			return
		var n := h.get_wall_normal()
		var c: Object = null
		for k in h.get_slide_collision_count():
			if absf(h.get_slide_collision(k).get_normal().y) < 0.3:
				c = h.get_slide_collision(k).get_collider()
		if not (c is Batiment or c is Structure or (c is StaticBody3D and Montagne.dedans(h.position))) or absf(n.y) > 0.3 or d.dot(-n) < 0.2:
			return
		mur = 0.0
		_murs -= 1
		_decolle = 0.0
		_normale = n
		var cote := d - n * d.dot(n)
		grimpe = cote.length() < 0.55
		_le_long = Vector3.ZERO if grimpe else cote.normalized()
	mur += dt
	_decolle = 0.0 if h.is_on_wall() else _decolle + dt
	if _decolle > 0.07 and grimpe:  # Arrivé en haut : un petit bond pour prendre pied.
		mur = -1.0
		h.velocity = -_normale * 6.0 + Vector3.UP * 5.5
		return
	if mur > DUREE_MUR or _decolle > 0.07:
		mur = -1.0
		return
	var cran := Puissance.cran(h.monde.niveau)
	var monte := (9.0 if grimpe else 3.5) * (1.0 - 0.85 * mur / DUREE_MUR)
	h.velocity = _le_long * (9.0 + 0.35 * cran) * h.carrure.allure() + Vector3.UP * monte - _normale * 3.0
	h.tourne_vers(-_normale if grimpe else _le_long)


## Façon chauve-souris obèse : il file droit devant et descend à peine.
func _plane(dt: float, occupe: bool) -> void:
	var avant := plane
	plane = not occupe and sait(A.PLANE) and not sait(A.VOL) and not h.fardeau.tient() and mur < 0.0 and _tenu > APPUI_VOL and not h.is_on_floor() and h.velocity.y < 1.5 and not h.porte
	if not plane:
		return
	if not avant:
		_vol = Vector3(h.velocity.x, 0, h.velocity.z)
		Jeu.son("vent", -4.0, 0.6)
	var fusee := h.monde.niveau >= NIVEAU_FUSEE
	var d := _direction()
	if d != Vector3.ZERO:
		var vers := atan2(-d.x, -d.z)
		h._cap = rotate_toward(h._cap, vers, dt * 2.6)
	_vol = _vol.move_toward(h.avant() * (19.0 if fusee else 13.0), dt * 30.0)
	h.velocity.x = _vol.x
	h.velocity.z = _vol.z
	h.velocity.y = move_toward(h.velocity.y, -1.7 if fusee else -2.3, dt * 60.0)


## Lancé depuis un moment, il ouvre un trou dans le mur juste avant de le toucher.
func _fonce(dt: float, occupe: bool) -> void:
	var vite := Vector2(h.velocity.x, h.velocity.z).length()
	if occupe or not h.is_on_floor() or h.charge > 0.0 or h.porte or not sait(A.TETE) or h.entree.length() < 0.85 or vite < 6.0:
		_lancee = maxf(0.0, _lancee - dt * 4.0)
		return
	_lancee += dt
	if _lancee < ELAN_TETE:
		return
	var d := Vector3(h.velocity.x, 0, h.velocity.z).normalized()
	var devant := h.position + d * (1.1 + vite * 0.05) + Vector3.UP * 0.8
	for b in h.monde.batiments:
		if b.restants == 0 or not b.boite_englobante().has_point(devant):
			continue
		for cote: float in [0.0, 0.6, -0.6]:  # Les épaules aussi : une porte est trop étroite pour lui.
			var p := devant + d.cross(Vector3.UP) * cote
			var i := b.bloc_a(p)
			if i >= 0 and h.force(h.monde.niveau) >= int(Puissance.FORCES[b.mats[i]]):
				_perce(b, devant, d)
				return


func _perce(b: Batiment, p: Vector3, d: Vector3) -> void:
	b.frappe(p + Vector3.UP * 0.6, 1.5, 999.0, d * 14.0)
	h.monde.destruction.poussiere(p, 1.6, Color(0.9, 0.85, 0.78))
	h.monde.secousse(p, 0.35)
	Jeu.son("baffe", -1.0, 0.7)
	Jeu.vibre(45)
	if _mot <= 0.0:
		_mot = 1.4
		h.monde.destruction.texte(p + Vector3.UP * 2.4, ["TOC TOC !", "TÊTE DURE !", "PARDON !"].pick_random(), Color(1, 0.8, 0.35), 1.4)


func pose(_dt: float) -> void:
	var m := h._modele
	var t := Time.get_ticks_msec() * 0.001
	h._tete.scale = Vector3.ONE
	if plane:  # À plat ventre, bras tendus, les joues qui battent.
		h._bras[0].rotation = Vector3(0.1, 0, -1.6 + 0.12 * sin(t * 9.0))
		h._bras[1].rotation = Vector3(0.1, 0, 1.6 + 0.12 * sin(t * 9.0 + 1.0))
		h._prise.rotation.x = 0.0
		h._jambes[0].rotation.x = -0.25 + 0.3 * sin(t * 11.0)
		h._jambes[1].rotation.x = -0.25 - 0.3 * sin(t * 11.0)
		h._tete.scale = Vector3(1.12 + 0.13 * sin(t * 47.0), 1.0 + 0.05 * sin(t * 39.0), 1.0)
		var virage := 0.0
		if h.entree.length() > 0.12:
			virage = clampf(angle_difference(h._cap, atan2(-_direction().x, -_direction().z)), -1.0, 1.0)
		m.rotation.z = lerpf(m.rotation.z, virage * 0.6, 0.5)
	elif mur >= 0.0:
		var s := sin(t * 26.0)
		h._jambes[0].rotation.x = s * 1.1
		h._jambes[1].rotation.x = -s * 1.1
		if not grimpe:  # Penché, les pieds vers le mur.
			m.rotation.z = 0.7 * signf(_le_long.cross(Vector3.UP).dot(_normale))
	elif _salto >= 0.0:
		var k := smoothstep(0.0, 1.0, _salto)
		var milieu := 0.95 * m.scale.y
		m.rotation = Vector3(-TAU * k, h._cap, 0)
		m.position = Vector3.UP * milieu - Basis.from_euler(m.rotation) * Vector3.UP * milieu
		for j in h._jambes:
			j.rotation.x = 1.5 * sin(k * PI)
		if _salto > 0.94:
			m.rotation.x = 0.0
			m.position = Vector3.ZERO
