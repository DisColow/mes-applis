extends Monde
## Le plateau où se tournent les films des compétences (voir films_competences.gd) : un pré tout plat, une route,
## un hameau au loin, et ce que chaque film y pose. Il n'est pas dans l'APK.

class SolPlat extends SolGris:
	func _herbe(_x: float, z: float) -> Color:
		return Color(0.48, 0.8, 0.35).lerp(Color(0.66, 0.83, 0.36), smoothstep(-50.0, -110.0, z))


const MURS := [Color(1.0, 0.87, 0.55), Color(0.95, 0.47, 0.38), Color(0.7, 0.9, 0.84), Color(1.0, 0.68, 0.45)]
const TOITS := [Color(0.93, 0.27, 0.25), Color(0.7, 0.36, 0.6), Color(0.2, 0.55, 0.78)]

var decor: Callable  ## Ce que ce film pose sur le plateau.
var _n := 0


func _init() -> void:
	sol.free()
	sol = SolPlat.new()
	_magasin_dit = true


func _exit_tree() -> void:
	super()
	for n: Node in [plaine, montagne, livraisons, passages, camps, quetes]:
		if is_instance_valid(n) and not n.is_inside_tree():
			n.queue_free()


func _montagnes() -> void:
	pass


func _terrain() -> void:
	_cretes(false)
	sol.route(-3.5, 3.5, 20.0, -290.0, 0.04, Color(0.95, 0.79, 0.52))
	sol.monde = self
	add_child(sol)
	_nuages_ciel()
	_mer(Color(0.3, 0.7, 0.95))


func _construit() -> void:
	for k in 60:  # Des arbres et un hameau, loin des deux côtés.
		var x := (1.0 if k % 2 else -1.0) * _rng.randf_range(36, 52)
		_objet("sapin" if k % 3 else "arbre", x, 14.0 - k * 4.4, _rng.randf() * TAU)
	decor.call(self)
	sol.construit()
	for h in herbes:
		h.monde = self
		add_child(h)
	machine = Machine.new()
	machine.monde = self
	machine.vaincue = true
	machine.position = Vector3(0, -400, 0)
	machine.visible = false
	machine.process_mode = PROCESS_MODE_DISABLED
	add_child(machine)
	voisinage.monde = self
	add_child(voisinage)
	livraisons.monde = self


# --- De quoi casser ---------------------------------------------------------------

func maison(x: float, z: float, mat := Batiment.Mat.BOIS, h := 2, l := 5, p := 5, pignon := true) -> Batiment:
	_n += 1
	var c: Color = MURS[_n % 4]
	if mat == Batiment.Mat.BETON:
		c = GRIS[_n % 4]
	elif mat == Batiment.Mat.ACIER:
		c = Color(0.5, 0.54, 0.82)
	return _batiment(x, z, l, p, h, mat, c, TOITS[_n % 3], pignon)


## Un pan de mur en travers de la route : on voit bien ce qui passe au travers.
func mur(x: float, z: float, mat := Batiment.Mat.BOIS, h := 2) -> Batiment:
	return maison(x, z, mat, h, 6, 1, false)


func pose(quoi: String, x: float, z: float, rot := 0.0) -> Objet:
	return _objet(quoi, x, z, rot)


## Un soldat bien sage : il attend son coup, tourné vers le sud.
func soldat(x: float, z: float, type := Ennemi.Type.FUSIL, cap := PI) -> void:
	ajoute_ennemi(Vector3(x, 0.05, z), type)
	var e: Ennemi = ennemis[-1]
	e.set_physics_process(false)
	e.rotation.y = cap


func _process(dt: float) -> void:
	super(dt)
	for e in ennemis:
		if is_instance_valid(e) and e.vole and not e.is_physics_processing():
			e.set_physics_process(true)


# --- Où est le sol ----------------------------------------------------------------

func hauteur(x: float, z: float) -> float:
	return sol.hauteur(x, z)


func hauteur_neuve(x: float, z: float) -> float:
	return sol.hauteur_neuve(x, z)


func sol_sous(p: Vector3) -> float:
	return sol.hauteur(p.x, p.z)


func jouable(p: Vector3) -> Vector3:
	return p


func borne(_avant: Vector3, p: Vector3) -> Vector3:
	return p


func borne_vol(_avant: Vector3, p: Vector3) -> Vector3:
	return p


func arrache_sol(pos: Vector3, rayon: float, profondeur: float, dir: Vector3) -> void:
	sol.creuse(pos.x, pos.z, rayon, profondeur)
	for h in herbes:
		h.refait(pos, rayon * 1.4)
	destruction.plaques(pos, rayon, dir)
	destruction.retire_gravats(pos, rayon)
	for b in batiments:
		if b.restants > 0 and b.boite_englobante().grow(rayon).has_point(Vector3(pos.x, 1.0, pos.z)):
			b.mine(func(x: float, z: float) -> bool: return sol.trou(x, z) > 0.8)
	for o: Objet in objets.duplicate():
		if not o._parti and sol.trou(o.position.x, o.position.z) > 0.6:
			o.encaisse(999.0, dir * 8.0 + Vector3.UP * 6.0, self)


func places_reprises() -> Array:
	return []
