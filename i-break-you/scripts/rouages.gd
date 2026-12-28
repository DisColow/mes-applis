class_name Rouages
extends Node3D
## Ce qui jaillit d'un automate vide quand on le casse : ressorts, boulons et engrenages. Jamais rien d'autre,
## puisqu'il n'y a rien dedans. Rouages.eclate(monde, ici, elan) suffit, depuis n'importe où.

const PAR_SORTE := 32
const VIE := 2.6
const GRAVITE := 24.0

var monde: Monde
var _sortes: Array[MultiMesh] = []
var _suivant := [0, 0, 0]
var _pieces: Array[Dictionary] = []  ## {sorte, i, pos, v, axe, tour, sol, t, taille}
var _bruit := 0.0


static func eclate(m: Monde, ici: Vector3, elan: Vector3, combien := 7) -> void:
	var r: Rouages = m.get_meta("rouages") if m.has_meta("rouages") else null
	if r == null:
		r = Rouages.new()
		r.monde = m
		m.set_meta("rouages", r)
		m.add_child(r)
	r._jaillit(ici, elan, combien)


func _ready() -> void:
	var acier := Color(0.74, 0.77, 0.82)
	var laiton := Color(0.72, 0.66, 0.5)
	var ressort := Formes.new()
	for k in 22:
		var a := k * TAU / 7.0
		ressort.boite(Vector3(0.2, 0.06, 0.06), Vector3(cos(a) * 0.17, k * 0.035 - 0.38, sin(a) * 0.17), acier, Vector3(0, -a - PI / 2, 0.2))
	var boulon := Formes.new().cylindre(0.17, 0.17, 0.12, Vector3(0, 0.16, 0), acier.darkened(0.15), Vector3.ZERO, 6)
	boulon.cylindre(0.08, 0.08, 0.34, Vector3(0, -0.06, 0), acier, Vector3.ZERO, 6)
	var engrenage := Formes.new().cylindre(0.24, 0.24, 0.09, Vector3.ZERO, laiton, Vector3.ZERO, 10)
	for k in 8:
		var a := k * TAU / 8.0
		engrenage.boite(Vector3(0.14, 0.09, 0.1), Vector3(cos(a) * 0.29, 0, sin(a) * 0.29), laiton, Vector3(0, -a, 0))
	engrenage.cylindre(0.08, 0.08, 0.12, Vector3.ZERO, Color(0.2, 0.21, 0.25), Vector3.ZERO, 6)
	for f: Formes in [ressort, boulon, engrenage]:
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.use_colors = true
		mm.mesh = f.maillage()
		mm.instance_count = PAR_SORTE
		for i in PAR_SORTE:
			mm.set_instance_transform(i, Transform3D(Basis.from_scale(Vector3.ZERO), Vector3.ZERO))
			mm.set_instance_color(i, Color.WHITE)
		_sortes.append(mm)
		var n := MultiMeshInstance3D.new()
		n.multimesh = mm
		n.material_override = Formes.materiau()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		n.custom_aabb = AABB(Vector3(-1000, -100, -1000), Vector3(2000, 700, 2000))
		add_child(n)
	set_physics_process(false)


func _jaillit(ici: Vector3, elan: Vector3, combien: int) -> void:
	var plat := elan.limit_length(16.0) * 0.45
	for k in combien:
		var s := k % 3
		var i: int = _suivant[s]
		_suivant[s] = (i + 1) % PAR_SORTE
		for j in _pieces.size():  # Sa place resservait déjà : l'ancienne pièce s'efface.
			if _pieces[j].sorte == s and _pieces[j].i == i:
				_pieces.remove_at(j)
				break
		_pieces.append({"sorte": s, "i": i, "pos": ici + Vector3(randf_range(-0.3, 0.3), randf_range(-0.3, 0.3), randf_range(-0.3, 0.3)),
			"v": plat + Vector3(randf_range(-5, 5), randf_range(5, 12), randf_range(-5, 5)),
			"axe": Vector3(randf_range(-1, 1), randf_range(-1, 1), randf_range(0.2, 1)).normalized(), "tour": randf_range(6, 16),
			"sol": monde.sol_sous(ici) + 0.14, "t": 0.0, "taille": randf_range(0.9, 1.5)})
	set_physics_process(true)
	var h := Time.get_ticks_msec() * 0.001
	if h - _bruit > 0.09:
		_bruit = h
		Jeu.son("ting", -9.0, randf_range(1.5, 2.1))


func _physics_process(dt: float) -> void:
	for k in range(_pieces.size() - 1, -1, -1):
		var p := _pieces[k]
		p.t += dt
		p.v.y -= GRAVITE * dt
		p.pos += p.v * dt
		if p.pos.y < p.sol and p.v.y < 0.0:  # Un ressort rebondit bien plus qu'un boulon.
			p.pos.y = p.sol
			p.v = Vector3(p.v.x * 0.6, -p.v.y * (0.72 if p.sorte == 0 else 0.35), p.v.z * 0.6)
			p.tour *= 0.6
		var g: float = p.taille * smoothstep(VIE, VIE - 0.4, p.t)
		if p.t >= VIE:
			g = 0.0
		var b := Basis(p.axe, p.t * p.tour)
		if p.sorte == 0:  # Et il se tortille.
			b = b * Basis.from_scale(Vector3(1.0, 1.0 + 0.35 * sin(p.t * 26.0) * exp(-p.t), 1.0))
		_sortes[p.sorte].set_instance_transform(p.i, Transform3D(b.scaled(Vector3.ONE * g), p.pos))
		if p.t >= VIE:
			_pieces.remove_at(k)
	if _pieces.is_empty():
		set_physics_process(false)
