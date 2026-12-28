class_name Chuchoteur
extends Habitant
## Les gens de Chutt. Ils chuchotent depuis vingt ans ; une fois libérés, ils ne savent plus que HURLER.

const CHUT := ["chut…", "bonjour. tout bas.", "marche sur la pointe !", "pose ta masse. doucement.", "les poules dorment.", "respire moins fort."]
const PEUR := ["CHUUUT !", "tu vas LE réveiller !", "pas si fort !", "il a des oreilles !"]
const HURLE := ["BONJOUUUR !", "PASSE-MOI LE SEEEL !", "IL FAIT BEAU, HEIN ?!", "QUOI ?!", "JE TE DIS UN SECREEET !", "BONNE NUIIIT !", "ON S'ENTEND ENFIIIN !"]


func dit(_t: String) -> void:
	var v: VillageChutt = monde
	var libre := v.libre
	super((HURLE if libre else (PEUR if v.bruit > 45.0 else CHUT)).pick_random())
	_bulle.pixel_size = 0.017 if libre else 0.0085
	_bulle.modulate = Color(1.0, 0.85, 0.3) if libre else Color.WHITE
	_bulle.position.y = 3.0 if libre else 2.5
