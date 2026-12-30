class_name Mines
extends RefCounted
## Les grimaces. Chaque mine ne dit que ce qui change par rapport au visage au repos ; le portrait passe de
## l'une à l'autre avec un ressort, donc une nouvelle mine s'ajoute en une ligne.

const REPOS := {
	"og": 1.0, "od": 1.0,  ## Taille de l'œil gauche, droit (à l'écran).
	"px": 0.0, "py": 0.0, "pup": 1.0,  ## Regard, taille de la pupille.
	"pg": 0.12, "pd": 0.12, "bas": 0.0,  ## Paupières du haut (gauche, droite) et du bas : 0 ouvertes, 1 fermées.
	"inc": 0.0,  ## Paupières penchées : 1 colère, -1 tristesse.
	"sg": 0.0, "sd": 0.0, "sa": 0.0,  ## Sourcils : hauteur gauche, droite, et angle (1 colère, -1 tristesse).
	"sort": 0.0,  ## Yeux qui jaillissent de la tête.
	"bl": 1.0, "bo": 0.0, "bs": 0.1, "bx": 0.0, "ond": 0.0,  ## Bouche : largeur, ouverture, sourire, travers, tremblote.
	"serre": 0.0, "langue": 0.0,  ## Dents serrées, langue pendante.
	"la": 1.0, "ht": 1.0, "pen": 0.0, "y": 0.0, "ep": 0.0,  ## Tête : largeur, hauteur, penchée, montée ; épaules.
	"tr": 0.0,  ## Tremblement du corps entier.
	"larmes": 0.0, "sueur": 0.0, "veine": 0.0, "joues": 0.0, "cerne": 0.0, "fumee": 0.0,
	"rouge": 0.0, "vert": 0.0, "pale": 0.0,  ## Couleur du visage.
	"etoile": 0.0,  ## Pupilles qui brillent.
	"main": 0.0,  ## Accessoire levé.
	"mou": 0.0,  ## Visage qui fond.
	"detail": 0.0,  ## Gros plan peint : pores, rides, veines, poils.
}

const MINES := {
	"repos": {},
	"content": {"og": 1.15, "od": 1.15, "bs": 1.0, "bl": 1.25, "bo": 0.28, "sg": 14, "sd": 14, "joues": 1.0, "pg": 0.0, "pd": 0.0},
	"beat": {"og": 1.1, "od": 1.1, "pg": 0.55, "pd": 0.35, "bs": 1.0, "bl": 1.5, "bo": 0.12, "langue": 0.8, "sg": 20, "sd": 12, "pen": 0.13, "joues": 1.0, "px": -0.3, "py": -0.3},
	"fier": {"pg": 0.6, "pd": 0.6, "bs": 0.9, "bl": 1.35, "serre": 1.0, "bo": 0.2, "sg": 24, "sd": 24, "y": 26, "ep": 0.6, "ht": 1.06, "main": 1.0},
	"malin": {"pg": 0.55, "pd": 0.4, "bas": 0.3, "bs": 0.8, "bx": 0.7, "bl": 1.15, "bo": 0.1, "serre": 0.7, "sg": -6, "sd": 34, "sa": 0.5, "px": 0.6, "pen": -0.09},
	"nerveux": {"og": 1.12, "od": 1.05, "pup": 0.7, "bs": 0.2, "bl": 1.25, "bo": 0.16, "serre": 1.0, "ond": 0.5, "sa": -0.7, "sg": 14, "sd": 8, "sueur": 1.0, "tr": 0.25, "cerne": 0.6},
	"surpris": {"og": 1.5, "od": 1.5, "sort": 0.8, "pup": 0.35, "pg": 0.0, "pd": 0.0, "sg": 60, "sd": 60, "bl": 0.6, "bo": 0.85, "bs": -0.1, "ht": 1.22, "la": 0.92, "y": 22, "ep": -0.4},
	"machoire": {"og": 1.85, "od": 1.6, "sort": 1.0, "pup": 0.22, "pg": 0.0, "pd": 0.0, "sg": 90, "sd": 80, "bl": 0.95, "bo": 1.55, "bs": -0.1, "ht": 1.12, "la": 0.95, "y": 60, "langue": 0.7, "tr": 0.35, "pale": 0.5},
	"colere": {"og": 1.05, "od": 0.9, "pup": 0.45, "pg": 0.38, "pd": 0.38, "inc": 1.0, "bas": 0.2, "sa": 1.2, "sg": -14, "sd": -14, "bl": 1.25, "bo": 0.34, "serre": 1.0, "bs": -0.7, "la": 1.12, "ht": 0.92, "rouge": 0.75, "veine": 1.0, "tr": 0.5, "fumee": 0.6},
	"hurle": {"og": 1.35, "od": 1.2, "sort": 0.35, "pup": 0.25, "pg": 0.12, "pd": 0.12, "inc": 0.9, "sa": 1.2, "sg": 4, "sd": 4, "bl": 1.75, "bo": 1.5, "bs": -0.35, "la": 1.2, "ht": 1.0, "y": 50, "rouge": 0.6, "veine": 1.0, "tr": 1.0, "langue": 0.5, "main": 1.0},
	"pleure": {"og": 1.35, "od": 1.35, "pup": 1.35, "pg": 0.18, "pd": 0.18, "inc": -1.0, "bas": 0.15, "sa": -1.3, "sg": 22, "sd": 22, "bl": 1.55, "bo": 0.8, "bs": -1.0, "ond": 1.0, "larmes": 1.0, "joues": 0.8, "la": 1.1, "ht": 0.93, "tr": 0.45, "langue": 0.4},
	"panique": {"og": 1.7, "od": 1.35, "sort": 0.5, "pup": 0.28, "pg": 0.0, "pd": 0.0, "sa": -1.0, "sg": 45, "sd": 32, "bl": 1.6, "bo": 0.62, "ond": 0.8, "bs": -0.6, "serre": 0.0, "sueur": 1.0, "tr": 0.9, "la": 0.94, "ht": 1.14, "pale": 0.5, "cerne": 1.0, "main": 1.0},
	"mort": {"og": 0.92, "od": 0.92, "pup": 0.4, "pg": 0.48, "pd": 0.42, "bas": 0.22, "sg": -4, "sd": 2, "bl": 0.75, "bo": 0.0, "bs": -0.25, "ht": 1.1, "la": 0.9, "cerne": 1.0, "pale": 0.6, "ep": -0.8, "y": -14},
	"pense": {"og": 0.95, "od": 1.5, "pup": 0.5, "px": -0.5, "py": -0.7, "pg": 0.62, "pd": 0.0, "bas": 0.25, "sg": -20, "sd": 40, "sa": 0.6, "bl": 0.85, "bo": 0.12, "bx": -0.9, "bs": -0.4, "langue": 1.0, "la": 1.1, "ht": 0.88, "veine": 1.0, "rouge": 0.5, "sueur": 1.0, "tr": 0.6, "fumee": 1.0},
	"doute": {"og": 1.0, "od": 1.2, "px": -0.55, "py": 0.4, "pup": 0.85, "pg": 0.3, "pd": 0.12, "sa": -0.8, "sg": 4, "sd": 32, "bl": 0.65, "bo": 0.03, "bs": -0.3, "bx": 0.6, "pen": 0.1, "ep": -0.3},
	"vide": {"og": 1.2, "od": 1.1, "px": -0.9, "py": 0.15, "pup": 0.6, "pg": 0.05, "pd": 0.3, "bl": 0.8, "bo": 0.3, "bs": -0.05, "langue": 0.5, "sg": 18, "sd": 6, "pen": 0.1},
	"extase": {"og": 1.6, "od": 1.6, "pup": 1.6, "etoile": 1.0, "pg": 0.0, "pd": 0.0, "bas": 0.18, "bs": 1.0, "bl": 1.7, "bo": 0.55, "serre": 0.0, "sg": 40, "sd": 40, "joues": 1.0, "la": 1.06, "tr": 0.2, "y": 14},
	"degout": {"og": 0.9, "od": 1.2, "pg": 0.5, "pd": 0.22, "bas": 0.35, "sg": -12, "sd": 28, "sa": 0.3, "bl": 1.3, "bo": 0.24, "bs": -0.9, "bx": 0.6, "ond": 0.7, "langue": 1.0, "vert": 0.8, "px": 0.6, "ht": 0.94, "pen": -0.1},
	"fond": {"og": 1.3, "od": 0.8, "pup": 0.4, "pg": 0.3, "pd": 0.5, "inc": -0.8, "bas": 0.0, "sa": -0.8, "bl": 1.2, "bo": 0.9, "bs": -0.9, "ond": 0.8, "mou": 1.0, "vert": 0.35, "sueur": 1.0, "ht": 1.2, "langue": 0.8, "cerne": 1.0},
	"poli": {"pg": 0.35, "pd": 0.35, "bs": 0.5, "bl": 0.9, "sg": 3, "sd": 3},
}

## Le décor plein écran d'un gros plan : [type, couleur claire, couleur sombre].
const DECORS := {
	"rayons": [1, Color(1.0, 0.85, 0.3), Color(0.97, 0.5, 0.2)],
	"vitesse": [2, Color(0.98, 0.3, 0.22), Color(0.28, 0.03, 0.12)],
	"larmes": [3, Color(0.4, 0.7, 0.95), Color(0.12, 0.2, 0.5)],
	"horreur": [3, Color(0.62, 0.68, 0.3), Color(0.24, 0.16, 0.3)],
	"extase": [1, Color(1.0, 0.72, 0.82), Color(0.98, 0.45, 0.62)],
	"norma": [4, Color(0.74, 0.75, 0.78), Color(0.45, 0.47, 0.53)],
	"cerveau": [3, Color(0.95, 0.5, 0.55), Color(0.5, 0.1, 0.3)],
}


static func complete(nom: String, gros := false) -> Dictionary:
	var r := REPOS.duplicate()
	r.merge(MINES[nom], true)
	if gros:
		r.detail = 1.0
	return r
