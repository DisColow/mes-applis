class_name Bazar
## Tout ce qui se pose dans l'éditeur en plus des objets du jeu : jardin, ferme, rue, chantier, NORMA et bêtises à renverser.
## Pour en ajouter un : une ligne dans FICHES, son dessin dans dessine(). La palette, la carte et le jeu suivent tout seuls.
## Le dessin se fait autour de l'origine, posé sur y = 0, l'avant vers +z.

## `t` : la boîte de choc. `c` : la couleur des débris. En option : pv, xp, rayon (planche), frein, solidite (tirs), abri (on s'y cache),
## entier (s'envole d'un bloc au lieu d'éclater), explosif.
const FICHES := {
	"buisson": {"nom": "Buisson", "t": Vector3(1.6, 1.2, 1.6), "c": Color(0.35, 0.68, 0.32), "frein": 0.98},
	"buisson_fleuri": {"nom": "Buisson fleuri", "t": Vector3(1.6, 1.2, 1.6), "c": Color(0.42, 0.74, 0.36), "frein": 0.98},
	"haie": {"nom": "Haie", "t": Vector3(3.2, 1.4, 0.9), "c": Color(0.3, 0.62, 0.3), "rayon": 1.5},
	"fleurs": {"nom": "Massif de fleurs", "t": Vector3(2.0, 0.6, 1.4), "c": Color(0.98, 0.5, 0.65), "frein": 1.0},
	"rocher": {"nom": "Rocher", "t": Vector3(1.7, 1.2, 1.5), "c": Color(0.7, 0.66, 0.84), "pv": 6.0, "solidite": 60.0, "abri": true, "frein": 0.5},
	"gros_rocher": {"nom": "Gros rocher", "t": Vector3(3.6, 3.0, 3.2), "c": Color(0.66, 0.62, 0.82), "pv": 14.0, "solidite": 200.0, "abri": true, "rayon": 1.8, "frein": 0.3, "xp": 8},
	"souche": {"nom": "Souche", "t": Vector3(1.1, 0.8, 1.1), "c": Color(0.62, 0.42, 0.28), "pv": 2.0},
	"tronc": {"nom": "Tronc couché", "t": Vector3(4.2, 1.0, 1.0), "c": Color(0.6, 0.4, 0.27), "pv": 3.0, "solidite": 26.0, "abri": true, "rayon": 1.9, "frein": 0.7},
	"champignon": {"nom": "Champignon géant", "t": Vector3(2.0, 2.6, 2.0), "c": Color(0.92, 0.26, 0.24), "pv": 2.0, "xp": 5},
	"banc": {"nom": "Banc en bois", "t": Vector3(2.2, 1.1, 0.8), "c": Color(0.78, 0.52, 0.32), "rayon": 1.0},
	"pique_nique": {"nom": "Table de pique-nique", "t": Vector3(2.4, 1.0, 2.2), "c": Color(0.8, 0.56, 0.34), "rayon": 1.2},
	"parasol": {"nom": "Parasol", "t": Vector3(2.4, 2.8, 2.4), "c": Color(0.96, 0.32, 0.3), "rayon": 0.6},
	"puits": {"nom": "Puits", "t": Vector3(2.0, 3.0, 2.0), "c": Color(0.78, 0.75, 0.86), "pv": 4.0, "solidite": 40.0, "abri": true, "rayon": 1.2, "frein": 0.6, "xp": 6},
	"fontaine": {"nom": "Fontaine", "t": Vector3(4.0, 2.8, 4.0), "c": Color(0.84, 0.82, 0.92), "pv": 6.0, "solidite": 70.0, "abri": true, "rayon": 2.1, "frein": 0.4, "xp": 12},
	"statue": {"nom": "Statue", "t": Vector3(1.6, 4.2, 1.6), "c": Color(0.86, 0.85, 0.94), "pv": 5.0, "solidite": 40.0, "abri": true, "rayon": 1.0, "xp": 10},
	"linge": {"nom": "Corde à linge", "t": Vector3(4.0, 2.2, 0.4), "c": Color(0.97, 0.95, 0.9), "rayon": 1.8, "frein": 0.98},
	"nain": {"nom": "Nain de jardin", "t": Vector3(0.7, 1.3, 0.7), "c": Color(0.92, 0.25, 0.22), "rayon": 0.4, "xp": 3},
	"niche": {"nom": "Niche", "t": Vector3(1.5, 1.5, 1.7), "c": Color(0.85, 0.35, 0.28)},
	"boite_lettres": {"nom": "Boîte aux lettres", "t": Vector3(0.6, 1.5, 0.8), "c": Color(1.0, 0.8, 0.2), "rayon": 0.35},
	"barbecue": {"nom": "Barbecue", "t": Vector3(1.0, 1.3, 1.0), "c": Color(0.25, 0.22, 0.32), "rayon": 0.6},
	"balancoire": {"nom": "Balançoire", "t": Vector3(3.4, 2.7, 1.8), "c": Color(0.95, 0.35, 0.3), "rayon": 1.6},
	"toboggan": {"nom": "Toboggan", "t": Vector3(1.2, 2.6, 4.4), "c": Color(0.3, 0.65, 0.95), "rayon": 1.6, "pv": 2.0},
	"epouvantail": {"nom": "Épouvantail", "t": Vector3(2.0, 2.5, 0.6), "c": Color(0.93, 0.78, 0.38), "rayon": 0.7},
	"ruche": {"nom": "Ruche", "t": Vector3(1.0, 1.5, 1.0), "c": Color(1.0, 0.8, 0.35), "rayon": 0.6},
	"brouette": {"nom": "Brouette", "t": Vector3(0.9, 0.9, 1.9), "c": Color(0.35, 0.65, 0.42)},
	"bois": {"nom": "Tas de bûches", "t": Vector3(2.6, 1.4, 1.2), "c": Color(0.76, 0.52, 0.33), "pv": 2.0, "solidite": 26.0, "abri": true, "rayon": 1.3},
	"charrette": {"nom": "Charrette", "t": Vector3(1.8, 1.7, 3.4), "c": Color(0.74, 0.5, 0.32), "rayon": 1.5, "frein": 0.7, "pv": 2.0},
	"abreuvoir": {"nom": "Abreuvoir", "t": Vector3(2.6, 0.9, 1.1), "c": Color(0.72, 0.74, 0.82), "rayon": 1.2},
	"silo": {"nom": "Silo", "t": Vector3(3.0, 7.6, 3.0), "c": Color(0.86, 0.88, 0.95), "pv": 10.0, "solidite": 90.0, "abri": true, "rayon": 1.6, "frein": 0.3, "xp": 20},
	"tracteur": {"nom": "Tracteur", "t": Vector3(2.2, 2.6, 3.6), "c": Color(0.35, 0.72, 0.34), "pv": 6.0, "solidite": 50.0, "rayon": 1.8, "frein": 0.5, "xp": 14, "entier": true},
	"feu": {"nom": "Feu tricolore", "t": Vector3(0.5, 3.8, 0.5), "c": Color(0.2, 0.18, 0.28), "rayon": 0.3, "frein": 0.85, "xp": 4, "entier": true},
	"arret_bus": {"nom": "Arrêt de bus", "t": Vector3(3.8, 2.7, 1.5), "c": Color(0.6, 0.85, 0.98), "rayon": 1.8, "pv": 2.0, "xp": 6},
	"cabine": {"nom": "Cabine téléphonique", "t": Vector3(1.3, 2.8, 1.3), "c": Color(0.9, 0.2, 0.18), "pv": 2.0, "xp": 5},
	"poubelle": {"nom": "Poubelle", "t": Vector3(0.9, 1.3, 0.9), "c": Color(0.35, 0.68, 0.42), "rayon": 0.5, "entier": true},
	"bouche": {"nom": "Bouche d'incendie", "t": Vector3(0.6, 1.1, 0.6), "c": Color(0.92, 0.22, 0.18), "rayon": 0.35, "pv": 2.0, "entier": true},
	"cone": {"nom": "Cône de chantier", "t": Vector3(0.7, 1.0, 0.7), "c": Color(1.0, 0.5, 0.15), "rayon": 0.35, "frein": 1.0, "entier": true},
	"horloge": {"nom": "Horloge de rue", "t": Vector3(0.7, 4.2, 0.7), "c": Color(0.25, 0.5, 0.42), "rayon": 0.35, "pv": 3.0, "xp": 5, "entier": true},
	"kiosque": {"nom": "Kiosque à journaux", "t": Vector3(2.8, 3.4, 2.8), "c": Color(0.28, 0.6, 0.45), "pv": 4.0, "solidite": 30.0, "abri": true, "rayon": 1.5, "xp": 10},
	"bus": {"nom": "Bus", "t": Vector3(2.6, 3.2, 8.4), "c": Color(1.0, 0.76, 0.2), "pv": 12.0, "solidite": 100.0, "rayon": 3.0, "frein": 0.35, "xp": 26, "entier": true},
	"pneus": {"nom": "Tour de pneus", "t": Vector3(1.3, 2.4, 1.3), "c": Color(0.2, 0.18, 0.27), "rayon": 0.7, "xp": 4},
	"palettes": {"nom": "Pile de palettes", "t": Vector3(1.7, 1.6, 1.7), "c": Color(0.85, 0.64, 0.4), "rayon": 0.9, "xp": 4},
	"tuyaux": {"nom": "Gros tuyaux", "t": Vector3(3.4, 2.2, 3.0), "c": Color(0.78, 0.78, 0.84), "pv": 5.0, "solidite": 60.0, "abri": true, "rayon": 1.8, "frein": 0.5, "xp": 8},
	"betonniere": {"nom": "Bétonnière", "t": Vector3(1.6, 2.0, 1.8), "c": Color(1.0, 0.6, 0.2), "pv": 3.0, "xp": 6, "entier": true},
	"toilettes": {"nom": "Toilettes de chantier", "t": Vector3(1.6, 2.9, 1.6), "c": Color(0.25, 0.6, 0.9), "pv": 2.0, "xp": 8},
	"echafaudage": {"nom": "Échafaudage", "t": Vector3(4.2, 5.4, 1.6), "c": Color(0.95, 0.72, 0.25), "pv": 4.0, "rayon": 1.9, "xp": 10},
	"baril": {"nom": "Baril explosif", "t": Vector3(1.0, 1.4, 1.0), "c": Color(0.95, 0.25, 0.16), "rayon": 0.6, "solidite": 4.0, "xp": 6, "explosif": true},
	"mirador": {"nom": "Mirador de NORMA", "t": Vector3(2.8, 7.4, 2.8), "c": Color(0.6, 0.62, 0.72), "pv": 8.0, "solidite": 60.0, "rayon": 1.6, "frein": 0.4, "xp": 18},
	"projecteur": {"nom": "Projecteur", "t": Vector3(1.4, 4.4, 1.0), "c": Color(1.0, 0.95, 0.6), "rayon": 0.5, "pv": 2.0, "xp": 6},
	"haut_parleur": {"nom": "Haut-parleur", "t": Vector3(1.2, 4.4, 1.2), "c": Color(0.6, 0.63, 0.72), "rayon": 0.4, "pv": 2.0, "xp": 6},
	"drapeau": {"nom": "Drapeau de NORMA", "t": Vector3(0.5, 6.0, 0.5), "c": Color(0.88, 0.2, 0.2), "rayon": 0.3, "xp": 6},
	"tente": {"nom": "Tente", "t": Vector3(3.6, 2.4, 4.0), "c": Color(0.5, 0.56, 0.72), "pv": 2.0, "rayon": 1.9, "xp": 8},
	"conteneur": {"nom": "Conteneur", "t": Vector3(2.6, 2.8, 6.2), "c": Color(0.9, 0.42, 0.28), "pv": 12.0, "solidite": 160.0, "abri": true, "rayon": 2.4, "frein": 0.35, "xp": 18},
	"herisson": {"nom": "Croisillon anti-planche", "t": Vector3(2.0, 1.7, 2.0), "c": Color(0.5, 0.52, 0.62), "pv": 4.0, "solidite": 60.0, "abri": true, "rayon": 1.1, "frein": 0.4},
	"pile_caisses": {"nom": "Pyramide de caisses", "t": Vector3(3.6, 3.4, 1.2), "c": Color(0.9, 0.62, 0.34), "pv": 2.0, "solidite": 20.0, "abri": true, "rayon": 1.7, "frein": 0.85, "xp": 12},
	"quille": {"nom": "Quille géante", "t": Vector3(1.2, 3.2, 1.2), "c": Color(0.99, 0.97, 0.92), "rayon": 0.6, "frein": 0.98, "xp": 5, "entier": true},
	"domino": {"nom": "Domino géant", "t": Vector3(1.8, 3.6, 0.6), "c": Color(0.98, 0.96, 0.9), "rayon": 0.9, "frein": 0.95, "xp": 5, "entier": true},
	"cible": {"nom": "Cible", "t": Vector3(2.0, 2.8, 0.5), "c": Color(0.95, 0.3, 0.26), "rayon": 0.9, "xp": 5},
	"canard": {"nom": "Canard géant", "t": Vector3(2.8, 3.2, 3.4), "c": Color(1.0, 0.82, 0.2), "pv": 3.0, "rayon": 1.6, "frein": 0.9, "xp": 12, "entier": true},
	"gateau": {"nom": "Gâteau géant", "t": Vector3(3.4, 3.4, 3.4), "c": Color(1.0, 0.72, 0.82), "pv": 4.0, "rayon": 1.8, "frein": 0.7, "xp": 14},
}
## Les tiroirs de la palette, dans l'ordre. Les objets du jeu (Carte.OBJETS) y sont rangés aussi.
const TIROIRS := {
	"Passages": ["portail"],
	"Limites": ["cime", "colline", "sapins", "immeubles", "paroi"],
	"Nature": ["sapin", "arbre", "buisson", "buisson_fleuri", "haie", "fleurs", "rocher", "gros_rocher", "souche", "tronc", "champignon"],
	"Jardin": ["banc", "pique_nique", "parasol", "puits", "fontaine", "statue", "linge", "nain", "niche", "boite_lettres", "barbecue", "balancoire", "toboggan"],
	"Ferme": ["botte", "cloture", "tracteur", "charrette", "silo", "epouvantail", "ruche", "brouette", "bois", "abreuvoir"],
	"Rue": ["citadine", "tacot", "fourgon", "bus", "pompiers", "lampadaire", "feu", "arret_bus", "cabine", "kiosque", "horloge", "poubelle", "bouche", "cone", "pompe"],
	"Panneaux": ["agglo", "direction", "interdit", "danger"],
	"Chantier": ["barriere", "benne", "palettes", "pneus", "tuyaux", "betonniere", "toilettes", "echafaudage"],
	"NORMA": ["grillage", "sacs", "mirador", "projecteur", "haut_parleur", "drapeau", "tente", "conteneur", "herisson", "arbregris", "bancgris"],
	"Bureaux": ["bureau", "photocopieuse", "etagere", "toile", "bocaux"],
	"À casser": ["caisse", "pile_caisses", "explosif", "baril", "quille", "domino", "cible", "canard", "gateau"],
}

const NOIR := Color(0.17, 0.14, 0.24)
const BLANC := Color(0.97, 0.96, 0.94)
const GRIS := Color(0.62, 0.65, 0.75)
const BOIS := Color(0.78, 0.54, 0.34)
const BOIS_SOMBRE := Color(0.58, 0.38, 0.26)
const ROUGE := Color(0.9, 0.22, 0.2)
const JAUNE := Color(1.0, 0.8, 0.22)
const VERRE := Color(0.62, 0.88, 1.0)
const PIERRE := Color(0.8, 0.78, 0.9)
const COUCHE := Vector3(0, 0, PI / 2)  ## Un cylindre couché en travers.
const AVANT := Vector3(PI / 2, 0, 0)  ## Un cylindre couché vers l'avant.


## Son genre dans la carte.
static func genre(quoi: String) -> String:
	return "decoupe" if Decoupe.GENRES.has(quoi) else ("portail" if quoi == "portail" else "objet")


static func a(quoi: String) -> bool:
	return FICHES.has(quoi)


static func regle(o: Objet, quoi: String) -> Vector3:
	var d: Dictionary = FICHES[quoi]
	o.couleur = d.c
	o.pv = d.get("pv", 1.0)
	o.xp = d.get("xp", 2)
	o.rayon = d.get("rayon", 0.8)
	o.frein = d.get("frein", 0.9)
	o.solidite = d.get("solidite", 8.0)
	o.abri = d.get("abri", false)
	o.fragile = not d.get("entier", false)
	o.explosif = d.get("explosif", false)
	return d.t


static func _roues(f: Formes, x: float, r: float, zs: Array, large := 0.4) -> void:
	f.lisse()
	for s: float in [-1.0, 1.0]:
		for z: float in zs:
			f.cylindre(r, r, large, Vector3(x * s, r, z), NOIR, COUCHE, 10).cylindre(r * 0.5, r * 0.5, large + 0.05, Vector3(x * s, r, z), BLANC, COUCHE, 8)
	f.lisse(false)


## Un poteau rond avec son socle.
static func _mat(f: Formes, h: float, coul: Color, r := 0.09) -> void:
	f.cylindre(r * 2.6, r * 2.0, 0.24, Vector3(0, 0.12, 0), coul.darkened(0.2), Vector3.ZERO, 8).cylindre(r, r * 0.85, h, Vector3(0, h * 0.5, 0), coul, Vector3.ZERO, 7)


static func dessine(f: Formes, quoi: String) -> void:
	var c: Color = FICHES[quoi].c
	match quoi:
		"buisson", "buisson_fleuri":
			for b: Array in [[-0.42, 0.5, 0.1, 0.62], [0.42, 0.46, 0.18, 0.56], [0.0, 0.72, -0.12, 0.7], [0.05, 0.42, 0.5, 0.48]]:
				f.boule(Vector3(b[3], b[3] * 0.85, b[3]), Vector3(b[0], b[1], b[2]), c.lightened(0.12 * b[1]), 7, 5)
			if quoi == "buisson_fleuri":
				for k in 11:
					var a := k * 2.4
					var y := 0.45 + 0.08 * (k % 9)
					var r := 1.02 * sqrt(maxf(0.1, 1.0 - pow((y - 0.4) / 1.0, 2.0)))
					f.boule(Vector3(0.13, 0.13, 0.13), Vector3(cos(a) * r * 0.92, y, sin(a) * r * 0.84), [Color(1.0, 0.5, 0.7), BLANC, JAUNE][k % 3], 6, 3)
		"haie":
			f.boite(Vector3(3.2, 1.15, 0.8), Vector3(0, 0.6, 0), c)
			for k in 7:
				f.boule(Vector3(0.36, 0.26, 0.46), Vector3(-1.35 + 0.45 * k, 1.18 + 0.05 * (k % 2), 0), c.lightened(0.08 + 0.06 * (k % 2)), 6, 4)
		"fleurs":
			f.boule(Vector3(1.05, 0.2, 0.75), Vector3(0, 0.05, 0), Color(0.62, 0.42, 0.3), 9, 4)
			for k in 13:
				var a := k * 2.4
				var p := Vector3(cos(a) * 0.24 * sqrt(k), 0.0, sin(a) * 0.17 * sqrt(k))
				var h := 0.42 + 0.16 * fposmod(k * 0.37, 1.0)
				f.boite(Vector3(0.05, h, 0.05), p + Vector3(0, h * 0.5, 0), Color(0.3, 0.62, 0.3))
				f.boule(Vector3(0.17, 0.1, 0.17), p + Vector3(0, h, 0), [Color(0.98, 0.42, 0.55), JAUNE, Color(0.72, 0.5, 0.95), BLANC][k % 4], 6, 3)
				f.boule(Vector3(0.07, 0.07, 0.07), p + Vector3(0, h + 0.07, 0), Color(1.0, 0.62, 0.2), 5, 3)
		"rocher":
			f.boule(Vector3(0.95, 0.78, 0.8), Vector3(0, 0.42, 0), c, 6, 4).boule(Vector3(0.5, 0.42, 0.46), Vector3(0.62, 0.24, 0.4), c.darkened(0.1), 5, 3)
		"gros_rocher":
			f.boule(Vector3(1.9, 1.9, 1.6), Vector3(0, 1.0, 0), c, 7, 5).boule(Vector3(1.05, 1.0, 1.0), Vector3(1.0, 0.6, 0.85), c.darkened(0.1), 6, 4)
			f.boule(Vector3(0.95, 0.8, 0.9), Vector3(-0.5, 2.3, -0.2), c.lightened(0.14), 6, 4).boule(Vector3(0.7, 0.3, 0.6), Vector3(-0.45, 2.98, -0.15), Color(0.45, 0.74, 0.38), 6, 3)
		"souche":
			f.cylindre(0.62, 0.46, 0.75, Vector3(0, 0.37, 0), c, Vector3.ZERO, 9).cylindre(0.4, 0.4, 0.06, Vector3(0, 0.77, 0), Color(0.95, 0.8, 0.56), Vector3.ZERO, 9).cylindre(0.2, 0.2, 0.06, Vector3(0, 0.79, 0), Color(0.84, 0.64, 0.42), Vector3.ZERO, 8)
			for k in 4:
				f.boite(Vector3(0.2, 0.22, 0.6), Vector3(sin(k * 1.6) * 0.6, 0.1, cos(k * 1.6) * 0.6), c.darkened(0.08), Vector3(0.25, k * 1.6, 0))
		"tronc":
			f.cylindre(0.5, 0.42, 4.0, Vector3(0, 0.48, 0), c, COUCHE, 9)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.38, 0.38, 0.08, Vector3(2.0 * s, 0.48, 0), Color(0.95, 0.8, 0.56), COUCHE, 9)
			f.cylindre(0.14, 0.1, 0.8, Vector3(0.7, 1.0, 0.1), c.darkened(0.08), Vector3(0.2, 0, -0.5), 6).boule(Vector3(0.7, 0.14, 0.34), Vector3(-0.7, 0.92, 0), Color(0.45, 0.74, 0.38), 7, 3)
		"champignon":
			f.cylindre(0.46, 0.34, 1.6, Vector3(0, 0.8, 0), Color(0.99, 0.94, 0.82), Vector3.ZERO, 9).cylindre(1.0, 0.95, 0.12, Vector3(0, 1.55, 0), Color(0.98, 0.86, 0.72), Vector3.ZERO, 11)
			f.boule(Vector3(1.15, 0.95, 1.15), Vector3(0, 1.62, 0), c, 11, 7)
			for k in 7:
				var a := k * 2.4
				var h := 0.3 + 0.09 * k
				var r := sqrt(1.0 - h * h) * 1.12
				f.boule(Vector3(0.2, 0.17, 0.2), Vector3(cos(a) * r, 1.62 + h * 0.93, sin(a) * r), BLANC, 7, 4)
		"banc":
			for k in 3:
				f.boite(Vector3(2.2, 0.09, 0.2), Vector3(0, 0.52, -0.22 + 0.24 * k), c)
			for k in 2:
				f.boite(Vector3(2.2, 0.2, 0.08), Vector3(0, 0.78 + 0.27 * k, -0.4 - 0.05 * k), c.lightened(0.06), Vector3(-0.18, 0, 0))
			for x: float in [-0.88, 0.88]:
				f.boite(Vector3(0.12, 0.52, 0.62), Vector3(x, 0.26, 0), NOIR).boite(Vector3(0.12, 0.7, 0.1), Vector3(x, 0.82, -0.45), NOIR, Vector3(-0.18, 0, 0))
		"pique_nique":
			f.boite(Vector3(2.4, 0.12, 0.95), Vector3(0, 0.92, 0), c)
			f.boite(Vector3(1.5, 0.02, 0.97), Vector3(0, 0.995, 0), ROUGE)
			for k in 3:
				f.boite(Vector3(0.2, 0.03, 0.98), Vector3(-0.5 + 0.5 * k, 1.0, 0), BLANC)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(2.4, 0.1, 0.36), Vector3(0, 0.5, 0.88 * s), c.darkened(0.06)).boite(Vector3(0.12, 0.1, 2.0), Vector3(0.85 * s, 0.44, 0), BOIS_SOMBRE)
				for z: float in [-1.0, 1.0]:
					f.boite(Vector3(0.12, 1.05, 0.12), Vector3(0.85 * s, 0.46, 0.45 * z), BOIS_SOMBRE, Vector3(-0.5 * z, 0, 0))
			f.cylindre(0.2, 0.26, 0.14, Vector3(0.2, 1.06, 0.1), JAUNE, Vector3.ZERO, 8)
		"parasol":
			_mat(f, 2.6, BLANC, 0.07)
			for k in 8:  # Une part sur deux est blanche.
				var a := k * TAU / 8
				var b := (k + 1) * TAU / 8
				var p := Vector3(cos(a) * 1.35, 2.15, sin(a) * 1.35)
				var q := Vector3(cos(b) * 1.35, 2.15, sin(b) * 1.35)
				var coul: Color = c if k % 2 else BLANC
				f.triangle(Vector3(0, 2.8, 0), p, q, coul)
				f.triangle(Vector3(0, 2.62, 0), q, p, coul.darkened(0.15))
			f.boule(Vector3(0.12, 0.12, 0.12), Vector3(0, 2.84, 0), JAUNE, 6, 4)
		"puits":
			f.cylindre(1.0, 1.0, 0.95, Vector3(0, 0.47, 0), c, Vector3.ZERO, 10).cylindre(1.1, 1.1, 0.18, Vector3(0, 1.0, 0), c.lightened(0.15), Vector3.ZERO, 10).cylindre(0.8, 0.8, 0.04, Vector3(0, 1.08, 0), Color(0.2, 0.42, 0.68), Vector3.ZERO, 10)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.16, 1.9, 0.16), Vector3(0.95 * s, 1.75, 0), BOIS_SOMBRE).boite(Vector3(2.5, 0.12, 1.15), Vector3(0, 2.78, 0.46 * s), ROUGE, Vector3(0.62 * s, 0, 0))
			f.cylindre(0.12, 0.12, 1.9, Vector3(0, 1.95, 0), BOIS, COUCHE, 7).boite(Vector3(0.04, 0.6, 0.04), Vector3(0, 1.65, 0), BLANC).cylindre(0.17, 0.22, 0.34, Vector3(0, 1.3, 0), GRIS, Vector3.ZERO, 8)
		"fontaine":
			f.lisse()
			f.cylindre(2.0, 1.95, 0.7, Vector3(0, 0.35, 0), c, Vector3.ZERO, 14).cylindre(1.75, 1.75, 0.05, Vector3(0, 0.71, 0), Color(0.4, 0.8, 1.0), Vector3.ZERO, 14)
			f.cylindre(0.34, 0.24, 1.5, Vector3(0, 1.2, 0), c.lightened(0.1), Vector3.ZERO, 9).cylindre(0.5, 1.0, 0.34, Vector3(0, 1.9, 0), c, Vector3.ZERO, 12).cylindre(0.85, 0.85, 0.05, Vector3(0, 2.08, 0), Color(0.4, 0.8, 1.0), Vector3.ZERO, 12)
			f.boule(Vector3(0.2, 0.5, 0.2), Vector3(0, 2.4, 0), Color(0.75, 0.93, 1.0), 8, 5)
			for k in 6:  # Les jets.
				var a := k * TAU / 6
				for j in 4:
					var u := (j + 0.5) / 4.0
					f.boule(Vector3(0.1, 0.16, 0.1), Vector3(cos(a) * lerpf(0.9, 1.45, u), 2.0 + 0.4 * u - 1.7 * u * u, sin(a) * lerpf(0.9, 1.45, u)), Color(0.75, 0.93, 1.0), 6, 4)
			f.lisse(false)
		"statue":  # Quelqu'un de sûrement très important.
			f.boite(Vector3(1.6, 0.35, 1.6), Vector3(0, 0.17, 0), c.darkened(0.12)).boite(Vector3(1.2, 1.2, 1.2), Vector3(0, 0.95, 0), c).boite(Vector3(0.8, 0.36, 0.05), Vector3(0, 1.0, 0.62), JAUNE)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.26, 0.8, 0.3), Vector3(0.18 * s, 1.95, 0), c)
			f.boite(Vector3(0.8, 0.9, 0.46), Vector3(0, 2.75, 0), c.lightened(0.06)).boule(Vector3(0.32, 0.36, 0.32), Vector3(0, 3.5, 0), c.lightened(0.1), 8, 6).boite(Vector3(0.18, 0.12, 0.2), Vector3(0, 3.46, 0.32), c)
			f.boite(Vector3(0.2, 0.95, 0.22), Vector3(-0.62, 3.35, 0), c, Vector3(0, 0, 0.5)).boite(Vector3(0.2, 0.8, 0.22), Vector3(0.52, 2.7, 0.05), c, Vector3(0, 0, 0.25)).boite(Vector3(0.66, 0.1, 0.66), Vector3(0, 3.82, 0), c.darkened(0.1))
		"linge":
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.12, 2.2, 0.12), Vector3(1.9 * s, 1.1, 0), BOIS_SOMBRE).boite(Vector3(0.1, 0.1, 0.5), Vector3(1.9 * s, 2.12, 0), BOIS_SOMBRE)
			f.boite(Vector3(3.8, 0.04, 0.04), Vector3(0, 2.05, 0), BLANC)
			f.boite(Vector3(1.0, 1.15, 0.05), Vector3(-1.1, 1.48, 0), Color(0.55, 0.8, 1.0), Vector3(0.08, 0, 0)).boite(Vector3(0.75, 0.35, 0.07), Vector3(0.05, 1.86, 0), BLANC)
			for s: float in [-1.0, 1.0]:  # Le slip, évidemment.
				f.boite(Vector3(0.34, 0.28, 0.06), Vector3(0.05 + 0.12 * s, 1.62, 0), BLANC, Vector3(0, 0, 0.45 * s)).boite(Vector3(0.2, 0.62, 0.06), Vector3(1.15 + 0.2 * s, 1.72, 0), Color(1.0, 0.45, 0.4))
		"nain":
			f.boule(Vector3(0.32, 0.36, 0.3), Vector3(0, 0.42, 0), Color(0.3, 0.5, 0.9), 8, 5).boite(Vector3(0.6, 0.09, 0.56), Vector3(0, 0.38, 0), NOIR).boite(Vector3(0.14, 0.13, 0.08), Vector3(0, 0.38, 0.29), JAUNE)
			f.boule(Vector3(0.24, 0.22, 0.22), Vector3(0, 0.82, 0), Color(1.0, 0.8, 0.65), 8, 5).cylindre(0.0, 0.24, 0.42, Vector3(0, 0.66, 0.13), BLANC, Vector3(0.12, 0, 0), 7).boule(Vector3(0.07, 0.07, 0.07), Vector3(0, 0.84, 0.24), Color(1.0, 0.6, 0.5), 6, 4)
			f.cylindre(0.28, 0.02, 0.62, Vector3(0, 1.18, -0.02), c, Vector3(-0.12, 0, 0), 8)
			for s: float in [-1.0, 1.0]:
				f.boule(Vector3(0.15, 0.1, 0.22), Vector3(0.15 * s, 0.08, 0.1), NOIR, 6, 4).boule(Vector3(0.035, 0.05, 0.03), Vector3(0.09 * s, 0.9, 0.2), NOIR, 5, 3)
		"niche":
			f.boite(Vector3(1.3, 0.95, 1.5), Vector3(0, 0.47, 0), BOIS).cylindre(0.34, 0.34, 0.06, Vector3(0, 0.52, 0.75), NOIR, AVANT, 10).boite(Vector3(0.68, 0.5, 0.06), Vector3(0, 0.25, 0.75), NOIR)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(1.02, 0.1, 1.75), Vector3(0.42 * s, 1.16, 0), c, Vector3(0, 0, -0.62 * s))
			f.boite(Vector3(0.6, 0.2, 0.06), Vector3(0, 1.02, 0.77), BLANC).cylindre(0.2, 0.26, 0.13, Vector3(0.8, 0.07, 1.0), Color(0.3, 0.6, 0.95), Vector3.ZERO, 8)
		"boite_lettres":
			f.boite(Vector3(0.14, 1.0, 0.14), Vector3(0, 0.5, 0), BOIS_SOMBRE).boite(Vector3(0.5, 0.34, 0.75), Vector3(0, 1.14, 0), c).cylindre(0.25, 0.25, 0.75, Vector3(0, 1.31, 0), c, AVANT, 9)
			f.boite(Vector3(0.36, 0.06, 0.04), Vector3(0, 1.26, 0.38), NOIR).boite(Vector3(0.05, 0.34, 0.05), Vector3(0.29, 1.4, -0.1), ROUGE).boite(Vector3(0.05, 0.14, 0.22), Vector3(0.29, 1.52, -0.02), ROUGE)
		"barbecue":
			for k in 3:
				f.boite(Vector3(0.07, 0.8, 0.07), Vector3(cos(k * 2.1) * 0.3, 0.38, sin(k * 2.1) * 0.3), GRIS, Vector3(-sin(k * 2.1) * 0.25, 0, cos(k * 2.1) * 0.25))
			f.boule(Vector3(0.5, 0.34, 0.5), Vector3(0, 0.86, 0), c, 10, 6).cylindre(0.5, 0.5, 0.06, Vector3(0, 0.95, 0), Color(1.0, 0.5, 0.15), Vector3.ZERO, 10)
			for k in 4:
				f.boite(Vector3(0.94, 0.03, 0.04), Vector3(0, 1.02, -0.3 + 0.2 * k), GRIS)
			for k in 3:
				f.cylindre(0.06, 0.06, 0.42, Vector3(-0.2 + 0.2 * k, 1.09, 0.02), Color(0.75, 0.32, 0.2), Vector3(PI / 2, 0.2, 0), 6)
		"balancoire":
			for s: float in [-1.0, 1.0]:
				for z: float in [-1.0, 1.0]:
					f.cylindre(0.08, 0.08, 2.75, Vector3(1.6 * s, 1.3, 0.42 * z), c, Vector3(-0.32 * z, 0, 0), 6)
				f.boite(Vector3(0.62, 0.08, 0.3), Vector3(0.7 * s, 0.6, 0.15 * s), JAUNE, Vector3(-0.1 * s, 0, 0))
				for x: float in [-0.27, 0.27]:
					f.boite(Vector3(0.035, 1.95, 0.035), Vector3(0.7 * s + x, 1.58, 0.07 * s), GRIS, Vector3(-0.08 * s, 0, 0))
			f.cylindre(0.09, 0.09, 3.4, Vector3(0, 2.58, 0), Color(0.3, 0.55, 0.95), COUCHE, 7)
		"toboggan":
			f.boite(Vector3(0.9, 0.1, 3.4), Vector3(0, 1.15, 0.55), c, Vector3(0.62, 0, 0)).boite(Vector3(0.9, 0.1, 0.6), Vector3(0, 0.16, 2.05), c).boite(Vector3(1.0, 0.1, 0.8), Vector3(0, 2.12, -1.15), JAUNE)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.08, 0.26, 3.4), Vector3(0.47 * s, 1.27, 0.55), c.lightened(0.2), Vector3(0.62, 0, 0)).boite(Vector3(0.1, 2.9, 0.1), Vector3(0.45 * s, 1.42, -1.5), ROUGE).boite(Vector3(0.1, 2.1, 0.1), Vector3(0.45 * s, 1.05, -0.8), ROUGE)
			for k in 5:
				f.boite(Vector3(0.85, 0.07, 0.1), Vector3(0, 0.35 + 0.4 * k, -1.52), BLANC)
		"epouvantail":
			f.boite(Vector3(0.12, 2.2, 0.12), Vector3(0, 1.1, 0), BOIS_SOMBRE).boite(Vector3(2.0, 0.1, 0.1), Vector3(0, 1.55, 0), BOIS_SOMBRE)
			f.boite(Vector3(0.72, 0.85, 0.36), Vector3(0, 1.3, 0), Color(0.3, 0.5, 0.85)).boite(Vector3(1.6, 0.26, 0.28), Vector3(0, 1.58, 0), Color(0.3, 0.5, 0.85)).boite(Vector3(0.2, 0.22, 0.05), Vector3(-0.18, 1.2, 0.19), ROUGE)
			f.boule(Vector3(0.28, 0.3, 0.26), Vector3(0, 2.02, 0), Color(0.98, 0.86, 0.56), 8, 5).cylindre(0.5, 0.5, 0.06, Vector3(0, 2.22, 0), c, Vector3.ZERO, 10).cylindre(0.27, 0.18, 0.3, Vector3(0, 2.38, 0), c, Vector3.ZERO, 8)
			for s: float in [-1.0, 1.0]:
				f.boule(Vector3(0.05, 0.07, 0.04), Vector3(0.1 * s, 2.06, 0.23), NOIR, 5, 3)
				for k in 3:
					f.boite(Vector3(0.28, 0.05, 0.05), Vector3(0.95 * s, 1.5 + 0.05 * k, 0), c, Vector3(0, 0, 0.3 * (k - 1)))
			f.boite(Vector3(0.2, 0.03, 0.03), Vector3(0, 1.92, 0.25), NOIR)
		"ruche":
			f.boite(Vector3(1.0, 0.1, 1.0), Vector3(0, 0.3, 0), BOIS_SOMBRE)
			for s in 4:
				f.boite(Vector3(0.1, 0.3, 0.1), Vector3(0.38 if s % 2 else -0.38, 0.15, 0.38 if s < 2 else -0.38), BOIS_SOMBRE)
			for k in 4:
				f.cylindre(0.46 - 0.09 * k, 0.4 - 0.1 * k, 0.27, Vector3(0, 0.48 + 0.26 * k, 0), c.darkened(0.06 * (k % 2)), Vector3.ZERO, 10)
			f.cylindre(0.13, 0.13, 0.08, Vector3(0, 0.5, 0.43), NOIR, AVANT, 8)
			for k in 3:
				f.boule(Vector3(0.06, 0.05, 0.08), Vector3(0.6 * cos(k * 2.3), 0.9 + 0.25 * k, 0.6 * sin(k * 2.3)), JAUNE, 5, 3)
		"brouette":
			f.boite(Vector3(0.8, 0.1, 1.0), Vector3(0, 0.48, 0.05), c).boite(Vector3(0.8, 0.34, 0.08), Vector3(0, 0.68, 0.6), c, Vector3(0.4, 0, 0)).boite(Vector3(0.8, 0.34, 0.08), Vector3(0, 0.66, -0.45), c)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.08, 0.36, 1.1), Vector3(0.4 * s, 0.66, 0.06), c, Vector3(0, 0, -0.15 * s)).boite(Vector3(0.08, 0.08, 1.9), Vector3(0.3 * s, 0.42, -0.2), BOIS, Vector3(0.08, 0, 0)).boite(Vector3(0.07, 0.42, 0.07), Vector3(0.3 * s, 0.2, -0.4), NOIR)
			f.cylindre(0.26, 0.26, 0.14, Vector3(0, 0.26, 0.8), NOIR, COUCHE, 9).boule(Vector3(0.36, 0.24, 0.46), Vector3(0, 0.74, 0.06), Color(0.6, 0.4, 0.28), 7, 4)
		"bois":
			for y in 3:
				for x in 5 - y:
					var p := Vector3(-1.0 + x * 0.5 + y * 0.25, 0.27 + y * 0.42, 0)
					f.cylindre(0.25, 0.25, 1.15, p, BOIS_SOMBRE.lightened(0.06 * ((x + y) % 3)), AVANT, 8).cylindre(0.19, 0.19, 1.2, p, Color(0.95, 0.8, 0.56), AVANT, 8)
		"charrette":
			f.boite(Vector3(1.4, 0.12, 2.2), Vector3(0, 0.82, -0.35), c)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.08, 0.5, 2.2), Vector3(0.7 * s, 1.1, -0.35), c.lightened(0.08), Vector3(0, 0, -0.18 * s)).boite(Vector3(0.09, 0.09, 1.7), Vector3(0.5 * s, 0.66, 1.35), BOIS_SOMBRE, Vector3(0.22, 0, 0))
				f.cylindre(0.66, 0.66, 0.12, Vector3(0.9 * s, 0.66, -0.35), BOIS_SOMBRE, COUCHE, 12).cylindre(0.5, 0.5, 0.14, Vector3(0.9 * s, 0.66, -0.35), Color(0.93, 0.78, 0.5), COUCHE, 12).cylindre(0.14, 0.14, 0.22, Vector3(0.9 * s, 0.66, -0.35), NOIR, COUCHE, 7)
				f.boite(Vector3(0.15, 1.1, 0.1), Vector3(0.9 * s, 0.66, -0.35), BOIS_SOMBRE).boite(Vector3(0.15, 0.1, 1.1), Vector3(0.9 * s, 0.66, -0.35), BOIS_SOMBRE)
			f.boule(Vector3(0.75, 0.55, 1.05), Vector3(0, 1.22, -0.35), Color(0.95, 0.8, 0.4), 8, 5)
		"abreuvoir":
			f.boite(Vector3(2.6, 0.62, 1.0), Vector3(0, 0.46, 0), c).boite(Vector3(2.3, 0.05, 0.74), Vector3(0, 0.77, 0), Color(0.4, 0.78, 1.0))
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.24, 0.3, 1.1), Vector3(0.95 * s, 0.12, 0), c.darkened(0.2)).boite(Vector3(2.7, 0.1, 0.13), Vector3(0, 0.8, 0.46 * s), c.lightened(0.15)).boite(Vector3(0.13, 0.1, 1.05), Vector3(1.28 * s, 0.8, 0), c.lightened(0.15))
		"silo":
			f.lisse()
			f.cylindre(1.4, 1.4, 6.0, Vector3(0, 3.0, 0), c, Vector3.ZERO, 14).boule(Vector3(1.42, 1.3, 1.42), Vector3(0, 6.0, 0), ROUGE, 14, 7)
			f.lisse(false)
			for k in 5:
				f.cylindre(1.46, 1.46, 0.12, Vector3(0, 0.6 + 1.2 * k, 0), c.darkened(0.2), Vector3.ZERO, 14)
			for x: float in [-0.26, 0.26]:
				f.boite(Vector3(0.07, 6.0, 0.07), Vector3(x, 3.0, 1.52), GRIS)
			for k in 11:
				f.boite(Vector3(0.5, 0.06, 0.06), Vector3(0, 0.4 + 0.52 * k, 1.52), GRIS)
		"tracteur":
			f.boite(Vector3(0.95, 0.8, 1.7), Vector3(0, 1.2, 0.85), c).boite(Vector3(1.3, 0.5, 1.4), Vector3(0, 0.95, -0.7), c.darkened(0.1)).boite(Vector3(0.8, 0.6, 0.08), Vector3(0, 1.2, 1.72), NOIR)
			f.boite(Vector3(1.5, 0.12, 1.5), Vector3(0, 2.55, -0.65), c).boite(Vector3(1.2, 0.85, 1.2), Vector3(0, 2.05, -0.65), VERRE)
			for s: float in [-1.0, 1.0]:
				for z: float in [-1.28, -0.02]:
					f.boite(Vector3(0.09, 1.0, 0.09), Vector3(0.62 * s, 2.0, z), NOIR)
				f.boite(Vector3(0.5, 0.12, 1.5), Vector3(0.88 * s, 1.72, -0.7), c).boule(Vector3(0.13, 0.13, 0.08), Vector3(0.3 * s, 1.48, 1.72), Color(1.0, 0.95, 0.6), 7, 4)
				f.lisse()
				f.cylindre(0.82, 0.82, 0.46, Vector3(0.9 * s, 0.82, -0.7), NOIR, COUCHE, 13).cylindre(0.44, 0.44, 0.5, Vector3(0.9 * s, 0.82, -0.7), JAUNE, COUCHE, 10)
				f.cylindre(0.44, 0.44, 0.32, Vector3(0.74 * s, 0.44, 1.15), NOIR, COUCHE, 11).cylindre(0.23, 0.23, 0.36, Vector3(0.74 * s, 0.44, 1.15), JAUNE, COUCHE, 9)
				f.lisse(false)
			f.cylindre(0.07, 0.09, 0.9, Vector3(0.25, 2.0, 0.8), NOIR, Vector3.ZERO, 7)
		"feu":
			_mat(f, 3.0, NOIR)
			f.boite(Vector3(0.5, 1.4, 0.36), Vector3(0, 3.1, 0.05), Color(0.24, 0.22, 0.33))
			for k in 3:
				f.cylindre(0.15, 0.15, 0.08, Vector3(0, 3.5 - 0.42 * k, 0.24), [Color(1.0, 0.25, 0.2), Color(1.0, 0.72, 0.2), Color(0.35, 0.95, 0.45)][k], AVANT, 9).boite(Vector3(0.36, 0.05, 0.2), Vector3(0, 3.68 - 0.42 * k, 0.3), NOIR)
		"arret_bus":
			f.boite(Vector3(3.8, 0.12, 1.5), Vector3(0, 0.06, 0), GRIS).boite(Vector3(3.8, 0.16, 1.6), Vector3(0, 2.6, 0.02), Color(0.25, 0.5, 0.85)).boite(Vector3(3.5, 1.9, 0.06), Vector3(0, 1.45, -0.62), c)
			for x: float in [-1.8, 1.8]:
				f.boite(Vector3(0.1, 2.5, 0.1), Vector3(x, 1.3, -0.62), NOIR).boite(Vector3(0.1, 2.5, 0.1), Vector3(x, 1.3, 0.62), NOIR)
			f.boite(Vector3(0.08, 1.7, 1.1), Vector3(1.8, 1.4, 0), JAUNE).boite(Vector3(0.1, 0.9, 0.8), Vector3(1.8, 1.55, 0), ROUGE).boite(Vector3(2.4, 0.1, 0.45), Vector3(-0.4, 0.62, -0.32), BOIS)
			for x: float in [-1.3, 0.5]:
				f.boite(Vector3(0.1, 0.55, 0.35), Vector3(x, 0.35, -0.32), NOIR)
		"cabine":
			f.boite(Vector3(1.3, 0.2, 1.3), Vector3(0, 0.1, 0), c.darkened(0.2)).boite(Vector3(1.05, 2.1, 1.05), Vector3(0, 1.3, 0), VERRE).boite(Vector3(1.3, 0.34, 1.3), Vector3(0, 2.45, 0), c).boule(Vector3(0.6, 0.24, 0.6), Vector3(0, 2.6, 0), c, 8, 4)
			for k in 4:
				var b := Basis(Vector3.UP, k * PI / 2)
				f.boite(Vector3(0.14, 2.2, 0.14), b * Vector3(0.56, 1.3, 0.56), c).boite(Vector3(0.95, 0.2, 0.05), b * Vector3(0, 2.45, 0.66), BLANC, Vector3(0, k * PI / 2, 0))
				for j in 3:
					f.boite(Vector3(1.0, 0.06, 0.06), b * Vector3(0, 0.75 + 0.5 * j, 0.55), c, Vector3(0, k * PI / 2, 0))
		"poubelle":
			f.cylindre(0.36, 0.44, 1.05, Vector3(0, 0.53, 0), c, Vector3.ZERO, 10).cylindre(0.48, 0.48, 0.12, Vector3(0, 1.08, 0), c.darkened(0.2), Vector3.ZERO, 10).boule(Vector3(0.42, 0.2, 0.42), Vector3(0, 1.13, 0), c.darkened(0.1), 10, 4).boite(Vector3(0.3, 0.08, 0.08), Vector3(0, 1.34, 0), NOIR)
			for k in 8:
				f.boite(Vector3(0.06, 0.85, 0.05), Vector3(sin(k * TAU / 8) * 0.42, 0.55, cos(k * TAU / 8) * 0.42), c.darkened(0.15), Vector3(0, k * TAU / 8, 0))
		"bouche":
			f.cylindre(0.3, 0.3, 0.14, Vector3(0, 0.07, 0), c.darkened(0.15), Vector3.ZERO, 9).cylindre(0.21, 0.19, 0.75, Vector3(0, 0.45, 0), c, Vector3.ZERO, 9).cylindre(0.27, 0.27, 0.09, Vector3(0, 0.8, 0), JAUNE, Vector3.ZERO, 9).boule(Vector3(0.21, 0.2, 0.21), Vector3(0, 0.86, 0), c, 9, 5).boite(Vector3(0.12, 0.13, 0.12), Vector3(0, 1.08, 0), JAUNE)
			f.cylindre(0.11, 0.11, 0.66, Vector3(0, 0.55, 0), JAUNE, COUCHE, 8).cylindre(0.14, 0.14, 0.16, Vector3(0, 0.55, 0.22), JAUNE, AVANT, 8)
		"cone":
			f.boite(Vector3(0.7, 0.09, 0.7), Vector3(0, 0.05, 0), NOIR).cylindre(0.28, 0.06, 0.92, Vector3(0, 0.54, 0), c, Vector3.ZERO, 9).cylindre(0.225, 0.165, 0.2, Vector3(0, 0.5, 0), BLANC, Vector3.ZERO, 9)
		"horloge":
			_mat(f, 3.3, c, 0.11)
			f.cylindre(0.6, 0.6, 0.34, Vector3(0, 3.6, 0), c, AVANT, 14).boule(Vector3(0.12, 0.18, 0.12), Vector3(0, 4.28, 0), JAUNE, 6, 4)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.5, 0.5, 0.04, Vector3(0, 3.6, 0.17 * s), BLANC, AVANT, 14).boite(Vector3(0.06, 0.36, 0.03), Vector3(0, 3.74, 0.2 * s), NOIR).boite(Vector3(0.26, 0.06, 0.03), Vector3(0.1, 3.6, 0.2 * s), NOIR)
		"kiosque":
			f.cylindre(1.25, 1.25, 2.4, Vector3(0, 1.2, 0), c, Vector3.ZERO, 8).cylindre(1.6, 1.45, 0.3, Vector3(0, 2.5, 0), c.darkened(0.2), Vector3.ZERO, 8).cylindre(1.4, 0.15, 0.8, Vector3(0, 3.0, 0), c.lightened(0.1), Vector3.ZERO, 8).boule(Vector3(0.16, 0.22, 0.16), Vector3(0, 3.5, 0), JAUNE, 7, 4)
			f.boite(Vector3(1.5, 0.95, 0.3), Vector3(0, 1.55, 1.08), NOIR).boite(Vector3(1.8, 0.12, 0.6), Vector3(0, 1.0, 1.3), BOIS)
			for k in 4:
				f.boite(Vector3(0.32, 0.42, 0.05), Vector3(-0.6 + 0.4 * k, 1.28, 1.36), [ROUGE, JAUNE, Color(0.4, 0.75, 1.0), BLANC][k], Vector3(-0.3, 0, 0))
		"bus":
			f.boite(Vector3(2.5, 2.3, 8.2), Vector3(0, 1.75, 0), c).boite(Vector3(2.3, 0.2, 7.8), Vector3(0, 2.98, 0), BLANC).boite(Vector3(2.56, 0.26, 8.26), Vector3(0, 1.25, 0), ROUGE).boite(Vector3(2.56, 0.3, 8.3), Vector3(0, 0.66, 0), NOIR)
			f.boite(Vector3(2.2, 1.0, 0.08), Vector3(0, 2.15, 4.1), VERRE).boite(Vector3(1.7, 0.3, 0.08), Vector3(0, 2.83, 4.12), NOIR).boite(Vector3(2.0, 0.8, 0.08), Vector3(0, 2.2, -4.1), VERRE)
			for s: float in [-1.0, 1.0]:
				for k in 5:
					f.boite(Vector3(0.06, 0.9, 1.2), Vector3(1.25 * s, 2.15, -3.0 + 1.45 * k), VERRE)
				f.boule(Vector3(0.18, 0.18, 0.1), Vector3(0.9 * s, 0.98, 4.12), Color(1.0, 0.95, 0.6), 8, 4).boite(Vector3(0.12, 0.4, 0.2), Vector3(1.42 * s, 2.2, 4.0), NOIR)
			_roues(f, 1.08, 0.52, [-2.5, 2.6])
		"pneus":
			f.lisse()
			for k in 5:
				var p := Vector3(0.06 * sin(k * 2.0), 0.24 + 0.46 * k, 0.06 * cos(k * 3.0))
				f.cylindre(0.62, 0.62, 0.36, p, c, Vector3.ZERO, 12).cylindre(0.54, 0.54, 0.44, p, c.lightened(0.12), Vector3.ZERO, 12)
			f.cylindre(0.3, 0.3, 0.03, Vector3(0.06 * sin(8.0), 2.31, 0.06 * cos(12.0)), Color(0.08, 0.07, 0.12), Vector3.ZERO, 10)
			f.lisse(false)
		"palettes":
			for k in 5:
				var y := 0.08 + 0.31 * k
				var b := Basis(Vector3.UP, 0.12 * sin(k * 2.3))
				for x in 3:
					f.boite(Vector3(0.16, 0.16, 1.6), b * Vector3(-0.7 + 0.7 * x, y, 0), c.darkened(0.2), b.get_euler())
				for z in 4:
					f.boite(Vector3(1.6, 0.08, 0.28), b * Vector3(0, y + 0.12, -0.63 + 0.42 * z), c.lightened(0.05 * (z % 2)), b.get_euler())
		"tuyaux":
			f.lisse()
			for p: Vector3 in [Vector3(-0.8, 0.75, 0), Vector3(0.8, 0.75, 0), Vector3(0, 2.1, 0)]:
				p.y *= 0.72
				f.cylindre(0.78, 0.78, 2.9, p, c, AVANT, 13).cylindre(0.58, 0.58, 2.94, p, NOIR, AVANT, 12)
			f.lisse(false)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.24, 0.3, 2.4), Vector3(1.62 * s, 0.15, 0), BOIS)
		"betonniere":
			f.cylindre(0.45, 0.72, 0.75, Vector3(0, 1.2, -0.1), c, Vector3(0.6, 0, 0), 10).cylindre(0.72, 0.36, 0.62, Vector3(0, 1.75, 0.3), c.lightened(0.12), Vector3(0.6, 0, 0), 10).cylindre(0.3, 0.3, 0.05, Vector3(0, 2.0, 0.49), NOIR, Vector3(0.6, 0, 0), 9)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.1, 1.3, 0.1), Vector3(0.76 * s, 0.7, 0.2), GRIS, Vector3(-0.25, 0, 0)).boite(Vector3(0.1, 1.3, 0.1), Vector3(0.76 * s, 0.7, -0.2), GRIS, Vector3(0.25, 0, 0))
			f.boite(Vector3(0.5, 0.5, 0.5), Vector3(0, 0.6, -0.75), Color(0.3, 0.55, 0.9))
			_roues(f, 0.72, 0.28, [-0.5], 0.16)
		"toilettes":
			f.boite(Vector3(1.5, 2.4, 1.5), Vector3(0, 1.25, 0), c).boite(Vector3(1.64, 0.2, 1.64), Vector3(0, 2.52, 0), BLANC).boite(Vector3(1.64, 0.14, 1.64), Vector3(0, 0.07, 0), NOIR).boite(Vector3(1.1, 2.0, 0.08), Vector3(0, 1.2, 0.76), c.lightened(0.2)).cylindre(0.08, 0.08, 0.6, Vector3(0.5, 2.8, -0.5), BLANC, Vector3.ZERO, 7)
			f.boite(Vector3(0.14, 0.14, 0.08), Vector3(0.4, 1.15, 0.82), ROUGE)
			for k in 3:
				f.boite(Vector3(0.6, 0.06, 0.05), Vector3(0, 1.95 - 0.13 * k, 0.81), NOIR)
		"echafaudage":
			for x: float in [-1.95, 0.0, 1.95]:
				for z: float in [-0.65, 0.65]:
					f.boite(Vector3(0.1, 5.4, 0.1), Vector3(x, 2.7, z), GRIS)
			for y: float in [1.7, 3.4, 5.0]:
				f.boite(Vector3(4.1, 0.12, 1.4), Vector3(0, y, 0), BOIS)
				if y < 5.0:
					for s: float in [-1.0, 1.0]:
						f.boite(Vector3(2.5, 0.07, 0.07), Vector3(0.98 * s, y - 0.8, 0.68), c, Vector3(0, 0, 0.72 * s))
			f.boite(Vector3(4.0, 0.1, 0.08), Vector3(0, 5.36, 0.66), c)
		"baril":
			f.lisse()
			f.cylindre(0.48, 0.48, 1.35, Vector3(0, 0.68, 0), c, Vector3.ZERO, 12)
			for y: float in [0.06, 0.48, 0.9, 1.32]:
				f.cylindre(0.53, 0.53, 0.09, Vector3(0, y, 0), JAUNE if y in [0.48, 0.9] else c.darkened(0.25), Vector3.ZERO, 12)
			f.lisse(false)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.5, 0.34, 0.06), Vector3(0, 0.69, 0.47 * s), Color(1.0, 0.97, 0.9)).boule(Vector3(0.12, 0.12, 0.05), Vector3(-0.02, 0.67, 0.5 * s), NOIR, 7, 4).boite(Vector3(0.05, 0.12, 0.04), Vector3(0.07, 0.79, 0.5 * s), NOIR, Vector3(0, 0, -0.5))
		"mirador":
			for x: float in [-1.0, 1.0]:
				for z: float in [-1.0, 1.0]:
					f.boite(Vector3(0.2, 4.6, 0.2), Vector3(1.12 * x, 2.3, 1.12 * z), c, Vector3(-0.05 * z, 0, 0.05 * x))
				for k in 2:
					f.boite(Vector3(2.7, 0.1, 0.1), Vector3(0, 1.4 + 1.8 * k, 1.16 * x), c.darkened(0.15), Vector3(0, 0, 0.6 * x)).boite(Vector3(0.1, 0.1, 2.7), Vector3(1.16 * x, 1.4 + 1.8 * k, 0), c.darkened(0.15), Vector3(0.6 * x, 0, 0))
			f.boite(Vector3(2.8, 0.2, 2.8), Vector3(0, 4.7, 0), NOIR)
			for k in 4:
				var b := Basis(Vector3.UP, k * PI / 2)
				f.boite(Vector3(2.7, 0.85, 0.1), b * Vector3(0, 5.2, 1.32), Color(0.88, 0.89, 0.95) if k % 2 else ROUGE, Vector3(0, k * PI / 2, 0)).boite(Vector3(0.12, 2.0, 0.12), b * Vector3(1.27, 5.8, 1.27), c)
			f.cylindre(2.1, 0.1, 0.8, Vector3(0, 7.1, 0), ROUGE, Vector3(0, PI / 4, 0), 4)
		"projecteur":
			_mat(f, 3.7, NOIR, 0.1)
			f.boite(Vector3(1.4, 0.12, 0.12), Vector3(0, 3.7, 0), NOIR)
			for s: float in [-1.0, 1.0]:
				f.cylindre(0.38, 0.24, 0.5, Vector3(0.42 * s, 4.0, 0.1), GRIS, Vector3(PI / 2 + 0.35, 0, 0) + Vector3(PI, 0, 0), 10).cylindre(0.34, 0.34, 0.06, Vector3(0.42 * s, 3.9, 0.35), c, Vector3(PI / 2 + 0.35, 0, 0), 10)
		"haut_parleur":
			_mat(f, 4.0, NOIR, 0.1)
			for k in 3:
				var a := k * TAU / 3
				var b := Basis(Vector3.UP, a) * Basis(Vector3.RIGHT, PI / 2)
				f.cylindre(0.12, 0.42, 0.7, Vector3(sin(a) * 0.42, 3.9, cos(a) * 0.42), c, b.get_euler(), 9).cylindre(0.34, 0.34, 0.05, Vector3(sin(a) * 0.77, 3.9, cos(a) * 0.77), ROUGE, b.get_euler(), 9)
		"drapeau":
			_mat(f, 6.0, BLANC, 0.08)
			f.boule(Vector3(0.14, 0.14, 0.14), Vector3(0, 6.05, 0), JAUNE, 7, 4)
			for k in 5:  # Il flotte, figé comme dans une case.
				f.boite(Vector3(0.5, 1.4, 0.05), Vector3(0.28 + 0.47 * k, 5.1 - 0.04 * k, 0.12 * sin(k * 1.4)), c.darkened(0.08 * (k % 2)), Vector3(0, -0.25 * cos(k * 1.4), 0))
			f.boite(Vector3(0.5, 0.7, 0.32), Vector3(1.22, 5.05, 0.05), BLANC)
		"tente":
			var pts := [Vector3(-1.7, 0, 0), Vector3(0, 2.3, 0), Vector3(1.7, 0, 0)]
			var z := Vector3(0, 0, 1.9)
			for s in 2:  # Les deux pans, dehors puis dedans.
				var p: Vector3 = pts[s]
				var q: Vector3 = pts[s + 1]
				f.triangle(p - z, q + z, p + z, c)
				f.triangle(p - z, q - z, q + z, c)
			f.triangle(pts[0] + z, pts[1] + z, pts[2] + z, c.darkened(0.14))
			f.triangle(pts[0] - z, pts[2] - z, pts[1] - z, c.darkened(0.14))
			var e := Vector3(0, 0, 1.92)
			f.triangle(Vector3(-0.7, 0, 0) + e, Vector3(0, 1.75, 0) + e, Vector3(0.7, 0, 0) + e, NOIR)
			f.cylindre(0.07, 0.07, 4.1, Vector3(0, 2.3, 0), BLANC, AVANT, 6)
			for s: float in [-1.0, 1.0]:
				for k: float in [-1.0, 1.0]:
					f.boite(Vector3(0.12, 0.3, 0.12), Vector3(1.9 * s, 0.12, 1.5 * k), BOIS_SOMBRE, Vector3(0, 0, 0.4 * s))
		"conteneur":
			f.boite(Vector3(2.4, 2.6, 6.0), Vector3(0, 1.4, 0), c)
			for s: float in [-1.0, 1.0]:
				for k in 9:
					f.boite(Vector3(0.09, 2.2, 0.34), Vector3(1.22 * s, 1.4, -2.6 + 0.65 * k), c.darkened(0.12))
				for y: float in [0.12, 2.68]:
					f.boite(Vector3(0.18, 0.2, 6.2), Vector3(1.22 * s, y, 0), c.darkened(0.3)).boite(Vector3(2.5, 0.2, 0.18), Vector3(0, y, 3.02 * s), c.darkened(0.3))
				f.boite(Vector3(1.08, 2.2, 0.08), Vector3(0.57 * s, 1.4, 3.0), c.lightened(0.1)).boite(Vector3(0.08, 2.3, 0.1), Vector3(0.2 * s, 1.4, 3.07), GRIS)
				for z: float in [-3.0, 3.0]:
					f.boite(Vector3(0.2, 2.6, 0.2), Vector3(1.2 * s, 1.4, z), c.darkened(0.3))
		"herisson":
			for r: Vector3 in [Vector3(0.75, 0.4, 0), Vector3(-0.75, 0.4, 0.3), Vector3(0, 0.6, 0.95)]:
				f.boite(Vector3(0.24, 2.3, 0.24), Vector3(0, 0.82, 0), c, r)
			f.boite(Vector3(0.46, 0.46, 0.46), Vector3(0, 0.82, 0), ROUGE, Vector3(0.4, 0.4, 0))
		"pile_caisses":
			for y in 3:
				for x in 3 - y:
					var p := Vector3((x - (2 - y) * 0.5) * 1.18, 0.55 + 1.12 * y, 0)
					f.boite(Vector3(1.0, 1.0, 1.0), p, c.lightened(0.07 * ((x + y) % 2)))
					for s: float in [-1.0, 1.0]:
						f.boite(Vector3(1.1, 0.14, 1.1), p + Vector3(0, 0.48 * s, 0), c.darkened(0.22)).boite(Vector3(0.14, 0.9, 1.08), p + Vector3(0.48 * s, 0, 0), c.darkened(0.22))
		"quille":
			f.lisse()
			f.cylindre(0.36, 0.56, 0.9, Vector3(0, 0.45, 0), c, Vector3.ZERO, 12).cylindre(0.56, 0.24, 1.15, Vector3(0, 1.47, 0), c, Vector3.ZERO, 12).cylindre(0.27, 0.27, 0.13, Vector3(0, 2.0, 0), ROUGE, Vector3.ZERO, 12).cylindre(0.25, 0.25, 0.13, Vector3(0, 2.24, 0), ROUGE, Vector3.ZERO, 12)
			f.cylindre(0.23, 0.26, 0.5, Vector3(0, 2.25, 0), c, Vector3.ZERO, 12).boule(Vector3(0.36, 0.45, 0.36), Vector3(0, 2.76, 0), c, 12, 7)
			f.lisse(false)
		"domino":
			f.boite(Vector3(1.8, 3.6, 0.5), Vector3(0, 1.8, 0), c)
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(1.4, 0.08, 0.05), Vector3(0, 1.8, 0.25 * s), NOIR)
				for p: Vector2 in [Vector2(0, 0.9), Vector2(-0.45, 2.25), Vector2(0.45, 3.15), Vector2(-0.45, 3.15), Vector2(0.45, 2.25)]:
					f.cylindre(0.18, 0.18, 0.06, Vector3(p.x, p.y, 0.25 * s), ROUGE if p.x == 0.0 else NOIR, AVANT, 9)
		"cible":
			for s: float in [-1.0, 1.0]:
				f.boite(Vector3(0.12, 2.5, 0.12), Vector3(0.6 * s, 1.15, -0.25), BOIS_SOMBRE, Vector3(-0.12, 0, 0.12 * s))
			for k in 5:
				f.cylindre(1.0 - 0.2 * k, 1.0 - 0.2 * k, 0.12, Vector3(0, 1.75, 0.035 * k), BLANC if k % 2 else c, AVANT, 14)
		"canard":
			f.lisse()
			f.boule(Vector3(1.3, 1.0, 1.6), Vector3(0, 1.0, -0.1), c, 12, 8).boule(Vector3(0.85, 0.82, 0.85), Vector3(0, 2.35, 0.7), c, 12, 8).boule(Vector3(0.45, 0.16, 0.42), Vector3(0, 2.2, 1.55), Color(1.0, 0.5, 0.15), 9, 5).boule(Vector3(0.5, 0.4, 0.45), Vector3(0, 1.55, -1.5), c, 8, 5)
			for s: float in [-1.0, 1.0]:
				f.boule(Vector3(0.25, 0.55, 0.85), Vector3(1.2 * s, 1.15, -0.15), c.darkened(0.08), 9, 5).boule(Vector3(0.16, 0.2, 0.1), Vector3(0.36 * s, 2.6, 1.42), NOIR, 8, 5).boule(Vector3(0.05, 0.06, 0.05), Vector3(0.32 * s, 2.67, 1.52), BLANC, 6, 3)
			f.lisse(false)
		"gateau":
			f.lisse()
			for k in 3:
				var r := 1.6 - 0.42 * k
				f.cylindre(r, r, 0.8, Vector3(0, 0.42 + 0.82 * k, 0), [c, Color(0.99, 0.93, 0.8), c][k], Vector3.ZERO, 16).cylindre(r + 0.06, r + 0.06, 0.2, Vector3(0, 0.76 + 0.82 * k, 0), BLANC, Vector3.ZERO, 16)
				for j in 9 - 2 * k:
					var a := j * TAU / (9 - 2 * k)
					f.boule(Vector3(0.15, 0.15, 0.15), Vector3(cos(a) * (r - 0.12), 0.95 + 0.82 * k, sin(a) * (r - 0.12)), ROUGE, 7, 5)
			f.lisse(false)
			for k in 5:
				var p := Vector3(cos(k * TAU / 5) * 0.4, 2.85, sin(k * TAU / 5) * 0.4)
				f.cylindre(0.06, 0.06, 0.45, p, [Color(0.4, 0.75, 1.0), JAUNE][k % 2], Vector3.ZERO, 6).boule(Vector3(0.07, 0.12, 0.07), p + Vector3(0, 0.33, 0), Color(1.0, 0.62, 0.15), 6, 4)
