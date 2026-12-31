class_name Erosion
extends RefCounted
## Le relief sculpté par des règles, comme le font Gaea ou World Machine : des gouttes de pluie dévalent la pente, arrachent
## de la terre là où elles vont vite et la déposent là où elles ralentissent. Il en reste des vallées, des ravines et des
## crêtes. Sert au relief de la première région (relief.gd) et au pinceau « collines » de l'éditeur.

const INERTIE := 0.08
const CHARGE := 4.0  ## Ce qu'une goutte peut porter.
const PRISE := 0.32  ## Ce qu'elle arrache d'un coup.
const DEPOT := 0.28
const EVAPORE := 0.02
const VIE := 46  ## Pas avant de s'évaporer.


## Fait pleuvoir sur une grille de nx par nz, au pas de `pas` mètres. force : de 0 (la roche tient) à 1, point par point ; vide = 1 partout.
static func pluie(h: PackedFloat32Array, nx: int, nz: int, pas: float, gouttes: int, graine: int, force := PackedFloat32Array()) -> PackedFloat32Array:
	var r := RandomNumberGenerator.new()
	r.seed = graine
	var partout := force.is_empty()
	for g in gouttes:
		var x := r.randf() * (nx - 1.01)
		var z := r.randf() * (nz - 1.01)
		if not partout and force[int(z) * nx + int(x)] < 0.02:
			continue
		var dx := 0.0
		var dz := 0.0
		var vite := 1.0
		var eau := 1.0
		var porte := 0.0
		for v in VIE:
			var i := int(x)
			var j := int(z)
			var u := x - i
			var w := z - j
			var k := j * nx + i
			var a := h[k]
			var b := h[k + 1]
			var c := h[k + nx]
			var d := h[k + nx + 1]
			var gx := ((b - a) * (1.0 - w) + (d - c) * w) / pas
			var gz := ((c - a) * (1.0 - u) + (d - b) * u) / pas
			dx = dx * INERTIE - gx * (1.0 - INERTIE)
			dz = dz * INERTIE - gz * (1.0 - INERTIE)
			var l := sqrt(dx * dx + dz * dz)
			if l < 0.0001:
				break
			dx /= l
			dz /= l
			var avant := (a * (1.0 - u) + b * u) * (1.0 - w) + (c * (1.0 - u) + d * u) * w
			x += dx
			z += dz
			if x < 0.0 or z < 0.0 or x >= nx - 1 or z >= nz - 1:
				break
			var i2 := int(x)
			var j2 := int(z)
			var u2 := x - i2
			var w2 := z - j2
			var k2 := j2 * nx + i2
			var bas := ((h[k2] * (1.0 - u2) + h[k2 + 1] * u2) * (1.0 - w2) + (h[k2 + nx] * (1.0 - u2) + h[k2 + nx + 1] * u2) * w2) - avant
			var peut := maxf(-bas / pas, 0.02) * vite * eau * CHARGE
			var met := 0.0
			if porte > peut or bas > 0.0:
				met = minf(bas, porte) if bas > 0.0 else (porte - peut) * DEPOT
				porte -= met
			else:
				met = -minf((peut - porte) * PRISE, -bas)
				if not partout:
					met *= force[k]
				porte -= met
			if met < 0.0 and i > 0 and j > 0 and i < nx - 2 and j < nz - 2:  # Elle creuse large : des vallées, pas des griffures.
				met *= 0.5
				var bord := met * 0.125
				h[k - 1] += bord
				h[k + 2] += bord
				h[k + nx - 1] += bord
				h[k + nx + 2] += bord
				h[k - nx] += bord
				h[k - nx + 1] += bord
				h[k + 2 * nx] += bord
				h[k + 2 * nx + 1] += bord
			h[k] += met * (1.0 - u) * (1.0 - w)
			h[k + 1] += met * u * (1.0 - w)
			h[k + nx] += met * (1.0 - u) * w
			h[k + nx + 1] += met * u * w
			vite = sqrt(maxf(0.04, vite * vite - bas * 0.35))
			eau *= 1.0 - EVAPORE
	return h


## Les pentes trop raides s'éboulent : rien ne monte de plus de `talus` mètres par mètre.
static func eboule(h: PackedFloat32Array, nx: int, nz: int, pas: float, talus: float, fois: int) -> PackedFloat32Array:
	var maxi_ := talus * pas
	for f in fois:
		for j in range(1, nz - 1):
			for i in range(1, nx - 1):
				var k := j * nx + i
				for v: int in [1, nx]:
					var e := h[k] - h[k + v]
					if absf(e) > maxi_:
						var m := (absf(e) - maxi_) * 0.4 * signf(e)
						h[k] -= m
						h[k + v] += m
	return h


## Un coup de chiffon : arrondit ce qui est plus fin qu'une case ou deux.
static func adoucit(h: PackedFloat32Array, nx: int, nz: int, part: float, fois: int) -> PackedFloat32Array:
	for f in fois:
		var avant := h.duplicate()
		for j in range(1, nz - 1):
			for i in range(1, nx - 1):
				var k := j * nx + i
				h[k] = lerpf(avant[k], (avant[k - 1] + avant[k + 1] + avant[k - nx] + avant[k + nx]) * 0.25, part)
	return h


## Des collines toutes faites, pour l'éditeur : un carré de n par n points au pas `pas`, à zéro sur les bords, haut de `haut` mètres environ.
static func collines(n: int, pas: float, haut: float, graine: int) -> PackedFloat32Array:
	var b := FastNoiseLite.new()
	b.seed = graine
	b.frequency = 1.0 / maxf(n * pas * 0.55, 12.0)
	b.fractal_octaves = 4
	var h := PackedFloat32Array()
	h.resize(n * n)
	var bord := func(i: int, j: int) -> float:
		var d := Vector2(i - (n - 1) * 0.5, j - (n - 1) * 0.5).length() / ((n - 1) * 0.5)
		return smoothstep(1.0, 0.35, d)
	for j in n:
		for i in n:
			h[j * n + i] = maxf(0.0, 0.62 + b.get_noise_2d(i * pas, j * pas) * 1.1) * haut * float(bord.call(i, j))
	h = pluie(h, n, n, pas, n * n * 3, graine)
	h = adoucit(eboule(h, n, n, pas, 0.95, 4), n, n, 0.5, 1)
	for j in n:
		for i in n:
			h[j * n + i] = maxf(0.0, h[j * n + i]) * smoothstep(0.0, 0.2, float(bord.call(i, j)))
	return h
