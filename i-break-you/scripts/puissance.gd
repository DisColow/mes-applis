class_name Puissance
extends RefCounted
## La montée en puissance : dix niveaux, de « tape des caisses » à « efface un quartier ».
## Les poings nus n'arrivent qu'aux deux derniers niveaux, et les armes restent disponibles à côté.

const MAX := 10
const SEUILS := [0, 70, 220, 500, 1100, 2000, 3300, 5000, 7200, 9000]
const TITRES := [
	"Chatouilleur de caisses", "Terreur des clôtures", "Allergique aux murs", "Rénovateur brutal",
	"Permis de démolir", "Petit séisme", "Gros séisme", "Fin de l'immobilier",
	"Plus besoin d'outils", "Cataclysme en slip",
]
const DEGATS := [1.6, 2.0, 2.8, 4.0, 6.0, 9.0, 13.0, 18.0, 32.0, 60.0]
const RAYONS := [1.3, 1.5, 1.8, 2.1, 2.5, 3.0, 3.6, 4.2, 5.4, 7.5]
const ONDES := [0, 0, 0, 0, 0, 0, 1, 2, 3, 5]  ## Nombre de pas de l'onde de choc droit devant.
const IMPULSIONS := [5.0, 6.0, 7.5, 9.0, 11.0, 13.0, 16.0, 19.0, 26.0, 38.0]

enum Arme { MAILLET, MASSE, ENCLUME, CAMIONNETTE, POINGS }
const ARMES := [Arme.MAILLET, Arme.MAILLET, Arme.MASSE, Arme.MASSE, Arme.ENCLUME, Arme.ENCLUME,
	Arme.CAMIONNETTE, Arme.CAMIONNETTE, Arme.POINGS, Arme.POINGS]
const NOMS_ARMES := ["Le maillet de pépé", "Une masse de chantier", "Une enclume sur un poteau",
	"Une camionnette sur un lampadaire", "SES POINGS"]
const REPLIQUES := ["Moi taper. Monde sauvé.", "Plus gros marteau = plus gros gentil.",
	"Enclume lourde ? Ah bon.", "Moi emprunter camion. Moi rendre après.",
	"Camion garé. Mains suffire."]


## Au niveau maximal, un coup chargé emporte le sol sur ce nombre de pas (8 m chacun environ).
const PAS_TRANCHEE := 9


static func niveau(xp: int) -> int:
	var n := 1
	while n < MAX and xp >= int(SEUILS[n]):
		n += 1
	return n


## Premier niveau où l'arme est disponible.
static func deblocage(a: int) -> int:
	return ARMES.find(a) + 1


static func arme(n: int) -> Arme:
	return ARMES[n - 1]


static func echelle(n: int) -> float:
	return 1.0 + 0.045 * (n - 1)


static func poings(n: int) -> float:
	return 1.0 + 0.03 * (n - 1) + (0.35 if n >= 9 else 0.0)
