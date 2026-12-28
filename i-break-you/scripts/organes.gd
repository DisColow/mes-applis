class_name Organes
extends RefCounted
## Ce qui fait croire que Morneville est vivante, alors que ce n'est que de la tôle : des tuyaux annelés qui
## avalent, une grande pompe qui bat, des soufflets qui respirent. Purement visuel.

const COTES := 9

static var _matiere: ShaderMaterial


static func matiere() -> ShaderMaterial:
	if _matiere == null:
		_matiere = ShaderMaterial.new()
		_matiere.shader = load("res://ombrages/organe.gdshader")
	return _matiere


static func _place(maillage: ArrayMesh) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = maillage
	n.material_override = matiere()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.extra_cull_margin = 2.0
	return n


## Des tuyaux souples passant par ces points. chemins : [points, rayon, distance déjà parcourue par le flux].
static func tuyaux(chemins: Array, coul: Color, pas := 1.3) -> MeshInstance3D:
	var v := PackedVector3Array()
	var nn := PackedVector3Array()
	var uv := PackedVector2Array()
	var cc := PackedColorArray()
	var ii := PackedInt32Array()
	for c: Array in chemins:
		var courbe := Curve3D.new()
		var pts: PackedVector3Array = c[0]
		for k in pts.size():
			var t := (pts[mini(k + 1, pts.size() - 1)] - pts[maxi(k - 1, 0)]) * 0.17
			courbe.add_point(pts[k], -t, t)
		var l := courbe.get_baked_length()
		var n := maxi(2, int(l / pas))
		var r: float = c[1]
		var u := Vector3.UP
		for k in n + 1:
			var d := l * k / n
			var p := courbe.sample_baked(d)
			var axe := (courbe.sample_baked(minf(d + 0.2, l)) - courbe.sample_baked(maxf(d - 0.2, 0.0))).normalized()
			u = (u - axe * u.dot(axe))
			u = u.normalized() if u.length() > 0.05 else axe.cross(Vector3.RIGHT).normalized()
			var w := axe.cross(u)
			var ici := r * (1.0 if k % 2 else 0.78)  # Annelé, comme une trachée ou une gaine.
			for j in COTES + 1:
				var a := j * TAU / COTES
				var o := u * cos(a) + w * sin(a)
				v.append(p + o * ici)
				nn.append(o)
				uv.append(Vector2(c[2] + d, r))
				cc.append(coul.darkened(0.0 if k % 2 else 0.3))
			if k > 0:
				var b := v.size() - (COTES + 1) * 2
				for j in COTES:
					var x := b + j
					var y := x + COTES + 1
					ii.append_array(PackedInt32Array([x, y, x + 1, x + 1, y, y + 1]))
	var t := []
	t.resize(Mesh.ARRAY_MAX)
	t[Mesh.ARRAY_VERTEX] = v
	t[Mesh.ARRAY_NORMAL] = nn
	t[Mesh.ARRAY_TEX_UV] = uv
	t[Mesh.ARRAY_COLOR] = cc
	t[Mesh.ARRAY_INDEX] = ii
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, t)
	return _place(m)


## La grande pompe : deux ventricules en tôle rivetée, cerclés, avec leurs pistons.
static func pompe(r: float) -> MeshInstance3D:
	var gris := Color(0.72, 0.75, 0.8)
	var sombre := Color(0.36, 0.39, 0.46)
	var f := Formes.new().lisse()
	f.boule(Vector3(0.62, 0.86, 0.6) * r, Vector3(-0.34, 0.05, 0) * r, gris, 14, 9)
	f.boule(Vector3(0.55, 0.74, 0.55) * r, Vector3(0.38, 0.12, 0) * r, gris.darkened(0.1), 14, 9)
	f.boule(Vector3(0.5, 0.45, 0.48) * r, Vector3(0.02, -0.55, 0) * r, gris.darkened(0.18), 12, 8)
	f.lisse(false)
	for y: float in [-0.35, 0.05, 0.42]:
		f.cylindre(0.64 * r * sqrt(1.0 - y * y * 0.8), 0.64 * r * sqrt(1.0 - y * y * 0.8), 0.07 * r, Vector3(-0.34, y + 0.05, 0) * r, sombre, Vector3.ZERO, 14)
		f.cylindre(0.57 * r * sqrt(1.0 - y * y * 0.9), 0.57 * r * sqrt(1.0 - y * y * 0.9), 0.07 * r, Vector3(0.38, y + 0.1, 0) * r, sombre, Vector3.ZERO, 14)
	for a: Array in [[-0.45, 0.35, 0.2], [0.1, -0.12, 0.24], [0.5, -0.4, 0.18]]:  # Des moignons d'artères, coupés net.
		f.cylindre(a[2] * r, a[2] * r * 0.85, 0.6 * r, Vector3(a[0], 0.95, 0) * r, gris.lightened(0.15), Vector3(0, 0, a[1]), 10)
		f.cylindre(a[2] * r * 1.2, a[2] * r * 1.2, 0.1 * r, Vector3(a[0], 0.8, 0) * r, sombre, Vector3(0, 0, a[1]), 10)
	for s: float in [-1.0, 1.0]:
		f.cylindre(0.07 * r, 0.07 * r, 1.1 * r, Vector3(s * 0.98, 0.0, 0) * r, Color(0.92, 0.94, 0.97), Vector3(0, 0, s * 0.16), 8)
		f.cylindre(0.13 * r, 0.13 * r, 0.6 * r, Vector3(s * 0.95, -0.25, 0) * r, sombre, Vector3(0, 0, s * 0.16), 8)
	return f.noeud()


## Un soufflet de toit : il se gonfle et retombe, comme un flanc qui respire. Son origine est à sa base.
static func soufflet(l: float) -> MeshInstance3D:
	var f := Formes.new()
	for k in 5:
		f.boite(Vector3(l * (1.0 if k % 2 == 0 else 0.84), l * 0.16, l * (1.0 if k % 2 == 0 else 0.84)), Vector3(0, l * (0.08 + 0.15 * k), 0), Color(0.62, 0.65, 0.7) if k % 2 == 0 else Color(0.33, 0.35, 0.41))
	f.cylindre(l * 0.16, l * 0.16, l * 0.3, Vector3(0, l * 0.9, 0), Color(0.82, 0.85, 0.9), Vector3.ZERO, 9)
	return f.noeud()
