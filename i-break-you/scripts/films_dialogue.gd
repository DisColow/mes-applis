class_name FilmsDialogue
extends FilmsHistoire
## Les moments imagés des dialogues, joués pour de vrai dans le décor. Ils se passent dans la cour d'Odile (Debut).
## Pour en ajouter un : une recette nommée film_<image>, et "image": "<image>" sur ses répliques (repliques.gd). Elle reçoit
## leurs phrases, déjà découpées en sous-titres, et range tout derrière elle, qu'on l'ait regardée ou passée.

const TABLE := Vector2(-9.6, -5.6)  ## Devant l'atelier.
const HAUT := 0.98  ## Le dessus de la table.
const BOIS := Color(0.8, 0.5, 0.29)
const LAITON := Color(1.0, 0.76, 0.26)

var _cap_odile := 0.0
var _pieces: Array[Dictionary] = []  ## Ce qui vole : n, v (vitesse), w (rotation), bas (sa hauteur au repos), fin (sa pose au repos).
var _lent := 1.0  ## Le temps du choc : 0,1 au ralenti.
var _bras := 0.0  ## À quel point sa main droite obéit au film.
var _main := Vector3.ZERO  ## Où elle va, dans le repère du héros.


func recette(image: String, repliques: Array) -> Callable:
	var phrases := []
	for r: Dictionary in repliques:
		for p in decoupe(r.t):
			phrases.append([r.qui, p])
	return Callable(self, "film_" + image).bind(phrases)


## Une réplique de deux lignes devient plusieurs sous-titres, coupés entre les phrases.
static func decoupe(t: String) -> PackedStringArray:
	var x := RegEx.create_from_string("\\[/?[a-z][^\\]]*\\]").sub(t, "", true)
	var l := PackedStringArray()
	for bout in RegEx.create_from_string("[^.!?…]+[.!?…]+").search_all(x):
		var p := bout.get_string().strip_edges()
		if not l.is_empty() and l[-1].length() + p.length() < 34:
			l[-1] += " " + p
		else:
			l.append(p)
	return l if not l.is_empty() else PackedStringArray([x])


## Il veut remercier la table. Deux petites tapes. La troisième est de trop.
func film_table(c: Cinema, phrases: Array) -> void:
	_cap_odile = monde.odile.rotation.y
	if not c.passe:
		await _joue_table(c, phrases)
	_fin_table()


func _fin_table() -> void:
	var h := monde.heros
	var o := monde.odile
	_range()
	_pieces.clear()
	h.rend_au_jeu()
	h._prise.visible = false
	h.position = monde.au_sol(Debut.DEPART) + Vector3.UP * 0.1
	h.tourne_vers(Vector3.FORWARD)
	o._modele.rotation.x = 0.0
	monde._place_odile()
	o.rotation.y = _cap_odile
	Jeu.regle_sourdine(0.0)


func _joue_table(c: Cinema, phrases: Array) -> void:
	var h := monde.heros
	var a := h.automate
	var o := monde.odile
	var t := monde.au_sol(TABLE)
	h._prise.visible = false
	h.met_en_scene(_sol(t.x - 1.0, t.z + 0.15), -PI / 2, false)
	o.position = _sol(t.x - 0.15, t.z - 2.15)
	o.rotation.y = PI + 0.45
	var table := _pose_table(t)
	a.geste = _obeit
	a.humeur = 0.35
	_main = Vector3(0.5, 0.95, -0.2)
	_anime = _avance
	# Ils se parlent, chacun d'un côté.
	c.dis(phrases[0][0], phrases[0][1])
	await c.lis(3.4, Cinema.glisse(t + Vector3(5.0, 2.0, 0.6), t + Vector3(-0.6, 1.25, -0.5), t + Vector3(4.1, 1.75, 0.4), t + Vector3(-0.6, 1.25, -0.45)), 50.0)
	if c.passe:
		return
	# La main se lève, toute douce.
	_vers(Vector3(0.28, 2.2, -0.5), 1.0, 1.1)
	Jeu.son("ting", -8.0, 1.5)
	for k in range(1, phrases.size()):
		if phrases[k][0] == "ibrek":
			c.dis("ibrek", phrases[k][1])
			await c.lis(3.0, Cinema.glisse(t + Vector3(2.7, 1.18, -1.0), t + Vector3(-0.9, 1.65, 0.1), t + Vector3(2.3, 1.12, -0.7), t + Vector3(-0.9, 1.68, 0.12)), 50.0, 46.0, 1.0)
	if c.passe:
		return
	# Tap. Tap.
	Jeu.regle_sourdine(0.7)
	o._culbuto.pousse(1.2)
	var tape := func() -> void:
		for k in 2:
			_vers(Vector3(0.12, 1.2, -0.68), 1.0, 0.34)
			await c.attends(0.36)
			if c.passe:
				return
			Jeu.son("clic", 2.0, 0.55)
			_mot_en_l_air(t + Vector3(0.1, HAUT + 0.12, 0.1), "tap.", Color(1.0, 0.97, 0.86), 0.38)
			for n: Node3D in table.objets:
				n.create_tween().tween_property(n, "position:y", n.position.y, 0.16).from(n.position.y + 0.04)
			_vers(Vector3(0.18, 1.55, -0.6), 1.0, 0.3)
			await c.attends(0.42)
	tape.call()
	await c.plan(1.75, Cinema.glisse(t + Vector3(2.7, 1.75, -0.95), t + Vector3(-0.35, 1.3, 0.05), t + Vector3(2.35, 1.6, -0.75), t + Vector3(-0.35, 1.28, 0.05)), 46.0)
	if c.passe:
		return
	# Encore une, de bon cœur.
	_vers(Vector3(0.35, 2.45, -0.15), 1.0, 0.3)
	Jeu.son("aspire", -6.0, 1.3)
	await c.plan(0.62, Cinema.glisse(t + Vector3(3.6, 0.85, 0.5), t + Vector3(-0.8, 1.6, 0.0), t + Vector3(3.5, 0.8, 0.5), t + Vector3(-0.8, 1.75, 0.0)), 52.0)
	if c.passe:
		return
	_vers(Vector3(0.1, 0.72, -0.75), 1.0, 0.05)
	await c.plan(0.06, func(_u: float) -> Array: return [t + Vector3(3.5, 0.8, 0.5), t + Vector3(-0.8, 1.6, 0.0)], 52.0)
	if c.passe:
		return
	Jeu.regle_sourdine(0.0)
	_casse_table(table, t)
	c.eclair(1.0)
	c.secoue(1.0)
	Jeu.son("casse", 3.0, 0.75)
	Jeu.son("boum", 0.0, 0.8)
	Jeu.vibre(140)
	_mot_en_l_air(t + Vector3(0.6, 1.75, 0.2), "CRAC !", Color(1.0, 0.82, 0.25), 1.2)
	o.sursaute()
	h._tassement = 0.3
	_lent = 0.13
	create_tween().tween_property(self, "_lent", 1.0, 0.5).set_delay(1.35)
	await c.plan(2.5, Cinema.glisse(t + Vector3(4.0, 0.95, 0.35), t + Vector3(-0.4, 1.45, -0.3), t + Vector3(4.7, 1.5, -0.5), t + Vector3(-0.4, 1.2, -0.3)), 58.0)
	if c.passe:
		return
	# Odile. Une tartine finit sa course.
	var suite := phrases.filter(func(p: Array) -> bool: return p[0] != "ibrek")
	var tete := o.position + Vector3.UP * 2.06
	var tartine := _tartine()
	_jetable(tartine)
	tartine.position = tete + Vector3(0.2, 2.4, 0.3)
	o.rotation.y = -PI / 2 - 0.5
	var tombe := tartine.create_tween()
	tombe.tween_property(tartine, "position", tete + Vector3(0, 0.05, 0), 0.6).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_QUAD).set_delay(0.3)
	tombe.parallel().tween_property(tartine, "rotation", Vector3(PI / 2, 0.5, TAU), 0.6).set_delay(0.3)
	tombe.tween_callback(func() -> void:
		o._culbuto.pousse(1.8)
		tartine.reparent(o._modele)
		Jeu.son("clic", 0.0, 0.7)
		_mot_en_l_air(tete + Vector3(0, 0.4, 0), "poc.", Color(1.0, 0.97, 0.86), 0.34))
	for k in suite.size():
		c.dis(suite[k][0], suite[k][1])
		if k == 0:
			await c.lis(3.2, Cinema.glisse(tete + Vector3(2.5, -0.1, 0.9), tete + Vector3(0, -0.2, 0), tete + Vector3(2.0, -0.12, 0.7), tete + Vector3(0, -0.18, 0)), 42.0, 0.0, 1.3)
		else:  # Un pied tenait encore debout.
			if table.dernier.is_inside_tree():
				var pied: Node3D = table.dernier
				var tw := pied.create_tween()
				tw.tween_property(pied, "rotation:x", 0.14, 0.5).set_trans(Tween.TRANS_SINE).set_delay(0.7)
				tw.tween_property(pied, "rotation:x", -0.18, 0.5).set_trans(Tween.TRANS_SINE)
				tw.tween_property(pied, "rotation:x", PI / 2, 0.55).set_ease(Tween.EASE_IN).set_trans(Tween.TRANS_QUAD)
				tw.parallel().tween_property(pied, "position:y", t.y + 0.08, 0.55).set_ease(Tween.EASE_IN)
				tw.tween_callback(func() -> void:
					Jeu.son("sol", -2.0, 1.4)
					_mot_en_l_air(pied.position + Vector3.UP * 0.6, "toc.", Color(1.0, 0.97, 0.86), 0.4)
					monde.destruction.poussiere(pied.position, 0.3, Color(0.85, 0.75, 0.62)))
			o.rotation.y = PI + 0.7
			_vers(Vector3(0.75, 0.9, -0.1), 0.0, 0.5)
			a.humeur = 0.6
			await c.lis(3.4, Cinema.glisse(t + Vector3(4.4, 2.1, 1.0), t + Vector3(-0.6, 0.95, -0.5), t + Vector3(5.2, 2.4, 1.2), t + Vector3(-0.6, 0.95, -0.5)), 50.0, 0.0, 2.4)
		if c.passe:
			return
	await c.noir(0.2)


## La main droite va là, plus ou moins à la place de la pose ordinaire.
func _vers(ou: Vector3, poids: float, duree: float) -> void:
	var tw := create_tween().set_parallel().set_trans(Tween.TRANS_SINE)
	tw.tween_property(self, "_main", ou, duree)
	tw.tween_property(self, "_bras", poids, duree)


func _obeit() -> void:
	var a := monde.heros.automate
	if _bras <= 0.0:
		return
	a.vif = 45.0
	var plonge := clampf((1.9 - _main.y) / 1.1, 0.0, 1.0) * _bras
	a.torse_r = Vector3(-0.65 * plonge, 0.16 * _bras, 0)
	a.tete_r = Vector3(-0.3 * plonge + 0.08, 0.0, 0)
	a.regard = Vector2(0.1, -0.7 * plonge)
	var avant: Vector3 = a.mains[1]
	a._main_modele(1, _main)
	a.mains[1] = avant.lerp(a.mains[1], _bras)
	a.coudes[1] = Vector3(0.9, 0.7, 0.1) if _main.y < 1.7 else Vector3(0.9, -0.4, 0.4)


func _avance(dt: float) -> void:
	dt *= _lent
	for p in _pieces:
		var n: Node3D = p.n
		if p.pose or not is_instance_valid(n):
			continue
		p.v.y -= 13.0 * dt
		n.position += p.v * dt
		n.basis = (Basis(Vector3(p.w).normalized(), Vector3(p.w).length() * dt) * n.basis).orthonormalized()
		var sol := monde.hauteur(n.position.x, n.position.z) + float(p.bas)
		if n.position.y < sol and p.v.y < 0.0:
			n.position.y = sol
			if p.v.y < -2.0:
				Jeu.son("sol", -10.0, randf_range(1.0, 1.6))
				monde.destruction.poussiere(n.position, 0.25, Color(0.85, 0.75, 0.62))
			if p.v.y > -2.6:
				p.pose = true
				n.create_tween().tween_property(n, "quaternion", Quaternion.from_euler(p.fin), 0.18)
				continue
			p.v = Vector3(p.v.x * 0.5, p.v.y * -0.32, p.v.z * 0.5)
			p.w = Vector3(p.w) * 0.5


func _lache(n: Node3D, v: Vector3, w: Vector3, bas: float, fin := Vector3.ZERO) -> void:
	_pieces.append({"n": n, "v": v, "w": w, "bas": bas, "fin": fin, "pose": false})


# --- La table et ce qu'il y a dessus --------------------------------------------------

## Deux moitiés aux bords emboîtés, quatre pieds, et le goûter. Tout est déjà en morceaux : il n'y a plus qu'à lâcher.
func _pose_table(t: Vector3) -> Dictionary:
	var r := {"moities": [], "pieds": [], "objets": [], "dernier": null}
	var coupe := [0.16, -0.14, 0.2, -0.08, 0.13]
	for s: float in [-1.0, 1.0]:
		var f := Formes.new()
		for k in coupe.size():  # Cinq planches ; la cassure passe en zigzag.
			var bout: float = coupe[k]
			var l := 1.35 - s * bout
			f.boite(Vector3(0.27, 0.1, l), Vector3(-0.56 + k * 0.28, 0, s * 1.35 - s * l * 0.5 - s * 0.6), BOIS.lightened(0.1 * (k % 2)))
			for j in 2:  # Des échardes, cachées dans l'épaisseur tant qu'elle tient.
				f.boite(Vector3(0.05, 0.05, 0.16), Vector3(-0.62 + k * 0.28 + j * 0.12, 0.0, bout - s * 0.6 - s * 0.04), Color(1.0, 0.86, 0.6), Vector3(0, 0.3 * s * (j - 0.5), 0))
		f.boite(Vector3(1.24, 0.09, 0.12), Vector3(0, -0.09, s * 0.5), BOIS.darkened(0.25))
		var m := f.noeud()
		m.position = t + Vector3(0, HAUT - 0.05, s * 0.6)
		_jetable(m)
		r.moities.append(m)
		for x: float in [-0.52, 0.52]:
			var g := Formes.new().lisse()
			g.cylindre(0.05, 0.08, 0.34, Vector3(0, -0.26, 0), BOIS.darkened(0.12), Vector3.ZERO, 9)
			g.boule(Vector3(0.1, 0.08, 0.1), Vector3(0, -0.05, 0), BOIS.darkened(0.22), 9, 5)
			g.cylindre(0.08, 0.06, 0.4, Vector3(0, 0.2, 0), BOIS.darkened(0.12), Vector3.ZERO, 9)
			var p := g.noeud()
			p.position = t + Vector3(x, 0.44, s * 1.12)
			_jetable(p)
			r.pieds.append(p)
	r.dernier = r.pieds[1]
	var pose := func(n: Node3D, x: float, z: float, cap := 0.0) -> void:
		n.position = t + Vector3(x, HAUT, z)
		n.rotation.y = cap
		_jetable(n)
		r.objets.append(n)
	pose.call(_tasse(), 0.3, -0.62, 0.6)
	pose.call(_grille_pain(), -0.1, -0.98, -PI / 2 + 0.3)
	pose.call(_reveil(), 0.25, 0.95, PI / 2 + 0.2)
	for k in 4:
		pose.call(_chouquette(), 0.32 + 0.17 * cos(k * PI / 2), 0.5 + 0.15 * sin(k * PI / 2))
	return r


func _casse_table(table: Dictionary, t: Vector3) -> void:
	for k in 2:
		var s := -1.0 if k == 0 else 1.0
		_lache(table.moities[k], Vector3(0.2, 3.1, s * 1.5), Vector3(-s * 3.4, 0.2, 0.3 * s), 0.12 + 0.05 * k, Vector3(0.12 * s, 0.25 * s, 0.05))
	for k in 4:
		if table.pieds[k] == table.dernier:
			continue
		var s := -1.0 if k < 2 else 1.0
		_lache(table.pieds[k], Vector3(-1.0 if k % 2 == 0 else 1.7, 3.2 + k * 0.4, s * 2.3), Vector3(s * 5.0, 1.0, 2.0 if k % 2 else -3.0), 0.09, Vector3(PI / 2, k * 1.3, 0))
	var elans := [Vector3(0.9, 5.6, -0.6), Vector3(0.5, 5.0, -1.3), Vector3(0.8, 5.9, 1.0), Vector3(1.6, 5.4, 0.4), Vector3(0.6, 6.6, 0.9), Vector3(0.3, 6.0, 0.1), Vector3(1.4, 6.3, -0.3)]
	for k in table.objets.size():
		_lache(table.objets[k], elans[k], Vector3(2.0 + k, 1.5, -3.0 + k * 1.1), [0.02, 0.02, 0.03, 0.02, 0.02, 0.02, 0.02][k], [Vector3.ZERO, Vector3(PI / 2, 0.4, 0), Vector3(-PI / 2 + 0.1, 0.8, 0)][k] if k < 3 else Vector3.ZERO)
	for k in 26:  # Échardes et engrenages.
		var a := k * 2.39996
		var f := Formes.new()
		if k % 6 == 0:
			f.cylindre(0.1, 0.1, 0.04, Vector3.ZERO, LAITON, Vector3.ZERO, 8)
		else:
			f.boite(Vector3(0.05, 0.035, 0.16 + 0.05 * (k % 4)), Vector3.ZERO, Color(1.0, 0.86, 0.6) if k % 3 == 0 else BOIS.lightened(0.12 * (k % 2)))
		var n := f.noeud()
		n.position = t + Vector3(0.1 * cos(a), HAUT, 0.15 * sin(a) + 0.1)
		_jetable(n)
		_lache(n, Vector3(cos(a) * 2.6 + 0.6, 3.2 + 0.9 * (k % 5), sin(a) * 3.0), Vector3(3 + k % 5, 4, k % 7), 0.03, Vector3(0, a, 0))


static func _tasse() -> Node3D:
	var f := Formes.new().lisse()
	f.cylindre(0.075, 0.105, 0.19, Vector3(0, 0.1, 0), Color(0.97, 0.97, 1.0), Vector3.ZERO, 12)
	f.cylindre(0.09, 0.09, 0.02, Vector3(0, 0.192, 0), Color(0.38, 0.21, 0.13), Vector3.ZERO, 12).lisse(false)
	f.boite(Vector3(0.03, 0.12, 0.03), Vector3(0.155, 0.1, 0), Color(0.97, 0.97, 1.0))
	for y: float in [0.05, 0.15]:
		f.boite(Vector3(0.07, 0.03, 0.03), Vector3(0.115, y, 0), Color(0.97, 0.97, 1.0))
	return f.noeud()


static func _grille_pain() -> Node3D:
	var bleu := Color(0.5, 0.78, 0.9)
	var f := Formes.new()
	f.boite(Vector3(0.5, 0.28, 0.28), Vector3(0, 0.17, 0), bleu)
	f.boite(Vector3(0.42, 0.05, 0.22), Vector3(0, 0.33, 0), bleu.lightened(0.2))
	f.boite(Vector3(0.34, 0.02, 0.05), Vector3(0, 0.357, -0.05), Color(0.2, 0.15, 0.25))
	f.boite(Vector3(0.34, 0.02, 0.05), Vector3(0, 0.357, 0.05), Color(0.2, 0.15, 0.25))
	f.boite(Vector3(0.05, 0.05, 0.1), Vector3(0.27, 0.24, 0), Color(0.93, 0.24, 0.3))
	for z: float in [-0.05, 0.05]:
		f.boite(Vector3(0.26, 0.14, 0.035), Vector3(0, 0.39, z), Color(0.86, 0.56, 0.28))
	return f.noeud()


static func _reveil() -> Node3D:
	var rouge := Color(0.93, 0.24, 0.3)
	var plat := Vector3(PI / 2, 0, 0)
	var f := Formes.new().lisse()
	f.cylindre(0.17, 0.17, 0.12, Vector3(0, 0.21, 0), rouge, plat, 16)
	f.cylindre(0.135, 0.135, 0.13, Vector3(0, 0.21, 0.004), Color(1.0, 0.96, 0.86), plat, 16)
	for s: float in [-1.0, 1.0]:
		f.boule(Vector3(0.075, 0.055, 0.06), Vector3(0.1 * s, 0.4, 0), LAITON, 9, 5)
		f.cylindre(0.02, 0.025, 0.1, Vector3(0.1 * s, 0.04, 0), LAITON, Vector3(0, 0, 0.4 * s), 6)
	f.lisse(false)
	f.boite(Vector3(0.022, 0.07, 0.01), Vector3(-0.02, 0.185, 0.075), Color(0.14, 0.1, 0.2), Vector3(0, 0, 2.5))
	f.boite(Vector3(0.016, 0.1, 0.01), Vector3(0.045, 0.225, 0.075), Color(0.14, 0.1, 0.2), Vector3(0, 0, -1.26))
	return f.noeud()


static func _chouquette() -> Node3D:
	var f := Formes.new().lisse()
	f.boule(Vector3(0.085, 0.07, 0.085), Vector3(0, 0.06, 0), Color(0.96, 0.68, 0.32), 9, 6).lisse(false)
	for k in 6:
		f.boite(Vector3.ONE * 0.022, Vector3(0.05 * cos(k * 1.9), 0.12, 0.05 * sin(k * 1.9)), Color(1, 1, 0.97), Vector3(k, k, 0))
	return f.noeud()


static func _tartine() -> Node3D:
	var f := Formes.new()
	f.boite(Vector3(0.34, 0.36, 0.06), Vector3.ZERO, Color(0.76, 0.45, 0.2))
	f.boite(Vector3(0.28, 0.3, 0.07), Vector3.ZERO, Color(1.0, 0.84, 0.52))
	f.boite(Vector3(0.09, 0.09, 0.09), Vector3(0.02, 0.02, 0), Color(1.0, 0.96, 0.6), Vector3(0, 0, 0.3))
	return f.noeud()
