class_name Casse
extends RefCounted
## Le compteur de tout ce qui est cassé, avec à qui c'était et qui l'a cassé. La facture (facture.gd) lit les
## totaux ; tout ce qui doit réagir à la casse se branche sur les signaux.

## quoi : une matière (MATIERES), "vitre", le nom d'un objet (voir Objet.cree) ou un employé (EMPLOYES).
signal casse(quoi: String, camp: int, combien: int, pos: Vector3, par_heros: bool)
signal bloc_perdu(b: Batiment, combien: int)  ## Une fois par image au plus, pans qui tombent compris.
signal batiment_ruine(b: Batiment)  ## Il vient de perdre la moitié de ses blocs.

enum Camp { NORMA, VILLAGE }

const MATIERES := ["bois", "brique", "beton", "acier", "fada"]  ## Dans l'ordre de Batiment.Mat.
const EMPLOYES := ["employe", "roquettiste", "char", "mitrailleur"]  ## Dans l'ordre de Ennemi.Type.
const DU_VILLAGE := ["cloture", "botte", "lampadaire", "citadine", "tacot", "fourgon", "pompiers", "arbre", "sapin"]

var totaux := [{}, {}]  ## Par camp, puis par nom. Seulement ce que le héros a cassé.


func compte(quoi: String, camp: int, combien: int, pos: Vector3, par_heros := true) -> void:
	if combien <= 0:
		return
	if par_heros:
		totaux[camp][quoi] = combien_de(quoi, camp) + combien
	casse.emit(quoi, camp, combien, pos, par_heros)


func combien_de(quoi: String, camp: int) -> int:
	return int(totaux[camp].get(quoi, 0))


## pertes : ce que le bâtiment a perdu dans l'image, par nom.
func batiment(b: Batiment, pertes: Dictionary, blocs: int) -> void:
	for quoi: String in pertes:
		compte(quoi, b.camp, pertes[quoi], b.global_position, b.par_heros)
	bloc_perdu.emit(b, blocs)
	if not b.ruine and b.restants * 2 < b.total:
		b.ruine = true
		batiment_ruine.emit(b)


func objet(o: Objet) -> void:
	compte(o.quoi, o.camp, 1, o.global_position, o.par_heros)


func remet_a_zero() -> void:
	totaux = [{}, {}]
