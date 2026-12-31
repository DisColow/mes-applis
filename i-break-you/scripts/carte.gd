class_name Carte
extends RefCounted
## Les retouches faites à la mapmonde dans l'éditeur (voir editeur.gd) : ce qui a bougé, ce qui est enlevé, ce qui est
## ajouté, le relief et les couleurs du sol. Le monde se construit comme d'habitude, et consulte sa carte à chaque pas.
##
## Chaque chose du monde d'origine a une clé faite de sa nature et de sa place d'origine (« caisse@-31,-66 », en décimètres) :
## ajouter autre chose au monde dans une mise à jour ne casse pas les cartes déjà faites. Une clé inconnue est ignorée.
##
## La carte livrée avec le jeu (res://cartes/monde.json) est son monde officiel, dessiné par Po. Celle reçue du PC (user://carte.json)
## passe devant, jusqu'à ce qu'une mise à jour apporte un monde officiel plus récent.

const VERSION := 1
const RECUE := "user://carte.json"
const LIVREE := "res://cartes/monde.json"
const ZONES := "res://cartes/zones/%s.json"
const MAX_OCTETS := 8_000_000
const HAUT := 40.0  ## Le relief ne bouge pas de plus que ça.

## Ce qu'on peut peindre par terre. L'alpha dit si l'herbe y pousse (voir ombrages/sol.gdshader).
const PEINTURES := [
	{"nom": "Prairie", "c": Color(0.5, 0.8, 0.35, 1.0)}, {"nom": "Herbe sèche", "c": Color(0.8, 0.8, 0.38, 1.0)},
	{"nom": "Sous-bois", "c": Color(0.34, 0.66, 0.36, 1.0)}, {"nom": "Terre", "c": Color(0.74, 0.5, 0.34, 0.0)},
	{"nom": "Chemin", "c": Color(0.95, 0.79, 0.52, 0.0)}, {"nom": "Sable", "c": Color(1.0, 0.88, 0.6, 0.0)},
	{"nom": "Goudron", "c": Color(0.52, 0.54, 0.64, 0.0)}, {"nom": "Pavés", "c": Color(0.78, 0.77, 0.84, 0.0)},
	{"nom": "Roche", "c": Color(0.6, 0.55, 0.8, 0.0)}, {"nom": "Neige", "c": Color(1.0, 1.0, 1.0, 0.0)},
]
## Les bâtiments simples, à régler comme on veut. `mat` suit Batiment.Mat.
const MAISONS := {
	"bois": {"nom": "Maison en bois", "mat": 0, "l": 5, "p": 5, "h": 2, "mur": Color(1.0, 0.87, 0.55), "toit": Color(0.93, 0.27, 0.25), "pignon": true, "camp": 0},
	"brique": {"nom": "Maison en brique", "mat": 1, "l": 5, "p": 6, "h": 3, "mur": Color(0.95, 0.47, 0.38), "toit": Color(0.2, 0.55, 0.78), "pignon": true, "camp": 0},
	"beton": {"nom": "Immeuble", "mat": 2, "l": 5, "p": 5, "h": 8, "mur": Color(0.74, 0.67, 0.9), "toit": Color(0.9, 0.3, 0.3), "pignon": false, "camp": 1},
	"acier": {"nom": "Tour en acier", "mat": 3, "l": 5, "p": 5, "h": 10, "mur": Color(0.58, 0.62, 0.86), "toit": Color(0.88, 0.2, 0.2), "pignon": false, "camp": 1},
}
const OBJETS := {
	"sapin": "Sapin", "arbre": "Arbre", "citadine": "Citadine", "tacot": "Tacot", "fourgon": "Fourgon", "caisse": "Caisse", "explosif": "Caisse explosive",
	"botte": "Botte de foin", "cloture": "Clôture", "grillage": "Grillage", "lampadaire": "Lampadaire", "bancgris": "Banc", "barriere": "Barrière", "sacs": "Sacs de sable",
	"benne": "Benne", "agglo": "Panneau de ville", "direction": "Panneau vert", "interdit": "Panneau interdit", "danger": "Panneau danger",
	"pompiers": "Camion de pompiers", "pompe": "Pompe à essence", "arbregris": "Arbre homologué", "bureau": "Bureau", "photocopieuse": "Photocopieuse",
	"etagere": "Étagère à dossiers", "toile": "Tableau gris", "bocaux": "Bocaux de couleurs",
}  ## Ceux du jeu. Il y en a bien plus dans Bazar.FICHES.
const PANNEAUX := ["agglo", "direction", "interdit", "danger"]
const ENNEMIS := {"0": "Automate", "1": "Lance-roquettes", "3": "Mitrailleur", "2": "Char"}
const COTES := {"l": [3, 9], "p": [3, 9], "h": [1, 16]}

static var permise := true  ## Les essais jouent sur le monde d'origine.
static var edition := false  ## Dans l'éditeur : ce qui est enlevé est construit quand même, mais caché.
static var imposee: Carte  ## Celle de l'éditeur, quand on y essaie sa carte.
static var _gardee: Carte
static var _lue := false

var nom := "Ma carte"
var zone := "monde"  ## La carte du jeu que ces retouches concernent (voir Mondes).
var theme := "prairie"  ## Le sol d'une zone créée dans l'éditeur.
var zones := {}  ## Dans la grande carte : id -> les retouches de chaque autre zone. Un seul fichier porte tout le monde.
var date := 0.0
var contre := 0.0  ## Reçue sur le téléphone : la date du monde officiel qu'elle remplace.
var bouge := {}  ## clé -> [x, z, rotation], et [largeur, profondeur] en plus pour un bâtiment
var enleve := {}  ## clé -> true
var ajoute: Array[Dictionary] = []  ## {id, genre, quoi, x, z, rot, …}
var relief := {"sol": {}, "plaine": {}}  ## point de grille -> mètres en plus ou en moins
var _dernier_id := 0
var peinture := {"sol": {}, "plaine": {}}  ## point de grille -> rang dans PEINTURES


const ADOUCI := [1, 4, 6, 4, 1]


## Ce qui est peint par-dessus l'herbe en un point de grille : la couleur, et son poids en alpha. Plus d'un demi là où c'est peint,
## moins ailleurs. Entre les deux, les voisins l'arrondissent : le bord ne fait plus de marches.
## Les peintures d'herbe (alpha 1) n'en sont pas : elles teintent la prairie.
static func couvert(peint: Dictionary, k: int, nx: int) -> Color:
	var s := Vector3.ZERO
	var poids := 0.0
	var i := k % nx
	for dj in range(-2, 3):
		for di in range(-2, 3):
			if i + di < 0 or i + di >= nx:
				continue
			var n: int = peint.get(k + dj * nx + di, -1)
			if n < 0 or PEINTURES[n].c.a > 0.5:
				continue
			var w := float(ADOUCI[di + 2] * ADOUCI[dj + 2]) / 256.0
			s += Vector3(PEINTURES[n].c.r, PEINTURES[n].c.g, PEINTURES[n].c.b) * w
			poids += w
	if poids == 0.0:
		return Color(0, 0, 0, 0)
	s /= poids
	var ici: int = peint.get(k, -1)
	if ici >= 0 and PEINTURES[ici].c.a < 0.5:
		return Color(PEINTURES[ici].c, maxf(poids, 0.53) if poids > 0.42 else 0.6)  # Un point peint tout seul se voit quand même.
	return Color(s.x, s.y, s.z, minf(poids, 0.46))


## La même chose entre les points : (i, j) en cases.
static func recouvre(peint: Dictionary, i: float, j: float, nx: int) -> bool:
	if peint.is_empty():
		return false
	var k := int(j) * nx + int(i)
	var peints := 0
	for n: int in [k, k + 1, k + nx, k + nx + 1]:
		var p: int = peint.get(n, -1)
		peints += int(p >= 0 and PEINTURES[p].c.a < 0.5)
	if peints == 0 or peints == 4:  # Le plus souvent, on n'est pas sur le bord.
		return peints == 4
	var u := i - floorf(i)
	return lerpf(lerpf(couvert(peint, k, nx).a, couvert(peint, k + 1, nx).a, u), lerpf(couvert(peint, k + nx, nx).a, couvert(peint, k + nx + 1, nx).a, u), j - floorf(j)) > 0.47


## La teinte de l'herbe en un point de grille, si une peinture d'herbe la change.
static func herbe_peinte(peint: Dictionary, k: int, c: Color) -> Color:
	var n: int = peint.get(k, -1)
	return PEINTURES[n].c if n >= 0 and PEINTURES[n].c.a > 0.5 else c


# --- Celle du jeu ------------------------------------------------------------------

static func courante() -> Carte:
	if imposee:
		return imposee
	if not permise:
		return Carte.new()
	if not _lue:
		_lue = true
		_gardee = choisis(ouvre(RECUE), ouvre(LIVREE))
	return _gardee


## Les retouches d'une zone. Vides si l'éditeur n'y a jamais touché.
static func pour(id: String) -> Carte:
	var c := courante()
	if id == "monde":
		return c
	return c.zones[id] if c.zones.has(id) else neuve(id)


## La carte toute meublée que le jeu livre pour cette zone, ou rien.
static func livree(id: String) -> String:
	if id.begins_with(Defis.ZONE):
		return Defis.chemin(id.trim_prefix(Defis.ZONE))
	return ZONES % id if id == Mondes.VALLEE else ""


## Une carte sans retouche. Pour un défi ou la vallée, c'est déjà tout un décor.
static func neuve(id: String) -> Carte:
	var c := ouvre(livree(id)) if livree(id) else null
	if c == null:
		c = Carte.new()
	c.zone = id
	return c


## Un défi ou une vallée seulement ouverts, pas retouché : rien à garder, il suivra les prochaines versions du jeu.
func _comme_livree() -> bool:
	if livree(zone) == "":
		return false
	var c := neuve(zone)
	return JSON.stringify([bouge, enleve, ajoute, relief, peinture], "", true) == JSON.stringify([c.bouge, c.enleve, c.ajoute, c.relief, c.peinture], "", true)


static func choisis(du_pc: Carte, officielle: Carte) -> Carte:
	if officielle == null:
		officielle = Carte.new()
	return du_pc if du_pc and (du_pc.date > officielle.date or du_pc.contre == officielle.date) else officielle


## Garde une carte venue du PC. Elle vaut pour le monde officiel d'aujourd'hui, même si elle est plus vieille que lui.
func garde_recue() -> bool:
	var o := ouvre(LIVREE)
	contre = o.date if o else 0.0
	relis()
	return enregistre(RECUE)


## Joue-t-on sur une carte venue du PC ?
static func recue_en_place() -> bool:
	if not recue():
		return false
	var c := ouvre(RECUE)
	return c != null and choisis(c, ouvre(LIVREE)) == c


static func relis() -> void:
	_lue = false


static func recue() -> bool:
	return FileAccess.file_exists(RECUE)


static func oublie_recue() -> void:
	if recue():
		DirAccess.remove_absolute(RECUE)
	relis()


func vide() -> bool:
	return bouge.is_empty() and enleve.is_empty() and ajoute.is_empty() and relief.sol.is_empty() and relief.plaine.is_empty() and peinture.sol.is_empty() and peinture.plaine.is_empty()


## Ce qui la distingue d'une autre. Les couleurs du sol ne comptent pas : une partie en cours leur survit.
func empreinte() -> int:
	if bouge.is_empty() and enleve.is_empty() and ajoute.is_empty() and relief.sol.is_empty() and relief.plaine.is_empty():
		return 0
	var d := en_dictionnaire()
	return JSON.stringify([d.bouge, d.enleve, d.ajoute, d.relief], "", true).hash()


static func nom_objet(quoi: String) -> String:
	if Decoupe.GENRES.has(quoi):
		return Decoupe.GENRES[quoi].nom
	if quoi == "portail":
		return "Portail vers une zone"
	return Bazar.FICHES[quoi].nom if Bazar.a(quoi) else OBJETS.get(quoi, quoi.capitalize())


static func cle(quoi: String, x: float, z: float) -> String:
	return "%s@%d,%d" % [quoi, roundi(x * 10.0), roundi(z * 10.0)]


# --- Fichier -----------------------------------------------------------------------

func en_dictionnaire() -> Dictionary:
	var aj := []
	for a in ajoute:
		var c := a.duplicate()
		for k: String in ["mur", "toit"]:
			if c.has(k) and c[k] is Color:
				c[k] = (c[k] as Color).to_html(false)
		aj.append(c)
	var l := enleve.keys()
	l.sort()
	var d := {"version": VERSION, "nom": nom, "date": date, "cases": Plaine.N, "bouge": bouge.duplicate(true), "enleve": l, "ajoute": aj,
		"relief": {"sol": _range(relief.sol), "plaine": _range(relief.plaine)}, "peinture": {"sol": _range(peinture.sol), "plaine": _range(peinture.plaine)}}
	if contre > 0.0:
		d.contre = contre
	if zone != "monde":
		d.zone = zone
		d.theme = theme
	if not zones.is_empty():
		d.zones = {}
		for id: String in zones:
			if not zones[id]._comme_livree():
				d.zones[id] = zones[id].en_dictionnaire()
	return d


## Une grille clairsemée, à plat : [point, valeur, point, valeur…].
static func _range(d: Dictionary) -> Array:
	var cles := d.keys()
	cles.sort()
	var l := []
	for k: int in cles:
		l.append(k)
		l.append(snappedf(d[k], 0.01))
	return l


static func _etale(l: Variant, taille: int, mini_: float, maxi_: float, entier: bool) -> Dictionary:
	var d := {}
	if l is Array:
		for k in range(0, l.size() - 1, 2):
			if _nombre(l[k]) and _nombre(l[k + 1]) and int(l[k]) >= 0 and int(l[k]) < taille:
				var v := clampf(l[k + 1], mini_, maxi_)
				d[int(l[k])] = int(v) if entier else v
	return d


## Les points d'une grille de 89 par 89 dans celle d'aujourd'hui, qui commence 50 m plus au sud.
static func _agrandit(l: Array) -> Array:
	var r := l.duplicate()
	for k in range(0, r.size(), 2):
		if _nombre(r[k]):
			r[k] = (int(r[k]) / 89 + 10) * (Plaine.N + 1) + int(r[k]) % 89
	return r


static func _nombre(v: Variant) -> bool:
	return (v is float or v is int) and is_finite(v)


func en_texte() -> String:
	return JSON.stringify(en_dictionnaire(), "", true)


## Lit une carte venue d'ailleurs. Rien n'y est cru sur parole : ce qui est abîmé est laissé de côté. Null si ce n'en est pas une.
static func lis(texte: String) -> Carte:
	if texte.length() > MAX_OCTETS:
		return null
	var j := JSON.new()
	if j.parse(texte) != OK or not j.data is Dictionary:
		return null
	var d: Dictionary = j.data
	if not _nombre(d.get("version")) or int(d.version) < 1 or int(d.version) > VERSION:
		return null
	return depuis(d)


static func depuis(d: Dictionary) -> Carte:
	var c := Carte.new()
	c.zone = str(d.get("zone", "monde")).left(40)
	c.theme = str(d.get("theme", "prairie"))
	if not Mondes.THEMES.has(c.theme):
		c.theme = "prairie"
	var z: Variant = d.get("zones")
	if z is Dictionary and c.zone == "monde":
		for id: Variant in z:
			if id is String and id != "monde" and id.length() <= 40 and z[id] is Dictionary and c.zones.size() < Mondes.MAX + Mondes.FIXES.size():
				z[id].erase("zones")
				c.zones[id] = depuis(z[id])
				c.zones[id].zone = id
	c.nom = str(d.get("nom", c.nom)).left(60)
	c.date = float(d.date) if _nombre(d.get("date")) else 0.0
	c.contre = float(d.contre) if _nombre(d.get("contre")) else 0.0
	var b: Variant = d.get("bouge")
	if b is Dictionary:
		for k: Variant in b:
			if k is String and b[k] is Array and b[k].size() in [3, 5] and b[k].all(_nombre):
				c.bouge[k] = (b[k] as Array).duplicate()
	var e: Variant = d.get("enleve")
	if e is Array:
		for k: Variant in e:
			if k is String:
				c.enleve[k] = true
	var a: Variant = d.get("ajoute")
	if a is Array:
		for x: Variant in a:
			var bon := _ajout(x)
			if not bon.is_empty():
				c.ajoute.append(bon)
	if c.zone == "monde":
		for e0: Dictionary in Eau.ANCIENNES:  # L'eau de la 0.60 que l'éditeur avait déplacée : on la garde où il l'a mise.
			var k := cle(e0.quoi, e0.x, e0.z)
			if c.bouge.has(k) and not c.enleve.has(k):
				var ici: Array = c.bouge[k]
				c.ajoute.append(_ajout(e0.merged({"id": c.neuf_id(), "genre": "eau", "x": ici[0], "z": ici[1], "rot": ici[2]}, true)))
			c.bouge.erase(k)
			c.enleve.erase(k)
	if c.zone == "monde" and int(d.get("cases", 88)) == 88:  # La plaine a grandi : ce qu'il avait modelé et peint garde sa place.
		for g: String in ["relief", "peinture"]:
			if d.get(g) is Dictionary and d[g].get("plaine") is Array:
				d[g] = d[g].duplicate()
				d[g].plaine = _agrandit(d[g].plaine)
	for quoi: String in ["sol", "plaine"]:
		var taille := Sol.NX * Sol.NZ if quoi == "sol" else (Plaine.N + 1) * (Plaine.N + 1)
		var r: Variant = d.get("relief")
		if r is Dictionary:
			c.relief[quoi] = _etale(r.get(quoi), taille, -HAUT, HAUT, false)
		var p: Variant = d.get("peinture")
		if p is Dictionary:
			c.peinture[quoi] = _etale(p.get(quoi), taille, 0, PEINTURES.size() - 1, true)
	return c


static func _ajout(x: Variant) -> Dictionary:
	if not x is Dictionary or not (_nombre(x.get("id")) and _nombre(x.get("x")) and _nombre(x.get("z")) and _nombre(x.get("rot"))):
		return {}
	var genre := str(x.get("genre"))
	var quoi := str(x.get("quoi"))
	var a := {"id": int(x.id), "genre": genre, "quoi": quoi, "x": float(x.x), "z": float(x.z), "rot": float(x.rot)}
	match genre:
		"objet":
			if not OBJETS.has(quoi) and not Bazar.a(quoi):
				return {}
			if quoi in PANNEAUX:
				a.dessous = str(x.get("dessous", "")).left(80)
				a.dessus = str(x.get("dessus", "")).left(40)
			if _nombre(x.get("e")):
				a.e = clampf(x.e, 0.5, 3.0)
		"decoupe":
			if not Decoupe.GENRES.has(quoi):
				return {}
			for k: String in Decoupe.COTES:
				a[k] = clampf(x[k] if _nombre(x.get(k)) else Decoupe.GENRES[quoi][k], Decoupe.COTES[k][0], Decoupe.COTES[k][1])
			a.theme = str(x.get("theme", "prairie"))
			if not Decoupe.PEINTURES.has(a.theme):
				a.theme = "prairie"
		"portail":
			a.vers = str(x.get("vers", "")).left(40)
		"ennemi":
			if not ENNEMIS.has(quoi):
				return {}
		"batiment":
			if not MAISONS.has(quoi):
				return {}
			var m: Dictionary = MAISONS[quoi]
			for k: String in COTES:
				a[k] = clampi(int(x[k]) if _nombre(x.get(k)) else int(m[k]), COTES[k][0], COTES[k][1])
			for k: String in ["mur", "toit"]:
				var v: Variant = x.get(k)
				a[k] = v if v is Color else (Color.html(v) if v is String and Color.html_is_valid(v) else m[k])
			a.pignon = bool(x.pignon) if x.get("pignon") is bool else m.pignon
			a.camp = clampi(int(x.camp), 0, 1) if _nombre(x.get("camp")) else m.camp
		"eau":
			for k: String in {"lac": ["rx", "rz", "prof", "monte"], "riviere": ["l", "prof", "monte"], "cascade": ["l", "h", "monte"]}.get(quoi, []):
				a[k] = clampf(x[k] if _nombre(x.get(k)) else {"rx": 12.0, "rz": 9.0, "l": 12.0, "prof": 3.5, "h": 12.0, "monte": 0.0}[k], Eau.COTES[k][0], Eau.COTES[k][1])
			if quoi == "cascade" and _nombre(x.get("muscle")):
				a.muscle = clampi(int(x.muscle), 0, 1)
			if quoi == "riviere":
				var pts: Variant = x.get("pts")
				if not pts is Array or pts.size() < 4 or pts.size() > Eau.MAX_POINTS * 2 or pts.size() % 2 or not pts.all(_nombre):
					return {}
				a.pts = pts.map(func(v: Variant) -> float: return snappedf(clampf(v, -500.0, 500.0), 0.1))
			elif not quoi in ["lac", "cascade"]:
				return {}
		"metier":
			pass  # Vérifié au moment de le poser : le catalogue peut avoir grandi depuis.
		_:
			return {}
	return a


static func ouvre(chemin: String) -> Carte:
	if not FileAccess.file_exists(chemin):
		return null
	var f := FileAccess.open(chemin, FileAccess.READ)
	if f == null or f.get_length() > MAX_OCTETS:
		return null
	return lis(f.get_as_text())


## Écrite à côté puis mise à sa place : coupée en pleine écriture, l'ancienne reste bonne.
func enregistre(chemin: String) -> bool:
	DirAccess.make_dir_recursive_absolute(chemin.get_base_dir())
	var f := FileAccess.open(chemin + ".neuf", FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(en_texte())
	var ok := f.get_error() == OK
	f.close()
	return ok and DirAccess.rename_absolute(chemin + ".neuf", chemin) == OK


func copie() -> Carte:
	var c := Carte.new()
	c.nom = nom
	c.date = date
	c.zone = zone
	c.theme = theme
	c.zones = zones  # Partagées : annuler ici ne défait rien ailleurs.
	c.bouge = bouge.duplicate(true)
	c.enleve = enleve.duplicate()
	c.ajoute.assign(ajoute.map(func(a: Dictionary) -> Dictionary: return a.duplicate()))
	c._dernier_id = _dernier_id
	c.relief = relief.duplicate(true)
	c.peinture = peinture.duplicate(true)
	return c


# --- Ce que le monde lui demande ----------------------------------------------------

func neuf_id() -> int:
	if _dernier_id == 0:
		for a in ajoute:
			_dernier_id = maxi(_dernier_id, a.id)
	_dernier_id += 1
	return _dernier_id


## L'emprise au sol d'un bâtiment ajouté, en blocs, une fois tourné.
static func emprise(a: Dictionary) -> Vector2i:
	var t := Vector2i(5, 5)
	if a.genre == "batiment":
		t = Vector2i(a.l, a.p)
	elif Metiers.FICHES.has(a.quoi):
		t = Metiers.emprise(a.quoi, 0)
	return Vector2i(t.y, t.x) if quart(a.rot) % 2 else t


static func quart(rot: float) -> int:
	return posmod(roundi(rot / (PI / 2)), 4)


static func dans_plaine(x: float) -> bool:
	return x > Plaine.X0


## Les replats sous les bâtiments posés dans la Grande Plaine : [centre, demi-emprise en mètres].
func replats_plaine() -> Array:
	var l := []
	for k: String in bouge:
		var b: Array = bouge[k]
		if b.size() == 5 and dans_plaine(b[0]) and not enleve.has(k):
			l.append([Vector2(b[0], b[1]), Vector2(b[3], b[4]) * Batiment.T * 0.5])
	for a in ajoute:
		if (a.genre == "batiment" or (a.genre == "metier" and Metiers.FICHES.has(a.quoi))) and dans_plaine(a.x):
			l.append([Vector2(a.x, a.z), Vector2(emprise(a)) * Batiment.T * 0.5])
	return l


## Là où le sol ne se retouche pas : les bords, pour rester raccordé, et les lieux de l'histoire faits sur mesure.
static func fige(x: float, z: float) -> bool:
	if x > Plaine.X0:
		var bord := minf(minf(x - Plaine.X0 - 12.0, Plaine.X1 - x - 6.0), minf(Plaine.Z0 - z - 6.0, z - Plaine.Z1 - 6.0))
		return bord < 0.0 or Camps.dedans(Vector2(x, z), Camps.PLAT + 3.0) or (x < 95.0 and absf(z - Plaine.PASSAGE) < 9.0)
	return au_bord(x, z) or Barrages.reserve(x, z)


static func au_bord(x: float, z: float) -> bool:
	return x < Sol.X0 + 9.0 or x > -Sol.X0 - 9.0 or z > Sol.Z0 - 10.0 or z < Sol.Z0 - (Sol.NZ - 1) * Sol.PAS + 10.0


## Peut-on poser quelque chose ici ? Vide si oui, sinon la raison.
static func refus(x: float, z: float, demi := 0.0) -> String:
	if x > Monde.BORD_X:
		if x + demi > Plaine.X1 - 12.0 or z + demi > Plaine.Z0 - 12.0 or z - demi < Plaine.Z1 + 12.0:
			return "Hors de la carte"
		if x - demi < Plaine.X0:
			return "Trop près du pont"
	elif absf(x) + demi > Monde.BORD_X or z + demi > Monde.DEBUT_Z or z - demi < Monde.FOND_Z:
		return "Hors de la carte"
	for d: Vector2 in [Vector2.ZERO, Vector2(demi, demi), Vector2(-demi, demi), Vector2(demi, -demi), Vector2(-demi, -demi)]:
		if Barrages.reserve(x + d.x, z + d.y):
			return "Réservé à un grand barrage"
	if demi > 1.5 and Camps.dedans(Vector2(x, z), demi + 2.0):
		return "Réservé à un camp de NORMA"
	return ""
