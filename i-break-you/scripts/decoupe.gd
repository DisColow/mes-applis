class_name Decoupe
extends StaticBody3D
## Un morceau de décor de théâtre, découpé dans du carton et peint à la main : montagne, collines, sapins, immeubles, ou une
## paroi toute nue. Il tient debout tout seul, rien ne le casse et rien ne passe au travers : c'est ce qui délimite un endroit.
## Le carton du monde en met tout autour (voir carton.gd), et l'éditeur en pose où l'on veut, d'un clic ou en tirant une ligne.
## Dessiné autour de l'origine, la face peinte vers +z.

const GENRES := {
	"cime": {"nom": "Montagne en carton", "l": 26.0, "h": 24.0},
	"colline": {"nom": "Collines en carton", "l": 24.0, "h": 9.0},
	"sapins": {"nom": "Sapins en carton", "l": 20.0, "h": 11.0},
	"immeubles": {"nom": "Immeubles en carton", "l": 24.0, "h": 17.0},
	"paroi": {"nom": "Paroi de carton", "l": 20.0, "h": 10.0},
}
const COTES := {"l": [6.0, 60.0], "h": [3.0, 40.0]}
const KRAFT := Color(0.93, 0.77, 0.57)
const RUBAN := Color(0.99, 0.89, 0.68)
const ENCRE := Color(0.3, 0.19, 0.19)
const EPAIS := 0.5
const SOUS := -3.0  ## Il descend sous le sol : une bosse ne laisse pas de jour.
## La peinture, selon le sol de la zone.
const PEINTURES := {
	"prairie": {"cime": [Color(0.56, 0.52, 0.82), Color(0.48, 0.56, 0.86)], "neige": Color(0.97, 0.97, 1.0), "colline": [Color(0.36, 0.72, 0.36), Color(0.5, 0.78, 0.34), Color(0.28, 0.62, 0.42)]},
	"desert": {"cime": [Color(0.86, 0.46, 0.34), Color(0.92, 0.55, 0.36)], "neige": Color(1.0, 0.8, 0.52), "colline": [Color(0.96, 0.7, 0.36), Color(0.98, 0.77, 0.44), Color(0.9, 0.62, 0.34)]},
	"neige": {"cime": [Color(0.5, 0.64, 0.9), Color(0.6, 0.7, 0.95)], "neige": Color(1.0, 1.0, 1.0), "colline": [Color(0.84, 0.92, 1.0), Color(0.76, 0.87, 0.99), Color(0.9, 0.94, 1.0)]},
	"ville": {"cime": [Color(0.56, 0.52, 0.82), Color(0.48, 0.56, 0.86)], "neige": Color(0.97, 0.97, 1.0), "colline": [Color(0.4, 0.68, 0.5), Color(0.5, 0.74, 0.46), Color(0.34, 0.6, 0.5)]},
}

var fiche: Dictionary


func _init(a := {}) -> void:
	fiche = a
	collision_layer = 1
	collision_mask = 0
	if a.is_empty():
		return
	var r := RandomNumberGenerator.new()
	r.seed = int(a.get("id", 1)) * 7919 + 5
	var f := Formes.new()
	var hs := dessine(f, Transform3D(), a.quoi, a.l, a.h, a.get("theme", "prairie"), r)
	_bequilles(f, a.l, hs)
	add_child(f.noeud())
	const N := 6
	for k in N:  # La boîte de choc suit à peu près la silhouette.
		var h: float = hs[roundi((k + 0.5) / N * (hs.size() - 1))]
		var s := BoxShape3D.new()
		s.size = Vector3(a.l / N, h - SOUS, 1.0)
		var c := CollisionShape3D.new()
		c.shape = s
		c.position = Vector3(((k + 0.5) / N - 0.5) * a.l, (h + SOUS) * 0.5, -EPAIS * 0.5)
		add_child(c)


## Le sol le plus bas sous toute sa longueur : il ne flotte jamais.
static func pied(m: Monde, x: float, z: float, rot: float, l: float) -> float:
	var y := INF
	for k in 7:
		var u := (k / 6.0 - 0.5) * l
		y = minf(y, m.hauteur(clampf(x + cos(rot) * u, Sol.X0 if m.pourtour == null else Relief.X0, Plaine.X1), z - sin(rot) * u))
	return y


## Ajoute une silhouette à `f`, et rend la hauteur de son bord, de gauche à droite.
static func dessine(f: Formes, t: Transform3D, genre: String, large: float, haut: float, theme: String, r: RandomNumberGenerator) -> PackedFloat32Array:
	var p: Dictionary = PEINTURES[theme]
	match genre:
		"cime": return _ruban(f, t, large, _cimes(haut, r), func(i: int) -> float: return haut * (0.66 + 0.05 * float(i % 2)), p.cime[r.randi() % p.cime.size()], p.neige)
		"colline":
			var hs := _collines(haut, r)
			var vert: Color = p.colline[r.randi() % p.colline.size()]
			return _ruban(f, t, large, hs, func(i: int) -> float: return hs[i] * 0.55, vert.darkened(0.16), vert)
		"sapins": return _sapins(f, t, large, haut, theme, r)
		"immeubles": return _immeubles(f, t, large, haut, r)
	return _paroi(f, t, large, haut)


# --- Les outils -----------------------------------------------------------------------

static func _quad(f: Formes, t: Transform3D, a: Vector3, b: Vector3, c: Vector3, d: Vector3, coul: Color) -> void:
	f.triangle(t * a, t * b, t * c, coul)
	f.triangle(t * a, t * c, t * d, coul)


## Un rectangle peint, à peine devant le carton.
static func _peint(f: Formes, t: Transform3D, x0: float, x1: float, y0: float, y1: float, coul: Color, z := 0.03) -> void:
	_quad(f, t, Vector3(x0, y0, z), Vector3(x0, y1, z), Vector3(x1, y1, z), Vector3(x1, y0, z), coul)


## Une tranche entre x0 et x1 : la peinture devant, le carton brut dessus et derrière.
static func _tranche(f: Formes, t: Transform3D, x0: float, x1: float, h0: float, h1: float, coul: Color) -> void:
	_quad(f, t, Vector3(x0, SOUS, 0), Vector3(x0, h0, 0), Vector3(x1, h1, 0), Vector3(x1, SOUS, 0), coul)
	_dos(f, t, x0, x1, h0, h1)


static func _dos(f: Formes, t: Transform3D, x0: float, x1: float, h0: float, h1: float) -> void:
	_quad(f, t, Vector3(x0, h0, 0), Vector3(x0, h0, -EPAIS), Vector3(x1, h1, -EPAIS), Vector3(x1, h1, 0), RUBAN)
	_quad(f, t, Vector3(x1, SOUS, -EPAIS), Vector3(x1, h1, -EPAIS), Vector3(x0, h0, -EPAIS), Vector3(x0, SOUS, -EPAIS), KRAFT)


## La tranche verticale, à gauche (-1) ou à droite (1), de y0 à y1.
static func _cote(f: Formes, t: Transform3D, x: float, y0: float, y1: float, s: float) -> void:
	if s < 0.0:
		_quad(f, t, Vector3(x, y0, -EPAIS), Vector3(x, y1, -EPAIS), Vector3(x, y1, 0), Vector3(x, y0, 0), RUBAN)
	else:
		_quad(f, t, Vector3(x, y0, 0), Vector3(x, y1, 0), Vector3(x, y1, -EPAIS), Vector3(x, y0, -EPAIS), RUBAN)


## Un profil continu en deux couleurs : `limite(i)` dit à quelle hauteur on passe de celle du bas à celle du haut.
static func _ruban(f: Formes, t: Transform3D, large: float, hs: PackedFloat32Array, limite: Callable, bas: Color, dessus: Color) -> PackedFloat32Array:
	var pas := hs.size() - 1
	for i in pas:
		var x0 := (float(i) / pas - 0.5) * large
		var x1 := (float(i + 1) / pas - 0.5) * large
		var h0 := hs[i]
		var h1 := hs[i + 1]
		var n0: float = minf(h0, limite.call(i))
		var n1: float = minf(h1, limite.call(i + 1))
		_quad(f, t, Vector3(x0, SOUS, 0), Vector3(x0, n0, 0), Vector3(x1, n1, 0), Vector3(x1, SOUS, 0), bas)
		if h0 > n0 + 0.01 or h1 > n1 + 0.01:
			_quad(f, t, Vector3(x0, n0, 0), Vector3(x0, h0, 0), Vector3(x1, h1, 0), Vector3(x1, n1, 0), dessus)
		_dos(f, t, x0, x1, h0, h1)
	_cote(f, t, -large * 0.5, SOUS, hs[0], -1.0)
	_cote(f, t, large * 0.5, SOUS, hs[-1], 1.0)
	return hs


## Des languettes pliées derrière, comme au dos d'un cadre.
static func _bequilles(f: Formes, large: float, hs: PackedFloat32Array) -> void:
	for u: float in ([0.25, 0.75] if large > 12.0 else [0.5]):
		var h := hs[roundi(u * (hs.size() - 1))] * 0.6
		var x := (u - 0.5) * large
		var a := Vector3(x, 0, -EPAIS)
		var b := Vector3(x, h, -EPAIS)
		var c := Vector3(x, 0, -EPAIS - minf(3.0, h * 0.4))
		var e := Vector3(0.14, 0, 0)
		f.triangle(a + e, c + e, b + e, KRAFT)
		f.triangle(a - e, b - e, c - e, KRAFT)
		_quad(f, Transform3D(), c + e, c - e, b - e, b + e, RUBAN)


# --- Les silhouettes --------------------------------------------------------------------

static func _bout(u: float) -> float:
	return pow(sin(PI * clampf(u, 0.04, 0.96)), 0.45)


static func _cimes(haut: float, r: RandomNumberGenerator) -> PackedFloat32Array:
	# Deux à quatre pics, jamais à la même place ni de la même taille, et des pentes qui finissent près du sol.
	var n := r.randi_range(2, 4)
	var grand := r.randi() % n
	var pics := []
	for k in n:
		pics.append([(k + 0.5 + r.randf_range(-0.25, 0.25)) / n, 1.0 if k == grand else r.randf_range(0.5, 0.86), r.randf_range(0.75, 1.25)])
	var hs := PackedFloat32Array()
	for i in 29:
		var u := i / 28.0
		var h := 0.3 + 0.05 * float(i % 3)
		for p: Array in pics:
			h = maxf(h, p[1] * (1.0 - absf(u - p[0]) * 2.6 * p[2]) - 0.03 * float(i % 2))
		hs.append(haut * h * minf(1.0, 0.1 + 5.5 * minf(u, 1.0 - u)))
	return hs


static func _collines(haut: float, r: RandomNumberGenerator) -> PackedFloat32Array:
	var phase := r.randf() * TAU
	var hs := PackedFloat32Array()
	for i in 27:
		var u := i / 26.0
		hs.append(haut * minf(1.0, 0.12 + sin(u * PI) * 1.3) * (0.72 + 0.2 * sin(u * (6.0 + phase * 0.8) + phase) + 0.08 * sin(u * 23.0 + phase * 2.0)))
	return hs


static func _sapins(f: Formes, t: Transform3D, large: float, haut: float, theme: String, r: RandomNumberGenerator) -> PackedFloat32Array:
	var n := maxi(2, roundi(large / (haut * 0.36)))
	var pas := large / n
	var verts: Array[Color] = [Color(0.22, 0.56, 0.42), Color(0.28, 0.64, 0.44), Color(0.2, 0.5, 0.4)]
	var bord := PackedFloat32Array()
	for k in n:
		var h := haut * r.randf_range(0.72, 1.0)
		var x := (k + 0.5) * pas - large * 0.5
		var coul := verts[k % 3]
		var bas := h * 0.24  # Une haie basse les relie.
		var droite := func(cote: float) -> Array:
			return [Vector2(cote * pas * 0.5, bas), Vector2(cote * pas * 0.22, h * 0.5), Vector2(cote * pas * 0.36, h * 0.5), Vector2(cote * pas * 0.13, h * 0.76), Vector2(cote * pas * 0.24, h * 0.76), Vector2(0, h)]
		var g: Array = droite.call(-1.0)
		var d: Array = droite.call(1.0)
		_tranche(f, t, x - pas * 0.5, x + pas * 0.5, bas, bas, coul.darkened(0.12))
		for i: int in [0, 2, 4]:  # Trois étages de branches.
			var a: Vector2 = g[i]
			var b: Vector2 = g[i + 1]
			var c: Vector2 = d[i + 1]
			var e: Vector2 = d[i]
			var v := func(q: Vector2, z: float) -> Vector3: return Vector3(x + q.x, q.y, z)
			_quad(f, t, v.call(a, 0.0), v.call(b, 0.0), v.call(c, 0.0), v.call(e, 0.0), coul if i != 4 or theme != "neige" else Color(0.96, 0.98, 1.0))
			_quad(f, t, v.call(e, -EPAIS), v.call(c, -EPAIS), v.call(b, -EPAIS), v.call(a, -EPAIS), KRAFT)
			_quad(f, t, v.call(a, -EPAIS), v.call(b, -EPAIS), v.call(b, 0.0), v.call(a, 0.0), RUBAN)
			_quad(f, t, v.call(e, 0.0), v.call(c, 0.0), v.call(c, -EPAIS), v.call(e, -EPAIS), RUBAN)
			_quad(f, t, v.call(a, 0.0), v.call(e, 0.0), v.call(e, -EPAIS), v.call(a, -EPAIS), KRAFT)
		bord.append_array([h * 0.5, h, h * 0.5])
	_cote(f, t, -large * 0.5, SOUS, haut * 0.17, -1.0)
	_cote(f, t, large * 0.5, SOUS, haut * 0.17, 1.0)
	return bord


static func _immeubles(f: Formes, t: Transform3D, large: float, haut: float, r: RandomNumberGenerator) -> PackedFloat32Array:
	var n := maxi(2, roundi(large / 5.0))
	var pas := large / n
	var murs: Array[Color] = [Color(0.62, 0.56, 0.86), Color(0.98, 0.72, 0.5), Color(0.55, 0.76, 0.95), Color(0.95, 0.6, 0.66), Color(0.98, 0.86, 0.6)]
	var de := r.randi() % murs.size()
	var bord := PackedFloat32Array()
	var avant := SOUS
	for k in n:
		var h := haut * r.randf_range(0.6, 1.0)
		var x0 := k * pas - large * 0.5
		var x1 := x0 + pas
		_tranche(f, t, x0, x1, h, h, murs[(de + k * 2) % murs.size()])
		if h > avant:
			_cote(f, t, x0, avant, h, -1.0)
		else:
			_cote(f, t, x0, h, avant, 1.0)
		_peint(f, t, x0, x1, h - minf(0.7, h * 0.1), h, ENCRE.lerp(murs[(de + k * 2) % murs.size()], 0.45))
		var etages := maxi(1, floori((h - 1.6) / 2.6))
		for e in etages:
			for c in 2:
				var x := x0 + pas * (0.18 + 0.4 * c)
				var y := 1.2 + e * 2.6
				_peint(f, t, x, x + pas * 0.24, y, y + 1.4, Color(1.0, 0.87, 0.42) if r.randf() < 0.45 else Color(0.36, 0.34, 0.56))
		bord.append_array([h, h])
		avant = h
	_cote(f, t, large * 0.5, SOUS, avant, 1.0)
	return bord


## Du carton brut : les cannelures, du scotch et une flèche « haut ».
static func _paroi(f: Formes, t: Transform3D, large: float, haut: float) -> PackedFloat32Array:
	var n := maxi(4, roundi(large / 0.9))
	for k in n:
		var x0 := (float(k) / n - 0.5) * large
		_tranche(f, t, x0, x0 + large / n, haut, haut, KRAFT.darkened(0.06 * (k % 2)))
	_cote(f, t, -large * 0.5, SOUS, haut, -1.0)
	_cote(f, t, large * 0.5, SOUS, haut, 1.0)
	_peint(f, t, -large * 0.5, large * 0.5, haut * 0.8, haut * 0.8 + minf(1.5, haut * 0.13), RUBAN)
	var s := minf(haut * 0.3, large * 0.2)
	for c: float in [-0.7, 0.7]:
		var x := large * 0.22 + c * s
		var y := haut * 0.22
		_peint(f, t, x - s * 0.14, x + s * 0.14, y, y + s * 0.8, ENCRE)
		f.triangle(t * Vector3(x - s * 0.42, y + s * 0.8, 0.03), t * Vector3(x, y + s * 1.4, 0.03), t * Vector3(x + s * 0.42, y + s * 0.8, 0.03), ENCRE)
	_peint(f, t, large * 0.22 - s * 1.2, large * 0.22 + s * 1.2, haut * 0.22 - s * 0.35, haut * 0.22 - s * 0.2, ENCRE)
	return PackedFloat32Array([haut, haut])
