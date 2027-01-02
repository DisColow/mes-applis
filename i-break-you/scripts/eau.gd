class_name Eau
extends Node3D
## Les rivières et les lacs. Chacun creuse son lit dans le relief, puis y pose sa surface.
## La surface suit la même grille que le sol : sa profondeur est juste au pixel près, et l'écume se pose sur la rive.
## La planche glisse dessus (voir planche.gd), Ibrek y nage et y plonge (voir nage.gd).

const SEC := -9999.0  ## Pas d'eau ici.
const PLAGE := 2.2  ## Largeur du sable, depuis la rive. Ses teintes sont dans ombrages/sol.gdshader.
const RAVIN := -2.7  ## Niveau de la rivière sous le pont de la plaine : son lit est creusé dans Sol.ravin().
const TRESOR := 30  ## Pièces au fond d'un lac.
const TRESOR_CASCADE := 60  ## Et derrière une cascade.
const RONDS := 44
const PAS := 2.5  ## Entre deux points d'une rivière.
const MAX_POINTS := 60
const COTES := {"rx": [4.0, 60.0], "rz": [4.0, 60.0], "l": [5.0, 40.0], "prof": [1.0, 8.0], "h": [8.0, 24.0], "monte": [-4.0, 4.0]}
## Celles que la 0.60 avait mises dans la grande carte. Elles sont parties dans la Vallée des cascades (cartes/zones/vallee.json) :
## ne reste ici que de quoi garder celles que l'éditeur avait déplacées (voir Carte.depuis).
const ANCIENNES := [
	{"quoi": "lac", "x": -43.0, "z": 5.0, "rx": 11.0, "rz": 7.5, "prof": 3.2},
	{"quoi": "lac", "x": 300.0, "z": -22.0, "rx": 33.0, "rz": 20.0, "prof": 7.0},
	{"quoi": "lac", "x": 277.0, "z": -270.0, "rx": 11.0, "rz": 10.0, "prof": 4.0},
	{"quoi": "riviere", "x": 277.0, "z": -268.0, "l": 14.0, "prof": 3.6,
		"pts": [0, 0, -14, 28, -18, 56, 0, 82, 2, 112, -9, 146, 6, 178, 28, 206, 24, 236]},
]

var monde: Monde
var corps: Array[Dictionary] = []  ## Les étendues d'eau : {quoi, x, z, rot, prof, cle, …}
var _grilles := {}  ## "sol" et "plaine" -> {x0, z0, pas, nx, nz, bloc, niv, flux, sable, rive}
var _noeuds := {}  ## [grille, morceau] -> MeshInstance3D
var _a_refaire: Array[Array] = []
var _decor: Array[Node3D] = []
var coffres: Array[Dictionary] = []  ## Un au fond de chaque lac : {cle, noeud, couvercle, bulles, ouvert}
var cascades: Array[Cascade] = []
var _ronds: Array[Dictionary] = []  ## Ceux qui s'élargissent à la surface : {p, r, t, duree}
var _mm_ronds := MultiMesh.new()
var _gerbes: Array[CPUParticles3D] = []
var _gerbe := 0
static var _mat: ShaderMaterial


static func cle(p: Dictionary) -> String:
	return Carte.cle(p.quoi, p.x, p.z)


static func materiau() -> ShaderMaterial:
	if _mat == null:
		_mat = ShaderMaterial.new()
		_mat.shader = load("res://ombrages/eau.gdshader")
		_mat.set_shader_parameter("taches", Formes.taches())
	return _mat


## Les étendues d'eau d'une carte. À appeler avant de donner la carte au sol.
func prend(plan: Carte) -> void:
	corps = []
	_grilles = {}
	for a in plan.ajoute:
		if a.genre == "eau":
			corps.append(a.duplicate(true))
	# Les lacs d'abord : une rivière s'accorde au niveau de ceux où elle naît et où elle finit.
	# Un bassin sous chaque cascade ; dans un lac, elle y tombe directement.
	var chutes := corps.filter(func(c: Dictionary) -> bool: return c.quoi == "cascade")
	var bassins: Array[Dictionary] = []
	for c: Dictionary in chutes:
		c.bassin = Cascade.bassin(c)
		bassins.append(c.bassin)
	corps = corps.filter(func(c: Dictionary) -> bool: return c.quoi == "lac") + bassins + corps.filter(func(c: Dictionary) -> bool: return c.quoi == "riviere") + chutes


func vide() -> bool:
	return _grilles.is_empty()


## Rien de mouillé sur ce sol-là ("sol" ou "plaine").
func sec(quoi: String) -> bool:
	return not _grilles.has(quoi)


# --- Le tracé ----------------------------------------------------------------------

## Le tracé d'une rivière, un point tous les 2,50 m.
static func trace(c: Dictionary) -> PackedVector2Array:
	var pts := []
	for k in range(0, c.pts.size() - 1, 2):
		pts.append(Vector2(c.x, c.z) + Vector2(c.pts[k], c.pts[k + 1]).rotated(-float(c.get("rot", 0.0))))
	return Plaine.spline(pts, false, PAS) if pts.size() > 1 else PackedVector2Array()


## À combien de mètres de la rive d'un lac, vers l'extérieur : négatif dans l'eau. La rive ondule un peu.
static func du_bord(c: Dictionary, p: Vector2) -> float:
	var q := (p - Vector2(c.x, c.z)).rotated(float(c.get("rot", 0.0))) / Vector2(c.rx, c.rz)
	var a := q.angle()
	var graine := float(c.rx) * 1.7 + float(c.rz)
	return (q.length() - _ondule(a, graine)) * minf(c.rx, c.rz)


static func _ondule(a: float, graine: float) -> float:
	return 1.0 + 0.09 * sin(a * 3.0 + graine) + 0.05 * sin(a * 5.0 + graine * 2.0)


## La rive d'un lac, en `n` points. `plus` : de combien on s'en écarte.
static func rive(c: Dictionary, n: int, plus := 0.0) -> PackedVector2Array:
	var l := PackedVector2Array()
	var graine := float(c.rx) * 1.7 + float(c.rz)
	for k in n:
		var a := k * TAU / n
		var u := Vector2.from_angle(a)
		l.append(Vector2(c.x, c.z) + (u * _ondule(a, graine) * Vector2(c.rx, c.rz) + u * plus).rotated(-float(c.get("rot", 0.0))))
	return l


## Ce point est-il entre ses rives ?
static func dedans(c: Dictionary, p: Vector2) -> bool:
	if c.quoi == "cascade":
		return Cascade.dans_la_roche(c, p) or du_bord(Cascade.bassin(c), p) < 0.0
	if c.quoi == "lac":
		return du_bord(c, p) < 0.0
	var pts := trace(c)
	for i in pts.size() - 1:
		if p.distance_to(Geometry2D.get_closest_point_to_segment(p, pts[i], pts[i + 1])) < float(c.l) * 0.5:
			return true
	return false


## Ses rives, en lignes à dessiner : une boucle pour un lac, deux bords pour une rivière.
static func contour(c: Dictionary) -> Array[PackedVector2Array]:
	if c.quoi == "cascade":
		var w := Cascade.demi_falaise(c.l)
		var q := PackedVector2Array()
		for p: Vector2 in [Vector2(-w, 0), Vector2(w, 0), Vector2(w, -Cascade.PROF), Vector2(-w, -Cascade.PROF), Vector2(-w, 0)]:
			for k in 4 if q.size() else 1:  # En petits bouts : le trait suit le relief.
				q.append((q[-1] if q.size() else p).lerp(p, 1.0 / (4 - k) if q.size() else 0.0))
		for k in q.size():
			q[k] = Vector2(c.x, c.z) + q[k].rotated(-float(c.get("rot", 0.0)))
		return [q, contour(Cascade.bassin(c))[0]]
	if c.quoi == "lac":
		var r := rive(c, 48)
		r.append(r[0])
		return [r]
	var pts := trace(c)
	var a := PackedVector2Array()
	var b := PackedVector2Array()
	for i in pts.size():
		var t := (pts[mini(i + 1, pts.size() - 1)] - pts[maxi(i - 1, 0)]).normalized().orthogonal() * float(c.l) * 0.5
		a.append(pts[i] + t)
		b.append(pts[i] - t)
	return [a, b]


## Une forme bleue à plat, pour l'éditeur : ce qu'on tient avant de le poser.
static func maquette(c: Dictionary) -> Node3D:
	if c.quoi == "cascade":
		return Cascade.new(c.l, c.h)
	var ici: Dictionary = c.merged({"x": 0.0, "z": 0.0, "rot": 0.0}, true)
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	var l := contour(ici)
	var large := contour(ici.merged({"rx": float(c.get("rx", 0.0)) + 1.2, "rz": float(c.get("rz", 0.0)) + 1.2, "l": float(c.get("l", 0.0)) + 2.4}, true))
	for passe: Array in [[large, Color(0.98, 0.86, 0.6, 0.9), 0.0], [l, Color(0.3, 0.72, 0.98, 0.9), 0.08]]:
		st.set_color(passe[1])
		var a: PackedVector2Array = passe[0][0]
		var b: PackedVector2Array = passe[0][1] if passe[0].size() > 1 else PackedVector2Array()
		for k in a.size() - 1:
			for q: Vector2 in ([a[k], a[k + 1], b[k], b[k], a[k + 1], b[k + 1]] if b.size() else [Vector2.ZERO, a[k], a[k + 1]]):
				st.add_vertex(Vector3(q.x, passe[2], q.y))
	var n := MeshInstance3D.new()
	n.mesh = st.commit()
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.vertex_color_use_as_albedo = true
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	n.material_override = mat
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return n


# --- Le lit ------------------------------------------------------------------------

## Creuse les lits dans une grille de relief, et note le niveau de l'eau à chacun de ses points. Renvoie le relief creusé.
func creuse(quoi: String, h: PackedFloat32Array, x0: float, z0: float, pas: float, nx: int, nz: int, bloc: int) -> PackedFloat32Array:
	var g := {"quoi": quoi, "x0": x0, "z0": z0, "pas": pas, "nx": nx, "nz": nz, "bloc": bloc, "niv": PackedFloat32Array(), "flux": {}, "sable": {}, "rive": {}}
	g.niv.resize(h.size())
	g.niv.fill(SEC)
	_grilles.erase(quoi)
	var plaine := quoi == "plaine"
	var berge := pas * 3.4 if plaine else 7.0
	var a_moi := func(p: Vector2) -> bool: return p.x > x0 if plaine else (p.x <= Plaine.X0 and p.x >= x0)
	var lit := func(p: Vector2) -> float: return _lit(h, g, p.x, p.y)
	var lacs := []
	var bord := {}  ## point -> [distance à la rive, niveau, profondeur, largeur du talus, courant]
	for c in corps:
		if c.quoi == "lac":
			if not a_moi.call(Vector2(c.x, c.z)):
				continue
			if c.get("bassin") == true:
				var dans := lacs.filter(func(l: Dictionary) -> bool: return du_bord(l, Vector2(c.x, c.z)) < 0.0)
				if dans.size():
					c.niveau = dans[0].niveau
					c.noye = true
					continue
			var tour := []
			for p in rive(c, 24, 2.0):
				tour.append(lit.call(p))
			tour.sort()
			c.niveau = float(tour[5]) - 0.4 + float(c.get("monte", 0.0))
			lacs.append(c)
			var r := maxf(c.rx, c.rz) * 1.15 + berge
			_autour(g, Vector2(c.x, c.z), r, func(k: int, p: Vector2) -> void:
				var s := du_bord(c, p)
				_ensable(g, k, s, c.niveau)
				if s < berge and (not bord.has(k) or s < bord[k][0]):
					bord[k] = [s, c.niveau, c.prof, minf(c.rx, c.rz) * 0.55, Vector2.ZERO])
			continue
		if c.quoi == "cascade":
			continue
		var pts := trace(c)
		if pts.size() < 2 or not Array(pts).any(a_moi):
			continue
		var bouts := [lit.call(pts[0]), lit.call(pts[-1])]
		for l: Dictionary in lacs:
			for k in 2:
				if du_bord(l, pts[-k]) < 0.0:
					bouts[k] = l.niveau
		if bouts[1] > bouts[0]:  # Elle descend toujours, même dessinée à l'envers.
			pts.reverse()
		var niv := _niveaux(pts, lit, lacs, c)
		for i in pts.size() - 1:
			var a := pts[i]
			var b := pts[i + 1]
			var demi := float(c.l) * 0.5 * (1.0 + 0.16 * sin(i * 0.31) + 0.08 * sin(i * 0.83))
			var vers := (b - a).normalized()
			var pente := clampf((niv[i] - niv[i + 1]) / maxf(a.distance_to(b), 0.1), 0.0, 1.0)
			_autour(g, (a + b) * 0.5, demi + berge + PAS, func(k: int, p: Vector2) -> void:
				var q := Geometry2D.get_closest_point_to_segment(p, a, b)
				var s := p.distance_to(q) - demi
				_ensable(g, k, s, niv[i])
				if s < berge and (not bord.has(k) or s < bord[k][0] and (bord[k][0] > 0.0 or bord[k][4] != Vector2.ZERO)):
					bord[k] = [s, lerpf(niv[i], niv[i + 1], a.distance_to(q) / maxf(a.distance_to(b), 0.1)), c.prof, minf(4.5, demi * 0.75), vers * (1.0 + 7.0 * pente)]
				elif bord.has(k) and s < -demi * 0.3 and bord[k][4] == Vector2.ZERO:  # L'embouchure : pas de marche dans le lit.
					bord[k][2] = maxf(bord[k][2], c.prof))
	var pente := 0.7 / pas  # Au bord, le sol suit la distance à la rive : l'eau s'arrête sur une courbe, pas sur les cases.
	for k: int in bord:
		var p := Vector2(x0 + (k % nx) * pas, z0 - (k / nx) * pas)
		if monde.fige_ici(p.x, p.y):
			continue
		var b: Array = bord[k]
		if b[0] < 0.0:
			h[k] = b[1] - minf(0.3, -b[0] * pente) - (b[2] - 0.3) * smoothstep(0.0, b[3], -b[0])
		else:
			h[k] = lerpf(b[1] + minf(0.55, b[0] * pente), h[k], smoothstep(pas * 0.4, berge, b[0]))
			if b[0] < pas * 1.6:  # Jamais de flaque derrière la rive.
				h[k] = maxf(h[k], b[1] + minf(0.3, b[0] * pente))
		if b[0] < pas * 1.5:
			g.niv[k] = b[1]
			if b[4] != Vector2.ZERO:
				g.flux[k] = b[4]
	for fois in 3:  # Le talus d'une seule coulée, sans marches d'une case à l'autre.
		var avant := h.duplicate()
		for k: int in bord:
			var d: float = bord[k][0]
			if d > pas * 0.6 and k >= nx and k < h.size() - nx and k % nx > 0 and k % nx < nx - 1 and not monde.fige_ici(x0 + (k % nx) * pas, z0 - (k / nx) * pas):
				var y := avant[k] * 0.4 + (avant[k - 1] + avant[k + 1] + avant[k - nx] + avant[k + nx]) * 0.15
				h[k] = maxf(y, bord[k][1] + minf(0.3, d * pente)) if d < pas * 1.6 else y
	for c in corps:
		if c.quoi == "cascade" and c.bassin.has("niveau"):
			c.niveau = c.bassin.niveau
			_adosse(c, g, h, bord)
	for c in corps:  # Après toutes les collines : celle d'à côté ne bouche pas la grotte.
		if c.quoi == "cascade" and c.bassin.has("niveau"):
			_assoit(c, g, h)
	if quoi == "sol" and monde.barrages and monde.zone == "monde":
		_autour(g, Vector2(58, Plaine.PASSAGE), 40.0, func(k: int, p: Vector2) -> void:
			if absf(p.x - 58.0) < 8.0 and absf(p.y - Plaine.PASSAGE) < 30.0:
				g.niv[k] = RAVIN
				_ensable(g, k, (h[k] - RAVIN - 0.7) * 2.0 + PLAGE, RAVIN)
				g.flux[k] = Vector2(0, 1))
	_grilles[quoi] = g
	return h


## Le poids du sable, d'après la distance à la rive : un demi pile au bord de la plage. `sable` ne garde que les points proches.
static func _ensable(g: Dictionary, k: int, s: float, niveau: float) -> void:
	var w := clampf(0.5 + (PLAGE - s) / (6.0 * float(g.pas)), 0.0, 1.0)
	if w > g.sable.get(k, 0.0):
		g.sable[k] = w
		g.rive[k] = niveau


## La montagne d'où sort une cascade : elle la prend dans ses bras, descend en pente douce derrière et sur les côtés,
## et s'écarte devant, autour du bassin. `bord` : ce que `creuse` sait de la rive la plus proche.
func _adosse(c: Dictionary, g: Dictionary, h: PackedFloat32Array, bord: Dictionary) -> void:
	var w := Cascade.demi_falaise(c.l)
	var haut := float(c.h)
	var loin := haut * 1.15 + 9.0
	var b := FastNoiseLite.new()
	b.seed = 5
	b.frequency = 0.035
	b.fractal_octaves = 3
	var peint: Dictionary = monde.plan.peinture[g.quoi]
	var reste := func(k: int, p: Vector2) -> float:  # La montagne s'arrête au bord des chemins.
		var d := Plaine.loin_des_routes(p.x, p.y) if g.quoi == "plaine" else 99.0
		for dj in range(-4, 5):
			for di in range(-4, 5):
				var n: int = peint.get(k + dj * int(g.nx) + di, -1)
				if n >= 0 and Carte.PEINTURES[n].c.a < 0.5:
					d = minf(d, Vector2(di, dj).length() * float(g.pas))
		return smoothstep(2.0, 8.5, d)
	_autour(g, Vector2(c.x, c.z), loin + Cascade.PROF + w, func(k: int, p: Vector2) -> void:
		if monde.fige_ici(p.x, p.y):
			return
		var q := Cascade.ici(c, p)
		var n := b.get_noise_2d(p.x, p.y)
		var rive: float = bord[k][0] if bord.has(k) else 99.0
		var dedans := absf(q.x) < w and q.y > -Cascade.PROF + 2.2
		if dedans and q.y < 0.0:  # Sous la roche de la cascade : juste assez bas pour qu'on ne le voie pas.
			if q.y < -2.9:  # Et juste assez haut, de part et d'autre du ruisseau, pour que l'herbe recouvre tout.
				h[k] = c.niveau + haut + (0.45 + 1.2 * absf(n) if absf(q.x) > float(c.l) * 0.5 + 1.2 else -1.2)
			return
		if rive < 1.0 or (dedans and q.y < 14.0):
			return
		var e := Vector2(maxf(absf(q.x) - w, 0.0), maxf(-Cascade.PROF - q.y, maxf(q.y, 0.0) * 1.5)).length()
		var t := clampf(1.0 - e / (loin * (1.0 + 0.6 * n)), 0.0, 1.0)
		var y := (haut + 2.0 + 9.0 * n * smoothstep(0.0, 8.0, e) + 5.0 * smoothstep(0.0, 9.0, -Cascade.PROF - q.y)) * (1.0 - pow(1.0 - t, 1.5))
		y *= smoothstep(0.8, 4.5 + 2.0 * n, rive) * float(reste.call(k, p))
		var marche := haut / 3.0  # En gradins, comme une vraie falaise.
		y = lerpf(y, marche * (floorf(y / marche) + smoothstep(0.45, 1.0, fposmod(y / marche, 1.0))), 0.6)
		h[k] = maxf(h[k], minf(float(c.niveau) + y, maxf(h[k], float(c.niveau)) + y)))


## Le sol sous une cascade : jamais plus haut que le plancher de sa grotte, jamais sous l'eau.
func _assoit(c: Dictionary, g: Dictionary, h: PackedFloat32Array) -> void:
	var a := Cascade.demi_grotte(c.l) + float(g.pas) * 1.45
	_autour(g, Vector2(c.x, c.z), 30.0, func(k: int, p: Vector2) -> void:
		var q := Cascade.ici(c, p)
		if monde.fige_ici(p.x, p.y) or absf(q.x) > a or q.y > Cascade.RIDEAU + float(g.pas) * 1.45 or q.y < -Cascade.GROTTE - float(g.pas) * 1.45:
			return
		if q.y < 0.4:
			h[k] = c.niveau + 0.12 if g.niv[k] != SEC else minf(h[k], c.niveau + 0.12)  # Au sec, on ne remonte pas la route voisine.
		elif h[k] > c.niveau:
			h[k] = minf(h[k], c.niveau + 0.4))


## Le niveau de l'eau tout le long : il ne remonte jamais, et rejoint celui des lacs aux deux bouts.
func _niveaux(pts: PackedVector2Array, lit: Callable, lacs: Array, c: Dictionary) -> PackedFloat32Array:
	var niv := PackedFloat32Array()
	var fin := SEC
	for l: Dictionary in lacs:
		if du_bord(l, pts[-1]) < 0.0:
			fin = l.niveau
	for i in pts.size():
		var t := (pts[mini(i + 1, pts.size() - 1)] - pts[maxi(i - 1, 0)]).normalized().orthogonal() * float(c.l) * 0.5
		var y := minf(lit.call(pts[i]), minf(lit.call(pts[i] + t), lit.call(pts[i] - t))) - 0.6 + float(c.get("monte", 0.0))
		for l: Dictionary in lacs:
			if du_bord(l, pts[i]) < 1.0:
				y = l.niveau if i == 0 or l.niveau < niv[i - 1] else y
		niv.append(maxf(minf(y, niv[i - 1]) if i > 0 else y, fin))
	for i in range(niv.size() - 2, -1, -1):  # Pas de cascade : avant un lac, elle descend en pente douce.
		niv[i] = minf(niv[i], niv[i + 1] + 0.3)
	for passe in 6:
		var n := niv.duplicate()
		for i in range(1, niv.size() - 1):
			n[i] = (niv[i - 1] + 2.0 * niv[i] + niv[i + 1]) * 0.25
		niv = n
	return niv


static func _autour(g: Dictionary, centre: Vector2, r: float, quoi: Callable) -> void:
	for j in range(maxi(0, ceili((g.z0 - centre.y - r) / g.pas)), mini(g.nz - 1, floori((g.z0 - centre.y + r) / g.pas)) + 1):
		for i in range(maxi(0, ceili((centre.x - r - g.x0) / g.pas)), mini(g.nx - 1, floori((centre.x + r - g.x0) / g.pas)) + 1):
			quoi.call(j * g.nx + i, Vector2(g.x0 + i * g.pas, g.z0 - j * g.pas))


## La valeur d'une grille à un endroit, sur les mêmes triangles que le sol. SEC dès qu'un des trois coins l'est.
static func _lit(h: PackedFloat32Array, g: Dictionary, x: float, z: float) -> float:
	var i := clampf((x - g.x0) / g.pas, 0.0, g.nx - 1.001)
	var j := clampf((g.z0 - z) / g.pas, 0.0, g.nz - 1.001)
	var u := i - floorf(i)
	var v := j - floorf(j)
	var k: int = int(j) * int(g.nx) + int(i)
	var a := h[k]
	var c := h[k + g.nx + 1]
	var b := h[k + 1] if u > v else h[k + g.nx]
	if a == SEC or b == SEC or c == SEC:
		return SEC
	return a + (b - a) * u + (c - b) * v if u > v else a + (b - a) * v + (c - b) * u


# --- Ce qu'on lui demande -----------------------------------------------------------

## Le niveau de l'eau à cet endroit, ou SEC. Un trou dans la rive se remplit.
func surface(x: float, z: float) -> float:
	if _grilles.is_empty():
		return SEC
	var g: Dictionary = _grilles.get("plaine" if x > Plaine.X0 else "sol", {})
	if g.is_empty():
		return SEC
	var y := _lit(g.niv, g, x, z)
	return y if y != SEC and y > monde.hauteur(x, z) + 0.02 else SEC


## Les pieds dans l'eau, ou juste au bord : rien n'y pousse.
func mouille(x: float, z: float, marge := 1.5) -> bool:
	for c in corps:
		if c.quoi == "cascade" and Cascade.dans_la_roche(c, Vector2(x, z), marge):
			return true
	for d: Vector2 in [Vector2.ZERO, Vector2(marge, 0), Vector2(-marge, 0), Vector2(0, marge), Vector2(0, -marge)]:
		if surface(x + d.x, z + d.y) != SEC:
			return true
	return false


## Sur le sable de la rive ?
func plage(x: float, z: float) -> bool:
	var g: Dictionary = _grilles.get("plaine" if x > Plaine.X0 else "sol", {})
	if g.is_empty() or g.sable.is_empty():
		return false
	var i := clampf((x - g.x0) / g.pas, 0.0, g.nx - 1.001)
	var j := clampf((g.z0 - z) / g.pas, 0.0, g.nz - 1.001)
	var k: int = int(j) * int(g.nx) + int(i)
	var u := i - floorf(i)
	return lerpf(lerpf(g.sable.get(k, 0.0), g.sable.get(k + 1, 0.0), u), lerpf(g.sable.get(k + g.nx, 0.0), g.sable.get(k + g.nx + 1, 0.0), u), j - floorf(j)) > 0.47


## Combien d'eau au-dessus du fond.
func profondeur(x: float, z: float) -> float:
	var y := surface(x, z)
	return y - monde.hauteur(x, z) if y != SEC else 0.0


## Vers où l'eau pousse, en mètres par seconde.
func courant(x: float, z: float) -> Vector3:
	var g: Dictionary = _grilles.get("plaine" if x > Plaine.X0 else "sol", {})
	if g.is_empty():
		return Vector3.ZERO
	var k: int = clampi(roundi((g.z0 - z) / g.pas), 0, g.nz - 1) * int(g.nx) + clampi(roundi((x - g.x0) / g.pas), 0, g.nx - 1)
	var f: Vector2 = g.flux.get(k, Vector2.ZERO)
	return Vector3(f.x, 0, f.y)


## Le sol, ou la surface de l'eau si elle est au-dessus.
func dessus(x: float, z: float) -> float:
	return maxf(monde.hauteur(x, z), surface(x, z))


## Le sable en un point de grille : son poids (un demi au bord de la plage), et combien d'eau il a au-dessus de lui (négatif au sec).
func sable(quoi: String, k: int, y: float) -> Vector2:
	var g: Dictionary = _grilles.get(quoi, {})
	if g.is_empty() or not g.sable.has(k):
		return Vector2.ZERO
	return Vector2(g.sable[k], float(g.rive[k]) - y)


## Au bord de l'eau, loin de toute cascade : là, pas de falaise.
func berge(quoi: String, k: int, x: float, z: float) -> bool:
	if not _grilles.has(quoi) or not _grilles[quoi].sable.has(k):
		return false
	for c in corps:
		if c.quoi == "cascade" and Vector2(x - c.x, z - c.z).length() < float(c.h) * 1.15 + 14.0:
			return false
	return true


# --- La surface --------------------------------------------------------------------

## À appeler quand le sol est fini.
func construit() -> void:
	for quoi: String in _grilles:
		var g: Dictionary = _grilles[quoi]
		for b in ceili(float(g.nx - 1) / g.bloc) * ceili(float(g.nz - 1) / g.bloc):
			_refait_bloc(quoi, b)
	_decore()
	for c in cascades:
		c.queue_free()
	cascades = []
	for c in corps:
		if c.quoi == "cascade" and c.has("niveau"):
			var n := Cascade.new(c.l, c.h, int(absf(c.x) * 7.0 + absf(c.z)) + 1)
			n.monde = monde
			n.transform = Transform3D(Basis(Vector3.UP, float(c.rot)), Vector3(c.x, c.niveau, c.z))
			add_child(n)
			cascades.append(n)
			n.fiche = c
	_pose_coffres()


## Le sol vient de changer par là.
func refait_vers(quoi: String, x: float, z: float, r: float) -> void:
	var g: Dictionary = _grilles.get(quoi, {})
	if g.is_empty():
		return
	var n := ceili(float(g.nx - 1) / g.bloc)
	for bi in range(clampi(floori((x - r - g.x0) / g.pas / g.bloc), 0, n - 1), clampi(floori((x + r - g.x0) / g.pas / g.bloc), 0, n - 1) + 1):
		for bj in range(maxi(0, floori((g.z0 - z - r) / g.pas / g.bloc)), mini(ceili(float(g.nz - 1) / g.bloc) - 1, floori((g.z0 - z + r) / g.pas / g.bloc)) + 1):
			if not [quoi, bj * n + bi] in _a_refaire:
				_a_refaire.append([quoi, bj * n + bi])


func _physics_process(_dt: float) -> void:
	_suit_coffres()
	if not _a_refaire.is_empty():
		var q: Array = _a_refaire.pop_front()
		_refait_bloc(q[0], q[1])


func _refait_bloc(quoi: String, b: int) -> void:
	var m := _maille(quoi, b)
	var id := [quoi, b]
	if m == null:
		if _noeuds.has(id):
			_noeuds[id].queue_free()
			_noeuds.erase(id)
		return
	if not _noeuds.has(id):
		var n := MeshInstance3D.new()
		n.material_override = materiau()
		n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(n)
		_noeuds[id] = n
	_noeuds[id].mesh = m


func _maille(quoi: String, b: int) -> ArrayMesh:
	var g: Dictionary = _grilles[quoi]
	var n := ceili(float(g.nx - 1) / g.bloc)
	var niv: PackedFloat32Array = g.niv
	var h: PackedFloat32Array = monde.sol._hauteurs if quoi == "sol" else monde.plaine._sol
	var rang := {}
	var p := PackedVector3Array()
	var uv := PackedVector2Array()
	var uv2 := PackedVector2Array()
	var idx := PackedInt32Array()
	var nx: int = g.nx
	for j in range((b / n) * int(g.bloc), mini((b / n + 1) * int(g.bloc), int(g.nz) - 1)):
		for i in range((b % n) * int(g.bloc), mini((b % n + 1) * int(g.bloc), nx - 1)):
			var k := j * nx + i
			for t: Array in [[k, k + nx, k + nx + 1], [k, k + nx + 1, k + 1]]:
				if niv[t[0]] == SEC or niv[t[1]] == SEC or niv[t[2]] == SEC:
					continue
				if niv[t[0]] <= h[t[0]] and niv[t[1]] <= h[t[1]] and niv[t[2]] <= h[t[2]]:
					continue
				for q: int in t:
					if not rang.has(q):
						rang[q] = p.size()
						p.append(Vector3(g.x0 + (q % nx) * g.pas, niv[q], g.z0 - (q / nx) * g.pas))
						uv.append(Vector2(niv[q] - h[q], 0))
						uv2.append(g.flux.get(q, Vector2.ZERO))
					idx.append(rang[q])
	if idx.is_empty():
		return null
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = p
	a[Mesh.ARRAY_TEX_UV] = uv
	a[Mesh.ARRAY_TEX_UV2] = uv2
	a[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	return m


# --- Ce qui y vit ------------------------------------------------------------------

## Des roseaux sur les rives, des nénuphars dans les coins calmes, et des poissons qui tournent en rond.
func _decore() -> void:
	for n in _decor:
		n.queue_free()
	_decor = []
	if _grilles.is_empty():
		return
	var rng := RandomNumberGenerator.new()
	rng.seed = 77
	var roseaux: Array[Transform3D] = []
	var feuilles: Array[Transform3D] = []
	var poissons: Array[Transform3D] = []
	for c in corps:
		if c.quoi == "cascade" or c.get("noye", false):
			continue
		if c.quoi == "lac":
			var n := int((float(c.rx) + float(c.rz)) * 1.6)
			for p in rive(c, n, 0.0):
				if rng.randf() < 0.42:
					_plante(p, 5, 1.1, rng, roseaux)
			for k in int((float(c.rx) + float(c.rz)) * 0.8):
				var p: Vector2 = rive(c, 32)[rng.randi() % 32].lerp(Vector2(c.x, c.z), rng.randf_range(0.12, 0.4))
				var y := surface(p.x, p.y)
				if y != SEC and profondeur(p.x, p.y) > 0.4:
					feuilles.append(Transform3D(Basis(Vector3.UP, rng.randf() * TAU).scaled(Vector3.ONE * rng.randf_range(0.7, 1.3)), Vector3(p.x, y + 0.02, p.y)))
			for k in int(float(c.rx) * 0.5) + 3:
				var p: Vector2 = Vector2(c.x, c.z) + Vector2.from_angle(rng.randf() * TAU) * minf(c.rx, c.rz) * rng.randf_range(0.0, 0.45)
				_poisson(p, rng, poissons)
		else:
			var pts := trace(c)
			for i in range(1, pts.size() - 1):
				var cote := (pts[i + 1] - pts[i - 1]).normalized().orthogonal()
				for s: float in [-1.0, 1.0]:
					if rng.randf() < 0.2:
						_plante(pts[i] + cote * s * float(c.l) * 0.5, 4, 1.0, rng, roseaux)
				if rng.randf() < 0.12:
					_poisson(pts[i], rng, poissons)
	for l: Array in [[roseaux, _maillage_roseau(), 90.0, false], [feuilles, _maillage_nenuphar(), 110.0, false], [poissons, _maillage_poisson(), 60.0, true]]:
		if l[0].is_empty():
			continue
		for morceau in _par_coin(l[0]):  # Par coin de carte : ce qui est loin ou derrière n'est pas dessiné.
			var mm := MultiMesh.new()
			mm.transform_format = MultiMesh.TRANSFORM_3D
			mm.use_colors = true
			mm.mesh = l[1]
			mm.instance_count = morceau.size()
			var centre := Vector3.ZERO
			for t: Transform3D in morceau:
				centre += t.origin / morceau.size()
			for i in morceau.size():
				var t: Transform3D = morceau[i]
				t.origin -= centre
				mm.set_instance_transform(i, t)
				mm.set_instance_color(i, Color.WHITE if not l[3] else [Color(1.0, 0.55, 0.2), Color(1.0, 0.85, 0.3), Color(0.95, 0.45, 0.55), Color(0.75, 0.9, 1.0)][i % 4])
			var n := MultiMeshInstance3D.new()
			n.multimesh = mm
			n.position = centre
			n.visibility_range_end = l[2]
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			if l[3]:
				var mat := ShaderMaterial.new()
				mat.shader = load("res://ombrages/poissons.gdshader")
				n.material_override = mat
				n.custom_aabb = AABB(Vector3(-45, -8, -45), Vector3(90, 16, 90))
			add_child(n)
			_decor.append(n)


func _par_coin(l: Array) -> Array:
	var d := {}
	for t: Transform3D in l:
		var c := Vector2i(floori(t.origin.x / 45.0), floori(t.origin.z / 45.0))
		if not d.has(c):
			d[c] = []
		d[c].append(t)
	return d.values()


func _plante(p: Vector2, combien: int, ecart: float, rng: RandomNumberGenerator, l: Array[Transform3D]) -> void:
	for k in combien:
		var q := p + Vector2(rng.randf_range(-ecart, ecart), rng.randf_range(-ecart, ecart))
		var y := monde.hauteur(q.x, q.y)
		var eau_ := surface(q.x, q.y)
		var d := profondeur(q.x, q.y)
		if d > 0.9 or _sous_roche(q) or (eau_ == SEC and monde.hauteur(q.x, q.y) > _pres(q) + 0.7):
			continue
		l.append(Transform3D(Basis(Vector3.UP, rng.randf() * TAU) * Basis(Vector3.RIGHT, rng.randf_range(-0.12, 0.12)) * Basis.from_scale(Vector3.ONE * rng.randf_range(0.75, 1.25)), Vector3(q.x, y - 0.1, q.y)))


func _sous_roche(p: Vector2) -> bool:
	return corps.any(func(c: Dictionary) -> bool: return c.quoi == "cascade" and Cascade.dans_la_roche(c, p, 0.5))


func _pres(p: Vector2) -> float:
	var g: Dictionary = _grilles.get("plaine" if p.x > Plaine.X0 else "sol", {})
	return SEC if g.is_empty() else _lit(g.niv, g, p.x, p.y)


func _poisson(p: Vector2, rng: RandomNumberGenerator, l: Array[Transform3D]) -> void:
	var d := profondeur(p.x, p.y)
	if d > 1.6:
		l.append(Transform3D(Basis(Vector3.UP, rng.randf() * TAU).scaled(Vector3.ONE * rng.randf_range(0.8, 1.5)), Vector3(p.x, surface(p.x, p.y) - rng.randf_range(0.9, maxf(1.0, d - 0.6)), p.y)))


static func _maillage_roseau() -> ArrayMesh:
	var f := Formes.new()
	for k in 3:
		var a := k * TAU / 3
		var p := Vector3(cos(a), 0, sin(a)) * 0.13
		var h := 1.5 + 0.28 * k
		f.cylindre(0.05, 0.03, h, p + Vector3.UP * h * 0.5, Color(0.45, 0.78, 0.32), Vector3(0.09 * cos(a), 0, 0.09 * sin(a)), 4)
		if k != 1:
			f.cylindre(0.075, 0.075, 0.38, p * 1.4 + Vector3.UP * (h - 0.05), Color(0.72, 0.42, 0.22), Vector3(0.09 * cos(a), 0, 0.09 * sin(a)), 6)
	return f.maillage(false)


static func _maillage_nenuphar() -> ArrayMesh:
	var f := Formes.new()
	for k in 9:  # Une part de tarte en moins.
		var a := 0.35 + k * (TAU - 0.7) / 9
		var b := 0.35 + (k + 1) * (TAU - 0.7) / 9
		f.triangle(Vector3.ZERO, Vector3(cos(b), 0.05, sin(b)) * 0.62, Vector3(cos(a), 0.05, sin(a)) * 0.62, Color(0.3, 0.72, 0.36).lightened(0.08 * (k % 2)))
	for k in 6:
		var a := k * TAU / 6
		f.boule(Vector3(0.09, 0.05, 0.16), Vector3(-0.2 + 0.13 * sin(a), 0.13, 0.13 * cos(a)), Color(1.0, 0.75, 0.88), 5, 3)
	f.boule(Vector3.ONE * 0.08, Vector3(-0.2, 0.17, 0), Color(1.0, 0.85, 0.3), 6, 3)
	return f.maillage(false)


## La tête vers -Z. La queue est au bout : c'est elle qui bat (voir ombrages/poissons.gdshader).
static func _maillage_poisson() -> ArrayMesh:
	var f := Formes.new()
	f.boule(Vector3(0.13, 0.2, 0.36), Vector3.ZERO, Color.WHITE, 7, 5)
	f.triangle(Vector3(0, 0, 0.28), Vector3(0, 0.24, 0.62), Vector3(0, -0.24, 0.62), Color(0.85, 0.85, 0.85))
	f.triangle(Vector3(0, 0.16, -0.05), Vector3(0, 0.34, 0.14), Vector3(0, 0.12, 0.2), Color(0.85, 0.85, 0.85))
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3.ONE * 0.05, Vector3(0.1 * s, 0.05, -0.22), Color(0.1, 0.08, 0.15), 5, 3)
	return f.maillage(false)


# --- Ce qu'on y fait ---------------------------------------------------------------

func _ready() -> void:
	var q := PlaneMesh.new()
	q.size = Vector2(2, 2)
	_mm_ronds.transform_format = MultiMesh.TRANSFORM_3D
	_mm_ronds.use_colors = true
	_mm_ronds.mesh = q
	_mm_ronds.instance_count = RONDS
	_mm_ronds.visible_instance_count = 0
	var n := MultiMeshInstance3D.new()
	n.multimesh = _mm_ronds
	var mat := ShaderMaterial.new()
	mat.shader = load("res://ombrages/rond.gdshader")
	mat.render_priority = 1  # Par-dessus la surface.
	n.material_override = mat
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-1000, -50, -1000), Vector3(3000, 500, 3000))
	add_child(n)
	for k in 3:
		_gerbes.append(_fait_gerbe())


func _fait_gerbe() -> CPUParticles3D:
	var p := CPUParticles3D.new()
	var g := SphereMesh.new()
	g.radius = 0.16
	g.height = 0.4
	g.radial_segments = 6
	g.rings = 3
	p.mesh = g
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.vertex_color_use_as_albedo = true
	p.material_override = mat
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.emitting = false
	p.one_shot = true
	p.explosiveness = 0.95
	p.amount = 34
	p.lifetime = 0.95
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	p.emission_ring_axis = Vector3.UP
	p.emission_ring_height = 0.1
	p.direction = Vector3.UP
	p.spread = 26.0
	p.gravity = Vector3(0, -20, 0)
	var courbe := Curve.new()
	courbe.add_point(Vector2(0, 1))
	courbe.add_point(Vector2(0.6, 0.8))
	courbe.add_point(Vector2(1, 0))
	p.scale_amount_curve = courbe
	var teintes := Gradient.new()
	teintes.offsets = PackedFloat32Array([0.0, 0.5, 1.0])
	teintes.colors = PackedColorArray([Color(1, 1, 1), Color(0.75, 0.95, 1.0), Color(0.5, 0.85, 1.0)])
	p.color_initial_ramp = teintes
	add_child(p)
	return p


## Un rond qui s'élargit à la surface.
func rond(p: Vector3, y: float, r: float) -> void:
	if _ronds.size() >= RONDS:
		_ronds.pop_front()
	_ronds.append({"p": Vector3(p.x, y + 0.03, p.z), "r": r, "t": 0.0, "duree": 0.7 + 0.12 * r})


## Quelque chose tombe à l'eau. `p` est à la surface ; `force` : 1 pour un homme qui saute d'un mètre ou deux.
func plouf(p: Vector3, force: float, mot := "") -> void:
	if _gerbes.is_empty():
		return
	var g := _gerbes[_gerbe]
	_gerbe = (_gerbe + 1) % _gerbes.size()
	g.position = p + Vector3.UP * 0.1
	g.emission_ring_radius = 0.35 + 0.55 * force
	g.emission_ring_inner_radius = 0.2 + 0.3 * force
	g.initial_velocity_min = 3.0 + 3.0 * force
	g.initial_velocity_max = 5.0 + 6.5 * force
	g.scale_amount_min = 0.5 + 0.3 * force
	g.scale_amount_max = 1.0 + 0.9 * force
	g.restart()
	for k in 2 + int(force > 0.6):
		rond(p, p.y, (1.6 + 2.4 * force) * (1.0 - 0.28 * k))
	Jeu.son("plouf", clampf(-9.0 + 7.0 * force, -12.0, 5.0), clampf(1.35 - 0.3 * force, 0.5, 1.4))
	if mot != "":
		monde.destruction.texte(p + Vector3.UP * (2.0 + force), mot, Color(0.55, 0.9, 1.0), 1.0 + 0.35 * force)


func _process(dt: float) -> void:
	for k in range(_ronds.size() - 1, -1, -1):
		_ronds[k].t += dt
		if _ronds[k].t > _ronds[k].duree:
			_ronds.remove_at(k)
	_mm_ronds.visible_instance_count = _ronds.size()
	for k in _ronds.size():
		var o: Dictionary = _ronds[k]
		var a: float = o.t / o.duree
		_mm_ronds.set_instance_transform(k, Transform3D(Basis.from_scale(Vector3.ONE * float(o.r) * (0.25 + 0.75 * ease(a, 0.45))), o.p))
		_mm_ronds.set_instance_color(k, Color(1, 1, 1, 1.0 - a))


# --- Les trésors ----------------------------------------------------------------------

func _pose_coffres() -> void:
	var ouverts := coffres.filter(func(c: Dictionary) -> bool: return c.ouvert).map(func(c: Dictionary) -> String: return c.cle)
	for c in coffres:
		if not c.has("cascade"):  # Celui d'une cascade part avec elle.
			c.noeud.queue_free()
	coffres = []
	for c in corps:
		if c.quoi != "lac" or c.has("bassin") or profondeur(c.x, c.z) < 1.5:
			continue
		var n := Node3D.new()
		n.position = Vector3(c.x, monde.hauteur(c.x, c.z) - 0.08, c.z)
		n.rotation = Vector3(0.09, 0.7, -0.07)
		var caisse := _boite_coffre(false).noeud()
		var dessus_ := _boite_coffre(true).noeud()
		dessus_.position = Vector3(0, 0.62, 0.42)
		n.add_child(caisse)
		n.add_child(dessus_)
		n.scale = Vector3.ONE * 1.35
		var b := _colonne(float(c.niveau) - n.position.y)
		n.add_child(b)
		add_child(n)
		coffres.append({"cle": cle(c), "noeud": n, "couvercle": dessus_, "bulles": b, "ouvert": false})
	for k in cascades:
		coffres.append({"cle": cle(k.fiche), "noeud": k.coffre, "couvercle": k.couvercle, "bulles": k.eclats, "ouvert": false, "cascade": k, "muscle": int(k.fiche.get("muscle", 0))})
	charge(ouverts)


static func _boite_coffre(couvercle: bool) -> Formes:
	var bois := Color(0.72, 0.42, 0.22)
	var or_ := Color(1.0, 0.78, 0.26)
	var f := Formes.new()
	if couvercle:  # Il tourne autour de son bord arrière.
		f.boite(Vector3(1.36, 0.26, 0.86), Vector3(0, 0.13, -0.42), bois)
		f.boite(Vector3(1.1, 0.14, 0.7), Vector3(0, 0.32, -0.42), bois.lightened(0.08))
		for x: float in [-0.5, 0.5]:
			f.boite(Vector3(0.14, 0.32, 0.92), Vector3(x, 0.16, -0.42), or_)
		f.boite(Vector3(0.3, 0.34, 0.1), Vector3(0, 0.0, -0.88), or_)
		return f
	f.boite(Vector3(1.3, 0.62, 0.8), Vector3(0, 0.31, 0), bois.darkened(0.08))
	f.boite(Vector3(1.12, 0.1, 0.62), Vector3(0, 0.6, 0), or_)  # Ce qui brille dedans.
	for x: float in [-0.5, 0.5]:
		f.boite(Vector3(0.14, 0.64, 0.86), Vector3(x, 0.31, 0), or_)
	return f


## Un filet de bulles, du coffre à la surface : de la rive, on devine qu'il y a quelque chose.
static func _colonne(haut: float) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	var b := SphereMesh.new()
	b.radius = 0.09
	b.height = 0.18
	b.radial_segments = 7
	b.rings = 4
	p.mesh = b
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.albedo_color = Color(1.0, 0.95, 0.7)
	p.material_override = mat
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.visibility_range_end = 70.0
	p.amount = 12
	p.lifetime = maxf(1.0, haut / 1.35 / 1.8)
	p.position = Vector3(0, 0.6, 0)
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.emission_sphere_radius = 0.3
	p.direction = Vector3.UP
	p.spread = 4.0
	p.gravity = Vector3.ZERO
	p.initial_velocity_min = 1.6
	p.initial_velocity_max = 1.8
	p.scale_amount_min = 0.5
	p.scale_amount_max = 1.5
	return p


func _suit_coffres() -> void:
	if monde == null or not monde.en_jeu or monde.heros.fige or monde.butin.ferme:
		return
	var h := monde.heros
	for c in coffres:
		var sec: bool = c.has("cascade")
		if c.ouvert or not (sec or h.nage.plonge) or h.position.distance_to(c.noeud.global_position) > (3.2 if sec else 2.6):
			continue
		c.ouvert = true
		_souleve(c, true)
		var ou: Vector3 = c.noeud.global_position
		monde.butin.lache(Butin.Q.PIECE, ou + Vector3.UP * 0.6, TRESOR_CASCADE if sec else TRESOR)
		if c.get("muscle", 0) > 0:
			h.carrure.points += int(c.muscle)
			monde.defi_annonce.emit("TRÉSOR CACHÉ !", "+%d pièces, et %d point de muscle" % [TRESOR_CASCADE, c.muscle])
		else:
			monde.destruction.texte(ou + Vector3.UP * 2.6, (["DERRIÈRE LA CASCADE !", "BIEN CACHÉ !", "LE MAGOT !"] if sec else ["TRÉSOR !", "LE BUTIN DES CARPES !", "JACKPOT MOUILLÉ !"]).pick_random(), Color(1.0, 0.85, 0.3), 1.5)
		Jeu.son("niveau", -4.0, 1.2)
		Jeu.vibre(80)
		monde.sauvegarde.demande()


func _souleve(c: Dictionary, anime: bool) -> void:
	c.bulles.emitting = false
	if c.has("cascade"):
		c.cascade.eteint()
	if anime:
		c.noeud.create_tween().tween_property(c.couvercle, "rotation:x", 1.9, 0.6).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	else:
		c.couvercle.rotation.x = 1.9


func sauve() -> Array:
	return coffres.filter(func(c: Dictionary) -> bool: return c.ouvert).map(func(c: Dictionary) -> String: return c.cle)


func charge(ouverts: Array) -> void:
	for c in coffres:
		if c.cle in ouverts:
			c.ouvert = true
			_souleve(c, false)
