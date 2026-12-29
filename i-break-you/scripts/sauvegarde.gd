class_name Sauvegarde
extends Node
## Les sauvegardes d'une partie. Toutes les deux minutes, et à chaque étape importante, elle prend une photo du monde :
## ce qui est cassé, le niveau, les quêtes, l'étape de la mission. Quand Ibrek tombe en panne, principal.gd construit un monde
## neuf et y remet la dernière photo : ce qui a été fait depuis est perdu. La même photo va sur le téléphone, pour « Continuer ».
##
## Pour ajouter une étape qui sauve : `monde.sauvegarde.demande()`, une fois l'étape commencée. La photo se prend dès que
## c'est possible : jamais pendant un dialogue, une cinématique ou une panne.
## Pour qu'un nouvel état soit retenu : une fonction `sauve()` qui le rend et une `charge(d)` qui le remet, appelées par
## Monde.sauve et Monde.charge. Seulement des nombres, des textes, des vecteurs, des tableaux et des dictionnaires.

signal faite(etape: bool)

const VERSION := 1
const RYTHME := 120.0  ## Entre deux sauvegardes automatiques.
const POSE := 0.4  ## Le temps que les récompenses de l'étape tombent.
const CASES := {"histoire": "Histoire", "mission": "Première mission", "libre": "Jeu libre", "ville": "Morneville", "chutt": "Chutt"}

static var sur_disque := true
static var dossier := "user://parties"

var monde: Monde
var depuis := 0.0  ## Secondes de jeu depuis la dernière.
var nombre := 0
var _photo := PackedByteArray()
var _demandee := -1.0


## La case où va une partie, d'après son code (voir Interface.demarre). Vide : ce mode se recommence, il ne se garde pas.
static func case_de(partie: int) -> String:
	if partie > 0 and partie < Puissance.MAX:  # Le Cataclysme est une démonstration.
		return "libre"
	if partie == -5:
		return "histoire"
	return "mission" if partie == -3 else ("chutt" if partie == -4 else ("ville" if partie <= -35 else ""))


func _ready() -> void:
	if not monde.passages.is_inside_tree():
		return
	monde.quetes.finie.connect(func(_q: Quete) -> void: demande())
	monde.quetes.etape_finie.connect(func(_q: Quete) -> void: demande())
	monde.camps.libere.connect(func(_c: Camp) -> void: demande())
	monde.machine_vaincue.connect(demande)
	monde.livraisons.finie.connect(func(_b: Dictionary) -> void: demande())


## Une étape vient d'être franchie : à garder dès que possible.
func demande() -> void:
	_demandee = POSE


func possible() -> bool:
	var h := monde.heros
	return monde.en_jeu and not monde.fini and not h.fige and h.sieste <= 0.0 and h.vie > 0.0 and monde.sauvable()


func _process(dt: float) -> void:
	if not monde.en_jeu or monde.heros.fige or monde.heros.sieste > 0.0:
		return
	depuis += dt
	if _demandee > 0.0:
		_demandee = maxf(0.0, _demandee - dt)
	if (_demandee == 0.0 or depuis >= RYTHME) and possible():
		prend(_demandee == 0.0)


func prend(etape := false) -> void:
	_photo = var_to_bytes(monde.sauve())
	depuis = 0.0
	_demandee = -1.0
	nombre += 1
	_ecrit()
	faite.emit(etape)


func existe() -> bool:
	return not _photo.is_empty()


func lis() -> Dictionary:
	return bytes_to_var(_photo) if existe() else {}


## Reprend là où une autre partie s'était arrêtée.
func herite(d: Dictionary) -> void:
	_photo = var_to_bytes(d)
	depuis = 0.0
	_ecrit()


# --- Sur le téléphone ------------------------------------------------------------

static func _chemin(c: String) -> String:
	return "%s/%s.partie" % [dossier, c]


func _ecrit() -> void:
	var c := case_de(monde.partie)
	if not sur_disque or c == "":
		return
	DirAccess.make_dir_recursive_absolute(dossier)
	var f := FileAccess.open(_chemin(c) + ".neuve", FileAccess.WRITE)
	if f == null:
		return
	f.store_32(VERSION)
	f.store_32(_photo.size())
	f.store_buffer(_photo.compress(FileAccess.COMPRESSION_ZSTD))
	f.close()
	DirAccess.rename_absolute(_chemin(c) + ".neuve", _chemin(c))  # Coupé en pleine écriture, l'ancienne reste bonne.


## La partie gardée dans cette case, ou un dictionnaire vide.
static func ouvre(c: String) -> Dictionary:
	if not sur_disque or not FileAccess.file_exists(_chemin(c)):
		return {}
	var f := FileAccess.open(_chemin(c), FileAccess.READ)
	if f == null or f.get_length() < 9 or f.get_32() != VERSION:
		return {}
	var taille := f.get_32()
	var d: Variant = bytes_to_var(f.get_buffer(f.get_length() - 8).decompress(taille, FileAccess.COMPRESSION_ZSTD))
	return d if d is Dictionary and d.has("partie") else {}


## Toutes les parties en cours, de la plus récente à la plus ancienne.
static func parties() -> Array[Dictionary]:
	var l: Array[Dictionary] = []
	for c: String in CASES:
		var d := ouvre(c)
		if not d.is_empty():
			l.append(d)
	l.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.date > b.date)
	return l


static func efface(c: String) -> void:
	if sur_disque and c != "" and FileAccess.file_exists(_chemin(c)):
		DirAccess.remove_absolute(_chemin(c))


## « il y a 5 min », pour le menu.
static func age(d: Dictionary) -> String:
	var s := maxf(0.0, Time.get_unix_time_from_system() - float(d.date))
	if s < 90.0:
		return "à l'instant"
	if s < 5400.0:
		return "il y a %d min" % roundi(s / 60.0)
	if s < 129600.0:
		return "il y a %d h" % roundi(s / 3600.0)
	return "il y a %d jours" % roundi(s / 86400.0)
