class_name Puissance
extends RefCounted
## La montée en puissance : soixante niveaux, de « tape des caisses » à « efface un quartier », puis à la démesure :
## les dix derniers le font voler, soulever des bâtiments et tomber comme une météorite.
## Les poings nus n'arrivent qu'à la toute fin, et les armes restent disponibles à côté.
## L'équilibre se règle sur douze crans ; les niveaux glissent en douceur d'un cran au suivant.

const MAX := 60
const CRANS := 12
const PAR_CRAN := 49.0 / 9.0  ## Niveaux entre deux crans.
const ULTIME := 50  ## À partir de là, un coup chargé emporte le sol.
## L'expérience à gagner pour le niveau n : REGULIER par niveau, plus une part qui se creuse de plus en plus.
## Une partie entière sur la carte actuelle mène vers le niveau 30 ; le reste attend les autres régions.
const REGULIER := 20.0
const PENTE := 0.67
const COURBE := 2.9
const DEGATS := [1.6, 1.95, 2.6, 3.6, 5.3, 7.8, 11.2, 15.5, 27.5, 52.0, 92.0, 160.0]  ## Le reste vient des points de Force.
const RAYONS := [1.3, 1.5, 1.8, 2.1, 2.5, 3.0, 3.6, 4.2, 5.4, 7.5, 8.8, 10.0]
const ONDES := [0, 0, 0, 0, 0, 0, 1, 2, 3, 5, 6, 7]  ## Nombre de pas de l'onde de choc droit devant.
const IMPULSIONS := [5.0, 6.0, 7.5, 9.0, 11.0, 13.0, 16.0, 19.0, 26.0, 38.0, 44.0, 50.0]
const TITRES := [
	"Chatouilleur de caisses", "Ennemi des cartons", "Fâché avec les planches", "Cauchemar des boîtes aux lettres", "Rot de compétition",
	"Bricoleur à l'envers", "Terreur des clôtures", "Démonteur de cabanes", "Anti-meubles", "Portes ? Quelles portes ?",
	"Maison ouverte à tous", "Allergique aux murs", "Expert en courants d'air", "Voisin difficile", "Briseur de briques",
	"Aération gratuite", "Tête dure officielle", "Rénovateur brutal", "Architecte repenti", "Déménageur sans camion",
	"Gravats artisanaux", "Façade ? Finie.", "Permis de démolir", "Assurance résiliée", "Maçon à rebours",
	"Trois étages en moins", "Poussière ambulante", "Tornade en slip", "Petit séisme", "Voisinage évacué",
	"Le béton a peur", "Séisme de quartier", "Vibrations suspectes", "Gros séisme", "Conduit sans permis",
	"Urbaniste sauvage", "Tour ? Tas.", "Magnitude slip", "Plongeur sur parking", "Fin de l'immobilier",
	"Cité à refaire", "Effaceur de rues", "Plan cadastral obsolète", "Météorite amicale", "Alerte nationale",
	"Dernier étage : zéro", "Plus besoin d'outils", "Les cartes sont fausses", "Presque trop costaud", "Cataclysme en slip",
	"Danger pour la géographie", "Oiseau de chantier", "Radars en panne", "Interdit de survol", "Déménageur d'immeubles",
	"Cadastre volant", "La Lune s'inquiète", "Météorite officielle", "Extinction polie", "Dieu, mais en slip",
]

enum Arme { MAILLET, MASSE, ENCLUME, CAMIONNETTE, POINGS, ROULEAU }
const DEBLOCAGES := [1, 12, 23, 34, 47, 56]  ## Premier niveau de chaque arme.
const NOMS_ARMES := ["Le maillet de pépé", "Une masse de chantier", "Une enclume sur un poteau",
	"Une camionnette sur un lampadaire", "SES POINGS", "Le grand rouleau de peinture"]
const REPLIQUES := ["Moi taper. Monde sauvé.", "Plus gros marteau = plus gros gentil.",
	"Enclume lourde ? Ah bon.", "Moi emprunter camion. Moi rendre après.",
	"Camion garé. Mains suffire.", "Moi mettre couleur. Fort."]


## Force à atteindre pour faucher d'un seul coup la base d'un bâtiment, selon sa matière (voir Batiment.Mat).
const FORCES := [22, 60, 200, 500, 1 << 40]  ## Aucune Force ne suffit pour le fadamantium.
const MATIERES := ["le bois", "la brique", "le béton", "l'acier", "le fadamantium"]


## À partir du niveau ULTIME, un coup chargé emporte le sol sur ce nombre de pas (8 m chacun environ).
const PAS_TRANCHEE := 9


## Où en est ce niveau sur les crans de réglage : 1.0 au début, 10.0 au niveau 50, 12.0 à la fin.
static func cran(n: int) -> float:
	return minf(1.0 + (n - 1) / PAR_CRAN, 10.0) + maxf(0.0, n - ULTIME) / 5.0


static func _entre(table: Array, n: int) -> float:
	var c := cran(n) - 1.0
	var i := mini(int(c), CRANS - 2)
	return lerpf(table[i], table[i + 1], c - i)


## Points à gagner pour atteindre ce niveau.
static func seuil(n: int) -> int:
	return roundi(REGULIER * (n - 1) + PENTE * pow(n - 1, COURBE))


static func degats(n: int) -> float:
	return _entre(DEGATS, n)


## Nombre de matières que cette Force fauche d'un coup : le bois d'abord, l'acier en dernier.
static func fauchables(force: int) -> int:
	var k := 0
	while k < FORCES.size() - 1 and force >= int(FORCES[k]):
		k += 1
	return k


static func rayon(n: int) -> float:
	return _entre(RAYONS, n)


static func impulsion(n: int) -> float:
	return _entre(IMPULSIONS, n)


static func ondes(n: int) -> int:
	return int(_entre(ONDES, n) + 0.01)


static func niveau(xp: int) -> int:
	var n := 1
	while n < MAX and xp >= seuil(n + 1):
		n += 1
	return n


## Premier niveau où l'arme est disponible.
static func deblocage(a: int) -> int:
	return DEBLOCAGES[a]


static func arme(n: int) -> Arme:
	var a := Arme.MAILLET
	for k in Arme.POINGS + 1:  # Le rouleau, lui, se choisit : les poings restent la récompense de la fin.
		if n >= int(DEBLOCAGES[k]):
			a = k as Arme
	return a


## Vrai aux niveaux qui apportent une arme ou un pouvoir : on les fête en grand.
static func grand_niveau(n: int) -> bool:
	return n in DEBLOCAGES or n == ULTIME or n == MAX


static func echelle(n: int) -> float:
	return 1.0 + 0.045 * (cran(n) - 1.0)


static func poings(n: int) -> float:
	return 1.0 + 0.03 * (cran(n) - 1.0) + (0.35 if arme(n) == Arme.POINGS else 0.0)
