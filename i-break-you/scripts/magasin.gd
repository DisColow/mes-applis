class_name Magasin
extends StaticBody3D
## L'étal d'une mamie marchande. On y dépense les pièces : équipement, planche et petits remontants.
## Le catalogue et les achats sont ici ; la fenêtre est dans interface.gd (_popup_magasin).

enum R { EQUIPEMENT, PLANCHE, EPICERIE }
enum E { BURGER, BOMBE, JUS, THERMOS, GALETTES }

const RAYONS := ["Équipement", "Planche", "Épicerie"]
const COULEURS := [Color(0.95, 0.5, 0.4), Color(0.4, 0.82, 0.95), Color(0.6, 0.85, 0.5)]
## Où sont les étals, et vers où ils regardent. L'enseigne porte le nom de la marchande.
const PLACES := [[Vector3(-10.4, 0, -20.6), -PI / 2, "CHEZ JOSETTE"], [Vector3(-10.2, 0, -153.0), -PI / 2, "CHEZ GINETTE"]]
const PORTEE := 5.0
const PRIX_PLANCHE := [40, 80, 140]
const TONUS := 60.0
const EPICERIE := [
	{"nom": "Burger maison", "effet": "Toute la vie d'un coup", "prix": 12},
	{"nom": "Grosse bombe", "effet": "Une de plus en poche, trois au maximum", "prix": 35},
	{"nom": "Jus de mollet", "effet": "Sprint sans fatigue pendant une minute", "prix": 25},
	{"nom": "Thermos", "effet": "Tous les pouvoirs rechargés. Ne pas demander ce que c'est", "prix": 30},
	{"nom": "Galettes pour tous", "effet": "Calme les habitants fâchés", "prix": 20},
]
const MERCIS := ["Et la monnaie, mon grand.", "Ça te va à ravir.", "Tu ne casses rien en sortant !", "Je te mets un sac ?"]
const FAUCHE := ["Pas de crédit, même pour les héros.", "Reviens avec des sous."]
const FACHEES := [[], ["Pour toi, c'est un peu plus cher. Tu sais pourquoi."], ["Les casseurs paient plus cher.", "Et ma véranda, on en parle ?"], ["Le double. Et estime-toi heureux.", "Tiens, le démolisseur. Sors tes sous."]]
const BIENVENUE := ["On touche avec les yeux.", "Fais comme chez toi. Enfin non.", "Tout est garanti jusqu'à la porte."]

var monde: Monde
var enseigne := ""


func _ready() -> void:
	collision_layer = 1
	collision_mask = 0
	var bois := Color(0.72, 0.46, 0.26)
	var f := Formes.new().boite(Vector3(4.2, 0.95, 0.7), Vector3(0, 0.47, -0.9), bois) \
		.boite(Vector3(4.5, 0.12, 0.95), Vector3(0, 1.0, -0.9), bois.lightened(0.25))
	for x: float in [-2.1, 2.1]:
		f.boite(Vector3(0.16, 3.1, 0.16), Vector3(x, 1.55, -1.15), bois.darkened(0.15))
		f.boite(Vector3(0.16, 3.5, 0.16), Vector3(x, 1.75, 1.0), bois.darkened(0.15))
	for k in 7:  # Le store rayé.
		var c := Color(0.95, 0.32, 0.3) if k % 2 == 0 else Color(1.0, 0.96, 0.86)
		f.boite(Vector3(0.68, 0.1, 2.9), Vector3(-2.04 + k * 0.68, 3.28, -0.15), c, Vector3(-0.17, 0, 0))
		f.boule(Vector3(0.34, 0.26, 0.07), Vector3(-2.04 + k * 0.68, 3.0, -1.58), c, 9, 4)
	f.boite(Vector3(3.6, 0.75, 0.12), Vector3(0, 3.95, -0.9), Color(0.24, 0.2, 0.4))
	# La marchandise sur le comptoir.
	f.cylindre(0.2, 0.16, 0.4, Vector3(-1.7, 1.25, -0.95), Color(0.5, 0.85, 0.4), Vector3.ZERO, 9)
	f.cylindre(0.2, 0.16, 0.4, Vector3(-1.25, 1.25, -0.95), Color(0.98, 0.72, 0.25), Vector3.ZERO, 9)
	f.boule(Vector3.ONE * 0.27, Vector3(1.75, 1.32, -0.9), Color(0.16, 0.14, 0.24), 10, 6)
	f.cylindre(0.4, 0.4, 0.1, Vector3(1.15, 1.45, -1.0), Color(1.0, 0.78, 0.2), Vector3(PI / 2, 0, 0.0), 14)
	f.boite(Vector3(0.9, 0.7, 0.8), Vector3(2.9, 0.35, -0.6), bois.lightened(0.12))
	add_child(f.noeud())
	var l := Label3D.new()
	l.text = enseigne
	l.font = load("res://polices/LilitaOne.ttf")
	l.font_size = 72
	l.outline_size = 0
	l.pixel_size = 0.0068
	l.modulate = Color(1.0, 0.85, 0.3)
	l.position = Vector3(0, 3.95, -0.98)
	l.rotation.y = PI
	add_child(l)
	var forme := CollisionShape3D.new()
	var b := BoxShape3D.new()
	b.size = Vector3(4.4, 1.1, 1.0)
	forme.shape = b
	forme.position = Vector3(0, 0.55, -0.9)
	add_child(forme)


## Derrière le comptoir.
func place_marchande() -> Vector3:
	return position + basis * Vector3(0, 0, 0.35)


func _process(dt: float) -> void:  # Si le sol s'en va, l'étal descend avec.
	position.y = move_toward(position.y, monde.hauteur(position.x, position.z), dt * 12.0)


func proche() -> bool:
	return monde.heros.position.distance_to(position) < PORTEE and not monde.heros.envol.vole


# --- Le catalogue ---------------------------------------------------------------

## Tout ce qu'il faut pour dessiner et acheter : nom, effet, rang, prix, et ce qui bloque (vide si rien).
static func article(m: Monde, rayon: int, k: int) -> Dictionary:
	var a := {"rang": 0, "rangs": 0, "bloque": ""}
	match rayon:
		R.EQUIPEMENT:
			var c := m.heros.carrure
			var r := c.rang(k)
			a.nom = Carrure.OBJETS[k].court
			a.rang = r
			a.rangs = Carrure.RANGS
			a.effet = Carrure.effet_objet(k, mini(r + 1, Carrure.RANGS))
			a.prix = int(Carrure.OBJETS[k].prix) * [1, 1, 2, 2][r]
			a.verbe = "Acheter" if r == 0 else "Renforcer"
			if r >= Carrure.RANGS:
				a.bloque = "Au max"
		R.PLANCHE:
			var n: int = m.heros.planche.niveaux[k]
			a.nom = Planche.NOMS[k]
			a.rang = n
			a.rangs = Planche.MAX
			a.effet = Planche.EFFETS[k]
			if m.heros.planche.verrouillee:
				a.bloque = "Sans planche ?"
			a.prix = PRIX_PLANCHE[mini(n, Planche.MAX - 1)]
			a.verbe = "Améliorer"
			if n >= Planche.MAX:
				a.bloque = "Au max"
		R.EPICERIE:
			a.merge(EPICERIE[k])
			a.verbe = "Acheter"
			var p := m.heros.pouvoirs
			match k:
				E.BURGER when m.heros.vie >= Heros.VIE_MAX:
					a.bloque = "Pas faim"
				E.BOMBE when m.bombes.stock >= Bombes.MAX:
					a.bloque = "Poches pleines"
				E.JUS when m.heros.tonus > TONUS - 10.0:
					a.bloque = "Déjà bu"
				E.THERMOS when range(4).all(func(i: int) -> bool: return p.pret(i) or not p.debloque(i)):
					a.bloque = "Pas besoin"
				E.GALETTES when m.voisinage.colere <= 0.0:
					a.bloque = "Tout va bien"
	a.prix = m.voisinage.prix(a.prix)
	return a


static func combien(rayon: int) -> int:
	return [Carrure.OBJETS.size(), Planche.NOMS.size(), EPICERIE.size()][rayon]


static func achete(m: Monde, rayon: int, k: int) -> bool:
	var a := article(m, rayon, k)
	if a.bloque != "" or m.pieces < int(a.prix):
		return false
	m.pieces -= int(a.prix)
	var h := m.heros
	match rayon:
		R.EQUIPEMENT:
			var c := h.carrure
			if c.trouve(k):
				if c.tete != k and c.pieds != k:  # Un achat, ça se porte tout de suite.
					c.porte(k)
					h.habille()
			else:
				c.rangs[k] = c.rang(k) + 1
		R.PLANCHE:
			h.planche.points += 1
			h.planche.ameliore(k)
		R.EPICERIE:
			match k:
				E.BURGER:
					h.vie = Heros.VIE_MAX
				E.BOMBE:
					m.bombes.stock += 1
				E.JUS:
					h.tonus = TONUS
					h.endurance = 1.0
					h.essouffle = false
				E.GALETTES:
					m.voisinage.calme(Voisinage.CALME_GALETTES)
				E.THERMOS:
					for p in 4:
						if h.pouvoirs.debloque(p):
							h.pouvoirs.remplis(p)
	return true
