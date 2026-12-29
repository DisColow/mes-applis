class_name Arbre
extends Control
## Le dessin de l'arbre de compétences : trois branches, des liens d'encre et des pastilles à toucher.

signal choisie(s: int)

const LARGEUR := 264.0  ## D'une branche.
const RAYON := 31.0
const ENCRE := Color(0.13, 0.08, 0.2)
const GRIS := Color(0.8, 0.77, 0.72)
## Petites icônes au trait, sur une grille de -10 à 10.
const ICONES := {
	Competences.S.ROT: [[-9, 0, -3, -3, -3, 3, -9, 0], [1, -5, 3, 0, 1, 5], [5, -8, 9, 0, 5, 8]],
	Competences.S.ELAN: [[-7, 7, 2, -2], [-1, -7, 7, 1], [-1, -7, -4, -4, 4, 4, 7, 1]],
	Competences.S.BOULE: [[-9, -4, -4, -4], [-9, 0, -4, 0], [-9, 4, -4, 4], [-1, 0, 1, -6, 6, -6, 9, 0, 6, 6, 1, 6, -1, 0]],
	Competences.S.PLONGEON: [[0, -9, 0, 5], [-5, 0, 0, 5, 5, 0], [-8, 9, 8, 9]],
	Competences.S.ONDE: [[-8, 4, -8, -4], [-3, 6, -1, 0, -3, -6], [3, 8, 6, 0, 3, -8]],
	Competences.S.TOUPIE: [[8, 0, 5, -6, -2, -7, -7, -2, -5, 4, 1, 5, 4, 1, 1, -2], [8, 0, 9, -5]],
	Competences.S.TETE: [[5, -9, 5, -3], [5, 3, 5, 9], [-9, 0, 9, 0], [5, -4, 9, 0, 5, 4]],
	Competences.S.PLAT: [[-9, 3, 9, 3], [-6, 3, -4, -2, 4, -2, 6, 3], [-7, 8, -3, 8], [3, 8, 7, 8], [0, -9, 0, -5]],
	Competences.S.DOUBLE: [[-6, 1, 0, -5, 6, 1], [-6, 8, 0, 2, 6, 8]],
	Competences.S.ECLAIR: [[2, -9, -5, 1, 1, 1, -2, 9, 6, -2, 0, -2, 2, -9]],
	Competences.S.PLANE: [[-9, -2, 0, -5, 9, -2], [-9, -2, -3, 1, 0, -2, 3, 1, 9, -2], [0, -2, 0, 7]],
	Competences.S.TRIPLE: [[-6, -3, 0, -8, 6, -3], [-6, 3, 0, -2, 6, 3], [-6, 9, 0, 4, 6, 9]],
	Competences.S.GRANDE: [[-9, 8, 9, 8], [2, 5, -3, 3, -4, -3, 1, -7, 6, -4, 6, 1, 2, 5], [-9, 0, -7, 0], [-9, 4, -6, 4]],
	Competences.S.FUSEE: [[-3, 5, -3, -3, 0, -9, 3, -3, 3, 5, -3, 5], [-3, 1, -7, 6], [3, 1, 7, 6], [0, 7, 0, 10]],
	Competences.S.FULGURANT: [[-8, -6, -2, 0, -8, 6], [0, -6, 6, 0, 0, 6], [7, -6, 7, 6]],
	Competences.S.VOL: [[0, -9, 0, 9], [0, -4, -9, 3, 0, 1], [0, -4, 9, 3, 0, 1]],
	Competences.S.COLOSSE: [[-6, -1, -6, -6, 0, -10, 6, -6, 6, -1, -6, -1], [-4, 9, -4, 2], [4, 9, 4, 2]],
	Competences.S.SUPERSONIQUE: [[-9, 5, 0, -4, 9, 5], [-6, 9, 0, 3, 6, 9], [0, -9, 0, -7]],
	Competences.S.METEORE: [[8, -9, 1, -2], [3, -9, -1, -5], [9, -4, 5, 0], [-1, 0, -6, 0, -8, 4, -5, 8, 0, 7, 2, 3, -1, 0]],
	Competences.S.DEMENAGEUR: [[-9, 4, -9, -4, 0, -4, 0, 4, -9, 4], [3, 0, 9, 0], [6, -4, 9, 0, 6, 4]],
	Competences.S.COMETE: [[0, -3, 3, 0, 0, 3, -3, 0, 0, -3], [-9, 0, -7, -6, 0, -9, 7, -6, 9, 0, 7, 6, 0, 9, -7, 6, -9, 0]],
}

var c: Competences
var police: Font
var titre: Font
var choix := -1
var _nees := {}  ## Quand chaque compétence a été apprise ici, pour la fêter.
var _t := 0.0


func _init() -> void:
	custom_minimum_size = Vector2(LARGEUR * 3, 492)


func _process(dt: float) -> void:
	_t += dt
	queue_redraw()


func place(s: int) -> Vector2:
	var n: Dictionary = Competences.ARBRE[s]
	return Vector2(n.b * LARGEUR + 47 + n.x * 86.0, 82 + n.y * 117.0)


func fete(s: int) -> void:
	_nees[s] = _t


func _gui_input(e: InputEvent) -> void:
	if not (e is InputEventMouseButton and e.pressed or e is InputEventScreenTouch and e.pressed):
		return
	for s: int in Competences.ARBRE:
		if place(s).distance_to(e.position) < RAYON + 14:
			choix = s
			choisie.emit(s)
			accept_event()
			return


func _ecrit(p: Vector2, t: String, taille: int, coul: Color, f: Font, trait_ := 0) -> void:
	var l := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille).x
	if trait_ > 0:
		draw_string_outline(f, p - Vector2(l / 2, 0), t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, trait_, ENCRE)
	draw_string(f, p - Vector2(l / 2, 0), t, HORIZONTAL_ALIGNMENT_LEFT, -1, taille, coul)


func _draw() -> void:
	for b in 3:
		var cadre := StyleBoxFlat.new()
		cadre.bg_color = Color(Competences.COULEURS[b], 0.13)
		cadre.set_corner_radius_all(20)
		draw_style_box(cadre, Rect2(b * LARGEUR + 4, 0, LARGEUR - 8, size.y))
		_ecrit(Vector2((b + 0.5) * LARGEUR, 30), Competences.BRANCHES[b], 25, Competences.COULEURS[b], titre, 7)
	for s: int in Competences.ARBRE:
		var n: Dictionary = Competences.ARBRE[s]
		if n.pere < 0:
			continue
		var de := place(n.pere)
		var vers := place(s)
		draw_line(de, vers, ENCRE, 11, true)
		draw_line(de, vers, GRIS, 5, true)
		if c.sait(s):
			var k := clampf((_t - float(_nees.get(s, -9.0))) * 3.0, 0.0, 1.0)
			draw_line(de, de.lerp(vers, k), Competences.COULEURS[n.b], 5, true)
	for s: int in Competences.ARBRE:
		_pastille(s)


func _pastille(s: int) -> void:
	var n: Dictionary = Competences.ARBRE[s]
	var p := place(s)
	var coul: Color = Competences.COULEURS[n.b]
	var su := c.sait(s)
	var rang := c.rang(s)
	var libre := c.manque(s) == ""
	var ferme: bool = not su and c.h.monde.niveau < int(n.niv)
	var ne := _t - float(_nees.get(s, -9.0))
	var r := RAYON + (2.5 * sin(_t * 5.0) if libre else 0.0) + (4.0 if s == choix else 0.0)
	if ne < 0.6:
		r += 14.0 * sin(ne / 0.6 * PI)
		draw_arc(p, RAYON + 90.0 * ease(ne / 0.6, 0.4), 0, TAU, 40, Color(coul, 1.0 - ne / 0.6), 7, true)
	if s == choix:
		draw_circle(p, r + 8, Color(1.0, 0.8, 0.2), true, -1, true)
	draw_circle(p, r + 4, ENCRE, true, -1, true)
	draw_circle(p, r, coul if su else (Color.WHITE if libre else GRIS), true, -1, true)
	if libre:
		draw_arc(p, r - 3, 0, TAU, 36, coul, 5, true)
	var encre := Color.WHITE if su else (coul.darkened(0.25) if libre else Color(ENCRE, 0.45))
	for l: Array in ICONES[s]:
		var pts := PackedVector2Array()
		for i in range(0, l.size(), 2):
			pts.append(p + Vector2(l[i], l[i + 1]) * 1.65)
		draw_polyline(pts, encre, 4.5, true)
	if ferme:
		_ecrit(p + Vector2(0, RAYON + 5), "niv. %d" % n.niv, 17, Color.WHITE, police, 6)
		return
	var o := p + Vector2(24, 22)
	if not su or libre:  # Le prix du prochain rang.
		draw_circle(o, 14, ENCRE, true, -1, true)
		draw_circle(o, 11, Color(1.0, 0.8, 0.2) if libre else GRIS, true, -1, true)
		_ecrit(o + Vector2(0, 6), str(Competences.prix(s, rang + 1)), 18, ENCRE, police)
	if su:  # Un point par rang, sur le haut de la pastille.
		for k in Competences.RANGS:
			var q := p + Vector2(0, -r - 2).rotated((k - 1) * 0.5)
			draw_circle(q, 8, ENCRE, true, -1, true)
			draw_circle(q, 5, Color(1.0, 0.8, 0.2) if k < rang else GRIS, true, -1, true)
	var lignes := PackedStringArray([n.nom])  # Un nom trop large passe à la ligne : la voisine est tout près.
	var coupe: int = n.nom.rfind(" ")
	if coupe > 0 and police.get_string_size(n.nom, HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x > 80.0:
		lignes = [n.nom.left(coupe), n.nom.substr(coupe + 1)]
	for k in lignes.size():
		var nom := p + Vector2(0, RAYON + 20 + k * 15)
		draw_string_outline(police, nom - Vector2(police.get_string_size(lignes[k], HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x / 2, 0), lignes[k], HORIZONTAL_ALIGNMENT_LEFT, -1, 15, 7, Color(1.0, 0.95, 0.87))
	for k in lignes.size():
		_ecrit(p + Vector2(0, RAYON + 20 + k * 15), lignes[k], 15, ENCRE, police)
