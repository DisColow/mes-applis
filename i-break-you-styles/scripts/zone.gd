class_name Zone
extends Node3D
## La clairière d'essai : une maison, une tour de NORMA, des arbres, des caisses et trois vigiles.

const MAISON := Vector3(-8.5, 0, -5)
const TOUR := Vector3(9.5, 0, -13)
const ARBRES := [Vector3(-18, 0, 3), Vector3(-16.5, 0, -13), Vector3(1, 0, -19), Vector3(17, 0, -1), Vector3(19, 0, -17), Vector3(-20, 0, -4), Vector3(14.5, 0, 8), Vector3(-13, 0, 11)]
const CAISSES := [Vector3(-2.2, 0, -3), Vector3(-1.0, 0, -3.6), Vector3(-1.5, 1.1, -3.3), Vector3(4.2, 0, -8), Vector3(13.5, 0, -6.5), Vector3(12.4, 0, -6)]
const VIGILES := [Vector3(3.5, 0, -4), Vector3(7, 0, -6.5), Vector3(11, 0, -5)]

var style := 0
var heros := Heros.new()
var camera := CameraSuivi.new()
var debris := Debris.new()
var batiments: Array[Batiment] = []
var decors: Array[Decor] = []
var _soleil := DirectionalLight3D.new()
var _choses: Array[Dictionary] = []


static func sous_batiment(p: Vector2) -> bool:
	return (absf(p.x - MAISON.x) < 4.7 and absf(p.y - MAISON.z) < 4.0) or (absf(p.x - TOUR.x) < 3.9 and absf(p.y - TOUR.z) < 3.9)


func _ready() -> void:
	var sol := StaticBody3D.new()
	var f := CollisionShape3D.new()
	f.shape = WorldBoundaryShape3D.new()
	sol.add_child(f)
	add_child(sol)
	_soleil.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL
	_soleil.directional_shadow_max_distance = 75.0
	_soleil.shadow_enabled = true
	add_child(_soleil)
	debris.zone = self
	add_child(debris)
	heros.zone = self
	heros.position = Vector3(0.5, 0, 13)
	add_child(heros)
	camera.zone = self
	add_child(camera)
	camera.make_current()


## Prépare un style (à appeler une fois par style, pendant le chargement).
func prepare(s: int) -> void:
	var d := Decor.new()
	d.construit(s)
	d.visible = false
	d.process_mode = PROCESS_MODE_DISABLED
	add_child(d)
	decors.append(d)
	Modeles.heros(s)
	Modeles.vigile(s)
	Modeles.caisse(s)
	Modeles.debris(s)
	for g in 5:
		Modeles.bloc(s, g, false)
		if g % 4 == 0:
			Modeles.bloc(s, g, true)


func change(s: int) -> void:
	style = s
	for d in decors:
		d.visible = d.style == s
		d.process_mode = PROCESS_MODE_INHERIT if d.style == s else PROCESS_MODE_DISABLED
	camera.environment = decors[s].environnement
	Styles.regle_soleil(_soleil, s)
	debris.habille(s)
	heros.habille(s)
	reconstruit()


## Remet la maison, la tour et le reste debout.
func reconstruit() -> void:
	debris.vide()
	for b in batiments:
		b.queue_free()
	batiments.clear()
	for c in _choses:
		if is_instance_valid(c.n):
			c.n.queue_free()
	_choses.clear()
	var rng := RandomNumberGenerator.new()
	rng.seed = 12
	_batiment(MAISON, 5, 4, 2, Batiment.Mat.BRIQUE, "mur", true, rng)
	_batiment(TOUR, 4, 4, 6, Batiment.Mat.BETON, "tour", false, rng)
	for k in ARBRES.size():
		_chose("arbre", Modeles.feuillu(style, k % 2) if k % 3 else Modeles.pin(style, k % 2), ARBRES[k], 0.55, 0.012 if style in [1, 2, 3] else 0.0)
	for p: Vector3 in CAISSES:
		_chose("caisse", Modeles.caisse(style), p, 0.6, 0.0)
	for p: Vector3 in VIGILES:
		var n := _chose("vigile", Modeles.vigile(style), p, 0.5, 0.0)
		n.rotation.y = PI + (p.x - 7.0) * 0.12
	# S'il se retrouve dans un mur tout neuf, il fait un pas en arrière.
	if sous_batiment(Vector2(heros.position.x, heros.position.z)):
		heros.position = Vector3(heros.position.x * 0.3, 0, 4)


func _batiment(p: Vector3, l: int, pr: int, h: int, mat: int, mur: String, pignon: bool, rng: RandomNumberGenerator) -> void:
	var b := Batiment.new()
	b.monde = self
	b.style = style
	b.position = p
	add_child(b)
	var toit := Styles.coul("toit", style)
	b.genere(l, pr, h, mat, Styles.coul(mur, style), toit, pignon, rng)
	b.finalise()
	batiments.append(b)


func _chose(genre: String, m: Mesh, p: Vector3, rayon: float, vent: float) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = m
	n.material_override = Styles.matiere(style, vent)
	n.position = p
	add_child(n)
	_choses.append({"genre": genre, "n": n, "rayon": rayon, "vole": false, "v": Vector3.ZERO, "axe": Vector3.RIGHT, "age": 0.0, "chez": p})
	return n


## Frappe tout ce qui se trouve dans une boule. Renvoie le nombre de choses touchées.
func frappe(c: Vector3, rayon: float, degats: float, elan: Vector3, souffle := false) -> int:
	var n := 0
	for b in batiments:
		n += b.frappe(c, rayon, degats, elan)
	for o in _choses:
		if o.vole or not is_instance_valid(o.n):
			continue
		var p: Vector3 = o.n.position + Vector3.UP * 0.8
		if Vector2(p.x - c.x, p.z - c.z).length() > rayon + o.rayon or c.y - rayon > p.y + 1.5:
			continue
		n += 1
		var dir := elan if elan.length() > 1.0 else (p - c).normalized() * 6.0
		if o.genre == "caisse":
			for k in 6:
				debris.lance(p + Vector3(randf() - 0.5, randf(), randf() - 0.5), Color(0.75, 0.52, 0.3).lerp(Styles.coul("mur", style), 0.3), dir * 0.6)
			Jeu.son("casse", -2.0, 1.3)
			o.vole = true
			o.n.queue_free()
			continue
		o.vole = true
		var arbre: bool = o.genre == "arbre"
		o.v = dir * (0.5 if arbre else 1.3) + Vector3.UP * (6.0 if arbre else 13.0)
		o.axe = Vector3.UP.cross(dir).normalized() if Vector3.UP.cross(dir).length() > 0.1 else Vector3.RIGHT
		if not arbre:
			Jeu.son("envol", -4.0)
			debris.texte(p + Vector3.UP * 2.0, ["Aïe !", "Mon gilet !", "Je démissionne !"].pick_random(), Color.WHITE, 0.8)
	if souffle:
		debris.souffle(c, rayon + 1.0, elan)
	return n


func bloc_casse(pos: Vector3, coul: Color, elan: Vector3, _xp: int) -> void:
	debris.lance(pos, coul, elan)


func ajoute_morceau(b: Batiment, i: PackedInt32Array) -> void:
	debris.ajoute_morceau(b, i)


func batiment_detruit(b: Batiment) -> void:
	debris.texte(b.global_position + Vector3.UP * 6.0, "PATATRAS !", Color(1, 0.45, 0.2), 2.4)
	Jeu.vibre(250)


func _process(dt: float) -> void:
	Styles.signale_pied(heros.position)
	var t := Time.get_ticks_msec() * 0.003
	for k in range(_choses.size() - 1, -1, -1):
		var o := _choses[k]
		if not is_instance_valid(o.n):
			_choses.remove_at(k)
			continue
		var n: MeshInstance3D = o.n
		if not o.vole:
			if o.genre == "vigile":
				n.scale = Vector3(1, 1.0 + 0.025 * sin(t + k), 1)
			continue
		o.age += dt
		o.v.y -= 20.0 * dt
		n.position += o.v * dt
		n.basis = Basis(o.axe, dt * (3.0 if o.genre == "arbre" else 9.0)) * n.basis
		if n.position.y < 0.3 and o.v.y < 0.0:
			o.v = Vector3(o.v.x * 0.4, -o.v.y * 0.3, o.v.z * 0.4)
			n.position.y = 0.3
			if o.age > 0.9:
				debris.poussiere(n.position, 1.0)
				n.queue_free()
