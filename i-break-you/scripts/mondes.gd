class_name Mondes
## Toutes les cartes du jeu qu'on peut ouvrir dans l'éditeur, et celles où l'on va par un portail, avec un chargement.
##   "monde"   la première région : hameau, vallon, Grande Plaine
##   "chutt"   le village qui chuchote : arche au bout de la Grande Plaine, ou menu
##   "vallee"  la Vallée des cascades : rivière, lac et trésors, livrée toute faite (cartes/zones/vallee.json)
##   "defi/…"  un défi de destruction (voir Defis) : on y va par le stand ou le menu
##   "normopole", "morneville", "poursuite"  des cartes faites par le code, avec leur arche dans la grande carte. Pas dans l'éditeur : voir A_PART
##   "grotte/…" une grotte derrière un passage à casser (voir Grotte) : on y entre par sa bouche, dans la grande carte
##   autre     une zone créée dans l'éditeur (voir zone_libre.gd), rangée dans Carte.zones
## Pour ajouter une carte faite dans le code : une ligne dans FIXES (les défis s'y ajoutent tout seuls), son monde dans cree(), et dans ce monde lire Carte.pour(id).

const VALLEE := "vallee"
const CHUTT := "chutt"
const MORNEVILLE := "morneville"
const POURSUITE := "poursuite"
const NORMOPOLE := "normopole"
## On y va par une arche, mais l'éditeur ne les ouvre pas. niveau : conseillé, dit en approchant s'il ne l'a pas.
const A_PART := {
	MORNEVILLE: {"nom": "Morneville", "teinte": Color(0.72, 0.75, 0.82), "niveau": 35},
	NORMOPOLE: {"nom": "Normopole", "teinte": Color(0.78, 0.72, 0.95), "niveau": 23},
	POURSUITE: {"nom": "Course-poursuite", "teinte": Color(0.62, 0.62, 0.95)},
}

static var FIXES := _fixes({
	"monde": {"nom": "La première région", "quoi": "Hameau, vallon et Grande Plaine", "teinte": Color(0.5, 0.88, 0.45)},
	"chutt": {"nom": "Chutt", "quoi": "Le village qui chuchote", "teinte": Color(0.6, 0.72, 0.95)},
	VALLEE: {"nom": "Vallée des cascades", "quoi": "Rivière, lac et trésors", "teinte": Color(0.42, 0.8, 1.0)},
})
## Le sol et l'herbe d'une zone neuve. L'alpha dit si l'herbe y pousse.
const THEMES := {
	"prairie": {"nom": "Prairie", "sol": Color(0.5, 0.8, 0.36, 1.0), "mer": Color(0.3, 0.7, 0.95)},
	"desert": {"nom": "Désert", "sol": Color(0.98, 0.82, 0.52, 0.0), "mer": Color(0.95, 0.74, 0.45)},
	"neige": {"nom": "Neige", "sol": Color(0.93, 0.96, 1.0, 0.0), "mer": Color(0.62, 0.8, 0.95)},
	"ville": {"nom": "Ville", "sol": Color(0.78, 0.77, 0.84, 0.0), "mer": Color(0.45, 0.6, 0.8)},
}
const MAX := 24


static func _fixes(f: Dictionary) -> Dictionary:
	for d in Defis.LISTE:
		f[Defis.zone(d.id)] = {"nom": d.nom, "quoi": "Défi de destruction", "teinte": d.teinte}
	return f


static func existe(id: String) -> bool:
	return FIXES.has(id) or A_PART.has(id) or Grotte.rang_de(id) >= 0 or Carte.courante().zones.has(id)


## Un portail peut-il y mener ? Un défi, non : on y va par le stand.
static func visitable(id: String) -> bool:
	return id in ["monde", VALLEE, CHUTT] or A_PART.has(id) or Grotte.rang_de(id) >= 0 or (not FIXES.has(id) and Carte.courante().zones.has(id))


static func cree(id: String) -> Monde:
	match id:
		"monde": return Monde.new()
		CHUTT: return VillageChutt.new()
		MORNEVILLE: return VilleGrise.new()
		NORMOPOLE: return Normopole.new()
	if Grotte.rang_de(id) >= 0:
		return Grotte.new(Grotte.rang_de(id))
	if id.begins_with(Defis.ZONE):
		var t := TerrainDefi.new(id.trim_prefix(Defis.ZONE))
		t.d_un_coup = true
		return t
	return ZoneLibre.new(id)


static func nom(id: String) -> String:
	if Grotte.rang_de(id) >= 0:
		return Passages.LIEUX[Grotte.rang_de(id)].nom
	if FIXES.has(id) or A_PART.has(id):
		return (FIXES[id] if FIXES.has(id) else A_PART[id]).nom
	return Carte.courante().zones[id].nom if existe(id) else "Zone perdue"


static func teinte(id: String) -> Color:
	if Grotte.rang_de(id) >= 0:
		return Passages.LIEUX[Grotte.rang_de(id)].teinte
	if A_PART.has(id):
		return A_PART[id].teinte
	return FIXES[id].teinte if FIXES.has(id) else Color(THEMES[Carte.pour(id).theme].sol, 1.0)


static func toutes() -> Array:
	return FIXES.keys() + Carte.courante().zones.keys().filter(func(id: String) -> bool: return not FIXES.has(id))
