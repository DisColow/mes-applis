class_name Prises
extends Node3D
## Tout ce qui s'attrape à la main : échelles, grilles, lianes sur un mur, et cordes pour se balancer.
## Les rebords, eux, n'ont rien à déclarer : grimpe.gd les trouve tout seul.

enum Type { ECHELLE, GRILLE, LIANE }
const GRAVITE := 24.0
const VITESSE_CORDE := 17.0

var monde: Monde
var prises: Array[Prise] = []
var cordes: Array[Corde] = []


## Un rectangle grimpable, plaqué contre un mur.
class Prise:
	var type := Type.ECHELLE
	var pied := Vector3.ZERO  ## Milieu du bas, sur le mur.
	var n := Vector3.RIGHT  ## Sort du mur.
	var droite := Vector3.FORWARD  ## Droite de celui qui regarde le mur.
	var larg := 1.0
	var haut := 5.0
	var rebord := true  ## On peut prendre pied en haut.


class Corde:
	var ancre := Vector3.ZERO
	var long := 10.0
	var dir := Vector3.DOWN
	var vit := Vector3.ZERO  ## Vitesse du bout.
	var tenue := false
	var noeud: MeshInstance3D

	func bout() -> Vector3:
		return ancre + dir * long

	## Pendule : un point à la distance r de l'ancre, poussé par a.
	func balance(dt: float, r: float, a: Vector3, frein: float) -> void:
		var v := vit * r / long
		v += (Vector3.DOWN * GRAVITE + a) * dt
		v -= dir * v.dot(dir)
		v = v.limit_length(VITESSE_CORDE) * exp(-frein * dt)
		var p := (dir * r + v * dt).normalized()
		if p.y > -0.26:  # Jamais plus haut que 75 degrés.
			p = Vector3(p.x, 0, p.z).normalized() * 0.9656 + Vector3.DOWN * 0.26
			v *= 0.6
		dir = p
		vit = (v - dir * v.dot(dir)) * long / r


func ajoute(type: Type, pied: Vector3, n: Vector3, larg: float, haut: float, rebord := true) -> Prise:
	var p := Prise.new()
	p.type = type
	p.pied = pied
	p.n = n
	p.droite = Vector3.UP.cross(n)
	p.larg = larg
	p.haut = haut
	p.rebord = rebord
	prises.append(p)
	var m := MeshInstance3D.new()
	m.mesh = _maillage(type, larg, haut)
	m.transform = Transform3D(Basis(p.droite, Vector3.UP, n), pied)
	add_child(m)
	return p


func _maillage(type: Type, larg: float, haut: float) -> ArrayMesh:
	var f := Formes.new()
	var l := larg * 0.5
	match type:
		Type.ECHELLE:
			var bois := Color(1.0, 0.78, 0.3)
			for x: float in [-l, l]:
				f.boite(Vector3(0.16, haut + 0.9, 0.16), Vector3(x, haut * 0.5 + 0.45, 0.16), bois)
			for k in int(haut / 0.5):
				f.boite(Vector3(larg, 0.13, 0.13), Vector3(0, 0.4 + k * 0.5, 0.18), bois.darkened(0.12 * (k % 2)))
		Type.GRILLE:
			var fer := Color(0.85, 0.93, 1.0)
			for x: float in [-l, 0.0, l]:
				f.cylindre(0.09, 0.09, haut + 0.4, Vector3(x, haut * 0.5 + 0.2, 0.2), fer.darkened(0.25), Vector3.ZERO, 6)
			for y: float in [0.1, haut + 0.1]:
				f.cylindre(0.08, 0.08, larg, Vector3(0, y, 0.2), fer.darkened(0.25), Vector3(0, 0, PI / 2), 6)
			var pas := 0.8
			for s: float in [-1.0, 1.0]:  # Les mailles, en losanges.
				for k in range(-int(larg / pas), int(haut / pas) + 1):
					var y0 := k * pas
					var de := maxf(0.0, -y0)
					var a := minf(larg, haut - y0)
					if a - de < 0.3:
						continue
					var x := (de + a) * 0.5 - l
					f.boite(Vector3(0.055, (a - de) * 1.4142, 0.055), Vector3(x * s, y0 + (de + a) * 0.5, 0.2), fer, Vector3(0, 0, -s * PI / 4))
		Type.LIANE:
			var vert := Color(0.5, 0.95, 0.35)
			var n := maxi(2, roundi(larg / 0.62))
			for k in n:
				var x := lerpf(-l + 0.15, l - 0.15, float(k) / (n - 1))
				var bas := 0.0 if k % 2 else 0.5 + 0.4 * sin(k * 2.1)
				var m := maxi(2, int((haut - bas) / 1.1))
				var h := (haut - bas) / m
				for j in m:
					var p := 0.16 if j % 2 else -0.16
					f.cylindre(0.085, 0.085, h * 1.06, Vector3(x, bas + (j + 0.5) * h, 0.16), vert.darkened(0.1 * (k % 3)), Vector3(0, 0, p), 5)
					if (j + k) % 2:
						f.boule(Vector3(0.3, 0.17, 0.1), Vector3(x + p, bas + (j + 0.4) * h, 0.26), Color(0.85, 1.0, 0.4), 6, 3)
			f.boule(Vector3(l + 0.2, 0.3, 0.35), Vector3(0, haut, 0.05), vert.darkened(0.15), 8, 4)
	return f.maillage()


func corde(ancre: Vector3, long: float) -> Corde:
	var c := Corde.new()
	c.ancre = ancre
	c.long = long
	c.noeud = MeshInstance3D.new()
	var f := Formes.new()
	var brin := Color(0.93, 0.74, 0.42)
	f.cylindre(0.085, 0.085, long, Vector3(0, -long * 0.5, 0), brin, Vector3.ZERO, 6)
	for k in 4:  # Des nœuds, et une grosse touffe au bout.
		f.boule(Vector3(0.19, 0.15, 0.19), Vector3(0, -long + 1.3 * k + 0.2, 0), brin.darkened(0.15), 6, 3)
	f.cylindre(0.24, 0.1, 0.5, Vector3(0, -long - 0.2, 0), Color(0.95, 0.35, 0.28), Vector3.ZERO, 6)
	f.cylindre(0.2, 0.2, 0.5, Vector3.ZERO, brin.darkened(0.25), Vector3(0, 0, PI / 2), 8)
	c.noeud.mesh = f.maillage()
	c.noeud.position = ancre
	add_child(c.noeud)
	cordes.append(c)
	return c


func _physics_process(dt: float) -> void:
	var t := Time.get_ticks_msec() * 0.001
	for k in cordes.size():
		var c := cordes[k]
		if not c.tenue:  # Un peu de vent, sinon elles ont l'air en fer.
			c.balance(dt, c.long, Vector3(sin(t * 0.9 + k), 0, cos(t * 0.7 + k * 2.0)) * 0.5, 0.7)
		var y := -c.dir
		var x := y.cross(Vector3.FORWARD).normalized()
		c.noeud.basis = Basis(x, y, x.cross(y))
