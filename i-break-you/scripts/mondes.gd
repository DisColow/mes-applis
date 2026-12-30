class_name Mondes
## Toutes les cartes du jeu qu'on peut ouvrir dans l'éditeur, et celles où l'on va par un portail, avec un chargement.
##   "monde"   la grande carte : hameau, plaine, village, ville
##   "chutt"   le village qui chuchote
##   "vallee"  la Vallée des cascades : rivière, lac et trésors, livrée toute faite (cartes/zones/vallee.json)
##   "defi/…"  un défi de destruction (voir Defis) : on y va par le stand ou le menu
##   autre     une zone créée dans l'éditeur (voir zone_libre.gd), rangée dans Carte.zones
## Pour ajouter une carte faite dans le code : une ligne dans FIXES (les défis s'y ajoutent tout seuls), son monde dans cree(), et dans ce monde lire Carte.pour(id).

const VALLEE := "vallee"

static var FIXES := _fixes({
	"monde": {"nom": "La grande carte", "quoi": "Hameau, plaine, village et ville", "teinte": Color(0.5, 0.88, 0.45)},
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
	return FIXES.has(id) or Carte.courante().zones.has(id)


## Un portail peut-il y mener ? Chutt a son histoire à lui : on y va par le menu.
static func visitable(id: String) -> bool:
	return id in ["monde", VALLEE] or (not FIXES.has(id) and Carte.courante().zones.has(id))


static func cree(id: String) -> Monde:
	match id:
		"monde": return Monde.new()
		"chutt": return VillageChutt.new()
	if id.begins_with(Defis.ZONE):
		var t := TerrainDefi.new(id.trim_prefix(Defis.ZONE))
		t.d_un_coup = true
		return t
	return ZoneLibre.new(id)


static func nom(id: String) -> String:
	if FIXES.has(id):
		return FIXES[id].nom
	return Carte.courante().zones[id].nom if existe(id) else "Zone perdue"


static func teinte(id: String) -> Color:
	return FIXES[id].teinte if FIXES.has(id) else Color(THEMES[Carte.pour(id).theme].sol, 1.0)


static func toutes() -> Array:
	return FIXES.keys() + Carte.courante().zones.keys().filter(func(id: String) -> bool: return not FIXES.has(id))
