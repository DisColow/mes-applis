class_name Bombes
extends Node3D
## Les grosses bombes rangées en hauteur. On les ramasse en les touchant, on les lance d'où l'on veut.
## Si ce qui les porte disparaît, elles tombent et explosent en bas.

const MAX := 3
const RAYON := 9.5
const DEGATS := 90.0  ## Assez pour l'acier, dans tout le rayon.
const RETOUR := 45.0  ## Une nouvelle bombe arrive, si la place existe encore.
const GRAVITE := 22.0

var monde: Monde
var stock := 0
var vise := false  ## Le bouton est tenu : le point de chute s'affiche.
var places: Array[Dictionary] = []
var _vol: Array[Dictionary] = []
var _temps := 0.0

static var _maillage: ArrayMesh


static func maillage() -> ArrayMesh:
	if _maillage == null:
		var noir := Color(0.16, 0.14, 0.24)
		_maillage = Formes.new().lisse().boule(Vector3.ONE * 0.62, Vector3.ZERO, noir, 10, 6) \
			.boule(Vector3(0.16, 0.2, 0.1), Vector3(-0.28, 0.3, -0.42), Color(0.75, 0.78, 0.95), 6, 3) \
			.cylindre(0.2, 0.2, 0.2, Vector3(0, 0.64, 0), Color(0.6, 0.6, 0.68), Vector3.ZERO, 8) \
			.cylindre(0.05, 0.05, 0.4, Vector3(0.08, 0.88, 0), Color(0.9, 0.8, 0.6), Vector3(0, 0, -0.4), 5) \
			.boule(Vector3.ONE * 0.13, Vector3(0.17, 1.08, 0), Color(1.0, 0.72, 0.15), 6, 3).maillage()
	return _maillage


func _noeud(p: Vector3) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	n.mesh = maillage()
	n.position = p
	add_child(n)
	return n


## p : la surface où elle est posée.
func pose(p: Vector3, sur_roche := false) -> void:
	places.append({"roche": sur_roche, "pos": p + Vector3.UP * 0.75, "noeud": _noeud(p + Vector3.UP * 0.75), "attente": 0.0})


func _porte(p: Vector3) -> bool:
	p += Vector3(0.35, 0, 0.35)  # Pas pile entre deux blocs.
	var q := PhysicsRayQueryParameters3D.create(p, p + Vector3.DOWN * 1.7, 2 | Structure.COUCHE)
	return not get_world_3d().direct_space_state.intersect_ray(q).is_empty()


func _physics_process(dt: float) -> void:
	_temps += dt  # Au tout début d'un monde, les bâtiments n'ont pas encore de corps : aucune bombe n'aurait de support.
	var h := monde.heros
	var images := Engine.get_physics_frames()
	for k in range(places.size() - 1, -1, -1):
		var l := places[k]
		var n: MeshInstance3D = l.noeud
		if n == null:
			l.attente -= dt
			if l.attente <= 0.0:
				if l.roche or _porte(l.pos):
					l.noeud = _noeud(l.pos)
					l.noeud.create_tween().tween_property(l.noeud, "scale", Vector3.ONE, 0.5).from(Vector3.ONE * 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
				else:
					places.remove_at(k)
			continue
		n.rotation.y += dt * 1.5
		n.position.y = l.pos.y + 0.12 * sin(_temps * 3.0 + k)
		if stock < MAX and not h.fige and (h.position + Vector3.UP * 0.9).distance_to(l.pos) < 1.9:
			_ramasse(l)
		elif _temps > 0.25 and (images + k) % 12 == 0 and not l.roche and not _porte(l.pos):
			places.remove_at(k)
			_vol.append({"noeud": n, "vit": Vector3.UP * 2.0, "cle": "bombe%d" % n.get_instance_id()})
	for k in range(_vol.size() - 1, -1, -1):
		_avance(k, dt)
	if vise and stock > 0:
		monde.zones.disque("visee_bombe", _chute(_main(), _elan()), RAYON, Zones.HEROS, 0.5 + 0.5 * sin(_temps * 9.0))


func _ramasse(l: Dictionary) -> void:
	var n: MeshInstance3D = l.noeud
	l.noeud = null
	l.attente = RETOUR
	stock += 1
	var tw := n.create_tween()
	tw.tween_property(n, "scale", Vector3.ONE * 0.05, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	tw.tween_callback(n.queue_free)
	Jeu.son("pret", 0.0, 0.7)
	Jeu.vibre(40)
	monde.destruction.texte(l.pos + Vector3.UP, "MIAM !", Color(1, 0.85, 0.3), 1.2)
	monde.message.emit("Bombe ! Tiens le bouton pour viser." if stock < MAX else "Poches pleines : 3 bombes !")


func _main() -> Vector3:
	return monde.heros.position + Vector3.UP * 2.2 * Puissance.echelle(monde.niveau)


func _elan() -> Vector3:
	var h := monde.heros
	return h.avant() * 14.0 + Vector3(h.velocity.x, 0, h.velocity.z) * 0.5 + Vector3.UP * 7.5


func lance() -> bool:
	var h := monde.heros
	vise = false
	if stock <= 0 or h.fige or h.sieste > 0.0:
		return false
	stock -= 1
	var n := _noeud(_main())
	_vol.append({"noeud": n, "vit": _elan(), "cle": "bombe%d" % n.get_instance_id()})
	Jeu.son("vent", 0.0, 0.8)
	return true


## Là où elle touchera quelque chose, si rien ne bouge.
func _chute(p: Vector3, v: Vector3) -> Vector3:
	var espace := get_world_3d().direct_space_state
	for k in 50:
		v.y -= GRAVITE * 0.07
		var q := p + v * 0.07
		var r := espace.intersect_ray(PhysicsRayQueryParameters3D.create(p, q, 1 | 2))
		if not r.is_empty():
			return r.position
		p = q
	return p


func _avance(k: int, dt: float) -> void:
	var b := _vol[k]
	var n: MeshInstance3D = b.noeud
	b.vit.y -= GRAVITE * dt
	var vers: Vector3 = n.position + b.vit * dt
	var r := get_world_3d().direct_space_state.intersect_ray(PhysicsRayQueryParameters3D.create(n.position, vers + b.vit.normalized() * 0.5, 1 | 2))
	n.rotation.x += dt * 7.0
	monde.zones.disque(b.cle, _chute(n.position, b.vit), RAYON, Zones.DANGER, 0.7)
	n.position = vers
	if not r.is_empty() or vers.y < monde.sol_sous(vers):
		_vol.remove_at(k)
		n.queue_free()
		var ici: Vector3 = vers if r.is_empty() else r.position + r.normal * 0.5
		_saute(ici)


func _saute(ici: Vector3) -> void:
	monde.explosions.explose(ici, RAYON, DEGATS)


## Une explosion à côté d'une bombe posée la fait partir aussi.
func souffle(ici: Vector3, rayon: float) -> void:
	for k in range(places.size() - 1, -1, -1):
		var l := places[k]
		if l.noeud and l.pos.distance_to(ici) < rayon:
			var n: MeshInstance3D = l.noeud
			l.noeud = null
			l.attente = RETOUR
			_vol.append({"noeud": n, "vit": (l.pos - ici).normalized() * 5.0 + Vector3.UP * 9.0, "cle": "bombe%d" % n.get_instance_id()})


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	return {"stock": stock, "places": places.map(func(l: Dictionary) -> Array: return [l.pos, l.roche, l.noeud != null, l.attente])}


func charge(d: Dictionary) -> void:
	stock = d.stock
	for l in places:
		if l.noeud:
			l.noeud.queue_free()
	places.clear()
	for l: Array in d.places:
		pose(l[0] - Vector3.UP * 0.75, l[1])
		_vide(places[-1], l[2], l[3])


## Déjà ramassée : elle reviendra en son temps.
func _vide(l: Dictionary, la: bool, attente: float) -> void:
	if not la:
		l.noeud.queue_free()
		l.noeud = null
		l.attente = attente
