class_name Recherche
extends Node
## NORMA cherche Ibrek. Raser ses bâtiments ou démonter ses automates fait monter les étoiles, et chaque gros dégât appelle
## une vague de parachutistes. Pour avoir la paix, il suffit de ne plus être vu : derrière un mur, loin, sous l'eau, dans un camp
## libéré ou sous un carton (cachette.gd). Au bout de quelques secondes, tout le monde oublie et les renforts rentrent.
## Seulement sur la grande carte. Les camps gardent leur sirène : dedans, aucune vague d'ici ne tombe (voir camp.gd).

signal change(etoiles: int)
signal paix_revenue

enum Etat { CALME, VU, PERDU }  ## Personne ne le cherche ; on sait où il est ; on l'a perdu de vue.

const SEUILS := [1.0, 3.0, 6.0, 10.0]  ## Dégâts à partir desquels chaque étoile s'allume.
const NIVEAUX := [1, 8, 20, 35]  ## Niveau du héros à partir duquel elle peut s'allumer : au début, une seule.
const BATIMENT := 1.0
const EMPLOYE := [0.34, 0.34, 1.0, 0.5]  ## Dans l'ordre de Ennemi.Type. Un renfort démonté ne compte pas, sinon il en viendrait toujours.
const DELAI := 5.0  ## Entre le premier dégât et la première vague : le temps de filer.
const ENTRE := 9.0  ## Entre deux vagues.
const EN_ATTENTE := 3  ## Vagues en réserve, au plus.
const PORTEE := 34.0  ## Un automate voit jusque-là, s'il n'y a rien entre eux.
const DISTRAIT := 12.0  ## Une fois la paix revenue, il faut lui passer sous le nez.
const SEMER := 2.5  ## Sans être vu pendant ce temps, on l'a perdu.
const OUBLI := [4.0, 5.0, 6.5, 8.0, 9.5]  ## Puis on le cherche encore ce temps-là, selon les étoiles.
const CACHETTE := 3.0  ## Bien caché, tout le monde oublie trois fois plus vite.
const SUR_PLACE := 22.0  ## Resté si près de sa bêtise, il n'est pas parti : les renforts viennent quand même.
const TEMOIN := 12.0  ## Pas de carton sous le nez d'un automate.

var monde: Monde
var etat := Etat.CALME
var chaleur := 0.0
var etoiles := 0
var perdu := 0.0  ## Secondes depuis qu'on ne le voit plus.
var lieu := Vector3.ZERO  ## Le dernier endroit où on l'a vu : c'est là que NORMA cherche et que les renforts tombent.
var vagues := 0  ## Encore à venir.
var cache := false  ## Dans une vraie cachette : plus aucun automate ne le voit.
var _vague_t := 0.0
var _du := 0  ## Vagues déjà demandées pour ces dégâts.
var _pas := 0
var _dit := false
var _dit_paix := false


func _ready() -> void:
	monde.casse.batiment_ruine.connect(_sur_ruine)
	monde.camps.libere.connect(func(_c: Camp) -> void: paix())


## Ailleurs, ou pendant une mission, une livraison, un défi ou un duel, NORMA a d'autres règles. Les essais mettent `_renfort` très haut.
func possible() -> bool:
	return monde.en_jeu and not monde.fini and monde.passages.is_inside_tree() and monde.mission == null and monde.armee == null \
		and monde._renfort < 90.0 and monde.livraisons.active < 0 and monde.plaine.defi == null and not monde.machine.active


# --- Ce qui attire l'attention ------------------------------------------------------

func _sur_ruine(b: Batiment) -> void:
	if b.camp == Casse.Camp.NORMA and b.par_heros:
		degat(BATIMENT)


func ennemi_battu(e: Ennemi) -> void:
	if monde.fautif and not e.renfort:
		degat(EMPLOYE[e.type])


func degat(combien: float) -> void:
	if not possible():
		return
	chaleur += combien
	lieu = monde.heros.position
	perdu = 0.0
	if etat == Etat.CALME:
		_vague_t = DELAI
		_du = 0
	etat = Etat.VU
	for e in monde.ennemis:
		e.distrait = 0.0
	if monde.camps.proche():  # Le camp a ses propres renforts : ceux-là ne s'y ajoutent pas, même après en être sorti.
		_du = int(chaleur)
	elif int(chaleur) > _du:
		vagues = mini(vagues + int(chaleur) - _du, EN_ATTENTE)
		_du = int(chaleur)
	var n := 0
	for k in SEUILS.size():
		if chaleur >= SEUILS[k] and monde.niveau >= NIVEAUX[k]:
			n = k + 1
	if n > etoiles:
		etoiles = n
		change.emit(n)
		Jeu.son("alarme", -12.0, 0.9 + 0.1 * n)
		if not _dit:
			_dit = true
			monde.message.emit("NORMA te cherche ! Sors de sa vue, ou cache-toi sous un CARTON.")


# --- Qui le voit ----------------------------------------------------------------------

func bien_cache() -> bool:
	var h := monde.heros
	if h.nage.plonge or h.carton.actif:
		return true
	for c in monde.camps.liste:
		if c.etat == Camp.Etat.LIBRE and c.loin() < c.fiche.rayon:
			return true
	return false


## Rien de solide entre eux : ni mur, ni abri, ni colline.
func regard(e: Ennemi) -> bool:
	var h := monde.heros
	var q := PhysicsRayQueryParameters3D.create(e.position + Vector3.UP * 1.5, h.position + Vector3.UP * h.hauteur_visee(), 1 | 2 | 256)
	return monde.get_world_3d().direct_space_state.intersect_ray(q).is_empty()


func _guette(e: Ennemi) -> bool:
	return not e.vole and not e.rentre and e._parachute == null


## Appelé par chaque automate assez près pour le voir.
func voit(e: Ennemi, dist: float) -> bool:
	if cache or (monde.mission and monde.mission.treve):
		return false
	if e.distrait > 0.0:
		return dist < DISTRAIT and e.en_vue
	return etat != Etat.PERDU or e.en_vue


## Un automate assez près pour remarquer qu'il enfile un carton.
func temoin(loin := TEMOIN) -> Ennemi:
	for e in monde.ennemis:
		if _guette(e) and e.position.distance_to(monde.heros.position) < loin and regard(e):
			return e
	return null


## Sert-il à quelque chose de se cacher ?
func traque() -> bool:
	return etat != Etat.CALME


## De 1 (on vient de le perdre) à 0 (oublié).
func reste() -> float:
	return clampf(1.0 - (perdu - SEMER) / float(OUBLI[etoiles]), 0.0, 1.0)


func _physics_process(dt: float) -> void:
	if not possible():
		if etat != Etat.CALME:
			paix(false)
		cache = false
		return
	var h := monde.heros
	if h.sieste > 0.0:
		paix(false)
		return
	cache = bien_cache()
	_pas += 1
	if _pas % 8 == 0:
		_regarde()
	if etat == Etat.CALME:
		return
	perdu += dt * (CACHETTE if cache else 1.0)
	if etat == Etat.VU and perdu > SEMER:
		etat = Etat.PERDU
	if etat == Etat.PERDU and perdu > SEMER + float(OUBLI[etoiles]):
		paix()
		return
	if vagues > 0 and not cache and (etat == Etat.VU or h.position.distance_to(lieu) < SUR_PLACE):  # Parti ou caché, plus personne ne vient.
		_vague_t -= dt
		if _vague_t <= 0.0:
			_vague_t = ENTRE
			vagues -= 1
			_largue()


func _regarde() -> void:
	var h := monde.heros
	for e in monde.ennemis:
		e.en_vue = not cache and not e.vole and not e.rentre and e.position.distance_to(h.position) < PORTEE and regard(e)
		if e.en_vue and (e._alerte or e._parachute):  # Un parachutiste le cherche déjà des yeux.
			perdu = 0.0
			lieu = h.position
			etat = Etat.VU


# --- Les renforts -----------------------------------------------------------------------

func _largue() -> void:
	if lieu.x < Montagne.X1 or monde.camps.proche():  # Personne ne saute sur une montagne à étages.
		return
	var proches := 0
	for e in monde.ennemis:
		if _guette(e) and e.position.distance_to(lieu) < 50.0:
			proches += 1
	var cran := Puissance.cran(monde.niveau)
	for k in mini(1 + maxi(etoiles, 1), 4 + int(cran / 2.0) - proches):
		var a := randf() * TAU
		var p := monde.jouable(lieu + Vector3(cos(a), 0, sin(a)) * randf_range(11, 18))
		if p.z < Barrages.ROC_Z0 + 1.0 and p.z > Barrages.ROC_Z1 - 1.0 and p.x < Monde.BORD_X:  # Pas sur les rochers.
			p.z = Barrages.ROC_Z0 + 3.0
		if monde.eau.mouille(p.x, p.z):  # Un automate de NORMA ne sait pas nager.
			continue
		p.y = monde.hauteur(p.x, p.z) + 26.0
		var t := Ennemi.Type.FUSIL
		if cran >= 5.0 and randf() < 0.1 + 0.08 * etoiles:
			t = Ennemi.Type.ROQUETTE
		if cran >= 7.0 and etoiles >= 3 and randf() < 0.2:
			t = Ennemi.Type.CHAR
		if t == Ennemi.Type.FUSIL and cran >= 3.5 and randf() < 0.22:
			t = Ennemi.Type.MITRAILLEUR
		monde.ajoute_ennemi(p, t)
		monde.ennemis[-1].renfort = true
	if lieu.z < -60.0 and absf(lieu.x) < Monde.BORD_X:
		monde._livre_abri()


## Tout le monde oublie. Les renforts remontent comme ils sont venus, les autres retournent flâner.
func paix(annonce := true) -> void:
	var avant := etat
	etat = Etat.CALME
	chaleur = 0.0
	etoiles = 0
	vagues = 0
	perdu = 0.0
	for e in monde.ennemis:
		if not e.vole:
			e.oublie()
	if avant == Etat.CALME:
		return
	for c in monde.camps.liste:
		if c.has_method("rendors"):
			c.call("rendors")
	change.emit(0)
	if annonce:
		paix_revenue.emit()
		Jeu.son("pret", -6.0, 1.2)
		if not _dit_paix:
			_dit_paix = true
			monde.message.emit("Plus personne ne te cherche. La paix !")
