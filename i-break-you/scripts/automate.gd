class_name Automate
extends Node3D
## Le corps mécanique du héros (modèle 3D Builds). Il ne décide de rien : à chaque image il lit ce que
## fait heros.gd et place ses os. Mains et pieds visent un point, coudes et genoux suivent.
## Tout est calculé dans le repère de Heros._modele : pieds à 0, regard vers -Z, taille d'un héros débutant.

const MODELE := "res://modeles/automate.glb"
const BRAS := 0.38
const AVBRAS := 0.34
const CUISSE := 0.37
const TIBIA := 0.34
const CHEVILLE := 0.09
const EPAULE := Vector3(0.512, 0.54, 0)  ## Depuis la taille, côté droit.
const DOS := 0.112  ## La rotule du bas du dos, au-dessus des hanches.
const VENTRE := 0.128  ## Du bas du dos à la taille.
const AILE := 0.034  ## L'axe de chaque aile du bassin, à côté du milieu.
const HANCHES := 0.168
const CAPE := 0.72  ## Raccourcie : elle laisse voir le bassin.
const PANS := [0.225, 0.225, 0.215]  ## Longueur des pans mobiles de la cape.
const SONNE := 18.0  ## Au repos, le ressort se détend puis se remonte.

var h: Heros
var _gab := {}
var _os := {}  ## Nœuds uniques.
var _cotes: Array[Dictionary] = [{}, {}]  ## 0 : gauche, 1 : droite.
var _rallonge: Array[Node3D] = []

# Ce que demande l'animation, puis ce qui est montré (adouci).
var mains := [Vector3.ZERO, Vector3.ZERO]  ## Poignets, dans le repère du torse.
var coudes := [Vector3.BACK, Vector3.BACK]
var pieds := [Vector3.ZERO, Vector3.ZERO]  ## Chevilles.
var genoux := [Vector3.FORWARD, Vector3.FORWARD]
var plie := [0.0, 0.0]  ## Pointe du pied vers le bas.
var tourne := [0.0, 0.0]
var orteil := [0.0, 0.0]
var allonge := [0.0, 0.0]  ## Le poing jaillit de l'avant-bras.
var arme_dir := Vector3(0, 0.6, 0.8)  ## Du poing vers la tête de l'arme, dans le repère du torse.
var bassin := Vector3.ZERO  ## Écart avec la position debout.
var bassin_r := Vector3.ZERO
var torse_r := Vector3.ZERO
var ventre_r := Vector3.ZERO  ## En plus de la moitié du mouvement du torse.
var aile := [0.0, 0.0]  ## Chaque aile du bassin, vers le haut.
var ferme := 1.0  ## Raideur du bassin et du dos : plus haute, elle suit un rythme rapide sans retard.
var tete_r := Vector3.ZERO
var bouche := 0.0
var sourcil := 0.0  ## -1 furieux, 1 étonné.
var regard := Vector2.ZERO
var cle := 0.0  ## Tours par seconde.
var vif := 16.0  ## Vitesse à laquelle les membres rejoignent leur pose.
var vif_pieds := 30.0

var _m := [Vector3(-0.6, -0.2, 0), Vector3(0.6, -0.2, 0)]
var _c := [Vector3.BACK, Vector3.BACK]
var _p := [Vector3(-0.2, 0.09, 0), Vector3(0.2, 0.09, 0)]
var _g := [Vector3.FORWARD, Vector3.FORWARD]
var _pl := [0.0, 0.0]
var _to := [0.0, 0.0]
var _or := [0.0, 0.0]
var _al := [0.0, 0.0]
var _ad := Vector3(0, 0.6, 0.8)
var _hauteur := Ressort.new(20.0, 0.42)
var _corps := Ressort.new(15.0, 0.55)
var _ailes := Ressort.new(24.0, 0.38)
var _ventre := Ressort.new(22.0, 0.45)
var _taille := Ressort.new(19.0, 0.5)
var _tete := Ressort.new(17.0, 0.4)
var _bouche := 0.0
var _sourcil := 0.0
var _regard := Vector2.ZERO
var _cle := 0.0
var _cle_v := 0.0
var _phase := 0.0
var _repos := 0.0
var _etait_au_sol := true
var _chute := 0.0
var _cap := 0.0
var _vire := 0.0
var _vit := Vector3.ZERO
var _pousse := Vector3.ZERO
var _t := 0.0
var _pts: Array[Vector3] = []
var _avant: Array[Vector3] = []
var humeur := 0.0  ## Pendant une cinématique : -1 furieux, 1 ébahi, le nez en l'air.
var geste := Callable()  ## Dans un film : retouche la pose voulue, juste avant de la prendre.
var eteint := false  ## À la décharge : les yeux fermés, plus un souffle. Il pend, ou il gît (Heros.gisant).
var tour_cle := 0.0  ## Éteint, c'est quelqu'un d'autre qui tourne sa clé : tours par seconde.
var perchoir := Node3D.new()  ## Sur l'épaule gauche, bien à plat : la place d'un chaton.


## Un ressort amorti : il dépasse un peu sa cible avant de se calmer.
class Ressort:
	var x := Vector3.ZERO
	var v := Vector3.ZERO
	var w: float
	var z: float

	func _init(raideur: float, amorti: float) -> void:
		w = raideur
		z = amorti

	func suit(but: Vector3, dt: float) -> Vector3:
		var n := clampi(ceili(dt * 120.0), 1, 8)
		var d := minf(dt, 0.066) / n
		for i in n:
			v += ((but - x) * w * w - v * 2.0 * z * w) * d
			x += v * d
		return x


func _init(heros: Heros) -> void:
	h = heros
	name = "Automate"


func _ready() -> void:
	var modele: Node3D = (load(MODELE) as PackedScene).instantiate()
	for piece: MeshInstance3D in modele.find_children("*", "MeshInstance3D"):
		var double := piece.position.x < -0.01
		for k in (2 if double else 1):
			var n := Node3D.new()
			var m := MeshInstance3D.new()
			m.mesh = _maille(piece.mesh, k == 1)
			if m.mesh.get_aabb().size.length() < 0.3:  # Un rivet, un œil : son ombre se perd dans celle du reste.
				m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			n.add_child(m)
			add_child(n)
			if double:
				_cotes[k][str(piece.name)] = n
			else:
				_os[str(piece.name)] = n
	modele.free()
	for k in 2:  # Le poing monté sur ressort : une tige en trois morceaux, rangée dans l'avant-bras.
		var f := Formes.new().lisse()
		for i in 3:
			f.cylindre(0.062 - 0.013 * i, 0.062 - 0.013 * i, 0.36, Vector3(0, -0.17 - 0.32 * i, 0), Color(1.0, 0.79, 0.24) if i % 2 else Color(0.55, 0.59, 0.67), Vector3.ZERO, 5)
		var r := f.noeud()
		add_child(r)
		r.visible = false
		_rallonge.append(r)
	_equipe()
	add_child(perchoir)


## Le côté droit est l'image du gauche dans un miroir : on retourne aussi le sens des triangles.
static func _maille(m: Mesh, miroir: bool) -> ArrayMesh:
	var f := Formes.new()
	for s in m.get_surface_count():
		f.surface(m, s, (m.surface_get_material(s) as BaseMaterial3D).albedo_color)
	if miroir:
		var x := Vector3(-1, 1, 1)
		for i in range(0, f._sommets.size(), 3):
			var a := f._sommets[i + 1]
			var b := f._normales[i + 1]
			f._sommets[i] *= x
			f._normales[i] *= x
			f._sommets[i + 1] = f._sommets[i + 2] * x
			f._normales[i + 1] = f._normales[i + 2] * x
			f._sommets[i + 2] = a * x
			f._normales[i + 2] = b * x
	return f.maillage()


## L'arme, celle rangée dans le dos, le casque et les chaussures suivent les os.
func _equipe() -> void:
	_fixe(h._prise, _cotes[1].main, Vector3(0, -0.78, 0))
	_fixe(h._casque, _os.tete, Vector3.ZERO)
	_fixe(h.grimpe._dos, _os.torse, Vector3(-0.35, 0.75, 0.5))
	h.grimpe._dos.rotation.z = 0.55
	for k in 2:  # Sur la pièce elle-même et non sur son os, pour grossir avec le pied.
		_fixe(h._chausses[k], _cotes[k].pied.get_child(0), Vector3.ZERO)
		_fixe(h._chausses[k + 2], _cotes[k].orteils.get_child(0), Vector3.ZERO)


func _fixe(n: Node3D, os: Node3D, ou: Vector3) -> void:
	os.add_child(n)
	n.position = ou


# ------------------------------------------------------------------ outils

static func _doux(vitesse: float, dt: float) -> float:
	return 1.0 - exp(-vitesse * dt)


static func _cote(k: int) -> float:
	return -1.0 if k == 0 else 1.0


## Un bras donné par ses angles : épaule (x vers l'avant, z vers le côté), puis coude.
func _bras_angles(k: int, r: Vector3, coude := 0.35) -> void:
	var b := Basis.from_euler(r)
	var haut := b * Vector3.DOWN
	var bas := b * Basis(Vector3.RIGHT, coude) * Vector3.DOWN
	mains[k] = _epaule(k) + haut * BRAS * _long() + bas * AVBRAS * _long()
	coudes[k] = (haut - bas + b * Vector3.BACK * 0.2).normalized()


func _jambe_angles(k: int, avant: float, genou: float, cote := 0.0) -> void:
	var b := Basis.from_euler(Vector3(avant, 0, cote * _cote(k)))
	var l: float = _gab.jambe
	pieds[k] = _hanche(k) + b * (Vector3.DOWN * CUISSE * l + Basis(Vector3.RIGHT, -genou) * Vector3.DOWN * TIBIA * l)
	genoux[k] = b * Vector3(0, -0.3, -1)
	plie[k] = genou - avant + 0.5
	orteil[k] = 0.0


## Les mesures données par les caractéristiques, forcées : une brute aux gros bras, même au niveau 1.
func _carre() -> void:
	var g := h._gab
	_gab = {"bras": 1.45 * pow(g.bras, 0.9), "long": g.long * 1.06, "poing": 1.4 * pow(h._grosseur * g.poing, 0.6),  # Gros, sans cacher tout le reste au niveau maximum.
		"torse": g.torse * Vector3(1.33, 1.08, 1.25), "cuisse": g.cuisse * 1.35, "jambe": g.jambe}


func _long() -> float:
	return _gab.long


func _debout() -> float:
	return CHEVILLE + (CUISSE + TIBIA) * float(_gab.jambe) * 0.985


func _epaule(k: int) -> Vector3:
	var t: Vector3 = _gab.torse
	return Vector3((EPAULE.x * t.x + 0.1 * (_gab.bras - 1.0)) * _cote(k), EPAULE.y * t.y, 0)


func _hanche(k: int) -> Vector3:
	return Vector3(_ecart() * _cote(k), _debout(), 0) + bassin


func _ecart() -> float:
	return HANCHES + 0.1 * (_gab.cuisse - 1.0)


## Hauteur du sol sous un point voisin, sur une pente.
func _pente(p: Vector3) -> float:
	if not h.is_on_floor():
		return 0.0
	var n := Basis(Vector3.UP, h._modele.rotation.y).inverse() * h.get_floor_normal()
	return clampf(-(n.x * p.x + n.z * p.z) / maxf(n.y, 0.4), -0.35, 0.35)


# ------------------------------------------------------------------ poses

func pose(dt: float) -> void:
	_t += dt
	_carre()
	var ech := maxf(h._modele.scale.y, 0.1)
	var v := Basis(Vector3.UP, h._modele.rotation.y).inverse() * h.velocity / ech
	var tour := angle_difference(_cap, h._modele.rotation.y) / maxf(dt, 0.001)
	_cap = h._modele.rotation.y
	_vire = lerpf(_vire, clampf(tour, -6.0, 6.0) if h._pouvoir != Pouvoirs.P.TOUPIE else 0.0, _doux(9.0, dt))
	_pousse = _pousse.lerp((v - _vit) / maxf(dt, 0.001), _doux(8.0, dt))
	_vit = v
	vif = 16.0
	vif_pieds = 30.0
	allonge = [0.0, 0.0]
	tourne = [0.0, 0.0]
	bouche = 0.12
	sourcil = 0.0
	regard = Vector2(clampf(-_vire * 0.25, -1, 1), 0)
	cle = 0.25
	_neutre()
	if eteint:
		_pend_mort()
	elif h.panne.active():
		h.panne.pose(self)
	elif h.planche.active:
		_planche(v)
	elif h.grimpe.accroche():
		_grimpe()
	elif h.nage.actif:
		_nage(v)
	elif h.envol.vole or h.envol.meteore >= 0.0:
		_vole(v)
	elif h._roule >= 0.0 or h.acro._salto >= 0.0:
		_boule()
	elif h._pouvoir >= 0:
		_pouvoir()
	elif h.acro.plane:
		_plane()
	elif h._au_sol:
		var plat := Vector3(v.x, 0, v.z)
		_marche(plat, clampf(plat.length() / 1.6, 0.0, 1.0))
	else:
		_en_l_air(v)
	if not h.planche.active and h._au_sol and not _etait_au_sol:
		_hauteur.v.y -= clampf(-_chute * 0.3, 0.8, 5.0)  # Les genoux encaissent, les ailes du bassin aussi.
		_hauteur.v.z += clampf(-_chute * 0.12, 0.3, 1.8)
		_ailes.v += Vector3(1, 1, 0) * clampf(-_chute * 0.7, 2.0, 9.0)
		_corps.v.x -= clampf(-_chute * 0.25, 0.5, 4.0)
		_taille.v.x -= clampf(-_chute * 0.35, 0.5, 5.0)
		_tete.v.x -= clampf(-_chute * 0.5, 0.5, 7.0)
	_etait_au_sol = h._au_sol
	_chute = v.y
	_haut_du_corps()
	if h._etourdi > 0.0 and h._pouvoir < 0:
		tete_r += Vector3(cos(_t * 11.0), 0, sin(_t * 11.0)) * 0.35 * minf(1.0, h._etourdi)
		regard = Vector2(cos(_t * 14.0), sin(_t * 14.0))
		sourcil = 0.9
	if humeur != 0.0:
		sourcil = humeur
		bouche = maxf(bouche, 0.7 * humeur)
		tete_r = Vector3(0.45 * maxf(humeur, 0.0), 0, 0)
		regard = Vector2(0, maxf(humeur, 0.0))
	if geste.is_valid():
		geste.call()
	_place(dt)
	_cape(dt, ech)
	h.panne.disperse(self, dt)


## Personne à l'intérieur : la tête tombe, les bras pendent.
func _pend_mort() -> void:
	_repos = 0.0
	var couche := h.gisant > 0.5
	if not couche:
		torse_r = Vector3(-0.5, 0, 0.05)
		tete_r = Vector3(-0.5, 0, 0.14)
		bassin.y -= 0.05
	else:
		tete_r = Vector3(0, 0.4, 0)
	for k in 2:
		_bras_angles(k, Vector3(0.0 if couche else 0.5, 0, (0.4 if couche else 0.08) * _cote(k)), 0.15)
		if couche:
			_jambe_angles(k, 0.03, 0.1, 0.16)
	cle = tour_cle
	bouche = 0.3


## Un bras en moins, tant qu'Odile ne l'a pas retrouvé.
func montre_bras(k: int, oui: bool) -> void:
	for nom: String in ["bras", "muscle_bras", "verin_bras", "tige_bras", "avbras", "muscle_avbras", "main"]:
		_cotes[k][nom].visible = oui


func _neutre() -> void:
	bassin = Vector3.ZERO
	bassin_r = Vector3.ZERO
	torse_r = Vector3.ZERO
	ventre_r = Vector3.ZERO
	aile = [0.0, 0.0]
	ferme = 1.0
	tete_r = Vector3.ZERO
	for k in 2:
		var s := _cote(k)
		_bras_angles(k, Vector3(0.12, 0, 0.16 * s), 0.55)
		pieds[k] = Vector3((_ecart() + 0.05) * s, CHEVILLE, 0.03 * s)
		genoux[k] = Vector3(0.25 * s, 0, -1)
		tourne[k] = -0.22 * s
		plie[k] = 0.0
		orteil[k] = 0.0


## Marche et course : un pied pousse le sol pendant que l'autre passe devant. Le pied posé recule
## exactement à la vitesse du héros, donc il ne glisse pas.
func _marche(v: Vector3, poids: float) -> void:
	var dt := get_process_delta_time()
	var allure := v.length()
	var course := smoothstep(2.0, 6.5, allure)
	if poids <= 0.02:
		_attend(dt)
		return
	_repos = 0.0
	var dir := v / maxf(allure, 0.01)
	var recul := dir.z > 0.35  # À reculons, face à une cible.
	var jambe: float = _gab.jambe
	var pas := lerpf(0.5, 0.98, course) * jambe  # Chemin d'un pied posé.
	var fonce := h.sprint * course
	var pose_ := lerpf(lerpf(0.58, 0.27, course), 0.17, fonce)  # Part du temps où il touche le sol.
	pas *= 1.0 + 0.1 * fonce
	_phase = fposmod(_phase + dt * maxf(allure, 0.8) * pose_ / pas, 1.0)
	for k in 2:
		var s := _cote(k)
		var u := fposmod(_phase + 0.5 * k, 1.0)
		var loin: float
		var haut := 0.0
		var pointe := 0.0
		var pli := 0.0
		if u < pose_:
			var a := u / pose_
			loin = lerpf(0.5, -0.5, a) * pas
			pointe = lerpf(-0.3, 0.0, smoothstep(0.0, 0.25, a)) + smoothstep(0.55, 1.0, a) * lerpf(0.5, 0.95, course)
			pli = smoothstep(0.55, 1.0, a) * 0.6
		else:
			var a := (u - pose_) / (1.0 - pose_)
			loin = lerpf(-0.5, 0.5, smoothstep(0.0, 1.0, a) * 1.12 - 0.12 * a * a) * pas
			haut = sin(pow(a, 0.75) * PI) * lerpf(0.13, 0.42, course)
			pointe = lerpf(lerpf(0.5, 1.25, course), -0.3, smoothstep(0.1, 0.8, a))
			pli = 0.3 * (1.0 - a)
		if recul:
			pointe *= -0.4
		var p := Vector3((_ecart() * lerpf(1.0, 0.7, course)) * s, 0, 0) + dir * loin
		# Quand le talon se lève, la cheville tourne autour de la pointe du pied.
		var leve := maxf(pointe, 0.0) if u < pose_ else 0.0
		p.y = CHEVILLE + haut + sin(leve) * 0.13 + _pente(p)
		p.z -= (1.0 - cos(leve)) * 0.1
		pieds[k] = pieds[k].lerp(p, poids)
		plie[k] = pointe * poids
		orteil[k] = pli * poids
		tourne[k] = -0.12 * s
		genoux[k] = Vector3(0.12 * s, 0.1, -1)
	vif_pieds = 90.0
	# Le bassin mène : l'aile de la jambe d'appui est poussée vers le haut, l'autre tombe avec le pied qui passe.
	# Il se porte au-dessus du pied posé, tourne avec le pas, et le dos fait un S pour garder les épaules droites.
	ferme = 2.6
	var bal := _phase * TAU
	var appui := cos(bal - pose_ * PI)  # 1 : tout le poids sur le pied gauche.
	var rebond := cos((_phase - pose_ * 0.5) * 2.0 * TAU)
	var vrille := cos(bal) * poids  # 1 : pied gauche devant.
	bassin.y = (-0.05 - 0.05 * course - rebond * lerpf(0.02, 0.065, course)) * poids
	bassin.x = -appui * lerpf(0.085, 0.035, course) * poids
	bassin_r = Vector3((-0.12 * course + rebond * lerpf(0.05, 0.12, course)) * poids, -vrille * lerpf(0.32, 0.5, course), -appui * lerpf(0.12, 0.08, course) * poids)
	for k in 2:
		aile[k] = -_cote(k) * appui * lerpf(0.2, 0.24, course) * poids
	ventre_r = Vector3(-rebond * 0.05 * course, 0, appui * lerpf(0.09, 0.05, course) * poids)
	torse_r = Vector3(lerpf(-0.05, -0.2, course) * poids * (-0.5 if recul else 1.0) - rebond * 0.07 * course, vrille * lerpf(0.5, 0.85, course), appui * lerpf(0.17, 0.12, course) * poids)
	torse_r.x -= clampf(-_pousse.z * 0.012, -0.35, 0.3)
	torse_r.x -= 0.3 * fonce  # En sprint, il fonce tête en avant.
	bassin_r.x -= 0.12 * fonce
	var penche := clampf(_vire * allure * 0.008, -0.38, 0.38)
	bassin_r.z += penche * 0.7
	torse_r.z += penche * 0.5
	tete_r = Vector3(-bassin_r.x - torse_r.x + 0.03 * rebond, -(bassin_r.y + torse_r.y) + clampf(_vire * 0.09, -0.5, 0.5), -(bassin_r.z + torse_r.z) + penche * 0.3)
	for k in 2:
		var s := _cote(k)
		var a := vrille * s  # Le bras part à l'opposé de la jambe.
		_bras_angles(k, Vector3(lerpf(0.1, 0.25, course) + a * lerpf(0.5, 1.15, course), 0, (0.2 + 0.12 * course) * s), lerpf(0.5, 1.45 + 0.35 * a, course))
	bouche = 0.12 + 0.22 * course * (0.5 + 0.5 * rebond) + 0.5 * fonce
	sourcil = -0.8 * fonce
	cle = 0.4 + allure * 0.14
	if h._bouscule > 0.0:
		_moulinets(1.0)


## Immobile, il respire ; puis son ressort se détend, il pique du nez, et la clé le remonte.
func _attend(dt: float) -> void:
	_repos += dt
	var r := sin(_t * 1.9)
	# Le poids sur une jambe, puis sur l'autre : cette hanche sort et monte, l'autre genou se relâche.
	var balance := smoothstep(-0.35, 0.35, sin(_t * 0.9)) * 2.0 - 1.0  # 1 : à droite.
	bassin = Vector3(balance * 0.075, -0.045 + r * 0.007, 0)
	bassin_r = Vector3(0, balance * 0.14, balance * 0.09)
	for k in 2:
		aile[k] = _cote(k) * balance * 0.17
	ventre_r = Vector3(0, 0, -balance * 0.08)
	torse_r = Vector3(0.03 + r * 0.03, -balance * 0.16, -balance * 0.15)
	var libre := 0 if balance > 0.0 else 1
	pieds[libre] += Vector3(0.03 * _cote(libre), 0, -0.07) * absf(balance)
	tourne[libre] -= 0.25 * _cote(libre) * absf(balance)
	var rond := smoothstep(4.0, 4.5, _repos) * (1.0 - smoothstep(6.8, 7.3, _repos))
	if rond > 0.0:  # Il s'ennuie : il se dérouille les hanches, mains sur la ceinture.
		var a := (_repos - 4.0) * 5.2
		bassin = bassin.lerp(Vector3(0.12 * cos(a), -0.08, 0.1 * sin(a)), rond)
		bassin_r = bassin_r.lerp(Vector3(0.2 * sin(a), 0, 0.2 * cos(a)), rond)
		ventre_r = ventre_r.lerp(Vector3(-0.1 * sin(a), 0, -0.1 * cos(a)), rond)
		torse_r = torse_r.lerp(Vector3(-0.24 * sin(a), 0, -0.24 * cos(a)), rond)
		for k in 2:
			aile[k] = lerpf(aile[k], 0.22 * cos(a) * _cote(k), rond)
	for k in 2:
		_bras_angles(k, Vector3(0.1 + r * 0.05, 0, (0.24 + r * 0.03) * _cote(k)), 0.5 + 0.06 * r)
		pieds[k].y += _pente(pieds[k])
	if rond > 0.0:
		for k in 2:
			if k == 0 or not _porte_arme():
				mains[k] = mains[k].lerp(_epaule(k) + Vector3(-0.08 * _cote(k), -0.6, -0.06), rond)
				coudes[k] = coudes[k].lerp(Vector3(_cote(k), 0, 0.35), rond)
	var coup := sin(floorf(_t / 1.7) * 12.9898) * 0.55 if fposmod(_t, 6.8) > 3.4 else 0.0  # Un coup d'œil de côté.
	tete_r = Vector3(-r * 0.02, coup, 0)
	regard = Vector2(-coup * 1.6, 0)
	if h.charge > 0.0 or h._frappe >= 0.0 or h.a_couvert or h.porte or h._arrachage > 0.0 or h.fardeau.occupe():
		_repos = 0.0
	var c := fposmod(_repos, SONNE)
	if _repos > SONNE * 0.6 and c > SONNE * 0.6:
		var mou := smoothstep(SONNE * 0.6, SONNE * 0.82, c) * (1.0 - smoothstep(SONNE * 0.955, SONNE * 0.965, c))
		bassin.y -= 0.12 * mou
		torse_r = torse_r.lerp(Vector3(-0.75, 0, 0.1), mou)
		tete_r = tete_r.lerp(Vector3(-0.6, 0, 0.2), mou)
		for k in 2:
			mains[k] = mains[k].lerp(_epaule(k) + Vector3(0.02 * _cote(k), -0.6, -0.42), mou)
		bouche = 0.12 + 0.5 * mou
		sourcil = 0.6 * mou
		cle = 0.25 * (1.0 - mou) if c < SONNE * 0.86 else 3.5
		if c > SONNE * 0.86:  # On le remonte : il tressaute à chaque cran.
			torse_r.x += 0.05 * signf(sin(_t * 38.0))
	if h._accroupi > 0.0:
		var a := h._accroupi
		bassin.y -= 0.3 * a
		bassin.z += 0.16 * a
		bassin_r = bassin_r.lerp(Vector3(-0.3, 0, 0), a)  # Les fesses en arrière.
		aile = [0.18 * a, 0.18 * a]
		torse_r.x -= 0.3 * a
		tete_r.x += 0.35 * a
		pieds[0].z -= 0.16 * a
		pieds[1].z += 0.12 * a
		plie[1] = 0.6 * a
		for k in 2:
			mains[k] = mains[k].lerp(_epaule(k) + Vector3(-0.22 * _cote(k), -0.12, -0.42), a)
		sourcil = 0.7 * a


func _moulinets(force: float) -> void:
	for k in 2:
		var a := _t * 17.0 + k * PI * 0.8
		mains[k] = mains[k].lerp(_epaule(k) + Vector3(0.35 * _cote(k), 0.3 + 0.35 * sin(a), 0.4 * cos(a)), force)
		coudes[k] = Vector3(0.3 * _cote(k), -1, 0.3)
	bouche = 0.9
	sourcil = 1.0


func _en_l_air(v: Vector3) -> void:
	_repos = 0.0
	var monte := smoothstep(-2.0, 4.0, v.y)
	var chute := smoothstep(4.0, 16.0, -v.y)
	var file := clampf(-v.z * 0.03, 0.0, 0.3)
	bassin_r = Vector3(lerpf(-0.22, 0.12, monte) - file, 0.22 * monte, -0.1 * monte)  # La hanche monte avec le genou.
	aile = [lerpf(0.05, 0.24, monte), lerpf(0.05, -0.2, monte)]
	if chute > 0.0:
		bassin_r.z += 0.2 * chute * sin(_t * 15.0)
		aile[0] += 0.2 * chute * sin(_t * 15.0)
		aile[1] -= 0.2 * chute * sin(_t * 15.0)
	torse_r = Vector3(lerpf(0.12, -0.18, 1.0 - monte), -0.22 * monte, 0.1 * monte)
	tete_r.x = lerpf(-0.25, 0.2, monte)
	# Il monte un genou en avant ; il retombe jambes tendues, puis il pédale.
	_jambe_angles(0, lerpf(0.35, 1.75, monte) + 0.4 * chute * sin(_t * 15.0), lerpf(0.55, 1.95, monte), 0.1)
	_jambe_angles(1, lerpf(0.15, -0.5, monte) - 0.4 * chute * sin(_t * 15.0), lerpf(0.4, 0.5, monte), 0.1)
	vif_pieds = 14.0
	for k in 2:
		var s := _cote(k)
		_bras_angles(k, Vector3(lerpf(0.2, 2.3 if k == 1 else -0.5, monte), 0, lerpf(1.35, 0.5, monte) * s), 0.6)
	if chute > 0.05:
		_moulinets(chute)
	bouche = lerpf(0.75, 0.25, monte)
	sourcil = lerpf(0.9, 0.2, monte)


func _boule() -> void:
	var k_ := clampf(h._roule / Heros.ROULADE, 0.0, 1.0) if h._roule >= 0.0 else h.acro._salto
	var b := sin(minf(1.0, k_ * 1.1) * PI)
	bassin.y = -0.08 * b
	bassin_r.x = 0.35 * b
	aile = [0.22 * b, 0.22 * b]
	torse_r.x = -1.15 * b
	tete_r.x = -0.75 * b
	for k in 2:
		_jambe_angles(k, 2.05 * b + 0.1, 2.2 * b + 0.2, 0.12)
		mains[k] = mains[k].lerp(_epaule(k) + Vector3(-0.2 * _cote(k), -0.42, -0.5), b)
		coudes[k] = Vector3(_cote(k), 0, 0.3)
	vif = 26.0
	vif_pieds = 26.0
	bouche = 0.05
	sourcil = 0.7
	cle = 2.0


func _vole(v: Vector3) -> void:
	_repos = 0.0
	if h.envol.meteore >= 0.0:
		var part := smoothstep(0.2, 0.42, h.envol.meteore)  # Il se ramasse, puis se détend d'un coup.
		var bat := 0.16 * sin(_t * 30.0) * part
		for k in 2:
			var s := _cote(k)
			_bras_angles(k, Vector3(lerpf(0.5, 3.0, part), 0, 0.1 * s), lerpf(2.2, 0.08, part))
			_jambe_angles(k, lerpf(1.9, bat * s, part), lerpf(2.1, 0.2, part), 0.05)
		bassin_r = Vector3(0.3 * (1.0 - part), 0, bat * 0.6)
		torse_r.x = lerpf(-0.9, 0.12, part)
		tete_r.x = lerpf(-0.5, 0.5, part)
		vif = 26.0
		bouche = 0.1 + 0.9 * part
		sourcil = lerpf(-1.0, 1.0, part)
		cle = lerpf(-4.0, 6.0, part)
		return
	var file := clampf(v.length() * h._modele.scale.y / 30.0, 0.0, 1.0)
	torse_r = Vector3(0.12 * file, _vire * 0.05, 0)
	tete_r = Vector3(0.75 * file, _vire * 0.12, 0)
	# Un poing devant, l'autre sur la hanche. À l'arrêt, les deux.
	mains[0] = _epaule(0) + Vector3(0.14, -0.58, -0.05)
	coudes[0] = Vector3(-1, 0, 0.4)
	mains[1] = (_epaule(1) + Vector3(-0.14, -0.58, -0.05)).lerp(_epaule(1) + Vector3(-0.1, 0.71 * _long(), -0.06), smoothstep(0.1, 0.7, file))
	coudes[1] = Vector3(1, 0, 0.4)
	_jambe_angles(0, -0.08 * file + 0.07 * sin(_t * 5.0), lerpf(0.25, 0.1, file), 0.05)
	_jambe_angles(1, lerpf(0.55, 0.12, file) + 0.07 * sin(_t * 5.0 + 2.0), lerpf(1.15, 0.4, file), 0.05)
	vif = 9.0
	vif_pieds = 9.0
	bouche = 0.2 + 0.3 * file
	sourcil = -0.5 * file
	cle = 0.6 + 3.0 * file


func _nage(v: Vector3) -> void:
	_repos = 0.0
	var t := h.nage._brasse
	var file := clampf(Vector2(v.x, v.z).length() * h._modele.scale.y / 4.0, 0.0, 1.0)
	if h.nage.plonge:  # La brasse : les bras s'ouvrent et poussent, puis les jambes claquent comme une grenouille.
		file = maxf(file, clampf(absf(v.y) / 4.0, 0.0, 1.0))
		var c := fposmod(t * 0.17, 1.0)
		var tire := smoothstep(0.0, 0.45, c) * (1.0 - smoothstep(0.6, 0.85, c))
		var plie_ := smoothstep(0.3, 0.6, c) * (1.0 - smoothstep(0.62, 0.8, c))
		for k in 2:
			var s := _cote(k)
			_bras_angles(k, Vector3(lerpf(0.5, 2.95, file), 0, 0.12 * s).lerp(Vector3(1.0, 0, 1.25 * s), tire), 0.25 + 0.9 * tire * (1.0 - tire) * 2.0)
			_jambe_angles(k, 0.05 + 1.2 * plie_ * file, 0.25 + 1.7 * plie_ * file, 0.12 + 0.35 * plie_)
		torse_r.x = 0.1 - 0.15 * tire
		tete_r = Vector3(0.6 * file, 0, 0.06 * sin(t))
		bouche = 0.05  # Il gonfle les joues, par habitude.
		sourcil = 0.3
	else:  # Le crawl d'un héros qui n'a jamais pris de leçon ; sur place, il barbote.
		var gr := 1.0 - file
		for k in 2:
			var s := _cote(k)
			var a := fposmod(t * 1.15 + k * PI, TAU)
			var crawl := Vector3(3.0 - a, 0, 0.18 * s)
			_bras_angles(k, crawl.lerp(Vector3(1.0 + 0.25 * sin(t * 2.0 + k * PI), 0, 1.1 * s), gr), 0.25 + 0.5 * maxf(0.0, sin(a)) * file + 0.5 * gr)
			_jambe_angles(k, (0.05 + 0.42 * sin(t * 3.2 + k * PI)) * lerpf(1.0, 0.8, gr) + 0.35 * gr, 0.3 + 0.25 * sin(t * 3.2 + k * PI + 1.0) + 0.5 * gr, 0.08 + 0.12 * gr)
		torse_r = Vector3(0.18 * file, 0.28 * sin(t * 1.15) * file, 0)
		tete_r = Vector3(0.85 * file, 0.45 * sin(t * 1.15) * file, 0)
		bouche = 0.35 + 0.45 * maxf(0.0, sin(t * 1.15)) * file
		sourcil = -0.4 * file + 0.5 * gr
	vif = 18.0
	vif_pieds = 16.0
	cle = 0.8 + 3.0 * file


func _plane() -> void:
	tete_r = Vector3(0.75, 0, 0.05 * sin(_t * 40.0))
	torse_r.x = 0.15
	for k in 2:
		var s := _cote(k)
		_bras_angles(k, Vector3(0.1, 0, (1.55 + 0.14 * sin(_t * 9.0 + k)) * s), 0.12)
		_jambe_angles(k, -0.1 + 0.32 * sin(_t * 11.0 + k * PI), 0.35 + 0.25 * sin(_t * 11.0 + k * PI + 0.9), 0.1)
	bouche = 0.75 + 0.25 * sin(_t * 43.0)
	sourcil = 1.0


func _pouvoir() -> void:
	_repos = 0.0
	vif = 24.0
	match h._pouvoir:
		Pouvoirs.P.ROT:
			var prend := smoothstep(0.0, 0.3, h._pt) * (1.0 - smoothstep(0.31, 0.38, h._pt))
			var lache_ := smoothstep(0.31, 0.38, h._pt) * (1.0 - smoothstep(0.65, 0.9, h._pt))
			bassin = Vector3(0, -0.12 * lache_ - 0.05, 0.1 * prend - 0.12 * lache_)
			bassin_r.x = -0.25 * prend + 0.3 * lache_  # Le ventre se gonfle, puis pousse.
			ventre_r.x = 0.2 * prend - 0.1 * lache_
			torse_r.x = 0.55 * prend - 0.7 * lache_
			tete_r.x = 0.45 * prend + 0.25 * lache_
			for k in 2:
				var s := _cote(k)
				pieds[k] += Vector3(0.12 * s, 0, 0.1 * s)
				_bras_angles(k, Vector3(-0.5 - 0.5 * lache_, 0, (0.35 + 0.5 * lache_) * s), 0.8 - 0.5 * lache_)
			bouche = 0.15 * prend + 1.35 * lache_ * (1.0 + 0.1 * sin(_t * 60.0))
			sourcil = 0.8 * prend - 1.0 * lache_
			cle = 5.0 * lache_
		Pouvoirs.P.BOULE:
			tete_r.x = 0.35
			for k in 2:
				_bras_angles(k, Vector3(-0.35, 0, 0.25 * _cote(k)), 0.2)
				_jambe_angles(k, 0.5 * sin(_t * 28.0 + k * PI), 0.5, 0.05)
			sourcil = -1.0
			bouche = 0.0
		Pouvoirs.P.TOUPIE:
			for k in 2:
				_bras_angles(k, Vector3(0.05, 0, 1.5 * _cote(k)), 0.1)
			pieds[0] = Vector3(-0.05, CHEVILLE + 0.05, 0)
			plie[0] = 0.9
			_jambe_angles(1, 1.0, 1.9, 0.1)
			tete_r = Vector3(0.15 * sin(_t * 9.0), 0, 0.15 * cos(_t * 9.0))
			bouche = 0.8
			sourcil = 1.0
			cle = 8.0
		Pouvoirs.P.PLAT:
			for k in 2:
				_bras_angles(k, Vector3(0.3, 0, 1.75 * _cote(k)), 0.08)
				_jambe_angles(k, -0.15, 0.25, 0.4)
			tete_r.x = 0.5
			bouche = 0.9
			sourcil = 0.9


func _planche(v: Vector3) -> void:
	_repos = 0.0
	var pl := h.planche
	var libre := pl.en_air > 0.25
	bassin = Vector3(-0.02, -0.17 - 0.2 * pl._tasse - clampf(v.length() * 0.004, 0.0, 0.08) + 0.012 * sin(_t * 6.0), 0.02)
	bassin_r = Vector3(0, -0.95, 0)
	torse_r = Vector3(-0.3, 0.35, 0)
	tete_r = Vector3(0.12, 0.6, 0)
	pieds[0] = Vector3(-0.02, CHEVILLE, -0.37 - 0.3 * (_ecart() - HANCHES))
	pieds[1] = Vector3(0.03, CHEVILLE, 0.36 + 0.3 * (_ecart() - HANCHES))
	tourne = [-0.75, -1.35]
	genoux = [Vector3(0.75, 0.1, -0.85), Vector3(1.0, 0.1, 0.1)]
	vif_pieds = 40.0
	# Le bassin part dans le virage, le buste reste au-dessus de la planche et les bras rattrapent.
	bassin.x += pl._penche * 0.16
	bassin_r.x += pl._penche * 0.22
	bassin_r.z = 0.05 * sin(_t * 3.0)
	aile = [0.12 + 0.12 * pl._penche + 0.3 * pl._tasse, 0.12 - 0.12 * pl._penche + 0.3 * pl._tasse]
	torse_r.x += pl._penche * 0.45
	var ouf := sin(_t * (16.0 if libre else 3.5)) * (0.4 if libre else 0.1)
	for k in 2:
		var s := _cote(k)
		if h.monde.livraisons.active >= 0:  # Il tient sa cargaison du bout des doigts.
			_bras_angles(k, Vector3(0.5, 0, (2.45 + 0.05 * sin(_t * 9.0 + k)) * s), 0.55)
			continue
		_bras_angles(k, Vector3(0.35, 0, (1.05 + ouf * s + pl._penche * s * 0.8) * s), 0.55)
	vif = 11.0
	bouche = 0.75 if libre or pl.pousse else 0.25
	sourcil = 0.8 if libre else (-0.6 if pl.pousse else 0.0)
	cle = 0.5 + v.length() * 0.12


func _grimpe() -> void:
	_repos = 0.0
	var gr := h.grimpe
	vif = 22.0
	vif_pieds = 18.0
	match gr.etat:
		Grimpe.E.REBORD:
			var b := sin(gr._pas * 5.0)
			bassin_r = Vector3(0, 0.12 * sin(_t * 1.6), 0.15 * sin(_t * 1.6))
			torse_r.z = -0.15 * sin(_t * 1.6)
			for k in 2:
				var s := _cote(k)
				_main_modele(k, Vector3((0.36 + 0.07 * b * s) * s, 2.02, -0.52))
				coudes[k] = Vector3(0.7 * s, -1, 0.3)
				pieds[k] = Vector3(0.2 * s, 0.24 + 0.05 * sin(_t * 3.0 + k * PI), -0.24)
				plie[k] = -0.35
			tete_r.x = 0.45
			bouche = 0.3
			sourcil = 0.5
		Grimpe.E.PRISE:
			var c := sin(gr._pas * 3.2)
			bassin = Vector3(0.05 * c, 0, 0.02)
			bassin_r = Vector3(0, -0.22 * c, 0.2 * c)
			aile = [-0.2 * c, 0.2 * c]
			torse_r = Vector3(0, 0.32 * c, -0.24 * c)
			for k in 2:
				var s := _cote(k)
				_main_modele(k, Vector3(0.3 * s, 1.78 - 0.26 * c * s, -0.52))
				coudes[k] = Vector3(0.9 * s, -0.8, 0.5)
				pieds[k] = Vector3(0.24 * s, 0.36 + 0.24 * c * s, -0.36)
				genoux[k] = Vector3(0.8 * s, 0.2, -0.7)
				plie[k] = -0.2
			tete_r.x = 0.4
		Grimpe.E.CORDE:
			var elan := clampf(gr.corde.vit.dot(h.avant()) / 12.0, -1.0, 1.0)
			_main_modele(0, Vector3(-0.05, 1.86, -0.05))
			_main_modele(1, Vector3(0.05, 2.1, -0.02))
			coudes = [Vector3(-1, -0.5, 0.2), Vector3(1, -0.5, 0.2)]
			torse_r = Vector3(0.2 * elan, 0, 0)
			for k in 2:
				_jambe_angles(k, 0.95 * elan + 0.25 * _cote(k), 0.35 + 0.8 * maxf(-elan, 0.0), 0.05)
			bouche = 1.0
			sourcil = 0.6
		Grimpe.E.MONTE:
			var k_ := clampf(gr._t / 0.34, 0.0, 1.0)
			torse_r.x = -0.55 * sin(k_ * PI)
			for k in 2:
				var s := _cote(k)
				_main_modele(k, Vector3(0.38 * s, lerpf(2.0, 0.75, smoothstep(0.0, 0.8, k_)), lerpf(-0.5, -0.3, k_)))
				coudes[k] = Vector3(s, 0.6, 0.5)
			_jambe_angles(0, 1.9 * sin(k_ * PI), 1.9 * sin(k_ * PI), 0.2)
			_jambe_angles(1, 0.3 * sin(k_ * PI), 0.4, 0.05)
			bouche = 0.05
			sourcil = -0.7
			vif = 40.0


## Un point donné dans le repère du modèle, pour une main.
func _main_modele(k: int, p: Vector3) -> void:
	mains[k] = _repere_torse(bassin, bassin_r, torse_r, ventre_r).affine_inverse() * p


## Le dos plie à deux endroits : le bas du dos, puis la taille.
func _repere_ventre(b: Vector3, br: Vector3, tr: Vector3, vr: Vector3) -> Transform3D:
	var o := Transform3D(Basis.from_euler(br), Vector3(0, _debout(), 0) + b)
	return o * Transform3D(Basis.from_euler(tr * 0.5 + vr), Vector3(0, DOS, 0))


func _repere_torse(b: Vector3, br: Vector3, tr: Vector3, vr: Vector3) -> Transform3D:
	var v := _repere_ventre(b, br, tr, vr)
	return Transform3D(Basis.from_euler(br) * Basis.from_euler(tr), v * Vector3(0, VENTRE, 0))


func _porte_arme() -> bool:
	return h._prise.visible and h._arme_vue != Puissance.Arme.POINGS and h._arme_vue >= 0


## Par-dessus la posture : ce que font les mains quand il cogne, arme, tire ou porte.
func _haut_du_corps() -> void:
	if h.panne.active():  # Ses bras pendent : c'est panne.gd qui les tient.
		h._prise.visible = h.panne.r >= 0.0 or h.panne.t < Panne.CASSE
		return
	var occupe := h.grimpe.accroche() or h._roule >= 0.0 or h.sieste > 0.0 or h.acro._salto >= 0.0 or h._pouvoir >= 0
	h._prise.visible = not h.mains_vides and h._arrachage <= 0.0 and h.porte == null and not h.grimpe.accroche() and not h.fardeau.occupe() and h.monde.livraisons.active < 0 and (not h.nage.actif or h._frappe >= 0.0 or h.charge > 0.0)
	var arme := _porte_arme()
	if arme:  # Au repos, elle est posée sur l'épaule.
		arme_dir = Vector3(0.12, 0.55, 0.83)
		if not occupe or h._pouvoir < 0:
			var bond := 0.04 * sin(_phase * TAU * 2.0) if h._au_sol and _repos <= 0.0 else 0.0
			mains[1] = _epaule(1) + Vector3(0.0, -0.2 + bond, -0.36)
			coudes[1] = Vector3(0.6, -1, 0.1)
		if h._pouvoir == Pouvoirs.P.TOUPIE:
			mains[1] = _epaule(1) + Vector3(0.7, 0, 0)
			arme_dir = Vector3(1, 0, 0)
		elif h.envol.vole or h.envol.meteore >= 0.0:
			mains[1] = _epaule(1) + Vector3(-0.1, 0.7, -0.06)
			arme_dir = Vector3(0, 1, 0.1)
	if h.fardeau.occupe() or h.porte or h._arrachage > 0.0:
		_porte()
		return
	if occupe:
		return
	if h._ecrase and not h.envol.vole and h.envol.meteore < 0.0:
		_pique(arme)
	elif h._frappe >= 0.0:
		_repos = 0.0
		var a := clampf(h._frappe / h._duree, 0.0, 1.0)
		if h._fauche:
			_fauche(a, arme)
		elif arme:
			_abat(a)
		else:
			_poing(a)
	elif h.charge > 0.0:
		_arme_le_coup(arme)
	elif h._plante >= 0.0:
		_se_plante(arme)


## Le plongeon : il se ramasse, tourne sur lui-même, s'ouvre, puis abat tout ce qu'il a juste avant le sol.
func _pique(arme: bool) -> void:
	var haut := h.position.y - h.monde.sol_sous(h.position)
	var arrive := 1.0 - smoothstep(0.03, 0.1, haut / maxf(-h.velocity.y, 1.0)) if h.velocity.y < 0.0 else 0.0
	var boule := smoothstep(0.0, 0.08, h._pique) * (1.0 - smoothstep(0.16, 0.3, h._pique)) * (1.0 - arrive)
	var leve := smoothstep(0.0, 0.13, h._pique)
	for k in 2:
		_jambe_angles(k, lerpf(0.75 if k == 0 else -0.35, 1.9, boule), lerpf(1.2 if k == 0 else 1.0, 2.2, boule), 0.12)
	bassin_r = Vector3(0.3 * boule - 0.3 * arrive, 0, 0)
	torse_r = Vector3(-0.9 * boule + 0.4 * leve * (1.0 - boule), 0, 0)
	tete_r = Vector3(0.3 - 0.8 * boule, 0, 0)
	if arme:
		_abat(lerpf(0.3 * leve, 0.46, arrive))
	else:  # Les deux poings au-dessus de la tête.
		torse_r.x -= 0.9 * arrive
		for k in 2:
			_bras_angles(k, Vector3(lerpf(3.3 * leve, 1.2, arrive), 0, -0.12 * _cote(k)), lerpf(0.7, 0.1, arrive))
	vif = 45.0
	vif_pieds = 26.0
	bouche = 1.0 - boule
	sourcil = -1.0
	cle = 5.0


## Fiché dans le sol, un genou à terre, avant de se relever.
func _se_plante(arme: bool) -> void:
	_repos = 0.0
	var t := h._plante / h._plante_duree
	var w := 1.0 - smoothstep(0.42, 0.95, t)
	bassin.y -= (0.1 if arme else 0.3) * w
	if arme:
		_abat(lerpf(0.5, 1.0, smoothstep(0.35, 1.0, t)))
		torse_r.x += 0.22 * w
		arme_dir = arme_dir.lerp(Vector3(0, 0.75, -1), w)  # La tête de la masse reste posée devant lui, pas sous terre.
	else:
		pieds[0] = pieds[0].lerp(Vector3(-_ecart() - 0.12, CHEVILLE, -0.3), w)
		pieds[1] = pieds[1].lerp(Vector3(_ecart() + 0.04, CHEVILLE, 0.36), w)
		plie[1] = 0.75 * w
		orteil[1] = 0.7 * w
		bassin_r = Vector3(-0.3, 0.25, 0) * w
		torse_r = Vector3(-0.62, 0.3, 0) * w
		# Le poing droit s'enfonce dans le sol, l'autre bras part en arrière.
		var bas := Basis(Vector3.RIGHT, 1.05 * w) * Vector3.DOWN
		mains[1] = mains[1].lerp(_epaule(1) + bas * 0.6 * _long() + Vector3(-0.12, 0, 0), w)
		coudes[1] = Vector3(1, 0.1, 0.3)
		mains[0] = mains[0].lerp(_epaule(0) + Vector3(-0.35, -0.1, 0.55), w)
		coudes[0] = Vector3(-0.6, 0.6, 0.3)
		vif = 45.0
	# Il garde la tête basse, puis relève les yeux.
	tete_r = Vector3(lerpf(-0.35, 0.75, smoothstep(0.2, 0.45, t)) * w, 0, 0)
	bouche = 0.1 + 0.5 * w * smoothstep(0.2, 0.45, t)
	sourcil = -w
	cle = -5.0 * w


## Avance d'un coup : l'élan jusqu'à « de », le coup jusqu'à « a », puis il revient.
static func _temps(t: float, de: float, a: float, fin: float) -> Vector3:
	var elan := smoothstep(0.0, de, t) * (1.0 - smoothstep(de, a, t))
	var coup := smoothstep(de, a, t) * (1.0 - smoothstep(fin, 1.0, t))
	return Vector3(elan, coup, smoothstep(fin, 1.0, t))


func _fente(force: float, k: int) -> void:
	if not h._au_sol or h.planche.active or Vector2(_vit.x, _vit.z).length() > 2.5:
		return
	var s := _cote(k)
	pieds[k] += Vector3(0.04 * s, 0, 0.3 * force)
	plie[k] = 0.55 * force
	orteil[k] = 0.5 * force
	pieds[1 - k] += Vector3(-0.04 * s, 0, -0.34 * force)
	bassin.y -= 0.13 * force
	bassin.z -= 0.14 * force


func _poing(t: float) -> void:
	var k := 0 if h._gauche else 1
	var s := _cote(k)
	var e := _temps(t, 0.24, 0.42, 0.62)
	var fort := 1.35 if h._puissante else 1.0
	var tot := _temps(t, 0.17, 0.33, 0.62)  # Le bassin part le premier, les épaules suivent, le poing arrive en dernier.
	bassin_r += Vector3(0.12 * tot.x - 0.14 * tot.y, s * (-0.5 * tot.x + 0.62 * tot.y), s * (0.1 * tot.x - 0.08 * tot.y))
	bassin += Vector3(0.05 * s * tot.x - 0.03 * s * tot.y, 0, 0.09 * tot.x - 0.08 * tot.y)
	aile[k] += 0.2 * tot.x - 0.12 * tot.y
	aile[1 - k] += -0.12 * tot.x + 0.24 * tot.y
	torse_r += Vector3(-0.1 * e.y, s * (-0.7 * e.x + 0.75 * e.y) * fort, 0)
	tete_r = Vector3(0, -(bassin_r.y + torse_r.y) * 0.85, 0)
	mains[k] = mains[k].lerp(_epaule(k) + Vector3(0.12 * s, -0.08, 0.3), e.x)
	mains[k] = mains[k].lerp(_epaule(k) + Vector3(-0.22 * s, -0.05, -0.7 * _long()), e.y)
	coudes[k] = Vector3(0.8 * s, 0.1 - 0.6 * e.y, 0.7)
	allonge[k] = 0.62 * fort * e.y
	mains[1 - k] = mains[1 - k].lerp(_epaule(1 - k) + Vector3(0.12 * s, -0.3, -0.3 + 0.5 * e.y), minf(1.0, e.x + e.y))
	coudes[1 - k] = Vector3(-0.7 * s, -0.4, 0.8)
	_fente(minf(1.0, e.x * 0.4 + e.y), k)
	vif = 60.0
	bouche = 0.1 + 0.95 * e.y
	sourcil = -1.0
	cle = -6.0 * e.y


func _abat(t: float) -> void:
	var e := _temps(t, 0.3, 0.46, 0.66)
	var fort := 1.25 if h._puissante else 1.0
	var haut := Vector3(0.1, 1.08, 0.12)
	var bas := Vector3(0.05, 0.02, -0.66)
	mains[1] = mains[1].lerp(haut, e.x).lerp(bas, e.y)
	arme_dir = arme_dir.lerp(Vector3(0, 0.15, 1), e.x).lerp(Vector3(0, -0.35, -1), e.y)
	var prise := minf(1.0, (e.x + e.y) * 1.6)
	mains[0] = mains[0].lerp(mains[1] - arme_dir.normalized() * 0.2 + Vector3(-0.2, 0, 0), prise)
	coudes = [Vector3(-1, -0.2, 0.3), Vector3(1, -0.2, 0.3)]
	bassin.y += 0.04 * e.x
	var tot := _temps(t, 0.22, 0.37, 0.66)  # Les hanches poussent vers l'avant, puis reculent d'un coup : c'est elles qui lancent la masse.
	bassin_r.x += 0.38 * tot.x - 0.42 * tot.y
	bassin.z += -0.1 * tot.x + 0.2 * tot.y
	aile[0] += 0.08 * tot.x + 0.22 * tot.y
	aile[1] += -0.08 * tot.x + 0.22 * tot.y
	torse_r.x += (0.3 * e.x - 0.62 * e.y) * fort
	torse_r.y *= 1.0 - prise
	tete_r = Vector3(-0.2 * e.x + 0.65 * e.y, 0, 0)
	_fente(minf(1.0, e.x * 0.3 + e.y), 1)
	vif = 60.0
	bouche = 0.1 + 0.9 * e.y
	sourcil = -1.0
	cle = -6.0 * e.y


func _fauche(t: float, arme: bool) -> void:
	var balaie := -h._fauche * lerpf(-1.5, 1.7, smoothstep(0.16, 0.66, t)) * smoothstep(0.0, 0.14, t) * (1.0 - smoothstep(0.8, 1.0, t))
	var tient := smoothstep(0.0, 0.14, t) * (1.0 - smoothstep(0.82, 1.0, t))
	var au_coup := sin(clampf((t - 0.16) / 0.55, 0.0, 1.0) * PI)
	var tot := -h._fauche * lerpf(-1.5, 1.7, smoothstep(0.09, 0.55, t)) * tient  # Les hanches passent devant.
	bassin_r.y += tot * 0.55
	bassin_r.z += tot * 0.07
	bassin.x -= tot * 0.06
	for j in 2:
		aile[j] += _cote(j) * tot * 0.13
	torse_r = Vector3(-0.22 * tient, balaie * 0.95 - tot * 0.46, -h._fauche * 0.12 * au_coup)
	tete_r = Vector3(0.1, -balaie * 0.75, 0)
	var k := 1 if arme or h._fauche < 0 else 0
	var s := _cote(k)
	mains[k] = mains[k].lerp(_epaule(k) * Vector3(0.45, 1, 1) + Vector3(0, -0.28, -0.6), tient)
	coudes[k] = Vector3(s, -0.4, 0.2)
	if arme:
		arme_dir = arme_dir.lerp(Vector3(0, -0.05, -1), tient)
		mains[0] = mains[0].lerp(mains[1] - arme_dir.normalized() * 0.2 + Vector3(-0.2, 0, 0), tient)
		coudes[0] = Vector3(-1, -0.4, 0.2)
	else:
		allonge[k] = 0.65 * au_coup
		mains[1 - k] = mains[1 - k].lerp(_epaule(1 - k) + Vector3(-0.3 * s, -0.2, 0.35), tient)
	bassin.y -= 0.14 * tient
	for j in 2:
		if h._au_sol and not h.planche.active and Vector2(_vit.x, _vit.z).length() < 2.5:
			pieds[j] += Vector3(0.14 * _cote(j), 0, 0) * tient
	vif = 60.0
	bouche = 0.1 + 0.9 * au_coup
	sourcil = -1.0
	cle = -6.0 * au_coup


## Coup chargé : la clé se remonte de plus en plus vite, et lui se tasse comme un ressort.
func _arme_le_coup(arme: bool) -> void:
	_repos = 0.0
	var c := h.charge
	var tremble := Vector3(sin(_t * 61.0), sin(_t * 53.0), sin(_t * 71.0)) * 0.018 * c * c
	bassin.y -= 0.17 * c
	bassin += tremble
	aile = [aile[0] + 0.2 * c, aile[1] + 0.2 * c]  # Le bassin s'écrase entre les ailes.
	bassin_r.x += (0.3 if arme else -0.15) * c
	bassin.z += (-0.08 if arme else 0.08) * c
	cle = 1.5 + 9.0 * c
	bouche = 0.05
	sourcil = -c
	vif = 26.0
	if h.fauche_sens:
		var cote := float(h.fauche_sens)
		bassin_r.y += 0.55 * c * cote
		torse_r = Vector3(-0.2 * c, 0.85 * c * cote, 0) + tremble
		tete_r = Vector3(0.1, -1.0 * c * cote, 0)
		var k := 1 if arme or cote > 0.0 else 0
		mains[k] = mains[k].lerp(_epaule(k) * Vector3(0.5, 1, 1) + Vector3(0, -0.28, -0.5), c)
		if arme:
			arme_dir = arme_dir.lerp(Vector3(0, 0.05, -1), c)
			mains[0] = mains[0].lerp(mains[1] - arme_dir.normalized() * 0.2 + Vector3(-0.2, 0, 0), c)
	elif arme:
		mains[1] = mains[1].lerp(Vector3(0.12, 1.1, 0.14) + tremble, smoothstep(0.0, 0.6, c))
		arme_dir = arme_dir.lerp(Vector3(0, 0.15, 1), smoothstep(0.0, 0.6, c))
		mains[0] = mains[0].lerp(mains[1] - arme_dir.normalized() * 0.2 + Vector3(-0.2, 0, 0), smoothstep(0.1, 0.6, c))
		coudes = [Vector3(-1, -0.1, 0.2), Vector3(1, -0.1, 0.2)]
		torse_r.x += 0.34 * c
		tete_r.x = -0.3 * c
	else:  # Il fait des moulinets, comme dans les dessins animés.
		var a := c * 26.0
		mains[1] = mains[1].lerp(_epaule(1) + Vector3(0.12, cos(a) * 0.62, sin(a) * 0.62) * _long(), smoothstep(0.05, 0.3, c))
		coudes[1] = Vector3(1, 0, 0)
		mains[0] = mains[0].lerp(_epaule(0) + Vector3(0.16, -0.22, -0.55), smoothstep(0.0, 0.3, c))
		coudes[0] = Vector3(-1, -0.6, 0)
		torse_r += Vector3(0.05, -0.5 * c, 0.06 * sin(a)) + tremble
		bassin += Vector3(0.05 * cos(a), 0, 0.05 * sin(a)) * c  # Les hanches tournent à l'envers du bras.
		bassin_r += Vector3(0, 0.25 * c, -0.12 * sin(a) * c)
		tete_r.y = 0.45 * c
		vif = 60.0


## Ce qu'il tient au-dessus de sa tête, ou ce qu'il arrache.
func _porte() -> void:
	_repos = 0.0
	var tremble := sin(_t * 60.0) * 0.02
	if h._arrachage > 0.0 or h.fardeau._effort >= 0.0:
		var bas := h._arrachage <= 0.0
		bassin = Vector3(0, -0.24, 0.2)
		bassin_r.x = 0.1
		aile = [0.22, 0.22]
		torse_r = Vector3((-0.7 if bas else 0.3) + tremble, 0, 0)
		tete_r = Vector3(0.45 if bas else -0.2, 0, tremble * 3.0)
		for k in 2:
			var s := _cote(k)
			mains[k] = _epaule(k) + (Vector3(-0.1 * s, -0.66, -0.18) if bas else Vector3(-0.25 * s, -0.12, -0.62)) + Vector3.UP * tremble
			coudes[k] = Vector3(s, -0.3, 0.3)
			pieds[k] += Vector3(0.1 * s, 0, -0.18)
			plie[k] = -0.2
		bouche = 0.0
		sourcil = -1.0
		cle = 7.0
		return
	for k in 2:
		var s := _cote(k)
		mains[k] = Vector3((_epaule(k).x * 0.8), EPAULE.y * _gab.torse.y + 0.66 * _long() + tremble * 0.3, -0.04)
		coudes[k] = Vector3(s, -0.3, -0.2)
	torse_r.y *= 0.3
	bassin.y -= 0.05
	bouche = 0.3
	sourcil = -0.4
	vif = 22.0


# ------------------------------------------------------------------ mise en place des os

## Deux os et une charnière : renvoie la position du coude ou du genou.
static func _plie(a: Vector3, b: Vector3, l1: float, l2: float, pole: Vector3) -> Vector3:
	var d := b - a
	var l := clampf(d.length(), absf(l1 - l2) + 0.02, (l1 + l2) * 0.998)
	var u := d.normalized() if d.length_squared() > 1e-6 else Vector3.DOWN
	var c := (l1 * l1 + l * l - l2 * l2) / (2.0 * l)
	var p := pole - u * pole.dot(u)
	if p.length_squared() < 1e-4:
		p = u.cross(Vector3.RIGHT)
	return a + u * c + p.normalized() * sqrt(maxf(l1 * l1 - c * c, 0.0))


## Un os part de « a » et pend vers « b » ; « axe » est celui de sa charnière.
static func _pend(a: Vector3, b: Vector3, axe: Vector3) -> Transform3D:
	var y := (a - b).normalized()
	var x := axe - y * axe.dot(y)
	x = x.normalized() if x.length_squared() > 1e-6 else y.cross(Vector3.BACK).normalized()
	return Transform3D(Basis(x, y, x.cross(y)), a)


static func _met(n: Node3D, t: Transform3D, taille := Vector3.ONE) -> void:
	n.transform = t
	(n.get_child(0) as Node3D).scale = taille


func _place(dt: float) -> void:
	var g := _gab
	var f := _doux(vif, dt)
	var fp := _doux(vif_pieds, dt)
	for k in 2:
		_m[k] = _m[k].lerp(mains[k], f)
		_c[k] = _c[k].lerp(coudes[k].normalized(), f)
		_p[k] = _p[k].lerp(pieds[k], fp)
		_g[k] = _g[k].lerp(genoux[k].normalized(), minf(fp, 0.5))
		_pl[k] = lerpf(_pl[k], plie[k], fp)
		_to[k] = lerpf(_to[k], tourne[k], minf(fp, 0.4))
		_or[k] = lerpf(_or[k], orteil[k], fp)
		_al[k] = lerpf(_al[k], allonge[k], _doux(70.0, dt))
	_ad = _ad.lerp(arme_dir.normalized(), f)
	if _ad.length_squared() < 0.01:
		_ad = arme_dir
	var fort := h._frappe >= 0.0
	_taille.w = 42.0 if fort else 19.0
	_taille.z = 0.75 if fort else 0.5
	_corps.w = 46.0 if fort else 18.0 * ferme
	if not fort:
		_taille.w *= ferme * 0.8 if ferme > 1.5 else 1.0
	_hauteur.w = 20.0 * ferme
	_ailes.w = 24.0 * ferme
	_ventre.w = 22.0 * ferme
	var b := _hauteur.suit(bassin, dt)
	b.y = maxf(b.y, -0.42)
	var br := _corps.suit(bassin_r, dt)
	var tr := _taille.suit(torse_r, dt)
	var vr := _ventre.suit(ventre_r, dt)
	var ai := _ailes.suit(Vector3(aile[0], aile[1], 0), dt)
	var tt := _tete.suit(tete_r, dt)
	_bouche = lerpf(_bouche, bouche, _doux(26.0, dt))
	_sourcil = lerpf(_sourcil, sourcil, _doux(18.0, dt))
	_regard = _regard.lerp(regard.limit_length(1.0), _doux(14.0, dt))
	_cle_v = lerpf(_cle_v, cle, _doux(10.0, dt))
	_cle = fposmod(_cle + _cle_v * TAU * dt, TAU)

	var tas: float = h._tassement  # Le même écrasement que l'ancien corps, à l'atterrissage.
	var mou := Vector3(1.0 + tas * 0.35, 1.0 - tas * 0.6, 1.0 + tas * 0.35)
	var o := Transform3D(Basis.from_euler(br), Vector3(0, _debout(), 0) + b)
	var cuisse: float = g.cuisse
	var larg := _ecart() / HANCHES
	var gb := Vector3(larg, 1.0, 0.75 + 0.25 * maxf(g.torse.z, larg))
	_met(_os.bassin, o, gb)
	_met(_os.ventre, _repere_ventre(b, br, tr, vr), Vector3(lerpf(larg, g.torse.x, 0.5), 1.0, lerpf(gb.z, g.torse.z, 0.5)))
	var t := _repere_torse(b, br, tr, vr)
	var gt: Vector3 = g.torse * mou
	_met(_os.torse, t, gt)
	var cou := t * (Vector3(0, 0.72, -0.01) * gt)
	var tete := Transform3D(t.basis * Basis.from_euler(tt), cou)
	_met(_os.tete, tete)
	_met(_os.machoire, tete * Transform3D(Basis(Vector3.RIGHT, -0.5 * _bouche), Vector3(0, 0.172, 0)))
	var clin := 0.12 if eteint or fposmod(_t, 3.7) < 0.1 else 1.0
	_met(_os.sourcil, tete * Transform3D(Basis(Vector3.RIGHT, 0.25 * minf(_sourcil, 0.0)), Vector3(0, 0.372 + (0.055 if _sourcil > 0.0 else 0.045) * _sourcil, -0.245)))
	_met(_os.pupilles, tete * Transform3D(Basis(), Vector3(_regard.x * 0.026, 0.29 + _regard.y * 0.022, -0.262)), Vector3(1, clin, 1))
	_met(_os.cle, t * Transform3D(Basis(Vector3.BACK, _cle), Vector3(0, 0.4, 0.335) * gt), Vector3(1.5, 1.5, 1.25))  # Grosse : c'est de dos qu'on le voit.

	var long := _long()
	var bras: float = g.bras
	perchoir.transform = Transform3D(Basis(Vector3.UP, tr.y + br.y).slerp(t.basis.orthonormalized(), 0.35), t * (_epaule(0) * Vector3(0.93, mou.y, 1) + Vector3(0, 0.09 + 0.1 * bras, 0.03)))
	var os_ := 0.75 + 0.25 * bras
	for k in 2:
		var s := _cote(k)
		var c := _cotes[k]
		# Bras
		var ep := t * (_epaule(k) * Vector3(1.0 + tas * 0.35, mou.y, 1))
		var poignet: Vector3 = t * (_m[k] as Vector3)
		var gros: float = g.poing
		if h._au_sol and h._frappe < 0.0 and h._roule < 0.0 and not h.planche.active:
			poignet.y = maxf(poignet.y, 0.3 * gros)  # Les gros poings ne rentrent pas dans le sol.
		var pole: Vector3 = t.basis * (_c[k] as Vector3)
		var coude := _plie(ep, poignet, BRAS * long, AVBRAS * long, pole)
		var lim := ep + (poignet - ep).limit_length((BRAS + AVBRAS) * long * 0.998)
		if (lim - coude).length_squared() < 1e-6:
			lim = coude + (coude - ep)
		var axe := (coude - ep).cross(lim - coude)
		axe = axe.normalized() if axe.length_squared() > 1e-6 else (coude - ep).cross(-pole).normalized()
		var haut := _pend(ep, coude, axe)
		var bas := _pend(coude, lim, axe)
		_met(c.bras, haut, Vector3(os_, long, os_))
		_met(c.muscle_bras, haut, Vector3(bras, long * (0.8 + 0.2 * bras), bras))
		_met(c.avbras, bas, Vector3(os_, long, os_))
		_met(c.muscle_avbras, bas, Vector3(0.55 + 0.45 * bras, long, 0.55 + 0.45 * bras))
		_verin(c.verin_bras, c.tige_bras, haut * (Vector3(0.11 * s, -0.105, 0.118) * Vector3(os_, long, os_)), bas * (Vector3(0.11 * s, 0.008, 0.108) * Vector3(os_, long, os_)), haut.basis.x, os_, 0.23 * long)
		var main := bas
		main.origin = bas * Vector3(0, -(AVBRAS * long + _al[k]), 0)
		_met(c.main, main, Vector3.ONE * gros * (1.0 + 0.45 * _al[k]))
		_rallonge[k].visible = _al[k] > 0.03
		_rallonge[k].transform = Transform3D(bas.basis * Basis.from_scale(Vector3(os_, maxf(_al[k], 0.01) / 0.9 + 0.08, os_)), bas * Vector3(0, -AVBRAS * long + 0.02, 0))
		if k == 1:
			_place_arme(t, main, gros)
		# Jambe
		var l: float = g.jambe
		var levee := clampf(ai.x if k == 0 else ai.y, -0.3, 0.38)
		var ailee := o * Transform3D(Basis(Vector3.BACK, levee * s), Vector3(AILE * larg * s, 0, 0))
		_met(c.hanche, ailee, gb)
		var hanche := ailee * Vector3((_ecart() - AILE * larg) * s, 0, 0)
		_verin(c.tige_flanc, c.verin_flanc, t * (Vector3(0.296 * s, 0.132, 0.025) * gt), ailee * (Vector3(0.262 * s, 0.04, 0.025) * gb), o.basis.x, 1.0, 0.23)
		var cheville: Vector3 = _p[k]
		var genou := _plie(hanche, cheville, CUISSE * l, TIBIA * l, _g[k])
		cheville = hanche + (cheville - hanche).limit_length((CUISSE + TIBIA) * l * 0.998)
		var axe_g := (cheville - genou).cross(genou - hanche)
		axe_g = axe_g.normalized() if axe_g.length_squared() > 1e-6 else Vector3.RIGHT
		var cu := _pend(hanche, genou, axe_g)
		var ti := _pend(genou, cheville, axe_g)
		var osc := 0.8 + 0.2 * cuisse
		var gc := 0.9 * cuisse
		_met(c.cuisse, cu, Vector3(osc, l, osc))
		_met(c.muscle_cuisse, cu, Vector3(gc, l * (0.9 + 0.1 * cuisse), gc))
		_met(c.tibia, ti, Vector3(osc, l, osc))
		_met(c.muscle_tibia, ti, Vector3(0.45 + 0.55 * cuisse, l, 0.45 + 0.55 * cuisse))
		_verin(c.verin_jambe, c.tige_jambe, cu * (Vector3(0.118 * s, -0.118, -0.112) * Vector3(osc, l, osc)), ti * (Vector3(0.118 * s, -0.062, -0.104) * Vector3(osc, l, osc)), cu.basis.x, osc, 0.27 * l)
		var pied := Transform3D(Basis(Vector3.UP, _to[k]) * Basis(Vector3.RIGHT, -float(_pl[k])), cheville)
		var gp := Vector3(0.75 + 0.25 * cuisse, 1.0, 0.85 + 0.15 * cuisse)
		_met(c.pied, pied, gp)
		_met(c.orteils, pied * Transform3D(Basis(Vector3.RIGHT, _or[k]), Vector3(0, -0.062, -0.132) * gp), gp)


## Le corps du vérin vise sa tige, la tige vise son vérin.
func _verin(corps: Node3D, tige: Node3D, a: Vector3, b: Vector3, axe: Vector3, gros: float, course: float) -> void:
	var t := _pend(a, b, axe)
	var long := maxf(course / 0.23, 0.2)
	var k := minf(long, a.distance_to(b) / 0.27)
	_met(corps, t, Vector3(gros, k, gros))
	t.origin = b
	_met(tige, t, Vector3(gros, k, gros))


## L'arme suit la direction demandée ; le poing tourne autour du manche.
func _place_arme(t: Transform3D, main: Transform3D, gros: float) -> void:
	if not _porte_arme():
		return
	var y := -(t.basis * _ad).normalized()
	var x := t.basis.x - y * t.basis.x.dot(y)
	x = x.normalized() if x.length_squared() > 0.01 else y.cross(t.basis.z).normalized()
	var place := Transform3D(Basis(x, y, x.cross(y)), main * Vector3(0, -0.14 * gros, 0))
	h._prise.transform = main.affine_inverse() * place


## La cape : trois pans articulés qui pendent, traînent dans l'air et ne traversent pas le dos.
func _cape(dt: float, ech: float) -> void:
	var gt: Vector3 = _gab.torse
	var modele := h._modele.global_transform
	var torse: Transform3D = modele * (_os.torse as Node3D).transform
	var attache := torse * (Vector3(0, 0.305, 0.332) * gt)
	var dos := torse.basis.orthonormalized()
	if _pts.size() != 4 or _pts[0].distance_to(attache) > 6.0:
		_pts.clear()
		for i in 4:
			_pts.append(attache + dos * Vector3(0, -0.22 * CAPE * i * ech, 0.02 * i))
		_avant = _pts.duplicate()
	var n := clampi(ceili(dt * 90.0), 1, 4)
	var d := minf(dt, 0.05) / n
	var de := _pts[0]
	for pas in n:
		_pts[0] = de.lerp(attache, float(pas + 1) / n)
		_avant[0] = _pts[0]
		for i in range(1, 4):
			var elan := (_pts[i] - _avant[i]) * exp(-3.2 * d)
			_avant[i] = _pts[i]
			var flotte := dos.z * sin(_t * 7.0 + i * 1.3) * clampf(h.velocity.length() * 0.5, 0.0, 14.0)
			_pts[i] += elan + (Vector3.DOWN * 16.0 * ech + flotte) * d * d
		for tour in 4:
			for i in range(1, 4):
				var l: float = PANS[i - 1] * CAPE * ech * gt.y
				var e := _pts[i] - _pts[i - 1]
				var u := e.normalized() if e.length_squared() > 1e-8 else -dos.y
				var trop := u * (e.length() - l)
				if i == 1:
					_pts[i] -= trop
				else:
					_pts[i] -= trop * 0.7
					_pts[i - 1] += trop * 0.3
				var loc := dos.inverse() * (_pts[i] - torse.origin)  # Jamais à travers le dos, ni sur le côté.
				var fond := (0.322 * gt.z + 0.015 * i) * ech
				loc.x *= 0.96
				loc.z = maxf(loc.z, fond)
				_pts[i] = torse.origin + dos * loc
	if h._au_sol:
		for i in range(1, 4):
			_pts[i].y = maxf(_pts[i].y, h.vue().y + 0.05)
	var vers := modele.affine_inverse()
	for i in 3:
		var a := vers * _pts[i]
		var b := vers * _pts[i + 1]
		_met(_os["cape%d" % (i + 2)], _pend(a, b, (_os.torse as Node3D).transform.basis.x), Vector3(gt.x, gt.y * CAPE, 1))
