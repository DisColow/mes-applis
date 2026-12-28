class_name Quete
extends RefCounted
## Une petite quête : qui la donne, ses étapes, sa récompense. Elle se décrit en une seule expression :
##
##   monde.quetes.ajoute(Quete.new("chats", "Minous en l'air", "Des chatons sont coincés sur les toits.")
##       .donnee_par("Simone", "Attrape-les, mon grand.", func() -> Vector3: return Vector3(-6, 0, -36))
##       .etape("Sauve des chatons", func() -> int: return monde.chats_sauves, 3, func() -> Variant: return position_du_chaton)
##       .donne({"pieces": 40, "savoir": 1}))
##
## Le reste (carnet, flèche, bouton PARLER, annonces) se fait tout seul : voir quetes.gd et quetes_vue.gd.

enum Etat { CACHEE, PROPOSEE, EN_COURS, FINIE }

var id := ""
var nom := ""
var resume := ""
var etat := Etat.CACHEE
var neuve := false  ## Pas encore vue dans le carnet.
var etapes: Array[Dictionary] = []
var rang := 0  ## L'étape en cours. Une étape franchie le reste.
var dons := {}  ## "pieces", "muscle", "savoir", et "texte" pour une récompense donnée ailleurs.
var quand := Callable()  ## Rend vrai quand la quête doit apparaître. Vide : tout de suite.
var donneur := {}  ## "nom", "mot", "ou" (Callable qui rend sa position) et "teintes". Vide : la quête commence seule.
var annoncee := true  ## Faux si autre chose la présente déjà à l'écran quand elle apparaît.


func _init(id_: String, nom_: String, resume_: String) -> void:
	id = id_
	nom = nom_
	resume = resume_


## Il faudra lui parler pour commencer. `teintes` : sa robe, puis son gilet.
func donnee_par(qui: String, mot: String, ou: Callable, teintes := [Color("8a4fb5"), Color("19a3a3")]) -> Quete:
	donneur = {"nom": qui, "mot": mot, "ou": ou, "teintes": teintes}
	return self


## Elle n'apparaît que lorsque `condition` rend vrai.
func apparait(condition: Callable, annonce := true) -> Quete:
	quand = condition
	annoncee = annonce
	return self


## compte : rend où il en est (un nombre, ou vrai/faux). sur : combien il en faut, ou une fonction qui le rend.
## ou : rend un Vector3 ou un Node3D à montrer, ou null s'il n'y a rien à montrer.
func etape(texte: String, compte: Callable, sur: Variant = 1, ou := Callable()) -> Quete:
	etapes.append({"texte": texte, "compte": compte, "sur": sur, "ou": ou})
	return self


func donne(d: Dictionary) -> Quete:
	dons = d
	return self


func total(k: int) -> int:
	var s: Variant = etapes[k].sur
	return maxi(1, int(s.call()) if s is Callable else int(s))


func compte(k: int) -> int:
	if k < rang or etat == Etat.FINIE:
		return total(k)
	return clampi(int(etapes[k].compte.call()), 0, total(k)) if k == rang else 0


## La ligne à afficher pour une étape, avec son compteur s'il y en a un.
func ligne(k: int) -> String:
	var n := total(k)
	return String(etapes[k].texte) + (" (%d/%d)" % [compte(k), n] if n > 1 else "")


## Ce qu'il faut faire maintenant.
func objectif() -> String:
	match etat:
		Etat.PROPOSEE:
			return "Va parler à %s" % donneur.nom
		Etat.EN_COURS:
			return ligne(rang)
	return nom


## Où la flèche doit mener : un Vector3, ou null.
func but() -> Variant:
	var c := Callable()
	if etat == Etat.PROPOSEE:
		c = donneur.ou
	elif etat == Etat.EN_COURS:
		c = etapes[rang].ou
	if not c.is_valid():
		return null
	var r: Variant = c.call()
	if r is Node3D:
		return r.global_position if is_instance_valid(r) else null
	return r


## La récompense en mots courts, pour les étiquettes.
func gains() -> Array[String]:
	var l: Array[String] = []
	if dons.has("pieces"):
		l.append("%d pièces" % dons.pieces)
	for x: Array in [["muscle", "muscle"], ["savoir", "compétence"]]:
		if dons.has(x[0]):
			l.append("+%d %s" % [dons[x[0]], x[1]])
	if dons.has("texte"):
		l.append(dons.texte)
	return l
