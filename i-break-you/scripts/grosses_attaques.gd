class_name GrossesAttaques
extends Node3D
## Les grosses attaques de NORMA. Chacune s'annonce assez longtemps pour réagir :
##   CANON   une ligne rouge suit le héros, puis se fige et blanchit : un abri arrête l'obus ;
##   RAFALE  un cône rouge au sol, puis une pluie de balles : un abri tient quelques secondes ;
##   BOMBES  des cercles rouges au sol : là, il faut sortir du cercle, l'abri ne sert à rien.
## Elles se partagent un tour de rôle, pour ne jamais tomber toutes à la fois.

enum { CANON, RAFALE, BOMBES }
const ANNONCES := [2.1, 1.5, 1.9]
const FIGE := 0.5  ## Le canon ne vise plus pendant cette durée : on peut encore se jeter de côté.
const TIR_RAFALE := 2.4
const PORTEE := 26.0
const CRIS := [["Obus réglementaire !", "Reculez de 200 mètres !"], ["Rafale homologuée !", "Je vide le budget munitions !"], ["Livraison par le haut !", "Signez ici… et là… et là !"]]
const ROUGE := Color(1.0, 0.16, 0.12)

var monde: Monde
var en_cours: Array[Dictionary] = []
var bombes: Array[Dictionary] = []
var _repos := 2.0


## Toutes les formes au sol sont dessinées sans lumière et un peu transparentes.
static func _marque(m: Mesh) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.albedo_color = Color(ROUGE, 0.4)
	n.mesh = m
	n.material_override = mat
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return n


static func _disque(rayon: float) -> Mesh:
	var c := CylinderMesh.new()
	c.top_radius = rayon
	c.bottom_radius = rayon
	c.height = 0.04
	c.radial_segments = 24
	c.rings = 0
	return c


static func _eventail() -> Mesh:
	var f := Formes.new()
	for k in 6:
		var a := deg_to_rad(-9.0 + k * 3.0)
		var b := deg_to_rad(-6.0 + k * 3.0)
		f.triangle(Vector3.ZERO, Vector3(sin(a), 0, -cos(a)) * PORTEE, Vector3(sin(b), 0, -cos(b)) * PORTEE, Color.WHITE)
	return f.maillage()


## Plus le héros est fort, plus ça cogne : ses muscles l'aident, mais l'abri reste une bonne idée.
func force() -> float:
	return 1.0 + 0.38 * (Puissance.cran(monde.niveau) - 1.0)


## Renvoie faux si ce n'est pas le moment.
func demande(e: Ennemi) -> bool:
	if _repos > 0.0 or en_cours.size() >= (1 if Puissance.cran(monde.niveau) < 6.0 else 2):
		return false
	var genre: int = {Ennemi.Type.CHAR: CANON, Ennemi.Type.MITRAILLEUR: RAFALE, Ennemi.Type.ROQUETTE: BOMBES}[e.type]
	lance(e, genre)
	return true


func lance(e: Ennemi, genre: int) -> void:
	_repos = randf_range(2.6, 4.2)
	e.occupe = true
	var a := {"ennemi": e, "genre": genre, "t": 0.0, "tir": 0.0, "marque": null, "sens": _vers_heros(e)}
	if genre == CANON:
		var b := BoxMesh.new()
		b.size = Vector3.ONE
		a.marque = _marque(b)
		Jeu.son("alarme", -3.0, 1.2)
	elif genre == RAFALE:
		a.marque = _marque(_eventail())
		Jeu.son("toupie", 0.0, 1.5)
	else:
		Jeu.son("envol", -2.0, 0.6)
		var h := monde.heros
		var d := Vector3(h.velocity.x, 0, h.velocity.z) * 0.8
		var angle := randf() * TAU
		for k in 4:
			var o := Vector3.ZERO if k == 0 else Vector3(cos(angle + k * TAU / 3), 0, sin(angle + k * TAU / 3)) * 5.2
			bombarde(h.position + d + o, ANNONCES[BOMBES] + 0.22 * k)
	if a.marque:
		a.marque.visible = false
		add_child(a.marque)
	en_cours.append(a)
	e.dit(CRIS[genre].pick_random(), true)


func bombarde(p: Vector3, delai: float, rayon := 3.0) -> void:
	p.y = monde.hauteur(p.x, p.z)
	var cercle := _marque(_disque(rayon))
	var plein := _marque(_disque(rayon))
	var obus := MeshInstance3D.new()
	obus.mesh = Formes.new().boite(Vector3(1.0, 1.3, 0.35), Vector3.ZERO, Color(0.85, 0.2, 0.2)) \
		.boite(Vector3(1.05, 0.3, 0.37), Vector3(0, 0.2, 0), Color.WHITE).maillage()  # Un gros classeur.
	for n: MeshInstance3D in [cercle, plein, obus]:
		add_child(n)
		n.position = p + Vector3.UP * 0.12
	bombes.append({"p": p, "t": 0.0, "delai": delai, "rayon": rayon, "noeuds": [cercle, plein, obus]})


func _vers_heros(e: Ennemi) -> Vector3:
	return (monde.heros.position + Vector3.UP * monde.heros.hauteur_visee() - e.canon()).normalized()


func _physics_process(dt: float) -> void:
	_repos -= dt
	for k in range(en_cours.size() - 1, -1, -1):
		if not _avance(en_cours[k], dt):
			var a := en_cours[k]
			if is_instance_valid(a.ennemi):
				a.ennemi.occupe = false
			if a.marque:
				a.marque.queue_free()
			en_cours.remove_at(k)
	for k in range(bombes.size() - 1, -1, -1):
		var b := bombes[k]
		b.t += dt
		var part := clampf(b.t / b.delai, 0.0, 1.0)
		b.noeuds[1].scale = Vector3(part, 1, part)
		b.noeuds[1].position.y = b.p.y + 0.17
		b.noeuds[0].scale = Vector3.ONE * minf(1.0, b.t * 6.0)
		b.noeuds[2].position.y = b.p.y + 1.0 + (b.delai - b.t) * 32.0
		b.noeuds[2].rotation = Vector3(b.t * 5.0, b.t * 3.0, 0)
		if b.t >= b.delai:
			for n: Node in b.noeuds:
				n.queue_free()
			bombes.remove_at(k)
			monde.projectiles.explose(b.p + Vector3.UP * 0.4, b.rayon, 7.0, 32.0 * force(), true)


## Fait avancer une attaque ; renvoie faux quand elle est finie ou interrompue.
func _avance(a: Dictionary, dt: float) -> bool:
	if not is_instance_valid(a.ennemi):
		return false
	var e: Ennemi = a.ennemi
	var h := monde.heros
	if e.vole or not e.occupe or h.fige or h.sieste > 0.0:
		return false
	a.t += dt
	var annonce: float = ANNONCES[a.genre]
	var part: float = clampf(a.t / annonce, 0.0, 1.0)
	var vers := _vers_heros(e)
	match a.genre:
		CANON:
			if a.t < annonce - FIGE:
				a.sens = a.sens.slerp(vers, minf(1.0, dt * 7.0)).normalized()
			e.regarde(a.sens)
			var de := e.canon()
			var fin: Vector3 = de + a.sens * 60.0
			var r := get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(de, fin, 1 | 2 | 32))
			if not r.is_empty():  # La ligne s'arrête sur l'abri : on voit qu'on est protégé.
				fin = r.position
			var fige: bool = a.t >= annonce - FIGE
			var gros := lerpf(0.05, 0.2, part) * (1.7 if fige else 1.0)
			a.marque.visible = true
			a.marque.global_transform = Transform3D(Basis.looking_at(a.sens).scaled_local(Vector3(gros, gros, de.distance_to(fin))), (de + fin) * 0.5)
			a.marque.material_override.albedo_color = Color.WHITE if fige and int(a.t * 20.0) % 2 else Color(ROUGE, 0.35 + 0.5 * part)
			if a.t >= annonce:
				monde.projectiles.tire_obus(de, a.sens * 50.0, 58.0 * force())
				monde.destruction.poussiere(de, 1.6, Color(1, 0.7, 0.3))
				monde.secousse(e.position, 0.5)
				Jeu.son("boum", 0.0, 1.3)
				e.velocity -= a.sens * 9.0
				return false
		RAFALE:
			var plat := Vector3(vers.x, 0, vers.z).normalized()
			var sens := Vector3(a.sens.x, 0, a.sens.z).normalized()
			# Pendant le tir, il tourne lentement : en courant de côté, on lui échappe.
			var ecart := sens.signed_angle_to(plat, Vector3.UP)
			var vif := 5.0 if a.t < annonce else 0.45
			sens = sens.rotated(Vector3.UP, clampf(ecart, -vif * dt, vif * dt))
			a.sens = sens
			e.regarde(sens)
			a.marque.visible = true
			a.marque.position = Vector3(e.position.x, monde.hauteur(e.position.x, e.position.z) + 0.13, e.position.z)
			a.marque.rotation.y = atan2(-sens.x, -sens.z)
			a.marque.material_override.albedo_color = Color(ROUGE, (0.12 + 0.3 * part) if a.t < annonce else 0.36 + 0.1 * sin(a.t * 40.0))
			if a.t >= annonce:
				a.tir -= dt
				if a.tir <= 0.0:
					a.tir = 0.07
					var d := (sens + Vector3.UP * vers.y).normalized() + Vector3(randf_range(-1, 1), randf_range(-0.35, 0.35), randf_range(-1, 1)) * 0.1
					monde.projectiles.tire(e.canon(), d.normalized() * 38.0, false, 5.0 * force())
					Jeu.son("tir", -7.0, 0.8)
			return a.t < annonce + TIR_RAFALE
		BOMBES:
			e.regarde(vers)
			return a.t < annonce
	return true


func _exit_tree() -> void:
	en_cours.clear()
