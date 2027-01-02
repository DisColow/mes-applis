class_name Contrees
extends Node3D
## Les contrées de la Grande Plaine : ce qu'on y découvre. Les lieux nommés, le village fermier de Velours-sur-Sillon et ses champs
## à labourer en planche, et les pétales qui montrent le prochain endroit à voir. Les trois repères géants sont dans reperes.gd.

const ROUX: Array[Color] = [Color(1.75, 0.85, 0.45), Color(1.9, 1.1, 0.4), Color(1.5, 0.6, 0.5)]  ## Multiplient la couleur du feuillage.
const CYPRES := Color(0.85, 1.15, 1.05)
const SOMBRE: Array[Color] = [Color(0.62, 0.8, 0.86), Color(0.72, 0.86, 0.72), Color(0.55, 0.74, 0.9)]

## Les lieux à découvrir : [clé, nom, ce qu'on en dit, centre, rayon]. La clé est dans les sauvegardes : elle ne change plus.
const LIEUX := [
	["pres", "LES PRÉS DU MATIN", "De l'herbe, du vent, et personne pour râler.", Vector2(200, -110), 46.0],
	["bosses", "LE BOIS AUX MILLE BOSSES", "Quelqu'un les a comptées. Il a renoncé à neuf cents.", Vector2(365, -148), 48.0],
	["bowling", "LE BOWLING GÉANT", "La boule n'attend que toi.", Vector2(393, -41), 26.0],
	["dominos", "LES DOMINOS", "Surtout, ne pousse pas le premier.", Vector2(333, -263), 26.0],
	["mont", "LE MONT GENOU", "D'ici, on voit tout. Même ce qu'on a cassé.", Vector2(520, -345), 22.0],
	["automne", "LES COLLINES ROUSSIES", "Ici, c'est toujours un dimanche d'octobre.", Vector2(255, -412), 44.0],
	["velours", "VELOURS-SUR-SILLON", "Le seul village où l'on repasse les champs.", Vector2(290, -502), 40.0],
	["livres", "LA PILE DE LIVRES", "Quelqu'un comptait les finir, un jour.", Vector2(150, -682), 38.0],
	["theiere", "LA THÉIÈRE DU BOUT", "Le thé y infuse depuis 1974.", Vector2(585, -690), 26.0],
	["lavandes", "LES TERRASSES DE LAVANDE", "Ça sent l'armoire de mamie.", Vector2(775, -440), 56.0],
	["roue", "LA GRANDE ROUE", "Elle ne tient que par habitude.", Vector2(745, -548), 24.0],
	["reveil", "LE RÉVEIL ENTERRÉ", "Il s'est arrêté à 7 h 12. Et avec lui, pas mal de choses.", Vector2(893, -628), 44.0],
	["foret", "LA FORÊT DES CHUCHOTIS", "Plus on s'enfonce, moins ça parle.", Vector2(610, -50), 48.0],
	["champignons", "LE ROND DES CHAMPIGNONS", "Habité. Frappe avant d'entrer. Doucement.", Vector2(625, -140), 26.0],
	["lampe", "LA LAMPE DE BUREAU", "Éteinte depuis que plus personne ne travaille tard.", Vector2(800, 28), 40.0],
	["porte", "LA PORTE DE NORMOPOLE", "Derrière, tout est rangé. Tout.", Vector2(872, -700), 24.0]]

const VELOURS := Vector2(284, -500)  ## Le milieu de la place.
## Les bâtiments des contrées, comme Metiers.PLACES : [métier, x, z, quarts de tour].
const METIERS := [
	["ferme", 312.0, -518.0, 0], ["moulin", 320.0, -484.0, 3], ["chaumiere", 280.0, -475.0, 0], ["chaumiere", 301.0, -473.0, 0], ["chalet", 268.0, -527.0, 2], ["silo_boite", 291.0, -532.0, 0],
	["bowling", 393.0, -41.0, 0], ["dominos", 333.0, -263.0, 0], ["roue", 745.0, -548.0, 1], ["distributeur", 560.0, -112.0, 0], ["artifices", 470.0, -472.0, 0], ["chateau_eau", 622.0, -252.0, 0], ["tour_broc", 822.0, -402.0, 0],
	["champignon", 614.0, -146.0, 0], ["champignon", 636.0, -148.0, 0], ["champignon", 626.0, -126.0, 2], ["theiere", 585.0, -690.0, 0]]
const ETAL := [Vector3(263.0, 0, -500.0), PI / 2, "CHEZ FERNANDE"]
const MARTHE := Vector2(246, -516)  ## Elle attend au bord de ses champs.
const HABITANTS := [[MARTHE, [Color("5b7f3a"), Color("e8a13a")]], [Vector2(288, -492), [Color("b5524f"), Color("f0d9a0")]], [Vector2(297, -508), [Color("49679e"), Color("e0b04a")]], [Vector2(625, -139), [Color("d9512c"), Color("fff0f4")]]]
## Les champs en velours côtelé : [centre, demi-longueur et demi-largeur, sillons selon z, terre, labourée, plante].
const CHAMPS := [
	[Vector2(190, -511), Vector2(20, 13), true, Color(0.66, 0.43, 0.32), Color(0.45, 0.24, 0.2), 0],
	[Vector2(220, -524), Vector2(13, 10), false, Color(0.8, 0.58, 0.3), Color(0.58, 0.35, 0.18), 1],
	[Vector2(220, -497), Vector2(13, 12), false, Color(0.55, 0.52, 0.34), Color(0.34, 0.34, 0.22), 2]]
const SILLON := 1.3  ## Largeur d'une côte du velours.
const BOUT := 4.0  ## Longueur d'un morceau de sillon.
const EPOUVANTAIL := Vector2(206, -541)
const PETALES := 22
const RAFALE := 5.0

var monde: Monde
var reperes := Reperes.new()
var explore := Explore.new()  ## Ce qu'il connaît de la région, pour la carte.
var vus := {}  ## Clé -> vrai.
var sillons: Array[Array] = []  ## Par morceau : [place, rang du champ, labouré].
var laboures := 0
var _cotes: Array[MultiMesh] = []  ## Par champ, pour n'envoyer que ceux qu'on a devant soi.
var _plantes: Array[MultiMeshInstance3D] = []  ## Par champ aussi : rien tant que rien ne pousse.
var _premiers := PackedInt32Array()  ## Le premier morceau de sillon de chaque champ.
var _rangs := {}  ## Morceau labouré : sa place parmi les plantes de son champ.
var _pousse := {}  ## Morceau -> où en sont ses plantes, de 0 à 1.
var _cases := {}
var _epouvantail := Node3D.new()
var _petales := MultiMesh.new()
var _rafale := -8.0
var _vers := Vector3.ZERO
var _tete := Vector3.ZERO
var _bruit := FastNoiseLite.new()
var _t := 0.0
var _tour := 0.0
var _avant := Vector3.ZERO


func _ready() -> void:
	reperes.monde = monde
	add_child(reperes)
	explore.monde = monde
	add_child(explore)
	_seme()
	_dresse_epouvantail()
	_guirlandes()
	_petales.transform_format = MultiMesh.TRANSFORM_3D
	_petales.use_colors = true
	var f := Formes.new()
	f.triangle(Vector3(-0.16, 0, 0), Vector3(0, 0.05, 0.26), Vector3(0.16, 0, 0), Color.WHITE)
	f.triangle(Vector3(-0.16, 0, 0), Vector3(0.16, 0, 0), Vector3(0, 0.05, 0.26), Color.WHITE)
	f.triangle(Vector3(-0.16, 0, 0), Vector3(0.16, 0, 0), Vector3(0, 0.05, -0.2), Color.WHITE)
	f.triangle(Vector3(-0.16, 0, 0), Vector3(0, 0.05, -0.2), Vector3(0.16, 0, 0), Color.WHITE)
	_petales.mesh = f.maillage(false)
	_petales.instance_count = PETALES
	var n := MultiMeshInstance3D.new()
	n.multimesh = _petales
	n.material_override = Formes.materiau_sans_trait()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.custom_aabb = AABB(Vector3(-2000, -100, -2000), Vector3(4000, 400, 4000))
	n.visible = false
	n.name = "Petales"
	add_child(n)


## Les repères géants, tels qu'on les voit de l'autre bout de la région (voir panorama.gd).
static func silhouettes() -> Array[Array]:
	return Reperes.silhouettes()


## Les chatons des contrées : sur le chalet de Velours, sur un champignon et sur la théière du bout.
static func rangs_chats(m: Monde) -> Array:
	var l := []
	for p: Vector2 in [Vector2(268, -527), Vector2(636, -148), Vector2(585, -690)]:
		for k in m.batiments.size():
			var b := m.batiments[k]
			if b.metier and b.restants > 0 and Vector2(b.position.x, b.position.z).distance_to(p) < 3.0:
				l.append(k)
				break
	return l


## La terre battue de la place, et la terre retournée autour des champs (voir Plaine.couleur).
static func teinte(x: float, z: float, c: Color) -> Color:
	var p := Vector2(x, z)
	if p.distance_squared_to(VELOURS) < 900.0:
		return c.lerp(Color(0.95, 0.76, 0.46), smoothstep(21.0, 13.0, p.distance_to(VELOURS)))
	if p.distance_squared_to(Vector2(205, -512)) < 1600.0:
		return c.lerp(Color(0.62, 0.42, 0.27), smoothstep(36.0, 27.0, p.distance_to(Vector2(205, -512))))
	return c


## Ce qui traîne et ce qui patrouille : autour de Velours, puis tous les cent mètres le long des routes, pour qu'il se passe quelque chose.
static func meuble(m: Monde) -> void:
	for a: Array in [["botte", 296, -521, 0.3], ["botte", 299, -523, 1.1], ["botte", 294, -524, 2.0], ["botte", 321, -503, 0.4], ["botte", 325, -506, 1.7], ["tacot", 277, -515, 0.8], ["caisse", 269, -494, 0.2], ["caisse", 270.4, -493, 0.7],
			["botte", 235, -490, 0.6], ["botte", 238, -486, 1.4], ["botte", 201, -489, 0.9]]:
		m._objet(a[0], a[1], a[2], a[3]).camp = Casse.Camp.VILLAGE
	for k in 5:
		m._objet("cloture", 306.0 + k * 2.7, -498.0, 0.0).camp = Casse.Camp.VILLAGE
	for k in 7:  # Le verger de Velours, plus rouge que le reste.
		m._objet("arbre", 318.0 - k * 5.6, -543.0 + (k % 2) * 4.5, k * 1.3, "", ROUX[2])
	m._objet("direction", 254.0, -478.0, 2.7).ecris("Velours-sur-Sillon\nVillage repassé", "Les lavandes")
	m._objet("direction", 236.0, -402.0, 0.4).ecris("Collines roussies\nVelours, tout droit")
	m._objet("direction", 466.0, -44.0, 0.9).ecris("Forêt des Chuchotis\nParlez moins fort")
	m._objet("direction", 660.0, -330.0, -0.6).ecris("Mont Genou\nMontée raide, belle vue")
	m._objet("interdit", 846.0, -676.0, 0.8).ecris("NORMOPOLE\nCouleurs interdites au-delà")
	var tour := 0
	for k: int in [0, 1, 2, 3, 4]:
		var pts := Plaine.spline(Plaine.CHEMINS[k][0], false, 4.0)
		var i := 16
		while i < pts.size() - 8:
			var p := pts[i]
			var t := (pts[i + 1] - p).normalized()
			var cote := Vector2(-t.y, t.x)
			i += 25
			if p.distance_to(VELOURS) < 75.0 or Camps.dedans(p, 34.0) or p.distance_to(Vector2(205, -512)) < 60.0:
				continue
			tour += 1
			var rot := atan2(t.x, t.y)
			match tour % 3:
				0:  # Un contrôle de NORMA, en travers de la route.
					for c in 3:
						var q := p + cote * (-3.2 + 3.2 * c)
						m._objet("barriere", q.x, q.y, rot)
					for s: float in [-1.0, 1.0]:
						var q := p + cote * s * 2.4 + t * 3.0
						m._ennemi_prevu(Vector3(q.x, 0, q.y), 0 if s < 0.0 else [0, 1, 3][tour / 3 % 3])
				1:  # Une livraison abandonnée.
					for c in 4:
						var q := p + cote * (5.6 + c % 2 * 1.3) + t * (c / 2 * 1.4)
						m._objet("caisse", q.x, q.y, rot + c)
					var q := p + cote * 6.5 - t * 5.0
					m._objet("fourgon", q.x, q.y, rot)
				2:  # Une patrouille qui prend l'air, à l'abri de deux bottes.
					for c in 3:
						var q := p - cote * (8.0 + c * 1.8) + t * (c % 2 * 2.5)
						m._ennemi_prevu(Vector3(q.x, 0, q.y), 3 if c == 1 and tour > 6 else 0)
					for s: float in [-2.5, 2.5]:
						var q := p - cote * 6.6 + t * s
						m._objet("botte" if k < 2 else "sacs", q.x, q.y, rot + s)


func batiment_tombe(b: Batiment) -> void:
	if b.nom == "la grande antenne":
		reperes.reveille()


# --- Les champs de Velours --------------------------------------------------------

func _seme() -> void:
	for c in CHAMPS.size():
		var fiche: Array = CHAMPS[c]
		_premiers.append(sillons.size())
		var bouts := int(fiche[1].x * 2.0 / BOUT)
		var rangs := int(fiche[1].y * 2.0 / SILLON)
		for i in rangs:
			for j in bouts:
				var u := Vector2(-fiche[1].x + (j + 0.5) * BOUT, -fiche[1].y + (i + 0.5) * SILLON)
				var p: Vector2 = fiche[0] + (Vector2(u.y, u.x) if fiche[2] else u)
				var case := Vector2i((p / 4.0).floor())
				if not _cases.has(case):
					_cases[case] = []
				_cases[case].append(sillons.size())
				sillons.append([Vector3(p.x, monde.hauteur(p.x, p.y), p.y), c, false])
	var cote := CylinderMesh.new()
	cote.top_radius = 0.5
	cote.bottom_radius = 0.5
	cote.height = 1.0
	cote.radial_segments = 8
	cote.rings = 0
	var forme := Formes.new().lisse().ajoute(cote, Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3.ZERO), Color.WHITE, 0.0).maillage(false)
	_premiers.append(sillons.size())
	for c in CHAMPS.size():
		var n := _premiers[c + 1] - _premiers[c]
		var m := MultiMesh.new()
		m.transform_format = MultiMesh.TRANSFORM_3D
		m.use_colors = true
		m.mesh = forme
		m.instance_count = n
		_cotes.append(m)
		_montre(m, c, 260.0)
		var q := MultiMesh.new()
		q.transform_format = MultiMesh.TRANSFORM_3D
		q.mesh = _plante(CHAMPS[c][5]).maillage(false)
		q.instance_count = n * 3
		q.visible_instance_count = 0
		_plantes.append(_montre(q, c, 150.0))
		_plantes[c].visible = false
	for k in sillons.size():
		_peint_sillon(k)


func _montre(m: MultiMesh, c: int, loin: float) -> MultiMeshInstance3D:
	var n := MultiMeshInstance3D.new()
	n.multimesh = m
	n.material_override = Formes.materiau_sans_trait()
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.visibility_range_end = loin
	var boite := AABB(sillons[_premiers[c]][0], Vector3.ZERO)
	for k in range(_premiers[c], _premiers[c + 1]):
		boite = boite.expand(sillons[k][0])
	n.custom_aabb = boite.grow(BOUT * 0.6)
	add_child(n)
	return n


func _plante(c: int) -> Formes:
	var f := Formes.new()
	match c:
		0:  # Du blé, en plumeau.
			for s: float in [-0.2, 0.0, 0.2]:
				f.boite(Vector3(0.07, 1.0, 0.07), Vector3(s, 0.5, s * 0.6), Color(0.85, 0.74, 0.3), Vector3(0, 0, -s)).boite(Vector3(0.17, 0.42, 0.17), Vector3(s * 1.9, 1.1, s * 0.6), Color(1.0, 0.83, 0.3), Vector3(0, 0, -s))
		1:  # Des carottes. On en voit juste assez.
			f.cylindre(0.1, 0.24, 0.4, Vector3(0, 0.12, 0), Color(1.0, 0.52, 0.16), Vector3.ZERO, 6)
			for a in 3:
				f.boite(Vector3(0.09, 0.65, 0.09), Vector3(sin(a * 2.1) * 0.14, 0.58, cos(a * 2.1) * 0.14), Color(0.4, 0.75, 0.3), Vector3(cos(a * 2.1) * 0.4, 0, -sin(a * 2.1) * 0.4))
		2:  # Des choux.
			f.boule(Vector3(0.4, 0.34, 0.4), Vector3(0, 0.22, 0), Color(0.62, 0.85, 0.5), 7, 4).boule(Vector3(0.52, 0.16, 0.52), Vector3(0, 0.08, 0), Color(0.36, 0.66, 0.42), 7, 3)
	return f


func _peint_sillon(k: int) -> void:
	var s: Array = sillons[k]
	var fiche: Array = CHAMPS[s[1]]
	var sens := Basis(Vector3.UP, 0.0 if fiche[2] else PI / 2)
	var i: int = k - _premiers[s[1]]
	_cotes[s[1]].set_instance_transform(i, Transform3D(sens * Basis.from_scale(Vector3(SILLON, 0.95 if s[2] else 0.55, BOUT * 1.01)), s[0] + Vector3.UP * 0.02))
	_cotes[s[1]].set_instance_color(i, fiche[4] if s[2] else (fiche[3] as Color).lightened(0.05 * (k % 2)))


## La planche passe : le velours se retourne, et ça pousse derrière. Renvoie combien de morceaux viennent d'être labourés.
func laboure(p: Vector3) -> int:
	var n := 0
	var c := Vector2i(floori(p.x / 4.0), floori(p.z / 4.0))
	for i in range(c.x - 1, c.x + 2):
		for j in range(c.y - 1, c.y + 2):
			for k: int in _cases.get(Vector2i(i, j), []):
				var s: Array = sillons[k]
				var d: Vector3 = (p - s[0]).abs()
				var long: bool = CHAMPS[s[1]][2]
				if s[2] or d.y > 2.6 or (d.z if long else d.x) > BOUT * 0.6 or (d.x if long else d.z) > 1.9:
					continue
				s[2] = true
				laboures += 1
				n += 1
				_peint_sillon(k)
				_pousse[k] = 0.0
				monde.destruction.debris(s[0] + Vector3.UP * 0.4, CHAMPS[s[1]][4], Vector3(randf_range(-2, 2), randf_range(3, 6), randf_range(-2, 2)))
	return n


func _leve(k: int, t: float) -> void:
	var s: Array = sillons[k]
	var long: bool = CHAMPS[s[1]][2]
	var e := maxf(0.001, ease(t, 0.3) * (1.0 + 0.35 * sin(t * PI)))
	var n := _plantes[s[1]]
	if not _rangs.has(k):
		_rangs[k] = n.multimesh.visible_instance_count
		n.multimesh.visible_instance_count += 3
		n.visible = true
	for q in 3:
		var u := (q - 1) * BOUT / 3.0
		n.multimesh.set_instance_transform(_rangs[k] + q, Transform3D(Basis(Vector3.UP, k * 1.7 + q) * Basis.from_scale(Vector3.ONE * e), s[0] + (Vector3(0, 0.42, u) if long else Vector3(u, 0.42, 0))))


func part_labouree() -> float:
	return float(laboures) / sillons.size()


## Le sillon encore à faire le plus proche.
func a_labourer() -> Variant:
	var mieux := INF
	var r: Variant = null
	for s in sillons:
		if not s[2]:
			var d := monde.heros.position.distance_squared_to(s[0])
			if d < mieux:
				mieux = d
				r = s[0]
	return r


# --- Le décor du village ----------------------------------------------------------

## Quinze mètres de vieux pantalons. Il se tourne vers toi quand tu ne le regardes pas.
func _dresse_epouvantail() -> void:
	var bois := Color(0.55, 0.36, 0.24)
	var velours := Color(0.62, 0.36, 0.24)
	var f := Formes.new().boite(Vector3(0.9, 11.0, 0.9), Vector3(0, 5.5, 0), bois).boite(Vector3(13.0, 0.7, 0.7), Vector3(0, 8.6, 0), bois)
	f.boite(Vector3(4.4, 5.0, 2.2), Vector3(0, 7.2, 0), velours)
	for k in 6:  # Les côtes du velours.
		f.boite(Vector3(0.3, 5.0, 0.24), Vector3(-1.85 + k * 0.74, 7.2, -1.15), velours.lightened(0.16))
	for s: float in [-1.0, 1.0]:
		f.boite(Vector3(3.6, 1.7, 1.8), Vector3(3.7 * s, 8.6, 0), velours.lightened(0.07), Vector3(0, 0, -0.06 * s))
		for q in 4:
			f.boite(Vector3(0.14, 1.5, 0.14), Vector3((5.6 + q * 0.22) * s, 8.2 - absf(q - 1.5) * 0.2, 0.3 * (q % 2)), Color(1.0, 0.83, 0.35), Vector3(0, 0, (0.5 + q * 0.25) * s))
		f.boite(Vector3(1.0, 1.0, 0.2), Vector3(1.1 * s, 5.9, -1.3), Color(0.35, 0.55, 0.6), Vector3(0, 0, 0.12 * s))  # Des pièces cousues.
	var n := f.noeud()
	_epouvantail.add_child(n)
	var tete := Formes.new().lisse().cylindre(1.5, 1.9, 3.0, Vector3(0, 11.9, 0), Color(0.7, 0.75, 0.82), Vector3.ZERO, 14).cylindre(3.6, 3.4, 0.3, Vector3(0, 13.5, 0), Color(1.0, 0.8, 0.36), Vector3.ZERO, 16).cylindre(1.9, 1.4, 1.7, Vector3(0, 14.4, 0), Color(1.0, 0.8, 0.36), Vector3.ZERO, 14)
	tete.cylindre(1.96, 1.92, 0.45, Vector3(0, 13.85, 0), Color(0.85, 0.3, 0.3), Vector3.ZERO, 14)
	for s: float in [-1.0, 1.0]:  # Deux boutons, un sourire cousu.
		tete.cylindre(0.42, 0.42, 0.16, Vector3(0.68 * s, 12.3, -1.62), Color(0.16, 0.13, 0.24), Vector3(PI / 2, 0, 0), 12)
	tete.lisse(false)
	for k in 5:
		tete.boite(Vector3(0.3, 0.14, 0.12), Vector3((k - 2) * 0.36, 11.2 + absf(k - 2) * absf(k - 2) * 0.07, -1.66), Color(0.16, 0.13, 0.24), Vector3(0, 0, (k - 2) * 0.24))
	_epouvantail.add_child(tete.noeud())
	_epouvantail.position = monde.sol_pose(EPOUVANTAIL)
	_epouvantail.rotation.y = PI
	add_child(_epouvantail)
	var corps := StaticBody3D.new()
	corps.collision_layer = 1
	corps.collision_mask = 0
	corps.position = _epouvantail.position
	var c := CollisionShape3D.new()
	var forme := CylinderShape3D.new()
	forme.radius = 0.7
	forme.height = 11.0
	c.shape = forme
	c.position.y = 5.5
	corps.add_child(c)
	add_child(corps)
	monde.prises.ajoute(Prises.Type.LIANE, corps.position + Vector3(0, 0, -0.72), Vector3.FORWARD, 1.0, 4.6, false)


## Des fanions de velours entre les maisons.
func _guirlandes() -> void:
	var f := Formes.new()
	var tissus := [Color(0.85, 0.42, 0.28), Color(0.95, 0.72, 0.3), Color(0.45, 0.6, 0.42), Color(0.45, 0.36, 0.55)]
	var mats := [Vector2(271, -489), Vector2(297, -487), Vector2(300, -513), Vector2(274, -515)]
	for m: Vector2 in mats:
		var p := monde.sol_pose(m)
		f.boite(Vector3(0.3, 7.0, 0.3), p + Vector3.UP * 3.5, Color(0.5, 0.33, 0.24)).boule(Vector3.ONE * 0.34, p + Vector3.UP * 7.1, Color(1.0, 0.8, 0.34), 8, 5)
	for k: Array in [[0, 1], [1, 2], [2, 3], [3, 0], [0, 2]]:
		var a := monde.sol_pose(mats[k[0]]) + Vector3.UP * 6.8
		var b := monde.sol_pose(mats[k[1]]) + Vector3.UP * 6.8
		Village._corde(f, a, b, 1.5)
		var sens := (b - a).normalized()
		for q in range(1, 15):
			var p := Village._creux(a, b, q / 15.0, 1.5)
			for face: float in [1.0, -1.0]:
				f.triangle(p - sens * 0.45 * face, p + sens * 0.45 * face, p + Vector3.DOWN * 1.05, tissus[(q + k[0]) % 4])
	var n := f.noeud(false)
	n.material_override = Formes.materiau_sans_trait()
	n.visibility_range_end = 220.0
	add_child(n)


# --- En jeu -----------------------------------------------------------------------

func _process(dt: float) -> void:
	_t += dt
	var h := monde.heros
	for k: int in _pousse.keys():
		_pousse[k] += dt * 1.6
		_leve(k, minf(_pousse[k], 1.0))
		if _pousse[k] >= 1.0:
			_pousse.erase(k)
	if not monde.en_jeu or h.position.x < Plaine.X0:
		get_node("Petales").visible = false
		return
	if h.planche.active and absf(h.position.x - 205.0) < 40.0 and laboure(h.position) > 0 and laboures % 9 < 3:
		Jeu.son("casse", -12.0, 1.5)
	var d := h.position - _epouvantail.position
	if d.length() < 130.0 and (-monde.camera.global_basis.z).dot((_epouvantail.position - monde.camera.global_position).normalized()) < 0.35:
		_epouvantail.rotation.y = atan2(-d.x, -d.z)
	_tour -= dt
	if _tour <= 0.0:
		_tour = 0.4
		_cherche()
	_souffle(dt)


## Un lieu nommé, la première fois qu'on y met les pieds.
func _cherche() -> void:
	var h := monde.heros
	if h.envol.vole or monde.armee or monde.plaine.defi:
		return
	for l: Array in LIEUX:
		if not vus.has(l[0]) and Vector2(h.position.x, h.position.z).distance_to(l[3]) < l[4]:
			decouvre(l)
			return


func decouvre(l: Array) -> void:
	vus[l[0]] = true
	monde.defi_annonce.emit(l[1], l[2])
	monde.voisinage.recoit(10)
	Jeu.son("niveau", -5.0, 1.5)
	_rafale = -4.0
	monde.sauvegarde.demande()


## Le prochain endroit à voir : le plus proche de ceux qu'on ne connaît pas.
func prochain() -> Array:
	var mieux := INF
	var r := []
	for l: Array in LIEUX:
		var d: float = Vector2(monde.heros.position.x, monde.heros.position.z).distance_to(l[3])
		if not vus.has(l[0]) and d < mieux:
			mieux = d
			r = l
	return r


## De temps en temps, une rafale de pétales part vers le prochain endroit à voir. Rien d'écrit : on la suit si on veut.
func _souffle(dt: float) -> void:
	var n: MultiMeshInstance3D = get_node("Petales")
	_rafale += dt
	if _rafale > RAFALE:
		_rafale = -7.0
		n.visible = false
	if _rafale < 0.0:
		return
	var h := monde.heros
	if not n.visible:
		var l := prochain()
		if l.is_empty() or h.envol.vole:
			_rafale = -7.0
			return
		n.visible = true
		_vers = (Vector3(l[3].x, 0, l[3].y) - Vector3(h.position.x, 0, h.position.z)).normalized()
		_tete = h.position + _vers * 2.0
		var teintes: Array = [[Color(1.0, 0.8, 0.9), Color(1.0, 1.0, 0.85)], [Color(1.0, 0.55, 0.2), Color(1.0, 0.8, 0.3)], [Color(0.75, 0.55, 1.0), Color(0.95, 0.8, 1.0)], [Color(0.6, 0.95, 0.5), Color(0.95, 1.0, 0.7)]][_contree_ici()]
		for k in PETALES:
			_petales.set_instance_color(k, teintes[k % 2])
	var allure := minf((h.position - _avant).length() / maxf(dt, 0.001), 60.0) if _avant != Vector3.ZERO else 0.0
	_avant = h.position
	_tete += _vers * dt * (9.0 + allure)
	var cote := Vector3.UP.cross(_vers)
	for k in PETALES:
		var recul := k * 0.55
		var p := _tete - _vers * recul + cote * (sin(_t * 2.2 + k * 0.9) * 1.3 + _bruit.get_noise_2d(k * 40.0, _t * 30.0) * 2.0)
		p.y = monde.hauteur(p.x, p.z) + 1.5 + 0.7 * sin(_t * 3.0 + k * 1.3) + 0.05 * k
		var e := smoothstep(0.0, 0.5, _rafale) * smoothstep(RAFALE, RAFALE - 1.0, _rafale)
		_petales.set_instance_transform(k, Transform3D(Basis.from_euler(Vector3(_t * 5.0 + k, _t * 3.0 + k * 2.0, k)) * Basis.from_scale(Vector3.ONE * maxf(0.001, e)), p))


## 0 les prés, 1 l'automne, 2 les lavandes, 3 la forêt.
func _contree_ici() -> int:
	var w := Plaine.contree(monde.heros.position.x, monde.heros.position.z)
	return 1 if w.x > 0.5 else (2 if w.y > 0.5 else (3 if w.z > 0.5 else 0))


# --- Sauvegarde -------------------------------------------------------------------

func sauve() -> Dictionary:
	var o := PackedByteArray()
	for s in sillons:
		o.append(1 if s[2] else 0)
	return {"vus": vus.keys(), "sillons": o, "pris": reperes.pris.duplicate(), "sonne": reperes.sonne, "carte": explore.sauve()}


func charge(d: Dictionary) -> void:
	for k: String in d.get("vus", []):
		vus[k] = true
	explore.charge(d.get("carte", {}), vus)
	var o: PackedByteArray = d.get("sillons", PackedByteArray())
	if o.size() == sillons.size():
		for k in o.size():
			if o[k] and not sillons[k][2]:
				sillons[k][2] = true
				laboures += 1
				_peint_sillon(k)
				_leve(k, 1.0)
	var pris: Array = d.get("pris", [])
	for k in pris.size():
		reperes.pris[k] = pris[k]
		reperes._cadeaux[k].visible = not pris[k]
		if k == Reperes.R.LAMPE and pris[k]:
			reperes.allume(false)
	if d.get("sonne", false):
		reperes.reveille(false)
